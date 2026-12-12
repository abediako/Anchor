
package edu.virginia.cs4720.fdu5py.ui.home

import edu.virginia.cs4720.fdu5py.data.model.Quest
import java.util.Calendar

// Returns a number that changes every Monday.
fun currentFeaturedWeek(): Long {
    val calendar = Calendar.getInstance().apply {
        firstDayOfWeek = Calendar.MONDAY
        set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    return calendar.timeInMillis / 604_800_000L
}

fun selectWeeklyFeaturedQuests(
    quests: List<Quest>,
    week: Long = currentFeaturedWeek()
): List<Quest> {
    if (quests.isEmpty()) return emptyList()

    val sorted = quests
        .distinctBy { it.id }
        .sortedBy { it.id }

    val count = minOf(4, sorted.size)

    // Move four positions through the collection each week.
    val startIndex =
        ((week * 4L) % sorted.size).toInt()

    return (0 until count).map { offset ->
        sorted[(startIndex + offset) % sorted.size]
    }
}
