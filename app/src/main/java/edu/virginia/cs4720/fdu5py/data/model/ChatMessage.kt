
package edu.virginia.cs4720.fdu5py.data.model

import com.google.firebase.Timestamp

data class ChatMessage(
    val id: String = "",
    val senderId: String = "",
    val text: String = "",
    val sentAt: Timestamp? = null
)
