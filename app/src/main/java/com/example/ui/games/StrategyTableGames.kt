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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BrushedBrass
import com.example.ui.theme.CobaltSlate
import com.example.ui.theme.EspressoWalnut
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.random.Random

// ==========================================
// 6. BATTLESHIP (Dengiz Jangi 8x8)
// ==========================================
@Composable
fun BattleshipGame(controller: GameSessionController) {
    val n = 8
    val shipSizes = listOf(4, 3, 3, 2, 2)

    fun randomFleet(): IntArray {
        val grid = IntArray(n * n)
        for (sz in shipSizes) {
            var placed = false
            var tries = 0
            while (!placed && tries < 200) {
                tries++
                val horiz = Random.nextBoolean()
                val r = Random.nextInt(if (horiz) n else n - sz + 1)
                val c = Random.nextInt(if (horiz) n - sz + 1 else n)
                val cells = (0 until sz).map { k ->
                    if (horiz) r * n + (c + k) else (r + k) * n + c
                }
                if (cells.all { grid[it] == 0 }) {
                    cells.forEach { grid[it] = 1 }
                    placed = true
                }
            }
        }
        return grid
    }

    var myFleet by remember { mutableStateOf(randomFleet()) }
    var oppFleet by remember { mutableStateOf(if (controller.isBotMode) randomFleet() else IntArray(n * n)) }
    // Shots: 0=unknown, 1=miss, 2=hit
    var myShots by remember { mutableStateOf(IntArray(n * n)) }
    var oppShots by remember { mutableStateOf(IntArray(n * n)) }

    var myReady by remember { mutableStateOf(false) }
    var oppReady by remember { mutableStateOf(controller.isBotMode) }
    var turn by remember { mutableIntStateOf(0) }
    var winner by remember { mutableStateOf<Int?>(null) }

    val totalShipCells = shipSizes.sum()

    fun reset() {
        myFleet = randomFleet()
        oppFleet = if (controller.isBotMode) randomFleet() else IntArray(n * n)
        myShots = IntArray(n * n)
        oppShots = IntArray(n * n)
        myReady = false
        oppReady = controller.isBotMode
        turn = 0
        winner = null
    }

    fun handleIncomingShot(idx: Int, fromPlayer: Int) {
        if (fromPlayer == controller.myPlayerIndex) return
        val next = oppShots.copyOf()
        val isHit = myFleet[idx] == 1
        next[idx] = if (isHit) 2 else 1
        oppShots = next
        if (next.count { it == 2 } >= myFleet.count { it == 1 }) {
            winner = fromPlayer
            controller.onRoundFinished(fromPlayer)
        } else if (!isHit) {
            turn = controller.myPlayerIndex
        }
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            when (json.optString("action")) {
                "ready" -> {
                    val arr = json.getJSONArray("fleet")
                    oppFleet = IntArray(n * n) { arr.getInt(it) }
                    oppReady = true
                }
                "shot" -> {
                    val idx = json.getInt("idx")
                    val shooter = json.getInt("player")
                    handleIncomingShot(idx, shooter)
                }
            }
        }
    }
    LaunchedEffect(controller) {
        controller.rematchSignals.collect { reset() }
    }

    // Bot shots
    LaunchedEffect(turn, myReady, oppReady, winner, oppShots) {
        if (controller.isBotMode && myReady && oppReady && turn == 1 && winner == null) {
            delay(500)
            val unknown = (0 until n * n).filter { oppShots[it] == 0 }
            if (unknown.isNotEmpty()) {
                // Hunt neighbors of existing hits
                val hits = (0 until n * n).filter { oppShots[it] == 2 }
                val neighborTarget = hits.flatMap { h ->
                    val r = h / n; val c = h % n
                    listOfNotNull(
                        if (r > 0) (r - 1) * n + c else null,
                        if (r < n - 1) (r + 1) * n + c else null,
                        if (c > 0) r * n + (c - 1) else null,
                        if (c < n - 1) r * n + (c + 1) else null
                    )
                }.firstOrNull { oppShots[it] == 0 }

                val target = neighborTarget ?: unknown.random()
                val next = oppShots.copyOf()
                val hit = myFleet[target] == 1
                next[target] = if (hit) 2 else 1
                oppShots = next
                if (next.count { it == 2 } >= myFleet.count { it == 1 }) {
                    winner = 1
                    controller.onRoundFinished(1)
                } else if (!hit) {
                    turn = 0
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!myReady || !oppReady) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (!myReady) "Kemalaringiz joylashuvini tasdiqlang" else "Raqib kemalarini joylashtirmoqda...",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (!myReady) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(onClick = { myFleet = randomFleet() }) {
                                Text("Qayta joylash")
                            }
                            Button(onClick = {
                                myReady = true
                                if (!controller.isBotMode) {
                                    val arr = JSONArray().apply { myFleet.forEach { put(it) } }
                                    controller.sendMove(JSONObject().put("action", "ready").put("fleet", arr))
                                }
                            }) {
                                Text("Tayyor!")
                            }
                        }
                    }
                }
            }
        } else {
            TurnBanner(
                turn, controller.myPlayerIndex, winner, false,
                controller.myName, controller.opponentName,
                "Tegdi: ${myShots.count { it == 2 }}/$totalShipCells"
            )
        }

        Text(
            text = "Raqib radari (Nishon oling)",
            style = MaterialTheme.typography.labelLarge,
            color = CobaltSlate
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1F384D))
                .border(2.dp, EspressoWalnut, RoundedCornerShape(14.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(myReady, oppReady, turn, winner, myShots) {
                        detectTapGestures { offset ->
                            if (!myReady || !oppReady || turn != controller.myPlayerIndex || winner != null) return@detectTapGestures
                            val cell = size.width / n
                            val c = (offset.x / cell).toInt().coerceIn(0, n - 1)
                            val r = (offset.y / cell).toInt().coerceIn(0, n - 1)
                            val idx = r * n + c
                            if (myShots[idx] != 0) return@detectTapGestures
                            val next = myShots.copyOf()
                            val hit = oppFleet[idx] == 1
                            next[idx] = if (hit) 2 else 1
                            myShots = next
                            if (!controller.isBotMode) {
                                controller.sendMove(
                                    JSONObject().put("action", "shot")
                                        .put("idx", idx)
                                        .put("player", controller.myPlayerIndex)
                                )
                            }
                            if (next.count { it == 2 } >= oppFleet.count { it == 1 }.coerceAtLeast(1)) {
                                winner = controller.myPlayerIndex
                                controller.onRoundFinished(controller.myPlayerIndex)
                            } else if (!hit) {
                                turn = 1 - controller.myPlayerIndex
                            }
                        }
                    }
            ) {
                val cell = size.width / n
                for (i in 1 until n) {
                    val p = cell * i
                    drawLine(WarmIvory.copy(alpha = 0.2f), Offset(p, 0f), Offset(p, size.height), 1.5f)
                    drawLine(WarmIvory.copy(alpha = 0.2f), Offset(0f, p), Offset(size.width, p), 1.5f)
                }
                for (idx in 0 until n * n) {
                    val r = idx / n; val c = idx % n
                    val center = Offset(c * cell + cell / 2f, r * cell + cell / 2f)
                    when (myShots[idx]) {
                        1 -> drawCircle(WarmIvory.copy(alpha = 0.55f), cell * 0.14f, center)
                        2 -> {
                            drawCircle(TerracottaRed, cell * 0.32f, center)
                            drawLine(WarmIvory, Offset(center.x - cell * 0.15f, center.y - cell * 0.15f), Offset(center.x + cell * 0.15f, center.y + cell * 0.15f), 4f)
                            drawLine(WarmIvory, Offset(center.x + cell * 0.15f, center.y - cell * 0.15f), Offset(center.x - cell * 0.15f, center.y + cell * 0.15f), 4f)
                        }
                    }
                }
            }
        }

        Text(
            text = "Sizning flotingiz",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .height(124.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF284760))
                .border(1.5.dp, EspressoWalnut, RoundedCornerShape(10.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cell = size.width / n
                for (idx in 0 until n * n) {
                    val r = idx / n; val c = idx % n
                    val tl = Offset(c * cell + 2f, r * cell + 2f)
                    val sz = Size(cell - 4f, cell - 4f)
                    if (myFleet[idx] == 1) {
                        drawRect(Color(0xFFD5C8B5), tl, sz)
                    }
                    val shot = oppShots[idx]
                    val center = Offset(c * cell + cell / 2f, r * cell + cell / 2f)
                    if (shot == 1) drawCircle(WarmIvory.copy(alpha = 0.5f), cell * 0.15f, center)
                    if (shot == 2) drawCircle(TerracottaRed, cell * 0.32f, center)
                }
            }
        }
    }
}

