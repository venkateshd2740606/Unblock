package com.unblock.di

import com.unblock.data.repository.ChallengeRepositoryImpl
import com.unblock.data.repository.GameRepositoryImpl
import com.unblock.data.repository.PreferencesRepositoryImpl
import com.unblock.data.repository.ProgressionRepositoryImpl
import com.unblock.domain.repository.ChallengeRepository
import com.unblock.domain.repository.GameRepository
import com.unblock.domain.repository.PreferencesRepository
import com.unblock.domain.repository.ProgressionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindGameRepository(impl: GameRepositoryImpl): GameRepository
    @Binds @Singleton abstract fun bindChallengeRepository(impl: ChallengeRepositoryImpl): ChallengeRepository
    @Binds @Singleton abstract fun bindProgressionRepository(impl: ProgressionRepositoryImpl): ProgressionRepository
    @Binds @Singleton abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository
}
