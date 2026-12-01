package com.debloat.hyperos.data.db

import org.junit.Assert.assertEquals
import org.junit.Test

class RoomMigrationTest {

    @Test
    fun testMigrationVersions() {
        assertEquals(1, AppDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, AppDatabase.MIGRATION_1_2.endVersion)

        assertEquals(2, AppDatabase.MIGRATION_2_3.startVersion)
        assertEquals(3, AppDatabase.MIGRATION_2_3.endVersion)
    }
}
