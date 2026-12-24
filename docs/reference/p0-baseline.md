# P0 基线与契约证据

最后核验：2026-07-12。本文集中保存 P0.2-P0.7 的可复现证据。包含真实账号状态的截图只保存在被Git忽略的 `evidence/private/`，公开文档不记录手机号、密码、令牌、录音或私钥。

## 状态摘要

| 任务 | 状态 | 结论 |
|---|---|---|
| P0.1 文档与治理 | VERIFIED | 入口、状态表、Git仓库和维护规则已建立 |
| P0.2 Widget清点 | VERIFIED | 页面、脚本、动态模板、模块、权限和导航快照可复现 |
| P0.3 后端契约 | VERIFIED | 57个接口已快照；内网Java后端与真实客户端调用可用 |
| P0.4 真机基线 | VERIFIED | 真机现有账号登录和五个主入口均已采集，敏感证据不入Git |
| P0.5 旧音频参考 | VERIFIED | 单一归档样本和两套旧模块结果可重复；完整黄金矩阵移至P6.5 |
| P0.6 Android与ABI | VERIFIED | 最低Android 12/API 31，本地交付包含arm64-v8a；旧签名事实已固定 |
| P0.7 客户端安全边界 | VERIFIED | 新客户端不复制旧Secret，优先复用Java后端 |

P0 阶段总体状态为 `VERIFIED`，可以进入P1创建原生Android工程。

## P0.2 Widget清单

事实源：`D:\Projects\Applications\Yuanyin-Web\frontend\widget`，Git提交 `6caca2894b7574f4847e8fa9ace987efcd4beb9b`，工作区核验时无未提交修改。

关键文件哈希：

| 文件 | SHA-256 |
|---|---|
| `config.xml` | `5546f7ccaef25eb6689533ac67bb669720d2193e7e2dfd390458311c8e7aea44` |
| `.yonstudio/.project` | `5aafee7c4187430a71be790205a73a2ad1ef304f2a0522e0a9254950a4a266e1` |
| `index.html` | `b97378dfddce655861445e958c42fd465b5547b14aa47e243d4ac08dd9e4d49` |

Widget事实：

- 类型：APICloud/YonStudio `mx-app`。
- 应用ID：`A1872262178519646211`。
- 包名：`com.yuanyin.children`。
- 启动入口：`index.html`。
- HTML页面：120个；JavaScript文件：27个；包含 `api.ajax` 的文件：64个。
- 页面领域：认证7、课程7、评估32、引导5、个人中心26、主壳6、训练37。
- 字面导航引用：78个；完整路径见 `evidence/p0/widget-inventory.json`。

动态训练模板共11个：`Auditory_discrimination`、`Auditory_identification`、`Breath_training`、`Duration_training`、`NewBreathOne_training`、`NewBreathTwo_training`、`Pitch_control`、`Pronounce_training`、`Syllable_pronunciation`、`Tone_training`、`Word_learning`。

动态评估模板共9个：`Clear_Eval`、`Duration_Eval`、`Eval_Current_Result`、`Eval_Result`、`Fluency_Eval`、`Pitch_Eval`、`Quality_Eval_down`、`Quality_Eval_up`、`Sound_Eval`。

训练和评估入口直接拼接 `./templates/{stageEnName}/win.html`。服务端返回未知 `stageEnName` 时旧客户端会尝试打开不存在路径，原生迁移必须改为显式注册表。

源码中引用19个模块名，其中4个仅出现在注释中。活动模块为：`ajpush`、`audioRecorder`、`audioStreamer`、`dialogBox`、`fs`、`hcopyCustom`、`imageCrop`、`libdetecttone`、`mam`、`NVTabBar`、`qiniuUpfile`、`smsVerification`、`UIActionSelector`、`wxPayPlus`、`wxPlus`。注释引用为：`downloadManager`、`ipAddress`、`phoneInfo`、`UIBarChart`。

`config.xml`声明11项高权限或广泛能力：读电话状态、拨号、短信、相机、录音、位置、文件系统、网络、开机启动、硬件和通讯录。原生客户端不得照搬，必须按 `QUALITY.md` 最小化。

复现命令：

```powershell
.\tools\p0\New-WidgetInventory.ps1
```

快照：`evidence/p0/widget-inventory.json`，SHA-256 `22cff9074d5ddf0e5e66e22c8e14c00e9cb49a845494c378454259d3b9018589`。

## P0.3 后端契约

远程权威文档：`docs/api-reference.md`，SHA-256 `61a93b517a019a132dca11cf84cf24b6fa003baeaf42acb268dc4be361033fe6`，文档标注更新时间 `2026-05-18`。

快照包含57个唯一的 HTTP 方法和路径。统一上下文为 `/lansys`；认证使用 `HttpSession` 和 `JSESSIONID` Cookie；未登录和越权分别应返回401和403；主要业务响应使用 `result=success/fail`，支付回调为XML，AI接口为透传JSON。

复现命令：

```powershell
.\tools\p0\New-BackendContractSnapshot.ps1
```

