package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.EnterpriseApiConfig
import com.example.data.local.TimestampCertificateEntity
import com.example.data.local.WebhookTestResult
import com.example.domain.AppLanguage
import com.example.domain.BiText
import com.example.domain.BrandConstants
import com.example.domain.CryptoTimestampEngine
import com.example.domain.LiveSecurityAuditReport
import com.example.domain.LiveTimeSnapshot
import com.example.domain.PrivacyShieldSettings
import com.example.domain.ReceiptFormatter
import com.example.ui.components.CopyrightSealFooterCard
import com.example.ui.components.EnterpriseApiSettingsCard
import com.example.ui.components.SecurityPrivacyCenterWidget
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.VerifiedEmerald

@Composable
fun DocumentationVaultScreen(
    language: AppLanguage,
    liveTime: LiveTimeSnapshot,
    certificates: List<TimestampCertificateEntity>,
    enterpriseConfig: EnterpriseApiConfig,
    isTestingWebhook: Boolean,
    webhookTestResult: WebhookTestResult?,
    privacySettings: PrivacyShieldSettings = PrivacyShieldSettings(),
    isAuditingSecurity: Boolean = false,
    securityAuditReport: LiveSecurityAuditReport? = null,
    onUpdatePrivacySettings: (PrivacyShieldSettings) -> Unit = {},
    onRunSecurityAudit: (String) -> Unit = {},
    onSaveEnterpriseConfig: (EnterpriseApiConfig) -> Unit,
    onTestWebhook: (EnterpriseApiConfig) -> Unit,
    onCreateCertificate: (String, String, String, String, String) -> Unit,
    onDeleteCertificate: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingDownloadCert by remember { mutableStateOf<TimestampCertificateEntity?>(null) }

    val saveReceiptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        val cert = pendingDownloadCert
        if (uri != null && cert != null) {
            runCatching {
                val receiptHtml = ReceiptFormatter.buildCertificateHtmlReceipt(cert)
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(receiptHtml.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onShowMessage(
                    if (language == AppLanguage.AR) {
                        "تم تحميل شهادة التوثيق ${cert.certificateCode} كإيصال رسمي"
                    } else {
                        "Downloaded verification receipt for ${cert.certificateCode}"
                    }
                )
            }.onFailure {
                onShowMessage(
                    if (language == AppLanguage.AR) "تعذر حفظ الإيصال" else "Failed to save receipt"
                )
            }
        }
        pendingDownloadCert = null
    }

    val categories = remember {
        listOf(
            BiText("تطبيق جوال", "Mobile App"),
            BiText("موقع إلكتروني", "Website"),
            BiText("وثيقة رسمية", "Official Document"),
            BiText("مشروع برمجي", "Software Project")
        )
    }

    var projectTitle by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf(BrandConstants.BRAND_SIGNATURE) }
    var selectedCategoryIndex by remember { mutableStateOf(0) }
    var resourceUrl by remember { mutableStateOf(BrandConstants.OFFICIAL_PORTAL_URL) }
    var notes by remember { mutableStateOf("") }
    val verifiedMap = remember { mutableStateMapOf<Int, Boolean>() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_dopamine_seal),
                            contentDescription = "Anti-Tamper Copyright Shield",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFF060C18).copy(alpha = 0.35f),
                                            Color(0xFF060C18).copy(alpha = 0.92f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (language == AppLanguage.AR) "خزنة التوثيق ومنع التلاعب" else "Anti-Tamper & Copyright Vault",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = if (language == AppLanguage.AR) {
                                    "توثيق زمني دقيق ببصمة SHA-256 وتحميل إيصال شهادة حقوق النشر (${BrandConstants.BRAND_SIGNATURE})."
                                } else {
                                    "Cryptographic SHA-256 timestamping & downloadable verification receipts (${BrandConstants.BRAND_SIGNATURE})."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (language == AppLanguage.AR) "إصدار شهادة توثيق جديدة" else "Issue New Timestamp Certificate",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = projectTitle,
                            onValueChange = { projectTitle = it },
                            label = { Text(if (language == AppLanguage.AR) "اسم المشروع أو الوثيقة" else "Project or Document Title") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_title_input")
                        )

                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it },
                            label = { Text(if (language == AppLanguage.AR) "صاحب الحقوق / الجهة الموثقة" else "Rights Holder / Owner") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_owner_input")
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories.indices.toList()) { idx ->
                                FilterChip(
                                    selected = selectedCategoryIndex == idx,
                                    onClick = { selectedCategoryIndex = idx },
                                    label = { Text(categories[idx].get(language)) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = resourceUrl,
                            onValueChange = { resourceUrl = it },
                            label = { Text(if (language == AppLanguage.AR) "رابط التوزيع الإلكتروني أو النطاق" else "Distribution URL or Domain") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_url_input")
                        )

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text(if (language == AppLanguage.AR) "ملاحظات التوثيق والإصدار" else "Documentation & Release Notes") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_notes_input")
                        )

                        Button(
                            onClick = {
                                val title = projectTitle.ifBlank {
                                    if (language == AppLanguage.AR) "وثيقة منصة ALPHA DATAPULSE" else "ALPHA DATAPULSE Verified Asset"
                                }
                                val owner = ownerName.ifBlank { BrandConstants.BRAND_SIGNATURE }
                                val cat = categories[selectedCategoryIndex].en
                                onCreateCertificate(title, owner, cat, resourceUrl, notes)
                                projectTitle = ""
                                notes = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("seal_certificate_button"),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (language == AppLanguage.AR) "توثيق وإصدار بصمة SHA-256" else "Seal & Generate SHA-256 Proof"
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = if (language == AppLanguage.AR) {
                        "سجل الشهادات الموثقة (${certificates.size})"
                    } else {
                        "Sealed Certificates Registry (${certificates.size})"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(certificates, key = { it.id }) { cert ->
                CertificateCard(
                    cert = cert,
                    language = language,
                    verifiedState = verifiedMap[cert.id],
                    onVerify = {
                        val valid = CryptoTimestampEngine.verifyCertificateIntegrity(
                            projectTitle = cert.projectTitle,
                            ownerName = cert.ownerName,
                            category = cert.category,
                            resourceUrl = cert.resourceUrl,
                            notes = cert.notes,
                            utcIso = cert.utcTime,
                            epochMillis = cert.epochMillis,
                            expectedHash = cert.sha256Hash
                        )
                        verifiedMap[cert.id] = valid
                        val msg = if (valid) {
                            if (language == AppLanguage.AR) "تم التحقق: البصمة سليمة ولم يتم التلاعب بالوثيقة" else "Verified: SHA-256 seal intact — zero tampering"
                        } else {
                            if (language == AppLanguage.AR) "تحذير: عدم تطابق في التوقيع" else "Warning: Signature mismatch"
                        }
                        onShowMessage(msg)
                    },
                    onDownloadReceipt = {
                        pendingDownloadCert = cert
                        saveReceiptLauncher.launch("${cert.certificateCode}_Certificate_Receipt.html")
                    },
                    onCopyHash = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("SHA-256 Seal", cert.sha256Hash))
                        onShowMessage(
                            if (language == AppLanguage.AR) "تم نسخ بصمة SHA-256" else "SHA-256 hash copied"
                        )
                    },
                    onShare = {
                        val body = buildString {
                            appendLine("=== ${cert.platformName} ===")
                            appendLine("Verified Branding: ${cert.brandSignature}")
                            appendLine("Certificate Code: ${cert.certificateCode}")
                            appendLine("Project / Document: ${cert.projectTitle}")
                            appendLine("Rights Holder: ${cert.ownerName}")
                            appendLine("Category: ${cert.category}")
                            appendLine("URL: ${cert.resourceUrl}")
                            appendLine("Cairo Timestamp (EET): ${cert.cairoTime}")
                            appendLine("UTC Timestamp: ${cert.utcTime}")
                            appendLine("Epoch (ms): ${cert.epochMillis}")
                            append("SHA-256 Seal: ${cert.sha256Hash}")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "${cert.certificateCode} — ${cert.brandSignature}")
                            putExtra(Intent.EXTRA_TEXT, body)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Certificate"))
                    },
                    onDelete = { onDeleteCertificate(cert.id) }
                )
            }

            item {
                SecurityPrivacyCenterWidget(
                    language = language,
                    privacySettings = privacySettings,
                    isAuditing = isAuditingSecurity,
                    auditReport = securityAuditReport,
                    onUpdatePrivacySettings = onUpdatePrivacySettings,
                    onRunSecurityAudit = onRunSecurityAudit,
                    onShowMessage = onShowMessage
                )
            }

            item {
                EnterpriseApiSettingsCard(
                    language = language,
                    config = enterpriseConfig,
                    isTestingWebhook = isTestingWebhook,
                    webhookTestResult = webhookTestResult,
                    onSaveConfig = onSaveEnterpriseConfig,
                    onTestWebhook = onTestWebhook
                )
            }

            item {
                CopyrightSealFooterCard(language = language, liveTime = liveTime)
            }
        }
    }
}

@Composable
private fun CertificateCard(
    cert: TimestampCertificateEntity,
    language: AppLanguage,
    verifiedState: Boolean?,
    onVerify: () -> Unit,
    onDownloadReceipt: () -> Unit,
    onCopyHash: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(
            1.dp,
            if (verifiedState == true) VerifiedEmerald else SovereignGold.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SovereignGold.copy(alpha = 0.16f),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = SovereignGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${cert.certificateCode} • ${cert.brandSignature}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SovereignGold
                        )
                    }
                }
                Row {
                    IconButton(onClick = onCopyHash) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy SHA-256",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share Certificate",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete Certificate",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Text(
                text = cert.projectTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${cert.ownerName} • ${cert.category}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (cert.resourceUrl.isNotBlank()) {
                Text(
                    text = cert.resourceUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "CAIRO: ${cert.cairoTime} | UTC: ${cert.utcTime}",
                style = MaterialTheme.typography.labelSmall,
                color = SovereignGold
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    text = "SHA-256: ${cert.sha256Hash}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = VerifiedEmerald,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onVerify,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("verify_cert_${cert.id}"),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, VerifiedEmerald)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GppGood,
                        contentDescription = null,
                        tint = VerifiedEmerald,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = when (verifiedState) {
                            true -> if (language == AppLanguage.AR) "موثقة" else "Verified"
                            false -> if (language == AppLanguage.AR) "غير متطابق" else "Mismatch"
                            null -> if (language == AppLanguage.AR) "فحص السلامة" else "Verify"
                        },
                        color = VerifiedEmerald,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onDownloadReceipt,
                    modifier = Modifier
                        .weight(1.15f)
                        .height(48.dp)
                        .testTag("download_receipt_${cert.id}"),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SovereignGold,
                        contentColor = Color(0xFF261A00)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "تحميل الإيصال" else "Receipt",
                        maxLines = 1
                    )
                }
            }
        }
    }
}
