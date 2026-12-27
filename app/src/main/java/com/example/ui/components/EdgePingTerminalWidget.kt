package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.PingLogEntry
import com.example.ui.theme.AlertRose
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.VerifiedEmerald

private enum class TerminalLogFilter { ALL, OK, FAIL }

@Composable
fun EdgePingTerminalWidget(
    language: AppLanguage,
    logs: List<PingLogEntry>,
    isPaused: Boolean,
    onTogglePause: () -> Unit,
    onPingNow: () -> Unit,
    onClearLogs: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf(TerminalLogFilter.ALL) }

    val filtered = remember(logs, filter) {
        when (filter) {
            TerminalLogFilter.ALL -> logs
            TerminalLogFilter.OK -> logs.filter { it.success }
            TerminalLogFilter.FAIL -> logs.filter { !it.success }
        }
    }

    val passCount = remember(logs) { logs.count { it.success } }
    val failCount = remember(logs) { logs.count { !it.success } }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("edge_ping_terminal_widget"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, AlphaTheme.colors.emeraldAccent.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = null,
                        tint = AlphaTheme.colors.emeraldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (language == AppLanguage.AR) "طرفية سجلات فحص Anycast الحية" else "Live Anycast Ping Terminal Console",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "تسجيل مباشر لنجاح وفشل فحص العقد • ناجح $passCount / فشل $failCount"
                            } else {
                                "Real-time PASS & FAIL check stream • OK $passCount / ERR $failCount"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier.testTag("terminal_pause_toggle")
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (isPaused) "Resume stream" else "Pause stream",
                            tint = AlphaTheme.colors.goldAccent
                        )
                    }
                    IconButton(
                        onClick = onPingNow,
                        modifier = Modifier.testTag("terminal_ping_now")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Radar,
                            contentDescription = "Sweep Now",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = {
                            val text = filtered.joinToString("\n") { e ->
                                "[${e.timestampCairo}] [${if (e.success) "PASS" else "FAIL"}] ${e.nodeCode} (${e.probeHost}) -> ${e.detail}"
                            }
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Anycast Ping Log", text))
                            onShowMessage(
                                if (language == AppLanguage.AR) "تم نسخ سجل الطرفية" else "Terminal log copied"
                            )
                        },
                        modifier = Modifier.testTag("terminal_copy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy Log",
                            tint = AlphaTheme.colors.emeraldAccent
                        )
                    }
                    IconButton(
                        onClick = onClearLogs,
                        modifier = Modifier.testTag("terminal_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CleaningServices,
                            contentDescription = "Clear Log",
                            tint = AlphaTheme.colors.roseAccent
                        )
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filter == TerminalLogFilter.ALL,
                        onClick = { filter = TerminalLogFilter.ALL },
                        label = { Text("ALL (${logs.size})", fontFamily = JetBrainsMonoFontFamily) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("terminal_filter_all")
                    )
                }
                item {
                    FilterChip(
                        selected = filter == TerminalLogFilter.OK,
                        onClick = { filter = TerminalLogFilter.OK },
                        label = { Text("PASS ($passCount)", fontFamily = JetBrainsMonoFontFamily) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("terminal_filter_ok")
                    )
                }
                item {
                    FilterChip(
                        selected = filter == TerminalLogFilter.FAIL,
                        onClick = { filter = TerminalLogFilter.FAIL },
                        label = { Text("FAIL ($failCount)", fontFamily = JetBrainsMonoFontFamily) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("terminal_filter_fail")
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF040811),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isPaused) SovereignGold else VerifiedEmerald)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isPaused) "STREAM PAUSED" else "root@alphadatapulse:~# ping -4 -tcp443 anycast",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (isPaused) SovereignGold else VerifiedEmerald
                            )
                        }
                    }

                    if (filtered.isEmpty()) {
                        Text(
                            text = if (language == AppLanguage.AR) "بانتظار قراءات البينغ..." else "Awaiting next live Anycast sweep...",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = Color(0xFF94A3B8),
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(176.dp)
                                .testTag("terminal_log_list"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(filtered, key = { it.id }) { entry ->
                                val tagColor = if (entry.success) VerifiedEmerald else AlertRose
                                val badge = if (entry.success) "PASS" else "FAIL"
                                Text(
                                    text = "[${entry.timestampCairo}] [$badge] ${entry.nodeCode} (${entry.probeHost}) -> ${entry.detail}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = tagColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
