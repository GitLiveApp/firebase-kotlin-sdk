import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSetTree
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTargetWithSimulatorTests
import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest
import com.android.build.api.dsl.ManagedVirtualDevice

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

kotlin {
    // Crashlytics has no web or JVM SDK, so the Firebase Kotlin SDK publishes firebase-crashlytics for Android and Apple
    // only; the shared code that needs it lives in a source set those two targets share (see CrashReporter).
    applyDefaultHierarchyTemplate {
        common {
            group("crashlytics") {
                withAndroidTarget()
                withIos()
            }
        }
    }

    androidTarget {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
        // The flow test runs on a device: the emulator reaches the Firebase emulators on 10.0.2.2, as the app does.
        @OptIn(org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi::class)
        instrumentedTestVariant.sourceSetTree.set(KotlinSourceSetTree.test)
    }
    jvm { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } } // the same bytecode level as the Android target
    // The web targets are tested in a headless browser: the Firebase JS SDK needs IndexedDB, which Node does not have.
    js(IR) {
        browser { testTask { useKarma { useChromeHeadless() } } }
    }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser { testTask { useKarma { useChromeHeadless() } } }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            val firebase = "3.0.0"
            api("dev.gitlive:firebase-analytics:$firebase")
            api("dev.gitlive:firebase-auth:$firebase")
            api("dev.gitlive:firebase-config:$firebase")
            api("dev.gitlive:firebase-firestore:$firebase")
            api("dev.gitlive:firebase-functions:$firebase")
            api("dev.gitlive:firebase-installations:$firebase")
            api("dev.gitlive:firebase-messaging:$firebase")
            api("dev.gitlive:firebase-perf:$firebase")
            api("dev.gitlive:firebase-storage:$firebase")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
        }
        matching { it.name == "crashlyticsMain" }.configureEach {
            dependencies { api("dev.gitlive:firebase-crashlytics:3.0.0") }
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
        }
        // firebase-java-sdk dispatches its callbacks on Dispatchers.Main, which a JVM app provides through Swing or JavaFX.
        jvmTest.dependencies { implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2") }
        androidInstrumentedTest.dependencies {
            implementation("androidx.test:runner:1.6.2")
            implementation("androidx.test.ext:junit:1.2.1")
        }
    }

    // The Crashlytics iOS SDK refuses to start in a process without a bundle identifier, which a bare test executable
    // has none of, so the simulator test embeds one (and keychain entitlements for Installations), as the SDK's own
    // Crashlytics tests do.
    targets.withType<KotlinNativeTargetWithSimulatorTests>().configureEach {
        testRuns.configureEach {
            executionSource.binary.linkerOpts(
                "-sectcreate", "__TEXT", "__info_plist", file("src/commonTest/resources/Info.plist").absolutePath,
                "-sectcreate", "__TEXT", "__entitlements", file("src/commonTest/resources/entitlements.plist").absolutePath,
            )
        }
    }
}

// A test executable spawned in the simulator's standalone mode has no keychain (SecItemAdd fails with errSecNotAvailable,
// -25291), and Firebase Auth keeps the signed-in user there, so the tests attach to a booted simulator instead, as the
// Firebase Kotlin SDK's own auth tests do. CI boots one; locally `open -a Simulator` brings up the default device.
tasks.register<Exec>("launchIosSimulator") {
    commandLine("open", "-a", "Simulator")
}
tasks.withType<KotlinNativeSimulatorTest>().configureEach {
    dependsOn("launchIosSimulator")
    standalone.set(false)
    device.set("booted")
}

android {
    namespace = "dev.gitlive.notes.shared"
    compileSdk = 34
    defaultConfig {
        minSdk = 23
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    testOptions {
        animationsDisabled = true
        managedDevices.allDevices.create<ManagedVirtualDevice>("gradleManagedDevice") {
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
