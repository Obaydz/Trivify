package com.example.trivify.data.datasources.remote.dto

data class ChatMessageDto(
    val id: String = "",
    val username: String = "",
    val message: String = "",
    val timestamp: Long = 0L
)

data class SendChatRequestDto(
    val username: String,
    val message: String
)