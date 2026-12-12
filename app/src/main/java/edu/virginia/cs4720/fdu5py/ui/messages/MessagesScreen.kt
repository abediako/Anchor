
package edu.virginia.cs4720.fdu5py.ui.messages

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import edu.virginia.cs4720.fdu5py.data.repository.BuddyRepository
import edu.virginia.cs4720.fdu5py.data.repository.BuddySession
import edu.virginia.cs4720.fdu5py.data.repository.BuddyDiscoveryRepository
import edu.virginia.cs4720.fdu5py.ui.quests.BuddySessionsSection

@Composable
fun MessagesScreen(
    userUid: String
) {
    val repository = remember {
        BuddyRepository()
    }

    var sessions by remember(userUid) {
        mutableStateOf<List<BuddySession>>(emptyList())
    }

    var selectedSessionId by rememberSaveable(userUid) {
        mutableStateOf<String?>(null)
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    DisposableEffect(userUid) {
        val listener = repository.listenToSessions(
            onUpdate = { updatedSessions ->
                sessions = updatedSessions
                loading = false
                error = null
            },
            onError = { exception ->
                loading = false
                error = exception.localizedMessage
                    ?: "Could not load conversations."
            }
        )

        onDispose {
            listener.remove()
        }
    }

    LaunchedEffect(loading, sessions, selectedSessionId, error) {
        if (!loading &&
            error == null &&
            selectedSessionId != null &&
            sessions.none {
                it.id == selectedSessionId &&
                        it.status == "accepted"
            }
        ) {
            selectedSessionId = null
        }
    }

    val openSession = sessions.find {
        it.id == selectedSessionId &&
                it.status == "accepted"
    }

    if (selectedSessionId != null && loading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    if (openSession != null) {
        ChatScreen(
            session = openSession,
            userUid = userUid,
            onBack = {
                selectedSessionId = null
            }
        )
        return
    }

    val acceptedSessions = sessions.filter {
        it.status == "accepted" &&
                userUid in it.members
    }

    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Messages",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Your conversations and buddy invitations.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )

        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        error?.let {
            Text(
                it,
                color = colors.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Conversations",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                "${acceptedSessions.size} active",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
        }

        if (!loading && acceptedSessions.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "No conversations yet",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        "Explore buddy quests and invite someone " +
                                "to start a conversation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        acceptedSessions.forEach { session ->
            BuddyConversationCard(
                session = session,
                userUid = userUid,
                onClick = {
                    selectedSessionId = session.id
                }
            )
        }

        HorizontalDivider(
            color = colors.outlineVariant
        )

        Text(
            "Buddy Invitations",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )

        BuddySessionsSection()
    }
}

@Composable
private fun BuddyConversationCard(
    session: BuddySession,
    userUid: String,
    onClick: () -> Unit
) {
    val buddyUid = session.members.firstOrNull {
        it != userUid
    }

    val profileRepository = remember {
        BuddyDiscoveryRepository()
    }

    var buddyName by remember(buddyUid) {
        mutableStateOf("Buddy")
    }

    LaunchedEffect(buddyUid) {
        if (buddyUid != null) {
            try {
                buddyName = profileRepository
                    .getBuddyIdentity(buddyUid)
            } catch (e: Exception) {
                android.util.Log.w(
                    "AnchorMessages",
                    "Could not load buddy name",
                    e
                )
                buddyName = "Anchor user"
            }
        }
    }

    val colors = MaterialTheme.colorScheme

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = colors.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = colors.primaryContainer
            ) {
                Box(
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        buddyName.take(1).uppercase(),
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement =
                    Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    buddyName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    session.questTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    "Buddy quest",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary
                )
            }

            Text(
                "›",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.primary
            )
        }
    }
}
