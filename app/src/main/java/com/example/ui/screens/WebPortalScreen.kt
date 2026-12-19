package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.EnterpriseApiConfig
import com.example.domain.AppLanguage
import com.example.domain.BrandConstants
import com.example.domain.HostingCatalog
import com.example.domain.LiveTimeSnapshot
import com.example.domain.PdfInvoiceExporter
import com.example.domain.PrivacyShieldSettings
import com.example.domain.VipAccentTheme
import com.example.ui.theme.SovereignGold

private class AlphaPortalBridge(
    private val onLanguageChangedFromWeb: (AppLanguage) -> Unit,
    private val onAccentChangedFromWeb: (VipAccentTheme) -> Unit,
    private val onDownloadRequested: (String, String) -> Unit,
    private val onExportCalculatorPdf: (Int, Int, Int, Boolean, Boolean, Double, Boolean, String) -> Unit,
    private val onSaveApiFromWeb: (String, String, String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onLanguageChanged(langCode: String) {
        val target = if (langCode.equals("ar", ignoreCase = true)) AppLanguage.AR else AppLanguage.EN
        mainHandler.post { onLanguageChangedFromWeb(target) }
    }

    @JavascriptInterface
    fun onAccentChanged(accentKey: String) {
        val target = VipAccentTheme.entries.firstOrNull { it.jsKey == accentKey } ?: VipAccentTheme.CYAN
        mainHandler.post { onAccentChangedFromWeb(target) }
    }

    @JavascriptInterface
    fun downloadReceipt(filename: String, htmlContent: String) {
        mainHandler.post { onDownloadRequested(filename, htmlContent) }
    }

    @JavascriptInterface
    fun exportCalculatorPdf(
        vCpu: Int,
        ramGb: Int,
        nvmeGb: Int,
        ddos: Boolean,
        seal: Boolean,
        vatPercent: Double,
        annual: Boolean,
        clientName: String
    ) {
        mainHandler.post {
            onExportCalculatorPdf(vCpu, ramGb, nvmeGb, ddos, seal, vatPercent, annual, clientName)
        }
    }

    @JavascriptInterface
    fun saveEnterpriseSettings(token: String, webhookUrl: String, secret: String) {
        mainHandler.post { onSaveApiFromWeb(token, webhookUrl, secret) }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPortalScreen(
    language: AppLanguage,
    vipAccent: VipAccentTheme,
    liveTime: LiveTimeSnapshot,
    enterpriseConfig: EnterpriseApiConfig,
    privacySettings: PrivacyShieldSettings = PrivacyShieldSettings(),
    onToggleLanguage: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSelectVipAccent: (VipAccentTheme) -> Unit,
    onSaveEnterpriseConfig: (EnterpriseApiConfig) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var desktopPreview by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pendingReceiptHtml by remember { mutableStateOf<String?>(null) }
    var pendingPdfBytes by remember { mutableStateOf<ByteArray?>(null) }

    val saveWebReceiptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        val html = pendingReceiptHtml
        if (uri != null && html != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(html.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onShowMessage(
                    if (language == AppLanguage.AR) "تم حفظ إيصال التوثيق من الموقع" else "Saved web portal receipt"
                )
            }
        }
        pendingReceiptHtml = null
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val bytes = pendingPdfBytes
        if (uri != null && bytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
            }.onSuccess {
                onShowMessage(
                    if (language == AppLanguage.AR) "تم حفظ الفاتورة الضريبية PDF من الموقع" else "Saved tax-compliant PDF invoice"
                )
            }
        }
        pendingPdfBytes = null
    }

    val portalHtml = remember {
        context.assets.open("portal/index.html").bufferedReader().use { it.readText() }
    }

    LaunchedEffect(language, webViewRef) {
        val code = if (language == AppLanguage.AR) "ar" else "en"
        webViewRef?.evaluateJavascript("if(window.setLanguage){setLanguage('$code');}", null)
    }

    LaunchedEffect(vipAccent, webViewRef) {
        webViewRef?.evaluateJavascript("if(window.setAccentTheme){setAccentTheme('${vipAccent.jsKey}');}", null)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !desktopPreview,
                        onClick = { desktopPreview = false },
                        label = { Text(if (language == AppLanguage.AR) "موبايل" else "Mobile") },
                        leadingIcon = {
                            Icon(Icons.Filled.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("portal_mobile_mode")
                    )
                    FilterChip(
                        selected = desktopPreview,
                        onClick = { desktopPreview = true },
                        label = { Text(if (language == AppLanguage.AR) "ويب" else "Web") },
                        leadingIcon = {
                            Icon(Icons.Filled.Computer, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("portal_desktop_mode")
                    )
                    FilterChip(
                        selected = false,
                        onClick = onToggleLanguage,
                        label = { Text(if (language == AppLanguage.AR) "EN" else "عربي") },
                        leadingIcon = {
                            Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("portal_language_toggle")
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            webViewRef?.loadDataWithBaseURL(
                                BrandConstants.OFFICIAL_PORTAL_URL,
                                portalHtml,
                                "text/html",
                                "UTF-8",
                                null
                            )
                        },
                        modifier = Modifier.testTag("portal_reload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = if (language == AppLanguage.AR) "إعادة تحميل الموقع" else "Reload Portal",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = {
                            val summary = buildString {
                                appendLine(BrandConstants.PLATFORM_NAME)
                                appendLine("Official Website & Electronic Distribution Portal")
                                appendLine("Brand & Copyright: ${BrandConstants.BRAND_SIGNATURE}")
                                appendLine("Portal URL: ${BrandConstants.OFFICIAL_PORTAL_URL}")
                                appendLine("Verified Cairo Time: ${liveTime.cairoDate} ${liveTime.cairoTime}")
                                append("UTC: ${liveTime.utcIso}")
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, BrandConstants.PLATFORM_NAME)
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Web Portal"))
                        },
                        modifier = Modifier.testTag("portal_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = if (language == AppLanguage.AR) "مشاركة رابط الموقع" else "Share Web Portal",
                            tint = SovereignGold
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (desktopPreview) Modifier.fillMaxWidth() else Modifier.widthIn(max = 460.dp).fillMaxWidth()
                )
                .clip(RoundedCornerShape(18.dp)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            color = MaterialTheme.colorScheme.background
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        @Suppress("DEPRECATION")
                        settings.allowFileAccessFromFileURLs = false
                        @Suppress("DEPRECATION")
                        settings.allowUniversalAccessFromFileURLs = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        @Suppress("DEPRECATION")
                        settings.saveFormData = false
                        settings.setGeolocationEnabled(false)
                        settings.useWideViewPort = desktopPreview
                        settings.loadWithOverviewMode = desktopPreview
                        CookieManager.getInstance().setAcceptThirdPartyCookies(
                            this,
                            !privacySettings.zeroTrackerMode
                        )
                        addJavascriptInterface(
                            AlphaPortalBridge(
                                onLanguageChangedFromWeb = { newLang -> onSetLanguage(newLang) },
                                onAccentChangedFromWeb = { newAccent -> onSelectVipAccent(newAccent) },
                                onDownloadRequested = { filename, htmlContent ->
                                    pendingReceiptHtml = htmlContent
                                    saveWebReceiptLauncher.launch(filename)
                                },
                                onExportCalculatorPdf = { vCpu, ramGb, nvmeGb, ddos, seal, vatPercent, annual, clientName ->
                                    val estimate = HostingCatalog.estimateCustomCluster(vCpu, ramGb, nvmeGb, ddos, seal)
                                    val payload = PdfInvoiceExporter.buildCalculatorInvoicePayload(
                                        estimate = estimate,
                                        clientName = clientName,
                                        vatPercent = vatPercent,
                                        annualBilling = annual,
                                        redactPii = privacySettings.redactPiiOnExport
                                    )
                                    pendingPdfBytes = PdfInvoiceExporter.renderTaxInvoicePdf(payload)
                                    savePdfLauncher.launch("${payload.invoiceNumber}_Tax_Invoice.pdf")
                                },
                                onSaveApiFromWeb = { token, webhookUrl, secret ->
                                    onSaveEnterpriseConfig(
                                        enterpriseConfig.copy(
                                            apiToken = token,
                                            webhookUrl = webhookUrl,
                                            webhookSecret = secret
                                        )
                                    )
                                }
                            ),
                            "AlphaBridge"
                        )
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val target = request?.url ?: return true
                                val scheme = target.scheme?.lowercase().orEmpty()
                                // Block insecure http, file, javascript, or arbitrary custom schemes
                                return scheme != "https" || !target.host.equals(BrandConstants.OFFICIAL_DOMAIN, ignoreCase = true)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                val code = if (language == AppLanguage.AR) "ar" else "en"
                                view?.evaluateJavascript("if(window.setLanguage){setLanguage('$code');}", null)
                                view?.evaluateJavascript("if(window.setAccentTheme){setAccentTheme('${vipAccent.jsKey}');}", null)
                                view?.evaluateJavascript("if(window.setZeroTrackerState){setZeroTrackerState(${privacySettings.zeroTrackerMode});}", null)
                            }
                        }
                        loadDataWithBaseURL(
                            BrandConstants.OFFICIAL_PORTAL_URL,
                            portalHtml,
                            "text/html",
                            "UTF-8",
                            null
                        )
                        webViewRef = this
                    }
                },
                update = { view ->
                    view.settings.useWideViewPort = desktopPreview
                    view.settings.loadWithOverviewMode = desktopPreview
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("portal_webview")
            )
        }

        Surface(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, SovereignGold.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = BrandConstants.BRAND_SIGNATURE,
                    style = MaterialTheme.typography.labelSmall,
                    color = SovereignGold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${liveTime.cairoDate} ${liveTime.cairoTime} • ${BrandConstants.OFFICIAL_DOMAIN}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
