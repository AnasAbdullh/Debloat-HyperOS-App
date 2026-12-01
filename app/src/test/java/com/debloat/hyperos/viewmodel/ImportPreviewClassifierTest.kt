package com.debloat.hyperos.viewmodel

import com.debloat.hyperos.data.entity.DebloatAppEntity
import com.debloat.hyperos.data.profile.DebloatProfileDto
import com.debloat.hyperos.data.profile.ProfileEntryDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportPreviewClassifierTest {

    private fun app(
        pkg: String,
        name: String,
        isInstalled: Boolean = true,
        isDisabled: Boolean = false
    ) = DebloatAppEntity(
        packageName = pkg,
        name = name,
        category = "System",
        isInstalled = isInstalled,
        isDisabled = isDisabled
    )

    @Test
    fun `classifies already-disabled and already-enabled apps with human-readable labels`() {
        val roomApps = mapOf(
            "com.xiaomi.mipicks" to app("com.xiaomi.mipicks", "GetApps", isInstalled = true, isDisabled = true),
            "com.miui.msa.global" to app("com.miui.msa.global", "MSA (Ad Service)", isInstalled = true, isDisabled = false),
            "com.miui.analytics" to app("com.miui.analytics", "Analytics", isInstalled = false, isDisabled = false),
            "com.miui.daemon" to app("com.miui.daemon", "MIUI Daemon", isInstalled = true, isDisabled = false)
        )
        val installed = setOf("com.xiaomi.mipicks", "com.miui.msa.global", "com.miui.daemon")

        val profile = DebloatProfileDto(
            entries = listOf(
                ProfileEntryDto("com.xiaomi.mipicks", "DISABLE_USER_0"),
                ProfileEntryDto("com.miui.msa.global", "ENABLE"),
                ProfileEntryDto("com.miui.analytics", "UNINSTALL_USER_0"),
                ProfileEntryDto("com.miui.daemon", "DISABLE_USER_0")
            )
        )

        val result = ImportPreviewClassifier.classify(profile, installed, roomApps)

        assertEquals(3, result.alreadyTargetItems.size)
        assertTrue(result.alreadyTargetItems.contains("com.xiaomi.mipicks" to "GetApps"))
        assertTrue(result.alreadyTargetItems.contains("com.miui.msa.global" to "MSA (Ad Service)"))
        assertTrue(result.alreadyTargetItems.contains("com.miui.analytics" to "Analytics"))

        assertEquals(1, result.readyItems.size)
        assertEquals("com.miui.daemon", result.readyItems[0].packageName)
        assertEquals("MIUI Daemon", result.readyItems[0].appLabel)
        assertTrue(result.missingItems.isEmpty())
    }

    @Test
    fun `classifies RESTORE_EXISTING on uninstalled Room packages as ready and ENABLE on disabled as ready`() {
        val roomApps = mapOf(
            "com.miui.analytics" to app("com.miui.analytics", "Analytics", isInstalled = false, isDisabled = false),
            "com.xiaomi.mipicks" to app("com.xiaomi.mipicks", "GetApps", isInstalled = true, isDisabled = true),
            "com.miui.msa.global" to app("com.miui.msa.global", "MSA", isInstalled = true, isDisabled = false)
        )
        val installed = setOf("com.xiaomi.mipicks", "com.miui.msa.global")

        val profile = DebloatProfileDto(
            entries = listOf(
                ProfileEntryDto("com.miui.analytics", "RESTORE_EXISTING"),
                ProfileEntryDto("com.xiaomi.mipicks", "ENABLE"),
                ProfileEntryDto("com.miui.msa.global", "RESTORE_EXISTING"),
                ProfileEntryDto("com.absent.notondevice", "RESTORE_EXISTING")
            )
        )

        val result = ImportPreviewClassifier.classify(profile, installed, roomApps)

        assertEquals(2, result.readyItems.size)
        assertEquals("Analytics", result.readyItems[0].appLabel)
        assertEquals("RESTORE_EXISTING", result.readyItems[0].actionType)
        assertEquals("GetApps", result.readyItems[1].appLabel)
        assertEquals("ENABLE", result.readyItems[1].actionType)

        assertEquals(listOf("com.miui.msa.global" to "MSA"), result.alreadyTargetItems)
        assertEquals(listOf("com.absent.notondevice"), result.missingItems)
    }

    @Test
    fun `flags UNSAFE packages unchecked by default and blocks invalid package names`() {
        val roomApps = mapOf(
            "com.xiaomi.finddevice" to app("com.xiaomi.finddevice", "Find Device", isInstalled = true)
        )
        val installed = setOf("com.xiaomi.finddevice")

        val profile = DebloatProfileDto(
            entries = listOf(
                ProfileEntryDto("com.xiaomi.finddevice", "UNINSTALL_USER_0"),
                ProfileEntryDto("com.evil; rm -rf /", "UNINSTALL_USER_0")
            )
        )

        val result = ImportPreviewClassifier.classify(profile, installed, roomApps)

        assertTrue(result.hasUnsafe)
        assertEquals(1, result.readyItems.size)
        assertTrue(result.readyItems[0].isUnsafe)
        assertFalse(result.readyItems[0].defaultSelected)
        assertEquals(listOf("com.evil; rm -rf /"), result.missingItems)
    }
}
