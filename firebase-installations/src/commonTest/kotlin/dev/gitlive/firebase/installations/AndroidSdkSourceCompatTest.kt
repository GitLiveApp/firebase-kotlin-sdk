@file:Suppress("DEPRECATION")

package dev.gitlive.firebase.installations

import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.TaskCompletionSource
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.Timestamp
import com.google.firebase.initialize
import com.google.firebase.app
import com.google.firebase.deleteApp
import com.google.firebase.installations.FirebaseInstallations
import com.google.firebase.installations.InstallationTokenResult
import com.google.firebase.installations.installations
import com.google.firebase.toKotlinInstant
import com.google.firebase.installations.internal.FidListener
import com.google.firebase.installations.internal.FidListenerHandle
import dev.gitlive.firebase.runTest
import kotlinx.coroutines.tasks.await
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * Exercises the `com.google.firebase` layer exactly as Android app code would (Task API, static accessors, listeners,
 * the `Context`-taking members with the platform's [context]), on every platform, including the multiplatform
 * `FirebaseOptions(...)` and `deleteApp()` additions.
 */
@IgnoreForAndroidUnitTest
class AndroidSdkSourceCompatTest {

    @BeforeTest
    fun initializeFirebase() {
        if (FirebaseApp.getApps(context).isEmpty()) {
            Firebase.initialize(
                context,
                FirebaseOptions(
                    applicationId = "1:846484016111:ios:dd1f6688bad7af768c841a",
                    apiKey = "AIzaSyCK87dcMFhzCz_kJVs2cT2AVlqOTLuyWV0",
                    databaseUrl = "https://fir-kotlin-sdk.firebaseio.com",
                    storageBucket = "fir-kotlin-sdk.appspot.com",
                    projectId = "fir-kotlin-sdk",
                    gcmSenderId = "846484016111",
                    authDomain = "fir-kotlin-sdk.firebaseapp.com",
                ),
            )
        }
    }

    @Test
    fun testFirebaseApp() {
        val app = FirebaseApp.getInstance()
        assertEquals(FirebaseApp.DEFAULT_APP_NAME, app.name)
        assertEquals("fir-kotlin-sdk", app.options.projectId)
        assertEquals(app, Firebase.app)
        assertEquals(app, FirebaseApp.getInstance(FirebaseApp.DEFAULT_APP_NAME))
        assertTrue(app in FirebaseApp.getApps(context))
        assertNotNull(app.getApplicationContext())
        assertEquals("fir-kotlin-sdk", app.options.projectId)
    }

    // Whether a default configuration exists depends on the test host; when it does its options must be usable.
    @Test
    @IgnoreForJvm
    fun testOptionsFromResource() {
        FirebaseOptions.fromResource(context)?.let { assertTrue(it.applicationId.isNotBlank()) }
    }

    @Test
    fun testInitializeNamedApp() = runTest {
        val options = FirebaseOptions.Builder(FirebaseApp.getInstance().options).build()
        val app = Firebase.initialize(context, options, "compat")
        assertEquals("compat", app.name)
        assertEquals(app, FirebaseApp.getInstance("compat"))
        assertEquals(options.projectId, app.options.projectId)
        app.deleteApp().await()
        assertTrue(FirebaseApp.getApps(context).none { it.name == "compat" })
        val other = FirebaseApp.initializeApp(context, options, "compatStatic")
        assertEquals("compatStatic", other.name)
        assertTrue(other in FirebaseApp.getApps(context))
        other.deleteApp().await()
    }

    @Test
    fun testTimestamp() {
        val timestamp = Timestamp(1_700_000_000, 500)
        assertEquals(1_700_000_000, timestamp.seconds)
        assertEquals(500, timestamp.nanoseconds)
        assertEquals(0, timestamp.compareTo(Timestamp(1_700_000_000, 500)))
        assertTrue(timestamp < Timestamp(1_700_000_000, 501))
        assertTrue(timestamp < Timestamp.now())
        val instant = Instant.fromEpochSeconds(1_700_000_000, 500)
        assertEquals(timestamp, Timestamp(instant))
        assertEquals(instant, timestamp.toKotlinInstant())
        FirebaseApp.getInstance().setAutomaticResourceManagementEnabled(true)
    }

    @Test
    fun testGetIdWithTask() = runTest {
        val installations: FirebaseInstallations = FirebaseInstallations.getInstance()
        val task: Task<String> = installations.getId()
        val id = task.await()
        assertTrue(id.isNotBlank())
        assertTrue(task.isComplete)
        assertTrue(task.isSuccessful)
        assertEquals(id, task.result)
        assertEquals(id, Firebase.installations.getId().await())
        assertEquals(id, Firebase.installations(FirebaseApp.getInstance()).getId().await())
    }

    @Test
    fun testGetTokenWithListener() = runTest {
        val source = TaskCompletionSource<InstallationTokenResult>()
        FirebaseInstallations.getInstance().getToken(false)
            .addOnSuccessListener { source.setResult(it) }
            .addOnFailureListener { source.setException(it) }
        val result = source.task.await()
        assertTrue(result.token.isNotBlank())
    }

    @Test
    fun testRegisterFidListener() = runTest {
        val changes = mutableListOf<String>()
        val handle: FidListenerHandle = FirebaseInstallations.getInstance().registerFidListener(FidListener { changes += it })
        assertNotNull(handle)
        handle.unregister()
        handle.unregister() // a no-op after the first call, as on Android
        assertTrue(changes.isEmpty())
    }

    @Test
    fun testTaskCompletionSource() = runTest {
        val source = TaskCompletionSource<Int>()
        // On Android the listener is posted to the main thread, so wait for it rather than assuming it has run.
        val completed = TaskCompletionSource<Task<Int>>()
        source.task.addOnCompleteListener(OnCompleteListener { completed.setResult(it) })
        source.setResult(42)
        assertEquals(42, source.task.await())
        assertEquals(42, completed.task.await().result)

        val failing = TaskCompletionSource<Int>()
        failing.setException(IllegalStateException("boom"))
        assertFailsWith<IllegalStateException> { failing.task.await() }
        assertEquals("boom", failing.task.exception?.message)

        val chained = source.task.continueWith { it.result + 1 }.onSuccessTask { TaskCompletionSource<String>().apply { setResult("$it") }.task }
        assertEquals("43", chained.await())
    }
}
