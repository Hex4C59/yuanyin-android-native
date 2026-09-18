// 当前文件所属的 Kotlin 包，对应应用的主命名空间。
package com.yuanyin.children

// Android Activity 创建或恢复时传递的状态数据类型。
import android.os.Bundle
// ComponentActivity 是兼容 AndroidX 生命周期和现代组件的基础 Activity。
import androidx.activity.ComponentActivity
// 提供 setContent 扩展函数，用于在 Activity 中设置 Jetpack Compose UI。
import androidx.activity.compose.setContent
// 让应用内容绘制到系统状态栏和导航栏区域，实现边到边布局。
import androidx.activity.enableEdgeToEdge
// 提供 ViewModel 委托，在 Activity 生命周期范围内创建并保存 ViewModel。
import androidx.activity.viewModels
// Activity 的生命周期协程作用域，用于启动随 Activity 销毁而取消的协程任务。
import androidx.lifecycle.lifecycleScope
// 登录页面使用的 ViewModel，负责登录状态和登录相关业务逻辑。
import com.yuanyin.children.auth.ui.LoginViewModel
// 将底层录音能力连接到可见生命周期的边界对象。
import com.yuanyin.children.core.audio.VisibleAudioCaptureBoundary
// 将底层播放能力连接到可见生命周期的边界对象。
import com.yuanyin.children.core.audio.VisibleAudioPlaybackBoundary
// 应用的 Compose UI 和导航总入口。
import com.yuanyin.children.ui.YuanyinApp
// 已认证会话使用的 ViewModel，负责登录后的会话生命周期。
import com.yuanyin.children.ui.session.AuthenticatedSessionViewModel

// 应用的主 Activity，也是 AndroidManifest.xml 中声明的桌面启动入口。
// 它主要负责连接 Android 生命周期、ViewModel、音频边界和 Compose UI；
// 具体业务页面和导航由 YuanyinApp 负责。
class MainActivity : ComponentActivity() {
    // 延迟创建录音生命周期边界。
    // lazy 表示只有第一次访问该属性时才创建对象，避免 Activity 初始化阶段提前打开录音相关资源。
    private val audioCaptureBoundary: VisibleAudioCaptureBoundary by lazy {
        VisibleAudioCaptureBoundary(
            // 从 Application 统一的 AppContainer 获取录音实现。
            // 这样 Activity 不直接负责创建底层录音对象，依赖来源保持集中管理。
            audioCapture = (application as YuanyinApplication).appContainer.audioCapture,
            // 使用 Activity 的生命周期协程作用域执行相关异步操作。
            scope = lifecycleScope,
        )
    }

    // 延迟创建播放生命周期边界，结构与录音边界类似。
    private val audioPlaybackBoundary: VisibleAudioPlaybackBoundary by lazy {
        VisibleAudioPlaybackBoundary(
            // 从 Application 的依赖容器获取音频播放实现。
            audioPlayback = (application as YuanyinApplication).appContainer.audioPlayback,
            // 将播放相关协程绑定到当前 Activity 生命周期。
            scope = lifecycleScope,
        )
    }

    // 获取 Activity 范围内的登录 ViewModel。
    // viewModels 委托会在首次使用时创建 ViewModel，并在 Activity 重建时尽量保留它。
    internal val loginViewModel: LoginViewModel by viewModels {
        // 将 Application 转换为项目自定义的 Application 类型，以访问统一依赖容器。
        (application as YuanyinApplication).appContainer.let { container ->
            // 使用登录仓库和记住的凭据存储创建登录 ViewModel。
            // let 只是把 appContainer 临时命名为 container，便于后续调用和阅读。
            LoginViewModel.factory(container.authRepository, container.rememberedCredentialsStorage)
        }
    }

    // 获取 Activity 范围内的已认证会话 ViewModel。
    // 该 ViewModel 管理登录成功后的会话状态和会话资源。
    internal val authenticatedSessionViewModel: AuthenticatedSessionViewModel by viewModels {
        // 将完整的 AppContainer 交给工厂，由工厂组装会话所需的依赖。
        AuthenticatedSessionViewModel.factory((application as YuanyinApplication).appContainer)
    }

    // Activity 创建时由 Android 系统调用。
    // 这是该 Activity 完成初始化并加载 Compose 界面的主要入口。
    override fun onCreate(savedInstanceState: Bundle?) {
        // 先执行父类初始化，确保 ComponentActivity 的生命周期和内部状态正确建立。
        super.onCreate(savedInstanceState)

        // 将录音边界注册到 Activity 生命周期。
        // 边界对象可以据此感知 Activity 的可见、暂停和销毁状态，正确管理录音资源。
        lifecycle.addObserver(audioCaptureBoundary)
        // 将播放边界注册到 Activity 生命周期，按生命周期管理播放资源。
        lifecycle.addObserver(audioPlaybackBoundary)

        // 启用边到边显示，让 Compose 内容可以适配系统栏区域。
        enableEdgeToEdge()

        // 设置 Activity 的 Compose 内容。
        // setContent 中的 UI 会随状态变化重新组合；Activity 本身不直接绘制具体业务页面。
        setContent {
            // 启动缘音应用的 Compose UI 和导航入口。
            YuanyinApp(
                // 把登录 ViewModel 传给 UI，用于观察和触发登录状态变化。
                loginViewModel = loginViewModel,
                // 把已认证会话 ViewModel 传给 UI，用于显示登录后的应用内容。
                sessionViewModel = authenticatedSessionViewModel,
                // 从统一依赖容器传入视频播放器工厂，UI 不直接创建播放器或访问 SDK。
                mediaVideoPlayerFactory =
                    (application as YuanyinApplication).appContainer.mediaVideoPlayerFactory,
                // 将退出登录操作传给 UI；UI 触发后调用当前 Activity 的 requestLogout 方法。
                onLogout = ::requestLogout,
            )
        }
    }

    // 处理用户主动退出登录。
    // 退出顺序由会话 ViewModel 和登录 ViewModel 分别负责各自的状态与资源清理。
    internal fun requestLogout() {
        // 结束已认证会话，清理会话相关资源并更新登录后的状态。
        authenticatedSessionViewModel.endSession()
        // 清除登录状态以及登录 ViewModel 管理的相关数据。
        loginViewModel.logout()
    }
}
