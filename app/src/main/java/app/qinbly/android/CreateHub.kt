package app.qinbly.android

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

private const val NEW_FAVORITE = "\u0000novo"

/**
 * Tela "Criar": prévia grande, abas (Publicação, Story, Favoritos) com câmera / recorte / ajustes na mesma linha,
 * "Galeria" + "Selecionar" e a grade de fotos. O botão roxo "Avançar" (ou "Adicionar") flutua sobre as fotos.
 * Em Favoritos, "Adicionar" abre uma folha "Adicionar a" com "Novo" e os favoritos que a pessoa já tem.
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
    var multi by remember { mutableStateOf(false) }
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
    var favChoice by remember { mutableStateOf("") }
    var sheetOpen by remember { mutableStateOf(false) }
    var nameDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    LaunchedEffect(username, favReload) {
        if (username.isBlank()) return@LaunchedEffect
        try {
            val list = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { QinblyApi.getHighlights(username, prefs.getString("token", null)) }
            favorites = list.groupBy { it.title }.map { it.key to it.value.first() }
        } catch (_: Exception) { }
    }

    val shown = items.filter {
        when {
            tab == 2 -> !it.video
            tab == 0 && filter == "Fotos" -> !it.video
            tab == 0 && filter == "Vídeos" -> it.video
            else -> true
        }
    }
    // A primeira foto já vem escolhida, para a prévia nunca ficar vazia.
    LaunchedEffect(tab, shown.firstOrNull()?.uri) {
        if (selected.isEmpty() && shown.isNotEmpty()) selected.add(shown.first())
    }
    fun toggle(g: GalleryItem) {
        val at = selected.indexOfFirst { it.uri == g.uri }
        val single = !multi || tab == 1 || (tab == 0 && g.video)
        if (single) { selected.clear(); selected.add(g); return }
        if (tab == 0 && selected.any { it.video }) selected.clear()
        val limit = if (tab == 0) 10 else 20
        if (at >= 0) { if (selected.size > 1) selected.removeAt(at) }
        else if (selected.size < limit) selected.add(g)
        else onNotice(if (tab == 0) "O limite é de 10 fotos por publicação." else "O limite é de 20 fotos por vez.")
    }
    fun addToFavorite(title: String) {
        qinblyUploadFavorite(context, prefs, title, selected.map { it.uri }, onNotice) { favReload++ }
        sheetOpen = false; nameDialog = false; newName = ""; favChoice = ""
        selected.clear(); multi = false
    }
    fun go() {
        if (selected.isEmpty()) { onNotice("Escolha uma foto ou vídeo."); return }
        when (tab) {
            0 -> onPostMedia(selected.map { it.uri }, selected.first().video)
            1 -> onStoryMedia(selected.first().uri, selected.first().video)
            else -> sheetOpen = true
        }
    }

    QinblyDialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false),
        lift = false
    ) {
        Box(Modifier.fillMaxSize().background(QiblyTheme.background)) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                // Topo: voltar e "Criar" no meio.
                Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 10.dp)) {
                    Box(Modifier.align(Alignment.CenterStart).size(40.dp).clip(CircleShape).background(QiblyTheme.soft).clickable { onClose() }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar", tint = textColor, modifier = Modifier.size(22.dp))
                    }
                    Text("Criar", color = textColor, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center))
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4), modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 3.dp, end = 3.dp, top = 8.dp, bottom = qinblyNavBarPadding() + 84.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    // Prévia grande
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        val previewItem = selected.lastOrNull() ?: shown.firstOrNull()
                        Box(Modifier.fillMaxWidth().padding(horizontal = 9.dp).aspectRatio(1.04f).clip(RoundedCornerShape(16.dp)).background(QiblyTheme.soft)) {
                            if (previewItem != null) MediaThumb(previewItem.uri, previewItem.video, Modifier.fillMaxSize(), size = 1000)
                            if (previewItem?.video == true) Box(Modifier.align(Alignment.Center).size(58.dp).clip(CircleShape).background(Color(0x99000000)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                        }
                    }
                    // Abas + câmera, recorte e ajustes na mesma linha
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf("Publicação", "Story", "Favoritos").forEachIndexed { i, label ->
                                val on = tab == i
                                Box(
                                    Modifier.padding(end = 5.dp).height(30.dp).clip(RoundedCornerShape(50))
                                        .background(if (on) textColor else QiblyTheme.soft)
                                        .clickable { if (tab != i) { tab = i; selected.clear(); multi = false } }
                                        .padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, color = if (on) QiblyTheme.background else textColor.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            Box(Modifier.size(30.dp).clip(CircleShape).background(QiblyTheme.soft).clickable { onCamera() }, contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.PhotoCamera, contentDescription = "Câmera", tint = textColor, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Box(Modifier.size(30.dp).clip(CircleShape).background(QiblyTheme.soft).clickable {
                                // O recorte fica no editor da próxima etapa.
                                if (tab == 2) onNotice("Escolha o favorito e toque em Adicionar.") else go()
                            }, contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Crop, contentDescription = "Recortar", tint = textColor, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Box {
                                Box(Modifier.size(30.dp).clip(CircleShape).background(QiblyTheme.soft).clickable { menuOpen = true }, contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Tune, contentDescription = "Ajustes", tint = textColor, modifier = Modifier.size(16.dp))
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
                    // "Galeria" (só o nome) e "Selecionar"
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (tab == 0 && filter != "Todos") filter else "Galeria",
                                color = textColor, fontSize = 17.sp, fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.weight(1f))
                            Row(
                                Modifier.clip(RoundedCornerShape(50)).background(if (multi) QiblyTheme.soft else Color.Transparent)
                                    .clickable {
                                        multi = !multi
                                        if (!multi && selected.size > 1) { val last = selected.last(); selected.clear(); selected.add(last) }
                                    }.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = textColor, modifier = Modifier.size(15.dp))
                                Text("Selecionar", color = textColor, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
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
                            Modifier.aspectRatio(0.8f).clip(RoundedCornerShape(8.dp))
                                .then(if (on) Modifier.border(BorderStroke(2.dp, textColor), RoundedCornerShape(8.dp)) else Modifier)
                                .clickable { toggle(g) }
                        ) {
                            MediaThumb(g.uri, g.video, Modifier.fillMaxSize(), size = 320)
                            if (g.video) Box(Modifier.align(Alignment.Center).size(34.dp).clip(CircleShape).background(Color(0x88000000)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            // Marcas só aparecem depois de tocar em "Selecionar".
                            if (multi && tab != 1) {
                                if (on) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(22.dp).clip(CircleShape).background(textColor), contentAlignment = Alignment.Center) {
                                    Text(if (selected.size > 1) "${idx + 1}" else "✓", color = QiblyTheme.background, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                else Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(22.dp).clip(CircleShape).background(Color(0x44000000)).border(BorderStroke(1.5.dp, Color.White), CircleShape))
                            }
                        }
                    }
                }
            }

            // Botão roxo flutuando sobre as fotos
            Text(
                if (tab == 2) "Adicionar" else "Avançar", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = qinblyNavBarPadding() + 20.dp)
                    .clip(RoundedCornerShape(50))
                    .background(QinblyBrand.Action.copy(alpha = if (selected.isNotEmpty()) 1f else 0.45f))
                    .clickable { go() }.padding(horizontal = 22.dp, vertical = 11.dp)
            )

            // Folha "Adicionar a" (Favoritos)
            if (sheetOpen) {
                Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { sheetOpen = false })
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)).background(QiblyTheme.background)
                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { }
                        .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = qinblyNavBarPadding() + 16.dp)
                ) {
                    Box(Modifier.align(Alignment.CenterHorizontally).width(38.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(soft.copy(alpha = 0.5f)))
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Adicionar a", color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(
                            "Adicionar", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(RoundedCornerShape(50))
                                .background(QinblyBrand.Action.copy(alpha = if (favChoice.isNotBlank()) 1f else 0.45f))
                                .clickable {
                                    when {
                                        favChoice.isBlank() -> onNotice("Escolha um favorito.")
                                        favChoice == NEW_FAVORITE -> nameDialog = true
                                        else -> addToFavorite(favChoice)
                                    }
                                }.padding(horizontal = 16.dp, vertical = 7.dp)
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            val on = favChoice == NEW_FAVORITE
                            Column(Modifier.width(64.dp).clickable { favChoice = NEW_FAVORITE }, horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier.size(56.dp).clip(CircleShape).border(BorderStroke(if (on) 2.dp else 1.5.dp, if (on) textColor else soft), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) { Text("+", color = textColor, fontSize = 26.sp, fontWeight = FontWeight.Light) }
                                Text("Novo", color = textColor, fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp))
                            }
                        }
                        items(favorites, key = { it.first }) { (title, cover) ->
                            val on = favChoice == title
                            Column(Modifier.width(64.dp).clickable { favChoice = title }, horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier.size(56.dp).clip(CircleShape).then(if (on) Modifier.border(BorderStroke(2.dp, textColor), CircleShape).padding(3.dp).clip(CircleShape) else Modifier)
                                        .background(soft.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (cover.mediaType == "text" || cover.mediaUrl.isBlank()) Text("Aa", color = textColor, fontWeight = FontWeight.Medium)
                                    else AsyncImage(model = cover.mediaUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                }
                                Text(title, color = textColor, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
                            }
                        }
                    }
                }
            }
        }
        if (nameDialog) AlertDialog(
            onDismissRequest = { nameDialog = false },
            containerColor = QiblyTheme.background,
            title = { Text("Novo favorito", color = textColor, fontWeight = FontWeight.Bold) },
            text = {
                BasicTextField(
                    value = newName,
                    onValueChange = { newName = it.replace("\n", "").take(12) },
                    singleLine = true,
                    textStyle = TextStyle(color = textColor, fontSize = 18.sp),
                    cursorBrush = SolidColor(QinblyBrand.Action),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxWidth().border(BorderStroke(1.dp, soft.copy(alpha = 0.5f)), RoundedCornerShape(10.dp)).padding(12.dp)) {
                            if (newName.isEmpty()) Text("Nome do favorito", color = soft, fontSize = 18.sp)
                            inner()
                        }
                    }
                )
            },
            confirmButton = {
                Text(
                    "Salvar", color = if (newName.isNotBlank()) QinblyBrand.Action else soft, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(enabled = newName.isNotBlank()) { addToFavorite(newName.trim()) }.padding(10.dp)
                )
            },
            dismissButton = { Text("Cancelar", color = textColor, modifier = Modifier.clickable { nameDialog = false }.padding(10.dp)) }
        )
    }
}
