package com.example.myapplication.ui.control

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.MainActivity
import java.util.Locale

internal data class AxisSample(val value: Float, val min: Float, val max: Float) {
    val position: Float get() = if (max > min) ((value - min) / (max - min)).coerceIn(0f, 1f) else 0.5f
}

internal data class ButtonState(
    val label: String,
    val presses: Int = 0,
    val releases: Int = 0,
    val toggled: Boolean = false
)

internal class InputMonitor {
    val axes = mutableStateMapOf<String, AxisSample>()
    val held = mutableStateMapOf<String, String>()
    val buttons = mutableStateMapOf<String, ButtonState>()
    val history = mutableStateListOf<String>()
    var device by mutableStateOf("")
    var count by mutableIntStateOf(0)

    var motions by mutableIntStateOf(0)
    var lastMotion by mutableStateOf("")

    fun motion(event: MotionEvent): Boolean {
        val joystick = event.source and InputDevice.SOURCE_CLASS_JOYSTICK != 0
        // Observe every generic event, including vendor sources without declared ranges.
        val input = event.device
        val source = event.source
        device = "#${event.deviceId}  ${input?.name.orEmpty()}"
        lastMotion = "0x${source.toString(16)} · ${MotionEvent.actionToString(event.actionMasked)}"
        motions++
        count++
        val ranges = input?.motionRanges.orEmpty()
        for (axis in 0..63) {
            val value = event.getAxisValue(axis)
            val range = ranges.firstOrNull { it.axis == axis && it.source == source }
                ?: ranges.firstOrNull { it.axis == axis }
            val label = "#${event.deviceId}  " + MotionEvent.axisToString(axis).removePrefix("AXIS_")
            if (value == 0f && label !in axes) continue
            val old = axes[label]
            val low = range?.min ?: minOf(old?.min ?: -1f, value)
            val high = range?.max ?: maxOf(old?.max ?: 1f, value)
            axes[label] = AxisSample(value, low, high)
        }
        return joystick
    }

    fun key(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK) return false
        val gamepad = event.isFromSource(InputDevice.SOURCE_GAMEPAD) ||
            event.isFromSource(InputDevice.SOURCE_DPAD) || KeyEvent.isGamepadButton(event.keyCode)
        val down = event.action == KeyEvent.ACTION_DOWN
        if (!down && event.action != KeyEvent.ACTION_UP) return false
        device = "#${event.deviceId}  ${event.device?.name.orEmpty()}"
        count++
        val name = KeyEvent.keyCodeToString(event.keyCode).removePrefix("KEYCODE_")
        val id = "${event.deviceId}:${event.keyCode}:${event.scanCode}"
        record(id, name, down, event.repeatCount, event.eventTime, event.isCanceled)
        return gamepad
    }

    fun record(id: String, name: String, down: Boolean, repeat: Int, time: Long, canceled: Boolean) {
        val previous = buttons[id] ?: ButtonState(name)
        val wasHeld = id in held
        val fresh = down && !wasHeld && repeat == 0 && !canceled
        val note = when {
            canceled -> "отмена"
            repeat > 0 -> "повтор ×$repeat"
            down && wasHeld -> "дубль ↓"
            !down && !wasHeld -> "нет пары ↓"
            else -> ""
        }
        if (down && !canceled) held[id] = name else held.remove(id)
        buttons[id] = previous.copy(
            presses = previous.presses + if (fresh) 1 else 0,
            releases = previous.releases + if (!down) 1 else 0,
            toggled = previous.toggled xor fresh
        )
        val action = if (down) "↓" else "↑"
        history.add(0, "$action $name  $note\n$time мс  ·  $id")
        if (history.size > 100) history.removeAt(history.lastIndex)
    }

    fun release() {
        held.clear()
        axes.clear()
    }

    fun reset() {
        release()
        buttons.clear()
        history.clear()
        motions = 0
        lastMotion = ""
        count = 0
        device = ""
    }
}

internal enum class InputSource(val label: String) {
    ANDROID("Android"), USB("RC Monitor"), SDK("DJI SDK")
}

