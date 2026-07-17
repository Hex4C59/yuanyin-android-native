# 迁移进度

最后更新：2026-07-17

## 当前状态

- 当前阶段：P0-P4与P6已关闭；P1.9公网HTTPS补充节点已关闭。P5外部音频场景按用户决定延期，P7.2c-b安全训练上传已关闭，P7.3h发音训练、P7.3i音节发音训练、P7.3j声调训练和P7.3k词语学习的软件、真实后端和华为Android 12平板子切片已关闭；P7.4a真实目录和老人认知题浏览已关闭，P7.4a1儿童评估信息层级纠偏已关闭。
- 当前任务：P7.4b六类发音评估客户端执行候选已补齐，但端到端节点保持`BLOCKED`。六个独立入口现在加载唯一真实阶段和题目后直接进入录音执行页，不再展示同名中间页；声强/音长/音高已纠正为旧Widget真实使用的主图，不再误显历史`pictures`，执行页完成宽屏紧凑两栏和窄屏纵向适配。Java后端安全实现已部署，但正式HTTPS入口仍拒绝有效PCM multipart，Clear/Fluency状态映射和孤儿清理绑定也未达到冻结契约。P7.4c当前评估结果依赖真实P7.4b记录，顺延实施。P3.16因Java后端缺少`userType`写入契约保持`BLOCKED`，P7.3g真实完成记录副作用核验延后收尾。
- 总体状态：`IN_PROGRESS`。
- Android工程：P1工程底座与历史SpeakNow启动图标均已完成；P2认证/会话/注册/安全记住密码、P3主壳与课程浏览、P4资料编辑、设置与课程免费购买均已完成；P7.3a/P7.3b两个非录音听觉模板已完成；P7.3c气息训练具备真实音量触发，P7.3d音长训练具备5秒录音与Native音长反馈，P7.3g音高控制具备领读/标准音、10秒录音与Native音高反馈；P7.3h发音训练和P7.3i音节发音训练均具备手动带声指导视频、四页独立录音、静音门禁、本地WAV回放和空语音完成；P7.3j声调训练具备四页领读/标准音、Native判断、反馈动画及安全PCM+PLP上传；P7.3k词语学习具备两套真实四题数据、手动标准词语音、逐题10秒录音、静音门禁、本地WAV回放和空语音完成；训练入口现已提供系统评估，六类发音入口直接进入真实题目执行页并支持标准音、录音、P6分析、上传重试与清理，老人账号另有3套共71题认知浏览、同域音频/图片和绘图；康复占位已替换为原生六元音示范、当前3秒录音和AI轨迹页面，共享视频控制条已精简为时间、居中播放/暂停和设置。
- 当前阻塞：P7.4b后端提交`688887e`已打包并由新Java进程运行，但公网`evaluation/uploadVoice`对有效非空PCM multipart仍由Nginx返回HTML 403，未到达Java；探针创建的评估轮次已按合成用户精确回滚，上传和评估记录均为0。部署`Clear_Eval`/`Fluency_Eval`状态与Widget真实`1`不符，孤儿清理也未绑定`partID + turn`，因此当前客户端执行候选不能完成真实提交或标记`VERIFIED`。P3.16真实联调确认课程/评估接口要求请求模式与账号`user.userType`一致，但现有`POST /user/{id}`不接受并静默忽略`userType`，客户端无法独立完成模式切换；需Java后端增加会话归属、`child`/`elder`白名单和持久化契约。P5.4b2a2的人工听感、耳机路由和真实来电由用户延期；P5.4b2b仍缺Android 12/API 31手机及相同场景。两项不阻塞后续实现，但继续阻止P5退出及P7录放模板标记`VERIFIED`和P8交付。P7.3g真实完成副作用/回滚尚未执行。

## 已完成

| 日期 | 任务 | 结果 | 证据 |
|---|---|---|---|
| 2026-07-11 | P0.1 | 创建原生迁移目录与 `docs/` | 工程目录 |
| 2026-07-11 | P0.1 | 建立章程、架构、路线图、矩阵、门禁、风险和决策文档 | `docs/*.md` |
| 2026-07-11 | P0.2部分 | 确认Widget为APICloud `mx-app`，包名 `com.yuanyin.children` | Widget `.yonstudio/.project` |
| 2026-07-11 | P0.2部分 | 归档 `libdetecttone`与 `hcopyCustom`资料 | Widget `native-migration/legacy-audio-modules` |
| 2026-07-11 | 调研 | 核对架构、自适应、目标API、16 KB、权限和签名官方要求 | `docs/reference/sources.md` |
| 2026-07-11 | P0.6部分 | 核验华为 `MRO-W00`平板：Android 12/API 31、ARM64、2800x1840 | `docs/reference/development-environment.md` |
| 2026-07-11 | P1前置环境 | 在 D 盘安装SDK、API 35/36、模拟器、NDK 28.2和CMake，并创建三个AVD | `docs/reference/development-environment.md` |
| 2026-07-11 | P1.6前置验证 | 启动API 35的16 KB模拟器并确认 `PAGE_SIZE=16384` | `docs/reference/development-environment.md` |
| 2026-07-11 | P0.1 | 固化 Codex 任务契约、权限边界、验证和完成报告规则 | `AGENTS.md` |
| 2026-07-11 | P0.1 | 收敛文档职责，顶层文档由 14 份降至 8 份并建立扩展规则 | `docs/README.md` |
| 2026-07-11 | P0.1 | 初始化 Git 仓库并将默认分支设为 `main` | `.git/` |
| 2026-07-11 | P0.2 | 生成120页面、27脚本、20动态模板、模块、权限和导航机器快照 | `evidence/p0/widget-inventory.json` |
| 2026-07-11 | P0.3部分 | 从远程权威文档生成57接口脱敏契约快照 | `evidence/p0/backend-contract.json` |
| 2026-07-11 | P0.3阻塞 | 内网健康检查UP，但公网健康地址返回HTTP 200加403 HTML | `docs/reference/p0-baseline.md` |
| 2026-07-11 | P0.4部分 | 采集旧APK版本、签名证书、五次启动和内存基线 | `docs/reference/p0-baseline.md` |
| 2026-07-11 | P0.5部分 | 用归档ARM64旧模块重复生成一致算法值、WAV和PLP哈希 | `tools/p0/LegacyAudioProbe.java`、`docs/reference/p0-baseline.md` |
| 2026-07-11 | P0.6部分 | 决定最低Android 12/API 31和发布ABI arm64-v8a | `docs/DECISIONS.md#已决定` |
| 2026-07-11 | P0.6阻塞 | 已安装APK证书可识别，但指定目录未找到匹配私钥容器 | `docs/reference/p0-baseline.md` |
| 2026-07-11 | P0.7阻塞 | 确认Widget历史含第三方Secret，后端无短期上传token端点 | `docs/reference/p0-baseline.md` |
| 2026-07-12 | P0.3 | 确认Widget实际使用 `10.10.16.135:5000/lansys`，Nginx和Java健康检查均UP | `docs/reference/p0-baseline.md` |
| 2026-07-12 | P0.4 | 经用户授权使用真机保存账号完成登录和五个主入口采集 | `evidence/private/p0-2026-07-12/`（Git忽略） |
| 2026-07-12 | P0阶段 | 将语音最终等价移至P6、签名/渠道/供应商治理移至P8，P0达到开工条件 | `docs/ROADMAP.md`、`docs/DECISIONS.md` |
| 2026-07-12 | P1.1 | 创建单模块Kotlin/Compose工程、版本目录、Gradle 8.13 Wrapper、单测和本地 `verifyLocal` 门禁 | `app/`、`gradle/`、`tools/gradle/Invoke-LocalBuild.ps1` |
| 2026-07-12 | P1.2 | 建立Debug/Staging/Release三变体、内网BuildConfig注入和精确明文网络例外 | `app/build.gradle.kts`、`app/src/main/res/xml/network_security_config.xml` |
| 2026-07-12 | P1.3 | 建立Material 3主题、设计令牌、五入口Navigation Suite自适应壳及手机/平板证据 | `app/src/main/java/com/yuanyin/children/ui/`、`evidence/p1/` |
| 2026-07-12 | P1.4 | 建立Retrofit/OkHttp/serialization网络基础、JSESSIONID Cookie、错误映射和安全日志测试 | `app/src/main/java/com/yuanyin/children/core/`、`app/src/test/java/com/yuanyin/children/core/` |
| 2026-07-12 | P1.5 | 建立ktlint/Lint/三变体测试/Compose模拟器测试/依赖校验/可复现构建门禁，并复用当前Widget启动图标 | `qualityGate`、`verifyDevice`、`gradle/verification-metadata.xml`、`evidence/p1/p1.5-emulator.png` |
| 2026-07-12 | P1.6 | 固定64位ABI并建立SDK/ABI/16 KB APK与显式设备验证任务；4 KB和16 KB模拟器安装启动通过 | `verifyAndroidCompatibility`、`verifyDeviceCompatibility`、`tools/android/` |
| 2026-07-13 | P1.7 | 从平板旧正式APK回迁四密度SpeakNow传统图标，锁定来源/哈希/打包像素并验证平板、Pixel圆形遮罩和Android 15启动页 | `verifyLauncherIcons`、`tools/android/Test-LauncherIcons.ps1`、`evidence/p1/p1.7-*.png` |
| 2026-07-13 | P1.8 | 建立L0-L3分层验证、Debug快速内循环和功能候选门禁，减少低风险改动的重复全量构建、设备与文档成本 | `quickCheck`两次约1.6-1.7秒、`debugGate`约2.3秒、`qualityGate`约19.2秒；ADR-062、`docs/guides/development-loop.md` |
| 2026-07-12 | P2.1 | 实现Widget风格账号密码登录、`passSignIn`表单契约、校验状态流和认证后主壳分流；合成账号真实内网登录通过 | `app/src/main/java/com/yuanyin/children/auth/`、`evidence/p2/`、`evidence/private/p2-generated-account/`（Git忽略） |
| 2026-07-12 | P2.2 | 实现Keystore会话密文、启动校验、过期清理、并发一致性与真实后端退出；进程恢复和退出重启通过 | `app/src/main/java/com/yuanyin/children/auth/session/`、`evidence/p2/p2.2-logout.png` |
| 2026-07-12 | P2.3 | 完成HTTP 401凭据失败、5秒超时、离线、未知响应、单次5xx重试和手工重试验收 | `AuthRepositoryTest`、`NetworkModuleTest`、`LoginViewModelTest`、`YuanyinAppTest` |
| 2026-07-12 | P3.1 | 实现child/elder会话模式单一状态源、Widget蓝色模式标题和五入口最终主壳；真实child账号恢复与横竖屏通过 | `UserModeTest`、`SessionManagerTest`、`YuanyinAppTest`、`evidence/p3/` |
| 2026-07-12 | P3.2a | 实现真实课程列表、内网封面、只读价格/专题数、课程详情和类型安全返回导航；移除购买与支付交互 | `CourseRepositoryTest`、`CourseViewModelTest`、`NetworkModuleTest`、`YuanyinAppTest`、`evidence/p3/` |
| 2026-07-12 | P3.2b | 实现真实资讯列表、非负资讯ID、结构化7图详情、帮助和Widget二维码复用 | `NewsRepositoryTest`、`NewsViewModelTest`、`NetworkModuleTest`、`YuanyinAppTest`、`evidence/p3/` |
| 2026-07-12 | P3.3a | 实现真实个人中心、Widget默认头像和只读资料详情；用虚构资料补齐合成测试账号 | `ProfileRepositoryTest`、`ProfileViewModelTest`、`YuanyinAppTest`、`evidence/p3/` |
| 2026-07-12 | P3.3b | 实现学习记录和固定模板4评估记录只读列表，精确统一两种后端空态 | `HistoryRepositoryTest`、`HistoryViewModelTest`、`YuanyinAppTest`、`evidence/p3/` |
| 2026-07-12 | P3.4 | 实现课程/资讯Expanded双栏，验证Compact、Medium、Expanded、旋转和自由窗口缩放 | 双设备各19项仪器测试、`qualityGate`、`evidence/p3/` |
| 2026-07-13 | P3.5 | 将宽窗口导航轨五入口固定组锚定底部，Compact保留底部栏；完成平板旋转、388dp-1150dp、交互与无障碍回归 | 华为平板50项仪器测试、4种窗口专用测试、`qualityGate`、`evidence/p3/p3.5-navigation-tablet.png` |
| 2026-07-13 | P3.6 | 课程/资讯宽屏首次全宽列表，选择后分栏并支持替换/关闭；消除自动首项与重复请求，刷新和保存选择安全处理 | 华为平板53项仪器测试、4种窗口专测、三变体各154项JVM、`qualityGate`、`evidence/p3/p3.6-*.png` |
| 2026-07-13 | P3.7 | 兼容历史空资料和外部头像安全降级，保留严格结果/用户ID验证及现有补全入口 | Repository契约、真实Java后端可逆历史形态夹具、华为平板补全与全新登录GET回读、54项常规仪器测试、`qualityGate`、`evidence/p3/p3.7-*.png` |
| 2026-07-13 | P3.8 | 按产品确认将五入口在全部窗口固定到底部，内容区继续按窗口单栏/双栏自适应 | 华为平板横竖屏与388dp/1150dp四种窗口、54项仪器测试、三变体各155项JVM、`qualityGate`、`evidence/p3/p3.8-navigation-bottom-tablet.png` |
| 2026-07-13 | P3.9 | 训练目录首次全宽课程列表，点击后才显示紧凑主从阶段并可返回 | 华为物理横屏、57项仪器测试、私有只读真实链路、三变体各155项JVM、`qualityGate`、`evidence/p3/p3.9-training-*.png` |
| 2026-07-13 | P3.10 | 训练目录选择课程后隐藏课程列表，以全宽显示课程阶段并保留返回入口 | 华为物理横屏、目标UI 7项、私有只读真实链路1项、完整仪器回归0失败、`qualityGate`、`evidence/p3/p3.10-training-content-tablet.png` |
| 2026-07-13 | P3.11 | 将个人中心改为全尺寸账户仪表盘：窄窗口纵向排列，Expanded使用资料侧栏与2×2入口 | 华为平板68项仪器测试、华为/Galaxy真实只读页面各1项、`qualityGate`、`evidence/p3/p3.11-profile-*.png` |
| 2026-07-14 | P3.12/P3.13 | 统一共享顶部栏、资讯全宽详情、五入口内容空间和所有已实现页面的横竖屏约束，关闭P3 | 华为竖向23项、横向14项独立仪器方法，`debugGate`、`qualityGate`、三变体/ABI/16 KB门禁，`evidence/p3/p3.12-news-list-tablet.png`、`evidence/p3/p3.13-final-*.png` |
| 2026-07-14 | P3.14 | 课程选择后隐藏课程列表并以完整内容宽度显示详情，关闭后恢复全宽列表 | 华为平板3项定向仪器测试、`quickCheck`、`debugGate`、显式覆盖安装与真实页面，`evidence/p3/p3.14-course-detail-tablet.png` |
| 2026-07-14 | P3.15 | 将五入口底栏限定为顶层导航，训练课程阶段与具体题目隐藏底栏，返回课程列表后恢复 | 先失败后通过的主壳契约、华为平板主壳45项与训练页面12项、真实只读课程/题目、`debugGate`99任务、`qualityGate`175任务；`evidence/p3/p3.15-training-*-no-nav-tablet.png` |
| 2026-07-12 | P4.2a | 实现昵称、性别和言语障碍类型修改，写后回读并恢复合成资料基线 | 三变体各73项单测、21项仪器测试、真实内网验收、`evidence/p4/` |
| 2026-07-12 | P4.2b | 实现生日和三级地域修改，原样复用Widget地区JSON并恢复合成资料基线 | 三变体各76项单测、22项仪器测试、横竖屏、真实内网验收、`evidence/p4/` |
| 2026-07-12 | P4.3 | 实现仅Wi-Fi网络策略、缓存统计/确认/清理和Widget品牌关于页，移除范围外设置 | 三变体各80项单测、25项仪器测试、`qualityGate`、`evidence/p4/` |
| 2026-07-14 | P4.4 | 恢复课程单选/全选/批量与详情免费购买，严格排除真实支付 | 三变体各193项单测、7项定向/真实仪器测试、可逆真实订单、`qualityGate`、`evidence/p4/p4.4-*` |
| 2026-07-12 | P4.1 | 增加Java后端安全头像上传，原生实现系统选图、裁剪、上传和回显 | 后端提交`8402417`及335项测试；Android三变体各115项单测、华为平板33项仪器测试、真实上传/回读/强停恢复、`evidence/p4/` |
| 2026-07-12 | P5.1 | 定义显式PCM格式、录音、播放和临时音频文件契约，固定训练录音格式与状态错误边界 | `AudioContractsTest` 9项、Debug共89项单测、`docs/guides/native-audio.md`、ADR-036 |
| 2026-07-12 | P5.2 | 实现AudioRecord录音、运行时权限、并发/中断状态机、可见生命周期边界和应用私有音频文件存储 | 三变体各97项单测、手机模拟器27项仪器测试、10秒/320000字节实际录音、`evidence/p5/p5.2-recording-complete.png` |
| 2026-07-12 | P5.3 | 实现Media3本地/内网播放、PCM临时WAV封装、焦点与可见生命周期、远端缓存和设置清缓存联动 | 三变体各107项单测、手机模拟器29项仪器测试、真实内网首次/离线/清除重建播放、`evidence/p5/p5.3-playback-paused.png` |
| 2026-07-12 | P5.4a | 在Android 12/API31模拟器完成最低系统安装、录放字节格式和清理兼容验收 | 设备兼容脚本、29项仪器测试、320000字节PCM、320044字节临时WAV；真实硬件不在本切片范围 |
| 2026-07-12 | P5.4b1 | 在华为Android 12/API31 ARM64平板完成基础真机录放、后台清理与JNI验收 | 设备兼容检查、33项仪器测试；3.1秒录音99200字节、播放完成、退后台删除进行中文件、清缓存后目录为空 |
| 2026-07-13 | P5.4b2a1 | 在Galaxy S23 Android 16当前版本手机完成基础兼容、真实录放状态和锁屏中断清理 | `Test-DeviceCompatibility.ps1`、10秒/320000字节PCM、播放完成、锁屏半成品2→1、完整仪器回归0失败、`evidence/p5/p5.4b2a-*` |
| 2026-07-12 | P6.1 | 迁移 `libdetecttone` 纯C++核心，以旧ARM64发布行为修正音强版本漂移，完成双ABI/16 KB ELF构建和单样本五项等价 | `app/src/main/cpp/`、`tools/audio/Invoke-NativeAudioCoreProbe.ps1`、ADR-038 |
| 2026-07-12 | P6.2 | 建立五项动态注册JNI窄接口、结构化Kotlin网关、串行化、模型哈希提取和受控错误清理；4 KB/16 KB模拟器真实调用通过 | `core/audio/analysis/`、`NativeVoiceAnalyzerInstrumentedTest`、ADR-039 |
| 2026-07-12 | P6.3 | 以纯Kotlin重写固定HTK兼容PLP编码器，建立旧ARM64逐帧黄金门禁和私有输出生命周期 | 三变体各117项JVM测试、平板34项仪器测试、16 KB模拟器3项PLP/JNI测试；830x14 RMSE 6.36e-5、最大偏差6.21e-4 |
| 2026-07-12 | P6.4 | 建立最终APK完整原生库白名单、ELF64机器/依赖/0x4000对齐门禁并关闭双ABI运行证据 | `verifyNativeLibraries`纳入qualityGate；三变体共15个ABI库条目通过，ARM64平板Native探针与x86_64/16 KB JNI通过 |
| 2026-07-12 | P6.5 | 建立21个确定性非用户正常样本和5类异常输入完整矩阵，冻结旧ARM64五项结果/PLP并关闭P6 | 21个旧Loader结果与PLP；最坏RMSE 1.095e-4、最大偏差4.084e-4；双设备各36项仪器测试、`qualityGate`通过 |
| 2026-07-12 | P7.1 | 建立19项后端阶段显式类型注册表，拒绝未知值、历史无实现值和本地汇总路由 | Widget 11项训练目录、真实后端8项评估值、远程权威文档交叉核验；三变体注册表测试与`qualityGate`通过 |
| 2026-07-12 | P7.2a | 迁移已购训练课程、阶段目录、旧资源标记和类型化模板映射，提供完整加载/空/错状态及自适应页面 | 真实合成child账号返回success空课程；三变体各129项JVM测试、平板2项训练UI测试、`qualityGate`通过 |
| 2026-07-12 | P2.4 | 恢复Widget登录/注册页面，使用Java后端固定开发码123456真实创建账号并自动密码登录 | 真实合成child注册、登录、资料/头像补全与回读；三变体各137项JVM测试、平板26项主UI测试、`qualityGate`通过；`evidence/p2/p2.4-registration-tablet.png` |
| 2026-07-12 | P2.5 | 恢复记住密码入口，以独立Keystore AES-GCM密文替代Widget普通存储明文 | 三变体各141项JVM测试、平板28项仪器测试、偏好无明文、跨实例恢复与篡改清理、`qualityGate`通过；`evidence/p2/p2.5-remember-password-tablet.png` |
| 2026-07-12 | P7.2b | 迁移11训练模板单题契约、结构化题型、内网媒体、公共翻页/重试/返回恢复和非录音浏览UI | 三变体各145项JVM测试、平板44项常规仪器测试及1项私有真实链路、`qualityGate`通过；`evidence/p7/p7.2b-real-flow-tablet.png` |
| 2026-07-12 | P7.3a | 迁移听觉分辨的单项/顺序示范音、首学帮助及旧兼容完成记录 | 三变体各150项JVM测试、华为平板45项常规仪器测试通过（另1项私有真实用例常规运行跳过）、私有真实内网播放/完成链路和数据库副作用核验/回滚通过；`evidence/p7/p7.3a-real-auditory-tablet.png` |
| 2026-07-14 | P7.3a宽屏布局修正 | 题目页全宽、真实选项卡按可用宽高放大并对称居中，听觉底栏移除重复题号 | 宽屏几何与两项听觉交互仪器测试、华为真实只读第二题、`debugGate`、`evidence/p7/p7.3a-auditory-expanded-tablet.png` |
| 2026-07-12 | P7.3b | 迁移听觉辨识题干解锁、对错反馈、答错重播、成功视频及旧兼容完成记录 | 三变体各153项JVM测试、华为平板47项常规仪器测试通过（2项私有真实用例常规运行跳过）、私有真实四题链路等待Media3首帧并完成，数据库副作用核验/回滚通过；`evidence/p7/p7.3b-real-identification-tablet.png` |
| 2026-07-14 | P7.3b图片发音纠偏 | 点击三张图片分别播放对应发音，移除“真棒/继续努力”等反馈音和答错自动重播，保留答对视频 | Repository/ViewModel定向JVM测试、华为平板定向Compose测试、`qualityGate`175任务；ADR-073 |
| 2026-07-14 | P7.3b结果反馈补全 | 图片发音自然结束后串行播放正确/错误反馈音，播放链完成前禁止重复选择；不恢复答错题干重播 | ViewModel顺序契约JVM测试、华为平板定向Compose测试、`qualityGate`175任务；ADR-074 |
| 2026-07-13 | P7.5a | 冻结六元音参考媒体、RIFF WAV、JSESSIONID multipart、180秒AI与内网结果契约 | 远程文档/源码/测试、六参考MP4 HTTP/codec/hash、真实`a`元音48.3秒成功及三类错误探针；`evidence/p7/p7.5a-rehab-contract.json` |
| 2026-07-13 | P7.5b | 替换康复占位并关闭首元音示范、5秒录音、RIFF WAV、受控上传/重试/清理和轨迹播放软件链路 | WAV/仓库/ViewModel/网络测试，180秒客户端断言，华为参考视频首帧及73项常规仪器0失败；`qualityGate`、`evidence/p7/p7.5b-rehab-tablet.png` |
| 2026-07-13 | P7.5c部分 | 扩展六元音顺序门禁、完成/回看/重录状态和Expanded双栏/Compact纵向布局 | 华为双栏与Galaxy 388dp纵向目标测试、权限/中断/失败状态测试；`evidence/p7/p7.5c-rehab-*.png` |
| 2026-07-14 | P7.5c真实AI切片 | 关闭双真机真实麦克风到单次AI轨迹回显、录音中离页零上传及上传中离页取消/清理 | 华为Android 12平板与Galaxy Android 16手机；`RealRehabFlowInstrumentedTest`；`evidence/p7/p7.5c-real-a-*.png`；180秒真实超时与ADR-056门禁仍开放 |
| 2026-07-14 | P7.5c标准示范播放纠偏 | 康复标准示范进入页面保持暂停，用户点击后才播放，完整播放后才解锁录音 | 先失败后通过的真实`PlayerView.isPlaying`契约、华为平板主壳45项、`debugGate`99任务、`qualityGate`175任务；`evidence/p7/p7.5c-rehab-manual-demo-tablet.png`；ADR-076 |
| 2026-07-14 | P7.2c-a/P7.3c可先实施切片 | 完成气息训练提示门禁、真实PCM、逐缓冲区音量触发、动作动画、清理和单次完成记录 | 双设备真实麦克风与可控公开测试音源、真实后端副作用核验/回滚、`evidence/p7/p7.3c-real-breath-*.png`；ADR-056门禁仍开放 |
| 2026-07-14 | P7.2c-a/P7.3c行为纠偏 | 达标自动停录后才显示动画，移除旧版未消费的`repeat_soundurl`误播放 | Repository/ViewModel定向JVM、华为平板Compose状态测试、`qualityGate`175任务；既有双真机阈值证据继续有效 |
| 2026-07-15 | P7.3c启动误触发纠偏 | 增加1.5秒判定准备期，清除启动瞬态后才按既有持续音量窗口自动停录 | 先失败后通过的ViewModel时序契约、华为Android 12真实1秒保护与高电平达标回归、`qualityGate`；ADR-079 |
| 2026-07-14 | P7.3d可先实施切片 | 完成音长训练提示/示范、5秒PCM、受控WAV、本地Native音长、定时树动画、清理和单次完成记录 | 华为Android 12平板横向与Galaxy Android 16手机真实麦克风、真实后端副作用核验/回滚、`evidence/p7/p7.3d-*`；ADR-056门禁仍开放 |
| 2026-07-14 | P7.3d宽屏布局修正 | 移除底栏重复标准音入口和题号，说明与16:9可点击示范图居中对齐 | 先失败后通过的音长几何/语义测试、华为平板训练UI 11项、`debugGate`99任务；`evidence/p7/p7.3d-duration-layout-tablet.png` |
| 2026-07-14 | P7训练页面共享布局审计 | 审计六种已实现训练模板，将气息、音长和两种新呼吸Guided页面统一到居中内容轴并保留真实媒体比例 | 先失败后通过的共享几何契约、华为平板训练UI 11项、`debugGate`99任务；`evidence/p7/p7-training-guided-*-tablet.png` |
| 2026-07-14 | P7.3e可先实施切片 | 只开放elder课程9001，完成真实指导视频、10秒PCM、规范WAV、静音检测、本地回放、清理和空语音完成记录 | 华为Android 12平板与Galaxy Android 16手机真实麦克风；真实后端单次副作用核验/回滚；`evidence/p7/p7.3e-*`；ADR-056门禁仍开放 |
| 2026-07-14 | P7.3f可先实施切片 | 以child course1/stage26完成两页逐页录音、WAV静音检测、本地回放、跨页清理和最终part86空语音记录 | 三变体各187项JVM、华为85项完整仪器、双真机真实两页、真实后端精确副作用/回滚；`evidence/p7/p7.3f-*`；ADR-056门禁仍开放 |
| 2026-07-14 | P7.3g软件与当前平板切片 | 为音高控制接入领读、图片标准音、10秒录音、Native音高、定时动画、清理和空语音完成契约 | 三变体各196项JVM、训练UI 12项、`debugGate`99任务、`qualityGate`175任务、华为真实录音/分析；`evidence/p7/p7.3g-*` |
| 2026-07-15 | P7.3h软件、真实后端与当前平板切片 | 以course101/stage20四页恢复手动带声指导视频、逐页10秒录音、WAV静音检测、本地回放、清理和最终part72空语音记录 | 三变体各202项JVM、发音Compose与华为真实四页仪器、真实后端精确副作用/回滚、`qualityGate`175任务；`evidence/p7/p7.3h-*`；ADR-056门禁仍开放 |
| 2026-07-15 | P7.3i软件、真实后端与当前平板切片 | 以course1/stage6四页恢复手动带声音节指导视频、逐页10秒录音、WAV静音检测、本地回放、清理和最终part15空语音记录 | 三变体各204项JVM、音节Compose与华为真实四页仪器、真实后端精确副作用/回滚、`qualityGate`175任务；`evidence/p7/p7.3i-*`；ADR-056门禁仍开放 |
| 2026-07-15 | P7.3k软件、真实后端与当前平板切片 | 支持两套真实四题词语数据，恢复图片、文字和底栏手动标准音、逐页10秒录音、WAV静音检测、本地回放、清理和末题空语音记录 | 三变体各206项JVM、词语Compose与华为真实course1/stage7四页仪器、真实后端精确副作用/回滚、`qualityGate`175任务；`evidence/p7/p7.3k-*`；ADR-056门禁仍开放 |
| 2026-07-15 | 训练课程阶段页刷新入口移除 | 从共享阶段页顶部移除刷新按钮，所有训练课程同步生效；加载错误态“重试”、返回和阶段交互保持不变 | 先失败后通过的Compact/Expanded语义契约、华为Android 12训练页面15项仪器与真实只读课程页、`debugGate`99任务 |
| 2026-07-15 | 全应用视频全屏播放 | 训练与康复全部视频窗口增加共享全屏/退出入口，复用播放状态、保持比例并隐藏系统栏 | 共享契约、训练与康复消费者回归、华为Android 12真实音节视频、三变体各204项JVM、`qualityGate`175任务；`evidence/p7/shared-video-fullscreen-tablet.png`；ADR-081 |
| 2026-07-15 | P2登录/注册标题布局纠偏 | 将共享认证标题从宽行内左对齐改为窗口中心叠层，注册返回按钮独立锚定左侧且不挤动标题 | 先失败后通过的双页面几何契约、登录/注册定向仪器5项、`debugGate`99任务；`evidence/p2/p2-login-title-centered-tablet.png` |
| 2026-07-15 | L1视觉反馈耗时治理 | 将用户观测到的30分23秒单点视觉任务复盘为墙钟3-8分钟快速路径，限制单项Gradle/设备轮次并把完整收口延后到视觉批次结束 | `AGENTS.md`、`docs/guides/development-loop.md`、`docs/QUALITY.md`；ADR-083待下一批L1实际墙钟验证 |
| 2026-07-16 | P1.9公网HTTPS接入 | 三变体API、媒体和会话统一切换批准HTTPS域名，移除内网明文例外并兼容规范化旧媒体来源 | `qualityGate --rerun-tasks`175项、华为Android 12覆盖安装/会话恢复/动态媒体、共享视频仪器2项；Debug APK SHA-256 `6EC0D572...A83A16AD`；ADR-084、R-014 |
| 2026-07-16 | 康复标准示范Media3兼容 | 六元音MP4无损faststart重封装并保留可恢复原件；客户端仅对该批准公网目录绕过损坏的边缘Range转发 | 六文件公网哈希/ffprobe/完整解码、华为Android 12 Media3 1.10.1六元音`STATE_ENDED`及a元音seek/重播、`qualityGate --rerun-tasks`175项；ADR-085、R-021 |
| 2026-07-16 | P7.4a | 增加训练/系统评估双视图；儿童首页只保留课程评估入口、内层显示六项，迁移真实elder发音目录及MoCA/MMSE/额叶功能量表71题浏览、音频、图片、翻页和绘图 | 10项评估JVM测试、华为Android 12两项评估导航/层级仪器测试、真实child 7模板后端契约与1+6界面层级、真实elder 6模板+3题组公网契约、最终`debugGate`99任务；`evidence/p7/p7.4a-assessment-contract.json`；ADR-087 |
| 2026-07-16 | P7.4a1 | 纠正儿童评估层级：删除课程综合入口及综合/单项标题，同一网格显示六类独立评估和评估结果卡 | 最终`debugGate`109任务、华为Android 12两项定向仪器测试、真实child七卡目录视觉/语义复验；`evidence/p7/p7.4a-assessment-contract.json`；ADR-088 |
| 2026-07-16 | P7.4b客户端候选 | 六类发音评估入口直达唯一真实题目执行页；补齐标准音、录音电平、P6声强/音长/音高分析、嗓音质量PLP、PCM/PLP上传、失败重试与离页清理 | 14项评估JVM测试、直达执行页华为Android 12仪器1项、`qualityGate`175任务；有效PCM公网探针仍为Nginx 403且数据库/媒体零残留，最终APK因平板在覆盖安装时离线而未安装 |
| 2026-07-17 | P7.4b题目媒体与布局纠偏 | 声强/音长/音高忽略旧Widget未消费的历史`pictures`，改用与标准音一致的主图；执行页改为限宽4:3媒体和操作区自适应布局，其他三类有效题图不变 | 先失败后通过的三模板映射测试、评估JVM定向回归、`quickCheck`90任务、华为Android 12覆盖安装及纵横屏真实声强页复验；`man/door`语义节点为0 |

