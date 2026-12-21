package com.example.myapplication.ui.control

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.RedNeonPrimary
import com.example.myapplication.ui.theme.TacticalTheme
import com.example.myapplication.ui.theme.tacticalPanel
import kotlin.math.roundToInt

@Composable
internal fun PowerControlPanel(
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
internal fun TransmitterControlPanel(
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
