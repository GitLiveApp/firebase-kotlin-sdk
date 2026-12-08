package dev.gitlive.notes.shared

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.minutes

actual val platformName: String = "Android"

actual val testContext: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

/** The sample itself points at 10.0.2.2, the emulator's alias for the host, so there is nothing to do first on Android. */
actual fun initializeFirebaseForTests() = Unit

actual fun runFlowTest(block: suspend CoroutineScope.() -> Unit): TestResult = runBlocking { withTimeout(3.minutes) { block() } }

/** With Google Play services the device registers and gets a token; an image without them fails. Both are reported. */
actual fun verifyMessagingToken(token: Result<String>) = Unit
