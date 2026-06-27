package com.unblock.domain.repository

import com.unblock.domain.model.Achievement
import com.unblock.domain.model.ChallengeRecord
import com.unblock.domain.model.ChallengeType
import com.unblock.domain.model.UnblockGame
import com.unblock.domain.model.UnblockLevel
import com.unblock.domain.model.Difficulty
import com.unblock.domain.model.EconomyState
import com.unblock.domain.model.PuzzleProfile
import com.unblock.domain.model.UserStats
import kotlinx.coroutines.flow.Flow

interface GameRepository {
    suspend fun createNewGame(difficulty: Difficulty, levelNumber: Int): UnblockGame
    suspend fun createGameFromSeed(seed: Long, levelNumber: Int, difficulty: Difficulty): UnblockGame
    suspend fun createTutorialGame(tutorialIndex: Int): UnblockGame?
    suspend fun createEndlessGame(wave: Int): UnblockGame
    suspend fun saveGame(game: UnblockGame): Long
    suspend fun getGame(gameId: Long): UnblockGame?
    suspend fun getInProgressGame(): UnblockGame?
    fun observeInProgressGame(): Flow<UnblockGame?>
    suspend fun completeGame(game: UnblockGame): UnblockGame
    suspend fun abandonGame(gameId: Long)
    suspend fun getLevel(seed: Long, levelNumber: Int, difficulty: Difficulty): UnblockLevel
}

interface ChallengeRepository {
    suspend fun getChallenge(type: ChallengeType, key: String): ChallengeRecord?
    suspend fun createChallenge(type: ChallengeType, key: String, difficulty: Difficulty): ChallengeRecord
    suspend fun resolveActiveChallenge(type: ChallengeType): ChallengeRecord
    fun observeActiveChallenge(type: ChallengeType): Flow<ChallengeRecord?>
    suspend fun completeChallenge(record: ChallengeRecord, timeSeconds: Long, moves: Int): ChallengeRecord
    fun observeChallengeHistory(type: ChallengeType): Flow<List<ChallengeRecord>>
    suspend fun getCurrentStreak(type: ChallengeType): Int
    suspend fun getChallengeGame(record: ChallengeRecord): UnblockGame
}

interface ProgressionRepository {
    fun observeStats(): Flow<UserStats>
    suspend fun getStats(): UserStats
    suspend fun updateStatsAfterGame(game: UnblockGame)
    suspend fun grantChallengeRewards(rewardCoins: Int, rewardXp: Int)
    fun observePuzzleProfile(): Flow<PuzzleProfile>
    suspend fun getPuzzleProfile(): PuzzleProfile
    fun observeAchievements(): Flow<List<Achievement>>
    suspend fun checkAndUnlockAchievements(
        game: UnblockGame,
        sameDevicePlayed: Boolean = false
    ): List<Achievement>
    fun observeEconomy(): Flow<EconomyState>
    suspend fun getEconomy(): EconomyState
    suspend fun spendCoins(amount: Int): Boolean
    suspend fun earnCoins(amount: Int)
    suspend fun unlockTheme(themeId: String): Boolean
}

interface PreferencesRepository {
    fun getUserPreferences(): Flow<com.unblock.domain.model.UserPreferences>
    suspend fun updatePreferences(transform: (com.unblock.domain.model.UserPreferences) -> com.unblock.domain.model.UserPreferences)
    suspend fun getCampaignLevel(difficulty: Difficulty): Int
    suspend fun advanceCampaignLevel(difficulty: Difficulty): Int
}
