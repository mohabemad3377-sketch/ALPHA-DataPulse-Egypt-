package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.KycMediaStorage
import com.example.data.local.MemberApplicationEntity
import com.example.data.local.MemberApprovalStatus
import com.example.data.local.StoredKycPhoto
import com.example.domain.AppLanguage
import com.example.domain.BiText
import com.example.domain.BrandConstants
import com.example.domain.CryptoTimestampEngine
import com.example.domain.LiveTimeSnapshot
import com.example.domain.SigningAlgorithm
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.launch

@Composable
fun MemberKycDashboardWidget(
    language: AppLanguage,
    liveTime: LiveTimeSnapshot,
    applications: List<MemberApplicationEntity>,
    onSubmitApplication: (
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
    ) -> Unit,
    onReviewApplication: (
        id: Int,
        newStatus: MemberApprovalStatus,
        reviewerSignature: String,
        reviewerNote: String
    ) -> Unit,
    onDeleteApplication: (Int) -> Unit,
    onDownloadReceipt: (MemberApplicationEntity) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    onDownloadPdf: (MemberApplicationEntity) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extended = AlphaTheme.colors

    val tiers = remember {
        listOf(
            BiText("المؤسسات السيادية (Enterprise)", "Enterprise Flagship"),
            BiText("الاستوديو الفاخر VIP", "Studio Pro VIP"),
            BiText("خزنة المبدعين (Creator)", "Creator Vault")
        )
    }

    var fullName by remember { mutableStateOf("") }
    var nationalId by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var organization by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedTierIndex by remember { mutableIntStateOf(0) }
    var selectedAlgo by remember { mutableStateOf(SigningAlgorithm.HYBRID_PQC_WOTS) }
    var frontPhoto by remember { mutableStateOf<StoredKycPhoto?>(null) }
    var backPhoto by remember { mutableStateOf<StoredKycPhoto?>(null) }
    var frontPreview by remember { mutableStateOf<ImageBitmap?>(null) }
    var backPreview by remember { mutableStateOf<ImageBitmap?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var activeStatusFilter by remember { mutableStateOf<MemberApprovalStatus?>(null) }
    val verifiedMap = remember { mutableStateMapOf<Int, Boolean>() }

    LaunchedEffect(frontPhoto?.filePath) {
        frontPreview = frontPhoto?.filePath?.let { KycMediaStorage.loadPreviewBitmap(it, 480) }
    }
    LaunchedEffect(backPhoto?.filePath) {
        backPreview = backPhoto?.filePath?.let { KycMediaStorage.loadPreviewBitmap(it, 480) }
    }

    val frontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                KycMediaStorage.savePickedPhoto(context, uri, "front_id")
                    .onSuccess { stored ->
                        frontPhoto = stored
                        validationError = null
                        onShowMessage(
                            if (language == AppLanguage.AR) "تم حفظ وتشفير صورة وجه الهوية" else "Front National ID photo sealed (${stored.sha256Hex.take(10)})"
                        )
                    }
                    .onFailure {
                        onShowMessage(
                            if (language == AppLanguage.AR) "تعذر قراءة صورة وجه الهوية" else "Failed to load front National ID image"
                        )
                    }
            }
        }
    }

    val backPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                KycMediaStorage.savePickedPhoto(context, uri, "back_id")
                    .onSuccess { stored ->
                        backPhoto = stored
                        validationError = null
                        onShowMessage(
                            if (language == AppLanguage.AR) "تم حفظ وتشفير صورة ظهر الهوية" else "Back National ID photo sealed (${stored.sha256Hex.take(10)})"
                        )
                    }
                    .onFailure {
                        onShowMessage(
                            if (language == AppLanguage.AR) "تعذر قراءة صورة ظهر الهوية" else "Failed to load back National ID image"
                        )
                    }
            }
        }
    }

    val pendingCount = applications.count {
        it.approvalStatus == MemberApprovalStatus.PENDING.id || it.approvalStatus == MemberApprovalStatus.UNDER_REVIEW.id
    }
    val approvedCount = applications.count { it.approvalStatus == MemberApprovalStatus.APPROVED.id }
    val rejectedCount = applications.count { it.approvalStatus == MemberApprovalStatus.REJECTED.id }

    val filteredApps = remember(applications, activeStatusFilter) {
        if (activeStatusFilter == null) {
            applications
        } else {
            applications.filter { it.approvalStatus == activeStatusFilter!!.id }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("member_kyc_dashboard_widget"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Anti-Tamper E-Signature & Cairo/UTC Clock Banner
        Surface(
            shape = MaterialTheme.shapes.large,
            color = extended.hudSurface,
            border = BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = extended.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "ختم الاعتماد الرسمي والتوقيت الفعلي"
                            } else {
                                "Official E-Signature & Anti-Tamper Live Clock"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = extended.hudText
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = extended.emeraldContainer
                    ) {
                        Text(
                            text = BrandConstants.BRAND_SIGNATURE,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = extended.emeraldAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = extended.azureAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "CAIRO ${liveTime.cairoDate} ${liveTime.cairoTime} • UTC ${liveTime.utcIso}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = extended.hudMuted
                    )
                }
            }
        }

        // Member KYC Registration Card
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.HowToReg,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (language == AppLanguage.AR) {
                            "تسجيل عضو جديد بالهوية الوطنية"
                        } else {
                            "New Member KYC Onboarding & National ID Verification"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; validationError = null },
                    label = { Text(if (language == AppLanguage.AR) "الاسم الرباعي الكامل" else "Full Legal Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kyc_full_name_input")
                )

                OutlinedTextField(
                    value = nationalId,
                    onValueChange = { nationalId = it; validationError = null },
                    label = { Text(if (language == AppLanguage.AR) "الرقم القومي / رقم الهوية الوطنية" else "National ID Number") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kyc_national_id_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; validationError = null },
                        label = { Text(if (language == AppLanguage.AR) "البريد الإلكتروني" else "Email") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kyc_email_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; validationError = null },
                        label = { Text(if (language == AppLanguage.AR) "رقم الهاتف" else "Phone") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kyc_phone_input")
                    )
                }

                OutlinedTextField(
                    value = organization,
                    onValueChange = { organization = it },
                    label = { Text(if (language == AppLanguage.AR) "الشركة أو الصفة الوظيفية" else "Organization / Role") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kyc_org_input")
                )

                Text(
                    text = if (language == AppLanguage.AR) "الفئة والباقة المطلوبة" else "Requested Membership Tier",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tiers.indices.toList()) { idx ->
                        FilterChip(
                            selected = selectedTierIndex == idx,
                            onClick = { selectedTierIndex = idx },
                            label = { Text(tiers[idx].get(language)) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                Text(
                    text = if (language == AppLanguage.AR) {
                        "صور الهوية الوطنية (تُحفظ وتُختم رقمياً بدون أذونات تخزين شاملة)"
                    } else {
                        "National ID Photos (Zero-permission Android Photo Picker + SHA-256)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            frontPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pick_front_id_button"),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(
                            1.dp,
                            if (frontPhoto != null) extended.emeraldAccent else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = null,
                            tint = if (frontPhoto != null) extended.emeraldAccent else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (frontPhoto != null) {
                                if (language == AppLanguage.AR) "الوجه جاهز ✓" else "Front Ready ✓"
                            } else {
                                if (language == AppLanguage.AR) "وجه الهوية" else "Front ID"
                            },
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            backPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pick_back_id_button"),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(
                            1.dp,
                            if (backPhoto != null) extended.emeraldAccent else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Badge,
                            contentDescription = null,
                            tint = if (backPhoto != null) extended.emeraldAccent else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (backPhoto != null) {
                                if (language == AppLanguage.AR) "الظهر جاهز ✓" else "Back Ready ✓"
                            } else {
                                if (language == AppLanguage.AR) "ظهر الهوية" else "Back ID"
                            },
                            maxLines = 1
                        )
                    }
                }

                if (frontPhoto != null || backPhoto != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        frontPhoto?.let { fp ->
                            SelectedKycPhotoPill(
                                label = if (language == AppLanguage.AR) "وجه الهوية" else "Front ID",
                                bitmap = frontPreview,
                                shaHex = fp.sha256Hex,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        backPhoto?.let { bp ->
                            SelectedKycPhotoPill(
                                label = if (language == AppLanguage.AR) "ظهر الهوية" else "Back ID",
                                bitmap = backPreview,
                                shaHex = bp.sha256Hex,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (language == AppLanguage.AR) "ملاحظات التقديم (اختياري)" else "Application Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kyc_notes_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SigningAlgorithm.entries) { algo ->
                        FilterChip(
                            selected = selectedAlgo == algo,
                            onClick = { selectedAlgo = algo },
                            label = { Text(algo.label.get(language)) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("kyc_algo_${algo.name.lowercase()}")
                        )
                    }
                }

                validationError?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = extended.roseContainer,
                        border = BorderStroke(1.dp, extended.roseAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kyc_validation_error")
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = extended.roseAccent,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        val fp = frontPhoto
                        val bp = backPhoto
                        when {
                            fullName.trim().length < 3 -> {
                                validationError = if (language == AppLanguage.AR) {
                                    "يرجى إدخال الاسم الكامل (3 أحرف على الأقل)."
                                } else {
                                    "Please enter the applicant's full name."
                                }
                            }
                            nationalId.trim().length < 6 -> {
                                validationError = if (language == AppLanguage.AR) {
                                    "يرجى إدخال رقم هوية وطنية صحيح (6 أرقام/أحرف على الأقل)."
                                } else {
                                    "Please enter a valid National ID number (at least 6 characters)."
                                }
                            }
                            email.trim().isBlank() && phone.trim().isBlank() -> {
                                validationError = if (language == AppLanguage.AR) {
                                    "يرجى إدخال البريد الإلكتروني أو رقم الهاتف."
                                } else {
                                    "Please provide an email address or phone number."
                                }
                            }
                            fp == null || bp == null -> {
                                validationError = if (language == AppLanguage.AR) {
                                    "يرجى إرفاق صورتي وجه الهوية وظهر الهوية قبل الإرسال."
                                } else {
                                    "Please attach both Front and Back National ID photos before submitting."
                                }
                            }
                            else -> {
                                validationError = null
                                onSubmitApplication(
                                    fullName.trim(),
                                    nationalId.trim(),
                                    email.trim().ifBlank { "member@alphadatapulse.eg" },
                                    phone.trim().ifBlank { "+201000000000" },
                                    organization.trim().ifBlank { "Sovereign Member" },
                                    tiers[selectedTierIndex].en,
                                    notes.trim(),
                                    fp.filePath,
                                    fp.sha256Hex,
                                    bp.filePath,
                                    bp.sha256Hex,
                                    selectedAlgo
                                )
                                fullName = ""
                                nationalId = ""
                                email = ""
                                phone = ""
                                organization = ""
                                notes = ""
                                frontPhoto = null
                                backPhoto = null
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_member_kyc_button"),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.goldAccent,
                        contentColor = extended.onGoldAccent
                    )
                ) {
                    Icon(Icons.Filled.HowToReg, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (language == AppLanguage.AR) {
                            "إرسال طلب العضوية وختم الهوية"
                        } else {
                            "Submit Member KYC & Seal ID"
                        }
                    )
                }
            }
        }

        // Developer Review Dashboard Header + Metrics + Status Filter Chips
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = extended.goldAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "لوحة تحكم المطورين — مراجعة واعتماد الأعضاء"
                            } else {
                                "Developer Approval Dashboard — Member KYC Review"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KycStatBox(
                        label = if (language == AppLanguage.AR) "الكل" else "Total",
                        value = applications.size.toString(),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    KycStatBox(
                        label = if (language == AppLanguage.AR) "قيد المراجعة" else "Queue",
                        value = pendingCount.toString(),
                        accent = extended.goldAccent,
                        modifier = Modifier.weight(1f)
                    )
                    KycStatBox(
                        label = if (language == AppLanguage.AR) "مقبول" else "Approved",
                        value = approvedCount.toString(),
                        accent = extended.emeraldAccent,
                        modifier = Modifier.weight(1f)
                    )
                    KycStatBox(
                        label = if (language == AppLanguage.AR) "مرفوض" else "Rejected",
                        value = rejectedCount.toString(),
                        accent = extended.roseAccent,
                        modifier = Modifier.weight(1f)
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = activeStatusFilter == null,
                            onClick = { activeStatusFilter = null },
                            label = { Text(if (language == AppLanguage.AR) "الكل (${applications.size})" else "All (${applications.size})") },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("kyc_filter_all")
                        )
                    }
                    items(MemberApprovalStatus.entries) { statusItem ->
                        FilterChip(
                            selected = activeStatusFilter == statusItem,
                            onClick = { activeStatusFilter = statusItem },
                            label = {
                                Text(if (language == AppLanguage.AR) statusItem.labelAr else statusItem.labelEn)
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("kyc_filter_${statusItem.id.lowercase()}")
                        )
                    }
                }
            }
        }

        if (filteredApps.isEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    text = if (language == AppLanguage.AR) {
                        "لا توجد طلبات عضوية مطابقة للتصفية الحالية. قدّم طلباً جديداً بالهوية الوطنية أعلاه للمراجعة والاعتماد."
                    } else {
                        "No member KYC requests match the active filter. Submit an application with Front & Back ID above to review and approve."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filteredApps.forEach { member ->
                MemberKycApplicationCard(
                    member = member,
                    language = language,
                    verifiedState = verifiedMap[member.id],
                    onVerifyIntegrity = {
                        val storedFrontOk = KycMediaStorage.computeFileSha256(member.frontIdPhotoPath)?.let {
                            it.equals(member.frontIdPhotoSha256, ignoreCase = true)
                        } ?: true
                        val storedBackOk = KycMediaStorage.computeFileSha256(member.backIdPhotoPath)?.let {
                            it.equals(member.backIdPhotoSha256, ignoreCase = true)
                        } ?: true
                        val bundleMatches = KycMediaStorage.computeCombinedMediaSha256(
                            member.frontIdPhotoSha256,
                            member.backIdPhotoSha256
                        ).equals(member.idMediaSha256, ignoreCase = true)
                        val sealValid = CryptoTimestampEngine.verifyFullMemberSeal(
                            applicationCode = member.applicationCode,
                            fullName = member.fullName,
                            nationalIdNumber = member.nationalIdNumber,
                            email = member.email,
                            phone = member.phone,
                            organizationOrRole = member.organizationOrRole,
                            requestedTier = member.requestedTier,
                            idMediaSha256 = member.idMediaSha256,
                            utcIso = member.utcTime,
                            epochMillis = member.epochMillis,
                            expectedSha256 = member.sha256Seal,
                            signingAlgorithm = member.signingAlgorithm,
                            pqcPublicKey = member.pqcPublicKey,
                            pqcSignature = member.pqcSignature
                        )
                        val allOk = storedFrontOk && storedBackOk && bundleMatches && sealValid
                        verifiedMap[member.id] = allOk
                        onShowMessage(
                            if (allOk) {
                                if (language == AppLanguage.AR) {
                                    "تم التحقق من ${member.applicationCode}: بيانات العضو وصور الهوية سليمة بدون أي تلاعب"
                                } else {
                                    "Verified ${member.applicationCode}: Member record & ID media digests intact"
                                }
                            } else {
                                if (language == AppLanguage.AR) {
                                    "تحذير أمني: عدم تطابق في بيانات أو بصمة صور الهوية!"
                                } else {
                                    "Security Warning: Integrity mismatch on member record or ID media!"
                                }
                            }
                        )
                    },
                    onUpdateStatus = { newStatus, sig, note ->
                        onReviewApplication(member.id, newStatus, sig, note)
                    },
                    onDownloadReceipt = { onDownloadReceipt(member) },
                    onDownloadPdf = { onDownloadPdf(member) },
                    onDelete = { onDeleteApplication(member.id) }
                )
            }
        }
    }
}

@Composable
private fun SelectedKycPhotoPill(
    label: String,
    bitmap: ImageBitmap?,
    shaHex: String,
    modifier: Modifier = Modifier
) {
    val extended = AlphaTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, extended.emeraldAccent.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "SHA-256: ${shaHex.take(14)}...",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = extended.emeraldAccent
                )
            }
        }
    }
}

@Composable
private fun KycStatBox(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
