package com.unblock.di

import android.content.Context
import androidx.room.Room
import com.unblock.data.local.database.UnblockDatabase
import com.unblock.data.local.database.dao.AchievementDao
import com.unblock.data.local.database.dao.ChallengeDao
import com.unblock.data.local.database.dao.EconomyDao
import com.unblock.data.local.database.dao.GameDao
import com.unblock.data.local.database.dao.ProfileDao
import com.unblock.data.local.database.dao.StatsDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): UnblockDatabase =
        Room.databaseBuilder(context, UnblockDatabase::class.java, "unblock.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideGameDao(db: UnblockDatabase): GameDao = db.gameDao()
    @Provides fun provideStatsDao(db: UnblockDatabase): StatsDao = db.statsDao()
    @Provides fun provideAchievementDao(db: UnblockDatabase): AchievementDao = db.achievementDao()
    @Provides fun provideChallengeDao(db: UnblockDatabase): ChallengeDao = db.challengeDao()
    @Provides fun provideEconomyDao(db: UnblockDatabase): EconomyDao = db.economyDao()
    @Provides fun provideProfileDao(db: UnblockDatabase): ProfileDao = db.profileDao()
}
