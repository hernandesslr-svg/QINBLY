package app.qinbly.android

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Handler
import android.os.Looper
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/**
 * Monta a colagem da câmera: 2 fotos (uma em cima da outra) ou 4 fotos (grade 2x2), em 1080x1920.
 * Cada foto aparece inteira no quadro, com uma fresta branca entre elas.
 * O arquivo novo volta em [onDone] na thread principal (null se der erro).
 */
internal fun qinblyBuildCollage(context: Context, photos: List<Uri>, onDone: (Uri?) -> Unit) {
    val main = Handler(Looper.getMainLooper())
    Thread {
        var result: Uri? = null
        try {
            val w = 1080
            val h = 1920
            val gap = 8f
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(Color.WHITE)
            val cols = if (photos.size >= 4) 2 else 1
            val rows = if (photos.size >= 4) 2 else photos.size.coerceAtLeast(1)
            val cellW = (w - gap * (cols - 1)) / cols
            val cellH = (h - gap * (rows - 1)) / rows
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            photos.take(cols * rows).forEachIndexed { index, uri ->
                val bmp = fxLoadUpright(context, uri)
                val col = index % cols
                val row = index / cols
                val left = col * (cellW + gap)
                val top = row * (cellH + gap)
                // Foto inteira no quadro (nada cortado), com fundo preto onde sobrar.
                val scale = min(cellW / bmp.width, cellH / bmp.height)
                val dw = bmp.width * scale; val dh = bmp.height * scale
                val cx = left + cellW / 2f; val cy = top + cellH / 2f
                canvas.save()
                canvas.clipRect(RectF(left, top, left + cellW, top + cellH))
                canvas.drawRect(RectF(left, top, left + cellW, top + cellH), Paint().apply { color = Color.BLACK })
                canvas.drawBitmap(bmp, null, RectF(cx - dw / 2f, cy - dh / 2f, cx + dw / 2f, cy + dh / 2f), paint)
                canvas.restore()
                bmp.recycle()
            }
            val file = File(context.cacheDir, "qinbly-collage-${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out.compress(Bitmap.CompressFormat.JPEG, 93, it) }
            out.recycle()
            result = Uri.fromFile(file)
        } catch (_: Throwable) { }
        main.post { onDone(result) }
    }.start()
}


private fun collageGrid(cols: Int, rows: Int): List<RectF> =
    (0 until cols * rows).map { RectF((it % cols).toFloat() / cols, (it / cols).toFloat() / rows, (it % cols + 1f) / cols, (it / cols + 1f) / rows) }

/** Linha de [n] quadros lado a lado ocupando a faixa vertical [top, bottom]. */
private fun collageRow(n: Int, top: Float, bottom: Float): List<RectF> = (0 until n).map { RectF(it.toFloat() / n, top, (it + 1f) / n, bottom) }

/**
 * Modelos de colagem (quadros em frações da tela), de 2 a 6 fotos. O editor mostra só os modelos que têm
 * a mesma quantidade de quadros que de fotos escolhidas. O índice 3 (2x2) é o modelo padrão.
 */
internal val QINBLY_COLLAGE_LAYOUTS: List<List<RectF>> = listOf(
    collageGrid(2, 1),                                                                  // 0: 2 lado a lado
    collageGrid(1, 2),                                                                  // 1: 2 empilhadas
    listOf(RectF(0f, 0f, .5f, 1f), RectF(.5f, 0f, 1f, .5f), RectF(.5f, .5f, 1f, 1f)),   // 2: 1 grande + 2
    collageGrid(2, 2),                                                                  // 3: 4 (2x2)
    collageGrid(3, 1),                                                                  // 4: 3 em colunas
    collageGrid(1, 3),                                                                  // 5: 3 em linhas
    listOf(RectF(0f, 0f, 1f, .5f)) + collageRow(3, .5f, 1f),                            // 6: 1 grande em cima + 3
    collageRow(2, 0f, .5f) + collageRow(3, .5f, 1f),                                    // 7: 2 em cima + 3 embaixo
    collageRow(3, 0f, .5f) + collageRow(2, .5f, 1f),                                    // 8: 3 em cima + 2 embaixo
    collageGrid(2, 3),                                                                  // 9: 6 (2 colunas)
    collageGrid(3, 2)                                                                   // 10: 6 (3 colunas)
)

/** Fresta branca entre os quadros da colagem, em pixels da imagem final (1080 de largura). Fina de propósito. */
internal const val QINBLY_COLLAGE_GAP = 4f

/** Quanto a foto pode andar para cada lado dentro do quadro (fração do tamanho do quadro), com a foto inteira no quadro e [zoom] aplicado. */
internal fun qinblyCollageMaxPan(imageRatio: Float, cellW: Float, cellH: Float, zoom: Float): Pair<Float, Float> {
    if (cellW <= 0f || cellH <= 0f || imageRatio <= 0f) return 0f to 0f
    // Base = foto INTEIRA dentro do quadro (nada cortado); o zoom aproxima a partir daí.
    val fitW = if (imageRatio > cellW / cellH) cellW else cellH * imageRatio
    val fitH = if (imageRatio > cellW / cellH) cellW / imageRatio else cellH
    return max(0f, (fitW * zoom - cellW) / 2f) / cellW to max(0f, (fitH * zoom - cellH) / 2f) / cellH
}

/** Zoom e posição de uma foto dentro do quadro da colagem (posição como fração do quadro). */
internal data class QinblyCollageShot(val zoom: Float = 1f, val panX: Float = 0f, val panY: Float = 0f)

/** Monta a colagem do editor no modelo [layout] com uma foto por quadro (com o zoom e a posição de cada uma), em 1080x1920. */
internal fun qinblyBuildCollageLayout(context: Context, layout: Int, photos: List<Uri>, shots: List<QinblyCollageShot>, onDone: (Uri?) -> Unit) {
    val main = Handler(Looper.getMainLooper())
    Thread {
        var result: Uri? = null
        try {
            val w = 1080
            val h = 1920
            val gap = QINBLY_COLLAGE_GAP
            val cells = QINBLY_COLLAGE_LAYOUTS[layout.coerceIn(0, QINBLY_COLLAGE_LAYOUTS.lastIndex)]
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val bg = Paint().apply { color = Color.BLACK }
            cells.forEachIndexed { i, c ->
                val bmp = fxLoadUpright(context, photos[i.coerceAtMost(photos.lastIndex)])
                val shot = shots.getOrNull(i) ?: QinblyCollageShot()
                val dst = RectF(c.left * w + gap / 2, c.top * h + gap / 2, c.right * w - gap / 2, c.bottom * h - gap / 2)
                val z = shot.zoom.coerceIn(1f, 6f)
                // Foto inteira dentro do quadro (sem cortar); o zoom aproxima e a posição vem do arrastar.
                val scale = min(dst.width() / bmp.width, dst.height() / bmp.height) * z
                val lim = qinblyCollageMaxPan(bmp.width.toFloat() / bmp.height, dst.width(), dst.height(), z)
                val cx = dst.centerX() + shot.panX.coerceIn(-lim.first, lim.first) * dst.width()
                val cy = dst.centerY() + shot.panY.coerceIn(-lim.second, lim.second) * dst.height()
                val dw = bmp.width * scale; val dh = bmp.height * scale
                canvas.save()
                canvas.clipRect(dst)
                canvas.drawRect(dst, bg)
                canvas.drawBitmap(bmp, null, RectF(cx - dw / 2f, cy - dh / 2f, cx + dw / 2f, cy + dh / 2f), paint)
                canvas.restore()
                bmp.recycle()
            }
            val file = File(context.cacheDir, "qinbly-collage-${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out.compress(Bitmap.CompressFormat.JPEG, 93, it) }
            out.recycle()
            result = Uri.fromFile(file)
        } catch (_: Throwable) { }
        main.post { onDone(result) }
    }.start()
}

/** Um quadro da colagem: a foto é livre (arrastar e pinça) dentro dele; tocar seleciona. */
@Composable
private fun QinblyCollageCell(
    uri: Uri, ratio: Float, shot: QinblyCollageShot, selected: Boolean, ux: Float,
    onTap: () -> Unit, onShot: (QinblyCollageShot) -> Unit, onRatio: (Float) -> Unit, onReplace: () -> Unit, modifier: Modifier
) {
    val shotNow by rememberUpdatedState(shot)
    val ratioNow by rememberUpdatedState(ratio)
    val shotChange by rememberUpdatedState(onShot)
    val tapNow by rememberUpdatedState(onTap)
    Box(
        modifier.clipToBounds().background(androidx.compose.ui.graphics.Color.Black)
            .pointerInput(Unit) { detectTapGestures { tapNow() } }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gz, _ ->
                    val cw = size.width.toFloat(); val ch = size.height.toFloat()
                    if (cw <= 0f || ch <= 0f) return@detectTransformGestures
                    val cur = shotNow
                    val nz = (cur.zoom * gz).coerceIn(1f, 6f)
                    val lim = qinblyCollageMaxPan(ratioNow, cw, ch, nz)
                    shotChange(QinblyCollageShot(nz, (cur.panX + pan.x / cw).coerceIn(-lim.first, lim.first), (cur.panY + pan.y / ch).coerceIn(-lim.second, lim.second)))
                }
            }
    ) {
        AsyncImage(
            model = uri, contentDescription = null, contentScale = ContentScale.Fit,
            onSuccess = { st -> val sz = st.painter.intrinsicSize; if (sz.width > 0f && sz.height > 0f) onRatio(sz.width / sz.height) },
            modifier = Modifier.fillMaxSize().graphicsLayer {
                val lim = qinblyCollageMaxPan(ratio, size.width, size.height, shot.zoom)
                scaleX = shot.zoom; scaleY = shot.zoom
                translationX = shot.panX.coerceIn(-lim.first, lim.first) * size.width
                translationY = shot.panY.coerceIn(-lim.second, lim.second) * size.height
            }
        )
        if (selected) {
            Box(Modifier.fillMaxSize().border(1.5.dp, QinblyBrand.Action))
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = (8f * ux).dp).clip(RoundedCornerShape((12f * ux).dp))
                    .background(androidx.compose.ui.graphics.Color(0xCC000000)).clickable { onReplace() }.padding(horizontal = (10f * ux).dp, vertical = (5f * ux).dp),
                contentAlignment = Alignment.Center
            ) { Text("trocar foto", color = androidx.compose.ui.graphics.Color.White, fontSize = (11f * ux).sp, fontWeight = FontWeight.Medium) }
        }
    }
}

