# Android 开发环境

最后核验：2026-07-12。

## 固定路径

所有大型 Android 开发组件和缓存必须放在 D 盘：

```text
Android Studio:   D:\APP\code\Android Studio
Android SDK:      D:\APP\code\Android\Sdk
AVD 数据:         D:\APP\code\Android\Avd
Android 用户数据: D:\APP\code\Android\UserHome
Gradle 缓存:      D:\APP\code\Android\Gradle
```

不要另行安装到默认的 `C:\Users\<user>\AppData\Local\Android\Sdk`。脚本必须优先使用 `$env:ANDROID_HOME` 下的 `adb`，不能依赖 scrcpy 或 YonStudio附带的 ADB。

## 已安装工具

| 工具 | 已验证版本/包 |
|---|---|
| Android Studio | 2025.3，安装在 D 盘 |
| Command-line Tools | 20.0 |
| Platform Tools / ADB | 37.0.0 |
| Android Emulator | 36.6.11 |
| Android平台 | API 31、API 35、API 36 |
| Build Tools | 35.0.1、36.1.0 |
| NDK | 28.2.13676358 |
| CMake | 3.22.1 |
| Java | Temurin 17.0.19 |

P1.1 工程锁定版本：Gradle 8.13、AGP 8.13.2、Kotlin 2.2.21、Compose BOM 2026.06.01、compile/target SDK 36、minSdk 31。AndroidX Core 1.17.0、Activity Compose 1.12.4和Lifecycle 2.10.0是经实际AAR元数据检查可在API 36/AGP 8.13构建的兼容线。

已设置当前用户环境变量：

```text
ANDROID_HOME=D:\APP\code\Android\Sdk
ANDROID_SDK_ROOT=D:\APP\code\Android\Sdk
ANDROID_AVD_HOME=D:\APP\code\Android\Avd
ANDROID_USER_HOME=D:\APP\code\Android\UserHome
GRADLE_USER_HOME=D:\APP\code\Android\Gradle
```

SDK 的 `platform-tools`、`emulator` 和 `cmdline-tools\latest\bin` 位于用户 PATH 最前面。修改环境变量后，已打开的终端和 Android Studio需要重启才能继承新值。

2026-07-12 的 Codex PowerShell 会话未继承 `ANDROID_HOME` 和 `GRADLE_USER_HOME`。`tools/gradle/Invoke-LocalBuild.ps1` 会校验并显式注入本节固定路径，因此本地构建不依赖当前终端已加载用户环境变量。

P1.2 构建类型：Debug为 `com.yuanyin.children.debug`，Staging为 `com.yuanyin.children.test`，Release保留 `com.yuanyin.children`。当前Release产物未签名，不用于覆盖安装旧客户端。P1.9起三者的 `BuildConfig.API_BASE_URL` 默认且只允许 `https://emotionannotation.siat.ac.cn/lansys/`；可用 Gradle 属性 `YUANYIN_API_BASE_URL` 注入同一批准值，其他地址会在配置阶段失败。

P1.3 已在 `yuanyin_phone_api35` 的1080x2400窗口验证底部导航，在 `yuanyin_tablet_api35` 的2560x1600横屏窗口验证导航轨。五个入口均通过UI层级切换检查，截图见 `evidence/p1/`。

P1.4 网络栈锁定Retrofit 3.0.0、OkHttp/MockWebServer 4.12.0、kotlinx.serialization 1.9.0和Coroutines 1.10.2。当前 `CookieManager` 只在进程内保存 `JSESSIONID`，持久会话、退出清理和过期策略属于P2.2。

P1.5 本地质量入口为 `qualityGate`，覆盖三变体构建与单测、Android Lint和ktlint；设备入口为 `verifyDevice`。2026-07-12 在 `yuanyin_phone_api35` 完成1个五入口Compose测试，0失败。依赖SHA-256清单位于 `gradle/verification-metadata.xml`；两次干净Release构建得到相同APK SHA-256：`9B94AB2C864FEEA42C555006438AF815A3CF24EE736F35D3EEB789EB42526287`。

