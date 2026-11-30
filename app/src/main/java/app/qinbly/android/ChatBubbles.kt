package app.qinbly.android

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Balão de mensagem de cada pessoa (esboço "balão de cada pessoa").
 * Cada pessoa escolhe o próprio balão; ele aparece só nas mensagens que ela manda,
 * e quem conversa com ela vê esse balão nas mensagens dela.
 *
 * A figura é esticada em 9 partes: os cantos (com os desenhos) ficam do tamanho certo e só o miolo estica.
 * Medidas em pixels da figura: t/r/b/l = fatias de cima/direita/baixo/esquerda;
 * tx0,ty0,tx1,ty1 = onde o texto cabe dentro do balão.
 */
internal class QinblyBubbleStyle(
    val key: String, val label: String, val res: Int,
    val t: Int, val r: Int, val b: Int, val l: Int,
    val tx0: Int, val ty0: Int, val tx1: Int, val ty1: Int,
)

internal object QinblyChatBubbles {
    /** Quanto a figura é reduzida na tela (1 pixel da figura = SCALE dp). */
    const val SCALE = 0.6f

    val all: List<QinblyBubbleStyle> = listOf(
        QinblyBubbleStyle("coracoes", "Corações", R.drawable.qb_coracoes, 122, 50, 24, 165, 125, 44, 300, 122),
        QinblyBubbleStyle("azul", "Azul", R.drawable.qb_azul, 40, 65, 40, 60, 22, 14, 252, 104),
        QinblyBubbleStyle("estrelas", "Estrelas", R.drawable.qb_estrelas, 62, 80, 57, 100, 48, 24, 258, 106),
        QinblyBubbleStyle("trevo", "Trevo", R.drawable.qb_trevo, 70, 95, 44, 60, 55, 20, 255, 84),
        QinblyBubbleStyle("ossinhos", "Ossinhos", R.drawable.qb_ossinhos, 58, 75, 57, 80, 60, 30, 250, 100),
        QinblyBubbleStyle("verde", "Verde", R.drawable.qb_verde, 45, 65, 45, 55, 22, 14, 254, 98),
        QinblyBubbleStyle("lilas", "Lilás", R.drawable.qb_lilas, 45, 65, 45, 60, 24, 14, 284, 96),
        QinblyBubbleStyle("creme", "Creme", R.drawable.qb_creme, 45, 70, 45, 60, 24, 14, 291, 96),
        QinblyBubbleStyle("rosa", "Rosa", R.drawable.qb_rosa, 45, 75, 45, 55, 22, 14, 266, 96),
        QinblyBubbleStyle("coracao", "Coração", R.drawable.qb_coracao, 50, 60, 43, 75, 66, 16, 250, 98),
    )

    fun byKey(key: String?): QinblyBubbleStyle? = if (key.isNullOrBlank()) null else all.firstOrNull { it.key == key }
}

@Composable
private fun rememberBubbleBitmap(style: QinblyBubbleStyle): ImageBitmap {
    val context = LocalContext.current
    return remember(style.res) {
        val options = android.graphics.BitmapFactory.Options().apply { inScaled = false }
        android.graphics.BitmapFactory.decodeResource(context.resources, style.res, options).asImageBitmap()
    }
}

private fun DrawScope.drawNinePatch(image: ImageBitmap, style: QinblyBubbleStyle, s: Float) {
    val boxW = size.width.roundToInt()
    val boxH = size.height.roundToInt()
    val srcW = image.width
    val srcH = image.height
    val srcX = intArrayOf(0, style.l, srcW - style.r, srcW)
    val srcY = intArrayOf(0, style.t, srcH - style.b, srcH)
    val dstX = intArrayOf(0, (style.l * s).roundToInt(), boxW - (style.r * s).roundToInt(), boxW)
    val dstY = intArrayOf(0, (style.t * s).roundToInt(), boxH - (style.b * s).roundToInt(), boxH)
    for (iy in 0..2) {
        for (ix in 0..2) {
            val sw = srcX[ix + 1] - srcX[ix]
            val sh = srcY[iy + 1] - srcY[iy]
            val dw = dstX[ix + 1] - dstX[ix]
            val dh = dstY[iy + 1] - dstY[iy]
            if (sw <= 0 || sh <= 0 || dw <= 0 || dh <= 0) continue
            drawImage(
                image,
                srcOffset = IntOffset(srcX[ix], srcY[iy]), srcSize = IntSize(sw, sh),
                dstOffset = IntOffset(dstX[ix], dstY[iy]), dstSize = IntSize(dw, dh),
                filterQuality = FilterQuality.High,
            )
        }
    }
}

