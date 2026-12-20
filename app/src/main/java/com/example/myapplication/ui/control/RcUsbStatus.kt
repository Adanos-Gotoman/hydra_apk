package com.example.myapplication.ui.control

import android.app.PendingIntent
import android.content.*
import android.hardware.usb.*
import android.os.SystemClock
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.*

@Composable
internal fun RcUsbStatus(monitor: InputMonitor) {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    var run by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("RM510B • без App Key") }
    TextButton(onClick = { run = !run }) { Text(if (run) "Стоп" else "Старт") }
    Text(status, color = Color.White, fontSize = 12.sp)
    LaunchedEffect(run, owner) {
        if (!run) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            try {
                status = "Поиск USB DJI…"
                readUsb(context, monitor) { status = it }
                run = false
            } catch (e: CancellationException) {
                status = "Остановлено"
                throw e
            } catch (e: Exception) {
                status = "USB • ${e.javaClass.simpleName}"
                run = false
            } finally {
                monitor.release()
                monitor.device = ""
            }
        }
    }
}

private data class Port(val device: UsbDevice, val usb: UsbInterface, val input: UsbEndpoint)

private fun findPort(device: UsbDevice): Port? {
    for (i in 0 until device.interfaceCount) {
        val usb = device.getInterface(i)
        if (usb.id != 7) continue
        for (j in 0 until usb.endpointCount) {
            val ep = usb.getEndpoint(j)
            if (ep.direction == UsbConstants.USB_DIR_IN && ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK)
                return Port(device, usb, ep)
        }
    }
    return null
}

private suspend fun permit(context: Context, manager: UsbManager, device: UsbDevice): Boolean {
    if (manager.hasPermission(device)) return true
    val action = "${context.packageName}.USB_RC_${SystemClock.elapsedRealtimeNanos()}"
    val answer = CompletableDeferred<Unit>()
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            if (intent.action == action) answer.complete(Unit)
        }
    }
    val intent = PendingIntent.getBroadcast(context, 0, Intent(action).setPackage(context.packageName),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT)
    ContextCompat.registerReceiver(context, receiver, IntentFilter(action), ContextCompat.RECEIVER_NOT_EXPORTED)
    try {
        manager.requestPermission(device, intent)
        withTimeoutOrNull(45000L) { answer.await() }
        return manager.hasPermission(device)
    } finally {
        context.unregisterReceiver(receiver)
        intent.cancel()
    }
}

private suspend fun readUsb(context: Context, monitor: InputMonitor, status: (String) -> Unit) {
    val manager = context.getSystemService(UsbManager::class.java) ?: return status("USB Host недоступен")
    val devices = manager.deviceList.values.filter { it.vendorId == 0x2ca3 }
    if (devices.isEmpty()) return status("Android не показывает USB DJI")
    val ports = devices.mapNotNull(::findPort)
    if (ports.isEmpty()) return status("DJI есть • нет USB 7 IN")
    if (ports.size > 1) return status("Отключите внешние USB DJI")
    val port = ports.single()
    status("Запрос доступа USB…")
    if (!permit(context, manager, port.device)) return status("Нет разрешения USB")
    status("Открытие USB 7…")
    withContext(Dispatchers.IO) {
        val connection = manager.openDevice(port.device)
            ?: return@withContext withContext(Dispatchers.Main) { status("USB не открылся") }
        try {
            // Never displace a system driver or write to the controller.
            if (!connection.claimInterface(port.usb, false))
                return@withContext withContext(Dispatchers.Main) { status("USB 7 занят или недоступен") }
            try {
                val data = ByteArray(16384)
                var decoder = RcDecoder()
                val batch = mutableListOf<RcFrame>()
                var bytes = 0L
                var lastFrame = 0L
                var report = 0L
                while (isActive) {
                    val n = connection.bulkTransfer(port.input, data, data.size, 150)
                    val now = SystemClock.elapsedRealtime()
                    if (n > 0) {
                        bytes += n
                        decoder.feed(data, n) { batch.add(it) }
                    } else delay(15)
                    if (batch.isNotEmpty()) {
                        lastFrame = now
                        withContext(Dispatchers.Main) {
                            for (frame in batch) frame.show(monitor, SystemClock.uptimeMillis())
                        }
                        batch.clear()
                    }
                    if (now >= report) {
                        report = now + 500
                        if (manager.deviceList[port.device.deviceName]?.deviceId != port.device.deviceId) {
                            withContext(Dispatchers.Main) { status("USB отключён") }
                            break
                        }
                        val live = lastFrame != 0L && now - lastFrame < 1000
                        if (!live && lastFrame != 0L) {
                            decoder = RcDecoder()
                            lastFrame = 0L
                        }
                        withContext(Dispatchers.Main) {
                            if (!live) {
                                monitor.release()
                                monitor.device = "Ожидание данных пульта"
                            }
                            status(when {
                                live -> "USB 7 • кадры RC • $bytes Б"
                                bytes > 0 -> "$bytes Б • нет кадров RC"
                                else -> "USB 7 • нет данных"
                            })
                        }
                    }
                }
            } finally {
                connection.releaseInterface(port.usb)
            }
        } finally {
            connection.close()
        }
    }
}
