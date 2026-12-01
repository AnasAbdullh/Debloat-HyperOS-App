package com.debloat.hyperos.core.executor

import kotlinx.coroutines.flow.Flow

enum class PackageActionType {
    UNINSTALL_USER_0,
    DISABLE_USER_0,
    ENABLE,
    RESTORE_EXISTING
}

data class CommandExecutionResult(
    val packageName: String,
    val action: PackageActionType,
    val isSuccess: Boolean,
    val exitCode: Int,
    val stdout: String = "",
    val stderr: String = ""
)

data class BatchProgress(
    val currentIndex: Int,
    val totalCount: Int,
    val currentPackage: String,
    val lastResult: CommandExecutionResult? = null
)

object PackageCommandUtils {
    private val VALID_PACKAGE_NAME_REGEX = Regex("^[a-zA-Z0-9._]+$")

    fun isValidPackageName(packageName: String): Boolean =
        packageName.isNotEmpty() && VALID_PACKAGE_NAME_REGEX.matches(packageName)

    fun toShellCommand(packageName: String, action: PackageActionType): String {
        require(isValidPackageName(packageName)) {
            "Invalid package name rejected by sanitizer: $packageName"
        }
        return when (action) {
            PackageActionType.UNINSTALL_USER_0 -> "pm uninstall --user 0 $packageName"
            PackageActionType.DISABLE_USER_0 -> "pm disable-user --user 0 $packageName"
            PackageActionType.ENABLE -> "pm enable $packageName"
            PackageActionType.RESTORE_EXISTING -> "cmd package install-existing $packageName"
        }
    }
}

interface PackageCommandExecutor {
    suspend fun isReady(): Boolean
    suspend fun listAllPackages(includeUninstalled: Boolean = true): Result<List<String>>
    suspend fun listDisabledPackages(): Result<Set<String>>
    suspend fun executeSingle(
        packageName: String,
        action: PackageActionType
    ): CommandExecutionResult

    fun executeBatch(
        tasks: List<Pair<String, PackageActionType>>
    ): Flow<BatchProgress>
}
