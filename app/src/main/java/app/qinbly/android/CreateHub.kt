package app.qinbly.android

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/**
 * Tela "Criar" com quatro abas: Publicação, Story, Vídeo e Favoritos.
 * Só um botãozinho roxo no canto de cima segue para a próxima etapa (Avançar / Adicionar).
 */
@Composable
internal fun QinblyCreateHub(
    prefs: android.content.SharedPreferences,
    username: String,
    onClose: () -> Unit,
    onPostMedia: (List<Uri>, Boolean) -> Unit,
    onStoryMedia: (Uri, Boolean) -> Unit,
    onCamera: () -> Unit,
    onText: () -> Unit,
    onPoll: () -> Unit,
    onNotice: (String) -> Unit
) {
    val context = LocalContext.current
    val textColor = RemoteAppearance.screenTextColor
    val soft = RemoteAppearance.screenSecondaryTextColor
    var tab by remember { mutableIntStateOf(0) }
    var granted by remember { mutableStateOf(hasGalleryPermission(context)) }
    var items by remember { mutableStateOf<List<GalleryItem>>(emptyList()) }
    val selected = remember { mutableStateListOf<GalleryItem>() }
    var filter by remember { mutableStateOf("Todos") }
    var menuOpen by remember { mutableStateOf(false) }
    val perms = if (android.os.Build.VERSION.SDK_INT >= 33)
        arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES, android.Manifest.permission.READ_MEDIA_VIDEO)
    else arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted = hasGalleryPermission(context) }
    LaunchedEffect(granted) {
        if (granted) items = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { loadRecentMedia(context) }
    }
    LaunchedEffect(Unit) { if (!granted) permissionLauncher.launch(perms) }

    // Favoritos
    var favorites by remember { mutableStateOf<List<Pair<String, QinblyApi.Highlight>>>(emptyList()) }
    var favReload by remember { mutableIntStateOf(0) }
    var favPicked by remember { mutableStateOf("") }
    var favEditor by remember { mutableStateOf<String?>(null) }
    var favCreating by remember { mutableStateOf(false) }
    LaunchedEffect(username, favReload) {
        if (username.isBlank()) return@LaunchedEffect
        try {
            val list = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { QinblyApi.getHighlights(username, prefs.getString("token", null)) }
            favorites = list.groupBy { it.title }.map { it.key to it.value.first() }
        } catch (_: Exception) { }
    }

    val shown = items.filter {
        when {
            tab == 2 -> it.video
            tab == 0 && filter == "Fotos" -> !it.video
            tab == 0 && filter == "Vídeos" -> it.video
            else -> true
        }
    }
    fun toggle(g: GalleryItem) {
        val at = selected.indexOfFirst { it.uri == g.uri }
        if (tab != 0 || g.video) {
            // Story, Vídeo e qualquer vídeo: um só item por vez.
            selected.clear(); if (at < 0) selected.add(g)
            return
        }
        if (selected.any { it.video }) selected.clear()
        if (at >= 0) selected.remove(selected[at])
        else if (selected.size < 10) selected.add(g) else onNotice("O limite é de 10 fotos por publicação.")
    }
    fun go() {
        when (tab) {
            0 -> if (selected.isEmpty()) onNotice("Escolha uma foto ou vídeo.") else onPostMedia(selected.map { it.uri }, selected.first().video)
            1 -> if (selected.isEmpty()) onNotice("Escolha uma foto ou vídeo para o story.") else onStoryMedia(selected.first().uri, selected.first().video)
            2 -> if (selected.isEmpty()) onNotice("Escolha um vídeo.") else onPostMedia(listOf(selected.first().uri), true)
            else -> if (favPicked.isBlank()) onNotice("Escolha um favorito.") else favEditor = favPicked
        }
    }
    val ready = when (tab) { 3 -> favPicked.isNotBlank(); else -> selected.isNotEmpty() }

    QinblyDialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false),
        lift = false
    ) {
        Column(Modifier.fillMaxSize().background(QiblyTheme.background).statusBarsPadding()) {
            // Topo: X, "Criar" e o botãozinho roxo no canto.
            Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp)) {
                Box(Modifier.align(Alignment.CenterStart).size(44.dp).clip(CircleShape).clickable { onClose() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, contentDescription = "Fechar", tint = textColor, modifier = Modifier.size(26.dp))
                }
                Text("Criar", color = textColor, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center))
                Text(
                    if (tab == 3) "Adicionar" else "Avançar", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).clip(RoundedCornerShape(50))
                        .background(QinblyBrand.Action.copy(alpha = if (ready) 1f else 0.45f))
                        .clickable { go() }.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }
            // Abas
            Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                listOf("Publicação", "Story", "Vídeo", "Favoritos").forEachIndexed { i, label ->
                    val on = tab == i
                    Column(
                        Modifier.weight(1f).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {
                            if (tab != i) { tab = i; selected.clear() }
                        }.padding(top = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(Modifier.width(androidx.compose.foundation.layout.IntrinsicSize.Max), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(label, color = if (on) textColor else soft, fontSize = 15.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                            Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(2.5.dp).clip(RoundedCornerShape(2.dp)).background(if (on) textColor else Color.Transparent))
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(soft.copy(alpha = 0.25f)))

            if (tab == 3) {
                // ── Favoritos ──
                LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 14.dp, bottom = qinblyNavBarPadding())) {
                    item {
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(QiblyTheme.soft).padding(vertical = 6.dp)) {
                            Text("Adicionar aos Favoritos", color = textColor, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
                            Row(
                                Modifier.fillMaxWidth().clickable { favCreating = true }.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(46.dp).clip(CircleShape).background(soft.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                                    Text("+", color = textColor, fontSize = 26.sp, fontWeight = FontWeight.Medium)
                                }
                                Text("Criar novo favorito", color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(start = 14.dp))
                            }
                            favorites.forEach { (title, cover) ->
                                val on = favPicked == title
                                Row(
                                    Modifier.fillMaxWidth().clickable { favPicked = if (on) "" else title }.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(Modifier.size(50.dp).clip(CircleShape).border(BorderStroke(2.dp, QinblyBrand.Action), CircleShape).padding(3.dp).clip(CircleShape).background(soft.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                                        if (cover.mediaType == "text" || cover.mediaUrl.isBlank()) Text("Aa", color = textColor, fontWeight = FontWeight.Medium)
                                        else AsyncImage(model = cover.mediaUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                    }
                                    Text(title, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f).padding(start = 14.dp))
                                    Box(
                                        Modifier.size(26.dp).clip(CircleShape)
                                            .background(if (on) QinblyBrand.Action else Color.Transparent)
                                            .border(BorderStroke(2.dp, if (on) QinblyBrand.Action else soft), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) { if (on) Text("✓", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                                }
                            }
                            if (favorites.isEmpty()) Text("Você ainda não tem favoritos. Toque em \"Criar novo favorito\".", color = soft, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                        }
                    }
                }
            } else {
                // ── Publicação / Story / Vídeo: prévia grande + galeria ──
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4), modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 3.dp, end = 3.dp, top = 12.dp, bottom = qinblyNavBarPadding()),
                    horizontalArrangement = Arrangement.spacedBy(3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        val previewItem = selected.lastOrNull() ?: shown.firstOrNull()
                        Box(Modifier.fillMaxWidth().padding(horizontal = 9.dp).aspectRatio(if (tab == 1) 0.8f else 1.33f).clip(RoundedCornerShape(18.dp)).background(QiblyTheme.soft)) {
                            if (previewItem != null) MediaThumb(previewItem.uri, previewItem.video, Modifier.fillMaxSize(), size = 900)
                            if (previewItem?.video == true) Box(Modifier.align(Alignment.Center).size(58.dp).clip(CircleShape).background(Color(0x99000000)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                when (tab) { 2 -> "Vídeos"; else -> if (filter == "Todos") "Galeria" else filter },
                                color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold
                            )
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = textColor, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.weight(1f))
                            Box(Modifier.size(42.dp).clip(CircleShape).background(QiblyTheme.soft).clickable { onCamera() }, contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.PhotoCamera, contentDescription = "Câmera", tint = textColor, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Box {
                                Box(Modifier.size(42.dp).clip(CircleShape).background(QiblyTheme.soft).clickable { menuOpen = true }, contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Tune, contentDescription = "Opções", tint = textColor, modifier = Modifier.size(22.dp))
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    if (tab == 0) listOf("Todos", "Fotos", "Vídeos").forEach { f ->
                                        DropdownMenuItem(text = { Text(if (filter == f) "✓ $f" else f) }, onClick = { filter = f; menuOpen = false })
                                    }
                                    DropdownMenuItem(text = { Text("Escrever um texto") }, onClick = { menuOpen = false; onText() })
                                    DropdownMenuItem(text = { Text("Criar uma enquete") }, onClick = { menuOpen = false; onPoll() })
                                }
                            }
                        }
                    }
                    if (!granted) item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Permita o acesso às suas fotos e vídeos para escolher daqui.", color = textColor, fontSize = 15.sp, textAlign = TextAlign.Center)
                            Text("Permitir acesso", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(QinblyBrand.Action).clickable { permissionLauncher.launch(perms) }.padding(horizontal = 20.dp, vertical = 9.dp))
                        }
                    }
                    items(shown, key = { it.uri.toString() }) { g ->
                        val idx = selected.indexOfFirst { it.uri == g.uri }
                        val on = idx >= 0
                        Box(
                            Modifier.aspectRatio(0.74f).clip(RoundedCornerShape(8.dp))
                                .then(if (on) Modifier.border(BorderStroke(2.5.dp, textColor), RoundedCornerShape(8.dp)) else Modifier)
                                .clickable { toggle(g) }
                        ) {
                            MediaThumb(g.uri, g.video, Modifier.fillMaxSize(), size = 320)
                            if (g.video) Box(Modifier.align(Alignment.Center).size(34.dp).clip(CircleShape).background(Color(0x88000000)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            if (on) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(22.dp).clip(CircleShape).background(textColor), contentAlignment = Alignment.Center) {
                                Text(if (tab == 0 && selected.size > 1) "${idx + 1}" else "✓", color = QiblyTheme.background, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        if (favCreating) QinblyFavoriteEditor(existingTitle = null, onClose = { favCreating = false }) { title, uris ->
            favCreating = false
            qinblyUploadFavorite(context, prefs, title, uris, onNotice) { favReload++ }
        }
        val addTo = favEditor
        if (addTo != null) QinblyFavoriteEditor(existingTitle = addTo, onClose = { favEditor = null }) { title, uris ->
            favEditor = null
            qinblyUploadFavorite(context, prefs, title, uris, onNotice) { favReload++ }
        }
    }
}
