package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import com.example.domain.BrandConstants
import com.example.domain.CryptoTimestampEngine
import com.example.domain.PrivacyShieldSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class EnterpriseApiConfig(
    val apiToken: String = "",
    val webhookUrl: String = "",
    val webhookSecret: String = "",
    val notifyOnOrder: Boolean = true,
    val notifyOnCertificate: Boolean = true,
    val notifyOnWhois: Boolean = false
)

data class WebhookTestResult(
    val success: Boolean,
    val statusCode: Int?,
    val message: String
)

class EnterpriseSecurityStore(context: Context) {

    private val prefs = context.getSharedPreferences("alpha_enterprise_vault", Context.MODE_PRIVATE)
    private val keyAlias = "alpha_datapulse_aes_key_v1"

    fun loadConfig(): EnterpriseApiConfig {
        val token = decryptValue(prefs.getString(KEY_API_TOKEN, "").orEmpty())
        val secret = decryptValue(prefs.getString(KEY_WEBHOOK_SECRET, "").orEmpty())
        val url = prefs.getString(KEY_WEBHOOK_URL, "").orEmpty()
        return EnterpriseApiConfig(
            apiToken = token,
            webhookUrl = url,
            webhookSecret = secret,
            notifyOnOrder = prefs.getBoolean(KEY_EVT_ORDER, true),
            notifyOnCertificate = prefs.getBoolean(KEY_EVT_CERT, true),
            notifyOnWhois = prefs.getBoolean(KEY_EVT_WHOIS, false)
        )
    }

    fun saveConfig(config: EnterpriseApiConfig) {
        prefs.edit {
            putString(KEY_API_TOKEN, encryptValue(config.apiToken.trim()))
            putString(KEY_WEBHOOK_SECRET, encryptValue(config.webhookSecret.trim()))
            putString(KEY_WEBHOOK_URL, config.webhookUrl.trim())
            putBoolean(KEY_EVT_ORDER, config.notifyOnOrder)
            putBoolean(KEY_EVT_CERT, config.notifyOnCertificate)
            putBoolean(KEY_EVT_WHOIS, config.notifyOnWhois)
        }
    }

    fun loadPrivacySettings(): PrivacyShieldSettings {
        return PrivacyShieldSettings(
            screenCaptureLock = prefs.getBoolean(KEY_PRIV_SCREEN_LOCK, true),
            zeroTrackerMode = prefs.getBoolean(KEY_PRIV_ZERO_TRACKER, true),
            strictHttpsOnly = prefs.getBoolean(KEY_PRIV_HTTPS_ONLY, true),
            redactPiiOnExport = prefs.getBoolean(KEY_PRIV_REDACT_PII, false),
            biometricSessionLock = prefs.getBoolean(KEY_PRIV_BIOMETRIC_LOCK, false)
        )
    }

    fun savePrivacySettings(settings: PrivacyShieldSettings) {
        prefs.edit {
            putBoolean(KEY_PRIV_SCREEN_LOCK, settings.screenCaptureLock)
            putBoolean(KEY_PRIV_ZERO_TRACKER, settings.zeroTrackerMode)
            putBoolean(KEY_PRIV_HTTPS_ONLY, settings.strictHttpsOnly)
            putBoolean(KEY_PRIV_REDACT_PII, settings.redactPiiOnExport)
            putBoolean(KEY_PRIV_BIOMETRIC_LOCK, settings.biometricSessionLock)
        }
    }

    private fun getOrCreateKey(): SecretKey? {
        return try {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val existing = ks.getKey(keyAlias, null) as? SecretKey
            if (existing != null) return existing

            val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            val spec = KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            gen.init(spec)
            gen.generateKey()
        } catch (_: Exception) {
            getOrCreateSoftwareFallbackKey()
        }
    }

    private fun getOrCreateSoftwareFallbackKey(): SecretKey? {
        return try {
            val encoded = prefs.getString(KEY_FALLBACK_WRAP, null)
            val rawKey = if (encoded != null) {
                Base64.decode(encoded, Base64.NO_WRAP)
            } else {
                ByteArray(32).also {
                    SecureRandom().nextBytes(it)
                    prefs.edit { putString(KEY_FALLBACK_WRAP, Base64.encodeToString(it, Base64.NO_WRAP)) }
                }
            }
            SecretKeySpec(rawKey, "AES")
        } catch (_: Exception) {
            null
        }
    }

