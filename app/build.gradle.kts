plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

composeCompiler {
    if (providers.gradleProperty("aoimi.composeMetrics").isPresent) {
        metricsDestination = layout.buildDirectory.dir("compose-metrics")
        reportsDestination = layout.buildDirectory.dir("compose-reports")
    }
}

baselineProfile {
    
    saveInSrc = true
    mergeIntoMain = true
}

ktlint {
    filter {
        exclude("**/*.kts")
    }
}

tasks.named("ktlintCheck") {
    setDependsOn(
        listOf(
            "ktlintMainSourceSetCheck",
            "ktlintDebugSourceSetCheck",
            "ktlintTestSourceSetCheck",
        )
    )
}

detekt {
    buildUponDefaultConfig = false
    parallel = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    baseline = rootProject.file("config/detekt/baseline.xml")
    
    source.setFrom(
        files(
            rootProject.file("app/src/main/java"),
            rootProject.file("core"),
            rootProject.file("data"),
            rootProject.file("domain"),
            rootProject.file("feature"),
            rootProject.file("lyrics"),
            rootProject.file("player"),
            rootProject.file("native"),
            rootProject.file("benchmark"),
        ),
    )
}

tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
    include("**/*.kt")
    exclude(
        "**/build/**",
        "**/thirdparty/**",
        "**/src/test/**",
        "**/src/androidTest/**",
        "**/src/debug/**",
    )
}

tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
    jvmTarget = "17"
    reports {
        html.required.set(true)
        xml.required.set(true)
    }
}

val baseVersionName = "0.15"
val gitCommitId: String = runCatching {
    providers.exec {
        workingDir = rootProject.projectDir
        commandLine("git", "rev-parse", "HEAD")
    }.standardOutput.asText.get().trim().take(11)
}.getOrElse { "unknown" }

