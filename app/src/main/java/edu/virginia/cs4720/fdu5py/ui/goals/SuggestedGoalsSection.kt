
package edu.virginia.cs4720.fdu5py.ui.goals

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private data class SuggestedGoal(
    val title: String,
    val description: String,
    val category: String,
    val targetCount: Int
)

@Composable
fun SuggestedGoalsSection(
    goalState: GoalUiState,
    onCreateGoal: (String, String, String, Int) -> Unit
) {
    val suggestions = listOf(
        SuggestedGoal(
            title = "Try something creative",
            description = "Spend time making something new.",
            category = "creative",
            targetCount = 3
        ),
        SuggestedGoal(
            title = "Explore a new place",
            description = "Visit somewhere you haven't been before.",
            category = "outdoors",
            targetCount = 2
        ),
        SuggestedGoal(
            title = "Reach out to a friend",
            description = "Start a meaningful conversation.",
            category = "social",
            targetCount = 3
        )
    )

    val existingTitles = goalState.goals.map {
        it.title.trim().lowercase()
    }.toSet()

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            "Suggested Goals",
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            "Need inspiration? Add one of these goals.",
            style = MaterialTheme.typography.bodySmall
        )

        suggestions.forEach { suggestion ->
            val alreadyAdded =
                suggestion.title.lowercase() in existingTitles

            OutlinedCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        suggestion.title,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(suggestion.description)

                    Button(
                        enabled = !alreadyAdded && !goalState.isSaving,
                        onClick = {
                            onCreateGoal(
                                suggestion.title,
                                suggestion.description,
                                suggestion.category,
                                suggestion.targetCount
                            )
                        }
                    ) {
                        Text(
                            if (alreadyAdded) "Already Added"
                            else "Add Goal"
                        )
                    }
                }
            }
        }
    }
}
