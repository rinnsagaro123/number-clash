package com.numberclash.multiplayer

import com.numberclash.game.CardSelectionState
import com.numberclash.game.CompetitiveMatch
import com.numberclash.game.PlayerSlot
import org.json.JSONObject

object HostStateBuilder {

    fun build(match: CompetitiveMatch, forClient: Boolean): JSONObject {
        val mySlot = if (forClient) PlayerSlot.Two else PlayerSlot.One
        val hostBoard = match.session.playerOneBoard
        val guestBoard = match.session.playerTwoBoard

        val json = JSONObject()
        json.put("phase", match.phase.name)
        json.put("remaining", match.remainingSeconds)
        json.put("finishReason", match.finishReason?.name ?: JSONObject.NULL)
        json.put("winner", match.resolveWinner()?.name ?: JSONObject.NULL)

        putBoard(json, "host", hostBoard, match, PlayerSlot.One)
        putBoard(json, "guest", guestBoard, match, PlayerSlot.Two)

        // Legacy fields for older clients
        val myBoard = if (forClient) guestBoard else hostBoard
        val theirBoard = if (forClient) hostBoard else guestBoard
        val theirSlot = mySlot.opponent()
        json.put("myScore", myBoard.score)
        json.put("myHighest", myBoard.highestTile())
        json.put("myCanMove", myBoard.canMove())
        json.put("myCells", GameProtocol.cellsFlat(myBoard.snapshot()))
        json.put("opponentScore", theirBoard.score)
        json.put("opponentHighest", theirBoard.highestTile())
        json.put("opponentCells", GameProtocol.cellsFlat(theirBoard.snapshot()))
        json.put("myFrozen", match.abilities.isFrozen(mySlot))
        json.put("myConfused", match.abilities.isConfused(mySlot))
        json.put("opponentFrozen", match.abilities.isFrozen(theirSlot))
        json.put("opponentConfused", match.abilities.isConfused(theirSlot))
        json.put("opponentEffects", effectLabels(match, theirSlot))
        json.put("myEffects", effectLabels(match, mySlot))

        val card = cardSelectionJson(match.cardSelection, mySlot)
        json.put("cardSelection", card ?: JSONObject.NULL)
        json.put("p1Moves", match.playerOneValidMoves)
        json.put("p2Moves", match.playerTwoValidMoves)
        json.put("mysteryLine", match.cardMysteryHintLine(mySlot))
        json.put("timedEvent", match.timedEventBanner ?: JSONObject.NULL)
        return json
    }

    private fun putBoard(
        json: JSONObject,
        prefix: String,
        board: com.numberclash.game.BoardManager,
        match: CompetitiveMatch,
        slot: PlayerSlot,
    ) {
        json.put("${prefix}Score", board.score)
        json.put("${prefix}Highest", board.highestTile())
        json.put("${prefix}CanMove", board.canMove())
        json.put("${prefix}Cells", GameProtocol.cellsFlat(board.snapshot()))
        json.put("${prefix}Frozen", match.abilities.isFrozen(slot))
        json.put("${prefix}Confused", match.abilities.isConfused(slot))
        json.put("${prefix}Effects", effectLabels(match, slot))
    }

    private fun effectLabels(match: CompetitiveMatch, player: PlayerSlot): String {
        return match.abilities.snapshots(player).joinToString("|") { snap ->
            buildString {
                append(snap.label)
                snap.secondsLeft?.let { append(":").append(it) }
            }
        }
    }

    private fun cardSelectionJson(state: CardSelectionState?, mySlot: PlayerSlot): JSONObject? {
        if (state == null) return null
        return JSONObject()
            .put("player", state.player.name)
            .put("milestone", state.milestoneValue)
            .put("seconds", state.secondsRemaining)
            .put("offers", org.json.JSONArray(state.offers.map { it.name }))
            .put("canPick", state.player == mySlot)
            .put("premiumUnlock", state.premiumUnlock)
    }
}