package dev.gitlive.notes.shared

import android.content.Context
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.test.TestResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The platform's name, for the note texts and the log. */
expect val platformName: String

/** The [Context] the sample's code takes; a real one on Android, the Firebase Kotlin SDK's stand-in elsewhere. */
expect val testContext: Context

/**
 * Initialises Firebase against the emulators as reachable from this platform, before the sample's own
 * [NotesFirebase.ensureInitialized] runs: the sample points at 10.0.2.2, the Android emulator's alias for the host, which
 * is right on Android and wrong everywhere else. Called once per test class.
 */
expect fun initializeFirebaseForTests()

/** Runs the flow with a real-time timeout: the snapshot listener and the Tasks complete from the SDK's own threads. */
expect fun runFlowTest(block: suspend CoroutineScope.() -> Unit): TestResult

/** Checks the outcome of asking Cloud Messaging for a token, which differs per platform. */
expect fun verifyMessagingToken(token: Result<String>)

/**
 * Runs the sample's shared code the way the app does, against the local Firebase emulators, on every platform the
 * shared module targets.
 */
class NotesFlowTest {

    @Test
    fun theNotesAppFlowRuns() = runFlowTest {
        initializeFirebaseForTests()
        val app = NotesFirebase.ensureInitialized(testContext)
        assertEquals(FirebaseApp.getInstance(), app) // equal, not the same object: the Firebase Kotlin SDK wraps the JS app on each call
        val text = "hello from $platformName"

        val session = NotesSession()
        val user = session.signIn()
        assertTrue(user.isAnonymous, "signs in anonymously")
        assertEquals(user.uid, session.user?.uid)

        val telemetry = NotesTelemetry(testContext)
        telemetry.identify(user)

        val repository = NotesRepository()
        val document = telemetry.traced("add_note") { repository.add(text).await() }
        telemetry.noteAdded(text.length)
        val loaded = repository.load(document.id)
        assertEquals(text, loaded?.text, "reads the note back through the @SerialName(\"note_text\") property")
        assertEquals(document.id, loaded?.id, "fills the @DocumentId property")
        assertNotNull(loaded?.createdAt, "the @ServerTimestamp is set by the server")

        repository.rename(document.id, "renamed on $platformName").await()
        assertEquals("renamed on $platformName", repository.load(document.id)?.text)

        val first = CompletableDeferred<List<Note>>()
        val registration = repository.listen({ if (!first.isCompleted) first.complete(it) }, { first.completeExceptionally(it) })
        val notes = first.await()
        registration.remove()
        val listed = notes.first { it.id == document.id }
        assertEquals("renamed on $platformName", listed.text)
        assertNotNull(repository.createdOn(listed), "createdOn is a kotlin.time.Instant")
        telemetry.notesListed(notes.size)

        val attachments = NoteAttachments()
        val url = attachments.uploadText(document.id, "note.txt", "renamed on $platformName")
        assertTrue("note.txt" in url, "download url $url names the file")
        assertEquals("renamed on $platformName", attachments.download(document.id, "note.txt").decodeToString())

        val echoed = NotesBackend().echo("ping")
        assertTrue("ping" in echoed, "the echo function returned $echoed")

        val settings = NotesSettings().load()
        assertTrue(settings.maxNoteLength > 0, "max_note_length is ${settings.maxNoteLength}")
        println("[$platformName] Remote Config: max_note_length=${settings.maxNoteLength} backend_greeting=${settings.greeting}")

        val messaging = NotesMessaging()
        messaging.enable()
        val token = runCatching { messaging.token() }
        println("[$platformName] Messaging token: ${token.getOrNull()?.take(8) ?: token.exceptionOrNull()}")
        verifyMessagingToken(token)

        telemetry.failed("$platformName test", IllegalStateException("recorded through Crashlytics"))

        val installationId = runCatching { telemetry.installationId() }
        println("[$platformName] Installation id: ${installationId.getOrNull()?.take(8) ?: installationId.exceptionOrNull()}")

        repository.delete(document.id).await()
        assertNull(repository.load(document.id))
        session.signOut()
        assertNull(session.user)
    }
}
