package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BrushedBrass
import com.example.ui.theme.CobaltSlate
import com.example.ui.theme.EspressoWalnut
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.delay
import org.json.JSONObject
import kotlin.math.abs

@Composable
fun TurnBanner(
    turnPlayer: Int,
    myPlayerIndex: Int,
    winner: Int?,
    isDraw: Boolean,
    myName: String,
    opponentName: String,
    extraStatus: String = ""
) {
    val text = when {
        winner != null -> if (winner == myPlayerIndex) "$myName gʻolib boʻldi!" else "$opponentName gʻolib boʻldi!"
        isDraw -> "Durang natija!"
        turnPlayer == myPlayerIndex -> "Sizning navbatingiz ($myName)"
        else -> "Navbat: $opponentName"
    }
    val bg = when {
        winner == myPlayerIndex -> ForestEmerald.copy(alpha = 0.16f)
        winner != null -> TerracottaRed.copy(alpha = 0.16f)
        turnPlayer == myPlayerIndex -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (extraStatus.isNotEmpty()) {
                Text(
                    text = extraStatus,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ==========================================
// 1. TIC-TAC-TOE (X va O - 3x3 & 5x5)
// ==========================================
@Composable
fun TicTacToeGame(controller: GameSessionController) {
    var gridSize by remember { mutableIntStateOf(3) }
    var board by remember { mutableStateOf(IntArray(gridSize * gridSize) { -1 }) }
    var turn by remember { mutableIntStateOf(0) }
    var winner by remember { mutableStateOf<Int?>(null) }
    var winLine by remember { mutableStateOf<List<Int>>(emptyList()) }
    var isDraw by remember { mutableStateOf(false) }

    fun winLengthFor(n: Int) = if (n == 3) 3 else 4

    fun checkResult(b: IntArray, n: Int): Pair<Int?, List<Int>> {
        val target = winLengthFor(n)
        val dirs = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)
        for (r in 0 until n) {
            for (c in 0 until n) {
                val p = b[r * n + c]
                if (p == -1) continue
                for ((dc, dr) in dirs) {
                    val cells = mutableListOf(r * n + c)
                    var ok = true
                    for (k in 1 until target) {
                        val nr = r + dr * k
                        val nc = c + dc * k
                        if (nr !in 0 until n || nc !in 0 until n || b[nr * n + nc] != p) {
                            ok = false
                            break
                        }
                        cells.add(nr * n + nc)
                    }
                    if (ok) return p to cells
                }
            }
        }
        return null to emptyList()
    }

    fun reset(newSize: Int = gridSize) {
        gridSize = newSize
        board = IntArray(newSize * newSize) { -1 }
        turn = 0
        winner = null
        winLine = emptyList()
        isDraw = false
    }

    fun applyMove(idx: Int, player: Int) {
        if (board[idx] != -1 || winner != null || isDraw) return
        val next = board.copyOf()
        next[idx] = player
        board = next
        val (w, line) = checkResult(next, gridSize)
        if (w != null) {
            winner = w
            winLine = line
            controller.onRoundFinished(w)
        } else if (next.none { it == -1 }) {
            isDraw = true
            controller.onRoundFinished(null)
        } else {
            turn = 1 - player
        }
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            when (json.optString("action")) {
                "move" -> applyMove(json.getInt("idx"), json.getInt("player"))
                "size" -> reset(json.getInt("n"))
            }
        }
    }

    LaunchedEffect(controller) {
        controller.rematchSignals.collect { reset(gridSize) }
    }

    // Smart AI
    LaunchedEffect(turn, board, winner, isDraw) {
        if (controller.isBotMode && turn == 1 && winner == null && !isDraw) {
            delay(380)
            val empty = board.indices.filter { board[it] == -1 }
            if (empty.isNotEmpty()) {
                val chosen = if (gridSize == 3) {
                    bestTtt3Move(board, 1)
                } else {
                    empty.firstOrNull { idx ->
                        val t = board.copyOf().also { it[idx] = 1 }
                        checkResult(t, gridSize).first == 1
                    } ?: empty.firstOrNull { idx ->
                        val t = board.copyOf().also { it[idx] = 0 }
                        checkResult(t, gridSize).first == 0
                    } ?: empty.random()
                }
                applyMove(chosen, 1)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(3 to "3x3 Klassik", 5 to "5x5 (4 ta ketma-ket)").forEach { (sz, label) ->
                FilterChip(
                    selected = gridSize == sz,
                    onClick = {
                        if (controller.isHost || controller.isBotMode) {
                            reset(sz)
                            if (!controller.isBotMode) {
                                controller.sendMove(JSONObject().put("action", "size").put("n", sz))
                            }
                        }
                    },
                    label = { Text(label) }
                )
            }
        }

        TurnBanner(turn, controller.myPlayerIndex, winner, isDraw, controller.myName, controller.opponentName)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .border(3.dp, Color(0xFF4A3020), RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_bg_wood_board),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(gridSize, turn, winner, isDraw) {
                            detectTapGestures { offset ->
                                if (turn != controller.myPlayerIndex || winner != null || isDraw) return@detectTapGestures
                                val cellW = size.width / gridSize.toFloat()
                                val cellH = size.height / gridSize.toFloat()
                                val c = (offset.x / cellW).toInt().coerceIn(0, gridSize - 1)
                                val r = (offset.y / cellH).toInt().coerceIn(0, gridSize - 1)
                                val idx = r * gridSize + c
                                if (board[idx] == -1) {
                                    applyMove(idx, controller.myPlayerIndex)
                                    if (!controller.isBotMode) {
                                        controller.sendMove(
                                            JSONObject().put("action", "move")
                                                .put("idx", idx)
                                                .put("player", controller.myPlayerIndex)
                                        )
                                    }
                                }
                            }
                        }
                ) {
                    val cell = size.width / gridSize
                    val pad = cell * 0.22f
                    // Grid grooves
                    for (i in 1 until gridSize) {
                        val pos = cell * i
                        drawLine(Color(0xFF2B1B12).copy(alpha = 0.6f), Offset(pos, 18f), Offset(pos, size.height - 18f), 6f, StrokeCap.Round)
                        drawLine(Color(0xFF2B1B12).copy(alpha = 0.6f), Offset(18f, pos), Offset(size.width - 18f, pos), 6f, StrokeCap.Round)
                    }
                    // Marks
                    for (r in 0 until gridSize) {
                        for (c in 0 until gridSize) {
                            val v = board[r * gridSize + c]
                            val cx = c * cell + cell / 2f
                            val cy = r * cell + cell / 2f
                            val d = cell / 2f - pad
                            if (v == 0) {
                                drawLine(TerracottaRed, Offset(cx - d, cy - d), Offset(cx + d, cy + d), 14f, StrokeCap.Round)
                                drawLine(TerracottaRed, Offset(cx + d, cy - d), Offset(cx - d, cy + d), 14f, StrokeCap.Round)
                            } else if (v == 1) {
                                drawCircle(WarmIvory, radius = d, center = Offset(cx, cy), style = Stroke(width = 14f))
                            }
                        }
                    }
                    // Win line
                    if (winLine.size >= 2) {
                        val f = winLine.first()
                        val l = winLine.last()
                        val fx = (f % gridSize) * cell + cell / 2f
                        val fy = (f / gridSize) * cell + cell / 2f
                        val lx = (l % gridSize) * cell + cell / 2f
                        val ly = (l / gridSize) * cell + cell / 2f
                        drawLine(BrushedBrass, Offset(fx, fy), Offset(lx, ly), 12f, StrokeCap.Round)
                    }
                }
            }
        }
    }
}

