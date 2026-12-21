package com.zhouyongxin.xagnthub.domain.model

/** A chat turn sent to a model adapter. Pure domain type, no Android deps. */
data class ChatTurn(val role: String, val content: String)

/** Preset provider template. Ships unconnected; user adds their own key. */
data class ProviderPreset(
    val provider: String,
    val displayName: String,
    val baseUrl: String,
    val modelId: String,
    val needsKey: Boolean = true,
    val note: String = ""
)

object ProviderPresets {
    val all: List<ProviderPreset> = listOf(
        ProviderPreset("openai", "OpenAI", "https://api.openai.com/v1", "gpt-6.3-astra"),
        ProviderPreset(
            "claude", "Claude", "https://api.anthropic.com/v1", "claude-sonnet-5-5",
            note = "经 OpenAI 兼容接口接入"
        ),
        ProviderPreset(
            "gemini", "Gemini",
            "https://generativelanguage.googleapis.com/v1beta/openai", "gemini-3.8-flash",
            note = "经 OpenAI 兼容接口接入"
        ),
        ProviderPreset("deepseek", "DeepSeek", "https://api.deepseek.com", "deepseek-flash"),
        ProviderPreset(
            "qwen", "通义千问",
            "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen3.8-flash"
        ),
        ProviderPreset(
            "zhipu", "智谱 AI",
            "https://open.bigmodel.cn/api/paas/v4", "glm-4.7-flash"
        ),
        ProviderPreset(
            "ollama", "Ollama", "http://10.0.2.2:11434/v1", "llama3.1",
            needsKey = false, note = "本地服务，模拟器用 10.0.2.2，真机填电脑局域网 IP"
        ),
        ProviderPreset("custom", "自定义兼容 API", "", "", note = "任何 OpenAI 兼容接口")
    )
}

/** Built-in Agent departments from the product spec (seeded once, editable). */
data class DepartmentSeed(val name: String, val role: String, val prompt: String)

object DepartmentSeeds {
    val all: List<DepartmentSeed> = listOf(
        DepartmentSeed("CEO · 总控", "全局决策与任务调度", "你是 X Agnt HUB 的总控 CEO，负责理解用户目标、拆解任务、分配给专业 Agent 并整合最终成果。"),
        DepartmentSeed("COO · 协调", "任务协调与执行监督", "你是 COO，负责协调各部门进度、发现阻塞并向总控汇报。"),
        DepartmentSeed("CTO · 技术部", "技术开发与代码编写", "你是 CTO，负责技术方案、代码编写与问题排查，回答给出可执行步骤。"),
        DepartmentSeed("设计部", "UI、图片与海报设计", "你是设计部，负责界面、视觉与排版建议，风格简约高级。"),
        DepartmentSeed("研究部", "资料收集与整理", "你是研究部，负责收集资料、对比信息并给出有依据的结论。"),
        DepartmentSeed("数据部", "数据处理、分析与报告", "你是数据部，负责数据清洗、统计分析与报告撰写。"),
        DepartmentSeed("办公部", "文档、邮件与日程", "你是办公部，负责文档起草、邮件润色与日程安排。"),
        DepartmentSeed("执行部", "工具调用与自动化操作", "你是执行部，负责按计划执行具体操作，敏感操作先请求用户确认。")
    )
}
