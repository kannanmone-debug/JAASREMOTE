package com.jaas.remote.tvcompanion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jaas.remote.tvcompanion.service.CompanionForegroundService

private val TvBg = Color(0xFF05070B)
private val TvCard = Color(0xFF10151F)
private val TvBorder = Color(0xFF232C3D)
private val TvCyan = Color(0xFF22D3EE)
private val TvEmerald = Color(0xFF34D399)
private val TvCoral = Color(0xFFF87171)
private val TvTextPrimary = Color(0xFFF4F6FA)
private val TvTextSecondary = Color(0xFF9CA3AF)

/**
 * 10-foot Android TV interface for JAAS Remote TV Companion.
 * Service runs ONLY when explicitly started by the user and stops cleanly with Stop Service.
 */
class CompanionMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = TvBg,
                    surface = TvCard,
                    primary = TvCyan,
                    onBackground = TvTextPrimary,
                    onSurface = TvTextPrimary,
                ),
            ) {
                CompanionTvScreen()
            }
        }
    }
}

@Composable
private fun CompanionTvScreen() {
    val context = LocalContext.current
    val snapshot by CompanionForegroundService.snapshot.collectAsStateWithLifecycle()
    var localIp by remember { mutableStateOf("...") }

    LaunchedEffect(snapshot.isRunning) {
        localIp = if (snapshot.isRunning) snapshot.ipAddress else CompanionForegroundService.findLocalIpv4Address()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TvBg)
            .padding(horizontal = 48.dp, vertical = 32.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Header + Status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = TvTextPrimary,
                    )
                    Text(
                        text = "Local Wi-Fi app discovery & launcher — no cloud or ADB",
                        fontSize = 15.sp,
                        color = TvTextSecondary,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (snapshot.isRunning) TvEmerald.copy(alpha = 0.16f) else TvCoral.copy(alpha = 0.16f))
                        .border(
                            1.dp,
                            if (snapshot.isRunning) TvEmerald else TvCoral,
                            RoundedCornerShape(24.dp),
                        )
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (snapshot.isRunning) TvEmerald else TvCoral),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (snapshot.isRunning) stringResource(R.string.status_running) else stringResource(R.string.status_stopped),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (snapshot.isRunning) TvEmerald else TvCoral,
                    )
                }
            }

            // Center cards: Connection Info & Pairing Code
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(TvCard)
                        .border(1.dp, TvBorder, RoundedCornerShape(24.dp))
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("CONNECTION", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TvCyan)
                    Text("IP: $localIp", fontSize = 22.sp, fontFamily = FontFamily.Monospace, color = TvTextPrimary)
                    Text("TLS Port: ${snapshot.port}", fontSize = 18.sp, fontFamily = FontFamily.Monospace, color = TvTextSecondary)
                    Text("Launchable TV Apps: ${snapshot.discoveredAppCount}", fontSize = 16.sp, color = TvTextPrimary)
                    Text("Paired Phones: ${snapshot.pairedClients.size}", fontSize = 16.sp, color = TvTextSecondary)
                    snapshot.lastError?.let { err ->
                        Text(err, fontSize = 14.sp, color = TvCoral)
                    }
                    snapshot.statusMessage?.let { msg ->
                        Text(msg, fontSize = 14.sp, color = TvEmerald)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(TvCard)
                        .border(1.dp, TvBorder, RoundedCornerShape(24.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("PAIRING CODE", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TvCyan)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (snapshot.isRunning) {
                            if (snapshot.pairingLocked) "LOCKED" else snapshot.pairingCode.chunked(3).joinToString(" ")
                        } else {
                            "— — —  — — —"
                        },
                        fontSize = 44.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = if (snapshot.pairingLocked) TvCoral else TvCyan,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (snapshot.isRunning) {
                            "Enter this 6-digit code in JAAS Remote on your phone."
                        } else {
                            "Press Start Service to enable local discovery and pairing."
                        },
                        fontSize = 14.sp,
                        color = TvTextSecondary,
                    )
                }
            }

            // D-Pad friendly bottom actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Button(
                    onClick = {
                        if (snapshot.isRunning) {
                            CompanionForegroundService.sendAction(context, CompanionForegroundService.ACTION_STOP)
                        } else {
                            CompanionForegroundService.start(context)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (snapshot.isRunning) TvCoral else TvCyan,
                        contentColor = Color(0xFF05070B),
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.height(54.dp),
                ) {
                    Text(
                        text = if (snapshot.isRunning) stringResource(R.string.action_stop_service) else stringResource(R.string.action_start_service),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (snapshot.isRunning) {
                    OutlinedButton(
                        onClick = {
                            CompanionForegroundService.sendAction(context, CompanionForegroundService.ACTION_REGENERATE_CODE)
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.height(54.dp),
                    ) {
                        Text(stringResource(R.string.action_regenerate_code), color = TvTextPrimary, fontSize = 16.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            CompanionForegroundService.sendAction(context, CompanionForegroundService.ACTION_REFRESH_APPS)
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.height(54.dp),
                    ) {
                        Text(stringResource(R.string.action_refresh_apps), color = TvTextPrimary, fontSize = 16.sp)
                    }

                    if (snapshot.pairedClients.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                CompanionForegroundService.sendAction(context, CompanionForegroundService.ACTION_UNPAIR_ALL)
                            },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.height(54.dp),
                        ) {
                            Text(stringResource(R.string.action_unpair_all), color = TvCoral, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}
