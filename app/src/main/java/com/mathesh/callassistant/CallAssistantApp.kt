package com.mathesh.callassistant

import android.app.Application
import com.mathesh.callassistant.data.AppDatabase
import com.mathesh.callassistant.detector.MoneyReceivedParser
import com.mathesh.callassistant.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CallAssistantApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
        // Initialize notification channels
        NotificationHelper.createNotificationChannels(this)
        repairMiscountedTransactions()
    }

    private fun repairMiscountedTransactions() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = database.moneyTransactionDao()
                val existing = dao.getAllTransactionsSync()
                existing.forEach { txn ->
                    val reparsed = MoneyReceivedParser.parse(txn.smsSender, txn.rawMessage)
                    if (reparsed.isMoneyReceived &&
                        reparsed.amount > txn.amount &&
                        kotlin.math.abs(reparsed.amount - txn.amount) > 0.01
                    ) {
                        dao.update(
                            txn.copy(
                                amount = reparsed.amount,
                                formattedAmount = reparsed.formattedAmount,
                                currency = reparsed.currency
                            )
                        )
                    }
                }
            } catch (_: Exception) {}
        }
    }

    companion object {
        lateinit var instance: CallAssistantApp
            private set
    }
}
