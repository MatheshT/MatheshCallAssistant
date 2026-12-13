package com.mathesh.callassistant.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import com.mathesh.callassistant.data.CallLogEntity
import com.mathesh.callassistant.data.MoneyTransactionEntity
import com.mathesh.callassistant.data.TopPriorityEntity
import com.mathesh.callassistant.detector.*
import com.mathesh.callassistant.service.LoudAlertService
import com.mathesh.callassistant.ui.components.BrutalBadge
import com.mathesh.callassistant.ui.components.BrutalButton
import com.mathesh.callassistant.ui.components.BrutalCard
import com.mathesh.callassistant.ui.components.BrutalCompactButton
import com.mathesh.callassistant.ui.components.BrutalSectionHeader
import com.mathesh.callassistant.ui.theme.*
import com.mathesh.callassistant.util.MoneyVoiceAnnouncer
import com.mathesh.callassistant.util.PhoneController
import com.mathesh.callassistant.util.PreferenceHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@Composable
fun PriorityScreen(
    context: Context,
    prefs: PreferenceHelper,
    priorities: List<TopPriorityEntity>,
    callLogs: List<CallLogEntity>,
    transactions: List<MoneyTransactionEntity>,
    onOpenScheduler: () -> Unit = {}
) {
    val palette = LocalBrutalPalette.current
    val coroutineScope = rememberCoroutineScope()

    var nameInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var relationTag by remember { mutableStateOf("VIP") }
    var feedFilter by remember { mutableStateOf("ALL") } // ALL, CALLS, MONEY
    var editingMember by remember { mutableStateOf<TopPriorityEntity?>(null) }
    var hasDndAccess by remember { mutableStateOf(PhoneController.hasDndAccess(context)) }

    var loudEnabled by remember { mutableStateOf(prefs.loudAlertEnabled) }
    var vipVoiceBypass by remember { mutableStateOf(prefs.vipVoiceInSilentVibrate) }
    var vipVoiceOnlyNoAlarm by remember { mutableStateOf(prefs.vipVoiceOnlyNoAlarm) }
    var loudDuration by remember { mutableFloatStateOf(prefs.loudAlertDurationSeconds.toFloat()) }
    var loudVolume by remember { mutableIntStateOf(prefs.loudAlertVolumePercent) }
    var loudOnCall by remember { mutableStateOf(prefs.loudOnPriorityCall) }
    var loudOnSms by remember { mutableStateOf(prefs.loudOnPrioritySms) }
    var loudOnPriorityMoney by remember { mutableStateOf(prefs.loudOnPriorityMoney) }
    var loudOnAllMoney by remember { mutableStateOf(prefs.loudOnAllMoney) }
    var loudScheduleEnabled by remember { mutableStateOf(prefs.loudScheduleEnabled) }
    var loudStartHour by remember { mutableIntStateOf(prefs.loudScheduleStartHour) }
    var loudEndHour by remember { mutableIntStateOf(prefs.loudScheduleEndHour) }
    var autoRestoreNormal by remember { mutableStateOf(prefs.autoSwitchToNormalOnPriority) }
    var currentRingerMode by remember { mutableStateOf(PhoneController.getCurrentRingerMode(context)) }

    val unifiedFeed = remember(priorities, callLogs, transactions) {
        PriorityMatcher.buildUnifiedFeed(priorities, callLogs, transactions)
    }

    val filteredFeed = remember(unifiedFeed, feedFilter) {
        when (feedFilter) {
            "CALLS" -> unifiedFeed.filterIsInstance<PriorityFeedItem.CallOrMessage>()
            "MONEY" -> unifiedFeed.filterIsInstance<PriorityFeedItem.MoneyReceived>()
            else -> unifiedFeed
        }
    }

    val priorityMoneyTotal = remember(unifiedFeed) {
        unifiedFeed.filterIsInstance<PriorityFeedItem.MoneyReceived>()
            .filter { it.transaction.currency == "INR" }
            .sumOf { it.transaction.amount }
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri ->
        if (uri != null) {
            try {
                val cr = context.contentResolver
                cr.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                        val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                        val hasPhoneIdx = cursor.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx) else ""
                        val contactId = if (idIdx >= 0) cursor.getString(idIdx) else null
                        val hasPhone = if (hasPhoneIdx >= 0) cursor.getInt(hasPhoneIdx) > 0 else false
                        var pickedNum = ""
                        if (hasPhone && contactId != null) {
                            cr.query(
                                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                                arrayOf(contactId),
                                null
                            )?.use { pCursor ->
                                if (pCursor.moveToFirst()) {
                                    val numCol = pCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                                    if (numCol >= 0) pickedNum = pCursor.getString(numCol) ?: ""
                                }
                            }
                        }
                        if (name.isNotBlank()) nameInput = name
                        if (pickedNum.isNotBlank()) phoneInput = pickedNum
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Could not read contact: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Top Priority Summary Card
        item {
            BrutalCard(backgroundColor = BrutalYellow) {
                Column(modifier = Modifier.padding(14.dp)) {
                    BrutalSectionHeader("Top Priority Hub", BrutalLime, Icons.Default.Star)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Collects all calls, messages & money received from your VIPs — with loud Silent/Vibrate override.",
                        color = Color(0xFF111111),
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BrutalBadge(text = "VIPS: ${priorities.size}", backgroundColor = Color.White)
                        BrutalBadge(text = "EVENTS: ${unifiedFeed.size}", backgroundColor = BrutalCyan)
                        BrutalBadge(
                            text = "MONEY: ${MoneyReceivedParser.formatAmount(priorityMoneyTotal)}",
                            backgroundColor = BrutalLime
                        )
                    }
                }
            }
        }

        // 2. Add Top Priority Caller / Number Card
        item {
            BrutalCard(backgroundColor = palette.surface) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrutalSectionHeader("Add Top Priority", BrutalCyan, Icons.Default.PersonAdd)
                        BrutalCompactButton(
                            text = "Pick Contact",
                            onClick = { contactPickerLauncher.launch(null) },
                            containerColor = BrutalYellow,
                            icon = Icons.Default.Contacts
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Caller / Sender Name (e.g. Mom, Arun)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("Mobile Number (optional if name set)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("VIP", "FAMILY", "BOSS", "BANK").forEach { tag ->
                            val selected = relationTag == tag
                            BrutalCompactButton(
                                text = tag,
                                onClick = { relationTag = tag },
                                containerColor = if (selected) BrutalYellow else palette.surfaceAlt,
                                contentColor = if (selected) Color(0xFF111111) else palette.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    BrutalButton(
                        text = "Save to Top Priority",
                        onClick = {
                            val cleanName = nameInput.trim()
                            val cleanPhone = phoneInput.trim().takeIf { it.isNotEmpty() }
                            if (cleanName.isEmpty() && cleanPhone == null) {
                                Toast.makeText(context, "Enter a name or phone number", Toast.LENGTH_SHORT).show()
                            } else {
                                val finalName = cleanName.ifEmpty { cleanPhone!! }
                                coroutineScope.launch(Dispatchers.IO) {
                                    CallAssistantApp.instance.database.topPriorityDao().insert(
                                        TopPriorityEntity(
                                            displayName = finalName,
                                            phoneNumber = cleanPhone,
                                            relationTag = relationTag,
                                            loudAlertEnabled = true
                                        )
                                    )
                                }
                                nameInput = ""
                                phoneInput = ""
                                Toast.makeText(context, "$finalName added to Top Priority!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        containerColor = BrutalLime,
                        icon = Icons.Default.Add
                    )
                }
            }
        }

        // Active Top Priority Roster
        if (priorities.isNotEmpty()) {
            items(priorities, key = { "prio_${it.id}" }) { entry ->
                BrutalCard(backgroundColor = palette.surface, shadowOffset = 2.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = entry.displayName,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                BrutalBadge(text = entry.relationTag, backgroundColor = BrutalYellow)
                            }
                            if (!entry.phoneNumber.isNullOrBlank()) {
                                Text(
                                    text = entry.phoneNumber,
                                    color = palette.textSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            BrutalCompactButton(
                                text = if (entry.loudAlertEnabled) "LOUD" else "QUIET",
                                onClick = {
                                    coroutineScope.launch(Dispatchers.IO) {
                                        CallAssistantApp.instance.database.topPriorityDao().update(
                                            entry.copy(loudAlertEnabled = !entry.loudAlertEnabled)
                                        )
                                    }
                                },
                                containerColor = if (entry.loudAlertEnabled) BrutalRed else palette.surfaceAlt,
                                contentColor = if (entry.loudAlertEnabled) Color(0xFF111111) else palette.textPrimary
                            )
                            IconButton(
                                onClick = { editingMember = entry },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = palette.textPrimary, modifier = Modifier.size(17.dp))
                            }
                            IconButton(
                                onClick = {
                                    coroutineScope.launch(Dispatchers.IO) {
                                        CallAssistantApp.instance.database.topPriorityDao().delete(entry)
                                    }
                                    Toast.makeText(context, "Removed ${entry.displayName}", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // 3. Silent / Vibrate Bypass Loud Sound Timing Card
        item {
            BrutalCard(backgroundColor = palette.surface) {
                Column(modifier = Modifier.padding(14.dp)) {
                    BrutalSectionHeader("Silent / Vibrate Loud Ring", BrutalRed, Icons.AutoMirrored.Filled.VolumeUp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Plays a loud alarm ring even when your phone is in Silent or Vibrate mode.",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    PrioritySwitchRow(
                        title = "Bypass Silent & Vibrate Mode",
                        subtitle = "Allow VIP alerts when phone is on Silent or Vibrate",
                        checked = loudEnabled,
                        onCheckedChange = {
                            loudEnabled = it
                            prefs.loudAlertEnabled = it
                        }
                    )
                    PrioritySwitchRow(
                        title = "VIP Voice Even in Vibrate / Silent",
                        subtitle = "Speak VIP caller & message name on Alarm stream in Silent/Vibrate",
                        checked = vipVoiceBypass,
                        onCheckedChange = {
                            vipVoiceBypass = it
                            prefs.vipVoiceInSilentVibrate = it
                        }
                    )
                    PrioritySwitchRow(
                        title = "VIP Voice Only (No Alarm Ringtone)",
                        subtitle = "Play spoken VIP voice only without starting alarm siren",
                        checked = vipVoiceOnlyNoAlarm,
                        onCheckedChange = {
                            vipVoiceOnlyNoAlarm = it
                            prefs.vipVoiceOnlyNoAlarm = it
                        }
                    )
                    PrioritySwitchRow(
                        title = "Auto-Switch Phone to Normal on VIP Call",
                        subtitle = "Turns off Silent/Vibrate mode automatically when VIP calls",
                        checked = autoRestoreNormal,
                        onCheckedChange = {
                            autoRestoreNormal = it
                            prefs.autoSwitchToNormalOnPriority = it
                            if (it && !PhoneController.hasDndAccess(context)) {
                                PhoneController.openDndAccessSettings(context)
                                Toast.makeText(context, "Allow DND access for RingMind", Toast.LENGTH_LONG).show()
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasDndAccess) "DND BYPASS: GRANTED" else "DND BYPASS: NOT GRANTED",
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = if (hasDndAccess) BrutalGreen else BrutalRed
                            )
                            Text(
                                text = "Needed on Android to change Silent/DND & alarm volume.",
                                fontSize = 10.sp,
                                color = palette.textSecondary
                            )
                        }
                        BrutalCompactButton(
                            text = if (hasDndAccess) "Refresh" else "Grant DND",
                            onClick = {
                                hasDndAccess = PhoneController.hasDndAccess(context)
                                if (!hasDndAccess) {
                                    PhoneController.openDndAccessSettings(context)
                                }
                            },
                            containerColor = if (hasDndAccess) BrutalLime else BrutalYellow
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "PHONE SOUND MODE: $currentRingerMode",
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "NORMAL" to BrutalLime,
                            "VIBRATE" to BrutalCyan,
                            "SILENT" to BrutalRed
                        ).forEach { (mode, color) ->
                            val isCurrent = currentRingerMode == mode
                            BrutalCompactButton(
                                text = mode,
                                onClick = {
                                    val msg = PhoneController.setRingerMode(context, mode, loudVolume)
                                    currentRingerMode = PhoneController.getCurrentRingerMode(context)
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                },
                                containerColor = if (isCurrent) color else palette.surfaceAlt,
                                contentColor = if (isCurrent) Color(0xFF111111) else palette.textPrimary
                            )
                        }
                        BrutalCompactButton(
                            text = "Schedule",
                            onClick = onOpenScheduler,
                            containerColor = BrutalYellow,
                            icon = Icons.Default.Alarm
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "LOUD SOUND DURATION: ${loudDuration.roundToInt()} SECONDS",
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(5, 10, 15, 30, 45, 60, 90).forEach { sec ->
                            val selected = loudDuration.roundToInt() == sec
                            BrutalCompactButton(
                                text = "${sec}s",
                                onClick = {
                                    loudDuration = sec.toFloat()
                                    prefs.loudAlertDurationSeconds = sec
                                },
                                containerColor = if (selected) BrutalYellow else palette.surfaceAlt,
                                contentColor = if (selected) Color(0xFF111111) else palette.textPrimary
                            )
                        }
                    }
                    Slider(
                        value = loudDuration,
                        onValueChange = {
                            loudDuration = it
                            prefs.loudAlertDurationSeconds = it.roundToInt()
                        },
                        valueRange = 5f..120f,
                        steps = 22
                    )

                    Text(
                        text = "RING VOLUME: $loudVolume%",
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(70, 85, 100).forEach { pct ->
                            val selected = loudVolume == pct
                            BrutalCompactButton(
                                text = if (pct == 100) "100% MAX" else "$pct%",
                                onClick = {
                                    loudVolume = pct
                                    prefs.loudAlertVolumePercent = pct
                                },
                                containerColor = if (selected) BrutalRed else palette.surfaceAlt,
                                contentColor = if (selected) Color(0xFF111111) else palette.textPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    PrioritySwitchRow(
                        title = "Ring on Top Priority Calls",
                        subtitle = "Starts loud ring immediately while phone rings",
                        checked = loudOnCall,
                        onCheckedChange = {
                            loudOnCall = it
                            prefs.loudOnPriorityCall = it
                        }
                    )
                    PrioritySwitchRow(
                        title = "Ring on Top Priority Messages",
                        subtitle = "Plays loud sound when a VIP texts you",
                        checked = loudOnSms,
                        onCheckedChange = {
                            loudOnSms = it
                            prefs.loudOnPrioritySms = it
                        }
                    )
                    PrioritySwitchRow(
                        title = "Ring on Top Priority Money Received",
                        subtitle = "Plays loud sound when money arrives from a VIP",
                        checked = loudOnPriorityMoney,
                        onCheckedChange = {
                            loudOnPriorityMoney = it
                            prefs.loudOnPriorityMoney = it
                        }
                    )
                    PrioritySwitchRow(
                        title = "Ring on ALL Money Received",
                        subtitle = "Play loud sound for every bank/UPI credit",
                        checked = loudOnAllMoney,
                        onCheckedChange = {
                            loudOnAllMoney = it
                            prefs.loudOnAllMoney = it
                        }
                    )
                    PrioritySwitchRow(
                        title = "Schedule Loud Sound Hours",
                        subtitle = if (loudScheduleEnabled) {
                            "Only loud during ${ScheduleHelper.formatHourRange(loudStartHour, loudEndHour)}"
                        } else {
                            "Active 24/7 whenever triggered"
                        },
                        checked = loudScheduleEnabled,
                        onCheckedChange = {
                            loudScheduleEnabled = it
                            prefs.loudScheduleEnabled = it
                        }
                    )
                    if (loudScheduleEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BrutalCompactButton(
                                text = "From: ${ScheduleHelper.formatHour(loudStartHour)}",
                                onClick = {
                                    loudStartHour = (loudStartHour + 1) % 24
                                    prefs.loudScheduleStartHour = loudStartHour
                                },
                                containerColor = BrutalYellow
                            )
                            BrutalCompactButton(
                                text = "To: ${ScheduleHelper.formatHour(loudEndHour)}",
                                onClick = {
                                    loudEndHour = (loudEndHour + 1) % 24
                                    prefs.loudScheduleEndHour = loudEndHour
                                },
                                containerColor = BrutalCyan
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    BrutalButton(
                        text = "Test VIP Voice ($currentRingerMode)",
                        onClick = {
                            currentRingerMode = PhoneController.getCurrentRingerMode(context)
                            val decision = MoneyVoiceAnnouncer.announceWithPolicy(
                                context = context,
                                message = "Priority test. VIP voice alert active in $currentRingerMode mode.",
                                isVip = true,
                                vipMemberEnabled = true
                            )
                            Toast.makeText(context, decision.reason, Toast.LENGTH_SHORT).show()
                        },
                        containerColor = BrutalLime,
                        icon = Icons.Default.RecordVoiceOver
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            BrutalButton(
                                text = "Test Loud (${loudDuration.roundToInt()}s)",
                                onClick = {
                                    LoudAlertService.trigger(
                                        context = context,
                                        title = "TEST PRIORITY RING",
                                        subtitle = "Testing Silent/Vibrate bypass for ${loudDuration.roundToInt()}s"
                                    )
                                    Toast.makeText(context, "Playing loud alert for ${loudDuration.roundToInt()}s", Toast.LENGTH_SHORT).show()
                                },
                                containerColor = BrutalRed,
                                icon = Icons.AutoMirrored.Filled.VolumeUp
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            BrutalButton(
                                text = "Stop Ring",
                                onClick = {
                                    LoudAlertService.stop(context)
                                    Toast.makeText(context, "Loud alert stopped", Toast.LENGTH_SHORT).show()
                                },
                                containerColor = BrutalYellow,
                                icon = Icons.Default.Stop
                            )
                        }
                    }
                }
            }
        }

        // 4. Unified Priority Feed (Calls + Messages + Money)
        item {
            Column {
                Text(
                    text = "ALL TOP PRIORITY ACTIVITY (${unifiedFeed.size})",
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL" to "ALL", "CALLS" to "CALLS & SMS", "MONEY" to "MONEY IN").forEach { (key, label) ->
                        val selected = feedFilter == key
                        BrutalCompactButton(
                            text = label,
                            onClick = { feedFilter = key },
                            containerColor = if (selected) BrutalYellow else palette.surface,
                            contentColor = if (selected) Color(0xFF111111) else palette.textPrimary
                        )
                    }
                }
            }
        }

        if (filteredFeed.isEmpty()) {
            item {
                BrutalCard(backgroundColor = palette.surface) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.StarOutline, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "NO PRIORITY ACTIVITY YET",
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = palette.textPrimary
                        )
                        Text(
                            "Add a Top Priority name or number above. All their missed calls, messages, and money received will gather here.",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(filteredFeed, key = { item ->
                when (item) {
                    is PriorityFeedItem.CallOrMessage -> "c_${item.log.id}"
                    is PriorityFeedItem.MoneyReceived -> "m_${item.transaction.id}"
                }
            }) { item ->
                PriorityFeedCard(item = item, context = context)
            }
        }
    }

    // Edit Priority Member Dialog
    editingMember?.let { member ->
        var editName by remember(member.id) { mutableStateOf(member.displayName) }
        var editPhone by remember(member.id) { mutableStateOf(member.phoneNumber.orEmpty()) }
        var editTag by remember(member.id) { mutableStateOf(member.relationTag) }
        var editLoud by remember(member.id) { mutableStateOf(member.loudAlertEnabled) }

        AlertDialog(
            onDismissRequest = { editingMember = null },
            containerColor = palette.surface,
            title = {
                Text(
                    "EDIT PRIORITY MEMBER",
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 15.sp,
                    color = palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Caller / Sender Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it },
                        label = { Text("Mobile Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("VIP", "FAMILY", "BOSS", "BANK").forEach { tag ->
                            val selected = editTag == tag
                            BrutalCompactButton(
                                text = tag,
                                onClick = { editTag = tag },
                                containerColor = if (selected) BrutalYellow else palette.surfaceAlt,
                                contentColor = if (selected) Color(0xFF111111) else palette.textPrimary
                            )
                        }
                    }
                    PrioritySwitchRow(
                        title = "Loud Alert in Silent Mode",
                        subtitle = "Ring loudly when this member contacts you",
                        checked = editLoud,
                        onCheckedChange = { editLoud = it }
                    )
                }
            },
            confirmButton = {
                BrutalCompactButton(
                    text = "Save",
                    onClick = {
                        val cleanName = editName.trim()
                        val cleanPhone = editPhone.trim().takeIf { it.isNotEmpty() }
                        if (cleanName.isEmpty() && cleanPhone == null) {
                            Toast.makeText(context, "Enter a name or phone number", Toast.LENGTH_SHORT).show()
                        } else {
                            val updated = member.copy(
                                displayName = cleanName.ifEmpty { cleanPhone!! },
                                phoneNumber = cleanPhone,
                                relationTag = editTag,
                                loudAlertEnabled = editLoud
                            )
                            coroutineScope.launch(Dispatchers.IO) {
                                CallAssistantApp.instance.database.topPriorityDao().update(updated)
                            }
                            editingMember = null
                            Toast.makeText(context, "Updated ${updated.displayName}", Toast.LENGTH_SHORT).show()
                        }
                    },
                    containerColor = BrutalLime
                )
            },
            dismissButton = {
                BrutalCompactButton(
                    text = "Cancel",
                    onClick = { editingMember = null },
                    containerColor = palette.surfaceAlt,
                    contentColor = palette.textPrimary
                )
            }
        )
    }
}

@Composable
private fun PriorityFeedCard(item: PriorityFeedItem, context: Context) {
    val palette = LocalBrutalPalette.current
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    when (item) {
        is PriorityFeedItem.CallOrMessage -> {
            val log = item.log
            BrutalCard(backgroundColor = palette.surface) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            BrutalBadge(text = item.matchedPriority.relationTag, backgroundColor = BrutalYellow)
                            BrutalBadge(
                                text = if (log.callType == "SMS") "VIP SMS" else "VIP CALL",
                                backgroundColor = BrutalCyan
                            )
                        }
                        Text(
                            text = dateFormat.format(Date(item.timestamp)),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = log.contactName ?: log.phoneNumber,
                        fontWeight = FontWeight.Black,
                        color = palette.textPrimary,
                        fontSize = 15.sp
                    )
                    if (!log.callerReplyMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "\"${log.callerReplyMessage}\"",
                            color = palette.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalCompactButton(
                            text = "Call Back",
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${log.phoneNumber}")))
                            },
                            containerColor = BrutalLime,
                            icon = Icons.Default.Call
                        )
                        BrutalCompactButton(
                            text = "SMS",
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${log.phoneNumber}")))
                            },
                            containerColor = BrutalCyan,
                            icon = Icons.Default.Sms
                        )
                    }
                }
            }
        }
        is PriorityFeedItem.MoneyReceived -> {
            val txn = item.transaction
            BrutalCard(backgroundColor = BrutalLime) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BrutalBadge(text = item.matchedPriority.relationTag, backgroundColor = BrutalYellow)
                            BrutalBadge(text = txn.paymentMethod, backgroundColor = Color.White)
                        }
                        Text(
                            text = dateFormat.format(Date(item.timestamp)),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF111111)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "+ ${txn.formattedAmount} RECEIVED",
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF111111),
                        fontSize = 18.sp
                    )
                    Text(
                        text = "From ${txn.senderSource} (${txn.smsSender})",
                        color = Color(0xFF111111),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PrioritySwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalBrutalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = palette.textSecondary, fontSize = 11.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(if (checked) BrutalLime else palette.surfaceAlt)
                .border(2.dp, palette.border, RoundedCornerShape(4.dp))
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (checked) "ON" else "OFF",
                color = if (checked) Color(0xFF111111) else palette.textPrimary,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
        }
    }
}
