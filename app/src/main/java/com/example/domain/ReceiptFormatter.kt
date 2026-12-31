package com.example.domain

import com.example.data.local.HostingOrderEntity
import com.example.data.local.MemberApplicationEntity
import com.example.data.local.TimestampCertificateEntity

object ReceiptFormatter {

    private fun escapeHtml(text: String): String =
        text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

    fun buildCertificateHtmlReceipt(
        cert: TimestampCertificateEntity,
        redactPii: Boolean = false
    ): String {
        val title = escapeHtml(cert.projectTitle)
        val rawOwner = if (redactPii) PdfInvoiceExporter.maskClientName(cert.ownerName) else cert.ownerName
        val owner = escapeHtml(rawOwner)
        val category = escapeHtml(cert.category)
        val url = escapeHtml(cert.resourceUrl.ifBlank { BrandConstants.OFFICIAL_PORTAL_URL })
        val notes = escapeHtml(cert.notes.ifBlank { "Official tamper-proof documentation & copyright record." })
        val code = escapeHtml(cert.certificateCode)

        return """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>$code — ${BrandConstants.PLATFORM_NAME}</title>
  <style>
    body {
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
      background: #060C18;
      color: #F1F5F9;
      margin: 0;
      padding: 32px 16px;
    }
    .sheet {
      max-width: 760px;
      margin: 0 auto;
      background: #0B1426;
      border: 1px solid #1E3256;
      border-radius: 20px;
      overflow: hidden;
      box-shadow: 0 24px 60px rgba(0, 0, 0, 0.55);
    }
    .header {
      background: linear-gradient(135deg, #0E1F3D, #071124);
      border-bottom: 2px solid #F5B942;
      padding: 26px 28px;
    }
    .platform {
      color: #22D3EE;
      font-size: 13px;
      font-weight: 800;
      letter-spacing: 1.2px;
      text-transform: uppercase;
    }
    .title {
      margin: 8px 0 6px;
      font-size: 22px;
      font-weight: 800;
      color: #FFFFFF;
    }
    .brand-pill {
      display: inline-block;
      margin-top: 6px;
      padding: 5px 12px;
      border-radius: 999px;
      background: rgba(245, 185, 66, 0.16);
      border: 1px solid #F5B942;
      color: #F5B942;
      font-family: monospace;
      font-size: 12px;
      font-weight: 700;
    }
    .body {
      padding: 24px 28px;
    }
    .grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
      gap: 14px;
      margin-bottom: 20px;
    }
    .field {
      background: #111D35;
      border: 1px solid #1E3256;
      border-radius: 12px;
      padding: 12px 14px;
    }
    .label {
      font-size: 11px;
      color: #94A3B8;
      text-transform: uppercase;
      letter-spacing: 0.6px;
      margin-bottom: 4px;
    }
    .value {
      font-size: 14px;
      font-weight: 600;
      color: #F8FAFC;
      word-break: break-word;
    }
    .seal-box {
      background: #060C18;
      border: 1px dashed #10B981;
      border-radius: 14px;
      padding: 16px;
      margin-top: 12px;
    }
    .seal-title {
      color: #10B981;
      font-size: 12px;
      font-weight: 700;
      letter-spacing: 0.8px;
      margin-bottom: 6px;
    }
    .hash {
      font-family: monospace;
      font-size: 13px;
      color: #34D399;
      word-break: break-all;
      line-height: 1.5;
    }
    .footer {
      border-top: 1px solid #1E3256;
      padding: 16px 28px;
      font-size: 12px;
      color: #94A3B8;
      display: flex;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: 8px;
    }
  </style>
</head>
<body>
  <article class="sheet">
    <header class="header">
      <div class="platform">${escapeHtml(cert.platformName)}</div>
      <h1 class="title">Tamper-Proof Timestamp &amp; Copyright Verification Receipt</h1>
      <div class="brand-pill">Verified Branding &amp; Rights: ${escapeHtml(cert.brandSignature)} • $code</div>
    </header>
    <section class="body">
      <div class="grid">
        <div class="field"><div class="label">Project / Document Title</div><div class="value">$title</div></div>
        <div class="field"><div class="label">Rights Holder / Owner</div><div class="value">$owner</div></div>
        <div class="field"><div class="label">Asset Category</div><div class="value">$category</div></div>
        <div class="field"><div class="label">Electronic Distribution URL</div><div class="value">$url</div></div>
        <div class="field"><div class="label">Cairo Time (Africa/Cairo EET)</div><div class="value">${escapeHtml(cert.cairoTime)}</div></div>
        <div class="field"><div class="label">Synchronized UTC Time</div><div class="value">${escapeHtml(cert.utcTime)} (Epoch: ${cert.epochMillis})</div></div>
      </div>
      <div class="field">
        <div class="label">Documentation &amp; Integrity Notes</div>
        <div class="value">$notes</div>
      </div>
      <div class="seal-box">
        <div class="seal-title">CRYPTOGRAPHIC SEAL (${escapeHtml(cert.signingAlgorithm)})</div>
        <div class="hash">SHA-256: ${escapeHtml(cert.sha256Hash)}</div>
        ${if (cert.pqcPublicKey.isNotBlank()) """
        <div style="margin-top:10px;border-top:1px dashed #1E3256;padding-top:10px;">
          <div class="seal-title" style="color:#F5B942;">QUANTUM-RESISTANT PQC WOTS+-SHA512 PUBLIC KEY ROOT</div>
          <div class="hash" style="color:#FDE68A;">${escapeHtml(cert.pqcPublicKey)}</div>
          <div class="seal-title" style="color:#22D3EE;margin-top:8px;">PQC SIGNATURE VECTOR (${cert.pqcSignature.length / 2} BYTES)</div>
          <div class="hash" style="color:#67E8F9;font-size:11px;">${escapeHtml(cert.pqcSignature)}</div>
        </div>
        """.trimIndent() else ""}
      </div>
    </section>
    <footer class="footer">
      <span>© 2026 ${escapeHtml(cert.platformName)}</span>
      <span style="color:#F5B942;font-weight:700;">${escapeHtml(cert.brandSignature)}</span>
    </footer>
  </article>
</body>
</html>
        """.trimIndent()
    }

