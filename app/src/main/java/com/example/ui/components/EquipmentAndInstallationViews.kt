package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DimensionUnitSystem
import com.example.domain.FullCalculationBundle
import com.example.domain.RcpIntersectionType
import com.example.domain.VentlessRecirculationGuidance
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEngineeringColors
import java.util.Locale

@Composable
fun EquipmentTransparencyTable(
    bundle: FullCalculationBundle,
    modifier: Modifier = Modifier
) {
    val effective = bundle.effectiveInput
    val primary = bundle.primaryResult
    val rec = bundle.hoodRecommendation
    val isImperial = effective.unitSystem == DimensionUnitSystem.IMPERIAL
    val engColors = LocalEngineeringColors.current
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("equipment_transparency_table"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
            ) {
                // Header Row
                Row(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TableHeaderCell("#", 28.dp)
                    TableHeaderCell("Equipment & DW/172 Status", 220.dp)
                    TableHeaderCell("Fuel", 60.dp)
                    TableHeaderCell("Qty", 36.dp)
                    TableHeaderCell(if (isImperial) "Dim L×D (in)" else "Dim L×D (mm)", 114.dp)
                    TableHeaderCell("Unit kW", 62.dp)
                    TableHeaderCell("Total kW", 68.dp)
                    TableHeaderCell("m³/s/m²", 64.dp)
                    TableHeaderCell("Coeff", 58.dp)
                }

                if (effective.useApplianceSchedule && effective.appliances.isNotEmpty()) {
                    effective.appliances.forEachIndexed { idx, app ->
                        val rowBg = if (idx % 2 == 1) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        } else {
                            Color.Transparent
                        }
                        val dimText = if (isImperial) {
                            "${fmt1(app.lengthMm / 25.4)}×${fmt1(app.depthMm / 25.4)}\""
                        } else {
                            "${fmt0(app.lengthMm)}×${fmt0(app.depthMm)}"
                        }
                        val isGoverningCoeff =
                            app.airflowCoefficient >= primary.maxEquipmentCoefficient - 0.001 &&
                                primary.maxEquipmentCoefficient > 1.0
                        val hpTag = if (app.highPressureSteam) " • HP Steam" else ""
                        val statusTag = if (app.isSpecialNonDw172Equipment) "Special" else "DW/172"
                        val activeAreaCoeff = app.activeDw172CoeffM3sPerM2()
                        val areaCoeffText = when {
                            activeAreaCoeff != null -> fmt2(activeAreaCoeff)
                            app.requiresManufacturerData -> "Mfr"
                            else -> "—"
                        }

                        Row(
                            modifier = Modifier
                                .background(rowBg)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TableMonoCell("${idx + 1}", 28.dp)
                            Column(modifier = Modifier.width(220.dp).padding(end = 6.dp)) {
                                Text(
                                    text = app.name,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$statusTag • ${app.originRegionTag} • ${app.duty.shortLabel}$hpTag",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = when {
                                        app.highPressureSteam -> MaterialTheme.colorScheme.tertiary
                                        app.isSpecialNonDw172Equipment -> MaterialTheme.colorScheme.secondary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TableBodyCell(app.fuelType.shortLabel, 60.dp)
                            TableMonoCell("${app.quantity}", 36.dp)
                            TableMonoCell(dimText, 114.dp)
                            TableMonoCell(fmt1(app.powerKw), 62.dp)
                            TableMonoCell(fmt1(app.powerKw * app.quantity), 68.dp, bold = true)
                            TableMonoCell(
                                text = areaCoeffText,
                                width = 64.dp,
                                color = if (app.requiresManufacturerData && activeAreaCoeff == null) engColors.warn else MaterialTheme.colorScheme.onSurface
                            )
                            TableMonoCell(
                                text = "${fmt2(app.airflowCoefficient)}×",
                                width = 58.dp,
                                bold = isGoverningCoeff,
                                color = if (isGoverningCoeff) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableMonoCell("1", 28.dp)
                        TableBodyCell("Manual Thermal Load Override (${effective.duty.shortLabel})", 220.dp)
                        TableBodyCell(effective.fuelType.shortLabel, 60.dp)
                        TableMonoCell("—", 36.dp)
                        TableMonoCell("Manual Hood", 114.dp)
                        TableMonoCell("—", 62.dp)
                        TableMonoCell(fmt1(effective.effectiveConnectedKw), 68.dp, bold = true)
                        TableMonoCell("—", 64.dp)
                        TableMonoCell("1.00×", 58.dp)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }

                // Totals Footer Row
                val totalQty = if (effective.useApplianceSchedule) effective.appliances.sumOf { it.quantity } else 0
                val footprintText = if (isImperial) {
                    "${fmt1(rec.totalEquipmentLengthMm / 25.4)}×${fmt1(rec.maxEquipmentDepthMm / 25.4)}\""
                } else {
                    "${fmt0(rec.totalEquipmentLengthMm)}×${fmt0(rec.maxEquipmentDepthMm)}"
                }
                Row(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.50f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TableMonoCell("Σ", 28.dp, bold = true)
                    TableBodyCell("TOTAL CONNECTED SCHEDULE (OVERHANG +${rec.recommendedOverhangMm} mm)", 220.dp, bold = true)
                    TableBodyCell(effective.fuelType.shortLabel, 60.dp, bold = true)
                    TableMonoCell(if (totalQty > 0) "$totalQty" else "—", 36.dp, bold = true)
                    TableMonoCell(footprintText, 114.dp, bold = true)
                    TableMonoCell("—", 62.dp)
                    TableMonoCell("${fmt1(effective.effectiveConnectedKw)} kW", 68.dp, bold = true, color = MaterialTheme.colorScheme.primary)
                    TableMonoCell("—", 64.dp)
                    TableMonoCell("${fmt2(primary.maxEquipmentCoefficient)}×", 58.dp, bold = true, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Transparent Calculation Link Strip
        Surface(
            shape = MaterialTheme.shapes.small,
            color = engColors.passContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, engColors.pass.copy(alpha = 0.45f))
        ) {
            Text(
                text = "Airflow Calculation Transparency (${primary.standard.shortName}): " +
                    "Connected Load ${fmt1(effective.effectiveConnectedKw)} kW × Simultaneity φ=${fmt2(effective.simultaneityFactor)} " +
                    "→ Convective Q_c = ${fmt1(primary.sensibleConvectiveKw)} kW | " +
                    "Base Flow ${fmt0(primary.baseFlowBeforeCoefficientM3h)} m³/h × Max Coeff ${fmt2(primary.maxEquipmentCoefficient)}× (${primary.governingCoefficientEquipment}) " +
                    "= ${fmt0(primary.flowM3PerHour)} m³/h (${fmt0(primary.flowCfm)} CFM).",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun HoodInstallationDetailsCard(
    bundle: FullCalculationBundle,
    modifier: Modifier = Modifier
) {
    val effective = bundle.effectiveInput
    val geom = bundle.installationGeometry
    val rec = bundle.hoodRecommendation
    val isImperial = effective.unitSystem == DimensionUnitSystem.IMPERIAL
    val engColors = LocalEngineeringColors.current

    val rcpBadgeColor = when (geom.rcpIntersectionType) {
        RcpIntersectionType.FLUSH_AT_RCP,
        RcpIntersectionType.FLUSH_INTEGRAL_CEILING -> engColors.pass
        RcpIntersectionType.EXPOSED_SKIRT_INFILL_TO_RCP -> MaterialTheme.colorScheme.secondary
        RcpIntersectionType.RECESSED_THROUGH_RCP -> engColors.warn
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("hood_installation_details_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hood Dimensions, Method of Installation & RCP Interface",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${effective.hoodType.label} • L×W×H = ${formatDimLwh(effective.hoodLengthM, effective.hoodDepthM, effective.hoodBodyHeightMm, isImperial)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = rcpBadgeColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, rcpBadgeColor)
                ) {
                    Text(
                        text = geom.rcpIntersectionType.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = rcpBadgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Method of Installation: ${geom.methodOfInstallationTitle}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Key Elevations Grid (2 rows x 3 columns)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ElevationCell(
                    label = "Clearance H",
                    value = formatElev(geom.clearanceHeightM, isImperial),
                    sub = "Hob ${formatElev(geom.applianceWorkingHeightM, isImperial)}",
                    modifier = Modifier.weight(1f)
                )
                ElevationCell(
                    label = "Install Height",
                    value = "${formatElev(geom.installationHeightAfflM, isImperial)} AFFL",
                    sub = "Bottom lip",
                    modifier = Modifier.weight(1f)
                )
                ElevationCell(
                    label = "Hood Height",
                    value = if (isImperial) "${fmt1(effective.hoodBodyHeightMm / 25.4)} in" else "${effective.hoodBodyHeightMm} mm",
                    sub = "Top ${formatElev(geom.hoodTopElevationAfflM, isImperial)}",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ElevationCell(
                    label = "RCP Ceiling",
                    value = "${formatElev(geom.rcpCeilingHeightAfflM, isImperial)} AFFL",
                    sub = when (geom.rcpIntersectionType) {
                        RcpIntersectionType.EXPOSED_SKIRT_INFILL_TO_RCP -> "Skirt +${geom.infillSkirtHeightMm} mm"
                        RcpIntersectionType.RECESSED_THROUGH_RCP -> "Recess -${geom.recessedIntoPlenumMm} mm"
                        RcpIntersectionType.FLUSH_AT_RCP -> "0 mm Flush"
                        RcpIntersectionType.FLUSH_INTEGRAL_CEILING -> "Flush Integral"
                    },
                    modifier = Modifier.weight(1f)
                )
                ElevationCell(
                    label = "Slab Datum",
                    value = "${formatElev(geom.slabHeightAfflM, isImperial)} AFFL",
                    sub = "Drop rods M10/M12",
                    modifier = Modifier.weight(1f)
                )
                ElevationCell(
                    label = "DW172 Overhang",
                    value = "+${rec.recommendedOverhangMm} mm",
                    sub = "Active +${fmt0(effective.overhangM * 1000)} mm",
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "RCP Intersection Detail (${geom.rcpIntersectionType.label})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = geom.rcpIntersectionDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    geom.installationSteps.forEach { step ->
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ElevationCell(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun TableHeaderCell(text: String, width: androidx.compose.ui.unit.Dp) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(end = 6.dp)
    )
}

@Composable
private fun TableBodyCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    bold: Boolean = false
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            fontSize = 11.5.sp
        ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(end = 6.dp)
    )
}

@Composable
private fun TableMonoCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    bold: Boolean = false,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontSize = 11.sp
        ),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(end = 6.dp)
    )
}

private fun formatElev(meters: Double, isImperial: Boolean): String = if (isImperial) {
    "${fmt2(meters * 3.28084)} ft"
} else {
    "${fmt2(meters)} m"
}

private fun formatDimLwh(lenM: Double, depM: Double, bodyMm: Int, isImperial: Boolean): String =
    if (isImperial) {
        "${fmt2(lenM * 3.28084)} ft × ${fmt2(depM * 3.28084)} ft × ${fmt1(bodyMm / 25.4)} in"
    } else {
        "${fmt0(lenM * 1000)} × ${fmt0(depM * 1000)} × $bodyMm mm"
    }

private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)

@Composable
fun VentlessRecirculationGuidanceCard(
    guidance: VentlessRecirculationGuidance,
    modifier: Modifier = Modifier
) {
    val engColors = LocalEngineeringColors.current
    val hasActiveAlert = guidance.hasSolidFuelHazard || guidance.hasGasEquipmentWarning
    val borderColor = if (hasActiveAlert) MaterialTheme.colorScheme.error else engColors.warn

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (hasActiveAlert) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
        } else {
            engColors.warnContainer.copy(alpha = 0.32f)
        },
        border = BorderStroke(1.3.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ventless_recirculation_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = "Ventless hood safety warning",
                    tint = if (hasActiveAlert) MaterialTheme.colorScheme.error else engColors.warn,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Ventless (Recirculating) Hood — Gas Ban, Precautions & Inbuilt Suppression",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (guidance.hasSolidFuelHazard || guidance.hasGasEquipmentWarning) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("ventless_gas_active_alert")
                ) {
                    Text(
                        text = if (guidance.hasSolidFuelHazard) {
                            "ACTIVE SOLID-FUEL HAZARD: Charcoal / wood cooking is strictly prohibited under Ventless Recirculating Hoods. Switch to a Water-Mist Type I ducted canopy."
                        } else {
                            "ACTIVE GAS APPLIANCE ALERT: Gas equipment is active under a Ventless Recirculating Hood. Switch to Electric / Induction appliances OR satisfy all mandatory AHJ variance safeguards below."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Inbuilt Fire Suppression Mandate
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = "Inbuilt UL 300 fire suppression required",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Fire Suppression: MUST Be Factory-Inbuilt (UL 300 / UL 300A)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = guidance.fireSuppressionSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Why Gas Equipment Must Not Be Used
            Text(
                text = "Why Gas Equipment Must NOT Be Used With Recirculating Systems",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.error
            )
            Text(
                text = guidance.whyGasIsProhibitedSummary,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            guidance.whyGasIsProhibitedReasons.forEach { reason ->
                Text(
                    text = "• $reason",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Precautions If Client Insists on Gas (AHJ Variance Only)
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, engColors.warn.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = "Mandatory gas safeguards",
                            tint = engColors.warn,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Mandatory Precautions If Client Insists on Gas (AHJ Variance Only)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = engColors.warn
                        )
                    }
                    guidance.insistedGasPrecautions.forEach { prec ->
                        Text(
                            text = "• $prec",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Pros, Cons, Do's & Don'ts
            Text(
                text = "Pros & Cons + Engineering Do's & Don'ts",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            guidance.pros.forEach { item ->
                Text(
                    text = "PRO: $item",
                    style = MaterialTheme.typography.bodySmall,
                    color = engColors.pass
                )
            }
            guidance.cons.forEach { item ->
                Text(
                    text = "CON: $item",
                    style = MaterialTheme.typography.bodySmall,
                    color = engColors.warn
                )
            }
            guidance.dos.forEach { item ->
                Text(
                    text = "✓ $item",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            guidance.donts.forEach { item ->
                Text(
                    text = "✗ $item",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

