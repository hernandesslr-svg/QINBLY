package app.qinbly.android

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Moldura de recorte: posição (canto de cima à esquerda) e largura, em pixels dentro da foto mostrada. A altura vem da proporção. */
private data class CropBox(val x: Float, val y: Float, val w: Float)

/**
 * Tela "Recortar": a foto inteira aparece e uma moldura (arrastável pelos cantos e laterais) marca o pedaço que fica.
 * O resultado volta no mesmo formato que o resto do editor usa (proporção, zoom e posição).
 */
@Composable
internal fun QinblyCropScreen(
    uri: Uri, imageRatio: Float, initialRatio: String, initialZoom: Float, initialPanX: Float, initialPanY: Float, busy: Boolean,
    onRotateLeft: () -> Unit, onRotateRight: () -> Unit, onMirror: () -> Unit, onFlipVertical: () -> Unit,
    onCancel: () -> Unit, onSave: (String, Float, Float, Float) -> Unit
) {
    BackHandler { onCancel() }
    var ratioName by remember { mutableStateOf(initialRatio) }
    val ctx = LocalContext.current
    // Rosto da foto (se tiver): a moldura nasce em cima dele em vez de ficar no meio.
    var face by remember(uri) { mutableStateOf<Offset?>(null) }
    LaunchedEffect(uri) { face = qinblyFindFace(ctx, uri) }
    val density = LocalDensity.current
    Column(Modifier.fillMaxSize().background(Color(0xFF0B0D12)).statusBarsPadding().navigationBarsPadding()) {
        Text("Recortar", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 10.dp))
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            val areaW = with(density) { maxWidth.toPx() }
            val areaH = with(density) { maxHeight.toPx() }
            val imgW = if (areaW / areaH > imageRatio) areaH * imageRatio else areaW
            val imgH = imgW / imageRatio
            val frameRatio = qinblyRatioValue(ratioName, imageRatio)
            // Moldura maior possível (zoom 1): ocupa a altura toda da foto ou a largura toda, conforme a proporção.
            val maxW = if (imageRatio >= frameRatio) imgH * frameRatio else imgW
            val minW = maxW / 4f
            fun clampBox(x: Float, y: Float, w: Float): CropBox {
                val cw = w.coerceIn(minW, maxW)
                val ch = cw / frameRatio
                return CropBox(x.coerceIn(0f, max(0f, imgW - cw)), y.coerceIn(0f, max(0f, imgH - ch)), cw)
            }
            var box by remember(uri, ratioName, imgW, imgH, face) {
                val saved = ratioName == initialRatio && (initialZoom != 1f || initialPanX != 0f || initialPanY != 0f)
                val z = if (saved) initialZoom.coerceIn(1f, 4f) else 1f
                val px = if (saved) initialPanX else 0f
                val py = if (saved) initialPanY else 0f
                val w0 = maxW / z
                val h0 = w0 / frameRatio
                var cx = imgW / 2f - px * w0
                var cy = imgH / 2f - py * h0
                val f = face
                // Com rosto: olhos a uns 28% do topo da moldura, rosto no centro na horizontal.
                // Sem rosto achado: encosta a moldura no topo da foto, onde costuma estar a cabeça.
                if (!saved) { if (f != null) { cx = f.x * imgW; cy = f.y * imgH + 0.22f * h0 } else { cy = h0 / 2f } }
                mutableStateOf(clampBox(cx - w0 / 2f, cy - h0 / 2f, w0))
            }
            val hit = with(density) { 44.dp.toPx() }
            Box(
                Modifier.size(with(density) { imgW.toDp() }, with(density) { imgH.toDp() })
                    .pointerInput(uri, ratioName, imgW, imgH) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val b0 = box
                            val bh0 = b0.w / frameRatio
                            val p = down.position
                            // 0 nada, 1 mover, 2..5 cantos (TL TR BL BR), 6..9 laterais (L R T B)
                            var mode = 0
                            val corners = listOf(Offset(b0.x, b0.y), Offset(b0.x + b0.w, b0.y), Offset(b0.x, b0.y + bh0), Offset(b0.x + b0.w, b0.y + bh0))
                            val edges = listOf(Offset(b0.x, b0.y + bh0 / 2f), Offset(b0.x + b0.w, b0.y + bh0 / 2f), Offset(b0.x + b0.w / 2f, b0.y), Offset(b0.x + b0.w / 2f, b0.y + bh0))
                            var best = hit
                            corners.forEachIndexed { i, c -> val d = hypot(p.x - c.x, p.y - c.y); if (d < best) { best = d; mode = 2 + i } }
                            if (mode == 0) edges.forEachIndexed { i, c -> val d = hypot(p.x - c.x, p.y - c.y); if (d < best) { best = d; mode = 6 + i } }
                            if (mode == 0 && p.x in b0.x..(b0.x + b0.w) && p.y in b0.y..(b0.y + bh0)) mode = 1
                            var prevSpan = 0f
                            do {
                                val event = awaitPointerEvent()
                                val pts = event.changes.filter { it.pressed }
                                if (pts.size >= 2) {
                                    val span = hypot(pts[0].position.x - pts[1].position.x, pts[0].position.y - pts[1].position.y)
                                    if (prevSpan > 0f && span > 0f) {
                                        val cur = box; val ch = cur.w / frameRatio
                                        val nw = (cur.w * prevSpan / span).coerceIn(minW, maxW)
                                        val ncx = cur.x + cur.w / 2f; val ncy = cur.y + ch / 2f
                                        box = clampBox(ncx - nw / 2f, ncy - (nw / frameRatio) / 2f, nw)
                                    }
                                    prevSpan = span
                                } else if (pts.size == 1) {
                                    prevSpan = 0f
                                    val c = pts[0]
                                    val cur = box; val ch = cur.w / frameRatio
                                    val px = c.position.x.coerceIn(0f, imgW); val py = c.position.y.coerceIn(0f, imgH)
                                    when (mode) {
                                        1 -> { val d = c.position - c.previousPosition; box = clampBox(cur.x + d.x, cur.y + d.y, cur.w) }
                                        2, 3, 4, 5 -> {
                                            val right = mode == 3 || mode == 5; val bottom = mode == 4 || mode == 5
                                            val ax = if (right) cur.x else cur.x + cur.w
                                            val ay = if (bottom) cur.y else cur.y + ch
                                            var nw = abs(px - ax)
                                            val limW = if (right) imgW - ax else ax
                                            val limH = if (bottom) imgH - ay else ay
                                            nw = min(nw, min(limW, limH * frameRatio)).coerceIn(minW, maxW)
                                            val nh = nw / frameRatio
                                            box = clampBox(if (right) ax else ax - nw, if (bottom) ay else ay - nh, nw)
                                        }
                                        6, 7 -> {
                                            val ax = if (mode == 7) cur.x else cur.x + cur.w
                                            val cy = cur.y + ch / 2f
                                            val nw = abs(px - ax).coerceIn(minW, maxW)
                                            box = clampBox(if (mode == 7) ax else ax - nw, cy - (nw / frameRatio) / 2f, nw)
                                        }
                                        8, 9 -> {
                                            val ay = if (mode == 9) cur.y else cur.y + ch
                                            val cx = cur.x + cur.w / 2f
                                            val nh = abs(py - ay)
                                            val nw = (nh * frameRatio).coerceIn(minW, maxW)
                                            box = clampBox(cx - nw / 2f, if (mode == 9) ay else ay - nw / frameRatio, nw)
                                        }
                                    }
                                }
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } while (event.changes.any { it.pressed })
                        }
                    }
            ) {
                AsyncImage(model = uri, contentDescription = "Foto", contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                Canvas(Modifier.fillMaxSize()) {
                    val b = box; val bh = b.w / frameRatio
                    val dim = Color(0x99000000)
                    // Escurece tudo que fica fora da moldura.
                    drawRect(dim, Offset(0f, 0f), Size(size.width, b.y))
                    drawRect(dim, Offset(0f, b.y + bh), Size(size.width, size.height - b.y - bh))
                    drawRect(dim, Offset(0f, b.y), Size(b.x, bh))
                    drawRect(dim, Offset(b.x + b.w, b.y), Size(size.width - b.x - b.w, bh))
                    val sh = Color(0x66000000); val wh = Color.White
                    // Grade de terços (com sombra fininha para aparecer em foto clara).
                    for (i in 1..2) {
                        val gx = b.x + b.w * i / 3f; val gy = b.y + bh * i / 3f
                        drawLine(sh, Offset(gx, b.y), Offset(gx, b.y + bh), 3f); drawLine(wh, Offset(gx, b.y), Offset(gx, b.y + bh), 1.5f)
                        drawLine(sh, Offset(b.x, gy), Offset(b.x + b.w, gy), 3f); drawLine(wh, Offset(b.x, gy), Offset(b.x + b.w, gy), 1.5f)
                    }
                    drawRect(sh, Offset(b.x, b.y), Size(b.w, bh), style = Stroke(3.5f)); drawRect(wh, Offset(b.x, b.y), Size(b.w, bh), style = Stroke(1.5f))
                    val t = 4.dp.toPx(); val l = 24.dp.toPx(); val m = 16.dp.toPx()
                    fun handle(from: Offset, to: Offset) { drawLine(sh, from, to, t + 3f, StrokeCap.Round); drawLine(wh, from, to, t, StrokeCap.Round) }
                    // Cantos
                    handle(Offset(b.x, b.y), Offset(b.x + l, b.y)); handle(Offset(b.x, b.y), Offset(b.x, b.y + l))
                    handle(Offset(b.x + b.w, b.y), Offset(b.x + b.w - l, b.y)); handle(Offset(b.x + b.w, b.y), Offset(b.x + b.w, b.y + l))
                    handle(Offset(b.x, b.y + bh), Offset(b.x + l, b.y + bh)); handle(Offset(b.x, b.y + bh), Offset(b.x, b.y + bh - l))
                    handle(Offset(b.x + b.w, b.y + bh), Offset(b.x + b.w - l, b.y + bh)); handle(Offset(b.x + b.w, b.y + bh), Offset(b.x + b.w, b.y + bh - l))
                    // Meio de cada lado
                    handle(Offset(b.x + b.w / 2f - m, b.y), Offset(b.x + b.w / 2f + m, b.y)); handle(Offset(b.x + b.w / 2f - m, b.y + bh), Offset(b.x + b.w / 2f + m, b.y + bh))
                    handle(Offset(b.x, b.y + bh / 2f - m), Offset(b.x, b.y + bh / 2f + m)); handle(Offset(b.x + b.w, b.y + bh / 2f - m), Offset(b.x + b.w, b.y + bh / 2f + m))
                }
            }
            // Guardar o resultado: a Salvar lê a moldura atual por aqui.
            SaveBridge.current = {
                val b = box; val bh = b.w / frameRatio
                val z = (maxW / b.w).coerceIn(1f, 4f)
                val panX = -((b.x + b.w / 2f) - imgW / 2f) / b.w
                val panY = -((b.y + bh / 2f) - imgH / 2f) / bh
                onSave(ratioName, z, panX, panY)
            }
        }
        // Girar e espelhar: uma fileira em cima das proporções, com tracinhos separando.
        Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(84.dp).height(52.dp).clickable(enabled = !busy) { onRotateLeft() }, contentAlignment = Alignment.Center) { Canvas(Modifier.size(34.dp)) { drawRotateGlyph(false) } }
            Box(Modifier.width(1.dp).height(24.dp).background(Color(0xFF464852)))
            Box(Modifier.width(83.dp).height(52.dp).clickable(enabled = !busy) { onMirror() }, contentAlignment = Alignment.Center) { Canvas(Modifier.size(34.dp)) { drawFlipGlyph(false) } }
            Box(Modifier.width(83.dp).height(52.dp).clickable(enabled = !busy) { onFlipVertical() }, contentAlignment = Alignment.Center) { Canvas(Modifier.size(34.dp)) { drawFlipGlyph(true) } }
            Box(Modifier.width(1.dp).height(24.dp).background(Color(0xFF464852)))
            Box(Modifier.width(84.dp).height(52.dp).clickable(enabled = !busy) { onRotateRight() }, contentAlignment = Alignment.Center) { Canvas(Modifier.size(34.dp)) { drawRotateGlyph(true) } }
        }
        // Proporções: desenho em cima, número embaixo; a escolhida ganha só uma bordinha branca, sem fundo.
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            QINBLY_FORMATS.forEach { r ->
                val sel = ratioName == r
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Column(
                        Modifier.clip(RoundedCornerShape(12.dp))
                            .then(if (sel) Modifier.border(1.5.dp, Color.White, RoundedCornerShape(12.dp)) else Modifier)
                            .clickable(enabled = !busy) { ratioName = r }.padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Canvas(Modifier.size(34.dp)) { drawRatioGlyph(r, if (sel) Color.White else Color(0xFFAAAAB2)) }
                        Spacer(Modifier.height(5.dp))
                        Text(r, color = if (sel) Color.White else Color(0xFFAAAAB2), fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                }
            }
        }
        // Rodapé: Cancelar à esquerda e Salvar roxo à direita.
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Cancelar", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.clickable { onCancel() }.padding(vertical = 10.dp, horizontal = 2.dp))
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(QinblyBrand.Action).clickable(enabled = !busy) { SaveBridge.current() }.padding(horizontal = 26.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) { Text("Salvar", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium) }
        }
    }
}

