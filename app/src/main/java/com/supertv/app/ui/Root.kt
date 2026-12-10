package com.supertv.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supertv.app.App
import com.supertv.app.ui.components.EqBars
import com.supertv.app.ui.components.Logo
import com.supertv.app.ui.components.Ticker
import com.supertv.app.ui.components.Toast
import com.supertv.app.ui.components.ToastHost
import com.supertv.app.ui.components.TvCard
import com.supertv.app.ui.screens.AlbumDetailScreen
import com.supertv.app.ui.screens.HomeScreen
import com.supertv.app.ui.screens.LibraryScreen
import com.supertv.app.ui.screens.LivePlayerScreen
import com.supertv.app.ui.screens.LiveScreen
import com.supertv.app.ui.screens.LocalPlayerScreen
import com.supertv.app.ui.screens.MusicScreen
import com.supertv.app.ui.screens.NowPlayingScreen
import com.supertv.app.ui.screens.PhotoViewerScreen
import com.supertv.app.ui.screens.PlatformsScreen
import com.supertv.app.ui.screens.RadioScreen
import com.supertv.app.ui.screens.SearchScreen
import com.supertv.app.ui.screens.SettingsScreen
import com.supertv.app.ui.screens.ShowDetailScreen
import com.supertv.app.ui.theme.C
import com.supertv.app.ui.theme.Display
import com.supertv.app.ui.theme.Inter
import com.supertv.app.ui.theme.T
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val tabFocus = Tab.entries.associateWith { FocusRequester() }

fun focusTab(tab: Tab = Nav.tab) { try { tabFocus[tab]?.requestFocus() } catch (_: Exception) { } }

@Composable
fun Root(finish: () -> Unit) {
    var lastBack by remember { androidx.compose.runtime.mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        // Arranque: listas (primero caché, luego red), radio, guía, comprobación de canales y actualizaciones.
        // "Abrir el último canal": en cuanto están los canales guardados (sin esperar a internet), y respetando el PIN.
        if (App.prefs.startLast) App.prefs.lastChannel?.let { id ->
            App.scope.launch {
                kotlinx.coroutines.withTimeoutOrNull(25_000) {
                    androidx.compose.runtime.snapshotFlow { App.channels.visible().isNotEmpty() }.first { it }
                }
                App.channels.visible().firstOrNull { it.id == id }?.let { c -> if (Nav.top == null) Nav.openChannelInCategory(c) }
            }
        }
        App.scope.launch {
            App.channels.load()
            launch { App.radio.load() }
            launch { App.epg.load(App.channels.epgUrls, App.channels.channels) }
            if (System.currentTimeMillis() - App.prefs.lastHealthCheck > 48 * 3600_000L) {
                // Espera unos minutos para no cargar la red justo al encender.
                delay(180_000); App.health.checkAll(App.channels.channels)
            }
        }
        App.scope.launch { App.library.scan() }
        App.scope.launch {
            if (System.currentTimeMillis() - App.prefs.lastUpdateCheck > 20 * 3600_000L && App.updater.check())
                Toast.show("Hay una nueva versión de superTV en Ajustes")
        }
        while (true) { Ticker.now = System.currentTimeMillis(); delay(20_000) }
    }

    val top = Nav.top
    // La imagen solo se reproduce cuando hay una pantalla de vídeo a la vista.
    LaunchedEffect(top, Nav.tab) {
        if (top !is Overlay.Live && top !is Overlay.Local && Nav.tab != Tab.LIVE) App.player.stopVideo()
    }
    LaunchedEffect(Nav.returnFocus) {
        if (Nav.returnFocus > 0 && Nav.top == null && com.supertv.app.ui.components.Parental.request == null) {
            delay(150)
            if (Nav.tab != Tab.LIVE) { Nav.liveHandledReturn = Nav.returnFocus; focusTab() }
        }
    }
    LaunchedEffect(Unit) { delay(300); focusTab() }

    BackHandler {
        if (Nav.pop()) return@BackHandler
        when {
            Nav.tab != Tab.HOME -> { Nav.tab = Tab.HOME; focusTab(Tab.HOME) }
            App.prefs.asHome -> focusTab()
            System.currentTimeMillis() - lastBack < 2500 -> finish()
            else -> { lastBack = System.currentTimeMillis(); Toast.show("Pulsa ATRÁS otra vez para salir") }
        }
    }

    Box(Modifier.fillMaxSize().background(C.bg).background(C.backdrop)) {
        if (top == null) {
            Column(Modifier.fillMaxSize()) {
                TopBar()
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(Nav.tab, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "tab") { t ->
                        when (t) {
                            Tab.HOME -> HomeScreen()
                            Tab.LIVE -> LiveScreen()
                            Tab.PLATFORMS -> PlatformsScreen()
                            Tab.MUSIC -> MusicScreen()
                            Tab.RADIO -> RadioScreen()
                            Tab.LIBRARY -> LibraryScreen()
                            Tab.SEARCH -> SearchScreen()
                            Tab.SETTINGS -> SettingsScreen()
                        }
                    }
                }
                if (App.player.audioActive) NowPlayingBar()
            }
        } else {
            when (top) {
                is Overlay.Live -> LivePlayerScreen(top)
                is Overlay.Local -> LocalPlayerScreen(top)
                is Overlay.Photos -> PhotoViewerScreen(top)
                is Overlay.ShowDetail -> ShowDetailScreen(top)
                is Overlay.AlbumDetail -> AlbumDetailScreen(top)
                Overlay.NowPlaying -> NowPlayingScreen()
            }
        }
        com.supertv.app.ui.components.PinDialog()
        ToastHost(Modifier.fillMaxWidth())
    }
}

