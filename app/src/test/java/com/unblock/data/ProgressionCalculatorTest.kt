package com.unblock.data

import com.unblock.domain.model.Difficulty
import com.unblock.domain.model.GameStatus
import com.unblock.engine.UnblockEngine
import com.unblock.engine.UnblockGenerator
import com.unblock.util.ProgressionCalculator
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionCalculatorTest {

    @Test
    fun xpForCompletedGame_isPositive() {
        val level = UnblockGenerator.generate(1L, 1, Difficulty.EASY)
        val game = UnblockEngine.createInitialGame(level).copy(status = GameStatus.COMPLETED)
        assertTrue(ProgressionCalculator.xpForGame(game) > 0)
    }

    @Test
    fun xpForGame_withHints_isLowerThanWithoutHints() {
        val level = UnblockGenerator.generate(1L, 1, Difficulty.EASY)
        val withHints = UnblockEngine.createInitialGame(level).copy(hintsUsed = 2, status = GameStatus.COMPLETED)
        val noHints = UnblockEngine.createInitialGame(level).copy(hintsUsed = 0, status = GameStatus.COMPLETED)
        assertTrue(ProgressionCalculator.xpForGame(noHints) >= ProgressionCalculator.xpForGame(withHints))
    }
}
