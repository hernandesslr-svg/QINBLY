package app.qinbly.android

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.window.DialogProperties

/**
 * PADRÃO DO APLICATIVO (ver PADRAO-SELETOR-FOTO.md): onde a pessoa escolhe foto da galeria, a câmera é a PRIMEIRA
 * célula da grade, e a câmera que abre é sempre a câmera padrão do app (QinblyCameraCapture, com o mesmo editor).
 * "Ver todas as fotos" abre a galeria completa do celular.
 *
 * Uso: troca `rememberLauncherForActivityResult(PickVisualMedia())` por `rememberQinblyPhotoLauncher { uri -> ... }`
 * (uma foto) ou `rememberQinblyMultiPhotoLauncher(max) { uris -> ... }` (várias) e continua chamando `.launch(...)`.
 */
internal class QinblyPhotoLauncher(private val openIt: () -> Unit) {
    @Suppress("UNUSED_PARAMETER")
    fun launch(request: Any? = null) = openIt()
}

/** Uma foto. Recebe null se a pessoa fechou sem escolher (igual ao seletor do Android). */
@Composable
internal fun rememberQinblyPhotoLauncher(onCamera: (() -> Unit)? = null, onResult: (Uri?) -> Unit): QinblyPhotoLauncher {
    var open by remember { mutableStateOf(false) }
    if (open) QinblyPhotoPickerDialog(
        max = 1, onCamera = onCamera, locked = emptyList(),
        onDone = { open = false; onResult(it.firstOrNull()) },
        onClose = { open = false; onResult(null) },
        onCameraHandled = { open = false }
    )
    return remember { QinblyPhotoLauncher { open = true } }
}

/** Várias fotos (até max). Recebe lista vazia se a pessoa fechou sem escolher. */
@Composable
internal fun rememberQinblyMultiPhotoLauncher(max: Int, onCamera: (() -> Unit)? = null, locked: () -> List<Uri> = { emptyList() }, allowVideo: () -> Boolean = { false }, onResult: (List<Uri>) -> Unit): QinblyPhotoLauncher {
    var open by remember { mutableStateOf(false) }
    var lockedAtOpen by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var videoAtOpen by remember { mutableStateOf(false) }
    val lockedNow by androidx.compose.runtime.rememberUpdatedState(locked)
    val videoNow by androidx.compose.runtime.rememberUpdatedState(allowVideo)
    if (open) QinblyPhotoPickerDialog(
        max = max.coerceAtLeast(2), onCamera = onCamera, locked = lockedAtOpen, allowVideo = videoAtOpen,
        onDone = { open = false; onResult(it) },
        onClose = { open = false; onResult(emptyList()) },
        onCameraHandled = { open = false }
    )
    return remember { QinblyPhotoLauncher { lockedAtOpen = lockedNow(); videoAtOpen = videoNow(); open = true } }
}

