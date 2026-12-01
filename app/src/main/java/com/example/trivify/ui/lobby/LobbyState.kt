package com.example.trivify.ui.lobby

import com.example.trivify.data.datasources.remote.dto.ChatMessageDto
import com.example.trivify.domain.models.Player

data class LobbyState(
    val roomCode: String = "",
    val username: String = "",
    val isHost: Boolean = false,
    val players: List<Player> = emptyList(),
    val isLoading: Boolean = false,
    val isStartingGame: Boolean = false,
    val errorMessage: String? = null,
    val messages: List<ChatMessageDto> = emptyList(),
    val chatInput: String = "",
    val isSendingMessage: Boolean = false
)

sealed interface LobbyUiEvent {
    data class NavigateToGame(val roomCode: String, val username: String) : LobbyUiEvent
    data class ShowSnackbar(val message: String) : LobbyUiEvent
}