android {
    namespace = "com.aoimi.music"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.aoimi.music"
        minSdk = 28
        targetSdk = 33
        versionCode = 150
        versionName = "$baseVersionName-($gitCommitId)"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        
        resConfigs("zh-rCN", "en")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            
            isCrunchPngs = true

            signingConfig = signingConfigs.getByName("debug")
        }
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        viewBinding = true
        compose = true
        
        buildConfig = true
    }

    buildToolsVersion = "37.0.0"
    ndkVersion = "27.3.13750724"

    lint {

        disable += setOf("GradleDependency", "NewerVersionAvailable", "OldTargetApi")
        
        disable += setOf("UseTomlInstead")

        disable += setOf("UnusedResources", "IconLocation", "IconDuplicates", "IconXmlAndPng")
        
        disable += setOf("HardcodedText")

        disable += setOf(
            "LockedOrientationActivity", "DiscouragedApi", "UnusedAttribute",
            "InsecureBaseConfiguration", "HardwareIds", "ExportedReceiver", "CustomSplashScreen",
        )
        
        disable += setOf("TrustAllX509TrustManager", "CustomX509TrustManager")
        
        disable += setOf("GetInstance")

        disable += setOf("ClickableViewAccessibility", "InternalInsetResource", "SetTextI18n")
        
        disable += setOf("ModifierParameter")
        
        disable += setOf("ConfigurationScreenWidthHeight")
        
        disable += setOf("DisableBaselineAlignment")
        
        disable += setOf("InlinedApi")

        disable += setOf("UseKtx")
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a")
            isUniversalApk = false
        }
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:res"))
    implementation(project(":core:common"))
    implementation(project(":core:log"))
    implementation(project(":core:trace"))
    implementation(project(":core:network"))
    implementation(project(":core:image"))
    implementation(project(":core:permission"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":data:datastore"))
    implementation(project(":data:database"))
    implementation(project(":data:cache"))
    implementation(project(":data:source-api"))
    implementation(project(":data:source-qq"))
    implementation(project(":data:source-wyy"))
    implementation(project(":data:source-kugou"))
    implementation(project(":data:source-kuwo"))
    implementation(project(":data:repository"))
    implementation(project(":data:download"))
    implementation(project(":domain"))
    implementation(project(":lyrics:render"))
    implementation(project(":lyrics:parser"))
    implementation(project(":lyrics:api"))
    implementation(project(":lyrics:repository"))
    implementation(project(":player:api"))
    implementation(project(":player:dsp"))
    implementation(project(":player:core"))
    implementation(project(":player:ui"))
    implementation(project(":native:bridge"))
    implementation(project(":feature:player"))
    implementation(project(":feature:home"))
    implementation(project(":feature:recognize"))
    implementation(project(":feature:search"))
    implementation(project(":feature:playlist"))
    implementation(project(":feature:download"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:profile"))
    implementation(project(":feature:desktoplyrics"))
    implementation(project(":feature:rlite"))
    implementation(project(":native:aoimi"))
    implementation(project(":thirdparty:accompanist-lyrics"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.foundation.layout)
    implementation(libs.androidx.material3)
    testImplementation(libs.junit)

    testImplementation(libs.json)
    
    testImplementation(libs.konsist)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")

    implementation("io.coil-kt.coil3:coil-compose:3.4.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.4.0")

    implementation(libs.okhttp)

    val composeBom = platform("androidx.compose:compose-bom:2025.08.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("com.google.android.material:material:1.14.0-alpha09")

    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-service:2.8.7")
    implementation("androidx.compose.runtime:runtime-livedata")

    implementation("androidx.palette:palette-ktx:1.0.0")

    implementation("com.google.zxing:core:3.5.3")

    val couiVersion = "1.1.0"
    implementation("io.github.suqi8.coui.kmp:coui-ui:$couiVersion")
    implementation("io.github.suqi8.coui.kmp:coui-preference:$couiVersion")
    implementation("io.github.suqi8.coui.kmp:coui-icons:$couiVersion")

    implementation("io.github.suqi8.coui.kmp:coui-blur-android:$couiVersion")

    implementation("androidx.navigationevent:navigationevent-compose-android:1.1.2")

    implementation("io.github.moriafly:salt-ui-android:3.0.0-alpha02")

    implementation("net.jthink:jaudiotagger:3.0.1")
    implementation("org.commonmark:commonmark:0.22.0")

    val media3Version = "1.5.1"
    implementation("androidx.media:media:1.7.0")
    implementation("androidx.media3:media3-exoplayer:$media3Version")
    implementation("androidx.media3:media3-common:$media3Version")
    implementation("androidx.media3:media3-datasource-okhttp:$media3Version")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    implementation("androidx.profileinstaller:profileinstaller:1.3.1")
}

tasks.register("pushRelease") {
    group = "install"
    description = "Build unsigned release APKs and push them to /sdcard/Download"
    dependsOn("assembleRelease")

    val releaseApkDir = layout.buildDirectory.dir("outputs/apk/release")

    doLast {
        fun exec(vararg cmd: String): Pair<Int, String> {
            val proc = ProcessBuilder(*cmd).redirectErrorStream(true).start()
            val output = proc.inputStream.bufferedReader().use { it.readText() }
            return proc.waitFor() to output
        }

        val outDir = releaseApkDir.get().asFile
        val apks = outDir.listFiles { f: File -> f.isFile && f.name.endsWith(".apk") }
            ?.sortedBy { it.name }
            .orEmpty()
        if (apks.isEmpty()) {
            throw GradleException("Release APK not found: ${outDir.absolutePath}")
        }

        val (_, devices) = exec("adb", "devices")
        if (devices.lines().none { it.contains("\tdevice") }) {
            throw GradleException("No authorized device. adb devices output:\n$devices")
        }

        val target = "/sdcard/Download"
        exec("adb", "shell", "mkdir", "-p", target)

        apks.forEach { apk ->
            System.out.println("pushRelease: pushing ${apk.name} (${apk.length() / 1048576} MB)")
            val (code, output) = exec("adb", "push", apk.absolutePath, "$target/")
            if (code != 0) {
                throw GradleException("adb push failed:\n$output")
            }
        }
        System.out.println("pushRelease: pushed ${apks.size} unsigned APKs to $target/")
    }
}
