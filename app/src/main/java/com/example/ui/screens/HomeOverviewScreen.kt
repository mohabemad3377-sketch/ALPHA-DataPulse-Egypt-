package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.AudienceSegment
import com.example.domain.BrandConstants
import com.example.domain.DomainWhoisRecord
import com.example.domain.HostingCatalog
import com.example.domain.HostingPlan
import com.example.domain.LiveTimeSnapshot
import com.example.domain.NodeTelemetry
import com.example.domain.ServiceRoute
import com.example.domain.VipAccentTheme
import com.example.ui.components.BrandIdentityShowcaseWidget
import com.example.ui.components.CopyrightSealFooterCard
import com.example.ui.components.DomainWhoisWidget
import com.example.ui.components.LuxuryWebDesignAndBenchmarkWidget
import com.example.ui.components.ScreenShowcaseGalleryWidget
import com.example.ui.components.VipAccentPickerCard
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SovereignGold

@Composable
fun HomeOverviewScreen(
    language: AppLanguage,
    vipAccent: VipAccentTheme,
    liveTime: LiveTimeSnapshot,
    certificateCount: Int,
    orderCount: Int,
    telemetryList: List<NodeTelemetry>,
    isWhoisLoading: Boolean,
    whoisRecord: DomainWhoisRecord?,
    onSelectVipAccent: (VipAccentTheme) -> Unit,
    onLookupDomain: (String, String) -> Unit,
    onReserveDomain: (String) -> Unit,
    onSealWhoisProof: (DomainWhoisRecord) -> Unit,
    onSelectSegmentAndOpenPlans: (AudienceSegment) -> Unit,
    onSelectLuxuryWebPlan: (HostingPlan) -> Unit,
    onOpenTelemetry: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenWebPortal: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenMemberKyc: () -> Unit = onOpenVault,
    onShowMessage: (String) -> Unit = {}
) {
    val extended = AlphaTheme.colors
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .testTag("home_lazy_column"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                HeroBannerCard(
                    language = language,
                    onExplorePlans = { onSelectSegmentAndOpenPlans(AudienceSegment.ALL) },
                    onOpenWebPortal = onOpenWebPortal
                )
            }

            item {
                PlatformStatsRow(
                    language = language,
                    certificateCount = certificateCount,
                    orderCount = orderCount
                )
            }

            item {
                BrandIdentityShowcaseWidget(
                    language = language,
                    liveTime = liveTime
                )
            }

            item {
                TelemetryQuickLaunchCard(
                    language = language,
                    telemetryList = telemetryList,
                    onOpenTelemetry = onOpenTelemetry
                )
            }

            item {
                VipAccentPickerCard(
                    language = language,
                    selectedAccent = vipAccent,
                    onSelectAccent = onSelectVipAccent
                )
            }

            item {
                ScreenShowcaseGalleryWidget(
                    language = language,
                    onShowMessage = onShowMessage
                )
            }

            item {
                DomainWhoisWidget(
                    language = language,
                    isLoading = isWhoisLoading,
                    whoisRecord = whoisRecord,
                    onLookup = onLookupDomain,
                    onReserveDomain = onReserveDomain,
                    onSealWhoisProof = onSealWhoisProof
                )
            }

            item {
                LuxuryWebDesignAndBenchmarkWidget(
                    language = language,
                    onSelectWebPackage = onSelectLuxuryWebPlan
                )
            }

            item {
                SectionHeader(
                    title = if (language == AppLanguage.AR) "أحدث تقنيات الفخامة والاعتمادية" else "Latest Luxury & Enterprise Tech Stack",
                    subtitle = if (language == AppLanguage.AR) "معايير هندسية متقدمة تجذب المنظمات الدولية والشركات" else "Cutting-edge engineering built for global institutions & quality"
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(HostingCatalog.techArchitecture, key = { it.id }) { tech ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.width(230.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Memory,
                                        contentDescription = null,
                                        tint = extended.goldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = tech.metric,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = tech.title.get(language),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tech.description.get(language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = if (language == AppLanguage.AR) "حلول استضافة دوبامين لكل فئة" else "Dopamine Hosting By Audience",
                    subtitle = if (language == AppLanguage.AR) "اختر قطاعك لعرض أفضل الباقات وحاسبة الأسعار" else "Select your tier to explore flagship packages & cost calculator"
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AudiencePillarCard(
                        icon = Icons.Filled.Business,
                        title = if (language == AppLanguage.AR) "الشركات والمؤسسات والمنظمات الدولية" else "Global Enterprises & International Orgs",
                        description = if (language == AppLanguage.AR) {
                            "باقة النخبة الدولية السيادية، حماية 2.5 Tbps Anti-DDoS، وتوثيق زمني ضد التلاعب."
                        } else {
                            "International Sovereign Flagship clusters, 2.5 Tbps DDoS defense & HSM compliance."
                        },
                        accent = MaterialTheme.colorScheme.primary,
                        tag = "pillar_enterprise_card",
                        onClick = { onSelectSegmentAndOpenPlans(AudienceSegment.ENTERPRISE) }
                    )
                    AudiencePillarCard(
                        icon = Icons.Filled.Code,
                        title = if (language == AppLanguage.AR) "الفريلانسرز والمطورون والوكالات" else "Freelancers, Developers & Agencies",
                        description = if (language == AppLanguage.AR) {
                            "استضافة حتى 25 مشروع عميل، CI/CD سريع، وتسليم موثق بختم AboYoussefJokerEgypt 7.7."
                        } else {
                            "Host up to 25 client builds, Git/Docker pipelines & sealed client delivery proofs."
                        },
                        accent = extended.goldAccent,
                        tag = "pillar_freelancer_card",
                        onClick = { onSelectSegmentAndOpenPlans(AudienceSegment.FREELANCER) }
                    )
                    AudiencePillarCard(
                        icon = Icons.Filled.Person,
                        title = if (language == AppLanguage.AR) "الأفراد وصناع المحتوى" else "Individuals & Digital Creators",
                        description = if (language == AppLanguage.AR) {
                            "مواقع شخصية فائقة السرعة، توزيع إلكتروني مؤمن، وحفظ حقوق النشر للملفات."
                        } else {
                            "Ultra-fast personal sites, secure digital distribution & creator copyright protection."
                        },
                        accent = extended.emeraldAccent,
                        tag = "pillar_individual_card",
                        onClick = { onSelectSegmentAndOpenPlans(AudienceSegment.INDIVIDUAL) }
                    )
                }
            }

            item {
                SectionHeader(
                    title = if (language == AppLanguage.AR) "الكتالوج الموحد لخدمات التطبيق (عربي / English)" else "Unified Application Services Catalog (AR / EN)",
                    subtitle = if (language == AppLanguage.AR) {
                        "اضغط على أي خدمة للانتقال المباشر إلى أدواتها الحقيقية"
                    } else {
                        "Tap any service card to launch its live operational module"
                    }
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HostingCatalog.services.forEach { srv ->
                        val (icon, tint) = when (srv.id) {
                            "srv_vps" -> Icons.Filled.Dns to MaterialTheme.colorScheme.primary
                            "srv_web_arch" -> Icons.Filled.Language to extended.goldAccent
                            "srv_copyright" -> Icons.Filled.VerifiedUser to extended.emeraldAccent
                            "srv_ssl_dns" -> Icons.Filled.Security to extended.azureAccent
                            "srv_anycast" -> Icons.Filled.Sensors to MaterialTheme.colorScheme.primary
                            "srv_member_kyc" -> Icons.Filled.Badge to extended.goldAccent
                            else -> Icons.Filled.CloudDone to extended.emeraldAccent
                        }
                        val clickAction: () -> Unit = when (srv.route) {
                            ServiceRoute.PLANS -> { { onSelectSegmentAndOpenPlans(AudienceSegment.ALL) } }
                            ServiceRoute.TELEMETRY -> onOpenTelemetry
                            ServiceRoute.VAULT -> onOpenVault
                            ServiceRoute.KYC -> onOpenMemberKyc
                            ServiceRoute.PORTAL -> onOpenWebPortal
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable(onClick = clickAction)
                                .testTag("service_card_${srv.id}"),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, tint.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = tint.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = srv.tag.get(language),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = tint,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Text(
                                            text = srv.metric,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = tint.copy(alpha = 0.15f),
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = srv.title.get(language),
                                                tint = tint,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = srv.title.get(language),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = srv.description.get(language),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onOpenMemberKyc,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("home_open_member_kyc_button"),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, extended.emeraldAccent)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Badge,
                        contentDescription = null,
                        tint = extended.emeraldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "تسجيل الأعضاء ولوحة مراجعة المطورين KYC" else "Member Onboarding & Developer KYC Review",
                        color = extended.emeraldAccent
                    )
                }
            }

            item {
                OutlinedButton(
                    onClick = onOpenVault,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("home_open_vault_button"),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, extended.goldAccent)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = extended.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "افتح خزنة التوثيق وتحميل الإيصالات" else "Open Copyright Vault & Download Receipts",
                        color = extended.goldAccent
                    )
                }
            }

            item {
                CopyrightSealFooterCard(language = language, liveTime = liveTime)
            }
        }
    }
}

