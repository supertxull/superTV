package com.supertv.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.supertv.app.ui.theme.C
import com.supertv.app.ui.theme.T
import kotlinx.coroutines.delay

/** Reloj global para EPG y barras de progreso. */
object Ticker {
    var now by mutableLongStateOf(System.currentTimeMillis())
}

object Toast {
    var message by mutableStateOf<String?>(null)
    var stamp by mutableLongStateOf(0L)
    fun show(m: String) { message = m; stamp = System.currentTimeMillis() }
}

@Composable
fun ToastHost(modifier: Modifier = Modifier) {
    val msg = Toast.message
    LaunchedEffect(Toast.stamp) { if (msg != null) { delay(2800); Toast.message = null } }
    Box(modifier) {
        AnimatedVisibility(msg != null, enter = fadeIn() + slideInVertically { -it }, exit = fadeOut() + slideOutVertically { -it }, modifier = Modifier.align(Alignment.TopCenter)) {
            Box(Modifier.padding(top = 18.dp).clip(RoundedCornerShape(24.dp)).background(C.raised).padding(horizontal = 20.dp, vertical = 10.dp)) {
                Text(msg ?: "", style = T.title)
            }
        }
    }
}
