
package edu.virginia.cs4720.fdu5py.ui.quests

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.virginia.cs4720.fdu5py.data.model.Quest
import edu.virginia.cs4720.fdu5py.data.model.QuestProgress
import edu.virginia.cs4720.fdu5py.data.repository.LocationRepository
import edu.virginia.cs4720.fdu5py.data.repository.QuestProgressRepository
import edu.virginia.cs4720.fdu5py.data.repository.BuddyDiscoveryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect

data class QuestUiState(
    val progress: QuestProgress? = null,
    val isLoading: Boolean = false,
    val message: String? = null,
    val errorMessage: String? = null
)

class QuestViewModel : ViewModel() {

    private val progressRepository = QuestProgressRepository()

    private val _uiState = MutableStateFlow(QuestUiState())
    val uiState = _uiState.asStateFlow()
    private var progressJob: Job? = null


    fun loadProgress(questId: String) {
        progressJob?.cancel()

        progressJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                progress = null
            )

            try {
                progressRepository.observeProgress(questId)
                    .collect { updatedProgress ->
                        _uiState.value = _uiState.value.copy(
                            progress = updatedProgress,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage
                        ?: "Unable to load quest progress."
                )
            }
        }
    }


    fun checkIn(quest: Quest, context: Context) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                message = null
            )

            try {
                val target = quest.location
                    ?: error("Quest location is missing.")

                val locationRepository =
                    LocationRepository(context.applicationContext)

                val result = locationRepository.verifyLocation(
                    target,
                    quest.checkInRadiusMeters
                )

                if (!result.withinRadius) {
                    error(
                        "Check-in unavailable. Distance: " +
                                "${(result.distanceMeters * 3.28084).toInt()} ft; " +
                                "accuracy: ${(result.accuracyMeters * 3.28084).toInt()} ft. " +
                                "Move closer or retry with a better GPS signal."
                    )
                }

                progressRepository.checkIn(quest)

                _uiState.value = QuestUiState(
                    progress = progressRepository.getProgress(quest.id),
                    message = "Checked in! Complete the activity next."
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = e.message ?: "Check-in failed."
                )
            } finally {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun completeQuest(quest: Quest) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                message = null
            )

            try {
                progressRepository.completeQuest(quest)

                if (quest.allowsBuddy) {
                    try {
                        BuddyDiscoveryRepository().leaveQuest(quest.id)
                    } catch (e: Exception) {
                        android.util.Log.w(
                            "AnchorBuddy",
                            "Quest completed, but buddy availability cleanup failed",
                            e
                        )
                    }
                }

                _uiState.value = QuestUiState(
                    progress = progressRepository.getProgress(quest.id),
                    message = "Quest completed!"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = e.message ?: "Completion failed."
                )
            } finally {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }
}
