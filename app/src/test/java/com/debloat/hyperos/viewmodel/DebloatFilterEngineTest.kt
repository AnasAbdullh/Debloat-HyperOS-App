package com.debloat.hyperos.viewmodel

import com.debloat.hyperos.core.safety.HyperOsSafetyGuardrails
import com.debloat.hyperos.core.safety.SafetyLevel
import com.debloat.hyperos.data.entity.DebloatAppEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DebloatFilterEngineTest {

    private val installedEnabledApp = DebloatAppEntity(
        packageName = "com.miui.msa.global",
        name = "MSA (Ad Service)",
        category = "Facebook & MIUI Daemons",
        isInstalled = true,
        isDisabled = false,
        isSystemApp = true
    )

    private val installedDisabledApp = DebloatAppEntity(
        packageName = "com.xiaomi.mipicks",
        name = "GetApps",
        category = "Quick Apps & Store",
        isInstalled = true,
        isDisabled = true,
        isSystemApp = true
    )

    private val removedApp = DebloatAppEntity(
        packageName = "com.miui.analytics",
        name = "Analytics (Tracking)",
        category = "Facebook & MIUI Daemons",
        isInstalled = false,
        isDisabled = false,
        isRemovedByApp = true,
        isSystemApp = true
    )

    private val userApp = DebloatAppEntity(
        packageName = "org.example.custom",
        name = "Custom User App",
        category = "User Apps",
        isInstalled = true,
        isDisabled = false,
        isSystemApp = false
    )

    @Test
    fun `matchesTab strictly separates installed, disabled, and removed states`() {
        assertTrue(DebloatFilterEngine.matchesTab(installedEnabledApp, MainTab.INSTALLED))
        assertFalse(DebloatFilterEngine.matchesTab(installedEnabledApp, MainTab.DISABLED))
        assertFalse(DebloatFilterEngine.matchesTab(installedEnabledApp, MainTab.REMOVED))

        assertFalse(DebloatFilterEngine.matchesTab(installedDisabledApp, MainTab.INSTALLED))
        assertTrue(DebloatFilterEngine.matchesTab(installedDisabledApp, MainTab.DISABLED))
        assertFalse(DebloatFilterEngine.matchesTab(installedDisabledApp, MainTab.REMOVED))

        assertFalse(DebloatFilterEngine.matchesTab(removedApp, MainTab.INSTALLED))
        assertFalse(DebloatFilterEngine.matchesTab(removedApp, MainTab.DISABLED))
        assertTrue(DebloatFilterEngine.matchesTab(removedApp, MainTab.REMOVED))
    }

    @Test
    fun `matchesChip filters Safe, Tracking, Xiaomi, Google, User, and Unsafe accurately`() {
        assertTrue(
            DebloatFilterEngine.matchesChip(
                installedEnabledApp,
                FilterChipType.TRACKING,
                SafetyLevel.RECOMMENDED,
                isTracking = true
            )
        )
        assertTrue(
            DebloatFilterEngine.matchesChip(
                installedEnabledApp,
                FilterChipType.XIAOMI,
                SafetyLevel.RECOMMENDED,
                isTracking = true
            )
        )
        assertFalse(
            DebloatFilterEngine.matchesChip(
                installedEnabledApp,
                FilterChipType.GOOGLE,
                SafetyLevel.RECOMMENDED,
                isTracking = true
            )
        )

        assertTrue(
            DebloatFilterEngine.matchesChip(
                userApp,
                FilterChipType.USER,
                SafetyLevel.UNKNOWN,
                isTracking = false
            )
        )
        assertFalse(
            DebloatFilterEngine.matchesChip(
                installedEnabledApp,
                FilterChipType.USER,
                SafetyLevel.RECOMMENDED,
                isTracking = true
            )
        )
    }

    @Test
    fun `matchesSearch matches name, packageName, and localized descriptions`() {
        val meta = HyperOsSafetyGuardrails.getMetadata("com.miui.msa.global")
        assertTrue(DebloatFilterEngine.matchesSearch(installedEnabledApp, "msa", meta))
        assertTrue(DebloatFilterEngine.matchesSearch(installedEnabledApp, "إعلانات", meta))
        assertTrue(DebloatFilterEngine.matchesSearch(installedEnabledApp, "system ads", meta))
        assertFalse(DebloatFilterEngine.matchesSearch(installedEnabledApp, "youtube", meta))
    }

    @Test
    fun `findUnsafeForAction gates UNINSTALL and DISABLE but allows ENABLE and RESTORE`() {
        val targets = listOf("com.miui.msa.global", "com.xiaomi.finddevice")

        assertEquals(1, DebloatFilterEngine.findUnsafeForAction(targets, PackageAction.UNINSTALL).size)
        assertEquals(1, DebloatFilterEngine.findUnsafeForAction(targets, PackageAction.DISABLE).size)
        assertTrue(DebloatFilterEngine.findUnsafeForAction(targets, PackageAction.ENABLE).isEmpty())
        assertTrue(DebloatFilterEngine.findUnsafeForAction(targets, PackageAction.RESTORE).isEmpty())
    }
}
