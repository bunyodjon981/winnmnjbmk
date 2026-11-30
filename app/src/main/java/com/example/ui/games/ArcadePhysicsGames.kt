package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

// ==========================================
// 16. AIR HOCKEY (Havo Xokkeyi)
// ==========================================
@Composable
fun AirHockeyGame(controller: GameSessionController) {
    // Normalized coordinates [0..1] width, [0..1] height.
    // P0 plays at bottom (y in 0.55..0.94), P1 plays at top (y in 0.06..0.45).
    var puckX by remember { mutableFloatStateOf(0.5f) }
    var puckY by remember { mutableFloatStateOf(0.5f) }
    var puckVx by remember { mutableFloatStateOf(0f) }
    var puckVy by remember { mutableFloatStateOf(0f) }

    var p0X by remember { mutableFloatStateOf(0.5f) }
    var p0Y by remember { mutableFloatStateOf(0.84f) }
    var p1X by remember { mutableFloatStateOf(0.5f) }
    var p1Y by remember { mutableFloatStateOf(0.16f) }

    var s0 by remember { mutableIntStateOf(0) }
    var s1 by remember { mutableIntStateOf(0) }
    var winner by remember { mutableStateOf<Int?>(null) }

    fun resetRound(serveDir: Float) {
        puckX = 0.5f; puckY = 0.5f
        puckVx = (Random.nextFloat() - 0.5f) * 0.008f
        puckVy = serveDir * 0.011f
    }

    fun resetMatch() {
        s0 = 0; s1 = 0; winner = null
        p0X = 0.5f; p0Y = 0.84f
        p1X = 0.5f; p1Y = 0.16f
        resetRound(1f)
    }

    LaunchedEffect(controller) {
        controller.rematchSignals.collect { resetMatch() }
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            when (json.optString("type")) {
                "mallet" -> {
                    p1X = json.getDouble("x").toFloat()
                    p1Y = json.getDouble("y").toFloat()
                }
                "state" -> if (!controller.isHost) {
                    puckX = json.getDouble("px").toFloat()
                    puckY = json.getDouble("py").toFloat()
                    p0X = json.getDouble("p0x").toFloat()
                    p0Y = json.getDouble("p0y").toFloat()
                    s0 = json.getInt("s0")
                    s1 = json.getInt("s1")
                    val w = json.optInt("w", -1)
                    if (w != -1 && winner == null) {
                        winner = w
                        controller.onRoundFinished(w)
                    }
                }
            }
        }
    }

    // Physics loop (runs on Bot mode or Host)
    LaunchedEffect(winner) {
        if ((controller.isBotMode || controller.isHost) && winner == null) {
            if (puckVx == 0f && puckVy == 0f) resetRound(1f)
            var frame = 0
            while (isActive && winner == null) {
                delay(16L)
                frame++

                // Bot AI movement
                if (controller.isBotMode) {
                    val targetX = if (puckY < 0.55f) puckX else 0.5f
                    val targetY = if (puckY < 0.42f) (puckY - 0.04f).coerceIn(0.08f, 0.42f) else 0.16f
                    p1X += (targetX - p1X).coerceIn(-0.018f, 0.018f)
                    p1Y += (targetY - p1Y).coerceIn(-0.014f, 0.014f)
                }

                // Integrate puck
                puckX += puckVx
                puckY += puckVy
                puckVx *= 0.994f
                puckVy *= 0.994f

                val puckR = 0.036f
                val malletR = 0.062f

                // Walls
                if (puckX < puckR) { puckX = puckR; puckVx = abs(puckVx) }
                if (puckX > 1f - puckR) { puckX = 1f - puckR; puckVx = -abs(puckVx) }

                val inGoalX = puckX in 0.34f..0.66f
                if (puckY < puckR) {
                    if (inGoalX) {
                        s0++
                        if (s0 >= 7) { winner = 0; controller.onRoundFinished(0) }
                        else resetRound(1f)
                    } else {
                        puckY = puckR; puckVy = abs(puckVy)
                    }
                }
                if (puckY > 1f - puckR) {
                    if (inGoalX) {
                        s1++
                        if (s1 >= 7) { winner = 1; controller.onRoundFinished(1) }
                        else resetRound(-1f)
                    } else {
                        puckY = 1f - puckR; puckVy = -abs(puckVy)
                    }
                }

                // Collide with mallets
                listOf(p0X to p0Y, p1X to p1Y).forEach { (mx, my) ->
                    val dx = puckX - mx
                    val dy = puckY - my
                    val dist = hypot(dx, dy)
                    val minDist = puckR + malletR
                    if (dist < minDist && dist > 0.0001f) {
                        val nx = dx / dist
                        val ny = dy / dist
                        puckX = mx + nx * minDist
                        puckY = my + ny * minDist
                        val speed = hypot(puckVx, puckVy).coerceIn(0.014f, 0.030f)
                        puckVx = nx * speed
                        puckVy = ny * speed
                    }
                }

                // Sync state over Wi-Fi every 2 frames (~30Hz)
                if (!controller.isBotMode && controller.isHost && frame % 2 == 0) {
                    controller.sendMove(
                        JSONObject()
                            .put("type", "state")
                            .put("px", puckX.toDouble())
                            .put("py", puckY.toDouble())
                            .put("p0x", p0X.toDouble())
                            .put("p0y", p0Y.toDouble())
                            .put("s0", s0)
                            .put("s1", s1)
                            .put("w", winner ?: -1)
                    )
                }
            }
        }
    }

    val isClient = !controller.isBotMode && !controller.isHost
    val myDisplayScore = if (isClient) s1 else s0
    val oppDisplayScore = if (isClient) s0 else s1

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TurnBanner(
            controller.myPlayerIndex, controller.myPlayerIndex, winner, false,
            controller.myName, controller.opponentName,
            "$myDisplayScore : $oppDisplayScore (7 gacha)"
        )

        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .aspectRatio(0.66f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFFF3EFE8))
                    .border(4.dp, EspressoWalnut, RoundedCornerShape(22.dp))
                    .pointerInput(isClient, winner) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            if (winner != null) return@detectDragGestures
                            val nx = (change.position.x / size.width).coerceIn(0.08f, 0.92f)
                            val nyRaw = (change.position.y / size.height).coerceIn(0.55f, 0.93f)
                            if (!isClient) {
                                p0X = nx; p0Y = nyRaw
                            } else {
                                // Client sees own mallet at bottom, so mirror Y for Host space
                                val hostX = 1f - nx
                                val hostY = 1f - nyRaw
                                p1X = hostX; p1Y = hostY
                                controller.sendMove(
                                    JSONObject().put("type", "mallet")
                                        .put("x", hostX.toDouble())
                                        .put("y", hostY.toDouble())
                                )
                            }
                        }
                    }
            ) {
                val w = size.width; val h = size.height
                // Rink markings
                drawLine(TerracottaRed.copy(alpha = 0.55f), Offset(0f, h / 2), Offset(w, h / 2), 5f)
                drawCircle(TerracottaRed.copy(alpha = 0.45f), w * 0.16f, Offset(w / 2, h / 2), style = Stroke(4f))
                // Goal slots
                drawRect(EspressoWalnut, Offset(w * 0.34f, 0f), Size(w * 0.32f, 12f))
                drawRect(EspressoWalnut, Offset(w * 0.34f, h - 12f), Size(w * 0.32f, 12f))

                fun mapX(x: Float) = if (isClient) (1f - x) * w else x * w
                fun mapY(y: Float) = if (isClient) (1f - y) * h else y * h

                // Opponent mallet
                val oppCx = if (isClient) mapX(p0X) else mapX(p1X)
                val oppCy = if (isClient) mapY(p0Y) else mapY(p1Y)
                drawCircle(TerracottaRed, w * 0.065f, Offset(oppCx, oppCy))
                drawCircle(Color.White.copy(alpha = 0.3f), w * 0.03f, Offset(oppCx, oppCy))

                // My mallet
                val myCx = if (isClient) mapX(p1X) else mapX(p0X)
                val myCy = if (isClient) mapY(p1Y) else mapY(p0Y)
                drawCircle(CobaltSlate, w * 0.065f, Offset(myCx, myCy))
                drawCircle(Color.White.copy(alpha = 0.3f), w * 0.03f, Offset(myCx, myCy))

                // Puck
                drawCircle(EspressoWalnut, w * 0.038f, Offset(mapX(puckX), mapY(puckY)))
            }
        }
    }
}

