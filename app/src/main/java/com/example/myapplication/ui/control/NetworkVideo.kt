package com.example.myapplication.ui.control

import android.net.Uri
import android.util.Patterns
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
internal fun NetworkDialog(receiverNames: List<String>, initial: List<String>, dismiss: () -> Unit, save: (String,List<String>) -> Unit) {
    var address by remember { mutableStateOf(ReceiverLink.address) }
    var streams by remember { mutableStateOf(initial) }
    var separate by remember { mutableStateOf(initial.size > 1) }
    val active = if (separate) streams else streams.take(1)
    fun validUrl(stream: String): Boolean {
        val uri = Uri.parse(stream)
        return (stream.isEmpty() || (uri.scheme == "rtsp" && !uri.host.isNullOrBlank() &&
            uri.userInfo == null && uri.query == null && uri.fragment == null && stream.none { it.isWhitespace() }))
    }
    val valid = Patterns.IP_ADDRESS.matcher(address).matches() && ':' !in address &&
        active.all(::validUrl) && (!separate || active.count { it.isNotEmpty() } >= 2)
    AlertDialog(onDismissRequest = dismiss, title = { Text("Сеть и видео") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Row {
                TextButton(onClick = { address = "192.168.50.2" }) { Text("S3 Ethernet") }
                TextButton(onClick = { address = "192.168.4.1" }) { Text("S3 Mini Wi-Fi") }
            }
            OutlinedTextField(address, { address = it.trim() }, singleLine = true, label = { Text("IPv4 платы ESP32") })
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = separate, onCheckedChange = {
                    if (it && streams.size == 1) streams = streams + listOf("", "")
                    separate = it
                })
                Text("Отдельный поток на каждый VRX")
            }
            active.forEachIndexed { index, current ->
                OutlinedTextField(current, { value ->
                    streams = streams.toMutableList().also { it[index] = value.trim() }
                }, singleLine = true, label = { Text(if (separate) "RTSP ${receiverNames[index]}" else "RTSP H.264") })
            }
            Text("Без логина, пароля и параметров. Для отдельных потоков заполните хотя бы два адреса.")
        }
    }, confirmButton = {
        TextButton(enabled = valid, onClick = { save(address,active) }) { Text("Применить") }
    }, dismissButton = { TextButton(onClick = dismiss) { Text("Отмена") } })
}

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
