package com.zhouyongxin.xagnthub.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "model_configs")
data class ModelConfigEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val provider: String,
    val baseUrl: String,
    val modelId: String,
    /** Keystore-encrypted API key, never plain text. Empty = not configured. */
    val encryptedKey: String = "",
    val temperature: Double = 0.7,
    val enabled: Boolean = false,
    /** null = never tested; true/false = last connection test result. */
    val lastTestOk: Boolean? = null,
    val lastTestAt: Long = 0,
    val callCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
) {
    val hasKey: Boolean get() = encryptedKey.isNotEmpty()
    /** Only a passed connection test counts as connected. No fake states. */
    val isConnected: Boolean get() = enabled && lastTestOk == true
}

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val modelConfigId: Long = 0,
    val agentId: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val role: String, // user / assistant / system
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "agents")
data class AgentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String,
    val systemPrompt: String,
    val modelConfigId: Long = 0,
    val enabled: Boolean = true,
    /** Permission scope shown in UI: 仅对话 / 可执行自动化 / 敏感操作需确认. */
    @ColumnInfo(defaultValue = "敏感操作需确认") val permissions: String = "敏感操作需确认",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_tasks")
data class AutomationTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val schedule: String = "",
    val enabled: Boolean = false,
    val lastRunAt: Long = 0,
    /** Model used to execute; 0 = first usable model. */
    @ColumnInfo(defaultValue = "0") val modelConfigId: Long = 0,
    /** Periodic interval in hours; 0 = manual only. WorkManager minimum applies. */
    @ColumnInfo(defaultValue = "0") val intervalHours: Int = 0,
    /** Last run outcome: "" never run / 成功 / 失败. */
    @ColumnInfo(defaultValue = "") val lastStatus: String = "",
    @ColumnInfo(defaultValue = "") val lastResult: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_logs")
data class AutomationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val startedAt: Long,
    @ColumnInfo(defaultValue = "0") val finishedAt: Long = 0,
    /** 运行中 / 成功 / 失败 */
    val status: String,
    /** 手动 / 定时 */
    val triggerSource: String,
    @ColumnInfo(defaultValue = "") val output: String = ""
)