@Composable
internal fun InputTest(monitor: InputMonitor, source: InputSource) {
    val external = source != InputSource.ANDROID
    var mode by remember { mutableIntStateOf(0) }
    var inventory by remember { mutableStateOf(false) }
    val activity = LocalActivity.current as? MainActivity
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    DisposableEffect(activity, monitor) {
        RcTrace.write(context, "test start source=$source")
        if (!external) activity?.monitor = monitor
        onDispose {
            RcTrace.write(context, "test end source=$source events=${monitor.count} motion=${monitor.motions} axes=${monitor.axes.size} buttons=${monitor.buttons.size}")
            activity?.monitor = null
            monitor.release()
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(monitor.device.ifEmpty { "Двигайте стики, вращайте колёсики и нажимайте кнопки" },
                Modifier.weight(1f), color = Color.White, fontSize = 14.sp, maxLines = 2)
            Text("Событий: ${monitor.count}", color = Color.LightGray, fontSize = 13.sp)
            if (!external) TextButton(onClick = { inventory = !inventory }) { Text(if (inventory) "К тесту" else "Устройства") }
            TextButton(onClick = monitor::reset) { Text("Сбросить") }
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (inventory) DeviceList(Modifier.weight(1f)) else TestPanel("Оси и колёсики", Modifier.weight(1f)) {
                Text(if (source == InputSource.USB) "Кадры: ${monitor.motions}" else "Движение: ${monitor.motions}  ${monitor.lastMotion}", color = Color.LightGray, fontSize = 13.sp)
                if (monitor.axes.isEmpty()) Text(if (external) "Данных осей от DJI пока нет" else "Нет событий осей Android", color = Color.LightGray)
                for (label in monitor.axes.keys.sorted()) {
                    val sample = monitor.axes[label] ?: continue
                    Row {
                        Text(label, Modifier.weight(1f), color = Color.White)
                        Text(String.format(Locale.US, "%.3f", sample.value), color = Color(0xFF70E8B4),
                            fontFamily = FontFamily.Monospace)
                    }
                    Canvas(Modifier.fillMaxWidth().height(16.dp).padding(horizontal = 6.dp)) {
                        val y = size.height / 2
                        drawLine(Color(0xFF484B5C), Offset(0f, y), Offset(size.width, y), 4.dp.toPx())
                        drawCircle(Color(0xFF70E8B4), 5.dp.toPx(), Offset(size.width * sample.position, y))
                    }
                }
            }
            TestPanel("Кнопки", Modifier.weight(1f)) {
                if (inventory) Text("Движение: ${monitor.motions}", color = Color.LightGray, fontSize = 13.sp)
                Row(Modifier.fillMaxWidth()) {
                    listOf("Удержание", "Переключатель", "Журнал").forEachIndexed { index, title ->
                        TextButton(onClick = { mode = index }, modifier = Modifier.weight(if (index == 1) 1.5f else 1f)
                            .background(if (mode == index) Color(0xFF50222B) else Color.Transparent, RoundedCornerShape(8.dp)),
                            contentPadding = PaddingValues(2.dp)) {
                            Text(title, color = if (mode == index) Color.White else Color.LightGray, fontSize = 12.sp)
                        }
                    }
                }
                if (mode == 2) {
                    Text(if (external) "↓ нажатие   ↑ отпускание   •   мс с запуска Android" else "↓ нажатие   ↑ отпускание   •   мс с запуска Android\nУстройство : key : scan", color = Color.LightGray, fontSize = 12.sp)
                    monitor.history.forEach { Text(it, color = Color.White, fontSize = 13.sp, fontFamily = FontFamily.Monospace) }
                } else {
                    Text(if (mode == 0) "Активна, пока нажата" else "Каждое новое нажатие меняет состояние",
                        color = Color.LightGray, fontSize = 13.sp)
                    for (id in monitor.buttons.keys.sorted()) {
                        val button = monitor.buttons[id] ?: continue
                        val active = if (mode == 0) id in monitor.held else button.toggled
                        val value = if (mode == 0) {
                            if (active) "Нажата" else "Отпущена"
                        } else if (active) "ВКЛ" else "ВЫКЛ"
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(button.label, color = Color.White, fontSize = 14.sp)
                                Text("$id   ↓ ${button.presses}   ↑ ${button.releases}", color = Color.LightGray, fontSize = 12.sp)
                            }
                            Text(value, color = if (active) Color(0xFF70E8B4) else Color.LightGray)
                        }
                    }
                }
                if (monitor.buttons.isEmpty()) Text("Нажмите кнопку пульта", color = Color.LightGray)
            }
        }
        Text("${source.label} • только чтение. Команды на ESP32 не отправляются.",
            Modifier.padding(vertical = 8.dp), color = Color.LightGray, fontSize = 12.sp)
    }
}

@Composable
private fun TestPanel(title: String, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxHeight().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
        .padding(12.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun DeviceList(modifier: Modifier) {
    val devices = remember {
        InputDevice.getDeviceIds().asList().mapNotNull { InputDevice.getDevice(it) }
            .sortedByDescending { it.supportsSource(InputDevice.SOURCE_JOYSTICK) }
    }
    TestPanel("${android.os.Build.MODEL} · Android ${android.os.Build.VERSION.RELEASE}", modifier) {
        for (input in devices) {
            val axes = input.motionRanges.map { MotionEvent.axisToString(it.axis).removePrefix("AXIS_") }.distinct()
            val type = if (input.supportsSource(InputDevice.SOURCE_JOYSTICK)) "JOYSTICK " else ""
            Text("#${input.id}  ${input.name}", color = Color.White, fontSize = 14.sp)
            Text("${type}0x${input.sources.toString(16)} · " + axes.joinToString().ifEmpty { "без осей" },
                color = if (type.isEmpty()) Color.LightGray else Color(0xFF70E8B4), fontSize = 12.sp)
        }
    }
}
