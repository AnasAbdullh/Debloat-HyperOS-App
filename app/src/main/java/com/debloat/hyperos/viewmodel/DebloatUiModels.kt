package com.debloat.hyperos.viewmodel

import androidx.compose.runtime.Immutable
import com.debloat.hyperos.core.executor.PackageCommandUtils
import com.debloat.hyperos.core.safety.HyperOsSafetyGuardrails
import com.debloat.hyperos.core.safety.PackageSafetyMetadata
import com.debloat.hyperos.core.safety.SafetyLevel
import com.debloat.hyperos.data.entity.DebloatAppEntity
import com.debloat.hyperos.data.profile.DebloatProfileDto
import com.debloat.hyperos.ui.components.ProfileImportItemUi
import com.debloat.hyperos.ui.components.ProfileImportPreviewUiState

enum class MainTab {
    INSTALLED,
    DISABLED,
    REMOVED
}

enum class FilterChipType {
    ALL,
    SAFE,
    TRACKING,
    XIAOMI,
    GOOGLE,
    USER,
    UNSAFE
}

enum class PackageAction {
    UNINSTALL,
    DISABLE,
    ENABLE,
    RESTORE
}

enum class ShizukuStatus {
    CONNECTED,
    GRANT_REQUIRED,
    STOPPED,
    NOT_INSTALLED
}

@Immutable
data class PackageItemUi(
    val packageName: String,
    val name: String,
    val category: String,
    val isInstalled: Boolean,
    val isDisabled: Boolean,
    val isSystemApp: Boolean,
    val isSelected: Boolean,
    val safetyLevel: SafetyLevel,
    val isTracking: Boolean,
    val versionCode: Long
)

@Immutable
data class CategoryAccordionUi(
    val category: String,
    val apps: List<PackageItemUi>,
    val totalInCategory: Int,
    val isExpanded: Boolean,
    val allSelected: Boolean
)

@Immutable
data class PackageDetailUi(
    val packageName: String,
    val name: String,
    val category: String,
    val isInstalled: Boolean,
    val isDisabled: Boolean,
    val isSystemApp: Boolean,
    val safetyLevel: SafetyLevel,
    val isTracking: Boolean,
    val descriptionEn: String,
    val descriptionAr: String,
    val dependencies: String?,
    val versionName: String?,
    val versionCode: Long,
    val apkSizeBytes: Long?,
    val apkPath: String?,
    val unsafeConsequenceEn: String?,
    val unsafeConsequenceAr: String?
)

@Immutable
data class UnsafeConfirmationRequest(
    val action: PackageAction,
    val unsafePackages: List<PackageSafetyMetadata>,
    val totalTargetCount: Int,
    val singlePackageName: String? = null
)

@Immutable
data class DebloatUiState(
    val isLoading: Boolean = true,
    val groups: List<CategoryAccordionUi> = emptyList(),
    val activeTab: MainTab = MainTab.INSTALLED,
    val activeChip: FilterChipType = FilterChipType.ALL,
    val selectedCount: Int = 0,
    val shizukuStatus: ShizukuStatus = ShizukuStatus.STOPPED,
    val batchInProgress: Boolean = false,
    val batchProgressLabel: String = "",
    val batchProgressCompleted: Int = 0,
    val batchProgressTotal: Int = 0,
    val inspectedPackage: PackageDetailUi? = null,
    val unsafeConfirmation: UnsafeConfirmationRequest? = null,
    val lastResultMessage: String? = null
)

object DebloatFilterEngine {

    fun matchesTab(app: DebloatAppEntity, tab: MainTab): Boolean = when (tab) {
        MainTab.INSTALLED -> app.isInstalled && !app.isDisabled
        MainTab.DISABLED -> app.isInstalled && app.isDisabled
        MainTab.REMOVED -> !app.isInstalled
    }

    fun matchesChip(
        app: DebloatAppEntity,
        chip: FilterChipType,
        safetyLevel: SafetyLevel,
        isTracking: Boolean
    ): Boolean = when (chip) {
        FilterChipType.ALL -> true
        FilterChipType.SAFE -> safetyLevel == SafetyLevel.RECOMMENDED
        FilterChipType.TRACKING -> isTracking
        FilterChipType.XIAOMI -> HyperOsSafetyGuardrails.isXiaomiPackage(app.packageName)
        FilterChipType.GOOGLE -> HyperOsSafetyGuardrails.isGooglePackage(app.packageName)
        FilterChipType.USER -> !app.isSystemApp
        FilterChipType.UNSAFE -> safetyLevel == SafetyLevel.UNSAFE
    }

