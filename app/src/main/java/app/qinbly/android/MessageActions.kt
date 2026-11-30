package app.qinbly.android

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.io.File
import java.io.FileOutputStream

private enum class MsgKind { TEXT, STICKER, AUDIO, IMAGE, FILE, POLL }

private val ALL_REACTIONS = listOf("👍", "❤️", "😂", "😮", "😢", "🙏", "🔥", "👏", "😍", "🎉", "🤔", "😡", "🥳", "😎", "💯", "👎", "🤣", "😭", "🙌", "💔")

/** Emojis do mais usado para o menos usado (empate mantém a ordem padrão). */
private fun reactionOrder(prefs: android.content.SharedPreferences): List<String> =
    ALL_REACTIONS.sortedByDescending { prefs.getInt("react_count_$it", 0) }

private fun countReaction(prefs: android.content.SharedPreferences, e: String) {
    prefs.edit().putInt("react_count_$e", prefs.getInt("react_count_$e", 0) + 1).apply()
}

private fun pathOf(url: String) = url.substringAfter("/post-media/")

/** Texto "bruto" da mensagem (com a marca interna) para encaminhar. Enquete não encaminha. */
private fun rawBodyOf(m: QinblyApi.MessageSummary): String? = when {
    m.poll != null -> null
    m.stickerUrl.isNotBlank() -> "qinbly:sticker:" + pathOf(m.stickerUrl)
    m.imageUrl.isNotBlank() -> "qinbly:img:" + pathOf(m.imageUrl)
    m.audioUrl.isNotBlank() -> "qinbly:audio:" + pathOf(m.audioUrl) + ":" + m.audioSeconds
    m.fileUrl.isNotBlank() -> "qinbly:file:" + pathOf(m.fileUrl) + ":" + java.net.URLEncoder.encode(m.fileName.ifBlank { "documento" }, "UTF-8")
    m.body.isNotBlank() -> m.body
    else -> null
}

/** Resumo curto para citar numa resposta. */
internal fun qinblyMessageSnippet(m: QinblyApi.MessageSummary): String = when {
    m.poll != null -> "Enquete"
    m.stickerUrl.isNotBlank() || QinblyStickers.idOf(m.body) != null -> "Figurinha"
    m.imageUrl.isNotBlank() -> "Foto"
    m.audioUrl.isNotBlank() -> "Mensagem de voz"
    m.fileUrl.isNotBlank() -> m.fileName.ifBlank { "Documento" }
    else -> m.body.replace("\n", " ").take(80)
}

