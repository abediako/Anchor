package edu.virginia.cs4720.fdu5py.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.tasks.await
import com.google.firebase.auth.GoogleAuthProvider

class AuthRepository(private val auth: FirebaseAuth = FirebaseAuth.getInstance()) {
    val currentUser: FirebaseUser?
        get() = auth.currentUser

    suspend fun register(
        email: String,
        password: String
    ): FirebaseUser? {
        val result = auth
            .createUserWithEmailAndPassword(email, password)
            .await()

        return result.user
    }

    suspend fun login(
        email: String,
        password: String
    ): FirebaseUser? {
        val result = auth
            .signInWithEmailAndPassword(email, password)
            .await()

        return result.user
    }

    suspend fun signInWithGoogle(
        idToken: String
    ): FirebaseUser? {

        val credential =
            GoogleAuthProvider.getCredential(
                idToken,
                null
            )

        val result = auth
            .signInWithCredential(credential)
            .await()

        return result.user
    }

    fun logout() {
        auth.signOut()
    }
}