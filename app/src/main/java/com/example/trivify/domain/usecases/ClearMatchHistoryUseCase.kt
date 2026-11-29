package com.example.trivify.domain.usecases

import com.example.trivify.data.repositories.TriviaRepository
import javax.inject.Inject

class ClearMatchHistoryUseCase @Inject constructor(
    private val repository: TriviaRepository
) {
    suspend operator fun invoke() {
        repository.clearMatchHistory()
    }
}