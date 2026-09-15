import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.tasks.Sync
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.quality.ktlint)
}

val defaultApiBaseUrl = "https://emotionannotation.siat.ac.cn/lansys/"
val apiBaseUrl =
    providers
        .gradleProperty("YUANYIN_API_BASE_URL")
        .orElse(defaultApiBaseUrl)
        .get()
val parsedApiBaseUrl = URI(apiBaseUrl)
val generatedLicenseAssets = layout.buildDirectory.dir("generated/license-assets")
val generateLicenseAssets by tasks.registering(Sync::class) {
    from(rootProject.file("LICENSE")) {
        into("licenses")
    }
    from(rootProject.file("NOTICE")) {
        into("licenses")
    }
    from(rootProject.file("THIRD_PARTY_NOTICES.md")) {
        into("licenses")
    }
    from(rootProject.file("licenses")) {
        into("licenses/third_party")
    }
    into(generatedLicenseAssets)
}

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

android {
    namespace = "com.yuanyin.children"
    compileSdk = 36
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "com.yuanyin.children"
        minSdk = 31
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk {
            abiFilters += "arm64-v8a"
        }
        externalNativeBuild {
            cmake {
                cppFlags += "-std=c++17"
            }
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            ndk {
                abiFilters += "x86_64"
            }
        }
        create("staging") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".test"
            versionNameSuffix = "-staging"
            matchingFallbacks += "debug"
        }
        getByName("release") {
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    sourceSets {
        getByName("main").assets.srcDir(generatedLicenseAssets)
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    lint {
        abortOnError = true
        checkDependencies = true
        disable +=
            setOf(
                "AndroidGradlePluginVersion",
                "ChromeOsAbiSupport",
                "GradleDependency",
                "NewerVersionAvailable",
            )
        htmlReport = true
        textReport = true
        warningsAsErrors = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

ktlint {
    android.set(true)
    ignoreFailures.set(false)
    outputToConsole.set(true)
}

tasks.named("preBuild") {
    dependsOn(generateLicenseAssets)
}

tasks.register("verifyRuntimeLicenseInventory") {
    group = "verification"
    description = "Rejects unreviewed changes to the complete Release runtime component inventory."
    val inventory = rootProject.layout.projectDirectory.file("licenses/runtime-components.txt")
    inputs.file(inventory)

    doLast {
        val expected =
            inventory.asFile
                .readLines()
                .map(String::trim)
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .toSortedSet()
        val actual =
            configurations
                .getByName("releaseRuntimeClasspath")
                .incoming
                .resolutionResult
                .allComponents
                .mapNotNull { component ->
                    val id = component.id as? ModuleComponentIdentifier ?: return@mapNotNull null
                    "${id.group}:${id.module}:${id.version}"
                }.toSortedSet()
        val missing = actual - expected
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
        logger.lifecycle("VERIFIED Release runtime license inventory: ${actual.size} components")
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.material3.navigation.suite)
    implementation(libs.androidx.media3.database)
    implementation(libs.androidx.media3.datasource.okhttp)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.jvm.kotlinx.coroutines.android)
    implementation(libs.jvm.kotlinx.serialization.json)
    implementation(libs.jvm.okhttp)
    implementation(libs.jvm.retrofit)
    implementation(libs.jvm.retrofit.kotlinx.serialization)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.test.ui.manifest)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ui.junit4)
    testImplementation(libs.junit4)
    testImplementation(libs.jvm.kotlinx.coroutines.test)
    testImplementation(libs.jvm.test.mockwebserver)
}
