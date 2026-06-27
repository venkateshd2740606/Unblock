package com.unblock.engine

import androidx.compose.ui.graphics.Color
import com.unblock.domain.model.Car
import com.unblock.domain.model.GameStatus
import com.unblock.domain.model.Orientation
import com.unblock.domain.model.UnblockGame
import com.unblock.domain.model.UnblockLevel

object UnblockPalette {
    val carColors: List<Color> = listOf(
        Color(0xFFD32F2F),
        Color(0xFF42A5F5),
        Color(0xFF66BB6A),
        Color(0xFFFFA726),
        Color(0xFFAB47BC),
        Color(0xFF26A69A),
        Color(0xFF5C6BC0),
        Color(0xFFEC407A),
        Color(0xFF8D6E63),
        Color(0xFF78909C),
        Color(0xFFFF7043),
        Color(0xFF9CCC65)
    )

    fun colorForCar(car: Car): Color =
        if (car.isExitCar) Color(0xFFD32F2F) else carColors[(car.colorIndex + 1) % carColors.size]
}

object UnblockEngine {

    fun createInitialGame(level: UnblockLevel): UnblockGame = UnblockGame(
        level = level,
        cars = level.cars
    )

    fun carAt(game: UnblockGame, carId: Int): Car? = game.cars.find { it.id == carId }

    fun isWon(game: UnblockGame): Boolean = isWon(game.cars, game.level)

    fun isWon(cars: List<Car>, level: UnblockLevel): Boolean {
        val exitCar = cars.find { it.isExitCar } ?: return false
        return exitCar.row == level.exitRow &&
            exitCar.col + exitCar.length == level.gridWidth
    }

    fun canSlide(game: UnblockGame, carId: Int, delta: Int): Boolean =
        slideDelta(game, carId, delta) != 0

    fun slideDelta(game: UnblockGame, carId: Int, delta: Int): Int {
        if (delta == 0) return 0
        val car = carAt(game, carId) ?: return 0
        val direction = delta.coerceIn(-1, 1)
        var steps = 0
        var current = car
        while (canPlace(game.cars, current, direction, game.level, excludeId = carId)) {
            current = movedCar(current, direction)
            steps += direction
            if (kotlin.math.abs(steps) >= kotlin.math.abs(delta)) break
        }
        return steps
    }

    fun maxSlideDelta(game: UnblockGame, carId: Int, direction: Int): Int {
        val sign = direction.coerceIn(-1, 1)
        var total = 0
        while (canSlide(game.copy(cars = applyDelta(game.cars, carId, total)), carId, sign)) {
            total += sign
        }
        return total
    }

    fun slide(game: UnblockGame, carId: Int, delta: Int): UnblockGame {
        val actualDelta = slideDelta(game, carId, delta)
        if (actualDelta == 0) return game
        val updatedCars = applyDelta(game.cars, carId, actualDelta)
        val won = isWon(updatedCars, game.level)
        return game.copy(
            cars = updatedCars,
            selectedCarId = carId,
            moves = game.moves + 1,
            status = if (won) GameStatus.COMPLETED else game.status,
            completedAt = if (won) System.currentTimeMillis() else game.completedAt,
            lastPlayedAt = System.currentTimeMillis()
        )
    }

    fun slideMax(game: UnblockGame, carId: Int, direction: Int): UnblockGame {
        val delta = maxSlideDelta(game, carId, direction)
        return if (delta == 0) game else slide(game, carId, delta)
    }

    fun onCarSelected(game: UnblockGame, carId: Int): UnblockGame {
        if (game.cars.none { it.id == carId }) return game
        val selected = game.selectedCarId
        return when {
            selected == null -> game.copy(selectedCarId = carId, lastPlayedAt = System.currentTimeMillis())
            selected == carId -> game.copy(selectedCarId = null, lastPlayedAt = System.currentTimeMillis())
            else -> game.copy(selectedCarId = carId, lastPlayedAt = System.currentTimeMillis())
        }
    }

    fun slideTowardCell(game: UnblockGame, row: Int, col: Int): UnblockGame {
        val selectedId = game.selectedCarId ?: return game
        val car = carAt(game, selectedId) ?: return game
        val delta = deltaTowardCell(car, row, col) ?: return game
        val signedDelta = if (delta > 0) 1 else -1
        var result = game
        repeat(kotlin.math.abs(delta)) {
            val next = slide(result, selectedId, signedDelta)
            if (next.moves == result.moves) return result
            result = next
        }
        return result
    }

    fun onCellTapped(game: UnblockGame, row: Int, col: Int): UnblockGame {
        val tappedCar = game.cars.find { occupies(it, row, col) }
        if (tappedCar != null) return onCarSelected(game, tappedCar.id)
        return slideTowardCell(game, row, col)
    }

