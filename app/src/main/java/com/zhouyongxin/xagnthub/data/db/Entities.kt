package com.zhouyongxin.xagnthub.data.db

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
    val createdAt: Long = System.currentTimeMillis()
)
