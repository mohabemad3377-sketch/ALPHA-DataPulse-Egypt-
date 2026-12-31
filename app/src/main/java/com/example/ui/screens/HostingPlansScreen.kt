package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.HostingOrderEntity
import com.example.domain.AppLanguage
import com.example.domain.AudienceSegment
import com.example.domain.BrandConstants
import com.example.domain.CryptoTimestampEngine
import com.example.domain.HostingCatalog
import com.example.domain.HostingPlan
import com.example.domain.LiveTimeSnapshot
import com.example.domain.PdfInvoiceExporter
import com.example.domain.ReceiptFormatter
import com.example.domain.SigningAlgorithm
import com.example.ui.components.CopyrightSealFooterCard
import com.example.ui.components.HostingCalculatorWidget
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostingPlansScreen(
    language: AppLanguage,
    liveTime: LiveTimeSnapshot,
    selectedSegment: AudienceSegment,
    orders: List<HostingOrderEntity>,
    planForOrder: HostingPlan?,
    onSelectSegment: (AudienceSegment) -> Unit,
    onOpenOrderSheet: (HostingPlan) -> Unit,
    onDismissOrderSheet: () -> Unit,
    onSubmitOrder: (HostingPlan, String, String, String, Boolean, SigningAlgorithm) -> Unit,
    onDeleteOrder: (Int) -> Unit,
    modifier: Modifier = Modifier,
    prefilledDomain: String = "",
    redactPiiOnExport: Boolean = false,
    operatorName: String = BrandConstants.BRAND_SIGNATURE,
    operatorEmail: String? = null,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var pendingReceiptOrder by remember { mutableStateOf<HostingOrderEntity?>(null) }
    var pendingPdfOrder by remember { mutableStateOf<HostingOrderEntity?>(null) }
    var pendingStatementPdf by remember { mutableStateOf<ByteArray?>(null) }

    val saveStatementPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val bytes = pendingStatementPdf
        if (uri != null && bytes != null) {
            runCatching {
                val outStream = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Cannot open statement output stream")
                outStream.use { it.write(bytes) }
            }.onSuccess {
                onShowMessage(
                    if (language == AppLanguage.AR) "تم تصدير كشف الفوترة الضريبية الشامل (PDF)" else "Exported full Enterprise Tax Statement (PDF)"
                )
            }.onFailure {
                onShowMessage(
                    if (language == AppLanguage.AR) "تعذر تصدير كشف الفوترة PDF" else "Failed to export Enterprise Statement PDF"
                )
            }
        }
        pendingStatementPdf = null
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val order = pendingPdfOrder
        if (uri != null && order != null) {
            runCatching {
                val payload = PdfInvoiceExporter.buildOrderInvoicePayload(
                    order = order,
                    redactPii = redactPiiOnExport
                )
                val bytes = PdfInvoiceExporter.renderTaxInvoicePdf(payload)
                val outStream = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Cannot open output stream")
                outStream.use { it.write(bytes) }
            }.onSuccess {
                onShowMessage(
                    if (language == AppLanguage.AR) "تم حفظ الفاتورة الضريبية PDF بنجاح" else "Saved tax-compliant PDF invoice"
                )
            }.onFailure {
                onShowMessage(
                    if (language == AppLanguage.AR) "تعذر حفظ ملف الفاتورة PDF" else "Failed to save PDF invoice"
                )
            }
        }
        pendingPdfOrder = null
    }

    val saveReceiptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        val order = pendingReceiptOrder
        if (uri != null && order != null) {
            runCatching {
                val outStream = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Cannot open output stream")
                outStream.use { stream ->
                    stream.write(
                        ReceiptFormatter.buildOrderHtmlReceipt(order, redactPii = redactPiiOnExport)
                            .toByteArray(Charsets.UTF_8)
                    )
                }
            }.onSuccess {
                onShowMessage(
                    if (language == AppLanguage.AR) "تم حفظ إيصال الطلب الموثق بنجاح" else "Saved formatted order receipt"
                )
            }.onFailure {
                onShowMessage(
                    if (language == AppLanguage.AR) "تعذر حفظ إيصال الطلب" else "Failed to save order receipt"
                )
            }
        }
        pendingReceiptOrder = null
    }

    val filteredPlans = remember(selectedSegment) {
        if (selectedSegment == AudienceSegment.ALL) {
            HostingCatalog.plans
        } else {
            HostingCatalog.plans.filter { it.segment == selectedSegment }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .testTag("hosting_plans_lazy_column"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (language == AppLanguage.AR) "باقات استضافة دوبامين" else "Dopamine Hosting Tiers",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (language == AppLanguage.AR) {
                            "أفضل الباقات المصممة لجذب المنظمات الدولية والشركات والفريلانسرز والأفراد."
                        } else {
                            "Flagship cloud tiers tailored for international organizations, freelancers, and individuals."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                HostingCalculatorWidget(
                    language = language,
                    onConfigureCustomPlan = { customPlan -> onOpenOrderSheet(customPlan) },
                    redactPiiOnExport = redactPiiOnExport,
                    onShowMessage = onShowMessage
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AudienceSegment.entries) { seg ->
                        FilterChip(
                            selected = selectedSegment == seg,
                            onClick = { onSelectSegment(seg) },
                            label = { Text(seg.label.get(language)) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("segment_chip_${seg.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            items(filteredPlans, key = { it.id }) { plan ->
                HostingPlanCard(
                    plan = plan,
                    language = language,
                    onConfigure = { onOpenOrderSheet(plan) }
                )
            }

            item {
                val statementPreview = remember(orders, operatorName, operatorEmail, redactPiiOnExport) {
                    PdfInvoiceExporter.buildEnterpriseBillingStatement(
                        orders = orders,
                        organizationName = operatorName.ifBlank { BrandConstants.BRAND_SIGNATURE },
                        operatorEmail = operatorEmail,
                        vatPercent = 14.0,
                        redactPii = redactPiiOnExport
                    )
                }
                val extended = AlphaTheme.colors
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("enterprise_billing_ledger_card"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (language == AppLanguage.AR) {
                                        "سجل الفوترة الضريبية الشامل للمؤسسات"
                                    } else {
                                        "Enterprise Billing & Tax Ledger (PDF)"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (language == AppLanguage.AR) {
                                        "عدد الطلبات: ${statementPreview.items.size} • الصافي: $${String.format(java.util.Locale.US, "%.2f", statementPreview.totalSubtotalUsd)} • الإجمالي بـ 14% ضريبة: $${String.format(java.util.Locale.US, "%.2f", statementPreview.grandTotalUsd)}"
                                    } else {
                                        "Orders: ${statementPreview.items.size} • Net: $${String.format(java.util.Locale.US, "%.2f", statementPreview.totalSubtotalUsd)} • Total incl. 14% VAT: $${String.format(java.util.Locale.US, "%.2f", statementPreview.grandTotalUsd)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = {
                                pendingStatementPdf = PdfInvoiceExporter.renderEnterpriseStatementPdf(statementPreview)
                                saveStatementPdfLauncher.launch(
                                    CryptoTimestampEngine.sanitizeDownloadFilename(
                                        "${statementPreview.statementNumber}_Enterprise_Tax_Statement.pdf",
                                        "Enterprise_Tax_Statement.pdf"
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("export_enterprise_statement_pdf"),
                            shape = MaterialTheme.shapes.small,
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = extended.goldAccent,
                                contentColor = extended.onGoldAccent
                            )
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (language == AppLanguage.AR) {
                                    "تصدير كشف الحساب والفاتورة الضريبية PDF"
                                } else {
                                    "Export Full Tax Statement PDF"
                                }
                            )
                        }
                    }
                }
            }

            if (orders.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "طلبات الاستضافة الموثقة" else "Sealed Hosting Orders",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                items(orders, key = { it.id }) { order ->
                    OrderReceiptCard(
                        order = order,
                        language = language,
                        onDownload = {
                            pendingReceiptOrder = order
                            saveReceiptLauncher.launch(
                                CryptoTimestampEngine.sanitizeDownloadFilename(
                                    "${order.orderRef}_AlphaDataPulse_Receipt.html",
                                    "AlphaDataPulse_Receipt.html"
                                )
                            )
                        },
                        onDownloadPdf = {
                            pendingPdfOrder = order
                            savePdfLauncher.launch(
                                CryptoTimestampEngine.sanitizeDownloadFilename(
                                    "INV_${order.orderRef}_AlphaDataPulse.pdf",
                                    "AlphaDataPulse_Invoice.pdf"
                                )
                            )
                        },
                        onShare = {
                            val clientText = if (redactPiiOnExport) PdfInvoiceExporter.maskClientName(order.clientName) else order.clientName
                            val domainText = if (redactPiiOnExport) PdfInvoiceExporter.maskClientName(order.domainOrProject) else order.domainOrProject
                            val shareText = buildString {
                                appendLine(BrandConstants.PLATFORM_NAME)
                                appendLine("Brand & Rights: ${BrandConstants.BRAND_SIGNATURE}")
                                appendLine("Order Ref: ${order.orderRef}")
                                appendLine("Plan: ${order.planTitle} (${order.segmentLabel})")
                                appendLine("Client: $clientText")
                                appendLine("Domain/Project: $domainText")
                                appendLine("Node: ${order.regionCode} | Cycle: ${order.billingCycle} | $${order.totalPriceUsd}")
                                appendLine("Signing Profile: ${order.signingAlgorithm}")
                                appendLine("Cairo Time: ${order.cairoTime}")
                                appendLine("UTC Time: ${order.utcTime}")
                                appendLine("SHA-256 Seal: ${order.sha256Seal}")
                                if (order.pqcSeal.isNotBlank()) {
                                    append("PQC-WOTS512 Root: ${order.pqcSeal}")
                                }
                            }
                            runCatching {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "${order.orderRef} - ${BrandConstants.PLATFORM_NAME}")
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Hosting Receipt"))
                            }.onFailure {
                                onShowMessage(if (language == AppLanguage.AR) "لا يوجد تطبيق مشاركة متاح" else "No share app available")
                            }
                        },
                        onDelete = { onDeleteOrder(order.id) }
                    )
                }
            }

            item {
                CopyrightSealFooterCard(language = language, liveTime = liveTime)
            }
        }
    }

    if (planForOrder != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissOrderSheet,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            OrderConfiguratorSheet(
                plan = planForOrder,
                language = language,
                initialDomain = prefilledDomain,
                onSubmit = { client, domain, region, annual, algo ->
                    onSubmitOrder(planForOrder, client, domain, region, annual, algo)
                }
            )
        }
    }
}

@Composable
private fun HostingPlanCard(
    plan: HostingPlan,
    language: AppLanguage,
    onConfigure: () -> Unit
) {
    val extended = AlphaTheme.colors
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (plan.isFlagship) 1.5.dp else 1.dp,
            color = if (plan.isFlagship) extended.goldAccent.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = extended.goldContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (plan.isFlagship) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = extended.goldAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = plan.badge.get(language),
                                style = MaterialTheme.typography.labelMedium,
                                color = extended.goldAccent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = plan.name.get(language),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = plan.tagline.get(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$${plan.monthlyPriceUsd}",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (language == AppLanguage.AR) "/ شهرياً" else "/ month",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SpecChip(plan.cpuCores, Modifier.weight(1f))
                SpecChip(plan.ramGb, Modifier.weight(1f))
                SpecChip(plan.storageNvme, Modifier.weight(1f))
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                plan.highlights.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = extended.emeraldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = item.get(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Button(
                onClick = onConfigure,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("order_plan_${plan.id}"),
                shape = MaterialTheme.shapes.small
            ) {
                Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (language == AppLanguage.AR) "طلب وتوثيق الباقة" else "Configure & Seal Plan"
                )
            }
        }
    }
}

@Composable
private fun SpecChip(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OrderConfiguratorSheet(
    plan: HostingPlan,
    language: AppLanguage,
    initialDomain: String = "",
    onSubmit: (String, String, String, Boolean, SigningAlgorithm) -> Unit
) {
    var clientName by remember { mutableStateOf("") }
    var domainOrProject by remember(initialDomain) { mutableStateOf(initialDomain) }
    var selectedRegion by remember { mutableStateOf(HostingCatalog.nodes.first().code) }
    var annualBilling by remember { mutableStateOf(false) }
    var pqcHybridEnabled by remember { mutableStateOf(true) }

    val computedPrice = if (annualBilling) plan.monthlyPriceUsd * 10 else plan.monthlyPriceUsd

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = plan.name.get(language),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "${BrandConstants.PLATFORM_NAME} • ${BrandConstants.BRAND_SIGNATURE}",
            style = MaterialTheme.typography.labelSmall,
            color = AlphaTheme.colors.goldAccent
        )

        OutlinedTextField(
            value = clientName,
            onValueChange = { clientName = it },
            label = { Text(if (language == AppLanguage.AR) "اسم العميل / المؤسسة" else "Client / Organization Name") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("order_client_input")
        )

        OutlinedTextField(
            value = domainOrProject,
            onValueChange = { domainOrProject = it },
            label = { Text(if (language == AppLanguage.AR) "النطاق أو اسم المشروع (مثال: mycorp.eg)" else "Domain or Project (e.g. mycorp.eg)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("order_domain_input")
        )

        Text(
            text = if (language == AppLanguage.AR) "اختر عقدة مركز البيانات" else "Select Data Center Node",
            style = MaterialTheme.typography.labelLarge
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(HostingCatalog.nodes) { node ->
                FilterChip(
                    selected = selectedRegion == node.code,
                    onClick = { selectedRegion = node.code },
                    label = { Text("${node.code} (${node.latencyMs}ms)") },
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (language == AppLanguage.AR) "دفع سنوي (وفر شهرين مجاناً)" else "Annual Billing (2 Months Free)",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "$$computedPrice USD",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Switch(
                checked = annualBilling,
                onCheckedChange = { annualBilling = it }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (language == AppLanguage.AR) "ختم هجين مقاوم للكم (SHA-256 + PQC)" else "Quantum-Resistant Hybrid Seal (SHA-256 + PQC)",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = pqcHybridEnabled,
                onCheckedChange = { pqcHybridEnabled = it },
                modifier = Modifier.testTag("order_pqc_switch")
            )
        }

        Button(
            onClick = {
                val safeClient = clientName.ifBlank { BrandConstants.BRAND_SIGNATURE }
                val safeDomain = domainOrProject.ifBlank { "dopamine-node.alphadatapulse.eg" }
                val algo = if (pqcHybridEnabled) SigningAlgorithm.HYBRID_PQC_WOTS else SigningAlgorithm.SHA256_STANDARD
                onSubmit(safeClient, safeDomain, selectedRegion, annualBilling, algo)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("confirm_order_button")
        ) {
            Text(
                text = if (language == AppLanguage.AR) "تأكيد وإصدار ختم التوثيق" else "Confirm & Issue Sealed Order"
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun OrderReceiptCard(
    order: HostingOrderEntity,
    language: AppLanguage,
    onDownload: () -> Unit,
    onDownloadPdf: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val extended = AlphaTheme.colors
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, extended.emeraldAccent.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = extended.emeraldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${order.orderRef} • ${order.planTitle}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row {
                    IconButton(
                        onClick = onDownloadPdf,
                        modifier = Modifier.testTag("order_pdf_${order.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = if (language == AppLanguage.AR) "تصدير فاتورة PDF" else "Export PDF Invoice",
                            tint = extended.goldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDownload) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = if (language == AppLanguage.AR) "تحميل الإيصال" else "Download Receipt",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = if (language == AppLanguage.AR) "مشاركة" else "Share",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = if (language == AppLanguage.AR) "حذف" else "Delete",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Text(
                text = "${order.clientName} — ${order.domainOrProject} (${order.regionCode}) • $${order.totalPriceUsd}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Cairo: ${order.cairoTime} | UTC: ${order.utcTime}",
                style = MaterialTheme.typography.labelSmall,
                color = extended.goldAccent
            )
            Text(
                text = "Algo: ${order.signingAlgorithm} | SHA-256: ${order.sha256Seal}",
                style = MaterialTheme.typography.labelSmall,
                color = extended.emeraldAccent
            )
            if (order.pqcSeal.isNotBlank()) {
                Text(
                    text = "PQC Root: ${order.pqcSeal.take(28)}...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
