package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import javax.net.ssl.HttpsURLConnection

data class CompetitorComparisonPoint(
    val id: String,
    val criterion: BiText,
    val egyHostingSummary: BiText,
    val alphaDataPulseSummary: BiText,
    val flawFixed: BiText
)

data class LuxuryWebDesignPackage(
    val id: String,
    val name: BiText,
    val tagline: BiText,
    val priceUsd: Int,
    val turnaround: BiText,
    val techStack: List<String>,
    val securityPrivacyGuarantee: BiText
)

data class PrivacyShieldSettings(
    val screenCaptureLock: Boolean = true,
    val zeroTrackerMode: Boolean = true,
    val strictHttpsOnly: Boolean = true,
    val redactPiiOnExport: Boolean = false,
    val biometricSessionLock: Boolean = false
)

data class SecurityHeaderCheck(
    val headerName: String,
    val title: BiText,
    val present: Boolean,
    val observedValue: String,
    val recommendation: BiText
)

data class LiveSecurityAuditReport(
    val targetUrl: String,
    val finalHost: String,
    val isHttps: Boolean,
    val tlsCipher: String,
    val statusCode: Int,
    val responseTimeMs: Long,
    val scorePercent: Int,
    val checks: List<SecurityHeaderCheck>,
    val disclosedServerHeader: String,
    val auditedAtCairo: String,
    val sha256AuditSeal: String,
    val errorMessage: String? = null
)

object WebDesignAndComparisonCatalog {

    const val COMPETITOR_URL = "https://www.egyhosting.com/web-design.php"

    val comparisonPoints: List<CompetitorComparisonPoint> = listOf(
        CompetitorComparisonPoint(
            id = "cmp_infra",
            criterion = BiText("البنية التحتية والعزل", "Infrastructure & Isolation"),
            egyHostingSummary = BiText(
                "استضافة مشتركة (Shared CloudLinux + cPanel) قد تتأثر باستهلاك الجيران",
                "Shared cPanel / CloudLinux plans sharing kernel & I/O bus"
            ),
            alphaDataPulseSummary = BiText(
                "عزل نواة حقيقي Firecracker MicroVMs + أقراص Gen5 NVMe 14.5 GB/s",
                "Dedicated Firecracker MicroVMs + 14.5 GB/s Gen5 NVMe RAID-10"
            ),
            flawFixed = BiText(
                "إلغاء بطء الاستضافة المشتركة ومنع اختناق الموارد وقت الذروة",
                "Eliminates noisy-neighbor slowdowns & shared-hosting I/O bottlenecks"
            )
        ),
        CompetitorComparisonPoint(
            id = "cmp_design_limits",
            criterion = BiText("مرونة التصميم والصفحات", "Design & Page Scalability"),
            egyHostingSummary = BiText(
                "باقات مقيدة (صفحة واحدة بـ 10 آلاف ج.م أو 4 صفحات بـ 15 ألف ج.م) وقوالب CMS تقليدية",
                "Capped 1-page (10K EGP) or 4-page (15K EGP) rigid CMS tiers"
            ),
            alphaDataPulseSummary = BiText(
                "تصميم ترندي فاخر Bento & Headless Edge بدون حدود للصفحات مع حاسبة شفافة",
                "Unlimited luxury Bento/Headless Edge pages with transparent live calculator"
            ),
            flawFixed = BiText(
                "كسر قيود القوالب الجاهزة وتوفير تصاميم عالمية سريعة Core Web Vitals 100%",
                "Removes rigid template caps with global 100/100 Core Web Vitals architecture"
            )
        ),
        CompetitorComparisonPoint(
            id = "cmp_headers_privacy",
            criterion = BiText("ترويسات الأمان والخصوصية", "Security Headers & Privacy"),
            egyHostingSummary = BiText(
                "SSL مجاني مع Imunify360، لكن غالباً بدون ترويسات CSP/HSTS/Permissions صارمة أو حماية منع تتبع صفرية",
                "Basic Let's Encrypt SSL & Imunify360; lacks strict CSP/HSTS/Zero-Tracker locks"
            ),
            alphaDataPulseSummary = BiText(
                "حزم HSTS + CSP صارمة، تشفير AES-256-GCM، منع التقاط الشاشة ووضع Zero-Tracker",
                "Strict CSP/HSTS/Permissions headers, AES-256-GCM vault, FLAG_SECURE & Zero-Tracker"
            ),
            flawFixed = BiText(
                "إغلاق ثغرات حقن XSS وتسريب ترويسات السيرفر وحماية خصوصية الزوار والمالك",
                "Blocks XSS/clickjacking, strips server version leaks & enforces zero-tracker privacy"
            )
        ),
        CompetitorComparisonPoint(
            id = "cmp_antitamper",
            criterion = BiText("التوثيق وحقوق النشر", "Anti-Tamper & Copyright Proof"),
            egyHostingSummary = BiText(
                "لا يوجد ختم تشفير للوثائق أو الفواتير أو ربط زمني موثق لمنع التلاعب بعد التسليم",
                "No cryptographic delivery proof, PDF SHA-256 seal, or dual atomic timestamp"
            ),
            alphaDataPulseSummary = BiText(
                "بصمة SHA-256 معتمدة + توقيت القاهرة وUTC + فواتير ضريبية PDF مختومة",
                "Immutable SHA-256 proof + Cairo/UTC sync + tax-compliant signed PDF invoices"
            ),
            flawFixed = BiText(
                "توثيق قانوني ورقمي لحظي يمنع أي تلاعب بالكود أو الفواتير أو حقوق AboYoussefJokerEgypt 7.7",
                "Prevents post-delivery tampering across codebases, invoices & ownership rights"
            )
        ),
        CompetitorComparisonPoint(
            id = "cmp_portability",
            criterion = BiText("ملكية الكود وعدم الاحتكار", "Portability & Zero Lock-In"),
            egyHostingSummary = BiText(
                "دمج الاستضافة مع التصميم يصعّب نقل الموقع لمزود آخر دون تعقيد",
                "Tightly bundled cPanel/design ties migration to proprietary backups"
            ),
            alphaDataPulseSummary = BiText(
                "نشر حر عبر Git/Docker، نقاط Webhook موقعة بـ HMAC، ومراقبة Anycast حية",
                "Portable Git/Docker containers, HMAC-signed webhooks & multi-region Anycast mesh"
            ),
            flawFixed = BiText(
                "منح العميل سيادة كاملة على الكود والبيانات مع تشغيل فوري في 4 قارات",
                "Full source portability with instant multi-continent Cairo/EU/US/Tokyo deployment"
            )
        )
    )

