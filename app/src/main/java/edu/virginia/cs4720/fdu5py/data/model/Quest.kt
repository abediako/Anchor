package edu.virginia.cs4720.fdu5py.data.model

import com.google.firebase.firestore.GeoPoint
import com.google.firebase.Timestamp

data class Quest(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",

    // Whether the quest requires visiting a location
    val requiresLocation: Boolean = false,

    // Location information (only for location-based quests)
    val placeName: String = "",
    val location: GeoPoint? = null,
    val checkInRadiusMeters: Double = 100.0,

    // Whether users can complete this quest with a partner
    val allowsBuddy: Boolean = false,

    // Whether the quest is featured on the home screen
    val featuredWeek: String = "",

    val createdAt: Timestamp? = null
)