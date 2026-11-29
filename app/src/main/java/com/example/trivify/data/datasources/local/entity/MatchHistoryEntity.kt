package com.example.trivify.data.datasources.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.trivify.domain.models.MatchHistory

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val roomCode: String,
    val username: String,
    val score: Int,
    val rank: Int,
    val totalPlayers: Int,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toMatchHistory(): MatchHistory {
        return MatchHistory(
            id = id,
            roomCode = roomCode,
            username = username,
            score = score,
            rank = rank,
            totalPlayers = totalPlayers,
            timestamp = timestamp
        )
    }
}