
package edu.virginia.cs4720.fdu5py.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import edu.virginia.cs4720.fdu5py.data.model.Quest

@Composable
fun DailyQuestCard(
    quest: Quest,
    onStart: () -> Unit,
    onSwap: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "TODAY'S QUEST",
                style = MaterialTheme.typography.labelMedium
            )

            Text(
                text = quest.title,
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                text = quest.description,
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = quest.category.replaceFirstChar {
                    it.uppercase()
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onStart,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (quest.requiresLocation)
                            "Start on Map"
                        else
                            "Start Quest"
                    )
                }

                OutlinedButton(
                    onClick = onSwap
                ) {
                    Text("Swap")
                }
            }
        }
    }
}

