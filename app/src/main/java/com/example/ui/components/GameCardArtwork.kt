package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.model.GameId
import com.example.model.GameInfo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders each of the 20 game cards with its real studio tabletop photograph backdrop
 * layered under bespoke, physical-style Canvas artwork (zero neon, realistic shadows & wood/stone/felt).
 */
@Composable
fun GameCardArtwork(
    game: GameInfo,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Image(
            painter = painterResource(id = game.backdrop.drawableRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.08f),
                            Color.Black.copy(alpha = 0.34f)
                        )
                    )
                )
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawGameEmblem(game.id)
        }
    }
}

private fun DrawScope.drawGameEmblem(id: GameId) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val r = minOf(w, h) * 0.36f

    val ivory = Color(0xFFF6EFE2)
    val ivoryShadow = Color(0xFFCBBBA4)
    val walnut = Color(0xFF2D1E15)
    val terracotta = Color(0xFFB54130)
    val brass = Color(0xFFC49234)
    val emerald = Color(0xFF1F6B4E)
    val slate = Color(0xFF2E5B82)

    when (id) {
        GameId.TIC_TAC_TOE -> {
            // Carved grid lines
            val g = r * 1.15f
            val step = (g * 2f) / 3f
            val lineCol = Color(0xFFF3E9D8).copy(alpha = 0.85f)
            for (i in 1..2) {
                val x = cx - g + step * i
                drawLine(lineCol, Offset(x, cy - g), Offset(x, cy + g), strokeWidth = 4f, cap = StrokeCap.Round)
                val y = cy - g + step * i
                drawLine(lineCol, Offset(cx - g, y), Offset(cx + g, y), strokeWidth = 4f, cap = StrokeCap.Round)
            }
            // X top-left
            val xCx = cx - g + step * 0.5f
            val xCy = cy - g + step * 0.5f
            val d = step * 0.25f
            drawLine(terracotta, Offset(xCx - d, xCy - d), Offset(xCx + d, xCy + d), 7f, StrokeCap.Round)
            drawLine(terracotta, Offset(xCx + d, xCy - d), Offset(xCx - d, xCy + d), 7f, StrokeCap.Round)
            // O center
            drawCircle(ivory, radius = d * 1.15f, center = Offset(cx, cy), style = Stroke(width = 7f))
            // X bottom-right
            val x2x = cx + g - step * 0.5f
            val x2y = cy + g - step * 0.5f
            drawLine(terracotta, Offset(x2x - d, x2y - d), Offset(x2x + d, x2y + d), 7f, StrokeCap.Round)
            drawLine(terracotta, Offset(x2x + d, x2y - d), Offset(x2x - d, x2y + d), 7f, StrokeCap.Round)
        }
        GameId.CONNECT_FOUR -> {
            // Upright wooden rack with discs
            val bw = r * 2.1f
            val bh = r * 1.65f
            drawRoundRect(
                color = Color(0xFF3E291C),
                topLeft = Offset(cx - bw / 2, cy - bh / 2),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(14f, 14f)
            )
            val cols = 4
            val rows = 3
            val cellW = bw / cols
            val cellH = bh / rows
            val discR = minOf(cellW, cellH) * 0.34f
            for (row in 0 until rows) {
                for (col in 0 until cols) {
                    val px = cx - bw / 2 + cellW * (col + 0.5f)
                    val py = cy - bh / 2 + cellH * (row + 0.5f)
                    val colr = when {
                        (row == 2 && col in 0..2) || (row == 1 && col == 1) -> terracotta
                        (row == 1 && col == 0) || (row == 2 && col == 3) || (row == 0 && col == 1) -> brass
                        else -> Color(0xFF23160E)
                    }
                    drawCircle(colr, discR, Offset(px, py))
                }
            }
        }
        GameId.CHECKERS -> {
            val sz = r * 2.0f
            val half = sz / 2f
            val cSz = sz / 4f
            for (rr in 0 until 4) {
                for (cc in 0 until 4) {
                    val dark = (rr + cc) % 2 == 1
                    drawRect(
                        color = if (dark) walnut else ivory,
                        topLeft = Offset(cx - half + cc * cSz, cy - half + rr * cSz),
                        size = Size(cSz, cSz)
                    )
                }
            }
            // Two physical wooden checker pieces
            drawShadedDisc(Offset(cx - cSz * 0.5f, cy - cSz * 0.5f), cSz * 0.38f, terracotta, Color(0xFF7B2318))
            drawShadedDisc(Offset(cx + cSz * 0.5f, cy + cSz * 0.5f), cSz * 0.38f, ivory, ivoryShadow)
        }
        GameId.CHESS -> {
            // Classic chess crown / king silhouette with wood base
            val p = Path().apply {
                moveTo(cx - r * 0.7f, cy + r * 0.85f)
                lineTo(cx + r * 0.7f, cy + r * 0.85f)
                lineTo(cx + r * 0.55f, cy + r * 0.45f)
                lineTo(cx + r * 0.85f, cy - r * 0.35f)
                lineTo(cx + r * 0.32f, cy + r * 0.05f)
                lineTo(cx, cy - r * 0.75f)
                lineTo(cx - r * 0.32f, cy + r * 0.05f)
                lineTo(cx - r * 0.85f, cy - r * 0.35f)
                lineTo(cx - r * 0.55f, cy + r * 0.45f)
                close()
            }
            drawPath(p, color = Color.Black.copy(alpha = 0.28f))
            drawPath(
                p,
                brush = Brush.verticalGradient(listOf(ivory, ivoryShadow))
            )
            drawCircle(brass, r * 0.14f, Offset(cx, cy - r * 0.85f))
        }
        GameId.REVERSI -> {
            drawShadedDisc(Offset(cx - r * 0.45f, cy - r * 0.35f), r * 0.48f, walnut, Color(0xFF140D09))
            drawShadedDisc(Offset(cx + r * 0.45f, cy - r * 0.35f), r * 0.48f, ivory, ivoryShadow)
            drawShadedDisc(Offset(cx - r * 0.45f, cy + r * 0.45f), r * 0.48f, ivory, ivoryShadow)
            drawShadedDisc(Offset(cx + r * 0.45f, cy + r * 0.45f), r * 0.48f, walnut, Color(0xFF140D09))
        }
        GameId.BATTLESHIP -> {
            // Nautical radar & ship hull
            drawCircle(Color(0xFF1E3A54).copy(alpha = 0.85f), r * 1.05f, Offset(cx, cy))
            drawCircle(ivory.copy(alpha = 0.45f), r * 1.05f, Offset(cx, cy), style = Stroke(3f))
            drawCircle(ivory.copy(alpha = 0.35f), r * 0.65f, Offset(cx, cy), style = Stroke(2f))
            drawLine(ivory.copy(alpha = 0.35f), Offset(cx - r, cy), Offset(cx + r, cy), 2f)
            drawLine(ivory.copy(alpha = 0.35f), Offset(cx, cy - r), Offset(cx, cy + r), 2f)
            // Stylized ship silhouette
            val ship = Path().apply {
                moveTo(cx - r * 0.68f, cy + r * 0.18f)
                lineTo(cx + r * 0.68f, cy + r * 0.18f)
                lineTo(cx + r * 0.48f, cy + r * 0.46f)
                lineTo(cx - r * 0.48f, cy + r * 0.46f)
                close()
            }
            drawPath(ship, ivory)
            drawRect(ivory, Offset(cx - r * 0.28f, cy - r * 0.14f), Size(r * 0.5f, r * 0.32f))
            drawCircle(terracotta, r * 0.14f, Offset(cx + r * 0.42f, cy - r * 0.36f))
        }
        GameId.DOTS_AND_BOXES -> {
            val s = r * 0.72f
            drawRect(terracotta.copy(alpha = 0.55f), Offset(cx - s, cy - s), Size(s, s))
            drawLine(ivory, Offset(cx - s, cy - s), Offset(cx + s, cy - s), 5f)
            drawLine(ivory, Offset(cx - s, cy - s), Offset(cx - s, cy + s), 5f)
            drawLine(ivory, Offset(cx - s, cy), Offset(cx + s, cy), 5f)
            drawLine(ivory, Offset(cx, cy - s), Offset(cx, cy + s), 5f)
            for (dy in -1..1) {
                for (dx in -1..1) {
                    drawCircle(ivory, 6.5f, Offset(cx + dx * s, cy + dy * s))
                }
            }
        }
        GameId.MANKALA -> {
            val bw = r * 2.3f
            val bh = r * 1.1f
            drawRoundRect(
                color = Color(0xFF4C301E),
                topLeft = Offset(cx - bw / 2, cy - bh / 2),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(24f, 24f)
            )
            for (i in -1..1) {
                val px = cx + i * (bw * 0.25f)
                drawCircle(Color(0xFF26160D), r * 0.21f, Offset(px, cy - bh * 0.22f))
                drawCircle(Color(0xFF26160D), r * 0.21f, Offset(px, cy + bh * 0.22f))
                drawCircle(brass, 5.5f, Offset(px - 4f, cy - bh * 0.22f))
                drawCircle(ivory, 5f, Offset(px + 5f, cy + bh * 0.22f))
            }
        }
        GameId.GOMOKU -> {
            val s = r * 0.55f
            for (i in -1..1) {
                drawLine(Color(0xFFE7D8C1).copy(alpha = 0.8f), Offset(cx - r, cy + i * s), Offset(cx + r, cy + i * s), 2.5f)
                drawLine(Color(0xFFE7D8C1).copy(alpha = 0.8f), Offset(cx + i * s, cy - r), Offset(cx + i * s, cy + r), 2.5f)
            }
            drawShadedDisc(Offset(cx - s, cy - s), r * 0.22f, walnut, Color.Black)
            drawShadedDisc(Offset(cx, cy), r * 0.22f, walnut, Color.Black)
            drawShadedDisc(Offset(cx + s, cy + s), r * 0.22f, walnut, Color.Black)
            drawShadedDisc(Offset(cx + s, cy - s), r * 0.22f, ivory, ivoryShadow)
            drawShadedDisc(Offset(cx - s, cy + s), r * 0.22f, ivory, ivoryShadow)
        }
        GameId.NIM -> {
            val stoneW = r * 0.32f
            val stoneH = r * 0.24f
            for (row in 0..2) {
                val count = row + 2
                val y = cy - r * 0.55f + row * (stoneH * 1.55f)
                val startX = cx - ((count - 1) * stoneW * 1.15f) / 2f
                for (i in 0 until count) {
                    drawRoundRect(
                        color = if (row == 1) brass else ivory,
                        topLeft = Offset(startX + i * stoneW * 1.15f - stoneW / 2, y),
                        size = Size(stoneW, stoneH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
        }
        GameId.HEX -> {
            val hexR = r * 0.38f
            val offsets = listOf(
                Offset(0f, 0f),
                Offset(-hexR * 1.65f, 0f),
                Offset(hexR * 1.65f, 0f),
                Offset(-hexR * 0.82f, -hexR * 1.42f),
                Offset(hexR * 0.82f, -hexR * 1.42f),
                Offset(-hexR * 0.82f, hexR * 1.42f),
                Offset(hexR * 0.82f, hexR * 1.42f)
            )
            offsets.forEachIndexed { idx, off ->
                val fill = when (idx) {
                    0, 3, 6 -> terracotta
                    1, 4 -> slate
                    else -> ivory
                }
                drawHexagon(Offset(cx + off.x, cy + off.y), hexR * 0.88f, fill)
            }
        }
        GameId.DOMINO -> {
            val dw = r * 0.9f
            val dh = r * 1.65f
            drawRoundRect(ivory, Offset(cx - dw / 2, cy - dh / 2), Size(dw, dh), CornerRadius(14f, 14f))
            drawLine(walnut, Offset(cx - dw * 0.36f, cy), Offset(cx + dw * 0.36f, cy), 4f)
            drawCircle(walnut, 6f, Offset(cx - dw * 0.2f, cy - dh * 0.28f))
            drawCircle(walnut, 6f, Offset(cx + dw * 0.2f, cy - dh * 0.16f))
            drawCircle(terracotta, 6.5f, Offset(cx, cy + dh * 0.24f))
            drawCircle(terracotta, 6.5f, Offset(cx - dw * 0.2f, cy + dh * 0.13f))
            drawCircle(terracotta, 6.5f, Offset(cx + dw * 0.2f, cy + dh * 0.35f))
        }
        GameId.MEMORY_DUEL -> {
            val cw = r * 0.82f
            val ch = r * 1.15f
            drawRoundRect(Color(0xFF8C2D20), Offset(cx - cw * 0.95f, cy - ch * 0.58f), Size(cw, ch), CornerRadius(12f, 12f))
            drawRoundRect(ivory, Offset(cx + cw * 0.05f, cy - ch * 0.42f), Size(cw, ch), CornerRadius(12f, 12f))
            drawCircle(brass, r * 0.22f, Offset(cx + cw * 0.46f, cy + ch * 0.15f))
        }
        GameId.MINESWEEPER_DUEL -> {
            val s = r * 0.7f
            for (rr in 0..1) {
                for (cc in 0..1) {
                    drawRoundRect(
                        color = if (rr == 0 && cc == 1) Color(0xFFDCD3C4) else Color(0xFF4B555D),
                        topLeft = Offset(cx - s + cc * s * 1.05f, cy - s + rr * s * 1.05f),
                        size = Size(s * 0.95f, s * 0.95f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }
            // Flag
            val fx = cx - s * 0.5f
            val fy = cy - s * 0.5f
            drawLine(ivory, Offset(fx, fy - 12f), Offset(fx, fy + 14f), 3.5f)
            val flag = Path().apply {
                moveTo(fx, fy - 12f)
                lineTo(fx + 18f, fy - 4f)
                lineTo(fx, fy + 4f)
                close()
            }
            drawPath(flag, terracotta)
        }
        GameId.DICE_DUEL -> {
            val ds = r * 1.05f
            drawRoundRect(ivory, Offset(cx - ds * 0.88f, cy - ds * 0.65f), Size(ds, ds), CornerRadius(16f, 16f))
            drawRoundRect(Color(0xFFEDE2CE), Offset(cx - ds * 0.1f, cy - ds * 0.25f), Size(ds, ds), CornerRadius(16f, 16f))
            drawCircle(walnut, 5.5f, Offset(cx - ds * 0.58f, cy - ds * 0.35f))
            drawCircle(walnut, 5.5f, Offset(cx - ds * 0.22f, cy + ds * 0.05f))
            drawCircle(terracotta, 6.5f, Offset(cx + ds * 0.4f, cy + ds * 0.25f))
        }
        GameId.AIR_HOCKEY -> {
            val rw = r * 2.2f
            val rh = r * 1.35f
            drawRoundRect(Color(0xFFF3EFE8), Offset(cx - rw / 2, cy - rh / 2), Size(rw, rh), CornerRadius(18f, 18f))
            drawLine(terracotta.copy(alpha = 0.6f), Offset(cx, cy - rh / 2), Offset(cx, cy + rh / 2), 4f)
            drawCircle(terracotta.copy(alpha = 0.5f), r * 0.32f, Offset(cx, cy), style = Stroke(3f))
            drawShadedDisc(Offset(cx - rw * 0.26f, cy), r * 0.26f, slate, Color(0xFF1A344B))
            drawShadedDisc(Offset(cx + rw * 0.12f, cy + 6f), r * 0.18f, walnut, Color.Black)
        }
        GameId.TABLE_TENNIS -> {
            drawShadedDisc(Offset(cx - r * 0.2f, cy - r * 0.1f), r * 0.68f, terracotta, Color(0xFF7B2318))
            drawRect(Color(0xFFC59B6D), Offset(cx - r * 0.3f, cy + r * 0.5f), Size(r * 0.2f, r * 0.55f))
            drawShadedDisc(Offset(cx + r * 0.65f, cy - r * 0.35f), r * 0.24f, ivory, ivoryShadow)
        }
        GameId.FINGER_SOCCER -> {
            drawCircle(ivory.copy(alpha = 0.7f), r * 0.6f, Offset(cx, cy), style = Stroke(3f))
            drawLine(ivory.copy(alpha = 0.7f), Offset(cx - r * 1.1f, cy), Offset(cx + r * 1.1f, cy), 3f)
            drawShadedDisc(Offset(cx, cy), r * 0.34f, ivory, ivoryShadow)
            drawCircle(walnut, r * 0.13f, Offset(cx, cy))
        }
        GameId.ARTILLERY_DUEL -> {
            // Hill silhouette + cannon barrel
            val hill = Path().apply {
                moveTo(cx - r * 1.2f, cy + r * 0.85f)
                quadraticTo(cx - r * 0.3f, cy + r * 0.1f, cx + r * 1.2f, cy + r * 0.85f)
                close()
            }
            drawPath(hill, emerald)
            drawLine(walnut, Offset(cx - r * 0.4f, cy + r * 0.35f), Offset(cx + r * 0.25f, cy - r * 0.25f), 14f, StrokeCap.Round)
            drawCircle(brass, r * 0.22f, Offset(cx - r * 0.42f, cy + r * 0.4f))
            drawCircle(terracotta, r * 0.14f, Offset(cx + r * 0.55f, cy - r * 0.5f))
        }
        GameId.REFLEX_DUEL -> {
            drawCircle(ivory, r * 0.9f, Offset(cx, cy))
            drawCircle(terracotta, r * 0.62f, Offset(cx, cy))
            drawCircle(ivory, r * 0.34f, Offset(cx, cy))
            drawCircle(brass, r * 0.15f, Offset(cx, cy))
        }
    }
}

private fun DrawScope.drawShadedDisc(center: Offset, radius: Float, light: Color, dark: Color) {
    drawCircle(Color.Black.copy(alpha = 0.25f), radius, Offset(center.x + 2f, center.y + 4f))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(light, dark),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
            radius = radius * 1.3f
        ),
        radius = radius,
        center = center
    )
}

private fun DrawScope.drawHexagon(center: Offset, radius: Float, color: Color) {
    val path = Path()
    for (i in 0 until 6) {
        val angle = (PI / 3.0 * i) - PI / 6.0
        val px = center.x + (radius * cos(angle)).toFloat()
        val py = center.y + (radius * sin(angle)).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path, color)
}
