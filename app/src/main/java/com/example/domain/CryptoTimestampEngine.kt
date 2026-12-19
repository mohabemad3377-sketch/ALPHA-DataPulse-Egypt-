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

    fun computeDocumentHash(
        projectTitle: String,
        ownerName: String,
        category: String,
        resourceUrl: String,
        notes: String,
        utcIso: String,
        epochMillis: Long
    ): String {
        val canonicalPayload = buildString {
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
        return sha256Hex(canonicalPayload)
    }

    fun computeOrderSeal(
        orderRef: String,
        planId: String,
        clientName: String,
        domainOrProject: String,
        regionCode: String,
        utcIso: String,
        epochMillis: Long
    ): String {
        val payload = "${BrandConstants.PLATFORM_NAME}|${BrandConstants.BRAND_SIGNATURE}|$orderRef|$planId|$clientName|$domainOrProject|$regionCode|$utcIso|$epochMillis"
        return sha256Hex(payload)
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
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
}