/** Balão com figura: o conteúdo (o texto) fica centralizado na área livre do balão. */
@Composable
internal fun QinblyStyledBubble(style: QinblyBubbleStyle, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val image = rememberBubbleBitmap(style)
    val density = LocalDensity.current.density
    val s = QinblyChatBubbles.SCALE * density
    val k = QinblyChatBubbles.SCALE
    Box(
        modifier
            .defaultMinSize(minWidth = ((style.l + style.r + 30) * k).dp, minHeight = ((style.t + style.b + 6) * k).dp)
            .drawBehind { drawNinePatch(image, style, s) }
            .padding(
                start = (style.tx0 * k).dp, top = (style.ty0 * k).dp,
                end = ((image.width - style.tx1) * k).dp, bottom = ((image.height - style.ty1) * k).dp,
            )
            .padding(horizontal = 2.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Texto padrão dos balões com figura: preto, firme, centralizado. */
@Composable
internal fun QinblyStyledBubbleText(text: String) {
    Text(text, color = Color.Black, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
}

/** Tela "Meu balão": prévia de como a outra pessoa vê minhas mensagens + grade para escolher. */
@Composable
internal fun QinblyBubblePickerScreen(
    current: String, peerName: String, peerBubble: String,
    onSave: (String) -> Unit, onDismiss: () -> Unit,
) {
    var selected by remember { mutableStateOf(if (QinblyChatBubbles.byKey(current) != null) current else "") }
    val label = QiblyTheme.secondary
    QinblyDialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(QiblyTheme.background).statusBarsPadding().padding(bottom = qinblyNavBarPadding())) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) { Icon(Icons.Default.ArrowBack, contentDescription = "Voltar", tint = QiblyTheme.text) }
                Text("Meu balão", color = QiblyTheme.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Text("É ASSIM QUE ${peerName.removePrefix("@").uppercase()} VÊ SUAS MENSAGENS", color = label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Column(
                    Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(QiblyTheme.soft).padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val mine = QinblyChatBubbles.byKey(selected)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (mine != null) QinblyStyledBubble(mine, Modifier.widthIn(max = 260.dp)) { QinblyStyledBubbleText("Oi! Tudo bem?") }
                        else Box(Modifier.clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)).background(QinblyBrand.Accent).padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text("Oi! Tudo bem?", color = Color.White, fontSize = 16.sp)
                        }
                    }
                    val theirs = QinblyChatBubbles.byKey(peerBubble)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                        if (theirs != null) QinblyStyledBubble(theirs, Modifier.widthIn(max = 260.dp)) { QinblyStyledBubbleText("Tudo! E você?") }
                        else Box(Modifier.clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)).background(if (QiblyTheme.dark) Color(0xFF3A3A3C) else Color(0xFFE9ECF1)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text("Tudo! E você?", color = if (QiblyTheme.dark) Color.White else Color(0xFF111827), fontSize = 16.sp)
                        }
                    }
                }
                Text("Cada pessoa escolhe o seu: o balão dela aparece nas mensagens dela.", color = label, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                Text("ESCOLHA O SEU", color = label, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 18.dp))
                val options: List<QinblyBubbleStyle?> = listOf(null) + QinblyChatBubbles.all
                Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.chunked(3).forEach { rowItems ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { opt ->
                                val key = opt?.key ?: ""
                                val isSel = selected == key
                                Box(
                                    Modifier.weight(1f).height(86.dp).clip(RoundedCornerShape(14.dp))
                                        .background(if (isSel) QinblyBrand.Accent.copy(alpha = 0.16f) else QiblyTheme.soft)
                                        .border(2.dp, if (isSel) QinblyBrand.Accent else Color.Transparent, RoundedCornerShape(14.dp))
                                        .clickable { selected = key },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                        if (opt == null) {
                                            Box(Modifier.width(78.dp).height(34.dp).clip(RoundedCornerShape(17.dp)).background(QinblyBrand.Accent))
                                        } else {
                                            val bmp = rememberBubbleBitmap(opt)
                                            androidx.compose.foundation.Image(bitmap = bmp, contentDescription = opt.label, modifier = Modifier.width(92.dp).height(50.dp), contentScale = ContentScale.Fit)
                                        }
                                        Text(opt?.label ?: "Padrão", color = QiblyTheme.text, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                                    }
                                    if (isSel) {
                                        Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(20.dp).clip(CircleShape).background(QinblyBrand.Accent), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            }
                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("Aparece só nas mensagens que você manda. Quem conversa com você vê esse balão em tudo que você enviar.", color = label, fontSize = 12.sp, lineHeight = 17.sp)
                Box(
                    Modifier.padding(top = 12.dp).fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp)).background(QinblyBrand.Accent).clickable { onSave(selected) },
                    contentAlignment = Alignment.Center,
                ) { Text("Salvar", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}