2026-07-13 P1.7从华为平板已安装正式包提取启动器资源。旧APK SHA-256为`4860AEF28E02C36D331B48D1C867AC927B647EABE6DF32B9F8AA5F85FC4D1209`，Manifest仅引用传统图标且无`roundIcon`；mdpi/hdpi/xhdpi/xxhdpi的`uz_icon.png`尺寸分别为72x72、96x96、114x114、144x144，SHA-256分别为`327A38111CC691A15F6191390A95F31B90F98C005DA999AD1B79C019377C2069`、`8AD005BC90A95CE3A01CE02DB424108A5C169CF8504398F4415D4ABE5E4B4C55`、`86DEA8276CFB3667DAB71E7B16587FAD3CC4EE63C89E123F6B393E6D4FD04D96`、`F09ACE69DC269F786D32BE0A63DC59D7D985F247A9C49D277425323AACC5FA50`。`verifyLauncherIcons`已接入`qualityGate`。华为平板同时显示旧正式包和新Debug包的相同SpeakNow图标；`yuanyin_phone_api35`验证Pixel圆形遮罩与Android 15系统启动页，公开证据位于`evidence/p1/p1.7-*.png`。

P1.6 将 `verifyAndroidCompatibility` 接入 `qualityGate`：三变体固定min/target/compile SDK 31/36/36，Release只允许arm64-v8a，Debug/Staging只允许arm64-v8a和x86_64，并使用当前最高build-tools的 `zipalign -P 16` 检查APK。显式设备验证命令：

```powershell
tools/gradle/Invoke-LocalBuild.ps1 -Tasks @('-PYUANYIN_DEVICE_SERIAL=emulator-5556','-PYUANYIN_EXPECTED_PAGE_SIZE=16384','verifyDeviceCompatibility')
```

2026-07-12 已在API35的4 KB `yuanyin_phone_api35`和16 KB `yuanyin_16k_api35`完成Debug APK安装与启动。设备脚本强制显式串号，不能默认选择首台ADB设备。

P2.1 使用当前Widget的 `POST user/passSignIn` 契约，表单字段为 `uid` 和 `password`，成功响应以 `msg=ok` 识别并复用进程内JSESSIONID。Debug应用默认进入蓝底账号密码登录页，竖屏和横屏模拟器截图位于 `evidence/p2/`；横屏采集必须同时核对前台Activity和应用PID。自动化不使用真实个人账号，合成凭据只从Git忽略的私有文件读取。

2026-07-12 根据用户授权创建了合成 `child` 测试账号，凭据只位于 `evidence/private/p2-generated-account/`。该账号已通过真实 `passSignUp`、`passSignIn`、JSESSIONID和原生客户端五入口分流验收；公开认证后截图为 `evidence/p2/p2.1-authenticated.png`，不含账号或用户资料。后续测试复用该私有账号，不在命令输出、日志、源码或Git提交中写入凭据。

2026-07-12 P2.2在 `yuanyin_phone_api35` 通过Android Keystore AES-GCM仪器测试，真实内网链路完成登录、强停进程后启动校验恢复、显式退出、密文键清除和再次重启保持退出。公开截图 `evidence/p2/p2.2-logout.png` 不含用户资料；其SHA-256为 `B7CD85BEE241BFE2B28F61BD9989486D25E205D48D4BE69D4952064FDD01455D`。

2026-07-12 P3.1在 `yuanyin_phone_api35` 使用合成child账号完成真实登录、强停恢复、模式标题和五入口横竖屏验收。竖屏截图 `evidence/p3/p3.1-phone.png` 的SHA-256为 `6AD7D83FA830AF1750FC218384DC323CD1100ED1A030D915EA9196720E76AC3E`，横屏截图 `evidence/p3/p3.1-landscape.png` 的SHA-256为 `524B753129CA2D66E8A5518B1D221861C81EB4F423FBD313B233E6E5D4F5F4FE`；两者均不含账号或用户资料。横屏模拟器按实际窗口宽度仍属于紧凑布局，因此保留底部导航而非按方向强制切换导航轨。

