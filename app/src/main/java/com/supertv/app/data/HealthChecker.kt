package com.supertv.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.supertv.app.App
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** Comprueba en segundo plano qué canales responden, para ocultar los caídos (idea de los usuarios de TiviMate). */
class HealthChecker(ctx: Context) {
    var running by mutableStateOf(false); private set
    var progress by mutableStateOf(0 to 0); private set

    private val client: OkHttpClient by lazy {
        App.http.newBuilder().connectTimeout(6, TimeUnit.SECONDS).readTimeout(7, TimeUnit.SECONDS).callTimeout(10, TimeUnit.SECONDS).build()
    }

    suspend fun checkAll(channels: List<Channel>) = coroutineScope {
        if (running) return@coroutineScope
        running = true
        val done = AtomicInteger(0)
        progress = 0 to channels.size
        val sem = Semaphore(16)
        val results = channels.map { c ->
            async(Dispatchers.IO) {
                sem.withPermit {
                    val ok = c.streams.take(3).any { alive(it) }
                    val n = done.incrementAndGet()
                    if (n % 10 == 0) withContext(Dispatchers.Main) { progress = n to channels.size }
                    c.id to !ok
                }
            }
        }.awaitAll().toMap()
        withContext(Dispatchers.Main) {
            App.prefs.setDead(results, replace = true)
            App.prefs.lastHealthCheck = System.currentTimeMillis()
            progress = channels.size to channels.size
            running = false
        }
    }

    private fun alive(s: StreamRef): Boolean = try {
        val b = Request.Builder().url(s.url)
        s.userAgent?.let { b.header("User-Agent", it) }
        s.referer?.let { b.header("Referer", it) }
        b.header("Range", "bytes=0-4095")
        client.newCall(b.build()).execute().use { r ->
            if (!r.isSuccessful) return false
            val bytes = r.body?.source()?.let { src -> src.request(64); src.buffer.size } ?: 0
            bytes > 0
        }
    } catch (e: Exception) { false }
}
