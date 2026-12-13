package com.mathesh.callassistant.util

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.detector.PhoneNumberUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

object PhoneController {

    fun getCurrentRingerMode(context: Context): String {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return when (audio.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "SILENT"
            AudioManager.RINGER_MODE_VIBRATE -> "VIBRATE"
            else -> "NORMAL"
        }
    }

    fun hasDndAccess(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.isNotificationPolicyAccessGranted
    }

    fun openDndAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    fun setRingerMode(context: Context, mode: String, restoreRingVolumePct: Int = 85): String {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val targetMode = when (mode.uppercase()) {
            "SILENT" -> AudioManager.RINGER_MODE_SILENT
            "VIBRATE" -> AudioManager.RINGER_MODE_VIBRATE
            else -> AudioManager.RINGER_MODE_NORMAL
        }

        // Android 7+ requires Do Not Disturb Access to exit/enter Silent mode programmatically
        if (!nm.isNotificationPolicyAccessGranted &&
            (targetMode == AudioManager.RINGER_MODE_SILENT || audio.ringerMode == AudioManager.RINGER_MODE_SILENT)
        ) {
            return try {
                openDndAccessSettings(context)
                "Please enable Do Not Disturb access for RingMind, then tap Normal/Silent again."
            } catch (e: Exception) {
                "Do Not Disturb permission is required to switch out of Silent mode."
            }
        }

        return try {
            if (targetMode == AudioManager.RINGER_MODE_NORMAL && nm.isNotificationPolicyAccessGranted) {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
            }
            audio.ringerMode = targetMode
            if (targetMode == AudioManager.RINGER_MODE_NORMAL) {
                val maxRing = audio.getStreamMaxVolume(AudioManager.STREAM_RING)
                val targetVol = ((restoreRingVolumePct.coerceIn(20, 100) / 100f) * maxRing).roundToInt().coerceIn(1, maxRing)
                audio.setStreamVolume(AudioManager.STREAM_RING, targetVol, AudioManager.FLAG_SHOW_UI)
                "Phone switched to NORMAL Ring mode (Volume $restoreRingVolumePct%)."
            } else if (targetMode == AudioManager.RINGER_MODE_VIBRATE) {
                "Phone switched to VIBRATE mode."
            } else {
                "Phone switched to SILENT mode."
            }
        } catch (_: SecurityException) {
            try {
                openDndAccessSettings(context)
                "Please grant Do Not Disturb access for RingMind to change ringer mode."
            } catch (e: Exception) {
                "Could not change ringer mode: ${e.message}"
            }
        } catch (e: Exception) {
            "Failed to change ringer mode: ${e.message}"
        }
    }

    fun getBatteryStatus(context: Context): String {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (batteryIntent == null) {
            return "Unable to read battery level right now."
        }
        val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val pct = if (scale > 0) ((level * 100f) / scale).roundToInt() else level
        val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return if (isCharging) {
            "Battery is at $pct% and charging."
        } else {
            "Battery is at $pct%."
        }
    }

