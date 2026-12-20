package com.example.myapplication.ui.control

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.app.Activity
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.isActive
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.SettingsActivity
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.ui.theme.RedNeonPrimary
import com.example.myapplication.ui.theme.TacticalTheme
import com.example.myapplication.ui.theme.tacticalPanel
import kotlin.math.roundToInt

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
                val json = context.assets.open("receivers/vrx${index+1}.json")
                    .bufferedReader().use { org.json.JSONObject(it.readText()) }
                require(json.getInt("id") == index + 1)
                val rows = json.getJSONArray("bands")
                val bands = List(rows.length()) { i ->
                    val row = rows.getJSONObject(i)
                    val f = row.getJSONArray("frequencies")
                    FrequencyBand(row.getString("name"), List(f.length()) { j ->
                        if (f.isNull(j)) 0 else f.getInt(j).also { require(it in 1..9999) }
                    })
                }
                require(bands.isNotEmpty() && bands.all { it.frequencies.isNotEmpty() })
                viewModel.setTable(receiver, bands, json.getString("label"))
            }.onFailure {
                android.widget.Toast.makeText(context, "Ошибка сетки $receiver", 1).show()
            }
        }
    }
    val networkPrefs = remember { context.getSharedPreferences("hydra_network", 0) }
    var streams by remember {
        mutableStateOf(List(if (networkPrefs.getBoolean("separate", false)) 3 else 1) {
            networkPrefs.getString("url$it", "").orEmpty()
        })
    }
    var session by remember { mutableStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(networkPrefs) {
        ReceiverLink.manager = context.applicationContext.getSystemService(android.net.ConnectivityManager::class.java)
        ReceiverLink.address = networkPrefs.getString("esp", "192.168.4.1") ?: "192.168.4.1"
    }
    val choose: (String) -> Unit = { receiver ->
        viewModel.onReceiverSelected(receiver)
        if (streams.size == 1) viewModel.transmit(receiver, 0)
    }
    FpvVideoControlScreenContent(
        uiState = uiState,
        streams = streams,
        session = session,
        onNetwork = { address, urls ->
            ReceiverLink.address = address
            streams = urls
            val editor = networkPrefs.edit().putString("esp", address).putBoolean("separate", urls.size > 1)
            for (i in 0..2) editor.putString("url$i", urls.getOrNull(i).orEmpty())
            editor.apply()
            session++
        },
        onPowerPresetSelected = viewModel::onPowerPresetSelected,
        onAmplifierSliderChanged = viewModel::onAmplifierSliderChanged,
        onReceiverDropdownToggled = viewModel::onReceiverDropdownToggled,
        onReceiverSelected = choose,
        onToggleGrid = viewModel::onFrequencyGridToggled,
        onChannelSelected = { band, channel, mhz ->
            if (uiState.frequencyBands.hasPreset(mhz) && uiState.selectedReceiver == viewModel.uiState.value.selectedReceiver) {
                viewModel.onChannelSelected(band, channel, mhz)
                viewModel.transmit(uiState.selectedReceiver, mhz)
            }
        },
        onManual = { mhz ->
            if (uiState.frequencyBands.hasPreset(mhz) && uiState.selectedReceiver == viewModel.uiState.value.selectedReceiver) {
                viewModel.manual(mhz)
                viewModel.transmit(uiState.selectedReceiver, mhz)
            }
        },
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
            Text(
                text = latency?.let { "ESP • $it мс" } ?: "ESP • нет связи",
                color = if (latency == null) Color(0xFFFFBD69) else Color(0xFF70E8B4),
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

@Composable
private fun TopLeftMenuPanel(
    openDeveloper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isMenuExpanded by remember { mutableStateOf(false) }
    var isAboutDialogVisible by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Box(modifier = modifier) {
        // Menu Button
        Box(
            modifier = Modifier
                .height(36.dp)
                .tacticalPanel(
                    backgroundColor = TacticalTheme.colors.panelBackground,
                    borderColor = TacticalTheme.colors.redNeonBorder,
                    borderWidth = 1.dp,
                    shape = RoundedCornerShape(8.dp),
                )
                .clickable { isMenuExpanded = !isMenuExpanded }
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "Menu",
                    tint = RedNeonPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "МЕНЮ",
                    color = TacticalTheme.colors.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
            }
        }

        // Dropdown Menu
        DropdownMenu(
            expanded = isMenuExpanded,
            onDismissRequest = { isMenuExpanded = false },
            modifier = Modifier
                .background(Color(0xFF161823))
                .border(1.dp, TacticalTheme.colors.redNeonBorder, RoundedCornerShape(6.dp)),
        ) {
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Rounded.Code, null, tint = RedNeonPrimary, modifier = Modifier.size(16.dp)) },
                text = { Text("Режим разработчика", color = Color.White, fontSize = 12.sp) },
                onClick = { isMenuExpanded = false; openDeveloper() }
            )
            DropdownMenuItem(
                text = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = RedNeonPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Настройки",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                },
                onClick = {
                    isMenuExpanded = false
                    context.startActivity(Intent(context, SettingsActivity::class.java))
                },
            )
            DropdownMenuItem(
                text = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "About App",
                            tint = RedNeonPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "О приложении",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                },
                onClick = {
                    isMenuExpanded = false
                    isAboutDialogVisible = true
                },
            )
            DropdownMenuItem(
                text = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close GCS",
                            tint = RedNeonPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Закрыть GCS",
                            color = RedNeonPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                },
                onClick = {
                    isMenuExpanded = false
                    (context as? Activity)?.finish()
                },
            )
        }
    }

    // About Dialog ("О приложении")
    if (isAboutDialogVisible) {
        AboutGcsDialog(
            onDismiss = { isAboutDialogVisible = false },
        )
    }
}

