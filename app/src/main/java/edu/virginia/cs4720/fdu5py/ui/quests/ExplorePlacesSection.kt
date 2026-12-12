
package edu.virginia.cs4720.fdu5py.ui.quests

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.firestore.GeoPoint
import edu.virginia.cs4720.fdu5py.data.model.Goal
import edu.virginia.cs4720.fdu5py.data.model.Quest
import edu.virginia.cs4720.fdu5py.data.repository.GeoapifyRepository
import edu.virginia.cs4720.fdu5py.data.repository.NearbyPlace
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

// Turn a real place into an Anchor location quest.
private fun NearbyPlace.toAnchorQuest(): Quest {
    val hash = MessageDigest.getInstance("SHA-256")
        .digest(id.toByteArray(Charsets.UTF_8))
        .take(12)
        .joinToString("") {
            "%02x".format(it.toInt() and 0xff)
        }

    val questTitle: String
    val questDescription: String
    val questCategory: String

    when (category) {
        "Café" -> {
            questTitle = "Take a Phone-Free Break at $name"
            questDescription =
                "Visit $name and spend 10 minutes enjoying " +
                        "the atmosphere without scrolling. " +
                        "Bring a friend if you'd like."
            questCategory = "social"
        }

        "Library" -> {
            questTitle = "Discover Something New at $name"
            questDescription =
                "Visit $name and explore a book, topic, or " +
                        "study spot you haven't tried before."
            questCategory = "mindful"
        }

        "Museum" -> {
            questTitle = "Find Inspiration at $name"
            questDescription =
                "Visit $name and discover something " +
                        "interesting about art, culture, or history. " +
                        "Check opening hours before visiting."
            questCategory = "creative"
        }

        "Park" -> {
            questTitle = "Take a Mindful Walk at $name"
            questDescription =
                "Visit $name and spend 10 minutes walking " +
                        "or enjoying nature without checking your phone."
            questCategory = "outdoors"
        }

        else -> {
            questTitle = "Explore $name"
            questDescription =
                "Visit this location and spend a few minutes " +
                        "exploring without distractions."
            questCategory = "outdoors"
        }
    }

    return Quest(
        id = "geoapify_$hash",
        title = questTitle,
        description = questDescription,
        category = questCategory,
        requiresLocation = true,
        location = GeoPoint(latitude, longitude),
        placeName = name,
        checkInRadiusMeters = 100.0,
        allowsBuddy = false,
        featuredWeek = ""
    )
}

@Composable
fun ExplorePlacesSection(goals: List<Goal> = emptyList()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { GeoapifyRepository() }

    // Use UVA as the initial discovery area.
    var latitude by rememberSaveable {
        mutableDoubleStateOf(38.0356)
    }

    var longitude by rememberSaveable {
        mutableDoubleStateOf(-78.5034)
    }

    var usingGps by rememberSaveable {
        mutableStateOf(false)
    }

    var places by remember {
        mutableStateOf<List<NearbyPlace>>(emptyList())
    }

    var selectedPlaceId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var loading by remember {
        mutableStateOf(false)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    var refresh by remember {
        mutableIntStateOf(0)
    }

    val selectedPlace = places.find {
        it.id == selectedPlaceId
    }

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    fun updateLocation() {
        if (!hasPermission()) {
            error = "Precise location permission required."
            return
        }

        scope.launch {
            loading = true
            error = null

            try {
                val token = CancellationTokenSource()

                val location = try {
                    LocationServices
                        .getFusedLocationProviderClient(context)
                        .getCurrentLocation(
                            Priority.PRIORITY_HIGH_ACCURACY,
                            token.token
                        )
                        .await()
                } finally {
                    token.cancel()
                }

                if (location != null) {
                    latitude = location.latitude
                    longitude = location.longitude
                    usingGps = true
                    refresh++
                } else {
                    error = "Unable to determine your location."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.localizedMessage
                    ?: "GPS unavailable."
            } finally {
                loading = false
            }
        }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            val granted =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true

            if (granted) {
                updateLocation()
            } else {
                error = "Enable precise location in Android Settings."
            }
        }

    LaunchedEffect(latitude, longitude, refresh) {
        loading = true
        error = null

        try {
            places = repository.findNearby(
                latitude,
                longitude
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = "Unable to load nearby quests: " +
                    (e.localizedMessage ?: "Unknown error")
        } finally {
            loading = false
        }
    }

    // Open the same Quest Detail screen used by Firestore quests.
    if (selectedPlace != null) {
        val quest = remember(selectedPlace) {
            selectedPlace.toAnchorQuest()
        }

        QuestDetailScreen(
            quest = quest,
            goals = goals,
            onBack = {
                selectedPlaceId = null
            }
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Quests Near You",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Text(
            if (usingGps) {
                "Real activities generated near your location."
            } else {
                "Explore activities around UVA Grounds."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (hasPermission()) {
                        updateLocation()
                    } else {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            )
                        )
                    }
                }
            ) {
                Text("Use My GPS")
            }

            OutlinedButton(
                onClick = { refresh++ }
            ) {
                Text("Refresh")
            }
        }

        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        error?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (!loading && places.isEmpty() && error == null) {
            Text("No nearby places found.")
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 4.dp,
                bottom = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = places,
                key = { it.id }
            ) { place ->
                val quest = remember(place) {
                    place.toAnchorQuest()
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor =
                            MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            place.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            quest.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            quest.description,
                            style = MaterialTheme.typography.bodySmall,
                            color =
                                MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3
                        )

                        Text(
                            "Location quest • ${place.name}",
                            style = MaterialTheme.typography.labelSmall
                        )

                        Row(
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    selectedPlaceId = place.id
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Start Quest")
                            }

                            OutlinedButton(
                                onClick = {
                                    val uri = Uri.parse(
                                        "geo:${place.latitude}," +
                                                "${place.longitude}" +
                                                "?q=${place.latitude}," +
                                                "${place.longitude}"
                                    )

                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        uri
                                    )

                                    try {
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        error = "No maps app available."
                                    }
                                }
                            ) {
                                Text("Directions")
                            }
                        }
                    }
                }
            }
        }
    }
}

