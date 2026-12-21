package com.example.myapplication.ui.control

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.isActive

@Composable
internal fun rememberEspLatency(session: Int): Long? {
    var latency by remember(session) { mutableStateOf<Long?>(null) }
    if (!androidx.compose.ui.platform.LocalInspectionMode.current) {
        val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
        androidx.compose.runtime.LaunchedEffect(owner, session) {
            owner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                try {
                    while (isActive) {
                        latency = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            ReceiverLink.probe()
                        }
                        kotlinx.coroutines.delay(1000)
                    }
                } finally { latency = null }
            }
        }
    }
    return latency
}

@Composable
internal fun EspStatus(latency: Long?, fontSize: androidx.compose.ui.unit.TextUnit, modifier: Modifier = Modifier) {
    Text(
        text = latency?.let { "ESP • $it мс" } ?: "ESP • нет связи",
        color = if (latency == null) Color(0xFFFFBD69) else Color(0xFF70E8B4),
        fontSize = fontSize,
        modifier = modifier,
    )
}
