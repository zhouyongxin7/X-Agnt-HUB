package com.zhouyongxin.xagnthub.data.repository

import com.zhouyongxin.xagnthub.core.network.AdapterResult
import com.zhouyongxin.xagnthub.core.network.ModelAdapter
import com.zhouyongxin.xagnthub.core.network.ModelEndpoint
import com.zhouyongxin.xagnthub.core.security.KeystoreCrypto
import com.zhouyongxin.xagnthub.data.db.AgentEntity
import com.zhouyongxin.xagnthub.data.db.AppDatabase
import com.zhouyongxin.xagnthub.data.db.AutomationTaskEntity
import com.zhouyongxin.xagnthub.data.db.ConversationEntity
import com.zhouyongxin.xagnthub.data.db.MessageEntity
import com.zhouyongxin.xagnthub.data.db.ModelConfigEntity
import com.zhouyongxin.xagnthub.domain.model.ChatTurn
import com.zhouyongxin.xagnthub.domain.model.DepartmentSeeds
import com.zhouyongxin.xagnthub.domain.model.ProviderPresets
import kotlinx.coroutines.flow.Flow

class HubRepository(
    private val db: AppDatabase,
    private val adapter: ModelAdapter
) {
    val modelConfigs: Flow<List<ModelConfigEntity>> = db.modelConfigDao().observeAll()
    val conversations: Flow<List<ConversationEntity>> = db.conversationDao().observeAll()
    val agents: Flow<List<AgentEntity>> = db.agentDao().observeAll()
    val automationTasks: Flow<List<AutomationTaskEntity>> = db.automationDao().observeAll()
    val messageCount: Flow<Int> = db.messageDao().observeCount()

    fun messagesOf(conversationId: Long): Flow<List<MessageEntity>> =
        db.messageDao().observeFor(conversationId)

    /** First-launch seed: provider templates (unconnected) + departments. */
    suspend fun seedIfEmpty() {
        migrateRetiredPresets()
        run {
            val existing = db.modelConfigDao().getAll().map { it.provider }.toSet()
            ProviderPresets.all.filter { it.provider !in existing }.forEach { preset ->
                db.modelConfigDao().insert(
                    ModelConfigEntity(
                        name = preset.displayName,
                        provider = preset.provider,
                        baseUrl = preset.baseUrl,
                        modelId = preset.modelId,
                        enabled = false
                    )
                )
            }
        }
        if (db.agentDao().count() == 0) {
            DepartmentSeeds.all.forEach { seed ->
                db.agentDao().insert(
                    AgentEntity(
                        name = seed.name,
                        role = seed.role,
                        systemPrompt = seed.prompt
                    )
                )
            }
        }
    }

    /**
     * Saved configs created from older presets keep retired model IDs forever;
     * rewrite known-retired IDs (and DeepSeek's old base URL) to current ones
     * so users never have to re-test provider by provider.
     */
    private suspend fun migrateRetiredPresets() {
        val retired = mapOf(
            "gpt-4o-mini" to "gpt-6.3-astra",
            "claude-sonnet-4-5" to "claude-sonnet-5-5",
            "gemini-2.5-flash" to "gemini-3.8-flash",
            "deepseek-chat" to "deepseek-flash",
            "qwen-plus" to "qwen3.8-flash",
            "glm-4-flash" to "glm-4.7-flash"
        )
        db.modelConfigDao().getAll().forEach { config ->
            val newModel = retired[config.modelId.trim().lowercase()]
            val newBase = if (config.provider == "deepseek" &&
                config.baseUrl.trimEnd('/') == "https://api.deepseek.com/v1"
            ) "https://api.deepseek.com" else config.baseUrl
            if (newModel != null || newBase != config.baseUrl) {
                db.modelConfigDao().update(
                    config.copy(
                        modelId = newModel ?: config.modelId,
                        baseUrl = newBase,
                        lastTestOk = null,
                        lastTestAt = 0
                    )
                )
            }
        }
    }

    suspend fun saveModelConfig(config: ModelConfigEntity, plainKey: String?) {
        val toSave = if (plainKey == null) {
            config
        } else {
            config.copy(
                encryptedKey = KeystoreCrypto.encrypt(plainKey.trim()),
                // Key changed: previous test result no longer proves anything.
                lastTestOk = null,
                lastTestAt = 0
            )
        }
        if (toSave.id == 0L) db.modelConfigDao().insert(toSave)
        else db.modelConfigDao().update(toSave)
    }

    suspend fun deleteModelConfig(config: ModelConfigEntity) =
        db.modelConfigDao().delete(config)

    suspend fun setModelEnabled(config: ModelConfigEntity, enabled: Boolean) =
        db.modelConfigDao().update(config.copy(enabled = enabled))

    private fun endpointOf(config: ModelConfigEntity): ModelEndpoint = ModelEndpoint(
        baseUrl = config.baseUrl,
        modelId = config.modelId,
        apiKey = KeystoreCrypto.decrypt(config.encryptedKey),
        temperature = config.temperature
    )

    suspend fun testModel(config: ModelConfigEntity): AdapterResult {
        val result = adapter.testConnection(endpointOf(config))
        db.modelConfigDao().update(
            config.copy(
                lastTestOk = result is AdapterResult.Ok,
                lastTestAt = System.currentTimeMillis()
            )
        )
        return result
    }

    fun streamReply(config: ModelConfigEntity, turns: List<ChatTurn>): Flow<String> =
        adapter.streamChat(endpointOf(config), turns)

    suspend fun recordCall(configId: Long) =
        db.modelConfigDao().incrementCallCount(configId)

    suspend fun createConversation(modelConfigId: Long, agentId: Long): Long =
        db.conversationDao().insert(
            ConversationEntity(
                title = "新对话",
                modelConfigId = modelConfigId,
                agentId = agentId
            )
        )

    suspend fun deleteConversation(conversation: ConversationEntity) {
        db.conversationDao().deleteMessagesOf(conversation.id)
        db.conversationDao().delete(conversation)
    }

    suspend fun addMessage(conversationId: Long, role: String, content: String): Long =
        db.messageDao().insert(
            MessageEntity(conversationId = conversationId, role = role, content = content)
        )

    suspend fun historyTurns(conversationId: Long, limit: Int = 20): List<ChatTurn> =
        db.messageDao().listFor(conversationId)
            .takeLast(limit)
            .map { ChatTurn(it.role, it.content) }

    suspend fun touchConversation(conversation: ConversationEntity, firstUserText: String?) {
        val title = if (conversation.title == "新对话" && !firstUserText.isNullOrBlank()) {
            firstUserText.take(24)
        } else {
            conversation.title
        }
        db.conversationDao().update(
            conversation.copy(title = title, updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun saveAgent(agent: AgentEntity) {
        if (agent.id == 0L) db.agentDao().insert(agent) else db.agentDao().update(agent)
    }

    suspend fun deleteAgent(agent: AgentEntity) = db.agentDao().delete(agent)

    suspend fun saveAutomationTask(task: AutomationTaskEntity) {
        if (task.id == 0L) db.automationDao().insert(task)
        else db.automationDao().update(task)
    }

    suspend fun deleteAutomationTask(task: AutomationTaskEntity) =
        db.automationDao().delete(task)
}
