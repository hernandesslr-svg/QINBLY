package app.qinbly.android

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import java.io.File
import java.util.concurrent.Executors

/**
 * Cache de vídeos em disco (512 MB, os menos usados saem primeiro) usado por todos os players do app:
 * um vídeo já visto toca na hora, sem baixar de novo, e o próximo da fila é adiantado em segundo plano.
 * Não muda nada visual; só a velocidade.
 */
@androidx.annotation.OptIn(UnstableApi::class)
internal object QinblyVideoCache {
    private const val MAX_BYTES = 512L * 1024 * 1024
    private const val PREFETCH_BYTES = 2_500_000L
    private var cache: SimpleCache? = null
    private val prefetching = java.util.Collections.synchronizedSet(HashSet<String>())
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "qinbly-video-prefetch").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } }

    @Synchronized
    private fun cache(context: Context): SimpleCache {
        cache?.let { return it }
        val dir = File(context.applicationContext.cacheDir, "qinbly_videos")
        val made = SimpleCache(dir, LeastRecentlyUsedCacheEvictor(MAX_BYTES), StandaloneDatabaseProvider(context.applicationContext))
        cache = made
        return made
    }

    private fun dataSourceFactory(context: Context): CacheDataSource.Factory {
        val app = context.applicationContext
        return CacheDataSource.Factory()
            .setCache(cache(app))
            .setUpstreamDataSourceFactory(DefaultDataSource.Factory(app, DefaultHttpDataSource.Factory().setConnectTimeoutMs(8000).setReadTimeoutMs(8000)))
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    /** Player padrão do app: lê do cache em disco e começa a tocar com menos buffer (arranque mais rápido). */
    fun newPlayer(context: Context): ExoPlayer {
        val load = DefaultLoadControl.Builder()
            .setBufferDurationsMs(5_000, 25_000, 500, 1_500)
            .build()
        return ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory(context)))
            .setLoadControl(load)
            .build()
    }

    /** Baixa só o começo do vídeo em segundo plano, para ele abrir sem espera quando a pessoa chegar nele. */
    fun prefetch(context: Context, url: String) {
        if (!url.startsWith("http") || !prefetching.add(url)) return
        val app = context.applicationContext
        worker.execute {
            try {
                val source = dataSourceFactory(app).createDataSource()
                CacheWriter(source, DataSpec.Builder().setUri(url).setLength(PREFETCH_BYTES).build(), null, null).cache()
            } catch (_: Exception) {
            } finally {
                prefetching.remove(url)
            }
        }
    }
}
