package com.supertv.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import com.supertv.app.ui.Nav
import com.supertv.app.ui.Overlay
import com.supertv.app.ui.Root
import com.supertv.app.ui.components.Toast
import com.supertv.app.ui.theme.SuperTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_MEDIA_MOUNTED -> {
                    Toast.show("Disco conectado: organizando tu contenido…")
                    App.scope.launch { delay(5000); App.library.scan() }
                }
                Intent.ACTION_MEDIA_EJECT, Intent.ACTION_MEDIA_UNMOUNTED -> App.scope.launch { delay(1500); App.library.scan() }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { SuperTheme { Root(finish = { finish() }) } }
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED); addAction(Intent.ACTION_MEDIA_UNMOUNTED); addAction(Intent.ACTION_MEDIA_EJECT)
            addDataScheme("file")
        }
        ContextCompat.registerReceiver(this, usbReceiver, f, ContextCompat.RECEIVER_EXPORTED)
    }

    override fun onStop() {
        super.onStop()
        App.player.pauseVideo()
        // Al salir de superTV se vuelve a bloquear el contenido protegido.
        if (com.supertv.app.ui.components.Parental.unlocked) {
            com.supertv.app.ui.components.Parental.unlocked = false
            if (Nav.top is Overlay.Live && App.player.channel?.let { App.prefs.isLocked(it.category, false) } == true) { App.player.stopVideo(); Nav.pop() }
        }
    }

    override fun onStart() {
        super.onStart()
        val wasBackground = App.player.inBackground
        App.player.inBackground = false
        if (wasBackground) App.scope.launch { App.library.scan() }
        when (Nav.top) {
            is Overlay.Live -> App.player.retry()
            is Overlay.Local -> App.player.video.play()
            else -> if (Nav.tab == com.supertv.app.ui.Tab.LIVE && App.player.channel != null) App.player.retry()
        }
    }

    override fun onDestroy() {
        try { unregisterReceiver(usbReceiver) } catch (_: Exception) { }
        super.onDestroy()
    }
}
