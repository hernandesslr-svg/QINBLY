package app.qinbly.android

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.clickable
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Nightlife
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.SentimentVerySatisfied
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.json.JSONArray
import org.json.JSONObject

private val Panel: Color get() = if (QiblyTheme.dark) Color(0xFF1F1F21) else Color.White
private val FieldBg: Color get() = if (QiblyTheme.dark) Color(0xFF262628) else Color(0xFFE4E6EB)
/** Texto principal e dica das telas de painel: branco/cinza no escuro, preto/cinza no claro. */
private val Ink: Color get() = if (QiblyTheme.dark) Color.White else Color(0xFF111111)
private val Hint: Color get() = if (QiblyTheme.dark) Color(0xFF8E87A8) else Color(0xFF666B78)
private const val STICKER_BASE = "https://qinbly.pages.dev/storage/v1/object/public/post-media/"

private fun sess(c: Context) = c.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount()
private fun main(block: () -> Unit) { Handler(Looper.getMainLooper()).post(block) }


/** Dentro de QinblyDialog o recuo dos botões do celular já foi aplicado na janela inteira. */
internal val LocalQinblyNavHandled = androidx.compose.runtime.compositionLocalOf { false }

/** Altura da barra de botões do celular, medida de três formas (insets do Compose, métricas da janela do app e medida do sistema). */
@Composable
internal fun qinblyNavBarPadding(floor: androidx.compose.ui.unit.Dp = 98.dp, ignoreHandled: Boolean = false): androidx.compose.ui.unit.Dp {
    // ignoreHandled: uma janela nova (Dialog) não herda o recuo da janela que a abriu.
    if (!ignoreHandled && LocalQinblyNavHandled.current) return 0.dp
    val density = androidx.compose.ui.platform.LocalDensity.current
    val context = LocalContext.current
    val fromCompose = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
    val measured = remember {
        val res = context.resources
        val d = res.displayMetrics.density
        var activity: Context? = context
        while (activity is android.content.ContextWrapper && activity !is android.app.Activity) activity = activity.baseContext
        var fromWindow = 0f
        if (android.os.Build.VERSION.SDK_INT >= 30 && activity is android.app.Activity) {
            try { fromWindow = activity.windowManager.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(android.view.WindowInsets.Type.navigationBars()).bottom / d } catch (_: Exception) { }
        }
        val gesture = try { android.provider.Settings.Secure.getInt(context.contentResolver, "navigation_mode", 0) == 2 } catch (_: Exception) { false }
        val id = res.getIdentifier("navigation_bar_height", "dimen", "android")
        val sys = if (id > 0) res.getDimensionPixelSize(id) / d else 0f
        maxOf(fromWindow, if (gesture) minOf(sys, 24f) else sys)
    }
    // Mínimo fixo: em alguns aparelhos todas as medições chegam zeradas dentro de janelas flutuantes.
    return maxOf(fromCompose, measured.dp, floor)
}

/**
 * Padrão do app: campo de texto só fica "aceso" (borda azul e cursor piscando) com o teclado aberto.
 * Quando o teclado fecha (voltar, descer, tocar fora), a seleção sai do campo. Chamar uma vez dentro de cada janela
 * (tela principal, QinblyDialog e AlertDialog com campo de texto); cada janela tem o próprio teclado e o próprio foco.
 */
@Composable
internal fun QinblyClearFocusWhenKeyboardCloses() {
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val open = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
    val wasOpen = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(open) {
        if (wasOpen.value && !open) focus.clearFocus()
        wasOpen.value = open
    }
}

/**
 * Padrão de toda conversa: quando o teclado abre ou fecha, a lista de mensagens volta para o fim (última mensagem
 * sempre visível, nunca escondida embaixo). Se a pessoa estiver lendo mensagens bem antigas, não puxa a lista.
 */
@Composable
internal fun QinblyKeepChatAtBottom(state: androidx.compose.foundation.lazy.LazyListState, lastIndex: Int) {
    val open = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
    val last = androidx.compose.runtime.rememberUpdatedState(lastIndex)
    val first = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(open) {
        if (first.value) { first.value = false; return@LaunchedEffect }
        // O teclado leva uns instantes para terminar de abrir/fechar: confirma a posição algumas vezes.
        repeat(4) {
            val l = last.value
            if (l >= 0) {
                val seen = state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                if (seen >= l - 12) state.scrollToItem(l)
            }
            kotlinx.coroutines.delay(120)
        }
    }
}

