package app.qinbly.android

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage

internal data class GalleryItem(val uri: Uri, val video: Boolean)

internal fun hasGalleryPermission(context: Context): Boolean {
    fun ok(p: String) = androidx.core.content.ContextCompat.checkSelfPermission(context, p) == android.content.pm.PackageManager.PERMISSION_GRANTED
    return if (Build.VERSION.SDK_INT >= 33) ok(android.Manifest.permission.READ_MEDIA_IMAGES) || ok(android.Manifest.permission.READ_MEDIA_VIDEO) || (Build.VERSION.SDK_INT >= 34 && ok("android.permission.READ_MEDIA_VISUAL_USER_SELECTED"))
    else ok(android.Manifest.permission.READ_EXTERNAL_STORAGE)
}

/** Tem acesso a TODA a galeria? (No Android 14+ a pessoa pode liberar só algumas fotos.) */
internal fun hasFullGalleryAccess(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < 33) return hasGalleryPermission(context)
    fun ok(p: String) = androidx.core.content.ContextCompat.checkSelfPermission(context, p) == android.content.pm.PackageManager.PERMISSION_GRANTED
    return ok(android.Manifest.permission.READ_MEDIA_IMAGES) || ok(android.Manifest.permission.READ_MEDIA_VIDEO)
}

/** Fotos e vídeos do celular, do mais novo para o mais antigo, na ordem da galeria (data da foto, não a data em que o arquivo chegou). */
internal fun loadRecentMedia(context: Context): List<GalleryItem> {
    val rows = mutableListOf<Triple<GalleryItem, Long, Long>>()
    try {
        val idCol = MediaStore.Files.FileColumns._ID
        val typeCol = MediaStore.Files.FileColumns.MEDIA_TYPE
        val image = MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE
        val video = MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
        val cols = if (Build.VERSION.SDK_INT >= 29) arrayOf(idCol, typeCol, MediaStore.MediaColumns.DATE_MODIFIED, MediaStore.MediaColumns.DATE_TAKEN)
                   else arrayOf(idCol, typeCol, MediaStore.MediaColumns.DATE_MODIFIED)
        context.contentResolver.query(
            MediaStore.Files.getContentUri("external"), cols, "$typeCol=? OR $typeCol=?",
            arrayOf(image.toString(), video.toString()), MediaStore.MediaColumns.DATE_MODIFIED + " DESC"
        )?.use { c ->
            while (c.moveToNext() && rows.size < 3000) {
                val id = c.getLong(0); val isVideo = c.getInt(1) == video
                val modified = c.getLong(2) * 1000L
                val taken = if (cols.size > 3) c.getLong(3) else 0L
                rows.add(Triple(GalleryItem(ContentUris.withAppendedId(if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id), isVideo), maxOf(taken, modified), id))
            }
        }
    } catch (_: Exception) { }
    return rows.sortedByDescending { it.second }.map { it.first }
}

@Composable
internal fun MediaThumb(uri: Uri, video: Boolean, modifier: Modifier, size: Int = 320) {
    val context = LocalContext.current
    val bmp by produceState<android.graphics.Bitmap?>(null, uri) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try { if (Build.VERSION.SDK_INT >= 29) context.contentResolver.loadThumbnail(uri, android.util.Size(size, size), null) else null } catch (_: Exception) { null }
        }
    }
    val b = bmp
    if (b != null) Image(b.asImageBitmap(), contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
    else if (!video) AsyncImage(model = uri, contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
    else Box(modifier.background(Color(0xFF262628)), contentAlignment = Alignment.Center) { QinblyIconOf(QinblyIcon.PlayArrow, Color.White, 28.dp) }
}
