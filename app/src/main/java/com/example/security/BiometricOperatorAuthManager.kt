package com.example.security

import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.domain.AppLanguage
import com.example.domain.BiText

enum class BiometricAvailability(val label: BiText) {
    AVAILABLE(BiText("جاهز للمصادقة الحيوية", "Biometric / Device Lock Ready")),
    NO_HARDWARE(BiText("لا يوجد مستشعر بصمة على الجهاز", "No Biometric Sensor on Device")),
    HARDWARE_UNAVAILABLE(BiText("المستشعر غير متاح حالياً", "Biometric Sensor Currently Busy")),
    NOT_ENROLLED(BiText("لا توجد بصمة مسجلة في إعدادات الجهاز", "No Biometric Credential Enrolled")),
    UNAVAILABLE(BiText("المصادقة الحيوية غير متوفرة", "Biometric Authentication Unavailable"));

    val canAuthenticate: Boolean get() = this == AVAILABLE
}

object BiometricOperatorAuthManager {

    fun supportedAuthenticators(sdkInt: Int = Build.VERSION.SDK_INT): Int {
        return if (sdkInt >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        }
    }

    fun checkAvailability(context: Context): BiometricAvailability {
        return runCatching {
            val manager = BiometricManager.from(context)
            mapCanAuthenticateCode(manager.canAuthenticate(supportedAuthenticators()))
        }.getOrDefault(BiometricAvailability.UNAVAILABLE)
    }

    fun mapCanAuthenticateCode(code: Int): BiometricAvailability = when (code) {
        BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricAvailability.NO_HARDWARE
        BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricAvailability.HARDWARE_UNAVAILABLE
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NOT_ENROLLED
        else -> BiometricAvailability.UNAVAILABLE
    }

    fun authenticationTypeLabel(authType: Int, language: AppLanguage): String = when (authType) {
        BiometricPrompt.AUTHENTICATION_RESULT_TYPE_BIOMETRIC ->
            if (language == AppLanguage.AR) "البصمة / الوجه (Biometric)" else "Biometric Hardware"
        BiometricPrompt.AUTHENTICATION_RESULT_TYPE_DEVICE_CREDENTIAL ->
            if (language == AppLanguage.AR) "رمز قفل الجهاز (PIN/Pattern)" else "Device Credential"
        else ->
            if (language == AppLanguage.AR) "تحقق مشفر معتمد" else "Verified Operator Auth"
    }

    tailrec fun Context?.findFragmentActivity(): FragmentActivity? = when (this) {
        is FragmentActivity -> this
        is ContextWrapper -> baseContext.findFragmentActivity()
        else -> null
    }

    fun authenticateOperator(
        context: Context,
        language: AppLanguage,
        title: String? = null,
        subtitle: String? = null,
        onSuccess: (authMethodLabel: String) -> Unit,
        onError: (errorCode: Int, message: String) -> Unit,
        onFailedAttempt: () -> Unit = {}
    ) {
        val activity = context.findFragmentActivity()
        if (activity == null) {
            onError(
                BiometricPrompt.ERROR_HW_UNAVAILABLE,
                if (language == AppLanguage.AR) {
                    "يتطلب فتح نافذة البصمة سياق FragmentActivity نشط."
                } else {
                    "Biometric prompt requires an active FragmentActivity host."
                }
            )
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess(authenticationTypeLabel(result.authenticationType, language))
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                onError(errorCode, errString.toString())
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onFailedAttempt()
            }
        }

        val prompt = BiometricPrompt(activity, executor, callback)
        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(
                title ?: if (language == AppLanguage.AR) {
                    "مصادقة المشغّل الحيوية — ALPHA DATAPULSE"
                } else {
                    "Sovereign Operator Biometric Auth"
                }
            )
            .setSubtitle(
                subtitle ?: if (language == AppLanguage.AR) {
                    "تحقق بالبصمة أو التعرف على الوجه أو رمز الجهاز لفتح جلسة الخزنة"
                } else {
                    "Verify with Fingerprint, Face or Device Lock to unlock Vault session"
                }
            )
            .setConfirmationRequired(false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            builder.setNegativeButtonText(if (language == AppLanguage.AR) "إلغاء" else "Cancel")
        }

        prompt.authenticate(builder.build())
    }
}
