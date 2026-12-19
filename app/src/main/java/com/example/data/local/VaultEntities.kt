package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "timestamp_certificates")
data class TimestampCertificateEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val certificateCode: String,
    val projectTitle: String,
    val ownerName: String,
    val category: String,
    val resourceUrl: String,
    val notes: String,
    val cairoTime: String,
    val utcTime: String,
    val epochMillis: Long,
    val sha256Hash: String,
    val brandSignature: String,
    val platformName: String
)

@Entity(tableName = "hosting_orders")
data class HostingOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderRef: String,
    val planId: String,
    val planTitle: String,
    val segmentLabel: String,
    val clientName: String,
    val domainOrProject: String,
    val regionCode: String,
    val billingCycle: String,
    val totalPriceUsd: Int,
    val cairoTime: String,
    val utcTime: String,
    val epochMillis: Long,
    val sha256Seal: String
)
