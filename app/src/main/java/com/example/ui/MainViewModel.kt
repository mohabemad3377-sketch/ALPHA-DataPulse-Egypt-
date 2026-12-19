package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.VaultRepository
import com.example.data.local.AlphaVaultDatabase
import com.example.data.local.EnterpriseApiConfig
import com.example.data.local.EnterpriseSecurityStore
import com.example.data.local.HostingOrderEntity
import com.example.data.local.TimestampCertificateEntity
import com.example.data.local.WebhookTestResult
import com.example.domain.AppLanguage
import com.example.domain.AudienceSegment
import com.example.domain.CryptoTimestampEngine
import com.example.domain.DomainWhoisRecord
import com.example.domain.DomainWhoisService
import com.example.domain.EdgeTelemetryService
import com.example.domain.HostingCatalog
import com.example.domain.HostingPlan
import com.example.domain.LiveSecurityAuditReport
import com.example.domain.LiveSecurityAuditor
import com.example.domain.LiveTimeSnapshot
import com.example.domain.NodeTelemetry
import com.example.domain.PrivacyShieldSettings
import com.example.domain.VipAccentTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val enterpriseConfig: EnterpriseApiConfig = EnterpriseApiConfig(),
    val isTestingWebhook: Boolean = false,
    val webhookTestResult: WebhookTestResult? = null,
    val privacySettings: PrivacyShieldSettings = PrivacyShieldSettings(),
    val isAuditingSecurity: Boolean = false,
    val securityAuditReport: LiveSecurityAuditReport? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: VaultRepository by lazy {
        val dao = AlphaVaultDatabase.getInstance(application).vaultDao()
        VaultRepository(dao)
    }

    private val securityStore: EnterpriseSecurityStore by lazy {
        EnterpriseSecurityStore(application)
    }

    private val _uiState = MutableStateFlow(PlatformUiState())
    val uiState: StateFlow<PlatformUiState> = _uiState.asStateFlow()

    val certificates: StateFlow<List<TimestampCertificateEntity>> = repository.certificates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<HostingOrderEntity>> = repository.orders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        _uiState.update {
            it.copy(
                enterpriseConfig = securityStore.loadConfig(),
                privacySettings = securityStore.loadPrivacySettings()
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
                val updated = EdgeTelemetryService.probeAllNodes(_uiState.value.nodeTelemetry)
                _uiState.update { it.copy(nodeTelemetry = updated) }
                delay(5000L)
            }
        }
    }

    fun refreshTelemetryNow() {
        viewModelScope.launch {
            val updated = EdgeTelemetryService.probeAllNodes(_uiState.value.nodeTelemetry)
            _uiState.update { it.copy(nodeTelemetry = updated) }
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

    fun saveEnterpriseConfig(config: EnterpriseApiConfig) {
        securityStore.saveConfig(config)
        val lang = _uiState.value.language
        val msg = if (lang == AppLanguage.AR) {
            "تم حفظ إعدادات API و Webhook بتشفير AES-GCM"
        } else {
            "Enterprise API & Webhook config saved with AES-GCM encryption"
        }
        _uiState.update {
            it.copy(
                enterpriseConfig = config,
                verificationBanner = msg
            )
        }
    }

    fun testEnterpriseWebhook(config: EnterpriseApiConfig) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingWebhook = true, webhookTestResult = null) }
            val result = EnterpriseSecurityStore.sendTestWebhook(config)
            _uiState.update { it.copy(isTestingWebhook = false, webhookTestResult = result) }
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
    }

    fun runSecurityAudit(targetUrl: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuditingSecurity = true) }
            val report = LiveSecurityAuditor.auditWebsite(targetUrl)
            _uiState.update { it.copy(isAuditingSecurity = false, securityAuditReport = report) }
        }
    }

    fun lookupDomain(rawInput: String, selectedTld: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isWhoisLoading = true) }
            val result = DomainWhoisService.lookup(rawInput, selectedTld)
            _uiState.update { it.copy(isWhoisLoading = false, whoisRecord = result) }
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
        }
    }

    fun submitHostingOrder(
        plan: HostingPlan,
        clientName: String,
        domainOrProject: String,
        regionCode: String,
        annualBilling: Boolean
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
                totalPriceUsd = total
            )
            val msg = if (lang == AppLanguage.AR) {
                "تم توثيق طلب الاستضافة ${order.orderRef} بختم AboYoussefJokerEgypt 7.7"
            } else {
                "Hosting order ${order.orderRef} sealed by AboYoussefJokerEgypt 7.7"
            }
            _uiState.update {
                it.copy(
                    selectedPlanForOrder = null,
                    prefilledDomainForOrder = "",
                    lastCreatedOrder = order,
                    verificationBanner = msg
                )
            }
        }
    }

    fun createTimestampCertificate(
        projectTitle: String,
        ownerName: String,
        category: String,
        resourceUrl: String,
        notes: String
    ) {
        val lang = _uiState.value.language
        viewModelScope.launch {
            val cert = repository.createCertificate(
                projectTitle = projectTitle,
                ownerName = ownerName,
                category = category,
                resourceUrl = resourceUrl,
                notes = notes
            )
            val msg = if (lang == AppLanguage.AR) {
                "تم إصدار شهادة التوثيق ${cert.certificateCode} ببصمة SHA-256"
            } else {
                "Issued anti-tamper certificate ${cert.certificateCode} (SHA-256)"
            }
            _uiState.update {
                it.copy(
                    lastCreatedCertificate = cert,
                    verificationBanner = msg
                )
            }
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
}
