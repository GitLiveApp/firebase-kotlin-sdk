// Ported from the Android sample; only the stream upload changed.
package dev.gitlive.notes.shared

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import com.google.firebase.storage.UploadTask
import com.google.firebase.storage.putStream
import kotlinx.coroutines.tasks.await
import kotlinx.io.RawSource

/** Files attached to notes, in Cloud Storage under `users/{uid}/notes/{noteId}/`. */
class NoteAttachments(
    private val storage: FirebaseStorage = FirebaseStorage.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
    private fun reference(noteId: String, name: String): StorageReference =
        storage.reference.child("users/${auth.currentUser?.uid ?: "anonymous"}/notes/$noteId/$name")

    suspend fun uploadText(noteId: String, name: String, text: String): String {
        val reference = reference(noteId, name)
        reference.putBytes(text.encodeToByteArray()).await()
        return reference.getDownloadUrl().await().toString()
    }

    fun upload(noteId: String, name: String, source: RawSource): UploadTask = reference(noteId, name).putStream(source)

    suspend fun download(noteId: String, name: String): ByteArray = reference(noteId, name).getBytes(ONE_MEGABYTE).await()

    private companion object {
        const val ONE_MEGABYTE = 1024L * 1024
    }
}
