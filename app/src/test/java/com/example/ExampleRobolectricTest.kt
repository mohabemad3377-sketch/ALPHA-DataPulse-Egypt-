package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.DomainStatus
import com.example.domain.DomainWhoisService
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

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
    fun `pdf invoice exporter generates valid tax compliant pdf bytes`() {
        val estimate = com.example.domain.HostingCatalog.estimateCustomCluster(
            vCpu = 16,
            ramGb = 64,
            nvmeGb = 1000,
            ddosShield = true,
            antiTamperSeal = true
        )
        val payload = com.example.domain.PdfInvoiceExporter.buildCalculatorInvoicePayload(
            estimate = estimate,
            clientName = "AboYoussefJokerEgypt 7.7",
            vatPercent = 14.0,
            annualBilling = false
        )
        assertEquals(estimate.monthlyUsd.toDouble(), payload.subtotalUsd, 0.01)
        assertEquals(payload.subtotalUsd * 1.14, payload.totalUsd, 0.01)

        val pdfBytes = com.example.domain.PdfInvoiceExporter.renderTaxInvoicePdf(payload)
        assertTrue("PDF byte array should be non-empty", pdfBytes.size > 100)
        val header = String(pdfBytes.copyOfRange(0, 5), Charsets.US_ASCII)
        assertEquals("%PDF-", header)
    }
}
