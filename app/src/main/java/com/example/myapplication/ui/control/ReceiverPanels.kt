package com.example.myapplication.ui.control

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.RedNeonPrimary
import com.example.myapplication.ui.theme.TacticalTheme
import com.example.myapplication.ui.theme.tacticalPanel

@Composable
internal fun ReceiverChannelPanel(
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

private val cellWidth = 44.dp
private val cellHeight = 26.dp
private val cellShape = RoundedCornerShape(4.dp)
private val cellBackground = Color(0x33161922)

private fun Modifier.frequencyCellSize() = size(width = cellWidth, height = cellHeight)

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
            .clip(cellShape)
            .background(cellBackground)
            .border(1.dp, RedNeonPrimary, cellShape),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (draft.isEmpty()) Text("МГц", style = style, color = RedNeonPrimary)
                inner()
            }
        },
    )
}

@Composable
internal fun FrequencyMatrixGridOverlay(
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
                            modifier = Modifier.size(width = cellWidth, height = 24.dp),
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
                            modifier = Modifier.size(width = 28.dp, height = cellHeight),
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
                                    .clip(cellShape)
                                    .background(
                                        if (isSelected) Color(0x99FF2A2A) else cellBackground
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 0.5.dp,
                                        color = if (isSelected) RedNeonPrimary else Color(0x40383E50),
                                        shape = cellShape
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