2026-07-12 P3.2a在 `yuanyin_phone_api35` 使用合成child账号加载真实56门课程、内网PNG封面及课程详情；首屏可见6张卡片，详情横屏重建后路由仍保留，返回恢复课程页，购买控件0个，账号和密码Logcat均0命中。列表截图 `evidence/p3/p3.2a-course-list.png` 的SHA-256为 `B7AFA98A312F87B99A06B0622A0BFC48BEA2F465E5557994BD4F812B3D52DA62`，详情截图 `evidence/p3/p3.2a-course-detail.png` 的SHA-256为 `AA11646DD04B3AA8ED7802A85A8E232E1580998C17B0CB0ABE11ACC8E7451EA5`。三变体新增依赖产物继续通过16 KB APK对齐；APK内 `libandroidx.graphics.path.so` 的arm64-v8a和x86_64全部ELF LOAD段均为 `0x4000` 对齐。

2026-07-12 P3.2b在 `yuanyin_phone_api35` 使用合成child账号加载真实 `newsID=0` 资讯、7张内网图片、详情、帮助和底部二维码；账号和密码Logcat均0命中。列表、详情、帮助、底部截图SHA-256依次为 `191ED5588EF2B42D613A45FA4A3E29289DCAF14CB7B6E08EEA02AF92814C3DFE`、`4DC9960EBE755BC02449A0F63165D4F8E9ED0F072766797AC50965D5D6A001C6`、`3623FD3B0EFF402368558CED65D1B8C4B648A18AF2904DB3F12CF8EFC179B4BA`、`9FDE81A6C4DBC3953184122A6670AC3BDFB6DB72E25C43B04F832F01B92CAFCE`。复用的 `drawable-nodpi/news_qr_code.jpeg` 与Widget源图SHA-256均为 `F7E1C0F30B42F559F429E042C585F6AFD90B58690C06C05E4E8C0945CDF0995B`。

2026-07-12 P3.4在 `yuanyin_phone_api35` 和 `yuanyin_tablet_api35` 各执行19个Compose仪器测试、0失败。手机Compact保持底部导航和全屏详情；平板竖屏Medium使用导航轨与三列课程网格；平板横屏Expanded使用导航轨与课程/资讯列表-详情双栏，旋转后恢复选中课程。专用平板AVD启用freeform测试开关后，同一任务从388dp扩到1150dp保持当前入口和会话。公开截图位于 `evidence/p3/p3.4-*.png`。

2026-07-13 P3.5在华为`MRO-W00`验证五入口底部锚点。全量仪器测试50项中48项通过、2项需要私有真实训练配置而跳过；专用导航测试在物理横屏、物理竖屏、873x1840像素约388dp Compact和2588x1840像素约1150dp Expanded四种窗口均通过，逐项验证点击、选中、图标标签、同排/同列和底部距离。设备窗口覆盖、旋转、测试包均已恢复，主Debug应用重新安装并启动；公开截图`evidence/p3/p3.5-navigation-tablet.png`的SHA-256为`6F64CD651FB937B7197961FAEA549DEE32663894DB4D5FE57D78D528D8B20B4E`。

2026-07-13 P3.6在同一华为平板验证课程/资讯选择驱动主从布局。全量仪器测试53项中51项通过、2项私有真实训练用例按既有条件跳过；宽屏集成测试证明两类页面首次和刷新均为0详情请求，课程2001到2002、资讯7到8均各请求一次并可关闭。873x1840约388dp与物理竖屏保持Compact全屏详情，2588x1840约1150dp与物理横屏通过Expanded流程。三变体各154项JVM测试及`qualityGate`通过；全宽课程/资讯证据SHA-256分别为`C263CCF25C22E1C098487D270200605CE1697C5C726B6E12AF8E55119AD1496E`、`90244AB92C543C8446CC84A4855FA8FABBC1A6CBF370E3132691FCA404F6E345`。

2026-07-13 P3.8按产品确认将五入口在全部窗口固定为Material 3底部导航栏，内容区继续按窗口尺寸单栏/双栏自适应。华为平板横屏2800x1840、竖屏1840x2800、873x1840约388dp和1840x2588约1150dp四种窗口专测及完整54项仪器测试通过；真实登录训练课程/阶段页面证据为`evidence/p3/p3.8-navigation-bottom-tablet.png`。测试结束已执行`wm size reset`、恢复自动旋转、卸载测试包并保留主Debug应用前台。

