import Foundation
import SwiftUI

struct ProviderPreset: Identifiable {
    let provider: String
    let displayName: String
    let baseURL: String
    let modelID: String
    var needsKey: Bool = true
    var note: String = ""
    var keyURL: String = ""
    var brandHex: UInt32 = 0x1D1D1F
    var mark: String = "AI"
    var tier: String = "paid" // free / freemium / paid
    var id: String { provider }
    var brandColor: Color {
        Color(red: Double((brandHex >> 16) & 0xFF) / 255,
              green: Double((brandHex >> 8) & 0xFF) / 255,
              blue: Double(brandHex & 0xFF) / 255)
    }
}

enum ProviderPresets {
    static let all: [ProviderPreset] = [
        .init(provider: "openai", displayName: "OpenAI", baseURL: "https://api.openai.com/v1", modelID: "gpt-6.3-astra", keyURL: "https://platform.openai.com/api-keys", brandHex: 0x000000, mark: "O"),
        .init(provider: "claude", displayName: "Claude", baseURL: "https://api.anthropic.com/v1", modelID: "claude-sonnet-5-5", note: "经 OpenAI 兼容接口接入", keyURL: "https://console.anthropic.com/settings/keys", brandHex: 0xD97757, mark: "C"),
        .init(provider: "gemini", displayName: "Gemini", baseURL: "https://generativelanguage.googleapis.com/v1beta/openai", modelID: "gemini-3.8-flash", note: "经 OpenAI 兼容接口接入", keyURL: "https://aistudio.google.com/apikey", brandHex: 0x4285F4, mark: "G", tier: "freemium"),
        .init(provider: "deepseek", displayName: "DeepSeek", baseURL: "https://api.deepseek.com", modelID: "deepseek-flash", keyURL: "https://platform.deepseek.com/api_keys", brandHex: 0x4D6BFE, mark: "D"),
        .init(provider: "qwen", displayName: "通义千问", baseURL: "https://dashscope.aliyuncs.com/compatible-mode/v1", modelID: "qwen3.8-flash", keyURL: "https://bailian.console.aliyun.com/?tab=model#/api-key", brandHex: 0x6C3CE9, mark: "Q", tier: "freemium"),
        .init(provider: "zhipu", displayName: "智谱 AI", baseURL: "https://open.bigmodel.cn/api/paas/v4", modelID: "glm-4.7-flash", note: "免费模型", keyURL: "https://open.bigmodel.cn/usercenter/apikeys", brandHex: 0x3859FF, mark: "智", tier: "free"),
        .init(provider: "kimi", displayName: "Kimi · 月之暗面", baseURL: "https://api.moonshot.cn/v1", modelID: "kimi-k3.1-pro", note: "国内站 Key，与国际站不互通；需充值解锁", keyURL: "https://platform.kimi.com/console/api-keys", brandHex: 0x16191E, mark: "K"),
        .init(provider: "doubao", displayName: "豆包 · 火山方舟", baseURL: "https://ark.cn-beijing.volces.com/api/v3", modelID: "doubao-seed-2-2-turbo-261215", note: "需在方舟控制台开通模型", keyURL: "https://ark.volcengine.com/region:cn-beijing/apikey", brandHex: 0x3370FF, mark: "豆", tier: "freemium"),
        .init(provider: "ernie", displayName: "文心一言 · 百度千帆", baseURL: "https://qianfan.baidubce.com/v2", modelID: "ernie-5.1", note: "填千帆 API Key（bce-v3/ALTAK-…）", keyURL: "https://console.bce.baidu.com/qianfan/ais/console/applicationConsole/application", brandHex: 0x2932E1, mark: "文", tier: "freemium"),
        .init(provider: "hunyuan", displayName: "腾讯混元", baseURL: "https://tokenhub.tencentmaas.com/v1", modelID: "hy4-flash", note: "TokenHub 广州站 Key，与新加坡站不互通", keyURL: "https://console.cloud.tencent.com/hunyuan/api-key", brandHex: 0x0052D9, mark: "混", tier: "freemium"),
        .init(provider: "minimax", displayName: "MiniMax", baseURL: "https://api.minimaxi.com/v1", modelID: "MiniMax-M3.1-Flash", keyURL: "https://platform.minimaxi.com/user-center/basic-information/interface-key", brandHex: 0xE73562, mark: "M", tier: "freemium"),
        .init(provider: "stepfun", displayName: "阶跃星辰 StepFun", baseURL: "https://api.stepfun.com/v1", modelID: "step-3.7-flash", keyURL: "https://platform.stepfun.com/interface-key", brandHex: 0x0057FF, mark: "阶", tier: "freemium"),
        .init(provider: "spark", displayName: "讯飞星火", baseURL: "https://spark-api-open.xf-yun.com/v1", modelID: "4.0Ultra", note: "Key 填控制台的 APIPassword，不是 APIKey", keyURL: "https://console.xfyun.cn/services/bm35", brandHex: 0x0070F3, mark: "星", tier: "freemium"),
        .init(provider: "grok", displayName: "Grok · xAI", baseURL: "https://api.x.ai/v1", modelID: "grok-4.7", keyURL: "https://console.x.ai", brandHex: 0x000000, mark: "X"),
        .init(provider: "mistral", displayName: "Mistral AI", baseURL: "https://api.mistral.ai/v1", modelID: "mistral-large-latest", keyURL: "https://console.mistral.ai/api-keys", brandHex: 0xFF7000, mark: "M", tier: "freemium"),
        .init(provider: "cohere", displayName: "Cohere", baseURL: "https://api.cohere.ai/compatibility/v1", modelID: "command-a-plus-05-2026", keyURL: "https://dashboard.cohere.com/api-keys", brandHex: 0x39594D, mark: "Co", tier: "freemium"),
        .init(provider: "openrouter", displayName: "OpenRouter（聚合）", baseURL: "https://openrouter.ai/api/v1", modelID: "openrouter/free", note: "一把 Key 用各家模型", keyURL: "https://openrouter.ai/keys", brandHex: 0x6467F2, mark: "OR", tier: "free"),
        .init(provider: "siliconflow", displayName: "硅基流动（聚合）", baseURL: "https://api.siliconflow.cn/v1", modelID: "deepseek-ai/DeepSeek-V4-Flash", note: "一把 Key 用各家开源模型", keyURL: "https://cloud.siliconflow.cn/account/ak", brandHex: 0x7C3AED, mark: "硅", tier: "freemium"),
        .init(provider: "groq", displayName: "Groq", baseURL: "https://api.groq.com/openai/v1", modelID: "openai/gpt-oss-120b", keyURL: "https://console.groq.com/keys", brandHex: 0xF55036, mark: "Gq", tier: "freemium"),
        .init(provider: "together", displayName: "Together AI", baseURL: "https://api.together.ai/v1", modelID: "moonshotai/Kimi-K3.1-Pro", keyURL: "https://api.together.ai/settings/api-keys", brandHex: 0x0F6FFF, mark: "T", tier: "freemium"),
        .init(provider: "ollama", displayName: "Ollama（本地）", baseURL: "http://192.168.1.100:11434/v1", modelID: "llama3.1", needsKey: false, note: "改成电脑局域网 IP；电脑需设 OLLAMA_HOST=0.0.0.0 并先 pull 模型", keyURL: "https://ollama.com/download", brandHex: 0x000000, mark: "Ol", tier: "free"),
        .init(provider: "custom", displayName: "自定义兼容 API", baseURL: "", modelID: "", note: "任何 OpenAI 兼容接口", brandHex: 0x6E6E73, mark: "+", tier: "freemium")
    ]
    static func byProvider(_ provider: String) -> ProviderPreset? { all.first { $0.provider == provider } }
}

