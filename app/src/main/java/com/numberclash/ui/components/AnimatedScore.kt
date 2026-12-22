package com.numberclash.ui.components

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit

@Composable
fun AnimatedScoreText(
    score: Int,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.SemiBold,
) {
    val animated by animateIntAsState(
        targetValue = score,
        animationSpec = tween(durationMillis = 320),
        label = "score",
    )
    Text(
        text = animated.toString(),
        modifier = modifier,
        color = color,
        fontWeight = fontWeight,
        fontSize = fontSize,
    )
}