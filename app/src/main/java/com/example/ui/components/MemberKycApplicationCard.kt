package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.KycMediaStorage
import com.example.data.local.MemberApplicationEntity
import com.example.data.local.MemberApprovalStatus
import com.example.domain.AppLanguage
import com.example.domain.BrandConstants
import com.example.domain.CryptoTimestampEngine
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun MemberKycApplicationCard(
    member: MemberApplicationEntity,
    language: AppLanguage,
    verifiedState: Boolean?,
    onVerifyIntegrity: () -> Unit,
    onUpdateStatus: (MemberApprovalStatus, String, String) -> Unit,
    onDownloadReceipt: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onDownloadPdf: () -> Unit = {}
) {
    val extended = AlphaTheme.colors
    val status = MemberApprovalStatus.fromId(member.approvalStatus)
    val statusColor = when (status) {
        MemberApprovalStatus.APPROVED -> extended.emeraldAccent
        MemberApprovalStatus.REJECTED -> extended.roseAccent
        MemberApprovalStatus.UNDER_REVIEW -> MaterialTheme.colorScheme.primary
        MemberApprovalStatus.PENDING -> extended.goldAccent
    }
    val statusBg = when (status) {
        MemberApprovalStatus.APPROVED -> extended.emeraldContainer
        MemberApprovalStatus.REJECTED -> extended.roseContainer
        MemberApprovalStatus.UNDER_REVIEW -> MaterialTheme.colorScheme.primaryContainer
        MemberApprovalStatus.PENDING -> extended.goldContainer
    }

    var revealNationalId by remember(member.id) { mutableStateOf(false) }
    var reviewerSig by remember(member.id, member.reviewerSignature) {
        mutableStateOf(member.reviewerSignature.ifBlank { BrandConstants.BRAND_SIGNATURE })
    }
    var reviewerNote by remember(member.id, member.reviewerNote) {
        mutableStateOf(member.reviewerNote)
    }
    var frontBitmap by remember(member.frontIdPhotoPath) { mutableStateOf<ImageBitmap?>(null) }
    var backBitmap by remember(member.backIdPhotoPath) { mutableStateOf<ImageBitmap?>(null) }
    var zoomedLabel by remember { mutableStateOf<String?>(null) }
    var zoomedBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var zoomedHash by remember { mutableStateOf("") }

    LaunchedEffect(member.frontIdPhotoPath) {
        frontBitmap = KycMediaStorage.loadPreviewBitmap(member.frontIdPhotoPath, 720)
    }
    LaunchedEffect(member.backIdPhotoPath) {
        backBitmap = KycMediaStorage.loadPreviewBitmap(member.backIdPhotoPath, 720)
    }

    val isTerminalDecision = status == MemberApprovalStatus.APPROVED || status == MemberApprovalStatus.REJECTED

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("member_kyc_card_${member.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(
            1.dp,
            if (verifiedState == true) extended.emeraldAccent else statusColor.copy(alpha = 0.6f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusBg,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (status) {
                                MemberApprovalStatus.APPROVED -> Icons.Filled.VerifiedUser
                                MemberApprovalStatus.REJECTED -> Icons.Filled.Cancel
                                else -> Icons.Filled.HourglassTop
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${member.applicationCode} • ${if (language == AppLanguage.AR) status.labelAr else status.labelEn}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusColor
                        )
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_member_${member.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = if (language == AppLanguage.AR) "حذف طلب العضو" else "Delete member application",
                        tint = extended.roseAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = member.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${member.requestedTier} • ${member.organizationOrRole}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${member.email} • ${member.phone}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (language == AppLanguage.AR) "رقم الهوية الوطنية" else "National ID Number",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (revealNationalId) {
                                member.nationalIdNumber
                            } else {
                                CryptoTimestampEngine.maskNationalId(member.nationalIdNumber)
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = extended.goldAccent
                        )
                    }
                    IconButton(
                        onClick = { revealNationalId = !revealNationalId },
                        modifier = Modifier.testTag("toggle_nid_mask_${member.id}")
                    ) {
                        Icon(
                            imageVector = if (revealNationalId) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (language == AppLanguage.AR) "إظهار أو إخفاء رقم الهوية" else "Toggle National ID visibility",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KycPhotoThumbnailBox(
                    title = if (language == AppLanguage.AR) "وجه الهوية" else "Front ID",
                    bitmap = frontBitmap,
                    sha256 = member.frontIdPhotoSha256,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kyc_front_photo_preview_${member.id}"),
                    onClick = {
                        zoomedLabel = if (language == AppLanguage.AR) "وجه الهوية الوطنية — ${member.fullName}" else "Front National ID — ${member.fullName}"
                        zoomedBitmap = frontBitmap
                        zoomedHash = member.frontIdPhotoSha256
                    }
                )
                KycPhotoThumbnailBox(
                    title = if (language == AppLanguage.AR) "ظهر الهوية" else "Back ID",
                    bitmap = backBitmap,
                    sha256 = member.backIdPhotoSha256,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kyc_back_photo_preview_${member.id}"),
                    onClick = {
                        zoomedLabel = if (language == AppLanguage.AR) "ظهر الهوية الوطنية — ${member.fullName}" else "Back National ID — ${member.fullName}"
                        zoomedBitmap = backBitmap
                        zoomedHash = member.backIdPhotoSha256
                    }
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "CAIRO: ${member.cairoTime} | UTC: ${member.utcTime}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = extended.goldAccent
                    )
                    Text(
                        text = "${member.signingAlgorithm} • SEAL: ${member.sha256Seal.take(36)}...",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = extended.emeraldAccent
                    )
                    Text(
                        text = "ID BUNDLE SHA-256: ${member.idMediaSha256.take(32)}...",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (member.reviewedAtCairo.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusBg.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "توقيع المراجع الرسمي: ${member.reviewerSignature} • ${member.reviewedAtCairo}"
                            } else {
                                "Developer E-Signature: ${member.reviewerSignature} • ${member.reviewedAtCairo}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = statusColor
                        )
                        if (member.reviewerNote.isNotBlank()) {
                            Text(
                                text = member.reviewerNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (!isTerminalDecision) {
                OutlinedTextField(
                    value = reviewerSig,
                    onValueChange = { reviewerSig = it },
                    label = { Text(if (language == AppLanguage.AR) "التوقيع الإلكتروني للمراجع" else "Developer Reviewer E-Signature") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kyc_reviewer_sig_${member.id}")
                )
                OutlinedTextField(
                    value = reviewerNote,
                    onValueChange = { reviewerNote = it },
                    label = { Text(if (language == AppLanguage.AR) "ملاحظة المطور / سبب القرار" else "Developer Review Note") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kyc_reviewer_note_${member.id}")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onUpdateStatus(MemberApprovalStatus.APPROVED, reviewerSig, reviewerNote) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("approve_member_${member.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extended.emeraldAccent,
                            contentColor = extended.onEmeraldAccent
                        ),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (language == AppLanguage.AR) "قبول" else "Approve", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onUpdateStatus(MemberApprovalStatus.UNDER_REVIEW, reviewerSig, reviewerNote) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("review_member_${member.id}"),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(if (language == AppLanguage.AR) "مراجعة" else "Review", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onUpdateStatus(MemberApprovalStatus.REJECTED, reviewerSig, reviewerNote) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reject_member_${member.id}"),
                        border = BorderStroke(1.dp, extended.roseAccent),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = if (language == AppLanguage.AR) "رفض" else "Reject",
                            color = extended.roseAccent,
                            maxLines = 1
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = statusColor, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "قرار نهائي موثق ضد التلاعب (${status.labelAr})"
                            } else {
                                "Final Decision Cryptographically Locked (${status.labelEn})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onVerifyIntegrity,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("verify_member_kyc_${member.id}"),
                    border = BorderStroke(1.dp, extended.emeraldAccent),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Filled.GppGood, contentDescription = null, tint = extended.emeraldAccent, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (verifiedState) {
                            true -> if (language == AppLanguage.AR) "الهوية موثقة" else "Verified"
                            false -> if (language == AppLanguage.AR) "تحذير تلاعب!" else "Tampered!"
                            null -> if (language == AppLanguage.AR) "فحص السلامة" else "Verify"
                        },
                        color = if (verifiedState == false) extended.roseAccent else extended.emeraldAccent,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onDownloadReceipt,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("download_member_receipt_${member.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.goldAccent,
                        contentColor = extended.onGoldAccent
                    ),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (language == AppLanguage.AR) "إيصال HTML" else "HTML", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onDownloadPdf,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("download_member_pdf_${member.id}"),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF", maxLines = 1)
                }
            }
        }
    }

    if (zoomedLabel != null) {
        Dialog(
            onDismissRequest = { zoomedLabel = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extended.goldAccent)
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
                        Text(
                            text = zoomedLabel.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { zoomedLabel = null },
                            modifier = Modifier.testTag("close_kyc_photo_dialog")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (language == AppLanguage.AR) "إغلاق" else "Close",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    val bmp = zoomedBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = zoomedLabel,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (language == AppLanguage.AR) "بصمة الصورة محفوظة بالخزنة" else "Photo Cryptographic Digest Stored in Vault",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Text(
                        text = "SHA-256: $zoomedHash",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = extended.emeraldAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun KycPhotoThumbnailBox(
    title: String,
    bitmap: ImageBitmap?,
    sha256: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = AlphaTheme.colors
    Surface(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.Badge,
                        contentDescription = null,
                        tint = extended.goldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = sha256.take(10),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = extended.emeraldAccent
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp),
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.ZoomIn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
