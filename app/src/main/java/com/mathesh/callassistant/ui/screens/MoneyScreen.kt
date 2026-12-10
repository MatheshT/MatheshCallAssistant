package com.mathesh.callassistant.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.data.MoneyTransactionEntity
import com.mathesh.callassistant.detector.MoneyAnalytics
import com.mathesh.callassistant.detector.MoneyReceivedParser
import com.mathesh.callassistant.ui.components.BrutalBadge
import com.mathesh.callassistant.ui.components.BrutalCard
import com.mathesh.callassistant.ui.components.BrutalCompactButton
import com.mathesh.callassistant.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MoneyScreen(
    transactions: List<MoneyTransactionEntity>,
    todayTotalInr: Double,
    allTimeTotalInr: Double,
    context: Context
) {
    val palette = LocalBrutalPalette.current
    val coroutineScope = rememberCoroutineScope()
    val stats = remember(transactions) { MoneyAnalytics.computeStats(transactions) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Big Brutalist Money Summary Box
        item {
            BrutalCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = BrutalLime
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TODAY RECEIVED",
                                color = Color(0xFF111111),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = MoneyReceivedParser.formatAmount(todayTotalInr),
                                color = Color(0xFF111111),
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "7-DAY: ${MoneyReceivedParser.formatAmount(stats.weekTotal)}",
                                color = Color(0xFF111111),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "ALL-TIME: ${MoneyReceivedParser.formatAmount(allTimeTotalInr)}",
                                color = Color(0xFF111111),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    if (!stats.topSender.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        BrutalBadge(
                            text = "TOP SENDER: ${stats.topSender}",
                            backgroundColor = BrutalYellow
                        )
                    }
                }
            }
        }

        // Payment Method Visual Bar Breakdown
        if (stats.methodBreakdowns.isNotEmpty()) {
            item {
                BrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = palette.surface
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "PAYMENT RAIL BREAKDOWN",
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        stats.methodBreakdowns.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${item.method} (${item.count}x)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = MoneyReceivedParser.formatAmount(item.totalAmount),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(palette.surfaceAlt)
                                    .border(1.5.dp, palette.border, RoundedCornerShape(3.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(item.shareFraction.coerceAtLeast(0.06f))
                                        .fillMaxHeight()
                                        .background(BrutalYellow)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }
        }

        // Action Row: Share Export + Clear
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${transactions.size} CREDITS LOGGED",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = palette.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (transactions.isNotEmpty()) {
                        BrutalCompactButton(
                            text = "Share",
                            onClick = {
                                val report = MoneyAnalytics.buildExportText(transactions)
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, report)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Money Report"))
                            },
                            containerColor = BrutalCyan,
                            icon = Icons.Default.Share
                        )
                        BrutalCompactButton(
                            text = "Clear",
                            onClick = {
                                coroutineScope.launch(Dispatchers.IO) {
                                    CallAssistantApp.instance.database.moneyTransactionDao().clearAll()
                                }
                                Toast.makeText(context, "Cleared money history", Toast.LENGTH_SHORT).show()
                            },
                            containerColor = BrutalYellow
                        )
                    }
                }
            }
        }

        if (transactions.isEmpty()) {
            item {
                BrutalCard(backgroundColor = palette.surface) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "NO CREDITS RECORDED YET",
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "GPay, PhonePe, Paytm, IMPS, NEFT & Bank credit SMS notifications appear here automatically.",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(transactions, key = { it.id }) { txn ->
                MoneyTransactionCard(
                    txn = txn,
                    onDelete = {
                        coroutineScope.launch(Dispatchers.IO) {
                            CallAssistantApp.instance.database.moneyTransactionDao().delete(txn)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MoneyTransactionCard(
    txn: MoneyTransactionEntity,
    onDelete: () -> Unit
) {
    val palette = LocalBrutalPalette.current
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val formattedTime = remember(txn.timestamp) { dateFormat.format(Date(txn.timestamp)) }

    BrutalCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = palette.surface
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(BrutalLime)
                            .border(2.dp, palette.border, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.ArrowDownward,
                            contentDescription = null,
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "+ ${txn.formattedAmount}",
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = palette.textPrimary,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "FROM: ${txn.senderSource}",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    BrutalBadge(text = txn.paymentMethod, backgroundColor = BrutalCyan)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formattedTime,
                        color = palette.textSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        append("SMS: ${txn.smsSender}")
                        if (!txn.referenceId.isNullOrBlank()) {
                            append(" • UTR: ${txn.referenceId}")
                        }
                    },
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(22.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Delete", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}
