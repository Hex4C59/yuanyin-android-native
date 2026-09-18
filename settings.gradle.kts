// 配置 Gradle 插件的解析方式和下载仓库。
// 这里的插件包括 Android Gradle Plugin、Kotlin 插件等，
// 它们会在项目构建开始阶段被解析和加载。
pluginManagement {
    repositories {
        // Google Maven 仓库的国内镜像。
        // Android Gradle Plugin、AndroidX 相关插件等通常从这里获取。
        // 项目要求使用该镜像，而不是直连 Google Maven 官方地址。
        maven("https://maven.aliyun.com/repository/google") {
            // 为仓库设置一个可读的名称，便于日志和配置中识别。
            name = "AliyunGoogle"
        }

        // Maven Central 公共仓库，提供大量 Java/Kotlin 开源插件和库。
        mavenCentral()

        // Gradle 官方插件门户，提供通过 plugins {} 声明的许多插件。
        gradlePluginPortal()
    }
}

// 统一配置项目普通依赖的解析方式和下载仓库。
// 普通依赖包括 AndroidX、Jetpack Compose、OkHttp 等运行时库；
// 插件仓库和普通依赖仓库是两套独立配置，因此这里需要再次声明镜像。
dependencyResolutionManagement {
    // 禁止子模块（例如 app）自行声明 repositories {}。
    // 所有模块都必须使用本文件下面统一配置的仓库，避免仓库来源不一致。
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)

    repositories {
        maven("https://maven.aliyun.com/repository/google") {
            name = "AliyunGoogle"
        }

        mavenCentral()
    }
}

// 设置 Gradle 根项目的名称。
// 这是 Gradle 项目名称，不是应用在手机桌面上显示的名称；
// 应用显示名称通常由 Android 资源文件中的 app_name 决定。
rootProject.name = "yuanyin-android-native"

// 将 app 目录声明为当前项目的子模块。
// :app 是该模块在 Gradle 中的路径，应用源码、资源和模块级构建配置通常位于这里。
include(":app")
