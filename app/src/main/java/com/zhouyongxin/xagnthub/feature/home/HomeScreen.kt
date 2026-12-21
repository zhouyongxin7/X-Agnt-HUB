package com.zhouyongxin.xagnthub.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.zhouyongxin.xagnthub.R
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zhouyongxin.xagnthub.core.ui.EmptyState
import com.zhouyongxin.xagnthub.core.ui.HubCard
import com.zhouyongxin.xagnthub.core.ui.PageHeader
import com.zhouyongxin.xagnthub.core.ui.SectionTitle
import com.zhouyongxin.xagnthub.core.ui.StatBlock
import com.zhouyongxin.xagnthub.core.ui.StatusText
import com.zhouyongxin.xagnthub.data.db.AgentEntity
import com.zhouyongxin.xagnthub.data.db.AutomationTaskEntity
import com.zhouyongxin.xagnthub.data.db.ConversationEntity
import com.zhouyongxin.xagnthub.data.db.ModelConfigEntity

@Composable
fun HomeScreen(
    models: List<ModelConfigEntity>,
    agents: List<AgentEntity>,
    conversations: List<ConversationEntity>,
    automationTasks: List<AutomationTaskEntity>,
    messageCount: Int,
    onGoChat: () -> Unit,
    onGoModels: () -> Unit,
    onGoAgents: () -> Unit
) {
    val connected = models.count { it.isConnected }
    val totalCalls = models.sumOf { it.callCount }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.logo_yx),
                    contentDescription = "永鑫科技",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(44.dp)
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        "X Agnt HUB",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "集成 AI 智能控制 · 所有数据保存在本机",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            HubCard {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("总控状态", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (connected > 0) {
                            "已有 $connected 个模型通过连接测试，可以开始对话。任务调度引擎将在 V1.2 上线。"
                        } else {
                            "尚未连接任何模型。先到个人中心填入 API Key 并通过连接测试，总控才能工作。"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onGoChat) { Text("开始对话") }
                        OutlinedButton(onClick = onGoModels) { Text("配置模型") }
                    }
                }
            }
        }
        item {
            HubCard {
                Row(
                    modifier = Modifier.padding(vertical = 18.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatBlock("$connected/${models.size}", "已连接模型", Modifier.weight(1f))
                    StatBlock("${agents.count { it.enabled }}", "可用 Agent", Modifier.weight(1f))
                    StatBlock("${conversations.size}", "对话", Modifier.weight(1f))
                    StatBlock("$totalCalls", "模型调用", Modifier.weight(1f))
                }
            }
        }
        item { SectionTitle("模型连接状态") }
        if (models.isEmpty()) {
            item { EmptyState("暂无模型配置", "到个人中心添加你的第一个 AI 模型。") }
        } else {
            items(models, key = { it.id }) { model ->
                HubCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(model.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = model.modelId.ifBlank { "未填写模型 ID" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusText(
                                connected = model.isConnected,
                                configured = model.hasKey || model.provider == "ollama",
                                enabled = model.enabled
                            )
                        }
                    }
                }
            }
        }
        item { SectionTitle("运行概况") }
        item {
            HubCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "本地消息 $messageCount 条 · 自动化任务 ${automationTasks.size} 个" +
                            "（已启用 ${automationTasks.count { it.enabled }} 个）",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Token 用量统计将在接入各家用量接口后显示，V1.0 不估算、不造假。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = onGoAgents) { Text("查看 Agent 团队") }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
