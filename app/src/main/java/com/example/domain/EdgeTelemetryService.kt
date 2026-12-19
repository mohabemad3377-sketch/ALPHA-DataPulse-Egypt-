package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

data class NodeTelemetry(
    val node: DataCenterNode,
    val probeHost: String,
    val currentLatencyMs: Int?,
    val isOnline: Boolean,
    val uptimePercent: Float,
    val latencyHistoryMs: List<Int>
)

object EdgeTelemetryService {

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

    suspend fun probeAllNodes(previous: List<NodeTelemetry>): List<NodeTelemetry> = withContext(Dispatchers.IO) {
        previous.map { item ->
            val measured = measureTcpConnectMs(item.probeHost, 443, 1400)
            val updatedHistory = if (measured != null) {
                (item.latencyHistoryMs + measured).takeLast(16)
            } else {
                item.latencyHistoryMs
            }
            item.copy(
                currentLatencyMs = measured,
                isOnline = measured != null,
                latencyHistoryMs = updatedHistory
            )
        }
    }

    private fun measureTcpConnectMs(host: String, port: Int, timeoutMs: Int): Int? {
        return try {
            val startNs = System.nanoTime()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
            }
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
            elapsedMs
        } catch (_: Exception) {
            null
        }
    }
}
