
package edu.virginia.cs4720.fdu5py.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import edu.virginia.cs4720.fdu5py.data.model.Quest
import edu.virginia.cs4720.fdu5py.data.model.QuestProgress
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class QuestProgressRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private fun uid(): String =
        auth.currentUser?.uid ?: error("Not signed in.")

    private fun progressRef(questId: String) =
        db.collection("users")
            .document(uid())
            .collection("questProgress")
            .document(questId)

    suspend fun getProgress(questId: String): QuestProgress? {
        val snapshot = progressRef(questId).get().await()
        return snapshot.toObject(QuestProgress::class.java)
    }


    fun observeProgress(
        questId: String
    ): Flow<QuestProgress?> = callbackFlow {
        val listener = progressRef(questId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                try {
                    val progress = snapshot
                        ?.takeIf { it.exists() }
                        ?.toObject(QuestProgress::class.java)

                    trySend(progress)
                } catch (e: Exception) {
                    close(e)
                }
            }

        awaitClose {
            listener.remove()
        }
    }


    suspend fun checkIn(quest: Quest) {
        require(quest.requiresLocation) {
            "This quest does not require check-in."
        }

        val ref = progressRef(quest.id)
        val userId = uid()

        db.runTransaction { transaction ->
            val previous = transaction.get(ref)

            if (previous.exists()) {
                error("You have already checked in.")
            }

            transaction.set(
                ref,
                mapOf(
                    "id" to quest.id,
                    "questId" to quest.id,
                    "userId" to userId,
                    "status" to "checked_in",
                    "checkedInAt" to FieldValue.serverTimestamp(),
                    "completedAt" to null
                )
            )
        }.await()
    }

    suspend fun completeQuest(quest: Quest) {
        val ref = progressRef(quest.id)
        val userId = uid()

        db.runTransaction { transaction ->
            val previous = transaction.get(ref)

            if (previous.exists() &&
                previous.getString("status") == "completed") {
                error("Quest is already completed.")
            }

            if (quest.requiresLocation) {
                if (!previous.exists() ||
                    previous.getString("status") != "checked_in") {
                    error("Check in before completing this quest.")
                }

                transaction.update(
                    ref,
                    mapOf(
                        "status" to "completed",
                        "completedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                if (previous.exists()) {
                    error("Unexpected quest progress state.")
                }

                transaction.set(
                    ref,
                    mapOf(
                        "id" to quest.id,
                        "questId" to quest.id,
                        "userId" to userId,
                        "status" to "completed",
                        "checkedInAt" to null,
                        "completedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()
        try {
            val interestRef = db.collection("quests")
                .document(quest.id)
                .collection("buddyInterest")
                .document(userId)

            interestRef.delete().await()

        } catch (e: Exception) {
            android.util.Log.w(
                "AnchorBuddy",
                "Quest completed, but buddy interest cleanup failed",
                e
            )
        }

        try {
            BuddyCompletionRepository(db, auth)
                .syncMyCompletedSessions(quest.id)
        } catch (e: Exception) {
            android.util.Log.w(
                "AnchorBuddy",
                "Quest completed, but buddy completion sync failed",
                e
            )
        }


        try {
            GoalRepository(db, auth)
                .syncQuestCredit(quest.id)
        } catch (e: Exception) {
            android.util.Log.w(
                "AnchorGoals",
                "Quest completed, but goal synchronization failed",
                e
            )
        }


    }
}
