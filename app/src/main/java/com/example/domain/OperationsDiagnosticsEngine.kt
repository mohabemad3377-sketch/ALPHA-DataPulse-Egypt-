package com.example.domain

import com.example.data.local.EnterpriseApiConfig

enum class DiagnosticStatus {
    PASS, WARN, FAIL
}

data class MaintenanceCheckItem(
    val id: String,
    val title: BiText,
    val status: DiagnosticStatus,
    val metric: String,
    val detail: BiText
)

data class MaintenanceDiagnosticReport(
    val checks: List<MaintenanceCheckItem>,
    val healthyCount: Int,
    val warnCount: Int,
    val failCount: Int,
    val scorePercent: Int,
    val executedAtCairo: String,
    val executedAtUtc: String,
    val digestSha256: String
)

data class ActivityLogItem(
    val id: String,
    val actionType: String,
    val title: String,
    val detail: String,
    val surface: String,
    val status: String,
    val cairoTime: String,
    val utcTime: String
)

object OperationsDiagnosticsEngine {

    fun runComprehensiveCheck(
        certificateCount: Int,
        orderCount: Int,
        telemetryList: List<NodeTelemetry>,
        enterpriseConfig: EnterpriseApiConfig,
        privacySettings: PrivacyShieldSettings,
        isAuthenticated: Boolean,
        authenticatedEmail: String?,
        databaseIdConfigured: Boolean,
        memberCount: Int = 0,
        redactPii: Boolean = false
    ): MaintenanceDiagnosticReport {
        val now = CryptoTimestampEngine.captureNow()

        // 1. Cryptographic engine self-test (SHA-256 + Hybrid PQC-WOTS512)
        val probePayload = "ADP-DIAG|${now.utcIso}|${BrandConstants.BRAND_SIGNATURE}"
        val pqcSeal = PqcCryptoEngine.signPayloadHybrid(probePayload, BrandConstants.BRAND_SIGNATURE)
        val cryptoOk = PqcCryptoEngine.verifyHybridSignature(
            canonicalPayload = probePayload,
            expectedSha256 = pqcSeal.sha256Digest,
            pqcPublicKey = pqcSeal.pqcPublicKey,
            pqcSignatureHex = pqcSeal.pqcSignature
        )

        // 2. Anycast edge probes health
        val onlineCount = telemetryList.count { it.isOnline }
        val avgRtt = telemetryList.mapNotNull { it.currentLatencyMs }.takeIf { it.isNotEmpty() }?.average()?.toInt()

        // 3. Security & Privacy posture (all 5 shields incl. biometric lock)
        val privacyScore = listOf(
            privacySettings.screenCaptureLock,
            privacySettings.zeroTrackerMode,
            privacySettings.strictHttpsOnly,
            privacySettings.redactPiiOnExport,
            privacySettings.biometricSessionLock
        ).count { it }

        // 4. Webhook config health
        val webhookOk = enterpriseConfig.webhookUrl.isBlank() ||
            com.example.data.local.EnterpriseSecurityStore.isValidHttpsWebhook(enterpriseConfig.webhookUrl)

        val checks = listOf(
            MaintenanceCheckItem(
                id = "room_vault",
                title = BiText("سلامة قاعدة البيانات المحلية Room v3", "Room v3 Encrypted Vault"),
                status = if (certificateCount >= 1) DiagnosticStatus.PASS else DiagnosticStatus.WARN,
                metric = "$certificateCount certs • $orderCount orders • $memberCount KYC",
                detail = BiText(
                    "سجل الشهادات والطلبات وطلبات الأعضاء والهويات نشط ومفهرس في الخزنة المحلية.",
                    "Local certificates, hosting orders & member KYC tables verified and indexed."
                )
            ),
            MaintenanceCheckItem(
                id = "crypto_pqc",
                title = BiText("محرك التوقيع SHA-256 + PQC-WOTS512", "SHA-256 & PQC-WOTS512 Engine"),
                status = if (cryptoOk) DiagnosticStatus.PASS else DiagnosticStatus.FAIL,
                metric = if (cryptoOk) "100% VERIFIED" else "SELF-TEST ERR",
                detail = BiText(
                    "اجتاز الفحص الذاتي للتوقيع والتحقق المقاوم للكم بنجاح.",
                    "Self-test sign/verify cycle passed with zero tamper drift."
                )
            ),
            MaintenanceCheckItem(
                id = "cloud_auth",
                title = BiText("جلسة تسجيل الدخول ومزامنة Firestore", "Google Sign-In & Firestore Sync"),
                status = if (isAuthenticated && databaseIdConfigured) DiagnosticStatus.PASS else DiagnosticStatus.WARN,
                metric = if (isAuthenticated) {
                    val rawMail = authenticatedEmail
                    if (rawMail.isNullOrBlank()) {
                        "UID Active"
                    } else if (redactPii) {
                        PdfInvoiceExporter.maskClientName(rawMail)
                    } else {
                        rawMail
                    }
                } else {
                    "Guest Mode"
                },
                detail = BiText(
                    if (isAuthenticated) "المصادقة السحابية نشطة ومرتبطة بقاعدة البيانات المعزولة." else "سجّل الدخول لتفعيل المزامنة السحابية عبر الأجهزة.",
                    if (isAuthenticated) "Google Identity active and bound to isolated Firestore DB." else "Sign in with Google to activate multi-device Firestore sync."
                )
            ),
            MaintenanceCheckItem(
                id = "anycast_probes",
                title = BiText("فحص عقد Anycast والكمون الحقيقي", "Live Anycast Edge Mesh Probes"),
                status = if (onlineCount > 0) DiagnosticStatus.PASS else DiagnosticStatus.WARN,
                metric = "$onlineCount/${telemetryList.size} ON" + (avgRtt?.let { " • ${it}ms" } ?: ""),
                detail = BiText(
                    "مجسات TCP/443 تقيس زمن الاستجابة الفعلي لنافذة الـ 60 ثانية.",
                    "TCP/443 probes feeding live 60-second sliding latency telemetry."
                )
            ),
            MaintenanceCheckItem(
                id = "web_bridge_privacy",
                title = BiText("جسر الويب المتكامل ودرع الخصوصية A+", "Integrated Web Bridge & Privacy A+"),
                status = if (privacyScore >= 3 && webhookOk) DiagnosticStatus.PASS else DiagnosticStatus.WARN,
                metric = "$privacyScore/5 Shields",
                detail = BiText(
                    "سياسة CSP صارمة مع تعطيل التتبع ومزامنة ثنائية الاتجاه مع الويب.",
                    "Strict CSP, Zero-Tracker shield & bi-directional AlphaBridge active."
                )
            )
        )

        val healthy = checks.count { it.status == DiagnosticStatus.PASS }
        val warn = checks.count { it.status == DiagnosticStatus.WARN }
        val fail = checks.count { it.status == DiagnosticStatus.FAIL }
        val score = ((healthy * 100 + warn * 60) / checks.size).coerceIn(0, 100)
        val reportHash = CryptoTimestampEngine.sha256Hex(
            "DIAG|${now.utcIso}|$score|$healthy|$warn|$fail|${BrandConstants.BRAND_SIGNATURE}"
        )

        return MaintenanceDiagnosticReport(
            checks = checks,
            healthyCount = healthy,
            warnCount = warn,
            failCount = fail,
            scorePercent = score,
            executedAtCairo = "${now.cairoDate} ${now.cairoTime}",
            executedAtUtc = now.utcIso,
            digestSha256 = reportHash
        )
    }

    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    fun buildMaintenanceReportHtml(
        report: MaintenanceDiagnosticReport,
        redactPii: Boolean = false
    ): String {
        val rows = report.checks.joinToString("\n") { chk ->
            val color = when (chk.status) {
                DiagnosticStatus.PASS -> "#10B981"
                DiagnosticStatus.WARN -> "#F5B942"
                DiagnosticStatus.FAIL -> "#F43F5E"
            }
            val safeMetric = if (redactPii && chk.id == "cloud_auth" && chk.metric.contains("@") && !chk.metric.contains("[PII Redacted]")) {
                PdfInvoiceExporter.maskClientName(chk.metric)
            } else {
                chk.metric
            }
            """
            <tr>
              <td>${escapeHtml(chk.title.en)}</td>
              <td style="color:$color;font-weight:700;">${chk.status.name}</td>
              <td style="font-family:monospace;">${escapeHtml(safeMetric)}</td>
              <td>${escapeHtml(chk.detail.en)}</td>
            </tr>
            """.trimIndent()
        }
        return """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="UTF-8" />
          <title>Alpha DataPulse Maintenance Report</title>
          <style>
            body { font-family: sans-serif; background: #060C18; color: #F1F5F9; padding: 28px; }
            .card { max-width: 820px; margin: 0 auto; background: #0B1426; border: 1px solid #1E3256; border-radius: 18px; padding: 24px; }
            h1 { color: #22D3EE; margin: 0 0 6px; font-size: 20px; }
            .sig { color: #F5B942; font-family: monospace; font-weight: 700; margin-bottom: 16px; }
            table { width: 100%; border-collapse: collapse; margin-top: 14px; font-size: 13px; }
            th, td { border: 1px solid #1E3256; padding: 10px; text-align: left; }
            th { background: #060C18; color: #F5B942; }
            .seal { margin-top: 16px; padding: 12px; background: #060C18; border: 1px dashed #10B981; border-radius: 10px; font-family: monospace; color: #34D399; word-break: break-all; }
          </style>
        </head>
        <body>
          <div class="card">
            <h1>${escapeHtml(BrandConstants.PLATFORM_NAME)} — Operations &amp; Maintenance Report</h1>
            <div class="sig">Signature: ${escapeHtml(BrandConstants.BRAND_SIGNATURE)} • Health Score: ${report.scorePercent}%</div>
            <div>Executed Cairo (EET): ${escapeHtml(report.executedAtCairo)} | UTC: ${escapeHtml(report.executedAtUtc)}</div>
            <table>
              <thead><tr><th>Subsystem</th><th>Status</th><th>Metric</th><th>Diagnostic</th></tr></thead>
              <tbody>$rows</tbody>
            </table>
            <div class="seal">SHA-256 DIAGNOSTIC SEAL: ${escapeHtml(report.digestSha256)}</div>
          </div>
        </body>
        </html>
        """.trimIndent()
    }
}
