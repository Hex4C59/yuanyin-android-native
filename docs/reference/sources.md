# 官方资料与落实项

查询日期：2026-07-11。当前不进行渠道发布；商店相关资料仅为未来范围变化时的参考，启用前必须重新核对。

## Android架构

- Android Developers: https://developer.android.com/topic/architecture
- 结论：关注点分离、单一事实来源、单向数据流；至少UI层和Data层，Domain层按需要添加。
- 落实：见 `../PROJECT.md`，UI不得直接调用网络、文件、SDK或JNI。

## 最低Android版本

- Android Developers: https://developer.android.com/about/versions/12/setup-sdk
- 结论：Android 12对应API 31；产品要求按2026年向前约5年的Android版本范围，因此最低系统定为Android 12/API 31。
- 落实：P1使用`minSdk=31`，并在Android 12真机验证最低版本路径。

## 自适应布局

- Android Developers: https://developer.android.com/develop/ui/compose/layouts/adaptive
- Android canonical layouts: https://developer.android.com/develop/adaptive-apps/guides/canonical-layouts
- Android large-screen UI: https://developer.android.com/guide/topics/large-screens/user-interface
- Android布局与导航模式：https://developer.android.com/design/ui/mobile/guides/layout-and-content/layout-and-nav-patterns
- Android自适应导航：https://developer.android.com/develop/adaptive-apps/guides/build-adaptive-navigation
- 结论：按应用窗口的Compact/Medium/Expanded尺寸类别决策；大屏使用多窗格和自适应导航；Supporting pane可在Expanded将主要内容与约三分之一辅助区域并列，Compact将内容纵向组织；大屏按钮和卡片应限制在适合其功能的宽度；需测试多窗口和输入方式。
- 2026-07-13 P3.8补充结论：官方通用模式建议Compact使用底部导航、大屏通常切换为左侧导航轨，并明确不推荐大屏无条件沿用底栏；底部导航适合3-5个同级目的地。
- 落实：所有新页面必须有手机与平板验收，不按设备型号硬编码。ADR-057按用户确认将本产品恰好五个顶层入口固定到底部，作为明确产品例外；课程、资讯、训练等内容区仍按窗口尺寸单栏/双栏自适应，并以横竖屏、多窗口和内容不遮挡证据补偿偏离。P3.11按ADR-060将个人中心主操作作为2×2入口区、账户资料作为Expanded侧栏，窄窗口改为纵向排列；二手教育应用截图只用于发现布局候选，不单独形成决策。

## 16 KB页大小

- Android Developers: https://developer.android.com/guide/practices/page-sizes
- 结论：自2025-11-01起，提交到Google Play且面向Android 15+的64位新应用和更新必须支持16 KB页大小；预编译共享库也必须重编译/重新导入；NDK r28+默认16 KB对齐。
- 落实：`libdetecttone`优先用NDK r28+重建；`hcopyCustom`保持阻塞，旧 `.so`不得未经验证发布。

## Google Play目标API

- Play Console Help: https://support.google.com/googleplay/android-developer/answer/11926878
- 结论：官方当前页面要求自2025-08-31起，新应用和更新至少target Android 15/API 35；现有应用可见性另有最低要求。
- 落实：P1按当前工具链使用API 35或更高版本构建；当前不以商店提交为目标，未来发布前重新核对。

## 运行时权限

- Android Developers: https://developer.android.com/training/permissions/requesting
- 结论：先评估是否需要权限；在用户触发相关功能时上下文请求；允许取消；每次敏感操作前检查状态。
- 落实：麦克风按录音动作请求，头像优先Photo Picker，不照搬旧Widget的批量权限。

## 应用签名

- Android Developers: https://developer.android.com/studio/publish/app-signing
- 结论：APK/AAB必须签名；Play App Signing区分app signing key与upload key；丢失既有签名密钥会影响原包升级。
- 落实：正式包名保留 `com.yuanyin.children`，Debug增加 `.debug` 后缀；当前不发布且不要求覆盖旧客户端，未来如需覆盖升级必须先找回旧私钥。

