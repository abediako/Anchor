

package edu.virginia.cs4720.fdu5py.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import edu.virginia.cs4720.fdu5py.data.model.User
import edu.virginia.cs4720.fdu5py.data.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: User? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

class ProfileViewModel : ViewModel() {

    private val repository = UserRepository()
    private val auth = FirebaseAuth.getInstance()

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState = _uiState.asStateFlow()

    fun loadProfile() {
        val currentUser = auth.currentUser ?: return

        viewModelScope.launch {
            _uiState.value = ProfileUiState(isLoading = true)

            try {
                repository.createUserIfMissing(
                    uid = currentUser.uid,
                    email = currentUser.email.orEmpty(),
                    displayName = currentUser.displayName.orEmpty()
                )

                val user = repository.getUser(currentUser.uid)

                _uiState.value = ProfileUiState(
                    user = user,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = ProfileUiState(
                    isLoading = false,
                    errorMessage =
                        e.localizedMessage ?: "Unable to load profile."
                )
            }
        }
    }

    fun completeProfile(
        displayName: String,
        username: String
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isSaving = true,
                errorMessage = null
            )

            try {
                repository.completeProfile(displayName, username)

                val uid = auth.currentUser?.uid ?: return@launch
                val updatedUser = repository.getUser(uid)

                _uiState.value = _uiState.value.copy(
                    user = updatedUser
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage =
                        e.localizedMessage ?: "Unable to save profile."
                )
            } finally {
                _uiState.value = _uiState.value.copy(
                    isSaving = false
                )
            }
        }
    }

    fun updateDisplayName(displayName: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isSaving = true,
                errorMessage = null
            )

            try {
                repository.updateDisplayName(displayName)

                val uid = auth.currentUser?.uid ?: return@launch
                val user = repository.getUser(uid)

                _uiState.value = _uiState.value.copy(user = user)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage =
                        e.localizedMessage ?: "Unable to save changes."
                )
            } finally {
                _uiState.value = _uiState.value.copy(
                    isSaving = false
                )
            }
        }
    }
}
