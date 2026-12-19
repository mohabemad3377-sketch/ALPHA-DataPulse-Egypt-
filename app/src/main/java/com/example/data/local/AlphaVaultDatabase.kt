package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TimestampCertificateEntity::class, HostingOrderEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AlphaVaultDatabase : RoomDatabase() {
    abstract fun vaultDao(): VaultDao

    companion object {
        @Volatile
        private var INSTANCE: AlphaVaultDatabase? = null

        fun getInstance(context: Context): AlphaVaultDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AlphaVaultDatabase::class.java,
                    "alpha_datapulse_vault.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
