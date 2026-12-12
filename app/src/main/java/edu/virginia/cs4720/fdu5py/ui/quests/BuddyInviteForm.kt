
package edu.virginia.cs4720.fdu5py.ui.quests

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import edu.virginia.cs4720.fdu5py.data.model.Quest
import edu.virginia.cs4720.fdu5py.data.repository.BuddyRepository
import kotlinx.coroutines.launch

@Composable
fun BuddyInviteForm(quest: Quest) {
    val repository = remember { BuddyRepository() }
    val scope = rememberCoroutineScope()

    var username by remember(quest.id) {
        mutableStateOf("")
    }
    var sending by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider()

        Text(
            "Invite a Friend",
            style = MaterialTheme.typography.titleLarge
        )

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username") },
            placeholder = { Text("@username") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            enabled = username.isNotBlank() && !sending,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    sending = true
                    message = null
                    error = null

                    try {
                        repository.sendInvite(
                            questId = quest.id,
                            questTitle = quest.title,
                            username = username
                        )
                        message = "Invitation sent!"
                        username = ""
                    } catch (e: Exception) {
                        error = e.localizedMessage
                            ?: "Unable to send invitation."
                    } finally {
                        sending = false
                    }
                }
            }
        ) {
            Text(if (sending) "Sending..." else "Send Invitation")
        }

        message?.let {
            Text(it, color = MaterialTheme.colorScheme.primary)
        }

        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }
    }
}