快照：`evidence/p0/backend-contract.json`，SHA-256 `3d16bb42e980a940ab9af4949dbc8bced10ab9be56f58492bdd28f5fff683a09`。

测试环境核验：

- Widget源码默认基准地址为 `http://10.10.16.135:5000`，业务接口拼接 `/lansys/...`。
- `aimsl@10.10.16.135` 是SSH管理登录，不是客户端URL。
- `http://10.10.16.135:5000/lansys/actuator/health` 经Nginx返回HTTP 200和 `status=UP`。
- `http://10.10.16.135:8080/lansys/actuator/health` 直连Java服务也返回HTTP 200和 `status=UP`。
- 真机保存账号登录成功并加载课程、资讯和个人数据，证明真实客户端到内网Java后端链路可用。
- 已停用的公网域名不作为原生客户端迁移依赖。

快照不含远程文档中的示例账号、手机号、密码、Cookie或生产数据。

## P0.4 旧客户端基线

设备：华为 `MRO-W00`，Android 12/API 31，ARM64，2800x1840。安装包信息：版本码17，版本名 `00.00.17`，`minSdk=19`，`targetSdk=30`，APK大小17,274,996字节。

签名证书公开指纹：

- SHA-256：`1f1a1cae711f59d9b7ecaf4d2af0edbd9b33ca9dd90837006a687c4b1d0084de`
- 证书主题：`CN=www.ctbri.com, OU=test, O=test, L=Beijing, ST=Beijing, C=zh`

在真实平板执行5次 `am start -W -S`：WaitTime分别为336、337、296、302、305 ms，平均315.2 ms。APICloud启动器报告 `LaunchState=UNKNOWN`，这些数据只作为旧包同设备基线，不能与Android原生冷启动指标直接等同。

启动后内存：TOTAL PSS 80,479 KB，TOTAL RSS 241,372 KB。隔离的API 35 x86_64平板模拟器冷启动为832 ms，TOTAL PSS 71,599 KB，TOTAL RSS 242,196 KB，但页面持续白屏。

2026-07-12经用户明确授权，使用真机保存账号完成登录并依次验证训练、康复、课程、资讯和我的五个主入口。五个入口均成功加载；康复页展示六元音与录音入口，课程/资讯加载服务端内容，个人页加载账号资料。

私有证据目录：`evidence/private/p0-2026-07-12/`，由 `.gitignore` 排除。公开证据只记录哈希：

| 流程 | 文件 | SHA-256 |
|---|---|---|
| 登录页 | `01-login.png` | `0eb47291f740293482f4f0ad5f34f911d482d1d0452b29d9c76584d9fd9b08b6` |
| 登录后训练首页 | `02-after-login.png` | `4aafd63b2bbce3b0b7cf5867b5b0129e7c732884279307b023c546d530437f1a` |
| 康复 | `03-rehab.png` | `35c2d4cf3591dc41d5360fa1b5ebb3fe6edb4e8316c0e5503475f5817ac116f7` |
| 课程 | `04-course.png` | `d10363ff2cfeb5c8e3997f235a6586824a0bb34ca174fc01224ed7551bc36d5f` |
| 资讯 | `05-news.png` | `a219ec54e48e8a60ecbd3b31987f3e9c5bd9e5a6eee73012c80f4feae9cd5b4a` |
| 我的 | `06-profile.png` | `cb91a4d57475f45c4e88567b191786aaffecdbd2c4743ed73fbfb3728adf9dcf` |
| 返回训练 | `07-training.png` | `4aafd63b2bbce3b0b7cf5867b5b0129e7c732884279307b023c546d530437f1a` |

该设备系统镜像不提供 `screenrecord`，因此P0采用私有截图、启动时间和内存数据作为验收证据。遍历五个入口后的TOTAL PSS为301,090 KB、TOTAL RSS为490,860 KB，作为旧Web运行时长流程内存参考，不作为原生实现目标值。

旧客户端对应的云编译APK位于当前Widget的 `.build/cloud/downloads/yuanyin-loader-20260711-142149-4be9552-8b9ea892f562.apk`，大小与上述真机包一致，SHA-256为 `4860AEF28E02C36D331B48D1C867AC927B647EABE6DF32B9F8AA5F85FC4D1209`。直接读取APK内 `assets/uzmap/module.json` 得到19个实际打包模块：`qiniuUpfile`、`UIActionSelector`、`imageCrop`、`audioStreamer`、`aliPayPlus`、`dialogBox`、`smsVerification`、`wxPayPlus`、`mam`、`ajpush`、`ajpusheas`、`wxPlus`、`NVTabBar`、`MNPopups`、`mediaCollector`、`fs`、`libdetecttone`、`hcopyCustom`、`audioRecorder`。

APK的arm64-v8a和armeabi目录各含 `libhello-jni.so`、`libjcore420.so`、`libmp3lame.so`、`libmyJNI.so`、`libsec.so`，分别对应PLP、极光推送/安全组件、旧录音MP3转换和语音检测等能力。实际源码调用与替换结论见 `docs/FEATURES.md`：仅被打包或由模块伴生、但当前源码无调用的模块不自动成为迁移需求；短信、微信、支付、推送和在线升级继续按既定范围排除。

