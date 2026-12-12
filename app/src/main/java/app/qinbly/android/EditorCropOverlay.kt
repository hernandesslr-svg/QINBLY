package app.qinbly.android

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Pedaço da moldura que a pessoa está puxando, em pixels dentro do quadro (0,0 = canto de cima à esquerda do quadro). */
private data class EdBox(val x: Float, val y: Float, val w: Float, val h: Float)

/**
 * Moldura de recorte que fica por cima da foto no editor (esboço aprovado): cobre a foto inteira, com grade de terços e cantos.
 * Dá para puxar pelas 4 laterais e pelos 4 cantos para diminuir (a proporção se mantém); ao soltar, a foto dá zoom para
 * preencher o quadro com o pedaço que ficou dentro da moldura. O zoom de pinça NÃO passa por aqui: ele é da foto (camada de gestos).
 * Só pega o toque quando o dedo cai em cima de uma lateral ou canto; o resto passa para o gesto de mover/dar zoom na foto.
 */
@Composable
internal fun QinblyEditorCropOverlay(
    frame: QinblyFrameRect, ux: Float, imageRatio: Float, frameRatio: Float,
    zoom: Float, panX: Float, panY: Float, onChange: (Float, Float, Float) -> Unit
) {
    if (frame.w <= 0f || frame.h <= 0f) return
    var box by remember { mutableStateOf<EdBox?>(null) }
    val zoomNow by rememberUpdatedState(zoom)
    val panXNow by rememberUpdatedState(panX)
    val panYNow by rememberUpdatedState(panY)
    val change by rememberUpdatedState(onChange)
    Box(
        Modifier.fillMaxSize().pointerInput(frame, imageRatio, frameRatio) {
            val cornerHit = 34.dp.toPx(); val edgeHit = 22.dp.toPx()
            val aspect = frame.w / frame.h
            val minW = frame.w / 4f
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val p = Offset(down.position.x - frame.left, down.position.y - frame.top)
                val b0 = box ?: EdBox(0f, 0f, frame.w, frame.h)
                // 0 nada, 2..5 cantos (TL TR BL BR), 6..9 laterais (L R T B)
                var mode = 0
                val corners = listOf(Offset(b0.x, b0.y), Offset(b0.x + b0.w, b0.y), Offset(b0.x, b0.y + b0.h), Offset(b0.x + b0.w, b0.y + b0.h))
                var best = cornerHit
                corners.forEachIndexed { i, c -> val d = hypot(p.x - c.x, p.y - c.y); if (d < best) { best = d; mode = 2 + i } }
                if (mode == 0) {
                    val inY = p.y in (b0.y - edgeHit)..(b0.y + b0.h + edgeHit); val inX = p.x in (b0.x - edgeHit)..(b0.x + b0.w + edgeHit)
                    var bd = edgeHit
                    if (inY) { val d = abs(p.x - b0.x); if (d < bd) { bd = d; mode = 6 }; val d2 = abs(p.x - (b0.x + b0.w)); if (d2 < bd) { bd = d2; mode = 7 } }
                    if (inX) { val d = abs(p.y - b0.y); if (d < bd) { bd = d; mode = 8 }; val d2 = abs(p.y - (b0.y + b0.h)); if (d2 < bd) { bd = d2; mode = 9 } }
                }
                if (mode == 0) return@awaitEachGesture // não é comigo: o gesto da foto cuida
                down.consume()
                var cur = b0
                fun clampBox(x: Float, y: Float, w: Float): EdBox {
                    val cw = w.coerceIn(minW, frame.w); val ch = cw / aspect
                    return EdBox(x.coerceIn(0f, max(0f, frame.w - cw)), y.coerceIn(0f, max(0f, frame.h - ch)), cw, ch)
                }
                do {
                    val event = awaitPointerEvent()
                    val c = event.changes.firstOrNull { it.id == down.id }
                    if (c != null && c.pressed) {
                        val px = (c.position.x - frame.left).coerceIn(0f, frame.w); val py = (c.position.y - frame.top).coerceIn(0f, frame.h)
                        when (mode) {
                            2, 3, 4, 5 -> {
                                val right = mode == 3 || mode == 5; val bottom = mode == 4 || mode == 5
                                val ax = if (right) cur.x else cur.x + cur.w; val ay = if (bottom) cur.y else cur.y + cur.h
                                val limW = if (right) frame.w - ax else ax; val limH = if (bottom) frame.h - ay else ay
                                val nw = min(abs(px - ax), min(limW, limH * aspect)).coerceIn(minW, frame.w); val nh = nw / aspect
                                cur = clampBox(if (right) ax else ax - nw, if (bottom) ay else ay - nh, nw)
                            }
                            6, 7 -> {
                                val ax = if (mode == 7) cur.x else cur.x + cur.w
                                val nw = abs(px - ax).coerceIn(minW, frame.w)
                                cur = clampBox(if (mode == 7) ax else ax - nw, cur.y + cur.h / 2f - (nw / aspect) / 2f, nw)
                            }
                            else -> {
                                val ay = if (mode == 9) cur.y else cur.y + cur.h
                                val nw = (abs(py - ay) * aspect).coerceIn(minW, frame.w)
                                cur = clampBox(cur.x + cur.w / 2f - nw / 2f, if (mode == 9) ay else ay - nw / aspect, nw)
                            }
                        }
                        box = cur
                        c.consume()
                    }
                } while (event.changes.any { it.pressed })
                // Soltou: a foto dá zoom para o pedaço de dentro da moldura encher o quadro.
                val b = cur
                if (b.w < frame.w - 1f) {
                    val z0 = zoomNow
                    val factor = qinblyFitFactor(imageRatio, frameRatio)
                    val nz = (z0 * frame.w / b.w).coerceIn(min(factor, 1f), 6f)
                    val f = nz / z0
                    val nx = -f * ((b.x + b.w / 2f) - frame.w / 2f - panXNow * frame.w) / frame.w
                    val ny = -f * ((b.y + b.h / 2f) - frame.h / 2f - panYNow * frame.h) / frame.h
                    val lim = qinblyMaxPan(imageRatio, frameRatio, nz)
                    change(nz, nx.coerceIn(-lim.first, lim.first), ny.coerceIn(-lim.second, lim.second))
                }
                box = null
            }
        }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val fl = frame.left; val ft = frame.top
            val b = box ?: EdBox(0f, 0f, frame.w, frame.h)
            val l = fl + b.x; val t = ft + b.y; val r = l + b.w; val bt = t + b.h
            val white = Color.White; val shadow = Color(0x66000000)
            if (box != null) {
                val dim = Color(0x99000000)
                drawRect(dim, Offset(fl, ft), Size(frame.w, b.y))
                drawRect(dim, Offset(fl, bt), Size(frame.w, ft + frame.h - bt))
                drawRect(dim, Offset(fl, t), Size(b.x, b.h))
                drawRect(dim, Offset(r, t), Size(fl + frame.w - r, b.h))
            }
            val grid = Color(0x99FFFFFF)
            for (i in 1..2) {
                drawLine(grid, Offset(l + b.w * i / 3f, t), Offset(l + b.w * i / 3f, bt), 0.5.dp.toPx())
                drawLine(grid, Offset(l, t + b.h * i / 3f), Offset(r, t + b.h * i / 3f), 0.5.dp.toPx())
            }
            drawRect(shadow, Offset(l, t), Size(b.w, b.h), style = Stroke(2.5.dp.toPx()))
            drawRect(white, Offset(l, t), Size(b.w, b.h), style = Stroke(1.5.dp.toPx()))
            val len = 22f * ux * density; val sw = 3.dp.toPx()
            fun br(from: Offset, to: Offset) { drawLine(shadow, from, to, sw + 1.5.dp.toPx(), StrokeCap.Round); drawLine(white, from, to, sw, StrokeCap.Round) }
            br(Offset(l, t), Offset(l + len, t)); br(Offset(l, t), Offset(l, t + len))
            br(Offset(r, t), Offset(r - len, t)); br(Offset(r, t), Offset(r, t + len))
            br(Offset(l, bt), Offset(l + len, bt)); br(Offset(l, bt), Offset(l, bt - len))
            br(Offset(r, bt), Offset(r - len, bt)); br(Offset(r, bt), Offset(r, bt - len))
        }
    }
}
