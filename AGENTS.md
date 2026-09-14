# 缘音原生Android迁移AI入口

## 不可绕过的边界

- 原生仓库：`D:\Users\hex4c59\Projects\Python\yuanyin-android-native`；当前Widget：`D:\Users\hex4c59\Projects\Python\frontend\widget`；历史备份只用于考证。除用户明确要求，不修改Widget。
- 只重写Kotlin/Jetpack Compose Android客户端，复用Java后端；不新建或重写后端。客户端只使用`https://emotionannotation.siat.ac.cn/lansys/`；内网IP只是部署/旧数据事实。
- 当前只交付本地APK。正式包名`com.yuanyin.children`，Debug加`.debug`；不增加商店、真实短信、微信、真实支付、推送及相关SDK、权限、密钥或配置。
- 当前版本控制只允许本地Git提交。存在远程或跟踪配置不代表获准push、建仓库、PR或平台CI；必须有用户明确授权。
- 不提交或输出真实账号、手机号、令牌、录音、资料、生产密钥或私有证据。普通内部测试使用合成数据，凭据只进Git忽略的`evidence/private/`。实名、付费、正式供应商/商店账号、法律接受或生产凭据先获明确授权。
- 不关闭证书或校验、不吞异常、不硬编码成功、不复制旧Secret。未知风险按较高等级处理。
- Gradle构建中的Google Maven仓库（包括Android Gradle Plugin和AndroidX）必须使用国内镜像`https://maven.aliyun.com/repository/google`，不得直连`dl.google.com`或`maven.google.com`；`pluginManagement`与`dependencyResolutionManagement`均适用。只替换Google Maven来源，不得因此关闭、放宽或自动改写`gradle/verification-metadata.xml`中的依赖校验。

## 按需加载

实现前先读[文档任务路由](docs/README.md)，按任务选择最小读取集，不再固定全文读取PROJECT/ROADMAP/PROGRESS。链接不自动递归展开；`docs/archive/`默认不读。

停止扩展上下文前必须明确：任务编号或当前反馈批次、目标、事实来源、允许/禁止路径、当前生效契约、依赖/阻塞、验收与验证方式，并确认无影响任务的未解决冲突。缺口或冲突时再升级到决策、风险、原始证据、Widget或真实响应。

事实优先级按问题类型判断：用户批准的当前产品要求约束目标；部署接口以权威契约、服务端实现和真实响应交叉验证；安全与权限不能被旧行为降低；设备在线状态以本次显式探针为准。运行事实不能扩大操作权限。

## 强制工作流

1. 修改前说明任务、范围、验收、验证和停止条件；多个独立单元使用任务清单。
2. 一次实现一个纵向切片。高风险先建立契约/样本；计划偏差先记录证据并按事实所有权更新任务、路线、决策或风险。
3. 按[QUALITY.md](docs/QUALITY.md)的最高风险等级验证；具体命令见[开发流程](docs/guides/development-loop.md)。
4. 修改会打包进Android应用的源码、资源或构建配置时，当轮必须构建Debug APK，以显式ADB串号安装并启动到本次对应设备；多设备不得静默选择。只改文档或独立文档工具不构建、不安装。
5. 节点验收前清理本节点废弃且无引用的内容；不删除用户改动或仍具审计价值的证据。
6. 节点事实只更新其唯一所有者，禁止复制状态流水。验证、清理、敏感检查通过后立即提交本地`main`；提交失败不得标记完成。
7. 完成报告列实际结果、修改文件、验证、未执行项、风险/决策变化、下一步及提交哈希。

## 技术硬边界

- UI/Data分层、单一事实来源、单向数据流；UI不直接调用HTTP、文件、SDK或JNI，JNI不依赖UI。
- 按应用窗口尺寸适配手机、平板、旋转与多窗口，不按设备型号/固定分辨率写布局。
- Native库覆盖批准ABI并通过16KB页检查；旧未验证`.so`不得进入APK。语音算法须通过旧Loader黄金样本，能运行不代表等价。
- 权限、会话、上传、网络安全、音频/Native、构建依赖与交付为高风险，不得拆小伪装成视觉任务。
- 状态只使用`NOT_STARTED`、`IN_PROGRESS`、`BLOCKED`、`VERIFIED`；日期使用`YYYY-MM-DD`。
