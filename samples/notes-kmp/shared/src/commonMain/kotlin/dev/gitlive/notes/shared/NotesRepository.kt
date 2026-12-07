// Ported from the Android sample; only the lines its KMP comments marked changed.
package dev.gitlive.notes.shared

import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.serialization.toObject
import com.google.firebase.serialization.toObjects
import com.google.firebase.serialization.addData
import com.google.firebase.serialization.setData
import com.google.firebase.toKotlinInstant
import kotlinx.coroutines.tasks.await
import kotlin.time.Instant

/** The notes of the signed-in user in Cloud Firestore, under `users/{uid}/notes`. */
class NotesRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
    val notes: CollectionReference
        get() = firestore.collection("users").document(auth.currentUser?.uid ?: "anonymous").collection("notes")

    fun add(text: String): Task<DocumentReference> = notes.addData(Note(text = text))

    fun save(note: Note): Task<Nothing?> = notes.document(note.id).setData(note)

    fun rename(id: String, text: String) = notes.document(id).update("note_text", text, "updated_at", FieldValue.serverTimestamp())

    fun delete(id: String) = notes.document(id).delete()

    suspend fun load(id: String): Note? = notes.document(id).get().await().toObject<Note>()

    fun listen(onNotes: (List<Note>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration =
        notes.orderBy("createdAt", Query.Direction.DESCENDING).addSnapshotListener { snapshot, error ->
            if (error != null) onError(error) else onNotes(snapshot!!.toObjects<Note>())
        }

    fun createdOn(note: Note): Instant? = note.createdAt?.toKotlinInstant()
}
