package dev.gitlive.notes.shared

import android.app.Application
import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.FirebasePlatform
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.withTimeout
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

actual val platformName: String = "the JVM"

private const val HOST = "127.0.0.1"

actual val testContext: Context by lazy {
    Application().also {
        // firebase-java-sdk needs the platform (its key-value store and log) before the first FirebaseApp.
        FirebasePlatform.initializeFirebasePlatform(object : FirebasePlatform() {
            val storage = mutableMapOf<String, String>()
            override fun store(key: String, value: String) = storage.set(key, value)
            override fun retrieve(key: String) = storage[key]
            override fun clear(key: String) {
                storage.remove(key)
            }
            override fun log(msg: String) = println(msg)
        })
    }
}

actual fun initializeFirebaseForTests() {
    if (FirebaseApp.getApps(testContext).isNotEmpty()) return
    FirebaseApp.initializeApp(
        testContext,
        FirebaseOptions.Builder()
            .setApiKey("AIzaSyCK87dcMFhzCz_kJVs2cT2AVlqOTLuyWV0")
            .setApplicationId("1:846484016111:android:4c0dd0b6c0d4e1b8")
            .setProjectId("fir-kotlin-sdk")
            .setStorageBucket("fir-kotlin-sdk.appspot.com")
            .setGcmSenderId("846484016111")
            .build(),
    )
    FirebaseAuth.getInstance().useEmulator(HOST, 9099)
    FirebaseFirestore.getInstance().useEmulator(HOST, 8080)
    FirebaseStorage.getInstance().useEmulator(HOST, 9199)
    FirebaseFunctions.getInstance().useEmulator(HOST, 5001)
    // The Storage emulator sends lower-case upload headers, which the Android Storage code cannot find in the JDK's
    // case-sensitive header map (same workaround as the SDK's own JVM storage tests).
    CaseInsensitiveResponseHeaders.install()
}

actual fun runFlowTest(block: suspend CoroutineScope.() -> Unit): TestResult = runBlocking { withTimeout(3.minutes) { block() } }

/** firebase-java-sdk has no device registration, so Cloud Messaging is unsupported on the JVM by design. */
actual fun verifyMessagingToken(token: Result<String>) {
    assertTrue(token.exceptionOrNull() is UnsupportedOperationException, "Cloud Messaging is unsupported on the JVM: $token")
}
