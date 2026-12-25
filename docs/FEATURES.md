# 功能等价矩阵

证据至少包含自动化测试、截图/录屏、接口记录或黄金样本之一。没有证据不得标记 `VERIFIED`。

| 领域 | Widget基线 | 原生目标 | 状态 | 证据/备注 |
|---|---|---|---|---|
| 启动 | onboarding -> login | 原生启动与会话分流 | VERIFIED | 无会话进入登录；有密文会话先经真实 `GET /user/{id}` 校验再进入主壳；进程强停恢复已通过 |
| 登录 | 密码/短信/微信/记住密码 | 账号密码认证、注册入口和Keystore密文记住密码 | VERIFIED | P2.1-P2.4密码登录与注册已通过；P2.5仅在成功登录后按用户选择以独立Keystore密文保存，启动/退出恢复、取消、失败不覆盖和损坏清理均通过；本地手机号结构已兼容后端接受的现代`1[3-9]`号段并由P7.3e elder真实双机登录证明；短信登录和微信不在当前范围；`evidence/p2/p2.5-remember-password-tablet.png` |
| 用户注册 | 手机号、短信验证码、密码、角色、协议 | 内网固定开发码注册 | VERIFIED | P2.4按Widget页面迁移并原样复用完整协议；真实后端完成获取码、123456验证、child账号创建、密码登录、资料与头像补全及回读；不引入短信SDK、权限或供应商凭据；`evidence/p2/p2.4-registration-tablet.png` |
| 主壳 | 训练/康复/课程/资讯/我的 | [当前底部导航](topics/ui-navigation.md)与自适应内容区 | VERIFIED | `TopLevelDestinationTest`和`YuanyinAppTest`覆盖四项顺序、切换、隐藏康复、旧选中项恢复、训练与认知题二级流程的底栏隐藏和返回。`TrainingScreensInstrumentedTest`和`YuanyinAppTest`覆盖题目操作栏触控范围、边缘点击、按钮间距与底部避让。认证后的一级与二级独立页面统一为48dp品牌蓝横条和居中白色标题，二级页保留返回及必要操作。历史标题栏及训练层级证据见`evidence/p3/p3.13-final-*.png`与`evidence/p3/p3.15-training-*-no-nav-tablet.png`。 |
| 版本模式 | `child`/儿童版、`elder`/老人版 | 会话用户类型单一状态源及用户确认切换 | BLOCKED | 登录、强停恢复、`child`/`elder`白名单和后端模式权威源已验证；P3.16已增加“我的”模式选择、确认、服务端写入后读回校验、成功后Keystore会话更新及课程/训练缓存失效。真实服务器的`UserTypeGuardService`要求请求模式与账号类型一致，但现有`POST /user/{id}`不接受并静默忽略`userType`；模拟器验证未生效时保留儿童模式和登录会话。需后端补齐并部署写入契约后才能验证真实成功切换。 |
| 课程 | 列表/详情/购买 | 课程浏览与后端免费购买 | VERIFIED | P3已验证56门真实课程、批准同域封面、全宽列表/详情和状态恢复；P4.4已验证单选、全选、批量购买与详情直接购买，只调用幂等`buyHDCourseFree`，成功后刷新可购买课程和已购训练课程。真实微信/支付宝支付继续排除；证据见`evidence/p3/p3.14-course-detail-tablet.png`、`evidence/p4/p4.4-course-purchase-contract.json`和`evidence/p4/p4.4-real-course-purchase-tablet.png`。 |
| 训练课程与题目 | 已购课程、阶段、11类题目、翻页和训练执行 | 原生结构化训练浏览与执行 | IN_PROGRESS | P3训练目录布局已经关闭：宽屏首次只显示全宽“我的课程”，进入后只显示全宽课程内容；阶段列表与具体训练题目隐藏顶层底部导航并在返回课程列表后恢复；单课程在平板横竖屏使用居中最大480dp卡片，多课程使用自适应网格。P7.2a/P7.2b已验证目录、阶段、11模板解析、媒体与翻页，P7.2c-b安全PCM+PLP训练上传已验证；P7.3a/P7.3b已验证两种听觉模板，P7.3c-P7.3f及P7.3j的软件和当前相关设备子切片已关闭，P7.3g软件和华为录音/分析已完成但后端完成副作用仍待核验。声调训练已完成四页领读、标准音、录音、Native声调判断、反馈、正确动画、安全上传、完成与清理，证据见`evidence/p7/p7.3j-*`；其余模板及ADR-056外部音频门禁仍开放。 [2026-12-22 双模式课程回归](../evidence/p7/course-regression-2026-12-22.md)覆盖续练隔离、专项练习、呼吸题、提示与选项音频。 [听觉分辨播放响应实测](../evidence/p7/auditory-playback-2026-12-22.md)覆盖冷缓存、连播和中止。 |
| 资讯 | 列表/详情/帮助 | 原生列表与全宽详情 | VERIFIED | 真实`newsID=0`资讯、7张内网图、长正文、帮助和二维码通过；Compact保持全屏详情。列表使用下拉刷新且单条无无效滚动；Expanded首次全宽显示列表，选择后隐藏列表并切换为全宽详情，关闭后恢复列表。证据见`evidence/p3/p3.12-news-list-tablet.png`。 |
| 个人资料查看 | 查看头像、昵称、病种、性别、生日、地域 | 原生只读资料与自适应个人中心 | VERIFIED | 严格验证`result=success`和会话用户ID；可选空字段显示未设置，外部头像不请求并降级本地默认图。Compact/Medium使用纵向仪表盘，600-839dp高窗口使用居中平板结构，Expanded使用资料侧栏加2×2入口；华为约818dp竖向、1244dp横向及388/720/960dp自动化几何通过。证据见`evidence/p3/p3.7-*.png`、`evidence/p3/p3.11-profile-*.png`和`evidence/p3/p3.13-final-*.png`。 |
| 个人资料编辑 | 头像、昵称、病种、性别、生日、地域修改 | 原生资料编辑 | VERIFIED | P4.1头像与P4.2a/P4.2b普通资料均通过真实后端更新和回读；头像在华为平板完成选图、裁剪、上传和强停恢复，证据见 `evidence/p4/` |
| 学习记录 | 列表与训练入口 | 原生只读记录 | VERIFIED | 真实合成账号 `POST /user/trainingHistory` 返回200空数组并显示“没有记录项”；成功/空/错/超时/重试和字段映射有测试；记录不进入P7训练；`evidence/p3/p3.3b-learning-empty.png` |
| 评估记录 | 列表与结果 | 原生只读记录 | VERIFIED | 真实合成账号固定模板4返回400 `err_empty_eval_result`并精确映射“没有记录项”；其他400不吞掉，成功字段、分数、旋转恢复有测试；结果图表留P7；`evidence/p3/p3.3b-evaluation-empty.png` |
| 设置 | 网络/推送/缓存/升级/关于/退出应用 | 仅Wi-Fi联网、缓存、关于和登录退出 | VERIFIED | Wi-Fi偏好持久化并在非Wi-Fi时于发包前阻断；真实缓存目录统计/确认/清理和Widget品牌关于页通过；P2.2登录退出已通过；不迁移推送、在线升级或“退出应用” |
| 密码修改 | 短信验证码后调用 `forgetPassword` | 当前不提供 | VERIFIED | Widget没有当前密码换新密码契约；短信已由ADR-017排除，不复制依赖短信供应商的重置页 |
| 音频播放 | `audioStreamer` | Media3/音频焦点 | IN_PROGRESS | P5.3平台、P5.4a Android 12模拟器及P5.4b1华为Android 12 ARM64平板真实播放通过；P5.4b2仍需目标手机听感、耳机、锁屏和来电验收 |
| PCM录音 | `audioRecorder` | AudioRecord | IN_PROGRESS | API35/API31模拟器及P5.4b1华为平板真实麦克风通过，3.1秒产生99200字节并在退后台时清理；P5.4b2仍需目标手机、耳机与系统中断验证 |
| 静音检测 | `libdetecttone.isSilence` | NDK实现 | VERIFIED | P6.5的21样本矩阵通过；全零静音按Widget业务语义修正为0，未复制旧发布库误报1的缺陷 |
| 音高 | `ShowVoicePitch` | NDK实现 | VERIFIED | 21样本旧Loader对照绝对误差不超过1e-6；静音/噪声无有效音高时返回`TooShort`而非NaN |
| 音长 | `ShowToneDuration` | NDK实现 | VERIFIED | 短/中/长及完整21样本矩阵绝对误差不超过1e-9 |
| 音强 | `ShowVoiceStrength` | NDK实现 | VERIFIED | 安静/正常/响亮及完整21样本矩阵绝对误差不超过1e-6；无有效语音时结构化失败 |
| 声调 | `ShowTone` | NDK+模型 | VERIFIED | 四声合成轮廓与其余有效样本分类逐项精确等于旧ARM64结果；无音高输入受控失败 |
| PLP | `hcopyCustom` | 本地重写PLP生成 | VERIFIED | 21个旧ARM64逐样本PLP全部通过，最坏`tone-4` RMSE 1.095e-4、最大偏差4.084e-4；门禁为1.5e-4/5e-4，ARM64/4 KB与x86_64/16 KB一致 |
| 训练模板 | 动态 `stageEnName` | 显式模板注册表与原生模板页面 | IN_PROGRESS | P7.1已冻结11项训练标识，P7.2a/P7.2b公共流程和P7.2c-b安全训练上传已验证；P7.3a听觉分辨和P7.3b听觉辨识以真实资源、专属交互及完成回滚证据关闭。P7.2c-a/P7.3c气息、P7.3d音长、P7.3e新呼吸一、P7.3f新呼吸二、P7.3g音高控制、P7.3h发音训练、P7.3i音节发音训练、P7.3j声调训练和P7.3k词语学习的软件与当前设备子切片已完成。P7.3h/P7.3i使用真实手动带声指导视频；P7.3k支持两套真实四题数据，以图片、文字或底栏手动播放`sound_url`，不自动领读。三者均逐页完成最多10秒录音、静音门禁、本地WAV回放和空语音单次完成，华为Android 12真实四页链路及后端精确回滚通过；P7.3j已接入Native判断和安全PCM+PLP上传。R-004已用独立课程曝光策略关闭动态路由及历史聚合课程误开放风险；本功能状态仍因所有录放节点受ADR-056外部硬件门禁约束而保持`IN_PROGRESS`。 |
| 评估模板 | 动态模板、认知量表与结果 | 原生评估目录和类型化页面 | IN_PROGRESS | P7.4a/P7.4a1已关闭：训练顶层提供训练/评估双视图；真实child接口返回1个课程评估容器和6个发音模板，界面隐藏容器并在同一网格显示六类独立评估及1个评估结果卡，不显示综合/单项分区标题；真实elder显示6个发音评估模板及MoCA/MMSE/额叶功能量表。动态阶段只接受P7.1注册表，认知22/22/27题支持文字、批准媒体、标题/题目音频、翻页及画线/撤销/清空，详情隐藏底栏。P7.4b客户端候选已让六类发音卡直接加载唯一真实题目并进入录音执行页，提供标准音、录音电平、P6分析、PCM/PLP提交、重试和清理，不再保留同名阶段中间页；声强/音长/音高按旧Widget只显示对应`poster_url`，不再把历史`pictures`误作选项，宽屏执行页使用居中限宽的4:3媒体与操作两栏。公网`evaluation/uploadVoice`对有效PCM仍返回Nginx 403，绑定契约也未关闭，因此端到端状态保持阻塞，单轮结果待P7.4c。后端没有认知提交/评分接口，客户端不伪造结果。证据见`evidence/p7/p7.4a-assessment-contract.json`。 |
| 元音康复 | 固定顺序 a/o/e/i/u/v、示范、录音、AI轨迹对比 | 原生六元音流程 | IN_PROGRESS | P7.5a冻结真实JSESSIONID multipart、RIFF WAV、180秒AI和六参考MP4；P7.5b已移除占位并关闭`a`元音示范、当时的5秒录音、WAV、上传/重试/清理和轨迹播放软件链路；P7.5c已实现六项顺序门禁、完成/回看/重录及宽屏双栏/窄屏纵向，共享视频控制条移除快退/快进并把播放/暂停固定居中，并于2026-07-16按用户确认把当前单次录音上限统一为3秒。标准示范进入页面后保持暂停，用户点击播放并完整看完后才解锁录音。固定非用户`a`元音在华为Android 12平板和Galaxy Android 16手机均通过真实麦克风、单次AI上传与轨迹回显，录音中和上传中离页取消均清理临时音频；2026-09-15又在华为Android 12平板关闭`180.118`秒原生单次超时及调用释放。功能仍受ADR-056的Galaxy真实外设/来电和Android 12手机矩阵阻塞；证据见`evidence/p7/p7.5a-rehab-contract.json`、`evidence/p7/p7.5b-rehab-tablet.png`、`evidence/p7/p7.5c-rehab-*.png`、`evidence/p7/p7.5c-real-a-*.png`和`evidence/r018/rehab-timeout-verification.json`。 |
| 启动图标 | 平板旧客户端蓝色 `SpeakNow/S` 图标 | Theme 1 自适应矢量启动图标（`icon` 与 `roundIcon`） | IN_PROGRESS | 用户于2026-12-25确认 `62d4893` 新增的四份原创矢量 XML（`drawable/ic_launcher_background.xml`、`drawable/ic_launcher_foreground.xml`、`mipmap-anydpi/ic_launcher.xml`、`mipmap-anydpi/ic_launcher_round.xml`）为当前批准启动图标资产，取代历史蓝色 PNG 契约；源文件集合与 SHA-256、`adaptive-icon` 引用、Manifest `@mipmap/ic_launcher`/`@mipmap/ic_launcher_round` 及三变体 APK 资源表映射与编译 XML 哈希由 `verifyLauncherIcons` 锁定，旧 PNG 专用 Lint 豁免已移除。真机桌面与圆形遮罩展示核对待设备连接后完成，跟踪于 R-029。 |
| 头像裁剪 | `imageCrop`+旧七牛模块/本地路径 | Photo Picker+裁剪+安全上传 | VERIFIED | 系统Photo Picker无需存储权限；原生圆形预览支持平移/缩放，客户端生成512x512 JPEG并由后端再次验证、重编码和持久化；平板真实回读及强停恢复通过 |
| 城市选择 | `UIActionSelector` | 原生分级选择器 | VERIFIED | Widget三级JSON原样复用且哈希一致；原生三列联动、初值定位、错误重试、横竖屏和真实保存通过；不申请位置权限 |
| 七牛上传 | 客户端含密钥 | 不再使用；改为Java后端会话上传 | VERIFIED | P4.1头像、P7.2c-b声调训练及P7.4b客户端候选均使用Java后端受控上传，客户端不含旧七牛Secret，并由三变体APK门禁持续审计。P7.4b公网与绑定缺口继续由`tasks/current.md`独立跟踪，不恢复七牛。 |

