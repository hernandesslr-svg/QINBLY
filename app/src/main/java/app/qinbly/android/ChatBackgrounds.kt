package app.qinbly.android

import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Plano de fundo da conversa (esboço "plano de fundo do chat").
 * O fundo vale para as duas pessoas e quem mudar por último vale. A troca vai como uma mensagem
 * de sistema "qinbly:bg:<chave>" (chave "none" = sem fundo), que aparece como aviso no chat.
 * Chaves: "c_..." = cor lisa clarinha; "e_..." = estampa.
 */
internal class QinblyChatBg(val key: String, val label: String, val res: Int? = null, val color: Long = 0L, val light: Boolean = false)

internal object QinblyChatBackgrounds {
    const val PREFIX = "qinbly:bg:"
    val colors: List<QinblyChatBg> = listOf(
        QinblyChatBg("c_branco", "Branco", color = 0xFFFFFFFF, light = true),
        QinblyChatBg("c_azul", "Azul clarinho", color = 0xFFE3F0FF, light = true),
        QinblyChatBg("c_rosa", "Rosa clarinho", color = 0xFFFFE6F0, light = true),
        QinblyChatBg("c_verde", "Verde clarinho", color = 0xFFE2F6EA, light = true),
        QinblyChatBg("c_lilas", "Lilás clarinho", color = 0xFFECE6FF, light = true),
        QinblyChatBg("c_creme", "Creme", color = 0xFFFFF4DC, light = true),
        QinblyChatBg("c_pessego", "Pêssego", color = 0xFFFFE8DC, light = true),
        QinblyChatBg("c_cinza", "Cinza claro", color = 0xFFECEEF3, light = true),
    )
    val patterns: List<QinblyChatBg> = listOf(
        QinblyChatBg("e_memphis", "Memphis", res = R.drawable.qf_memphis),
        QinblyChatBg("e_escamas", "Escamas", res = R.drawable.qf_escamas),
        QinblyChatBg("e_topo", "Topográfico", res = R.drawable.qf_topo),
        QinblyChatBg("e_constelacoes", "Constelações", res = R.drawable.qf_constelacoes),
        QinblyChatBg("e_folhagem", "Folhagem", res = R.drawable.qf_folhagem),
        QinblyChatBg("e_boho", "Boho", res = R.drawable.qf_boho),
        QinblyChatBg("e_losangos", "Losangos", res = R.drawable.qf_losangos),
        QinblyChatBg("e_rabiscos", "Rabiscos", res = R.drawable.qf_rabiscos),
    )
    /** Cor lisa que a barra de botões de baixo usa na conversa: a própria cor do fundo, ou o tom da estampa. */
    fun barColor(bg: QinblyChatBg): Color = if (bg.res == null) Color(bg.color) else Color(
        when (bg.key) {
            "e_boho" -> 0xFF2B1A14
            "e_constelacoes" -> 0xFF0C1234
            "e_escamas" -> 0xFF103646
            "e_folhagem" -> 0xFF102F23
            "e_losangos" -> 0xFF272A3D
            "e_memphis" -> 0xFF1A1033
            "e_rabiscos" -> 0xFF101218
            "e_topo" -> 0xFF0F312A
            else -> 0xFF15161F
        }
    )

    fun byKey(key: String): QinblyChatBg? = (colors + patterns).firstOrNull { it.key == key }
    /** Se a mensagem é uma troca de fundo, devolve a chave ("" = sem fundo); senão null. */
    fun keyOfBody(body: String): String? =
        if (body.startsWith(PREFIX)) body.removePrefix(PREFIX).trim().let { if (it == "none") "" else it } else null
    fun bodyOf(key: String): String = PREFIX + key.ifBlank { "none" }
}

