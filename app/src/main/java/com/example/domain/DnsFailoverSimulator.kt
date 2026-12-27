package com.example.domain

enum class SimulatedRegionStatus(val label: BiText) {
    HEALTHY(BiText("سليم ومتصل", "HEALTHY")),
    DEGRADED(BiText("تباطؤ جزئي", "DEGRADED")),
    OFFLINE(BiText("خارج الخدمة (محاكاة)", "OFFLINE (SIM)"))
}

data class SimulatedRegionNode(
    val code: String,
    val city: BiText,
    val baselineWeightPercent: Int,
    val allocatedTrafficPercent: Int,
    val status: SimulatedRegionStatus,
    val reroutedToCode: String?,
    val effectiveLatencyMs: Int
)

data class FailoverLogEntry(
    val id: String,
    val timestampCairo: String,
    val title: BiText,
    val detail: BiText,
    val isAlert: Boolean
)

data class DnsFailoverState(
    val simulationModeActive: Boolean = true,
    val regions: List<SimulatedRegionNode> = DnsFailoverSimulator.initialRegions(),
    val logs: List<FailoverLogEntry> = DnsFailoverSimulator.initialLogs(),
    val latencyMatrix: Map<String, List<Int>> = DnsFailoverSimulator.initialHeatmapMatrix()
)

object DnsFailoverSimulator {

    private val baselineWeights = mapOf(
        "EG-CAI-01" to 40,
        "DE-FRA-01" to 25,
        "US-NYC-01" to 20,
        "JP-TYO-01" to 15
    )

    private val failoverPriority = mapOf(
        "EG-CAI-01" to listOf("DE-FRA-01", "US-NYC-01", "JP-TYO-01"),
        "DE-FRA-01" to listOf("EG-CAI-01", "US-NYC-01", "JP-TYO-01"),
        "US-NYC-01" to listOf("DE-FRA-01", "EG-CAI-01", "JP-TYO-01"),
        "JP-TYO-01" to listOf("US-NYC-01", "DE-FRA-01", "EG-CAI-01")
    )

    fun initialRegions(): List<SimulatedRegionNode> = HostingCatalog.nodes.map { node ->
        val weight = baselineWeights[node.code] ?: 25
        SimulatedRegionNode(
            code = node.code,
            city = node.city,
            baselineWeightPercent = weight,
            allocatedTrafficPercent = weight,
            status = SimulatedRegionStatus.HEALTHY,
            reroutedToCode = null,
            effectiveLatencyMs = node.latencyMs
        )
    }

    fun initialLogs(): List<FailoverLogEntry> {
        val now = CryptoTimestampEngine.captureNow()
        return listOf(
            FailoverLogEntry(
                id = "init_mesh",
                timestampCairo = "${now.cairoDate} ${now.cairoTime}",
                title = BiText("شبكة Anycast BGP تعمل بتوازن كامل", "Anycast BGP Mesh Balanced"),
                detail = BiText(
                    "جميع العقد الـ 4 نشطة (القاهرة 40% • فرانكفورت 25% • نيويورك 20% • طوكيو 15%).",
                    "All 4 edge zones healthy (CAI 40% • FRA 25% • NYC 20% • TYO 15%)."
                ),
                isAlert = false
            )
        )
    }

    fun initialHeatmapMatrix(): Map<String, List<Int>> = mapOf(
        "EG-CAI-01" to listOf(8, 9, 8, 10, 9, 11, 9, 8, 10, 9, 8, 9),
        "DE-FRA-01" to listOf(34, 36, 33, 38, 35, 34, 37, 35, 36, 34, 35, 33),
        "US-NYC-01" to listOf(82, 85, 80, 88, 84, 86, 83, 81, 87, 84, 82, 85),
        "JP-TYO-01" to listOf(118, 122, 116, 125, 119, 121, 124, 117, 120, 122, 119, 118)
    )

    fun toggleRegionOutage(
        current: DnsFailoverState,
        targetCode: String,
        timestampCairo: String = CryptoTimestampEngine.captureNow().let { "${it.cairoDate} ${it.cairoTime}" }
    ): DnsFailoverState {
        val currentMap = current.regions.associateBy { it.code }.toMutableMap()
        val target = currentMap[targetCode] ?: return current

        val newStatus = if (target.status == SimulatedRegionStatus.OFFLINE) {
            SimulatedRegionStatus.HEALTHY
        } else {
            SimulatedRegionStatus.OFFLINE
        }
        currentMap[targetCode] = target.copy(status = newStatus)

        val recomputed = recalculateRouting(currentMap.values.toList())
        val updatedTarget = recomputed.first { it.code == targetCode }

        val entry = if (newStatus == SimulatedRegionStatus.OFFLINE) {
            val dest = updatedTarget.reroutedToCode ?: "NONE"
            FailoverLogEntry(
                id = "sim_${targetCode}_${System.nanoTime()}",
                timestampCairo = timestampCairo,
                title = BiText("تحويل تلقائي لحركة مرور $targetCode", "Auto-Failover Triggered for $targetCode"),
                detail = if (dest != "NONE") {
                    BiText(
                        "انقطاع محاكى في $targetCode — تم توجيه ${target.baselineWeightPercent}% من الزيارات فوراً إلى $dest.",
                        "Simulated outage on $targetCode — ${target.baselineWeightPercent}% edge traffic rerouted to $dest."
                    )
                } else {
                    BiText(
                        "تحذير حرج: جميع المناطق خارج الخدمة في المحاكاة!",
                        "CRITICAL SIMULATION ALERT: All edge regions offline!"
                    )
                },
                isAlert = true
            )
        } else {
            FailoverLogEntry(
                id = "restore_${targetCode}_${System.nanoTime()}",
                timestampCairo = timestampCairo,
                title = BiText("استعادة العقدة $targetCode", "Region $targetCode Restored"),
                detail = BiText(
                    "عودة $targetCode إلى المسار الصحي وإعادة توزيع وزن Anycast (${updatedTarget.allocatedTrafficPercent}%).",
                    "$targetCode passed health probes and reclaimed ${updatedTarget.allocatedTrafficPercent}% Anycast traffic."
                ),
                isAlert = false
            )
        }

        val updatedMatrix = updateMatrixTick(current.latencyMatrix, recomputed, emptyList())
        return current.copy(
            regions = recomputed,
            logs = (listOf(entry) + current.logs).take(12),
            latencyMatrix = updatedMatrix
        )
    }

