package com.example.myapplication.ui.control

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.ui.theme.TacticalTheme

@Composable
fun FpvVideoControlScreen(
    modifier: Modifier = Modifier,
    viewModel: FpvVideoControlViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val permission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) android.widget.Toast.makeText(context, "Нет доступа к локальной сети", 1).show()
    }
    androidx.compose.runtime.LaunchedEffect(viewModel) {
        if (android.os.Build.VERSION.SDK_INT >= 37 &&
            context.checkSelfPermission("android.permission.ACCESS_LOCAL_NETWORK") != 0)
            permission.launch("android.permission.ACCESS_LOCAL_NETWORK")
        uiState.receiversList.forEachIndexed { index, receiver ->
            runCatching {
                val table = loadReceiverTable(context.assets, index + 1)
                viewModel.setTable(receiver, table.bands, table.label)
            }.onFailure {
                android.widget.Toast.makeText(context, "Ошибка сетки $receiver", 1).show()
            }
        }
    }
    val network = remember(context, uiState.receiversList.size) {
        NetworkPreferences(context, uiState.receiversList.size)
    }
    var streams by remember(network) { mutableStateOf(network.streams()) }
    var session by remember { mutableStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(network) { network.connect() }
    val actions = remember(viewModel) { ReceiverActions(viewModel, viewModel::transmit) }
    val renderedReceiver = uiState.selectedReceiver
    FpvVideoControlScreenContent(
        uiState = uiState,
        streams = streams,
        session = session,
        onNetwork = { address, urls ->
            network.save(address, urls)
            streams = urls
            session++
        },
        onPowerPresetSelected = viewModel::onPowerPresetSelected,
        onAmplifierSliderChanged = viewModel::onAmplifierSliderChanged,
        onReceiverDropdownToggled = viewModel::onReceiverDropdownToggled,
        onReceiverSelected = { actions.select(it, sharedVideo = streams.size == 1) },
        onToggleGrid = viewModel::onFrequencyGridToggled,
        onChannelSelected = { band, channel, mhz ->
            actions.channel(renderedReceiver, band, channel, mhz)
        },
        onManual = { actions.manual(renderedReceiver, it) },
        modifier = modifier,
    )
}

