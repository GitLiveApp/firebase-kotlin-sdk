// Ported from the Android sample; only the timeout changed.
package dev.gitlive.notes.shared

import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.setTimeout
import kotlinx.coroutines.tasks.await
import kotlin.time.Duration.Companion.seconds

/** The app's Cloud Functions; `echo` returns what it is sent. */
class NotesBackend(private val functions: FirebaseFunctions = FirebaseFunctions.getInstance()) {

    suspend fun echo(text: String): String {
        val callable = functions.getHttpsCallable("echo")
        callable.setTimeout(30.seconds)
        val result = callable.call(mapOf("text" to text)).await()
        return result.data.toString()
    }
}
