import org.apache.tools.ant.taskdefs.condition.Os
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent
import org.jetbrains.dokka.DokkaConfiguration
import org.jetbrains.dokka.base.DokkaBase
import org.jetbrains.dokka.base.DokkaBaseConfiguration
import org.jetbrains.dokka.gradle.AbstractDokkaTask
import org.jetbrains.dokka.gradle.DokkaTaskPartial
import java.net.URL
import java.io.InputStream

plugins {
    id("com.android.application") apply false // provided by buildSrc
    alias(libs.plugins.kotlinx.serialization) apply false
    id("org.jetbrains.kotlin.multiplatform") apply false // provided by buildSrc
    alias(libs.plugins.test.logger.plugin) apply false
    alias(libs.plugins.ben.manes.versions) apply false
    alias(libs.plugins.kotlinter) apply false
    alias(libs.plugins.kotlinx.binarycompatibilityvalidator)
    alias(libs.plugins.dokka)
    alias(libs.plugins.publish) apply false
    id("base")
    id("testOptionsConvention")
}

buildscript {
    dependencies {
        classpath(libs.dokka.base)
    }
}

apiValidation {
    @OptIn(kotlinx.validation.ExperimentalBCVApi::class)
    klib {
        enabled = true
    }
}

// The klib dump covers the Apple targets, which only a macOS host builds (every module's Apple klib imports Firebase through a
// SwiftPM cinterop). Elsewhere binary-compatibility-validator would infer them from the committed dump, which comes out wrong
// (a JS-only declaration is promoted to common) and is impossible for an Apple-only module such as firebase-crashlytics, so on
// other hosts the klib dump tasks are disabled: apiDump leaves the committed klib dumps as they are and the Lint and API Checks
// workflow, which runs on macOS, maintains them. klibApiCheck still runs here over the targets this host builds (see
// kotlin.native.enableKlibsCrossCompilation in gradle.properties).
if (!System.getProperty("os.name").startsWith("Mac")) {
    gradle.taskGraph.whenReady {
        allTasks.filter { it.name == "klibApiDump" || it.name == "klibApiMergeInferred" || it.name.endsWith("ApiInfer") }.forEach { it.enabled = false }
    }
}

val compileSdkVersion by extra(34)
val targetSdkVersion by extra(34)
val minSdkVersion by extra(23)

private val dokkaCopyrightMessage = "© 2024 GitLive Ltd."
private val dokkaHomepageUrl = "https://github.com/GitLiveApp/firebase-kotlin-sdk"

tasks.withType<AbstractDokkaTask>().configureEach {
    moduleVersion.set(project.version.toString())
    moduleName.set("Firebase Kotlin SDK")

    pluginConfiguration<DokkaBase, DokkaBaseConfiguration> {
        customAssets = listOf(file("documentation/gitlive-logo.png"), file("documentation/homepage.svg"))
        customStyleSheets = listOf(file("documentation/logo-styles.css"))
        footerMessage = dokkaCopyrightMessage
        homepageLink = dokkaHomepageUrl
    }
}

subprojects {

    group = "dev.gitlive"

    val nonDocumentationList = listOf("test-utils", "firebase-common", "firebase-common-internal")
    val skipDocumentation = nonDocumentationList.contains(project.name)
    if (!skipDocumentation) {
        apply(plugin = "org.jetbrains.dokka")
    }

    this.tasks.withType<DokkaTaskPartial>().configureEach {
        pluginConfiguration<DokkaBase, DokkaBaseConfiguration> {
            footerMessage = dokkaCopyrightMessage
            separateInheritedMembers = false
            homepageLink = dokkaHomepageUrl
        }
        dokkaSourceSets {
            configureEach {
                documentedVisibilities.set(setOf(DokkaConfiguration.Visibility.PUBLIC))
                includes.setFrom("documentation.md")

                sourceLink {
                    localDirectory.set(projectDir.resolve("src"))
                    remoteUrl.set(URL("$dokkaHomepageUrl/tree/master/${project.name}/src"))
                }
            }
            if (this.names.contains("jsMain")) {
                named("jsMain") {
                    perPackageOption {
                        // External files for JS should not be documented since they will not be available
                        matchingRegex.set(".*.externals.*")
                        suppress.set(true)
                    }
                }
            }
        }
    }

    apply(plugin = "com.adarshr.test-logger")
    apply(plugin = "org.jmailen.kotlinter")

    repositories {
        mavenLocal()
        google()
        mavenCentral()
    }

    tasks.withType<Sign>().configureEach {
        onlyIf { !project.gradle.startParameter.taskNames.any { "MavenLocal" in it } }
    }

    val skipPublishing = project.name == "test-utils" // skip publishing for test utils

    tasks {
        withType<Test> {
            testLogging {
                showExceptions = true
                exceptionFormat = TestExceptionFormat.FULL
                showStandardStreams = true
                showCauses = true
                showStackTraces = true
                events = setOf(
                    TestLogEvent.STARTED,
                    TestLogEvent.FAILED,
                    TestLogEvent.PASSED,
                    TestLogEvent.SKIPPED,
                    TestLogEvent.STANDARD_OUT,
                    TestLogEvent.STANDARD_ERROR
                )
            }
        }
    }

    afterEvaluate  {
        dependencies {
            "commonMainImplementation"(libs.kotlinx.coroutines.core)
            "androidMainImplementation"(libs.kotlinx.coroutines.play.services)
            // api, not implementation: the Firebase artifacts are declared with `api` and without a
            // version, so the BoM has to reach the api variant as well or a consumer resolving the
            // compile classpath has nothing to supply the version from.
            "androidMainApi"(platform(libs.firebase.bom))
            "commonTestImplementation"(kotlin("test-common"))
            "commonTestImplementation"(kotlin("test-annotations-common"))
            // Modules without a JVM target (firebase-dataconnect: firebase-java-sdk has no Data Connect) have no jvm configurations.
            val hasJvm = configurations.findByName("jvmMainApi") != null
            if (this@afterEvaluate.name != "firebase-crashlytics") {
                if (hasJvm) {
                    "jvmMainApi"(libs.gitlive.firebase.java.sdk)
                    "jvmMainApi"(libs.kotlinx.coroutines.play.services) {
                        exclude("com.google.android.gms")
                    }
                    "jvmTestImplementation"(kotlin("test-junit"))
                    "jvmTestImplementation"(libs.junit)
                }
                "jsTestImplementation"(kotlin("test-js"))
            }
            "androidInstrumentedTestImplementation"(kotlin("test-junit"))
            "androidUnitTestImplementation"(kotlin("test-junit"))
            "androidInstrumentedTestImplementation"(libs.junit)
            "androidInstrumentedTestImplementation"(libs.androidx.test.core)
            "androidInstrumentedTestImplementation"(libs.androidx.test.junit)
            "androidInstrumentedTestImplementation"(libs.androidx.test.runner)
        }
    }

    if (skipPublishing) return@subprojects

    apply(plugin = "maven-publish")
    apply(plugin = "signing")
}