2026-07-13 P3.9在华为平板物理横屏2800x1840验证训练目录选择驱动布局：首次全宽课程网格不显示阶段，点击后切换为约300dp单列主栏和弹性阶段栏，返回恢复列表。`qualityGate`175任务通过，三变体各155项JVM测试通过；全量57项仪器测试0失败、5项缺私有参数用例按设计跳过，另以私有合成账号执行1项只读真实链路通过。证据为`evidence/p3/p3.9-training-courses-tablet.png`和`evidence/p3/p3.9-training-stages-tablet.png`。测试包已卸载，主Debug应用保留合成会话并在初始课程页前台。

2026-07-13 P3.10按用户后续确认取代P3.9选中后的主从布局：同一华为平板首次仍全宽显示课程，选择后隐藏“我的课程”和课程卡，只显示全宽课程标题、阶段与返回入口。目标训练UI 7项、带私有合成账号的只读真实链路1项、完整仪器回归62项结果（5项缺私有参数按设计跳过）均0失败；`qualityGate`175任务通过。证据`evidence/p3/p3.10-training-content-tablet.png`的SHA-256为`56E7EC7B560FD42EA148EEFF9B4CE4676B11B89569A3E678F8F168E01A11F752`。

2026-07-13 P3.11将个人中心改为全尺寸账户仪表盘：388dp/720dp约束下资料摘要、2×2入口和退出登录纵向排列，960dp及华为物理横屏下使用312dp资料侧栏和弹性入口区。华为Android 12平板完整68项仪器测试0失败、6项缺私有参数用例按设计跳过；华为和Galaxy S23分别以私有合成账号执行真实只读页面测试1项并通过，登录提交前精确确认手机号语义值且确认密码掩码长度。`qualityGate`175任务通过。手机/平板证据SHA-256分别为`CA74AD50650CAE2FBCD37E6690CC16F7088397260717208418CBE5076DDA4289`和`6E72553C7A7AC9C566EBE39205E443E53BC162D7BA2B9B7E418B01BA4C601002`。

2026-07-13 P7.5a通过远程Java权威文档、`AiProxyController/AiProxyService`源码与部署探针冻结康复契约。六个参考MP4在`10.10.16.135:5000/lansys/local-media/ai/reference_video_by_vowel/current_reference`均HTTP 200，编码为H.264视频加AAC 44.1 kHz双声道音频且哈希锁定。使用Git忽略的非用户参考`a`元音RIFF WAV与合成JSESSIONID调用`POST /lansys/ai/render/audio`，48.3秒返回可访问`/ai-service/.../profile_trajectory.mp4`；匿名401、无效元音502/`err_vowel_unsupported`、无效格式400/`err_output_format_unsupported`。完整脱敏证据见`evidence/p7/p7.5a-rehab-contract.json`，未修改远程脏工作区或部署。

P3.4性能数据仅作为Debug模拟器后续回归基线：手机AVD强制 `-gpu host` 后使用NVIDIA OpenGL ES翻译器，5次含Keystore会话校验的冷启动WaitTime为1814、1433、1426、1407、1459ms，平均1507.8ms；缓存稳定后7次1秒ADB课程列表滑动共533帧，jank 16帧/3.00%，50/90/95/99分位17/18/19/26ms，Missed Vsync 0。SwiftShader下31.85% jank的结果已判定为无效环境噪声，不作为应用基线；模拟器结果不替代P8真机性能验收。

2026-07-12 P4.2a在 `yuanyin_phone_api35` 执行21个Compose仪器测试、0失败。真实合成账号通过原生页面更新昵称、性别和言语障碍类型，Repository在每次POST成功后GET回读服务端最终状态；验收后已恢复合成资料基线。公开截图位于 `evidence/p4/p4.2a-*.png`，私有凭据和设备层级继续只保存在 `evidence/private/`。

2026-07-12 P4.2b在 `yuanyin_phone_api35` 执行22个Compose仪器测试、0失败。生日与地域三列选择器在1080x2400竖屏和2400x1080横屏均可直接访问确认/取消；真实合成账号完成生日、地域和幂等更新后恢复原资料。原生 `res/raw/china_city_picker.json` 与Widget源文件的长度和SHA-256一致；公开截图位于 `evidence/p4/p4.2b-*.png`。

