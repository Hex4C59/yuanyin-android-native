// 根项目的构建配置文件。
// 这里主要声明全局可用的 Gradle 插件，并注册跨模块使用的构建、检查和交付任务。
// 具体 Android 应用模块的 SDK、依赖和变体配置位于 app/build.gradle.kts。
plugins {
    // Android 应用插件：让 app 模块具备编译、测试和打包 Android 应用的能力。
    // apply false 表示根项目只声明插件版本，不在根项目本身应用该插件；
    // 子模块可以在自己的 build.gradle.kts 中按需启用它。
    alias(libs.plugins.android.application) apply false

    // Kotlin Android 插件：为 Android 模块提供 Kotlin 编译支持。
    // 同样只在根项目统一声明，暂不应用到根项目。
    alias(libs.plugins.kotlin.android) apply false

    // Kotlin Compose 插件：为使用 Jetpack Compose 的模块配置编译器支持。
    alias(libs.plugins.kotlin.compose) apply false

    // Kotlin Serialization 插件：支持使用 Kotlinx Serialization 进行对象序列化和反序列化。
    alias(libs.plugins.kotlin.serialization) apply false

    // ktlint 质量检查插件：检查 Kotlin 代码格式和编码风格。
    alias(libs.plugins.quality.ktlint) apply false
}

// 注册快速检查任务。
// 该任务用于日常开发中的快速反馈，只检查 Debug Kotlin、Debug 单元测试和 Kotlin 格式。
tasks.register("quickCheck") {
    // 将任务归入 verification 分组，便于通过 Gradle 任务列表按类别查找。
    group = "verification"
    description = "Runs the fast Debug-only development feedback loop."

    // dependsOn 表示执行 quickCheck 前必须先执行这些任务。
    // Gradle 会根据任务依赖关系自动安排执行顺序，并复用未发生变化的任务结果。
    dependsOn(
        ":app:compileDebugKotlin",
        ":app:testDebugUnitTest",
        ":app:ktlintCheck",
    )
}

// 注册 Debug 候选版本的检查门禁。
// 它比 quickCheck 更完整，会额外生成应用 APK、Android 测试 APK 并运行 Debug lint。
tasks.register("debugGate") {
    group = "verification"
    description = "Builds and statically verifies a Debug feature candidate without running devices."
    dependsOn(
        // 先执行快速编译、单元测试和格式检查。
        "quickCheck",
        // 构建可安装的 Debug APK。
        ":app:assembleDebug",
        // 构建 Android 仪器测试所需的测试 APK，但本任务本身不连接设备运行测试。
        ":app:assembleDebugAndroidTest",
        // 执行 Android Lint 静态检查。
        ":app:lintDebug",
    )
}

// 注册完整质量门禁任务。
// 该任务用于候选版本或节点收口，覆盖兼容性、敏感信息、许可、图标、Native 库、Lint 和格式检查。
tasks.register("qualityGate") {
    group = "verification"
    description = "Runs repeatable builds, tests, static checks, and distribution audits."
    dependsOn(
        // 检查包名、SDK、ABI 和 APK 对齐等 Android 兼容性要求。
        "verifyAndroidCompatibility",
        // 检查客户端源码、构建配置和 APK 中是否包含禁止的 SDK 或长期凭据。
        "verifyClientSecrets",
        // 检查源码来源、许可证清单和 APK 中的许可证材料。
        "verifyDistributionLicenses",
        // 检查启动图标的来源文件、Manifest 约定和打包后的字节内容。
        "verifyLauncherIcons",
        // 检查 Native 库集合、架构、动态依赖以及 ELF 段对齐情况。
        "verifyNativeLibraries",
        // 对所有应用变体执行 Android Lint。
        ":app:lint",
        // 检查 Kotlin 代码格式。
        ":app:ktlintCheck",
    )
}

// 注册发行许可证检查任务。
// Exec 表示该 Gradle 任务会启动外部命令；这里调用 PowerShell 审计脚本。
tasks.register<Exec>("verifyDistributionLicenses") {
    group = "verification"
    description = "Verifies source provenance, license inventories, and license material in every APK."
    dependsOn(
        // 先构建和测试所有本地批准变体，并检查运行时许可证清单。
        "verifyLocal",
        ":app:verifyRuntimeLicenseInventory",
    )
    commandLine(
        // 使用 PowerShell 执行许可证审计脚本。
        "powershell",
        "-NoProfile",
        "-ExecutionPolicy",
        "Bypass",
        "-File",
        layout.projectDirectory.file("tools/android/Test-DistributionLicenses.ps1").asFile.absolutePath,
    )
}

// 注册本地交付打包任务。
// 该任务生成包含 Debug APK、对应 Git 源码、许可证材料和校验和的本地交付包。
tasks.register<Exec>("packageLocalDelivery") {
    group = "distribution"
    description = "Packages a Debug APK with its exact Git source, license material, and checksums."

    // 打包前必须先通过完整质量门禁，避免把未验证的 APK 作为交付物。
    dependsOn("qualityGate")
    commandLine(
        // 调用本地交付包生成脚本。
        "powershell",
        "-NoProfile",
        "-ExecutionPolicy",
        "Bypass",
        "-File",
        layout.projectDirectory.file("tools/release/New-LocalDelivery.ps1").asFile.absolutePath,
        // 指定要打包的应用变体为 Debug。
        "-Variant",
        "debug",
    )
}

