package com.debloat.hyperos.repository

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.debloat.hyperos.core.executor.CommandExecutionResult
import com.debloat.hyperos.core.executor.PackageActionType
import com.debloat.hyperos.core.executor.PackageCommandExecutor
import com.debloat.hyperos.core.safety.HyperOsSafetyGuardrails
import com.debloat.hyperos.data.PresetRoot
import com.debloat.hyperos.data.dao.DebloatDao
import com.debloat.hyperos.data.entity.ActionLogEntity
import com.debloat.hyperos.data.entity.DebloatAppEntity
import com.debloat.hyperos.data.profile.DebloatProfileDto
import com.debloat.hyperos.data.profile.ProfileDeviceInfo
import com.debloat.hyperos.data.profile.ProfileEntryDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PackageInspectionInfo(
    val packageName: String,
    val versionName: String?,
    val versionCode: Long,
    val apkSizeBytes: Long?,
    val apkPath: String?,
    val isSystemApp: Boolean
)

/**
 * Single source of truth for debloat app data: seeds Room from the bundled
 * preset JSON on first run, discovers device packages, exposes reactive queries,
 * drives [PackageCommandExecutor] calls, and records action history sessions.
 */
class DebloatRepository(
    private val context: Context,
    private val dao: DebloatDao,
    val historyRepository: HistoryRepository,
    private val executor: PackageCommandExecutor
) {
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        const val CATEGORY_CORE_PROTECTED = "Core System (Protected)"
        const val CATEGORY_USER_APPS = "User Apps"
        const val CATEGORY_OTHER_SYSTEM = "Other System Apps"
    }

    private fun getInstalledPackagesCompat(): List<PackageInfo> {
        val pm = context.packageManager
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(0)
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun getPackageInfoCompat(packageName: String): PackageInfo? {
        val pm = context.packageManager
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun extractVersionCode(pkgInfo: PackageInfo): Long {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.versionCode.toLong()
        }
    }

    private fun isSystemAppPackage(packageName: String): Boolean {
        return try {
            val appInfo = getPackageInfoCompat(packageName)?.applicationInfo
                ?: return true
            (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        } catch (_: Throwable) {
            true
        }
    }

    suspend fun getAllAppsOnce(): List<DebloatAppEntity> = withContext(Dispatchers.IO) {
        dao.getAllOnce()
    }

    suspend fun getInstalledVersionCodes(): Map<String, Long> = withContext(Dispatchers.IO) {
        getInstalledPackagesCompat().associate { pkgInfo ->
            pkgInfo.packageName to extractVersionCode(pkgInfo)
        }
    }

    suspend fun inspectPackage(packageName: String): PackageInspectionInfo = withContext(Dispatchers.IO) {
        val pkgInfo = getPackageInfoCompat(packageName)
        val appInfo = pkgInfo?.applicationInfo
        val apkPath = appInfo?.sourceDir
        val apkSize = apkPath?.let { path ->
            runCatching { File(path).takeIf { it.exists() }?.length() }.getOrNull()
        }
        val isSys = appInfo?.let { (it.flags and ApplicationInfo.FLAG_SYSTEM) != 0 } ?: true

        PackageInspectionInfo(
            packageName = packageName,
            versionName = pkgInfo?.versionName,
            versionCode = pkgInfo?.let(::extractVersionCode) ?: 0L,
            apkSizeBytes = apkSize,
            apkPath = apkPath,
            isSystemApp = isSys
        )
    }

    suspend fun refreshInstallStates() = withContext(Dispatchers.IO) {
        val pmPackages = getInstalledPackagesCompat()
        val pmMap = pmPackages.associateBy { it.packageName }
        val pmDisabledSet = pmPackages
            .filter { it.applicationInfo?.enabled == false }
            .map { it.packageName }
            .toSet()

        val shizukuInstalled = if (executor.isReady()) {
            executor.listAllPackages(includeUninstalled = false).getOrNull()?.toSet() ?: emptySet()
        } else {
            emptySet()
        }

        val useShizuku = shizukuInstalled.isNotEmpty()
        val installedPackages: Set<String> = if (useShizuku) {
            shizukuInstalled
        } else {
            pmMap.keys
        }

        val disabledPackages: Set<String> = if (useShizuku) {
            executor.listDisabledPackages().getOrNull() ?: emptySet()
        } else {
            pmDisabledSet
        }

        if (installedPackages.isEmpty()) return@withContext

        val current = dao.getAllOnce()
        val currentMap = current.associateBy { it.packageName }

        val toDeleteNonPreset = mutableListOf<DebloatAppEntity>()
        for (app in current) {
            val installed = installedPackages.contains(app.packageName)
            val disabled = installed && disabledPackages.contains(app.packageName)
            val removedByApp = app.isRemovedByApp && !installed

            if (!app.isPreset && !installed && !app.isRemovedByApp) {
                toDeleteNonPreset.add(app)
                continue
            }

            if (installed != app.isInstalled ||
                disabled != app.isDisabled ||
                removedByApp != app.isRemovedByApp
            ) {
                dao.syncInstallState(app.packageName, installed, disabled, removedByApp)
            }
        }

        if (toDeleteNonPreset.isNotEmpty()) {
            dao.deleteAll(toDeleteNonPreset)
        }

        val pm = context.packageManager
        val newDiscovered = mutableListOf<DebloatAppEntity>()
        for (pkgName in installedPackages) {
            if (currentMap.containsKey(pkgName)) continue
            if (pkgName == context.packageName) continue

            val pkgInfo = pmMap[pkgName]
            val appInfo = pkgInfo?.applicationInfo
            val isSys = appInfo?.let { (it.flags and ApplicationInfo.FLAG_SYSTEM) != 0 } ?: true
            val label = appInfo?.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkgName
            val isCritical = HyperOsSafetyGuardrails.isCriticalUnsafe(pkgName)

            val category = when {
                isCritical -> CATEGORY_CORE_PROTECTED
                !isSys -> CATEGORY_USER_APPS
                else -> CATEGORY_OTHER_SYSTEM
            }

            newDiscovered.add(
                DebloatAppEntity(
                    packageName = pkgName,
                    name = label,
                    category = category,
                    manufacturer = if (HyperOsSafetyGuardrails.isXiaomiPackage(pkgName)) "Xiaomi" else "Android",
                    isInstalled = true,
                    isDisabled = disabledPackages.contains(pkgName),
                    isRemovedByApp = false,
                    isSelected = false,
                    isSystemApp = isSys,
                    isPreset = false
                )
            )
        }

        if (newDiscovered.isNotEmpty()) {
            dao.insertAll(newDiscovered)
        }
    }

    fun observeAll(): Flow<List<DebloatAppEntity>> = dao.observeAll()

    fun observeCategories(): Flow<List<String>> = dao.observeCategories()

    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        if (dao.count() > 0) return@withContext

        val raw = context.assets.open("debloat_presets.json").bufferedReader().use { it.readText() }
        val preset = json.decodeFromString<PresetRoot>(raw)

        val entities = preset.categories.flatMap { cat ->
            cat.apps.map { app ->
                DebloatAppEntity(
                    packageName = app.packageName,
                    name = app.name,
                    category = cat.category,
                    isInstalled = true,
                    isDisabled = false,
                    isRemovedByApp = false,
                    isSelected = false,
                    isSystemApp = isSystemAppPackage(app.packageName),
                    isPreset = true
                )
            }
        }
        dao.insertAll(entities)
    }

    // ---- Selection ----

    suspend fun toggleSelection(packageName: String, selected: Boolean) =
        dao.setSelected(packageName, selected)

    suspend fun setSelectionForPackages(packageNames: List<String>, selected: Boolean) {
        if (packageNames.isEmpty()) return
        packageNames.chunked(500).forEach { chunk ->
            dao.setSelectedForPackages(chunk, selected)
        }
    }

    suspend fun setCategorySelection(category: String, selected: Boolean) =
        dao.setSelectedForCategory(category, selected)

    suspend fun clearSelection() = dao.clearAllSelection()

    suspend fun getSelectedApps(): List<DebloatAppEntity> = dao.getSelected()

    // ---- Single & Batch Operations with Action Logging ----

    sealed class BatchOpResult {
        data class Progress(val completed: Int, val total: Int, val currentLabel: String) : BatchOpResult()
        data class Finished(val successCount: Int, val failureCount: Int, val failures: List<String>) : BatchOpResult()
    }

    data class BatchTaskRequest(
        val packageName: String,
        val appLabel: String,
        val action: PackageActionType,
        val previousState: String
    )

    private fun resolveAppState(app: DebloatAppEntity?): String {
        if (app == null) return "UNKNOWN"
        return when {
            !app.isInstalled -> "UNINSTALLED"
            app.isDisabled -> "DISABLED"
            else -> "INSTALLED"
        }
    }

    private fun targetStateForAction(action: PackageActionType): String = when (action) {
        PackageActionType.UNINSTALL_USER_0 -> "UNINSTALLED"
        PackageActionType.DISABLE_USER_0 -> "DISABLED"
        PackageActionType.ENABLE,
        PackageActionType.RESTORE_EXISTING -> "INSTALLED"
    }

    private suspend fun applyStateUpdateInDb(packageName: String, action: PackageActionType) {
        when (action) {
            PackageActionType.UNINSTALL_USER_0 -> dao.updateInstallState(
                packageName = packageName,
                isInstalled = false,
                isDisabled = false,
                isRemovedByApp = true
            )
            PackageActionType.DISABLE_USER_0 -> dao.updateInstallState(
                packageName = packageName,
                isInstalled = true,
                isDisabled = true,
                isRemovedByApp = false
            )
            PackageActionType.ENABLE,
            PackageActionType.RESTORE_EXISTING -> dao.updateInstallState(
                packageName = packageName,
                isInstalled = true,
                isDisabled = false,
                isRemovedByApp = false
            )
        }
    }

    suspend fun uninstallPackage(
        packageName: String,
        recordHistory: Boolean = true
    ): CommandExecutionResult = executeSingleAndSync(
        packageName = packageName,
        action = PackageActionType.UNINSTALL_USER_0,
        sessionTitlePrefix = "Uninstall",
        recordHistory = recordHistory
    )

    suspend fun disablePackage(
        packageName: String,
        recordHistory: Boolean = true
    ): CommandExecutionResult = executeSingleAndSync(
        packageName = packageName,
        action = PackageActionType.DISABLE_USER_0,
        sessionTitlePrefix = "Disable",
        recordHistory = recordHistory
    )

    suspend fun enablePackage(
        packageName: String,
        recordHistory: Boolean = true
    ): CommandExecutionResult = executeSingleAndSync(
        packageName = packageName,
        action = PackageActionType.ENABLE,
        sessionTitlePrefix = "Enable",
        recordHistory = recordHistory
    )

    suspend fun restorePackage(
        packageName: String,
        recordHistory: Boolean = true
    ): CommandExecutionResult = executeSingleAndSync(
        packageName = packageName,
        action = PackageActionType.RESTORE_EXISTING,
        sessionTitlePrefix = "Restore",
        recordHistory = recordHistory
    )

    private suspend fun executeSingleAndSync(
        packageName: String,
        action: PackageActionType,
        sessionTitlePrefix: String,
        recordHistory: Boolean
    ): CommandExecutionResult = withContext(Dispatchers.IO) {
        val app = dao.getAllOnce().find { it.packageName == packageName }
        val label = app?.name ?: packageName
        val prev = resolveAppState(app)

        val result = executor.executeSingle(packageName, action)
        val now = System.currentTimeMillis()
        val newState = if (result.isSuccess) targetStateForAction(action) else prev

        if (result.isSuccess) {
            applyStateUpdateInDb(packageName, action)
        }

        if (recordHistory) {
            historyRepository.recordSession(
                title = "$sessionTitlePrefix $label",
                logs = listOf(
                    ActionLogEntity(
                        sessionId = 0,
                        packageName = packageName,
                        appLabel = label,
                        actionType = action.name,
                        previousState = prev,
                        newState = newState,
                        isSuccess = result.isSuccess,
                        errorMessage = if (result.isSuccess) null else result.stderr.ifBlank { result.stdout },
                        timestamp = now
                    )
                )
            )
        }

        result
    }

    suspend fun uninstallSelected(onProgress: suspend (BatchOpResult.Progress) -> Unit): BatchOpResult.Finished =
        withContext(Dispatchers.IO) {
            val targets = dao.getSelected().filter { it.isInstalled }
            val requests = targets.map { app ->
                BatchTaskRequest(
                    packageName = app.packageName,
                    appLabel = app.name,
                    action = PackageActionType.UNINSTALL_USER_0,
                    previousState = resolveAppState(app)
                )
            }
            executeTaskBatch(
                sessionTitle = "Batch Uninstall (${targets.size} apps)",
                requests = requests,
                clearSelectionOnFailure = true,
                onProgress = onProgress
            )
        }

    suspend fun disableSelected(onProgress: suspend (BatchOpResult.Progress) -> Unit): BatchOpResult.Finished =
        withContext(Dispatchers.IO) {
            val targets = dao.getSelected().filter { it.isInstalled && !it.isDisabled }
            val requests = targets.map { app ->
                BatchTaskRequest(
                    packageName = app.packageName,
                    appLabel = app.name,
                    action = PackageActionType.DISABLE_USER_0,
                    previousState = resolveAppState(app)
                )
            }
            executeTaskBatch(
                sessionTitle = "Batch Disable (${targets.size} apps)",
                requests = requests,
                clearSelectionOnFailure = true,
                onProgress = onProgress
            )
        }

    suspend fun enableSelected(onProgress: suspend (BatchOpResult.Progress) -> Unit): BatchOpResult.Finished =
        withContext(Dispatchers.IO) {
            val targets = dao.getSelected().filter { it.isInstalled && it.isDisabled }
            val requests = targets.map { app ->
                BatchTaskRequest(
                    packageName = app.packageName,
                    appLabel = app.name,
                    action = PackageActionType.ENABLE,
                    previousState = resolveAppState(app)
                )
            }
            executeTaskBatch(
                sessionTitle = "Batch Enable (${targets.size} apps)",
                requests = requests,
                clearSelectionOnFailure = true,
                onProgress = onProgress
            )
        }

    suspend fun restoreSelected(onProgress: suspend (BatchOpResult.Progress) -> Unit): BatchOpResult.Finished =
        withContext(Dispatchers.IO) {
            val targets = dao.getSelected().filter { !it.isInstalled }
            val requests = targets.map { app ->
                BatchTaskRequest(
                    packageName = app.packageName,
                    appLabel = app.name,
                    action = PackageActionType.RESTORE_EXISTING,
                    previousState = resolveAppState(app)
                )
            }
            executeTaskBatch(
                sessionTitle = "Batch Restore (${targets.size} apps)",
                requests = requests,
                clearSelectionOnFailure = true,
                onProgress = onProgress
            )
        }

    suspend fun executeRollbackBatch(
        sessionId: Long,
        onProgress: suspend (BatchOpResult.Progress) -> Unit
    ): BatchOpResult.Finished = withContext(Dispatchers.IO) {
        val sessionWithLogs = historyRepository.getSessionWithLogs(sessionId)
            ?: return@withContext BatchOpResult.Finished(0, 0, emptyList())

        val requests = sessionWithLogs.logs
            .filter { it.isSuccess }
            .mapNotNull { log ->
                val invActionName = ActionInverter.invertAction(log.actionType)
                val actionType = runCatching { PackageActionType.valueOf(invActionName) }.getOrNull()
                    ?: return@mapNotNull null
                BatchTaskRequest(
                    packageName = log.packageName,
                    appLabel = log.appLabel,
                    action = actionType,
                    previousState = log.newState
                )
            }

        val finished = executeTaskBatch(
            sessionTitle = "Rollback of Session #$sessionId",
            requests = requests,
            clearSelectionOnFailure = false,
            onProgress = onProgress
        )

        if (finished.successCount > 0 || finished.failureCount > 0) {
            historyRepository.markSessionRolledBack(sessionId)
        }
        finished
    }

    suspend fun executeImportBatch(
        tasks: List<Pair<String, PackageActionType>>,
        onProgress: suspend (BatchOpResult.Progress) -> Unit
    ): BatchOpResult.Finished = withContext(Dispatchers.IO) {
        val appsByPkg = dao.getAllOnce().associateBy { it.packageName }
        val requests = tasks.map { (pkg, action) ->
            val entity = appsByPkg[pkg]
            BatchTaskRequest(
                packageName = pkg,
                appLabel = entity?.name?.takeIf { it.isNotBlank() } ?: pkg,
                action = action,
                previousState = resolveAppState(entity)
            )
        }
        executeTaskBatch(
            sessionTitle = "Imported Profile (${tasks.size} actions)",
            requests = requests,
            clearSelectionOnFailure = false,
            onProgress = onProgress
        )
    }

    private suspend fun executeTaskBatch(
        sessionTitle: String,
        requests: List<BatchTaskRequest>,
        clearSelectionOnFailure: Boolean,
        onProgress: suspend (BatchOpResult.Progress) -> Unit
    ): BatchOpResult.Finished {
        if (requests.isEmpty()) {
            return BatchOpResult.Finished(0, 0, emptyList())
        }

        var success = 0
        val failures = mutableListOf<String>()
        val logs = mutableListOf<ActionLogEntity>()

        executor.executeBatch(requests.map { it.packageName to it.action }).collect { progress ->
            val req = requests.getOrNull(progress.currentIndex) ?: return@collect
            onProgress(BatchOpResult.Progress(progress.currentIndex, progress.totalCount, req.appLabel))

            val result = progress.lastResult ?: return@collect
            val now = System.currentTimeMillis()

            if (result.isSuccess) {
                applyStateUpdateInDb(req.packageName, req.action)
                success++
                logs.add(
                    ActionLogEntity(
                        sessionId = 0,
                        packageName = req.packageName,
                        appLabel = req.appLabel,
                        actionType = req.action.name,
                        previousState = req.previousState,
                        newState = targetStateForAction(req.action),
                        isSuccess = true,
                        errorMessage = null,
                        timestamp = now
                    )
                )
            } else {
                if (clearSelectionOnFailure) {
                    dao.setSelected(req.packageName, false)
                }
                val err = result.stderr.ifBlank { result.stdout.ifBlank { "Unknown error" } }
                failures += "${req.appLabel}: $err"
                logs.add(
                    ActionLogEntity(
                        sessionId = 0,
                        packageName = req.packageName,
                        appLabel = req.appLabel,
                        actionType = req.action.name,
                        previousState = req.previousState,
                        newState = req.previousState,
                        isSuccess = false,
                        errorMessage = err,
                        timestamp = now
                    )
                )
            }
        }

        if (logs.isNotEmpty()) {
            historyRepository.recordSession(sessionTitle, logs)
        }

        return BatchOpResult.Finished(success, failures.size, failures)
    }

    // ---- Profile Export & Import Logic ----

    suspend fun buildExportProfile(): DebloatProfileDto = withContext(Dispatchers.IO) {
        val allApps = dao.getAllOnce()
        val entries = mutableListOf<ProfileEntryDto>()

        for (app in allApps) {
            if (app.isInstalled && app.isDisabled) {
                entries.add(ProfileEntryDto(packageName = app.packageName, action = "DISABLE_USER_0"))
            } else if (!app.isInstalled && app.isRemovedByApp) {
                entries.add(ProfileEntryDto(packageName = app.packageName, action = "UNINSTALL_USER_0"))
            }
        }

        val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        DebloatProfileDto(
            schemaVersion = 1,
            appVersion = "2.0.0",
            exportedAt = dateFormat.format(Date()),
            deviceInfo = ProfileDeviceInfo(
                manufacturer = Build.MANUFACTURER,
                model = Build.MODEL,
                androidSdk = Build.VERSION.SDK_INT,
                osVersion = "Android ${Build.VERSION.RELEASE}"
            ),
            entries = entries
        )
    }

    suspend fun syncWithRemote(): Result<Int> = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val remoteUrl =
                "https://raw.githubusercontent.com/AnasAbdullh/Debloat-HyperOS-App/main/app/src/main/assets/debloat_presets.json?nocache=${System.currentTimeMillis()}"
            connection = (URL(remoteUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
                useCaches = false
                defaultUseCaches = false
                setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate")
                setRequestProperty("Pragma", "no-cache")
            }

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val rawJson = connection.inputStream.bufferedReader().use { it.readText() }
                val remotePresets = json.decodeFromString<PresetRoot>(rawJson)

                val remoteAppsMap = mutableMapOf<String, Pair<String, String>>()
                remotePresets.categories.forEach { cat ->
                    cat.apps.forEach { app ->
                        remoteAppsMap[app.packageName] = Pair(app.name, cat.category)
                    }
                }

                val currentLocalApps = dao.getAllOnce()
                val currentLocalMap = currentLocalApps.associateBy { it.packageName }

                val toInsertOrUpdate = mutableListOf<DebloatAppEntity>()
                val toDelete = mutableListOf<DebloatAppEntity>()

                remoteAppsMap.forEach { (pkg, pair) ->
                    val (newName, newCat) = pair
                    val existing = currentLocalMap[pkg]

                    if (existing != null) {
                        if (existing.name != newName || existing.category != newCat || !existing.isPreset) {
                            toInsertOrUpdate.add(
                                existing.copy(name = newName, category = newCat, isPreset = true)
                            )
                        }
                    } else {
                        toInsertOrUpdate.add(
                            DebloatAppEntity(
                                packageName = pkg,
                                name = newName,
                                category = newCat,
                                isInstalled = true,
                                isDisabled = false,
                                isRemovedByApp = false,
                                isSelected = false,
                                isSystemApp = isSystemAppPackage(pkg),
                                isPreset = true
                            )
                        )
                    }
                }

                currentLocalApps.forEach { localApp ->
                    if (localApp.isPreset && !remoteAppsMap.containsKey(localApp.packageName)) {
                        toDelete.add(localApp)
                    }
                }

                if (toDelete.isNotEmpty()) {
                    dao.deleteAll(toDelete)
                }
                if (toInsertOrUpdate.isNotEmpty()) {
                    dao.insertAll(toInsertOrUpdate)
                }

                refreshInstallStates()

                val totalChanges = toInsertOrUpdate.size + toDelete.size
                Result.success(totalChanges)
            } else {
                Result.failure(Exception("HTTP error ${connection.responseCode}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }
}
