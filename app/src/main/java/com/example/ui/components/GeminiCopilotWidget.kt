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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.BiText
import com.example.domain.GeminiChatTurn
import com.example.domain.GeminiCopilotUiState
import com.example.domain.GeminiPostureBrief
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

private data class QuickInfraPrompt(
    val id: String,
    val label: BiText,
    val prompt: BiText
)

private val QUICK_PROMPTS = listOf(
    QuickInfraPrompt(
        id = "anycast",
        label = BiText("تحليل Anycast و التبديل التلقائي", "Analyze Anycast & Failover"),
        prompt = BiText(
            "حلل حالة عقد Anycast الحالية واقترح خطة تقليل زمن الاستجابة في القاهرة وفرانكفورت.",
            "Analyze current Anycast node latencies and recommend optimization for Cairo & Frankfurt failover."
        )
    ),
    QuickInfraPrompt(
        id = "pqc",
        label = BiText("مراجعة أمان PQC و TLS", "Audit PQC & TLS Posture"),
        prompt = BiText(
            "ما توصياتك لتعزيز التوقيع المقاوم للكم WOTS+-SHA512 وإعدادات TLS/SSL للمؤسسات؟",
            "What improvements do you recommend for our WOTS+-SHA512 PQC seals and TLS/HTTP security posture?"
        )
    ),
    QuickInfraPrompt(
        id = "sla",
        label = BiText("ملخص SLA وفوترة السحابة", "SLA & Billing Summary"),
        prompt = BiText(
            "اكتب ملخصاً تنفيذياً بالعربية لحالة البنية التحتية وضوابط الضريبة الإلكترونية.",
            "Draft a concise executive readiness summary covering cloud uptime SLA and VAT compliance."
        )
    )
)

@Composable
fun GeminiCopilotWidget(
    language: AppLanguage,
    copilotState: GeminiCopilotUiState,
    chatTurns: List<GeminiChatTurn>,
    latestPostureBrief: GeminiPostureBrief?,
    onAskGemini: (String) -> Unit,
    onGenerateStructuredPosture: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = AlphaTheme.colors
    var promptInput by remember { mutableStateOf("") }
    val isBusy = copilotState is GeminiCopilotUiState.Loading || copilotState is GeminiCopilotUiState.Streaming

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("gemini_copilot_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, extended.azureAccent.copy(alpha = 0.72f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = extended.azureAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, extended.azureAccent)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = extended.azureAccent,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "مستشار العمليات والأمن بالذكاء الاصطناعي"
                            } else {
                                "Gemini Cloud & Security Advisor"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "تحليل فوري لحالة السحابة والتبديل التلقائي عبر Firebase AI Logic"
                            } else {
                                "Live telemetry & PQC audit powered by Firebase AI Logic + App Check"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (chatTurns.isNotEmpty() || latestPostureBrief != null) {
                    IconButton(
                        onClick = onClearChat,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("gemini_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CleaningServices,
                            contentDescription = if (language == AppLanguage.AR) "مسح المحادثة" else "Clear Chat",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QUICK_PROMPTS, key = { it.id }) { item ->
                    FilterChip(
                        selected = false,
                        enabled = !isBusy,
                        onClick = { onAskGemini(item.prompt.get(language)) },
                        label = { Text(item.label.get(language)) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("gemini_quick_${item.id}")
                    )
                }
            }

            Button(
                onClick = onGenerateStructuredPosture,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("gemini_structured_audit_button"),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = extended.goldAccent,
                    contentColor = extended.onGoldAccent
                )
            ) {
                Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (language == AppLanguage.AR) {
                        "تقرير الجاهزية المهيكل JSON بواسطة Gemini"
                    } else {
                        "Generate Structured JSON Readiness Audit"
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    enabled = !isBusy,
                    label = {
                        Text(
                            if (language == AppLanguage.AR) {
                                "اسأل عن الخوادم، التشفير، أو DNS..."
                            } else {
                                "Ask about Anycast, PQC seals, DNS..."
                            }
                        )
                    },
                    maxLines = 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gemini_prompt_input")
                )
                Button(
                    onClick = {
                        val trimmed = promptInput.trim()
                        if (trimmed.isNotBlank()) {
                            promptInput = ""
                            onAskGemini(trimmed)
                        }
                    },
                    enabled = !isBusy && promptInput.isNotBlank(),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("gemini_send_button"),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = if (language == AppLanguage.AR) "إرسال" else "Send"
                    )
                }
            }

            when (copilotState) {
                is GeminiCopilotUiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .testTag("gemini_loading_indicator"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.4.dp,
                            color = extended.azureAccent
                        )
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "جاري الاتصال بنموذج Gemini والتحليل المباشر..."
                            } else {
                                "Contacting Gemini via Firebase App Check..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is GeminiCopilotUiState.Streaming -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extended.azureAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, extended.azureAccent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gemini_streaming_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "STREAMING • ${copilotState.modelUsed}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = extended.azureAccent
                            )
                            Text(
                                text = copilotState.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                is GeminiCopilotUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extended.roseContainer,
                        border = BorderStroke(1.dp, extended.roseAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gemini_error_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = extended.roseAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = copilotState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.roseAccent
                            )
                        }
                    }
                }

                else -> Unit
            }

            if (latestPostureBrief != null) {
                val riskTint = when (latestPostureBrief.riskLevel.uppercase()) {
                    "LOW" -> extended.emeraldAccent
                    "MODERATE" -> extended.goldAccent
                    else -> extended.roseAccent
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, riskTint.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gemini_posture_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "READINESS ${latestPostureBrief.readinessScore}/100 • ${latestPostureBrief.riskLevel}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = riskTint
                            )
                            Text(
                                text = latestPostureBrief.modelUsed,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = latestPostureBrief.executiveVerdict,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (latestPostureBrief.activeNodeSummary.isNotBlank()) {
                            Text(
                                text = latestPostureBrief.activeNodeSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (latestPostureBrief.priorityActions.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            latestPostureBrief.priorityActions.forEachIndexed { idx, action ->
                                Text(
                                    text = "${idx + 1}. $action",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (chatTurns.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chatTurns.takeLast(6).forEach { turn ->
                        val bubbleColor = if (turn.isUser) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                        val bubbleBorder = if (turn.isUser) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        } else {
                            extended.azureAccent.copy(alpha = 0.45f)
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = bubbleColor,
                            border = BorderStroke(1.dp, bubbleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gemini_turn_${turn.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (turn.isUser) {
                                        if (language == AppLanguage.AR) "المشغّل • ${turn.cairoTime}" else "OPERATOR • ${turn.cairoTime}"
                                    } else {
                                        "GEMINI (${turn.modelUsed}) • ${turn.cairoTime}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (turn.isUser) MaterialTheme.colorScheme.primary else extended.azureAccent
                                )
                                Text(
                                    text = turn.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
