package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.AudienceSegment
import com.example.domain.BiText
import com.example.domain.BrandConstants
import com.example.domain.CryptoTimestampEngine
import com.example.domain.HostingCatalog
import com.example.domain.HostingPlan
import com.example.domain.PdfInvoiceExporter
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HostingCalculatorWidget(
    language: AppLanguage,
    onConfigureCustomPlan: (HostingPlan) -> Unit,
    modifier: Modifier = Modifier,
    redactPiiOnExport: Boolean = false,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current

    var vCpuSlider by remember { mutableFloatStateOf(8f) }
    var ramSlider by remember { mutableFloatStateOf(32f) }
    var nvmeSlider by remember { mutableFloatStateOf(500f) }
    var ddosEnabled by remember { mutableStateOf(true) }
    var antiTamperEnabled by remember { mutableStateOf(true) }
    var includeVat by remember { mutableStateOf(true) }
    var annualBilling by remember { mutableStateOf(false) }
    var orgName by remember { mutableStateOf("") }

    val vCpu = vCpuSlider.roundToInt().coerceIn(2, 64)
    val ramGb = ramSlider.roundToInt().coerceIn(4, 256)
    val nvmeGb = ((nvmeSlider / 50f).roundToInt() * 50).coerceIn(50, 4000)

    val estimate = remember(vCpu, ramGb, nvmeGb, ddosEnabled, antiTamperEnabled) {
        HostingCatalog.estimateCustomCluster(
            vCpu = vCpu,
            ramGb = ramGb,
            nvmeGb = nvmeGb,
            ddosShield = ddosEnabled,
            antiTamperSeal = antiTamperEnabled
        )
    }

    val vatRate = if (includeVat) 14.0 else 0.0
    val subtotal = if (annualBilling) estimate.annualUsd.toDouble() else estimate.monthlyUsd.toDouble()
    val totalWithTax = subtotal * (1.0 + vatRate / 100.0)

    var pendingPdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val bytes = pendingPdfBytes
        if (uri != null && bytes != null) {
            runCatching {
                val outStream = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Cannot open PDF destination stream")
                outStream.use { it.write(bytes) }
            }.onSuccess {
                onShowMessage(
                    if (language == AppLanguage.AR) "تم تصدير الفاتورة الضريبية بصيغة PDF بنجاح" else "Tax-compliant PDF invoice exported"
                )
            }.onFailure {
                onShowMessage(
                    if (language == AppLanguage.AR) "تعذر حفظ ملف الفاتورة PDF" else "Failed to export PDF invoice"
                )
            }
        }
        pendingPdfBytes = null
    }

    val extended = AlphaTheme.colors

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hosting_cost_calculator"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Filled.Calculate,
                        contentDescription = null,
                        tint = extended.goldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (language == AppLanguage.AR) "حاسبة تكلفة استضافة دوبامين" else "Dopamine Hosting Cost Calculator",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = estimate.recommendedTier.get(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = extended.goldAccent
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = String.format(Locale.US, "$%.2f", totalWithTax),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (annualBilling) {
                                if (language == AppLanguage.AR) "/ سنوياً شامل الضريبة" else "/ yr incl. tax"
                            } else {
                                if (language == AppLanguage.AR) "/ شهرياً شامل الضريبة" else "/ mo incl. tax"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = orgName,
                onValueChange = { orgName = it },
                label = { Text(if (language == AppLanguage.AR) "اسم الشركة / العميل للفاتورة PDF" else "Organization / Client Name for PDF Invoice") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calc_org_input")
            )

            SliderSpecRow(
                label = if (language == AppLanguage.AR) "المعالج (vCPU)" else "Compute Cores (vCPU)",
                valueText = "$vCpu vCPU",
                value = vCpuSlider,
                valueRange = 2f..64f,
                onValueChange = { vCpuSlider = it },
                tag = "slider_vcpu"
            )

            SliderSpecRow(
                label = if (language == AppLanguage.AR) "الذاكرة العشوائية (RAM)" else "Memory (DDR5/ECC RAM)",
                valueText = "$ramGb GB",
                value = ramSlider,
                valueRange = 4f..256f,
                onValueChange = { ramSlider = it },
                tag = "slider_ram"
            )

            SliderSpecRow(
                label = if (language == AppLanguage.AR) "تخزين Gen5 NVMe" else "Gen5 NVMe Storage",
                valueText = "$nvmeGb GB",
                value = nvmeSlider,
                valueRange = 50f..4000f,
                onValueChange = { nvmeSlider = it },
                tag = "slider_nvme"
            )

            ToggleSpecRow(
                label = if (language == AppLanguage.AR) "حماية Anycast Anti-DDoS 2.5 Tbps" else "2.5 Tbps Anycast Anti-DDoS",
                checked = ddosEnabled,
                onCheckedChange = { ddosEnabled = it },
                tag = "calc_ddos_switch"
            )
            ToggleSpecRow(
                label = if (language == AppLanguage.AR) "ختم التوثيق ومنع التلاعب SHA-256" else "SHA-256 Anti-Tamper Sealing",
                checked = antiTamperEnabled,
                onCheckedChange = { antiTamperEnabled = it },
                tag = "calc_seal_switch"
            )
            ToggleSpecRow(
                label = if (language == AppLanguage.AR) "تضمين ضريبة القيمة المضافة (14% VAT)" else "Include Egypt VAT Tax (14%)",
                checked = includeVat,
                onCheckedChange = { includeVat = it },
                tag = "calc_vat_switch"
            )
            ToggleSpecRow(
                label = if (language == AppLanguage.AR) "فوترة سنوية (خصم شهرين)" else "Annual Billing (2 Months Free)",
                checked = annualBilling,
                onCheckedChange = { annualBilling = it },
                tag = "calc_annual_switch"
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, extended.emeraldAccent.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (language == AppLanguage.AR) "الصافي: $${subtotal.toInt()} + ضريبة ${vatRate.toInt()}%" else "Subtotal: $${subtotal.toInt()} + ${vatRate.toInt()}% VAT",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.US, "$%.2f USD", totalWithTax),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = extended.emeraldAccent
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val segment = when {
                            vCpu >= 12 || ramGb >= 32 -> AudienceSegment.ENTERPRISE
                            vCpu >= 6 || ramGb >= 12 -> AudienceSegment.FREELANCER
                            else -> AudienceSegment.INDIVIDUAL
                        }
                        val customPlan = HostingPlan(
                            id = "custom_${vCpu}c_${ramGb}g_${nvmeGb}n",
                            name = BiText(
                                "عنقود مخصص ($vCpu vCPU / $ramGb GB)",
                                "Custom Cluster ($vCpu vCPU / $ramGb GB)"
                            ),
                            tagline = estimate.recommendedTier,
                            segment = segment,
                            monthlyPriceUsd = estimate.monthlyUsd,
                            cpuCores = "$vCpu vCPU",
                            ramGb = "$ramGb GB RAM",
                            storageNvme = "$nvmeGb GB NVMe",
                            bandwidth = "40 Gbps Edge",
                            slaPercent = "99.99%",
                            badge = BiText("مواصفات مخصصة", "Custom Build"),
                            highlights = emptyList()
                        )
                        onConfigureCustomPlan(customPlan)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("calc_order_custom_button"),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "طلب الباقة" else "Order",
                        maxLines = 1
                    )
                }

                Button(
                    onClick = {
                        val payload = PdfInvoiceExporter.buildCalculatorInvoicePayload(
                            estimate = estimate,
                            clientName = orgName.ifBlank { BrandConstants.BRAND_SIGNATURE },
                            vatPercent = vatRate,
                            annualBilling = annualBilling,
                            redactPii = redactPiiOnExport
                        )
                        pendingPdfBytes = PdfInvoiceExporter.renderTaxInvoicePdf(payload)
                        savePdfLauncher.launch(
                            CryptoTimestampEngine.sanitizeDownloadFilename(
                                "${payload.invoiceNumber}_Tax_Invoice.pdf",
                                "Tax_Invoice.pdf"
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1.15f)
                        .height(48.dp)
                        .testTag("calc_export_pdf_button"),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.goldAccent,
                        contentColor = extended.onGoldAccent
                    )
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "تصدير فاتورة PDF" else "Export PDF",
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleSpecRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun SliderSpecRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    tag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag),
            colors = SliderDefaults.colors(
                thumbColor = AlphaTheme.colors.goldAccent,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}
