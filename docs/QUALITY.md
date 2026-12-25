# 质量、安全与本地交付标准

本文档是所有迁移任务的统一交付门禁。专题细节可以补充本标准，但不得降低要求。

## 测试层级

- 单元测试：状态归约、校验、映射、错误模型、用例和算法纯函数。
- 数据层测试：使用 MockWebServer 等受控服务验证序列化、认证、重试、数据库迁移和离线缓存。
- UI 测试：关键 Compose 交互、加载/空/错/成功状态、导航和可访问性。
- 仪器测试：权限、文件、AudioRecord、Media3、JNI、进程重建和真实设备。
- 契约测试：真实测试环境接口的字段、状态码、认证和错误响应。
- 黄金测试：旧 Loader 与原生音频结果、PLP 文件和评分对比。

仪器测试部署可能替换或清理平板上的 `.debug` 包。每次会影响已安装应用的仪器任务结束后，必须重新安装最近一次完整验证的 Debug APK，并以 `adb shell pm list packages com.yuanyin.children.debug` 和一次启动确认设备不处于未安装状态；未完成恢复不得把该轮真机验收标记为完成。
- 手工探索：旋转、分屏、平板横屏、弱网、来电、锁屏、耳机切换和长时间运行。

ADR-056允许先实现后补外部音频场景，但不改变完成定义：Galaxy S23的人工听感、有线/USB-C/蓝牙耳机输入输出与录音中路由变化、真实来电中断/恢复，以及Android 12手机同矩阵均为延期门禁。延期期间可记录代码、自动化和现有设备结果，P5、依赖真实录放的P7节点和P8交付必须保持未完成；恢复时须使用真实外设/蜂窝来电，不接受模拟器、平板或仅音频焦点单测替代。

## 分层验证矩阵

验证按改动的最高风险等级执行；同一节点包含多个等级时不得取平均或降级。

| 等级 | 典型改动 | 开发内循环 | 候选与节点收口 |
|---|---|---|---|
| L0 | 只读文档、测试注释、无行为资源整理 | 链接、格式或相关测试等定向检查 | 仅在事实变化时更新对应文档；不要求应用构建、设备和截图 |
| L1 | 局部Compose视觉、单页面文案、纯本地Kotlin逻辑 | 必要回归加单次`quickCheck :app:assembleDebug`，并在一个已运行设备即时安装 | 视觉批次收口时运行`debugGate`；按需在一台相关设备定向验证，不常规运行修复前仪器、完整仪器、双设备或`qualityGate` |
| L2 | 共享导航、Repository、媒体、跨页面状态、持久化读路径 | 相关单元/组件测试加`quickCheck` | `debugGate`、定向仪器和一台相关设备；共享影响较大或节点收口时运行`qualityGate` |
| L3 | 认证/凭据、权限/会话、网络安全、上传/后端写入、音频/Native、构建/依赖、发布/交付 | 契约或样本先行，相关测试加`quickCheck` | `qualityGate`、相关完整仪器/契约/真机矩阵及必要公开证据 |

常用入口：

```powershell
.\gradlew.bat quickCheck
.\gradlew.bat :app:testDebugUnitTest --tests "com.yuanyin.children.ExampleTest"
.\gradlew.bat debugGate
.\gradlew.bat qualityGate
```

`quickCheck`只编译Debug Kotlin、运行Debug单测和ktlint；`debugGate`额外构建Debug应用与仪器包并运行`lintDebug`，但不安装设备。完整仪器回归、三变体门禁和设备矩阵不是L1每次编辑的固定前置条件，必须在上表规定的候选、节点或交付时机执行。具体定向仪器命令、批量反馈规则和文档触发条件见`docs/guides/development-loop.md`。

L1单项视觉反馈以Codex实际墙钟3-8分钟为操作目标，超过10分钟必须报告耗时来源并停止非必要验证。每项默认最多一次常规Gradle循环和一次单设备循环；失败后只针对失败原因重跑。该时间约束用于消除重复工作，不降低L2/L3门禁，也不允许跳过源码改动后的Debug APK构建、显式设备安装和启动。

## 单任务完成门槛

- 实现前明确验收条件，高风险逻辑先建立契约、测试样本或黄金样本。
- 新增业务逻辑有自动化测试；无法自动化时记录原因和手工证据。
- Debug 构建、静态检查和相关测试通过。
- 错误、取消、超时、空数据和重复点击均有定义。
- 不引入未记录的权限、网络域名、后台任务或第三方 SDK。
- 只在对应事实变化时更新功能、任务、决策或风险的唯一事实源；不得复制一份任务经过。

`qualityGate`包含`verifyClientSecrets`：扫描可交付源码、构建配置和Debug/Staging/Release APK，拒绝旧七牛、短信、微信、支付、推送供应商SDK/插件标识以及客户端长期凭据赋值。扫描不读取Git忽略的私有证据，失败输出不得包含疑似凭据值。

`qualityGate`包含`verifyLauncherIcons`：启动图标只允许已批准的四份 Theme 1 自适应矢量 XML（`drawable/ic_launcher_background.xml`、`drawable/ic_launcher_foreground.xml`、`mipmap-anydpi/ic_launcher.xml`、`mipmap-anydpi/ic_launcher_round.xml`），校验源文件集合与 SHA-256、`adaptive-icon` 与 Manifest `icon`/`roundIcon` 契约，以及 Debug/Staging/Release APK 的资源表映射和编译 XML 哈希；不保留历史 PNG 资源或相关 Lint 豁免。