## 麦克风前台服务

- Android Developers: https://developer.android.com/develop/background-work/services/fgs/service-types#microphone
- 结论：Android 14+前台服务需要准确类型；麦克风类型需要对应前台服务权限和已授予的 `RECORD_AUDIO`。该权限受使用时限制，普通后台状态和开机广播不能任意启动麦克风前台服务。
- 落实：录音默认只从用户可见操作启动；任何后台录音需求必须单独形成ADR和权限/通知测试。

## Media3

- Android Developers: https://developer.android.com/media/media3
- 结论：Media3提供统一Player、ExoPlayer、MediaSession、后台播放、下载和Compose UI能力。
- 落实：示范音视频和网络播放统一经媒体层封装，不由页面各自管理播放器生命周期。

## Photo Picker

- Android Developers: https://developer.android.com/training/data-storage/shared/photopicker
- 结论：系统选择器用于让用户选择指定媒体，减少广泛媒体/存储访问。
- 落实：头像流程优先Photo Picker，只对用户选择的内容取得访问权。

## Baseline Profile

- Android Developers: https://developer.android.com/topic/performance/baselineprofiles/overview
- 结论：Baseline Profile可从首次启动改善已覆盖代码的执行、启动和卡顿；应结合Macrobenchmark测量。
- 落实：P1先建立基线，核心路径稳定后生成Profile，不以Profile掩盖架构或网络问题。

## P3导航与图片加载

- AndroidX Navigation发布说明：https://developer.android.com/jetpack/androidx/releases/navigation
- Coil Compose与网络文档：https://coil-kt.github.io/coil/compose/ 、https://coil-kt.github.io/coil/network/
- 2026-07-12核验：Navigation Compose稳定版为2.9.8；Coil官方文档当前为3.5.0，但其模块元数据依赖Kotlin 2.4.0，工程采用仍依赖Kotlin 2.2.0的Coil 3.3.0。
- 落实：P3使用类型安全Compose路由和Coil内网图片；版本集中锁定并纳入SHA-256依赖校验，动态图片URL只接受 `http://10.10.16.135`。

## Native符号

- Android Developers: https://developer.android.com/build/include-native-symbols
- 结论：剥离native库可减小体积，但缺少调试符号会让Play Console无法还原函数名和调用栈；应生成并上传符号文件。
- 落实：P6/P8为JNI库配置本地符号归档和版本对应关系；当前不上传商店平台。

## GPL与Native来源

核验日期：2026-09-15。

- GNU GPL v2正文：https://www.gnu.org/licenses/old-licenses/gpl-2.0.en.html
- GNU GPL FAQ（插件、动态链接和组合程序）：https://www.gnu.org/licenses/gpl-faq.en.html
- Praat官方源码入口：https://praat.org/download_sources.html
- Praat 5.0.20源码标签：https://github.com/praat/praat/tree/v5.0.20 ，精确提交为`703047929069289afd2d60277e65222231881bb5`。
- LIBSVM官方FAQ与许可入口：https://www.csie.ntu.edu.tw/~cjlin/libsvm/faq.html ，3.00标签精确提交为`90c47ca2061a5bde753990ddfbf1ae312e22d90e`。
- 结论：仓库中的Praat衍生源文件声明GPL-2.0-or-later，JNI库直接链接包含这些文件的Native核心；因此ADR-089按组合程序处理，并选择GPL-3.0-or-later交付。该结论用于工程交付控制，不代替针对具体分发主体和司法辖区的法律意见。
- 落实：来源、许可证正文及运行时依赖由`licenses/`锁定；三变体APK声明和完整对应源码交付由`qualityGate`与`packageLocalDelivery`强制执行。

## 发布前继续复核

- Data Safety、隐私政策、通知权限和目标API最新变化。
- NDK/CMake、原生符号上传和Crash/ANR监控。

只引用官方文档、SDK发布说明或仓库；二手文章可用于发现线索，不能单独形成迁移决策。
