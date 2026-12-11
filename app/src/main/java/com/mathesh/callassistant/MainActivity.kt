package com.mathesh.callassistant

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.mathesh.callassistant.service.AssistantGuardianService
import com.mathesh.callassistant.ui.HomeScreen
import com.mathesh.callassistant.ui.theme.MatheshCallAssistantTheme
import com.mathesh.callassistant.util.PreferenceHelper

class MainActivity : ComponentActivity() {

    private var hasAllPermissions by mutableStateOf(false)
    private var isCallScreeningRoleHeld by mutableStateOf(false)
    private var initialTab by mutableIntStateOf(0)
    private var brutalDarkMode by mutableStateOf(false)

    private val requiredPermissions: Array<String>
        get() {
            val list = mutableListOf(
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.READ_CALL_LOG,
                Manifest.permission.CALL_PHONE,
                Manifest.permission.SEND_SMS,
                Manifest.permission.RECEIVE_SMS,
                Manifest.permission.READ_SMS,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.RECORD_AUDIO
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                list.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            return list.toTypedArray()
        }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            checkPermissions()
            AssistantGuardianService.start(this)
        }

    private val roleLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            checkCallScreeningRole()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initialTab = tabFromIntent(intent)
        brutalDarkMode = PreferenceHelper(this).brutalDarkMode
        checkPermissions()
        checkCallScreeningRole()
        AssistantGuardianService.start(this)

        setContent {
            MatheshCallAssistantTheme(darkTheme = brutalDarkMode) {
                HomeScreen(
                    hasPermissions = hasAllPermissions,
                    isCallScreeningRoleHeld = isCallScreeningRoleHeld,
                    initialTab = initialTab,
                    brutalDarkMode = brutalDarkMode,
                    onBrutalDarkModeChanged = { brutalDarkMode = it },
                    onRequestPermissions = { requestPermissions() },
                    onRequestCallScreeningRole = { requestCallScreeningRole() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        initialTab = tabFromIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        checkPermissions()
        checkCallScreeningRole()
        AssistantGuardianService.start(this)
    }

    private fun tabFromIntent(intent: Intent?): Int {
        return when (intent?.getStringExtra("navigate_tab")) {
            "priority" -> 1
            "jarvis" -> 2
            "spam" -> 3
            "money" -> 4
            "options" -> 5
            "test" -> 6
            "schedule" -> 7
            else -> 0
        }
    }

    private fun checkPermissions() {
        hasAllPermissions = requiredPermissions.all { perm ->
            ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun checkCallScreeningRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            isCallScreeningRoleHeld =
                roleManager?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true
        } else {
            isCallScreeningRoleHeld = true
        }
    }

    private fun requestPermissions() {
        permissionLauncher.launch(requiredPermissions)
    }

    private fun requestCallScreeningRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
                roleLauncher.launch(intent)
            }
        }
    }
}
