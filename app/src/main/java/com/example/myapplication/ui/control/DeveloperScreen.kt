package com.example.myapplication.ui.control

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun DeveloperScreen(
    receiverNames: List<String>,
    initial: List<String>,
    latency: Long?,
    dismiss: () -> Unit,
    save: (String, List<String>) -> Unit
) {
    var test by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf(ReceiverLink.address) }
    var streams by remember { mutableStateOf(initial) }
    var separate by remember { mutableStateOf(initial.size > 1) }
    val monitor = remember { InputMonitor() }
    val settings = validateNetwork(address, if (separate) streams else streams.take(1))
    BackHandler(onBack = dismiss)
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = dismiss) { Text("Назад") }
            Text("Режим разработчика", Modifier.weight(1f).padding(start = 12.dp),
                color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(latency?.let { "ESP • $it мс" } ?: "ESP • нет связи",
                color = if (latency == null) Color(0xFFFFBD69) else Color(0xFF70E8B4), fontSize = 13.sp)
        }
        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
            listOf("Сеть и видео", "Тест органов управления").forEachIndexed { index, title ->
                val selected = test == (index == 1)
                Tab(selected = selected, onClick = { test = index == 1 },
                    modifier = Modifier.weight(1f).background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent),
                    selectedContentColor = Color.White, unselectedContentColor = Color.LightGray,
                    text = { Text(title, fontSize = 14.sp) })
            }
        }
        if (test) {
            var source by remember { mutableStateOf(InputSource.ANDROID) }
            val usb = remember { InputMonitor() }
            val sdk = remember { InputMonitor() }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                for (choice in InputSource.entries) {
                    if (choice == InputSource.SDK && !hasDjiSdk) continue
                    TextButton(onClick = { source = choice }) {
                        Text(choice.label, color = if (choice == source) Color.White else Color.Gray)
                    }
                }
                val context = androidx.compose.ui.platform.LocalContext.current
                if (context.packageName == "com.adanos.hydra.sdl") {
                    var confirm by remember { mutableStateOf(false) }
                    var direct by remember { mutableStateOf(false) }
                    TextButton(onClick = { direct = false; confirm = true }) { Text("SDL3") }
                    TextButton(onClick = { direct = true; confirm = true }) { Text("USB v2") }
                    if (confirm) AlertDialog(
                        onDismissRequest = { confirm = false },
                        title = { Text(if (direct) "USB v2 • Прямое чтение" else "SDL3 • Джойстик") },
                        text = { Text("Выключите дрон и отсоедините передатчики. SDL может временно отключить системный драйвер xpad от 2CA3:1501. Штатные кнопки могут перестать работать. После теста перезагрузите пульт и проверьте его в DJI Pilot 2.") },
                        confirmButton = {
                            TextButton(onClick = {
                                confirm = false
                                source = InputSource.ANDROID
                                context.startActivity(android.content.Intent()
                                    .setClassName(context, "com.example.myapplication.SdlTestActivity")
                                    .putExtra("bench", true)
                                    .putExtra("direct", direct))
                            }) { Text("Запустить тест") }
                        },
                        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Отмена") } }
                    )
                }
                when (source) {
                    InputSource.USB -> RcUsbStatus(usb)
                    InputSource.SDK -> DjiStatus(sdk)
                    InputSource.ANDROID -> Unit
                }
            }
            androidx.compose.runtime.key(source) {
                InputTest(when (source) {
                    InputSource.ANDROID -> monitor
                    InputSource.SDK -> sdk
                    InputSource.USB -> usb
                }, source)
            }
        } else {
            Row(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Подключение ESP32", color = Color.White, fontWeight = FontWeight.Bold)
                    Row {
                        TextButton(onClick = { address = "192.168.4.1" }) { Text("S3 Mini Wi-Fi") }
                        TextButton(onClick = { address = "192.168.50.2" }) { Text("S3 Ethernet") }
                    }
                    OutlinedTextField(address, { address = it.trim() }, Modifier.fillMaxWidth(),
                        singleLine = true, label = { Text("IPv4 платы ESP32") })
                    Text("Текущий адрес: ${ReceiverLink.address}", color = Color.LightGray, fontSize = 13.sp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Видео • RTSP", color = Color.White, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = separate, onCheckedChange = {
                            if (it && streams.size == 1) streams = streams + listOf("", "")
                            separate = it
                        })
                        Text("Отдельный поток на каждый VRX", color = Color.White)
                    }
                    val visible = if (separate) streams else streams.take(1)
                    visible.forEachIndexed { index, current ->
                        OutlinedTextField(current, { value ->
                            streams = streams.toMutableList().also { it[index] = value.trim() }
                        }, Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text(if (separate) "RTSP ${receiverNames[index]}" else "RTSP H.264") })
                    }
                    Text(if (visible.all { it.isBlank() }) "Без видео оставьте поля RTSP пустыми. Отдельные потоки отключатся."
                        else "RTSP без логина, пароля и параметров.", color = Color.LightGray, fontSize = 13.sp)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(settings.error.orEmpty(), Modifier.weight(1f), color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                TextButton(onClick = dismiss) { Text("Отмена") }
                Button(enabled = settings.error == null, onClick = { save(address, settings.urls) }) { Text("Применить") }
            }
        }
    }
}
