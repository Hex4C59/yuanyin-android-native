plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.quality.ktlint) apply false
}

tasks.register("quickCheck") {
    group = "verification"
    description = "Runs the fast Debug-only development feedback loop."
    dependsOn(
        ":app:compileDebugKotlin",
        ":app:testDebugUnitTest",
        ":app:ktlintCheck",
    )
}

tasks.register("debugGate") {
    group = "verification"
    description = "Builds and statically verifies a Debug feature candidate without running devices."
    dependsOn(
        "quickCheck",
        ":app:assembleDebug",
        ":app:assembleDebugAndroidTest",
        ":app:lintDebug",
    )
}

tasks.register("qualityGate") {
    group = "verification"
    description = "Runs repeatable builds, tests, static checks, and distribution audits."
    dependsOn(
        "verifyAndroidCompatibility",
        "verifyClientSecrets",
        "verifyDistributionLicenses",
        "verifyLauncherIcons",
        "verifyNativeLibraries",
        ":app:lint",
        ":app:ktlintCheck",
    )
}

tasks.register<Exec>("verifyDistributionLicenses") {
    group = "verification"
    description = "Verifies source provenance, license inventories, and license material in every APK."
    dependsOn("verifyLocal", ":app:verifyRuntimeLicenseInventory")
    commandLine(
        "powershell",
        "-NoProfile",
        "-ExecutionPolicy",
        "Bypass",
        "-File",
        layout.projectDirectory.file("tools/android/Test-DistributionLicenses.ps1").asFile.absolutePath,
    )
}

tasks.register<Exec>("packageLocalDelivery") {
    group = "distribution"
    description = "Packages a Debug APK with its exact Git source, license material, and checksums."
    dependsOn("qualityGate")
    commandLine(
        "powershell",
        "-NoProfile",
        "-ExecutionPolicy",
        "Bypass",
        "-File",
        layout.projectDirectory.file("tools/release/New-LocalDelivery.ps1").asFile.absolutePath,
        "-Variant",
        "debug",
    )
}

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

tasks.register<Exec>("verifyLauncherIcons") {
    group = "verification"
    description = "Verifies the historical launcher icon source files, manifest contract, and packaged bytes."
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

tasks.register<Exec>("verifyDeviceCompatibility") {
    group = "verification"
    description = "Verifies and launches the Debug APK on one explicitly selected Android device."
    dependsOn(":app:assembleDebug")

    doFirst {
        val serial = providers.gradleProperty("YUANYIN_DEVICE_SERIAL").orNull
            ?: throw GradleException("Set -PYUANYIN_DEVICE_SERIAL=<adb-serial>.")
        val expectedPageSize = providers.gradleProperty("YUANYIN_EXPECTED_PAGE_SIZE").orElse("4096").get()
        commandLine(
            "powershell",
            "-NoProfile",
            "-ExecutionPolicy",
            "Bypass",
            "-File",
            layout.projectDirectory.file("tools/android/Test-DeviceCompatibility.ps1").asFile.absolutePath,
            "-Serial",
            serial,
            "-ExpectedPageSize",
            expectedPageSize,
            "-ApkPath",
            layout.projectDirectory.file("app/build/outputs/apk/debug/app-debug.apk").asFile.absolutePath,
        )
    }
}

tasks.register("verifyDevice") {
    group = "verification"
    description = "Runs device-required Compose instrumentation tests."
    dependsOn(":app:connectedDebugAndroidTest")
}

tasks.register("verifyLocal") {
    group = "verification"
    description = "Runs unit tests and builds every approved local variant."
    dependsOn(
        ":app:testDebugUnitTest",
        ":app:testStagingUnitTest",
        ":app:testReleaseUnitTest",
        ":app:assembleDebug",
        ":app:assembleStaging",
        ":app:assembleRelease",
    )
}