struct ModelConfig: Identifiable, Codable, Equatable {
    var id: UUID = UUID()
    var provider: String
    var name: String
    var baseURL: String
    var modelID: String
    var enabled: Bool = false
    var temperature: Double = 0.7
    var lastTestOk: Bool = false
    var lastTestAt: Date? = nil
    var callCount: Int = 0
    var preset: ProviderPreset? { ProviderPresets.byProvider(provider) }
    var tier: String { preset?.tier ?? "paid" }
    var needsKey: Bool { preset?.needsKey ?? true }
}

struct Agent: Identifiable, Codable, Equatable {
    var id: UUID = UUID()
    var name: String
    var role: String
    var prompt: String
    var modelConfigID: UUID? = nil
    var permission: String = "仅对话" // 仅对话 / 可执行自动化 / 敏感操作需确认
    var enabled: Bool = true
}

struct ChatMessage: Identifiable, Codable, Equatable {
    var id: UUID = UUID()
    var role: String // user / assistant / system(process display)
    var content: String
    var date: Date = Date()
    var isProcess: Bool = false
}

struct Conversation: Identifiable, Codable, Equatable {
    var id: UUID = UUID()
    var title: String
    var messages: [ChatMessage] = []
    var createdAt: Date = Date()
}

struct AutomationTask: Identifiable, Codable, Equatable {
    var id: UUID = UUID()
    var name: String
    var prompt: String
    var modelConfigID: UUID? = nil
    var intervalHours: Int = 0 // 0 = 仅手动
    var enabled: Bool = true
    var lastStatus: String = "未运行"
    var lastRunAt: Date? = nil
}

struct AutomationLog: Identifiable, Codable, Equatable {
    var id: UUID = UUID()
    var taskID: UUID
    var date: Date = Date()
    var success: Bool
    var summary: String
}

struct DepartmentSeed { let name: String; let role: String; let prompt: String }
enum DepartmentSeeds {
    static let all: [DepartmentSeed] = [
        .init(name: "CEO · 总控", role: "全局决策与任务调度", prompt: "你是 X Agnt HUB 的总控 CEO，负责理解用户目标、拆解任务、分配给专业 Agent 并整合最终成果。"),
        .init(name: "COO · 协调", role: "任务协调与执行监督", prompt: "你是 COO，负责协调各部门进度、发现阻塞并向总控汇报。"),
        .init(name: "CTO · 技术部", role: "技术开发与代码编写", prompt: "你是 CTO，负责技术方案、代码编写与问题排查，回答给出可执行步骤。"),
        .init(name: "设计部", role: "UI、图片与海报设计", prompt: "你是设计部，负责界面、视觉与排版建议，风格简约高级。"),
        .init(name: "研究部", role: "资料收集与整理", prompt: "你是研究部，负责收集资料、对比信息并给出有依据的结论。"),
        .init(name: "数据部", role: "数据处理、分析与报告", prompt: "你是数据部，负责数据清洗、统计分析与报告撰写。"),
        .init(name: "办公部", role: "文档、邮件与日程", prompt: "你是办公部，负责文档起草、邮件润色与日程安排。"),
        .init(name: "执行部", role: "工具调用与自动化操作", prompt: "你是执行部，负责按计划执行具体操作，敏感操作先请求用户确认。")
    ]
}
