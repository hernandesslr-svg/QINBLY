package app.qinbly.android

import org.json.JSONObject
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.ui.draw.alpha
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.videoFrameMillis
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Menu "Criar" da faixa de conversas: publicar story (galeria ou câmera), escrever/apagar a nota e ver o próprio story.
 * [onChanged] avisa que algo foi publicado ou apagado, para a faixa recarregar.
 */
@Composable
internal fun QinblyStoryMenu(
    accent: Color, hasStory: Boolean, hasNote: Boolean, currentNote: String = "",
    onDismiss: () -> Unit, onNotice: (String) -> Unit, onChanged: () -> Unit, onViewMine: () -> Unit, onAddStory: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount() }
    var step by remember { mutableStateOf("menu") } // menu, text, collab, note
    var noteText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    when (step) {
        "menu" -> QinblyDialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false), lift = false) {
            val card = Color(0xFF232325)
            // Cartão quadrado de atalho (rola para o lado): ícone em cima e nome embaixo.
            // Quatro cartões ocupam a largura da tela (16 dp de margem e 8 dp entre eles).
            val cardWidth = ((androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp - 32 - 24) / 4f).dp
            @Composable fun Square(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, onClick: () -> Unit) {
                Column(
                    Modifier.width(cardWidth).height(cardWidth + 12.dp).clip(RoundedCornerShape(16.dp)).background(card).clickable { onClick() }.padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(title, color = Color.White, fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            var galleryGranted by remember { mutableStateOf(hasGalleryPermission(context)) }
            var galleryItems by remember { mutableStateOf<List<GalleryItem>>(emptyList()) }
            val galleryPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { galleryGranted = hasGalleryPermission(context) }
            val systemPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                if (uri != null) { qinblySetPickedMedia(uri, (context.contentResolver.getType(uri) ?: "").startsWith("video/")); onDismiss(); onAddStory() }
            }
            LaunchedEffect(galleryGranted) {
                if (galleryGranted) galleryItems = withContext(Dispatchers.IO) { loadRecentMedia(context) }
            }
            Column(Modifier.fillMaxSize().background(Color(0xFF171719)).statusBarsPadding()) {
                Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp).padding(vertical = 12.dp).heightIn(min = 40.dp), contentAlignment = Alignment.Center) {
                    Text("Novo story", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Box(Modifier.align(Alignment.CenterEnd).size(40.dp).clip(CircleShape).background(Color(0x22FFFFFF)).clickable { onDismiss() }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)) {
                    item { Square(Icons.Outlined.TextFields, "Texto") { step = "text" } }
                    if (QINBLY_MUSIC_ENABLED) item { Square(Icons.Outlined.MusicNote, "Música") { step = "music" } }
                }
                Text("Galeria", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp))
                androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                    androidx.compose.foundation.lazy.grid.GridCells.Fixed(3), modifier = Modifier.weight(1f).fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = qinblyNavBarPadding()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Primeiro quadradinho: a câmera do app.
                    item(key = "camera-tile") {
                        Column(
                            Modifier.aspectRatio(0.75f).background(Color(0xFF2A2A30)).clickable { onDismiss(); onAddStory() },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("Câmera", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (!galleryGranted) item(key = "gallery-permission", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Permita o acesso às suas fotos para escolher daqui.", color = Color(0xFFF2F4F8), fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            Text("Permitir acesso", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(QinblyBrand.Action)
                                .clickable { galleryPermission.launch(if (android.os.Build.VERSION.SDK_INT >= 33) arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES, android.Manifest.permission.READ_MEDIA_VIDEO) else arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)) }
                                .padding(horizontal = 18.dp, vertical = 9.dp))
                            Text("Escolher pela galeria do celular", color = QinblyBrand.AccentLight, fontSize = 11.sp, modifier = Modifier.clickable { systemPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }.padding(6.dp))
                        }
                    }
                    gridItems(galleryItems, key = { it.uri.toString() }) { g ->
                        Box(Modifier.aspectRatio(0.75f).clickable { qinblySetPickedMedia(g.uri, g.video); onDismiss(); onAddStory() }) {
                            MediaThumb(g.uri, g.video, Modifier.fillMaxSize(), size = 400)
                            if (g.video) QinblyIconOf(QinblyIcon.PlayArrow, Color.White, 20.dp, Modifier.align(Alignment.BottomStart).padding(6.dp))
                        }
                    }
                }
            }
        }
        "music" -> QinblyMusicPicker(
            onPick = { m ->
                val token = prefs.getString("token", null)
                val uid = QinblyApi.currentUserId(prefs)
                step = "menu"
                if (token.isNullOrBlank() || uid.isNullOrBlank()) onNotice("Entre na sua conta.")
                else Thread {
                    val main = Handler(Looper.getMainLooper())
                    try {
                        val bg = (m.title.hashCode() and 0x7fffffff) % qinblyTextBgs.size
                        val text = "♪ " + m.title + if (m.artist.isNotBlank()) "\n" + m.artist else ""
                        QinblyApi.createTextStory(token, uid, qinblyAttachMusic(qinblyEncodeTextStory(QinblyTextStory(bg, 3, 1, text)), m))
                        main.post { onNotice("Música compartilhada no seu story por 24 horas."); onChanged(); onDismiss() }
                    } catch (e: Exception) { main.post { onNotice(e.message ?: "Não foi possível compartilhar agora.") } }
                }.start()
            },
            onDismiss = { step = "menu" }
        )
        "packs" -> QinblyStickerPacksDialog(accent, { step = "menu" }, onNotice)
        "text" -> QinblyTextStoryComposer(onDismiss = { step = "menu" }, onPublished = { onChanged(); onDismiss() }, onNotice = onNotice)
        else -> AlertDialog(
            onDismissRequest = { step = "menu" },
            title = { Text("Sua nota") },
            text = { QinblyClearFocusWhenKeyboardCloses();
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Um texto curto que aparece sobre a sua foto, para quem te segue. Some em 24 horas.", fontSize = 14.sp)
                    OutlinedTextField(noteText, { noteText = it.take(60) }, label = { Text("Nota (até 60 letras)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(enabled = noteText.isNotBlank() && !busy, onClick = {
                    val token = prefs.getString("token", null)
                    if (token.isNullOrBlank()) { onNotice("Entre na sua conta."); return@TextButton }
                    busy = true
                    Thread {
                        val main = Handler(Looper.getMainLooper())
                        try { QinblyApi.saveNote(token, noteText); main.post { busy = false; onNotice("Nota compartilhada."); onChanged(); onDismiss() } }
                        catch (e: Exception) { main.post { busy = false; onNotice(e.message ?: "Não foi possível salvar a nota.") } }
                    }.start()
                }) { Text("Compartilhar", color = accent, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { step = "menu" }) { Text("Voltar") } }
        )
    }
}


