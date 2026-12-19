package com.example

import com.example.data.local.TimestampCertificateEntity
import com.example.domain.BrandConstants
import com.example.domain.CryptoTimestampEngine
import com.example.domain.HostingCatalog
import com.example.domain.ReceiptFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `crypto timestamp seal detects tampering`() {
        val snapshot = CryptoTimestampEngine.captureNow(1766100000000L)
        val hash = CryptoTimestampEngine.computeDocumentHash(
            projectTitle = "Alpha Portal",
            ownerName = BrandConstants.BRAND_SIGNATURE,
            category = "Website",
            resourceUrl = BrandConstants.OFFICIAL_PORTAL_URL,
            notes = "Initial seal",
            utcIso = snapshot.utcIso,
            epochMillis = snapshot.epochMillis
        )

        assertEquals(64, hash.length)
        assertTrue(
            CryptoTimestampEngine.verifyCertificateIntegrity(
                projectTitle = "Alpha Portal",
                ownerName = BrandConstants.BRAND_SIGNATURE,
                category = "Website",
                resourceUrl = BrandConstants.OFFICIAL_PORTAL_URL,
                notes = "Initial seal",
                utcIso = snapshot.utcIso,
                epochMillis = snapshot.epochMillis,
                expectedHash = hash
            )
        )
        assertFalse(
            CryptoTimestampEngine.verifyCertificateIntegrity(
                projectTitle = "Alpha Portal Tampered",
                ownerName = BrandConstants.BRAND_SIGNATURE,
                category = "Website",
                resourceUrl = BrandConstants.OFFICIAL_PORTAL_URL,
                notes = "Initial seal",
                utcIso = snapshot.utcIso,
                epochMillis = snapshot.epochMillis,
                expectedHash = hash
            )
        )
    }

    @Test
    fun `hosting cost calculator scales with vcpu and ram`() {
        val small = HostingCatalog.estimateCustomCluster(
            vCpu = 2,
            ramGb = 4,
            nvmeGb = 50,
            ddosShield = false,
            antiTamperSeal = false
        )
        val large = HostingCatalog.estimateCustomCluster(
            vCpu = 32,
            ramGb = 128,
            nvmeGb = 2000,
            ddosShield = true,
            antiTamperSeal = true
        )
        assertTrue(large.monthlyUsd > small.monthlyUsd)
        assertEquals(large.monthlyUsd * 10, large.annualUsd)
    }

    @Test
    fun `formatted certificate receipt contains branding and sha256`() {
        val cert = TimestampCertificateEntity(
            id = 1,
            certificateCode = "ADP-EG-77001",
            projectTitle = "Dopamine Enterprise Portal",
            ownerName = BrandConstants.BRAND_SIGNATURE,
            category = "Website",
            resourceUrl = BrandConstants.OFFICIAL_PORTAL_URL,
            notes = "Verified production release",
            cairoTime = "2026-12-19 10:00:00",
            utcTime = "2026-12-19T08:00:00Z",
            epochMillis = 1766131200000L,
            sha256Hash = "abcdef1234567890",
            brandSignature = BrandConstants.BRAND_SIGNATURE,
            platformName = BrandConstants.PLATFORM_NAME
        )
        val html = ReceiptFormatter.buildCertificateHtmlReceipt(cert)
        assertTrue(html.contains(BrandConstants.PLATFORM_NAME))
        assertTrue(html.contains(BrandConstants.BRAND_SIGNATURE))
        assertTrue(html.contains("abcdef1234567890"))
    }

    @Test
    fun `domain normalization appends selected TLD cleanly`() {
        assertEquals("alphadatapulse.eg", com.example.domain.DomainWhoisService.normalizeFqdn("https://AlphaDataPulse/", ".eg"))
        assertEquals("example.io", com.example.domain.DomainWhoisService.normalizeFqdn("example.io", ".com"))
    }

    @Test
    fun `enterprise security store validates https webhooks and signs payloads`() {
        assertTrue(com.example.data.local.EnterpriseSecurityStore.isValidHttpsWebhook("https://api.alphadatapulse.eg/webhook"))
        assertFalse(com.example.data.local.EnterpriseSecurityStore.isValidHttpsWebhook("http://insecure.example.com/hook"))
        assertFalse(com.example.data.local.EnterpriseSecurityStore.isValidHttpsWebhook("not-a-url"))

        val token = com.example.data.local.EnterpriseSecurityStore.generateEnterpriseToken()
        assertTrue(token.startsWith("adp_live_"))
        assertTrue(token.length > 32)

        val sig1 = com.example.data.local.EnterpriseSecurityStore.computeHmacSha256("whsec_test_key", "{\"event\":\"ping\"}")
        val sig2 = com.example.data.local.EnterpriseSecurityStore.computeHmacSha256("whsec_test_key", "{\"event\":\"ping\"}")
        assertEquals(64, sig1.length)
        assertEquals(sig1, sig2)
    }

    @Test
    fun `live security auditor scores hardened vs exposed headers accurately`() {
        val exposed = com.example.domain.LiveSecurityAuditor.evaluateHeaders(
            targetUrl = "https://www.egyhosting.com/web-design.php",
            finalHost = "www.egyhosting.com",
            isHttps = true,
            tlsCipher = "TLS_AES_256_GCM_SHA384",
            statusCode = 200,
            responseTimeMs = 120L,
            headersLower = mapOf(
                "server" to "Apache",
                "x-powered-by" to "PHP/8.1"
            ),
            cairoTimestamp = "2026-12-19 11:20:00"
        )
        assertEquals(0, exposed.scorePercent)
        assertEquals(64, exposed.sha256AuditSeal.length)

        val hardened = com.example.domain.LiveSecurityAuditor.evaluateHeaders(
            targetUrl = "https://alphadatapulse.eg",
            finalHost = "alphadatapulse.eg",
            isHttps = true,
            tlsCipher = "TLS_AES_256_GCM_SHA384",
            statusCode = 200,
            responseTimeMs = 18L,
            headersLower = mapOf(
                "strict-transport-security" to "max-age=63072000; includeSubDomains; preload",
                "content-security-policy" to "default-src 'self'; frame-ancestors 'none';",
                "x-frame-options" to "DENY",
                "x-content-type-options" to "nosniff",
                "referrer-policy" to "strict-origin-when-cross-origin",
                "permissions-policy" to "geolocation=(), camera=()"
            ),
            cairoTimestamp = "2026-12-19 11:20:00"
        )
        assertEquals(100, hardened.scorePercent)
        assertTrue(com.example.domain.SecurityRemediationGenerator.generateNginxHardeningSnippet().contains("Strict-Transport-Security"))
        assertTrue(com.example.domain.PdfInvoiceExporter.maskClientName("AboYoussef").contains("[PII Redacted]"))
    }
}
