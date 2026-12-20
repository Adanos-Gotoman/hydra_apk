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

internal class InputMonitor {
    val axes = mutableStateMapOf<String, AxisSample>()
    val held = mutableStateMapOf<String, String>()
    val history = mutableStateListOf<String>()
    var device by mutableStateOf("")
    var count by mutableIntStateOf(0)

    fun motion(event: MotionEvent): Boolean {
        val joystick = event.source and InputDevice.SOURCE_CLASS_JOYSTICK != 0
        val scroll = event.actionMasked == MotionEvent.ACTION_SCROLL
        if (!joystick && !scroll && !event.isFromSource(InputDevice.SOURCE_GAMEPAD)) return false
        val input = event.device ?: return false
        val ranges = input.motionRanges.filter {
            it.source == event.source && (!scroll || it.axis in listOf(
                MotionEvent.AXIS_SCROLL, MotionEvent.AXIS_VSCROLL, MotionEvent.AXIS_HSCROLL))
        }
        if (ranges.isEmpty()) return false
        device = "#${input.id}  ${input.name}"
        count++
        for (range in ranges) {
            val label = MotionEvent.axisToString(range.axis).removePrefix("AXIS_")
            axes["#${input.id}  $label"] = AxisSample(event.getAxisValue(range.axis), range.min, range.max)
        }
        return joystick
    }

    fun key(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK || event.device?.isVirtual != false) return false
        val gamepad = event.isFromSource(InputDevice.SOURCE_GAMEPAD) ||
            event.isFromSource(InputDevice.SOURCE_DPAD) || KeyEvent.isGamepadButton(event.keyCode)
        if (event.repeatCount > 0) return gamepad
        val down = event.action == KeyEvent.ACTION_DOWN
        if (!down && event.action != KeyEvent.ACTION_UP) return false
        device = "#${event.deviceId}  ${event.device?.name.orEmpty()}"
        count++
        val name = KeyEvent.keyCodeToString(event.keyCode).removePrefix("KEYCODE_")
        val id = "${event.deviceId}:${event.keyCode}:${event.scanCode}"
        if (down) held[id] = name else held.remove(id)
        val action = if (down) "↓" else "↑"
        history.add(0, "$action $name  ·  key ${event.keyCode}  ·  scan ${event.scanCode}")
        if (history.size > 24) history.removeAt(history.lastIndex)
        return gamepad
    }

    fun release() {
        held.clear()
        axes.clear()
    }

    fun reset() {
        release()
        history.clear()
        count = 0
        device = ""
    }
}

@Composable
internal fun InputTest(monitor: InputMonitor) {
    val activity = LocalActivity.current as? MainActivity
    DisposableEffect(activity, monitor) {
        activity?.monitor = monitor
        onDispose {
            activity?.monitor = null
            monitor.release()
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(monitor.device.ifEmpty { "Двигайте стики, вращайте колёсики и нажимайте кнопки" },
                Modifier.weight(1f), color = Color.White, fontSize = 14.sp, maxLines = 2)
            Text("Событий: ${monitor.count}", color = Color.LightGray, fontSize = 13.sp)
            TextButton(onClick = monitor::reset) { Text("Сбросить") }
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TestPanel("Оси и колёсики", Modifier.weight(1f)) {
                if (monitor.axes.isEmpty()) Text("Нет событий осей Android", color = Color.LightGray)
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
                Text(if (monitor.held.isEmpty()) "Нет нажатых кнопок" else "Нажаты: " + monitor.held.values.joinToString(),
                    color = Color(0xFF70E8B4))
                Text("↓ нажатие    ↑ отпускание", color = Color.LightGray, fontSize = 13.sp)
                monitor.history.forEach { Text(it, color = Color.White, fontSize = 13.sp, fontFamily = FontFamily.Monospace) }
            }
        }
        Text("Только события Android. Команды на ESP32 не отправляются.",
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