2026-07-12 P4.3在 `yuanyin_phone_api35` 执行25个仪器测试、0失败。仅Wi-Fi偏好强停后保持，模拟器Wi-Fi下会话恢复成功，测试结束恢复关闭；非Wi-Fi发包前阻断由MockWebServer验证。真实cacheDir写入、统计、确认清理通过。APK新增普通权限 `ACCESS_NETWORK_STATE`，未新增运行时、存储、短信或推送权限；公开截图位于 `evidence/p4/p4.3-*.png`。

2026-07-12 P5.3锁定Media3 1.10.1并在 `yuanyin_phone_api35` 验证10秒/320000字节PCM的本地播放、暂停/继续和退后台暂停。真实内网MP3首次播放生成37660字节媒体缓存，飞行模式下从缓存完成复播，设置清理后目录为空且再次联网播放可重建缓存。最终29项仪器测试、0失败；公开暂停截图 `evidence/p5/p5.3-playback-paused.png` 的SHA-256为 `9D2C841B27C89088E258B7E7DF90B390BEC35793DDF7D3E8E0E0EDCB2B14FA52`，不包含内网URL、账号或录音内容。

2026-07-12 为P5.4a安装Android 12/API 31平台及Google APIs x86_64镜像，创建 `yuanyin_phone_api31`。该AVD实测API 31、x86_64、1080x2280、4 KB页；Debug APK兼容脚本通过，29项仪器测试、0失败；10秒录音生成320000字节PCM，播放期间生成320044字节临时WAV，完成后临时WAV删除，清缓存后目录为空。AVD以 `-no-audio` 启动，结果不作为真实麦克风、扬声器或耳机证据。

## 已创建模拟器

| AVD | 用途 | 镜像 |
|---|---|---|
| `yuanyin_phone_api31` | Android 12最低系统兼容验证 | API 31 Google APIs x86_64 |
| `yuanyin_phone_api35` | Compact手机开发与UI测试 | API 35 Google APIs x86_64 |
| `yuanyin_tablet_api35` | Expanded平板与横屏测试 | API 35 Google APIs x86_64 |
| `yuanyin_16k_api35` | 原生库16 KB page size验证 | API 35 Google APIs 16 KB x86_64 |

四个 AVD均已完成无窗口首次启动验证。`yuanyin_16k_api35`实测：API 35、x86_64、`PAGE_SIZE=16384`、`1080x2400`。

## 当前真机

