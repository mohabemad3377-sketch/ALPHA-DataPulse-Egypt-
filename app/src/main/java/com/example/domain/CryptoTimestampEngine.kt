package com.example.domain

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class LiveTimeSnapshot(
    val epochMillis: Long,
    val cairoTime: String,
    val cairoDate: String,
    val utcIso: String,
    val utcReadable: String
)

object CryptoTimestampEngine {

    fun captureNow(epochMillis: Long = System.currentTimeMillis()): LiveTimeSnapshot {
        val date = Date(epochMillis)

        val cairoZone = TimeZone.getTimeZone("Africa/Cairo")
        val utcZone = TimeZone.getTimeZone("UTC")

        val cairoTimeFmt = SimpleDateFormat("HH:mm:ss", Locale.US).apply { timeZone = cairoZone }
        val cairoDateFmt = SimpleDateFormat("yyyy-MM-dd (EEE)", Locale.US).apply { timeZone = cairoZone }
        val utcIsoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = utcZone }
        val utcReadableFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).apply { timeZone = utcZone }

        return LiveTimeSnapshot(
            epochMillis = epochMillis,
            cairoTime = cairoTimeFmt.format(date),
            cairoDate = cairoDateFmt.format(date),
            utcIso = utcIsoFmt.format(date),
            utcReadable = utcReadableFmt.format(date)
        )
    }

    fun buildCanonicalDocumentPayload(
        projectTitle: String,
        ownerName: String,
        category: String,
        resourceUrl: String,
        notes: String,
        utcIso: String,
        epochMillis: Long
    ): String = buildString {
        append("PLATFORM=").append(BrandConstants.PLATFORM_NAME).append('|')
        append("BRAND=").append(BrandConstants.BRAND_SIGNATURE).append('|')
        append("TITLE=").append(projectTitle.trim()).append('|')
        append("OWNER=").append(ownerName.trim()).append('|')
        append("CATEGORY=").append(category.trim()).append('|')
        append("URL=").append(resourceUrl.trim()).append('|')
        append("NOTES=").append(notes.trim()).append('|')
        append("UTC=").append(utcIso).append('|')
        append("EPOCH=").append(epochMillis)
    }

    fun computeDocumentHash(
        projectTitle: String,
        ownerName: String,
        category: String,
        resourceUrl: String,
        notes: String,
        utcIso: String,
        epochMillis: Long
    ): String {
        val canonicalPayload = buildCanonicalDocumentPayload(
            projectTitle = projectTitle,
            ownerName = ownerName,
            category = category,
            resourceUrl = resourceUrl,
            notes = notes,
            utcIso = utcIso,
            epochMillis = epochMillis
        )
        return sha256Hex(canonicalPayload)
    }

    fun buildCanonicalOrderPayload(
        orderRef: String,
        planId: String,
        clientName: String,
        domainOrProject: String,
        regionCode: String,
        utcIso: String,
        epochMillis: Long
    ): String =
        "${BrandConstants.PLATFORM_NAME}|${BrandConstants.BRAND_SIGNATURE}|$orderRef|$planId|${clientName.trim()}|${domainOrProject.trim()}|$regionCode|$utcIso|$epochMillis"

    fun computeOrderSeal(
        orderRef: String,
        planId: String,
        clientName: String,
        domainOrProject: String,
        regionCode: String,
        utcIso: String,
        epochMillis: Long
    ): String = sha256Hex(
        buildCanonicalOrderPayload(
            orderRef = orderRef,
            planId = planId,
            clientName = clientName,
            domainOrProject = domainOrProject,
            regionCode = regionCode,
            utcIso = utcIso,
            epochMillis = epochMillis
        )
    )

    fun sha256Hex(input: String): String = sha256Hex(input.toByteArray(Charsets.UTF_8))

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun maskNationalId(raw: String): String {
        val clean = raw.trim()
        if (clean.length <= 4) return "*".repeat(clean.length.coerceAtLeast(3))
        if (clean.length <= 7) {
            return "${clean.take(2)}${"*".repeat(clean.length - 4)}${clean.takeLast(2)}"
        }
        return "${clean.take(3)}${"*".repeat(clean.length - 6)}${clean.takeLast(3)}"
    }

    fun buildCanonicalMemberPayload(
        applicationCode: String,
        fullName: String,
        nationalIdNumber: String,
        email: String,
        phone: String,
        organizationOrRole: String,
        requestedTier: String,
        idMediaSha256: String,
        utcIso: String,
        epochMillis: Long
    ): String = buildString {
        append("PLATFORM=").append(BrandConstants.PLATFORM_NAME).append('|')
        append("BRAND=").append(BrandConstants.BRAND_SIGNATURE).append('|')
        append("APP_CODE=").append(applicationCode.trim()).append('|')
        append("NAME=").append(fullName.trim()).append('|')
        append("NID=").append(nationalIdNumber.trim()).append('|')
        append("EMAIL=").append(email.trim().lowercase()).append('|')
        append("PHONE=").append(phone.trim()).append('|')
        append("ORG=").append(organizationOrRole.trim()).append('|')
        append("TIER=").append(requestedTier.trim()).append('|')
        append("MEDIA_SHA256=").append(idMediaSha256.trim().lowercase()).append('|')
        append("UTC=").append(utcIso).append('|')
        append("EPOCH=").append(epochMillis)
    }

    fun verifyFullMemberSeal(
        applicationCode: String,
        fullName: String,
        nationalIdNumber: String,
        email: String,
        phone: String,
        organizationOrRole: String,
        requestedTier: String,
        idMediaSha256: String,
        utcIso: String,
        epochMillis: Long,
        expectedSha256: String,
        signingAlgorithm: String,
        pqcPublicKey: String,
        pqcSignature: String
    ): Boolean {
        val payload = buildCanonicalMemberPayload(
            applicationCode = applicationCode,
            fullName = fullName,
            nationalIdNumber = nationalIdNumber,
            email = email,
            phone = phone,
            organizationOrRole = organizationOrRole,
            requestedTier = requestedTier,
            idMediaSha256 = idMediaSha256,
            utcIso = utcIso,
            epochMillis = epochMillis
        )
        val recomputed = sha256Hex(payload)
        if (!recomputed.equals(expectedSha256.trim(), ignoreCase = true)) return false
        if (SigningAlgorithm.fromId(signingAlgorithm) != SigningAlgorithm.HYBRID_PQC_WOTS) {
            return true
        }
        return PqcCryptoEngine.verifyHybridSignature(
            canonicalPayload = payload,
            expectedSha256 = expectedSha256,
            pqcPublicKey = pqcPublicKey,
            pqcSignatureHex = pqcSignature
        )
    }

    fun sanitizeDownloadFilename(rawName: String, fallback: String): String {
        val clean = rawName.trim()
            .replace("..", "_")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_', '.')
        return clean.ifBlank { fallback }.take(96)
    }

    fun verifyCertificateIntegrity(
        projectTitle: String,
        ownerName: String,
        category: String,
        resourceUrl: String,
        notes: String,
        utcIso: String,
        epochMillis: Long,
        expectedHash: String
    ): Boolean {
        val recomputed = computeDocumentHash(
            projectTitle = projectTitle,
            ownerName = ownerName,
            category = category,
            resourceUrl = resourceUrl,
            notes = notes,
            utcIso = utcIso,
            epochMillis = epochMillis
        )
        return recomputed.equals(expectedHash.trim(), ignoreCase = true)
    }

    fun verifyFullCertificateSeal(
        projectTitle: String,
        ownerName: String,
        category: String,
        resourceUrl: String,
        notes: String,
        utcIso: String,
        epochMillis: Long,
        expectedHash: String,
        signingAlgorithm: String,
        pqcPublicKey: String,
        pqcSignature: String
    ): Boolean {
        val shaOk = verifyCertificateIntegrity(
            projectTitle = projectTitle,
            ownerName = ownerName,
            category = category,
            resourceUrl = resourceUrl,
            notes = notes,
            utcIso = utcIso,
            epochMillis = epochMillis,
            expectedHash = expectedHash
        )
        if (!shaOk) return false
        if (SigningAlgorithm.fromId(signingAlgorithm) != SigningAlgorithm.HYBRID_PQC_WOTS) {
            return true
        }
        val payload = buildCanonicalDocumentPayload(
            projectTitle = projectTitle,
            ownerName = ownerName,
            category = category,
            resourceUrl = resourceUrl,
            notes = notes,
            utcIso = utcIso,
            epochMillis = epochMillis
        )
        return PqcCryptoEngine.verifyHybridSignature(
            canonicalPayload = payload,
            expectedSha256 = expectedHash,
            pqcPublicKey = pqcPublicKey,
            pqcSignatureHex = pqcSignature
        )
    }
}
