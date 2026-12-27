package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.DomainStatus
import com.example.domain.DomainWhoisRecord
import com.example.domain.DomainWhoisService
import com.example.ui.theme.AlphaTheme
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun DomainWhoisWidget(
    language: AppLanguage,
    isLoading: Boolean,
    whoisRecord: DomainWhoisRecord?,
    onLookup: (String, String) -> Unit,
    onReserveDomain: (String) -> Unit,
    onSealWhoisProof: (DomainWhoisRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var domainInput by remember { mutableStateOf("alphadatapulse") }
    var selectedTld by remember { mutableStateOf(".com") }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("domain_whois_widget"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (language == AppLanguage.AR) "فحص النطاقات وبيانات WHOIS العالمية" else "Global Domain Availability & WHOIS Lookup",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (language == AppLanguage.AR) "استعلام فوري عبر RDAP و DNS لأشهر الامتدادات العالمية" else "Live RDAP & DNS-over-HTTPS registry verification across global TLDs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = domainInput,
                    onValueChange = { domainInput = it },
                    label = { Text(if (language == AppLanguage.AR) "اسم النطاق" else "Domain Name") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("whois_domain_input")
                )
                Button(
                    onClick = { onLookup(domainInput, selectedTld) },
                    enabled = !isLoading,
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("whois_lookup_button"),
                    shape = MaterialTheme.shapes.small
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (language == AppLanguage.AR) "فحص" else "Lookup")
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DomainWhoisService.supportedTlds) { tld ->
                    FilterChip(
                        selected = selectedTld == tld,
                        onClick = { selectedTld = tld },
                        label = { Text(tld, fontFamily = JetBrainsMonoFontFamily) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("tld_chip_${tld.removePrefix(".")}")
                    )
                }
            }

            if (whoisRecord != null) {
                WhoisResultCard(
                    record = whoisRecord,
                    language = language,
                    onReserve = { onReserveDomain(whoisRecord.fqdn) },
                    onSealProof = { onSealWhoisProof(whoisRecord) }
                )
            }
        }
    }
}

@Composable
private fun WhoisResultCard(
    record: DomainWhoisRecord,
    language: AppLanguage,
    onReserve: () -> Unit,
    onSealProof: () -> Unit
) {
    val extended = AlphaTheme.colors
    val badgeColor = when (record.status) {
        DomainStatus.AVAILABLE -> extended.emeraldAccent
        DomainStatus.REGISTERED -> extended.goldAccent
        DomainStatus.ERROR -> extended.roseAccent
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = record.fqdn,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeColor.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (record.status == DomainStatus.ERROR) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (record.status) {
                                DomainStatus.AVAILABLE -> if (language == AppLanguage.AR) "متاح للتسجيل" else "Available"
                                DomainStatus.REGISTERED -> if (language == AppLanguage.AR) "مسجل (WHOIS)" else "Registered"
                                DomainStatus.ERROR -> if (language == AppLanguage.AR) "تعذر الاتصال" else "Unavailable"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor
                        )
                    }
                }
            }

            if (record.errorMessage != null) {
                Text(
                    text = record.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.roseAccent
                )
            } else {
                Text(
                    text = "${if (language == AppLanguage.AR) "المسجل:" else "Registrar:"} ${record.registrar}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${if (language == AppLanguage.AR) "التسجيل:" else "Created:"} ${record.registeredAt}  •  ${if (language == AppLanguage.AR) "الانتهاء:" else "Expires:"} ${record.expiresAt}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (record.nameservers.isNotEmpty()) {
                    Text(
                        text = "NS: ${record.nameservers.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (record.resolvedIps.isNotEmpty()) {
                    Text(
                        text = "IP: ${record.resolvedIps.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.emeraldAccent
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onReserve,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("whois_reserve_button"),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "ربط باستضافة" else "Host Domain",
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onSealProof,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("whois_seal_button"),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, extended.goldAccent)
                ) {
                    Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = extended.goldAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (language == AppLanguage.AR) "توثيق WHOIS" else "Seal WHOIS",
                        color = extended.goldAccent,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
