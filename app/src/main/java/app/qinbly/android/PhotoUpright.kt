package app.qinbly.android

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.content.Context
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker

// Deixa a foto da câmera em pé e com um pouco de nitidez (usado antes de abrir o editor).

private fun qinblyExifMatrix(path: String): Matrix {
    val m = Matrix()
    try {
        val exif = android.media.ExifInterface(path)
        when (exif.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
            android.media.ExifInterface.ORIENTATION_TRANSPOSE -> { m.postRotate(90f); m.postScale(-1f, 1f) }
            android.media.ExifInterface.ORIENTATION_TRANSVERSE -> { m.postRotate(270f); m.postScale(-1f, 1f) }
        }
    } catch (_: Exception) { }
    return m
}

/**
 * A câmera (CameraX) salva o JPEG "deitado" com um aviso de rotação (EXIF). Várias telas do editor leem só a largura e a
 * altura do arquivo e ignoram esse aviso, o que deixava a foto pequena no meio de um quadro largo. Aqui a foto é regravada
 * já em pé (sem depender do aviso) e depois recebe um pouco de nitidez, porque as câmeras de celular (principalmente a da
 * frente) suavizam os detalhes. Roda fora da tela principal; se algo falhar, mantém o arquivo como está.
 */
internal fun qinblyMakeUpright(file: java.io.File) {
    try {
        val m = qinblyExifMatrix(file.absolutePath)
        if (!m.isIdentity) {
            val src = BitmapFactory.decodeFile(file.absolutePath) ?: return
            val out = Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
            java.io.FileOutputStream(file).use { out.compress(Bitmap.CompressFormat.JPEG, 95, it) }
            if (out !== src) src.recycle()
            out.recycle()
        }
    } catch (_: Throwable) { return }
    qinblySharpenFile(file, 0.55f)
}

/** Dá nitidez numa foto salva (limita a ~6 megapixels para não faltar memória). Em qualquer erro, deixa o arquivo como está. */
internal fun qinblySharpenFile(file: java.io.File, amount: Float) {
    try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return
        var sample = 1
        while ((bounds.outWidth.toLong() / sample) * (bounds.outHeight.toLong() / sample) > 16_000_000L) sample *= 2
        val decoded = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return
        val pixels = decoded.width.toLong() * decoded.height
        var work = decoded
        if (pixels > 6_000_000L) {
            val f = Math.sqrt(6_000_000.0 / pixels).toFloat()
            work = Bitmap.createScaledBitmap(decoded, (decoded.width * f).toInt().coerceAtLeast(8), (decoded.height * f).toInt().coerceAtLeast(8), true)
            decoded.recycle()
        }
        val mutable = if (work.isMutable) work else work.copy(Bitmap.Config.ARGB_8888, true).also { work.recycle() }
        qinblySharpen(mutable, amount, 2)
        java.io.FileOutputStream(file).use { mutable.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        mutable.recycle()
    } catch (_: Throwable) { }
}

/** Giro (graus) que o EXIF pede para a foto ficar em pé. */
internal fun qinblyExifRotation(context: Context, uri: android.net.Uri): Int = try {
    context.contentResolver.openInputStream(uri)?.use { s ->
        when (android.media.ExifInterface(s).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    } ?: 0
} catch (_: Throwable) { 0 }

/** Devolve a foto girada como o celular a mostra (a decodificação crua ignora o EXIF). */
internal fun qinblyUpright(context: Context, uri: android.net.Uri, bmp: android.graphics.Bitmap): android.graphics.Bitmap {
    val rot = qinblyExifRotation(context, uri)
    if (rot == 0) return bmp
    val m = android.graphics.Matrix().apply { postRotate(rot.toFloat()) }
    val out = android.graphics.Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    if (out !== bmp) bmp.recycle()
    return out
}

/** Tamanho da foto (já em pé) e, se achar, o rosto maior: centro e largura em fração da foto (0..1). */
internal class QinblyPhotoInfo(val width: Int, val height: Int, val hasFace: Boolean, val faceCx: Float, val faceCy: Float, val faceW: Float)

internal fun qinblyPhotoInfo(context: Context, uri: android.net.Uri): QinblyPhotoInfo? {
    try {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val rot = qinblyExifRotation(context, uri)
        val w = if (rot == 90 || rot == 270) bounds.outHeight else bounds.outWidth
        val h = if (rot == 90 || rot == 270) bounds.outWidth else bounds.outHeight
        var face: Triple<Float, Float, Float>? = null
        var landmarker: FaceLandmarker? = null
        try {
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1024) sample *= 2
            val small = context.contentResolver.openInputStream(uri)?.use {
                android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
            }
            if (small != null) {
                val upright = qinblyUpright(context, uri, small)
                val base = BaseOptions.builder().setModelAssetPath("face_landmarker.task").build()
                val options = FaceLandmarker.FaceLandmarkerOptions.builder()
                    .setBaseOptions(base).setRunningMode(RunningMode.IMAGE).setNumFaces(3).build()
                val lm = FaceLandmarker.createFromOptions(context.applicationContext, options)
                landmarker = lm
                val result = lm.detect(BitmapImageBuilder(upright).build())
                var best = 0f
                for (pts in result.faceLandmarks()) {
                    if (pts.isEmpty()) continue
                    val minX = pts.minOf { it.x() }; val maxX = pts.maxOf { it.x() }
                    val minY = pts.minOf { it.y() }; val maxY = pts.maxOf { it.y() }
                    val area = (maxX - minX) * (maxY - minY)
                    if (area > best) { best = area; face = Triple((minX + maxX) / 2f, (minY + maxY) / 2f, maxX - minX) }
                }
                upright.recycle()
            }
        } catch (_: Throwable) {
        } finally { try { landmarker?.close() } catch (_: Throwable) { } }
        return QinblyPhotoInfo(w, h, face != null, face?.first ?: 0.5f, face?.second ?: 0.38f, face?.third ?: 0f)
    } catch (_: Throwable) { return null }
}
