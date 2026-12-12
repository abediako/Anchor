
package edu.virginia.cs4720.fdu5py.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import edu.virginia.cs4720.fdu5py.data.repository.AuthRepository
import edu.virginia.cs4720.fdu5py.data.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isSignedIn: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel : ViewModel() {

    private val authRepository = AuthRepository()
    private val userRepository = UserRepository()
    private val auth = FirebaseAuth.getInstance()

    private val _uiState = MutableStateFlow(
        AuthUiState(
            isSignedIn = authRepository.currentUser != null
        )
    )

    val uiState = _uiState.asStateFlow()

    private val authListener =
        FirebaseAuth.AuthStateListener { firebaseAuth ->
            _uiState.value = _uiState.value.copy(
                isSignedIn = firebaseAuth.currentUser != null
            )
        }

    init {
        auth.addAuthStateListener(authListener)
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Please enter your email and password."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )

            try {
                android.util.Log.d("AnchorLogin", "Starting email login")

                val user = authRepository.login(email.trim(), password)

                android.util.Log.d(
                    "AnchorLogin",
                    "Firebase sign-in succeeded. UID=${user?.uid}"
                )

                if (user != null) {
                    userRepository.createUserIfMissing(
                        uid = user.uid,
                        email = user.email.orEmpty(),
                        displayName = user.displayName.orEmpty()
                    )

                    android.util.Log.d(
                        "AnchorLogin",
                        "Firestore profile check succeeded"
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("AnchorLogin", "Login failed", e)

                _uiState.value = _uiState.value.copy(
                    errorMessage = "Login failed: ${e.message}"
                )
            } finally {
                _uiState.value = _uiState.value.copy(
                    isLoading = false
                )
            }
        }
    }


    fun register(email: String, password: String) {
        val trimmedEmail = email.trim()

        if (trimmedEmail.isBlank() ||
            !android.util.Patterns.EMAIL_ADDRESS
                .matcher(trimmedEmail).matches()
        ) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Please enter a valid email address."
            )
            return
        }

        if (password.length < 6) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Password must be at least 6 characters."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )

            try {
                // Create the account in Firebase Authentication.
                val user = authRepository.register(
                    trimmedEmail,
                    password
                )

                if (user != null) {
                    // Create the user's Firestore profile.
                    userRepository.createUserIfMissing(
                        uid = user.uid,
                        email = user.email.orEmpty(),
                        displayName = user.displayName.orEmpty()
                    )
                }

            } catch (e: Exception) {
                android.util.Log.e(
                    "AnchorAuth",
                    "Registration failed",
                    e
                )

                val message = when (
                    (e as? com.google.firebase.auth.FirebaseAuthException)
                        ?.errorCode
                ) {
                    "ERROR_EMAIL_ALREADY_IN_USE" ->
                        "This email is already registered. Try signing in."

                    "ERROR_WEAK_PASSWORD" ->
                        "Password is too weak. Try a stronger password."

                    "ERROR_INVALID_EMAIL" ->
                        "Please enter a valid email address."

                    "ERROR_OPERATION_NOT_ALLOWED" ->
                        "Email/password registration is disabled in Firebase."

                    else ->
                        e.localizedMessage
                            ?: "Unable to create account."
                }

                _uiState.value = _uiState.value.copy(
                    errorMessage = message
                )

            } finally {
                _uiState.value = _uiState.value.copy(
                    isLoading = false
                )
            }
        }
    }


    fun signInWithGoogle(idToken: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )

            try {
                val user = authRepository.signInWithGoogle(idToken)

                if (user != null) {
                    userRepository.createUserIfMissing(
                        uid = user.uid,
                        email = user.email.orEmpty(),
                        displayName = user.displayName.orEmpty()
                    )
                }

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Google sign-in failed."
                )
            } finally {
                _uiState.value = _uiState.value.copy(
                    isLoading = false
                )
            }
        }
    }

    fun logout() {
        authRepository.logout()
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(
            errorMessage = null
        )
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
        super.onCleared()
    }
}