## 下一步（严格顺序）

1. 由Java后端关闭R-003剩余评估上传缺口：为正式HTTPS入口精确放行受控`evaluation/uploadVoice` multipart，修正Clear/Fluency状态映射和孤儿清理`partID + turn`绑定；保持`JSESSIONID`、用户、题目和轮次归属，PCM/PLP内容解析、受控URL、幂等写入及失败清理门禁。
2. 后端部署并通过匿名、跨用户、跨题目、跨轮次、损坏PCM/PLP和记录失败零残留验收后，用现有Android六类执行候选逐项完成真实麦克风、上传、`recordEval`、失败恢复和精确回滚，关闭P7.4b。
3. 完成P7.4c单轮真实结果汇总，再以独立child/elder合成账号执行P7.4d双模式和窗口验收；不得绕过P3.16服务端模式门禁。
4. 补齐P7.3g真实`recordTraining`副作用核验与精确回滚，并在Java后端提供模式写入后恢复P3.16验收。
5. 进入最终延期硬件验收前补齐P7.5c原生180秒真实超时；后续按用户决定恢复P5外部音频场景，全部关闭后才进入P8。

## 会话记录模板

每轮实现后追加：

```text
日期：YYYY-MM-DD
任务：P?.?
修改：
验证：
清理：<删除的废弃内容及引用检查；无则说明检查结果>
计划偏差：<原预期与实际情况；无则写无>
计划调整：<调整原因、影响范围和新基线；无则写无>
决策：
风险：
未完成：
下一步：
提交：<hash；提交前记录可写“见包含本记录的提交”，完成报告必须给出实际hash>
```

```text
日期：2026-07-16
任务：P7.4a评估入口、真实目录与认知题浏览
状态：VERIFIED
修改：新增Evaluation API/Repository/模型/ViewModel/Compose模块，在“训练”一级页增加“训练课程/系统评估”分段控件；child接口加载1个课程评估容器和6个真实发音模板，首页只保留容器入口，进入后以两列三行紧凑信息卡显示六项，不再与容器同层重复；elder加载6个发音评估模板及MoCA/MMSE/额叶功能量表。发音模板进入真实阶段目录；认知题支持标题、目标、说明、文字/批准同域图片、标题/题目音频、上一题/下一题，并为有底图和无底图`draw*`题提供画线、撤销和清空。进入阶段或认知题后隐藏底部五入口，返回目录后恢复；后端无认知提交/评分接口，客户端不生成分数、完成或历史
验证：先失败后通过的Repository/ViewModel契约共10项，覆盖角色目录、儿童聚合标记、大小写精确评估模板、跨组拒绝、媒体白名单、超时单次调用和纯音频题；Compose测试验证评估切换、认知进入/返回、底栏显隐及儿童根目录不重复。真实公网合成child账号在华为`MRO-W00` Android 12/API31串号`3KQYD25913200387`显示单个课程评估入口，进入后渲染声强/持续音长/音高等6个真实阶段，紧凑图标和文字完整且详情无底栏。忽略目录elder合成账号只读探针返回6模板、3题组和22/22/27共71题，响应字段与DTO逐项一致，其中14图片、3绘图、71题目音频、3标题音频、5纯音频或空画布题均纳入兼容。最终`debugGate`99任务通过；Debug APK 78205961字节、SHA-256 `46A56977D2DE1CCDA360EB7906A5B8DC86C54AC45B6F8AB9547ED0D60CE4E1B9`，覆盖安装后定向仪器2项通过并启动主应用
清理：未修改Widget、Java后端、数据库、权限、依赖、生产凭据或P3.16用户改动；私有账号、UI树和真机截图只在Git忽略的`evidence/private/`。检查新增源码均被AppContainer或测试引用，无废弃文件；测试APK保留在平板仅用于本轮后续P7.4连续验证
计划偏差：原路线要求先收尾P7.3g，用户明确把缺失的大评估内容提前。初版DTO误写阶段集合别名，并假设认知题都有图文；Widget源码和真实71题聚合证明确字段为`stages`及历史`question*`命名，且5题合法地只有音频或空画布，已在候选门禁前修正。初版界面把儿童接口返回的课程容器和六个子模板同层平铺，用户真机反馈层级重复且大图卡片混乱；随后保持后端7模板契约不变，只把界面调整为1个聚合入口加内层6项紧凑卡片
计划调整：P7.4拆为目录/认知浏览、六类发音执行、结果汇总和双模式验收四个可独立切片；P7.4a关闭后直接进入P7.4b，P7.3g副作用收尾后移。P7.4总体保持IN_PROGRESS
决策：新增ADR-087并标记VERIFIED；保持五个一级入口，系统评估位于训练页，不伪造认知评分
风险：R-003继续IN_PROGRESS；P7.4a只读无上传，P7.4b使用`evaluation/uploadVoice`前必须补足内容校验、会话归属、受控URL和清理契约。P3.16/R-022仍阻止单账号直接切换模式，本轮分别使用已有合成账号验证，不绕过后端
未完成：六类发音评估录音、P6分析、上传和`recordEval`尚未迁移；单轮结果页及child/elder完整设备矩阵仍待P7.4b-P7.4d
下一步：先冻结`evaluation/getPartInfo`、`uploadVoice`、`recordEval`及六模板旧行为和真实题目，再实现首个可回滚发音评估纵向链路
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-16
任务：P7.4b独立评估直达执行要求与部署复核
状态：BLOCKED
修改：未修改Android源码、Widget或Java后端；将六个独立发音评估入口的验收路径冻结为“点击后加载真实唯一阶段并直接进入执行题目，返回直接回六项目录”，不再接受仅含同名卡片的阶段中间页；同步更新后端最新部署事实
验证：当前Android只有EvaluationStageScreen只读目录，EvaluationStageCard没有点击处理，仓库不存在发音评估执行页、getPartInfo、评估录音/P6分析、uploadVoice或recordEval消费者，直接删除目录只能跳到不存在的页面。远端提交`688887e feat(evaluation): 加固评估上传与记录链路`已生成66050322字节target/lansys.jar并由PID 1712570在8080运行；但公网合成账号登录HTTP 200后，零字节PCM和1字节TXT两种无副作用multipart均由Nginx返回HTML 403。部署源码仍把Clear_Eval/Fluency_Eval的persistedStatus设为0，孤儿清理仍只匹配userID
清理：两次探针都使用无效partID/turn且被Nginx拦截，没有到达Java、创建评估轮次、媒体或数据库记录；未创建Android占位执行页、临时录音、APK或公开证据，未输出账号、密码或Cookie值
计划偏差：用户期望这是单纯删除中间页；实际该页后面没有任何执行消费者，且正式写入口不可达。若只隐藏页面，会把不可执行状态伪装成已迁移功能，违反P7.4b和R-003门禁
计划调整：导航去层级与首个真实执行纵向切片合并实施；后端先修正状态/清理绑定并让正式HTTPS multipart到达Java，客户端随后以声强评估建立直达题目、返回目录、录音、评分、上传、记录和精确回滚，再扩展其余五项
决策：无新增ADR；直接入口属于P7.4b验收条件，不新建一个长期存在的中间路由，也不以空白、提示或本地假数据替代执行页
风险：R-003保持IN_PROGRESS；当前重复页确实冗余，但在真实执行可用前保留现状比暴露无功能入口更诚实，后续实现必须一次删除而不是继续叠加页面
未完成：六项直达执行、评估题目、录音/P6分析、上传记录、结果汇总和真实副作用/回滚均未实现
下一步：后端关闭公网与两处绑定缺口后，恢复P7.4b声强评估直达纵向切片
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-16
任务：P7.5c康复录音时长与共享视频控制条反馈收口
状态：IN_PROGRESS
修改：共享Media3控制条删除5秒快退、15秒快进和无消费者的溢出容器，播放/暂停固定在黑栏几何中心，左侧时间与右侧设置保留；康复ViewModel和页面共享同一3秒常量，将自动停止上限、录音中提示与空闲说明从5秒统一调整为3秒。训练词语的10秒录音不变
验证：先把RehabViewModel契约改为3000ms并得到旧实现5000ms的预期失败，修复后RehabViewModel 5项定向单测通过；完整qualityGate 185项通过三变体构建/单测、Lint、ktlint、SDK 31/36、ABI、16 KB、Native白名单和图标门禁，AndroidTest编译/打包通过。华为MRO-W00 Android 12串号3KQYD25913200387的康复3秒文案/手动示范门禁及共享控制条无快退快进/播放居中两项定向仪器测试0失败，最终Debug APK已覆盖安装并启动
清理：确认共享布局不再引用exo_rew_with_amount、exo_ffwd_with_amount、exo_overflow_show/hide或extra_controls；没有新增依赖、权限、网络、临时音频、服务端媒体或数据库记录。真机测试只使用受控页面状态，没有执行真实AI上传
计划偏差：用户原称“单词录音”，截图和当前页面事实均对应元音康复；本轮只调整康复，不把训练词语的既有10秒录音一并缩短。原P7.5b及双真机5秒证据保留为历史，不改写成当前版本证据
计划调整：P7.5c当前录音上限改为3秒；格式、示范解锁、AI上传、失败重试、清理、180秒超时和延期外部音频门禁不变，P7.5c整体继续IN_PROGRESS
决策：更新ADR-054的当前录音上限为3秒；共享视频保持单视频控制模型，不提供上一条、下一条、快退或快进
风险：3秒仍受服务端“不得短于参考示范”的业务拒绝约束；当前参考时长满足该上限，但真实发音过短仍按既有err_audio_too_short提示重录，不在客户端吞错或伪造成功
未执行：未重复真实麦克风到AI轨迹上传，避免生成本任务不需要且无法在客户端精确回滚的服务端轨迹文件；此前双真机真实链路证据继续证明格式与上传，当前3秒配置由单元、完整门禁和华为定向仪器覆盖
下一步：用户确认本批次交互后继续P7.4b后端恢复复核；P7.5c仍待原生180秒真实超时与ADR-056延期外部音频门禁收尾
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-16
任务：P7.4b后端候选实现与部署复核
状态：BLOCKED
修改：未修改Android源码、Widget或Java后端；将后端候选实现、部署状态和剩余契约缺口同步到ROADMAP、RISKS与当前进度事实源
验证：远端后端工作树存在EvaluationRound、EvaluationVoiceUpload、V14迁移、PCM/PLP解析、一次性URL、幂等记录和清理候选实现；8组定向测试共50项0失败。公网合成账号登录及只读评估目录均HTTP 200，JSESSIONID路径为/lansys；无副作用空上传由公网Nginx返回HTML 403。相同探针直连源站返回旧版JSON `err_upload_empty`，而候选源码应先校验partID/turn，证明Java进程仍运行旧包。进程于2026-07-16 06:34以`java -jar target/lansys.jar`启动，复核时该Jar已不存在，候选改动和权威api-reference均未提交
清理：探针只发送零字节且使用无效partID/turn，没有生成媒体或评估记录；未创建本地临时音频、数据库记录或APK，也未输出合成凭据、Cookie值或用户资料
计划偏差：原预期用户确认后端已修改即可恢复Android实现；实际只有未提交候选源码，正式HTTPS入口与运行服务均未加载新契约，继续实现会产生不可联调且不可验收的高风险写链路
计划调整：后端先把Clear_Eval和Fluency_Eval的persistedStatus从0修正为Widget真实值1，孤儿清理必须同时匹配userID/partID/turn/voiceURL；随后更新api-reference、提交、打包、执行V14迁移、重启Java并为公网评估multipart配置精确放行。上述版本经真实会话成功/拒绝/零残留验证后恢复Android数据层和声强纵向切片
决策：无新增ADR；继续执行既有R-003、高风险后端写入门禁和客户端不修改Java后端边界
风险：R-003保持IN_PROGRESS；候选实现未部署不等于服务契约已可用，Nginx HTML 403不得在客户端吞掉或绕过公网入口
未完成：六类评估执行、Android录音/P6分析、上传、recordEval、结果汇总和真实副作用/回滚均未实现
下一步：后端完成上述四项修正和公网部署后，先复核新错误键、真实轮次、成功上传/记录及精确回滚，再恢复P7.4b
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-16
任务：P7.4a1儿童评估目录层级纠偏
状态：VERIFIED
修改：保留后端返回的1个课程评估容器和6个独立模板作为Repository事实，但儿童系统评估首页不再渲染课程容器、“综合评估”或“单项评估”标题；直接以同一自适应网格显示声强、持续音长、音高控制、嗓音质量、发音清晰度、流利度6个独立评估和1个评估结果卡。结果卡复用课程容器的雷达图与完成状态，未生成时明确显示“尚未生成”，P7.4c完成前不绑定到课程阶段目录；老人发音目录、认知题和底部导航契约不变
验证：更新Compose契约为完整六类名称、结果卡可见，且课程评估、综合评估和单项评估文案均不存在；既有认知详情隐藏底栏契约继续通过。最终`debugGate`109任务通过；华为`MRO-W00` Android 12/API31串号`3KQYD25913200387`覆盖安装后两项定向仪器测试均通过，真实child公网目录UI树精确包含六类单项、评估结果和“尚未生成”，不含三个已删除入口/标题，视觉复验为三列六项加单独结果卡。Debug APK 79309833字节、SHA-256 `A4769DFF1F6FC6524D861685DDB51A48CB5FA035C7B74560EB830CFB9A7ED5A8`，最终应用已启动
清理：未修改Widget、Java后端、网络、权限、依赖、音频、数据库或当前工作树中用户未提交的康复文件；真机截图和UI树保留在Git忽略的`evidence/private/`，测试包留在平板供后续P7.4连续验证
计划偏差：P7.4a曾依据“接口7模板包含1个聚合容器和6个子内容”把容器当作六类能力的替代入口；用户核对后发现容器实际只有声强、持续音长、音高控制、嗓音质量上下5个执行阶段加结果页，缺少发音清晰度和流利度，且结果页不能计为能力。中间方案曾将容器和六单项分区并列，用户进一步确认应删除容器和分区标题，只保留六单项与结果卡同网格，最终实现按该信息结构收敛
计划调整：新增P7.4a1取代ADR-087的儿童目录部分，不重写P7.4a历史；P7.4b仍负责六类执行，P7.4c负责结果内容，P7.4总体保持IN_PROGRESS
决策：新增ADR-088并标记VERIFIED；保持ADR-087关于五入口、认知不伪造评分和详情隐藏底栏的其他边界
风险：结果卡在P7.4c前不可交互，避免打开错误目录或伪造结果；R-003、P3.16/R-022状态不变
未完成：六类评估执行、录音/分析/上传/记录及当前结果内容仍分别待P7.4b/P7.4c
下一步：冻结六类`getPartInfo`、上传和`recordEval`真实契约，先实现首个可回滚发音评估纵向链路
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-16
任务：P7.4b六类发音评估执行契约审计
状态：BLOCKED
修改：未修改Android源码、Widget或Java后端；将P7.4b从NOT_STARTED调整为BLOCKED，并冻结恢复前的最小服务端门禁：当前会话与userID一致、partID/turn归属当前用户和有效评估轮次、按阶段解析真实PCM或HTK兼容PLP、受控且绑定上传所有权的voiceURL、status阶段白名单、幂等记录及失败孤儿文件清理
验证：完整读取Widget六个模板的getPartInfo/uploadVoice/recordEval调用，确认声强/持续音长/音高上传PCM并提交本地分数，嗓音质量上传PLP，发音清晰度/流利度上传PCM；核对2026-07-16远程权威api-reference副本第630-714行，接口仍允许pcm/wav/mp3/m4a/aac/plp且status原样写库；公网文档未授权请求返回401，未执行任何上传或数据库写入。仓库RISKS的R-003已明确记录evaluation/uploadVoice仅做非空、大小和扩展名检查，与本次审计一致
清理：未创建临时录音、PLP、响应缓存、测试账号、数据库记录或服务器媒体；工作区只修改路线图和进度事实源，不触发APK构建/安装
计划偏差：原预期在客户端先建立声强评估纵向链路；实际发现R-003要求的服务端前置仍未关闭，直接接入会允许伪扩展名文件和缺少题目/轮次归属的记录写入，无法满足真实功能、安全和可逆验收
计划调整：P7.4b及依赖真实记录的P7.4c顺延；先由Java后端在既有公网HTTPS入口补齐并部署安全契约，完成匿名、跨用户、跨题目、跨轮次、损坏PCM/PLP和失败零残留测试后再恢复Android实现。不得用训练上传端点、客户端空voiceURL或本地假分数绕过
决策：无新增ADR；执行既有R-003、P7.4b和客户端不重写后端边界
风险：R-003继续IN_PROGRESS并成为P7.4b显式阻塞；现有P7.4a1目录保持只读，不向用户暴露无法安全完成的录音入口
未完成：六类题目执行、录音、P6评分、PCM/PLP上传、recordEval、结果汇总和真实副作用/回滚均未实现
下一步：后端Codex按上述最小契约修复并部署evaluation/uploadVoice与recordEval；提供提交、接口测试和部署版本后恢复P7.4b
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-16
任务：康复标准示范视频与Media3 1.10.1兼容
状态：VERIFIED
修改：将服务器`/home/aimsl/resources/yuanyin/local-media/ai/reference_video_by_vowel/current_reference/{a,o,e,i,u,v}`下APP实际引用的六个`*_profile_trajectory_with_audio.mp4`逐一复制到`/home/aimsl/resources/yuanyin/local-media.backup-20260716-media3-remux/`后，以`ffmpeg -v error -i input.mp4 -map 0 -c copy -movflags +faststart output.tmp.mp4`无损重封装、验证并同目录原子替换。客户端共享视频只对批准域名及该六元音目录移除Range请求，让Media3在完整200响应中自行跳过偏移；接口、URL、响应结构、Cookie、其他媒体Range、依赖和权限均不变
验证：a原件83319字节、SHA-256 `fb09438c...4323`，H.264 High/900x900/81帧/2.700000秒及AAC LC/44.1kHz双声道/119帧/2.718005秒；无损重封装后参数和大小完全相同，SHA-256为`37488db8...c27e`。六个公网文件均为HTTP 200 `video/mp4`，下载哈希与服务器新文件逐一一致，ffprobe保持原视频/音频轨、时长、900x900和帧数，`ffmpeg -v error -xerror -map 0 -f null -`全部通过。公网Range头为206/正确Content-Range但实际发送全文件，内网同请求只发送目标1024字节；路径兼容后华为`MRO-W00` Android 12上的Media3 1.10.1六元音逐一进入`STATE_ENDED`、AAC轨选中且音量非零，a元音从头结束、seek到1200ms结束、从头重播结束三阶段通过，Logcat无`Invalid NAL length`、Parser、Playback或解码器错误。完整`qualityGate --rerun-tasks`175任务全部实际执行并通过
清理：未保留失败的重编码或fragmented MP4作为生产文件；诊断与公网下载临时文件移入`/home/aimsl/trash/yuanyin-media3-compat-20260716/`，测试包已卸载，质量门禁产出的最终Debug APK覆盖安装并冷启动`MainActivity`成功。原六文件备份保留用于精确恢复；未修改Java后端、数据库、接口、Secret或用户正在进行的P3.16改动
计划偏差：用户提供的初始证据指向普通MP4样本依赖推断；无损重封装确实使首次播放进入结束态，但seek继续失败。进一步对比发现公网代理剥离上游Range且转发超出206长度的全文件，HTTP/2报协议错误，HTTP/1.1 keep-alive把残留二进制当状态行；强制HTTP/1.1、H.264 Main/AAC重编码和fragmented MP4均不能修复该传输违规，因此最终恢复无损版本并增加精确客户端兼容
计划调整：完成单文件完整播放/seek/重播后才批量处理其余五元音；公网代理永久修复独立进入R-021，不阻塞当前六元音标准示范，但兼容不得扩大到其他媒体或提前删除
决策：新增ADR-085并标记VERIFIED；保留ADR-084公网HTTPS入口与ADR-081共享播放器边界
风险：R-021保持IN_PROGRESS；自动化证明AAC轨被选择、播放器音量非零且无解码错误，但不把机器断言冒充人工主观听感。公网代理修复前，标准示范以完整文件响应换取正确seek，小文件额外传输量可控
未完成：公网边缘代理自身的Range转发尚未修复；其余P5延期硬件项和P7.3g真实完成副作用仍按原路线继续
下一步：由公网代理管理员修复Range头转发和响应体裁剪；Android迁移继续补齐P7.3g真实`recordTraining`副作用核验与精确回滚
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-16
任务：P3.16已登录用户儿童/老人模式切换
状态：BLOCKED
修改：在“我的”资料摘要增加可点击模式标签、儿童/老人分段选择和确认弹窗；认证仓库向`POST /user/{id}`提交目标`userType`后必须以`GET /user/{id}`校验同一用户和目标模式，成功才更新Keystore会话并触发课程/训练上下文失效。后端失败、忽略字段、返回不一致或网络异常时保留原模式，界面显示未生效提示；会话恢复重新以后端模式为权威源
验证：`AuthRepositoryTest`、`SessionManagerTest`、`LoginViewModelTest`定向通过；首次`quickCheck :app:assembleDebug`只因新增链式表达式ktlint换行失败，局部修正后同命令通过；`qualityGate`175任务通过，含三变体单测/Lint/ktlint、ABI、16 KB、图标和Native白名单。Debug APK显式覆盖安装并启动于`emulator-5554`（API35）；使用Git忽略的合成账号登录，真实选择老人模式时服务器返回成功但读回仍为child，界面显示“模式切换未生效”，取消后仍在“我的”、仍为儿童模式且未退出登录
清理：删除模拟器`/sdcard/p316.xml`与本地`app/build/tmp/p316.xml`临时UI树；未生成截图、未输出或提交合成凭据，未修改Widget、远程Java后端、数据库、权限、依赖或API基础地址
计划偏差：原预期仅在客户端覆盖模式；真实联调出现两次403并退出登录。远程源码确认`UserTypeGuardService`强制账号类型匹配，而`UserProfileUpdateRequest`不包含`userType`且没有其他切换端点，因此客户端单独实现不可用
计划调整：P3.16改为后端持久化、客户端写后读校验；当前客户端候选只关闭失败保护，节点保持`BLOCKED`，后端部署契约后再补双向成功切换、强停恢复和课程/训练刷新验收
决策：新增ADR-086，取代不可切换约束但保留后端权威源与`child`/`elder`白名单
风险：新增R-022；不得通过本地覆盖、吞403或放宽后端角色校验绕过
未完成：Java后端尚未接受和持久化`userType`；真实成功切换、进程重建和两模式业务刷新未执行
下一步：由后端为当前会话用户实现受保护的双值模式写入并部署，再恢复P3.16端到端验收
提交：见包含本记录的本地Git提交；节点因后端契约缺失仍保持BLOCKED
```

