
package edu.virginia.cs4720.fdu5py.ui.quests

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import edu.virginia.cs4720.fdu5py.data.model.Quest
import edu.virginia.cs4720.fdu5py.data.repository.BuddyDiscoveryRepository
import edu.virginia.cs4720.fdu5py.data.repository.BuddyRepository
import edu.virginia.cs4720.fdu5py.data.repository.PublicBuddyProfile
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect

@Composable
fun BuddyDiscoverySection(quest: Quest) {
    val discoveryRepository = remember {
        BuddyDiscoveryRepository()
    }
    val buddyRepository = remember {
        BuddyRepository()
    }
    val scope = rememberCoroutineScope()

    var interested by remember(quest.id) {
        mutableStateOf(false)
    }
    var candidates by remember(quest.id) {
        mutableStateOf<List<PublicBuddyProfile>>(emptyList())
    }
    var selectedProfile by remember {
        mutableStateOf<PublicBuddyProfile?>(null)
    }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }


    var loadingBuddies by remember(quest.id) {
        mutableStateOf(true)
    }

    LaunchedEffect(quest.id) {
        loadingBuddies = true

        discoveryRepository.observeBuddyInterest(quest.id)
            .catch { e ->
                message = e.localizedMessage
                    ?: "Unable to load buddies."
                loadingBuddies = false
            }
            .collect { state ->
                interested = state.interested
                candidates = state.candidates
                loadingBuddies = false
            }
    }


    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider()

        Text(
            "Find a New Buddy",
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            "Meet other Anchor users who want to try " +
                    "this same quest.",
            style = MaterialTheme.typography.bodySmall
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement =
                Arrangement.SpaceBetween
        ) {
            Text(
                "I'm open to a buddy",
                modifier = Modifier.weight(1f)
            )

            Switch(
                checked = interested,
                enabled = !busy,
                onCheckedChange = { enabled ->
                    scope.launch {
                        busy = true
                        message = null
                        try {
                            if (enabled) {
                                discoveryRepository.joinQuest(quest.id)
                                message = "You're now discoverable!"
                            } else {
                                discoveryRepository.leaveQuest(quest.id)
                                message = "You've left the buddy pool."
                            }

                        } catch (e: Exception) {
                            message = e.localizedMessage
                                ?: "Unable to update preference."
                        } finally {
                            busy = false
                        }
                    }
                }
            )
        }

        Text(
            "To join, publish your mini-profile from " +
                    "the Profile tab first.",
            style = MaterialTheme.typography.bodySmall
        )


        if (busy || loadingBuddies) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!busy && !loadingBuddies && candidates.isEmpty()) {
            Text("No other students have joined this quest yet.")
        }

        candidates.forEach { candidate ->
            OutlinedCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        candidate.displayName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text("@${candidate.username}")

                    if (candidate.aboutMe.isNotBlank()) {
                        Text(candidate.aboutMe)
                    }

                    OutlinedButton(
                        onClick = {
                            selectedProfile = candidate
                        }
                    ) {
                        Text("View Profile")
                    }
                }
            }
        }

        message?.let { Text(it) }
    }

    selectedProfile?.let { profile ->
        AlertDialog(
            onDismissRequest = {
                if (!busy) selectedProfile = null
            },
            title = { Text(profile.displayName) },
            text = {
                Column(
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {
                    Text("@${profile.username}")

                    Text("About me")
                    Text(
                        profile.aboutMe.ifBlank {
                            "No introduction yet."
                        }
                    )

                    Text("Something I want to try")
                    Text(
                        profile.wantToTry.ifBlank {
                            "No answer yet."
                        }
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !busy,
                    onClick = {
                        scope.launch {
                            busy = true
                            message = null
                            try {
                                buddyRepository.sendInvite(
                                    questId = quest.id,
                                    questTitle = quest.title,
                                    username = profile.username
                                )
                                message = "Invitation sent!"
                                selectedProfile = null
                            } catch (e: Exception) {
                                message = e.localizedMessage
                                    ?: "Unable to invite buddy."
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) {
                    Text("Send Invite")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !busy,
                    onClick = { selectedProfile = null }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
