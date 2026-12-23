package app.qinbly.android

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.videoFrameMillis

// ───────── Bio: a bio guarda também o país ("🌍 ") e os links ("🔗 ", separados por " | ") em linhas próprias ─────────

internal data class QinblyBioParts(val description: String, val country: String, val links: List<String>, val pronouns: String = "", val birthday: String = "", val music: QinblyMusic? = null)

/** Separa a bio salva em texto, país e links. A antiga linha de categorias ("✦ ") é ignorada. */
internal fun qinblyBioParts(bio: String): QinblyBioParts {
    var country = ""
    var links: List<String> = emptyList()
    var pronouns = ""
    var birthday = ""
    var music: QinblyMusic? = null
    val desc = ArrayList<String>()
    bio.lineSequence().forEach { l ->
        when {
            l.startsWith("✦ ") -> Unit
            l.startsWith("🌍 ") -> country = l.removePrefix("🌍 ").trim()
            l.startsWith("🗣 ") -> pronouns = l.removePrefix("🗣 ").trim()
            l.startsWith("🎂 ") -> birthday = l.removePrefix("🎂 ").trim()
            l.startsWith("🎵 ") -> music = l.removePrefix("🎵 ").split("§").let { if (it.size >= 3 && it[0].isNotBlank() && it[2].isNotBlank()) QinblyMusic(it[0], it[1], it[2]) else null }
            l.startsWith("🔗 ") -> links = l.removePrefix("🔗 ").split(" | ").map { it.trim() }.filter { it.isNotBlank() }.take(3)
            else -> desc.add(l)
        }
    }
    return QinblyBioParts(desc.joinToString("\n").trim(), country, links, pronouns, birthday, music)
}

internal fun qinblyComposeBio(description: String, country: String, links: List<String>, pronouns: String = "", birthday: String = "", music: QinblyMusic? = null): String =
    (if (country.isNotBlank()) "🌍 $country\n" else "") +
        (if (pronouns.isNotBlank()) "🗣 " + pronouns.replace("\n", " ").trim() + "\n" else "") +
        (if (birthday.isNotBlank()) "🎂 $birthday\n" else "") +
        (if (music != null) "🎵 " + music.title.replace("§", "").replace("\n", " ").trim() + "§" + music.artist.replace("§", "").replace("\n", " ").trim() + "§" + music.url + "\n" else "") +
        (if (links.isNotEmpty()) "🔗 " + links.joinToString(" | ") + "\n" else "") +
        description.trim()

/** Tira espaços, quebras de linha e o separador "|" de um link digitado. */
internal fun qinblyCleanLink(raw: String): String = raw.filter { !it.isWhitespace() && it != '|' }.take(80)

internal fun qinblyLinkLabel(raw: String): String = raw.removePrefix("https://").removePrefix("http://").removePrefix("www.").trimEnd('/')

internal fun qinblyLinkUrl(raw: String): String = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "https://$raw"

private fun qinblyStatText(n: Int): String = when {
    n >= 1_000_000 -> String.format(java.util.Locale("pt", "BR"), "%.1f mi", n / 1_000_000f).replace(",0", "")
    n >= 10_000 -> "${n / 1000} mil"
    n >= 1_000 -> String.format(java.util.Locale("pt", "BR"), "%.1f mil", n / 1000f).replace(",0", "")
    else -> n.toString()
}

/** Poppins Medium (licença OFL em licenses/Poppins-OFL.txt): nome e números do topo do perfil. */
private val QinblyPoppins: androidx.compose.ui.text.font.FontFamily = androidx.compose.ui.text.font.FontFamily.Default

// ───────── Topo do perfil: foto à esquerda com os números ao lado; o nome fica embaixo da foto ─────────

/** Nome de usuário (sem @) com a setinha de trocar de conta, para ficar na barra de cima do perfil. */
@Composable
internal fun QinblyProfileUsernameTitle(handle: String, arrow: Boolean, onClick: (() -> Unit)?, modifier: Modifier = Modifier, verified: Boolean = false) {
    if (handle.isBlank()) return
    Row(
        modifier.then(if (arrow && onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(handle.removePrefix("@"), color = RemoteAppearance.screenTextColor, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        if (verified) Box(Modifier.padding(start = 5.dp)) { QinblyVerifiedBadge(18.dp) }
        if (arrow) Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Trocar de conta", tint = RemoteAppearance.screenTextColor, modifier = Modifier.padding(start = 4.dp).size(24.dp))
    }
}

@Composable
internal fun QinblyProfileTop(
    avatar: @Composable () -> Unit,
    name: String,
    verified: Boolean,
    onAbout: (() -> Unit)?,
    below: @Composable () -> Unit = {},
    large: Boolean = false
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            avatar()
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f).heightIn(min = qinblyAvatarDp()), verticalArrangement = Arrangement.Center) {
                below()
            }
        }
        // O nome fica embaixo da foto, sem @.
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(name, color = RemoteAppearance.screenTextColor, fontSize = if (large) 18.sp else 17.sp, fontWeight = if (large) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (verified) QinblyVerifiedBadge(18.dp)
            if (onAbout != null) QinblyAccentIcon(Icons.Outlined.Info, contentDescription = "Sobre este perfil",
                modifier = Modifier.size(18.dp).clickable(onClick = onAbout))
        }
    }
}