    fun onSwipe(game: UnblockGame, carId: Int, direction: Int): UnblockGame {
        val selected = game.selectedCarId
        val targetId = if (selected != null && selected == carId) carId else carId
        val withSelection = if (selected == targetId) game else onCarSelected(game, targetId)
        return slideMax(withSelection, targetId, direction.coerceIn(-1, 1))
    }

    fun getHintMove(game: UnblockGame): Pair<Int, Int>? {
        if (isWon(game)) return null
        val exitCar = game.cars.find { it.isExitCar }
        if (exitCar != null && canSlide(game, exitCar.id, 1)) {
            return exitCar.id to 1
        }
        val solution = solve(game) ?: return null
        return solution.firstOrNull()
    }

    fun applyHint(game: UnblockGame): UnblockGame {
        val hint = getHintMove(game) ?: return game
        return slide(game, hint.first, hint.second).copy(hintsUsed = game.hintsUsed + 1)
    }

    fun validateLevel(level: UnblockLevel): Boolean {
        if (level.cars.isEmpty()) return false
        if (level.cars.none { it.isExitCar }) return false
        if (!carsAreValid(level.cars, level)) return false
        val game = createInitialGame(level)
        if (isWon(game)) return false
        return solve(game) != null
    }

    fun solve(game: UnblockGame): List<Pair<Int, Int>>? {
        if (isWon(game)) return emptyList()

        data class Node(val state: UnblockGame, val path: List<Pair<Int, Int>>)

        val visited = mutableSetOf(carStateKey(game.cars))
        val queue = ArrayDeque<Node>()
        queue.add(Node(game, emptyList()))

        while (queue.isNotEmpty()) {
            val (current, path) = queue.removeFirst()
            if (isWon(current)) return path

            for (car in current.cars) {
                for (delta in listOf(-1, 1)) {
                    if (!canSlide(current, car.id, delta)) continue
                    val next = slide(current, car.id, delta)
                    val key = carStateKey(next.cars)
                    if (key in visited) continue
                    visited.add(key)
                    queue.add(Node(next, path + (car.id to delta)))
                }
            }
            if (visited.size > 12_000) return null
        }
        return null
    }

    fun optimalMoveCount(game: UnblockGame): Int =
        solve(createInitialGame(game.level))?.size ?: game.moves.coerceAtLeast(1)

    fun carsAreValid(cars: List<Car>, level: UnblockLevel): Boolean {
        val occupied = mutableSetOf<Pair<Int, Int>>()
        for (car in cars) {
            if (car.length !in 2..3) return false
            for (cell in cellsFor(car)) {
                if (cell.first !in 0 until level.gridHeight || cell.second !in 0 until level.gridWidth) {
                    return false
                }
                if (cell in occupied) return false
                occupied += cell
            }
        }
        return true
    }

    fun cellsFor(car: Car): List<Pair<Int, Int>> = buildList {
        repeat(car.length) { offset ->
            if (car.orientation == Orientation.HORIZONTAL) {
                add(car.row to car.col + offset)
            } else {
                add(car.row + offset to car.col)
            }
        }
    }

    fun occupies(car: Car, row: Int, col: Int): Boolean =
        cellsFor(car).any { it.first == row && it.second == col }

    private fun deltaTowardCell(car: Car, row: Int, col: Int): Int? = when (car.orientation) {
        Orientation.HORIZONTAL -> when {
            row != car.row -> null
            col < car.col -> (car.col - col).takeIf { it != 0 }
            col >= car.col + car.length -> (col - (car.col + car.length - 1)).takeIf { it != 0 }
            else -> null
        }
        Orientation.VERTICAL -> when {
            col != car.col -> null
            row < car.row -> (car.row - row).takeIf { it != 0 }
            row >= car.row + car.length -> (row - (car.row + car.length - 1)).takeIf { it != 0 }
            else -> null
        }
    }

    private fun canPlace(
        cars: List<Car>,
        car: Car,
        direction: Int,
        level: UnblockLevel,
        excludeId: Int
    ): Boolean {
        val moved = movedCar(car, direction)
        return cellsFor(moved).all { (row, col) ->
            row in 0 until level.gridHeight &&
                col in 0 until level.gridWidth &&
                cars.none { other ->
                    other.id != excludeId && occupies(other, row, col)
                }
        }
    }

    private fun movedCar(car: Car, direction: Int): Car = when (car.orientation) {
        Orientation.HORIZONTAL -> car.copy(col = car.col + direction)
        Orientation.VERTICAL -> car.copy(row = car.row + direction)
    }

    private fun applyDelta(cars: List<Car>, carId: Int, delta: Int): List<Car> =
        cars.map { car ->
            if (car.id != carId || delta == 0) car
            else {
                var current = car
                val step = if (delta > 0) 1 else -1
                repeat(kotlin.math.abs(delta)) { current = movedCar(current, step) }
                current
            }
        }

    private fun carStateKey(cars: List<Car>): String =
        cars.sortedBy { it.id }.joinToString("|") { "${it.id}:${it.row},${it.col}" }
}
