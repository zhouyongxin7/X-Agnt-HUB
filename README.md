# X Agnt HUB

![X Agnt HUB](docs/homepage.jpg)

Android 移动端 AI 智能中枢：多 AI 模型集成、多智能体协作、自动化任务管理。

[English](README.en.md)

一个中央总控 AI + 多个专业 AI Agent + 自动化执行引擎。用户提出需求，
系统分析、制定计划、选择 AI、分配工作、整合成果（调度引擎按版本逐步上线，见下方规划）。

## V26.12.21（V1.0）已实现

- Kotlin + Jetpack Compose + MVVM，包结构按 app / core / feature / domain / data 分层，
  为 HarmonyOS 原生适配预留架构。
- 五个底部导航：首页（集成 AI 智能控制）、AI 对话、Agent 管理、自动化、个人中心。
  全页面苹果液态玻璃（Liquid Glass）：半透玻璃卡片、焦散高光、同心圆角，
  底部菜单为可拖拽跟随的玻璃透镜（弹簧回弹 ζ=0.42、拖拽拉伸、松手落位）。
- 首页智能控制：模型连接状态、Agent / 对话 / 调用统计、快捷入口。
  未配置或未通过连接测试的模型如实显示未连接，不造假。
- AI 对话：多模型切换、指定 Agent 对话、流式回答（SSE）、多轮上下文、
  对话历史（Room 本地存储）、新建 / 删除对话、停止生成。
- API 管理：预置 22 家主流 AI（OpenAI、Claude、Gemini、DeepSeek、通义千问、
  智谱 AI、Kimi、豆包、文心、混元、MiniMax、阶跃、星火、Grok、Mistral、
  Cohere、OpenRouter、硅基流动、Groq、Together、Ollama、自定义），带厂商
  官方 Logo、API Key 申请链接，按免费 / 有免费额度 / 付费分组；每模型独立
  配置名称 / API Key / Base URL / 模型 ID / 温度参数 / 启停 / 调用次数，
  带真实连接测试，旧预置自动迁移到当前模型。
- 真实模型接入：OpenAI 兼容接口适配器一套覆盖上述各家（Claude / Gemini 经其
  OpenAI 兼容端点），统一 `ModelAdapter` 接口预留原生适配。
- Agent 管理：预置 CEO / COO / CTO / 设计部 / 研究部 / 数据部 / 办公部 / 执行部，
  可创建 / 编辑 / 删除、选绑定模型、写系统提示词。
- 自动化：任务创建 / 编辑 / 启停 / 本地保存。后台执行引擎在 V1.3 上线，
  V1.0 启用开关只保存状态，不冒充已执行。
- 安全：API Key 经 Android Keystore（AES-256/GCM）加密保存在本机，
  不写入源码、不上传；数据默认本地；网络走 HTTPS（本地 Ollama 除外）。
- 异常处理：Key 无效、接口不存在、限流、超时、断网均有用户可见提示。
- 适配不同屏幕尺寸（含折叠屏内屏），minSdk 26，targetSdk 35。

## 安装与使用

1. 安装 APK（华为 HarmonyOS 设备可通过卓易通等容器安装安卓版）。
2. 打开「个人中心」，选择一个模型（如 DeepSeek），填入你自己的 API Key，
   打开启用开关，点「测试连接」，显示连接成功即已连接。
3. 到「AI 对话」选择模型（可选 Agent），新建对话后输入问题发送，
   回答会流式显示。
4. API Key 只保存在你的手机上，请勿把 Key 发给任何人。

## 从源码编译

需要 JDK 17 与 Android SDK（compileSdk 35）：

```bash
./gradlew assembleDebug
# APK 输出：app/build/outputs/apk/debug/app-debug.apk
```

仓库未包含 gradle-wrapper.jar（二进制文件），CI 使用系统 Gradle 8.9 构建；
本地首次构建可运行 `gradle wrapper` 生成 wrapper，或直接用系统 Gradle。

## 版本规划

- V1.0：应用框架、首页、导航、AI 对话、API 管理、真实模型接入。（本版）
- V1.1：多模型管理增强、Agent 创建与角色配置完善、各家原生适配。
- V1.2：总控 AI、任务智能分配、多 Agent 协作。
- V1.3：自动化中心、定时任务、工作流、任务调度与人工审批。
- V2.0：增强系统自动化能力，完善 HarmonyOS 原生适配方案。

敏感操作（删除重要文件、发送信息、支付、修改重要系统配置）必须经用户二次确认，
不绕过 Android 权限系统。

## 作者

![永鑫科技](docs/poster-yongxin.jpg)

**永鑫科技（YONGXIN TECHNOLOGY）**

周永鑫（[zhouyongxin7](https://github.com/zhouyongxin7)）
