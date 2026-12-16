package app.qinbly.android

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Balão de mensagem de cada pessoa (esboço "cores dos balões").
 * Cada pessoa escolhe a cor do próprio balão; ele aparece só nas mensagens que ela manda,
 * e quem conversa com ela vê essa cor nas mensagens dela. Só mensagens de texto usam o balão colorido.
 *
 * bg/bg2 = cor (ou degradê de bg para bg2); text = cor da letra (null = segue a cor do fundo do chat,
 * para o balão só de contorno continuar legível em fundo claro e escuro); border = contorno.
 */
internal class QinblyBubbleStyle(
    val key: String, val label: String,
    val bg: Color, val bg2: Color? = null,
    val text: Color? = null,
    val border: Color? = null, val borderWidth: Dp = 0.dp,
) {
    fun textColor(onBg: Color): Color = text ?: onBg
    val brush: Brush get() = if (bg2 != null) Brush.linearGradient(listOf(bg, bg2)) else SolidColor(bg)
}

internal object QinblyChatBubbles {
    val all: List<QinblyBubbleStyle> = listOf(
        QinblyBubbleStyle("roxo", "Roxo", bg = Color(0xFF565BF0), bg2 = Color(0xFF9A64F5), text = Color.White),
        QinblyBubbleStyle("violeta", "Violeta", bg = Color(0xFF7C5CFF), text = Color.White),
        QinblyBubbleStyle("degrade", "Degradê", bg = Color(0xFF6F4CFF), bg2 = Color(0xFFB83FC4), text = Color.White),
        QinblyBubbleStyle("vidro", "Vidro", bg = Color(0xB31B1E3A), border = Color(0x40FFFFFF), borderWidth = 1.dp, text = Color.White),
        QinblyBubbleStyle("contorno", "Contorno", bg = Color.Transparent, border = Color(0xFF8F77FF), borderWidth = 1.5.dp),
        QinblyBubbleStyle("escuro", "Escuro", bg = Color(0xFF272A3D), text = Color.White),
        QinblyBubbleStyle("branco", "Branco", bg = Color.White, border = Color(0x1F000000), borderWidth = 1.dp, text = Color(0xFF15161F)),
        QinblyBubbleStyle("lilas", "Lilás", bg = Color(0xFFDDD5FF), text = Color(0xFF15161F)),
        QinblyBubbleStyle("rosa", "Rosa", bg = Color(0xFFFFD6EC), text = Color(0xFF4A1236)),
    )

    fun byKey(key: String?): QinblyBubbleStyle? = if (key.isNullOrBlank()) null else all.firstOrNull { it.key == key }
}

/** Balão colorido: cantos arredondados e o cantinho de baixo mais fechado do lado de quem fala. */
@Composable
internal fun QinblyStyledBubble(style: QinblyBubbleStyle, modifier: Modifier = Modifier, isOwn: Boolean = true, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = if (isOwn) 6.dp else 20.dp, bottomStart = if (isOwn) 20.dp else 6.dp)
    Box(
        modifier
            .background(style.brush, shape)
            .then(if (style.border != null) Modifier.border(style.borderWidth, style.border, shape) else Modifier)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) { content() }
}

/** Texto padrão dos balões coloridos. */
@Composable
internal fun QinblyStyledBubbleText(text: String, color: Color) {
    Text(text, color = color, fontSize = 15.sp, lineHeight = 20.sp, textAlign = TextAlign.Start)
}

/** Quadradinho de amostra do balão na tela de escolha. */
@Composable
private fun QinblyBubbleSwatch(style: QinblyBubbleStyle?) {
    val shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomEnd = 4.dp, bottomStart = 14.dp)
    val base = Modifier.size(width = 50.dp, height = 32.dp)
    if (style == null) Box(base.background(QinblyBrand.ChatAccent, shape))
    else Box(base.background(style.brush, shape).then(if (style.border != null) Modifier.border(style.borderWidth, style.border, shape) else Modifier))
}

/** Tela "Meu balão": prévia de como a outra pessoa vê minhas mensagens + grade de cores para escolher. */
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
                Text("Cor do meu balão", color = QiblyTheme.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Text("É ASSIM QUE ${peerName.removePrefix("@").uppercase()} VÊ SUAS MENSAGENS", color = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Column(
                    Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(QiblyTheme.soft).padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val mine = QinblyChatBubbles.byKey(selected)
                    val theirs = QinblyChatBubbles.byKey(peerBubble)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                        if (theirs != null) QinblyStyledBubble(theirs, Modifier.widthIn(max = 260.dp), isOwn = false) { QinblyStyledBubbleText("Oi! Viu o vídeo?", theirs.textColor(QiblyTheme.text)) }
                        else Box(Modifier.clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 5.dp, bottomEnd = 16.dp)).background(if (QiblyTheme.dark) Color(0xFF3A3A3C) else Color(0xFFE9ECF1)).padding(horizontal = 14.dp, vertical = 9.dp)) {
                            Text("Oi! Viu o vídeo?", color = if (QiblyTheme.dark) Color.White else Color(0xFF111827), fontSize = 15.sp)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (mine != null) QinblyStyledBubble(mine, Modifier.widthIn(max = 260.dp)) { QinblyStyledBubbleText("Vi sim, ficou muito bom", mine.textColor(QiblyTheme.text)) }
                        else Box(Modifier.clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 5.dp)).background(QinblyBrand.ChatAccent).padding(horizontal = 14.dp, vertical = 9.dp)) {
                            Text("Vi sim, ficou muito bom", color = Color.White, fontSize = 15.sp)
                        }
                    }
                }
                Text("Cada pessoa escolhe a sua cor: o balão dela aparece nas mensagens dela.", color = label, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                Text("ESCOLHA A SUA COR", color = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 18.dp))
                val options: List<QinblyBubbleStyle?> = listOf(null) + QinblyChatBubbles.all
                Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.chunked(3).forEach { rowItems ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { opt ->
                                val key = opt?.key ?: ""
                                val isSel = selected == key
                                Box(
                                    Modifier.weight(1f).height(86.dp).clip(RoundedCornerShape(14.dp))
                                        .background(QiblyTheme.soft)
                                        .border(2.dp, if (isSel) QinblyBrand.ChatAccent else Color.Transparent, RoundedCornerShape(14.dp))
                                        .clickable { selected = key },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                        QinblyBubbleSwatch(opt)
                                        Text(opt?.label ?: "Padrão", color = QiblyTheme.text, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                                    }
                                    if (isSel) {
                                        Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(20.dp).clip(CircleShape).background(QinblyBrand.ChatAccent), contentAlignment = Alignment.Center) {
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
                Text("Só os seus balões mudam. Quem conversa com você vê essa cor em tudo que você enviar.", color = label, fontSize = 12.sp, lineHeight = 17.sp)
                Box(
                    Modifier.padding(top = 12.dp).fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp)).background(QinblyBrand.ChatBlue).clickable { onSave(selected) },
                    contentAlignment = Alignment.Center,
                ) { Text("Salvar", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}
