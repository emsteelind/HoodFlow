package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WindPower
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CREATOR_SAFETY_DISCLAIMER
import com.example.domain.CalculationStandard
import com.example.domain.CookingDuty
import com.example.domain.Dw172AndSpecialEquipmentCatalogue
import com.example.domain.CountryJurisdiction
import com.example.domain.DimensionUnitSystem
import com.example.domain.DuctShape
import com.example.domain.DuctVelocityStatus
import com.example.domain.FuelType
import com.example.domain.GENERAL_REPORT_NOTES
import com.example.domain.HoodTreatmentOption
import com.example.domain.HoodType
import com.example.domain.KitchenAppliance
import com.example.domain.KitchenHoodCalculator
import com.example.domain.KitchenLayoutType
import com.example.domain.SupplyAirDeliveryMethod
import com.example.domain.UntreatedInductionVerdict
import com.example.domain.dw172EquipmentCatalogue
import com.example.ui.HoodCalculatorUiState
import com.example.ui.HoodCalculatorViewModel
import com.example.ui.components.DuctSizingCalculatorCard
import com.example.ui.components.DuctVelocityStatusPill
import com.example.ui.components.EngineeringSectionCard
import com.example.ui.components.EquipmentTransparencyTable
import com.example.ui.components.GpsJurisdictionBanner
import com.example.ui.components.HoodDiagramCanvas
import com.example.ui.components.HoodInstallationDetailsCard
import com.example.ui.components.MetricReadoutTile
import com.example.ui.components.MultiKitchenHoodSelectorCard
import com.example.ui.components.ParameterSlider
import com.example.ui.components.SeismicHangingLoadCalculatorCard
import com.example.ui.components.SpigotSizeCalculatorCard
import com.example.ui.components.Ul1046GreaseFilterCard
import com.example.ui.components.VentlessRecirculationGuidanceCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEngineeringColors
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel,
    onExportPdfClick: () -> Unit,
    onSharePdfClick: () -> Unit,
    onOpenScopeTab: () -> Unit,
    onRequestGpsCountry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val input = uiState.input
    val bundle = uiState.bundle
    val effective = bundle.effectiveInput
    val result = bundle.primaryResult
    val recommendation = bundle.hoodRecommendation
    val supply = bundle.supplyAirResult
    val dcv = bundle.dcvResult
    val spigots = bundle.spigotSizing
    val pcu = bundle.pcuResult
    val engColors = LocalEngineeringColors.current

    var showFormulaDetails by remember { mutableStateOf(true) }
    var editingAppliance by remember { mutableStateOf<KitchenAppliance?>(null) }

    // Pull-down equipment selector state
    val dw172Catalogue = remember { dw172EquipmentCatalogue() }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var equipmentPickerMode by remember { mutableStateOf(0) } // 0 = DW/172 Standard, 1 = Special Sub-Section, 2 = Custom
    val isCustomEquipmentMode = equipmentPickerMode == 2
    var selectedSpecialGroup by remember { mutableStateOf("All Special") }
    var draftPreset by remember {
        mutableStateOf(
            dw172Catalogue.firstOrNull { !it.isSpecialNonDw172Equipment && it.name.contains("6-Burner Gas Open Top Range") }
                ?: dw172Catalogue.first()
        )
    }
    var draftFuel by remember { mutableStateOf(draftPreset.fuelType) }
    var draftLengthMm by remember { mutableStateOf(draftPreset.lengthMm.toInt().toString()) }
    var draftDepthMm by remember { mutableStateOf(draftPreset.depthMm.toInt().toString()) }
    var draftPowerKw by remember { mutableStateOf(draftPreset.powerKw.toString()) }
    var draftQty by remember { mutableStateOf("1") }
    var draftCoeffText by remember { mutableStateOf(fmt2(draftPreset.airflowCoefficient)) }
    var customName by remember { mutableStateOf("") }
    var customDuty by remember { mutableStateOf(CookingDuty.HEAVY) }
    var customHpSteam by remember { mutableStateOf(false) }

    val isCondensateHood = input.hoodType == HoodType.CONDENSATE_HOOD
    val isTypeIIHeatExhaust = input.hoodType == HoodType.TYPE_II_HEAT_EXHAUST
    val isTypeIIHood = isCondensateHood || isTypeIIHeatExhaust
    val hasCookingEquipment = KitchenHoodCalculator.hasCookingEquipment(input)
    val solidFuelActive = KitchenHoodCalculator.isSolidFuelActive(input)
    val selectableCatalogue = remember(isCondensateHood, equipmentPickerMode, selectedSpecialGroup) {
        if (isCondensateHood) {
            val warewashers = dw172Catalogue.filter { it.isDishwasherEquipment }
            if (equipmentPickerMode == 1) {
                val specialW = warewashers.filter { it.isSpecialNonDw172Equipment }
                specialW.ifEmpty { warewashers }
            } else {
                val dwW = warewashers.filter { !it.isSpecialNonDw172Equipment }
                dwW.ifEmpty { warewashers }
            }
        } else {
            when (equipmentPickerMode) {
                1 -> dw172Catalogue.filter {
                    it.isSpecialNonDw172Equipment &&
                        (selectedSpecialGroup == "All Special" || it.specialEquipmentGroup == selectedSpecialGroup)
                }
                else -> dw172Catalogue.filter { !it.isSpecialNonDw172Equipment }
            }
        }
    }

    LaunchedEffect(isCondensateHood, equipmentPickerMode, selectedSpecialGroup) {
        if (equipmentPickerMode != 2 && selectableCatalogue.isNotEmpty() && draftPreset !in selectableCatalogue) {
            val next = selectableCatalogue.first()
            draftPreset = next
            draftFuel = if (isCondensateHood) FuelType.ELECTRIC else next.fuelType
            draftLengthMm = next.lengthMm.toInt().toString()
            draftDepthMm = next.depthMm.toInt().toString()
            draftPowerKw = next.powerKw.toString()
            draftCoeffText = fmt2(next.recommendedMultiplierForFuel(draftFuel))
            if (isCondensateHood) {
                customHpSteam = true
                customDuty = CookingDuty.LIGHT
            }
        } else if (isCondensateHood && !draftPreset.isDishwasherEquipment) {
            val dw = dw172Catalogue.first { it.isDishwasherEquipment }
            draftPreset = dw
            draftFuel = FuelType.ELECTRIC
            draftLengthMm = dw.lengthMm.toInt().toString()
            draftDepthMm = dw.depthMm.toInt().toString()
            draftPowerKw = dw.powerKw.toString()
            draftCoeffText = fmt2(dw.airflowCoefficient)
            customHpSteam = true
            customDuty = CookingDuty.LIGHT
        }
    }

    var ceilingHeightText by remember(input.ventilatedCeilingHeightM) {
        mutableStateOf(fmt2(input.ventilatedCeilingHeightM))
    }
    var countryDropdownExpanded by remember { mutableStateOf(false) }

    val isImperial = input.unitSystem == DimensionUnitSystem.IMPERIAL

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // STEP 1: Project Details (Entered First)
            item {
                EngineeringSectionCard(
                    title = "1. Project Details & Jurisdiction",
                    icon = Icons.AutoMirrored.Outlined.Assignment,
                    trailing = {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = engColors.royalGoldSoft,
                            border = BorderStroke(1.dp, engColors.royalGold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "Beta Reference",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                ) {
                    Text(
                        text = "Facility Type",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            com.example.domain.FacilitySector.COMMERCIAL_KITCHEN to "Commercial Kitchen",
                            com.example.domain.FacilitySector.FLIGHT_CATERING to "Flight Catering",
                            com.example.domain.FacilitySector.MARINE_GALLEY to "Marine Galley"
                        ).forEach { (sector, label) ->
                            FilterChip(
                                selected = input.facilitySector == sector,
                                onClick = { viewModel.selectFacilitySector(sector) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("step1_facility_${sector.name.lowercase()}")
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = input.projectName,
                        onValueChange = { viewModel.updateProjectMetadata(projectName = it) },
                        label = { Text("Project Name") },
                        placeholder = { Text("Enter project name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("step1_project_name")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = input.clientName,
                            onValueChange = { viewModel.updateProjectMetadata(clientName = it) },
                            label = { Text("Client Name") },
                            placeholder = { Text("Enter client name") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("step1_client_name")
                        )
                        OutlinedTextField(
                            value = input.engineerName,
                            onValueChange = { viewModel.updateProjectMetadata(engineerName = it) },
                            label = { Text("Engineer Name") },
                            placeholder = { Text("Enter engineer name") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("step1_engineer_name")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = input.consultantName,
                            onValueChange = { viewModel.updateProjectMetadata(consultantName = it) },
                            label = { Text("Kitchen Consultant") },
                            placeholder = { Text("Optional") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("step1_consultant_name")
                        )
                        OutlinedTextField(
                            value = input.equipmentContractorName,
                            onValueChange = { viewModel.updateProjectMetadata(equipmentContractorName = it) },
                            label = { Text("Equipment Contractor") },
                            placeholder = { Text("Optional") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("step1_contractor_name")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Kitchen Layout Type (Supply Air Basis)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KitchenLayoutType.entries.forEach { layout ->
                            FilterChip(
                                selected = input.kitchenLayout == layout,
                                onClick = { viewModel.selectKitchenLayout(layout) },
                                label = { Text(layout.shortLabel) },
                                modifier = Modifier.testTag("kitchen_layout_${layout.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Country / Jurisdiction Regulatory Code",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    GpsJurisdictionBanner(
                        uiState = uiState,
                        onRequestGpsRefresh = onRequestGpsCountry
                    )
                    Spacer(Modifier.height(8.dp))
                    ExposedDropdownMenuBox(
                        expanded = countryDropdownExpanded,
                        onExpandedChange = { countryDropdownExpanded = !countryDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = "${input.selectedCountry.countryName} (${input.selectedCountry.shortCode})",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select Country / Region Code") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("step1_country_selector")
                        )
                        ExposedDropdownMenu(
                            expanded = countryDropdownExpanded,
                            onDismissRequest = { countryDropdownExpanded = false }
                        ) {
                            CountryJurisdiction.entries.forEach { country ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = "${country.countryName} (${country.shortCode})",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            Text(
                                                text = country.governingCodes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    },
                                    onClick = {
                                        viewModel.selectCountry(country)
                                        countryDropdownExpanded = false
                                    },
                                    modifier = Modifier.testTag("country_option_${country.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    val activeCountry = bundle.activeCountryResult
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = engColors.royalGoldSoft.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, engColors.royalGold.copy(alpha = 0.65f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${activeCountry.jurisdiction.countryName}: ${activeCountry.jurisdiction.governingCodes}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Country Design Extract: ${fmt0(activeCountry.flowM3PerHour)} m³/h • ${fmt0(activeCountry.flowCfm)} CFM • ${fmt0(activeCountry.flowLitersPerSec)} L/s | Duct: ${fmt2(activeCountry.ductVelocityMs)} m/s (${fmt0(activeCountry.ductVelocityFpm)} fpm)",
                                style = MonoMetricStyle.copy(fontSize = 11.5.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = activeCountry.governingBasis,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "Workbook & Display Units",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DimensionUnitSystem.entries.forEach { unitSys ->
                            FilterChip(
                                selected = input.unitSystem == unitSys,
                                onClick = { viewModel.setUnitSystem(unitSys) },
                                label = { Text(unitSys.label) },
                                modifier = Modifier.testTag("step1_unit_${unitSys.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // STEP 1B: Kitchens & Per-Kitchen Hood Selector (Selected BEFORE Equipment Calculation)
            item {
                MultiKitchenHoodSelectorCard(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }

            // STEP 2: Hood Position Number & Configuration
            item {
                EngineeringSectionCard(
                    title = "2. Hood Position Number",
                    icon = Icons.Outlined.LocationOn
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = input.hoodPositionNumber,
                            onValueChange = { viewModel.updateHoodPositionNumber(it) },
                            label = { Text("Hood Position No.") },
                            placeholder = { Text("POS-01") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_hood_position_number")
                        )
                        OutlinedTextField(
                            value = input.hoodTag,
                            onValueChange = { viewModel.updateProjectMetadata(hoodTag = it) },
                            label = { Text("Hood Tag / Ref") },
                            placeholder = { Text("KH-01") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_hood_tag")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Hood Mounting Type",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HoodType.entries.forEach { type ->
                            val chipEnabled = !(type == HoodType.CONDENSATE_HOOD && hasCookingEquipment)
                            FilterChip(
                                selected = input.hoodType == type,
                                enabled = chipEnabled,
                                onClick = { viewModel.selectHoodType(type) },
                                label = { Text(type.shortLabel) },
                                modifier = Modifier.testTag("hood_type_${type.name.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = input.hoodType.openSidesDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (hasCookingEquipment) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Note: Condensate Hood is locked while cooking equipment is selected below.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = engColors.warn
                        )
                    }

                    // Required Ceiling Installation Height when Ventilated Ceiling is selected
                    AnimatedVisibility(visible = input.hoodType == HoodType.VENTILATED_CEILING) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = engColors.royalGoldSoft.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, engColors.royalGold)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Required: Ventilated Ceiling Installation Height (m)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Floor-to-plenum ceiling height is always required to compute thermal plume rise H = ceiling height − 0.90 m cooking surface.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = ceilingHeightText,
                                        onValueChange = { raw ->
                                            val filtered = raw.filter { it.isDigit() || it == '.' }
                                            ceilingHeightText = filtered
                                            filtered.toDoubleOrNull()?.let { parsed ->
                                                if (parsed in 2.10..4.00) {
                                                    viewModel.updateVentilatedCeilingHeightM(parsed)
                                                }
                                            }
                                        },
                                        label = { Text("Ceiling Installation Height (m, 2.10–4.00)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("input_ventilated_ceiling_height")
                                    )
                                    ParameterSlider(
                                        label = "Adjust Ceiling Height",
                                        value = input.ventilatedCeilingHeightM.toFloat(),
                                        valueText = "${fmt2(input.ventilatedCeilingHeightM)} m (Plume H = ${fmt2(effective.clearanceHeightM)} m)",
                                        valueRange = 2.10f..4.00f,
                                        onValueChange = { viewModel.updateVentilatedCeilingHeightM(it.toDouble()) }
                                    )
                                }
                            }
                        }
                    }

                    // Treatment / Filtration Option for Cooking Hoods & Ventilated Ceilings
                    if (!isTypeIIHood) {
                        val allowedTreatments = KitchenHoodCalculator.allowedTreatmentOptions(input)
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Hood / Ventilated Ceiling Treatment Option",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = engColors.royalGoldSoft,
                                border = BorderStroke(1.dp, engColors.royalGold),
                                modifier = Modifier.testTag("hood_pressure_drop_badge")
                            ) {
                                Text(
                                    text = "Hood ΔP: ${bundle.hoodPressureDropPa} Pa",
                                    style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HoodTreatmentOption.entries.forEach { option ->
                                val enabled = option in allowedTreatments
                                FilterChip(
                                    selected = input.treatmentOption == option,
                                    enabled = enabled,
                                    onClick = { viewModel.selectTreatmentOption(option) },
                                    label = {
                                        Text(
                                            text = if (option == HoodTreatmentOption.WATER_MIST && !solidFuelActive) {
                                                "Water Mist (${option.pressureDropPa} Pa • Solid Fuel Only)"
                                            } else {
                                                "${option.label} (${option.pressureDropPa} Pa)"
                                            }
                                        )
                                    },
                                    modifier = Modifier.testTag("treatment_option_${option.name.lowercase()}")
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when {
                                input.hoodType == HoodType.VENTLESS_RECIRCULATING ->
                                    "Ventless Self-Contained Multi-Stage Filtration (Baffle + HEPA + Carbon, Hood ΔP ${bundle.hoodPressureDropPa} Pa): Factory-inbuilt UL 300 fire suppression required."
                                solidFuelActive ->
                                    "Charcoal / Wood / Solid Fuel active (${bundle.hoodPressureDropPa} Pa): Water Mist is exclusively required (${input.treatmentOption.description})."
                                else ->
                                    "${input.treatmentOption.label} (${bundle.hoodPressureDropPa} Pa): ${input.treatmentOption.description}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (solidFuelActive || input.hoodType == HoodType.VENTLESS_RECIRCULATING) engColors.warn else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = if (isTypeIIHeatExhaust) {
                                    "Type II Heat Removal / Exhaust-Only Hood active — removes sensible heat, light fumes, and steam from non-grease ovens & warmers (no heavy grease filters)."
                                } else {
                                    "Type II Dishwasher Condensate Hood active — baffle-free sloped condensate gutter (cooking equipment & grease treatments disabled)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // STEP 3: Equipment Under the Hood (Pull-Down Menu, Gas/Electricity, Equipment Dimensions)
            item {
                EngineeringSectionCard(
                    title = "3. Equipment Under Hood (DW172)",
                    icon = Icons.Outlined.LocalFireDepartment
                ) {
                    if (isCondensateHood) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = engColors.warnContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, engColors.warn),
                            modifier = Modifier.padding(bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = engColors.warn,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Condensate Hood selected: cooking equipment cannot be added. Only dishwashers / warewashers are permitted.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // DW/172 Standard vs Special Equipments Sub-Section vs Custom toggle
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = equipmentPickerMode == 0,
                            onClick = { equipmentPickerMode = 0 },
                            label = { Text("DW/172:2018 Standard") },
                            modifier = Modifier.testTag("equip_mode_catalogue")
                        )
                        FilterChip(
                            selected = equipmentPickerMode == 1,
                            onClick = { equipmentPickerMode = 1 },
                            label = { Text("Special Equipments") },
                            modifier = Modifier.testTag("equip_mode_special")
                        )
                        FilterChip(
                            selected = equipmentPickerMode == 2,
                            onClick = {
                                equipmentPickerMode = 2
                                if (isCondensateHood) {
                                    customHpSteam = true
                                    draftFuel = FuelType.ELECTRIC
                                    if ((draftCoeffText.toDoubleOrNull() ?: 1.0) < 1.30) {
                                        draftCoeffText = "1.45"
                                    }
                                }
                            },
                            label = { Text("Custom / Unlisted") },
                            modifier = Modifier.testTag("equip_mode_custom")
                        )
                    }

                    if (equipmentPickerMode == 1 && !isCondensateHood) {
                        Spacer(Modifier.height(6.dp))
                        val specialFilterTabs = remember {
                            listOf("All Special") + Dw172AndSpecialEquipmentCatalogue.specialEquipmentGroups
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            specialFilterTabs.forEach { group ->
                                FilterChip(
                                    selected = selectedSpecialGroup == group,
                                    onClick = { selectedSpecialGroup = group },
                                    label = {
                                        Text(
                                            text = group,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (!isCustomEquipmentMode) {
                        // Pull-down Dropdown Menu
                        ExposedDropdownMenuBox(
                            expanded = dropdownExpanded,
                            onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = "${draftPreset.name} (${fmt2(draftPreset.airflowCoefficient)}×)",
                                onValueChange = {},
                                readOnly = true,
                                label = {
                                    Text(
                                        when {
                                            isCondensateHood -> "Select Warewasher / HP Steam Equipment (Type II)"
                                            equipmentPickerMode == 1 -> "Special Equipments Sub-Section (${selectableCatalogue.size} items)"
                                            else -> "Published DW/172:2018 Schedule (${selectableCatalogue.size} items)"
                                        }
                                    )
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                                },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                    .fillMaxWidth()
                                    .testTag("dw172_equipment_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                selectableCatalogue.forEach { item ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = item.name,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                                )
                                                Text(
                                                    text = "${item.dw172StatusBadge} • Coeff ${fmt2(item.airflowCoefficient)}× • ${item.duty.shortLabel}${if (item.highPressureSteam) " • HP Steam" else ""}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (item.isSpecialNonDw172Equipment) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = "${item.formattedFuelCoeffSummary()} • ${item.lengthMm.toInt()}×${item.depthMm.toInt()} mm • ${fmt1(item.powerKw)} kW",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        onClick = {
                                            draftPreset = item
                                            draftFuel = if (isCondensateHood) FuelType.ELECTRIC else item.fuelType
                                            draftLengthMm = item.lengthMm.toInt().toString()
                                            draftDepthMm = item.depthMm.toInt().toString()
                                            draftPowerKw = item.powerKw.toString()
                                            draftCoeffText = fmt2(item.recommendedMultiplierForFuel(draftFuel))
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        val activeAreaCoeff = draftPreset.activeDw172CoeffM3sPerM2(draftFuel)
                        val fuelSupported = draftFuel in draftPreset.supportedFuels
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (draftPreset.isSpecialNonDw172Equipment) {
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (draftPreset.isSpecialNonDw172Equipment) {
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${draftPreset.dw172StatusBadge} • ${draftPreset.specialEquipmentGroup}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (draftPreset.isSpecialNonDw172Equipment) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "DW/172 Coeffs: ${draftPreset.formattedFuelCoeffSummary()} | Basis: ${draftPreset.dw172BasisAnalogue}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        draftPreset.requiresManufacturerData && activeAreaCoeff == null ->
                                            "Active Fuel (${draftFuel.shortLabel}): Manufacturer heat/steam data required (no generic DW/172 entry)."
                                        !fuelSupported ->
                                            "Note: Selected ${draftFuel.shortLabel} is outside catalogue primary fuels (${draftPreset.supportedFuels.joinToString("/") { it.shortLabel }}); verify burner/element rating."
                                        activeAreaCoeff != null ->
                                            "Active ${draftFuel.shortLabel} Extract Coefficient: ${fmt2(activeAreaCoeff)} m³/s/m² • Supported Fuels: ${draftPreset.supportedFuels.joinToString(" / ") { it.shortLabel }}"
                                        else ->
                                            "Supported Fuels: ${draftPreset.supportedFuels.joinToString(" / ") { it.shortLabel }}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (!fuelSupported || draftPreset.requiresManufacturerData) engColors.warn else MaterialTheme.colorScheme.secondary
                                )
                                if (draftPreset.equipmentNotes.isNotBlank()) {
                                    Text(
                                        text = "${draftPreset.originRegionTag}: ${draftPreset.equipmentNotes}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text("Special / Unlisted Equipment Name") },
                            placeholder = { Text("e.g. Chain Rotary BBQ, Wood Smoker, Trolley Washer") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_equip_name")
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "High-Pressure Steam / Warewasher",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "Enables Type II condensate hood & steam spillage guidance",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = customHpSteam || isCondensateHood,
                                enabled = !isCondensateHood,
                                onCheckedChange = { checked ->
                                    customHpSteam = checked
                                    if (checked) {
                                        draftFuel = FuelType.ELECTRIC
                                        customDuty = CookingDuty.LIGHT
                                        if ((draftCoeffText.toDoubleOrNull() ?: 1.0) < 1.35) {
                                            draftCoeffText = "1.45"
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("custom_equip_hp_steam")
                            )
                        }
                        if (!isCondensateHood && !customHpSteam) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Custom Duty Class",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CookingDuty.entries.forEach { d ->
                                    FilterChip(
                                        selected = customDuty == d,
                                        onClick = {
                                            customDuty = d
                                            draftCoeffText = when (d) {
                                                CookingDuty.LIGHT -> "1.05"
                                                CookingDuty.MEDIUM -> "1.20"
                                                CookingDuty.HEAVY -> "1.40"
                                                CookingDuty.EXTRA_HEAVY -> "1.55"
                                            }
                                        },
                                        label = { Text(d.shortLabel) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Operational Fuel (Gas / Electric / Solid Fuel) selector for the selected equipment
                    val lockElectricOnly = isCondensateHood || (isCustomEquipmentMode && customHpSteam)
                    Text(
                        text = "Operational Fuel (Gas / Electric / Solid Fuel)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FuelType.entries.forEach { fuel ->
                            val fuelEnabled = !lockElectricOnly || fuel == FuelType.ELECTRIC
                            val fuelAreaCoeff = if (!isCustomEquipmentMode) draftPreset.activeDw172CoeffM3sPerM2(fuel) else null
                            val fuelSuffix = if (!isCustomEquipmentMode && fuelAreaCoeff != null) {
                                " (${fmt2(fuelAreaCoeff)})"
                            } else {
                                ""
                            }
                            FilterChip(
                                selected = (if (lockElectricOnly) FuelType.ELECTRIC else draftFuel) == fuel,
                                enabled = fuelEnabled,
                                onClick = {
                                    draftFuel = fuel
                                    if (!isCustomEquipmentMode) {
                                        draftCoeffText = fmt2(draftPreset.recommendedMultiplierForFuel(fuel))
                                    }
                                },
                                label = { Text("${fuel.label}$fuelSuffix") },
                                modifier = Modifier.testTag("draft_fuel_${fuel.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Equipment Dimensions (Length mm, Depth mm), kW, Qty & Airflow Coefficient
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draftLengthMm,
                            onValueChange = { draftLengthMm = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Length (mm)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("draft_equip_length_mm")
                        )
                        OutlinedTextField(
                            value = draftDepthMm,
                            onValueChange = { draftDepthMm = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Depth (mm)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("draft_equip_depth_mm")
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draftPowerKw,
                            onValueChange = { draftPowerKw = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Power (kW)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("draft_equip_power_kw")
                        )
                        OutlinedTextField(
                            value = draftCoeffText,
                            onValueChange = { draftCoeffText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Coeff (1.0–2.0)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("draft_equip_coeff")
                        )
                        OutlinedTextField(
                            value = draftQty,
                            onValueChange = { draftQty = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Qty") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.65f)
                                .testTag("draft_equip_qty")
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = {
                            val len = draftLengthMm.toDoubleOrNull()?.coerceIn(200.0, 5000.0) ?: draftPreset.lengthMm
                            val dep = draftDepthMm.toDoubleOrNull()?.coerceIn(200.0, 3000.0) ?: draftPreset.depthMm
                            val kw = draftPowerKw.toDoubleOrNull()?.coerceIn(0.5, 250.0) ?: draftPreset.powerKw
                            val qty = draftQty.toIntOrNull()?.coerceIn(1, 20) ?: 1
                            val coeff = (draftCoeffText.toDoubleOrNull() ?: if (isCustomEquipmentMode) 1.25 else draftPreset.airflowCoefficient)
                                .coerceIn(1.0, 2.0)

                            if (!isCustomEquipmentMode) {
                                viewModel.addAppliance(
                                    draftPreset.copy(
                                        fuelType = if (isCondensateHood) FuelType.ELECTRIC else draftFuel,
                                        lengthMm = len,
                                        depthMm = dep,
                                        powerKw = kw,
                                        quantity = qty,
                                        airflowCoefficient = coeff
                                    )
                                )
                            } else {
                                val effectiveHpSteam = customHpSteam || isCondensateHood
                                val effectiveDuty = if (effectiveHpSteam) CookingDuty.LIGHT else customDuty
                                val effectiveFuel = if (effectiveHpSteam) FuelType.ELECTRIC else draftFuel
                                val effectiveCat = when {
                                    effectiveHpSteam -> com.example.domain.Dw172EquipmentCategory.STEAM_VAPOUR
                                    effectiveFuel == FuelType.SOLID_FUEL || effectiveDuty == CookingDuty.EXTRA_HEAVY ->
                                        com.example.domain.Dw172EquipmentCategory.SOLID_FUEL
                                    effectiveDuty == CookingDuty.HEAVY ->
                                        com.example.domain.Dw172EquipmentCategory.CHARGRILLS_WOKS
                                    effectiveDuty == CookingDuty.LIGHT ->
                                        com.example.domain.Dw172EquipmentCategory.OVENS_WARMING
                                    else -> com.example.domain.Dw172EquipmentCategory.RANGES_FRYERS
                                }
                                val rate = when (effectiveDuty) {
                                    CookingDuty.LIGHT -> 0.016
                                    CookingDuty.MEDIUM -> 0.025
                                    CookingDuty.HEAVY -> 0.036
                                    CookingDuty.EXTRA_HEAVY -> 0.050
                                }
                                viewModel.addAppliance(
                                    KitchenAppliance(
                                        name = customName.trim().ifBlank {
                                            if (effectiveHpSteam) "Custom High-Pressure Steam Washer" else "Custom Special Equipment"
                                        },
                                        powerKw = kw,
                                        lengthMm = len,
                                        depthMm = dep,
                                        quantity = qty,
                                        duty = effectiveDuty,
                                        category = effectiveCat,
                                        fuelType = effectiveFuel,
                                        dw172ExtractRateM3sPerKw = rate,
                                        airflowCoefficient = coeff,
                                        originRegionTag = if (effectiveHpSteam) "Custom Warewasher / HP Steam" else "Custom / Unlisted",
                                        highPressureSteam = effectiveHpSteam,
                                        isSteamOrVapourOnly = effectiveHpSteam,
                                        isDishwasher = effectiveHpSteam,
                                        isSpecialNonDw172Equipment = true,
                                        specialEquipmentGroup = if (effectiveHpSteam) "Kettles / Cauldrons / Pans / Fryers / Steamers" else "Other Specialist Commercial Equipment",
                                        dw172StatusBadge = "C — Custom / Site-Specific",
                                        dw172BasisAnalogue = "Site Engineer Input",
                                        supportedFuels = listOf(effectiveFuel),
                                        requiresManufacturerData = true
                                    )
                                )
                            }
                        },
                        enabled = !(!isCustomEquipmentMode && isCondensateHood && !draftPreset.isDishwasherEquipment),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_appliance_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                isCondensateHood -> "Add Warewasher Under Condensate Hood"
                                isCustomEquipmentMode -> "Add Special / Custom Equipment"
                                else -> "Add Equipment Under Hood"
                            }
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Selected Equipment Under ${input.hoodPositionNumber.ifBlank { "POS-01" }}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Total Load: ${fmt1(input.effectiveConnectedKw)} kW • Footprint: ${fmt0(recommendation.totalEquipmentLengthMm)} × ${fmt0(recommendation.maxEquipmentDepthMm)} mm",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Governing Max Coefficient: ${fmt2(result.maxEquipmentCoefficient)}× (${result.governingCoefficientEquipment})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (result.maxEquipmentCoefficient > 1.0) engColors.royalEnd else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("max_equipment_coeff_badge")
                            )
                        }
                        Switch(
                            checked = input.useApplianceSchedule,
                            onCheckedChange = { viewModel.setUseApplianceSchedule(it) },
                            modifier = Modifier.testTag("toggle_appliance_schedule")
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    if (input.useApplianceSchedule) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            input.appliances.forEach { appliance ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Kitchen,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = appliance.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val secTag = if (appliance.isSpecialNonDw172Equipment) "Special" else "DW/172"
                                            val activeAreaC = appliance.activeDw172CoeffM3sPerM2()?.let { " • ${fmt2(it)} m³/s/m²" } ?: ""
                                            Text(
                                                text = "$secTag • ${appliance.originRegionTag} • Coeff ${fmt2(appliance.airflowCoefficient)}×$activeAreaC${if (appliance.highPressureSteam) " • HP Steam" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (appliance.isSpecialNonDw172Equipment) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${appliance.fuelType.shortLabel} • ${fmt0(appliance.lengthMm)}×${fmt0(appliance.depthMm)} mm • ${fmt1(appliance.powerKw)} kW ea",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = { editingAppliance = appliance },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Edit,
                                                contentDescription = "Edit dimensions, fuel or coefficient",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.updateApplianceQuantity(appliance.id, -1) },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(Icons.Outlined.Remove, contentDescription = "Decrease quantity")
                                        }
                                        Text(
                                            text = "${appliance.quantity}",
                                            style = MonoMetricStyle.copy(fontSize = 13.sp),
                                            modifier = Modifier.padding(horizontal = 2.dp)
                                        )
                                        IconButton(
                                            onClick = { viewModel.updateApplianceQuantity(appliance.id, +1) },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = "Increase quantity")
                                        }
                                        IconButton(
                                            onClick = { viewModel.removeAppliance(appliance.id) },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Remove appliance",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        ParameterSlider(
                            label = "Total Connected Thermal Load (kW)",
                            value = input.manualTotalKw.toFloat(),
                            valueText = "${fmt1(input.manualTotalKw)} kW",
                            valueRange = 5f..250f,
                            onValueChange = { viewModel.updateManualTotalKw(it.toDouble()) }
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    ParameterSlider(
                        label = "Simultaneity / Diversity Factor (φ)",
                        value = input.simultaneityFactor.toFloat(),
                        valueText = fmt2(input.simultaneityFactor),
                        valueRange = 0.4f..1.0f,
                        onValueChange = { viewModel.updateSimultaneityFactor(it.toDouble()) },
                        helperText = "Commercial diversity: 0.65 – 0.85 • Dominant Fuel: ${input.fuelType.label} • Duty: ${input.duty.shortLabel}"
                    )

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Entered Equipment Schedule — Dimensions, Power & Coefficient Table",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    EquipmentTransparencyTable(bundle = bundle)
                }
            }

            // STEP 4: Auto-Calculated Hood Dimensions (DW172 Overhang) & Suggested Hood Type
            item {
                EngineeringSectionCard(
                    title = "4. Auto-Calculated Hood Size (DW172 Overhang)",
                    icon = Icons.Outlined.Straighten,
                    trailing = {
                        OutlinedButton(
                            onClick = { viewModel.toggleUnitSystem() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("toggle_units_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isImperial) "ft / in" else "m / mm",
                                style = MaterialTheme.typography.labelMedium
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
                                text = "Auto-Size Hood from Equipment + DW172 Overhang",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "DW172 Overhang: +${recommendation.recommendedOverhangMm} mm on open sides",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Switch(
                            checked = input.autoSizeHoodFromEquipment,
                            onCheckedChange = { viewModel.setAutoSizeHoodFromEquipment(it) },
                            modifier = Modifier.testTag("toggle_auto_size_hood")
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricReadoutTile(
                            label = "Hood Length (L)",
                            value = if (isImperial) fmt2(effective.hoodLengthM * 3.28084) else fmt2(effective.hoodLengthM),
                            unit = if (isImperial) "ft" else "m",
                            subLabel = "${fmt0(effective.hoodLengthM * 1000)} mm (Equip: ${fmt0(recommendation.totalEquipmentLengthMm)} mm)",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auto_hood_length_tile")
                        )
                        MetricReadoutTile(
                            label = "Hood Depth (W)",
                            value = if (isImperial) fmt2(effective.hoodDepthM * 3.28084) else fmt2(effective.hoodDepthM),
                            unit = if (isImperial) "ft" else "m",
                            subLabel = "${fmt0(effective.hoodDepthM * 1000)} mm (Equip: ${fmt0(recommendation.maxEquipmentDepthMm)} mm)",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auto_hood_depth_tile")
                        )
                    }

                    if (!input.autoSizeHoodFromEquipment) {
                        Spacer(Modifier.height(10.dp))
                        ParameterSlider(
                            label = "Manual Hood Length (L)",
                            value = input.hoodLengthM.toFloat(),
                            valueText = "${fmt2(input.hoodLengthM)} m (${fmt0(input.hoodLengthM * 1000)} mm)",
                            valueRange = 1.0f..8.0f,
                            onValueChange = { viewModel.updateHoodLengthM(it.toDouble()) }
                        )
                        ParameterSlider(
                            label = "Manual Hood Depth (W)",
                            value = input.hoodDepthM.toFloat(),
                            valueText = "${fmt2(input.hoodDepthM)} m (${fmt0(input.hoodDepthM * 1000)} mm)",
                            valueRange = 0.7f..3.0f,
                            onValueChange = { viewModel.updateHoodDepthM(it.toDouble()) }
                        )
                        ParameterSlider(
                            label = "Manual Overhang",
                            value = input.overhangM.toFloat(),
                            valueText = "${fmt0(input.overhangM * 1000)} mm",
                            valueRange = 0.05f..0.45f,
                            onValueChange = { viewModel.updateOverhangM(it.toDouble()) }
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    if (input.hoodType == HoodType.VENTILATED_CEILING) {
                        val ceilingDisplay = if (isImperial) {
                            "${fmt2(input.ventilatedCeilingHeightM * 3.28084)} ft"
                        } else {
                            "${fmt2(input.ventilatedCeilingHeightM)} m (Plume H = ${fmt2(effective.clearanceHeightM)} m)"
                        }
                        ParameterSlider(
                            label = "Ventilated Ceiling Installation Height",
                            value = input.ventilatedCeilingHeightM.toFloat(),
                            valueText = ceilingDisplay,
                            valueRange = 2.10f..4.00f,
                            onValueChange = { viewModel.updateVentilatedCeilingHeightM(it.toDouble()) },
                            helperText = "Open perimeter: ${fmt2(result.openPerimeterM)} m • Curtain area: ${fmt2(result.openCurtainAreaM2)} m²"
                        )
                    } else {
                        val heightDisplay = if (isImperial) {
                            "${fmt2(effective.clearanceHeightM * 3.28084)} ft"
                        } else {
                            "${fmt2(effective.clearanceHeightM)} m (${fmt0(effective.clearanceHeightM * 1000)} mm)"
                        }
                        ParameterSlider(
                            label = "Cooking Surface to Hood Clearance (H)",
                            value = effective.clearanceHeightM.toFloat(),
                            valueText = heightDisplay,
                            valueRange = 0.5f..2.3f,
                            onValueChange = { viewModel.updateClearanceHeightM(it.toDouble()) },
                            helperText = "Open perimeter: ${fmt2(result.openPerimeterM)} m • Curtain area: ${fmt2(result.openCurtainAreaM2)} m²"
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    val geom = bundle.installationGeometry
                    val bodyDisplay = if (isImperial) {
                        "${fmt1(effective.hoodBodyHeightMm / 25.4)} in (${effective.hoodBodyHeightMm} mm)"
                    } else {
                        "${effective.hoodBodyHeightMm} mm (Top ${fmt2(geom.hoodTopElevationAfflM)} m AFFL)"
                    }
                    ParameterSlider(
                        label = "Hood Body Height",
                        value = effective.hoodBodyHeightMm.toFloat(),
                        valueText = bodyDisplay,
                        valueRange = 350f..1000f,
                        onValueChange = { viewModel.updateHoodBodyHeightMm(it.toInt()) },
                        helperText = "Install height AFFL: ${fmt2(geom.installationHeightAfflM)} m • Method: ${geom.methodOfInstallationTitle}",
                        modifier = Modifier.testTag("slider_hood_body_height")
                    )

                    if (input.hoodType != HoodType.VENTILATED_CEILING) {
                        val rcpDisplay = if (isImperial) {
                            "${fmt2(effective.rcpCeilingHeightM * 3.28084)} ft AFFL"
                        } else {
                            "${fmt2(effective.rcpCeilingHeightM)} m AFFL (${fmt0(effective.rcpCeilingHeightM * 1000)} mm)"
                        }
                        ParameterSlider(
                            label = "RCP / False Ceiling Height (AFFL)",
                            value = effective.rcpCeilingHeightM.toFloat(),
                            valueText = rcpDisplay,
                            valueRange = 2.10f..4.50f,
                            onValueChange = { viewModel.updateRcpCeilingHeightM(it.toDouble()) },
                            helperText = "RCP Intersection: ${geom.rcpIntersectionType.label}",
                            modifier = Modifier.testTag("slider_rcp_ceiling_height")
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Suggested Hood Type Banner
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (recommendation.warningIfMismatch != null) {
                            engColors.warnContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (recommendation.warningIfMismatch != null) engColors.warn else MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Suggested Hood: ${recommendation.suggestedHoodType.label}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = recommendation.canopyClassTitle,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = recommendation.rationale,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Filtration: ${recommendation.filtrationSpec}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (recommendation.warningIfMismatch != null) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = engColors.warn,
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = recommendation.warningIfMismatch,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = engColors.warn
                                    )
                                }
                            }
                            if (!recommendation.matchesCurrentSelection || recommendation.warningIfMismatch != null) {
                                Button(
                                    onClick = { viewModel.applyRecommendedHood() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("apply_suggested_hood_button")
                                ) {
                                    Text("Apply Suggested Hood & DW172 Overhang")
                                }
                            }
                        }
                    }

                    bundle.ventlessGuidance?.let { ventless ->
                        Spacer(Modifier.height(10.dp))
                        VentlessRecirculationGuidanceCard(guidance = ventless)
                    }

                    val scg = bundle.steamCaptureGuidance
                    if (scg.hasAnyWarewasherOrSteam) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.tertiary),
                            modifier = Modifier.testTag("steam_zero_spillage_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Air,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (scg.hasHighPressureSteam) {
                                            "High-Pressure Steam Warewasher Zero-Spillage Capture Guide"
                                        } else {
                                            "Steam / Warewasher Containment & Zero-Spillage Guide"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "Overhang ≥ ${scg.recommendedOverhangMm} mm • Face ≥ ${fmt2(scg.recommendedFaceVelocityMs)} m/s • Capture ≥ ${fmt2(scg.recommendedCaptureVelocityMs)} m/s • Peak Surge Coeff ${fmt2(scg.peakSteamSurgeMultiplier)}×",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                if (scg.engineeringAssumptions.isNotEmpty()) {
                                    Text(
                                        text = "Engineering Assumptions:",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    scg.engineeringAssumptions.forEach { item ->
                                        Text(
                                            text = "• $item",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (scg.zeroSpillageSuggestions.isNotEmpty()) {
                                    Text(
                                        text = "Zero-Spillage Design Suggestions:",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    scg.zeroSpillageSuggestions.forEach { tip ->
                                        Text(
                                            text = "• $tip",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        HoodDiagramCanvas(
                            input = effective,
                            result = result,
                            installationGeometry = bundle.installationGeometry,
                            spigotSizing = bundle.spigotSizing,
                            hoodRecommendation = bundle.hoodRecommendation,
                            supplyAirResult = bundle.supplyAirResult,
                            unitSystem = input.unitSystem,
                            modifier = Modifier.padding(4.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    HoodInstallationDetailsCard(bundle = bundle)
                }
            }

            // STEP 5: Calculation Standard & Extraction Flow Results (m3/h, CFM, m/s)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "5. Extraction Standard & Results",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = result.standard.editionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalculationStandard.entries.forEach { std ->
                            val selected = std == input.selectedStandard
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectStandard(std) },
                                label = {
                                    Text(
                                        text = std.shortName,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("standard_chip_${std.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            item {
                val royalHeroBrush = Brush.linearGradient(
                    colors = listOf(engColors.royalStart, engColors.royalEnd)
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, engColors.royalGold.copy(alpha = 0.6f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(royalHeroBrush)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${effective.hoodPositionNumber.ifBlank { "POS-01" }} • ${result.standard.fullTitle}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = result.governingBasis,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = engColors.royalGold
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            DuctVelocityStatusPill(status = result.ductVelocityStatus)
                        }

                        Column(modifier = Modifier.padding(16.dp)) {

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricReadoutTile(
                                label = "Airflow Rate",
                                value = fmt0(result.flowM3PerHour),
                                unit = "m³/h",
                                subLabel = "${fmt0(result.flowLitersPerSec)} L/s • ${fmt2(result.flowM3PerSec)} m³/s",
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_m3h")
                            )
                            MetricReadoutTile(
                                label = "Imperial Flow",
                                value = fmt0(result.flowCfm),
                                unit = "CFM",
                                subLabel = "Supply ${fmt0(input.makeUpAirRatio * 100)}%: ${fmt0(supply.mechanicalSupplyCfm)} CFM",
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_cfm")
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        val ductColor = when (result.ductVelocityStatus) {
                            DuctVelocityStatus.OPTIMAL -> engColors.pass
                            DuctVelocityStatus.LOW_GREASE_TRANSPORT,
                            DuctVelocityStatus.HIGH_VELOCITY -> engColors.warn
                            DuctVelocityStatus.FAIL_NFPA_MIN -> engColors.alert
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricReadoutTile(
                                label = "Hood Face Vel.",
                                value = fmt2(result.faceVelocityMs),
                                unit = "m/s",
                                subLabel = "Capture: ${fmt2(result.captureVelocityMs)} m/s",
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_face_ms")
                            )
                            MetricReadoutTile(
                                label = "Duct Velocity",
                                value = fmt2(result.ductVelocityMs),
                                unit = "m/s",
                                subLabel = "${fmt0(result.ductVelocityFpm)} fpm (NFPA ≥ 2.54)",
                                accentColor = ductColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_duct_ms")
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onExportPdfClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("quick_export_pdf_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Export PDF")
                            }
                            Button(
                                onClick = onSharePdfClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("quick_share_pdf_button"),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Share Report")
                            }
                        }
                        }
                    }
                }
            }

            // STEP 6: Supply Air Details (BOH vs Open Kitchen)
            item {
                EngineeringSectionCard(
                    title = "6. Kitchen Supply Air Details (${supply.kitchenLayout.shortLabel})",
                    icon = Icons.Outlined.WindPower
                ) {
                    Text(
                        text = "Make-Up Air Delivery Method",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SupplyAirDeliveryMethod.entries.forEach { method ->
                            FilterChip(
                                selected = input.supplyDeliveryMethod == method,
                                onClick = { viewModel.selectSupplyDeliveryMethod(method) },
                                label = { Text(method.shortLabel) },
                                modifier = Modifier.testTag("supply_method_${method.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Option: Supply Air Provided Through Hood
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (input.supplyThroughHood) {
                            engColors.royalGoldSoft.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (input.supplyThroughHood) engColors.royalGold else MaterialTheme.colorScheme.outlineVariant
                        )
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
                                        text = "Supply Air Provided Through Hood?",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Calculates optimum laminar hood-integrated MUA from hood size (${fmt2(effective.hoodLengthM)}m × ${fmt2(effective.hoodDepthM)}m)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = input.supplyThroughHood,
                                    onCheckedChange = { viewModel.setSupplyThroughHood(it) },
                                    modifier = Modifier.testTag("switch_supply_through_hood")
                                )
                            }

                            AnimatedVisibility(visible = supply.supplyThroughHood) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        MetricReadoutTile(
                                            label = "Optimum Hood Supply",
                                            value = fmt0(supply.hoodIntegratedSupplyM3h),
                                            unit = "m³/h",
                                            subLabel = "${fmt0(supply.hoodIntegratedSupplyCfm)} CFM • ${fmt0(supply.hoodIntegratedSupplyLs)} L/s",
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("metric_hood_supply_m3h")
                                        )
                                        MetricReadoutTile(
                                            label = "Room Diffuser Bal.",
                                            value = fmt0(supply.roomDiffuserRemainingSupplyM3h),
                                            unit = "m³/h",
                                            subLabel = "Laminar slot ${fmt2(supply.hoodIntegratedSlotVelocityMs)} m/s (${supply.hoodIntegratedSupplySharePct}%)",
                                            accentColor = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("metric_room_diffuser_balance")
                                        )
                                    }
                                    Text(
                                        text = supply.hoodSupplySizingNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    ParameterSlider(
                        label = "Mechanical Make-Up Air (MUA) Ratio",
                        value = input.makeUpAirRatio.toFloat(),
                        valueText = "${fmt0(input.makeUpAirRatio * 100)}%",
                        valueRange = 0.65f..1.0f,
                        onValueChange = { viewModel.updateMakeUpAirRatio(it.toDouble()) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricReadoutTile(
                            label = "Mechanical Supply",
                            value = fmt0(supply.mechanicalSupplyM3h),
                            unit = "m³/h",
                            subLabel = "${fmt0(supply.mechanicalSupplyCfm)} CFM • ${fmt0(supply.mechanicalSupplyLs)} L/s",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricReadoutTile(
                            label = "Transfer Air Bal.",
                            value = fmt0(supply.transferAirM3h),
                            unit = "m³/h",
                            subLabel = "${fmt0(supply.transferAirCfm)} CFM (${supply.targetNegativePressurePa})",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Supply Temp: ${supply.designTempC} • Max Diffuser Vel: ≤ ${fmt2(supply.maxTerminalDiffuserVelocityMs)} m/s",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            supply.supplyNotes.forEach { note ->
                                Text(
                                    text = "• $note",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    val verdictAccent = when (supply.untreatedInductionVerdict) {
                        UntreatedInductionVerdict.SUITABLE_WITH_CONTROLS -> engColors.pass
                        UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY -> engColors.warn
                        UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                        UntreatedInductionVerdict.NOT_PERMITTED_APPLIANCE -> engColors.alert
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = verdictAccent.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, verdictAccent.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("country_weather_supply_card")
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
                                        text = "${supply.countryShortCode} Weather Supply & Untreated Hood Induction",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${supply.climateZoneTitle} • ${supply.typicalWeatherRange}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = verdictAccent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, verdictAccent)
                                ) {
                                    Text(
                                        text = "${supply.untreatedInductionVerdict.shortLabel} (≤ ${supply.maxSafeUntreatedInductionPct}%)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = verdictAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Text(
                                text = supply.untreatedInductionVerdict.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = verdictAccent
                            )

                            Text(
                                text = supply.countrySupplyAirStrategy,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricReadoutTile(
                                    label = "Safe Induction Cap",
                                    value = fmt0(supply.recommendedSafeInductionM3h),
                                    unit = "m³/h",
                                    subLabel = "${fmt0(supply.recommendedSafeInductionCfm)} CFM (Max ${supply.maxSafeUntreatedInductionPct}%)",
                                    accentColor = verdictAccent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("metric_safe_induction_m3h")
                                )
                                MetricReadoutTile(
                                    label = "Chef-Zone Conditioned",
                                    value = fmt0(supply.recommendedConditionedChefZoneM3h),
                                    unit = "m³/h",
                                    subLabel = "${fmt0(supply.recommendedConditionedChefZoneCfm)} CFM (Behind Chefs)",
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("metric_chef_zone_mua_m3h")
                                )
                            }

                            Text(
                                text = "Induction Temp Window: ${supply.recommendedInductionTempRange}  •  Intake Filtration: ${supply.intakeFiltrationSpec}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (supply.exceedsSafeUntreatedInductionLimit) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = engColors.alert.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, engColors.alert),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("alert_exceeds_safe_induction")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.WarningAmber,
                                            contentDescription = "Untreated induction safety alert",
                                            tint = engColors.alert,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Hood-integrated supply (${fmt0(supply.hoodIntegratedSupplyM3h)} m³/h, ${supply.hoodIntegratedSupplySharePct}%) exceeds the safe ${supply.countryShortCode} weather/appliance untreated induction limit (${supply.maxSafeUntreatedInductionPct}%). Condition/temper intake air or route ≥ ${fmt0(supply.recommendedConditionedChefZoneM3h)} m³/h to chef-zone diffusers.",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = engColors.alert
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = verdictAccent.copy(alpha = 0.25f))
                            Text(
                                text = "Chef Safety & Thermal Comfort Rules",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            supply.chefComfortAndSafetyGuidance.forEach { item ->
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

            // STEP 7: Spigot Sizes, Main Duct Velocity, PCU Link & DCV Provision
            item {
                EngineeringSectionCard(
                    title = "7. Spigots, Main Duct Velocity & DCV",
                    icon = Icons.Outlined.Tune
                ) {
                    // Exhaust & Supply Spigots (Cross-checked with Hood Dimensions)
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = engColors.royalGoldSoft.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, engColors.royalGold)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Hood Spigot Sizes (Cross-Checked: ${fmt2(effective.hoodLengthM)}m × ${fmt2(effective.hoodDepthM)}m)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "EXHAUST (${spigots.exhaustSpigotCount} × Spigot @ ${fmt0(spigots.exhaustFlowPerSpigotM3h)} m³/h ea)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricReadoutTile(
                                    label = "Circular Exhaust",
                                    value = "Ø${spigots.exhaustCircularDiameterMm}",
                                    unit = "mm",
                                    subLabel = "${fmt2(spigots.exhaustCircularVelocityMs)} m/s (Opt: ${fmt1(spigots.optimumExhaustSpigotVelocityMs)})",
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("exhaust_spigot_circular_tile")
                                )
                                MetricReadoutTile(
                                    label = "Rect. Exhaust",
                                    value = "${spigots.exhaustRectWidthMm}×${spigots.exhaustRectHeightMm}",
                                    unit = "mm",
                                    subLabel = "${fmt2(spigots.exhaustRectVelocityMs)} m/s • Max Duct ≤ ${fmt1(spigots.maxMainExhaustDuctVelocityMs)} m/s",
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("exhaust_spigot_rect_tile")
                                )
                            }
                            Text(
                                text = spigots.exhaustCrossCheckNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (spigots.mainExhaustDuctExceedsMax) engColors.alert else MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            HorizontalDivider(color = engColors.royalGold.copy(alpha = 0.4f))

                            Text(
                                text = "SUPPLY — ${spigots.supplySpigotSourceLabel} (${spigots.supplySpigotCount} × Spigot @ ${fmt0(spigots.supplyDesignFlowForSpigotM3h / spigots.supplySpigotCount)} m³/h ea)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricReadoutTile(
                                    label = "Circular Supply",
                                    value = "Ø${spigots.supplyCircularDiameterMm}",
                                    unit = "mm",
                                    subLabel = "${fmt2(spigots.supplyCircularVelocityMs)} m/s (Opt: ${fmt1(spigots.optimumSupplySpigotVelocityMs)})",
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("supply_spigot_circular_tile")
                                )
                                MetricReadoutTile(
                                    label = "Rect. Supply",
                                    value = "${spigots.supplyRectWidthMm}×${spigots.supplyRectHeightMm}",
                                    unit = "mm",
                                    subLabel = "${fmt2(spigots.supplyRectVelocityMs)} m/s • Max Duct ≤ ${fmt1(spigots.maxMainSupplyDuctVelocityMs)} m/s",
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("supply_spigot_rect_tile")
                                )
                            }
                            Text(
                                text = spigots.supplyCrossCheckNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Main Exhaust Duct Sizing (Max Suggested ≤ ${fmt1(spigots.maxMainExhaustDuctVelocityMs)} m/s)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DuctShape.entries.forEach { shape ->
                            FilterChip(
                                selected = input.ductShape == shape,
                                onClick = { viewModel.selectDuctShape(shape) },
                                label = { Text(shape.label) },
                                modifier = Modifier.testTag("duct_shape_${shape.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (input.ductShape == DuctShape.RECTANGULAR) {
                        ParameterSlider(
                            label = "Main Duct Width",
                            value = input.ductWidthMm.toFloat(),
                            valueText = "${fmt0(input.ductWidthMm)} mm",
                            valueRange = 200f..1400f,
                            onValueChange = { viewModel.updateDuctWidthMm(it.toDouble()) }
                        )
                        ParameterSlider(
                            label = "Main Duct Height",
                            value = input.ductHeightMm.toFloat(),
                            valueText = "${fmt0(input.ductHeightMm)} mm",
                            valueRange = 200f..1000f,
                            onValueChange = { viewModel.updateDuctHeightMm(it.toDouble()) },
                            helperText = "Area: ${fmt3(result.ductAreaM2)} m² → Velocity: ${fmt2(result.ductVelocityMs)} m/s (Max suggested ≤ ${fmt1(spigots.maxMainExhaustDuctVelocityMs)} m/s)"
                        )
                    } else {
                        ParameterSlider(
                            label = "Circular Main Duct Diameter (Ø)",
                            value = input.ductDiameterMm.toFloat(),
                            valueText = "Ø ${fmt0(input.ductDiameterMm)} mm",
                            valueRange = 200f..1200f,
                            onValueChange = { viewModel.updateDuctDiameterMm(it.toDouble()) },
                            helperText = "Area: ${fmt3(result.ductAreaM2)} m² → Velocity: ${fmt2(result.ductVelocityMs)} m/s (Max suggested ≤ ${fmt1(spigots.maxMainExhaustDuctVelocityMs)} m/s)"
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Sensors,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "DCV (Demand Control Ventilation)",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (dcv.enabled) {
                                        "Idle: ${fmt0(dcv.idleFlowM3h)} m³/h (${dcv.turndownPercent}%) • ~${dcv.estimatedFanEnergySavingsPercent}% fan savings"
                                    } else {
                                        "Disabled (Constant 100% flow)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = input.dcvEnabled,
                            onCheckedChange = { viewModel.setDcvEnabled(it) }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "PCU Summary (${pcu.numberOfHoodsConnected} hood(s)): ${fmt0(pcu.totalExtractionFlowM3h)} m³/h • Hood ΔP ${pcu.hoodPressureDropPa} Pa • Fan ESP ${pcu.externalStaticPressurePa} Pa • Fan TSP ${pcu.totalStaticPressurePa} Pa",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = onOpenScopeTab,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_dcv_scope_button")
                    ) {
                        Text("Open PCU, Kitchen FAHU, Shared Building FAHU & BMS I/O")
                    }
                }
            }

            // STEP 7B: UL 1046 Grease Filter & Pressure Drop Estimation Tool
            item {
                Ul1046GreaseFilterCard(uiState = uiState, viewModel = viewModel)
            }

            // STEP 7C: Interactive Duct Sizing Calculator
            item {
                DuctSizingCalculatorCard(uiState = uiState, viewModel = viewModel)
            }

            // STEP 7D: Interactive Spigot Size Calculator
            item {
                SpigotSizeCalculatorCard(uiState = uiState, viewModel = viewModel)
            }

            // STEP 7E: Seismic Installation & Hood Hanging Point Load Calculator
            item {
                SeismicHangingLoadCalculatorCard(uiState = uiState, viewModel = viewModel)
            }

            // STEP 8: Formula Trace & Compliance Notes
            item {
                EngineeringSectionCard(
                    title = "8. Formula Trace & Compliance Notes",
                    icon = Icons.Outlined.Description,
                    trailing = {
                        IconButton(
                            onClick = { showFormulaDetails = !showFormulaDetails },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (showFormulaDetails) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = "Toggle formula breakdown"
                            )
                        }
                    }
                ) {
                    Text(
                        text = result.standard.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AnimatedVisibility(visible = showFormulaDetails) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    result.formulaBreakdown.forEach { step ->
                                        Text(
                                            text = step,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 11.sp,
                                                lineHeight = 16.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            result.complianceNotes.forEach { note ->
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(15.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // STEP 9: General Disclaimer, Creator Safety & Mandatory Report Notes
            item {
                EngineeringSectionCard(
                    title = "General Disclaimer & Creator Safety",
                    icon = Icons.Outlined.Gavel
                ) {
                    Text(
                        text = CREATOR_SAFETY_DISCLAIMER,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(8.dp))
                    GENERAL_REPORT_NOTES.forEach { note ->
                        Text(
                            text = "• $note",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    editingAppliance?.let { target ->
        EditApplianceDimensionsDialog(
            appliance = target,
            onDismiss = { editingAppliance = null },
            onSave = { lenMm, depMm, kw, fuel, coeff ->
                viewModel.updateApplianceDetails(
                    id = target.id,
                    lengthMm = lenMm,
                    depthMm = depMm,
                    powerKw = kw,
                    fuelType = fuel,
                    airflowCoefficient = coeff
                )
                editingAppliance = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditApplianceDimensionsDialog(
    appliance: KitchenAppliance,
    onDismiss: () -> Unit,
    onSave: (lengthMm: Double, depthMm: Double, powerKw: Double, fuel: FuelType, airflowCoefficient: Double) -> Unit
) {
    var lenText by remember { mutableStateOf(appliance.lengthMm.toInt().toString()) }
    var depText by remember { mutableStateOf(appliance.depthMm.toInt().toString()) }
    var kwText by remember { mutableStateOf(appliance.powerKw.toString()) }
    var coeffText by remember { mutableStateOf(fmt2(appliance.airflowCoefficient)) }
    var selectedFuel by remember { mutableStateOf(appliance.fuelType) }
    val activeM3sM2 = appliance.activeDw172CoeffM3sPerM2(selectedFuel)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit ${appliance.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${appliance.dw172StatusBadge} • ${appliance.specialEquipmentGroup}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (appliance.isSpecialNonDw172Equipment) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "DW/172 Fuel Coeffs: ${appliance.formattedFuelCoeffSummary()}${if (activeM3sM2 != null) " | Active: ${fmt2(activeM3sM2)} m³/s/m²" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Operational Fuel",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FuelType.entries.forEach { fuel ->
                        val fuelCoeff = appliance.activeDw172CoeffM3sPerM2(fuel)
                        val suffix = if (fuelCoeff != null) " (${fmt2(fuelCoeff)})" else ""
                        FilterChip(
                            selected = selectedFuel == fuel,
                            onClick = {
                                selectedFuel = fuel
                                coeffText = fmt2(appliance.recommendedMultiplierForFuel(fuel))
                            },
                            label = { Text("${fuel.shortLabel}$suffix") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lenText,
                        onValueChange = { lenText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Length (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = depText,
                        onValueChange = { depText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Depth (mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kwText,
                        onValueChange = { kwText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Power (kW)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = coeffText,
                        onValueChange = { coeffText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Coeff (1.0–2.0)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_equip_coeff")
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val l = lenText.toDoubleOrNull()?.coerceIn(200.0, 5000.0) ?: appliance.lengthMm
                    val d = depText.toDoubleOrNull()?.coerceIn(200.0, 3000.0) ?: appliance.depthMm
                    val k = kwText.toDoubleOrNull()?.coerceIn(0.5, 250.0) ?: appliance.powerKw
                    val c = (coeffText.toDoubleOrNull() ?: appliance.airflowCoefficient).coerceIn(1.0, 2.0)
                    onSave(l, d, k, selectedFuel, c)
                }
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
private fun fmt3(v: Double): String = String.format(Locale.US, "%.3f", v)
