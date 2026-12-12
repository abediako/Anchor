
package edu.virginia.cs4720.fdu5py.ui.messages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

import edu.virginia.cs4720.fdu5py.data.model.ChatMessage
import edu.virginia.cs4720.fdu5py.data.repository.BuddySession
import edu.virginia.cs4720.fdu5py.data.repository.MessageRepository
import edu.virginia.cs4720.fdu5py.data.repository.BuddyDiscoveryRepository

import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    session: BuddySession,
    userUid: String,
    onBack: () -> Unit
) {
    val repository = remember { MessageRepository() }
    val profileRepository = remember {
        BuddyDiscoveryRepository()
    }

    val buddyUid = session.members.firstOrNull {
        it != userUid
    }

    var buddyName by remember(session.id) {
        mutableStateOf("Buddy")
    }

    LaunchedEffect(buddyUid) {
        buddyName = "Buddy"

        if (buddyUid != null) {
            try {
                buddyName = profileRepository
                    .getBuddyIdentity(buddyUid)
            } catch (e: Exception) {
                android.util.Log.w(
                    "AnchorMessages",
                    "Could not load buddy identity",
                    e
                )
                buddyName = "Anchor user"
            }
        }
    }

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var messages by remember(session.id) {
        mutableStateOf<List<ChatMessage>>(emptyList())
    }

    var input by rememberSaveable(session.id) {
        mutableStateOf("")
    }

    var sending by remember {
        mutableStateOf(false)
    }

    var error by remember(session.id) {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(session.id) {
        repository.observeMessages(session.id)
            .catch { exception ->
                error = exception.localizedMessage
                    ?: "Unable to load messages."
            }
            .collect { updatedMessages ->
                messages = updatedMessages
                error = null
            }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun sendMessage() {
        val textToSend = input.trim()

        if (textToSend.isBlank() || sending) return

        scope.launch {
            sending = true
            error = null

            try {
                repository.sendMessage(
                    session.id,
                    textToSend
                )
                input = ""
            } catch (e: Exception) {
                error = e.localizedMessage
                    ?: "Unable to send message."
            } finally {
                sending = false
            }
        }
    }

    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {

        // BUDDY HEADER
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 12.dp,
                    vertical = 10.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(
                onClick = onBack,
                contentPadding = PaddingValues(
                    horizontal = 4.dp,
                    vertical = 4.dp
                )
            ) {
                Text(
                    "‹",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = colors.primaryContainer
            ) {
                Box(
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        buddyName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    buddyName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    "Quest buddy",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }

        HorizontalDivider(
            color = colors.outlineVariant
        )

        // MESSAGES
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                horizontal = 16.dp,
                vertical = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // QUEST CONTEXT CARD
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "YOUR BUDDY QUEST",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )

                        Text(
                            session.questTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            "Plan your activity together, then " +
                                    "complete the quest in Anchor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            if (messages.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No messages yet. Say hello!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            items(
                items = messages,
                key = { it.id }
            ) { message ->
                val isMine = message.senderId == userUid

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        if (isMine) {
                            Arrangement.End
                        } else {
                            Arrangement.Start
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 285.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 17.dp,
                                    topEnd = 17.dp,
                                    bottomEnd =
                                        if (isMine) 5.dp else 17.dp,
                                    bottomStart =
                                        if (isMine) 17.dp else 5.dp
                                )
                            )
                            .background(
                                if (isMine) {
                                    colors.primaryContainer
                                } else {
                                    colors.surfaceVariant
                                }
                            )
                            .padding(
                                horizontal = 14.dp,
                                vertical = 11.dp
                            ),
                        verticalArrangement =
                            Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isMine) {
                                colors.onPrimaryContainer
                            } else {
                                colors.onSurfaceVariant
                            }
                        )

                        Text(
                            if (isMine) "You" else buddyName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMine) {
                                colors.onPrimaryContainer.copy(
                                    alpha = 0.7f
                                )
                            } else {
                                colors.onSurfaceVariant.copy(
                                    alpha = 0.75f
                                )
                            }
                        )
                    }
                }
            }
        }

        error?.let { message ->
            Text(
                message,
                color = colors.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(
                    horizontal = 16.dp,
                    vertical = 4.dp
                )
            )
        }

        HorizontalDivider(
            color = colors.outlineVariant
        )

        // FIXED MESSAGE COMPOSER
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 12.dp,
                    vertical = 10.dp
                ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = {
                    if (it.length <= 1000) input = it
                },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text("Message $buddyName")
                },
                shape = RoundedCornerShape(24.dp),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = { sendMessage() }
                )
            )

            Button(
                onClick = { sendMessage() },
                enabled = input.isNotBlank() && !sending,
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(52.dp)
            ) {
                if (sending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(19.dp),
                        strokeWidth = 2.dp,
                        color = colors.onPrimary
                    )
                } else {
                    Text(
                        "➤",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
