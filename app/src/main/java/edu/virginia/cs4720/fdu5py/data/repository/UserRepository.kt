
package edu.virginia.cs4720.fdu5py.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import edu.virginia.cs4720.fdu5py.data.model.User
import kotlinx.coroutines.tasks.await

class UserRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    suspend fun createUserIfMissing(
        uid: String,
        email: String,
        displayName: String = ""
    ) {
        val userRef = db.collection("users").document(uid)

        db.runTransaction { transaction ->
            val snapshot = transaction.get(userRef)

            if (!snapshot.exists()) {
                transaction.set(
                    userRef,
                    User(
                        uid = uid,
                        email = email,
                        displayName = displayName,
                        username = "",
                        createdAt = Timestamp.now()
                    )
                )
            }
        }.await()
    }

    suspend fun getUser(uid: String): User? {
        return db.collection("users")
            .document(uid)
            .get()
            .await()
            .toObject(User::class.java)
    }

    suspend fun completeProfile(
        displayName: String,
        username: String
    ) {
        val uid = FirebaseAuth.getInstance()
            .currentUser?.uid
            ?: throw IllegalStateException("Not signed in")

        val cleanName = displayName.trim()
        val handle = username.trim()
            .removePrefix("@")
            .lowercase()

        require(cleanName.isNotBlank()) {
            "Please enter your display name."
        }

        require(Regex("^[a-z0-9_]{3,20}$").matches(handle)) {
            "Username must be 3–20 characters: letters, numbers, or underscores."
        }

        val userRef = db.collection("users").document(uid)
        val handleRef = db.collection("usernames").document(handle)

        db.runTransaction { transaction ->
            val userSnapshot = transaction.get(userRef)
            val handleSnapshot = transaction.get(handleRef)

            if (!userSnapshot.exists()) {
                throw IllegalStateException("Profile not found.")
            }

            val existingHandle =
                userSnapshot.getString("username").orEmpty()

            if (existingHandle.isNotEmpty()) {
                throw IllegalStateException(
                    "Username has already been set."
                )
            }

            if (handleSnapshot.exists()) {
                throw IllegalArgumentException(
                    "That username is already taken."
                )
            }

            transaction.set(handleRef, mapOf("uid" to uid))
            transaction.update(
                userRef,
                mapOf(
                    "displayName" to cleanName,
                    "username" to handle
                )
            )
        }.await()
    }

    suspend fun updateDisplayName(displayName: String) {
        val uid = FirebaseAuth.getInstance()
            .currentUser?.uid
            ?: throw IllegalStateException("Not signed in")

        val cleanName = displayName.trim()

        require(cleanName.isNotBlank()) {
            "Display name cannot be empty."
        }

        db.collection("users")
            .document(uid)
            .update("displayName", cleanName)
            .await()
    }
}
