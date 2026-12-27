package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.DnsFailoverState
import com.example.domain.DnsRecordType
import com.example.domain.LatencySampleTick
import com.example.domain.LiveTimeSnapshot
import com.example.domain.NodeTelemetry
import com.example.domain.PingLogEntry
import com.example.domain.SslDnsInspectionReport
import com.example.ui.components.ClusterHealthMonitorWidget
import com.example.ui.components.CopyrightSealFooterCard
import com.example.ui.components.DnsFailoverAndHeatmapWidget
import com.example.ui.components.EdgePingTerminalWidget
import com.example.ui.components.GlobalNodesMapWidget
import com.example.ui.components.SslDnsInspectorWidget
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun TelemetryScreen(
    language: AppLanguage,
    liveTime: LiveTimeSnapshot,
    telemetryList: List<NodeTelemetry>,
    latencyWindow60s: List<LatencySampleTick>,
    pingLogs: List<PingLogEntry>,
    isPingStreamPaused: Boolean,
    dnsFailoverState: DnsFailoverState,
    isInspectingSslDns: Boolean,
    sslDnsReport: SslDnsInspectionReport?,
    onRefreshProbe: () -> Unit,
    onTogglePingStreamPause: () -> Unit,
    onClearPingLogs: () -> Unit,
    onToggleRegionFailover: (String) -> Unit,
    onRestoreAllFailoverRegions: () -> Unit,
    onInspectSslAndDns: (String, DnsRecordType) -> Unit,
    onSealSslDnsReport: (SslDnsInspectionReport) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val onlineCount = telemetryList.count { it.isOnline }
    val avgRtt = telemetryList.mapNotNull { it.currentLatencyMs }.takeIf { it.isNotEmpty() }?.average()?.toInt()

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("telemetry_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .testTag("telemetry_lazy_column"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Filled.Sensors,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (language == AppLanguage.AR) "مركز القياس الشبكي الحي و SSL/DNS" else "Live Edge Telemetry & SSL/DNS Center",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (language == AppLanguage.AR) {
                                        "خريطة Anycast العالمية، منحنى 60 ثانية، طرفية البينغ، ومراقبة الشهادات"
                                    } else {
                                        "Anycast edge map, 60s latency line chart, ping terminal & TLS/DNS inspector"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AlphaTheme.colors.emeraldContainer,
                            border = BorderStroke(1.dp, AlphaTheme.colors.emeraldAccent)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "$onlineCount/${telemetryList.size} ON",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = AlphaTheme.colors.emeraldAccent
                                )
                                Text(
                                    text = avgRtt?.let { "${it}ms AVG" } ?: "PROBING",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = AlphaTheme.colors.goldAccent
                                )
                            }
                        }
                    }
                }
            }

            item {
                GlobalNodesMapWidget(
                    language = language,
                    telemetryList = telemetryList
                )
            }

            item {
                ClusterHealthMonitorWidget(
                    language = language,
                    telemetryList = telemetryList,
                    onRefreshProbe = onRefreshProbe,
                    latencyWindow60s = latencyWindow60s
                )
            }

            item {
                EdgePingTerminalWidget(
                    language = language,
                    logs = pingLogs,
                    isPaused = isPingStreamPaused,
                    onTogglePause = onTogglePingStreamPause,
                    onPingNow = onRefreshProbe,
                    onClearLogs = onClearPingLogs,
                    onShowMessage = onShowMessage
                )
            }

            item {
                SslDnsInspectorWidget(
                    language = language,
                    isInspecting = isInspectingSslDns,
                    report = sslDnsReport,
                    onInspectHost = onInspectSslAndDns,
                    onSealReport = onSealSslDnsReport
                )
            }

            item {
                DnsFailoverAndHeatmapWidget(
                    language = language,
                    failoverState = dnsFailoverState,
                    onToggleRegionOutage = onToggleRegionFailover,
                    onRestoreAllRegions = onRestoreAllFailoverRegions
                )
            }

            item {
                CopyrightSealFooterCard(language = language, liveTime = liveTime)
            }
        }
    }
}
