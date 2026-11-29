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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.clickable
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
 * Cada foto é cortada no centro para caber no quadro, com uma fresta branca entre elas.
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
                val scale = max(cellW / bmp.width, cellH / bmp.height)
                val srcW = cellW / scale
                val srcH = cellH / scale
                val src = Rect(((bmp.width - srcW) / 2f).toInt(), ((bmp.height - srcH) / 2f).toInt(), ((bmp.width + srcW) / 2f).toInt(), ((bmp.height + srcH) / 2f).toInt())
                canvas.drawBitmap(bmp, src, RectF(left, top, left + cellW, top + cellH), paint)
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


/** Modelos de colagem (quadros em frações da tela): 2 lado a lado, 2 empilhadas, 1 grande + 2, 4 e 9. */
internal val QINBLY_COLLAGE_LAYOUTS: List<List<RectF>> = listOf(
    listOf(RectF(0f, 0f, .5f, 1f), RectF(.5f, 0f, 1f, 1f)),
    listOf(RectF(0f, 0f, 1f, .5f), RectF(0f, .5f, 1f, 1f)),
    listOf(RectF(0f, 0f, .5f, 1f), RectF(.5f, 0f, 1f, .5f), RectF(.5f, .5f, 1f, 1f)),
    (0 until 4).map { RectF((it % 2) / 2f, (it / 2) / 2f, (it % 2 + 1) / 2f, (it / 2 + 1) / 2f) },
    (0 until 9).map { RectF((it % 3) / 3f, (it / 3) / 3f, (it % 3 + 1) / 3f, (it / 3 + 1) / 3f) }
)

/** Monta a colagem do editor no modelo [layout] com uma foto por quadro (cortada no centro), em 1080x1920. */
internal fun qinblyBuildCollageLayout(context: Context, layout: Int, photos: List<Uri>, onDone: (Uri?) -> Unit) {
    val main = Handler(Looper.getMainLooper())
    Thread {
        var result: Uri? = null
        try {
            val w = 1080
            val h = 1920
            val gap = 8f
            val cells = QINBLY_COLLAGE_LAYOUTS[layout.coerceIn(0, QINBLY_COLLAGE_LAYOUTS.lastIndex)]
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            cells.forEachIndexed { i, c ->
                val bmp = fxLoadUpright(context, photos[i.coerceAtMost(photos.lastIndex)])
                val dst = RectF(c.left * w + gap / 2, c.top * h + gap / 2, c.right * w - gap / 2, c.bottom * h - gap / 2)
                val scale = max(dst.width() / bmp.width, dst.height() / bmp.height)
                val srcW = dst.width() / scale
                val srcH = dst.height() / scale
                val src = Rect(((bmp.width - srcW) / 2f).toInt(), ((bmp.height - srcH) / 2f).toInt(), ((bmp.width + srcW) / 2f).toInt(), ((bmp.height + srcH) / 2f).toInt())
                canvas.drawBitmap(bmp, src, dst, paint)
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

/**
 * Colagem no editor: escolhe o modelo, toca num quadro para trocar a foto (todos começam com a foto atual) e Avançar monta a colagem.
 */
@Composable
internal fun QinblyCollagePicker(current: Uri, onDone: (Uri) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var layout by remember { mutableStateOf(3) }
    val photos = remember { mutableStateListOf<Uri>().apply { repeat(9) { add(current) } } }
    var target by remember { mutableStateOf(-1) }
    var busy by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && target in photos.indices) photos[target] = uri
        target = -1
    }
    QinblyDialog(onDismissRequest = { if (!busy) onDismiss() }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF0B0B0D)).statusBarsPadding().padding(bottom = qinblyNavBarPadding(24.dp))) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { if (!busy) onDismiss() }, contentAlignment = Alignment.Center) { QinblyCloseIcon(androidx.compose.ui.graphics.Color.White, 22.dp) }
            }
            // Quadros: proporção de tela cheia 9:16.
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val boxW = minOf(maxWidth, maxHeight * 9f / 16f)
                    val boxH = boxW * 16f / 9f
                    Box(Modifier.size(boxW, boxH).background(androidx.compose.ui.graphics.Color.White)) {
                        QINBLY_COLLAGE_LAYOUTS[layout].forEachIndexed { i, c ->
                            Box(
                                Modifier.padding(start = boxW * c.left + 2.dp, top = boxH * c.top + 2.dp).size(boxW * (c.right - c.left) - 4.dp, boxH * (c.bottom - c.top) - 4.dp)
                                    .clip(RoundedCornerShape(2.dp)).clickable { target = i; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                            ) {
                                AsyncImage(model = photos[i], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.Center) {
                QINBLY_COLLAGE_LAYOUTS.forEachIndexed { i, cells ->
                    val on = i == layout
                    Box(
                        Modifier.padding(horizontal = 5.dp).size(width = 60.dp, height = 52.dp).clip(RoundedCornerShape(14.dp))
                            .background(if (on) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color(0xFF2A2A30)).clickable { layout = i },
                        contentAlignment = Alignment.Center
                    ) {
                        ComposeCanvas(Modifier.size(26.dp)) {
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
            Text("Toque num quadro para escolher a foto", color = androidx.compose.ui.graphics.Color(0xFFB0B0B8), fontSize = 14.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp).height(54.dp).clip(RoundedCornerShape(27.dp)).background(qinblyAccentBrushH(1f))
                    .clickable(enabled = !busy) {
                        busy = true
                        qinblyBuildCollageLayout(context, layout, photos.take(QINBLY_COLLAGE_LAYOUTS[layout].size)) { made -> busy = false; if (made != null) onDone(made) else onDismiss() }
                    },
                contentAlignment = Alignment.Center
            ) { Text(if (busy) "Montando…" else "Avançar", color = androidx.compose.ui.graphics.Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}
