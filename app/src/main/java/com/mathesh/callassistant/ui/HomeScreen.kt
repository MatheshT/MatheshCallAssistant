package com.mathesh.callassistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.detector.MoneyReceivedParser
import com.mathesh.callassistant.ui.components.AppControlBar
import com.mathesh.callassistant.ui.components.AppHeader
import com.mathesh.callassistant.ui.components.PermissionBanner
import com.mathesh.callassistant.ui.components.ResetConfirmationDialog
import com.mathesh.callassistant.ui.components.StatsRow
import com.mathesh.callassistant.ui.screens.*
import com.mathesh.callassistant.ui.theme.*
import com.mathesh.callassistant.util.AppLifecycleController
import com.mathesh.callassistant.util.PreferenceHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

@Composable
fun HomeScreen(
    hasPermissions: Boolean,
    isCallScreeningRoleHeld: Boolean,
    initialTab: Int = 0,
    brutalDarkMode: Boolean,
    onBrutalDarkModeChanged: (Boolean) -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestCallScreeningRole: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalBrutalPalette.current
    val prefs = remember { PreferenceHelper(context) }
    val coroutineScope = rememberCoroutineScope()

    var isEnabled by remember { mutableStateOf(prefs.isAssistantEnabled) }
    var ownerName by remember { mutableStateOf(prefs.ownerName) }
    var selectedTab by remember(initialTab) { mutableIntStateOf(if (initialTab >= 6) 0 else initialTab) }
    var showSimulator by remember(initialTab) { mutableStateOf(initialTab == 6) }
    var showScheduler by remember(initialTab) { mutableStateOf(initialTab == 7) }
    var showResetDialog by remember { mutableStateOf(false) }
    var resetVersion by remember { mutableIntStateOf(0) }

    fun handleStartApp() {
        AppLifecycleController.startApp(context)
        isEnabled = true
        Toast.makeText(context, "RingMind started", Toast.LENGTH_SHORT).show()
    }

    fun handleStopApp() {
        AppLifecycleController.stopApp(context)
        isEnabled = false
        Toast.makeText(context, "RingMind stopped", Toast.LENGTH_SHORT).show()
    }

    fun handleResetApp(wipeDatabase: Boolean) {
        showResetDialog = false
        coroutineScope.launch(Dispatchers.IO) {
            AppLifecycleController.resetApp(context, wipeDatabase = wipeDatabase)
            withContext(Dispatchers.Main) {
                isEnabled = prefs.isAssistantEnabled
                ownerName = prefs.ownerName
                onBrutalDarkModeChanged(prefs.brutalDarkMode)
                showSimulator = false
                showScheduler = false
                selectedTab = 0
                resetVersion++
                val msg = if (wipeDatabase) {
                    "Full factory reset complete"
                } else {
                    "Settings reset to defaults"
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val db = CallAssistantApp.instance.database
    val callLogs by db.callLogDao().getAllLogs().collectAsState(initial = emptyList())
    val spamLogs by db.callLogDao().getSpamLogs().collectAsState(initial = emptyList())
    val transactions by db.moneyTransactionDao().getAllTransactions().collectAsState(initial = emptyList())
    val priorities by db.topPriorityDao().getAllPriorities().collectAsState(initial = emptyList())
    val soundSchedules by db.soundScheduleDao().getAllSchedules().collectAsState(initial = emptyList())

    val totalCalls by db.callLogDao().getTotalCallsCount().collectAsState(initial = 0)
    val urgentCount by db.callLogDao().getUrgentCount().collectAsState(initial = 0)
    val spamCount by db.callLogDao().getSpamCount().collectAsState(initial = 0)

    val startOfDayMillis = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val allTimeInr by db.moneyTransactionDao().getTotalInrReceived().collectAsState(initial = 0.0)
    val todayInr by db.moneyTransactionDao().getTodayInrReceived(startOfDayMillis).collectAsState(initial = 0.0)

    Scaffold(
        topBar = {
            AppHeader(
                isEnabled = isEnabled,
                ownerName = ownerName,
                isSimulatorOpen = showSimulator,
                isSchedulerOpen = showScheduler,
                onOpenSimulator = {
                    showScheduler = false
                    showSimulator = !showSimulator
                },
                onOpenScheduler = {
                    showSimulator = false
                    showScheduler = !showScheduler
                },
                onToggleEnabled = { enable ->
                    if (enable) handleStartApp() else handleStopApp()
                }
            )
        },
        bottomBar = {
            BrutalBottomBar(
                selectedTab = if (showSimulator || showScheduler) -1 else selectedTab,
                onSelectTab = {
                    showSimulator = false
                    showScheduler = false
                    selectedTab = it
                }
            )
        },
        containerColor = palette.canvas
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AppControlBar(
                isRunning = isEnabled,
                onStart = { handleStartApp() },
                onStop = { handleStopApp() },
                onRequestReset = { showResetDialog = true }
            )

            PermissionBanner(
                hasPermissions = hasPermissions,
                isCallScreeningRoleHeld = isCallScreeningRoleHeld,
                onRequestPermissions = onRequestPermissions,
                onRequestCallScreeningRole = onRequestCallScreeningRole
            )

            StatsRow(
                totalCalls = totalCalls,
                urgentCount = urgentCount,
                spamCount = spamCount,
                formattedMoneyTotal = MoneyReceivedParser.formatAmount(allTimeInr)
            )

            Box(modifier = Modifier.weight(1f)) {
                key(resetVersion) {
                    if (showScheduler) {
                        SoundScheduleScreen(context = context, schedules = soundSchedules)
                    } else if (showSimulator) {
                        SimulatorScreen(context = context)
                    } else {
                        when (selectedTab) {
                            0 -> InboxScreen(callLogs = callLogs, context = context)
                            1 -> PriorityScreen(
                                context = context,
                                prefs = prefs,
                                priorities = priorities,
                                callLogs = callLogs,
                                transactions = transactions,
                                onOpenScheduler = { showScheduler = true }
                            )
                            2 -> JarvisScreen(
                                context = context,
                                prefs = prefs,
                                ownerName = ownerName,
                                callLogs = callLogs,
                                spamLogs = spamLogs,
                                transactions = transactions,
                                onAssistantEnabledChanged = { enabled ->
                                    if (enabled) handleStartApp() else handleStopApp()
                                },
                                onBrutalDarkModeChanged = onBrutalDarkModeChanged
                            )
                            3 -> SpamScreen(spamLogs = spamLogs, context = context)
                            4 -> MoneyScreen(
                                transactions = transactions,
                                todayTotalInr = todayInr,
                                allTimeTotalInr = allTimeInr,
                                context = context
                            )
                            5 -> OptionsScreen(
                                context = context,
                                prefs = prefs,
                                isCallScreeningRoleHeld = isCallScreeningRoleHeld,
                                brutalDarkMode = brutalDarkMode,
                                isAssistantRunning = isEnabled,
                                onBrutalDarkModeChanged = onBrutalDarkModeChanged,
                                onRequestCallScreeningRole = onRequestCallScreeningRole,
                                onOwnerNameChanged = { ownerName = it },
                                onOpenScheduler = { showScheduler = true },
                                onStartApp = { handleStartApp() },
                                onStopApp = { handleStopApp() },
                                onRequestReset = { showResetDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        ResetConfirmationDialog(
            onDismiss = { showResetDialog = false },
            onResetSettingsOnly = { handleResetApp(wipeDatabase = false) },
            onFullFactoryReset = { handleResetApp(wipeDatabase = true) }
        )
    }
}

@Composable
private fun BrutalBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val palette = LocalBrutalPalette.current
    val items: List<Triple<String, ImageVector, Color>> = listOf(
        Triple("INBOX", Icons.Default.Inbox, BrutalCyan),
        Triple("VIP", Icons.Default.Star, BrutalYellow),
        Triple("JARVIS", Icons.Default.AutoAwesome, BrutalOrange),
        Triple("SPAM", Icons.Default.Shield, BrutalRed),
        Triple("MONEY", Icons.Default.AccountBalanceWallet, BrutalLime),
        Triple("OPTS", Icons.Default.Tune, BrutalViolet)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(palette.border)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEachIndexed { index, (label, icon, accent) ->
                val selected = selectedTab == index
                val shape = RoundedCornerShape(5.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(if (selected) accent else palette.surface)
                        .then(
                            if (selected) Modifier.border(2.dp, palette.border, shape)
                            else Modifier
                        )
                        .clickable { onSelectTab(index) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        icon,
                        contentDescription = label,
                        tint = if (selected) Color(0xFF111111) else palette.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = if (selected) Color(0xFF111111) else palette.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
