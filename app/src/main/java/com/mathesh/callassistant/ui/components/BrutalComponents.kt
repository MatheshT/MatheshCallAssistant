package com.mathesh.callassistant.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathesh.callassistant.ui.theme.LocalBrutalPalette

@Composable
fun BrutalCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = LocalBrutalPalette.current.surface,
    shadowOffset: Dp = 4.dp,
    cornerRadius: Dp = 6.dp,
    borderWidth: Dp = 2.5.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalBrutalPalette.current
    val shape = RoundedCornerShape(cornerRadius)

    Box(modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset)) {
        // Hard solid offset shadow
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .clip(shape)
                .background(palette.shadow)
        )
        // Sharp bordered foreground card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(backgroundColor)
                .border(BorderStroke(borderWidth, palette.border), shape),
            content = content
        )
    }
}

@Composable
fun BrutalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color,
    contentColor: Color = Color(0xFF111111),
    icon: ImageVector? = null,
    height: Dp = 42.dp
) {
    val palette = LocalBrutalPalette.current
    val shape = RoundedCornerShape(6.dp)

    Box(modifier = modifier.padding(end = 3.dp, bottom = 3.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(shape)
                .background(palette.shadow)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(shape)
                .background(containerColor)
                .border(2.dp, palette.border, shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text.uppercase(),
                color = contentColor,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun BrutalCompactButton(
    text: String,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color = Color(0xFF111111),
    icon: ImageVector? = null
) {
    val palette = LocalBrutalPalette.current
    val shape = RoundedCornerShape(5.dp)

    Row(
        modifier = Modifier
            .clip(shape)
            .background(containerColor)
            .border(2.dp, palette.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = text.uppercase(),
            color = contentColor,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
    }
}

@Composable
fun BrutalBadge(
    text: String,
    backgroundColor: Color,
    contentColor: Color = Color(0xFF111111),
    modifier: Modifier = Modifier
) {
    val palette = LocalBrutalPalette.current
    val shape = RoundedCornerShape(4.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .border(1.5.dp, palette.border, shape)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text.uppercase(),
            color = contentColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun BrutalSectionHeader(
    title: String,
    accentColor: Color,
    icon: ImageVector
) {
    val palette = LocalBrutalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(accentColor)
                .border(2.dp, palette.border, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title.uppercase(),
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            fontSize = 14.sp,
            color = palette.textPrimary
        )
    }
}