@Composable
/** [minMs]: vídeo curto repete até completar esse tempo (o story dura pelo menos isso); vídeo mais longo toca inteiro. */
internal fun StoryVideo(url: String, paused: Boolean = false, minMs: Long = 0L, onProgress: suspend (Float) -> Unit = {}, onEnded: () -> Unit) {
    val context = LocalContext.current
    val progressCallback by androidx.compose.runtime.rememberUpdatedState(onProgress)
    var videoAspect by remember(url) { mutableStateOf(0f) }
    val loops = remember(url) { intArrayOf(0) }
    val player = remember(url) {
        QinblyVideoCache.newPlayer(context).apply {
            setMediaItem(MediaItem.fromUri(url))
            repeatMode = Player.REPEAT_MODE_OFF
            playWhenReady = true
            prepare()
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state != Player.STATE_ENDED) return
                val d = player.duration
                if (minMs > 0 && d > 0 && (loops[0] + 1) * d < minMs) { loops[0]++; player.seekTo(0); player.playWhenReady = true; player.play() } else onEnded()
            }
            override fun onVideoSizeChanged(size: androidx.media3.common.VideoSize) {
                if (size.width > 0 && size.height > 0) videoAspect = size.width * size.pixelWidthHeightRatio / size.height
            }
        }
        player.addListener(listener)
        val unreg = QinblyPlayback.add({ val w = player.playWhenReady; player.pause(); w }, { player.play() })
        onDispose { unreg(); player.removeListener(listener); player.release() }
    }
    // Menu/lista/janela aberta: o vídeo pausa junto com o story.
    LaunchedEffect(player, paused) { player.playWhenReady = !paused }
    // A barra de cima acompanha o vídeo de verdade (posição / duração).
    LaunchedEffect(player) {
        while (true) {
            val d = player.duration
            if (d > 0) progressCallback(((loops[0] * d + player.currentPosition).toFloat() / maxOf(d, minMs)).coerceIn(0f, 1f))
            kotlinx.coroutines.delay(80)
        }
    }
    QinblyVideoFrame(videoAspect) { frameMod ->
        AndroidView(
            modifier = frameMod,
            factory = { ctx -> PlayerView(ctx).apply { useController = false; resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT; this.player = player } },
            update = { it.player = player }
        )
    }
}

@Composable
private fun QinblyStoryMenuRow(label: String, danger: Boolean = false, onClick: () -> Unit) {
    val purple = Color(0xFF8F8CFF)
    val (icon, tint) = when {
        label.startsWith("Ver original") -> Icons.Outlined.OpenInNew to purple
        label.startsWith("Ver perfil") -> Icons.Outlined.PersonOutline to purple
        label.startsWith("Adicionar story") -> Icons.Outlined.Add to purple
        label.startsWith("Salvar na galeria") -> Icons.Outlined.FileDownload to purple
        label.startsWith("Quem pode ver") -> Icons.Outlined.Visibility to purple
        label.startsWith("Adicionar aos favoritos") -> Icons.Outlined.StarBorder to purple
        label.startsWith("Silenciar") -> Icons.Outlined.NotificationsOff to purple
        label.startsWith("Reativar") -> Icons.Outlined.NotificationsNone to purple
        label.startsWith("Denunciar") -> Icons.Outlined.Flag to Color(0xFFF5B301)
        label.startsWith("Bloquear") -> Icons.Outlined.Block to Color(0xFFE5484D)
        else -> Icons.Outlined.DeleteOutline to Color(0xFFE5484D)
    }
    androidx.compose.material3.DropdownMenuItem(
        leadingIcon = { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp)) },
        text = { Text(label, color = if (danger) Color(0xFFE5484D) else Color.White, fontSize = 16.sp) },
        onClick = onClick
    )
}

internal fun qinblyDownloadToCache(context: Context, url: String, ext: String): java.io.File? = try {
    val f = java.io.File(context.cacheDir, "story_dl_" + System.currentTimeMillis() + ext)
    java.net.URL(url).openStream().use { i -> f.outputStream().use { o -> i.copyTo(o) } }
    f
} catch (_: Exception) { null }

/**
 * Visualizador de stories em tela cheia: barras de progresso, toque na direita avança e na esquerda volta,
 * passa sozinho (6 s para foto; vídeo até o fim, no máximo 20 s). Se o story é seu: contagem de quem viu, lista e excluir.
 */