    fun buildOrderHtmlReceipt(
        order: HostingOrderEntity,
        redactPii: Boolean = false
    ): String {
        val ref = escapeHtml(order.orderRef)
        val clientDisplay = escapeHtml(if (redactPii) PdfInvoiceExporter.maskClientName(order.clientName) else order.clientName)
        val domainDisplay = escapeHtml(if (redactPii) PdfInvoiceExporter.maskClientName(order.domainOrProject) else order.domainOrProject)
        return """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <title>$ref — ${BrandConstants.PLATFORM_NAME}</title>
  <style>
    body { font-family: sans-serif; background: #060C18; color: #F1F5F9; padding: 28px 16px; }
    .card { max-width: 700px; margin: 0 auto; background: #0B1426; border: 1px solid #1E3256; border-radius: 18px; padding: 24px; }
    .top { border-bottom: 2px solid #22D3EE; padding-bottom: 14px; margin-bottom: 16px; }
    .brand { color: #F5B942; font-family: monospace; font-size: 12px; font-weight: 700; }
    .row { display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px solid #1E3256; font-size: 14px; }
    .seal { margin-top: 16px; background: #060C18; border: 1px dashed #10B981; border-radius: 12px; padding: 14px; font-family: monospace; font-size: 12px; color: #34D399; word-break: break-all; }
  </style>
</head>
<body>
  <div class="card">
    <div class="top">
      <div style="color:#22D3EE;font-weight:800;font-size:13px;">${BrandConstants.PLATFORM_NAME}</div>
      <h2 style="margin:6px 0;">Dopamine Hosting Order Receipt — $ref</h2>
      <div class="brand">Verified Branding: ${BrandConstants.BRAND_SIGNATURE}</div>
    </div>
    <div class="row"><span>Plan</span><strong>${escapeHtml(order.planTitle)} (${escapeHtml(order.segmentLabel)})</strong></div>
    <div class="row"><span>Client / Organization</span><strong>$clientDisplay</strong></div>
    <div class="row"><span>Domain / Project</span><strong>$domainDisplay</strong></div>
    <div class="row"><span>Edge Node</span><strong>${escapeHtml(order.regionCode)}</strong></div>
    <div class="row"><span>Billing &amp; Total</span><strong>${escapeHtml(order.billingCycle)} — $${order.totalPriceUsd} USD</strong></div>
    <div class="row"><span>Signing Profile</span><strong>${escapeHtml(order.signingAlgorithm)}</strong></div>
    <div class="row"><span>Cairo Time (EET)</span><strong>${escapeHtml(order.cairoTime)}</strong></div>
    <div class="row"><span>UTC Time</span><strong>${escapeHtml(order.utcTime)}</strong></div>
    <div class="seal">
      SHA-256 ANTI-TAMPER SEAL: ${escapeHtml(order.sha256Seal)}
      ${if (order.pqcSeal.isNotBlank()) "<br/><br/><span style='color:#F5B942;'>PQC WOTS+-SHA512 PUBLIC ROOT:</span> ${escapeHtml(order.pqcSeal)}" else ""}
    </div>
  </div>
</body>
</html>
        """.trimIndent()
    }

