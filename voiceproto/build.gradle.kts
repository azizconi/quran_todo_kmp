import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/*
 * F7 prototype: whisper.cpp on the phone (JNI) and the recorder of 16 kHz PCM. A debug-only module: `androidApp` takes it with
 * `debugImplementation` only, so the release APK has neither this code nor `libvoiceproto.so`.
 *
 * whisper.cpp is not copied into the repository: CMake downloads the tagged source archive of the release (URL + SHA-256, see
 * src/androidMain/cpp/CMakeLists.txt). To build offline point `-Pwhisper.src=<an unpacked copy of the same tag>` at it.
 */
// AGP 9: an Android-only module with AGP's built-in Kotlin (kotlin.multiplatform cannot be combined with com.android.library any more).
// The sources keep their old KMP layout (src/androidMain), wired in below.
plugins {
    alias(libs.plugins.androidLibrary)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

dependencies {
    // The phoneme model (Hisnlabs/tajweed-v2) runs on ONNX Runtime; the model file itself is downloaded to files/voice/ at run time.
    implementation(libs.onnxruntime.android)
}

android {
    namespace = "tj.app.quran_todo.voiceproto"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    ndkVersion = "27.0.12077973"

    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
        ndk {
            // The emulator of an Apple Silicon Mac and every phone of today is arm64. x86_64 is left out on purpose (build time, size).
            abiFilters += "arm64-v8a"
        }
        externalNativeBuild {
            cmake {
                val local = providers.gradleProperty("whisper.src").orNull
                arguments += listOf("-DANDROID_STL=c++_shared", "-DCMAKE_BUILD_TYPE=Release")
                if (local != null) arguments += "-DWHISPER_SRC_DIR=$local"
            }
        }
    }
    sourceSets.getByName("main") {
        manifest.srcFile("src/androidMain/AndroidManifest.xml")
        kotlin.directories.add("src/androidMain/kotlin")
        assets.directories.add("src/androidMain/assets")
    }
    externalNativeBuild {
        cmake {
            path = file("src/androidMain/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
