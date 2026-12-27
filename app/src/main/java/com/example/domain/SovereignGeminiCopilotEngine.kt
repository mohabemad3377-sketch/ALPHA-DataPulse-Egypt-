package com.example.domain

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class GeminiChatTurn(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val modelUsed: String,
    val cairoTime: String
)

data class GeminiPostureBrief(
    val executiveVerdict: String,
    val riskLevel: String,
    val readinessScore: Int,
    val activeNodeSummary: String,
    val priorityActions: List<String>,
    val modelUsed: String,
    val generatedAtCairo: String
)

sealed interface GeminiCopilotUiState {
    data object Idle : GeminiCopilotUiState
    data object Loading : GeminiCopilotUiState
    data class Streaming(val text: String, val modelUsed: String) : GeminiCopilotUiState
    data class Success(
        val text: String,
        val modelUsed: String,
        val structuredBrief: GeminiPostureBrief? = null
    ) : GeminiCopilotUiState
    data class Error(val message: String) : GeminiCopilotUiState
}

object SovereignGeminiCopilotEngine {

    private const val TAG = "SovereignGeminiCopilot"
    private const val PRIMARY_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded"
    )

    private val systemPrompt = content {
        text(
            "You are the ALPHA DATAPULSE Cloud & Sovereign Cryptography Advisor for " +
                "Dopamine Hosting (Cairo EG-CAI-01, Frankfurt DE-FRA-01, New York US-NYC-01, Tokyo JP-TYO-01). " +
                "Provide concise, accurate, engineering-grade guidance on Anycast routing, DNS failover, " +
                "TLS/SSL hardening, PQC WOTS+-SHA512 seals, and enterprise billing. " +
                "Respond in the exact language of the user's question (Arabic or English). " +
                "Never invent credentials, never expose private PII, and keep recommendations directly actionable."
        )
    }

    private val postureSchema = Schema.obj(
        properties = mapOf(
            "executiveVerdict" to Schema.string(description = "One-sentence executive cloud & security posture verdict"),
            "riskLevel" to Schema.enumeration(
                values = listOf("LOW", "MODERATE", "ELEVATED", "CRITICAL"),
                description = "Overall operational & security risk classification"
            ),
            "readinessScore" to Schema.integer(description = "Integer score from 0 to 100 reflecting overall readiness"),
            "activeNodeSummary" to Schema.string(description = "Brief summary of active Anycast edge node distribution"),
            "priorityActions" to Schema.array(
                items = Schema.string(),
                description = "Top 3 to 4 prioritized remediation or optimization actions"
            )
        )
    )

    private fun chatGenerationConfig(level: ThinkingLevel) = generationConfig {
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun structuredGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = postureSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = chatGenerationConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = chatGenerationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private val primaryStructuredModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = structuredGenerationConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackStructuredModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = structuredGenerationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    fun isTransientServerMessage(rawMessage: String?): Boolean {
        val message = rawMessage.orEmpty().lowercase()
        if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
            return false
        }
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }

    fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            return isTransientServerMessage(e.message)
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (model: GenerativeModel, modelName: String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) hit transient failure; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL) }
    }

    fun buildLiveInfraContextSummary(
        telemetryList: List<NodeTelemetry>,
        failoverState: DnsFailoverState,
        securityAudit: LiveSecurityAuditReport?,
        sslDnsReport: SslDnsInspectionReport?,
        orderCount: Int,
        certificateCount: Int,
        memberCount: Int,
        language: AppLanguage
    ): String {
        val nodesText = telemetryList.joinToString("; ") { t ->
            val rtt = t.currentLatencyMs?.let { "${it}ms" } ?: "offline"
            "${t.node.code}=${rtt}"
        }
        val failoverText = failoverState.regions.joinToString("; ") { r ->
            "${r.code}:${r.status.name}(${r.allocatedTrafficPercent}%)"
        }
        return buildString {
            appendLine("Target Language: ${if (language == AppLanguage.AR) "Arabic" else "English"}")
            appendLine("Active Edge Nodes: $nodesText")
            appendLine("DNS Failover Allocation: $failoverText")
            appendLine("Sealed Orders: $orderCount | PQC Timestamp Certificates: $certificateCount | KYC Records: $memberCount")
            if (securityAudit != null) {
                appendLine("Last Live Security Header Score: ${securityAudit.scorePercent}% on ${securityAudit.finalHost}")
            }
            if (sslDnsReport != null) {
                appendLine("Last SSL/DNS Check: ${sslDnsReport.host}, DNS consensus=${sslDnsReport.consensusPercent}%, TLS=${sslDnsReport.tls.protocol}")
            }
        }.trim()
    }

    fun parsePostureBriefJson(
        rawJson: String,
        modelUsed: String,
        cairoTime: String
    ): GeminiPostureBrief {
        val json = JSONObject(rawJson)
        val verdict = json.getString("executiveVerdict")
        val risk = json.optString("riskLevel", "LOW")
        val score = json.optInt("readinessScore", 90).coerceIn(0, 100)
        val nodeSummary = json.optString("activeNodeSummary", "")
        val actionsArray = json.optJSONArray("priorityActions")
        val actions = if (actionsArray != null) {
            (0 until actionsArray.length()).mapNotNull { idx ->
                actionsArray.optString(idx).takeIf { it.isNotBlank() }
            }
        } else {
            emptyList()
        }
        return GeminiPostureBrief(
            executiveVerdict = verdict,
            riskLevel = risk,
            readinessScore = score,
            activeNodeSummary = nodeSummary,
            priorityActions = actions,
            modelUsed = modelUsed,
            generatedAtCairo = cairoTime
        )
    }

    suspend fun streamChatTurn(
        historyTurns: List<GeminiChatTurn>,
        userPrompt: String,
        infraContext: String,
        onChunk: (accumulatedText: String, modelName: String) -> Unit
    ): Pair<String, String> {
        val sdkHistory: List<Content> = historyTurns.map { turn ->
            content(if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }
        val contextualMessage = buildString {
            appendLine("[Live Infrastructure Telemetry Snapshot]")
            appendLine(infraContext)
            appendLine()
            appendLine("[Operator Query]")
            append(userPrompt.trim())
        }

        return runWithFallback(primaryChatModel, fallbackChatModel) { model, modelName ->
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(contextualMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString(), modelName)
                }
            }
            buffer.toString() to modelName
        }
    }

    suspend fun streamStructuredPostureBrief(
        infraContext: String,
        cairoTime: String
    ): GeminiPostureBrief {
        val prompt = buildString {
            appendLine("Analyze this ALPHA DATAPULSE live infrastructure & security snapshot and return the JSON readiness brief:")
            appendLine(infraContext)
        }
        val (rawJson, modelUsed) = runWithFallback(primaryStructuredModel, fallbackStructuredModel) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString() to modelName
        }
        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty structured JSON response.")
        }
        return parsePostureBriefJson(
            rawJson = rawJson,
            modelUsed = modelUsed,
            cairoTime = cairoTime
        )
    }
}
