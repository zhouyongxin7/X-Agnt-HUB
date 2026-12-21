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
    val note: String = "",
    /** Official page where the user applies for an API key. */
    val keyUrl: String = "",
    /** Brand colour (ARGB) for the provider logo mark. */
    val brandColor: Long = 0xFF1D1D1F,
    /** Short logo mark letter shown in the brand tile. */
    val mark: String = "AI",
    /** Vendor domain; its official favicon is used as the real logo. */
    val logoDomain: String = "",
    /** Pricing tier: "free" / "freemium" (free quota) / "paid". */
    val tier: String = "paid"
)

object ProviderPresets {
    val all: List<ProviderPreset> = listOf(
        ProviderPreset("openai", "OpenAI", "https://api.openai.com/v1", "gpt-6.3-astra",
            keyUrl = "https://platform.openai.com/api-keys", brandColor = 0xFF000000, mark = "O", logoDomain = "openai.com"),
        ProviderPreset("claude", "Claude", "https://api.anthropic.com/v1", "claude-sonnet-5-5",
            note = "经 OpenAI 兼容接口接入",
            keyUrl = "https://console.anthropic.com/settings/keys", brandColor = 0xFFD97757, mark = "C", logoDomain = "anthropic.com"),
        ProviderPreset("gemini", "Gemini",
            "https://generativelanguage.googleapis.com/v1beta/openai", "gemini-3.8-flash",
            note = "经 OpenAI 兼容接口接入",
            keyUrl = "https://aistudio.google.com/apikey", brandColor = 0xFF4285F4, mark = "G", logoDomain = "gemini.google.com", tier = "freemium"),
        ProviderPreset("deepseek", "DeepSeek", "https://api.deepseek.com", "deepseek-flash",
            keyUrl = "https://platform.deepseek.com/api_keys", brandColor = 0xFF4D6BFE, mark = "D", logoDomain = "deepseek.com"),
        ProviderPreset("qwen", "通义千问",
            "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen3.8-flash",
            keyUrl = "https://bailian.console.aliyun.com/?tab=model#/api-key",
            brandColor = 0xFF6C3CE9, mark = "Q", logoDomain = "tongyi.aliyun.com", tier = "freemium"),
        ProviderPreset("zhipu", "智谱 AI",
            "https://open.bigmodel.cn/api/paas/v4", "glm-4.7-flash",
            note = "免费模型",
            keyUrl = "https://open.bigmodel.cn/usercenter/apikeys",
            brandColor = 0xFF3859FF, mark = "智", logoDomain = "bigmodel.cn", tier = "free"),
        ProviderPreset("kimi", "Kimi · 月之暗面",
            "https://api.moonshot.cn/v1", "kimi-k3.1-pro",
            keyUrl = "https://platform.kimi.com/console/api-keys",
            brandColor = 0xFF16191E, mark = "K", logoDomain = "kimi.com"),
        ProviderPreset("doubao", "豆包 · 火山方舟",
            "https://ark.cn-beijing.volces.com/api/v3", "doubao-seed-2-2-turbo-261215",
            note = "需在方舟控制台开通模型",
            keyUrl = "https://ark.volcengine.com/region:cn-beijing/apikey",
            brandColor = 0xFF3370FF, mark = "豆", logoDomain = "doubao.com", tier = "freemium"),
        ProviderPreset("ernie", "文心一言 · 百度千帆",
            "https://qianfan.baidubce.com/v2", "ernie-4.5-turbo-128k",
            keyUrl = "https://console.bce.baidu.com/qianfan/ais/console/applicationConsole/application",
            brandColor = 0xFF2932E1, mark = "文", logoDomain = "yiyan.baidu.com", tier = "freemium"),
        ProviderPreset("hunyuan", "腾讯混元",
            "https://api.hunyuan.cloud.tencent.com/v1", "hunyuan-turbos-latest",
            keyUrl = "https://console.cloud.tencent.com/hunyuan/api-key",
            brandColor = 0xFF0052D9, mark = "混", logoDomain = "hunyuan.tencent.com", tier = "freemium"),
        ProviderPreset("minimax", "MiniMax",
            "https://api.minimaxi.com/v1", "MiniMax-M2",
            keyUrl = "https://platform.minimaxi.com/user-center/basic-information/interface-key",
            brandColor = 0xFFE73562, mark = "M", logoDomain = "minimaxi.com", tier = "freemium"),
        ProviderPreset("stepfun", "阶跃星辰 StepFun",
            "https://api.stepfun.com/v1", "step-2-16k",
            keyUrl = "https://platform.stepfun.com/interface-key",
            brandColor = 0xFF0057FF, mark = "阶", logoDomain = "stepfun.com", tier = "freemium"),
        ProviderPreset("yi", "零一万物 Yi",
            "https://api.lingyiwanwu.com/v1", "yi-large",
            keyUrl = "https://platform.lingyiwanwu.com/apikeys",
            brandColor = 0xFF003425, mark = "一", logoDomain = "lingyiwanwu.com", tier = "freemium"),
        ProviderPreset("spark", "讯飞星火",
            "https://spark-api-open.xf-yun.com/v1", "generalv3.5",
            keyUrl = "https://console.xfyun.cn/services/bm35",
            brandColor = 0xFF0070F3, mark = "星", logoDomain = "xinghuo.xfyun.cn", tier = "freemium"),
        ProviderPreset("grok", "Grok · xAI",
            "https://api.x.ai/v1", "grok-4.7",
            keyUrl = "https://console.x.ai", brandColor = 0xFF000000, mark = "X", logoDomain = "x.ai"),
        ProviderPreset("mistral", "Mistral AI",
            "https://api.mistral.ai/v1", "mistral-large-latest",
            keyUrl = "https://console.mistral.ai/api-keys",
            brandColor = 0xFFFF7000, mark = "M", logoDomain = "mistral.ai", tier = "freemium"),
        ProviderPreset("cohere", "Cohere",
            "https://api.cohere.com/compatibility/v1", "command-a-03-2025",
            keyUrl = "https://dashboard.cohere.com/api-keys",
            brandColor = 0xFF39594D, mark = "Co", logoDomain = "cohere.com", tier = "freemium"),
        ProviderPreset("perplexity", "Perplexity",
            "https://api.perplexity.ai", "sonar",
            keyUrl = "https://www.perplexity.ai/settings/api",
            brandColor = 0xFF20808D, mark = "P", logoDomain = "perplexity.ai"),
        ProviderPreset("openrouter", "OpenRouter（聚合）",
            "https://openrouter.ai/api/v1", "openrouter/free",
            note = "一把 Key 用各家模型",
            keyUrl = "https://openrouter.ai/keys",
            brandColor = 0xFF6467F2, mark = "OR", logoDomain = "openrouter.ai", tier = "free"),
        ProviderPreset("siliconflow", "硅基流动（聚合）",
            "https://api.siliconflow.cn/v1", "deepseek-ai/DeepSeek-V4-Flash",
            note = "一把 Key 用各家开源模型",
            keyUrl = "https://cloud.siliconflow.cn/account/ak",
            brandColor = 0xFF7C3AED, mark = "硅", logoDomain = "siliconflow.cn", tier = "freemium"),
        ProviderPreset("groq", "Groq",
            "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile",
            keyUrl = "https://console.groq.com/keys",
            brandColor = 0xFFF55036, mark = "Gq", logoDomain = "groq.com", tier = "freemium"),
        ProviderPreset("together", "Together AI",
            "https://api.together.xyz/v1", "meta-llama/Llama-3.3-70B-Instruct-Turbo",
            keyUrl = "https://api.together.ai/settings/api-keys",
            brandColor = 0xFF0F6FFF, mark = "T", logoDomain = "together.ai", tier = "freemium"),
        ProviderPreset(
            "ollama", "Ollama（本地）", "http://10.0.2.2:11434/v1", "llama3.1",
            needsKey = false, note = "本地服务，真机填电脑局域网 IP",
            keyUrl = "https://ollama.com/download", brandColor = 0xFF000000, mark = "Ol", logoDomain = "ollama.com", tier = "free"
        ),
        ProviderPreset("custom", "自定义兼容 API", "", "",
            note = "任何 OpenAI 兼容接口", brandColor = 0xFF6E6E73, mark = "+", tier = "freemium")
    )

    fun byProvider(provider: String): ProviderPreset? =
        all.firstOrNull { it.provider == provider }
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