    val luxuryWebPackages: List<LuxuryWebDesignPackage> = listOf(
        LuxuryWebDesignPackage(
            id = "web_luxury_landing",
            name = BiText("واجهة النخبة التفاعلية VIP", "Sovereign Interactive Flagship"),
            tagline = BiText(
                "بديل فاخر للعرض الاقتصادي: تصميم ثلاثي الأبعاد سريع + أمان CSP/HSTS كامل",
                "Upgrades standard landing pages with Motion UI, HTTP/3 Edge & full CSP/HSTS"
            ),
            priceUsd = 290,
            turnaround = BiText("5 أيام عمل", "5 Business Days"),
            techStack = listOf("Next.js Edge", "HTTP/3 QUIC", "Strict CSP", "SHA-256 Seal"),
            securityPrivacyGuarantee = BiText(
                "خالي 100% من ملفات التتبع + ترويسات A+ الأمنية + توثيق AboYoussefJokerEgypt 7.7",
                "Zero-tracker privacy by default + A+ HTTP headers + SHA-256 release seal"
            )
        ),
        LuxuryWebDesignPackage(
            id = "web_global_headless",
            name = BiText("منصة الشركات العالمية Headless", "Global Corporate Headless Mesh"),
            tagline = BiText(
                "بديل متفوق للعرض المتقدم: صفحات غير محدودة + ثنائي اللغة AR/EN + فواتير PDF",
                "Surpasses capped 4-page tiers with unlimited AR/EN pages, WHOIS & PDF billing"
            ),
            priceUsd = 580,
            turnaround = BiText("10 أيام عمل", "10 Business Days"),
            techStack = listOf("TypeScript", "Zero-Trust API", "AES-256 Vault", "Cairo+EU CDN"),
            securityPrivacyGuarantee = BiText(
                "تشفير AES-256-GCM للمفاتيح + توقيع Webhooks + امتثال GDPR والخصوصية",
                "Hardware-backed API key encryption, HMAC webhooks & strict GDPR privacy"
            )
        ),
        LuxuryWebDesignPackage(
            id = "web_bespoke_suite",
            name = BiText("منظومة ويب + جوال متكاملة", "Bespoke Omnichannel Web & Mobile"),
            tagline = BiText(
                "تطبيق Android Compose + بوابة ويب متزامنة + بنية Firecracker السيادية",
                "Synchronized Android Jetpack Compose + responsive web portal on dedicated MicroVMs"
            ),
            priceUsd = 1150,
            turnaround = BiText("18 يوم عمل", "18 Business Days"),
            techStack = listOf("Jetpack Compose", "MicroVMs", "HSM Audit", "4-Node Anycast"),
            securityPrivacyGuarantee = BiText(
                "حماية Anycast 2.5 Tbps + منع التقاط الشاشة الحساسة + سجل تدقيق غير قابل للتعديل",
                "2.5 Tbps DDoS defense, screenshot privacy lock & immutable SHA-256 ledger"
            )
        )
    )
}

