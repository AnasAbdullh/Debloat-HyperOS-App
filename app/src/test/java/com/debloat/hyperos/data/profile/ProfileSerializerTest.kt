package com.debloat.hyperos.data.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileSerializerTest {

    @Test
    fun testSerializationRoundtrip() {
        val original = DebloatProfileDto(
            schemaVersion = 1,
            appVersion = "2.0.0",
            exportedAt = "2026-11-30T12:00:00Z",
            deviceInfo = ProfileDeviceInfo(
                manufacturer = "Xiaomi",
                model = "2311DRK48G",
                androidSdk = 35,
                osVersion = "HyperOS 2.0"
            ),
            entries = listOf(
                ProfileEntryDto("com.miui.analytics", "UNINSTALL_USER_0"),
                ProfileEntryDto("com.xiaomi.mipicks", "DISABLE_USER_0")
            )
        )

        val jsonString = ProfileSerializer.serialize(original)
        assertTrue(jsonString.contains("com.miui.analytics"))
        assertTrue(jsonString.contains("DISABLE_USER_0"))

        val deserialized = ProfileSerializer.deserialize(jsonString)
        assertEquals(original.schemaVersion, deserialized.schemaVersion)
        assertEquals(original.appVersion, deserialized.appVersion)
        assertEquals(original.deviceInfo.manufacturer, deserialized.deviceInfo.manufacturer)
        assertEquals(2, deserialized.entries.size)
        assertEquals("com.miui.analytics", deserialized.entries[0].packageName)
        assertEquals("UNINSTALL_USER_0", deserialized.entries[0].action)
        assertEquals("com.xiaomi.mipicks", deserialized.entries[1].packageName)
        assertEquals("DISABLE_USER_0", deserialized.entries[1].action)
    }
}
