// The Android app module. Lines marked "KMP:" change when the app is ported: the Firebase dependencies move to the shared
// module's commonMain, as the Firebase Kotlin SDK modules of the same names, and this module depends on `:shared`.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    // The Google Services plugin is not applied: Firebase is configured in code (see NotesFirebase), which keeps the
    // sample self-contained. An app that applies it keeps doing so here, on the Android app, after the port.
}

android {
    namespace = "dev.gitlive.notes"
    compileSdk = 34

    defaultConfig {
        applicationId = "dev.gitlive.notes"
        minSdk = 23
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    testOptions {
        animationsDisabled = true
        managedDevices.allDevices.create<com.android.build.api.dsl.ManagedVirtualDevice>("gradleManagedDevice") {
            device = "Pixel 2"
            apiLevel = 33
            systemImageSource = "google-atd"
            require64Bit = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":shared"))
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
