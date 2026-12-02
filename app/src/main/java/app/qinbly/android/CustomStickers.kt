package app.qinbly.android

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import android.content.Context
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.ui.layout.layout
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * Monta a imagem da figurinha (512x512, PNG): corta a foto em quadrado e, se pedido, tira o fundo deixando só a pessoa.
 * Sem tirar o fundo, a figurinha fica com cantos arredondados e uma borda branca.
 * O arquivo volta em [onDone] na thread principal; [info] traz um aviso (por exemplo, "não achei uma pessoa").
 */
internal fun qinblyMakeSticker(context: Context, uri: Uri, onDone: (File?, String) -> Unit) {
    val main = Handler(Looper.getMainLooper())
    Thread {
        var file: File? = null
        var info = ""
        try {
            val loaded = fxLoadUpright(context, uri)
            val side = min(loaded.width, loaded.height)
            val cropped = Bitmap.createBitmap(loaded, (loaded.width - side) / 2, (loaded.height - side) / 2, side, side)
            if (cropped !== loaded) loaded.recycle()
            val square = Bitmap.createScaledBitmap(cropped, 512, 512, true)
            if (square !== cropped) cropped.recycle()
            var result: Bitmap? = null
            if (result == null) {
                val out = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                val round = Path().apply { addRoundRect(RectF(0f, 0f, 512f, 512f), 72f, 72f, Path.Direction.CW) }
                canvas.save()
                canvas.clipPath(round)
                canvas.drawBitmap(square, 0f, 0f, null)
                canvas.restore()
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 14f; color = AColor.WHITE }
                canvas.drawRoundRect(RectF(7f, 7f, 505f, 505f), 66f, 66f, border)
                result = out
            }
            square.recycle()
            val f = File(context.cacheDir, "qinbly-sticker-${System.currentTimeMillis()}.png")
            FileOutputStream(f).use { result.compress(Bitmap.CompressFormat.PNG, 100, it) }
            result.recycle()
            file = f
        } catch (t: Throwable) {
            info = "Não foi possível criar a figurinha com essa foto."
        }
        main.post { onDone(file, info) }
    }.start()
}

/** Janela "Criar figurinha": escolhe uma foto, decide se tira o fundo e salva na sua coleção. */
@Composable
internal fun QinblyStickerCreateDialog(accent: Color, onNotice: (String) -> Unit, onDismiss: () -> Unit, onCreated: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount() }
    var busy by remember { mutableStateOf(false) }
    val picker = rememberQinblyPhotoLauncher { source ->
        if (source == null) { onDismiss(); return@rememberQinblyPhotoLauncher }
        val token = prefs.getString("token", null)
        if (token.isNullOrBlank()) { onNotice("Entre na sua conta para criar figurinhas."); onDismiss(); return@rememberQinblyPhotoLauncher }
        busy = true
        qinblyMakeSticker(context, source) { file, info ->
            if (file == null) { busy = false; onNotice(info.ifBlank { "Não foi possível criar a figurinha." }); onDismiss(); return@qinblyMakeSticker }
            Thread {
                val main = Handler(Looper.getMainLooper())
                try {
                    QinblyApi.createSticker(context, token, file, "image/png")
                    main.post { busy = false; onNotice("Figurinha criada."); onCreated(); onDismiss() }
                } catch (e: Exception) {
                    main.post { busy = false; onNotice(e.message ?: "Não foi possível salvar a figurinha."); onDismiss() }
                } finally { file.delete() }
            }.start()
        }
    }
    LaunchedEffect(Unit) { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    if (busy) {
        QinblyDialog(onDismissRequest = {}) { CircularProgressIndicator(color = accent, modifier = Modifier.size(36.dp)) }
    }
}

/** Faixa "Minhas figurinhas": toque para enviar, segure para excluir. Some se você ainda não criou nenhuma. */
@Composable
internal fun QinblyCustomStickerRow(accent: Color, textColor: Color, refreshKey: Int, onPick: (QinblyApi.CustomSticker) -> Unit, onNotice: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount() }
    var list by remember { mutableStateOf<List<QinblyApi.CustomSticker>>(emptyList()) }
    LaunchedEffect(refreshKey) {
        val token = prefs.getString("token", null)
        list = if (token.isNullOrBlank()) emptyList() else try {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { QinblyApi.getMyStickers(token) }
        } catch (_: Exception) { emptyList() }
    }
    if (list.isEmpty()) return
    Column(modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
        Text("Minhas figurinhas", color = textColor.copy(alpha = 0.65f), fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(list, key = { it.id }) { sticker ->
                Box(
                    Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.07f)).padding(4.dp)
                        .pointerInput(sticker.id) {
                            detectTapGestures(
                                onTap = { onPick(sticker) },
                                onLongPress = {
                                    val token = prefs.getString("token", null) ?: return@detectTapGestures
                                    list = list.filterNot { it.id == sticker.id }
                                    Thread {
                                        try { QinblyApi.deleteSticker(token, sticker.id) }
                                        catch (_: Exception) { Handler(Looper.getMainLooper()).post { onNotice("Não foi possível excluir a figurinha.") } }
                                    }.start()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(model = sticker.url, contentDescription = "Figurinha", modifier = Modifier.size(56.dp))
                }
            }
        }
    }
}

