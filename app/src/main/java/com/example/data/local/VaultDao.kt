package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {
    @Query("SELECT * FROM timestamp_certificates ORDER BY epochMillis DESC")
    fun observeCertificates(): Flow<List<TimestampCertificateEntity>>

    @Query("SELECT COUNT(*) FROM timestamp_certificates")
    suspend fun getCertificateCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCertificate(certificate: TimestampCertificateEntity)

    @Query("DELETE FROM timestamp_certificates WHERE id = :id")
    suspend fun deleteCertificateById(id: Int)

    @Query("SELECT * FROM hosting_orders ORDER BY epochMillis DESC")
    fun observeOrders(): Flow<List<HostingOrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: HostingOrderEntity)

    @Query("DELETE FROM hosting_orders WHERE id = :id")
    suspend fun deleteOrderById(id: Int)
}
