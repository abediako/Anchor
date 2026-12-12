
package edu.virginia.cs4720.fdu5py.ui.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.virginia.cs4720.fdu5py.data.model.Goal
import edu.virginia.cs4720.fdu5py.data.repository.GoalRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect

data class GoalUiState(
    val goals: List<Goal> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val linkedGoalIds: Set<String> = emptySet()
)

class GoalViewModel : ViewModel() {

    private val goalRepository = GoalRepository()

    private val _uiState = MutableStateFlow(GoalUiState())
    val uiState = _uiState.asStateFlow()
    private var goalsJob: Job? = null

    init {
        loadGoals()
        observeGoalLinks()
    }



    private fun observeGoalLinks() {
        viewModelScope.launch {
            goalRepository.observeLinkedGoalIds()
                .collect { linkedIds ->
                    _uiState.value = _uiState.value.copy(
                        linkedGoalIds = linkedIds
                    )
                }
        }
    }


    fun loadGoals() {
        goalsJob?.cancel()

        goalsJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )

            try {
                goalRepository.ensureStarterGoals()

                goalRepository.observeGoals()
                    .collect { goals ->
                        _uiState.value = _uiState.value.copy(
                            goals = goals,
                            isLoading = false
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage =
                        e.localizedMessage
                            ?: "Unable to load goals."
                )
            }
        }
    }


    fun createGoal(
        title: String,
        description: String,
        category: String,
        targetCount: Int
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isSaving = true,
                errorMessage = null
            )

            try {
                goalRepository.createGoal(
                    title, description, category, targetCount
                )
                val updatedGoals = goalRepository.getGoals()
                _uiState.value = _uiState.value.copy(
                    goals = updatedGoals
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage =
                        e.message ?: "Unable to create goal."
                )
            } finally {
                _uiState.value = _uiState.value.copy(
                    isSaving = false
                )
            }
        }
    }

    fun logProgress(goalId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isSaving = true,
                errorMessage = null
            )

            try {
                goalRepository.incrementProgress(goalId)
                val updatedGoals = goalRepository.getGoals()

                _uiState.value = _uiState.value.copy(
                    goals = updatedGoals
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage =
                        e.message ?: "Unable to update progress."
                )
            } finally {
                _uiState.value = _uiState.value.copy(
                    isSaving = false
                )
            }
        }
    }
}
