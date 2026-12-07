package dev.gitlive.notes.shared

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import platform.Foundation.NSDate
import platform.Foundation.NSDefaultRunLoopMode
import platform.Foundation.NSRunLoop
import platform.Foundation.create
import platform.Foundation.runMode
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

actual val platformName: String = "iOS"

/**
 * Diagnostic: Firebase Auth keeps the user in the data-protection keychain, which the simulator grants only to a binary
 * with keychain entitlements. Prints the bundle identifier the process has and the result of a direct keychain write,
 * with and without the data-protection flag, so a keychain failure in the flow can be read.
 */
@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
private fun probeKeychain() {
    println("[iOS] bundle identifier: ${platform.Foundation.NSBundle.mainBundle.bundleIdentifier}")
    for (dataProtection in listOf(false, true)) {
        val data = "x".encodeToByteArray().let { bytes ->
            bytes.usePinned { platform.Foundation.NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
        }
        // The Security framework's key constants, as their string values.
        val query = mutableMapOf<Any?, Any?>("class" to "genp", "acct" to "notes-probe", "svce" to "notes-probe", "v_Data" to data)
        if (dataProtection) query["nleg"] = true
        val dictionary = platform.CoreFoundation.CFBridgingRetain(query) as platform.CoreFoundation.CFDictionaryRef
        platform.Security.SecItemDelete(dictionary)
        val status = platform.Security.SecItemAdd(dictionary, null)
        platform.CoreFoundation.CFRelease(dictionary)
        println("[iOS] SecItemAdd(dataProtection=$dataProtection) = $status")
    }
}

// The simulator shares the Mac's network, so the emulators are on localhost.
private const val HOST = "127.0.0.1"

actual val testContext: Context = Context()

actual fun initializeFirebaseForTests() {
    if (FirebaseApp.getApps(testContext).isNotEmpty()) return
    probeKeychain()
    FirebaseApp.initializeApp(
        testContext,
        FirebaseOptions.Builder()
            .setApiKey("AIzaSyCK87dcMFhzCz_kJVs2cT2AVlqOTLuyWV0")
            .setApplicationId("1:846484016111:ios:dd1f6688bad7af768c841a")
            .setProjectId("fir-kotlin-sdk")
            .setStorageBucket("fir-kotlin-sdk.appspot.com")
            .setGcmSenderId("846484016111")
            .build(),
    )
    FirebaseAuth.getInstance().useEmulator(HOST, 9099)
    FirebaseFirestore.getInstance().useEmulator(HOST, 8080)
    FirebaseStorage.getInstance().useEmulator(HOST, 9199)
    FirebaseFunctions.getInstance().useEmulator(HOST, 5001)
}

/**
 * The Firebase iOS SDK delivers its callbacks on the main queue, which a test blocked in runBlocking would never drain,
 * so the flow runs on the main scope while the main run loop is pumped until it completes (as the SDK's own tests do).
 */
actual fun runFlowTest(block: suspend CoroutineScope.() -> Unit): TestResult = runBlocking {
    val run = MainScope().async { withTimeout(3.minutes) { block() } }
    while (run.isActive) {
        NSRunLoop.mainRunLoop.runMode(NSDefaultRunLoopMode, beforeDate = NSDate.create(timeInterval = 0.1, sinceDate = NSDate()))
        yield()
    }
    run.await()
}

/** The simulator has no APNs token, so Cloud Messaging cannot register and the request fails. */
actual fun verifyMessagingToken(token: Result<String>) {
    assertTrue(token.isFailure, "no APNs token on the simulator: $token")
}
