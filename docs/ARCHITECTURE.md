# 项目架构说明

本文用于快速理解当前仓库的静态结构、运行时对象关系、典型业务数据流和网络链路。项目范围与长期约束以[项目基线](PROJECT.md)为准；当前任务、风险状态和关闭条件分别以[当前任务](tasks/current.md)与[风险台账](RISKS.md)为准。本文不记录进度状态。

## 架构定位

当前项目是一个 Kotlin + Jetpack Compose 原生 Android 客户端，采用：

- 单一 Gradle `:app` 模块；
- Single Activity + Navigation Compose；
- 按业务功能分包，功能内部使用 `model`、`data`、`ui` 分层；
- MVVM、不可变 UI state、`StateFlow` 与单向数据流；
- Repository 隔离 UI 状态与 Retrofit DTO、网络错误和响应校验；
- `AppContainer` 手写依赖注入和对象装配；
- 应用级基础设施作用域与认证用户会话作用域；
- Kotlin 接口隔离 Android 音频、Media3、文件和 JNI/C++ 实现。

准确地说，它是一个 **Feature-oriented package architecture + layered MVVM/UDF + Repository + manual DI**。它吸收了 Clean Architecture 的依赖边界思想，但当前不是严格的多模块 Clean Architecture，也没有为所有简单操作强制增加 Use Case 层。

## 1. 项目总体架构

```mermaid
flowchart TB
    Backend["现有 Java 后端<br/>HTTPS /lansys/"]

    subgraph Android["Android 客户端：单一 :app 模块"]
        Manifest["AndroidManifest"]
        Application["YuanyinApplication"]
        Container["AppContainer<br/>手写依赖注入 / Composition Root"]
        Activity["MainActivity<br/>单 Activity"]

        subgraph RootUI["应用外壳"]
            App["YuanyinApp"]
            SessionCoordinator["AuthenticatedSessionViewModel"]
            Nav["AuthenticatedApp + NavHost"]
            Shell["YuanyinMainShell<br/>五个顶层入口"]
        end

        subgraph Features["业务功能包"]
            Auth["auth"]
            Training["training"]
            Evaluation["evaluation"]
            Rehab["rehab"]
            Course["course"]
            News["news"]
            Profile["profile"]
            History["history"]
            Settings["settings"]
        end

        subgraph FeaturePattern["典型功能内部结构"]
            Screens["Compose Screens"]
            VM["ViewModel + StateFlow"]
            Repository["Repository 接口与实现"]
            Api["Retrofit API + DTO"]
            Model["领域 / UI Model"]
        end

        subgraph Core["共享基础设施 core"]
            Network["core.network<br/>OkHttp / Retrofit / API factory"]
            Session["core.session<br/>会话清理与任务取消"]
            Audio["core.audio<br/>录音 / 播放 / 文件"]
            Analysis["core.audio.analysis<br/>音高 / PLP / 语音分析"]
            Media["core.media<br/>Media3 视频 / 离线舌体WebView"]
            Native["JNI + C/C++"]
        end
    end

    Manifest --> Application
    Manifest --> Activity
    Application --> Container
    Activity --> App
    Activity --> SessionCoordinator
    App --> Nav
    Nav --> Shell
    Nav --> Features

    Container --> Network
    Container --> Session
    Container --> Audio
    Container --> Analysis
    Container --> Media
    Container --> Repository

    Screens --> VM
    VM --> Repository
    Repository --> Api
    Repository --> Model
    Api --> Network
    Network --> Backend

    VM --> Audio
    VM --> Analysis
    Analysis --> Native
    Screens --> Media
```

### 1.1 物理结构

`settings.gradle.kts` 当前只包含 `:app`。`auth`、`course`、`training` 和 `core` 等是同一 Android 模块内的 Kotlin 包，不是独立 Gradle 模块。因此当前属于“单模块、包级模块化”的结构：

