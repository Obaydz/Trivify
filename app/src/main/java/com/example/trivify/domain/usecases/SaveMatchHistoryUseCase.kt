package com.example.trivify.domain.usecases

import com.example.trivify.data.repositories.TriviaRepository
import com.example.trivify.domain.models.MatchHistory
import javax.inject.Inject

class SaveMatchHistoryUseCase @Inject constructor(
    private val repository: TriviaRepository
) {
    suspend operator fun invoke(match: MatchHistory) {
        repository.saveMatch(match)
    }
}