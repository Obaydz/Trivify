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
    private var transitionJob: Job? = null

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
                                    currentQuestionIndex = 0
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
                selectedOptionIndex = null,
                correctOptionIndex = null
            )
        }

        timerJob = viewModelScope.launch {
            for (sec in 30 downTo 1) {
                _state.update { it.copy(timeRemainingSeconds = sec) }
                delay(1000L)
            }
            // Timer expired
            _state.update {
                it.copy(
                    timeRemainingSeconds = 0,
                    isTimeUp = true,
                    isAnswerLocked = true
                )
            }
            onTimeExpired()
        }
    }

    fun selectOption(index: Int) {
        val currentState = _state.value
        if (currentState.isAnswerLocked || currentState.isLoading || currentState.isTimeUp) {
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

        val question = currentState.currentQuestion ?: return

        // 2. Submit answer via UseCase
        viewModelScope.launch {
            submitAnswerUseCase(roomCode, username, question.id, index).collect { result ->
                when (result) {
                    is Resource.Loading -> {
                        // Keep buttons locked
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
                        scheduleNextQuestion(delayMs = 1800L)
                    }
                    is Resource.Error -> {
                        val error = result.message ?: "Failed to submit answer"
                        _uiEvent.send(GameUiEvent.ShowSnackbar(error))
                        scheduleNextQuestion(delayMs = 1800L)
                    }
                }
            }
        }
    }

    private fun onTimeExpired() {
        scheduleNextQuestion(delayMs = 1800L)
    }

    private fun scheduleNextQuestion(delayMs: Long) {
        transitionJob?.cancel()
        transitionJob = viewModelScope.launch {
            delay(delayMs)
            advanceToNextQuestion()
        }
    }

    private fun advanceToNextQuestion() {
        val currentState = _state.value
        val nextIndex = currentState.currentQuestionIndex + 1

        if (nextIndex < currentState.questions.size) {
            _state.update { it.copy(currentQuestionIndex = nextIndex) }
            startTimer()
        } else {
            // All questions finished, navigate to leaderboard
            _state.update { it.copy(isFinished = true) }
            timerJob?.cancel()
            viewModelScope.launch {
                _uiEvent.send(GameUiEvent.NavigateToLeaderboard(roomCode, username))
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        transitionJob?.cancel()
    }
}