private fun bestTtt3Move(board: IntArray, ai: Int): Int {
    val lines = arrayOf(
        intArrayOf(0, 1, 2), intArrayOf(3, 4, 5), intArrayOf(6, 7, 8),
        intArrayOf(0, 3, 6), intArrayOf(1, 4, 7), intArrayOf(2, 5, 8),
        intArrayOf(0, 4, 8), intArrayOf(2, 4, 6)
    )
    fun winnerOf(b: IntArray): Int? {
        for (l in lines) {
            val a = b[l[0]]
            if (a != -1 && a == b[l[1]] && a == b[l[2]]) return a
        }
        return null
    }
    fun minimax(b: IntArray, isMax: Boolean, depth: Int): Int {
        val w = winnerOf(b)
        if (w == ai) return 10 - depth
        if (w == 1 - ai) return depth - 10
        if (b.none { it == -1 }) return 0
        var best = if (isMax) -100 else 100
        for (i in b.indices) {
            if (b[i] == -1) {
                b[i] = if (isMax) ai else 1 - ai
                val sc = minimax(b, !isMax, depth + 1)
                b[i] = -1
                best = if (isMax) maxOf(best, sc) else minOf(best, sc)
            }
        }
        return best
    }
    var bestScore = -1000
    var bestIdx = board.indexOfFirst { it == -1 }
    for (i in board.indices) {
        if (board[i] == -1) {
            val copy = board.copyOf()
            copy[i] = ai
            val s = minimax(copy, false, 0)
            if (s > bestScore) {
                bestScore = s
                bestIdx = i
            }
        }
    }
    return bestIdx
}

