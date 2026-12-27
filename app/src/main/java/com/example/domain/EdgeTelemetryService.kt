package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicLong

data class NodeTelemetry(
    val node: DataCenterNode,
    val probeHost: String,
    val currentLatencyMs: Int?,
    val isOnline: Boolean,
    val uptimePercent: Float,
    val latencyHistoryMs: List<Int>
)

data class PingLogEntry(
    val id: Long,
    val timestampCairo: String,
    val timestampUtc: String,
    val nodeCode: String,
    val probeHost: String,
    val latencyMs: Int?,
    val success: Boolean,
    val detail: String
)

data class LatencySampleTick(
    val epochMillis: Long,
    val labelCairo: String,
    val nodeLatenciesMs: Map<String, Int?>
)

data class ProbeSweepResult(
    val telemetry: List<NodeTelemetry>,
    val logs: List<PingLogEntry>,
    val sampleTick: LatencySampleTick
)

object EdgeTelemetryService {

    const val WINDOW_60S_SAMPLES = 30
    const val POLL_INTERVAL_MS = 2000L

    private val logSeq = AtomicLong(1L)

    private val nodeProbeTargets = mapOf(
        "EG-CAI-01" to "1.1.1.1",
        "DE-FRA-01" to "9.9.9.9",
        "US-NYC-01" to "8.8.8.8",
        "JP-TYO-01" to "208.67.222.222"
    )

    fun initialTelemetry(): List<NodeTelemetry> = HostingCatalog.nodes.map { node ->
        NodeTelemetry(
            node = node,
            probeHost = nodeProbeTargets[node.code] ?: "1.1.1.1",
            currentLatencyMs = null,
            isOnline = false,
            uptimePercent = node.uptime.removeSuffix("%").toFloatOrNull() ?: 99.99f,
            latencyHistoryMs = emptyList()
        )
    }

    suspend fun probeAllNodes(previous: List<NodeTelemetry>): List<NodeTelemetry> =
        probeAllNodesWithLogs(previous).telemetry

    suspend fun probeAllNodesWithLogs(
        previous: List<NodeTelemetry>,
        snapshot: LiveTimeSnapshot = CryptoTimestampEngine.captureNow()
    ): ProbeSweepResult = withContext(Dispatchers.IO) {
        val measuredPairs = coroutineScope {
            previous.map { item ->
                async {
                    val outcome = measureTcpConnect(item.probeHost, 443, 1400)
                    val measured = outcome.latencyMs
                    val updatedHistory = if (measured != null) {
                        (item.latencyHistoryMs + measured).takeLast(WINDOW_60S_SAMPLES)
                    } else {
                        item.latencyHistoryMs
                    }
                    val updatedItem = item.copy(
                        currentLatencyMs = measured,
                        isOnline = measured != null,
                        latencyHistoryMs = updatedHistory
                    )
                    val log = PingLogEntry(
                        id = logSeq.getAndIncrement(),
                        timestampCairo = snapshot.cairoTime,
                        timestampUtc = snapshot.utcIso,
                        nodeCode = item.node.code,
                        probeHost = "${item.probeHost}:443",
                        latencyMs = measured,
                        success = measured != null,
                        detail = if (measured != null) {
                            "TCP/443 ACK ${measured}ms"
                        } else {
                            outcome.errorReason ?: "TIMEOUT >1400ms"
                        }
                    )
                    updatedItem to log
                }
            }.awaitAll()
        }

        val updatedTelemetry = measuredPairs.map { it.first }
        val logEntries = measuredPairs.map { it.second }
        val tickMap = updatedTelemetry.associate { it.node.code to it.currentLatencyMs }
        val tick = LatencySampleTick(
            epochMillis = snapshot.epochMillis,
            labelCairo = snapshot.cairoTime,
            nodeLatenciesMs = tickMap
        )

        ProbeSweepResult(
            telemetry = updatedTelemetry,
            logs = logEntries,
            sampleTick = tick
        )
    }

    private data class TcpProbeOutcome(
        val latencyMs: Int?,
        val errorReason: String?
    )

    private fun measureTcpConnect(host: String, port: Int, timeoutMs: Int): TcpProbeOutcome {
        return try {
            val startNs = System.nanoTime()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
            }
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
            TcpProbeOutcome(latencyMs = elapsedMs, errorReason = null)
        } catch (e: Exception) {
            val reason = e.javaClass.simpleName.ifBlank { "SocketException" }
            TcpProbeOutcome(latencyMs = null, errorReason = reason)
        }
    }
}