@Composable
private fun HeroBannerCard(
    language: AppLanguage,
    onExplorePlans: () -> Unit,
    onOpenWebPortal: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_datacenter),
                contentDescription = "ALPHA DATAPULSE EGYPT HOSTING Data Center",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF060C18).copy(alpha = 0.45f),
                                Color(0xFF060C18).copy(alpha = 0.94f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SovereignGold.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, SovereignGold.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = SovereignGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${BrandConstants.BRAND_SIGNATURE} • LUXURY CLOUD",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = SovereignGold
                        )
                    }
                }
                Text(
                    text = if (language == AppLanguage.AR) {
                        "استضافة دوبامين السحابية"
                    } else {
                        "Dopamine Cloud Hosting"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = if (language == AppLanguage.AR) {
                        "أحدث تقنيات الحوسبة السحابية والفخامة الرقمية للشركات والمنظمات الدولية والأفراد والمستقلين."
                    } else {
                        "Next-gen cloud architecture & luxury digital precision for international organizations, freelancers & creators."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onExplorePlans,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hero_explore_plans_button"),
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (language == AppLanguage.AR) "الباقات والحاسبة" else "Plans & Calc",
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenWebPortal,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hero_open_portal_button"),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f))
                    ) {
                        Icon(
                            Icons.Filled.Language,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (language == AppLanguage.AR) "الموقع" else "Web Portal",
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatformStatsRow(
    language: AppLanguage,
    certificateCount: Int,
    orderCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatBox(
            value = "99.999%",
            label = if (language == AppLanguage.AR) "توافر السحابة" else "Cloud SLA",
            modifier = Modifier.weight(1f)
        )
        StatBox(
            value = "$certificateCount",
            label = if (language == AppLanguage.AR) "وثائق مختومة" else "Sealed Docs",
            modifier = Modifier.weight(1f)
        )
        StatBox(
            value = "$orderCount",
            label = if (language == AppLanguage.AR) "طلبات استضافة" else "Host Orders",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatBox(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AudiencePillarCard(
    icon: ImageVector,
    title: String,
    description: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun TelemetryQuickLaunchCard(
    language: AppLanguage,
    telemetryList: List<NodeTelemetry>,
    onOpenTelemetry: () -> Unit
) {
    val extended = AlphaTheme.colors
    val onlineCount = telemetryList.count { it.isOnline }
    val avgRtt = telemetryList.mapNotNull { it.currentLatencyMs }.takeIf { it.isNotEmpty() }?.average()?.toInt()

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, extended.emeraldAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Filled.Sensors,
                        contentDescription = null,
                        tint = extended.emeraldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (language == AppLanguage.AR) "مركز القياس المباشر و SSL/DNS" else "Live Telemetry & SSL/DNS Hub",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "خريطة العقد، مخطط 60 ثانية، طرفية البينغ، وفاحص الشهادات"
                            } else {
                                "Anycast map, 60s latency chart, ping terminal & TLS/DNS inspector"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = extended.emeraldContainer,
                    border = BorderStroke(1.dp, extended.emeraldAccent)
                ) {
                    Text(
                        text = "$onlineCount/${telemetryList.size} • ${avgRtt?.let { "${it}ms" } ?: "LIVE"}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = extended.emeraldAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Button(
                onClick = onOpenTelemetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("home_open_telemetry_button"),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (language == AppLanguage.AR) "فتح شاشة القياس والشهادات" else "Open Live Telemetry & SSL/DNS Tab"
                )
            }
        }
    }
}
