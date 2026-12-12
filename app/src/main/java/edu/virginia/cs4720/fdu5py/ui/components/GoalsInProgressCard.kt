
package edu.virginia.cs4720.fdu5py.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import edu.virginia.cs4720.fdu5py.ui.goals.GoalUiState

@Composable
fun GoalsInProgressCard(
    uiState: GoalUiState
) {
    val activeGoals = uiState.goals.filter { !it.completed }

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Goals in Progress",
                style = MaterialTheme.typography.titleLarge
            )

            when {
                uiState.isLoading -> {
                    CircularProgressIndicator()
                }

                activeGoals.isEmpty() -> {
                    Text("No goals in progress. Create a new goal below!")
                }

                else -> {
                    activeGoals.take(3).forEach { goal ->
                        val progress = (
                                goal.completedCount.toFloat() /
                                        goal.targetCount.coerceAtLeast(1)
                                ).coerceIn(0f, 1f)

                        Column(
                            verticalArrangement =
                                Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = goal.title,
                                style =
                                    MaterialTheme.typography.bodyLarge
                            )

                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text =
                                    "${goal.completedCount} / ${goal.targetCount}",
                                style =
                                    MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    if (activeGoals.size > 3) {
                        Text(
                            text =
                                "${activeGoals.size - 3} more goals in progress",
                            style =
                                MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
