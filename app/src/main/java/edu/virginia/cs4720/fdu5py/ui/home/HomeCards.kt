
package edu.virginia.cs4720.fdu5py.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import edu.virginia.cs4720.fdu5py.data.model.Quest
import edu.virginia.cs4720.fdu5py.ui.goals.GoalUiState


@Composable
fun AnchorHeroQuestCard(
    quest: Quest,
    onStart: () -> Unit,
    onSwap: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = colors.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TODAY'S QUEST",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimaryContainer.copy(alpha = 0.75f)
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.surface.copy(alpha = 0.75f)
                ) {
                    Text(
                        text = if (quest.allowsBuddy) {
                            "Buddy optional"
                        } else {
                            "Solo"
                        },
                        modifier = Modifier.padding(
                            horizontal = 10.dp,
                            vertical = 5.dp
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurface
                    )
                }
            }

            Text(
                text = quest.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onPrimaryContainer
            )

            Text(
                text = quest.description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onPrimaryContainer.copy(alpha = 0.85f),
                maxLines = 2
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surface.copy(alpha = 0.4f)
                ) {
                    Text(
                        text = quest.category.replaceFirstChar {
                            it.uppercase()
                        },
                        modifier = Modifier.padding(
                            horizontal = 10.dp,
                            vertical = 6.dp
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPrimaryContainer
                    )
                }

                if (quest.requiresLocation) {
                    Text(
                        text = "Location quest",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPrimaryContainer.copy(
                            alpha = 0.8f
                        )
                    )
                } else {
                    Text(
                        text = "Anywhere",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPrimaryContainer.copy(
                            alpha = 0.8f
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStart,
                    modifier = Modifier.weight(2f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surface,
                        contentColor = colors.onSurface
                    )
                ) {
                    Text(
                        text = if (quest.requiresLocation) {
                            "Start on map"
                        } else {
                            "Start quest"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = onSwap,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        colors.onPrimaryContainer.copy(alpha = 0.35f)
                    )
                ) {
                    Text(
                        "Swap",
                        color = colors.onPrimaryContainer
                    )
                }
            }
        }
    }
}



@Composable
fun AnchorGoalsPreviewCard(
    uiState: GoalUiState,
    onOpenGoals: () -> Unit
) {
    val activeGoals = uiState.goals.filter { goal ->
        !goal.completed &&
                goal.id in uiState.linkedGoalIds
    }

    val colors = MaterialTheme.colorScheme

    Card(
        onClick = onOpenGoals,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = colors.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = RoundedCornerShape(14.dp),
                color = colors.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "◎",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onPrimaryContainer
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "Your goals",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = when {
                        uiState.isLoading -> "Loading your goals..."

                        activeGoals.isEmpty() ->
                            "Explore suggested goals and get started."

                        else -> {
                            val first = activeGoals.first()

                            "${first.title} · " +
                                    "${first.completedCount}/${first.targetCount}"
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2
                )

                if (activeGoals.isNotEmpty()) {
                    Text(
                        "${activeGoals.size} active goals",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary
                    )
                }
            }

            Text(
                "›",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onSurfaceVariant
            )
        }
    }
}