tasks.withType<com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask> {

    fun isNonStable(version: String): Boolean {
        val stableKeyword = listOf("RELEASE", "FINAL", "GA").any { version.uppercase(java.util.Locale.ENGLISH).contains(it) }
        val versionMatch = "^[0-9,.v-]+(-r)?$".toRegex().matches(version)

        return (stableKeyword || versionMatch).not()
    }

    rejectVersionIf {
        isNonStable(candidate.version)
    }

    checkForGradleUpdate = true
    outputFormatter = "plain,html"
    outputDir = "build/dependency-reports"
    reportfileName = "dependency-updates"
}
// check for latest dependencies - ./gradlew dependencyUpdates -Drevision=release

tasks.register("devRunAllTests") {
    doLast {
        val gradleTasks = mutableListOf<List<String>>()
        gradleTasks.addAll(EmulatorJobsMatrix().getJvmTestTaskList(rootProject = rootProject))
        gradleTasks.addAll(EmulatorJobsMatrix().getJsTestTaskList(rootProject = rootProject))
        gradleTasks.addAll(EmulatorJobsMatrix().getWasmJsTestTaskList(rootProject = rootProject))
        gradleTasks.addAll(EmulatorJobsMatrix().getIosTestTaskList(rootProject = rootProject))
        gradleTasks.add(listOf("ciSdkManagerLicenses"))
        gradleTasks.addAll(EmulatorJobsMatrix().getEmulatorTaskList(rootProject = rootProject))
        gradleTasks.forEach {
            exec {
                executable = File(
                    project.rootDir,
                    if (Os.isFamily(Os.FAMILY_WINDOWS)) "gradlew.bat" else "gradlew",
                )
                    .also { it.setExecutable(true) }
                    .absolutePath
                args = it
                println("exec: ${this.commandLine.joinToString(separator = " ")}")
            }.apply { println("ExecResult: $this") }
        }
    }
}

tasks.register("ciJobsMatrixSetup") {
    doLast {
        EmulatorJobsMatrix().createMatrixJsonFiles(rootProject = rootProject)
    }
}

tasks.register("ciSdkManagerLicenses") {
    doLast {
        val sdkDirPath = getAndroidSdkPath(rootDir = rootDir)
        getSdkmanagerFile(rootDir = rootDir)?.let { sdkmanagerFile ->
            val yesInputStream = object : InputStream() {
                private val yesString = "y\n"
                private var counter = 0
                override fun read(): Int = yesString[counter % 2].also { counter++ }.code
            }
            exec {
                executable = sdkmanagerFile.absolutePath
                args = listOf("--list", "--sdk_root=$sdkDirPath")
                println("exec: ${this.commandLine.joinToString(separator = " ")}")
            }.apply { println("ExecResult: $this") }
            exec {
                executable = sdkmanagerFile.absolutePath
                args = listOf("--licenses", "--sdk_root=$sdkDirPath")
                standardInput = yesInputStream
                println("exec: ${this.commandLine.joinToString(separator = " ")}")
            }.apply { println("ExecResult: $this") }
        }
    }
}
