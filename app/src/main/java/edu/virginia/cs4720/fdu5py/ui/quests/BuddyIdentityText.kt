
package edu.virginia.cs4720.fdu5py.ui.quests

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import edu.virginia.cs4720.fdu5py.data.repository.BuddyDiscoveryRepository

@Composable
fun BuddyIdentityText(
    userUid: String,
    prefix: String
) {
    val repository = remember {
        BuddyDiscoveryRepository()
    }

    var identity by remember(userUid) {
        mutableStateOf("Loading...")
    }

    LaunchedEffect(userUid) {
        try {
            identity = repository.getBuddyIdentity(userUid)
        } catch (e: Exception) {
            android.util.Log.w(
                "AnchorBuddy",
                "Failed to load user identity",
                e
            )
            identity = "Anchor user"
        }
    }

    Text(
        text = "$prefix: $identity",
        style = MaterialTheme.typography.bodyMedium
    )
}