// ==========================================
// 17. TABLE TENNIS (Stol Tennisi)
// ==========================================
@Composable
fun TableTennisGame(controller: GameSessionController) {
    var ballX by remember { mutableFloatStateOf(0.5f) }
    var ballY by remember { mutableFloatStateOf(0.5f) }
    var ballVx by remember { mutableFloatStateOf(0.007f) }
    var ballVy by remember { mutableFloatStateOf(0.011f) }
    var p0X by remember { mutableFloatStateOf(0.5f) }
    var p1X by remember { mutableFloatStateOf(0.5f) }
    var s0 by remember { mutableIntStateOf(0) }
    var s1 by remember { mutableIntStateOf(0) }
    var winner by remember { mutableStateOf<Int?>(null) }

    fun resetServe(dir: Float) {
        ballX = 0.5f; ballY = 0.5f
        ballVx = (if (Random.nextBoolean()) 1f else -1f) * 0.007f
        ballVy = dir * 0.011f
    }

    fun resetMatch() {
        s0 = 0; s1 = 0; winner = null
        p0X = 0.5f; p1X = 0.5f
        resetServe(1f)
    }

    LaunchedEffect(controller) { controller.rematchSignals.collect { resetMatch() } }
    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            when (json.optString("type")) {
                "pad" -> p1X = json.getDouble("x").toFloat()
                "state" -> if (!controller.isHost) {
                    ballX = json.getDouble("bx").toFloat()
                    ballY = json.getDouble("by").toFloat()
                    p0X = json.getDouble("p0x").toFloat()
                    s0 = json.getInt("s0"); s1 = json.getInt("s1")
                    val w = json.optInt("w", -1)
                    if (w != -1 && winner == null) {
                        winner = w; controller.onRoundFinished(w)
                    }
                }
            }
        }
    }

    LaunchedEffect(winner) {
        if ((controller.isBotMode || controller.isHost) && winner == null) {
            var f = 0
            while (isActive && winner == null) {
                delay(16L)
                f++
                if (controller.isBotMode) {
                    p1X += (ballX - p1X).coerceIn(-0.016f, 0.016f)
                    p1X = p1X.coerceIn(0.12f, 0.88f)
                }
                ballX += ballVx
                ballY += ballVy
                if (ballX < 0.03f) { ballX = 0.03f; ballVx = abs(ballVx) }
                if (ballX > 0.97f) { ballX = 0.97f; ballVx = -abs(ballVx) }

                val padHalf = 0.12f
                // Bottom paddle (P0)
                if (ballY >= 0.88f && ballY <= 0.93f && ballVy > 0 && abs(ballX - p0X) <= padHalf) {
                    ballVy = -(abs(ballVy) * 1.03f).coerceAtMost(0.022f)
                    ballVx = ((ballX - p0X) / padHalf) * 0.015f
                }
                // Top paddle (P1)
                if (ballY <= 0.12f && ballY >= 0.07f && ballVy < 0 && abs(ballX - p1X) <= padHalf) {
                    ballVy = (abs(ballVy) * 1.03f).coerceAtMost(0.022f)
                    ballVx = ((ballX - p1X) / padHalf) * 0.015f
                }

                if (ballY < 0.02f) {
                    s0++
                    if (s0 >= 7) { winner = 0; controller.onRoundFinished(0) } else resetServe(1f)
                } else if (ballY > 0.98f) {
                    s1++
                    if (s1 >= 7) { winner = 1; controller.onRoundFinished(1) } else resetServe(-1f)
                }

                if (!controller.isBotMode && controller.isHost && f % 2 == 0) {
                    controller.sendMove(
                        JSONObject().put("type", "state")
                            .put("bx", ballX.toDouble()).put("by", ballY.toDouble())
                            .put("p0x", p0X.toDouble()).put("s0", s0).put("s1", s1)
                            .put("w", winner ?: -1)
                    )
                }
            }
        }
    }

    val isClient = !controller.isBotMode && !controller.isHost
    val myS = if (isClient) s1 else s0
    val oppS = if (isClient) s0 else s1

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TurnBanner(
            controller.myPlayerIndex, controller.myPlayerIndex, winner, false,
            controller.myName, controller.opponentName,
            "$myS : $oppS (7 gacha)"
        )
        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .aspectRatio(0.68f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ForestEmerald)
                    .border(4.dp, WarmIvory, RoundedCornerShape(18.dp))
                    .pointerInput(isClient, winner) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            if (winner != null) return@detectDragGestures
                            val nx = (change.position.x / size.width).coerceIn(0.12f, 0.88f)
                            if (!isClient) {
                                p0X = nx
                            } else {
                                val hx = 1f - nx
                                p1X = hx
                                controller.sendMove(JSONObject().put("type", "pad").put("x", hx.toDouble()))
                            }
                        }
                    }
            ) {
                val w = size.width; val h = size.height
                drawLine(WarmIvory.copy(alpha = 0.5f), Offset(w / 2, 0f), Offset(w / 2, h), 3f)
                drawLine(WarmIvory, Offset(0f, h / 2), Offset(w, h / 2), 6f)

                fun mx(x: Float) = if (isClient) (1f - x) * w else x * w
                fun my(y: Float) = if (isClient) (1f - y) * h else y * h

                val padW = w * 0.24f; val padH = 18f
                val topPadX = if (isClient) mx(p0X) else mx(p1X)
                val botPadX = if (isClient) mx(p1X) else mx(p0X)
                drawRoundRect(TerracottaRed, Offset(topPadX - padW / 2, h * 0.08f), Size(padW, padH), CornerRadius(9f, 9f))
                drawRoundRect(BrushedBrass, Offset(botPadX - padW / 2, h * 0.89f), Size(padW, padH), CornerRadius(9f, 9f))
                drawCircle(WarmIvory, w * 0.03f, Offset(mx(ballX), my(ballY)))
            }
        }
    }
}