```text
yuanyin-android-native
└── :app
    └── com.yuanyin.children
        ├── auth
        ├── course
        ├── evaluation
        ├── history
        ├── news
        ├── profile
        ├── rehab
        ├── settings
        ├── training
        ├── core
        └── ui
```

当前策略是先在单模块内稳定真实依赖边界；只有出现明确复用、编译隔离或并行开发需求时，才考虑拆分 Gradle 模块。

### 1.2 典型功能结构

普通业务功能通常按以下形式组织：

```text
feature/
├── model/
│   └── 业务模型
├── data/
│   ├── XxxApi.kt
│   └── XxxRepository.kt
└── ui/
    ├── XxxViewModel.kt
    └── XxxScreens.kt
```

各层主要职责：

- `Screens`：根据 UI state 渲染 Compose 页面，将用户操作转换成回调；
- `ViewModel`：持有不可变 UI state、编排异步任务、处理页面事件；
- `Repository`：数据访问单一入口，负责超时、错误分类、响应校验和模型映射；
- `Api`：定义 Retrofit 端点及网络 DTO；
- `model`：定义功能使用的领域或展示模型；
- `core`：提供网络、会话、音频、媒体、文件和 Native 等共享基础设施。

简单功能通常直接使用 `ViewModel → Repository`。只有复杂或跨数据源流程才应引入 Use Case 或策略，避免产生只做一层转发的空壳类。

## 2. 运行时架构

### 2.1 启动与页面装配

```mermaid
flowchart LR
    Manifest["AndroidManifest.xml"]
    Application["YuanyinApplication"]
    Container["AppContainer"]
    Activity["MainActivity"]
    Root["YuanyinApp"]
    Authenticated["AuthenticatedApp"]
    NavHost["NavHost"]
    Screen["业务 Screen"]

    Manifest --> Application
    Application --> Container
    Manifest --> Activity
    Activity --> Root
    Root --> Authenticated
    Authenticated --> NavHost
    NavHost --> Screen
```

启动链职责如下：

1. `AndroidManifest.xml` 声明 `YuanyinApplication` 和启动入口 `MainActivity`；
2. `YuanyinApplication` 延迟创建应用级 `AppContainer`，并为 Coil 提供使用认证 HTTP 客户端的 `ImageLoader`；
3. `MainActivity` 创建登录与认证会话 ViewModel，注册录音和播放的可见生命周期边界，并调用 `setContent`；
4. `YuanyinApp` 根据登录状态和会话状态选择登录页、加载页、清理失败页或认证后的应用；
5. `AuthenticatedApp` 建立 `NavHost`，连接各功能 ViewModel、UI state、页面事件和类型化路由；
6. `YuanyinMainShell` 提供训练、康复、课程、资讯和“我的”五个顶层入口。

### 2.2 根状态分支

```mermaid
stateDiagram-v2
    [*] --> Restoring
    Restoring --> Unauthenticated: 无有效会话
    Restoring --> PreparingSession: 恢复出用户身份
    Unauthenticated --> PreparingSession: 登录成功
    PreparingSession --> Authenticated: 用户会话资源就绪
    PreparingSession --> CleanupFailed: 清理失败或超时
    Authenticated --> Closing: 登出、会话过期或用户变化
    Closing --> Unauthenticated: 清理完成且无目标用户
    Closing --> PreparingSession: 清理完成且有新目标用户
    Closing --> CleanupFailed: 清理失败或超时
    CleanupFailed --> Closing: 用户重试
```

根 UI 不把“已经登录”直接等同于“业务页面可以显示”。只有登录身份与 `AuthenticatedSessionState.Active` 中的用户一致时，认证后的功能页面才会出现。

### 2.3 两级生命周期作用域

