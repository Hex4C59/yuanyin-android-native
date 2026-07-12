# 项目基线

本文档定义项目范围和长期架构约束。阶段与任务顺序见 `ROADMAP.md`，当前执行状态见 `PROGRESS.md`。

## 目标

将当前 APICloud/YonStudio Widget 客户端迁移为可独立构建、测试和本地安装的原生 Android 应用，同时尽可能复刻当前 Widget 的视觉、文案、交互和用户结果，并保持当前范围内的后端业务契约和关键语音训练结果。

本项目本质上是 Android 客户端重写，不是后端重写或平台重建。继续复用 `10.10.16.135` 上现有 Java 后端，客户端基准地址为 `http://10.10.16.135:5000/lansys/`；`aimsl@10.10.16.135` 仅是 SSH 管理账号格式，不是 API URL。公网域名不属于当前迁移依赖。

目标结果：

- Kotlin + Jetpack Compose 原生客户端，不依赖 YonStudio 运行时。
- 手机、平板、横竖屏、多窗口可用且布局稳定。
- 密码登录、内网模拟验证码注册、资料、课程浏览、资讯、训练、评估、康复和设置具备明确的功能等价证据。
- 音频录放、静音、音高、音长、音强、声调和 PLP 特征结果可用黄金样本验证。
- Android Studio/Gradle 可重复构建、测试并生成可在目标真机安装的本地APK。
- 密钥、权限、隐私和本地安装满足交付门禁。

## 非目标

- 第一阶段不同时开发 iOS。
- 当前不支持ChromeOS；x86_64只用于Android模拟器开发验证。
- 不把旧 HTML/CSS 逐行机械翻译成 Compose；以原生组件复刻其页面结构和用户结果。
- 不在迁移过程中顺便重写后端业务。
- 不以恢复已停用公网域名作为原生客户端开工条件。
- 当前不建设公网入口，不发布到Google Play、国内商店或企业分发平台。
- 当前不迁移真实短信发送、短信登录、找回密码、微信登录、支付和推送，也不引入对应SDK、权限或供应商凭据；注册使用Java后端非生产环境固定验证码，不冒充真实短信能力。
- 不因技术栈重写而擅自重新设计旧页面；优先复用当前 Widget 的图片、音视频、文案和经核验的视觉参数。
- 不在缺少算法证据时替换或优化语音评分逻辑。

## 事实来源优先级

1. 当前 Widget 真实运行行为和真机抓取证据。
2. 当前后端接口文档、真实接口响应和服务端实现。
3. 已归档自定义模块源码、二进制、模型和历史技术文档。
4. 当前工程文档中已经复核的约定。
5. 历史备份，仅用于补充考证。

## 架构原则

- 语言：Kotlin。
- UI：Jetpack Compose + Material 3；按窗口尺寸自适应。
- 异步：Kotlin Coroutines + Flow。
- 状态：不可变 UI state + 单向数据流；ViewModel 负责页面状态。
- 导航：Navigation Compose，路由参数使用类型安全模型，不传递完整可变用户对象。
- 网络：Retrofit/OkHttp 或同等成熟方案，统一认证、超时、错误模型、序列化和日志脱敏。
- 本地数据：Room 用于结构化缓存，DataStore 用于小型偏好，敏感凭据使用 Android Keystore 支持的安全存储方案。
- 后台任务：使用 WorkManager；只有用户可感知且满足平台条件的持续任务使用前台服务。
- 媒体：Media3 负责播放；低级 PCM 录音使用 `AudioRecord`，普通录音按实际编码需求选择 `MediaRecorder`。
- 原生算法：NDK + CMake；JNI 保持窄接口且不依赖 Activity 或 Compose。
- 测试：单元、数据层、Compose UI、仪器、契约和黄金音频测试按风险组合。

具体库版本在 P1 创建版本目录时锁定并记录升级策略；文档不写未经验证的“最新版本”。

## 分层与依赖

```text
app / feature UI
       |
       v
ViewModel + UI state
       |
       v
Use case（仅复杂或跨功能场景）
       |
       v
Repository interface
       |
       +--> Remote data source
       +--> Local data source
       +--> Native audio/SDK gateway
```

依赖方向只能向内：UI 不得直接调用 HTTP、文件、第三方 SDK 或 JNI；JNI 不得依赖 UI。Repository 是每类数据的单一事实来源，网络 DTO、数据库 Entity 和 UI 模型分离。

## 模块策略

P1 先用较少模块验证构建，只在依赖边界明确或功能需要并行时拆分。长期候选边界为：

```text
:app
:core:model        :core:network     :core:database
:core:designsystem :core:navigation  :core:testing  :core:audio
:feature:auth      :feature:profile  :feature:shell
:feature:course    :feature:training :feature:evaluation
:feature:rehab     :feature:settings
```

模块化粒度在 ADR-P03 决策前不固化，避免空壳模块泛滥。

## 自适应 UI

- 当前 Widget 的真实页面、运行截图和实际资源是视觉基线；每个业务切片必须记录复用资源与视觉对照证据。
- 原生页面应尽可能保持旧客户端的信息层级、颜色、图形、文案和操作路径。仅因窗口自适应、Android 平台规范、可访问性、安全或已确认缺陷修复产生偏差时，记录原因和验收证据。
- 所有布局基于当前应用窗口尺寸，不读取设备型号决定布局。
- Compact 默认单栏与底部导航；Expanded 优先导航栏或导航轨和列表-详情双栏。
- 旋转、分屏、自由窗口和折叠状态变化不得丢失关键任务状态。
- 不使用按屏幕宽度等比放大的 `vw` 思路；点击目标、字体、间距有稳定上下限。
- 平板不是放大的手机：课程、训练、评估和康复页需定义多窗格信息结构。

## 数据与认证

- 认证令牌统一注入和刷新，页面不得自行拼接认证参数。
- 服务器错误、业务错误、离线、超时和取消分别建模。
- 用户退出必须清除敏感缓存、取消相关后台任务并回到认证图。
- 迁移采用纵向切片，每个切片独立达到可演示、可测试、可回归后再进入下一项。
- Java后端继续使用 `HttpSession/JSESSIONID`；原生客户端复用Cookie会话和现有57个接口契约。
- 内网服务当前使用HTTP，P1只允许对 `10.10.16.135` 建立最小范围明文网络例外，不允许全局放开明文流量。

## 完成定义

项目完成必须同时满足：

- `FEATURES.md` 中所有当前范围条目为 `VERIFIED`。
- `ROADMAP.md` 中 P0-P8 阶段退出条件全部满足。
- 支持矩阵中的手机和平板真机通过核心流程回归。
- 语音黄金样本误差阈值经产品或算法负责人确认并通过。
- 无生产密钥、真实令牌、真实用户数据进入仓库或 APK。
- 本地APK可重复构建并在目标设备安装；Debug使用 `.debug` 后缀与旧客户端并存。
- 崩溃、ANR、启动、内存、网络和音频性能达到已批准基线。

P0 采集旧客户端基线后填写具体成功阈值。未建立基线前禁止声称“性能提升”。