// ==========================================
// 18. FINGER SOCCER (Stol Futbol 3v3)
// ==========================================
private data class DiskBody(var x: Float, var y: Float, var vx: Float = 0f, var vy: Float = 0f, val owner: Int)

@Composable
fun FingerSoccerGame(controller: GameSessionController) {
    fun initBodies(): List<DiskBody> = listOf(
        // P0 (bottom): 0..2
        DiskBody(0.5f, 0.82f, owner = 0),
        DiskBody(0.3f, 0.68f, owner = 0),
        DiskBody(0.7f, 0.68f, owner = 0),
        // P1 (top): 3..5
        DiskBody(0.5f, 0.18f, owner = 1),
        DiskBody(0.3f, 0.32f, owner = 1),
        DiskBody(0.7f, 0.32f, owner = 1),
        // Ball: 6
        DiskBody(0.5f, 0.5f, owner = -1)
    )

    var bodies by remember { mutableStateOf(initBodies()) }
    var turn by remember { mutableIntStateOf(0) }
    var s0 by remember { mutableIntStateOf(0) }
    var s1 by remember { mutableIntStateOf(0) }
    var isSimulating by remember { mutableStateOf(false) }
    var winner by remember { mutableStateOf<Int?>(null) }

    var dragIndex by remember { mutableStateOf<Int?>(null) }
    var dragEnd by remember { mutableStateOf(Offset.Zero) }

    fun resetPositions() {
        bodies = initBodies()
    }

    fun resetMatch() {
        s0 = 0; s1 = 0; turn = 0; winner = null; isSimulating = false
        resetPositions()
    }

    suspend fun runShot(diskIdx: Int, vx: Float, vy: Float, player: Int) {
        isSimulating = true
        val sim = bodies.map { it.copy() }
        sim[diskIdx].vx = vx
        sim[diskIdx].vy = vy

        var steps = 0
        var goalScoredBy: Int? = null
        while (steps < 140) {
            steps++
            delay(16L)
            var moving = false
            for (i in sim.indices) {
                val b = sim[i]
                b.x += b.vx; b.y += b.vy
                b.vx *= 0.96f; b.vy *= 0.96f
                if (abs(b.vx) > 0.0005f || abs(b.vy) > 0.0005f) moving = true

                val r = if (i == 6) 0.036f else 0.055f
                if (b.x < r) { b.x = r; b.vx = abs(b.vx) * 0.85f }
                if (b.x > 1f - r) { b.x = 1f - r; b.vx = -abs(b.vx) * 0.85f }

                if (i == 6 && b.x in 0.32f..0.68f) {
                    if (b.y < 0.02f) { goalScoredBy = 0; break }
                    if (b.y > 0.98f) { goalScoredBy = 1; break }
                }
                if (b.y < r) { b.y = r; b.vy = abs(b.vy) * 0.85f }
                if (b.y > 1f - r) { b.y = 1f - r; b.vy = -abs(b.vy) * 0.85f }
            }
            if (goalScoredBy != null) break

            for (i in sim.indices) {
                for (j in i + 1 until sim.size) {
                    val a = sim[i]; val b = sim[j]
                    val ra = if (i == 6) 0.036f else 0.055f
                    val rb = if (j == 6) 0.036f else 0.055f
                    val dx = b.x - a.x; val dy = b.y - a.y
                    val d = hypot(dx, dy)
                    val minD = ra + rb
                    if (d < minD && d > 0.0001f) {
                        val nx = dx / d; val ny = dy / d
                        val overlap = (minD - d) * 0.5f
                        a.x -= nx * overlap; a.y -= ny * overlap
                        b.x += nx * overlap; b.y += ny * overlap
                        val dvx = a.vx - b.vx; val dvy = a.vy - b.vy
                        val dot = dvx * nx + dvy * ny
                        if (dot > 0f) {
                            a.vx -= dot * nx * 0.9f; a.vy -= dot * ny * 0.9f
                            b.vx += dot * nx * 0.9f; b.vy += dot * ny * 0.9f
                        }
                    }
                }
            }
            bodies = sim.map { it.copy() }
            if (!moving) break
        }

        if (goalScoredBy == 0) {
            s0++
            if (s0 >= 3) { winner = 0; controller.onRoundFinished(0) } else resetPositions()
        } else if (goalScoredBy == 1) {
            s1++
            if (s1 >= 3) { winner = 1; controller.onRoundFinished(1) } else resetPositions()
        }
        if (winner == null) turn = 1 - player
        isSimulating = false
    }

    var pendingShot by remember { mutableStateOf<Triple<Int, Float, Float>?>(null) }
    var pendingPlayer by remember { mutableIntStateOf(0) }
    LaunchedEffect(pendingShot) {
        val sh = pendingShot ?: return@LaunchedEffect
        runShot(sh.first, sh.second, sh.third, pendingPlayer)
        pendingShot = null
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            pendingPlayer = json.getInt("player")
            pendingShot = Triple(json.getInt("d"), json.getDouble("vx").toFloat(), json.getDouble("vy").toFloat())
        }
    }
    LaunchedEffect(controller) { controller.rematchSignals.collect { resetMatch() } }

    LaunchedEffect(turn, isSimulating, winner) {
        if (controller.isBotMode && turn == 1 && !isSimulating && winner == null) {
            delay(520)
            val ball = bodies[6]
            val p1Disks = (3..5).toList()
            val bestDisk = p1Disks.minBy { idx -> hypot(bodies[idx].x - ball.x, bodies[idx].y - ball.y) }
            val dx = ball.x - bodies[bestDisk].x
            val dy = ball.y - bodies[bestDisk].y
            val len = hypot(dx, dy).coerceAtLeast(0.01f)
            pendingPlayer = 1
            pendingShot = Triple(bestDisk, (dx / len) * 0.042f, (dy / len) * 0.042f)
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
            "$s0 : $s1 (3 gol)"
        )

        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .aspectRatio(0.68f)
                    .clip(RoundedCornerShape(18.dp))
                    .border(3.dp, EspressoWalnut, RoundedCornerShape(18.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_bg_turf_pitch),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(turn, isSimulating, winner, bodies) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    if (turn != controller.myPlayerIndex || isSimulating || winner != null) return@detectDragGestures
                                    val nx = start.x / size.width; val ny = start.y / size.height
                                    val range = if (controller.myPlayerIndex == 0) 0..2 else 3..5
                                    val hit = range.firstOrNull { idx ->
                                        hypot(bodies[idx].x - nx, bodies[idx].y - ny) < 0.09f
                                    }
                                    if (hit != null) {
                                        dragIndex = hit
                                        dragEnd = start
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    if (dragIndex != null) dragEnd = change.position
                                },
                                onDragEnd = {
                                    val idx = dragIndex ?: return@detectDragGestures
                                    dragIndex = null
                                    val b = bodies[idx]
                                    val sx = b.x * size.width; val sy = b.y * size.height
                                    val vx = ((sx - dragEnd.x) / size.width * 0.14f).coerceIn(-0.055f, 0.055f)
                                    val vy = ((sy - dragEnd.y) / size.height * 0.14f).coerceIn(-0.055f, 0.055f)
                                    if (hypot(vx, vy) > 0.005f) {
                                        pendingPlayer = controller.myPlayerIndex
                                        pendingShot = Triple(idx, vx, vy)
                                        if (!controller.isBotMode) {
                                            controller.sendMove(
                                                JSONObject().put("d", idx)
                                                    .put("vx", vx.toDouble()).put("vy", vy.toDouble())
                                                    .put("player", controller.myPlayerIndex)
                                            )
                                        }
                                    }
                                },
                                onDragCancel = { dragIndex = null }
                            )
                        }
                ) {
                    val w = size.width; val h = size.height
                    // Pitch chalk lines
                    drawLine(WarmIvory.copy(alpha = 0.65f), Offset(0f, h / 2), Offset(w, h / 2), 3f)
                    drawCircle(WarmIvory.copy(alpha = 0.65f), w * 0.16f, Offset(w / 2, h / 2), style = Stroke(3f))
                    drawRect(WarmIvory, Offset(w * 0.32f, 0f), Size(w * 0.36f, 12f))
                    drawRect(WarmIvory, Offset(w * 0.32f, h - 12f), Size(w * 0.36f, 12f))

                    bodies.forEachIndexed { idx, b ->
                        val cx = b.x * w; val cy = b.y * h
                        val rad = if (idx == 6) w * 0.036f else w * 0.055f
                        val col = when (b.owner) {
                            0 -> CobaltSlate
                            1 -> TerracottaRed
                            else -> WarmIvory
                        }
                        drawCircle(Color.Black.copy(alpha = 0.25f), rad, Offset(cx + 2f, cy + 3f))
                        drawCircle(col, rad, Offset(cx, cy))
                        if (b.owner != -1) {
                            drawCircle(WarmIvory.copy(alpha = 0.65f), rad, Offset(cx, cy), style = Stroke(3f))
                        }
                    }

                    dragIndex?.let { idx ->
                        val b = bodies[idx]
                        val start = Offset(b.x * w, b.y * h)
                        drawLine(BrushedBrass, start, dragEnd, 8f, StrokeCap.Round)
                    }
                }
            }
        }
    }
}

