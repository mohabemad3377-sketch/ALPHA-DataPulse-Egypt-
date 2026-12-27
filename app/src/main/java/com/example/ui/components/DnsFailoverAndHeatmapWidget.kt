package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Science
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.DnsFailoverState
import com.example.domain.SimulatedRegionNode
import com.example.domain.SimulatedRegionStatus
import com.example.ui.theme.AlertRose
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.VerifiedEmerald

@Composable
fun DnsFailoverAndHeatmapWidget(
    language: AppLanguage,
    failoverState: DnsFailoverState,
    onToggleRegionOutage: (String) -> Unit,
    onRestoreAllRegions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dns_failover_heatmap_widget"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, AlphaTheme.colors.goldAccent.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Prominent Simulation Mode Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.AltRoute,
                        contentDescription = null,
                        tint = AlphaTheme.colors.goldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "محاكي تحويل DNS التلقائي وخريطة البينغ الحية"
                            } else {
                                "Auto Multi-Region DNS Failover & Ping Heatmap"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "إعادة توجيه فوري لحركة Anycast عند سقوط أي عقدة"
                            } else {
                                "Real-time Anycast BGP traffic rerouting + 4-node RTT heatmap"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AlphaTheme.colors.goldContainer,
                    border = BorderStroke(1.dp, AlphaTheme.colors.goldAccent)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Science,
                            contentDescription = null,
                            tint = AlphaTheme.colors.goldAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (language == AppLanguage.AR) "وضع المحاكاة" else "Simulation Mode",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = AlphaTheme.colors.goldAccent
                        )
                    }
                }
            }

            // Traffic Share Distribution Bar
            TrafficRoutingDistributionBar(
                language = language,
                regions = failoverState.regions
            )

            // Interactive Outage Simulation Controls per Region
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                failoverState.regions.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { region ->
                            RegionFailoverTile(
                                region = region,
                                language = language,
                                onToggle = { onToggleRegionOutage(region.code) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onRestoreAllRegions,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("restore_all_regions_button"),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, AlphaTheme.colors.emeraldAccent),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AlphaTheme.colors.emeraldAccent)
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (language == AppLanguage.AR) {
                        "استعادة جميع المناطق إلى التوازن القياسي"
                    } else {
                        "Restore All Edge Regions to Optimal Mesh"
                    }
                )
            }

            // Animated Real-Time Latency Ping Heatmap
            AnycastLatencyHeatmapPanel(
                language = language,
                regions = failoverState.regions,
                matrix = failoverState.latencyMatrix,
                accentColor = primaryColor
            )

            // Failover Event Audit Log
            val latestLog = failoverState.logs.firstOrNull()
            if (latestLog != null) {
                val borderTint = if (latestLog.isAlert) AlphaTheme.colors.roseAccent else AlphaTheme.colors.emeraldAccent
                val bgTint = if (latestLog.isAlert) AlphaTheme.colors.roseContainer else AlphaTheme.colors.emeraldContainer
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bgTint.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, borderTint.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "${latestLog.title.get(language)} • ${latestLog.timestampCairo}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = borderTint
                        )
                        Text(
                            text = latestLog.detail.get(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrafficRoutingDistributionBar(
    language: AppLanguage,
    regions: List<SimulatedRegionNode>
) {
    val palette = listOf(
        SovereignGold,
        MaterialTheme.colorScheme.primary,
        VerifiedEmerald,
        Color(0xFF38BDF8)
    )
    val totalActive = regions.sumOf { it.allocatedTrafficPercent }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (language == AppLanguage.AR) "توزيع حركة مرور Anycast الحي" else "Anycast Live Traffic Split",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (totalActive > 0) "100% Routed" else "0% EMERGENCY HOLD",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = if (totalActive > 0) AlphaTheme.colors.emeraldAccent else AlphaTheme.colors.roseAccent
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            regions.forEachIndexed { idx, region ->
                val targetFraction = (region.allocatedTrafficPercent / 100f).coerceIn(0f, 1f)
                val animatedWeight by animateFloatAsState(
                    targetValue = targetFraction.coerceAtLeast(0.0001f),
                    animationSpec = tween(durationMillis = 450),
                    label = "weight_${region.code}"
                )
                if (region.allocatedTrafficPercent > 0) {
                    Box(
                        modifier = Modifier
                            .weight(animatedWeight)
                            .height(14.dp)
                            .background(palette.getOrElse(idx) { VerifiedEmerald })
                    )
                }
            }
        }
    }
}