/**
 * Padrão de todo campo de texto que filtra o que a pessoa digita (nome de usuário etc.): o cursor fica onde a pessoa
 * colocou, mesmo quando um caractere não permitido é descartado. Só a pessoa move o cursor.
 */
internal fun qinblySanitized(new: androidx.compose.ui.text.input.TextFieldValue, sanitize: (String) -> String): androidx.compose.ui.text.input.TextFieldValue {
    val clean = sanitize(new.text)
    // Nada mudou: devolve o valor original, com a palavra que o teclado está montando (composição).
    // Recriar o TextFieldValue apagava essa palavra e o teclado deixava de mostrar a faixa de sugestões.
    if (clean == new.text) return new
    val pos = sanitize(new.text.take(new.selection.end)).length.coerceAtMost(clean.length)
    return androidx.compose.ui.text.input.TextFieldValue(clean, androidx.compose.ui.text.TextRange(pos))
}

/** Espacinho padrão entre qualquer barra de escrever (comentário, mensagem, legenda) e o teclado aberto. */
internal val QinblyKeyboardGap = 6.dp

/**
 * Folga de baixo de uma barra de escrever, igual no app todo: teclado aberto = espacinho fixo colado nele;
 * teclado fechado = acima dos botões do celular. Precisa ser chamada DENTRO da janela da barra (o Dialog recebe o teclado,
 * a tela de trás não), por isso não dá para ler o teclado lá fora e repassar.
 */
@Composable
internal fun qinblyInputBottomPadding(closedExtra: androidx.compose.ui.unit.Dp = 0.dp): androidx.compose.ui.unit.Dp {
    val imeOpen = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
    val nav = qinblyNavBarPadding()
    return if (imeOpen) QinblyKeyboardGap else nav + closedExtra
}

/**
 * Quanto o teclado ocupa a partir do FUNDO da janela do Dialog (px), 0 se fechado. Soma duas leituras e vale a maior:
 * a inserção do teclado do Compose e a área visível da janela (que continua certa mesmo quando a inserção não chega ao Dialog).
 * Precisa ser chamada DENTRO do Dialog. O teclado só deve abrir depois da primeira medida (a medida de "fechado" vira a base).
 */
/**
 * Telas em Dialog com campo de texto: sem isto a janela do Dialog não recebe a altura do teclado (o campo fica escondido atrás dele).
 * Com RESIZE o Android passa a informar o teclado, e a medição abaixo faz o campo subir.
 */
@androidx.compose.runtime.Composable
internal fun QinblyDialogKeyboardResize() {
    val v = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(v) {
        (v.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        onDispose { }
    }
}

@Composable
internal fun qinblyKeyboardHeightPx(): Int {
    val view = androidx.compose.ui.platform.LocalView.current
    val imePx = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current)
    var openGap by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.DisposableEffect(view) {
        val rect = android.graphics.Rect()
        var baseline = -1
        val listener = android.view.ViewTreeObserver.OnGlobalLayoutListener {
            view.getWindowVisibleDisplayFrame(rect)
            val gap = view.rootView.height - rect.bottom
            if (baseline < 0 || gap < baseline) baseline = gap
            openGap = if (gap - baseline > view.rootView.height / 7) gap else 0
        }
        view.viewTreeObserver.addOnGlobalLayoutListener(listener)
        onDispose { view.viewTreeObserver.removeOnGlobalLayoutListener(listener) }
    }
    return maxOf(imePx, openGap)
}

/** Letras menores só dentro do conteúdo informado (usado nas telas de story). */
@Composable
internal fun QinblySmallText(content: @Composable () -> Unit) {
    val base = androidx.compose.ui.platform.LocalDensity.current
    val smaller = androidx.compose.ui.unit.Density(base.density, fontScale = minOf(base.fontScale, 1f) * 0.86f)
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides smaller) { content() }
}

/** Igual ao Dialog do Compose, mas as telas que ocupam a janela inteira terminam sempre acima dos botões do celular. */
@Composable
internal fun QinblyDialog(
    onDismissRequest: () -> Unit,
    properties: androidx.compose.ui.window.DialogProperties = androidx.compose.ui.window.DialogProperties(),
    lift: Boolean = false,
    smallText: Boolean = false,
    content: @Composable () -> Unit
) {
    val pad = if (lift && !properties.decorFitsSystemWindows) qinblyNavBarPadding(ignoreHandled = true) else 0.dp
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        QinblyClearFocusWhenKeyboardCloses()
        if (lift) androidx.compose.runtime.CompositionLocalProvider(LocalQinblyNavHandled provides true) {
            Box(Modifier.padding(bottom = pad)) { content() }
        } else if (smallText) QinblySmallText { content() } else content()
    }
}