@Composable
private fun QinblyPhotoPickerDialog(
    max: Int, onCamera: (() -> Unit)?, locked: List<Uri>, onDone: (List<Uri>) -> Unit, onClose: () -> Unit, onCameraHandled: () -> Unit,
    allowVideo: Boolean = false
) {
    val context = LocalContext.current
    val multi = max > 1
    var granted by remember { mutableStateOf(hasGalleryPermission(context)) }
    var items by remember { mutableStateOf<List<GalleryItem>>(emptyList()) }
    // Fotos que já estão no editor ficam travadas no começo da lista (sempre as primeiras); as novas entram depois.
    val selected = remember { mutableStateListOf<Uri>().also { it.addAll(locked) } }
    var showCamera by remember { mutableStateOf(false) }
    val perms = if (android.os.Build.VERSION.SDK_INT >= 33) (if (allowVideo) arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES, android.Manifest.permission.READ_MEDIA_VIDEO) else arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES))
        else arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted = hasGalleryPermission(context) }
    val systemSingle = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) onDone(listOf(uri)) }
    val systemMulti = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(max.coerceAtLeast(2))) { uris -> if (uris.isNotEmpty()) onDone((locked + uris.filter { it !in locked }).take(max)) }
    fun openSystem() {
        val req = PickVisualMediaRequest(if (allowVideo) ActivityResultContracts.PickVisualMedia.ImageAndVideo else ActivityResultContracts.PickVisualMedia.ImageOnly)
        try { if (multi) systemMulti.launch(req) else systemSingle.launch(req) } catch (_: Exception) { }
    }
    LaunchedEffect(Unit) { if (!granted) permissionLauncher.launch(perms) }
    LaunchedEffect(granted) {
        if (granted) items = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { loadRecentMedia(context).filter { allowVideo || !it.video } }
    }
    if (showCamera) QinblyCameraCapture(onResult = { u -> showCamera = false; onDone(listOf(u)) }, onDismiss = { showCamera = false })

    var dragY by remember { mutableFloatStateOf(0f) }
    val dragAnim = androidx.compose.animation.core.animateFloatAsState(dragY, label = "sheetDrag")
    QinblyDialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        lift = false
    ) {
        // Painel cinza fininho que sobe de baixo, com uma risquinha no topo; fecha arrastando para baixo (ou tocando fora).
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
                .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { onClose() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                Modifier.fillMaxWidth().fillMaxHeight(0.82f).offset { androidx.compose.ui.unit.IntOffset(0, dragAnim.value.toInt().coerceAtLeast(0)) }
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)).background(Color(0xFF2A2A2E))
                    .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { }
                    .padding(bottom = qinblyNavBarPadding())
            ) {
                Column(
                    Modifier.fillMaxWidth().pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dy -> dragY = (dragY + dy).coerceAtLeast(0f) },
                            onDragEnd = { if (dragY > 160f) onClose() else dragY = 0f },
                            onDragCancel = { dragY = 0f }
                        )
                    },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.padding(top = 8.dp).width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x66FFFFFF)))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        val hasNew = selected.isNotEmpty() && selected.toList() != locked
                        Text(if (multi && selected.isNotEmpty()) "${selected.size} selecionada(s)" else if (allowVideo) "Escolher foto ou vídeo" else "Escolher foto", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                            modifier = Modifier.weight(1f))
                        if (multi) Text("Pronto", color = if (!hasNew) Color(0x66FFFFFF) else Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                            modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (!hasNew) Color(0x22FFFFFF) else QinblyBrand.Accent)
                                .clickable(enabled = hasNew) { onDone(selected.toList()) }.padding(horizontal = 18.dp, vertical = 8.dp))
                    }
                }
                LazyVerticalGrid(GridCells.Fixed(3), modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    // A câmera é sempre a primeira célula.
                    item {
                        Box(Modifier.aspectRatio(1f).background(Color(0xFF343438)).clickable {
                            if (onCamera != null) { onCameraHandled(); onCamera() } else showCamera = true
                        }, contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                QinblyIconOf(QinblyIcon.PhotoCamera, Color.White, 30.dp)
                                Text("Câmera", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                    items(items, key = { it.uri.toString() }) { g ->
                        val idx = selected.indexOf(g.uri)
                        Box(Modifier.aspectRatio(1f).clickable {
                            if (!multi) onDone(listOf(g.uri))
                            else if (g.video) { if (selected.isEmpty()) onDone(listOf(g.uri)) }
                            else if (idx >= 0) selected.remove(g.uri) else if (selected.size < max) selected.add(g.uri)
                        }) {
                            MediaThumb(g.uri, g.video, Modifier.fillMaxSize())
                            if (g.video) QinblyIconOf(QinblyIcon.PlayArrow, Color.White, 20.dp, Modifier.align(Alignment.BottomStart).padding(6.dp))
                            if (multi && !g.video) Box(
                                Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).clip(CircleShape)
                                    .background(if (idx >= 0) QinblyBrand.Accent else Color(0x66000000)),
                                contentAlignment = Alignment.Center
                            ) { if (idx >= 0) Text("${idx + 1}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                    if (!granted) item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Permita o acesso às suas fotos para escolher daqui.", color = Color(0xFFF2F4F8), fontSize = 16.sp)
                            Text("Permitir acesso", color = Color.White, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(QinblyBrand.Action).clickable { permissionLauncher.launch(perms) }.padding(horizontal = 20.dp, vertical = 10.dp))
                        }
                    }
                }
            }
        }
    }
}
