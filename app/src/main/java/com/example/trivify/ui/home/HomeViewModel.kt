package com.example.trivify.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.trivify.common.Resource
import com.example.trivify.domain.usecases.ClearMatchHistoryUseCase
import com.example.trivify.domain.usecases.CreateRoomUseCase
import com.example.trivify.domain.usecases.GetMatchHistoryUseCase
import com.example.trivify.domain.usecases.JoinRoomUseCase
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
class HomeViewModel @Inject constructor(
    private val createRoomUseCase: CreateRoomUseCase,
    private val joinRoomUseCase: JoinRoomUseCase,
    private val getMatchHistoryUseCase: GetMatchHistoryUseCase,
    private val clearMatchHistoryUseCase: ClearMatchHistoryUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    private val _uiEvent = Channel<HomeUiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    init {
        viewModelScope.launch {
            getMatchHistoryUseCase().collect { history ->
                _state.update { it.copy(matchHistory = history) }
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            clearMatchHistoryUseCase()
        }
    }

    fun onUsernameChanged(username: String) {
        _state.update { it.copy(username = username, errorMessage = null) }
    }

    fun onRoomCodeChanged(roomCode: String) {
        val formattedCode = roomCode.uppercase().filter { it.isLetterOrDigit() }.take(4)
        _state.update { it.copy(roomCode = formattedCode, errorMessage = null) }
    }

    fun createRoom() {
        val username = _state.value.username.trim()
        if (username.isBlank()) {
            val error = "Please enter a username to create a room"
            _state.update { it.copy(errorMessage = error) }
            viewModelScope.launch { _uiEvent.send(HomeUiEvent.ShowSnackbar(error)) }
            return
        }

        viewModelScope.launch {
            createRoomUseCase(username).collect { result ->
                when (result) {
                    is Resource.Loading -> {
                        _state.update { it.copy(isLoading = true, errorMessage = null) }
                    }
                    is Resource.Success -> {
                        _state.update { it.copy(isLoading = false) }
                        result.data?.let { roomInfo ->
                            _uiEvent.send(
                                HomeUiEvent.NavigateToLobby(
                                    roomCode = roomInfo.roomCode,
                                    username = username,
                                    isHost = true
                                )
                            )
                        } ?: run {
                            val error = "Failed to get room information"
                            _state.update { it.copy(errorMessage = error) }
                            _uiEvent.send(HomeUiEvent.ShowSnackbar(error))
                        }
                    }
                    is Resource.Error -> {
                        val message = result.message ?: "Failed to create room"
                        _state.update { it.copy(isLoading = false, errorMessage = message) }
                        _uiEvent.send(HomeUiEvent.ShowSnackbar(message))
                    }
                }
            }
        }
    }

    fun joinRoom() {
        val username = _state.value.username.trim()
        val roomCode = _state.value.roomCode.trim()

        if (username.isBlank()) {
            val error = "Please enter a username"
            _state.update { it.copy(errorMessage = error) }
            viewModelScope.launch { _uiEvent.send(HomeUiEvent.ShowSnackbar(error)) }
            return
        }

        if (roomCode.length != 4) {
            val error = "Please enter a valid 4-character room code"
            _state.update { it.copy(errorMessage = error) }
            viewModelScope.launch { _uiEvent.send(HomeUiEvent.ShowSnackbar(error)) }
            return
        }

        viewModelScope.launch {
            joinRoomUseCase(roomCode, username).collect { result ->
                when (result) {
                    is Resource.Loading -> {
                        _state.update { it.copy(isLoading = true, errorMessage = null) }
                    }
                    is Resource.Success -> {
                        _state.update { it.copy(isLoading = false) }
                        result.data?.let { roomInfo ->
                            _uiEvent.send(
                                HomeUiEvent.NavigateToLobby(
                                    roomCode = roomInfo.roomCode,
                                    username = username,
                                    isHost = false
                                )
                            )
                        } ?: run {
                            val error = "Failed to join room"
                            _state.update { it.copy(errorMessage = error) }
                            _uiEvent.send(HomeUiEvent.ShowSnackbar(error))
                        }
                    }
                    is Resource.Error -> {
                        val message = result.message ?: "Failed to join room"
                        _state.update { it.copy(isLoading = false, errorMessage = message) }
                        _uiEvent.send(HomeUiEvent.ShowSnackbar(message))
                    }
                }
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }
}
