package com.mathesh.callassistant.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathesh.callassistant.R
import com.mathesh.callassistant.ui.theme.*

@Composable
fun AppHeader(
    isEnabled: Boolean,
    ownerName: String,
    isSimulatorOpen: Boolean = false,
    isSchedulerOpen: Boolean = false,
    onOpenSimulator: () -> Unit = {},
    onOpenScheduler: () -> Unit = {},
    onToggleEnabled: (Boolean) -> Unit
) {
    val palette = LocalBrutalPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.canvas)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Image(
                    painter = painterResource(id = R.drawable.ic_app_logo),
                    contentDescription = "App Logo",
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "${ownerName.uppercase()} POWER HOUSE",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (isEnabled) "VIP • JARVIS • SHIELD • MONEY" else "SYSTEM PAUSED",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = palette.textSecondary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (isSchedulerOpen) BrutalYellow else BrutalCyan)
                        .border(2.dp, palette.border, RoundedCornerShape(5.dp))
                        .clickable(onClick = onOpenScheduler),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Alarm,
                        contentDescription = "Sound Alarm Scheduler",
                        tint = Color(0xFF111111),
                        modifier = Modifier.size(17.dp)
                    )
                }

                BrutalCompactButton(
                    text = if (isSimulatorOpen) "CLOSE" else "TEST",
                    onClick = onOpenSimulator,
                    containerColor = if (isSimulatorOpen) BrutalYellow else BrutalOrange
                )

                val toggleBg = if (isEnabled) BrutalLime else BrutalRed
                val shape = RoundedCornerShape(6.dp)
                Box(modifier = Modifier.padding(end = 2.dp, bottom = 2.dp)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 2.dp, y = 2.dp)
                            .clip(shape)
                            .background(palette.shadow)
                    )
                    Box(
                        modifier = Modifier
                            .clip(shape)
                            .background(toggleBg)
                            .border(2.5.dp, palette.border, shape)
                            .clickable { onToggleEnabled(!isEnabled) }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isEnabled) "ON" else "OFF",
                            color = Color(0xFF111111),
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(palette.border)
        )
    }
}