/** Acha um rosto na foto (detector do próprio Android) e devolve o ponto entre os olhos, em fração da foto. Sem rosto, null. */
private suspend fun qinblyFindFace(context: android.content.Context, uri: Uri): Offset? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    try {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > 900) sample *= 2
        val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = android.graphics.Bitmap.Config.RGB_565 }
        val raw = context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, opts) } ?: return@withContext null
        val up = qinblyUpright(context, uri, raw)
        val even = if (up.width % 2 == 0) up else android.graphics.Bitmap.createBitmap(up, 0, 0, up.width - 1, up.height)
        val bmp = if (even.config == android.graphics.Bitmap.Config.RGB_565) even else even.copy(android.graphics.Bitmap.Config.RGB_565, false)
        val faces = arrayOfNulls<android.media.FaceDetector.Face>(4)
        val n = android.media.FaceDetector(bmp.width, bmp.height, 4).findFaces(bmp, faces)
        val best = faces.take(n).filterNotNull().filter { it.confidence() >= 0.3f }.maxByOrNull { it.eyesDistance() } ?: return@withContext null
        val pt = android.graphics.PointF(); best.getMidPoint(pt)
        Offset((pt.x / bmp.width).coerceIn(0f, 1f), (pt.y / bmp.height).coerceIn(0f, 1f))
    } catch (e: Throwable) { null }
}

