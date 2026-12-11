import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.DisableCacheInKotlinVersion
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeCacheApi

// The shared module: all the UI and logic for Android (an Android library, AGP 9's com.android.kotlin.multiplatform.library) and iOS
// (the ComposeApp framework). The Android app itself (application id, signing, R8, Firebase plugins, debug-only code) is :androidApp.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.serializerCompiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.skie)
}

kotlin {
    android {
        // Must differ from the app's namespace (tj.app.quran_todo): the Android resources of this module are tj.app.quran_todo.shared.R.
        namespace = "tj.app.quran_todo.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
        // src/androidMain/res: the widgets, notification icon, playback strings, the Manrope font.
        androidResources {
            enable = true
        }
        // ./gradlew :composeApp:testAndroidHostTest (src/androidHostTest)
        withHostTest {
            // android.util.Log and friends return defaults in local unit tests instead of throwing.
            isReturnDefaultValues = true
        }
        // Instrumented tests (need a device or an emulator), src/androidDeviceTest. The migration test lives here: Room's
        // MigrationTestHelper reads the exported schemas from the assets.
        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    
    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
            binaryOption("bundleId", "tj.app.quran_todo.compose")
            export(libs.calf.ui)
            // Kotlin/Native compiler caches fail on navigation-common (AssertionError in the cache builder) when linking the framework.
            // Kotlin 2.3.20 removed the old `kotlin.native.cacheKind=none` property; the cache is switched off here instead. Must name the
            // exact Kotlin version: after a Kotlin bump, check whether the bug is gone (remove this) or move the version along.
            @OptIn(KotlinNativeCacheApi::class)
            disableNativeCache(
                version = DisableCacheInKotlinVersion.`2_4_21`,
                reason = "AssertionError in the cache builder on navigation-common",
            )
            linkerOpts.add("-lsqlite3")
            linkerOpts.add("-framework")
            linkerOpts.add("Speech")
            linkerOpts.add("-framework")
            linkerOpts.add("UserNotifications")
            for (framework in listOf("BackgroundTasks", "CoreText", "StoreKit", "AVFAudio", "AVFoundation", "MediaPlayer")) {
                linkerOpts.add("-framework")
                linkerOpts.add(framework)
            }
        }
    }
    
    sourceSets {
        
        androidMain.dependencies {
            implementation(compose.preview)
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.splashscreen)
            implementation(libs.navigation.compose)
            implementation(libs.androidx.media3.exoplayer)
            implementation(libs.androidx.media3.session)
            // Downloads and storage (task D3): a worker that survives the app and resumes after a break.
            implementation(libs.androidx.work.runtime)
            // Adaptive layout: the fold posture of foldables (docs/redesign/ADAPTIVE_PLAN.md).
            implementation(libs.androidx.window)
            // The "Lesson of the day" home screen widget (task F5b).
            implementation(libs.androidx.glance.appwidget)
            implementation(libs.androidx.glance.material3)
            // On-device voice recognition (the phoneme model runs on ONNX Runtime CPU).
            implementation(libs.onnxruntime.android)

            implementation(libs.koin.android)
            implementation(libs.koin.androidx.compose)

            implementation(libs.ktor.client.okhttp)
            implementation(project.dependencies.platform("com.google.firebase:firebase-bom:32.7.4"))
            implementation(libs.androidx.lifecycle.process)
            implementation(libs.firebase.analytics)
            implementation(libs.firebase.crashlytics)
            // Meta SDK (core only): install attribution for Meta app-install ads. Starts only for real people, see MetaAttribution.
            implementation(libs.facebook.core)
            // Google Play: the in-app review card after a lesson and the in-app update of a new version.
            implementation(libs.play.review.ktx)
            implementation(libs.play.app.update.ktx)
        }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material)
            implementation(libs.compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)
            implementation(libs.adhan2)
            implementation(libs.room.runtime)
            implementation(libs.sqlite.bundled)
            api(libs.calf.ui)

            api(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.lifecycle.viewmodel)

            implementation(libs.bundles.ktor)
            implementation(libs.decompose)
            implementation(libs.decompose.compose)

//            implementation(libs.navigation3.runtime)

            implementation(libs.material.icons.core)
            implementation(libs.material.icons.extended)


        }

        nativeMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")
            implementation("io.ktor:ktor-client-mock:${libs.versions.ktor.get()}")
        }

        // The Hijri dates of Ramadan are checked against ICU4J, the library that `android.icu` is made from (the stub of android.jar
        // does not work in plain JVM tests).
        getByName("androidHostTest").dependencies {
            implementation("com.ibm.icu:icu4j:76.1")
        }

        // Instrumented tests (need a device or an emulator): ./gradlew :composeApp:connectedAndroidDeviceTest
        getByName("androidDeviceTest").dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.androidx.test.junit)
            implementation("androidx.test:runner:1.6.2")
            implementation("androidx.room:room-testing:${libs.versions.room.get()}")
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    add("kspAndroid", libs.room.compiler)
    add("kspIosSimulatorArm64", libs.room.compiler)
    add("kspIosX64", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
}