/**
 * Colagem no editor (esboço aprovado): escolhe o modelo, cada foto é livre dentro do quadro (arrastar e dar zoom),
 * "trocar foto" escolhe outra, e Pronto monta a colagem.
 */
@Composable
internal fun QinblyCollagePicker(current: Uri, chosen: List<Uri> = listOf(current), onDone: (Uri) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val ux = LocalConfiguration.current.screenWidthDp / 390f
    // Os quadros começam com as fotos que a pessoa já escolheu (no máximo 6).
    val seeds = remember { chosen.distinct().take(6).ifEmpty { listOf(current) } }
    // Com 2 ou mais fotos escolhidas, só aparecem os modelos com essa quantidade de quadros. Com 1, todos, e os quadros que sobram ganham outras fotos da galeria.
    val visible = remember { if (seeds.size >= 2) QINBLY_COLLAGE_LAYOUTS.indices.filter { QINBLY_COLLAGE_LAYOUTS[it].size == seeds.size } else QINBLY_COLLAGE_LAYOUTS.indices.toList() }
    var layout by remember { mutableStateOf(if (seeds.size >= 2) visible.first() else 3) }
    val photos = remember { mutableStateListOf<Uri>().apply { repeat(9) { add(seeds[it % seeds.size]) } } }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (seeds.size >= 2 || !hasGalleryPermission(context)) return@LaunchedEffect
        val others = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try { loadRecentMedia(context).filter { !it.video && it.uri !in seeds }.map { it.uri }.shuffled().take(8) } catch (_: Throwable) { emptyList() }
        }
        others.forEachIndexed { k, u -> val at = seeds.size + k; if (at < 9 && photos[at] == seeds[at % seeds.size]) photos[at] = u }
    }
    val shots = remember { mutableStateListOf<QinblyCollageShot>().apply { repeat(9) { add(QinblyCollageShot()) } } }
    val ratios = remember { mutableStateListOf<Float>().apply { repeat(9) { add(0.75f) } } }
    var selected by remember { mutableStateOf(0) }
    var target by remember { mutableStateOf(-1) }
    var busy by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && target in photos.indices) { photos[target] = uri; shots[target] = QinblyCollageShot(); selected = target }
        target = -1
    }
    QinblyDialog(onDismissRequest = { if (!busy) onDismiss() }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF0B0B0D)).statusBarsPadding().padding(bottom = qinblyNavBarPadding(56.dp))) {
            Row(Modifier.fillMaxWidth().padding((12f * ux).dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { if (!busy) onDismiss() }, contentAlignment = Alignment.Center) { QinblyCloseIcon(androidx.compose.ui.graphics.Color.White, 22.dp) }
            }
            // Quadros: proporção de tela cheia 9:16, fresta branca fininha entre as fotos.
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = (12f * ux).dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val boxW = minOf(maxWidth, maxHeight * 9f / 16f)
                    val boxH = boxW * 16f / 9f
                    val gapDp = boxW * (QINBLY_COLLAGE_GAP / 1080f)
                    Box(Modifier.size(boxW, boxH).background(androidx.compose.ui.graphics.Color.White)) {
                        QINBLY_COLLAGE_LAYOUTS[layout].forEachIndexed { i, c ->
                            QinblyCollageCell(
                                uri = photos[i], ratio = ratios[i], shot = shots[i], selected = i == selected, ux = ux,
                                onTap = { selected = i }, onShot = { shots[i] = it }, onRatio = { r -> if (kotlin.math.abs(ratios[i] - r) > 0.001f) ratios[i] = r },
                                onReplace = { target = i; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.offset(boxW * c.left + gapDp / 2, boxH * c.top + gapDp / 2).size(boxW * (c.right - c.left) - gapDp, boxH * (c.bottom - c.top) - gapDp)
                            )
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = (14f * ux).dp).then(if (visible.size > 6) Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = (12f * ux).dp) else Modifier),
                horizontalArrangement = Arrangement.Center
            ) {
                visible.forEachIndexed { pos, i ->
                    val cells = QINBLY_COLLAGE_LAYOUTS[i]
                    val on = i == layout
                    if (pos > 0) Spacer(Modifier.width((8f * ux).dp))
                    Box(
                        Modifier.size(width = (40f * ux).dp, height = (34f * ux).dp).clip(RoundedCornerShape((6f * ux).dp))
                            .background(if (on) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color(0xFF2A2A30)).clickable { layout = i; if (selected >= cells.size) selected = 0 },
                        contentAlignment = Alignment.Center
                    ) {
                        ComposeCanvas(Modifier.size((18f * ux).dp)) {
                            val ink = if (on) androidx.compose.ui.graphics.Color(0xFF171719) else androidx.compose.ui.graphics.Color.White
                            cells.forEach { c ->
                                drawRoundRect(
                                    ink, androidx.compose.ui.geometry.Offset(size.width * c.left + 1.5f, size.height * c.top + 1.5f),
                                    androidx.compose.ui.geometry.Size(size.width * (c.right - c.left) - 3f, size.height * (c.bottom - c.top) - 3f),
                                    androidx.compose.ui.geometry.CornerRadius(2f, 2f)
                                )
                            }
                        }
                    }
                }
            }
            Text("Arraste e dê zoom em cada foto. Toque em trocar pra escolher outra.", color = androidx.compose.ui.graphics.Color(0xFFB0B0B8), fontSize = (11f * ux).sp, fontWeight = FontWeight.Normal, fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                modifier = Modifier.fillMaxWidth().padding(top = (10f * ux).dp, start = (12f * ux).dp, end = (12f * ux).dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            // Pronto: pequeno, no cantinho de baixo à direita, igual ao Avançar do editor.
            Row(Modifier.fillMaxWidth().padding(start = (12f * ux).dp, end = (12f * ux).dp, top = (10f * ux).dp, bottom = (22f * ux).dp), horizontalArrangement = Arrangement.End) {
                Box(
                    Modifier.height((44f * ux).dp).clip(RoundedCornerShape((22f * ux).dp)).background(QinblyBrand.Action)
                        .clickable(enabled = !busy) {
                            busy = true
                            val n = QINBLY_COLLAGE_LAYOUTS[layout].size
                            qinblyBuildCollageLayout(context, layout, photos.take(n), shots.take(n).toList()) { made -> busy = false; if (made != null) onDone(made) else onDismiss() }
                        }.padding(horizontal = (24f * ux).dp),
                    contentAlignment = Alignment.Center
                ) { Text(if (busy) "Montando…" else "Pronto", color = androidx.compose.ui.graphics.Color.White, fontSize = (15f * ux).sp, fontWeight = FontWeight.Medium) }
            }
        }
    }
}
