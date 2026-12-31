package com.example

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.VaultRepository
import com.example.data.local.AlphaVaultDatabase
import com.example.data.local.EnterpriseApiConfig
import com.example.data.local.EnterpriseSecurityStore
import com.example.data.local.KycMediaStorage
import com.example.data.local.MemberApplicationEntity
import com.example.data.local.MemberApprovalStatus
import com.example.domain.ActivityLogItem
import com.example.domain.AppLanguage
import com.example.domain.AudienceSegment
import com.example.domain.BrandConstants
import com.example.domain.CryptoTimestampEngine
import com.example.domain.DnsFailoverSimulator
import com.example.domain.DnsRecordType
import com.example.domain.DnsResolverCheck
import com.example.domain.DomainStatus
import com.example.domain.DomainWhoisService
import com.example.domain.EdgeTelemetryService
import com.example.domain.HostingCatalog
import com.example.domain.LatencySampleTick
import com.example.domain.PdfInvoiceExporter
import com.example.domain.PingLogEntry
import com.example.domain.PqcCryptoEngine
import com.example.domain.PrivacyShieldSettings
import com.example.domain.SigningAlgorithm
import com.example.domain.SimulatedRegionStatus
import com.example.domain.GeminiChatTurn
import com.example.domain.GeminiCopilotUiState
import com.example.domain.GeminiPostureBrief
import com.example.domain.SovereignGeminiCopilotEngine
import com.example.domain.SslDnsInspectionReport
import com.example.domain.TlsCertificateInspection
import com.example.domain.VipAccentTheme
import com.example.data.local.HostingOrderEntity
import com.example.ui.MainViewModel
import com.example.ui.components.AlphaPlatformTopBar
import com.example.ui.components.BiometricSessionGateOverlay
import com.example.ui.components.ClusterHealthMonitorWidget
import com.example.ui.components.DnsFailoverAndHeatmapWidget
import com.example.ui.components.EdgePingTerminalWidget
import com.example.ui.components.GeminiCopilotWidget
import com.example.ui.components.GlobalNodesMapWidget
import com.example.ui.components.MemberKycDashboardWidget
import com.example.ui.components.OperationsMaintenanceWidget
import com.example.ui.components.ScreenShowcaseGalleryWidget
import com.example.ui.components.SecurityPrivacyCenterWidget
import com.example.ui.components.SovereignSplashCrestOverlay
import com.example.ui.components.SslDnsInspectorWidget
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DocumentationVaultScreen
import com.example.ui.screens.HomeOverviewScreen
import com.example.ui.screens.HostingPlansScreen
import com.example.ui.screens.TelemetryScreen
import com.example.ui.theme.AlphaDataPulseTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
    }

    @Test
    fun `parse rdap json extracts registrar and dates`() {
        val sample = JSONObject(
            """
            {
              "events": [
                {"eventAction": "registration", "eventDate": "2020-01-15T00:00:00Z"},
                {"eventAction": "expiration", "eventDate": "2028-01-15T00:00:00Z"}
              ],
              "nameservers": [{"ldhName": "NS1.ALPHADATAPULSE.EG"}],
              "status": ["client transfer prohibited"],
              "entities": [
                {
                  "roles": ["registrar"],
                  "vcardArray": ["vcard", [["fn", {}, "text", "Alpha Registry Ltd"]]]
                }
              ]
            }
            """.trimIndent()
        )
        val parsed = DomainWhoisService.parseRdapJson("alphadatapulse.com", sample)
        assertEquals(DomainStatus.REGISTERED, parsed.status)
        assertEquals("Alpha Registry Ltd", parsed.registrar)
        assertEquals("2020-01-15", parsed.registeredAt)
        assertEquals("2028-01-15", parsed.expiresAt)
        assertEquals(listOf("ns1.alphadatapulse.eg"), parsed.nameservers)
    }

    @Test
    fun `pdf invoice exporter generates valid tax compliant pdf bytes including arabic inputs`() {
        val estimate = HostingCatalog.estimateCustomCluster(
            vCpu = 16,
            ramGb = 64,
            nvmeGb = 1000,
            ddosShield = true,
            antiTamperSeal = true
        )
        val payload = PdfInvoiceExporter.buildCalculatorInvoicePayload(
            estimate = estimate,
            clientName = "شركة ألفا داتا بالس مصر",
            vatPercent = 14.0,
            annualBilling = false,
            redactPii = false
        )
        assertEquals(estimate.monthlyUsd.toDouble(), payload.subtotalUsd, 0.01)
        assertEquals(payload.subtotalUsd * 1.14, payload.totalUsd, 0.01)

        val pdfBytes = PdfInvoiceExporter.renderTaxInvoicePdf(payload)
        assertTrue("PDF byte array should be non-empty", pdfBytes.size > 150)
        val pdfText = String(pdfBytes, Charsets.US_ASCII)
        assertTrue(pdfText.startsWith("%PDF-"))
        assertTrue(pdfText.contains("%%EOF"))

        val redactedPayload = PdfInvoiceExporter.buildCalculatorInvoicePayload(
            estimate = estimate,
            clientName = "AboYoussef",
            vatPercent = 14.0,
            annualBilling = true,
            redactPii = true
        )
        assertTrue(redactedPayload.clientName.contains("[PII Redacted]"))
    }

    @Test
    fun `2030 brand icon assets and fused wordmarks resolve in resources`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(BrandConstants.PLATFORM_NAME == "ALPHA DATAPULSE EGYPT HOSTING")
        assertTrue(BrandConstants.HOSTING_APP_NAME_AR == "استضافة دوبامين")
        assertTrue(BrandConstants.HOSTING_APP_NAME_EN == "Dopamine Hosting")
        assertTrue(context.resources.getResourceName(R.drawable.ic_sovereign_icon_src).contains("ic_sovereign_icon_src"))
        assertTrue(context.resources.getResourceName(R.drawable.img_brand_crest_2030).contains("img_brand_crest_2030"))
        assertTrue(context.resources.getResourceName(R.mipmap.ic_launcher).contains("ic_launcher"))
        assertTrue(context.resources.getResourceName(R.mipmap.ic_launcher_round).contains("ic_launcher_round"))
    }

    @Test
    fun `room v1 to v2 migration preserves existing rows and populates new pqc columns`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_vault.db"
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create legacy v1 schema manually and seed rows
        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `timestamp_certificates` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `certificateCode` TEXT NOT NULL,
                `projectTitle` TEXT NOT NULL,
                `ownerName` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `resourceUrl` TEXT NOT NULL,
                `notes` TEXT NOT NULL,
                `cairoTime` TEXT NOT NULL,
                `utcTime` TEXT NOT NULL,
                `epochMillis` INTEGER NOT NULL,
                `sha256Hash` TEXT NOT NULL,
                `brandSignature` TEXT NOT NULL,
                `platformName` TEXT NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `hosting_orders` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `orderRef` TEXT NOT NULL,
                `planId` TEXT NOT NULL,
                `planTitle` TEXT NOT NULL,
                `segmentLabel` TEXT NOT NULL,
                `clientName` TEXT NOT NULL,
                `domainOrProject` TEXT NOT NULL,
                `regionCode` TEXT NOT NULL,
                `billingCycle` TEXT NOT NULL,
                `totalPriceUsd` INTEGER NOT NULL,
                `cairoTime` TEXT NOT NULL,
                `utcTime` TEXT NOT NULL,
                `epochMillis` INTEGER NOT NULL,
                `sha256Seal` TEXT NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            INSERT INTO timestamp_certificates
            (certificateCode, projectTitle, ownerName, category, resourceUrl, notes, cairoTime, utcTime, epochMillis, sha256Hash, brandSignature, platformName)
            VALUES ('ADP-LEGACY-1', 'Legacy Project', 'AboYoussefJokerEgypt 7.7', 'Website', 'https://alphadatapulse.eg', 'Migrated', '2026-01-01 00:00:00', '2026-01-01T00:00:00Z', 1767225600000, 'abcd1234', 'AboYoussefJokerEgypt 7.7', 'ALPHA DATAPULSE EGYPT HOSTING')
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            INSERT INTO hosting_orders
            (orderRef, planId, planTitle, segmentLabel, clientName, domainOrProject, regionCode, billingCycle, totalPriceUsd, cairoTime, utcTime, epochMillis, sha256Seal)
            VALUES ('ORD-LEGACY-1', 'ent-sovereign', 'Sovereign', 'Enterprise', 'Legacy Client', 'legacy.eg', 'EG-CAI-01', 'Monthly', 299, '2026-01-01 00:00:00', '2026-01-01T00:00:00Z', 1767225600000, 'efgh5678')
            """.trimIndent()
        )
        sqlite.version = 1
        sqlite.close()

        val migratedDb = Room.databaseBuilder(context, AlphaVaultDatabase::class.java, dbName)
            .addMigrations(AlphaVaultDatabase.MIGRATION_1_2, AlphaVaultDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            val certs = migratedDb.vaultDao().observeCertificates().first()
            val orders = migratedDb.vaultDao().observeOrders().first()
            assertEquals(1, certs.size)
            assertEquals("ADP-LEGACY-1", certs.first().certificateCode)
            assertEquals("SHA-256", certs.first().signingAlgorithm)
            assertEquals("", certs.first().pqcPublicKey)

            assertEquals(1, orders.size)
            assertEquals("ORD-LEGACY-1", orders.first().orderRef)
            assertEquals("SHA-256", orders.first().signingAlgorithm)
            assertEquals("", orders.first().pqcSeal)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `vault repository seeds genesis creates pqc and sha256 seals and deletes cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AlphaVaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val repo = VaultRepository(db.vaultDao())
            repo.ensureGenesisCertificateSeeded()

            val initialCerts = repo.certificates.first()
            assertEquals(1, initialCerts.size)
            val genesis = initialCerts.first()
            assertEquals("ADP-EG-77001", genesis.certificateCode)
            assertEquals(SigningAlgorithm.HYBRID_PQC_WOTS.id, genesis.signingAlgorithm)
            assertTrue(
                CryptoTimestampEngine.verifyFullCertificateSeal(
                    projectTitle = genesis.projectTitle,
                    ownerName = genesis.ownerName,
                    category = genesis.category,
                    resourceUrl = genesis.resourceUrl,
                    notes = genesis.notes,
                    utcIso = genesis.utcTime,
                    epochMillis = genesis.epochMillis,
                    expectedHash = genesis.sha256Hash,
                    signingAlgorithm = genesis.signingAlgorithm,
                    pqcPublicKey = genesis.pqcPublicKey,
                    pqcSignature = genesis.pqcSignature
                )
            )

            val stdCert = repo.createCertificate(
                projectTitle = "Standard SHA Release",
                ownerName = BrandConstants.BRAND_SIGNATURE,
                category = "Software Build",
                resourceUrl = BrandConstants.OFFICIAL_PORTAL_URL,
                notes = "Standard mode",
                signingAlgorithm = SigningAlgorithm.SHA256_STANDARD
            )
            assertEquals(SigningAlgorithm.SHA256_STANDARD.id, stdCert.signingAlgorithm)
            assertEquals("", stdCert.pqcPublicKey)

            val pqcOrder = repo.createHostingOrder(
                planId = "ent-sovereign",
                planTitle = "Dopamine Sovereign Cloud",
                segmentLabel = "Enterprise",
                clientName = "Nile Bank Corp",
                domainOrProject = "bank.eg",
                regionCode = "EG-CAI-01",
                billingCycle = "Annual",
                totalPriceUsd = 2990,
                signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS
            )
            assertEquals(SigningAlgorithm.HYBRID_PQC_WOTS.id, pqcOrder.signingAlgorithm)
            assertTrue(pqcOrder.pqcSeal.length == 128)

            val allCerts = repo.certificates.first()
            val allOrders = repo.orders.first()
            assertEquals(2, allCerts.size)
            assertEquals(1, allOrders.size)

            repo.deleteCertificate(allCerts.first { it.certificateCode == stdCert.certificateCode }.id)
            repo.deleteOrder(allOrders.first().id)
            assertEquals(1, repo.certificates.first().size)
            assertEquals(0, repo.orders.first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `enterprise security store persists api secrets and privacy controls via fallback aes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = EnterpriseSecurityStore(context)
        val expected = EnterpriseApiConfig(
            apiToken = "adp_live_0123456789abcdef0123456789abcdef",
            webhookUrl = "https://hooks.alphadatapulse.eg/events",
            webhookSecret = "whsec_sovereign_77",
            notifyOnOrder = true,
            notifyOnCertificate = false,
            notifyOnWhois = true
        )
        store.saveConfig(expected)

        val reloadedStore = EnterpriseSecurityStore(context)
        val loaded = reloadedStore.loadConfig()
        assertEquals(expected.apiToken, loaded.apiToken)
        assertEquals(expected.webhookUrl, loaded.webhookUrl)
        assertEquals(expected.webhookSecret, loaded.webhookSecret)
        assertEquals(expected.notifyOnOrder, loaded.notifyOnOrder)
        assertEquals(expected.notifyOnCertificate, loaded.notifyOnCertificate)
        assertEquals(expected.notifyOnWhois, loaded.notifyOnWhois)

        val priv = PrivacyShieldSettings(
            screenCaptureLock = false,
            zeroTrackerMode = true,
            strictHttpsOnly = true,
            redactPiiOnExport = true
        )
        store.savePrivacySettings(priv)
        assertEquals(priv, reloadedStore.loadPrivacySettings())
    }

    @Test
    fun `main viewmodel updates language accent privacy and dns failover simulation state`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MainViewModel(app)

        assertEquals(AppLanguage.AR, vm.uiState.value.language)
        vm.toggleLanguage()
        assertEquals(AppLanguage.EN, vm.uiState.value.language)

        vm.selectVipAccent(VipAccentTheme.GOLD)
        assertEquals(VipAccentTheme.GOLD, vm.uiState.value.vipAccent)

        vm.toggleRegionFailover("EG-CAI-01")
        val cai = vm.uiState.value.dnsFailoverState.regions.first { it.code == "EG-CAI-01" }
        val fra = vm.uiState.value.dnsFailoverState.regions.first { it.code == "DE-FRA-01" }
        assertEquals(SimulatedRegionStatus.OFFLINE, cai.status)
        assertEquals(65, fra.allocatedTrafficPercent)

        vm.restoreAllFailoverRegions()
        assertTrue(vm.uiState.value.dnsFailoverState.regions.all { it.status == SimulatedRegionStatus.HEALTHY })

        val updatedPrivacy = PrivacyShieldSettings(
            screenCaptureLock = false,
            zeroTrackerMode = true,
            strictHttpsOnly = true,
            redactPiiOnExport = true
        )
        vm.updatePrivacySettings(updatedPrivacy)
        assertEquals(updatedPrivacy, vm.uiState.value.privacySettings)
    }

    @Test
    fun `ui cuj - dns failover and latency heatmap widget toggles outage and restores mesh`() {
        composeRule.setContent {
            var state by remember { mutableStateOf(DnsFailoverSimulator.restoreAllRegions("2026-12-19 12:00:00")) }
            AlphaDataPulseTheme(darkTheme = true, accentTheme = VipAccentTheme.CYAN) {
                Column(modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())) {
                    DnsFailoverAndHeatmapWidget(
                        language = AppLanguage.EN,
                        failoverState = state,
                        onToggleRegionOutage = { code ->
                            state = DnsFailoverSimulator.toggleRegionOutage(state, code, "2026-12-19 12:01:00")
                        },
                        onRestoreAllRegions = {
                            state = DnsFailoverSimulator.restoreAllRegions("2026-12-19 12:02:00")
                        }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dns_failover_heatmap_widget").assertIsDisplayed()
        composeRule.onNodeWithText("Simulation Mode").assertIsDisplayed()
        composeRule.onNodeWithTag("latency_heatmap_canvas").performScrollTo().assertIsDisplayed()

        // Trigger Cairo outage simulation -> reroutes to DE-FRA-01
        composeRule.onNodeWithTag("failover_toggle_EG-CAI-01").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Rerouted -> DE-FRA-01").performScrollTo().assertIsDisplayed()

        // Restore all edge regions
        composeRule.onNodeWithTag("restore_all_regions_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Rerouted -> DE-FRA-01").assertDoesNotExist()
    }

    @Test
    fun `ui cuj - splash skip and topbar language switch work cleanly`() {
        composeRule.setContent {
            var splashVisible by remember { mutableStateOf(true) }
            var lang by remember { mutableStateOf(AppLanguage.AR) }
            val liveTime = remember { CryptoTimestampEngine.captureNow(1766100000000L) }
            AlphaDataPulseTheme(darkTheme = true, accentTheme = VipAccentTheme.CYAN) {
                AlphaPlatformTopBar(
                    language = lang,
                    darkTheme = true,
                    liveTime = liveTime,
                    onToggleLanguage = {
                        lang = if (lang == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                    },
                    onToggleTheme = {}
                )
                SovereignSplashCrestOverlay(
                    visible = splashVisible,
                    language = lang,
                    liveTime = liveTime,
                    onDismiss = { splashVisible = false }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("splash_skip_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_language_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("topbar_brand_crest").assertIsDisplayed()
    }

    @Test
    fun `ui cuj - documentation vault allows switching between pqc hybrid and sha256 signing`() {
        var submittedAlgo: SigningAlgorithm? = null
        var submittedTitle: String? = null

        composeRule.setContent {
            val liveTime = remember { CryptoTimestampEngine.captureNow(1766100000000L) }
            AlphaDataPulseTheme(darkTheme = true, accentTheme = VipAccentTheme.CYAN) {
                DocumentationVaultScreen(
                    language = AppLanguage.EN,
                    liveTime = liveTime,
                    certificates = emptyList(),
                    enterpriseConfig = EnterpriseApiConfig(),
                    isTestingWebhook = false,
                    webhookTestResult = null,
                    onSaveEnterpriseConfig = {},
                    onTestWebhook = {},
                    onCreateCertificate = { title, _, _, _, _, algo ->
                        submittedTitle = title
                        submittedAlgo = algo
                    },
                    onDeleteCertificate = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vault_title_input").performScrollTo().performTextInput("Alpha Security Charter")
        composeRule.onNodeWithTag("signing_algo_hybrid_pqc_wots").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("signing_algo_sha256_standard").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("seal_certificate_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("Alpha Security Charter", submittedTitle)
        assertEquals(SigningAlgorithm.SHA256_STANDARD, submittedAlgo)
    }

    @Test
    fun `ui cuj - hosting plans order sheet toggles quantum resistant seal option`() {
        var capturedOrderAlgo: SigningAlgorithm? = null
        val flagshipPlan = HostingCatalog.plans.first()

        composeRule.setContent {
            var activePlan by remember { mutableStateOf<com.example.domain.HostingPlan?>(flagshipPlan) }
            val liveTime = remember { CryptoTimestampEngine.captureNow(1766100000000L) }
            AlphaDataPulseTheme(darkTheme = true, accentTheme = VipAccentTheme.CYAN) {
                HostingPlansScreen(
                    language = AppLanguage.EN,
                    liveTime = liveTime,
                    selectedSegment = AudienceSegment.ALL,
                    orders = emptyList(),
                    planForOrder = activePlan,
                    prefilledDomain = "vip.alphadatapulse.eg",
                    onSelectSegment = {},
                    onOpenOrderSheet = { activePlan = it },
                    onDismissOrderSheet = { activePlan = null },
                    onSubmitOrder = { _, _, _, _, _, algo ->
                        capturedOrderAlgo = algo
                        activePlan = null
                    },
                    onDeleteOrder = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        // Default switch is ON (HYBRID_PQC_WOTS), toggle it OFF -> SHA256_STANDARD
        composeRule.onNodeWithTag("order_pqc_switch").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("confirm_order_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertNotNull(capturedOrderAlgo)
        assertEquals(SigningAlgorithm.SHA256_STANDARD, capturedOrderAlgo)
    }

    @Test
    fun `ui cuj - 60s latency line chart and live ping terminal filter pass fail logs`() {
        val telemetry = EdgeTelemetryService.initialTelemetry().mapIndexed { idx, item ->
            item.copy(
                currentLatencyMs = 12 + idx * 14,
                isOnline = true,
                latencyHistoryMs = listOf(10 + idx * 14, 12 + idx * 14, 11 + idx * 14)
            )
        }
        val ticks = listOf(
            LatencySampleTick(1L, "12:00:00", mapOf("EG-CAI-01" to 10, "DE-FRA-01" to 35, "US-NYC-01" to 82, "JP-TYO-01" to 118)),
            LatencySampleTick(2L, "12:00:02", mapOf("EG-CAI-01" to 12, "DE-FRA-01" to 37, "US-NYC-01" to 84, "JP-TYO-01" to 120))
        )
        val logs = listOf(
            PingLogEntry(1L, "12:00:02", "2026-12-19T10:00:02Z", "EG-CAI-01", "1.1.1.1:443", 12, true, "TCP/443 ACK 12ms"),
            PingLogEntry(2L, "12:00:02", "2026-12-19T10:00:02Z", "JP-TYO-01", "208.67.222.222:443", null, false, "TIMEOUT >1400ms")
        )

        composeRule.setContent {
            var paused by remember { mutableStateOf(false) }
            AlphaDataPulseTheme(darkTheme = true, accentTheme = VipAccentTheme.CYAN) {
                Column(modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())) {
                    ClusterHealthMonitorWidget(
                        language = AppLanguage.EN,
                        telemetryList = telemetry,
                        onRefreshProbe = {},
                        latencyWindow60s = ticks
                    )
                    EdgePingTerminalWidget(
                        language = AppLanguage.EN,
                        logs = logs,
                        isPaused = paused,
                        onTogglePause = { paused = !paused },
                        onPingNow = {},
                        onClearLogs = {},
                        onShowMessage = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("latency_60s_line_chart").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("edge_ping_terminal_widget").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("terminal_filter_ok").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("terminal_filter_fail").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("terminal_pause_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `ui cuj - screen showcase gallery opens full screen dialog and operations runs diagnostics`() {
        val sampleActs = listOf(
            ActivityLogItem(
                id = "act_1",
                actionType = "WEB_SEAL",
                title = "Web Receipt Sealed",
                detail = "ADP-WEB-77001",
                surface = "WEB",
                status = "OK",
                cairoTime = "2026-12-19 12:00:00",
                utcTime = "2026-12-19T10:00:00Z"
            )
        )
        var diagTriggered = false
        composeRule.setContent {
            AlphaDataPulseTheme(darkTheme = true, accentTheme = VipAccentTheme.GOLD) {
                Column(modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())) {
                    ScreenShowcaseGalleryWidget(
                        language = AppLanguage.EN,
                        onShowMessage = {}
                    )
                    OperationsMaintenanceWidget(
                        language = AppLanguage.EN,
                        operatorName = "AboYoussef",
                        operatorEmail = "vip@alphadatapulse.eg",
                        operatorUid = "uid_77",
                        isCloudSyncing = false,
                        diagnosticReport = null,
                        activities = sampleActs,
                        onSyncToCloud = {},
                        onSignOut = {},
                        onRunMaintenanceCheck = { diagTriggered = true },
                        onCompactCache = {},
                        onShowMessage = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("screen_showcase_gallery").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("preview_app_screenshot").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("close_screenshot_dialog").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("run_maintenance_check_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(diagTriggered)
    }

    @Test
    fun `ui cuj - auth screen renders google sign in button and language switch`() {
        composeRule.setContent {
            var lang by remember { mutableStateOf(AppLanguage.AR) }
            val liveTime = remember { CryptoTimestampEngine.captureNow(1766100000000L) }
            AlphaDataPulseTheme(darkTheme = true, accentTheme = VipAccentTheme.CYAN) {
                AuthScreen(
                    language = lang,
                    liveTime = liveTime,
                    onToggleLanguage = {
                        lang = if (lang == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                    },
                    onAuthSuccess = {},
                    enableAutoSignInCheck = false
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_language_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sign in with Google").assertIsDisplayed()
    }

    @Test
    fun `ui cuj - telemetry screen renders ssl dns inspector and topbar shows operator badge`() {
        val sampleReport = SslDnsInspectionReport(
            host = "alphadatapulse.eg",
            recordType = DnsRecordType.MX,
            tls = TlsCertificateInspection(
                host = "alphadatapulse.eg",
                reachable = true,
                protocol = "TLSv1.3",
                cipherSuite = "TLS_AES_256_GCM_SHA384",
                subjectCn = "alphadatapulse.eg",
                issuerCn = "R11 Sovereign CA",
                validFromIso = "2026-01-01",
                validToIso = "2027-01-01",
                daysRemaining = 88L,
                sanDomains = listOf("alphadatapulse.eg"),
                sha256Fingerprint = "AA:BB:CC:DD:EE:FF:00:11",
                handshakeMs = 19L
            ),
            dnsChecks = listOf(
                DnsResolverCheck("Cloudflare", "1.1.1.1 DoH", true, 0, "NOERROR", listOf("10 mx.alphadatapulse.eg"), 300, 14L)
            ),
            consensusPercent = 100,
            inspectedAtCairo = "2026-12-26 16:00:00",
            inspectedAtUtc = "2026-12-26T14:00:00Z",
            reportSha256 = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        )
        var capturedType: DnsRecordType? = null
        var sealedClicked = false
        var badgeClicked = false

        composeRule.setContent {
            val liveTime = remember { CryptoTimestampEngine.captureNow(1766100000000L) }
            val telemetry = remember { EdgeTelemetryService.initialTelemetry() }
            AlphaDataPulseTheme(darkTheme = true, accentTheme = VipAccentTheme.CYAN) {
                Column {
                    AlphaPlatformTopBar(
                        language = AppLanguage.EN,
                        darkTheme = true,
                        liveTime = liveTime,
                        onToggleLanguage = {},
                        onToggleTheme = {},
                        operatorName = "AboYoussef Joker",
                        operatorEmail = "vip@alphadatapulse.eg",
                        isCloudConnected = true,
                        isCloudSyncing = false,
                        onOperatorBadgeClick = { badgeClicked = true }
                    )
                    TelemetryScreen(
                        language = AppLanguage.EN,
                        liveTime = liveTime,
                        telemetryList = telemetry,
                        latencyWindow60s = listOf(
                            LatencySampleTick(1L, "16:00:00", mapOf("EG-CAI-01" to 9, "DE-FRA-01" to 36))
                        ),
                        pingLogs = emptyList(),
                        isPingStreamPaused = false,
                        dnsFailoverState = DnsFailoverSimulator.restoreAllRegions("2026-12-26 16:00:00"),
                        isInspectingSslDns = false,
                        sslDnsReport = sampleReport,
                        onRefreshProbe = {},
                        onTogglePingStreamPause = {},
                        onClearPingLogs = {},
                        onToggleRegionFailover = {},
                        onRestoreAllFailoverRegions = {},
                        onInspectSslAndDns = { _, type -> capturedType = type },
                        onSealSslDnsReport = { sealedClicked = true },
                        onShowMessage = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("topbar_operator_badge").assertIsDisplayed().performClick()
        assertTrue(badgeClicked)

        composeRule.onNodeWithTag("telemetry_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("telemetry_lazy_column").performScrollToIndex(4)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ssl_dns_inspector_widget").assertIsDisplayed()
        composeRule.onNodeWithTag("dns_type_mx").performScrollTo().performClick()
        composeRule.onNodeWithTag("ssl_dns_inspect_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("ssl_certificate_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("seal_ssl_dns_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(DnsRecordType.MX, capturedType)
        assertTrue(sealedClicked)
    }

    @Test
    fun `room v2 to v3 migration creates member_applications and repository completes kyc approval lifecycle`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_v2_v3_vault.db"
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `timestamp_certificates` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `certificateCode` TEXT NOT NULL,
                `projectTitle` TEXT NOT NULL,
                `ownerName` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `resourceUrl` TEXT NOT NULL,
                `notes` TEXT NOT NULL,
                `cairoTime` TEXT NOT NULL,
                `utcTime` TEXT NOT NULL,
                `epochMillis` INTEGER NOT NULL,
                `sha256Hash` TEXT NOT NULL,
                `brandSignature` TEXT NOT NULL,
                `platformName` TEXT NOT NULL,
                `signingAlgorithm` TEXT NOT NULL DEFAULT 'SHA-256',
                `pqcPublicKey` TEXT NOT NULL DEFAULT '',
                `pqcSignature` TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `hosting_orders` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `orderRef` TEXT NOT NULL,
                `planId` TEXT NOT NULL,
                `planTitle` TEXT NOT NULL,
                `segmentLabel` TEXT NOT NULL,
                `clientName` TEXT NOT NULL,
                `domainOrProject` TEXT NOT NULL,
                `regionCode` TEXT NOT NULL,
                `billingCycle` TEXT NOT NULL,
                `totalPriceUsd` INTEGER NOT NULL,
                `cairoTime` TEXT NOT NULL,
                `utcTime` TEXT NOT NULL,
                `epochMillis` INTEGER NOT NULL,
                `sha256Seal` TEXT NOT NULL,
                `signingAlgorithm` TEXT NOT NULL DEFAULT 'SHA-256',
                `pqcSeal` TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            INSERT INTO timestamp_certificates
            (certificateCode, projectTitle, ownerName, category, resourceUrl, notes, cairoTime, utcTime, epochMillis, sha256Hash, brandSignature, platformName, signingAlgorithm, pqcPublicKey, pqcSignature)
            VALUES ('ADP-V2-1', 'V2 Asset', 'AboYoussefJokerEgypt 7.7', 'Website', 'https://alphadatapulse.eg', 'V2 row', '2026-12-01 00:00:00', '2026-12-01T00:00:00Z', 1764547200000, 'abcd1234', 'AboYoussefJokerEgypt 7.7', 'ALPHA DATAPULSE EGYPT HOSTING', 'SHA-256', '', '')
            """.trimIndent()
        )
        sqlite.version = 2
        sqlite.close()

        val db = Room.databaseBuilder(context, AlphaVaultDatabase::class.java, dbName)
            .addMigrations(AlphaVaultDatabase.MIGRATION_1_2, AlphaVaultDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            val repo = VaultRepository(db.vaultDao())
            assertEquals(1, repo.certificates.first().size)

            val frontSha = CryptoTimestampEngine.sha256Hex("sample-front".toByteArray())
            val backSha = CryptoTimestampEngine.sha256Hex("sample-back".toByteArray())
            val saved = repo.submitMemberApplication(
                fullName = "Tarek El-Masry",
                nationalIdNumber = "29701011234567",
                email = "tarek@alphadatapulse.eg",
                phone = "+201099887766",
                organizationOrRole = "FinTech Director",
                requestedTier = "Enterprise Flagship",
                notes = "Ready for review",
                frontIdPhotoPath = "",
                frontIdPhotoSha256 = frontSha,
                backIdPhotoPath = "",
                backIdPhotoSha256 = backSha,
                signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS
            )
            assertEquals(MemberApprovalStatus.PENDING.id, saved.approvalStatus)
            assertTrue(
                CryptoTimestampEngine.verifyFullMemberSeal(
                    applicationCode = saved.applicationCode,
                    fullName = saved.fullName,
                    nationalIdNumber = saved.nationalIdNumber,
                    email = saved.email,
                    phone = saved.phone,
                    organizationOrRole = saved.organizationOrRole,
                    requestedTier = saved.requestedTier,
                    idMediaSha256 = saved.idMediaSha256,
                    utcIso = saved.utcTime,
                    epochMillis = saved.epochMillis,
                    expectedSha256 = saved.sha256Seal,
                    signingAlgorithm = saved.signingAlgorithm,
                    pqcPublicKey = saved.pqcPublicKey,
                    pqcSignature = saved.pqcSignature
                )
            )

            val approved = repo.reviewMemberApplication(
                id = saved.id,
                newStatus = MemberApprovalStatus.APPROVED,
                reviewerSignature = BrandConstants.BRAND_SIGNATURE,
                reviewerNote = "National ID verified"
            )
            assertNotNull(approved)
            assertEquals(MemberApprovalStatus.APPROVED.id, approved?.approvalStatus)
            assertEquals(BrandConstants.BRAND_SIGNATURE, approved?.reviewerSignature)

            repo.deleteMemberApplication(saved.id)
            assertEquals(0, repo.memberApplications.first().size)
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `ui cuj - member kyc developer dashboard verifies toggles nid mask and approves in light mode`() {
        val now = CryptoTimestampEngine.captureNow(1766757600000L)
        val frontSha = CryptoTimestampEngine.sha256Hex("front".toByteArray())
        val backSha = CryptoTimestampEngine.sha256Hex("back".toByteArray())
        val mediaSha = KycMediaStorage.computeCombinedMediaSha256(frontSha, backSha)
        val payload = CryptoTimestampEngine.buildCanonicalMemberPayload(
            applicationCode = "MEM-EG-88001",
            fullName = "Nour El-Din",
            nationalIdNumber = "29604041234567",
            email = "nour@alphadatapulse.eg",
            phone = "+201122334455",
            organizationOrRole = "Security Engineer",
            requestedTier = "Enterprise Flagship",
            idMediaSha256 = mediaSha,
            utcIso = now.utcIso,
            epochMillis = now.epochMillis
        )
        val seal = PqcCryptoEngine.signPayloadHybrid(payload, BrandConstants.BRAND_SIGNATURE)
        val sampleMember = MemberApplicationEntity(
            id = 11,
            applicationCode = "MEM-EG-88001",
            fullName = "Nour El-Din",
            nationalIdNumber = "29604041234567",
            email = "nour@alphadatapulse.eg",
            phone = "+201122334455",
            organizationOrRole = "Security Engineer",
            requestedTier = "Enterprise Flagship",
            frontIdPhotoPath = "",
            frontIdPhotoSha256 = frontSha,
            backIdPhotoPath = "",
            backIdPhotoSha256 = backSha,
            idMediaSha256 = mediaSha,
            approvalStatus = MemberApprovalStatus.PENDING.id,
            cairoTime = "${now.cairoDate} ${now.cairoTime}",
            utcTime = now.utcIso,
            epochMillis = now.epochMillis,
            sha256Seal = seal.sha256Digest,
            signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
            pqcPublicKey = seal.pqcPublicKey,
            pqcSignature = seal.pqcSignature
        )

        var approvedId: Int? = null
        var verifiedBanner: String? = null

        composeRule.setContent {
            var apps by remember { mutableStateOf(listOf(sampleMember)) }
            AlphaDataPulseTheme(darkTheme = false, accentTheme = VipAccentTheme.GOLD) {
                Column(modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())) {
                    MemberKycDashboardWidget(
                        language = AppLanguage.EN,
                        liveTime = now,
                        applications = apps,
                        onSubmitApplication = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
                        onReviewApplication = { id, status, sig, note ->
                            approvedId = id
                            apps = apps.map {
                                if (it.id == id) it.copy(
                                    approvalStatus = status.id,
                                    reviewerSignature = sig,
                                    reviewerNote = note,
                                    reviewedAtCairo = now.cairoTime
                                ) else it
                            }
                        },
                        onDeleteApplication = { id -> apps = apps.filterNot { it.id == id } },
                        onDownloadReceipt = {},
                        onShowMessage = { verifiedBanner = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Submit validation fails cleanly when fields/photos are empty
        composeRule.onNodeWithTag("submit_member_kyc_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("kyc_validation_error").performScrollTo().assertIsDisplayed()

        // Masked National ID revealed on toggle click
        composeRule.onNodeWithTag("member_kyc_card_11").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("296********567").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_nid_mask_11").performScrollTo().performClick()
        composeRule.onNodeWithText("29604041234567").performScrollTo().assertIsDisplayed()

        // Integrity verify & Approve
        composeRule.onNodeWithTag("verify_member_kyc_11").performScrollTo().performClick()
        assertTrue(verifiedBanner?.contains("Verified MEM-EG-88001") == true)

        composeRule.onNodeWithTag("kyc_reviewer_note_11").performScrollTo().performTextInput("ID cleared")
        composeRule.onNodeWithTag("approve_member_11").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(11, approvedId)

        // Filter approved chip shows card cleanly
        composeRule.onNodeWithTag("kyc_filter_approved").performScrollTo().performClick()
        composeRule.onNodeWithTag("member_kyc_card_11").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `ui cuj - home overview bilingual services catalog routes directly to member kyc`() {
        var openedKyc = false
        val now = CryptoTimestampEngine.captureNow(1766757600000L)

        composeRule.setContent {
            AlphaDataPulseTheme(darkTheme = false, accentTheme = VipAccentTheme.CYAN) {
                HomeOverviewScreen(
                    language = AppLanguage.AR,
                    vipAccent = VipAccentTheme.CYAN,
                    liveTime = now,
                    certificateCount = 1,
                    orderCount = 0,
                    telemetryList = EdgeTelemetryService.initialTelemetry(),
                    isWhoisLoading = false,
                    whoisRecord = null,
                    onSelectVipAccent = {},
                    onLookupDomain = { _, _ -> },
                    onReserveDomain = {},
                    onSealWhoisProof = {},
                    onSelectSegmentAndOpenPlans = {},
                    onSelectLuxuryWebPlan = {},
                    onOpenTelemetry = {},
                    onOpenVault = {},
                    onOpenWebPortal = {},
                    onOpenMemberKyc = { openedKyc = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("service_card_srv_member_kyc"))
        composeRule.onNodeWithTag("service_card_srv_member_kyc").assertIsDisplayed()
        composeRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("home_open_member_kyc_button"))
        composeRule.onNodeWithTag("home_open_member_kyc_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(openedKyc)
    }

    @Test
    fun `enterprise security store and viewModel persist biometric session lock and activity logs`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val store = EnterpriseSecurityStore(context)
        store.savePrivacySettings(PrivacyShieldSettings(biometricSessionLock = true))
        assertTrue(store.loadPrivacySettings().biometricSessionLock)

        val vm = MainViewModel(context)

        assertTrue(vm.uiState.value.isOperatorSessionLocked)
        vm.unlockOperatorSession("Biometric Hardware")
        assertFalse(vm.uiState.value.isOperatorSessionLocked)
        assertEquals("Biometric Hardware", vm.uiState.value.biometricAuthMethodLabel)
        assertNotNull(vm.uiState.value.biometricLastVerifiedCairo)
        assertTrue(vm.uiState.value.activityFeed.any { it.actionType == "BIOMETRIC_AUTH" })

        vm.lockOperatorSession()
        assertTrue(vm.uiState.value.isOperatorSessionLocked)
        assertTrue(vm.uiState.value.activityFeed.any { it.actionType == "BIOMETRIC_LOCK" })

        store.savePrivacySettings(PrivacyShieldSettings(biometricSessionLock = false))
    }

    @Test
    fun `ui cuj - global nodes map renders pulsing canvas hover callout and switches datacenter chips`() {
        val telemetry = EdgeTelemetryService.initialTelemetry().mapIndexed { idx, item ->
            item.copy(
                currentLatencyMs = 12 + idx * 14,
                isOnline = true,
                latencyHistoryMs = listOf(12 + idx * 14)
            )
        }

        composeRule.setContent {
            AlphaDataPulseTheme(darkTheme = true, accentTheme = VipAccentTheme.GOLD) {
                Column(modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())) {
                    GlobalNodesMapWidget(
                        language = AppLanguage.EN,
                        telemetryList = telemetry
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("global_map_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("map_hover_callout").assertIsDisplayed()

        composeRule.onNodeWithTag("map_city_DE-FRA-01").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("DE-FRA-01 • 26ms").assertIsDisplayed()

        composeRule.onNodeWithTag("map_city_US-NYC-01").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("US-NYC-01 • 40ms").assertIsDisplayed()

        composeRule.onNodeWithTag("map_city_JP-TYO-01").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("JP-TYO-01 • 54ms").assertIsDisplayed()
    }

    @Test
    fun `ui cuj - hosting plans displays enterprise billing ledger pdf card and per-order pdf export`() {
        val now = CryptoTimestampEngine.captureNow(1766757600000L)
        val sampleOrder = HostingOrderEntity(
            id = 1,
            orderRef = "ORD-77099",
            planId = "ent-sovereign",
            planTitle = "Sovereign Cloud",
            segmentLabel = "Enterprise",
            clientName = "Nile FinTech Ltd",
            domainOrProject = "nilefintech.eg",
            regionCode = "EG-CAI-01",
            billingCycle = "Annual",
            totalPriceUsd = 2990,
            cairoTime = "${now.cairoDate} ${now.cairoTime}",
            utcTime = now.utcIso,
            epochMillis = now.epochMillis,
            sha256Seal = "abcd1234".repeat(8),
            signingAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS.id,
            pqcSeal = "f".repeat(128)
        )

        composeRule.setContent {
            AlphaDataPulseTheme(darkTheme = false, accentTheme = VipAccentTheme.GOLD) {
                HostingPlansScreen(
                    language = AppLanguage.EN,
                    liveTime = now,
                    selectedSegment = AudienceSegment.ALL,
                    orders = listOf(sampleOrder),
                    planForOrder = null,
                    onSelectSegment = {},
                    onOpenOrderSheet = {},
                    onDismissOrderSheet = {},
                    onSubmitOrder = { _, _, _, _, _, _ -> },
                    onDeleteOrder = {},
                    operatorName = "AboYoussef",
                    operatorEmail = "ops@alphadatapulse.eg"
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hosting_plans_lazy_column")
            .performScrollToNode(hasTestTag("enterprise_billing_ledger_card"))
        composeRule.onNodeWithTag("enterprise_billing_ledger_card").assertIsDisplayed()
        composeRule.onNodeWithTag("export_enterprise_statement_pdf").assertIsDisplayed()

        composeRule.onNodeWithTag("hosting_plans_lazy_column")
            .performScrollToNode(hasTestTag("order_pdf_1"))
        composeRule.onNodeWithTag("order_pdf_1").assertIsDisplayed()
    }

    @Test
    fun `ui cuj - biometric session gate overlay and security privacy center biometric controls`() {
        val now = CryptoTimestampEngine.captureNow(1766757600000L)
        var signedOutClicked = false
        var lockRequested = false
        var latestPrivacy = PrivacyShieldSettings()

        composeRule.setContent {
            AlphaDataPulseTheme(darkTheme = true, accentTheme = VipAccentTheme.CYAN) {
                Column(modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())) {
                    SecurityPrivacyCenterWidget(
                        language = AppLanguage.EN,
                        privacySettings = latestPrivacy,
                        isAuditing = false,
                        auditReport = null,
                        onUpdatePrivacySettings = { latestPrivacy = it },
                        onRunSecurityAudit = {},
                        onShowMessage = {},
                        onLockSession = { lockRequested = true },
                        onBiometricVerified = {}
                    )
                    BiometricSessionGateOverlay(
                        language = AppLanguage.EN,
                        liveTime = now,
                        operatorName = "Sovereign Operator",
                        operatorEmail = "ops@alphadatapulse.eg",
                        onUnlockSuccess = {},
                        onSignOut = { signedOutClicked = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("priv_switch_biometric_lock").performScrollTo().performClick()
        assertTrue(latestPrivacy.biometricSessionLock)
        composeRule.onNodeWithTag("verify_biometric_now_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("lock_session_now_button").performScrollTo().performClick()
        assertTrue(lockRequested)

        composeRule.onNodeWithTag("biometric_session_gate").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("biometric_unlock_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("biometric_sign_out_button").performScrollTo().performClick()
        assertTrue(signedOutClicked)
    }

    @Test
    fun `ui cuj - gemini copilot widget submits prompts renders structured posture card and surfaces errors`() {
        var submittedPrompt = ""
        var structuredRequested = false
        var cleared = false
        var state by mutableStateOf<GeminiCopilotUiState>(
            GeminiCopilotUiState.Streaming("Inspecting EG-CAI-01 latency...", "gemini-4-hydrogen")
        )
        val sampleBrief = GeminiPostureBrief(
            executiveVerdict = "All 4 Anycast regions healthy with PQC enabled.",
            riskLevel = "LOW",
            readinessScore = 95,
            activeNodeSummary = "Cairo 12ms | Frankfurt 28ms",
            priorityActions = listOf("Keep App Check enforced", "Rotate webhook token"),
            modelUsed = "gemini-4-hydrogen",
            generatedAtCairo = "2026-12-26 17:15:00"
        )
        val sampleTurns = listOf(
            GeminiChatTurn(1L, true, "Check Anycast health", "operator", "17:14:00"),
            GeminiChatTurn(2L, false, "Cairo EG-CAI-01 routing is nominal.", "gemini-4-hydrogen", "17:14:02")
        )

        composeRule.setContent {
            AlphaDataPulseTheme(darkTheme = true, accentTheme = VipAccentTheme.GOLD) {
                Column(modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())) {
                    GeminiCopilotWidget(
                        language = AppLanguage.EN,
                        copilotState = state,
                        chatTurns = sampleTurns,
                        latestPostureBrief = sampleBrief,
                        onAskGemini = { submittedPrompt = it },
                        onGenerateStructuredPosture = { structuredRequested = true },
                        onClearChat = { cleared = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("gemini_copilot_card").assertIsDisplayed()
        composeRule.onNodeWithTag("gemini_posture_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("READINESS 95/100 • LOW").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("gemini_turn_2").performScrollTo().assertIsDisplayed()

        // Switch state to Idle to test interactive controls
        state = GeminiCopilotUiState.Idle
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("gemini_quick_anycast").performScrollTo().performClick()
        assertTrue(submittedPrompt.contains("Anycast"))

        composeRule.onNodeWithTag("gemini_prompt_input").performScrollTo().performTextInput("Audit Tokyo node")
        composeRule.onNodeWithTag("gemini_send_button").performScrollTo().performClick()
        assertEquals("Audit Tokyo node", submittedPrompt)

        composeRule.onNodeWithTag("gemini_structured_audit_button").performScrollTo().performClick()
        assertTrue(structuredRequested)

        composeRule.onNodeWithTag("gemini_clear_button").performScrollTo().performClick()
        assertTrue(cleared)

        // Verify structured JSON parser under Android org.json runtime
        val rawJson = """
            {
              "executiveVerdict": "Cairo and Frankfurt Anycast routing nominal with hybrid PQC active.",
              "riskLevel": "LOW",
              "readinessScore": 96,
              "activeNodeSummary": "4/4 Anycast edge PoPs online",
              "priorityActions": [
                "Maintain HSTS preload max-age >= 63072000",
                "Rotate webhook secret quarterly"
              ]
            }
        """.trimIndent()
        val parsedBrief = SovereignGeminiCopilotEngine.parsePostureBriefJson(
            rawJson = rawJson,
            modelUsed = "gemini-4-hydrogen",
            cairoTime = "2026-12-26 17:05:00"
        )
        assertEquals("LOW", parsedBrief.riskLevel)
        assertEquals(96, parsedBrief.readinessScore)
        assertEquals(2, parsedBrief.priorityActions.size)

        // Transparent error state check
        state = GeminiCopilotUiState.Error("App Check attestation missing")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gemini_error_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("App Check attestation missing").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `portal html asset enforces zero tracker hardening and viewModel blocks insecure http webhooks`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val html = context.assets.open("portal/index.html").bufferedReader().use { it.readText() }
        assertTrue(html.contains("setZeroTrackerState"))
        assertTrue(html.contains("Strict-Transport-Security"))
        assertTrue(html.contains("Content-Security-Policy"))
        assertTrue(html.contains("function escapeHtml"))
        assertFalse(html.contains("AIzaSy"))

        val vm = MainViewModel(context)
        vm.updatePrivacySettings(PrivacyShieldSettings(strictHttpsOnly = true))
        vm.saveEnterpriseConfig(
            EnterpriseApiConfig(
                apiToken = "adp_live_token_123",
                webhookUrl = "http://insecure.example.com/hook",
                webhookSecret = "whsec_123"
            )
        )
        assertEquals("", vm.uiState.value.enterpriseConfig.webhookUrl)
        assertTrue(vm.uiState.value.verificationBanner?.contains("https://") == true)

        vm.saveEnterpriseConfig(
            EnterpriseApiConfig(
                apiToken = "adp_live_token_123",
                webhookUrl = "https://secure.alphadatapulse.eg/hook",
                webhookSecret = "whsec_123"
            )
        )
        assertEquals("https://secure.alphadatapulse.eg/hook", vm.uiState.value.enterpriseConfig.webhookUrl)
    }

    @Test
    fun `ui cuj - operations maintenance widget redacts operator email when pii redaction enabled`() {
        composeRule.setContent {
            AlphaDataPulseTheme(darkTheme = false, accentTheme = VipAccentTheme.EMERALD) {
                Column(modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())) {
                    OperationsMaintenanceWidget(
                        language = AppLanguage.EN,
                        operatorName = "Youssef Admin",
                        operatorEmail = "private.admin@alphadatapulse.eg",
                        operatorUid = "uid_alpha_77",
                        isCloudSyncing = false,
                        diagnosticReport = null,
                        activities = emptyList(),
                        onSyncToCloud = {},
                        onSignOut = {},
                        onRunMaintenanceCheck = {},
                        onCompactCache = {},
                        onShowMessage = {},
                        redactPiiOnExport = true
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("operator_session_card").assertIsDisplayed()
        composeRule.onNodeWithText("p***g [PII Redacted]").assertIsDisplayed()
    }

    @Test
    fun `ui cuj - auth screen renders google sign-in and toggles ar en cleanly`() {
        val now = CryptoTimestampEngine.captureNow(1766757600000L)
        var currentLang by mutableStateOf(AppLanguage.AR)

        composeRule.setContent {
            AlphaDataPulseTheme(darkTheme = true, accentTheme = VipAccentTheme.CYAN) {
                AuthScreen(
                    language = currentLang,
                    liveTime = now,
                    onToggleLanguage = {
                        currentLang = if (currentLang == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                    },
                    onAuthSuccess = {},
                    enableAutoSignInCheck = false
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_language_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(AppLanguage.EN, currentLang)
    }
}
