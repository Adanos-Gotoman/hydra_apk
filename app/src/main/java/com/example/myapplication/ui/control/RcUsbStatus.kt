package com.example.myapplication.ui.control

import android.app.PendingIntent
import android.content.*
import android.hardware.usb.*
import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
    var details by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<UsbChoice?>(null) }
    TextButton(onClick = { run = !run }) { Text(if (run) "Стоп" else "Старт") }
    TextButton(onClick = { details = true }, enabled = !run) { Text("USB") }
    Text(status, color = Color.White, fontSize = 12.sp)
    if (details) UsbPicker(context, status, { details = false }) {
        selected = it
        details = false
        run = true
    }
    LaunchedEffect(run, owner) {
        if (!run) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            try {
                status = "Поиск USB DJI…"
                readUsb(context, monitor, selected, { details = true }) { status = it }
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

private fun Port.choice() = UsbChoice(device.deviceId, device.productId, usb.id, input.address)

private fun UsbInterface.endpoints() = List(endpointCount) { getEndpoint(it) }
private fun UsbDevice.interfaces() = List(interfaceCount) { getInterface(it) }
private fun UsbEndpoint.bulkIn() = direction == UsbConstants.USB_DIR_IN && type == UsbConstants.USB_ENDPOINT_XFER_BULK
private fun UsbDevice.ports() = interfaces().filter { it.alternateSetting == 0 }.flatMap { usb ->
    usb.endpoints().filter { it.bulkIn() }.map { Port(this, usb, it) }
}

private fun Int.hex(width: Int = 2) = toString(16).uppercase().padStart(width, '0')
private fun UsbManager.djiDevices() = deviceList.values.filter { it.vendorId == 0x2ca3 }.sortedBy { it.deviceId }

@Composable
private fun UsbPicker(context: Context, status: String, dismiss: () -> Unit, select: (UsbChoice?) -> Unit) {
    val manager = context.getSystemService(UsbManager::class.java)
    var refresh by remember { mutableIntStateOf(0) }
    val devices = remember(refresh) { manager?.djiDevices().orEmpty() }
    AlertDialog(onDismissRequest = dismiss, title = { Text("USB DJI • интерфейсы") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(status, color = Color(0xFFFFBD69), fontSize = 13.sp)
            if (devices.isEmpty()) Text("Устройства DJI не обнаружены")
            for (device in devices) {
                val access = if (manager?.hasPermission(device) == true) "разрешён" else "не выдан"
                Text("#${device.deviceId}  2CA3:${device.productId.hex(4)}  •  доступ $access", fontSize = 14.sp)
                if (device.interfaceCount == 0) Text("Android не показывает интерфейсы")
                for (usb in device.interfaces()) {
                    val endpoints = usb.endpoints().joinToString("  ") { ep ->
                        val type = when (ep.type) {
                            UsbConstants.USB_ENDPOINT_XFER_BULK -> "Bulk"
                            UsbConstants.USB_ENDPOINT_XFER_INT -> "Int"
                            UsbConstants.USB_ENDPOINT_XFER_ISOC -> "Iso"
                            else -> "Ctrl"
                        }
                        val dir = if (ep.direction == UsbConstants.USB_DIR_IN) "IN" else "OUT"
                        "$type $dir ${ep.address.hex()}"
                    }
                    Text("IF ${usb.id}.${usb.alternateSetting}  •  класс ${usb.interfaceClass.hex()}  •  ${endpoints.ifEmpty { "нет точек" }}",
                        fontSize = 12.sp)
                }
                for (port in device.ports()) {
                    TextButton(onClick = { select(port.choice()) }) {
                        Text("Читать IF ${port.usb.id}  •  Bulk IN 0x${port.input.address.hex()}")
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = dismiss) { Text("Закрыть") } },
        dismissButton = { Row {
            TextButton(onClick = { refresh++ }) { Text("Обновить") }
            TextButton(onClick = { select(null) }) { Text("Авто") }
        } })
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

private suspend fun readUsb(context: Context, monitor: InputMonitor, selected: UsbChoice?,
                            showPicker: () -> Unit, status: (String) -> Unit) {
    val manager = context.getSystemService(UsbManager::class.java) ?: return status("USB Host недоступен")
    val devices = manager.djiDevices()
    if (devices.isEmpty()) return status("Android не показывает USB DJI")
    val device = if (selected == null) devices.singleOrNull()
        else devices.singleOrNull { it.deviceId == selected.device && it.productId == selected.product }
    if (device == null) {
        status("Выберите устройство DJI")
        return showPicker()
    }
    status("Запрос доступа USB…")
    if (!permit(context, manager, device)) return status("Нет разрешения USB")
    val current = manager.djiDevices().singleOrNull { it.deviceId == device.deviceId && it.productId == device.productId }
        ?: return status("USB изменился • повторите запуск")
    val ports = current.ports()
    val choice = chooseUsb(ports.map { it.choice() }, selected)
    val port = ports.singleOrNull { it.choice() == choice }
    if (port == null) {
        status(if (ports.isEmpty()) "Нет входов Bulk IN" else "Выберите вход USB")
        return showPicker()
    }
    val label = "IF ${port.usb.id} • 0x${port.input.address.hex()}"
    status("Открытие $label…")
    withContext(Dispatchers.IO) {
        val connection = manager.openDevice(port.device)
            ?: return@withContext withContext(Dispatchers.Main) { status("USB не открылся") }
        try {
            // Never displace a system driver or write to the controller.
            if (!connection.claimInterface(port.usb, false))
                return@withContext withContext(Dispatchers.Main) { status("$label занят или недоступен") }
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
                                live -> "$label • кадры RC • $bytes Б"
                                bytes > 0 -> "$bytes Б • нет кадров RC"
                                else -> "$label • нет данных"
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
