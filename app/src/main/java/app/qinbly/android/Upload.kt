package app.qinbly.android

import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.videoFrameMillis

/**
 * Envio em segundo plano: ao tocar em Publicar a tela fecha na hora e a publicação sobe sozinha.
 * O Início mostra uma barrinha com a miniatura e o carregamento; quando termina, a publicação aparece no feed.
 */
internal object QinblyPublishQueue {
    class Job(
        val id: Int, val label: String, val thumb: Uri?, val isVideo: Boolean,
        val doneMessage: String, val onNotice: (String) -> Unit, val work: () -> Unit
    ) {
        var progress by mutableFloatStateOf(0f)
        var error by mutableStateOf("")
        var done by mutableStateOf(false)
    }

    val jobs = mutableStateListOf<Job>()
    /** Sobe a cada publicação concluída: o Início usa isto para buscar o feed de novo. */
    var doneTick by mutableIntStateOf(0)
    private var seq = 0
    private val main = Handler(Looper.getMainLooper())

    fun start(label: String, thumb: Uri?, isVideo: Boolean, doneMessage: String, onNotice: (String) -> Unit, work: () -> Unit) {
        val job = Job(++seq, label, thumb, isVideo, doneMessage, onNotice, work)
        jobs.add(job)
        run(job)
    }

    private fun run(job: Job) {
        job.error = ""
        job.progress = 0f
        Thread {
            try {
                job.work()
                main.post {
                    job.done = true
                    job.progress = 1f
                    job.onNotice(job.doneMessage)
                    doneTick++
                    main.postDelayed({ jobs.remove(job) }, 900L)
                }
            } catch (e: Exception) {
                main.post { job.error = e.message?.takeIf { it.isNotBlank() } ?: "Verifique a conexão e tente de novo." }
            }
        }.start()
    }

    fun retry(job: Job) = run(job)
    fun dismiss(job: Job) { jobs.remove(job) }
}

/** Barrinha(s) no topo do Início: miniatura pequena + carregando. */
@Composable
internal fun QinblyPublishBar(modifier: Modifier = Modifier) {
    val jobs = QinblyPublishQueue.jobs
    if (jobs.isEmpty()) return
    Column(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        jobs.toList().forEach { job -> key(job.id) { QinblyPublishRow(job) } }
    }
}

@Composable
private fun QinblyPublishRow(job: QinblyPublishQueue.Job) {
    val context = LocalContext.current
    // Relógio feito à mão: com "animações desligadas" no celular o animateTo terminaria na hora.
    LaunchedEffect(job.id, job.error) {
        if (job.error.isNotBlank()) return@LaunchedEffect
        val start = SystemClock.elapsedRealtime()
        while (!job.done && job.error.isBlank()) {
            val t = (SystemClock.elapsedRealtime() - start) / 1000f
            job.progress = 0.92f * (1f - Math.exp((-t / 8f).toDouble()).toFloat())
            kotlinx.coroutines.delay(60)
        }
    }
    val failed = job.error.isNotBlank()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(QiblyTheme.card)
            .border(1.dp, QiblyTheme.border, RoundedCornerShape(14.dp)).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(QiblyTheme.soft), contentAlignment = Alignment.Center) {
            val thumb = job.thumb
            if (thumb != null) {
                val request = remember(thumb) {
                    coil.request.ImageRequest.Builder(context).data(thumb).apply {
                        if (job.isVideo) { decoderFactory(coil.decode.VideoFrameDecoder.Factory()); videoFrameMillis(500) }
                    }.build()
                }
                AsyncImage(model = request, contentDescription = null, modifier = Modifier.size(40.dp), contentScale = ContentScale.Crop)
            } else Text("Aa", color = QiblyTheme.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(
                if (failed) "Não foi possível publicar" else if (job.done) "Publicado" else "Publicando ${job.label}…",
                color = QiblyTheme.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1
            )
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(QiblyTheme.text.copy(alpha = 0.12f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(if (failed) 1f else job.progress.coerceIn(0f, 1f)).background(if (failed) Color(0xFFE5484D) else QinblyBrand.ChatBlue))
            }
        }
        if (failed) {
            Text("Tentar de novo", color = QinblyBrand.ChatBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { QinblyPublishQueue.retry(job) }.padding(start = 10.dp, top = 6.dp, bottom = 6.dp))
            Text("Fechar", color = QiblyTheme.text.copy(alpha = 0.6f), fontSize = 13.sp,
                modifier = Modifier.clickable { QinblyPublishQueue.dismiss(job) }.padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 4.dp))
        }
    }
}
