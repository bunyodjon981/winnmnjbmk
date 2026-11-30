package com.example.ui.games

import kotlinx.coroutines.flow.SharedFlow
import org.json.JSONObject

data class GameSessionController(
    val isBotMode: Boolean,
    val isHost: Boolean,
    val myPlayerIndex: Int, // 0 = Player 1 (Host / Human), 1 = Player 2 (Client / Bot)
    val myName: String,
    val opponentName: String,
    val incomingMoves: SharedFlow<JSONObject>,
    val rematchSignals: SharedFlow<Unit>,
    val sendMove: (JSONObject) -> Unit,
    val onRoundFinished: (winnerIndex: Int?) -> Unit // 0 = P1, 1 = P2, null = draw
)
