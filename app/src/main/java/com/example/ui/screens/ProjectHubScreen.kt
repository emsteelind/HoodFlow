package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DirectionsBoat
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.CREATOR_BETA_LABEL
import com.example.domain.CREATOR_SAFETY_DISCLAIMER
import com.example.domain.CarbonFilterType
import com.example.domain.CountryJurisdiction
import com.example.domain.DimensionUnitSystem
import com.example.domain.DuctShape
import com.example.domain.EngineeringReferenceData
import com.example.domain.FacilitySector
import com.example.domain.GENERAL_REPORT_NOTES
import com.example.domain.HoodType
import com.example.domain.KitchenHoodCalculator
import com.example.domain.ReportDetailLevel
import com.example.domain.ReportSectionSelection
import com.example.ui.HoodCalculatorUiState
import com.example.ui.HoodCalculatorViewModel
import com.example.ui.components.EngineeringSectionCard
import com.example.ui.components.EquipmentThermalPlumeCfdCard
import com.example.ui.components.EquipmentTransparencyTable
import com.example.ui.components.HoodDiagramCanvas
import com.example.ui.components.HoodInstallationDetailsCard
import com.example.ui.components.SavedProjectsDialog
import com.example.ui.components.UserInterventionsBannerCard
import com.example.ui.components.VentlessRecirculationGuidanceCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEngineeringColors
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProjectHubScreen(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel,
    onExportPdfClick: () -> Unit,
    onSharePdfClick: () -> Unit,
    onPrintPdfClick: () -> Unit,
    onPrintWithLevel: (ReportDetailLevel) -> Unit,
    onExportPdfWithLevel: (ReportDetailLevel) -> Unit,
    onExportExcelClick: () -> Unit,
    onShareExcelClick: () -> Unit,
    onExportExcelWithLevel: (ReportDetailLevel) -> Unit,
    onReopenSetupWizard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val input = uiState.input
    val bundle = uiState.bundle
    val effective = bundle.effectiveInput
    val primary = bundle.primaryResult
    val supply = bundle.supplyAirResult
    val dcv = bundle.dcvResult
    val rec = bundle.hoodRecommendation
    val spigots = bundle.spigotSizing
    val pcu = bundle.pcuResult
    val multiKitchen = uiState.multiKitchenConfig
    val mkResult = bundle.multiKitchenResult
    val sel = uiState.reportSectionSelection

    val engColors = LocalEngineeringColors.current
    val royalBrush = Brush.linearGradient(colors = listOf(engColors.royalStart, engColors.royalEnd))

    val compliancePack = remember(input.facilitySector, input.selectedCountry) {
        EngineeringReferenceData.compliancePackFor(input.facilitySector, input.selectedCountry)
    }

    val totalHoodsCount = multiKitchen.kitchens.sumOf { it.hoods.size }
    var showSavedProjectsDialog by remember { mutableStateOf(false) }
    val facilityIcon = when (input.facilitySector) {
        FacilitySector.FLIGHT_CATERING -> Icons.Outlined.FlightTakeoff
        FacilitySector.MARINE_GALLEY -> Icons.Outlined.DirectionsBoat
        else -> Icons.Outlined.Restaurant
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("project_hub_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Royal Project Identity Banner
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, engColors.royalGold.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(royalBrush)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF8F5EE))
                                .border(1.2.dp, engColors.royalGold, RoundedCornerShape(12.dp))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.hoodflow_logo),
                                contentDescription = "HoodFlow Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = facilityIcon,
                                    contentDescription = compliancePack.facilityTypeTitle,
                                    tint = engColors.royalGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = compliancePack.facilityTypeTitle.uppercase(Locale.US),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.7.sp
                                    ),
                                    color = engColors.royalGold,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = input.projectName.ifBlank { "Untitled Commercial Kitchen Project" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "Client: ${input.clientName.ifBlank { "Not specified" }} • ${input.selectedCountry.countryName} (${input.selectedCountry.shortCode}) • ${multiKitchen.kitchens.size} Kitchen(s) / $totalHoodsCount Hood(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }

            // 1B. Phone Database File Manager (Save / Load / New / Discard)
            item {
                EngineeringSectionCard(
                    title = "Project File & Phone Database (${uiState.savedProjects.size} Saved)",
                    icon = Icons.Outlined.FolderOpen
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.saveCurrentProject() },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("project_hub_save_button")
                        ) {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save")
                        }
                        OutlinedButton(
                            onClick = { showSavedProjectsDialog = true },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("project_hub_load_button")
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Load")
                        }
                        OutlinedButton(
                            onClick = { viewModel.newBlankProject() },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("project_hub_new_button")
                        ) {
                            Icon(Icons.Outlined.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New")
                        }
                        OutlinedButton(
                            onClick = { viewModel.discardAndResetToDefaults() },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("project_hub_discard_button")
                        ) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Discard")
                        }
                    }
                }
            }

            // 1C. Highlighted User Interventions & General Notes Banner
            item {
                UserInterventionsBannerCard(interventions = uiState.userInterventions)
            }

            // 2. Client View & Report Customizer + Print / Export Controls
            item {
                EngineeringSectionCard(
                    title = "Customize View, Print & Export Options",
                    icon = Icons.Outlined.Tune,
                    trailing = {
                        TextButton(
                            onClick = {
                                viewModel.updateReportSectionSelection {
                                    ReportSectionSelection(
                                        includeProjectInfo = true,
                                        includeKitchenSchedule = true,
                                        includeEquipmentAndDiagram = true,
                                        includeFacilityCompliance = true,
                                        includeCrossComparison = true
                                    )
                                }
                            },
                            modifier = Modifier.testTag("project_select_all_sections")
                        ) {
                            Text("All", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                ) {
                    Text(
                        text = "Choose what sections you want to view below and include when printing or exporting:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = sel.includeProjectInfo,
                            onClick = { viewModel.updateReportSectionSelection { it.copy(includeProjectInfo = !it.includeProjectInfo) } },
                            label = { Text("Project & Stakeholders") },
                            modifier = Modifier.testTag("toggle_section_project")
                        )
                        FilterChip(
                            selected = sel.includeKitchenSchedule,
                            onClick = { viewModel.updateReportSectionSelection { it.copy(includeKitchenSchedule = !it.includeKitchenSchedule) } },
                            label = { Text("Kitchens, PCU & FAHU") },
                            modifier = Modifier.testTag("toggle_section_kitchens")
                        )
                        FilterChip(
                            selected = sel.includeEquipmentAndDiagram,
                            onClick = { viewModel.updateReportSectionSelection { it.copy(includeEquipmentAndDiagram = !it.includeEquipmentAndDiagram) } },
                            label = { Text("Equipment & Hood Graphic") },
                            modifier = Modifier.testTag("toggle_section_equipment")
                        )
                        FilterChip(
                            selected = sel.includeFacilityCompliance,
                            onClick = { viewModel.updateReportSectionSelection { it.copy(includeFacilityCompliance = !it.includeFacilityCompliance) } },
                            label = { Text("Codes, Rules & Do's/Don'ts") },
                            modifier = Modifier.testTag("toggle_section_compliance")
                        )
                        FilterChip(
                            selected = sel.includeCrossComparison,
                            onClick = { viewModel.updateReportSectionSelection { it.copy(includeCrossComparison = !it.includeCrossComparison) } },
                            label = { Text("5-Std & Country Matrix") },
                            modifier = Modifier.testTag("toggle_section_comparison")
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "Export / Print Format",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReportDetailLevel.entries.forEach { level ->
                            FilterChip(
                                selected = uiState.reportDetailLevel == level,
                                onClick = { viewModel.selectReportDetailLevel(level) },
                                label = { Text(level.label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("report_level_${level.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportPdfClick,
                            enabled = !uiState.isExportingPdf && !uiState.isExportingExcel,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_pdf_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            if (uiState.isExportingPdf) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("Save PDF (${uiState.reportDetailLevel.shortLabel})")
                        }
                        Button(
                            onClick = onSharePdfClick,
                            enabled = !uiState.isExportingPdf && !uiState.isExportingExcel,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_pdf_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share PDF")
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportExcelClick,
                            enabled = !uiState.isExportingExcel && !uiState.isExportingPdf,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_excel_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            if (uiState.isExportingExcel) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("Save Excel (.xlsx)")
                        }
                        Button(
                            onClick = onShareExcelClick,
                            enabled = !uiState.isExportingExcel && !uiState.isExportingPdf,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_excel_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Excel")
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onPrintWithLevel(ReportDetailLevel.DETAILED) },
                            enabled = !uiState.isExportingPdf && !uiState.isExportingExcel,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("project_print_detailed"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Print Detailed")
                        }
                        OutlinedButton(
                            onClick = { onPrintWithLevel(ReportDetailLevel.SUMMARY) },
                            enabled = !uiState.isExportingPdf && !uiState.isExportingExcel,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("project_print_summary"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Print Summary")
                        }
                    }
                }
            }

            // 3. Project Information, Stakeholders, Jurisdiction & Units (Selectable)
            if (sel.includeProjectInfo) {
                item {
                    EngineeringSectionCard(
                        title = "Project Details & Stakeholders",
                        icon = Icons.Outlined.Assignment,
                        trailing = {
                            OutlinedButton(
                                onClick = onReopenSetupWizard,
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("project_reopen_setup_button")
                            ) {
                                Icon(Icons.Outlined.EditNote, contentDescription = "Setup Wizard", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Setup", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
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
                                FacilitySector.COMMERCIAL_KITCHEN to "Commercial Kitchen",
                                FacilitySector.FLIGHT_CATERING to "Flight Catering",
                                FacilitySector.MARINE_GALLEY to "Marine Galley"
                            ).forEach { (sector, label) ->
                                FilterChip(
                                    selected = input.facilitySector == sector,
                                    onClick = { viewModel.selectFacilitySector(sector) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("project_sector_${sector.name.lowercase()}")
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = input.projectName,
                            onValueChange = { viewModel.updateProjectMetadata(projectName = it) },
                            label = { Text("Project Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("report_project_name")
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = input.clientName,
                                onValueChange = { viewModel.updateProjectMetadata(clientName = it) },
                                label = { Text("Client Name") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("report_client_name")
                            )
                            OutlinedTextField(
                                value = input.engineerName,
                                onValueChange = { viewModel.updateProjectMetadata(engineerName = it) },
                                label = { Text("Engineer Name") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("report_engineer_name")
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
                                    .testTag("report_consultant_name")
                            )
                            OutlinedTextField(
                                value = input.equipmentContractorName,
                                onValueChange = { viewModel.updateProjectMetadata(equipmentContractorName = it) },
                                label = { Text("Equipment Contractor") },
                                placeholder = { Text("Optional") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("report_contractor_name")
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = input.hoodPositionNumber,
                                onValueChange = { viewModel.updateHoodPositionNumber(it) },
                                label = { Text("Hood Position No.") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("report_hood_position")
                            )
                            OutlinedTextField(
                                value = input.hoodTag,
                                onValueChange = { viewModel.updateProjectMetadata(hoodTag = it) },
                                label = { Text("Hood Tag / Ref") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("report_hood_tag")
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = input.projectNotes,
                            onValueChange = { viewModel.updateProjectMetadata(projectNotes = it) },
                            label = { Text("Engineering / Site Notes (Optional)") },
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("report_notes")
                        )

                        Spacer(Modifier.height(12.dp))
                        var countryDropdownExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = countryDropdownExpanded,
                            onExpandedChange = { countryDropdownExpanded = !countryDropdownExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = "${input.selectedCountry.countryName} (${input.selectedCountry.shortCode})",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Jurisdiction / Country Regulatory Code") },
                                supportingText = { Text(input.selectedCountry.governingCodes) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryDropdownExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("report_country_selector")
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
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        onClick = {
                                            viewModel.selectCountry(country)
                                            countryDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Display & Workbook Unit System",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DimensionUnitSystem.entries.forEach { unit ->
                                FilterChip(
                                    selected = input.unitSystem == unit,
                                    onClick = { viewModel.setUnitSystem(unit) },
                                    label = { Text(unit.label) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("report_unit_${unit.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // 4. Kitchens, Hoods Schedule & Active Engineering Report Summary (Selectable)
            if (sel.includeKitchenSchedule) {
                item {
                    EngineeringSectionCard(
                        title = "Kitchens, Hoods, PCU & FAHU Summary",
                        icon = Icons.Outlined.Kitchen
                    ) {
                        multiKitchen.kitchens.forEachIndexed { kIdx, kitchen ->
                            val kSummary = mkResult?.allKitchenSummaries?.firstOrNull { it.kitchenId == kitchen.id }
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = if (kIdx < multiKitchen.kitchens.lastIndex) 8.dp else 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${kitchen.kitchenName} (${kitchen.floorLabel}) — ${kitchen.hoods.size} Hood(s)",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (kSummary != null) {
                                            Text(
                                                text = "Σ ${fmt0(kSummary.totalExtractFlowM3h)} m³/h",
                                                style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    kitchen.hoods.forEach { slot ->
                                        val hoodBundle = KitchenHoodCalculator.calculateAll(slot.input)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "• ${slot.input.hoodPositionNumber.ifBlank { "POS-01" }} (${slot.input.hoodTag.ifBlank { "KH-01" }}) • ${hoodBundle.effectiveInput.hoodType.shortLabel}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${fmt1(hoodBundle.effectiveInput.effectiveConnectedKw)} kW • ${fmt0(hoodBundle.primaryResult.flowM3PerHour)} m³/h",
                                                style = MonoMetricStyle.copy(fontSize = 11.5.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (kSummary != null) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                        Text(
                                            text = "Dedicated PCU: ${kSummary.dedicatedPcuResult.totalStaticPressurePa} Pa TSP • Dedicated FAHU: ${fmt0(kSummary.dedicatedFahuSupplyM3h)} m³/h (${fmt1(kSummary.fahuCoolingTons)} TR)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "ACTIVE HOOD ENGINEERING METRICS",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                HubKeyValue("Primary Standard", "${primary.standard.fullTitle} (${primary.standard.editionLabel})")
                                HubKeyValue("Country Design Flow", "${fmt0(bundle.activeCountryResult.flowM3PerHour)} m³/h (${fmt0(bundle.activeCountryResult.flowCfm)} CFM)")
                                HubKeyValue("Required Hood Exhaust", "${fmt0(primary.flowM3PerHour)} m³/h | ${fmt0(primary.flowLitersPerSec)} L/s | ${fmt0(primary.flowCfm)} CFM | ${fmt2(primary.ductVelocityMs)} m/s")
                                HubKeyValue("Optimum Duct & Spigot Vel.", "Main Duct Opt ${fmt1(primary.optimumDuctVelocityMs)} m/s • Hood Spigot Opt ${fmt1(spigots.optimumExhaustSpigotVelocityMs)} m/s (${fmt1(spigots.codeMinSpigotVelocityMs)}–${fmt1(spigots.codeMaxSpigotVelocityMs)})")
                                HubKeyValue("Face / Capture Velocity", "${fmt2(primary.faceVelocityMs)} / ${fmt2(primary.captureVelocityMs)} m/s")
                                HubKeyValue(
                                    "Treatment & Hood ΔP",
                                    when (effective.hoodType) {
                                        HoodType.CONDENSATE_HOOD -> "Type II Condensate (${bundle.hoodPressureDropPa} Pa)"
                                        HoodType.TYPE_II_HEAT_EXHAUST -> "Type II Heat/Steam Exhaust (${bundle.hoodPressureDropPa} Pa)"
                                        HoodType.VENTLESS_RECIRCULATING -> "Ventless 4-Stage Filter + UL 300 (${bundle.hoodPressureDropPa} Pa)"
                                        else -> "${effective.treatmentOption.label} (${bundle.hoodPressureDropPa} Pa)"
                                    }
                                )
                                HubKeyValue("Supply Air (${supply.mechanicalSupplyPct}%)", "${fmt0(supply.mechanicalSupplyM3h)} m³/h | ${fmt0(supply.mechanicalSupplyLs)} L/s | ${fmt0(supply.mechanicalSupplyCfm)} CFM via ${supply.deliveryMethod.shortLabel}")
                                if (supply.supplyThroughHood) {
                                    HubKeyValue("Supply Through Hood", "${fmt0(supply.hoodIntegratedSupplyM3h)} m³/h (${fmt0(supply.hoodIntegratedSupplyLs)} L/s / ${fmt0(supply.hoodIntegratedSupplyCfm)} CFM @ ${fmt2(supply.hoodIntegratedSlotVelocityMs)} m/s) • Room Diff. ${fmt0(supply.roomDiffuserRemainingSupplyM3h)} m³/h")
                                }
                                HubKeyValue(
                                    if (supply.kitchenLayout == com.example.domain.KitchenLayoutType.BACK_OF_HOUSE) "BOH Negative Pressure" else "Open Kitchen Work / Transfer",
                                    if (supply.kitchenLayout == com.example.domain.KitchenLayoutType.BACK_OF_HOUSE) {
                                        "Target 15% Negative Pressure (Active ${supply.negativePressurePct}% = ${fmt0(supply.transferAirM3h)} m³/h / ${fmt0(supply.transferAirLs)} L/s • ${supply.targetNegativePressurePa})"
                                    } else {
                                        "Work Area Opt ${supply.recommendedWorkAreaSupplyPct}% (${fmt0(supply.recommendedWorkAreaSupplyM3h)} m³/h) + Fine Dining Transfer ${supply.recommendedDiningTransferAirPct}% (${fmt0(supply.recommendedDiningTransferAirM3h)} m³/h)"
                                    }
                                )
                                HubKeyValue("Safe Untreated Induction", "Max ${supply.maxSafeUntreatedInductionPct}% (${fmt0(supply.recommendedSafeInductionM3h)} m³/h) @ ${supply.recommendedInductionTempRange}")
                                HubKeyValue("DCV Provision", if (dcv.enabled) "${dcv.technology.shortLabel} • Idle ${fmt0(dcv.idleFlowM3h)} m³/h (~${dcv.estimatedFanEnergySavingsPercent}% savings)" else "Constant Volume (DCV Disabled)")
                                HubKeyValue("Exhaust Spigots", "${spigots.exhaustSpigotCount}× Ø${spigots.exhaustCircularDiameterMm} mm (${fmt2(spigots.exhaustCircularVelocityMs)} m/s) or ${spigots.exhaustRectWidthMm}×${spigots.exhaustRectHeightMm} mm")
                                HubKeyValue("Supply Spigots", "${spigots.supplySpigotCount}× Ø${spigots.supplyCircularDiameterMm} mm (${fmt2(spigots.supplyCircularVelocityMs)} m/s) or ${spigots.supplyRectWidthMm}×${spigots.supplyRectHeightMm} mm")
                                HubKeyValue(
                                    "PCU (${pcu.numberOfHoodsConnected} Hoods)",
                                    "${fmt0(pcu.totalExtractionFlowM3h)} m³/h • ESP ${pcu.externalStaticPressurePa} / TSP ${pcu.totalStaticPressurePa} Pa • ${pcu.cabinetLengthMm}×${pcu.cabinetWidthMm}×${pcu.cabinetHeightMm} mm"
                                )
                                bundle.greaseFilterResult?.let { gf ->
                                    HubKeyValue("UL 1046 Grease Filter", "${gf.filterType.shortLabel} • ${gf.activeModuleCount}× ${gf.moduleDimensionsLabel} • Oper ${gf.operatingPressureDropPa} Pa")
                                }
                                bundle.ductSizerResult?.let { ds ->
                                    HubKeyValue("Duct Sizer (${fmt1(ds.targetVelocityMs)} m/s)", "Ø${ds.recommendedCircularDiameterMm} mm or ${ds.recommendedRectWidthMm}×${ds.recommendedRectHeightMm} mm (${fmt2(ds.frictionLossPaPerM)} Pa/m)")
                                }
                                bundle.pressureDropResult?.let { pd ->
                                    HubKeyValue("Pressure Drop Calc", "Ext Duct ${pd.totalExternalDuctAndFittingsPa} Pa • ESP ${pd.calculatedFanEspPa} Pa (${fmt2(pd.calculatedFanEspInWg)} in.wg) • TSP ${pd.calculatedFanTspPa} Pa")
                                }
                                bundle.seismicHangingResult?.let { sh ->
                                    HubKeyValue("Seismic & Hanging Load", "${fmt0(sh.totalSuspendedWeightKg)} kg • ${sh.hangerGridLabel} • ${fmt1(sh.staticLoadPerPointKg)} kg/pt (SF ${fmt1(sh.rodSafetyFactor)}:1)")
                                }
                            }
                        }
                    }
                }
            }

            // 5. Entered Equipment Schedule Table + Hood Dimensions & RCP Graphic (Selectable)
            if (sel.includeEquipmentAndDiagram) {
                item {
                    EngineeringSectionCard(
                        title = "Equipment Schedule, Dimensions & Power Table",
                        icon = Icons.Outlined.Kitchen
                    ) {
                        EquipmentTransparencyTable(bundle = bundle)
                    }
                }
                item {
                    EngineeringSectionCard(
                        title = "Hood Dimensions, Installation & RCP Schematic",
                        icon = Icons.Outlined.Straighten
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            HoodDiagramCanvas(
                                input = effective,
                                result = primary,
                                installationGeometry = bundle.installationGeometry,
                                spigotSizing = spigots,
                                hoodRecommendation = rec,
                                supplyAirResult = supply,
                                unitSystem = input.unitSystem,
                                modifier = Modifier.padding(4.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        HoodInstallationDetailsCard(bundle = bundle)
                        bundle.ventlessGuidance?.let { ventless ->
                            Spacer(Modifier.height(10.dp))
                            VentlessRecirculationGuidanceCard(guidance = ventless)
                        }
                    }
                }
                bundle.thermalPlumeCfd?.let { cfd ->
                    item {
                        EquipmentThermalPlumeCfdCard(
                            cfd = cfd,
                            hoodLengthM = effective.hoodLengthM,
                            hoodOverhangM = effective.overhangM,
                            clearanceHeightM = effective.clearanceHeightM
                        )
                    }
                }
            }

            // 6. Applicable Facility Codes, Rules, Do's & Don'ts + Disclaimer (Selectable)
            if (sel.includeFacilityCompliance) {
                item {
                    EngineeringSectionCard(
                        title = "Applicable Codes, Rules, Do's & Don'ts (${compliancePack.facilityTypeTitle})",
                        icon = Icons.Outlined.Gavel
                    ) {
                        Text(
                            text = "Applicable Facilities: ${compliancePack.applicableSpacesSubtitle}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        compliancePack.governingCodesList.forEach { reg ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "${reg.codeTitle} (${reg.region})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${reg.authority} • ${reg.scopeAndRequirements.firstOrNull() ?: ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Facility & Hood Engineering Rules",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        compliancePack.hoodDesignRules.forEachIndexed { idx, rule ->
                            Text(
                                text = "${idx + 1}. $rule",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(vertical = 3.dp)
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = engColors.passContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, engColors.pass.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "DO'S — Mandatory & Recommended Practices",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = engColors.pass
                                )
                                compliancePack.dos.forEach { item ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = engColors.pass,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = item,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = engColors.alertContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, engColors.alert.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "DON'TS — Prohibited Hazards & Code Violations",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = engColors.alert
                                )
                                compliancePack.donts.forEach { item ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = null,
                                            tint = engColors.alert,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = item,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "General Disclaimer & Mandatory Notes ($CREATOR_BETA_LABEL)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = CREATOR_SAFETY_DISCLAIMER,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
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

            // 7. Standards & Country Cross-Comparison Matrix (Selectable)
            if (sel.includeCrossComparison) {
                item {
                    EngineeringSectionCard(
                        title = "5-Standard & ${bundle.allCountryResults.size}-Country Comparison Matrix",
                        icon = Icons.Outlined.CompareArrows
                    ) {
                        Text(
                            text = "5 International Standards Comparison",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        bundle.allStandardResults.forEach { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = row.standard.shortName,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${fmt0(row.flowM3PerHour)} m³/h  |  ${fmt0(row.flowCfm)} CFM  |  ${fmt2(row.ductVelocityMs)} m/s",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${bundle.allCountryResults.size}-Country Code Cross-Comparison",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        bundle.allCountryResults.forEach { cr ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${cr.jurisdiction.shortCode} • ${cr.jurisdiction.countryName}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (cr.jurisdiction == input.selectedCountry) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (cr.jurisdiction == input.selectedCountry) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1.1f)
                                )
                                Text(
                                    text = "${fmt0(cr.flowM3PerHour)} m³/h | ${fmt0(cr.flowCfm)} CFM | ${fmt2(cr.ductVelocityMs)} m/s",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.5.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showSavedProjectsDialog) {
        SavedProjectsDialog(
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { showSavedProjectsDialog = false }
        )
    }
}

@Composable
private fun HubKeyValue(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = value,
            style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1.3f)
        )
    }
}

private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