@Composable
private fun AboutGcsDialog(
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF12141C))
                .border(1.5.dp, RedNeonPrimary, RoundedCornerShape(12.dp))
                .clickable(enabled = false) {}
                .padding(20.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "О ПРИЛОЖЕНИИ",
                    color = RedNeonPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                )
                Text(
                    text = "FPV Video Control GCS",
                    color = TacticalTheme.colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color(0x33FF2A2A)),
                )
                Text(
                    text = "Разработка: G13 Team",
                    color = TacticalTheme.colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x33FF2A2A))
                        .border(1.dp, RedNeonPrimary, RoundedCornerShape(6.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "ЗАКРЫТЬ",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PowerControlPanel(
    selectedPreset: String,
    availablePresets: List<String>,
    onPresetSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .tacticalPanel(
                backgroundColor = TacticalTheme.colors.panelBackground,
                borderColor = TacticalTheme.colors.redNeonBorder,
                borderWidth = 1.dp,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ВИДЕО - МОЩНОСТЬ",
                color = TacticalTheme.colors.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availablePresets.forEach { preset ->
                    val isSelected = preset == selectedPreset
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (isSelected) Color(0xCCFF2A2A) else Color(0x40161823)
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) RedNeonPrimary else Color(0xFF383E50),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { onPresetSelected(preset) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = preset,
                            color = if (isSelected) Color.White else TacticalTheme.colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransmitterControlPanel(
    sliderPosition: Float,
    wattageReadout: String,
    onSliderChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .tacticalPanel(
                backgroundColor = TacticalTheme.colors.panelBackground,
                borderColor = TacticalTheme.colors.redNeonBorder,
                borderWidth = 1.dp,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ПРД-1 400-600 · 30 Вт",
                    color = TacticalTheme.colors.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${sliderPosition.roundToInt()}%",
                        color = TacticalTheme.colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = wattageReadout,
                        color = RedNeonPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Slider(
                value = sliderPosition,
                onValueChange = onSliderChanged,
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = RedNeonPrimary,
                    activeTrackColor = RedNeonPrimary,
                    inactiveTrackColor = Color(0xFF383E50)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
            )
        }
    }
}

@Composable
private fun ReceiverChannelPanel(
    selectedReceiver: String,
    receiversList: List<String>,
    receiverName: (String) -> String,
    isDropdownExpanded: Boolean,
    onDropdownToggled: (Boolean) -> Unit,
    onReceiverSelected: (String) -> Unit,
    activeChannelText: String,
    onToggleGrid: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .tacticalPanel(
                backgroundColor = TacticalTheme.colors.panelBackground,
                borderColor = TacticalTheme.colors.redNeonBorder,
                borderWidth = 1.dp,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ВИДЕО - КАНАЛЫ",
                color = TacticalTheme.colors.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Dropdown Button & Menu
                Box(modifier = Modifier.weight(1.3f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x40161823))
                            .border(1.dp, Color(0xFF383E50), RoundedCornerShape(6.dp))
                            .clickable { onDropdownToggled(!isDropdownExpanded) }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = receiverName(selectedReceiver),
                                color = TacticalTheme.colors.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = "Dropdown",
                                tint = TacticalTheme.colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = isDropdownExpanded,
                        onDismissRequest = { onDropdownToggled(false) },
                        modifier = Modifier
                            .background(Color(0xFF161823))
                            .border(1.dp, TacticalTheme.colors.redNeonBorder, RoundedCornerShape(6.dp))
                    ) {
                        receiversList.forEach { receiver ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = receiverName(receiver),
                                        color = if (receiver == selectedReceiver) RedNeonPrimary else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = if (receiver == selectedReceiver) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = { onReceiverSelected(receiver) }
                            )
                        }
                    }
                }

                // Active Channel Button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x33FF2A2A))
                        .border(1.5.dp, RedNeonPrimary, RoundedCornerShape(6.dp))
                        .clickable { onToggleGrid() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activeChannelText,
                        color = RedNeonPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun Modifier.frequencyCellSize() = size(width = 44.dp, height = 26.dp)

@Composable
private fun ManualFrequencyCell(bands: List<FrequencyBand>, onManual: (Int) -> Unit) {
    // The draft exists only while this receiver's grid is open.
    var draft by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val style = androidx.compose.ui.text.TextStyle(
        color = Color.White, fontSize = 10.sp, textAlign = TextAlign.Center,
    )
    if (invalid) {
        Text("Нет в сетке", color = Color(0xFFFFBD69), fontSize = 11.sp)
    }
    BasicTextField(
        value = draft,
        onValueChange = { value ->
            if (value.length <= 4 && value.all { it in '0'..'9' }) {
                draft = value
                invalid = value.length == 4 && !bands.hasPreset(value.toInt())
            }
        },
        singleLine = true,
        textStyle = style,
        cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number, imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = {
            val mhz = draft.toIntOrNull()
            if (mhz != null && bands.hasPreset(mhz)) {
                focus.clearFocus()
                onManual(mhz)
            } else invalid = true
        }),
        modifier = Modifier.frequencyCellSize()
            .semantics { contentDescription = "Ручной ввод частоты в МГц" }
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0x33161922))
            .border(1.dp, RedNeonPrimary, RoundedCornerShape(4.dp)),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (draft.isEmpty()) Text("МГц", style = style, color = RedNeonPrimary)
                inner()
            }
        },
    )
}