@Composable
private fun RegionFailoverTile(
    region: SimulatedRegionNode,
    language: AppLanguage,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOffline = region.status == SimulatedRegionStatus.OFFLINE
    val extended = AlphaTheme.colors
    val borderTint by animateColorAsState(
        targetValue = if (isOffline) extended.roseAccent else extended.emeraldAccent.copy(alpha = 0.55f),
        animationSpec = tween(300),
        label = "tileBorder"
    )
    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .testTag("failover_toggle_${region.code}"),
        shape = RoundedCornerShape(14.dp),
        color = if (isOffline) extended.roseContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, borderTint),
        onClick = onToggle
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = region.code,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isOffline) extended.roseAccent else MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (isOffline) Icons.Filled.CloudOff else Icons.Filled.GraphicEq,
                    contentDescription = region.status.label.get(language),
                    tint = if (isOffline) extended.roseAccent else extended.emeraldAccent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = region.city.get(language),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = if (isOffline) {
                    val dest = region.reroutedToCode ?: "HOLD"
                    if (language == AppLanguage.AR) "محوّل -> $dest" else "Rerouted -> $dest"
                } else {
                    "${region.allocatedTrafficPercent}% • ${region.effectiveLatencyMs}ms"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = if (isOffline) extended.roseAccent else extended.goldAccent
            )
        }
    }
}

@Composable
private fun AnycastLatencyHeatmapPanel(
    language: AppLanguage,
    regions: List<SimulatedRegionNode>,
    matrix: Map<String, List<Int>>,
    accentColor: Color
) {
    val infiniteTransition = rememberInfiniteTransition(label = "heatmapScan")
    val scanX by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scanX"
    )

    var selectedCell by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (language == AppLanguage.AR) "خريطة حرارة زمن البينغ (Anycast RTT)" else "Animated Anycast Latency Ping Heatmap",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "12 ticks × 4 zones",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = accentColor
            )
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF050B16),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        modifier = Modifier.width(68.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        regions.forEach { region ->
                            Text(
                                text = region.code.take(6),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (region.status == SimulatedRegionStatus.OFFLINE) AlertRose else Color(0xFFCBD5E1),
                                modifier = Modifier.height(22.dp)
                            )
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp)
                            .testTag("latency_heatmap_canvas")
                            .pointerInput(regions, matrix) {
                                detectTapGestures { offset ->
                                    val rowCount = regions.size.coerceAtLeast(1)
                                    val colCount = 12
                                    val cellW = size.width / colCount.toFloat()
                                    val cellH = size.height / rowCount.toFloat()
                                    val rowIdx = (offset.y / cellH).toInt().coerceIn(0, rowCount - 1)
                                    val colIdx = (offset.x / cellW).toInt().coerceIn(0, colCount - 1)
                                    val region = regions[rowIdx]
                                    val ping = matrix[region.code].orEmpty().getOrElse(colIdx) { region.effectiveLatencyMs }
                                    selectedCell = Triple(region.code, colIdx + 1, ping)
                                }
                            }
                    ) {
                        val rowCount = regions.size.coerceAtLeast(1)
                        val colCount = 12
                        val gap = 4.dp.toPx()
                        val cellW = (size.width - gap * (colCount - 1)) / colCount.toFloat()
                        val cellH = (size.height - gap * (rowCount - 1)) / rowCount.toFloat()

                        regions.forEachIndexed { rIdx, region ->
                            val rowSamples = matrix[region.code].orEmpty()
                            for (cIdx in 0 until colCount) {
                                val valMs = rowSamples.getOrElse(cIdx) { region.effectiveLatencyMs }
                                val cellColor = latencyToHeatmapColor(valMs, accentColor)
                                val x = cIdx * (cellW + gap)
                                val y = rIdx * (cellH + gap)
                                val distFromScan = kotlin.math.abs((cIdx.toFloat() / colCount) - scanX)
                                val shimmerBoost = if (distFromScan < 0.14f) 0.25f else 0f

                                drawRoundRect(
                                    color = cellColor.copy(alpha = (0.78f + shimmerBoost).coerceAtMost(1f)),
                                    topLeft = Offset(x, y),
                                    size = Size(cellW, cellH),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }

                        // Sweeping live telemetry scanner beam
                        val beamX = scanX * size.width
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.22f),
                                    Color.Transparent
                                ),
                                startX = (beamX - 24.dp.toPx()).coerceAtLeast(0f),
                                endX = (beamX + 24.dp.toPx()).coerceAtMost(size.width)
                            ),
                            topLeft = Offset((beamX - 24.dp.toPx()).coerceAtLeast(0f), 0f),
                            size = Size(48.dp.toPx(), size.height)
                        )
                    }
                }

                // Legend & Tapped Cell Inspector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        HeatmapLegendDot(VerifiedEmerald, "<40ms")
                        HeatmapLegendDot(accentColor, "<90ms")
                        HeatmapLegendDot(SovereignGold, "<140ms")
                        HeatmapLegendDot(AlertRose, "OFF")
                    }
                    selectedCell?.let { (code, tick, ms) ->
                        val text = if (ms >= 900) "$code T$tick: OFFLINE" else "$code T$tick: ${ms}ms"
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = SovereignGold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeatmapLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = Color(0xFF94A3B8)
        )
    }
}

private fun latencyToHeatmapColor(ms: Int, midCyan: Color): Color = when {
    ms >= 900 -> AlertRose
    ms < 40 -> VerifiedEmerald
    ms < 90 -> midCyan
    ms < 140 -> SovereignGold
    else -> Color(0xFFFB923C)
}
