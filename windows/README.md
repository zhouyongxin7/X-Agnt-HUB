# X Agnt HUB · Windows 版

Windows 桌面端 AI 智能中枢，与安卓版 / 鸿蒙版同一产品：多 AI 模型集成、
多智能体协作、自动化任务管理。一个中央总控 AI + 多个专业 AI Agent +
自动化执行引擎。

## 功能

- 左侧导航五大板块：首页（集成 AI 智能控制）、AI 对话、Agent 管理、
  自动化、个人中心；苹果液态玻璃风格界面（半透玻璃卡片、黑白灰配色，
  跟随系统深色模式）。
- 个人中心预置 22 家主流 AI（OpenAI、Claude、Gemini、DeepSeek、通义千问、
  智谱 AI、Kimi、豆包、文心、混元、MiniMax、阶跃、星火、Grok、Mistral、
  Cohere、OpenRouter、硅基流动、Groq、Together、Ollama、自定义），
  按免费 / 有免费额度 / 付费分组，每家带官方「申请 API Key」链接
  （在系统浏览器打开）；也可添加任意 OpenAI 兼容接口的自定义模型。
- 真实模型接入：OpenAI 兼容接口，AI 对话流式回答（SSE）、多轮上下文、
  对话历史本地保存、可指定 Agent 对话、可停止生成。
- 连接测试为最小真实对话请求（与安卓版一致：1024 token 预算、
  按厂商选择 `max_completion_tokens` / `max_tokens`、不发送默认温度）。
  未配置或未通过测试的模型如实显示未连接 / 已配置·未验证，不造假。
- 总控协作：对话页选「总控协作」后，总控模型拆任务并分配给已启用
  Agent，各 Agent 用绑定模型（未绑定或不可用时如实提示并改用总控模型）
  依次真实执行、成果传递，最后总控整合输出；全过程逐步显示，可停止。
  注意：一次协作会产生多次模型调用，消耗对应额度。
- Agent 管理：预置 CEO / COO / CTO / 设计部 / 研究部 / 数据部 / 办公部 /
  执行部，可创建 / 编辑 / 删除、绑定模型、写系统提示词、设权限范围
  （仅对话 / 可执行自动化 / 敏感操作需确认）、启停。
- 自动化：任务可立即运行（真实调用所选模型，结果写入运行日志）；
  支持每小时 / 每 6 小时 / 每 12 小时 / 每天定时（应用运行期间执行，
  关闭应用后不运行）；运行与删除均二次确认。
- 安全：API Key 经 Electron `safeStorage`（Windows DPAPI）加密保存在
  本机用户目录，不写入源码、不上传；渲染进程无 Node 权限
  （contextIsolation + sandbox），网络调用在主进程完成。
- 个人中心「关于」含版本、作者与「检查版本更新」入口
  （打开 GitHub 发布页）。

## 安装与使用

1. 从发布页下载 `XAgntHUB-26.12.22-Setup.exe` 并安装
   （安装包未做代码签名，Windows SmartScreen 可能提示，选「仍要运行」）。
2. 打开「个人中心」，选一个模型（如智谱免费模型或 DeepSeek），
   点「申请 API Key」到官网申请，或直接「编辑配置」填入你自己的 Key，
   打开启用开关，点「测试连接」，显示已连接即可。
3. 到「AI 对话」选择模型（可选 Agent），新建对话后输入问题发送；
   或选「总控协作」把任务派给多个 Agent。
4. API Key 只保存在你的电脑上，请勿把 Key 发给任何人。

## 从源码运行 / 打包

需要 Node.js 20+：

```bash
cd windows
npm install
npm start          # 本地运行（开发调试）
npm run dist       # 打包 NSIS 安装包，输出 dist/XAgntHUB-26.12.22-Setup.exe
```

技术栈：Electron + 原生 HTML/CSS/JS（无构建步骤）。CI 见仓库
`.github/workflows/windows.yml`（windows-latest 上打包并发布到
V26.12.22 发布页）。

## 作者

**永鑫科技（YONGXIN TECHNOLOGY）**

周永鑫（[zhouyongxin7](https://github.com/zhouyongxin7)）
