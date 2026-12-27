package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.NodeTelemetry
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.HudLandTint
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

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
    val focusedNode = hoveredIdx?.let { telemetryList.getOrNull(it) } ?: selectedNode

    val extended = AlphaTheme.colors
    val primaryColor = MaterialTheme.colorScheme.primary
    val goldColor = extended.goldAccent
    val emeraldColor = extended.emeraldAccent
    val gridLineColor = extended.azureAccent.copy(alpha = 0.16f)

    val infiniteTransition = rememberInfiniteTransition(label = "globalMapPulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseProgress"
    )
    val packetProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "packetProgress"
    )

    val perNodeScales = telemetryList.indices.map { idx ->
        val scale by animateFloatAsState(
            targetValue = when {
                hoveredIdx == idx -> 1.48f
                selectedIdx == idx -> 1.24f
                else -> 1.0f
            },
            animationSpec = spring(dampingRatio = 0.56f, stiffness = 360f),
            label = "nodeScale_$idx"
        )
        scale
    }

    val perNodeGlows = telemetryList.indices.map { idx ->
        val glow by animateFloatAsState(
            targetValue = when {
                hoveredIdx == idx -> 0.92f
                selectedIdx == idx -> 0.65f
                else -> 0.28f
            },
            animationSpec = tween(durationMillis = 260),
            label = "nodeGlow_$idx"
        )
        glow
    }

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
                    tint = goldColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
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
                color = extended.hudSurface,
                border = BorderStroke(1.dp, extended.hudBorder)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(224.dp)
                            .testTag("global_map_canvas")
                            .semantics {
                                contentDescription = if (language == AppLanguage.AR) {
                                    "خريطة مراكز البيانات العالمية التفاعلية"
                                } else {
                                    "Interactive global datacenter Anycast node map"
                                }
                            }
                            .pointerInput(telemetryList) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val w = size.width.toFloat()
                                        val h = size.height.toFloat()
                                        when (event.type) {
                                            PointerEventType.Move,
                                            PointerEventType.Enter,
                                            PointerEventType.Press -> {
                                                val pos = event.changes.firstOrNull()?.position
                                                if (pos != null) {
                                                    var hit: Int? = null
                                                    var bestDist = Float.MAX_VALUE
                                                    telemetryList.forEachIndexed { idx, item ->
                                                        val pt = projectLonLat(item.node.lon, item.node.lat, w, h)
                                                        val d = hypot(pos.x - pt.x, pos.y - pt.y)
                                                        if (d < 95f && d < bestDist) {
                                                            bestDist = d
                                                            hit = idx
                                                        }
                                                    }
                                                    hoveredIdx = hit
                                                }
                                            }
                                            PointerEventType.Exit,
                                            PointerEventType.Release -> {
                                                hoveredIdx = null
                                            }
                                            else -> Unit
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
                                        if (dist < closestDist && dist < 95f) {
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

                        // Fiber-optic curved backbone routes + traveling telemetry packet beacons
                        if (cairoPt != null) {
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), phase = -pulseProgress * 36f)
                            projected.drop(1).forEachIndexed { targetIdx, target ->
                                val nodeIdx = targetIdx + 1
                                val isHighlighted = hoveredIdx == nodeIdx || selectedIdx == nodeIdx
                                val ctrlX = (cairoPt.x + target.x) / 2f
                                val ctrlY = (minOf(cairoPt.y, target.y) - h * 0.16f).coerceAtLeast(8f)
                                val arcPath = Path().apply {
                                    moveTo(cairoPt.x, cairoPt.y)
                                    quadraticTo(ctrlX, ctrlY, target.x, target.y)
                                }
                                val routeColor = if (isHighlighted) goldColor else primaryColor
                                drawPath(
                                    path = arcPath,
                                    color = routeColor.copy(alpha = if (isHighlighted) 0.92f else 0.48f),
                                    style = Stroke(width = (if (isHighlighted) 2.5f else 1.6f).dp.toPx(), pathEffect = dashEffect)
                                )

                                // Moving light packet on quadratic Bezier curve
                                val t = (packetProgress + targetIdx * 0.33f) % 1f
                                val oneMinusT = 1f - t
                                val packetX = oneMinusT * oneMinusT * cairoPt.x + 2f * oneMinusT * t * ctrlX + t * t * target.x
                                val packetY = oneMinusT * oneMinusT * cairoPt.y + 2f * oneMinusT * t * ctrlY + t * t * target.y
                                val packetPos = Offset(packetX, packetY)
                                drawCircle(
                                    color = routeColor.copy(alpha = 0.32f),
                                    radius = 5.dp.toPx(),
                                    center = packetPos
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 2.2.dp.toPx(),
                                    center = packetPos
                                )
                            }
                        }

                        // Dual staggered radar pulses + spring-animated hover glow for ALL nodes
                        projected.forEachIndexed { idx, pt ->
                            val isSelected = idx == selectedIdx
                            val isHovered = idx == hoveredIdx
                            val item = telemetryList[idx]
                            val nodeScale = perNodeScales.getOrElse(idx) { 1f }
                            val glowIntensity = perNodeGlows.getOrElse(idx) { 0.3f }

                            val beaconColor = when {
                                !item.isOnline -> extended.roseAccent
                                idx == 0 -> goldColor
                                isSelected -> emeraldColor
                                else -> primaryColor
                            }

                            val breathWave = 0.92f + 0.14f * sin((pulseProgress * 2.0 * PI + idx * 1.1)).toFloat()
                            val phaseA = (pulseProgress + idx * 0.25f) % 1f
                            val phaseB = (pulseProgress + idx * 0.25f + 0.5f) % 1f

                            // Staggered dual concentric radar pulse rings
                            val radiusA = (7f + 22f * phaseA).dp.toPx() * nodeScale
                            val alphaA = ((1f - phaseA) * (1f - phaseA)).coerceIn(0f, 1f) * (if (isHovered || isSelected) 0.82f else 0.52f)
                            drawCircle(
                                color = beaconColor.copy(alpha = alphaA),
                                radius = radiusA,
                                center = pt,
                                style = Stroke(width = (if (isHovered) 2.2f else 1.5f).dp.toPx())
                            )

                            val radiusB = (7f + 22f * phaseB).dp.toPx() * nodeScale
                            val alphaB = ((1f - phaseB) * (1f - phaseB)).coerceIn(0f, 1f) * (if (isHovered || isSelected) 0.55f else 0.34f)
                            drawCircle(
                                color = beaconColor.copy(alpha = alphaB),
                                radius = radiusB,
                                center = pt,
                                style = Stroke(width = 1.2.dp.toPx())
                            )

                            // Smooth radial aura glow (always active, intensifies smoothly on hover/selection)
                            val auraRadius = (20f * nodeScale * breathWave).dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        beaconColor.copy(alpha = 0.52f * glowIntensity),
                                        Color.Transparent
                                    ),
                                    center = pt,
                                    radius = auraRadius
                                ),
                                radius = auraRadius,
                                center = pt
                            )

                            // Inner breathing halo
                            drawCircle(
                                color = beaconColor.copy(alpha = 0.28f * glowIntensity + 0.14f),
                                radius = (9f * nodeScale * breathWave).dp.toPx(),
                                center = pt
                            )

                            // Core node marker with crisp focus rim
                            val coreRadius = (4.8f * nodeScale).dp.toPx()
                            drawCircle(
                                color = beaconColor,
                                radius = coreRadius,
                                center = pt
                            )
                            if (isSelected || isHovered) {
                                drawCircle(
                                    color = Color.White,
                                    radius = coreRadius + 1.5.dp.toPx(),
                                    center = pt,
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                        }
                    }

                    // Live floating hover/focus badge in HUD top corner
                    androidx.compose.animation.AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        val isHoverActive = hoveredIdx != null
                        val badgeAccent = if (isHoverActive) goldColor else emeraldColor
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = extended.hudBackground.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, badgeAccent.copy(alpha = 0.65f)),
                            modifier = Modifier.testTag("map_hover_callout")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isHoverActive) {
                                        if (language == AppLanguage.AR) "معاينة:" else "HOVER:"
                                    } else {
                                        if (language == AppLanguage.AR) "نشط:" else "ACTIVE:"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = badgeAccent
                                )
                                Text(
                                    text = "${focusedNode.node.code} • ${focusedNode.currentLatencyMs ?: focusedNode.node.latencyMs}ms",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = extended.hudText
                                )
                            }
                        }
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
                        color = emeraldColor
                    )
                }
            }
        }
    }
}

private fun projectLonLat(lon: Float, lat: Float, width: Float, height: Float): Offset {
    val x = ((lon + 180f) / 360f) * width
    val y = ((90f - lat) / 180f) * height
    return Offset(x.coerceIn(18f, width - 18f), y.coerceIn(18f, height - 18f))
}
