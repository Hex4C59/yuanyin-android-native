plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.quality.ktlint) apply false
}

tasks.register("qualityGate") {
    group = "verification"
    description = "Runs repeatable builds, unit tests, Android Lint, and Kotlin style checks."
    dependsOn("verifyLocal", ":app:lint", ":app:ktlintCheck")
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
