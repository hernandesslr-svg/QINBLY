package app.qinbly.android

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
 * Modelos de colagem, de 2 a 6 fotos, descritos por LINHAS: cada número é quantas fotos ficam lado a lado naquela linha.
 * Os quadros se ajustam ao formato das fotos (linhas justificadas), então nenhuma foto é cortada e não sobra fundo.
 * O índice 3 ([2,2]) é o modelo padrão.
 */
internal val QINBLY_COLLAGE_ROWS: List<List<Int>> = listOf(
    listOf(2), listOf(1, 1), listOf(1, 2), listOf(2, 2), listOf(3), listOf(1, 1, 1),
    listOf(2, 1), listOf(1, 3), listOf(3, 1), listOf(2, 3), listOf(3, 2), listOf(3, 3), listOf(2, 2, 2)
)

/** Colagem montada: tamanho total ([w] x [h], em unidades) e o retângulo de cada foto. */
internal class QinblyCollagePlan(val w: Float, val h: Float, val cells: List<RectF>)

/** Fresta entre as fotos, em unidades do plano (a largura da colagem vale 1000). Fina de propósito. */
private const val COLLAGE_GAP = 4f

/**
 * Monta o plano: a colagem tem o formato do quadro do editor (enche a tela, sem preto). Cada linha tem a largura toda dividida
 * conforme o formato das fotos (assim cada quadro fica o mais parecido possível com a foto) e as alturas das linhas
 * são esticadas para completar o quadro; a foto preenche o quadro dela e dá para arrastar/dar zoom.
 */
internal fun qinblyCollagePlan(rows: List<Int>, ratios: List<Float>): QinblyCollagePlan {
    val unit = 1000f; val g = COLLAGE_GAP
    val rowRs = ArrayList<List<Float>>(); val rowHs = ArrayList<Float>()
    var idx = 0
    rows.forEach { n ->
        val rs = (0 until n).map { (ratios.getOrNull(idx + it) ?: 0.75f).coerceIn(0.2f, 5f) }
        rowRs.add(rs); rowHs.add((unit - g * n) / rs.sum()); idx += n
    }
    val totalH = unit / qinblyFillRatio.coerceIn(0.3f, 3f)
    val f = ((totalH - g * rows.size) / rowHs.sum()).coerceAtLeast(0.05f)
    val cells = ArrayList<RectF>()
    var y = 0f
    rows.indices.forEach { ri ->
        val rowH = rowHs[ri] * f
        var x = g / 2f
        rowRs[ri].forEach { r -> val cw = r * rowHs[ri]; cells.add(RectF(x, y + g / 2f, x + cw, y + g / 2f + rowH)); x += cw + g }
        y += rowH + g
    }
    return QinblyCollagePlan(unit, y, cells)
}

/** Quanto a foto pode andar para cada lado dentro do quadro (fração do tamanho do quadro) com o [zoom] aplicado; a foto preenche o quadro. */
internal fun qinblyCollageMaxPan(imageRatio: Float, cellW: Float, cellH: Float, zoom: Float): Pair<Float, Float> {
    if (cellW <= 0f || cellH <= 0f || imageRatio <= 0f) return 0f to 0f
    val coverW = if (imageRatio > cellW / cellH) cellH * imageRatio else cellW
    val coverH = if (imageRatio > cellW / cellH) cellH else cellW / imageRatio
    return max(0f, (coverW * zoom - cellW) / 2f) / cellW to max(0f, (coverH * zoom - cellH) / 2f) / cellH
}

/** Zoom e posição de uma foto dentro do quadro da colagem (posição como fração do quadro). */
internal data class QinblyCollageShot(val zoom: Float = 1f, val panX: Float = 0f, val panY: Float = 0f)

/** Formato (largura/altura) da foto já na posição certa (considera a rotação do EXIF), sem carregar a foto inteira. */
internal fun qinblyImageRatio(context: Context, uri: Uri): Float = try {
    val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, b) }
    var r = if (b.outHeight > 0) b.outWidth.toFloat() / b.outHeight else 0.75f
    val o = try { context.contentResolver.openInputStream(uri)?.use { android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1) } ?: 1 } catch (_: Exception) { 1 }
    if (o in 5..8) r = 1f / r
    r
} catch (_: Exception) { 0.75f }

