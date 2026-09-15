# 架构风险整改清单

本文记录2026-09-14项目结构审查发现的架构风险，供后续逐项整改使用。

风险状态及关闭条件的唯一事实源是[`docs/RISKS.md`](docs/RISKS.md)。本文不复制可变状态；每项的“当前状态”链接到权威台账。状态只使用`NOT_STARTED`、`IN_PROGRESS`、`BLOCKED`、`VERIFIED`。

## 建议顺序

1. R-023：先建立会话生命周期边界，消除退出登录后的录音、上传和跨用户状态风险。
2. R-027：隔离UI中的网络和播放器基础设施，明确媒体资源所有权。
3. R-024：按功能拆分根导航协调器，降低后续整改的改动扩散。
4. R-025：拆分训练编排职责，避免新增模板继续放大单类复杂度。
5. R-026：纠正`core.network`的依赖方向，并增加边界检查。
6. R-028：迁移共享用户模式模型，清理跨功能的认证包依赖。

单一`:app`模块目前不是风险，不以创建空壳Gradle模块作为上述风险的关闭条件。应先在现有模块内稳定包边界，只在出现真实复用或并行构建边界时再拆模块。

## R-023 会话结束未终止功能状态与后台工作

- 优先级：高。
- 当前状态：[查看权威状态与关闭条件](docs/RISKS.md#r-023)。
- 整改前证据：`MainActivity`曾以Activity生命周期持有全部功能ViewModel；退出登录只更新认证状态。训练、评估和康复的离页清理挂在主壳目的地变化上，认证界面直接退出组合时不会触发该路径。
- 影响：退出或会话过期后，录音、播放、上传、分析任务可能继续；重新登录可能看到前一用户的内存状态。
- 当前边界：`AuthenticatedSessionViewModel`串行拥有独立会话`ViewModelStore`，全部功能ViewModel实现`SessionScopedViewModel`；登出、会话过期和用户ID变化共用15秒关闭流程，失败时阻止后续会话并提供重试。
- 主要位置：`MainActivity.kt`、`ui/YuanyinApp.kt`、`ui/session/AuthenticatedSessionViewModel.kt`、`core/session/SessionResourceCleaner.kt`、`auth/ui/LoginViewModel.kt`。
- 验收证据：会话协调、资源清理及四类可控挂起任务由JVM测试覆盖；华为Android 12平板完成录音、播放、真实上传期间登出和child到elder切换。公开脱敏摘要见[`evidence/r023/session-lifecycle-verification.json`](evidence/r023/session-lifecycle-verification.json)。

## R-024 根UI承担过多功能协调

- 优先级：中高。
- 当前状态：[查看权威状态与关闭条件](docs/RISKS.md#r-024)。
- 事实证据：`AuthenticatedApp`集中收集约20个状态流并协调跨功能刷新；`YuanyinMainShell`和`DestinationScreen`分别具有约92和98个参数。
- 影响：任一功能状态或交互变化都会修改根导航；编译影响、回归范围和测试装配持续扩大。
- 主要位置：`ui/YuanyinApp.kt:225`、`ui/YuanyinApp.kt:283`、`ui/YuanyinApp.kt:566`、`ui/YuanyinApp.kt:858`。
- 整改方向：建立`TrainingRoute`、`CourseRoute`、`ProfileRoute`等功能入口，各入口收集本功能状态并绑定事件；根层只保留会话、顶层导航和必要的显式跨功能事件。
- 验收：根层不再传递全量功能状态和回调；状态使用生命周期感知方式收集；现有导航、旋转恢复和跨功能刷新行为由测试覆盖。

## R-025 训练ViewModel与Repository职责过宽

- 优先级：中高。
- 当前状态：[查看权威状态与关闭条件](docs/RISKS.md#r-025)。
- 事实证据：`TrainingViewModel`同时负责目录导航、播放队列、录音、文件生命周期、语音分析、模板分派和完成提交；`TrainingRepository`按模板暴露大量完成方法。
- 影响：新增或修改训练模板会同时冲击状态机、音频处理、数据提交和测试，局部改动难以隔离。
- 主要位置：`training/ui/TrainingViewModel.kt:132`、`training/ui/TrainingViewModel.kt:969`、`training/data/TrainingRepository.kt:43`。
- 整改方向：按真实职责提取录音执行、语音分析和训练完成用例或策略；Repository聚焦数据访问并保留类型化契约，避免以弱类型通用接口掩盖模板差异。
- 验收：核心训练导航不依赖具体音频算法实现；各训练执行策略可独立测试；现有11类模板、取消语义、上传和清理行为保持一致。

## R-026 核心网络层反向依赖业务功能

- 优先级：中。
- 当前状态：[查看权威状态与关闭条件](docs/RISKS.md#r-026)。
- 事实证据：`core.network.NetworkModule`直接导入并创建认证、课程、评估、历史、资讯、档案、康复和训练API。
- 影响：每增加或调整业务API都必须修改核心网络层，通用基础设施无法独立演进或复用。
- 主要位置：`core/network/NetworkModule.kt:3`、`core/network/NetworkModule.kt:70`、`core/AppContainer.kt:63`。
- 整改方向：核心网络层只提供配置后的HTTP客户端、Retrofit或API工厂；具体API在功能数据层或应用组合根中创建。将应用组合根放入明确的`app`/`di`边界。
- 验收：`core.network`不再导入任何功能包；会话、日志、网络策略和康复超时保持原行为；自动化边界测试阻止依赖方向回退。

## R-027 UI层直接持有网络与媒体基础设施

- 优先级：中高。
- 当前状态：[查看权威状态与关闭条件](docs/RISKS.md#r-027)。
- 整改前证据：`InternalMediaVideo`曾通过CompositionLocal取得具体`OkHttpClient`，在Composable附近添加Range兼容拦截器并直接创建ExoPlayer和媒体数据源。
- 影响：UI与OkHttp、Media3及后端代理兼容逻辑耦合，难以替换、隔离测试，也违反项目定义的UI依赖边界。
- 当前边界：认证媒体客户端、路径级Range兼容、Media3数据源和ExoPlayer构造已下沉到`core.media`；组合根注入`MediaVideoPlayerFactory`，UI只注册展示回调并管理播放器生命周期。
- 主要位置：`core/media/MediaVideoPlayerFactory.kt`、`core/media/RehabReferenceRangeInterceptor.kt`、`ui/InternalMediaVideo.kt`、`core/AppContainer.kt`。
- 已验证：UI包不再依赖OkHttp；Range兼容有独立策略与MockWebServer测试；六文件完成、seek/重播、全屏和控制栏在Galaxy S23通过。证据见[`evidence/r021/range-compatibility-verification.json`](evidence/r021/range-compatibility-verification.json)。
- 剩余验收：补齐视频错误、离页释放、旋转和后台行为回归后，才能将R-027标记为`VERIFIED`。

## R-028 共享用户模式由认证功能包拥有

- 优先级：中低。
- 当前状态：[查看权威状态与关闭条件](docs/RISKS.md#r-028)。
- 事实证据：课程、训练、评估和档案等功能都依赖`auth.model.UserMode`；该枚举同时包含领域值、API序列化值和显示文字。
- 影响：非认证功能被迫依赖认证包；接口格式和UI文案变化都会修改共享领域类型。
- 主要位置：`auth/model/UserMode.kt:3`以及课程、训练、评估Repository对它的导入。
- 整改方向：将稳定的用户模式概念迁入共享model边界；API值在数据层映射，显示文字由资源或UI映射提供。
- 验收：业务功能不再导入`auth.model`；API双值白名单、会话恢复、模式显示和模式切换现有行为均由测试覆盖。

## 每项处理流程

1. 开始前在`docs/RISKS.md`把对应状态改为`IN_PROGRESS`，并明确本次纵向切片和验证等级。
2. 先补会暴露当前风险的失败测试，再做最小职责调整；不要把多个风险合并成一次大重构。
3. 按`docs/QUALITY.md`和`docs/guides/development-loop.md`执行与改动最高风险匹配的验证。
4. 只有关闭条件全部满足并保留证据后，才把权威状态更新为`VERIFIED`；外部依赖确实阻止继续时使用`BLOCKED`。
