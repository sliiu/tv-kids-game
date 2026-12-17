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
        versionCode = 6
        versionName = "1.4.0"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    flavorDimensions += "bundle"
    productFlavors {
        create("lite") {
            dimension = "bundle"
            isDefault = true
        }
        create("full") {
            dimension = "bundle"
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("armeabi-v7a", "arm64-v8a", "x86_64")
            isUniversalApk = true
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
        jniLibs {
            // ABI splits cover armeabi-v7a / arm64-v8a / x86_64; exclude unused 32-bit x86 from universal APK (~39 MB uncompressed)
            excludes += "**/x86/*.so"
        }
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
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}

fun registerFlavorVoiceRawCheck(
    taskName: String,
    packageTaskName: String,
    apkSubdir: String,
    minMp3Count: Int
) {
    tasks.register(taskName) {
        dependsOn(packageTaskName)
        doLast {
            val dir = layout.buildDirectory.dir("outputs/apk/$apkSubdir").get().asFile
            val apks = dir.listFiles()?.filter { it.name.endsWith(".apk") }?.sortedBy { it.name }.orEmpty()
            if (apks.isEmpty()) {
                error("No release APK found under ${dir.absolutePath}")
            }
            val script = rootProject.file("scripts/check_apk_voice_raw.sh")
            for (apk in apks) {
                val proc = ProcessBuilder(
                    "bash",
                    script.absolutePath,
                    apk.absolutePath,
                    minMp3Count.toString()
                )
                    .directory(rootProject.projectDir)
                    .inheritIO()
                    .start()
                val code = proc.waitFor()
                if (code != 0) {
                    throw GradleException("Voice cue check failed for ${apk.name} (exit $code)")
                }
            }
        }
    }
}

registerFlavorVoiceRawCheck(
    taskName = "checkLiteReleaseVoiceRaw",
    packageTaskName = "packageLiteRelease",
    apkSubdir = "lite/release",
    minMp3Count = 500
)

registerFlavorVoiceRawCheck(
    taskName = "checkFullReleaseVoiceRaw",
    packageTaskName = "packageFullRelease",
    apkSubdir = "full/release",
    minMp3Count = 2967
)

afterEvaluate {
    tasks.findByName("assembleLiteRelease")?.finalizedBy("checkLiteReleaseVoiceRaw")
    tasks.findByName("assembleFullRelease")?.finalizedBy("checkFullReleaseVoiceRaw")
}
