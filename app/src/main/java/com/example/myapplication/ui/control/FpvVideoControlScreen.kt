package com.example.myapplication.ui.control

import android.app.Activity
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

    FpvVideoControlScreenContent(
        uiState = uiState,
        onPowerPresetSelected = viewModel::onPowerPresetSelected,
        onAmplifierSliderChanged = viewModel::onAmplifierSliderChanged,
        onReceiverDropdownToggled = viewModel::onReceiverDropdownToggled,
        onReceiverSelected = viewModel::onReceiverSelected,
        onToggleGrid = viewModel::onFrequencyGridToggled,
        onChannelSelected = viewModel::onChannelSelected,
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
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TacticalTheme.colors.viewportBackground)
    ) {
        // Top-Left Menu Panel
        TopLeftMenuPanel(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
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
                frequencyBands = uiState.frequencyBands,
                selectedBand = uiState.selectedBand,
                selectedChannelIndex = uiState.selectedChannelIndex,
                onChannelSelected = onChannelSelected,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 112.dp)
            )
        }
    }
}

@Composable
private fun TopLeftMenuPanel(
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
                                text = selectedReceiver,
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
                                        text = receiver,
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

@Composable
private fun FrequencyMatrixGridOverlay(
    frequencyBands: List<FrequencyBand>,
    selectedBand: String,
    selectedChannelIndex: Int,
    onChannelSelected: (band: String, channelIndex: Int, frequency: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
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
        Column(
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

                (1..8).forEach { ch ->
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
                    (1..8).forEach { ch ->
                        val frequency = frequencies.getOrNull(ch - 1) ?: 0
                        val isSelected = (bandName == selectedBand && ch == selectedChannelIndex)
                        val freqText = if (frequency > 0) frequency.toString() else ""

                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 26.dp)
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
