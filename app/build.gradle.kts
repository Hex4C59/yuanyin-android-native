// 导入 Gradle 组件标识类型，用于后面的运行时依赖许可证清单校验。
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
// 导入 Sync 任务类型，用于把许可证文件同步到构建生成目录。
import org.gradle.api.tasks.Sync
// 导入 Kotlin 编译器的 JVM 目标配置类型。
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
// 导入 URI，用于解析并校验后端 API 地址。
import java.net.URI

// 启用 app 模块需要的 Gradle 插件。
// 根项目只声明插件版本；这里才把插件真正应用到 Android 应用模块。
plugins {
    // Android 应用插件：提供 Android 编译、资源处理、测试和 APK 打包能力。
    alias(libs.plugins.android.application)
    // Kotlin Android 插件：让本模块能够编译 Kotlin Android 源码。
    alias(libs.plugins.kotlin.android)
    // Kotlin Compose 插件：为 Jetpack Compose 配置 Kotlin 编译器支持。
    alias(libs.plugins.kotlin.compose)
    // Kotlin Serialization 插件：支持 Kotlinx Serialization 的序列化和反序列化。
    alias(libs.plugins.kotlin.serialization)
    // ktlint 插件：检查 Kotlin 源码的格式和编码风格。
    alias(libs.plugins.quality.ktlint)
}

// 客户端唯一允许使用的后端 API 基础地址。
// 地址必须使用 HTTPS，并指向已经批准的公网入口。
val defaultApiBaseUrl = "https://emotionannotation.siat.ac.cn/lansys/"

// 读取 Gradle 属性 YUANYIN_API_BASE_URL；没有传入时使用上面的默认地址。
// 该属性允许构建命令显式提供配置，但下面的校验会限制它不能偏离批准地址。
val apiBaseUrl =
    providers
        .gradleProperty("YUANYIN_API_BASE_URL")
        .orElse(defaultApiBaseUrl)
        .get()

// 把 API 地址解析为 URI，便于分别检查协议、主机、端口、路径和附加参数。
val parsedApiBaseUrl = URI(apiBaseUrl)

// 许可证文件将被复制到这个构建生成目录，随后作为 Android assets 打包进 APK。
val generatedLicenseAssets = layout.buildDirectory.dir("generated/license-assets")

// 注册一个同步任务，把项目许可证和第三方许可证材料整理到统一目录。
val generateLicenseAssets by tasks.registering(Sync::class) {
    // 将根目录 LICENSE 复制到 APK assets/licenses/ 目录。
    from(rootProject.file("LICENSE")) {
        into("licenses")
    }
    // 将根目录 NOTICE 复制到 APK assets/licenses/ 目录。
    from(rootProject.file("NOTICE")) {
        into("licenses")
    }
    // 将第三方声明文件复制到 APK assets/licenses/ 目录。
    from(rootProject.file("THIRD_PARTY_NOTICES.md")) {
        into("licenses")
    }
    // 将 licenses 目录中的详细第三方材料复制到子目录，避免与上面的文件混淆。
    from(rootProject.file("licenses")) {
        into("licenses/third_party")
    }
    // 指定同步任务的最终输出目录。
    into(generatedLicenseAssets)
}

// 构建开始时严格校验 API 地址。
// 这样可以防止误用内网 IP、HTTP 明文地址、其他域名、端口或额外查询参数。
require(
    parsedApiBaseUrl.scheme == "https" &&
        parsedApiBaseUrl.host == "emotionannotation.siat.ac.cn" &&
        parsedApiBaseUrl.port == -1 &&
        parsedApiBaseUrl.path == "/lansys/" &&
        parsedApiBaseUrl.query == null &&
        parsedApiBaseUrl.fragment == null,
) {
    "YUANYIN_API_BASE_URL must be exactly $defaultApiBaseUrl."
}

