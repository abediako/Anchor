
package edu.virginia.cs4720.fdu5py.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import edu.virginia.cs4720.fdu5py.data.model.User
import kotlinx.coroutines.tasks.await
import kotlin.text.get
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map

data class PublicBuddyProfile(
    val uid: String = "",
    val displayName: String = "",
    val username: String = "",
    val aboutMe: String = "",
    val wantToTry: String = ""
)

class BuddyDiscoveryRepository(
    private val db: FirebaseFirestore =
        FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth =
        FirebaseAuth.getInstance()
) {
    private fun uid(): String =
        auth.currentUser?.uid
            ?: error("You must be signed in.")

    private fun profiles() =
        db.collection("publicProfiles")

    private fun interestCollection(questId: String) =
        db.collection("quests")
            .document(questId)
            .collection("buddyInterest")

    suspend fun getMyProfile(): PublicBuddyProfile? {
        val document = profiles()
            .document(uid())
            .get()
            .await()

        if (!document.exists()) return null

        return toProfile(document)
    }

    suspend fun getPublicProfile(
        userUid: String
    ): PublicBuddyProfile? {
        val document = db.collection("publicProfiles")
            .document(userUid)
            .get()
            .await()

        if (!document.exists()) return null

        return toProfile(document)
    }


    suspend fun getBuddyIdentity(userUid: String): String {
        // First preference: a published mini-profile.
        val publicProfile = profiles()
            .document(userUid)
            .get()
            .await()

        if (publicProfile.exists()) {
            val name = publicProfile
                .getString("displayName")
                .orEmpty()

            if (name.isNotBlank()) {
                return name
            }

            val username = publicProfile
                .getString("username")
                .orEmpty()

            if (username.isNotBlank()) {
                return "@$username"
            }
        }

        // Fallback: registered username reservation.
        // This does not read the private users collection.
        val usernameResult = db.collection("usernames")
            .whereEqualTo("uid", userUid)
            .limit(1)
            .get()
            .await()

        val handle = usernameResult.documents
            .firstOrNull()
            ?.id

        return if (!handle.isNullOrBlank()) {
            "@$handle"
        } else {
            "Anchor user"
        }
    }

    suspend fun saveMyProfile(
        user: User,
        aboutMe: String,
        wantToTry: String
    ) {
        require(uid() == user.uid)
        require(user.username.isNotBlank()) {
            "Complete your Anchor profile first."
        }
        require(user.displayName.isNotBlank())
        require(aboutMe.length <= 160)
        require(wantToTry.length <= 160)

        profiles().document(uid()).set(
            mapOf(
                "displayName" to user.displayName,
                "username" to user.username,
                "aboutMe" to aboutMe.trim(),
                "wantToTry" to wantToTry.trim()
            )
        ).await()
    }

    suspend fun deleteMyProfile() {
        val myUid = uid()

        val quests = db.collection("quests")
            .get()
            .await()

        for (quest in quests.documents) {
            interestCollection(quest.id)
                .document(myUid)
                .delete()
                .await()
        }

        profiles().document(myUid)
            .delete()
            .await()
    }

    suspend fun isInterested(questId: String): Boolean =
        interestCollection(questId)
            .document(uid())
            .get()
            .await()
            .exists()


    suspend fun joinQuest(questId: String) {
        val myUid = uid()

        val progress = db.collection("users")
            .document(myUid)
            .collection("questProgress")
            .document(questId)
            .get()
            .await()

        require(progress.getString("status") != "completed") {
            "You've already completed this quest."
        }

        require(getMyProfile() != null) {
            "Create your shareable profile first."
        }


        require(progress.getString("status") != "completed") {
            "You've already completed this quest."
        }

        val interestRef = interestCollection(questId)
            .document(myUid)

        if (interestRef.get().await().exists()) {
            return
        }

        interestRef.set(
            mapOf(
                "userId" to myUid,
                "questId" to questId,
                "joinedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }


    suspend fun leaveQuest(questId: String) {
        interestCollection(questId)
            .document(uid())
            .delete()
            .await()
    }

    suspend fun getInterestedProfiles(
        questId: String
    ): List<PublicBuddyProfile> {
        val myUid = uid()

        val interestedUsers = interestCollection(questId)
            .limit(30)
            .get()
            .await()

        val results = mutableListOf<PublicBuddyProfile>()

        for (document in interestedUsers.documents) {
            val candidateUid =
                document.getString("userId") ?: continue

            if (candidateUid == myUid) continue

            val profileDocument = profiles()
                .document(candidateUid)
                .get()
                .await()

            if (profileDocument.exists()) {
                results.add(toProfile(profileDocument))
            }
        }

        return results
    }

    private fun toProfile(
        document: com.google.firebase.firestore.DocumentSnapshot
    ): PublicBuddyProfile = PublicBuddyProfile(
        uid = document.id,
        displayName =
            document.getString("displayName").orEmpty(),
        username =
            document.getString("username").orEmpty(),
        aboutMe =
            document.getString("aboutMe").orEmpty(),
        wantToTry =
            document.getString("wantToTry").orEmpty()
    )


    data class BuddyInterestState(
        val interested: Boolean,
        val candidates: List<PublicBuddyProfile>
    )

    fun observeBuddyInterest(
        questId: String
    ): Flow<BuddyInterestState> {
        val myUid = uid()

        return callbackFlow {
            val listener = interestCollection(questId)
                .limit(30)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }

                    val userIds = snapshot?.documents
                        ?.map { it.id }
                        .orEmpty()

                    trySend(userIds)
                }

            awaitClose {
                listener.remove()
            }
        }.map { userIds ->
            val candidates = mutableListOf<PublicBuddyProfile>()

            for (candidateUid in userIds) {
                if (candidateUid == myUid) continue

                val profile = getPublicProfile(candidateUid)

                if (profile != null) {
                    candidates.add(profile)
                }
            }

            BuddyInterestState(
                interested = myUid in userIds,
                candidates = candidates
            )
        }
    }

}

