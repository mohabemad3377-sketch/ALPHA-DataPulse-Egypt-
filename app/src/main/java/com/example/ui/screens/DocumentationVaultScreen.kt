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
import androidx.compose.material.icons.filled.PictureAsPdf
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.local.MemberApplicationEntity
import com.example.data.local.MemberApprovalStatus
import com.example.data.local.TimestampCertificateEntity
import com.example.data.local.WebhookTestResult
import com.example.domain.ActivityLogItem
import com.example.domain.AppLanguage
import com.example.domain.BiText
import com.example.domain.BrandConstants
import com.example.domain.CryptoTimestampEngine
import com.example.domain.GeminiChatTurn
import com.example.domain.GeminiCopilotUiState
import com.example.domain.GeminiPostureBrief
import com.example.domain.LiveSecurityAuditReport
import com.example.domain.LiveTimeSnapshot
import com.example.domain.MaintenanceDiagnosticReport
import com.example.domain.PdfInvoiceExporter
import com.example.domain.PrivacyShieldSettings
import com.example.domain.ReceiptFormatter
import com.example.domain.SigningAlgorithm
import com.example.ui.components.CopyrightSealFooterCard
import com.example.ui.components.EnterpriseApiSettingsCard
import com.example.ui.components.GeminiCopilotWidget
import com.example.ui.components.MemberKycDashboardWidget
import com.example.ui.components.OperationsMaintenanceWidget
import com.example.ui.components.SecurityPrivacyCenterWidget
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

private enum class VaultSection(val tag: String, val label: BiText) {
    ALL("all", BiText("الكل", "All")),
    CERTIFICATES("certificates", BiText("الشهادات", "Certificates")),
    MEMBER_KYC("kyc", BiText("اعتماد الأعضاء KYC", "Member KYC")),
    OPERATIONS("ops", BiText("الصيانة والأمان", "Ops & Security"))
}

