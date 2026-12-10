package com.mathesh.callassistant.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathesh.callassistant.ui.theme.BrutalCyan
import com.mathesh.callassistant.ui.theme.BrutalRed
import com.mathesh.callassistant.ui.theme.BrutalYellow

@Composable
fun PermissionBanner(
    hasPermissions: Boolean,
    isCallScreeningRoleHeld: Boolean,
    onRequestPermissions: () -> Unit,
    onRequestCallScreeningRole: () -> Unit
) {
    if (!hasPermissions) {
        BrutalCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            backgroundColor = BrutalRed,
            shadowOffset = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "PERMISSIONS REQUIRED",
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF111111),
                        fontSize = 12.sp
                    )
                    Text(
                        "Grant Phone, SMS, Contacts & Notifications to activate all detectors.",
                        fontSize = 11.sp,
                        color = Color(0xFF111111)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                BrutalCompactButton(
                    text = "GRANT",
                    onClick = onRequestPermissions,
                    containerColor = BrutalYellow
                )
            }
        }
    } else if (!isCallScreeningRoleHeld) {
        BrutalCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            backgroundColor = BrutalCyan,
            shadowOffset = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "LIVE CALL SHIELD READY",
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF111111),
                        fontSize = 12.sp
                    )
                    Text(
                        "Set as Caller ID & Spam App to block spam before it rings.",
                        fontSize = 11.sp,
                        color = Color(0xFF111111)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                BrutalCompactButton(
                    text = "ENABLE",
                    onClick = onRequestCallScreeningRole,
                    containerColor = BrutalYellow
                )
            }
        }
    }
}
