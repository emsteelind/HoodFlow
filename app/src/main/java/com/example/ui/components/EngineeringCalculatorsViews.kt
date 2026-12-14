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
import com.example.domain.DuctShape
import com.example.domain.SeismicZoneCategory
import com.example.domain.Ul1046GreaseFilterType
import com.example.ui.HoodCalculatorUiState
import com.example.ui.HoodCalculatorViewModel
import com.example.ui.theme.LocalEngineeringColors
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale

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

@Composable
fun DuctSizingCalculatorCard(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel
) {
    val res = uiState.bundle.ductSizerResult ?: return
    val cfg = uiState.ductSizerConfig
    val engColors = LocalEngineeringColors.current

    EngineeringSectionCard(
        title = "Interactive Duct Sizing Calculator",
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
                    text = "Link Airflow to Active Hood (${fmt0(uiState.bundle.primaryResult.flowM3PerHour)} m³/h)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = if (cfg.useActiveHoodFlow) "Auto-tracking active hood" else "Custom duct airflow override",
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
                valueText = "${fmt0(cfg.customAirflowM3h)} m³/h",
                valueRange = 400f..50000f,
                onValueChange = { viewModel.updateDuctSizerConfig(customAirflowM3h = it.toDouble()) }
            )
        }

        ParameterSlider(
            label = "Target Design Duct Velocity",
            value = cfg.targetVelocityMs.toFloat(),
            valueText = "${fmt1(cfg.targetVelocityMs)} m/s",
            valueRange = 3.5f..12.0f,
            onValueChange = { viewModel.updateDuctSizerConfig(targetVelocityMs = it.toDouble()) },
            helperText = "Recommended Type I grease duct: 7.5–9.0 m/s (NFPA 96 min ≥ 2.54 m/s)."
        )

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
                subLabel = "${fmt2(res.circularVelocityMs)} m/s • De ${res.equivalentDiameterMm} mm",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).testTag("duct_sizer_circ_tile")
            )
            MetricReadoutTile(
                label = "Sized Rectangular",
                value = "${res.recommendedRectWidthMm}×${res.recommendedRectHeightMm}",
                unit = "mm",
                subLabel = "${fmt2(res.rectVelocityMs)} m/s • ${fmt1(res.aspectRatio)}:1",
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

@Composable
fun SpigotSizeCalculatorCard(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel
) {
    val res = uiState.bundle.spigotCalcResult ?: return
    val cfg = uiState.spigotCalcConfig

    EngineeringSectionCard(
        title = "Spigot Size Calculator (Interactive Collar Sizer)",
        icon = Icons.Outlined.Tune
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
                    text = "${fmt0(res.designFlowM3h)} m³/h ÷ ${res.spigotCount} spigot(s) = ${fmt0(res.flowPerSpigotM3h)} m³/h ea",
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

        ParameterSlider(
            label = "Target Spigot Neck Velocity",
            value = cfg.targetSpigotVelocityMs.toFloat(),
            valueText = "${fmt1(cfg.targetSpigotVelocityMs)} m/s",
            valueRange = 4.0f..9.5f,
            onValueChange = { viewModel.updateSpigotCalcConfig(targetSpigotVelocityMs = it.toDouble()) }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricReadoutTile(
                label = "Circular Collar",
                value = "${res.spigotCount} × Ø${res.circularDiameterMm}",
                unit = "mm",
                subLabel = "${fmt2(res.circularVelocityMs)} m/s • Loss ${res.collarPressureDropPa} Pa",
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
            text = res.collarSpecNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
