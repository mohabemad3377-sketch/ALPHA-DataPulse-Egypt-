package com.example.data

import com.example.data.local.HostingOrderEntity
import com.example.data.local.TimestampCertificateEntity
import com.example.data.local.VaultDao
import com.example.domain.BrandConstants
import com.example.domain.CryptoTimestampEngine
import kotlinx.coroutines.flow.Flow

class VaultRepository(private val vaultDao: VaultDao) {

    val certificates: Flow<List<TimestampCertificateEntity>> = vaultDao.observeCertificates()
    val orders: Flow<List<HostingOrderEntity>> = vaultDao.observeOrders()

    suspend fun ensureGenesisCertificateSeeded() {
        if (vaultDao.getCertificateCount() == 0) {
            val now = CryptoTimestampEngine.captureNow()
            val title = "ALPHA DATAPULSE EGYPT HOSTING — Platform Genesis Seal"
            val owner = BrandConstants.BRAND_SIGNATURE
            val category = "Platform & Copyright Charter"
            val url = BrandConstants.OFFICIAL_PORTAL_URL
            val notes = "Official tamper-proof documentation & electronic distribution seal."
            val hash = CryptoTimestampEngine.computeDocumentHash(
                projectTitle = title,
                ownerName = owner,
                category = category,
                resourceUrl = url,
                notes = notes,
                utcIso = now.utcIso,
                epochMillis = now.epochMillis
            )
            vaultDao.insertCertificate(
                TimestampCertificateEntity(
                    certificateCode = "ADP-EG-77001",
                    projectTitle = title,
                    ownerName = owner,
                    category = category,
                    resourceUrl = url,
                    notes = notes,
                    cairoTime = "${now.cairoDate} ${now.cairoTime}",
                    utcTime = now.utcIso,
                    epochMillis = now.epochMillis,
                    sha256Hash = hash,
                    brandSignature = BrandConstants.BRAND_SIGNATURE,
                    platformName = BrandConstants.PLATFORM_NAME
                )
            )
        }
    }

    suspend fun createCertificate(
        projectTitle: String,
        ownerName: String,
        category: String,
        resourceUrl: String,
        notes: String
    ): TimestampCertificateEntity {
        val now = CryptoTimestampEngine.captureNow()
        val codeSuffix = (now.epochMillis % 90000L + 10000L).toString()
        val hash = CryptoTimestampEngine.computeDocumentHash(
            projectTitle = projectTitle,
            ownerName = ownerName,
            category = category,
            resourceUrl = resourceUrl,
            notes = notes,
            utcIso = now.utcIso,
            epochMillis = now.epochMillis
        )
        val entity = TimestampCertificateEntity(
            certificateCode = "ADP-EG-$codeSuffix",
            projectTitle = projectTitle.trim(),
            ownerName = ownerName.trim(),
            category = category.trim(),
            resourceUrl = resourceUrl.trim(),
            notes = notes.trim(),
            cairoTime = "${now.cairoDate} ${now.cairoTime}",
            utcTime = now.utcIso,
            epochMillis = now.epochMillis,
            sha256Hash = hash,
            brandSignature = BrandConstants.BRAND_SIGNATURE,
            platformName = BrandConstants.PLATFORM_NAME
        )
        vaultDao.insertCertificate(entity)
        return entity
    }

    suspend fun deleteCertificate(id: Int) {
        vaultDao.deleteCertificateById(id)
    }

    suspend fun createHostingOrder(
        planId: String,
        planTitle: String,
        segmentLabel: String,
        clientName: String,
        domainOrProject: String,
        regionCode: String,
        billingCycle: String,
        totalPriceUsd: Int
    ): HostingOrderEntity {
        val now = CryptoTimestampEngine.captureNow()
        val orderRef = "ORD-${(now.epochMillis % 900000L + 100000L)}"
        val seal = CryptoTimestampEngine.computeOrderSeal(
            orderRef = orderRef,
            planId = planId,
            clientName = clientName.trim(),
            domainOrProject = domainOrProject.trim(),
            regionCode = regionCode,
            utcIso = now.utcIso,
            epochMillis = now.epochMillis
        )
        val order = HostingOrderEntity(
            orderRef = orderRef,
            planId = planId,
            planTitle = planTitle,
            segmentLabel = segmentLabel,
            clientName = clientName.trim(),
            domainOrProject = domainOrProject.trim(),
            regionCode = regionCode,
            billingCycle = billingCycle,
            totalPriceUsd = totalPriceUsd,
            cairoTime = "${now.cairoDate} ${now.cairoTime}",
            utcTime = now.utcIso,
            epochMillis = now.epochMillis,
            sha256Seal = seal
        )
        vaultDao.insertOrder(order)
        return order
    }

    suspend fun deleteOrder(id: Int) {
        vaultDao.deleteOrderById(id)
    }
}
