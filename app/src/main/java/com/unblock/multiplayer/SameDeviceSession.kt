package com.unblock.multiplayer

import com.unblock.domain.model.Difficulty
import com.unblock.domain.model.MultiplayerMode
import com.unblock.domain.model.MultiplayerSession
import com.unblock.domain.model.UnblockGame
import com.unblock.engine.UnblockEngine
import com.unblock.engine.UnblockGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SameDeviceSession @Inject constructor() {
    private val _session = MutableStateFlow<MultiplayerSession?>(null)
    val session: StateFlow<MultiplayerSession?> = _session.asStateFlow()

    private var playerOneGame: UnblockGame? = null
    private var playerTwoGame: UnblockGame? = null
    private var activePlayer = 1
    private var playerOneName = "Player 1"
    private var playerTwoName = "Player 2"

    fun start(playerOne: String, playerTwo: String, difficulty: Difficulty, seed: Long = System.currentTimeMillis()) {
        playerOneName = playerOne
        playerTwoName = playerTwo
        val level = UnblockGenerator.generate(seed, 1, difficulty)
        val game = UnblockEngine.createInitialGame(level)
        playerOneGame = game
        playerTwoGame = game
        activePlayer = 1
        publishSession(difficulty, seed, isActive = true)
    }

    fun getActiveGame(): UnblockGame? = if (activePlayer == 1) playerOneGame else playerTwoGame

    fun applyCarSelect(carId: Int): UnblockGame? {
        val game = getActiveGame() ?: return null
        val updated = UnblockEngine.onCarSelected(game, carId)
        if (updated == game) return updated
        playerOneGame = updated
        playerTwoGame = updated
        return updated
    }

    fun applyCellTap(row: Int, col: Int): UnblockGame? =
        applyMove { UnblockEngine.onCellTapped(it, row, col) }

    fun applySlide(carId: Int, direction: Int): UnblockGame? =
        applyMove { UnblockEngine.onSwipe(it, carId, direction) }

    private fun applyMove(transform: (UnblockGame) -> UnblockGame): UnblockGame? {
        val game = getActiveGame() ?: return null
        val updated = transform(game)
        if (updated == game) return updated

        if (updated.isCompleted) {
            val session = _session.value ?: return updated
            val roundWinnerIsPlayerOne = activePlayer == 1
            val newLocalScore = session.localScore + if (roundWinnerIsPlayerOne) 1 else 0
            val newRemoteScore = session.remoteScore + if (roundWinnerIsPlayerOne) 0 else 1
            val newLevel = UnblockGenerator.generate(
                session.seed + newLocalScore + newRemoteScore,
                newLocalScore + newRemoteScore + 1,
                session.difficulty
            )
            val newGame = UnblockEngine.createInitialGame(newLevel)
            playerOneGame = newGame
            playerTwoGame = newGame
            activePlayer = if (roundWinnerIsPlayerOne) 2 else 1
            _session.value = session.copy(
                localScore = newLocalScore,
                remoteScore = newRemoteScore,
                activePlayerName = if (activePlayer == 1) playerOneName else playerTwoName
            )
            return updated
        }

        playerOneGame = updated
        playerTwoGame = updated
        if (updated.moves > game.moves) {
            activePlayer = if (activePlayer == 1) 2 else 1
        }
        publishSession(
            difficulty = _session.value?.difficulty ?: Difficulty.MEDIUM,
            seed = _session.value?.seed ?: System.currentTimeMillis(),
            isActive = true
        )
        return updated
    }

    fun end() {
        _session.value = null
        playerOneGame = null
        playerTwoGame = null
        activePlayer = 1
    }

    private fun publishSession(difficulty: Difficulty, seed: Long, isActive: Boolean) {
        _session.value = MultiplayerSession(
            mode = MultiplayerMode.SAME_DEVICE,
            localPlayerName = playerOneName,
            remotePlayerName = playerTwoName,
            activePlayerName = if (activePlayer == 1) playerOneName else playerTwoName,
            localScore = _session.value?.localScore ?: 0,
            remoteScore = _session.value?.remoteScore ?: 0,
            isActive = isActive,
            seed = seed,
            difficulty = difficulty
        )
    }
}
