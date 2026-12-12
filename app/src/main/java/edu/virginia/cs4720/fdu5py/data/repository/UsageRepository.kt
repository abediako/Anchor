
package edu.virginia.cs4720.fdu5py.data.repository

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import java.util.Calendar

class UsageRepository(
    private val context: Context
) {
    fun hasUsagePermission(): Boolean {
        val appOps = context.getSystemService(
            Context.APP_OPS_SERVICE
        ) as AppOpsManager

        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )

        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getTodayUsageMinutes(
        watchedPackages: Set<String>
    ): Long {
        if (!hasUsagePermission()) return 0L
        if (watchedPackages.isEmpty()) return 0L

        val now = System.currentTimeMillis()

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val startOfDay = calendar.timeInMillis

        val manager = context.getSystemService(
            Context.USAGE_STATS_SERVICE
        ) as UsageStatsManager

        val events = manager.queryEvents(startOfDay, now)
            ?: return 0L

        val event = UsageEvents.Event()

        val activeStarts = mutableMapOf<String, Long>()
        var totalMillis = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)

            val packageName = event.packageName ?: continue

            if (packageName !in watchedPackages) continue

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (packageName !in activeStarts) {
                        activeStarts[packageName] = event.timeStamp
                    }
                }

                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    val started = activeStarts.remove(packageName)

                    if (started != null) {
                        totalMillis +=
                            (event.timeStamp - started).coerceAtLeast(0L)
                    }
                }
            }
        }

        activeStarts.values.forEach { started ->
            totalMillis += (now - started).coerceAtLeast(0L)
        }

        return totalMillis / 60_000L
    }
}
