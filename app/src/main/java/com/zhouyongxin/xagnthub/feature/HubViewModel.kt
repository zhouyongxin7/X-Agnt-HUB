package com.zhouyongxin.xagnthub.feature

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zhouyongxin.xagnthub.core.network.AdapterException
import com.zhouyongxin.xagnthub.core.network.AdapterResult
import com.zhouyongxin.xagnthub.core.network.OpenAiCompatibleAdapter
import com.zhouyongxin.xagnthub.data.db.AgentEntity
import com.zhouyongxin.xagnthub.data.db.AppDatabase
import com.zhouyongxin.xagnthub.data.db.AutomationTaskEntity
import com.zhouyongxin.xagnthub.data.db.ConversationEntity
import com.zhouyongxin.xagnthub.data.db.MessageEntity
import com.zhouyongxin.xagnthub.data.db.ModelConfigEntity
import com.zhouyongxin.xagnthub.data.repository.HubRepository
import com.zhouyongxin.xagnthub.domain.model.ChatTurn
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HubViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HubRepository(
        AppDatabase.get(application),
        OpenAiCompatibleAdapter()
    )

    val modelConfigs: StateFlow<List<ModelConfigEntity>> = repository.modelConfigs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val conversations: StateFlow<List<ConversationEntity>> = repository.conversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val agents: StateFlow<List<AgentEntity>> = repository.agents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val automationTasks: StateFlow<List<AutomationTaskEntity>> = repository.automationTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val messageCount: StateFlow<Int> = repository.messageCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _selectedConversationId = MutableStateFlow<Long?>(null)
    val selectedConversationId: StateFlow<Long?> = _selectedConversationId.asStateFlow()

    private val _messages = MutableStateFlow<List<MessageEntity>>(emptyList())
    val messages: StateFlow<List<MessageEntity>> = _messages.asStateFlow()

    private val _streamingText = MutableStateFlow<String?>(null)
    val streamingText: StateFlow<String?> = _streamingText.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    private var messagesJob: Job? = null
    private var sendJob: Job? = null

    init {
        viewModelScope.launch { repository.seedIfEmpty() }
    }

    fun showNotice(text: String) {
        _notice.value = text
    }

    fun clearNotice() {
        _notice.value = null
    }

    // ---- Model configs ----

    fun saveModelConfig(config: ModelConfigEntity, plainKey: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.saveModelConfig(config, plainKey)
            showNotice("已保存「${config.name}」")
            onDone()
        }
    }

    fun deleteModelConfig(config: ModelConfigEntity) {
        viewModelScope.launch {
            repository.deleteModelConfig(config)
            showNotice("已删除「${config.name}」")
        }
    }

    fun setModelEnabled(config: ModelConfigEntity, enabled: Boolean) {
        viewModelScope.launch { repository.setModelEnabled(config, enabled) }
    }

    fun testModel(config: ModelConfigEntity, onResult: (String) -> Unit) {
        viewModelScope.launch {
            onResult("正在测试连接…")
            when (val result = repository.testModel(config)) {
                is AdapterResult.Ok -> onResult(result.message)
                is AdapterResult.Error -> onResult(result.message)
            }
        }
    }

    // ---- Conversations & chat ----

    fun selectConversation(id: Long?) {
        _selectedConversationId.value = id
        messagesJob?.cancel()
        if (id == null) {
            _messages.value = emptyList()
            return
        }
        messagesJob = viewModelScope.launch {
            repository.messagesOf(id).collect { _messages.value = it }
        }
    }

    fun newConversation(modelConfigId: Long, agentId: Long, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repository.createConversation(modelConfigId, agentId)
            selectConversation(id)
            onCreated(id)
        }
    }

    /** First message of a brand-new chat: create the conversation and send
     *  immediately, instead of making the user tap send twice. */
    fun sendInNewConversation(config: ModelConfigEntity, agent: AgentEntity?, text: String) {
        if (text.isBlank() || _isSending.value) return
        viewModelScope.launch {
            val id = repository.createConversation(config.id, agent?.id ?: 0L)
            selectConversation(id)
            sendMessage(
                ConversationEntity(id = id, title = "新对话", modelConfigId = config.id, agentId = agent?.id ?: 0L),
                config, agent, text
            )
        }
    }

    fun deleteConversation(conversation: ConversationEntity) {
        viewModelScope.launch {
            repository.deleteConversation(conversation)
            if (_selectedConversationId.value == conversation.id) selectConversation(null)
            showNotice("对话已删除")
        }
    }

    fun stopSending() {
        sendJob?.cancel()
        _isSending.value = false
        _streamingText.value = null
    }

    fun sendMessage(
        conversation: ConversationEntity,
        config: ModelConfigEntity,
        agent: AgentEntity?,
        text: String
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _isSending.value) return
        sendJob = viewModelScope.launch {
            _isSending.value = true
            try {
                repository.addMessage(conversation.id, "user", trimmed)
                repository.touchConversation(conversation, trimmed)
                val history = repository.historyTurns(conversation.id)
                val turns = buildList {
                    if (agent != null && agent.systemPrompt.isNotBlank()) {
                        add(ChatTurn("system", agent.systemPrompt))
                    }
                    addAll(history)
                }
                val builder = StringBuilder()
                _streamingText.value = ""
                repository.streamReply(config, turns)
                    .catch { e ->
                        val message = (e as? AdapterException)?.message
                            ?: "请求失败：${e.message ?: "未知错误"}"
                        throw AdapterException(message)
                    }
                    .collect { delta ->
                        builder.append(delta)
                        _streamingText.value = builder.toString()
                    }
                val reply = builder.toString()
                if (reply.isBlank()) {
                    showNotice("模型未返回内容，请检查模型 ID 或稍后重试")
                } else {
                    repository.addMessage(conversation.id, "assistant", reply)
                    repository.recordCall(config.id)
                    repository.touchConversation(conversation, null)
                }
            } catch (e: AdapterException) {
                showNotice(e.message ?: "请求失败")
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                showNotice("发送失败：${e.message ?: "未知错误"}")
            } finally {
                _streamingText.value = null
                _isSending.value = false
            }
        }
    }

    // ---- Agents ----

    fun saveAgent(agent: AgentEntity, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.saveAgent(agent)
            showNotice("已保存 Agent「${agent.name}」")
            onDone()
        }
    }

    fun deleteAgent(agent: AgentEntity) {
        viewModelScope.launch {
            repository.deleteAgent(agent)
            showNotice("已删除 Agent「${agent.name}」")
        }
    }

    // ---- Automation ----

    fun saveAutomationTask(task: AutomationTaskEntity, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.saveAutomationTask(task)
            showNotice("已保存自动化任务")
            onDone()
        }
    }

    fun deleteAutomationTask(task: AutomationTaskEntity) {
        viewModelScope.launch {
            repository.deleteAutomationTask(task)
            showNotice("已删除自动化任务")
        }
    }

    fun setAutomationEnabled(task: AutomationTaskEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.saveAutomationTask(task.copy(enabled = enabled))
        }
    }
}
