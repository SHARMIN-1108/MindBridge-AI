plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.gms.google.services)
}

android {
    namespace = "com.example.mindbridge"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.mindbridge"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.firebase.messaging)
    implementation(libs.litertlm.android)
    implementation(libs.tensorflow.lite)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

tasks.register("ensureAdbReverse") {
    doLast {
        val adbFile = File(System.getenv("LOCALAPPDATA") ?: "", "Android/Sdk/platform-tools/adb.exe")
        val adbCmd = if (adbFile.exists()) adbFile.absolutePath else "adb"
        try {
            val process = ProcessBuilder(adbCmd, "devices").start()
            val output = process.inputStream.bufferedReader().readText()
            process.waitFor()
            output.lines()
                .filter { it.contains("\tdevice") }
                .map { it.split("\t")[0].trim() }
                .filter { it.isNotEmpty() }
                .forEach { deviceId ->
                    try {
                        val revProcess = ProcessBuilder(adbCmd, "-s", deviceId, "reverse", "tcp:80", "tcp:80").start()
                        revProcess.waitFor()
                        println("[ensureAdbReverse] Port 80 reversed successfully for device: $deviceId")
                    } catch (e: Exception) {
                        println("[ensureAdbReverse] Failed for $deviceId: ${e.message}")
                    }
                }
        } catch (e: Exception) {
            println("[ensureAdbReverse] Could not run adb: ${e.message}")
        }
    }
}

tasks.matching { it.name == "installDebug" || it.name == "assembleDebug" }.configureEach {
    finalizedBy("ensureAdbReverse")
}