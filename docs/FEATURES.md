# 功能等价矩阵

证据至少包含自动化测试、截图/录屏、接口记录或黄金样本之一。没有证据不得标记 `VERIFIED`。

| 领域 | Widget基线 | 原生目标 | 状态 | 证据/备注 |
|---|---|---|---|---|
| 启动 | onboarding -> login | 原生启动与会话分流 | VERIFIED | 无会话进入登录；有密文会话先经真实 `GET /user/{id}` 校验再进入主壳；进程强停恢复已通过 |
| 登录 | 密码/短信/微信 | 仅账号密码认证与会话 | VERIFIED | 表单契约、校验、错误映射、5秒超时、离线、单次5xx重试和Compose UI通过；合成账号真实成功登录与HTTP 401错误密码均通过；短信和微信不在当前范围 |
| 主壳 | 训练/康复/课程/资讯/我的 | 自适应主导航 | VERIFIED | Compact底部导航、Medium/Expanded导航轨、平板横竖屏和388dp-1150dp自由窗口动态缩放通过；`evidence/p3/p3.1-phone.png`、`p3.4-tablet-freeform-compact.png` |
| 版本模式 | `child`/儿童版、`elder`/老人版 | 会话用户类型单一状态源驱动 | VERIFIED | 真实合成child账号登录与强停恢复均显示儿童版；旧会话可从受保护用户响应补齐模式；拒绝adult/old等无效值；Widget无可见切换入口，原生不新增切换 |
| 课程 | 列表/详情/购买 | 课程列表与详情 | VERIFIED | 真实child账号加载56门课程、内网封面和详情成功；Compact全屏详情、Medium三列网格、Expanded双栏与选中项恢复通过；只读展示价格，不迁移购买或支付；`evidence/p3/p3.4-phone-compact-course.png`、`p3.4-tablet-course-list-detail.png`、`p3.4-tablet-portrait-course.png` |
| 资讯 | 列表/详情/帮助 | 原生列表-详情 | VERIFIED | 真实 `newsID=0` 资讯、7张内网图、长正文、帮助和二维码通过；Compact全屏详情与Expanded列表-详情双栏通过；`evidence/p3/p3.2b-news-detail.png`、`p3.4-tablet-news-list-detail.png` |
| 个人资料查看 | 查看头像、昵称、病种、性别、生日、地域 | 原生只读资料 | VERIFIED | 真实合成child账号资料GET成功；默认头像原样复用；加载/错误/超时/重试、严格内网头像和只读返回导航有测试；`evidence/p3/p3.3a-profile-home.png`、`p3.3a-profile-detail.png` |
| 个人资料编辑 | 头像、昵称、病种、性别、生日、地域修改 | 原生资料编辑 | BLOCKED | P4.2a昵称/性别/病种与P4.2b生日/地域均通过真实内网更新、回读、幂等和恢复验收，证据见 `evidence/p4/`；仅P4.1头像因缺安全上传端点保持BLOCKED |
| 学习记录 | 列表与训练入口 | 原生只读记录 | VERIFIED | 真实合成账号 `POST /user/trainingHistory` 返回200空数组并显示“没有记录项”；成功/空/错/超时/重试和字段映射有测试；记录不进入P7训练；`evidence/p3/p3.3b-learning-empty.png` |
| 评估记录 | 列表与结果 | 原生只读记录 | VERIFIED | 真实合成账号固定模板4返回400 `err_empty_eval_result`并精确映射“没有记录项”；其他400不吞掉，成功字段、分数、旋转恢复有测试；结果图表留P7；`evidence/p3/p3.3b-evaluation-empty.png` |
| 设置 | 网络/推送/缓存/升级/关于/退出应用 | 仅Wi-Fi联网、缓存、关于和登录退出 | VERIFIED | Wi-Fi偏好持久化并在非Wi-Fi时于发包前阻断；真实缓存目录统计/确认/清理和Widget品牌关于页通过；P2.2登录退出已通过；不迁移推送、在线升级或“退出应用” |
| 密码修改 | 短信验证码后调用 `forgetPassword` | 当前不提供 | VERIFIED | Widget没有当前密码换新密码契约；短信已由ADR-017排除，不复制依赖短信供应商的重置页 |
| 音频播放 | `audioStreamer` | Media3/音频焦点 | IN_PROGRESS | P5.3平台实现及P5.4a Android 12模拟器通过：本地PCM/WAV、内网MP3/WAV、暂停/继续/seek/停止、焦点中断、退后台暂停、64 MiB远端缓存、离线复播和清缓存均有证据；P5.4b仍需目标真机输出、耳机、锁屏和来电验收 |
| PCM录音 | `audioRecorder` | AudioRecord | IN_PROGRESS | API35和P5.4a Android 12模拟器均生成10秒/320000字节PCM；P5.4b仍需Android 12/当前版本真机验证真实麦克风、文件内容与硬件中断 |
| 静音检测 | `libdetecttone.isSilence` | NDK实现 | NOT_STARTED | P6.1纯C++核心单一样本已等价；等待P6.2 JNI和P6.5完整矩阵 |
| 音高 | `ShowVoicePitch` | NDK实现 | NOT_STARTED | P6.1纯C++核心单一样本已等价；等待P6.2 JNI和P6.5完整矩阵 |
| 音长 | `ShowToneDuration` | NDK实现 | NOT_STARTED | P6.1纯C++核心单一样本已等价；等待P6.2 JNI和P6.5完整矩阵 |
| 音强 | `ShowVoiceStrength` | NDK实现 | NOT_STARTED | P6.1按旧ARM64发布二进制恢复最大窗能量算法并单样本等价；等待P6.2/P6.5 |
| 声调 | `ShowTone` | NDK+模型 | NOT_STARTED | P6.1纯C++核心和模型单样本已等价；等待P6.2 JNI和P6.5四声矩阵 |
| PLP | `hcopyCustom` | 本地重写PLP生成 | NOT_STARTED | P6.5与旧Loader黄金对比 |
| 训练模板 | 动态 `stageEnName` | 显式模板注册表 | NOT_STARTED | 逐模板验收 |
| 评估模板 | 动态模板 | 显式模板注册表 | NOT_STARTED | 逐模板验收 |
| 元音康复 | a/o/e/i/u/v | 原生媒体+录音+AI结果 | NOT_STARTED | 旧流程调用 `covertToMp3` 却写入 `.wav` 路径；P7.5先冻结AI上传格式，再实现必要转码、等待态与失败恢复 |
| 头像裁剪 | `imageCrop`+旧七牛模块/本地路径 | Photo Picker+裁剪+安全上传 | BLOCKED | Java后端无上传代理或短期token，只接受最终URL；禁止复制旧Secret或把本地路径写入服务端 |
| 城市选择 | `UIActionSelector` | 原生分级选择器 | VERIFIED | Widget三级JSON原样复用且哈希一致；原生三列联动、初值定位、错误重试、横竖屏和真实保存通过；不申请位置权限 |
| 七牛上传 | 客户端含密钥 | 后端短期token | BLOCKED | 远程后端无短期token端点，暴露密钥尚未轮换 |

