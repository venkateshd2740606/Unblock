package com.unblock.multiplayer

import com.unblock.domain.model.UnblockGame
import com.unblock.domain.model.Difficulty
import com.unblock.domain.model.MultiplayerMode
import com.unblock.domain.model.MultiplayerSession
import com.unblock.engine.UnblockEngine
import com.unblock.engine.UnblockGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PuzzleBotSession @Inject constructor() {
    private val _session = MutableStateFlow<MultiplayerSession?>(null)
    val session: StateFlow<MultiplayerSession?> = _session.asStateFlow()

    private var playerGame: UnblockGame? = null
    private var botGame: UnblockGame? = null
    private var playerName = "You"
    private val botName = "AI Bot"

    fun start(player: String, difficulty: Difficulty, seed: Long = System.currentTimeMillis()) {
        playerName = player
        val level = UnblockGenerator.generate(seed, 1, difficulty)
        val game = UnblockEngine.createInitialGame(level)
        playerGame = game
        botGame = game
        _session.value = MultiplayerSession(
            mode = MultiplayerMode.SAME_DEVICE,
            localPlayerName = playerName,
            remotePlayerName = botName,
            activePlayerName = playerName,
            isActive = true,
            seed = seed,
            difficulty = difficulty
        )
    }

    fun getPlayerGame(): UnblockGame? = playerGame

    fun applyPlayerCarSelect(carId: Int): UnblockGame? {
        val game = playerGame ?: return null
        val updated = UnblockEngine.onCarSelected(game, carId)
        playerGame = updated
        botGame = updated
        return updated
    }

    fun applyPlayerCellTap(row: Int, col: Int): UnblockGame? {
        val game = playerGame ?: return null
        val updated = UnblockEngine.onCellTapped(game, row, col)
        playerGame = updated
        botGame = updated
        return updated
    }

    fun applyPlayerSlide(carId: Int, direction: Int): UnblockGame? {
        val game = playerGame ?: return null
        val updated = UnblockEngine.onSwipe(game, carId, direction)
        playerGame = updated
        botGame = updated
        return updated
    }

    fun applyBotMove(): UnblockGame? {
        val game = botGame ?: return null
        val hint = UnblockEngine.getHintMove(game) ?: return game
        val updated = UnblockEngine.slide(game, hint.first, hint.second)
        playerGame = updated
        botGame = updated
        val session = _session.value
        if (session != null) {
            _session.value = session.copy(
                remoteScore = session.remoteScore + if (updated.isCompleted) 1 else 0,
                activePlayerName = playerName
            )
        }
        return updated
    }

    fun onPlayerWon() {
        val session = _session.value ?: return
        _session.value = session.copy(
            localScore = session.localScore + 1,
            activePlayerName = playerName
        )
        startNewRound(session)
    }

    fun onBotWon() {
        val session = _session.value ?: return
        _session.value = session.copy(
            remoteScore = session.remoteScore + 1,
            activePlayerName = playerName
        )
        startNewRound(session)
    }

    private fun startNewRound(session: MultiplayerSession) {
        val newSeed = session.seed + session.localScore + session.remoteScore
        val level = UnblockGenerator.generate(newSeed, session.localScore + session.remoteScore + 1, session.difficulty)
        val game = UnblockEngine.createInitialGame(level)
        playerGame = game
        botGame = game
    }

    fun isBotThinking(): Boolean = false

    fun end() {
        _session.value = null
        playerGame = null
        botGame = null
    }
}
