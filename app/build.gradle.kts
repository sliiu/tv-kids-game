plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvmToolchain(17)
}

android {
    namespace = "com.example.tvgame"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.tvgame"
        // 适配低版本 Android TV（Android 5.0 Lollipop / API 21 起）
        minSdk = 21
        targetSdk = 35
        versionCode = 5
        versionName = "1.2.2"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // GitHub Actions: -Ptvgame.signReleaseWithDebugKey=true for sideloadable release APK
            if (project.findProperty("tvgame.signReleaseWithDebugKey") == "true") {
                signingConfig = signingConfigs.getByName("debug")
            }
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = false
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/LICENSE*",
                "/META-INF/NOTICE*"
            )
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    implementation(files("libs/sherpa-onnx-2.0.3.aar"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.tv.material)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}

// Resource shrinking used to drop getIdentifier()-only mp3s. Fail the release APK if cues vanish.
tasks.register("checkReleaseVoiceRaw") {
    dependsOn("packageRelease")
    doLast {
        val dir = layout.buildDirectory.dir("outputs/apk/release").get().asFile
        val apk = dir.listFiles()?.firstOrNull { it.name.endsWith(".apk") }
            ?: error("No release APK under ${dir.absolutePath}")
        val script = rootProject.file("scripts/check_apk_voice_raw.sh")
        val proc = ProcessBuilder("bash", script.absolutePath, apk.absolutePath)
            .directory(rootProject.projectDir)
            .inheritIO()
            .start()
        val code = proc.waitFor()
        if (code != 0) {
            throw GradleException("Voice cue check failed for ${apk.name} (exit $code)")
        }
    }
}
afterEvaluate {
    tasks.named("assembleRelease").configure {
        finalizedBy("checkReleaseVoiceRaw")
    }
}