    fun restoreAllRegions(
        timestampCairo: String = CryptoTimestampEngine.captureNow().let { "${it.cairoDate} ${it.cairoTime}" }
    ): DnsFailoverState {
        val fresh = initialRegions()
        val entry = FailoverLogEntry(
            id = "restore_all_${System.nanoTime()}",
            timestampCairo = timestampCairo,
            title = BiText("استعادة كافة مناطق الشبكة العالمية", "All Global Regions Restored"),
            detail = BiText(
                "تمت إعادة ضبط مسارات BGP Anycast إلى التوازن القياسي (40/25/20/15).",
                "Reset Anycast DNS weights to optimal baseline (40/25/20/15)."
            ),
            isAlert = false
        )
        return DnsFailoverState(
            simulationModeActive = true,
            regions = fresh,
            logs = listOf(entry),
            latencyMatrix = initialHeatmapMatrix()
        )
    }

    fun advanceHeatmapTick(
        current: DnsFailoverState,
        telemetryList: List<NodeTelemetry>
    ): DnsFailoverState {
        val updatedMatrix = updateMatrixTick(current.latencyMatrix, current.regions, telemetryList)
        return current.copy(latencyMatrix = updatedMatrix)
    }

    private fun updateMatrixTick(
        previousMatrix: Map<String, List<Int>>,
        regions: List<SimulatedRegionNode>,
        telemetryList: List<NodeTelemetry>
    ): Map<String, List<Int>> {
        val telemetryByCode = telemetryList.associateBy { it.node.code }
        val stepSeed = (System.nanoTime() % 7L).toInt() - 3
        return regions.associate { region ->
            val oldRow = previousMatrix[region.code].orEmpty().ifEmpty { listOf(region.effectiveLatencyMs) }
            val nextSample = if (region.status == SimulatedRegionStatus.OFFLINE) {
                999 // Sentinel representing Offline / Timeout in heatmap
            } else {
                val liveMs = telemetryByCode[region.code]?.currentLatencyMs
                val base = liveMs ?: region.effectiveLatencyMs
                val failoverPenalty = if (region.allocatedTrafficPercent > region.baselineWeightPercent) 6 else 0
                (base + failoverPenalty + stepSeed).coerceIn(5, 220)
            }
            region.code to (oldRow + nextSample).takeLast(12)
        }
    }

    private fun recalculateRouting(nodes: List<SimulatedRegionNode>): List<SimulatedRegionNode> {
        val ordered = HostingCatalog.nodes.mapNotNull { catalogNode ->
            nodes.firstOrNull { it.code == catalogNode.code }
        }
        val statusMap = ordered.associateBy { it.code }
        val absorbedShare = mutableMapOf<String, Int>()
        val rerouteTargetByOffline = mutableMapOf<String, String?>()

        ordered.forEach { region ->
            if (region.status == SimulatedRegionStatus.OFFLINE) {
                val candidates = failoverPriority[region.code].orEmpty()
                val standby = candidates.firstOrNull { code ->
                    statusMap[code]?.status != SimulatedRegionStatus.OFFLINE
                }
                rerouteTargetByOffline[region.code] = standby
                if (standby != null) {
                    absorbedShare[standby] = (absorbedShare[standby] ?: 0) + region.baselineWeightPercent
                }
            }
        }

        return ordered.map { region ->
            val catalogLatency = HostingCatalog.nodes.firstOrNull { it.code == region.code }?.latencyMs ?: region.effectiveLatencyMs
            if (region.status == SimulatedRegionStatus.OFFLINE) {
                region.copy(
                    allocatedTrafficPercent = 0,
                    reroutedToCode = rerouteTargetByOffline[region.code],
                    effectiveLatencyMs = 999
                )
            } else {
                val extra = absorbedShare[region.code] ?: 0
                region.copy(
                    allocatedTrafficPercent = region.baselineWeightPercent + extra,
                    reroutedToCode = null,
                    effectiveLatencyMs = catalogLatency + if (extra > 0) 5 else 0
                )
            }
        }
    }
}
