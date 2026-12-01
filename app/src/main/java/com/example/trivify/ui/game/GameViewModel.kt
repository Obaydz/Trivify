package com.example.trivify.ui.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.trivify.common.Resource
import com.example.trivify.domain.usecases.GetRoomStatusUseCase
import com.example.trivify.domain.usecases.SubmitAnswerUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GameViewModel @Inject constructor(
    private val getRoomStatusUseCase: GetRoomStatusUseCase,
    private val submitAnswerUseCase: SubmitAnswerUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val roomCode: String = savedStateHandle.get<String>("roomCode") ?: ""
    private val username: String = savedStateHandle.get<String>("username") ?: ""

    private val _state = MutableStateFlow(
        GameState(
            roomCode = roomCode,
            username = username
        )
    )
    val state: StateFlow<GameState> = _state.asStateFlow()

    private val _uiEvent = Channel<GameUiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    private var timerJob: Job? = null
    private var syncJob: Job? = null

    init {
        loadRoomQuestions()
    }

    fun loadRoomQuestions() {
        if (roomCode.isBlank()) {
            _state.update { it.copy(isLoading = false, errorMessage = "Missing room code") }
            return
        }

        viewModelScope.launch {
            getRoomStatusUseCase(roomCode).collect { resource ->
                when (resource) {
                    is Resource.Loading -> {
                        _state.update { it.copy(isLoading = true, errorMessage = null) }
                    }
                    is Resource.Success -> {
                        resource.data?.let { roomStatus ->
                            val userScore = roomStatus.players
                                .find { it.username.equals(username, ignoreCase = true) }
                                ?.score ?: 0

                            _state.update {
                                it.copy(
                                    questions = roomStatus.questions,
                                    score = userScore,
                                    isLoading = false,
                                    currentQuestionIndex = roomStatus.currentQuestionIndex,
                                    answeredCount = roomStatus.answeredCount,
                                    totalPlayers = roomStatus.totalPlayers
                                )
                            }

                            if (roomStatus.questions.isNotEmpty()) {
                                startTimer()
                            } else {
                                _state.update {
                                    it.copy(errorMessage = "No questions found for this room")
                                }
                            }
                        } ?: run {
                            _state.update {
                                it.copy(isLoading = false, errorMessage = "Failed to load questions")
                            }
                        }
                    }
                    is Resource.Error -> {
                        val message = resource.message ?: "Failed to load questions"
                        _state.update { it.copy(isLoading = false, errorMessage = message) }
                        _uiEvent.send(GameUiEvent.ShowSnackbar(message))
                    }
                }
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        _state.update {
            it.copy(
                timeRemainingSeconds = 30,
                isTimeUp = false,
                isAnswerLocked = false,
                isWaitingForOthers = false,
                answeredCount = 0,
                selectedOptionIndex = null,
                correctOptionIndex = null
            )
        }

        timerJob = viewModelScope.launch {
            for (sec in 30 downTo 1) {
                _state.update { it.copy(timeRemainingSeconds = sec) }
                delay(1000L)
            }
            // Timer expired — lock UI and submit -1 so the room doesn't wait forever
            _state.update {
                it.copy(
                    timeRemainingSeconds = 0,
                    isTimeUp = true,
                    isAnswerLocked = true
                )
            }
            submitAnswer(selectedIndex = -1)
        }
    }

    fun selectOption(index: Int) {
        val currentState = _state.value
        if (currentState.isAnswerLocked || currentState.isLoading || currentState.isTimeUp || currentState.isWaitingForOthers) {
            return
        }

        // 1. Immediately stop the timer & lock answer buttons
        timerJob?.cancel()
        _state.update {
            it.copy(
                isAnswerLocked = true,
                selectedOptionIndex = index
            )
        }

        // 2. Submit answer to Vercel
        submitAnswer(selectedIndex = index)
    }

    private fun submitAnswer(selectedIndex: Int) {
        val currentState = _state.value
        val question = currentState.currentQuestion ?: return
        val expectedIndex = currentState.currentQuestionIndex

        viewModelScope.launch {
            submitAnswerUseCase(roomCode, username, question.id, selectedIndex).collect { result ->
                when (result) {
                    is Resource.Loading -> {
                        // Keep buttons locked while submitting
                    }
                    is Resource.Success -> {
                        result.data?.let { answerResult ->
                            _state.update {
                                it.copy(
                                    correctOptionIndex = answerResult.correctIndex,
                                    score = answerResult.newScore
                                )
                            }
                        }
                        waitAfterFeedback(expectedIndex)
                    }
                    is Resource.Error -> {
                        val error = result.message ?: "Failed to submit answer"
                        _uiEvent.send(GameUiEvent.ShowSnackbar(error))

                        if (!_state.value.isTimeUp) {
                            // Let the player retry tapping if a quick network blip happened
                            _state.update {
                                it.copy(
                                    isAnswerLocked = false,
                                    selectedOptionIndex = null
                                )
                            }
                        } else {
                            waitAfterFeedback(expectedIndex)
                        }
                    }
                }
            }
        }
    }

    private fun waitAfterFeedback(expectedIndex: Int) {
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            // Let the player see the green/red answer highlight first
            delay(1500L)
            _state.update { it.copy(isWaitingForOthers = true) }

            var waiting = true
            while (waiting) {
                getRoomStatusUseCase(roomCode).collect { resource ->
                    if (resource is Resource.Success) {
                        val roomStatus = resource.data ?: return@collect

                        if (roomStatus.status == "FINISHED" ||
                            roomStatus.currentQuestionIndex >= _state.value.questions.size
                        ) {
                            waiting = false
                            timerJob?.cancel()
                            _state.update {
                                it.copy(
                                    isWaitingForOthers = false,
                                    isFinished = true
                                )
                            }
                            _uiEvent.send(GameUiEvent.NavigateToLeaderboard(roomCode, username))
                        } else if (roomStatus.currentQuestionIndex > expectedIndex) {
                            // Everyone answered! Move all phones to the next question together
                            waiting = false
                            _state.update {
                                it.copy(
                                    currentQuestionIndex = roomStatus.currentQuestionIndex,
                                    isWaitingForOthers = false,
                                    answeredCount = 0,
                                    totalPlayers = roomStatus.totalPlayers
                                )
                            }
                            startTimer()
                        } else {
                            // Still waiting on other players — update the live counter
                            _state.update {
                                it.copy(
                                    answeredCount = roomStatus.answeredCount,
                                    totalPlayers = roomStatus.totalPlayers
                                )
                            }
                        }
                    }
                }

                if (waiting) {
                    delay(1000L) // Poll every 1 second until everyone finishes
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        syncJob?.cancel()
    }
}