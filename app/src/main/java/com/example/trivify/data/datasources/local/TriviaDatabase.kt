package com.example.trivify.data.datasources.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.trivify.data.datasources.local.dao.MatchHistoryDao
import com.example.trivify.data.datasources.local.entity.MatchHistoryEntity

@Database(
    entities = [MatchHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TriviaDatabase : RoomDatabase() {
    abstract fun matchHistoryDao(): MatchHistoryDao
}