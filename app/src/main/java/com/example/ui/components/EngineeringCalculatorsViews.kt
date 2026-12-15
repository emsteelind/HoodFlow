package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Anchor
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DropRodSize
import com.example.domain.DuctMaterialType
import com.example.domain.DuctShape
import com.example.domain.DuctSizingDriver
import com.example.domain.DuctTerminationType
import com.example.domain.DuctVelocityPreset
import com.example.domain.SeismicZoneCategory
import com.example.domain.Ul1046GreaseFilterType
import com.example.ui.HoodCalculatorUiState
import com.example.ui.HoodCalculatorViewModel
import com.example.ui.theme.LocalEngineeringColors
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Ul1046GreaseFilterCard(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel
) {
    val filter = uiState.bundle.greaseFilterResult ?: return
    val cfg = uiState.greaseFilterConfig
    val engColors = LocalEngineeringColors.current
    val badgeColor = if (filter.ul1046Compliant) engColors.pass else engColors.alert

    EngineeringSectionCard(
        title = "UL 1046 Grease Filter & Pressure Drop Tool",
        icon = Icons.Outlined.FilterAlt,
        trailing = {
            Surface(
                shape = RoundedCornerShape(50),
                color = badgeColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, badgeColor)
            ) {
                Text(
                    text = if (filter.ul1046Compliant) "UL 1046 OK" else "CODE ALERT",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    ) {
        Text(
            text = "Compare UL 1046 Baffle vs Cyclone vs Mesh Filters (500×500 mm modules)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Ul1046GreaseFilterType.entries.forEach { type ->
                FilterChip(
                    selected = filter.filterType == type,
                    onClick = { viewModel.selectGreaseFilterType(type) },
                    label = { Text(type.shortLabel) },
                    modifier = Modifier.testTag("ul1046_filter_${type.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Surface(
            shape = MaterialTheme.shapes.small,
            color = badgeColor.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.65f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (filter.ul1046Compliant) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                    contentDescription = filter.complianceStatusLabel,
                    tint = badgeColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = filter.complianceStatusLabel,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = badgeColor
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "500×500 mm Filter Modules (Auto rec: ${filter.recommendedModuleCount})",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = "Net free area ${fmt2(filter.netFreeFaceAreaM2)} m² • Grease Eff. ${filter.greaseEfficiencyPct}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.setGreaseFilterModuleOverride((filter.activeModuleCount - 1).coerceAtLeast(1)) },
                    modifier = Modifier.size(48.dp).testTag("filter_mod_minus")
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease filter modules")
                }
                Text(
                    text = "${filter.activeModuleCount}",
                    style = MonoMetricStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = { viewModel.setGreaseFilterModuleOverride((filter.activeModuleCount + 1).coerceAtMost(24)) },
                    modifier = Modifier.size(48.dp).testTag("filter_mod_plus")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Increase filter modules")
                }
            }
        }

        ParameterSlider(
            label = "Grease / Fouling Loading Factor",
            value = cfg.dirtyLoadingPercent.toFloat(),
            valueText = "${cfg.dirtyLoadingPercent}% fouled",
            valueRange = 0f..100f,
            onValueChange = { viewModel.updateGreaseFilterConfig(dirtyLoadingPercent = it.toInt()) }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricReadoutTile(
                label = "Clean / Oper. ΔP",
                value = "${filter.cleanPressureDropPa} / ${filter.operatingPressureDropPa}",
                unit = "Pa",
                subLabel = "Dirty max: ${filter.dirtyDesignPressureDropPa} Pa",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).testTag("filter_dp_tile")
            )
            MetricReadoutTile(
                label = "Filter Face Vel.",
                value = fmt2(filter.faceVelocityMs),
                unit = "m/s",
                subLabel = "Optimum 1.2–2.2 m/s",
                accentColor = if (filter.faceVelocityMs in 0.90..2.30) engColors.pass else engColors.warn,
                modifier = Modifier.weight(1f).testTag("filter_velocity_tile")
            )
        }

        Spacer(Modifier.height(8.dp))
        filter.complianceDetails.forEach { note ->
            Text(
                text = "• $note",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DuctSizingCalculatorCard(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel
) {
    val res = uiState.bundle.ductSizerResult ?: return
    val cfg = uiState.ductSizerConfig
    val engColors = LocalEngineeringColors.current

    EngineeringSectionCard(
        title = "Duct Size Calculator & Velocity Selector",
        icon = Icons.Outlined.Compress,
        trailing = {
            DuctVelocityStatusPill(status = res.velocityStatus)
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Link Airflow to Active Hood (${fmt0(res.designFlowM3h)} m³/h • ${fmt0(res.designFlowLs)} L/s • ${fmt0(res.designFlowCfm)} CFM)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = if (cfg.useActiveHoodFlow) {
                        "Auto-tracking active hood • Code Optimum Velocity: ${fmt1(res.optimumCodeVelocityMs)} m/s"
                    } else {
                        "Custom duct airflow override • Code Optimum Velocity: ${fmt1(res.optimumCodeVelocityMs)} m/s"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = cfg.useActiveHoodFlow,
                onCheckedChange = { viewModel.updateDuctSizerConfig(useActiveHoodFlow = it) },
                modifier = Modifier.testTag("duct_sizer_auto_flow_switch")
            )
        }

        if (!cfg.useActiveHoodFlow) {
            ParameterSlider(
                label = "Custom Duct Design Airflow",
                value = cfg.customAirflowM3h.toFloat().coerceIn(400f, 50000f),
                valueText = "${fmt0(cfg.customAirflowM3h)} m³/h (${fmt0(res.designFlowLs)} L/s)",
                valueRange = 400f..50000f,
                onValueChange = { viewModel.updateDuctSizerConfig(customAirflowM3h = it.toDouble()) }
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Velocity Selector (Drives Duct Size)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
            ) {
                Text(
                    text = "${if (res.isGreaseService) "Grease Min" else "Type II Min"} ≥ ${fmt1(res.codeMinVelocityMs)} m/s",
                    style = MonoMetricStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = abs(cfg.targetVelocityMs - res.optimumCodeVelocityMs) < 0.12 &&
                    res.sizingDriver == DuctSizingDriver.BY_VELOCITY,
                onClick = { viewModel.updateDuctSizerConfig(targetVelocityMs = res.optimumCodeVelocityMs) },
                label = { Text("Optimum (${fmt1(res.optimumCodeVelocityMs)} m/s)") },
                modifier = Modifier.testTag("duct_vel_preset_optimum")
            )
            DuctVelocityPreset.entries.filter { it.velocityMs >= res.codeMinVelocityMs - 0.01 }.forEach { preset ->
                FilterChip(
                    selected = abs(cfg.targetVelocityMs - preset.velocityMs) < 0.12 &&
                        res.sizingDriver == DuctSizingDriver.BY_VELOCITY,
                    onClick = { viewModel.updateDuctSizerConfig(targetVelocityMs = preset.velocityMs) },
                    label = { Text(preset.shortLabel) },
                    modifier = Modifier.testTag("duct_vel_preset_${preset.name.lowercase()}")
                )
            }
        }

        val minSliderV = res.codeMinVelocityMs.toFloat().coerceIn(2.54f, 10.0f)
        ParameterSlider(
            label = "Selected Duct Velocity (Code Enforced ≥ ${fmt1(res.codeMinVelocityMs)} m/s)",
            value = cfg.targetVelocityMs.toFloat().coerceIn(minSliderV, 12.5f),
            valueText = "${fmt2(res.targetVelocityMs)} m/s",
            valueRange = minSliderV..12.5f,
            onValueChange = { viewModel.updateDuctSizerConfig(targetVelocityMs = it.toDouble()) },
            helperText = "${res.velocityComplianceNote} (${res.codeVelocityRangeLabel})"
        )

        if (res.velocityClampedToCodeMin) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = engColors.warnContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, engColors.warn),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("duct_code_clamp_banner")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = "Grease code velocity protection",
                        tint = engColors.warn,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Code Protection Active: Duct / velocity automatically protected to stay ≥ ${fmt1(res.codeMinVelocityMs)} m/s grease transport floor (ASHRAE / NFPA 96 / DW172).",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DuctShape.entries.forEach { shape ->
                FilterChip(
                    selected = cfg.preferredShape == shape,
                    onClick = { viewModel.updateDuctSizerConfig(preferredShape = shape) },
                    label = { Text(shape.label) },
                    modifier = Modifier.testTag("duct_sizer_shape_${shape.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (res.sizingDriver == DuctSizingDriver.BY_DIMENSIONS) {
                        "Manual Duct Dimensions Mode (Dimensions Drive Velocity)"
                    } else {
                        "Adjust Duct Size Directly (Auto-Recalculates Velocity)"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                if (cfg.preferredShape == DuctShape.RECTANGULAR) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Width: ${res.recommendedRectWidthMm} mm", style = MonoMetricStyle.copy(fontSize = 12.sp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    viewModel.updateDuctSizerManualDimensions(
                                        preferredShape = DuctShape.RECTANGULAR,
                                        rectWidthMm = (res.recommendedRectWidthMm - 50).coerceAtLeast(200),
                                        rectHeightMm = res.recommendedRectHeightMm
                                    )
                                },
                                modifier = Modifier.size(48.dp).testTag("duct_manual_width_minus")
                            ) { Icon(Icons.Outlined.Remove, contentDescription = "Decrease duct width") }
                            IconButton(
                                onClick = {
                                    viewModel.updateDuctSizerManualDimensions(
                                        preferredShape = DuctShape.RECTANGULAR,
                                        rectWidthMm = (res.recommendedRectWidthMm + 50).coerceAtMost(2400),
                                        rectHeightMm = res.recommendedRectHeightMm
                                    )
                                },
                                modifier = Modifier.size(48.dp).testTag("duct_manual_width_plus")
                            ) { Icon(Icons.Outlined.Add, contentDescription = "Increase duct width") }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Height: ${res.recommendedRectHeightMm} mm", style = MonoMetricStyle.copy(fontSize = 12.sp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    viewModel.updateDuctSizerManualDimensions(
                                        preferredShape = DuctShape.RECTANGULAR,
                                        rectWidthMm = res.recommendedRectWidthMm,
                                        rectHeightMm = (res.recommendedRectHeightMm - 50).coerceAtLeast(150)
                                    )
                                },
                                modifier = Modifier.size(48.dp).testTag("duct_manual_height_minus")
                            ) { Icon(Icons.Outlined.Remove, contentDescription = "Decrease duct height") }
                            IconButton(
                                onClick = {
                                    viewModel.updateDuctSizerManualDimensions(
                                        preferredShape = DuctShape.RECTANGULAR,
                                        rectWidthMm = res.recommendedRectWidthMm,
                                        rectHeightMm = (res.recommendedRectHeightMm + 50).coerceAtMost(1400)
                                    )
                                },
                                modifier = Modifier.size(48.dp).testTag("duct_manual_height_plus")
                            ) { Icon(Icons.Outlined.Add, contentDescription = "Increase duct height") }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Circular Ø: ${res.recommendedCircularDiameterMm} mm", style = MonoMetricStyle.copy(fontSize = 12.sp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    viewModel.updateDuctSizerManualDimensions(
                                        preferredShape = DuctShape.CIRCULAR,
                                        circularDiaMm = (res.recommendedCircularDiameterMm - 50).coerceAtLeast(150)
                                    )
                                },
                                modifier = Modifier.size(48.dp).testTag("duct_manual_dia_minus")
                            ) { Icon(Icons.Outlined.Remove, contentDescription = "Decrease circular diameter") }
                            IconButton(
                                onClick = {
                                    viewModel.updateDuctSizerManualDimensions(
                                        preferredShape = DuctShape.CIRCULAR,
                                        circularDiaMm = (res.recommendedCircularDiameterMm + 50).coerceAtMost(1600)
                                    )
                                },
                                modifier = Modifier.size(48.dp).testTag("duct_manual_dia_plus")
                            ) { Icon(Icons.Outlined.Add, contentDescription = "Increase circular diameter") }
                        }
                    }
                }
            }
        }

        if (cfg.preferredShape == DuctShape.RECTANGULAR) {
            ParameterSlider(
                label = "Max Duct Height (Clearance Limit)",
                value = cfg.maxRectHeightMm.toFloat().coerceIn(200f, 900f),
                valueText = "${cfg.maxRectHeightMm} mm",
                valueRange = 200f..900f,
                onValueChange = { viewModel.updateDuctSizerConfig(maxRectHeightMm = it.toInt()) }
            )
        }

        ParameterSlider(
            label = "Equivalent Duct Run Length (Incl. Riser)",
            value = cfg.straightDuctRunM.toFloat().coerceIn(5f, 120f),
            valueText = "${cfg.straightDuctRunM.toInt()} m",
            valueRange = 5f..120f,
            onValueChange = { viewModel.updateDuctSizerConfig(straightDuctRunM = it.toDouble()) }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricReadoutTile(
                label = "Sized Circular",
                value = "Ø${res.recommendedCircularDiameterMm}",
                unit = "mm",
                subLabel = "${fmt2(res.circularVelocityMs)} m/s (Opt ${fmt1(res.optimumCodeVelocityMs)}) • De ${res.equivalentDiameterMm}",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).testTag("duct_sizer_circ_tile")
            )
            MetricReadoutTile(
                label = "Sized Rectangular",
                value = "${res.recommendedRectWidthMm}×${res.recommendedRectHeightMm}",
                unit = "mm",
                subLabel = "${fmt2(res.rectVelocityMs)} m/s (Opt ${fmt1(res.optimumCodeVelocityMs)}) • ${fmt1(res.aspectRatio)}:1",
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f).testTag("duct_sizer_rect_tile")
            )
        }

        Spacer(Modifier.height(8.dp))
        Surface(
            shape = MaterialTheme.shapes.small,
            color = engColors.royalGoldSoft.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, engColors.royalGold.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Friction Loss: ${fmt2(res.frictionLossPaPerM)} Pa/m • Total Run Loss: ${res.estimatedTotalRunLossPa} Pa",
                    style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = res.recommendedSheetGauge,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
                res.notes.forEach { n ->
                    Text(
                        text = "• $n",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { viewModel.applySizedDuctToActiveHood() },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("apply_sized_duct_button")
        ) {
            Text("Apply Sized Duct Dimensions to Active Hood")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpigotSizeCalculatorCard(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel
) {
    val res = uiState.bundle.spigotCalcResult ?: return
    val cfg = uiState.spigotCalcConfig
    val engColors = LocalEngineeringColors.current
    val velBadgeColor = if (res.velocityWithinCodeEnvelope) engColors.pass else engColors.warn

    EngineeringSectionCard(
        title = "Spigot Size & Optimum Spigot Velocity Calculator",
        icon = Icons.Outlined.Tune,
        trailing = {
            Surface(
                shape = RoundedCornerShape(50),
                color = velBadgeColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, velBadgeColor)
            ) {
                Text(
                    text = "Opt ${fmt1(res.optimumSpigotVelocityMs)} m/s",
                    style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = velBadgeColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Use Active Hood Extract Flow",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = "${fmt0(res.designFlowM3h)} m³/h (${fmt0(res.designFlowLs)} L/s • ${fmt0(res.designFlowCfm)} CFM) ÷ ${res.spigotCount} spigot(s) = ${fmt0(res.flowPerSpigotM3h)} m³/h ea",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = cfg.useActiveHoodFlow,
                onCheckedChange = { viewModel.updateSpigotCalcConfig(useActiveHoodFlow = it) },
                modifier = Modifier.testTag("spigot_calc_auto_switch")
            )
        }

        if (!cfg.useActiveHoodFlow) {
            ParameterSlider(
                label = "Custom Spigot Airflow",
                value = cfg.customAirflowM3h.toFloat().coerceIn(400f, 50000f),
                valueText = "${fmt0(cfg.customAirflowM3h)} m³/h",
                valueRange = 400f..50000f,
                onValueChange = { viewModel.updateSpigotCalcConfig(customAirflowM3h = it.toDouble()) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Number of Spigots (${if (cfg.manualSpigotCount == 0) "Auto" else "Manual"})",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        val next = if (cfg.manualSpigotCount == 0) (res.spigotCount - 1).coerceAtLeast(1)
                        else (cfg.manualSpigotCount - 1).coerceAtLeast(0)
                        viewModel.updateSpigotCalcConfig(manualSpigotCount = next)
                    },
                    modifier = Modifier.size(48.dp).testTag("spigot_count_minus")
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease spigot count")
                }
                Text(
                    text = if (cfg.manualSpigotCount == 0) "Auto (${res.spigotCount})" else "${cfg.manualSpigotCount}",
                    style = MonoMetricStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = {
                        val next = if (cfg.manualSpigotCount == 0) (res.spigotCount + 1).coerceAtMost(8)
                        else (cfg.manualSpigotCount + 1).coerceAtMost(8)
                        viewModel.updateSpigotCalcConfig(manualSpigotCount = next)
                    },
                    modifier = Modifier.size(48.dp).testTag("spigot_count_plus")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Increase spigot count")
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = abs(cfg.targetSpigotVelocityMs - res.optimumSpigotVelocityMs) < 0.12,
                onClick = { viewModel.applyOptimumSpigotVelocity() },
                label = { Text("Apply Code Optimum (${fmt1(res.optimumSpigotVelocityMs)} m/s)") },
                modifier = Modifier.testTag("spigot_apply_optimum_chip")
            )
        }

        val spigotMinV = res.codeMinSpigotVelocityMs.toFloat().coerceIn(3.5f, 9.0f)
        val spigotMaxV = res.codeMaxSpigotVelocityMs.toFloat().coerceAtLeast(10.5f)
        ParameterSlider(
            label = "Target Spigot Neck Velocity",
            value = cfg.targetSpigotVelocityMs.toFloat().coerceIn(spigotMinV, spigotMaxV),
            valueText = "${fmt1(cfg.targetSpigotVelocityMs)} m/s",
            valueRange = spigotMinV..spigotMaxV,
            onValueChange = { viewModel.updateSpigotCalcConfig(targetSpigotVelocityMs = it.toDouble()) },
            helperText = "Permissible code envelope: ${fmt1(res.codeMinSpigotVelocityMs)}–${fmt1(res.codeMaxSpigotVelocityMs)} m/s (${res.optimumCodeBasisLabel})"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricReadoutTile(
                label = "Circular Collar",
                value = "${res.spigotCount} × Ø${res.circularDiameterMm}",
                unit = "mm",
                subLabel = "${fmt2(res.circularVelocityMs)} m/s (Opt ${fmt1(res.optimumSpigotVelocityMs)}) • ${res.collarPressureDropPa} Pa",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).testTag("spigot_calc_circ_tile")
            )
            MetricReadoutTile(
                label = "Rectangular Collar",
                value = "${res.rectWidthMm}×${res.rectHeightMm}",
                unit = "mm",
                subLabel = "${res.spigotCount} qty • ${fmt2(res.rectVelocityMs)} m/s",
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f).testTag("spigot_calc_rect_tile")
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = res.velocityStatusNote,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = velBadgeColor
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = res.collarSpecNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PressureDropCalculatorCard(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel
) {
    val res = uiState.bundle.pressureDropResult ?: return
    val cfg = uiState.pressureDropConfig
    val engColors = LocalEngineeringColors.current

    EngineeringSectionCard(
        title = "Pressure Drop Calculator (Darcy-Weisbach & Fittings)",
        icon = Icons.Outlined.Speed,
        trailing = {
            Surface(
                shape = RoundedCornerShape(50),
                color = engColors.royalGoldSoft,
                border = BorderStroke(1.dp, engColors.royalGold)
            ) {
                Text(
                    text = "TSP ${res.calculatedFanTspPa} Pa",
                    style = MonoMetricStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Link Active Hood & Sized Duct (${res.ductSpecLabel})",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = "${fmt0(res.airflowM3h)} m³/h • ${fmt0(res.airflowLs)} L/s • ${fmt0(res.airflowCfm)} CFM • ${fmt2(res.ductVelocityMs)} m/s",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = cfg.useActiveHoodAndDuct,
                onCheckedChange = { viewModel.updatePressureDropConfig(useActiveHoodAndDuct = it) },
                modifier = Modifier.testTag("pressure_drop_auto_link_switch")
            )
        }

        if (!cfg.useActiveHoodAndDuct) {
            ParameterSlider(
                label = "Custom System Airflow",
                value = cfg.customFlowM3h.toFloat().coerceIn(400f, 50000f),
                valueText = "${fmt0(cfg.customFlowM3h)} m³/h",
                valueRange = 400f..50000f,
                onValueChange = { viewModel.updatePressureDropConfig(customFlowM3h = it.toDouble()) }
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Duct Material & Wall Roughness",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DuctMaterialType.entries.forEach { mat ->
                FilterChip(
                    selected = cfg.ductMaterial == mat,
                    onClick = { viewModel.updatePressureDropConfig(ductMaterial = mat) },
                    label = { Text(mat.shortLabel) },
                    modifier = Modifier.testTag("dp_material_${mat.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Discharge Termination Fitting",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DuctTerminationType.entries.forEach { term ->
                FilterChip(
                    selected = cfg.terminationType == term,
                    onClick = { viewModel.updatePressureDropConfig(terminationType = term) },
                    label = { Text(term.shortLabel) },
                    modifier = Modifier.testTag("dp_termination_${term.name.lowercase()}")
                )
            }
        }

        ParameterSlider(
            label = "Total Straight Duct & Riser Run",
            value = cfg.straightDuctLengthM.toFloat().coerceIn(2f, 150f),
            valueText = "${cfg.straightDuctLengthM.toInt()} m (${fmt2(res.frictionLossPaPerM)} Pa/m)",
            valueRange = 2f..150f,
            onValueChange = { viewModel.updatePressureDropConfig(straightDuctLengthM = it.toDouble()) }
        )

        ParameterSlider(
            label = "Exhaust Gas Temperature (Density Correction)",
            value = cfg.exhaustGasTempC.toFloat().coerceIn(20f, 150f),
            valueText = "${cfg.exhaustGasTempC} °C (ρ ${fmt2(res.airDensityKgM3)} kg/m³)",
            valueRange = 20f..150f,
            onValueChange = { viewModel.updatePressureDropConfig(exhaustGasTempC = it.toInt()) }
        )

        ParameterSlider(
            label = "Engineering Safety Margin",
            value = cfg.safetyMarginPct.toFloat().coerceIn(0f, 25f),
            valueText = "${cfg.safetyMarginPct}% (+${res.externalDuctSafetyBufferPa} Pa)",
            valueRange = 0f..25f,
            onValueChange = { viewModel.updatePressureDropConfig(safetyMarginPct = it.toInt()) }
        )

        Spacer(Modifier.height(6.dp))
        Text(
            text = "Fittings & Dampers Schedule",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        FittingStepperRow(
            label = "90° Elbows (K = 0.35)",
            count = cfg.elbows90Count,
            tagPrefix = "dp_90_elbow",
            onChange = { viewModel.updatePressureDropConfig(elbows90Count = it) }
        )
        FittingStepperRow(
            label = "45° Elbows (K = 0.20)",
            count = cfg.elbows45Count,
            tagPrefix = "dp_45_elbow",
            onChange = { viewModel.updatePressureDropConfig(elbows45Count = it) }
        )
        FittingStepperRow(
            label = "Branches / Tees (K = 0.55)",
            count = cfg.teesOrBranchesCount,
            tagPrefix = "dp_tees",
            onChange = { viewModel.updatePressureDropConfig(teesOrBranchesCount = it) }
        )
        FittingStepperRow(
            label = "Transitions & Dampers",
            count = cfg.transitionsCount + cfg.volumeDampersCount,
            tagPrefix = "dp_trans_damp",
            onChange = { nextTotal ->
                val damp = cfg.volumeDampersCount.coerceAtMost(nextTotal)
                val trans = (nextTotal - damp).coerceAtLeast(0)
                viewModel.updatePressureDropConfig(transitionsCount = trans, volumeDampersCount = damp)
            }
        )

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = cfg.includeHoodAndFilterDp,
                onClick = { viewModel.updatePressureDropConfig(includeHoodAndFilterDp = !cfg.includeHoodAndFilterDp) },
                label = { Text("Incl. Hood ΔP (${res.hoodAndFilterDropPa} Pa)") },
                modifier = Modifier.weight(1f).testTag("dp_toggle_hood")
            )
            FilterChip(
                selected = cfg.includePcuStagesDp,
                onClick = { viewModel.updatePressureDropConfig(includePcuStagesDp = !cfg.includePcuStagesDp) },
                label = { Text("Incl. PCU ΔP (${res.pcuInternalDropPa} Pa)") },
                modifier = Modifier.weight(1f).testTag("dp_toggle_pcu")
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricReadoutTile(
                label = "Duct + Fittings Loss",
                value = "${res.totalExternalDuctAndFittingsPa}",
                unit = "Pa",
                subLabel = "Straight ${res.straightDuctLossPa} + Fit ${res.fittingsAndSpigotLossPa} Pa",
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f).testTag("dp_external_duct_tile")
            )
            MetricReadoutTile(
                label = "System ESP / TSP",
                value = "${res.calculatedFanEspPa} / ${res.calculatedFanTspPa}",
                unit = "Pa",
                subLabel = "ESP ${fmt2(res.calculatedFanEspInWg)} / TSP ${fmt2(res.calculatedFanTspInWg)} in.w.g.",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).testTag("dp_fan_tsp_tile")
            )
        }

        Spacer(Modifier.height(8.dp))
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "ITEMIZED STATIC PRESSURE LOSS SCHEDULE",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                res.breakdownLines.forEach { line ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = line.componentName,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = line.detailSpec,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${line.pressureDropPa} Pa (${line.sharePct}%)",
                            style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                res.complianceNotes.forEach { n ->
                    Text(
                        text = "• $n",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { viewModel.applyPressureDropToPcu() },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("apply_pressure_drop_to_pcu_button")
        ) {
            Text("Apply ${res.totalExternalDuctAndFittingsPa} Pa Duct Loss to PCU ESP")
        }
    }
}

@Composable
private fun FittingStepperRow(
    label: String,
    count: Int,
    tagPrefix: String,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onChange((count - 1).coerceAtLeast(0)) },
                modifier = Modifier.size(48.dp).testTag("${tagPrefix}_minus")
            ) {
                Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label")
            }
            Text(
                text = "$count",
                style = MonoMetricStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            IconButton(
                onClick = { onChange((count + 1).coerceAtMost(25)) },
                modifier = Modifier.size(48.dp).testTag("${tagPrefix}_plus")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Increase $label")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeismicHangingLoadCalculatorCard(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel
) {
    val res = uiState.bundle.seismicHangingResult ?: return
    val cfg = uiState.hangingLoadConfig
    val engColors = LocalEngineeringColors.current
    val safetyColor = if (res.rodCapacityAdequate) engColors.pass else engColors.alert

    EngineeringSectionCard(
        title = "Seismic & Hood Hanging Point Load Calculator",
        icon = Icons.Outlined.Anchor,
        trailing = {
            Surface(
                shape = RoundedCornerShape(50),
                color = safetyColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, safetyColor)
            ) {
                Text(
                    text = "SF ${fmt1(res.rodSafetyFactor)}:1",
                    style = MonoMetricStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                    color = safetyColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    ) {
        Text(
            text = "Seismic Design Category (ASCE 7 / IBC / EN 1998)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SeismicZoneCategory.entries.forEach { zone ->
                FilterChip(
                    selected = cfg.seismicZone == zone,
                    onClick = { viewModel.updateHangingLoadConfig(seismicZone = zone) },
                    label = { Text(zone.shortLabel) },
                    modifier = Modifier.testTag("seismic_zone_${zone.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Drop Rod Size (Stainless Steel 304/316)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DropRodSize.entries.forEach { rod ->
                FilterChip(
                    selected = cfg.dropRodSize == rod,
                    onClick = { viewModel.updateHangingLoadConfig(dropRodSize = rod) },
                    label = { Text(rod.label) },
                    modifier = Modifier.testTag("drop_rod_${rod.name.lowercase()}")
                )
            }
        }

        ParameterSlider(
            label = "Drop Rod Length (Slab Soffit to Hood Top)",
            value = cfg.dropRodLengthMm.toFloat().coerceIn(300f, 2500f),
            valueText = "${cfg.dropRodLengthMm} mm",
            valueRange = 300f..2500f,
            onValueChange = { viewModel.updateHangingLoadConfig(dropRodLengthMm = it.toInt()) }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricReadoutTile(
                label = "Total Suspended Mass",
                value = fmt0(res.totalSuspendedWeightKg),
                unit = "kg",
                subLabel = "${fmt2(res.totalSuspendedForceKn)} kN • Grid ${res.hangerGridLabel}",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).testTag("hanging_total_kg_tile")
            )
            MetricReadoutTile(
                label = "Load / Hanging Point",
                value = fmt1(res.staticLoadPerPointKg),
                unit = "kg/pt",
                subLabel = "Static ${fmt2(res.staticLoadPerPointKn)} kN | Seismic ${fmt2(res.seismicCombinedLoadPerPointKn)} kN",
                accentColor = safetyColor,
                modifier = Modifier.weight(1f).testTag("hanging_point_load_tile")
            )
        }

        Spacer(Modifier.height(8.dp))
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Slab Anchor: ${res.recommendedAnchorSpec}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                res.seismicRecommendations.forEach { item ->
                    Text(
                        text = "• $item",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
