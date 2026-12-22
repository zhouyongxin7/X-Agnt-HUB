<div align="center">

# X Agnt HUB

![X Agnt HUB](docs/homepage-v23.jpg)

**AI 智能中枢 · ONE HUB. EVERY AI.**

安卓 / 鸿蒙 / iOS / Windows 四端完美适配 · 功能互通

[简体中文](README.md) · [English](README.en.md) · [下载最新版](https://github.com/zhouyongxin7/X-Agnt-HUB/releases)

</div>

---

X Agnt HUB 把所有 AI 集成到一个地方：一个中央总控 AI + 多个专业 AI Agent +
自动化执行引擎。你提出需求，系统分析、制定计划、选择 AI、分配工作、整合成果。

## ✨ 核心功能

- **集成 AI 智能控制** — 首页总控状态、模型连接状态、Agent / 对话 / 调用统计一目了然；
  未连接的模型如实显示，不造假。
- **22 家 AI 厂商** — OpenAI、Claude、Gemini、DeepSeek、通义千问、智谱 AI、Kimi、豆包、
  文心、混元、MiniMax、阶跃、星火、Grok、Mistral、Cohere、OpenRouter、硅基流动、
  Groq、Together、Ollama、自定义；真实官方 Logo、API Key 申请入口直达，
  按免费 / 有免费额度 / 付费分组。
- **AI 对话** — 多模型切换、指定 Agent 对话、流式回答、多轮上下文、对话历史。
- **总控协作** — 总控拆解任务，按角色分配给专业 Agent 分工执行，最后整合交付。
- **Agent 管理** — 预置 CEO / COO / CTO / 设计部 / 研究部 / 数据部 / 办公部 / 执行部，
  可增删改、绑定模型、设置系统提示词与权限范围。
- **自动化** — 立即运行、定时调度（每小时 / 每 6 小时 / 每 12 小时 / 每天）、运行日志；
  删除文件、发送信息、支付等敏感操作必须二次确认。
- **液态玻璃 UI** — 全页面 Apple Liquid Glass，底部导航拖动跟随、弹簧回弹。
- **安全** — API Key 本地加密存储，不写死在源码、不上传；数据默认保存在本机。

## 📥 下载安装

最新版 **V26.12.23**，四个平台均在
[Releases](https://github.com/zhouyongxin7/X-Agnt-HUB/releases) 发布页：

| 平台 | 安装包 | 说明 |
| --- | --- | --- |
| Android | `XAgntHUB-26.12.23.apk` | 直接安装；鸿蒙设备通过卓易通安装 |
| HarmonyOS 原生 | `XAgntHUB-26.12.23-harmonyos-signed.hap` | 电脑 hdc / DevEco 安装 |
| iOS | `XAgntHUB-26.12.23-ios-unsigned.ipa` | AltStore / Xcode 自签侧载 |
| Windows | `XAgntHUB-26.12.23-Setup.exe` | 双击安装 |

## 🚀 快速开始

1. 安装对应平台的安装包。
2. 打开「个人中心」，选一个模型，填入你自己的 API Key（没有 Key 可点「申请 API Key」直达厂商），
   打开启用开关，点「测试连接」。
3. 到「AI 对话」选择模型或 Agent，开始对话；复杂任务可选「总控协作」。
4. API Key 只保存在你的设备上，请勿把 Key 发给任何人。

## 🛠 技术栈

| 平台 | 技术 |
| --- | --- |
| Android | Kotlin · Jetpack Compose · MVVM · Room |
| HarmonyOS | ArkTS · ArkUI |
| iOS | Swift · SwiftUI |
| Windows | Electron |

四端功能一致、数据格式互通，源码分别在 `app/`、`harmonyos/`、`ios/`、`windows/`，
均由 GitHub Actions 云端构建发布。

## 📌 开发阶段

- V1.0 ✅ 应用框架、首页、导航、AI 对话、API 管理、真实模型接入
- V1.1 ✅ 多模型管理、Agent 创建与角色 / 权限配置
- V1.2 ✅ 总控 AI、任务智能分配、多 Agent 协作
- V1.3 ✅ 自动化中心：立即运行、定时调度、运行日志、二次确认
- V2.0 ✅ HarmonyOS 原生、iOS、Windows 四端全平台

---

<div align="center">

![永鑫科技](docs/poster-yongxin.jpg)

**永鑫科技（YONGXIN TECHNOLOGY）**

作者：周永鑫（[zhouyongxin7](https://github.com/zhouyongxin7)）

</div>
