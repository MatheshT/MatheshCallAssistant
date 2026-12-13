package com.mathesh.callassistant.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.mathesh.callassistant.ui.components.BrutalButton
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
    var searchQuery by remember { mutableStateOf("") }
    var periodFilter by remember { mutableStateOf("ALL") } // ALL, TODAY, 7D, 30D
    var methodFilter by remember { mutableStateOf("ALL") }
    var selectedTxn by remember { mutableStateOf<MoneyTransactionEntity?>(null) }

    val stats = remember(transactions) { MoneyAnalytics.computeStats(transactions) }
    val availableMethods = remember(transactions) {
        listOf("ALL") + transactions.map { it.paymentMethod }.distinct()
    }

    val filteredTransactions = remember(transactions, searchQuery, periodFilter, methodFilter) {
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60L * 60L * 1000L
        val cutoff = when (periodFilter) {
            "TODAY" -> now - dayMs
            "7D" -> now - (7L * dayMs)
            "30D" -> now - (30L * dayMs)
            else -> 0L
        }
        val q = searchQuery.trim().lowercase()
        transactions.filter { txn ->
            val matchesTime = periodFilter == "ALL" || txn.timestamp >= cutoff
            val matchesMethod = methodFilter == "ALL" || txn.paymentMethod.equals(methodFilter, ignoreCase = true)
            val details = MoneyReceivedParser.extractDetails(txn.smsSender, txn.rawMessage, txn.paymentMethod)
            val matchesSearch = q.isEmpty() ||
                txn.senderSource.lowercase().contains(q) ||
                txn.paymentMethod.lowercase().contains(q) ||
                txn.smsSender.lowercase().contains(q) ||
                txn.rawMessage.lowercase().contains(q) ||
                details.bankName.lowercase().contains(q) ||
                (details.accountNumber?.lowercase()?.contains(q) == true) ||
                (txn.referenceId?.lowercase()?.contains(q) == true)
            matchesTime && matchesMethod && matchesSearch
        }
    }

    val filteredTotal = remember(filteredTransactions) {
        filteredTransactions.filter { it.currency == "INR" }.sumOf { it.amount }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Detailed Income Overview Card
        item {
            BrutalCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = BrutalLime
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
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
                            Text(
                                text = "30-DAY: ${MoneyReceivedParser.formatAmount(stats.monthTotal)}",
                                color = Color(0xFF111111),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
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
                            Text(
                                text = "AVG CREDIT: ${MoneyReceivedParser.formatAmount(stats.averageCredit)}",
                                color = Color(0xFF111111),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BrutalBadge(
                            text = "${stats.totalCount} CREDITS",
                            backgroundColor = Color.White
                        )
                        if (!stats.topSender.isNullOrBlank()) {
                            BrutalBadge(
                                text = "TOP PAYER: ${stats.topSender}",
                                backgroundColor = BrutalYellow
                            )
                        }
                        if (stats.highestAmount > 0.0) {
                            BrutalBadge(
                                text = "HIGHEST: ${MoneyReceivedParser.formatAmount(stats.highestAmount)}",
                                backgroundColor = BrutalCyan
                            )
                        }
                    }
                }
            }
        }

        // 2. Top Income Sources Card
        if (stats.senderBreakdowns.isNotEmpty()) {
            item {
                BrutalCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = palette.surface
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "TOP INCOME SOURCES",
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        stats.senderBreakdowns.forEach { senderItem ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${senderItem.sender} (${senderItem.count}x)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${MoneyReceivedParser.formatAmount(senderItem.totalAmount)} (${(senderItem.shareFraction * 100).toInt()}%)",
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
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(palette.surfaceAlt)
                                    .border(1.5.dp, palette.border, RoundedCornerShape(3.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(senderItem.shareFraction.coerceAtLeast(0.06f))
                                        .fillMaxHeight()
                                        .background(BrutalCyan)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }
        }

        // 3. Payment Rail Visual Bar Breakdown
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

        // 4. Search & Filters
        if (transactions.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search payer, bank, account, UTR or SMS...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("ALL" to "ALL", "TODAY" to "TODAY", "7D" to "7 DAYS", "30D" to "30 DAYS").forEach { (key, label) ->
                            val selected = periodFilter == key
                            BrutalCompactButton(
                                text = label,
                                onClick = { periodFilter = key },
                                containerColor = if (selected) BrutalYellow else palette.surfaceAlt,
                                contentColor = if (selected) Color(0xFF111111) else palette.textPrimary
                            )
                        }
                        availableMethods.drop(1).forEach { method ->
                            val selected = methodFilter == method
                            BrutalCompactButton(
                                text = method,
                                onClick = { methodFilter = if (selected) "ALL" else method },
                                containerColor = if (selected) BrutalCyan else palette.surfaceAlt,
                                contentColor = if (selected) Color(0xFF111111) else palette.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // 5. Action Row: Filtered Count/Sum + Share + Clear
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filteredTransactions.size} CREDITS (${MoneyReceivedParser.formatAmount(filteredTotal)})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = palette.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (transactions.isNotEmpty()) {
                        BrutalCompactButton(
                            text = "Share",
                            onClick = {
                                val report = MoneyAnalytics.buildExportText(filteredTransactions)
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, report)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Income Report"))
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

        if (filteredTransactions.isEmpty()) {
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
                            if (transactions.isEmpty()) "NO CREDITS RECORDED YET" else "NO MATCHING INCOME CREDITS",
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            if (transactions.isEmpty()) {
                                "GPay, PhonePe, Paytm, IMPS, NEFT & Bank credit SMS notifications appear here with full details."
                            } else {
                                "Try clearing search or period filters."
                            },
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(filteredTransactions, key = { it.id }) { txn ->
                MoneyTransactionCard(
                    txn = txn,
                    onClickDetails = { selectedTxn = txn },
                    onDelete = {
                        coroutineScope.launch(Dispatchers.IO) {
                            CallAssistantApp.instance.database.moneyTransactionDao().delete(txn)
                        }
                    }
                )
            }
        }
    }

    selectedTxn?.let { txn ->
        IncomeReceiptDialog(
            txn = txn,
            context = context,
            onDismiss = { selectedTxn = null }
        )
    }
}

@Composable
private fun MoneyTransactionCard(
    txn: MoneyTransactionEntity,
    onClickDetails: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalBrutalPalette.current
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
    val formattedTime = remember(txn.timestamp) { dateFormat.format(Date(txn.timestamp)) }
    val details = remember(txn.id, txn.rawMessage, txn.smsSender, txn.paymentMethod) {
        MoneyReceivedParser.extractDetails(txn.smsSender, txn.rawMessage, txn.paymentMethod)
    }

    BrutalCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClickDetails),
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
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!details.upiId.isNullOrBlank()) {
                            Text(
                                text = "UPI: ${details.upiId}",
                                color = palette.textSecondary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    BrutalBadge(text = txn.paymentMethod, backgroundColor = BrutalCyan)
                    Spacer(modifier = Modifier.height(4.dp))
                    BrutalBadge(text = details.category, backgroundColor = BrutalYellow)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(palette.surfaceAlt)
                    .border(1.5.dp, palette.border, RoundedCornerShape(5.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = buildString {
                        append("Bank: ${details.bankName}")
                        if (!details.accountNumber.isNullOrBlank()) {
                            append(" • A/c ${details.accountNumber}")
                        }
                    },
                    color = palette.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Time: $formattedTime • SMS: ${txn.smsSender}",
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
                if (!txn.referenceId.isNullOrBlank() || !details.availableBalance.isNullOrBlank()) {
                    Text(
                        text = buildString {
                            if (!txn.referenceId.isNullOrBlank()) append("UTR/Ref: ${txn.referenceId}")
                            if (!txn.referenceId.isNullOrBlank() && !details.availableBalance.isNullOrBlank()) append(" • ")
                            if (!details.availableBalance.isNullOrBlank()) append("Avl Bal: ${details.availableBalance}")
                        },
                        color = palette.textSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrutalCompactButton(
                    text = "Full Receipt",
                    onClick = onClickDetails,
                    containerColor = BrutalYellow,
                    icon = Icons.Default.Info
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Delete", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun IncomeReceiptDialog(
    txn: MoneyTransactionEntity,
    context: Context,
    onDismiss: () -> Unit
) {
    val palette = LocalBrutalPalette.current
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm:ss a", Locale.getDefault()) }
    val details = remember(txn.id) {
        MoneyReceivedParser.extractDetails(txn.smsSender, txn.rawMessage, txn.paymentMethod)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Column {
                BrutalBadge(text = details.category, backgroundColor = BrutalLime)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "+ ${txn.formattedAmount}",
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 24.sp,
                    color = palette.textPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                ReceiptDetailRow("Payer / Source", txn.senderSource, palette)
                if (!details.upiId.isNullOrBlank()) {
                    ReceiptDetailRow("UPI ID", details.upiId, palette)
                }
                ReceiptDetailRow("Bank / App", details.bankName, palette)
                if (!details.accountNumber.isNullOrBlank()) {
                    ReceiptDetailRow("Account", details.accountNumber, palette)
                }
                ReceiptDetailRow("Payment Rail", txn.paymentMethod, palette)
                if (!txn.referenceId.isNullOrBlank()) {
                    ReceiptDetailRow("UTR / Ref ID", txn.referenceId, palette)
                }
                if (!details.availableBalance.isNullOrBlank()) {
                    ReceiptDetailRow("Available Balance", details.availableBalance, palette)
                }
                ReceiptDetailRow("SMS Sender", txn.smsSender, palette)
                ReceiptDetailRow("Date & Time", dateFormat.format(Date(txn.timestamp)), palette)

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ORIGINAL SMS MESSAGE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = palette.textSecondary
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(5.dp))
                        .background(palette.surfaceAlt)
                        .border(1.5.dp, palette.border, RoundedCornerShape(5.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = txn.rawMessage,
                        fontSize = 11.sp,
                        color = palette.textPrimary
                    )
                }
            }
        },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        BrutalButton(
                            text = "Copy",
                            onClick = {
                                val text = MoneyAnalytics.buildSingleReceiptText(txn)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Income Receipt", text))
                                Toast.makeText(context, "Receipt copied", Toast.LENGTH_SHORT).show()
                            },
                            containerColor = BrutalYellow,
                            icon = Icons.Default.ContentCopy,
                            height = 38.dp
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        BrutalButton(
                            text = "Share",
                            onClick = {
                                val text = MoneyAnalytics.buildSingleReceiptText(txn)
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Income Receipt"))
                            },
                            containerColor = BrutalCyan,
                            icon = Icons.Default.Share,
                            height = 38.dp
                        )
                    }
                }
                BrutalCompactButton(
                    text = "Close",
                    onClick = onDismiss,
                    containerColor = palette.surfaceAlt,
                    contentColor = palette.textPrimary
                )
            }
        }
    )
}

@Composable
private fun ReceiptDetailRow(
    label: String,
    value: String,
    palette: BrutalPalette
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = palette.textSecondary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            fontSize = 11.sp,
            color = palette.textPrimary,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