/** Ponte simples: a moldura vive dentro da área medida; o botão Salvar (fora dela) chama isto. */
private object SaveBridge { var current: () -> Unit = {} }

private fun DrawScope.drawRatioGlyph(ratio: String, color: Color) {
    val s = size.minDimension; val sw = s * 0.09f
    if (ratio == "Original") {
        val w = s * 0.88f; val h = s * 0.70f; val x = (size.width - w) / 2f; val y = (size.height - h) / 2f
        drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(s * 0.1f), style = Stroke(sw))
        val p = Path().apply {
            moveTo(x + w * 0.14f, y + h * 0.84f); lineTo(x + w * 0.40f, y + h * 0.42f); lineTo(x + w * 0.58f, y + h * 0.68f)
            lineTo(x + w * 0.70f, y + h * 0.52f); lineTo(x + w * 0.88f, y + h * 0.84f); close()
        }
        drawPath(p, color, style = Fill)
        drawCircle(color, s * 0.06f, Offset(x + w * 0.74f, y + h * 0.28f))
        return
    }
    val (a, b) = when (ratio) { "1:1" -> 1f to 1f; "4:5" -> 4f to 5f; "3:4" -> 3f to 4f; "4:3" -> 4f to 3f; "9:16" -> 9f to 16f; "16:9" -> 16f to 9f; else -> 1f to 1f }
    val k = (s * 0.84f) / max(a, b)
    val w = a * k; val h = b * k
    drawRoundRect(color, Offset((size.width - w) / 2f, (size.height - h) / 2f), Size(w, h), CornerRadius(s * 0.07f), style = Stroke(sw))
}

