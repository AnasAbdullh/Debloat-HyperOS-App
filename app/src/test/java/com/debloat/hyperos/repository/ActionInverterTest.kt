package com.debloat.hyperos.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class ActionInverterTest {

    @Test
    fun testInvertActionUninstall() {
        val inverted = ActionInverter.invertAction("UNINSTALL_USER_0")
        assertEquals("RESTORE_EXISTING", inverted)
    }

    @Test
    fun testInvertActionDisable() {
        val inverted = ActionInverter.invertAction("DISABLE_USER_0")
        assertEquals("ENABLE", inverted)
    }

    @Test
    fun testInvertActionRestore() {
        val inverted = ActionInverter.invertAction("RESTORE_EXISTING")
        assertEquals("UNINSTALL_USER_0", inverted)
    }

    @Test
    fun testInvertActionEnable() {
        val inverted = ActionInverter.invertAction("ENABLE")
        assertEquals("DISABLE_USER_0", inverted)
    }

    @Test
    fun testInvertActionUnknown() {
        val inverted = ActionInverter.invertAction("UNKNOWN_ACTION")
        assertEquals("UNKNOWN_ACTION", inverted)
    }
}
