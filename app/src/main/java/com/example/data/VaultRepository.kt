package com.example.data

import com.example.data.local.HostingOrderEntity
import com.example.data.local.KycMediaStorage
import com.example.data.local.MemberApplicationEntity
import com.example.data.local.MemberApprovalStatus
import com.example.data.local.TimestampCertificateEntity
import com.example.data.local.VaultDao
import com.example.domain.BrandConstants
import com.example.domain.CryptoTimestampEngine
import com.example.domain.PqcCryptoEngine
import com.example.domain.SigningAlgorithm
import kotlinx.coroutines.flow.Flow

class VaultRepository(private val vaultDao: VaultDao) {

    val certificates: Flow<List<TimestampCertificateEntity>> = vaultDao.observeCertificates()
    val orders: Flow<List<HostingOrderEntity>> = vaultDao.observeOrders()
    val memberApplications: Flow<List<MemberApplicationEntity>> = vaultDao.observeMemberApplications()

    suspend fun ensureGenesisCertificateSeeded() {
        if (vaultDao.getCertificateCount() == 0) {
            val now = CryptoTimestampEngine.captureNow()
            val title = "ALPHA DATAPULSE EGYPT HOSTING — Platform Genesis Seal"
            val owner = BrandConstants.BRAND_SIGNATURE
            val category = "Platform & Copyright Charter"
            val url = BrandConstants.OFFICIAL_PORTAL_URL
            val notes = "Official tamper-proof documentation & electronic distribution seal."
            val payload = CryptoTimestampEngine.buildCanonicalDocumentPayload(
                projectTitle = title,
                ownerName = owner,
                category = category,
                resourceUrl = url,
                notes = notes,
                utcIso = now.utcIso,
                epochMillis = now.epochMillis
            )
            val hybridSeal = PqcCryptoEngine.signPayloadHybrid(payload, owner)
            vaultDao.insertCertificate(
                TimestampCertificateEntity(
                    certificateCode = "ADP-EG-77001",
                    projectTitle = title,
                    ownerName = owner,
                    category = category,
                    resourceUrl = url,
                    notes = notes,
                    cairoTime = "${now.cairoDate} ${now.cairoTime}",
                    utcTime = now.utcIso,
                    epochMillis = now.epochMillis,
                    sha256Hash = hybridSeal.sha256Digest,
                    brandSignature = BrandConstants.BRAND_SIGNATURE,
                    platformName = BrandConstants.PLATFORM_NAME,
                    signingAlgorithm = hybridSeal.algorithm,
                    pqcPublicKey = hybridSeal.pqcPublicKey,
                    pqcSignature = hybridSeal.pqcSignature
                )
            )
        }
    }

    suspend fun createCertificate(
        projectTitle: String,
        ownerName: String,
        category: String,
        resourceUrl: String,
        notes: String,
        signingAlgorithm: SigningAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS
    ): TimestampCertificateEntity {
        val now = CryptoTimestampEngine.captureNow()
        val codeSuffix = (now.epochMillis % 90000L + 10000L).toString()
        val payload = CryptoTimestampEngine.buildCanonicalDocumentPayload(
            projectTitle = projectTitle,
            ownerName = ownerName,
            category = category,
            resourceUrl = resourceUrl,
            notes = notes,
            utcIso = now.utcIso,
            epochMillis = now.epochMillis
        )
        val entity = if (signingAlgorithm == SigningAlgorithm.HYBRID_PQC_WOTS) {
            val seal = PqcCryptoEngine.signPayloadHybrid(payload, ownerName)
            TimestampCertificateEntity(
                certificateCode = "ADP-EG-$codeSuffix",
                projectTitle = projectTitle.trim(),
                ownerName = ownerName.trim(),
                category = category.trim(),
                resourceUrl = resourceUrl.trim(),
                notes = notes.trim(),
                cairoTime = "${now.cairoDate} ${now.cairoTime}",
                utcTime = now.utcIso,
                epochMillis = now.epochMillis,
                sha256Hash = seal.sha256Digest,
                brandSignature = BrandConstants.BRAND_SIGNATURE,
                platformName = BrandConstants.PLATFORM_NAME,
                signingAlgorithm = seal.algorithm,
                pqcPublicKey = seal.pqcPublicKey,
                pqcSignature = seal.pqcSignature
            )
        } else {
            val hash = CryptoTimestampEngine.sha256Hex(payload)
            TimestampCertificateEntity(
                certificateCode = "ADP-EG-$codeSuffix",
                projectTitle = projectTitle.trim(),
                ownerName = ownerName.trim(),
                category = category.trim(),
                resourceUrl = resourceUrl.trim(),
                notes = notes.trim(),
                cairoTime = "${now.cairoDate} ${now.cairoTime}",
                utcTime = now.utcIso,
                epochMillis = now.epochMillis,
                sha256Hash = hash,
                brandSignature = BrandConstants.BRAND_SIGNATURE,
                platformName = BrandConstants.PLATFORM_NAME,
                signingAlgorithm = SigningAlgorithm.SHA256_STANDARD.id
            )
        }
        vaultDao.insertCertificate(entity)
        return entity
    }

    suspend fun deleteCertificate(id: Int) {
        vaultDao.deleteCertificateById(id)
    }

