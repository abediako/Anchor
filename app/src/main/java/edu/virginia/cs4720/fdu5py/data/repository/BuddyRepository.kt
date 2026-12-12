
package edu.virginia.cs4720.fdu5py.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import com.google.firebase.firestore.ListenerRegistration

data class BuddySession(
    val id: String = "",
    val questId: String = "",
    val questTitle: String = "",
    val members: List<String> = emptyList(),
    val createdBy: String = "",
    val status: String = "pending"
)

class BuddyRepository(
    private val db: FirebaseFirestore =
        FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth =
        FirebaseAuth.getInstance()
) {
    private fun currentUid(): String =
        auth.currentUser?.uid
            ?: error("You must be signed in.")

    suspend fun sendInvite(
        questId: String,
        questTitle: String,
        username: String
    ) {
        val senderUid = currentUid()
        val progress = db.collection("users")
            .document(senderUid)
            .collection("questProgress")
            .document(questId)
            .get()
            .await()

        require(progress.getString("status") != "completed") {
            "You cannot invite a buddy after completing this quest."
        }
        val handle = username.trim()
            .removePrefix("@")
            .lowercase()

        require(handle.isNotBlank()) {
            "Enter a username."
        }

        val handleDocument = db.collection("usernames")
            .document(handle)
            .get()
            .await()

        val recipientUid =
            handleDocument.getString("uid")
                ?: error("Username not found.")

        require(recipientUid != senderUid) {
            "You cannot invite yourself."
        }

        val invite = mapOf(
            "questId" to questId,
            "questTitle" to questTitle,
            "members" to listOf(senderUid, recipientUid),
            "createdBy" to senderUid,
            "status" to "pending",
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.collection("buddySessions")
            .add(invite)
            .await()
    }

    suspend fun getSessions(): List<BuddySession> {
        val uid = currentUid()

        val snapshot = db.collection("buddySessions")
            .whereArrayContains("members", uid)
            .get()
            .await()

        return snapshot.documents.map { doc ->
            BuddySession(
                id = doc.id,
                questId = doc.getString("questId").orEmpty(),
                questTitle =
                    doc.getString("questTitle").orEmpty(),
                members = (doc.get("members") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty(),
                createdBy =
                    doc.getString("createdBy").orEmpty(),
                status =
                    doc.getString("status") ?: "pending"
            )
        }
    }


    suspend fun respondToInvite(
        sessionId: String,
        accept: Boolean
    ) {
        val uid = currentUid()

        val sessionRef = db.collection("buddySessions")
            .document(sessionId)

        val session = sessionRef.get().await()

        require(session.exists()) {
            "Invitation not found."
        }

        val members = (session.get("members") as? List<*>)
            ?.filterIsInstance<String>()
            .orEmpty()

        require(members.size == 2 && members[1] == uid) {
            "Only the invited user can respond."
        }

        require(session.getString("status") == "pending") {
            "This invitation has already been answered."
        }

        if (accept) {
            val questId = session.getString("questId")
                ?: error("Quest ID is missing.")

            val progress = db.collection("users")
                .document(uid)
                .collection("questProgress")
                .document(questId)
                .get()
                .await()

            if (progress.getString("status") == "completed") {
                sessionRef.update(
                    "status", "already_completed"
                ).await()
                return
            }
        }


        sessionRef.update(
            "status",
            if (accept) "accepted" else "declined"
        ).await()

        if (accept) {
            try {
                BuddyCompletionRepository(db, auth)
                    .syncMyCompletedSessions(
                        session.getString("questId")
                    )
            } catch (e: Exception) {
                android.util.Log.w(
                    "AnchorBuddy",
                    "Invitation accepted, but completion sync failed",
                    e
                )
            }
        }

    }

    suspend fun markAlreadyCompleted(sessionId: String) {
        val uid = currentUid()

        val sessionRef = db.collection("buddySessions")
            .document(sessionId)

        val session = sessionRef.get().await()

        require(session.exists()) {
            "Invitation not found."
        }

        val members = (session.get("members") as? List<*>)
            ?.filterIsInstance<String>()
            .orEmpty()

        require(members.size == 2 && members[1] == uid) {
            "Only the invited user can respond."
        }

        require(session.getString("status") == "pending") {
            "This invitation has already been answered."
        }

        val questId = session.getString("questId")
            ?: error("Quest ID is missing.")

        val progress = db.collection("users")
            .document(uid)
            .collection("questProgress")
            .document(questId)
            .get()
            .await()

        require(progress.getString("status") == "completed") {
            "You haven't completed this quest yet."
        }

        sessionRef.update(
            "status", "already_completed"
        ).await()
    }


    fun listenToSessions(
        onUpdate: (List<BuddySession>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        val uid = com.google.firebase.auth.FirebaseAuth
            .getInstance()
            .currentUser?.uid
            ?: throw IllegalStateException("Not signed in")

        return com.google.firebase.firestore.FirebaseFirestore
            .getInstance()
            .collection("buddySessions")
            .whereArrayContains("members", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                val sessions = snapshot?.documents
                    ?.map { doc ->
                        BuddySession(
                            id = doc.id,
                            questId = doc.getString("questId").orEmpty(),
                            questTitle = doc.getString("questTitle").orEmpty(),
                            members = (doc.get("members") as? List<*>)
                                ?.filterIsInstance<String>()
                                .orEmpty(),
                            createdBy = doc.getString("createdBy").orEmpty(),
                            status = doc.getString("status").orEmpty()
                        )
                    }
                    .orEmpty()

                onUpdate(sessions)
            }
    }


}