## P0.5 语音黄金样本

现有固定输入：归档 `libdetecttone/assets/test.pcm`，262,400字节，SHA-256 `42f7e78e24db42c9e15a4a548564de8cba3fc9c51574327c17291b74e83f6578`。旧Java包装器按16 kHz、单声道、16位PCM处理，先按16位样本交换字节序，再封装WAV。

`tools/p0/LegacyAudioProbe.java` 使用归档 `classes.jar` 和ARM64 `.so` 直接复现旧包装器调用。Android 12真机连续两次结果一致：

| 输出 | 结果 |
|---|---|
| 静音检测 | `1` |
| 音高 | `135.14011716294561` |
| 音长 | `7.55` |
| 音强 | `84.90095880533617` |
| 声调 | `1` |
| WAV SHA-256 | `5df387fb5f1fcb907a6e5e88da33f04c96b5cb87dcec8754f184b7cbad149e16` |
| PLP字节数 | `23366` |
| PLP SHA-256 | `e815f6bc6cccffcaee48e784a88897098c9cd77310d99d657e5dec5f27127dee` |

归档二进制哈希与文档一致：`libmyJNI.so` 为 `3ff9c663445ff7dedc435fc8f907f8a6d80bdcaa8062d082b8c4e0e46ba59e88`，`libhello-jni.so` 为 `e6824cb1d93bd6690d4f1e6bc57be8a703416b20ac2189ccd6efae1c041a05b0`。

复现命令：

```powershell
.\tools\p0\Invoke-LegacyAudioProbe.ps1 -Serial 3KQYD25913200387
```

本证据是旧模块直连探针，不是APICloud JS回调层的完整Loader证据。它足以固定P0参考输入、包装器转换、旧二进制和结果格式；静音、环境噪声、低/正常/高音高、短/正常/长音、不同音强、四声、六元音和损坏文件矩阵在P6.5迁移算法前补齐，缺失时不得声明算法等价。

## P0.6 Android、ABI、渠道与签名

- 产品最低版本：Android 12/API 31，即按2026年向前约5年的Android版本范围。
- 本地交付ABI：必须包含 `arm64-v8a`；x86_64只用于模拟器和开发验证。
- 已有真机：华为 `MRO-W00`平板，Android 12/API 31、ARM64。
- 当前真机和平板模拟器足以启动P1；手机/平板完整本地验收矩阵在P1自适应壳和P8交付门禁中补齐。
- 当前不进行Google Play、国内商店或企业渠道发布。

签名核验覆盖当前Widget、原生仓库和指定历史备份目录，按 `.jks/.keystore/.p12/.pfx/.pem/.key/.cer/.crt/.der` 精确搜索均未找到私钥或证书容器。已安装APK只能提供公开签名证书，不能恢复私钥。

正式 `applicationId` 继续沿用 `com.yuanyin.children`，Debug使用 `com.yuanyin.children.debug` 与旧客户端并存。当前不发布且不要求覆盖升级；若未来需要同包名覆盖旧客户端，仍必须找回与上述证书匹配的私钥，否则Android会拒绝安装。

Android 12/API 31依据：[Android 12 SDK设置](https://developer.android.com/about/versions/12/setup-sdk)。目标API和渠道要求属于易变化事实，在P1和发布前重新核对。

## P0.7 密钥与上传凭证

当前Widget的 `config.xml` 被Git跟踪，历史提交也包含第三方凭据配置。已确认暴露类别包括对象存储访问密钥、短信供应商Secret和微信相关Secret；本文不复制其值。

远程后端搜索只发现七牛数据迁移到本地媒体的脚本，没有客户端可调用的短期上传token端点。以下外部动作尚未完成：

1. 在对应供应商控制台吊销并轮换已暴露凭据。
2. 后端实现短期、最小权限上传凭证，或统一改为后端接收上传。
3. 更新旧客户端或停止依赖旧客户端直传，验证泄露凭据已失效。
4. 用供应商审计日志检查是否存在异常调用。

短信、微信、支付和推送已移出当前范围，不需要配置或轮换这些能力的正式账号。原生客户端不得复制任何旧Secret；训练上传仍需在P7接入前确认现有Java后端可用的安全路径，或另行获得后端短期token能力。

## 后续门禁

P0已为原生客户端开工提供足够事实。以下事项保留在真正使用它们的阶段：

1. P1：创建工程，固定内网Java后端地址和仅限该IP的明文网络例外，验证手机/平板自适应壳。
2. P2-P4：按57接口契约迁移登录、会话、只读业务和资料写操作，不重写后端。
3. P5-P6：补齐完整语音黄金矩阵，重建/替换旧原生库并证明算法等价。
4. P8：完成正式包名、Debug并存、本地APK构建、安装和当前范围回归；不做渠道发布、推送和支付。