    fun buildMemberMembershipHtmlReceipt(
        member: MemberApplicationEntity,
        redactPii: Boolean = false
    ): String {
        val code = escapeHtml(member.applicationCode)
        val statusColor = when (member.approvalStatus) {
            "APPROVED" -> "#10B981"
            "REJECTED" -> "#F43F5E"
            "UNDER_REVIEW" -> "#22D3EE"
            else -> "#F5B942"
        }
        val maskedNid = escapeHtml(CryptoTimestampEngine.maskNationalId(member.nationalIdNumber))
        val nameDisplay = escapeHtml(if (redactPii) PdfInvoiceExporter.maskClientName(member.fullName) else member.fullName)
        val emailDisplay = escapeHtml(if (redactPii) PdfInvoiceExporter.maskClientName(member.email) else member.email)
        val phoneDisplay = escapeHtml(if (redactPii) CryptoTimestampEngine.maskNationalId(member.phone) else member.phone)
        val orgDisplay = escapeHtml(if (redactPii) PdfInvoiceExporter.maskClientName(member.organizationOrRole) else member.organizationOrRole)
        val reviewerSig = escapeHtml(member.reviewerSignature.ifBlank { BrandConstants.BRAND_SIGNATURE })
        val reviewNote = escapeHtml(member.reviewerNote.ifBlank { "Verified by Developer Operations Board" })
        val reviewCairo = escapeHtml(member.reviewedAtCairo.ifBlank { member.cairoTime })
        val reviewUtc = escapeHtml(member.reviewedAtUtc.ifBlank { member.utcTime })
        return """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <title>$code — ${BrandConstants.PLATFORM_NAME}</title>
  <style>
    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; background: #060C18; color: #F1F5F9; padding: 28px 16px; }
    .card { max-width: 760px; margin: 0 auto; background: #0B1426; border: 1px solid #1E3256; border-radius: 18px; padding: 24px; }
    .top { border-bottom: 2px solid #F5B942; padding-bottom: 14px; margin-bottom: 16px; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 10px; }
    .badge { padding: 6px 12px; border-radius: 999px; font-family: monospace; font-weight: 800; font-size: 12px; border: 1px solid $statusColor; color: $statusColor; }
    .row { display: flex; justify-content: space-between; gap: 12px; padding: 8px 0; border-bottom: 1px solid #1E3256; font-size: 13.5px; }
    .seal { margin-top: 16px; background: #060C18; border: 1px dashed #10B981; border-radius: 12px; padding: 14px; font-family: monospace; font-size: 11.5px; color: #34D399; word-break: break-all; }
  </style>
</head>
<body>
  <div class="card">
    <div class="top">
      <div>
        <div style="color:#22D3EE;font-weight:800;font-size:13px;">${BrandConstants.PLATFORM_NAME}</div>
        <h2 style="margin:6px 0;">Member KYC &amp; Developer Approval Record — $code</h2>
        <div style="color:#F5B942;font-family:monospace;font-size:12px;">Official E-Signature: ${BrandConstants.BRAND_SIGNATURE}</div>
      </div>
      <span class="badge">${escapeHtml(member.approvalStatus)}</span>
    </div>
    <div class="row"><span>Applicant Name</span><strong>$nameDisplay</strong></div>
    <div class="row"><span>National ID (Masked)</span><strong>$maskedNid</strong></div>
    <div class="row"><span>Email / Phone</span><strong>$emailDisplay • $phoneDisplay</strong></div>
    <div class="row"><span>Organization / Role</span><strong>$orgDisplay</strong></div>
    <div class="row"><span>Requested Tier</span><strong>${escapeHtml(member.requestedTier)}</strong></div>
    <div class="row"><span>Submitted Cairo (EET)</span><strong>${escapeHtml(member.cairoTime)}</strong></div>
    <div class="row"><span>Submitted UTC</span><strong>${escapeHtml(member.utcTime)} (Epoch: ${member.epochMillis})</strong></div>
    <div class="row"><span>Developer Reviewer Signature</span><strong>$reviewerSig</strong></div>
    <div class="row"><span>Review Audit Time</span><strong>$reviewCairo | $reviewUtc</strong></div>
    <div class="row"><span>Decision Note</span><strong>$reviewNote</strong></div>
    <div class="seal">
      NATIONAL ID MEDIA BUNDLE SHA-256: ${escapeHtml(member.idMediaSha256)}<br/>
      FRONT ID SHA-256: ${escapeHtml(member.frontIdPhotoSha256)}<br/>
      BACK ID SHA-256: ${escapeHtml(member.backIdPhotoSha256)}<br/><br/>
      IDENTITY ANTI-TAMPER SEAL (${escapeHtml(member.signingAlgorithm)}): ${escapeHtml(member.sha256Seal)}
      ${if (member.pqcPublicKey.isNotBlank()) "<br/><br/><span style='color:#F5B942;'>PQC WOTS+-SHA512 PUBLIC ROOT:</span> ${escapeHtml(member.pqcPublicKey)}" else ""}
    </div>
  </div>
</body>
</html>
        """.trimIndent()
    }
}