    private fun encryptValue(plain: String): String {
        if (plain.isEmpty()) return ""
        val key = getOrCreateKey() ?: return ""
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val encB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            "$ivB64:$encB64"
        } catch (_: Exception) {
            ""
        }
    }

    private fun decryptValue(stored: String): String {
        if (stored.isBlank() || !stored.contains(":")) return ""
        val key = getOrCreateKey() ?: return ""
        return try {
            val parts = stored.split(":", limit = 2)
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    companion object {
        private const val KEY_API_TOKEN = "enc_api_token"
        private const val KEY_WEBHOOK_SECRET = "enc_webhook_secret"
        private const val KEY_WEBHOOK_URL = "webhook_url"
        private const val KEY_FALLBACK_WRAP = "sw_wrap_material"
        private const val KEY_EVT_ORDER = "evt_order"
        private const val KEY_EVT_CERT = "evt_cert"
        private const val KEY_EVT_WHOIS = "evt_whois"
        private const val KEY_PRIV_SCREEN_LOCK = "priv_screen_lock"
        private const val KEY_PRIV_ZERO_TRACKER = "priv_zero_tracker"
        private const val KEY_PRIV_HTTPS_ONLY = "priv_https_only"
        private const val KEY_PRIV_REDACT_PII = "priv_redact_pii"
        private const val KEY_PRIV_BIOMETRIC_LOCK = "priv_biometric_lock"

        fun isValidHttpsWebhook(url: String): Boolean {
            val trimmed = url.trim()
            if (!trimmed.startsWith("https://", ignoreCase = true)) return false
            return runCatching {
                val parsed = URL(trimmed)
                parsed.host.isNotBlank() && parsed.host.contains(".")
            }.getOrDefault(false)
        }

        fun generateEnterpriseToken(prefix: String = "adp_live_"): String {
            val bytes = ByteArray(24)
            SecureRandom().nextBytes(bytes)
            val hex = bytes.joinToString("") { "%02x".format(it) }
            return "$prefix$hex"
        }

        fun computeHmacSha256(secret: String, payload: String): String {
            if (secret.isBlank()) return CryptoTimestampEngine.sha256Hex(payload)
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
            val raw = mac.doFinal(payload.toByteArray(Charsets.UTF_8))
            return raw.joinToString("") { "%02x".format(it) }
        }

        suspend fun sendTestWebhook(config: EnterpriseApiConfig): WebhookTestResult = withContext(Dispatchers.IO) {
            val urlStr = config.webhookUrl.trim()
            if (!isValidHttpsWebhook(urlStr)) {
                return@withContext WebhookTestResult(false, null, "Valid https:// webhook URL required")
            }

            val now = CryptoTimestampEngine.captureNow()
            val payloadJson = JSONObject().apply {
                put("event", "enterprise.webhook.ping")
                put("platform", BrandConstants.PLATFORM_NAME)
                put("brand", BrandConstants.BRAND_SIGNATURE)
                put("cairoTime", "${now.cairoDate} ${now.cairoTime}")
                put("utcTime", now.utcIso)
            }.toString()

            val signature = computeHmacSha256(config.webhookSecret, payloadJson)

            return@withContext try {
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 5000
                    readTimeout = 5000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("X-Alpha-Platform", BrandConstants.PLATFORM_NAME)
                    setRequestProperty("X-Alpha-Brand", BrandConstants.BRAND_SIGNATURE)
                    setRequestProperty("X-Alpha-Signature", "sha256=$signature")
                    if (config.apiToken.isNotBlank()) {
                        setRequestProperty("Authorization", "Bearer ${config.apiToken.trim()}")
                    }
                }
                conn.outputStream.use { it.write(payloadJson.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                conn.disconnect()
                WebhookTestResult(
                    success = code in 200..299,
                    statusCode = code,
                    message = "HTTP $code"
                )
            } catch (e: Exception) {
                WebhookTestResult(
                    success = false,
                    statusCode = null,
                    message = e.localizedMessage ?: "Connection failed"
                )
            }
        }
    }
}
