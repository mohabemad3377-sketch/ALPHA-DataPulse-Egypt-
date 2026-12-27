package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.EnterpriseApiConfig
import com.example.data.local.EnterpriseSecurityStore
import com.example.data.local.WebhookTestResult
import com.example.domain.AppLanguage
import com.example.ui.theme.AlphaTheme

@Composable
fun EnterpriseApiSettingsCard(
    language: AppLanguage,
    config: EnterpriseApiConfig,
    isTestingWebhook: Boolean,
    webhookTestResult: WebhookTestResult?,
    onSaveConfig: (EnterpriseApiConfig) -> Unit,
    onTestWebhook: (EnterpriseApiConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var apiToken by remember(config.apiToken) { mutableStateOf(config.apiToken) }
    var webhookUrl by remember(config.webhookUrl) { mutableStateOf(config.webhookUrl) }
    var webhookSecret by remember(config.webhookSecret) { mutableStateOf(config.webhookSecret) }
    var notifyOrder by remember(config.notifyOnOrder) { mutableStateOf(config.notifyOnOrder) }
    var notifyCert by remember(config.notifyOnCertificate) { mutableStateOf(config.notifyOnCertificate) }
    var notifyWhois by remember(config.notifyOnWhois) { mutableStateOf(config.notifyOnWhois) }

    var showToken by remember { mutableStateOf(false) }
    var showSecret by remember { mutableStateOf(false) }

    val urlValid = webhookUrl.isBlank() || EnterpriseSecurityStore.isValidHttpsWebhook(webhookUrl)
    val extended = AlphaTheme.colors

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("enterprise_api_settings_card"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Key,
                    contentDescription = null,
                    tint = extended.goldAccent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (language == AppLanguage.AR) "إعدادات API للمؤسسات ونقاط Webhook" else "Enterprise API Tokens & Webhooks",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (language == AppLanguage.AR) "تشفير محلي AES-256 GCM وتوقيع HMAC-SHA256" else "Hardware-backed AES-GCM storage & HMAC-SHA256 signed hooks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "AES Encrypted",
                    tint = extended.emeraldAccent,
                    modifier = Modifier.size(18.dp)
                )
            }

            OutlinedTextField(
                value = apiToken,
                onValueChange = { apiToken = it },
                label = { Text(if (language == AppLanguage.AR) "رمز API للمؤسسة (Token)" else "Enterprise API Token") },
                singleLine = true,
                visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    Row {
                        IconButton(onClick = { showToken = !showToken }) {
                            Icon(
                                imageVector = if (showToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle Token Visibility"
                            )
                        }
                        IconButton(
                            onClick = { apiToken = EnterpriseSecurityStore.generateEnterpriseToken("adp_live_") },
                            modifier = Modifier.testTag("generate_api_token_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Autorenew,
                                contentDescription = "Generate Token",
                                tint = extended.goldAccent
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("enterprise_token_input")
            )

            OutlinedTextField(
                value = webhookUrl,
                onValueChange = { webhookUrl = it },
                label = { Text(if (language == AppLanguage.AR) "رابط Webhook الآمن (https://...)" else "HTTPS Webhook Endpoint (https://...)") },
                singleLine = true,
                isError = !urlValid,
                supportingText = if (!urlValid) {
                    {
                        Text(
                            text = if (language == AppLanguage.AR) "يجب أن يبدأ الرابط بـ https:// لحماية البيانات" else "Must be a valid https:// endpoint",
                            color = extended.roseAccent
                        )
                    }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("enterprise_webhook_url_input")
            )

            OutlinedTextField(
                value = webhookSecret,
                onValueChange = { webhookSecret = it },
                label = { Text(if (language == AppLanguage.AR) "سر توقيع Webhook (HMAC)" else "Webhook Signing Secret (HMAC)") },
                singleLine = true,
                visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    Row {
                        IconButton(onClick = { showSecret = !showSecret }) {
                            Icon(
                                imageVector = if (showSecret) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle Secret Visibility"
                            )
                        }
                        IconButton(
                            onClick = { webhookSecret = EnterpriseSecurityStore.generateEnterpriseToken("whsec_") },
                            modifier = Modifier.testTag("generate_webhook_secret_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Autorenew,
                                contentDescription = "Generate Secret",
                                tint = extended.goldAccent
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("enterprise_webhook_secret_input")
            )

            EventToggleRow(
                label = if (language == AppLanguage.AR) "إرسال إشعار عند توثيق طلب استضافة" else "Trigger on Sealed Hosting Order",
                checked = notifyOrder,
                onCheckedChange = { notifyOrder = it }
            )
            EventToggleRow(
                label = if (language == AppLanguage.AR) "إرسال إشعار عند إصدار شهادة SHA-256" else "Trigger on SHA-256 Certificate",
                checked = notifyCert,
                onCheckedChange = { notifyCert = it }
            )
            EventToggleRow(
                label = if (language == AppLanguage.AR) "إرسال إشعار عند فحص WHOIS" else "Trigger on WHOIS Lookup",
                checked = notifyWhois,
                onCheckedChange = { notifyWhois = it }
            )

            if (webhookTestResult != null) {
                val tint = if (webhookTestResult.success) extended.emeraldAccent else extended.roseAccent
                val bgTint = if (webhookTestResult.success) extended.emeraldContainer else extended.roseContainer
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bgTint.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = webhookTestResult.message,
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onSaveConfig(
                            EnterpriseApiConfig(
                                apiToken = apiToken,
                                webhookUrl = webhookUrl,
                                webhookSecret = webhookSecret,
                                notifyOnOrder = notifyOrder,
                                notifyOnCertificate = notifyCert,
                                notifyOnWhois = notifyWhois
                            )
                        )
                    },
                    enabled = urlValid,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_enterprise_config_button"),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (language == AppLanguage.AR) "حفظ مشفر" else "Save Securely", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        onTestWebhook(
                            EnterpriseApiConfig(
                                apiToken = apiToken,
                                webhookUrl = webhookUrl,
                                webhookSecret = webhookSecret,
                                notifyOnOrder = notifyOrder,
                                notifyOnCertificate = notifyCert,
                                notifyOnWhois = notifyWhois
                            )
                        )
                    },
                    enabled = !isTestingWebhook && webhookUrl.isNotBlank() && urlValid,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("test_webhook_button"),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, extended.goldAccent)
                ) {
                    if (isTestingWebhook) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = extended.goldAccent)
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = extended.goldAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (language == AppLanguage.AR) "اختبار Webhook" else "Test Webhook", color = extended.goldAccent, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun EventToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
