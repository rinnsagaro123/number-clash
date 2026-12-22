package com.numberclash.game

import kotlin.random.Random

enum class TimedEventKind {
    LuckyBoth,
    DoubleBoth,
    QuickBoth,
    LuckyTrailing,
    DoubleTrailing,
    QuickTrailing,
    MergeBonusBoth,
    ;

    fun apply(match: CompetitiveMatch, trailing: PlayerSlot?): String = when (this) {
        LuckyBoth -> {
            PlayerSlot.entries.forEach { match.abilities.addLuckySpawn(it, GameConfig.LUCKY_SPAWN_USES) }
            "Lucky spawn for both players!"
        }
        DoubleBoth -> {
            PlayerSlot.entries.forEach {
                match.abilities.extendDoublePoints(it, GameConfig.DOUBLE_POINTS_SECONDS)
            }
            "${GameConfig.DOUBLE_POINTS_SECONDS}s 2× merge points for both!"
        }
        QuickBoth -> {
            PlayerSlot.entries.forEach {
                match.abilities.extendQuickMove(it, GameConfig.TIMED_EVENT_QUICK_MOVE_SECONDS)
            }
            "${GameConfig.TIMED_EVENT_QUICK_MOVE_SECONDS}s Quick moves for both!"
        }
        LuckyTrailing -> applyTrailing(trailing, match) { slot ->
            match.abilities.addLuckySpawn(slot, GameConfig.LUCKY_SPAWN_USES)
            "Lucky spawn for the player behind!"
        }
        DoubleTrailing -> applyTrailing(trailing, match) { slot ->
            match.abilities.extendDoublePoints(slot, GameConfig.DOUBLE_POINTS_SECONDS)
            "${GameConfig.DOUBLE_POINTS_SECONDS}s 2× points for the player behind!"
        }
        QuickTrailing -> applyTrailing(trailing, match) { slot ->
            match.abilities.extendQuickMove(slot, GameConfig.TIMED_EVENT_QUICK_MOVE_SECONDS)
            "Quick moves for the player behind!"
        }
        MergeBonusBoth -> {
            PlayerSlot.entries.forEach {
                match.abilities.addNextMergeBonus(it, GameConfig.TIMED_EVENT_MERGE_BONUS_POINTS)
            }
            "+${GameConfig.TIMED_EVENT_MERGE_BONUS_POINTS} on each player's next merge!"
        }
    }

    private fun applyTrailing(
        trailing: PlayerSlot?,
        match: CompetitiveMatch,
        block: (PlayerSlot) -> String,
    ): String {
        if (trailing == null) {
            PlayerSlot.entries.forEach { match.abilities.addLuckySpawn(it, 1) }
            return "Tied score — lucky spawn for both!"
        }
        return block(trailing)
    }
}

class TimedEventDeck(private val random: Random) {
    private val queue = ArrayDeque<TimedEventKind>()

    fun reset() {
        queue.clear()
    }

    fun draw(): TimedEventKind {
        if (queue.isEmpty()) {
            queue.addAll(
                listOf(
                    TimedEventKind.LuckyBoth,
                    TimedEventKind.DoubleBoth,
                    TimedEventKind.QuickBoth,
                    TimedEventKind.LuckyTrailing,
                    TimedEventKind.DoubleTrailing,
                    TimedEventKind.QuickTrailing,
                    TimedEventKind.MergeBonusBoth,
                ).shuffled(random),
            )
        }
        return queue.removeFirst()
    }
}

object TimedEventDirector {
    fun openingBanner(): String =
        "2:00 — Merge ? tiles for surprise cards! Events every 0:30 on the clock."

    fun clockLabel(remainingSeconds: Int): String = when (remainingSeconds) {
        120 -> "2:00"
        90 -> "1:30"
        60 -> "1:00"
        30 -> "0:30"
        else -> "%d:%02d".format(remainingSeconds / 60, remainingSeconds % 60)
    }

    fun resolve(
        remainingSeconds: Int,
        match: CompetitiveMatch,
        deck: TimedEventDeck,
        includeSecretHint: Boolean,
    ): String {
        if (remainingSeconds == GameConfig.MATCH_DURATION_SECONDS) {
            return openingBanner()
        }
        val trailing = match.trailingPlayer()
        val effect = deck.draw().apply(match, trailing)
        val base = "${clockLabel(remainingSeconds)} event — $effect"
        if (!includeSecretHint) return base
        val hint = match.vagueMilestoneHint()
        return if (hint.isBlank()) base else "$base $hint"
    }
}