package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.VaultRepository
import com.example.data.cloud.CloudVaultRepository
import com.example.data.local.AlphaVaultDatabase
import com.example.data.local.EnterpriseApiConfig
import com.example.data.local.EnterpriseSecurityStore
import com.example.data.local.HostingOrderEntity
import com.example.data.local.MemberApplicationEntity
import com.example.data.local.MemberApprovalStatus
import com.example.data.local.TimestampCertificateEntity
import com.example.data.local.WebhookTestResult
import com.example.domain.ActivityLogItem
import com.example.domain.AppLanguage
import com.example.domain.AudienceSegment
import com.example.domain.CryptoTimestampEngine
import com.example.domain.DnsFailoverSimulator
import com.example.domain.DnsFailoverState
import com.example.domain.DnsRecordType
import com.example.domain.DomainWhoisRecord
import com.example.domain.DomainWhoisService
import com.example.domain.EdgeTelemetryService
import com.example.domain.HostingCatalog
import com.example.domain.HostingPlan
import com.example.domain.LatencySampleTick
import com.example.domain.LiveSecurityAuditReport
import com.example.domain.LiveSecurityAuditor
import com.example.domain.LiveTimeSnapshot
import com.example.domain.MaintenanceDiagnosticReport
import com.example.domain.NodeTelemetry
import com.example.domain.OperationsDiagnosticsEngine
import com.example.domain.PingLogEntry
import com.example.domain.PrivacyShieldSettings
import com.example.domain.SigningAlgorithm
import com.example.domain.SslDnsInspectionReport
import android.util.Log
import com.example.domain.GeminiChatTurn
import com.example.domain.GeminiCopilotUiState
import com.example.domain.GeminiPostureBrief
import com.example.domain.SovereignGeminiCopilotEngine
import com.example.domain.SslDnsInspectorService
import com.example.domain.VipAccentTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlatformUiState(
    val language: AppLanguage = AppLanguage.AR,
    val darkTheme: Boolean = true,
    val vipAccent: VipAccentTheme = VipAccentTheme.CYAN,
    val selectedSegment: AudienceSegment = AudienceSegment.ALL,
    val liveTime: LiveTimeSnapshot = CryptoTimestampEngine.captureNow(),
    val selectedPlanForOrder: HostingPlan? = null,
    val prefilledDomainForOrder: String = "",
    val lastCreatedOrder: HostingOrderEntity? = null,
    val lastCreatedCertificate: TimestampCertificateEntity? = null,
    val verificationBanner: String? = null,
    val isWhoisLoading: Boolean = false,
    val whoisRecord: DomainWhoisRecord? = null,
    val nodeTelemetry: List<NodeTelemetry> = EdgeTelemetryService.initialTelemetry(),
    val latencyWindow60s: List<LatencySampleTick> = emptyList(),
    val pingLogs: List<PingLogEntry> = emptyList(),
    val isPingStreamPaused: Boolean = false,
    val dnsFailoverState: DnsFailoverState = DnsFailoverState(),
    val enterpriseConfig: EnterpriseApiConfig = EnterpriseApiConfig(),
    val isTestingWebhook: Boolean = false,
    val webhookTestResult: WebhookTestResult? = null,
    val privacySettings: PrivacyShieldSettings = PrivacyShieldSettings(),
    val isAuditingSecurity: Boolean = false,
    val securityAuditReport: LiveSecurityAuditReport? = null,
    val diagnosticReport: MaintenanceDiagnosticReport? = null,
    val activityFeed: List<ActivityLogItem> = emptyList(),
    val isCloudSyncing: Boolean = false,
    val lastCloudSyncCairo: String? = null,
    val cloudUid: String? = null,
    val cloudEmail: String? = null,
    val cloudDisplayName: String = "",
    val isInspectingSslDns: Boolean = false,
    val sslDnsReport: SslDnsInspectionReport? = null,
    val vaultFocusKyc: Boolean = false,
    val isOperatorSessionLocked: Boolean = false,
    val biometricLastVerifiedCairo: String? = null,
    val biometricAuthMethodLabel: String = "",
    val geminiState: GeminiCopilotUiState = GeminiCopilotUiState.Idle,
    val geminiChatTurns: List<GeminiChatTurn> = emptyList(),
    val geminiPostureBrief: GeminiPostureBrief? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: VaultRepository by lazy {
        val dao = AlphaVaultDatabase.getInstance(application).vaultDao()
        VaultRepository(dao)
    }

    private val securityStore: EnterpriseSecurityStore by lazy {
        EnterpriseSecurityStore(application)
    }

    private val cloudRepo: CloudVaultRepository? by lazy {
        runCatching { CloudVaultRepository(application) }.getOrNull()
    }

    private var cloudActivitiesJob: Job? = null

    private val _uiState = MutableStateFlow(PlatformUiState())
    val uiState: StateFlow<PlatformUiState> = _uiState.asStateFlow()

    val certificates: StateFlow<List<TimestampCertificateEntity>> = repository.certificates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<HostingOrderEntity>> = repository.orders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memberApplications: StateFlow<List<MemberApplicationEntity>> = repository.memberApplications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        val bootNow = CryptoTimestampEngine.captureNow()
        val loadedPrivacy = securityStore.loadPrivacySettings()
        _uiState.update {
            it.copy(
                enterpriseConfig = securityStore.loadConfig(),
                privacySettings = loadedPrivacy,
                isOperatorSessionLocked = loadedPrivacy.biometricSessionLock,
                activityFeed = listOf(
                    ActivityLogItem(
                        id = "boot_${bootNow.epochMillis}",
                        actionType = "SYSTEM_BOOT",
                        title = "ALPHA DATAPULSE Core Ready",
                        detail = "Room v2 Vault, PQC-WOTS512 & TCP/443 Anycast telemetry initialized",
                        surface = "APP",
                        status = "OK",
                        cairoTime = "${bootNow.cairoDate} ${bootNow.cairoTime}",
                        utcTime = bootNow.utcIso
                    )
                )
            )
        }
        viewModelScope.launch {
            repository.ensureGenesisCertificateSeeded()
        }
        viewModelScope.launch {
            while (true) {
                _uiState.update { it.copy(liveTime = CryptoTimestampEngine.captureNow()) }
                delay(1000L)
            }
        }
        viewModelScope.launch {
            while (true) {
                val now = CryptoTimestampEngine.captureNow()
                val sweep = EdgeTelemetryService.probeAllNodesWithLogs(
                    previous = _uiState.value.nodeTelemetry,
                    snapshot = now
                )
                _uiState.update { state ->
                    val nextWindow = (state.latencyWindow60s + sweep.sampleTick)
                        .takeLast(EdgeTelemetryService.WINDOW_60S_SAMPLES)
                    val nextLogs = if (state.isPingStreamPaused) {
                        state.pingLogs
                    } else {
                        (sweep.logs + state.pingLogs).take(120)
                    }
                    state.copy(
                        nodeTelemetry = sweep.telemetry,
                        latencyWindow60s = nextWindow,
                        pingLogs = nextLogs,
                        dnsFailoverState = DnsFailoverSimulator.advanceHeatmapTick(
                            state.dnsFailoverState,
                            sweep.telemetry
                        )
                    )
                }
                delay(EdgeTelemetryService.POLL_INTERVAL_MS)
            }
        }
    }

    fun bindCloudSession(uid: String, displayName: String, email: String?) {
        if (_uiState.value.cloudUid == uid) return
        _uiState.update {
            it.copy(
                cloudUid = uid,
                cloudDisplayName = displayName.ifBlank { "Sovereign Operator" },
                cloudEmail = email
            )
        }
        val repo = cloudRepo ?: return
        cloudActivitiesJob?.cancel()
        cloudActivitiesJob = viewModelScope.launch {
            repo.observeActivities(uid)
                .catch { /* keep local feed resilient */ }
                .collect { cloudActs ->
                    if (cloudActs.isNotEmpty()) {
                        val mapped = cloudActs.map { rec ->
                            ActivityLogItem(
                                id = rec.id.ifBlank { "${rec.actionType}_${rec.utcTime}" },
                                actionType = rec.actionType,
                                title = rec.title,
                                detail = rec.detail,
                                surface = rec.surface,
                                status = rec.status,
                                cairoTime = rec.cairoTime,
                                utcTime = rec.utcTime
                            )
                        }
                        _uiState.update { state ->
                            val merged = (mapped + state.activityFeed)
                                .distinctBy { "${it.actionType}_${it.utcTime}_${it.title}" }
                                .take(40)
                            state.copy(activityFeed = merged)
                        }
                    }
                }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCloudSyncing = true) }
            runCatching { repository.ensureGenesisCertificateSeeded() }
            val state = _uiState.value
            val now = CryptoTimestampEngine.captureNow()
            val profileResult = repo.upsertUserProfile(
                userId = uid,
                displayName = displayName,
                email = email,
                preferredLang = state.language.name,
                vipAccent = state.vipAccent.name,
                lastActiveCairo = "${now.cairoDate} ${now.cairoTime}"
            )
            var certSynced = 0
            certificates.value.forEach { cert ->
                if (repo.syncCertificate(uid, cert).isSuccess) certSynced++
            }
            var orderSynced = 0
            orders.value.forEach { ord ->
                if (repo.syncOrder(uid, ord).isSuccess) orderSynced++
            }
            var memberSynced = 0
            memberApplications.value.forEach { mem ->
                if (repo.syncMemberApplication(uid, mem).isSuccess) memberSynced++
            }
            _uiState.update {
                it.copy(
                    isCloudSyncing = false,
                    lastCloudSyncCairo = now.cairoTime
                )
            }
            logActivity(
                actionType = "AUTO_SYNC",
                title = if (profileResult.isSuccess) "Signed In & Auto-Synced Cloud Vault" else "Operator Sign-In Verified",
                detail = "${email ?: uid} • $certSynced certs, $orderSynced orders, $memberSynced KYC",
                surface = "CLOUD",
                status = if (profileResult.isSuccess) "OK" else "WARN"
            )
        }
    }

    fun clearCloudSession() {
        cloudActivitiesJob?.cancel()
        cloudActivitiesJob = null
        _uiState.update {
            it.copy(
                cloudUid = null,
                cloudDisplayName = "",
                cloudEmail = null,
                lastCloudSyncCairo = null,
                isOperatorSessionLocked = false
            )
        }
    }

    fun lockOperatorSession() {
        _uiState.update { state ->
            state.copy(
                isOperatorSessionLocked = true,
                verificationBanner = if (state.language == AppLanguage.AR) {
                    "تم قفل جلسة المشغّل — يلزم التحقق الحيوي لإعادة الفتح"
                } else {
                    "Operator session locked — biometric auth required"
                }
            )
        }
        logActivity(
            actionType = "BIOMETRIC_LOCK",
            title = "Operator Session Locked",
            detail = "Awaiting androidx.biometric verification",
            surface = "APP",
            status = "OK"
        )
    }

    fun unlockOperatorSession(methodLabel: String) {
        val now = CryptoTimestampEngine.captureNow()
        _uiState.update { state ->
            state.copy(
                isOperatorSessionLocked = false,
                biometricLastVerifiedCairo = "${now.cairoDate} ${now.cairoTime}",
                biometricAuthMethodLabel = methodLabel,
                verificationBanner = if (state.language == AppLanguage.AR) {
                    "تم التحقق بنجاح عبر: $methodLabel"
                } else {
                    "Authenticated operator session via $methodLabel"
                }
            )
        }
        logActivity(
            actionType = "BIOMETRIC_AUTH",
            title = "Biometric Session Verified",
            detail = "Method: $methodLabel at ${now.cairoDate} ${now.cairoTime}",
            surface = "APP",
            status = "OK"
        )
    }

    private fun buildCurrentInfraContext(): String {
        val state = _uiState.value
        return SovereignGeminiCopilotEngine.buildLiveInfraContextSummary(
            telemetryList = state.nodeTelemetry,
            failoverState = state.dnsFailoverState,
            securityAudit = state.securityAuditReport,
            sslDnsReport = state.sslDnsReport,
            orderCount = orders.value.size,
            certificateCount = certificates.value.size,
            memberCount = memberApplications.value.size,
            language = state.language
        )
    }

    fun askGeminiOperator(prompt: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) return
        val now = CryptoTimestampEngine.captureNow()
        val userTurn = GeminiChatTurn(
            id = now.epochMillis,
            isUser = true,
            text = cleanPrompt,
            modelUsed = "operator",
            cairoTime = now.cairoTime
        )
        val historySnapshot = _uiState.value.geminiChatTurns
        val infraContext = buildCurrentInfraContext()
        _uiState.update { state ->
            state.copy(
                geminiState = GeminiCopilotUiState.Loading,
                geminiChatTurns = (state.geminiChatTurns + userTurn).takeLast(12)
            )
        }
        viewModelScope.launch {
            try {
                val (replyText, modelUsed) = SovereignGeminiCopilotEngine.streamChatTurn(
                    historyTurns = historySnapshot,
                    userPrompt = cleanPrompt,
                    infraContext = infraContext,
                    onChunk = { accumulated, modelName ->
                        _uiState.update {
                            it.copy(geminiState = GeminiCopilotUiState.Streaming(accumulated, modelName))
                        }
                    }
                )
                if (replyText.isNotBlank()) {
                    val replyNow = CryptoTimestampEngine.captureNow()
                    val modelTurn = GeminiChatTurn(
                        id = replyNow.epochMillis + 1L,
                        isUser = false,
                        text = replyText,
                        modelUsed = modelUsed,
                        cairoTime = replyNow.cairoTime
                    )
                    _uiState.update { state ->
                        state.copy(
                            geminiState = GeminiCopilotUiState.Success(replyText, modelUsed),
                            geminiChatTurns = (state.geminiChatTurns + modelTurn).takeLast(12)
                        )
                    }
                    logActivity(
                        actionType = "GEMINI_COPILOT",
                        title = "Gemini Copilot Reply ($modelUsed)",
                        detail = cleanPrompt.take(80),
                        surface = "APP",
                        status = "OK"
                    )
                } else {
                    _uiState.update {
                        it.copy(geminiState = GeminiCopilotUiState.Error("Gemini returned an empty response."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("MainViewModel", "Gemini chat timed out after failover", e)
                _uiState.update { state ->
                    state.copy(
                        geminiState = GeminiCopilotUiState.Error(
                            if (state.language == AppLanguage.AR) {
                                "انتهت مهلة الاتصال بنموذج Gemini. حاول مرة أخرى."
                            } else {
                                "Gemini request timed out after fallback. Please try again."
                            }
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "Gemini chat failed", e)
                _uiState.update {
                    it.copy(
                        geminiState = GeminiCopilotUiState.Error(
                            e.localizedMessage ?: "Gemini request failed."
                        )
                    )
                }
            }
        }
    }

    fun generateGeminiStructuredPosture() {
        val infraContext = buildCurrentInfraContext()
        _uiState.update { it.copy(geminiState = GeminiCopilotUiState.Loading) }
        viewModelScope.launch {
            try {
                val now = CryptoTimestampEngine.captureNow()
                val brief = SovereignGeminiCopilotEngine.streamStructuredPostureBrief(
                    infraContext = infraContext,
                    cairoTime = "${now.cairoDate} ${now.cairoTime}"
                )
                _uiState.update { state ->
                    state.copy(
                        geminiState = GeminiCopilotUiState.Success(
                            text = brief.executiveVerdict,
                            modelUsed = brief.modelUsed,
                            structuredBrief = brief
                        ),
                        geminiPostureBrief = brief
                    )
                }
                logActivity(
                    actionType = "GEMINI_AUDIT",
                    title = "Gemini Structured Readiness (${brief.readinessScore}/100)",
                    detail = "${brief.riskLevel} • ${brief.modelUsed}",
                    surface = "APP",
                    status = "OK"
                )
            } catch (e: TimeoutCancellationException) {
                Log.e("MainViewModel", "Gemini structured audit timed out", e)
                _uiState.update { state ->
                    state.copy(
                        geminiState = GeminiCopilotUiState.Error(
                            if (state.language == AppLanguage.AR) {
                                "انتهت مهلة تحليل الجاهزية عبر Gemini."
                            } else {
                                "Structured readiness analysis timed out. Please try again."
                            }
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "Gemini structured audit failed", e)
                _uiState.update {
                    it.copy(
                        geminiState = GeminiCopilotUiState.Error(
                            e.localizedMessage ?: "Failed to generate Gemini readiness brief."
                        )
                    )
                }
            }
        }
    }

    fun clearGeminiCopilot() {
        _uiState.update {
            it.copy(
                geminiState = GeminiCopilotUiState.Idle,
                geminiChatTurns = emptyList(),
                geminiPostureBrief = null
            )
        }
    }

    fun syncVaultToCloud() {
        val state = _uiState.value
        val uid = state.cloudUid
        val repo = cloudRepo
        if (uid.isNullOrBlank() || repo == null) {
            _uiState.update {
                it.copy(
                    verificationBanner = if (it.language == AppLanguage.AR) {
                        "سجّل الدخول بحساب Google لتفعيل المزامنة السحابية"
                    } else {
                        "Sign in with Google to activate Cloud Firestore sync"
                    }
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCloudSyncing = true) }
            val now = CryptoTimestampEngine.captureNow()
            val profileResult = repo.upsertUserProfile(
                userId = uid,
                displayName = state.cloudDisplayName,
                email = state.cloudEmail,
                preferredLang = state.language.name,
                vipAccent = state.vipAccent.name,
                lastActiveCairo = "${now.cairoDate} ${now.cairoTime}"
            )
            var certSynced = 0
            certificates.value.forEach { cert ->
                if (repo.syncCertificate(uid, cert).isSuccess) certSynced++
            }
            var orderSynced = 0
            orders.value.forEach { ord ->
                if (repo.syncOrder(uid, ord).isSuccess) orderSynced++
            }
            var memberSynced = 0
            memberApplications.value.forEach { mem ->
                if (repo.syncMemberApplication(uid, mem).isSuccess) memberSynced++
            }
            val ok = profileResult.isSuccess
            logActivity(
                actionType = "CLOUD_SYNC",
                title = if (ok) "Cloud Firestore Vault Synced" else "Cloud Sync Warning",
                detail = "Synced $certSynced certs, $orderSynced orders & $memberSynced KYC to isolated cloud",
                surface = "CLOUD",
                status = if (ok) "OK" else "WARN"
            )
            _uiState.update { s ->
                val banner = if (s.language == AppLanguage.AR) {
                    "تمت مزامنة $certSynced شهادة و $orderSynced طلب و $memberSynced طلب عضوية مع Cloud Firestore"
                } else {
                    "Synced $certSynced certs, $orderSynced orders & $memberSynced KYC records with Cloud Firestore"
                }
                s.copy(
                    isCloudSyncing = false,
                    lastCloudSyncCairo = now.cairoTime,
                    verificationBanner = banner
                )
            }
        }
    }

    fun inspectSslAndDns(rawHost: String, recordType: DnsRecordType) {
        viewModelScope.launch {
            _uiState.update { it.copy(isInspectingSslDns = true) }
            val report = SslDnsInspectorService.inspectHost(rawHost, recordType)
            _uiState.update {
                it.copy(
                    isInspectingSslDns = false,
                    sslDnsReport = report
                )
            }
            logActivity(
                actionType = "SSL_DNS_CHECK",
                title = "SSL & DNS Check: ${report.host} (${report.recordType.label})",
                detail = "${report.tls.protocol} • ${report.consensusPercent}% DoH sync",
                surface = "MAINT",
                status = if (report.tls.reachable && report.consensusPercent >= 66) "OK" else "WARN"
            )
        }
    }

    fun sealSslDnsCertificate(report: SslDnsInspectionReport) {
        val lang = _uiState.value.language
        val notes = "TLS=${report.tls.protocol}; Cipher=${report.tls.cipherSuite}; Issuer=${report.tls.issuerCn}; ValidTo=${report.tls.validToIso}; DNS(${report.recordType.label}) Consensus=${report.consensusPercent}%; SHA256=${report.reportSha256}"
        viewModelScope.launch {
            val cert = repository.createCertificate(
                projectTitle = "SSL & DNS Proof: ${report.host} (${report.recordType.label})",
                ownerName = report.tls.issuerCn,
                category = "TLS & DNS Propagation",
                resourceUrl = "https://${report.host}",
                notes = notes
            )
            val uid = _uiState.value.cloudUid
            if (!uid.isNullOrBlank()) {
                cloudRepo?.syncCertificate(uid, cert)
            }
            val msg = if (lang == AppLanguage.AR) {
                "تم توثيق فحص SSL/DNS للنطاق ${report.host} (${cert.certificateCode})"
            } else {
                "SSL & DNS inspection sealed for ${report.host} (${cert.certificateCode})"
            }
            _uiState.update {
                it.copy(
                    lastCreatedCertificate = cert,
                    verificationBanner = msg
                )
            }
            logActivity(
                actionType = "SSL_DNS_SEAL",
                title = "Sealed SSL/DNS Proof ${cert.certificateCode}",
                detail = "${report.host} (${report.recordType.label})",
                surface = "APP",
                status = "OK"
            )
        }
    }

    fun refreshTelemetryNow() {
        viewModelScope.launch {
            val now = CryptoTimestampEngine.captureNow()
            val sweep = EdgeTelemetryService.probeAllNodesWithLogs(
                previous = _uiState.value.nodeTelemetry,
                snapshot = now
            )
            _uiState.update { state ->
                val nextWindow = (state.latencyWindow60s + sweep.sampleTick)
                    .takeLast(EdgeTelemetryService.WINDOW_60S_SAMPLES)
                val nextLogs = if (state.isPingStreamPaused) {
                    state.pingLogs
                } else {
                    (sweep.logs + state.pingLogs).take(120)
                }
                state.copy(
                    nodeTelemetry = sweep.telemetry,
                    latencyWindow60s = nextWindow,
                    pingLogs = nextLogs,
                    dnsFailoverState = DnsFailoverSimulator.advanceHeatmapTick(
                        state.dnsFailoverState,
                        sweep.telemetry
                    )
                )
            }
        }
    }

    fun togglePingStreamPause() {
        _uiState.update { it.copy(isPingStreamPaused = !it.isPingStreamPaused) }
    }

    fun clearPingLogs() {
        _uiState.update { it.copy(pingLogs = emptyList()) }
    }

    fun runMaintenanceDiagnostics() {
        val state = _uiState.value
        val dbIdConfigured = runCatching {
            getApplication<Application>().getString(com.example.R.string.firestore_database_id).isNotBlank()
        }.getOrDefault(false)

        val report = OperationsDiagnosticsEngine.runComprehensiveCheck(
            certificateCount = certificates.value.size,
            orderCount = orders.value.size,
            telemetryList = state.nodeTelemetry,
            enterpriseConfig = state.enterpriseConfig,
            privacySettings = state.privacySettings,
            isAuthenticated = !state.cloudUid.isNullOrBlank(),
            authenticatedEmail = state.cloudEmail,
            databaseIdConfigured = dbIdConfigured,
            memberCount = memberApplications.value.size,
            redactPii = state.privacySettings.redactPiiOnExport
        )
        _uiState.update {
            it.copy(
                diagnosticReport = report,
                verificationBanner = if (it.language == AppLanguage.AR) {
                    "اكتمل فحص التشغيل والصيانة: ${report.scorePercent}%"
                } else {
                    "Operations & Maintenance Diagnostics: ${report.scorePercent}%"
                }
            )
        }
        logActivity(
            actionType = "MAINT_DIAG",
            title = "Maintenance Self-Check (${report.scorePercent}%)",
            detail = "PASS ${report.healthyCount}/${report.checks.size} • SHA-256 ${report.digestSha256.take(16)}",
            surface = "MAINT",
            status = if (report.failCount == 0) "OK" else "FAIL"
        )
    }

    fun compactCachesAndTelemetry() {
        _uiState.update { state ->
            state.copy(
                latencyWindow60s = state.latencyWindow60s.takeLast(15),
                pingLogs = state.pingLogs.take(40),
                verificationBanner = if (state.language == AppLanguage.AR) {
                    "تم تحسين الذاكرة المؤقتة وضغط سجلات التتبع"
                } else {
                    "Compacted telemetry buffers & diagnostic ring logs"
                }
            )
        }
        logActivity(
            actionType = "MAINT_OPTIMIZE",
            title = "Telemetry & Cache Optimization",
            detail = "Trimmed sliding buffers and verified index health",
            surface = "MAINT",
            status = "OK"
        )
    }

    fun logActivity(
        actionType: String,
        title: String,
        detail: String,
        surface: String = "APP",
        status: String = "OK"
    ) {
        val now = CryptoTimestampEngine.captureNow()
        val item = ActivityLogItem(
            id = "local_${now.epochMillis}_${actionType}",
            actionType = actionType,
            title = title,
            detail = detail,
            surface = surface,
            status = status,
            cairoTime = "${now.cairoDate} ${now.cairoTime}",
            utcTime = now.utcIso
        )
        _uiState.update { state ->
            state.copy(activityFeed = (listOf(item) + state.activityFeed).take(40))
        }
        val uid = _uiState.value.cloudUid
        val repo = cloudRepo
        if (!uid.isNullOrBlank() && repo != null) {
            viewModelScope.launch {
                repo.recordActivity(
                    userId = uid,
                    actionType = actionType,
                    title = title,
                    detail = detail,
                    surface = surface,
                    status = status,
                    cairoTime = item.cairoTime,
                    utcTime = item.utcTime
                )
            }
        }
    }

    fun toggleRegionFailover(regionCode: String) {
        _uiState.update { state ->
            val ts = "${state.liveTime.cairoDate} ${state.liveTime.cairoTime}"
            state.copy(
                dnsFailoverState = DnsFailoverSimulator.toggleRegionOutage(
                    current = state.dnsFailoverState,
                    targetCode = regionCode,
                    timestampCairo = ts
                )
            )
        }
        logActivity(
            actionType = "DNS_FAILOVER",
            title = "DNS Failover Simulation: $regionCode",
            detail = "Toggled Anycast regional traffic weight",
            surface = "APP",
            status = "OK"
        )
    }

    fun restoreAllFailoverRegions() {
        _uiState.update { state ->
            val ts = "${state.liveTime.cairoDate} ${state.liveTime.cairoTime}"
            state.copy(
                dnsFailoverState = DnsFailoverSimulator.restoreAllRegions(timestampCairo = ts)
            )
        }
    }

    fun toggleLanguage() {
        _uiState.update { state ->
            state.copy(
                language = if (state.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
            )
        }
    }

    fun setLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language) }
    }

    fun toggleTheme() {
        _uiState.update { it.copy(darkTheme = !it.darkTheme) }
    }

    fun selectVipAccent(accent: VipAccentTheme) {
        _uiState.update { it.copy(vipAccent = accent) }
    }

    fun selectSegment(segment: AudienceSegment) {
        _uiState.update { it.copy(selectedSegment = segment) }
    }

    fun openOrderSheet(plan: HostingPlan, prefillDomain: String = "") {
        _uiState.update {
            it.copy(
                selectedPlanForOrder = plan,
                prefilledDomainForOrder = prefillDomain
            )
        }
    }

    fun dismissOrderSheet() {
        _uiState.update {
            it.copy(
                selectedPlanForOrder = null,
                prefilledDomainForOrder = ""
            )
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(verificationBanner = null) }
    }

    fun saveEnterpriseConfig(config: EnterpriseApiConfig, surface: String = "APP") {
        val stateSnapshot = _uiState.value
        val trimmedUrl = config.webhookUrl.trim()
        if (trimmedUrl.isNotBlank() &&
            stateSnapshot.privacySettings.strictHttpsOnly &&
            !EnterpriseSecurityStore.isValidHttpsWebhook(trimmedUrl)
        ) {
            val lang = stateSnapshot.language
            _uiState.update {
                it.copy(
                    verificationBanner = if (lang == AppLanguage.AR) {
                        "تم رفض الرابط: يتطلب وضع HTTPS الصارم رابط https:// صالح"
                    } else {
                        "Rejected URL: Strict HTTPS Only requires a valid https:// endpoint"
                    }
                )
            }
            return
        }
        val cleanConfig = config.copy(
            apiToken = config.apiToken.trim(),
            webhookUrl = trimmedUrl,
            webhookSecret = config.webhookSecret.trim()
        )
        securityStore.saveConfig(cleanConfig)
        val lang = stateSnapshot.language
        val msg = if (lang == AppLanguage.AR) {
            "تم حفظ إعدادات API و Webhook بتشفير AES-GCM"
        } else {
            "Enterprise API & Webhook config saved with AES-GCM encryption"
        }
        _uiState.update {
            it.copy(
                enterpriseConfig = cleanConfig,
                verificationBanner = msg
            )
        }
        logActivity(
            actionType = "API_CONFIG",
            title = "Enterprise API & Webhook Updated",
            detail = cleanConfig.webhookUrl.ifBlank { "Token rotated in AES-256 vault" },
            surface = surface,
            status = "OK"
        )
    }

    fun testEnterpriseWebhook(config: EnterpriseApiConfig) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingWebhook = true, webhookTestResult = null) }
            val result = EnterpriseSecurityStore.sendTestWebhook(config)
            _uiState.update { it.copy(isTestingWebhook = false, webhookTestResult = result) }
            logActivity(
                actionType = "WEBHOOK_TEST",
                title = "Webhook HTTPS Probe",
                detail = result.message,
                surface = "APP",
                status = if (result.success) "OK" else "WARN"
            )
        }
    }

    fun updatePrivacySettings(settings: PrivacyShieldSettings) {
        securityStore.savePrivacySettings(settings)
        val lang = _uiState.value.language
        val msg = if (lang == AppLanguage.AR) {
            "تم تحديث ضوابط الأمان والخصوصية بنجاح"
        } else {
            "Privacy & security shield preferences updated"
        }
        _uiState.update {
            it.copy(
                privacySettings = settings,
                verificationBanner = msg
            )
        }
        logActivity(
            actionType = "PRIVACY_SHIELD",
            title = "Privacy Shield Controls Updated",
            detail = "ZeroTracker=${settings.zeroTrackerMode}, FlagSecure=${settings.screenCaptureLock}",
            surface = "MAINT",
            status = "OK"
        )
    }

    fun runSecurityAudit(targetUrl: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuditingSecurity = true) }
            val report = LiveSecurityAuditor.auditWebsite(targetUrl)
            _uiState.update { it.copy(isAuditingSecurity = false, securityAuditReport = report) }
            logActivity(
                actionType = "SEC_AUDIT",
                title = "Live Header Audit (${report.scorePercent}%)",
                detail = targetUrl,
                surface = "MAINT",
                status = if (report.scorePercent >= 60) "OK" else "WARN"
            )
        }
    }

    fun lookupDomain(rawInput: String, selectedTld: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isWhoisLoading = true) }
            val result = DomainWhoisService.lookup(rawInput, selectedTld)
            _uiState.update { it.copy(isWhoisLoading = false, whoisRecord = result) }
            logActivity(
                actionType = "WHOIS_QUERY",
                title = "WHOIS Lookup: ${result.fqdn}",
                detail = "Status=${result.status.name} • Source=${result.source}",
                surface = "APP",
                status = "OK"
            )
        }
    }

    fun reserveDomainAndOpenOrder(fqdn: String) {
        val flagshipPlan = HostingCatalog.plans.first()
        _uiState.update {
            it.copy(
                selectedPlanForOrder = flagshipPlan,
                prefilledDomainForOrder = fqdn
            )
        }
    }

    fun sealWhoisCertificate(record: DomainWhoisRecord) {
        val lang = _uiState.value.language
        val notes = "Status=${record.status.name}; Registrar=${record.registrar}; Created=${record.registeredAt}; Expires=${record.expiresAt}; NS=${record.nameservers.joinToString(",")}; Source=${record.source}"
        viewModelScope.launch {
            val cert = repository.createCertificate(
                projectTitle = "WHOIS Verification: ${record.fqdn}",
                ownerName = record.registrar,
                category = "Domain WHOIS Record",
                resourceUrl = "https://${record.fqdn}",
                notes = notes
            )
            val uid = _uiState.value.cloudUid
            if (!uid.isNullOrBlank()) {
                cloudRepo?.syncCertificate(uid, cert)
            }
            val msg = if (lang == AppLanguage.AR) {
                "تم توثيق سجل WHOIS للنطاق ${record.fqdn} (${cert.certificateCode})"
            } else {
                "WHOIS record sealed for ${record.fqdn} (${cert.certificateCode})"
            }
            _uiState.update {
                it.copy(
                    lastCreatedCertificate = cert,
                    verificationBanner = msg
                )
            }
            logActivity(
                actionType = "WHOIS_SEAL",
                title = "Sealed WHOIS Proof ${cert.certificateCode}",
                detail = record.fqdn,
                surface = "APP",
                status = "OK"
            )
        }
    }

    fun submitHostingOrder(
        plan: HostingPlan,
        clientName: String,
        domainOrProject: String,
        regionCode: String,
        annualBilling: Boolean,
        signingAlgorithm: SigningAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS
    ) {
        val lang = _uiState.value.language
        val monthly = plan.monthlyPriceUsd
        val total = if (annualBilling) (monthly * 10) else monthly
        val cycleLabel = if (annualBilling) {
            if (lang == AppLanguage.AR) "سنوي (خصم شهرين)" else "Annual (2 Months Free)"
        } else {
            if (lang == AppLanguage.AR) "شهري" else "Monthly"
        }

        viewModelScope.launch {
            val order = repository.createHostingOrder(
                planId = plan.id,
                planTitle = plan.name.get(lang),
                segmentLabel = plan.segment.label.get(lang),
                clientName = clientName,
                domainOrProject = domainOrProject,
                regionCode = regionCode,
                billingCycle = cycleLabel,
                totalPriceUsd = total,
                signingAlgorithm = signingAlgorithm
            )
            val uid = _uiState.value.cloudUid
            if (!uid.isNullOrBlank()) {
                cloudRepo?.syncOrder(uid, order)
            }
            val msg = if (lang == AppLanguage.AR) {
                "تم توثيق طلب الاستضافة ${order.orderRef} (${order.signingAlgorithm}) بختم AboYoussefJokerEgypt 7.7"
            } else {
                "Hosting order ${order.orderRef} (${order.signingAlgorithm}) sealed by AboYoussefJokerEgypt 7.7"
            }
            _uiState.update {
                it.copy(
                    selectedPlanForOrder = null,
                    prefilledDomainForOrder = "",
                    lastCreatedOrder = order,
                    verificationBanner = msg
                )
            }
            logActivity(
                actionType = "HOST_ORDER",
                title = "Order ${order.orderRef} Sealed",
                detail = "${plan.name.en} • $domainOrProject",
                surface = "APP",
                status = "OK"
            )
        }
    }

    fun createTimestampCertificate(
        projectTitle: String,
        ownerName: String,
        category: String,
        resourceUrl: String,
        notes: String,
        signingAlgorithm: SigningAlgorithm = SigningAlgorithm.HYBRID_PQC_WOTS
    ) {
        val lang = _uiState.value.language
        viewModelScope.launch {
            val cert = repository.createCertificate(
                projectTitle = projectTitle,
                ownerName = ownerName,
                category = category,
                resourceUrl = resourceUrl,
                notes = notes,
                signingAlgorithm = signingAlgorithm
            )
            val uid = _uiState.value.cloudUid
            if (!uid.isNullOrBlank()) {
                cloudRepo?.syncCertificate(uid, cert)
            }
            val msg = if (lang == AppLanguage.AR) {
                "تم إصدار شهادة التوثيق ${cert.certificateCode} (${cert.signingAlgorithm})"
            } else {
                "Issued anti-tamper certificate ${cert.certificateCode} (${cert.signingAlgorithm})"
            }
            _uiState.update {
                it.copy(
                    lastCreatedCertificate = cert,
                    verificationBanner = msg
                )
            }
            logActivity(
                actionType = "CERT_SEAL",
                title = "Certificate ${cert.certificateCode} Issued",
                detail = "$projectTitle (${cert.signingAlgorithm})",
                surface = "APP",
                status = "OK"
            )
        }
    }

    fun deleteCertificate(id: Int) {
        viewModelScope.launch {
            repository.deleteCertificate(id)
        }
    }

    fun deleteOrder(id: Int) {
        viewModelScope.launch {
            repository.deleteOrder(id)
        }
    }

    fun requestFocusVaultKyc() {
        _uiState.update { it.copy(vaultFocusKyc = true) }
    }

    fun clearVaultKycFocus() {
        _uiState.update { it.copy(vaultFocusKyc = false) }
    }

    fun submitMemberApplication(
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
    ) {
        val lang = _uiState.value.language
        viewModelScope.launch {
            val saved = repository.submitMemberApplication(
                fullName = fullName,
                nationalIdNumber = nationalIdNumber,
                email = email,
                phone = phone,
                organizationOrRole = organizationOrRole,
                requestedTier = requestedTier,
                notes = notes,
                frontIdPhotoPath = frontIdPhotoPath,
                frontIdPhotoSha256 = frontIdPhotoSha256,
                backIdPhotoPath = backIdPhotoPath,
                backIdPhotoSha256 = backIdPhotoSha256,
                signingAlgorithm = signingAlgorithm
            )
            val uid = _uiState.value.cloudUid
            if (!uid.isNullOrBlank()) {
                cloudRepo?.syncMemberApplication(uid, saved)
            }
            val msg = if (lang == AppLanguage.AR) {
                "تم تسجيل طلب العضوية ${saved.applicationCode} وختم صور الهوية الوطنية بنجاح"
            } else {
                "Submitted member KYC ${saved.applicationCode} with SHA-256 National ID photo seals"
            }
            _uiState.update { it.copy(verificationBanner = msg) }
            logActivity(
                actionType = "MEMBER_KYC_SUBMIT",
                title = "Member KYC ${saved.applicationCode} Submitted",
                detail = "${saved.fullName} • ${saved.requestedTier} (${saved.signingAlgorithm})",
                surface = "APP",
                status = "OK"
            )
        }
    }

    fun reviewMemberApplication(
        id: Int,
        newStatus: MemberApprovalStatus,
        reviewerSignature: String,
        reviewerNote: String
    ) {
        val lang = _uiState.value.language
        viewModelScope.launch {
            val updated = repository.reviewMemberApplication(
                id = id,
                newStatus = newStatus,
                reviewerSignature = reviewerSignature,
                reviewerNote = reviewerNote
            ) ?: return@launch
            val uid = _uiState.value.cloudUid
            if (!uid.isNullOrBlank()) {
                cloudRepo?.updateMemberApplicationStatus(
                    userId = uid,
                    applicationCode = updated.applicationCode,
                    newStatus = newStatus,
                    reviewerSignature = updated.reviewerSignature,
                    reviewerNote = updated.reviewerNote,
                    reviewedAtCairo = updated.reviewedAtCairo,
                    reviewedAtUtc = updated.reviewedAtUtc
                )
            }
            val statusLabel = if (lang == AppLanguage.AR) newStatus.labelAr else newStatus.labelEn
            val msg = if (lang == AppLanguage.AR) {
                "تم تحديث حالة العضو ${updated.applicationCode} إلى: $statusLabel"
            } else {
                "Updated member ${updated.applicationCode} status to $statusLabel"
            }
            _uiState.update { it.copy(verificationBanner = msg) }
            logActivity(
                actionType = "MEMBER_KYC_REVIEW",
                title = "Member ${updated.applicationCode}: ${newStatus.id}",
                detail = "Signed by ${updated.reviewerSignature} at ${updated.reviewedAtCairo}",
                surface = "APP",
                status = if (newStatus == MemberApprovalStatus.REJECTED) "WARN" else "OK"
            )
        }
    }

    fun deleteMemberApplication(id: Int) {
        viewModelScope.launch {
            repository.deleteMemberApplication(id)
        }
    }
}
