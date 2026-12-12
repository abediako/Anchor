
package edu.virginia.cs4720.fdu5py.data.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class BuddyCompletionRepository(
    private val db: FirebaseFirestore =
        FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth =
        FirebaseAuth.getInstance()
) {
    private fun uid(): String =
        auth.currentUser?.uid ?: error("Not signed in.")

    // Checks actual private progress before publishing a
    // completion record to a shared buddy session.
    suspend fun syncMyCompletion(session: BuddySession) {
        val myUid = uid()

        if (session.status != "accepted") return
        if (myUid !in session.members) return

        val progress = db.collection("users")
            .document(myUid)
            .collection("questProgress")
            .document(session.questId)
            .get()
            .await()

        if (progress.getString("status") != "completed") {
            return
        }

        val completionRef = db.collection("buddySessions")
            .document(session.id)
            .collection("completions")
            .document(myUid)

        // Don't overwrite an existing completion record.
        if (completionRef.get().await().exists()) return

        try {
            completionRef.set(
                mapOf(
                    "userId" to myUid,
                    "completedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            Log.w(
                "AnchorBuddy",
                "Could not sync buddy completion",
                e
            )
        }
    }

    // Called after quest completion or invitation acceptance.
    suspend fun syncMyCompletedSessions(
        questId: String? = null
    ) {
        val snapshot = db.collection("buddySessions")
            .whereArrayContains("members", uid())
            .get()
            .await()

        for (doc in snapshot.documents) {
            if (doc.getString("status") != "accepted") continue

            val sessionQuestId =
                doc.getString("questId") ?: continue

            if (questId != null && sessionQuestId != questId) {
                continue
            }

            val session = BuddySession(
                id = doc.id,
                questId = sessionQuestId,
                questTitle =
                    doc.getString("questTitle").orEmpty(),
                members = (doc.get("members") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty(),
                createdBy =
                    doc.getString("createdBy").orEmpty(),
                status = "accepted"
            )

            syncMyCompletion(session)
        }
    }

    // Watches a session's completion records.
    // Returns true only when both session members
    // have a completion document.
    fun observeBothCompleted(
        session: BuddySession
    ): Flow<Boolean> = callbackFlow {
        val listener = db.collection("buddySessions")
            .document(session.id)
            .collection("completions")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val completedUserIds = snapshot
                    ?.documents
                    ?.map { it.id }
                    ?.toSet()
                    .orEmpty()

                trySend(
                    session.members.size == 2 &&
                            session.members.all {
                                it in completedUserIds
                            }
                )
            }

        awaitClose {
            listener.remove()
        }
    }
}
