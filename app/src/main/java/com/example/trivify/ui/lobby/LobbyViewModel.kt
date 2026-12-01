package com.example.trivify.ui.lobby

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.trivify.common.Resource
import com.example.trivify.domain.usecases.GetRoomStatusUseCase
import com.example.trivify.domain.usecases.SendChatMessageUseCase
import com.example.trivify.domain.usecases.StartGameUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LobbyViewModel @Inject constructor(
    private val getRoomStatusUseCase: GetRoomStatusUseCase,
    private val startGameUseCase: StartGameUseCase,
    private val sendChatMessageUseCase: SendChatMessageUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val roomCode: String = savedStateHandle.get<String>("roomCode") ?: ""
    private val username: String = savedStateHandle.get<String>("username") ?: ""
    private val initialIsHost: Boolean = when (val value = savedStateHandle.get<Any>("isHost")) {
        is Boolean -> value
        is String -> value.toBoolean()
        else -> false
    }

    private val _state = MutableStateFlow(
        LobbyState(
            roomCode = roomCode,
            username = username,
            isHost = initialIsHost
        )
    )
    val state: StateFlow<LobbyState> = _state.asStateFlow()

    private val _uiEvent = Channel<LobbyUiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    private var pollingJob: Job? = null
    private var hasNavigated = false

    init {
        startPolling()
    }

    fun startPolling() {
        if (pollingJob != null || roomCode.isBlank()) return

        pollingJob = viewModelScope.launch {
            while (isActive && !hasNavigated) {
                getRoomStatusUseCase(roomCode).collect { resource ->
                    when (resource) {
                        is Resource.Success -> {
                            resource.data?.let { roomStatus ->
                                val isActualHost = roomStatus.players.firstOrNull()
                                    ?.username.equals(username, ignoreCase = true)

                                _state.update {
                                    it.copy(
                                        players = roomStatus.players,
                                        messages = roomStatus.messages,
                                        isHost = it.isHost || isActualHost,
                                        isLoading = false
                                    )
                                }

                                if (roomStatus.status.equals("PLAYING", ignoreCase = true) && !hasNavigated) {
                                    hasNavigated = true
                                    stopPolling()
                                    _uiEvent.send(LobbyUiEvent.NavigateToGame(roomCode, username))
                                }
                            }
                        }
                        is Resource.Error -> {
                            if (_state.value.players.isEmpty()) {
                                _state.update { it.copy(isLoading = false, errorMessage = resource.message) }
                            }
                        }
                        is Resource.Loading -> {
                            if (_state.value.players.isEmpty()) {
                                _state.update { it.copy(isLoading = true) }
                            }
                        }
                    }
                }
                delay(2000L)
            }
        }
    }

    fun startGame() {
        if (!_state.value.isHost || _state.value.isStartingGame || hasNavigated) return

        viewModelScope.launch {
            startGameUseCase(roomCode, username).collect { result ->
                when (result) {
                    is Resource.Loading -> {
                        _state.update { it.copy(isStartingGame = true, errorMessage = null) }
                    }
                    is Resource.Success -> {
                        _state.update { it.copy(isStartingGame = false) }
                        if (!hasNavigated) {
                            hasNavigated = true
                            stopPolling()
                            _uiEvent.send(LobbyUiEvent.NavigateToGame(roomCode, username))
                        }
                    }
                    is Resource.Error -> {
                        val message = result.message ?: "Failed to start the game"
                        _state.update { it.copy(isStartingGame = false, errorMessage = message) }
                        _uiEvent.send(LobbyUiEvent.ShowSnackbar(message))
                    }
                }
            }
        }
    }

    fun onChatInputChanged(text: String) {
        _state.update { it.copy(chatInput = text.take(150)) }
    }

    fun sendMessage() {
        val text = _state.value.chatInput.trim()
        if (text.isBlank() || _state.value.isSendingMessage) return

        _state.update { it.copy(chatInput = "", isSendingMessage = true) }

        viewModelScope.launch {
            sendChatMessageUseCase(roomCode, username, text).collect { result ->
                when (result) {
                    is Resource.Loading -> Unit
                    is Resource.Success -> {
                        result.data?.let { sentMsg ->
                            _state.update { current ->
                                val updated = if (current.messages.any { it.id == sentMsg.id }) {
                                    current.messages
                                } else {
                                    current.messages + sentMsg
                                }
                                current.copy(messages = updated, isSendingMessage = false)
                            }
                        } ?: _state.update { it.copy(isSendingMessage = false) }
                    }
                    is Resource.Error -> {
                        _state.update { it.copy(isSendingMessage = false) }
                        _uiEvent.send(LobbyUiEvent.ShowSnackbar(result.message ?: "Failed to send message"))
                    }
                }
            }
        }
    }

    fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopPolling()
    }
}