@Composable
internal fun QinblyStoryViewer(entry: QinblyApi.TrayEntry, accent: Color, onNotice: (String) -> Unit, onDismiss: () -> Unit, onCamera: (String) -> Unit = {}, startIndex: Int = 0,
                               onOpenProfile: (String, Int) -> Unit = { _, _ -> }, onOpenOriginal: (QinblyStoryOrigin, Int) -> Unit = { _, _ -> },
                               hasNextPerson: Boolean = false, hasPreviousPerson: Boolean = false, onNextPerson: () -> Unit = {}, onPreviousPerson: () -> Unit = {}, onAddStory: (() -> Unit)? = null, onDeleted: () -> Unit = {}) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount() }
    val token = remember { prefs.getString("token", null) }
    val items = remember(entry.username) {
        mutableStateListOf<QinblyApi.StoryItem>().apply {
            entry.stories.forEach { st ->
                add(st)
            }
        }
    }
    var index by remember(entry.username) { mutableIntStateOf(startIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))) }
    var showViewers by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var highlightAsk by remember { mutableStateOf(false) }
    var audienceAsk by remember { mutableStateOf(false) }
    var audienceSel by remember { mutableStateOf("all") }
    var highlightTitle by remember { mutableStateOf("Favoritos") }
    var confirmBlock by remember { mutableStateOf(false) }
    var reportOpen by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var showComments by remember { mutableStateOf(false) }
    var replying by remember { mutableStateOf(false) }
    // Digitar a resposta acontece numa janela própria (comum), que o Android sabe levantar acima do teclado; a janela do story não sabe neste celular.
    var composeOpen by remember { mutableStateOf(false) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val imeOpen = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
    var viewers by remember { mutableStateOf<List<QinblyApi.StoryViewer>?>(null) }
    var contribTarget by remember { mutableStateOf("") }
    var reloadContribs by remember { mutableIntStateOf(0) }
    fun applyContribs(storyId: String, list: List<QinblyApi.Contribution>) {
        val curId = items.getOrNull(index)?.id
        items.removeAll { it.page == "contrib" && it.parentId == storyId }
        val invIdx = items.indexOfFirst { it.page == "invite" && it.parentId == storyId }
        if (invIdx < 0) return
        items.addAll(invIdx, list.map { c ->
            QinblyApi.StoryItem(id = "c:" + c.id, mediaUrl = c.mediaUrl, mediaType = c.mediaType, caption = c.caption, createdAt = c.createdAt, seen = true, views = 0,
                page = "contrib", contribId = c.id, authorName = c.displayName.ifBlank { c.username }, authorUsername = c.username, authorAvatar = c.avatarUrl, authorMine = c.mine, parentId = storyId)
        })
        if (curId != null) { val ni = items.indexOfFirst { it.id == curId }; if (ni >= 0) index = ni }
    }
    if (items.isEmpty()) { LaunchedEffect(Unit) { onDismiss() }; return }
    val current = items[index.coerceIn(0, items.lastIndex)]
    // Esquenta a foto do próximo story enquanto você vê este: ao tocar para pular, ela já está pronta (sem tela preta).
    LaunchedEffect(current.id) {
        val next = items.getOrNull(index + 1)
        if (next != null && next.mediaType != "video" && next.mediaType != "text" && next.mediaUrl.isNotBlank())
            coil.Coil.imageLoader(context).enqueue(coil.request.ImageRequest.Builder(context).data(next.mediaUrl).build())
    }
    val progress = remember(current.id) { Animatable(0f) }

    // Ignora toques logo após abrir: o toque que abriu o story não pode fechá-lo de novo.
    val openedAt = remember { System.currentTimeMillis() }
    fun tooSoon() = System.currentTimeMillis() - openedAt < 500
    fun closeSafe() { if (!tooSoon()) onDismiss() }
    // Fim dos stories de uma pessoa: segue para a próxima da fila (como no Instagram); só fecha quando acabam todas.
    fun next() { if (index < items.lastIndex) index++ else if (hasNextPerson) onNextPerson() else closeSafe() }
    fun previous() { if (index > 0) index-- else if (hasPreviousPerson) onPreviousPerson() }

    LaunchedEffect(current.id) {
        if (current.page == "story") QinblyStoryRings.markViewed(prefs, entry, current.id)
        if (!entry.mine && current.page == "story" && !token.isNullOrBlank()) {
            Thread {
                try {
                    QinblyApi.markStoryViewed(token, current.id)
                    // Guarda a cidade de quem viu (só a dona do story enxerga) para separar "Perto de você" de "De mais longe".
                    val sp = context.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount()
                    val uid = QinblyApi.currentUserId(sp)
                    val city = (sp.getString("market_city", null)?.takeIf { it.isNotBlank() } ?: sp.getString("device_place", null)).orEmpty()
                    if (!uid.isNullOrBlank() && city.isNotBlank())
                        QinblyApi.rest(token, "PATCH", "story_views?story_id=eq.${current.id}&viewer_id=eq.$uid", JSONObject().put("city", city).toString(), "return=minimal")
                } catch (_: Exception) { }
            }.start()
        }
    }
    // Avatares de quem viu (só a dona do story): os 3 mais recentes.
    LaunchedEffect(current.id, showViewers) {
        if (!entry.mine || current.page != "story" || token.isNullOrBlank()) { viewers = null; return@LaunchedEffect }
        viewers = try { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { QinblyApi.getStoryViewers(token, current.id) } } catch (_: Exception) { emptyList() }
    }
    // Curtidas do story: quem vê guarda a própria; a dona vê o total.
    var liked by remember(current.id) { mutableStateOf(false) }
    var likeCount by remember(current.id) { mutableIntStateOf(0) }
    LaunchedEffect(current.id) {
        if (token.isNullOrBlank() || current.page != "story") return@LaunchedEffect
        val sp = context.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount()
        val uid = QinblyApi.currentUserId(sp)
        try {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                if (entry.mine) likeCount = org.json.JSONArray(QinblyApi.rest(token, "GET", "story_likes?story_id=eq.${current.id}&select=user_id")).length()
                else if (!uid.isNullOrBlank()) liked = org.json.JSONArray(QinblyApi.rest(token, "GET", "story_likes?story_id=eq.${current.id}&user_id=eq.$uid&select=story_id")).length() > 0
            }
        } catch (_: Exception) { }
    }
    fun toggleLike() {
        val sp = context.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount()
        val uid = QinblyApi.currentUserId(sp)
        if (token.isNullOrBlank() || uid.isNullOrBlank()) return
        val id = current.id
        val now = !liked
        liked = now
        Thread {
            try {
                if (now) QinblyApi.rest(token, "POST", "story_likes", JSONObject().put("story_id", id).put("user_id", uid).toString(), "return=minimal,resolution=ignore-duplicates")
                else QinblyApi.rest(token, "DELETE", "story_likes?story_id=eq.$id&user_id=eq.$uid")
            } catch (_: Exception) { Handler(Looper.getMainLooper()).post { liked = !now; onNotice("Não foi possível curtir agora.") } }
        }.start()
    }
    // Segurar o dedo na tela pausa o story; dois dedos (pinça) dão zoom, e ao soltar a imagem volta ao tamanho normal.
    var pressing by remember { mutableStateOf(false) }
    var zoom by remember(current.id) { mutableFloatStateOf(1f) }
    var panX by remember(current.id) { mutableFloatStateOf(0f) }
    var panY by remember(current.id) { mutableFloatStateOf(0f) }
    // Coraçõezinhos dos dois toques: cada um aparece onde a pessoa tocou e sobe sumindo.
    val floatHearts = remember { mutableStateListOf<QinblyFloatHeart>() }
    var heartSeq by remember { mutableIntStateOf(0) }
    // O story pausa enquanto o menu, a lista de visualizações ou qualquer janela está aberta.
    val holding = pressing || zoom > 1.01f || showViewers || showComments || replying || composeOpen || contribTarget.isNotBlank() || menuOpen || confirmDelete || highlightAsk || confirmBlock || reportOpen
    LaunchedEffect(current.id, holding) {
        if (holding) return@LaunchedEffect
        // Vídeo: a própria reprodução dirige a barra (veja StoryVideo). Foto/texto: 25 s.
        if (current.mediaType == "video") return@LaunchedEffect
        // Relógio feito à mão (tempo real + quadro a quadro) e NÃO animateTo: com "animações desligadas" no celular (escala 0), animateTo termina na hora,
        // a barra enche de uma vez e o story pula sozinho até o último, ficando parado.
        val total = 25000f
        val startValue = progress.value
        val startTime = android.os.SystemClock.elapsedRealtime()
        while (progress.value < 1f) {
            androidx.compose.runtime.withFrameMillis { }
            progress.snapTo((startValue + (android.os.SystemClock.elapsedRealtime() - startTime) / total).coerceIn(0f, 1f))
        }
        next()
    }

    val isContribPage = current.page == "contrib"
    val storyOwner = if (isContribPage) current.authorUsername else entry.username
    val ownerIsMe = if (isContribPage) current.authorMine else entry.mine
    val deletable = (entry.mine && current.page != "invite") || (isContribPage && current.authorMine)
    fun deleteCurrent() {
        val id = current.id
        if (current.page == "contrib") {
            val cid = current.contribId
            if (!token.isNullOrBlank()) Thread {
                val ok = try { QinblyApi.deleteContribution(token, cid); true } catch (_: Exception) { false }
                Handler(Looper.getMainLooper()).post { if (ok) onDeleted() else onNotice("Não foi possível apagar agora.") }
            }.start()
            items.removeAll { it.id == id }
        } else {
            // Só avisa a bandeja (e atualiza) DEPOIS que o servidor respondeu; antes a bandeja recarregava na frente do DELETE e o story voltava.
            if (!token.isNullOrBlank()) Thread {
                val ok = try { QinblyApi.deleteStory(token, id); true } catch (_: Exception) { false }
                Handler(Looper.getMainLooper()).post { if (ok) onDeleted() else { onNotice("Não foi possível excluir agora. Tente de novo."); onDeleted() } }
            }.start()
            items.removeAll { it.id == id || it.parentId == id }
        }
        if (items.isEmpty()) onDismiss() else if (index > items.lastIndex) index = items.lastIndex
    }
    fun saveCurrent() {
        val url = current.mediaUrl
        val video = current.mediaType == "video"
        onNotice("Salvando...")
        Thread {
            val f = qinblyDownloadToCache(context, url, if (video) ".mp4" else ".jpg")
            val ok = f != null && qinblySaveMediaCopy(context, Uri.fromFile(f), video)
            f?.delete()
            Handler(Looper.getMainLooper()).post { onNotice(if (ok) "Salvo na galeria." else "Não foi possível salvar agora.") }
        }.start()
    }

    // Print e gravação de tela liberados no story (sem FLAG_SECURE).
    // Camada na janela principal (não mais um Dialog): ali o teclado sobe o campo de mensagem igual ao chat, comentários e pesquisa.
    QinblyOverlayLayer {
        androidx.activity.compose.BackHandler { closeSafe() }
        // A janela passa por baixo dos botões do celular: a tela sobe (mesma folga das outras telas) para a barra ficar rente aos botões; com o teclado aberto não sobe.
        val navLift = qinblyNavBarPadding(ignoreHandled = true)
        QinblyDialogKeyboardResize()
        // Teclado medido dentro da janela do Dialog (a inserção do teclado nem sempre chega aqui): a barra de mensagem sobe junto.
        // Agora o story está na janela principal: a altura do teclado vem direto da inserção do teclado (como o chat faz).
        val kbPx = androidx.compose.foundation.layout.WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current)
        val kbDp = with(androidx.compose.ui.platform.LocalDensity.current) { kbPx.toDp() }
        val imeUp = kbPx > 0
        Box(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.fillMaxSize().padding(bottom = if (imeUp) 0.dp else navLift)) {
        androidx.compose.runtime.CompositionLocalProvider(LocalQinblyNavHandled provides true) {
        Box(
            Modifier.fillMaxSize().background(Color.Black).pointerInput(current.id, entry.mine) {
                // Dona do story: arrastar pra cima na parte de baixo da tela abre a lista de visualizações.
                if (entry.mine && current.page == "story") detectVerticalDragGestures { change, dy -> if (dy < -10f && change.position.y > size.height * 0.55f) showViewers = true }
            }
        ) {
            val textStory = if (current.mediaType == "text") qinblyParseTextStory(current.caption) else null
            // Story normal: a mídia termina onde começa a faixa preta de baixo (mensagem ou visualizações), sem passar por baixo dela.
            val storyZone = current.page == "story" && !QinblyApi.isCollabCaption(current.caption)
            val mediaBottom = if (!storyZone) 0.dp else if (entry.mine) 84.dp else 60.dp
            Box(Modifier.fillMaxSize().padding(bottom = mediaBottom).clipToBounds().graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = panX; translationY = panY }) {
                if (textStory != null) QinblyTextStoryContent(textStory, Modifier.fillMaxSize())
                else if (current.mediaType == "video") StoryVideo(current.mediaUrl, paused = holding, minMs = 25000L, onProgress = { progress.snapTo(it) }) { next() }
                else AsyncImage(model = current.mediaUrl, contentDescription = "Story", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            }

            // Toque (não arrastar): terço da ESQUERDA volta o story, o resto da tela pula para o próximo. Duas áreas transparentes por cima da mídia
            // e por baixo dos botões, então botões e campos continuam tendo prioridade.
            Box(
                Modifier.fillMaxSize()
                    .pointerInput(current.id) {
                        // Pinça: só age com 2 dedos (com 1 dedo não atrapalha o toque nem o arrastar). Soltou, volta ao normal.
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                if (event.changes.count { it.pressed } >= 2) {
                                    zoom = (zoom * event.calculateZoom()).coerceIn(1f, 4f)
                                    val pan = event.calculatePan()
                                    panX += pan.x; panY += pan.y
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                            zoom = 1f; panX = 0f; panY = 0f
                        }
                    }
                    .pointerInput(current.id, entry.mine, replying) {
                        var pressStart = 0L
                        var heldMs = 0L
                        detectTapGestures(
                            onPress = { pressStart = android.os.SystemClock.elapsedRealtime(); heldMs = 0L; pressing = true; tryAwaitRelease(); heldMs = android.os.SystemClock.elapsedRealtime() - pressStart; pressing = false },
                            onDoubleTap = { pos ->
                                if (!entry.mine && current.page == "story") {
                                    if (!liked) toggleLike()
                                    heartSeq++
                                    floatHearts.add(QinblyFloatHeart(heartSeq, pos.x, pos.y))
                                }
                            },
                            onTap = { pos ->
                                // Segurou o dedo (pausou): ao soltar NÃO pula, só continua. (Mede o tempo que o dedo ficou apertado, não o tempo até o onTap, que espera o toque duplo.)
                                if (heldMs > 350L) return@detectTapGestures
                                if (replying) focusManager.clearFocus()
                                // Só as laterais navegam (como no Instagram): esquerda volta, direita avança. O meio não faz nada (segurar pausa, dois toques curtem).
                                else if (!tooSoon()) { val w = size.width.toFloat(); if (pos.x < w * 0.3f) previous() else if (pos.x > w * 0.7f) next() }
                            }
                        )
                    }
            )
            // Coração que sobe do ponto onde a pessoa deu os dois toques (esquerda, meio, direita: onde tocar, ali ele aparece).
            floatHearts.toList().forEach { h -> androidx.compose.runtime.key(h.id) { QinblyRisingHeart(h.x, h.y) { floatHearts.remove(h) } } }

            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items.forEachIndexed { i, _ ->
                        val fraction = when { i < index -> 1f; i == index -> progress.value; else -> 0f }
                        Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x55FFFFFF))) {
                            Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().background(Color.White))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    val headAvatar = if (current.page == "contrib") current.authorAvatar else entry.avatarUrl
                    val music = if (QINBLY_MUSIC_ENABLED && current.mediaType != "text" && current.page != "invite") qinblySplitMusic(current.caption).second else null
                    Box(Modifier.size(46.dp).clip(CircleShape).background(Color(0xFF2B3544))) {
                        if (headAvatar.isNotBlank()) AsyncImage(model = headAvatar, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (current.page == "contrib") current.authorName else (if (entry.mine) "Seu story" else entry.displayName.ifBlank { entry.username }) + (if (QinblyApi.isCollabCaption(current.caption)) "  ·  Story coletivo" else ""), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val ago = qinblyAgo(current.createdAt)
                        if (ago.isNotBlank()) Text(ago, color = Color(0xC7FFFFFF), fontSize = 12.5.sp)
                        if (music != null) QinblyMusicLine(music)
                    }
                    if (music != null) {
                        QinblyIconOf(if (muted) QinblyIcon.VolumeOff else QinblyIcon.VolumeUp, Color.White, 28.dp, Modifier.clip(CircleShape).clickable { muted = !muted }.padding(horizontal = 6.dp, vertical = 4.dp))
                        QinblyMusicPlayer(music.url, muted, paused = holding)
                    }
                    if (current.page != "invite") Box {
                        Box(Modifier.size(40.dp).clip(CircleShape).clickable { menuOpen = true }, contentAlignment = Alignment.Center) { QinblyTwoDashIcon(Color.White) }
                        androidx.compose.material3.DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, modifier = Modifier.background(Color(0xFF232325))) {
                            val origin = qinblyParseOrigin(current.caption)
                            if (origin != null) {
                                QinblyStoryMenuRow("Ver original") { menuOpen = false; onOpenOriginal(origin, index) }
                                QinblyStoryMenuRow("Ver perfil de @" + origin.username) { menuOpen = false; onOpenProfile(origin.username, index) }
                            }
                            if (isContribPage && !current.authorMine) QinblyStoryMenuRow("Ver perfil de @" + current.authorUsername) { menuOpen = false; onOpenProfile(current.authorUsername, index) }
                            if (!isContribPage && entry.mine) {
                                if (onAddStory != null) QinblyStoryMenuRow("Adicionar story") { menuOpen = false; onAddStory() }
                                if (current.mediaType != "text" && origin == null) QinblyStoryMenuRow("Salvar na galeria") { menuOpen = false; saveCurrent() }
                                if (current.page != "invite") QinblyStoryMenuRow("Quem pode ver") { menuOpen = false; audienceAsk = true }
                                if (current.page != "invite") QinblyStoryMenuRow("Adicionar aos favoritos") { menuOpen = false; highlightTitle = "Favoritos"; highlightAsk = true }
                            }
                            if (!isContribPage && !entry.mine) {
                                val mutedNow = QinblyStoryMute.isMuted(prefs, storyOwner)
                                QinblyStoryMenuRow(if (mutedNow) "Reativar stories de @" + storyOwner else "Silenciar @" + storyOwner) {
                                    menuOpen = false
                                    if (mutedNow) { QinblyStoryMute.unmute(prefs, storyOwner); onNotice("Stories de @$storyOwner reativados.") }
                                    else { QinblyStoryMute.mute(prefs, storyOwner); onNotice("Stories de @$storyOwner silenciados. Eles vão para o fim da fila e sem o aro colorido.") }
                                }
                            }
                            if (deletable) QinblyStoryMenuRow(if (isContribPage) "Apagar resposta" else "Excluir story", danger = true) { menuOpen = false; confirmDelete = true }
                            if (!ownerIsMe && storyOwner.isNotBlank()) {
                                QinblyStoryMenuRow("Denunciar story") { menuOpen = false; reportOpen = true }
                                QinblyStoryMenuRow("Bloquear @" + storyOwner, danger = true) { menuOpen = false; confirmBlock = true }
                            }
                        }
                    }
                }
            }

            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = if (imeUp) kbDp + QinblyKeyboardGap else qinblyInputBottomPadding(if (storyZone) (if (entry.mine) 12.dp else 6.dp) else 16.dp)), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (qinblyDisplayCaption(current.caption).isNotBlank() && current.mediaType != "text") {
                    Text(qinblyDisplayCaption(current.caption), color = Color.White, fontSize = 16.sp, modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0x88000000)).padding(horizontal = 12.dp, vertical = 8.dp))
                }
                val isCollab = QinblyApi.isCollabCaption(current.caption)
                if (current.page == "story" && !isCollab) {
                    // Sem comentários no story: quem vê só envia mensagem (texto) no privado da pessoa.
                    if (!entry.mine) QinblyStoryMessageBar(entry.username, Color(0xFF1B1B1E), Color(0xCCFFFFFF), onNotice,
                        onSent = { focusManager.clearFocus() }, onFocus = { replying = it }, liked = liked, onLike = { toggleLike() },
                        storyPhoto = if (current.mediaType == "image" || current.mediaType == "video") current.mediaUrl else "", storyIsVideo = current.mediaType == "video")
                }
                // Visualizações: só a dona do story vê. Avatares de quem viu por último; tocar ou arrastar pra cima abre a lista completa.
                if (entry.mine && current.page == "story") {
                    val recent = (viewers ?: emptyList()).take(3)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(
                            Modifier.clip(RoundedCornerShape(16.dp)).clickable { showViewers = true }.padding(horizontal = 4.dp, vertical = 6.dp)
                                .pointerInput(Unit) { detectVerticalDragGestures { _, dy -> if (dy < -8f) showViewers = true } },
                            horizontalAlignment = Alignment.Start
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Visualizações", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            if (recent.isNotEmpty()) Row(Modifier.padding(top = 7.dp), horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                                recent.forEach { v ->
                                    Box(
                                        Modifier.size(34.dp).clip(CircleShape).border(1.5.dp, Color.White, CircleShape).background(qinblyAvatarColor(v.username)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(qinblyAvatarLetter(v.displayName.ifBlank { v.username }), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        if (v.avatarUrl.isNotBlank()) AsyncImage(model = v.avatarUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    }
                                }
                            }
                        }
                        // Compartilhar: no cantinho de baixo, abre a escolha de aplicativos do celular.
                        Column(
                            Modifier.clip(RoundedCornerShape(16.dp)).clickable {
                                val cap = qinblyDisplayCaption(current.caption)
                                val link = if (current.mediaType != "text") current.mediaUrl else ""
                                val text = listOf("Veja meu story no QINBLY", cap, link).filter { it.isNotBlank() }.joinToString("\n")
                                val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, text)
                                try { context.startActivity(android.content.Intent.createChooser(send, "Compartilhar").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { onNotice("Não foi possível compartilhar agora.") }
                            }.padding(horizontal = 2.dp, vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF1B1B1E)).border(1.dp, Color(0x59FFFFFF), CircleShape), contentAlignment = Alignment.Center) {
                                QinblyIconOf(QinblyIcon.Share, Color.White, 24.dp)
                            }
                            Text("Compartilhar", color = Color.White, fontSize = 11.5.sp, modifier = Modifier.padding(top = 5.dp))
                        }
                    }
                }
            }
        }
        }
        }
        }
    }

    if (composeOpen) QinblyDialog(onDismissRequest = { composeOpen = false }, properties = DialogProperties(usePlatformDefaultWidth = false), lift = false) {
        QinblyDialogKeyboardResize()
        val noRipple = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        val noRipple2 = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        Box(Modifier.fillMaxSize().clickable(interactionSource = noRipple, indication = null) { composeOpen = false }, contentAlignment = Alignment.BottomCenter) {
            Box(Modifier.fillMaxWidth().background(Color(0xE6000000)).clickable(interactionSource = noRipple2, indication = null) { }.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)) {
                QinblyStoryMessageBar(entry.username, Color(0xFF1B1B1E), Color(0xCCFFFFFF), onNotice,
                    onSent = { composeOpen = false; focusManager.clearFocus() }, onFocus = { }, liked = liked, onLike = { toggleLike() },
                    storyPhoto = if (current.mediaType == "image" || current.mediaType == "video") current.mediaUrl else "", storyIsVideo = current.mediaType == "video",
                    autoFocus = true)
            }
        }
    }
    if (showViewers) QinblyStorySummary(current.id, current.createdAt, accent, { showViewers = false }, onNotice, onOpenProfile = { u -> showViewers = false; onOpenProfile(u, index) })

    if (audienceAsk) QinblyDialog(onDismissRequest = { audienceAsk = false }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false), lift = false) {
        Box(Modifier.fillMaxSize().background(Color(0x80000000)).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { audienceAsk = false }, contentAlignment = Alignment.BottomCenter) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(Color(0xFF232325))
                .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { }
                .navigationBarsPadding().padding(top = 10.dp, bottom = 16.dp)) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF4A4A55)))
                Text("Quem pode ver este story", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 8.dp))
                listOf(
                    listOf("all", "Todos", "Qualquer pessoa"),
                    listOf("favorites", "Favoritos", "Só as pessoas da sua lista de Favoritos"),
                    listOf("friends", "Amigos", "Quem você segue e te segue"),
                    listOf("followers", "Seguidores", "Só quem te segue"),
                    listOf("near", "Perto de você", "Quem está na sua cidade")
                ).forEach { (key, title, sub) ->
                    val chosen = audienceSel == key
                    Row(Modifier.fillMaxWidth().clickable {
                        val sid = current.id.substringBefore("#")
                        val city = QinblyApi.myCity(prefs)
                        if (token.isNullOrBlank()) { audienceAsk = false; onNotice("Entre na sua conta.") }
                        else if (key == "near" && city.isBlank()) { audienceAsk = false; onNotice("O app ainda não sabe sua cidade.") }
                        else { audienceSel = key; audienceAsk = false
                            Thread {
                                try {
                                    QinblyApi.setStoryAudience(token, sid, key, city)
                                    android.os.Handler(android.os.Looper.getMainLooper()).post { onNotice("Pronto: agora este story é para \"$title\".") }
                                } catch (e: Exception) {
                                    android.os.Handler(android.os.Looper.getMainLooper()).post { onNotice(e.message ?: "Não foi possível mudar agora.") }
                                }
                            }.start() }
                    }.padding(horizontal = 20.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0x298F8CFF)), contentAlignment = Alignment.Center) {
                            Icon(when (key) { "all" -> Icons.Outlined.Public; "favorites" -> Icons.Outlined.StarBorder; "friends" -> Icons.Outlined.Groups; "followers" -> Icons.Outlined.PersonOutline; else -> Icons.Outlined.LocationOn }, contentDescription = null, tint = Color(0xFF8F8CFF), modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(sub, color = Color(0xFFA39DBD), fontSize = 13.sp)
                        }
                        if (chosen) Box(Modifier.size(24.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(QinblyBrand.Accent, Color(0xFF9A64F5)))), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        } else Box(Modifier.size(24.dp).clip(CircleShape).border(2.dp, Color(0xFF4A4A55), CircleShape))
                    }
                }
            }
        }
    }
    if (highlightAsk) androidx.compose.material3.AlertDialog(
        onDismissRequest = { highlightAsk = false },
        title = { Text("Adicionar aos favoritos") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Este story fica no seu perfil, na linha de favoritos, mesmo depois das 24 horas.")
                androidx.compose.material3.OutlinedTextField(highlightTitle, { highlightTitle = it.take(12) }, label = { Text("Nome do favorito") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                highlightAsk = false
                val sid = current.id.substringBefore("#")
                val title = highlightTitle.trim().ifBlank { "Favoritos" }
                if (token.isNullOrBlank()) onNotice("Entre na sua conta.")
                else Thread {
                    try {
                        QinblyApi.createHighlight(token, sid, title)
                        android.os.Handler(android.os.Looper.getMainLooper()).post { onNotice("Story nos seus favoritos.") }
                    } catch (e: Exception) {
                        android.os.Handler(android.os.Looper.getMainLooper()).post { onNotice(e.message ?: "Não foi possível adicionar agora.") }
                    }
                }.start()
            }) { Text("Adicionar", color = accent) }
        },
        dismissButton = { TextButton(onClick = { highlightAsk = false }) { Text("Cancelar", color = accent) } },
        containerColor = QiblyTheme.card, titleContentColor = QiblyTheme.text, textContentColor = QiblyTheme.text
    )
    if (confirmDelete) androidx.compose.material3.AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text(if (isContribPage) "Apagar esta resposta?" else "Excluir este story?") },
        text = { Text(if (isContribPage) "A resposta some do story coletivo." else "O story some para todo mundo e não dá para desfazer.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; deleteCurrent() }) { Text(if (isContribPage) "Apagar" else "Excluir", color = Color(0xFFD33B3B)) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar", color = accent) } },
        containerColor = QiblyTheme.card, titleContentColor = QiblyTheme.text, textContentColor = QiblyTheme.text
    )
    if (confirmBlock) androidx.compose.material3.AlertDialog(
        onDismissRequest = { confirmBlock = false },
        title = { Text("Bloquear @$storyOwner?") },
        text = { Text("Vocês não verão mais as publicações um do outro nem poderão se seguir ou trocar mensagens. Você pode desbloquear em Configurações > Contas bloqueadas.") },
        confirmButton = {
            TextButton(onClick = {
                confirmBlock = false
                if (token.isNullOrBlank()) onNotice("Entre na sua conta para bloquear.")
                else Thread {
                    try {
                        QinblyApi.blockByUsername(token, storyOwner)
                        Handler(Looper.getMainLooper()).post { onNotice("Usuário bloqueado."); onDismiss() }
                    } catch (e: Exception) { Handler(Looper.getMainLooper()).post { onNotice(e.message ?: "Não foi possível bloquear agora.") } }
                }.start()
            }) { Text("Bloquear", color = Color(0xFFD33B3B)) }
        },
        dismissButton = { TextButton(onClick = { confirmBlock = false }) { Text("Cancelar", color = accent) } },
        containerColor = QiblyTheme.card, titleContentColor = QiblyTheme.text, textContentColor = QiblyTheme.text
    )
    if (reportOpen) ReportReasonDialog(title = "Denunciar story: qual o motivo?", onDismiss = { reportOpen = false }) { reason ->
        reportOpen = false
        if (token.isNullOrBlank()) onNotice("Entre na sua conta para denunciar.")
        else Thread {
            try {
                QinblyApi.reportUserByUsername(token, storyOwner, reason)
                Handler(Looper.getMainLooper()).post { onNotice("Denúncia enviada. Obrigado por avisar.") }
            } catch (e: Exception) { Handler(Looper.getMainLooper()).post { onNotice(e.message ?: "Não foi possível enviar a denúncia agora.") } }
        }.start()
    }
}


