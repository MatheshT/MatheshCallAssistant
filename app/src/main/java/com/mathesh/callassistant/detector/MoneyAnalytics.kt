package com.mathesh.callassistant.detector

import com.mathesh.callassistant.data.MoneyTransactionEntity

data class MethodBreakdown(
    val method: String,
    val totalAmount: Double,
    val count: Int,
    val shareFraction: Float
)

data class MoneySummaryStats(
    val todayTotal: Double,
    val weekTotal: Double,
    val monthTotal: Double,
    val allTimeTotal: Double,
    val topSender: String?,
    val methodBreakdowns: List<MethodBreakdown>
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

        val topSender = inrTxns
            .groupBy { it.senderSource }
            .maxByOrNull { (_, list) -> list.sumOf { it.amount } }
            ?.key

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
            topSender = topSender,
            methodBreakdowns = breakdowns
        )
    }

    fun buildExportText(transactions: List<MoneyTransactionEntity>): String {
        if (transactions.isEmpty()) return "No money transactions recorded yet."
        val stats = computeStats(transactions)
        return buildString {
            appendLine("=== MATHESH CALL AI - MONEY CREDITS REPORT ===")
            appendLine("All-Time Total: ${MoneyReceivedParser.formatAmount(stats.allTimeTotal)}")
            appendLine("Last 7 Days: ${MoneyReceivedParser.formatAmount(stats.weekTotal)}")
            appendLine("Transactions: ${transactions.size}")
            appendLine()
            transactions.take(50).forEach { txn ->
                appendLine("• ${txn.formattedAmount} | ${txn.senderSource} | ${txn.paymentMethod}${if (!txn.referenceId.isNullOrBlank()) " | UTR:${txn.referenceId}" else ""}")
            }
        }
    }
}