@Composable
private fun FrequencyMatrixGridOverlay(
    receiver: String,
    onManual: (Int) -> Unit,
    frequencyBands: List<FrequencyBand>,
    selectedBand: String,
    selectedChannelIndex: Int,
    onChannelSelected: (band: String, channelIndex: Int, frequency: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = maxOf(8, frequencyBands.maxOfOrNull { it.frequencies.size } ?: 0)
    val bandsToDisplay = if (frequencyBands.isEmpty()) {
        FpvVideoControlUiState.DEFAULT_EMPTY_BANDS
    } else {
        frequencyBands
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xF012141C))
            .border(1.5.dp, RedNeonPrimary, RoundedCornerShape(8.dp))
            .padding(8.dp)
    ) {
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Column(
                modifier = Modifier.weight(1f, fill = false)
                    .horizontalScroll(rememberScrollState()).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Header Row: [Corner], CH1, CH2, ..., CH8
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Empty corner cell
                    Box(
                        modifier = Modifier.size(width = 28.dp, height = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {}

                    (1..count).forEach { ch ->
                        Box(
                            modifier = Modifier.size(width = 44.dp, height = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "CH$ch",
                                color = RedNeonPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Band Rows
                bandsToDisplay.forEach { (bandName, frequencies) ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Band Label Cell
                        Box(
                            modifier = Modifier.size(width = 28.dp, height = 26.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = bandName,
                                color = RedNeonPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // 8 Channel Frequencies
                        (1..count).forEach { ch ->
                            val frequency = frequencies.getOrNull(ch - 1) ?: 0
                            val isSelected = (bandName == selectedBand && ch == selectedChannelIndex)
                            val freqText = if (frequency > 0) frequency.toString() else ""

                            Box(
                                modifier = Modifier
                                    .frequencyCellSize()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (isSelected) Color(0x99FF2A2A) else Color(0x33161922)
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 0.5.dp,
                                        color = if (isSelected) RedNeonPrimary else Color(0x40383E50),
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .clickable(enabled = frequency > 0) {
                                        onChannelSelected(bandName, ch, frequency)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = freqText,
                                    color = if (isSelected) Color.White else TacticalTheme.colors.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
            androidx.compose.runtime.key(receiver) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) { ManualFrequencyCell(frequencyBands, onManual) }
            }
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