/** Um coraçãozinho dos dois toques: onde foi tocado (px, dentro da tela do story). */
internal class QinblyFloatHeart(val id: Int, val x: Float, val y: Float)

/** Coração vermelho que nasce onde a pessoa tocou, sobe devagar, diminui um pouco e some (cerca de 1 segundo; esboço aprovado). */
@Composable
internal fun QinblyRisingHeart(x: Float, y: Float, onDone: () -> Unit) {
    var t by remember { mutableFloatStateOf(0f) }
    // Relógio feito à mão (tempo real): com "animações desligadas" no celular o animateTo terminaria na hora e o coração nem apareceria.
    LaunchedEffect(Unit) {
        val start = android.os.SystemClock.elapsedRealtime()
        while (t < 1f) {
            t = ((android.os.SystemClock.elapsedRealtime() - start) / 1000f).coerceAtMost(1f)
            kotlinx.coroutines.delay(16)
        }
        onDone()
    }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val sizeDp = 72.dp
    val half = with(density) { (sizeDp / 2).toPx() }
    val rise = with(density) { 150.dp.toPx() } * t
    // Entra "pulando" (0 a 15%): cresce um pouco além do tamanho e assenta; depois vai diminuindo e some.
    val scale = if (t < 0.15f) 0.5f + 0.7f * (t / 0.15f) else if (t < 0.25f) 1.2f - 0.2f * ((t - 0.15f) / 0.10f) else 1f - 0.4f * ((t - 0.25f) / 0.75f)
    val alpha = if (t < 0.5f) 1f else 1f - ((t - 0.5f) / 0.5f)
    QinblyIconOf(
        QinblyIcon.Favorite, Color(0xFFE5484D), sizeDp,
        Modifier.offset { androidx.compose.ui.unit.IntOffset((x - half).toInt(), (y - half - rise).toInt()) }
            .graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha.coerceIn(0f, 1f) }
    )
}

