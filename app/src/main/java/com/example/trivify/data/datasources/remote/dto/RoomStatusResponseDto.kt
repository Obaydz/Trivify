package com.example.trivify.data.datasources.remote.dto

import com.example.trivify.domain.models.RoomStatus

data class RoomStatusResponseDto(
    val status: String = "WAITING",
    val currentQuestionIndex: Int = 0,
    val answeredCount: Int = 0,
    val totalPlayers: Int = 1,
    val players: List<PlayerDto>? = emptyList(),
    val questions: List<QuestionDto>? = emptyList(),
    val messages: List<ChatMessageDto>? = emptyList()
) {
    fun toRoomStatus(): RoomStatus {
        return RoomStatus(
            status = status,
            currentQuestionIndex = currentQuestionIndex,
            answeredCount = answeredCount,
            totalPlayers = totalPlayers.coerceAtLeast(1),
            players = players.orEmpty().map { it.toPlayer() }, // If RoomStatus uses domain models, use: players.orEmpty().map { it.toPlayer() }
            questions = questions.orEmpty().map { it.toQuestion() }, // If RoomStatus uses domain models, use: questions.orEmpty().map { it.toQuestion() }
            messages = messages.orEmpty()
            )
    }
}