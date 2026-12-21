// Provider presets mirrored from Android Models.kt (22 providers).
window.PROVIDER_PRESETS = [
  {
    "provider": "openai",
    "displayName": "OpenAI",
    "baseUrl": "https://api.openai.com/v1",
    "modelId": "gpt-6.3-astra",
    "needsKey": true,
    "note": "",
    "keyUrl": "https://platform.openai.com/api-keys",
    "brandColor": "#000000",
    "mark": "O",
    "tier": "paid"
  },
  {
    "provider": "claude",
    "displayName": "Claude",
    "baseUrl": "https://api.anthropic.com/v1",
    "modelId": "claude-sonnet-5-5",
    "needsKey": true,
    "note": "经 OpenAI 兼容接口接入",
    "keyUrl": "https://console.anthropic.com/settings/keys",
    "brandColor": "#D97757",
    "mark": "C",
    "tier": "paid"
  },
  {
    "provider": "gemini",
    "displayName": "Gemini",
    "baseUrl": "https://generativelanguage.googleapis.com/v1beta/openai",
    "modelId": "gemini-3.8-flash",
    "needsKey": true,
    "note": "经 OpenAI 兼容接口接入",
    "keyUrl": "https://aistudio.google.com/apikey",
    "brandColor": "#4285F4",
    "mark": "G",
    "tier": "freemium"
  },
  {
    "provider": "deepseek",
    "displayName": "DeepSeek",
    "baseUrl": "https://api.deepseek.com",
    "modelId": "deepseek-flash",
    "needsKey": true,
    "note": "",
    "keyUrl": "https://platform.deepseek.com/api_keys",
    "brandColor": "#4D6BFE",
    "mark": "D",
    "tier": "paid"
  },
  {
    "provider": "qwen",
    "displayName": "通义千问",
    "baseUrl": "https://dashscope.aliyuncs.com/compatible-mode/v1",
    "modelId": "qwen3.8-flash",
    "needsKey": true,
    "note": "",
    "keyUrl": "https://bailian.console.aliyun.com/?tab=model#/api-key",
    "brandColor": "#6C3CE9",
    "mark": "Q",
    "tier": "freemium"
  },
  {
    "provider": "zhipu",
    "displayName": "智谱 AI",
    "baseUrl": "https://open.bigmodel.cn/api/paas/v4",
    "modelId": "glm-4.7-flash",
    "needsKey": true,
    "note": "免费模型",
    "keyUrl": "https://open.bigmodel.cn/usercenter/apikeys",
    "brandColor": "#3859FF",
    "mark": "智",
    "tier": "free"
  },
  {
    "provider": "kimi",
    "displayName": "Kimi · 月之暗面",
    "baseUrl": "https://api.moonshot.cn/v1",
    "modelId": "kimi-k3.1-pro",
    "needsKey": true,
    "note": "国内站 Key，与国际站不互通；需充值解锁",
    "keyUrl": "https://platform.kimi.com/console/api-keys",
    "brandColor": "#16191E",
    "mark": "K",
    "tier": "paid"
  },
  {
    "provider": "doubao",
    "displayName": "豆包 · 火山方舟",
    "baseUrl": "https://ark.cn-beijing.volces.com/api/v3",
    "modelId": "doubao-seed-2-2-turbo-261215",
    "needsKey": true,
    "note": "需在方舟控制台开通模型",
    "keyUrl": "https://ark.volcengine.com/region:cn-beijing/apikey",
    "brandColor": "#3370FF",
    "mark": "豆",
    "tier": "freemium"
  },
  {
    "provider": "ernie",
    "displayName": "文心一言 · 百度千帆",
    "baseUrl": "https://qianfan.baidubce.com/v2",
    "modelId": "ernie-5.1",
    "needsKey": true,
    "note": "填千帆 API Key（bce-v3/ALTAK-…）",
    "keyUrl": "https://console.bce.baidu.com/qianfan/ais/console/applicationConsole/application",
    "brandColor": "#2932E1",
    "mark": "文",
    "tier": "freemium"
  },
  {
    "provider": "hunyuan",
    "displayName": "腾讯混元",
    "baseUrl": "https://tokenhub.tencentmaas.com/v1",
    "modelId": "hy4-flash",
    "needsKey": true,
    "note": "TokenHub 广州站 Key，与新加坡站不互通",
    "keyUrl": "https://console.cloud.tencent.com/hunyuan/api-key",
    "brandColor": "#0052D9",
    "mark": "混",
    "tier": "freemium"
  },
  {
    "provider": "minimax",
    "displayName": "MiniMax",
    "baseUrl": "https://api.minimaxi.com/v1",
    "modelId": "MiniMax-M3.1-Flash",
    "needsKey": true,
    "note": "",
    "keyUrl": "https://platform.minimaxi.com/user-center/basic-information/interface-key",
    "brandColor": "#E73562",
    "mark": "M",
    "tier": "freemium"
  },
  {
    "provider": "stepfun",
    "displayName": "阶跃星辰 StepFun",
    "baseUrl": "https://api.stepfun.com/v1",
    "modelId": "step-3.7-flash",
    "needsKey": true,
    "note": "",
    "keyUrl": "https://platform.stepfun.com/interface-key",
    "brandColor": "#0057FF",
    "mark": "阶",
    "tier": "freemium"
  },
  {
    "provider": "spark",
    "displayName": "讯飞星火",
    "baseUrl": "https://spark-api-open.xf-yun.com/v1",
    "modelId": "4.0Ultra",
    "needsKey": true,
    "note": "Key 填控制台的 APIPassword，不是 APIKey",
    "keyUrl": "https://console.xfyun.cn/services/bm35",
    "brandColor": "#0070F3",
    "mark": "星",
    "tier": "freemium"
  },
  {
    "provider": "grok",
    "displayName": "Grok · xAI",
    "baseUrl": "https://api.x.ai/v1",
    "modelId": "grok-4.7",
    "needsKey": true,
    "note": "",
    "keyUrl": "https://console.x.ai",
    "brandColor": "#000000",
    "mark": "X",
    "tier": "paid"
  },
  {
    "provider": "mistral",
    "displayName": "Mistral AI",
    "baseUrl": "https://api.mistral.ai/v1",
    "modelId": "mistral-large-latest",
    "needsKey": true,
    "note": "",
    "keyUrl": "https://console.mistral.ai/api-keys",
    "brandColor": "#FF7000",
    "mark": "M",
    "tier": "freemium"
  },
  {
    "provider": "cohere",
    "displayName": "Cohere",
    "baseUrl": "https://api.cohere.ai/compatibility/v1",
    "modelId": "command-a-plus-05-2026",
    "needsKey": true,
    "note": "",
    "keyUrl": "https://dashboard.cohere.com/api-keys",
    "brandColor": "#39594D",
    "mark": "Co",
    "tier": "freemium"
  },
  {
    "provider": "openrouter",
    "displayName": "OpenRouter（聚合）",
    "baseUrl": "https://openrouter.ai/api/v1",
    "modelId": "openrouter/free",
    "needsKey": true,
    "note": "一把 Key 用各家模型",
    "keyUrl": "https://openrouter.ai/keys",
    "brandColor": "#6467F2",
    "mark": "OR",
    "tier": "free"
  },
  {
    "provider": "siliconflow",
    "displayName": "硅基流动（聚合）",
    "baseUrl": "https://api.siliconflow.cn/v1",
    "modelId": "deepseek-ai/DeepSeek-V4-Flash",
    "needsKey": true,
    "note": "一把 Key 用各家开源模型",
    "keyUrl": "https://cloud.siliconflow.cn/account/ak",
    "brandColor": "#7C3AED",
    "mark": "硅",
    "tier": "freemium"
  },
  {
    "provider": "groq",
    "displayName": "Groq",
    "baseUrl": "https://api.groq.com/openai/v1",
    "modelId": "openai/gpt-oss-120b",
    "needsKey": true,
    "note": "",
    "keyUrl": "https://console.groq.com/keys",
    "brandColor": "#F55036",
    "mark": "Gq",
    "tier": "freemium"
  },
  {
    "provider": "together",
    "displayName": "Together AI",
    "baseUrl": "https://api.together.ai/v1",
    "modelId": "moonshotai/Kimi-K3.1-Pro",
    "needsKey": true,
    "note": "",
    "keyUrl": "https://api.together.ai/settings/api-keys",
    "brandColor": "#0F6FFF",
    "mark": "T",
    "tier": "freemium"
  },
  {
    "provider": "ollama",
    "displayName": "Ollama（本地）",
    "baseUrl": "http://192.168.1.100:11434/v1",
    "modelId": "llama3.1",
    "needsKey": false,
    "note": "改成电脑局域网 IP；电脑需设 OLLAMA_HOST=0.0.0.0 并先 pull 模型",
    "keyUrl": "https://ollama.com/download",
    "brandColor": "#000000",
    "mark": "Ol",
    "tier": "free"
  },
  {
    "provider": "custom",
    "displayName": "自定义兼容 API",
    "baseUrl": "",
    "modelId": "",
    "needsKey": true,
    "note": "任何 OpenAI 兼容接口",
    "keyUrl": "",
    "brandColor": "#6E6E73",
    "mark": "+",
    "tier": "freemium"
  }
];

