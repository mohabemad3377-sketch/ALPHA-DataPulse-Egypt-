package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "timestamp_certificates")
data class TimestampCertificateEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val certificateCode: String,
    val projectTitle: String,
    val ownerName: String,
    val category: String,
    val resourceUrl: String,
    val notes: String,
    val cairoTime: String,
    val utcTime: String,
    val epochMillis: Long,
    val sha256Hash: String,
    val brandSignature: String,
    val platformName: String,
    val signingAlgorithm: String = "SHA-256",
    val pqcPublicKey: String = "",
    val pqcSignature: String = ""
)

@Entity(tableName = "hosting_orders")
data class HostingOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderRef: String,
    val planId: String,
    val planTitle: String,
    val segmentLabel: String,
    val clientName: String,
    val domainOrProject: String,
    val regionCode: String,
    val billingCycle: String,
    val totalPriceUsd: Int,
    val cairoTime: String,
    val utcTime: String,
    val epochMillis: Long,
    val sha256Seal: String,
    val signingAlgorithm: String = "SHA-256",
    val pqcSeal: String = ""
)

enum class MemberApprovalStatus(val id: String, val labelAr: String, val labelEn: String) {
    PENDING("PENDING", "قيد الانتظار", "Pending"),
    UNDER_REVIEW("UNDER_REVIEW", "قيد المراجعة", "Under Review"),
    APPROVED("APPROVED", "معتمد ومقبول", "Approved"),
    REJECTED("REJECTED", "مرفوض", "Rejected");

    companion object {
        fun fromId(raw: String): MemberApprovalStatus =
            entries.firstOrNull { it.id == raw } ?: PENDING
    }
}

@Entity(tableName = "member_applications")
data class MemberApplicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val applicationCode: String,
    val fullName: String,
    val nationalIdNumber: String,
    val email: String,
    val phone: String,
    val organizationOrRole: String,
    val requestedTier: String,
    val notes: String = "",
    val frontIdPhotoPath: String,
    val frontIdPhotoSha256: String,
    val backIdPhotoPath: String,
    val backIdPhotoSha256: String,
    val idMediaSha256: String,
    val approvalStatus: String = MemberApprovalStatus.PENDING.id,
    val reviewerSignature: String = "",
    val reviewerNote: String = "",
    val reviewedAtCairo: String = "",
    val reviewedAtUtc: String = "",
    val cairoTime: String,
    val utcTime: String,
    val epochMillis: Long,
    val sha256Seal: String,
    val signingAlgorithm: String = "SHA-256 + PQC-WOTS512",
    val pqcPublicKey: String = "",
    val pqcSignature: String = ""
)
