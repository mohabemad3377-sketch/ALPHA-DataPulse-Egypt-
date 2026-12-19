package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.NodeTelemetry
import com.example.ui.theme.AlertRose
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.VerifiedEmerald

@Composable
fun ClusterHealthMonitorWidget(
    language: AppLanguage,
    telemetryList: List<NodeTelemetry>,
    onRefreshProbe: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (telemetryList.isEmpty()) return
    var selectedIdx by remember { mutableIntStateOf(0) }
    val active = telemetryList.getOrElse(selectedIdx) { telemetryList.first() }

    val primaryColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val animatedUptime by animateFloatAsState(
        targetValue = (active.uptimePercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "uptimeArc"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseRadius by infiniteTransition.animateFloat(
        initialValue = 5f,
        targetValue = 13f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseRadius"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cluster_health_monitor"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f))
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
                    Icon(
                        imageVector = Icons.Filled.MonitorHeart,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (language == AppLanguage.AR) "مراقبة العقد السحابية وزمن الاستجابة" else "Live Cluster Uptime & Edge Latency",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (language == AppLanguage.AR) "فحص حي مباشر عبر المنفذ TCP 443" else "Real-time TCP/443 round-trip edge telemetry",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onRefreshProbe,
                    modifier = Modifier.testTag("refresh_telemetry_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = if (language == AppLanguage.AR) "تحديث القياس" else "Probe Now",
                        tint = SovereignGold
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(telemetryList) { idx, item ->
                    val latencyLabel = item.currentLatencyMs?.let { "${it}ms" }
                        ?: if (language == AppLanguage.AR) "فحص..." else "Probe"
                    FilterChip(
                        selected = selectedIdx == idx,
                        onClick = { selectedIdx = idx },
                        label = { Text("${item.node.code} ($latencyLabel)", fontFamily = JetBrainsMonoFontFamily) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("node_tab_${item.node.code}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Animated Uptime Arc Ring Gauge
                Box(
                    modifier = Modifier.size(106.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 10.dp.toPx()
                        val pad = strokeW / 2f
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(primaryColor, VerifiedEmerald, SovereignGold, primaryColor)),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedUptime,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = active.node.uptime,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = VerifiedEmerald
                        )
                        Text(
                            text = "SLA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Node Details + Current Probe Metric
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = active.node.city.get(language),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Target Edge: ${active.probeHost}:443",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = (if (active.isOnline) VerifiedEmerald else AlertRose).copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (active.isOnline) {
                                val ms = active.currentLatencyMs ?: 0
                                if (language == AppLanguage.AR) "متصل • زمن الاستجابة $ms ms" else "ONLINE • Measured $ms ms"
                            } else {
                                if (language == AppLanguage.AR) "جاري الفحص / غير متصل" else "Probing / Offline"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active.isOnline) VerifiedEmerald else AlertRose,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    val avg = if (active.latencyHistoryMs.isNotEmpty()) active.latencyHistoryMs.average().toInt() else 0
                    Text(
                        text = if (language == AppLanguage.AR) "المتوسط الحي: $avg ms (${active.latencyHistoryMs.size} قراءات)" else "Rolling Avg: $avg ms (${active.latencyHistoryMs.size} probes)",
                        style = MaterialTheme.typography.labelSmall,
                        color = primaryColor
                    )
                }
            }

            // Animated Real-Time Latency Waveform Graph
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                        .padding(10.dp)
                ) {
                    val w = size.width
                    val h = size.height

                    // Horizontal reference grid lines
                    for (i in 1..3) {
                        val y = h * (i / 4f)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val samples = active.latencyHistoryMs
                    if (samples.isEmpty()) return@Canvas

                    val minVal = (samples.minOrNull() ?: 0).toFloat()
                    val maxVal = ((samples.maxOrNull() ?: 100).toFloat()).coerceAtLeast(minVal + 20f)

                    val points = samples.mapIndexed { idx, value ->
                        val x = if (samples.size == 1) w * 0.5f else w * (idx.toFloat() / (samples.size - 1).toFloat())
                        val norm = ((value - minVal) / (maxVal - minVal)).coerceIn(0f, 1f)
                        val y = h * (0.85f - norm * 0.7f)
                        Offset(x, y)
                    }

                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            val prev = points[i - 1]
                            val curr = points[i]
                            val midX = (prev.x + curr.x) / 2f
                            cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(points.last().x, h)
                        lineTo(points.first().x, h)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.35f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = primaryColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )

                    val latest = points.last()
                    drawCircle(
                        color = SovereignGold.copy(alpha = 0.35f),
                        radius = pulseRadius.dp.toPx(),
                        center = latest
                    )
                    drawCircle(
                        color = SovereignGold,
                        radius = 4.5.dp.toPx(),
                        center = latest
                    )
                }
            }
        }
    }
}