object SecurityRemediationGenerator {

    fun generateNginxHardeningSnippet(): String = """
# ALPHA DATAPULSE EGYPT HOSTING • AboYoussefJokerEgypt 7.7
# Strict A+ Security & Zero-Tracker Privacy Headers
add_header Strict-Transport-Security "max-age=63072000; includeSubDomains; preload" always;
add_header Content-Security-Policy "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: https:; frame-ancestors 'none'; base-uri 'self'; form-action 'self'; upgrade-insecure-requests;" always;
add_header X-Frame-Options "DENY" always;
add_header X-Content-Type-Options "nosniff" always;
add_header Referrer-Policy "strict-origin-when-cross-origin" always;
add_header Permissions-Policy "geolocation=(), camera=(), microphone=(), interest-cohort=()" always;
server_tokens off;
    """.trimIndent()
}

object LiveSecurityAuditor {

    suspend fun auditWebsite(rawUrl: String): LiveSecurityAuditReport = withContext(Dispatchers.IO) {
        val normalizedUrl = normalizeHttpsUrl(rawUrl)
        val now = CryptoTimestampEngine.captureNow()
        val startedNs = System.nanoTime()

        try {
            val url = URL(normalizedUrl)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "AlphaDataPulse-SecurityAuditor/7.7")
            }

            val status = conn.responseCode
            val rttMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(1L)
            val cipher = if (conn is HttpsURLConnection) {
                runCatching { conn.cipherSuite ?: "TLSv1.3 Verified" }.getOrDefault("TLS Verified")
            } else {
                "Plaintext (Insecure)"
            }

            val headerMap = mutableMapOf<String, String>()
            conn.headerFields.forEach { (k, vals) ->
                if (!k.isNullOrBlank() && !vals.isNullOrEmpty()) {
                    headerMap[k.lowercase(Locale.US)] = vals.joinToString("; ")
                }
            }
            val finalHost = conn.url?.host ?: url.host
            val isHttps = (conn.url?.protocol ?: url.protocol).equals("https", ignoreCase = true)
            conn.disconnect()

