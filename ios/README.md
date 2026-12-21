# X Agnt HUB · iOS 版

SwiftUI 原生 iOS 版，与安卓版 / 鸿蒙版同一产品：多 AI 模型集成、
多智能体协作（总控协作）、自动化任务管理。iOS 17+。

- 五页签：首页（集成 AI 智能控制）/ AI 对话 / Agent 管理 / 自动化 / 个人中心
- 苹果液态玻璃风格：半透材质卡片、悬浮胶囊菜单栏（可拖拽切换）
- 预置 22 家 AI（免费 / 有免费额度 / 付费分组），带厂商 Logo 与
  「申请 API Key」官方链接；API Key 只存 iOS 钥匙串（Keychain）
- 真实 OpenAI 兼容接口：流式对话、真实连接测试（最小真实补全）、
  总控拆任务 → Agent 依次真实执行 → 总控整合（可停止）
- 自动化：立即运行 + 运行日志；定时走 BGAppRefreshTask（系统尽力而为，
  不保证准点）
- 未配置 / 未通过测试的模型如实显示未连接，不造假

## 编译

需要 Xcode 15+（iOS 17 SDK）：

```bash
open ios/XAgntHUB.xcodeproj
# 或命令行（未签名）：
xcodebuild -project ios/XAgntHUB.xcodeproj -scheme XAgntHUB \
  -configuration Release -sdk iphoneos CODE_SIGNING_ALLOWED=NO build
```

Bundle ID：`com.zhouyongxin.xagnthub`，版本 V26.12.22。

## 安装（侧载）

CI 产出的是**未签名 IPA**（`XAgntHUB-26.12.22-ios-unsigned.ipa`），
不能直接装到未越狱 iPhone，需用自己的 Apple ID 签名侧载，例如：

1. AltStore / SideStore：电脑装 AltServer，手机装 AltStore 后导入 IPA
   （免费 Apple ID 签名 7 天有效，到期需刷新）。
2. Xcode 直装：打开工程，Signing 选自己的 Team，连接 iPhone 运行。
3. 有付费开发者账号可用 TestFlight / 企业签名分发。

## 使用

1. 打开「个人中心」，选一个模型（如智谱免费 / DeepSeek），
   点「申请 API Key」去官网申请，填回 Key，打开启用开关，点「测试连接」。
2. 到「AI 对话」选模型发送；选「总控协作」可派任务给多 Agent 协作
   （会多次调用模型，消耗更多额度）。
3. API Key 只保存在你的 iPhone 钥匙串里，请勿发给任何人。

## 作者

永鑫科技（YONGXIN TECHNOLOGY）· 周永鑫（GitHub: zhouyongxin7）
