package com.example.ui.components

import android.content.Intent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.BrandConstants
import com.example.domain.CryptoTimestampEngine
import com.example.domain.LiveTimeSnapshot
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SovereignGold

@Composable
fun BrandIdentityShowcaseWidget(
    language: AppLanguage,
    liveTime: LiveTimeSnapshot,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedMode by remember { mutableIntStateOf(0) }
    val primary = MaterialTheme.colorScheme.primary

    val infiniteTransition = rememberInfiniteTransition(label = "brand_showcase_pulse")
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "brand_ring_rot"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("brand_identity_showcase_card"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.5.dp,
            Brush.linearGradient(listOf(AlphaTheme.colors.goldAccent.copy(alpha = 0.85f), primary.copy(alpha = 0.75f)))
        )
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
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = AlphaTheme.colors.goldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (language == AppLanguage.AR) "الهوية البصرية والشعار الرسمي 2030" else "Official 2030 Sovereign Brand Showcase",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${BrandConstants.PLATFORM_SHORT} × ${if (language == AppLanguage.AR) BrandConstants.HOSTING_APP_NAME_AR else BrandConstants.HOSTING_APP_NAME_EN}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = AlphaTheme.colors.goldAccent
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AlphaTheme.colors.goldContainer,
                    border = BorderStroke(1.dp, AlphaTheme.colors.goldAccent.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "ADP · 7.7",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = AlphaTheme.colors.goldAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = if (language == AppLanguage.AR) {
                    listOf("الدرع السيادي", "الأيقونة التكيفية", "رؤية 2030")
                } else {
                    listOf("Crest", "App Icon", "2030 Stack")
                }
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedMode == idx,
                        onClick = { selectedMode = idx },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("brand_mode_chip_$idx")
                    )
                }
            }

            when (selectedMode) {
                0 -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF040C19))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_brand_crest_2030),
                            contentDescription = "${BrandConstants.PLATFORM_NAME} 2030 Crest",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color(0xFF040C19).copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
                        ) {
                            Text(
                                text = BrandConstants.PLATFORM_NAME,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = primary
                            )
                            Text(
                                text = "${BrandConstants.HOSTING_APP_NAME_AR}  ×  ${BrandConstants.HOSTING_APP_NAME_EN}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
                1 -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF040C19),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(116.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    rotate(ringRotation, pivot = Offset(size.width / 2f, size.height / 2f)) {
                                        drawCircle(
                                            brush = Brush.sweepGradient(listOf(SovereignGold, primary, SovereignGold)),
                                            radius = size.minDimension * 0.48f,
                                            style = Stroke(
                                                width = 2.dp.toPx(),
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f), 0f)
                                            )
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    border = BorderStroke(1.5.dp, SovereignGold),
                                    color = Color(0xFF040C19),
                                    modifier = Modifier.size(88.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_sovereign_icon_src),
                                        contentDescription = "Official Adaptive Launcher Icon",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (language == AppLanguage.AR) "دمج الهرم الفرعوني والسحابة العصبية" else "Neo-Pharaonic & Neural Cloud Crest",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = if (language == AppLanguage.AR) {
                                        "أجنحة حورس الذهبية + نواة سحابة دوبامين السماوية + زجاج أوبسيديان #040C19 للأيقونة التكيفية."
                                    } else {
                                        "Brushed Gold wings + Pulse Cyan cloud core anchored on Obsidian #040C19 adaptive canvas."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                        }
                    }
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrandPillarRow(
                            icon = Icons.Filled.Layers,
                            title = if (language == AppLanguage.AR) "تصميم مكاني زجاجي 2030" else "2030 Spatial Glass & Symmetry",
                            detail = if (language == AppLanguage.AR) "دمج ثنائي اللغة بدون تداخل عبر كل الشاشات والويب" else "Resolution-independent SVG & adaptive Compose lockups",
                            tint = primary
                        )
                        BrandPillarRow(
                            icon = Icons.Filled.Shield,
                            title = if (language == AppLanguage.AR) "هوية سيادية مقاومة للانتحال" else "Anti-Spoofing Cryptographic Identity",
                            detail = if (language == AppLanguage.AR) "توقيع SHA-256 مرتبط بختم AboYoussefJokerEgypt 7.7" else "Anchored to SHA-256 seals & Cairo/UTC atomic timestamps",
                            tint = AlphaTheme.colors.goldAccent
                        )
                        BrandPillarRow(
                            icon = Icons.Filled.Verified,
                            title = if (language == AppLanguage.AR) "توحيد ألوان النخبة VIP" else "Synchronized VIP Aura Spectrum",
                            detail = if (language == AppLanguage.AR) "تفاعل فوري بين ألوان التطبيق والموقع والدرع" else "Synced Cyan, Emerald & Sovereign Gold luminescence",
                            tint = AlphaTheme.colors.emeraldAccent
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    val proof = CryptoTimestampEngine.sha256Hex(
                        "${BrandConstants.PLATFORM_NAME}|${BrandConstants.HOSTING_APP_NAME_EN}|${BrandConstants.BRAND_SIGNATURE}|${liveTime.utcIso}"
                    )
                    val summary = buildString {
                        appendLine("OFFICIAL BRAND IDENTITY • VISION 2030")
                        appendLine("Platform: ${BrandConstants.PLATFORM_NAME}")
                        appendLine("Hosting Suite: ${BrandConstants.HOSTING_APP_NAME_EN} (${BrandConstants.HOSTING_APP_NAME_AR})")
                        appendLine("Rights & Signature: ${BrandConstants.BRAND_SIGNATURE}")
                        appendLine("Cairo Time: ${liveTime.cairoDate} ${liveTime.cairoTime}")
                        appendLine("UTC: ${liveTime.utcIso}")
                        append("SHA-256 Identity Proof: $proof")
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "${BrandConstants.PLATFORM_NAME} Brand Identity")
                        putExtra(Intent.EXTRA_TEXT, summary)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Official Brand Identity"))
                },
                border = BorderStroke(1.dp, AlphaTheme.colors.goldAccent.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("share_brand_identity_button")
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, tint = AlphaTheme.colors.goldAccent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (language == AppLanguage.AR) "مشاركة بطاقة الهوية الرسمية الموثقة" else "Share Verified 2030 Brand Identity",
                    color = AlphaTheme.colors.goldAccent
                )
            }
        }
    }
}

@Composable
private fun BrandPillarRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    detail: String,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = tint.copy(alpha = 0.16f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