/** Girar: seta circular aberta com a ponta em cima; a da esquerda gira pro outro lado (espelho da direita). */
private fun DrawScope.drawRotateGlyph(right: Boolean) {
    val s = size.minDimension; val sw = s * 0.085f; val white = Color.White
    val doDraw: DrawScope.() -> Unit = {
        val cx = size.width / 2f; val cy = size.height / 2f; val r = s * 0.36f
        // arco de 275°, aberto em cima à esquerda; a ponta fica no fim do arco
        drawArc(white, -60f, 275f, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(sw, cap = StrokeCap.Round))
        val ang = Math.toRadians(-60.0)
        val px = cx + r * Math.cos(ang).toFloat(); val py = cy + r * Math.sin(ang).toFloat()
        val tx = Math.sin(ang).toFloat(); val ty = (-Math.cos(ang)).toFloat()
        val nx = -ty; val ny = tx; val L = s * 0.17f
        val head = Path().apply {
            moveTo(px + tx * L * 0.9f, py + ty * L * 0.9f); lineTo(px - nx * L, py - ny * L); lineTo(px + nx * L, py + ny * L); close()
        }
        drawPath(head, white, style = Fill)
    }
    if (right) scale(-1f, 1f, Offset(size.width / 2f, size.height / 2f)) { doDraw() } else doDraw()
}

