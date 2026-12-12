
package edu.virginia.cs4720.fdu5py.ui.profile

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap

private data class InstalledApp(
    val name: String,
    val packageName: String
)

private fun getInstalledApps(context: Context): List<InstalledApp> {
    val pm = context.packageManager

    val intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }

    val results = if (Build.VERSION.SDK_INT >= 33) {
        pm.queryIntentActivities(
            intent,
            PackageManager.ResolveInfoFlags.of(0L)
        )
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, 0)
    }

    return results.mapNotNull { info ->
        val packageName = info.activityInfo?.packageName
            ?: return@mapNotNull null

        if (packageName == context.packageName) {
            return@mapNotNull null
        }

        InstalledApp(
            name = info.loadLabel(pm).toString(),
            packageName = packageName
        )
    }
        .distinctBy { it.packageName }
        .sortedBy { it.name.lowercase() }
}

@Composable
private fun AppIcon(
    packageName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val bitmap = remember(packageName) {
        runCatching {
            context.packageManager
                .getApplicationIcon(packageName)
                .toBitmap(width = 96, height = 96)
                .asImageBitmap()
        }.getOrNull()
    }

    if (bitmap != null) {
        androidx.compose.foundation.Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = modifier.size(36.dp),
            contentScale = ContentScale.Fit
        )
    } else {
        Surface(
            modifier = modifier.size(36.dp),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Box(
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "APP",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun AppTile(
    app: InstalledApp,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(100.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = if (selected) {
            BorderStroke(
                2.dp,
                MaterialTheme.colorScheme.primary
            )
        } else null
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AppIcon(app.packageName)

            Spacer(Modifier.height(5.dp))

            Text(
                app.name,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            if (selected) {
                Text(
                    "✓",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
fun WatchedAppsPicker(
    watchedApps: Set<String>,
    onToggleApp: (String, Boolean) -> Unit
) {
    val context = LocalContext.current

    val installedApps = remember(context) {
        getInstalledApps(context)
    }

    var showAllApps by remember {
        mutableStateOf(false)
    }

    val sortedApps = installedApps.sortedWith(
        compareByDescending<InstalledApp> {
            it.packageName in watchedApps
        }.thenBy { it.name.lowercase() }
    )

    val visibleApps = sortedApps.take(6)

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Watched Apps",
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            "Choose which installed apps count toward " +
                    "your screen-time total.",
            style = MaterialTheme.typography.bodySmall
        )

        Text(
            "${installedApps.count { it.packageName in watchedApps }} " +
                    "apps selected",
            style = MaterialTheme.typography.labelMedium
        )

        if (installedApps.isEmpty()) {
            Text("No installed apps found.")
        }

        visibleApps.chunked(3).forEach { rowApps ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowApps.forEach { app ->
                    AppTile(
                        app = app,
                        selected = app.packageName in watchedApps,
                        onClick = {
                            onToggleApp(
                                app.packageName,
                                app.packageName !in watchedApps
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                repeat(3 - rowApps.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        OutlinedButton(
            onClick = { showAllApps = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("See All Installed Apps")
        }
    }

    if (showAllApps) {
        AlertDialog(
            onDismissRequest = { showAllApps = false },
            title = { Text("Choose Watched Apps") },
            text = {
                Column(
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Tap an app to include or exclude it.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 420.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            installedApps,
                            key = { it.packageName }
                        ) { app ->
                            val selected =
                                app.packageName in watchedApps

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme
                                        .primaryContainer
                                } else {
                                    MaterialTheme.colorScheme
                                        .surfaceVariant
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onToggleApp(
                                            app.packageName,
                                            !selected
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment =
                                        Alignment.CenterVertically,
                                    horizontalArrangement =
                                        Arrangement.spacedBy(12.dp)
                                ) {
                                    AppIcon(app.packageName)

                                    Text(
                                        app.name,
                                        modifier = Modifier.weight(1f)
                                    )

                                    if (selected) {
                                        Text("✓")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showAllApps = false }
                ) {
                    Text("Done")
                }
            }
        )
    }
}