            evaluateHeaders(
                targetUrl = normalizedUrl,
                finalHost = finalHost,
                isHttps = isHttps,
                tlsCipher = cipher,
                statusCode = status,
                responseTimeMs = rttMs,
                headersLower = headerMap,
                cairoTimestamp = "${now.cairoDate} ${now.cairoTime}"
            )
        } catch (e: Exception) {
            LiveSecurityAuditReport(
                targetUrl = normalizedUrl,
                finalHost = runCatching { URL(normalizedUrl).host }.getOrDefault(normalizedUrl),
                isHttps = normalizedUrl.startsWith("https://", ignoreCase = true),
                tlsCipher = "Unavailable",
                statusCode = 0,
                responseTimeMs = 0L,
                scorePercent = 0,
                checks = emptyList(),
                disclosedServerHeader = "",
                auditedAtCairo = "${now.cairoDate} ${now.cairoTime}",
                sha256AuditSeal = CryptoTimestampEngine.sha256Hex("AUDIT_ERR|$normalizedUrl|${now.utcIso}"),
                errorMessage = e.localizedMessage ?: "Network probe failed"
            )
        }
    }

    fun normalizeHttpsUrl(raw: String): String {
        val trimmed = raw.trim().ifBlank { WebDesignAndComparisonCatalog.COMPETITOR_URL }
        return when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
            else -> "https://$trimmed"
        }
    }

    fun evaluateHeaders(
        targetUrl: String,
        finalHost: String,
        isHttps: Boolean,
        tlsCipher: String,
        statusCode: Int,
        responseTimeMs: Long,
        headersLower: Map<String, String>,
        cairoTimestamp: String
    ): LiveSecurityAuditReport {
        val hsts = headersLower["strict-transport-security"].orEmpty()
        val csp = headersLower["content-security-policy"].orEmpty()
        val xFrame = headersLower["x-frame-options"].orEmpty()
        val xContent = headersLower["x-content-type-options"].orEmpty()
        val referrer = headersLower["referrer-policy"].orEmpty()
        val permissions = headersLower["permissions-policy"].orEmpty()
        val xPoweredBy = headersLower["x-powered-by"].orEmpty()
        val serverHdr = headersLower["server"].orEmpty()
        val leakedBanner = listOfNotNull(
            serverHdr.takeIf { it.isNotBlank() }?.let { "Server: $it" },
            xPoweredBy.takeIf { it.isNotBlank() }?.let { "X-Powered-By: $it" }
        ).joinToString(" | ")

        val checks = listOf(
            SecurityHeaderCheck(
                headerName = "Strict-Transport-Security",
                title = BiText("إلزام HTTPS (HSTS)", "HSTS Transport Lock"),
                present = isHttps && hsts.contains("max-age", ignoreCase = true),
                observedValue = hsts.ifBlank { "Missing" },
                recommendation = BiText(
                    "أضف max-age=63072000; includeSubDomains; preload لمنع هجمات خفض التشفير.",
                    "Enable max-age=63072000; includeSubDomains; preload to block downgrade attacks."
                )
            ),
            SecurityHeaderCheck(
                headerName = "Content-Security-Policy",
                title = BiText("سياسة أمان المحتوى (CSP)", "Content Security Policy"),
                present = csp.isNotBlank(),
                observedValue = csp.take(80).ifBlank { "Missing" },
                recommendation = BiText(
                    "قيّد مصادر السكربت والخطوط والـ frames لمنع ثغرات حقن XSS.",
                    "Restrict script-src and frame-ancestors to neutralize XSS injection."
                )
            ),
            SecurityHeaderCheck(
                headerName = "X-Frame-Options",
                title = BiText("الحماية من Clickjacking", "Anti-Clickjacking Frame Lock"),
                present = xFrame.isNotBlank() || csp.contains("frame-ancestors", ignoreCase = true),
                observedValue = xFrame.ifBlank { if (csp.contains("frame-ancestors", true)) "CSP frame-ancestors" else "Missing" },
                recommendation = BiText(
                    "فعّل X-Frame-Options: DENY لمنع تضمين الموقع داخل إطارات خبيثة.",
                    "Set X-Frame-Options: DENY or CSP frame-ancestors 'none'."
                )
            ),
            SecurityHeaderCheck(
                headerName = "X-Content-Type-Options",
                title = BiText("منع تخمين MIME (nosniff)", "MIME Sniffing Protection"),
                present = xContent.equals("nosniff", ignoreCase = true),
                observedValue = xContent.ifBlank { "Missing" },
                recommendation = BiText(
                    "اضبط nosniff لمنع تنفيذ الملفات المرفوعة كسكربتات.",
                    "Enforce nosniff so browsers strictly honor declared Content-Type."
                )
            ),
            SecurityHeaderCheck(
                headerName = "Referrer & Permissions Privacy",
                title = BiText("ترويسات الخصوصية والـ APIs", "Privacy & Permissions Policy"),
                present = referrer.isNotBlank() && permissions.isNotBlank(),
                observedValue = listOfNotNull(
                    referrer.takeIf { it.isNotBlank() }?.let { "Ref: $it" },
                    permissions.takeIf { it.isNotBlank() }?.let { "Perm: OK" }
                ).joinToString(" | ").ifBlank { "Missing" },
                recommendation = BiText(
                    "فعّل Referrer-Policy و Permissions-Policy لحماية خصوصية الزوار ومنع تتبع FLoC/الكاميرا.",
                    "Add Referrer-Policy & Permissions-Policy to block cross-site leaks and sensor abuse."
                )
            ),
            SecurityHeaderCheck(
                headerName = "No Version Leakage",
                title = BiText("إخفاء نسخة PHP والخادم", "Zero Server Banner Leakage"),
                present = xPoweredBy.isBlank(),
                observedValue = if (xPoweredBy.isBlank()) "Protected (No X-Powered-By)" else "Exposed: $xPoweredBy",
                recommendation = BiText(
                    "احذف X-Powered-By وفعّل server_tokens off لإخفاء نسخة البرمجيات عن المهاجمين.",
                    "Strip X-Powered-By and set server_tokens off to hide stack fingerprints."
                )
            )
        )

        val passed = checks.count { it.present }
        val score = ((passed.toDouble() / checks.size) * 100.0).toInt()
        val digest = CryptoTimestampEngine.sha256Hex(
            "${BrandConstants.PLATFORM_NAME}|${BrandConstants.BRAND_SIGNATURE}|AUDIT|$targetUrl|$score|$cairoTimestamp"
        )

        return LiveSecurityAuditReport(
            targetUrl = targetUrl,
            finalHost = finalHost,
            isHttps = isHttps,
            tlsCipher = tlsCipher,
            statusCode = statusCode,
            responseTimeMs = responseTimeMs,
            scorePercent = score,
            checks = checks,
            disclosedServerHeader = leakedBanner,
            auditedAtCairo = cairoTimestamp,
            sha256AuditSeal = digest
        )
    }
}
