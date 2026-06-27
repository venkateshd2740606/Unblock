package com.unblock.engine

import com.unblock.domain.model.Car
import com.unblock.domain.model.Difficulty
import com.unblock.domain.model.Orientation
import com.unblock.domain.model.UnblockLevel

object TutorialLevels {

    private const val EXIT_ROW = UnblockLevel.DEFAULT_EXIT_ROW

    val all: List<UnblockLevel> = listOf(
        level1ClearPath(),
        level2SingleBlocker(),
        level3TwoBlockers(),
        level4TruckPuzzle(),
        level5Challenge()
    )

    fun getTutorialLevel(index: Int): UnblockLevel? = all.getOrNull(index)

    private fun level1ClearPath(): UnblockLevel = UnblockLevel(
        seed = 1,
        levelNumber = 1,
        difficulty = Difficulty.BEGINNER,
        isTutorial = true,
        exitRow = EXIT_ROW,
        cars = listOf(
            exitCar(0),
            Car(1, row = 0, col = 2, length = 3, orientation = Orientation.VERTICAL, colorIndex = 1)
        )
    )

    private fun level2SingleBlocker(): UnblockLevel = UnblockLevel(
        seed = 2,
        levelNumber = 2,
        difficulty = Difficulty.BEGINNER,
        isTutorial = true,
        exitRow = EXIT_ROW,
        cars = listOf(
            exitCar(0),
            Car(1, row = 0, col = 2, length = 3, orientation = Orientation.VERTICAL, colorIndex = 1),
            Car(2, row = 3, col = 2, length = 3, orientation = Orientation.VERTICAL, colorIndex = 2)
        )
    )

    private fun level3TwoBlockers(): UnblockLevel = UnblockLevel(
        seed = 3,
        levelNumber = 3,
        difficulty = Difficulty.EASY,
        isTutorial = true,
        exitRow = EXIT_ROW,
        cars = listOf(
            exitCar(0),
            Car(1, row = 0, col = 2, length = 3, orientation = Orientation.VERTICAL, colorIndex = 1),
            Car(2, row = 3, col = 2, length = 3, orientation = Orientation.VERTICAL, colorIndex = 2),
            Car(3, row = 0, col = 4, length = 2, orientation = Orientation.VERTICAL, colorIndex = 3)
        )
    )

    private fun level4TruckPuzzle(): UnblockLevel = UnblockLevel(
        seed = 4,
        levelNumber = 4,
        difficulty = Difficulty.EASY,
        isTutorial = true,
        exitRow = EXIT_ROW,
        cars = listOf(
            exitCar(0),
            Car(1, row = 0, col = 2, length = 3, orientation = Orientation.VERTICAL, colorIndex = 1),
            Car(2, row = 3, col = 2, length = 3, orientation = Orientation.VERTICAL, colorIndex = 2),
            Car(3, row = 1, col = 4, length = 3, orientation = Orientation.VERTICAL, colorIndex = 3),
            Car(4, row = 0, col = 0, length = 2, orientation = Orientation.HORIZONTAL, colorIndex = 4)
        )
    )

    private fun level5Challenge(): UnblockLevel = UnblockLevel(
        seed = 5,
        levelNumber = 5,
        difficulty = Difficulty.MEDIUM,
        isTutorial = true,
        exitRow = EXIT_ROW,
        cars = listOf(
            exitCar(0),
            Car(1, row = 0, col = 2, length = 3, orientation = Orientation.VERTICAL, colorIndex = 1),
            Car(2, row = 3, col = 2, length = 3, orientation = Orientation.VERTICAL, colorIndex = 2),
            Car(3, row = 1, col = 4, length = 3, orientation = Orientation.VERTICAL, colorIndex = 3),
            Car(4, row = 0, col = 0, length = 2, orientation = Orientation.HORIZONTAL, colorIndex = 4),
            Car(5, row = 4, col = 0, length = 2, orientation = Orientation.HORIZONTAL, colorIndex = 5),
            Car(6, row = 5, col = 3, length = 3, orientation = Orientation.HORIZONTAL, colorIndex = 6)
        )
    )

    private fun exitCar(id: Int): Car = Car(
        id = id,
        row = EXIT_ROW,
        col = 0,
        length = 2,
        orientation = Orientation.HORIZONTAL,
        isExitCar = true,
        colorIndex = 0
    )
}