/** Menu de uma mensagem (segurar o balão), no estilo do WhatsApp: as opções mudam com o tipo e com quem enviou. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QinblyMessageSheet(
    message: QinblyApi.MessageSummary, anchor: androidx.compose.ui.geometry.Rect?, isOwn: Boolean, pinned: Boolean, myReaction: String, onReact: (String) -> Unit, accent: Color, bg: Color, textColor: Color,
    onDismiss: () -> Unit, onCanceled: (String) -> Unit, onHide: (String) -> Unit, onReport: (String) -> Unit,
    onReply: (QinblyApi.MessageSummary) -> Unit, onTogglePin: (String) -> Unit, onSavedSticker: () -> Unit, onNotice: (String) -> Unit,
    community: Boolean = false, senderName: String = "", onDelete: (() -> Unit)? = null, onBubble: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount() }
    var confirmCancel by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var showForward by remember { mutableStateOf(false) }
    var forwardTo by remember { mutableStateOf("") }
    var showBig by remember { mutableStateOf(false) }
    val kind = when {
        message.poll != null -> MsgKind.POLL
        message.stickerUrl.isNotBlank() || QinblyStickers.idOf(message.body) != null -> MsgKind.STICKER
        message.audioUrl.isNotBlank() -> MsgKind.AUDIO
        message.imageUrl.isNotBlank() -> MsgKind.IMAGE
        message.fileUrl.isNotBlank() -> MsgKind.FILE
        else -> MsgKind.TEXT
    }
    val raw = rawBodyOf(message)
    @Composable
    fun Option(icon: ImageVector, label: String, tint: Color, labelColor: Color = QinblyChatChrome.color?.let { if (QinblyChatChrome.light == true) Color(0xFF15161F) else Color(0xFFF2F4F8) } ?: textColor, flip: Boolean = false, onClick: () -> Unit) {
        Row(
            Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 24.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp).graphicsLayer(scaleX = if (flip) -1f else 1f))
            Text(label, color = labelColor, fontSize = 16.sp)
        }
    }
    fun ensureSticker(favorite: Boolean) {
        val token = prefs.getString("token", null) ?: return
        Thread {
            val main = Handler(Looper.getMainLooper())
            try {
                val path = pathOf(message.stickerUrl)
                var found = QinblyApi.getMyStickers(token).firstOrNull { it.path == path }
                val existed = found != null
                if (found == null) {
                    val tmp = File(context.cacheDir, "saved-sticker-${System.currentTimeMillis()}.png")
                    java.net.URL(message.stickerUrl).openStream().use { i -> FileOutputStream(tmp).use { o -> i.copyTo(o) } }
                    found = try { QinblyApi.createSticker(context, token, tmp, "image/png") } finally { tmp.delete() }
                }
                if (favorite) {
                    val local = context.getSharedPreferences(qinblyAccountFile(context, "qinbly_stickers"), Context.MODE_PRIVATE)
                    local.edit().putStringSet("favs", (local.getStringSet("favs", emptySet()) ?: emptySet()) + found.id).apply()
                }
                main.post { onNotice(if (favorite) "Figurinha nos favoritos." else if (existed) "Essa figurinha já está nas suas." else "Figurinha salva nas suas figurinhas."); onSavedSticker() }
            } catch (e: Exception) { main.post { onNotice(e.message ?: "Não foi possível salvar a figurinha.") } }
        }.start()
    }
    // O menu da mensagem acompanha a cor do fundo escolhido na conversa (sem fundo, mantém o escuro de sempre).
    val chatCol = QinblyChatChrome.color
    val chatLight = QinblyChatChrome.light == true
    val menuBg = if (chatCol == null) bg else if (chatLight) chatCol else androidx.compose.ui.graphics.lerp(chatCol, Color.White, 0.08f)
    val menuText = if (chatCol == null) textColor else if (chatLight) Color(0xFF15161F) else Color(0xFFF2F4F8)
    val menuAccent = if (chatLight) QinblyBrand.Accent else accent
    QinblyDialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { onDismiss() }) {
            val density = androidx.compose.ui.platform.LocalDensity.current
            val screenW = maxWidth
            val screenH = maxHeight
            val navBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
            val usableH = screenH - maxOf(navBottomDp, 40.dp)
            val cardW = 262.dp
            val barW = 262.dp
            val topDp = with(density) { (anchor?.top ?: 0f).toDp() }
            val bottomDp = with(density) { (anchor?.bottom ?: 0f).toDp() }
            val hasAnchor = anchor != null
            val navPx = WindowInsets.navigationBars.getBottom(density)
            val marginPx = maxOf(navPx, with(density) { 48.dp.roundToPx() }) + with(density) { 12.dp.roundToPx() }
            val topMinPx = with(density) { 70.dp.roundToPx() }
            val sidePx = with(density) { 12.dp.roundToPx() }
            val gapPx = with(density) { 8.dp.roundToPx() }
            val anchorBottom = anchor?.bottom
            val anchorTop = anchor?.top
            Column(
                Modifier.layout { measurable, c ->
                    val p = measurable.measure(c.copy(minHeight = 0, maxHeight = (c.maxHeight - marginPx - topMinPx).coerceAtLeast(0)))
                    layout(c.maxWidth, c.maxHeight) {
                        val x = if (isOwn) c.maxWidth - p.width - sidePx else sidePx
                        val below = (anchorBottom?.toInt() ?: 0) + gapPx
                        val fitsBelow = below + p.height <= c.maxHeight - marginPx
                        // Perto do campo de escrever o menu não cabe embaixo: sobe e abre acima da mensagem. Nas outras, abre embaixo.
                        val desired = if (anchorBottom != null) { if (fitsBelow || anchorTop == null) below else anchorTop.toInt() - gapPx - p.height } else (c.maxHeight - p.height) / 2
                        val y = desired.coerceAtMost(c.maxHeight - p.height - marginPx).coerceAtLeast(topMinPx)
                        p.place(x, y)
                    }
                }.width(cardW),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
            if (!community) Row(
                Modifier.width(barW).clip(RoundedCornerShape(30.dp)).background(menuBg).horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                reactionOrder(prefs).forEach { e ->
                    Text(e, fontSize = 24.sp, modifier = Modifier.clip(androidx.compose.foundation.shape.CircleShape)
                        .background(if (myReaction == e) accent.copy(alpha = 0.35f) else Color.Transparent)
                        .clickable { if (myReaction != e) countReaction(prefs, e); onReact(if (myReaction == e) "" else e); onDismiss() }.padding(horizontal = 6.dp, vertical = 3.dp))
                }
            }
        Column(Modifier.width(cardW).clip(RoundedCornerShape(18.dp)).background(menuBg).verticalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalAlignment = Alignment.Start) {
                if (!community) Option(Icons.Default.Reply, "Responder", menuAccent) { onReply(message); onDismiss() }
                if (raw != null) Option(Icons.Default.Reply, "Encaminhar", menuAccent, flip = true) { showForward = true }
                if (kind == MsgKind.STICKER && message.stickerUrl.isNotBlank()) {
                    Option(Icons.Default.Star, "Favoritar", Color(0xFFFFD60A)) { onDismiss(); ensureSticker(true) }
                }
                Option(Icons.Default.VisibilityOff, "Apagar para mim", menuText) { onHide(message.id); onDismiss(); onNotice("Mensagem apagada só para você.") }
                if (if (community) onDelete != null else isOwn) Option(Icons.Default.Delete, if (community) "Excluir mensagem" else "Cancelar envio", Color(0xFFE5484D), Color(0xFFE5484D)) { confirmCancel = true }
                Option(Icons.Default.Info, "Sobre a mensagem", menuAccent) { showInfo = true }
                if (onBubble != null) Option(Icons.Default.Palette, "Cor do balão", menuAccent) { onDismiss(); onBubble() }
                if (!community) Option(Icons.Default.PushPin, if (pinned) "Desafixar" else "Fixar no topo", menuAccent) { onTogglePin(message.id); onDismiss() }
                run {
                    if (kind == MsgKind.TEXT) Option(Icons.Outlined.ContentCopy, "Copiar texto", menuAccent) {
                        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("mensagem", message.body))
                        onNotice("Texto copiado."); onDismiss()
                    }
                    val shareText = when (kind) {
                        MsgKind.TEXT -> message.body; MsgKind.STICKER -> message.stickerUrl; MsgKind.AUDIO -> message.audioUrl
                        MsgKind.IMAGE -> message.imageUrl; MsgKind.FILE -> message.fileUrl; MsgKind.POLL -> ""
                    }
                    val openUrl = when (kind) { MsgKind.AUDIO -> message.audioUrl; MsgKind.IMAGE -> message.imageUrl; MsgKind.FILE -> message.fileUrl; else -> "" }
                    if (openUrl.isNotBlank()) Option(Icons.Default.OpenInNew, when (kind) { MsgKind.AUDIO -> "Abrir áudio"; MsgKind.IMAGE -> "Abrir foto"; else -> "Abrir documento" }, menuAccent) {
                        onDismiss()
                        try { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(openUrl)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        catch (_: Exception) { onNotice("Não foi possível abrir.") }
                    }
                    if (shareText.isNotBlank()) Option(Icons.Default.Share, "Compartilhar", menuAccent) {
                        onDismiss()
                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                        context.startActivity(android.content.Intent.createChooser(send, "Compartilhar").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                    if (kind == MsgKind.STICKER && message.stickerUrl.isNotBlank() && !isOwn) Option(Icons.Default.Star, "Salvar nas minhas figurinhas", Color(0xFFFFD60A)) { onDismiss(); ensureSticker(false) }
                    if (!isOwn && !community) Option(Icons.Default.Flag, "Denunciar mensagem", Color(0xFFE5484D), Color(0xFFE5484D)) { onReport(message.id) }
                }
            }
        }
    }
            }
    if (showBig) {
        QinblyDialog(onDismissRequest = { showBig = false }) {
            AsyncImage(model = message.stickerUrl, contentDescription = "Figurinha", modifier = Modifier.fillMaxWidth().padding(16.dp).clickable { showBig = false })
        }
    }
    if (showForward) {
        AlertDialog(
            onDismissRequest = { showForward = false },
            title = { Text("Encaminhar para") },
            text = { QinblyClearFocusWhenKeyboardCloses();
                OutlinedTextField(value = forwardTo, onValueChange = { forwardTo = it.take(40) }, singleLine = true, placeholder = { Text("@usuário") })
            },
            confirmButton = {
                TextButton(onClick = {
                    val token = prefs.getString("token", null)
                    val to = forwardTo.trim().removePrefix("@")
                    val body = raw
                    showForward = false; onDismiss()
                    if (token != null && to.isNotBlank() && body != null) Thread {
                        val main = Handler(Looper.getMainLooper())
                        try { QinblyApi.sendMessage(token, to, body); main.post { onNotice("Mensagem encaminhada para @$to.") } }
                        catch (e: Exception) { main.post { onNotice(e.message ?: "Não foi possível encaminhar.") } }
                    }.start()
                }) { Text("Encaminhar", color = accent) }
            },
            dismissButton = { TextButton(onClick = { showForward = false }) { Text("Cancelar") } }
        )
    }
    if (showInfo) {
        fun fmt(iso: String): String = try { java.time.Instant.parse(iso).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm")) } catch (_: Exception) { iso }
        val tipo = when (kind) { MsgKind.TEXT -> "Texto"; MsgKind.STICKER -> "Figurinha"; MsgKind.AUDIO -> "Mensagem de voz"; MsgKind.IMAGE -> "Foto"; MsgKind.FILE -> "Documento"; MsgKind.POLL -> "Enquete" }
        @Composable
        fun InfoRow(label: String, value: String) {
            Column {
                Text(label, color = menuText.copy(alpha = 0.6f), fontSize = 13.sp)
                Text(value, color = menuText, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
            }
        }
        QinblyDialog(onDismissRequest = { showInfo = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).clip(RoundedCornerShape(24.dp)).background(menuBg).padding(20.dp)) {
                Text("Sobre a mensagem", color = menuText, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Spacer(Modifier.height(14.dp))
                if (kind == MsgKind.STICKER && message.stickerUrl.isNotBlank()) AsyncImage(model = message.stickerUrl, contentDescription = "Figurinha", modifier = Modifier.size(140.dp).align(Alignment.CenterHorizontally).padding(bottom = 12.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(androidx.compose.ui.graphics.lerp(menuBg, menuText, 0.07f)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    InfoRow("Tipo", tipo)
                    InfoRow("Enviada por", if (isOwn) "Você" else if (community && senderName.isNotBlank()) senderName else "A outra pessoa")
                    InfoRow("Enviada", fmt(message.createdAt))
                    if (!community) InfoRow("Visto", if (message.readAt.isNotBlank()) fmt(message.readAt) else "Ainda não vista")
                    if (kind == MsgKind.AUDIO) InfoRow("Ouvido", if (message.audioPlayedAt.isNotBlank()) fmt(message.audioPlayedAt) else "Ainda não ouvido")
                }
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(androidx.compose.ui.graphics.lerp(menuBg, menuText, 0.14f)).clickable { showInfo = false }.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                    Text("Fechar", color = menuText, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                }
            }
        }
    }
    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text(if (community) "Excluir mensagem?" else "Cancelar envio?") },
            text = { Text(if (community) "A mensagem será apagada para todos da comunidade. Não dá para desfazer." else "A mensagem será apagada para você e para a outra pessoa. Não dá para desfazer.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmCancel = false
                    val token = prefs.getString("token", null)
                    onDismiss()
                    if (community) { onDelete?.invoke(); return@TextButton }
                    if (token != null) Thread {
                        val main = Handler(Looper.getMainLooper())
                        try { QinblyApi.deleteMessage(token, message.id); main.post { onCanceled(message.id); onNotice("Envio cancelado.") } }
                        catch (e: Exception) { main.post { onNotice(e.message ?: "Não foi possível cancelar o envio.") } }
                    }.start()
                }) { Text("Cancelar envio", color = Color(0xFFE5484D)) }
            },
            dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text("Voltar") } }
        )
    }
}
