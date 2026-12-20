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
import java.nio.ByteBuffer
import java.util.concurrent.TimeoutException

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
                RcTrace.write(context, "USB start selected=${selected ?: "auto"}")
                status = "Поиск USB DJI…"
                readUsb(context, monitor, selected, { details = true }) {
                    if (status != it) RcTrace.write(context, "status=$it")
                    status = it
                }
                run = false
            } catch (e: CancellationException) {
                status = "Остановлено"
                throw e
            } catch (e: Exception) {
                status = "USB • ${e.javaClass.simpleName}"
                RcTrace.write(context, "error=${e.javaClass.simpleName}")
                run = false
            } finally {
                RcTrace.write(context, "USB end")
                monitor.release()
                monitor.device = ""
            }
        }
    }
}

private data class Port(val device: UsbDevice, val usb: UsbInterface, val input: UsbEndpoint)

private fun Port.choice() = UsbChoice(device.deviceId, device.productId, usb.id, input.address, input.type == UsbConstants.USB_ENDPOINT_XFER_INT)

private fun UsbInterface.endpoints() = List(endpointCount) { getEndpoint(it) }
private fun UsbDevice.interfaces() = List(interfaceCount) { getInterface(it) }
private fun UsbDevice.ports() = interfaces().filter { it.alternateSetting == 0 }.flatMap { usb ->
    usb.endpoints().filter {
        it.direction == UsbConstants.USB_DIR_IN && (it.type == UsbConstants.USB_ENDPOINT_XFER_BULK ||
            (productId == 0x1501 && usb.id == 0 && it.address == 0x81 && it.type == UsbConstants.USB_ENDPOINT_XFER_INT))
    }.map { Port(this, usb, it) }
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
                        val kind = if (port.choice().interrupt) "Interrupt" else "Bulk"
                        Text("${device.productId.hex(4)} • Читать IF ${port.usb.id} • $kind IN 0x${port.input.address.hex()}")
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

private suspend fun permit(context: Context, manager: UsbManager, device: UsbDevice): String? {
    if (manager.hasPermission(device)) return null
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
        try {
            manager.requestPermission(device, intent)
        } catch (_: SecurityException) {
            return "Android запретил запрос USB"
        }
        val started = SystemClock.elapsedRealtime()
        while (true) {
            val current = manager.deviceList[device.deviceName]
            val result = usbPermission(
                present = current?.deviceId == device.deviceId && current.productId == device.productId,
                granted = current != null && manager.hasPermission(current),
                answered = answer.isCompleted,
                elapsed = SystemClock.elapsedRealtime() - started
            )
            if (result == UsbAccess.GRANTED) return null
            if (result != UsbAccess.WAIT) return result.text
            delay(200)
        }
    } finally {
        context.unregisterReceiver(receiver)
        intent.cancel()
    }
}

