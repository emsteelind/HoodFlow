package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsBoat
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CountryJurisdiction
import com.example.domain.EngineeringReferenceData
import com.example.domain.FacilitySector
import com.example.domain.HoodTreatmentOption
import com.example.domain.KitchenAppliance
import com.example.domain.SpecialFacilityEquipmentSpec
import com.example.domain.dw172EquipmentCatalogue
import com.example.ui.components.EngineeringSectionCard
import com.example.ui.theme.LocalEngineeringColors
import com.example.ui.theme.MonoMetricStyle
import java.util.Locale

import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DoorFront
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.WarningAmber
import com.example.domain.DesignStepGuide
import com.example.domain.ProsConsDosDontsItem
import com.example.domain.VentilationDesignGuideData

private enum class ReferenceDetailFilter(val label: String) {
    ALL_FOR_SECTOR("All in Sector"),
    CODES_ONLY("Codes & Regulations"),
    DESIGN_GUIDE("Design Guide"),
    HOODS_CEILINGS("Hoods & Ceilings"),
    EQUIPMENT("Equipment"),
    COUNTRIES("37 Country Codes")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReferenceLibraryScreen(
    activeCountry: CountryJurisdiction,
    defaultSector: FacilitySector = FacilitySector.COMMERCIAL_KITCHEN,
    modifier: Modifier = Modifier
) {
    val engColors = LocalEngineeringColors.current
    val royalHeroBrush = Brush.linearGradient(
        colors = listOf(engColors.royalStart, engColors.royalEnd)
    )

    // Step 1: Select Facility / Kitchen Sector first -> Codes & Regulations display immediately
    var selectedSector by remember(defaultSector) {
        mutableStateOf(
            if (defaultSector == FacilitySector.ALL_FACILITIES) FacilitySector.COMMERCIAL_KITCHEN else defaultSector
        )
    }
    var detailFilter by remember { mutableStateOf(ReferenceDetailFilter.ALL_FOR_SECTOR) }
    var searchQuery by remember { mutableStateOf("") }
    var equipCatalogueSectionFilter by remember { mutableStateOf(0) } // 0 = Both, 1 = DW/172 Only, 2 = Special Only
    val q = searchQuery.trim().lowercase(Locale.ROOT)

    val catalogue = remember { dw172EquipmentCatalogue() }
    val hoodSpecs = EngineeringReferenceData.hoodSystemSpecs
    val treatmentOptions = HoodTreatmentOption.entries
    val sectorCodes = remember(selectedSector) { EngineeringReferenceData.codesForSector(selectedSector) }
    val marineTech = EngineeringReferenceData.marineGalleyTechnicalSpecs
    val marineEquip = EngineeringReferenceData.marineGalleyEquipmentList
    val flightSystems = EngineeringReferenceData.flightCateringSystemBlocks
    val flightEquip = EngineeringReferenceData.flightCateringEquipmentList
    val countries = CountryJurisdiction.entries
    val designSteps = VentilationDesignGuideData.stepByStepDesignWorkflow
    val rawFacilityPlaybooks = VentilationDesignGuideData.facilityPlaybooks
    val orderedFacilityPlaybooks = remember(selectedSector, rawFacilityPlaybooks) {
        when (selectedSector) {
            FacilitySector.MARINE_GALLEY -> {
                val marine = rawFacilityPlaybooks.filter { it.title.contains("Marine", ignoreCase = true) }
                marine + rawFacilityPlaybooks.filterNot { it.title.contains("Marine", ignoreCase = true) }
            }
            FacilitySector.FLIGHT_CATERING -> {
                val flight = rawFacilityPlaybooks.filter { it.title.contains("Flight", ignoreCase = true) }
                flight + rawFacilityPlaybooks.filterNot { it.title.contains("Flight", ignoreCase = true) }
            }
            else -> rawFacilityPlaybooks
        }
    }
    val supplyDiffuserGuides = VentilationDesignGuideData.supplyDiffuserGuides
    val doorsGuides = VentilationDesignGuideData.doorsAndEnvelopeGuides
    val hoodAndVentlessGuides = VentilationDesignGuideData.hoodAndVentlessGuides

    val filteredCodes = remember(q, sectorCodes) {
        if (q.isBlank()) sectorCodes
        else sectorCodes.filter {
            it.codeTitle.lowercase(Locale.ROOT).contains(q) ||
                it.region.lowercase(Locale.ROOT).contains(q) ||
                it.authority.lowercase(Locale.ROOT).contains(q) ||
                it.scopeAndRequirements.any { r -> r.lowercase(Locale.ROOT).contains(q) }
        }
    }

    val filteredDesignSteps = remember(q, designSteps) {
        if (q.isBlank()) designSteps
        else designSteps.filter { step ->
            step.title.lowercase(Locale.ROOT).contains(q) ||
                step.subtitle.lowercase(Locale.ROOT).contains(q) ||
                step.keyActions.any { it.lowercase(Locale.ROOT).contains(q) } ||
                step.dos.any { it.lowercase(Locale.ROOT).contains(q) } ||
                step.donts.any { it.lowercase(Locale.ROOT).contains(q) }
        }
    }

    val filteredFacilityPlaybooks = remember(q, orderedFacilityPlaybooks) {
        if (q.isBlank()) orderedFacilityPlaybooks
        else orderedFacilityPlaybooks.filter { it.matchesQuery(q) }
    }

    val filteredSupplyDiffusers = remember(q, supplyDiffuserGuides) {
        if (q.isBlank()) supplyDiffuserGuides
        else supplyDiffuserGuides.filter { it.matchesQuery(q) }
    }

    val filteredDoorsGuides = remember(q, doorsGuides) {
        if (q.isBlank()) doorsGuides
        else doorsGuides.filter { it.matchesQuery(q) }
    }

    val filteredHoodAndVentlessGuides = remember(q, hoodAndVentlessGuides) {
        if (q.isBlank()) hoodAndVentlessGuides
        else hoodAndVentlessGuides.filter { it.matchesQuery(q) }
    }

    val sectorCatalogue = remember(selectedSector, catalogue) {
        when (selectedSector) {
            FacilitySector.COMMERCIAL_KITCHEN -> catalogue.filter {
                !it.originRegionTag.contains("Marine Galley", ignoreCase = true) &&
                    !it.originRegionTag.contains("Flight Catering", ignoreCase = true)
            }
            FacilitySector.MARINE_GALLEY -> catalogue.filter {
                it.originRegionTag.contains("Marine Galley", ignoreCase = true) ||
                    it.isDishwasherEquipment
            }
            FacilitySector.FLIGHT_CATERING -> catalogue.filter {
                it.originRegionTag.contains("Flight Catering", ignoreCase = true) ||
                    it.highPressureSteam ||
                    it.originRegionTag.contains("High-Pressure Steam", ignoreCase = true)
            }
            FacilitySector.ALL_FACILITIES -> catalogue
        }
    }

    val filteredEquipment = remember(q, sectorCatalogue) {
        if (q.isBlank()) sectorCatalogue
        else sectorCatalogue.filter {
            it.name.lowercase(Locale.ROOT).contains(q) ||
                it.originRegionTag.lowercase(Locale.ROOT).contains(q) ||
                it.specialEquipmentGroup.lowercase(Locale.ROOT).contains(q) ||
                it.dw172BasisAnalogue.lowercase(Locale.ROOT).contains(q) ||
                it.duty.label.lowercase(Locale.ROOT).contains(q) ||
                it.equipmentNotes.lowercase(Locale.ROOT).contains(q)
        }
    }
    val dw172PublishedEquip = remember(filteredEquipment) {
        filteredEquipment.filter { !it.isSpecialNonDw172Equipment }
    }
    val specialNonDw172Equip = remember(filteredEquipment) {
        filteredEquipment.filter { it.isSpecialNonDw172Equipment }
    }

    val filteredHoods = remember(q, hoodSpecs) {
        if (q.isBlank()) hoodSpecs
        else hoodSpecs.filter {
            it.hoodType.label.lowercase(Locale.ROOT).contains(q) ||
                it.ulNsfClass.lowercase(Locale.ROOT).contains(q) ||
                it.recommendedApplications.lowercase(Locale.ROOT).contains(q) ||
                it.constructionAndFiltration.lowercase(Locale.ROOT).contains(q) ||
                it.howItWorks.lowercase(Locale.ROOT).contains(q) ||
                it.bestFor.lowercase(Locale.ROOT).contains(q) ||
                it.facilityFit.lowercase(Locale.ROOT).contains(q)
        }
    }

    val filteredCountries = remember(q, countries) {
        if (q.isBlank()) countries
        else countries.filter {
            it.countryName.lowercase(Locale.ROOT).contains(q) ||
                it.shortCode.lowercase(Locale.ROOT).contains(q) ||
                it.regionGroup.lowercase(Locale.ROOT).contains(q) ||
                it.governingCodes.lowercase(Locale.ROOT).contains(q) ||
                it.regulatoryHighlights.any { h -> h.lowercase(Locale.ROOT).contains(q) }
        }
    }

    val filteredMarineTech = remember(q, marineTech) {
        if (q.isBlank()) marineTech
        else marineTech.filter {
            it.categoryTitle.lowercase(Locale.ROOT).contains(q) ||
                it.specs.any { s -> s.lowercase(Locale.ROOT).contains(q) }
        }
    }

    val filteredMarineEquip = remember(q, marineEquip) {
        if (q.isBlank()) marineEquip
        else marineEquip.filter {
            it.equipmentName.lowercase(Locale.ROOT).contains(q) ||
                it.hoodAndExhaustRequirement.lowercase(Locale.ROOT).contains(q)
        }
    }

    val filteredFlightSystems = remember(q, flightSystems) {
        if (q.isBlank()) flightSystems
        else flightSystems.filter {
            it.systemTitle.lowercase(Locale.ROOT).contains(q) ||
                it.subtitle.lowercase(Locale.ROOT).contains(q) ||
                it.technicalSpecs.any { s -> s.lowercase(Locale.ROOT).contains(q) }
        }
    }

    val filteredFlightEquip = remember(q, flightEquip) {
        if (q.isBlank()) flightEquip
        else flightEquip.filter {
            it.equipmentName.lowercase(Locale.ROOT).contains(q) ||
                it.hoodAndExhaustRequirement.lowercase(Locale.ROOT).contains(q)
        }
    }

    val showCodes = detailFilter == ReferenceDetailFilter.ALL_FOR_SECTOR || detailFilter == ReferenceDetailFilter.CODES_ONLY
    val showDesignGuide = detailFilter == ReferenceDetailFilter.ALL_FOR_SECTOR || detailFilter == ReferenceDetailFilter.DESIGN_GUIDE
    val showHoods = detailFilter == ReferenceDetailFilter.ALL_FOR_SECTOR || detailFilter == ReferenceDetailFilter.HOODS_CEILINGS
    val showEquipment = detailFilter == ReferenceDetailFilter.ALL_FOR_SECTOR || detailFilter == ReferenceDetailFilter.EQUIPMENT
    val showCountries = (detailFilter == ReferenceDetailFilter.ALL_FOR_SECTOR &&
        (selectedSector == FacilitySector.COMMERCIAL_KITCHEN || selectedSector == FacilitySector.ALL_FACILITIES)) ||
        detailFilter == ReferenceDetailFilter.COUNTRIES
    val showMarineDetails = (selectedSector == FacilitySector.MARINE_GALLEY || selectedSector == FacilitySector.ALL_FACILITIES) &&
        (detailFilter == ReferenceDetailFilter.ALL_FOR_SECTOR || detailFilter == ReferenceDetailFilter.HOODS_CEILINGS || detailFilter == ReferenceDetailFilter.EQUIPMENT)
    val showFlightDetails = (selectedSector == FacilitySector.FLIGHT_CATERING || selectedSector == FacilitySector.ALL_FACILITIES) &&
        (detailFilter == ReferenceDetailFilter.ALL_FOR_SECTOR || detailFilter == ReferenceDetailFilter.HOODS_CEILINGS || detailFilter == ReferenceDetailFilter.EQUIPMENT)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .testTag("reference_library_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Header Banner (Read-Only Engineering Atlas)
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = Color.Transparent,
                    border = BorderStroke(1.3.dp, engColors.royalGold.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(royalHeroBrush)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.MenuBook,
                                contentDescription = null,
                                tint = engColors.royalGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Codes, Standards & Equipment Reference (Read-Only)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Text(
                            text = "First select your facility type below (Commercial Kitchens, Marine Galley Kitchens, or Flight Catering Centers) to view applicable governing codes (DW/172, ASHRAE, IMC, EN 16282, SS 53/553, ASTM, NFPA 96, SOLAS, USCG, VSP, ISO 22000), hoods, ventilated ceilings, equipment, and all 37 country codes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            // STEP 1: SELECT FACILITY / KITCHEN TYPE FIRST
            item {
                EngineeringSectionCard(
                    title = "1. Select Facility / Kitchen Type First",
                    icon = Icons.Outlined.Gavel
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FacilitySector.entries.forEach { sector ->
                            val isSelected = selectedSector == sector
                            Surface(
                                onClick = { selectedSector = sector },
                                shape = MaterialTheme.shapes.medium,
                                color = if (isSelected) {
                                    engColors.royalGoldSoft
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) engColors.royalGold else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sector_${sector.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = sectorIcon(sector),
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sector.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = sector.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = "Selected facility sector",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Search Bar & Detail Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search DW172, ASHRAE, IMC, EN, SS 53, SOLAS, EKFC, equipment...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reference_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReferenceDetailFilter.entries.forEach { cat ->
                            val selected = detailFilter == cat
                            FilterChip(
                                selected = selected,
                                onClick = { detailFilter = cat },
                                label = { Text(cat.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = engColors.royalGoldSoft,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("ref_cat_${cat.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // STEP 2: DISPLAY APPLICABLE CODES & REGULATIONS FOR SELECTED SECTOR
            if (showCodes) {
                item {
                    EngineeringSectionCard(
                        title = "2. Codes & Regulations — ${selectedSector.title}",
                        icon = Icons.Outlined.Gavel,
                        trailing = {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = engColors.royalGoldSoft,
                                border = BorderStroke(1.dp, engColors.royalGold.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "${filteredCodes.size} Codes",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("sector_codes_section")
                        ) {
                            Text(
                                text = "Read-only engineering code requirements applied for ${selectedSector.title}:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            filteredCodes.forEach { reg ->
                                ReadOnlySpecBlock(
                                    title = reg.codeTitle,
                                    subtitle = "${reg.region} • ${reg.authority}",
                                    bullets = reg.scopeAndRequirements,
                                    accentColor = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // SECTOR-SPECIFIC DEEP SPECIFICATIONS: MARINE GALLEY HOODS & APPLIANCES
            if (showMarineDetails) {
                item {
                    EngineeringSectionCard(
                        title = "Marine Galley Hood Technical Specifications (US & Europe)",
                        icon = Icons.Outlined.DirectionsBoat
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("marine_galley_section")
                        ) {
                            if (filteredMarineTech.isNotEmpty()) {
                                filteredMarineTech.forEach { block ->
                                    ReadOnlySpecBlock(
                                        title = block.categoryTitle,
                                        subtitle = "AISI 316L Marine Spec • 15°–22.5° Vessel Heel & Anti-Vibration",
                                        bullets = block.specs,
                                        accentColor = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            if (filteredMarineEquip.isNotEmpty()) {
                                Text(
                                    text = "Marine Galley Specialized Appliances",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = engColors.royalEnd
                                )
                                filteredMarineEquip.forEach { eq ->
                                    SpecialEquipmentReadOnlyRow(eq)
                                }
                            }
                        }
                    }
                }
            }

            // SECTOR-SPECIFIC DEEP SPECIFICATIONS: FLIGHT CATERING HUBS (EMIRATES / EKFC)
            if (showFlightDetails) {
                item {
                    EngineeringSectionCard(
                        title = "Flight Catering Ceilings, Trolley Washers & Equipment (EKFC)",
                        icon = Icons.Outlined.FlightTakeoff
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("flight_catering_section")
                        ) {
                            filteredFlightSystems.forEach { block ->
                                ReadOnlySpecBlock(
                                    title = block.systemTitle,
                                    subtitle = block.subtitle,
                                    bullets = block.technicalSpecs,
                                    accentColor = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            if (filteredFlightEquip.isNotEmpty()) {
                                Text(
                                    text = "Flight Catering Hub Equipment, Dishwashing & Trolley Washers",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                filteredFlightEquip.forEach { eq ->
                                    SpecialEquipmentReadOnlyRow(eq)
                                }
                            }
                        }
                    }
                }
            }

            // ALL HOODS, CONDENSATE HOODS, VENTILATED CEILINGS & TREATMENT OPTIONS
            if (showHoods) {
                item {
                    EngineeringSectionCard(
                        title = "Commercial Kitchen Hoods, Condensate & Ventilated Ceilings",
                        icon = Icons.Outlined.Architecture
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("hoods_ceilings_reference_section")
                        ) {
                            filteredHoods.forEach { spec ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = spec.hoodType.label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = spec.ulNsfClass,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        if (spec.howItWorks.isNotBlank()) {
                                            Text(
                                                text = "• How It Works: ${spec.howItWorks}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        if (spec.bestFor.isNotBlank() || spec.facilityFit.isNotBlank()) {
                                            Text(
                                                text = "• Best For: ${spec.bestFor}  |  Facility Fit: ${spec.facilityFit}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(
                                            text = "• Applications: ${spec.recommendedApplications}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = "• Overhang & Height: ${spec.overhangAndHeightRule}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = "• Velocity Target: ${spec.faceVelocityRange}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = engColors.royalEnd
                                        )
                                        Text(
                                            text = "• Construction & Filtration: ${spec.constructionAndFiltration}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "• Restrictions: ${spec.exclusionsAndNotes}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = engColors.warn
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "Hood & Ventilated Ceiling Treatment Options (Static Pressure ΔP)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            treatmentOptions.forEach { opt ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (opt.requiresSolidFuelOnly) "${opt.label} (Charcoal / Solid Fuel Only)" else opt.label,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            Text(
                                                text = opt.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = engColors.royalGoldSoft
                                        ) {
                                            Text(
                                                text = "${opt.pressureDropPa} Pa",
                                                style = MonoMetricStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if ((showHoods || showDesignGuide) && filteredHoodAndVentlessGuides.isNotEmpty()) {
                item {
                    EngineeringSectionCard(
                        title = "Ventless (Recirculating) Hoods & Specialty Canopies (Pros, Cons, Do's & Don'ts)",
                        icon = Icons.Outlined.WarningAmber
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("hood_ventless_guides_section")
                        ) {
                            Text(
                                text = "Includes mandatory inbuilt UL 300/300A fire suppression, why gas appliances must NOT be used on recirculating hoods, and AHJ variance precautions if gas is insisted:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            filteredHoodAndVentlessGuides.forEach { guideItem ->
                                ProsConsDosDontsCard(guideItem)
                            }
                        }
                    }
                }
            }

            // FULL EQUIPMENT CATALOGUE FOR SELECTED SECTOR (DW/172:2018 + SPECIAL EQUIPMENTS SUB-SECTION)
            if (showEquipment) {
                item {
                    EngineeringSectionCard(
                        title = "Equipment Catalogue — ${selectedSector.shortLabel} (${filteredEquipment.size} Items)",
                        icon = Icons.Outlined.Kitchen
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("equipment_catalogue_reference_section")
                        ) {
                            Text(
                                text = "Read-only schedule organized into (A) Published DW/172:2018 Table 2 appliances (Status A) and (B) Special Equipments Sub-Section for non-DW/172, regional, high-output, and solid-fuel equipment (Status B & C), with Gas / Electric / Solid-Fuel m³/s/m² coefficients.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = equipCatalogueSectionFilter == 0,
                                    onClick = { equipCatalogueSectionFilter = 0 },
                                    label = { Text("All (${filteredEquipment.size})") },
                                    modifier = Modifier.testTag("ref_equip_all")
                                )
                                FilterChip(
                                    selected = equipCatalogueSectionFilter == 1,
                                    onClick = { equipCatalogueSectionFilter = 1 },
                                    label = { Text("DW/172:2018 (${dw172PublishedEquip.size})") },
                                    modifier = Modifier.testTag("ref_equip_dw172")
                                )
                                FilterChip(
                                    selected = equipCatalogueSectionFilter == 2,
                                    onClick = { equipCatalogueSectionFilter = 2 },
                                    label = { Text("Special Sub-Section (${specialNonDw172Equip.size})") },
                                    modifier = Modifier.testTag("ref_equip_special")
                                )
                            }

                            if ((equipCatalogueSectionFilter == 0 || equipCatalogueSectionFilter == 1) && dw172PublishedEquip.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    text = "A. Published DW/172:2018 Standard Schedule (Status A — ${dw172PublishedEquip.size} Items)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                dw172PublishedEquip.forEach { item ->
                                    ReferenceEquipmentRowCard(item = item, royalGoldSoft = engColors.royalGoldSoft)
                                }
                            }

                            if ((equipCatalogueSectionFilter == 0 || equipCatalogueSectionFilter == 2) && specialNonDw172Equip.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    text = "B. Special Equipments Sub-Section — Non-DW/172 & Solid-Fuel (Status B / C — ${specialNonDw172Equip.size} Items)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.testTag("special_equipments_subsection_header")
                                )
                                Text(
                                    text = "Includes heavy woks, solid-fuel parillas/tandoors/robata/wood-fired smokers, rotary BBQ, shawarma, giant kettles, high-pressure warewashers, and marine/flight specialty gear with Gas, Electric & Solid-Fuel extract coefficients.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                specialNonDw172Equip
                                    .groupBy { it.specialEquipmentGroup }
                                    .forEach { (groupTitle, itemsInGroup) ->
                                        Text(
                                            text = "$groupTitle (${itemsInGroup.size})",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                        itemsInGroup.forEach { item ->
                                            ReferenceEquipmentRowCard(item = item, royalGoldSoft = engColors.royalGoldSoft)
                                        }
                                    }
                            }
                        }
                    }
                }
            }

            // COMPLETE 37-COUNTRY CODES & REGULATIONS ATLAS (READ-ONLY)
            if (showCountries) {
                item {
                    EngineeringSectionCard(
                        title = "All ${filteredCountries.size} Country Codes, Standards & Supply Climate Rules",
                        icon = Icons.Outlined.Public
                    ) {
                        Text(
                            text = "Read-only regulatory index listing every supported country/region, governing kitchen ventilation & fire codes, duct velocity envelopes, formula methodology, and ambient weather make-up air rules.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(filteredCountries, key = { it.name }) { j ->
                    val isActive = j == activeCountry
                    val wp = j.weatherSupplyProfile
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            if (isActive) 1.5.dp else 1.dp,
                            if (isActive) engColors.royalGold else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.testTag("ref_country_${j.shortCode.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isActive) "★ ${j.countryName} (${j.shortCode})" else "${j.countryName} (${j.shortCode})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = j.regionGroup,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Codes: ${j.governingCodes}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Method: ${j.calculationMethodTitle} | ${j.formulaSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Duct Limits: ${String.format(Locale.US, "%.2f", j.minDuctVelocityMs)}–${String.format(Locale.US, "%.2f", j.maxDuctVelocityMs)} m/s (Rec ${String.format(Locale.US, "%.2f", j.recommendedDuctVelocityMs)} m/s) • Min Face: ${String.format(Locale.US, "%.2f", j.minFaceVelocityMs)} m/s • MUA: ${(j.recommendedMakeUpAirRatio * 100).toInt()}%",
                                style = MonoMetricStyle.copy(fontSize = 11.5.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Weather & Untreated Hood Air: ${wp.climateZoneTitle} (${wp.typicalWeatherRange}) → ${wp.baseInductionVerdict.shortLabel} (Max ${wp.maxSafeUntreatedInductionPct}% @ ${wp.recommendedInductionTempRange})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            j.regulatoryHighlights.forEach { hl ->
                                Text(
                                    text = "• $hl",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // COMMERCIAL KITCHEN VENTILATION DESIGN: STEP-BY-STEP GUIDE (WORKFLOW, FACILITIES, DIFFUSERS & DOORS)
            if (showDesignGuide) {
                item {
                    EngineeringSectionCard(
                        title = "Commercial Kitchen Ventilation Design: Step-by-Step Guide",
                        icon = Icons.Outlined.Engineering
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("design_guide_workflow_section")
                        ) {
                            Text(
                                text = "Complete end-to-end engineering methodology covering thermal audit, climate checks, canopy/ceiling sizing, spigot/duct velocity, diffusers, doors, Ecology PCUs, UL 300/BS 6173 interlocks, and TAB commissioning.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            filteredDesignSteps.forEach { step ->
                                DesignStepGuideCard(step)
                            }
                        }
                    }
                }

                if (filteredFacilityPlaybooks.isNotEmpty()) {
                    item {
                        EngineeringSectionCard(
                            title = "Facility Design Playbooks (Hotels, Central, Cloud, Galley & Flight)",
                            icon = Icons.Outlined.Business
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.testTag("facility_playbooks_section")
                            ) {
                                Text(
                                    text = "Pros, Cons, Do's and Don'ts tailored for Hotels & Show Kitchens, Central Commissaries, Dark/Cloud Kitchens, Marine Galleys, and Flight Catering Mega-Hubs:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                filteredFacilityPlaybooks.forEach { playbook ->
                                    ProsConsDosDontsCard(playbook)
                                }
                            }
                        }
                    }
                }

                if (filteredSupplyDiffusers.isNotEmpty()) {
                    item {
                        EngineeringSectionCard(
                            title = "Supply Air Diffusers & Make-Up Air Delivery (Pros, Cons, Do's & Don'ts)",
                            icon = Icons.Outlined.Air
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.testTag("supply_diffusers_guide_section")
                            ) {
                                Text(
                                    text = "Detailed selection rules for perforated laminar plenums, displacement diffusers, hood-face supply, untreated induction, and 4-way ceiling swirl diffusers:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                filteredSupplyDiffusers.forEach { diffuser ->
                                    ProsConsDosDontsCard(diffuser)
                                }
                            }
                        }
                    }
                }

                if (filteredDoorsGuides.isNotEmpty()) {
                    item {
                        EngineeringSectionCard(
                            title = "Doors, Pass-Throughs, Air Curtains & Pressure Balance",
                            icon = Icons.Outlined.DoorFront
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.testTag("doors_envelope_guide_section")
                            ) {
                                Text(
                                    text = "Engineering Pros, Cons, Do's and Don'ts for self-closing fire doors, dining swinging doors, open pass-through hatches, air curtains, and exterior receiving doors:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                filteredDoorsGuides.forEach { door ->
                                    ProsConsDosDontsCard(door)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

private fun sectorIcon(sector: FacilitySector): ImageVector = when (sector) {
    FacilitySector.COMMERCIAL_KITCHEN -> Icons.Outlined.Business
    FacilitySector.MARINE_GALLEY -> Icons.Outlined.DirectionsBoat
    FacilitySector.FLIGHT_CATERING -> Icons.Outlined.FlightTakeoff
    FacilitySector.ALL_FACILITIES -> Icons.Outlined.MenuBook
}

@Composable
private fun ReadOnlySpecBlock(
    title: String,
    subtitle: String,
    bullets: List<String>,
    accentColor: Color
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            bullets.forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun SpecialEquipmentReadOnlyRow(spec: SpecialFacilityEquipmentSpec) {
    val engColors = LocalEngineeringColors.current
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = spec.equipmentName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = engColors.royalGoldSoft
                ) {
                    Text(
                        text = spec.recommendedCoeff,
                        style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "Load: ${spec.thermalPowerRange} • Typical Footprint: ${spec.typicalDimensionsMm}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = "Ventilation & Hood Spec: ${spec.hoodAndExhaustRequirement}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun ProsConsDosDontsItem.matchesQuery(q: String): Boolean =
    title.lowercase(Locale.ROOT).contains(q) ||
        categoryBadge.lowercase(Locale.ROOT).contains(q) ||
        summarySpec.lowercase(Locale.ROOT).contains(q) ||
        pros.any { it.lowercase(Locale.ROOT).contains(q) } ||
        cons.any { it.lowercase(Locale.ROOT).contains(q) } ||
        dos.any { it.lowercase(Locale.ROOT).contains(q) } ||
        donts.any { it.lowercase(Locale.ROOT).contains(q) }

@Composable
private fun DesignStepGuideCard(step: DesignStepGuide) {
    val engColors = LocalEngineeringColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = step.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = step.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(2.dp))
            step.keyActions.forEach { action ->
                Text(
                    text = "• $action",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (step.dos.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "DO'S:",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = engColors.pass
                )
                step.dos.forEach { d ->
                    Text(
                        text = "✓ $d",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (step.donts.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "DON'TS:",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.error
                )
                step.donts.forEach { dn ->
                    Text(
                        text = "✕ $dn",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ProsConsDosDontsCard(item: ProsConsDosDontsItem) {
    val engColors = LocalEngineeringColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = engColors.royalGoldSoft
                ) {
                    Text(
                        text = item.categoryBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = item.summarySpec,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            GuideBulletGroup(
                label = "PROS",
                prefix = "+",
                accent = engColors.pass,
                bullets = item.pros
            )
            GuideBulletGroup(
                label = "CONS",
                prefix = "−",
                accent = engColors.warn,
                bullets = item.cons
            )
            GuideBulletGroup(
                label = "DO'S",
                prefix = "✓",
                accent = MaterialTheme.colorScheme.primary,
                bullets = item.dos
            )
            GuideBulletGroup(
                label = "DON'TS",
                prefix = "✕",
                accent = MaterialTheme.colorScheme.error,
                bullets = item.donts
            )
        }
    }
}

@Composable
private fun GuideBulletGroup(
    label: String,
    prefix: String,
    accent: Color,
    bullets: List<String>
) {
    if (bullets.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (prefix == "✓" || prefix == "+") Icons.Outlined.Check else Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
        bullets.forEach { b ->
            Text(
                text = "$prefix $b",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ReferenceEquipmentRowCard(
    item: KitchenAppliance,
    royalGoldSoft: Color
) {
    val isSpecial = item.isSpecialNonDw172Equipment
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (isSpecial) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.22f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isSpecial) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = royalGoldSoft
                ) {
                    Text(
                        text = "Max ${String.format(Locale.US, "%.2f", item.airflowCoefficient)}×",
                        style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "${item.dw172StatusBadge} • ${item.originRegionTag} • ${item.duty.label}${if (item.highPressureSteam) " • High-Pressure Steam (Type II)" else ""}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isSpecial) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
            )
            Text(
                text = "DW/172 Coeffs: ${item.formattedFuelCoeffSummary()} • Basis: ${item.dw172BasisAnalogue}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Operational Fuels: ${item.supportedFuels.joinToString(" / ") { it.shortLabel }} • Size: ${item.lengthMm.toInt()} × ${item.depthMm.toInt()} mm • Load: ${String.format(Locale.US, "%.1f", item.powerKw)} kW",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (item.equipmentNotes.isNotBlank()) {
                Text(
                    text = "Note: ${item.equipmentNotes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}


