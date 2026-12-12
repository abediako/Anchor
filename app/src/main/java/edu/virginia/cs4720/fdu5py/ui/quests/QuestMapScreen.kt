
package edu.virginia.cs4720.fdu5py.ui.quests

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*

import edu.virginia.cs4720.fdu5py.data.model.Goal
import edu.virginia.cs4720.fdu5py.data.model.Quest
import edu.virginia.cs4720.fdu5py.data.repository.AnchorSettings
import edu.virginia.cs4720.fdu5py.data.repository.SettingsRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestMapScreen(
    quests: List<Quest>,
    goals: List<Goal> = emptyList(),
    initialQuestId: String? = null
) {
    val context = LocalContext.current

    val settingsRepository = remember(context) {
        SettingsRepository(context.applicationContext)
    }

    val settings by settingsRepository.settings.collectAsState(
        initial = AnchorSettings()
    )

    // Remember the selected quest when the phone rotates.
    var selectedQuestId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(initialQuestId) {
        if (initialQuestId != null) {
            selectedQuestId = initialQuestId
        }
    }

    var openedQuestId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var showNearbyPlaces by rememberSaveable {
        mutableStateOf(false)
    }

    // Only quests with valid coordinates should receive map pins.
    val locationQuests = quests.filter { quest ->
        val location = quest.location

        quest.requiresLocation &&
                location != null &&
                location.latitude in -90.0..90.0 &&
                location.longitude in -180.0..180.0 &&
                !(location.latitude == 0.0 &&
                        location.longitude == 0.0)
    }

    // Temporary debug logs to diagnose missing pins.
    LaunchedEffect(quests) {
        Log.d(
            "AnchorMap",
            "Total quests: ${quests.size}; " +
                    "valid location quests: ${locationQuests.size}"
        )

        quests.forEach { quest ->
            Log.d(
                "AnchorMap",
                "${quest.title} | " +
                        "requiresLocation=${quest.requiresLocation} | " +
                        "location=${quest.location}"
            )
        }
    }

    val selectedQuest = locationQuests.find {
        it.id == selectedQuestId
    }

    val openedQuest = quests.find {
        it.id == openedQuestId
    }

    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(38.0356, -78.5034),
            14f
        )
    }

    LaunchedEffect(initialQuestId, quests) {
        val quest = quests.find {
            it.id == initialQuestId &&
                    it.requiresLocation &&
                    it.location != null
        }

        val location = quest?.location

        if (location != null) {
            cameraState.animate(
                update = com.google.android.gms.maps.CameraUpdateFactory
                    .newLatLngZoom(
                        LatLng(
                            location.latitude,
                            location.longitude
                        ),
                        16f
                    )
            )
        }
    }

    // Center on a real location quest after quest data loads.
    var cameraInitialized by rememberSaveable {
        mutableStateOf(false)
    }

    LaunchedEffect(locationQuests) {
        if (!cameraInitialized && locationQuests.isNotEmpty()) {
            val firstLocation = locationQuests.first().location!!

            cameraState.position = CameraPosition.fromLatLngZoom(
                LatLng(
                    firstLocation.latitude,
                    firstLocation.longitude
                ),
                15f
            )

            cameraInitialized = true
        }
    }

    // Open Quest Detail instead of the map when a quest is selected.
    if (openedQuest != null) {
        QuestDetailScreen(
            quest = openedQuest,
            goals = goals,
            onBack = {
                openedQuestId = null
            }
        )
        return
    }

    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // HEADER
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 16.dp,
                    vertical = 12.dp
                ),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "Explore",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Find something worth putting your phone down for.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )

        }

        // MAP
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when {
                !settings.useLocation -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Location quests are disabled.\n" +
                                    "Enable them in Profile settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                locationQuests.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No location quests available yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraState
                    ) {
                        locationQuests.forEach { quest ->
                            val location = quest.location!!

                            key(quest.id) {
                                Marker(
                                    state = rememberUpdatedMarkerState(
                                        position = LatLng(
                                            location.latitude,
                                            location.longitude
                                        )
                                    ),
                                    title = quest.title,
                                    snippet = quest.placeName,
                                    onClick = {
                                        selectedQuestId = quest.id
                                        false
                                    }
                                )
                            }
                        }
                    }

                    // FLOATING MAP COUNTER
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp),
                        shape = RoundedCornerShape(50),
                        color = colors.surface,
                        shadowElevation = 4.dp
                    ) {
                        Text(
                            text = "${locationQuests.size} location quests",
                            modifier = Modifier.padding(
                                horizontal = 16.dp,
                                vertical = 10.dp
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface
                        )
                    }
                }
            }
        }

        // SELECTED LOCATION QUEST PREVIEW
        if (selectedQuest != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 12.dp,
                        vertical = 8.dp
                    ),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = colors.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedQuest.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )

                        TextButton(
                            onClick = {
                                selectedQuestId = null
                            }
                        ) {
                            Text("Close")
                        }
                    }

                    Text(
                        text = selectedQuest.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onPrimaryContainer,
                        maxLines = 2
                    )

                    if (selectedQuest.placeName.isNotBlank()) {
                        Text(
                            text = selectedQuest.placeName,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onPrimaryContainer
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.surface
                        ) {
                            Text(
                                text = if (selectedQuest.allowsBuddy) {
                                    "Buddy optional"
                                } else {
                                    "Solo quest"
                                },
                                modifier = Modifier.padding(
                                    horizontal = 10.dp,
                                    vertical = 6.dp
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurface
                            )
                        }

                        Text(
                            text = "Check in within " +
                                    "${selectedQuest.checkInRadiusMeters.toInt()} m",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimaryContainer
                        )
                    }

                    Button(
                        onClick = {
                            openedQuestId = selectedQuest.id
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Open Quest")
                    }
                }
            }
        }

        // AVAILABLE QUESTS
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Available Quests",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "${quests.size} total",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 144.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = quests,
                    key = { it.id }
                ) { quest ->
                    OutlinedCard(
                        onClick = {
                            openedQuestId = quest.id
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement =
                                Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement =
                                    Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = quest.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = if (quest.requiresLocation) {
                                        "Location quest"
                                    } else {
                                        "Anywhere quest"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }

                            Text(
                                text = "›",
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.primary
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    showNearbyPlaces = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 16.dp,
                        vertical = 4.dp
                    ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Find More Quests Nearby")
            }
        }
    }

    // GEOAPIFY NEARBY PLACES
    if (showNearbyPlaces) {
        ModalBottomSheet(
            onDismissRequest = {
                showNearbyPlaces = false
            },
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 16.dp,
                        vertical = 8.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Quests Near You",
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = "Find real places nearby to explore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(
                            min = 250.dp,
                            max = 450.dp
                        )
                ) {
                    ExplorePlacesSection(
                        goals = goals
                    )
                }
            }
        }
    }
}