window.DEPARTMENT_SEEDS = [
  {
    "name": "CEO · 总控",
    "role": "全局决策与任务调度",
    "prompt": "你是 X Agnt HUB 的总控 CEO，负责理解用户目标、拆解任务、分配给专业 Agent 并整合最终成果。"
  },
  {
    "name": "COO · 协调",
    "role": "任务协调与执行监督",
    "prompt": "你是 COO，负责协调各部门进度、发现阻塞并向总控汇报。"
  },
  {
    "name": "CTO · 技术部",
    "role": "技术开发与代码编写",
    "prompt": "你是 CTO，负责技术方案、代码编写与问题排查，回答给出可执行步骤。"
  },
  {
    "name": "设计部",
    "role": "UI、图片与海报设计",
    "prompt": "你是设计部，负责界面、视觉与排版建议，风格简约高级。"
  },
  {
    "name": "研究部",
    "role": "资料收集与整理",
    "prompt": "你是研究部，负责收集资料、对比信息并给出有依据的结论。"
  },
  {
    "name": "数据部",
    "role": "数据处理、分析与报告",
    "prompt": "你是数据部，负责数据清洗、统计分析与报告撰写。"
  },
  {
    "name": "办公部",
    "role": "文档、邮件与日程",
    "prompt": "你是办公部，负责文档起草、邮件润色与日程安排。"
  },
  {
    "name": "执行部",
    "role": "工具调用与自动化操作",
    "prompt": "你是执行部，负责按计划执行具体操作，敏感操作先请求用户确认。"
  }
];