/** Categorias de emojis do painel (a primeira, "carinhas", mostra também os usados recentemente). */
private val QINBLY_EMOJI_SETS: List<List<String>> = listOf(
    "😀 😃 😄 😁 😆 😅 🤣 😂 🙂 🙃 😉 😊 😇 🥰 😍 🤩 😘 😗 😚 😙 🥲 😋 😛 😜 🤪 😝 🤑 🤗 🤭 🫢 🤫 🤔 🫡 🤐 🤨 😐 😑 😶 🫥 😏 😒 🙄 😬 😮‍💨 🤥 😌 😔 😪 🤤 😴 😷 🤒 🤕 🤢 🤮 🥵 🥶 🥴 😵 🤯 🤠 🥳 🥸 😎 🤓 🧐 😕 🫤 😟 🙁 😮 😯 😲 😳 🥺 🥹 😦 😧 😨 😰 😥 😢 😭 😱 😖 😣 😞 😓 😩 😫 🥱 😤 😡 😠 🤬 😈 👿 💀 🤡 👻 👽 🤖".split(" "),
    "👍 👎 👊 ✊ 🤛 🤜 👏 🙌 🫶 👐 🤲 🤝 🙏 ✌️ 🤞 🫰 🤟 🤘 👌 🤌 🤏 👈 👉 👆 👇 ☝️ ✋ 🤚 🖐️ 🖖 👋 🤙 💪 🦾 🖕 ✍️ 🤳 💅 👀 👅 👄 🫦".split(" "),
    "❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❤️‍🔥 💕 💞 💓 💗 💖 💘 💝 💟 ♥️ 😻 💋 💌 💐 🌹 🥀 🌷 🌸 🌺 ✨ 💫 ⭐ 🌟 🔥".split(" "),
    "🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🙈 🙉 🙊 🐔 🐧 🐦 🦆 🦅 🦉 🦇 🐺 🐗 🐴 🦄 🐝 🦋 🐌 🐞 🐢 🐍 🦖 🐙 🦀 🐠 🐬 🐳 🦈 🐊 🐘 🦒 🌵 🌴 🌳 🍀 🌈 ☀️ 🌙 ⛅ ⚡ ❄️".split(" "),
    "🍎 🍊 🍋 🍌 🍉 🍇 🍓 🫐 🍒 🍑 🥭 🍍 🥥 🥑 🍅 🌽 🥕 🥔 🍞 🧀 🥚 🍳 🥓 🍔 🍟 🌭 🍕 🌮 🌯 🍝 🍜 🍣 🍤 🍦 🍩 🍪 🎂 🍰 🍫 🍬 🍿 ☕ 🍵 🥤 🍺 🍻 🥂 🍷 🍹".split(" "),
    "⚽ 🏀 🏈 ⚾ 🎾 🏐 🏉 🎱 🏓 🥊 🥋 ⛳ 🏹 🎣 🏆 🥇 🥈 🥉 🏅 🎮 🕹️ 🎲 🎯 🎳 🎭 🎨 🎬 🎤 🎧 🎸 🎹 🥁 🎷 🎺 🎻 🎉 🎊 🎈 🎁".split(" "),
    "🚗 🚕 🚙 🚌 🏎️ 🚓 🚑 🚒 🚚 🚲 🛵 🏍️ ✈️ 🚀 🛸 🚁 ⛵ 🚤 🚢 🚂 🏠 🏢 🏰 🗽 🗼 🌋 🏖️ 🏝️ ⛰️ 🗻 🌅 🌃 🌉 🎡 🎢".split(" "),
    "⌚ 📱 💻 ⌨️ 🖥️ 📷 📹 🎥 📺 📻 ⏰ 💡 🔦 🔋 💰 💳 💎 🔧 🔨 🔑 🔒 🔮 🧿 📚 📖 ✏️ 📝 📌 📎 ✂️ 📦 💯 ✅ ❌ ❗ ❓ 🚫 ♻️ 🔔 🎵".split(" ")
)
private val QINBLY_EMOJI_ICONS: List<Pair<ImageVector, String>> = listOf(
    Icons.Outlined.EmojiEmotions to "Carinhas", Icons.Outlined.ThumbUp to "Gestos", Icons.Outlined.FavoriteBorder to "Corações",
    Icons.Outlined.Pets to "Animais", Icons.Outlined.Restaurant to "Comida", Icons.Outlined.SportsSoccer to "Esportes",
    Icons.Outlined.DirectionsCar to "Viagens", Icons.Outlined.Lightbulb to "Objetos"
)

