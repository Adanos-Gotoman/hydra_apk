import java.util.Properties
import java.security.MessageDigest
import java.util.Base64

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.devtools.ksp)
    alias(libs.plugins.jetbrains.kotlin.plugin.serialization)
}

val local = Properties()
rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use { local.load(it) }
val djiKey = local.getProperty("DJI_APP_KEY", "").trim()
val hydraDji = djiKey.isNotEmpty() || providers.gradleProperty("hydraDji").orNull == "true"

// Android Studio asks CMake for the native model before preBuild runs.
val sdl = rootProject.file(".hydra-sdl")
val setup = rootProject.file("tools/setup_sdl.py")
val header = file("src/sdl/cpp/rm510.h")
val stamp = sdl.resolve(".hydra-prepared")
val digest = MessageDigest.getInstance("SHA-256")
listOf(setup, header).forEach { digest.update(it.readBytes()) }
val fingerprint = Base64.getEncoder().encodeToString(digest.digest())
if (!stamp.isFile || stamp.readText() != fingerprint ||
    !sdl.resolve("src/joystick/hidapi/rm510.h").isFile || !sdl.resolve("CMakeLists.txt").isFile) {
    val windows = System.getProperty("os.name").startsWith("Windows")
    val venv = rootProject.file(if (windows) "firmware/.venv/Scripts/python.exe" else "firmware/.venv/bin/python")
    val python = when {
        venv.isFile -> listOf(venv.absolutePath)
        windows -> listOf("py", "-3")
        else -> listOf("python3")
    }
    val rootDirForSetup = rootProject.projectDir
    val preparation = providers.exec {
        workingDir(rootDirForSetup)
        commandLine(python + setup.absolutePath)
        isIgnoreExitValue = true
    }
    check(preparation.result.get().exitValue == 0) {
        "SDL setup failed. Check Git, Python 3 and GitHub access. " + preparation.standardError.asText.get()
    }
    stamp.writeText(fingerprint)
}

android.sourceSets.named("main") {
    kotlin.srcDir(if (hydraDji) "src/dji/kotlin" else "src/plain/kotlin")
}

android {
    namespace = "com.example.myapplication"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.myapplication"
        if (hydraDji) {
            manifestPlaceholders["DJI_APP_KEY"] = djiKey.ifEmpty { "HYDRA_NO_KEY" }
        }
        ndk.abiFilters += "arm64-v8a"
        minSdk = 28
        targetSdk = 37
        versionCode = 2
        versionName = "1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    if (hydraDji) {
        listOf("debug", "release").forEach {
            sourceSets.getByName(it).manifest.srcFile("src/dji/AndroidManifest.xml")
        }
        packaging.jniLibs {
            useLegacyPackaging = true
            keepDebugSymbols += "**/*.so"
            pickFirsts += "**/libc++_shared.so"
        }
        packaging.resources.excludes += setOf("META-INF/DEPENDENCIES", "META-INF/INDEX.LIST")
    }
    ndkVersion = "27.2.12479018"
    sourceSets.getByName("main").java.srcDirs("src/sdl/java", sdl.resolve("android-project/app/src/main/java"))
    packaging.jniLibs.useLegacyPackaging = true
    externalNativeBuild {
        cmake {
            path = file("src/sdl/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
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
    if (hydraDji) {
        val msdk = "5.18.0"
        compileOnly("com.dji:dji-sdk-v5-aircraft-provided:$msdk")
        implementation("com.dji:dji-sdk-v5-aircraft:$msdk")
        runtimeOnly("com.dji:dji-sdk-v5-networkImp:$msdk")
    }
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-exoplayer-rtsp:1.11.1")
    implementation("androidx.media3:media3-ui:1.11.1")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.accompanist.permissions)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.compose.adaptive)
    implementation(libs.androidx.compose.adaptive.layout)
    implementation(libs.androidx.compose.adaptive.navigation3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.runtime)
    implementation(libs.coil.compose)
    implementation(libs.converter.moshi)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.logging.interceptor)
    implementation(libs.moshi.kotlin)
    implementation(libs.okhttp)
    implementation(libs.play.services.location)
    implementation(libs.retrofit)
    testImplementation(libs.androidx.core)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.runner)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    "ksp"(libs.androidx.room.compiler)
    "ksp"(libs.moshi.kotlin.codegen)
}