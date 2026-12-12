
package edu.virginia.cs4720.fdu5py.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import edu.virginia.cs4720.fdu5py.ui.components.*
import edu.virginia.cs4720.fdu5py.ui.goals.*
import edu.virginia.cs4720.fdu5py.ui.quests.QuestDetailScreen
import edu.virginia.cs4720.fdu5py.data.repository.*
import kotlinx.coroutines.flow.collectLatest
import edu.virginia.cs4720.fdu5py.ui.components.GoalsInProgressCard
import edu.virginia.cs4720.fdu5py.ui.components.UsageCounterCard
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    displayName: String,
    uiState: HomeUiState,
    goalState: GoalUiState,
    onRefresh: () -> Unit,
    onCreateGoal: (String, String, String, Int) -> Unit,
    onLogProgress: (String) -> Unit,
    onOpenGoals: () -> Unit,
    onOpenQuestOnMap: (String) -> Unit,
    homeNavigationRequest: Int = 0
) {
    val context = LocalContext.current

    val settingsRepository = remember(context) {
        SettingsRepository(context.applicationContext)
    }

    val settings by settingsRepository.settings.collectAsState(
        initial = AnchorSettings()
    )

    var featuredQuestIndex by rememberSaveable {
        mutableIntStateOf(0)
    }

    var selectedQuestId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(homeNavigationRequest) {
        selectedQuestId = null
    }

    val quests = uiState.quests


    var featuredWeek by remember {
        mutableLongStateOf(currentFeaturedWeek())
    }

// Recheck periodically so a new week is picked up
// even if Anchor remains open across midnight Monday.
    LaunchedEffect(Unit) {
        while (true) {
            featuredWeek = currentFeaturedWeek()
            delay(60_000L)
        }
    }

    val weeklyFeatured = remember(quests, featuredWeek) {
        selectWeeklyFeaturedQuests(
            quests = quests,
            week = featuredWeek
        )
    }


    val selectedQuest = quests.find {
        it.id == selectedQuestId
    }

    if (selectedQuestId != null && selectedQuest != null) {
        QuestDetailScreen(
            quest = selectedQuest,
            goals = goalState.goals,
            onBack = { selectedQuestId = null }
        )
        return
    }

    val featuredQuest = if (quests.isNotEmpty()) {
        quests[featuredQuestIndex % quests.size]
    } else {
        null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Today",
                style = MaterialTheme.typography.headlineLarge
            )

            Text(
                "Hi, ${displayName.ifBlank { "there" }}!",
                style = MaterialTheme.typography.titleMedium
            )

            Text("Less scrolling. More living.")
        }

        item {
            when {
                featuredQuest != null -> {
                    DailyQuestCard(
                        quest = featuredQuest,
                        onStart = {
                            if (featuredQuest.requiresLocation) {
                                onOpenQuestOnMap(featuredQuest.id)
                            } else {
                                selectedQuestId = featuredQuest.id
                            }
                        },
                        onSwap = {
                            featuredQuestIndex =
                                (featuredQuestIndex + 1) % quests.size
                        }
                    )
                }

                uiState.isLoading -> {
                    CircularProgressIndicator()
                }

                else -> {
                    Text("No daily quest available yet.")

                    TextButton(onClick = onRefresh) {
                        Text("Refresh quests")
                    }
                }
            }
        }

        item {
            UsageCounterCard(settings = settings)
        }



        item {
            Column {
                GoalsInProgressCard(uiState = goalState)

                TextButton(
                    onClick = onOpenGoals,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("View All Goals →")
                }
            }
        }


        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Featured This Week",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "${weeklyFeatured.size} QUESTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (weeklyFeatured.isEmpty()) {
                    Text(
                        "Featured quests will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color =
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    weeklyFeatured.chunked(2).forEach { rowQuests ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement =
                                Arrangement.spacedBy(10.dp)
                        ) {
                            rowQuests.forEach { quest ->
                                Card(
                                    onClick = {
                                        selectedQuestId = quest.id
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(150.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor =
                                            MaterialTheme.colorScheme
                                                .surfaceVariant
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(14.dp),
                                        verticalArrangement =
                                            Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            quest.category.uppercase(),
                                            style =
                                                MaterialTheme.typography.labelSmall,
                                            color =
                                                MaterialTheme.colorScheme.primary
                                        )

                                        Text(
                                            quest.title,
                                            style =
                                                MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 3
                                        )

                                        Text(
                                            if (quest.requiresLocation) {
                                                "Location quest"
                                            } else {
                                                "Anywhere quest"
                                            },
                                            style =
                                                MaterialTheme.typography.labelSmall,
                                            color =
                                                MaterialTheme.colorScheme
                                                    .onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (rowQuests.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }



    }
}
