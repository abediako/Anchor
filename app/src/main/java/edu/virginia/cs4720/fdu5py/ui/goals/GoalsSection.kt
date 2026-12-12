
package edu.virginia.cs4720.fdu5py.ui.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import edu.virginia.cs4720.fdu5py.data.model.Goal

@Composable
fun GoalSection(
    uiState: GoalUiState,
    onCreateGoal: (String, String, String, Int) -> Unit,
    onLogProgress: (String) -> Unit
) {
    var showCreateDialog by rememberSaveable {
        mutableStateOf(false)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "Your Goals",
            style = MaterialTheme.typography.titleLarge
        )

        TextButton(onClick = { showCreateDialog = true }) {
            Text("+ Add Goal")
        }
    }

    if (uiState.isLoading) {
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (uiState.errorMessage != null) {
        Text(
            uiState.errorMessage,
            color = MaterialTheme.colorScheme.error
        )
    }

    if (!uiState.isLoading && uiState.goals.isEmpty()) {
        Text("No goals yet. Create your first goal!")
    }

    uiState.goals.forEach { goal ->
        GoalCard(
            goal = goal,
            enabled = !uiState.isSaving,
            onLogProgress = { onLogProgress(goal.id) }
        )
    }

    if (showCreateDialog) {
        CreateGoalDialog(
            isSaving = uiState.isSaving,
            onDismiss = { showCreateDialog = false },
            onCreate = { title, desc, category, target ->
                onCreateGoal(title, desc, category, target)
                showCreateDialog = false
            }
        )
    }
}

@Composable
fun GoalCard(
    goal: Goal,
    enabled: Boolean,
    onLogProgress: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                goal.title,
                style = MaterialTheme.typography.titleMedium
            )

            if (goal.description.isNotBlank()) {
                Text(goal.description)
            }

            Text(
                "${goal.completedCount} / ${goal.targetCount}"
            )

            LinearProgressIndicator(
                progress = {
                    (goal.completedCount.toFloat() /
                            goal.targetCount.coerceAtLeast(1))
                        .coerceIn(0f, 1f)
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (goal.completed) {
                Text(
                    "Goal Complete!",
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Button(
                    onClick = onLogProgress,
                    enabled = enabled
                ) {
                    Text("Log Progress")
                }
            }
        }
    }
}

@Composable
fun CreateGoalDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, Int) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable {
        mutableStateOf("")
    }
    var category by rememberSaveable {
        mutableStateOf("social")
    }
    var targetText by rememberSaveable {
        mutableStateOf("1")
    }

    val categories = listOf(
        "social", "outdoors", "creative", "mindful"
    )
    val target = targetText.toIntOrNull()
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {
            if (!isSaving) onDismiss()
        },
        title = { Text("Create a Goal") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal title") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") }
                )

                Box {
                    OutlinedButton(
                        onClick = { expanded = true }
                    ) {
                        Text("Category: $category")
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        categories.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    category = option
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = targetText,
                    onValueChange = {
                        targetText = it.filter(Char::isDigit)
                    },
                    label = { Text("Times to complete") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving &&
                        title.isNotBlank() &&
                        target != null &&
                        target in 1..100,
                onClick = {
                    onCreate(
                        title, description, category, target!!
                    )
                }
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSaving,
                onClick = onDismiss
            ) {
                Text("Cancel")
            }
        }
    )
}