```mermaid
flowchart TB
    subgraph AppScope["应用 / 进程作用域"]
        Application["YuanyinApplication"]
        Container["AppContainer"]
        Network["OkHttp / Retrofit / SessionManager"]
        Infrastructure["Audio / Analysis / Media 基础设施"]
        Repositories["Feature Repositories"]
    end

    subgraph ActivityScope["Activity 作用域"]
        LoginVM["LoginViewModel"]
        SessionVM["AuthenticatedSessionViewModel"]
    end

    subgraph UserScope["认证用户会话作用域"]
        Store["独立 ViewModelStore"]
        FeatureVMs["Training / Evaluation / Course / News<br/>Profile / History / Rehab / Settings ViewModels"]
    end

    Application --> Container
    Container --> Network
    Container --> Infrastructure
    Container --> Repositories
    LoginVM --> Repositories
    SessionVM --> Store
    Store --> FeatureVMs
    Repositories --> FeatureVMs
    Infrastructure --> FeatureVMs
```

`AppContainer` 中的网络、Repository、音频和媒体实现属于应用级依赖。认证后的功能 ViewModel 不直接长期挂在 Activity 的默认 `ViewModelStore` 中，而是由 `AuthenticatedSessionViewModel` 为当前用户创建独立 `ViewModelStore`。

用户登出、会话过期或身份变化时，关闭流程按顺序执行：

1. 将会话标记为关闭中，阻止旧状态继续作为活动会话使用；
2. 取消所有 `SessionScopedViewModel` 的协程任务；
3. 停止活动录音和播放；
4. 等待任务结束并清理临时文件、分析与媒体资源；
5. 清空旧用户的 `ViewModelStore`；
6. 清理成功后返回未认证状态，或为目标用户建立全新的会话；
7. 清理失败或超过 15 秒时进入可重试的失败状态，不直接建立新会话。

## 3. 典型业务数据流

### 3.1 读取型业务流程

以下以课程列表为例，其他普通读取型功能使用相似链路：

```mermaid
sequenceDiagram
    actor User as 用户
    participant Screen as CourseScreens
    participant VM as CourseViewModel
    participant Repo as CourseRepository
    participant API as CourseApi
    participant Network as Retrofit / OkHttp
    participant Server as Java 后端

    User->>Screen: 进入课程页面
    Screen->>VM: loadCourses(userId, userMode)
    VM->>VM: 更新为 Loading 状态
    VM->>Repo: getCourses(userId, userMode)
    Repo->>API: getCourses(...)
    API->>Network: POST course/getCourses
    Network->>Server: HTTPS 请求 + JSESSIONID
    Server-->>Network: JSON 响应
    Network-->>API: CourseListResponse DTO
    API-->>Repo: DTO
    Repo->>Repo: 校验业务字段、媒体 URL 并映射模型
    Repo-->>VM: CourseListResult
    VM->>VM: 映射为 CourseListUiState
    VM-->>Screen: StateFlow 发出新状态
    Screen-->>User: Compose 重组并显示结果
```

完整单向数据流为：

```mermaid
flowchart LR
    Event["用户事件"] --> Screen["Compose Screen"]
    Screen --> VM["ViewModel"]
    VM --> Repo["Repository"]
    Repo --> Source["Remote / Local / Audio / Native 数据源"]
    Source --> Result["类型化 Result"]
    Result --> State["不可变 UI State"]
    State --> Flow["StateFlow"]
    Flow --> Screen
```

关键边界：

- Compose 不直接调用 HTTP、文件系统、Android 音频 API 或 JNI；
- ViewModel 不处理 Retrofit DTO；
- Repository 不把未校验的服务端响应直接交给 UI；
- Repository 将离线、超时、HTTP、非法响应和意外错误映射为明确结果；
- ViewModel 再把数据层结果转换为页面可展示的 UI state；
- UI 只渲染状态，并通过事件回调驱动下一次状态变化。

### 3.2 写入型业务流程

涉及免费领取、资料更新、训练完成、评估提交或康复上传时，仍沿用同一方向，但增加提交单飞、取消和成功后刷新：