    suspend fun createHostingOrder(
        planId: String,
        planTitle: String,
        segmentLabel: String,
        clientName: String,
        domainOrProject: String,
        regionCode: String,
        billingCycle: String,
        totalPriceUsd: Int,
        signingAlgorithm: SigningAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS
    ): HostingOrderEntity {
        val now = CryptoTimestampEngine.captureNow()
        val orderRef = "ORD-${(now.epochMillis % 900000L + 100000L)}"
        val payload = CryptoTimestampEngine.buildCanonicalOrderPayload(
            orderRef = orderRef,
            planId = planId,
            clientName = clientName.trim(),
            domainOrProject = domainOrProject.trim(),
            regionCode = regionCode,
            utcIso = now.utcIso,
            epochMillis = now.epochMillis
        )
        val (seal, algoId, pqcRoot) = if (signingAlgorithm == SigningAlgorithm.HYBRID_PQC_WOTS) {
            val pqc = PqcCryptoEngine.signPayloadHybrid(payload, clientName)
            Triple(pqc.sha256Digest, pqc.algorithm, pqc.pqcPublicKey)
        } else {
            Triple(CryptoTimestampEngine.sha256Hex(payload), SigningAlgorithm.SHA256_STANDARD.id, "")
        }
        val order = HostingOrderEntity(
            orderRef = orderRef,
            planId = planId,
            planTitle = planTitle,
            segmentLabel = segmentLabel,
            clientName = clientName.trim(),
            domainOrProject = domainOrProject.trim(),
            regionCode = regionCode,
            billingCycle = billingCycle,
            totalPriceUsd = totalPriceUsd,
            cairoTime = "${now.cairoDate} ${now.cairoTime}",
            utcTime = now.utcIso,
            epochMillis = now.epochMillis,
            sha256Seal = seal,
            signingAlgorithm = algoId,
            pqcSeal = pqcRoot
        )
        vaultDao.insertOrder(order)
        return order
    }

    suspend fun deleteOrder(id: Int) {
        vaultDao.deleteOrderById(id)
    }

    suspend fun submitMemberApplication(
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
        signingAlgorithm: SigningAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS
    ): MemberApplicationEntity {
        val now = CryptoTimestampEngine.captureNow()
        val codeSuffix = (now.epochMillis % 90000L + 10000L).toString()
        val appCode = "MEM-EG-$codeSuffix"
        val idMediaSha256 = KycMediaStorage.computeCombinedMediaSha256(
            frontSha256 = frontIdPhotoSha256,
            backSha256 = backIdPhotoSha256
        )
        val payload = CryptoTimestampEngine.buildCanonicalMemberPayload(
            applicationCode = appCode,
            fullName = fullName,
            nationalIdNumber = nationalIdNumber,
            email = email,
            phone = phone,
            organizationOrRole = organizationOrRole,
            requestedTier = requestedTier,
            idMediaSha256 = idMediaSha256,
            utcIso = now.utcIso,
            epochMillis = now.epochMillis
        )
        val (sha, algoId, pk, sig) = if (signingAlgorithm == SigningAlgorithm.HYBRID_PQC_WOTS) {
            val seal = PqcCryptoEngine.signPayloadHybrid(payload, BrandConstants.BRAND_SIGNATURE)
            listOf(seal.sha256Digest, seal.algorithm, seal.pqcPublicKey, seal.pqcSignature)
        } else {
            listOf(CryptoTimestampEngine.sha256Hex(payload), SigningAlgorithm.SHA256_STANDARD.id, "", "")
        }
        val entity = MemberApplicationEntity(
            applicationCode = appCode,
            fullName = fullName.trim(),
            nationalIdNumber = nationalIdNumber.trim(),
            email = email.trim(),
            phone = phone.trim(),
            organizationOrRole = organizationOrRole.trim(),
            requestedTier = requestedTier.trim(),
            notes = notes.trim(),
            frontIdPhotoPath = frontIdPhotoPath,
            frontIdPhotoSha256 = frontIdPhotoSha256,
            backIdPhotoPath = backIdPhotoPath,
            backIdPhotoSha256 = backIdPhotoSha256,
            idMediaSha256 = idMediaSha256,
            approvalStatus = MemberApprovalStatus.PENDING.id,
            cairoTime = "${now.cairoDate} ${now.cairoTime}",
            utcTime = now.utcIso,
            epochMillis = now.epochMillis,
            sha256Seal = sha,
            signingAlgorithm = algoId,
            pqcPublicKey = pk,
            pqcSignature = sig
        )
        val insertedId = vaultDao.insertMemberApplication(entity).toInt()
        return entity.copy(id = insertedId)
    }

    suspend fun reviewMemberApplication(
        id: Int,
        newStatus: MemberApprovalStatus,
        reviewerSignature: String,
        reviewerNote: String
    ): MemberApplicationEntity? {
        val now = CryptoTimestampEngine.captureNow()
        val sig = reviewerSignature.trim().ifBlank { BrandConstants.BRAND_SIGNATURE }
        val cairo = "${now.cairoDate} ${now.cairoTime}"
        vaultDao.updateMemberApplicationReview(
            id = id,
            status = newStatus.id,
            reviewerSignature = sig,
            reviewerNote = reviewerNote.trim(),
            reviewedAtCairo = cairo,
            reviewedAtUtc = now.utcIso
        )
        return vaultDao.getMemberApplicationById(id)
    }

    suspend fun deleteMemberApplication(id: Int) {
        val existing = vaultDao.getMemberApplicationById(id)
        if (existing != null) {
            KycMediaStorage.deleteStoredFiles(existing.frontIdPhotoPath, existing.backIdPhotoPath)
        }
        vaultDao.deleteMemberApplicationById(id)
    }
}
