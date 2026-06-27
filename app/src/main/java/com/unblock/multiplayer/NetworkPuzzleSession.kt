package com.unblock.multiplayer

import com.unblock.domain.model.UnblockGame
import com.unblock.domain.model.Difficulty
import com.unblock.domain.model.MultiplayerMode
import com.unblock.domain.model.MultiplayerSession
import com.unblock.domain.model.P2PRole
import com.unblock.engine.UnblockEngine
import com.unblock.engine.UnblockGenerator
import com.unblock.network.P2PMessage
import com.unblock.network.P2PSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NetworkPuzzleSession @Inject constructor(
    private val p2pSessionManager: P2PSessionManager
) {
    private val _session = MutableStateFlow<MultiplayerSession?>(null)
    val session: StateFlow<MultiplayerSession?> = _session.asStateFlow()

    private var sharedGame: UnblockGame? = null
    private var localName = "Player 1"
    private var remoteName = "Player 2"
    private var isMyTurn = false

    val isLocalTurn: Boolean get() = isMyTurn

    suspend fun startAsHost(localPlayer: String, remotePlayer: String, difficulty: Difficulty) {
        localName = localPlayer
        remoteName = remotePlayer
        val seed = System.currentTimeMillis()
        val level = UnblockGenerator.generate(seed, 1, difficulty)
        val game = UnblockEngine.createInitialGame(level)
        sharedGame = game
        isMyTurn = true
        publishSession(difficulty, seed, isActive = true)
        p2pSessionManager.send(
            P2PMessage.gameStart(
                levelSeed = seed,
                levelNumber = 1,
                hostName = localName,
                difficulty = difficulty.name
            )
        )
    }

    fun getGame(): UnblockGame? = sharedGame

    suspend fun applyLocalCarSelect(carId: Int): UnblockGame? {
        if (!isMyTurn) return null
        val game = sharedGame ?: return null
        val updated = UnblockEngine.onCarSelected(game, carId)
        if (updated == game) return updated
        sharedGame = updated
        p2pSessionManager.send(P2PMessage.move("select:$carId"))
        return updated
    }

    suspend fun applyLocalCellTap(row: Int, col: Int): UnblockGame? =
        applyLocalMove { UnblockEngine.onCellTapped(it, row, col) }

    suspend fun applyLocalSlide(carId: Int, direction: Int): UnblockGame? =
        applyLocalMove { UnblockEngine.onSwipe(it, carId, direction) }

    private suspend fun applyLocalMove(transform: (UnblockGame) -> UnblockGame): UnblockGame? {
        if (!isMyTurn) return null
        val game = sharedGame ?: return null
        val previousMoves = game.moves
        val updated = transform(game)
        if (updated == game) return updated
        sharedGame = updated
        if (updated.moves > previousMoves) {
            isMyTurn = false
            publishSession(
                difficulty = updated.level.difficulty,
                seed = updated.level.seed,
                isActive = true
            )
            val lastMove = findLastMove(game, updated)
            if (lastMove != null) {
                p2pSessionManager.send(P2PMessage.move("slide:${lastMove.first}:${lastMove.second}"))
            }
        }
        return updated
    }

    suspend fun onRemoteMessage(message: P2PMessage): UnblockGame? {
        return when (message.type) {
            P2PMessage.TYPE_GAME_START -> {
                val seed = message.levelSeed ?: return null
                val levelNumber = message.levelNumber ?: 1
                val difficulty = message.difficulty?.let {
                    runCatching { Difficulty.valueOf(it) }.getOrNull()
                } ?: Difficulty.MEDIUM
                val level = UnblockGenerator.generate(seed, levelNumber, difficulty)
                val game = UnblockEngine.createInitialGame(level)
                sharedGame = game
                isMyTurn = false
                remoteName = message.playerName ?: remoteName
                publishSession(difficulty, seed, isActive = true)
                game
            }
            P2PMessage.TYPE_MOVE -> {
                val payload = message.movePayload ?: return sharedGame
                val game = sharedGame ?: return null
                when {
                    payload.startsWith("select:") -> {
                        val carId = payload.removePrefix("select:").toIntOrNull() ?: return null
                        val updated = UnblockEngine.onCarSelected(game, carId)
                        sharedGame = updated
                        updated
                    }
                    payload.startsWith("slide:") -> {
                        val parts = payload.removePrefix("slide:").split(":")
                        val carId = parts.getOrNull(0)?.toIntOrNull() ?: return null
                        val delta = parts.getOrNull(1)?.toIntOrNull() ?: return null
                        if (isMyTurn) return sharedGame
                        val previousMoves = game.moves
                        val updated = UnblockEngine.onSwipe(game, carId, delta)
                        sharedGame = updated
                        if (updated.moves > previousMoves) {
                            isMyTurn = true
                            publishSession(updated.level.difficulty, updated.level.seed, isActive = true)
                        }
                        updated
                    }
                    else -> sharedGame
                }
            }
            P2PMessage.TYPE_RESIGN -> {
                isMyTurn = false
                sharedGame
            }
            else -> sharedGame
        }
    }

    suspend fun resign() {
        p2pSessionManager.send(P2PMessage.resign())
    }

    fun onRoundWon(localWon: Boolean) {
        val session = _session.value ?: return
        val newLocal = session.localScore + if (localWon) 1 else 0
        val newRemote = session.remoteScore + if (localWon) 0 else 1
        val newLevel = UnblockGenerator.generate(
            session.seed + newLocal + newRemote,
            newLocal + newRemote + 1,
            session.difficulty
        )
        val newGame = UnblockEngine.createInitialGame(newLevel)
        sharedGame = newGame
        isMyTurn = if (localWon) {
            p2pSessionManager.role.value != P2PRole.HOST
        } else {
            p2pSessionManager.role.value == P2PRole.HOST
        }
        _session.value = session.copy(
            localScore = newLocal,
            remoteScore = newRemote,
            activePlayerName = if (isMyTurn) localName else remoteName
        )
    }

    fun end() {
        _session.value = null
        sharedGame = null
        isMyTurn = false
    }

    private fun publishSession(difficulty: Difficulty, seed: Long, isActive: Boolean) {
        _session.value = MultiplayerSession(
            mode = MultiplayerMode.LOCAL_P2P,
            localPlayerName = localName,
            remotePlayerName = remoteName,
            activePlayerName = if (isMyTurn) localName else remoteName,
            localScore = _session.value?.localScore ?: 0,
            remoteScore = _session.value?.remoteScore ?: 0,
            isActive = isActive,
            seed = seed,
            difficulty = difficulty
        )
    }

    private fun findLastMove(before: UnblockGame, after: UnblockGame): Pair<Int, Int>? {
        if (after.moves <= before.moves) return null
        for (beforeCar in before.cars) {
            val afterCar = after.cars.find { it.id == beforeCar.id } ?: continue
            when (beforeCar.orientation) {
                com.unblock.domain.model.Orientation.HORIZONTAL -> {
                    val delta = afterCar.col - beforeCar.col
                    if (delta != 0) return beforeCar.id to delta.coerceIn(-1, 1)
                }
                com.unblock.domain.model.Orientation.VERTICAL -> {
                    val delta = afterCar.row - beforeCar.row
                    if (delta != 0) return beforeCar.id to delta.coerceIn(-1, 1)
                }
            }
        }
        return null
    }
}