// Android 应用模块的主要构建配置。
android {
    // Kotlin/Java 源码和 Android 资源使用的命名空间。
    namespace = "com.yuanyin.children"
    // 编译时使用的 Android SDK API 级别。
    compileSdk = 36
    // 固定使用的 Android NDK 版本，确保 C++ Native 构建可重复。
    ndkVersion = "28.2.13676358"

    // 所有构建变体共用的默认 Android 配置。
    defaultConfig {
        // 正式应用 ID；Debug 和 Staging 会在此基础上追加后缀。
        applicationId = "com.yuanyin.children"
        // 应用支持的最低 Android API 级别。
        minSdk = 31
        // 应用针对并经过适配的 Android API 级别。
        targetSdk = 36
        // 用于系统和应用升级判断的内部版本号。
        versionCode = 1
        // 面向用户显示的版本名称。
        versionName = "0.1.0"

        // 将已校验的 API 地址编译为 BuildConfig.API_BASE_URL，供 Kotlin 代码读取。
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        // Android 仪器测试使用的测试运行器。
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // 配置 Native 库的目标 ABI。
        ndk {
            // 默认只构建正式支持的 arm64-v8a；其他 ABI 会在具体变体中按需追加。
            abiFilters += "arm64-v8a"
        }

        // 配置 CMake 编译参数。
        externalNativeBuild {
            cmake {
                // 指定 C++ 标准为 C++17。
                cppFlags += "-std=c++17"
            }
        }
    }

    // Android 构建类型配置。
    buildTypes {
        // Debug 用于开发和测试，与正式包共存。
        getByName("debug") {
            // 给 Debug 包名追加 .debug，避免覆盖正式包或旧客户端。
            applicationIdSuffix = ".debug"
            // 给 Debug 版本名称追加后缀，便于识别安装包。
            versionNameSuffix = "-debug"
            ndk {
                // Debug 额外支持 x86_64，便于在 Android 模拟器中进行开发验证。
                abiFilters += "x86_64"
            }
        }

        // Staging 是受控测试变体，继承 Debug 的大部分配置。
        create("staging") {
            // 从 Debug 复制构建配置作为初始值。
            initWith(getByName("debug"))
            // 使用独立的测试包名，避免与 Debug 和正式包冲突。
            applicationIdSuffix = ".test"
            // 使用独立的测试版本名称后缀。
            versionNameSuffix = "-staging"
            // 当缺少 Staging 专用资源或配置时回退到 Debug。
            matchingFallbacks += "debug"
        }

        // Release 是正式构建变体。
        getByName("release") {
            // 当前暂不启用代码和资源压缩，保持本地构建可审计。
            isMinifyEnabled = false
        }
    }

    // 启用需要的 Android 构建功能。
    buildFeatures {
        // 允许生成并使用 BuildConfig.API_BASE_URL 等 BuildConfig 字段。
        buildConfig = true
        // 启用 Jetpack Compose 编译支持。
        compose = true
    }

    // 将生成的许可证目录加入 main 源集的 assets 输入。
    sourceSets {
        getByName("main").assets.srcDir(generatedLicenseAssets)
    }

    // 配置本模块的 CMake Native 构建。
    externalNativeBuild {
        cmake {
            // CMakeLists.txt 的位置，负责定义 C++ 源文件和 Native 库。
            path = file("src/main/cpp/CMakeLists.txt")
            // 固定 CMake 版本，保证 Native 构建环境一致。
            version = "3.22.1"
        }
    }

    // Java 源码的编译版本和生成字节码版本均使用 Java 17。
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // 配置 APK 打包时的资源处理规则。
    packaging {
        // 排除重复的 Apache 2.0 和 LGPL 2.1 元数据，避免依赖合并时产生冲突。
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    // Android Lint 静态检查配置。
    lint {
        // 发现错误时让构建失败。
        abortOnError = true
        // 同时检查依赖库相关问题。
        checkDependencies = true
        // 这些检查项属于当前项目有意忽略的版本或兼容性提示。
        disable +=
            setOf(
                "AndroidGradlePluginVersion",
                "ChromeOsAbiSupport",
                "GradleDependency",
                "NewerVersionAvailable",
            )
        // 生成 HTML 格式报告。
        htmlReport = true
        // 同时输出文本格式报告。
        textReport = true
        // 将警告也作为错误处理，避免质量问题被忽略。
        warningsAsErrors = true
    }
}

// Kotlin 编译器配置。
kotlin {
    compilerOptions {
        // Kotlin 生成与 Java 17 兼容的 JVM 字节码。
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

// ktlint 代码格式检查配置。
ktlint {
    // 按 Android 项目的规则检查 Kotlin 代码。
    android.set(true)
    // 格式检查失败时构建失败，不允许忽略问题。
    ignoreFailures.set(false)
    // 将检查结果输出到当前终端。
    outputToConsole.set(true)
}

// 在 app 模块的预构建阶段自动生成并同步许可证 assets。
tasks.named("preBuild") {
    dependsOn(generateLicenseAssets)
}

// 注册运行时许可证清单校验任务。
tasks.register("verifyRuntimeLicenseInventory") {
    group = "verification"
    description = "Rejects unreviewed changes to the complete Release runtime component inventory."

    // 清单记录 Release 运行时应包含的所有三段式组件坐标。
    val inventory = rootProject.layout.projectDirectory.file("licenses/runtime-components.txt")
    inputs.file(inventory)

    doLast {
        // 读取清单，去除空行和 # 开头的注释，并排序去重。
        val expected =
            inventory.asFile
                .readLines()
                .map(String::trim)
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .toSortedSet()

        // 读取 Gradle 实际解析出的 Release 运行时依赖组件，并转换成 group:module:version。
        val actual =
            configurations
                .getByName("releaseRuntimeClasspath")
                .incoming
                .resolutionResult
                .allComponents
                .mapNotNull { component ->
                    // 只检查外部模块组件；项目自身组件没有 group/module/version 坐标，跳过。
                    val id = component.id as? ModuleComponentIdentifier ?: return@mapNotNull null
                    "${id.group}:${id.module}:${id.version}"
                }.toSortedSet()

        // 清单中没有但实际解析到的组件，说明清单遗漏了依赖。
        val missing = actual - expected
        // 清单中存在但实际没有解析到的组件，说明清单包含过时条目。
        val stale = expected - actual
        check(missing.isEmpty() && stale.isEmpty()) {
            buildString {
                appendLine("Release runtime license inventory is stale.")
                if (missing.isNotEmpty()) appendLine("Missing: ${missing.joinToString(", ")}")
                if (stale.isNotEmpty()) appendLine("Stale: ${stale.joinToString(", ")}")
                appendLine("Resolved inventory:")
                actual.forEach(::appendLine)
            }
        }
        // 清单与实际依赖完全一致时输出验证成功信息。
        logger.lifecycle("VERIFIED Release runtime license inventory: ${actual.size} components")
    }
}

// 声明 app 模块的编译期、运行时和测试依赖。
dependencies {
    // Compose BOM 统一管理 Compose 各组件的兼容版本，不直接提供运行时功能。
    implementation(platform(libs.androidx.compose.bom))
    // Activity 与 Compose 的集成支持。
    implementation(libs.androidx.activity.compose)
    // Material 3 UI 组件。
    implementation(libs.androidx.compose.material3)
    // Compose 核心 UI 能力。
    implementation(libs.androidx.compose.ui)
    // Compose 预览功能支持。
    implementation(libs.androidx.compose.ui.tooling.preview)
    // AndroidX Core Kotlin 扩展。
    implementation(libs.androidx.core.ktx)
    // Lifecycle 运行时支持。
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // ViewModel 与 Kotlin 的集成支持。
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    // Material 图标扩展集合。
    implementation(libs.androidx.material.icons.extended)
    // Material 3 自适应导航套件。
    implementation(libs.androidx.material3.navigation.suite)
    // Media3 数据库模块。
    implementation(libs.androidx.media3.database)
    // Media3 使用 OkHttp 的数据源模块。
    implementation(libs.androidx.media3.datasource.okhttp)
    // Media3 ExoPlayer 播放器核心。
    implementation(libs.androidx.media3.exoplayer)
    // Media3 播放器 UI 控件。
    implementation(libs.androidx.media3.ui)
    // Navigation Compose 导航支持。
    implementation(libs.androidx.navigation.compose)
    // Coil Compose 图片加载支持。
    implementation(libs.coil.compose)
    // Coil 通过 OkHttp 加载网络图片。
    implementation(libs.coil.network.okhttp)
    // Android 平台上的 Kotlin 协程。
    implementation(libs.jvm.kotlinx.coroutines.android)
    // Kotlinx Serialization JSON 支持。
    implementation(libs.jvm.kotlinx.serialization.json)
    // OkHttp 网络客户端。
    implementation(libs.jvm.okhttp)
    // Retrofit 类型安全 HTTP 客户端。
    implementation(libs.jvm.retrofit)
    // Retrofit 与 Kotlinx Serialization 的转换支持。
    implementation(libs.jvm.retrofit.kotlinx.serialization)

    // 仅 Debug 构建使用的 Compose UI 调试工具。
    debugImplementation(libs.androidx.compose.ui.tooling)
    // 为 Debug 仪器测试提供 Compose 测试 Manifest。
    debugImplementation(libs.androidx.test.ui.manifest)
    // Android 测试使用与主代码一致的 Compose BOM。
    androidTestImplementation(platform(libs.androidx.compose.bom))
    // Espresso 核心测试库。
    androidTestImplementation(libs.androidx.test.espresso.core)
    // AndroidX JUnit 扩展。
    androidTestImplementation(libs.androidx.test.ext.junit)
    // Android 仪器测试运行器。
    androidTestImplementation(libs.androidx.test.runner)
    // AndroidX JUnit4 UI 测试支持。
    androidTestImplementation(libs.androidx.test.ui.junit4)
    // JVM 单元测试的 JUnit4。
    testImplementation(libs.junit4)
    // 协程单元测试工具。
    testImplementation(libs.jvm.kotlinx.coroutines.test)
    // 用于测试 HTTP 请求和响应的 MockWebServer。
    testImplementation(libs.jvm.test.mockwebserver)
}