/** Aviso que aparece por cima de qualquer janela (o aviso normal fica escondido atrás das folhas). */
@Composable
internal fun qinblyToast(@Suppress("UNUSED_PARAMETER") original: (String) -> Unit): (String) -> Unit {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    return { m -> android.widget.Toast.makeText(ctx, m, android.widget.Toast.LENGTH_LONG).show() }
}


// ───────── Ícones de verdade no lugar de símbolos/emojis usados como botão ─────────
private fun glyph(v: androidx.compose.ui.graphics.vector.ImageVector, color: Color, size: androidx.compose.ui.unit.Dp, modifier: Modifier): @Composable () -> Unit =
    { androidx.compose.material3.Icon(v, contentDescription = null, tint = color, modifier = modifier.size(size)) }

@Composable internal fun QinblyCloseIcon(color: Color, size: androidx.compose.ui.unit.Dp = 18.dp, modifier: Modifier = Modifier) = glyph(QinblyIcon.Close, color, size, modifier)()
@Composable internal fun QinblyCheckIcon(color: Color, size: androidx.compose.ui.unit.Dp = 18.dp, modifier: Modifier = Modifier) = glyph(QinblyIcon.Check, color, size, modifier)()
@Composable internal fun QinblySendIcon(color: Color, size: androidx.compose.ui.unit.Dp = 20.dp, modifier: Modifier = Modifier) = glyph(QinblyIcon.Send, color, size, modifier)()
@Composable internal fun QinblyBackIcon(color: Color, size: androidx.compose.ui.unit.Dp = 22.dp, modifier: Modifier = Modifier) = glyph(QinblyIcon.ArrowBack, color, size, modifier)()
@Composable internal fun QinblyIconOf(v: androidx.compose.ui.graphics.vector.ImageVector, color: Color, size: androidx.compose.ui.unit.Dp = 20.dp, modifier: Modifier = Modifier) = glyph(v, color, size, modifier)()

/** Tela inteira com seta de voltar no topo (no lugar das "abinhas" que subiam de baixo). */
@Composable
internal fun QinblyFullScreen(
    title: String,
    onDismiss: () -> Unit,
    background: Color = Panel,
    contentColor: Color = Ink,
    scroll: Boolean = true,
    headerContent: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    QinblyDialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false),
        lift = false
    ) {
        val nav = qinblyNavBarPadding()
        val density = androidx.compose.ui.platform.LocalDensity.current
        val imeOpen = androidx.compose.foundation.layout.WindowInsets.ime.getBottom(density) > 0
        Column(Modifier.fillMaxSize().background(background).statusBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(start = 4.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(CircleShape).clickable { onDismiss() }, contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(Modifier.size(24.dp)) {
                        val w = size.minDimension
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(w * 0.64f, w * 0.18f); lineTo(w * 0.30f, w * 0.5f); lineTo(w * 0.64f, w * 0.82f)
                        }
                        drawPath(path, contentColor, style = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.1f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                    }
                }
                if (headerContent != null) headerContent() else Text(title, color = contentColor, fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp))
            }
            val body = Modifier.weight(1f).fillMaxWidth()
            val bottom = if (imeOpen) 0.dp else nav
            if (scroll) Column(
                body.verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottom + 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) { content() }
            else Column(body.padding(bottom = bottom)) { content() }
        }
    }
}

/** Mantido pelo nome antigo: agora abre em tela inteira. */
@Composable
internal fun QinblyBottomPanel(title: String, onDismiss: () -> Unit, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) =
    QinblyFullScreen(title, onDismiss, content = content)