/** Desenha a colagem [rows] com [photos] nos formatos [ratios] e entrega o arquivo em [onDone] (thread principal; null se der erro). */
internal fun qinblyBuildCollageLayout(context: Context, rows: List<Int>, photos: List<Uri?>, ratios: List<Float>, shots: List<QinblyCollageShot>, onDone: (Uri?) -> Unit) {
    val main = Handler(Looper.getMainLooper())
    Thread {
        var result: Uri? = null
        try {
            val plan = qinblyCollagePlan(rows, ratios)
            val s = min(1.08f, 2400f / plan.h)
            val out = Bitmap.createBitmap((plan.w * s).toInt().coerceAtLeast(2), (plan.h * s).toInt().coerceAtLeast(2), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            plan.cells.forEachIndexed { i, c ->
                // Quadro vazio (foto removida) fica branco, esperando outra foto.
                val pu = photos[i.coerceAtMost(photos.lastIndex)] ?: return@forEachIndexed
                val bmp = fxLoadUpright(context, pu)
                val shot = shots.getOrNull(i) ?: QinblyCollageShot()
                val dst = RectF(c.left * s, c.top * s, c.right * s, c.bottom * s)
                val z = shot.zoom.coerceIn(1f, 6f)
                // A foto preenche o quadro (que já tem o formato dela); o zoom aproxima e a posição vem do arrastar.
                val scale = max(dst.width() / bmp.width, dst.height() / bmp.height) * z
                val lim = qinblyCollageMaxPan(bmp.width.toFloat() / bmp.height, dst.width(), dst.height(), z)
                val cx = dst.centerX() + shot.panX.coerceIn(-lim.first, lim.first) * dst.width()
                val cy = dst.centerY() + shot.panY.coerceIn(-lim.second, lim.second) * dst.height()
                val dw = bmp.width * scale; val dh = bmp.height * scale
                canvas.save()
                canvas.clipRect(dst)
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

/** A colagem pronta, guardada no editor: assim dá para tirar/pôr uma foto de um quadro sem refazer tudo. */
internal class QinblyCollageState(val rows: List<Int>, val photos: List<Uri?>, val ratios: List<Float>, val shots: List<QinblyCollageShot>)

/**
 * Troca a foto de um quadro (uri) ou TIRA a foto (uri null): ao tirar, a colagem se refaz com as que sobraram,
 * no modelo de colagem dessa quantidade (4 fotos, 3 fotos, 2...), sem quadro vazio e sem cortar as outras.
 */
internal fun qinblyCollageSet(context: Context, st: QinblyCollageState, slot: Int, uri: Uri?, onDone: (QinblyCollageState, Uri?) -> Unit) {
    Thread {
        if (slot !in st.photos.indices) { Handler(Looper.getMainLooper()).post { onDone(st, null) }; return@Thread }
        val ns: QinblyCollageState
        if (uri != null) {
            val photos = st.photos.toMutableList(); val ratios = st.ratios.toMutableList(); val shots = st.shots.toMutableList()
            photos[slot] = uri
            ratios[slot] = qinblyImageRatio(context, uri); if (slot in shots.indices) shots[slot] = QinblyCollageShot()
            ns = QinblyCollageState(st.rows, photos, ratios, shots)
        } else {
            val keep = st.photos.indices.filter { it != slot && st.photos[it] != null }
            val photos = keep.map { st.photos[it] }
            val ratios = keep.map { st.ratios.getOrElse(it) { 0.75f } }
            val shots = keep.map { st.shots.getOrElse(it) { QinblyCollageShot() } }
            val n = photos.size
            val rows = QINBLY_COLLAGE_ROWS.filter { it.sum() == n }.minByOrNull { r ->
                val pl = qinblyCollagePlan(r, ratios)
                pl.cells.withIndex().sumOf { (i, c) -> val cr = c.width() / c.height(); val pr = ratios[i]; (1.0 - minOf(cr / pr, pr / cr)) }
            } ?: listOf(n.coerceAtLeast(1))
            ns = QinblyCollageState(rows, photos, ratios, shots)
        }
        qinblyBuildCollageLayout(context, ns.rows, ns.photos, ns.ratios, ns.shots) { made -> onDone(ns, made) }
    }.start()
}

/** Colagem da câmera: 2 fotos (uma em cima da outra) ou 4 fotos (grade 2x2), nos formatos das próprias fotos, sem cortar. */
internal fun qinblyBuildCollage(context: Context, photos: List<Uri>, onDone: (Uri?) -> Unit) {
    val rows = if (photos.size >= 4) listOf(2, 2) else if (photos.size == 3) listOf(1, 2) else listOf(1, 1)
    val used = photos.take(rows.sum())
    Thread {
        val ratios = used.map { qinblyImageRatio(context, it) }
        qinblyBuildCollageLayout(context, rows, used, ratios, emptyList(), onDone)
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
        modifier.clipToBounds()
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
            model = uri, contentDescription = null, contentScale = ContentScale.Crop,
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
            ) { Text("trocar foto", color = androidx.compose.ui.graphics.Color.White, fontSize = (11f * ux).sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

/**
 * Colagem no editor (esboço aprovado): só aparecem os modelos com a quantidade de fotos escolhidas (2 a 6); os quadros
 * ganham o formato de cada foto (nada cortado, sem fundo sobrando); cada foto é livre (arrastar e dar zoom);
 * "trocar foto" escolhe outra e Pronto monta a colagem.
 */
@Composable
internal fun QinblyCollagePicker(current: Uri, chosen: List<Uri> = listOf(current), onDone: (Uri, List<Uri>, QinblyCollageState) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val ux = LocalConfiguration.current.screenWidthDp / 390f
    // Os quadros começam com as fotos que a pessoa já escolheu (no máximo 6).
    val seeds = remember { chosen.distinct().take(6).ifEmpty { listOf(current) } }
    // Com 2 ou mais fotos escolhidas, só aparecem os modelos com essa quantidade de fotos. Com 1, todos, e as que faltam vêm da galeria.
    val visible = remember { if (seeds.size >= 2) QINBLY_COLLAGE_ROWS.indices.filter { QINBLY_COLLAGE_ROWS[it].sum() == seeds.size } else QINBLY_COLLAGE_ROWS.indices.toList() }
    // Abre no modelo mais "em pé" (o que mais ocupa a tela do editor): fotos de retrato lado a lado dão uma faixa larga e pequena.
    var layout by remember {
        mutableStateOf(
            if (seeds.size >= 2) visible.minByOrNull { i ->
                // Abre no modelo em que os quadros ficam mais parecidos com as fotos (menos corte nas bordas).
                val pl = qinblyCollagePlan(QINBLY_COLLAGE_ROWS[i], List(6) { 0.75f })
                pl.cells.sumOf { c -> val r = c.width() / c.height(); (1.0 - minOf(r / 0.75f, 0.75f / r)) }
            } ?: visible.first() else 3
        )
    }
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
    val rows = QINBLY_COLLAGE_ROWS[layout]
    val count = rows.sum()
    val plan = qinblyCollagePlan(rows, ratios.take(count))
    QinblyDialog(onDismissRequest = { if (!busy) onDismiss() }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF0B0B0D)).statusBarsPadding().padding(bottom = qinblyNavBarPadding(56.dp))) {
            Row(Modifier.fillMaxWidth().padding((12f * ux).dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { if (!busy) onDismiss() }, contentAlignment = Alignment.Center) { QinblyCloseIcon(androidx.compose.ui.graphics.Color.White, 22.dp) }
            }
            // A colagem toma o formato das fotos: cada quadro tem o formato da foto que está nele.
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = (12f * ux).dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val boxW = minOf(maxWidth, maxHeight * (plan.w / plan.h))
                    val k = boxW / plan.w
                    Box(Modifier.size(boxW, boxW * (plan.h / plan.w)).background(androidx.compose.ui.graphics.Color.White)) {
                        plan.cells.forEachIndexed { i, c ->
                            QinblyCollageCell(
                                uri = photos[i], ratio = ratios[i], shot = shots[i], selected = i == selected, ux = ux,
                                onTap = { selected = i }, onShot = { shots[i] = it }, onRatio = { r -> if (kotlin.math.abs(ratios[i] - r) > 0.001f) ratios[i] = r },
                                onReplace = { target = i; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.offset(k * c.left, k * c.top).size(k * c.width(), k * c.height())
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
                    val tileRows = QINBLY_COLLAGE_ROWS[i]
                    val on = i == layout
                    if (pos > 0) Spacer(Modifier.width((8f * ux).dp))
                    Box(
                        Modifier.size(width = (40f * ux).dp, height = (34f * ux).dp).clip(RoundedCornerShape((6f * ux).dp))
                            .background(if (on) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color(0xFF2A2A30)).clickable { layout = i; if (selected >= tileRows.sum()) selected = 0 },
                        contentAlignment = Alignment.Center
                    ) {
                        ComposeCanvas(Modifier.size((18f * ux).dp)) {
                            val ink = if (on) androidx.compose.ui.graphics.Color(0xFF171719) else androidx.compose.ui.graphics.Color.White
                            tileRows.forEachIndexed { ri, n ->
                                for (ci in 0 until n) {
                                    drawRoundRect(
                                        ink, androidx.compose.ui.geometry.Offset(size.width * ci / n + 1.5f, size.height * ri / tileRows.size + 1.5f),
                                        androidx.compose.ui.geometry.Size(size.width / n - 3f, size.height / tileRows.size - 3f),
                                        androidx.compose.ui.geometry.CornerRadius(2f, 2f)
                                    )
                                }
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
                            qinblyBuildCollageLayout(context, rows, photos.take(count), ratios.take(count).toList(), shots.take(count).toList()) { made -> busy = false; if (made != null) onDone(made, photos.take(count).distinct(), QinblyCollageState(rows, photos.take(count).toList(), ratios.take(count).toList(), shots.take(count).toList())) else onDismiss() }
                        }.padding(horizontal = (24f * ux).dp),
                    contentAlignment = Alignment.Center
                ) { Text(if (busy) "Montando…" else "Pronto", color = androidx.compose.ui.graphics.Color.White, fontSize = (15f * ux).sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}
