package com.unblock.engine

import com.unblock.domain.model.Car
import com.unblock.domain.model.Difficulty
import com.unblock.domain.model.GenerationProfile
import com.unblock.domain.model.Orientation
import com.unblock.domain.model.UnblockLevel
import kotlin.random.Random

object UnblockGenerator {

    fun generate(
        seed: Long,
        levelNumber: Int,
        difficulty: Difficulty,
        generationProfile: GenerationProfile = GenerationProfile()
    ): UnblockLevel {
        var attemptSeed = seed
        repeat(64) {
            val level = buildLevel(attemptSeed, levelNumber, difficulty, generationProfile)
            if (UnblockEngine.validateLevel(level)) return level
            attemptSeed++
        }
        return TutorialLevels.getTutorialLevel(0)!!.copy(
            seed = seed,
            levelNumber = levelNumber,
            difficulty = difficulty,
            isTutorial = false,
            isEndless = difficulty == Difficulty.ENDLESS
        )
    }

    fun generateForChallenge(
        seed: Long,
        levelNumber: Int,
        difficulty: Difficulty
    ): UnblockLevel = generate(seed, levelNumber, difficulty)

    fun seedFromLevelNumber(levelNumber: Int, difficulty: Difficulty): Long {
        val difficultyOffset = difficulty.ordinal * 100_000L
        return levelNumber.toLong() * 9973L + difficultyOffset + 42L
    }

    fun formatShareText(seed: Long, levelNumber: Int, difficulty: Difficulty): String =
        "Unblock Rush Hour\nSeed: $seed\nLevel: $levelNumber\nDifficulty: ${difficulty.name}"

    private fun buildLevel(
        seed: Long,
        levelNumber: Int,
        difficulty: Difficulty,
        profile: GenerationProfile
    ): UnblockLevel {
        val random = Random(seed)
        val width = UnblockLevel.DEFAULT_GRID_WIDTH
        val height = UnblockLevel.DEFAULT_GRID_HEIGHT
        val exitRow = UnblockLevel.DEFAULT_EXIT_ROW
        val carCount = carCountFor(difficulty, profile.carCountModifier)
        val cars = mutableListOf<Car>()
        var nextId = 0

        val exitCar = Car(
            id = nextId++,
            row = exitRow,
            col = 0,
            length = 2,
            orientation = Orientation.HORIZONTAL,
            isExitCar = true,
            colorIndex = 0
        )
        cars += exitCar

        repeat(carCount - 1) {
            val placed = placeRandomCar(random, cars, nextId, width, height, exitRow)
            if (placed != null) {
                cars += placed
                nextId++
            }
        }

        val scrambled = scramble(random, cars, width, height, exitRow, shuffleMovesFor(difficulty))
        return UnblockLevel(
            seed = seed,
            levelNumber = levelNumber,
            difficulty = difficulty,
            gridWidth = width,
            gridHeight = height,
            cars = scrambled,
            exitRow = exitRow,
            isEndless = difficulty == Difficulty.ENDLESS
        )
    }

    private fun placeRandomCar(
        random: Random,
        existing: List<Car>,
        id: Int,
        width: Int,
        height: Int,
        exitRow: Int
    ): Car? {
        repeat(40) {
            val orientation = if (random.nextBoolean()) Orientation.HORIZONTAL else Orientation.VERTICAL
            val length = if (random.nextBoolean()) 2 else 3
            val row = random.nextInt(height)
            val col = random.nextInt(width)
            val colorIndex = (id % 10) + 1
            val candidate = Car(id, row, col, length, orientation, colorIndex = colorIndex)
            if (candidate.isExitCar) return@repeat
            if (overlapsExitRow(candidate, exitRow) && blocksExit(candidate, exitRow, width)) return@repeat
            val combined = existing + candidate
            if (UnblockEngine.carsAreValid(combined, levelFor(combined, width, height, exitRow))) {
                return candidate
            }
        }
        return null
    }

    private fun overlapsExitRow(car: Car, exitRow: Int): Boolean =
        UnblockEngine.cellsFor(car).any { it.first == exitRow }

    private fun blocksExit(car: Car, exitRow: Int, width: Int): Boolean {
        if (!overlapsExitRow(car, exitRow)) return false
        return UnblockEngine.cellsFor(car).any { it.first == exitRow && it.second >= 2 }
    }

    private fun scramble(
        random: Random,
        cars: List<Car>,
        width: Int,
        height: Int,
        exitRow: Int,
        moves: Int
    ): List<Car> {
        var current = cars
        var made = 0
        var attempts = 0
        while (made < moves && attempts < moves * 30) {
            attempts++
            val car = current[random.nextInt(current.size)]
            val delta = if (random.nextBoolean()) 1 else -1
            val game = UnblockEngine.createInitialGame(levelFor(current, width, height, exitRow))
            if (!UnblockEngine.canSlide(game, car.id, delta)) continue
            current = UnblockEngine.slide(game, car.id, delta).cars
            made++
        }
        return current
    }

    private fun levelFor(cars: List<Car>, width: Int, height: Int, exitRow: Int): UnblockLevel =
        UnblockLevel(
            seed = 0,
            levelNumber = 1,
            difficulty = Difficulty.EASY,
            gridWidth = width,
            gridHeight = height,
            cars = cars,
            exitRow = exitRow
        )

    private fun carCountFor(difficulty: Difficulty, modifier: Int): Int {
        val base = when (difficulty) {
            Difficulty.BEGINNER -> 4
            Difficulty.EASY -> 5
            Difficulty.MEDIUM -> 7
            Difficulty.HARD -> 9
            Difficulty.EXPERT -> 11
            Difficulty.MASTER -> 13
            Difficulty.ENDLESS -> 6
        }
        return (base + modifier).coerceIn(3, 15)
    }

    private fun shuffleMovesFor(difficulty: Difficulty): Int = when (difficulty) {
        Difficulty.BEGINNER -> 8
        Difficulty.EASY -> 14
        Difficulty.MEDIUM -> 22
        Difficulty.HARD -> 32
        Difficulty.EXPERT -> 42
        Difficulty.MASTER -> 55
        Difficulty.ENDLESS -> 18
    }
}
