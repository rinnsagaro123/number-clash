package com.numberclash.multiplayer

import com.numberclash.game.CardSelectionState
import com.numberclash.game.CardType
import com.numberclash.game.MatchFinishReason
import com.numberclash.game.MatchPhase
import com.numberclash.game.MatchWinner
import com.numberclash.game.PlayerSlot
import com.numberclash.ui.ActiveEffectUi
import com.numberclash.ui.PlayerBoardUiState
import org.json.JSONObject

object StateSyncMapper {

    fun hostBoard(json: JSONObject): PlayerBoardUiState =
        boardWithPrefix(json, "host")

    fun guestBoard(json: JSONObject): PlayerBoardUiState =
        boardWithPrefix(json, "guest")

    fun toPlayerBoard(json: JSONObject): PlayerBoardUiState {
        if (json.has("hostCells")) {
            return boardWithPrefix(json, if (json.optBoolean("viewerIsHost", false)) "host" else "guest")
        }
        return legacyMyBoard(json)
    }

    private fun boardWithPrefix(json: JSONObject, prefix: String): PlayerBoardUiState {
        val cells = runCatching {
            GameProtocol.cellsFromFlat(json.getJSONArray("${prefix}Cells"))
                .map { row -> row.toList() }
        }.getOrElse { List(4) { List(4) { 0 } } }
        val effectsRaw = json.optString("${prefix}Effects", "")
        val effects = parseEffects(effectsRaw)
        return PlayerBoardUiState(
            cells = cells,
            score = json.optInt("${prefix}Score", 0),
            highestTile = json.optInt("${prefix}Highest", 0),
            canMove = json.optBoolean("${prefix}CanMove", true),
            inventory = emptyList(),
            activeEffects = effects,
            frozen = json.optBoolean("${prefix}Frozen", false),
            confused = json.optBoolean("${prefix}Confused", false),
        )
    }

    private fun legacyMyBoard(json: JSONObject): PlayerBoardUiState {
        val cells = runCatching {
            GameProtocol.cellsFromFlat(json.getJSONArray("myCells"))
                .map { row -> row.toList() }
        }.getOrElse { List(4) { List(4) { 0 } } }
        val effectsRaw = json.optString("myEffects", "")
        return PlayerBoardUiState(
            cells = cells,
            score = json.optInt("myScore", 0),
            highestTile = json.optInt("myHighest", 0),
            canMove = json.optBoolean("myCanMove", true),
            inventory = emptyList(),
            activeEffects = parseEffects(effectsRaw),
            frozen = json.optBoolean("myFrozen", false),
            confused = json.optBoolean("myConfused", false),
        )
    }

    private fun parseEffects(effectsRaw: String): List<ActiveEffectUi> =
        effectsRaw.split("|").filter { it.isNotBlank() }.map { part ->
            val pieces = part.split(":")
            ActiveEffectUi(
                label = pieces.first(),
                secondsLeft = pieces.getOrNull(1)?.toIntOrNull(),
            )
        }

    fun toCardSelection(json: JSONObject?): CardSelectionState? {
        if (json == null || json === JSONObject.NULL) return null
        return runCatching {
            val offersJson = json.getJSONArray("offers")
            val offers = (0 until offersJson.length()).map { i ->
                CardType.valueOf(offersJson.getString(i))
            }
            CardSelectionState(
                player = PlayerSlot.valueOf(json.getString("player")),
                milestoneValue = json.getInt("milestone"),
                offers = offers,
                secondsRemaining = json.getInt("seconds"),
                premiumUnlock = json.optBoolean("premiumUnlock", true),
            )
        }.getOrNull()
    }

    fun toPhase(name: String): MatchPhase = runCatching {
        MatchPhase.valueOf(name)
    }.getOrElse { MatchPhase.PreMatch }

    fun toWinner(name: String?): MatchWinner? =
        name?.let { runCatching { MatchWinner.valueOf(it) }.getOrNull() }

    fun toFinishReason(name: String?): MatchFinishReason? =
        name?.let { runCatching { MatchFinishReason.valueOf(it) }.getOrNull() }

    fun canPickCard(json: JSONObject?): Boolean =
        json != null && json !== JSONObject.NULL && json.optBoolean("canPick", false)
}