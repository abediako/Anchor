
package edu.virginia.cs4720.fdu5py.data.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import edu.virginia.cs4720.fdu5py.data.model.QuestStats
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach

class QuestStatsRepository(
    private val auth: FirebaseAuth =
        FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore =
        FirebaseFirestore.getInstance()
) {
    private val buddyCompletions =
        BuddyCompletionRepository(firestore, auth)

    private fun observeCompletedIds(
        uid: String
    ): Flow<Set<String>> = callbackFlow {
        val listener = firestore.collection("users")
            .document(uid)
            .collection("questProgress")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val ids = snapshot?.documents
                    ?.filter {
                        it.getString("status") == "completed"
                    }
                    ?.map {
                        it.getString("questId") ?: it.id
                    }
                    ?.toSet()
                    .orEmpty()

                trySend(ids)
            }

        awaitClose { listener.remove() }
    }

    private fun observeAcceptedSessions(
        uid: String
    ): Flow<List<BuddySession>> = callbackFlow {
        val listener = firestore
            .collection("buddySessions")
            .whereArrayContains("members", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val sessions = snapshot?.documents
                    ?.filter {
                        it.getString("status") == "accepted"
                    }
                    ?.map { doc ->
                        BuddySession(
                            id = doc.id,
                            questId =
                                doc.getString("questId").orEmpty(),
                            questTitle =
                                doc.getString("questTitle").orEmpty(),
                            members =
                                (doc.get("members") as? List<*>)
                                    ?.filterIsInstance<String>()
                                    .orEmpty(),
                            createdBy =
                                doc.getString("createdBy").orEmpty(),
                            status = "accepted"
                        )
                    }
                    .orEmpty()

                trySend(sessions)
            }

        awaitClose { listener.remove() }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun observeStats(): Flow<QuestStats> {
        val uid = auth.currentUser?.uid
            ?: return flowOf(QuestStats())

        return combine(
            observeCompletedIds(uid),
            observeAcceptedSessions(uid)
        ) { completedIds, sessions ->
            completedIds to sessions
        }.flatMapLatest { (completedIds, sessions) ->

            // Publish verified completion records for
            // already-completed quests, including ones
            // finished before invitations were accepted.
            sessions
                .filter { it.questId in completedIds }
                .forEach { session ->
                    try {
                        buddyCompletions.syncMyCompletion(session)
                    } catch (e: Exception) {
                        Log.w(
                            "AnchorBuddy",
                            "Completion sync failed",
                            e
                        )
                    }
                }

            if (sessions.isEmpty()) {
                flowOf(
                    QuestStats(
                        completedQuests = completedIds.size,
                        completedWithBuddy = 0
                    )
                )
            } else {
                val completionFlows = sessions.map {
                    buddyCompletions.observeBothCompleted(it)
                }

                combine(completionFlows) { completedFlags ->
                    val completedBuddyQuestIds = sessions
                        .zip(completedFlags.toList())
                        .filter { (_, bothCompleted) ->
                            bothCompleted
                        }
                        .map { (session, _) ->
                            session.questId
                        }
                        .filter {
                            it in completedIds
                        }
                        .toSet()

                    QuestStats(
                        completedQuests = completedIds.size,
                        completedWithBuddy =
                            completedBuddyQuestIds.size
                    )
                }
            }
        }
    }

    suspend fun getStats(): QuestStats =
        observeStats().first()
}
