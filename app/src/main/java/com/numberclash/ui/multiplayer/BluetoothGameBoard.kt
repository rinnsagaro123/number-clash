package com.numberclash.ui.multiplayer

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.numberclash.game.Direction
import com.numberclash.ui.components.NumberClashBoard
import com.numberclash.ui.components.NumberClashBoardSize

@Composable
fun BluetoothGameBoard(
    cells: List<List<Int>>,
    accent: Color,
    frozen: Boolean,
    inputEnabled: Boolean,
    onMove: (Direction) -> Unit,
    size: NumberClashBoardSize = NumberClashBoardSize.Full,
    modifier: Modifier = Modifier,
) {
    NumberClashBoard(
        cells = cells,
        accent = accent,
        frozen = frozen,
        inputEnabled = inputEnabled,
        onMove = onMove,
        size = size,
    )
}