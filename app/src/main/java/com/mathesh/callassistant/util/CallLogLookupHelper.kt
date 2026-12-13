package com.mathesh.callassistant.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import androidx.core.content.ContextCompat
import com.mathesh.callassistant.detector.PhoneNumberUtils

data class RecentSystemCall(
    val number: String,
    val type: Int,
    val dateMillis: Long,
    val durationSeconds: Long = 0L
)

object CallLogLookupHelper {

    fun getLatestCallSince(
        context: Context,
        sinceMillis: Long,
        expectedNumber: String? = null
    ): RecentSystemCall? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }

        return try {
            val projection = arrayOf(
                CallLog.Calls.NUMBER,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION
            )
            val selection = "${CallLog.Calls.DATE} >= ?"
            val args = arrayOf(sinceMillis.toString())
            val sortOrder = "${CallLog.Calls.DATE} DESC"

            var firstMatch: RecentSystemCall? = null
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                selection,
                args,
                sortOrder
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val numIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                    val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)
                    val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
                    val durIdx = cursor.getColumnIndex(CallLog.Calls.DURATION)

                    val number = if (numIdx >= 0) cursor.getString(numIdx) else null
                    val type = if (typeIdx >= 0) cursor.getInt(typeIdx) else CallLog.Calls.MISSED_TYPE
                    val date = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()
                    val duration = if (durIdx >= 0) cursor.getLong(durIdx) else 0L

                    if (!number.isNullOrBlank()) {
                        val entry = RecentSystemCall(number, type, date, duration)
                        if (firstMatch == null) {
                            firstMatch = entry
                        }
                        if (expectedNumber.isNullOrBlank() || PhoneNumberUtils.matches(expectedNumber, number)) {
                            return entry
                        }
                    }
                }
            }
            firstMatch
        } catch (_: Exception) {
            null
        }
    }
}