/** Aviãozinho de enviar do story: bico mais comprido, asas um pouco mais gordinhas e dobrinha maior (esboço aprovado, grade 24x24). */
@Composable
internal fun QinblyStorySendPlane(tint: Color, iconSize: androidx.compose.ui.unit.Dp) {
    androidx.compose.foundation.Canvas(modifier = Modifier.size(iconSize)) {
        val body = androidx.compose.ui.graphics.vector.PathParser().parsePathString("M3.53 4.23L20.54 3.27Q22.53 3.37 22.54 5.82L12.86 20.34C11.96 22.38 9.93 21.70 9.27 19.45L7.30 13.40L2.05 7.76C1.22 6.79 1.43 4.47 3.53 4.23Z").toPath()
        val fold = androidx.compose.ui.graphics.vector.PathParser().parsePathString("M7.30 13.40L14.05 9.22").toPath()
        val st = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        val k = size.width / 24f
        this.withTransform({ scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) }) {
            drawPath(body, tint, style = st)
            drawPath(fold, tint, style = st)
        }
    }
}

/** Mensagem de texto para o privado de quem postou o story (sem foto, áudio ou figurinha). */
@Composable
internal fun QinblyStoryMessageBar(username: String, fieldBg: Color, hintColor: Color, onNotice: (String) -> Unit, onSent: () -> Unit = {}, onFocus: (Boolean) -> Unit = {}, liked: Boolean = false, onLike: () -> Unit = {}, storyPhoto: String = "", storyIsVideo: Boolean = false, onOpenCompose: (() -> Unit)? = null, autoFocus: Boolean = false) {
    val onNotice: (String) -> Unit = qinblyToast(onNotice)
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("qinbly_session", android.content.Context.MODE_PRIVATE).byAccount() }
    val token = remember { prefs.getString("token", null) }
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val fieldFocus = remember { FocusRequester() }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    LaunchedEffect(autoFocus) {
        if (autoFocus) { kotlinx.coroutines.delay(200); try { fieldFocus.requestFocus() } catch (_: Exception) { }; keyboard?.show() }
    }
    // Responder por áudio: o microfone fica dentro do campo quando ele está vazio; ao gravar, a barra vira a mesma do chat.
    var recording by remember { mutableStateOf(false) }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) recording = true else onNotice("Permita o microfone para gravar áudio.")
    }
    LaunchedEffect(recording) { onFocus(recording) }
    // O story (foto ou vídeo) vai junto como miniaturinha no chat, logo antes da resposta (story de texto vai sem miniatura).
    fun sendStoryPhoto() {
        if (storyPhoto.contains("/post-media/")) QinblyApi.sendMessage(token.orEmpty(), username, "qinbly:story:" + (if (storyIsVideo) "video:" else "image:") + storyPhoto.substringAfter("/post-media/"))
    }
    fun sendVoice(file: java.io.File, secs: Int) {
        if (token.isNullOrBlank() || sending) { file.delete(); return }
        sending = true
        Thread {
            val main = android.os.Handler(android.os.Looper.getMainLooper())
            try {
                sendStoryPhoto()
                QinblyApi.sendVoiceMessage(context, token, username, file, secs)
                main.post { sending = false; onNotice("Áudio enviado."); onSent() }
            } catch (e: Exception) { main.post { sending = false; onNotice(e.message ?: "Não foi possível enviar o áudio.") } }
            finally { file.delete() }
        }.start()
    }
    fun send() {
        val body = draft.trim()
        if (body.isBlank() || token.isNullOrBlank() || sending) return
        sending = true
        Thread {
            val main = android.os.Handler(android.os.Looper.getMainLooper())
            try {
                sendStoryPhoto()
                QinblyApi.sendMessage(token, username, body.take(1000))
                main.post { draft = ""; sending = false; onNotice("Mensagem enviada."); onSent() }
            } catch (e: Exception) { main.post { sending = false; onNotice(e.message ?: "Não foi possível enviar a mensagem.") } }
        }.start()
    }
    if (recording) QinblyVoiceBar(
        accent = QinblyBrand.ChatBlue, textColor = Color.White, barColor = fieldBg,
        onCancel = { recording = false },
        onTooShort = { recording = false; onNotice("Segure um pouco mais para gravar a mensagem.") },
        onFailed = { recording = false; onNotice("Não foi possível gravar o áudio neste aparelho.") },
        onSend = { file, secs -> recording = false; sendVoice(file, secs) },
        modifier = Modifier.padding(horizontal = 0.dp)
    ) else
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(26.dp)).background(fieldBg).border(1.dp, Color(0x59FFFFFF), RoundedCornerShape(26.dp)).padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 4.dp), contentAlignment = Alignment.CenterStart) {
            if (draft.isEmpty()) Text("Enviar mensagem…", color = hintColor, fontSize = 16.sp)
            androidx.compose.foundation.text.BasicTextField(
                draft, { draft = it.take(1000) },
                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 16.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White), maxLines = 3,
                enabled = onOpenCompose == null,
                modifier = Modifier.fillMaxWidth().padding(end = if (draft.isEmpty()) 40.dp else 0.dp).focusRequester(fieldFocus).onFocusChanged { onFocus(it.isFocused) }
            )
            if (onOpenCompose != null) Box(Modifier.matchParentSize().clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onOpenCompose() })
            if (draft.isEmpty()) Box(
                Modifier.align(Alignment.CenterEnd).offset(x = 6.dp).size(40.dp).clip(CircleShape).clickable {
                    if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) recording = true
                    else micPermission.launch(android.Manifest.permission.RECORD_AUDIO)
                },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Outlined.Mic, contentDescription = "Responder por áudio", tint = Color.White, modifier = Modifier.size(26.dp)) }
        }
        // Avião (só aparece quando a pessoa escreve algo, como no chat) e, no canto, o coração; sem círculo em volta (esboço aprovado).
        val ready = draft.isNotBlank() && !sending
        if (draft.isNotBlank()) Box(Modifier.size(50.dp).clip(CircleShape).clickable(enabled = ready) { send() }, contentAlignment = Alignment.Center) { QinblyStorySendPlane(Color.White, 29.dp) }
        Box(Modifier.size(48.dp).clip(CircleShape).clickable { onLike() }, contentAlignment = Alignment.Center) {
            // Só fica vermelho e cheio depois de curtir; antes é só o contorno branco (esboço aprovado).
            if (liked) QinblyIconOf(QinblyIcon.Favorite, Color(0xFFE5484D), 38.dp)
            else androidx.compose.material3.Icon(Icons.Default.FavoriteBorder, contentDescription = "Curtir", tint = Color.White, modifier = Modifier.size(36.dp))
        }
    }
}