新增功能前先在本表登记；删除旧功能需要产品决策记录。

当前明确不迁移：真实短信发送、短信登录/找回密码、微信登录、微信/支付宝真实支付、推送、在线升级和应用商店发布。客户端只复用既有公网 HTTPS 入口，不建设第二套公网服务。用户注册只使用Java后端非生产固定码验证；课程购买只使用Java后端免费发课，两者都不等同于供应商正式能力。

## YonStudio插件替换矩阵

2026-07-12直接解析版本码17的旧云编译APK `assets/uzmap/module.json`，确认实际打包19个模块；APK SHA-256为 `4860AEF28E02C36D331B48D1C867AC927B647EABE6DF32B9F8AA5F85FC4D1209`。模块存在只证明被打包，不证明当前业务仍需其全部能力。

| APK模块 | Widget使用事实 | 当前原生处理 | 是否需要当前范围实现 |
|---|---|---|---|
| `qiniuUpfile` | 头像和部分训练直传 | 改为后端代理或短期凭证，禁止客户端Secret | 头像已由后端本地媒体代理替代；P7训练上传仍待实现 |
| `UIActionSelector` | 生日/地域选择 | 原生三列分级选择器 | 是，已VERIFIED |
| `imageCrop` | 头像裁剪 | Photo Picker加原生平移/缩放裁剪 | 是，P4.1已VERIFIED |
| `audioStreamer` | 训练、评估和康复播放 | Media3、音频焦点和受控缓存 | 是，P5.3/P5.4b1已实现，P5.4b2待外部场景 |
| `aliPayPlus` | 当前源码无调用 | 不迁移 | 否，支付已排除 |
| `dialogBox` | 训练/评估提示框 | Compose对话框 | 是，按P7页面逐切片实现，不引入插件 |
| `smsVerification` | 短信登录、注册、找回和资料修改 | 不迁移；注册改用Java后端固定开发码 | 否，不引入短信SDK、权限或供应商凭据 |
| `wxPayPlus` | 课程支付页 | 不迁移 | 否，支付已排除 |
| `mam` | 在线检查/下载/安装更新 | 不迁移 | 否，在线升级和渠道发布已排除 |
| `ajpush` | 启动初始化和推送事件 | 不迁移 | 否，推送已排除 |
| `ajpusheas` | `ajpush`伴生生命周期模块 | 随推送一起排除 | 否 |
| `wxPlus` | 微信登录 | 不迁移 | 否，微信已排除 |
| `NVTabBar` | 流畅度评估页签 | Compose页签/分段控件 | 是，P7.4按页面行为实现 |
| `MNPopups` | 当前源码无调用 | 不迁移 | 否，无使用证据 |
| `mediaCollector` | 当前源码无模块调用 | 头像需要时使用系统Photo Picker/相机Intent | 否；P4.1只迁移已证实的头像结果 |
| `fs` | 模型、录音和临时文件 | 应用私有存储与受控文件仓库 | 是，P5已建立，P6/P7继续复用 |
| `libdetecttone` | 静音、音高、音长、音强和声调 | NDK r28纯C++加窄JNI | 是，P6.1-P6.5已VERIFIED |
| `hcopyCustom` | PLP特征生成 | 纯Kotlin本地可维护实现 | 是，P6.3/P6.5已VERIFIED |
| `audioRecorder` | PCM录音及元音康复转码 | AudioRecord；必要转码由P7.5契约决定 | 是，P5平台及P5.4b1已实现；P5.4b2/P7.5继续 |

源码中 `downloadManager`、`ipAddress`、`phoneInfo`、`UIBarChart` 只出现在注释，旧APK模块清单也没有登记，不能列为迁移需求。APICloud窗口、网络、文件、日期选择、图片选择等运行时API按Navigation Compose、Retrofit、应用私有存储和Android系统契约迁移，不复刻APICloud容器。