// ==========================================
// 2. CONNECT FOUR (Toʻrtta Ketma-Ket)
// ==========================================
@Composable
fun ConnectFourGame(controller: GameSessionController) {
    val rows = 6
    val cols = 7
    var board by remember { mutableStateOf(IntArray(rows * cols) { -1 }) }
    var turn by remember { mutableIntStateOf(0) }
    var winner by remember { mutableStateOf<Int?>(null) }
    var isDraw by remember { mutableStateOf(false) }

    fun checkWin(b: IntArray): Int? {
        val dirs = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val p = b[r * cols + c]
                if (p == -1) continue
                for ((dc, dr) in dirs) {
                    var ok = true
                    for (k in 1..3) {
                        val nr = r + dr * k
                        val nc = c + dc * k
                        if (nr !in 0 until rows || nc !in 0 until cols || b[nr * cols + nc] != p) {
                            ok = false; break
                        }
                    }
                    if (ok) return p
                }
            }
        }
        return null
    }

    fun dropRow(b: IntArray, col: Int): Int {
        for (r in rows - 1 downTo 0) {
            if (b[r * cols + col] == -1) return r
        }
        return -1
    }

    fun applyDrop(col: Int, player: Int) {
        if (winner != null || isDraw) return
        val r = dropRow(board, col)
        if (r < 0) return
        val next = board.copyOf()
        next[r * cols + col] = player
        board = next
        val w = checkWin(next)
        if (w != null) {
            winner = w
            controller.onRoundFinished(w)
        } else if (next.none { it == -1 }) {
            isDraw = true
            controller.onRoundFinished(null)
        } else {
            turn = 1 - player
        }
    }

    fun reset() {
        board = IntArray(rows * cols) { -1 }
        turn = 0
        winner = null
        isDraw = false
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            applyDrop(json.getInt("col"), json.getInt("player"))
        }
    }
    LaunchedEffect(controller) {
        controller.rematchSignals.collect { reset() }
    }

    LaunchedEffect(turn, board, winner, isDraw) {
        if (controller.isBotMode && turn == 1 && winner == null && !isDraw) {
            delay(420)
            val validCols = (0 until cols).filter { dropRow(board, it) >= 0 }
            if (validCols.isNotEmpty()) {
                val winCol = validCols.firstOrNull { col ->
                    val r = dropRow(board, col)
                    val copy = board.copyOf().also { it[r * cols + col] = 1 }
                    checkWin(copy) == 1
                }
                val blockCol = validCols.firstOrNull { col ->
                    val r = dropRow(board, col)
                    val copy = board.copyOf().also { it[r * cols + col] = 0 }
                    checkWin(copy) == 0
                }
                val col = winCol ?: blockCol ?: validCols.minByOrNull { abs(it - 3) } ?: validCols.random()
                applyDrop(col, 1)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TurnBanner(turn, controller.myPlayerIndex, winner, isDraw, controller.myName, controller.opponentName)

        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(7f / 6f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF3E291C))
                    .border(3.dp, Color(0xFF281910), RoundedCornerShape(20.dp))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(turn, winner, isDraw) {
                            detectTapGestures { offset ->
                                if (turn != controller.myPlayerIndex || winner != null || isDraw) return@detectTapGestures
                                val col = (offset.x / (size.width / cols)).toInt().coerceIn(0, cols - 1)
                                if (dropRow(board, col) >= 0) {
                                    applyDrop(col, controller.myPlayerIndex)
                                    if (!controller.isBotMode) {
                                        controller.sendMove(
                                            JSONObject().put("col", col).put("player", controller.myPlayerIndex)
                                        )
                                    }
                                }
                            }
                        }
                ) {
                    val cw = size.width / cols
                    val ch = size.height / rows
                    val radius = minOf(cw, ch) * 0.38f
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val cx = c * cw + cw / 2f
                            val cy = r * ch + ch / 2f
                            val v = board[r * cols + c]
                            val colr = when (v) {
                                0 -> TerracottaRed
                                1 -> BrushedBrass
                                else -> Color(0xFF21140D)
                            }
                            drawCircle(colr, radius, Offset(cx, cy))
                            if (v != -1) {
                                drawCircle(
                                    Color.White.copy(alpha = 0.25f),
                                    radius * 0.6f,
                                    Offset(cx - radius * 0.2f, cy - radius * 0.2f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 3. CHECKERS (Shashka 8x8)
// ==========================================
@Composable
fun CheckersGame(controller: GameSessionController) {
    // 0 = empty, 1 = P0 normal, 2 = P0 king, 3 = P1 normal, 4 = P1 king
    fun initialBoard(): IntArray {
        val b = IntArray(64)
        for (r in 0..2) for (c in 0..7) if ((r + c) % 2 == 1) b[r * 8 + c] = 3
        for (r in 5..7) for (c in 0..7) if ((r + c) % 2 == 1) b[r * 8 + c] = 1
        return b
    }

    var board by remember { mutableStateOf(initialBoard()) }
    var turn by remember { mutableIntStateOf(0) }
    var selectedIdx by remember { mutableStateOf<Int?>(null) }
    var winner by remember { mutableStateOf<Int?>(null) }

    fun ownerOf(piece: Int): Int = when (piece) {
        1, 2 -> 0
        3, 4 -> 1
        else -> -1
    }

    data class Move(val from: Int, val to: Int, val captured: Int? = null)

    fun legalMovesFor(b: IntArray, player: Int): List<Move> {
        val jumps = mutableListOf<Move>()
        val steps = mutableListOf<Move>()
        for (idx in 0 until 64) {
            val p = b[idx]
            if (ownerOf(p) != player) continue
            val isKing = p == 2 || p == 4
            val r = idx / 8
            val c = idx % 8
            val drs = if (isKing) listOf(-1, 1) else if (player == 0) listOf(-1) else listOf(1)
            for (dr in drs) {
                for (dc in listOf(-1, 1)) {
                    val nr = r + dr
                    val nc = c + dc
                    if (nr in 0..7 && nc in 0..7) {
                        val nIdx = nr * 8 + nc
                        if (b[nIdx] == 0) {
                            steps.add(Move(idx, nIdx))
                        } else if (ownerOf(b[nIdx]) == 1 - player) {
                            val jr = nr + dr
                            val jc = nc + dc
                            if (jr in 0..7 && jc in 0..7 && b[jr * 8 + jc] == 0) {
                                jumps.add(Move(idx, jr * 8 + jc, nIdx))
                            }
                        }
                    }
                }
            }
        }
        return if (jumps.isNotEmpty()) jumps else steps
    }

    fun applyMove(m: Move, player: Int) {
        val next = board.copyOf()
        var piece = next[m.from]
        next[m.from] = 0
        if (m.captured != null) next[m.captured] = 0
        val destRow = m.to / 8
        if (piece == 1 && destRow == 0) piece = 2
        if (piece == 3 && destRow == 7) piece = 4
        next[m.to] = piece
        board = next
        selectedIdx = null

        val opp = 1 - player
        val oppMoves = legalMovesFor(next, opp)
        val oppHasPieces = next.any { ownerOf(it) == opp }
        if (!oppHasPieces || oppMoves.isEmpty()) {
            winner = player
            controller.onRoundFinished(player)
        } else {
            turn = opp
        }
    }

    fun reset() {
        board = initialBoard()
        turn = 0
        selectedIdx = null
        winner = null
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            val cap = if (json.has("cap")) json.getInt("cap") else null
            applyMove(Move(json.getInt("from"), json.getInt("to"), cap), json.getInt("player"))
        }
    }
    LaunchedEffect(controller) {
        controller.rematchSignals.collect { reset() }
    }

    LaunchedEffect(turn, board, winner) {
        if (controller.isBotMode && turn == 1 && winner == null) {
            delay(450)
            val moves = legalMovesFor(board, 1)
            if (moves.isNotEmpty()) {
                val chosen = moves.firstOrNull { it.captured != null }
                    ?: moves.firstOrNull { (it.to / 8) == 7 }
                    ?: moves.random()
                applyMove(chosen, 1)
            }
        }
    }

    val allMoves = remember(board, turn) { legalMovesFor(board, turn) }
    val activeTargets = remember(selectedIdx, allMoves) {
        selectedIdx?.let { s -> allMoves.filter { it.from == s } }.orEmpty()
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TurnBanner(turn, controller.myPlayerIndex, winner, false, controller.myName, controller.opponentName)

        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(3.dp, EspressoWalnut, RoundedCornerShape(16.dp))
                    .pointerInput(turn, selectedIdx, board, winner) {
                        detectTapGestures { offset ->
                            if (turn != controller.myPlayerIndex || winner != null) return@detectTapGestures
                            val cell = size.width / 8f
                            val c = (offset.x / cell).toInt().coerceIn(0, 7)
                            val r = (offset.y / cell).toInt().coerceIn(0, 7)
                            val idx = r * 8 + c

                            val moveMatch = activeTargets.firstOrNull { it.to == idx }
                            if (moveMatch != null) {
                                applyMove(moveMatch, controller.myPlayerIndex)
                                if (!controller.isBotMode) {
                                    val json = JSONObject()
                                        .put("from", moveMatch.from)
                                        .put("to", moveMatch.to)
                                        .put("player", controller.myPlayerIndex)
                                    if (moveMatch.captured != null) json.put("cap", moveMatch.captured)
                                    controller.sendMove(json)
                                }
                            } else if (ownerOf(board[idx]) == controller.myPlayerIndex && allMoves.any { it.from == idx }) {
                                selectedIdx = idx
                            } else {
                                selectedIdx = null
                            }
                        }
                    }
            ) {
                val cell = size.width / 8f
                for (r in 0..7) {
                    for (c in 0..7) {
                        val idx = r * 8 + c
                        val dark = (r + c) % 2 == 1
                        drawRect(
                            color = if (dark) Color(0xFF4A3122) else Color(0xFFEBDCCB),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell)
                        )
                        if (selectedIdx == idx) {
                            drawRect(BrushedBrass.copy(alpha = 0.45f), Offset(c * cell, r * cell), Size(cell, cell))
                        }
                        if (activeTargets.any { it.to == idx }) {
                            drawCircle(ForestEmerald.copy(alpha = 0.7f), cell * 0.16f, Offset(c * cell + cell / 2, r * cell + cell / 2))
                        }
                        val piece = board[idx]
                        if (piece != 0) {
                            val center = Offset(c * cell + cell / 2f, r * cell + cell / 2f)
                            val rad = cell * 0.36f
                            val isP0 = ownerOf(piece) == 0
                            drawCircle(Color.Black.copy(alpha = 0.25f), rad, Offset(center.x + 2f, center.y + 4f))
                            drawCircle(
                                brush = Brush.radialGradient(
                                    if (isP0) listOf(Color(0xFFFAF3E6), Color(0xFFCBBBA4))
                                    else listOf(Color(0xFFC74A36), Color(0xFF7B2216))
                                ),
                                radius = rad,
                                center = center
                            )
                            drawCircle(Color.Black.copy(alpha = 0.25f), rad * 0.7f, center, style = Stroke(2.5f))
                            if (piece == 2 || piece == 4) {
                                drawCircle(BrushedBrass, rad * 0.32f, center)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 4. CHESS (Shaxmat 8x8)
// ==========================================
@Composable
fun ChessGame(controller: GameSessionController) {
    // Piece codes: positive = White (P0), negative = Black (P1)
    // 1=Pawn, 2=Knight, 3=Bishop, 4=Rook, 5=Queen, 6=King
    fun initChess(): IntArray = intArrayOf(
        -4, -2, -3, -5, -6, -3, -2, -4,
        -1, -1, -1, -1, -1, -1, -1, -1,
        0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0,
        0, 0, 0, 0, 0, 0, 0, 0,
        1, 1, 1, 1, 1, 1, 1, 1,
        4, 2, 3, 5, 6, 3, 2, 4
    )

    var board by remember { mutableStateOf(initChess()) }
    var turn by remember { mutableIntStateOf(0) } // 0 = White, 1 = Black
    var selected by remember { mutableStateOf<Int?>(null) }
    var winner by remember { mutableStateOf<Int?>(null) }
    var isDraw by remember { mutableStateOf(false) }

    fun pieceOwner(p: Int) = if (p > 0) 0 else if (p < 0) 1 else -1

    fun rawMoves(b: IntArray, idx: Int): List<Int> {
        val p = b[idx]
        if (p == 0) return emptyList()
        val owner = pieceOwner(p)
        val r = idx / 8
        val c = idx % 8
        val res = mutableListOf<Int>()

        fun slide(dirs: List<Pair<Int, Int>>) {
            for ((dr, dc) in dirs) {
                var nr = r + dr
                var nc = c + dc
                while (nr in 0..7 && nc in 0..7) {
                    val ni = nr * 8 + nc
                    if (b[ni] == 0) {
                        res.add(ni)
                    } else {
                        if (pieceOwner(b[ni]) != owner) res.add(ni)
                        break
                    }
                    nr += dr; nc += dc
                }
            }
        }

        when (abs(p)) {
            1 -> {
                val dir = if (owner == 0) -1 else 1
                val startRow = if (owner == 0) 6 else 1
                val nr = r + dir
                if (nr in 0..7) {
                    if (b[nr * 8 + c] == 0) {
                        res.add(nr * 8 + c)
                        val nr2 = r + dir * 2
                        if (r == startRow && b[nr2 * 8 + c] == 0) res.add(nr2 * 8 + c)
                    }
                    for (dc in listOf(-1, 1)) {
                        val nc = c + dc
                        if (nc in 0..7 && pieceOwner(b[nr * 8 + nc]) == 1 - owner) {
                            res.add(nr * 8 + nc)
                        }
                    }
                }
            }
            2 -> {
                val jumps = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
                for ((dr, dc) in jumps) {
                    val nr = r + dr; val nc = c + dc
                    if (nr in 0..7 && nc in 0..7 && pieceOwner(b[nr * 8 + nc]) != owner) res.add(nr * 8 + nc)
                }
            }
            3 -> slide(listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1))
            4 -> slide(listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1))
            5 -> slide(listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1))
            6 -> {
                for (dr in -1..1) for (dc in -1..1) {
                    if (dr == 0 && dc == 0) continue
                    val nr = r + dr; val nc = c + dc
                    if (nr in 0..7 && nc in 0..7 && pieceOwner(b[nr * 8 + nc]) != owner) res.add(nr * 8 + nc)
                }
            }
        }
        return res
    }

    fun isInCheck(b: IntArray, player: Int): Boolean {
        val kingCode = if (player == 0) 6 else -6
        val kingIdx = b.indexOfFirst { it == kingCode }
        if (kingIdx < 0) return true
        for (i in 0 until 64) {
            if (pieceOwner(b[i]) == 1 - player && kingIdx in rawMoves(b, i)) return true
        }
        return false
    }

    fun legalMoves(b: IntArray, player: Int): List<Pair<Int, Int>> {
        val list = mutableListOf<Pair<Int, Int>>()
        for (i in 0 until 64) {
            if (pieceOwner(b[i]) != player) continue
            for (to in rawMoves(b, i)) {
                val copy = b.copyOf()
                copy[to] = copy[i]
                copy[i] = 0
                if (!isInCheck(copy, player)) list.add(i to to)
            }
        }
        return list
    }

    fun pieceValue(p: Int): Int = when (abs(p)) {
        1 -> 10; 2 -> 30; 3 -> 32; 4 -> 50; 5 -> 90; 6 -> 900; else -> 0
    }

    fun applyChessMove(from: Int, to: Int, player: Int) {
        val next = board.copyOf()
        var p = next[from]
        next[from] = 0
        if (p == 1 && to / 8 == 0) p = 5
        if (p == -1 && to / 8 == 7) p = -5
        next[to] = p
        board = next
        selected = null

        val opp = 1 - player
        val oppMoves = legalMoves(next, opp)
        if (oppMoves.isEmpty()) {
            if (isInCheck(next, opp)) {
                winner = player
                controller.onRoundFinished(player)
            } else {
                isDraw = true
                controller.onRoundFinished(null)
            }
        } else {
            turn = opp
        }
    }

    fun reset() {
        board = initChess()
        turn = 0
        selected = null
        winner = null
        isDraw = false
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            applyChessMove(json.getInt("from"), json.getInt("to"), json.getInt("player"))
        }
    }
    LaunchedEffect(controller) {
        controller.rematchSignals.collect { reset() }
    }

    LaunchedEffect(turn, board, winner, isDraw) {
        if (controller.isBotMode && turn == 1 && winner == null && !isDraw) {
            delay(450)
            val moves = legalMoves(board, 1)
            if (moves.isNotEmpty()) {
                val scored = moves.map { (f, t) ->
                    val copy = board.copyOf()
                    val capVal = pieceValue(copy[t])
                    copy[t] = copy[f]; copy[f] = 0
                    val checkBonus = if (isInCheck(copy, 0)) 8 else 0
                    val centerBonus = if ((t / 8) in 2..5 && (t % 8) in 2..5) 3 else 0
                    (f to t) to (capVal + checkBonus + centerBonus)
                }
                val maxS = scored.maxOf { it.second }
                val best = scored.filter { it.second == maxS }.random().first
                applyChessMove(best.first, best.second, 1)
            }
        }
    }

    fun symbolFor(p: Int): String = when (p) {
        1 -> "♙"; 2 -> "♘"; 3 -> "♗"; 4 -> "♖"; 5 -> "♕"; 6 -> "♔"
        -1 -> "♟"; -2 -> "♞"; -3 -> "♝"; -4 -> "♜"; -5 -> "♛"; -6 -> "♚"
        else -> ""
    }

    val allLegal = remember(board, turn) { legalMoves(board, turn) }
    val validTargets = remember(selected, allLegal) {
        selected?.let { s -> allLegal.filter { it.first == s }.map { it.second }.toSet() } ?: emptySet()
    }
    val inCheckNote = if (winner == null && isInCheck(board, turn)) "SHOH!" else ""

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TurnBanner(turn, controller.myPlayerIndex, winner, isDraw, controller.myName, controller.opponentName, inCheckNote)

        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(3.dp, EspressoWalnut, RoundedCornerShape(14.dp))
            ) {
                for (r in 0..7) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0..7) {
                            val idx = r * 8 + c
                            val dark = (r + c) % 2 == 1
                            val isSel = selected == idx
                            val isTarget = idx in validTargets
                            val bg = when {
                                isSel -> BrushedBrass.copy(alpha = 0.6f)
                                dark -> Color(0xFF7B5338)
                                else -> Color(0xFFF0DFC8)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .background(bg)
                                    .clickable {
                                        if (turn != controller.myPlayerIndex || winner != null || isDraw) return@clickable
                                        if (isTarget && selected != null) {
                                            val from = selected!!
                                            applyChessMove(from, idx, controller.myPlayerIndex)
                                            if (!controller.isBotMode) {
                                                controller.sendMove(
                                                    JSONObject().put("from", from).put("to", idx).put("player", controller.myPlayerIndex)
                                                )
                                            }
                                        } else if (pieceOwner(board[idx]) == controller.myPlayerIndex) {
                                            selected = idx
                                        } else {
                                            selected = null
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isTarget && board[idx] == 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(ForestEmerald.copy(alpha = 0.7f))
                                    )
                                } else if (isTarget) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp)
                                            .border(2.5.dp, TerracottaRed, RoundedCornerShape(6.dp))
                                    )
                                }
                                if (board[idx] != 0) {
                                    Text(
                                        text = symbolFor(board[idx]),
                                        fontSize = 26.sp,
                                        color = if (board[idx] > 0) Color(0xFFFFFBF2) else Color(0xFF1E140E)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 5. REVERSI / OTHELLO (8x8)
// ==========================================
@Composable
fun ReversiGame(controller: GameSessionController) {
    fun initReversi(): IntArray = IntArray(64) { -1 }.apply {
        this[3 * 8 + 3] = 1; this[3 * 8 + 4] = 0
        this[4 * 8 + 3] = 0; this[4 * 8 + 4] = 1
    }

    var board by remember { mutableStateOf(initReversi()) }
    var turn by remember { mutableIntStateOf(0) }
    var winner by remember { mutableStateOf<Int?>(null) }
    var isDraw by remember { mutableStateOf(false) }

    fun flipsForMove(b: IntArray, idx: Int, player: Int): List<Int> {
        if (b[idx] != -1) return emptyList()
        val r = idx / 8; val c = idx % 8
        val flipped = mutableListOf<Int>()
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val temp = mutableListOf<Int>()
            var nr = r + dr; var nc = c + dc
            while (nr in 0..7 && nc in 0..7 && b[nr * 8 + nc] == 1 - player) {
                temp.add(nr * 8 + nc)
                nr += dr; nc += dc
            }
            if (temp.isNotEmpty() && nr in 0..7 && nc in 0..7 && b[nr * 8 + nc] == player) {
                flipped.addAll(temp)
            }
        }
        return flipped
    }

    fun validMoves(b: IntArray, player: Int): List<Int> =
        (0 until 64).filter { flipsForMove(b, it, player).isNotEmpty() }

    fun applyReversi(idx: Int, player: Int) {
        val flips = flipsForMove(board, idx, player)
        if (flips.isEmpty()) return
        val next = board.copyOf()
        next[idx] = player
        flips.forEach { next[it] = player }
        board = next

        val oppMoves = validMoves(next, 1 - player)
        if (oppMoves.isNotEmpty()) {
            turn = 1 - player
        } else if (validMoves(next, player).isNotEmpty()) {
            turn = player
        } else {
            val c0 = next.count { it == 0 }
            val c1 = next.count { it == 1 }
            if (c0 == c1) {
                isDraw = true; controller.onRoundFinished(null)
            } else {
                val w = if (c0 > c1) 0 else 1
                winner = w; controller.onRoundFinished(w)
            }
        }
    }

    fun reset() {
        board = initReversi()
        turn = 0
        winner = null
        isDraw = false
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            applyReversi(json.getInt("idx"), json.getInt("player"))
        }
    }
    LaunchedEffect(controller) {
        controller.rematchSignals.collect { reset() }
    }

    LaunchedEffect(turn, board, winner, isDraw) {
        if (controller.isBotMode && turn == 1 && winner == null && !isDraw) {
            delay(420)
            val moves = validMoves(board, 1)
            if (moves.isNotEmpty()) {
                val corners = setOf(0, 7, 56, 63)
                val chosen = moves.firstOrNull { it in corners }
                    ?: moves.maxByOrNull { flipsForMove(board, it, 1).size }
                    ?: moves.random()
                applyReversi(chosen, 1)
            }
        }
    }

    val p0Count = board.count { it == 0 }
    val p1Count = board.count { it == 1 }
    val myValid = remember(board, turn) {
        if (turn == controller.myPlayerIndex) validMoves(board, controller.myPlayerIndex).toSet() else emptySet()
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TurnBanner(
            turn, controller.myPlayerIndex, winner, isDraw,
            controller.myName, controller.opponentName,
            "Qora $p0Count : Oq $p1Count"
        )

        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(3.dp, EspressoWalnut, RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_bg_emerald_felt),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(turn, board, winner, isDraw) {
                            detectTapGestures { offset ->
                                if (turn != controller.myPlayerIndex || winner != null || isDraw) return@detectTapGestures
                                val cell = size.width / 8f
                                val c = (offset.x / cell).toInt().coerceIn(0, 7)
                                val r = (offset.y / cell).toInt().coerceIn(0, 7)
                                val idx = r * 8 + c
                                if (idx in myValid) {
                                    applyReversi(idx, controller.myPlayerIndex)
                                    if (!controller.isBotMode) {
                                        controller.sendMove(
                                            JSONObject().put("idx", idx).put("player", controller.myPlayerIndex)
                                        )
                                    }
                                }
                            }
                        }
                ) {
                    val cell = size.width / 8f
                    for (i in 1..7) {
                        val p = cell * i
                        drawLine(Color.Black.copy(alpha = 0.35f), Offset(p, 0f), Offset(p, size.height), 2f)
                        drawLine(Color.Black.copy(alpha = 0.35f), Offset(0f, p), Offset(size.width, p), 2f)
                    }
                    for (idx in 0 until 64) {
                        val r = idx / 8; val c = idx % 8
                        val center = Offset(c * cell + cell / 2f, r * cell + cell / 2f)
                        val v = board[idx]
                        if (v == 0 || v == 1) {
                            val rad = cell * 0.37f
                            drawCircle(Color.Black.copy(alpha = 0.3f), rad, Offset(center.x + 2f, center.y + 3f))
                            drawCircle(
                                brush = Brush.radialGradient(
                                    if (v == 0) listOf(Color(0xFF423A36), Color(0xFF171210))
                                    else listOf(Color(0xFFFFFCF5), Color(0xFFD5C8B5))
                                ),
                                radius = rad,
                                center = center
                            )
                        } else if (idx in myValid) {
                            drawCircle(BrushedBrass.copy(alpha = 0.7f), cell * 0.12f, center)
                        }
                    }
                }
            }
        }
    }
}