private suspend fun readUsb(context: Context, monitor: InputMonitor, selected: UsbChoice?,
                            showPicker: () -> Unit, status: (String) -> Unit) {
    val manager = context.getSystemService(UsbManager::class.java) ?: return status("USB Host недоступен")
    val devices = manager.djiDevices()
    for (item in devices) {
        RcTrace.write(context, "DJI pid=${item.productId.hex(4)} permission=${manager.hasPermission(item)} interfaces=${item.interfaceCount}")
        for (port in item.ports()) {
            RcTrace.write(context, "input=${port.choice()} packet=${port.input.maxPacketSize} interval=${port.input.interval}")
        }
    }
    if (devices.isEmpty()) return status("Android не показывает USB DJI")
    val device = if (selected == null) devices.singleOrNull()
        else devices.singleOrNull { it.deviceId == selected.device && it.productId == selected.product }
    if (device == null) {
        status("Выберите устройство DJI")
        return showPicker()
    }
    status("Запрос доступа USB…")
    permit(context, manager, device)?.let { return status("${device.productId.hex(4)} • $it") }
    RcTrace.write(context, "permission=true pid=${device.productId.hex(4)}")
    val current = manager.djiDevices().singleOrNull { it.deviceId == device.deviceId && it.productId == device.productId }
        ?: return status("USB изменился • повторите запуск")
    val ports = current.ports()
    val choice = chooseUsb(ports.map { it.choice() }, selected)
    val port = ports.singleOrNull { it.choice() == choice }
    if (port == null) {
        status(if (ports.isEmpty()) "Нет совместимых входов" else "Выберите вход USB")
        return showPicker()
    }
    val label = "${device.productId.hex(4)} • IF ${port.usb.id}"
    status("Открытие $label…")
    withContext(Dispatchers.IO) {
        val connection = manager.openDevice(port.device)
            ?: return@withContext withContext(Dispatchers.Main) { status("USB не открылся") }
        try {
            // Never displace a system driver or write to the controller.
            val claimed = connection.claimInterface(port.usb, false)
            RcTrace.write(context, "$label open=true claim=$claimed force=false")
            if (!claimed)
                return@withContext withContext(Dispatchers.Main) { status("$label занят или недоступен") }
            val incoming = if (port.choice().interrupt) InterruptReader(connection, port.input) else null
            try {
                val data = ByteArray(16384)
                val decoder = RcDecoder()
                val batch = mutableListOf<RcFrame>()
                var bytes = 0L
                var received = 0L
                var lastFrame = 0L
                var report = 0L
                var nextLog = 0L
                var reads = 0L
                var empty = 0L
                var negative = 0L
                val start = SystemClock.elapsedRealtime()
                while (isActive) {
                    val n = incoming?.read(data) ?: connection.bulkTransfer(port.input, data, data.size, 150)
                    val now = SystemClock.elapsedRealtime()
                    if (n < 0) negative++ else if (n == 0) empty++ else reads++
                    if (n > 0) {
                        bytes += n
                        received = now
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
                        if (now >= nextLog) {
                            nextLog = now + 2000
                            RcTrace.write(context, "$label ms=${now-start} dataReads=$reads empty=$empty negative=$negative bytes=$bytes DUML=${decoder.packets} RC=${decoder.rcPackets}")
                        }
                        if (manager.deviceList[port.device.deviceName]?.deviceId != port.device.deviceId) {
                            withContext(Dispatchers.Main) { status("USB отключён") }
                            break
                        }
                        val live = lastFrame != 0L && now - lastFrame < 1000
                        if (!live && lastFrame != 0L) {
                            decoder.discardFragment()
                            lastFrame = 0L
                        }
                        withContext(Dispatchers.Main) {
                            if (!live) {
                                monitor.release()
                                monitor.device = "$label • $bytes Б • DUML ${decoder.packets} • RC ${decoder.rcPackets}"
                            }

                            status(when {
                                live -> "$bytes Б • DUML ${decoder.packets} • RC ${decoder.rcPackets}"
                                bytes > 0 && now - received > 1500 -> "$label • поток остановился"
                                decoder.rcPackets > 0 -> "$label • нет свежих осей"
                                bytes > 0 -> "$bytes Б • нет кадров RC"
                                else -> "$label • нет данных"
                            })
                        }
                    }
                }
            } finally {
                incoming?.close()
                val released = connection.releaseInterface(port.usb)
                RcTrace.write(context, "$label release=$released")
            }
        } finally {
            connection.close()
        }
    }
}

// Exactly one outstanding interrupt request. Timeouts leave it queued.
private class InterruptReader(private val connection: UsbDeviceConnection, private val ep: UsbEndpoint) {
    private val request = UsbRequest()
    private val buffer = ByteBuffer.allocateDirect(ep.maxPacketSize.coerceIn(1, 16384))
    private var pending = false
    private var initialized = false

    fun read(out: ByteArray): Int {
        if (!initialized) {
            check(request.initialize(connection, ep))
            initialized = true
        }
        if (!pending) {
            buffer.clear()
            check(request.queue(buffer))
            pending = true
        }
        val completed = try {
            connection.requestWait(150L)
        } catch (_: TimeoutException) {
            return 0
        }
        check(completed === request)
        pending = false
        val size = buffer.position()
        buffer.flip()
        buffer.get(out, 0, size)
        return size
    }

    fun close() {
        if (pending) request.cancel()
        request.close()
    }
}
