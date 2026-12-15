package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsBoat
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AppExperienceMode
import com.example.domain.CountryJurisdiction
import com.example.domain.FacilitySector
import com.example.ui.HoodCalculatorUiState
import com.example.ui.HoodCalculatorViewModel
import com.example.ui.components.GpsJurisdictionBanner
import com.example.ui.components.SavedProjectsDialog
import com.example.ui.theme.LocalEngineeringColors
import com.example.ui.theme.MonoMetricStyle

private enum class OnboardingStage {
    FACILITY_TYPE,
    PROJECT_INFO
}

private data class FacilityChoiceSpec(
    val sector: FacilitySector,
    val title: String,
    val subtitle: String,
    val governingStandardsTag: String,
    val icon: ImageVector
)

private val onboardingFacilityChoices = listOf(
    FacilityChoiceSpec(
        sector = FacilitySector.COMMERCIAL_KITCHEN,
        title = "Commercial Kitchen",
        subtitle = "For Hotels, Restaurants, Hospitals, QSR, Food Courts & Cloud / Dark Kitchens etc.",
        governingStandardsTag = "DW/172 • ASHRAE 154 • IMC • NFPA 96 • EN 16282",
        icon = Icons.Outlined.Restaurant
    ),
    FacilityChoiceSpec(
        sector = FacilitySector.FLIGHT_CATERING,
        title = "Flight Catering / Bulk Catering Center",
        subtitle = "Airline Flight Kitchens (e.g. EKFC), High-Bay Ventilated Ceilings, Trolley & Cart Washers",
        governingStandardsTag = "ISO 22000 HACCP • EN 16282-3 • NFPA 96 • ASHRAE",
        icon = Icons.Outlined.FlightTakeoff
    ),
    FacilityChoiceSpec(
        sector = FacilitySector.MARINE_GALLEY,
        title = "Marine Galley Kitchens",
        subtitle = "Specialized for Superyachts, Cruise Vessels, Ferries & Offshore Oil Rigs",
        governingStandardsTag = "SOLAS II-2 A-60 • USCG • USPHS VSP • EN ISO 15371",
        icon = Icons.Outlined.DirectionsBoat
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartupSetupFlow(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel,
    onRequestGpsCountry: () -> Unit,
    onSetupComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val engColors = LocalEngineeringColors.current
    val royalBrush = Brush.linearGradient(colors = listOf(engColors.royalStart, engColors.royalEnd))

    var stageName by rememberSaveable { mutableStateOf(OnboardingStage.FACILITY_TYPE.name) }
    val currentStage = OnboardingStage.valueOf(stageName)

    var selectedSectorName by rememberSaveable {
        mutableStateOf(
            if (uiState.input.facilitySector == FacilitySector.ALL_FACILITIES) {
                FacilitySector.COMMERCIAL_KITCHEN.name
            } else {
                uiState.input.facilitySector.name
            }
        )
    }
    val selectedSector = FacilitySector.valueOf(selectedSectorName)

    var draftProjectName by rememberSaveable { mutableStateOf("") }
    var draftClientName by rememberSaveable { mutableStateOf("") }
    var draftConsultantName by rememberSaveable { mutableStateOf("") }
    var draftContractorName by rememberSaveable { mutableStateOf("") }
    var draftKitchenCount by rememberSaveable { mutableIntStateOf(uiState.multiKitchenConfig.kitchens.size.coerceIn(1, 12)) }
    var draftHoodsPerKitchen by rememberSaveable {
        mutableIntStateOf(uiState.multiKitchenConfig.kitchens.firstOrNull()?.hoods?.size?.coerceIn(1, 12) ?: 1)
    }
    var draftInitialHoodPos by rememberSaveable { mutableStateOf(uiState.input.hoodPositionNumber.ifBlank { "POS-01" }) }
    var showValidationErrors by rememberSaveable { mutableStateOf(false) }
    var countryDropdownExpanded by remember { mutableStateOf(false) }
    var showFileDialog by remember { mutableStateOf(false) }

    if (currentStage == OnboardingStage.PROJECT_INFO) {
        BackHandler {
            stageName = OnboardingStage.FACILITY_TYPE.name
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("startup_setup_flow"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Royal Top Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(royalBrush)
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .align(Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentStage == OnboardingStage.PROJECT_INFO) {
                    IconButton(
                        onClick = { stageName = OnboardingStage.FACILITY_TYPE.name },
                        modifier = Modifier.testTag("setup_back_to_facility")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back to Facility Type Selection",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF8F5EE))
                        .border(1.2.dp, engColors.royalGold, RoundedCornerShape(10.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.hoodflow_logo),
                        contentDescription = "HoodFlow Crest",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (currentStage == OnboardingStage.FACILITY_TYPE) {
                            "STEP 1 OF 2 • SELECT FACILITY TYPE"
                        } else {
                            "STEP 2 OF 2 • PROJECT & HOOD SCHEDULE"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = engColors.royalGold
                    )
                    Text(
                        text = if (currentStage == OnboardingStage.FACILITY_TYPE) {
                            "Catering & Ventilation Facility Classification"
                        } else {
                            "Project Information, Kitchens & Hood Positions"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(engColors.royalGold)
        )

        // File Action Strip on Screen 2 (New / Load Existing Project / Save / Mode)
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        viewModel.newBlankProject()
                        draftProjectName = ""
                        draftClientName = ""
                        draftConsultantName = ""
                        draftContractorName = ""
                        showValidationErrors = false
                    },
                    modifier = Modifier.height(40.dp).testTag("setup_file_new_button")
                ) {
                    Icon(Icons.Outlined.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { showFileDialog = true },
                    modifier = Modifier.height(40.dp).testTag("setup_file_load_button")
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Load (${uiState.savedProjects.size})", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = {
                        viewModel.saveCurrentProject(draftProjectName.ifBlank { uiState.input.projectName })
                    },
                    modifier = Modifier.height(40.dp).testTag("setup_file_save_button")
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save", style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = engColors.royalGoldSoft,
                    border = BorderStroke(1.dp, engColors.royalGold)
                ) {
                    Text(
                        text = uiState.experienceMode.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        AnimatedContent(
            targetState = currentStage,
            label = "setup_stage_transition",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { stage ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 860.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (stage == OnboardingStage.FACILITY_TYPE) {
                        Text(
                            text = "Choose the type of kitchen or catering facility to tailor governing codes, airflow rules, equipment guidance, and compliance reports:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        onboardingFacilityChoices.forEach { choice ->
                            val isSelected = selectedSector == choice.sector
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) {
                                        engColors.royalGoldSoft.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedSectorName = choice.sector.name
                                        viewModel.selectFacilitySector(choice.sector)
                                    }
                                    .testTag("facility_card_${choice.sector.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(royalBrush)
                                            .border(1.dp, engColors.royalGold, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = choice.icon,
                                            contentDescription = choice.title,
                                            tint = engColors.royalGold,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = choice.title,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CheckCircle,
                                                    contentDescription = "Selected Facility Type",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = choice.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = choice.governingStandardsTag,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        Button(
                            onClick = {
                                viewModel.selectFacilitySector(selectedSector)
                                stageName = OnboardingStage.PROJECT_INFO.name
                            },
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("setup_next_to_project")
                        ) {
                            Text(
                                text = "Continue to Project Information",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        // Stage 2: Mandatory Project Details + Multi-Kitchen & Hood Schedule
                        val selectedChoice = onboardingFacilityChoices.first { it.sector == selectedSector }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = engColors.royalGoldSoft.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, engColors.royalGold)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = selectedChoice.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Selected Facility Type",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = selectedChoice.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { stageName = OnboardingStage.FACILITY_TYPE.name },
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Text("Change", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }

                        // Project Information Card
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Assignment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Project Information",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                val projectBlankError = showValidationErrors && draftProjectName.isBlank()
                                OutlinedTextField(
                                    value = draftProjectName,
                                    onValueChange = { draftProjectName = it },
                                    label = { Text("Project Name * (Mandatory)") },
                                    placeholder = { Text("e.g., Marina Bay Hotel Central Kitchen") },
                                    isError = projectBlankError,
                                    supportingText = if (projectBlankError) {
                                        { Text("Project Name is required to proceed.") }
                                    } else null,
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("setup_project_name")
                                )

                                val clientBlankError = showValidationErrors && draftClientName.isBlank()
                                OutlinedTextField(
                                    value = draftClientName,
                                    onValueChange = { draftClientName = it },
                                    label = { Text("Client Name * (Mandatory)") },
                                    placeholder = { Text("e.g., Horizon Hospitality Group") },
                                    isError = clientBlankError,
                                    supportingText = if (clientBlankError) {
                                        { Text("Client Name is required to proceed.") }
                                    } else null,
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("setup_client_name")
                                )

                                OutlinedTextField(
                                    value = draftConsultantName,
                                    onValueChange = { draftConsultantName = it },
                                    label = { Text("Kitchen Design Consultant Name (Optional)") },
                                    placeholder = { Text("Enter consultant / MEP firm name") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("setup_consultant_name")
                                )

                                OutlinedTextField(
                                    value = draftContractorName,
                                    onValueChange = { draftContractorName = it },
                                    label = { Text("Kitchen Equipment Contractor Name (Optional)") },
                                    placeholder = { Text("Enter KEC contractor name") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("setup_contractor_name")
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                                GpsJurisdictionBanner(
                                    uiState = uiState,
                                    onRequestGpsRefresh = onRequestGpsCountry
                                )

                                ExposedDropdownMenuBox(
                                    expanded = countryDropdownExpanded,
                                    onExpandedChange = { countryDropdownExpanded = !countryDropdownExpanded }
                                ) {
                                    OutlinedTextField(
                                        value = "${uiState.input.selectedCountry.countryName} (${uiState.input.selectedCountry.shortCode})",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Jurisdiction / Country Regulatory Code") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryDropdownExpanded) },
                                        modifier = Modifier
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                            .fillMaxWidth()
                                            .testTag("setup_country_selector")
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
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Kitchen Count, Hoods Per Kitchen & Starting Hood Position Number
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Kitchen,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Kitchens, Hoods & Position Setup",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SetupStepperBox(
                                        title = "Number of Kitchens",
                                        value = draftKitchenCount,
                                        onMinus = { draftKitchenCount = (draftKitchenCount - 1).coerceAtLeast(1) },
                                        onPlus = { draftKitchenCount = (draftKitchenCount + 1).coerceAtMost(12) },
                                        minusTag = "setup_kitchens_minus",
                                        plusTag = "setup_kitchens_plus",
                                        modifier = Modifier.weight(1f)
                                    )
                                    SetupStepperBox(
                                        title = "Hoods per Kitchen",
                                        value = draftHoodsPerKitchen,
                                        onMinus = { draftHoodsPerKitchen = (draftHoodsPerKitchen - 1).coerceAtLeast(1) },
                                        onPlus = { draftHoodsPerKitchen = (draftHoodsPerKitchen + 1).coerceAtMost(12) },
                                        minusTag = "setup_hoods_minus",
                                        plusTag = "setup_hoods_plus",
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                ) {
                                    Text(
                                        text = "Total Project Hoods: ${draftKitchenCount * draftHoodsPerKitchen} hood(s) across $draftKitchenCount kitchen(s). Total flow per kitchen automatically sizes each Kitchen PCU & FAHU.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }

                                OutlinedTextField(
                                    value = draftInitialHoodPos,
                                    onValueChange = { draftInitialHoodPos = it },
                                    label = { Text("Starting Hood Position Number") },
                                    placeholder = { Text("POS-01") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.LocationOn,
                                            contentDescription = null
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("setup_hood_position")
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (draftProjectName.isBlank() || draftClientName.isBlank()) {
                                    showValidationErrors = true
                                } else {
                                    viewModel.completeInitialProjectSetup(
                                        facilitySector = selectedSector,
                                        projectName = draftProjectName,
                                        clientName = draftClientName,
                                        consultantName = draftConsultantName,
                                        equipmentContractorName = draftContractorName,
                                        kitchenCount = draftKitchenCount,
                                        hoodsPerKitchen = draftHoodsPerKitchen,
                                        initialHoodPositionNumber = draftInitialHoodPos
                                    )
                                    onSetupComplete()
                                }
                            },
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("setup_start_calculation")
                        ) {
                            Text(
                                text = "Start Selecting Equipment for Calculation",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }

    if (showFileDialog) {
        SavedProjectsDialog(
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { showFileDialog = false },
            onProjectLoadedOrCreated = {
                if (uiState.savedProjects.isNotEmpty()) {
                    onSetupComplete()
                }
            }
        )
    }
}

@Composable
private fun SetupStepperBox(
    title: String,
    value: Int,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    minusTag: String,
    plusTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onMinus,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(minusTag)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = "Decrease $title"
                    )
                }
                Text(
                    text = value.toString(),
                    style = MonoMetricStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = onPlus,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(plusTag)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Increase $title"
                    )
                }
            }
        }
    }
}