@Composable
fun DocumentationVaultScreen(
    language: AppLanguage,
    liveTime: LiveTimeSnapshot,
    certificates: List<TimestampCertificateEntity>,
    enterpriseConfig: EnterpriseApiConfig,
    isTestingWebhook: Boolean,
    webhookTestResult: WebhookTestResult?,
    onSaveEnterpriseConfig: (EnterpriseApiConfig) -> Unit,
    onTestWebhook: (EnterpriseApiConfig) -> Unit,
    onCreateCertificate: (String, String, String, String, String, SigningAlgorithm) -> Unit,
    onDeleteCertificate: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    privacySettings: PrivacyShieldSettings = PrivacyShieldSettings(),
    isAuditingSecurity: Boolean = false,
    securityAuditReport: LiveSecurityAuditReport? = null,
    onUpdatePrivacySettings: (PrivacyShieldSettings) -> Unit = {},
    onRunSecurityAudit: (String) -> Unit = {},
    operatorName: String = "",
    operatorEmail: String? = null,
    operatorUid: String? = null,
    isCloudSyncing: Boolean = false,
    diagnosticReport: MaintenanceDiagnosticReport? = null,
    activities: List<ActivityLogItem> = emptyList(),
    onSyncToCloud: () -> Unit = {},
    onSignOut: (() -> Unit)? = null,
    onRunMaintenanceCheck: () -> Unit = {},
    onCompactCache: () -> Unit = {},
    memberApplications: List<MemberApplicationEntity> = emptyList(),
    vaultFocusKyc: Boolean = false,
    onClearVaultFocus: () -> Unit = {},
    onSubmitMemberApplication: (
        fullName: String,
        nationalIdNumber: String,
        email: String,
        phone: String,
        organizationOrRole: String,
        requestedTier: String,
        notes: String,
        frontIdPhotoPath: String,
        frontIdPhotoSha256: String,
        backIdPhotoPath: String,
        backIdPhotoSha256: String,
        signingAlgorithm: SigningAlgorithm
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onReviewMemberApplication: (
        id: Int,
        newStatus: MemberApprovalStatus,
        reviewerSignature: String,
        reviewerNote: String
    ) -> Unit = { _, _, _, _ -> },
    onDeleteMemberApplication: (Int) -> Unit = {},
    onLockSession: (() -> Unit)? = null,
    onBiometricVerified: (String) -> Unit = {},
    geminiState: GeminiCopilotUiState = GeminiCopilotUiState.Idle,
    geminiChatTurns: List<GeminiChatTurn> = emptyList(),
    geminiPostureBrief: GeminiPostureBrief? = null,
    onAskGemini: (String) -> Unit = {},
    onGenerateGeminiPosture: () -> Unit = {},
    onClearGeminiChat: () -> Unit = {}
) {
    val context = LocalContext.current
    val extended = AlphaTheme.colors
    var pendingDownloadCert by remember { mutableStateOf<TimestampCertificateEntity?>(null) }
    var pendingPdfCert by remember { mutableStateOf<TimestampCertificateEntity?>(null) }
    var pendingDownloadMember by remember { mutableStateOf<MemberApplicationEntity?>(null) }
    var pendingPdfMember by remember { mutableStateOf<MemberApplicationEntity?>(null) }
    var selectedSection by remember { mutableStateOf(VaultSection.ALL) }

    LaunchedEffect(vaultFocusKyc) {
        if (vaultFocusKyc) {
            selectedSection = VaultSection.MEMBER_KYC
            onClearVaultFocus()
        }
    }

    val saveReceiptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        val cert = pendingDownloadCert
        if (uri != null && cert != null) {
            runCatching {
                val receiptHtml = ReceiptFormatter.buildCertificateHtmlReceipt(
                    cert = cert,
                    redactPii = privacySettings.redactPiiOnExport
                )
                val outStream = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Cannot open target document stream")
                outStream.use { stream ->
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

    val savePdfCertLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val cert = pendingPdfCert
        if (uri != null && cert != null) {
            runCatching {
                val pdfBytes = PdfInvoiceExporter.renderCertificatePdf(cert, redactPii = privacySettings.redactPiiOnExport)
                val outStream = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Cannot open target PDF stream")
                outStream.use { it.write(pdfBytes) }
            }.onSuccess {
                onShowMessage(
                    if (language == AppLanguage.AR) {
                        "تم تصدير شهادة التوثيق ${cert.certificateCode} كملف PDF"
                    } else {
                        "Exported certificate ${cert.certificateCode} as PDF"
                    }
                )
            }.onFailure {
                onShowMessage(if (language == AppLanguage.AR) "تعذر تصدير PDF" else "Failed to export PDF")
            }
        }
        pendingPdfCert = null
    }

    val savePdfMemberLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val member = pendingPdfMember
        if (uri != null && member != null) {
            runCatching {
                val pdfBytes = PdfInvoiceExporter.renderMemberKycPdf(
                    member = member,
                    redactPii = privacySettings.redactPiiOnExport
                )
                val outStream = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Cannot open target PDF stream")
                outStream.use { it.write(pdfBytes) }
            }.onSuccess {
                onShowMessage(
                    if (language == AppLanguage.AR) {
                        "تم تصدير شهادة اعتماد العضو ${member.applicationCode} PDF"
                    } else {
                        "Exported member KYC PDF for ${member.applicationCode}"
                    }
                )
            }.onFailure {
                onShowMessage(if (language == AppLanguage.AR) "تعذر تصدير ملف العضوية PDF" else "Failed to export KYC PDF")
            }
        }
        pendingPdfMember = null
    }

    val saveMemberReceiptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        val member = pendingDownloadMember
        if (uri != null && member != null) {
            runCatching {
                val receiptHtml = ReceiptFormatter.buildMemberMembershipHtmlReceipt(
                    member = member,
                    redactPii = privacySettings.redactPiiOnExport
                )
                val outStream = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Cannot open target document stream")
                outStream.use { stream ->
                    stream.write(receiptHtml.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onShowMessage(
                    if (language == AppLanguage.AR) {
                        "تم تحميل إيصال اعتماد العضوية ${member.applicationCode}"
                    } else {
                        "Downloaded member approval receipt for ${member.applicationCode}"
                    }
                )
            }.onFailure {
                onShowMessage(
                    if (language == AppLanguage.AR) "تعذر حفظ إيصال العضوية" else "Failed to save membership receipt"
                )
            }
        }
        pendingDownloadMember = null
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
    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    var selectedAlgorithm by remember { mutableStateOf(SigningAlgorithm.HYBRID_PQC_WOTS) }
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
                .fillMaxSize()
                .testTag("vault_lazy_column"),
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VaultSection.entries) { tab ->
                        FilterChip(
                            selected = selectedSection == tab,
                            onClick = { selectedSection = tab },
                            label = { Text(tab.label.get(language)) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("vault_tab_${tab.tag}")
                        )
                    }
                }
            }

            if (selectedSection == VaultSection.ALL || selectedSection == VaultSection.CERTIFICATES) {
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

                        Text(
                            text = if (language == AppLanguage.AR) "خوارزمية التوقيع ومنع التلاعب" else "Cryptographic Signing Profile",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SigningAlgorithm.entries) { algo ->
                                FilterChip(
                                    selected = selectedAlgorithm == algo,
                                    onClick = { selectedAlgorithm = algo },
                                    label = { Text(algo.label.get(language)) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("signing_algo_${algo.name.lowercase()}")
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val title = projectTitle.ifBlank {
                                    if (language == AppLanguage.AR) "وثيقة منصة ALPHA DATAPULSE" else "ALPHA DATAPULSE Verified Asset"
                                }
                                val owner = ownerName.ifBlank { BrandConstants.BRAND_SIGNATURE }
                                val cat = categories[selectedCategoryIndex].en
                                onCreateCertificate(title, owner, cat, resourceUrl, notes, selectedAlgorithm)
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
                                text = if (selectedAlgorithm == SigningAlgorithm.HYBRID_PQC_WOTS) {
                                    if (language == AppLanguage.AR) "توثيق هجين (SHA-256 + PQC مقاوم للكم)" else "Seal Hybrid (SHA-256 + PQC)"
                                } else {
                                    if (language == AppLanguage.AR) "توثيق وإصدار بصمة SHA-256" else "Seal & Generate SHA-256 Proof"
                                }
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
                        val valid = CryptoTimestampEngine.verifyFullCertificateSeal(
                            projectTitle = cert.projectTitle,
                            ownerName = cert.ownerName,
                            category = cert.category,
                            resourceUrl = cert.resourceUrl,
                            notes = cert.notes,
                            utcIso = cert.utcTime,
                            epochMillis = cert.epochMillis,
                            expectedHash = cert.sha256Hash,
                            signingAlgorithm = cert.signingAlgorithm,
                            pqcPublicKey = cert.pqcPublicKey,
                            pqcSignature = cert.pqcSignature
                        )
                        verifiedMap[cert.id] = valid
                        val msg = if (valid) {
                            if (language == AppLanguage.AR) {
                                "تم التحقق (${cert.signingAlgorithm}): البصمة سليمة ولم يتم التلاعب"
                            } else {
                                "Verified (${cert.signingAlgorithm}): Seal & PQC signature intact"
                            }
                        } else {
                            if (language == AppLanguage.AR) "تحذير: عدم تطابق في التوقيع" else "Warning: Signature mismatch"
                        }
                        onShowMessage(msg)
                    },
                    onDownloadReceipt = {
                        pendingDownloadCert = cert
                        val safeName = CryptoTimestampEngine.sanitizeDownloadFilename(
                            "${cert.certificateCode}_Certificate_Receipt.html",
                            "Certificate_Receipt.html"
                        )
                        saveReceiptLauncher.launch(safeName)
                    },
                    onDownloadPdf = {
                        pendingPdfCert = cert
                        val safeName = CryptoTimestampEngine.sanitizeDownloadFilename(
                            "${cert.certificateCode}_Certificate.pdf",
                            "Certificate.pdf"
                        )
                        savePdfCertLauncher.launch(safeName)
                    },
                    onCopyHash = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("SHA-256 Seal", cert.sha256Hash))
                        onShowMessage(
                            if (language == AppLanguage.AR) "تم نسخ بصمة SHA-256" else "SHA-256 hash copied"
                        )
                    },
                    onShare = {
                        val ownerDisplay = if (privacySettings.redactPiiOnExport) {
                            PdfInvoiceExporter.maskClientName(cert.ownerName)
                        } else {
                            cert.ownerName
                        }
                        val body = buildString {
                            appendLine("=== ${cert.platformName} ===")
                            appendLine("Verified Branding: ${cert.brandSignature}")
                            appendLine("Certificate Code: ${cert.certificateCode}")
                            appendLine("Signing Profile: ${cert.signingAlgorithm}")
                            appendLine("Project / Document: ${cert.projectTitle}")
                            appendLine("Rights Holder: $ownerDisplay")
                            appendLine("Category: ${cert.category}")
                            appendLine("URL: ${cert.resourceUrl}")
                            appendLine("Cairo Timestamp (EET): ${cert.cairoTime}")
                            appendLine("UTC Timestamp: ${cert.utcTime}")
                            appendLine("Epoch (ms): ${cert.epochMillis}")
                            appendLine("SHA-256 Seal: ${cert.sha256Hash}")
                            if (cert.pqcPublicKey.isNotBlank()) {
                                append("PQC-WOTS512 Public Root: ${cert.pqcPublicKey}")
                            }
                        }
                        runCatching {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "${cert.certificateCode} — ${cert.brandSignature}")
                                putExtra(Intent.EXTRA_TEXT, body)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Certificate"))
                        }.onFailure {
                            onShowMessage(if (language == AppLanguage.AR) "لا يوجد تطبيق مشاركة متاح" else "No share app available")
                        }
                    },
                    onDelete = { onDeleteCertificate(cert.id) }
                )
            }
            }

            if (selectedSection == VaultSection.ALL || selectedSection == VaultSection.MEMBER_KYC) {
                item {
                    MemberKycDashboardWidget(
                        language = language,
                        liveTime = liveTime,
                        applications = memberApplications,
                        onSubmitApplication = onSubmitMemberApplication,
                        onReviewApplication = onReviewMemberApplication,
                        onDeleteApplication = onDeleteMemberApplication,
                        onDownloadReceipt = { member ->
                            pendingDownloadMember = member
                            val safeName = CryptoTimestampEngine.sanitizeDownloadFilename(
                                "${member.applicationCode}_Member_KYC_Receipt.html",
                                "Member_KYC_Receipt.html"
                            )
                            saveMemberReceiptLauncher.launch(safeName)
                        },
                        onDownloadPdf = { member ->
                            pendingPdfMember = member
                            val safeName = CryptoTimestampEngine.sanitizeDownloadFilename(
                                "${member.applicationCode}_Member_KYC.pdf",
                                "Member_KYC.pdf"
                            )
                            savePdfMemberLauncher.launch(safeName)
                        },
                        onShowMessage = onShowMessage
                    )
                }
            }

            if (selectedSection == VaultSection.ALL || selectedSection == VaultSection.OPERATIONS) {
                item {
                    GeminiCopilotWidget(
                        language = language,
                        copilotState = geminiState,
                        chatTurns = geminiChatTurns,
                        latestPostureBrief = geminiPostureBrief,
                        onAskGemini = onAskGemini,
                        onGenerateStructuredPosture = onGenerateGeminiPosture,
                        onClearChat = onClearGeminiChat
                    )
                }

                item {
                    OperationsMaintenanceWidget(
                        language = language,
                        operatorName = operatorName,
                        operatorEmail = operatorEmail,
                        operatorUid = operatorUid,
                        isCloudSyncing = isCloudSyncing,
                        diagnosticReport = diagnosticReport,
                        activities = activities,
                        onSyncToCloud = onSyncToCloud,
                        onSignOut = onSignOut,
                        onRunMaintenanceCheck = onRunMaintenanceCheck,
                        onCompactCache = onCompactCache,
                        onShowMessage = onShowMessage,
                        onLockSession = onLockSession,
                        redactPiiOnExport = privacySettings.redactPiiOnExport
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
                        onShowMessage = onShowMessage,
                        onLockSession = onLockSession,
                        onBiometricVerified = onBiometricVerified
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
    onDelete: () -> Unit,
    onDownloadPdf: () -> Unit = {}
) {
    val extended = AlphaTheme.colors
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(
            1.dp,
            if (verifiedState == true) extended.emeraldAccent else extended.goldAccent.copy(alpha = 0.55f)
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
                    color = extended.goldContainer,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = extended.goldAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${cert.certificateCode} • ${cert.brandSignature}",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.goldAccent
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
                color = extended.goldAccent
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${cert.signingAlgorithm} • SHA-256: ${cert.sha256Hash}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = extended.emeraldAccent
                    )
                    if (cert.pqcPublicKey.isNotBlank()) {
                        Text(
                            text = "PQC-WOTS512 ROOT: ${cert.pqcPublicKey.take(36)}...",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = extended.goldAccent
                        )
                    }
                }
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
                    border = BorderStroke(1.dp, extended.emeraldAccent)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GppGood,
                        contentDescription = null,
                        tint = extended.emeraldAccent,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = when (verifiedState) {
                            true -> if (language == AppLanguage.AR) "موثقة" else "Verified"
                            false -> if (language == AppLanguage.AR) "غير متطابق" else "Mismatch"
                            null -> if (language == AppLanguage.AR) "فحص السلامة" else "Verify"
                        },
                        color = extended.emeraldAccent,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onDownloadReceipt,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("download_receipt_${cert.id}"),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.goldAccent,
                        contentColor = extended.onGoldAccent
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "HTML" else "HTML",
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onDownloadPdf,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("download_cert_pdf_${cert.id}"),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = if (language == AppLanguage.AR) "تصدير الشهادة PDF" else "Export Certificate PDF",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF", maxLines = 1)
                }
            }
        }
    }
}
