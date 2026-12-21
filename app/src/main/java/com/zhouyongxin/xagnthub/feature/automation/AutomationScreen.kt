package com.zhouyongxin.xagnthub.feature.automation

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import com.zhouyongxin.xagnthub.data.db.AutomationTaskEntity

@Composable
fun AutomationScreen(
    tasks: List<AutomationTaskEntity>,
    onSave: (AutomationTaskEntity, () -> Unit) -> Unit,
    onDelete: (AutomationTaskEntity) -> Unit,
    onSetEnabled: (AutomationTaskEntity, Boolean) -> Unit
) {
    var editing by remember { mutableStateOf<AutomationTaskEntity?>(null) }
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
                    PageHeader("自动化", "定时任务与工作流 · 本地保存")
                }
                IconButton(onClick = { creating = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "新建自动化任务")
                }
            }
        }
        item {
            Text(
                "说明：V1.0 已实现自动化任务的创建、编辑、启停与本地保存；后台定时执行、工作流引擎与人工审批" +
                    "将在 V1.3 上线。启用开关目前只保存状态，不会在后台偷偷执行，也不会绕过系统权限。" +
                    "删除文件、发送信息、支付等敏感操作将来必须二次确认。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (tasks.isEmpty()) {
            item {
                EmptyState(
                    "暂无自动化任务",
                    "点右上角加号，先把想自动化的事记下来，V1.3 引擎上线后即可执行。"
                )
            }
        }
        items(tasks, key = { it.id }) { task ->
            HubCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = task.schedule.ifBlank { "未设置触发时间" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = task.enabled,
                            onCheckedChange = { onSetEnabled(task, it) }
                        )
                        IconButton(onClick = { editing = task }) {
                            Icon(Icons.Filled.Edit, contentDescription = "编辑任务")
                        }
                        IconButton(onClick = { onDelete(task) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "删除任务")
                        }
                    }
                    if (task.description.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(task.description, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        text = if (task.lastRunAt == 0L) "尚未执行" else "上次执行：${task.lastRunAt}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (creating) {
        TaskEditorDialog(
            initial = AutomationTaskEntity(title = ""),
            onDismiss = { creating = false },
            onSave = { task -> onSave(task) { creating = false } }
        )
    }
    editing?.let { task ->
        TaskEditorDialog(
            initial = task,
            onDismiss = { editing = null },
            onSave = { updated -> onSave(updated) { editing = null } }
        )
    }
}

@Composable
private fun TaskEditorDialog(
    initial: AutomationTaskEntity,
    onDismiss: () -> Unit,
    onSave: (AutomationTaskEntity) -> Unit
) {
    var title by remember(initial.id) { mutableStateOf(initial.title) }
    var description by remember(initial.id) { mutableStateOf(initial.description) }
    var schedule by remember(initial.id) { mutableStateOf(initial.schedule) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "新建自动化任务" else "编辑自动化任务") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title, onValueChange = { title = it },
                    label = { Text("任务名称") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description, onValueChange = { description = it },
                    label = { Text("要做什么") },
                    modifier = Modifier.fillMaxWidth(), minLines = 2
                )
                OutlinedTextField(
                    value = schedule, onValueChange = { schedule = it },
                    label = { Text("触发时间（如：每天 08:00）") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            description = description.trim(),
                            schedule = schedule.trim()
                        )
                    )
                },
                enabled = title.isNotBlank()
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
