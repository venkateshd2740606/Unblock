package com.unblock.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.unblock.R
import com.unblock.domain.model.Car
import com.unblock.domain.model.Orientation
import com.unblock.domain.model.UnblockGame
import com.unblock.engine.UnblockEngine
import com.unblock.engine.UnblockPalette
import kotlin.math.abs

@Composable
fun UnblockBoard(
    game: UnblockGame,
    reducedMotion: Boolean,
    onCarSelect: (Int) -> Unit,
    onCellTap: (row: Int, col: Int) -> Unit,
    onSwipe: (carId: Int, direction: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val boardDescription = stringResource(R.string.unblock_puzzle)
    val gridWidth = game.level.gridWidth
    val gridHeight = game.level.gridHeight

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp)
            .semantics { contentDescription = boardDescription },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.rush_hour_hint),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
        ) {
            val cellSize = minOf(maxWidth / gridWidth, maxHeight / (gridHeight + 0.5f))
            val boardWidth = cellSize * gridWidth
            val boardHeight = cellSize * gridHeight

            Box(
                modifier = Modifier
                    .width(boardWidth)
                    .height(boardHeight)
                    .align(Alignment.Center)
                    .pointerInput(game.selectedCarId, game.cars) {
                        detectTapGestures { offset ->
                            val col = (offset.x / cellSize.toPx()).toInt().coerceIn(0, gridWidth - 1)
                            val row = (offset.y / cellSize.toPx()).toInt().coerceIn(0, gridHeight - 1)
                            val car = game.cars.find { UnblockEngine.occupies(it, row, col) }
                            if (car != null) onCarSelect(car.id) else onCellTap(row, col)
                        }
                    }
                    .pointerInput(game.selectedCarId, game.cars) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val col = (change.position.x / cellSize.toPx()).toInt().coerceIn(0, gridWidth - 1)
                            val row = (change.position.y / cellSize.toPx()).toInt().coerceIn(0, gridHeight - 1)
                            val carId = game.selectedCarId
                                ?: game.cars.find { UnblockEngine.occupies(it, row, col) }?.id
                                ?: return@detectDragGestures
                            val car = game.cars.find { it.id == carId } ?: return@detectDragGestures
                            val direction = when (car.orientation) {
                                Orientation.HORIZONTAL -> when {
                                    abs(dragAmount.x) < 12f -> return@detectDragGestures
                                    dragAmount.x > 0 -> 1
                                    else -> -1
                                }
                                Orientation.VERTICAL -> when {
                                    abs(dragAmount.y) < 12f -> return@detectDragGestures
                                    dragAmount.y > 0 -> 1
                                    else -> -1
                                }
                            }
                            onSwipe(carId, direction)
                        }
                    }
            ) {
                game.cars.forEach { car ->
                    CarBlock(
                        car = car,
                        cellSize = cellSize,
                        selected = game.selectedCarId == car.id
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(y = cellSize * game.level.exitRow)
                        .width(cellSize * 0.4f)
                        .height(cellSize)
                        .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                )
            }
        }
    }
}

@Composable
private fun CarBlock(car: Car, cellSize: androidx.compose.ui.unit.Dp, selected: Boolean) {
    val width = if (car.orientation == Orientation.HORIZONTAL) cellSize * car.length else cellSize
    val height = if (car.orientation == Orientation.VERTICAL) cellSize * car.length else cellSize
    Box(
        modifier = Modifier
            .offset(x = cellSize * car.col, y = cellSize * car.row)
            .padding(2.dp)
            .width(width - 4.dp)
            .height(height - 4.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(UnblockPalette.colorForCar(car))
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                },
                shape = RoundedCornerShape(6.dp)
            )
    )
}

@Composable
fun GameStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Text(
        text = "$label: $value",
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier
    )
}
