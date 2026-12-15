package com.example

import com.example.domain.CREATOR_BETA_LABEL
import com.example.domain.CalculationStandard
import com.example.domain.CookingDuty
import com.example.domain.DcvTechnology
import com.example.domain.DuctShape
import com.example.domain.FuelType
import com.example.domain.HoodTreatmentOption
import com.example.domain.HoodType
import com.example.domain.KitchenLayoutType
import com.example.domain.dw172EquipmentCatalogue
import com.example.ui.AppTab
import com.example.ui.HoodCalculatorViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HoodCalculatorViewModelTest {

    @Test
    fun `switching standards updates primary result and keeps all five comparisons`() {
        val vm = HoodCalculatorViewModel()
        vm.selectStandard(CalculationStandard.VDI_2052)

        val state = vm.uiState.value
        assertEquals("Creator of Beta App: Sham Haris", CREATOR_BETA_LABEL)
        assertEquals("", state.input.engineerName)
        assertEquals("", state.input.clientName)
        assertEquals(CalculationStandard.VDI_2052, state.input.selectedStandard)
        assertEquals(CalculationStandard.VDI_2052, state.bundle.primaryResult.standard)
        assertEquals(5, state.bundle.allStandardResults.size)
    }

    @Test
    fun `kitchen layout switch and dcv controls update supply air and turndown flows`() {
        val vm = HoodCalculatorViewModel()
        vm.selectKitchenLayout(KitchenLayoutType.OPEN_KITCHEN)
        vm.selectDcvTechnology(DcvTechnology.DUCT_TEMPERATURE)
        vm.updateDcvIdleTurndown(0.55)
        vm.updateHoodPositionNumber("POS-14")

        val state = vm.uiState.value
        assertEquals("POS-14", state.input.hoodPositionNumber)
        assertEquals(0.90, state.input.makeUpAirRatio, 0.001)
        assertEquals(55, state.bundle.dcvResult.turndownPercent)
    }

    @Test
    fun `updating duct shape and dimensions recalculates duct velocity in ms`() {
        val vm = HoodCalculatorViewModel()
        vm.selectStandard(CalculationStandard.NFPA_96)
        vm.selectHoodType(HoodType.ISLAND_SINGLE)
        vm.selectDuty(CookingDuty.HEAVY)
        vm.selectDuctShape(DuctShape.CIRCULAR)
        vm.updateDuctDiameterMm(400.0)

        val res = vm.uiState.value.bundle.primaryResult
        assertTrue(res.ductVelocityMs > 5.0)
        assertTrue(res.flowM3PerHour > 0.0)
        assertTrue(res.flowCfm > 0.0)
    }

    @Test
    fun `tab navigation and reset defaults behave deterministically`() {
        val vm = HoodCalculatorViewModel()
        vm.selectTab(AppTab.SCOPE_DCV)
        vm.updateProjectMetadata(
            projectName = "Marina Kitchen",
            hoodPositionNumber = "POS-09",
            hoodTag = "KH-09",
            engineerName = "A. Rahman",
            clientName = "Grand Marina Hotel"
        )
        assertEquals(AppTab.SCOPE_DCV, vm.uiState.value.selectedTab)
        assertEquals("Marina Kitchen", vm.uiState.value.input.projectName)
        assertEquals("POS-09", vm.uiState.value.input.hoodPositionNumber)
        assertEquals("A. Rahman", vm.uiState.value.input.engineerName)
        assertEquals("Grand Marina Hotel", vm.uiState.value.input.clientName)

        vm.resetDefaults()
        assertEquals("Main Commercial Kitchen", vm.uiState.value.input.projectName)
        assertEquals("POS-01", vm.uiState.value.input.hoodPositionNumber)
        assertEquals("KH-01", vm.uiState.value.input.hoodTag)
        assertEquals("", vm.uiState.value.input.engineerName)
        assertEquals("", vm.uiState.value.input.clientName)
    }

    @Test
    fun `adding equipment with custom dimensions auto recalculates hood length and depth`() {
        val vm = HoodCalculatorViewModel()
        val beforeLen = vm.uiState.value.bundle.effectiveInput.hoodLengthM
        val chargrill = com.example.domain.dw172EquipmentCatalogue().first {
            it.duty == CookingDuty.HEAVY && !it.isDishwasherEquipment
        }.copy(lengthMm = 1000.0, depthMm = 950.0)
        vm.addAppliance(chargrill)

        val after = vm.uiState.value.bundle
        assertTrue(after.effectiveInput.hoodLengthM > beforeLen)
        assertEquals(250, after.hoodRecommendation.recommendedOverhangMm)
        assertEquals(1.20, after.effectiveInput.hoodDepthM, 0.01)
    }

    @Test
    fun `ventilated ceiling height and condensate hood vs cooking equipment mutual exclusion work`() {
        val vm = HoodCalculatorViewModel()
        // Navigate to About tab and back
        vm.selectTab(AppTab.ABOUT)
        assertEquals(AppTab.ABOUT, vm.uiState.value.selectedTab)

        // Ventilated ceiling installation height updates plume clearance H = ceiling - 0.90
        vm.selectHoodType(HoodType.VENTILATED_CEILING)
        assertEquals(HoodType.VENTILATED_CEILING, vm.uiState.value.input.hoodType)
        vm.updateVentilatedCeilingHeightM(3.30)
        assertEquals(3.30, vm.uiState.value.input.ventilatedCeilingHeightM, 0.01)
        assertEquals(2.40, vm.uiState.value.input.clearanceHeightM, 0.01)

        // Condensate hood CANNOT be selected while cooking equipment is present
        vm.selectHoodType(HoodType.CONDENSATE_HOOD)
        assertNotEquals(HoodType.CONDENSATE_HOOD, vm.uiState.value.input.hoodType)
        assertNotNull(vm.uiState.value.statusMessage)

        // Remove all cooking equipment -> now Condensate Hood CAN be selected
        vm.uiState.value.input.appliances.map { it.id }.forEach { id -> vm.removeAppliance(id) }
        vm.selectHoodType(HoodType.CONDENSATE_HOOD)
        assertEquals(HoodType.CONDENSATE_HOOD, vm.uiState.value.input.hoodType)
        assertEquals(HoodTreatmentOption.NO_OPTION, vm.uiState.value.input.treatmentOption)

        // Cooking equipment CANNOT be added while Condensate Hood is active
        val range = dw172EquipmentCatalogue().first { !it.isDishwasherEquipment }
        val countBefore = vm.uiState.value.input.appliances.size
        vm.addAppliance(range)
        assertEquals(countBefore, vm.uiState.value.input.appliances.size)
        assertFalse(vm.uiState.value.input.appliances.any { it.name == range.name })
    }

    @Test
    fun `treatment options enforce water mist for solid fuel and supply through hood updates sizing`() {
        val vm = HoodCalculatorViewModel()
        vm.selectTreatmentOption(HoodTreatmentOption.UVC_WATER_WASH_MISTY)
        assertEquals(HoodTreatmentOption.UVC_WATER_WASH_MISTY, vm.uiState.value.input.treatmentOption)

        // Cannot pick Water Mist without solid fuel
        vm.selectTreatmentOption(HoodTreatmentOption.WATER_MIST)
        assertEquals(HoodTreatmentOption.UVC_WATER_WASH_MISTY, vm.uiState.value.input.treatmentOption)

        // Adding Solid Fuel appliance locks treatment to WATER_MIST
        val charcoalUnit = dw172EquipmentCatalogue().first { it.fuelType == com.example.domain.FuelType.SOLID_FUEL }
        vm.addAppliance(charcoalUnit)
        assertEquals(HoodTreatmentOption.WATER_MIST, vm.uiState.value.input.treatmentOption)

        // Attempting non-Water Mist on solid fuel is blocked
        vm.selectTreatmentOption(HoodTreatmentOption.UVC)
        assertEquals(HoodTreatmentOption.WATER_MIST, vm.uiState.value.input.treatmentOption)

        // Enable supply air through hood
        vm.setSupplyThroughHood(true)
        assertTrue(vm.uiState.value.bundle.supplyAirResult.supplyThroughHood)
        assertTrue(vm.uiState.value.bundle.supplyAirResult.hoodIntegratedSupplyM3h > 0.0)
    }

    @Test
    fun `pcu viewmodel controls update hood count esp tsp filter stages and vfd`() {
        val vm = HoodCalculatorViewModel()
        vm.selectTreatmentOption(HoodTreatmentOption.UVC) // 200 Pa
        assertEquals(200, vm.uiState.value.bundle.hoodPressureDropPa)

        vm.updatePcuConnectedHoods(2)
        vm.updatePcuDuctworkLossPa(300.0)
        vm.selectPcuPreFilter(com.example.domain.PreFilterType.DISPOSABLE)
        vm.setPcuUvcFilter(true)
        vm.setPcuHepaFilter(true)
        vm.selectPcuCarbonFilter(com.example.domain.CarbonFilterType.CYLINDRICAL)
        vm.selectPcuFanType(com.example.domain.PcuFanType.EC_PLUG_ARRAY)
        vm.setPcuVfdEnabled(false)

        val state = vm.uiState.value
        assertEquals(2, state.bundle.pcuResult.numberOfHoodsConnected)
        assertEquals(500, state.bundle.pcuResult.externalStaticPressurePa)
        assertTrue(state.bundle.pcuResult.totalStaticPressurePa > 1200)
        assertEquals(0.0, state.bundle.pcuResult.recommendedVfdKw, 0.01)
    }

    @Test
    fun `selecting country jurisdiction syncs standard and unit toggle switches metric imperial`() {
        val vm = HoodCalculatorViewModel()
        vm.selectCountry(com.example.domain.CountryJurisdiction.INDIA)
        assertEquals(com.example.domain.CountryJurisdiction.INDIA, vm.uiState.value.input.selectedCountry)
        assertEquals(CalculationStandard.ASTM, vm.uiState.value.input.selectedStandard)
        assertEquals(com.example.domain.CountryJurisdiction.INDIA, vm.uiState.value.bundle.activeCountryResult.jurisdiction)
        assertEquals(37, vm.uiState.value.bundle.allCountryResults.size)

        vm.selectCountry(com.example.domain.CountryJurisdiction.SINGAPORE)
        assertEquals(CalculationStandard.SS_53, vm.uiState.value.input.selectedStandard)

        vm.selectCountry(com.example.domain.CountryJurisdiction.GERMANY)
        assertEquals(CalculationStandard.VDI_2052, vm.uiState.value.input.selectedStandard)

        vm.setUnitSystem(com.example.domain.DimensionUnitSystem.IMPERIAL)
        assertEquals(com.example.domain.DimensionUnitSystem.IMPERIAL, vm.uiState.value.input.unitSystem)
        vm.toggleUnitSystem()
        assertEquals(com.example.domain.DimensionUnitSystem.METRIC, vm.uiState.value.input.unitSystem)
    }

    @Test
    fun `custom unlisted equipment coefficient scales flow and high pressure warewashers work with condensate hood`() {
        val vm = HoodCalculatorViewModel()
        val baselineFlow = vm.uiState.value.bundle.primaryResult.flowM3PerHour

        val customEquip = com.example.domain.KitchenAppliance(
            name = "Custom Unlisted Rotary Kebab Pit",
            powerKw = 30.0,
            lengthMm = 1400.0,
            depthMm = 900.0,
            duty = CookingDuty.HEAVY,
            airflowCoefficient = 1.75,
            originRegionTag = "Custom / Unlisted"
        )
        vm.addAppliance(customEquip)
        val afterAdd = vm.uiState.value.bundle.primaryResult
        assertEquals(1.75, afterAdd.maxEquipmentCoefficient, 0.001)
        assertTrue(afterAdd.flowM3PerHour > baselineFlow * 1.5)

        val addedId = vm.uiState.value.input.appliances.last().id
        vm.updateApplianceDetails(
            id = addedId,
            lengthMm = 1400.0,
            depthMm = 900.0,
            powerKw = 30.0,
            fuelType = com.example.domain.FuelType.GAS,
            airflowCoefficient = 1.35
        )
        assertEquals(1.35, vm.uiState.value.bundle.primaryResult.maxEquipmentCoefficient, 0.001)

        // Remove cooking units -> switch to Condensate Hood -> add Pot & Trolley washers
        vm.uiState.value.input.appliances.map { it.id }.forEach { id -> vm.removeAppliance(id) }
        vm.selectHoodType(HoodType.CONDENSATE_HOOD)
        assertEquals(HoodType.CONDENSATE_HOOD, vm.uiState.value.input.hoodType)

        val potWasher = dw172EquipmentCatalogue().first { it.name.contains("Pot & Utensil Washer", ignoreCase = true) }
        val trayWasher = dw172EquipmentCatalogue().first { it.name.contains("Tray Washer", ignoreCase = true) }
        val trolleyWasher = dw172EquipmentCatalogue().first { it.name.contains("Trolley / Cart Washer", ignoreCase = true) }
        vm.addAppliance(potWasher)
        vm.addAppliance(trayWasher)
        vm.addAppliance(trolleyWasher)

        assertEquals(4, vm.uiState.value.input.appliances.size)
        assertTrue(vm.uiState.value.bundle.steamCaptureGuidance.hasHighPressureSteam)
        assertEquals(400, vm.uiState.value.bundle.hoodRecommendation.recommendedOverhangMm)
        assertEquals(1.60, vm.uiState.value.bundle.primaryResult.maxEquipmentCoefficient, 0.001)
    }

    @Test
    fun `bottom navigation starts with Project followed by Studio, Design Codex, PCU FAHU, and About`() {
        val tabs = AppTab.entries
        assertEquals(5, tabs.size)
        assertEquals(AppTab.PROJECT, tabs[0])
        assertEquals(AppTab.STUDIO, tabs[1])
        assertEquals(AppTab.CODEX, tabs[2])
        assertEquals(AppTab.SCOPE_DCV, tabs[3])
        assertEquals(AppTab.ABOUT, tabs[4])
        assertTrue(tabs.all { it.shortLabel.isNotBlank() && it.label.isNotBlank() })

        val vm = HoodCalculatorViewModel()
        assertEquals(AppTab.PROJECT, vm.uiState.value.selectedTab)
        vm.selectTab(AppTab.CODEX)
        assertEquals(AppTab.CODEX, vm.uiState.value.selectedTab)
        vm.selectTab(AppTab.STUDIO)
        assertEquals(AppTab.STUDIO, vm.uiState.value.selectedTab)
        vm.selectTab(AppTab.ABOUT)
        assertEquals(AppTab.ABOUT, vm.uiState.value.selectedTab)
    }

    @Test
    fun `updating hood body height and rcp ceiling height recalculates installation geometry`() {
        val vm = HoodCalculatorViewModel()
        vm.updateHoodBodyHeightMm(700)
        assertEquals(700, vm.uiState.value.input.hoodBodyHeightMm)
        assertEquals(2.75, vm.uiState.value.bundle.installationGeometry.hoodTopElevationAfflM, 0.01)

        vm.updateRcpCeilingHeightM(2.90)
        assertEquals(2.90, vm.uiState.value.input.rcpCeilingHeightM, 0.01)
        assertEquals(150, vm.uiState.value.bundle.installationGeometry.infillSkirtHeightMm)
        assertEquals(
            com.example.domain.RcpIntersectionType.EXPOSED_SKIRT_INFILL_TO_RCP,
            vm.uiState.value.bundle.installationGeometry.rcpIntersectionType
        )

        vm.updateRcpCeilingHeightM(2.55)
        assertEquals(200, vm.uiState.value.bundle.installationGeometry.recessedIntoPlenumMm)
        assertEquals(
            com.example.domain.RcpIntersectionType.RECESSED_THROUGH_RCP,
            vm.uiState.value.bundle.installationGeometry.rcpIntersectionType
        )
    }

    @Test
    fun `multi kitchen and per kitchen hood selector aggregates dedicated pcu and fahu and builds shared bms schedule`() {
        val vm = HoodCalculatorViewModel()
        vm.setKitchenCount(2)
        assertEquals(2, vm.uiState.value.multiKitchenConfig.kitchens.size)

        vm.setHoodCountInActiveKitchen(3)
        val firstKitchenId = vm.uiState.value.multiKitchenConfig.activeKitchenId
        val activeSummary = vm.uiState.value.bundle.multiKitchenResult!!.activeKitchenSummary
        assertEquals(3, activeSummary.hoodCount)
        assertEquals(3, activeSummary.dedicatedPcuResult.numberOfHoodsConnected)
        assertEquals(
            activeSummary.hoodRows.sumOf { it.extractFlowM3h },
            activeSummary.totalExtractFlowM3h,
            0.5
        )
        assertTrue(activeSummary.dedicatedFahuSupplyM3h > 0.0)
        assertTrue(activeSummary.fahuCoolingTons > 0.0)

        // Select second hood in active kitchen and confirm active hood tag updates cleanly
        val secondHood = vm.uiState.value.multiKitchenConfig.kitchens
            .first { it.id == firstKitchenId }.hoods[1]
        vm.selectHoodInActiveKitchen(secondHood.id)
        assertEquals(secondHood.id, vm.uiState.value.multiKitchenConfig.activeHoodId)

        // Switch to Building-Wide Shared FAHU mode and inspect per-floor VAV + BMS I/O matrix
        vm.setFahuArchitecture(com.example.domain.FahuSupplyArchitecture.BUILDING_SHARED_FAHU)
        val shared = vm.uiState.value.bundle.multiKitchenResult!!.sharedBuildingFahu
        assertEquals(2, shared.totalKitchenCount)
        assertEquals(4, shared.totalHoodCount)
        assertEquals(2, shared.perKitchenModulationRows.size)
        assertEquals(13, shared.bmsAndFireIoSchedule.size)
        assertTrue(shared.bmsAndFireIoSchedule.any { it.isLifeSafetyHardwired })

        // Apply sized duct to active hood and verify active hood dimensions update
        vm.updateDuctSizerConfig(preferredShape = DuctShape.CIRCULAR, targetVelocityMs = 7.5)
        val expectedDia = vm.uiState.value.bundle.ductSizerResult!!.recommendedCircularDiameterMm.toDouble()
        vm.applySizedDuctToActiveHood()
        assertEquals(DuctShape.CIRCULAR, vm.uiState.value.input.ductShape)
        assertEquals(expectedDia, vm.uiState.value.input.ductDiameterMm, 0.1)
    }

    @Test
    fun `gps auto detection updates jurisdiction and manual override remains available`() {
        val vm = HoodCalculatorViewModel()
        vm.applyDetectedCountryFromGps(
            jurisdiction = com.example.domain.CountryJurisdiction.GCC,
            sourceLabel = "GPS Location (AE)",
            detectedFromGps = true
        )
        assertEquals(com.example.domain.CountryJurisdiction.GCC, vm.uiState.value.input.selectedCountry)
        assertTrue(vm.uiState.value.isCountryGpsAutoSelected)
        assertEquals("GPS Location (AE)", vm.uiState.value.gpsDetectionLabel)

        vm.selectCountry(com.example.domain.CountryJurisdiction.UNITED_KINGDOM)
        assertEquals(com.example.domain.CountryJurisdiction.UNITED_KINGDOM, vm.uiState.value.input.selectedCountry)
        assertFalse(vm.uiState.value.isCountryGpsAutoSelected)
    }

    @Test
    fun `switching operational fuel on special equipment updates multiplier and exports status in excel`() {
        val vm = HoodCalculatorViewModel()
        val tandoor = com.example.domain.dw172EquipmentCatalogue()
            .first { it.isSpecialNonDw172Equipment && it.name.contains("Tandoor") }

        vm.addAppliance(tandoor.copy(fuelType = FuelType.ELECTRIC))
        val added = vm.uiState.value.input.appliances.first { it.name.contains("Tandoor") }
        assertEquals(0.33, added.activeDw172CoeffM3sPerM2(FuelType.ELECTRIC)!!, 0.001)

        // Switch operational fuel from Electric to Solid Fuel without overriding coeff -> auto-syncs multiplier
        vm.updateApplianceDetails(id = added.id, fuelType = FuelType.SOLID_FUEL)
        val updated = vm.uiState.value.input.appliances.first { it.id == added.id }
        assertEquals(FuelType.SOLID_FUEL, updated.fuelType)
        assertEquals(6.55, updated.activeDw172CoeffM3sPerM2()!!, 0.001)
        assertTrue(updated.airflowCoefficient >= 1.45)

        val out = java.io.ByteArrayOutputStream()
        com.example.report.ExcelWorkbookGenerator.writeWorkbookToStream(vm.uiState.value.bundle, out)
        val entries = mutableMapOf<String, String>()
        java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(out.toByteArray())).use { zin ->
            var entry = zin.nextEntry
            while (entry != null) {
                entries[entry.name] = zin.readBytes().toString(Charsets.UTF_8)
                zin.closeEntry()
                entry = zin.nextEntry
            }
        }
        val sheet3 = entries.getValue("xl/worksheets/sheet3.xml")
        assertTrue(sheet3.contains("Special ("))
        assertTrue(sheet3.contains("6.55 m³/s/m²"))
    }

    @Test
    fun `completeInitialProjectSetup populates facility sector stakeholders kitchens hoods and starting position`() {
        val vm = HoodCalculatorViewModel()
        vm.completeInitialProjectSetup(
            facilitySector = com.example.domain.FacilitySector.MARINE_GALLEY,
            projectName = "Offshore Platform Rig Alpha",
            clientName = "Nordic Energy Corp",
            consultantName = "Oceanic MEP Consultants",
            equipmentContractorName = "Marine Galley Systems Ltd",
            kitchenCount = 2,
            hoodsPerKitchen = 3,
            initialHoodPositionNumber = "MG-01"
        )
        val state = vm.uiState.value
        assertEquals(AppTab.STUDIO, state.selectedTab)
        assertEquals(com.example.domain.FacilitySector.MARINE_GALLEY, state.input.facilitySector)
        assertEquals("Offshore Platform Rig Alpha", state.input.projectName)
        assertEquals("Nordic Energy Corp", state.input.clientName)
        assertEquals("Oceanic MEP Consultants", state.input.consultantName)
        assertEquals("Marine Galley Systems Ltd", state.input.equipmentContractorName)
        assertEquals("MG-01", state.input.hoodPositionNumber)
        assertEquals(2, state.multiKitchenConfig.kitchens.size)
        assertTrue(state.multiKitchenConfig.kitchens.all { it.hoods.size == 3 })
        assertEquals(6, state.bundle.multiKitchenResult!!.allKitchenSummaries.sumOf { it.hoodCount })

        vm.selectReportDetailLevel(com.example.domain.ReportDetailLevel.SUMMARY)
        assertEquals(com.example.domain.ReportDetailLevel.SUMMARY, vm.uiState.value.reportDetailLevel)
    }

    @Test
    fun `theme skin selection, studio comparison toggle, and report section customization update state`() {
        val vm = HoodCalculatorViewModel()
        assertEquals(com.example.ui.theme.AppThemeSkin.ROYAL_NAVY_GOLD, vm.uiState.value.themeSkin)
        vm.selectThemeSkin(com.example.ui.theme.AppThemeSkin.EMERALD_BRASS)
        assertEquals(com.example.ui.theme.AppThemeSkin.EMERALD_BRASS, vm.uiState.value.themeSkin)
        vm.selectThemeSkin(com.example.ui.theme.AppThemeSkin.OBSIDIAN_COPPER)
        assertEquals(com.example.ui.theme.AppThemeSkin.OBSIDIAN_COPPER, vm.uiState.value.themeSkin)

        assertFalse(vm.uiState.value.showComparisonInStudio)
        vm.setStudioFocusComparison(true)
        assertTrue(vm.uiState.value.showComparisonInStudio)
        assertTrue(vm.uiState.value.studioFocusComparison)
        vm.setShowComparisonInStudio(false)
        assertFalse(vm.uiState.value.showComparisonInStudio)
        assertFalse(vm.uiState.value.studioFocusComparison)

        vm.updateReportSectionSelection { it.copy(includeCrossComparison = true, includeKitchenSchedule = false) }
        assertTrue(vm.uiState.value.reportSectionSelection.includeCrossComparison)
        assertFalse(vm.uiState.value.reportSectionSelection.includeKitchenSchedule)
    }

    @Test
    fun `selecting ventless and specialty hood types updates treatment compatibility and gas warning message`() {
        val vm = HoodCalculatorViewModel()
        vm.selectFuelType(com.example.domain.FuelType.GAS)
        vm.selectHoodType(HoodType.VENTLESS_RECIRCULATING)

        val ventlessState = vm.uiState.value
        assertEquals(HoodType.VENTLESS_RECIRCULATING, ventlessState.input.hoodType)
        assertTrue(ventlessState.bundle.ventlessGuidance != null)
        assertTrue(ventlessState.bundle.ventlessGuidance!!.hasGasEquipmentWarning)
        assertTrue(ventlessState.statusMessage?.contains("GAS WARNING", ignoreCase = true) == true)

        vm.selectHoodType(HoodType.WATER_MIST_WASH_HOOD)
        assertEquals(HoodType.WATER_MIST_WASH_HOOD, vm.uiState.value.input.hoodType)
        assertTrue(vm.uiState.value.bundle.ventlessGuidance == null)

        vm.selectHoodType(HoodType.ADVANCED_FILTRATION_HOOD)
        assertEquals(HoodType.ADVANCED_FILTRATION_HOOD, vm.uiState.value.input.hoodType)

        vm.selectHoodType(HoodType.TYPE_II_HEAT_EXHAUST)
        assertEquals(HoodTreatmentOption.NO_OPTION, vm.uiState.value.input.treatmentOption)

        vm.selectHoodType(HoodType.EYEBROW)
        assertEquals(HoodType.EYEBROW, vm.uiState.value.input.hoodType)

        vm.selectHoodType(HoodType.PASSOVER)
        assertEquals(HoodType.PASSOVER, vm.uiState.value.input.hoodType)

        vm.selectHoodType(HoodType.OUTDOOR_PATIO)
        assertEquals(HoodType.OUTDOOR_PATIO, vm.uiState.value.input.hoodType)
    }

    @Test
    fun `duct velocity selector pressure drop sync to pcu and optimum spigot velocity update state`() {
        val vm = HoodCalculatorViewModel()
        vm.updateDuctSizerConfig(targetVelocityMs = 5.0)
        val diaAt5 = vm.uiState.value.bundle.ductSizerResult!!.recommendedCircularDiameterMm

        vm.updateDuctSizerConfig(targetVelocityMs = 10.0)
        val diaAt10 = vm.uiState.value.bundle.ductSizerResult!!.recommendedCircularDiameterMm
        assertTrue("Increasing velocity must shrink duct diameter", diaAt5 > diaAt10)

        vm.updatePressureDropConfig(straightDuctLengthM = 55.0, elbows90Count = 6, safetyMarginPct = 15)
        val calculatedExtLoss = vm.uiState.value.bundle.pressureDropResult!!.totalExternalDuctAndFittingsPa
        assertTrue(calculatedExtLoss > 150)

        vm.applyPressureDropToPcu()
        assertEquals(
            calculatedExtLoss.toDouble(),
            vm.uiState.value.input.pcuInput.ductworkAndDischargeLossPa,
            0.5
        )
        assertEquals(
            calculatedExtLoss,
            vm.uiState.value.bundle.pcuResult.ductworkAndDischargeLossPa
        )

        vm.applyOptimumSpigotVelocity()
        assertEquals(
            vm.uiState.value.bundle.spigotCalcResult!!.optimumSpigotVelocityMs,
            vm.uiState.value.spigotCalcConfig.targetSpigotVelocityMs,
            0.01
        )
    }

    @Test
    fun `bidirectional duct sizing clamps velocity below grease code floor and logs user interventions`() {
        val vm = HoodCalculatorViewModel()
        // Force a manual velocity below grease transport minimum (e.g. 1.5 m/s) -> must clamp to code min (≥ 5.5 m/s)
        vm.updateDuctSizerConfig(targetVelocityMs = 1.5)
        val clampedState = vm.uiState.value
        val dsClamped = clampedState.bundle.ductSizerResult!!
        assertTrue(
            "Grease velocity must never fall below code minimum",
            clampedState.ductSizerConfig.targetVelocityMs >= dsClamped.codeMinVelocityMs - 0.01
        )
        assertTrue(clampedState.userInterventions.any { it.isCodeClamped && it.section == "Duct Sizing" })

        // Now reverse-drive by manually oversizing circular diameter -> code floor resizes/maintains velocity ≥ codeMin
        vm.updateDuctSizerManualDimensions(
            preferredShape = DuctShape.CIRCULAR,
            circularDiaMm = 1800
        )
        val reversedState = vm.uiState.value
        val dsReversed = reversedState.bundle.ductSizerResult!!
        assertTrue(
            "Actual circular velocity (${dsReversed.circularVelocityMs}) must remain ≥ code min (${dsReversed.codeMinVelocityMs})",
            dsReversed.circularVelocityMs >= dsReversed.codeMinVelocityMs - 0.15
        )
        assertTrue(reversedState.userInterventions.any { it.parameterLabel == "Manual Duct Dimensions" })

        // Thermal Plume CFD populates zones with valid max >= min velocities and temps
        val cfd = reversedState.bundle.thermalPlumeCfd!!
        assertTrue(cfd.zones.isNotEmpty())
        assertTrue(cfd.maxPlumeVelocityMs >= cfd.minPlumeVelocityMs)
        assertTrue(cfd.maxPlumeTempC >= cfd.minPlumeTempC)
        assertTrue(cfd.totalConvectiveLoadKw > 0.0)

        // Discarding resets interventions and restores clean baseline
        vm.discardAndResetToDefaults()
        assertTrue(vm.uiState.value.userInterventions.isEmpty())
    }

    @Test
    fun `edition switching layout view modes and white black gold theme behave properly`() {
        val vm = HoodCalculatorViewModel()
        vm.selectThemeSkin(com.example.ui.theme.AppThemeSkin.WHITE_BLACK_GOLD)
        assertEquals(com.example.ui.theme.AppThemeSkin.WHITE_BLACK_GOLD, vm.uiState.value.themeSkin)

        vm.setWorkspaceViewMode(com.example.domain.WorkspaceViewMode.PAGED_SLIDING)
        assertEquals(com.example.domain.WorkspaceViewMode.PAGED_SLIDING, vm.uiState.value.workspaceViewMode)

        // Switch to USER mode while on PROJECT tab -> automatically redirects away from consultant-only PROJECT tab
        vm.selectTab(AppTab.PROJECT)
        assertEquals(AppTab.PROJECT, vm.uiState.value.selectedTab)
        vm.setExperienceMode(com.example.domain.AppExperienceMode.USER)
        assertEquals(com.example.domain.AppExperienceMode.USER, vm.uiState.value.experienceMode)
        assertEquals(AppTab.STUDIO, vm.uiState.value.selectedTab)

        // Attempt to select CODEX in USER mode stays in STUDIO
        vm.selectTab(AppTab.CODEX)
        assertEquals(AppTab.STUDIO, vm.uiState.value.selectedTab)

        // Switch back to CONSULTANT unlocks PROJECT and CODEX
        vm.setExperienceMode(com.example.domain.AppExperienceMode.CONSULTANT)
        vm.selectTab(AppTab.CODEX)
        assertEquals(AppTab.CODEX, vm.uiState.value.selectedTab)
    }

    @Test
    fun `open sides method auto syncs duct dimensions and royal pearl white theme updates`() {
        val vm = HoodCalculatorViewModel()
        vm.selectThemeSkin(com.example.ui.theme.AppThemeSkin.ROYAL_PEARL_WHITE_GOLD)
        assertEquals(com.example.ui.theme.AppThemeSkin.ROYAL_PEARL_WHITE_GOLD, vm.uiState.value.themeSkin)

        val singleFlow: Double
        vm.selectOpenSidesMethod(com.example.domain.HoodOpenSidesMethod.SINGLE_SIDE_OPEN)
        singleFlow = vm.uiState.value.bundle.primaryResult.flowM3PerHour
        val singleDuctArea = vm.uiState.value.bundle.primaryResult.ductAreaM2

        vm.selectOpenSidesMethod(com.example.domain.HoodOpenSidesMethod.ALL_FOUR_SIDES_OPEN)
        val fourFlow = vm.uiState.value.bundle.primaryResult.flowM3PerHour
        val fourDuctArea = vm.uiState.value.bundle.primaryResult.ductAreaM2
        val sizedRes = vm.uiState.value.bundle.ductSizerResult!!

        assertTrue("4-sides open must increase extraction airflow", fourFlow > singleFlow)
        assertTrue("Auto duct sizing must enlarge duct area as airflow rises", fourDuctArea >= singleDuctArea)
        assertEquals(sizedRes.recommendedRectWidthMm.toDouble(), vm.uiState.value.input.ductWidthMm, 0.1)
        assertEquals(sizedRes.recommendedRectHeightMm.toDouble(), vm.uiState.value.input.ductHeightMm, 0.1)
    }
}


