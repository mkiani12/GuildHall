package com.example.core.multiplayer.model

import com.example.core.multiplayer.firebase.RoomChatMessage
import com.squareup.moshi.JsonClass

/**
 * Standardized play modes shared across all GuildHall game modules.
 */
enum class GameMode {
    PASS_AND_PLAY,
    NEARBY_LOCAL,
    ONLINE,
}

/**
 * Shared lobby seat model used in Nearby Local, Online Lounge, and Pre-Match Preparation.
 */
@JsonClass(generateAdapter = true)
data class LobbySeat(
    val id: String,
    val name: String,
    val colorIndex: Int,
    val ready: Boolean = true,
    val host: Boolean = false,
    val avatarId: Int = 0,
    val isBot: Boolean = false,
    val botDifficulty: String? = null,
    val onlineUid: String? = null,
)

/**
 * Generic async UI wrapper for Firestore / Online queries.
 */
sealed interface OnlineUiState<out T> {
    data object Idle : OnlineUiState<Nothing>
    data object Loading : OnlineUiState<Nothing>
    data class Success<T>(val data: T) : OnlineUiState<T>
    data class Error(val message: String) : OnlineUiState<Nothing>
}

/**
 * Shared real-time Online Room chat state surfaced across Hub and game match workspaces.
 */
data class RoomChatUiState(
    val roomCode: String? = null,
    val messagesState: OnlineUiState<List<RoomChatMessage>> = OnlineUiState.Idle,
    val isSending: Boolean = false,
    val errorMessage: String? = null,
    val unreadCount: Int = 0,
    val isChatOpen: Boolean = false,
)