/** Publicações, Seguindo, Seguidores e Curtidas: quatro colunas centradas, na base da foto (esboço aprovado). */
@Composable
internal fun QinblyProfileStatsInline(likes: Int, following: Int, followers: Int, onFollowing: () -> Unit, onFollowers: () -> Unit, onLikes: (() -> Unit)? = null, posts: Int = -1, onPosts: (() -> Unit)? = null, showLikes: Boolean = true) {
    // Números soltos, sem cartão nem divisórias.
    val items = buildList<Triple<String, Int, (() -> Unit)?>> {
        if (posts >= 0) add(Triple("Publicações", posts, onPosts))
        add(Triple("Seguidores", followers, onFollowers))
        add(Triple("Seguindo", following, onFollowing))
        if (showLikes) add(Triple("Curtidas", likes, onLikes))
    }
    // Números juntinhos (16 dp entre eles), ao lado da foto, logo abaixo do @.
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        items.forEach { (label, n, click) -> QinblyProfileStat(label, n, click, Modifier) }
    }
}

@Composable
private fun QinblyProfileStat(label: String, n: Int, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    Column(modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
        Text(qinblyStatText(n), color = RemoteAppearance.screenTextColor, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, fontFamily = QinblyPoppins)
        Text(label, color = RemoteAppearance.screenSecondaryTextColor, fontSize = 11.sp, maxLines = 1, softWrap = false)
    }
}

/** Bio inteira, alinhada à esquerda (desce de linha, sem "mais"). */
@Composable
internal fun QinblyProfileBioLeft(text: String, placeholder: String = "", onAdd: (() -> Unit)? = null) {
    val clean = text.trim()
    if (clean.isBlank() && onAdd != null) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp)) {
            Row(Modifier.clip(RoundedCornerShape(16.dp)).border(1.dp, QiblyTheme.border, RoundedCornerShape(16.dp)).clickable(onClick = onAdd).padding(start = 11.dp, end = 13.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Edit, contentDescription = null, tint = RemoteAppearance.screenSecondaryTextColor, modifier = Modifier.size(15.dp))
                Text("Adicionar descrição", color = RemoteAppearance.screenSecondaryTextColor, fontSize = 13.5.sp, modifier = Modifier.padding(start = 6.dp))
            }
        }
        return
    }
    if (clean.isBlank() && placeholder.isBlank()) return
    if (clean.isBlank()) Text(placeholder, color = RemoteAppearance.screenSecondaryTextColor, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Start, modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp))
    else QinblyRichText(
        text = clean,
        color = RemoteAppearance.screenTextColor,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp),
        fontSize = 14.sp,
        textAlign = androidx.compose.ui.text.style.TextAlign.Start,
        linkColor = QinblyBrand.Link
    )
}

/** Até 3 links numa linha só; a letra diminui sozinha para caber. */
@Composable
internal fun QinblyProfileLinks(links: List<String>) {
    if (links.isEmpty()) return
    val context = LocalContext.current
    val widthDp = LocalConfiguration.current.screenWidthDp - 32
    val labels = links.map(::qinblyLinkLabel)
    val chars = labels.sumOf { it.length }.coerceAtLeast(1)
    val fixed = links.size * 22 + (links.size - 1) * 12
    val sp = ((widthDp - fixed) / (chars * 0.53f)).coerceIn(9f, 14f)
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        links.forEachIndexed { i, raw ->
            Row(Modifier.weight(1f, fill = false).clickable {
                try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(qinblyLinkUrl(raw)))) } catch (_: Exception) { }
            }, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Link, contentDescription = null, tint = QinblyBrand.Link, modifier = Modifier.size(17.dp))
                Text(labels[i], color = QinblyBrand.Link, fontSize = sp.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp, end = 2.dp))
            }
        }
    }
}

