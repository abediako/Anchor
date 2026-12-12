
package edu.virginia.cs4720.fdu5py.ui.quests

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import edu.virginia.cs4720.fdu5py.data.repository.BuddyRepository
import edu.virginia.cs4720.fdu5py.data.repository.BuddySession
import kotlinx.coroutines.launch

@Composable
fun BuddySessionsSection() {
    val repository = remember { BuddyRepository() }
    val scope = rememberCoroutineScope()

    val uid = FirebaseAuth.getInstance().currentUser?.uid

    var sessions by remember(uid) {
        mutableStateOf<List<BuddySession>>(emptyList())
    }

    var loading by remember(uid) { mutableStateOf(true) }
    var responding by remember { mutableStateOf(false) }
    var error by remember(uid) { mutableStateOf<String?>(null) }


    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {


        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        if (!loading && sessions.none { it.status == "pending" } && error == null) {
            Text("No pending buddy invitations.")
        }

        sessions.filter { it.status == "pending" }
            .forEach { session ->
            val isRecipient = session.createdBy != uid &&
                    uid in session.members

            OutlinedCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        session.questTitle,
                        style = MaterialTheme.typography.titleMedium
                    )


                    Text(
                        if (session.createdBy == uid)
                            "Invitation sent"
                        else
                            "Invitation received"
                    )

                    BuddyIdentityText(
                        userUid = session.createdBy,
                        prefix = "From"
                    )

                    val recipientUid = session.members.getOrNull(1)

                    if (recipientUid != null) {
                        BuddyIdentityText(
                            userUid = recipientUid,
                            prefix = "To"
                        )
                    }

                    Text(
                        text = "Status: ${
                            when (session.status) {
                                "pending" -> "Pending"
                                "accepted" -> "Accepted"
                                "declined" -> "Declined"
                                "already_completed" -> "Already Completed"
                                else -> session.status
                            }
                        }"
                    )


                    if (isRecipient && session.status == "pending") {
                        Row(
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                enabled = !responding,
                                onClick = {
                                    scope.launch {
                                        responding = true
                                        error = null
                                        try {
                                            repository.respondToInvite(
                                                session.id,
                                                true
                                            )

                                        } catch (e: Exception) {
                                            error = e.localizedMessage
                                        } finally {
                                            responding = false
                                        }
                                    }
                                }
                            ) {
                                Text("Accept")
                            }

                            OutlinedButton(
                                enabled = !responding,
                                onClick = {
                                    scope.launch {
                                        responding = true
                                        error = null
                                        try {
                                            repository.respondToInvite(
                                                session.id,
                                                false
                                            )

                                        } catch (e: Exception) {
                                            error = e.localizedMessage
                                        } finally {
                                            responding = false
                                        }
                                    }
                                }
                            ) {
                                Text("Decline")
                            }
                        }
                    }

                    if (isRecipient && session.status == "pending") {
                        OutlinedButton(
                            enabled = !responding,
                            onClick = {
                                scope.launch {
                                    responding = true
                                    error = null

                                    try {
                                        repository.markAlreadyCompleted(
                                            session.id
                                        )

                                    } catch (e: Exception) {
                                        error = e.localizedMessage
                                            ?: "Unable to update invitation."
                                    } finally {
                                        responding = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("I've Already Completed This")
                        }
                    }

                }
            }
        }
    }


    DisposableEffect(uid) {
        if (uid == null) {
            sessions = emptyList()
            loading = false
            onDispose { }
        } else {
            val listener = repository.listenToSessions(
                onUpdate = { updatedSessions ->
                    sessions = updatedSessions.filter {
                        it.status == "pending"
                    }
                    loading = false
                    error = null
                },
                onError = { exception ->
                    loading = false
                    error = exception.localizedMessage
                        ?: "Could not load invitations."
                }
            )

            onDispose {
                listener.remove()
            }
        }
    }


}


