package com.example.hub

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.firebase.RoomChatMessage
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.BurnishedGoldContainer
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.ParchmentSurface
import com.example.games.chinatown.viewmodel.OnlineUiState
import com.example.games.chinatown.viewmodel.RoomChatUiState

/**
 * Embedded real-time room chat panel displayed inside the Online Waiting Room lobby,
 * allowing friends invited from the Friends tab to coordinate immediately before dealing Year 1.
 */
@Composable
fun InlineRoomChatPanel(
    roomCode: String,
    currentUid: String,
    chatState: RoomChatUiState,
    onSendMessage: (String) -> Unit,
    onSetChatVisible: (Boolean) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    var expanded by rememberSaveable(roomCode) { mutableStateOf(true) }

    LaunchedEffect(expanded) {
        onSetChatVisible(expanded)
    }
    DisposableEffect(roomCode) {
        onDispose { onSetChatVisible(false) }
    }

    val messageCount = (chatState.messagesState as? OnlineUiState.Success)?.data?.size ?: 0

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.85f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("inline_room_chat_panel"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header bar (tap to expand/collapse)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MahoganyInk)
                    .clickable {
                        haptics.cardTap()
                        expanded = !expanded
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("inline_room_chat_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Chat,
                    contentDescription = null,
                    tint = BurnishedGoldBright,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = strings.roomChatTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = IvoryCardSurface,
                    modifier = Modifier.weight(1f),
                )
                if (!expanded && chatState.unreadCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = LacquerRed,
                        border = BorderStroke(1.dp, BurnishedGoldBright),
                    ) {
                        Text(
                            text = strings.digits(chatState.unreadCount),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                } else if (messageCount > 0) {
                    Text(
                        text = strings.digits(messageCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = BurnishedGoldBright,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = IvoryCardSurface,
                    modifier = Modifier.size(20.dp),
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RoomChatBody(
                        currentUid = currentUid,
                        chatState = chatState,
                        listHeightModifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 210.dp),
                        onSendMessage = onSendMessage,
                        onClearError = onClearError,
                    )
                }
            }
        }
    }
}

/**
 * Full-height Material 3 ModalBottomSheet for real-time room chat during an active Online Match,
 * seamlessly continuing the same Firestore room message stream from the waiting lobby.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomChatModalSheet(
    roomCode: String,
    currentUid: String,
    chatState: RoomChatUiState,
    onSendMessage: (String) -> Unit,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null,
        modifier = Modifier.testTag("room_chat_modal_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding(),
        ) {
            // Mahogany Sheet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MahoganyInk)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LacquerRed,
                    border = BorderStroke(1.dp, BurnishedGoldBright),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Forum,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.roomChatTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                    )
                    Text(
                        text = String.format(strings.roomChatSubtitleFormat, roomCode),
                        style = MaterialTheme.typography.labelSmall,
                        color = BurnishedGoldBright,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_room_chat_sheet_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.closeLabel,
                        tint = IvoryCardSurface,
                    )
                }
            }

            HorizontalDivider(thickness = 1.5.dp, color = BurnishedGold)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RoomChatBody(
                    currentUid = currentUid,
                    chatState = chatState,
                    listHeightModifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    onSendMessage = onSendMessage,
                    onClearError = onClearError,
                )
            }
        }
    }
}

@Composable
private fun RoomChatBody(
    currentUid: String,
    chatState: RoomChatUiState,
    listHeightModifier: Modifier,
    onSendMessage: (String) -> Unit,
    onClearError: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    var draftText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val messages = (chatState.messagesState as? OnlineUiState.Success)?.data.orEmpty()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    // Message history surface
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = listHeightModifier,
    ) {
        when (val state = chatState.messagesState) {
            is OnlineUiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                }
            }
            is OnlineUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            is OnlineUiState.Success -> {
                if (state.data.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Forum,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = strings.roomChatEmptyTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = strings.roomChatEmptyBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(items = state.data, key = { it.id }) { msg ->
                            RoomChatBubbleRow(
                                message = msg,
                                isSelf = msg.senderUid == currentUid,
                            )
                        }
                    }
                }
            }
            OnlineUiState.Idle -> Unit
        }
    }

    // Inline error strip if a send failed
    if (!chatState.errorMessage.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = chatState.errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onClearError,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.closeLabel,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }

    // Quick-chat callout chips for fast mobile banter
    val quickPhrases = listOf(
        strings.roomChatQuickReady,
        strings.roomChatQuickDeal,
        strings.roomChatQuickStart,
        strings.roomChatQuickGoodGame,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        quickPhrases.forEach { phrase ->
            Surface(
                onClick = {
                    if (!chatState.isSending) {
                        haptics.cardTap()
                        onSendMessage(phrase)
                    }
                },
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                modifier = Modifier.testTag("room_chat_quick_chip"),
            ) {
                Text(
                    text = phrase,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }

    // Composer row
    val submitDraft = {
        val clean = RoomChatMessage.sanitizeText(draftText)
        if (clean.isNotEmpty() && !chatState.isSending) {
            haptics.cardTap()
            onSendMessage(clean)
            draftText = ""
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = draftText,
            onValueChange = { draftText = it.take(RoomChatMessage.MAX_MESSAGE_LENGTH) },
            placeholder = {
                Text(
                    text = strings.roomChatPlaceholder,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { submitDraft() }),
            modifier = Modifier
                .weight(1f)
                .testTag("room_chat_input"),
        )
        Surface(
            onClick = submitDraft,
            enabled = draftText.trim().isNotEmpty() && !chatState.isSending,
            shape = RoundedCornerShape(14.dp),
            color = if (draftText.trim().isNotEmpty() && !chatState.isSending) LacquerRed else MaterialTheme.colorScheme.outline,
            border = BorderStroke(
                1.dp,
                if (draftText.trim().isNotEmpty()) BurnishedGold else MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier
                .size(50.dp)
                .testTag("room_chat_send_btn"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (chatState.isSending) {
                    CircularProgressIndicator(
                        color = IvoryCardSurface,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = strings.roomChatSendLabel,
                        tint = IvoryCardSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomChatBubbleRow(
    message: RoomChatMessage,
    isSelf: Boolean,
) {
    val timeLabel = remember(message.createdAt) { RoomChatMessage.formatTime(message.createdAt) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("room_chat_msg_${message.id}"),
        horizontalArrangement = if (isSelf) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!isSelf) {
            PixelAvatarMedallion(
                avatarId = message.senderAvatarId,
                ringColor = ImperialJade,
                size = 30.dp,
            )
            Spacer(Modifier.width(6.dp))
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (isSelf) 14.dp else 4.dp,
                bottomEnd = if (isSelf) 4.dp else 14.dp,
            ),
            color = if (isSelf) LacquerRed else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(
                1.dp,
                if (isSelf) BurnishedGold.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier.widthIn(max = 260.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                        ),
                        color = if (isSelf) BurnishedGoldBright else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (timeLabel.isNotBlank()) {
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (isSelf) IvoryCardSurface.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelf) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