/** Botão cinza claro do perfil. */
@Composable
internal fun QinblyGrayButton(label: String, modifier: Modifier = Modifier, filled: Boolean = false, onClick: () -> Unit) {
    val bg = if (filled) QinblyBrand.Action else if (QiblyTheme.dark) Color(0x1AFFFFFF) else Color(0xFFF2F2F4)
    val shape = RoundedCornerShape(19.dp)
    Box(modifier.height(38.dp).clip(shape).background(bg).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, color = if (filled) Color.White else RemoteAppearance.screenTextColor, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Folha "Sobre este perfil": data de entrada e país. */
@Composable
internal fun QinblyProfileAbout(joined: String, country: String, birthday: String = "", onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sobre este perfil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (joined.isNotBlank()) Text("Entrou em $joined")
                if (country.isNotBlank()) Text("País: $country")
                val bd = qinblyBirthdayLabel(birthday)
                if (bd.isNotBlank()) Text("Aniversário: $bd")
                if (joined.isBlank() && country.isBlank() && bd.isBlank()) Text("Ainda não há informações.")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar", color = QinblyBrand.Accent) } },
        containerColor = QiblyTheme.card, titleContentColor = QiblyTheme.text, textContentColor = QiblyTheme.text
    )
}

// ───────── Favoritos ─────────

internal fun qinblyUploadFavorite(context: Context, prefs: android.content.SharedPreferences, title: String, uris: List<Uri>, onNotice: (String) -> Unit, done: () -> Unit) {
    val token = prefs.getString("token", null)
    val main = android.os.Handler(android.os.Looper.getMainLooper())
    if (token.isNullOrBlank()) { onNotice("Entre na sua conta."); return }
    onNotice("Enviando fotos…")
    Thread {
        try {
            val ids = uris.map { QinblyApi.uploadStoryMedia(context, token, it).first }
            QinblyApi.createFavorite(token, title, ids)
            main.post { onNotice("Favorito salvo."); done() }
        } catch (e: Exception) {
            main.post { onNotice(e.message ?: "Não foi possível salvar agora.") }
        }
    }.start()
}

/** Fila de favoritos do perfil: "Novo" primeiro (só no seu perfil) e uma bolinha por favorito, com a última foto adicionada como capa. */
@Composable
internal fun QinblyHighlightsRow(username: String, prefs: android.content.SharedPreferences, mine: Boolean, onNotice: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var list by remember(username) { mutableStateOf<List<QinblyApi.Highlight>>(emptyList()) }
    var reload by remember(username) { mutableIntStateOf(0) }
    var openTitle by remember(username) { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var coverTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(username, reload) {
        if (username.isBlank()) return@LaunchedEffect
        try { list = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { QinblyApi.getHighlights(username, prefs.getString("token", null)) } } catch (_: Exception) { }
    }
    val groups = remember(list) { list.groupBy { it.title }.toList() }
    if (groups.isEmpty() && !mine) return
    val gray = if (QiblyTheme.dark) Color(0x1AFFFFFF) else Color(0xFFF1F2F5)
    LazyRow(modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // "Novo": só no seu perfil, sempre o primeiro; abre a tela para escolher o nome e as fotos do favorito.
        if (mine) item(key = "new") {
            Column(Modifier.width(qinblyFavDp() + 4.dp).clickable { creating = true }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(qinblyFavDp()).clip(CircleShape).background(gray).border(1.dp, RemoteAppearance.screenSecondaryTextColor.copy(alpha = 0.5f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(androidx.compose.material.icons.Icons.Default.Add, contentDescription = "Novo favorito", tint = RemoteAppearance.screenTextColor, modifier = Modifier.size(qinblyFavDp() * 0.45f))
                }
                Text("Novo", color = RemoteAppearance.screenTextColor, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
            }
        }
        items(groups.size, key = { "g:" + groups[it].first }) { i ->
            val (title, photos) = groups[i]
            val coverId = remember(coverTick, title) { prefs.getString("fav_cover:" + title, null) }
            val cover = photos.firstOrNull { it.id == coverId } ?: photos.first()
            Column(Modifier.width(qinblyFavDp() + 4.dp).clickable { openTitle = title }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(qinblyFavDp()).clip(CircleShape).background(gray), contentAlignment = Alignment.Center) {
                    QinblyFavCover(cover, Modifier.fillMaxSize())
                }
                Text(title, color = RemoteAppearance.screenTextColor, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
    if (creating) QinblyFavoriteEditor(existingTitle = null, onClose = { creating = false }) { title, uris ->
        creating = false
        qinblyUploadFavorite(context, prefs, title, uris, onNotice) { reload++ }
    }
    val open = groups.firstOrNull { it.first == openTitle }
    if (open != null) QinblyFavoriteViewer(open.first, open.second, mine, prefs, onNotice, onClose = { openTitle = "" }, onChanged = { reload++; coverTick++ })
}

/** Capa/miniatura de um favorito: o corte segue o rosto (a cabeça nunca fica de fora). */
@Composable
internal fun QinblyFavCover(h: QinblyApi.Highlight, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    if (h.mediaType == "text" || h.mediaUrl.isBlank()) {
        Box(modifier, contentAlignment = Alignment.Center) { Text("Aa", color = RemoteAppearance.screenTextColor, fontWeight = FontWeight.SemiBold) }
    } else if (h.mediaType == "video") {
        val request = remember(h.mediaUrl) {
            coil.request.ImageRequest.Builder(context).data(h.mediaUrl).decoderFactory(coil.decode.VideoFrameDecoder.Factory()).videoFrameMillis(500).crossfade(true).build()
        }
        AsyncImage(model = request, contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
    } else {
        QinblyFaceThumb(h.mediaUrl, modifier, frameRatio = 1f)
    }
}

/** Tela "Editar favorito": a capa (uma das fotos do favorito, o corte segue o rosto) e o nome. A capa escolhida fica salva neste celular. */
@Composable
private fun QinblyFavoriteEditDialog(title: String, photos: List<QinblyApi.Highlight>, coverId: String, onClose: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf(title) }
    var cover by remember { mutableStateOf(photos.firstOrNull { it.id == coverId }?.id ?: photos.firstOrNull()?.id.orEmpty()) }
    val tile = if (QiblyTheme.dark) Color(0xFF262628) else Color(0xFFE9EAEE)
    val ready = name.isNotBlank()
    QinblyDialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false), lift = false) {
        Column(Modifier.fillMaxSize().background(QiblyTheme.background).statusBarsPadding().padding(bottom = qinblyNavBarPadding())) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clickable { onClose() }, contentAlignment = Alignment.Center) { QinblyCloseIcon(QiblyTheme.text, 22.dp) }
                Text("Editar favorito", color = QiblyTheme.text, fontWeight = FontWeight.SemiBold, fontSize = 17.sp,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Salvar", color = if (ready) QinblyBrand.ChatBlue else RemoteAppearance.screenSecondaryTextColor, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                    modifier = Modifier.clickable(enabled = ready) { onSave(name.trim(), cover) }.padding(8.dp))
            }
            Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(112.dp).clip(CircleShape).background(tile), contentAlignment = Alignment.Center) {
                    photos.firstOrNull { it.id == cover }?.let { QinblyFavCover(it, Modifier.fillMaxSize()) }
                }
                BasicTextField(
                    value = name,
                    onValueChange = { name = it.replace("\n", "").take(12) },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = QiblyTheme.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(QinblyBrand.Accent),
                    modifier = Modifier.padding(top = 12.dp).widthIn(min = 100.dp, max = 200.dp),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.Center) {
                            if (name.isEmpty()) Text("Nome do favorito", color = RemoteAppearance.screenSecondaryTextColor, fontSize = 18.sp)
                            inner()
                        }
                    }
                )
            }
            Text("Escolha a capa", color = QiblyTheme.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
            LazyVerticalGrid(GridCells.Fixed(3), modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(photos, key = { it.id }) { h ->
                    val on = h.id == cover
                    Box(Modifier.aspectRatio(1f).clickable { cover = h.id }) {
                        QinblyFavCover(h, Modifier.fillMaxSize())
                        Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).clip(CircleShape).background(if (on) QinblyBrand.Accent else Color(0x66000000)), contentAlignment = Alignment.Center) {
                            if (on) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}

/** Tela "Novo favorito" (ou "Adicionar a <nome>"): nome com lápis, capa redonda = última foto escolhida e a galeria com a câmera no primeiro quadrado. */
@Composable
internal fun QinblyFavoriteEditor(existingTitle: String?, onClose: () -> Unit, onDone: (String, List<Uri>) -> Unit) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existingTitle.orEmpty()) }
    var granted by remember { mutableStateOf(hasGalleryPermission(context)) }
    var items by remember { mutableStateOf<List<GalleryItem>>(emptyList()) }
    val selected = remember { mutableStateListOf<Uri>() }
    var showCamera by remember { mutableStateOf(false) }
    val perms = if (android.os.Build.VERSION.SDK_INT >= 33) arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES)
        else arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted = hasGalleryPermission(context) }
    LaunchedEffect(Unit) { if (!granted) permissionLauncher.launch(perms) }
    LaunchedEffect(granted) {
        if (granted) items = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { loadRecentMedia(context).filter { !it.video } }
    }
    if (showCamera) QinblyCameraCapture(onResult = { u -> showCamera = false; if (u !in selected && selected.size < 30) selected.add(u) }, onDismiss = { showCamera = false })
    val tile = if (QiblyTheme.dark) Color(0xFF262628) else Color(0xFFE9EAEE)
    QinblyDialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false), lift = false) {
        Column(Modifier.fillMaxSize().background(QiblyTheme.background).statusBarsPadding().padding(bottom = qinblyNavBarPadding())) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clickable { onClose() }, contentAlignment = Alignment.Center) { QinblyCloseIcon(QiblyTheme.text, 22.dp) }
                Text(if (existingTitle == null) "Novo favorito" else "Adicionar a $existingTitle", color = QiblyTheme.text, fontWeight = FontWeight.SemiBold, fontSize = 17.sp,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                val ready = title.isNotBlank() && selected.isNotEmpty()
                Text("Adicionar", color = if (ready) QinblyBrand.Accent else RemoteAppearance.screenSecondaryTextColor, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                    modifier = Modifier.clickable(enabled = ready) { onDone(title.trim(), selected.toList()) }.padding(8.dp))
            }
            if (existingTitle == null) Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(96.dp).clip(CircleShape).background(tile), contentAlignment = Alignment.Center) {
                    val last = selected.lastOrNull()
                    if (last != null) MediaThumb(last, false, Modifier.fillMaxSize(), 400)
                    else QinblyIconOf(QinblyIcon.PhotoCamera, RemoteAppearance.screenSecondaryTextColor, 30.dp)
                }
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it.replace("\n", "").take(12) },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = QiblyTheme.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(QinblyBrand.Accent),
                        modifier = Modifier.widthIn(min = 100.dp, max = 200.dp),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.Center) {
                                if (title.isEmpty()) Text("Nome do favorito", color = RemoteAppearance.screenSecondaryTextColor, fontSize = 18.sp)
                                inner()
                            }
                        }
                    )
                    Icon(Icons.Default.Edit, contentDescription = "Escrever o nome", tint = RemoteAppearance.screenSecondaryTextColor, modifier = Modifier.padding(start = 8.dp).size(17.dp))
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Galeria", color = QiblyTheme.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                if (selected.isNotEmpty()) Text(if (selected.size == 1) "1 selecionada" else "${selected.size} selecionadas", color = RemoteAppearance.screenSecondaryTextColor, fontSize = 13.sp)
            }
            LazyVerticalGrid(GridCells.Fixed(3), modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                item {
                    Box(Modifier.aspectRatio(1f).background(tile).clickable { showCamera = true }, contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            QinblyIconOf(QinblyIcon.PhotoCamera, QiblyTheme.text, 30.dp)
                            Text("Câmera", color = QiblyTheme.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
                items(selected.filter { u -> items.none { it.uri == u } }, key = { "cam:" + it.toString() }) { u ->
                    Box(Modifier.aspectRatio(1f).clickable { selected.remove(u) }) {
                        MediaThumb(u, false, Modifier.fillMaxSize())
                        Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).clip(CircleShape).background(qinblyAccentBrush()), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                }
                items(items, key = { it.uri.toString() }) { g ->
                    val on = g.uri in selected
                    Box(Modifier.aspectRatio(1f).clickable {
                        if (on) selected.remove(g.uri) else if (selected.size < 30) selected.add(g.uri)
                    }) {
                        MediaThumb(g.uri, false, Modifier.fillMaxSize())
                        Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).clip(CircleShape).background(if (on) QinblyBrand.Accent else Color(0x66000000)), contentAlignment = Alignment.Center) {
                            if (on) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                }
                if (!granted) item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Permita o acesso às suas fotos para escolher daqui.", color = QiblyTheme.text, fontSize = 16.sp)
                        Text("Permitir acesso", color = Color.White, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(qinblyAccentBrush()).clickable { permissionLauncher.launch(perms) }.padding(horizontal = 20.dp, vertical = 10.dp))
                    }
                }
            }
        }
    }
}

