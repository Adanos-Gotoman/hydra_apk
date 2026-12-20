package com.example.myapplication.ui.settings

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.ui.theme.RedNeonPrimary
import com.example.myapplication.ui.theme.TacticalTheme
import com.example.myapplication.ui.theme.tacticalPanel

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf("Блок ПРД") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TacticalTheme.colors.viewportBackground)
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Back Button
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .tacticalPanel(
                            backgroundColor = TacticalTheme.colors.panelBackground,
                            borderColor = TacticalTheme.colors.redNeonBorder,
                            borderWidth = 1.dp,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { (context as? Activity)?.finish() }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = RedNeonPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "НАЗАД",
                            color = TacticalTheme.colors.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                }

                // Title
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings Title",
                        tint = RedNeonPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "НАСТРОЙКИ НСУ",
                        color = TacticalTheme.colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                }

                Spacer(modifier = Modifier.width(80.dp))
            }

            // Main Content: Split into Sidebar Menu (Left) and Settings Details (Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left Sidebar Menu (Permanent)
                SettingsSidebar(
                    selectedCategory = selectedCategory,
                    onCategorySelected = { selectedCategory = it },
                    modifier = Modifier
                        .width(200.dp)
                        .fillMaxHeight()
                )

                // Right Panel (Settings Details)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    when (selectedCategory) {
                        "Блок ПРД" -> TransmitterBlockSettingsPanel(modifier = Modifier.fillMaxSize())
                        else -> PlaceholderSettingsPanel(categoryName = selectedCategory, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSidebar(
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val categories = listOf(
        Pair("Блок ПРД", Icons.Rounded.Radio),
        Pair("Блок ПРМ", Icons.Rounded.Tune),
        Pair("Общие настройки", Icons.Rounded.Settings)
    )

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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "КАТЕГОРИИ",
                color = TacticalTheme.colors.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            categories.forEach { (name, icon) ->
                val isSelected = (name == selectedCategory)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isSelected) Color(0xCCFF2A2A) else Color(0x40161823)
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) RedNeonPrimary else Color(0xFF383E50),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable { onCategorySelected(name) }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = name,
                            tint = if (isSelected) Color.White else TacticalTheme.colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = name,
                            color = if (isSelected) Color.White else TacticalTheme.colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransmitterBlockSettingsPanel(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    // State for Transmitter Selector Header
    var selectedTransmitter by remember { mutableStateOf("ПРД-1") }
    val transmitterOptions = listOf("ПРД-1", "ПРД-2", "ПРД-3")
    var isTransmitterDropdownExpanded by remember { mutableStateOf(false) }

    // State for Settings List
    var transmitterType by remember { mutableStateOf("HappyModel ES900 TX") }
    val transmitterTypeOptions = listOf("HappyModel ES900 TX", "ExpressLRS 900MHz", "Custom TX Module")
    var isTypeDropdownExpanded by remember { mutableStateOf(false) }

    var frequencyDomain by remember { mutableStateOf("") }
    var frequencyDomainOptions by remember {
        mutableStateOf(listOf("868 MHz ISM", "915 MHz FCC", "2.4 GHz Global"))
    }
    var isDomainDropdownExpanded by remember { mutableStateOf(false) }

    var minFreqInput by remember { mutableStateOf("") }
    var maxFreqInput by remember { mutableStateOf("") }

    var packetRate by remember { mutableStateOf("200 Hz") }
    val packetRateOptions = listOf("50 Hz", "100 Hz", "200 Hz", "500 Hz", "F1000")
    var isRateDropdownExpanded by remember { mutableStateOf(false) }

    var powerMw by remember { mutableStateOf("250 мВт") }
    val powerMwOptions = listOf("10 мВт", "25 мВт", "50 мВт", "100 мВт", "250 мВт", "500 мВт", "1000 мВт")
    var isPowerDropdownExpanded by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .tacticalPanel(
                backgroundColor = TacticalTheme.colors.panelBackground,
                borderColor = TacticalTheme.colors.redNeonBorder,
                borderWidth = 1.dp,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Title + Transmitter Selector Dropdown Button (ПРД-1, ПРД-2, ПРД-3)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "НАСТРОЙКИ БЛОКА ПЕРЕДАЧИ",
                    color = RedNeonPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                // Transmitter Selector Dropdown Button (ПРД-1, ПРД-2, ПРД-3)
                Box {
                    Box(
                        modifier = Modifier
                            .width(130.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x99FF2A2A))
                            .border(1.5.dp, RedNeonPrimary, RoundedCornerShape(6.dp))
                            .clickable { isTransmitterDropdownExpanded = !isTransmitterDropdownExpanded }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedTransmitter,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = "Select Transmitter",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = isTransmitterDropdownExpanded,
                        onDismissRequest = { isTransmitterDropdownExpanded = false },
                        modifier = Modifier
                            .background(Color(0xFF161823))
                            .border(1.dp, TacticalTheme.colors.redNeonBorder, RoundedCornerShape(6.dp))
                    ) {
                        transmitterOptions.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option,
                                        color = if (option == selectedTransmitter) RedNeonPrimary else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = if (option == selectedTransmitter) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    selectedTransmitter = option
                                    isTransmitterDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0x33FF2A2A))
            )

            // Split View: Single Column Settings List (Left) & Clean Antenna Photo Block Container (Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // LEFT SIDE: Single Column Settings List
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1. Тип передатчика
                    SettingsDropdownField(
                        label = "1. Тип передатчика",
                        selectedValue = transmitterType,
                        options = transmitterTypeOptions,
                        isExpanded = isTypeDropdownExpanded,
                        onToggleExpand = { isTypeDropdownExpanded = it },
                        onOptionSelected = { transmitterType = it }
                    )

                    // 2. Диапазон частот (Framed Box with Subtitle Caption & Spacious Internal Margins)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "2. Диапазон частот",
                            color = TacticalTheme.colors.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x25161823))
                                .border(1.dp, Color(0xFF383E50), RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                // Subtitle Caption inside the framed box
                                Text(
                                    text = "выберите стандартные домены производителя или дополните своими",
                                    color = TacticalTheme.colors.textMuted,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // LEFT HALF: Half-width Dropdown field
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(40.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0x40161823))
                                                    .border(1.dp, Color(0xFF383E50), RoundedCornerShape(6.dp))
                                                    .clickable { isDomainDropdownExpanded = !isDomainDropdownExpanded }
                                                    .padding(horizontal = 8.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = frequencyDomain.ifEmpty { "выбрать из списка" },
                                                        color = if (frequencyDomain.isEmpty()) TacticalTheme.colors.textMuted else TacticalTheme.colors.textPrimary,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Rounded.ArrowDropDown,
                                                        contentDescription = "Domain Select",
                                                        tint = TacticalTheme.colors.textSecondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }

                                            DropdownMenu(
                                                expanded = isDomainDropdownExpanded,
                                                onDismissRequest = { isDomainDropdownExpanded = false },
                                                modifier = Modifier
                                                    .background(Color(0xFF161823))
                                                    .border(1.dp, TacticalTheme.colors.redNeonBorder, RoundedCornerShape(6.dp))
                                            ) {
                                                frequencyDomainOptions.forEach { option ->
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                text = option,
                                                                color = if (option == frequencyDomain) RedNeonPrimary else Color.White,
                                                                fontSize = 11.sp,
                                                                fontWeight = if (option == frequencyDomain) FontWeight.Bold else FontWeight.Normal
                                                            )
                                                        },
                                                        onClick = {
                                                            frequencyDomain = option
                                                            isDomainDropdownExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // RIGHT HALF: Two Text Fields with "МГц" on right edge + "Добавить" Button
                                    Row(
                                        modifier = Modifier.weight(1.3f),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = minFreqInput,
                                            onValueChange = { minFreqInput = it },
                                            placeholder = {
                                                Text("Мин", fontSize = 9.sp, color = TacticalTheme.colors.textMuted)
                                            },
                                            suffix = {
                                                Text("МГц", fontSize = 9.sp, color = TacticalTheme.colors.textMuted, fontWeight = FontWeight.Bold)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp),
                                            singleLine = true,
                                            shape = RoundedCornerShape(6.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = TacticalTheme.colors.textPrimary,
                                                focusedBorderColor = RedNeonPrimary,
                                                unfocusedBorderColor = Color(0xFF383E50),
                                                focusedContainerColor = Color(0x40161823),
                                                unfocusedContainerColor = Color(0x40161823)
                                            )
                                        )

                                        OutlinedTextField(
                                            value = maxFreqInput,
                                            onValueChange = { maxFreqInput = it },
                                            placeholder = {
                                                Text("Макс", fontSize = 9.sp, color = TacticalTheme.colors.textMuted)
                                            },
                                            suffix = {
                                                Text("МГц", fontSize = 9.sp, color = TacticalTheme.colors.textMuted, fontWeight = FontWeight.Bold)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp),
                                            singleLine = true,
                                            shape = RoundedCornerShape(6.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = TacticalTheme.colors.textPrimary,
                                                focusedBorderColor = RedNeonPrimary,
                                                unfocusedBorderColor = Color(0xFF383E50),
                                                focusedContainerColor = Color(0x40161823),
                                                unfocusedContainerColor = Color(0x40161823)
                                            )
                                        )

                                        Box(
                                            modifier = Modifier
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xCCFF2A2A))
                                                .border(1.dp, RedNeonPrimary, RoundedCornerShape(6.dp))
                                                .clickable {
                                                    if (minFreqInput.isNotBlank() && maxFreqInput.isNotBlank()) {
                                                        val newDomain = "${minFreqInput.trim()} - ${maxFreqInput.trim()} МГц"
                                                        if (!frequencyDomainOptions.contains(newDomain)) {
                                                            frequencyDomainOptions = frequencyDomainOptions + newDomain
                                                        }
                                                        frequencyDomain = newDomain
                                                        minFreqInput = ""
                                                        maxFreqInput = ""
                                                        Toast.makeText(context, "частоты добавлены", Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        Toast.makeText(context, "Заполните оба поля частот", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                                .padding(horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Добавить",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Packet rate
                    SettingsDropdownField(
                        label = "3. Packet rate",
                        selectedValue = packetRate,
                        options = packetRateOptions,
                        isExpanded = isRateDropdownExpanded,
                        onToggleExpand = { isRateDropdownExpanded = it },
                        onOptionSelected = { packetRate = it }
                    )

                    // 4. Мощность (мВт)
                    SettingsDropdownField(
                        label = "4. Мощность (мВт)",
                        selectedValue = powerMw,
                        options = powerMwOptions,
                        isExpanded = isPowerDropdownExpanded,
                        onToggleExpand = { isPowerDropdownExpanded = it },
                        onOptionSelected = { powerMw = it }
                    )

                    // 5. Биндфраза (Non-editable / Read-only Field)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "5. Биндфраза",
                            color = TacticalTheme.colors.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0x33251618))
                                .border(1.dp, Color(0x80FF2A2A), RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Locked",
                                    tint = RedNeonPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "в разработке",
                                    color = Color(0xFFFF9999),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Noticeable vertical gap after Bindphrase before WiFi button
                    Spacer(modifier = Modifier.height(10.dp))

                    // 6. WiFi Connectivity Button (Moved after Bindphrase with noticeable gap)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x33161922))
                            .border(1.dp, Color(0xFF383E50), RoundedCornerShape(6.dp))
                            .clickable {
                                Toast.makeText(context, "WiFi Connectivity: Подключение...", Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = "WiFi",
                                tint = RedNeonPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "WiFi Connectivity",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Slight margin between WiFi button and Save button
                    Spacer(modifier = Modifier.height(4.dp))

                    // 7. Кнопка Сохранить (With slight top margin from WiFi button)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xCCFF2A2A))
                            .border(1.5.dp, RedNeonPrimary, RoundedCornerShape(6.dp))
                            .clickable {
                                Toast.makeText(context, "Настройки $selectedTransmitter сохранены!", Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Save",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Сохранить",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // RIGHT SIDE: Clean Empty Antenna Photo Container
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight()
                        .tacticalPanel(
                            backgroundColor = TacticalTheme.colors.panelBackground,
                            borderColor = TacticalTheme.colors.redNeonBorder,
                            borderWidth = 1.dp,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(10.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Title Header
                        Text(
                            text = "СХЕМА ПОДКЛЮЧЕНИЯ ПРД - УМ",
                            color = RedNeonPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        // Clean Empty Antenna Photo Container Slot (R.drawable.placeholder)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x40161823))
                                .border(1.dp, Color(0xFF383E50), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.placeholder),
                                contentDescription = "Antenna Hardware Photo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsDropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    isExpanded: Boolean,
    onToggleExpand: (Boolean) -> Unit,
    onOptionSelected: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            color = TacticalTheme.colors.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
        Box {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0x40161823))
                    .border(1.dp, Color(0xFF383E50), RoundedCornerShape(6.dp))
                    .clickable { onToggleExpand(!isExpanded) }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedValue,
                        color = TacticalTheme.colors.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = label,
                        tint = TacticalTheme.colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = isExpanded,
                onDismissRequest = { onToggleExpand(false) },
                modifier = Modifier
                    .background(Color(0xFF161823))
                    .border(1.dp, TacticalTheme.colors.redNeonBorder, RoundedCornerShape(6.dp))
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                color = if (option == selectedValue) RedNeonPrimary else Color.White,
                                fontSize = 11.sp,
                                fontWeight = if (option == selectedValue) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            onOptionSelected(option)
                            onToggleExpand(false)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaceholderSettingsPanel(
    categoryName: String,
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
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "РАЗДЕЛ: $categoryName",
            color = TacticalTheme.colors.textSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
    }
}

@Preview(
    name = "Settings Screen Landscape Preview",
    device = "spec:width=1280dp,height=720dp,orientation=landscape",
    showBackground = true
)
@Composable
fun SettingsScreenPreview() {
    MyApplicationTheme {
        SettingsScreen()
    }
}
