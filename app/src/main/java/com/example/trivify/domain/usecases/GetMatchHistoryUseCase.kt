package com.example.trivify.domain.usecases

import com.example.trivify.data.repositories.TriviaRepository
import com.example.trivify.domain.models.MatchHistory
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetMatchHistoryUseCase @Inject constructor(
    private val repository: TriviaRepository
) {
    operator fun invoke(): Flow<List<MatchHistory>> = repository.getMatchHistory()
}