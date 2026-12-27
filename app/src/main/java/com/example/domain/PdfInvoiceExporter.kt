package com.example.domain

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.graphics.toColorInt
import com.example.data.local.HostingOrderEntity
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
    val regionCode: String
) {
    val vatAmountUsd: Double get() = subtotalUsd * (vatPercent / 100.0)
    val totalUsd: Double get() = subtotalUsd + vatAmountUsd
}

object PdfInvoiceExporter {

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
            if (estimate.antiTamperSeal) add("SHA-256 Anti-Tamper Seal")
        }.joinToString(" + ").ifBlank { "Standard SLA" }
        val resolvedClient = clientName.ifBlank { BrandConstants.BRAND_SIGNATURE }

        return TaxInvoicePayload(
            invoiceNumber = invNo,
            clientName = if (redactPii) maskClientName(resolvedClient) else resolvedClient,
            organizationTaxId = "EG-VAT-770-2026-ADP",
            lineTitle = "Dopamine Custom Cloud Estimate (${estimate.recommendedTier.en})",
            specSummary = "${estimate.vCpu} vCPU | ${estimate.ramGb} GB RAM | ${estimate.nvmeGb} GB NVMe | $addons",
            billingCycle = if (annualBilling) "Annual (2 Months Free)" else "Monthly",
            subtotalUsd = subtotal,
            vatPercent = vatPercent,
            regionCode = "EG-CAI-01 / Global Edge"
        )
    }

    fun buildOrderInvoicePayload(
        order: HostingOrderEntity,
        vatPercent: Double = 14.0,
        redactPii: Boolean = false
    ): TaxInvoicePayload {
        return TaxInvoicePayload(
            invoiceNumber = "INV-${order.orderRef}",
            clientName = if (redactPii) maskClientName(order.clientName) else order.clientName,
            organizationTaxId = "EG-VAT-770-2026-ADP",
            lineTitle = "${order.planTitle} (${order.segmentLabel})",
            specSummary = "Project/Domain: ${order.domainOrProject} | Node: ${order.regionCode}",
            billingCycle = order.billingCycle,
            subtotalUsd = order.totalPriceUsd.toDouble(),
            vatPercent = vatPercent,
            regionCode = order.regionCode
        )
    }

    fun renderTaxInvoicePdf(payload: TaxInvoicePayload): ByteArray {
        val now = CryptoTimestampEngine.captureNow()
        val sealDigest = CryptoTimestampEngine.sha256Hex(
            "${BrandConstants.PLATFORM_NAME}|${BrandConstants.BRAND_SIGNATURE}|${payload.invoiceNumber}|${payload.clientName}|${payload.totalUsd}|${now.utcIso}"
        )

        return try {
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            val bgPaint = Paint().apply { color = "#FFFFFF".toColorInt() }
            canvas.drawRect(0f, 0f, 595f, 842f, bgPaint)

            val headerPaint = Paint().apply { color = "#060C18".toColorInt() }
            canvas.drawRect(0f, 0f, 595f, 132f, headerPaint)

            val goldStripe = Paint().apply { color = "#F5B942".toColorInt() }
            canvas.drawRect(0f, 128f, 595f, 132f, goldStripe)

            val titlePaint = Paint().apply {
                color = "#22D3EE".toColorInt()
                textSize = 15f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            canvas.drawText(BrandConstants.PLATFORM_NAME, 36f, 44f, titlePaint)

            val subtitlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            canvas.drawText("TAX-COMPLIANT CLOUD INVOICE & ESTIMATE", 36f, 74f, subtitlePaint)

            val brandPaint = Paint().apply {
                color = "#F5B942".toColorInt()
                textSize = 11.5f
                typeface = Typeface.MONOSPACE
                isAntiAlias = true
            }
            canvas.drawText("Verified Rights & Anti-Tamper Seal: ${BrandConstants.BRAND_SIGNATURE}", 36f, 102f, brandPaint)

            val labelPaint = Paint().apply {
                color = "#475569".toColorInt()
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val valuePaint = Paint().apply {
                color = "#0F172A".toColorInt()
                textSize = 12f
                typeface = Typeface.DEFAULT
                isAntiAlias = true
            }
            val boldValuePaint = Paint().apply {
                color = "#0F172A".toColorInt()
                textSize = 12.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = "#CBD5E1".toColorInt()
                strokeWidth = 1f
            }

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
            canvas.drawText("${now.cairoDate} ${now.cairoTime}", 36f, y, valuePaint)
            canvas.drawText(now.utcIso, 320f, y, valuePaint)

            y += 24f
            canvas.drawLine(36f, y, 559f, y, linePaint)

            y += 24f
            val tableHeaderBg = Paint().apply { color = "#F1F5F9".toColorInt() }
            canvas.drawRect(36f, y - 16f, 559f, y + 10f, tableHeaderBg)
            canvas.drawText("SERVICE / CLUSTER SPECIFICATION", 44f, y, labelPaint)
            canvas.drawText("CYCLE", 370f, y, labelPaint)
            canvas.drawText("AMOUNT (USD)", 472f, y, labelPaint)

            y += 28f
            canvas.drawText(payload.lineTitle.take(55), 44f, y, boldValuePaint)
            canvas.drawText(payload.billingCycle.take(20), 370f, y, valuePaint)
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

            y += 28f
            canvas.drawText("Subtotal", 370f, y, valuePaint)
            canvas.drawText(String.format(Locale.US, "$%.2f", payload.subtotalUsd), 475f, y, valuePaint)

            y += 22f
            canvas.drawText(String.format(Locale.US, "Tax / VAT (%.1f%%)", payload.vatPercent), 370f, y, valuePaint)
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
            canvas.drawText("TOTAL DUE", 370f, y, totalPaint)
            canvas.drawText(String.format(Locale.US, "$%.2f", payload.totalUsd), 472f, y, totalPaint)

            y += 56f
            val sealBg = Paint().apply { color = "#0B1426".toColorInt() }
            canvas.drawRect(36f, y, 559f, y + 96f, sealBg)

            val sealHeader = Paint().apply {
                color = "#10B981".toColorInt()
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            canvas.drawText("SHA-256 ANTI-TAMPER INVOICE SEAL (${BrandConstants.BRAND_SIGNATURE})", 48f, y + 24f, sealHeader)

            val hashPaint = Paint().apply {
                color = "#E2E8F0".toColorInt()
                textSize = 9.5f
                typeface = Typeface.MONOSPACE
                isAntiAlias = true
            }
            canvas.drawText(sealDigest.take(48), 48f, y + 48f, hashPaint)
            canvas.drawText(sealDigest.drop(48), 48f, y + 64f, hashPaint)

            val footerPaint = Paint().apply {
                color = "#64748B".toColorInt()
                textSize = 9.5f
                isAntiAlias = true
            }
            canvas.drawText(
                "© 2026 ${BrandConstants.PLATFORM_NAME} • Electronic Distribution & Copyright: ${BrandConstants.BRAND_SIGNATURE}",
                36f,
                806f,
                footerPaint
            )

            pdf.finishPage(page)
            ByteArrayOutputStream().use { out ->
                pdf.writeTo(out)
                pdf.close()
                out.toByteArray()
            }
        } catch (_: Throwable) {
            renderFallbackPdf14(payload, now, sealDigest)
        }
    }

    private fun escapePdfText(text: String): String =
        text.replace(Regex("[^\\x20-\\x7E]"), "?")
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")

    private fun renderFallbackPdf14(
        payload: TaxInvoicePayload,
        now: LiveTimeSnapshot,
        sealDigest: String
    ): ByteArray {
        val lines = listOf(
            BrandConstants.PLATFORM_NAME,
            "TAX-COMPLIANT CLOUD INVOICE & ESTIMATE",
            "Brand & Copyright: ${BrandConstants.BRAND_SIGNATURE}",
            "Invoice: ${payload.invoiceNumber} | Tax ID: ${payload.organizationTaxId}",
            "Billed To: ${payload.clientName} | Node: ${payload.regionCode}",
            "Cairo (EET): ${now.cairoDate} ${now.cairoTime} | UTC: ${now.utcIso}",
            "Item: ${payload.lineTitle} (${payload.billingCycle})",
            "Specs: ${payload.specSummary}",
            String.format(Locale.US, "Subtotal: $%.2f | VAT (%.1f%%): $%.2f | TOTAL: $%.2f", payload.subtotalUsd, payload.vatPercent, payload.vatAmountUsd, payload.totalUsd),
            "SHA-256 Seal: $sealDigest"
        )
        val contentBuilder = StringBuilder("BT\n/F1 11 Tf\n40 780 Td\n18 TL\n")
        lines.forEachIndexed { index, line ->
            if (index > 0) contentBuilder.append("T*\n")
            contentBuilder.append("(${escapePdfText(line)}) Tj\n")
        }
        contentBuilder.append("ET")
        val content = contentBuilder.toString()

        val objects = listOf(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
            "4 0 obj\n<< /Length ${content.toByteArray(Charsets.US_ASCII).size} >>\nstream\n$content\nendstream\nendobj\n",
            "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n"
        )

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
