import java.text.SimpleDateFormat
import java.util.Date
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

/** 构建时刻，写进 BuildConfig 用于核对设备上装的是哪一次构建。 */
val buildInstant = Date()
val buildStamp: String = SimpleDateFormat("MM-dd HH:mm").format(buildInstant)
val buildTime: String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss XXX").format(buildInstant)
val sourceRevision: String = runCatching {
    providers.exec {
        workingDir(rootProject.projectDir)
        commandLine("git", "rev-parse", "--short=8", "HEAD")
    }.standardOutput.asText.get().trim().let { revision ->
        val dirty = providers.exec {
            workingDir(rootProject.projectDir)
            commandLine("git", "status", "--porcelain", "--untracked-files=normal")
        }.standardOutput.asText.get().isNotBlank()
        if (dirty) "$revision-dirty" else revision
    }
}.getOrDefault("unknown")

/**
 * 允许命令行临时改包名，用来做实验（比如伪装成系统名单里的某个包）：
 *   gradlew :app:assembleDebug -Ppkg=com.miui.videoplayer
 * 不传就保持原来的 com.aritxonly.bdfun。
 */
val pkgOverride: String? = (findProperty("pkg") as String?)?.takeIf { it.isNotBlank() }

// 正式签名从本机根目录的 keystore.properties 读取；该文件不进仓库。
// 没有配置时退回 debug 签名，方便本地调试，但正式发布必须配置 release 签名。
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.isFile) {
        keystorePropsFile.inputStream().use { load(it) }
    }
}

val releaseStoreFile = providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull

/**
 * 版本号跟随上游发版标签（tag v1.0.8 → 1.0.8），merge 上游后自动对齐，不用手改。
 * 只认 vX.Y.Z 正式版标签，preview 标签（vpreview-x.y）不参与，避免 versionCode 回退。
 * 需要临时指定时仍可用 -PreleaseVersion=... 覆盖；找不到 tag 时退回最近一次上游发版标签。
 * 注意：`git describe` 只认当前 HEAD 的祖先 tag，所以合并 upstream 之后才会拿到新版本号。
 * [本地修改] 保留自动推导，兜底值随上游 v1.0.8 更新；上游合并冲突时保留本段。
 */
val releaseVersion = providers.gradleProperty("releaseVersion").orElse(
    providers.provider {
        runCatching {
            providers.exec {
                workingDir(rootProject.projectDir)
                commandLine("git", "describe", "--tags", "--abbrev=0", "--match", "v[0-9]*.[0-9]*.[0-9]*")
            }.standardOutput.asText.get().trim().removePrefix("v")
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "1.0.8"
    }
).get()
val versionMatch = Regex("(?:preview-(0|[1-9][0-9]?)\\.(0|[1-9][0-9]?)|(0|[1-9][0-9]{0,2})\\.(0|[1-9][0-9]?)\\.(0|[1-9][0-9]?))").matchEntire(releaseVersion)
    ?: error("版本号必须为 preview-y.z 或 x.y.z，y/z 为 0..99")
val versionParts = if (releaseVersion.startsWith("preview-")) listOf(0, versionMatch.groupValues[1].toInt(), versionMatch.groupValues[2].toInt())
    else versionMatch.groupValues.drop(3).map(String::toInt)
val releaseCode = versionParts[0] * 10000 + versionParts[1] * 100 + versionParts[2]

android {
    namespace = "com.aritxonly.bdfun"
    // Compose 1.13 / Miuix 0.9.5 的 AAR 要求至少编译到 API 37.1，主工程对齐上游的 37.2。
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = pkgOverride ?: "com.aritxonly.bdfun"
        // miuix-blur 鐨?RuntimeShader 璺緞鍩虹嚎
        minSdk = 33
        testInstrumentationRunner = "com.aritxonly.bdfun.PrivateChatLaunchRegression"
        targetSdk = 37
        versionCode = releaseCode
        versionName = releaseVersion
        // 每次配置都刷新，打进 BuildConfig 后可以直接在「设置 → 关于 → 版本」里核对装的是哪一版。
        buildConfigField("String", "BUILD_STAMP", "\"$buildStamp\"")
        buildConfigField("String", "BUILD_TIME", "\"$buildTime\"")
        buildConfigField("String", "SOURCE_REVISION", "\"$sourceRevision\"")
        vectorDrawables.useSupportLibrary = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    signingConfigs {
        if (!releaseStoreFile.isNullOrBlank()) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = providers.environmentVariable("KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("KEY_PASSWORD").get()
                enableV1Signing = false
                enableV2Signing = true
                enableV3Signing = false
                enableV4Signing = false
            }
        } else if (keystorePropsFile.isFile) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // 与 release 分开安装，避免相互覆盖；临时改包名做实验时不加后缀
            if (pkgOverride == null) applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            // 与上游官方包共存：同包名不同签名无法覆盖安装，加 .fork 后缀独立成应用
            if (pkgOverride == null) applicationIdSuffix = ".fork"
            // 正式包使用 release keystore；没配置时退回 debug 签名仅用于本地调试。
            signingConfig = if (!releaseStoreFile.isNullOrBlank() || keystorePropsFile.isFile) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/DEPENDENCIES",
                "META-INF/*.kotlin_module",
            )
        }
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":feature:home"))
    implementation(project(":feature:video"))
    // [本地修改] Music 听视频独立模块；上游合并时保留这一行。
    implementation(project(":feature:music"))
    // [本地修改] 专栏阅读模块；上游合并时保留。
    implementation(project(":feature:article"))
    implementation(project(":infra:storage"))
    implementation(project(":infra:playback"))
    implementation(project(":infra:bili"))
    implementation(project(":core:navigation"))
    implementation(project(":core:application"))
    implementation(project(":core:domain"))
    implementation(project(":core:common"))
    testImplementation("junit:junit:4.13.2")
    implementation(project(":core:model"))
    implementation(project(":TeakUI"))
    implementation(project(":danmaku-engine"))

    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.compose.animation)
    implementation(libs.compose.material3)

    implementation(libs.miuix.ui)
    implementation(libs.miuix.nav)
    implementation(libs.miuix.blur)
    implementation(libs.miuix.icons)
    implementation(libs.miuix.glass.icons)

    implementation(libs.kyant.shapes)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.media)
    implementation(libs.coroutines.android)

    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)

    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.zxing.core)
}
