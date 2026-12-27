package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TimestampCertificateEntity::class,
        HostingOrderEntity::class,
        MemberApplicationEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AlphaVaultDatabase : RoomDatabase() {
    abstract fun vaultDao(): VaultDao

    companion object {
        @Volatile
        private var INSTANCE: AlphaVaultDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE timestamp_certificates ADD COLUMN signingAlgorithm TEXT NOT NULL DEFAULT 'SHA-256'"
                )
                db.execSQL(
                    "ALTER TABLE timestamp_certificates ADD COLUMN pqcPublicKey TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE timestamp_certificates ADD COLUMN pqcSignature TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE hosting_orders ADD COLUMN signingAlgorithm TEXT NOT NULL DEFAULT 'SHA-256'"
                )
                db.execSQL(
                    "ALTER TABLE hosting_orders ADD COLUMN pqcSeal TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `member_applications` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `applicationCode` TEXT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `nationalIdNumber` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `organizationOrRole` TEXT NOT NULL,
                        `requestedTier` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `frontIdPhotoPath` TEXT NOT NULL,
                        `frontIdPhotoSha256` TEXT NOT NULL,
                        `backIdPhotoPath` TEXT NOT NULL,
                        `backIdPhotoSha256` TEXT NOT NULL,
                        `idMediaSha256` TEXT NOT NULL,
                        `approvalStatus` TEXT NOT NULL,
                        `reviewerSignature` TEXT NOT NULL,
                        `reviewerNote` TEXT NOT NULL,
                        `reviewedAtCairo` TEXT NOT NULL,
                        `reviewedAtUtc` TEXT NOT NULL,
                        `cairoTime` TEXT NOT NULL,
                        `utcTime` TEXT NOT NULL,
                        `epochMillis` INTEGER NOT NULL,
                        `sha256Seal` TEXT NOT NULL,
                        `signingAlgorithm` TEXT NOT NULL,
                        `pqcPublicKey` TEXT NOT NULL,
                        `pqcSignature` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AlphaVaultDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AlphaVaultDatabase::class.java,
                    "alpha_datapulse_vault.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
