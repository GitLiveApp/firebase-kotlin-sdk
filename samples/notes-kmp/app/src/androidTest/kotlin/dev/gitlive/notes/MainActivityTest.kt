package dev.gitlive.notes

import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/**
 * Launches the app on the device against the Firebase emulators (reached on 10.0.2.2), waits for it to sign in, adds a
 * note through the UI and waits for the note to come back through the snapshot listener, then calls the backend.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @Test
    fun signsInAddsANoteAndCallsTheBackend() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val status = scenario.awaitText("status") { it.startsWith("Signed in as") || it.startsWith("Start-up failed") }
            assertTrue("the app signed in: $status", status.startsWith("Signed in as"))

            scenario.onActivity { activity ->
                activity.view<EditText>().setText("hello from the Android app")
                activity.view<Button> { it.text == "Add note" }.performClick()
            }
            val added = scenario.awaitText("status") { it.startsWith("Added ") || it.startsWith("Adding failed") }
            assertTrue("the note was added with its attachment: $added", added.startsWith("Added ") && "note.txt" in added)
            val list = scenario.awaitText("list") { "hello from the Android app" in it }
            assertTrue("the listener delivered the note with its server timestamp: $list", "saving…" !in list)

            scenario.onActivity { activity -> activity.view<Button> { it.text == "Call backend" }.performClick() }
            val backend = scenario.awaitText("status") { it.startsWith("Backend") }
            assertTrue("the echo function answered: $backend", backend.startsWith("Backend says: "))
        }
    }

    /** Polls the activity's status or notes text until [predicate] holds, failing the test if two minutes pass first. */
    private fun ActivityScenario<MainActivity>.awaitText(which: String, predicate: (String) -> Boolean): String {
        val deadline = System.nanoTime() + TimeUnit.MINUTES.toNanos(2)
        var last = ""
        while (System.nanoTime() < deadline) {
            onActivity { activity ->
                // The status is the first TextView after the buttons, the notes list the second.
                val texts = activity.views<TextView>().filterNot { it is EditText || it is Button }
                last = (if (which == "status") texts[0] else texts[1]).text.toString()
            }
            if (predicate(last)) return last
            Thread.sleep(500)
        }
        throw AssertionError("the $which text did not change as expected within two minutes, last seen: $last")
    }

    private inline fun <reified V : View> MainActivity.view(noinline matches: (V) -> Boolean = { true }): V = views<V>().first(matches)

    private inline fun <reified V : View> MainActivity.views(): List<V> = descendants(findViewById(android.R.id.content)).filterIsInstance<V>()

    private fun descendants(view: View): List<View> =
        listOf(view) + if (view is ViewGroup) (0 until view.childCount).flatMap { descendants(view.getChildAt(it)) } else emptyList()
}
