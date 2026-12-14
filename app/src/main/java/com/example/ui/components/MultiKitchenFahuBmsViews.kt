package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Domain
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.sp
import com.example.domain.BmsFireIoCategory
import com.example.domain.FahuSupplyArchitecture
import com.example.ui.HoodCalculatorUiState
import com.example.ui.HoodCalculatorViewModel
import com.example.ui.theme.LocalEngineeringColors
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale

@Composable
fun GpsJurisdictionBanner(
    uiState: HoodCalculatorUiState,
    onRequestGpsRefresh: () -> Unit
) {
    val engColors = LocalEngineeringColors.current
    val badgeColor = if (uiState.isCountryGpsAutoSelected) engColors.pass else MaterialTheme.colorScheme.secondary

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = badgeColor.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gps_country_status_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.MyLocation,
                    contentDescription = "GPS Country Jurisdiction Status",
                    tint = badgeColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (uiState.isCountryGpsAutoSelected) {
                            "Auto-Selected via GPS Location"
                        } else {
                            "Jurisdiction Source"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor
                    )
                    Text(
                        text = uiState.gpsDetectionLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            OutlinedButton(
                onClick = onRequestGpsRefresh,
                modifier = Modifier
                    .height(40.dp)
                    .testTag("refresh_gps_country_button")
            ) {
                Text("GPS Auto", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
fun MultiKitchenHoodSelectorCard(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel
) {
    val multi = uiState.multiKitchenConfig
    val multiResult = uiState.bundle.multiKitchenResult
    val activeKitchen = multi.kitchens.firstOrNull { it.id == multi.activeKitchenId } ?: multi.kitchens.first()
    val activeSummary = multiResult?.activeKitchenSummary
    val engColors = LocalEngineeringColors.current

    EngineeringSectionCard(
        title = "1B. Kitchens & Per-Kitchen Hood Selector",
        icon = Icons.Outlined.Kitchen,
        trailing = {
            Surface(
                shape = RoundedCornerShape(50),
                color = engColors.royalGoldSoft,
                border = BorderStroke(1.dp, engColors.royalGold)
            ) {
                Text(
                    text = "${multi.kitchens.size} Kitchen • ${activeKitchen.hoods.size} Hood",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    ) {
        // Number of Kitchens Stepper
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Number of Kitchens in Building",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = "Each kitchen automatically aggregates its hoods for Dedicated PCU & FAHU",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.setKitchenCount(multi.kitchens.size - 1) },
                    enabled = multi.kitchens.size > 1,
                    modifier = Modifier.size(48.dp).testTag("kitchen_count_minus")
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease kitchen count")
                }
                Text(
                    text = "${multi.kitchens.size}",
                    style = MonoMetricStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("kitchen_count_value")
                )
                IconButton(
                    onClick = { viewModel.setKitchenCount(multi.kitchens.size + 1) },
                    enabled = multi.kitchens.size < 12,
                    modifier = Modifier.size(48.dp).testTag("kitchen_count_plus")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Increase kitchen count")
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            multi.kitchens.forEachIndexed { idx, k ->
                FilterChip(
                    selected = k.id == multi.activeKitchenId,
                    onClick = { viewModel.selectKitchen(k.id) },
                    label = { Text("${idx + 1}. ${k.kitchenName} (${k.floorLabel})") },
                    modifier = Modifier.testTag("select_kitchen_${idx + 1}")
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = activeKitchen.kitchenName,
                onValueChange = { viewModel.updateActiveKitchenMetadata(kitchenName = it) },
                label = { Text("Active Kitchen Name") },
                singleLine = true,
                modifier = Modifier
                    .weight(1.6f)
                    .testTag("active_kitchen_name_input")
            )
            OutlinedTextField(
                value = activeKitchen.floorLabel,
                onValueChange = { viewModel.updateActiveKitchenMetadata(floorLabel = it) },
                label = { Text("Floor") },
                singleLine = true,
                modifier = Modifier
                    .weight(0.7f)
                    .testTag("active_kitchen_floor_input")
            )
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(8.dp))

        // Number of Hoods in Selected Kitchen Stepper
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hoods in '${activeKitchen.kitchenName}'",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = "Select any hood below to configure its type & cooking equipment",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.setHoodCountInActiveKitchen(activeKitchen.hoods.size - 1) },
                    enabled = activeKitchen.hoods.size > 1,
                    modifier = Modifier.size(48.dp).testTag("kitchen_hood_count_minus")
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease hoods in kitchen")
                }
                Text(
                    text = "${activeKitchen.hoods.size}",
                    style = MonoMetricStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("kitchen_hood_count_value")
                )
                IconButton(
                    onClick = { viewModel.setHoodCountInActiveKitchen(activeKitchen.hoods.size + 1) },
                    enabled = activeKitchen.hoods.size < 12,
                    modifier = Modifier.size(48.dp).testTag("kitchen_hood_count_plus")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Increase hoods in kitchen")
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            activeKitchen.hoods.forEachIndexed { idx, slot ->
                val tag = slot.input.hoodTag.ifBlank { "KH-${idx + 1}" }
                FilterChip(
                    selected = slot.id == multi.activeHoodId,
                    onClick = { viewModel.selectHoodInActiveKitchen(slot.id) },
                    label = { Text("$tag • ${slot.input.hoodType.shortLabel}") },
                    modifier = Modifier.testTag("select_hood_${idx + 1}")
                )
            }
        }

        if (activeSummary != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricReadoutTile(
                    label = "Kitchen Σ Extract & PCU",
                    value = fmt0(activeSummary.totalExtractFlowM3h),
                    unit = "m³/h",
                    subLabel = "${fmt0(activeSummary.totalExtractFlowCfm)} CFM • ${activeSummary.hoodCount} hood(s)",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f).testTag("active_kitchen_total_extract_tile")
                )
                MetricReadoutTile(
                    label = "Kitchen FAHU Supply",
                    value = fmt0(activeSummary.dedicatedFahuSupplyM3h),
                    unit = "m³/h",
                    subLabel = "${fmt1(activeSummary.fahuCoolingTons)} TR • Motor ${fmt1(activeSummary.fahuMotorKw)} kW",
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f).testTag("active_kitchen_fahu_tile")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiKitchenFahuAndBmsSection(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel
) {
    val multiResult = uiState.bundle.multiKitchenResult ?: return
    val activeSummary = multiResult.activeKitchenSummary
    val shared = multiResult.sharedBuildingFahu
    val multiCfg = uiState.multiKitchenConfig
    val engColors = LocalEngineeringColors.current

    var bmsFilter by remember { mutableStateOf<BmsFireIoCategory?>(null) }
    var hardwiredOnly by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Supply Architecture Selector + Dedicated Kitchen FAHU & PCU
        EngineeringSectionCard(
            title = "Kitchen FAHU & Multi-Kitchen Supply Architecture",
            icon = Icons.Outlined.Air,
            trailing = {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = engColors.royalGoldSoft,
                    border = BorderStroke(1.dp, engColors.royalGold)
                ) {
                    Text(
                        text = "${multiResult.totalKitchenCount} Kitchen(s)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FahuSupplyArchitecture.entries.forEach { arch ->
                    FilterChip(
                        selected = multiCfg.fahuArchitecture == arch,
                        onClick = { viewModel.setFahuArchitecture(arch) },
                        label = { Text(arch.shortLabel) },
                        modifier = Modifier.testTag("fahu_arch_${arch.name.lowercase()}")
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = multiCfg.fahuArchitecture.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Energy Recovery Wheel / Run-Around Coil in FAHU",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = multiCfg.fahuHeatRecoveryEnabled,
                    onCheckedChange = { viewModel.setFahuHeatRecovery(it) },
                    modifier = Modifier.testTag("fahu_hru_switch")
                )
            }

            ParameterSlider(
                label = "FAHU Supply External Static Pressure (ESP)",
                value = multiCfg.fahuExternalStaticPa.toFloat(),
                valueText = "${multiCfg.fahuExternalStaticPa} Pa",
                valueRange = 200f..1000f,
                onValueChange = { viewModel.updateFahuExternalStaticPa(it.toInt()) }
            )

            Spacer(Modifier.height(8.dp))
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = engColors.royalGoldSoft.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, engColors.royalGold)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Dedicated PCU & FAHU for '${activeSummary.kitchenName}' (${activeSummary.floorLabel})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    activeSummary.hoodRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${row.hoodTag} (${row.hoodType.shortLabel}, ${row.dimensionsLabel})",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${fmt0(row.extractFlowM3h)} m³/h • ${row.hoodDeltaPPa} Pa",
                                style = MonoMetricStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricReadoutTile(
                            label = "Dedicated Kitchen PCU",
                            value = "${activeSummary.dedicatedPcuResult.totalStaticPressurePa} Pa",
                            unit = "TSP",
                            subLabel = "${fmt0(activeSummary.totalExtractFlowM3h)} m³/h • ${activeSummary.dedicatedPcuResult.cabinetLengthMm}×${activeSummary.dedicatedPcuResult.cabinetWidthMm} mm",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricReadoutTile(
                            label = "Dedicated Kitchen FAHU",
                            value = "${fmt1(activeSummary.fahuCoolingTons)} TR",
                            unit = "${fmt0(activeSummary.dedicatedFahuSupplyM3h)} m³/h",
                            subLabel = "Cool ${fmt1(activeSummary.fahuCoolingLoadKw)} kW • Motor ${fmt1(activeSummary.fahuMotorKw)} kW",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    activeSummary.fahuNotes.forEach { n ->
                        Text(
                            text = "• $n",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. Single Building-Wide Shared FAHU Modulation Solution (multi-floor / multi-kitchen)
        EngineeringSectionCard(
            title = "Building-Wide Shared FAHU & Floor Demand Control",
            icon = Icons.Outlined.Domain
        ) {
            if (multiResult.totalKitchenCount > 1) {
                ParameterSlider(
                    label = "Building Kitchen Operating Diversity Factor",
                    value = multiCfg.buildingDiversityFactor.toFloat(),
                    valueText = "${(multiCfg.buildingDiversityFactor * 100).toInt()}%",
                    valueRange = 0.60f..1.00f,
                    onValueChange = { viewModel.updateBuildingDiversityFactor(it.toDouble()) }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricReadoutTile(
                    label = "Master FAHU Diversified",
                    value = fmt0(shared.diversifiedDesignSupplyM3h),
                    unit = "m³/h",
                    subLabel = "Peak ${fmt0(shared.sumPeakSupplyM3h)} m³/h • ${fmt0(shared.diversifiedDesignSupplyCfm)} CFM",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f).testTag("shared_fahu_flow_tile")
                )
                MetricReadoutTile(
                    label = "Master FAHU Cooling",
                    value = fmt1(shared.masterFahuCoolingTons),
                    unit = "TR",
                    subLabel = "${fmt1(shared.masterFahuCoolingKw)} kW • VFD ${fmt1(shared.masterFahuVfdKw)} kW",
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f).testTag("shared_fahu_tr_tile")
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Per-Floor / Per-Kitchen Branch VAV Damper & Demand Schedule",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            shared.perKitchenModulationRows.forEach { row ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.padding(vertical = 3.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${row.floorLabel} • ${row.kitchenName} (${row.hoodCount} hood)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = row.branchDamperSizeMm,
                                style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Peak ${fmt0(row.peakSupplyM3h)} m³/h • Idle DCV ${fmt0(row.idleDcvSupplyM3h)} m³/h • ${row.dpSetpointPa}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = row.controlSequence,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            shared.controlStrategySteps.forEach { step ->
                Text(
                    text = step,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }

        // 3. Complete BMS & Fire Code Input/Output Matrix
        EngineeringSectionCard(
            title = "BMS & Fire Code I/O Interlock Schedule",
            icon = Icons.Outlined.Hub,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Security,
                        contentDescription = null,
                        tint = engColors.alert,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${shared.bmsAndFireIoSchedule.size} Points",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = bmsFilter == null && !hardwiredOnly,
                    onClick = { bmsFilter = null; hardwiredOnly = false },
                    label = { Text("All (${shared.bmsAndFireIoSchedule.size})") }
                )
                FilterChip(
                    selected = hardwiredOnly,
                    onClick = { hardwiredOnly = !hardwiredOnly; if (hardwiredOnly) bmsFilter = null },
                    label = { Text("Fire Hardwired") },
                    modifier = Modifier.testTag("bms_filter_fire")
                )
                BmsFireIoCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = bmsFilter == cat,
                        onClick = { bmsFilter = if (bmsFilter == cat) null else cat; hardwiredOnly = false },
                        label = { Text(cat.code) },
                        modifier = Modifier.testTag("bms_filter_${cat.code.lowercase()}")
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            val filteredIo = shared.bmsAndFireIoSchedule.filter { pt ->
                when {
                    hardwiredOnly -> pt.isLifeSafetyHardwired
                    bmsFilter != null -> pt.category == bmsFilter
                    else -> true
                }
            }

            filteredIo.forEach { pt ->
                val accent = if (pt.isLifeSafetyHardwired) engColors.alert else MaterialTheme.colorScheme.primary
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = accent.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.padding(vertical = 3.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${pt.tag} • ${pt.pointName}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (pt.isLifeSafetyHardwired) "${pt.category.code} • FIRE HARDWIRE" else pt.category.code,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = pt.engineeringAction,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Code: ${pt.codeReference}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
