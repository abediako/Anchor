package edu.virginia.cs4720.fdu5py.data.model

data class User(
    val uid: String = "",
    val displayName: String = "",
    val username: String = "",
    val email: String = "",
    val createdAt: com.google.firebase.Timestamp? = null
)