package com.mathesh.callassistant.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.PhoneMissed
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathesh.callassistant.ui.theme.*

@Composable
fun StatsRow(
    totalCalls: Int,
    repliesCount: Int,
    spamCount: Int,
    formattedMoneyTotal: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatCard(
            title = "Missed",
            value = totalCalls.toString(),
            icon = Icons.AutoMirrored.Filled.PhoneMissed,
            accentColor = BrandBlue,
            modifier = Modifier.weight(1f)
        )
        StatCard(
            title = "Replies",
            value = repliesCount.toString(),
            icon = Icons.AutoMirrored.Filled.Chat,
            accentColor = EmeraldGreen,
            modifier = Modifier.weight(1f)
        )
        StatCard(
            title = "Spam",
            value = spamCount.toString(),
            icon = Icons.Default.Shield,
            accentColor = CoralRed,
            modifier = Modifier.weight(1f)
        )
        StatCard(
            title = "Money In",
            value = formattedMoneyTotal,
            icon = Icons.Default.AccountBalanceWallet,
            accentColor = AccentAmber,
            modifier = Modifier.weight(1.25f)
        )
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                fontSize = 10.sp,
                color = TextMuted,
                maxLines = 1
            )
        }
    }
}
