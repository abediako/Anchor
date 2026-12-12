package edu.virginia.cs4720.fdu5py.data.model

import com.google.firebase.Timestamp

data class QuestProgress(
    val id: String = "",
    val questId: String = "",
    val userId: String = "",

    // not_started, checked_in, completed
    val status: String = "not_started",

    // Only populated for location-based quests
    val checkedInAt: Timestamp? = null,

    // Populated when the user marks the quest complete
    val completedAt: Timestamp? = null
)