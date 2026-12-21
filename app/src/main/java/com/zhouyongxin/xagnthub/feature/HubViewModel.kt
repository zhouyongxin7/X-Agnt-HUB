package com.zhouyongxin.xagnthub.feature

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zhouyongxin.xagnthub.core.network.AdapterException
import com.zhouyongxin.xagnthub.core.network.AdapterResult
import com.zhouyongxin.xagnthub.core.network.OpenAiCompatibleAdapter
import com.zhouyongxin.xagnthub.data.db.AgentEntity
import com.zhouyongxin.xagnthub.data.db.AppDatabase
import com.zhouyongxin.xagnthub.data.db.AutomationLogEntity
import com.zhouyongxin.xagnthub.data.db.AutomationTaskEntity
import com.zhouyongxin.xagnthub.data.db.ConversationEntity
import com.zhouyongxin.xagnthub.data.db.MessageEntity
import com.zhouyongxin.xagnthub.data.db.ModelConfigEntity
import com.zhouyongxin.xagnthub.data.repository.HubRepository
import com.zhouyongxin.xagnthub.domain.model.ChatTurn
import com.zhouyongxin.xagnthub.feature.automation.AutomationScheduler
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
    val automationLogs: StateFlow<List<AutomationLogEntity>> = repository.automationLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val _runningTaskIds = MutableStateFlow<Set<Long>>(emptySet())
    val runningTaskIds: StateFlow<Set<Long>> = _runningTaskIds.asStateFlow()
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

    // ---- Controller / multi-agent collaboration (V1.2) ----

    fun sendControllerInNewConversation(config: ModelConfigEntity, text: String) {
        if (text.isBlank() || _isSending.value) return
        viewModelScope.launch {
            val id = repository.createConversation(config.id, 0L)
            selectConversation(id)
            sendControllerMessage(
                ConversationEntity(id = id, title = "新对话", modelConfigId = config.id),
                config, text
            )
        }
    }

    /**
     * 总控协作: the controller model decomposes the task and assigns subtasks
     * to enabled agents; each agent really calls its bound model (falling back
     * to the controller model); results are passed along and finally integrated
     * by the controller. Every step is written into the conversation so the
     * user sees who is doing what. Stop cancels the whole chain.
     */
    fun sendControllerMessage(
        conversation: ConversationEntity,
        config: ModelConfigEntity,
        text: String
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _isSending.value) return
        sendJob = viewModelScope.launch {
            _isSending.value = true
            try {
                repository.addMessage(conversation.id, "user", trimmed)
                repository.touchConversation(conversation, trimmed)
                val agents = repository.enabledAgents()
                if (agents.isEmpty()) {
                    repository.addMessage(
                        conversation.id, "assistant",
                        "总控协作需要至少一个已启用的 Agent。请先到「Agent 管理」启用或创建 Agent，再回来发任务。"
                    )
                    return@launch
                }
                suspend fun progress(content: String) {
                    repository.addMessage(conversation.id, "system", content)
                }

                // 1) Controller decomposes and assigns.
                _streamingText.value = "总控正在分析任务并分配给 ${agents.size} 个 Agent…"
                val roster = agents.joinToString("\n") { "- ${it.name}（${it.role}）" }
                val planText = repository.completeChat(
                    config,
                    listOf(
                        ChatTurn(
                            "system",
                            "你是 X Agnt HUB 总控 CEO。把用户任务拆成最多 4 个子任务，" +
                                "每个子任务分配给下面最合适的一个 Agent。" +
                                "严格按行输出，每行格式：Agent名称 | 子任务内容。不要输出其他文字。"
                        ),
                        ChatTurn("user", "可用 Agent：\n$roster\n\n用户任务：$trimmed")
                    )
                )
                val assignments = parseAssignments(planText, agents)
                progress(
                    "总控计划（${config.name}）：\n" +
                        assignments.joinToString("\n") { "· ${it.first.name}：${it.second}" }
                )

                // 2) Agents execute sequentially, results passed along.
                val results = mutableListOf<Pair<AgentEntity, String>>()
                for ((agent, subtask) in assignments) {
                    _streamingText.value = "${agent.name} 正在执行：$subtask"
                    progress("▶ ${agent.name} 开始执行：$subtask")
                    val agentModel = repository.usableModel(agent.modelConfigId) ?: config
                    val prior = if (results.isEmpty()) "（暂无）"
                    else results.joinToString("\n\n") { "【${it.first.name} 的结果】\n${it.second}" }
                    val result = repository.completeChat(
                        agentModel,
                        listOf(
                            ChatTurn(
                                "system",
                                agent.systemPrompt.ifBlank { "你是${agent.name}，职责：${agent.role}" }
                            ),
                            ChatTurn(
                                "user",
                                "总任务：$trimmed\n你的子任务：$subtask\n" +
                                    "前面 Agent 的结果（供参考衔接）：\n$prior\n" +
                                    "请直接给出你的子任务成果。"
                            )
                        )
                    )
                    results.add(agent to result)
                    progress("✓ ${agent.name} 完成（${agentModel.name}）：\n${result.take(600)}")
                }

                // 3) Controller integrates, streamed into the chat.
                _streamingText.value = "总控正在整合各 Agent 的成果…"
                val builder = StringBuilder()
                repository.streamReply(
                    config,
                    listOf(
                        ChatTurn(
                            "system",
                            "你是 X Agnt HUB 总控 CEO。整合各 Agent 的成果，给出完整、" +
                                "可直接使用的最终答复，不要重复罗列过程。"
                        ),
                        ChatTurn(
                            "user",
                            "用户任务：$trimmed\n\n各 Agent 成果：\n" +
                                results.joinToString("\n\n") {
                                    "【${it.first.name}】\n${it.second}"
                                }
                        )
                    )
                ).collect { delta ->
                    builder.append(delta)
                    _streamingText.value = builder.toString()
                }
                val finalText = builder.toString()
                if (finalText.isBlank()) {
                    showNotice("总控整合未返回内容，请稍后重试")
                } else {
                    repository.addMessage(conversation.id, "assistant", finalText)
                    repository.recordCall(config.id)
                    repository.touchConversation(conversation, null)
                }
            } catch (e: AdapterException) {
                showNotice(e.message ?: "总控协作失败")
                repository.addMessage(
                    conversation.id, "system",
                    "总控协作中断：${e.message ?: "请求失败"}"
                )
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                showNotice("总控协作失败：${e.message ?: "未知错误"}")
            } finally {
                _streamingText.value = null
                _isSending.value = false
            }
        }
    }

    private fun parseAssignments(
        planText: String,
        agents: List<AgentEntity>
    ): List<Pair<AgentEntity, String>> {
        val parsed = mutableListOf<Pair<AgentEntity, String>>()
        planText.lines().forEach { line ->
            val parts = line.split("|", "｜", limit = 2)
            if (parts.size == 2) {
                val name = parts[0].trim().removePrefix("-").trim()
                val subtask = parts[1].trim()
                val agent = agents.firstOrNull {
                    it.name == name || name.contains(it.name) || it.name.contains(name)
                }
                if (agent != null && subtask.isNotBlank()) parsed.add(agent to subtask)
            }
        }
        if (parsed.isNotEmpty()) return parsed.take(4)
        // Controller did not follow the format: fall back to giving the whole
        // task to the first enabled agents rather than faking a plan.
        return agents.take(2).map { it to "从你的职责（${it.role}）出发完成这个任务" }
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
            val id = repository.saveAutomationTask(task)
            AutomationScheduler.sync(getApplication<Application>(), task.copy(id = id))
            showNotice("已保存自动化任务")
            onDone()
        }
    }

    fun deleteAutomationTask(task: AutomationTaskEntity) {
        viewModelScope.launch {
            AutomationScheduler.cancel(getApplication<Application>(), task.id)
            repository.deleteAutomationTask(task)
            showNotice("已删除自动化任务")
        }
    }

    fun setAutomationEnabled(task: AutomationTaskEntity, enabled: Boolean) {
        viewModelScope.launch {
            val updated = task.copy(enabled = enabled)
            repository.saveAutomationTask(updated)
            AutomationScheduler.sync(getApplication<Application>(), updated)
            if (enabled && task.intervalHours > 0) {
                showNotice("已开启定时执行：每 ${task.intervalHours} 小时一次")
            }
        }
    }

    /** Run one automation task now (real model call, result logged). */
    fun runAutomationNow(task: AutomationTaskEntity) {
        if (task.id in _runningTaskIds.value) return
        viewModelScope.launch {
            _runningTaskIds.value = _runningTaskIds.value + task.id
            try {
                val status = repository.runAutomationTask(task, triggerSource = "手动")
                showNotice("自动化任务「${task.title}」执行$status")
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                showNotice("执行失败：${e.message ?: "未知错误"}")
            } finally {
                _runningTaskIds.value = _runningTaskIds.value - task.id
            }
        }
    }
}
