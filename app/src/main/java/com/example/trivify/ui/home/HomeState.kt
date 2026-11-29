package com.example.trivify.ui.home

import com.example.trivify.domain.models.MatchHistory

data class HomeState(
    val username: String = "",
    val roomCode: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val matchHistory: List<MatchHistory> = emptyList()
)

sealed interface HomeUiEvent {
    data class NavigateToLobby(
        val roomCode: String,
        val username: String,
        val isHost: Boolean
    ) : HomeUiEvent

    data class ShowSnackbar(val message: String) : HomeUiEvent
}