/**
 * Painel de emojis e figurinhas (padrão do app): fileira de categorias em cima (rola para o lado), o quadradinho de figurinhas
 * primeiro. Emojis: "Usados recentemente" + a categoria. Figurinhas: "Uso recente" (com o botão Criar) e "Figurinhas salvas".
 * [onEmoji] recebe o emoji tocado; se for nulo, o painel mostra só figurinhas.
 */
@Composable
internal fun QinblyStickerGrid(accent: Color, cardColor: Color, textColor: Color, refreshKey: Int, onCreate: () -> Unit, onPick: (QinblyApi.CustomSticker) -> Unit, onNotice: (String) -> Unit, modifier: Modifier = Modifier, bleed: androidx.compose.ui.unit.Dp = 0.dp, onEmoji: ((String) -> Unit)? = null) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount() }
    val local = remember { context.getSharedPreferences(qinblyAccountFile(context, "qinbly_stickers"), Context.MODE_PRIVATE) }
    var list by remember { mutableStateOf<List<QinblyApi.CustomSticker>>(emptyList()) }
    var loadedOnce by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<QinblyApi.CustomSticker?>(null) }
    // -1 = figurinhas; 0.. = categorias de emojis
    var view by remember { mutableStateOf(if (onEmoji == null) -1 else 0) }
    var recents by remember { mutableStateOf((local.getString("recents", "") ?: "").split(",").filter { it.isNotBlank() }) }
    var favs by remember { mutableStateOf(local.getStringSet("favs", emptySet()) ?: emptySet()) }
    var emojiRecents by remember { mutableStateOf((local.getString("emoji_recents", "") ?: "").split("|").filter { it.isNotBlank() }) }
    LaunchedEffect(refreshKey) {
        val token = prefs.getString("token", null)
        if (!token.isNullOrBlank()) {
            try {
                val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { QinblyApi.getMyStickers(token) }
                // Figurinha recém-criada já entra em "Uso recente".
                if (loadedOnce) {
                    val known = list.map { it.id }.toSet()
                    val fresh = loaded.filter { it.id !in known }.map { it.id }
                    if (fresh.isNotEmpty()) {
                        recents = (fresh + recents).distinct().take(30)
                        local.edit().putString("recents", recents.joinToString(",")).apply()
                    }
                }
                list = loaded
                loadedOnce = true
            } catch (_: Exception) { onNotice("Não foi possível carregar suas figurinhas.") }
        }
    }
    // Sem nada usado ainda: mostra as últimas criadas, para elas não ficarem escondidas.
    val recentStickers = recents.mapNotNull { id -> list.firstOrNull { it.id == id } }.ifEmpty { list.take(10) }
    val savedStickers = list.filter { it.id in favs }
    @Composable fun sectionLabel(t: String) {
        Text(t, color = textColor.copy(alpha = 0.5f), fontSize = 13.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.3.sp, modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 2.dp))
    }
    Column(
        Modifier.layout { measurable, constraints ->
            val extra = bleed.roundToPx()
            val w = constraints.maxWidth + 2 * extra
            val p = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
            layout(constraints.maxWidth, p.height) { p.place(-extra, 0) }
        }.clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).then(modifier)
    ) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(
                Modifier.size(width = 44.dp, height = 38.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (view == -1) cardColor else Color.Transparent).clickable { view = -1 },
                contentAlignment = Alignment.Center
            ) { Icon(QinblyCreateIcons.sticker, contentDescription = "Figurinhas", tint = if (view == -1) accent else textColor.copy(alpha = 0.6f), modifier = Modifier.size(24.dp)) }
            if (onEmoji != null) QINBLY_EMOJI_ICONS.forEachIndexed { i, (icon, label) ->
                Box(
                    Modifier.size(width = 44.dp, height = 38.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (view == i) cardColor else Color.Transparent).clickable { view = i },
                    contentAlignment = Alignment.Center
                ) { Icon(icon, contentDescription = label, tint = if (view == i) accent else textColor.copy(alpha = 0.6f), modifier = Modifier.size(24.dp)) }
            }
        }
        if (view >= 0 && onEmoji != null) {
            // Valores fixos para dentro da grade: ela não pode ler o estado 'view' depois que ele muda para figurinhas (-1), senão o app fecha.
            val v = view
            val emojiNow = emojiRecents
            val set = QINBLY_EMOJI_SETS[v]
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(8),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                if (v == 0 && emojiNow.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { sectionLabel("USADOS RECENTEMENTE") }
                    items(emojiNow.size, key = { "r" + emojiNow[it] }) { i ->
                        val e = emojiNow[i]
                        Box(Modifier.height(42.dp).clickable {
                            emojiRecents = (listOf(e) + emojiRecents.filter { it != e }).take(24)
                            local.edit().putString("emoji_recents", emojiRecents.joinToString("|")).apply()
                            onEmoji(e)
                        }, contentAlignment = Alignment.Center) { Text(e, fontSize = 26.sp) }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) { sectionLabel(QINBLY_EMOJI_ICONS[v].second.uppercase()) }
                items(set.size, key = { "c$v-$it" }) { i ->
                    val e = set[i]
                    Box(Modifier.height(42.dp).clickable {
                        emojiRecents = (listOf(e) + emojiRecents.filter { it != e }).take(24)
                        local.edit().putString("emoji_recents", emojiRecents.joinToString("|")).apply()
                        onEmoji(e)
                    }, contentAlignment = Alignment.Center) { Text(e, fontSize = 26.sp) }
                }
            }
        } else {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(5),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) { sectionLabel("USO RECENTE") }
                item {
                    Box(
                        Modifier.aspectRatio(1f).clip(RoundedCornerShape(16.dp)).clickable { onCreate() }.drawBehind {
                            drawRoundRect(color = accent, cornerRadius = CornerRadius(16.dp.toPx()), style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))))
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Add, contentDescription = "Criar figurinha", tint = accent, modifier = Modifier.size(28.dp))
                            Text("Criar", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                items(recentStickers.size, key = { "u" + recentStickers[it].id }) { i ->
                    val sticker = recentStickers[i]
                    Box(
                        Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp)).pointerInput(sticker.id) {
                            detectTapGestures(onTap = {
                                recents = (listOf(sticker.id) + recents.filter { it != sticker.id }).take(30)
                                local.edit().putString("recents", recents.joinToString(",")).apply()
                                onPick(sticker)
                            }, onLongPress = { toDelete = sticker })
                        }.padding(2.dp),
                        contentAlignment = Alignment.Center
                    ) { AsyncImage(model = sticker.url, contentDescription = "Figurinha", modifier = Modifier.fillMaxSize()) }
                }
                if (savedStickers.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { sectionLabel("FIGURINHAS SALVAS") }
                    items(savedStickers.size, key = { "s" + savedStickers[it].id }) { i ->
                        val sticker = savedStickers[i]
                        Box(
                            Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp)).pointerInput(sticker.id) {
                                detectTapGestures(onTap = {
                                    recents = (listOf(sticker.id) + recents.filter { it != sticker.id }).take(30)
                                    local.edit().putString("recents", recents.joinToString(",")).apply()
                                    onPick(sticker)
                                }, onLongPress = { toDelete = sticker })
                            }.padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) { AsyncImage(model = sticker.url, contentDescription = "Figurinha", modifier = Modifier.fillMaxSize()) }
                    }
                }
            }
        }
    }
    toDelete?.let { st ->
        QinblyFullScreen("Figurinha", { toDelete = null }, background = QiblyTheme.background, contentColor = textColor) {
            Column(Modifier.fillMaxWidth().padding(bottom = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AsyncImage(model = st.url, contentDescription = "Figurinha", modifier = Modifier.size(170.dp).padding(bottom = 12.dp))
                Row(
                    Modifier.fillMaxWidth().clickable {
                        favs = if (st.id in favs) favs - st.id else favs + st.id
                        local.edit().putStringSet("favs", favs).apply()
                        toDelete = null
                    }.padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(if (st.id in favs) Icons.Filled.Star else Icons.Outlined.StarBorder, contentDescription = null, tint = if (st.id in favs) Color(0xFFFFD60A) else accent)
                    Text(if (st.id in favs) "Tirar das salvas" else "Salvar figurinha", color = textColor, fontSize = 16.sp)
                }
                Row(
                    Modifier.fillMaxWidth().clickable {
                        toDelete = null
                        val token = prefs.getString("token", null)
                        if (token != null) {
                            list = list.filterNot { it.id == st.id }
                            Thread {
                                try { QinblyApi.deleteSticker(token, st.id) }
                                catch (_: Exception) { Handler(Looper.getMainLooper()).post { onNotice("Não foi possível excluir a figurinha.") } }
                            }.start()
                        }
                    }.padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFE5484D))
                    Text("Remover figurinha", color = Color(0xFFE5484D), fontSize = 16.sp)
                }
            }
        }
    }
}
