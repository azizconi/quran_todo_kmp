import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

// The Android app (AGP 9 + its built-in Kotlin): application id, versions, signing, R8 rules, Firebase plugins, the manifest, the
// app-level resources (launcher icon, window themes, backup rules) and the debug-only code (src/debug: screenshot hooks,
// DebugDateReceiver). The code, including QuranTodoApplication and MainActivity, is the :composeApp library (Android + iOS).
plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.googleServices)
    alias(libs.plugins.firebaseCrashlytics)
}

// Release signing comes from local.properties (release.storeFile, release.storePassword, release.keyAlias,
// release.keyPassword) or, for CI, from the environment (RELEASE_STORE_FILE, RELEASE_STORE_PASSWORD,
// RELEASE_KEY_ALIAS, RELEASE_KEY_PASSWORD). When any of them is missing the release is built unsigned and
// the Gradle configuration still succeeds. Never write the values into a tracked file: see docs/RELEASE.md.
// The Meta (Facebook) client token for install attribution comes from local.properties (facebook.clientToken) or the environment
// (FACEBOOK_CLIENT_TOKEN). Never write it into a tracked file. Without it the build still succeeds and the Meta SDK never starts.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun releaseSetting(property: String, environment: String): String? =
    (localProperties.getProperty(property) ?: System.getenv(environment))?.trim()?.takeIf { it.isNotEmpty() }

val facebookClientToken: String = releaseSetting("facebook.clientToken", "FACEBOOK_CLIENT_TOKEN").orEmpty()

val releaseStoreFile: File? = releaseSetting("release.storeFile", "RELEASE_STORE_FILE")
    ?.let { path -> rootProject.file(path) }
    ?.takeIf { file ->
        file.isFile.also { exists ->
            if (!exists) logger.warn("Release signing: the key store ${file.path} does not exist, building unsigned.")
        }
    }
val releaseStorePassword: String? = releaseSetting("release.storePassword", "RELEASE_STORE_PASSWORD")
val releaseKeyAlias: String? = releaseSetting("release.keyAlias", "RELEASE_KEY_ALIAS")
val releaseKeyPassword: String? = releaseSetting("release.keyPassword", "RELEASE_KEY_PASSWORD")
val hasReleaseSigning = releaseStoreFile != null &&
    releaseStorePassword != null && releaseKeyAlias != null && releaseKeyPassword != null

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

android {
    // The bundled translations (files/translations/*.tsvgz) are gzip already: stored as they are, read as they are.
    androidResources {
        noCompress += "tsvgz"
    }
    // The code and manifest entries of the voice check (src/voiceproto) belong to the debug build only when the module is included.
    if (findProject(":voiceproto") != null) {
        sourceSets.getByName("debug") {
            kotlin.directories.add("src/voiceproto/kotlin")
            manifest.srcFile("src/voiceproto/AndroidManifest.xml")
        }
    }
    namespace = "tj.app.quran_todo"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "tj.app.quran_todo"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 10
        versionName = "2.0.2"
        manifestPlaceholders["facebookClientToken"] = facebookClientToken
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            // Compose Multiplatform 1.9 puts the composeResources of the KMP library into the APK twice: as assets (what the app reads,
            // as before AGP 9) and again as Java resources at the root (~5.5 MB more). Only the assets copy is kept.
            excludes += "/composeResources/**"
        }
    }
    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }
    buildTypes {
        // Debug builds stay out of the production Firebase project (see AppTelemetry.android.kt).
        getByName("debug") {
            manifestPlaceholders["analyticsDeactivated"] = "true"
            manifestPlaceholders["crashlyticsEnabled"] = "false"
        }
        getByName("release") {
            // Collection starts switched off in the manifest (analytics: firebase_analytics_collection_enabled=false) and AppTelemetry
            // switches it on in code once the stored choice is read and is "yes": nothing leaves the phone before that.
            manifestPlaceholders["analyticsDeactivated"] = "false"
            manifestPlaceholders["crashlyticsEnabled"] = "false"
            // R8: shrinks and obfuscates the code, shrinkResources drops unused resources. The keep rules are in
            // proguard-rules.pro; the Crashlytics plugin uploads the mapping file for readable stack traces.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        // minSdk is 26, which has java.time; desugaring stays for the java.time/stream APIs of newer releases that the code may use.
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(projects.composeApp)
    // src/debug: DebugDateReceiver parses its date.
    debugImplementation(libs.kotlinx.datetime)
    debugImplementation(compose.uiTooling)
    // F7 prototype: whisper.cpp and the PCM recorder. Debug only and only with -Pvoiceproto=true (see settings.gradle.kts):
    // the release APK must not contain any of it, and a normal debug build is the same as before F7.
    if (findProject(":voiceproto") != null) {
        debugImplementation(project(":voiceproto"))
        // The voice lab screens of src/voiceproto are Compose.
        debugImplementation(compose.runtime)
        debugImplementation(compose.foundation)
        debugImplementation(libs.compose.material3)
        debugImplementation(compose.ui)
        debugImplementation(compose.components.resources)
        debugImplementation(libs.androidx.activity.compose)
        debugImplementation(libs.androidx.core.ktx)
    }
    coreLibraryDesugaring(libs.desugar.jdk.libs)
}
