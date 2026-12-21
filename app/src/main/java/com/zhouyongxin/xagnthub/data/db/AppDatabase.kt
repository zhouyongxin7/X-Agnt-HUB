package com.zhouyongxin.xagnthub.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ModelConfigEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        AgentEntity::class,
        AutomationTaskEntity::class,
        AutomationLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun modelConfigDao(): ModelConfigDao
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun agentDao(): AgentDao
    abstract fun automationDao(): AutomationDao

    companion object {
        /**
         * V1 -> V2 (V1.1-V1.3): agent permissions, automation execution fields
         * and run logs. Additive only, so saved API keys and configs survive.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE agents ADD COLUMN permissions TEXT NOT NULL DEFAULT '敏感操作需确认'"
                )
                db.execSQL(
                    "ALTER TABLE automation_tasks ADD COLUMN modelConfigId INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE automation_tasks ADD COLUMN intervalHours INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE automation_tasks ADD COLUMN lastStatus TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE automation_tasks ADD COLUMN lastResult TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS automation_logs (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "taskId INTEGER NOT NULL, " +
                        "startedAt INTEGER NOT NULL, " +
                        "finishedAt INTEGER NOT NULL DEFAULT 0, " +
                        "status TEXT NOT NULL, " +
                        "triggerSource TEXT NOT NULL, " +
                        "output TEXT NOT NULL DEFAULT '')"
                )
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "x_agnt_hub.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