/** Espelhar: dois triângulos virados um pro outro com uma linha no meio (de lado, ou de cima pra baixo). */
private fun DrawScope.drawFlipGlyph(vertical: Boolean) {
    val s = size.minDimension; val sw = s * 0.085f; val white = Color.White
    val cx = size.width / 2f; val cy = size.height / 2f
    if (!vertical) {
        drawLine(white, Offset(cx, s * 0.12f), Offset(cx, s * 0.88f), sw)
        drawPath(Path().apply { moveTo(cx - s * 0.46f, cy - s * 0.24f); lineTo(cx - s * 0.46f, cy + s * 0.24f); lineTo(cx - s * 0.10f, cy); close() }, white, style = Fill)
        drawPath(Path().apply { moveTo(cx + s * 0.46f, cy - s * 0.24f); lineTo(cx + s * 0.46f, cy + s * 0.24f); lineTo(cx + s * 0.10f, cy); close() }, white, style = Fill)
    } else {
        drawLine(white, Offset(s * 0.12f, cy), Offset(s * 0.88f, cy), sw)
        drawPath(Path().apply { moveTo(cx - s * 0.24f, cy - s * 0.46f); lineTo(cx + s * 0.24f, cy - s * 0.46f); lineTo(cx, cy - s * 0.10f); close() }, white, style = Fill)
        drawPath(Path().apply { moveTo(cx - s * 0.24f, cy + s * 0.46f); lineTo(cx + s * 0.24f, cy + s * 0.46f); lineTo(cx, cy + s * 0.10f); close() }, white, style = Fill)
    }
}
