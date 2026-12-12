
package edu.virginia.cs4720.fdu5py.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import edu.virginia.cs4720.fdu5py.data.model.Goal
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class GoalRepository(
    private val db: FirebaseFirestore =
        FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth =
        FirebaseAuth.getInstance()
) {
    private fun goalsCollection() =
        db.collection("users")
            .document(
                auth.currentUser?.uid
                    ?: error("User is not signed in")
            )
            .collection("goals")

    suspend fun getGoals(): List<Goal> {
        val snapshot = goalsCollection()
            .get()
            .await()

        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(Goal::class.java)
                ?.copy(id = doc.id)
        }.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    suspend fun createGoal(
        title: String,
        description: String,
        category: String,
        targetCount: Int
    ) {
        require(title.isNotBlank()) {
            "Goal title cannot be empty."
        }
        require(targetCount in 1..100) {
            "Target must be between 1 and 100."
        }
        require(category in listOf(
            "social", "outdoors", "creative", "mindful"
        )) {
            "Choose a valid category."
        }

        val goalRef = goalsCollection().document()

        goalRef.set(
            mapOf(
                "id" to goalRef.id,
                "title" to title.trim(),
                "description" to description.trim(),
                "category" to category,
                "targetCount" to targetCount,
                "completedCount" to 0,
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "completedAt" to null
            )
        ).await()
    }


    suspend fun ensureStarterGoals() {
        val goals = goalsCollection()

        val starters = listOf(
            Triple(
                "starter_outdoors",
                "Get outside",
                "Spend time outside three times this week."
            ),
            Triple(
                "starter_social",
                "Connect with someone",
                "Reach out or start a conversation with someone."
            ),
            Triple(
                "starter_mindful",
                "Take a mindful break",
                "Put your phone away and take time for yourself."
            )
        )

        db.runTransaction { transaction ->
            // Firestore transaction reads must come before writes.
            val refsAndSnapshots = starters.map { starter ->
                val ref = goals.document(starter.first)
                ref to transaction.get(ref)
            }

            refsAndSnapshots.forEachIndexed { index, pair ->
                val (ref, snapshot) = pair

                if (!snapshot.exists()) {
                    val starter = starters[index]

                    val category = when (starter.first) {
                        "starter_outdoors" -> "outdoors"
                        "starter_social" -> "social"
                        else -> "mindful"
                    }

                    val target = when (starter.first) {
                        "starter_social" -> 2
                        else -> 3
                    }

                    transaction.set(
                        ref,
                        mapOf(
                            "id" to ref.id,
                            "title" to starter.second,
                            "description" to starter.third,
                            "category" to category,
                            "targetCount" to target,
                            "completedCount" to 0,
                            "completed" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "completedAt" to null
                        )
                    )
                }
            }
        }.await()
    }


    suspend fun incrementProgress(goalId: String) {
        val goalRef = goalsCollection().document(goalId)

        db.runTransaction { transaction ->
            val snapshot = transaction.get(goalRef)

            if (!snapshot.exists()) {
                error("Goal not found.")
            }

            val current = snapshot
                .getLong("completedCount")?.toInt() ?: 0

            val target = snapshot
                .getLong("targetCount")?.toInt() ?: 1

            if (current >= target) {
                error("Goal is already complete.")
            }

            val newCount = current + 1
            val isComplete = newCount >= target

            val changes = mutableMapOf<String, Any>(
                "completedCount" to newCount,
                "completed" to isComplete
            )

            if (isComplete) {
                changes["completedAt"] =
                    FieldValue.serverTimestamp()
            }

            transaction.update(goalRef, changes)
        }.await()
    }


    private fun userDocument() =
        db.collection("users")
            .document(
                auth.currentUser?.uid
                    ?: error("User is not signed in")
            )

    private fun questLinkRef(questId: String) =
        userDocument()
            .collection("questGoalLinks")
            .document(questId)

    private fun questProgressRef(questId: String) =
        userDocument()
            .collection("questProgress")
            .document(questId)



    suspend fun getLinkedGoalId(questId: String): String? {
        val snapshot = questLinkRef(questId)
            .get()
            .await()

        return snapshot.getString("goalId")
    }


    // Link a quest to one goal.
// If the quest is already completed, credit it immediately.
    suspend fun linkQuestToGoal(
        questId: String,
        goalId: String
    ) {
        require(questId.isNotBlank() && goalId.isNotBlank())

        val linkRef = questLinkRef(questId)
        val goalRef = goalsCollection().document(goalId)
        val progressRef = questProgressRef(questId)

        db.runTransaction { transaction ->
            val link = transaction.get(linkRef)
            val goal = transaction.get(goalRef)
            val progress = transaction.get(progressRef)

            if (!goal.exists()) error("Goal not found.")

            val previousGoalId = link.getString("goalId")
            val alreadyCredited = link.getBoolean("credited") == true

            if (alreadyCredited && previousGoalId != goalId) {
                error("This quest has already contributed to a goal.")
            }

            val creditedIds = (goal.get("creditedQuestIds")
                    as? List<*>)
                ?.filterIsInstance<String>()
                .orEmpty()

            val count =
                goal.getLong("completedCount")?.toInt() ?: 0

            val target =
                goal.getLong("targetCount")?.toInt() ?: 1

            val shouldCredit =
                progress.getString("status") == "completed" &&
                        questId !in creditedIds &&
                        count < target &&
                        !alreadyCredited

            transaction.set(
                linkRef,
                mapOf(
                    "questId" to questId,
                    "goalId" to goalId,
                    "credited" to
                            (alreadyCredited || shouldCredit)
                )
            )

            if (shouldCredit) {
                val newCount = count + 1
                val changes = mutableMapOf<String, Any>(
                    "completedCount" to newCount,
                    "completed" to (newCount >= target),
                    "creditedQuestIds" to creditedIds + questId
                )

                if (newCount >= target) {
                    changes["completedAt"] =
                        FieldValue.serverTimestamp()
                }

                transaction.update(goalRef, changes)
            }

            Unit
        }.await()
    }

    // Award goal progress after the quest is completed.
// Safe to call repeatedly: the same quest is never credited twice.
    suspend fun syncQuestCredit(questId: String) {
        val linkRef = questLinkRef(questId)
        val progressRef = questProgressRef(questId)

        // Read the link first to find the target goal.
        val initialLink = linkRef.get().await()
        val goalId = initialLink.getString("goalId") ?: return
        val goalRef = goalsCollection().document(goalId)

        db.runTransaction { transaction ->
            val link = transaction.get(linkRef)
            val progress = transaction.get(progressRef)
            val goal = transaction.get(goalRef)

            if (!link.exists() ||
                link.getString("goalId") != goalId ||
                link.getBoolean("credited") == true ||
                progress.getString("status") != "completed" ||
                !goal.exists()
            ) {
                return@runTransaction Unit
            }

            val creditedIds = (goal.get("creditedQuestIds")
                    as? List<*>)
                ?.filterIsInstance<String>()
                .orEmpty()

            if (questId in creditedIds) {
                transaction.update(linkRef, "credited", true)
                return@runTransaction Unit
            }

            val count =
                goal.getLong("completedCount")?.toInt() ?: 0

            val target =
                goal.getLong("targetCount")?.toInt() ?: 1

            if (count >= target) return@runTransaction Unit

            val newCount = count + 1

            val changes = mutableMapOf<String, Any>(
                "completedCount" to newCount,
                "completed" to (newCount >= target),
                "creditedQuestIds" to creditedIds + questId
            )

            if (newCount >= target) {
                changes["completedAt"] =
                    FieldValue.serverTimestamp()
            }

            transaction.update(goalRef, changes)
            transaction.update(linkRef, "credited", true)

            Unit
        }.await()
    }


    fun observeGoals(): Flow<List<Goal>> = callbackFlow {
        val listener = goalsCollection()
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val goals = snapshot?.documents
                    ?.mapNotNull { doc ->
                        doc.toObject(Goal::class.java)
                            ?.copy(id = doc.id)
                    }
                    ?.sortedByDescending {
                        it.createdAt?.seconds ?: 0L
                    }
                    .orEmpty()

                trySend(goals)
            }

        awaitClose {
            listener.remove()
        }
    }


    fun observeLinkedGoalIds(): Flow<Set<String>> = callbackFlow {
        val userId = auth.currentUser?.uid
            ?: error("User is not signed in")

        val listener = db.collection("users")
            .document(userId)
            .collection("questGoalLinks")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val linkedGoalIds = snapshot
                    ?.documents
                    ?.mapNotNull { it.getString("goalId") }
                    ?.toSet()
                    .orEmpty()

                trySend(linkedGoalIds)
            }

        awaitClose {
            listener.remove()
        }
    }



}
