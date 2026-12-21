# X Agnt HUB HarmonyOS 原生适配方案（V2.0）

> 状态：**方案文档，尚未开发鸿蒙原生包。** 当前在 HarmonyOS 设备（如 Mate X6）
> 上运行的是安卓 APK（经卓易通等容器安装），不是鸿蒙原生应用。本文说明原生版
> 怎么做、哪些能复用、哪些必须重写，避免把方案冒充成已交付功能。

## 1. 目标与路线

- 原生版使用 **ArkTS + ArkUI**（Stage 模型），在 DevEco Studio 中新建
  HarmonyOS NEXT 工程，与现有安卓工程并行维护，共用产品规格与数据格式。
- 分三步：① 只读骨架（五页签 + 液态玻璃视觉）；② 模型接入与对话；
  ③ 总控协作、自动化与系统能力（后台任务、通知、分享）。

## 2. 模块映射

| 安卓（现有） | 鸿蒙原生（规划） | 复用方式 |
| --- | --- | --- |
| `feature/home` 首页智能控制 | ArkUI 页面 `pages/Home` | 按规格重写 UI，数据口径一致 |
| `feature/chat` AI 对话 / 总控协作 | ArkUI 页面 `pages/Chat` | 交互流程照搬，流式渲染用 ArkUI 状态管理 |
| `feature/agents` Agent 管理 | ArkUI 页面 `pages/Agents` | 字段与权限模型一致 |
| `feature/automation` 自动化 + WorkManager | ArkUI 页面 + 后台任务（WorkScheduler / 提醒代理） | 调度语义对齐：周期、联网约束、运行日志 |
| `feature/profile` API 管理 | ArkUI 页面 `pages/Profile` | 22 家预置表直接搬数据 |
| `core/network` OpenAI 兼容适配器 | ArkTS 网络层（`@ohos.net.http` / rcp） | 请求格式、SSE 解析、错误文案照搬 |
| `core/security` Android Keystore | HUKS（鸿蒙密钥库）+ 资产存储 | Key 只存本机、加密落盘的原则不变 |
| `data/db` Room | 关系型数据库（RDB） | 表结构 1:1 映射，见第 4 节 |
| `data/repository` HubRepository | ArkTS Repository 层 | 接口语义照搬 |
| `domain/model` 预置与部门种子 | ArkTS 常量模块 | 数据直接转换生成 |

## 3. API 层复用策略

- 所有厂商走 OpenAI 兼容 `POST /chat/completions`，请求体、流式 SSE
  解析、思考模型参数规则（连接测试预算、`max_completion_tokens` 分厂商、
  默认 temperature 不发送）在安卓版已验证，原生版按同一规则实现，
  不重新试错。
- 统一适配器接口保持不变：`testConnection(endpoint)` /
  `streamChat(endpoint, turns)`，总控编排与自动化执行只依赖该接口。
- API Key 由用户自带（BYOK），不内置、不上传；申请链接与免费/付费
  分组数据随预置表一起迁移。

## 4. 数据迁移

- 表结构映射：`model_configs` / `conversations` / `messages` / `agents` /
  `automation_tasks` / `automation_logs` 字段一一对应，版本号与安卓
  Room 版本（当前 v2）同步演进，迁移脚本两边同写。
- 用户数据迁移路径：安卓版后续提供「导出配置（不含明文 Key）」JSON，
  原生版导入后用户重新填 Key（Key 经 Keystore/HUKS 加密，跨系统不可
  直接搬运，这是安全要求，不是偷懒）。
- 对话历史与运行日志可随 JSON 一并导入。

## 5. 系统自动化增强（V2.0 范围）

- 后台周期执行：WorkScheduler 周期任务 + 联网约束，对应安卓 WorkManager。
- 结果通知：任务完成/失败发系统通知，点击直达运行日志。
- 分享与文件：通过系统分享把对话结果、自动化产出导出到文件/其他应用；
  读取用户选定文件作为任务输入（走系统文件选择，不申请全盘权限）。
- 敏感操作（删除、发送、支付、改系统设置）继续二次确认，
  不绕过鸿蒙权限模型。

## 6. 视觉一致性

- 液态玻璃：ArkUI 半透材质 + 高光描边 + 焦散顶光，底部透镜菜单
  拖拽跟随、弹簧回弹（ζ=0.42）参数与安卓版一致。
- 同心圆角、单主色、高对比文字、无多余装饰，沿用现有设计规格。

## 7. 未决事项

- 鸿蒙原生包的签名与上架（AppGallery）需开发者账号与实名认证，
  未启动前不承诺时间。
- 后台任务在鸿蒙上的实际配额与保活策略需真机验证（Mate X6）。
