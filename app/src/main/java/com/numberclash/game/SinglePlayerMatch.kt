package com.numberclash.game

import kotlin.random.Random

/**
 * Solo score attack: unlimited time until the board locks. Merge 32/64 for cards; surprise every 60s.
 */
class SinglePlayerMatch(
    seed: Long? = null,
) {
    private val rootRandom = seed?.let { Random(it) } ?: Random.Default
    private val cardRandom = Random(rootRandom.nextLong())
    private val surpriseRandom = Random(rootRandom.nextLong())

    val board = BoardManager(Random(rootRandom.nextLong()))
    private val elapsed = ElapsedTimer()
    private val milestones = MilestoneManager()
    private var milestoneSchedule = CardMilestoneSchedule(
        personalTargets = emptyMap(),
        globalTargets = emptySet(),
    )
    private val cards = CardManager(cardRandom)
    val abilities = AbilityManager(Random(rootRandom.nextLong()))

    private val player = PlayerSlot.One

    var phase: MatchPhase = MatchPhase.PreMatch
        private set

    var finishReason: MatchFinishReason? = null
        private set

    var cardSelection: CardSelectionState? = null
        private set

    val elapsedSeconds: Int
        get() = elapsed.elapsedSeconds

    var timedEventBanner: String? = null
        private set

    private val cardSelectionQueue = ArrayDeque<Int>()
    private val firedSurpriseAt = mutableSetOf<Int>()
    private var validMoves = 0

    fun startMatch() {
        board.reset()
        elapsed.reset()
        milestoneSchedule = CardMilestoneSchedule.generateSinglePlayer(cardRandom)
        milestones.reset(milestoneSchedule)
        cards.reset()
        abilities.reset()
        cardSelectionQueue.clear()
        cardSelection = null
        phase = MatchPhase.Running
        finishReason = null
        validMoves = 0
        firedSurpriseAt.clear()
        timedEventBanner =
            "Unlimited run — merge to 32, 64, 128+ for boost cards (each merge)."
    }

    fun tickSecond() {
        when (phase) {
            MatchPhase.Running -> tickRunningSecond()
            MatchPhase.CardSelection -> tickCardSelectionSecond()
            else -> Unit
        }
    }

    fun returnToPreMatch() {
        phase = MatchPhase.PreMatch
        board.reset()
        elapsed.reset()
        milestones.reset(milestoneSchedule)
        cards.reset()
        abilities.reset()
        cardSelectionQueue.clear()
        cardSelection = null
        finishReason = null
        validMoves = 0
        firedSurpriseAt.clear()
        timedEventBanner = null
    }

    fun selectOfferedCard(card: CardType) {
        val state = cardSelection ?: return
        if (!state.offers.contains(card)) return
        completeCardSelection(card)
    }

    fun movesAllowed(): Boolean = phase == MatchPhase.Running

    fun move(direction: Direction): MoveResult? {
        if (!movesAllowed()) return null
        if (abilities.isFrozen(player)) return null
        val resolved = if (abilities.isConfused(player)) direction.opposite() else direction
        val suppressSpawn =
            !GameConfig.SINGLE_PLAYER_SPAWN_AFTER_MOVE || abilities.shouldSkipSpawn(player)
        val useLuckySpawn = abilities.luckySpawnsRemaining(player) > 0
        val result = board.move(
            direction = resolved,
            scoreMultiplier = abilities.scoreMultiplier(player),
            suppressSpawn = suppressSpawn,
            luckySpawnActive = useLuckySpawn,
        )
        if (!result.moved) return result
        val mergeBonus = abilities.consumeNextMergeBonus(player)
        if (mergeBonus > 0) {
            board.addBonusScore(mergeBonus)
        }
        if (suppressSpawn) {
            abilities.clearSkipSpawn(player)
        } else {
            if (useLuckySpawn) {
                abilities.consumeLuckySpawn(player)
            }
            if (abilities.hasQuickMove(player)) {
                abilities.setSkipSpawn(player)
            }
        }
        validMoves++
        handleMilestones(result.newMilestoneValues)
        evaluateBoardLock()
        return result
    }

    fun takeMilestoneReveal(): Int? = milestones.consumeRevealFlash()

    fun mysteryHintLine(): String =
        "Boost card pick when you merge 32, 64, 128, 256…"

    fun finalScore(): Int = board.score

    fun highestTile(): Int = board.highestTile()

    private fun handleMilestones(values: List<Int>) {
        for (value in values) {
            if (value !in GameConfig.SINGLE_PLAYER_MILESTONE_TILES) continue
            if (!BoardManager.isMilestoneValue(value)) continue
            milestones.flashReveal(value)
            cardSelectionQueue.addLast(value)
        }
        maybeStartCardSelection()
    }

    private fun maybeStartCardSelection() {
        if (phase == MatchPhase.Running && cardSelection == null && cardSelectionQueue.isNotEmpty()) {
            beginNextCardSelection()
        }
    }

    private fun beginNextCardSelection() {
        val milestone = cardSelectionQueue.removeFirst()
        elapsed.pause()
        phase = MatchPhase.CardSelection
        cardSelection = CardSelectionState(
            player = player,
            milestoneValue = milestone,
            offers = cards.generateBoostOnlyOffer(),
            secondsRemaining = GameConfig.CARD_SELECTION_SECONDS,
        )
    }

    private fun tickRunningSecond() {
        abilities.tickSecond(mapOf(player to board))
        val seconds = elapsed.tick() ?: return
        maybeMinuteSurprise(seconds)
    }

    private fun maybeMinuteSurprise(elapsedSeconds: Int) {
        val interval = GameConfig.SINGLE_PLAYER_SURPRISE_INTERVAL_SECONDS
        if (elapsedSeconds < interval || elapsedSeconds % interval != 0) return
        if (!firedSurpriseAt.add(elapsedSeconds)) return
        val surprise = SinglePlayerSurprise.random(surpriseRandom)
        val msg = surprise.apply(board, abilities, surpriseRandom)
        timedEventBanner = "${formatClock(elapsedSeconds)} — Minute surprise! $msg"
    }

    private fun tickCardSelectionSecond() {
        val state = cardSelection ?: return
        val next = state.secondsRemaining - 1
        if (next <= 0) {
            val picked = state.offers.random(cardRandom)
            completeCardSelection(picked)
        } else {
            cardSelection = state.copy(secondsRemaining = next)
        }
    }

    private fun completeCardSelection(picked: CardType) {
        val state = cardSelection ?: return
        abilities.applyCard(player, picked, board, board)
        cardSelection = null
        if (cardSelectionQueue.isNotEmpty()) {
            beginNextCardSelection()
            return
        }
        elapsed.resume()
        phase = MatchPhase.Running
    }

    private fun evaluateBoardLock() {
        if (phase != MatchPhase.Running) return
        if (!board.canMove()) {
            phase = MatchPhase.Finished
            finishReason = MatchFinishReason.BoardLocked
            cardSelection = null
            cardSelectionQueue.clear()
            elapsed.resume()
        }
    }

    private fun formatClock(totalSeconds: Int): String {
        val m = totalSeconds / 60
        val s = totalSeconds % 60
        return "%d:%02d".format(m, s)
    }
}

private fun Direction.opposite(): Direction = when (this) {
    Direction.UP -> Direction.DOWN
    Direction.DOWN -> Direction.UP
    Direction.LEFT -> Direction.RIGHT
    Direction.RIGHT -> Direction.LEFT
}