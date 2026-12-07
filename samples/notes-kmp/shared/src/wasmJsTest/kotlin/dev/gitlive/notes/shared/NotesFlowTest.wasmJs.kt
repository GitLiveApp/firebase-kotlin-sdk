package dev.gitlive.notes.shared

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

actual val platformName: String = "wasmJs"

private const val HOST = "127.0.0.1"

actual val testContext: Context = Context()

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
}

actual fun runFlowTest(block: suspend CoroutineScope.() -> Unit): TestResult = runTest(timeout = 3.minutes) { block() }

/** A web page gets a token through a service worker with a VAPID key; the test page has neither, so the request fails. */
actual fun verifyMessagingToken(token: Result<String>) {
    assertTrue(token.isFailure, "no service worker in the test page: $token")
}
