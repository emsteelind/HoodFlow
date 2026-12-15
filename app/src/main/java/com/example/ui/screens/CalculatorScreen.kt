package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AppExperienceMode
import com.example.domain.CREATOR_SAFETY_DISCLAIMER
import com.example.domain.CountryJurisdiction
import com.example.domain.DimensionUnitSystem
import com.example.domain.DuctShape
import com.example.domain.FacilitySector
import com.example.domain.GENERAL_REPORT_NOTES
import com.example.domain.HoodOpenSidesMethod
import com.example.domain.HoodTreatmentOption
import com.example.domain.HoodType
import com.example.domain.KitchenHoodCalculator
import com.example.domain.KitchenLayoutType
import com.example.domain.WorkspaceViewMode
import com.example.ui.HoodCalculatorUiState
import com.example.ui.HoodCalculatorViewModel
import com.example.ui.components.DuctSizingCalculatorCard
import com.example.ui.components.EngineeringSectionCard
import com.example.ui.components.GpsJurisdictionBanner
import com.example.ui.components.MetricReadoutTile
import com.example.ui.components.MultiKitchenHoodSelectorCard
import com.example.ui.components.ParameterSlider
import com.example.ui.components.PressureDropCalculatorCard
import com.example.ui.components.SavedProjectsDialog
import com.example.ui.components.SeismicHangingLoadCalculatorCard
import com.example.ui.components.SpigotSizeCalculatorCard
import com.example.ui.components.Ul1046GreaseFilterCard
import com.example.ui.components.UserInterventionsBannerCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEngineeringColors
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale
import kotlinx.coroutines.launch

private val CALCULATOR_PAGE_TITLES = listOf(
    "1. Project & Hood",
    "2. Equipment & CFD",
    "3. Flow & Supply",
    "4. Ducts & Tools",
    "5. Notes & Sign-Off"
)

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
    val coroutineScope = rememberCoroutineScope()
    var showFileDialog by remember { mutableStateOf(false) }

    if (uiState.workspaceViewMode == WorkspaceViewMode.PAGED_SLIDING) {
        val pagerState = rememberPagerState(pageCount = { CALCULATOR_PAGE_TITLES.size })
        val isLastPage = pagerState.currentPage >= CALCULATOR_PAGE_TITLES.lastIndex
        val isFirstPage = pagerState.currentPage == 0

        BackHandler(enabled = !isFirstPage) {
            coroutineScope.launch {
                pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
            }
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .testTag("calculator_paged_container"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 880.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        RenderCalculatorPage(
                            pageIndex = pageIndex,
                            uiState = uiState,
                            viewModel = viewModel,
                            onExportPdfClick = onExportPdfClick,
                            onSharePdfClick = onSharePdfClick,
                            onOpenScopeTab = onOpenScopeTab,
                            onRequestGpsCountry = onRequestGpsCountry,
                            onOpenFileManager = { showFileDialog = true }
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }

            // Sleek Next / Back Pager Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 880.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (!isFirstPage) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            }
                        },
                        enabled = !isFirstPage,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pager_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Previous page", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Back")
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = CALCULATOR_PAGE_TITLES[pagerState.currentPage],
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            CALCULATOR_PAGE_TITLES.indices.forEach { idx ->
                                val active = idx == pagerState.currentPage
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(if (active) 20.dp else 8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant
                                        )
                                        .clickable {
                                            coroutineScope.launch { pagerState.animateScrollToPage(idx) }
                                        }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                val target = if (isLastPage) 0 else pagerState.currentPage + 1
                                pagerState.animateScrollToPage(target)
                            }
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pager_next_button")
                    ) {
                        Text(if (isLastPage) "Start" else "Next")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Next page", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    } else {
        val listState = rememberLazyListState()
        val engColors = LocalEngineeringColors.current
        val currentIdx by remember { derivedStateOf { listState.firstVisibleItemIndex } }
        val isAtBottomSection by remember { derivedStateOf { currentIdx >= 4 } }

        Box(
            modifier = modifier
                .fillMaxSize()
                .testTag("calculator_scroll_container"),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(CALCULATOR_PAGE_TITLES.size) { pageIndex ->
                    RenderCalculatorPage(
                        pageIndex = pageIndex,
                        uiState = uiState,
                        viewModel = viewModel,
                        onExportPdfClick = onExportPdfClick,
                        onSharePdfClick = onSharePdfClick,
                        onOpenScopeTab = onOpenScopeTab,
                        onRequestGpsCountry = onRequestGpsCountry,
                        onOpenFileManager = { showFileDialog = true }
                    )
                }
                item { Spacer(Modifier.height(78.dp)) }
            }

            // Elegant non-obstructive floating step-jump FAB in Scroll Down mode
            FloatingActionButton(
                onClick = {
                    coroutineScope.launch {
                        val nextIndex = if (isAtBottomSection) 0 else (currentIdx + 1).coerceAtMost(4)
                        listState.animateScrollToItem(nextIndex)
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = engColors.royalGold,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 14.dp)
                    .testTag("floating_scroll_jump_button")
            ) {
                Icon(
                    imageVector = if (isAtBottomSection) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = if (isAtBottomSection) "Return to top section" else "Jump to next section"
                )
            }
        }
    }

    if (showFileDialog) {
        SavedProjectsDialog(
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { showFileDialog = false }
        )
    }
}

