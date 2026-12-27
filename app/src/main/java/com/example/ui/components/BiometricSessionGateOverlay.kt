package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.BrandConstants
import com.example.domain.LiveTimeSnapshot
import com.example.security.BiometricOperatorAuthManager
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun BiometricSessionGateOverlay(
    language: AppLanguage,
    liveTime: LiveTimeSnapshot,
    operatorName: String,
    operatorEmail: String?,
    onUnlockSuccess: (methodLabel: String) -> Unit,
    onSignOut: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extended = AlphaTheme.colors
    val availability = remember(context) { BiometricOperatorAuthManager.checkAvailability(context) }
    var promptFeedback by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(extended.hudBackground)
            .safeDrawingPadding()
            .padding(20.dp)
            .testTag("biometric_session_gate"),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 460.dp),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, extended.goldAccent.copy(alpha = 0.75f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = extended.goldContainer,
                    border = BorderStroke(2.dp, extended.goldAccent),
                    modifier = Modifier.size(76.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = if (language == AppLanguage.AR) "المصادقة الحيوية" else "Biometric Unlock",
                            tint = extended.goldAccent,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Text(
                    text = if (language == AppLanguage.AR) {
                        "جلسة المشغّل محمية بالبصمة الحيوية"
                    } else {
                        "Biometric Operator Session Lock"
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = operatorName.ifBlank { "Sovereign Operator" } +
                        (operatorEmail?.let { "\n$it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (availability.canAuthenticate) extended.emeraldContainer else extended.goldContainer,
                    border = BorderStroke(
                        1.dp,
                        if (availability.canAuthenticate) extended.emeraldAccent else extended.goldAccent
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = if (availability.canAuthenticate) extended.emeraldAccent else extended.goldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = availability.label.get(language),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (availability.canAuthenticate) extended.emeraldAccent else extended.goldAccent
                        )
                    }
                }

                Text(
                    text = "CAIRO ${liveTime.cairoDate} ${liveTime.cairoTime} • ${BrandConstants.BRAND_SIGNATURE}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                promptFeedback?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = extended.roseContainer,
                        border = BorderStroke(1.dp, extended.roseAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = extended.roseAccent,
                            modifier = Modifier.padding(10.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Button(
                    onClick = {
                        promptFeedback = null
                        BiometricOperatorAuthManager.authenticateOperator(
                            context = context,
                            language = language,
                            onSuccess = { method -> onUnlockSuccess(method) },
                            onError = { _, msg ->
                                promptFeedback = msg
                            },
                            onFailedAttempt = {
                                promptFeedback = if (language == AppLanguage.AR) {
                                    "لم يتم التعرف على البصمة — حاول مجدداً"
                                } else {
                                    "Biometric not recognized — try again"
                                }
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("biometric_unlock_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.goldAccent,
                        contentColor = extended.onGoldAccent
                    ),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (language == AppLanguage.AR) {
                            "فتح الجلسة بالبصمة / قفل الجهاز"
                        } else {
                            "Authenticate with Biometrics"
                        }
                    )
                }

                if (onSignOut != null) {
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("biometric_sign_out_button"),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, extended.roseAccent.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.roseAccent)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "تسجيل الخروج والعودة لدخول Google"
                            } else {
                                "Sign Out to Google Sign-In"
                            }
                        )
                    }
                }
            }
        }
    }
}
