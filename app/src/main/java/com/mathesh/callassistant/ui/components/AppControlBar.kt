package com.mathesh.callassistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathesh.callassistant.ui.theme.*

@Composable
fun AppControlBar(
    isRunning: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRequestReset: () -> Unit
) {
    val palette = LocalBrutalPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isRunning) BrutalLime else BrutalRed)
                    .border(2.dp, palette.border, RoundedCornerShape(4.dp))
                    .padding(horizontal = 7.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (isRunning) "RUNNING" else "STOPPED",
                    color = Color(0xFF111111),
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            BrutalCompactButton(
                text = "START",
                onClick = onStart,
                containerColor = if (isRunning) palette.surfaceAlt else BrutalLime,
                contentColor = if (isRunning) palette.textSecondary else Color(0xFF111111),
                icon = Icons.Default.PlayArrow
            )

            BrutalCompactButton(
                text = "STOP",
                onClick = onStop,
                containerColor = if (!isRunning) palette.surfaceAlt else BrutalRed,
                contentColor = if (!isRunning) palette.textSecondary else Color(0xFF111111),
                icon = Icons.Default.Stop
            )

            BrutalCompactButton(
                text = "RESET",
                onClick = onRequestReset,
                containerColor = BrutalYellow,
                contentColor = Color(0xFF111111),
                icon = Icons.Default.Refresh
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(palette.border)
        )
    }
}

@Composable
fun ResetConfirmationDialog(
    onDismiss: () -> Unit,
    onResetSettingsOnly: () -> Unit,
    onFullFactoryReset: () -> Unit
) {
    val palette = LocalBrutalPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Text(
                text = "RESET RINGMIND?",
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = palette.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Choose how you want to reset the app:",
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "• Reset Settings Only: Restores default settings & restarts monitor while keeping your VIP list, Sound Schedules, Spam Rules & History.",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = "• Full Factory Reset: Restores defaults AND wipes all VIP contacts, Sound Schedules, Spam Rules, Call Logs & Money History.",
                    color = BrutalRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                BrutalButton(
                    text = "Reset Settings Only",
                    onClick = onResetSettingsOnly,
                    containerColor = BrutalYellow,
                    icon = Icons.Default.Refresh
                )
                BrutalButton(
                    text = "Full Factory Reset (Wipe All)",
                    onClick = onFullFactoryReset,
                    containerColor = BrutalRed,
                    icon = Icons.Default.Stop
                )
                BrutalCompactButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    containerColor = palette.surfaceAlt,
                    contentColor = palette.textPrimary
                )
            }
        }
    )
}
