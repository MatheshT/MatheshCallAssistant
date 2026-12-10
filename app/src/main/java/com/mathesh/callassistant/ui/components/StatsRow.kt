package com.mathesh.callassistant.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathesh.callassistant.ui.theme.*

@Composable
fun StatsRow(
    totalCalls: Int,
    urgentCount: Int,
    spamCount: Int,
    formattedMoneyTotal: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BrutalStatTile(
            label = "CALLS",
            value = totalCalls.toString(),
            bgColor = BrutalCyan,
            modifier = Modifier.weight(1f)
        )
        BrutalStatTile(
            label = "URGENT",
            value = urgentCount.toString(),
            bgColor = BrutalYellow,
            modifier = Modifier.weight(1f)
        )
        BrutalStatTile(
            label = "SPAM",
            value = spamCount.toString(),
            bgColor = BrutalRed,
            modifier = Modifier.weight(1f)
        )
        BrutalStatTile(
            label = "MONEY",
            value = formattedMoneyTotal,
            bgColor = BrutalLime,
            modifier = Modifier.weight(1.3f)
        )
    }
}

@Composable
private fun BrutalStatTile(
    label: String,
    value: String,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    BrutalCard(
        modifier = modifier,
        backgroundColor = bgColor,
        shadowOffset = 3.dp,
        cornerRadius = 6.dp,
        borderWidth = 2.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
            Text(
                text = label,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF111111),
                maxLines = 1
            )
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF111111),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