// 注册客户端敏感信息检查任务。
// 该任务防止旧供应商 SDK、长期凭据或其他禁止内容进入客户端源码和 APK。
tasks.register<Exec>("verifyClientSecrets") {
    group = "verification"
    description = "Rejects legacy provider SDKs and long-lived credentials in client sources and APKs."
    dependsOn("verifyLocal")
    commandLine(
        "powershell",
        "-NoProfile",
        "-ExecutionPolicy",
        "Bypass",
        "-File",
        layout.projectDirectory.file("tools/android/Test-ClientSecrets.ps1").asFile.absolutePath,
    )
}

// 注册启动图标检查任务。
// 它验证已批准的自适应启动图标资源、Manifest 契约以及最终 APK 中的图标内容是否符合要求。
tasks.register<Exec>("verifyLauncherIcons") {
    group = "verification"
    description = "Verifies the approved adaptive launcher icon sources, manifest contract, and packaged APK resources."
    dependsOn("verifyLocal")
    commandLine(
        "powershell",
        "-NoProfile",
        "-ExecutionPolicy",
        "Bypass",
        "-File",
        layout.projectDirectory.file("tools/android/Test-LauncherIcons.ps1").asFile.absolutePath,
    )
}

// 注册 Native 库检查任务。
// 该任务审计 APK 中完整的 .so 集合、目标架构、动态依赖和 ELF 16 KB 对齐要求。
tasks.register<Exec>("verifyNativeLibraries") {
    group = "verification"
    description = "Audits the complete native-library set, architecture, dependencies, and ELF alignment."
    dependsOn("verifyLocal")
    commandLine(
        "powershell",
        "-NoProfile",
        "-ExecutionPolicy",
        "Bypass",
        "-File",
        layout.projectDirectory.file("tools/android/Test-NativeLibraries.ps1").asFile.absolutePath,
    )
}

// 注册 Android 兼容性检查任务。
// 该任务验证包名、SDK 级别、64 位 ABI 和 APK 的 16 KB 对齐要求。
tasks.register<Exec>("verifyAndroidCompatibility") {
    group = "verification"
    description = "Verifies package IDs, SDK levels, 64-bit ABIs, and 16 KB APK alignment."
    dependsOn("verifyLocal")
    commandLine(
        "powershell",
        "-NoProfile",
        "-ExecutionPolicy",
        "Bypass",
        "-File",
        layout.projectDirectory.file("tools/android/Test-ApkCompatibility.ps1").asFile.absolutePath,
    )
}

// 注册单设备兼容性检查任务。
// 与不依赖设备的 qualityGate 不同，该任务会安装并启动 Debug APK，验证真实设备环境。
tasks.register<Exec>("verifyDeviceCompatibility") {
    group = "verification"
    description = "Verifies and launches the Debug APK on one explicitly selected Android device."
    dependsOn(":app:assembleDebug")

    // doFirst 会在任务真正执行前运行，用于读取本次构建命令传入的设备参数。
    doFirst {
        // 必须显式传入设备序列号，避免多设备连接时误安装到错误设备。
        val serial = providers.gradleProperty("YUANYIN_DEVICE_SERIAL").orNull
            ?: throw GradleException("Set -PYUANYIN_DEVICE_SERIAL=<adb-serial>.")

        // 读取预期的内存页大小；未传入时默认按 4096 字节检查。
        val expectedPageSize = providers.gradleProperty("YUANYIN_EXPECTED_PAGE_SIZE").orElse("4096").get()
        commandLine(
            "powershell",
            "-NoProfile",
            "-ExecutionPolicy",
            "Bypass",
            "-File",
            layout.projectDirectory.file("tools/android/Test-DeviceCompatibility.ps1").asFile.absolutePath,
            // 将明确选择的设备序列号传给 PowerShell 检查脚本。
            "-Serial",
            serial,
            // 将预期页大小传给检查脚本。
            "-ExpectedPageSize",
            expectedPageSize,
            // 将本次构建生成的 Debug APK 路径传给检查脚本。
            "-ApkPath",
            layout.projectDirectory.file("app/build/outputs/apk/debug/app-debug.apk").asFile.absolutePath,
        )
    }
}

// 注册需要 Android 设备的仪器测试任务。
// connectedDebugAndroidTest 会在已连接的设备或模拟器上运行 Debug 仪器测试。
tasks.register("verifyDevice") {
    group = "verification"
    description = "Runs device-required Compose instrumentation tests."
    dependsOn(":app:connectedDebugAndroidTest")
}

// 注册本地构建基础任务。
// 它运行三个批准变体的单元测试，并生成对应 APK，是多个审计任务的共同前置步骤。
tasks.register("verifyLocal") {
    group = "verification"
    description = "Runs unit tests and builds every approved local variant."
    dependsOn(
        // Debug 变体：日常开发和测试使用。
        ":app:testDebugUnitTest",
        // Staging 变体：用于受控的候选环境验证。
        ":app:testStagingUnitTest",
        // Release 变体：用于正式构建配置验证。
        ":app:testReleaseUnitTest",
        // 生成 Debug APK。
        ":app:assembleDebug",
        // 生成 Staging APK。
        ":app:assembleStaging",
        // 生成 Release APK。
        ":app:assembleRelease",
    )
}
