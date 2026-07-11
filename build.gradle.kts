plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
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
