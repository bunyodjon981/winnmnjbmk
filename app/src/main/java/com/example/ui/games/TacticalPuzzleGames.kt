package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrushedBrass
import com.example.ui.theme.CobaltSlate
import com.example.ui.theme.EspressoWalnut
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// ==========================================
// 11. HEX (Olti Burchak 7x7)
// ==========================================
@Composable
fun HexGame(controller: GameSessionController) {
    val n = 7
    var board by remember { mutableStateOf(IntArray(n * n) { -1 }) }
    var turn by remember { mutableIntStateOf(0) }
    var winner by remember { mutableStateOf<Int?>(null) }

    fun neighbors(r: Int, c: Int): List<Pair<Int, Int>> = listOf(
        r - 1 to c, r - 1 to c + 1,
        r to c - 1, r to c + 1,
        r + 1 to c - 1, r + 1 to c
    ).filter { (nr, nc) -> nr in 0 until n && nc in 0 until n }

    fun hasPath(b: IntArray, player: Int): Boolean {
        val visited = BooleanArray(n * n)
        val queue = ArrayDeque<Pair<Int, Int>>()
        if (player == 0) {
            // Top to Bottom
            for (c in 0 until n) if (b[c] == 0) { queue.add(0 to c); visited[c] = true }
            while (queue.isNotEmpty()) {
                val (r, c) = queue.removeFirst()
                if (r == n - 1) return true
                for ((nr, nc) in neighbors(r, c)) {
                    val ni = nr * n + nc
                    if (!visited[ni] && b[ni] == 0) { visited[ni] = true; queue.add(nr to nc) }
                }
            }
        } else {
            // Left to Right
            for (r in 0 until n) if (b[r * n] == 1) { queue.add(r to 0); visited[r * n] = true }
            while (queue.isNotEmpty()) {
                val (r, c) = queue.removeFirst()
                if (c == n - 1) return true
                for ((nr, nc) in neighbors(r, c)) {
                    val ni = nr * n + nc
                    if (!visited[ni] && b[ni] == 1) { visited[ni] = true; queue.add(nr to nc) }
                }
            }
        }
        return false
    }

    fun applyHex(idx: Int, player: Int) {
        if (board[idx] != -1 || winner != null) return
        val next = board.copyOf()
        next[idx] = player
        board = next
        if (hasPath(next, player)) {
            winner = player
            controller.onRoundFinished(player)
        } else {
            turn = 1 - player
        }
    }

    fun reset() {
        board = IntArray(n * n) { -1 }
        turn = 0
        winner = null
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            applyHex(json.getInt("idx"), json.getInt("player"))
        }
    }
    LaunchedEffect(controller) {
        controller.rematchSignals.collect { reset() }
    }

    LaunchedEffect(turn, board, winner) {
        if (controller.isBotMode && turn == 1 && winner == null) {
            delay(380)
            val empty = board.indices.filter { board[it] == -1 }
            if (empty.isNotEmpty()) {
                val winCell = empty.firstOrNull { idx ->
                    val c = board.copyOf().also { it[idx] = 1 }
                    hasPath(c, 1)
                }
                val blockCell = empty.firstOrNull { idx ->
                    val c = board.copyOf().also { it[idx] = 0 }
                    hasPath(c, 0)
                }
                val chosen = winCell ?: blockCell ?: empty.minByOrNull { idx ->
                    val r = idx / n; val c = idx % n
                    kotlin.math.abs(r - n / 2) + kotlin.math.abs(c - n / 2)
                } ?: empty.random()
                applyHex(chosen, 1)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TurnBanner(
            turn, controller.myPlayerIndex, winner, false,
            controller.myName, controller.opponentName,
            "Qizil: ↑↓ | Koʻk: ←→"
        )

        val cellCenters = remember { mutableListOf<Pair<Int, Offset>>() }

        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.12f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFEDE3D4))
                    .border(2.dp, EspressoWalnut, RoundedCornerShape(18.dp))
                    .pointerInput(turn, board, winner) {
                        detectTapGestures { offset ->
                            if (turn != controller.myPlayerIndex || winner != null) return@detectTapGestures
                            val nearest = cellCenters.minByOrNull { (_, c) -> hypot(offset.x - c.x, offset.y - c.y) }
                            if (nearest != null && hypot(offset.x - nearest.second.x, offset.y - nearest.second.y) < 55f) {
                                val idx = nearest.first
                                if (board[idx] == -1) {
                                    applyHex(idx, controller.myPlayerIndex)
                                    if (!controller.isBotMode) {
                                        controller.sendMove(
                                            JSONObject().put("idx", idx).put("player", controller.myPlayerIndex)
                                        )
                                    }
                                }
                            }
                        }
                    }
            ) {
                cellCenters.clear()
                val hexR = size.width / (n * 2.75f)
                val hexW = sqrt(3f) * hexR
                val startX = size.width * 0.14f
                val startY = size.height * 0.18f

                // Border indicators
                drawLine(TerracottaRed, Offset(startX, startY - hexR * 1.15f), Offset(startX + (n - 1) * hexW, startY - hexR * 1.15f), 8f)
                drawLine(TerracottaRed, Offset(startX + (n - 1) * hexW * 0.5f, startY + (n - 1) * hexR * 1.5f + hexR * 1.15f), Offset(startX + (n - 1) * hexW * 1.5f, startY + (n - 1) * hexR * 1.5f + hexR * 1.15f), 8f)

                for (r in 0 until n) {
                    for (c in 0 until n) {
                        val cx = startX + c * hexW + r * (hexW * 0.5f)
                        val cy = startY + r * (hexR * 1.5f)
                        cellCenters.add((r * n + c) to Offset(cx, cy))
                        val v = board[r * n + c]
                        val fill = when (v) {
                            0 -> TerracottaRed
                            1 -> CobaltSlate
                            else -> Color(0xFFFCF8F2)
                        }
                        val path = Path()
                        for (i in 0 until 6) {
                            val a = (PI / 3.0 * i) - PI / 6.0
                            val px = cx + (hexR * 0.92f * cos(a)).toFloat()
                            val py = cy + (hexR * 0.92f * sin(a)).toFloat()
                            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        path.close()
                        drawPath(path, fill)
                        drawPath(path, EspressoWalnut.copy(alpha = 0.45f), style = Stroke(2f))
                    }
                }
            }
        }
    }
}

