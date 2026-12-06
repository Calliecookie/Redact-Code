plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
    alias(libs.plugins.chaquopy)
    alias(libs.plugins.androidx.baselineprofile)
}

val abiPublicacion = providers.gradleProperty("abiPublicacion").orNull
require(abiPublicacion == null || abiPublicacion in listOf("arm64-v8a", "x86_64")) { "abiPublicacion debe ser arm64-v8a o x86_64" }

android {
    namespace = "pe.redactcode.aplicacion"
    compileSdk {
        version = release(37)
    }
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "pe.redactcode.aplicacion"
        minSdk = 26
        targetSdk = 36
        versionCode = 5
        versionName = "3.0"
        ndk {
            abiFilters += abiPublicacion?.let { listOf(it) } ?: listOf("arm64-v8a", "x86_64")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.31.6"
        }
    }

    packaging {
        jniLibs {
            pickFirsts += "**/libtermux.so"
        }
        resources {
            excludes += setOf("META-INF/versions/9/OSGI-INF/MANIFEST.MF")
        }
    }
}

chaquopy {
    defaultConfig {
        version = "3.13"
    }
}

room {
    schemaDirectory("$projectDir/esquemas")
}

dependencies {
    implementation(project(":nucleo"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.webkit)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.foundation)
    debugImplementation(libs.compose.ui.test.manifest)

    implementation(libs.room.runtime)
    ksp(libs.room.compiler)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.hilt.work)
    ksp(libs.hilt.work.compiler)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.anthropic.java)
    implementation(libs.llamacpp.kotlin) {
        exclude(group = "androidx.appcompat")
        exclude(group = "com.google.android.material")
    }
    implementation(libs.androidx.javascriptengine)
    implementation(libs.androidx.concurrent.futures)

    implementation(platform(libs.sora.bom))
    implementation(libs.sora.editor)
    implementation(libs.termux.emulador)
    implementation(libs.termux.vista)
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":perfiles"))

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
}
