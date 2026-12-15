package app.qinbly.android

import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
import androidx.compose.runtime.DisposableEffect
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
    var fullAccess by remember { mutableStateOf(hasFullGalleryAccess(context)) }
    var reloadTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(granted, reloadTick) {
        if (granted) items = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { loadRecentMedia(context) }
    }
    // Voltando das configurações (onde a pessoa pode liberar todas as fotos), recarrega a galeria.
    DisposableEffect(Unit) {
        val owner = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }.firstOrNull { it is androidx.lifecycle.LifecycleOwner } as? androidx.lifecycle.LifecycleOwner
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) { granted = hasGalleryPermission(context); fullAccess = hasFullGalleryAccess(context); reloadTick++ }
        }
        owner?.lifecycle?.addObserver(obs)
        onDispose { owner?.lifecycle?.removeObserver(obs) }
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
    val gridState = rememberLazyGridState()
    var previewRatio by remember { mutableStateOf(1.04f) }
    // Como o Instagram: o botão do canto alterna entre o quadro quadrado preenchido e o formato da própria foto (limites 4:5 e 1.91:1). Abre com a foto inteira.
    var previewFill by remember { mutableStateOf(false) }
    // Voltando do editor tocando numa miniatura: abre a galeria já na foto tocada (escolhida e à vista).
    LaunchedEffect(items) {
        val want = QinblyHubReturn.focus ?: return@LaunchedEffect
        if (items.isEmpty()) return@LaunchedEffect
        QinblyHubReturn.focus = null
        val at = items.indexOfFirst { it.uri == want }
        if (at >= 0 && !items[at].video) {
            selected.clear(); selected.add(items[at])
            val row = (at + 1) / 4 // +1: a câmera ocupa o primeiro quadradinho
            try { gridState.scrollToItem(maxOf(0, row - 2) * 4) } catch (_: Exception) { } // só a grade rola: a câmera é o item 0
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
        val limit = if (tab == 0) 6 else 20
        if (at >= 0) { if (selected.size > 1) selected.removeAt(at) }
        else if (selected.size < limit) selected.add(g)
        else onNotice(if (tab == 0) "O limite é de 6 fotos por publicação." else "O limite é de 20 fotos por vez.")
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
                    // Prévia grande
                    run {
                        val previewItem = selected.lastOrNull() ?: shown.firstOrNull()
                        // Igual ao Instagram: quadro de ponta a ponta; abre no formato da foto (inteira, sem cortar), dá para mover e dar zoom, e o botão do canto alterna com o quadrado preenchido.
                        val previewMaxH = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.47f).dp
                        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val previewH = if (previewFill) maxWidth else minOf(maxWidth / previewRatio.coerceIn(0.8f, 1.91f), previewMaxH)
                        Box(Modifier.fillMaxWidth().height(previewH).background(QiblyTheme.background)) {
                            if (previewItem != null) QinblyPanZoomPreview(previewItem.uri, previewItem.video, previewFill) { previewRatio = it }
                            if (previewItem != null && !previewItem.video) Box(
                                Modifier.align(Alignment.BottomStart).padding(10.dp).size(34.dp).clip(CircleShape).background(Color(0x99000000)).clickable { previewFill = !previewFill },
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {
                                    val w = size.width; val l = w * 0.36f; val sw = 1.8.dp.toPx()
                                    if (previewFill) {
                                        // preenchendo: setas para fora (toque para ver inteira)
                                        drawLine(Color.White, androidx.compose.ui.geometry.Offset(0f, w), androidx.compose.ui.geometry.Offset(0f, w - l), sw); drawLine(Color.White, androidx.compose.ui.geometry.Offset(0f, w), androidx.compose.ui.geometry.Offset(l, w), sw)
                                        drawLine(Color.White, androidx.compose.ui.geometry.Offset(w, 0f), androidx.compose.ui.geometry.Offset(w, l), sw); drawLine(Color.White, androidx.compose.ui.geometry.Offset(w, 0f), androidx.compose.ui.geometry.Offset(w - l, 0f), sw)
                                    } else {
                                        drawLine(Color.White, androidx.compose.ui.geometry.Offset(0f, l), androidx.compose.ui.geometry.Offset(l, l), sw); drawLine(Color.White, androidx.compose.ui.geometry.Offset(l, l), androidx.compose.ui.geometry.Offset(l, 0f), sw)
                                        drawLine(Color.White, androidx.compose.ui.geometry.Offset(w - l, w), androidx.compose.ui.geometry.Offset(w - l, w - l), sw); drawLine(Color.White, androidx.compose.ui.geometry.Offset(w - l, w - l), androidx.compose.ui.geometry.Offset(w, w - l), sw)
                                    }
                                }
                            }
                            if (previewItem?.video == true) Box(Modifier.align(Alignment.Center).size(58.dp).clip(CircleShape).background(Color(0x99000000)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                        }
                        }
                    }
                    // Abas e ajustes na mesma linha
                    run {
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
                            Box {
                                Box(Modifier.size(40.dp).clip(CircleShape).clickable { menuOpen = true }, contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Tune, contentDescription = "Ajustes", tint = textColor, modifier = Modifier.size(28.dp))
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
                    run {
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
                LazyVerticalGrid(
                    state = gridState, columns = GridCells.Fixed(4), modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 3.dp, end = 3.dp, top = 8.dp, bottom = qinblyNavBarPadding(floor = 0.dp, ignoreHandled = true) + 84.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (!granted) item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Permita o acesso às suas fotos e vídeos para escolher daqui.", color = textColor, fontSize = 15.sp, textAlign = TextAlign.Center)
                            Text("Permitir acesso", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(QinblyBrand.Action).clickable { permissionLauncher.launch(perms) }.padding(horizontal = 20.dp, vertical = 9.dp))
                        }
                    }
                    // Só algumas fotos liberadas (Android 14+): avisa e leva às configurações para liberar todas.
                    if (granted && !fullAccess) item(span = { GridItemSpan(maxLineSpan) }) {
                        Text("O app só enxerga algumas fotos. Toque aqui para liberar todas as fotos do celular.", color = textColor, fontSize = 13.sp, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).clip(RoundedCornerShape(12.dp)).background(QiblyTheme.soft)
                                .clickable {
                                    try {
                                        context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName)))
                                    } catch (_: Exception) { permissionLauncher.launch(perms) }
                                }.padding(12.dp))
                    }
                    // Câmera: primeiro quadradinho da galeria
                    item {
                        Box(
                            Modifier.aspectRatio(0.8f).clip(RoundedCornerShape(8.dp)).background(QiblyTheme.soft).clickable { onCamera() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = "Câmera", tint = textColor, modifier = Modifier.size(32.dp))
                        }
                    }
                    items(shown, key = { it.uri.toString() }) { g ->
                        val idx = selected.indexOfFirst { it.uri == g.uri }
                        val on = idx >= 0
                        Box(
                            Modifier.aspectRatio(0.8f).clip(RoundedCornerShape(8.dp))
                                .then(if (on) Modifier.border(BorderStroke(3.dp, Color(0xFF4F7CF0)), RoundedCornerShape(8.dp)) else Modifier)
                                .clickable { toggle(g) }
                        ) {
                            MediaThumb(g.uri, g.video, Modifier.fillMaxSize(), size = 320)
                            if (g.video) Box(Modifier.align(Alignment.Center).size(34.dp).clip(CircleShape).background(Color(0x88000000)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            // A foto escolhida sempre mostra a marca (✓ ou o número); os círculos vazios só aparecem depois de tocar em "Selecionar".
                            if (on) Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp).clip(CircleShape).background(Color(0xFF4F7CF0)).border(BorderStroke(1.5.dp, Color.White), CircleShape), contentAlignment = Alignment.Center) {
                                Text(if (selected.size > 1) "${idx + 1}" else "✓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            else if (multi && tab != 1) Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp).clip(CircleShape).background(Color(0x44000000)).border(BorderStroke(1.5.dp, Color.White), CircleShape))
                        }
                    }
                }
            }

            // Faixa sólida onde ficam os botões do celular: a galeria não aparece mais por trás deles.
            val systemBar = qinblyNavBarPadding(floor = 0.dp, ignoreHandled = true)
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(systemBar).background(QiblyTheme.background))

            // Botão roxo flutuando sobre as fotos
            Text(
                if (tab == 2) "Adicionar" else "Avançar", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = systemBar + 20.dp)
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