@Composable
private fun RenderCalculatorPage(
    pageIndex: Int,
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel,
    onExportPdfClick: () -> Unit,
    onSharePdfClick: () -> Unit,
    onOpenScopeTab: () -> Unit,
    onRequestGpsCountry: () -> Unit,
    onOpenFileManager: () -> Unit
) {
    when (pageIndex) {
        0 -> CalculatorPageProjectAndHood(uiState, viewModel, onRequestGpsCountry)
        1 -> CalculatorPageEquipmentAndCfd(uiState, viewModel)
        2 -> CalculatorPageResultsAndSupply(uiState, viewModel, onExportPdfClick, onSharePdfClick)
        3 -> CalculatorPageDuctAndTools(uiState, viewModel, onOpenScopeTab, onOpenFileManager)
        else -> CalculatorPageNotesAndDisclaimer(uiState)
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun CalculatorPageProjectAndHood(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel,
    onRequestGpsCountry: () -> Unit
) {
    val input = uiState.input
    val bundle = uiState.bundle
    val effective = bundle.effectiveInput
    val engColors = LocalEngineeringColors.current
    val isCondensateHood = input.hoodType == HoodType.CONDENSATE_HOOD
    val isTypeIIHeatExhaust = input.hoodType == HoodType.TYPE_II_HEAT_EXHAUST
    val isTypeIIHood = isCondensateHood || isTypeIIHeatExhaust
    val isVentless = input.hoodType == HoodType.VENTLESS_RECIRCULATING
    val hasCookingEquipment = KitchenHoodCalculator.hasCookingEquipment(input)
    val solidFuelActive = KitchenHoodCalculator.isSolidFuelActive(input)

    var ceilingHeightText by remember(input.ventilatedCeilingHeightM) {
        mutableStateOf(fmt2(input.ventilatedCeilingHeightM))
    }
    var countryDropdownExpanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (uiState.userInterventions.isNotEmpty()) {
            UserInterventionsBannerCard(interventions = uiState.userInterventions)
        }

        // STEP 1: Project Details & Jurisdiction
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
                        text = uiState.experienceMode.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        ) {
            if (uiState.experienceMode == AppExperienceMode.CONSULTANT) {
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
                        FacilitySector.COMMERCIAL_KITCHEN to "Commercial Kitchen",
                        FacilitySector.FLIGHT_CATERING to "Flight Catering",
                        FacilitySector.MARINE_GALLEY to "Marine Galley"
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
            }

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

            if (uiState.experienceMode == AppExperienceMode.CONSULTANT) {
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
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Kitchen Layout Type (Supply Air & Pressure Balance)",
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
                        text = "Country Design Extract: ${fmt0(activeCountry.flowM3PerHour)} m³/h • ${fmt0(activeCountry.flowCfm)} CFM • ${fmt0(activeCountry.flowLitersPerSec)} L/s | Duct: ${fmt2(activeCountry.ductVelocityMs)} m/s",
                        style = MonoMetricStyle.copy(fontSize = 11.5.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Display Units",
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

        // STEP 1B: Multi-Kitchen Selector (Consultant Edition)
        if (uiState.experienceMode == AppExperienceMode.CONSULTANT) {
            MultiKitchenHoodSelectorCard(uiState = uiState, viewModel = viewModel)
        }

        // STEP 2: Hood Position Number & Configuration
        EngineeringSectionCard(
            title = "2. Hood Position & Type",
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
                text = "Hood / Canopy Mounting Type",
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
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hood Installation Open-Sides Method",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = engColors.royalGoldSoft,
                    border = BorderStroke(1.dp, engColors.royalGold)
                ) {
                    Text(
                        text = "${bundle.installationGeometry.openSidesCount} open · ${String.format("%.2f", bundle.installationGeometry.openSidesFactor)}×",
                        style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HoodOpenSidesMethod.entries.forEach { method ->
                    FilterChip(
                        selected = input.openSidesMethod == method,
                        onClick = { viewModel.selectOpenSidesMethod(method) },
                        label = { Text(method.shortLabel) },
                        modifier = Modifier.testTag("open_sides_${method.name.lowercase()}")
                    )
                }
            }
            Text(
                text = bundle.installationGeometry.openSidesSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (hasCookingEquipment) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Note: Condensate Hood is locked while cooking equipment is selected.",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = engColors.warn
                )
            }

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
                                label = { Text("Ceiling Height (m, 2.10–4.00)") },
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

            // Treatment / Filtration — streamlined for Ventless Recirculating vs Type II vs Ducted Type I
            when {
                isVentless -> {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = engColors.warnContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, engColors.warn),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Ventless Self-Contained Package",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Hood ΔP: ${bundle.hoodPressureDropPa} Pa",
                                    style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "4-Stage Integral Filtration (Baffle → MERV/F8 → True HEPA H13 → Activated Carbon) + Factory-Inbuilt UL 300 Ansul Suppression. External exhaust treatment options do not apply.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                !isTypeIIHood -> {
                    val allowedTreatments = KitchenHoodCalculator.allowedTreatmentOptions(input)
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hood / Ceiling Treatment Option",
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
                        text = if (solidFuelActive) {
                            "Charcoal / Wood / Solid Fuel active (${bundle.hoodPressureDropPa} Pa): Water Mist is exclusively required."
                        } else {
                            "${input.treatmentOption.label} (${bundle.hoodPressureDropPa} Pa): ${input.treatmentOption.description}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (solidFuelActive) engColors.warn else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = if (isTypeIIHeatExhaust) {
                                "Type II Heat Removal / Exhaust-Only Hood active — removes sensible heat, light fumes, and steam without heavy grease filters."
                            } else {
                                "Type II Dishwasher Condensate Hood active — baffle-free sloped condensate gutter (grease treatments disabled)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorPageDuctAndTools(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel,
    onOpenScopeTab: () -> Unit,
    onOpenFileManager: () -> Unit
) {
    val input = uiState.input
    val bundle = uiState.bundle
    val effective = bundle.effectiveInput
    val result = bundle.primaryResult
    val dcv = bundle.dcvResult
    val spigots = bundle.spigotSizing
    val pcu = bundle.pcuResult
    val engColors = LocalEngineeringColors.current
    val isVentless = effective.hoodType == HoodType.VENTLESS_RECIRCULATING

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (uiState.experienceMode == AppExperienceMode.USER) {
            EngineeringSectionCard(
                title = "4. Kitchen Extract Workspace — Save, Load & PCU",
                icon = Icons.Outlined.Tune
            ) {
                Text(
                    text = "Save your Kitchen Extraction calculation on this phone, load an earlier project, discard changes, or inspect the PCU & BMS requirements.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.saveCurrentProject() },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("user_mode_save_button")
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save")
                    }
                    OutlinedButton(
                        onClick = onOpenFileManager,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("user_mode_load_button")
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Load (${uiState.savedProjects.size})")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.newBlankProject() },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("user_mode_new_button")
                    ) {
                        Icon(Icons.Outlined.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New")
                    }
                    OutlinedButton(
                        onClick = { viewModel.discardAndResetToDefaults() },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("user_mode_discard_button")
                    ) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Discard")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onOpenScopeTab,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("user_mode_open_pcu_button")
                ) {
                    Text("Open PCU & Kitchen Extract Control Tab")
                }
            }
            return
        }

        // STEP 7: Spigots, Main Duct Velocity & DCV
        EngineeringSectionCard(
            title = "7. Spigots, Main Duct Velocity & DCV",
            icon = Icons.Outlined.Tune
        ) {
            if (isVentless) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = engColors.warnContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, engColors.warn),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Self-Contained Ventless Hood — No Exterior Exhaust Ductwork Required",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Internal blower recirculates ${fmt0(result.flowM3PerHour)} m³/h (${fmt0(result.flowLitersPerSec)} L/s) back into the space through multi-stage HEPA/Carbon filtration. Ensure room AC & general make-up ventilation reject sensible cooking heat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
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
                                modifier = Modifier.weight(1f).testTag("exhaust_spigot_circular_tile")
                            )
                            MetricReadoutTile(
                                label = "Rect. Exhaust",
                                value = "${spigots.exhaustRectWidthMm}×${spigots.exhaustRectHeightMm}",
                                unit = "mm",
                                subLabel = "${fmt2(spigots.exhaustRectVelocityMs)} m/s • Max Duct ≤ ${fmt1(spigots.maxMainExhaustDuctVelocityMs)} m/s",
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f).testTag("exhaust_spigot_rect_tile")
                            )
                        }
                        Text(
                            text = spigots.spigotVelocityComplianceNote,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (spigots.mainExhaustDuctExceedsMax) engColors.alert else engColors.pass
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
                                modifier = Modifier.weight(1f).testTag("supply_spigot_circular_tile")
                            )
                            MetricReadoutTile(
                                label = "Rect. Supply",
                                value = "${spigots.supplyRectWidthMm}×${spigots.supplyRectHeightMm}",
                                unit = "mm",
                                subLabel = "${fmt2(spigots.supplyRectVelocityMs)} m/s • Max Duct ≤ ${fmt1(spigots.maxMainSupplyDuctVelocityMs)} m/s",
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f).testTag("supply_spigot_rect_tile")
                            )
                        }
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
                        helperText = "Area: ${fmt3(result.ductAreaM2)} m² → Velocity: ${fmt2(result.ductVelocityMs)} m/s"
                    )
                } else {
                    ParameterSlider(
                        label = "Circular Main Duct Diameter (Ø)",
                        value = input.ductDiameterMm.toFloat(),
                        valueText = "Ø ${fmt0(input.ductDiameterMm)} mm",
                        valueRange = 200f..1200f,
                        onValueChange = { viewModel.updateDuctDiameterMm(it.toDouble()) },
                        helperText = "Area: ${fmt3(result.ductAreaM2)} m² → Velocity: ${fmt2(result.ductVelocityMs)} m/s"
                    )
                }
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
                        Text(text = "DCV (Demand Control Ventilation)", style = MaterialTheme.typography.titleSmall)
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

        if (!isVentless) {
            Ul1046GreaseFilterCard(uiState = uiState, viewModel = viewModel)
            DuctSizingCalculatorCard(uiState = uiState, viewModel = viewModel)
            SpigotSizeCalculatorCard(uiState = uiState, viewModel = viewModel)
            PressureDropCalculatorCard(uiState = uiState, viewModel = viewModel)
        }
        SeismicHangingLoadCalculatorCard(uiState = uiState, viewModel = viewModel)
    }
}

@Composable
private fun CalculatorPageNotesAndDisclaimer(
    uiState: HoodCalculatorUiState
) {
    val result = uiState.bundle.primaryResult
    var showFormulaDetails by remember { mutableStateOf(true) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        UserInterventionsBannerCard(interventions = uiState.userInterventions)

        if (uiState.experienceMode == AppExperienceMode.CONSULTANT) {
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
                                    modifier = Modifier.padding(top = 2.dp).size(15.dp)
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
}

private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
private fun fmt3(v: Double): String = String.format(Locale.US, "%.3f", v)
