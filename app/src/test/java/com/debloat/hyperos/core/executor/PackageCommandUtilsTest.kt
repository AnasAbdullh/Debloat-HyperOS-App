package com.debloat.hyperos.core.executor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageCommandUtilsTest {

    @Test
    fun `isValidPackageName accepts standard Android package identifiers`() {
        assertTrue(PackageCommandUtils.isValidPackageName("com.miui.msa.global"))
        assertTrue(PackageCommandUtils.isValidPackageName("com.xiaomi.finddevice"))
        assertTrue(PackageCommandUtils.isValidPackageName("org.example.my_app2"))
        assertTrue(PackageCommandUtils.isValidPackageName("com.google.android.gms"))
    }

    @Test
    fun `isValidPackageName rejects empty and shell-injection strings`() {
        val invalidInputs = listOf(
            "",
            " ",
            "com.foo; rm -rf /",
            "com.foo && id",
            "com.foo || id",
            "com.foo | cat /etc/passwd",
            "com.foo $(whoami)",
            "com.foo `whoami`",
            "com.foo\nid",
            "com.foo bar",
            "com.foo/bar",
            "com.foo'bar",
            "com.foo\"bar",
            "com.foo>out"
        )
        invalidInputs.forEach { input ->
            assertFalse("Expected invalid package name to be rejected: $input", PackageCommandUtils.isValidPackageName(input))
        }
    }

    @Test
    fun `toShellCommand maps all PackageActionType variants accurately`() {
        val pkg = "com.miui.msa.global"
        assertEquals(
            "pm uninstall --user 0 $pkg",
            PackageCommandUtils.toShellCommand(pkg, PackageActionType.UNINSTALL_USER_0)
        )
        assertEquals(
            "pm disable-user --user 0 $pkg",
            PackageCommandUtils.toShellCommand(pkg, PackageActionType.DISABLE_USER_0)
        )
        assertEquals(
            "pm enable $pkg",
            PackageCommandUtils.toShellCommand(pkg, PackageActionType.ENABLE)
        )
        assertEquals(
            "cmd package install-existing $pkg",
            PackageCommandUtils.toShellCommand(pkg, PackageActionType.RESTORE_EXISTING)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `toShellCommand throws when packageName contains shell metacharacters`() {
        PackageCommandUtils.toShellCommand("com.miui.msa;id", PackageActionType.UNINSTALL_USER_0)
    }
}