`qualityGate`包含`verifyDistributionLicenses`和Release运行时清单校验：三变体APK必须内置GPLv3、NOTICE、Praat/LIBSVM/Apache许可及精确来源清单；Gradle解析出的每个运行时组件和CMake编译的每个Native源文件必须已审查，任何漂移都失败。批准的本地APK交付只能运行`packageLocalDelivery`，且工作树必须干净；交付ZIP必须同时包含APK、同一提交的完整对应源码、许可材料和SHA-256清单，禁止单独交付`app/build/outputs`中的开发产物。

## 设备与性能

P1 建立设备与窗口矩阵，本地交付前至少覆盖最低 Android 版本手机、当前主流版本手机、业务平板横屏、Android 15+ 16 KB 环境，以及 Compact、Medium、Expanded、旋转和分屏。

P0 先测旧客户端，P1 后批准阈值。至少采集：

- 冷/热启动、可交互时间、主导航切换、列表首屏和滚动。
- 图片、音频、视频请求数量与字节数。
- 录音启动、停止、转换、上传和算法耗时。
- Java/Kotlin 堆、Native 堆、泄漏、APK/AAB 体积、崩溃、ANR 和后台耗电。

核心流程稳定后再生成 Baseline Profile，并用 Macrobenchmark 对比真实关键路径；不得用动画观感或 Profile 掩盖架构和网络问题。

## 密钥与敏感数据

旧 Widget 中出现过七牛、微信和短信相关密钥，任何已进入历史仓库或 APK 的 Secret 都按已泄露处理。迁移时不得复制。真实短信供应商、微信和支付当前不接入；P2.4注册只使用Java后端固定开发码，不需要供应商Secret。训练上传仍必须在接入前采用不向客户端下发长期Secret的方案。

- 支付签名、七牛 SecretKey、短信 Secret 和服务端私钥不得进入客户端；当前本地交付也不配置这些能力的生产凭据。
- 客户端只接收短期、最小权限凭证。
- 环境 URL、公开 App ID 等非秘密配置可通过 BuildConfig 注入，但不得误称为加密存储。
- `local.properties`、keystore、服务账号、真实令牌和生产配置必须忽略并接受提交扫描。
- 日志不得包含手机号、密码、token、完整敏感请求体、身份相关录音路径或支付参数。
- 用户选择“记住密码”时，只能在真实密码登录成功后写入Android Keystore保护的认证密文；不得写入普通偏好明文、日志、备份或会话DTO。取消选择、密文损坏或密钥失效必须清除。
- 开发期数据库验收使用合成账号或带唯一标记的测试夹具；每次写入记录用途、影响行和可识别回滚条件。数据库凭据、会话和真实用户资料不得进入命令输出、公开证据或Git。

## 权限与隐私

- 权限只在用户触发相关功能时请求，不在首次启动批量请求。
- 头像优先使用系统 Photo Picker，避免广泛存储权限。
- 麦克风拒绝、永久拒绝和撤销后必须有恢复路径。
- Android 14+ 前台服务声明准确类型；麦克风服务受使用时权限限制，不得从普通后台或开机广播随意启动。
- 只有确有业务需求才声明相机、位置、通讯录、电话、短信或后台权限。
- 明确录音用途、保存位置、保留时间、上传对象和删除机制。

## 网络与供应链

- 仅允许 HTTPS；当前 API 和媒体统一使用 `emotionannotation.siat.ac.cn`，Network Security Config 不保留任何明文例外，禁止全局 `usesCleartextTraffic=true` 或关闭证书校验。
- 统一超时、取消和错误映射，不无限重试写操作，不关闭证书校验。
- 上传必须使用现有Java后端支持的安全路径或服务端签发的短期token；不得复制旧客户端长期Secret。支付当前不接入。
- 依赖版本集中锁定，提交依赖锁或校验元数据。
- 每个第三方 SDK 记录用途、版本、权限、数据收集、初始化时机和退出机制。
- 旧 JAR/`.so` 必须先检查来源、许可、ABI、漏洞和 16 KB 兼容性；禁止用来源不明的二进制替换官方 SDK。
- 迁入源码同样必须保留版权和许可声明；含GPL等强互惠条款的代码在任何APK分发前必须完成第三方许可清单、源码提供方式和组合许可兼容性审查。

## 包名与本地安装

- 正式 `applicationId` 保留 `com.yuanyin.children`；Debug增加 `.debug` 后缀，与旧客户端并存。
- Release APK只打包 `arm64-v8a`；Debug/Staging可额外打包 `x86_64` 供模拟器验证，禁止重新引入32位ABI。
- `qualityGate` 必须核验三变体SDK、允许的ABI集合、16 KB APK对齐，以及实际APK中完整Native库白名单、ELF64机器类型、动态依赖和每个LOAD段至少0x4000对齐；新增Native库必须先更新清单并在16 KB设备运行。
- 原签名私钥未找到，同包名本地APK不能覆盖安装旧客户端；当前验收不包含覆盖升级。
- 本地产物关闭无关调试入口和敏感日志，按构建类型归档必要的混淆映射与Native符号。
- 使用JNI/NDK时，Native debug symbols必须能对应具体本地构建版本。

## 本地交付门禁

- 所有当前范围功能为 `VERIFIED`。
- 16 KB、arm64-v8a、目标 API、本地构建和安装验证通过。
- 真机核心路径、弱网、拒绝权限、进程重建和音频中断通过。
- 无高危依赖漏洞、明文 Secret、敏感日志或调试入口。
- 权限清单和本地数据处理方式已核验；APK不包含短信SDK/权限/供应商配置、微信、支付、推送、商店配置、非批准域名或内网明文例外。
- 若未来恢复渠道发布，必须先修订路线图，并依据 `reference/sources.md` 重新建立签名、隐私、商店、灰度和回滚门禁。
- 本地交付使用`packageLocalDelivery`生成GPL-3.0-or-later组合包；不得把裸APK作为已批准交付物。
