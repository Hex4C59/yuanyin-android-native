plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

tasks.register("verifyLocal") {
    group = "verification"
    description = "Runs the repeatable local unit-test and debug-build gate."
    dependsOn(":app:testDebugUnitTest", ":app:assembleDebug")
}