```text
日期：2026-07-16
任务：P1.9公网HTTPS接入
状态：VERIFIED
修改：按用户确认把三构建变体的唯一`BuildConfig.API_BASE_URL`切换为`https://emotionannotation.siat.ac.cn/lansys/`并在Gradle配置阶段拒绝旧内网或其他地址；移除Network Security Config的内网HTTP例外。SessionManager继续精确限定同源和`/lansys`并把回送Cookie标记为Secure；API、课程/资讯/资料/训练媒体及六元音参考视频统一使用批准域名，后端遗留`http://10.10.16.135[:5000]`媒体来源只在边界规范化为同路径HTTPS；康复AI结果仍额外限制`/ai-service/runtime/outputs/point/**/profile_trajectory.mp4`。Media3把HTTPS纳入远端缓存和网络错误分类。项目范围、质量、风险、路线、环境和决策文档同步改为既有公网HTTPS入口，本地安装与不做商店发布范围不变
验证：DNS与TLS链路已通过；不跳过证书校验的公网`GET /lansys/actuator/health`返回HTTP 200且`ssl_verify_result=0`，六元音`a`参考MP4返回HTTP 200、`video/mp4`、83319字节。使用Git忽略的合成账号通过公网`POST /lansys/user/passSignIn`返回HTTP 200并下发JSESSIONID，命令未输出账号、密码、Cookie或用户资料。Gradle默认新地址通过精确地址校验，注入旧内网地址按预期失败。Windows固定环境以`--rerun-tasks -NoDaemon`执行`qualityGate`，175项全部实际执行并通过三变体编译/单测、Lint、ktlint、SDK/ABI/16 KB、Native白名单和图标门禁。新旧Debug证书SHA-256均为`29C4C7F8...55D5E4`；华为`MRO-W00` Android 12串号`3KQYD25913200387`安全覆盖安装后恢复认证训练页，公网动态图片和视频首帧正常且无network_error/TLS/Media3异常；共享视频定向仪器2项通过。最终Debug APK为76466327字节，SHA-256为`6EC0D572163CA6435D5AAB88C528788FA93B18CA10179762CB2021C1A83A16AD`
清理：没有修改Widget、Java后端、数据库、依赖、权限、Secret或用户已有的音频/康复布局改动；删除Ubuntu空临时SDK目录、Windows/设备端签名与UI诊断临时文件、两张Git忽略诊断截图，卸载真机测试包；最终Debug主应用重新覆盖安装并启动到`MainActivity`。Gradle Linux缓存不纳入仓库，没有创建local.properties、Cookie文件或私有证据副本
计划偏差：原计划只能在Ubuntu继续，Windows SDK未挂载且当时SSH服务未安装；用户安装并启动Windows OpenSSH后，使用既有已接受许可的固定SDK、Java、Gradle缓存和ADB完成剩余门禁，无需在Ubuntu安装第二套SDK
计划调整：P1.9以Windows完整门禁、华为Android 12明确设备和公网媒体结果关闭，P1恢复VERIFIED；P7原有实现和顺序不改变
决策：ADR-084转为VERIFIED；ADR-016/ADR-020/ADR-031/ADR-061中仅内网访问的当前约束由本决策取代，历史实施证据保留
风险：R-014转为VERIFIED；TLS、会话作用域、旧媒体规范化、三变体构建和当前最低版本平板均有证据。公网入口后续可用性仍由既有健康监控与R-007跟踪
未完成：本节点无；P5外部音频延期项和P7.3g真实完成副作用仍按原路线继续
下一步：补齐P7.3g真实`recordTraining`副作用核验与精确回滚，再进入P7.4
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-15
任务：L1视觉反馈耗时治理
修改：把聊天中的耗时复盘固化为仓库规则。AGENTS和开发循环指南新增L1视觉快速路径：同一批次复用未变化文档上下文，局部实现后只用一次quickCheck加assembleDebug和一个已运行设备循环，三至五项后统一debugGate、仪器、截图、文档和提交；QUALITY同步矩阵和10分钟升级报告规则，ADR-083记录长期取舍
验证：逐项核对新规则没有改变源码改动必须构建、显式串号安装和启动的要求，也没有降低L2/L3、认证、权限、上传、音频、Native、构建或交付门禁。规则明确以Codex界面Worked for而非终端命令时间计时；用户提供的上一视觉任务实际墙钟为30分23秒，作为待改进基线
清理：没有修改Android源码、测试、资源、构建、设备或外部系统；没有生成截图、APK、缓存或私有证据。新增规则集中在开发循环指南，AGENTS和QUALITY只保留执行摘要与引用，避免未来只依赖聊天记忆
计划偏差：ADR-062和既有指南已经允许视觉批量收口，但只有风险等级，没有单项墙钟目标、工具轮次上限和设备降级规则，因此上一项低风险标题对齐仍被执行成二十余次串行工具调用的完整节点
计划调整：后续连续L1视觉反馈默认保持同一IN_PROGRESS批次，以3-8分钟为单项操作目标；超过10分钟立即报告并停止非必要步骤。下一批实际反馈记录Worked for结果，用于决定ADR-083是否转VERIFIED或调整目标
决策：新增ADR-083并保持IN_PROGRESS，等待真实后续L1墙钟验证；ADR-062风险分层继续有效
风险：过度压缩可能漏掉共享影响，因此只有不改变交互、状态、权限、网络和数据的L1可走快速路径；任何边界变化立即升级L2/L3。时间目标不作为跳过失败修复或安全门禁的理由
未执行：本轮为L0文档治理，不构建或安装APK，不运行Android测试；ADR-083的3-8分钟目标尚未由下一项视觉反馈实测
下一步：补齐P7.3g真实recordTraining副作用核验；后续收到L1视觉反馈时按新路径执行并记录实际Worked for
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-15
任务：P2登录/注册标题布局纠偏
修改：将LegacyAuthScaffold的48dp共享认证顶栏由带权重文字的Row改为Box叠层；“言语康复专家”和“用户注册”固定锚定整个应用窗口水平中心，注册返回按钮独立锚定左侧，不再参与标题测量。登录卡、表单字段、按钮、注册流程、状态栏和滚动行为均不变
验证：新增标题相对窗口中心的几何契约，旧实现因缺少稳定标题节点且实际左偏按预期失败；修复后在华为MRO-W00 Android 12平板对登录页和带返回按钮的注册页均精确通过。登录/注册定向仪器5项0失败，覆盖标题、记住密码、注册表单和校验文案；`quickCheck`与`debugGate`99任务通过Debug单测、构建、Lint和ktlint。真机断电后按用户指示改用2560x1600、API 35的`yuanyin_tablet_api35`，相同5项再次0失败并覆盖安装最终Debug APK、启动到空登录页。公开真机空表单截图SHA-256为`A7F1607F671F199CCF48F325000DC0CB39D3B0DD46E33DEF11A3847B077204D0`
清理：没有新增图标、资源、依赖、权限、网络或状态；旧Row仍被表单使用，Spacer仍被页面间距使用，均不是废弃引用。公开截图为空表单，不含手机号、密码、会话或用户资料；模拟器测试包、设备端和本地私有临时截图均已删除，只保留最终Debug应用。华为平板在最终清理前因没电断开，其设备端测试包和截图无法复核删除，待下次接入时补清理；仓库、模拟器和APK均不包含该残留
计划偏差：原截图看似需要重排整个登录页，代码审计和几何证据确认根因只是共享顶栏中的文字默认左对齐；保留既有卡片宽度、垂直节奏和Widget蓝色视觉即可恢复清晰层级。首次`quickCheck`仅因新增测试链式表达超过ktlint行长失败，格式修正后通过，不涉及产品行为。最终安装时真机因没电断开，用户指定改用平板模拟器；模拟器残留另一把Debug证书签名的旧包，确认`ro.kernel.qemu=1`后只卸载该AVD的Debug包并重新安装当前构建
计划调整：作为已关闭P2的独立L1视觉纠偏收口，不改变P7当前阶段、依赖或严格顺序；完成后仍补齐P7.3g真实完成副作用核验
决策：无新增ADR；这是共享认证顶栏的局部对齐修复
风险：登录与注册共用同一顶栏，因此一处改动同时影响两页；双页面几何测试和注册返回按钮回归已覆盖。认证数据、Keystore和后端接口未修改
未执行：未执行真实登录、注册或后端写操作；本节点不改变认证行为，也不需要音频、Native、三变体或外部设备矩阵。没电的华为平板设备端测试包和截图清理由下次接入补做
下一步：补齐P7.3g真实recordTraining副作用核验与精确回滚，再进入P7.4
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-15
任务：P7.3k词语学习软件、真实后端与华为平板切片
修改：对照当前Widget、两套真实API响应和部署媒体迁移Word_learning。Repository保留每题图片、词语、拼音和独立sound_url；Compose只在用户点击图片、文字区域或底栏播放按钮后播放当前词语标准音，进入页面不自动播放。每页必须重新录制最多10秒16 kHz单声道Raw PCM，经受管RIFF WAV和本地静音检测后开放本机回放与翻页；ViewModel把标准音是否播放与录音入口分离，并在重录、翻页、离页、失败和完成时清理录音。最终页只以当前课程末题、空voiceURL和status=2单次完成，不上传录音
验证：先添加Compose失败契约，旧页面因缺少词语帮助和麦克风入口按预期失败；修复后Repository真实字段与完成映射、ViewModel手动标准音/四页新录音/静音/回放/完成和Compose交互契约均通过。真实契约覆盖course1/stage7/part17-20与course101/stage24/part79-82，八个标准MP3均可访问且为16 kHz单声道，时长1.260-1.980秒。华为MRO-W00 Android 12完成真实course1/stage7四页手动标准音、受控录音、静音门禁、本地WAV回放和最终完成；后端只新增trainingID 20688及阶段状态6040，训练为part20、status=2且uploadVoice长度0。最终`qualityGate`175任务通过，Debug/Staging/Release各206项JVM测试0失败，训练Compose 16项0失败，并覆盖三变体构建、Lint、ktlint、SDK 31/36、ABI、16 KB、Native白名单和图标门禁。公开截图SHA-256为`6D95EF04FD531BAEBC9FC72F0F5A0F26635ECA6A08326AB72CF22E5BF11F230E`
清理：按主键及完整业务条件精确删除trainingID 20688和阶段状态6040，数据库回读training=0、stage=0；设备cache/audio回读无文件，远程临时查询目录已由退出清理。未提交合成凭据、录音、令牌、数据库配置或临时构建产物；未引入上传、第三方SDK、新权限或公网依赖，未修改Widget或Java后端
计划偏差：原路线只写“词语学习”，真实部署同时存在template6的course1/stage7和template8的course101/stage24两套四题数据，且都只有sound_url、没有repeat_soundurl。实现按动态末题完成而非固定某组ID。首次复用录音提示状态后会让未播放标准音时按钮错误显示“重播”，因此分离标准音状态和录音资格；平板锁屏曾导致一次无Compose层级，唤醒后通过。检查数据库时旧连接器和远程配置CRLF使前置连接在执行SQL前失败，改用部署连接器和Properties解析后只执行精确只读核验与回滚
计划调整：P7.3k软件、真实后端和当前华为设备子切片关闭；节点按ADR-056在延期外部音频设备门禁完成前保持IN_PROGRESS。严格顺序转P7.3g真实完成副作用核验，之后进入P7.4
决策：新增ADR-082并标记VERIFIED；两套真实词语数据共用动态题目契约，标准音保持手动播放，逐页有效本地录音和末题空语音完成边界固定
风险：当前设备的标准音、录音、静音、回放、清理和服务端写入已覆盖；不同外放、麦克风、耳机和来电路由仍可能影响录放结果，继续由ADR-056延期场景关闭，不伪记P7.3k为VERIFIED
未完成：ADR-056要求的延期外部音频设备/人工声学门禁；P7.3g真实完成副作用核验、P7.4评估和后续交付
下一步：补齐P7.3g真实recordTraining副作用核验与精确回滚，再进入P7.4
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-15
任务：全应用视频窗口全屏播放
修改：审计主应用全部PlayerView和InternalMediaVideo调用点，确认训练反馈动画、发音/音节等指导视频及康复标准示范/结果轨迹均通过单一共享组件。共享播放器新增常驻全屏图标；进入全屏后把同一个ExoPlayer从内嵌PlayerView切换到无平台宽度限制的黑色Dialog，隐藏状态栏和导航栏、保持媒体宽高比和当前播放状态，不新增播放器、媒体请求或自动播放。全屏右上角退出图标及系统返回键均恢复原内嵌窗口，无障碍描述包含具体媒体名称
验证：共享全屏仪器契约先在旧实现因缺少“全屏播放测试视频”节点按预期失败，修复后在华为MRO-W00 Android 12平板通过，证明全屏区域宽高均达到物理显示区域95%以上、显式退出和系统返回都可恢复。训练/康复主壳60项仪器测试0失败，4项重点消费者测试0失败；私有合成账号只读打开真实course1/stage6带声音节指导视频，全屏画面、退出入口及比例目视通过。最终`qualityGate`175任务通过，Debug/Staging/Release各204项JVM测试0失败，并覆盖三变体构建、Lint、ktlint、SDK 31/36、ABI、16 KB、Native白名单和图标门禁。公开截图SHA-256为`6B620F0A032EBEEB9B4A2C25DE5443BDE4B4B0B36A1B878E19937E899C921FE1`
清理：共享边界以外没有第二套PlayerView实现或遗漏视频消费者；未新增媒体资源、权限、网络端点或临时音频。真实验证只读，不调用录音或训练完成接口；设备测试包与设备端截图在收口时删除，公开截图不含账号或凭据
计划偏差：首次修复后仪器运行遇到平板重新锁屏而没有Compose层级，唤醒后相同测试通过，日志无应用崩溃；康复Expanded旧测试未注入认证媒体客户端而只渲染占位，补齐测试环境后共享播放器断言通过。首次`qualityGate`在Lint发现Media3不稳定API标注和ColorDrawable KTX用法问题，按规则修正后Lint及完整门禁通过。这些均未改变产品范围
计划调整：作为覆盖训练和康复的共享中风险媒体节点独立收口；不改变P7业务顺序，完成后仍进入P7.3k并保留P7.3g后端副作用核验
决策：新增ADR-081并标记VERIFIED；全应用视频使用同一播放器实例切换挂载实现全屏，不强制方向
风险：已验证当前华为平板、显式退出和系统返回；未把旋转过程中保持全屏作为本节点验收承诺。播放器既有媒体认证、生命周期、时长限制和自动播放策略均未修改
未执行：未执行后端写操作、录音、训练完成或延期外部音频设备场景，本节点不涉及这些边界
下一步：迁移P7.3k词语学习，独立冻结其真实媒体和录音完成契约
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-15
任务：训练课程阶段页刷新入口移除
修改：删除所有训练课程共用的TrainingStageList顶部刷新IconButton，不再在课程标题右侧显示刷新或加载图标。保留返回训练课程按钮、内容区加载进度、阶段列表及加载错误时的“重试”按钮；Repository、ViewModel、接口和完成记录逻辑未改
验证：先在Compact和Expanded阶段页契约中断言“刷新训练阶段”不存在，旧实现按预期因找到1个节点失败；删除共享按钮后TrainingScreensInstrumentedTest在华为MRO-W00 Android 12平板执行15项、0失败，覆盖两种窗口、错误重试、阶段交互及全部已实现训练题页面。`debugGate`99任务通过Debug单测、构建、Lint和ktlint。唤醒设备后，合成账号真实只读课程页仪器通过并目视确认标题右侧无按钮或残留占位
清理：顶部刷新节点及其加载中分支完整删除；Refresh图标导入仍被错误态“重试”按钮使用，不属于废弃引用。真实只读检查不执行完成接口；设备测试包和本轮临时截图在收口时删除，未产生后端写入、临时音频或新增资源
计划偏差：所有课程阶段页确实共用单一组件，一处删除即可覆盖用户要求的全部训练课程。补充真实只读用例前两次因平板停在通知/锁屏层而未建立Compose层级，日志无应用崩溃；唤醒并关闭无密码键盘锁后相同用例通过，该环境失败不计入功能通过证据
计划调整：作为不改变P7业务顺序的独立低风险视觉节点收口；完成后仍按既定顺序进入P7.3k，并保留P7.3g后端副作用子切片
决策：无新增ADR；这是共享页面的窄范围产品显示调整
风险：常态阶段页不再提供主动刷新入口；网络或数据加载失败时仍可通过错误态“重试”恢复，训练完成后的阶段刷新继续由ViewModel自动执行
未执行：未执行后端写操作、真实训练完成或外部音频场景，本节点不涉及这些边界
下一步：迁移P7.3k词语学习，独立冻结其真实媒体和录音完成契约
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-15
任务：P7.3i音节发音训练软件、真实后端与华为平板切片
修改：对照当前Widget、真实API响应和部署媒体迁移Syllable_pronunciation。Repository保留音节、文字说明、海报和带Opus音轨的VP8指导视频，不把success/failed通用反馈音当作标准发音；Compose在宽屏并排显示大音节与指导视频，视频只由用户点击播放。每页必须重新录制最多10秒16 kHz单声道Raw PCM，经受管RIFF WAV和本地静音检测后开放本机回放与翻页；ViewModel在重录、翻页、离页、失败和完成时清理录音。最终页只以part15、空voiceURL和status=2单次完成，不上传录音
验证：先添加Compose失败测试，旧页面因缺少带声视频帮助和麦克风入口失败；修复后Repository真实字段、完成映射、ViewModel四页新录音/静音/回放/完成和Compose交互契约均通过。华为MRO-W00 Android 12完成真实course1/stage6四页指导视频、受控扬声器到麦克风录音、静音门禁、本地WAV回放和最终完成。后端核对只新增trainingID 20686及阶段状态6038，训练为part15、status=2且uploadVoice长度0；最终`qualityGate`175项通过，三变体各204项JVM测试0失败，并覆盖构建、Lint、ktlint、SDK 31/36、ABI、16 KB、Native白名单和图标门禁。公开截图SHA-256为`050E5CC0C470551E320BE303F73C667245A3BF4F81C0168CF013ECDAF9311B1E`
清理：按主键及完整业务条件精确删除trainingID 20686和阶段状态6038，数据库回读training=0、stage=0；设备cache/audio回读无文件。未提交合成凭据、录音、令牌、数据库配置或临时构建产物；未引入上传、第三方SDK、新权限或公网依赖，未修改Widget或Java后端
计划偏差：原计划需先确认音节训练是否存在独立标准音；真实四页没有sound_url或repeat_soundurl，带声标准示范只存在于animation_url的WebM音轨，success/failed是通用反馈。最终复用P7.3h录音生命周期，但独立冻结course1/stage6/part12-15、媒体、完成和宽屏展示契约，没有因名称相似提前宣称完成
计划调整：P7.3i软件、真实后端和当前华为设备子切片关闭；节点按ADR-056在延期外部音频设备门禁完成前保持IN_PROGRESS。严格顺序转P7.3k，P7.3g后端副作用子切片仍单独保留
决策：新增ADR-080并标记VERIFIED；以真实带声音节指导视频作为唯一标准示范，通用反馈音不承担音节指导，逐页有效本地录音和最终空语音完成边界固定
风险：当前设备的播放、录音、静音、回放、清理和服务端写入已覆盖；不同外放、麦克风、耳机和来电路由仍可能影响录音有效性，继续由ADR-056延期场景关闭，不伪记P7.3i为VERIFIED
未完成：ADR-056要求的延期外部音频设备/人工声学门禁；P7.3k、P7.3g后端副作用核验及后续训练评估
下一步：迁移P7.3k词语学习，独立冻结其真实媒体和录音完成契约
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-15
任务：P7.3c气息训练启动误触发纠偏
修改：针对用户点击麦克风后尚未吹气就自动结束的问题，在AudioCapture已进入Recording后启动独立1.5秒判定准备任务。准备期内实时电平继续更新，但不积累达标样本；期满清空启动瞬态，再按ADR-066既有最近5项、至少3项、平均值大于45且当前值小于100规则触发。准备任务在手动/自动停止、中断、失败、完成和离页时统一取消并清理。真实仪器测试改用course101/stage19稳定标识，并锁定帮助/提示音组合时序
验证：失败测试证明旧实现收到3个启动高电平即停止；修复后准备期内保持录音，虚拟时间到1.5秒并重新收到3个持续高电平后才停止。TrainingViewModel全套定向测试和AndroidTest编译通过。华为MRO-W00 Android 12真实录音先等待1秒，确认停止按钮仍存在且未达标；随后公开`strength-maximum.wav`外放达到阈值、自动停录、动画出现，cache/audio回读0文件。`qualityGate`175项通过三变体构建与单测、Lint、ktlint、SDK/ABI/16 KB、Native白名单和图标门禁
清理：气息准备Job纳入全部录音终止路径；设备私有录音回读为空，真实用例不调用训练完成接口、无后端写副作用。私有导航诊断截图删除；公开最大电平样本由既有strength-loud.wav确定性提升6dB生成，不含用户录音
计划偏差：旧版只按回调个数表达持续条件，没有时间单位；原生每约100毫秒产生一个缓冲区样本，使三个样本约300毫秒即满足。用户真机反馈证明逐字复制样本数不能保持“持续吹气”的用户结果，因此增加明确准备时间但保留窗口和阈值
计划调整：ADR-079取代ADR-066中“录音开始即可积累窗口”的时序，其他算法、媒体和完成边界不变。P7.3c仍受ADR-056保持IN_PROGRESS；本切片独立提交后继续用户指定的P7.3i音节发音训练
决策：新增ADR-079并标记VERIFIED
风险：准备期消除了启动瞬态误触发；持续环境噪声在准备期后仍可能达到旧阈值，不擅自改变算法阈值，继续由ADR-056外部声学门禁评估
未完成：ADR-056延期外部音频场景；P7.3i音节发音训练
下一步：迁移P7.3i音节发音训练的音频播放、逐页录音和完成契约
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-15
任务：P7.3h发音训练软件、真实后端与华为平板切片
修改：对照当前Widget、真实API响应和部署媒体迁移Pronounce_training。Repository保留图片、文字、海报和带Opus音轨的VP8指导视频，不把实际为“真棒”等通用鼓励音的success字段当成标准发音；Compose在宽屏并排显示发音图与指导视频，视频只由用户点击播放。每页必须重新录制最多10秒16 kHz单声道Raw PCM，经受管RIFF WAV和本地静音检测后开放本机回放与翻页；ViewModel在重录、翻页、离页、失败和完成时清理录音。最终页只以part72、空voiceURL和status=2单次完成，不上传录音
验证：先建立Repository真实字段、ViewModel四页新录音/静音/回放/完成与Compose帮助、视频、录音和翻页契约。定向JVM与AndroidTest编译通过；发音Compose仪器通过。华为MRO-W00 Android 12完成真实course101/stage20四页指导视频、受控扬声器到麦克风录音、静音门禁、本地WAV回放和最终完成。后端核对只新增trainingID 20683及阶段状态6035，训练为part72、status=2且uploadVoice长度0；最终`qualityGate`175项通过，三变体各202项JVM测试0失败，并覆盖构建、Lint、ktlint、SDK 31/36、ABI、16 KB、Native白名单和图标门禁。公开截图SHA-256为`984C8D1AE506B7A459B59AC0AD01A67CAB99D4EBEC2EF31CE2D789E05360BAFD`
清理：按主键及完整业务条件精确删除trainingID 20683、阶段状态6035和临时前置解锁6034，数据库回读training=0、stage=0；设备cache/audio回读无文件。删除本轮私有诊断截图/XML，不提交合成凭据、录音、令牌、数据库配置或临时构建产物；未引入上传、第三方SDK、新权限或公网依赖
计划偏差：Widget左图点击代码把success字段当标准音，但真实资源证明该字段是通用鼓励音，四页没有sound_url、repeat_soundurl或可访问同名MP3；实际带声标准示范位于animation_url的WebM音轨。按用户可获得的真实结果改为手动播放带声指导视频，不迁移失效字段误接。首次真实仪器运行在题号先出现、媒体按钮尚未组合时直接点击失败，补充显式按钮等待后相同四页流程稳定通过，未改变业务状态机
计划调整：P7.3h软件、真实后端和当前华为设备子切片关闭；节点按ADR-056在延期外部音频设备门禁完成前保持IN_PROGRESS。严格顺序转P7.3i，P7.3g后端副作用子切片仍单独保留
决策：新增ADR-078并标记VERIFIED；以真实带声指导视频作为唯一标准示范，通用success鼓励音不承担发音指导，逐页有效本地录音和最终空语音完成边界固定
风险：当前设备的录音、静音、回放、清理和服务端写入已覆盖；不同外放、麦克风、耳机和来电路由仍可能影响录音有效性，继续由ADR-056延期场景关闭，不伪记P7.3h为VERIFIED
未完成：ADR-056要求的延期外部音频设备/人工声学门禁；P7.3i、P7.3k、P7.3g后端副作用核验及后续训练评估
下一步：迁移P7.3i音节发音训练，先冻结真实数据和媒体字段，不根据P7.3h的相似名称假定完成或音频契约相同
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-15
任务：P7.2c-b安全训练上传、P7.3j声调训练
修改：按Widget帮助文本、真实部署资源和P6已验证算法恢复声调训练完整流程；每页加载后自动播放领读并提供停止/重播，结束后开放用户点击图片播放标准音和最多10秒16 kHz单声道PCM录音，静音拒绝，Native声调结果与题目页1-4目标比较后串行播放成功/失败音，仅正确时播放动画。四页均要求新录音分析，最终页生成HTK兼容PLP并与PCM成对上传，成功后只记录一次训练；翻页、重录、离页、失败和完成同步清理应用私有PCM/PLP。Java后端新增会话保护上传端点，校验用户、课程、Tone题目、UUID轮次、PCM边界和PLP头/精确长度，客户端对返回URL做同源与目录校验并以受控相对路径JSON适配部署中255字符的voiceURL列
验证：先建立Repository映射/上传顺序/相对JSON、ViewModel提示门禁/正确错误反馈/四页新录音与清理、Compose播放/录音/动画和真实四页端到端契约。Android定向JVM、编译、声调Compose仪器及华为MRO-W00 Android 12真实四页录音分析、内网上传和完成均通过；最终`qualityGate`175项通过三变体构建与单测、Lint、ktlint、SDK/ABI/16 KB、Native白名单及图标门禁。Java后端定向测试和338项全套测试通过，真实同用户Tone上传成功、非Tone题目400拒绝、文件落盘与健康检查通过；后端提交为`cdfd43a`。公开截图SHA-256为`73AA153AEA33326693549A9935AC3BC371952E0156AE0BFE1C29E6B5CFF5BA51`
清理：真实完成产生的两条训练记录、阶段学习状态及对应媒体轮次目录均按主键和受控路径精确回滚，最终计数均为0；失败联调遗留的受控测试媒体和设备私有PCM/PLP已删除并复核为空。未引入客户端Secret、七牛SDK、长期凭据、新权限或公网域名；合成凭据仍只在Git忽略的evidence/private，公开证据不含账号数据
计划偏差：原顺序为P7.3h发音、P7.3i音节发音后再做P7.3j；用户直接反馈声调页面缺少音频与录音，因此先关闭其安全上传依赖P7.2c-b并提前完成P7.3j。真实数据库的voiceURL列只有255字符，绝对PCM/PLP JSON会超长；调整为先严格验证绝对响应，再保存等价受控相对本地媒体URL，不降低来源校验
计划调整：P7.2c-b以真实权限拒绝、文件结构、落盘和回滚证据标记VERIFIED；P7.3j软件、真实后端及当前华为设备子切片关闭，但按ADR-056在延期外部音频设备门禁完成前保持IN_PROGRESS。随后恢复P7.3h/P7.3i
决策：新增ADR-077并标记VERIFIED；Widget当前“非静音即动画”和客户端七牛上传退化实现不作为迁移契约，以帮助描述、真实资源、P6黄金算法及安全边界决定用户结果
风险：录音、Native分析、上传和后端写操作的主要软件风险已由自动化、真实设备、会话拒绝和精确回滚覆盖；不同外放/麦克风声学链可能改变声调分类，继续由ADR-056外部音频设备场景关闭，不伪记VERIFIED
未执行：ADR-056要求的延期外部音频设备/人工声学门禁；P7.3h、P7.3i、P7.3k及后续训练评估
下一步：迁移P7.3h发音训练，复用已验证录音/清理状态机但保持其空voiceURL契约
提交：见包含本记录的本地Git提交；Java后端提交`cdfd43a`
```

```text
日期：2026-07-14
任务：P7.3g音高控制软件与华为平板真实录音/分析切片
状态：IN_PROGRESS
修改：对照当前Widget、真实API和部署媒体完成Pitch_control纵向链路。Repository将`sound_url`固定为自动领读、`repeat_soundurl`固定为图片标准音；ViewModel把Pitch纳入提示门禁和最多10秒16 kHz单声道Raw PCM录音，转受管RIFF WAV后调用P6 `detectPitch`，按`max(0.5, (pitchHz-200)/18.18)`驱动反馈视频且受媒体时长限制。Compose新增专属帮助、提示音、可点击标准音图片、麦克风、分析状态、Hz结果、动画和完成门禁；只有有效分析后才能翻页/完成。完成Repository契约只提交最终part、空`voiceURL`和`status=2`；未迁移旧源码中从未调用且错误指向评估记录的七牛/PLP函数
验证：先补Repository与ViewModel契约，旧实现分别因领读映射错误和Pitch不属于录音模板失败；修复后定向数据/状态测试通过。真实API确认儿童course1/template6/stage4/part7已解锁，course101/stage22仍锁定且历史9002未改；海报618x460、VP8 640x480/5.082秒视频、4.932秒领读和1.548秒标准音均HTTP 200。华为MRO-W00 Android 12平板完成真实领读、图片标准音、真实麦克风、受管WAV、Native 440.3 Hz、动画首帧和离页零缓存，未触发后端写入。训练Compose完整12项、`debugGate`99任务、`qualityGate`175任务通过，Debug/Staging/Release各196项JVM测试0失败；截图SHA-256为`19F79CA037A31484E1DB2299F2FB0CC6C2E9EA6D4892A29FA2FE022DA197BBFA`
清理：真实录音Raw/WAV和受控播放临时文件均在离页后删除；未产生或提交用户录音。未修改Widget、Java后端、课程/阶段状态、9002、course101/stage22、上传、Secret、权限或Native算法；设备测试包与截图副本在收口时清理
计划偏差：原计划需先判断9002是否应开放；真实API证明现有儿童course1/stage4已提供解锁的Pitch_control，course101/stage22另受正常顺序锁定，因此无需任何部署修改即可修复当前页面。当前只连接用户反馈对应的华为平板，且本轮为避免无回滚工具时制造后端副作用，没有执行真实完成写入
计划调整：P7.3g从NOT_STARTED进入IN_PROGRESS，软件和当前华为平板录音/分析切片关闭；真实完成记录副作用/精确回滚仍作为本节点下一子切片，完成后再进入P7.3h。P7.2c-b继续只阻塞P7.3j，ADR-056继续阻止P7.3g标记VERIFIED
决策：无新增ADR；沿用ADR-068的空语音/无上传边界及ADR-069/ADR-071的逐项冻结、不得按同号开放历史课程约束
风险：当前设备真实音高分析和私有文件清理已覆盖；Android 12手机、人工听感、耳机路由和真实来电仍受ADR-056延期，真实后端完成记录尚未执行
未完成：P7.3g真实完成副作用与回滚、ADR-056延期项、P7.3h-P7.3k、P7.2c-b、P7.4和P7.5c原生180秒真实超时
下一步：完成P7.3g真实完成记录与精确回滚，然后开始P7.3h发音训练
提交：见包含本记录的提交
```

```text
日期：2026-07-14
任务：P7训练页面共享布局审计
状态：IN_PROGRESS
修改：审计当前已实现的六种训练模板。听觉分辨和听觉辨识已有独立居中卡片布局，无需修改；气息、音长、新呼吸一和新呼吸二统一使用最大520dp的说明/媒体内容轴，主提示居中，较长辅助说明在同一轴内左对齐。气息按真实素材保持4:3，音长和两种新呼吸按真实素材保持16:9；共享底栏不再重复右上角题号。音长标准音由图片播放，重复扬声器保持删除；新呼吸扬声器承担用户录音本地回放，功能不重复并继续保留
验证：先为气息增加共享内容轴语义和4:3几何契约，旧实现因缺少`guided-instruction-block`精确失败；修复后完整`TrainingScreensInstrumentedTest`11项连续两轮通过，覆盖六种已实现模板的布局及既有交互。华为MRO-W00 Android 12平板截图确认气息标题/4:3媒体居中、新呼吸长说明与16:9媒体共轴且无重复题号；`debugGate`首次因链式调用格式触发ktlint，修正后99任务通过。截图SHA-256分别为`E155F862DE92F73DE2C2C99D8DE3F7CA9FBA1CA293702C84E96B6AE4A1EB2EDA`和`E7E4574BF8EB27B1D4788CCBA6D60B944821769777EB68AEC4AF27A5F7FB8B2A`
清理：未发现可删除的额外源码或资源；保留新呼吸本地录音回放入口。收口时卸载测试包并清除设备端测试截图；未修改Widget、后端、录音、播放、Native分析、权限、上传或完成记录契约
计划偏差：原预期只复核音长页；实际截图与共享源码表明气息和两种新呼吸也存在说明与媒体轴线不一致，听觉页面则不存在同类问题
计划调整：将同一低风险视觉节点扩展为六种已实现模板的共享布局审计，以公共Guided实现修复四种受影响页面；未实现模板仅继承共享视觉基线，不提前宣称其业务交互完成，不改变P7状态、依赖和后续任务顺序
决策：无新增ADR
风险：共享UI改动已由全部11项训练页面仪器测试覆盖；各模板录音和播放行为未改，既有ADR-056门禁继续有效
未完成：P7.3g-P7.3k、P7.2c-b、P7.4、P7.5c原生180秒真实超时及ADR-056延期项
下一步：恢复P7.3g音高控制契约审计
提交：见包含本记录的提交
```

```text
日期：2026-07-14
任务：P7.3d音长训练宽屏布局修正
状态：IN_PROGRESS
修改：移除音长页底栏独立扬声器按钮，并将其标准音播放能力迁到示范图片点击；删除所有训练模板底栏与右上页码重复的“第N题”。将后端组合文案拆为居中的主提示“请尽可能持续发音 /a:/”和弱化辅助提示“点击图片播放标准音”，与示范图共用最大520dp内容轴；按真实素材把音长图从4:3改为16:9，消除上下灰色空带。录音、提示音、分析、动画和完成契约未改
验证：先更新音长Compose契约并在旧实现确认失败，失败节点精确命中底栏“播放5秒音长示范”按钮；修复后华为MRO-W00 Android 12平板定向用例通过，锁定扬声器/重复题号不存在、说明与图片中心对齐、说明在图片上方、图片16:9、题干完成前不可点且完成后点击触发标准音。两轮平板截图检查后确认16:9消除灰色空带；完整`TrainingScreensInstrumentedTest`11项通过，覆盖目录、气息、音长、新呼吸和两种听觉模板；`debugGate`首次因链式调用换行触发ktlint失败，修正后99任务通过。截图SHA-256为`B728859439A4DE301116C6EB9E56F38CBC0553190E33814D55762DA49E8B9B62`
清理：底栏旧音长扬声器节点和共享重复题号代码已删除，标准音回调只保留图片入口；检查未产生废弃资源或失效引用。测试包和设备端截图在收口时清理；未修改Widget、后端、录音、Native分析、权限、上传或完成记录
计划偏差：原请求聚焦红圈控件和说明位置；第一轮截图进一步暴露4:3容器与16:9素材不匹配产生上下灰带，因此在同一视觉切片补充比例修正和断言
计划调整：局部视觉修正按现有窗口自适应原则完成，不改变P7.3d状态、依赖或后续任务顺序；收口后继续P7.3g
决策：无新增ADR
风险：共享底栏题号删除已由全部11项训练UI测试覆盖；P7.3d仍受ADR-056外部音频门禁保持IN_PROGRESS
未完成：ADR-056延期项、P7.3g-P7.3k、P7.2c-b、P7.4和P7.5c原生180秒真实超时
下一步：恢复P7.3g音高控制契约审计
提交：见包含本记录的提交
```

```text
日期：2026-07-14
任务：P7.3b听觉辨识结果反馈补全
状态：VERIFIED
修改：按用户进一步确认，在保留点击图片先播放对应发音的基础上，将正确或错误反馈音建模为本次图片音的显式后继媒体；只有图片音自然结束才启动反馈音，两段播放期间图片均不可重复选择，反馈完成或任一段失败后恢复选择。答对静音视频/海报、题干解锁和完成记录不变，答错不恢复自动题干重播。帮助文案同步说明两段音频顺序
验证：先修改ViewModel契约测试并确认旧实现失败；修复后测试锁定完整播放列表为题干、错误图片音、失败反馈、正确图片音、成功反馈，且每段反馈结束前选择保持禁用。Repository与ViewModel定向JVM测试通过；华为MRO-W00 Android 12平板以显式串号执行定向Compose测试1项通过；第一次`qualityGate`因新增表达式函数换行触发ktlint失败，按项目格式修正后重新执行175任务全部通过，覆盖三变体构建/JVM、Lint、格式、SDK 31/36、ABI、16 KB、启动图标与Native白名单
清理：未恢复已删除的答错自动题干重播函数；后继媒体随活动播放状态存在，停止、离页或失败不会留下独立队列。未修改Widget、后端、媒体地址推导、录音、权限、上传、翻页或完成记录
计划偏差：上一轮根据“点击图片应播放图片音”移除了反馈音；用户进一步明确图片音后仍需成功/失败听觉反馈，因此最终契约是两者串行，而非二选一
计划调整：新增ADR-074取代ADR-073中完全移除反馈音的部分，保留图片发音优先、答错不自动重播和内网媒体边界；P7.3b继续保持VERIFIED，后续顺序仍为P7.3g
决策：ADR-074
风险：串行后继媒体与当前播放源绑定，迟到完成事件、快速重复点击、离页和失败不会触发孤立反馈音；既有外部音频路由延期风险不变
未完成：P7.3g-P7.3k及既有ADR-056外部音频门禁仍按路线图继续
下一步：恢复P7.3g音高控制契约审计
提交：见包含本记录的提交
```

```text
日期：2026-07-14
任务：P7.3b听觉辨识图片发音纠偏
状态：VERIFIED
修改：按用户确认将听觉辨识图片从对错提交入口改为发音学习入口；Repository优先使用选项显式`sound_url`，正确项复用题干音，其他选项在批准内网范围内从图片同目录/同名MP3推导，中文文件名使用标签括号内带调拼音去调映射。ViewModel点击后只播放选项音频，移除成功/失败反馈音与错误后自动重播题干；答对静音视频/海报、题干播放完成后解锁和完成记录契约保持不变。帮助文案同步说明图片发音行为
验证：Repository测试锁定`child_course_once_tingbian_笔.png`与`笔(bǐ)`映射为`child_course_once_tingbian_bi.mp3`、正确项映射题干音；ViewModel测试锁定正确/错误图片均播放各自音频，播放列表不含成功/失败反馈音且错误后不自动重播。华为MRO-W00 Android 12平板以显式串号执行定向Compose测试1项通过；`qualityGate`175任务通过，覆盖三变体构建/JVM、Lint、格式、SDK 31/36、ABI、16 KB、启动图标与Native白名单
清理：删除原有辨识成功/失败反馈播放目的和错误后重播函数，确认无引用；未修改Widget、后端、题干解锁、成功视觉反馈、翻页或完成记录契约
计划偏差：原P7.3b按Widget迁移对错反馈，但用户确认目标交互应播放被点击图片发音；真实选项没有独立`sound_url`，需在Repository边界按已部署媒体命名约定补齐
计划调整：ADR-073取代ADR-055的反馈音和错误重播部分；P7.3b继续保持VERIFIED，后续任务顺序仍为P7.3g
决策：ADR-073
风险：媒体推导仅接受批准内网URL并由契约测试覆盖；未扩大网络、权限、录音、上传或后端写入边界
未完成：P7.3g-P7.3k及既有ADR-056外部音频门禁仍按路线图继续
下一步：恢复P7.3g音高控制契约审计
提交：见包含本记录的提交
```

```text
日期：2026-07-14
任务：P7.2c-a/P7.3c气息训练行为纠偏
状态：IN_PROGRESS
修改：重新逐行核对Widget `Breath_training/frm.html`和帮助页，确认点击录音只清空窗口并开始采样；最近5项、至少3项、平均值大于45且当前值小于100时触发自动停录和动作视频。Widget把`repeat_soundurl`赋给`success_sound`后从未调用播放；原生Repository不再把它映射为气息成功音，ViewModel删除达标后的额外Media3播放。Compose仅在`breathTriggered=true`、录音已收口且`hasRecorded=true`后把海报切换为动作动画，消除点击麦克风后过早动画和误播`a`
验证：Repository与ViewModel定向JVM测试通过，锁定`repeat_soundurl`不进入成功音、连续3个55样本只自动停录一次、播放列表仍只有初始提示音；华为MRO-W00以显式串号执行定向Compose测试1项通过，录音停止过程中动画不存在、收口后动画和达标文案出现。`qualityGate`175任务通过，覆盖三变体构建/JVM、Lint、格式、SDK 31/36、ABI、16 KB、启动图标与Native白名单。私有真实只读用例在录音前发现合成账号气息阶段按Java顺序规则处于锁定，未绕过锁定或产生后端写入；既有双真机真实麦克风阈值、清理和可逆后端证据继续适用于未修改的采样算法
清理：删除本轮失败诊断截图、UI层级和日志；测试包在收口时卸载，应用私有音频未因失败用例创建。未修改Widget、后端、阈值、录音格式、权限、上传或完成记录契约
计划偏差：原迁移记录把`repeat_soundurl`描述成“成功音”，但Widget执行路径只有变量赋值，没有任何播放调用；真实只读复验原计划进入气息页，当前合成账号在既有后端回滚后该阶段重新锁定，因此停在录音前
计划调整：以旧版源码事实纠正P7.3c媒体契约，不为测试在客户端绕过锁定，也不重复修改后端前置状态。P7.3c仍受ADR-056延期门禁保持IN_PROGRESS；本节点收口后返回P7.3g
决策：ADR-066补充为达标只自动停录、收口后显示动画且不播放`repeat_soundurl`；原音量窗口、阈值和10秒上限不变
风险：消除错误音频反馈和过早动画；真实麦克风阈值算法未改，既有R-009外部听感、耳机、来电和Android 12手机延期项不变
未完成：ADR-056延期项、P7.3g-P7.3k、P7.2c-b、P7.4和P7.5c原生180秒真实超时
下一步：恢复P7.3g音高控制契约审计
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-14
任务：P7.5c标准示范播放纠偏
修改：将康复标准示范播放器从进入页面自动播放改为仅准备媒体并保持暂停；用户点击播放器中央播放键后才播放，完整播放结束后继续通过既有回调解锁录音。同步三条真实康复流程测试为显式点击示范，不改变录音、WAV、AI上传、六元音顺序、轨迹播放或离页清理
验证：先把主壳契约改为点击前真实`PlayerView.player.isPlaying=false`、点击后为true，并在旧实现上精确失败于“用户尚未点击但已播放”；生产修正后定向测试通过，华为MRO-W00真实内网参考视频初始停在00:00且中央播放键可见、录音禁用，点击后真实进入播放；主壳45项0失败；`debugGate`99任务、`qualityGate`175任务通过，覆盖三变体JVM/构建、Lint、ktlint、SDK 31/36、ABI、16 KB、Native白名单和图标门禁。公开截图`evidence/p7/p7.5c-rehab-manual-demo-tablet.png`的SHA-256为`0730CA009278A7B840B747B48E46A6835D38254A9ED4BBEB4F301072A360C2B5`
清理：未新增依赖、权限、网络、后端、录音或缓存路径；确认结果轨迹视频原本已是手动播放且无需修改。测试包与设备端临时截图在最终安装时清理，公开截图不含账号或用户数据
计划偏差：共享视频语义把“首帧已渲染”描述为“视频已开始播放”，而暂停准备也会渲染首帧；为避免扩大训练视频语义影响，本节点不修改共享组件，测试改读Media3真实`isPlaying`。首次`debugGate`只因新增测试导入顺序、缩进和空行未格式化失败，执行仓库ktlint格式任务后重跑通过
计划调整：把用户反馈作为P7.5c窄范围媒体行为纠偏关闭；P7.5c总体仍因原生180秒真实超时和ADR-056延期门禁保持`IN_PROGRESS`，当前业务下一步仍为P7.3g后端副作用核验
决策：新增ADR-076并标记`VERIFIED`；不改变ADR-056或P7.5上传边界
风险：手动播放要求用户多一次明确操作，但避免页面进入或元音切换时突然出声；录音门禁仍要求完整示范，未降低训练约束
未执行：未重复真实5秒录音、AI上传和180秒超时，因为本节点未改这些链路；既有双真机真实AI与取消证据继续有效
下一步：继续P7.3g真实`recordTraining`副作用核验与精确回滚；P7.5c原生180秒真实超时在既定节点补齐
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-14
任务：P7.3a听觉分辨宽屏布局修正
状态：VERIFIED
修改：移除训练题目根容器840dp上限，使标题、题目区与底栏使用完整可用宽度；听觉选项在600dp以上按可用宽高、选项数和行列数计算卡片宽度，单卡最大360dp并在各网格单元居中，Compact保留150dp自适应网格。听觉底栏移除与右上角重复的“第N题”，稳定为左侧上一题、正中播放、右侧下一题或完成；其他录音模板继续显示原底部题号
验证：新增根容器、选项卡宽度/左右对称、播放按钮居中、底部题号不存在及右上页码存在的几何断言；旧实现先因缺少全宽根标识失败。修复后听觉分辨宽屏交互及几何测试、听觉辨识四选项交互测试通过；私密合成账号只读进入真实第二题并采集华为Android 12平板截图，未播放、未完成、无后端写入。`debugGate`99任务通过，公开截图SHA-256为26E17191A541B172962CB8EEE7E6884059908F9F6D4FECC9A9E1B5BD2BFAA543
清理：测试包、设备端截图/XML及Git忽略的临时预览在收口时删除，最终Debug主应用重新覆盖安装并启动。未修改训练数据、播放、完成、录音、上传、权限、后端或Widget
计划偏差：首轮只识别到页面根容器840dp限宽；移除后用户补充截图证明选项卡仍沿用手机150dp规格且底部重复题号位于四等分控制位，需同时修正内容尺度和底栏层级
计划调整：将本轮从单一根限宽修正扩展为P7.3a宽屏选项和底栏完整视觉切片；P7.3a业务状态与后端契约保持VERIFIED，后续顺序仍返回P7.3g
决策：无新增长期ADR；沿用现有按窗口尺寸自适应和宽屏充分利用内容区原则
风险：L1局部Compose布局；听觉分辨与听觉辨识共享Choice网格，因此补测两者，未发现行为回归
未完成：P7.3g及后续训练模板、P7.2c-b、P7.4、P7.5c原生180秒真实超时和ADR-056延期项
下一步：按路线图返回P7.3g音高控制契约审计
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-14
任务：P4.4课程免费购买
状态：VERIFIED
修改：按当前Widget活动链路恢复课程卡勾选、全选、批量购买、卡片与全宽详情直接购买；新增免费领取确认、提交单飞、错误重试和成功提示。Repository只向`POST /order/buyHDCourseFree`提交去重课程ID及兼容字段，严格接受`result=success,msg=free`；成功后刷新可购买列表和训练“我的课程”，不接入微信/支付宝SDK、支付签名、商户凭据或客户端成功旁路
验证：Repository/ViewModel覆盖去重表单、非法请求、协议失败、超时/网络、选择/确认、单飞、成功清理刷新与失败保留；6项定向Compose测试和1项私密参数真实仪器测试通过。合成child账号领取courseID=2前为54门可购买、2门已购、0条匹配订单；原生详情确认领取后为53/3且训练页出现同名课程，后端唯一新增orderID=5890/status=1。`qualityGate`175任务通过，Debug/Staging/Release各193项JVM测试0失败，三变体构建、Lint、ABI与16 KB门禁通过。公开截图SHA-256为4915A4C922D21A1884049416FFA4D08D3826763392B60456D95E56B4EBE81C31
清理：按userID/courseID/orderID/status精确删除orderID=5890且影响1行，JDBC与接口复查恢复0条匹配订单、54门可购买和2门已购；私密账号未输出，临时JDBC源码/类与远端/tmp工具在收口时删除。未修改Widget或远程Java源码，未新增支付SDK、权限、Secret、交易流水或真实扣款能力
计划偏差：P3.2a与ADR-017原范围排除购买；用户指出旧版存在购买入口后重新审计，确认支付页虽显示微信文案，但活动代码只调用Java后端免费发课，真实`buyHDCourse`和`wxPayPlus`已注释
计划调整：新增并关闭P4.4，只恢复免费发课结果；P4重新关闭，后续顺序返回P7.3g。真实支付继续属于当前范围外，不以免费订单冒充扣款
决策：ADR-072转为VERIFIED；免费发课与真实支付边界固定
风险：R-020转为VERIFIED；免费文案、单飞、幂等与精确回滚均有真实证据
未完成：真实微信/支付宝支付仍明确排除；P7.3g及后续训练模板、P7.2c-b、P7.4、P7.5c原生180秒真实超时和ADR-056延期项仍未完成
下一步：P7.3g音高控制契约审计，不沿用9001老人课程开放假设
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-14
任务：P3.14课程全宽详情
状态：VERIFIED
修改：保留课程首次进入的全宽四列列表；Expanded选择课程后不再组合左侧课程列表与右侧详情，改为只渲染全宽详情和关闭入口；关闭后恢复列表，Compact独立详情路由和全部数据状态契约不变
验证：`quickCheck`与最终`debugGate`通过；华为MRO-W00 Android 12平板以显式串号执行课程首次列表、仅全宽详情、主壳选择/关闭/再选择3项Compose仪器测试，全部通过；Debug APK覆盖安装并启动，恢复物理2800x1840窗口后真实合成会话显示课程详情且无左侧课程卡片栏。公开截图SHA-256为62814AB92749DFD7E65465A8ABE8B1D62AE69349858CE272B2D744FE6ADCFBC6
清理：仪器测试包已卸载，设备窗口覆盖已重置，主Debug应用重新覆盖安装并停留在课程全宽详情；临时私有截图/XML已删除。课程源码、测试和文档引用检查未发现废弃双栏比例或可继续删除内容；未修改Widget、后端、课程数据契约或当前P7.3f文件
计划偏差：原P3.6验收要求详情态保留左侧课程列表，本轮用户明确要求只显示详情；主壳旧集成测试还要求在左栏直接替换课程，已改为详情中不显示其他课程、关闭返回列表后再选择。定向仪器测试留下1840x2800窗口覆盖，真实页面验收前已发现并恢复物理2800x1840
计划调整：新增P3.14取代P3.6的课程双栏呈现，但保留P3.6首次零详情请求、选择/加载分离、刷新、请求去重和状态恢复证据；资讯全宽详情及后续P7顺序不变
决策：课程和训练目录现在统一采用“首次全宽列表、选择后全宽内容、显式返回列表”的宽屏信息层级；没有新增长期架构或后端决策
风险：无新增风险；本轮为L1局部Compose布局，未运行不相关的完整仪器套件或`qualityGate`
未完成：P7.3g及后续训练模板、既有ADR-056延期项
下一步：按路线图返回P7.3g音高控制契约审计
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-14
任务：P7.3f新呼吸二契约与计划调整
状态：IN_PROGRESS
修改：冻结当前Widget、Java查询、真实API和媒体事实；确认部署NewBreathTwo不是历史老人课程9002，而是child course1/template6的stage26，两页分别为part85和part86。Repository新增模板精确完成；ViewModel复用受管WAV/本地静音/回放但要求两页分别录音，未录音拒绝翻页或完成，翻页删除上一页WAV并重置状态；Compose两页使用16:9手工启动有声指导视频、专属帮助、录音/分析/本地回放和最终完成控件。修复导航与loadQuestion重复取消清理协程导致上一页WAV可能残留的问题
验证：真实合成child账号getMycourses返回course1和既有course101夹具，course1的tempateID为6；getCourseStage返回stage26/NewBreathTwo_training/partsTotal=2且初始status=0；getPartInfo两页分别返回part85/86。Java CourseCatalogQueryRepository证明临时stage25状态可让stage26变为status=1，无客户端旁路。两张PNG及两段1920x1080 H.264/AAC MP4均HTTP 200，视频分别39.3秒与72.0秒。Repository/ViewModel/Compose覆盖最终part86空语音、模板拒绝、两页新录音门禁、10秒录音、WAV/静音/回放、跨页清理与单飞完成；debugGate 99任务、qualityGate 175任务通过，三变体各187项JVM测试0失败。华为Android 12平板完整仪器85项0失败，18项私有/外部条件用例按设计跳过；私有真实流程完成两页视频首帧、两次麦克风、两次本地回放和后端完成，Galaxy Android 16手机完成相同两页后离页且零后端写入。公开截图SHA-256分别为A8E18AB537E667D98F257365D1BE63DF5DF13ADF0BD21E7A7FB3C8A32C34CAC7和E04C3CA6AF4F12760A38ED0F7AD8CDBA84EB8F30C1773164FF2270CDACB166E4
清理：三次临时stage25前置状态均以精确主键删除；两次因验收脚本等待视口外LazyColumn行而已真实完成的training/stage26副作用均按part86、空uploadVoice、status=2、learnedTimes=1和精确主键删除，最终training/stage25/stage26均为0。双机应用私有audio目录为空；账号、密码、JSESSIONID、诊断截图/XML与JDBC工具仅在Git忽略目录或远端/tmp，收口时删除。未修改Widget、远程Java源码、9002-9009、权限、域名、上传或Secret；远程既有AI服务脏改动保持原状
计划偏差：原路线图按名称顺序把新呼吸二放在9001之后，真实数据库和API证明9002是Pitch_control，唯一部署NewBreathTwo是儿童模板6中的stage26。首个ViewModel测试还发现previous/next与loadQuestion重复调用cancelActiveRecording，会由第二次调用取消第一次待执行的WAV删除；真实验收脚本最初又把视口外stage26未被Compose当成阶段缺失，后端事实和主动滚动证明只是LazyColumn虚拟化
计划调整：P7.3f使用现有child合成账号和带唯一标记的零费用course1订单夹具，临时stage25状态只用于测试并全部回滚。录音清理由loadQuestion作为单一入口，previous/next只停止媒体；阶段验收先等待可见首行再主动滚动到stage26，不放宽超时或锁定。软件、当前双设备和真实后端子切片关闭，但P7.3f仍受ADR-056阻止并保持IN_PROGRESS
决策：ADR-071转为VERIFIED；真实映射、逐页有效录音、跨页清理、服务端解锁和最终空语音边界已实现。ADR-056外部门禁不变
风险：R-004的P7.3f路由和行为漂移已缓解；R-009的当前设备Raw/WAV格式与清理已缓解，人工听感、耳机路由、真实来电和Android 12手机仍未执行
未完成：P7.3g-P7.3k、P7.2c-b、P7.4、P7.5c原生180秒真实超时及ADR-056延期项
下一步：P7.3g音高控制契约审计，不沿用9001老人课程开放假设
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-14
任务：P7.3e新呼吸一可先实施切片
状态：IN_PROGRESS
修改：冻结Widget与真实course/stage/part9001契约，只把template9001从elder_legacy规范为elder并把stage9001从历史template9000关联到9001，9002-9009保持隐藏。原生NewBreathOne页面使用真实海报和用户手工启动的92.53秒指导视频；支持最多10秒16 kHz单声道Raw PCM、规范RIFF WAV、本地Native静音检测、有效录音保留/回放、静音/失败/重录/离页/完成清理，最后一题仅提交空voiceURL和status=2。登录/注册手机号本地格式同步兼容后端已接受的现代1[3-9]号段
验证：Repository、ViewModel和Compose覆盖模板拒绝、十秒配置、Raw转WAV、有效/静音/Native失败、分析中离页、重录、本地播放成功/失败、未录音禁止完成和单飞完成；debugGate 99项、qualityGate 175项通过，Debug/Staging/Release各185项JVM测试0失败，三变体构建、Lint、格式、SDK 31/36、ABI、16 KB、启动图标和Native白名单均通过。华为Android 12平板完整常规仪器82项、16项私有/外部条件用例按设计跳过、0失败；私有真实用例另行完成elder目录、指导视频首帧、真实麦克风、静音检测、本地WAV回放和完成。Galaxy Android 16手机完成同一真实录音/回放链路并离页清理。后端本次生成1条training和1条course_stage_status，精确核对空语音/status=2后按主键与完整条件删除，回读0/0；9001保持开放且9002-9009仍隐藏。公开截图SHA-256分别为028BDB756A13583B4FB8DE1C82B08CF10D0AF5D1AECD60EB7175040250E01F7D和B4882269B2CD96D8980F5A2D28A61619280D4434A57F69492ED4785E0AA92314
清理：双设备应用私有audio目录最终均为空；公开截图不含账号或用户录音，账号凭据只保存在Git忽略的evidence/private。测试完成记录和阶段状态已精确回滚，免费课程归属及9001部署开放配置保留供后续复验；未新增上传、Secret、权限、域名、SDK或后端源码改动，远端既有AI服务用户改动保持原状。设备端截图副本和测试包在节点收口时删除，Debug主应用最终覆盖安装并启动
计划偏差：原计划只需建立elder账号后直接验收，实际账号已有9001订单但目录为空；权威数据库证明template9001仍为elder_legacy且stage9001仍指向9000。真实账号号码还属于后端接受而旧Widget枚举表达式拒绝的现代号段。进一步审计显示9002实际是Pitch_control，不是路线图下一项NewBreathTwo，9001同号关系不能泛化
计划调整：按ADR-069只规范并开放9001，9002-9009保持隐藏；后续节点先冻结真实映射再决定最小部署修改。按ADR-070把手机号本地结构改为1[3-9]加9位数字，不重建账号或绕过认证。P7.3e软件、当前双设备和真实后端子切片关闭，但节点继续受ADR-056阻止并保持IN_PROGRESS；严格顺序转P7.3f契约审计
决策：ADR-069和ADR-070标记VERIFIED；ADR-056延期范围和P7.2c-b在Tone前的安全上传门禁不变
风险：R-004中NewBreathOne路由、部署开放和当前设备行为已缓解；R-009的人工听感、耳机路由、真实来电和Android 12手机仍未执行，未用平板、当前版本手机或可控音源冒充通过
未完成：P7.3f-P7.3k、P7.2c-b安全上传、P7.4、P7.5c原生180秒真实超时；P5.4b2a2人工听感/耳机/真实来电和P5.4b2b Android 12手机
下一步：P7.3f先冻结NewBreathTwo真实Widget、数据库和API映射，不使用9002同号假设
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-14
任务：P7.2c-b上传依赖审计与路线图调整
状态：NOT_STARTED
修改：逐文件哈希并核对剩余7个Widget训练模板的上传定义、调用点和最终记录字段；确认NewBreathOne/Two、Pronounce、Syllable、Word只提交空`voiceURL`，Pitch仅有从未调用且错误指向评估记录的历史上传函数，Tone才实际上传PCM+PLP并提交JSON URL。核对部署Java `/evaluation/uploadVoice`仅按非空、50 MiB和扩展名保存到评估目录，不能原样冒充训练安全端点；新增脱敏调用图证据并把P7.2c-b硬依赖移动到P7.3j之前
验证：7个模板共21个HTML文件SHA-256已采集；`uploadFilesToQiniu`调用点检索证明Pitch定义1次/调用0次、Tone定义1次/调用1次；每个模板的`recordTraining/recordEval/voiceURL`调用点逐项核对。远程Java控制器、存储服务和OpenAPI映射只读检查完成，证据JSON可解析且隐私字段均为false
清理：未下载、输出或提交七牛Secret、Cookie、账号、录音或数据库内容；未修改Widget和远程后端。远程后端已有AI服务用户改动保持原状，本节点未触碰；无临时源码或设备文件
计划偏差：原路线图假设NewBreathOne/NewBreathTwo/Pronounce/Syllable/Word/Pitch/Tone都需要上传，因此把P7.2c-b排在P7.3e前；真实调用图否定该依赖，提前实现上传会扩大客户端与后端范围
计划调整：按ADR-068将顺序改为P7.3e-P7.3i、P7.2c-b、P7.3j、P7.3k；P7.3e先使用elder course/stage/part9001完成10秒本地录音回放和空URL结果。P7.2c-b仍是Tone前硬门禁，不取消安全要求
决策：新增ADR-068并标记VERIFIED；不迁移Pitch死代码，不用评估路径冒充训练端点，不复制七牛插件或Secret
风险：R-003范围收敛到首个真实上传消费者Tone，但状态保持IN_PROGRESS；现有评估端点内容校验不足，P7.2c-b仍须在P7.3j前关闭
未完成：P7.3e-P7.3k实现、P7.2c-b安全上传、P7.4、P7.5c原生180秒真实超时及ADR-056延期外部场景
下一步：P7.3e新呼吸一纵向切片
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-14
任务：P7.3d音长训练可先实施切片
状态：IN_PROGRESS
修改：按真实Widget `Duration_training`迁移提示音自然结束门禁、独立示范音、最多5秒16 kHz单声道Raw PCM录音、应用私有RIFF WAV封装和P6 `detectDuration`本地分析；有效结果按0.5至5.0秒控制树动画并由播放器限制在实际媒体时长内，零值回退2秒。录音、WAV和分析任务支持成功、失败、重试、翻页/离页清理；最后一题仅提交空`voiceURL`、当前turn和`status=2`。未迁移旧页面从未消费结果的`hcopyCustom`调用
验证：Repository、ViewModel和Compose覆盖真实stage21/part73解析、5秒配置、Raw到WAV字节、Native成功/零值/失败、单飞、分析中离页、示范音、反馈动画与完成；`debugGate --rerun-tasks`99项和`qualityGate`175项Gradle任务通过，Debug/Staging/Release各179项JVM测试0失败，三变体构建、Lint、格式、SDK 31/36、ABI、16 KB、启动图标和Native白名单均通过。华为Android 12平板横向与Galaxy Android 16手机用应用内公开确定性音源经真实扬声器/麦克风分别检测4.0秒和4.7秒、显示树动画且缓存为0；华为另一次完整流程提交stage21/part73后正常解锁stage22。数据库从0条训练/0条阶段状态临时增加为5/5，再按冻结基线删除5/5并由JDBC和API双重回读为0/0。公开截图SHA-256分别为`A26E3CC5EAE66D3CAC8842D8A993D99DC63DB6E71F8BE0486FC857833E8FCAA1`和`66F9774C8631A3FFC90527ED5F9E87D1CD44FC05A75C4899A61D33CDECBFC1AD`
清理：录音Raw PCM和分析WAV只存在应用私有缓存，成功、失败、离页和重录路径均删除；双机最终缓存为0，测试APK和设备端证据副本已删除，华为恢复自动旋转，最终Debug主应用已覆盖安装。远端临时JDBC源码/基线和本地Git忽略工具均已删除；未新增依赖、权限、域名、后端代码、真实用户语音或生产凭据
计划偏差：路线图最初只知道后端相邻阶段，首次探针误把stage20发音训练当作音长候选；正确读取全部阶段和最终题后确认音长是stage21/part73，错误探针未进入契约。Widget源码另有“10s”过期注释，但执行定时器和帮助页均为5秒，按运行事实修正。真实后端`SimpleResponse.success()`返回`result=success`而非`ok`，首两条前置请求已落库后先核对阶段/计数再继续，未重复提交。华为自然方向为横向，错误使用`user_rotation=1`产生的竖向截图被丢弃，按display事实以rotation0重跑横向证据
计划调整：P7.3d软件、当前双设备和真实后端子切片关闭，节点仍受ADR-056延期外部音频门禁阻止并保持IN_PROGRESS。下一节点转P7.2c-b安全上传，先建立真实上传契约再进入首个上传模板
决策：ADR-067转为VERIFIED；5秒、本地音长、无PLP消费和空`voiceURL`边界已由双设备和可逆后端验证。ADR-056延期范围不变
风险：R-004的音长模板路由和行为漂移、R-009的当前设备格式/清理风险已缓解；R-003训练上传仍约束P7.2c-b。未以扬声器可控音源或华为平板冒充人工听感、耳机、真实来电或Android 12手机门禁
未完成：P7.2c-b、P7.3e-P7.3k、P7.4、P7.5c原生180秒真实超时；P5.4b2a2人工听感/耳机/真实来电和P5.4b2b Android 12手机
下一步：P7.2c-b安全训练语音上传契约与纵向切片
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-14
任务：P7.2c-a/P7.3c气息训练可先实施切片
状态：IN_PROGRESS
修改：以`Breath_training`建立首个训练录音纵向链路：提示音自然结束后才允许录音，固定16 kHz单声道PCM和10秒上限，逐AudioRecord缓冲区发布非合并音量样本；按Widget最近5项、至少3项、平均值大于45且当前值小于100的条件触发动作动画、自动停止与成功音。支持手工停止、权限拒绝、录音失败、系统中断、翻页/离页清理；最终题只提交一次空`voiceURL`、UUID turn和`status=2`并刷新阶段。新增Repository、ViewModel、AudioCapture、Compose及双设备真实流程测试
验证：`quickCheck`、`debugGate`和最终`qualityGate`通过；完整门禁175项Gradle任务，Debug/Staging/Release各174项JVM测试0失败，三变体构建、Lint、格式、SDK 31/36、ABI、16 KB、启动图标和Native白名单均成功。华为Android 12平板与Galaxy Android 16手机分别以另一台设备循环播放公开确定性测试音源，目标设备均使用真实麦克风触发动作动画并清理私有音频；最终APK在两机的气息页面定向仪器测试各1项、0失败。华为完整真实流程在Java后端创建stage17/18/19三条前置/目标记录，精确核验stage19最终part、空`voiceURL`和`status=2`后删除对应training/status记录，回读stage17-20全部恢复未学习。公开截图SHA-256分别为`A15AB206F1DEED243ED9038A4F08228EC21CC5B858ED69953DE2666021434E4F`和`97A585C248965C966420F626FAC9551B9D65A88804F9A1807921154DCA0026E2`
清理：测试音源使用已提交的公开黄金资产并只暂存于应用缓存；播放测试恢复媒体音量并删除临时文件，录音成功、停止、失败、中断和离页均删除当前PCM。真实后端训练和阶段状态已按本次新建ID精确回滚；未提交真实语音、账号、Cookie、序列号或数据库快照，凭据继续只存在Git忽略的`evidence/private/`。两机测试包已卸载、应用私有音频缓存为0，三星外部临时音源已删除；华为保持物理2800×1840并恢复自动旋转，两机最终Debug主应用均已覆盖安装并启动到前台
计划偏差：最初用`StateFlow`同时承担界面电平和阈值采样，相同持续PCM会被合并，无法形成Widget要求的连续样本窗口；最初按-60..0 dBFS映射时华为扬声器到麦克风的确定性样本最高仅约30，不能触发旧阈值45
计划调整：界面当前值继续使用`StateFlow`，阈值判断改用逐缓冲区`SharedFlow`并由重复相同PCM单测锁定；归一化改为-90..0 dBFS到0..100，安静-60 dBFS约33仍低于阈值，双设备受控约-42 dBFS约53可触发。Widget窗口和阈值数值不变。P7.2c-a/P7.3c当前设备子切片关闭但节点状态不越过ADR-056；下一节点改为不依赖上传的P7.3d
决策：新增ADR-066并标记`VERIFIED`；ADR-056保持`VERIFIED`的延期决策，相关功能节点保持`IN_PROGRESS`
风险：R-004中气息模板的软件与当前设备风险已缓解；R-009的人工听感、耳机路由、真实来电和Android 12手机门禁未执行，未用平板、当前版本手机或可控音源冒充通过；R-003训练上传风险不适用于本模板的空`voiceURL`，仍约束后续上传模板
未完成：P7.3d-P7.3k、P7.4、P7.2c-b安全上传、P7.5c原生180秒真实超时；P5.4b2a2人工听感/耳机/真实来电和P5.4b2b Android 12手机
下一步：P7.3d音长训练纵向切片
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-14
任务：P7.5c真实AI与取消切片
状态：IN_PROGRESS
修改：扩展真实康复仪器测试，在固定非用户`a`元音下断言真实结果仅有一次POST、成功后音频缓存为空；新增录音中离页零POST与上传中离页单POST取消测试，均要求应用私有PCM/WAV清理。生产康复代码、接口和六元音顺序未改变
验证：`quickCheck`、`debugGate`和`qualityGate`通过，完整门禁共204项Gradle任务，三变体JVM/构建、Lint、格式、SDK 31/36、ABI、16 KB、启动图标和Native白名单均成功；华为Android 12平板和Galaxy Android 16手机均使用真实麦克风录制5秒并在约1分钟内获得AI轨迹，两机各恰好一次POST且成功后缓存为空；两机录音1秒后离页均零POST并清理，华为进入真实上传后离页为一次POST、客户端取消并清理。公开截图SHA-256分别为`4AACB8C73316B37894080D1A20903640F07BD5AE2DED8EDA078758CBAE75CE3B`和`2A48858B8685614A20A2ADA026C448E7127600F47B11FB52DEB5A02F510F31A2`
清理：固定输入复用既有公开测试资产`vowel-a.wav`，未保存或提交真实用户语音；账号、密码和中间截图仍只在Git忽略的`evidence/private/`。公开证据仅含康复页面与合成元音轨迹；应用私有`cache/audio`由仪器断言为空，未新增后端、依赖、权限或临时脚本
计划偏差：原取消测试离开康复后进入课程页，课程列表自身会发POST，导致“零AI上传”无法由脱敏方法日志区分；改为进入只发GET的“我的”页后，零POST严格对应录音取消未上传。华为第一次结果截图恰逢Surface黑帧，重新执行最终测试后获得可见红/绿轨迹并同时验证成功清理
计划调整：双真机真实AI和离页取消子切片关闭；P7.5c仍因原生180秒真实超时及ADR-056延期外部音频门禁保持IN_PROGRESS。下一节点恢复P7.2c，180秒真实超时须在最终延期硬件验收前补齐
决策：ADR-054保持IN_PROGRESS，受控RIFF WAV、单请求、固定内网媒体和手工重试边界不变；ADR-056延期范围不变
风险：R-018的软件上传、双机真实回显和离页清理风险进一步降低；未以约1分钟正常成功响应冒充180秒超时，也未以平板或当前版本手机冒充延期耳机、来电、听感和Android 12手机场景
未完成：原生180秒真实超时UI；P5.4b2a2人工听感/耳机/真实来电、P5.4b2b Android 12手机；P7.2c及后续模板
下一步：P7.2c录音训练公共执行链路
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-14
任务：P3.12/P3.13联合候选
状态：VERIFIED
事实：连续视觉反馈已经同时修改共享顶部栏、五个一级页面、多个二级页面、内容最大宽度顺序和同一组Compose几何测试；两节点无法形成可独立构建和独立验证的中间提交
计划偏差：原路线图把P3.12页面视觉结构和P3.13横竖屏适配列为两个默认提交节点，实际所有权和验证边界交叉
计划调整：保留P3.12与P3.13编号及各自验收条件，合并执行quickCheck、debugGate、华为横竖屏与关键二级页面、完整质量门禁、清理和一次本地Git提交；不得用联合验收省略任一节点要求
修改：完成共享48dp品牌蓝顶部栏、模式标签归位、课程/资讯/训练下拉刷新、资讯全宽详情、课程四列网格、个人中心填充、康复与训练内容全宽；修正所有已实现页面的最大宽度约束顺序和横竖屏回退，恢复训练目录“我的课程”标题，退出按钮固定最小48dp并与Expanded底部对齐
验证：`quickCheck`、`debugGate`、`qualityGate`通过；华为Android 12平板竖向独立执行23项一级/详情/编辑/记录/设置/康复仪器方法，横向独立执行7项主壳/课程/资讯/康复/个人中心和7项训练仪器方法，全部通过。三变体SDK 31/36、ABI、16 KB、启动图标和Native白名单门禁通过；最终真实会话截图见`evidence/p3/p3.12-news-list-tablet.png`、`evidence/p3/p3.13-final-portrait-tablet.png`和`evidence/p3/p3.13-final-landscape-tablet.png`
清理：删除各页面重复顶部栏、常驻刷新行、Expanded资讯重复列表及失效导入；临时设备XML仅保留在Git忽略的`evidence/private/`，公开证据不含账号或凭据；代码、构建、测试和文档引用检查未发现可继续删除的本节点内容
决策：ADR-063、ADR-064、ADR-065转为VERIFIED；没有改变内网后端、底部主导航、P7训练契约或延期音频门禁
风险：整类Compose仪器在同一进程连续运行会受华为弹窗/播放器与首帧时序污染而产生非确定失败；本节点按方法独立仪器进程复验全部相关横竖屏集合，生产行为和各目标方法均通过。该运行器隔离问题不改变功能状态，后续完整仪器应继续使用独立进程或Android Test Orchestrator
未完成：P3范围无；P7.5c真实双机AI回显及ADR-056延期的听感、耳机、来电和Android 12手机门禁仍按原编号保留
下一步：按路线图先完成P7.5c现有双真机真实发声AI回显，再返回P7.2c与后续模板
提交：见包含本记录的本地Git提交
```

禁止只写“已完成”；验证栏必须包含命令、报告、截图、设备或样本路径。

## 会话记录

```text
日期：2026-07-11
任务：P0.1
修改：合并项目/架构与质量/安全文档；专题和参考资料分类；Codex规则回归AGENTS.md
验证：rg旧路径结果0处；Markdown本地链接断链0处；顶层文档8份、总计11份；状态值检查通过
决策：根目录只保存全项目当前事实源；不为单次会话新增总结文档
风险：无新增风险
未完成：无
下一步：P0.6 收集目标手机、最低Android版本、CPU ABI和发布渠道
提交：当前目录未初始化Git，无法提交
```

```text
日期：2026-07-11
任务：P0.1
修改：在原生迁移工程根目录初始化Git仓库，默认分支设为main
验证：git rev-parse --show-toplevel；git branch --show-current；git status --short --branch
决策：无新增决策
风险：无新增风险
未完成：尚未创建初始提交
下一步：P0.6 收集目标手机、最低Android版本、CPU ABI和发布渠道
提交：尚未提交，等待初始提交范围确认
```

```text
日期：2026-07-11
任务：P0.2-P0.7
修改：生成Widget与后端机器快照；建立旧音频探针；固定Android 12/API 31与arm64-v8a；记录签名、性能、契约和Secret证据
验证：120页面/27脚本/11训练模板/9评估模板；57唯一接口；两次旧模块输出一致；五次真机启动；APK证书与私钥文件搜索
决策：minSdk=31；发布必须包含arm64-v8a；发布渠道暂不确定
风险：公网代理异常、真实账号污染、黄金矩阵缺失、旧私钥缺失、凭据未轮换
未完成：P0.3、P0.4、P0.5、P0.6、P0.7未达到退出条件，P0总体BLOCKED
下一步：按“下一步（严格顺序）”解除外部阻塞，不创建Android工程
提交：尚未提交
```

```text
日期：2026-07-12
任务：P0.3-P0.7阶段重划
修改：确认内网Java后端地址；授权采集真机真实账号五入口；简化P0；将语音最终等价移至P6，将签名/渠道/供应商治理移至P8
验证：10.10.16.135:5000与:8080健康检查UP；真机登录成功；训练、康复、课程、资讯、我的均加载；私有截图受.gitignore保护
决策：复用现有Java后端，不恢复公网域名，不重写后端；P0达到原生工程开工条件
风险：内网HTTP需最小范围明文例外；私有证据不得进入Git
未完成：Android工程尚未创建
下一步：P1.1创建Gradle Kotlin DSL工程和基础CI
提交：尚未提交
```

```text
日期：2026-07-12
任务：项目执行规则
修改：将路线图明确为可更新执行基线，并补充计划偏差、影响评估和修订流程
验证：AGENTS.md、ROADMAP.md、README.md、DECISIONS.md和PROGRESS.md规则一致
清理：审计仓库文件和旧文档路径，未发现可安全删除的废弃内容；私有证据继续受.gitignore保护
计划偏差：原规则只要求计划变化时更新文档，没有明确要求根据实际证据主动重新规划
计划调整：实际情况偏离预期时先记录证据；涉及阶段、范围、顺序、依赖或验收条件时先修订路线图，再继续实施
决策：实际证据优先于原计划假设；节点验收前清理废弃内容，验收后立即提交Git；两者均不得降低现有门禁
风险：无新增风险
未完成：无
下一步：按更新后的规则执行P1.1
提交：见包含本记录的初始P0提交
```

```text
日期：2026-07-12
任务：P1.1范围调整
修改：记录当前只使用本地Git；P1.1由远程CI改为可重复执行的本地构建验证
验证：git remote -v无输出；AGENTS.md、ROADMAP.md、DECISIONS.md和PROGRESS.md边界一致
清理：未生成.github或其他平台CI文件，无废弃内容需要删除
计划偏差：原P1.1包含基础CI，但当前未选择代码托管平台且用户明确暂不提交GitHub
计划调整：保留Gradle本地构建和测试门禁；远程CI推迟到用户明确指定托管平台后再加入路线图
决策：当前不创建远程仓库、不添加remote、不执行push，仅按节点提交本地main分支
风险：本地提交暂时没有异机备份；不影响P1开发，但需由用户自行保障磁盘数据安全
未完成：P1.1工程实现尚未开始
下一步：按调整后的范围执行P1.1
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：迁移范围决策
修改：确定hcopyCustom本地重写、保留正式包名、仅内网本地交付，并移除短信/微信/支付/推送和商店发布
验证：PROJECT、ROADMAP、FEATURES、QUALITY、DECISIONS、RISKS、音频指南和P0参考的当前范围一致
清理：删除当前路线图和功能矩阵中已排除能力的实施任务；保留历史基线与官方资料供未来范围变化考证
计划偏差：原计划要求完整认证、第三方SDK和渠道发布，超出用户当前目标
计划调整：P2只做密码登录；P6本地重写PLP；P8改为本地APK交付验收；正式包名保留且Debug增加.debug后缀
决策：只访问10.10.16.135内网；不发布；不做短信、微信、支付和推送
风险：旧私钥缺失导致同包名不能覆盖旧客户端；以Debug后缀并存规避。训练上传安全路径仍待P7前确认
未完成：P1.1工程实现尚未开始
下一步：按收缩后的范围执行P1.1
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P1.1
修改：创建Kotlin/Compose单模块工程、Gradle Kotlin DSL、Version Catalog、Gradle 8.13 Wrapper、单元测试、verifyLocal任务和D盘构建脚本
验证：tools/gradle/Invoke-LocalBuild.ps1成功完成43个任务；testDebugUnitTest为1测试/0失败；aapt确认包名com.yuanyin.children、minSdk31、targetSdk36；APK 28,785,680字节，SHA-256 ed6783d3e8a1793d34f94967529ad3ca298dbbc6e360ea6fcd4ef0affaf54c9a
清理：构建产物由**/build忽略；未生成远程CI、local.properties或平台凭据；无废弃源文件
计划偏差：AndroidX Core 1.19.0、Lifecycle 2.11.0和Activity 1.13.0要求API 37/AGP 9.1，超出已安装API 36；Wrapper默认10秒下载超时不足
计划调整：锁定Core 1.17.0、Lifecycle 2.10.0、Activity 1.12.4兼容线；Wrapper网络超时设为120秒并保留官方SHA-256校验
决策：采用ADR-018工具链；工程暂保持单一app模块，数据层落地时再选择DI
风险：当前SDK最高API 36，未来升级AndroidX前必须先核对minCompileSdk和AGP要求
未完成：P1.2变体和内网环境尚未配置
下一步：执行P1.2
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P1.2
修改：新增Debug/Staging/Release构建类型、包名后缀、BuildConfig内网地址注入、INTERNET权限和精确Network Security Config；verifyLocal覆盖三变体构建与测试
验证：verifyLocal成功完成147个任务；Debug/Staging/Release各3测试、0失败；aapt确认包名分别为com.yuanyin.children.debug、com.yuanyin.children.test、com.yuanyin.children；三份合并Manifest均无全局usesCleartextTraffic；公网URL负向注入以退出码1被拒绝
清理：构建与测试产物继续由**/build忽略；未引入公网域名、第三方SDK、密钥或远程配置；无废弃文件
计划偏差：无
计划调整：无
决策：采用ADR-020三构建类型；Release当前保持未签名，P8本地交付时再处理签名
风险：正式包名因旧私钥缺失仍不能覆盖旧客户端，Debug/Staging后缀用于并存验证
未完成：P1.3主题和自适应壳尚未实现
下一步：执行P1.3
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P1.3
修改：实现Material 3明暗主题、颜色/字体/形状/布局令牌、五入口Navigation Suite、自适应空状态及手机/平板预览
验证：verifyLocal三变体147任务成功；三变体各4测试、0失败；API35手机1080x2400显示底部导航，API35平板2560x1600显示导航轨；两种窗口五入口切换均产生2个对应文本节点；截图SHA-256为39495ca90ea8da58ec0bd751dcdcbdc8aa744805a9a7f0685289b2c17ebfefb0和abd909f10f552e40fcc23f7996b6924daf6aa9f142a250e296cc4e2b870ba540
清理：删除临时UI层级XML；保留两张无用户数据的验收截图；修复RTL Article图标弃用警告和宽屏Modifier约束顺序
计划偏差：平板首张截图显示fillMaxWidth先于widthIn导致内容分隔线过宽
计划调整：交换Modifier顺序并重新构建、安装和截图，宽屏内容稳定限制为960dp
决策：采用ADR-021；当前页面使用真实空状态，不伪造后端数据
风险：本节点使用模拟器验证自适应UI，厂商真机布局在P1退出前补充
未完成：P1.4网络与错误基础设施尚未实现
下一步：执行P1.4
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P1.4
修改：新增Retrofit/OkHttp/serialization网络模块、进程内JSESSIONID CookieJar、统一NetworkResult/AppError、取消透传、安全日志拦截器、Application组合根和MockWebServer测试
验证：verifyLocal三变体147任务成功；Debug/Staging/Release各9测试、0失败；MockWebServer验证未知JSON字段、Cookie回传、401/超时/离线/解析/取消映射及查询/Header/Body日志脱敏；真实内网health为UP
清理：无临时服务或测试文件；构建产物继续忽略；未添加请求体日志、生产凭据、持久Cookie或第三方SDK
计划偏差：OkHttp 4.12的JavaNetCookieJar位于okhttp3包，初始代码误用了OkHttp 5包路径
计划调整：依据已解析JAR类名修正导入，保留Retrofit 3.0传递依赖兼容的OkHttp 4.12稳定线
决策：采用ADR-022手工AppContainer；P2.2再实现会话持久化和退出清理
风险：进程终止会清除当前Cookie，符合P1基础层边界但尚不满足P2会话验收
未完成：P1.5质量门禁尚未实现
下一步：执行P1.5
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P1.5
修改：新增ktlint、严格Android Lint、Compose模拟器仪器测试、Gradle依赖SHA-256校验元数据、Android 12数据提取规则和qualityGate/verifyDevice入口；按当前Widget原样复用启动图标
验证：qualityGate成功完成163任务；Debug/Staging/Release各9单测、0失败；yuanyin_phone_api35执行1个五入口Compose测试、0失败；两次clean assembleRelease的APK SHA-256均为9B94AB2C864FEEA42C555006438AF815A3CF24EE736F35D3EEB789EB42526287；Widget与原生图标SHA-256均为B03E882EE9647FB38E3F6C0DCADD320079018665D5F9B911B1C9BA1CED635FFD
清理：删除自适应图标试验文件与空资源目录；构建产物继续忽略；模拟器保留开启供用户演示，未产生用户数据
计划偏差：USB真机未连接，P1.5设备门禁改用API35手机模拟器；用户进一步明确原生客户端应尽可能复刻当前Widget，而非重新设计视觉
计划调整：P1.5使用模拟器完成非硬件UI门禁，音频/ABI/性能仍按后续节点要求真机验证；P2起每个业务切片增加Widget资源、文案、布局和交互对照证据，P1.3仅视为技术壳
决策：采用ADR-023本地质量门禁和ADR-024视觉复刻基线；精确旧方形启动图标仅对IconLauncherShape做路径级Lint豁免
风险：当前模拟器不能替代Android 12 ARM64真机的音频、16 KB Native和性能验收；旧Widget部分资源可能过时，任何替换必须记录依据
未完成：P1.6目标API、ABI和16 KB自动验证尚未实现
下一步：执行P1.6
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P1.6
修改：Release ABI收敛为arm64-v8a，Debug/Staging保留arm64-v8a和x86_64；新增APK SDK/ABI/16 KB对齐脚本、显式ADB串号设备脚本及verifyAndroidCompatibility/verifyDeviceCompatibility Gradle任务；qualityGate纳入静态兼容检查
验证：verifyAndroidCompatibility确认三变体min/target/compile为31/36/36，Release仅arm64-v8a、Debug/Staging仅arm64-v8a+x86_64，三份APK均通过zipalign -P 16；emulator-5554以PAGE_SIZE=4096安装启动成功；yuanyin_16k_api35在emulator-5556以PAGE_SIZE=16384安装启动成功
清理：关闭后台16 KB模拟器并保留用户请求的可见手机模拟器；未生成额外截图、临时APK或设备数据文件；32位armeabi-v7a/x86已从新产物移除
计划偏差：USB真机当前未连接，P1.6设备安装使用4 KB和16 KB API35模拟器；首次脚本运行分别发现PowerShell变量边界和内置PID命名冲突；Lint要求为非目标ChromeOS在Release加入x86_64
计划调整：P1底座以模拟器完成SDK/ABI/页大小自动门禁；Android 12 ARM64真机安装、音频、JNI与性能仍在对应P5/P6/P8节点验收；修复脚本语法后完整复跑成功；明确ChromeOS不在当前范围并仅关闭ChromeOsAbiSupport提示，保留Release仅arm64-v8a
决策：采用ADR-025的64位ABI策略；每次新增Native依赖都由qualityGate重新检查APK ABI和16 KB ZIP对齐，P6仍需额外检查ELF LOAD段与真机行为
风险：R-002继续IN_PROGRESS，当前只证明现有AndroidX Native依赖和空壳可在16 KB模拟器运行，不能提前证明未来自研语音库兼容
未完成：P2.1账号密码登录尚未实现
下一步：执行P2.1
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P2.1实现检查点（IN_PROGRESS）
修改：新增AuthApi/Repository、passSignIn表单DTO、LoginViewModel、Widget蓝底登录页和认证后主壳分流；MainActivity接入AppContainer；仪器测试覆盖密码登录范围与五入口；不迁移短信、微信、注册、找回密码和明文记住密码
验证：qualityGate成功；Debug/Staging/Release各15单测、0失败；MockWebServer确认POST /lansys/user/passSignIn及uid/password请求体、msg/userID响应和日志不含手机号/密码；API35手机模拟器2仪器测试、0失败；截图SHA-256为2978812D20955BAAECFED82C7AACB675C73A1088E36C17B12D0DC8750A376AA1
清理：首次截图因本地目录不存在未拉取，设备端临时文件已删除后重新采集；未保存或输出真实账号密码；未引入短信、微信、注册、找回密码、第三方SDK或新权限
计划偏差：旧Widget将明文密码写入本地Storage，不能按视觉复刻目标照搬；现有私有证据只有旧客户端截图，没有可用于自动验收的新客户端登录凭据
计划调整：保留旧页面蓝色、标题、表单、字段文案、按钮和错误文案；删除被排除入口并以Android进度环替代旧GIF；P2.1保持IN_PROGRESS，等待用户在模拟器手工输入真实账号成功后补齐验收
决策：采用ADR-026，绝不持久化明文密码；账号或会话的安全持久化在P2.2实现
风险：真实成功响应可能包含当前DTO未使用的字段；ignoreUnknownKeys已覆盖，但真实账号成功路径仍必须验收
未完成：真实账号新客户端成功登录证据；P2.2会话持久化
下一步：用户在可见模拟器输入真实账号并点击登录；成功后补证据、标记P2.1 VERIFIED并进入P2.2
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P2.1验证增量（IN_PROGRESS）
修改：新增Compose仪器测试，在真实MainActivity输入无效手机号和纯字母密码，验证Widget同义错误文案与本地提交前校验；补充登录页横屏截图
验证：yuanyin_phone_api35执行3个仪器测试、0失败；横屏前台Activity为com.yuanyin.children.MainActivity、进程8614存活，截图SHA-256为DCDB6F155B8496331CEEC68DF27482EA2B3EE75F1C83E5168C00C67890AA0043；横屏表单完整且无重叠
清理：首次横屏采集发生在connectedDebugAndroidTest卸载APK之后，截图是启动器主屏且证据无效；重新安装APK并覆盖同名文件，设备端临时截图已删除；验证后恢复自动旋转、竖屏和登录页前台
计划偏差：原先假设仪器测试后目标APK仍保留，实际connectedDebugAndroidTest已卸载目标包，导致首次横屏启动失败
计划调整：后续视觉采集必须先显式安装APK，并同时核对am start状态、前台窗口和应用PID后才接受截图
决策：无新增长期决策
风险：无新增风险；真实账号成功登录仍是P2.1唯一未完成验收
未完成：真实账号新客户端成功登录证据；P2.2会话持久化
下一步：用户在可见模拟器输入真实账号并点击登录；成功后补证据、标记P2.1 VERIFIED并进入P2.2
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P2.1真实内网验收
修改：依据用户授权创建child类型合成密码测试账号；凭据保存至Git忽略的evidence/private/p2-generated-account；使用ADB从私有文件向原生登录页输入并提交，不向终端输出凭据
验证：真实内网passSignUp成功；真实passSignIn返回用户ID和JSESSIONID；原生应用登录后显示训练/康复/课程/资讯/我的5入口且登录页消失；MainActivity保持前台；Logcat中合成手机号和密码均0命中；认证后截图SHA-256为B565E3395A2C6DE42EF38A04ABE637C8B2DF7570B049D25D93F7C58047D74368
清理：ADB坐标首次计算在输入前失败，修正为显式整数数组后完整重跑；设备端临时截图已删除；公开截图不含账号、用户ID或资料；私有凭据受.gitignore保护
计划偏差：原计划等待用户手工输入旧账号；用户授权Codex自行创建账号并完成资料，因而改用合成测试账号解除外部凭据阻塞
计划调整：P2.1以真实后端合成账号端到端结果验收；后续需要账号或资料时沿用ADR-027，不使用真实个人信息，资料字段到对应业务节点再按契约填充
决策：采用ADR-027合成测试用户治理；不把账号注册功能加入客户端当前范围
风险：合成账号存在于内网测试数据库，后续若需清理应先确认没有回归证据依赖；凭据不得移出私有目录
未完成：P2.2会话持久化、过期、退出和并发请求处理
下一步：执行P2.2
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P2.2
修改：新增固定内网源SessionManager、Android Keystore AES-GCM加密SessionStorage、401/403过期拦截、启动GET /user/{id}校验、POST /user/logout、退出/过期UI状态和“我的”退出入口；只持久化userId与JSESSIONID，不持久化密码
验证：qualityGate 164任务通过；Debug/Staging/Release各25个JVM测试、0失败；yuanyin_phone_api35执行5个仪器测试、0失败，包含真实Keystore密文与跨实例解密；合成账号真实登录POST 200，强停后GET 200并自动恢复，退出POST 200、密文键清除且再次重启仍在登录页；账号和密码Logcat均0命中；截图SHA-256为B7CD85BEE241BFE2B28F61BD9989486D25E205D48D4BE69D4952064FDD01455D
清理：删除已无使用的okhttp-urlconnection依赖、Version Catalog别名和SHA-256元数据；覆盖了错误显示“尚未登录”的旧截图；设备端临时截图已删除，应用最终保持退出状态；公开证据无用户资料
计划偏差：原路线图使用“刷新”泛称，但真实Java后端仅有HttpSession而无刷新令牌或端点；旧Widget退出只清wxInfo并返回登录页，未销毁服务端Session；SharedPreferences清除最后一个键后可保留空XML文件
计划调整：路线图改为启动受保护接口校验与HttpSession活动续活，不虚构token刷新；原生客户端修复Widget退出缺陷，始终调用真实logout并在结果后清本地会话；退出验收检查密文键而非空文件是否存在
决策：采用ADR-028；密码继续只存活跃UI state，登录成功立即清除
风险：R-014仍为IN_PROGRESS；Keystore保护静态密文，不能消除内网HTTP传输被监听的既有风险
未完成：P2.3认证错误、超时和离线路径的完整验收
下一步：执行P2.3
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P2.3
修改：将密码登录HTTP 401映射为凭据失败；按Widget基线加入5秒单次超时和仅HTTP 5xx的1次、800ms有界重试；补充离线、超时、未知响应、服务器失败、取消传递、手工重试和四类Compose错误文案测试
验证：qualityGate 164任务通过；Debug/Staging/Release各30个JVM测试、0失败；yuanyin_phone_api35执行6个仪器测试、0失败；MockWebServer证明401 JSON与500后成功的两次请求；真实内网合成账号错误密码返回HTTP 401和err_auth_failure，最终APK显示“用户未注册或提供的登录信息不正确。”并留在登录页，未生成会话键，账号和错误密码Logcat均0命中
清理：未新增依赖、权限、公开截图或临时文件；真实401验收后清除模拟器应用数据并重启至空登录页，私有凭据未进入日志或Git
计划偏差：原P2.1单测依据契约快照假设err_auth_failure是HTTP 200业务响应；真实后端对合法账号的错误密码实际返回HTTP 401及同一JSON消息
计划调整：以真实401为密码登录拒绝契约，保留对200 err_auth_failure的兼容；重试仅限5xx且最多1次，不重试401、离线、超时或未知数据
决策：采用ADR-029
风险：无新增风险；R-014内网HTTP传输风险仍未关闭
未完成：P3.1成人/儿童/老人模式与最终主导航
下一步：执行P3.1
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P3.1
修改：新增只接受child/elder的UserMode契约；认证响应、Keystore会话和启动校验统一携带用户模式；以Widget #03A9F4模式标题、训练/康复/课程/资讯/我的五入口和真实空状态完成最终主壳；补充无效模式、旧会话升级、横竖屏和不可点击标题测试
验证：qualityGate 164任务通过；Debug/Staging/Release各31个JVM测试、0失败；yuanyin_phone_api35执行7个仪器测试、0失败；合成child账号真实登录POST 200，强停后GET 200并恢复儿童版；横竖屏五入口完整，账号和密码Logcat均0命中；竖屏/横屏截图SHA-256分别为6AD7D83FA830AF1750FC218384DC323CD1100ED1A030D915EA9196720E76AC3E和524B753129CA2D66E8A5518B1D221861C81EB4F423FBD313B233E6E5D4F5F4FE
清理：Widget主导航使用AUI图标字体而非可直接复用位图，原生以Material图标映射且未复制无用资源；首次截图拉取因目标目录缺失失败，设备临时文件已删除后重采；公开截图无账号或用户资料；未新增依赖、权限或临时文档
计划偏差：原P3.1曾假设成人/儿童/老人三模式和可切换入口；当前Widget代码、旧客户端截图和后端响应只证明child/儿童版与elder/老人版，可见切换入口已注释；首次最终设备测试还发现用例错误依赖模拟器初始退出态；Gradle依赖锁缺少已解析的kotlinx-serialization-bom 1.8.1 POM
计划调整：删除adult、old和primary_child假设，不新增模式切换；用户模式由后端登录/受保护用户响应进入会话单一状态源，旧P2密文会话在首次恢复时升级；UI设备测试改为显式渲染合约状态而不依赖残留会话；POM本地SHA-256与Maven Central官方值一致后仅补充对应校验记录
决策：采用ADR-030；横屏或平板导航继续按窗口尺寸分类，不按设备方向或型号强制切换
风险：无新增风险；R-014内网HTTP传输风险仍未关闭
未完成：P3.2课程和资讯只读流程
下一步：执行P3.2
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P3.2a
修改：新增课程DTO/Repository/ViewModel与加载、空、错、超时、手工重试状态；接入Navigation Compose类型安全课程详情路由和Coil内网图片；实现Widget敬请期待/找课程、响应式课程网格、只读价格/专题数、介绍/内容详情；不实现全选、购物车、购买或支付
验证：qualityGate 164任务通过；Debug/Staging/Release各40个JVM测试、0失败；yuanyin_phone_api35执行10个仪器测试、0失败；真实合成child账号登录后getCourses返回56门课程，首屏6张内网PNG封面可见，getCoursesInfo详情成功，返回恢复列表且详情横屏重建保留路由；购买控件0个，账号和密码Logcat均0命中；列表/详情截图SHA-256分别为B7AFA98A312F87B99A06B0622A0BFC48BEA2F465E5557994BD4F812B3D52DA62和AA11646DD04B3AA8ED7802A85A8E232E1580998C17B0CB0ABE11ACC8E7451EA5；新增依赖后三变体16 KB APK对齐通过，graphics-path的arm64/x86_64 ELF LOAD均为0x4000
清理：Coil 3.5.0首次解析引入不兼容Kotlin 2.4，已恢复该次自动生成的473行锁文件并改用Kotlin 2.2兼容的3.3.0后重新生成；设备XML、临时ELF和截图临时文件已删除；未复制56张动态课程图、未新增公网域名、权限、支付代码或一次性文档
计划偏差：原P3.2把课程与资讯四页作为单节点；实际可独立验收且共享导航事实源，按纵向切片拆为P3.2a课程和P3.2b资讯；Widget课程页以购买为主，但支付已由ADR-017排除；真实后端课程每页100条且用404表示列表结束，不是Widget传入参数暗示的普通分页空数组
计划调整：P3.2a只迁移课程浏览结果，保留价格但删除所有交易动作；404映射课程空态，列表只请求首个100条页；动态图片严格校验为http://10.10.16.135；P3.2b再复用导航和图片基础实现资讯
决策：采用ADR-031；Coil 3.3.0为当前Kotlin兼容线，未来升级必须同步验证Kotlin元数据、依赖校验和Native页对齐
风险：无新增风险；R-014内网HTTP传输风险仍未关闭
未完成：P3.2b资讯列表、详情和帮助
下一步：执行P3.2b
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P3.2b
修改：新增News DTO/Repository/ViewModel与加载、空、错、超时、手工重试状态；结构化解析images内嵌JSON并限制内网图片；实现Widget大图资讯卡、长正文、7图/图注、红色帮助入口和联系人对话框；原样复用news_qr_code.jpeg；抽取课程/资讯共享内网图片占位组件和URL校验
验证：qualityGate 164任务通过；Debug/Staging/Release各51个JVM测试、0失败；qualityGate与connectedDebugAndroidTest联合执行194任务成功，yuanyin_phone_api35执行13个仪器测试、0失败；真实合成child账号加载1条newsID=0资讯、详情和7张内网图，帮助联系人与底部缘音种声二维码可见；账号和密码Logcat均0命中；列表/详情/帮助/底部截图SHA-256依次为191ED5588EF2B42D613A45FA4A3E29289DCAF14CB7B6E08EEA02AF92814C3DFE、4DC9960EBE755BC02449A0F63165D4F8E9ED0F072766797AC50965D5D6A001C6、3623FD3B0EFF402368558CED65D1B8C4B648A18AF2904DB3F12CF8EFC179B4BA和9FDE81A6C4DBC3953184122A6670AC3BDFB6DB72E25C43B04F832F01B92CAFCE；二维码源/目标哈希同为F7E1C0F30B42F559F429E042C585F6AFD90B58690C06C05E4E8C0945CDF0995B
清理：首次真实资讯截图正确暴露InvalidResponse但不作为证据，修正契约后覆盖同名文件；设备XML均已删除；二维码仅保留Android资源副本与Widget源事实引用；未新增依赖、权限、公网地址、WebView或一次性文档
计划偏差：受控样本按常规假设资讯ID必须大于0，真实后端唯一资讯的newsID实际为0且详情接口接受该值；Widget传入分页字段但当前news/getNews接口无参数并一次返回全部资讯；正文含字面<br>且Widget使用文本赋值而非HTML渲染
计划调整：资讯ID契约改为非负整数并加入newsID=0回归样本；列表只请求一次，不虚构分页；保留正文原始文本结果，不引入HTML/WebView解释；P3.2a/b均VERIFIED后推进P3.3
决策：无新增长期决策；沿用ADR-024 Widget行为基线和ADR-031内网媒体限制
风险：无新增风险；R-014内网HTTP传输风险仍未关闭
未完成：P3.3个人中心、学习记录和评估记录只读展示
下一步：执行P3.3
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P3.3a
修改：按真实UserInfoResponse新增Profile DTO/Repository/ViewModel；实现Widget蓝色个人中心、默认头像、资料摘要、三项只读入口和退出；实现头像、昵称、病种、性别、生日、地域只读详情；用明确虚构值补齐Git忽略目录所管理的合成child测试账号，未实现客户端资料写操作
验证：qualityGate 164任务通过；Debug/Staging/Release各56个JVM测试、0失败；yuanyin_phone_api35执行15个仪器测试、0失败；真实合成账号登录、资料ID和结果成功，五项展示资料均非空并使用默认头像；首页和详情截图SHA-256分别为9F396D5B0C0FAA715706666F131515AFCCE51B5AC1267382442101FF9BF7B9C7和96EDEFCFA73963D2E5CD1F38FDB09407B1788FEA084B3A5A140683D1A702ECF；Widget与原生默认头像SHA-256同为9BD48BE2B24CAFCD1C309A173F27D26A76E37DF3B69BD7B33ADE5FA19B2740A6
清理：删除设备侧临时层级引用，仅保留Git忽略的私有验收XML；未复制用户头像、未新增权限、编辑控件、账户管理或设置页面；检查废弃P3.3单节点引用并更新当前执行入口
计划偏差：原P3.3同时包含个人中心与两类历史记录；接口、界面和验收可独立闭环，且历史条目进入训练/评估结果属于P7而非只读范围；通用壳最初给个人中心增加了课程页边距，与Widget全宽蓝色资料头不一致
计划调整：路线图拆为P3.3a个人中心和P3.3b历史记录；个人中心手机内容改为全宽、宽屏仍限制960dp；只展示个人资料、学习记录、评估记录和退出，资料编辑留P4，历史条目动作留P7
决策：无新增长期决策；沿用ADR-024 Widget复刻基线和ADR-027合成测试账号治理
风险：无新增风险；合成账号资料为测试数据，凭据继续只保存在Git忽略目录
未完成：P3.3b学习记录和评估记录只读列表
下一步：执行P3.3b
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P3.3b
修改：新增History DTO/Repository/ViewModel和学习、评估两个只读页面；接入个人中心类型安全路由；学习历史使用标准/user/trainingHistory，评估历史固定templateID=4；成功样本显示课程/次数或模板/分数/时间，记录行无训练、结果或点击动作
验证：qualityGate与connectedDebugAndroidTest联合194任务通过；Debug/Staging/Release各63个JVM测试、0失败；yuanyin_phone_api35执行17个仪器测试、0失败；真实合成账号学习接口HTTP 200/success/0项，评估接口HTTP 400/fail/err_empty_eval_result，两个原生页面均显示“没有记录项”且无P7动作；评估页横屏重建保留路由和空态；学习/评估截图SHA-256分别为88F76A7683AAFA10A37B1267133F46C8ABC64946E70ECDBEB3F1EBB9FC10F7F8和1E0869F720ACF3EAFB6085CD6E628848430A7D422ED9C49A22BC0D18A7DAA5A1
清理：覆盖两次误点个人资料页生成的同名临时截图，仅保留最终真实空态证据；设备层级XML留在Git忽略目录；未制造训练/评估记录，未调用写接口，未新增权限、依赖或P7页面
计划偏差：学习历史空态是200成功空数组，评估历史空态是400业务失败；若按统一HTTP错误处理，评估页会错误显示失败而非Widget的“没有记录项”
计划调整：结构化读取评估错误体，只将400且msg=err_empty_eval_result映射为空态；其他400/500继续进入可重试错误；成功数据使用受控契约样本验收，真实合成账号保持无业务记录
决策：采用ADR-032；P3历史页面只读，记录动作和评估图表留P7
风险：无新增风险；真实账号当前只有空态证据，非空字段映射与布局由Repository和Compose设备测试覆盖
未完成：P3.4手机/平板自适应阶段验收
下一步：执行P3.4
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P3.4
修改：以可用内容宽度840dp为阈值，为课程和资讯新增Expanded列表-详情双栏；Compact继续使用全屏详情路由，Medium保持导航轨与单栏/多列列表；双栏自动选择首项、列表内切换详情并只保存选中ID，进程恢复时若详情状态为空则按保存ID重载，列表变化时回退首项；资讯详情窗格保留帮助；修正资讯图片说明设备测试为滚动到目标后断言
验证：qualityGate与单设备connectedDebugAndroidTest最终联合202任务通过；Debug/Staging/Release各67个JVM测试、0失败；yuanyin_phone_api35与yuanyin_tablet_api35双设备轮次各19个仪器测试、0失败；真实child账号手机单栏列表与全屏详情、平板56课程双栏、真实资讯双栏、平板竖屏三列网格、横竖屏选中项恢复通过；freeform任务在388dp与1150dp间动态缩放保持会话、标题、当前入口和五导航；公开5张截图SHA-256依次为AC3C4C59569FB52FB4F49DD2FD3BAE3DC84396D472AAA7934DF4681040F535D5、37DAB25FB816D7A28FE79CB6AE7CD55B7C44AC06B8EF567E39D2476CD33F74D5、253B8710DFCC6765488F8024D572B5C65E38D89550750C16425AA86BCB0934C0、990816A29E5ABC34930FB24CBFD18883EACCA0C77DFF61A9144F22D6CF3E6368、3C52F6B0541E02024616E1615AF7B5FA62BCE9C8FA5BC5E544BCA1814181EF8D
清理：首次课程请求超时和两次误坐标截图均被最终成功证据覆盖；平板测试AVD完成后关闭，手机AVD以host GPU可见运行；设备XML和合成凭据继续只在Git忽略目录；未新增依赖、权限或设备型号分支
计划偏差：原P3.4可能被理解为补平板截图，但PROJECT明确Expanded优先列表-详情双栏，现有代码仅有导航轨和放大单栏；既有资讯测试错误假设图片说明必须在所有窗口首屏；初次性能采样使用SwiftShader且双模拟器并行，jank 49.65%/31.85%不能代表应用
计划调整：实施真实双栏而非只补证据；资讯测试滚动到语义节点后断言；平板AVD启用freeform测试开关；手机AVD改用host GPU后建立1507.8ms冷启动与3.00%滚动jank的Debug回归基线，P8仍需真机性能门禁
决策：采用ADR-033；窗口按内容宽度而非设备型号分支，Compact和Expanded保持各自原生导航范式
风险：R-008改为IN_PROGRESS；P3课程/资讯已缓解，P7训练、评估、康复仍需多窗格验收。模拟器性能不替代真机
未完成：P4资料与设置写操作；P4.1头像安全上传路径仍缺后端支持
下一步：核对P4.1依赖并按事实调整P4.2/P4.3顺序
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P4实施顺序调整
修改：核对Widget头像编辑/注册补全、远程Java后端上传与资料更新实现；将P4.1标为BLOCKED，把P4.2拆为P4.2a昵称/性别/病种和P4.2b生日/城市，并先执行无阻塞写字段
验证：远程代码搜索uploadToken结果0处，qiniu仅有历史迁移脚本；UserProfileUpdateRequest只接受最终avatar URL等表单字段；Widget edit_avatar依赖qiniuUpfile或直接把local_avatar_info写入服务端；china_city_picker.json为316865字节，SHA-256为9DDAA4D128198EADCA20E004E1D8CAB09B526C189088CB4D674C0EE9B1A2346E
清理：未复制七牛配置、Secret、旧模块或本地头像路径；未创建无法安全持久化的图片选择/裁剪死代码；文档只保留当前修订顺序
计划偏差：原路线图要求P4.1先做完整头像上传，但后端没有安全上传能力，Widget现有两条路径均不满足原生安全和持久化要求
计划调整：采用ADR-034；先执行P4.2a、P4.2b、P4.3，后端提供上传代理或短期最小权限token后再回P4.1
决策：不以复制旧Secret、写服务端本地文件路径或只做预览来虚假完成头像迁移
风险：R-003继续IN_PROGRESS并明确覆盖头像与训练上传；不阻塞普通资料字段
未完成：P4.1、P4.2a、P4.2b、P4.3
下一步：执行P4.2a
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P4.2a
修改：新增POST /user/{id}资料表单契约、写后GET回读、昵称Unicode长度校验、Widget固定性别与病种选项、保存中防重复提交、失败恢复和三类原生编辑页面；原样复用Widget四张性别选择资源
验证：qualityGate 164任务通过；Debug/Staging/Release各73个JVM测试、0失败；yuanyin_phone_api35执行21个仪器测试、0失败；真实合成账号依次更新昵称、性别、病种并回读成功，重复病种提交成功；随后恢复合成测试儿童/男/功能性构音障碍并经原生应用重新读取确认；四张公开截图SHA-256依次为0A10E2DF8193D09D057B864F77EE4ED67D310DE77B0F8F3E3BCD565654F36AE6、3A9024C3518A3EF56A29C15638B334C727E0CFDCF6D64540F6CFE9DE92A5682B、E60BA5272F62105F7539E03EFAB3CF100D011439815372844744464D023F7E22、B9FADE752557B4DF60BFD54080A1C66873A80E43AC46DE9A1835ACBFCB62E461
清理：删除性别资源自带文字之外的重复Compose标签并重拍证据；清除工程build目录内单个陈旧UTP锁文件后独立重跑设备测试；设备XML和合成凭据只在Git忽略目录；未新增权限、依赖、客户端Secret或一次性文档
计划偏差：首次将qualityGate与connectedDebugAndroidTest并行调用时，Gradle读取前次UTP日志锁失败；性别资源本身已含男女文字，初版又绘制一层标签
计划调整：质量门禁和设备测试改为顺序独立执行，锁文件仅在确认位于本工程build目录后删除；移除重复标签，以Widget原资源作为唯一可见性别文案
决策：无新增长期决策；沿用ADR-024视觉复刻、ADR-027合成账号治理和ADR-034安全资料字段优先顺序
风险：P4.1头像上传仍BLOCKED；P4.2a普通资料字段没有新增风险
未完成：P4.2b生日和城市、P4.3设置、P4.1头像
下一步：执行P4.2b
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P4.2b
修改：扩展POST /user/{id}生日与地域表单、严格日期和三级地域校验、写后GET回读、地区目录缓存和读取失败恢复；原样复用Widget china_city_picker.json；实现自适应年/月/日与省/市/区县三列选择、初值定位、类型安全路由和资料单一状态源刷新
验证：qualityGate 164任务通过；Debug/Staging/Release各76个JVM测试、0失败；yuanyin_phone_api35执行22个仪器测试、0失败；1080x2400竖屏与2400x1080横屏均显示三列选择和确认/取消；真实合成账号经原生页面更新生日与地域并回读成功，同一地域重复保存成功；独立会话确认紧凑生日格式与地域最终值，随后恢复原生日/地域并由重启后的原生应用确认；Widget与原生地区JSON均为316865字节且SHA-256同为9DDAA4D128198EADCA20E004E1D8CAB09B526C189088CB4D674C0EE9B1A2346E；三张截图SHA-256依次为79A41F80747E45BA6AD332C1E24663205AC7E42F4154DE118F342CDED21B40FE、179EF57BDF14D681E02FA161D349B453F337C3D5EBEB5A6DB626BBBD615914AF、A138154C60812B213419567B323512256CBDB30617A26D798DD2318672F7833B
清理：用最终三列生日选择器覆盖旧Material日历草稿截图和代码；地区资源只保留Widget源与Android raw副本；设备层级、原资料备份和合成凭据继续只在Git忽略目录；未新增定位权限、依赖、网络端点或一次性文档
计划偏差：首版采用Material DatePicker，竖屏可用但模拟器系统语言导致英文日历，且2400x1080横屏中日历消费外层滚动手势，使确认按钮不可达；真实验收第一次坐标点击选中了另一受控日期，后续使用语义状态精确选择并再次验证
计划调整：按Widget滚轮交互改为全中文三列年/月/日选择器；生日和地域选择区都根据当前窗口可用高度在96-360dp间收缩，横屏无需额外滚动即可完成；实际选择值由UI状态和服务端回读确认，不再用缩放截图估算坐标
决策：无新增长期决策；沿用ADR-024视觉复刻、ADR-027合成账号治理和ADR-034安全资料字段优先顺序
风险：P4.1头像上传仍BLOCKED；地区JSON为随APK版本更新的静态事实，不使用定位或在线行政区数据
未完成：P4.3设置、P4.1头像
下一步：执行P4.3
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P4.3
修改：在个人中心新增设置入口；实现同步持久化的仅Wi-Fi偏好、OkHttp发包前网络策略、真实缓存大小与Coil内存/磁盘及临时目录确认清理、Widget品牌关于页和当前版本展示；新增只读ACCESS_NETWORK_STATE普通权限；明确移除密码/手机号短信修改、推送、在线升级和退出应用
验证：qualityGate 172任务通过；Debug/Staging/Release各80个JVM测试、0失败；yuanyin_phone_api35执行25个仪器测试、0失败；MockWebServer证明Wi-Fi策略开启且无Wi-Fi时服务器请求数为0，关闭策略或Wi-Fi连接时请求成功；模拟器开启偏好后强停重启仍保持且会话校验成功，随后恢复关闭；真实cacheDir写入2048字节后统计、确认清理和文件消失通过；APK权限仅INTERNET、ACCESS_NETWORK_STATE及AndroidX自动生成的应用内动态接收器签名权限；Widget与原生品牌图SHA-256同为5B6CCEBE0905E45DF7011268206C60634099AFBB12EE7C532BC0D665B7C1EA8C；设置/关于截图SHA-256分别为D47BF0AC3EE789135D548CBAACEB3A85630BBD3DBA0E34F0D2E99B685661656E、F2BD947E1E0C2C8D0429FBD80DE33C7B1002D63970E4168027DCA0FBACF3EF07
清理：未引入DataStore等新依赖、短信/推送/升级SDK、存储权限或强退进程代码；旧使用指南只描述已排除购买流程，不复制；测试和演示结束均恢复Wi-Fi偏好关闭；私有层级继续由Git忽略
计划偏差：原P4.3写有“密码”，但Widget修改密码和手机号页面都依赖短信验证码，后端只有forgetPassword短信契约；首次qualityGate因平台SharedPreferences写法违反UseKtx Lint失败
计划调整：采用ADR-035收缩到真实可交付设置；偏好改用现有Core KTX同步edit，保证网络拦截器立即读取新值；P4.1成为唯一P4阻塞，P5/P6按无头像依赖路径继续
决策：ADR-035；仅Wi-Fi策略在OkHttp最前置拦截，不生成网络请求；缓存清理不触碰Keystore会话或用户资料
风险：P4.1头像上传仍BLOCKED；内网HTTP风险R-014继续存在，Wi-Fi限制不等于传输加密
未完成：P4.1头像；P5音频平台层
下一步：执行P5.1
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P5.1
修改：新增显式PCM格式、录音配置/状态/错误、播放状态/事件和临时音频文件存储契约；固定16kHz、单声道、Signed 16-bit、Little Endian原始PCM与10秒默认上限；播放时间线、文件ID/路径、帧对齐和录音时长在契约边界校验
验证：qualityGate共164个Gradle任务通过；Debug/Staging/Release各89项JVM测试、0失败，其中AudioContractsTest新增9项；三变体APK的applicationId、API 31/36、ABI和16 KB对齐验证通过；调查当前Widget训练录音、康复录音和旧PCM/WAV包装器调用
清理：仅新增core/audio纵向边界和单个测试文件；未引入Media3、录音权限、JNI、历史.so、临时样本或一次性文档；检查Git状态未发现本节点外废弃产物
计划偏差：Widget训练流程明确使用test.pcm和10秒上限，但康复流程使用.wav路径却不显式声明格式，旧包装器又在WAV封装前交换字节，不能从扩展名推导设备输出
计划调整：P5平台层先统一产出显式Little Endian原始PCM；WAV封装与旧算法字节序兼容拆到后续转换/P6黄金验证，P5.2不复制不确定的隐式变换
决策：ADR-036；状态、错误、文件生命周期与音频元数据均由接口显式表达，真实AudioRecord和Media3实现不得绕过契约
风险：模拟器不能替代真实麦克风、耳机和来电中断验收；P5.2/P5.4仍需设备证据，语音等价仍由P6关闭
未完成：P5.2录音实现、P5.3播放实现、P5.4设备格式验证
下一步：执行P5.2
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P5.2
修改：实现应用私有cache/audio文件仓库、AudioRecord VOICE_RECOGNITION 16kHz单声道PCM16录音、10秒自动完成、手动停止/取消、并发拒绝、完成与中断事件、权限双重检查、系统静音和输入设备变化回调、MainActivity退后台中断；新增只在Debug构建存在的录音验收页和RECORD_AUDIO权限
验证：ktlintFormat与qualityGate通过；Debug/Staging/Release最终各97项JVM测试、0失败；API35手机模拟器27项仪器测试、0失败；系统首次麦克风授权弹窗通过；最终代码实际录音生成320000字节.pcm并报告10000毫秒，符合16000×1×2×10；开始第二段录音后按Home，半成品被删除且完整文件保留；最终截图SHA-256为8011306198E2C1550D1D98D522FED4ED7D6D8F7E93BC7D56F58046BBA341AF35
清理：删除失败退后台试验遗留的61440字节半成品和修正扩展名前的.rawpcm完整样本；Debug验收页不进入Staging/Release且计划在P7训练页面接入后删除；未引入Media3、存储权限、前台服务、历史.so或录音样本进Git
计划偏差：原P5.2把音频焦点列在录音侧，但Android焦点属于播放协作；首版Compose生命周期观察未在按Home时停止录音；设备测试耗时130秒超过命令120秒上限，但Gradle进程随后正常结束并生成27项全绿XML；首次qualityGate拦截AudioRecord工厂缺少同方法权限检查
计划调整：音频焦点移到P5.3；退后台边界上移到MainActivity Lifecycle并由单测锁定；硬件麦克风质量、耳机/锁屏/来电和实际路由统一由P5.4目标设备节点关闭；AudioRecord创建处增加第二次权限检查以覆盖授权瞬时撤销
决策：沿用ADR-036；录音只允许应用可见流程，不新增后台麦克风前台服务；完整文件保留给后续播放/算法，取消或中断的半成品立即删除
风险：R-009继续IN_PROGRESS；模拟器证明平台格式与状态机，不代表真实设备输入质量或旧算法等价，P5.4和P6仍须完成
未完成：P5.3播放、P5.4目标设备音频验证、P6语音等价
下一步：执行P5.3
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P5.3
修改：锁定Media3 1.10.1并实现本地/内网AudioPlayback状态机、播放/暂停/继续/seek/停止/替换、完成和受控中断；仅接受AudioFileStore文件或批准内网URL，校验WAV头并将Raw PCM临时封装标准WAV；内网媒体共用业务OkHttp会话、仅Wi-Fi策略和脱敏日志，仅远端进入64 MiB LRU缓存；Activity退后台暂停，设置清缓存先释放播放器和SimpleCache；扩展Debug音频验收页并将并发Flow状态改为原子更新；按用户要求在AGENTS入口固化合成账号和普通资料由Codex代办的边界
验证：最终ktlintFormat、testDebugUnitTest和qualityGate共176个Gradle任务通过；Debug/Staging/Release各107项JVM测试、0失败；yuanyin_phone_api35执行29项仪器测试、0失败；真实后端课程阶段/模板抽样180个part得到67个批准内网音频URL，受控MP3 URL仅记录SHA-256 D69CE6AA55F869E15C90E6558EE1F326A6B357192D5D7AE5FEDC0FA78ACF2551，匿名和认证Range均返回HTTP 206；真实MP3首次播放完成并生成37660字节缓存，飞行模式离线复播完成，清除后缓存目录为空且联网复播可重建；10秒/320000字节PCM本地播放、暂停/继续、退后台暂停和临时WAV删除通过；三变体SDK 31/36/36、ABI和16 KB APK对齐通过；公开截图SHA-256为9D2C841B27C89088E258B7E7DF90B390BEC35793DDF7D3E8E0E0EDCB2B14FA52
清理：Media3缓存只保存远端内容，删除本地文件曾产生的重复媒体缓存；最终设备cache目录为空；设备UI层级、真实URL和合成凭据只在Git忽略的private证据中，公开截图不含URL、账号或录音内容；未提交录音、媒体文件、会话、构建产物、临时WAV或一次性文档；Debug验收页仍按P7接入真实训练页后删除
计划偏差：最初把OkHttpDataSource直接作为CacheDataSource上游导致file URI被当作HTTP URL而失败，本地文件也曾被重复写入远端缓存；调试页多个Flow收集器的非原子读改写覆盖了已完成录音状态；Media3缓存API要求AndroidX实验性注解而非Kotlin RequiresOptIn
计划调整：用DefaultDataSource在本地文件与OkHttp间按scheme路由，只对HTTP创建CacheDataSource；调试状态统一使用MutableStateFlow.update；用androidx.annotation.OptIn把Media3不稳定API限制在唯一适配器；P5.3标记VERIFIED并进入P5.4目标真机验收
决策：采用ADR-037；账号资料代办边界补充到ADR-027和AGENTS.md，不新增客户端注册功能
风险：R-009继续IN_PROGRESS；模拟器证明格式、状态机和网络缓存，不代表目标真机扬声器、麦克风、耳机、锁屏或来电行为，P5.4必须补齐
未完成：P5.4目标设备音频验证、P6语音等价；P4.1安全头像上传仍BLOCKED
下一步：执行P5.4，在现有Android 12平板和可用当前版本设备验证真实输入输出与硬件中断；无USB真机时先完成可在模拟器执行的API31兼容部分但不得将真机项标记VERIFIED
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P5.4a
修改：在既定D盘Android SDK安装Android 12/API 31平台和Google APIs x86_64系统镜像，创建独立yuanyin_phone_api31 AVD；将P5.4拆为API31平台兼容切片P5.4a与目标真机硬件切片P5.4b，明确模拟器证据边界；不修改应用代码
验证：yuanyin_phone_api31实测API 31、x86_64、1080x2280和4 KB页；verifyDeviceCompatibility安装启动通过；connectedDebugAndroidTest执行29项、0失败；Debug音频验收页实际生成10秒/320000字节PCM，播放期间生成320044字节临时WAV，播放完成后临时WAV删除，设置清缓存后cache目录为空
清理：验收后清空API31应用缓存并关闭emulator-5556；未保存虚拟录音、截图、UI层级或构建产物到Git；系统镜像和AVD只位于既定D盘Android环境；现有可见API35模拟器保持运行
计划偏差：当前ADB仍只有模拟器，用户先前说明真机未接USB；Android 12系统镜像此前也未安装。模拟器可证明最低系统兼容和字节链路，但不能证明真实麦克风、扬声器、耳机、锁屏或来电行为
计划调整：P5.4a标记VERIFIED，P5.4b标记BLOCKED；依据ROADMAP依赖规则，P6使用固定黄金文件且不依赖设备输入，先继续P6.1-P6.5；P7真实录放训练仍须等待P5.4b关闭
决策：沿用ADR-011，按实际设备条件拆分验收切片；不新增长期产品或技术决策
风险：R-009继续IN_PROGRESS；API31虚拟输入不能评价录音内容或真实硬件质量
未完成：P5.4b Android 12和当前版本目标真机真实输入输出与硬件中断；P6语音等价；P4.1安全头像上传
下一步：执行P6.1迁移libdetecttone有源码核心；目标真机接入后恢复P5.4b
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P6.1
修改：从当前Widget归档迁入libdetecttone纯C++、SVM和模型，排除旧JNI入口与预编译.so；固定NDK 28.2、CMake 3.22.1、C++17、arm64-v8a/x86_64和-Werror；参数化声调资源路径，修复旧代码数组越界、delete/delete[]、未初始化值、SVM exit及资源清理；建立固定PCM到旧包装器WAV的原生探针和自动ADB/ELF脚本；扩展旧探针ABI参数；按用户新增要求直接解析旧云编译APK，建立19项YonStudio插件替换矩阵并把元音康复转码契约补入P7.5
验证：Native探针在API35/x86_64的4 KB和16 KB模拟器均通过，静音1、音高135.14011716294561、音长7.5499999999999998、音强84.900958805336174、声调1，PCM/WAV哈希与旧ARM64参考一致；缺失文件返回-1019、损坏WAV返回-1003；arm64-v8a/x86_64零警告构建且所有ELF LOAD段为0x4000；qualityGate 173任务通过，三变体各107项既有JVM测试、Lint、ktlint、SDK 31/36/36、批准ABI和16 KB APK对齐通过；旧版本码17 APK哈希4860AEF28E02C36D331B48D1C867AC927B647EABE6DF32B9F8AA5F85FC4D1209，module.json实证19个打包模块
清理：两台模拟器的 `/data/local/tmp/yuanyin-p61` 均由脚本finally删除；临时16 KB AVD已关闭，常用API35模拟器保持运行；`app/.cxx`和构建产物纳入Git忽略；未复制旧JNI、预编译.so、供应商Secret、用户录音或临时特征文件；检查旧模块仅用于只读考证
计划偏差：Android归档GetEnergy是整段均方算法，原生初值68.7164701128725与发布库84.90095880533617不符；历史另一版源码的语音区间均方仍只得69.21014156780906；反汇编最终确认发布库实际采用有声音高帧249样本窗口的全局最大能量。首次启动AVD遗漏D盘 `ANDROID_AVD_HOME`，进程立即退出但等待循环误报超时，修正环境后两种AVD均在约23秒启动。插件审计另发现旧元音康复用covertToMp3生成MP3内容却写入test.wav路径
计划调整：按ADR-011/038以固定样本、旧ARM64指令和历史源码共同恢复发布行为，不把归档源码版本误当最终事实；P6.1关闭纯C++、静态16 KB构建与x86_64 4 KB/16 KB运行，P6.4继续覆盖JNI、PLP和ARM64；P6.2用单线程/Mutex保护仍含全局状态的SVM核心；P7.5先以真实AI端点冻结上传容器/编码，再决定是否引入MP3编码，不复制错误扩展名；插件能力按用户结果迁移，不按云包模块数量机械复刻
决策：ADR-038；旧.so只作黄金证据不进入新APK；短信、微信、支付、推送、在线升级及仅打包未调用模块继续排除
风险：R-002和R-005仍IN_PROGRESS直到P6.4/P6.5；新增R-015记录Praat衍生GPL-2.0-or-later许可在本地APK分发前必须完成合规审查；P4.1/P7安全上传仍受R-003阻塞
未完成：P6.2 JNI窄接口、P6.3 PLP重写、P6.4 16 KB运行、P6.5完整黄金矩阵；P5.4b真机硬件；P4.1安全头像上传
下一步：执行P6.2，为五项算法建立结构化JNI结果、串行调用、资产提取和受控错误映射
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P6.2
修改：新增动态RegisterNatives的yuanyin_audio_jni共享库，为静音、音高、音长、音强和声调提供五个窄接口；新增VoiceAnalyzer结构化结果/错误、受管WAV输入校验、Kotlin Mutex与Native mutex双层串行化、Cancellation透传、声调资源哈希提取/损坏自修复、临时特征目录清理和AppContainer惰性装配
验证：qualityGate 173任务通过；DefaultVoiceAnalyzerTest 5项覆盖值与路由、状态映射、非法输入、并发串行、Native异常与清理；NativeVoiceAnalyzerInstrumentedTest在API35 x86_64的4 KB和16 KB模拟器各2项通过，黄金值为静音1、音高135.14011716294561、音长7.5499999999999998、音强84.900958805336174、声调1，损坏模型自动恢复，44字节伪WAV返回-1003；16 KB设备实测PAGE_SIZE=16384；三变体SDK/ABI及APK 16 KB对齐通过
清理：每次分析的cache/voice-analysis临时特征由finally删除，设备测试确认目录为空；临时16 KB模拟器完成后关闭并卸载测试包；未引入旧JNI类、旧预编译.so、用户录音、Secret或一次性文档
计划偏差：旧核心仍含SVM全局工作状态，仅在Kotlin侧串行不足以保护未来绕过网关的Native调用；Android资产不能作为稳定文件路径直接传给C++，且已有提取文件可能损坏
计划调整：JNI五个入口共享Native mutex，Kotlin网关再用Mutex约束完整的资源准备与特征生命周期；模型固定提取到noBackupFilesDir/version目录并逐次按SHA-256验证，损坏时原子替换；AppContainer惰性加载Native库，非语音启动路径不承担加载失败
决策：ADR-039；只接受AudioFileStore受管WAV，不在JNI边界隐式猜测PCM或容器；错误保留Native状态码并映射为类型化结果
风险：R-002已覆盖JNI在4 KB/16 KB x86_64运行，仍需P6.3/P6.4的PLP和ARM64真机关闭；R-005完整黄金矩阵仍留P6.5
未完成：P6.3 PLP重写、P6.4完整原生兼容、P6.5黄金矩阵；P5.4b真机硬件；P4.1安全头像上传
下一步：执行P6.3，冻结hcopyCustom包装器和config-plp契约后本地实现可审计PLP
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P5.4b1
修改：目标华为MRO-W00平板接入后，将原P5.4b拆为基础真机切片P5.4b1和仍依赖手机/外设的P5.4b2；不修改音频实现
验证：设备实测Android 12/API31、ARM64和4 KB页，兼容检查通过；真实麦克风录制3.1秒生成99200字节PCM，符合16000 Hz、单声道、16-bit；本地播放进入播放态并自然完成；录制中退后台后文件数从3恢复为2，清缓存后cache/audio为空；P6.2 JNI测试2项及完整仪器测试33项、0失败
清理：验收录音及音频缓存已从应用私有目录删除；未保存用户录音或设备资料到Git
计划偏差：原计划因没有USB真机将P5.4b整体BLOCKED，现Android 12 ARM64平板已经接入，但它不能覆盖手机听感、耳机、锁屏和来电场景
计划调整：P5.4b1标记VERIFIED；P5.4b2继续BLOCKED，获得目标手机和可控外部场景后恢复；固定黄金文件驱动的P6继续执行
决策：沿用ADR-011，按证据拆分节点且不以平板结果替代全部目标设备矩阵
风险：R-009已有真实麦克风字节率和后台清理证据，仍由P5.4b2的外设/系统中断及P6.5算法矩阵关闭
未完成：P5.4b2目标手机、耳机、锁屏、来电和听感；P6语音等价；P4.1安全头像上传
下一步：继续P6.3；外部设备条件满足后恢复P5.4b2
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P4.1
修改：复核Widget头像路径后确认旧七牛上传已注释且本地路径写入后端无效；在复用Java后端增加会话保护的POST /user/avatar，校验真实JPEG/PNG、5 MiB、4096边长和1600万像素，中心裁剪重编码512x512 JPEG后持久化并更新资料；Android使用系统Photo Picker、无存储权限的图片解码、圆形预览平移/缩放裁剪、multipart上传、受保护图片会话加载和写后回读
验证：后端完整335项测试、编译和健康检查通过，匿名上传401、跨用户上传403；Android qualityGate 212任务通过，三变体各115项JVM测试，华为Android 12 ARM64平板完整33项仪器测试；合成账号真实上传后得到512x512、17136字节JPEG，资料回读URL一致，强停重启后头像继续显示；裁剪和回显截图SHA-256分别为851DE88EEA15426E1D92D0D2D264918209DC310950237B9DAB97F83E221C41E1和6A901644C8B1B73C1D3AFD3F77303DB4F0A5ADA6DECEEA301FC4219240FF5E30
清理：未复制Widget七牛Secret、旧插件或用户真实图片；草稿和失败输出使用cache/avatar-draft并在取消/成功后删除；临时后端克隆、补丁、设备测试XML和本任务自行推送但未采用的演示图片在提交前删除
计划偏差：P4.1原因Java后端只有最终URL字段而BLOCKED；进一步检查确认Widget现状也不能可靠持久化头像。用户要求继续解决后，在既有Java后端补最小安全上传能力比复制七牛或交付孤立选择器更符合复刻结果
计划调整：后端能力部署并由独立仓库提交8402417后恢复P4.1；P4.1及P4整体标记VERIFIED，P7训练上传仍独立验收且不得从头像端点外推
决策：ADR-040；客户端不持有第三方Secret或长期上传凭据，后端负责权限、解码、重编码、路径和资料一致性
风险：R-003的头像部分关闭，训练上传部分继续IN_PROGRESS；内网HTTP风险R-014不变
未完成：P5.4b2外部音频场景、P6.3-P6.5和P7训练业务；短信注册继续按既定范围排除
下一步：执行P6.3本地PLP重写
提交：Android见包含本记录的本地Git提交；Java后端为8402417
```

```text
日期：2026-07-12
任务：P6.3
修改：增强旧ARM64探针以可选拉取WAV/PLP输出；解析确认旧libhello-jni.so内嵌HTK 3.4.1，冻结config-plp、旧包装器尾块填充、HTK大端头、834声明样本/830真实帧、14维、A/B压缩和CRC契约；新增纯Kotlin最小PLP编码器、结构化错误、受管私有输出与过期清理，不引入旧.so、整套HTK源码、后端服务或新Native库；加入旧PLP黄金资产和JVM/仪器测试
验证：旧ARM64探针重复得到PLP 23366字节、SHA-256 e815f6bc6cccffcaee48e784a88897098c9cd77310d99d657e5dec5f27127dee；新实现全部830x14解压特征RMSE 6.36e-5、最大绝对偏差6.21e-4，C0完全一致，能量RMSE 1.05e-5；qualityGate 212任务通过，Debug/Staging/Release各117项JVM测试、0失败，三变体ABI和16 KB APK检查通过；华为Android 12 ARM64/4 KB平板34项仪器测试、0失败；API35 x86_64/16 KB模拟器PLP和JNI共3项、0失败
清理：旧探针设备目录由finally删除；Git忽略的私有WAV/PLP拉取副本已删除，只保留非用户黄金PLP测试资产；平板和16 KB模拟器的plp/audio/voice-analysis缓存为空，测试包卸载，临时16 KB模拟器关闭；未复制旧libhello-jni.so、HTK源码、用户录音或配置外功能
计划偏差：原计划把本地重写放在语音算法/JNI阶段，事实确认PLP不需要继续使用Native；首次对比只有818帧，因为测试按实际尾块长度写入，而旧包装器错误地总写满4096字节并生成830帧。生产实现不应复制尾部填充缺陷，但黄金对比必须输入同一旧WAV
计划调整：采用ADR-041将P6.3实现为纯Kotlin固定配置编码器，避免新增ABI和16 KB风险；黄金构造精确保留旧尾块行为，生产按WAV真实data长度处理；P6.3关闭单样本实现与误差门禁，P6.5继续完整样本矩阵
决策：固定RMSE小于1e-4且最大绝对偏差小于1e-3；不以文件SHA完全一致要求跨浮点实现，但HTK结构、帧数、维数和CRC必须精确
风险：R-001显著降低但在P6.5前继续IN_PROGRESS；PLP无新增Native库，R-002由P6.4收口既有NDK库
未完成：P6.4完整原生兼容清单、P6.5完整黄金矩阵、P5.4b2外部音频场景和P7业务接入
下一步：执行P6.4
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P6.4
修改：从最终Debug/Staging/Release APK枚举全部.so，确认AndroidX graphics-path 1.0.1和两项自有audio库；新增Test-NativeLibraries.ps1，逐变体强制精确库名/ABI集合、ELF64机器类型、动态依赖白名单、所有LOAD段至少0x4000对齐并拒绝旧库名；新增verifyNativeLibraries并接入qualityGate
验证：qualityGate 174任务通过，verifyAndroidCompatibility继续确认SDK/ABI/ZIP 16 KB对齐；verifyNativeLibraries对Debug/Staging各6个、Release 3个，共15个最终APK条目通过；自有库固定NDK 28.2.13676358，华为Android 12 ARM64/4 KB独立Native探针五项旧值、异常-1019/-1003和WAV哈希通过；P6.3同轮API35 x86_64/16 KB JNI两项通过
清理：APK审计只解压到带随机ID的系统临时目录并在finally校验前缀后删除；ARM64探针设备目录由finally删除；临时16 KB模拟器已在P6.3验证后关闭；未加入旧.so、32位ABI、临时ELF或重复报告
计划偏差：Android Gradle合并Native中间目录包含graphics-path的armeabi-v7a/x86库，但ABI过滤后的最终APK没有32位条目；因此门禁必须检查最终APK而不是错误地把中间目录判为发布产物
计划调整：采用ADR-042，将原生库清单、机器类型、动态依赖和ELF对齐加入每次qualityGate；P6.4标记VERIFIED并进入P6.5完整黄金矩阵
决策：当前最终APK只批准AndroidX graphics-path与两项自有audio库；未来新增或更名必须显式修改门禁并补16 KB运行证据
风险：R-002关闭为VERIFIED；R-005完整黄金矩阵和R-015许可审查继续IN_PROGRESS
未完成：P6.5完整黄金矩阵、P5.4b2外部音频场景和P7业务接入
下一步：执行P6.5
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P6.5
修改：新增确定性Java音频矩阵生成器和ARM64旧Loader批处理脚本，冻结21个静音、噪声、音高、音长、音强、四声、六元音WAV、旧五项结果与逐样本PLP；新增共享HTK解码/对比工具、正常与5类异常输入仪器门禁；语音Kotlin网关补齐固定16 kHz单声道16-bit PCM结构/格式预检
验证：21个旧Loader进程均退出0；标量有效结果分别按离散精确、音高/音强1e-6、音长1e-9通过；PLP最坏tone-4 RMSE 1.095e-4、最大偏差4.084e-4，批准门禁1.5e-4/5e-4；生成器从零复现21个WAV哈希；qualityGate 174任务通过；华为Android 12 ARM64/4 KB平板与API35 x86_64/16 KB模拟器各36项仪器测试、0失败
清理：旧Loader设备目录和其临时编译目录由脚本finally删除；两台设备的audio、plp-features、voice-analysis工作缓存为空，仅保留按哈希管理的no-backup声调模型；Git忽略的生成/采集工作目录和临时Java类在提交前删除；未加入用户录音、旧.so、HTK源码或真实账号资料
计划偏差：旧ARM64发布库对全零样本返回非静音1，与Widget把0作为静音失败的业务代码冲突；旧包装器对静音/噪声的无效音高返回NaN并把音强/声调压成0。21样本中tone-4的PLP RMSE 1.095e-4略高于P6.3单样本1e-4门槛，但最大偏差仅4.084e-4
计划调整：采用ADR-043，不复制旧静音缺陷或NaN/伪零值，原生分别返回正确静音0和TooShort；PLP依据完整样本分布批准1.5e-4 RMSE与5e-4最大偏差双门禁；P6整体关闭，P7.1静态注册表可继续，P7.2真实录放流程仍等待P5.4b2
决策：ADR-043；黄金资产只使用可复现非用户合成样本，旧Loader逐样本独立进程隔离全局状态
风险：R-001和R-005关闭为VERIFIED；R-009的算法输入边界已关闭，外部设备/系统中断部分继续由P5.4b2保持IN_PROGRESS；R-015分发许可审查不变
未完成：P5.4b2目标手机、耳机、锁屏和来电场景；P7训练、评估、康复与安全上传；P8本地交付
下一步：执行P7.1显式模板注册表；设备条件满足时恢复P5.4b2
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P7.1
修改：新增StageTemplate、StageTemplateFamily、StageTemplateResolution和StageTemplateRegistry；大小写精确登记11项训练与8项动态评估值，解析只返回Supported或Unsupported，不生成文件路径；新增完整集合、逐项解析、空值/近似值/路径值/历史无实现值拒绝测试
验证：当前Widget训练templates目录11项、评估目录9项、P0机器清单、远程Java后端权威训练评估文档和真实合成账号接口交叉核验；真实7个评估模板返回8个唯一stageEnName且全部受支持；qualityGate 184任务通过，Debug/Staging/Release各121项JVM测试、0失败，三变体SDK/ABI/16 KB与Native白名单继续通过
清理：未生成页面、动态路径、接口缓存或一次性证据文件；真实接口核对只输出去标识化模板字段，不保存会话、账号、响应或用户资料；Widget与远程后端均保持只读
计划偏差：Widget评估目录有9项，但Eval_Result是客户端固定打开的汇总页而非后端stageEnName；远程文档另有Accuracy_Eval历史阶段，但当前Widget无对应模板且真实接口未返回。目录数量不能直接当作动态后端注册表数量
计划调整：采用ADR-044将P7.1注册表固定为19项受支持动态值；Eval_Result留P7.4类型安全本地路由，Accuracy_Eval和所有未知/近似值显式拒绝；P7.2仍按路线图等待P5.4b2退出
决策：ADR-044；后续训练与评估数据层不得绕过StageTemplateRegistry或拼接后端路径
风险：R-004由NOT_STARTED转IN_PROGRESS；注册表边界关闭，消费者接入与逐模板等价仍由P7.2-P7.4关闭
未完成：P5.4b2目标手机、耳机、锁屏和来电场景；P7.2-P7.5业务页面与安全上传；P8本地交付
下一步：设备条件满足后恢复P5.4b2，再执行P7.2
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P7.2a
修改：新增TrainingApi/Repository/ViewModel和课程/阶段模型，冻结getMycourses与getCourseStage表单、tempateID/stageLeared旧拼写、UUID轮次、进度和解锁映射；训练阶段强制消费StageTemplateRegistry训练类型；接入五入口主壳，Compact使用课程到阶段导航，Expanded使用课程/阶段双窗格；精确复用Widget的11项阶段标记PNG
验证：真实内网合成child账号登录成功且getMycourses返回result=success、0门课程；MockWebServer精确验证两个接口路径和全部表单字段；Repository/ViewModel覆盖成功、空、离线、超时、损坏字段、重复ID和未知模板；华为Android 12平板执行2项训练状态UI测试、0失败；qualityGate 174任务通过，Debug/Staging/Release各129项JVM测试、0失败，三变体SDK/ABI/16 KB和Native白名单通过
清理：没有新增动态页面路径、训练启动死入口、录音/上传占位代码、真实账号响应或凭据；Widget资源仅复制实际被阶段目录引用的11项PNG并核对哈希；ADB手工登录因平板输入法未接受数字注入而未列为通过证据，设备仅保留正常Debug安装
计划偏差：P7.2原先整体等待P5.4b2，但课程/阶段目录、题目契约和状态UI不依赖目标手机外部音频场景；旧Widget首阶段无条件可进入，即使后端stageStatus为0，后续阶段才按状态锁定
计划调整：采用ADR-045把P7.2拆为P7.2a目录、P7.2b题目契约和P7.2c真实录放上传；P7.2a/P7.2b先行，P7.2c继续等待P5.4b2；保留首阶段行为但在P7.2c关闭前不提供训练启动按钮
决策：ADR-045；接口字段保持后端旧拼写，业务模型使用正确命名；所有未知或评估类stageEnName均作为可重试错误，不降级为动态路径
风险：R-004的训练目录消费者边界已关闭，题目和逐模板页面仍IN_PROGRESS；R-003训练安全上传与R-009外部音频中断不变
未完成：P7.2b单题资源契约、P5.4b2外部音频场景、P7.2c真实录放/安全上传/记录/解锁和P7.3逐训练模板
下一步：执行P7.2b；设备条件满足时恢复P5.4b2
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P2.4
修改：恢复当前Widget的用户注册入口和蓝底白框注册页，迁移手机号、验证码、两次密码、儿童/老人、协议、注册与直接登录；新增sendMobileCode/mobileSignUp Retrofit契约、服务端错误体结构化解析、5秒边界、写操作不重试、注册成功后复用passSignIn建立Keystore会话；完整Widget协议HTML原样复用并以原生可滚动文本显示
验证：远程Java源码和权威文档确认非生产固定验证码123456、生产profile禁用；真实内网一次性合成child账号依次完成获取码、服务端验证码校验、创建、密码登录、昵称/性别/病种/生日/地区更新、默认头像上传和回读，全部返回ok且资料完整；MockWebServer精确验证两个表单和日志无手机号/验证码；qualityGate 174任务通过，三变体各137项JVM测试、0失败；华为Android 12平板26项主UI测试、0失败，注册页截图为evidence/p2/p2.4-registration-tablet.png
清理：一次性合成手机号和密码未输出、未保存、未提交；设备端截图拉取后删除；协议调试截图仅在Git忽略的private目录使用后删除；未加入smsVerification、短信权限、供应商SDK/凭据、微信入口、找回密码或明文记住密码
计划偏差：用户先要求只保留注册页面不实现功能，随后明确改为注册必须可用并用123456模拟；旧协议文件开头另有被注释的空body，首次解析误取后导致正文空白；首次完整门禁发现LocalContext资源读取不响应配置变化
计划调整：采用ADR-046重新打开P2.4并取代ADR-017/ADR-026中排除注册的部分；固定码由现有Java后端验证，客户端不硬编码成功；协议改取最后一个真实body并由平板测试固定正文；资源读取改为LocalResources后门禁通过。P2.4关闭后恢复P7.2b
决策：ADR-046；真实短信发送、短信登录/找回密码和微信仍不迁移，服务端禁用固定验证时客户端明确失败
风险：R-010继续VERIFIED，未引入旧SDK或新权限；公开注册接口依赖服务端现有限流，客户端映射429且不重试创建写操作
未完成：正式短信验证不在当前范围；P7.2b题目契约、P5.4b2外部音频、P7.2c真实训练执行链路
下一步：执行P7.2b；设备条件满足时恢复P5.4b2
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P2.5
修改：登录页恢复记住密码复选框；新增RememberedCredentialsStorage及独立AndroidKeystoreRememberedCredentialsStorage，使用AES-256-GCM、独立alias和独立偏好文件；LoginViewModel异步读取，只在真实密码登录成功后按当前选择写入，取消立即清除，退出/会话过期重新读取，注册自动登录不保存
验证：Widget确认旧行为默认勾选、普通存储明文且在认证结果前写入；原生单测覆盖成功后保存、失败不覆盖、取消清除、退出恢复、注册不保存和密文写入失败安全降级；华为Android 12平板28项仪器测试、0失败，直接检查偏好值不含测试手机号/密码、跨存储实例解密一致、篡改密文读取为空且键被删除；真实页面默认未选，点击后变为已选；qualityGate 174任务通过，Debug/Staging/Release各141项JVM测试、0失败，SDK/ABI/16 KB和Native白名单继续通过
清理：未迁入Widget的普通存储键login_username/password，不记录或提交真实凭据，不新增权限/域名/依赖；设备截图临时文件拉取后删除；应用allowBackup=false保持不变；P7.2b仅完成只读盘点，尚无未提交代码需要回滚
计划偏差：用户在P7.2b盘点期间新增保存密码要求；Widget在请求发出后、成功结果前保存明文，且默认勾选，与既有ADR-026冲突
计划调整：新增P2.5并优先关闭；采用ADR-047保留记住密码用户结果但不复制明文、默认勾选或登录前写入。P2.5提交后按原顺序恢复P7.2b
决策：ADR-047；凭据密钥与JSESSIONID会话密钥分离，退出登录不等于撤销用户主动保存，取消勾选才删除保存凭据
风险：新增R-016并以Keystore、默认关闭、禁用备份、失败清除和真机密文证据关闭；现有认证日志脱敏不变
未完成：P7.2b题目契约、P5.4b2外部音频、P7.2c真实训练执行链路
下一步：恢复P7.2b；设备条件满足时恢复P5.4b2
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P7.2b
修改：新增resource/getPartInfo表单契约、TrainingQuestion及Choice/Guided两类结构化内容、11模板专用字段解析和统一内网媒体转换；Repository拒绝坏JSON、外部URL、重复选项、非单题和越界请求；ViewModel新增加载/空/错/重试、有界翻页及按阶段恢复上次成功页；已解锁且有题阶段可进入原生Compose题目页，选择题展示真实图片，引导题展示标题/说明/海报，未启动录音、播放、上传或提交
验证：当前Widget 11个frm/win、远程Java ResourceController/ResourceAppService/UserActivityQueryRepository、数据库11模板资源三方核验；后端确认curpage从1开始且每页1题，越界为空数组；全量数据库审计最终1025/1025条训练资源JSON有效、必需结构完整、外部绝对URL为0；MockWebServer精确验证四字段表单；11模板资源样本和危险/损坏边界自动化通过；用户授权开发期数据库修改后，为合成child账号幂等新增1条courseID=101、status=1、transactionID=codex-dev-fixture-p72b测试订单，真实接口返回1课程/9阶段/2题，华为Android 12平板完成登录、阶段进入和1到2题翻页；qualityGate 174任务通过，Debug/Staging/Release各145项JVM测试、0失败，平板44项常规仪器测试通过且私有凭据真实链路1项另行通过；公开截图SHA-256为D2B3BCBFF063265967EAFC1F17244835739C517426E052D74C241F89A6FA11B0
清理：删除ADB输入法排查产生的私有XML和同构假数据截图，只保留真实链路公开截图；常规仪器测试不传私有参数时真实链路用例SKIPPED，账号密码仅从Git忽略文件传入且未输出/提交；数据库夹具保留唯一transactionID供复验和可识别回滚；全量审计发现resourceID=1076/courseID=107/partID=68的Breath_training文本缺少结束引号，已按精确主键和not json_valid条件修复1行并复验；Widget和Java后端源码保持只读，未生成越界完成页、录音/上传占位按钮或客户端Secret
计划偏差：旧Widget把partsTotal+1作为完成页并用字符串replace后JSON.parse；权威后端实际对curpage-1分页且越界只返回空parts。合成账号原本无已购训练课程，用户随后明确授权开发过程中的任何数据库修改；华为系统ADB输入无法向手机号键盘提交字符；首次全量审计发现1条既有Breath_training资源不是合法JSON
计划调整：采用ADR-048把完成态从页码域分离并在Repository边界一次性结构化解析；采用ADR-049为合成账号写入带标记幂等订单，修复可确定的单行资源标点错误，并增加仅显式传入私有凭据才运行的真实Compose链路测试，绕过设备输入法而不把凭据写入源码；P7.2b关闭，P7.2c继续等待P5.4b2
决策：ADR-048、ADR-049；后续模板不得直接解析data字符串、绕过媒体白名单或用partsTotal+1请求完成页
风险：R-004的训练题目消费者边界关闭，逐模板交互仍IN_PROGRESS；R-003训练上传、R-009外部音频中断和R-008后续模板平板布局不变
未完成：P5.4b2目标手机/耳机/锁屏/来电；P7.2c录放、分析、安全上传、记录和解锁；P7.3逐模板交互、P7.4评估、P7.5康复
下一步：设备条件满足时执行P5.4b2并进入P7.2c；否则只继续P7.3中不依赖录音/提交的单模板视觉契约
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P7.3a
修改：为Auditory_discrimination接入已验证的前台Media3播放；选项图可播放对应示范音，中心控制顺序播放两项，首次学习显示旧行为帮助；翻页、返回和完成停止播放。末页仅提交最终partID、当前turn、空voiceURL和status=2，成功后刷新阶段目录；失败保留题目以便重试
验证：Repository/Retrofit精确验证recordTraining表单和非法完成拒绝；ViewModel验证单项/顺序播放、失败可重试和成功刷新；华为Android 12平板Compose验收4项与全量45项常规仪器测试通过（私有真实用例未传凭据时跳过）。私有真实链路完成内网两项资源播放、末页提交和返回阶段列表；后端JDBC确认恰好新增1条status=2且空uploadVoice训练记录及1条learnedTimes=1阶段状态，随后按合成userID=346/courseID=101的精确主键条件回滚，复查training=0、stage=0。qualityGate通过，Debug/Staging/Release各150项JVM测试；公开截图SHA-256为61BAD1CEB9268CE409177E2FE18AE135A697B70676F0655A18BB917955334C78
清理：未新增麦克风权限、上传占位、客户端Secret或完成页请求；证据截图从手动仪器运行的debug外部目录拉取后保留公开版本，测试产生的两次训练/阶段副作用均回滚；凭据始终只从Git忽略私有文件读取且未输出
计划偏差：P7.2c原先概括性地等待P5.4b2，但旧听觉分辨不录音，只依赖已验证的前台示范音播放；实际后端完成接口会创建训练和阶段状态，不能只凭成功响应判定完成
计划调整：按ADR-050关闭P7.3a并将其与P7.2c安全上传边界分离；P7.3b开工前先重新确认是否属于非录音模板，P5.4b2继续阻塞所有录音路径
决策：ADR-050
风险：R-004和R-008对P7.3a已缓解；R-003、R-009及其余模板风险不变
未完成：P5.4b2目标手机/耳机/锁屏/来电；P7.2c录放、分析、安全上传、记录和解锁；P7.3b-P7.3k、P7.4和P7.5
下一步：盘点P7.3b的Widget与后端事实；设备条件满足时恢复P5.4b2
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-12
任务：P7.3b
修改：为Auditory_identification接通题干播放后解锁、正确/错误选项反馈、错误反馈后自动重播题干、成功海报与共享认证OkHttp的静音Media3循环视频；视频语义暴露加载/首帧/失败状态；完成复用最终题、空voiceURL、UUID turn和status=2并刷新阶段目录；中断事件只处理当前媒体源，避免迟到事件污染新播放
验证：逐行对照当前Widget的frm/win/help及Java后端TrainingRecordService；Repository和ViewModel覆盖两种听觉模板的精确完成字段、题干失败不解锁、错误反馈重播、正确反馈视频和完成刷新；三变体各153项JVM测试、0失败；华为MRO-W00 Android 12平板公开仪器测试47项、0失败，私有合成账号真实四题流程2次通过，第二次在Media3首帧回调后才截图且Logcat无PlaybackException；JDBC确认最终partID=67、空uploadVoice、UUID hacks、status=2及learnedTimes递增，随后事务回滚；qualityGate 174任务成功，三变体SDK/ABI/16 KB和Native白名单通过；公开截图SHA-256为3D430C1E3F5AA9910347EC04BC196F03CD7F03B668EEB4D4F036E5B7DC49A288
清理：删除私有失败截图/XML和拉取的已装APK副本，移除设备临时失败文件并卸载debug.test测试包；保留并启动com.yuanyin.children.debug主应用。精确删除本轮trainingID 20650/20651、阶段状态6003，以及此前WIP真实P7.3a复验遗留的trainingID 20649/阶段状态6002；SQL复查training=0、stage=0，外部API复查阶段17学习0可用、阶段18/19学习0锁定。旧completeAuditoryDiscrimination代码引用为0，私有凭据和数据库配置未写入仓库
计划偏差：旧Widget答错后不是直接重新允许选择，而是播放失败反馈后自动重播题干；首次真实测试只等待PlayerView容器语义，AndroidView contentDescription没有进入Compose语义且不能证明视频首帧；Gradle JVM未继承本机HTTP(S)_PROXY，在线依赖解析长时间等待；平板已装Debug使用C盘早期调试证书，而固定D盘环境新生成了不同证书
计划调整：在当前切片内增加错误反馈/题干串联与源匹配中断处理；视频验收改为显式Media3首帧状态后截图；依赖元数据一次性通过命令级JVM代理补齐，最终qualityGate离线执行；平板覆盖构建显式使用原调试证书并将双证书事实写入开发环境文档，禁止因签名不匹配直接卸载主应用。任务范围和后续顺序不变，P7.3b关闭后转P1.7
决策：ADR-055；听觉辨识是非录音模板，独立视频必须共享认证网络会话，音频继续由统一AudioPlayback播放，视频静音避免双音轨
风险：R-004和R-008对P7.3b已缓解；R-003训练上传、R-009外部中断及P7.3c-P7.5仍IN_PROGRESS；Debug双证书仅为本机开发环境约束，不等同正式签名恢复
未完成：P1.7历史启动图标；P3.5/P3.6/P3.7平板与资料修正；P5.4b2目标手机/耳机/锁屏/来电；P7.2c录音上传、P7.3c-P7.3k、P7.4和P7.5
下一步：执行P1.7，从平板旧正式包提取并核验SpeakNow/S原图及资源形式
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-13
任务：P1.7
修改：从平板已安装com.yuanyin.children正式APK提取四密度SpeakNow/S传统PNG，替换原生AU drawable-nodpi图标；保持Manifest的@drawable/ic_launcher且不新增adaptive/roundIcon；新增verifyLauncherIcons并接入qualityGate，锁定资源集合、尺寸、源字节哈希、Manifest契约和三变体APK解码像素；将历史资源的两项Lint例外限定到四个批准路径
验证：旧APK SHA-256为4860AEF28E02C36D331B48D1C867AC927B647EABE6DF32B9F8AA5F85FC4D1209；四图尺寸72/96/114/144 px及SHA-256与旧包逐字节一致；qualityGate 175任务成功，三变体SDK/ABI/16 KB、Native白名单和启动图标验证通过，Release恢复为未签名APK；华为MRO-W00桌面同时显示旧正式包与新Debug包且图标一致，Pixel API35模拟器验证圆形蒙版，Android 15录屏捕获系统启动页后正常进入登录页；公开证据SHA-256分别为平板781551D78F8702A7F881E930E8864C5E84CB508E997E577C17CF6F6C20D2A0BB、Pixel圆形49F86E1D4CFCE3056876BD8D782EB2F0A2F57851C49F76F645AC9319033CB0F1、启动页DAE50E8E721DFF94CDCBBA7947552347D4AC68BF3F6420DB499E25D4630185F5
清理：删除本节点私有旧APK副本、反编译资源、失败启动帧、录屏帧和设备临时文件；保留三张无敏感信息公开截图。旧正式客户端未修改或卸载，平板com.yuanyin.children.debug保持安装；旧Widget AU资源仍留在Widget工程作为考证且未修改Widget
计划偏差：旧包不是现代统一dp或adaptive图标，而是四张不同dp尺寸的全不透明传统PNG；Android Lint因此报告IconLauncherShape和IconDipSize。华为平板没有screenrecord且启动过快，无法稳定捕获含图标的系统启动帧
计划调整：为保持旧包原始字节，不重采样或虚构adaptive资源；用哈希/像素门禁约束后，只对四个具体资源路径窄豁免两项Lint。启动页与圆形遮罩改在Android 15 Pixel模拟器录屏验收，平板继续负责新旧并存和厂商方圆角遮罩
决策：ADR-053由IN_PROGRESS关闭为VERIFIED；沿用旧包传统资源形式，不把当前Widget AU图标或截图裁切作为来源
风险：R-019关闭；没有新增权限、SDK、域名、密钥或签名配置。历史全不透明图标在不同启动器上的系统遮罩已由华为和Pixel交叉验证
未完成：P3.5/P3.6/P3.7；P5.4b2目标手机/耳机/锁屏/来电；P7.2c录音上传、P7.3c-P7.3k、P7.4和P7.5
下一步：严格按路线图执行P3.5，先冻结导航轨底部功能组的窗口尺寸验收测试
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-13
任务：P3.5
修改：将YuanyinMainShell从NavigationSuiteScope默认入口排列切换到Material 3 NavigationSuite的显式navigationItems接口，并以navigationItemVerticalArrangement=Arrangement.Bottom锚定导航轨五入口固定组；Compact底部栏仍由同一自适应组件保持标准横排；新增按实际语义边界识别栏/轨的设备测试，覆盖组高、底部距离、同排/同列、五项点击选中和图标无障碍标签，并从被测根节点直接生成平板证据
验证：新增测试在改动前于华为平板明确失败“Navigation rail group must begin in the lower half”，改动后通过；华为MRO-W00全量50项仪器测试48通过、2项私有真实训练用例按既有条件跳过；同一专用测试在873x1840约388dp Compact、2588x1840约1150dp Expanded、物理横屏和物理竖屏四种窗口均通过；qualityGate 175任务成功，三变体JVM、构建、Lint、ktlint、SDK/ABI/16 KB、Native和历史启动图标门禁全部通过；公开截图SHA-256为6F64CD651FB937B7197961FAEA549DEE32663894DB4D5FE57D78D528D8B20B4E
清理：测试结束后恢复wm size、用户旋转和自动旋转，卸载com.yuanyin.children.debug.test，删除设备临时XML/截图及本地0字节失败截图；重新安装并启动C盘旧调试证书签名的主Debug应用，确认包和前台MainActivity存在。未新增依赖、资源、权限、域名或后台任务
计划偏差：原预期可能需要自定义导航轨容器，实际锁定的Material 3 1.4.0已提供navigationItemVerticalArrangement，可直接保留标准组件语义和尺寸；connectedDebugAndroidTest结束后自动卸载目标与测试APK，直接窗口复验首次缺少runner/target；登录后厂商screencap异常输出0字节
计划调整：采用库内Arrangement.Bottom这一更窄实现，不新增设备或像素分支；窗口矩阵改为手工安装同批测试APK后直接运行instrumentation，并在finally恢复设备状态；视觉证据改由Compose根节点captureToImage生成，避免使用无效系统截图。任务范围和P3.6顺序不变
决策：更新ADR-021，导航类型继续由窗口自适应决定，仅导航轨入口组采用底部纵向排列
风险：R-008仍IN_PROGRESS；P3.5对应导航轨风险已缓解，P3.6课程/资讯主从关系及P7其余平板多窗格仍待完成
未完成：P3.6/P3.7；P5.4b2目标手机/耳机/锁屏/来电；P7.2c录音上传、P7.3c-P7.3k、P7.4和P7.5
下一步：执行P3.6，先建立课程/资讯首次不选择、不请求详情及点击/关闭/恢复的状态测试
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-13
任务：P3.6
修改：课程/资讯Expanded组件改为可空详情状态，未选择时全宽列表、有效选择时列表-详情分栏，详情标题栏新增关闭图标；MainShell将保存选择与详情加载拆为Select/Load回调，keyed effect统一处理首次选择、替换和保存状态重载；删除自动首项和失效项替换逻辑，列表已加载后缺失选择才关闭，加载前保留保存ID；列表刷新使用force=true。Compact继续现有全屏详情路由
验证：状态单测在改动前分别因自动选择首项和替换失效项失败，改动后通过；宽屏集成测试首次发现点击与effect对同一ID重复请求并据此拆分Select/Load，最终证明课程/资讯首次与刷新0详情请求，2001→2002和7→8均各精确请求一次，关闭恢复全宽列表；华为平板全量53项仪器测试51通过、2项私有真实训练用例跳过；388dp/物理竖屏Compact和1150dp/物理横屏Expanded四种窗口专测通过；三变体各154项JVM测试、qualityGate 175任务及SDK/ABI/16 KB/Native/启动图标门禁通过；课程/资讯截图SHA-256为C263CCF25C22E1C098487D270200605CE1697C5C726B6E12AF8E55119AD1496E和90244AB92C543C8446CC84A4855FA8FABBC1A6CBF370E3132691FCA404F6E345
清理：恢复wm size、旋转和自动旋转，卸载debug.test并删除设备外部证据副本；保留两张无账号/资料/地址的合成列表公开截图。主com.yuanyin.children.debug重新启动并确认MainActivity前台；未新增依赖、权限、资源、域名或后台任务
计划偏差：原逻辑不仅自动首项，还在点击时直接请求且选择effect可能再次请求；首次宽屏集成测试实际得到[2001,2001]，不能只隐藏详情UI。尝试使用当前Compose StateRestorationTester直接做规则级重建时发现该实验API已要求ComposeUiTest而与现有AndroidComposeTestRule不兼容
计划调整：选择事件只保存ID、effect作为唯一加载入口，既消除重复请求又统一选择替换和重建；撤回不兼容的实验测试框架切换，改以rememberSaveable既有P3.4设备证据、加载前保留选择纯状态测试和旋转窗口矩阵覆盖恢复边界。任务范围和P3.7顺序不变
决策：ADR-051由IN_PROGRESS关闭为VERIFIED；宽屏详情必须由明确选择驱动，关闭或加载后失效项恢复全宽列表
风险：R-008继续IN_PROGRESS，但P3课程/资讯主从布局风险已缓解；P7其余平板多窗格仍待逐项完成
未完成：P3.7；P5.4b2目标手机/耳机/锁屏/来电；P7.2c录音上传、P7.3c-P7.3k、P7.4和P7.5
下一步：执行P3.7，先以历史可空字段和外部头像响应建立Repository/ViewModel契约测试
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-13
任务：P3.7
修改：资料Repository继续严格要求result=success和响应userID等于会话用户ID，但不再因空昵称或非内网头像拒绝整份资料；六个可选字段空值映射为空字符串，外部头像不加载并降级为本地默认头像；个人中心空昵称显示“未设置”；新增纯UI五项补全入口测试，以及使用私密参数的真实后端历史资料加载、昵称补全和全新登录回读测试
验证：Repository覆盖空昵称/全部可选空字段、内部头像、外部头像、错误result、错误ID和非法会话ID；华为MRO-W00 Android 12平板先通过可逆JDBC夹具把合成账号改为五项空资料加外部头像，第一测试真实登录后显示五项“未设置”和默认头像并经现有入口补全昵称，JDBC得到NICKNAME_OK；清空客户端数据后第二测试重新登录并由GET回读昵称及四项“未设置”；两项测试各1项通过，数据库随后RESTORED。全量平板58项中54项常规通过、4项私密参数测试按设计跳过，0失败；qualityGate 175任务成功，三变体单测/构建、Lint、ktlint、SDK/ABI/16 KB、Native及启动图标门禁通过。三张公开截图SHA-256依次为BCA61070CA45985E87773D5A7C4E49BA26F59BD00C1C8C2A1CB48D37E72DC99A、95163242773496079E60E9275F977630B99665AC19233CAD6B1A4F3D0D76322A和35FD2CC8BF721387F26732E51A139436C02A54C67B2F209B7D17A6A91485AFA1
清理：JDBC夹具先备份六字段，测试后原样恢复并删除远端备份/source/class；删除本地忽略目录中的临时夹具源码、旧WebView dump和失败诊断截图/XML；卸载debug.test并重新安装启动com.yuanyin.children.debug，确认旧正式包和Debug包并存且Debug MainActivity前台。公开证据不含手机号、密码或真实资料；凭据、原资料和数据库配置未输出或提交
计划偏差：原计划直接使用真实旧账号只读加载；实际旧APICloud WebView不暴露可自动化字段，run-as不可用，现存旧客户端登录状态已被合成账号替代，无法在不提取或重置真实用户凭据的前提下重复登录。首次端到端测试还误把昵称按钮文案写成头像页的“保存”，实际为“确认”，未产生写操作；修正测试后通过
计划调整：保留先前旧账号success响应因空昵称/外部头像被过严拒绝的事实，不冒险获取真实凭据；改在同一真实Java后端以可逆合成账号精确复现历史响应，覆盖读取、补全、数据库落库和全新登录GET回读，验证强度不依赖不可重复账号状态。P3.7与P3关闭，严格顺序转到P5.4b2
决策：ADR-052关闭为VERIFIED；可选历史字段不影响资料身份契约，外部媒体边界不因兼容而放宽
风险：R-017关闭为VERIFIED；R-008在P3范围内已缓解但P7自适应页面仍IN_PROGRESS；R-003、R-009和R-014不变
未完成：P5.4b2目标手机/耳机/锁屏/来电；P7.2c录音上传；P7.3c-P7.3k、P7.4和P7.5；P8本地交付
下一步：取得目标手机及外部场景后执行P5.4b2，不在门禁前继续依赖录音的后续任务
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-13
任务：P5.4b2a1与P5.4b2延期调整
修改：接入三星Galaxy S23 SM-S9110后，将当前版本手机基础真机证据与人工听感/耳机/真实来电拆为P5.4b2a1和P5.4b2a2；新增脱敏机器证据；按用户决定将P5.4b2a2及Android 12手机P5.4b2b延期到后续功能实现完成后。P7.2c由BLOCKED改为NOT_STARTED，允许继续契约、实现、自动化和现有设备验证，但相关P5/P7/P8完成状态继续受延期门禁约束
验证：Galaxy S23实测Android 16/API36、ARM64、4 KB页和2025-08-01安全补丁，系统声明麦克风、音频输出、蓝牙及蜂窝通话能力；Test-DeviceCompatibility安装启动通过；Debug验收页真实录音10秒生成320000字节应用私有PCM，本地Media3播放进入播放态并自然显示“播放完成”；录音中熄屏进入Dozing，cache/audio文件数1→2→1；connectedDebugAndroidTest BUILD SUCCESSFUL、0失败，设备窗口不适用和缺私密参数用例按条件跳过；qualityGate 175任务通过。录音完成和播放完成截图SHA-256分别为D9B2BFBA41B957B27FC6EF9192623789EDC8DF74F65DB0562C2C73B5AFAB32C7与C7006E561627410787ECCD407ACEBE89B2DBF904B6F23C6372DD22CE244BA7A4
清理：删除本地evidence/private中的P5.4b2a临时UI dump及设备/sdcard五个临时XML，确认debug.test测试包不存在；保留两张无账号、录音内容、设备序列号的公开状态截图和一份脱敏JSON。重新安装并启动com.yuanyin.children.debug，确认三星MainActivity前台；华为平板未修改
计划偏差：原计划在当前手机接入后立即完成听感、耳机和真实来电，再等待Android 12手机；实际Galaxy基础状态测试完成后，用户明确要求把有线/USB-C/蓝牙耳机和真实来电放到后续任务结束后，主观听感也未得到人工确认
计划调整：采用ADR-056把“允许继续实现”和“允许标记最终通过”分离。后续可继续P7录音链路，但不得以Galaxy基础状态、模拟器、平板或单测冒充延期场景；P5、依赖真实录放的P7节点和P8交付必须等P5.4b2a2/P5.4b2b关闭
决策：ADR-056；延期是顺序调整，不是范围删除或验收豁免
风险：R-009继续IN_PROGRESS；Galaxy关闭当前版本手机精确PCM和锁屏清理风险，耳机路由、真实来电、主观听感和Android 12手机风险保留
未执行：Galaxy人工听感、有线/USB-C/蓝牙耳机输入输出与录音中切换、真实来电中断/恢复；Android 12/API31手机同矩阵
下一步：执行P7.2c契约与安全上传公共链路；后续功能实现完成后恢复全部延期真机场景
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-13
任务：P3.8
修改：暂停且清理未完成的P7.2c1本地草稿，重新打开P3并新增P3.8；YuanyinMainShell显式固定NavigationSuiteType.NavigationBar，Compact/Medium/Expanded五入口统一置底，删除导航轨纵向排列分支；课程/资讯与训练内容区继续使用既有自适应单栏/双栏；PROJECT、ROADMAP、FEATURES和ADR-057同步更新
验证：用户截图证明当前Expanded窗口仍把五入口放在左侧；Android官方Layouts and navigation patterns、Build adaptive navigation及Navigation rail文档建议大屏通常使用左侧导航轨，因此本次明确记录为产品复刻例外。Kotlin与仪器测试编译通过；华为MRO-W00横屏2800x1840、竖屏1840x2800、873x1840约388dp和1840x2588约1150dp四种窗口专测均通过，五项同排、顺序、底部位置、点击选中、无障碍标签和内容不遮挡全部满足；完整54项仪器测试0失败；qualityGate 175任务通过，三变体各155项JVM测试0失败，SDK/ABI/16 KB、Native白名单和历史图标门禁继续通过；真实登录训练课程/阶段双栏截图SHA-256为ADABA676C7AFE276972646B6CAC15EBC377D79858811B2DD5C9C9A272CEBE0EF
清理：未完成P7.2c1未部署或修改远端后端，未提交文档已撤回，Git忽略的后端草稿目录已删除；平板四种测试窗口和旋转恢复为物理2800x1840及自动旋转，删除设备/本地私有截图和临时API反射目录，卸载debug.test；新版com.yuanyin.children.debug保留并启动，MainActivity前台且会话与真实课程数据仍在
计划偏差：P3.5依据此前要求和通用大屏规范把导航轨纵向组贴近左下并已验证；用户现在明确否定左侧导航，要求平板入口置于屏幕下方
计划调整：保留P3.5历史证据，不改写已发生事实；新增P3.8并在实施时将P3重新置为IN_PROGRESS，节点通过全部验收后恢复为VERIFIED。强制Material 3 NavigationBar用于全部窗口尺寸，课程/资讯等双栏内容不回退为放大手机布局
决策：ADR-057关闭为VERIFIED；官方通用大屏建议保留为事实，但本产品五入口固定底部，内容区继续自适应
风险：R-008在P3顶层导航和课程/资讯范围内已缓解，P7其余训练、评估和康复页面仍IN_PROGRESS；调试证书事实已按已装APK更新
未完成：P5.4b2延期外部音频门禁；P7.2c录音上传、P7.3c-P7.3k、P7.4、P7.5和P8
下一步：恢复P7.2c，先冻结录音训练安全上传公共契约
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-13
任务：P3.10
修改：保留P3.9首次全宽课程列表和明确选择规则；删除Expanded选中态约300dp“我的课程”主栏、分隔线和双窗格分支，选择课程后与Compact共用全宽TrainingStageList，只显示课程标题、阶段、刷新和返回入口；更新交互/几何测试，直接断言“我的课程”和课程卡消失、阶段行至少占90%可用宽度、返回后课程列表恢复；新增ADR-059并同步PROJECT、ROADMAP、FEATURES和R-008
验证：主代码与仪器测试编译通过；华为MRO-W00目标训练UI 7项0失败，证明进入课程后列表消失、内容全宽、紧凑阶段行和返回契约；带Git忽略合成凭据的真实只读链路1项通过；完整仪器回归共62项结果、0失败，其中5项缺私有参数按设计跳过；qualityGate 175任务通过，三变体构建/JVM测试、Lint、ktlint、SDK/ABI/16 KB、Native白名单和启动图标门禁继续通过；公开截图SHA-256为56E7EC7B560FD42EA148EEFF9B4CE4676B11B89569A3E678F8F168E01A11F752
清理：删除代码中的固定300dp课程主栏、VerticalDivider、已失效窗格测试标签、恒为null的selectedCourseId及不可达选中配色；保留P3.9双栏截图作为已经发生且被后续决策取代的历史验收证据，不作为当前视觉基线；未新增依赖、权限、域名、后端改动或敏感数据
计划偏差：P3.9原预期在宽屏选中课程后保留紧凑主栏以支持快速切换；用户用真实平板截图确认该主栏进入课程后仍然干扰内容层级，明确要求只显示课程内容
计划调整：新增P3.10和ADR-059，取代ADR-058选中后主从部分但保留首次全宽列表与明确选择；训练目录不再为多窗格而多窗格，课程/资讯的选择驱动双栏不受影响，P7题目和后端契约不变
决策：ADR-059关闭为VERIFIED；Expanded训练目录采用列表到全宽课程内容的切换路径
风险：R-008继续IN_PROGRESS；本节点关闭训练课程/阶段目录的常驻主栏问题，P7其余训练题目、评估和康复自适应仍须逐页验收
未执行：P5.4b2延期的人工听感、耳机、真实来电和Android 12手机；P7.2c录音上传、P7.3c-P7.3k、P7.4、P7.5和P8
下一步：恢复P7.2c，先冻结录音训练安全上传公共契约
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-13
任务：P3.11
修改：将ProfileHomeScreen从全宽资料条加纵向菜单重构为账户仪表盘；Compact/Medium使用资料摘要、固定2×2入口和退出登录的可滚动纵向布局，Expanded使用312dp资料侧栏和弹性2×2入口区；保留原头像、昵称/地域/生日/性别、未设置降级、四条业务路由、签退中禁用和底部五入口。增加稳定语义标签、长文本省略及真实合成账号个人中心验收测试，登录提交前精确核对手机号字段并核对密码掩码长度
验证：交互测试覆盖资料卡、个人资料、学习记录、评估记录、设置和退出回调；388dp/720dp/960dp几何测试验证上下/左右关系、2×2行列、112dp以上目标和无重叠，长昵称/地域及签退中状态通过。华为MRO-W00完整68项仪器测试0失败、6项缺私有参数用例按设计跳过；华为Android 12平板和Galaxy S23 Android 16分别以私有合成账号执行真实只读个人中心1项并通过。qualityGate 175任务通过。手机1080x2340和平板2800x1840截图均已逐像素目视确认非空、无裁切和底栏遮挡，SHA-256分别为CA74AD50650CAE2FBCD37E6690CC16F7088397260717208418CBE5076DDA4289和6E72553C7A7AC9C566EBE39205E443E53BC162D7BA2B9B7E418B01BA4C601002
清理：未新增依赖、资源、权限、域名、后端写操作或设备型号分支；凭据和失败诊断层级只在Git忽略的evidence/private。先复核并以316b09d提交此前已验证但未提交的P3.9/P3.10最终训练状态；P3.9中间布局已被P3.10取代，不伪造过时独立提交
计划偏差：首次手工ADB登录在用户截图中暴露手机号框未写入而密码已写入；原流程只确认输入命令提交，未确认字段状态。尝试快速文本、逐字符文本和数字KeyEvent仍被华为数字IME吞掉。用户指出后停止盲试，改用仓库既有Compose语义输入；新增真实测试在点击登录前分别校验手机号精确值和密码掩码长度。首次带新门禁的后端登录等待发生一次超时，重跑同一测试通过；Galaxy一度从ADB断开，恢复连接后通过同一测试
计划调整：真实登录与截图统一由Compose仪器测试完成，不再用坐标和原始ADB文本事件输入凭据；字段状态成为提交登录的硬门禁。布局范围、断点、业务路由和验收条件不变
决策：ADR-060关闭为VERIFIED；个人中心在全尺寸使用统一2×2操作语言，Expanded只改变资料与操作区的空间关系
风险：R-008继续IN_PROGRESS；个人中心等比放大风险已关闭，P7其余训练题目、评估和康复仍需逐页自适应验收
未执行：P5.4b2延期的人工听感、耳机、真实来电和Android 12手机；P7.2c录音上传、P7.3c-P7.3k、P7.4、P7.5和P8
下一步：恢复P7.2c，先冻结录音训练安全上传公共契约
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-13
任务：P7.5a
修改：按用户确认把康复提前到P3.11之后，将P7.5拆为真实契约、首元音纵向链路和六元音扩展；从当前Widget固定a/o/e/i/u/v资源映射、远程Java权威文档、AiProxyController/AiProxyService及其测试冻结JSESSIONID multipart、RIFF WAV、180秒超时、结果字段和内网媒体边界；新增脱敏结构化契约证据和ADR-061
验证：六个参考MP4均从10.10.16.135:5000返回HTTP 200，逐文件尺寸/SHA-256锁定，ffprobe确认全部H.264视频和AAC 44.1 kHz双声道音频。使用Git忽略的非用户参考a元音（16 kHz、单声道、pcm_s16le、2.718063秒）与合成账号JSESSIONID调用部署态POST /lansys/ai/render/audio，48.3秒返回success=true/status=success/output_format=mp4；profile_trajectory_video_url与output_url指向同一批准内网/ai-service/ MP4，HEAD为HTTP 200、video/mp4、102842字节。匿名请求401；无效元音实际502加err_vowel_unsupported；无效格式400加err_output_format_unsupported
清理：真实探针未写数据库业务记录；账号、密码、Cookie、完整响应和探针WAV只在内存或Git忽略evidence/private，公开证据不含凭据或会话。远程Java/AI工作区本来存在未提交改动，本节点只读检查且未修改、暂存、提交或部署远程文件
计划偏差：原路线先做P7.2c再做P7.5；用户看到误导性“暂无康复项目”后明确选择优先康复。权威API表仍漏写vowel参数，但远程Controller HEAD、测试和部署成功探针均证明vowel已校验并透传；无效元音部署态为502而非源码预期的本地400
计划调整：P7.5a先关闭真实契约，P7.5b替换占位并完成首元音，P7.5c再扩到六项；客户端按业务错误体兼容非2xx状态，不根据固定HTTP码判断元音错误。P7.2c顺延但安全上传门禁不降低
决策：ADR-061 VERIFIED；只上传真实RIFF WAV，AI不自动重试，结果只接受固定内网主机，优先profile_trajectory_video_url并兼容同响应output_url
风险：R-018继续IN_PROGRESS；接口、媒体和容器事实已关闭，客户端转换、上传、白名单、失败重试与临时文件清理留P7.5b/c
未执行：原生康复UI、录音、WAV准备、上传和轨迹播放；P5.4b2延期场景；P7.2c、P7.3c-P7.4和P8
下一步：实现P7.5b首元音a完整纵向链路并替换占位
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-13
任务：P1.8
修改：新增Gradle `quickCheck`和`debugGate`入口；本地构建脚本默认复用Daemon并执行Debug快速检查，最终验证可显式使用`-NoDaemon`；AGENTS、QUALITY和开发反馈指南定义L0-L3风险矩阵、定向仪器命令、小型视觉反馈批次及按事实触发的文档/证据规则；新增ADR-062
验证：`gradlew tasks --group verification`显示两个新入口；构建脚本连续两次`quickCheck`分别约1.6秒和1.7秒且37项任务均通过；`debugGate`约2.3秒且99项任务通过；唯一一次`qualityGate -NoDaemon`约19.2秒、175项任务通过，三变体构建/JVM测试、Lint、ktlint、SDK/ABI/16 KB、Native白名单和启动图标门禁均通过
清理：未新增依赖、权限、域名、设备状态、应用数据或公开截图；检查确认本节点不需要真机和新证据文件。现有P7.5b/P7.5c业务代码、测试、文档和证据保持用户工作区改动，不纳入本节点提交
计划偏差：无
计划调整：后续日常实现先按最高风险等级选择验证；L1视觉反馈不再每次运行完整仪器、双真机和全量文档，L3及本地交付门禁不降低
决策：ADR-062 VERIFIED
风险：无新增产品风险；风险等级不确定时按较高一级，防止用拆小改动规避安全门禁
未执行：真机和仪器运行；本节点只改变本地构建与流程规范，没有应用运行行为，按L0/L3组合以完整构建门禁验收
下一步：继续当前P7.5c，使用新矩阵减少内循环成本；其上传、音频和真实AI链路仍按L3完成既定真机门禁
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-13
任务：P7.5b、P7.5c部分
修改：以PcmWavUploadPreparer把应用私有16 kHz单声道Signed 16-bit Little-endian Raw PCM封装为规范RIFF WAV；新增共享会话/Wi-Fi策略但独立180秒且不自动重试的RehabApi/Repository，严格解析业务错误和固定10.10.16.135:5000/ai-service轨迹MP4；新增RehabViewModel统一示范解锁、5秒自动/手动停止、上传、手工重试、成功/重录/离页/24小时过期清理和可取消任务；替换康复占位，扩展a/o/e/i/u/v顺序门禁、完成/回看/重录、Expanded双栏及Compact纵向；Media3视频保留训练默认静音循环，同时为康复支持有声、控件、非循环、完成/错误回调
验证：WAV头与原PCM字节、multipart字段/MIME/文件名、成功/非2xx/不可信URL、180秒OkHttp配置、示范门禁、5秒录音、成功清理、失败保留/重试、权限拒绝、后台中断和六元音顺序均有JVM测试；华为Android 12参考a视频真实首帧与系统截图通过，Expanded六项双栏目标测试通过；Galaxy Android 16的388dp纵向堆叠与按钮可达性通过。华为完整常规仪器共73项、7项私有测试按设计跳过、0失败；Galaxy康复目标测试通过，但完整套件卡在既有showsPasswordLoginAndTheRestoredRegistrationEntry并达到300秒工具上限，未记为完整通过。qualityGate 175任务通过三变体JVM/构建、Lint、ktlint、SDK/ABI/16 KB、Native白名单和图标门禁
清理：录音和WAV只进入应用私有临时目录；失败只留当前WAV，成功、重新录音、离页和过期均删除；离页现在同时取消自动停止事件触发的上传任务。未新增依赖、权限、域名、后端改动、真实用户数据或生产凭据；诊断截图只在Git忽略evidence/private，三张公开截图不含账号数据
计划偏差：真实参考视频首次设备测试返回404，核对P7.5a证据发现实现漏了/{vowel}/目录且文件名使用了错误历史形态，修正为六个冻结_profile_trajectory_with_audio.mp4并增加URL测试后首帧通过。带合成账号的原生a元音真实测试完成登录、示范和5秒录音并进入单次上传，但外层命令304秒到限后设备instrumentation仍活跃，无法区分服务端长任务、客户端超时收尾或测试watcher问题；该次不作为AI成功或180秒失败态证据
计划调整：P7.5b以已验证的软件链路和P7.5a真实AI契约关闭；P7.5c代码、自适应和常规双机验收可提交，但按ADR-056及原退出条件继续IN_PROGRESS，等待可控非用户发声下的双真机AI回显、180秒失败态和退出取消实测。随后可恢复P7.2c/P7.3c，不用等待已延期的P5外部场景
决策：ADR-054继续IN_PROGRESS，ADR-061保持VERIFIED；六元音固定顺序和部署契约不变
风险：R-018继续IN_PROGRESS；MP3伪WAV、任意HTTP媒体、自动重试和临时文件泄漏的软件风险已缓解，真实AI长等待收尾和双机回显仍需关闭。Galaxy完整回归的既有登录测试挂起另作为未执行事实，不归因于康复通过
未执行：双真机真实非用户发声到AI轨迹成功、原生180秒超时UI和离页取消的服务端实测；P5.4b2延期人工听感/耳机/真实来电/Android 12手机；P7.2c、P7.3c-P7.4和P8
下一步：在可控非用户发声条件下完成P7.5c双真机真实AI与取消/超时验收，或按路线恢复P7.2c并保持P7.5c门禁开放
提交：见包含本记录的本地Git提交
```

```text
日期：2026-07-13
任务：P3.12部分
修改：重新打开P3并新增独立视觉交互节点；删除资讯成功态占据首行的刷新图标，使用Material 3 PullToRefreshBox保留手工刷新；单条资讯在可用高度至少320dp时以弹性图片卡片占满列表视口，多条或极矮窗口继续使用16:9自然滚动列表；首次加载、错误重试、详情、Expanded选择/关闭和后端契约不变
验证：新增契约先在旧实现因“刷新资讯”节点存在而失败，改动后华为MRO-W00上3项全部通过，证明单条滚动范围为0、普通上滑不位移、下拉恰好刷新一次且刷新中不重复、多条仍可滚动；既有资讯/Expanded回归5项通过；quickCheck 37任务和debugGate 99任务通过。真实合成会话在华为Android 12平板2800x1840横屏加载newsID=0，UI层级中刷新节点0个，资讯卡上滑前后边界均为[320,243][2480,1417]，摘要完整避让底部导航；公开截图SHA-256为2B8EEDCAA7C8CE499BA1617EE87CF58E18187380A290D5C33BA08CB4F8FD71D7
清理：未新增依赖、权限、域名、后端或Widget改动；设备测试包已卸载，/sdcard临时层级和截图已删除，窗口恢复物理尺寸、自动旋转恢复为1，主Debug应用仍安装并启动。诊断层级只保存在Git忽略的evidence/private，公开截图不含账号、凭据或资料数据
计划偏差：P3.6既有回归仍点击已删除的刷新图标，按新交互改为列表顶部下拉并继续断言强制刷新次数；首次真实上滑采样期间平板自动旋转，边界变化被判为无效证据，锁定横屏后重新采样并恢复设备设置
计划调整：原计划只修正资讯刷新与无效滚动；用户在节点提交前先指出个人中心、资讯和课程受统一960dp限宽及固定高度影响，并要求课程删除“敬请期待”，随后要求训练和康复也使用完整平板宽度。P3.12扩展为五个顶层页面的同一批视觉修正，重新打开P3及受影响功能事实；既有资讯刷新和320dp阈值证据继续有效，用户确认视觉方向后再统一执行门禁和收口
决策：无新增ADR；这是资讯单页的局部平台交互修正，不推广到课程或其他列表
风险：无新增长期风险；PullToRefreshBox在单条零滚动范围、多条列表和刷新中防重复均已有设备测试
未执行：qualityGate、完整仪器套件和Galaxy真机；本节点为L1单页Compose视觉交互，按ADR-062以debugGate、定向仪器和一台相关平板收口
下一步：删除训练课程目录的“我的课程”和常驻刷新行，改用下拉刷新后覆盖安装到华为平板供用户直接确认
提交：未创建；P3.12继续IN_PROGRESS
```

```text
日期：2026-07-14
任务：P3.13“我的”平板竖向追加反馈
修改：根据华为真机截图确认约818dp竖向窗口因840dp断点误走手机式顶部堆叠布局，资料摘要、功能区和退出按钮的640/720/360dp宽度形成不一致层级且下半屏大面积单侧留白；新增600-839dp且高度至少700dp的平板竖向分支，资料摘要和2×2功能区统一最大760dp宽度，功能卡按窗口高度使用168/200dp稳定高度，整组在内容区居中；840dp以上横向左右仪表盘和短窗口滚动回退保持不变
验证：`ktlintMainSourceSetFormat`和`:app:assembleDebug`成功；Debug APK通过`adb install -r`覆盖安装并启动。华为MRO-W00在1840×2800竖向实机截图确认内容不再堆顶、资料摘要与功能区左右边界一致、卡片和底部导航不重叠；2800×1840横向实机截图确认原左右仪表盘未回归
清理：本轮诊断与复核截图只写入Git忽略的`build/tmp`并在结束前删除；未新增依赖、权限、接口、后端、Widget或资料写操作
计划调整：原P3.13只按通用840dp断点审计；真实设备竖向可用宽度约818dp，证明个人中心需要独立Medium平板结构，按ADR-065改用宽高组合阈值而非方向或设备型号
决策：ADR-065继续IN_PROGRESS；没有新增长期决策
风险：即时双方向实机视觉已通过；按用户要求仍未运行Compose几何、交互回归、`debugGate`或`qualityGate`，P3.12/P3.13不关闭
未执行：自动化测试、候选门禁和公开截图证据
下一步：用户直接检查已安装版本；视觉方向确认后与P3.12/P3.13其余候选验收统一收口
提交：未创建；P3.12与P3.13继续IN_PROGRESS
```

```text
日期：2026-07-14
任务：P3.13部分
修改：按当前应用窗口宽高审计登录、注册/协议、五个一级入口、课程/资讯详情、训练阶段/题目、康复、个人资料与编辑、记录、设置和关于的现有自适应分支；修复登录、空态、关于、训练题目与媒体中先填充后限宽导致横屏最大宽度失效的Modifier顺序；训练目录单课程改为居中最大480dp卡片，多课程、自适应网格和下拉刷新保持不变
验证：`ktlintMainSourceSetFormat`与`:app:assembleDebug`成功；Debug APK通过`adb install -r`覆盖安装并启动到华为MRO-W00。使用1840×2800约818dp竖向窗口和2800×1840约1244dp横向窗口逐一查看训练、康复、课程、资讯和“我的”：标题、内容与底部导航无重叠，康复按方向纵向/双栏切换，课程按3列/4列切换，资讯单卡填充视口，个人中心按顶部摘要/侧栏仪表盘切换，训练单卡在两方向均居中且不横向拉伸
清理：未新增依赖、权限、接口、后端或Widget改动；临时真机截图位于Git忽略目录并在本轮结束前删除，平板恢复1840×2800开发窗口、自动旋转及原会话，Debug应用保持已安装并启动
计划偏差：用户要求所有页面适配，但同时明确优先即时看到效果并去掉测试步骤；本轮以全页面代码审计和五个一级页面双方向实机检查作为开发内循环，不把未逐页进入的详情/编辑页面或未运行的自动化测试记为通过
计划调整：P3.13保持IN_PROGRESS；后续视觉方向确认后再补详情/编辑页逐页真机、自动化几何和候选`debugGate`，再决定是否与P3.12一起收口
决策：新增ADR-065并保持IN_PROGRESS；窗口宽高与Modifier约束顺序作为共享适配规则，不引入设备型号或方向名称分支
风险：共享约束顺序风险已由编译和一级页面实机检查降低；登录、注册、详情、编辑、记录、设置和训练题目的横竖屏交互仍缺本轮逐页真机证据
未执行：按用户要求未运行JVM、Compose仪器、`quickCheck`、`debugGate`或`qualityGate`；未创建公开截图证据
下一步：由用户直接检查已安装版本；积累视觉反馈或确认方向后执行P3.12/P3.13候选门禁和关键二级页面双方向验收
提交：未创建；P3.12与P3.13继续IN_PROGRESS
```

```text
日期：2026-07-13
任务：P3.12追加视觉反馈
修改：提取共享YuanyinTopBar，将五个一级页面及课程详情、资讯详情、学习/评估记录、个人资料、六类资料编辑、头像编辑、设置和关于等所有认证后独立页面统一为状态栏下48dp品牌蓝横条与居中白色标题；二级页保留左侧返回，资讯详情保留右侧帮助，头像保存中仍禁用返回
验证：CenterAlignedTopAppBar生产调用清零；本轮只执行Debug APK构建、覆盖安装和前台启动以提供即时视觉反馈，未运行仪器测试或候选门禁
清理：删除各页面复制的顶部栏配置及不再使用的图标、颜色和Experimental导入；登录页不是业务页面顶部横条，保持现有品牌布局
计划调整：原范围只统一五个一级页面；用户确认后要求所有页面与训练顶部一致，因此扩大到全部认证后独立页面并以共享组件作为单一事实源
决策：扩展尚未关闭的ADR-063；无新增ADR或业务风险
风险：共享顶部栏影响多个页面，候选收口时需覆盖返回、资讯帮助、头像保存禁用和Compact/Expanded几何；当前仅完成编译与即时安装
未执行：仪器测试、真机逐页截图、debugGate和qualityGate；P3.12继续IN_PROGRESS
下一步：用户确认各页面统一外观后，执行P3.12候选门禁及关键页面几何/交互验证
提交：未创建；P3.12继续IN_PROGRESS
```

```text
日期：2026-07-13
任务：P3.12追加视觉反馈
修改：五个一级页面的48dp紧凑标题增加贯穿内容宽度的品牌蓝#03A9F4横条，标题改为白色居中；移除“我的”标题原有侧边距，使五页横条边界一致。系统状态栏、内容区、底部导航和模式标签不变
验证：本轮只执行Debug APK构建、覆盖安装和前台启动以提供即时视觉反馈；未运行仪器测试或候选门禁
清理：复用现有颜色常量，未新增资源、依赖、权限或业务逻辑
计划调整：用户确认蓝色居中文字后进一步要求明确蓝色横条；将透明标题容器改为紧凑蓝底白字，不恢复原模式文案或原较高标题栏
决策：更新尚未关闭的ADR-063；无新增ADR或风险
风险：无新增行为风险；横条仍固定48dp且标题不可点击
未执行：仪器测试、真机几何断言、debugGate和qualityGate；P3.12继续IN_PROGRESS
下一步：用户确认蓝色横条后，统一执行P3.12候选门禁和证据采集
提交：未创建；P3.12继续IN_PROGRESS
```

```text
日期：2026-07-13
任务：P3.12追加视觉反馈
修改：五个一级页面的48dp紧凑标题保持透明背景，文字从左对齐深色改为居中显示，并复用现有业务蓝#03A9F4；页面名称、内容高度、底部导航和“我的”模式标签不变
验证：本轮只执行Debug APK构建、覆盖安装和前台启动以提供即时视觉反馈；未运行仪器测试或候选门禁
清理：复用现有品牌蓝值，未新增依赖、资源、权限或业务逻辑
计划调整：用户在华为平板确认左对齐深色标题后，明确要求蓝色居中；只调整标题表现，不改变P3.12其他范围
决策：更新尚未关闭的ADR-063；无新增ADR或风险
风险：无新增行为风险；标题仍为不可点击语义且保持固定48dp高度
未执行：仪器测试、真机几何断言、debugGate和qualityGate；P3.12继续IN_PROGRESS
下一步：用户确认蓝色居中标题后，统一执行P3.12候选门禁和证据采集
提交：未创建；P3.12继续IN_PROGRESS
```

```text
日期：2026-07-13
任务：P3.12追加视觉反馈
修改：Expanded资讯首次进入继续全宽显示列表；选择资讯后不再渲染左侧已浏览列表，改为全宽资讯详情，顶部关闭按钮恢复全宽列表。Compact详情路由、选择驱动加载、保存ID、错误重试、帮助和后端契约不变
验证：本轮只执行Debug APK构建、覆盖安装和前台启动以提供即时视觉反馈；同步既有Compose契约为详情标题单实例、详情态列表不可见、关闭后可选择另一条资讯，未运行仪器测试
清理：删除Expanded资讯详情态重复的NewsListScreen和46/54分栏权重；未新增依赖、权限、接口、后端或Widget改动
计划调整：ADR-051原先保留选择后的列表-详情双栏；用户在华为平板实机确认左侧列表在阅读详情时没有新增价值，调整为与Expanded训练内容相同的进入式全宽详情
决策：新增ADR-064，取代ADR-051中资讯点击后分栏的部分；课程分栏和Compact资讯流程不变
风险：详情中不能直接点击切换另一条资讯，需要关闭后返回列表再选择；这是用户确认的信息层级取舍
未执行：仪器测试、真机几何断言、debugGate和qualityGate；P3.12、ADR-064及资讯FEATURE保持IN_PROGRESS
下一步：用户在华为平板确认全宽资讯阅读与关闭返回体验后，统一执行P3.12候选门禁和证据采集
提交：未创建；P3.12继续IN_PROGRESS
```

```text
日期：2026-07-13
任务：P3.12追加视觉反馈
修改：根据用户安装确认恢复五个一级页面的当前位置标题，但不恢复原公共蓝色模式栏；在系统状态栏下增加48dp无色块、左对齐的训练/康复/课程/资讯/我的标题，内容区继续使用剩余完整宽高。“儿童模式/老人模式”仍只在“我的”资料摘要显示，二级页面标题和返回不变
验证：本轮只执行Debug APK构建、覆盖安装和前台启动以提供即时视觉反馈；P3.12候选门禁仍统一留到用户确认视觉方向后执行
清理：未新增依赖、权限、后端、Widget、模式切换或重复页面工具栏
计划调整：上一轮按调研结论完全移除一级标题，用户实机确认后认为页面层级缺少顶部锚点；调整为紧凑内容标题，在恢复位置识别的同时避免原蓝色全宽模式栏
决策：更新尚未关闭的ADR-063；ADR-057固定底部导航及ADR-030的child/elder白名单仍有效
风险：标题与底栏标签文案重复，但前者是不可点击的页面层级锚点，后者承担切换；48dp高度控制额外占用
未执行：仪器测试、真机几何断言、debugGate和qualityGate；P3.12及相关FEATURES保持IN_PROGRESS
下一步：用户在华为平板确认标题高度、对齐与五页内容空间后，统一执行P3.12候选门禁和证据采集
提交：未创建；P3.12继续IN_PROGRESS
```

```text
日期：2026-07-13
任务：P3.12追加视觉反馈
修改：删除训练、康复、课程、资讯和“我的”一级页面共用的蓝色模式标题栏，不以页面名替换；底部导航选中态继续表达当前位置，释放的顶部空间直接归内容区。child/elder会话事实不变，在“我的”资料摘要改为“儿童模式/老人模式”显示；课程、资讯、资料编辑等二级页面的上下文标题和返回操作不变
验证：仅执行快速编译与静态差异检查，结果见本轮工作记录；按用户要求优先提供可见效果，未执行仪器、真机截图、debugGate或qualityGate
清理：移除主壳已无用途的TopAppBar依赖引用和蓝色标题常量；未新增依赖、权限、接口、后端、Widget或模式切换入口
计划调整：原预期曾考虑把全局标题替换为当前页面名称；调研与用户确认后发现该方式仍与固定底部导航重复，因此改为一级页无公共标题、模式归属账户资料区
决策：新增ADR-063，取代ADR-030的模式展示位置，不改变模式来源和白名单；ADR-057固定底部导航继续有效
风险：一级页可通过底部选中态识别，二级页仍有上下文导航；模式标签只在资料成功态可见，资料加载或错误态期间不显示
未执行：仪器测试、真机视觉确认、debugGate和qualityGate；P3.12及相关FEATURES保持IN_PROGRESS
下一步：覆盖安装Debug包后由用户直接确认五个一级页面顶部空间和“我的”模式标签，再统一执行P3.12候选门禁与证据采集
提交：未创建；P3.12继续IN_PROGRESS
```

```text
日期：2026-07-14
任务：P3.15训练二级页防误触导航
修改：将五入口底部导航限定在顶层页面；主壳由既有训练课程、阶段和题目状态单一事实源判断层级，进入课程阶段列表或具体训练题目时使用无导航布局，逐级返回训练课程列表后恢复；题目内部上一题、播放、录音、完成等控制保持不变
验证：新增先失败后通过的Compose主壳契约，覆盖课程列表显示、阶段/题目隐藏和逐级返回恢复；华为MRO-W00完成主壳45项、训练页面12项及真实只读课程/题目1项仪器测试，均0失败；`debugGate`99任务、`qualityGate`175任务通过；公开截图`evidence/p3/p3.15-training-stage-no-nav-tablet.png`与`evidence/p3/p3.15-training-question-no-nav-tablet.png`的SHA-256分别为`93BB1FC2A600BD854EDFE5507FC4C365ACE69A1707B70E10152785D0939C20E2`与`55F308C352875082CD6401C88B76FB47F6DF8299EB59A1868E19CE06A3786737`
清理：确认未新增路由副本、依赖、权限、网络、后端或Widget改动；测试凭据继续只存在Git忽略目录且未写入日志或公开证据；验收后卸载测试包并删除设备端本节点临时截图，保留最终Debug应用
计划偏差：原P3.8将底栏固定到所有窗口，实际训练阶段和题目属于专注的二级任务流，继续显示顶层切换会造成误触；按用户真实使用反馈细化适用层级，不改变P7训练业务契约或当前阶段顺序
计划调整：新增P3.15作为已关闭P3的窄范围导航纠偏；P7.3g真实完成副作用核验仍是下一业务任务
决策：新增ADR-075并标记`VERIFIED`，细化ADR-057的适用范围
风险：训练阶段/题目失去直接跨顶层入口能力，这是用户要求的防误触取舍；两级页面均保留明确返回，自动化证明返回课程列表后底栏恢复
未执行：未修改或验证后端写操作；本节点只读取真实课程与题目，没有训练完成副作用
下一步：继续P7.3g真实`recordTraining`副作用核验与精确回滚
提交：见包含本记录的本地Git提交
```
