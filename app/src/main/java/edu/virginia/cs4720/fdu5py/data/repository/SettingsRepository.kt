
package edu.virginia.cs4720.fdu5py.data.repository

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.anchorSettingsDataStore by preferencesDataStore(
    name = "anchor_settings"
)

data class AnchorSettings(
    val nudgeAfterMinutes: Int = 20,
    val nudgesPerDay: Int = 3,
    val useLocation: Boolean = true,
    val watchedApps: Set<String> = setOf(
        "com.android.chrome",
        "com.instagram.android",
        "com.zhiliaoapp.musically",
        "com.pinterest"
    )
)

object WatchedAppOptions {
    val packages = linkedMapOf(
        "Chrome" to "com.android.chrome",
        "Instagram" to "com.instagram.android",
        "TikTok" to "com.zhiliaoapp.musically",
        "Pinterest" to "com.pinterest",
        "YouTube" to "com.google.android.youtube",
        "Reddit" to "com.reddit.frontpage",
        "Facebook" to "com.facebook.katana",
        "X" to "com.twitter.android",
        "Snapchat" to "com.snapchat.android"
    )
}

class SettingsRepository(
    private val context: Context
) {
    private object Keys {
        val NUDGE_AFTER = intPreferencesKey("nudge_after")
        val NUDGES_PER_DAY = intPreferencesKey("nudges_per_day")
        val USE_LOCATION = booleanPreferencesKey("use_location")
        val WATCHED_APPS = stringSetPreferencesKey("watched_apps")
    }

    val settings: Flow<AnchorSettings> =
        context.anchorSettingsDataStore.data.map { prefs ->
            AnchorSettings(
                nudgeAfterMinutes = prefs[Keys.NUDGE_AFTER] ?: 20,
                nudgesPerDay = prefs[Keys.NUDGES_PER_DAY] ?: 3,
                useLocation = prefs[Keys.USE_LOCATION] ?: true,
                watchedApps = prefs[Keys.WATCHED_APPS]
                    ?: AnchorSettings().watchedApps
            )
        }

    suspend fun setNudgeAfter(minutes: Int) {
        context.anchorSettingsDataStore.edit {
            it[Keys.NUDGE_AFTER] = minutes
        }
    }

    suspend fun setNudgesPerDay(count: Int) {
        context.anchorSettingsDataStore.edit {
            it[Keys.NUDGES_PER_DAY] = count
        }
    }

    suspend fun setUseLocation(enabled: Boolean) {
        context.anchorSettingsDataStore.edit {
            it[Keys.USE_LOCATION] = enabled
        }
    }

    suspend fun setWatchedApp(
        packageName: String,
        enabled: Boolean
    ) {
        context.anchorSettingsDataStore.edit { prefs ->
            val current = (
                    prefs[Keys.WATCHED_APPS]
                        ?: AnchorSettings().watchedApps
                    ).toMutableSet()

            if (enabled) current.add(packageName)
            else current.remove(packageName)

            prefs[Keys.WATCHED_APPS] = current
        }
    }
}
