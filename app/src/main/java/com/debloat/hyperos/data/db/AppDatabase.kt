package com.debloat.hyperos.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.debloat.hyperos.data.dao.DebloatDao
import com.debloat.hyperos.data.dao.HistoryDao
import com.debloat.hyperos.data.entity.ActionLogEntity
import com.debloat.hyperos.data.entity.DebloatAppEntity
import com.debloat.hyperos.data.entity.DebloatSessionEntity

@Database(
    entities = [
        DebloatAppEntity::class,
        DebloatSessionEntity::class,
        ActionLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun debloatDao(): DebloatDao
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE debloat_apps ADD COLUMN isDisabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE debloat_apps ADD COLUMN isPreset INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `debloat_sessions` (
                        `sessionId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `totalCount` INTEGER NOT NULL,
                        `successCount` INTEGER NOT NULL,
                        `isRolledBack` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `action_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sessionId` INTEGER NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `appLabel` TEXT NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `previousState` TEXT NOT NULL,
                        `newState` TEXT NOT NULL,
                        `isSuccess` INTEGER NOT NULL,
                        `errorMessage` TEXT,
                        `timestamp` INTEGER NOT NULL,
                        FOREIGN KEY(`sessionId`) REFERENCES `debloat_sessions`(`sessionId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_action_logs_sessionId` ON `action_logs` (`sessionId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_action_logs_packageName` ON `action_logs` (`packageName`)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "debloat_hyperos.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