// ==========================================
// 19. ARTILLERY DUEL (Toʻpchi Dueli)
// ==========================================
@Composable
fun ArtilleryDuelGame(controller: GameSessionController) {
    var hp0 by remember { mutableIntStateOf(100) }
    var hp1 by remember { mutableIntStateOf(100) }
    var turn by remember { mutableIntStateOf(0) }
    var angle by remember { mutableFloatStateOf(45f) }
    var power by remember { mutableFloatStateOf(65f) }
    var wind by remember { mutableFloatStateOf((Random.nextInt(-6, 7)).toFloat()) }
    var shellPos by remember { mutableStateOf<Offset?>(null) }
    var isFiring by remember { mutableStateOf(false) }
    var winner by remember { mutableStateOf<Int?>(null) }

    fun reset() {
        hp0 = 100; hp1 = 100; turn = 0; winner = null
        wind = Random.nextInt(-6, 7).toFloat()
        shellPos = null; isFiring = false
    }

    suspend fun fireShot(shotAngle: Float, shotPower: Float, player: Int, nextWind: Float) {
        isFiring = true
        val dir = if (player == 0) 1f else -1f
        val rad = shotAngle * (PI.toFloat() / 180f)
        var sx = if (player == 0) 0.12f else 0.88f
        var sy = 0.78f
        var vx = dir * cos(rad) * (shotPower / 100f) * 0.025f
        var vy = -sin(rad) * (shotPower / 100f) * 0.025f

        val targetX = if (player == 0) 0.88f else 0.12f
        val targetY = 0.78f
        var hitDone = false

        for (step in 0..160) {
            delay(16L)
            vx += wind * 0.000018f
            vy += 0.00042f // gravity
            sx += vx
            sy += vy
            shellPos = Offset(sx, sy)

            // Hill in center
            val hillH = if (sx in 0.34f..0.66f) 0.78f - (1f - abs(sx - 0.5f) / 0.16f) * 0.28f else 0.78f
            if (hypot(sx - targetX, sy - targetY) < 0.08f) {
                val dmg = 34
                if (player == 0) hp1 = (hp1 - dmg).coerceAtLeast(0) else hp0 = (hp0 - dmg).coerceAtLeast(0)
                hitDone = true
                break
            }
            if (sy >= hillH || sx < 0f || sx > 1f) {
                if (hypot(sx - targetX, sy - targetY) < 0.13f) {
                    val dmg = 20
                    if (player == 0) hp1 = (hp1 - dmg).coerceAtLeast(0) else hp0 = (hp0 - dmg).coerceAtLeast(0)
                }
                hitDone = true
                break
            }
        }
        if (hitDone) delay(200)
        shellPos = null
        wind = nextWind
        if (hp0 <= 0) { winner = 1; controller.onRoundFinished(1) }
        else if (hp1 <= 0) { winner = 0; controller.onRoundFinished(0) }
        else turn = 1 - player
        isFiring = false
    }

    var pendingFire by remember { mutableStateOf<List<Float>?>(null) }
    var pendingPlayer by remember { mutableIntStateOf(0) }
    LaunchedEffect(pendingFire) {
        val f = pendingFire ?: return@LaunchedEffect
        fireShot(f[0], f[1], pendingPlayer, f[2])
        pendingFire = null
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            pendingPlayer = json.getInt("player")
            pendingFire = listOf(
                json.getDouble("a").toFloat(),
                json.getDouble("p").toFloat(),
                json.getDouble("nw").toFloat()
            )
        }
    }
    LaunchedEffect(controller) { controller.rematchSignals.collect { reset() } }

    LaunchedEffect(turn, isFiring, winner) {
        if (controller.isBotMode && turn == 1 && !isFiring && winner == null) {
            delay(500)
            val botAngle = Random.nextInt(38, 62).toFloat()
            val botPower = Random.nextInt(58, 78).toFloat()
            val nw = Random.nextInt(-6, 7).toFloat()
            pendingPlayer = 1
            pendingFire = listOf(botAngle, botPower, nw)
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
            "HP: $hp0 vs $hp1 • Shamol: ${if (wind >= 0) "+${wind.toInt()}" else "${wind.toInt()}"}"
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .border(2.dp, EspressoWalnut, RoundedCornerShape(18.dp))
        ) {
            val w = size.width; val h = size.height
            drawRect(
                Brush.verticalGradient(listOf(Color(0xFFDCE7EE), Color(0xFFF6EFE2))),
                size = size
            )
            // Terrain with central mountain
            val ground = Path().apply {
                moveTo(0f, h * 0.78f)
                lineTo(w * 0.34f, h * 0.78f)
                lineTo(w * 0.50f, h * 0.50f)
                lineTo(w * 0.66f, h * 0.78f)
                lineTo(w, h * 0.78f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(ground, ForestEmerald)

            // P0 Fortress (Left)
            drawRoundRect(CobaltSlate, Offset(w * 0.08f, h * 0.71f), Size(w * 0.08f, h * 0.07f), CornerRadius(6f, 6f))
            // P1 Fortress (Right)
            drawRoundRect(TerracottaRed, Offset(w * 0.84f, h * 0.71f), Size(w * 0.08f, h * 0.07f), CornerRadius(6f, 6f))

            shellPos?.let { p ->
                drawCircle(EspressoWalnut, 10f, Offset(p.x * w, p.y * h))
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Text("Burchak: ${angle.toInt()}°", style = MaterialTheme.typography.labelLarge)
            Slider(value = angle, onValueChange = { angle = it }, valueRange = 15f..80f)
            Text("Kuch: ${power.toInt()}%", style = MaterialTheme.typography.labelLarge)
            Slider(value = power, onValueChange = { power = it }, valueRange = 30f..100f)
        }

        Button(
            enabled = turn == controller.myPlayerIndex && !isFiring && winner == null,
            onClick = {
                val nw = Random.nextInt(-6, 7).toFloat()
                pendingPlayer = controller.myPlayerIndex
                pendingFire = listOf(angle, power, nw)
                if (!controller.isBotMode) {
                    controller.sendMove(
                        JSONObject()
                            .put("a", angle.toDouble())
                            .put("p", power.toDouble())
                            .put("nw", nw.toDouble())
                            .put("player", controller.myPlayerIndex)
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Otish!", fontWeight = FontWeight.Bold)
        }
    }
}

// ==========================================
// 20. REFLEX DUEL (Tezkor Reaksiya - 5 raund)
// ==========================================
@Composable
fun ReflexDuelGame(controller: GameSessionController) {
    var round by remember { mutableIntStateOf(1) }
    var phase by remember { mutableStateOf("WAIT") } // WAIT, GO, ROUND_END
    var goTimeMs by remember { mutableStateOf(0L) }
    var myTimeMs by remember { mutableStateOf<Long?>(null) }
    var oppTimeMs by remember { mutableStateOf<Long?>(null) }
    var s0 by remember { mutableIntStateOf(0) }
    var s1 by remember { mutableIntStateOf(0) }
    var winner by remember { mutableStateOf<Int?>(null) }

    fun evaluateRoundIfBothReady() {
        val tMe = myTimeMs
        val tOpp = oppTimeMs
        if (tMe != null && tOpp != null && phase == "GO") {
            phase = "ROUND_END"
            if (tMe < tOpp) {
                if (controller.myPlayerIndex == 0) s0++ else s1++
            } else if (tOpp < tMe) {
                if (controller.myPlayerIndex == 0) s1++ else s0++
            }
            if (round >= 5) {
                val w = when {
                    s0 > s1 -> 0
                    s1 > s0 -> 1
                    else -> null
                }
                winner = w
                controller.onRoundFinished(w)
            }
        }
    }

    fun startRound(delayMs: Long) {
        phase = "WAIT"
        myTimeMs = null
        oppTimeMs = null
    }

    var scheduledDelay by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(Unit) {
        if (controller.isBotMode || controller.isHost) {
            val d = Random.nextLong(1200L, 3200L)
            scheduledDelay = d
            if (!controller.isBotMode) {
                controller.sendMove(JSONObject().put("action", "arm").put("delay", d).put("round", round))
            }
        }
    }

    LaunchedEffect(scheduledDelay) {
        val d = scheduledDelay ?: return@LaunchedEffect
        delay(d)
        goTimeMs = System.currentTimeMillis()
        phase = "GO"
        scheduledDelay = null
    }

    // Bot reaction
    LaunchedEffect(phase) {
        if (controller.isBotMode && phase == "GO") {
            val botReact = Random.nextLong(280L, 480L)
            delay(botReact)
            if (oppTimeMs == null && phase == "GO") {
                oppTimeMs = botReact
                evaluateRoundIfBothReady()
            }
        }
    }

    LaunchedEffect(controller) {
        controller.incomingMoves.collect { json ->
            when (json.optString("action")) {
                "arm" -> {
                    round = json.getInt("round")
                    startRound(json.getLong("delay"))
                    scheduledDelay = json.getLong("delay")
                }
                "tap" -> {
                    oppTimeMs = json.getLong("ms")
                    evaluateRoundIfBothReady()
                }
            }
        }
    }

    LaunchedEffect(controller) {
        controller.rematchSignals.collect {
            round = 1; s0 = 0; s1 = 0; winner = null
            startRound(1500L)
            if (controller.isBotMode || controller.isHost) {
                val d = Random.nextLong(1200L, 3200L)
                scheduledDelay = d
                if (!controller.isBotMode) {
                    controller.sendMove(JSONObject().put("action", "arm").put("delay", d).put("round", 1))
                }
            }
        }
    }

    val myScore = if (controller.myPlayerIndex == 0) s0 else s1
    val oppScore = if (controller.myPlayerIndex == 0) s1 else s0

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TurnBanner(
            controller.myPlayerIndex, controller.myPlayerIndex, winner,
            winner == null && round >= 5 && phase == "ROUND_END" && s0 == s1,
            controller.myName, controller.opponentName,
            "Raund $round/5 • $myScore : $oppScore"
        )

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(2.dp, EspressoWalnut.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    onClick = {
                        if (phase == "GO" && myTimeMs == null && winner == null) {
                            val react = (System.currentTimeMillis() - goTimeMs).coerceAtLeast(50L)
                            myTimeMs = react
                            if (!controller.isBotMode) {
                                controller.sendMove(JSONObject().put("action", "tap").put("ms", react))
                            }
                            evaluateRoundIfBothReady()
                        }
                    },
                    shape = CircleShape,
                    color = when (phase) {
                        "GO" -> ForestEmerald
                        "ROUND_END" -> BrushedBrass
                        else -> TerracottaRed
                    },
                    shadowElevation = 8.dp,
                    modifier = Modifier.size(200.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = when {
                                phase == "WAIT" -> "KUTING..."
                                phase == "GO" && myTimeMs == null -> "BOSING!"
                                phase == "GO" -> "${myTimeMs} ms\nRaqib kutilmoqda"
                                else -> "Siz: ${myTimeMs ?: "-"} ms\nRaqib: ${oppTimeMs ?: "-"} ms"
                            },
                            color = WarmIvory,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                if (phase == "ROUND_END" && round < 5 && (controller.isBotMode || controller.isHost)) {
                    Button(
                        onClick = {
                            round++
                            val d = Random.nextLong(1200L, 3000L)
                            startRound(d)
                            scheduledDelay = d
                            if (!controller.isBotMode) {
                                controller.sendMove(JSONObject().put("action", "arm").put("delay", d).put("round", round))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ForestEmerald)
                    ) {
                        Text("Keyingi raund ($round -> ${round + 1})")
                    }
                }
            }
        }
    }
}
