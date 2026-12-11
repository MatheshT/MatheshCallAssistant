package com.mathesh.callassistant.ui.screens

import android.app.TimePickerDialog
import android.content.Context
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
import com.mathesh.callassistant.data.SoundScheduleEntity
import com.mathesh.callassistant.detector.SoundScheduleEvaluator
import com.mathesh.callassistant.ui.components.BrutalBadge
import com.mathesh.callassistant.ui.components.BrutalButton
import com.mathesh.callassistant.ui.components.BrutalCard
import com.mathesh.callassistant.ui.components.BrutalCompactButton
import com.mathesh.callassistant.ui.components.BrutalSectionHeader
import com.mathesh.callassistant.ui.theme.*
import com.mathesh.callassistant.util.PhoneController
import com.mathesh.callassistant.util.SoundScheduleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

private val DAY_PILLS = listOf(
    Calendar.SUNDAY to "S",
    Calendar.MONDAY to "M",
    Calendar.TUESDAY to "T",
    Calendar.WEDNESDAY to "W",
    Calendar.THURSDAY to "T",
    Calendar.FRIDAY to "F",
    Calendar.SATURDAY to "S"
)

@Composable
fun SoundScheduleScreen(
    context: Context,
    schedules: List<SoundScheduleEntity>
) {
    val palette = LocalBrutalPalette.current
    val coroutineScope = rememberCoroutineScope()
    val dao = remember { CallAssistantApp.instance.database.soundScheduleDao() }

    var editingId by remember { mutableStateOf<Long?>(null) }
    var labelInput by remember { mutableStateOf("Office Vibrate") }
    var targetMode by remember { mutableStateOf(SoundScheduleEntity.MODE_VIBRATE) }
    var startHour by remember { mutableIntStateOf(8) }
    var startMinute by remember { mutableIntStateOf(0) }
    var endHour by remember { mutableIntStateOf(17) }
    var endMinute by remember { mutableIntStateOf(30) }
    var daysMask by remember { mutableIntStateOf(SoundScheduleEntity.WEEKDAYS_MASK) }
    var revertToNormal by remember { mutableStateOf(true) }

    var currentRingerMode by remember { mutableStateOf(PhoneController.getCurrentRingerMode(context)) }
    var hasDndAccess by remember { mutableStateOf(PhoneController.hasDndAccess(context)) }
    var hasExactAlarm by remember { mutableStateOf(SoundScheduleManager.canScheduleExactAlarms(context)) }

    fun openPicker(initHour: Int, initMin: Int, onPicked: (Int, Int) -> Unit) {
        TimePickerDialog(
            context,
            { _, hourOfDay, minute -> onPicked(hourOfDay, minute) },
            initHour,
            initMin,
            false
        ).show()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Live Status & Permissions Banner
        item {
            BrutalCard(backgroundColor = BrutalYellow) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrutalSectionHeader("Sound Alarm Scheduler", BrutalCyan, Icons.Default.Alarm)
                        BrutalCompactButton(
                            text = "Apply Now",
                            onClick = {
                                coroutineScope.launch(Dispatchers.IO) {
                                    val msg = SoundScheduleManager.evaluateAndReschedule(context, forceApply = true)
                                    withContext(Dispatchers.Main) {
                                        currentRingerMode = PhoneController.getCurrentRingerMode(context)
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            containerColor = BrutalLime
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Automatically switch Normal, Vibrate, or Silent mode by time & selected days.",
                        color = Color(0xFF111111),
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BrutalBadge(text = "NOW: $currentRingerMode", backgroundColor = Color.White)
                        BrutalCompactButton(
                            text = if (hasDndAccess) "DND: OK" else "Grant DND",
                            onClick = {
                                hasDndAccess = PhoneController.hasDndAccess(context)
                                if (!hasDndAccess) PhoneController.openDndAccessSettings(context)
                            },
                            containerColor = if (hasDndAccess) BrutalLime else BrutalRed
                        )
                        BrutalCompactButton(
                            text = if (hasExactAlarm) "Exact Alarm: OK" else "Allow Exact Alarm",
                            onClick = {
                                hasExactAlarm = SoundScheduleManager.canScheduleExactAlarms(context)
                                if (!hasExactAlarm) SoundScheduleManager.openExactAlarmSettings(context)
                            },
                            containerColor = if (hasExactAlarm) BrutalLime else BrutalOrange
                        )
                    }
                }
            }
        }

        // 2. Add / Edit Schedule Builder Card
        item {
            BrutalCard(backgroundColor = palette.surface) {
                Column(modifier = Modifier.padding(14.dp)) {
                    BrutalSectionHeader(
                        title = if (editingId == null) "New Sound Alarm" else "Edit Sound Alarm",
                        accentColor = BrutalLime,
                        icon = Icons.Default.AddAlarm
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Quick 1-Tap Presets
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BrutalCompactButton(
                            text = "6PM–7AM Normal",
                            onClick = {
                                labelInput = "Night Normal Mode"
                                targetMode = SoundScheduleEntity.MODE_NORMAL
                                startHour = 18; startMinute = 0
                                endHour = 7; endMinute = 0
                                daysMask = SoundScheduleEntity.ALL_DAYS_MASK
                            },
                            containerColor = BrutalLime
                        )
                        BrutalCompactButton(
                            text = "8AM–5:30PM Vibrate",
                            onClick = {
                                labelInput = "Office Vibrate"
                                targetMode = SoundScheduleEntity.MODE_VIBRATE
                                startHour = 8; startMinute = 0
                                endHour = 17; endMinute = 30
                                daysMask = SoundScheduleEntity.WEEKDAYS_MASK
                            },
                            containerColor = BrutalCyan
                        )
                        BrutalCompactButton(
                            text = "10PM–6AM Silent",
                            onClick = {
                                labelInput = "Sleep Silent"
                                targetMode = SoundScheduleEntity.MODE_SILENT
                                startHour = 22; startMinute = 0
                                endHour = 6; endMinute = 0
                                daysMask = SoundScheduleEntity.ALL_DAYS_MASK
                            },
                            containerColor = BrutalRed
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = { labelInput = it },
                        label = { Text("Schedule Name (e.g. Office Hours)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "SELECT SOUND MODE",
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            SoundScheduleEntity.MODE_NORMAL to BrutalLime,
                            SoundScheduleEntity.MODE_VIBRATE to BrutalCyan,
                            SoundScheduleEntity.MODE_SILENT to BrutalRed
                        ).forEach { (mode, color) ->
                            val selected = targetMode == mode
                            BrutalCompactButton(
                                text = mode,
                                onClick = { targetMode = mode },
                                containerColor = if (selected) color else palette.surfaceAlt,
                                contentColor = if (selected) Color(0xFF111111) else palette.textPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "TIMING PERIOD (TAP TO CHANGE)",
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            BrutalButton(
                                text = "From: ${SoundScheduleEvaluator.formatTime(startHour, startMinute)}",
                                onClick = {
                                    openPicker(startHour, startMinute) { h, m ->
                                        startHour = h
                                        startMinute = m
                                    }
                                },
                                containerColor = BrutalYellow,
                                icon = Icons.Default.Schedule
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            BrutalButton(
                                text = "To: ${SoundScheduleEvaluator.formatTime(endHour, endMinute)}",
                                onClick = {
                                    openPicker(endHour, endMinute) { h, m ->
                                        endHour = h
                                        endMinute = m
                                    }
                                },
                                containerColor = BrutalCyan,
                                icon = Icons.Default.Schedule
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "REPEAT DAYS (${SoundScheduleEvaluator.formatDays(daysMask)})",
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DAY_PILLS.forEach { (dow, letter) ->
                            val enabled = SoundScheduleEvaluator.isDayEnabled(daysMask, dow)
                            val shape = RoundedCornerShape(4.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(shape)
                                    .background(if (enabled) BrutalYellow else palette.surfaceAlt)
                                    .border(2.dp, palette.border, shape)
                                    .clickable { daysMask = SoundScheduleEvaluator.toggleDay(daysMask, dow) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letter,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = if (enabled) Color(0xFF111111) else palette.textPrimary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BrutalCompactButton(
                            text = "Everyday",
                            onClick = { daysMask = SoundScheduleEntity.ALL_DAYS_MASK },
                            containerColor = if (daysMask == SoundScheduleEntity.ALL_DAYS_MASK) BrutalLime else palette.surfaceAlt,
                            contentColor = if (daysMask == SoundScheduleEntity.ALL_DAYS_MASK) Color(0xFF111111) else palette.textPrimary
                        )
                        BrutalCompactButton(
                            text = "Mon – Fri",
                            onClick = { daysMask = SoundScheduleEntity.WEEKDAYS_MASK },
                            containerColor = if (daysMask == SoundScheduleEntity.WEEKDAYS_MASK) BrutalLime else palette.surfaceAlt,
                            contentColor = if (daysMask == SoundScheduleEntity.WEEKDAYS_MASK) Color(0xFF111111) else palette.textPrimary
                        )
                        BrutalCompactButton(
                            text = "Sat – Sun",
                            onClick = { daysMask = SoundScheduleEntity.WEEKENDS_MASK },
                            containerColor = if (daysMask == SoundScheduleEntity.WEEKENDS_MASK) BrutalLime else palette.surfaceAlt,
                            contentColor = if (daysMask == SoundScheduleEntity.WEEKENDS_MASK) Color(0xFF111111) else palette.textPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Return to Normal when window ends", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Restores Normal Ring when this alarm ends", color = palette.textSecondary, fontSize = 10.sp)
                        }
                        BrutalCompactButton(
                            text = if (revertToNormal) "ON" else "OFF",
                            onClick = { revertToNormal = !revertToNormal },
                            containerColor = if (revertToNormal) BrutalLime else palette.surfaceAlt,
                            contentColor = if (revertToNormal) Color(0xFF111111) else palette.textPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (editingId != null) {
                            Box(modifier = Modifier.weight(1f)) {
                                BrutalButton(
                                    text = "Cancel Edit",
                                    onClick = { editingId = null },
                                    containerColor = BrutalRed
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1.5f)) {
                            BrutalButton(
                                text = if (editingId == null) "Save Sound Alarm" else "Update Alarm",
                                onClick = {
                                    if (daysMask == 0) {
                                        Toast.makeText(context, "Select at least 1 day", Toast.LENGTH_SHORT).show()
                                        return@BrutalButton
                                    }
                                    val cleanLabel = labelInput.trim().ifEmpty { "$targetMode Schedule" }
                                    val entity = SoundScheduleEntity(
                                        id = editingId ?: 0L,
                                        label = cleanLabel,
                                        targetMode = targetMode,
                                        startHour = startHour,
                                        startMinute = startMinute,
                                        endHour = endHour,
                                        endMinute = endMinute,
                                        daysMask = daysMask,
                                        enabled = true,
                                        revertToNormalOnEnd = revertToNormal
                                    )
                                    coroutineScope.launch(Dispatchers.IO) {
                                        if (editingId == null) dao.insert(entity) else dao.update(entity)
                                        val msg = SoundScheduleManager.evaluateAndReschedule(context, forceApply = true)
                                        withContext(Dispatchers.Main) {
                                            editingId = null
                                            currentRingerMode = PhoneController.getCurrentRingerMode(context)
                                            Toast.makeText(context, "Saved! $msg", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                containerColor = BrutalLime,
                                icon = Icons.Default.Check
                            )
                        }
                    }
                }
            }
        }

        // 3. Saved Schedules List
        item {
            Text(
                text = "SAVED SOUND ALARMS (${schedules.size})",
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = palette.textPrimary
            )
        }

        if (schedules.isEmpty()) {
            item {
                BrutalCard(backgroundColor = palette.surface) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.AlarmOff, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "NO SOUND SCHEDULES YET",
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = palette.textPrimary
                        )
                        Text(
                            "Tap a quick preset above or set custom From/To times and repeat days.",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(schedules, key = { it.id }) { sched ->
                val modeColor = when (sched.targetMode) {
                    SoundScheduleEntity.MODE_VIBRATE -> BrutalCyan
                    SoundScheduleEntity.MODE_SILENT -> BrutalRed
                    else -> BrutalLime
                }
                BrutalCard(backgroundColor = palette.surface, shadowOffset = 3.dp) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    BrutalBadge(text = sched.targetMode, backgroundColor = modeColor)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = sched.label,
                                        fontWeight = FontWeight.Black,
                                        color = palette.textPrimary,
                                        fontSize = 14.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${SoundScheduleEvaluator.formatTime(sched.startHour, sched.startMinute)}  →  ${SoundScheduleEvaluator.formatTime(sched.endHour, sched.endMinute)}",
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.textPrimary,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = SoundScheduleEvaluator.formatDays(sched.daysMask),
                                    color = palette.textSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                BrutalCompactButton(
                                    text = if (sched.enabled) "ON" else "OFF",
                                    onClick = {
                                        coroutineScope.launch(Dispatchers.IO) {
                                            dao.update(sched.copy(enabled = !sched.enabled))
                                            SoundScheduleManager.evaluateAndReschedule(context)
                                            withContext(Dispatchers.Main) {
                                                currentRingerMode = PhoneController.getCurrentRingerMode(context)
                                            }
                                        }
                                    },
                                    containerColor = if (sched.enabled) BrutalLime else palette.surfaceAlt,
                                    contentColor = if (sched.enabled) Color(0xFF111111) else palette.textPrimary
                                )
                                IconButton(
                                    onClick = {
                                        editingId = sched.id
                                        labelInput = sched.label
                                        targetMode = sched.targetMode
                                        startHour = sched.startHour
                                        startMinute = sched.startMinute
                                        endHour = sched.endHour
                                        endMinute = sched.endMinute
                                        daysMask = sched.daysMask
                                        revertToNormal = sched.revertToNormalOnEnd
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = palette.textPrimary, modifier = Modifier.size(17.dp))
                                }
                                IconButton(
                                    onClick = {
                                        coroutineScope.launch(Dispatchers.IO) {
                                            dao.delete(sched)
                                            SoundScheduleManager.evaluateAndReschedule(context)
                                        }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = palette.textPrimary, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
