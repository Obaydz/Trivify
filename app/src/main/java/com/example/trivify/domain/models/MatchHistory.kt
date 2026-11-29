package com.example.trivify.domain.models

data class MatchHistory(
    val id: Int = 0,
    val roomCode: String,
    val username: String,
    val score: Int,
    val rank: Int,
    val totalPlayers: Int,
    val timestamp: Long = System.currentTimeMillis()
)