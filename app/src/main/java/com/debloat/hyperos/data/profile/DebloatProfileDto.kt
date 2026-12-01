package com.debloat.hyperos.data.profile

import kotlinx.serialization.Serializable

@Serializable
data class ProfileDeviceInfo(
    val manufacturer: String = "",
    val model: String = "",
    val androidSdk: Int = 0,
    val osVersion: String = ""
)

@Serializable
data class ProfileEntryDto(
    val packageName: String,
    val action: String // UNINSTALL_USER_0, DISABLE_USER_0, ENABLE, RESTORE_EXISTING
)

@Serializable
data class DebloatProfileDto(
    val schemaVersion: Int = 1,
    val appVersion: String = "2.0.0",
    val exportedAt: String = "",
    val deviceInfo: ProfileDeviceInfo = ProfileDeviceInfo(),
    val entries: List<ProfileEntryDto> = emptyList()
)
