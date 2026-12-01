package com.example.trivify.domain.usecases

import com.example.trivify.common.Resource
import com.example.trivify.data.datasources.remote.dto.ChatMessageDto
import com.example.trivify.data.repositories.TriviaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class SendChatMessageUseCase @Inject constructor(
    private val repository: TriviaRepository
) {
    operator fun invoke(
        roomCode: String,
        username: String,
        message: String
    ): Flow<Resource<ChatMessageDto>> = flow {
        try {
            emit(Resource.Loading())
            val result = repository.sendChatMessage(roomCode, username, message)
            emit(Resource.Success(result))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "Failed to send message"))
        }
    }
}