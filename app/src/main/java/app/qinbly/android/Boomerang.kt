package app.qinbly.android

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File
import java.io.FileOutputStream

/**
 * Boomerang: pega ~18 quadros do clipe curto gravado, monta ida e volta (1 → 18 → 1) repetido 3 vezes a 15 quadros por segundo
 * e exporta um vídeo mudo em H.264. O resultado volta em [onResult] na thread principal (arquivo novo, ou null com a mensagem de erro).
 */
internal fun qinblyBuildBoomerang(context: Context, clip: Uri, onResult: (Uri?, String) -> Unit) {
    val main = Handler(Looper.getMainLooper())
    Thread {
        val frames = ArrayList<File>()
        try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, clip)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val count = 18
            val stamp = System.currentTimeMillis()
            for (i in 0 until count) {
                val timeUs = ((durationMs - 40L).coerceAtLeast(0L) * 1000L * i) / (count - 1)
                val raw = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST) ?: continue
                val longest = maxOf(raw.width, raw.height).toFloat()
                val k = if (longest > 1280f) 1280f / longest else 1f
                val w = ((raw.width * k).toInt() / 2 * 2).coerceAtLeast(2)
                val h = ((raw.height * k).toInt() / 2 * 2).coerceAtLeast(2)
                val bmp = if (w == raw.width && h == raw.height) raw else Bitmap.createScaledBitmap(raw, w, h, true)
                val f = File(context.cacheDir, "qinbly-boom-$stamp-$i.jpg")
                FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                if (bmp !== raw) bmp.recycle()
                raw.recycle()
                frames.add(f)
            }
            retriever.release()
        } catch (_: Throwable) { }
        if (frames.size < 4) {
            frames.forEach { it.delete() }
            main.post { onResult(null, "Não foi possível montar o boomerang. Tente de novo.") }
            return@Thread
        }
        main.post {
            try {
                val pingPong = frames + frames.reversed().drop(1).dropLast(1)
                val all = pingPong + pingPong + pingPong
                val perFrameUs = 1_000_000L / 15
                val sequence = EditedMediaItemSequence.Builder()
                all.forEach { f ->
                    sequence.addItem(
                        EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(f))).setDurationUs(perFrameUs).setFrameRate(15).build()
                    )
                }
                val out = File(context.cacheDir, "qinbly-boomerang-${System.currentTimeMillis()}.mp4")
                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            frames.forEach { it.delete() }
                            onResult(Uri.fromFile(out), "")
                        }
                        override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                            frames.forEach { it.delete() }
                            onResult(null, "Não foi possível montar o boomerang: " + (exportException.message ?: "erro ao exportar"))
                        }
                    })
                    .build()
                transformer.start(Composition.Builder(sequence.build()).build(), out.absolutePath)
            } catch (e: Throwable) {
                frames.forEach { it.delete() }
                onResult(null, "Não foi possível montar o boomerang: " + (e.localizedMessage ?: "tente novamente"))
            }
        }
    }.start()
}