/** Abre um favorito: fotos em sequência (toque à direita avança, à esquerda volta); no seu perfil tem o menu de 3 pontinhas. */
@Composable
private fun QinblyFavoriteViewer(
    title: String, newestFirst: List<QinblyApi.Highlight>, mine: Boolean, prefs: android.content.SharedPreferences,
    onNotice: (String) -> Unit, onClose: () -> Unit, onChanged: () -> Unit
) {
    val context = LocalContext.current
    val photos = remember(newestFirst) { newestFirst.reversed() }
    var index by remember { mutableIntStateOf(0) }
    var menuOpen by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf("") } // "", "foto", "tudo", "nome"
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    val current = photos.getOrNull(index.coerceIn(0, (photos.size - 1).coerceAtLeast(0))) ?: return
    val none = remember { MutableInteractionSource() }
    val main = android.os.Handler(android.os.Looper.getMainLooper())
    fun act(work: (String) -> Unit, okMessage: String, closeAfter: Boolean) {
        val token = prefs.getString("token", null)
        if (token.isNullOrBlank()) { onNotice("Entre na sua conta."); return }
        Thread {
            try {
                work(token)
                main.post { onNotice(okMessage); onChanged(); if (closeAfter) onClose() }
            } catch (e: Exception) {
                main.post { onNotice(e.message ?: "Não foi possível agora.") }
            }
        }.start()
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            when {
                current.mediaType == "video" && current.mediaUrl.isNotBlank() -> StoryVideo(current.mediaUrl, paused = ask.isNotBlank() || menuOpen, onEnded = { })
                else -> AsyncImage(model = current.mediaUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            }
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxSize().clickable(interactionSource = none, indication = null) { if (menuOpen) menuOpen = false else if (index > 0) index-- })
                Box(Modifier.weight(1f).fillMaxSize().clickable(interactionSource = none, indication = null) { if (menuOpen) menuOpen = false else if (index < photos.size - 1) index++ else onClose() })
            }
            Column(Modifier.fillMaxWidth().statusBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    photos.forEachIndexed { i, _ ->
                        Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (i <= index) Color.White else Color(0x59FFFFFF)))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(start = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (mine) Box(Modifier.size(44.dp).clickable { menuOpen = !menuOpen }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Opções do favorito", tint = Color.White)
                    }
                    Box(Modifier.size(44.dp).clickable { onClose() }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.White)
                    }
                }
                if (menuOpen) Box(Modifier.fillMaxWidth().padding(end = 12.dp), contentAlignment = Alignment.TopEnd) {
                    Column(Modifier.width(230.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(vertical = 6.dp)) {
                        @Composable
                        fun row(label: String, red: Boolean = false, onClick: () -> Unit) {
                            Text(label, color = if (red) Color(0xFFD32F2F) else Color(0xFF111111), fontSize = 15.sp,
                                modifier = Modifier.fillMaxWidth().clickable { menuOpen = false; onClick() }.padding(horizontal = 16.dp, vertical = 13.dp))
                        }
                        row("Adicionar fotos") { adding = true }
                        row("Editar favorito") { editing = true }
                        row("Remover esta foto") { ask = "foto" }
                        row("Excluir favorito", red = true) { ask = "tudo" }
                    }
                }
            }
        }
    }
    if (adding) QinblyFavoriteEditor(existingTitle = title, onClose = { adding = false }) { _, uris ->
        adding = false
        qinblyUploadFavorite(context, prefs, title, uris, onNotice) { onChanged(); onClose() }
    }
    if (ask == "foto" || ask == "tudo") AlertDialog(
        onDismissRequest = { ask = "" },
        title = { Text(if (ask == "foto") "Remover esta foto?" else "Excluir o favorito?") },
        text = { Text(if (ask == "foto") "A foto deixa de aparecer neste favorito. Não dá para desfazer." else "O favorito \"$title\" e todas as fotos dele saem do seu perfil. Não dá para desfazer.") },
        confirmButton = {
            TextButton(onClick = {
                val wasPhoto = ask == "foto"
                ask = ""
                if (wasPhoto) act({ QinblyApi.deleteHighlight(it, current.id) }, "Foto removida.", photos.size <= 1)
                else act({ QinblyApi.deleteFavorite(it, title) }, "Favorito excluído.", true)
            }) { Text(if (ask == "foto") "Remover" else "Excluir", color = Color(0xFFD33B3B)) }
        },
        dismissButton = { TextButton(onClick = { ask = "" }) { Text("Cancelar") } },
        containerColor = QiblyTheme.card, titleContentColor = QiblyTheme.text, textContentColor = QiblyTheme.text
    )
    if (editing) QinblyFavoriteEditDialog(title, photos, prefs.getString("fav_cover:" + title, null).orEmpty(), onClose = { editing = false }) { newTitle, coverId ->
        editing = false
        val to = newTitle.ifBlank { title }
        prefs.edit().remove("fav_cover:" + title).putString("fav_cover:" + to, coverId).apply()
        if (to != title) act({ QinblyApi.renameFavorite(it, title, to) }, "Favorito atualizado.", true)
        else { onNotice("Favorito atualizado."); onChanged(); onClose() }
    }
}


