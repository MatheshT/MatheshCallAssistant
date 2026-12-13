package com.mathesh.callassistant.detector

import com.mathesh.callassistant.data.MoneyTransactionEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MethodBreakdown(
    val method: String,
    val totalAmount: Double,
    val count: Int,
    val shareFraction: Float
)

data class SenderBreakdown(
    val sender: String,
    val totalAmount: Double,
    val count: Int,
    val shareFraction: Float
)

data class MoneySummaryStats(
    val todayTotal: Double,
    val weekTotal: Double,
    val monthTotal: Double,
    val allTimeTotal: Double,
    val totalCount: Int,
    val averageCredit: Double,
    val highestAmount: Double,
    val highestSender: String?,
    val topSender: String?,
    val methodBreakdowns: List<MethodBreakdown>,
    val senderBreakdowns: List<SenderBreakdown>
)

object MoneyAnalytics {

    fun computeStats(
        transactions: List<MoneyTransactionEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): MoneySummaryStats {
        val inrTxns = transactions.filter { it.currency == "INR" }
        val dayMs = 24L * 60L * 60L * 1000L
        val todayCutoff = nowMillis - dayMs
        val weekCutoff = nowMillis - (7L * dayMs)
        val monthCutoff = nowMillis - (30L * dayMs)

        val todayTotal = inrTxns.filter { it.timestamp >= todayCutoff }.sumOf { it.amount }
        val weekTotal = inrTxns.filter { it.timestamp >= weekCutoff }.sumOf { it.amount }
        val monthTotal = inrTxns.filter { it.timestamp >= monthCutoff }.sumOf { it.amount }
        val allTimeTotal = inrTxns.sumOf { it.amount }
        val averageCredit = if (inrTxns.isNotEmpty()) allTimeTotal / inrTxns.size else 0.0
        val highestTxn = inrTxns.maxByOrNull { it.amount }

        val senderGroups = inrTxns
            .groupBy { it.senderSource }
            .map { (sender, list) ->
                val sum = list.sumOf { it.amount }
                SenderBreakdown(
                    sender = sender,
                    totalAmount = sum,
                    count = list.size,
                    shareFraction = if (allTimeTotal > 0.0) (sum / allTimeTotal).toFloat().coerceIn(0f, 1f) else 0f
                )
            }
            .sortedByDescending { it.totalAmount }

        val topSender = senderGroups.firstOrNull()?.sender

        val breakdowns = inrTxns
            .groupBy { it.paymentMethod }
            .map { (method, list) ->
                val sum = list.sumOf { it.amount }
                MethodBreakdown(
                    method = method,
                    totalAmount = sum,
                    count = list.size,
                    shareFraction = if (allTimeTotal > 0.0) (sum / allTimeTotal).toFloat().coerceIn(0f, 1f) else 0f
                )
            }
            .sortedByDescending { it.totalAmount }

        return MoneySummaryStats(
            todayTotal = todayTotal,
            weekTotal = weekTotal,
            monthTotal = monthTotal,
            allTimeTotal = allTimeTotal,
            totalCount = inrTxns.size,
            averageCredit = averageCredit,
            highestAmount = highestTxn?.amount ?: 0.0,
            highestSender = highestTxn?.senderSource,
            topSender = topSender,
            methodBreakdowns = breakdowns,
            senderBreakdowns = senderGroups.take(5)
        )
    }

    fun buildSingleReceiptText(txn: MoneyTransactionEntity): String {
        val df = SimpleDateFormat("dd MMM yyyy, hh:mm:ss a", Locale.getDefault())
        val details = MoneyReceivedParser.extractDetails(txn.smsSender, txn.rawMessage, txn.paymentMethod)
        return buildString {
            appendLine("=== RINGMIND INCOME RECEIPT ===")
            appendLine("Amount: ${txn.formattedAmount} (${txn.currency})")
            appendLine("Category: ${details.category}")
            appendLine("From: ${txn.senderSource}")
            if (!details.upiId.isNullOrBlank()) appendLine("UPI ID: ${details.upiId}")
            appendLine("Bank / App: ${details.bankName}")
            if (!details.accountNumber.isNullOrBlank()) appendLine("Account: ${details.accountNumber}")
            appendLine("Method: ${txn.paymentMethod}")
            if (!txn.referenceId.isNullOrBlank()) appendLine("UTR / Ref: ${txn.referenceId}")
            if (!details.availableBalance.isNullOrBlank()) appendLine("Available Bal: ${details.availableBalance}")
            appendLine("Time: ${df.format(Date(txn.timestamp))}")
            appendLine("SMS Sender: ${txn.smsSender}")
            appendLine("SMS Body: ${txn.rawMessage}")
        }
    }

    fun buildExportText(transactions: List<MoneyTransactionEntity>): String {
        if (transactions.isEmpty()) return "No money transactions recorded yet."
        val stats = computeStats(transactions)
        val df = SimpleDateFormat("dd MMM yy hh:mm a", Locale.getDefault())
        return buildString {
            appendLine("=== RINGMIND - DETAILED INCOME REPORT ===")
            appendLine("All-Time Total: ${MoneyReceivedParser.formatAmount(stats.allTimeTotal)} (${stats.totalCount} credits)")
            appendLine("Last 30 Days: ${MoneyReceivedParser.formatAmount(stats.monthTotal)}")
            appendLine("Last 7 Days: ${MoneyReceivedParser.formatAmount(stats.weekTotal)}")
            appendLine("Average Credit: ${MoneyReceivedParser.formatAmount(stats.averageCredit)}")
            if (stats.highestSender != null) {
                appendLine("Highest Credit: ${MoneyReceivedParser.formatAmount(stats.highestAmount)} (${stats.highestSender})")
            }
            appendLine()
            transactions.take(50).forEach { txn ->
                val d = MoneyReceivedParser.extractDetails(txn.smsSender, txn.rawMessage, txn.paymentMethod)
                val acct = d.accountNumber?.let { " | A/c:$it" } ?: ""
                val utr = txn.referenceId?.let { " | UTR:$it" } ?: ""
                appendLine("• [${df.format(Date(txn.timestamp))}] ${txn.formattedAmount} | ${txn.senderSource} | ${d.bankName}$acct | ${txn.paymentMethod}$utr")
            }
        }
    }
}
