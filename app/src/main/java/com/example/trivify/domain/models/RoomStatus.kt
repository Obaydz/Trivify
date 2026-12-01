package com.example.trivify.domain.models

import com.example.trivify.data.datasources.remote.dto.ChatMessageDto
import com.example.trivify.data.datasources.remote.dto.PlayerDto
import com.example.trivify.data.datasources.remote.dto.QuestionDto

data class RoomStatus(
    val status: String,
    val currentQuestionIndex: Int = 0,
    val answeredCount: Int = 0,
    val totalPlayers: Int = 1,
    val players: List<Player> = emptyList(),
    val questions: List<Question> = emptyList(),
    val messages: List<ChatMessageDto> = emptyList()
)

