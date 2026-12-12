
package edu.virginia.cs4720.fdu5py.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import edu.virginia.cs4720.fdu5py.data.model.User
import edu.virginia.cs4720.fdu5py.data.repository.BuddyDiscoveryRepository
import kotlinx.coroutines.launch

@Composable
fun BuddyPublicProfileSection(user: User) {
    val repository = remember { BuddyDiscoveryRepository() }
    val scope = rememberCoroutineScope()

    var aboutMe by rememberSaveable(user.uid) {
        mutableStateOf("")
    }
    var wantToTry by rememberSaveable(user.uid) {
        mutableStateOf("")
    }
    var published by remember(user.uid) {
        mutableStateOf(false)
    }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(user.uid) {
        busy = true
        try {
            val profile = repository.getMyProfile()
            if (profile != null) {
                aboutMe = profile.aboutMe
                wantToTry = profile.wantToTry
                published = true
            }
        } catch (e: Exception) {
            message = e.localizedMessage
        } finally {
            busy = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider()

        Text(
            "My Shareable Profile",
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            "Optional: let other students get to know you " +
                    "before inviting you to a buddy quest.",
            style = MaterialTheme.typography.bodySmall
        )

        Text(
            if (published) "Profile is published"
            else "Profile is private until you publish it"
        )

        OutlinedTextField(
            value = aboutMe,
            onValueChange = {
                if (it.length <= 160) aboutMe = it
            },
            label = { Text("A little about me") },
            placeholder = {
                Text("I like music, coffee, and exploring Grounds.")
            },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )

        OutlinedTextField(
            value = wantToTry,
            onValueChange = {
                if (it.length <= 160) wantToTry = it
            },
            label = { Text("Something I want to try") },
            placeholder = {
                Text("Going to more campus events.")
            },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )

        Button(
            enabled = !busy,
            onClick = {
                scope.launch {
                    busy = true
                    message = null
                    try {
                        android.util.Log.d(
                            "AnchorProfile",
                            "UID=${user.uid}, " +
                                    "username='${user.username}', " +
                                    "displayName='${user.displayName}'"
                        )
                        repository.saveMyProfile(
                            user, aboutMe, wantToTry
                        )
                        published = true
                        message = "Profile saved!"
                    } catch (e: Exception) {
                        message = e.localizedMessage
                    } finally {
                        busy = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (published) "Save Profile Changes"
                else "Publish My Profile"
            )
        }

        if (published) {
            OutlinedButton(
                enabled = !busy,
                onClick = {
                    scope.launch {
                        busy = true
                        message = null
                        try {
                            repository.deleteMyProfile()
                            published = false
                            message = "Shareable profile removed."
                        } catch (e: Exception) {
                            message = e.localizedMessage
                        } finally {
                            busy = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Remove Shareable Profile")
            }
        }

        message?.let { Text(it) }
    }
}


