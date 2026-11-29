package com.example.trivify.ui.leaderboard

import com.example.trivify.domain.models.Player

data class LeaderboardState(
    val roomCode: String = "",
    val players: List<Player> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

sealed interface LeaderboardUiEvent {
    data object NavigateToHome : LeaderboardUiEvent
    data class ShowSnackbar(val message: String) : LeaderboardUiEvent
}
