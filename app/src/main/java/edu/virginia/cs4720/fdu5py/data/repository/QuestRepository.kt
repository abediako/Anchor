
package edu.virginia.cs4720.fdu5py.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import edu.virginia.cs4720.fdu5py.data.model.Quest
import kotlinx.coroutines.tasks.await

class QuestRepository(
    private val db: FirebaseFirestore =
        FirebaseFirestore.getInstance()
) {

    suspend fun getQuests(): List<Quest> {
        val snapshot = db.collection("quests")
            .get()
            .await()

        return snapshot.documents.mapNotNull { document ->
            document.toObject(Quest::class.java)
                ?.copy(id = document.id)
        }
    }

    suspend fun getQuest(questId: String): Quest? {
        val document = db.collection("quests")
            .document(questId)
            .get()
            .await()

        return document.toObject(Quest::class.java)
            ?.copy(id = document.id)
    }
}
