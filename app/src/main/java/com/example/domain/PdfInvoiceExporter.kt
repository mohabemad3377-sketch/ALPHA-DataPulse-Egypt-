package com.example.domain

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.graphics.toColorInt
import com.example.data.local.HostingOrderEntity
import com.example.data.local.MemberApplicationEntity
import com.example.data.local.MemberApprovalStatus
import com.example.data.local.TimestampCertificateEntity
import java.io.ByteArrayOutputStream
import java.util.Locale

data class TaxInvoicePayload(
    val invoiceNumber: String,
    val clientName: String,
    val organizationTaxId: String,
    val lineTitle: String,
    val specSummary: String,
    val billingCycle: String,
    val subtotalUsd: Double,
    val vatPercent: Double,
    val regionCode: String,
    val discountUsd: Double = 0.0,
    val signingAlgorithm: String = SigningAlgorithm.HYBRID_PQC_WOTS.id,
    val pqcPublicRoot: String = "",
    val cairoTimestamp: String = "",
    val utcTimestamp: String = ""
) {
    val netTaxableUsd: Double get() = (subtotalUsd - discountUsd).coerceAtLeast(0.0)
    val vatAmountUsd: Double get() = netTaxableUsd * (vatPercent / 100.0)
    val totalUsd: Double get() = netTaxableUsd + vatAmountUsd
}

data class EnterpriseBillingLineItem(
    val orderRef: String,
    val description: String,
    val domainOrProject: String,
    val regionCode: String,
    val billingCycle: String,
    val signingAlgorithm: String,
    val netUsd: Double,
    val vatUsd: Double,
    val totalUsd: Double,
    val cairoTimestamp: String
)

data class EnterpriseBillingStatement(
    val statementNumber: String,
    val organizationName: String,
    val operatorEmail: String,
    val organizationTaxId: String,
    val vatPercent: Double,
    val items: List<EnterpriseBillingLineItem>,
    val totalSubtotalUsd: Double,
    val totalVatUsd: Double,
    val grandTotalUsd: Double,
    val pqcSealedCount: Int,
    val cairoTimestamp: String,
    val utcTimestamp: String,
    val sha256LedgerDigest: String,
    val pqcPublicRoot: String
)

object PdfInvoiceExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val DEFAULT_TAX_REGISTRY_ID = "EG-VAT-770-2026-ADP"

    fun maskClientName(raw: String): String {
        val clean = raw.trim()
        if (clean.length <= 2) return "**"
        return "${clean.first()}***${clean.last()} [PII Redacted]"
    }

    fun buildCalculatorInvoicePayload(
        estimate: CustomCostEstimate,
        clientName: String,
        vatPercent: Double,
        annualBilling: Boolean,
        redactPii: Boolean = false
    ): TaxInvoicePayload {
        val now = CryptoTimestampEngine.captureNow()
        val invNo = "INV-ADP-${now.epochMillis % 900000L + 100000L}"
        val subtotal = if (annualBilling) estimate.annualUsd.toDouble() else estimate.monthlyUsd.toDouble()
        val addons = buildList {
            if (estimate.ddosShield) add("2.5 Tbps Anycast Anti-DDoS")
            if (estimate.antiTamperSeal) add("PQC + SHA-256 Anti-Tamper Seal")
        }.joinToString(" + ").ifBlank { "Standard SLA" }
        val resolvedClient = clientName.ifBlank { BrandConstants.BRAND_SIGNATURE }
        val hybrid = if (estimate.antiTamperSeal) {
            PqcCryptoEngine.signPayloadHybrid(
                "$invNo|$resolvedClient|$subtotal|${now.utcIso}",
                BrandConstants.BRAND_SIGNATURE
            ).pqcPublicKey
        } else ""

        return TaxInvoicePayload(
            invoiceNumber = invNo,
            clientName = if (redactPii) maskClientName(resolvedClient) else resolvedClient,
            organizationTaxId = DEFAULT_TAX_REGISTRY_ID,
            lineTitle = "Dopamine Custom Cloud Estimate (${estimate.recommendedTier.en})",
            specSummary = "${estimate.vCpu} vCPU | ${estimate.ramGb} GB RAM | ${estimate.nvmeGb} GB NVMe | $addons",
            billingCycle = if (annualBilling) "Annual (2 Months Free)" else "Monthly",
            subtotalUsd = subtotal,
            vatPercent = vatPercent,
            regionCode = "EG-CAI-01 / Global Edge",
            signingAlgorithm = if (estimate.antiTamperSeal) SigningAlgorithm.HYBRID_PQC_WOTS.id else SigningAlgorithm.SHA256_STANDARD.id,
            pqcPublicRoot = hybrid,
            cairoTimestamp = "${now.cairoDate} ${now.cairoTime}",
            utcTimestamp = now.utcIso
        )
    }

    fun buildOrderInvoicePayload(
        order: HostingOrderEntity,
        vatPercent: Double = 14.0,
        redactPii: Boolean = false
    ): TaxInvoicePayload {
        val domainSummary = if (redactPii) maskClientName(order.domainOrProject) else order.domainOrProject
        return TaxInvoicePayload(
            invoiceNumber = "INV-${order.orderRef}",
            clientName = if (redactPii) maskClientName(order.clientName) else order.clientName,
            organizationTaxId = DEFAULT_TAX_REGISTRY_ID,
            lineTitle = "${order.planTitle} (${order.segmentLabel})",
            specSummary = "Project/Domain: $domainSummary | Node: ${order.regionCode}",
            billingCycle = order.billingCycle,
            subtotalUsd = order.totalPriceUsd.toDouble(),
            vatPercent = vatPercent,
            regionCode = order.regionCode,
            signingAlgorithm = order.signingAlgorithm,
            pqcPublicRoot = order.pqcSeal,
            cairoTimestamp = order.cairoTime,
            utcTimestamp = order.utcTime
        )
    }

    fun buildEnterpriseBillingStatement(
        orders: List<HostingOrderEntity>,
        organizationName: String,
        operatorEmail: String? = null,
        vatPercent: Double = 14.0,
        redactPii: Boolean = false
    ): EnterpriseBillingStatement {
        val now = CryptoTimestampEngine.captureNow()
        val stmtNo = "STMT-ADP-${now.epochMillis % 900000L + 100000L}"
        val rawOrg = organizationName.ifBlank { BrandConstants.BRAND_SIGNATURE }
        val resolvedOrg = if (redactPii) maskClientName(rawOrg) else rawOrg

        val items = orders.map { ord ->
            val net = ord.totalPriceUsd.toDouble()
            val vat = net * (vatPercent / 100.0)
            EnterpriseBillingLineItem(
                orderRef = ord.orderRef,
                description = "${ord.planTitle} (${ord.segmentLabel})",
                domainOrProject = if (redactPii) maskClientName(ord.domainOrProject) else ord.domainOrProject,
                regionCode = ord.regionCode,
                billingCycle = ord.billingCycle,
                signingAlgorithm = ord.signingAlgorithm,
                netUsd = net,
                vatUsd = vat,
                totalUsd = net + vat,
                cairoTimestamp = ord.cairoTime
            )
        }

        val totalSub = items.sumOf { it.netUsd }
        val totalVat = items.sumOf { it.vatUsd }
        val grandTotal = totalSub + totalVat
        val pqcCount = orders.count { it.signingAlgorithm == SigningAlgorithm.HYBRID_PQC_WOTS.id || it.pqcSeal.isNotBlank() }

        val canonical = buildString {
            append(BrandConstants.PLATFORM_NAME).append('|')
            append(stmtNo).append('|')
            append(resolvedOrg).append('|')
            append(items.size).append('|')
            append(String.format(Locale.US, "%.2f", grandTotal)).append('|')
            append(now.utcIso)
        }
        val hybrid = PqcCryptoEngine.signPayloadHybrid(canonical, BrandConstants.BRAND_SIGNATURE)

        return EnterpriseBillingStatement(
            statementNumber = stmtNo,
            organizationName = resolvedOrg,
            operatorEmail = if (redactPii && !operatorEmail.isNullOrBlank()) maskClientName(operatorEmail) else operatorEmail.orEmpty(),
            organizationTaxId = DEFAULT_TAX_REGISTRY_ID,
            vatPercent = vatPercent,
            items = items,
            totalSubtotalUsd = totalSub,
            totalVatUsd = totalVat,
            grandTotalUsd = grandTotal,
            pqcSealedCount = pqcCount,
            cairoTimestamp = "${now.cairoDate} ${now.cairoTime}",
            utcTimestamp = now.utcIso,
            sha256LedgerDigest = hybrid.sha256Digest,
            pqcPublicRoot = hybrid.pqcPublicKey
        )
    }

    fun renderTaxInvoicePdf(payload: TaxInvoicePayload): ByteArray {
        val now = CryptoTimestampEngine.captureNow()
        val displayCairo = payload.cairoTimestamp.ifBlank { "${now.cairoDate} ${now.cairoTime}" }
        val displayUtc = payload.utcTimestamp.ifBlank { now.utcIso }
        val sealDigest = CryptoTimestampEngine.sha256Hex(
            "${BrandConstants.PLATFORM_NAME}|${BrandConstants.BRAND_SIGNATURE}|${payload.invoiceNumber}|${payload.clientName}|${payload.totalUsd}|$displayUtc"
        )

        return try {
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            val bgPaint = Paint().apply { color = "#FFFFFF".toColorInt() }
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

            drawObsidianHeader(
                canvas = canvas,
                title = "TAX-COMPLIANT CLOUD INVOICE & RECEIPT",
                badge = "Algo: ${payload.signingAlgorithm} | Verified Rights: ${BrandConstants.BRAND_SIGNATURE}"
            )

            val labelPaint = labelPaint()
            val valuePaint = valuePaint()
            val boldValuePaint = boldValuePaint()
            val linePaint = dividerPaint()

            var y = 166f
            canvas.drawText("INVOICE NUMBER", 36f, y, labelPaint)
            canvas.drawText("PLATFORM TAX REGISTRY ID", 320f, y, labelPaint)
            y += 16f
            canvas.drawText(payload.invoiceNumber, 36f, y, boldValuePaint)
            canvas.drawText(payload.organizationTaxId, 320f, y, boldValuePaint)

            y += 26f
            canvas.drawText("BILLED TO / ORGANIZATION", 36f, y, labelPaint)
            canvas.drawText("EDGE CLUSTER REGION", 320f, y, labelPaint)
            y += 16f
            canvas.drawText(payload.clientName.take(40), 36f, y, valuePaint)
            canvas.drawText(payload.regionCode, 320f, y, valuePaint)

            y += 26f
            canvas.drawText("CAIRO TIMESTAMP (AFRICA/CAIRO EET)", 36f, y, labelPaint)
            canvas.drawText("UTC ISO-8601 TIMESTAMP", 320f, y, labelPaint)
            y += 16f
            canvas.drawText(displayCairo, 36f, y, valuePaint)
            canvas.drawText(displayUtc, 320f, y, valuePaint)

            y += 24f
            canvas.drawLine(36f, y, 559f, y, linePaint)

            y += 24f
            val tableHeaderBg = Paint().apply { color = "#F1F5F9".toColorInt() }
            canvas.drawRect(36f, y - 16f, 559f, y + 10f, tableHeaderBg)
            canvas.drawText("SERVICE / CLUSTER SPECIFICATION", 44f, y, labelPaint)
            canvas.drawText("CYCLE", 365f, y, labelPaint)
            canvas.drawText("AMOUNT (USD)", 470f, y, labelPaint)

            y += 28f
            canvas.drawText(payload.lineTitle.take(46), 44f, y, boldValuePaint)
            canvas.drawText(payload.billingCycle.take(18), 365f, y, valuePaint)
            canvas.drawText(String.format(Locale.US, "$%.2f", payload.subtotalUsd), 475f, y, boldValuePaint)

            y += 18f
            val specPaint = Paint().apply {
                color = "#475569".toColorInt()
                textSize = 10.5f
                isAntiAlias = true
            }
            canvas.drawText(payload.specSummary.take(78), 44f, y, specPaint)

            y += 28f
            canvas.drawLine(36f, y, 559f, y, linePaint)

            y += 26f
            canvas.drawText("Subtotal", 365f, y, valuePaint)
            canvas.drawText(String.format(Locale.US, "$%.2f", payload.subtotalUsd), 475f, y, valuePaint)

            if (payload.discountUsd > 0.0) {
                y += 20f
                canvas.drawText("Enterprise Discount", 365f, y, valuePaint)
                canvas.drawText(String.format(Locale.US, "-$%.2f", payload.discountUsd), 475f, y, valuePaint)
            }

            y += 22f
            canvas.drawText(String.format(Locale.US, "Tax / VAT (%.1f%%)", payload.vatPercent), 365f, y, valuePaint)
            canvas.drawText(String.format(Locale.US, "$%.2f", payload.vatAmountUsd), 475f, y, valuePaint)

            y += 14f
            canvas.drawLine(365f, y, 559f, y, linePaint)

            y += 24f
            val totalPaint = Paint().apply {
                color = "#00677F".toColorInt()
                textSize = 15f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            canvas.drawText("TOTAL DUE", 365f, y, totalPaint)
            canvas.drawText(String.format(Locale.US, "$%.2f", payload.totalUsd), 472f, y, totalPaint)

            y += 48f
            drawSealBlock(
                canvas = canvas,
                topY = y,
                headerTitle = "${payload.signingAlgorithm} ANTI-TAMPER INVOICE SEAL (${BrandConstants.BRAND_SIGNATURE})",
                sha256 = sealDigest,
                pqcRoot = payload.pqcPublicRoot
            )

            drawFooter(canvas, pageNo = 1, totalPages = 1)

            pdf.finishPage(page)
            ByteArrayOutputStream().use { out ->
                pdf.writeTo(out)
                pdf.close()
                out.toByteArray()
            }
        } catch (_: Throwable) {
            renderFallbackPdfPages(
                listOf(
                    listOf(
                        BrandConstants.PLATFORM_NAME,
                        "TAX-COMPLIANT CLOUD INVOICE & RECEIPT",
                        "Brand & Copyright: ${BrandConstants.BRAND_SIGNATURE}",
                        "Invoice: ${payload.invoiceNumber} | Tax ID: ${payload.organizationTaxId}",
                        "Billed To: ${payload.clientName} | Node: ${payload.regionCode}",
                        "Cairo (EET): $displayCairo | UTC: $displayUtc",
                        "Item: ${payload.lineTitle} (${payload.billingCycle})",
                        "Specs: ${payload.specSummary}",
                        String.format(Locale.US, "Subtotal: $%.2f | VAT (%.1f%%): $%.2f | TOTAL: $%.2f", payload.netTaxableUsd, payload.vatPercent, payload.vatAmountUsd, payload.totalUsd),
                        "Algo: ${payload.signingAlgorithm} | SHA-256: $sealDigest",
                        if (payload.pqcPublicRoot.isNotBlank()) "PQC Root: ${payload.pqcPublicRoot}" else ""
                    ).filter { it.isNotBlank() }
                )
            )
        }
    }

    fun renderEnterpriseStatementPdf(statement: EnterpriseBillingStatement): ByteArray {
        val firstPageCapacity = 13
        val nextPageCapacity = 24
        val chunks = mutableListOf<List<EnterpriseBillingLineItem>>()
        if (statement.items.isEmpty()) {
            chunks.add(emptyList())
        } else {
            chunks.add(statement.items.take(firstPageCapacity))
            var idx = firstPageCapacity
            while (idx < statement.items.size) {
                chunks.add(statement.items.subList(idx, minOf(idx + nextPageCapacity, statement.items.size)))
                idx += nextPageCapacity
            }
        }
        val totalPages = chunks.size

        return try {
            val pdf = PdfDocument()
            val labelPaint = labelPaint()
            val valuePaint = valuePaint()
            val boldValuePaint = boldValuePaint()
            val linePaint = dividerPaint()
            val monoPaint = Paint().apply {
                color = "#0F172A".toColorInt()
                textSize = 9.5f
                typeface = Typeface.MONOSPACE
                isAntiAlias = true
            }

            chunks.forEachIndexed { pageIndex, rows ->
                val pageNo = pageIndex + 1
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNo).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas

                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), Paint().apply {
                    color = "#FFFFFF".toColorInt()
                })

                var y: Float
                if (pageNo == 1) {
                    drawObsidianHeader(
                        canvas = canvas,
                        title = "CONSOLIDATED ENTERPRISE TAX & BILLING STATEMENT",
                        badge = "Statement ${statement.statementNumber} • Tax ID ${statement.organizationTaxId}"
                    )
                    y = 158f
                    canvas.drawText("ACCOUNT / ORGANIZATION", 36f, y, labelPaint)
                    canvas.drawText("CAIRO EET / UTC TIMESTAMP", 320f, y, labelPaint)
                    y += 15f
                    canvas.drawText(statement.organizationName.take(38), 36f, y, boldValuePaint)
                    canvas.drawText("${statement.cairoTimestamp} | ${statement.utcTimestamp.take(19)}", 320f, y, valuePaint)

                    if (statement.operatorEmail.isNotBlank()) {
                        y += 15f
                        canvas.drawText("Operator: ${statement.operatorEmail}", 36f, y, valuePaint)
                    }

                    // KPI Summary Strip
                    y += 20f
                    val boxPaint = Paint().apply { color = "#F8FAFC".toColorInt() }
                    val borderBoxPaint = Paint().apply {
                        color = "#CBD5E1".toColorInt()
                        style = Paint.Style.STROKE
                        strokeWidth = 1f
                    }
                    val cardW = 124f
                    val kpis = listOf(
                        "ORDERS" to "${statement.items.size} (${statement.pqcSealedCount} PQC)",
                        "NET SUBTOTAL" to String.format(Locale.US, "$%.2f", statement.totalSubtotalUsd),
                        String.format(Locale.US, "VAT (%.0f%%)", statement.vatPercent) to String.format(Locale.US, "$%.2f", statement.totalVatUsd),
                        "TOTAL DUE" to String.format(Locale.US, "$%.2f", statement.grandTotalUsd)
                    )
                    kpis.forEachIndexed { kIdx, (kLabel, kVal) ->
                        val left = 36f + kIdx * (cardW + 9f)
                        canvas.drawRect(left, y, left + cardW, y + 48f, boxPaint)
                        canvas.drawRect(left, y, left + cardW, y + 48f, borderBoxPaint)
                        canvas.drawText(kLabel, left + 8f, y + 16f, labelPaint)
                        canvas.drawText(kVal, left + 8f, y + 36f, boldValuePaint)
                    }
                    y += 72f
                } else {
                    val miniHeader = Paint().apply { color = "#060C18".toColorInt() }
                    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 58f, miniHeader)
                    val titleP = Paint().apply {
                        color = "#F5B942".toColorInt()
                        textSize = 13f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        isAntiAlias = true
                    }
                    canvas.drawText(
                        "${BrandConstants.PLATFORM_NAME} — ${statement.statementNumber} (Cont.)",
                        36f,
                        36f,
                        titleP
                    )
                    y = 88f
                }

                // Table header
                canvas.drawRect(36f, y - 16f, 559f, y + 10f, Paint().apply { color = "#F1F5F9".toColorInt() })
                canvas.drawText("REF", 42f, y, labelPaint)
                canvas.drawText("PLAN & DOMAIN", 122f, y, labelPaint)
                canvas.drawText("NODE", 312f, y, labelPaint)
                canvas.drawText("NET", 374f, y, labelPaint)
                canvas.drawText("VAT", 434f, y, labelPaint)
                canvas.drawText("TOTAL", 495f, y, labelPaint)
                y += 22f

                if (rows.isEmpty()) {
                    canvas.drawText(
                        "No active hosting orders recorded in this period. Zero balance verified.",
                        42f,
                        y,
                        valuePaint
                    )
                    y += 24f
                } else {
                    rows.forEach { item ->
                        canvas.drawText(item.orderRef.take(12), 42f, y, monoPaint)
                        canvas.drawText("${item.description.take(22)} | ${item.domainOrProject.take(14)}", 122f, y, valuePaint)
                        canvas.drawText(item.regionCode.take(9), 312f, y, monoPaint)
                        canvas.drawText(String.format(Locale.US, "$%.2f", item.netUsd), 374f, y, valuePaint)
                        canvas.drawText(String.format(Locale.US, "$%.2f", item.vatUsd), 434f, y, valuePaint)
                        canvas.drawText(String.format(Locale.US, "$%.2f", item.totalUsd), 495f, y, boldValuePaint)
                        y += 10f
                        canvas.drawLine(36f, y, 559f, y, linePaint)
                        y += 18f
                    }
                }

                if (pageNo == totalPages) {
                    y += 8f
                    drawSealBlock(
                        canvas = canvas,
                        topY = y.coerceAtMost(664f),
                        headerTitle = "PQC-WOTS512 + SHA-256 ENTERPRISE LEDGER SEAL (${BrandConstants.BRAND_SIGNATURE})",
                        sha256 = statement.sha256LedgerDigest,
                        pqcRoot = statement.pqcPublicRoot
                    )
                }

                drawFooter(canvas, pageNo = pageNo, totalPages = totalPages)
                pdf.finishPage(page)
            }

            ByteArrayOutputStream().use { out ->
                pdf.writeTo(out)
                pdf.close()
                out.toByteArray()
            }
        } catch (_: Throwable) {
            val pagesText = chunks.mapIndexed { pageIdx, rows ->
                buildList {
                    add("${BrandConstants.PLATFORM_NAME} — ENTERPRISE BILLING STATEMENT (Page ${pageIdx + 1}/$totalPages)")
                    add("Statement: ${statement.statementNumber} | Tax ID: ${statement.organizationTaxId}")
                    add("Organization: ${statement.organizationName} | Signer: ${BrandConstants.BRAND_SIGNATURE}")
                    add("Cairo: ${statement.cairoTimestamp} | UTC: ${statement.utcTimestamp}")
                    add(String.format(Locale.US, "Subtotal: $%.2f | VAT (%.1f%%): $%.2f | GRAND TOTAL: $%.2f", statement.totalSubtotalUsd, statement.vatPercent, statement.totalVatUsd, statement.grandTotalUsd))
                    rows.forEach { item ->
                        add(String.format(Locale.US, "%s | %s (%s) | Net: $%.2f | VAT: $%.2f | Total: $%.2f", item.orderRef, item.description, item.regionCode, item.netUsd, item.vatUsd, item.totalUsd))
                    }
                    add("SHA-256 Ledger Digest: ${statement.sha256LedgerDigest}")
                    add("PQC Root: ${statement.pqcPublicRoot}")
                }
            }
            renderFallbackPdfPages(pagesText)
        }
    }

    fun renderCertificatePdf(
        cert: TimestampCertificateEntity,
        redactPii: Boolean = false
    ): ByteArray {
        val owner = if (redactPii) maskClientName(cert.ownerName) else cert.ownerName
        return try {
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), Paint().apply {
                color = "#FFFFFF".toColorInt()
            })

            drawObsidianHeader(
                canvas = canvas,
                title = "OFFICIAL ANTI-TAMPER & COPYRIGHT CERTIFICATE",
                badge = "${cert.certificateCode} • ${cert.signingAlgorithm} • ${cert.brandSignature}"
            )

            val labelPaint = labelPaint()
            val valuePaint = valuePaint()
            val boldValuePaint = boldValuePaint()
            val linePaint = dividerPaint()

            var y = 168f
            canvas.drawText("CERTIFICATE CODE", 36f, y, labelPaint)
            canvas.drawText("ASSET CATEGORY", 320f, y, labelPaint)
            y += 16f
            canvas.drawText(cert.certificateCode, 36f, y, boldValuePaint)
            canvas.drawText(cert.category, 320f, y, boldValuePaint)

            y += 28f
            canvas.drawText("PROJECT / DOCUMENT TITLE", 36f, y, labelPaint)
            y += 16f
            canvas.drawText(cert.projectTitle.take(64), 36f, y, boldValuePaint)

            y += 28f
            canvas.drawText("RIGHTS HOLDER / SIGNER", 36f, y, labelPaint)
            canvas.drawText("SIGNING ALGORITHM", 320f, y, labelPaint)
            y += 16f
            canvas.drawText(owner.take(40), 36f, y, valuePaint)
            canvas.drawText(cert.signingAlgorithm, 320f, y, valuePaint)

            y += 28f
            canvas.drawText("DISTRIBUTION URL / TARGET", 36f, y, labelPaint)
            y += 16f
            canvas.drawText(cert.resourceUrl.ifBlank { BrandConstants.OFFICIAL_PORTAL_URL }.take(74), 36f, y, valuePaint)

            y += 28f
            canvas.drawText("CAIRO TIMESTAMP (AFRICA/CAIRO EET)", 36f, y, labelPaint)
            canvas.drawText("UTC ISO-8601 TIMESTAMP", 320f, y, labelPaint)
            y += 16f
            canvas.drawText(cert.cairoTime, 36f, y, valuePaint)
            canvas.drawText(cert.utcTime, 320f, y, valuePaint)

            y += 26f
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 24f
            canvas.drawText("VERIFICATION NOTES", 36f, y, labelPaint)
            y += 16f
            canvas.drawText(cert.notes.ifBlank { "Cryptographically timestamped & tamper-locked." }.take(82), 36f, y, valuePaint)

            y += 42f
            drawSealBlock(
                canvas = canvas,
                topY = y,
                headerTitle = "${cert.signingAlgorithm} CERTIFICATE PROOF (${cert.brandSignature})",
                sha256 = cert.sha256Hash,
                pqcRoot = cert.pqcPublicKey
            )

            drawFooter(canvas, pageNo = 1, totalPages = 1)
            pdf.finishPage(page)
            ByteArrayOutputStream().use { out ->
                pdf.writeTo(out)
                pdf.close()
                out.toByteArray()
            }
        } catch (_: Throwable) {
            renderFallbackPdfPages(
                listOf(
                    listOf(
                        BrandConstants.PLATFORM_NAME,
                        "OFFICIAL ANTI-TAMPER & COPYRIGHT CERTIFICATE",
                        "Certificate: ${cert.certificateCode} | Brand: ${cert.brandSignature}",
                        "Title: ${cert.projectTitle} | Category: ${cert.category}",
                        "Owner: $owner | URL: ${cert.resourceUrl}",
                        "Cairo: ${cert.cairoTime} | UTC: ${cert.utcTime} | Epoch: ${cert.epochMillis}",
                        "Algo: ${cert.signingAlgorithm} | SHA-256: ${cert.sha256Hash}",
                        if (cert.pqcPublicKey.isNotBlank()) "PQC Public Root: ${cert.pqcPublicKey}" else ""
                    ).filter { it.isNotBlank() }
                )
            )
        }
    }

    fun renderMemberKycPdf(
        member: MemberApplicationEntity,
        redactPii: Boolean = false
    ): ByteArray {
        val maskedId = CryptoTimestampEngine.maskNationalId(member.nationalIdNumber)
        val displayName = if (redactPii) maskClientName(member.fullName) else member.fullName
        val displayOrg = if (redactPii) maskClientName(member.organizationOrRole) else member.organizationOrRole
        val displayEmail = if (redactPii) maskClientName(member.email) else member.email
        val displayPhone = if (redactPii) CryptoTimestampEngine.maskNationalId(member.phone) else member.phone
        val status = MemberApprovalStatus.fromId(member.approvalStatus)
        return try {
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), Paint().apply {
                color = "#FFFFFF".toColorInt()
            })

            drawObsidianHeader(
                canvas = canvas,
                title = "OFFICIAL MEMBER KYC & APPROVAL CERTIFICATE",
                badge = "${member.applicationCode} • STATUS: ${status.labelEn.uppercase(Locale.US)}"
            )

            val labelPaint = labelPaint()
            val valuePaint = valuePaint()
            val boldValuePaint = boldValuePaint()
            val linePaint = dividerPaint()

            var y = 166f
            canvas.drawText("APPLICANT LEGAL NAME", 36f, y, labelPaint)
            canvas.drawText("NATIONAL ID (MASKED PII)", 320f, y, labelPaint)
            y += 16f
            canvas.drawText(displayName.take(40), 36f, y, boldValuePaint)
            canvas.drawText(maskedId, 320f, y, boldValuePaint)

            y += 26f
            canvas.drawText("ORGANIZATION & TIER", 36f, y, labelPaint)
            canvas.drawText("CONTACT", 320f, y, labelPaint)
            y += 16f
            canvas.drawText("$displayOrg • ${member.requestedTier}".take(42), 36f, y, valuePaint)
            canvas.drawText("$displayEmail | $displayPhone".take(38), 320f, y, valuePaint)

            y += 26f
            canvas.drawText("FRONT ID PHOTO SHA-256", 36f, y, labelPaint)
            canvas.drawText("BACK ID PHOTO SHA-256", 320f, y, labelPaint)
            y += 16f
            canvas.drawText(member.frontIdPhotoSha256.take(28), 36f, y, valuePaint)
            canvas.drawText(member.backIdPhotoSha256.take(28), 320f, y, valuePaint)

            y += 26f
            canvas.drawText("REVIEWER E-SIGNATURE", 36f, y, labelPaint)
            canvas.drawText("SUBMISSION & REVIEW TIME (CAIRO)", 320f, y, labelPaint)
            y += 16f
            canvas.drawText(member.reviewerSignature.ifBlank { "Pending Developer Review" }, 36f, y, boldValuePaint)
            canvas.drawText(member.reviewedAtCairo.ifBlank { member.cairoTime }, 320f, y, valuePaint)

            y += 24f
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 22f
            canvas.drawText("REVIEW DECISION NOTES", 36f, y, labelPaint)
            y += 16f
            canvas.drawText(member.reviewerNote.ifBlank { member.notes.ifBlank { "Identity documents cryptographically hashed & logged." } }.take(80), 36f, y, valuePaint)

            y += 38f
            drawSealBlock(
                canvas = canvas,
                topY = y,
                headerTitle = "${member.signingAlgorithm} KYC MEDIA & RECORD SEAL (${BrandConstants.BRAND_SIGNATURE})",
                sha256 = member.sha256Seal,
                pqcRoot = member.pqcPublicKey
            )

            drawFooter(canvas, pageNo = 1, totalPages = 1)
            pdf.finishPage(page)
            ByteArrayOutputStream().use { out ->
                pdf.writeTo(out)
                pdf.close()
                out.toByteArray()
            }
        } catch (_: Throwable) {
            renderFallbackPdfPages(
                listOf(
                    listOf(
                        BrandConstants.PLATFORM_NAME,
                        "OFFICIAL MEMBER KYC & APPROVAL CERTIFICATE",
                        "Application: ${member.applicationCode} | Status: ${status.labelEn}",
                        "Applicant: $displayName | National ID: $maskedId",
                        "Tier: ${member.requestedTier} | Org: $displayOrg",
                        "Front ID SHA-256: ${member.frontIdPhotoSha256}",
                        "Back ID SHA-256: ${member.backIdPhotoSha256}",
                        "Signer: ${member.reviewerSignature.ifBlank { BrandConstants.BRAND_SIGNATURE }} | Cairo: ${member.reviewedAtCairo.ifBlank { member.cairoTime }}",
                        "Record SHA-256: ${member.sha256Seal}",
                        if (member.pqcPublicKey.isNotBlank()) "PQC Root: ${member.pqcPublicKey}" else ""
                    ).filter { it.isNotBlank() }
                )
            )
        }
    }

    private fun drawObsidianHeader(
        canvas: android.graphics.Canvas,
        title: String,
        badge: String
    ) {
        val headerPaint = Paint().apply { color = "#060C18".toColorInt() }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 132f, headerPaint)
        canvas.drawRect(0f, 128f, PAGE_WIDTH.toFloat(), 132f, Paint().apply { color = "#F5B942".toColorInt() })

        val titlePaint = Paint().apply {
            color = "#22D3EE".toColorInt()
            textSize = 14.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText(BrandConstants.PLATFORM_NAME, 36f, 42f, titlePaint)

        val subtitlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 16.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText(title.take(54), 36f, 74f, subtitlePaint)

        val brandPaint = Paint().apply {
            color = "#F5B942".toColorInt()
            textSize = 10.8f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }
        canvas.drawText(badge.take(72), 36f, 104f, brandPaint)
    }

    private fun drawSealBlock(
        canvas: android.graphics.Canvas,
        topY: Float,
        headerTitle: String,
        sha256: String,
        pqcRoot: String
    ) {
        val blockH = if (pqcRoot.isNotBlank()) 114f else 88f
        val sealBg = Paint().apply { color = "#0B1426".toColorInt() }
        canvas.drawRect(36f, topY, 559f, topY + blockH, sealBg)

        val sealHeader = Paint().apply {
            color = "#10B981".toColorInt()
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText(headerTitle.take(74), 48f, topY + 22f, sealHeader)

        val hashPaint = Paint().apply {
            color = "#E2E8F0".toColorInt()
            textSize = 9.2f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }
        canvas.drawText("SHA-256: ${sha256.take(52)}", 48f, topY + 44f, hashPaint)
        if (sha256.length > 52) {
            canvas.drawText("         ${sha256.drop(52)}", 48f, topY + 58f, hashPaint)
        }
        if (pqcRoot.isNotBlank()) {
            val pqcPaint = Paint().apply {
                color = "#F5B942".toColorInt()
                textSize = 8.8f
                typeface = Typeface.MONOSPACE
                isAntiAlias = true
            }
            canvas.drawText("PQC-WOTS512: ${pqcRoot.take(50)}", 48f, topY + 80f, pqcPaint)
            if (pqcRoot.length > 50) {
                canvas.drawText("             ${pqcRoot.drop(50).take(54)}", 48f, topY + 94f, pqcPaint)
            }
        }
    }

    private fun drawFooter(canvas: android.graphics.Canvas, pageNo: Int, totalPages: Int) {
        val footerPaint = Paint().apply {
            color = "#64748B".toColorInt()
            textSize = 9.2f
            isAntiAlias = true
        }
        canvas.drawText(
            "© 2026 ${BrandConstants.PLATFORM_NAME} • Rights: ${BrandConstants.BRAND_SIGNATURE}",
            36f,
            810f,
            footerPaint
        )
        canvas.drawText(
            "Page $pageNo of $totalPages",
            504f,
            810f,
            footerPaint
        )
    }

    private fun labelPaint() = Paint().apply {
        color = "#475569".toColorInt()
        textSize = 9.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
    }

    private fun valuePaint() = Paint().apply {
        color = "#0F172A".toColorInt()
        textSize = 11.2f
        typeface = Typeface.DEFAULT
        isAntiAlias = true
    }

    private fun boldValuePaint() = Paint().apply {
        color = "#0F172A".toColorInt()
        textSize = 11.8f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
    }

    private fun dividerPaint() = Paint().apply {
        color = "#CBD5E1".toColorInt()
        strokeWidth = 1f
    }

    private fun escapePdfText(text: String): String =
        text.replace(Regex("[^\\x20-\\x7E]"), "?")
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")

    private fun renderFallbackPdfPages(pagesLines: List<List<String>>): ByteArray {
        val objects = mutableListOf<String>()
        // Object 1 = Catalog, Object 2 = Pages, Object 3 = Font
        val fontObjId = 3
        val pageObjIds = mutableListOf<Int>()
        val nextIdStart = 4

        val pageBodies = mutableListOf<String>()
        pagesLines.forEachIndexed { idx, lines ->
            val pageObjId = nextIdStart + idx * 2
            val contentObjId = pageObjId + 1
            pageObjIds.add(pageObjId)

            val contentBuilder = StringBuilder("BT\n/F1 10 Tf\n36 788 Td\n15 TL\n")
            lines.forEachIndexed { lineIdx, line ->
                if (lineIdx > 0) contentBuilder.append("T*\n")
                contentBuilder.append("(${escapePdfText(line)}) Tj\n")
            }
            contentBuilder.append("ET")
            val content = contentBuilder.toString()

            pageBodies.add(
                "$pageObjId 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH $PAGE_HEIGHT] /Contents $contentObjId 0 R /Resources << /Font << /F1 $fontObjId 0 R >> >> >>\nendobj\n"
            )
            pageBodies.add(
                "$contentObjId 0 obj\n<< /Length ${content.toByteArray(Charsets.US_ASCII).size} >>\nstream\n$content\nendstream\nendobj\n"
            )
        }

        val kidsRef = pageObjIds.joinToString(" ") { "$it 0 R" }
        objects.add("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        objects.add("2 0 obj\n<< /Type /Pages /Kids [$kidsRef] /Count ${pageObjIds.size} >>\nendobj\n")
        objects.add("3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n")
        objects.addAll(pageBodies)

        val sb = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf<Int>()
        objects.forEach { obj ->
            offsets.add(sb.length)
            sb.append(obj)
        }
        val xrefStart = sb.length
        sb.append("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
        offsets.forEach { offset ->
            sb.append(String.format(Locale.US, "%010d 00000 n \n", offset))
        }
        sb.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF")
        return sb.toString().toByteArray(Charsets.US_ASCII)
    }
}
