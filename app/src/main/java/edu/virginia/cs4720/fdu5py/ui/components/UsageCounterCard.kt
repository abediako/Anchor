
package edu.virginia.cs4720.fdu5py.ui.components

import android.content.Intent
import android.provider.Settings
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import edu.virginia.cs4720.fdu5py.data.repository.AnchorSettings
import edu.virginia.cs4720.fdu5py.data.repository.UsageRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun UsageCounterCard(
    settings: AnchorSettings
) {
    val context = LocalContext.current

    val repository = remember(context) {
        UsageRepository(context.applicationContext)
    }

    val scope = rememberCoroutineScope()

    var hasPermission by remember {
        mutableStateOf(false)
    }

    var usageMinutes by remember {
        mutableLongStateOf(0L)
    }

    var isRefreshing by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    suspend fun refresh() {
        isRefreshing = true
        error = null

        try {
            hasPermission = repository.hasUsagePermission()

            usageMinutes = if (hasPermission) {
                withContext(Dispatchers.IO) {
                    repository.getTodayUsageMinutes(
                        settings.watchedApps
                    )
                }
            } else {
                0L
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("AnchorUsage", "Usage refresh failed", e)
            error = "Unable to load screen time."
        } finally {
            isRefreshing = false
        }
    }

    LifecycleResumeEffect(settings.watchedApps) {
        val job = scope.launch {
            while (isActive) {
                refresh()
                delay(30_000L)
            }
        }

        onPauseOrDispose {
            job.cancel()
        }
    }

    val colors = MaterialTheme.colorScheme
    val thresholdReached =
        hasPermission &&
                usageMinutes >= settings.nudgeAfterMinutes

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = colors.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = CircleShape,
                color = colors.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "◷",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onPrimaryContainer
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                when {
                    !hasPermission && !isRefreshing -> {
                        Text(
                            "Doomscrolling Counter",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleSmall
                        )

                        Text(
                            "Enable Usage Access to track screen time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )

                        TextButton(
                            onClick = {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_USAGE_ACCESS_SETTINGS
                                    )
                                )
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Enable Usage Access")
                        }
                    }

                    else -> {
                        Text(
                            text = "Doomscrolling: about $usageMinutes min",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleSmall
                        )

                        Text(
                            text = if (thresholdReached) {
                                "Time for a break. Try an Anchor quest!"
                            } else {
                                "You're building healthier screen habits."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )

                        if (isRefreshing) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error
                    )
                }
            }
        }
    }
}
