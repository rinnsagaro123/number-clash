package com.numberclash.game

enum class PlayerSlot {
    One,
    Two,
    ;

    fun opponent(): PlayerSlot = when (this) {
        One -> Two
        Two -> One
    }
}