@Composable
fun FpvVideoControlScreenContent(
    uiState: FpvVideoControlUiState,
    onPowerPresetSelected: (String) -> Unit,
    onAmplifierSliderChanged: (Float) -> Unit,
    onReceiverDropdownToggled: (Boolean) -> Unit,
    onReceiverSelected: (String) -> Unit,
    onToggleGrid: () -> Unit,
    onChannelSelected: (band: String, channelIndex: Int, frequency: Int) -> Unit,
    modifier: Modifier = Modifier,
    onManual: (Int) -> Unit = {},
    streams: List<String> = listOf(""),
    session: Int = 0,
    onNetwork: (String, List<String>) -> Unit = { _, _ -> },
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TacticalTheme.colors.viewportBackground)
    ) {
        var showDeveloper by remember { mutableStateOf(false) }
        val latency = rememberEspLatency(session)
        if (showDeveloper) {
            DeveloperScreen(
                receiverNames = uiState.receiversList.map(uiState::receiverName),
                initial = streams,
                latency = latency,
                dismiss = { showDeveloper = false },
                save = { address, urls ->
                    onNetwork(address, urls)
                    showDeveloper = false
                }
            )
            return@Box
        }
        val separate = streams.size > 1
        val index = if (separate) uiState.receiversList.indexOf(uiState.selectedReceiver) else 0
        val stream = streams.getOrNull(index).orEmpty()
        androidx.compose.runtime.key(session, stream) {
            if (stream.isNotEmpty()) NetworkVideo(stream)
            else if (separate) Text("Нет адреса для ${uiState.receiverName(uiState.selectedReceiver)}",
                modifier = Modifier.align(Alignment.Center), color = Color.White)
        }
        // Top-Left Menu Panel
        TopLeftMenuPanel(
            openDeveloper = { showDeveloper = true },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        )

        if (!androidx.compose.ui.platform.LocalInspectionMode.current) {
            val ctx = LocalContext.current
            EspStatus(
                latency = latency,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 52.dp)
                    .background(Color(0xEE12141C), RoundedCornerShape(6.dp))
                    .clickable {
                        runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)) }
                            .onFailure { showDeveloper = true }
                    }.padding(8.dp)
            )
        }

        val status = listOfNotNull(
            uiState.routeStatus.takeIf { !separate && it != "Выход не проверен" },
            uiState.tuneStatus.takeIf { it.isNotBlank() }
        ).joinToString(" • ")
        if (status.isNotEmpty()) Text(
            status, fontSize = 10.sp, color = Color.LightGray,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 90.dp)
                .background(Color(0xCC12141C), RoundedCornerShape(4.dp)).padding(4.dp)
        )

        // Bottom Control Bar: Row of 3 translucent dark panels with red neon borders
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Panel ("ВИДЕО - МОЩНОСТЬ")
            PowerControlPanel(
                selectedPreset = uiState.selectedPowerPreset,
                availablePresets = uiState.availablePowerPresets,
                onPresetSelected = onPowerPresetSelected,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            // Middle Panel ("ПРД-1 400-600 · 30 Вт")
            TransmitterControlPanel(
                sliderPosition = uiState.amplifierSliderPosition,
                wattageReadout = uiState.amplifierWattageReadout,
                onSliderChanged = onAmplifierSliderChanged,
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxHeight()
            )

            // Right Panel ("ВИДЕО - КАНАЛЫ")
            ReceiverChannelPanel(
                selectedReceiver = uiState.selectedReceiver,
                receiversList = uiState.receiversList,
                receiverName = uiState::receiverName,
                isDropdownExpanded = uiState.isReceiverDropdownExpanded,
                onDropdownToggled = onReceiverDropdownToggled,
                onReceiverSelected = onReceiverSelected,
                activeChannelText = uiState.activeChannelText,
                onToggleGrid = onToggleGrid,
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
            )
        }

        // Frequency Matrix Grid Overlay (Collapsible overlay positioned 8dp above bottom-right panel)
        if (uiState.isFrequencyGridVisible) {
            FrequencyMatrixGridOverlay(
                receiver = uiState.selectedReceiver,
                onManual = onManual,
                frequencyBands = uiState.frequencyBands,
                selectedBand = uiState.selectedBand,
                selectedChannelIndex = uiState.selectedChannelIndex,
                onChannelSelected = onChannelSelected,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(top = 8.dp, end = 12.dp, bottom = 112.dp)
            )
        }

    }
}

@Preview(
    name = "FPV Video Control Landscape Preview",
    device = "spec:width=1280dp,height=720dp,orientation=landscape",
    showBackground = true
)
@Composable
fun FpvVideoControlScreenPreview() {
    MyApplicationTheme {
        FpvVideoControlScreenContent(
            uiState = FpvVideoControlUiState(),
            onPowerPresetSelected = {},
            onAmplifierSliderChanged = {},
            onReceiverDropdownToggled = {},
            onReceiverSelected = {},
            onToggleGrid = {},
            onChannelSelected = { _, _, _ -> }
        )
    }
}

@Preview(
    name = "FPV Video Control Landscape Preview with Empty Grid Container",
    device = "spec:width=1280dp,height=720dp,orientation=landscape",
    showBackground = true
)
@Composable
fun FpvVideoControlScreenWithGridPreview() {
    MyApplicationTheme {
        FpvVideoControlScreenContent(
            uiState = FpvVideoControlUiState(
                isFrequencyGridVisible = true
            ),
            onPowerPresetSelected = {},
            onAmplifierSliderChanged = {},
            onReceiverDropdownToggled = {},
            onReceiverSelected = {},
            onToggleGrid = {},
            onChannelSelected = { _, _, _ -> }
        )
    }
}
