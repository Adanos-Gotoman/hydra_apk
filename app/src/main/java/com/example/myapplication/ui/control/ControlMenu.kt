package com.example.myapplication.ui.control

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.SettingsActivity
import com.example.myapplication.ui.theme.RedNeonPrimary
import com.example.myapplication.ui.theme.TacticalTheme
import com.example.myapplication.ui.theme.tacticalPanel

@Composable
internal fun TopLeftMenuPanel(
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
