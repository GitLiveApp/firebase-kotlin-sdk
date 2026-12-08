// Ported from the Android sample: the Firebase Kotlin SDK maps a @Serializable class with kotlinx.serialization on every platform.
package dev.gitlive.notes.shared

import com.google.firebase.Timestamp
import com.google.firebase.serialization.DocumentId
import com.google.firebase.serialization.ServerTimestamp
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class Note(
    @DocumentId var id: String = "",
    @SerialName("note_text") var text: String = "",
    @ServerTimestamp @Contextual var createdAt: Timestamp? = null,
    @Transient var isDraft: Boolean = false,
)
