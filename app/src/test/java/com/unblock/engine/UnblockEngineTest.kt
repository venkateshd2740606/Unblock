package com.unblock.engine

import com.unblock.domain.model.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnblockEngineTest {

    @Test
    fun tutorialLevel_isValidAndSolvable() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        assertTrue(UnblockEngine.validateLevel(level))
    }

    @Test
    fun slide_updatesCarPosition() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        var game = UnblockEngine.createInitialGame(level)
        val blocker = game.cars.first { !it.isExitCar }
        assertTrue(UnblockEngine.canSlide(game, blocker.id, 1))
        game = UnblockEngine.slide(game, blocker.id, 1)
        assertEquals(1, game.moves)
        val moved = game.cars.first { it.id == blocker.id }
        assertEquals(blocker.row + 1, moved.row)
    }

    @Test
    fun solveTutorial_completesGame() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        var game = UnblockEngine.createInitialGame(level)
        val solution = UnblockEngine.solve(game)!!
        solution.forEach { (carId, delta) ->
            game = UnblockEngine.slide(game, carId, delta)
        }
        assertTrue(UnblockEngine.isWon(game))
    }

    @Test
    fun generatedLevel_isValid() {
        val level = UnblockGenerator.generate(12345L, 1, Difficulty.EASY)
        assertTrue(UnblockEngine.validateLevel(level))
    }

    @Test
    fun carSelection_selectsAndDeselects() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        var game = UnblockEngine.createInitialGame(level)
        val exitCar = game.cars.first { it.isExitCar }
        game = UnblockEngine.onCarSelected(game, exitCar.id)
        assertEquals(exitCar.id, game.selectedCarId)
        game = UnblockEngine.onCarSelected(game, exitCar.id)
        assertEquals(null, game.selectedCarId)
    }

    @Test
    fun generator_sameSeed_producesSameLevel() {
        val a = UnblockGenerator.generate(999L, 5, Difficulty.MEDIUM)
        val b = UnblockGenerator.generate(999L, 5, Difficulty.MEDIUM)
        assertEquals(a.cars, b.cars)
    }

    @Test
    fun exitCar_winsAtRightEdge() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        val exitCar = level.cars.first { it.isExitCar }
        val wonCars = level.cars.map {
            if (it.isExitCar) it.copy(col = level.gridWidth - it.length) else it
        }
        assertTrue(UnblockEngine.isWon(wonCars, level))
        assertFalse(UnblockEngine.isWon(level.cars, level))
    }
}
