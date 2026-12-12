
package edu.virginia.cs4720.fdu5py.ui.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun GoalsScreen(
    uiState: GoalUiState,
    onCreateGoal: (String, String, String, Int) -> Unit,
    onLogProgress: (String) -> Unit,
    onBack: () -> Unit
) {
    val activeGoals = uiState.goals.filterNot {
        it.completed
    }

    val completedGoals = uiState.goals.filter {
        it.completed
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = 16.dp,
                vertical = 20.dp
            ),
        verticalArrangement =
            Arrangement.spacedBy(18.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back to Today")
        }

        Text(
            "My Goals",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Small steps toward a life beyond the screen.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GoalsSummaryCard(
                value = activeGoals.size,
                title = "Active",
                modifier = Modifier.weight(1f)
            )

            GoalsSummaryCard(
                value = completedGoals.size,
                title = "Completed",
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider()

        GoalSection(
            uiState = uiState,
            onCreateGoal = onCreateGoal,
            onLogProgress = onLogProgress
        )

        HorizontalDivider()

        SuggestedGoalsSection(
            goalState = uiState,
            onCreateGoal = onCreateGoal
        )
    }
}

@Composable
private fun GoalsSummaryCard(
    value: Int,
    title: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement =
                Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "$value",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                title,
                style = MaterialTheme.typography.bodySmall,
                color =
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