    fun matchesSearch(
        app: DebloatAppEntity,
        query: String,
        metadata: PackageSafetyMetadata?
    ): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true
        return app.name.contains(trimmed, ignoreCase = true) ||
            app.packageName.contains(trimmed, ignoreCase = true) ||
            (metadata?.descriptionEn?.contains(trimmed, ignoreCase = true) == true) ||
            (metadata?.descriptionAr?.contains(trimmed, ignoreCase = true) == true)
    }

    fun findUnsafeForAction(
        targetPackages: Collection<String>,
        action: PackageAction
    ): List<PackageSafetyMetadata> {
        if (action == PackageAction.ENABLE || action == PackageAction.RESTORE) {
            return emptyList()
        }
        return HyperOsSafetyGuardrails.findUnsafeTargets(targetPackages)
    }
}

object ImportPreviewClassifier {

    fun classify(
        profile: DebloatProfileDto,
        installedPackages: Set<String>,
        roomAppsByPackage: Map<String, DebloatAppEntity>
    ): ProfileImportPreviewUiState {
        val readyList = mutableListOf<ProfileImportItemUi>()
        val alreadyTargetList = mutableListOf<Pair<String, String>>()
        val missingList = mutableListOf<String>()
        var hasUnsafe = false

        profile.entries.forEach { entry ->
            val pkg = entry.packageName
            if (!PackageCommandUtils.isValidPackageName(pkg)) {
                missingList.add(pkg)
                return@forEach
            }

            val roomApp = roomAppsByPackage[pkg]
            val label = roomApp?.name?.takeIf { it.isNotBlank() } ?: pkg
            val isInstalled = installedPackages.contains(pkg)
            val isDisabled = isInstalled && (roomApp?.isDisabled == true)
            val isUnsafePackage = HyperOsSafetyGuardrails.resolveSafetyLevel(pkg) == SafetyLevel.UNSAFE

            when (entry.action) {
                "UNINSTALL_USER_0" -> {
                    if (!isInstalled) {
                        alreadyTargetList.add(pkg to label)
                    } else {
                        if (isUnsafePackage) hasUnsafe = true
                        readyList.add(
                            ProfileImportItemUi(
                                packageName = pkg,
                                appLabel = label,
                                actionType = entry.action,
                                isUnsafe = isUnsafePackage,
                                defaultSelected = !isUnsafePackage
                            )
                        )
                    }
                }

                "DISABLE_USER_0" -> {
                    if (isDisabled) {
                        alreadyTargetList.add(pkg to label)
                    } else if (isInstalled) {
                        if (isUnsafePackage) hasUnsafe = true
                        readyList.add(
                            ProfileImportItemUi(
                                packageName = pkg,
                                appLabel = label,
                                actionType = entry.action,
                                isUnsafe = isUnsafePackage,
                                defaultSelected = !isUnsafePackage
                            )
                        )
                    } else {
                        missingList.add(pkg)
                    }
                }

                "ENABLE" -> {
                    if (isInstalled && !isDisabled) {
                        alreadyTargetList.add(pkg to label)
                    } else if (isDisabled) {
                        readyList.add(
                            ProfileImportItemUi(
                                packageName = pkg,
                                appLabel = label,
                                actionType = entry.action,
                                isUnsafe = false,
                                defaultSelected = true
                            )
                        )
                    } else {
                        missingList.add(pkg)
                    }
                }

                "RESTORE_EXISTING" -> {
                    if (isInstalled) {
                        alreadyTargetList.add(pkg to label)
                    } else if (roomApp != null) {
                        readyList.add(
                            ProfileImportItemUi(
                                packageName = pkg,
                                appLabel = label,
                                actionType = entry.action,
                                isUnsafe = false,
                                defaultSelected = true
                            )
                        )
                    } else {
                        missingList.add(pkg)
                    }
                }

                else -> missingList.add(pkg)
            }
        }

        return ProfileImportPreviewUiState(
            readyItems = readyList,
            alreadyTargetItems = alreadyTargetList,
            missingItems = missingList,
            hasUnsafe = hasUnsafe
        )
    }
}