/** Resumo do story, só para quem postou: quantos viram/curtiram, quando viram e quem está perto. Tudo numa rolagem só. */
@Composable
internal fun QinblyStorySummary(storyId: String, createdAt: String, accent: Color, onDismiss: () -> Unit, onNotice: (String) -> Unit, onOpenProfile: (String) -> Unit = {}) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount() }
    val token = remember { prefs.getString("token", null) }
    val ownerCity = remember { (prefs.getString("market_city", null)?.takeIf { it.isNotBlank() } ?: prefs.getString("device_place", null)).orEmpty() }
    var viewers by remember { mutableStateOf<List<QinblyApi.StoryViewer>?>(null) }
    var cities by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var likedBy by remember { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(storyId) {
        if (token.isNullOrBlank()) { viewers = emptyList(); return@LaunchedEffect }
        try {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val list = QinblyApi.getStoryViewers(token, storyId)
                val cm = HashMap<String, String>()
                try {
                    val a = org.json.JSONArray(QinblyApi.rest(token, "GET", "story_views?story_id=eq.$storyId&select=city,profiles!story_views_viewer_id_fkey(username)"))
                    for (i in 0 until a.length()) { val o = a.getJSONObject(i); val u = o.optJSONObject("profiles")?.optString("username").orEmpty(); val c = o.optString("city"); if (u.isNotBlank() && c.isNotBlank() && c != "null") cm[u] = c }
                } catch (_: Exception) { }
                val lk = HashSet<String>()
                try {
                    val a = org.json.JSONArray(QinblyApi.rest(token, "GET", "story_likes?story_id=eq.$storyId&select=profiles!story_likes_user_id_fkey(username)"))
                    for (i in 0 until a.length()) { val u = a.getJSONObject(i).optJSONObject("profiles")?.optString("username").orEmpty(); if (u.isNotBlank()) lk.add(u) }
                } catch (_: Exception) { }
                cities = cm; likedBy = lk; viewers = list
            }
        } catch (e: Exception) { viewers = emptyList(); onNotice(e.message ?: "Não foi possível ver quem viu.") }
    }
    var tab by remember { mutableIntStateOf(0) }
    val violet = Color(0xFFA78BFA)
    val muted = Color(0xFF8E8E93)
    val list = viewers
    @Composable fun TabPill(selected: Boolean, onClick: () -> Unit, modifier: Modifier, content: @Composable (Color) -> Unit) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Box(
                Modifier.height(44.dp).widthIn(min = 108.dp).clip(RoundedCornerShape(50)).background(if (selected) Color(0xFF2C2C30) else Color.Transparent).clickable(onClick = onClick).padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) { content(if (selected) violet else muted) }
        }
    }
    QinblyFullScreen("", onDismiss, background = Color(0xFF1F1F21), contentColor = Color.White, scroll = false, headerContent = {
        TabPill(tab == 0, { tab = 0 }, Modifier.weight(1f)) { tint ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(Icons.Outlined.Visibility, contentDescription = "Quem viu", tint = tint, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Text((list?.size ?: 0).toString(), color = if (tab == 0) Color.White else muted, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        TabPill(tab == 1, { tab = 1 }, Modifier.weight(1f)) { tint ->
            androidx.compose.material3.Icon(Icons.Filled.BarChart, contentDescription = "Desempenho", tint = tint, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(40.dp))
    }) {
        if (list == null) { Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = accent, modifier = Modifier.size(28.dp)) }; return@QinblyFullScreen }
        val line = Color(0xFF2A2A30)
        androidx.compose.material3.HorizontalDivider(color = line)
        fun near(v: QinblyApi.StoryViewer): Boolean { val c = cities[v.username].orEmpty(); return c.isNotBlank() && ownerCity.isNotBlank() && c.equals(ownerCity, ignoreCase = true) }
        if (tab == 0) {
            // Quem viu: avatar, nome, cidade e há quanto tempo.
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
                if (list.isEmpty()) item { Text("Ninguém viu ainda.", color = Color(0xFFF2F4F8), fontSize = 16.sp, modifier = Modifier.padding(vertical = 24.dp)) }
                items(list, key = { it.username }) { v ->
                    val sub = if (near(v)) "Sua cidade" else cities[v.username]?.substringBefore(",") ?: "Cidade não informada"
                    Row(Modifier.fillMaxWidth().clickable { onOpenProfile(v.username) }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(CircleShape).background(qinblyAvatarColor(v.username)), contentAlignment = Alignment.Center) {
                            Text(qinblyAvatarLetter(v.displayName.ifBlank { v.username }), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                            if (v.avatarUrl.isNotBlank()) AsyncImage(model = v.avatarUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(v.displayName.ifBlank { v.username }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(sub, color = muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (v.username in likedBy) { QinblyIconOf(QinblyIcon.Favorite, Color(0xFFE5484D), 18.dp); Spacer(Modifier.width(8.dp)) }
                        Text(qinblyAgo(v.viewedAt), color = muted, fontSize = 15.sp)
                    }
                }
                item { Spacer(Modifier.height(40.dp)) }
            }
        } else {
            // Desempenho: visualizações e curtidas, e a linha das visualizações acumuladas nas últimas 24 h.
            val start = try { java.time.OffsetDateTime.parse(createdAt).toInstant().toEpochMilli() } catch (_: Exception) { 0L }
            val perBucket = IntArray(12)
            for (v in list) {
                val t = try { java.time.OffsetDateTime.parse(v.viewedAt).toInstant().toEpochMilli() } catch (_: Exception) { 0L }
                if (start > 0 && t > 0) perBucket[(((t - start) / 3_600_000L) / 2).toInt().coerceIn(0, 11)]++
            }
            val cum = IntArray(13)
            for (i in 1..12) cum[i] = cum[i - 1] + perBucket[i - 1]
            val maxC = cum[12].coerceAtLeast(1)
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
                item {
                    Row(Modifier.fillMaxWidth().padding(vertical = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            androidx.compose.material3.Icon(Icons.Outlined.Visibility, contentDescription = null, tint = violet, modifier = Modifier.size(24.dp))
                            Text(list.size.toString(), color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.SemiBold)
                            Text("Visualizações", color = muted, fontSize = 16.sp)
                        }
                        Box(Modifier.width(1.dp).height(84.dp).background(line))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            androidx.compose.material3.Icon(Icons.Default.FavoriteBorder, contentDescription = null, tint = violet, modifier = Modifier.size(24.dp))
                            Text(likedBy.size.toString(), color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.SemiBold)
                            Text("Curtidas", color = muted, fontSize = 16.sp)
                        }
                    }
                    androidx.compose.material3.HorizontalDivider(color = line)
                    Row(Modifier.fillMaxWidth().padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Desempenho", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp, modifier = Modifier.weight(1f))
                        Text("Últimas 24 h", color = muted, fontSize = 15.sp)
                    }
                    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().padding(top = 18.dp).height(220.dp)) {
                        val w = size.width; val h = size.height
                        val padX = 6.dp.toPx(); val padTop = 10.dp.toPx(); val baseY = h - 4.dp.toPx()
                        val pts = (0..12).map { i -> androidx.compose.ui.geometry.Offset(padX + (w - 2 * padX) * i / 12f, baseY - (baseY - padTop) * cum[i] / maxC) }
                        val curve = androidx.compose.ui.graphics.Path().apply {
                            moveTo(pts[0].x, pts[0].y)
                            for (i in 1..12) { val a = pts[i - 1]; val b = pts[i]; val mx = (a.x + b.x) / 2f; cubicTo(mx, a.y, mx, b.y, b.x, b.y) }
                        }
                        val fill = androidx.compose.ui.graphics.Path().apply { addPath(curve); lineTo(pts[12].x, baseY); lineTo(pts[0].x, baseY); close() }
                        drawPath(fill, androidx.compose.ui.graphics.Brush.verticalGradient(listOf(violet.copy(alpha = 0.40f), violet.copy(alpha = 0.02f)), startY = padTop, endY = baseY))
                        drawLine(line, androidx.compose.ui.geometry.Offset(padX, baseY), androidx.compose.ui.geometry.Offset(w - padX, baseY), strokeWidth = 1.5.dp.toPx())
                        drawPath(curve, violet, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                        drawCircle(violet.copy(alpha = 0.25f), 11.dp.toPx(), pts[12])
                        drawCircle(violet, 6.dp.toPx(), pts[12])
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp, start = 6.dp, end = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        for (t in listOf("0h", "6h", "12h", "18h", "24h")) Text(t, color = muted, fontSize = 14.sp)
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(violet))
                        Spacer(Modifier.width(10.dp))
                        Text("Visualizações acumuladas", color = muted, fontSize = 15.sp)
                    }
                    Spacer(Modifier.height(40.dp))
                }
            }
        }
    }
}

/** Stories silenciados: a pessoa vai para o fim da fila, sem o aro colorido. Fica guardado no celular (rápido) e no servidor (vale em todos os aparelhos). */
internal object QinblyStoryMute {
    var version by mutableIntStateOf(0)
    private fun all(prefs: android.content.SharedPreferences): Set<String> = prefs.getStringSet("story_muted", emptySet()).orEmpty()
    fun isMuted(prefs: android.content.SharedPreferences, username: String): Boolean {
        version // faz a tela recompor quando muda
        return username.lowercase() in all(prefs)
    }
    fun mute(prefs: android.content.SharedPreferences, username: String) {
        prefs.edit().putStringSet("story_muted", all(prefs) + username.lowercase()).apply(); version++
        push(prefs, username, true)
    }
    fun unmute(prefs: android.content.SharedPreferences, username: String) {
        prefs.edit().putStringSet("story_muted", all(prefs) - username.lowercase()).apply(); version++
        push(prefs, username, false)
    }
    /** Avisa o servidor em segundo plano (para valer em todos os aparelhos). Se faltar rede, o próximo sync acerta. */
    private fun push(prefs: android.content.SharedPreferences, username: String, muted: Boolean) {
        val token = prefs.getString("token", null)?.takeIf { it.isNotBlank() } ?: return
        Thread {
            try { QinblyApi.rest(token, "POST", "rpc/story_mute_set", JSONObject().put("p_username", username.lowercase()).put("p_muted", muted).toString(), "return=minimal") } catch (_: Exception) {}
        }.start()
    }
    /** Busca a lista do servidor. Na primeira vez, sobe o que já estava só neste celular; depois o servidor manda. Chamar fora da tela principal. */
    fun sync(prefs: android.content.SharedPreferences) {
        val token = prefs.getString("token", null)?.takeIf { it.isNotBlank() } ?: return
        try {
            val arr = org.json.JSONArray(QinblyApi.rest(token, "POST", "rpc/story_mute_list", "{}"))
            val server = (0 until arr.length()).map { arr.optString(it).lowercase() }.filter { it.isNotBlank() }.toSet()
            if (!prefs.getBoolean("story_mute_migrated", false)) {
                for (u in all(prefs) - server) QinblyApi.rest(token, "POST", "rpc/story_mute_set", JSONObject().put("p_username", u).put("p_muted", true).toString(), "return=minimal")
                prefs.edit().putBoolean("story_mute_migrated", true).putStringSet("story_muted", all(prefs) + server).apply()
            } else prefs.edit().putStringSet("story_muted", server).apply()
            version++
        } catch (_: Exception) {}
    }
}