    fun makePhoneCall(context: Context, target: String): String {
        val resolved = resolveTargetNumber(context, target)
            ?: return "I couldn't find a valid, safe phone number for \"$target\"."

        val (displayName, rawNumber) = resolved
        val number = PhoneNumberUtils.sanitizeDialable(rawNumber)
            ?: return "Blocked potentially unsafe dial string (MMI/USSD or invalid characters)."
        val hasCallPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        return try {
            val action = if (hasCallPerm) Intent.ACTION_CALL else Intent.ACTION_DIAL
            val intent = Intent(action).apply {
                data = Uri.fromParts("tel", number, null)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            if (hasCallPerm) {
                "Calling $displayName ($number)..."
            } else {
                "Opening dialer for $displayName ($number). Grant Phone permission for instant calling."
            }
        } catch (e: Exception) {
            "Failed to initiate call: ${e.message}"
        }
    }

    fun sendSmsToContact(context: Context, target: String, message: String): String {
        val resolved = resolveTargetNumber(context, target)
            ?: return "I couldn't find a valid recipient for \"$target\"."

        val (displayName, rawNumber) = resolved
        val number = PhoneNumberUtils.sanitizeDialable(rawNumber)
            ?.takeIf { PhoneNumberUtils.isSafeSmsRecipient(it) }
            ?: return "Blocked unsafe or non-SMS-capable number."
        val hasSmsPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasSmsPerm) {
            return "SMS permission is required to send messages directly."
        }

        return try {
            @Suppress("DEPRECATION")
            val smsManager = context.getSystemService(SmsManager::class.java) ?: SmsManager.getDefault()
            val parts = smsManager.divideMessage(message)
            smsManager.sendMultipartTextMessage(number, null, parts, null, null)
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    CallAssistantApp.instance.database.callLogDao().insert(
                        CallLogEntity(
                            phoneNumber = number,
                            contactName = displayName.takeIf { it != number },
                            timestamp = System.currentTimeMillis(),
                            callType = "SMS_OUTGOING",
                            autoReplySent = true,
                            autoReplyContent = message,
                            status = "SMS_SENT"
                        )
                    )
                } catch (_: Exception) {}
            }
            "SMS sent to $displayName ($number): \"$message\""
        } catch (e: Exception) {
            "Failed to send SMS: ${e.message}"
        }
    }

    fun setFlashlight(context: Context, enable: Boolean): String {
        return try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return "No camera flash hardware found on this device."

            cameraManager.setTorchMode(cameraId, enable)
            if (enable) "Flashlight turned ON." else "Flashlight turned OFF."
        } catch (e: Exception) {
            "Could not toggle flashlight: ${e.message}"
        }
    }

    fun setScreenBrightness(context: Context, percent: Int): String {
        val clamped = percent.coerceIn(5, 100)
        if (!Settings.System.canWrite(context)) {
            return try {
                val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                "Please enable 'Modify system settings' for RingMind, then repeat the brightness command."
            } catch (e: Exception) {
                "Screen brightness needs 'Modify system settings' permission."
            }
        }

        return try {
            val resolver = context.contentResolver
            Settings.System.putInt(
                resolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            val brightnessValue = ((clamped / 100f) * 255f).roundToInt().coerceIn(1, 255)
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, brightnessValue)
            "Screen brightness set to $clamped%."
        } catch (e: Exception) {
            "Failed to change brightness: ${e.message}"
        }
    }

    fun adjustVolume(context: Context, mode: String): String {
        return try {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val stream = AudioManager.STREAM_MUSIC
            when (mode) {
                "up" -> {
                    audio.adjustStreamVolume(stream, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                    "Media volume increased."
                }
                "down" -> {
                    audio.adjustStreamVolume(stream, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                    "Media volume decreased."
                }
                "mute" -> {
                    audio.adjustStreamVolume(stream, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI)
                    "Media volume muted."
                }
                "unmute" -> {
                    audio.adjustStreamVolume(stream, AudioManager.ADJUST_UNMUTE, AudioManager.FLAG_SHOW_UI)
                    "Media volume unmuted."
                }
                "max" -> {
                    val max = audio.getStreamMaxVolume(stream)
                    audio.setStreamVolume(stream, max, AudioManager.FLAG_SHOW_UI)
                    "Media volume set to maximum."
                }
                else -> "Volume adjusted."
            }
        } catch (e: Exception) {
            "Could not adjust volume: ${e.message}"
        }
    }

    fun setAlarm(context: Context, hour: Int, minute: Int, label: String = "Jarvis Alarm"): String {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            String.format("Setting alarm for %02d:%02d.", hour, minute)
        } catch (e: Exception) {
            "Could not open Clock to set alarm: ${e.message}"
        }
    }

    fun setTimer(context: Context, seconds: Int, label: String = "Jarvis Timer"): String {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            val mins = seconds / 60
            val rem = seconds % 60
            if (mins > 0) "Starting timer for ${mins}m ${rem}s." else "Starting timer for ${seconds}s."
        } catch (e: Exception) {
            "Could not start timer: ${e.message}"
        }
    }

    fun openAppOrPanel(context: Context, query: String): String {
        val lower = query.trim().lowercase()

        // Built-in quick panels & system screens
        val systemIntent: Pair<String, Intent>? = when {
            lower.contains("wifi") || lower.contains("wi-fi") -> {
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_WIFI)
                } else {
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                }
                "Wi-Fi Panel" to intent
            }
            lower.contains("internet") || lower.contains("mobile data") -> {
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                } else {
                    Intent(Settings.ACTION_WIRELESS_SETTINGS)
                }
                "Internet Panel" to intent
            }
            lower.contains("bluetooth") -> "Bluetooth Settings" to Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            lower.contains("volume panel") -> {
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_VOLUME)
                } else {
                    Intent(Settings.ACTION_SOUND_SETTINGS)
                }
                "Volume Panel" to intent
            }
            lower == "settings" || lower == "setting" -> "System Settings" to Intent(Settings.ACTION_SETTINGS)
            lower == "camera" -> "Camera" to Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            else -> null
        }

        if (systemIntent != null) {
            return try {
                systemIntent.second.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(systemIntent.second)
                "Opened ${systemIntent.first}."
            } catch (e: Exception) {
                "Could not open ${systemIntent.first}: ${e.message}"
            }
        }

        // Search installed launcher apps
        return try {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val apps = pm.queryIntentActivities(mainIntent, 0)
            val match = apps.firstOrNull { info ->
                val label = info.loadLabel(pm).toString().lowercase()
                label == lower || label.contains(lower)
            }
            if (match != null) {
                val launch = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
                if (launch != null) {
                    launch.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    context.startActivity(launch)
                    return "Opening ${match.loadLabel(pm)}..."
                }
            }
            "I couldn't find an installed app named \"$query\"."
        } catch (e: Exception) {
            "Could not launch \"$query\": ${e.message}"
        }
    }

    private fun resolveTargetNumber(context: Context, target: String): Pair<String, String>? {
        if (target.contains('*') || target.contains('#') || target.contains(';') || target.contains(',')) {
            return null
        }
        val digits = PhoneNumberUtils.digitsOnly(target)
        if (digits.length >= 5) {
            val sanitized = PhoneNumberUtils.sanitizeDialable(target) ?: return null
            val contactName = ContactHelper.getContactName(context, sanitized) ?: sanitized
            return contactName to sanitized
        }
        val found = ContactHelper.findContactPhoneByName(context, target) ?: return null
        val sanitized = PhoneNumberUtils.sanitizeDialable(found.second) ?: return null
        return found.first to sanitized
    }
}
