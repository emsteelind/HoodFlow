package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CalculationStandard
import com.example.domain.CountryJurisdiction
import com.example.domain.DimensionUnitSystem
import com.example.ui.HoodCalculatorUiState
import com.example.ui.components.DuctVelocityStatusPill
import com.example.ui.components.EngineeringSectionCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEngineeringColors
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale

@Composable
fun StandardsComparisonScreen(
    uiState: HoodCalculatorUiState,
    onSelectStandard: (CalculationStandard) -> Unit,
    onSelectCountry: (CountryJurisdiction) -> Unit,
    onToggleUnitSystem: () -> Unit,
    modifier: Modifier = Modifier
) {
    val countryResults = uiState.bundle.allCountryResults
    val activeCountry = uiState.input.selectedCountry
    val maxCountryFlow = countryResults.maxOfOrNull { it.flowM3PerHour }?.coerceAtLeast(1.0) ?: 1.0

    val results = uiState.bundle.allStandardResults
    val maxFlow = results.maxOfOrNull { it.flowM3PerHour }?.coerceAtLeast(1.0) ?: 1.0
    val activeStandard = uiState.input.selectedStandard
    val isImperial = uiState.input.unitSystem == DimensionUnitSystem.IMPERIAL
    val engColors = LocalEngineeringColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val effective = uiState.bundle.effectiveInput
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Country / Regional Code Cross-Comparison Bar Chart
            item {
                EngineeringSectionCard(
                    title = "${countryResults.size}-Country Code Cross-Comparison (${if (isImperial) "${fmt2(effective.hoodLengthM * 3.28084)}ft × ${fmt2(effective.hoodDepthM * 3.28084)}ft" else "${fmt2(effective.hoodLengthM)}m × ${fmt2(effective.hoodDepthM)}m"})",
                    icon = Icons.Outlined.Public,
                    trailing = {
                        OutlinedButton(
                            onClick = onToggleUnitSystem,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("compare_unit_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isImperial) "Imperial" else "Metric",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                ) {
                    Text(
                        text = "Cross-comparison across ${countryResults.size} jurisdictions: Europe (UK DW/172, EU EN 16282, Germany VDI 2052, France ERP GC, Italy, Spain, Netherlands, Switzerland, Nordics, Turkey, Russia), Middle East & Africa (GCC, Egypt/Levant, Israel, South Africa, Kenya & Africa), Asia-Pacific (Japan BSL, South Korea KOSHA, China GB 50736, Hong Kong Cap. 123F, Taiwan, Singapore SS 553/SCDF, Malaysia MS 1525, Indonesia SNI, Thailand EIT, Philippines RA 9514, Vietnam TCVN 5687, India NBC, Pakistan BCP, Australia AS 1668.2-2024, New Zealand NZBC G4), and Americas (US, Canada, Mexico, Brazil, Chile/Andean).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        countryResults.forEach { res ->
                            val ratio = (res.flowM3PerHour / maxCountryFlow).toFloat().coerceIn(0.08f, 1f)
                            val isActive = res.jurisdiction == activeCountry
                            val barBrush = if (isActive) {
                                Brush.horizontalGradient(
                                    listOf(engColors.royalGold, MaterialTheme.colorScheme.secondary)
                                )
                            } else {
                                Brush.horizontalGradient(
                                    listOf(
                                        engColors.royalStart.copy(alpha = 0.78f),
                                        engColors.royalEnd.copy(alpha = 0.78f)
                                    )
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isActive) {
                                            "★ ${res.jurisdiction.countryName} (${res.jurisdiction.shortCode})"
                                        } else {
                                            "${res.jurisdiction.countryName} (${res.jurisdiction.shortCode})"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (isImperial) {
                                            "${fmt0(res.flowCfm)} CFM • ${fmt0(res.ductVelocityFpm)} fpm"
                                        } else {
                                            "${fmt0(res.flowM3PerHour)} m³/h • ${fmt2(res.ductVelocityMs)} m/s"
                                        },
                                        style = MonoMetricStyle.copy(fontSize = 12.sp),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(11.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(barBrush)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Country Regulatory & Calculation Cards
            items(countryResults, key = { "country_${it.jurisdiction.name}" }) { res ->
                val j = res.jurisdiction
                val isActive = j == activeCountry
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isActive) {
                            engColors.royalGoldSoft.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(
                        width = if (isActive) 1.6.dp else 1.dp,
                        color = if (isActive) engColors.royalGold else MaterialTheme.colorScheme.outlineVariant
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 3.dp else 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${j.countryName} [${j.shortCode}]",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = j.governingCodes,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (!res.meetsCountryMinDuctVelocity) {
                                    engColors.alertContainer
                                } else if (res.exceedsCountryMaxDuctVelocity) {
                                    engColors.warnContainer
                                } else {
                                    engColors.passContainer
                                }
                            ) {
                                Text(
                                    text = when {
                                        !res.meetsCountryMinDuctVelocity -> "BELOW MIN DUCT"
                                        res.exceedsCountryMaxDuctVelocity -> "HIGH DUCT VEL"
                                        else -> "CODE COMPLIANT"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        !res.meetsCountryMinDuctVelocity -> engColors.alert
                                        res.exceedsCountryMaxDuctVelocity -> engColors.warn
                                        else -> engColors.pass
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactMetricChip(
                                label = if (isImperial) "FLOW (CFM)" else "FLOW (m³/h)",
                                value = if (isImperial) "${fmt0(res.flowCfm)} CFM" else "${fmt0(res.flowM3PerHour)} m³/h",
                                modifier = Modifier.weight(1f)
                            )
                            CompactMetricChip(
                                label = if (isImperial) "MUA (CFM)" else "FLOW (L/s)",
                                value = if (isImperial) "${fmt0(res.makeUpAirCfm)} CFM" else "${fmt0(res.flowLitersPerSec)} L/s",
                                modifier = Modifier.weight(1f)
                            )
                            CompactMetricChip(
                                label = if (isImperial) "DUCT (fpm)" else "FACE / DUCT",
                                value = if (isImperial) {
                                    "${fmt0(res.ductVelocityFpm)} fpm"
                                } else {
                                    "${fmt2(res.faceVelocityMs)} / ${fmt2(res.ductVelocityMs)} m/s"
                                },
                                modifier = Modifier.weight(1.2f)
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Basis: ${res.governingBasis} (Duct Limit: ${fmt2(j.minDuctVelocityMs)}–${fmt2(j.maxDuctVelocityMs)} m/s)",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = j.formulaSummary,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        j.regulatoryHighlights.forEach { reg ->
                            Row(
                                modifier = Modifier.padding(vertical = 2.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Gavel,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(13.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = reg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        if (isActive) {
                            OutlinedButton(
                                onClick = { onSelectCountry(j) },
                                enabled = false,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Active Country Regulation (${j.shortCode})")
                            }
                        } else {
                            Button(
                                onClick = { onSelectCountry(j) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("select_country_${j.name.lowercase()}")
                            ) {
                                Text("Apply ${j.countryName} Code")
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }

            // 3. 5-Standard Core Engineering Method Cross-Check
            item {
                EngineeringSectionCard(
                    title = "5-Standard Core Engineering Cross-Check",
                    icon = Icons.Outlined.CompareArrows
                ) {
                    Text(
                        text = "Side-by-side extraction flow rates in m³/h, CFM, and m/s velocities using identical hood geometry, cooking duty (${uiState.input.duty.shortLabel}), and duct sizing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        results.forEach { res ->
                            val ratio = (res.flowM3PerHour / maxFlow).toFloat().coerceIn(0.08f, 1f)
                            val isActive = res.standard == activeStandard
                            val barBrush = if (isActive) {
                                Brush.horizontalGradient(
                                    listOf(engColors.royalGold, MaterialTheme.colorScheme.secondary)
                                )
                            } else {
                                Brush.horizontalGradient(
                                    listOf(
                                        engColors.royalStart.copy(alpha = 0.78f),
                                        engColors.royalEnd.copy(alpha = 0.78f)
                                    )
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isActive) "★ ${res.standard.shortName} (Active)" else res.standard.shortName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${fmt0(res.flowM3PerHour)} m³/h • ${fmt0(res.flowCfm)} CFM • ${fmt2(res.ductVelocityMs)} m/s",
                                        style = MonoMetricStyle.copy(fontSize = 12.sp),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(barBrush)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(results, key = { it.standard.name }) { res ->
                val isActive = res.standard == activeStandard
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isActive) {
                            engColors.royalGoldSoft.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(
                        width = if (isActive) 1.6.dp else 1.dp,
                        color = if (isActive) engColors.royalGold else MaterialTheme.colorScheme.outlineVariant
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 3.dp else 1.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${res.standard.shortName} — ${res.standard.editionLabel}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${res.standard.fullTitle} (${res.standard.region})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            DuctVelocityStatusPill(status = res.ductVelocityStatus)
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactMetricChip(
                                label = "FLOW (m³/h)",
                                value = "${fmt0(res.flowM3PerHour)} m³/h",
                                modifier = Modifier.weight(1f)
                            )
                            CompactMetricChip(
                                label = "FLOW (CFM)",
                                value = "${fmt0(res.flowCfm)} CFM",
                                modifier = Modifier.weight(1f)
                            )
                            CompactMetricChip(
                                label = "FACE / DUCT",
                                value = "${fmt2(res.faceVelocityMs)} / ${fmt2(res.ductVelocityMs)} m/s",
                                modifier = Modifier.weight(1.2f)
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = "Governing: ${res.governingBasis}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = res.standard.formulaSummary,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(10.dp))

                        if (isActive) {
                            OutlinedButton(
                                onClick = { onSelectStandard(res.standard) },
                                enabled = false,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Active Primary Standard")
                            }
                        } else {
                            Button(
                                onClick = { onSelectStandard(res.standard) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("select_compare_${res.standard.name.lowercase()}")
                            ) {
                                Text("Use ${res.standard.shortName} & View Calculator")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun CompactMetricChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MonoMetricStyle.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
