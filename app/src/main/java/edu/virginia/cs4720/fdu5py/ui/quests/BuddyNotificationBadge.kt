
package edu.virginia.cs4720.fdu5py.ui.quests

import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun BuddyNotificationBadge(
    userUid: String,
    content: @Composable () -> Unit
) {
    var count by remember(userUid) {
        mutableIntStateOf(0)
    }

    DisposableEffect(userUid) {
        val listener = FirebaseFirestore.getInstance()
            .collection("buddySessions")
            .whereArrayContains("members", userUid)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    android.util.Log.e(
                        "AnchorBuddy",
                        "Notification listener failed",
                        error
                    )
                    return@addSnapshotListener
                }

                count = snapshot?.documents?.count { doc ->
                    val status = doc.getString("status")
                    val sender = doc.getString("createdBy")

                    val incomingPending =
                        sender != userUid &&
                                status == "pending"

                    val outgoingResponse =
                        sender == userUid &&
                                status in listOf(
                            "accepted",
                            "declined",
                            "already_completed"
                        )

                    incomingPending || outgoingResponse
                } ?: 0
            }

        onDispose {
            listener.remove()
        }
    }

    BadgedBox(
        badge = {
            if (count > 0) {
                Badge {
                    androidx.compose.material3.Text(
                        if (count > 9) "9+" else "$count"
                    )
                }
            }
        }
    ) {
        content()
    }
}

