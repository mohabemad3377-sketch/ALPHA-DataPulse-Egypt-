package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BuildCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.ActivityLogItem
import com.example.domain.AppLanguage
import com.example.domain.CryptoTimestampEngine
import com.example.domain.DiagnosticStatus
import com.example.domain.MaintenanceDiagnosticReport
import com.example.domain.OperationsDiagnosticsEngine
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun OperationsMaintenanceWidget(
    language: AppLanguage,
    operatorName: String,
    operatorEmail: String?,
    operatorUid: String?,
    isCloudSyncing: Boolean,
    diagnosticReport: MaintenanceDiagnosticReport?,
    activities: List<ActivityLogItem>,
    onSyncToCloud: () -> Unit,
    onSignOut: (() -> Unit)?,
    onRunMaintenanceCheck: () -> Unit,
    onCompactCache: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    onLockSession: (() -> Unit)? = null,
    redactPiiOnExport: Boolean = false
) {
    val context = LocalContext.current

    val exportReportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        val report = diagnosticReport
        if (uri != null && report != null) {
            runCatching {
                val html = OperationsDiagnosticsEngine.buildMaintenanceReportHtml(
                    report = report,
                    redactPii = redactPiiOnExport
                )
                val out = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Cannot open report destination")
                out.use { it.write(html.toByteArray(Charsets.UTF_8)) }
            }.onSuccess {
                onShowMessage(
                    if (language == AppLanguage.AR) "تم تصدير تقرير الصيانة والتشغيل المعتمد" else "Exported signed maintenance report"
                )
            }.onFailure {
                onShowMessage(
                    if (language == AppLanguage.AR) "تعذر تصدير تقرير الصيانة" else "Failed to export maintenance report"
                )
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val extended = AlphaTheme.colors
        // 1. Authenticated Operator & Cloud Sync Panel
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("operator_session_card"),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.6f))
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
                            imageVector = Icons.Filled.AccountCircle,
                            contentDescription = null,
                            tint = extended.goldAccent,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = operatorName.ifBlank { "Sovereign Operator" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = operatorEmail?.let {
                                    if (redactPiiOnExport) com.example.domain.PdfInvoiceExporter.maskClientName(it) else it
                                } ?: (operatorUid ?: "Authenticated Session"),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = extended.emeraldContainer,
                        border = BorderStroke(1.dp, extended.emeraldAccent)
                    ) {
                        Text(
                            text = if (operatorUid != null) "CLOUD ON" else "LOCAL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = extended.emeraldAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSyncToCloud,
                        enabled = !isCloudSyncing,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cloud_sync_button"),
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCloudSyncing) {
                                if (language == AppLanguage.AR) "جاري المزامنة..." else "Syncing..."
                            } else {
                                if (language == AppLanguage.AR) "مزامنة سحابية" else "Cloud Sync"
                            },
                            maxLines = 1
                        )
                    }

                    if (onLockSession != null) {
                        OutlinedButton(
                            onClick = onLockSession,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("operator_biometric_lock_button"),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.8f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.goldAccent)
                        ) {
                            Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (language == AppLanguage.AR) "قفل" else "Lock", maxLines = 1)
                        }
                    }

                    if (onSignOut != null) {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("sign_out_button"),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, extended.roseAccent.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.roseAccent)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (language == AppLanguage.AR) "خروج" else "Sign Out", maxLines = 1)
                        }
                    }
                }
            }
        }

        // 2. Comprehensive Operations & Maintenance Center
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("operations_maintenance_card"),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.BuildCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (language == AppLanguage.AR) "مركز التشغيل والصيانة الشامل" else "Operations & Maintenance Diagnostics",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "مراجعة قاعدة البيانات والتشفير وجسر الويب ومجسات Anycast"
                            } else {
                                "Full self-check across Room DB, PQC Vault, Google Sync & WebBridge"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRunMaintenanceCheck,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("run_maintenance_check_button"),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Icon(Icons.Filled.PlayCircleFilled, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (language == AppLanguage.AR) "فحص شامل" else "Run Diagnostics", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onCompactCache,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("compact_cache_button"),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(if (language == AppLanguage.AR) "صيانة" else "Optimize", maxLines = 1)
                    }
                }

                if (diagnosticReport != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cairo: ${diagnosticReport.executedAtCairo} • PASS ${diagnosticReport.healthyCount}/${diagnosticReport.checks.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = extended.goldAccent
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = extended.emeraldContainer,
                            border = BorderStroke(1.dp, extended.emeraldAccent)
                        ) {
                            Text(
                                text = "${diagnosticReport.scorePercent}%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = extended.emeraldAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    diagnosticReport.checks.forEach { chk ->
                        val tint = when (chk.status) {
                            DiagnosticStatus.PASS -> extended.emeraldAccent
                            DiagnosticStatus.WARN -> extended.goldAccent
                            DiagnosticStatus.FAIL -> extended.roseAccent
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, tint.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (chk.status == DiagnosticStatus.PASS) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                    contentDescription = chk.status.name,
                                    tint = tint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chk.title.get(language),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = chk.detail.get(language),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = chk.metric,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = tint
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            exportReportLauncher.launch(
                                CryptoTimestampEngine.sanitizeDownloadFilename(
                                    "AlphaDataPulse_Diagnostics.html",
                                    "Diagnostics.html"
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_maintenance_report_button"),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, extended.goldAccent)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = extended.goldAccent, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (language == AppLanguage.AR) "تصدير تقرير الصيانة المختوم HTML" else "Export Signed Diagnostic Report",
                            color = extended.goldAccent
                        )
                    }
                }
            }
        }

        // 3. Integrated App & Web Activity Timeline
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("integrated_activity_timeline"),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = extended.goldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "سجل الأنشطة الموحد (التطبيق + الويب)" else "Unified App & Web Portal Activity Feed",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (activities.isEmpty()) {
                    Text(
                        text = if (language == AppLanguage.AR) "لا توجد أنشطة مسجلة بعد" else "No recorded activities yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    activities.take(10).forEach { act ->
                        val pillColor = when (act.surface) {
                            "WEB" -> extended.azureAccent
                            "CLOUD" -> extended.goldAccent
                            "MAINT" -> extended.emeraldAccent
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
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
                                        text = act.title,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (act.detail.isNotBlank()) {
                                        Text(
                                            text = act.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                    Text(
                                        text = act.cairoTime,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = pillColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, pillColor.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = act.surface,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = pillColor,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
