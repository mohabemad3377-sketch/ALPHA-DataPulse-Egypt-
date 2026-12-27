package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Https
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.BrandConstants
import com.example.domain.DnsRecordType
import com.example.domain.SslDnsInspectionReport
import com.example.ui.theme.AlertRose
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.VerifiedEmerald

@Composable
fun SslDnsInspectorWidget(
    language: AppLanguage,
    isInspecting: Boolean,
    report: SslDnsInspectionReport?,
    onInspectHost: (String, DnsRecordType) -> Unit,
    onSealReport: (SslDnsInspectionReport) -> Unit,
    modifier: Modifier = Modifier
) {
    var hostInput by rememberSaveable { mutableStateOf(BrandConstants.OFFICIAL_DOMAIN) }
    var selectedType by rememberSaveable { mutableStateOf(DnsRecordType.A) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ssl_dns_inspector_widget"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Https,
                    contentDescription = null,
                    tint = AlphaTheme.colors.emeraldAccent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (language == AppLanguage.AR) {
                            "فاحص شهادات SSL/TLS وانتشار DNS العالمي"
                        } else {
                            "Live SSL Certificate & DNS Propagation Inspector"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (language == AppLanguage.AR) {
                            "مصافحة TLS X.509 فورية ومقارنة 3 مزودات DoH عالمية (Cloudflare / Google / Quad9)"
                        } else {
                            "Live X.509 TLS handshake & multi-resolver DoH propagation matrix"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = hostInput,
                onValueChange = { hostInput = it },
                label = {
                    Text(if (language == AppLanguage.AR) "النطاق أو المضيف (مثال: google.com)" else "Hostname (e.g. alphadatapulse.eg)")
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ssl_dns_host_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DnsRecordType.entries) { recType ->
                    FilterChip(
                        selected = selectedType == recType,
                        onClick = { selectedType = recType },
                        label = {
                            Text(
                                text = recType.label,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dns_type_${recType.label.lowercase()}")
                    )
                }
            }

            Button(
                onClick = { onInspectHost(hostInput, selectedType) },
                enabled = !isInspecting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("ssl_dns_inspect_button"),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                if (isInspecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (language == AppLanguage.AR) "جاري فحص SSL و DNS..." else "Inspecting TLS & DNS...")
                } else {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (language == AppLanguage.AR) "فحص الشهادة وانتشار DNS الآن" else "Inspect SSL & DNS Propagation"
                    )
                }
            }

            if (report != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))

                // 1. Live TLS / X.509 Certificate Result Card
                val tls = report.tls
                val extended = AlphaTheme.colors
                val tlsHealthy = tls.reachable && tls.daysRemaining > 14
                val tlsAccent = when {
                    !tls.reachable -> extended.roseAccent
                    tls.daysRemaining <= 14 -> extended.goldAccent
                    else -> extended.emeraldAccent
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, tlsAccent.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("ssl_certificate_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TLS X.509 • ${report.host}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = tlsAccent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, tlsAccent)
                            ) {
                                Text(
                                    text = if (tls.reachable) {
                                        if (tlsHealthy) "${tls.daysRemaining}d VALID" else "${tls.daysRemaining}d EXPIRING"
                                    } else {
                                        "OFFLINE"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = tlsAccent,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (tls.reachable) {
                            Text(
                                text = "${tls.protocol} • ${tls.cipherSuite} (${tls.handshakeMs} ms)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (language == AppLanguage.AR) {
                                    "المُصدر: ${tls.issuerCn} | ينتهي: ${tls.validToIso}"
                                } else {
                                    "Issuer: ${tls.issuerCn} • Expires: ${tls.validToIso}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (tls.sanDomains.isNotEmpty()) {
                                Text(
                                    text = "SANs: ${tls.sanDomains.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (tls.sha256Fingerprint.isNotBlank()) {
                                Text(
                                    text = "SHA-256 FP: ${tls.sha256Fingerprint.take(47)}...",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = extended.goldAccent
                                )
                            }
                        } else {
                            Text(
                                text = tls.errorReason ?: "TLS handshake failed",
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.roseAccent
                            )
                        }
                    }
                }

                // 2. Multi-Resolver DNS Propagation Matrix
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Dns, contentDescription = null, tint = extended.goldAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "انتشار سجلات ${report.recordType.label} العالمي"
                            } else {
                                "${report.recordType.label} Global DNS Propagation"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = extended.emeraldContainer,
                        border = BorderStroke(1.dp, extended.emeraldAccent)
                    ) {
                        Text(
                            text = "${report.consensusPercent}% SYNC",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = extended.emeraldAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    report.dnsChecks.forEach { chk ->
                        val rowColor = if (chk.reachable && chk.statusCode == 0) VerifiedEmerald else if (chk.reachable) SovereignGold else AlertRose
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF050B16),
                            border = BorderStroke(1.dp, rowColor.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${chk.resolverName} (${chk.endpointLabel})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${chk.statusText} • ${chk.latencyMs}ms" + (chk.minTtlSeconds?.let { " • TTL ${it}s" } ?: ""),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = rowColor
                                    )
                                }
                                val summary = when {
                                    chk.records.isNotEmpty() -> chk.records.joinToString(" | ")
                                    chk.errorReason != null -> chk.errorReason
                                    else -> "No ${report.recordType.label} answer returned"
                                }
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { onSealReport(report) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("seal_ssl_dns_button"),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, AlphaTheme.colors.goldAccent)
                ) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = AlphaTheme.colors.goldAccent, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "توثيق فحص SSL/DNS بختم PQC" else "Seal SSL & DNS Proof in Vault",
                        color = AlphaTheme.colors.goldAccent
                    )
                }
            }
        }
    }
}