新增功能前先在本表登记；删除旧功能需要产品决策记录。

当前明确不迁移：短信登录/注册/找回密码、微信登录、课程购买与支付、推送、在线升级、公网访问和应用商店发布。它们不参与当前完成状态；只有用户明确变更范围后，才能重新加入本表和路线图。

## YonStudio插件替换矩阵

2026-07-12直接解析版本码17的旧云编译APK `assets/uzmap/module.json`，确认实际打包19个模块；APK SHA-256为 `4860AEF28E02C36D331B48D1C867AC927B647EABE6DF32B9F8AA5F85FC4D1209`。模块存在只证明被打包，不证明当前业务仍需其全部能力。

| APK模块 | Widget使用事实 | 当前原生处理 | 是否需要当前范围实现 |
|---|---|---|---|
| `qiniuUpfile` | 头像和部分训练直传 | 改为后端代理或短期凭证，禁止客户端Secret | 条件：P4.1/P7安全上传，当前BLOCKED |
| `UIActionSelector` | 生日/地域选择 | 原生三列分级选择器 | 是，已VERIFIED |
| `imageCrop` | 头像裁剪 | Photo Picker/系统拍摄入口加原生裁剪 | 条件：随P4.1安全上传恢复 |
| `audioStreamer` | 训练、评估和康复播放 | Media3、音频焦点和受控缓存 | 是，P5.3已实现，P5.4b待真机 |
| `aliPayPlus` | 当前源码无调用 | 不迁移 | 否，支付已排除 |
| `dialogBox` | 训练/评估提示框 | Compose对话框 | 是，按P7页面逐切片实现，不引入插件 |
| `smsVerification` | 短信登录、注册、找回和资料修改 | 不迁移 | 否，短信已排除 |
| `wxPayPlus` | 课程支付页 | 不迁移 | 否，支付已排除 |
| `mam` | 在线检查/下载/安装更新 | 不迁移 | 否，在线升级和渠道发布已排除 |
| `ajpush` | 启动初始化和推送事件 | 不迁移 | 否，推送已排除 |
| `ajpusheas` | `ajpush`伴生生命周期模块 | 随推送一起排除 | 否 |
| `wxPlus` | 微信登录 | 不迁移 | 否，微信已排除 |
| `NVTabBar` | 流畅度评估页签 | Compose页签/分段控件 | 是，P7.4按页面行为实现 |
| `MNPopups` | 当前源码无调用 | 不迁移 | 否，无使用证据 |
| `mediaCollector` | 当前源码无模块调用 | 头像需要时使用系统Photo Picker/相机Intent | 否；P4.1只迁移已证实的头像结果 |
| `fs` | 模型、录音和临时文件 | 应用私有存储与受控文件仓库 | 是，P5已建立，P6/P7继续复用 |
| `libdetecttone` | 静音、音高、音长、音强和声调 | NDK r28纯C++加窄JNI | 是，P6.1已VERIFIED，P6.2/P6.5继续 |
| `hcopyCustom` | PLP特征生成 | 本地可维护源码重写 | 是，P6.3/P6.5 |
| `audioRecorder` | PCM录音及元音康复转码 | AudioRecord；必要转码由P7.5契约决定 | 是，P5平台已实现；P5.4b/P7.5继续 |

源码中 `downloadManager`、`ipAddress`、`phoneInfo`、`UIBarChart` 只出现在注释，旧APK模块清单也没有登记，不能列为迁移需求。APICloud窗口、网络、文件、日期选择、图片选择等运行时API按Navigation Compose、Retrofit、应用私有存储和Android系统契约迁移，不复刻APICloud容器。