/** Prévia grande: mesmo tamanho da moldura, mas livre pra arrastar e dar zoom (pinça). */
@Composable
private fun QinblyPanZoomPreview(uri: Uri, video: Boolean, fill: Boolean = true, onRatio: (Float) -> Unit = {}) {
    val context = LocalContext.current
    val bmp by produceState<android.graphics.Bitmap?>(null, uri) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT >= 29) context.contentResolver.loadThumbnail(uri, android.util.Size(1600, 1600), null)
                else if (!video) context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
                else null
            } catch (_: Exception) { null }
        }
    }
    val b = bmp
    androidx.compose.runtime.LaunchedEffect(b) { if (b != null && b.height > 0) onRatio(b.width.toFloat() / b.height) }
    if (b == null) {
        MediaThumb(uri, video, Modifier.fillMaxSize(), size = 1000)
        return
    }
    // 0 = ainda não mexeu: abre preenchendo o quadro (ou com a foto inteira, se o botão do canto estiver em "ver inteira"). Dá para dar zoom e mover à vontade.
    var scale by remember(uri, fill) { mutableStateOf(0f) }
    var offX by remember(uri, fill) { mutableStateOf(0f) }
    var offY by remember(uri, fill) { mutableStateOf(0f) }
    var box by remember { mutableStateOf(IntSize.Zero) }
    // Tamanho da imagem antes do zoom: preenchendo o quadro (modo quadrado) ou inteira dentro dele (modo formato da foto).
    fun coverSize(): Pair<Float, Float> {
        if (box.width == 0 || box.height == 0) return 0f to 0f
        val kx = box.width.toFloat() / b.width; val ky = box.height.toFloat() / b.height
        val k = if (fill) maxOf(kx, ky) else minOf(kx, ky)
        return b.width * k to b.height * k
    }
    // Zoom mínimo: a foto inteira à mostra (sem cortar), com faixas pretas se a proporção for outra.
    fun minScale(): Float {
        if (!fill || box.width == 0 || box.height == 0) return 1f
        val kx = box.width.toFloat() / b.width; val ky = box.height.toFloat() / b.height
        return (minOf(kx, ky) / maxOf(kx, ky)).coerceIn(0.2f, 1f)
    }
    fun curScale() = if (scale <= 0f) 1f else scale
    fun limitX(sc: Float) = maxOf(0f, (coverSize().first * sc - box.width) / 2f)
    fun limitY(sc: Float) = maxOf(0f, (coverSize().second * sc - box.height) / 2f)
    Image(
        b.asImageBitmap(), contentDescription = null, contentScale = if (fill) ContentScale.Crop else ContentScale.Fit,
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { box = it }
            .pointerInput(uri) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()
                        val newScale = (curScale() * zoom).coerceIn(minScale(), 6f)
                        val mx = limitX(newScale)
                        val my = limitY(newScale)
                        val movable = event.changes.size > 1 || mx > 0f || my > 0f
                        scale = newScale
                        offX = (offX + pan.x).coerceIn(-mx, mx)
                        offY = (offY + pan.y).coerceIn(-my, my)
                        if (movable) event.changes.forEach { if (it.positionChanged()) it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            }
            .graphicsLayer { val sc = curScale(); scaleX = sc; scaleY = sc; translationX = offX; translationY = offY }
    )
}
