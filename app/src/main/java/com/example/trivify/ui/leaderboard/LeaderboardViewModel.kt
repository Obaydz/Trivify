package com.example.trivify.ui.leaderboard

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.trivify.common.Resource
import com.example.trivify.domain.models.MatchHistory
import com.example.trivify.domain.usecases.GetLeaderboardUseCase
import com.example.trivify.domain.usecases.SaveMatchHistoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LeaderboardViewModel @Inject constructor(
    private val getLeaderboardUseCase: GetLeaderboardUseCase,
    private val saveMatchHistoryUseCase: SaveMatchHistoryUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val roomCode: String = savedStateHandle.get<String>("roomCode") ?: ""
    private val username: String = savedStateHandle.get<String>("username") ?: ""

    private var hasSavedMatch = false

    private val _state = MutableStateFlow(
        LeaderboardState(roomCode = roomCode)
    )
    val state: StateFlow<LeaderboardState> = _state.asStateFlow()

    private val _uiEvent = Channel<LeaderboardUiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    init {
        loadLeaderboard()
    }

    fun loadLeaderboard() {
        if (roomCode.isBlank()) {
            _state.update { it.copy(isLoading = false, errorMessage = "Missing room code") }
            return
        }

        viewModelScope.launch {
            getLeaderboardUseCase(roomCode).collect { resource ->
                when (resource) {
                    is Resource.Loading -> {
                        _state.update { it.copy(isLoading = true, errorMessage = null) }
                    }
                    is Resource.Success -> {
                        val sortedPlayers = resource.data
                            ?.sortedByDescending { it.score }
                            ?: emptyList()

                        _state.update {
                            it.copy(
                                players = sortedPlayers,
                                isLoading = false
                            )
                        }

                        if (!hasSavedMatch && sortedPlayers.isNotEmpty() && username.isNotBlank()) {
                            val userIndex = sortedPlayers.indexOfFirst {
                                it.username.equals(username, ignoreCase = true)
                            }
                            if (userIndex != -1) {
                                hasSavedMatch = true
                                val userPlayer = sortedPlayers[userIndex]
                                saveMatchHistoryUseCase(
                                    MatchHistory(
                                        roomCode = roomCode,
                                        username = userPlayer.username,
                                        score = userPlayer.score,
                                        rank = userIndex + 1,
                                        totalPlayers = sortedPlayers.size
                                    )
                                )
                            }
                        }
                    }
                    is Resource.Error -> {
                        val message = resource.message ?: "Failed to fetch leaderboard"
                        _state.update { it.copy(isLoading = false, errorMessage = message) }
                        _uiEvent.send(LeaderboardUiEvent.ShowSnackbar(message))
                    }
                }
            }
        }
    }

    fun onBackToHomeClicked() {
        viewModelScope.launch {
            _uiEvent.send(LeaderboardUiEvent.NavigateToHome)
        }
    }
}
