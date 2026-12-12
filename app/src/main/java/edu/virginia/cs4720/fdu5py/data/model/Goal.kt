package edu.virginia.cs4720.fdu5py.data.model

import com.google.firebase.Timestamp

data class Goal(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val targetCount: Int = 1,
    val completedCount: Int = 0,
    val completed: Boolean = false,
    val createdAt: Timestamp? = null,
    val completedAt: Timestamp? = null,
    val linkedQuestIds: List<String> = emptyList(),
    val creditedQuestIds: List<String> = emptyList(),
)