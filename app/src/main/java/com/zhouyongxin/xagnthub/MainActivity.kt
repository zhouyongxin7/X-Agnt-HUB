package com.zhouyongxin.xagnthub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zhouyongxin.xagnthub.core.theme.XAgntHubTheme
import com.zhouyongxin.xagnthub.feature.HubViewModel
import com.zhouyongxin.xagnthub.feature.agents.AgentsScreen
import com.zhouyongxin.xagnthub.feature.automation.AutomationScreen
import com.zhouyongxin.xagnthub.feature.chat.ChatScreen
import com.zhouyongxin.xagnthub.feature.home.HomeScreen
import com.zhouyongxin.xagnthub.feature.profile.ProfileScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            XAgntHubTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    HubApp()
                }
            }
        }
    }
}

private data class Tab(val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("首页", Icons.Filled.Home),
    Tab("AI 对话", Icons.Filled.ChatBubble),
    Tab("Agent", Icons.Filled.SmartToy),
    Tab("自动化", Icons.Filled.Bolt),
    Tab("个人中心", Icons.Filled.Person)
)

@Composable
private fun HubApp(viewModel: HubViewModel = viewModel()) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val models by viewModel.modelConfigs.collectAsState()
    val conversations by viewModel.conversations.collectAsState()
    val agents by viewModel.agents.collectAsState()
    val automationTasks by viewModel.automationTasks.collectAsState()
    val messageCount by viewModel.messageCount.collectAsState()
    val selectedConversationId by viewModel.selectedConversationId.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val streamingText by viewModel.streamingText.collectAsState()
    val isSending by viewModel.isSending.collectAsState()
    val notice by viewModel.notice.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(notice) {
        val text = notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.clearNotice()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> HomeScreen(
                    models = models,
                    agents = agents,
                    conversations = conversations,
                    automationTasks = automationTasks,
                    messageCount = messageCount,
                    onGoChat = { selectedTab = 1 },
                    onGoModels = { selectedTab = 4 },
                    onGoAgents = { selectedTab = 2 }
                )
                1 -> ChatScreen(
                    models = models,
                    agents = agents,
                    conversations = conversations,
                    selectedConversationId = selectedConversationId,
                    messages = messages,
                    streamingText = streamingText,
                    isSending = isSending,
                    onSelectConversation = viewModel::selectConversation,
                    onNewConversation = { modelId, agentId ->
                        viewModel.newConversation(modelId, agentId) {}
                    },
                    onDeleteConversation = viewModel::deleteConversation,
                    onSend = viewModel::sendMessage,
                    onStop = viewModel::stopSending,
                    onGoModels = { selectedTab = 4 }
                )
                2 -> AgentsScreen(
                    agents = agents,
                    models = models,
                    onSave = viewModel::saveAgent,
                    onDelete = viewModel::deleteAgent
                )
                3 -> AutomationScreen(
                    tasks = automationTasks,
                    onSave = viewModel::saveAutomationTask,
                    onDelete = viewModel::deleteAutomationTask,
                    onSetEnabled = viewModel::setAutomationEnabled
                )
                else -> ProfileScreen(
                    models = models,
                    onSaveModel = viewModel::saveModelConfig,
                    onDeleteModel = viewModel::deleteModelConfig,
                    onSetModelEnabled = viewModel::setModelEnabled,
                    onTestModel = viewModel::testModel
                )
            }
        }
    }
}
