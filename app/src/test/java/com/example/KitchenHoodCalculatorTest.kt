package com.example

import com.example.domain.APP_CREATOR_NAME
import com.example.domain.CREATOR_BETA_LABEL
import com.example.domain.CREATOR_SAFETY_DISCLAIMER
import com.example.domain.CalculationStandard
import com.example.domain.CookingDuty
import com.example.domain.DuctShape
import com.example.domain.DuctVelocityStatus
import com.example.domain.Dw172EquipmentCategory
import com.example.domain.FuelType
import com.example.domain.GENERAL_REPORT_NOTES
import com.example.domain.HoodCalculationInput
import com.example.domain.HoodTreatmentOption
import com.example.domain.HoodType
import com.example.domain.KitchenAppliance
import com.example.domain.KitchenHoodCalculator
import com.example.domain.KitchenLayoutType
import com.example.domain.dw172EquipmentCatalogue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KitchenHoodCalculatorTest {

    @Test
    fun `creator of beta app is Sham Haris and contractor scopes cover GC MC KEC and BMS`() {
        assertEquals("Sham Haris", APP_CREATOR_NAME)
        assertEquals("Creator of Beta App: Sham Haris", CREATOR_BETA_LABEL)
        val bundle = KitchenHoodCalculator.calculateAll(HoodCalculationInput())
        val codes = bundle.contractorScopes.map { it.tradeCode }
        assertTrue(codes.containsAll(listOf("GC", "MC", "KEC", "BMS / FAS")))
    }

    @Test
    fun `all five standards compute positive m3h cfm and ms metrics`() {
        val input = HoodCalculationInput()
        val bundle = KitchenHoodCalculator.calculateAll(input)

        assertEquals(5, bundle.allStandardResults.size)
        bundle.allStandardResults.forEach { res ->
            assertTrue("${res.standard} m3/h must be > 0", res.flowM3PerHour > 0.0)
            assertTrue("${res.standard} CFM must be > 0", res.flowCfm > 0.0)
            assertTrue("${res.standard} face velocity m/s must be > 0", res.faceVelocityMs > 0.0)
            assertTrue("${res.standard} duct velocity m/s must be > 0", res.ductVelocityMs > 0.0)
            assertEquals(res.flowM3PerHour / 1.6990108, res.flowCfm, 0.5)
        }
    }

    @Test
    fun `astm linear duty matches 300 cfm per ft for medium wall canopy`() {
        val input = HoodCalculationInput(
            selectedStandard = CalculationStandard.ASTM,
            hoodType = HoodType.WALL_CANOPY,
            duty = CookingDuty.MEDIUM,
            fuelType = FuelType.GAS,
            hoodLengthM = 3.048,
            hoodDepthM = 1.2,
            clearanceHeightM = 1.15
        )
        val result = KitchenHoodCalculator.calculateForStandard(input, CalculationStandard.ASTM)
        assertEquals(3000.0, result.flowCfm, 1.0)
        assertEquals(3000.0 * 1.6990108, result.flowM3PerHour, 2.0)
    }

    @Test
    fun `ss53 face velocity matches target face velocity for wall canopy`() {
        val input = HoodCalculationInput(
            selectedStandard = CalculationStandard.SS_53,
            hoodType = HoodType.WALL_CANOPY,
            duty = CookingDuty.HEAVY,
            hoodLengthM = 3.0,
            hoodDepthM = 1.2,
            clearanceHeightM = 0.90
        )
        val result = KitchenHoodCalculator.calculateForStandard(input, CalculationStandard.SS_53)
        assertEquals(5832.0, result.flowM3PerHour, 1.0)
        assertEquals(0.45, result.faceVelocityMs, 0.01)
    }

    @Test
    fun `island canopy requires higher flow than wall canopy under vdi 2052`() {
        val base = HoodCalculationInput(
            selectedStandard = CalculationStandard.VDI_2052,
            hoodType = HoodType.WALL_CANOPY,
            useApplianceSchedule = false,
            manualTotalKw = 80.0
        )
        val wall = KitchenHoodCalculator.calculateForStandard(base, CalculationStandard.VDI_2052)
        val island = KitchenHoodCalculator.calculateForStandard(
            base.copy(hoodType = HoodType.ISLAND_SINGLE),
            CalculationStandard.VDI_2052
        )
        assertTrue(island.flowM3PerHour > wall.flowM3PerHour)
    }

    @Test
    fun `nfpa 96 flags duct velocity below 2_54 ms when duct is oversized`() {
        val input = HoodCalculationInput(
            selectedStandard = CalculationStandard.NFPA_96,
            hoodLengthM = 2.0,
            hoodDepthM = 1.0,
            clearanceHeightM = 0.9,
            duty = CookingDuty.LIGHT,
            ductShape = DuctShape.RECTANGULAR,
            ductWidthMm = 1200.0,
            ductHeightMm = 1000.0
        )
        val result = KitchenHoodCalculator.calculateForStandard(input, CalculationStandard.NFPA_96)
        assertTrue(result.ductVelocityMs < 2.54)
        assertEquals(DuctVelocityStatus.FAIL_NFPA_MIN, result.ductVelocityStatus)
    }

    @Test
    fun `dw172 equipment suggestion flags backshelf over solid fuel and recommends 300mm overhang`() {
        val solidFuelUnit = dw172EquipmentCatalogue().first { it.category == Dw172EquipmentCategory.SOLID_FUEL }
        val input = HoodCalculationInput(
            hoodType = HoodType.BACKSHELF,
            fuelType = FuelType.SOLID_FUEL,
            duty = CookingDuty.EXTRA_HEAVY,
            appliances = listOf(solidFuelUnit)
        )
        val rec = KitchenHoodCalculator.recommendHoodType(input)
        assertEquals(300, rec.recommendedOverhangMm)
        assertNotNull(rec.warningIfMismatch)
        assertTrue(rec.canopyClassTitle.contains("Solid Fuel"))
    }

    @Test
    fun `steam only equipment recommends type ii condensate canopy`() {
        val steamUnit = KitchenAppliance(
            name = "Commercial Pass-Through Dishwasher",
            powerKw = 18.0,
            duty = CookingDuty.LIGHT,
            category = Dw172EquipmentCategory.STEAM_VAPOUR,
            fuelType = FuelType.ELECTRIC,
            isSteamOrVapourOnly = true
        )
        val rec = KitchenHoodCalculator.recommendHoodType(
            HoodCalculationInput(appliances = listOf(steamUnit), fuelType = FuelType.ELECTRIC, duty = CookingDuty.LIGHT)
        )
        assertTrue(rec.canopyClassTitle.contains("Condensate"))
    }

    @Test
    fun `open kitchen supply air enforces lower terminal velocity than boh and dcv calculates idle savings`() {
        val boh = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(kitchenLayout = KitchenLayoutType.BACK_OF_HOUSE, makeUpAirRatio = 0.85)
        )
        val open = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(kitchenLayout = KitchenLayoutType.OPEN_KITCHEN, makeUpAirRatio = 0.90)
        )

        assertTrue(open.supplyAirResult.maxTerminalDiffuserVelocityMs < boh.supplyAirResult.maxTerminalDiffuserVelocityMs)
        assertTrue(open.supplyAirResult.mechanicalSupplyM3h > boh.supplyAirResult.mechanicalSupplyM3h)
        assertTrue(open.dcvResult.enabled)
        assertTrue(open.dcvResult.idleFlowM3h < open.dcvResult.designFlowM3h)
        assertTrue(open.dcvResult.estimatedFanEnergySavingsPercent > 20)
        assertFalse(dw172EquipmentCatalogue().isEmpty())
    }

    @Test
    fun `hood dimensions auto calculate from equipment dimensions and dw172 overhang`() {
        val fryer = KitchenAppliance(
            name = "Deep Fat Fryer",
            powerKw = 18.0,
            lengthMm = 700.0,
            depthMm = 850.0,
            quantity = 1,
            duty = CookingDuty.MEDIUM,
            fuelType = FuelType.GAS
        )
        val range = KitchenAppliance(
            name = "6-Burner Range",
            powerKw = 32.0,
            lengthMm = 900.0,
            depthMm = 850.0,
            quantity = 1,
            duty = CookingDuty.MEDIUM,
            fuelType = FuelType.GAS
        )

        // Wall canopy: length = (700+900) + 2*150 = 1900 mm (1.9 m); depth = 850 + 150 = 1000 mm (1.0 m)
        val wallBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.WALL_CANOPY,
                autoSizeHoodFromEquipment = true,
                appliances = listOf(fryer, range)
            )
        )
        assertEquals(1.90, wallBundle.effectiveInput.hoodLengthM, 0.01)
        assertEquals(1.00, wallBundle.effectiveInput.hoodDepthM, 0.01)
        assertEquals(150, wallBundle.hoodRecommendation.recommendedOverhangMm)

        // Single Island canopy: depth adds 2*150 mm = 1150 mm (1.15 m)
        val islandBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.ISLAND_SINGLE,
                autoSizeHoodFromEquipment = true,
                appliances = listOf(fryer, range)
            )
        )
        assertEquals(1.90, islandBundle.effectiveInput.hoodLengthM, 0.01)
        assertEquals(1.15, islandBundle.effectiveInput.hoodDepthM, 0.01)
    }

    @Test
    fun `creator safety disclaimer and mandatory general report notes are properly populated`() {
        assertTrue(CREATOR_SAFETY_DISCLAIMER.contains("Sham Haris"))
        assertTrue(CREATOR_SAFETY_DISCLAIMER.contains("Authority Having Jurisdiction"))
        assertEquals(3, GENERAL_REPORT_NOTES.size)
        assertEquals(
            "Use the Project Hub Print PDF, Export PDF, or Export Excel (.xlsx) controls to generate print-ready engineering documentation.",
            GENERAL_REPORT_NOTES[0]
        )
        assertTrue(
            GENERAL_REPORT_NOTES[1].contains("intended solely for general information and educational purposes")
        )
        assertTrue(
            GENERAL_REPORT_NOTES[2].contains("not intended in any way as engineering advice or service")
        )
    }

    @Test
    fun `dishwasher suggests condensate hood and ventilated ceiling scales all five standards`() {
        val dishwasher = dw172EquipmentCatalogue().first { it.name.contains("Dishwasher") }
        val dishwasherBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.CONDENSATE_HOOD,
                appliances = listOf(dishwasher),
                fuelType = FuelType.ELECTRIC,
                duty = CookingDuty.LIGHT
            )
        )
        assertEquals(HoodType.CONDENSATE_HOOD, dishwasherBundle.hoodRecommendation.suggestedHoodType)
        assertEquals(200, dishwasherBundle.hoodRecommendation.recommendedOverhangMm)
        assertTrue(dishwasherBundle.hoodRecommendation.canopyClassTitle.contains("Condensate"))
        assertEquals(5, dishwasherBundle.allStandardResults.size)

        val ceilingBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.VENTILATED_CEILING,
                clearanceHeightM = 1.65
            )
        )
        assertEquals(5, ceilingBundle.allStandardResults.size)
        ceilingBundle.allStandardResults.forEach { res ->
            assertTrue("${res.standard} ceiling flow must be > 0", res.flowM3PerHour > 0.0)
        }
    }

    @Test
    fun `regulatory notes and contractor dos and donts cover all trades and standards`() {
        val bundle = KitchenHoodCalculator.calculateAll(HoodCalculationInput())
        assertTrue(bundle.generalRegulatoryNotes.isNotEmpty())
        val joinedNotes = bundle.generalRegulatoryNotes.joinToString(" ")
        listOf("DW172", "ASHRAE", "ASTM", "NFPA 96", "IMC", "UL", "NSF").forEach { std ->
            assertTrue("Regulatory notes must mention $std", joinedNotes.contains(std))
        }

        val codes = bundle.contractorDosAndDonts.map { it.tradeCode }
        assertTrue(codes.containsAll(listOf("GC", "MC", "KEC", "BMS / FAS", "MEP-OTHER")))
        bundle.contractorDosAndDonts.forEach { guide ->
            assertTrue("${guide.tradeCode} must have DO items", guide.dos.isNotEmpty())
            assertTrue("${guide.tradeCode} must have DON'T items", guide.donts.isNotEmpty())
        }
    }

    @Test
    fun `ventilated ceiling height drives clearance height and extraction airflow`() {
        val lowCeiling = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.VENTILATED_CEILING,
                ventilatedCeilingHeightM = 2.30
            )
        )
        val highCeiling = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.VENTILATED_CEILING,
                ventilatedCeilingHeightM = 3.40
            )
        )
        assertEquals(1.40, lowCeiling.effectiveInput.clearanceHeightM, 0.01)
        assertEquals(2.50, highCeiling.effectiveInput.clearanceHeightM, 0.01)
        assertTrue(highCeiling.primaryResult.flowM3PerHour > lowCeiling.primaryResult.flowM3PerHour)
    }

    @Test
    fun `treatment options enforce water mist exclusively for solid fuel and lock condensate hood`() {
        assertEquals(8, HoodTreatmentOption.entries.size)

        val solidFuelInput = HoodCalculationInput(
            hoodType = HoodType.WALL_CANOPY,
            fuelType = FuelType.SOLID_FUEL,
            duty = CookingDuty.EXTRA_HEAVY,
            treatmentOption = HoodTreatmentOption.UVC
        )
        assertEquals(listOf(HoodTreatmentOption.WATER_MIST), KitchenHoodCalculator.allowedTreatmentOptions(solidFuelInput))
        val solidBundle = KitchenHoodCalculator.calculateAll(solidFuelInput)
        assertEquals(HoodTreatmentOption.WATER_MIST, solidBundle.effectiveInput.treatmentOption)

        val gasInput = HoodCalculationInput(
            hoodType = HoodType.WALL_CANOPY,
            fuelType = FuelType.GAS,
            duty = CookingDuty.MEDIUM,
            treatmentOption = HoodTreatmentOption.WATER_MIST
        )
        val gasAllowed = KitchenHoodCalculator.allowedTreatmentOptions(gasInput)
        assertEquals(7, gasAllowed.size)
        assertFalse(gasAllowed.contains(HoodTreatmentOption.WATER_MIST))
        val gasBundle = KitchenHoodCalculator.calculateAll(gasInput)
        assertEquals(HoodTreatmentOption.NO_OPTION, gasBundle.effectiveInput.treatmentOption)

        val condensateInput = HoodCalculationInput(
            hoodType = HoodType.CONDENSATE_HOOD,
            treatmentOption = HoodTreatmentOption.UVC_WATER_WASH_MISTY,
            appliances = listOf(dw172EquipmentCatalogue().first { it.isDishwasherEquipment })
        )
        assertEquals(listOf(HoodTreatmentOption.NO_OPTION), KitchenHoodCalculator.allowedTreatmentOptions(condensateInput))
        assertEquals(HoodTreatmentOption.NO_OPTION, KitchenHoodCalculator.calculateAll(condensateInput).effectiveInput.treatmentOption)
    }

    @Test
    fun `supply through hood calculates optimum flow based on hood dimensions`() {
        val smallHood = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                useApplianceSchedule = false,
                autoSizeHoodFromEquipment = false,
                hoodLengthM = 2.0,
                hoodDepthM = 1.0,
                supplyThroughHood = true
            )
        )
        val largeHood = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                useApplianceSchedule = false,
                autoSizeHoodFromEquipment = false,
                hoodLengthM = 4.5,
                hoodDepthM = 1.3,
                supplyThroughHood = true
            )
        )

        assertTrue(smallHood.supplyAirResult.supplyThroughHood)
        assertTrue(smallHood.supplyAirResult.hoodIntegratedSupplyM3h > 0.0)
        assertTrue(smallHood.supplyAirResult.hoodIntegratedSupplyCfm > 0.0)
        assertTrue(largeHood.supplyAirResult.hoodIntegratedSupplyM3h > smallHood.supplyAirResult.hoodIntegratedSupplyM3h)
        assertEquals(
            largeHood.supplyAirResult.mechanicalSupplyM3h,
            largeHood.supplyAirResult.hoodIntegratedSupplyM3h + largeHood.supplyAirResult.roomDiffuserRemainingSupplyM3h,
            1.0
        )
    }

    @Test
    fun `hood pressure drop automatically maps exact pa values for all eight treatment options`() {
        val expectedPa = mapOf(
            HoodTreatmentOption.NO_OPTION to 120,
            HoodTreatmentOption.UVC to 200,
            HoodTreatmentOption.WATER_MIST to 400,
            HoodTreatmentOption.WATER_WASH to 400,
            HoodTreatmentOption.UVC_MISTY_COMBINED to 480,
            HoodTreatmentOption.UVC_WATER_WASH to 480,
            HoodTreatmentOption.WATER_WASH_MISTY to 480,
            HoodTreatmentOption.UVC_WATER_WASH_MISTY to 480
        )
        expectedPa.forEach { (option, pa) ->
            assertEquals(pa, option.pressureDropPa)
            val input = if (option == HoodTreatmentOption.WATER_MIST) {
                HoodCalculationInput(
                    fuelType = FuelType.SOLID_FUEL,
                    duty = CookingDuty.EXTRA_HEAVY,
                    treatmentOption = option
                )
            } else {
                HoodCalculationInput(
                    fuelType = FuelType.GAS,
                    duty = CookingDuty.MEDIUM,
                    treatmentOption = option
                )
            }
            val bundle = KitchenHoodCalculator.calculateAll(input)
            assertEquals("Hood ΔP mismatch for $option", pa, bundle.hoodPressureDropPa)
            assertEquals("PCU hood ΔP mismatch for $option", pa, bundle.pcuResult.hoodPressureDropPa)
        }
    }

    @Test
    fun `spigot sizer computes circular and rectangular exhaust and supply spigots with velocity limits`() {
        val bundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                kitchenLayout = KitchenLayoutType.OPEN_KITCHEN,
                supplyThroughHood = true
            )
        )
        val spigots = bundle.spigotSizing

        assertTrue(spigots.exhaustSpigotCount >= 1)
        assertTrue(spigots.exhaustCircularDiameterMm >= 150)
        assertTrue(spigots.exhaustCircularVelocityMs > 0.0)
        assertTrue(spigots.exhaustRectWidthMm >= 150)
        assertTrue(spigots.exhaustRectHeightMm >= 150)
        assertTrue(spigots.exhaustRectVelocityMs > 0.0)
        assertEquals(6.5, spigots.optimumExhaustSpigotVelocityMs, 0.01)
        assertEquals(8.5, spigots.maxMainExhaustDuctVelocityMs, 0.01)
        assertTrue(spigots.exhaustHoodDimensionFitOk)

        assertTrue(spigots.supplySpigotCount >= 1)
        assertTrue(spigots.supplyCircularDiameterMm >= 150)
        assertTrue(spigots.supplyCircularVelocityMs > 0.0)
        assertTrue(spigots.supplyRectWidthMm >= 150)
        assertTrue(spigots.supplyRectHeightMm >= 150)
        assertEquals(4.5, spigots.optimumSupplySpigotVelocityMs, 0.01)
        assertEquals(6.5, spigots.maxMainSupplyDuctVelocityMs, 0.01)
    }

    @Test
    fun `pcu selector and sizer computes multi-hood flow esp tsp filtration stages and vfd sizing`() {
        val baseInput = HoodCalculationInput(
            treatmentOption = HoodTreatmentOption.UVC_WATER_WASH, // 480 Pa
            pcuInput = com.example.domain.PcuInput(
                numberOfHoodsConnected = 3,
                autoTotalFlowFromHoods = true,
                autoCalculateExternalStaticPressure = true,
                ductworkAndDischargeLossPa = 220.0,
                preFilter = com.example.domain.PreFilterType.WASHABLE, // 65 Pa
                bagFilterEnabled = true, // 180 Pa
                uvcFilterEnabled = true, // 45 Pa
                espEnabled = true, // 130 Pa
                hepaFilterEnabled = true, // 260 Pa
                carbonFilter = com.example.domain.CarbonFilterType.V_BANK_BOX, // 190 Pa
                fanEnabled = true,
                fanType = com.example.domain.PcuFanType.BACKWARD_CURVED_PLUG,
                vfdEnabled = true
            )
        )
        val bundle = KitchenHoodCalculator.calculateAll(baseInput)
        val pcu = bundle.pcuResult

        assertEquals(3, pcu.numberOfHoodsConnected)
        assertEquals(bundle.primaryResult.flowM3PerHour * 3.0, pcu.totalExtractionFlowM3h, 1.0)
        assertEquals(480, pcu.hoodPressureDropPa)
        assertEquals(480 + 220, pcu.externalStaticPressurePa)
        // Internal = 65 + 180 + 45 + 130 + 260 + 190 + 60 (casing) = 930 Pa
        assertEquals(930, pcu.pcuInternalStaticPressurePa)
        assertEquals(700 + 930, pcu.totalStaticPressurePa)
        assertTrue(pcu.recommendedMotorKw > 0.0)
        assertEquals(pcu.recommendedMotorKw, pcu.recommendedVfdKw, 0.01)

        // Switching to Cylindrical Carbon (+60 Pa, +300 mm) & Disposable Pre-Filter (+45 Pa) increases TSP and length
        val cylindricalBundle = KitchenHoodCalculator.calculateAll(
            baseInput.copy(
                pcuInput = baseInput.pcuInput.copy(
                    preFilter = com.example.domain.PreFilterType.DISPOSABLE,
                    carbonFilter = com.example.domain.CarbonFilterType.CYLINDRICAL
                )
            )
        )
        assertEquals(930 + 45 + 60, cylindricalBundle.pcuResult.pcuInternalStaticPressurePa)
        assertEquals(pcu.cabinetLengthMm + 300, cylindricalBundle.pcuResult.cabinetLengthMm)
    }

    @Test
    fun `all thirty seven country jurisdictions compute valid flows and cite required codes`() {
        assertEquals(37, com.example.domain.CountryJurisdiction.entries.size)
        val input = HoodCalculationInput()
        val bundle = KitchenHoodCalculator.calculateAll(input)
        assertEquals(37, bundle.allCountryResults.size)

        val expectedKeywords = mapOf(
            com.example.domain.CountryJurisdiction.UNITED_STATES to listOf("IMC", "ASHRAE Standard 154", "NFPA 96", "ASHRAE 62.1 / 90.1"),
            com.example.domain.CountryJurisdiction.CANADA to listOf("National Building Code of Canada", "ASHRAE 154", "ASHRAE 62.1", "NFPA 96"),
            com.example.domain.CountryJurisdiction.CHINA to listOf("GB 50736", "GB 17713"),
            com.example.domain.CountryJurisdiction.RUSSIA to listOf("SP 60.13330"),
            com.example.domain.CountryJurisdiction.INDIA to listOf("National Building Code of India", "IS 3103", "IS 18271"),
            com.example.domain.CountryJurisdiction.BRAZIL to listOf("ABNT NBR 16401", "ABNT NBR 17037"),
            com.example.domain.CountryJurisdiction.EUROPEAN_UNION to listOf("EN 16282", "2026"),
            com.example.domain.CountryJurisdiction.SOUTH_AFRICA to listOf("SANS 10400", "Part O", "Part T", "SANS 1850", "NFPA 96"),
            com.example.domain.CountryJurisdiction.KENYA_EAST_AFRICA to listOf("NFPA 96", "ASHRAE", "DW/172"),
            com.example.domain.CountryJurisdiction.OTHER_AFRICA to listOf("NFPA 96", "ASHRAE 154", "EN 16282", "DW/172"),
            com.example.domain.CountryJurisdiction.GCC to listOf("UAE Fire & Life Safety Code", "SBC 501", "QCDD", "NFPA 96", "DW/172"),
            com.example.domain.CountryJurisdiction.UNITED_KINGDOM to listOf("BESA DW/172", "2018", "BS 6173", "TR/19"),
            com.example.domain.CountryJurisdiction.AUSTRALIA to listOf("NCC", "AS 1668.2-2024", "AS 1668.1-2015"),
            com.example.domain.CountryJurisdiction.NEW_ZEALAND to listOf("NZBC Clause G4", "C1–C6", "AS 1668.2", "AS 1668.1"),
            com.example.domain.CountryJurisdiction.SINGAPORE to listOf("SS 553:2016", "SCDF Fire Code 2023"),
            com.example.domain.CountryJurisdiction.GERMANY to listOf("VDI 2052", "DIN EN 16282", "DIN 18869", "ASR A3.6", "MLüAR"),
            com.example.domain.CountryJurisdiction.FRANCE to listOf("ERP", "GC 1", "GC 22", "NF EN 16282", "RSDT"),
            com.example.domain.CountryJurisdiction.ITALY to listOf("DM 12/04/1996", "DM 08/11/2019", "UNI 10339", "UNI EN 16282"),
            com.example.domain.CountryJurisdiction.SPAIN to listOf("CTE DB-SI", "RITE", "UNE-EN 16282", "UNE 100165"),
            com.example.domain.CountryJurisdiction.NETHERLANDS to listOf("Bbl", "NEN-EN 16282", "ISSO-publicatie 55", "WBDBO"),
            com.example.domain.CountryJurisdiction.SWITZERLAND to listOf("VKF", "24-15", "SIA 382/1", "SN EN 16282", "SUVA"),
            com.example.domain.CountryJurisdiction.NORDICS to listOf("BBR", "TEK17", "BR18", "AMA VVS", "EN 16282"),
            com.example.domain.CountryJurisdiction.TURKEY to listOf("Turkish Fire Protection Regulation §57", "TS EN 16282"),
            com.example.domain.CountryJurisdiction.JAPAN to listOf("Building Standards Act", "SHASE-S 102", "Shōbōhō"),
            com.example.domain.CountryJurisdiction.SOUTH_KOREA to listOf("KOSHA", "NFPC 101"),
            com.example.domain.CountryJurisdiction.HONG_KONG to listOf("Cap. 123F", "FSD COP", "FEHD Cap. 132X", "EPD"),
            com.example.domain.CountryJurisdiction.TAIWAN to listOf("Building Technical Regulations", "CNS", "EPA Catering"),
            com.example.domain.CountryJurisdiction.MALAYSIA to listOf("UBBL 1984", "MS 1525", "Bomba"),
            com.example.domain.CountryJurisdiction.INDONESIA to listOf("SNI 03-6572-2001", "Permen PUPR", "NFPA 96"),
            com.example.domain.CountryJurisdiction.THAILAND to listOf("EIT Standard", "Ministerial Reg. No. 39", "NFPA 96"),
            com.example.domain.CountryJurisdiction.PHILIPPINES to listOf("RA 9514", "10.2.7.5", "PMEC", "NFPA 96"),
            com.example.domain.CountryJurisdiction.VIETNAM to listOf("QCVN 06:2022/BXD", "TCVN 5687:2024"),
            com.example.domain.CountryJurisdiction.MEXICO to listOf("CDMX NTC", "NOM-002-STPS", "ASHRAE 154"),
            com.example.domain.CountryJurisdiction.CHILE_ANDEAN to listOf("OGUC", "SEC DS 66", "NSR-10", "RNE"),
            com.example.domain.CountryJurisdiction.EGYPT_LEVANT to listOf("ECP 304", "Civil Defence", "NFPA 96"),
            com.example.domain.CountryJurisdiction.ISRAEL to listOf("TI 1001 Part 6", "NFPA 96"),
            com.example.domain.CountryJurisdiction.PAKISTAN to listOf("Building Code of Pakistan", "PEC", "NFPA 96")
        )

        bundle.allCountryResults.forEach { res ->
            assertTrue("${res.jurisdiction} flow m3/h must be > 0", res.flowM3PerHour > 0.0)
            assertEquals(res.flowM3PerHour / 1.6990108, res.flowCfm, 0.5)
            assertTrue("${res.jurisdiction} duct velocity must be > 0", res.ductVelocityMs > 0.0)
            assertTrue("${res.jurisdiction} regulatory notes must be non-empty", res.regulatoryNotes.isNotEmpty())
            val keywords = expectedKeywords.getValue(res.jurisdiction)
            keywords.forEach { kw ->
                assertTrue(
                    "${res.jurisdiction} governing codes '${res.jurisdiction.governingCodes}' must contain '$kw'",
                    res.jurisdiction.governingCodes.contains(kw)
                )
            }
        }
    }

    @Test
    fun `excel workbook generator outputs valid xlsx with country dropdown and metric imperial toggle`() {
        val input = HoodCalculationInput(
            selectedCountry = com.example.domain.CountryJurisdiction.GCC,
            unitSystem = com.example.domain.DimensionUnitSystem.IMPERIAL
        )
        val bundle = KitchenHoodCalculator.calculateAll(input)
        val bytesOut = java.io.ByteArrayOutputStream()
        com.example.report.ExcelWorkbookGenerator.writeWorkbookToStream(bundle, bytesOut)
        val xlsxBytes = bytesOut.toByteArray()
        assertTrue("Generated xlsx must be non-empty", xlsxBytes.size > 4000)

        val entries = mutableMapOf<String, String>()
        java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(xlsxBytes)).use { zin ->
            var entry = zin.nextEntry
            while (entry != null) {
                entries[entry.name] = zin.readBytes().toString(Charsets.UTF_8)
                zin.closeEntry()
                entry = zin.nextEntry
            }
        }

        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet2.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet3.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet4.xml"))

        val sheet1 = entries.getValue("xl/worksheets/sheet1.xml")
        assertTrue("Sheet1 must contain DataValidation dropdowns", sheet1.contains("<dataValidations"))
        assertTrue("Sheet1 must include Metric,Imperial dropdown", sheet1.contains("\"Metric,Imperial\""))
        assertTrue("Sheet1 must include Country dropdown list range for 37 countries", sheet1.contains("\$AA\$5:\$AA\$41"))
        assertTrue("Sheet1 must emit final hidden country cell AA41", sheet1.contains("r=\"AA41\"") && sheet1.contains(">Pakistan<"))
        assertTrue("Sheet1 must include INDEX/MATCH country lookup", sheet1.contains("INDEX('Country Cross-Comparison'"))
        assertTrue("Sheet1 must reflect active Imperial selection", sheet1.contains(">Imperial<"))

        val sheet2 = entries.getValue("xl/worksheets/sheet2.xml")
        com.example.domain.CountryJurisdiction.entries.forEach { country ->
            assertTrue("Sheet2 cross-comparison must contain ${country.countryName}", sheet2.contains(country.countryName.replace("&", "&amp;")))
        }
        assertTrue("Sheet1 must include Weather lookup on Sheet2 S column", sheet1.contains("'Country Cross-Comparison'!\$S\$5:\$S\$41"))
        assertTrue("Sheet2 must include Untreated Hood Verdict header", sheet2.contains("Untreated Hood Verdict"))
    }

    @Test
    fun `country weather profiles govern supply air strategy and safe untreated hood induction limits`() {
        val ukBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(selectedCountry = com.example.domain.CountryJurisdiction.UNITED_KINGDOM)
        )
        assertEquals(
            com.example.domain.UntreatedInductionVerdict.SUITABLE_WITH_CONTROLS,
            ukBundle.supplyAirResult.untreatedInductionVerdict
        )
        assertEquals(22, ukBundle.supplyAirResult.maxSafeUntreatedInductionPct)
        assertTrue(ukBundle.supplyAirResult.recommendedSafeInductionM3h > 0.0)
        assertTrue(ukBundle.supplyAirResult.recommendedConditionedChefZoneM3h > ukBundle.supplyAirResult.recommendedSafeInductionM3h)

        val gccBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                selectedCountry = com.example.domain.CountryJurisdiction.GCC,
                supplyThroughHood = true
            )
        )
        assertEquals(
            com.example.domain.UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
            gccBundle.supplyAirResult.untreatedInductionVerdict
        )
        assertEquals(10, gccBundle.supplyAirResult.maxSafeUntreatedInductionPct)
        assertTrue(gccBundle.supplyAirResult.exceedsSafeUntreatedInductionLimit)

        val singaporeBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(selectedCountry = com.example.domain.CountryJurisdiction.SINGAPORE)
        )
        assertEquals(
            com.example.domain.UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
            singaporeBundle.supplyAirResult.untreatedInductionVerdict
        )
        assertEquals(10, singaporeBundle.supplyAirResult.maxSafeUntreatedInductionPct)

        val canadaBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(selectedCountry = com.example.domain.CountryJurisdiction.CANADA)
        )
        assertEquals(
            com.example.domain.UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY,
            canadaBundle.supplyAirResult.untreatedInductionVerdict
        )

        val solidFuelBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                selectedCountry = com.example.domain.CountryJurisdiction.UNITED_KINGDOM,
                fuelType = FuelType.SOLID_FUEL,
                duty = CookingDuty.EXTRA_HEAVY,
                supplyThroughHood = true
            )
        )
        assertEquals(
            com.example.domain.UntreatedInductionVerdict.NOT_PERMITTED_APPLIANCE,
            solidFuelBundle.supplyAirResult.untreatedInductionVerdict
        )
        assertEquals(0, solidFuelBundle.supplyAirResult.maxSafeUntreatedInductionPct)
        assertEquals(0.0, solidFuelBundle.supplyAirResult.recommendedSafeInductionM3h, 0.01)
        assertTrue(solidFuelBundle.supplyAirResult.exceedsSafeUntreatedInductionLimit)

        com.example.domain.CountryJurisdiction.entries.forEach { country ->
            val res = KitchenHoodCalculator.calculateAll(
                HoodCalculationInput(selectedCountry = country)
            ).supplyAirResult
            assertTrue("$country climateZoneTitle non-empty", res.climateZoneTitle.isNotBlank())
            assertTrue("$country typicalWeatherRange non-empty", res.typicalWeatherRange.isNotBlank())
            assertTrue("$country countrySupplyAirStrategy non-empty", res.countrySupplyAirStrategy.isNotBlank())
            assertTrue("$country intakeFiltrationSpec non-empty", res.intakeFiltrationSpec.isNotBlank())
            assertTrue("$country chefComfortAndSafetyGuidance non-empty", res.chefComfortAndSafetyGuidance.isNotEmpty())
        }
    }

    @Test
    fun `country specific special equipment applies max coefficient across all standards and countries`() {
        val cat = dw172EquipmentCatalogue()
        val chappathi = cat.first { it.name.contains("Chappathi", ignoreCase = true) }
        val woodSmoker = cat.first { it.name.contains("Wood-Fired Smoker", ignoreCase = true) }
        val rotaryBbq = cat.first { it.name.contains("Chain Rotary Barbeque", ignoreCase = true) }
        val charcoalShawarma = cat.first { it.name.contains("Shawarma", ignoreCase = true) }

        assertEquals(1.40, chappathi.airflowCoefficient, 0.001)
        assertEquals(1.60, woodSmoker.airflowCoefficient, 0.001)
        assertEquals(1.55, rotaryBbq.airflowCoefficient, 0.001)
        assertEquals(1.55, charcoalShawarma.airflowCoefficient, 0.001)

        val rangeBase = cat.first { it.name.contains("6-Burner Gas Open Top Range") }
        val singleChappathiBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(appliances = listOf(rangeBase, chappathi))
        )
        assertEquals(1.40, singleChappathiBundle.primaryResult.maxEquipmentCoefficient, 0.001)
        assertEquals(chappathi.name, singleChappathiBundle.primaryResult.governingCoefficientEquipment)
        singleChappathiBundle.allStandardResults.forEach { res ->
            assertEquals(1.40, res.maxEquipmentCoefficient, 0.001)
            assertEquals(res.baseFlowBeforeCoefficientM3h * 1.40, res.flowM3PerHour, 1.0)
        }

        // Adding 1.60x Wood Smoker alongside 1.40x Chappathi governs at max (1.60x)
        val combinedBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(appliances = listOf(chappathi, woodSmoker))
        )
        assertEquals(1.60, combinedBundle.primaryResult.maxEquipmentCoefficient, 0.001)
        assertEquals(woodSmoker.name, combinedBundle.primaryResult.governingCoefficientEquipment)
        assertTrue(combinedBundle.primaryResult.flowM3PerHour > singleChappathiBundle.primaryResult.flowM3PerHour)
    }

    @Test
    fun `high pressure steam pot tray and trolley washers populate zero spillage guidance and excel sheet`() {
        val cat = dw172EquipmentCatalogue()
        val potWasher = cat.first { it.name.contains("Pot & Utensil Washer", ignoreCase = true) }
        val trayWasher = cat.first { it.name.contains("Tray Washer", ignoreCase = true) }
        val trolleyWasher = cat.first { it.name.contains("Trolley / Cart Washer", ignoreCase = true) }

        assertTrue(potWasher.isDishwasherEquipment && potWasher.highPressureSteam)
        assertTrue(trayWasher.isDishwasherEquipment && trayWasher.highPressureSteam)
        assertTrue(trolleyWasher.isDishwasherEquipment && trolleyWasher.highPressureSteam)

        val potBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.CONDENSATE_HOOD,
                appliances = listOf(potWasher),
                fuelType = FuelType.ELECTRIC,
                duty = CookingDuty.LIGHT
            )
        )
        assertEquals(350, potBundle.hoodRecommendation.recommendedOverhangMm)
        assertTrue(potBundle.steamCaptureGuidance.hasAnyWarewasherOrSteam)
        assertTrue(potBundle.steamCaptureGuidance.hasHighPressureSteam)
        assertTrue(potBundle.steamCaptureGuidance.engineeringAssumptions.isNotEmpty())
        assertTrue(potBundle.steamCaptureGuidance.zeroSpillageSuggestions.isNotEmpty())

        val trolleyBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.CONDENSATE_HOOD,
                appliances = listOf(trolleyWasher),
                fuelType = FuelType.ELECTRIC,
                duty = CookingDuty.LIGHT
            )
        )
        assertEquals(400, trolleyBundle.hoodRecommendation.recommendedOverhangMm)
        assertEquals(1.60, trolleyBundle.primaryResult.maxEquipmentCoefficient, 0.001)
        assertEquals(0.55, trolleyBundle.steamCaptureGuidance.recommendedFaceVelocityMs, 0.01)

        val bytesOut = java.io.ByteArrayOutputStream()
        com.example.report.ExcelWorkbookGenerator.writeWorkbookToStream(trolleyBundle, bytesOut)
        val entries = mutableMapOf<String, String>()
        java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(bytesOut.toByteArray())).use { zin ->
            var entry = zin.nextEntry
            while (entry != null) {
                entries[entry.name] = zin.readBytes().toString(Charsets.UTF_8)
                zin.closeEntry()
                entry = zin.nextEntry
            }
        }
        val sheet3 = entries.getValue("xl/worksheets/sheet3.xml")
        assertTrue(sheet3.contains("GOVERNING MAX EQUIPMENT COEFFICIENT"))
        assertTrue(sheet3.contains("HIGH-PRESSURE STEAM WAREWASHING ASSUMPTIONS"))
    }

    @Test
    fun `engineering reference data covers hoods marine us eu standards and flight catering hubs`() {
        val hoodSpecs = com.example.domain.EngineeringReferenceData.hoodSystemSpecs
        assertEquals(HoodType.entries.size, hoodSpecs.size)
        assertTrue(hoodSpecs.any { it.hoodType == HoodType.VENTILATED_CEILING })
        assertTrue(hoodSpecs.any { it.hoodType == HoodType.CONDENSATE_HOOD })

        val marineRegs = com.example.domain.EngineeringReferenceData.marineUsAndEuropeRegulations
        val marineJoined = marineRegs.joinToString(" ") {
            it.codeTitle + " " + it.region + " " + it.scopeAndRequirements.joinToString(" ")
        }
        listOf("SOLAS", "A-60", "USPHS", "VSP", "USCG", "46 CFR", "NFPA 301", "UL 300", "MED", "EN 16282", "DNV").forEach { kw ->
            assertTrue("Marine codes must include $kw", marineJoined.contains(kw))
        }

        val marineSpecsJoined = com.example.domain.EngineeringReferenceData.marineGalleyTechnicalSpecs
            .joinToString(" ") { it.categoryTitle + " " + it.specs.joinToString(" ") }
        assertTrue(marineSpecsJoined.contains("316L"))
        assertTrue(marineSpecsJoined.contains("0.45–0.65 m/s"))
        assertTrue(com.example.domain.EngineeringReferenceData.marineGalleyEquipmentList.size >= 6)

        val flightBlocks = com.example.domain.EngineeringReferenceData.flightCateringSystemBlocks
        val flightJoined = flightBlocks.joinToString(" ") {
            it.systemTitle + " " + it.subtitle + " " + it.technicalSpecs.joinToString(" ")
        }
        listOf("EKFC", "Ventilated Ceiling", "Atlas", "Trolley", "Dishwashers", "ISO 22000").forEach { kw ->
            assertTrue("Flight catering specs must include $kw", flightJoined.contains(kw))
        }
        assertTrue(com.example.domain.EngineeringReferenceData.flightCateringEquipmentList.size >= 8)

        val cat = dw172EquipmentCatalogue()
        val marineRange = cat.first { it.name.contains("Marine Galley Storm-Rail Induction Range") }
        val flightTrolley = cat.first { it.name.contains("Flight Catering Atlas Trolley Cart Washer Tunnel") }
        assertEquals(1.15, marineRange.airflowCoefficient, 0.001)
        assertEquals(1.70, flightTrolley.airflowCoefficient, 0.001)
        assertTrue(flightTrolley.isDishwasherEquipment && flightTrolley.highPressureSteam)
    }

    @Test
    fun `facility sector selector returns complete commercial marine and flight catering codes`() {
        assertEquals(4, com.example.domain.FacilitySector.entries.size)

        val commercialCodes = com.example.domain.EngineeringReferenceData.codesForSector(
            com.example.domain.FacilitySector.COMMERCIAL_KITCHEN
        )
        val commercialJoined = commercialCodes.joinToString(" ") {
            it.codeTitle + " " + it.scopeAndRequirements.joinToString(" ")
        }
        listOf("DW/172", "ASHRAE", "IMC", "NFPA 96", "EN 16282", "VDI 2052", "ASTM", "SS 53", "UL 710", "NSF").forEach { kw ->
            assertTrue("Commercial codes must include $kw", commercialJoined.contains(kw))
        }

        val marineCodes = com.example.domain.EngineeringReferenceData.codesForSector(
            com.example.domain.FacilitySector.MARINE_GALLEY
        )
        val marineJoined = marineCodes.joinToString(" ") {
            it.codeTitle + " " + it.scopeAndRequirements.joinToString(" ")
        }
        listOf("SOLAS", "USCG", "VSP", "MED").forEach { kw ->
            assertTrue("Marine codes must include $kw", marineJoined.contains(kw))
        }

        val flightCodes = com.example.domain.EngineeringReferenceData.codesForSector(
            com.example.domain.FacilitySector.FLIGHT_CATERING
        )
        val flightJoined = flightCodes.joinToString(" ") {
            it.codeTitle + " " + it.scopeAndRequirements.joinToString(" ")
        }
        listOf("ISO 22000", "DW/172", "IMC", "FAHU").forEach { kw ->
            assertTrue("Flight catering codes must include $kw", flightJoined.contains(kw))
        }

        val allCodes = com.example.domain.EngineeringReferenceData.codesForSector(
            com.example.domain.FacilitySector.ALL_FACILITIES
        )
        assertEquals(commercialCodes.size + marineCodes.size + flightCodes.size, allCodes.size)
    }

    @Test
    fun `ventilation design step-by-step guide includes facilities diffusers and doors with pros cons dos and donts`() {
        val steps = com.example.domain.VentilationDesignGuideData.stepByStepDesignWorkflow
        assertEquals(8, steps.size)
        steps.forEachIndexed { index, step ->
            assertEquals(index + 1, step.stepNumber)
            assertTrue(step.keyActions.isNotEmpty())
            assertTrue(step.dos.isNotEmpty())
            assertTrue(step.donts.isNotEmpty())
        }

        val playbooks = com.example.domain.VentilationDesignGuideData.facilityPlaybooks
        val playbookTitles = playbooks.joinToString(" ") { it.title }
        listOf("Hotels", "Central Production", "Dark / Cloud", "Marine Galley", "Flight Catering").forEach { kw ->
            assertTrue("Facility playbooks must cover $kw", playbookTitles.contains(kw))
        }

        val diffusers = com.example.domain.VentilationDesignGuideData.supplyDiffuserGuides
        assertTrue(diffusers.size >= 5)
        val diffuserText = diffusers.joinToString(" ") { it.title + " " + it.summarySpec }
        assertTrue(diffuserText.contains("Perforated Ceiling Laminar"))
        assertTrue(diffuserText.contains("Displacement"))
        assertTrue(diffuserText.contains("Swirl"))

        val doors = com.example.domain.VentilationDesignGuideData.doorsAndEnvelopeGuides
        assertTrue(doors.size >= 5)
        val doorsText = doors.joinToString(" ") { it.title }
        assertTrue(doorsText.contains("Fire-Rated Doors"))
        assertTrue(doorsText.contains("Pass-Through"))
        assertTrue(doorsText.contains("Air Curtains"))

        (playbooks + diffusers + doors).forEach { item ->
            assertTrue("${item.title} must have pros", item.pros.isNotEmpty())
            assertTrue("${item.title} must have cons", item.cons.isNotEmpty())
            assertTrue("${item.title} must have dos", item.dos.isNotEmpty())
            assertTrue("${item.title} must have donts", item.donts.isNotEmpty())
        }
    }

    @Test
    fun `hood installation geometry computes affl elevations infill skirt recessed plenum and integral ceiling`() {
        val infillBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.WALL_CANOPY,
                clearanceHeightM = 1.15,
                hoodBodyHeightMm = 550,
                rcpCeilingHeightM = 2.70
            )
        )
        val infillGeom = infillBundle.installationGeometry
        assertEquals(0.90, infillGeom.applianceWorkingHeightM, 0.001)
        assertEquals(2.05, infillGeom.installationHeightAfflM, 0.001)
        assertEquals(2.60, infillGeom.hoodTopElevationAfflM, 0.001)
        assertEquals(100, infillGeom.infillSkirtHeightMm)
        assertEquals(0, infillGeom.recessedIntoPlenumMm)
        assertEquals(com.example.domain.RcpIntersectionType.EXPOSED_SKIRT_INFILL_TO_RCP, infillGeom.rcpIntersectionType)
        assertTrue(infillGeom.installationSteps.size >= 5)

        val recessedBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.ISLAND_SINGLE,
                clearanceHeightM = 1.15,
                hoodBodyHeightMm = 550,
                rcpCeilingHeightM = 2.45
            )
        )
        assertEquals(com.example.domain.RcpIntersectionType.RECESSED_THROUGH_RCP, recessedBundle.installationGeometry.rcpIntersectionType)
        assertEquals(150, recessedBundle.installationGeometry.recessedIntoPlenumMm)
        assertTrue(recessedBundle.installationGeometry.methodOfInstallationTitle.contains("Slab Rods"))

        val flushBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.WALL_CANOPY,
                clearanceHeightM = 1.15,
                hoodBodyHeightMm = 550,
                rcpCeilingHeightM = 2.60
            )
        )
        assertEquals(com.example.domain.RcpIntersectionType.FLUSH_AT_RCP, flushBundle.installationGeometry.rcpIntersectionType)

        val ceilingBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.VENTILATED_CEILING,
                ventilatedCeilingHeightM = 2.85
            )
        )
        assertEquals(com.example.domain.RcpIntersectionType.FLUSH_INTEGRAL_CEILING, ceilingBundle.installationGeometry.rcpIntersectionType)
        assertEquals(2.85, ceilingBundle.installationGeometry.installationHeightAfflM, 0.001)

        val bytesOut = java.io.ByteArrayOutputStream()
        com.example.report.ExcelWorkbookGenerator.writeWorkbookToStream(infillBundle, bytesOut)
        val entries = mutableMapOf<String, String>()
        java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(bytesOut.toByteArray())).use { zin ->
            var entry = zin.nextEntry
            while (entry != null) {
                entries[entry.name] = zin.readBytes().toString(Charsets.UTF_8)
                zin.closeEntry()
                entry = zin.nextEntry
            }
        }
        val sheet3 = entries.getValue("xl/worksheets/sheet3.xml")
        assertTrue(sheet3.contains("HOOD ELEVATION, METHOD OF INSTALLATION"))
        assertTrue(sheet3.contains("Exposed Vertical SS Infill Skirt = 100 mm"))
    }

    @Test
    fun `ul 1046 grease filter flags wire mesh as non-compliant for type i and estimates baffle vs cyclone dp`() {
        val baseBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.WALL_CANOPY,
                duty = CookingDuty.HEAVY
            )
        )
        val baffleBundle = com.example.domain.EngineeringToolsCalculator.enrichBundle(
            baseBundle = baseBundle,
            greaseFilterConfig = com.example.domain.GreaseFilterConfig(
                filterType = com.example.domain.Ul1046GreaseFilterType.UL1046_STAINLESS_BAFFLE,
                dirtyLoadingPercent = 40
            )
        )
        val baffle = baffleBundle.greaseFilterResult!!
        assertTrue(baffle.ul1046Compliant)
        assertTrue(baffle.activeModuleCount >= 2)
        assertTrue(baffle.operatingPressureDropPa > baffle.cleanPressureDropPa)
        assertTrue(baffle.dirtyDesignPressureDropPa >= baffle.operatingPressureDropPa)

        val cycloneBundle = com.example.domain.EngineeringToolsCalculator.enrichBundle(
            baseBundle = baseBundle,
            greaseFilterConfig = com.example.domain.GreaseFilterConfig(
                filterType = com.example.domain.Ul1046GreaseFilterType.UL1046_HIGH_EFFICIENCY_CYCLONE,
                dirtyLoadingPercent = 40
            )
        )
        val cyclone = cycloneBundle.greaseFilterResult!!
        assertTrue(cyclone.ul1046Compliant)
        assertTrue(cyclone.cleanPressureDropPa > baffle.cleanPressureDropPa)
        assertEquals(95, cyclone.greaseEfficiencyPct)

        val meshBundle = com.example.domain.EngineeringToolsCalculator.enrichBundle(
            baseBundle = baseBundle,
            greaseFilterConfig = com.example.domain.GreaseFilterConfig(
                filterType = com.example.domain.Ul1046GreaseFilterType.STANDARD_WIRE_MESH
            )
        )
        val mesh = meshBundle.greaseFilterResult!!
        assertFalse(mesh.ul1046Compliant)
        assertTrue(mesh.complianceStatusLabel.contains("NON-COMPLIANT"))
    }

    @Test
    fun `duct sizer and spigot calculator size circular and rectangular ducts with huebscher de`() {
        val baseBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.ISLAND_SINGLE,
                hoodLengthM = 4.0,
                autoSizeHoodFromEquipment = false
            )
        )
        val enriched = com.example.domain.EngineeringToolsCalculator.enrichBundle(
            baseBundle = baseBundle,
            ductSizerConfig = com.example.domain.DuctSizerConfig(
                useActiveHoodFlow = false,
                customAirflowM3h = 7200.0,
                targetVelocityMs = 8.0,
                maxRectHeightMm = 400,
                straightDuctRunM = 30.0,
                equivalentFittingsCount = 4
            ),
            spigotCalcConfig = com.example.domain.SpigotCalculatorConfig(
                useActiveHoodFlow = false,
                customAirflowM3h = 7200.0,
                manualSpigotCount = 2,
                targetSpigotVelocityMs = 7.0
            )
        )

        val duct = enriched.ductSizerResult!!
        assertEquals(7200.0, duct.designFlowM3h, 0.1)
        assertTrue(duct.recommendedCircularDiameterMm >= 500)
        assertTrue(duct.recommendedRectWidthMm >= duct.recommendedRectHeightMm)
        assertTrue(duct.equivalentDiameterMm >= 400)
        assertTrue(duct.aspectRatioCompliant)
        assertTrue(duct.estimatedTotalRunLossPa > 20)

        val spigot = enriched.spigotCalcResult!!
        assertEquals(2, spigot.spigotCount)
        assertEquals(3600.0, spigot.flowPerSpigotM3h, 0.1)
        assertTrue(spigot.circularDiameterMm >= 355)
        assertTrue(spigot.collarPressureDropPa >= 8)
    }

    @Test
    fun `seismic hanging point load computes weight per point safety factor and high-seismic recommendations`() {
        val baseBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.DOUBLE_ISLAND,
                hoodLengthM = 4.5,
                hoodDepthM = 2.2,
                autoSizeHoodFromEquipment = false,
                treatmentOption = HoodTreatmentOption.UVC_WATER_WASH_MISTY
            )
        )
        val lowSeismic = com.example.domain.EngineeringToolsCalculator.enrichBundle(
            baseBundle = baseBundle,
            hangingLoadConfig = com.example.domain.HangingLoadConfig(
                seismicZone = com.example.domain.SeismicZoneCategory.LOW_SDC_AB,
                dropRodSize = com.example.domain.DropRodSize.M12,
                dropRodLengthMm = 800
            )
        ).seismicHangingResult!!

        val highSeismic = com.example.domain.EngineeringToolsCalculator.enrichBundle(
            baseBundle = baseBundle,
            hangingLoadConfig = com.example.domain.HangingLoadConfig(
                seismicZone = com.example.domain.SeismicZoneCategory.HIGH_SDC_EF,
                dropRodSize = com.example.domain.DropRodSize.M12,
                dropRodLengthMm = 800
            )
        ).seismicHangingResult!!

        assertTrue(lowSeismic.totalSuspendedWeightKg > 200.0)
        assertTrue(lowSeismic.hangingPointCount >= 12)
        assertTrue(lowSeismic.rodSafetyFactor >= 5.0)
        assertTrue(lowSeismic.rodCapacityAdequate)
        assertTrue(highSeismic.horizontalSeismicShearTotalKn > lowSeismic.horizontalSeismicShearTotalKn * 2.0)
        assertTrue(highSeismic.seismicCombinedLoadPerPointKn > lowSeismic.seismicCombinedLoadPerPointKn)
        assertTrue(highSeismic.recommendedAnchorSpec.contains("Undercut", ignoreCase = true))
    }

    @Test
    fun `gps iso code mapper maps regional country codes accurately`() {
        assertEquals(
            com.example.domain.CountryJurisdiction.GCC,
            com.example.location.CountryLocationResolver.mapIsoToJurisdiction("AE")
        )
        assertEquals(
            com.example.domain.CountryJurisdiction.UNITED_STATES,
            com.example.location.CountryLocationResolver.mapIsoToJurisdiction("us")
        )
        assertEquals(
            com.example.domain.CountryJurisdiction.UNITED_KINGDOM,
            com.example.location.CountryLocationResolver.mapIsoToJurisdiction("GB")
        )
        assertEquals(
            com.example.domain.CountryJurisdiction.INDIA,
            com.example.location.CountryLocationResolver.mapIsoToJurisdiction("IN")
        )
        assertEquals(
            com.example.domain.CountryJurisdiction.SINGAPORE,
            com.example.location.CountryLocationResolver.mapIsoToJurisdiction("SG")
        )
        assertEquals(
            com.example.domain.CountryJurisdiction.GERMANY,
            com.example.location.CountryLocationResolver.mapIsoToJurisdiction("DE")
        )
        assertEquals(
            com.example.domain.CountryJurisdiction.AUSTRALIA,
            com.example.location.CountryLocationResolver.mapIsoToJurisdiction("AU")
        )
        assertEquals(
            com.example.domain.CountryJurisdiction.NEW_ZEALAND,
            com.example.location.CountryLocationResolver.mapIsoToJurisdiction("NZ")
        )
        assertEquals(
            com.example.domain.CountryJurisdiction.SOUTH_AFRICA,
            com.example.location.CountryLocationResolver.mapIsoToJurisdiction("ZA")
        )
        assertEquals(
            com.example.domain.CountryJurisdiction.BRAZIL,
            com.example.location.CountryLocationResolver.mapIsoToJurisdiction("BR")
        )
        assertEquals(
            com.example.domain.CountryJurisdiction.UNITED_STATES,
            com.example.location.CountryLocationResolver.mapIsoToJurisdiction("ZZ")
        )
    }

    @Test
    fun `dw172 catalogue cleanly separates published schedule from special equipments with fuel-specific coefficients`() {
        val published = com.example.domain.Dw172AndSpecialEquipmentCatalogue.publishedDw172Schedule()
        val special = com.example.domain.Dw172AndSpecialEquipmentCatalogue.specialNonDw172Schedule()
        val combined = com.example.domain.dw172EquipmentCatalogue()

        assertEquals(published.size + special.size, combined.size)
        assertTrue(published.size >= 50)
        assertTrue(special.size >= 40)
        assertTrue(published.all { !it.isSpecialNonDw172Equipment && it.dw172StatusBadge.startsWith("A") })
        assertTrue(
            special.all {
                it.isSpecialNonDw172Equipment &&
                    (it.dw172StatusBadge.startsWith("B") ||
                        it.dw172StatusBadge.startsWith("C") ||
                        it.dw172StatusBadge.startsWith("A / Mfr"))
            }
        )

        // Verify all 6 Special Sub-Section groups are populated
        com.example.domain.Dw172AndSpecialEquipmentCatalogue.specialEquipmentGroups.forEach { group ->
            assertTrue("Group '$group' should contain items", special.any { it.specialEquipmentGroup == group })
        }

        // Verify exact Gas / Electric / Solid Fuel m3/s/m2 coefficients from the reference catalogue
        val induction = published.first { it.name.contains("Induction Hob") }
        assertEquals(0.20, induction.activeDw172CoeffM3sPerM2(FuelType.ELECTRIC)!!, 0.001)

        val chargrill = published.first { it.name.contains("Gas Chargrill") }
        assertEquals(0.95, chargrill.activeDw172CoeffM3sPerM2(FuelType.GAS)!!, 0.001)
        assertEquals(0.52, chargrill.activeDw172CoeffM3sPerM2(FuelType.ELECTRIC)!!, 0.001)

        val tandoor = special.first { it.name.contains("Tandoor") }
        assertEquals(0.50, tandoor.activeDw172CoeffM3sPerM2(FuelType.GAS)!!, 0.001)
        assertEquals(0.33, tandoor.activeDw172CoeffM3sPerM2(FuelType.ELECTRIC)!!, 0.001)
        assertEquals(6.55, tandoor.activeDw172CoeffM3sPerM2(FuelType.SOLID_FUEL)!!, 0.001)

        val galbi = special.first { it.name.contains("Galbi") }
        assertEquals(0.75, galbi.activeDw172CoeffM3sPerM2(FuelType.GAS)!!, 0.001)
        assertEquals(6.96, galbi.activeDw172CoeffM3sPerM2(FuelType.SOLID_FUEL)!!, 0.001)

        val chappathi = special.first { it.name.contains("Chappathi") }
        assertEquals(1.40, chappathi.airflowCoefficient, 0.001)
        assertEquals(0.45, chappathi.activeDw172CoeffM3sPerM2(FuelType.GAS)!!, 0.001)
        assertEquals(0.40, chappathi.activeDw172CoeffM3sPerM2(FuelType.ELECTRIC)!!, 0.001)

        val smoker = published.first { it.name.contains("Wood-Fired Smoker") }
        assertEquals(1.60, smoker.airflowCoefficient, 0.001)
        assertTrue(smoker.requiresManufacturerData)

        val pelletSmoker = special.first { it.name.contains("Pellet Smoker") }
        assertTrue(pelletSmoker.requiresManufacturerData)

        val shawarma = special.first { it.name.contains("Shawarma") }
        assertEquals(1.55, shawarma.airflowCoefficient, 0.001)
        assertEquals(6.85, shawarma.activeDw172CoeffM3sPerM2(FuelType.SOLID_FUEL)!!, 0.001)

        // Verify DW/172 footprint cross-check appears in calculation breakdown
        val bundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                useApplianceSchedule = true,
                appliances = listOf(tandoor.copy(fuelType = FuelType.SOLID_FUEL))
            )
        )
        val dwBreakdown = bundle.allStandardResults.first { it.standard == CalculationStandard.DW172 }.formulaBreakdown
        assertTrue(dwBreakdown.any { it.contains("Footprint Extract Cross-Check") })
    }

    @Test
    fun `facility compliance packs and detailed vs summary excel exports embed codes rules dos and donts`() {
        val commercial = com.example.domain.EngineeringReferenceData.compliancePackFor(
            com.example.domain.FacilitySector.COMMERCIAL_KITCHEN,
            com.example.domain.CountryJurisdiction.UNITED_KINGDOM
        )
        val flight = com.example.domain.EngineeringReferenceData.compliancePackFor(
            com.example.domain.FacilitySector.FLIGHT_CATERING,
            com.example.domain.CountryJurisdiction.GCC
        )
        val marine = com.example.domain.EngineeringReferenceData.compliancePackFor(
            com.example.domain.FacilitySector.MARINE_GALLEY,
            com.example.domain.CountryJurisdiction.UNITED_STATES
        )

        assertTrue(commercial.dos.isNotEmpty() && commercial.donts.isNotEmpty() && commercial.hoodDesignRules.isNotEmpty())
        assertTrue(flight.governingCodesList.any { it.codeTitle.contains("EKFC") || it.codeTitle.contains("ISO") })
        assertTrue(marine.governingCodesList.any { it.codeTitle.contains("SOLAS") || it.codeTitle.contains("USPHS") })

        val bundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                facilitySector = com.example.domain.FacilitySector.FLIGHT_CATERING,
                projectName = "DXB Catering Hub 4",
                clientName = "Emirates Flight Catering",
                consultantName = "AeroMEP Design",
                equipmentContractorName = "GalleyTech Systems"
            )
        )
        val summaryOut = java.io.ByteArrayOutputStream()
        com.example.report.ExcelWorkbookGenerator.writeWorkbookToStream(
            bundle = bundle,
            outputStream = summaryOut,
            detailLevel = com.example.domain.ReportDetailLevel.SUMMARY
        )
        val summaryEntries = mutableMapOf<String, String>()
        java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(summaryOut.toByteArray())).use { zin ->
            var entry = zin.nextEntry
            while (entry != null) {
                summaryEntries[entry.name] = zin.readBytes().toString(Charsets.UTF_8)
                zin.closeEntry()
                entry = zin.nextEntry
            }
        }
        val sheet1 = summaryEntries.getValue("xl/worksheets/sheet1.xml")
        val sheet4 = summaryEntries.getValue("xl/worksheets/sheet4.xml")
        assertTrue(sheet1.contains("Flight Catering"))
        assertTrue(sheet1.contains("AeroMEP Design"))
        assertTrue(sheet1.contains("GalleyTech Systems"))
        assertTrue(sheet4.contains("FACILITY CODES, RULES"))
        assertTrue(sheet4.contains("ISO 22000"))
    }

    @Test
    fun `all 13 commercial hood types compute valid airflow and reference specs include howItWorks bestFor facilityFit`() {
        assertEquals(13, HoodType.entries.size)
        val specs = com.example.domain.EngineeringReferenceData.hoodSystemSpecs
        assertEquals(13, specs.size)
        specs.forEach { spec ->
            assertTrue("${spec.hoodType.name} must have howItWorks", spec.howItWorks.isNotBlank())
            assertTrue("${spec.hoodType.name} must have bestFor", spec.bestFor.isNotBlank())
            assertTrue("${spec.hoodType.name} must have facilityFit", spec.facilityFit.isNotBlank())
        }

        HoodType.entries.forEach { hoodType ->
            val bundle = KitchenHoodCalculator.calculateAll(
                HoodCalculationInput(
                    hoodType = hoodType,
                    useApplianceSchedule = false,
                    manualTotalKw = 35.0,
                    duty = CookingDuty.MEDIUM,
                    fuelType = if (hoodType == HoodType.VENTLESS_RECIRCULATING) FuelType.ELECTRIC else FuelType.GAS
                )
            )
            assertTrue("Flow for $hoodType must be positive", bundle.primaryResult.flowM3PerHour > 0.0)
            assertTrue("Open perimeter for $hoodType must be positive", bundle.primaryResult.openPerimeterM > 0.0)
        }
    }

    @Test
    fun `ventless recirculating hood enforces inbuilt UL 300 suppression, flags gas hazard, and exports to excel`() {
        val electricVentless = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.VENTLESS_RECIRCULATING,
                useApplianceSchedule = false,
                manualTotalKw = 24.0,
                fuelType = FuelType.ELECTRIC
            )
        )
        val vgElec = electricVentless.ventlessGuidance!!
        assertTrue(vgElec.inbuiltFireSuppressionMandatory)
        assertFalse(vgElec.hasGasEquipmentWarning)
        assertFalse(vgElec.hasSolidFuelHazard)
        assertTrue(electricVentless.hoodPressureDropPa >= 650)
        assertTrue(vgElec.whyGasIsProhibitedReasons.size >= 4)
        assertTrue(vgElec.insistedGasPrecautions.size >= 5)
        assertTrue(vgElec.pros.isNotEmpty() && vgElec.cons.isNotEmpty() && vgElec.dos.isNotEmpty() && vgElec.donts.isNotEmpty())

        val gasVentless = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.VENTLESS_RECIRCULATING,
                useApplianceSchedule = false,
                manualTotalKw = 24.0,
                fuelType = FuelType.GAS
            )
        )
        val vgGas = gasVentless.ventlessGuidance!!
        assertTrue(vgGas.hasGasEquipmentWarning)
        assertTrue(gasVentless.hoodRecommendation.warningIfMismatch?.contains("Gas", ignoreCase = true) == true)

        val out = java.io.ByteArrayOutputStream()
        com.example.report.ExcelWorkbookGenerator.writeWorkbookToStream(gasVentless, out)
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
        assertTrue(sheet3.contains("VENTLESS (RECIRCULATING) HOOD"))
        assertTrue(sheet3.contains("UL 300"))
        assertTrue(sheet3.contains("ACTIVE GAS WARNING"))

        val typeIIHeat = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.TYPE_II_HEAT_EXHAUST,
                useApplianceSchedule = false,
                duty = CookingDuty.HEAVY,
                treatmentOption = HoodTreatmentOption.UVC_WATER_WASH_MISTY
            )
        )
        assertEquals(HoodTreatmentOption.NO_OPTION, typeIIHeat.effectiveInput.treatmentOption)
        assertTrue(typeIIHeat.ventlessGuidance == null)
    }

    @Test
    fun `duct size calculator velocity selector resizes ducts and optimum spigot velocity adapts to duty and codes`() {
        val baseBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.WALL_CANOPY,
                duty = CookingDuty.MEDIUM,
                fuelType = FuelType.GAS
            )
        )

        val lowVel = com.example.domain.EngineeringToolsCalculator.enrichBundle(
            baseBundle = baseBundle,
            ductSizerConfig = com.example.domain.DuctSizerConfig(
                useActiveHoodFlow = false,
                customAirflowM3h = 6000.0,
                targetVelocityMs = 5.0
            )
        ).ductSizerResult!!

        val highVel = com.example.domain.EngineeringToolsCalculator.enrichBundle(
            baseBundle = baseBundle,
            ductSizerConfig = com.example.domain.DuctSizerConfig(
                useActiveHoodFlow = false,
                customAirflowM3h = 6000.0,
                targetVelocityMs = 10.0
            )
        ).ductSizerResult!!

        assertTrue("Lower velocity must produce larger circular duct", lowVel.recommendedCircularDiameterMm > highVel.recommendedCircularDiameterMm)
        assertTrue("Lower velocity must produce wider rectangular duct", lowVel.recommendedRectWidthMm > highVel.recommendedRectWidthMm)
        assertTrue("Higher velocity must produce higher friction loss Pa/m", highVel.frictionLossPaPerM > lowVel.frictionLossPaPerM)
        assertEquals(6000.0 / 3.6, lowVel.designFlowLs, 0.5)

        val condensateSpigot = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.CONDENSATE_HOOD,
                appliances = listOf(dw172EquipmentCatalogue().first { it.isDishwasherEquipment }),
                duty = CookingDuty.LIGHT,
                fuelType = FuelType.ELECTRIC
            )
        ).spigotSizing
        assertEquals(5.5, condensateSpigot.optimumExhaustSpigotVelocityMs, 0.01)

        val solidFuelSpigot = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                hoodType = HoodType.WALL_CANOPY,
                fuelType = FuelType.SOLID_FUEL,
                duty = CookingDuty.EXTRA_HEAVY
            )
        ).spigotSizing
        assertEquals(8.0, solidFuelSpigot.optimumExhaustSpigotVelocityMs, 0.01)

        val openKitchenSpigot = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                kitchenLayout = KitchenLayoutType.OPEN_KITCHEN,
                duty = CookingDuty.MEDIUM,
                fuelType = FuelType.GAS
            )
        ).spigotSizing
        assertEquals(6.5, openKitchenSpigot.optimumExhaustSpigotVelocityMs, 0.01)
    }

    @Test
    fun `pressure drop calculator computes darcy-weisbach losses and boh vs open kitchen balance exports to excel`() {
        val bohBundle = KitchenHoodCalculator.calculateAll(
            HoodCalculationInput(
                kitchenLayout = KitchenLayoutType.BACK_OF_HOUSE,
                makeUpAirRatio = 0.85,
                supplyThroughHood = true
            )
        )
        assertEquals(15, bohBundle.supplyAirResult.negativePressurePct)
        assertTrue(bohBundle.supplyAirResult.isBohNegativePressure15Compliant)
        assertTrue(bohBundle.supplyAirResult.airflowBalanceHeadline.contains("15%"))

        val pdShort = com.example.domain.EngineeringToolsCalculator.calculatePressureDrop(
            bundle = bohBundle,
            config = com.example.domain.PressureDropConfig(straightDuctLengthM = 12.0, elbows90Count = 1)
        )
        val pdLong = com.example.domain.EngineeringToolsCalculator.calculatePressureDrop(
            bundle = bohBundle,
            config = com.example.domain.PressureDropConfig(straightDuctLengthM = 48.0, elbows90Count = 6)
        )
        assertTrue(pdLong.totalExternalDuctAndFittingsPa > pdShort.totalExternalDuctAndFittingsPa)
        assertEquals(
            pdLong.totalExternalDuctAndFittingsPa + pdLong.hoodAndFilterDropPa,
            pdLong.calculatedFanEspPa
        )
        assertEquals(
            pdLong.calculatedFanEspPa + pdLong.pcuInternalDropPa,
            pdLong.calculatedFanTspPa
        )
        assertTrue(pdLong.breakdownLines.isNotEmpty())

        val openBundle = com.example.domain.EngineeringToolsCalculator.enrichBundle(
            baseBundle = KitchenHoodCalculator.calculateAll(
                HoodCalculationInput(
                    kitchenLayout = KitchenLayoutType.OPEN_KITCHEN,
                    makeUpAirRatio = 0.90,
                    supplyThroughHood = true
                )
            )
        )
        assertEquals(60, openBundle.supplyAirResult.recommendedWorkAreaSupplyPct)
        assertEquals(40, openBundle.supplyAirResult.recommendedDiningTransferAirPct)
        assertTrue(openBundle.supplyAirResult.airflowBalanceGuidance.contains("odor", ignoreCase = true))

        val out = java.io.ByteArrayOutputStream()
        com.example.report.ExcelWorkbookGenerator.writeWorkbookToStream(openBundle, out)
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
        assertTrue(sheet3.contains("PRESSURE DROP CALCULATOR"))
        assertTrue(sheet3.contains("Required Hood Exhaust Flow"))
        assertTrue(sheet3.contains("Optimum Velocities"))
        assertTrue(sheet3.contains("Hood Supply:"))
    }

    @Test
    fun `hood open sides method scales airflow, open perimeter, and thermal cfd exposure`() {
        val singleSide = com.example.domain.EngineeringToolsCalculator.enrichBundle(
            KitchenHoodCalculator.calculateAll(
                HoodCalculationInput(
                    hoodType = HoodType.WALL_CANOPY,
                    openSidesMethod = com.example.domain.HoodOpenSidesMethod.SINGLE_SIDE_OPEN,
                    useApplianceSchedule = false,
                    manualTotalKw = 40.0
                )
            )
        )
        val bothSides = com.example.domain.EngineeringToolsCalculator.enrichBundle(
            KitchenHoodCalculator.calculateAll(
                HoodCalculationInput(
                    hoodType = HoodType.WALL_CANOPY,
                    openSidesMethod = com.example.domain.HoodOpenSidesMethod.BOTH_SIDES_OPEN,
                    useApplianceSchedule = false,
                    manualTotalKw = 40.0
                )
            )
        )
        val fourSides = com.example.domain.EngineeringToolsCalculator.enrichBundle(
            KitchenHoodCalculator.calculateAll(
                HoodCalculationInput(
                    hoodType = HoodType.WALL_CANOPY,
                    openSidesMethod = com.example.domain.HoodOpenSidesMethod.ALL_FOUR_SIDES_OPEN,
                    useApplianceSchedule = false,
                    manualTotalKw = 40.0
                )
            )
        )

        assertEquals(1, singleSide.installationGeometry.openSidesCount)
        assertEquals(2, bothSides.installationGeometry.openSidesCount)
        assertEquals(4, fourSides.installationGeometry.openSidesCount)

        assertTrue(bothSides.primaryResult.openPerimeterM > singleSide.primaryResult.openPerimeterM)
        assertTrue(fourSides.primaryResult.flowM3PerHour > bothSides.primaryResult.flowM3PerHour)
        assertTrue(bothSides.primaryResult.flowM3PerHour > singleSide.primaryResult.flowM3PerHour)
        assertEquals(4, fourSides.thermalPlumeCfd!!.openSidesCount)
        assertTrue(fourSides.thermalPlumeCfd!!.openSidesFactor > singleSide.thermalPlumeCfd!!.openSidesFactor)
    }
}