@Composable
private fun QinblyBgTile(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(0.9f).clip(RoundedCornerShape(12.dp))
                .border(2.dp, if (selected) QinblyBrand.ChatAccent else QiblyTheme.border, RoundedCornerShape(12.dp))
                .clickable(onClick = onClick),
        ) {
            content()
            if (selected) {
                Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).clip(CircleShape).background(QinblyBrand.ChatAccent), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
        }
        Text(label, color = QiblyTheme.secondary, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun QinblyBgGrid(count: Int, item: @Composable (Int, Modifier) -> Unit) {
    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        (0 until count).chunked(3).forEach { rowIdx ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowIdx.forEach { i -> item(i, Modifier.weight(1f)) }
                repeat(3 - rowIdx.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
internal fun QinblyBackgroundPickerScreen(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var selected by remember { mutableStateOf(if (QinblyChatBackgrounds.byKey(current) != null) current else "") }
    val label = QiblyTheme.secondary
    // Janela própria: mesmo que a tela de trás já tratasse a barra do celular, aqui o botão Salvar precisa ficar acima dela.
    var nav by remember { mutableStateOf(0.dp) }
    androidx.compose.runtime.CompositionLocalProvider(LocalQinblyNavHandled provides false) { nav = qinblyNavBarPadding() }
    QinblyDialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(QiblyTheme.background).statusBarsPadding().padding(bottom = nav)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) { Icon(Icons.Default.ArrowBack, contentDescription = "Voltar", tint = QiblyTheme.text) }
                Text("Plano de fundo", color = QiblyTheme.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Text("PRÉVIA", color = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                val previewBg = QinblyChatBackgrounds.byKey(selected)
                val peerColor = when { previewBg == null -> if (QiblyTheme.dark) Color(0xFF3A3A3C) else Color(0xFFE9ECF1); previewBg.light -> if (previewBg.key == "c_branco") Color(0xFFEDEFF4) else Color.White; else -> Color(0xFF272A3D) }
                val peerText = when { previewBg == null -> if (QiblyTheme.dark) Color.White else Color(0xFF111827); previewBg.light -> Color(0xFF111827); else -> Color.White }
                Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(190.dp).clip(RoundedCornerShape(16.dp)).background(QiblyTheme.soft)) {
                    val previewRes = previewBg?.res
                    if (previewRes != null) Image(painterResource(previewRes), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    else if (previewBg != null) Box(Modifier.fillMaxSize().background(Color(previewBg.color)))
                    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                            Box(Modifier.clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)).background(peerColor).padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text("Oi! Tudo bem?", color = peerText, fontSize = 15.sp)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Box(Modifier.clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)).background(QinblyBrand.ChatAccent).padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text("Tudo! E você?", color = Color.White, fontSize = 15.sp)
                            }
                        }
                    }
                }
                Text("O fundo vale para os dois nesta conversa.", color = label, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                Text("CORES", color = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 18.dp))
                QinblyBgGrid(1 + QinblyChatBackgrounds.colors.size) { i, m ->
                    if (i == 0) {
                        QinblyBgTile("Padrão", selected.isBlank(), { selected = "" }, m) {
                            Box(Modifier.fillMaxSize().background(QiblyTheme.soft), contentAlignment = Alignment.Center) {
                                Text("Sem fundo", color = QiblyTheme.text, fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }
                    } else {
                        val bg = QinblyChatBackgrounds.colors[i - 1]
                        QinblyBgTile(bg.label, selected == bg.key, { selected = bg.key }, m) { Box(Modifier.fillMaxSize().background(Color(bg.color))) }
                    }
                }
                Text("ESTAMPAS", color = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 20.dp))
                QinblyBgGrid(QinblyChatBackgrounds.patterns.size) { i, m ->
                    val bg = QinblyChatBackgrounds.patterns[i]
                    QinblyBgTile(bg.label, selected == bg.key, { selected = bg.key }, m) {
                        Image(painterResource(bg.res ?: R.drawable.qf_memphis), contentDescription = bg.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("Quem mudar por último vale. A outra pessoa vê um aviso: \"mudou o plano de fundo\".", color = label, fontSize = 12.sp, lineHeight = 17.sp)
                Box(
                    Modifier.padding(top = 12.dp).fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp)).background(QinblyBrand.ChatBlue).clickable { onSave(selected) },
                    contentAlignment = Alignment.Center,
                ) { Text("Salvar", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}
