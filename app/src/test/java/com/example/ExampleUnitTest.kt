package com.example

import com.example.data.local.EnterpriseSecurityStore
import com.example.data.local.HostingOrderEntity
import com.example.data.local.KycMediaStorage
import com.example.data.local.MemberApplicationEntity
import com.example.data.local.MemberApprovalStatus
import com.example.data.local.TimestampCertificateEntity
import com.example.domain.BrandConstants
import com.example.domain.CryptoTimestampEngine
import com.example.domain.DiagnosticStatus
import com.example.domain.DnsFailoverSimulator
import com.example.domain.DnsRecordType
import com.example.domain.DnsResolverCheck
import com.example.domain.DomainWhoisService
import com.example.domain.EdgeTelemetryService
import com.example.domain.HostingCatalog
import com.example.domain.LiveSecurityAuditor
import com.example.domain.OperationsDiagnosticsEngine
import com.example.domain.PdfInvoiceExporter
import com.example.domain.PqcCryptoEngine
import com.example.domain.PrivacyShieldSettings
import com.example.domain.ReceiptFormatter
import com.example.domain.SecurityRemediationGenerator
import com.example.domain.ServiceRoute
import com.example.domain.SigningAlgorithm
import com.example.domain.SimulatedRegionStatus
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import com.example.security.BiometricAvailability
import com.example.security.BiometricOperatorAuthManager
import com.example.domain.AppLanguage
import com.example.domain.SovereignGeminiCopilotEngine
import com.example.domain.SslDnsInspectorService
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
    fun `pqc hybrid signature signs verifies and rejects tampering`() {
        val snapshot = CryptoTimestampEngine.captureNow(1766100000000L)
        val payload = CryptoTimestampEngine.buildCanonicalDocumentPayload(
            projectTitle = "Quantum Release 2030",
            ownerName = BrandConstants.BRAND_SIGNATURE,
            category = "Software Build",
            resourceUrl = BrandConstants.OFFICIAL_PORTAL_URL,
            notes = "PQC WOTS+ signed bundle",
            utcIso = snapshot.utcIso,
            epochMillis = snapshot.epochMillis
        )

        val seal = PqcCryptoEngine.signPayloadHybrid(payload, BrandConstants.BRAND_SIGNATURE)
        assertEquals(SigningAlgorithm.HYBRID_PQC_WOTS.id, seal.algorithm)
        assertEquals(64, seal.sha256Digest.length)
        assertEquals(128, seal.pqcPublicKey.length)
        assertEquals(67 * 16 * 2, seal.pqcSignature.length)

        assertTrue(
            PqcCryptoEngine.verifyHybridSignature(
                canonicalPayload = payload,
                expectedSha256 = seal.sha256Digest,
                pqcPublicKey = seal.pqcPublicKey,
                pqcSignatureHex = seal.pqcSignature
            )
        )

        // Tamper payload
        assertFalse(
            PqcCryptoEngine.verifyHybridSignature(
                canonicalPayload = "$payload-tampered",
                expectedSha256 = seal.sha256Digest,
                pqcPublicKey = seal.pqcPublicKey,
                pqcSignatureHex = seal.pqcSignature
            )
        )

        // Tamper PQC signature byte
        val mutatedSig = (if (seal.pqcSignature.startsWith("0")) "f" else "0") + seal.pqcSignature.drop(1)
        assertFalse(
            PqcCryptoEngine.verifyHybridSignature(
                canonicalPayload = payload,
                expectedSha256 = seal.sha256Digest,
                pqcPublicKey = seal.pqcPublicKey,
                pqcSignatureHex = mutatedSig
            )
        )

        // Tamper PQC public root
        val mutatedPk = (if (seal.pqcPublicKey.startsWith("a")) "b" else "a") + seal.pqcPublicKey.drop(1)
        assertFalse(
            PqcCryptoEngine.verifyHybridSignature(
                canonicalPayload = payload,
                expectedSha256 = seal.sha256Digest,
                pqcPublicKey = mutatedPk,
                pqcSignatureHex = seal.pqcSignature
            )
        )

        // Reject malformed lengths
        assertFalse(
            PqcCryptoEngine.verifyHybridSignature(
                canonicalPayload = payload,
                expectedSha256 = seal.sha256Digest,
                pqcPublicKey = "deadbeef",
                pqcSignatureHex = seal.pqcSignature
            )
        )
    }

    @Test
    fun `verifyFullCertificateSeal validates both hybrid pqc and sha256 standard records`() {
        val snapshot = CryptoTimestampEngine.captureNow(1766100000000L)
        val payload = CryptoTimestampEngine.buildCanonicalDocumentPayload(
            projectTitle = "Dual Seal Check",
            ownerName = BrandConstants.BRAND_SIGNATURE,
            category = "License",
            resourceUrl = BrandConstants.OFFICIAL_PORTAL_URL,
            notes = "Check both algos",
            utcIso = snapshot.utcIso,
            epochMillis = snapshot.epochMillis
        )
        val hybridSeal = PqcCryptoEngine.signPayloadHybrid(payload, BrandConstants.BRAND_SIGNATURE)

        assertTrue(
            CryptoTimestampEngine.verifyFullCertificateSeal(
                projectTitle = "Dual Seal Check",
                ownerName = BrandConstants.BRAND_SIGNATURE,
                category = "License",
                resourceUrl = BrandConstants.OFFICIAL_PORTAL_URL,
                notes = "Check both algos",
                utcIso = snapshot.utcIso,
                epochMillis = snapshot.epochMillis,
                expectedHash = hybridSeal.sha256Digest,
                signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
                pqcPublicKey = hybridSeal.pqcPublicKey,
                pqcSignature = hybridSeal.pqcSignature
            )
        )

        // Fails if PQC vector stripped while tagged as HYBRID_PQC_WOTS
        assertFalse(
            CryptoTimestampEngine.verifyFullCertificateSeal(
                projectTitle = "Dual Seal Check",
                ownerName = BrandConstants.BRAND_SIGNATURE,
                category = "License",
                resourceUrl = BrandConstants.OFFICIAL_PORTAL_URL,
                notes = "Check both algos",
                utcIso = snapshot.utcIso,
                epochMillis = snapshot.epochMillis,
                expectedHash = hybridSeal.sha256Digest,
                signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
                pqcPublicKey = "",
                pqcSignature = ""
            )
        )

        // Standard SHA-256 validates cleanly without PQC fields
        assertTrue(
            CryptoTimestampEngine.verifyFullCertificateSeal(
                projectTitle = "Dual Seal Check",
                ownerName = BrandConstants.BRAND_SIGNATURE,
                category = "License",
                resourceUrl = BrandConstants.OFFICIAL_PORTAL_URL,
                notes = "Check both algos",
                utcIso = snapshot.utcIso,
                epochMillis = snapshot.epochMillis,
                expectedHash = hybridSeal.sha256Digest,
                signingAlgorithm = SigningAlgorithm.SHA256_STANDARD.id,
                pqcPublicKey = "",
                pqcSignature = ""
            )
        )
    }

    @Test
    fun `dns failover simulator reroutes outages and updates ping heatmap`() {
        val initial = DnsFailoverSimulator.restoreAllRegions("2026-12-19 10:00:00")
        assertTrue(initial.simulationModeActive)
        assertEquals(100, initial.regions.sumOf { it.allocatedTrafficPercent })
        assertEquals(40, initial.regions.first { it.code == "EG-CAI-01" }.allocatedTrafficPercent)

        // Take Cairo offline -> reroutes 40% to Frankfurt (25% + 40% = 65%)
        val cairoOut = DnsFailoverSimulator.toggleRegionOutage(initial, "EG-CAI-01", "2026-12-19 10:01:00")
        val caiNode = cairoOut.regions.first { it.code == "EG-CAI-01" }
        val fraNode = cairoOut.regions.first { it.code == "DE-FRA-01" }
        assertEquals(SimulatedRegionStatus.OFFLINE, caiNode.status)
        assertEquals(0, caiNode.allocatedTrafficPercent)
        assertEquals("DE-FRA-01", caiNode.reroutedToCode)
        assertEquals(65, fraNode.allocatedTrafficPercent)
        assertEquals(100, cairoOut.regions.sumOf { it.allocatedTrafficPercent })
        assertTrue(cairoOut.logs.first().isAlert)

        // Take Frankfurt offline too -> both CAI(40) + FRA(25) shift to US-NYC-01 (20+40+25=85%)
        val twoOut = DnsFailoverSimulator.toggleRegionOutage(cairoOut, "DE-FRA-01", "2026-12-19 10:02:00")
        val nycNode = twoOut.regions.first { it.code == "US-NYC-01" }
        assertEquals(85, nycNode.allocatedTrafficPercent)
        assertEquals(100, twoOut.regions.sumOf { it.allocatedTrafficPercent })

        // Take NYC and TYO offline -> total 0% active + emergency log
        val threeOut = DnsFailoverSimulator.toggleRegionOutage(twoOut, "US-NYC-01", "2026-12-19 10:03:00")
        val allOut = DnsFailoverSimulator.toggleRegionOutage(threeOut, "JP-TYO-01", "2026-12-19 10:04:00")
        assertEquals(0, allOut.regions.sumOf { it.allocatedTrafficPercent })
        assertTrue(allOut.logs.first().detail.en.contains("All edge regions offline"))

        // Advance heatmap while offline vs online
        val telemetry = EdgeTelemetryService.initialTelemetry().map {
            it.copy(
                currentLatencyMs = it.node.latencyMs,
                isOnline = true,
                latencyHistoryMs = listOf(it.node.latencyMs)
            )
        }
        val ticked = DnsFailoverSimulator.advanceHeatmapTick(cairoOut, telemetry)
        assertEquals(999, ticked.latencyMatrix["EG-CAI-01"]?.last())
        val fraPing = ticked.latencyMatrix["DE-FRA-01"]?.last() ?: -1
        assertTrue("Expected valid healthy RTT for FRA, got $fraPing", fraPing in 5..220)

        // Restore all resets cleanly
        val restored = DnsFailoverSimulator.restoreAllRegions("2026-12-19 10:05:00")
        assertTrue(restored.regions.all { it.status == SimulatedRegionStatus.HEALTHY })
        assertEquals(100, restored.regions.sumOf { it.allocatedTrafficPercent })
        assertFalse(restored.logs.first().isAlert)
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
    fun `formatted certificate and order receipts escape xss and include pqc blocks`() {
        val cert = TimestampCertificateEntity(
            id = 1,
            certificateCode = "ADP-EG-77001",
            projectTitle = "Dopamine <script>alert(1)</script> Portal",
            ownerName = BrandConstants.BRAND_SIGNATURE,
            category = "Website",
            resourceUrl = BrandConstants.OFFICIAL_PORTAL_URL,
            notes = "Verified production release",
            cairoTime = "2026-12-19 10:00:00",
            utcTime = "2026-12-19T08:00:00Z",
            epochMillis = 1766131200000L,
            sha256Hash = "abcdef1234567890",
            brandSignature = BrandConstants.BRAND_SIGNATURE,
            platformName = BrandConstants.PLATFORM_NAME,
            signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
            pqcPublicKey = "a".repeat(128),
            pqcSignature = "b".repeat(2144)
        )
        val html = ReceiptFormatter.buildCertificateHtmlReceipt(cert)
        assertTrue(html.contains(BrandConstants.PLATFORM_NAME))
        assertTrue(html.contains(BrandConstants.BRAND_SIGNATURE))
        assertTrue(html.contains("abcdef1234567890"))
        assertTrue(html.contains("QUANTUM-RESISTANT PQC WOTS+-SHA512"))
        assertFalse(html.contains("<script>alert(1)</script>"))
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"))

        val order = HostingOrderEntity(
            id = 2,
            orderRef = "ORD-770777",
            planId = "ent-sovereign",
            planTitle = "Sovereign Cloud",
            segmentLabel = "Enterprise",
            clientName = "Global <Org> & Co",
            domainOrProject = "cloud.example.eg",
            regionCode = "EG-CAI-01",
            billingCycle = "Annual",
            totalPriceUsd = 2990,
            cairoTime = "2026-12-19 10:00:00",
            utcTime = "2026-12-19T08:00:00Z",
            epochMillis = 1766131200000L,
            sha256Seal = "1234deadbeef",
            signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
            pqcSeal = "c".repeat(128)
        )
        val orderHtml = ReceiptFormatter.buildOrderHtmlReceipt(order)
        assertTrue(orderHtml.contains("PQC WOTS+-SHA512 PUBLIC ROOT"))
        assertTrue(orderHtml.contains("Global &lt;Org&gt; &amp; Co"))
    }

    @Test
    fun `sanitizeDownloadFilename neutralizes path traversal and unsafe characters`() {
        assertEquals(
            "etc_passwd_test.pdf",
            CryptoTimestampEngine.sanitizeDownloadFilename("../../etc/passwd?test.pdf", "fallback.pdf")
        )
        assertEquals(
            "fallback.html",
            CryptoTimestampEngine.sanitizeDownloadFilename("   ///   ", "fallback.html")
        )
    }

    @Test
    fun `domain normalization appends selected TLD cleanly`() {
        assertEquals("alphadatapulse.eg", DomainWhoisService.normalizeFqdn("https://AlphaDataPulse/", ".eg"))
        assertEquals("example.io", DomainWhoisService.normalizeFqdn("example.io", ".com"))
    }

    @Test
    fun `enterprise security store validates https webhooks and signs payloads`() {
        assertTrue(EnterpriseSecurityStore.isValidHttpsWebhook("https://api.alphadatapulse.eg/webhook"))
        assertFalse(EnterpriseSecurityStore.isValidHttpsWebhook("http://insecure.example.com/hook"))
        assertFalse(EnterpriseSecurityStore.isValidHttpsWebhook("not-a-url"))

        val token = EnterpriseSecurityStore.generateEnterpriseToken()
        assertTrue(token.startsWith("adp_live_"))
        assertTrue(token.length > 32)

        val sig1 = EnterpriseSecurityStore.computeHmacSha256("whsec_test_key", "{\"event\":\"ping\"}")
        val sig2 = EnterpriseSecurityStore.computeHmacSha256("whsec_test_key", "{\"event\":\"ping\"}")
        assertEquals(64, sig1.length)
        assertEquals(sig1, sig2)
    }

    @Test
    fun `live security auditor scores hardened vs exposed headers accurately`() {
        val exposed = LiveSecurityAuditor.evaluateHeaders(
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

        val hardened = LiveSecurityAuditor.evaluateHeaders(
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
        assertTrue(SecurityRemediationGenerator.generateNginxHardeningSnippet().contains("Strict-Transport-Security"))
        assertTrue(PdfInvoiceExporter.maskClientName("AboYoussef").contains("[PII Redacted]"))
    }

    @Test
    fun `operations diagnostics runs pqc self test and builds signed html report`() {
        assertEquals(30, EdgeTelemetryService.WINDOW_60S_SAMPLES)
        assertEquals(2000L, EdgeTelemetryService.POLL_INTERVAL_MS)

        val telemetry = EdgeTelemetryService.initialTelemetry().mapIndexed { idx, t ->
            t.copy(currentLatencyMs = 10 + idx * 15, isOnline = true, latencyHistoryMs = listOf(10 + idx * 15))
        }
        val report = OperationsDiagnosticsEngine.runComprehensiveCheck(
            certificateCount = 2,
            orderCount = 1,
            telemetryList = telemetry,
            enterpriseConfig = com.example.data.local.EnterpriseApiConfig(
                webhookUrl = "https://api.alphadatapulse.eg/webhook"
            ),
            privacySettings = PrivacyShieldSettings(),
            isAuthenticated = true,
            authenticatedEmail = "operator@alphadatapulse.eg",
            databaseIdConfigured = true
        )

        assertEquals(5, report.checks.size)
        assertEquals(100, report.scorePercent)
        assertEquals(0, report.failCount)
        assertEquals(DiagnosticStatus.PASS, report.checks.first { it.id == "crypto_pqc" }.status)
        assertEquals(64, report.digestSha256.length)

        val html = OperationsDiagnosticsEngine.buildMaintenanceReportHtml(report)
        assertTrue(html.contains(BrandConstants.PLATFORM_NAME))
        assertTrue(html.contains(report.digestSha256))
    }

    @Test
    fun `ssl dns inspector normalizes hosts computes tls metrics and propagation consensus`() {
        assertEquals("alphadatapulse.eg", SslDnsInspectorService.normalizeHost("https://AlphaDataPulse.eg/portal:443"))
        assertEquals("dopamine.eg", SslDnsInspectorService.normalizeHost("dopamine"))

        val nowMs = 1766100000000L
        val thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L
        val tls = SslDnsInspectorService.evaluateTlsSessionMetrics(
            host = "alphadatapulse.eg",
            protocol = "TLSv1.3",
            cipherSuite = "TLS_AES_256_GCM_SHA384",
            subjectDn = "CN=alphadatapulse.eg,O=Alpha",
            issuerDn = "C=US,CN=R11",
            notBeforeEpochMs = nowMs - thirtyDaysMs,
            notAfterEpochMs = nowMs + thirtyDaysMs,
            nowEpochMs = nowMs,
            sanDomains = listOf("alphadatapulse.eg", "www.alphadatapulse.eg", "alphadatapulse.eg"),
            encodedCertBytes = "sample-x509-bytes".toByteArray(),
            handshakeMs = 24L
        )
        assertTrue(tls.reachable)
        assertEquals("alphadatapulse.eg", tls.subjectCn)
        assertEquals("R11", tls.issuerCn)
        assertEquals(30L, tls.daysRemaining)
        assertEquals(2, tls.sanDomains.size)
        assertTrue(tls.sha256Fingerprint.contains(":"))

        val fullConsensusChecks = listOf(
            DnsResolverCheck("Cloudflare", "1.1.1.1", true, 0, "NOERROR", listOf("1.1.1.1", "1.0.0.1"), 300, 12L),
            DnsResolverCheck("Google", "8.8.8.8", true, 0, "NOERROR", listOf("1.0.0.1", "1.1.1.1"), 300, 18L),
            DnsResolverCheck("Quad9", "9.9.9.9", true, 0, "NOERROR", listOf("1.1.1.1", "1.0.0.1"), 300, 21L)
        )
        assertEquals(100, SslDnsInspectorService.computePropagationConsensus(fullConsensusChecks))

        val partialChecks = listOf(
            DnsResolverCheck("Cloudflare", "1.1.1.1", true, 0, "NOERROR", listOf("1.1.1.1"), 300, 12L),
            DnsResolverCheck("Google", "8.8.8.8", true, 0, "NOERROR", listOf("1.1.1.1"), 300, 18L),
            DnsResolverCheck("Quad9", "9.9.9.9", false, -1, "ERR", emptyList(), null, 45L, "Timeout")
        )
        assertEquals(66, SslDnsInspectorService.computePropagationConsensus(partialChecks))
        assertEquals("MX", DnsRecordType.MX.label)
    }

    @Test
    fun `bilingual services catalog covers all app capabilities and member kyc routes`() {
        val services = HostingCatalog.services
        assertEquals(7, services.size)
        services.forEach { srv ->
            assertTrue(srv.title.ar.isNotBlank())
            assertTrue(srv.title.en.isNotBlank())
            assertTrue(srv.description.ar.isNotBlank())
            assertTrue(srv.description.en.isNotBlank())
            assertTrue(srv.tag.ar.isNotBlank())
            assertTrue(srv.tag.en.isNotBlank())
            assertTrue(srv.metric.isNotBlank())
        }
        val routes = services.map { it.route }.toSet()
        assertTrue(routes.containsAll(listOf(ServiceRoute.PLANS, ServiceRoute.TELEMETRY, ServiceRoute.VAULT, ServiceRoute.KYC, ServiceRoute.PORTAL)))
    }

    @Test
    fun `member kyc seal masks national id detects tampering and builds xss safe html receipt`() {
        assertEquals("298********567", CryptoTimestampEngine.maskNationalId("29805051234567"))
        assertEquals("12**56", CryptoTimestampEngine.maskNationalId("123456"))

        val snapshot = CryptoTimestampEngine.captureNow(1766757600000L)
        val frontSha = CryptoTimestampEngine.sha256Hex("front-id-bytes".toByteArray())
        val backSha = CryptoTimestampEngine.sha256Hex("back-id-bytes".toByteArray())
        val mediaSha = KycMediaStorage.computeCombinedMediaSha256(frontSha, backSha)

        val payload = CryptoTimestampEngine.buildCanonicalMemberPayload(
            applicationCode = "MEM-EG-77001",
            fullName = "Karim <Sovereign> Member",
            nationalIdNumber = "29805051234567",
            email = "karim@alphadatapulse.eg",
            phone = "+201000000001",
            organizationOrRole = "Infra Lead",
            requestedTier = "Enterprise Flagship",
            idMediaSha256 = mediaSha,
            utcIso = snapshot.utcIso,
            epochMillis = snapshot.epochMillis
        )
        val hybrid = PqcCryptoEngine.signPayloadHybrid(payload, BrandConstants.BRAND_SIGNATURE)

        assertTrue(
            CryptoTimestampEngine.verifyFullMemberSeal(
                applicationCode = "MEM-EG-77001",
                fullName = "Karim <Sovereign> Member",
                nationalIdNumber = "29805051234567",
                email = "karim@alphadatapulse.eg",
                phone = "+201000000001",
                organizationOrRole = "Infra Lead",
                requestedTier = "Enterprise Flagship",
                idMediaSha256 = mediaSha,
                utcIso = snapshot.utcIso,
                epochMillis = snapshot.epochMillis,
                expectedSha256 = hybrid.sha256Digest,
                signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
                pqcPublicKey = hybrid.pqcPublicKey,
                pqcSignature = hybrid.pqcSignature
            )
        )

        // Tampering with National ID breaks verification
        assertFalse(
            CryptoTimestampEngine.verifyFullMemberSeal(
                applicationCode = "MEM-EG-77001",
                fullName = "Karim <Sovereign> Member",
                nationalIdNumber = "29805051234999",
                email = "karim@alphadatapulse.eg",
                phone = "+201000000001",
                organizationOrRole = "Infra Lead",
                requestedTier = "Enterprise Flagship",
                idMediaSha256 = mediaSha,
                utcIso = snapshot.utcIso,
                epochMillis = snapshot.epochMillis,
                expectedSha256 = hybrid.sha256Digest,
                signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
                pqcPublicKey = hybrid.pqcPublicKey,
                pqcSignature = hybrid.pqcSignature
            )
        )

        val entity = MemberApplicationEntity(
            id = 7,
            applicationCode = "MEM-EG-77001",
            fullName = "Karim <script>alert(1)</script> Member",
            nationalIdNumber = "29805051234567",
            email = "karim@alphadatapulse.eg",
            phone = "+201000000001",
            organizationOrRole = "Infra Lead",
            requestedTier = "Enterprise Flagship",
            notes = "KYC onboarding",
            frontIdPhotoPath = "/tmp/front.jpg",
            frontIdPhotoSha256 = frontSha,
            backIdPhotoPath = "/tmp/back.jpg",
            backIdPhotoSha256 = backSha,
            idMediaSha256 = mediaSha,
            approvalStatus = MemberApprovalStatus.APPROVED.id,
            reviewerSignature = BrandConstants.BRAND_SIGNATURE,
            reviewerNote = "Verified & Accepted",
            reviewedAtCairo = "${snapshot.cairoDate} ${snapshot.cairoTime}",
            reviewedAtUtc = snapshot.utcIso,
            cairoTime = "${snapshot.cairoDate} ${snapshot.cairoTime}",
            utcTime = snapshot.utcIso,
            epochMillis = snapshot.epochMillis,
            sha256Seal = hybrid.sha256Digest,
            signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
            pqcPublicKey = hybrid.pqcPublicKey,
            pqcSignature = hybrid.pqcSignature
        )
        val html = ReceiptFormatter.buildMemberMembershipHtmlReceipt(entity)
        assertTrue(html.contains("298********567"))
        assertFalse(html.contains("29805051234567"))
        assertFalse(html.contains("<script>alert(1)</script>"))
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"))
        assertTrue(html.contains(BrandConstants.BRAND_SIGNATURE))
        assertTrue(html.contains("APPROVED"))
    }

    @Test
    fun `enterprise billing statement computes multi-order tax ledger and exports multipage pdf`() {
        val sampleOrders = (1..18).map { idx ->
            HostingOrderEntity(
                id = idx,
                orderRef = "ORD-EG-${7700 + idx}",
                planId = "ent-sovereign",
                planTitle = "Sovereign Cloud #$idx",
                segmentLabel = "Enterprise",
                clientName = "Nile Cloud Corp",
                domainOrProject = "node$idx.alphadatapulse.eg",
                regionCode = if (idx % 2 == 0) "EG-CAI-01" else "DE-FRA-01",
                billingCycle = "Annual",
                totalPriceUsd = 1000,
                cairoTime = "2026-12-26 12:00:00",
                utcTime = "2026-12-26T10:00:00Z",
                epochMillis = 1766743200000L,
                sha256Seal = "deadbeef".repeat(8),
                signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
                pqcSeal = "a".repeat(128)
            )
        }

        val statement = PdfInvoiceExporter.buildEnterpriseBillingStatement(
            orders = sampleOrders,
            organizationName = "Nile Cloud Corp",
            operatorEmail = "ops@alphadatapulse.eg",
            vatPercent = 14.0,
            redactPii = true
        )

        assertEquals(18, statement.items.size)
        assertEquals(18, statement.pqcSealedCount)
        assertEquals(18000.0, statement.totalSubtotalUsd, 0.01)
        assertEquals(2520.0, statement.totalVatUsd, 0.01)
        assertEquals(20520.0, statement.grandTotalUsd, 0.01)
        assertTrue(statement.organizationName.contains("[PII Redacted]"))
        assertTrue(statement.operatorEmail.contains("[PII Redacted]"))
        assertEquals(64, statement.sha256LedgerDigest.length)
        assertEquals(128, statement.pqcPublicRoot.length)

        val pdfBytes = PdfInvoiceExporter.renderEnterpriseStatementPdf(statement)
        val pdfText = pdfBytes.toString(Charsets.US_ASCII)
        assertTrue(pdfText.startsWith("%PDF-1.4"))
        assertTrue(pdfText.contains("%%EOF"))
        assertTrue(pdfText.contains("/Count 2"))
        assertTrue(pdfText.contains(statement.statementNumber))
    }

    @Test
    fun `certificate and member kyc pdf generators mask pii and output valid pdfs`() {
        val snapshot = CryptoTimestampEngine.captureNow(1766757600000L)
        val cert = TimestampCertificateEntity(
            id = 5,
            certificateCode = "ADP-EG-55005",
            projectTitle = "Alpha Cloud Registry",
            ownerName = "AboYoussef",
            category = "Enterprise Portal",
            resourceUrl = BrandConstants.OFFICIAL_PORTAL_URL,
            notes = "Signed timestamp asset",
            cairoTime = "${snapshot.cairoDate} ${snapshot.cairoTime}",
            utcTime = snapshot.utcIso,
            epochMillis = snapshot.epochMillis,
            sha256Hash = "12ab34cd".repeat(8),
            brandSignature = BrandConstants.BRAND_SIGNATURE,
            platformName = BrandConstants.PLATFORM_NAME,
            signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
            pqcPublicKey = "c".repeat(128),
            pqcSignature = "d".repeat(2144)
        )
        val certPdf = PdfInvoiceExporter.renderCertificatePdf(cert, redactPii = true).toString(Charsets.US_ASCII)
        assertTrue(certPdf.startsWith("%PDF-1.4"))
        assertTrue(certPdf.contains("%%EOF"))
        assertTrue(certPdf.contains("ADP-EG-55005"))
        assertTrue(certPdf.contains("[PII Redacted]"))

        val member = MemberApplicationEntity(
            id = 8,
            applicationCode = "MEM-EG-88008",
            fullName = "Tarek El-Masry",
            nationalIdNumber = "29901011234567",
            email = "tarek@alphadatapulse.eg",
            phone = "+201011223344",
            organizationOrRole = "Infra Architect",
            requestedTier = "Enterprise Flagship",
            frontIdPhotoPath = "/tmp/front.jpg",
            frontIdPhotoSha256 = "f".repeat(64),
            backIdPhotoPath = "/tmp/back.jpg",
            backIdPhotoSha256 = "e".repeat(64),
            idMediaSha256 = "9".repeat(64),
            approvalStatus = MemberApprovalStatus.APPROVED.id,
            reviewerSignature = BrandConstants.BRAND_SIGNATURE,
            reviewedAtCairo = "${snapshot.cairoDate} ${snapshot.cairoTime}",
            cairoTime = "${snapshot.cairoDate} ${snapshot.cairoTime}",
            utcTime = snapshot.utcIso,
            epochMillis = snapshot.epochMillis,
            sha256Seal = "a".repeat(64),
            signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
            pqcPublicKey = "b".repeat(128),
            pqcSignature = "c".repeat(2144)
        )
        val memberPdf = PdfInvoiceExporter.renderMemberKycPdf(member).toString(Charsets.US_ASCII)
        assertTrue(memberPdf.startsWith("%PDF-1.4"))
        assertTrue(memberPdf.contains("%%EOF"))
        assertTrue(memberPdf.contains("299********567"))
        assertFalse(memberPdf.contains("29901011234567"))
    }

    @Test
    fun `biometric operator auth manager maps hardware status and sdk authenticators safely`() {
        assertEquals(BiometricAvailability.AVAILABLE, BiometricOperatorAuthManager.mapCanAuthenticateCode(BiometricManager.BIOMETRIC_SUCCESS))
        assertEquals(BiometricAvailability.NO_HARDWARE, BiometricOperatorAuthManager.mapCanAuthenticateCode(BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE))
        assertEquals(BiometricAvailability.HARDWARE_UNAVAILABLE, BiometricOperatorAuthManager.mapCanAuthenticateCode(BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE))
        assertEquals(BiometricAvailability.NOT_ENROLLED, BiometricOperatorAuthManager.mapCanAuthenticateCode(BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED))
        assertEquals(BiometricAvailability.UNAVAILABLE, BiometricOperatorAuthManager.mapCanAuthenticateCode(-99))

        val legacyAuth = BiometricOperatorAuthManager.supportedAuthenticators(sdkInt = 28)
        assertEquals(BiometricManager.Authenticators.BIOMETRIC_WEAK, legacyAuth)

        val modernAuth = BiometricOperatorAuthManager.supportedAuthenticators(sdkInt = 34)
        assertEquals(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            modernAuth
        )

        assertTrue(
            BiometricOperatorAuthManager.authenticationTypeLabel(
                BiometricPrompt.AUTHENTICATION_RESULT_TYPE_BIOMETRIC,
                AppLanguage.EN
            ).contains("Biometric")
        )
        assertTrue(
            BiometricOperatorAuthManager.authenticationTypeLabel(
                BiometricPrompt.AUTHENTICATION_RESULT_TYPE_DEVICE_CREDENTIAL,
                AppLanguage.AR
            ).contains("PIN")
        )
    }

    @Test
    fun `gemini copilot engine parses structured posture json and builds infra context safely`() {
        val telemetry = EdgeTelemetryService.initialTelemetry().mapIndexed { idx, item ->
            item.copy(currentLatencyMs = 15 + idx * 10, isOnline = true)
        }
        val failover = DnsFailoverSimulator.restoreAllRegions("2026-12-26 17:00:00")
        val contextSummary = SovereignGeminiCopilotEngine.buildLiveInfraContextSummary(
            telemetryList = telemetry,
            failoverState = failover,
            securityAudit = null,
            sslDnsReport = null,
            orderCount = 3,
            certificateCount = 5,
            memberCount = 2,
            language = AppLanguage.EN
        )
        assertTrue(contextSummary.contains("EG-CAI-01=15ms"))
        assertTrue(contextSummary.contains("Sealed Orders: 3"))
        assertTrue(contextSummary.contains("PQC Timestamp Certificates: 5"))

        // Verify transient vs non-transient failure classification
        assertTrue(
            SovereignGeminiCopilotEngine.isTransientServerMessage("Service unavailable 503 due to high demand")
        )
        assertTrue(
            SovereignGeminiCopilotEngine.isTransientServerMessage("429 Too Many Requests: quota reached")
        )
        assertFalse(
            SovereignGeminiCopilotEngine.isTransientServerMessage("HTTP 403 App Check token invalid")
        )
        assertFalse(
            SovereignGeminiCopilotEngine.isTransientServerMessage("HTTP 400 Invalid thinking level")
        )
    }

    @Test
    fun `pii redaction masks sensitive fields across html receipts order pdfs member kyc pdfs and diagnostics`() {
        val snapshot = CryptoTimestampEngine.captureNow(1766757600000L)
        val cert = TimestampCertificateEntity(
            id = 11,
            certificateCode = "ADP-EG-11011",
            projectTitle = "Confidential Audit Portal",
            ownerName = "Youssef El-Masry",
            category = "Enterprise Portal",
            resourceUrl = BrandConstants.OFFICIAL_PORTAL_URL,
            notes = "Signed asset",
            cairoTime = "${snapshot.cairoDate} ${snapshot.cairoTime}",
            utcTime = snapshot.utcIso,
            epochMillis = snapshot.epochMillis,
            sha256Hash = "abcd1234".repeat(8),
            brandSignature = BrandConstants.BRAND_SIGNATURE,
            platformName = BrandConstants.PLATFORM_NAME,
            signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
            pqcPublicKey = "a".repeat(128),
            pqcSignature = "b".repeat(2144)
        )
        val redactedCertHtml = ReceiptFormatter.buildCertificateHtmlReceipt(cert, redactPii = true)
        assertFalse(redactedCertHtml.contains("Youssef El-Masry"))
        assertTrue(redactedCertHtml.contains("[PII Redacted]"))

        val order = HostingOrderEntity(
            id = 12,
            orderRef = "ORD-EG-99012",
            planId = "ent-sovereign",
            planTitle = "Sovereign Cloud",
            segmentLabel = "Enterprise",
            clientName = "Nile FinTech Holding",
            domainOrProject = "secret-vault.nilefintech.eg",
            regionCode = "EG-CAI-01",
            billingCycle = "Annual",
            totalPriceUsd = 2990,
            cairoTime = "${snapshot.cairoDate} ${snapshot.cairoTime}",
            utcTime = snapshot.utcIso,
            epochMillis = snapshot.epochMillis,
            sha256Seal = "deadbeef".repeat(8),
            signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
            pqcSeal = "c".repeat(128)
        )
        val redactedOrderHtml = ReceiptFormatter.buildOrderHtmlReceipt(order, redactPii = true)
        assertFalse(redactedOrderHtml.contains("Nile FinTech Holding"))
        assertFalse(redactedOrderHtml.contains("secret-vault.nilefintech.eg"))
        assertTrue(redactedOrderHtml.contains("[PII Redacted]"))

        val orderPayload = PdfInvoiceExporter.buildOrderInvoicePayload(order, vatPercent = 14.0, redactPii = true)
        assertFalse(orderPayload.clientName.contains("Nile FinTech Holding"))
        assertFalse(orderPayload.specSummary.contains("secret-vault.nilefintech.eg"))
        assertTrue(orderPayload.specSummary.contains("[PII Redacted]"))

        val member = MemberApplicationEntity(
            id = 13,
            applicationCode = "MEM-EG-13013",
            fullName = "Mariam Hassan Ali",
            nationalIdNumber = "29705051234567",
            email = "mariam.hassan@alphadatapulse.eg",
            phone = "+201099887766",
            organizationOrRole = "Delta Bank Security",
            requestedTier = "Enterprise Flagship",
            frontIdPhotoPath = "/tmp/front.jpg",
            frontIdPhotoSha256 = "f".repeat(64),
            backIdPhotoPath = "/tmp/back.jpg",
            backIdPhotoSha256 = "e".repeat(64),
            idMediaSha256 = "9".repeat(64),
            approvalStatus = MemberApprovalStatus.APPROVED.id,
            reviewerSignature = BrandConstants.BRAND_SIGNATURE,
            reviewedAtCairo = "${snapshot.cairoDate} ${snapshot.cairoTime}",
            cairoTime = "${snapshot.cairoDate} ${snapshot.cairoTime}",
            utcTime = snapshot.utcIso,
            epochMillis = snapshot.epochMillis,
            sha256Seal = "a".repeat(64),
            signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
            pqcPublicKey = "b".repeat(128),
            pqcSignature = "c".repeat(2144)
        )
        val redactedMemberHtml = ReceiptFormatter.buildMemberMembershipHtmlReceipt(member, redactPii = true)
        assertFalse(redactedMemberHtml.contains("Mariam Hassan Ali"))
        assertFalse(redactedMemberHtml.contains("mariam.hassan@alphadatapulse.eg"))
        assertFalse(redactedMemberHtml.contains("+201099887766"))
        assertFalse(redactedMemberHtml.contains("Delta Bank Security"))
        assertFalse(redactedMemberHtml.contains("29705051234567"))
        assertTrue(redactedMemberHtml.contains("297********567"))

        val redactedMemberPdf = PdfInvoiceExporter.renderMemberKycPdf(member, redactPii = true).toString(Charsets.US_ASCII)
        assertTrue(redactedMemberPdf.startsWith("%PDF-1.4"))
        assertFalse(redactedMemberPdf.contains("Mariam Hassan Ali"))
        assertFalse(redactedMemberPdf.contains("Delta Bank Security"))
        assertTrue(redactedMemberPdf.contains("[PII Redacted]"))

        val fullShieldPrivacy = PrivacyShieldSettings(
            screenCaptureLock = true,
            zeroTrackerMode = true,
            strictHttpsOnly = true,
            redactPiiOnExport = true,
            biometricSessionLock = true
        )
        val telemetry = EdgeTelemetryService.initialTelemetry().map {
            it.copy(currentLatencyMs = 18, isOnline = true)
        }
        val diagReport = OperationsDiagnosticsEngine.runComprehensiveCheck(
            certificateCount = 2,
            orderCount = 1,
            telemetryList = telemetry,
            enterpriseConfig = com.example.data.local.EnterpriseApiConfig(webhookUrl = "https://api.alphadatapulse.eg/hook"),
            privacySettings = fullShieldPrivacy,
            isAuthenticated = true,
            authenticatedEmail = "secret.operator@alphadatapulse.eg",
            databaseIdConfigured = true,
            memberCount = 1,
            redactPii = true
        )
        val privacyCheck = diagReport.checks.first { it.id == "web_bridge_privacy" }
        assertEquals("5/5 Shields", privacyCheck.metric)
        val diagHtml = OperationsDiagnosticsEngine.buildMaintenanceReportHtml(diagReport, redactPii = true)
        assertFalse(diagHtml.contains("secret.operator@alphadatapulse.eg"))
        assertTrue(diagHtml.contains("[PII Redacted]"))
    }
}
