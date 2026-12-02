package app.qinbly.android

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * "Encaminhar para": escolhe uma ou mais conversas e manda a mensagem para elas (esboço "Encaminhar para").
 * rawBody = texto bruto da mensagem (com a marca interna de foto, áudio, figurinha...), null = não dá para encaminhar.
 */
@Composable
internal fun QinblyForwardPicker(rawBody: String?, preview: String, onDismiss: () -> Unit, onNotice: (String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("qinbly_session", android.content.Context.MODE_PRIVATE).byAccount() }
    var people by remember { mutableStateOf<List<QinblyApi.InboxSummary>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf(setOf<String>()) }
    var sending by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val token = prefs.getString("token", null)
        if (!token.isNullOrBlank()) {
            people = try { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { QinblyApi.getInbox(token) } } catch (_: Exception) { emptyList() }
        }
        loading = false
    }
    val text = QiblyTheme.text
    val sub = QiblyTheme.secondary
    val accent = QinblyBrand.Accent
    val brush = Brush.linearGradient(listOf(Color(0xFF565BF0), Color(0xFF9A64F5)))
    val shown = people.filter { query.isBlank() || it.username.contains(query.trim().removePrefix("@"), ignoreCase = true) || it.displayName.contains(query.trim(), ignoreCase = true) }
    QinblyDialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { onDismiss() }) {
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.74f)
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(QiblyTheme.background)
                    .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { }
                    .navigationBarsPadding().padding(bottom = 16.dp)
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp).size(width = 40.dp, height = 5.dp).clip(RoundedCornerShape(3.dp)).background(sub.copy(alpha = 0.35f)))
                Text("Encaminhar para", color = text, fontSize = 20.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp))
                Row(
                    Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(22.dp)).background(QiblyTheme.soft).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = sub, modifier = Modifier.size(20.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) Text("Buscar contato ou conversa", color = sub, fontSize = 15.sp, maxLines = 1)
                        androidx.compose.foundation.text.BasicTextField(
                            value = query, onValueChange = { query = it.take(40) }, singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(color = text, fontSize = 15.sp),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(accent), modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Text(
                    "Encaminhando: " + preview, color = sub, fontSize = 14.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(QiblyTheme.soft).padding(horizontal = 14.dp, vertical = 10.dp)
                )
                Column(Modifier.weight(1f).fillMaxWidth().padding(top = 6.dp).verticalScroll(rememberScrollState())) {
                    if (loading) Text("Carregando…", color = sub, fontSize = 14.sp, modifier = Modifier.padding(20.dp))
                    else if (shown.isEmpty()) Text(if (query.isBlank()) "Você ainda não tem conversas." else "Nenhuma conversa encontrada.", color = sub, fontSize = 14.sp, modifier = Modifier.padding(20.dp))
                    shown.forEach { c ->
                        val on = c.username in picked
                        Row(
                            Modifier.fillMaxWidth().clickable { picked = if (on) picked - c.username else picked + c.username }.padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(Modifier.size(48.dp).clip(CircleShape).background(QiblyTheme.soft), contentAlignment = Alignment.Center) {
                                if (c.avatarUrl.isNotBlank()) coil.compose.AsyncImage(model = c.avatarUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                else Text(c.displayName.ifBlank { c.username }.take(1).uppercase(), color = text, fontWeight = FontWeight.Medium, fontSize = 18.sp)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(c.displayName.ifBlank { c.username }, color = text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                Text(c.username.removePrefix("@"), color = sub, fontSize = 13.sp, maxLines = 1)
                            }
                            if (on) Box(Modifier.size(26.dp).clip(CircleShape).background(brush), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Check, contentDescription = "Escolhida", tint = Color.White, modifier = Modifier.size(16.dp))
                            } else Box(Modifier.size(26.dp).clip(CircleShape).border(2.dp, sub.copy(alpha = 0.35f), CircleShape))
                        }
                    }
                }
                Row(
                    Modifier.padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp))
                        .background(if (picked.isEmpty() || rawBody == null) Brush.linearGradient(listOf(sub.copy(alpha = 0.35f), sub.copy(alpha = 0.35f))) else brush)
                        .clickable(enabled = picked.isNotEmpty() && rawBody != null && !sending) {
                            val token = prefs.getString("token", null)
                            if (token.isNullOrBlank() || rawBody == null) { onNotice("Entre na sua conta para encaminhar."); return@clickable }
                            sending = true
                            val targets = picked.toList()
                            Thread {
                                val main = android.os.Handler(android.os.Looper.getMainLooper())
                                var ok = 0
                                var err: String? = null
                                targets.forEach { to ->
                                    try { QinblyApi.sendMessage(token, to.removePrefix("@"), rawBody); ok++ } catch (e: Exception) { err = e.message }
                                }
                                main.post {
                                    onNotice(if (ok == 0) (err ?: "Não foi possível encaminhar.") else if (ok == 1) "Mensagem encaminhada." else "Mensagem encaminhada para $ok conversas.")
                                    onDismiss()
                                }
                            }.start()
                        },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Text(if (picked.isEmpty()) "  Escolha para quem enviar" else "  Enviar para ${picked.size}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

