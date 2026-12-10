package com.mathesh.callassistant.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.mathesh.callassistant.CallAssistantApp
import com.mathesh.callassistant.detector.MoneyReceivedParser
import com.mathesh.callassistant.ui.components.AppHeader
import com.mathesh.callassistant.ui.components.PermissionBanner
import com.mathesh.callassistant.ui.components.StatsRow
import com.mathesh.callassistant.ui.screens.*
import com.mathesh.callassistant.ui.theme.*
import com.mathesh.callassistant.util.PreferenceHelper
import java.util.Calendar

@Composable
fun HomeScreen(
    hasPermissions: Boolean,
    isCallScreeningRoleHeld: Boolean,
    initialTab: Int = 0,
    onRequestPermissions: () -> Unit,
    onRequestCallScreeningRole: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferenceHelper(context) }

    var isEnabled by remember { mutableStateOf(prefs.isAssistantEnabled) }
    var ownerName by remember { mutableStateOf(prefs.ownerName) }
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    val db = CallAssistantApp.instance.database
    val callLogs by db.callLogDao().getAllLogs().collectAsState(initial = emptyList())
    val spamLogs by db.callLogDao().getSpamLogs().collectAsState(initial = emptyList())
    val transactions by db.moneyTransactionDao().getAllTransactions().collectAsState(initial = emptyList())

    val totalCalls by db.callLogDao().getTotalCallsCount().collectAsState(initial = 0)
    val repliesCount by db.callLogDao().getRepliesCount().collectAsState(initial = 0)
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
                onToggleEnabled = {
                    isEnabled = it
                    prefs.isAssistantEnabled = it
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = CardBackground) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Inbox, contentDescription = "Inbox") },
                    label = { Text("Inbox", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Shield, contentDescription = "Spam") },
                    label = { Text("Spam", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = "Money") },
                    label = { Text("Money", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.PlayArrow, contentDescription = "Test") },
                    label = { Text("Test", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.Tune, contentDescription = "Options") },
                    label = { Text("Options", fontSize = 11.sp) }
                )
            }
        },
        containerColor = DarkNavy
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PermissionBanner(
                hasPermissions = hasPermissions,
                isCallScreeningRoleHeld = isCallScreeningRoleHeld,
                onRequestPermissions = onRequestPermissions,
                onRequestCallScreeningRole = onRequestCallScreeningRole
            )

            StatsRow(
                totalCalls = totalCalls,
                repliesCount = repliesCount,
                spamCount = spamCount,
                formattedMoneyTotal = MoneyReceivedParser.formatAmount(allTimeInr)
            )

            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    0 -> InboxScreen(callLogs = callLogs, context = context)
                    1 -> SpamScreen(spamLogs = spamLogs, context = context)
                    2 -> MoneyScreen(
                        transactions = transactions,
                        todayTotalInr = todayInr,
                        allTimeTotalInr = allTimeInr,
                        context = context
                    )
                    3 -> SimulatorScreen(context = context)
                    4 -> OptionsScreen(
                        context = context,
                        prefs = prefs,
                        isCallScreeningRoleHeld = isCallScreeningRoleHeld,
                        onRequestCallScreeningRole = onRequestCallScreeningRole,
                        onOwnerNameChanged = { ownerName = it }
                    )
                }
            }
        }
    }
}
