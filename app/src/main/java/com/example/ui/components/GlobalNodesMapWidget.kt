package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.NodeTelemetry
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.HudLandTint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SovereignGold
import com.example.ui.theme.VerifiedEmerald
import kotlin.math.hypot

@Composable
fun GlobalNodesMapWidget(
    language: AppLanguage,
    telemetryList: List<NodeTelemetry>,
    modifier: Modifier = Modifier
) {
    if (telemetryList.isEmpty()) return
    var selectedIdx by remember { mutableIntStateOf(0) }
    var hoveredIdx by remember { mutableStateOf<Int?>(null) }
    val selectedNode = telemetryList.getOrElse(selectedIdx) { telemetryList.first() }

    val primaryColor = MaterialTheme.colorScheme.primary
    val gridLineColor = Color(0xFF1E3256).copy(alpha = 0.6f)

    val infiniteTransition = rememberInfiniteTransition(label = "mapPulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseProgress"
    )
    val hoverGlowScale by animateFloatAsState(
        targetValue = if (hoveredIdx != null) 1.35f else 1f,
        animationSpec = tween(durationMillis = 250),
        label = "hoverGlowScale"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("global_nodes_map_widget"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Hub,
                    contentDescription = null,
                    tint = AlphaTheme.colors.goldAccent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (language == AppLanguage.AR) "خريطة العقد السحابية العالمية" else "Interactive Global Edge Nodes Map",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (language == AppLanguage.AR) "القاهرة • فرانكفورت • نيويورك • طوكيو" else "Cairo • Frankfurt • New York • Tokyo Edge Datacenters",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF050B16),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                        .pointerInput(telemetryList) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val w = size.width.toFloat()
                                    val h = size.height.toFloat()
                                    if (event.type == PointerEventType.Move || event.type == PointerEventType.Enter) {
                                        val pos = event.changes.firstOrNull()?.position
                                        if (pos != null) {
                                            var hit: Int? = null
                                            var bestDist = Float.MAX_VALUE
                                            telemetryList.forEachIndexed { idx, item ->
                                                val pt = projectLonLat(item.node.lon, item.node.lat, w, h)
                                                val d = hypot(pos.x - pt.x, pos.y - pt.y)
                                                if (d < 85f && d < bestDist) {
                                                    bestDist = d
                                                    hit = idx
                                                }
                                            }
                                            hoveredIdx = hit
                                        }
                                    } else if (event.type == PointerEventType.Exit) {
                                        hoveredIdx = null
                                    }
                                }
                            }
                        }
                        .pointerInput(telemetryList) {
                            detectTapGestures { tapOffset ->
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                var closestIdx = -1
                                var closestDist = Float.MAX_VALUE
                                telemetryList.forEachIndexed { idx, item ->
                                    val pt = projectLonLat(item.node.lon, item.node.lat, w, h)
                                    val dist = hypot(tapOffset.x - pt.x, tapOffset.y - pt.y)
                                    if (dist < closestDist && dist < 85f) {
                                        closestDist = dist
                                        closestIdx = idx
                                    }
                                }
                                if (closestIdx >= 0) selectedIdx = closestIdx
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height

                    // Graticule grid
                    for (i in 1..5) {
                        val x = w * (i / 6f)
                        drawLine(gridLineColor, Offset(x, 0f), Offset(x, h), strokeWidth = 0.8.dp.toPx())
                    }
                    for (j in 1..3) {
                        val y = h * (j / 4f)
                        drawLine(gridLineColor, Offset(0f, y), Offset(w, y), strokeWidth = 0.8.dp.toPx())
                    }

                    // Stylized continental landmasses
                    val landColor = HudLandTint
                    val americas = Path().apply {
                        moveTo(w * 0.14f, h * 0.18f)
                        lineTo(w * 0.31f, h * 0.22f)
                        lineTo(w * 0.34f, h * 0.44f)
                        lineTo(w * 0.28f, h * 0.62f)
                        lineTo(w * 0.32f, h * 0.82f)
                        lineTo(w * 0.24f, h * 0.86f)
                        lineTo(w * 0.20f, h * 0.56f)
                        lineTo(w * 0.12f, h * 0.36f)
                        close()
                    }
                    val emea = Path().apply {
                        moveTo(w * 0.44f, h * 0.16f)
                        lineTo(w * 0.60f, h * 0.14f)
                        lineTo(w * 0.63f, h * 0.48f)
                        lineTo(w * 0.56f, h * 0.78f)
                        lineTo(w * 0.48f, h * 0.62f)
                        lineTo(w * 0.43f, h * 0.38f)
                        close()
                    }
                    val asia = Path().apply {
                        moveTo(w * 0.61f, h * 0.15f)
                        lineTo(w * 0.90f, h * 0.19f)
                        lineTo(w * 0.92f, h * 0.48f)
                        lineTo(w * 0.78f, h * 0.62f)
                        lineTo(w * 0.64f, h * 0.50f)
                        close()
                    }
                    drawPath(americas, landColor)
                    drawPath(emea, landColor)
                    drawPath(asia, landColor)

                    val projected = telemetryList.map { projectLonLat(it.node.lon, it.node.lat, w, h) }
                    val cairoPt = projected.firstOrNull()

                    // Fiber-optic curved backbone routes radiating from Cairo Core IX
                    if (cairoPt != null) {
                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), phase = -pulseProgress * 36f)
                        projected.drop(1).forEachIndexed { targetIdx, target ->
                            val isHoveredTarget = hoveredIdx == targetIdx + 1 || selectedIdx == targetIdx + 1
                            val arcPath = Path().apply {
                                moveTo(cairoPt.x, cairoPt.y)
                                val ctrlX = (cairoPt.x + target.x) / 2f
                                val ctrlY = minOf(cairoPt.y, target.y) - h * 0.16f
                                quadraticTo(ctrlX, ctrlY.coerceAtLeast(8f), target.x, target.y)
                            }
                            drawPath(
                                path = arcPath,
                                color = (if (isHoveredTarget) SovereignGold else primaryColor).copy(
                                    alpha = if (isHoveredTarget) 0.9f else 0.55f
                                ),
                                style = Stroke(width = (if (isHoveredTarget) 2.4f else 1.8f).dp.toPx(), pathEffect = dashEffect)
                            )
                        }
                    }

                    // Animated pulse & hover-glow beacons
                    projected.forEachIndexed { idx, pt ->
                        val isSelected = idx == selectedIdx
                        val isHovered = idx == hoveredIdx
                        val beaconColor = if (idx == 0) SovereignGold else if (isSelected) VerifiedEmerald else primaryColor

                        val outerRadius = (10f + 22f * pulseProgress).dp.toPx() * (if (isHovered) hoverGlowScale else 1f)
                        val outerAlpha = (1f - pulseProgress).coerceIn(0f, 1f) * (if (isHovered) 0.75f else 0.55f)

                        if (isSelected || isHovered) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(beaconColor.copy(alpha = 0.48f), Color.Transparent),
                                    center = pt,
                                    radius = 28.dp.toPx()
                                ),
                                radius = 28.dp.toPx(),
                                center = pt
                            )
                        }

                        drawCircle(
                            color = beaconColor.copy(alpha = outerAlpha),
                            radius = outerRadius,
                            center = pt
                        )
                        drawCircle(
                            color = beaconColor.copy(alpha = if (isHovered) 0.40f else 0.25f),
                            radius = (if (isSelected || isHovered) 13f else 9f).dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = beaconColor,
                            radius = (if (isSelected || isHovered) 6.5f else 4.5f).dp.toPx(),
                            center = pt
                        )
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(telemetryList) { idx, item ->
                    val labelShort = when (item.node.code) {
                        "EG-CAI-01" -> if (language == AppLanguage.AR) "القاهرة" else "Cairo"
                        "DE-FRA-01" -> if (language == AppLanguage.AR) "فرانكفورت" else "Frankfurt"
                        "US-NYC-01" -> if (language == AppLanguage.AR) "نيويورك" else "New York"
                        else -> if (language == AppLanguage.AR) "طوكيو" else "Tokyo"
                    }
                    FilterChip(
                        selected = selectedIdx == idx,
                        onClick = { selectedIdx = idx },
                        label = { Text(labelShort) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("map_city_${item.node.code}")
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${selectedNode.node.code} • ${selectedNode.node.city.get(language)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${selectedNode.node.region.get(language)} • SLA ${selectedNode.node.uptime}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = selectedNode.currentLatencyMs?.let { "${it} ms" } ?: "${selectedNode.node.latencyMs} ms",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = AlphaTheme.colors.emeraldAccent
                    )
                }
            }
        }
    }
}

private fun projectLonLat(lon: Float, lat: Float, width: Float, height: Float): Offset {
    val x = ((lon + 180f) / 360f) * width
    val y = ((90f - lat) / 180f) * height
    return Offset(x.coerceIn(16f, width - 16f), y.coerceIn(16f, height - 16f))
}
