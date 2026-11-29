package com.example.trivify.di

import android.content.Context
import androidx.room.Room
import com.example.trivify.common.Constants
import com.example.trivify.data.datasources.local.TriviaDatabase
import com.example.trivify.data.datasources.local.dao.MatchHistoryDao
import com.example.trivify.data.datasources.remote.TriviaApi
import com.example.trivify.data.repositories.TriviaRepository
import com.example.trivify.data.repositories.TriviaRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideTriviaApi(): TriviaApi {
        return Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TriviaApi::class.java)
    }

    @Provides
    @Singleton
    fun provideTriviaRepository(
        api: TriviaApi,
        dao: MatchHistoryDao
    ): TriviaRepository {
        return TriviaRepositoryImpl(api, dao)
    }

    @Provides
    @Singleton
    fun provideTriviaDatabase(
        @ApplicationContext context: Context
    ): TriviaDatabase {
        return Room.databaseBuilder(
            context,
            TriviaDatabase::class.java,
            "trivify_db"
        ).build()
    }

    @Provides
    @Singleton
    fun provideMatchHistoryDao(db: TriviaDatabase): MatchHistoryDao {
        return db.matchHistoryDao()
    }
}