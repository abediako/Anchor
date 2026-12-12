
package edu.virginia.cs4720.fdu5py.ui.profile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

import edu.virginia.cs4720.fdu5py.data.repository.AnchorSettings
import edu.virginia.cs4720.fdu5py.data.repository.SettingsRepository
import edu.virginia.cs4720.fdu5py.data.repository.UsageRepository
import kotlinx.coroutines.launch

@Composable
fun ProfileSettingsSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val repository = remember(context) {
        SettingsRepository(context.applicationContext)
    }

    val usageRepository = remember(context) {
        UsageRepository(context.applicationContext)
    }

    val settings by repository.settings.collectAsState(
        initial = AnchorSettings()
    )

    var hasUsageAccess by remember {
        mutableStateOf(false)
    }

    var hasPreciseLocation by remember {
        mutableStateOf(false)
    }

    // Update permission status whenever the user returns
    // from Android Settings to Anchor.
    LifecycleResumeEffect(Unit) {
        hasUsageAccess = usageRepository.hasUsagePermission()

        hasPreciseLocation =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        onPauseOrDispose { }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { results ->
            hasPreciseLocation =
                results[Manifest.permission.ACCESS_FINE_LOCATION] == true
        }

    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // SCREEN TIME SETTINGS
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = colors.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Screen Time & Nudges",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    "Choose when Anchor should suggest a break.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Nudge me after",
                        style = MaterialTheme.typography.titleSmall
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement =
                            Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(3, 10, 20, 30).forEach { minutes ->
                            FilterChip(
                                selected =
                                    settings.nudgeAfterMinutes == minutes,
                                onClick = {
                                    scope.launch {
                                        repository.setNudgeAfter(minutes)
                                    }
                                },
                                label = { Text("$minutes m") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Nudges per day",
                        style = MaterialTheme.typography.titleSmall
                    )

                    Row(
                        horizontalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1, 3, 5).forEach { count ->
                            FilterChip(
                                selected = settings.nudgesPerDay == count,
                                onClick = {
                                    scope.launch {
                                        repository.setNudgesPerDay(count)
                                    }
                                },
                                label = { Text("$count per day") }
                            )
                        }
                    }
                }

                HorizontalDivider()

                Text(
                    "Usage Access",
                    style = MaterialTheme.typography.titleSmall
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                            if (hasUsageAccess) {
                                "Permission granted"
                            } else {
                                "Permission required"
                            },
                            style =
                                MaterialTheme.typography.bodyMedium,
                            color = if (hasUsageAccess) {
                                colors.primary
                            } else {
                                colors.onSurfaceVariant
                            }
                        )

                        Text(
                            "Used to calculate time spent in " +
                                    "your selected apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_USAGE_ACCESS_SETTINGS
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (hasUsageAccess) {
                            "Manage Usage Access"
                        } else {
                            "Enable Usage Access"
                        }
                    )
                }
            }
        }

        // WATCHED APPS
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = colors.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                WatchedAppsPicker(
                    watchedApps = settings.watchedApps,
                    onToggleApp = { packageName, enabled ->
                        scope.launch {
                            repository.setWatchedApp(
                                packageName,
                                enabled
                            )
                        }
                    }
                )
            }
        }

        // LOCATION SETTINGS
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = colors.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Location & Exploration",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement =
                            Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "Use my location",
                            style = MaterialTheme.typography.titleSmall
                        )

                        Text(
                            "Enable location-based quests " +
                                    "and nearby-place discovery.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }

                    Switch(
                        checked = settings.useLocation,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                repository.setUseLocation(enabled)
                            }
                        }
                    )
                }

                if (settings.useLocation) {
                    HorizontalDivider()

                    Text(
                        "Precise GPS",
                        style = MaterialTheme.typography.titleSmall
                    )

                    Text(
                        if (hasPreciseLocation) {
                            "Location permission granted."
                        } else {
                            "Precise location permission is " +
                                    "required for quest check-ins."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasPreciseLocation) {
                            colors.primary
                        } else {
                            colors.onSurfaceVariant
                        }
                    )

                    if (!hasPreciseLocation) {
                        OutlinedButton(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission
                                            .ACCESS_COARSE_LOCATION,
                                        Manifest.permission
                                            .ACCESS_FINE_LOCATION
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Enable Precise Location")
                        }
                    }
                }
            }
        }

        // PRIVACY NOTE
        Text(
            "Preferences are saved on this device. " +
                    "Screen-time notifications while using other " +
                    "apps are not yet implemented.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}
