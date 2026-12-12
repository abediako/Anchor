
package edu.virginia.cs4720.fdu5py.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import edu.virginia.cs4720.fdu5py.data.model.ChatMessage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class MessageRepository(
    private val db: FirebaseFirestore =
        FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth =
        FirebaseAuth.getInstance()
) {
    private fun currentUid(): String =
        auth.currentUser?.uid
            ?: error("You must be signed in.")

    private fun messagesRef(sessionId: String) =
        db.collection("buddySessions")
            .document(sessionId)
            .collection("messages")

    suspend fun sendMessage(
        sessionId: String,
        text: String
    ) {
        val uid = currentUid()
        val messageText = text.trim()

        require(messageText.isNotEmpty()) {
            "Message cannot be empty."
        }

        require(messageText.length <= 1000) {
            "Message is too long."
        }

        val message = mapOf(
            "senderId" to uid,
            "text" to messageText,
            "sentAt" to FieldValue.serverTimestamp()
        )

        messagesRef(sessionId)
            .add(message)
            .await()
    }

    fun observeMessages(
        sessionId: String
    ): Flow<List<ChatMessage>> = callbackFlow {

        val registration = messagesRef(sessionId)
            .orderBy(
                "sentAt",
                Query.Direction.ASCENDING
            )
            .limitToLast(100)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val messages = snapshot?.documents
                    ?.map { doc ->
                        ChatMessage(
                            id = doc.id,
                            senderId = doc.getString(
                                "senderId"
                            ).orEmpty(),
                            text = doc.getString(
                                "text"
                            ).orEmpty(),
                            sentAt = doc.getTimestamp(
                                "sentAt"
                            )
                        )
                    }
                    .orEmpty()

                trySend(messages)
            }

        awaitClose {
            registration.remove()
        }
    }
}