// ==========================================
// 7. DOTS AND BOXES (Nuqtalar va Chiziqlar)
// ==========================================
@Composable
fun DotsAndBoxesGame(controller: GameSessionController) {
    val dots = 5 // 4x4 boxes
    val boxN = dots - 1
    var hEdges by remember { mutableStateOf(BooleanArray(dots * boxN)) } // row 0..4, col 0..3
    var vEdges by remember { mutableStateOf(BooleanArray(boxN * dots)) } // row 0..3, col 0..4
    var boxes by remember { mutableStateOf(IntArray(boxN * boxN) { -1 }) }
    var turn by remember { mutableIntStateOf(0) }
    var winner by remember { mutableStateOf<Int?>(null) }
    var isDraw by remember { mutableStateOf(false) }

    fun boxCompleted(he: BooleanArray, ve: BooleanArray, br: Int, bc: Int): Boolean {
        val top = he[br * boxN + bc]
        val bot = he[(br + 1) * boxN + bc]
        val left = ve[br * dots + bc]
        val right = ve[br * dots + (bc + 1)]
        return top && bot && left && right
    }

    fun applyEdge(isHoriz: Boolean, idx: Int, player: Int) {
        if (winner != null || isDraw) return
        val nextH = hEdges.copyOf()
        val nextV = vEdges.copyOf()
        if (isHoriz) {
            if (nextH[idx]) return
            nextH[idx] = true
        } else {
            if (nextV[idx]) return
            nextV[idx] = true
        }
        val nextBoxes = boxes.copyOf()
        var scored = 0
        for (br in 0 until boxN) {
            for (bc in 0 until boxN) {
                if (nextBoxes[br * boxN + bc] == -1 && boxCompleted(nextH, nextV, br, bc)) {
                    nextBoxes[br * boxN + bc] = player
                    scored++
                }
            }
        }
        hEdges = nextH
        vEdges = nextV
        boxes = nextBoxes

        if (nextBoxes.none { it == -1 }) {
            val s0 = nextBoxes.count { it == 0 }
            val s1 = nextBoxes.count { it == 1 }
            if (s0 == s1) {
                isDraw = true; controller.onRoundFinished(null)
            } else {
                val w = if (s0 > s1) 0 else 1
                winner = w; controller.onRoundFinished(w)
            }
        } else if (scored == 0) {
            turn = 1 - player
        }
    }

    fun reset() {
        hEdges = BooleanArray(dots * boxN)
        vEdges = BooleanArray(boxN * dots)
        boxes = IntArray(boxN * boxN) { -1 }
        turn = 0
        winner = null
        isDraw = false
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            applyEdge(json.getBoolean("h"), json.getInt("idx"), json.getInt("player"))
        }
    }
    LaunchedEffect(controller) {
        controller.rematchSignals.collect { reset() }
    }

    LaunchedEffect(turn, hEdges, vEdges, winner, isDraw) {
        if (controller.isBotMode && turn == 1 && winner == null && !isDraw) {
            delay(360)
            val allEdges = buildList {
                for (i in hEdges.indices) if (!hEdges[i]) add(true to i)
                for (i in vEdges.indices) if (!vEdges[i]) add(false to i)
            }
            if (allEdges.isNotEmpty()) {
                val scoringEdge = allEdges.firstOrNull { (isH, idx) ->
                    val th = hEdges.copyOf().also { if (isH) it[idx] = true }
                    val tv = vEdges.copyOf().also { if (!isH) it[idx] = true }
                    (0 until boxN).any { r ->
                        (0 until boxN).any { c -> boxes[r * boxN + c] == -1 && boxCompleted(th, tv, r, c) }
                    }
                }
                val chosen = scoringEdge ?: allEdges.random()
                applyEdge(chosen.first, chosen.second, 1)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TurnBanner(
            turn, controller.myPlayerIndex, winner, isDraw,
            controller.myName, controller.opponentName,
            "${boxes.count { it == 0 }} : ${boxes.count { it == 1 }}"
        )

        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFF7F1E5),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .border(2.dp, EspressoWalnut.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                        .pointerInput(turn, hEdges, vEdges, winner, isDraw) {
                            detectTapGestures { offset ->
                                if (turn != controller.myPlayerIndex || winner != null || isDraw) return@detectTapGestures
                                val step = size.width / boxN.toFloat()
                                var bestDist = Float.MAX_VALUE
                                var bestIsH = true
                                var bestIdx = -1

                                for (r in 0 until dots) {
                                    for (c in 0 until boxN) {
                                        val idx = r * boxN + c
                                        if (!hEdges[idx]) {
                                            val mx = (c + 0.5f) * step
                                            val my = r * step
                                            val d = abs(offset.x - mx) + abs(offset.y - my)
                                            if (d < bestDist && abs(offset.x - mx) < step * 0.55f) {
                                                bestDist = d; bestIsH = true; bestIdx = idx
                                            }
                                        }
                                    }
                                }
                                for (r in 0 until boxN) {
                                    for (c in 0 until dots) {
                                        val idx = r * dots + c
                                        if (!vEdges[idx]) {
                                            val mx = c * step
                                            val my = (r + 0.5f) * step
                                            val d = abs(offset.x - mx) + abs(offset.y - my)
                                            if (d < bestDist && abs(offset.y - my) < step * 0.55f) {
                                                bestDist = d; bestIsH = false; bestIdx = idx
                                            }
                                        }
                                    }
                                }
                                if (bestIdx >= 0 && bestDist < step * 0.65f) {
                                    applyEdge(bestIsH, bestIdx, controller.myPlayerIndex)
                                    if (!controller.isBotMode) {
                                        controller.sendMove(
                                            JSONObject().put("h", bestIsH).put("idx", bestIdx).put("player", controller.myPlayerIndex)
                                        )
                                    }
                                }
                            }
                        }
                ) {
                    val step = size.width / boxN
                    for (r in 0 until boxN) {
                        for (c in 0 until boxN) {
                            val owner = boxes[r * boxN + c]
                            if (owner != -1) {
                                drawRect(
                                    color = if (owner == 0) TerracottaRed.copy(alpha = 0.28f) else CobaltSlate.copy(alpha = 0.28f),
                                    topLeft = Offset(c * step + 6f, r * step + 6f),
                                    size = Size(step - 12f, step - 12f)
                                )
                            }
                        }
                    }
                    // Edges
                    for (r in 0 until dots) {
                        for (c in 0 until boxN) {
                            val drawn = hEdges[r * boxN + c]
                            drawLine(
                                color = if (drawn) EspressoWalnut else Color(0xFFD7CBBB),
                                start = Offset(c * step, r * step),
                                end = Offset((c + 1) * step, r * step),
                                strokeWidth = if (drawn) 10f else 4f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    for (r in 0 until boxN) {
                        for (c in 0 until dots) {
                            val drawn = vEdges[r * dots + c]
                            drawLine(
                                color = if (drawn) EspressoWalnut else Color(0xFFD7CBBB),
                                start = Offset(c * step, r * step),
                                end = Offset(c * step, (r + 1) * step),
                                strokeWidth = if (drawn) 10f else 4f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    // Dots
                    for (r in 0 until dots) {
                        for (c in 0 until dots) {
                            drawCircle(EspressoWalnut, 10f, Offset(c * step, r * step))
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 8. MANKALA (Kalah)
// ==========================================
@Composable
fun MankalaGame(controller: GameSessionController) {
    // Indices: 0..5 = P0 pits (bottom, L->R), 6 = P0 store, 7..12 = P1 pits (top, R->L), 13 = P1 store
    fun initPits() = IntArray(14) { idx -> if (idx == 6 || idx == 13) 0 else 4 }

    var pits by remember { mutableStateOf(initPits()) }
    var turn by remember { mutableIntStateOf(0) }
    var winner by remember { mutableStateOf<Int?>(null) }
    var isDraw by remember { mutableStateOf(false) }

    fun applySow(pitIdx: Int, player: Int) {
        if (winner != null || isDraw) return
        val myRange = if (player == 0) 0..5 else 7..12
        if (pitIdx !in myRange || pits[pitIdx] <= 0) return

        val next = pits.copyOf()
        var seeds = next[pitIdx]
        next[pitIdx] = 0
        var cur = pitIdx
        val oppStore = if (player == 0) 13 else 6
        val myStore = if (player == 0) 6 else 13

        while (seeds > 0) {
            cur = (cur + 1) % 14
            if (cur == oppStore) continue
            next[cur]++
            seeds--
        }

        // Capture if landed in own empty pit
        if (cur in myRange && next[cur] == 1) {
            val opposite = 12 - cur
            if (next[opposite] > 0) {
                next[myStore] += next[opposite] + 1
                next[opposite] = 0
                next[cur] = 0
            }
        }

        // End game check
        val p0Empty = (0..5).all { next[it] == 0 }
        val p1Empty = (7..12).all { next[it] == 0 }
        if (p0Empty || p1Empty) {
            for (i in 0..5) { next[6] += next[i]; next[i] = 0 }
            for (i in 7..12) { next[13] += next[i]; next[i] = 0 }
            pits = next
            when {
                next[6] > next[13] -> { winner = 0; controller.onRoundFinished(0) }
                next[13] > next[6] -> { winner = 1; controller.onRoundFinished(1) }
                else -> { isDraw = true; controller.onRoundFinished(null) }
            }
            return
        }

        pits = next
        if (cur != myStore) {
            turn = 1 - player
        }
    }

    fun reset() {
        pits = initPits()
        turn = 0
        winner = null
        isDraw = false
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            applySow(json.getInt("pit"), json.getInt("player"))
        }
    }
    LaunchedEffect(controller) {
        controller.rematchSignals.collect { reset() }
    }

    LaunchedEffect(turn, pits, winner, isDraw) {
        if (controller.isBotMode && turn == 1 && winner == null && !isDraw) {
            delay(500)
            val valid = (7..12).filter { pits[it] > 0 }
            if (valid.isNotEmpty()) {
                val extraTurnPit = valid.firstOrNull { it + pits[it] == 13 }
                applySow(extraTurnPit ?: valid.maxBy { pits[it] }, 1)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TurnBanner(
            turn, controller.myPlayerIndex, winner, isDraw,
            controller.myName, controller.opponentName,
            "${pits[6]} : ${pits[13]}"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(3.dp, EspressoWalnut, RoundedCornerShape(28.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_bg_wood_board),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // P1 Store (Left)
                    MankalaStoreBox(count = pits[13], label = "P2", modifier = Modifier.width(54.dp).fillMaxSize())

                    // Center 2 rows of 6 pits
                    Column(
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        // Top row: P1 pits (12 downTo 7)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            for (pit in 12 downTo 7) {
                                val canTap = turn == 1 && controller.myPlayerIndex == 1 && pits[pit] > 0 && winner == null
                                MankalaPitCircle(
                                    count = pits[pit],
                                    active = canTap,
                                    onClick = {
                                        if (canTap) {
                                            applySow(pit, 1)
                                            if (!controller.isBotMode) {
                                                controller.sendMove(JSONObject().put("pit", pit).put("player", 1))
                                            }
                                        }
                                    }
                                )
                            }
                        }
                        // Bottom row: P0 pits (0..5)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            for (pit in 0..5) {
                                val canTap = turn == 0 && controller.myPlayerIndex == 0 && pits[pit] > 0 && winner == null
                                MankalaPitCircle(
                                    count = pits[pit],
                                    active = canTap,
                                    onClick = {
                                        if (canTap) {
                                            applySow(pit, 0)
                                            if (!controller.isBotMode) {
                                                controller.sendMove(JSONObject().put("pit", pit).put("player", 0))
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // P0 Store (Right)
                    MankalaStoreBox(count = pits[6], label = "P1", modifier = Modifier.width(54.dp).fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun MankalaStoreBox(count: Int, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF28170E).copy(alpha = 0.88f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, color = WarmIvory.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                text = count.toString(),
                color = BrushedBrass,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MankalaPitCircle(count: Int, active: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = active,
        shape = CircleShape,
        color = Color(0xFF28170E).copy(alpha = 0.88f),
        modifier = Modifier
            .size(44.dp)
            .border(
                width = if (active) 2.dp else 1.dp,
                color = if (active) BrushedBrass else Color(0xFF5A3B28),
                shape = CircleShape
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = count.toString(),
                color = WarmIvory,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==========================================
// 9. GOMOKU (Beshlik 11x11)
// ==========================================
@Composable
fun GomokuGame(controller: GameSessionController) {
    val n = 11
    var board by remember { mutableStateOf(IntArray(n * n) { -1 }) }
    var turn by remember { mutableIntStateOf(0) }
    var winner by remember { mutableStateOf<Int?>(null) }
    var isDraw by remember { mutableStateOf(false) }

    fun checkFive(b: IntArray, idx: Int, p: Int): Boolean {
        val r = idx / n; val c = idx % n
        val dirs = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)
        for ((dc, dr) in dirs) {
            var count = 1
            for (step in listOf(1, -1)) {
                var k = 1
                while (true) {
                    val nr = r + dr * k * step
                    val nc = c + dc * k * step
                    if (nr in 0 until n && nc in 0 until n && b[nr * n + nc] == p) {
                        count++; k++
                    } else break
                }
            }
            if (count >= 5) return true
        }
        return false
    }

    fun applyGomoku(idx: Int, player: Int) {
        if (board[idx] != -1 || winner != null || isDraw) return
        val next = board.copyOf()
        next[idx] = player
        board = next
        if (checkFive(next, idx, player)) {
            winner = player
            controller.onRoundFinished(player)
        } else if (next.none { it == -1 }) {
            isDraw = true
            controller.onRoundFinished(null)
        } else {
            turn = 1 - player
        }
    }

    fun reset() {
        board = IntArray(n * n) { -1 }
        turn = 0
        winner = null
        isDraw = false
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            applyGomoku(json.getInt("idx"), json.getInt("player"))
        }
    }
    LaunchedEffect(controller) {
        controller.rematchSignals.collect { reset() }
    }

    LaunchedEffect(turn, board, winner, isDraw) {
        if (controller.isBotMode && turn == 1 && winner == null && !isDraw) {
            delay(360)
            val empty = board.indices.filter { board[it] == -1 }
            if (empty.isNotEmpty()) {
                val winCell = empty.firstOrNull { idx ->
                    val c = board.copyOf().also { it[idx] = 1 }
                    checkFive(c, idx, 1)
                }
                val blockCell = empty.firstOrNull { idx ->
                    val c = board.copyOf().also { it[idx] = 0 }
                    checkFive(c, idx, 0)
                }
                val chosen = winCell ?: blockCell ?: run {
                    val occupied = board.indices.filter { board[it] != -1 }
                    if (occupied.isEmpty()) (n / 2) * n + (n / 2)
                    else empty.maxByOrNull { idx ->
                        val r = idx / n; val c = idx % n
                        var score = 0
                        for (dr in -1..1) for (dc in -1..1) {
                            val nr = r + dr; val nc = c + dc
                            if (nr in 0 until n && nc in 0 until n) {
                                if (board[nr * n + nc] == 1) score += 3
                                else if (board[nr * n + nc] == 0) score += 2
                            }
                        }
                        score
                    } ?: empty.random()
                }
                applyGomoku(chosen, 1)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TurnBanner(turn, controller.myPlayerIndex, winner, isDraw, controller.myName, controller.opponentName)

        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(3.dp, EspressoWalnut, RoundedCornerShape(16.dp))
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
                        .pointerInput(turn, board, winner, isDraw) {
                            detectTapGestures { offset ->
                                if (turn != controller.myPlayerIndex || winner != null || isDraw) return@detectTapGestures
                                val cell = size.width / n.toFloat()
                                val c = (offset.x / cell).toInt().coerceIn(0, n - 1)
                                val r = (offset.y / cell).toInt().coerceIn(0, n - 1)
                                val idx = r * n + c
                                if (board[idx] == -1) {
                                    applyGomoku(idx, controller.myPlayerIndex)
                                    if (!controller.isBotMode) {
                                        controller.sendMove(
                                            JSONObject().put("idx", idx).put("player", controller.myPlayerIndex)
                                        )
                                    }
                                }
                            }
                        }
                ) {
                    val cell = size.width / n.toFloat()
                    for (i in 0 until n) {
                        val pos = cell * i + cell / 2f
                        drawLine(Color(0xFF2B1B12).copy(alpha = 0.65f), Offset(pos, cell / 2f), Offset(pos, size.height - cell / 2f), 2f)
                        drawLine(Color(0xFF2B1B12).copy(alpha = 0.65f), Offset(cell / 2f, pos), Offset(size.width - cell / 2f, pos), 2f)
                    }
                    for (idx in 0 until n * n) {
                        val v = board[idx]
                        if (v != -1) {
                            val r = idx / n; val c = idx % n
                            val center = Offset(c * cell + cell / 2f, r * cell + cell / 2f)
                            val rad = cell * 0.4f
                            drawCircle(Color.Black.copy(alpha = 0.25f), rad, Offset(center.x + 2f, center.y + 3f))
                            drawCircle(
                                brush = Brush.radialGradient(
                                    if (v == 0) listOf(Color(0xFF3E3631), Color(0xFF140F0D))
                                    else listOf(Color(0xFFFFFCF6), Color(0xFFD6C9B5))
                                ),
                                radius = rad,
                                center = center
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 10. NIM STONES (Toshlar Oʻyini)
// ==========================================
@Composable
fun NimGame(controller: GameSessionController) {
    var rows by remember { mutableStateOf(intArrayOf(1, 3, 5, 7)) }
    var turn by remember { mutableIntStateOf(0) }
    var winner by remember { mutableStateOf<Int?>(null) }

    fun applyTake(rowIdx: Int, takeCount: Int, player: Int) {
        if (winner != null || rowIdx !in 0..3 || takeCount <= 0 || takeCount > rows[rowIdx]) return
        val next = rows.copyOf()
        next[rowIdx] -= takeCount
        rows = next
        if (next.sum() == 0) {
            winner = player
            controller.onRoundFinished(player)
        } else {
            turn = 1 - player
        }
    }

    fun reset() {
        rows = intArrayOf(1, 3, 5, 7)
        turn = 0
        winner = null
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            applyTake(json.getInt("row"), json.getInt("take"), json.getInt("player"))
        }
    }
    LaunchedEffect(controller) {
        controller.rematchSignals.collect { reset() }
    }

    LaunchedEffect(turn, rows, winner) {
        if (controller.isBotMode && turn == 1 && winner == null) {
            delay(460)
            val xor = rows.fold(0) { acc, v -> acc xor v }
            var chosenRow = -1
            var chosenTake = 1
            if (xor != 0) {
                for (r in rows.indices) {
                    val target = rows[r] xor xor
                    if (target < rows[r]) {
                        chosenRow = r
                        chosenTake = rows[r] - target
                        break
                    }
                }
            }
            if (chosenRow == -1) {
                chosenRow = rows.indexOfFirst { it > 0 }
                chosenTake = 1
            }
            if (chosenRow >= 0) applyTake(chosenRow, chosenTake, 1)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TurnBanner(turn, controller.myPlayerIndex, winner, false, controller.myName, controller.opponentName)

        Text(
            text = "Toshni bossangiz, oʻsha qatordan oxirigacha barcha toshlar olinadi.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rows.forEachIndexed { rowIdx, count ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (count == 0) {
                            Text(
                                text = "Boʻsh qator",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            for (i in 0 until count) {
                                val takeAmount = count - i
                                val canTap = turn == controller.myPlayerIndex && winner == null
                                Surface(
                                    onClick = {
                                        if (canTap) {
                                            applyTake(rowIdx, takeAmount, controller.myPlayerIndex)
                                            if (!controller.isBotMode) {
                                                controller.sendMove(
                                                    JSONObject()
                                                        .put("row", rowIdx)
                                                        .put("take", takeAmount)
                                                        .put("player", controller.myPlayerIndex)
                                                )
                                            }
                                        }
                                    },
                                    enabled = canTap,
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (rowIdx % 2 == 0) BrushedBrass else TerracottaRed,
                                    shadowElevation = 3.dp,
                                    modifier = Modifier.size(width = 36.dp, height = 44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$takeAmount",
                                            color = WarmIvory,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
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
}