// ==========================================
// 12. DOMINO (Klassik Domino)
// ==========================================
data class DominoTile(val a: Int, val b: Int) {
    fun flipped() = DominoTile(b, a)
}

@Composable
fun DominoGame(controller: GameSessionController) {
    fun fullDeck(): List<DominoTile> = buildList {
        for (i in 0..6) for (j in i..6) add(DominoTile(i, j))
    }.shuffled()

    var myHand by remember { mutableStateOf<List<DominoTile>>(emptyList()) }
    var oppHand by remember { mutableStateOf<List<DominoTile>>(emptyList()) }
    var boneyard by remember { mutableStateOf<List<DominoTile>>(emptyList()) }
    var chain by remember { mutableStateOf<List<DominoTile>>(emptyList()) }
    var turn by remember { mutableIntStateOf(0) }
    var winner by remember { mutableStateOf<Int?>(null) }
    var isDraw by remember { mutableStateOf(false) }

    fun dealFresh() {
        val deck = fullDeck()
        val p0 = deck.subList(0, 7)
        val p1 = deck.subList(7, 14)
        val rest = deck.subList(14, deck.size)
        if (controller.myPlayerIndex == 0) {
            myHand = p0; oppHand = p1
        } else {
            myHand = p1; oppHand = p0
        }
        boneyard = rest
        chain = emptyList()
        turn = 0
        winner = null
        isDraw = false

        if (!controller.isBotMode && controller.isHost) {
            val arr = JSONArray().apply {
                deck.forEach { addTile -> put(JSONObject().put("a", addTile.a).put("b", addTile.b)) }
            }
            controller.sendMove(JSONObject().put("action", "deal").put("deck", arr))
        }
    }

    LaunchedEffect(Unit) {
        if (controller.isBotMode || controller.isHost) {
            dealFresh()
        }
    }

    fun applyPlay(tile: DominoTile, atEnd: Boolean, player: Int) {
        if (winner != null || isDraw) return
        val newChain = if (chain.isEmpty()) {
            listOf(tile)
        } else if (!atEnd) {
            val leftVal = chain.first().a
            val oriented = if (tile.b == leftVal) tile else tile.flipped()
            listOf(oriented) + chain
        } else {
            val rightVal = chain.last().b
            val oriented = if (tile.a == rightVal) tile else tile.flipped()
            chain + oriented
        }
        chain = newChain

        if (player == controller.myPlayerIndex) {
            myHand = myHand.toMutableList().apply {
                val idx = indexOfFirst { (it.a == tile.a && it.b == tile.b) || (it.a == tile.b && it.b == tile.a) }
                if (idx >= 0) removeAt(idx)
            }
            if (myHand.isEmpty()) {
                winner = player; controller.onRoundFinished(player); return
            }
        } else {
            oppHand = oppHand.toMutableList().apply {
                val idx = indexOfFirst { (it.a == tile.a && it.b == tile.b) || (it.a == tile.b && it.b == tile.a) }
                if (idx >= 0) removeAt(idx)
            }
            if (oppHand.isEmpty()) {
                winner = player; controller.onRoundFinished(player); return
            }
        }
        turn = 1 - player
    }

    fun drawOne(player: Int) {
        if (boneyard.isEmpty()) {
            turn = 1 - player
            return
        }
        val tile = boneyard.first()
        boneyard = boneyard.drop(1)
        if (player == controller.myPlayerIndex) myHand = myHand + tile
        else oppHand = oppHand + tile
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            when (json.optString("action")) {
                "deal" -> {
                    val arr = json.getJSONArray("deck")
                    val deck = (0 until arr.length()).map { i ->
                        val o = arr.getJSONObject(i)
                        DominoTile(o.getInt("a"), o.getInt("b"))
                    }
                    myHand = deck.subList(7, 14)
                    oppHand = deck.subList(0, 7)
                    boneyard = deck.subList(14, deck.size)
                    chain = emptyList()
                    turn = 0
                    winner = null
                    isDraw = false
                }
                "play" -> {
                    applyPlay(
                        DominoTile(json.getInt("a"), json.getInt("b")),
                        json.getBoolean("end"),
                        json.getInt("player")
                    )
                }
                "draw" -> drawOne(json.getInt("player"))
                "pass" -> turn = 1 - json.getInt("player")
            }
        }
    }

    LaunchedEffect(controller) {
        controller.rematchSignals.collect {
            if (controller.isBotMode || controller.isHost) dealFresh()
        }
    }

    // Bot AI
    LaunchedEffect(turn, oppHand, chain, boneyard, winner) {
        if (controller.isBotMode && turn == 1 && winner == null && !isDraw) {
            delay(500)
            if (chain.isEmpty() && oppHand.isNotEmpty()) {
                applyPlay(oppHand.first(), true, 1)
            } else {
                val left = chain.first().a
                val right = chain.last().b
                val matchLeft = oppHand.firstOrNull { it.a == left || it.b == left }
                val matchRight = oppHand.firstOrNull { it.a == right || it.b == right }
                when {
                    matchRight != null -> applyPlay(matchRight, true, 1)
                    matchLeft != null -> applyPlay(matchLeft, false, 1)
                    boneyard.isNotEmpty() -> drawOne(1)
                    else -> {
                        val myCan = myHand.any { it.a == left || it.b == left || it.a == right || it.b == right }
                        if (!myCan) {
                            val s0 = myHand.sumOf { it.a + it.b }
                            val s1 = oppHand.sumOf { it.a + it.b }
                            if (s0 < s1) { winner = 0; controller.onRoundFinished(0) }
                            else if (s1 < s0) { winner = 1; controller.onRoundFinished(1) }
                            else { isDraw = true; controller.onRoundFinished(null) }
                        } else {
                            turn = 0
                        }
                    }
                }
            }
        }
    }

    fun canPlayTile(t: DominoTile): Pair<Boolean, Boolean> {
        if (chain.isEmpty()) return true to true
        val l = chain.first().a
        val r = chain.last().b
        return (t.a == l || t.b == l) to (t.a == r || t.b == r)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TurnBanner(
            turn, controller.myPlayerIndex, winner, isDraw,
            controller.myName, controller.opponentName,
            "Raqibda: ${oppHand.size} ta | Zaxira: ${boneyard.size}"
        )

        // Felt table chain
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ForestEmerald,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(3.dp, EspressoWalnut, RoundedCornerShape(18.dp))
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(12.dp)) {
                if (chain.isEmpty()) {
                    Text(
                        text = "Birinchi domino toshini qoʻying",
                        color = WarmIvory.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        chain.forEach { t ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = WarmIvory,
                                shadowElevation = 3.dp,
                                modifier = Modifier.size(width = 62.dp, height = 34.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    Text("${t.a}", fontWeight = FontWeight.Bold, color = EspressoWalnut)
                                    Box(Modifier.width(1.5.dp).height(20.dp).background(EspressoWalnut.copy(alpha = 0.4f)))
                                    Text("${t.b}", fontWeight = FontWeight.Bold, color = TerracottaRed)
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (boneyard.isNotEmpty()) {
                FilledTonalButton(
                    enabled = turn == controller.myPlayerIndex && winner == null,
                    onClick = {
                        drawOne(controller.myPlayerIndex)
                        if (!controller.isBotMode) {
                            controller.sendMove(JSONObject().put("action", "draw").put("player", controller.myPlayerIndex))
                        }
                    }
                ) {
                    Text("Zaxiradan olish (${boneyard.size})")
                }
            } else {
                FilledTonalButton(
                    enabled = turn == controller.myPlayerIndex && winner == null,
                    onClick = {
                        turn = 1 - controller.myPlayerIndex
                        if (!controller.isBotMode) {
                            controller.sendMove(JSONObject().put("action", "pass").put("player", controller.myPlayerIndex))
                        }
                    }
                ) {
                    Text("Oʻtkazib yuborish")
                }
            }
        }

        // My Hand
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            myHand.forEach { tile ->
                val (canL, canR) = canPlayTile(tile)
                val playable = turn == controller.myPlayerIndex && winner == null && (canL || canR)
                Surface(
                    onClick = {
                        if (playable) {
                            val putEnd = canR
                            applyPlay(tile, putEnd, controller.myPlayerIndex)
                            if (!controller.isBotMode) {
                                controller.sendMove(
                                    JSONObject().put("action", "play")
                                        .put("a", tile.a)
                                        .put("b", tile.b)
                                        .put("end", putEnd)
                                        .put("player", controller.myPlayerIndex)
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (playable) WarmIvory else WarmIvory.copy(alpha = 0.5f),
                    shadowElevation = if (playable) 4.dp else 0.dp,
                    modifier = Modifier
                        .size(width = 50.dp, height = 76.dp)
                        .border(
                            width = if (playable) 2.dp else 1.dp,
                            color = if (playable) BrushedBrass else EspressoWalnut.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(10.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(4.dp),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("${tile.a}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = EspressoWalnut)
                        Box(Modifier.fillMaxWidth(0.7f).height(1.5.dp).background(EspressoWalnut.copy(alpha = 0.4f)))
                        Text("${tile.b}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TerracottaRed)
                    }
                }
            }
        }
    }
}

// ==========================================
// 13. MEMORY MATCH DUEL (Xotira Kartalari 4x5)
// ==========================================
@Composable
fun MemoryDuelGame(controller: GameSessionController) {
    val symbols = listOf("☀", "☾", "★", "⚓", "♛", "❖", "☘", "✿", "⚔", "⚑")
    fun freshDeck(): IntArray = ((0..9) + (0..9)).shuffled().toIntArray()

    var deck by remember { mutableStateOf(freshDeck()) }
    var matched by remember { mutableStateOf(BooleanArray(20)) }
    var flipped by remember { mutableStateOf<List<Int>>(emptyList()) }
    var scores by remember { mutableStateOf(intArrayOf(0, 0)) }
    var turn by remember { mutableIntStateOf(0) }
    var winner by remember { mutableStateOf<Int?>(null) }
    var isDraw by remember { mutableStateOf(false) }
    var isResolving by remember { mutableStateOf(false) }
    val botMemory = remember { mutableMapOf<Int, Int>() }

    fun syncDeckIfHost() {
        if (!controller.isBotMode && controller.isHost) {
            val arr = JSONArray().apply { deck.forEach { put(it) } }
            controller.sendMove(JSONObject().put("action", "deck").put("arr", arr))
        }
    }

    LaunchedEffect(Unit) { syncDeckIfHost() }

    suspend fun resolvePair(first: Int, second: Int, player: Int) {
        isResolving = true
        delay(650)
        if (deck[first] == deck[second]) {
            val nextM = matched.copyOf()
            nextM[first] = true; nextM[second] = true
            matched = nextM
            val nextS = scores.copyOf()
            nextS[player]++
            scores = nextS
            flipped = emptyList()
            if (nextM.all { it }) {
                when {
                    nextS[0] > nextS[1] -> { winner = 0; controller.onRoundFinished(0) }
                    nextS[1] > nextS[0] -> { winner = 1; controller.onRoundFinished(1) }
                    else -> { isDraw = true; controller.onRoundFinished(null) }
                }
            }
        } else {
            flipped = emptyList()
            turn = 1 - player
        }
        isResolving = false
    }

    var pendingPair by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    LaunchedEffect(pendingPair) {
        val pair = pendingPair ?: return@LaunchedEffect
        resolvePair(pair.first, pair.second, pair.third)
        pendingPair = null
    }

    fun flipCard(idx: Int, player: Int) {
        if (isResolving || matched[idx] || idx in flipped || winner != null || isDraw) return
        botMemory[idx] = deck[idx]
        val nextF = flipped + idx
        flipped = nextF
        if (nextF.size == 2) {
            pendingPair = Triple(nextF[0], nextF[1], player)
        }
    }

    fun reset() {
        deck = freshDeck()
        matched = BooleanArray(20)
        flipped = emptyList()
        scores = intArrayOf(0, 0)
        turn = 0
        winner = null
        isDraw = false
        botMemory.clear()
        syncDeckIfHost()
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            when (json.optString("action")) {
                "deck" -> {
                    val arr = json.getJSONArray("arr")
                    deck = IntArray(20) { arr.getInt(it) }
                    matched = BooleanArray(20)
                    flipped = emptyList()
                    scores = intArrayOf(0, 0)
                    turn = 0
                    winner = null
                    isDraw = false
                }
                "flip" -> flipCard(json.getInt("idx"), json.getInt("player"))
            }
        }
    }
    LaunchedEffect(controller) {
        controller.rematchSignals.collect { reset() }
    }

    LaunchedEffect(turn, isResolving, matched, winner, isDraw) {
        if (controller.isBotMode && turn == 1 && !isResolving && flipped.isEmpty() && winner == null && !isDraw) {
            delay(450)
            val avail = (0 until 20).filter { !matched[it] }
            if (avail.size >= 2) {
                // Check known pair in memory
                val knownBySym = avail.filter { botMemory.containsKey(it) }.groupBy { botMemory[it]!! }
                val knownPair = knownBySym.values.firstOrNull { it.size >= 2 }
                val c1 = knownPair?.get(0) ?: avail.random()
                flipCard(c1, 1)
                delay(420)
                val sym = deck[c1]
                val partner = knownPair?.get(1)
                    ?: avail.firstOrNull { it != c1 && botMemory[it] == sym }
                    ?: avail.filter { it != c1 }.random()
                flipCard(partner, 1)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TurnBanner(
            turn, controller.myPlayerIndex, winner, isDraw,
            controller.myName, controller.opponentName,
            "${scores[0]} : ${scores[1]}"
        )

        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (r in 0 until 5) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (c in 0 until 4) {
                        val idx = r * 4 + c
                        val isShown = matched[idx] || idx in flipped
                        val canTap = turn == controller.myPlayerIndex && !isResolving && !isShown && winner == null
                        Surface(
                            onClick = {
                                if (canTap) {
                                    flipCard(idx, controller.myPlayerIndex)
                                    if (!controller.isBotMode) {
                                        controller.sendMove(
                                            JSONObject().put("action", "flip")
                                                .put("idx", idx)
                                                .put("player", controller.myPlayerIndex)
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                matched[idx] -> ForestEmerald.copy(alpha = 0.18f)
                                isShown -> WarmIvory
                                else -> Color(0xFF8C2D20)
                            },
                            shadowElevation = if (matched[idx]) 0.dp else 3.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .border(
                                    1.5.dp,
                                    if (matched[idx]) ForestEmerald else EspressoWalnut.copy(alpha = 0.4f),
                                    RoundedCornerShape(14.dp)
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isShown) {
                                    Text(
                                        text = symbols[deck[idx]],
                                        fontSize = 28.sp,
                                        color = EspressoWalnut
                                    )
                                } else {
                                    Text(
                                        text = "❖",
                                        fontSize = 20.sp,
                                        color = BrushedBrass.copy(alpha = 0.65f)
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
// 14. MINESWEEPER DUEL (Minalar Maydoni 8x8)
// ==========================================
@Composable
fun MinesweeperDuelGame(controller: GameSessionController) {
    val n = 8
    val mineCount = 12
    fun genMines(): BooleanArray {
        val m = BooleanArray(n * n)
        (0 until n * n).shuffled().take(mineCount).forEach { m[it] = true }
        return m
    }

    var mines by remember { mutableStateOf(genMines()) }
    var revealed by remember { mutableStateOf(BooleanArray(n * n)) }
    var flaggedBy by remember { mutableStateOf(IntArray(n * n) { -1 }) }
    var scores by remember { mutableStateOf(intArrayOf(0, 0)) }
    var turn by remember { mutableIntStateOf(0) }
    var flagMode by remember { mutableStateOf(false) }
    var winner by remember { mutableStateOf<Int?>(null) }
    var isDraw by remember { mutableStateOf(false) }

    fun adjCount(m: BooleanArray, idx: Int): Int {
        val r = idx / n; val c = idx % n
        var cnt = 0
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val nr = r + dr; val nc = c + dc
            if (nr in 0 until n && nc in 0 until n && m[nr * n + nc]) cnt++
        }
        return cnt
    }

    fun syncMinesIfHost() {
        if (!controller.isBotMode && controller.isHost) {
            val arr = JSONArray().apply { mines.forEach { put(if (it) 1 else 0) } }
            controller.sendMove(JSONObject().put("action", "mines").put("arr", arr))
        }
    }
    LaunchedEffect(Unit) { syncMinesIfHost() }

    fun checkFinish(rev: BooleanArray, flg: IntArray, sc: IntArray) {
        val remainingSafe = (0 until n * n).count { !mines[it] && !rev[it] }
        val flaggedMines = (0 until n * n).count { mines[it] && flg[it] != -1 }
        if (remainingSafe == 0 || flaggedMines == mineCount) {
            when {
                sc[0] > sc[1] -> { winner = 0; controller.onRoundFinished(0) }
                sc[1] > sc[0] -> { winner = 1; controller.onRoundFinished(1) }
                else -> { isDraw = true; controller.onRoundFinished(null) }
            }
        }
    }

    fun applyCellAction(idx: Int, isFlag: Boolean, player: Int) {
        if (winner != null || isDraw || revealed[idx] || flaggedBy[idx] != -1) return
        val nextRev = revealed.copyOf()
        val nextFlg = flaggedBy.copyOf()
        val nextSc = scores.copyOf()

        if (isFlag) {
            if (mines[idx]) {
                nextFlg[idx] = player
                nextSc[player] += 2
            } else {
                nextRev[idx] = true
                nextSc[player] = (nextSc[player] - 1).coerceAtLeast(0)
            }
        } else {
            if (mines[idx]) {
                nextFlg[idx] = 2 // detonated
                nextSc[player] = (nextSc[player] - 3).coerceAtLeast(0)
            } else {
                // Flood fill
                val q = ArrayDeque<Int>()
                q.add(idx)
                while (q.isNotEmpty()) {
                    val cur = q.removeFirst()
                    if (nextRev[cur] || mines[cur]) continue
                    nextRev[cur] = true
                    nextSc[player]++
                    if (adjCount(mines, cur) == 0) {
                        val r = cur / n; val c = cur % n
                        for (dr in -1..1) for (dc in -1..1) {
                            val nr = r + dr; val nc = c + dc
                            if (nr in 0 until n && nc in 0 until n) q.add(nr * n + nc)
                        }
                    }
                }
            }
        }
        revealed = nextRev
        flaggedBy = nextFlg
        scores = nextSc
        checkFinish(nextRev, nextFlg, nextSc)
        if (winner == null && !isDraw) turn = 1 - player
    }

    fun reset() {
        mines = genMines()
        revealed = BooleanArray(n * n)
        flaggedBy = IntArray(n * n) { -1 }
        scores = intArrayOf(0, 0)
        turn = 0
        winner = null
        isDraw = false
        syncMinesIfHost()
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            when (json.optString("action")) {
                "mines" -> {
                    val arr = json.getJSONArray("arr")
                    mines = BooleanArray(n * n) { arr.getInt(it) == 1 }
                    revealed = BooleanArray(n * n)
                    flaggedBy = IntArray(n * n) { -1 }
                    scores = intArrayOf(0, 0)
                    turn = 0; winner = null; isDraw = false
                }
                "act" -> applyCellAction(json.getInt("idx"), json.getBoolean("flag"), json.getInt("player"))
            }
        }
    }
    LaunchedEffect(controller) {
        controller.rematchSignals.collect { reset() }
    }

    LaunchedEffect(turn, revealed, flaggedBy, winner, isDraw) {
        if (controller.isBotMode && turn == 1 && winner == null && !isDraw) {
            delay(460)
            val closed = (0 until n * n).filter { !revealed[it] && flaggedBy[it] == -1 }
            if (closed.isNotEmpty()) {
                val safeGuess = closed.firstOrNull { !mines[it] && Random.nextFloat() < 0.7f } ?: closed.random()
                val shouldFlag = mines[safeGuess]
                applyCellAction(safeGuess, shouldFlag, 1)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TurnBanner(
            turn, controller.myPlayerIndex, winner, isDraw,
            controller.myName, controller.opponentName,
            "${scores[0]} : ${scores[1]}"
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = !flagMode,
                onClick = { flagMode = false },
                label = { Text("Katak ochish (+1)") }
            )
            FilterChip(
                selected = flagMode,
                onClick = { flagMode = true },
                label = { Text("Bayroq qoʻyish (+2)") }
            )
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(2.dp, EspressoWalnut, RoundedCornerShape(14.dp))
                    .background(Color(0xFF3E464D))
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                for (r in 0 until n) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (c in 0 until n) {
                            val idx = r * n + c
                            val isRev = revealed[idx]
                            val flg = flaggedBy[idx]
                            val adj = adjCount(mines, idx)
                            val bg = when {
                                flg == 2 -> TerracottaRed
                                flg != -1 -> BrushedBrass
                                isRev -> Color(0xFFE7DFD3)
                                else -> Color(0xFF5D6770)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(bg)
                                    .clickable {
                                        if (turn == controller.myPlayerIndex && winner == null && !isDraw) {
                                            applyCellAction(idx, flagMode, controller.myPlayerIndex)
                                            if (!controller.isBotMode) {
                                                controller.sendMove(
                                                    JSONObject().put("action", "act")
                                                        .put("idx", idx)
                                                        .put("flag", flagMode)
                                                        .put("player", controller.myPlayerIndex)
                                                )
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    flg == 2 -> Text("✸", color = WarmIvory, fontWeight = FontWeight.Bold)
                                    flg != -1 -> Text("⚑", color = EspressoWalnut, fontWeight = FontWeight.Bold)
                                    isRev && adj > 0 -> Text(
                                        "$adj",
                                        fontWeight = FontWeight.Bold,
                                        color = if (adj >= 3) TerracottaRed else CobaltSlate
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
// 15. DICE DUEL (Zarlar Jangi - 100 ball)
// ==========================================
@Composable
fun DiceDuelGame(controller: GameSessionController) {
    val targetScore = 100
    var totals by remember { mutableStateOf(intArrayOf(0, 0)) }
    var turnPot by remember { mutableIntStateOf(0) }
    var lastRoll by remember { mutableIntStateOf(6) }
    var turn by remember { mutableIntStateOf(0) }
    var winner by remember { mutableStateOf<Int?>(null) }
    var note by remember { mutableStateOf("Zar tashlang yoki ballni saqlang") }

    fun applyRoll(value: Int, player: Int) {
        if (winner != null) return
        lastRoll = value
        if (value == 1) {
            turnPot = 0
            note = "1 tushdi! Navbat oʻtdi."
            turn = 1 - player
        } else {
            turnPot += value
            note = "$value tushdi! Joriy bank: $turnPot"
        }
    }

    fun applyBank(player: Int) {
        if (winner != null || turnPot == 0) return
        val next = totals.copyOf()
        next[player] += turnPot
        totals = next
        turnPot = 0
        if (next[player] >= targetScore) {
            winner = player
            controller.onRoundFinished(player)
        } else {
            note = "Ballar saqlandi!"
            turn = 1 - player
        }
    }

    fun reset() {
        totals = intArrayOf(0, 0)
        turnPot = 0
        lastRoll = 6
        turn = 0
        winner = null
        note = "Zar tashlang yoki ballni saqlang"
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            when (json.optString("action")) {
                "roll" -> applyRoll(json.getInt("val"), json.getInt("player"))
                "bank" -> applyBank(json.getInt("player"))
            }
        }
    }
    LaunchedEffect(controller) {
        controller.rematchSignals.collect { reset() }
    }

    LaunchedEffect(turn, turnPot, winner) {
        if (controller.isBotMode && turn == 1 && winner == null) {
            delay(550)
            if (turnPot >= 18 || totals[1] + turnPot >= targetScore) {
                applyBank(1)
            } else {
                val r = Random.nextInt(1, 7)
                applyRoll(r, 1)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TurnBanner(
            turn, controller.myPlayerIndex, winner, false,
            controller.myName, controller.opponentName,
            "Maqsad: $targetScore"
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(controller.myName, style = MaterialTheme.typography.labelLarge)
                    Text("${totals[controller.myPlayerIndex]}", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(controller.opponentName, style = MaterialTheme.typography.labelLarge)
                    Text("${totals[1 - controller.myPlayerIndex]}", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Leather dice tray
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ForestEmerald,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(4.dp, EspressoWalnut, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Canvas(modifier = Modifier.size(120.dp)) {
                    val s = size.minDimension
                    drawRoundRect(Color.Black.copy(alpha = 0.25f), Offset(6f, 10f), Size(s, s), CornerRadius(24f, 24f))
                    drawRoundRect(WarmIvory, Offset.Zero, Size(s, s), CornerRadius(24f, 24f))
                    val p = listOf(0.25f, 0.5f, 0.75f)
                    val pips = when (lastRoll) {
                        1 -> listOf(p[1] to p[1])
                        2 -> listOf(p[0] to p[0], p[2] to p[2])
                        3 -> listOf(p[0] to p[0], p[1] to p[1], p[2] to p[2])
                        4 -> listOf(p[0] to p[0], p[2] to p[0], p[0] to p[2], p[2] to p[2])
                        5 -> listOf(p[0] to p[0], p[2] to p[0], p[1] to p[1], p[0] to p[2], p[2] to p[2])
                        else -> listOf(p[0] to p[0], p[2] to p[0], p[0] to p[1], p[2] to p[1], p[0] to p[2], p[2] to p[2])
                    }
                    pips.forEach { (px, py) ->
                        drawCircle(
                            color = if (lastRoll == 1) TerracottaRed else EspressoWalnut,
                            radius = s * 0.085f,
                            center = Offset(s * px, s * py)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Joriy bank: $turnPot",
                    color = WarmIvory,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = note,
                    color = WarmIvory.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                enabled = turn == controller.myPlayerIndex && winner == null,
                onClick = {
                    val v = Random.nextInt(1, 7)
                    applyRoll(v, controller.myPlayerIndex)
                    if (!controller.isBotMode) {
                        controller.sendMove(
                            JSONObject().put("action", "roll").put("val", v).put("player", controller.myPlayerIndex)
                        )
                    }
                },
                modifier = Modifier.weight(1f).height(54.dp)
            ) {
                Text("Zar tashlash", fontWeight = FontWeight.Bold)
            }
            Button(
                enabled = turn == controller.myPlayerIndex && turnPot > 0 && winner == null,
                colors = ButtonDefaults.buttonColors(containerColor = BrushedBrass),
                onClick = {
                    applyBank(controller.myPlayerIndex)
                    if (!controller.isBotMode) {
                        controller.sendMove(
                            JSONObject().put("action", "bank").put("player", controller.myPlayerIndex)
                        )
                    }
                },
                modifier = Modifier.weight(1f).height(54.dp)
            ) {
                Text("Saqlash (+$turnPot)", fontWeight = FontWeight.Bold)
            }
        }
    }
}
