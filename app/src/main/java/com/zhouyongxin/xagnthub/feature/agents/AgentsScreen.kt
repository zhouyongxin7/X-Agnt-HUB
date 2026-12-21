package com.zhouyongxin.xagnthub.feature.agents

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zhouyongxin.xagnthub.core.ui.EmptyState
import com.zhouyongxin.xagnthub.core.ui.HubCard
import com.zhouyongxin.xagnthub.core.ui.PageHeader
import com.zhouyongxin.xagnthub.data.db.AgentEntity
import com.zhouyongxin.xagnthub.data.db.ModelConfigEntity

@Composable
fun AgentsScreen(
    agents: List<AgentEntity>,
    models: List<ModelConfigEntity>,
    onSave: (AgentEntity, () -> Unit) -> Unit,
    onDelete: (AgentEntity) -> Unit
) {
    var editing by remember { mutableStateOf<AgentEntity?>(null) }
    var creating by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    PageHeader("Agent 管理", "总控 + 专业部门 · V1.0 可建队与指定对话")
                }
                IconButton(onClick = { creating = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "新建 Agent")
                }
            }
        }
        item {
            Text(
                "说明：V1.0 已实现 Agent 创建、编辑、选模型与系统提示词，并可在 AI 对话中指定 Agent 对话；" +
                    "总控自动拆任务、多 Agent 协作调度将在 V1.2 上线，这里不模拟未实现功能。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (agents.isEmpty()) {
            item { EmptyState("暂无 Agent", "点右上角加号创建你的第一个 Agent。") }
        }
        items(agents, key = { it.id }) { agent ->
            HubCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(agent.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                agent.role.ifBlank { "未填写职责" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = agent.enabled,
                            onCheckedChange = { enabled ->
                                onSave(agent.copy(enabled = enabled)) {}
                            }
                        )
                        IconButton(onClick = { editing = agent }) {
                            Icon(Icons.Filled.Edit, contentDescription = "编辑 Agent")
                        }
                        IconButton(onClick = { onDelete(agent) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "删除 Agent")
                        }
                    }
                    val modelName = models.firstOrNull { it.id == agent.modelConfigId }?.name
                    Text(
                        text = "绑定模型：${modelName ?: "跟随对话页选择"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (agent.systemPrompt.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = agent.systemPrompt,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (creating) {
        AgentEditorDialog(
            initial = AgentEntity(name = "", role = "", systemPrompt = ""),
            models = models,
            onDismiss = { creating = false },
            onSave = { agent -> onSave(agent) { creating = false } }
        )
    }
    editing?.let { agent ->
        AgentEditorDialog(
            initial = agent,
            models = models,
            onDismiss = { editing = null },
            onSave = { updated -> onSave(updated) { editing = null } }
        )
    }
}

@Composable
private fun AgentEditorDialog(
    initial: AgentEntity,
    models: List<ModelConfigEntity>,
    onDismiss: () -> Unit,
    onSave: (AgentEntity) -> Unit
) {
    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var role by remember(initial.id) { mutableStateOf(initial.role) }
    var prompt by remember(initial.id) { mutableStateOf(initial.systemPrompt) }
    var modelId by remember(initial.id) { mutableStateOf(initial.modelConfigId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "新建 Agent" else "编辑 Agent") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("名称") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = role, onValueChange = { role = it },
                    label = { Text("职责") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = prompt, onValueChange = { prompt = it },
                    label = { Text("系统提示词") },
                    modifier = Modifier.fillMaxWidth(), minLines = 3
                )
                Text("绑定模型", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = modelId == 0L,
                        onClick = { modelId = 0L },
                        label = { Text("跟随对话选择") }
                    )
                    models.forEach { model ->
                        FilterChip(
                            selected = modelId == model.id,
                            onClick = { modelId = model.id },
                            label = { Text(model.name) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            role = role.trim(),
                            systemPrompt = prompt.trim(),
                            modelConfigId = modelId
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
