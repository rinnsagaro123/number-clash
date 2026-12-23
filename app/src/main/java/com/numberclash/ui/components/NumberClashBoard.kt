package com.numberclash.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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

private const val MOVE_ANIM_MS = 110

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

    var moveSnapshot by remember { mutableStateOf<List<List<Int>>?>(null) }
    var moveDirection by remember { mutableStateOf<Direction?>(null) }
    var activeMotions by remember { mutableStateOf<List<TileMotionPlan>?>(null) }
    val moveProgress = remember { Animatable(1f) }
    val isSliding = activeMotions != null

    val handleMove: (Direction) -> Unit = { direction ->
        moveSnapshot = cells.map { row -> row.toList() }
        moveDirection = direction
        onMove(direction)
    }

    LaunchedEffect(cells, moveSnapshot, moveDirection) {
        val before = moveSnapshot ?: return@LaunchedEffect
        val direction = moveDirection ?: return@LaunchedEffect
        if (before == cells) {
            moveSnapshot = null
            moveDirection = null
            return@LaunchedEffect
        }
        val plans = planBoardMotions(before, cells, direction)
        if (plans.isEmpty()) {
            moveSnapshot = null
            moveDirection = null
            return@LaunchedEffect
        }
        activeMotions = plans
        moveProgress.snapTo(0f)
        moveProgress.animateTo(1f, tween(MOVE_ANIM_MS, easing = FastOutSlowInEasing))
        activeMotions = null
        moveSnapshot = null
        moveDirection = null
        moveProgress.snapTo(1f)
    }

    BoxWithConstraints(
        modifier = Modifier
            .then(if (compact) Modifier.fillMaxWidth(0.46f) else Modifier.fillMaxWidth())
            .alpha(if (frozen) 0.5f else 1f)
            .then(
                if (inputEnabled) Modifier.boardSwipeGestures(swipeThresholdPx, handleMove) else Modifier,
            )
            .clip(RoundedCornerShape(gridRadius))
            .background(CellGrid)
            .border(1.dp, GridStroke, RoundedCornerShape(gridRadius))
            .padding(gridPadding),
    ) {
        val columns = GameConfig.BOARD_SIZE
        val gapPx = with(LocalDensity.current) { cellGap.toPx() }
        val innerWidth = constraints.maxWidth.toFloat()
        val cellPx = (innerWidth - gapPx * (columns - 1)) / columns
        val cellDp = with(LocalDensity.current) { cellPx.toDp() }
        val stepPx = cellPx + gapPx
        val t by moveProgress.asState()
        val motions = activeMotions

        Column(verticalArrangement = Arrangement.spacedBy(cellGap)) {
            cells.forEachIndexed { rowIndex, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(cellGap),
                ) {
                    row.forEachIndexed { colIndex, value ->
                        val hideTile = isSliding && value > 0 && value != GameConfig.CELL_BLOCKED &&
                            cellCoveredByMotion(motions, rowIndex, colIndex)
                        NumberTileCell(
                            modifier = Modifier.weight(1f),
                            value = if (hideTile) 0 else value,
                            accent = accent,
                            compact = compact,
                            cellKey = rowIndex * GameConfig.BOARD_SIZE + colIndex,
                            animatePop = !isSliding,
                        )
                    }
                }
            }
        }

        if (motions != null) {
            for (plan in motions) {
                key(plan.fromRow, plan.fromCol, plan.toRow, plan.toCol, plan.value) {
                    val startX = plan.fromCol * stepPx
                    val startY = plan.fromRow * stepPx
                    val endX = plan.toCol * stepPx
                    val endY = plan.toRow * stepPx
                    val x = startX + (endX - startX) * t
                    val y = startY + (endY - startY) * t
                    val displayValue = when {
                        plan.isSpawn -> plan.value
                        plan.mergePop && t > 0.65f -> plan.endValue
                        else -> plan.value
                    }
                    val tileScale = when {
                        plan.isSpawn -> 0.6f + 0.4f * t
                        plan.mergePop && t > 0.8f -> 1f + 0.08f * (1f - t) / 0.2f
                        else -> 1f
                    }
                    val tileAlpha = if (!plan.mergePop || plan.isSpawn || t < 0.95f) 1f else 0f

                    TileFace(
                        modifier = Modifier
                            .graphicsLayer {
                                translationX = x
                                translationY = y
                                scaleX = tileScale
                                scaleY = tileScale
                                alpha = tileAlpha
                            }
                            .size(cellDp),
                        value = displayValue,
                        accent = accent,
                        compact = compact,
                    )
                }
            }
        }
    }
}

private fun cellCoveredByMotion(motions: List<TileMotionPlan>?, row: Int, col: Int): Boolean {
    if (motions == null) return false
    return motions.any { plan ->
        val moved = plan.fromRow != plan.toRow || plan.fromCol != plan.toCol
        (plan.toRow == row && plan.toCol == col) || (moved && plan.fromRow == row && plan.fromCol == col)
    }
}

/** Drawing only — no springs (used for sliding overlays). */
@Composable
private fun TileFace(
    modifier: Modifier,
    value: Int,
    accent: Color,
    compact: Boolean,
) {
    if (value <= 0) return
    val shape = RoundedCornerShape(if (compact) 5.dp else 10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(tileBrush(value, accent), shape)
            .border(
                width = if (compact) 0.5.dp else 1.dp,
                color = Color.White.copy(alpha = if (value >= 128) 0.35f else 0.18f),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = value.toString(),
            color = tileTextColor(value),
            fontWeight = FontWeight.ExtraBold,
            fontSize = tileFontSize(value, compact),
            letterSpacing = if (value >= 1000) (-0.5).sp else 0.sp,
        )
    }
}

@Composable
private fun NumberTileCell(
    modifier: Modifier,
    value: Int,
    accent: Color,
    compact: Boolean,
    cellKey: Int,
    animatePop: Boolean = true,
) {
    val scale = remember(cellKey) { Animatable(1f) }
    LaunchedEffect(value, animatePop) {
        if (!animatePop || value == 0 || value == GameConfig.CELL_BLOCKED) {
            scale.snapTo(1f)
            return@LaunchedEffect
        }
        scale.snapTo(0.94f)
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh))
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
    if (value == GameConfig.CELL_BLOCKED) {
        return Brush.linearGradient(listOf(BlockCell, BlockCell.copy(alpha = 0.85f)))
    }
    val top = accent.copy(
        alpha = when {
            value >= 1024 -> 1f
            value >= 256 -> 0.95f
            value >= 64 -> 0.82f
            else -> 0.62f
        },
    )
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