/** Folha aberta ao tocar em "Curtidas": publicações do perfil em ordem de mais curtidas, mais vistas ou mais comentadas. */
@Composable
internal fun QinblyTopPostsSheet(username: String, onOpenPost: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var by by remember { mutableStateOf("likes") }
    var menu by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var items by remember { mutableStateOf<List<Pair<QinblyApi.PostSummary, Int>>>(emptyList()) }
    LaunchedEffect(by) {
        loading = true
        failed = false
        val result = try {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { QinblyApi.topPosts(username, by) }
        } catch (_: Exception) { null }
        if (result == null) failed = true else items = result
        loading = false
    }
    val title = when (by) { "views" -> "Mais vistas"; "comments" -> "Mais comentadas"; else -> "Mais curtidas" }
    val options = listOf(
        Triple("likes", "Mais curtidas", Icons.Outlined.FavoriteBorder),
        Triple("views", "Mais vistas", Icons.Outlined.Visibility),
        Triple("comments", "Mais comentadas", Icons.Outlined.ChatBubbleOutline)
    )
    app.qinbly.android.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QiblyTheme.dialog,
        titleContentColor = QiblyTheme.text,
        textContentColor = QiblyTheme.text,
        confirmButton = {},
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, modifier = Modifier.weight(1f))
                Box {
                    QinblyAccentIcon(Icons.Outlined.Tune, contentDescription = "Ordenar por", modifier = Modifier.size(24.dp).clickable { menu = true })
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        options.forEach { (key, label, icon) ->
                            DropdownMenuItem(
                                text = { Text(label, color = if (by == key) QinblyBrand.Accent else QiblyTheme.text, fontWeight = if (by == key) FontWeight.SemiBold else FontWeight.Normal) },
                                leadingIcon = { Icon(icon, contentDescription = null, tint = if (by == key) QinblyBrand.Accent else QiblyTheme.text, modifier = Modifier.size(20.dp)) },
                                trailingIcon = { if (by == key) Icon(Icons.Default.Check, contentDescription = null, tint = QinblyBrand.Accent, modifier = Modifier.size(18.dp)) },
                                onClick = { by = key; menu = false }
                            )
                        }
                    }
                }
                Spacer(Modifier.width(14.dp))
                Icon(Icons.Default.Close, contentDescription = "Fechar", tint = QiblyTheme.text, modifier = Modifier.size(24.dp).clickable(onClick = onDismiss))
            }
        },
        text = {
            Box(Modifier.fillMaxWidth()) {
                if (loading && items.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = QinblyBrand.Accent) }
                } else if (failed && items.isEmpty()) {
                    Text("Não foi possível carregar agora.", color = QiblyTheme.secondary, modifier = Modifier.fillMaxWidth().padding(20.dp))
                } else if (items.isEmpty()) {
                    Text("Ainda não há publicações.", color = QiblyTheme.secondary, modifier = Modifier.fillMaxWidth().padding(20.dp))
                } else {
                    LazyColumn(Modifier.fillMaxWidth()) {
                        itemsIndexed(items, key = { _, it -> it.first.id }) { index, (post, views) ->
                            val value = when (by) { "views" -> views; "comments" -> post.comments; else -> post.likes }
                            Row(Modifier.fillMaxWidth().clickable { onOpenPost(post.id); onDismiss() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${index + 1}", modifier = Modifier.width(26.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = QiblyTheme.text)
                                Spacer(Modifier.width(12.dp))
                                Box(Modifier.size(60.dp).clip(RoundedCornerShape(10.dp)).background(QiblyTheme.soft), contentAlignment = Alignment.Center) {
                                    if (post.mediaUrl.isBlank() || post.mediaType == "text" || post.mediaType == "poll") {
                                        Text("Aa", color = QiblyTheme.text, fontWeight = FontWeight.SemiBold)
                                    } else {
                                        val request = remember(post.mediaUrl) {
                                            coil.request.ImageRequest.Builder(context).data(post.mediaUrl).apply {
                                                if (post.mediaType == "video") { decoderFactory(coil.decode.VideoFrameDecoder.Factory()); videoFrameMillis(500) }
                                            }.crossfade(true).build()
                                        }
                                        AsyncImage(model = request, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        post.caption.lineSequence().firstOrNull { it.isNotBlank() }?.trim() ?: if (post.mediaType == "video") "Vídeo" else "Publicação",
                                        color = QiblyTheme.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                    Text(postRelativeTime(post.createdAt, System.currentTimeMillis()), color = QiblyTheme.secondary, fontSize = 12.sp)
                                }
                                Spacer(Modifier.width(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    QinblyAccentIcon(
                                        when (by) { "views" -> Icons.Outlined.Visibility; "comments" -> Icons.Outlined.ChatBubbleOutline; else -> Icons.Outlined.FavoriteBorder },
                                        contentDescription = null, modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    QinblyAccentText(qinblyStatText(value), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    )
}


/** "2000-03-12" vira "12 de março" (o ano não aparece para os outros). */
internal fun qinblyBirthdayLabel(iso: String): String {
    val p = iso.split("-")
    if (p.size != 3) return ""
    val m = p[1].toIntOrNull() ?: return ""
    val d = p[2].toIntOrNull() ?: return ""
    val months = listOf("janeiro", "fevereiro", "março", "abril", "maio", "junho", "julho", "agosto", "setembro", "outubro", "novembro", "dezembro")
    return if (m in 1..12 && d in 1..31) "$d de ${months[m - 1]}" else ""
}

/** Pronomes do perfil, embaixo da descrição. */
@Composable
internal fun QinblyProfileExtras(pronouns: String) {
    if (pronouns.isNotBlank()) Text(pronouns, color = RemoteAppearance.screenSecondaryTextColor, fontSize = 14.sp, modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp))
}

/**
 * Cartão da música do perfil, em cima da descrição.
 * No seu perfil (editable): sem música mostra "Adicionar música"; com música mostra o nome e o cantor, e tocar no cartão troca a música.
 * No perfil de outra pessoa: só aparece se ela escolheu uma música, que toca sozinha; tocar no cartão pausa ou retoma.
 */
@Composable
internal fun QinblyProfileMusicCard(music: QinblyMusic?, editable: Boolean, onChange: () -> Unit = {}) {
    if (music == null && !editable) return
    var on by remember(music?.url) { mutableStateOf(!editable) }
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp).height(52.dp)
            .clip(shape).border(BorderStroke(1.dp, QiblyTheme.border), shape)
            .clickable { if (editable) onChange() else on = !on }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(if (QiblyTheme.dark) Color(0x1AFFFFFF) else Color(0xFFF1F2F5)), contentAlignment = Alignment.Center) {
            QinblyIconOf(if (!editable && on) QinblyIcon.Pause else QinblyIcon.MusicNote, QinblyBrand.Accent, 18.dp)
        }
        Spacer(Modifier.width(12.dp))
        if (music == null) {
            QinblyAccentText("Adicionar música", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
        } else {
            Column(Modifier.weight(1f)) {
                Text(music.title, color = RemoteAppearance.screenTextColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (music.artist.isNotBlank()) Text(music.artist, color = RemoteAppearance.screenSecondaryTextColor, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (editable) Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = RemoteAppearance.screenSecondaryTextColor, modifier = Modifier.size(22.dp))
    }
    if (!editable && music != null && on) QinblyMusicPlayer(music.url, muted = false)
}


/** "Adicionar descrição": janela que sobe de baixo com descrição (até 300), pronomes e links; salva e fecha. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun QinblyBioEditDialog(initial: String, initialPronouns: String = "", initialLinks: List<String> = emptyList(), onSave: (String, String, List<String>) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    var pronouns by remember { mutableStateOf(initialPronouns) }
    val links = remember { mutableStateListOf<String>().apply { addAll(initialLinks.take(3)) } }
    var pronounsOpen by remember { mutableStateOf(false) }
    val sheetBg = androidx.compose.ui.graphics.Color(0xFF1C1C1F)
    val line = androidx.compose.ui.graphics.Color(0x22FFFFFF)
    val muted = androidx.compose.ui.graphics.Color(0xFF8E8E93)
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        dragHandle = {
            Box(Modifier.padding(top = 10.dp, bottom = 6.dp).width(40.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(androidx.compose.ui.graphics.Color(0x55FFFFFF)))
        }
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp).padding(bottom = 16.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Descrição do perfil", color = androidx.compose.ui.graphics.Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Icon(Icons.Default.Close, contentDescription = "Fechar", tint = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.size(26.dp).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onDismiss() })
            }
            Box(Modifier.fillMaxWidth().heightIn(min = 96.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, line, RoundedCornerShape(14.dp)).padding(14.dp)) {
                if (text.isEmpty()) Text("Escreva algo sobre você...", color = muted, fontSize = 16.sp)
                BasicTextField(
                    value = text, onValueChange = { if (it.length <= 300) text = it },
                    textStyle = androidx.compose.ui.text.TextStyle(color = androidx.compose.ui.graphics.Color.White, fontSize = 16.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text("${text.length}/300", color = muted, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(line))
            Box {
                Row(
                    Modifier.fillMaxWidth().clickable { pronounsOpen = true }.padding(vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pronomes", color = androidx.compose.ui.graphics.Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(pronouns.ifBlank { "Selecionar" }, color = if (pronouns.isBlank()) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(22.dp))
                }
                DropdownMenu(expanded = pronounsOpen, onDismissRequest = { pronounsOpen = false }) {
                    listOf("Ele/dele", "Ela/dela").forEach { option ->
                        DropdownMenuItem(text = { Text(option) }, onClick = { pronouns = option; pronounsOpen = false })
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(line))
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Links", color = androidx.compose.ui.graphics.Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${links.size} de 3", color = muted, fontSize = 14.sp)
            }
            links.forEachIndexed { i, link ->
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).border(1.dp, line, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 11.dp)) {
                        if (link.isEmpty()) Text("seusite.com", color = muted, fontSize = 15.sp)
                        BasicTextField(
                            value = link, onValueChange = { links[i] = qinblyCleanLink(it) }, singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(color = androidx.compose.ui.graphics.Color.White, fontSize = 15.sp),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.White),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Icon(Icons.Default.Close, contentDescription = "Remover link", tint = muted,
                        modifier = Modifier.padding(start = 10.dp).size(22.dp).clickable { links.removeAt(i) })
                }
            }
            if (links.size < 3) {
                Row(Modifier.fillMaxWidth().clickable { links.add("") }.padding(top = 14.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(24.dp))
                    Text("Adicionar link", color = androidx.compose.ui.graphics.Color.White, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp))
                }
            } else Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(line))
            Box(
                Modifier.padding(top = 16.dp).fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(androidx.compose.ui.graphics.Color.White)
                    .clickable { onSave(text.trim(), pronouns, links.map { qinblyCleanLink(it) }.filter { it.isNotBlank() }.take(3)) },
                contentAlignment = Alignment.Center
            ) { Text("Salvar", color = androidx.compose.ui.graphics.Color.Black, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
        }
    }
}


/** Tamanho da foto do perfil e das bolinhas de favoritos: acompanham a largura da tela (em telas largas ficam maiores). */
@Composable
internal fun qinblyAvatarDp(big: Boolean = false): androidx.compose.ui.unit.Dp =
    if (big) (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp * 0.29f).dp.coerceIn(112.dp, 168.dp)
    else (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp * 0.23f).dp.coerceIn(108.dp, 140.dp)

@Composable
internal fun qinblyFavDp(): androidx.compose.ui.unit.Dp =
    (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp * 0.14f).dp.coerceIn(64.dp, 84.dp)


/** Milissegundos de uma data ISO do servidor (null se não der para ler). */
internal fun qinblyIsoMillis(iso: String): Long? = try {
    java.time.Instant.parse(iso).toEpochMilli()
} catch (_: Exception) {
    try { java.time.OffsetDateTime.parse(iso.replace(" ", "T")).toInstant().toEpochMilli() } catch (_: Exception) { null }
}

/** Cartão fininho "Resumo dos últimos N dias" (esboço aprovado): seguidores ganhos, visualizações e curtidas; a setinha escolhe 5, 7, 10 ou 30 dias. */
@Composable
internal fun QinblyProfileSummaryCard(days: Int, onDays: (Int) -> Unit, followersGain: Int, views: Int, likes: Int, onLikes: (() -> Unit)?) {
    val menu = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp).clip(shape)
            .background(QiblyTheme.card).border(1.dp, QiblyTheme.border, shape)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Box {
            Row(Modifier.clickable { menu.value = true }, verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Text("RESUMO DOS ÚLTIMOS $days DIAS", color = RemoteAppearance.screenSecondaryTextColor, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Escolher os dias", tint = RemoteAppearance.screenSecondaryTextColor, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(expanded = menu.value, onDismissRequest = { menu.value = false }) {
                listOf(5, 7, 10, 30).forEach { d ->
                    DropdownMenuItem(
                        text = { androidx.compose.material3.Text("$d dias", color = if (d == days) QinblyBrand.ChatBlue else QiblyTheme.text, fontWeight = if (d == days) FontWeight.Bold else FontWeight.Normal) },
                        onClick = { menu.value = false; onDays(d) }
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            @Composable
            fun item(n: String, label: String, color: Color, click: (() -> Unit)? = null) {
                Row(Modifier.then(if (click != null) Modifier.clickable(onClick = click) else Modifier), verticalAlignment = Alignment.Bottom) {
                    androidx.compose.material3.Text(n, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    androidx.compose.material3.Text(" " + label, color = RemoteAppearance.screenSecondaryTextColor, fontSize = 11.sp, modifier = Modifier.padding(bottom = 1.dp))
                }
            }
            item((if (followersGain > 0) "+" else "") + qinblyStatText(followersGain), "seguidores", QinblyBrand.ChatBlue)
            item(qinblyStatText(views), "visualizações", RemoteAppearance.screenTextColor)
            item(qinblyStatText(likes), "curtidas", RemoteAppearance.screenTextColor, onLikes)
        }
    }
}
