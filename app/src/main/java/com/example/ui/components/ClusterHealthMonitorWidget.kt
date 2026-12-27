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
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timeline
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.LatencySampleTick
import com.example.domain.NodeTelemetry
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.VerifiedEmerald

private val SeriesColors = mapOf(
    "EG-CAI-01" to SovereignGold,
    "DE-FRA-01" to Color(0xFF22D3EE),
    "US-NYC-01" to VerifiedEmerald,
    "JP-TYO-01" to Color(0xFF38BDF8)
)

@Composable
fun ClusterHealthMonitorWidget(
    language: AppLanguage,
    telemetryList: List<NodeTelemetry>,
    onRefreshProbe: () -> Unit,
    modifier: Modifier = Modifier,
    latencyWindow60s: List<LatencySampleTick> = emptyList()
) {
    if (telemetryList.isEmpty()) return
    var selectedIdx by remember { mutableIntStateOf(0) }
    val active = telemetryList.getOrElse(selectedIdx) { telemetryList.first() }
    var inspectTickIdx by remember { mutableStateOf<Int?>(null) }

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
                            text = if (language == AppLanguage.AR) {
                                "مراقبة العقد ومخطط زمن الاستجابة 60 ثانية"
                            } else {
                                "Cluster Uptime & 60s Anycast Latency Chart"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "قياس حي كل ثانيتين عبر TCP/443 لـ 30 عينة متتالية"
                            } else {
                                "Real-time 2s TCP/443 sliding 60-second telemetry window"
                            },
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
                        tint = AlphaTheme.colors.goldAccent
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
                    modifier = Modifier.size(102.dp),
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
                            color = AlphaTheme.colors.emeraldAccent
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
                        color = if (active.isOnline) AlphaTheme.colors.emeraldContainer else AlphaTheme.colors.roseContainer
                    ) {
                        Text(
                            text = if (active.isOnline) {
                                val ms = active.currentLatencyMs ?: 0
                                if (language == AppLanguage.AR) "متصل • زمن الاستجابة $ms ms" else "ONLINE • Measured $ms ms"
                            } else {
                                if (language == AppLanguage.AR) "جاري الفحص / غير متصل" else "Probing / Offline"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active.isOnline) AlphaTheme.colors.emeraldAccent else AlphaTheme.colors.roseAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    val avg = if (active.latencyHistoryMs.isNotEmpty()) active.latencyHistoryMs.average().toInt() else 0
                    Text(
                        text = if (language == AppLanguage.AR) {
                            "المتوسط (${active.latencyHistoryMs.size}/30 قراءة): $avg ms"
                        } else {
                            "60s Avg (${active.latencyHistoryMs.size}/30 samples): $avg ms"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = primaryColor
                    )
                }
            }

            // 60-Second Multi-Node Anycast Line Chart
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Timeline, contentDescription = null, tint = AlphaTheme.colors.goldAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "منحنى تذبذب الكمون لآخر 60 ثانية (4 عقد)" else "60s Multi-Node Latency Line Chart",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${latencyWindow60s.size}/30 ticks",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = AlphaTheme.colors.goldAccent
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF050B16),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val effectiveTicks = remember(latencyWindow60s, telemetryList) {
                        if (latencyWindow60s.isNotEmpty()) {
                            latencyWindow60s
                        } else {
                            // Build baseline from node latencyHistoryMs if window ticks not yet accumulated
                            val maxLen = telemetryList.maxOfOrNull { it.latencyHistoryMs.size } ?: 0
                            if (maxLen == 0) {
                                emptyList()
                            } else {
                                (0 until maxLen).map { i ->
                                    LatencySampleTick(
                                        epochMillis = i.toLong(),
                                        labelCairo = "-${(maxLen - 1 - i) * 2}s",
                                        nodeLatenciesMs = telemetryList.associate { node ->
                                            node.node.code to node.latencyHistoryMs.getOrNull(i)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    val allValues = effectiveTicks.flatMap { it.nodeLatenciesMs.values }.filterNotNull()
                    val minVal = (allValues.minOrNull() ?: 0).toFloat()
                    val maxVal = ((allValues.maxOrNull() ?: 120).toFloat()).coerceAtLeast(minVal + 30f)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(156.dp)
                            .testTag("latency_60s_line_chart")
                            .pointerInput(effectiveTicks) {
                                detectTapGestures { offset ->
                                    if (effectiveTicks.isNotEmpty()) {
                                        val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        inspectTickIdx = (ratio * (effectiveTicks.size - 1)).toInt()
                                            .coerceIn(0, effectiveTicks.size - 1)
                                    }
                                }
                            }
                    ) {
                        val w = size.width
                        val h = size.height

                        // Horizontal gridlines
                        for (i in 1..3) {
                            val y = h * (i / 4f)
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 0.8.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            )
                        }

                        if (effectiveTicks.isEmpty()) return@Canvas

                        // Draw each datacenter series across the 60s window
                        telemetryList.forEachIndexed { idx, node ->
                            val color = SeriesColors[node.node.code] ?: primaryColor
                            val isSelectedNode = idx == selectedIdx
                            val pts = effectiveTicks.mapIndexedNotNull { tickIdx, tick ->
                                val v = tick.nodeLatenciesMs[node.node.code] ?: return@mapIndexedNotNull null
                                val x = if (effectiveTicks.size == 1) w * 0.5f
                                else w * (tickIdx.toFloat() / (effectiveTicks.size - 1).toFloat())
                                val norm = ((v - minVal) / (maxVal - minVal)).coerceIn(0f, 1f)
                                val y = h * (0.86f - norm * 0.72f)
                                Offset(x, y)
                            }
                            if (pts.isNotEmpty()) {
                                val linePath = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    for (p in 1 until pts.size) {
                                        val prev = pts[p - 1]
                                        val curr = pts[p]
                                        val midX = (prev.x + curr.x) / 2f
                                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                                    }
                                }

                                if (isSelectedNode) {
                                    val fillPath = Path().apply {
                                        addPath(linePath)
                                        lineTo(pts.last().x, h)
                                        lineTo(pts.first().x, h)
                                        close()
                                    }
                                    drawPath(
                                        path = fillPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(color.copy(alpha = 0.28f), Color.Transparent)
                                        )
                                    )
                                }

                                drawPath(
                                    path = linePath,
                                    color = if (isSelectedNode) color else color.copy(alpha = 0.6f),
                                    style = Stroke(
                                        width = (if (isSelectedNode) 3f else 1.7f).dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                )

                                val latest = pts.last()
                                if (isSelectedNode) {
                                    drawCircle(
                                        color = color.copy(alpha = 0.35f),
                                        radius = pulseRadius.dp.toPx(),
                                        center = latest
                                    )
                                }
                                drawCircle(
                                    color = color,
                                    radius = (if (isSelectedNode) 4.2f else 2.8f).dp.toPx(),
                                    center = latest
                                )
                            }
                        }

                        // Inspected sample crosshair
                        val selTick = inspectTickIdx?.takeIf { it in effectiveTicks.indices }
                        if (selTick != null) {
                            val cx = if (effectiveTicks.size == 1) w * 0.5f
                            else w * (selTick.toFloat() / (effectiveTicks.size - 1).toFloat())
                            drawLine(
                                color = Color.White.copy(alpha = 0.5f),
                                start = Offset(cx, 0f),
                                end = Offset(cx, h),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                    }

                    // X-axis & range readout
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "-60s",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = Color(0xFF94A3B8)
                        )
                        Text(
                            text = "Range ${minVal.toInt()}–${maxVal.toInt()} ms",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = SovereignGold
                        )
                        Text(
                            text = "Now",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = VerifiedEmerald
                        )
                    }

                    // Series legend + tapped sample readout
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(telemetryList) { idx, item ->
                            val color = SeriesColors[item.node.code] ?: primaryColor
                            val valAtTick = inspectTickIdx?.let { ti ->
                                effectiveTicks.getOrNull(ti)?.nodeLatenciesMs?.get(item.node.code)
                            } ?: item.currentLatencyMs
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Text(
                                    text = "${item.node.code}: ${valAtTick?.let { "${it}ms" } ?: "--"}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = if (idx == selectedIdx) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (idx == selectedIdx) color else Color(0xFFCBD5E1)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
