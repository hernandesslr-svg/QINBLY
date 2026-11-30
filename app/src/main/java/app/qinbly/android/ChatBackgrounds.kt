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
 */
internal object QinblyChatBackgrounds {
    const val PREFIX = "qinbly:bg:"
    val all: List<Pair<String, Int>> = listOf(
        "f01" to R.drawable.qf_01, "f02" to R.drawable.qf_02, "f03" to R.drawable.qf_03, "f04" to R.drawable.qf_04, "f05" to R.drawable.qf_05,
        "f06" to R.drawable.qf_06, "f07" to R.drawable.qf_07, "f08" to R.drawable.qf_08, "f09" to R.drawable.qf_09, "f10" to R.drawable.qf_10,
        "f11" to R.drawable.qf_11, "f12" to R.drawable.qf_12, "f13" to R.drawable.qf_13, "f14" to R.drawable.qf_14, "f15" to R.drawable.qf_15,
    )
    fun resOf(key: String): Int? = all.firstOrNull { it.first == key }?.second
    /** Se a mensagem é uma troca de fundo, devolve a chave ("" = sem fundo); senão null. */
    fun keyOfBody(body: String): String? =
        if (body.startsWith(PREFIX)) body.removePrefix(PREFIX).trim().let { if (it == "none") "" else it } else null
    fun bodyOf(key: String): String = PREFIX + key.ifBlank { "none" }
}

@Composable
internal fun QinblyBackgroundPickerScreen(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var selected by remember { mutableStateOf(if (QinblyChatBackgrounds.resOf(current) != null) current else "") }
    val label = QiblyTheme.secondary
    QinblyDialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(QiblyTheme.background).statusBarsPadding().padding(bottom = qinblyNavBarPadding())) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) { Icon(Icons.Default.ArrowBack, contentDescription = "Voltar", tint = QiblyTheme.text) }
                Text("Plano de fundo", color = QiblyTheme.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Text("PRÉVIA", color = label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                val previewRes = QinblyChatBackgrounds.resOf(selected)
                Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(190.dp).clip(RoundedCornerShape(16.dp)).background(QiblyTheme.soft)) {
                    if (previewRes != null) {
                        Image(painterResource(previewRes), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.30f)))
                    }
                    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                            Box(Modifier.clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)).background(if (QiblyTheme.dark) Color(0xFF3A3A3C) else Color(0xFFE9ECF1)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text("Oi! Tudo bem?", color = if (QiblyTheme.dark) Color.White else Color(0xFF111827), fontSize = 15.sp)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Box(Modifier.clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)).background(QinblyBrand.Accent).padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text("Tudo! E você?", color = Color.White, fontSize = 15.sp)
                            }
                        }
                    }
                }
                Text("O fundo vale para os dois nesta conversa.", color = label, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                Text("ESCOLHA UM FUNDO", color = label, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 18.dp))
                Box(
                    Modifier.padding(top = 10.dp).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (selected.isBlank()) QinblyBrand.Accent.copy(alpha = 0.16f) else QiblyTheme.soft)
                        .border(2.dp, if (selected.isBlank()) QinblyBrand.Accent else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable { selected = "" },
                    contentAlignment = Alignment.Center,
                ) { Text("Padrão (sem fundo)", color = QiblyTheme.text, fontSize = 14.sp) }
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    QinblyChatBackgrounds.all.chunked(3).forEach { rowItems ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { (key, res) ->
                                val isSel = selected == key
                                Box(
                                    Modifier.weight(1f).aspectRatio(0.9f).clip(RoundedCornerShape(12.dp))
                                        .border(2.dp, if (isSel) QinblyBrand.Accent else Color.Transparent, RoundedCornerShape(12.dp))
                                        .clickable { selected = key },
                                ) {
                                    Image(painterResource(res), contentDescription = "Fundo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    if (isSel) {
                                        Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).clip(CircleShape).background(QinblyBrand.Accent), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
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
                Text("Quem mudar por último vale. A outra pessoa vê um aviso: \"mudou o plano de fundo\".", color = label, fontSize = 12.sp, lineHeight = 17.sp)
                Box(
                    Modifier.padding(top = 12.dp).fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp)).background(QinblyBrand.Accent).clickable { onSave(selected) },
                    contentAlignment = Alignment.Center,
                ) { Text("Salvar", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}
