package edu.virginia.cs4720.fdu5py.ui.quests

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.virginia.cs4720.fdu5py.data.model.Quest
import edu.virginia.cs4720.fdu5py.data.model.Goal
import edu.virginia.cs4720.fdu5py.data.repository.GoalRepository
import kotlinx.coroutines.launch


@Composable
fun QuestDetailScreen(
    quest: Quest,
    onBack: () -> Unit,
    goals: List<Goal> = emptyList()
) {
    val context = LocalContext.current

    val vm: QuestViewModel = viewModel(
        key = "quest-${quest.id}"
    )
    val state by vm.uiState.collectAsState()


    val goalRepository = remember { GoalRepository() }
    val scope = rememberCoroutineScope()

    var linkedGoalId by remember(quest.id) {
        mutableStateOf<String?>(null)
    }

    var linkLoading by remember(quest.id) {
        mutableStateOf(true)
    }

    var linkSaving by remember(quest.id) {
        mutableStateOf(false)
    }

    var goalMenuExpanded by remember {
        mutableStateOf(false)
    }

    var linkError by remember {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(quest.id) {
        linkLoading = true

        try {
            linkedGoalId =
                goalRepository.getLinkedGoalId(quest.id)

            // Recover a goal credit if the quest was completed
            // but the app closed before synchronization finished.
            goalRepository.syncQuestCredit(quest.id)
        } catch (e: Exception) {
            linkError = e.localizedMessage
                ?: "Unable to load linked goal."
        } finally {
            linkLoading = false
        }
    }


    LaunchedEffect(quest.id) {
        vm.loadProgress(quest.id)
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            if (permissions[Manifest.permission.ACCESS_FINE_LOCATION]
                == true) {
                vm.checkIn(quest, context)
            }
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back to quests")
        }

        Text(
            quest.title,
            style = MaterialTheme.typography.headlineMedium
        )

        Text(
            quest.description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(
                quest.category.replaceFirstChar {
                    it.uppercase()
                },
                modifier = Modifier.padding(
                    horizontal = 12.dp,
                    vertical = 8.dp
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        if (quest.requiresLocation) {
            Text("Location: ${quest.placeName}")

            Text(
                "Check-in radius: " +
                        "${(quest.checkInRadiusMeters * 3.28084).toInt()} feet"
            )
        } else {
            Text("This quest can be completed anywhere.")
        }

        HorizontalDivider()

        if (state.isLoading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        state.errorMessage?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error
            )
        }

        state.message?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.primary
            )
        }


        HorizontalDivider()

        Text(
            "Contribute to a Goal",
            style = MaterialTheme.typography.titleMedium
        )

        val linkedGoal = goals.find { it.id == linkedGoalId }

        if (linkLoading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text(
                if (linkedGoal != null) {
                    "Linked to: ${linkedGoal.title}"
                } else {
                    "This quest is not linked to a goal."
                },
                style = MaterialTheme.typography.bodyMedium
            )

            Box {
                OutlinedButton(
                    onClick = { goalMenuExpanded = true },
                    enabled = !linkSaving &&
                            (linkedGoalId == null ||
                                    goals.any {
                                        it.id == linkedGoalId && !it.completed
                                    })
                ) {
                    Text(
                        if (linkedGoalId == null) {
                            "Link to Goal"
                        } else {
                            "Change Goal"
                        }
                    )
                }

                DropdownMenu(
                    expanded = goalMenuExpanded,
                    onDismissRequest = {
                        goalMenuExpanded = false
                    }
                ) {
                    goals.filter { !it.completed }
                        .forEach { goal ->
                            DropdownMenuItem(
                                text = {
                                    Text(goal.title)
                                },
                                onClick = {
                                    goalMenuExpanded = false
                                    linkSaving = true
                                    linkError = null

                                    scope.launch {
                                        try {
                                            goalRepository.linkQuestToGoal(
                                                quest.id,
                                                goal.id
                                            )

                                            linkedGoalId = goal.id
                                        } catch (e: Exception) {
                                            linkError =
                                                e.localizedMessage
                                                    ?: "Could not link goal."
                                        } finally {
                                            linkSaving = false
                                        }
                                    }
                                }
                            )
                        }
                }
            }
        }

        if (linkSaving) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        linkError?.let { error ->
            Text(
                error,
                color = MaterialTheme.colorScheme.error
            )
        }

        HorizontalDivider()


        val status = state.progress?.status ?: "not_started"

        when {
            status == "completed" -> {
                Text(
                    "Quest Complete!",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            status == "checked_in" -> {
                Text("You're checked in.")

                Button(
                    onClick = { vm.completeQuest(quest) },
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Mark as Complete")
                }
            }

            quest.requiresLocation -> {
                Button(
                    onClick = {
                        val hasFinePermission =
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED

                        if (hasFinePermission) {
                            vm.checkIn(quest, context)
                        } else {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !state.isLoading &&
                            state.errorMessage == null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Check In at Location")
                }
            }

            else -> {
                Button(
                    onClick = { vm.completeQuest(quest) },
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Mark as Complete")
                }
            }
        }

        if (state.errorMessage != null) {
            TextButton(
                onClick = { vm.loadProgress(quest.id) }
            ) {
                Text("Retry / Reload Quest")
            }
        }
        if (quest.allowsBuddy && status != "completed") {
            BuddyInviteForm(quest = quest)

            Spacer(modifier = Modifier.height(16.dp))

            BuddyDiscoverySection(quest = quest)
        }
    }
}
