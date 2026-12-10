package com.mathesh.callassistant.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_app_logo),
                    contentDescription = "App Logo",
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "${ownerName.uppercase()} CALL AI",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (isEnabled) "RECEPTIONIST • SHIELD • MONEY" else "SYSTEM PAUSED",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = palette.textSecondary
                    )
                }
            }

            // Chunky Brutalist ON/OFF Pill
            val toggleBg = if (isEnabled) BrutalLime else BrutalRed
            val shape = RoundedCornerShape(6.dp)
            Box(modifier = Modifier.padding(end = 3.dp, bottom = 3.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 3.dp, y = 3.dp)
                        .clip(shape)
                        .background(palette.shadow)
                )
                Box(
                    modifier = Modifier
                        .clip(shape)
                        .background(toggleBg)
                        .border(2.5.dp, palette.border, shape)
                        .clickable { onToggleEnabled(!isEnabled) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (isEnabled) "ON" else "OFF",
                        color = Color(0xFF111111),
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp
                    )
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
