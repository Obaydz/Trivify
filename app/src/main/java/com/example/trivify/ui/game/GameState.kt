package com.example.trivify.ui.game

import com.example.trivify.domain.models.Question

data class GameState(
    val roomCode: String = "",
    val username: String = "",
    val questions: List<Question> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val score: Int = 0,
    val selectedOptionIndex: Int? = null,
    val correctOptionIndex: Int? = null,
    val isAnswerLocked: Boolean = false,
    val timeRemainingSeconds: Int = 30,
    val isTimeUp: Boolean = false,
    val isLoading: Boolean = true,
    val isFinished: Boolean = false,
    val errorMessage: String? = null,
    val isWaitingForOthers: Boolean = false,
    val answeredCount: Int = 0,
    val totalPlayers: Int = 1
) {
    val currentQuestion: Question?
        get() = questions.getOrNull(currentQuestionIndex)

    val totalQuestions: Int
        get() = questions.size

    val progressFraction: Float
        get() = if (totalQuestions > 0) (currentQuestionIndex + 1).toFloat() / totalQuestions else 0f
}

sealed interface GameUiEvent {
    data class NavigateToLeaderboard(val roomCode: String, val username: String) : GameUiEvent
    data class ShowSnackbar(val message: String) : GameUiEvent
}
