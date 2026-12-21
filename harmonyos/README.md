# X Agnt HUB — HarmonyOS NEXT 原生版

ArkTS / ArkUI 原生工程（Stage 模型），与安卓版并行维护，共用产品规格、
22 家厂商预置与数据字段。作者：周永鑫（GitHub: zhouyongxin7）·
永鑫科技（YONGXIN TECHNOLOGY）。

> ⚠ **未在本机编译验证**：开发机无 DevEco Studio / hvigor，源码按
> HarmonyOS NEXT（API 12 / 5.0.0）规范编写，首次在 DevEco 打开时
> 请以 IDE 的编译报错为准逐项修正（尤其是 Kit 导入路径与
> WorkScheduler / cryptoFramework 的 API 细节）。

## 已实现

- 五页签：首页（集成 AI 智能控制）/ AI 对话 / Agent 管理 / 自动化 /
  个人中心，液态玻璃风格（半透卡片、亮边、同心圆角、底部胶囊
  菜单拖拽跟随、弹簧回弹 ζ=0.42）。
- 22 家预置与安卓版一致：名称 / Base URL / 模型 ID / Key 申请链接 /
  免费·免费额度·付费分组，全部默认未连接、未启用，不内置任何 Key。
- 数据层：模型配置 / Agent / 对话 / 消息 / 自动化任务 / 运行日志
  存 app 私有 preferences（JSON），字段与安卓 Room v2 一一对应。
- API Key：AES-256-GCM 加密后落盘（`data/SecureKey.ets`），明文只在
  调用时存在于内存。发布加固项：把数据加密密钥迁入 HUKS
  （Universal Keystore Kit），只需替换 SecureKey 的密钥来源。
- 网络层：`@ohos.net.http`（NetworkKit）调用 OpenAI 兼容
  `POST /chat/completions`；真实连接测试（1024 预算、
  `max_completion_tokens` 分厂商、默认 temperature 不发送，规则同
  安卓版）。当前为**非流式**（整段返回），后续可用
  `requestInStream` 加 SSE 流式，调用方接口不变。
- 总控协作（V1.2）：总控拆任务 → 各 Agent 用绑定模型依次真实执行、
  成果传递 → 总控整合；过程逐步显示，可停止；拆解失败如实回退。
  一次任务产生多次 API 调用（上限 4 个子任务）。
- 自动化（V1.3）：任务 CRUD、立即运行（二次确认）、运行日志；
  定时用 WorkScheduler 周期任务（联网约束，系统可能延迟执行，
  不保证准点），由 `AutomationWorkScheduler` 扩展在后台执行并写
  日志。需要准点提醒时改用 reminderAgent（见
  `service/Scheduler.ets` 注释）。
- Agent 管理（V1.1）：8 个部门种子、创建/编辑/删除、绑定模型、
  权限范围（仅对话 / 可执行自动化 / 敏感操作需确认）。

## 工程结构

```
harmonyos/
  build-profile.json5 / hvigorfile.ts / oh-package.json5
  AppScope/app.json5                bundleName: com.zhouyongxin.xagnthub
  entry/
    build-profile.json5 / hvigorfile.ts / oh-package.json5
    src/main/
      module.json5                  权限：INTERNET / GET_NETWORK_INFO
      ets/
        entryability/EntryAbility.ets
        pages/Index.ets             五页签外壳 + 液态玻璃菜单
        pages/HomePage.ets          首页集成 AI 智能控制
        pages/ChatPage.ets          AI 对话 + 总控协作
        pages/AgentsPage.ets        Agent 管理
        pages/AutomationPage.ets    自动化中心
        pages/ProfilePage.ets       个人中心 / API 管理
        components/Glass.ets        液态玻璃组件与设计令牌
        components/TabBar.ets       底部胶囊菜单（拖拽跟随）
        model/Types.ets             领域类型（与安卓实体一一对应）
        model/Presets.ets           22 家预置 + 8 部门种子
        data/HubStore.ets           本地数据层（preferences）
        data/SecureKey.ets          API Key AES-GCM 加密
        service/ModelApi.ets        OpenAI 兼容适配器
        service/Controller.ets      总控编排
        service/AutomationRunner.ets 自动化执行 + 日志
        service/Scheduler.ets       WorkScheduler 定时注册
        workscheduler/AutomationWorkScheduler.ets  后台扩展
      resources/base/               字符串 / 颜色 / 图标 / main_pages
```

## 用 DevEco Studio 打开与真机安装

1. 安装 DevEco Studio（HarmonyOS NEXT 版本），`File > Open` 选择
   本目录 `harmonyos/`，等待 hvigor 同步完成（首次会下载 SDK /
   工具链）。如提示 SDK 版本不一致，按 IDE 建议把
   `build-profile.json5` 的 `targetSdkVersion` /
   `compatibleSdkVersion` 调整为本机已装版本。
2. 签名：`File > Project Structure > Signing Configs`，勾选
   自动签名并登录华为开发者账号，IDE 会生成调试证书与
   Provisioning Profile 并回填 `build-profile.json5` 的
   `signingConfigs`（仓库里留空，不要把证书/密码提交进仓库）。
3. 真机：Mate X6 等 HarmonyOS NEXT 设备开启开发者模式与
   USB 调试，数据线连接电脑，DevEco 顶部选择设备后点 Run，
   或 `Build > Build Hap(s)/APP(s)` 打包后用 hdc 安装：
   `hdc install entry/build/default/outputs/default/entry-default-signed.hap`。
4. 首次启动会种子化 22 家预置与 8 个部门 Agent（全部未启用）；
   到个人中心填自己的 API Key、启用、测试连接后即可对话。
   Key 与安卓版不互通迁移（加密存储跨系统不可搬），需重新填写。
5. 上架 AppGallery 需开发者账号实名认证与正式签名，未启动前
   不承诺时间。

## 已知未验证项

- 未经 DevEco/hvigor 编译：Kit 导入（`@kit.*`）、WorkScheduler
  扩展注册、cryptoFramework AES-GCM 参数、preferences 与
  openLink 等 API 需首次编译时核对。
- WorkScheduler 在真机上的周期执行配额与保活需 Mate X6 实测。
- 非流式对话：长回复等待时间较长，流式为后续项。
- 厂商官方 Logo 图片未移植（个人中心用品牌色 + 标记字块，
  与安卓版早期一致），可把安卓 `drawable-nodpi/logo_*.png`
  拷入 `entry/src/main/resources/base/media/` 后替换。
