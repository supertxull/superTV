package com.supertv.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.supertv.app.App
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import kotlin.concurrent.thread

/**
 * "Editar desde el móvil": una pequeña página web, solo dentro de tu wifi y protegida con un código,
 * para pegar las listas con el teclado del móvil o del ordenador. Se apaga sola a los 15 minutos.
 */
object RemoteEdit {
    const val PORT = 8686
    var running by mutableStateOf(false); private set
    var address by mutableStateOf(""); private set
    var code by mutableStateOf(""); private set
    private var server: ServerSocket? = null
    private var stopAt = 0L

    fun start(ctx: Context) {
        if (running) { stopAt = System.currentTimeMillis() + 15 * 60_000L; return }
        val ip = localIp() ?: run { address = ""; return }
        code = (1000..9999).random().toString()
        address = "http://$ip:$PORT"
        stopAt = System.currentTimeMillis() + 15 * 60_000L
        try {
            val s = ServerSocket(PORT)
            server = s
            running = true
            thread(name = "supertv-web", isDaemon = true) {
                while (running && !s.isClosed) {
                    try {
                        val c = s.accept()
                        // Cualquier error de una conexión (el móvil cierra, tiempo agotado…) se ignora: nunca cierra la app.
                        thread(isDaemon = true) { try { handle(ctx.applicationContext, c) } catch (_: Throwable) { } }
                    } catch (_: Exception) { }
                    if (System.currentTimeMillis() > stopAt) stop()
                }
            }
            thread(isDaemon = true) {
                while (running) { Thread.sleep(10_000); if (System.currentTimeMillis() > stopAt) stop() }
            }
        } catch (e: Exception) { running = false; address = "" }
    }

    fun stop() {
        running = false
        try { server?.close() } catch (_: Exception) { }
        server = null
    }

    private fun localIp(): String? = try {
        NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }?.hostAddress
    } catch (e: Exception) { null }

    private fun handle(ctx: Context, sock: Socket) {
        sock.use { s ->
            s.soTimeout = 15_000
            val input = BufferedInputStream(s.getInputStream())
            val headerBytes = ByteArrayOutputStream()
            var last4 = 0
            while (true) {
                val b = input.read()
                if (b < 0) break
                headerBytes.write(b)
                last4 = (last4 shl 8) or b
                if (last4 == 0x0D0A0D0A || headerBytes.size() > 16_384) break
            }
            val head = headerBytes.toString("UTF-8")
            val requestLine = head.lineSequence().firstOrNull() ?: return
            val parts = requestLine.split(' ')
            val method = parts.getOrNull(0) ?: "GET"
            val path = parts.getOrNull(1) ?: "/"
            val len = Regex("(?i)content-length:\\s*(\\d+)").find(head)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val body = if (len > 0) {
                val buf = ByteArray(minOf(len, 20_000_000)); var read = 0
                while (read < buf.size) { val n = input.read(buf, read, buf.size - read); if (n < 0) break; read += n }
                String(buf, 0, read, Charsets.UTF_8)
            } else ""
            val query = parse(path.substringAfter('?', ""))
            val form = parse(body)
            val k = form["k"] ?: query["k"]
            val html = when {
                k != code -> page("Introduce el código que ves en la tele", """
                    <form method="get" action="/"><input name="k" inputmode="numeric" placeholder="Código de 4 cifras" autofocus>
                    <button>Entrar</button></form>""", false)
                method == "POST" -> {
                    val lists = form["lists"].orEmpty()
                    val m3u = form["m3u"].orEmpty()
                    var n = ImportResult(0, 0)
                    try {
                        // Los cambios de preferencias se hacen en el hilo principal (son estado de la interfaz).
                        n = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.Main) {
                            val replaced = ListsIO.importText(ctx, lists, replace = true)
                            val added = if (m3u.contains("#EXTINF")) ListsIO.importText(ctx, m3u) else 0
                            ImportResult(replaced, added)
                        }
                    } catch (_: Exception) { }
                    App.scope.launch { App.channels.load(true) }
                    stopAt = System.currentTimeMillis() + 15 * 60_000L
                    page("Guardado ✓", "<p>${n.lists} listas guardadas${if (n.files > 0) " y ${n.files} archivo de canales importado" else ""}. La tele las está cargando ahora.</p><p><a href=\"/?k=$code\">Volver</a></p>", true)
                }
                else -> {
                    val current = App.prefs.customLists.filter { !it.startsWith("file:") }.joinToString("\n")
                    val files = App.prefs.customLists.count { it.startsWith("file:") }
                    page("Mis listas de superTV", """
                        <form method="post" action="/"><input type="hidden" name="k" value="$code">
                        <label>Direcciones de tus listas (una por línea)</label>
                        <textarea name="lists" rows="8" placeholder="http://...">${esc(current)}</textarea>
                        ${if (files > 0) "<p class=s>Además tienes $files lista(s) importada(s) como archivo; se conservan.</p>" else ""}
                        <label>…o pega aquí el contenido de un archivo M3U (opcional)</label>
                        <textarea name="m3u" rows="5" placeholder="#EXTM3U&#10;#EXTINF:-1,Mi canal&#10;http://..."></textarea>
                        <button>Guardar en la tele</button></form>
                        <p class=s>Esta página solo funciona dentro de tu wifi y se apaga sola a los 15 minutos.</p>""", true)
                }
            }
            val bytes = html.toByteArray(Charsets.UTF_8)
            val out = s.getOutputStream()
            out.write("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\nCache-Control: no-store\r\n\r\n".toByteArray())
            out.write(bytes); out.flush()
        }
    }

    private class ImportResult(val lists: Int, val files: Int)

    private fun dec(s: String): String = try { URLDecoder.decode(s, "UTF-8") } catch (e: Exception) { s }

    private fun parse(q: String): Map<String, String> = q.split('&').filter { it.contains('=') }
        .associate { dec(it.substringBefore('=')) to dec(it.substringAfter('=')) }
        .filterKeys { it.isNotEmpty() }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun page(title: String, content: String, @Suppress("UNUSED_PARAMETER") ok: Boolean) = """<!doctype html><html lang="es"><head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>superTV</title>
<style>body{margin:0;font-family:system-ui,sans-serif;background:#07090F;color:#F2F6FC;padding:22px}
h1{font-size:22px}h1 b{color:#3DDCFF}label{display:block;margin:16px 0 6px;color:#A9B3C4;font-size:14px}
textarea,input{width:100%;box-sizing:border-box;background:#121826;color:#F2F6FC;border:1px solid #2A3447;border-radius:12px;padding:12px;font-size:15px}
button{margin-top:16px;width:100%;padding:14px;border:0;border-radius:12px;background:#3DDCFF;color:#07090F;font-weight:700;font-size:16px}
a{color:#3DDCFF}.s{color:#6B7586;font-size:13px}</style></head>
<body><h1>super<b>TV</b> · $title</h1>$content</body></html>"""
}
