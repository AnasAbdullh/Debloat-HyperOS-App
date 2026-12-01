package com.debloat.hyperos.core.safety

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HyperOsSafetyGuardrailsTest {

    @Test
    fun `critical HyperOS packages never downgrade below UNSAFE`() {
        val criticalPackages = listOf(
            "com.xiaomi.finddevice",
            "com.miui.securitycenter",
            "com.android.systemui",
            "com.miui.home",
            "com.xiaomi.account",
            "com.android.providers.settings",
            "com.android.phone"
        )

        criticalPackages.forEach { pkg ->
            assertTrue("Expected $pkg to be marked critical", HyperOsSafetyGuardrails.isCriticalUnsafe(pkg))
            assertEquals(
                "Expected $pkg to remain UNSAFE even when RECOMMENDED candidate is passed",
                SafetyLevel.UNSAFE,
                HyperOsSafetyGuardrails.resolveSafetyLevel(pkg, candidate = SafetyLevel.RECOMMENDED)
            )
            assertEquals(
                "Expected $pkg to remain UNSAFE even when ADVANCED candidate is passed",
                SafetyLevel.UNSAFE,
                HyperOsSafetyGuardrails.resolveSafetyLevel(pkg, candidate = SafetyLevel.ADVANCED)
            )
        }
    }

    @Test
    fun `curated preset packages have accurate safety ratings and tracking flags`() {
        assertEquals(
            SafetyLevel.EXPERT,
            HyperOsSafetyGuardrails.resolveSafetyLevel("com.miui.global.packageinstaller")
        )
        assertEquals(
            SafetyLevel.ADVANCED,
            HyperOsSafetyGuardrails.resolveSafetyLevel("com.xiaomi.joyose")
        )
        assertEquals(
            SafetyLevel.ADVANCED,
            HyperOsSafetyGuardrails.resolveSafetyLevel("com.miui.cloudservice")
        )
        assertEquals(
            SafetyLevel.ADVANCED,
            HyperOsSafetyGuardrails.resolveSafetyLevel("com.miui.cloudbackup")
        )
        assertEquals(
            SafetyLevel.ADVANCED,
            HyperOsSafetyGuardrails.resolveSafetyLevel("com.miui.micloudsync")
        )

        val telemetryPackages = listOf(
            "com.miui.msa.global",
            "com.miui.analytics",
            "com.miui.daemon",
            "com.facebook.services",
            "com.facebook.appmanager",
            "com.facebook.system"
        )
        telemetryPackages.forEach { pkg ->
            assertEquals(SafetyLevel.RECOMMENDED, HyperOsSafetyGuardrails.resolveSafetyLevel(pkg))
            assertTrue("Expected $pkg to be tagged as tracking", HyperOsSafetyGuardrails.isTracking(pkg))
        }
    }

    @Test
    fun `unknown package resolves to UNKNOWN when no candidate provided`() {
        val unknownPkg = "com.example.random.thirdparty"
        assertFalse(HyperOsSafetyGuardrails.isCriticalUnsafe(unknownPkg))
        assertEquals(SafetyLevel.UNKNOWN, HyperOsSafetyGuardrails.resolveSafetyLevel(unknownPkg))
    }

    @Test
    fun `findUnsafeTargets extracts only critical unsafe packages from batch`() {
        val batch = listOf(
            "com.miui.msa.global",
            "com.xiaomi.finddevice",
            "com.miui.analytics",
            "com.miui.securitycenter"
        )
        val flagged = HyperOsSafetyGuardrails.findUnsafeTargets(batch).map { it.packageName }
        assertEquals(listOf("com.xiaomi.finddevice", "com.miui.securitycenter"), flagged)
    }
}
