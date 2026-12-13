package com.mathesh.callassistant.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.mathesh.callassistant.MainActivity
import com.mathesh.callassistant.R
import com.mathesh.callassistant.detector.PhoneNumberUtils

object NotificationHelper {

    private const val CHANNEL_ID_REPLIES = "caller_replies_channel"
    private const val CHANNEL_NAME_REPLIES = "Caller Messages & Replies"

    private const val CHANNEL_ID_ALERTS = "call_assistant_alerts"
    private const val CHANNEL_NAME_ALERTS = "Call Assistant Status"

    private const val CHANNEL_ID_SPAM = "spam_alerts_channel"
    private const val CHANNEL_NAME_SPAM = "Spam Call & SMS Shield"

    private const val CHANNEL_ID_MONEY = "money_received_channel"
    private const val CHANNEL_NAME_MONEY = "Money Received Alerts"

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val replyChannel = NotificationChannel(
                CHANNEL_ID_REPLIES,
                CHANNEL_NAME_REPLIES,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when a caller replies with a message"
                enableVibration(true)
            }

            val alertChannel = NotificationChannel(
                CHANNEL_ID_ALERTS,
                CHANNEL_NAME_ALERTS,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Status updates when auto-SMS is dispatched"
            }

            val spamChannel = NotificationChannel(
                CHANNEL_ID_SPAM,
                CHANNEL_NAME_SPAM,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Warnings when spam calls or phishing SMS are detected"
                enableVibration(true)
            }

            val moneyChannel = NotificationChannel(
                CHANNEL_ID_MONEY,
                CHANNEL_NAME_MONEY,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Instant high-priority alerts when money is credited to your account"
                enableVibration(true)
            }

            notificationManager.createNotificationChannel(replyChannel)
            notificationManager.createNotificationChannel(alertChannel)
            notificationManager.createNotificationChannel(spamChannel)
            notificationManager.createNotificationChannel(moneyChannel)
        }
    }

    private fun openAppPendingIntent(context: Context, requestCode: Int, targetTab: String? = null): PendingIntent {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (targetTab != null) {
                putExtra("navigate_tab", targetTab)
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun safeRequestId(key: String): Int = key.hashCode() and 0x7FFFFFFF

    fun showAutoSmsSentNotification(context: Context, callerName: String, phoneNumber: String, ownerName: String) {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_ALERTS)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentTitle("Auto-SMS Sent to $callerName")
            .setContentText("Asked caller to leave a message for $ownerName.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppPendingIntent(context, 10, "inbox"))
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(safeRequestId(phoneNumber), notification)
    }

    fun showCallerReplyNotification(
        context: Context,
        callerName: String,
        phoneNumber: String,
        message: String,
        ownerName: String,
        intentTag: String? = null,
        isUrgent: Boolean = false
    ) {
        val safeDial = PhoneNumberUtils.sanitizeDialable(phoneNumber)
        val callPendingIntent = safeDial?.let { dialNum ->
            val callIntent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.fromParts("tel", dialNum, null)
            }
            PendingIntent.getActivity(
                context,
                safeRequestId(phoneNumber + "_call"),
                callIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val titlePrefix = if (isUrgent) "🚨 [$intentTag] Urgent Message" else "Message for $ownerName"
        val builder = NotificationCompat.Builder(context, CHANNEL_ID_REPLIES)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentTitle("$titlePrefix from $callerName")
            .setContentText(message.take(240))
            .setStyle(NotificationCompat.BigTextStyle().bigText("\"${message.take(500)}\"\n\nCaller: $phoneNumber"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(openAppPendingIntent(context, 11, "inbox"))
            .setAutoCancel(true)
        if (callPendingIntent != null) {
            builder.addAction(android.R.drawable.ic_menu_call, "Call Back", callPendingIntent)
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(safeRequestId(phoneNumber + "_reply"), builder.build())
    }

    fun showUrgentRepeatCallNotification(
        context: Context,
        callerName: String,
        phoneNumber: String,
        attemptCount: Int
    ) {
        val safeDial = PhoneNumberUtils.sanitizeDialable(phoneNumber)
        val callPendingIntent = safeDial?.let { dialNum ->
            val callIntent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.fromParts("tel", dialNum, null)
            }
            PendingIntent.getActivity(
                context,
                safeRequestId(phoneNumber + "_urgent_call"),
                callIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_REPLIES)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentTitle("🚨 URGENT REPEAT CALL ($attemptCount×)")
            .setContentText("$callerName ($phoneNumber) called $attemptCount times in 5 mins!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(openAppPendingIntent(context, 12, "inbox"))
            .setAutoCancel(true)
        if (callPendingIntent != null) {
            builder.addAction(android.R.drawable.ic_menu_call, "Call Back Now", callPendingIntent)
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(safeRequestId(phoneNumber + "_urgent"), builder.build())
    }

    fun showSpamCallNotification(
        context: Context,
        phoneNumber: String,
        category: String,
        reason: String,
        confidence: Int
    ) {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_SPAM)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentTitle("⚠️ Spam Call Detected ($confidence%)")
            .setContentText("$phoneNumber • $category")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Caller: $phoneNumber\nCategory: $category\nReason: $reason\n\nAuto-SMS reply was skipped.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppPendingIntent(context, 20, "spam"))
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify((phoneNumber + "_spam_call").hashCode(), notification)
    }

    fun showSpamSmsNotification(
        context: Context,
        sender: String,
        category: String,
        reason: String,
        preview: String
    ) {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_SPAM)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentTitle("🛡️ Spam Message Blocked: $sender")
            .setContentText("$category • $reason")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Sender: $sender\nCategory: $category\nReason: $reason\n\nMessage: \"${preview.take(140)}\"")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppPendingIntent(context, 21, "spam"))
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify((sender + "_spam_sms").hashCode(), notification)
    }

    fun showMoneyReceivedNotification(
        context: Context,
        formattedAmount: String,
        senderSource: String,
        paymentMethod: String,
        referenceId: String?,
        privacyMode: Boolean
    ) {
        val title = if (privacyMode) {
            "💰 Money Received via $paymentMethod"
        } else {
            "💰 Money Received: $formattedAmount"
        }
        val body = buildString {
            append("From: $senderSource via $paymentMethod")
            if (!referenceId.isNullOrBlank()) {
                append("\nRef/UTR: $referenceId")
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_MONEY)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentTitle(title)
            .setContentText("From $senderSource ($paymentMethod)")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(openAppPendingIntent(context, 30, "money"))
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    }
}
