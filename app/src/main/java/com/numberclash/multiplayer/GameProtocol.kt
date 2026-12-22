package com.numberclash.multiplayer

import com.numberclash.game.CardType
import com.numberclash.game.Direction
import com.numberclash.game.MatchPhase
import com.numberclash.game.PlayerSlot
import org.json.JSONArray
import org.json.JSONObject

object GameProtocol {

    fun hello(name: String): String = JSONObject()
        .put("t", "HELLO")
        .put("name", name)
        .toString()

    fun lobby(hostReady: Boolean, clientReady: Boolean): String = JSONObject()
        .put("t", "LOBBY")
        .put("hostReady", hostReady)
        .put("clientReady", clientReady)
        .toString()

    fun matchStart(seed: Long, startTimeMs: Long): String = JSONObject()
        .put("t", "MATCH_START")
        .put("seed", seed)
        .put("startAt", startTimeMs)
        .toString()

    fun move(direction: Direction): String = JSONObject()
        .put("t", "MOVE")
        .put("dir", direction.name)
        .toString()

    fun pickCard(card: CardType): String = JSONObject()
        .put("t", "PICK_CARD")
        .put("card", card.name)
        .toString()

    fun state(payload: JSONObject): String = payload.put("t", "STATE").toString()

    fun parse(line: String): ParsedMessage? = runCatching {
        val json = JSONObject(line)
        when (json.getString("t")) {
            "HELLO" -> ParsedMessage.Hello(json.getString("name"))
            "LOBBY" -> ParsedMessage.Lobby(
                json.getBoolean("hostReady"),
                json.getBoolean("clientReady"),
            )
            "MATCH_START" -> ParsedMessage.MatchStart(
                json.getLong("seed"),
                json.getLong("startAt"),
            )
            "MOVE" -> ParsedMessage.Move(Direction.valueOf(json.getString("dir")))
            "PICK_CARD" -> ParsedMessage.PickCard(CardType.valueOf(json.getString("card")))
            "STATE" -> ParsedMessage.State(json)
            "DISCONNECT" -> ParsedMessage.Disconnect
            else -> null
        }
    }.getOrNull()

    fun disconnect(): String = JSONObject().put("t", "DISCONNECT").toString()

    fun cellsFlat(cells: Array<IntArray>): JSONArray {
        val arr = JSONArray()
        for (row in cells) {
            for (value in row) {
                arr.put(value)
            }
        }
        return arr
    }

    fun cellsFromFlat(arr: JSONArray): Array<IntArray> {
        val grid = Array(4) { IntArray(4) }
        var i = 0
        for (row in 0 until 4) {
            for (col in 0 until 4) {
                grid[row][col] = arr.getInt(i++)
            }
        }
        return grid
    }

    fun slotForRole(isHost: Boolean): PlayerSlot = if (isHost) PlayerSlot.One else PlayerSlot.Two
}

sealed class ParsedMessage {
    data class Hello(val name: String) : ParsedMessage()
    data class Lobby(val hostReady: Boolean, val clientReady: Boolean) : ParsedMessage()
    data class MatchStart(val seed: Long, val startTimeMs: Long) : ParsedMessage()
    data class Move(val direction: Direction) : ParsedMessage()
    data class PickCard(val card: CardType) : ParsedMessage()
    data class State(val json: JSONObject) : ParsedMessage()
    data object Disconnect : ParsedMessage()
}