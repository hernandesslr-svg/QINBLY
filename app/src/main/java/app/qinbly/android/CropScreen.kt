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

/**
 * Tela "Recortar" (como o Instagram): escolhe a proporção e dá zoom/arrasta a foto por baixo do quadro.
 * Onde o zoom parar, fica daquele jeito. Sem moldura arrastável, sem girar/espelhar.
 * O resultado volta no mesmo formato que o resto do editor usa (proporção, zoom e posição).
 */
@Composable
internal fun QinblyCropScreen(
    uri: Uri, imageRatio: Float, initialRatio: String, initialZoom: Float, initialPanX: Float, initialPanY: Float, busy: Boolean,
    onCancel: () -> Unit, onSave: (String, Float, Float, Float) -> Unit
) {
    BackHandler { onCancel() }
    val ctx = LocalContext.current
    var ratioName by remember { mutableStateOf(initialRatio) }
    var zoom by remember { mutableStateOf(initialZoom) }
    var panX by remember { mutableStateOf(initialPanX) }
    var panY by remember { mutableStateOf(initialPanY) }
    var firstRun by remember { mutableStateOf(true) }
    // Trocou a proporção: volta ao começo, com o rosto (se tiver) à vista.
    LaunchedEffect(ratioName) {
        if (firstRun) { firstRun = false; return@LaunchedEffect }
        zoom = 1f; panX = 0f; panY = 0f
        panY = qinblyFacePanY(ctx, uri, imageRatio, qinblyRatioValue(ratioName, imageRatio))
    }
    val density = LocalDensity.current
    Column(Modifier.fillMaxSize().background(Color(0xFF0B0D12)).statusBarsPadding().navigationBarsPadding()) {
        Text("Recortar", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 10.dp))
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            val areaW = with(density) { maxWidth.roundToPx() }
            val areaH = with(density) { maxHeight.roundToPx() }
            QinblyFormatFrame(
                uri = uri, ratio = ratioName, imageRatio = imageRatio, zoom = zoom, panX = panX, panY = panY, blurBg = false,
                colorFilter = null, adjusting = false,
                onChange = { z, x, y -> zoom = z; panX = x; panY = y },
                modifier = Modifier.fillMaxSize().qinblyFormatGestures(
                    picker = false, ratio = ratioName, imageRatio = imageRatio, areaW = areaW, areaH = areaH,
                    zoom = { zoom }, panX = { panX }, panY = { panY }, ignoreSinglePan = { false },
                    onChange = { z, x, y -> zoom = z; panX = x; panY = y }
                )
            )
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
                Modifier.clip(RoundedCornerShape(50)).background(QinblyBrand.Action).clickable(enabled = !busy) { onSave(ratioName, zoom, panX, panY) }.padding(horizontal = 26.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) { Text("Salvar", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium) }
        }
    }
}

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
