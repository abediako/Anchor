
package edu.virginia.cs4720.fdu5py.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import edu.virginia.cs4720.fdu5py.data.model.User
import edu.virginia.cs4720.fdu5py.data.model.QuestStats
import edu.virginia.cs4720.fdu5py.data.repository.QuestStatsRepository
import edu.virginia.cs4720.fdu5py.ui.quests.BuddySessionsSection

@Composable
fun ProfileScreen(
    user: User,
    isSaving: Boolean,
    errorMessage: String?,
    onSaveName: (String) -> Unit,
    onLogout: () -> Unit
) {
    var displayName by rememberSaveable(user.uid) {
        mutableStateOf(user.displayName)
    }

    var questStats by remember(user.uid) {
        mutableStateOf(QuestStats())
    }

    var statsLoading by remember(user.uid) {
        mutableStateOf(true)
    }

    var statsError by remember(user.uid) {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(user.uid) {
        statsLoading = true
        statsError = null

        try {
            QuestStatsRepository().observeStats()
                .collect { updatedStats ->
                    questStats = updatedStats
                    statsLoading = false
                }
        } catch (e: Exception) {
            statsError = e.localizedMessage
                ?: "Unable to load activity."
            statsLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Your Profile",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )

        DefaultProfileAvatar()

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                user.displayName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                "@${user.username}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // EDIT PROFILE
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Account",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Text(
                    user.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                errorMessage?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = { onSaveName(displayName) },
                    enabled = !isSaving &&
                            displayName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (isSaving) "Saving..."
                        else "Save Changes"
                    )
                }
            }
        }

        // ACTIVITY
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "My Activity",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            if (statsLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {
                    ProfileStatCard(
                        number = questStats.completedQuests,
                        label = "Quests completed",
                        modifier = Modifier.weight(1f)
                    )

                    ProfileStatCard(
                        number = questStats.completedWithBuddy,
                        label = "With a buddy",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            statsError?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        // PUBLIC BUDDY PROFILE
        HorizontalDivider()

        BuddyPublicProfileSection(user = user)

        // INVITATIONS
        HorizontalDivider()

        BuddySessionsSection()

        // SETTINGS
        HorizontalDivider()

        Text(
            "App Preferences",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth()
        )

        ProfileSettingsSection()

        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Sign Out")
        }
    }
}

@Composable
private fun ProfileStatCard(
    number: Int,
    label: String,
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
                "$number",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color =
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
