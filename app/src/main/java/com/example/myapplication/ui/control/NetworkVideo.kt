package com.example.myapplication.ui.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

@Composable
internal fun NetworkVideo(url: String) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var attempt by remember(url) { mutableStateOf(0) }
    var error by remember(url, attempt) { mutableStateOf(false) }
    val player = remember(url, attempt, owner) { ExoPlayer.Builder(context).build() }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(e: PlaybackException) { error = true }
        }
        player.addListener(listener)
        player.volume = 0f
        player.setMediaItem(MediaItem.fromUri(url))
        val observer = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> {
                    error = false
                    player.prepare()
                    player.play()
                }
                Lifecycle.Event.ON_STOP -> player.stop()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            player.removeListener(listener)
            player.release()
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AndroidView(factory = { PlayerView(it).apply { useController = false } },
            modifier = Modifier.fillMaxSize(), update = { it.player = player })
        if (error) TextButton(
            modifier = Modifier.background(Color.Black.copy(alpha = 0.8f)).padding(4.dp),
            onClick = { attempt++ }
        ) { Text("Нет видео • повторить", color = Color.White) }
    }
}