@Composable
private fun BigButton(text: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(28.dp)).background(color).clickable { onClick() }.padding(vertical = 17.dp), contentAlignment = Alignment.Center) {
        Text(text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

/** Campo de texto arredondado (pílula) usado nas telas novas. No tema claro: fundo branco, contorno e letras pretas. */
@Composable
internal fun QinblyPillField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, maxLines: Int = 1) {
    val light = !QiblyTheme.dark
    val shape = RoundedCornerShape(26.dp)
    Box(modifier.clip(shape).background(if (light) Color.White else FieldBg).then(if (light) Modifier.border(1.5.dp, Color.Black, shape) else Modifier).padding(horizontal = 20.dp, vertical = 16.dp)) {
        if (value.isEmpty()) Text(hint, color = if (light) Color(0xFF6B6F7A) else Color(0xFF8E87A8), fontSize = 16.sp)
        BasicTextField(value, onChange, textStyle = TextStyle(color = Ink, fontSize = 16.sp), cursorBrush = SolidColor(Ink), maxLines = maxLines, modifier = Modifier.fillMaxWidth())
    }
}


internal fun qinblyAgo(iso: String): String = try {
    val m = java.time.Duration.between(java.time.OffsetDateTime.parse(iso).toInstant(), java.time.Instant.now()).toMinutes()
    when { m < 1 -> "agora"; m < 60 -> "há ${m} min"; m < 1440 -> "há ${m / 60} h"; else -> "há ${m / 1440} d" }
} catch (_: Exception) { "" }

// ───────── Pacotes de figurinhas da comunidade ─────────
private data class Pack(val id: String, val name: String, val owner: String, val paths: List<String>)

@Composable
internal fun QinblyStickerPacksDialog(accent: Color, onDismiss: () -> Unit, onNotice: (String) -> Unit) {
    val onNotice: (String) -> Unit = qinblyToast(onNotice)
    val context = LocalContext.current
    val prefs = remember { sess(context) }
    var packs by remember { mutableStateOf<List<Pack>?>(null) }
    var name by remember { mutableStateOf("") }
    var refresh by remember { mutableStateOf(0) }
    LaunchedEffect(refresh) {
        val token = prefs.getString("token", null)
        if (token.isNullOrBlank()) { packs = emptyList(); return@LaunchedEffect }
        packs = try {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val a = JSONArray(QinblyApi.rest(token, "GET", "sticker_packs?select=id,name,profiles(username),sticker_pack_items(path)&order=created_at.desc&limit=30"))
                (0 until a.length()).map { i ->
                    val o = a.getJSONObject(i); val items = o.optJSONArray("sticker_pack_items") ?: JSONArray()
                    Pack(o.getString("id"), o.optString("name"), o.optJSONObject("profiles")?.optString("username").orEmpty(), (0 until items.length()).map { items.getJSONObject(it).optString("path") })
                }
            }
        } catch (_: Exception) { packs ?: emptyList() }
    }
    fun publish() {
        val token = prefs.getString("token", null); val uid = QinblyApi.currentUserId(prefs)
        if (token.isNullOrBlank() || uid.isNullOrBlank()) { onNotice("Entre na sua conta."); return }
        if (name.isBlank()) { onNotice("Dê um nome ao pacote."); return }
        val n = name.trim()
        Thread {
            try {
                val mine = QinblyApi.getMyStickers(token)
                if (mine.isEmpty()) throw IllegalStateException("Crie figurinhas primeiro.")
                val r = JSONArray(QinblyApi.rest(token, "POST", "sticker_packs", JSONObject().put("name", n).toString(), "return=representation"))
                val pid = r.getJSONObject(0).getString("id")
                val items = JSONArray(); mine.forEach { items.put(JSONObject().put("pack_id", pid).put("path", it.path)) }
                QinblyApi.rest(token, "POST", "sticker_pack_items", items.toString(), "return=minimal")
                main { name = ""; onNotice("Pacote publicado."); refresh++ }
            } catch (e: Exception) { main { onNotice(e.message ?: "Não foi possível publicar.") } }
        }.start()
    }
    fun add(p: Pack) {
        val token = prefs.getString("token", null); val uid = QinblyApi.currentUserId(prefs)
        if (token.isNullOrBlank() || uid.isNullOrBlank()) return
        Thread {
            try {
                val have = QinblyApi.getMyStickers(token).map { it.path }.toSet()
                val items = JSONArray(); p.paths.filter { it !in have }.forEach { items.put(JSONObject().put("owner_id", uid).put("path", it)) }
                if (items.length() > 0) QinblyApi.rest(token, "POST", "user_stickers", items.toString(), "return=minimal")
                main { onNotice(if (items.length() > 0) "${items.length()} figurinhas adicionadas." else "Você já tem todas.") }
            } catch (e: Exception) { main { onNotice(e.message ?: "Não foi possível adicionar.") } }
        }.start()
    }
    QinblyBottomPanel("Pacotes de figurinhas", onDismiss) {
        Text("Publique as suas figurinhas como um pacote e adicione as da comunidade.", color = Ink, fontSize = 16.sp)
        QinblyPillField(name, { name = it.take(40) }, "Nome do meu pacote", Modifier.fillMaxWidth())
        BigButton("Publicar meu pacote", accent, Modifier.fillMaxWidth()) { publish() }
        Text("Publicar usa todas as suas figurinhas atuais.", color = Hint, fontSize = 14.sp)
        val list = packs
        if (list == null) Text("Carregando…", color = Ink, fontSize = 16.sp)
        else if (list.isEmpty()) Text("Nenhum pacote ainda. Seja o primeiro!", color = Ink, fontSize = 16.sp)
        else list.forEach { p ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(FieldBg).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p.name, color = Ink, fontWeight = FontWeight.Medium, fontSize = 18.sp)
                        Text("por @${p.owner} • ${p.paths.size} figurinhas", color = Ink, fontSize = 14.sp)
                    }
                    Text("Adicionar", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(accent).clickable { add(p) }.padding(horizontal = 16.dp, vertical = 10.dp))
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(p.paths.take(8)) { path -> AsyncImage(model = STICKER_BASE + path, contentDescription = null, modifier = Modifier.size(64.dp)) }
                }
            }
        }
    }
}











