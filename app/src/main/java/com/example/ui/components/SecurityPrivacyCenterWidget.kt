package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.LiveSecurityAuditReport
import com.example.domain.PrivacyShieldSettings
import com.example.domain.SecurityRemediationGenerator
import com.example.domain.WebDesignAndComparisonCatalog
import com.example.security.BiometricOperatorAuthManager
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun SecurityPrivacyCenterWidget(
    language: AppLanguage,
    privacySettings: PrivacyShieldSettings,
    isAuditing: Boolean,
    auditReport: LiveSecurityAuditReport?,
    onUpdatePrivacySettings: (PrivacyShieldSettings) -> Unit,
    onRunSecurityAudit: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    onLockSession: (() -> Unit)? = null,
    onBiometricVerified: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var targetUrlInput by remember { mutableStateOf(WebDesignAndComparisonCatalog.COMPETITOR_URL) }
    val extended = AlphaTheme.colors
    val bioAvailability = remember(context) { BiometricOperatorAuthManager.checkAvailability(context) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Real Privacy & Screen-Capture Hardening Vault
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("privacy_shield_card"),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, extended.emeraldAccent.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.PrivacyTip,
                        contentDescription = null,
                        tint = extended.emeraldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (language == AppLanguage.AR) "درع الخصوصية وحماية البيانات الصفرية" else "Zero-Tracker Privacy & Hardware Shield",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "ضوابط أمنية فعلية لمنع التتبع وحماية الشاشة وإخفاء الهوية في التصدير"
                            } else {
                                "Active OS & WebView privacy enforcement protecting sessions and PDFs"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                PrivacySwitchRow(
                    title = if (language == AppLanguage.AR) "قفل منع التقاط الشاشة (FLAG_SECURE)" else "Screen Capture & Recording Lock",
                    subtitle = if (language == AppLanguage.AR) {
                        "يمنع تصوير الشاشة أو التسجيل لحماية مفاتيح API والشهادات"
                    } else {
                        "Hardware window lock shielding tokens, keys & tax invoices"
                    },
                    checked = privacySettings.screenCaptureLock,
                    tag = "priv_switch_screen_lock",
                    onCheckedChange = {
                        onUpdatePrivacySettings(privacySettings.copy(screenCaptureLock = it))
                    }
                )

                PrivacySwitchRow(
                    title = if (language == AppLanguage.AR) "وضع منع التتبع الصفرى (Zero-Tracker)" else "Strict Zero-Tracker Cookie Block",
                    subtitle = if (language == AppLanguage.AR) {
                        "تعطيل ملفات ارتباط الطرف الثالث ومؤشرات التتبع في المتصفح المدمج"
                    } else {
                        "Blocks 3rd-party cookies, geolocation & behavioral telemetry"
                    },
                    checked = privacySettings.zeroTrackerMode,
                    tag = "priv_switch_zero_tracker",
                    onCheckedChange = {
                        onUpdatePrivacySettings(privacySettings.copy(zeroTrackerMode = it))
                    }
                )

                PrivacySwitchRow(
                    title = if (language == AppLanguage.AR) "إخفاء الهوية تلقائياً في فواتير PDF" else "Redact Client PII on PDF Exports",
                    subtitle = if (language == AppLanguage.AR) {
                        "تشفير اسم العميل جزئياً عند تصدير الفواتير والمستندات"
                    } else {
                        "Automatically masks client names in exported tax PDF summaries"
                    },
                    checked = privacySettings.redactPiiOnExport,
                    tag = "priv_switch_redact_pii",
                    onCheckedChange = {
                        onUpdatePrivacySettings(privacySettings.copy(redactPiiOnExport = it))
                    }
                )

                PrivacySwitchRow(
                    title = if (language == AppLanguage.AR) "قفل الجلسة بالبصمة الحيوية (Biometric Auth)" else "Biometric Operator Session Lock",
                    subtitle = if (language == AppLanguage.AR) {
                        "حالة المستشعر: ${bioAvailability.label.ar}"
                    } else {
                        "Sensor status: ${bioAvailability.label.en}"
                    },
                    checked = privacySettings.biometricSessionLock,
                    tag = "priv_switch_biometric_lock",
                    onCheckedChange = {
                        onUpdatePrivacySettings(privacySettings.copy(biometricSessionLock = it))
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            BiometricOperatorAuthManager.authenticateOperator(
                                context = context,
                                language = language,
                                onSuccess = { method ->
                                    onBiometricVerified(method)
                                },
                                onError = { _, msg ->
                                    onShowMessage(msg)
                                },
                                onFailedAttempt = {
                                    onShowMessage(
                                        if (language == AppLanguage.AR) "فشل التحقق من البصمة" else "Biometric authentication failed"
                                    )
                                }
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("verify_biometric_now_button"),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, extended.emeraldAccent)
                    ) {
                        Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = extended.emeraldAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (language == AppLanguage.AR) "اختبار البصمة" else "Verify Biometric",
                            color = extended.emeraldAccent,
                            maxLines = 1
                        )
                    }

                    if (onLockSession != null) {
                        OutlinedButton(
                            onClick = onLockSession,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("lock_session_now_button"),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, extended.goldAccent)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = extended.goldAccent, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (language == AppLanguage.AR) "قفل الجلسة" else "Lock Session",
                                color = extended.goldAccent,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 2. Live TLS & HTTP Security Header Auditor
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("live_security_auditor_card"),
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
                        imageVector = Icons.Filled.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (language == AppLanguage.AR) "فاحص الأمان الحي والترويسات (HTTP/TLS)" else "Live TLS & Security Header Auditor",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "افحص ترويسات الحماية لأي موقع واكتشف الثغرات وانسخ إصلاحات A+"
                            } else {
                                "Inspect live HTTPS cipher, HSTS, CSP, Frame & Server leak status"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = targetUrlInput,
                    onValueChange = { targetUrlInput = it },
                    label = { Text(if (language == AppLanguage.AR) "الرابط المستهدف للفحص" else "Target HTTPS URL") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audit_url_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onRunSecurityAudit(targetUrlInput) },
                        enabled = !isAuditing,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("run_security_audit_button"),
                        shape = MaterialTheme.shapes.small
                    ) {
                        if (isAuditing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.EnhancedEncryption, contentDescription = null, modifier = Modifier.size(17.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (language == AppLanguage.AR) "فحص الأمان الآن" else "Run Live Audit",
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val snippet = SecurityRemediationGenerator.generateNginxHardeningSnippet()
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Alpha Hardening Headers", snippet))
                            onShowMessage(
                                if (language == AppLanguage.AR) "تم نسخ إعدادات الحماية A+ (HSTS & CSP)" else "Copied A+ Nginx CSP/HSTS hardening config"
                            )
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("copy_hardening_config_button"),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (language == AppLanguage.AR) "نسخ إصلاح A+" else "Copy A+ Fix",
                            maxLines = 1
                        )
                    }
                }

                if (auditReport != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    if (auditReport.errorMessage != null) {
                        Text(
                            text = "${auditReport.finalHost}: ${auditReport.errorMessage}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${auditReport.finalHost} • HTTP ${auditReport.statusCode} (${auditReport.responseTimeMs}ms)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "TLS: ${auditReport.tlsCipher}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (auditReport.scorePercent >= 80) extended.emeraldContainer else extended.goldContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (auditReport.scorePercent >= 80) extended.emeraldAccent else extended.goldAccent
                                )
                            ) {
                                Text(
                                    text = "${auditReport.scorePercent}%",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (auditReport.scorePercent >= 80) extended.emeraldAccent else extended.goldAccent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (auditReport.disclosedServerHeader.isNotBlank()) {
                            Text(
                                text = auditReport.disclosedServerHeader,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = extended.goldAccent
                            )
                        }

                        auditReport.checks.forEach { chk ->
                            val tint = if (chk.present) extended.emeraldAccent else MaterialTheme.colorScheme.error
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, tint.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = if (chk.present) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${chk.title.get(language)} — ${chk.headerName}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (chk.present) chk.observedValue else chk.recommendation.get(language),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = extended.goldAccent, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "SHA-256 Audit Seal (${auditReport.auditedAtCairo}): ${auditReport.sha256AuditSeal.take(28)}...",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = extended.goldAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacySwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
