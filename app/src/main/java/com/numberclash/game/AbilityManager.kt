package com.numberclash.game

import kotlin.random.Random

data class ActiveEffectSnapshot(
    val label: String,
    val secondsLeft: Int?,
)

private data class TimedEffect(var secondsLeft: Int)

private data class BlockCell(val row: Int, val col: Int, var secondsLeft: Int)

class AbilityManager(
    private val random: Random = Random.Default,
) {
  private val doublePoints = mutableMapOf(PlayerSlot.One to 0, PlayerSlot.Two to 0)
    private val quickMove = mutableMapOf(PlayerSlot.One to 0, PlayerSlot.Two to 0)
    private val frozen = mutableMapOf(PlayerSlot.One to 0, PlayerSlot.Two to 0)
    private val confused = mutableMapOf(PlayerSlot.One to 0, PlayerSlot.Two to 0)
    private val luckySpawns = mutableMapOf(PlayerSlot.One to 0, PlayerSlot.Two to 0)
    private val skipNextSpawn = mutableMapOf(PlayerSlot.One to false, PlayerSlot.Two to false)
    private val nextMergeBonus = mutableMapOf(PlayerSlot.One to 0, PlayerSlot.Two to 0)
    private val blocks = mutableMapOf(PlayerSlot.One to mutableListOf<BlockCell>(), PlayerSlot.Two to mutableListOf())

    fun reset() {
        listOf(doublePoints, quickMove, frozen, confused, luckySpawns).forEach { map ->
            map.keys.forEach { map[it] = 0 }
        }
        skipNextSpawn[PlayerSlot.One] = false
        skipNextSpawn[PlayerSlot.Two] = false
        nextMergeBonus[PlayerSlot.One] = 0
        nextMergeBonus[PlayerSlot.Two] = 0
        blocks.values.forEach { it.clear() }
    }

    fun tickSecond(boards: Map<PlayerSlot, BoardManager>) {
        decrement(doublePoints)
        decrement(quickMove)
        decrement(frozen)
        decrement(confused)
        blocks.forEach { (player, list) ->
            val board = boards[player] ?: return@forEach
            val iter = list.iterator()
            while (iter.hasNext()) {
                val cell = iter.next()
                cell.secondsLeft--
                if (cell.secondsLeft <= 0) {
                    board.clearBlocked(cell.row, cell.col)
                    iter.remove()
                }
            }
        }
    }

    fun isFrozen(player: PlayerSlot): Boolean = frozen[player]!! > 0

    fun isConfused(player: PlayerSlot): Boolean = confused[player]!! > 0

    fun hasQuickMove(player: PlayerSlot): Boolean = quickMove[player]!! > 0

    fun shouldSkipSpawn(player: PlayerSlot): Boolean = skipNextSpawn[player] == true

    fun clearSkipSpawn(player: PlayerSlot) {
        skipNextSpawn[player] = false
    }

    fun setSkipSpawn(player: PlayerSlot) {
        if (quickMove[player]!! > 0) {
            skipNextSpawn[player] = true
        }
    }

    fun scoreMultiplier(player: PlayerSlot): Int =
        if (doublePoints[player]!! > 0) 2 else 1

    fun luckySpawnsRemaining(player: PlayerSlot): Int = luckySpawns[player] ?: 0

    fun consumeLuckySpawn(player: PlayerSlot): Boolean {
        val remaining = luckySpawns[player] ?: 0
        if (remaining <= 0) return false
        luckySpawns[player] = remaining - 1
        return true
    }

    fun addLuckySpawn(player: PlayerSlot, uses: Int) {
        luckySpawns[player] = (luckySpawns[player] ?: 0) + uses
    }

    fun extendDoublePoints(player: PlayerSlot, seconds: Int) {
        doublePoints[player] = maxOf(doublePoints[player] ?: 0, seconds)
    }

    fun extendQuickMove(player: PlayerSlot, seconds: Int) {
        quickMove[player] = maxOf(quickMove[player] ?: 0, seconds)
    }

    fun addNextMergeBonus(player: PlayerSlot, points: Int) {
        nextMergeBonus[player] = (nextMergeBonus[player] ?: 0) + points
    }

    fun consumeNextMergeBonus(player: PlayerSlot): Int {
        val bonus = nextMergeBonus[player] ?: 0
        if (bonus > 0) {
            nextMergeBonus[player] = 0
        }
        return bonus
    }

    fun luckySpawnValue(base: Int): Int = when (base) {
        2 -> 4
        4 -> 8
        else -> base
    }

    fun blockedSnapshot(player: PlayerSlot): Set<Pair<Int, Int>> =
        blocks[player].orEmpty().map { it.row to it.col }.toSet()

    fun applyCard(
        user: PlayerSlot,
        card: CardType,
        userBoard: BoardManager,
        opponentBoard: BoardManager,
    ) {
        val target = when (card.category) {
            CardCategory.Boost -> user
            CardCategory.Attack -> user.opponent()
        }
        when (card) {
            CardType.DOUBLE_POINTS -> doublePoints[user] = GameConfig.DOUBLE_POINTS_SECONDS
            CardType.QUICK_MOVE -> quickMove[user] = GameConfig.QUICK_MOVE_SECONDS
            CardType.UPGRADE_TILE -> userBoard.upgradeHighestTile()
            CardType.LUCKY_SPAWN -> luckySpawns[user] = (luckySpawns[user] ?: 0) + GameConfig.LUCKY_SPAWN_USES
            CardType.FREEZE -> frozen[target] = GameConfig.FREEZE_SECONDS
            CardType.BLOCK -> placeBlock(target, opponentBoard)
            CardType.CONFUSION -> {
                val duration = GameConfig.CONFUSION_SECONDS
                confused[target] = maxOf(confused[target] ?: 0, duration)
            }
            CardType.SHUFFLE -> opponentBoard.shuffleTilesPreservingValues()
        }
    }

    fun snapshots(player: PlayerSlot): List<ActiveEffectSnapshot> {
        val list = mutableListOf<ActiveEffectSnapshot>()
        if (doublePoints[player]!! > 0) {
            list += ActiveEffectSnapshot("2× pts", doublePoints[player])
        }
        if (quickMove[player]!! > 0) {
            list += ActiveEffectSnapshot("Quick", quickMove[player])
        }
        if (luckySpawns[player]!! > 0) {
            list += ActiveEffectSnapshot("Lucky", luckySpawns[player])
        }
        if (frozen[player]!! > 0) {
            list += ActiveEffectSnapshot("Frozen", frozen[player])
        }
        if (confused[player]!! > 0) {
            list += ActiveEffectSnapshot("Confused", confused[player])
        }
        val blockCount = blocks[player].orEmpty().size
        if (blockCount > 0) {
            list += ActiveEffectSnapshot("Block", blocks[player]!!.firstOrNull()?.secondsLeft)
        }
        return list
    }

    private fun placeBlock(player: PlayerSlot, board: BoardManager) {
        val empty = board.emptyCells().filter { (r, c) ->
            blocks[player].orEmpty().none { it.row == r && it.col == c }
        }
        if (empty.isEmpty()) return
        val (row, col) = empty[random.nextInt(empty.size)]
        board.setBlocked(row, col)
        blocks.getOrPut(player) { mutableListOf() }
            .add(BlockCell(row, col, GameConfig.BLOCK_SECONDS))
    }

    private fun decrement(map: MutableMap<PlayerSlot, Int>) {
        map.keys.forEach { player ->
            val next = (map[player] ?: 0) - 1
            map[player] = next.coerceAtLeast(0)
        }
    }
}