package com.numberclash.ui.multiplayer

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numberclash.game.Direction
import com.numberclash.game.GameConfig
import kotlin.math.abs

private val CellEmpty = Color(0xFF1A1F2B)
private val CellGrid = Color(0xFF252B3A)
private val BlockCell = Color(0xFF5C6478)

enum class BluetoothBoardSize {
    Full,
    Compact,
}

@Composable
fun BluetoothGameBoard(
    cells: List<List<Int>>,
    accent: Color,
    frozen: Boolean,
    inputEnabled: Boolean,
    onMove: (Direction) -> Unit,
    size: BluetoothBoardSize = BluetoothBoardSize.Full,
) {
    val compact = size == BluetoothBoardSize.Compact
    val swipeThresholdPx = with(LocalDensity.current) { if (compact) 32.dp.toPx() else 48.dp.toPx() }
    val gridPadding = if (compact) 4.dp else 6.dp
    val cellGap = if (compact) 3.dp else 6.dp
    val gridRadius = if (compact) 8.dp else 12.dp
    val cellRadius = if (compact) 4.dp else 8.dp
    Column(
        modifier = Modifier
            .then(if (compact) Modifier.fillMaxWidth(0.46f) else Modifier.fillMaxWidth())
            .alpha(if (frozen) 0.45f else 1f)
            .then(
                if (inputEnabled) Modifier.bluetoothSwipe(swipeThresholdPx, onMove) else Modifier,
            )
            .background(CellGrid, RoundedCornerShape(gridRadius))
            .padding(gridPadding),
        verticalArrangement = Arrangement.spacedBy(cellGap),
    ) {
        cells.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(cellGap),
            ) {
                row.forEach { value ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .background(cellColor(value, accent), RoundedCornerShape(cellRadius)),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            value == GameConfig.CELL_BLOCKED -> Text(
                                "×",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (compact) 11.sp else 20.sp,
                            )
                            value != 0 -> Text(
                                value.toString(),
                                color = if (value <= 4) Color(0xFF1A1F2B) else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = when {
                                    compact -> when {
                                        value >= 1000 -> 7.sp
                                        value >= 100 -> 8.sp
                                        else -> 9.sp
                                    }
                                    value >= 1000 -> 14.sp
                                    value >= 100 -> 16.sp
                                    else -> 18.sp
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun cellColor(value: Int, accent: Color): Color = when {
    value == GameConfig.CELL_BLOCKED -> BlockCell
    value == 0 -> CellEmpty
    value >= 1024 -> accent
    value >= 128 -> accent.copy(alpha = 0.85f)
    else -> accent.copy(alpha = 0.55f)
}

private fun Modifier.bluetoothSwipe(threshold: Float, onMove: (Direction) -> Unit): Modifier =
    pointerInput(threshold, onMove) {
        var total = Offset.Zero
        detectDragGestures(
            onDragStart = { total = Offset.Zero },
            onDrag = { _, amount -> total += amount },
            onDragEnd = {
                val dx = total.x
                val dy = total.y
                if (maxOf(abs(dx), abs(dy)) < threshold) return@detectDragGestures
                val dir = if (abs(dx) > abs(dy)) {
                    if (dx > 0) Direction.RIGHT else Direction.LEFT
                } else {
                    if (dy > 0) Direction.DOWN else Direction.UP
                }
                onMove(dir)
            },
            onDragCancel = { total = Offset.Zero },
        )
    }