```mermaid
sequenceDiagram
    actor User as 用户
    participant Screen as Compose Screen
    participant VM as Feature ViewModel
    participant Repo as Repository
    participant Server as Java 后端

    User->>Screen: 确认提交
    Screen->>VM: submit(...)
    VM->>VM: 拒绝重复提交并设置 Submitting
    VM->>Repo: 执行业务写入
    Repo->>Server: HTTPS 请求
    Server-->>Repo: 业务响应
    Repo-->>VM: 类型化写入结果
    alt 成功
        VM->>VM: 更新成功状态并刷新相关数据
        VM-->>Screen: 发出新 UI state
    else 失败或取消
        VM->>VM: 映射错误或恢复可重试状态
        VM-->>Screen: 发出失败 UI state
    end
```

训练、评估和康复还可能在 ViewModel 与 Repository 之间使用 `AudioCapture`、`AudioPlayback`、`VoiceAnalyzer`、`PlpExtractor`、`AudioFileStore` 和 `WavUploadPreparer`。这些能力通过 Kotlin 接口暴露，Android 与 JNI/C++ 实现位于接口之后。

康复完整舌体视图使用`TongueMotionPanel`与`core.media.TongueMotionWebView`显示APK内置的PSD/TPS绘制组件。`RehabViewModel`将内联轨迹结果与原生音频播放时间传入视图；WebView负责画面，录音、声音、会话和上传仍由原生层管理。组件不加载内部调试站点，不接收登录凭据，也不开放网络或原生JavaScript桥；数据与临时文件契约见[康复规范](topics/evaluation-rehab.md#康复)。

## 4. 网络架构

```mermaid
flowchart LR
    VM["Feature ViewModel"]
    Repo["Feature Repository"]
    Api["Retrofit API"]
    Retrofit["Retrofit + Kotlin Serialization"]

    subgraph Client["统一 OkHttpClient"]
        Wifi["WifiOnlyInterceptor"]
        Cookie["SessionManager / CookieJar"]
        Expiry["SessionExpiryInterceptor"]
        Logging["SafeNetworkLoggingInterceptor"]
        Timeout["连接 / 读取 / 写入超时"]
    end

    Backend["https://emotionannotation.siat.ac.cn/lansys/"]

    VM --> Repo
    Repo --> Api
    Api --> Retrofit
    Retrofit --> Wifi
    Wifi --> Cookie
    Cookie --> Expiry
    Expiry --> Logging
    Logging --> Timeout
    Timeout --> Backend
```

### 4.1 网络对象装配

`AppContainer` 先创建 `SessionManager`，再创建 `NetworkModule`，并使用它提供的 Retrofit 工厂创建各业务 API，随后注入对应 Repository。`NetworkModule` 负责：

- 配置严格的 Kotlin Serialization `Json`；
- 创建统一 `OkHttpClient`；
- 接收组合根注入的 `CookieJar`（生产装配传入 `SessionManager`）；
- 安装组合根注入的 Wi-Fi-only 网络策略、会话过期拦截器，以及内置脱敏日志拦截器；
- 配置连接、读取和写入超时；
- 创建 Retrofit，并通过 `createApi` 工厂按需创建 Retrofit API；
- 为康复长耗时请求派生独立的 180 秒客户端与 Retrofit，并通过 `createRehabApi` 创建 API。

各功能 Repository 通过对应 API 发起请求，并在 Repository 层增加操作级超时、响应校验和业务结果映射。

### 4.2 会话与 Cookie

现有 Java 后端继续使用 `HttpSession/JSESSIONID`。客户端不使用自行拼接的 Bearer Token，而是：

1. `SessionManager` 接收并持久化批准来源下的会话 Cookie；
2. OkHttp 后续请求通过 CookieJar 自动附带有效会话；
3. `SessionExpiryInterceptor` 识别会话过期响应并通知认证状态；
4. 根层开始串行会话关闭和资源清理；
5. 清理完成后返回登录页面，避免后台任务继续使用失效或前一用户会话。

### 4.3 网络安全边界

客户端网络边界包括：

- API 基地址必须精确为 `https://emotionannotation.siat.ac.cn/lansys/`；
- 不允许客户端保留内网 HTTP 地址例外；
- 不关闭系统 TLS 证书校验；
- 动态内部媒体 URL 需要经过批准域名和路径校验；
- 网络日志通过 `SafeNetworkLoggingInterceptor` 脱敏；
- Wi-Fi-only 设置由网络策略拦截器统一执行；
- 网络、业务、非法响应、超时和取消保持可区分语义；
- UI 不持有具体 OkHttpClient，也不自行创建 Retrofit。

### 4.4 依赖方向约束

`core.network` 不导入任何业务功能包，只提供通用 HTTP 客户端、Retrofit 配置与 API 工厂。具体业务 API 由应用组合根 `AppContainer` 创建后注入对应 Repository，依赖方向为：

```text
AppContainer（组合根） → feature.data.XxxApi / core.network
feature.data.XxxRepository → feature.data.XxxApi
feature.data.XxxApi → core.network 提供的 Retrofit / API factory
```

`CoreNetworkDependencyBoundaryTest` 扫描 `core/network` 主源码，发现任何业务功能包引用即失败。该约束的验证记录见[风险台账 R-026](RISKS.md#r-026)。

## 5. 音频与 Native 调用边界

虽然本文重点是总体和网络架构，但训练、评估与康复的数据流还依赖以下专用链路：

```mermaid
flowchart TB
    Feature["Training / Evaluation / Rehab ViewModel"]
    Contracts["Kotlin 接口<br/>AudioCapture / AudioPlayback<br/>VoiceAnalyzer / PlpExtractor"]
    AndroidImpl["Android 实现<br/>AudioRecord / Media3 / 文件与 WAV"]
    JNI["JniVoiceAnalysisBindings"]
    Native["C/C++ 算法<br/>Praat 衍生代码 / PLP"]

    Feature --> Contracts
    Contracts --> AndroidImpl
    AndroidImpl --> JNI
    JNI --> Native
```

业务 ViewModel 依赖 Kotlin 契约，不直接依赖 `AudioRecord`、Media3 实现或 JNI 函数。JNI 保持窄接口，且不依赖 Activity、ViewModel 或 Compose。具体约束见[音频与 Native](topics/audio-native.md)。

## 6. 当前架构边界与演进方向

当前架构主干保持为：

```text
Compose UI
    ↓
ViewModel + UI State
    ↓
Use Case / Strategy（只在复杂流程使用）
    ↓
Repository
    ↓
Remote / Local / Audio / Native Gateway
```

已知演进重点包括：

- 根 `AuthenticatedApp` 仍集中收集和转发过多功能状态与事件，应逐步建立功能 Route；
- `TrainingViewModel` 与 `TrainingRepository` 的导航、音频、算法和提交职责仍需按真实边界拆分；
- 共享 `UserMode` 仍由认证功能包拥有，并混合领域值、API 值和显示文字；
- 媒体构造已向 `core.media` 下沉，但仍需完成生命周期回归。

上述项目不在本文复制状态；当前事实、缓解措施和关闭条件见[风险台账](RISKS.md)中的相关条目。

## 7. 阅读入口

建议按以下顺序结合源码阅读：

1. `app/src/main/AndroidManifest.xml`
2. `YuanyinApplication.kt`
3. `MainActivity.kt`
4. `core/AppContainer.kt`
5. `ui/YuanyinApp.kt`
6. `ui/session/AuthenticatedSessionViewModel.kt`
7. 选择一个普通业务切片，例如 `course/model → data → ui`
8. `core/network/NetworkModule.kt` 与认证会话实现
9. 最后阅读 `training`、`evaluation`、`rehab` 和 `core/audio`

相关主题文档：

- [项目基线](PROJECT.md)
- [UI 与导航](topics/ui-navigation.md)
- [认证与会话](topics/auth-session.md)
- [网络与上传](topics/network-upload.md)
- [音频与 Native](topics/audio-native.md)
- [训练](topics/training.md)
- [评估与康复](topics/evaluation-rehab.md)
