// Ported from the Android sample; only the XML defaults changed.
package dev.gitlive.notes.shared

import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.tasks.await

/** Remote Config values, with defaults in code. */
class NotesSettings(private val remoteConfig: FirebaseRemoteConfig = FirebaseRemoteConfig.getInstance()) {

    suspend fun load(): NotesSettings {
        remoteConfig.setConfigSettingsAsync(FirebaseRemoteConfigSettings.Builder().setMinimumFetchIntervalInSeconds(0).build()).await()
        remoteConfig.setDefaultsAsync(mapOf("max_note_length" to 280L, "backend_greeting" to "Hello from the defaults")).await()
        remoteConfig.fetchAndActivate().await()
        return this
    }

    val maxNoteLength: Long get() = remoteConfig.getLong("max_note_length")

    val greeting: String get() = remoteConfig.getString("backend_greeting")
}