@Composable
private fun TopBar() {
    Row(
        Modifier.fillMaxWidth().padding(start = 36.dp, end = 36.dp, top = 18.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, color = C.text)) { append("super") }
                withStyle(SpanStyle(fontFamily = Display, fontWeight = FontWeight.ExtraBold, color = C.accent)) { append("TV") }
            },
            fontSize = 24.sp,
        )
        Spacer(Modifier.width(26.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            Tab.entries.forEach { t ->
                val selected = Nav.tab == t
                val compact = t == Tab.SEARCH || t == Tab.SETTINGS
                TvCard(
                    onClick = { Nav.tab = t },
                    focusRequester = tabFocus[t],
                    shape = RoundedCornerShape(20.dp), focusScale = 1.04f, glow = false,
                    bg = if (selected) C.raised else C.bg.copy(alpha = 0f), focusedBg = C.text,
                    modifier = Modifier.height(38.dp),
                ) { f ->
                    Row(Modifier.fillMaxHeight().padding(horizontal = if (compact) 11.dp else 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(t.icon, t.label, tint = if (f) C.bg else if (selected) C.accent else C.muted, modifier = Modifier.size(18.dp))
                        if (!compact) {
                            Spacer(Modifier.width(7.dp))
                            Text(t.label, style = T.title.copy(fontSize = 13.sp, color = if (f) C.bg else if (selected) C.text else C.muted), maxLines = 1)
                        }
                        if (t == Tab.SETTINGS && App.updater.available != null) {
                            Spacer(Modifier.width(4.dp)); Box(Modifier.size(7.dp).clip(CircleShape).background(C.live))
                        }
                    }
                }
            }
        }
        Clock()
    }
}

@Composable
private fun Clock() {
    val now = Date(Ticker.now)
    Column(horizontalAlignment = Alignment.End) {
        Text(SimpleDateFormat("HH:mm", Locale("es", "ES")).format(now), style = T.h2.copy(fontFamily = Display, fontSize = 22.sp))
        Text(SimpleDateFormat("EEEE d MMM", Locale("es", "ES")).format(now), style = T.small.copy(fontSize = 11.sp, color = C.dim))
    }
}

@Composable
private fun NowPlayingBar() {
    val pm = App.player
    val r = pm.radio
    val song = pm.currentSong
    val title = r?.name ?: song?.title ?: ""
    val sub = if (r != null) (pm.radioTitle ?: "Radio en directo") else listOfNotNull(song?.artist, song?.album).joinToString(" · ")
    Row(
        Modifier.fillMaxWidth().background(C.panel).padding(horizontal = 36.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(C.raised), contentAlignment = Alignment.Center) {
            if (r != null) Logo(r.logo, r.name, Modifier.fillMaxSize().padding(4.dp), textSize = 12)
            else coil.compose.AsyncImage(song?.art, null, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(14.dp))
        EqBars(pm.audioPlaying)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = T.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, style = T.small, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TvCard(onClick = { Nav.push(Overlay.NowPlaying) }, shape = RoundedCornerShape(20.dp), modifier = Modifier.height(38.dp), glow = false, focusedBg = C.accent) { f ->
            Text("Abrir", style = T.title.copy(color = if (f) C.bg else C.text), modifier = Modifier.padding(horizontal = 16.dp).align(Alignment.Center))
        }
        Spacer(Modifier.width(8.dp))
        TvCard(onClick = { pm.toggleAudio() }, shape = CircleShape, modifier = Modifier.size(38.dp), glow = false, focusedBg = C.accent) { f ->
            Icon(if (pm.audioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Pausa", tint = if (f) C.bg else C.text, modifier = Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.width(8.dp))
        TvCard(onClick = { pm.stopAudio() }, shape = CircleShape, modifier = Modifier.size(38.dp), glow = false, focusedBg = C.live) { f ->
            Icon(Icons.Rounded.Stop, "Parar", tint = if (f) C.bg else C.text, modifier = Modifier.align(Alignment.Center))
        }
    }
}
