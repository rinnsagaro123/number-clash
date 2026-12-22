package com.numberclash.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.numberclash.game.Direction
import com.numberclash.game.GameConfig
import kotlin.math.abs

enum class NumberClashBoardSize {
    Full,
    Compact,
}

private val CellEmpty = Color(0xFF151922)
private val CellGrid = Color(0xFF1E2433)
private val BlockCell = Color(0xFF5C6478)
private val GridStroke = Color(0xFF2E3548)

@Composable
fun NumberClashBoard(
    cells: List<List<Int>>,
    accent: Color,
    frozen: Boolean,
    inputEnabled: Boolean,
    onMove: (Direction) -> Unit,
    size: NumberClashBoardSize = NumberClashBoardSize.Full,
) {
    val compact = size == NumberClashBoardSize.Compact
    val swipeThresholdPx = with(LocalDensity.current) { if (compact) 32.dp.toPx() else 48.dp.toPx() }
    val gridPadding = if (compact) 4.dp else 8.dp
    val cellGap = if (compact) 3.dp else 6.dp
    val gridRadius = if (compact) 10.dp else 16.dp

    Column(
        modifier = Modifier
            .then(if (compact) Modifier.fillMaxWidth(0.46f) else Modifier.fillMaxWidth())
            .alpha(if (frozen) 0.5f else 1f)
            .then(
                if (inputEnabled) Modifier.boardSwipeGestures(swipeThresholdPx, onMove) else Modifier,
            )
            .clip(RoundedCornerShape(gridRadius))
            .background(CellGrid)
            .border(1.dp, GridStroke, RoundedCornerShape(gridRadius))
            .padding(gridPadding),
        verticalArrangement = Arrangement.spacedBy(cellGap),
    ) {
        cells.forEachIndexed { rowIndex, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(cellGap),
            ) {
                row.forEachIndexed { colIndex, value ->
                    NumberTileCell(
                        modifier = Modifier.weight(1f),
                        value = value,
                        accent = accent,
                        compact = compact,
                        cellKey = rowIndex * GameConfig.BOARD_SIZE + colIndex,
                    )
                }
            }
        }
    }
}

@Composable
private fun NumberTileCell(
    modifier: Modifier,
    value: Int,
    accent: Color,
    compact: Boolean,
    cellKey: Int,
) {
    val scale = remember(cellKey) { Animatable(1f) }
    LaunchedEffect(value) {
        if (value == 0 || value == GameConfig.CELL_BLOCKED) {
            scale.snapTo(1f)
            return@LaunchedEffect
        }
        scale.snapTo(0.78f)
        scale.animateTo(
            1.06f,
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        )
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium))
    }

    val shape = RoundedCornerShape(if (compact) 5.dp else 10.dp)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .scale(scale.value)
            .clip(shape)
            .background(tileBrush(value, accent), shape)
            .then(
                if (value > 0 && value != GameConfig.CELL_BLOCKED) {
                    Modifier.border(
                        width = if (compact) 0.5.dp else 1.dp,
                        color = Color.White.copy(alpha = if (value >= 128) 0.35f else 0.18f),
                        shape = shape,
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        when {
            value == GameConfig.CELL_BLOCKED -> Text(
                "×",
                color = Color.White.copy(alpha = 0.9f),
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 11.sp else 22.sp,
            )
            value == GameConfig.CELL_MYSTERY_GIFT -> Text(
                "?",
                color = Color(0xFFFFE566),
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (compact) 12.sp else 20.sp,
            )
            value > 0 -> Text(
                text = value.toString(),
                color = tileTextColor(value),
                fontWeight = FontWeight.ExtraBold,
                fontSize = tileFontSize(value, compact),
                letterSpacing = if (value >= 1000) (-0.5).sp else 0.sp,
            )
        }
    }
}

private fun tileBrush(value: Int, accent: Color): Brush {
    if (value == 0) return Brush.linearGradient(listOf(CellEmpty, CellEmpty))
    if (value == GameConfig.CELL_MYSTERY_GIFT) {
        return Brush.verticalGradient(listOf(Color(0xFF6B4FA2), Color(0xFF3D2D66)))
    }
    if (value == GameConfig.CELL_BLOCKED) return Brush.linearGradient(listOf(BlockCell, BlockCell.copy(alpha = 0.85f)))
    val top = accent.copy(alpha = when {
        value >= 1024 -> 1f
        value >= 256 -> 0.95f
        value >= 64 -> 0.82f
        else -> 0.62f
    })
    val bottom = accent.copy(alpha = top.alpha * 0.72f)
    return Brush.verticalGradient(listOf(top, bottom))
}

private fun tileTextColor(value: Int): Color =
    if (value <= 4) Color(0xFF0F1218) else Color.White

private fun tileFontSize(value: Int, compact: Boolean): androidx.compose.ui.unit.TextUnit {
    if (compact) {
        return when {
            value >= 1000 -> 7.sp
            value >= 100 -> 8.sp
            else -> 9.sp
        }
    }
    return when {
        value >= 1000 -> 13.sp
        value >= 100 -> 15.sp
        else -> 17.sp
    }
}

private fun Modifier.boardSwipeGestures(
    swipeThresholdPx: Float,
    onMove: (Direction) -> Unit,
): Modifier = pointerInput(swipeThresholdPx, onMove) {
    var dragTotal = Offset.Zero
    detectDragGestures(
        onDragStart = { dragTotal = Offset.Zero },
        onDrag = { _, dragAmount -> dragTotal += dragAmount },
        onDragEnd = {
            val dx = dragTotal.x
            val dy = dragTotal.y
            if (maxOf(abs(dx), abs(dy)) < swipeThresholdPx) return@detectDragGestures
            val direction = if (abs(dx) > abs(dy)) {
                if (dx > 0) Direction.RIGHT else Direction.LEFT
            } else {
                if (dy > 0) Direction.DOWN else Direction.UP
            }
            onMove(direction)
        },
        onDragCancel = { dragTotal = Offset.Zero },
    )
}