// ───────── Nome do lugar na aba Perto de mim e nas publicações ─────────
private fun qinblyNoAccent(s: String): String =
    java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").lowercase().trim()

private val qinblyStateSiglas: Map<String, String> = mapOf(
    "Acre" to "AC", "Alagoas" to "AL", "Amapá" to "AP", "Amazonas" to "AM", "Bahia" to "BA", "Ceará" to "CE", "Distrito Federal" to "DF",
    "Espírito Santo" to "ES", "Goiás" to "GO", "Maranhão" to "MA", "Mato Grosso" to "MT", "Mato Grosso do Sul" to "MS", "Minas Gerais" to "MG",
    "Pará" to "PA", "Paraíba" to "PB", "Paraná" to "PR", "Pernambuco" to "PE", "Piauí" to "PI", "Rio de Janeiro" to "RJ", "Rio Grande do Norte" to "RN",
    "Rio Grande do Sul" to "RS", "Rondônia" to "RO", "Roraima" to "RR", "Santa Catarina" to "SC", "São Paulo" to "SP", "Sergipe" to "SE", "Tocantins" to "TO"
).mapKeys { qinblyNoAccent(it.key) }

/** "Vilhena, Rondônia" → "Vilhena, RO" (nome da cidade inteiro, estado em sigla). */
internal fun qinblyFullPlace(place: String): String {
    val city = place.substringBefore(",").trim()
    val state = place.substringAfter(",", "").trim()
    if (city.isBlank()) return ""
    val sigla = qinblyStateSiglas[qinblyNoAccent(state)] ?: (if (state.length == 2) state.uppercase() else state)
    return if (sigla.isBlank()) city else "$city, $sigla"
}


/** Aviso curto do sistema, que aparece por cima de qualquer tela (o aviso do app fica escondido atrás de telas cheias, como o editor). */
internal fun qinblyToastNow(context: Context, message: String) {
    // Cancelamentos internos (a tela fechou no meio de uma tarefa) não são erro para o usuário.
    if (message.contains("left the composition", ignoreCase = true) || message.contains("was cancelled", ignoreCase = true) || message.contains("JobCancellation", ignoreCase = true)) return
    android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
}


/**
 * Tela cheia "por cima do app" SEM abrir outra janela: fica na janela principal, onde o teclado sobe o campo (igual chat, comentários e pesquisa).
 * Quem chama usa QinblyOverlayLayer { ... }; o conteúdo é desenhado pelo QinblyOverlayHost, no topo do app.
 */
internal object QinblyOverlay {
    class Layer(val content: @androidx.compose.runtime.Composable () -> Unit)
    val layers = androidx.compose.runtime.mutableStateListOf<Layer>()
}

@androidx.compose.runtime.Composable
internal fun QinblyOverlayLayer(content: @androidx.compose.runtime.Composable () -> Unit) {
    val latest by androidx.compose.runtime.rememberUpdatedState(content)
    androidx.compose.runtime.DisposableEffect(Unit) {
        val layer = QinblyOverlay.Layer { latest() }
        QinblyOverlay.layers.add(layer)
        onDispose { QinblyOverlay.layers.remove(layer) }
    }
}

@androidx.compose.runtime.Composable
internal fun QinblyOverlayHost() {
    val layers = QinblyOverlay.layers
    if (layers.isNotEmpty()) {
        androidx.compose.foundation.layout.Box(
            androidx.compose.ui.Modifier.fillMaxSize().zIndex(1000f)
                .pointerInput(Unit) { androidx.compose.foundation.gestures.detectTapGestures { } }
        ) {
            layers.toList().forEach { layer -> androidx.compose.runtime.key(layer) { layer.content() } }
        }
    }
}