2026-11-11补充：用户确认同一MRO-W00当前为鸿蒙6.1.0。Windows枚举到MTP与HDC，ADB为空。最初HDC为`Unauthorized`；执行`hdc kill -r`后，用户在平板上点“允许”，随即实测USB状态为`Connected`，显式选择设备后读回型号`MRO-W00`。远程桌面项目2026-09/10的实际记录表明，这台设备已通过卓易通运行Android APK，不能把ADB为空等同于APK不可用，也不能把Harmony API当成Android API。下方Android12/API31属于历史验收事实，后续须重新核对兼容环境中的Android运行时。当前康复任务见[任务契约](../tasks/current.md#p75d-完整舌体动画接入)。

本轮设备与工具核验：

| 项目 | 已确认内容 |
|---|---|
| 平板 | HUAWEI MatePad Pro，型号`MRO-W00`，串号`3KQYD25913200387` |
| 系统 | 用户确认鸿蒙`6.1.0`；本轮未读取完整系统构建号或兼容环境中的Android API |
| HDC | `D:\Dev\Dependencies\remote-desktop\hdc-6.0\hdc.exe`，`-v`输出`3.2.0b` |
| 连接 | 本轮授权后为USB `Connected`；COM3/COM6的UART Ready记录不作为平板 |
| 卓易通 | 已安装`com.droi.tong`，本轮`bm dump -n com.droi.tong`读到`1.0.10.93` |
| 原有安装路径 | 文件传输到平板，经文件管理器与卓易通正常安装Android APK；旧项目已有成功记录 |
| 已核对安装入口 | 2026-11-12通过MTP和文件管理器完成更新；安装成功后关于页核对`0.1.1-debug`。功能表现与后续候选验收见当前任务，不由安装成功推断 |

`hdc -t 3KQYD25913200387 shell ls -ld /storage/Users/currentUser/Download`返回目录不存在，不得把这个猜测路径直接当作该设备下载目录。2026-11-12在平板USB用途选择“传输文件”后，Windows Shell MTP枚举到`HUAWEI MatePad Pro / 内部存储 / Download`。复制APK后读取`System.Size`扩展属性并复制回电脑核对SHA-256，再由文件管理器打开，经依赖检查与正常安装界面更新。MTP的普通`.Size`为0，不能据此判断传输失败。覆盖过程保留原应用数据，不得为覆盖失败直接卸载或清数据。设备休眠时可用`power-shell wakeup`正常唤醒，锁屏仍由用户手动解锁。

用户说明已有华为开发者账号，但本轮未登录、未创建鸿蒙签名或独立鸿蒙工程。现有卓易通路径应先核对，不把鸿蒙原生重写视为安装现有APK的必要前提。调试授权弹框须由用户在平板确认，不通过电脑绕过。

2026-07-11 通过标准 SDK ADB核验：

```text
Serial: 3KQYD25913200387
Model: MRO-W00
Android: 12 / API 31
ABI: arm64-v8a, armeabi-v7a, armeabi
Physical size: 2800x1840
Physical density: 360
```

该设备用于平板布局、厂商权限、ARM64、录音、播放和JNI真机验证。模拟器结果不能替代音频真机证据。

2026-07-16 用户确认该平板已恢复可用。后续常规Debug APK安装、Compose页面检查、真实网络、录音、播放和业务流程验证默认使用显式串号`3KQYD25913200387`，不再默认使用模拟器；只有16 KB页大小、x86_64或明确要求的模拟器兼容场景才启动对应AVD。执行前仍须以`adb devices -l`确认设备在线，禁止在多设备环境中静默选择首台设备。

2026-07-13 P3.8重新读取平板已装 `com.yuanyin.children.debug` 的实际APK证书，当前SHA-256为 `29C4C7F8D07BCD4C7390D5A082A8A9188FA79DDAF679BD5A698685542655D5E4`，与 `D:\APP\code\Android\UserHome\debug.keystore` 一致。P3.5/P3.7记录的C盘早期证书反映当时安装状态，但后续Debug覆盖安装已经切换为D盘证书；以后覆盖前先核对已装APK证书，不再根据历史记录注入C盘证书，也禁止因 `INSTALL_FAILED_UPDATE_INCOMPATIBLE` 直接卸载主应用。测试包可在验收后单独卸载。调试证书只用于Debug，不是旧正式签名或本地交付Release密钥。

2026-07-12 P5.4b1在该设备完成基础硬件切片：`verifyDeviceCompatibility`确认API 31、ARM64和4 KB页；3.1秒真实麦克风录音生成99200字节PCM，符合16000 Hz、单声道、16-bit的32000字节/秒；本地播放进入播放态并自然完成；录制中退后台后未完成文件被删除，清缓存后 `cache/audio` 为空；P6.2 JNI测试2项通过，整套仪器测试33项、0失败。耳机、锁屏、来电和目标手机听感仍属于P5.4b2。

2026-07-13 接入三星Galaxy S23 `SM-S9110` 当前版本手机：Android 16/API 36、ARM64、4 KB页、安全补丁2025-08-01，系统声明麦克风、音频输出、蓝牙和蜂窝通话能力。`Test-DeviceCompatibility.ps1`安装启动通过；Debug验收页产生10秒/320000字节应用私有PCM，本地播放自然完成；录音中锁屏进入Dozing，`cache/audio`文件数1→2→1，证明半成品清理；`connectedDebugAndroidTest` 0失败，条件不适用/缺私密参数用例按设计跳过。人工听感、耳机路由和真实来电未执行，按ADR-056延期；Android 12手机仍缺失。公开证据为`evidence/p5/p5.4b2a-*.png`及`p5.4b2a-device.json`。

## 产品支持基线

- 最低系统：Android 12/API 31，按2026年向前约5年的Android版本范围。
- 本地交付ABI：`arm64-v8a`必须覆盖；x86_64仅用于模拟器开发验证。
- 已覆盖真机：华为 `MRO-W00`平板，Android 12/API 31、ARM64。
- 已覆盖当前版本手机：Galaxy S23 `SM-S9110`，Android 16/API 36、ARM64；人工听感、耳机路由与真实来电仍待验。
- 待补真机：Android 12/API 31最低版本手机一台。
- 当前不进行任何渠道发布，只生成本地安装APK；目标API在P1按工具链兼容性锁定。

## 开发后端

- 原生 Android 客户端复用现有 Java 后端，不在本仓库重写后端。
- 默认开发地址：`https://emotionannotation.siat.ac.cn/lansys/`。
- 2026-07-12 已验证 `:5000` 代理入口和 `:8080` Java 服务健康检查均为 `UP`，旧客户端真实账号可登录并加载五个主入口。
- 2026-07-12 Java后端提交 `8402417` 增加 `POST /user/avatar`：会话归属、真实JPEG/PNG、5 MiB与像素边界校验、512x512重编码、内网媒体持久化和资料更新；部署后健康检查、335项后端测试、匿名401及跨用户403通过。
- P1.9移除Network Security Config中的内网HTTP例外；API、媒体和会话统一使用批准域名并保留系统TLS证书校验。
- 公网域名不可达时应报告环境问题，不回退到内网IP或其他域名。

## 核验命令

在新终端中运行：

```powershell
adb version
emulator -list-avds
sdkmanager --version
adb devices -l
```

检查16 KB环境：

```powershell
emulator -avd yuanyin_16k_api35
adb -s emulator-5554 shell getconf PAGE_SIZE
```

预期返回 `16384`。有多个设备时，所有 ADB脚本必须显式传入 `-s <serial>`，禁止默认操作列表中的第一个设备。

## 后续工程要求

- Android工程创建后生成并提交 Gradle Wrapper，不依赖全局 Gradle。
- `local.properties` 的 `sdk.dir` 指向 D 盘 SDK且不得作为跨机器事实提交。
- P1脚本必须先检查上述工具、目录和设备，不满足时快速失败。
- 自动化测试使用 Gradle Managed Devices；持久 AVD用于 Codex视觉调试；音频和JNI最终使用真机。
- 工程锁定的 AGP、Kotlin、NDK和CMake版本必须记录在版本目录和决策文档中，不以本机已安装版本隐式决定。

P6.1固定 `ndkVersion=28.2.13676358`、CMake 3.22.1和C++17。`tools/audio/Invoke-NativeAudioCoreProbe.ps1` 会构建arm64-v8a/x86_64、检查新核心ELF LOAD段 `0x4000` 对齐，并按显式ADB串号运行固定黄金样本。2026-07-12在 `emulator-5554` 的API 35/x86_64/4 KB环境和临时 `yuanyin_16k_api35` 的API 35/x86_64/16 KB环境均通过；临时16 KB实例已关闭。AVD位于D盘，手工启动前必须设置 `ANDROID_AVD_HOME=D:\APP\code\Android\Avd`。

2026-07-12 P6.3使用华为 `MRO-W00` ARM64/4 KB平板对旧ARM64 `hcopyCustom` 生成的830x14黄金PLP做逐帧对比，并在同设备完成34项仪器测试；纯Kotlin实现RMSE为6.36e-5、最大绝对偏差6.21e-4。临时启动 `yuanyin_16k_api35` 后，PLP黄金与JNI共3项通过，随后卸载测试包并关闭模拟器。

2026-07-12 P6.4确认最终APK只含 `libandroidx.graphics.path.so`、`libyuanyin_audio_core.so` 和 `libyuanyin_audio_jni.so`。Debug/Staging各含arm64-v8a和x86_64六个条目，Release仅含arm64-v8a三个条目；`verifyNativeLibraries` 对全部15个条目验证ELF64机器、依赖白名单和每个LOAD段至少0x4000对齐。华为平板独立Native探针再次得到五项旧值及受控异常码，设备临时目录自动删除。

2026-07-13 P7.5b/c使用显式串号在华为`MRO-W00` Android 12平板验证真实内网参考MP4首帧、六元音Expanded双栏和73项完整常规仪器0失败（7项私有用例按设计跳过）；Galaxy`SM-S9110` Android 16手机验证388dp纵向康复布局通过。Galaxy完整套件卡在既有登录表单测试并达到300秒工具上限，已终止残留Debug instrumentation，不记为完整通过。双真机真实发声AI回显仍待P7.5c门禁。
