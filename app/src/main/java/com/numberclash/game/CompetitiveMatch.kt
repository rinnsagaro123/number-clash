package com.numberclash.game

import kotlin.random.Random

/**
 * Timed local PvP with milestones, card picks, inventory, and ability effects.
 */
class CompetitiveMatch(
    seed: Long? = null,
) {
    private val rootRandom = seed?.let { Random(it) } ?: Random.Default
    private val cardRandom = Random(rootRandom.nextLong())

    val session = LocalDualBoardSession(seed)
    private val timer = MatchTimer()
    private val milestones = MilestoneManager()
    private var milestoneSchedule = CardMilestoneSchedule(
        personalTargets = emptyMap(),
        globalTargets = emptySet(),
    )
    private val cards = CardManager(cardRandom)
    val abilities = AbilityManager(Random(rootRandom.nextLong()))

    var phase: MatchPhase = MatchPhase.PreMatch
        private set

    var finishReason: MatchFinishReason? = null
        private set

    var cardSelection: CardSelectionState? = null
        private set

    val remainingSeconds: Int
        get() = timer.remainingSeconds

    var playerOneValidMoves: Int = 0
        private set

    var playerTwoValidMoves: Int = 0
        private set

    private val cardSelectionQueue = ArrayDeque<QueuedCardPick>()

    private data class QueuedCardPick(
        val player: PlayerSlot,
        val milestone: Int,
        val premiumUnlock: Boolean,
    )
    private var decisiveWinner: MatchWinner? = null
    private val firedTimedEvents = mutableSetOf<Int>()
    private val firedScheduledBoostAt = mutableSetOf<Int>()
    private val timedEventDeck = TimedEventDeck(Random(rootRandom.nextLong()))
    var timedEventBanner: String? = null
        private set

    internal fun vagueMilestoneHint(): String = milestoneSchedule.vagueHintLine()

    internal fun trailingPlayer(): PlayerSlot? {
        val s1 = session.playerOneBoard.score
        val s2 = session.playerTwoBoard.score
        return when {
            s1 < s2 -> PlayerSlot.One
            s2 < s1 -> PlayerSlot.Two
            else -> null
        }
    }

    private fun boards(): Map<PlayerSlot, BoardManager> = mapOf(
        PlayerSlot.One to session.playerOneBoard,
        PlayerSlot.Two to session.playerTwoBoard,
    )

    fun startMatch() {
        session.reset()
        timer.reset()
        milestoneSchedule = CardMilestoneSchedule.generate(cardRandom)
        milestones.reset(milestoneSchedule)
        cards.reset()
        abilities.reset()
        cardSelectionQueue.clear()
        cardSelection = null
        phase = MatchPhase.Running
        finishReason = null
        decisiveWinner = null
        playerOneValidMoves = 0
        playerTwoValidMoves = 0
        firedTimedEvents.clear()
        firedScheduledBoostAt.clear()
        timedEventBanner = null
        timedEventDeck.reset()
        maybeFireTimedEvent(GameConfig.MATCH_DURATION_SECONDS)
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
        session.reset()
        timer.reset()
        milestoneSchedule = CardMilestoneSchedule.generate(cardRandom)
        milestones.reset(milestoneSchedule)
        cards.reset()
        abilities.reset()
        cardSelectionQueue.clear()
        cardSelection = null
        finishReason = null
        decisiveWinner = null
        playerOneValidMoves = 0
        playerTwoValidMoves = 0
        firedTimedEvents.clear()
        firedScheduledBoostAt.clear()
        timedEventBanner = null
        timedEventDeck.reset()
    }

    fun selectOfferedCard(card: CardType) {
        val state = cardSelection ?: return
        if (!state.offers.contains(card)) return
        completeCardSelection(card)
    }

    fun activateInventoryCard(player: PlayerSlot, card: CardType): Boolean {
        if (phase != MatchPhase.Running) return false
        if (!cards.inventory(player).contains(card)) return false
        val userBoard = boardFor(player)
        val opponentBoard = boardFor(player.opponent())
        cards.removeCard(player, card)
        abilities.applyCard(player, card, userBoard, opponentBoard)
        return true
    }

    fun movesAllowed(): Boolean = phase == MatchPhase.Running && !timer.isExpired

    fun movePlayerOne(direction: Direction): MoveResult? =
        move(PlayerSlot.One, direction)

    fun movePlayerTwo(direction: Direction): MoveResult? =
        move(PlayerSlot.Two, direction)

    fun resolveWinner(): MatchWinner? {
        if (phase != MatchPhase.Finished) return null
        decisiveWinner?.let { return it }
        return winnerByScore()
    }

    fun inventory(player: PlayerSlot): List<CardType> = cards.inventory(player)

    fun secretCardsRemainingPersonal(player: PlayerSlot): Int = milestones.remainingPersonal(player)

    fun secretCardsRemainingGlobal(): Int = milestones.remainingGlobal()

    fun takeMilestoneReveal(): Int? = milestones.consumeRevealFlash()

    fun cardMysteryHintLine(forPlayer: PlayerSlot): String {
        val tiers = GameConfig.PVP_PERSONAL_MILESTONE_TILES.joinToString(" & ")
        val personalLeft = secretCardsRemainingPersonal(forPlayer)
        val globalLeft = secretCardsRemainingGlobal()
        return "Personal: merge $tiers ($personalLeft left for you) · $globalLeft global races"
    }

    fun activeEffects(player: PlayerSlot): List<ActiveEffectSnapshot> =
        abilities.snapshots(player)

    private fun move(player: PlayerSlot, direction: Direction): MoveResult? {
        if (!movesAllowed()) return null
        if (abilities.isFrozen(player)) return null
        val resolved = if (abilities.isConfused(player)) direction.opposite() else direction
        val board = boardFor(player)
        val suppressSpawn = abilities.shouldSkipSpawn(player)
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
        when (player) {
            PlayerSlot.One -> playerOneValidMoves++
            PlayerSlot.Two -> playerTwoValidMoves++
        }
        handleMilestones(player, result.newMilestoneValues)
        evaluatePostMoveDefeat()
        return result
    }

    private fun handleMilestones(player: PlayerSlot, values: List<Int>) {
        for (value in values) {
            if (milestones.tryClaim(value, player) == null) continue
            val premium = milestones.registerTierMerge(value, player) || milestones.isGlobalTarget(value)
            cardSelectionQueue.addLast(
                QueuedCardPick(player = player, milestone = value, premiumUnlock = premium),
            )
        }
        if (phase == MatchPhase.Running && cardSelection == null && cardSelectionQueue.isNotEmpty()) {
            beginNextCardSelection()
        }
    }

    private fun beginNextCardSelection() {
        val queued = cardSelectionQueue.removeFirst()
        timer.pause()
        phase = MatchPhase.CardSelection
        val offers = when (queued.milestone) {
            GameConfig.PVP_SCHEDULED_BOOST_MILESTONE -> cards.generateBoostOnlyOffer()
            else -> if (queued.premiumUnlock) {
                cards.generateOffer(trailingPlayer = isTrailing(queued.player))
            } else {
                cards.generateLateUnlockOffer()
            }
        }
        cardSelection = CardSelectionState(
            player = queued.player,
            milestoneValue = queued.milestone,
            offers = offers,
            secondsRemaining = GameConfig.CARD_SELECTION_SECONDS,
            premiumUnlock = queued.premiumUnlock,
        )
    }

    private fun isTrailing(player: PlayerSlot): Boolean = trailingPlayer() == player

    private fun tickRunningSecond() {
        abilities.tickSecond(boards())
        timer.tick()
        maybeScheduledBoostPick()
        maybeFireTimedEvent(timer.remainingSeconds)
        if (timer.isExpired) {
            finishByTimer()
        }
    }

    private fun maybeScheduledBoostPick() {
        val elapsed = GameConfig.MATCH_DURATION_SECONDS - timer.remainingSeconds
        val interval = GameConfig.PVP_SCHEDULED_BOOST_PICK_INTERVAL_SECONDS
        if (elapsed < interval || elapsed % interval != 0) return
        if (!firedScheduledBoostAt.add(elapsed)) return
        for (player in PlayerSlot.entries) {
            cardSelectionQueue.addLast(
                QueuedCardPick(
                    player = player,
                    milestone = GameConfig.PVP_SCHEDULED_BOOST_MILESTONE,
                    premiumUnlock = true,
                ),
            )
        }
        timedEventBanner = "${formatRemainingAsClock(timer.remainingSeconds)} — 30s boost pick (self only)"
        if (phase == MatchPhase.Running && cardSelection == null && cardSelectionQueue.isNotEmpty()) {
            beginNextCardSelection()
        }
    }

    private fun formatRemainingAsClock(remainingSeconds: Int): String {
        val m = remainingSeconds / 60
        val s = remainingSeconds % 60
        return "%d:%02d".format(m, s)
    }

    private fun maybeFireTimedEvent(remainingSeconds: Int) {
        if (remainingSeconds !in GameConfig.TIMED_EVENT_AT_REMAINING_SECONDS) return
        if (!firedTimedEvents.add(remainingSeconds)) return
        val includeHint = remainingSeconds == 90
        timedEventBanner = TimedEventDirector.resolve(
            remainingSeconds = remainingSeconds,
            match = this,
            deck = timedEventDeck,
            includeSecretHint = includeHint,
        )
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
        val userBoard = boardFor(state.player)
        val opponentBoard = boardFor(state.player.opponent())
        abilities.applyCard(state.player, picked, userBoard, opponentBoard)
        cardSelection = null
        if (cardSelectionQueue.isNotEmpty()) {
            beginNextCardSelection()
            return
        }
        timer.resume()
        phase = MatchPhase.Running
    }

    private fun evaluatePostMoveDefeat() {
        if (phase != MatchPhase.Running) return
        evaluateBoardLock()
    }

    private fun evaluateBoardLock() {
        val p1Stuck = !session.playerOneBoard.canMove()
        val p2Stuck = !session.playerTwoBoard.canMove()
        when {
            p1Stuck && p2Stuck -> {
                decisiveWinner = winnerByScore()
                finishReason = MatchFinishReason.BothBoardsLocked
                phase = MatchPhase.Finished
            }
            p1Stuck -> endMatch(MatchWinner.PlayerTwo, MatchFinishReason.BoardLocked)
            p2Stuck -> endMatch(MatchWinner.PlayerOne, MatchFinishReason.BoardLocked)
        }
    }

    private fun finishByTimer() {
        phase = MatchPhase.Finished
        val p1Inactive = playerOneValidMoves == 0
        val p2Inactive = playerTwoValidMoves == 0
        finishReason = when {
            p1Inactive && p2Inactive -> MatchFinishReason.TimeExpired
            p1Inactive || p2Inactive -> MatchFinishReason.NeverMoved
            else -> MatchFinishReason.TimeExpired
        }
        decisiveWinner = when {
            p1Inactive && p2Inactive -> MatchWinner.Draw
            p1Inactive && playerTwoValidMoves > 0 -> MatchWinner.PlayerTwo
            p2Inactive && playerOneValidMoves > 0 -> MatchWinner.PlayerOne
            else -> null
        }
        if (decisiveWinner == null) {
            decisiveWinner = winnerByScore()
        }
    }

    private fun endMatch(winner: MatchWinner, reason: MatchFinishReason) {
        phase = MatchPhase.Finished
        finishReason = reason
        decisiveWinner = winner
        cardSelection = null
        cardSelectionQueue.clear()
        timer.resume()
    }

    private fun boardFor(player: PlayerSlot): BoardManager = when (player) {
        PlayerSlot.One -> session.playerOneBoard
        PlayerSlot.Two -> session.playerTwoBoard
    }

    private fun winnerByScore(): MatchWinner {
        val s1 = session.playerOneBoard.score
        val s2 = session.playerTwoBoard.score
        return when {
            s1 > s2 -> MatchWinner.PlayerOne
            s2 > s1 -> MatchWinner.PlayerTwo
            else -> MatchWinner.Draw
        }
    }
}

private fun Direction.opposite(): Direction = when (this) {
    Direction.UP -> Direction.DOWN
    Direction.DOWN -> Direction.UP
    Direction.LEFT -> Direction.RIGHT
    Direction.RIGHT -> Direction.LEFT
}
