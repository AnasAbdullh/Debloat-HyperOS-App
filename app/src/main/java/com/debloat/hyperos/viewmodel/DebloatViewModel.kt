package com.debloat.hyperos.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.debloat.hyperos.core.executor.PackageActionType
import com.debloat.hyperos.core.safety.HyperOsSafetyGuardrails
import com.debloat.hyperos.core.safety.SafetyLevel
import com.debloat.hyperos.data.dao.SessionWithLogs
import com.debloat.hyperos.data.profile.ProfileSerializer
import com.debloat.hyperos.repository.ActionInverter
import com.debloat.hyperos.repository.DebloatRepository
import com.debloat.hyperos.shizuku.ShizukuManager
import com.debloat.hyperos.ui.components.ProfileImportPreviewUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

@OptIn(FlowPreview::class)
class DebloatViewModel(
    application: Application,
    private val repository: DebloatRepository
) : AndroidViewModel(application) {

    private val _isLoading = MutableStateFlow(true)
    private val _activeTab = MutableStateFlow(MainTab.INSTALLED)
    private val _activeChip = MutableStateFlow(FilterChipType.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _debouncedQuery = _searchQuery.debounce(250.milliseconds)
    private val _collapsedCategories = MutableStateFlow(setOf(DebloatRepository.CATEGORY_OTHER_SYSTEM))
    private val _versionCodes = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val _batchState = MutableStateFlow(BatchUiState())
    private val _inspectedPackage = MutableStateFlow<PackageDetailUi?>(null)
    private val _unsafeConfirmation = MutableStateFlow<UnsafeConfirmationRequest?>(null)
    private val _lastResultMessage = MutableStateFlow<String?>(null)

    private val _profileImportPreview = MutableStateFlow<ProfileImportPreviewUiState?>(null)
    val profileImportPreview: StateFlow<ProfileImportPreviewUiState?> = _profileImportPreview.asStateFlow()

    private val _pendingRollbackSessionId = MutableStateFlow<Long?>(null)
    private val _pendingImportSelection = MutableStateFlow<Map<String, Boolean>?>(null)

    val historySessions: StateFlow<List<SessionWithLogs>> = repository.historyRepository
        .observeHistory()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private data class BatchUiState(
        val inProgress: Boolean = false,
        val label: String = "",
        val completed: Int = 0,
        val total: Int = 0
    )

    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val uiState: StateFlow<DebloatUiState> = combine(
        combine(repository.observeAll(), _activeTab, _activeChip, ::Triple),
        combine(_debouncedQuery, _collapsedCategories, _versionCodes, ::Triple),
        combine(_batchState, ShizukuManager.connectionState, _isLoading, ::Triple),
        combine(_inspectedPackage, _unsafeConfirmation, _lastResultMessage, ::Triple)
    ) { (apps, tab, chip), (query, collapsed, versionCodes), (batch, shizukuState, loading), (inspected, unsafeReq, resultMsg) ->
        val hasQuery = query.isNotBlank()
        val hasSpecialChip = chip == FilterChipType.USER || chip == FilterChipType.UNSAFE

        val groups = apps.groupBy { it.category }.mapNotNull { (category, categoryApps) ->
            val filteredItems = categoryApps.mapNotNull { app ->
                if (!DebloatFilterEngine.matchesTab(app, tab)) return@mapNotNull null

                val meta = HyperOsSafetyGuardrails.getMetadata(app.packageName)
                val safety = HyperOsSafetyGuardrails.resolveSafetyLevel(app.packageName)
                val tracking = meta?.isTracking == true

                if (!DebloatFilterEngine.matchesChip(app, chip, safety, tracking)) return@mapNotNull null
                if (!DebloatFilterEngine.matchesSearch(app, query, meta)) return@mapNotNull null

                PackageItemUi(
                    packageName = app.packageName,
                    name = app.name,
                    category = app.category,
                    isInstalled = app.isInstalled,
                    isDisabled = app.isDisabled,
                    isSystemApp = app.isSystemApp,
                    isSelected = app.isSelected,
                    safetyLevel = safety,
                    isTracking = tracking,
                    versionCode = versionCodes[app.packageName] ?: 0L
                )
            }

            if (filteredItems.isEmpty()) return@mapNotNull null

            val expanded = hasQuery || hasSpecialChip || !collapsed.contains(category)
            CategoryAccordionUi(
                category = category,
                apps = filteredItems,
                totalInCategory = categoryApps.size,
                isExpanded = expanded,
                allSelected = filteredItems.all { it.isSelected }
            )
        }.sortedWith(compareBy<CategoryAccordionUi> { categorySortOrder(it.category) }.thenBy { it.category })

        val selectedInTabCount = apps.count { app ->
            app.isSelected && DebloatFilterEngine.matchesTab(app, tab)
        }

        val shizukuStatus = when {
            shizukuState is ShizukuManager.ConnectionState.PermissionGranted -> ShizukuStatus.CONNECTED
            shizukuState !is ShizukuManager.ConnectionState.Disconnected -> ShizukuStatus.GRANT_REQUIRED
            ShizukuManager.isShizukuInstalled(getApplication()) -> ShizukuStatus.STOPPED
            else -> ShizukuStatus.NOT_INSTALLED
        }

        DebloatUiState(
            isLoading = loading,
            groups = groups,
            activeTab = tab,
            activeChip = chip,
            selectedCount = selectedInTabCount,
            shizukuStatus = shizukuStatus,
            batchInProgress = batch.inProgress,
            batchProgressLabel = batch.label,
            batchProgressCompleted = batch.completed,
            batchProgressTotal = batch.total,
            inspectedPackage = inspected,
            unsafeConfirmation = unsafeReq,
            lastResultMessage = resultMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DebloatUiState()
    )

    init {
        viewModelScope.launch {
            repository.seedIfNeeded()
            if (ShizukuManager.hasPermission() && !ShizukuManager.testShellExecution()) {
                _lastResultMessage.value =
                    "Shizuku shell execution isn't working on this build — try updating Shizuku."
            }
            refreshFromDevice()
        }
    }

    fun refreshFromDevice() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.syncWithRemote()
                    .onSuccess { count ->
                        Log.d("RemoteSync", "Sync successful, updated/inserted: $count")
                    }
                    .onFailure { error ->
                        Log.e("RemoteSync", "Sync failed: ${error.message}", error)
                    }

                repository.refreshInstallStates()
                _versionCodes.value = repository.getInstalledVersionCodes()
            } catch (e: Exception) {
                Log.e("RemoteSync", "Unexpected refresh error: ${e.message}", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun setActiveTab(tab: MainTab) {
        if (_activeTab.value == tab) return
        _activeTab.value = tab
        viewModelScope.launch { repository.clearSelection() }
    }

    fun setActiveChip(chip: FilterChipType) {
        _activeChip.value = chip
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _activeChip.value = FilterChipType.ALL
    }

    fun toggleCategoryExpanded(category: String) {
        val current = _collapsedCategories.value
        _collapsedCategories.value = if (current.contains(category)) {
            current - category
        } else {
            current + category
        }
    }

    fun toggleAppSelection(packageName: String, selected: Boolean) {
        viewModelScope.launch {
            repository.toggleSelection(packageName, selected)
        }
    }

    fun toggleCategoryVisibleSelection(packageNames: List<String>, selected: Boolean) {
        viewModelScope.launch {
            repository.setSelectionForPackages(packageNames, selected)
        }
    }

    fun clearSelection() {
        viewModelScope.launch {
            repository.clearSelection()
        }
    }

    fun requestShizukuPermission() {
        ShizukuManager.requestPermission()
    }

    fun openPackageDetail(item: PackageItemUi) {
        val meta = HyperOsSafetyGuardrails.getMetadata(item.packageName)
        val fallbackEn = when (item.safetyLevel) {
            SafetyLevel.UNSAFE -> "Critical system component required for normal HyperOS operation."
            SafetyLevel.UNKNOWN -> if (item.isSystemApp) {
                "System package not listed in the curated bloatware database. Inspect carefully before modifying."
            } else {
                "User-installed application."
            }
            else -> "Pre-installed HyperOS or OEM component."
        }
        val fallbackAr = when (item.safetyLevel) {
            SafetyLevel.UNSAFE -> "مكوّن نظام حرج ضروري لاستقرار وإقلاع نظام HyperOS."
            SafetyLevel.UNKNOWN -> if (item.isSystemApp) {
                "حزمة نظام غير مدرجة في قاعدة بيانات التطبيقات الموصى بها. افحصها بعناية قبل التعديل."
            } else {
                "تطبيق مثبت من قِبل المستخدم."
            }
            else -> "تطبيق أو خدمة مثبتة مسبقاً ضمن النظام."
        }

        _inspectedPackage.value = PackageDetailUi(
            packageName = item.packageName,
            name = item.name,
            category = item.category,
            isInstalled = item.isInstalled,
            isDisabled = item.isDisabled,
            isSystemApp = item.isSystemApp,
            safetyLevel = item.safetyLevel,
            isTracking = item.isTracking,
            descriptionEn = meta?.descriptionEn ?: fallbackEn,
            descriptionAr = meta?.descriptionAr ?: fallbackAr,
            dependencies = meta?.dependencies,
            versionName = null,
            versionCode = item.versionCode,
            apkSizeBytes = null,
            apkPath = null,
            unsafeConsequenceEn = meta?.unsafeConsequenceEn,
            unsafeConsequenceAr = meta?.unsafeConsequenceAr
        )

        viewModelScope.launch {
            val inspected = repository.inspectPackage(item.packageName)
            _inspectedPackage.value = _inspectedPackage.value?.let { current ->
                if (current.packageName == item.packageName) {
                    current.copy(
                        versionName = inspected.versionName,
                        versionCode = inspected.versionCode,
                        apkSizeBytes = inspected.apkSizeBytes,
                        apkPath = inspected.apkPath,
                        isSystemApp = if (item.isInstalled) inspected.isSystemApp else current.isSystemApp
                    )
                } else {
                    current
                }
            }
        }
    }

    fun dismissPackageDetail() {
        _inspectedPackage.value = null
    }

    fun requestBatchAction(action: PackageAction) {
        if (_batchState.value.inProgress) return
        if (!ensureShizukuReady()) return

        viewModelScope.launch {
            val currentTab = _activeTab.value
            val targets = repository.getSelectedApps().filter { DebloatFilterEngine.matchesTab(it, currentTab) }
            if (targets.isEmpty()) return@launch

            val unsafeTargets = DebloatFilterEngine.findUnsafeForAction(
                targetPackages = targets.map { it.packageName },
                action = action
            )
            if (unsafeTargets.isNotEmpty()) {
                _unsafeConfirmation.value = UnsafeConfirmationRequest(
                    action = action,
                    unsafePackages = unsafeTargets,
                    totalTargetCount = targets.size,
                    singlePackageName = null
                )
                return@launch
            }

            executeBatchInternal(action)
        }
    }

    fun requestSinglePackageAction(packageName: String, action: PackageAction) {
        if (_batchState.value.inProgress) return
        if (!ensureShizukuReady()) return

        val unsafeTargets = DebloatFilterEngine.findUnsafeForAction(
            targetPackages = listOf(packageName),
            action = action
        )
        if (unsafeTargets.isNotEmpty()) {
            _unsafeConfirmation.value = UnsafeConfirmationRequest(
                action = action,
                unsafePackages = unsafeTargets,
                totalTargetCount = 1,
                singlePackageName = packageName
            )
            return
        }

        executeSingleInternal(packageName, action)
    }

    fun confirmUnsafeAction() {
        val pending = _unsafeConfirmation.value ?: return
        _unsafeConfirmation.value = null
        if (!ensureShizukuReady()) return

        val pendingRollbackId = _pendingRollbackSessionId.value
        val pendingImportSel = _pendingImportSelection.value

        when {
            pendingRollbackId != null -> {
                _pendingRollbackSessionId.value = null
                executeRollbackInternal(pendingRollbackId)
            }
            pendingImportSel != null -> {
                _pendingImportSelection.value = null
                executeImportInternal(pendingImportSel)
            }
            pending.singlePackageName != null -> {
                executeSingleInternal(pending.singlePackageName, pending.action)
            }
            else -> {
                viewModelScope.launch { executeBatchInternal(pending.action) }
            }
        }
    }

    fun dismissUnsafeConfirmation() {
        _unsafeConfirmation.value = null
        _pendingRollbackSessionId.value = null
        _pendingImportSelection.value = null
    }

    private fun ensureShizukuReady(): Boolean {
        val status = uiState.value.shizukuStatus
        if (status != ShizukuStatus.CONNECTED) {
            _lastResultMessage.value =
                "Action failed: Shizuku permission required. Tap the status pill above."
            return false
        }
        return true
    }

    private suspend fun executeBatchInternal(action: PackageAction) {
        _batchState.value = BatchUiState(inProgress = true, total = 0, completed = 0)
        try {
            val onProgress: suspend (DebloatRepository.BatchOpResult.Progress) -> Unit = { progress ->
                _batchState.value = BatchUiState(
                    inProgress = true,
                    label = progress.currentLabel,
                    completed = progress.completed,
                    total = progress.total
                )
            }

            val finished = when (action) {
                PackageAction.UNINSTALL -> repository.uninstallSelected(onProgress)
                PackageAction.DISABLE -> repository.disableSelected(onProgress)
                PackageAction.ENABLE -> repository.enableSelected(onProgress)
                PackageAction.RESTORE -> repository.restoreSelected(onProgress)
            }

            val succeeded = finished.successCount
            val failed = finished.failureCount
            _lastResultMessage.value = when {
                failed == 0 -> "$succeeded succeeded"
                succeeded == 0 -> when (action) {
                    PackageAction.RESTORE -> "Restore failed: APK not found in system ROM"
                    PackageAction.ENABLE -> "Enable failed: System restriction"
                    PackageAction.DISABLE -> "Disable failed: Package protected"
                    PackageAction.UNINSTALL -> "Uninstall failed: Package is system-protected"
                }
                else -> "$succeeded succeeded, $failed failed"
            }
        } catch (e: Exception) {
            _lastResultMessage.value = "Operation failed unexpectedly: ${e.message}"
        } finally {
            _batchState.value = BatchUiState()
        }
    }

    private fun executeSingleInternal(packageName: String, action: PackageAction) {
        viewModelScope.launch {
            _batchState.value = BatchUiState(inProgress = true, label = packageName, completed = 0, total = 1)
            try {
                val res = when (action) {
                    PackageAction.UNINSTALL -> repository.uninstallPackage(packageName)
                    PackageAction.DISABLE -> repository.disablePackage(packageName)
                    PackageAction.ENABLE -> repository.enablePackage(packageName)
                    PackageAction.RESTORE -> repository.restorePackage(packageName)
                }
                if (res.isSuccess) {
                    _inspectedPackage.value = null
                    _lastResultMessage.value = when (action) {
                        PackageAction.UNINSTALL -> "Uninstalled $packageName"
                        PackageAction.DISABLE -> "Disabled $packageName"
                        PackageAction.ENABLE -> "Enabled $packageName"
                        PackageAction.RESTORE -> "Restored $packageName"
                    }
                } else {
                    _lastResultMessage.value = res.stderr.ifBlank { "Action failed (exit ${res.exitCode})" }
                }
            } catch (e: Exception) {
                _lastResultMessage.value = "Operation failed unexpectedly: ${e.message}"
            } finally {
                _batchState.value = BatchUiState()
            }
        }
    }

    // ---- History & Rollback ----

    fun rollbackSession(sessionId: Long) {
        if (_batchState.value.inProgress) return
        if (!ensureShizukuReady()) return

        viewModelScope.launch {
            val sessionWithLogs = repository.historyRepository.getSessionWithLogs(sessionId) ?: return@launch
            val successLogs = sessionWithLogs.logs.filter { it.isSuccess }
            if (successLogs.isEmpty()) return@launch

            val unsafeRollbackTargets = successLogs.filter { log ->
                val invAction = ActionInverter.invertAction(log.actionType)
                (invAction == "UNINSTALL_USER_0" || invAction == "DISABLE_USER_0") &&
                        HyperOsSafetyGuardrails.resolveSafetyLevel(log.packageName) == SafetyLevel.UNSAFE
            }.map { it.packageName }

            if (unsafeRollbackTargets.isNotEmpty()) {
                val unsafeMeta = HyperOsSafetyGuardrails.findUnsafeTargets(unsafeRollbackTargets)
                _pendingRollbackSessionId.value = sessionId
                _unsafeConfirmation.value = UnsafeConfirmationRequest(
                    action = PackageAction.UNINSTALL,
                    unsafePackages = unsafeMeta,
                    totalTargetCount = successLogs.size,
                    singlePackageName = null
                )
                return@launch
            }

            executeRollbackInternal(sessionId)
        }
    }

    private fun executeRollbackInternal(sessionId: Long) {
        viewModelScope.launch {
            _batchState.value = BatchUiState(inProgress = true, label = "Rollback", completed = 0, total = 0)
            try {
                val finished = repository.executeRollbackBatch(sessionId) { progress ->
                    _batchState.value = BatchUiState(
                        inProgress = true,
                        label = progress.currentLabel,
                        completed = progress.completed,
                        total = progress.total
                    )
                }
                _lastResultMessage.value = when {
                    finished.failureCount == 0 ->
                        "Session rolled back successfully (${finished.successCount} restored)"
                    finished.successCount == 0 ->
                        "Rollback failed (${finished.failureCount} failed)"
                    else ->
                        "Session rolled back (${finished.successCount} succeeded, ${finished.failureCount} failed)"
                }
            } catch (e: Exception) {
                _lastResultMessage.value = "Rollback failed: ${e.message}"
            } finally {
                _batchState.value = BatchUiState()
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.historyRepository.clearHistory()
            _lastResultMessage.value = "History cleared"
        }
    }

    // ---- Profile Export & Import ----

    fun exportProfile(uri: Uri) {
        viewModelScope.launch {
            try {
                val profile = repository.buildExportProfile()
                if (profile.entries.isEmpty()) {
                    _lastResultMessage.value = "No modified or uninstalled apps to export"
                    return@launch
                }
                withContext(Dispatchers.IO) {
                    val outputStream = getApplication<Application>().contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("Unable to open output stream for selected file")
                    outputStream.use { stream ->
                        ProfileSerializer.serializeToStream(profile, stream)
                    }
                }
                _lastResultMessage.value = "Profile exported successfully (${profile.entries.size} apps)"
            } catch (e: Exception) {
                _lastResultMessage.value = "Export failed: ${e.message}"
            }
        }
    }

    fun parseProfileForImport(uri: Uri) {
        viewModelScope.launch {
            try {
                val profile = withContext(Dispatchers.IO) {
                    val inputStream = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("Unable to open input stream for selected file")
                    inputStream.use { stream ->
                        ProfileSerializer.deserializeFromStream(stream)
                    }
                }
                _profileImportPreview.value = buildImportPreviewState(profile)
            } catch (e: Exception) {
                _lastResultMessage.value = "Invalid or corrupted profile JSON file"
            }
        }
    }

    private suspend fun buildImportPreviewState(
        profile: com.debloat.hyperos.data.profile.DebloatProfileDto
    ): ProfileImportPreviewUiState {
        val installedPackages = repository.getInstalledVersionCodes().keys
        val roomAppsByPackage = repository.getAllAppsOnce().associateBy { it.packageName }
        return ImportPreviewClassifier.classify(
            profile = profile,
            installedPackages = installedPackages,
            roomAppsByPackage = roomAppsByPackage
        )
    }

    fun applyImportedProfile(selectedPackages: Map<String, Boolean>) {
        if (_batchState.value.inProgress) return
        if (!ensureShizukuReady()) return

        val checkedPackages = selectedPackages.filter { it.value }.keys
        if (checkedPackages.isEmpty()) {
            _profileImportPreview.value = null
            return
        }

        val preview = _profileImportPreview.value ?: return
        val unsafeChecked = preview.readyItems
            .filter { checkedPackages.contains(it.packageName) && it.isUnsafe }
            .map { it.packageName }

        if (unsafeChecked.isNotEmpty()) {
            val unsafeMeta = HyperOsSafetyGuardrails.findUnsafeTargets(unsafeChecked)
            _pendingImportSelection.value = selectedPackages
            _unsafeConfirmation.value = UnsafeConfirmationRequest(
                action = PackageAction.UNINSTALL,
                unsafePackages = unsafeMeta,
                totalTargetCount = checkedPackages.size,
                singlePackageName = null
            )
            return
        }

        executeImportInternal(selectedPackages)
    }

    private fun executeImportInternal(selectedPackages: Map<String, Boolean>) {
        val preview = _profileImportPreview.value ?: return
        _profileImportPreview.value = null

        viewModelScope.launch {
            val tasks = preview.readyItems
                .filter { selectedPackages[it.packageName] == true }
                .mapNotNull { item ->
                    val actionType = runCatching { PackageActionType.valueOf(item.actionType) }.getOrNull()
                        ?: return@mapNotNull null
                    item.packageName to actionType
                }

            if (tasks.isEmpty()) return@launch

            _batchState.value = BatchUiState(
                inProgress = true,
                label = "Import Profile",
                completed = 0,
                total = tasks.size
            )
            try {
                val finished = repository.executeImportBatch(tasks) { progress ->
                    _batchState.value = BatchUiState(
                        inProgress = true,
                        label = progress.currentLabel,
                        completed = progress.completed,
                        total = progress.total
                    )
                }
                _lastResultMessage.value = if (finished.failureCount == 0) {
                    "Profile applied successfully (${finished.successCount} actions executed)"
                } else {
                    "Profile applied (${finished.successCount} succeeded, ${finished.failureCount} failed)"
                }
            } catch (e: Exception) {
                _lastResultMessage.value = "Profile import failed: ${e.message}"
            } finally {
                _batchState.value = BatchUiState()
            }
        }
    }

    fun dismissImportPreview() {
        _profileImportPreview.value = null
    }

    fun consumeResultMessage() {
        _lastResultMessage.value = null
    }

    private fun categorySortOrder(category: String): Int = when (category) {
        DebloatRepository.CATEGORY_USER_APPS -> 1
        DebloatRepository.CATEGORY_CORE_PROTECTED -> 2
        DebloatRepository.CATEGORY_OTHER_SYSTEM -> 3
        else -> 0
    }
}
