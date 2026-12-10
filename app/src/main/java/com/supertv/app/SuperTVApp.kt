package com.supertv.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.supertv.app.data.ChannelRepository
import com.supertv.app.data.EpgRepository
import com.supertv.app.data.HealthChecker
import com.supertv.app.data.LibraryRepository
import com.supertv.app.data.Prefs
import com.supertv.app.data.RadioRepository
import com.supertv.app.data.Updater
import com.supertv.app.player.PlayerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** Punto único de acceso a los servicios de la app. */
object App {
    lateinit var app: SuperTVApp
    /** Un error en una tarea de fondo se registra y se ignora: nunca cierra la app. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main + kotlinx.coroutines.CoroutineExceptionHandler { _, e ->
        android.util.Log.w("superTV", "Error en segundo plano", e)
    })
    const val UA = "Mozilla/5.0 (Linux; Android 13; H96 Max) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36"

    val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val req = chain.request()
                if (req.header("User-Agent") == null) chain.proceed(req.newBuilder().header("User-Agent", UA).build())
                else chain.proceed(req)
            }
            .build()
    }

    lateinit var prefs: Prefs
    lateinit var channels: ChannelRepository
    lateinit var epg: EpgRepository
    lateinit var radio: RadioRepository
    lateinit var library: LibraryRepository
    lateinit var health: HealthChecker
    lateinit var player: PlayerManager
    lateinit var updater: Updater
}

class SuperTVApp : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        App.app = this
        App.prefs = Prefs(this)
        App.channels = ChannelRepository(this)
        App.epg = EpgRepository(this)
        App.radio = RadioRepository(this)
        App.library = LibraryRepository(this)
        App.health = HealthChecker(this)
        App.player = PlayerManager(this)
        App.updater = Updater(this)
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient { App.http }
        .components { add(VideoFrameDecoder.Factory()) }
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.15).build() }
        .diskCache { DiskCache.Builder().directory(cacheDir.resolve("img")).maxSizeBytes(150L * 1024 * 1024).build() }
        .crossfade(180)
        .respectCacheHeaders(false)
        .build()
}
