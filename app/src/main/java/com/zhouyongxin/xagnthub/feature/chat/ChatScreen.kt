package com.zhouyongxin.xagnthub.feature.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.zhouyongxin.xagnthub.core.ui.EmptyState
import com.zhouyongxin.xagnthub.core.ui.PageHeader
import com.zhouyongxin.xagnthub.data.db.AgentEntity
import com.zhouyongxin.xagnthub.data.db.ConversationEntity
import com.zhouyongxin.xagnthub.data.db.MessageEntity
import com.zhouyongxin.xagnthub.data.db.ModelConfigEntity

@Composable
fun ChatScreen(
    models: List<ModelConfigEntity>,
    agents: List<AgentEntity>,
    conversations: List<ConversationEntity>,
    selectedConversationId: Long?,
    messages: List<MessageEntity>,
    streamingText: String?,
    isSending: Boolean,
    onSelectConversation: (Long?) -> Unit,
    onNewConversation: (modelId: Long, agentId: Long) -> Unit,
    onDeleteConversation: (ConversationEntity) -> Unit,
    onSend: (ConversationEntity, ModelConfigEntity, AgentEntity?, String) -> Unit,
    onSendNew: (ModelConfigEntity, AgentEntity?, String) -> Unit,
    onSendController: (ConversationEntity, ModelConfigEntity, String) -> Unit,
    onSendControllerNew: (ModelConfigEntity, String) -> Unit,
    onStop: () -> Unit,
    onGoModels: () -> Unit
) {
    val usableModels = models.filter { it.enabled && (it.hasKey || it.provider == "ollama") }
    var selectedModelId by remember(usableModels) {
        mutableStateOf(usableModels.firstOrNull()?.id ?: 0L)
    }
    var selectedAgentId by remember { mutableStateOf(0L) }
    var input by remember { mutableStateOf("") }
    val conversation = conversations.firstOrNull { it.id == selectedConversationId }
    val model = usableModels.firstOrNull { it.id == selectedModelId }
        ?: usableModels.firstOrNull()
    val agent = agents.firstOrNull { it.id == selectedAgentId && it.enabled }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingText) {
        val count = messages.size + if (streamingText != null) 1 else 0
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 20.dp)
    ) {
        PageHeader("AI 对话", "多模型切换 · 总控协作 · 流式回答")

        if (usableModels.isEmpty()) {
            EmptyState(
                "还没有可用的模型",
                "先到个人中心启用一个模型并填入 API Key（Ollama 无需 Key），再回来对话。"
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onGoModels, modifier = Modifier.fillMaxWidth()) {
                Text("去配置模型")
            }
            return@Column
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            usableModels.forEach { item ->
                FilterChip(
                    selected = model?.id == item.id,
                    onClick = { selectedModelId = item.id },
                    label = { Text(item.name) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedAgentId == -1L,
                onClick = { selectedAgentId = -1L },
                label = { Text("总控协作") }
            )
            FilterChip(
                selected = selectedAgentId == 0L,
                onClick = { selectedAgentId = 0L },
                label = { Text("直接对话") }
            )
            agents.filter { it.enabled }.forEach { item ->
                FilterChip(
                    selected = selectedAgentId == item.id,
                    onClick = { selectedAgentId = item.id },
                    label = { Text(item.name) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "对话历史",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                onNewConversation(model?.id ?: 0L, selectedAgentId)
            }) {
                Icon(Icons.Filled.Add, contentDescription = "新建对话")
            }
        }
        if (conversations.isEmpty()) {
            Text(
                "暂无对话，点右上角加号新建，或直接在下方输入发送。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                conversations.forEach { item ->
                    FilterChip(
                        selected = item.id == selectedConversationId,
                        onClick = { onSelectConversation(item.id) },
                        label = { Text(item.title) }
                    )
                }
            }
        }
        if (conversation != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = { onDeleteConversation(conversation) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "删除当前对话")
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (conversation == null && messages.isEmpty()) {
                item {
                    EmptyState("开始一次新对话", "选择模型和 Agent，在下方输入你的问题。")
                }
            }
            items(messages, key = { it.id }) { message ->
                MessageBubble(message.role, message.content)
            }
            if (streamingText != null) {
                item {
                    MessageBubble(
                        "assistant",
                        streamingText.ifEmpty { "正在思考…" }
                    )
                }
            }
        }

        val doSend = {
            val text = input.trim()
            val currentModel = model
            if (text.isNotEmpty() && currentModel != null && !isSending) {
                input = ""
                if (selectedAgentId == -1L) {
                    if (conversation == null) onSendControllerNew(currentModel, text)
                    else onSendController(conversation, currentModel, text)
                } else if (conversation == null) {
                    onSendNew(currentModel, agent, text)
                } else {
                    onSend(conversation, currentModel, agent, text)
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text(if (selectedAgentId == -1L) "给总控派一个任务…" else "问任何 AI…") },
                shape = RoundedCornerShape(28.dp),
                maxLines = 4,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    cursorColor = MaterialTheme.colorScheme.primary
                ),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    imeAction = androidx.compose.ui.text.input.ImeAction.Send
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onSend = { doSend() }
                )
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSending || input.isNotBlank()) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable(enabled = isSending || input.isNotBlank()) {
                        if (isSending) onStop() else doSend()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isSending) Icons.Filled.Stop else Icons.AutoMirrored.Filled.Send,
                    contentDescription = if (isSending) "停止生成" else "发送",
                    modifier = Modifier.size(22.dp),
                    tint = if (isSending || input.isNotBlank())
                        MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(role: String, content: String) {
    val isUser = role == "user"
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .then(
                    if (isUser) Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 11.dp)
                    else Modifier.padding(horizontal = 2.dp, vertical = 4.dp)
                )
        ) {
            if (!isUser) {
                Text(
                    text = if (role == "system") "总控协作" else "AI",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(3.dp))
            }
            Text(
                text = content,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
