package com.debloat.hyperos.core.executor

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.DeadObjectException
import android.os.IBinder
import android.os.RemoteException
import com.debloat.hyperos.shizuku.ShizukuManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

/**
 * [PackageCommandExecutor] backed by a persistent Shizuku [PackageShellUserService]
 * over AIDL, with automatic fallback to [ShizukuManager.exec] if `bindUserService`
 * is unsupported or blocked on an OEM ROM.
 */
class ShizukuUserServiceExecutor(
    context: Context
) : PackageCommandExecutor {

    private val appContext = context.applicationContext
    private val bindMutex = Mutex()

    @Volatile
    private var shellService: IPackageShellService? = null

    @Volatile
    private var activeConnection: ServiceConnection? = null

    @Volatile
    private var pendingBindDeferred: CompletableDeferred<IPackageShellService?>? = null

    @Volatile
    private var userServiceBindFailed = false

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        clearServiceReference()
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        userServiceBindFailed = false
    }

    init {
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
    }

    fun teardown() {
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        val conn = activeConnection
        clearServiceReference()
        if (conn != null) {
            runCatching {
                Shizuku.unbindUserService(createUserServiceArgs(), conn, true)
            }
        }
    }

    private fun clearServiceReference() {
        shellService = null
        activeConnection = null
        pendingBindDeferred?.complete(null)
        pendingBindDeferred = null
    }

    private fun getAppVersionCode(): Int {
        return try {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.packageManager.getPackageInfo(
                    appContext.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                appContext.packageManager.getPackageInfo(appContext.packageName, 0)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode
            }
        } catch (_: Throwable) {
            1
        }
    }

    private fun createUserServiceArgs(): Shizuku.UserServiceArgs {
        val isDebuggable = (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        return Shizuku.UserServiceArgs(
            ComponentName(appContext.packageName, PackageShellUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("shell")
            .debuggable(isDebuggable)
            .version(getAppVersionCode())
    }

    private suspend fun getOrBindUserService(): IPackageShellService? {
        val existing = shellService
        if (existing != null && existing.asBinder().isBinderAlive) {
            return existing
        }
        if (userServiceBindFailed || !ShizukuManager.hasPermission()) {
            return null
        }

        return bindMutex.withLock {
            val recheck = shellService
            if (recheck != null && recheck.asBinder().isBinderAlive) {
                return@withLock recheck
            }
            if (userServiceBindFailed || !ShizukuManager.hasPermission()) {
                return@withLock null
            }

            val deferred = CompletableDeferred<IPackageShellService?>()
            pendingBindDeferred = deferred

            val connection = object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                    val resolved = binder?.let { IPackageShellService.Stub.asInterface(it) }
                    shellService = resolved
                    if (pendingBindDeferred === deferred) {
                        pendingBindDeferred = null
                    }
                    deferred.complete(resolved)
                }

                override fun onServiceDisconnected(name: ComponentName?) {
                    shellService = null
                    activeConnection = null
                    if (pendingBindDeferred === deferred) {
                        pendingBindDeferred = null
                    }
                    deferred.complete(null)
                }
            }

            activeConnection = connection
            try {
                Shizuku.bindUserService(createUserServiceArgs(), connection)
            } catch (_: Throwable) {
                clearServiceReference()
                userServiceBindFailed = true
                return@withLock null
            }

            val bound = withTimeoutOrNull(USER_SERVICE_BIND_TIMEOUT_MS) {
                deferred.await()
            }
            if (bound == null) {
                clearServiceReference()
                userServiceBindFailed = true
            }
            bound
        }
    }

    override suspend fun isReady(): Boolean = ShizukuManager.hasPermission()

    override suspend fun listAllPackages(includeUninstalled: Boolean): Result<List<String>> =
        withContext(Dispatchers.IO) {
            if (!isReady()) {
                return@withContext Result.failure(IllegalStateException("Shizuku permission not granted"))
            }
            val cmd = if (includeUninstalled) {
                "pm list packages -u --user 0"
            } else {
                "pm list packages --user 0"
            }
            val (exitCode, stdout, stderr) = runShellCommand(cmd)
            if (exitCode != 0) {
                return@withContext Result.failure(IllegalStateException(stderr.ifBlank { "pm list packages failed (exit $exitCode)" }))
            }
            Result.success(parsePackageListOutput(stdout).toList())
        }

    override suspend fun listDisabledPackages(): Result<Set<String>> =
        withContext(Dispatchers.IO) {
            if (!isReady()) {
                return@withContext Result.failure(IllegalStateException("Shizuku permission not granted"))
            }
            val (exitCode, stdout, stderr) = runShellCommand("pm list packages -d --user 0")
            if (exitCode != 0) {
                return@withContext Result.failure(IllegalStateException(stderr.ifBlank { "pm list packages -d failed (exit $exitCode)" }))
            }
            Result.success(parsePackageListOutput(stdout))
        }

    override suspend fun executeSingle(
        packageName: String,
        action: PackageActionType
    ): CommandExecutionResult = withContext(Dispatchers.IO) {
        if (!PackageCommandUtils.isValidPackageName(packageName)) {
            return@withContext CommandExecutionResult(
                packageName = packageName,
                action = action,
                isSuccess = false,
                exitCode = -1,
                stderr = "Invalid package name: $packageName"
            )
        }
        if (!isReady()) {
            return@withContext CommandExecutionResult(
                packageName = packageName,
                action = action,
                isSuccess = false,
                exitCode = -1,
                stderr = "Shizuku permission not granted"
            )
        }

        val cmd = PackageCommandUtils.toShellCommand(packageName, action)
        val (exitCode, stdout, stderr) = runShellCommand(cmd)
        CommandExecutionResult(
            packageName = packageName,
            action = action,
            isSuccess = exitCode == 0,
            exitCode = exitCode,
            stdout = stdout,
            stderr = stderr
        )
    }

    override fun executeBatch(
        tasks: List<Pair<String, PackageActionType>>
    ): Flow<BatchProgress> = flow {
        val total = tasks.size
        for ((index, task) in tasks.withIndex()) {
            val (packageName, action) = task

            if (!PackageCommandUtils.isValidPackageName(packageName)) {
                emit(
                    BatchProgress(
                        currentIndex = index,
                        totalCount = total,
                        currentPackage = packageName,
                        lastResult = CommandExecutionResult(
                            packageName = packageName,
                            action = action,
                            isSuccess = false,
                            exitCode = -1,
                            stderr = "Invalid package name: $packageName"
                        )
                    )
                )
                continue
            }

            if (!ShizukuManager.hasPermission()) {
                // Shizuku binder died or permission lost mid-batch: abort cleanly
                // so caller can persist any partial successes already achieved.
                break
            }

            val cmd = PackageCommandUtils.toShellCommand(packageName, action)
            val result = executeBatchItemCommand(packageName, action, cmd)
            if (result == null) {
                // Shizuku binder itself became unreachable mid-batch.
                break
            }

            emit(
                BatchProgress(
                    currentIndex = index,
                    totalCount = total,
                    currentPackage = packageName,
                    lastResult = result
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun executeBatchItemCommand(
        packageName: String,
        action: PackageActionType,
        cmd: String
    ): CommandExecutionResult? {
        val service = getOrBindUserService()
        if (service != null) {
            try {
                val raw = service.executeCommand(cmd)
                val (exitCode, output) = parseServiceResponse(raw)
                return CommandExecutionResult(
                    packageName = packageName,
                    action = action,
                    isSuccess = exitCode == 0,
                    exitCode = exitCode,
                    stdout = if (exitCode == 0) output else "",
                    stderr = if (exitCode == 0) "" else output
                )
            } catch (_: DeadObjectException) {
                clearServiceReference()
                if (!ShizukuManager.hasPermission()) return null
            } catch (_: RemoteException) {
                clearServiceReference()
                if (!ShizukuManager.hasPermission()) return null
            } catch (_: Throwable) {
                clearServiceReference()
            }
        }

        if (!ShizukuManager.hasPermission()) return null

        val fallback = ShizukuManager.exec(cmd)
        return CommandExecutionResult(
            packageName = packageName,
            action = action,
            isSuccess = fallback.isSuccess,
            exitCode = fallback.exitCode,
            stdout = fallback.stdout,
            stderr = fallback.stderr
        )
    }

    private suspend fun runShellCommand(cmd: String): Triple<Int, String, String> {
        val service = getOrBindUserService()
        if (service != null) {
            try {
                val raw = service.executeCommand(cmd)
                val (exitCode, output) = parseServiceResponse(raw)
                return Triple(
                    exitCode,
                    if (exitCode == 0) output else "",
                    if (exitCode == 0) "" else output
                )
            } catch (_: DeadObjectException) {
                clearServiceReference()
            } catch (_: RemoteException) {
                clearServiceReference()
            } catch (_: Throwable) {
                clearServiceReference()
            }
        }

        val fallback = ShizukuManager.exec(cmd)
        return Triple(fallback.exitCode, fallback.stdout, fallback.stderr)
    }

    private fun parseServiceResponse(raw: String?): Pair<Int, String> {
        if (raw.isNullOrEmpty()) return -1 to "Empty response from UserService"
        val newlineIndex = raw.indexOf('\n')
        return if (newlineIndex == -1) {
            (raw.trim().toIntOrNull() ?: -1) to ""
        } else {
            val code = raw.substring(0, newlineIndex).trim().toIntOrNull() ?: -1
            val output = raw.substring(newlineIndex + 1).trim()
            code to output
        }
    }

    private fun parsePackageListOutput(stdout: String): Set<String> {
        return stdout.lineSequence()
            .mapNotNull { line ->
                val trimmed = line.trim()
                if (trimmed.startsWith("package:")) trimmed.removePrefix("package:") else null
            }
            .toSet()
    }

    companion object {
        private const val USER_SERVICE_BIND_TIMEOUT_MS = 4_000L
    }
}
