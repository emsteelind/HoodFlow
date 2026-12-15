package com.example.domain

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

object KitchenHoodCalculator {

    private const val CFM_TO_M3H = 1.6990108
    private const val M3H_TO_LS = 1.0 / 3.6
    private const val MS_TO_FPM = 196.850394
    private const val NFPA_MIN_DUCT_VELOCITY_MS = 2.54

    private val STANDARD_DUCT_DIAMETERS_MM = listOf(
        150, 200, 250, 300, 315, 355, 400, 450, 500, 560, 600, 630, 710, 800, 900, 1000, 1120, 1250
    )

    data class OptimumVelocitySpec(
        val optimumMainDuctVelocityMs: Double,
        val optimumSpigotVelocityMs: Double,
        val codeMinSpigotVelocityMs: Double,
        val codeMaxSpigotVelocityMs: Double,
        val maxMainDuctVelocityMs: Double,
        val codeBasisLabel: String
    )

    fun resolveOptimumVelocities(input: HoodCalculationInput): OptimumVelocitySpec {
        val isTypeII = input.hoodType == HoodType.CONDENSATE_HOOD ||
            input.hoodType == HoodType.TYPE_II_HEAT_EXHAUST
        val isSolidFuel = isSolidFuelActive(input) || input.hoodType == HoodType.WATER_MIST_WASH_HOOD
        val isOpen = input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN
        return when {
            isTypeII -> OptimumVelocitySpec(
                optimumMainDuctVelocityMs = 6.0,
                optimumSpigotVelocityMs = 5.5,
                codeMinSpigotVelocityMs = 4.0,
                codeMaxSpigotVelocityMs = 7.0,
                maxMainDuctVelocityMs = 8.0,
                codeBasisLabel = "IMC §507.3 • BESA DW/172 Type II Steam/Heat (4.0–7.0 m/s) • EN 16282"
            )
            isSolidFuel -> OptimumVelocitySpec(
                optimumMainDuctVelocityMs = 8.5,
                optimumSpigotVelocityMs = 8.0,
                codeMinSpigotVelocityMs = 6.5,
                codeMaxSpigotVelocityMs = 9.5,
                maxMainDuctVelocityMs = 10.5,
                codeBasisLabel = "NFPA 96 §8.2.2 (≥ 2.54 min / Heavy Transport) • BESA DW/172 (6.5–9.5 m/s) • ASHRAE 154"
            )
            input.duty == CookingDuty.HEAVY -> OptimumVelocitySpec(
                optimumMainDuctVelocityMs = if (isOpen) 7.5 else input.selectedCountry.recommendedDuctVelocityMs.coerceIn(7.2, 8.5),
                optimumSpigotVelocityMs = 7.6,
                codeMinSpigotVelocityMs = 6.0,
                codeMaxSpigotVelocityMs = 9.0,
                maxMainDuctVelocityMs = if (isOpen) 8.5 else 10.5,
                codeBasisLabel = "ASHRAE Std 154 (7.6 m/s / 1500 fpm) • BESA DW/172 (6.0–8.5 m/s) • NFPA 96 ≥ 2.54 m/s • ${input.selectedCountry.shortCode}"
            )
            isOpen -> OptimumVelocitySpec(
                optimumMainDuctVelocityMs = 6.8,
                optimumSpigotVelocityMs = 6.5,
                codeMinSpigotVelocityMs = 5.5,
                codeMaxSpigotVelocityMs = 8.0,
                maxMainDuctVelocityMs = 8.5,
                codeBasisLabel = "BESA DW/172 (6.0–8.0 m/s) • VDI 2052 Acoustic (5.0–8.0 m/s) • EN 16282 • NFPA 96 ≥ 2.54 m/s"
            )
            else -> OptimumVelocitySpec(
                optimumMainDuctVelocityMs = input.selectedCountry.recommendedDuctVelocityMs.coerceIn(6.5, 8.2),
                optimumSpigotVelocityMs = input.selectedCountry.recommendedDuctVelocityMs.coerceIn(6.5, 7.6),
                codeMinSpigotVelocityMs = 6.0,
                codeMaxSpigotVelocityMs = 8.5,
                maxMainDuctVelocityMs = 10.0,
                codeBasisLabel = "BESA DW/172 (6.0–8.0 m/s) • ASHRAE 154 (7.6 m/s) • NFPA 96 ≥ 2.54 m/s • ${input.selectedCountry.shortCode}"
            )
        }
    }

    fun calculateAll(input: HoodCalculationInput): FullCalculationBundle {
        val sanitized = sanitizeInput(input)
        val hoodRecommendation = recommendHoodType(sanitized)

        // When autoSizeHoodFromEquipment is active and equipment is listed, compute hood L & W & overhang per DW172
        val effectiveInput = if (sanitized.autoSizeHoodFromEquipment && sanitized.useApplianceSchedule && sanitized.appliances.isNotEmpty()) {
            sanitized.copy(
                hoodLengthM = hoodRecommendation.autoCalculatedHoodLengthM.coerceIn(0.6, 20.0),
                hoodDepthM = hoodRecommendation.autoCalculatedHoodDepthM.coerceIn(0.5, 5.0),
                overhangM = (hoodRecommendation.recommendedOverhangMm / 1000.0).coerceIn(0.0, 0.6)
            )
        } else {
            sanitized
        }

        val allResults = CalculationStandard.entries.map { standard ->
            calculateForStandard(effectiveInput, standard)
        }
        val primary = allResults.first { it.standard == effectiveInput.selectedStandard }
        val steamCaptureGuidance = computeSteamCaptureGuidance(effectiveInput, primary, hoodRecommendation)
        val allCountryResults = CountryJurisdiction.entries.map { jurisdiction ->
            calculateForCountry(effectiveInput, jurisdiction)
        }
        val activeCountryResult = allCountryResults.first { it.jurisdiction == effectiveInput.selectedCountry }
        val supplyAirResult = computeSupplyAir(effectiveInput, primary)
        val dcvResult = computeDcv(effectiveInput, primary)
        val hoodPressureDropPa = if (effectiveInput.hoodType == HoodType.VENTLESS_RECIRCULATING) {
            max(effectiveInput.treatmentOption.pressureDropPa, 650)
        } else {
            effectiveInput.treatmentOption.pressureDropPa
        }
        val spigotSizing = computeSpigotSizing(effectiveInput, primary, supplyAirResult)
        val pcuResult = computePcuSizing(effectiveInput, primary, hoodPressureDropPa)
        val installationGeometry = computeInstallationGeometry(effectiveInput, spigotSizing, supplyAirResult)
        val contractorScopes = buildContractorScopes(effectiveInput, primary, supplyAirResult, dcvResult)
        val generalRegulatoryNotes = buildGeneralRegulatoryNotes(effectiveInput, hoodRecommendation)
        val contractorDosAndDonts = buildContractorDosAndDonts(effectiveInput, primary, supplyAirResult, dcvResult)
        val ventlessGuidance = buildVentlessGuidance(effectiveInput)

        return FullCalculationBundle(
            input = sanitized,
            effectiveInput = effectiveInput,
            primaryResult = primary,
            allStandardResults = allResults,
            hoodRecommendation = hoodRecommendation,
            steamCaptureGuidance = steamCaptureGuidance,
            supplyAirResult = supplyAirResult,
            dcvResult = dcvResult,
            contractorScopes = contractorScopes,
            generalRegulatoryNotes = generalRegulatoryNotes,
            contractorDosAndDonts = contractorDosAndDonts,
            hoodPressureDropPa = hoodPressureDropPa,
            spigotSizing = spigotSizing,
            pcuResult = pcuResult,
            activeCountryResult = activeCountryResult,
            allCountryResults = allCountryResults,
            installationGeometry = installationGeometry,
            ventlessGuidance = ventlessGuidance
        )
    }

    fun calculateForStandard(
        rawInput: HoodCalculationInput,
        standard: CalculationStandard = rawInput.selectedStandard
    ): StandardCalculationResult {
        val input = sanitizeInput(rawInput)

        val canopyFaceAreaM2 = input.hoodLengthM * input.hoodDepthM
        val openSidesProfile = resolveOpenSidesProfile(input)
        val openPerimeterM = openSidesProfile.openPerimeterM
        val openCurtainAreaM2 = openPerimeterM * input.clearanceHeightM

        val ductAreaM2 = when (input.ductShape) {
            DuctShape.RECTANGULAR -> (input.ductWidthMm / 1000.0) * (input.ductHeightMm / 1000.0)
            DuctShape.CIRCULAR -> PI * ((input.ductDiameterMm / 1000.0) / 2.0).pow(2)
        }.coerceAtLeast(0.01)

        val applianceLengthM = max(0.4, input.hoodLengthM - (2.0 * input.overhangM))
        val applianceDepthM = when {
            openSidesProfile.openSidesCount >= 4 ||
                input.hoodType in listOf(
                    HoodType.ISLAND_SINGLE,
                    HoodType.DOUBLE_ISLAND,
                    HoodType.VENTILATED_CEILING,
                    HoodType.PASSOVER,
                    HoodType.OUTDOOR_PATIO
                ) ||
                input.openSidesMethod == HoodOpenSidesMethod.BOTH_SIDES_OPEN ->
                max(0.4, input.hoodDepthM - (2.0 * input.overhangM))
            else -> max(0.35, input.hoodDepthM - input.overhangM)
        }
        val hydraulicDiameterM = (2.0 * applianceLengthM * applianceDepthM) / (applianceLengthM + applianceDepthM)

        val totalConnectedKw = input.effectiveConnectedKw
        val convectiveShare = input.duty.defaultConvectiveShare
        val sensibleConvectiveKw = (totalConnectedKw * convectiveShare * input.simultaneityFactor).coerceAtLeast(1.0)

        val computation = when (standard) {
            CalculationStandard.DW172 -> computeDw172(
                input = input,
                canopyFaceAreaM2 = canopyFaceAreaM2,
                sensibleConvectiveKw = sensibleConvectiveKw,
                hydraulicDiameterM = hydraulicDiameterM,
                exposureFactor = openSidesProfile.dw172Factor
            )
            CalculationStandard.ASTM -> computeAstm(
                input = input,
                exposureFactor = openSidesProfile.astmExposureMultiplier
            )
            CalculationStandard.VDI_2052 -> computeVdi2052(
                input = input,
                canopyFaceAreaM2 = canopyFaceAreaM2,
                sensibleConvectiveKw = sensibleConvectiveKw,
                hydraulicDiameterM = hydraulicDiameterM,
                exposureFactor = openSidesProfile.vdiPositionFactor
            )
            CalculationStandard.SS_53 -> computeSs53(
                input = input,
                canopyFaceAreaM2 = canopyFaceAreaM2,
                openCurtainAreaM2 = openCurtainAreaM2,
                exposureFactor = openSidesProfile.ss53Factor
            )
            CalculationStandard.NFPA_96 -> computeNfpa96(
                input = input,
                openCurtainAreaM2 = openCurtainAreaM2,
                exposureFactor = openSidesProfile.astmExposureMultiplier
            )
        }

        val activeApps = if (input.useApplianceSchedule) input.appliances else emptyList()
        val governingEquip = activeApps.maxByOrNull { it.airflowCoefficient }
        val maxEquipCoeff = governingEquip?.airflowCoefficient?.coerceIn(1.0, 2.0) ?: 1.0
        val governingEquipName = governingEquip?.name ?: "Standard Load"

        val baseFlowM3h = computation.flowM3PerHour
        val flowM3h = baseFlowM3h * maxEquipCoeff
        val flowCfm = flowM3h / CFM_TO_M3H
        val flowLs = flowM3h * M3H_TO_LS
        val flowM3s = flowM3h / 3600.0

        val faceVelocityMs = flowM3s / canopyFaceAreaM2
        val captureVelocityMs = flowM3s / openCurtainAreaM2
        val ductVelocityMs = flowM3s / ductAreaM2
        val ductVelocityFpm = ductVelocityMs * MS_TO_FPM

        val ductStatus = evaluateDuctVelocity(ductVelocityMs)

        val makeUpAirM3h = flowM3h * input.makeUpAirRatio
        val makeUpAirCfm = makeUpAirM3h / CFM_TO_M3H

        val finalBreakdown = if (maxEquipCoeff > 1.001) {
            computation.breakdown +
                "Max Equipment Airflow Coefficient = ${fmt2(maxEquipCoeff)}× (Governing: $governingEquipName) → ${fmt0(baseFlowM3h)} × ${fmt2(maxEquipCoeff)} = ${fmt0(flowM3h)} m³/h (${fmt0(flowCfm)} CFM)"
        } else {
            computation.breakdown
        }
        val finalBasis = if (maxEquipCoeff > 1.001) {
            "${computation.governingBasis} (${fmt2(maxEquipCoeff)}× Max Equip. Coeff.)"
        } else {
            computation.governingBasis
        }

        val notes = buildComplianceNotes(
            input = input,
            faceVelocityMs = faceVelocityMs,
            captureVelocityMs = captureVelocityMs,
            ductVelocityMs = ductVelocityMs,
            ductStatus = ductStatus
        ).toMutableList().apply {
            if (maxEquipCoeff > 1.001) {
                add("Equipment Coefficient Applied: ${fmt2(maxEquipCoeff)}× maximum active factor from '$governingEquipName' applied to protect plume/steam capture.")
            }
        }

        val optVel = resolveOptimumVelocities(input)

        return StandardCalculationResult(
            standard = standard,
            flowM3PerHour = flowM3h,
            flowCfm = flowCfm,
            flowLitersPerSec = flowLs,
            flowM3PerSec = flowM3s,
            faceVelocityMs = faceVelocityMs,
            captureVelocityMs = captureVelocityMs,
            ductVelocityMs = ductVelocityMs,
            ductVelocityFpm = ductVelocityFpm,
            ductVelocityStatus = ductStatus,
            makeUpAirM3PerHour = makeUpAirM3h,
            makeUpAirCfm = makeUpAirCfm,
            canopyFaceAreaM2 = canopyFaceAreaM2,
            openPerimeterM = openPerimeterM,
            openCurtainAreaM2 = openCurtainAreaM2,
            ductAreaM2 = ductAreaM2,
            sensibleConvectiveKw = sensibleConvectiveKw,
            hydraulicDiameterM = hydraulicDiameterM,
            maxEquipmentCoefficient = maxEquipCoeff,
            governingCoefficientEquipment = governingEquipName,
            baseFlowBeforeCoefficientM3h = baseFlowM3h,
            optimumDuctVelocityMs = optVel.optimumMainDuctVelocityMs,
            optimumDuctCodeBasis = optVel.codeBasisLabel,
            governingBasis = finalBasis,
            formulaBreakdown = finalBreakdown,
            complianceNotes = notes
        )
    }

    fun calculateForCountry(
        rawInput: HoodCalculationInput,
        jurisdiction: CountryJurisdiction = rawInput.selectedCountry
    ): CountryCalculationResult {
        val input = sanitizeInput(rawInput)
        val canopyFaceAreaM2 = input.hoodLengthM * input.hoodDepthM
        val openSidesProfile = resolveOpenSidesProfile(input)
        val openPerimeterM = openSidesProfile.openPerimeterM
        val openCurtainAreaM2 = openPerimeterM * input.clearanceHeightM
        val ductAreaM2 = when (input.ductShape) {
            DuctShape.RECTANGULAR -> (input.ductWidthMm / 1000.0) * (input.ductHeightMm / 1000.0)
            DuctShape.CIRCULAR -> PI * ((input.ductDiameterMm / 1000.0) / 2.0).pow(2)
        }.coerceAtLeast(0.01)

        val dw172Res = calculateForStandard(input, CalculationStandard.DW172)
        val astmRes = calculateForStandard(input, CalculationStandard.ASTM)
        val vdiRes = calculateForStandard(input, CalculationStandard.VDI_2052)
        val ss53Res = calculateForStandard(input, CalculationStandard.SS_53)
        val nfpaRes = calculateForStandard(input, CalculationStandard.NFPA_96)
        val maxEquipCoeff = dw172Res.maxEquipmentCoefficient

        val (flowM3h, basis, breakdown) = when (jurisdiction) {
            CountryJurisdiction.UNITED_STATES -> {
                val flow = max(astmRes.flowM3PerHour, nfpaRes.flowM3PerHour)
                val gov = if (astmRes.flowM3PerHour >= nfpaRes.flowM3PerHour) {
                    "IMC §507.12 / ASHRAE Std 154 Linear Rate Governs"
                } else {
                    "NFPA 96 Open-Curtain Capture Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "ASHRAE Std 154 / IMC Linear Rate = ${fmt0(astmRes.flowM3PerHour)} m³/h (${fmt0(astmRes.flowCfm)} CFM)",
                        "NFPA 96 Open-Curtain Capture = ${fmt0(nfpaRes.flowM3PerHour)} m³/h (${fmt0(nfpaRes.flowCfm)} CFM)",
                        "Governing US Design = ${fmt0(flow)} m³/h | ASHRAE 90.1 DCV required if > 5,000 CFM"
                    )
                )
            }
            CountryJurisdiction.CANADA -> {
                val floorDensityCfm = (input.hoodLengthM * 3.28084) * (input.hoodDepthM * 3.28084) * 3.0 * 0.70
                val ashrae62FloorM3h = (floorDensityCfm * CFM_TO_M3H).coerceAtLeast(0.0) * maxEquipCoeff
                val flow = maxOf(astmRes.flowM3PerHour, nfpaRes.flowM3PerHour, ashrae62FloorM3h)
                val gov = when {
                    nfpaRes.flowM3PerHour >= astmRes.flowM3PerHour -> "NBC Part 6 / NFPA 96 Capture Governs"
                    else -> "NBC / ASHRAE 154 & 62.1 Rate Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "ASHRAE 154 Linear Rate = ${fmt0(astmRes.flowM3PerHour)} m³/h | NFPA 96 Capture = ${fmt0(nfpaRes.flowM3PerHour)} m³/h",
                        "ASHRAE 62.1 Kitchen Zone Floor Benchmark = ${fmt0(ashrae62FloorM3h)} m³/h",
                        "Governing Canadian NBC Design = ${fmt0(flow)} m³/h (tempered winter MUA recovery advised)"
                    )
                )
            }
            CountryJurisdiction.CHINA -> {
                val targetFaceVel = when (input.duty) {
                    CookingDuty.LIGHT -> 0.50
                    CookingDuty.MEDIUM -> 0.55
                    CookingDuty.HEAVY -> 0.65
                    CookingDuty.EXTRA_HEAVY -> 0.75
                }
                val gbFaceM3h = targetFaceVel * canopyFaceAreaM2 * openSidesProfile.dw172Factor * 3600.0 * maxEquipCoeff
                val openVel = if (input.duty == CookingDuty.HEAVY || input.duty == CookingDuty.EXTRA_HEAVY) 0.40 else 0.30
                val gbOpenM3h = openVel * openCurtainAreaM2 * 3600.0 * maxEquipCoeff
                val flow = max(gbFaceM3h, gbOpenM3h)
                val gov = if (gbFaceM3h >= gbOpenM3h) {
                    "GB 50736-2012 §6.3 Face Capture Velocity (${fmt2(targetFaceVel)} m/s) Governs"
                } else {
                    "GB 50736 Open-Plane Suction (${fmt2(openVel)} m/s) Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "GB 50736 Hood Face Area Flow (${fmt2(targetFaceVel)} m/s × ${fmt2(canopyFaceAreaM2)} m² × ${fmt2(openSidesProfile.dw172Factor)} × ${fmt2(maxEquipCoeff)}×) = ${fmt0(gbFaceM3h)} m³/h",
                        "GB 50736 Open-Curtain Check (${fmt2(openVel)} m/s × ${fmt2(openCurtainAreaM2)} m²) = ${fmt0(gbOpenM3h)} m³/h",
                        "Governing China Design = ${fmt0(flow)} m³/h | GB 17713 / GB 18483 ESP purifier required"
                    )
                )
            }
            CountryJurisdiction.RUSSIA -> {
                val openVelRu = when (input.duty) {
                    CookingDuty.LIGHT -> 0.25
                    CookingDuty.MEDIUM -> 0.32
                    CookingDuty.HEAVY -> 0.40
                    CookingDuty.EXTRA_HEAVY -> 0.50
                }
                val openSuctionM3h = openVelRu * openCurtainAreaM2 * 3600.0 * maxEquipCoeff
                val flow = max(vdiRes.flowM3PerHour, openSuctionM3h)
                val gov = if (vdiRes.flowM3PerHour >= openSuctionM3h) {
                    "SP 60.13330 Thermal Plume Convection Governs"
                } else {
                    "SP 60.13330 Local Open-Plane Suction (${fmt2(openVelRu)} m/s) Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "SP 60.13330 Convective Plume = ${fmt0(vdiRes.flowM3PerHour)} m³/h (Q_conv = ${fmt1(vdiRes.sensibleConvectiveKw)} kW)",
                        "SP 60.13330 Open-Plane Suction (${fmt2(openVelRu)} m/s × ${fmt2(openCurtainAreaM2)} m²) = ${fmt0(openSuctionM3h)} m³/h",
                        "Governing RF Design = ${fmt0(flow)} m³/h | Class P welded EI 60–120 duct per SP 7.13130"
                    )
                )
            }
            CountryJurisdiction.INDIA -> {
                val isFaceVel = when (input.duty) {
                    CookingDuty.LIGHT -> 0.28
                    CookingDuty.MEDIUM -> 0.36
                    CookingDuty.HEAVY -> 0.45
                    CookingDuty.EXTRA_HEAVY -> 0.55
                }
                val is3103FlowM3h = isFaceVel * canopyFaceAreaM2 * openSidesProfile.dw172Factor * 3600.0 * maxEquipCoeff
                val flow = max(is3103FlowM3h, astmRes.flowM3PerHour)
                val gov = if (is3103FlowM3h >= astmRes.flowM3PerHour) {
                    "IS 3103 / NBC India Canopy Face Velocity (${fmt2(isFaceVel)} m/s) Governs"
                } else {
                    "ASHRAE / IMC Linear Rate (NBC India Practice) Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "IS 3103 Face Velocity (${fmt2(isFaceVel)} m/s × ${fmt2(canopyFaceAreaM2)} m² × ${fmt2(openSidesProfile.dw172Factor)}) = ${fmt0(is3103FlowM3h)} m³/h",
                        "ASHRAE / IMC Linear Cross-Check = ${fmt0(astmRes.flowM3PerHour)} m³/h",
                        "Governing India Design = ${fmt0(flow)} m³/h | IS 18271 fire suppression & ≥ 1.6 mm MS / 1.2 mm SS welded duct"
                    )
                )
            }
            CountryJurisdiction.BRAZIL -> {
                val nbrFaceVel = when (input.duty) {
                    CookingDuty.LIGHT -> 0.28
                    CookingDuty.MEDIUM -> 0.36
                    CookingDuty.HEAVY -> 0.46
                    CookingDuty.EXTRA_HEAVY -> 0.55
                }
                val nbrFaceM3h = nbrFaceVel * canopyFaceAreaM2 * openSidesProfile.dw172Factor * 3600.0 * maxEquipCoeff
                val flow = max(nbrFaceM3h, astmRes.flowM3PerHour)
                val gov = if (nbrFaceM3h >= astmRes.flowM3PerHour) {
                    "ABNT NBR 14518 / 16401 Face Capture Velocity Governs"
                } else {
                    "ASHRAE / IMC Linear Rate (ABNT Reference) Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "ABNT NBR 14518 Face Velocity (${fmt2(nbrFaceVel)} m/s × ${fmt2(canopyFaceAreaM2)} m²) = ${fmt0(nbrFaceM3h)} m³/h",
                        "ASHRAE / IMC Linear Rate = ${fmt0(astmRes.flowM3PerHour)} m³/h",
                        "Governing Brazil Design = ${fmt0(flow)} m³/h | ABNT NBR 17037 IAQ & fire suppression interlock"
                    )
                )
            }
            CountryJurisdiction.EUROPEAN_UNION -> {
                val enFlow = vdiRes.flowM3PerHour
                Triple(
                    enFlow,
                    "EN 16282-1 / EN 16282-2 (2026) Thermal Plume Balance",
                    listOf(
                        "EN 16282 Plume Formula = 180 · (${fmt1(vdiRes.sensibleConvectiveKw)} kW)^(1/3) · (H + 1.7·d_h)^(5/3) · a · f = ${fmt0(enFlow)} m³/h",
                        "EN 16282-6 Aerosol Separator & EN 16282-8 Grease-Tight Duct Check",
                        "Governing EU Design = ${fmt0(enFlow)} m³/h (${fmt0(enFlow / CFM_TO_M3H)} CFM)"
                    )
                )
            }
            CountryJurisdiction.SOUTH_AFRICA -> {
                val sansFaceVel = when (input.duty) {
                    CookingDuty.LIGHT -> 0.30
                    CookingDuty.MEDIUM -> 0.38
                    CookingDuty.HEAVY -> 0.45
                    CookingDuty.EXTRA_HEAVY -> 0.55
                }
                val sansFaceM3h = sansFaceVel * canopyFaceAreaM2 * openSidesProfile.ss53Factor * 3600.0 * maxEquipCoeff
                val flow = max(sansFaceM3h, nfpaRes.flowM3PerHour)
                val gov = if (sansFaceM3h >= nfpaRes.flowM3PerHour) {
                    "SANS 1850 Canopy Face Velocity (${fmt2(sansFaceVel)} m/s) Governs"
                } else {
                    "NFPA 96 Capture (paired with SANS 10400-T) Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "SANS 1850 Face Velocity (${fmt2(sansFaceVel)} m/s × ${fmt2(canopyFaceAreaM2)} m² × ${fmt2(openSidesProfile.ss53Factor)}) = ${fmt0(sansFaceM3h)} m³/h",
                        "NFPA 96 Open-Curtain Check = ${fmt0(nfpaRes.flowM3PerHour)} m³/h",
                        "Governing South Africa Design = ${fmt0(flow)} m³/h | SANS 10400 Part O & Part T compliance"
                    )
                )
            }
            CountryJurisdiction.KENYA_EAST_AFRICA -> {
                val flow = max(dw172Res.flowM3PerHour, nfpaRes.flowM3PerHour)
                val gov = if (nfpaRes.flowM3PerHour >= dw172Res.flowM3PerHour) {
                    "NFPA 96 Grease-Duct Fire Capture Governs"
                } else {
                    "DW/172 / EN Thermal Plume Envelope Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "NFPA 96 Fire-Safety Capture = ${fmt0(nfpaRes.flowM3PerHour)} m³/h",
                        "DW/172 / EN Thermal Plume = ${fmt0(dw172Res.flowM3PerHour)} m³/h",
                        "Governing Kenya & East Africa Design = ${fmt0(flow)} m³/h | County Fire Approval + NFPA 96"
                    )
                )
            }
            CountryJurisdiction.OTHER_AFRICA -> {
                val flow = maxOf(dw172Res.flowM3PerHour, astmRes.flowM3PerHour, nfpaRes.flowM3PerHour, vdiRes.flowM3PerHour)
                val gov = "Multi-Code Envelope (max of DW172, ASHRAE 154, NFPA 96, EN 16282)"
                Triple(
                    flow,
                    gov,
                    listOf(
                        "DW172: ${fmt0(dw172Res.flowM3PerHour)} m³/h | ASHRAE 154: ${fmt0(astmRes.flowM3PerHour)} m³/h",
                        "NFPA 96: ${fmt0(nfpaRes.flowM3PerHour)} m³/h | EN 16282: ${fmt0(vdiRes.flowM3PerHour)} m³/h",
                        "Governing Pan-African Conservative Design = ${fmt0(flow)} m³/h"
                    )
                )
            }
            CountryJurisdiction.GCC -> {
                val flow = maxOf(dw172Res.flowM3PerHour, astmRes.flowM3PerHour, nfpaRes.flowM3PerHour)
                val gov = when {
                    nfpaRes.flowM3PerHour >= dw172Res.flowM3PerHour && nfpaRes.flowM3PerHour >= astmRes.flowM3PerHour ->
                        "GCC Civil Defence / NFPA 96 Capture Governs"
                    astmRes.flowM3PerHour >= dw172Res.flowM3PerHour ->
                        "UAE FLSC / SBC 501 / ASHRAE 154 Linear Governs"
                    else -> "BESA DW/172 Thermal Plume (GCC Envelope) Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "BESA DW/172 Plume = ${fmt0(dw172Res.flowM3PerHour)} m³/h | ASHRAE 154 = ${fmt0(astmRes.flowM3PerHour)} m³/h",
                        "NFPA 96 Civil Defence Capture = ${fmt0(nfpaRes.flowM3PerHour)} m³/h",
                        "Governing GCC Design = ${fmt0(flow)} m³/h | UAE FLSC, SBC 501/801, QCDD & Ecology PCU"
                    )
                )
            }
            CountryJurisdiction.UNITED_KINGDOM -> {
                val flow = dw172Res.flowM3PerHour
                Triple(
                    flow,
                    "BESA DW/172 (2018 Latest Ed.) — ${dw172Res.governingBasis}",
                    listOf(
                        "BESA DW/172 Thermal Plume & Face Velocity = ${fmt0(flow)} m³/h (${fmt0(flow / CFM_TO_M3H)} CFM)",
                        "BS 6173 Gas Safety Interlock: extract & supply airflow proving required before burner ignition",
                        "BESA TR/19 Grease cleanouts ≤ 3.0 m & CIBSE Guide B2 balanced tempered MUA (85%)"
                    )
                )
            }
            CountryJurisdiction.AUSTRALIA -> {
                val asFaceVel = when (input.duty) {
                    CookingDuty.LIGHT -> 0.25
                    CookingDuty.MEDIUM -> 0.35
                    CookingDuty.HEAVY -> 0.45
                    CookingDuty.EXTRA_HEAVY -> 0.55
                }
                val asCapVel = when (input.duty) {
                    CookingDuty.LIGHT -> 0.25
                    CookingDuty.MEDIUM -> 0.30
                    CookingDuty.HEAVY -> 0.38
                    CookingDuty.EXTRA_HEAVY -> 0.50
                }
                val asFaceM3h = asFaceVel * canopyFaceAreaM2 * openSidesProfile.ss53Factor * 3600.0 * maxEquipCoeff
                val asCapM3h = asCapVel * openCurtainAreaM2 * 3600.0 * maxEquipCoeff
                val flow = maxOf(asFaceM3h, asCapM3h, dw172Res.flowM3PerHour)
                val gov = when {
                    asCapM3h >= asFaceM3h && asCapM3h >= dw172Res.flowM3PerHour ->
                        "AS 1668.2-2024 Perimeter Capture Velocity (${fmt2(asCapVel)} m/s) Governs"
                    asFaceM3h >= dw172Res.flowM3PerHour ->
                        "AS 1668.2-2024 Canopy Face Velocity (${fmt2(asFaceVel)} m/s) Governs"
                    else -> "AS 1668.2-2024 / Thermal Plume Check Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "AS 1668.2-2024 Face Flow (${fmt2(asFaceVel)} m/s × ${fmt2(openSidesProfile.ss53Factor)}) = ${fmt0(asFaceM3h)} m³/h",
                        "AS 1668.2-2024 Open-Perimeter Capture (${fmt2(asCapVel)} m/s) = ${fmt0(asCapM3h)} m³/h",
                        "Governing Australia Design = ${fmt0(flow)} m³/h | NCC & AS 1668.1-2015 welded grease shaft"
                    )
                )
            }
            CountryJurisdiction.NEW_ZEALAND -> {
                val nzCapVel = when (input.duty) {
                    CookingDuty.LIGHT -> 0.25
                    CookingDuty.MEDIUM -> 0.30
                    CookingDuty.HEAVY -> 0.38
                    CookingDuty.EXTRA_HEAVY -> 0.50
                }
                val nzCapM3h = nzCapVel * openCurtainAreaM2 * 3600.0 * maxEquipCoeff
                val flow = maxOf(nzCapM3h, ss53Res.flowM3PerHour, dw172Res.flowM3PerHour)
                val gov = when {
                    nzCapM3h >= dw172Res.flowM3PerHour && nzCapM3h >= ss53Res.flowM3PerHour ->
                        "NZBC G4/VM1 & AS 1668.2 Perimeter Capture Governs"
                    dw172Res.flowM3PerHour >= ss53Res.flowM3PerHour ->
                        "NZBC G4 / Thermal Plume Envelope Governs"
                    else -> "AS 1668.2 (NZ Modified) Face Velocity Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "NZBC G4/VM1 Open-Perimeter Capture (${fmt2(nzCapVel)} m/s) = ${fmt0(nzCapM3h)} m³/h",
                        "AS 1668.2 Face Check = ${fmt0(ss53Res.flowM3PerHour)} m³/h | Thermal Plume = ${fmt0(dw172Res.flowM3PerHour)} m³/h",
                        "Governing New Zealand Design = ${fmt0(flow)} m³/h | NZBC C1–C6 Fire Separation & AS 1668.1"
                    )
                )
            }
            CountryJurisdiction.SINGAPORE -> {
                val flow = max(ss53Res.flowM3PerHour, nfpaRes.flowM3PerHour)
                val gov = if (ss53Res.flowM3PerHour >= nfpaRes.flowM3PerHour) {
                    "SS 553:2016 Canopy Face Velocity (${ss53Res.governingBasis}) Governs"
                } else {
                    "SCDF Fire Code 2023 Perimeter Capture Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "SS 553:2016 (ex-SS 53) Face Velocity Flow = ${fmt0(ss53Res.flowM3PerHour)} m³/h",
                        "SCDF Fire Code 2023 Open-Curtain Check = ${fmt0(nfpaRes.flowM3PerHour)} m³/h",
                        "Governing Singapore Design = ${fmt0(flow)} m³/h | SCDF 2023 2-hr shaft + NEA PCU compliance"
                    )
                )
            }
            CountryJurisdiction.GERMANY -> {
                val flow = vdiRes.flowM3PerHour
                Triple(
                    flow,
                    "VDI 2052 / DIN EN 16282 Thermal Plume Balance",
                    listOf(
                        "VDI 2052 / DIN EN 16282 Plume = ${fmt0(flow)} m³/h (Q_c = ${fmt1(vdiRes.sensibleConvectiveKw)} kW, φ = ${fmt2(input.simultaneityFactor)})",
                        "DIN 18869-5 Flame-Arresting Aerosol Separator + MLüAR L90 Fire Shaft",
                        "Governing Germany Design = ${fmt0(flow)} m³/h | ASR A3.6 Draft ≤ 0.20 m/s"
                    )
                )
            }
            CountryJurisdiction.FRANCE -> {
                val erpFaceVel = when (input.duty) {
                    CookingDuty.LIGHT -> 0.25
                    CookingDuty.MEDIUM -> 0.35
                    CookingDuty.HEAVY -> 0.45
                    CookingDuty.EXTRA_HEAVY -> 0.55
                }
                val erpFaceM3h = erpFaceVel * canopyFaceAreaM2 * openSidesProfile.dw172Factor * 3600.0 * maxEquipCoeff
                val flow = max(vdiRes.flowM3PerHour, erpFaceM3h)
                val gov = if (vdiRes.flowM3PerHour >= erpFaceM3h) {
                    "NF EN 16282 Thermal Plume (ERP Art. GC) Governs"
                } else {
                    "French ERP Articles GC 10–11 Face Capture Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "NF EN 16282 Thermal Plume = ${fmt0(vdiRes.flowM3PerHour)} m³/h | ERP GC Face = ${fmt0(erpFaceM3h)} m³/h",
                        "Article GC 10–11: Extract fan rated 400°C / 2h (F400-120) + EI 60 shaft",
                        "Governing France Design = ${fmt0(flow)} m³/h (${fmt0(flow / CFM_TO_M3H)} CFM)"
                    )
                )
            }
            CountryJurisdiction.ITALY -> {
                val uniFaceVel = when (input.duty) {
                    CookingDuty.LIGHT -> 0.25
                    CookingDuty.MEDIUM -> 0.35
                    CookingDuty.HEAVY -> 0.45
                    CookingDuty.EXTRA_HEAVY -> 0.55
                }
                val uniFlow = uniFaceVel * canopyFaceAreaM2 * openSidesProfile.dw172Factor * 3600.0 * maxEquipCoeff
                val flow = max(vdiRes.flowM3PerHour, uniFlow)
                val gov = if (vdiRes.flowM3PerHour >= uniFlow) {
                    "UNI EN 16282 Thermal Plume (DM 08/11/2019) Governs"
                } else {
                    "UNI 10339 Canopy Face Capture Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "UNI EN 16282 Plume = ${fmt0(vdiRes.flowM3PerHour)} m³/h | UNI 10339 Face = ${fmt0(uniFlow)} m³/h",
                        "DM 08/11/2019 (VVF): Permanent gas interlock & REI 60/120 fire separation",
                        "Governing Italy Design = ${fmt0(flow)} m³/h | UNI 8723 commercial gas compliance"
                    )
                )
            }
            CountryJurisdiction.SPAIN -> {
                val uneFaceVel = when (input.duty) {
                    CookingDuty.LIGHT -> 0.28
                    CookingDuty.MEDIUM -> 0.36
                    CookingDuty.HEAVY -> 0.46
                    CookingDuty.EXTRA_HEAVY -> 0.55
                }
                val une100165M3h = uneFaceVel * canopyFaceAreaM2 * openSidesProfile.dw172Factor * 3600.0 * maxEquipCoeff
                val flow = max(vdiRes.flowM3PerHour, une100165M3h)
                val gov = if (vdiRes.flowM3PerHour >= une100165M3h) {
                    "UNE-EN 16282 Thermal Plume (CTE DB-SI) Governs"
                } else {
                    "UNE 100165 Face Capture Velocity Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "UNE-EN 16282 Plume = ${fmt0(vdiRes.flowM3PerHour)} m³/h | UNE 100165 Face = ${fmt0(une100165M3h)} m³/h",
                        "CTE DB-SI §SI-1: F400-90 exhaust fan, EI 60–120 duct & suppression > 50 kW",
                        "Governing Spain Design = ${fmt0(flow)} m³/h | RITE heat recovery & IDA filtration"
                    )
                )
            }
            CountryJurisdiction.NETHERLANDS -> {
                val flow = max(vdiRes.flowM3PerHour, dw172Res.flowM3PerHour * 0.98)
                val gov = "NEN-EN 16282 (2026) & ISSO 55 Thermal Plume Balance"
                Triple(
                    flow,
                    gov,
                    listOf(
                        "NEN-EN 16282 / ISSO 55 Plume = ${fmt0(vdiRes.flowM3PerHour)} m³/h",
                        "Bbl (ex-Bouwbesluit) WBDBO 60-min fire shaft + Omgevingswet odour check",
                        "Governing Netherlands Design = ${fmt0(flow)} m³/h"
                    )
                )
            }
            CountryJurisdiction.SWITZERLAND -> {
                val flow = max(vdiRes.flowM3PerHour, dw172Res.flowM3PerHour * 0.98)
                val gov = "SIA 382/1 & SN EN 16282 Thermal Plume (VKF 24-15)"
                Triple(
                    flow,
                    gov,
                    listOf(
                        "SN EN 16282 / SIA 382/1 Plume = ${fmt0(vdiRes.flowM3PerHour)} m³/h",
                        "VKF/AEAI 24-15: RF1 welded grease duct, EI 60–90 shaft & ≤ 3.0 m cleanouts",
                        "Governing Switzerland Design = ${fmt0(flow)} m³/h | SUVA low-draft comfort"
                    )
                )
            }
            CountryJurisdiction.NORDICS -> {
                val flow = max(vdiRes.flowM3PerHour, dw172Res.flowM3PerHour)
                val gov = if (vdiRes.flowM3PerHour >= dw172Res.flowM3PerHour) {
                    "Nordic AMA VVS / EN 16282 Thermal Plume Governs"
                } else {
                    "Nordic Minimum Face / Plume Envelope Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "EN 16282 / AMA VVS Plume = ${fmt0(vdiRes.flowM3PerHour)} m³/h | Plume/Face Check = ${fmt0(dw172Res.flowM3PerHour)} m³/h",
                        "BBR / TEK17 / BR18 / YM: EI 60–120 Imkanal duct + cold-climate HRU heat recovery",
                        "Governing Nordic Design = ${fmt0(flow)} m³/h | DCV + ≤ 0.20 m/s chef draft limit"
                    )
                )
            }
            CountryJurisdiction.TURKEY -> {
                val flow = maxOf(vdiRes.flowM3PerHour, nfpaRes.flowM3PerHour, dw172Res.flowM3PerHour)
                val gov = when {
                    nfpaRes.flowM3PerHour >= vdiRes.flowM3PerHour && nfpaRes.flowM3PerHour >= dw172Res.flowM3PerHour ->
                        "Turkish Fire Reg §57 / NFPA 96 Capture Governs"
                    vdiRes.flowM3PerHour >= dw172Res.flowM3PerHour ->
                        "TS EN 16282 Thermal Plume Balance Governs"
                    else -> "DW/172 / EN Envelope (Turkish §57) Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "TS EN 16282 Plume = ${fmt0(vdiRes.flowM3PerHour)} m³/h | Fire Reg §57 / NFPA 96 = ${fmt0(nfpaRes.flowM3PerHour)} m³/h",
                        "Binaların Yangından Korunması §57: Automatic suppression, fuel shutoff & 2-hr shaft",
                        "Governing Turkey Design = ${fmt0(flow)} m³/h"
                    )
                )
            }
            CountryJurisdiction.JAPAN -> {
                val shaseFaceVel = when (input.duty) {
                    CookingDuty.LIGHT -> 0.30
                    CookingDuty.MEDIUM -> 0.38
                    CookingDuty.HEAVY -> 0.48
                    CookingDuty.EXTRA_HEAVY -> 0.55
                }
                val shaseFaceM3h = shaseFaceVel * canopyFaceAreaM2 * openSidesProfile.ss53Factor * 3600.0 * maxEquipCoeff
                val bslFuelM3h = (input.effectiveConnectedKw * input.simultaneityFactor * 42.0 * input.fuelType.dw172ConvectiveBoost) * maxEquipCoeff
                val flow = maxOf(shaseFaceM3h, bslFuelM3h, ss53Res.flowM3PerHour)
                val gov = when {
                    bslFuelM3h >= shaseFaceM3h && bslFuelM3h >= ss53Res.flowM3PerHour ->
                        "Japan BSL Art. 28 Fuel-Combustion Exhaust (K-Factor) Governs"
                    else -> "SHASE-S 102 Face Capture Velocity (${fmt2(shaseFaceVel)} m/s) Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "SHASE-S 102 Face Capture (${fmt2(shaseFaceVel)} m/s × ${fmt2(openSidesProfile.ss53Factor)}) = ${fmt0(shaseFaceM3h)} m³/h",
                        "Japan BSL Order Art. 20-3 Fuel/Heat Waste-Gas Check = ${fmt0(bslFuelM3h)} m³/h",
                        "Governing Japan Design = ${fmt0(flow)} m³/h | Shōbōhō 1.5 mm duct + 100 mm rockwool"
                    )
                )
            }
            CountryJurisdiction.SOUTH_KOREA -> {
                val koshaVel = when (input.duty) {
                    CookingDuty.LIGHT -> 0.45
                    CookingDuty.MEDIUM -> 0.52
                    CookingDuty.HEAVY -> 0.62
                    CookingDuty.EXTRA_HEAVY -> 0.70
                }
                val koshaFlow = koshaVel * canopyFaceAreaM2 * openSidesProfile.ss53Factor * 3600.0 * maxEquipCoeff
                val flow = max(koshaFlow, ss53Res.flowM3PerHour)
                Triple(
                    flow,
                    "KOSHA Kitchen Ventilation Guide (${fmt2(koshaVel)} m/s Capture)",
                    listOf(
                        "KOSHA Occupational Fume Control (${fmt2(koshaVel)} m/s × ${fmt2(canopyFaceAreaM2)} m² × ${fmt2(openSidesProfile.ss53Factor)}) = ${fmt0(koshaFlow)} m³/h",
                        "Korean Mechanical Standards & NFPC 101 Type K Hood Suppression",
                        "Governing South Korea Design = ${fmt0(flow)} m³/h"
                    )
                )
            }
            CountryJurisdiction.HONG_KONG -> {
                val hkFaceVel = when (input.duty) {
                    CookingDuty.LIGHT -> 0.35
                    CookingDuty.MEDIUM -> 0.42
                    CookingDuty.HEAVY -> 0.50
                    CookingDuty.EXTRA_HEAVY -> 0.58
                }
                val hkFaceM3h = hkFaceVel * canopyFaceAreaM2 * openSidesProfile.ss53Factor * 3600.0 * maxEquipCoeff
                val flow = maxOf(hkFaceM3h, ss53Res.flowM3PerHour, nfpaRes.flowM3PerHour)
                val gov = when {
                    hkFaceM3h >= nfpaRes.flowM3PerHour && hkFaceM3h >= ss53Res.flowM3PerHour ->
                        "FEHD / FSD COP Face Velocity (${fmt2(hkFaceVel)} m/s) Governs"
                    else -> "Cap. 123F / FSD Perimeter Capture Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "FEHD Cap. 132X Face Capture (${fmt2(hkFaceVel)} m/s) = ${fmt0(hkFaceM3h)} m³/h",
                        "Buildings Dept Cap. 123F & FSD COP Capture Check = ${fmt0(nfpaRes.flowM3PerHour)} m³/h",
                        "Governing Hong Kong Design = ${fmt0(flow)} m³/h | EPD Hydro-Vent / ESP + Carbon PCU"
                    )
                )
            }
            CountryJurisdiction.TAIWAN -> {
                val twFaceVel = when (input.duty) {
                    CookingDuty.LIGHT -> 0.40
                    CookingDuty.MEDIUM -> 0.48
                    CookingDuty.HEAVY -> 0.55
                    CookingDuty.EXTRA_HEAVY -> 0.65
                }
                val twFaceM3h = twFaceVel * canopyFaceAreaM2 * openSidesProfile.ss53Factor * 3600.0 * maxEquipCoeff
                val flow = maxOf(twFaceM3h, ss53Res.flowM3PerHour, nfpaRes.flowM3PerHour)
                Triple(
                    flow,
                    "Taiwan Building Tech Regs / CNS (${fmt2(twFaceVel)} m/s Face Capture)",
                    listOf(
                        "CNS / Building Tech Regs Face Flow (${fmt2(twFaceVel)} m/s) = ${fmt0(twFaceM3h)} m³/h",
                        "EPA Catering Air Pollution Control (ESP / Wet Scrubber + Carbon)",
                        "Governing Taiwan Design = ${fmt0(flow)} m³/h"
                    )
                )
            }
            CountryJurisdiction.MALAYSIA -> {
                val flow = maxOf(ss53Res.flowM3PerHour, nfpaRes.flowM3PerHour, astmRes.flowM3PerHour)
                val gov = when {
                    nfpaRes.flowM3PerHour >= ss53Res.flowM3PerHour && nfpaRes.flowM3PerHour >= astmRes.flowM3PerHour ->
                        "Bomba / NFPA 96 Perimeter Capture Governs"
                    ss53Res.flowM3PerHour >= astmRes.flowM3PerHour ->
                        "MS 1525 / UBBL Canopy Face Velocity Governs"
                    else -> "ASHRAE 154 Linear Check (MS 1525) Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "MS 1525 / UBBL Face Capture = ${fmt0(ss53Res.flowM3PerHour)} m³/h",
                        "Bomba NFPA 96 Capture = ${fmt0(nfpaRes.flowM3PerHour)} m³/h | ASHRAE 154 = ${fmt0(astmRes.flowM3PerHour)} m³/h",
                        "Governing Malaysia Design = ${fmt0(flow)} m³/h | UL 300 & 2-hr Bomba shaft"
                    )
                )
            }
            CountryJurisdiction.INDONESIA -> {
                val sniVel = when (input.duty) {
                    CookingDuty.LIGHT -> 0.28
                    CookingDuty.MEDIUM -> 0.36
                    CookingDuty.HEAVY -> 0.45
                    CookingDuty.EXTRA_HEAVY -> 0.55
                }
                val sniM3h = sniVel * canopyFaceAreaM2 * openSidesProfile.ss53Factor * 3600.0 * maxEquipCoeff
                val flow = maxOf(sniM3h, nfpaRes.flowM3PerHour, astmRes.flowM3PerHour)
                val gov = if (sniM3h >= nfpaRes.flowM3PerHour && sniM3h >= astmRes.flowM3PerHour) {
                    "SNI 03-6572-2001 Canopy Face Capture (${fmt2(sniVel)} m/s) Governs"
                } else {
                    "Permen PUPR / NFPA 96 Capture Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "SNI 03-6572-2001 Face Capture (${fmt2(sniVel)} m/s) = ${fmt0(sniM3h)} m³/h",
                        "NFPA 96 / ASHRAE 154 Cross-Check = ${fmt0(max(nfpaRes.flowM3PerHour, astmRes.flowM3PerHour))} m³/h",
                        "Governing Indonesia Design = ${fmt0(flow)} m³/h | Damkar fire safety & ESP/Carbon"
                    )
                )
            }
            CountryJurisdiction.THAILAND -> {
                val flow = maxOf(astmRes.flowM3PerHour, nfpaRes.flowM3PerHour, ss53Res.flowM3PerHour)
                val gov = when {
                    nfpaRes.flowM3PerHour >= astmRes.flowM3PerHour && nfpaRes.flowM3PerHour >= ss53Res.flowM3PerHour ->
                        "Ministerial Reg. 39 / NFPA 96 Capture Governs"
                    astmRes.flowM3PerHour >= ss53Res.flowM3PerHour ->
                        "EIT HVAC / ASHRAE 154 Linear Rate Governs"
                    else -> "EIT Canopy Face Velocity Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "EIT / ASHRAE 154 Linear = ${fmt0(astmRes.flowM3PerHour)} m³/h | NFPA 96 = ${fmt0(nfpaRes.flowM3PerHour)} m³/h",
                        "Ministerial Reg. No. 39 Welded Shaft + UL 300 Suppression",
                        "Governing Thailand Design = ${fmt0(flow)} m³/h"
                    )
                )
            }
            CountryJurisdiction.PHILIPPINES -> {
                val flow = max(astmRes.flowM3PerHour, nfpaRes.flowM3PerHour)
                val gov = if (nfpaRes.flowM3PerHour >= astmRes.flowM3PerHour) {
                    "RA 9514 IRR §10.2.7.5 / NFPA 96 Capture Governs"
                } else {
                    "PMEC / ASHRAE 154 Linear Rate Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "PMEC / ASHRAE 154 Linear = ${fmt0(astmRes.flowM3PerHour)} m³/h",
                        "RA 9514 BFP Fire Code / NFPA 96 Capture = ${fmt0(nfpaRes.flowM3PerHour)} m³/h",
                        "Governing Philippines Design = ${fmt0(flow)} m³/h | UL 300 & LPG shunt-trip"
                    )
                )
            }
            CountryJurisdiction.VIETNAM -> {
                val flow = maxOf(vdiRes.flowM3PerHour, nfpaRes.flowM3PerHour, dw172Res.flowM3PerHour)
                val gov = when {
                    nfpaRes.flowM3PerHour >= vdiRes.flowM3PerHour && nfpaRes.flowM3PerHour >= dw172Res.flowM3PerHour ->
                        "QCVN 06:2022/BXD / NFPA 96 Capture Governs"
                    vdiRes.flowM3PerHour >= dw172Res.flowM3PerHour ->
                        "TCVN 5687:2024 Thermal Plume Balance Governs"
                    else -> "TCVN 5687 / DW172 Plume Envelope Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "TCVN 5687:2024 Plume = ${fmt0(vdiRes.flowM3PerHour)} m³/h | QCVN 06 Capture = ${fmt0(nfpaRes.flowM3PerHour)} m³/h",
                        "QCVN 06:2022/BXD EI 60–120 Fire-Rated Duct + PCCC Fire Suppression",
                        "Governing Vietnam Design = ${fmt0(flow)} m³/h"
                    )
                )
            }
            CountryJurisdiction.MEXICO -> {
                val flow = max(astmRes.flowM3PerHour, nfpaRes.flowM3PerHour)
                val gov = if (astmRes.flowM3PerHour >= nfpaRes.flowM3PerHour) {
                    "NTC-CDMX / ASHRAE 154 Linear Rate Governs"
                } else {
                    "NOM-002-STPS / NFPA 96 Capture Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "ASHRAE 154 / NTC Linear = ${fmt0(astmRes.flowM3PerHour)} m³/h | NOM-002-STPS / NFPA 96 = ${fmt0(nfpaRes.flowM3PerHour)} m³/h",
                        "Protección Civil UL 300 Suppression & Gas Solenoid Interlock",
                        "Governing Mexico Design = ${fmt0(flow)} m³/h"
                    )
                )
            }
            CountryJurisdiction.CHILE_ANDEAN -> {
                val flow = max(astmRes.flowM3PerHour, nfpaRes.flowM3PerHour)
                val gov = if (astmRes.flowM3PerHour >= nfpaRes.flowM3PerHour) {
                    "OGUC / NSR-10 & ASHRAE 154 Linear Governs"
                } else {
                    "NFPA 96 / SEC DS 66 Capture Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "ASHRAE 154 Linear = ${fmt0(astmRes.flowM3PerHour)} m³/h | NFPA 96 = ${fmt0(nfpaRes.flowM3PerHour)} m³/h",
                        "OGUC / SEC DS 66 / NSR-10 Fire-Rated Shaft + Andean Seismic Bracing",
                        "Governing Chile & Andean Design = ${fmt0(flow)} m³/h"
                    )
                )
            }
            CountryJurisdiction.EGYPT_LEVANT -> {
                val flow = maxOf(dw172Res.flowM3PerHour, astmRes.flowM3PerHour, nfpaRes.flowM3PerHour)
                val gov = when {
                    nfpaRes.flowM3PerHour >= dw172Res.flowM3PerHour && nfpaRes.flowM3PerHour >= astmRes.flowM3PerHour ->
                        "Civil Defence / NFPA 96 Capture Governs"
                    astmRes.flowM3PerHour >= dw172Res.flowM3PerHour ->
                        "ECP 304 / ASHRAE 154 Linear Governs"
                    else -> "DW/172 Thermal Plume (ECP 304) Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "ECP 304 / ASHRAE 154 = ${fmt0(astmRes.flowM3PerHour)} m³/h | DW/172 = ${fmt0(dw172Res.flowM3PerHour)} m³/h",
                        "Egyptian/Jordanian/Lebanese Civil Defence NFPA 96 Capture = ${fmt0(nfpaRes.flowM3PerHour)} m³/h",
                        "Governing Egypt & Levant Design = ${fmt0(flow)} m³/h | Ecology PCU & Cooled MUA"
                    )
                )
            }
            CountryJurisdiction.ISRAEL -> {
                val flow = max(nfpaRes.flowM3PerHour, astmRes.flowM3PerHour)
                val gov = if (nfpaRes.flowM3PerHour >= astmRes.flowM3PerHour) {
                    "TI 1001 Part 6 / NFPA 96 Capture Governs"
                } else {
                    "ASHRAE 154 Linear (TI 1001-6 Reference) Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "TI 1001 Part 6 / NFPA 96 Capture = ${fmt0(nfpaRes.flowM3PerHour)} m³/h",
                        "ASHRAE 154 Linear Check = ${fmt0(astmRes.flowM3PerHour)} m³/h",
                        "Governing Israel Design = ${fmt0(flow)} m³/h | Fire & Rescue UL 300 + Gas Interlock"
                    )
                )
            }
            CountryJurisdiction.PAKISTAN -> {
                val flow = maxOf(astmRes.flowM3PerHour, nfpaRes.flowM3PerHour, dw172Res.flowM3PerHour)
                val gov = when {
                    nfpaRes.flowM3PerHour >= astmRes.flowM3PerHour && nfpaRes.flowM3PerHour >= dw172Res.flowM3PerHour ->
                        "BCP 2016 / NFPA 96 Capture Governs"
                    astmRes.flowM3PerHour >= dw172Res.flowM3PerHour ->
                        "PEC / ASHRAE 154 Linear Rate Governs"
                    else -> "DW/172 Thermal Plume (BCP Envelope) Governs"
                }
                Triple(
                    flow,
                    gov,
                    listOf(
                        "BCP 2016 / NFPA 96 Capture = ${fmt0(nfpaRes.flowM3PerHour)} m³/h",
                        "PEC / ASHRAE 154 = ${fmt0(astmRes.flowM3PerHour)} m³/h | DW/172 = ${fmt0(dw172Res.flowM3PerHour)} m³/h",
                        "Governing Pakistan Design = ${fmt0(flow)} m³/h | UL 300 & Cooled Summer MUA"
                    )
                )
            }
        }

        val flowCfm = flowM3h / CFM_TO_M3H
        val flowLs = flowM3h * M3H_TO_LS
        val flowM3s = flowM3h / 3600.0
        val faceVel = flowM3s / canopyFaceAreaM2
        val capVel = flowM3s / openCurtainAreaM2
        val ductVel = flowM3s / ductAreaM2
        val ductFpm = ductVel * MS_TO_FPM
        val muaM3h = flowM3h * input.makeUpAirRatio
        val muaCfm = muaM3h / CFM_TO_M3H

        val meetsMin = ductVel >= jurisdiction.minDuctVelocityMs
        val exceedsMax = ductVel > jurisdiction.maxDuctVelocityMs

        val notes = buildList {
            add("Active Jurisdiction: ${jurisdiction.countryName} (${jurisdiction.governingCodes}).")
            if (!meetsMin) {
                add("ALERT: Duct velocity ${fmt2(ductVel)} m/s (${fmt0(ductFpm)} fpm) is below ${jurisdiction.countryName} minimum of ${fmt2(jurisdiction.minDuctVelocityMs)} m/s.")
            } else if (exceedsMax) {
                add("WARNING: Duct velocity ${fmt2(ductVel)} m/s exceeds ${jurisdiction.countryName} suggested upper limit (${fmt2(jurisdiction.maxDuctVelocityMs)} m/s); enlarge duct to curb noise/static.")
            } else {
                add("Duct velocity ${fmt2(ductVel)} m/s (${fmt0(ductFpm)} fpm) satisfies ${jurisdiction.shortCode} range (${fmt2(jurisdiction.minDuctVelocityMs)}–${fmt2(jurisdiction.maxDuctVelocityMs)} m/s).")
            }
            addAll(jurisdiction.regulatoryHighlights)
        }

        return CountryCalculationResult(
            jurisdiction = jurisdiction,
            flowM3PerHour = flowM3h,
            flowCfm = flowCfm,
            flowLitersPerSec = flowLs,
            flowM3PerSec = flowM3s,
            faceVelocityMs = faceVel,
            captureVelocityMs = capVel,
            ductVelocityMs = ductVel,
            ductVelocityFpm = ductFpm,
            makeUpAirM3PerHour = muaM3h,
            makeUpAirCfm = muaCfm,
            meetsCountryMinDuctVelocity = meetsMin,
            exceedsCountryMaxDuctVelocity = exceedsMax,
            governingBasis = basis,
            formulaBreakdown = breakdown,
            regulatoryNotes = notes
        )
    }

    /**
     * Computes DW172 overhang suggestions and auto-calculated hood dimensions from the
     * equipment schedule dimensions (L_equip, D_equip) and recommends the optimal canopy type.
     */
    fun recommendHoodType(input: HoodCalculationInput): HoodRecommendation {
        val apps = if (input.useApplianceSchedule && input.appliances.isNotEmpty()) {
            input.appliances
        } else {
            emptyList()
        }

        val hasSolidFuel = input.fuelType == FuelType.SOLID_FUEL ||
            apps.any { it.fuelType == FuelType.SOLID_FUEL || it.duty == CookingDuty.EXTRA_HEAVY }
        val hasHeavyGrease = input.duty == CookingDuty.HEAVY ||
            apps.any { it.duty == CookingDuty.HEAVY }
        val isDishwasherOnly = apps.isNotEmpty() && apps.all { it.isDishwasherEquipment }
        val hasHighPressureSteam = apps.any { it.highPressureSteam }
        val hasTrolleyWasher = apps.any { it.name.contains("Trolley", ignoreCase = true) || it.name.contains("Cart", ignoreCase = true) }
        val steamOnly = apps.isNotEmpty() && apps.all { it.isSteamOrVapourOnly }
        val hasSteamEquipment = apps.any { it.isSteamOrVapourOnly }
        val totalKw = input.effectiveConnectedKw

        // Equipment footprint from entered equipment dimensions
        val totalEquipLenMm = if (apps.isNotEmpty()) {
            apps.sumOf { it.lengthMm * it.quantity }.coerceIn(400.0, 18000.0)
        } else {
            (input.hoodLengthM * 1000.0 - 2.0 * input.overhangM * 1000.0).coerceAtLeast(600.0)
        }
        val maxEquipDepthMm = if (apps.isNotEmpty()) {
            apps.maxOf { it.depthMm }.coerceIn(400.0, 3500.0)
        } else {
            (input.hoodDepthM * 1000.0 - input.overhangM * 1000.0).coerceAtLeast(500.0)
        }

        // DW172 (2018) minimum side/front overhang suggestions:
        val recommendedOverhangMm = when {
            hasTrolleyWasher -> 400
            hasHighPressureSteam -> 350
            hasSolidFuel -> 300
            hasHeavyGrease -> 250
            hasSteamEquipment -> 200
            else -> 150
        }

        // Auto-calculate Hood Length & Depth per DW172 overhang and selected HoodType
        val overhangM = recommendedOverhangMm / 1000.0
        val equipLenM = totalEquipLenMm / 1000.0
        val equipDepthM = maxEquipDepthMm / 1000.0

        val autoHoodLengthM = when (input.hoodType) {
            HoodType.DOUBLE_ISLAND -> (equipLenM / 2.0).coerceAtLeast(1.0) + 2.0 * overhangM
            HoodType.VENTILATED_CEILING -> equipLenM + 2.0 * max(0.30, overhangM)
            HoodType.OUTDOOR_PATIO -> equipLenM + 2.0 * max(0.25, overhangM)
            else -> equipLenM + 2.0 * overhangM
        }
        val autoHoodDepthM = when (input.hoodType) {
            HoodType.ISLAND_SINGLE, HoodType.PASSOVER -> equipDepthM + 2.0 * overhangM
            HoodType.OUTDOOR_PATIO -> equipDepthM + 2.0 * max(0.25, overhangM)
            HoodType.DOUBLE_ISLAND -> (equipDepthM * 2.0) + 2.0 * overhangM
            HoodType.BACKSHELF -> (equipDepthM * 0.85).coerceAtLeast(0.55)
            HoodType.EYEBROW -> (equipDepthM * 0.55).coerceAtLeast(0.45)
            HoodType.VENTILATED_CEILING -> equipDepthM + 2.0 * max(0.30, overhangM)
            else -> equipDepthM + overhangM
        }

        val hasGasFuel = input.fuelType == FuelType.GAS ||
            apps.any { it.fuelType == FuelType.GAS }
        val hasHeavyOrMediumGrease = hasHeavyGrease ||
            input.duty == CookingDuty.MEDIUM ||
            apps.any { it.duty == CookingDuty.MEDIUM || it.duty == CookingDuty.HEAVY }
        val isOvenOrWasherDoorOnly = apps.isNotEmpty() && apps.all {
            it.isDishwasherEquipment ||
                it.name.contains("Oven", ignoreCase = true) ||
                it.name.contains("Combi", ignoreCase = true)
        }
        val wideCookingBlock = equipDepthM >= 1.5 || totalKw >= 85.0
        // Condensate hood is ONLY suggested when dishwashers/warewashers only (never when cooking equipment is added)
        val suggestedType = when {
            isDishwasherOnly -> HoodType.CONDENSATE_HOOD
            hasSolidFuel -> HoodType.WATER_MIST_WASH_HOOD
            steamOnly -> HoodType.TYPE_II_HEAT_EXHAUST
            input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN && input.clearanceHeightM >= 1.40 ->
                HoodType.VENTILATED_CEILING
            wideCookingBlock -> HoodType.DOUBLE_ISLAND
            input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN && equipDepthM >= 1.15 ->
                HoodType.ISLAND_SINGLE
            hasHeavyGrease -> HoodType.WALL_CANOPY
            apps.isNotEmpty() && !steamOnly && totalKw <= 32.0 && equipDepthM <= 0.85 && input.clearanceHeightM <= 0.95 ->
                HoodType.BACKSHELF
            else -> HoodType.WALL_CANOPY
        }

        val isTypeII = input.hoodType == HoodType.CONDENSATE_HOOD || input.hoodType == HoodType.TYPE_II_HEAT_EXHAUST
        val treatmentSuffix = if (!isTypeII && input.treatmentOption != HoodTreatmentOption.NO_OPTION) {
            " + ${input.treatmentOption.label}"
        } else {
            ""
        }

        val canopyClassTitle = when {
            isDishwasherOnly && hasHighPressureSteam ->
                "Type II High-Pressure Steam Condensate Canopy (Deep Apron + Demister Vanes + Pigtail Collar)"
            input.hoodType == HoodType.VENTLESS_RECIRCULATING ->
                "Ventless (Recirculating) Hood — Baffle + HEPA + Activated Carbon + Inbuilt UL 300 Suppression"
            hasSolidFuel ->
                "Solid Fuel Water-Mist / Wash-Down Type I Canopy (Spark Arrestors & Flue Cooling)$treatmentSuffix"
            input.hoodType == HoodType.WATER_MIST_WASH_HOOD ->
                "Water-Mist / Wash-Down Type I Canopy (Cooling Spray + Spark Arrestors)$treatmentSuffix"
            input.hoodType == HoodType.ADVANCED_FILTRATION_HOOD ->
                "UV-C / Ozone / ESP / Carbon Integrated Filtration Type I Hood$treatmentSuffix"
            input.hoodType == HoodType.OUTDOOR_PATIO ->
                "Outdoor / Covered Patio Corrosion-Resistant SS 316L Type I Hood$treatmentSuffix"
            input.hoodType == HoodType.EYEBROW ->
                "Compact Door-Front Eyebrow Capture Canopy$treatmentSuffix"
            input.hoodType == HoodType.PASSOVER ->
                "Passover Counter Dual-Face Plating & Pass-Through Canopy$treatmentSuffix"
            input.hoodType == HoodType.TYPE_II_HEAT_EXHAUST ->
                "Type II Heat Removal / Exhaust-Only Canopy (Non-Grease Sensible Heat & Steam)"
            input.hoodType == HoodType.VENTILATED_CEILING -> "Ventilated Ceiling Plenum System$treatmentSuffix (DW172 / VDI 2052)"
            isDishwasherOnly || input.hoodType == HoodType.CONDENSATE_HOOD -> "Type II Dishwasher Condensate Canopy (Sloped Perimeter Gutter & Drain)"
            hasHeavyGrease -> "Type I Heavy-Duty Deep-Plenum Grease Canopy$treatmentSuffix"
            input.duty == CookingDuty.LIGHT -> "Type I Light-Duty Canopy$treatmentSuffix"
            else -> "Type I Standard Commercial Grease Canopy$treatmentSuffix"
        }

        val treatmentSpec = when (input.treatmentOption) {
            HoodTreatmentOption.NO_OPTION -> ""
            HoodTreatmentOption.UVC -> " + UL-listed UV-C photolysis cassettes (ozone/grease oxidation with filter interlock)"
            HoodTreatmentOption.WATER_MIST -> " + Continuous Water Mist spark-arrestor & flue-cooling curtain (mandatory for Solid Fuel)"
            HoodTreatmentOption.WATER_WASH -> " + Automated hot-water/detergent wash-down plenum manifold & drain"
            HoodTreatmentOption.UVC_MISTY_COMBINED -> " + Combined UV-C photolysis lamps + fine mist vapour conditioning"
            HoodTreatmentOption.UVC_WATER_WASH -> " + UV-C grease oxidation paired with automated plenum water-wash"
            HoodTreatmentOption.WATER_WASH_MISTY -> " + Automated water-wash cycle combined with continuous mist scrubbing"
            HoodTreatmentOption.UVC_WATER_WASH_MISTY -> " + Tri-stage UV-C photolysis + automated water-wash + mist scrubbing"
        }

        val filtrationSpec = when {
            (isDishwasherOnly || input.hoodType == HoodType.CONDENSATE_HOOD) && hasHighPressureSteam ->
                "Baffle-free SS 304/316 moisture-eliminator demister vanes, ≥ 350–400 mm deep front apron, 4-sided sloped gutter & 25 mm indirect drain + direct pigtail machine venturi ducts."
            input.hoodType == HoodType.VENTLESS_RECIRCULATING ->
                "Self-contained 4-stage module: UL 1046 stainless baffle/mesh pre-filter → Electrostatic/MERV particulate → H13 HEPA → Pelletized Activated Carbon odor bed + FACTORY-INBUILT UL 300/300A suppression & differential pressure filter interlocks."
            input.hoodType == HoodType.TYPE_II_HEAT_EXHAUST ->
                "Non-grease SS 304/316 exhaust plenum without grease baffles (optional stainless demister vanes for light steam); no UL 300 grease suppression required when non-grease."
            input.hoodType == HoodType.WATER_MIST_WASH_HOOD || hasSolidFuel ->
                "Heavy-duty UL 1046 spark-arrestor baffles + continuous cooling water-mist manifold$treatmentSpec; dedicated welded black-iron/SS riser."
            input.hoodType == HoodType.ADVANCED_FILTRATION_HOOD ->
                "UL 1046 baffle/cyclone primary grease separation + integrated UV-C / Ozone / ESP / Activated Carbon cartridges$treatmentSpec."
            input.hoodType == HoodType.VENTILATED_CEILING -> "Modular stainless extract/supply cassettes with UL 1046 cyclone/baffle cartridges$treatmentSpec."
            isDishwasherOnly || input.hoodType == HoodType.CONDENSATE_HOOD -> "Baffle-free stainless plenum with sloped perimeter condensate gutter & 15–25 mm indirect drain pipe (IMC §507.3)."
            hasHeavyGrease -> "High-efficiency UL 1046 stainless steel baffle filters (≥ 500 mm deep plenum)$treatmentSpec."
            else -> "45° angled UL 1046 stainless flame-shield baffle filters with grease tray$treatmentSpec."
        }

        val rationale = when {
            input.hoodType == HoodType.VENTLESS_RECIRCULATING ->
                "Self-contained recirculating filtration (Baffle + HEPA + Carbon) for locations without exterior duct routes — strictly suited to electric appliances with inbuilt UL 300 fire suppression (gas & solid fuel prohibited)."
            input.hoodType == HoodType.WATER_MIST_WASH_HOOD ->
                "Fine water-mist spray cools high-temperature exhaust gases, suppresses charcoal/wood sparks, and assists plenum grease wash-down."
            input.hoodType == HoodType.ADVANCED_FILTRATION_HOOD ->
                "Integrated UV-C / Ozone / ESP / Carbon filtration breaks down grease aerosols and odors directly inside the hood for strict dense-urban or high-rise discharge limits."
            input.hoodType == HoodType.EYEBROW ->
                "Compact eyebrow hood mounts directly above combi/deck oven or dishwasher doors to intercept intermittent heat and steam bursts on door opening."
            input.hoodType == HoodType.PASSOVER ->
                "Passover canopy sits over counter-height service/plating pass-throughs where chefs and servers transfer plated food between kitchen and dining sides."
            input.hoodType == HoodType.TYPE_II_HEAT_EXHAUST ->
                "Type II heat-removal hood extracts sensible heat, light fumes, and steam from non-grease ovens, warmers, and steamers without heavy grease baffles."
            input.hoodType == HoodType.OUTDOOR_PATIO ->
                "Corrosion-resistant SS 316L covered patio canopy with expanded overhang (${max(250, recommendedOverhangMm)} mm) and +32–35% wind/weather capture margin."
            isDishwasherOnly && hasHighPressureSteam ->
                "High-pressure steam warewashers (Pot / Tray / Trolley / Flight) eject dense 82–90 °C flash steam jets on door/tunnel opening—provide ${recommendedOverhangMm} mm door overhang, deep capture apron, demister drain, and VFD purge boost."
            hasSolidFuel -> "Solid fuel / charcoal / wood equipment generates sparks and intense heat—DW172 requires ≥ ${recommendedOverhangMm} mm overhang and exclusive Water Mist protection."
            isDishwasherOnly -> "Dishwashers emit non-grease steam surges on door opening—DW172 & IMC §507.3 require a Type II Condensate Hood with ≥ 200 mm overhang & drain (no cooking equipment permitted)."
            input.hoodType == HoodType.VENTILATED_CEILING -> "Ventilated Ceiling installed at ${fmt2(input.ventilatedCeilingHeightM)} m (H = ${fmt2(input.clearanceHeightM)} m plume rise) eliminates canopy bulk with ≥ 300 mm capture margin."
            hasHeavyGrease -> "Chargrills / wok burners create high-velocity thermal plumes—DW172 recommends ≥ 250 mm overhang and a deep-plenum Type I canopy."
            hasSteamEquipment -> "Cooking line includes steam/combi equipment—DW172 recommends ${recommendedOverhangMm} mm overhang under a Type I canopy to capture door-opening steam surges."
            else -> "Standard light/medium cooking line (${fmt1(totalKw)} kW) is served by a Wall or Island Type I canopy with 150 mm DW172 side/front overhang."
        }

        val matchesCurrent = input.hoodType == suggestedType ||
            (suggestedType == HoodType.WALL_CANOPY && input.hoodType in listOf(
                HoodType.ISLAND_SINGLE,
                HoodType.WATER_MIST_WASH_HOOD,
                HoodType.ADVANCED_FILTRATION_HOOD,
                HoodType.OUTDOOR_PATIO,
                HoodType.PASSOVER,
                HoodType.EYEBROW
            ) && !hasSolidFuel) ||
            (suggestedType == HoodType.WATER_MIST_WASH_HOOD && input.hoodType == HoodType.WALL_CANOPY) ||
            (input.hoodType == HoodType.VENTILATED_CEILING && !hasSolidFuel && !isDishwasherOnly)

        val actualOverhangMm = (input.overhangM * 1000.0).roundToInt()
        val warning = when {
            input.hoodType == HoodType.VENTLESS_RECIRCULATING && hasSolidFuel ->
                "CRITICAL PROHIBITION: Solid fuel (wood/charcoal/tandoor) is STRICTLY BANNED under Ventless (Recirculating) Hoods — toxic CO, sparks, and carbon-bed ignition hazard. Switch to Water-Mist Type I ducted hood."
            input.hoodType == HoodType.VENTLESS_RECIRCULATING && hasGasFuel ->
                "GAS PROHIBITION WARNING: Gas-operated appliances must NOT be used under a Ventless (Recirculating) Hood (CO/NO₂ recirculates back into kitchen & high flue heat ignites carbon filters; violates UL 710B/IMC/NFPA 96). Switch to electric/induction appliances OR review mandatory AHJ variance safeguards below."
            input.hoodType == HoodType.TYPE_II_HEAT_EXHAUST && (hasSolidFuel || hasHeavyOrMediumGrease) ->
                "GREASE CODE VIOLATION: Type II Heat Removal Hoods are restricted to non-grease/low-grease equipment only (no fryers, griddles, chargrills, or solid fuel). Switch to a Type I canopy."
            input.hoodType == HoodType.EYEBROW && !isOvenOrWasherDoorOnly && apps.isNotEmpty() ->
                "Eyebrow Hoods are compact canopies engineered for oven/dishwasher doors — switch to a Wall or Island Canopy for open cooklines."
            (hasSolidFuel || hasHeavyGrease) && input.hoodType == HoodType.BACKSHELF ->
                "Backshelf hood is NOT suitable for Chargrills, Woks, or Solid Fuel equipment; switch to a full Wall or Island Canopy."
            input.hoodType == HoodType.CONDENSATE_HOOD && !isDishwasherOnly && apps.isNotEmpty() ->
                "Type II Condensate Hood cannot be used with cooking equipment. Use warewashers only or switch to a Type I hood."
            hasSolidFuel && input.hoodType == HoodType.VENTILATED_CEILING ->
                "Solid fuel appliances (charcoal/wood/tandoor) require a dedicated UL 710 / NFPA 96 Type I canopy with Water Mist rather than an open ventilated ceiling."
            !input.autoSizeHoodFromEquipment && actualOverhangMm < recommendedOverhangMm ->
                "Manual overhang ($actualOverhangMm mm) is below the $recommendedOverhangMm mm DW172 recommendation for these appliances."
            else -> null
        }

        return HoodRecommendation(
            suggestedHoodType = suggestedType,
            canopyClassTitle = canopyClassTitle,
            filtrationSpec = filtrationSpec,
            recommendedOverhangMm = recommendedOverhangMm,
            totalEquipmentLengthMm = totalEquipLenMm,
            maxEquipmentDepthMm = maxEquipDepthMm,
            autoCalculatedHoodLengthM = autoHoodLengthM,
            autoCalculatedHoodDepthM = autoHoodDepthM,
            rationale = rationale,
            matchesCurrentSelection = matchesCurrent,
            warningIfMismatch = warning
        )
    }

    fun computeSteamCaptureGuidance(
        input: HoodCalculationInput,
        primary: StandardCalculationResult,
        rec: HoodRecommendation
    ): SteamCaptureGuidance {
        val apps = if (input.useApplianceSchedule) input.appliances else emptyList()
        val steamApps = apps.filter { it.isSteamOrVapourOnly || it.isDishwasherEquipment || it.highPressureSteam }
        val isCondensate = input.hoodType == HoodType.CONDENSATE_HOOD
        val hasHighPressure = steamApps.any { it.highPressureSteam }
        val hasAnySteam = isCondensate || steamApps.isNotEmpty()

        if (!hasAnySteam) {
            return SteamCaptureGuidance(hasAnyWarewasherOrSteam = false)
        }

        val hasTrolley = steamApps.any { it.name.contains("Trolley", ignoreCase = true) || it.name.contains("Cart", ignoreCase = true) }
        val hasTrayOrFlight = steamApps.any {
            it.name.contains("Tray", ignoreCase = true) ||
                it.name.contains("Flight", ignoreCase = true) ||
                it.name.contains("Conveyor", ignoreCase = true)
        }
        val hasPotWasher = steamApps.any { it.name.contains("Pot", ignoreCase = true) }

        val targetOverhang = when {
            hasTrolley -> 400
            hasHighPressure -> 350
            else -> maxOf(200, rec.recommendedOverhangMm)
        }
        val targetFaceVel = when {
            hasTrolley -> 0.55
            hasHighPressure -> 0.50
            else -> 0.35
        }
        val targetCapVel = if (hasHighPressure) 0.45 else 0.30
        val surgeMultiplier = maxOf(
            if (hasHighPressure) 1.45 else 1.20,
            steamApps.maxOfOrNull { it.airflowCoefficient } ?: 1.20
        )

        val assumptions = mutableListOf(
            "Thermal & Pressurized Rinse State: Commercial warewashers/pot/tray/trolley washers operate with 60–65 °C wash tanks and 82–90 °C (180–194 °F) pressurized sanitization final rinse jets (1.5–3.5 bar nozzle pressure or live steam boiler feed).",
            "Flash-Steam Surge on Door / Tunnel Opening: Saturated vapour plume (95–100% RH at 70–85 °C) expands upward and outward at 0.6–1.2 m/s initial momentum, requiring ${fmt2(surgeMultiplier)}× surge airflow coefficient and deep skirt containment.",
            "Type II Non-Grease Separation (IMC §507.3): Warewashing vapour contains steam & mild detergent without grease particulates; grease baffle filters are omitted (use open moisture-eliminator demister plates) to avoid choking airflow and causing perimeter spillover."
        )
        if (hasHighPressure) {
            assumptions.add("Zero-Spillage Canopy Target: Maintain ≥ ${fmt2(targetFaceVel)} m/s canopy face velocity (current ${fmt2(primary.faceVelocityMs)} m/s) and ≥ ${fmt2(targetCapVel)} m/s open-curtain capture (current ${fmt2(primary.captureVelocityMs)} m/s) with ${targetOverhang} mm overhang.")
        }

        val suggestions = mutableListOf(
            "Deep Apron Skirt & ${targetOverhang} mm Door/Tunnel Overhang: Drop canopy front/end skirt 250–350 mm deeper than standard cooking hoods and extend ${targetOverhang} mm beyond swung-open doors or rack/trolley exit paths so rising flash steam never escapes the lip.",
            "4-Sided Sloped Condensate Gutter + Demister Vanes: Install angled stainless steel moisture-condensing vanes inside the hood plenum feeding a continuous perimeter gutter piped to a 20–25 mm indirect air-gap floor drain (zero dripping onto operators or clean ware).",
            "Keep Make-Up Air ≥ 2.0 m Clear of Washer Doors (Zero Cold Drafts): Never deliver high-velocity or unconditioned cold air into a steam hood or across washer doors — cold drafts collapse steam buoyancy into visible fog spillage. Supply dry tempered MUA (21–24 °C) behind the operator at ≤ 0.25 m/s.",
            "Watertight SS 304/316 Ductwork Sloped ≥ 2% Back to Drain: Seal bottom longitudinal duct seams liquid-tight and slope ≥ 2% (1:50) back to the canopy gutter or low-point P-trap; insulate horizontal runs in cool ceiling voids (25 mm closed-cell) to prevent sweating."
        )
        if (hasTrayOrFlight || hasPotWasher || hasTrolley) {
            suggestions.add(
                1,
                "Direct Machine Pigtail / Venturi Exhaust Collars: Connect sealed SS 304/316 pigtail ducts directly to machine-top steam ports (-50 to -100 Pa static pull) IN ADDITION to overhead end-canopies over load/unload openings."
            )
            suggestions.add(
                3,
                "Door-Switch / Rinse-Cycle VFD Surge Boost: Interlock machine door-limit switches and final-rinse relays so extract fan ramps to 100–120% purge speed 10 s prior to and 30 s after door opening."
            )
        }
        if (hasTrolley) {
            suggestions.add(
                "Trolley Walk-In Threshold Floor Containment: Provide a recessed floor gully across the cart exit threshold and side cheek-panels/air-deflector lips on the walk-in door bay to trap rolling steam wakes during trolley withdrawal."
            )
        }
        if (primary.faceVelocityMs < targetFaceVel || primary.captureVelocityMs < targetCapVel) {
            suggestions.add(
                "Current Velocity Check: Calculated face (${fmt2(primary.faceVelocityMs)} m/s) or capture (${fmt2(primary.captureVelocityMs)} m/s) is below the ${fmt2(targetFaceVel)} / ${fmt2(targetCapVel)} m/s zero-spillage target — lower canopy clearance, add side curtains, or keep high-pressure washer coefficient (≥ ${fmt2(surgeMultiplier)}×) active."
            )
        }

        return SteamCaptureGuidance(
            hasAnyWarewasherOrSteam = true,
            hasHighPressureSteam = hasHighPressure,
            activeSteamEquipmentNames = steamApps.map { "${it.quantity}× ${it.name}" },
            recommendedOverhangMm = targetOverhang,
            recommendedFaceVelocityMs = targetFaceVel,
            recommendedCaptureVelocityMs = targetCapVel,
            peakSteamSurgeMultiplier = surgeMultiplier,
            engineeringAssumptions = assumptions,
            zeroSpillageSuggestions = suggestions
        )
    }

    private fun computeSupplyAir(
        input: HoodCalculationInput,
        primary: StandardCalculationResult
    ): SupplyAirResult {
        val mechSupplyM3h = primary.flowM3PerHour * input.makeUpAirRatio
        val mechSupplyCfm = mechSupplyM3h / CFM_TO_M3H
        val mechSupplyLs = mechSupplyM3h * M3H_TO_LS
        val transferM3h = (primary.flowM3PerHour - mechSupplyM3h).coerceAtLeast(0.0)
        val transferCfm = transferM3h / CFM_TO_M3H

        val targetSupplyDuctVelMs = if (input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN) 4.5 else 5.5
        val supplyDuctAreaM2 = (mechSupplyM3h / 3600.0) / targetSupplyDuctVelMs

        // Optimum Supply Air Provided Through Hood (based on hood dimensions L × W)
        val hoodPlenumAreaM2 = when (input.hoodType) {
            HoodType.VENTILATED_CEILING -> (input.hoodLengthM * input.hoodDepthM * 0.30).coerceAtLeast(0.20)
            HoodType.ISLAND_SINGLE, HoodType.DOUBLE_ISLAND -> (2.0 * input.hoodLengthM * 0.30).coerceAtLeast(0.20)
            else -> (input.hoodLengthM * 0.35).coerceAtLeast(0.15)
        }
        val targetSlotVelMs = if (input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN) 0.22 else 0.25
        val depthScale = (input.hoodDepthM / 1.05).coerceIn(0.85, 1.35)
        val rawOptimumHoodM3h = hoodPlenumAreaM2 * targetSlotVelMs * 3600.0 * depthScale

        val hoodIntegratedSupplyM3h = if (input.supplyThroughHood) {
            rawOptimumHoodM3h.coerceIn(
                (mechSupplyM3h * 0.15).coerceAtLeast(100.0),
                minOf(mechSupplyM3h, primary.flowM3PerHour * 0.55)
            )
        } else {
            0.0
        }
        val hoodIntegratedSupplyCfm = hoodIntegratedSupplyM3h / CFM_TO_M3H
        val hoodIntegratedSupplyLs = hoodIntegratedSupplyM3h * M3H_TO_LS
        val hoodIntegratedSlotVelMs = if (input.supplyThroughHood) {
            (hoodIntegratedSupplyM3h / 3600.0) / hoodPlenumAreaM2
        } else {
            0.0
        }
        val hoodSupplySharePct = if (input.supplyThroughHood && primary.flowM3PerHour > 0.0) {
            ((hoodIntegratedSupplyM3h / primary.flowM3PerHour) * 100.0).roundToInt()
        } else {
            0
        }
        val roomRemainingM3h = (mechSupplyM3h - hoodIntegratedSupplyM3h).coerceAtLeast(0.0)
        val roomRemainingCfm = roomRemainingM3h / CFM_TO_M3H

        val hoodSupplySizingNote = if (input.supplyThroughHood) {
            "Optimum Hood-Integrated Supply: ${fmt0(hoodIntegratedSupplyM3h)} m³/h (${fmt0(hoodIntegratedSupplyCfm)} CFM / ${fmt0(hoodIntegratedSupplyLs)} L/s) sized for ${fmt2(input.hoodLengthM)}m × ${fmt2(input.hoodDepthM)}m ${input.hoodType.shortLabel} across ${fmt2(hoodPlenumAreaM2)} m² perforated laminar plenum at ${fmt2(hoodIntegratedSlotVelMs)} m/s (${hoodSupplySharePct}% of extract); deliver remaining ${fmt0(roomRemainingM3h)} m³/h (${fmt0(roomRemainingCfm)} CFM) via room ceiling diffusers."
        } else {
            "100% of mechanical supply (${fmt0(mechSupplyM3h)} m³/h / ${fmt0(mechSupplyCfm)} CFM) delivered externally via ${input.supplyDeliveryMethod.shortLabel}."
        }

        val profile = input.selectedCountry.weatherSupplyProfile
        val isSolidFuel = isSolidFuelActive(input)
        val isTypeII = input.hoodType == HoodType.CONDENSATE_HOOD || input.hoodType == HoodType.TYPE_II_HEAT_EXHAUST
        val effectiveVerdict = when {
            isSolidFuel || isTypeII -> UntreatedInductionVerdict.NOT_PERMITTED_APPLIANCE
            else -> profile.baseInductionVerdict
        }
        val effectiveMaxPct = when {
            isSolidFuel || isTypeII -> 0
            else -> profile.maxSafeUntreatedInductionPct
        }
        val maxSafeUntreatedM3h = primary.flowM3PerHour * (effectiveMaxPct / 100.0)
        val recommendedSafeInductionM3h = if (effectiveMaxPct == 0) {
            0.0
        } else {
            minOf(rawOptimumHoodM3h, maxSafeUntreatedM3h, mechSupplyM3h)
        }
        val recommendedSafeInductionCfm = recommendedSafeInductionM3h / CFM_TO_M3H
        val recommendedConditionedChefZoneM3h = (mechSupplyM3h - recommendedSafeInductionM3h).coerceAtLeast(0.0)
        val recommendedConditionedChefZoneCfm = recommendedConditionedChefZoneM3h / CFM_TO_M3H
        val exceedsSafeUntreatedLimit = input.supplyThroughHood && (effectiveMaxPct == 0 || hoodIntegratedSupplyM3h > maxSafeUntreatedM3h + 1.0)

        val chefGuidance = mutableListOf<String>()
        if (isSolidFuel) {
            chefGuidance.add("CRITICAL FIRE SAFETY: Solid-fuel / charcoal / wood appliances must NEVER use untreated or hood-integrated induction air (0% limit) — perimeter cross-drafts risk ember flare-ups, spark escape, and UL 300 suppression disruption.")
        } else if (isTypeII) {
            chefGuidance.add("TYPE II HYGIENE NOTE: Type II condensate/heat-removal hoods must not receive unconditioned hood induction air (0% limit) — cold or humid outdoor air accelerates steam fogging and ceiling/canopy condensation dripping.")
        } else if (exceedsSafeUntreatedLimit) {
            chefGuidance.add("SAFETY & COMFORT ALERT: Hood-integrated supply (${fmt0(hoodIntegratedSupplyM3h)} m³/h, ${hoodSupplySharePct}% of extract) exceeds the ${input.selectedCountry.shortCode} weather-safe untreated induction cap (${effectiveMaxPct}% = ${fmt0(maxSafeUntreatedM3h)} m³/h). Limit hood induction to ≤ ${fmt0(recommendedSafeInductionM3h)} m³/h (${fmt0(recommendedSafeInductionCfm)} CFM) or temper/pre-cool intake air, delivering ${fmt0(recommendedConditionedChefZoneM3h)} m³/h (${fmt0(recommendedConditionedChefZoneCfm)} CFM) via conditioned chef-zone diffusers.")
        }
        if (input.hoodType == HoodType.VENTLESS_RECIRCULATING) {
            chefGuidance.add("VENTLESS RECIRCULATING HVAC NOTE: Recirculated hood air returns heat, moisture, and latent cooking load directly into the room — kitchen HVAC cooling and ASHRAE 62.1 outdoor ventilation MUST handle 100% of appliance sensible/latent load.")
        }
        chefGuidance.add("Zero Internal Short-Circuiting (ASHRAE 154 / DW172): Only front-face downward perforated laminar induction (≤ 0.22–0.25 m/s slot velocity) may enter via the hood; NEVER discharge untreated air inside the canopy cavity (starves thermal plume capture and does not cool the chef).")
        chefGuidance.add("Chef Comfort & Radiant Relief: Deliver conditioned air (${input.kitchenLayout.supplyDesignTempC}) behind the chef standing zone at ≤ ${fmt2(input.kitchenLayout.maxDiffuserVelocityMs)} m/s — recommended ${fmt0(recommendedConditionedChefZoneM3h)} m³/h (${fmt0(recommendedConditionedChefZoneCfm)} CFM) conditioned chef-zone MUA.")
        chefGuidance.addAll(profile.chefComfortAndSafetyNotes)

        val mechSupplyPct = if (primary.flowM3PerHour > 0.0) {
            ((mechSupplyM3h / primary.flowM3PerHour) * 100.0).roundToInt().coerceIn(0, 100)
        } else 85
        val negPressurePct = (100 - mechSupplyPct).coerceAtLeast(0)
        val transferLs = transferM3h * M3H_TO_LS
        val isBoh15Compliant = if (input.kitchenLayout == KitchenLayoutType.BACK_OF_HOUSE) {
            negPressurePct in 10..20
        } else {
            negPressurePct in 5..45
        }

        // BOH maintains 15% negative pressure (85% mechanical supply / 15% inward transfer air).
        // Open Kitchen recommends optimum ~60% conditioned air near the kitchen work area (<= 0.25 m/s)
        // and the remaining 40% inward Transfer Air from Fine Dining so cooking smell never enters fine dining & zero smoke spills.
        val recWorkAreaPct = if (input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN) 60 else 85
        val recWorkAreaM3h = primary.flowM3PerHour * (recWorkAreaPct / 100.0)
        val recWorkAreaCfm = recWorkAreaM3h / CFM_TO_M3H
        val recWorkAreaLs = recWorkAreaM3h * M3H_TO_LS
        val recTransferPct = 100 - recWorkAreaPct
        val recTransferM3h = (primary.flowM3PerHour - recWorkAreaM3h).coerceAtLeast(0.0)
        val recTransferCfm = recTransferM3h / CFM_TO_M3H
        val recTransferLs = recTransferM3h * M3H_TO_LS

        val balanceHeadline = if (input.kitchenLayout == KitchenLayoutType.BACK_OF_HOUSE) {
            "BOH 15% Negative Pressure Containment (85% Mechanical Supply / 15% Transfer Air)"
        } else {
            "Open Kitchen Odor & Spillage Control ($recWorkAreaPct% Work-Area Supply + $recTransferPct% Fine-Dining Transfer Air)"
        }
        val balanceGuidance = if (input.kitchenLayout == KitchenLayoutType.BACK_OF_HOUSE) {
            "Maintain 15% negative pressure (${fmt0(recTransferM3h)} m³/h / ${fmt0(recTransferCfm)} CFM inward transfer air; currently $negPressurePct% = ${fmt0(transferM3h)} m³/h) holding -10 to -20 Pa so BOH cooking heat and odors remain strictly contained."
        } else {
            "Deliver optimum $recWorkAreaPct% (${fmt0(recWorkAreaM3h)} m³/h / ${fmt0(recWorkAreaCfm)} CFM / ${fmt0(recWorkAreaLs)} L/s) conditioned supply gently near the chef work area (≤ 0.25 m/s)${if (input.supplyThroughHood) " (including ${fmt0(hoodIntegratedSupplyM3h)} m³/h through hood)" else ""}, and draw the remaining $recTransferPct% (${fmt0(recTransferM3h)} m³/h / ${fmt0(recTransferCfm)} CFM / ${fmt0(recTransferLs)} L/s) as inward Transfer Air from the fine dining zone (-5 to -15 Pa) so cooking odors and smells never enter fine dining and thermal plumes experience zero smoke spillage."
        }

        val notes = mutableListOf<String>()
        notes.add(input.kitchenLayout.engineeringGuidance)
        notes.add(balanceGuidance)
        notes.add(input.supplyDeliveryMethod.technicalNote)
        notes.add("${input.selectedCountry.shortCode} Weather Supply Strategy (${profile.climateZoneTitle}): ${profile.countrySupplyAirStrategy}")
        notes.add("Untreated Hood Induction Verdict (${effectiveVerdict.shortLabel}, Max ${effectiveMaxPct}%): Safe induction cap ${fmt0(recommendedSafeInductionM3h)} m³/h (${fmt0(recommendedSafeInductionCfm)} CFM) @ ${profile.recommendedInductionTempRange}; Filtration: ${profile.intakeFiltrationSpec}.")
        if (input.supplyThroughHood) {
            notes.add(hoodSupplySizingNote)
        }
        if (input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN && input.makeUpAirRatio < 0.55) {
            notes.add("ALERT: Open Kitchen mechanical work-area make-up air (${fmt0(input.makeUpAirRatio * 100)}%) is below 55%; excessive dining transfer (> 45%) may create cold draft across the pass-through.")
        }
        if (input.kitchenLayout == KitchenLayoutType.BACK_OF_HOUSE && negPressurePct < 12) {
            notes.add("BOH PRESSURE NOTE: Current negative pressure margin ($negPressurePct%) is below the recommended 15% target; reduce supply ratio to 85% to safeguard odor containment.")
        }
        if (!input.supplyThroughHood && input.supplyDeliveryMethod == SupplyAirDeliveryMethod.HOOD_FRONT_PERFORATED) {
            notes.add("DW172 / ASHRAE Warning: Limit hood-integrated front supply to ≤ 20% of total MUA (${fmt0(mechSupplyM3h * 0.20)} m³/h) or enable 'Supply Through Hood' above for dimension-optimized laminar sizing.")
        }
        notes.add("Recommended supply riser area at ${fmt1(targetSupplyDuctVelMs)} m/s: ${fmt3(supplyDuctAreaM2)} m² (diffuser discharge ≤ ${fmt2(input.kitchenLayout.maxDiffuserVelocityMs)} m/s).")

        return SupplyAirResult(
            kitchenLayout = input.kitchenLayout,
            deliveryMethod = input.supplyDeliveryMethod,
            mechanicalSupplyM3h = mechSupplyM3h,
            mechanicalSupplyCfm = mechSupplyCfm,
            mechanicalSupplyLs = mechSupplyLs,
            transferAirM3h = transferM3h,
            transferAirCfm = transferCfm,
            recommendedSupplyDuctAreaM2 = supplyDuctAreaM2,
            supplyDuctVelocityMs = targetSupplyDuctVelMs,
            maxTerminalDiffuserVelocityMs = input.kitchenLayout.maxDiffuserVelocityMs,
            targetNegativePressurePa = input.kitchenLayout.targetNegativePressurePa,
            designTempC = input.kitchenLayout.supplyDesignTempC,
            supplyNotes = notes,
            supplyThroughHood = input.supplyThroughHood,
            hoodIntegratedSupplyM3h = hoodIntegratedSupplyM3h,
            hoodIntegratedSupplyCfm = hoodIntegratedSupplyCfm,
            hoodIntegratedSupplyLs = hoodIntegratedSupplyLs,
            hoodIntegratedSlotVelocityMs = hoodIntegratedSlotVelMs,
            hoodIntegratedSupplySharePct = hoodSupplySharePct,
            roomDiffuserRemainingSupplyM3h = roomRemainingM3h,
            roomDiffuserRemainingSupplyCfm = roomRemainingCfm,
            hoodSupplySizingNote = hoodSupplySizingNote,
            countryName = input.selectedCountry.countryName,
            countryShortCode = input.selectedCountry.shortCode,
            climateZoneTitle = profile.climateZoneTitle,
            typicalWeatherRange = profile.typicalWeatherRange,
            countrySupplyAirStrategy = profile.countrySupplyAirStrategy,
            untreatedInductionVerdict = effectiveVerdict,
            maxSafeUntreatedInductionPct = effectiveMaxPct,
            recommendedInductionTempRange = profile.recommendedInductionTempRange,
            intakeFiltrationSpec = profile.intakeFiltrationSpec,
            recommendedSafeInductionM3h = recommendedSafeInductionM3h,
            recommendedSafeInductionCfm = recommendedSafeInductionCfm,
            recommendedConditionedChefZoneM3h = recommendedConditionedChefZoneM3h,
            recommendedConditionedChefZoneCfm = recommendedConditionedChefZoneCfm,
            exceedsSafeUntreatedInductionLimit = exceedsSafeUntreatedLimit,
            chefComfortAndSafetyGuidance = chefGuidance,
            transferAirLs = transferLs,
            mechanicalSupplyPct = mechSupplyPct,
            negativePressurePct = negPressurePct,
            isBohNegativePressure15Compliant = isBoh15Compliant,
            recommendedWorkAreaSupplyPct = recWorkAreaPct,
            recommendedWorkAreaSupplyM3h = recWorkAreaM3h,
            recommendedWorkAreaSupplyCfm = recWorkAreaCfm,
            recommendedWorkAreaSupplyLs = recWorkAreaLs,
            recommendedDiningTransferAirPct = recTransferPct,
            recommendedDiningTransferAirM3h = recTransferM3h,
            recommendedDiningTransferAirCfm = recTransferCfm,
            recommendedDiningTransferAirLs = recTransferLs,
            airflowBalanceHeadline = balanceHeadline,
            airflowBalanceGuidance = balanceGuidance
        )
    }

    private fun computeDcv(
        input: HoodCalculationInput,
        primary: StandardCalculationResult
    ): DcvCalculationResult {
        val turndown = input.dcvIdleTurndownRatio.coerceIn(0.40, 0.80)
        val idleFlowM3h = primary.flowM3PerHour * turndown
        val idleFlowCfm = idleFlowM3h / CFM_TO_M3H
        val idleFaceVel = primary.faceVelocityMs * turndown
        val idleDuctVel = primary.ductVelocityMs * turndown
        val idleMeetsNfpa = idleDuctVel >= NFPA_MIN_DUCT_VELOCITY_MS

        val peakShare = input.dcvPeakOperatingShare.coerceIn(0.15, 0.90)
        val avgPowerFactor = peakShare * 1.0 + (1.0 - peakShare) * turndown.pow(3)
        val savingsPct = if (input.dcvEnabled) {
            ((1.0 - avgPowerFactor) * 100.0).roundToInt().coerceIn(5, 75)
        } else {
            0
        }

        val reqs = mutableListOf<String>()
        reqs.add(input.dcvTechnology.sensorSummary)
        reqs.add("VFD minimum frequency clamp must preserve ≥ ${fmt2(NFPA_MIN_DUCT_VELOCITY_MS)} m/s (500 fpm) in exhaust duct during idle mode (Current idle duct velocity: ${fmt2(idleDuctVel)} m/s).")
        if (!idleMeetsNfpa) {
            reqs.add("WARNING: At ${fmt0(turndown * 100)}% turndown, idle duct velocity (${fmt2(idleDuctVel)} m/s) drops below NFPA 96 minimum 2.54 m/s! Raise VFD minimum speed floor or reduce duct size.")
        }
        reqs.add("MUA AHU / supply fan VFD must track exhaust VFD synchronously (maintaining ${fmt0(input.makeUpAirRatio * 100)}% supply balance across entire modulation range).")
        reqs.add("Fire Suppression Override: ANSUL/wet-chemical trip or duct high-temp alarm (> 120°C) must bypass DCV, force exhaust to 100%, shut off MUA & appliances.")

        return DcvCalculationResult(
            enabled = input.dcvEnabled,
            technology = input.dcvTechnology,
            designFlowM3h = primary.flowM3PerHour,
            designFlowCfm = primary.flowCfm,
            idleFlowM3h = idleFlowM3h,
            idleFlowCfm = idleFlowCfm,
            idleFaceVelocityMs = idleFaceVel,
            idleDuctVelocityMs = idleDuctVel,
            idleMeetsNfpaMinDuct = idleMeetsNfpa,
            turndownPercent = (turndown * 100).roundToInt(),
            estimatedFanEnergySavingsPercent = savingsPct,
            controlRequirements = reqs
        )
    }

    private fun buildContractorScopes(
        input: HoodCalculationInput,
        primary: StandardCalculationResult,
        supply: SupplyAirResult,
        dcv: DcvCalculationResult
    ): List<ContractorScopeItem> {
        val ductSpec = when (input.ductShape) {
            DuctShape.RECTANGULAR -> "${fmt0(input.ductWidthMm)} × ${fmt0(input.ductHeightMm)} mm Rectangular"
            DuctShape.CIRCULAR -> "Ø ${fmt0(input.ductDiameterMm)} mm Circular"
        }
        val dcvStatusText = if (dcv.enabled) {
            "DCV Active (${dcv.technology.shortLabel}, ${dcv.turndownPercent}% idle floor)"
        } else {
            "Constant Volume (No DCV modulation)"
        }

        return listOf(
            ContractorScopeItem(
                tradeTitle = "General Contractor (GC)",
                tradeCode = "GC",
                summary = "Structural framing, fire-rated shafts, builders' work penetrations & architectural coordination for ${input.hoodPositionNumber}.",
                responsibilities = listOf(
                    "Provide structural roof/slab steel supports rated for canopy dead load (${fmt2(input.hoodLengthM)}m × ${fmt2(input.hoodDepthM)}m), fan plinths, and seismic/vibration isolators.",
                    "Construct fire-rated exhaust duct shafts (2-hour fire rating per NFPA 96 / local Civil Defence) and seal all structural slab penetrations with approved firestop.",
                    "Install minimum 600 × 600 mm fire-rated ceiling access panels at every grease duct cleanout door, fire damper, and DCV sensor junction box.",
                    if (input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN) {
                        "Deliver acoustic ceiling baffles, sealed pass-through soffits, and architectural screening so Open Kitchen noise stays ≤ NC 40–45."
                    } else {
                        "Provide door undercuts / acoustic transfer grilles sized for ${fmt0(supply.transferAirM3h)} m³/h (${fmt0(supply.transferAirCfm)} CFM) BOH negative pressure balance."
                    },
                    "Coordinate multi-trade BIM/shop-drawing sign-off with Mechanical & Kitchen Equipment Contractors prior to ceiling closure."
                )
            ),
            ContractorScopeItem(
                tradeTitle = "Mechanical Contractor (MEP / HVAC)",
                tradeCode = "MC",
                summary = "Exhaust & Make-Up Air ductwork, fans, VFDs, balancing, and commissioning ($dcvStatusText).",
                responsibilities = listOf(
                    "Fabricate & install liquid-tight continuous-welded grease exhaust duct ($ductSpec, min 1.6 mm carbon steel or 1.2 mm SS 304) sloped ≥ 2% back toward hood/grease trap with gasketed bolted cleanouts per DW172 & NFPA 96.",
                    "Supply & install UL 762 / DW172 centrifugal up-blast exhaust fan rated for ${fmt0(primary.flowM3PerHour)} m³/h (${fmt0(primary.flowCfm)} CFM) at calculated system static pressure, complete with grease drain & VFD-compatible motor.",
                    "Supply & install Make-Up Air (MUA) AHU delivering ${fmt0(supply.mechanicalSupplyM3h)} m³/h (${fmt0(supply.mechanicalSupplyCfm)} CFM) at ${supply.designTempC} via ${supply.deliveryMethod.shortLabel} (diffuser terminal velocity ≤ ${fmt2(supply.maxTerminalDiffuserVelocityMs)} m/s).",
                    if (dcv.enabled) {
                        "Furnish VFD drives for both Extract & MUA fans, duct RTD/static-pressure sensors, motorized balancing dampers, and program BMS interlock for ${dcv.turndownPercent}%–100% modulation."
                    } else {
                        "Provide motorized tight-shutoff dampers and manual volume balancing dampers at canopy collar and main supply branch."
                    },
                    "Perform NEBB/BSRIA Testing, Adjusting & Balancing (TAB) verifying ${fmt2(primary.faceVelocityMs)} m/s face velocity, ${fmt2(primary.ductVelocityMs)} m/s duct velocity, ${supply.targetNegativePressurePa}, and DCV turndown sequence."
                )
            ),
            ContractorScopeItem(
                tradeTitle = "Kitchen Equipment Contractor (KEC)",
                tradeCode = "KEC",
                summary = "Canopy / Ventilated Ceiling / Condensate Hood supply, UL 1046 & NSF 2 compliance, and fire suppression coordination.",
                responsibilities = listOf(
                    "Supply & install ${input.hoodType.label} (${input.hoodPositionNumber} / ${input.hoodTag}, ${fmt2(input.hoodLengthM)}m × ${fmt2(input.hoodDepthM)}m, SS 304 Grade 1.2 mm hairline finish) at ${if (input.hoodType == HoodType.VENTILATED_CEILING) "${fmt2(input.ventilatedCeilingHeightM)}m ceiling height (H=${fmt2(input.clearanceHeightM)}m)" else "${fmt2(input.clearanceHeightM)}m clearance"} per NSF/ANSI 2 & UL 710.",
                    "Ensure minimum ${fmt0(input.overhangM * 1000)} mm capture overhang beyond all ${fmt1(input.effectiveConnectedKw)} kW appliances on open sides per ${primary.standard.shortName} & DW172.",
                    when (input.hoodType) {
                        HoodType.CONDENSATE_HOOD -> "Equip Type II Dishwasher Condensate Hood with 4-sided internal sloped condensate drip gutter, 15–25 mm drain tailpiece for indirect floor waste, and vapour-tight LED luminaire (IMC §507.3)."
                        HoodType.TYPE_II_HEAT_EXHAUST -> "Equip Type II Heat Removal Hood with SS 304/316 non-grease exhaust plenum, condensation gutter where steam occurs, and sealed IP65 luminaire (IMC §507.3)."
                        HoodType.VENTLESS_RECIRCULATING -> "Supply UL 710B listed Ventless Recirculating Hood complete with multi-stage Baffle/HEPA/Activated Carbon cartridges, differential-pressure filter interlocks, and FACTORY-INBUILT UL 300/300A suppression."
                        HoodType.VENTILATED_CEILING -> "Provide factory-sealed modular stainless steel extract & laminar supply cassettes (${input.treatmentOption.label}), perimeter condensate/grease channels, and ceiling suspension grid per DW172 & VDI 2052."
                        else -> "Equip Type I canopy (${input.treatmentOption.label}) with UL 1046 / DW172 45° stainless steel baffle grease filters, removable grease cups, vapour-proof LED luminaires, and factory-welded exhaust spigot(s)."
                    },
                    if (supply.supplyThroughHood) {
                        "Incorporate factory-insulated perforated laminar hood make-up air plenum sized for ${fmt0(supply.hoodIntegratedSupplyM3h)} m³/h (${fmt0(supply.hoodIntegratedSupplyCfm)} CFM) at ${fmt2(supply.hoodIntegratedSlotVelocityMs)} m/s face velocity with supply spigot."
                    } else {
                        "Coordinate hood capture edge clearance (≥ 1.5 m clear of room ceiling supply diffusers)."
                    },
                    if (dcv.enabled) {
                        "Provide factory pre-wired chase with ${dcv.technology.shortLabel} sensor brackets/housings, appliance heat-zone zoning, and terminal junction box for Mechanical/Controls hookup."
                    } else {
                        "Provide standard exhaust collar transition and factory canopy lighting switch."
                    },
                    when (input.hoodType) {
                        HoodType.CONDENSATE_HOOD, HoodType.TYPE_II_HEAT_EXHAUST ->
                            "Coordinate Type II steam/heat exemption verification with AHJ (zero grease-laden vapours under Type II hood; no UL 300 grease suppression required)."
                        HoodType.VENTLESS_RECIRCULATING ->
                            "MANDATORY INBUILT SUPPRESSION: Factory-integrate UL 300 / UL 300A wet-chemical fire suppression directly inside the ventless hood chassis (plenum, filter upstream, and appliances) interlocked to shut off appliance power/recirculation fan."
                        else ->
                            "Supply & commission UL 300 wet-chemical hood fire suppression system (nozzles over each appliance/plenum, manual pull station along egress path, and gas solenoid + electrical shunt-trip microswitches)."
                    }
                )
            ),
            ContractorScopeItem(
                tradeTitle = "Controls, BMS & Fire Alarm Integration",
                tradeCode = "BMS / FAS",
                summary = "DCV logic controller, gas/electric safety interlock, and fire suppression fail-safe override.",
                responsibilities = listOf(
                    "Wire gas solenoid valve and electric cooking line shunt-trip breaker through exhaust fan airflow differential pressure switch (proving airflow before cooking fuel energizes per IMC §507.2 / NFPA 96).",
                    if (dcv.enabled) {
                        "Integrate DCV controller (BACnet/Modbus) to modulate Extract & MUA VFDs proportionally from ${fmt0(dcv.idleFlowM3h)} m³/h idle to ${fmt0(dcv.designFlowM3h)} m³/h peak while locking minimum duct velocity ≥ 2.54 m/s."
                    } else {
                        "Provide On/Off status & fault monitoring points for Extract and MUA fans to building BMS."
                    },
                    "Configure Fire Alarm / Suppression Trip Matrix: upon UL 300 hood suppression activation, immediately trip gas/electric cooking utilities, force Type I exhaust fan to 100% bypass speed, and shut down MUA fan."
                )
            )
        )
    }

    private fun buildGeneralRegulatoryNotes(
        input: HoodCalculationInput,
        rec: HoodRecommendation
    ): List<String> = listOf(
        "Active Jurisdiction (${input.selectedCountry.countryName} — ${input.selectedCountry.shortCode}): Governing regulatory framework includes ${input.selectedCountry.governingCodes}.",
        "Governing International Codes & Latest Editions Hierarchy (${CountryJurisdiction.entries.size} Jurisdictions): Design, fabrication, installation, and commissioning shall comply with ${input.selectedCountry.governingCodes}, GCC (UAE FLSC / SBC 501 / QCDD), Britain BESA DW/172 (2018) / BS 6173 / TR/19, Australia NCC / AS 1668.2-2024 / AS 1668.1, New Zealand NZBC G4 & C1–C6, Singapore SS 553:2016 / SCDF Fire Code 2023, Germany VDI 2052 / DIN 18869, France ERP Art. GC, Italy DM 08/11/2019 / UNI 10339, Spain CTE DB-SI / UNE 100165, Netherlands Bbl / ISSO 55, Switzerland VKF 24-15 / SIA 382/1, Nordics AMA VVS / BBR / TEK17, Turkey Reg §57 / TS EN 16282, Japan BSL / SHASE-S 102, Korea KOSHA / NFPC, Hong Kong Cap. 123F / FEHD, Taiwan CNS, Malaysia MS 1525 / UBBL / Bomba, Indonesia SNI 03-6572, Thailand EIT, Philippines RA 9514 / PMEC, Vietnam TCVN 5687 / QCVN 06, Mexico NOM-002-STPS / NTC, Chile/Andean OGUC / NSR-10, Egypt/Levant ECP 304, Israel TI 1001-6, Pakistan BCP 2016, ASHRAE Std 154 / 62.1 / 90.1, ASTM F1704 / F2474, NFPA 96, IMC Ch. 5, EN 16282 (2026), GB 50736 / GB 17713, SP 60.13330, NBC India / IS 3103 / IS 18271, ABNT NBR 16401 / 17037, and SANS 10400 / 1850 — where codes conflict, the strictest requirement governs.",
        "Type I vs Type II Segregation (IMC §507 & NFPA 96): All grease-producing appliances must sit under UL 710 / NSF/ANSI 2 / EN 16282 Type I canopies with welded steel ducts; Type II Dishwasher Condensate Hoods are strictly restricted to non-grease steam/heat/vapour loads and must never share ductwork with Type I grease risers.",
        "Ventilated Ceiling Compliance (DW172 & EN 16282 / VDI 2052): Where a Ventilated Ceiling (${HoodType.VENTILATED_CEILING.shortLabel}) is installed, ceiling void airtightness, modular cassette sealing, perimeter soffit containment, and service access must be tested prior to commissioning.",
        "Make-Up Air & Pressure Balance (ASHRAE & DW172): Mechanical supply (${fmt0(input.makeUpAirRatio * 100)}% of extract) must enter at low terminal velocity (≤ ${fmt2(input.kitchenLayout.maxDiffuserVelocityMs)} m/s) clear of hood capture zones so thermal plumes are not blown out; maintain negative pressure (${input.kitchenLayout.targetNegativePressurePa}).",
        "Safety Interlock & Overhang Verification: Minimum ${rec.recommendedOverhangMm} mm DW172 overhang on all open canopy sides is mandatory, and cooking fuel/power must automatically shut off upon extract fan failure or UL 300 suppression activation."
    )

    private fun buildContractorDosAndDonts(
        input: HoodCalculationInput,
        primary: StandardCalculationResult,
        supply: SupplyAirResult,
        dcv: DcvCalculationResult
    ): List<ContractorDosAndDonts> = listOf(
        ContractorDosAndDonts(
            tradeTitle = "General Contractor (GC)",
            tradeCode = "GC",
            governingStandards = "NFPA 96 §4/§7 • IMC §506.3 • DW172 • Local Civil Defence / AHJ",
            dos = listOf(
                "DO maintain minimum 450 mm (18 in) clearance from Type I grease ducts to combustible materials, or enclose in a 2-hour fire-rated shaft / UL 1978 & UL 2221 zero-clearance wrap.",
                "DO provide 600 × 600 mm (min) fire-rated access hatches at every duct cleanout door, elbow, fire damper, and DCV junction box.",
                "DO seal all wall/slab penetrations around grease & condensate shafts using listed through-penetration firestop systems (ASTM E814 / UL 1479).",
                "DO install slip-resistant coved flooring and properly sloped floor gullies beneath dishwasher condensate zones and grease trap rooms."
            ),
            donts = listOf(
                "DON'T enclose any Type I grease duct inside drywall/gypsum ceilings before Mechanical & Civil Defence pressure/weld/light-test sign-off.",
                "DON'T install combustible framing, wooden blocking, or non-rated acoustic tiles inside a kitchen canopy or ventilated ceiling plenum void.",
                "DON'T omit transfer air undercuts/acoustic grilles required to balance ${fmt0(supply.transferAirM3h)} m³/h inward negative pressure."
            )
        ),
        ContractorDosAndDonts(
            tradeTitle = "Mechanical / HVAC Contractor (MC)",
            tradeCode = "MC",
            governingStandards = "DW172 • ASHRAE Std 154 • ASTM F1704 • NFPA 96 §7–§8 • IMC §506 • UL 762",
            dos = listOf(
                "DO fabricate Type I exhaust ducts from ≥ 1.37 mm (16 ga) carbon steel or ≥ 1.09 mm (18 ga) stainless steel with continuous liquid-tight external welds, tested by water or light test.",
                "DO slope horizontal Type I grease ducts ≥ 2% (and ≥ 8% for runs > 23 m per IMC §506.3.7) back toward the hood or listed grease reservoir, and slope Type II dishwasher condensate ducts toward drainable traps.",
                "DO provide gasketed grease-tight bolted cleanout access doors at every change of direction and at ≤ 3.6 m (12 ft) intervals (DW172 / NFPA 96 §7.4).",
                "DO terminate up-blast UL 762 roof exhaust fans ≥ 1,000 mm (40 in) above roof surface and ≥ 3.0 m (10 ft) from property lines, air intakes, and operable windows (IMC §506.3.13 / NFPA 96 §7.8).",
                "DO perform full NEBB/BSRIA TAB & ASTM F1704 smoke capture/containment test verifying ${fmt0(primary.flowM3PerHour)} m³/h (${fmt0(primary.flowCfm)} CFM), ${fmt2(primary.ductVelocityMs)} m/s, and DCV turndown."
            ),
            donts = listOf(
                "DON'T use sheet-metal screws, pop rivets, lock-seams, or silicone sealant in Type I grease duct joints, collars, or fan transitions.",
                "DON'T install fire or smoke dampers inside Type I kitchen grease exhaust ducts (prohibited by NFPA 96 §7.3 & IMC §506.3.9 except listed grease-rated dampers).",
                "DON'T connect Type II dishwasher condensate exhaust ducts into Type I grease exhaust manifolds or toilet/general exhaust systems.",
                "DON'T blow high-velocity make-up air directly at the canopy rim or across cooking burners; keep diffuser terminal velocity ≤ ${fmt2(supply.maxTerminalDiffuserVelocityMs)} m/s."
            )
        ),
        ContractorDosAndDonts(
            tradeTitle = "Kitchen Equipment & Hood Specialist (KEC)",
            tradeCode = "KEC",
            governingStandards = "UL 710 • UL 1046 • UL 300 • NSF/ANSI 2 • DW172 • ASTM F2474",
            dos = listOf(
                "DO supply UL 710 & NSF/ANSI 2 listed stainless steel canopies (SS 304 ≥ 1.2 mm / 18 ga) with liquid-tight welded internal seams and sanitary coved joints.",
                "DO install UL 1046 listed stainless baffle grease filters at 45°–60° inclination with full-length grease drip channels and removable cups.",
                "DO provide minimum ${fmt0(input.overhangM * 1000)} mm DW172 overhang beyond all cooking/dishwashing edges and position heavy chargrills/fryers away from canopy ends.",
                "DO equip Type II dishwasher condensate hoods with continuous sloped perimeter gutters, 15–25 mm drain outlets, and condensation-resistant gaskets (IMC §507.3).",
                "DO furnish & commission a UL 300 wet-chemical fire suppression system with appliance-specific nozzles, accessible manual pull station, and hood plenum protection."
            ),
            donts = listOf(
                "DON'T install mesh, aluminum, or fiberglass filters in any Type I grease hood (strictly prohibited by NFPA 96 §6.2.2 & IMC §507.11).",
                "DON'T modify, swap, or relocate cooking appliances under a commissioned hood without verifying UL 300 nozzle aim and DW172 overhang.",
                "DON'T place solid-fuel or high-grease charbroilers beneath a Type II Condensate Hood or Backshelf Hood.",
                "DON'T leave unsealed gaps between adjacent ventilated ceiling cassettes or between wall canopies and tiled backsplash walls."
            )
        ),
        ContractorDosAndDonts(
            tradeTitle = "Controls, BMS & Fire Alarm (BMS / FAS)",
            tradeCode = "BMS / FAS",
            governingStandards = "NFPA 96 §10 • UL 300 • IMC §507.2 • ASHRAE Std 154 • DW172",
            dos = listOf(
                "DO interlock cooking fuel gas solenoids and electric appliance shunt-trip contactors so energy cuts off automatically whenever extract airflow fails.",
                "DO clamp DCV extract fan VFD minimum frequency so duct velocity never drops below 2.54 m/s / 500 fpm (NFPA 96 §8.2.2) — current setting: ${if (dcv.enabled) "${fmt2(dcv.idleDuctVelocityMs)} m/s" else "Constant 100%"}.",
                "DO program Fire Suppression Trip Sequence: UL 300 activation immediately shuts off gas & electric cooking loads, forces Type I extract fan to 100% speed, and shuts down MUA fan."
            ),
            donts = listOf(
                "DON'T allow DCV sensors or BMS schedules to turn OFF or drop extract below minimum safety velocity while any appliance under the hood remains hot or energized.",
                "DON'T wire hood suppression microswitches solely through software; hardwire fail-safe interlocks directly to gas valve and shunt-trip breakers.",
                "DON'T omit differential pressure / airflow proving switches in favour of motor contactor aux contacts (belt failure must trip cooking fuel)."
            )
        ),
        ContractorDosAndDonts(
            tradeTitle = "Plumbing, Gas & Electrical Subcontractors (MEP-Other)",
            tradeCode = "MEP-OTHER",
            governingStandards = "IMC / IPC • NFPA 54 / IFGC • NFPA 70 (NEC) • NSF/ANSI 2",
            dos = listOf(
                "DO pipe dishwasher condensate hood drains, grease trap drains, and floor troughs via indirect air-gap connections to grease-intercepted sanitary waste (IPC §802).",
                "DO provide an accessible, clearly labelled manual gas shutoff valve and interlock solenoid upstream of the cooking line manifold per NFPA 54 / IFGC.",
                "DO use vapour-tight, heat-resistant IP65 LED hood luminaires and stainless rigid/flexible conduit fittings rated for high-ambient grease zones (NEC Art. 410)."
            ),
            donts = listOf(
                "DON'T hard-pipe dishwasher condensate hood drains directly into sanitary soil lines without an approved air gap (risk of sewer gas backup into food zone).",
                "DON'T route exposed PVC drainage, non-metallic conduit, or unprotected electrical junction boxes inside Type I exhaust plenums or across hot flue paths.",
                "DON'T install flexible appliance gas hoses without restraining tethers and quick-disconnect shutoffs complying with ANSI Z21.69 / NFPA 96."
            )
        )
    )

    private data class MethodComputation(
        val flowM3PerHour: Double,
        val governingBasis: String,
        val breakdown: List<String>
    )

    private data class OpenSidesProfile(
        val openPerimeterM: Double,
        val openSidesCount: Int,
        val dw172Factor: Double,
        val vdiPositionFactor: Double,
        val ss53Factor: Double,
        val astmExposureMultiplier: Double,
        val summaryLabel: String
    )

    private fun resolveOpenSidesProfile(input: HoodCalculationInput): OpenSidesProfile {
        val len = input.hoodLengthM
        val dep = input.hoodDepthM
        val specialBaseModifier = when (input.hoodType) {
            HoodType.BACKSHELF -> 0.90
            HoodType.EYEBROW -> 0.88
            HoodType.VENTILATED_CEILING -> 1.25
            HoodType.WATER_MIST_WASH_HOOD -> 1.05
            HoodType.ADVANCED_FILTRATION_HOOD -> 1.02
            HoodType.OUTDOOR_PATIO -> 1.32
            else -> 1.00
        }

        if (input.openSidesMethod == HoodOpenSidesMethod.AUTO_FROM_HOOD_TYPE) {
            val (perim, count, summary) = when (input.hoodType) {
                HoodType.WALL_CANOPY,
                HoodType.CONDENSATE_HOOD,
                HoodType.TYPE_II_HEAT_EXHAUST,
                HoodType.WATER_MIST_WASH_HOOD,
                HoodType.ADVANCED_FILTRATION_HOOD,
                HoodType.VENTLESS_RECIRCULATING -> Triple(len + 2.0 * dep, 3, "3 open sides (front + left + right overhang)")
                HoodType.ISLAND_SINGLE,
                HoodType.DOUBLE_ISLAND,
                HoodType.VENTILATED_CEILING,
                HoodType.OUTDOOR_PATIO -> Triple(2.0 * (len + dep), 4, "4 open sides (full island / exposed perimeter)")
                HoodType.BACKSHELF -> Triple(len + dep, 2, "2 open zones (compact front + side overhang)")
                HoodType.EYEBROW -> Triple(len + 0.6 * dep, 1, "1 open front door face (compact eyebrow)")
                HoodType.PASSOVER -> Triple((2.0 * len) + dep, 3, "Both front/rear pass-through faces + 1 end")
            }
            return OpenSidesProfile(
                openPerimeterM = perim,
                openSidesCount = count,
                dw172Factor = input.hoodType.dw172Factor,
                vdiPositionFactor = input.hoodType.vdiPositionFactor,
                ss53Factor = input.hoodType.ss53Factor,
                astmExposureMultiplier = 1.00,
                summaryLabel = summary
            )
        }

        val m = input.openSidesMethod
        val (perim, count, summary) = when (m) {
            HoodOpenSidesMethod.SINGLE_SIDE_OPEN -> Triple(len, 1, "Single-side open (Front only • Rear & both ends walled)")
            HoodOpenSidesMethod.TWO_SIDES_ADJACENT_CORNER -> Triple(len + dep, 2, "2-sides open (Corner • Rear + 1 end walled)")
            HoodOpenSidesMethod.BOTH_SIDES_OPEN -> Triple(2.0 * len, 2, "Both-sides open (Front & Rear pass-through • Ends enclosed)")
            HoodOpenSidesMethod.THREE_SIDES_OPEN -> Triple(len + 2.0 * dep, 3, "3-sides open (Rear wall-backed • Front + both ends open)")
            HoodOpenSidesMethod.ALL_FOUR_SIDES_OPEN -> Triple(2.0 * (len + dep), 4, "All 4 sides open (Free-standing island)")
            HoodOpenSidesMethod.AUTO_FROM_HOOD_TYPE -> Triple(len + 2.0 * dep, 3, "3 open sides")
        }
        val combinedFactor = (m.airflowFactor * specialBaseModifier).coerceIn(0.82, 1.65)
        return OpenSidesProfile(
            openPerimeterM = perim,
            openSidesCount = count,
            dw172Factor = combinedFactor,
            vdiPositionFactor = (combinedFactor * 1.03).coerceIn(0.84, 1.70),
            ss53Factor = combinedFactor,
            astmExposureMultiplier = m.airflowFactor,
            summaryLabel = summary
        )
    }

    private fun computeDw172(
        input: HoodCalculationInput,
        canopyFaceAreaM2: Double,
        sensibleConvectiveKw: Double,
        hydraulicDiameterM: Double,
        exposureFactor: Double
    ): MethodComputation {
        val plumeTerm = (input.clearanceHeightM + 1.7 * hydraulicDiameterM).pow(5.0 / 3.0)
        val thermalFlowM3h = 180.0 *
            sensibleConvectiveKw.pow(1.0 / 3.0) *
            plumeTerm *
            exposureFactor *
            input.fuelType.dw172ConvectiveBoost

        val faceFlowM3h = input.duty.dw172MinFaceVelocityMs *
            exposureFactor *
            canopyFaceAreaM2 *
            3600.0

        val governingFlow = max(thermalFlowM3h, faceFlowM3h)
        val governingBasis = if (thermalFlowM3h >= faceFlowM3h) {
            "Thermal Convection Plume Governs"
        } else {
            "Minimum Canopy Face Velocity Governs"
        }

        val dw172AreaExtractM3h = if (input.useApplianceSchedule && input.appliances.isNotEmpty()) {
            input.appliances.sumOf { app ->
                val coeff = app.activeDw172CoeffM3sPerM2() ?: 0.0
                val footprintM2 = (app.lengthMm / 1000.0) * (app.depthMm / 1000.0) * app.quantity
                coeff * footprintM2 * 3600.0 * input.simultaneityFactor
            }
        } else {
            0.0
        }
        val specialCount = if (input.useApplianceSchedule) input.appliances.count { it.isSpecialNonDw172Equipment } else 0

        val breakdown = buildList {
            add("Convective Load Q_c = ${fmt2(sensibleConvectiveKw)} kW (φ = ${fmt2(input.simultaneityFactor)})")
            add("Hydraulic Diameter d_h = ${fmt2(hydraulicDiameterM)} m | Clearance H = ${fmt2(input.clearanceHeightM)} m | Exposure Factor = ${fmt2(exposureFactor)}×")
            add("Thermal Plume Extract = ${fmt0(thermalFlowM3h)} m³/h (180 · Q_c^(1/3) · (H + 1.7·d_h)^(5/3) · ${fmt2(exposureFactor)} · ${fmt2(input.fuelType.dw172ConvectiveBoost)})")
            add("Face Velocity Floor (${fmt2(input.duty.dw172MinFaceVelocityMs)} m/s × ${fmt2(exposureFactor)}) = ${fmt0(faceFlowM3h)} m³/h")
            if (dw172AreaExtractM3h > 0.0) {
                add("DW/172 Table 2 / Special Footprint Extract Cross-Check = ${fmt0(dw172AreaExtractM3h)} m³/h (${specialCount} Special Non-DW172 item${if (specialCount == 1) "" else "s"} in schedule)")
            }
            add("Design Extract = max(${fmt0(thermalFlowM3h)}, ${fmt0(faceFlowM3h)}) = ${fmt0(governingFlow)} m³/h")
        }
        return MethodComputation(governingFlow, governingBasis, breakdown)
    }

    private fun computeAstm(input: HoodCalculationInput, exposureFactor: Double = 1.0): MethodComputation {
        val lengthFt = input.hoodLengthM * 3.28084
        val baseCfmPerFt = astmLinearCfmPerFt(input.hoodType, input.duty)
        val heightCorrection = if (input.clearanceHeightM > 1.22) {
            1.0 + 0.20 * ((input.clearanceHeightM - 1.22) / 0.30)
        } else {
            1.0
        }
        val fuelCorrection = if (input.fuelType == FuelType.SOLID_FUEL && input.duty != CookingDuty.EXTRA_HEAVY) {
            1.15
        } else {
            1.0
        }

        val totalCfm = lengthFt * baseCfmPerFt * heightCorrection * fuelCorrection * exposureFactor
        val totalM3h = totalCfm * CFM_TO_M3H

        val basis = if (heightCorrection > 1.0) {
            "ASTM Linear Duty + Elevated Height Correction"
        } else {
            "ASTM F1704 / ASHRAE Linear Capture Rate"
        }

        val breakdown = listOf(
            "Hood Length L = ${fmt2(input.hoodLengthM)} m (${fmt2(lengthFt)} ft)",
            "Base Linear Rate (${input.hoodType.shortLabel}, ${input.duty.shortLabel}) = ${fmt0(baseCfmPerFt)} CFM/ft",
            "Height Factor = ${fmt2(heightCorrection)}× | Open-Sides Install Factor = ${fmt2(exposureFactor)}×",
            "Exhaust Rate = ${fmt2(lengthFt)} × ${fmt0(baseCfmPerFt)} × ${fmt2(heightCorrection)} × ${fmt2(fuelCorrection)} × ${fmt2(exposureFactor)} = ${fmt0(totalCfm)} CFM (${fmt0(totalM3h)} m³/h)"
        )
        return MethodComputation(totalM3h, basis, breakdown)
    }

    private fun computeVdi2052(
        input: HoodCalculationInput,
        canopyFaceAreaM2: Double,
        sensibleConvectiveKw: Double,
        hydraulicDiameterM: Double,
        exposureFactor: Double
    ): MethodComputation {
        val plumeTerm = (input.clearanceHeightM + 1.7 * hydraulicDiameterM).pow(5.0 / 3.0)
        val vdiThermalM3h = 180.0 *
            sensibleConvectiveKw.pow(1.0 / 3.0) *
            plumeTerm *
            exposureFactor *
            input.fuelType.vdiFuelFactor

        val minFaceM3h = input.duty.vdiMinFaceVelocityMs *
            exposureFactor *
            canopyFaceAreaM2 *
            3600.0

        val designM3h = max(vdiThermalM3h, minFaceM3h)
        val basis = if (vdiThermalM3h >= minFaceM3h) {
            "VDI 2052 Thermal Plume Balance Governs"
        } else {
            "VDI Minimum Canopy Face Velocity Governs"
        }

        val breakdown = listOf(
            "Sensible Heat Q_s = ${fmt2(input.effectiveConnectedKw)} kW × ${fmt2(input.duty.defaultConvectiveShare)} × φ(${fmt2(input.simultaneityFactor)}) = ${fmt2(sensibleConvectiveKw)} kW",
            "Hydraulic Diameter d_h = ${fmt2(hydraulicDiameterM)} m | Plume Distance z = ${fmt2(input.clearanceHeightM)} m",
            "Hood Open-Sides / Position Factor a = ${fmt2(exposureFactor)} | Fuel Factor = ${fmt2(input.fuelType.vdiFuelFactor)}",
            "VDI Plume Flow = 180 · Q_s^(1/3) · (z + 1.7·d_h)^(5/3) · a · f = ${fmt0(vdiThermalM3h)} m³/h",
            "Min Face Velocity Check (${fmt2(input.duty.vdiMinFaceVelocityMs)} m/s) = ${fmt0(minFaceM3h)} m³/h → Design = ${fmt0(designM3h)} m³/h"
        )
        return MethodComputation(designM3h, basis, breakdown)
    }

    private fun computeSs53(
        input: HoodCalculationInput,
        canopyFaceAreaM2: Double,
        openCurtainAreaM2: Double,
        exposureFactor: Double
    ): MethodComputation {
        val faceFlowM3h = input.duty.ss53FaceVelocityMs *
            canopyFaceAreaM2 *
            exposureFactor *
            3600.0

        val minCurtainVelocity = 0.25
        val perimeterCheckM3h = minCurtainVelocity * openCurtainAreaM2 * 3600.0

        val designM3h = max(faceFlowM3h, perimeterCheckM3h)
        val basis = if (faceFlowM3h >= perimeterCheckM3h) {
            "SS 53 / SS 553 Canopy Face Velocity Governs"
        } else {
            "SS 53 / SCDF Min Perimeter Capture (0.25 m/s) Governs"
        }

        val breakdown = listOf(
            "Canopy Face Area A = ${fmt2(input.hoodLengthM)} × ${fmt2(input.hoodDepthM)} = ${fmt2(canopyFaceAreaM2)} m²",
            "Target Face Velocity (${input.duty.shortLabel}) = ${fmt2(input.duty.ss53FaceVelocityMs)} m/s | Open-Sides Factor = ${fmt2(exposureFactor)}×",
            "Face Area Flow = ${fmt2(input.duty.ss53FaceVelocityMs)} × ${fmt2(canopyFaceAreaM2)} × ${fmt2(exposureFactor)} × 3600 = ${fmt0(faceFlowM3h)} m³/h",
            "Open Curtain Check (0.25 m/s × ${fmt2(openCurtainAreaM2)} m² × 3600) = ${fmt0(perimeterCheckM3h)} m³/h",
            "Design Extract = ${fmt0(designM3h)} m³/h"
        )
        return MethodComputation(designM3h, basis, breakdown)
    }

    private fun computeNfpa96(
        input: HoodCalculationInput,
        openCurtainAreaM2: Double,
        exposureFactor: Double = 1.0
    ): MethodComputation {
        val curtainCaptureM3h = input.duty.nfpaCurtainVelocityMs * openCurtainAreaM2 * 3600.0
        val lengthFt = input.hoodLengthM * 3.28084
        val linearCfm = lengthFt * astmLinearCfmPerFt(input.hoodType, input.duty) * exposureFactor
        val linearM3h = linearCfm * CFM_TO_M3H

        val designM3h = max(curtainCaptureM3h, linearM3h)
        val basis = if (curtainCaptureM3h >= linearM3h) {
            "Open-Curtain Capture Velocity Governs"
        } else {
            "UL/IMC Listed Linear Hood Rate Governs"
        }

        val breakdown = listOf(
            "Open Curtain Area A_open = P_open × ${fmt2(input.clearanceHeightM)} m = ${fmt2(openCurtainAreaM2)} m²",
            "Curtain Capture Flow (${fmt2(input.duty.nfpaCurtainVelocityMs)} m/s) = ${fmt0(curtainCaptureM3h)} m³/h",
            "UL/IMC Linear Rate (${fmt2(lengthFt)} ft × ${fmt0(astmLinearCfmPerFt(input.hoodType, input.duty))} CFM/ft × ${fmt2(exposureFactor)}) = ${fmt0(linearM3h)} m³/h",
            "Design Extract = max(${fmt0(curtainCaptureM3h)}, ${fmt0(linearM3h)}) = ${fmt0(designM3h)} m³/h",
            "NFPA 96 §8.2.2 Duct Min Velocity = 2.54 m/s (500 fpm) | Grease Self-Scouring ≥ 7.62 m/s (1500 fpm)"
        )
        return MethodComputation(designM3h, basis, breakdown)
    }

    private fun astmLinearCfmPerFt(hoodType: HoodType, duty: CookingDuty): Double = when (hoodType) {
        HoodType.WALL_CANOPY -> when (duty) {
            CookingDuty.LIGHT -> 200.0
            CookingDuty.MEDIUM -> 300.0
            CookingDuty.HEAVY -> 400.0
            CookingDuty.EXTRA_HEAVY -> 550.0
        }
        HoodType.ISLAND_SINGLE -> when (duty) {
            CookingDuty.LIGHT -> 300.0
            CookingDuty.MEDIUM -> 400.0
            CookingDuty.HEAVY -> 550.0
            CookingDuty.EXTRA_HEAVY -> 700.0
        }
        HoodType.DOUBLE_ISLAND -> when (duty) {
            CookingDuty.LIGHT -> 350.0
            CookingDuty.MEDIUM -> 450.0
            CookingDuty.HEAVY -> 600.0
            CookingDuty.EXTRA_HEAVY -> 750.0
        }
        HoodType.BACKSHELF -> when (duty) {
            CookingDuty.LIGHT -> 150.0
            CookingDuty.MEDIUM -> 250.0
            CookingDuty.HEAVY -> 350.0
            CookingDuty.EXTRA_HEAVY -> 450.0
        }
        HoodType.EYEBROW -> when (duty) {
            CookingDuty.LIGHT -> 125.0
            CookingDuty.MEDIUM -> 180.0
            CookingDuty.HEAVY -> 250.0
            CookingDuty.EXTRA_HEAVY -> 320.0
        }
        HoodType.PASSOVER -> when (duty) {
            CookingDuty.LIGHT -> 250.0
            CookingDuty.MEDIUM -> 350.0
            CookingDuty.HEAVY -> 475.0
            CookingDuty.EXTRA_HEAVY -> 600.0
        }
        HoodType.CONDENSATE_HOOD -> when (duty) {
            CookingDuty.LIGHT -> 150.0
            CookingDuty.MEDIUM -> 225.0
            CookingDuty.HEAVY -> 325.0
            CookingDuty.EXTRA_HEAVY -> 450.0
        }
        HoodType.TYPE_II_HEAT_EXHAUST -> when (duty) {
            CookingDuty.LIGHT -> 150.0
            CookingDuty.MEDIUM -> 225.0
            CookingDuty.HEAVY -> 325.0
            CookingDuty.EXTRA_HEAVY -> 425.0
        }
        HoodType.WATER_MIST_WASH_HOOD -> when (duty) {
            CookingDuty.LIGHT -> 225.0
            CookingDuty.MEDIUM -> 325.0
            CookingDuty.HEAVY -> 450.0
            CookingDuty.EXTRA_HEAVY -> 600.0
        }
        HoodType.ADVANCED_FILTRATION_HOOD -> when (duty) {
            CookingDuty.LIGHT -> 210.0
            CookingDuty.MEDIUM -> 310.0
            CookingDuty.HEAVY -> 425.0
            CookingDuty.EXTRA_HEAVY -> 575.0
        }
        HoodType.VENTLESS_RECIRCULATING -> when (duty) {
            CookingDuty.LIGHT -> 225.0
            CookingDuty.MEDIUM -> 325.0
            CookingDuty.HEAVY -> 425.0
            CookingDuty.EXTRA_HEAVY -> 550.0
        }
        HoodType.OUTDOOR_PATIO -> when (duty) {
            CookingDuty.LIGHT -> 325.0
            CookingDuty.MEDIUM -> 450.0
            CookingDuty.HEAVY -> 625.0
            CookingDuty.EXTRA_HEAVY -> 800.0
        }
        HoodType.VENTILATED_CEILING -> when (duty) {
            CookingDuty.LIGHT -> 275.0
            CookingDuty.MEDIUM -> 400.0
            CookingDuty.HEAVY -> 550.0
            CookingDuty.EXTRA_HEAVY -> 725.0
        }
    }

    private fun evaluateDuctVelocity(ductVelocityMs: Double): DuctVelocityStatus {
        return when {
            ductVelocityMs < NFPA_MIN_DUCT_VELOCITY_MS -> DuctVelocityStatus.FAIL_NFPA_MIN
            ductVelocityMs < 6.0 -> DuctVelocityStatus.LOW_GREASE_TRANSPORT
            ductVelocityMs <= 10.5 -> DuctVelocityStatus.OPTIMAL
            else -> DuctVelocityStatus.HIGH_VELOCITY
        }
    }

    private fun buildComplianceNotes(
        input: HoodCalculationInput,
        faceVelocityMs: Double,
        captureVelocityMs: Double,
        ductVelocityMs: Double,
        ductStatus: DuctVelocityStatus
    ): List<String> {
        val notes = mutableListOf<String>()
        if (input.overhangM < 0.15 && input.hoodType != HoodType.BACKSHELF && input.hoodType != HoodType.EYEBROW) {
            notes.add("Canopy overhang (${fmt2(input.overhangM)} m) is below typical 0.15 m (150 mm) minimum for thermal plume capture.")
        }
        when (input.hoodType) {
            HoodType.VENTILATED_CEILING -> notes.add("Ventilated Ceiling active (${fmt2(input.clearanceHeightM)} m clearance): verify modular cassette airtightness, UV-C/baffle cartridge access, and laminar MUA separation per DW172 & VDI 2052.")
            HoodType.CONDENSATE_HOOD -> notes.add("Type II Dishwasher Condensate Hood (IMC §507.3): provide sloped perimeter gutter + 15–25 mm indirect floor drain and watertight non-grease ductwork.")
            HoodType.TYPE_II_HEAT_EXHAUST -> notes.add("Type II Heat Removal Hood (IMC §507.3): restricted to non-grease sensible heat/steam loads; zero high-grease frying or open-flame charbroiling permitted.")
            HoodType.EYEBROW -> notes.add("Eyebrow Hood mounted directly over oven/washer door face to catch intermittent heat & steam bursts on door opening.")
            HoodType.PASSOVER -> notes.add("Passover Counter Hood: balance laminar make-up air away from open service face so plated food is never cooled or blown.")
            HoodType.WATER_MIST_WASH_HOOD -> notes.add("Water-Mist / Wash-Down Type I Hood: verify 2–4 bar cold mist spray pressure, drain trap to grease interceptor, and spark arrestor baffles.")
            HoodType.ADVANCED_FILTRATION_HOOD -> notes.add("UV-C / Ozone / ESP / Carbon Hood: interlock high-voltage/UV circuits with filter-presence switches and airflow differential switch.")
            HoodType.VENTLESS_RECIRCULATING -> notes.add("VENTLESS RECIRCULATING HOOD (UL 710B / NFPA 96 §14.4): Electric cooking ONLY (gas prohibited without AHJ variance + outdoor CO/NO₂ dilution); inbuilt UL 300 fire suppression & filter-proving interlocks are MANDATORY.")
            HoodType.OUTDOOR_PATIO -> notes.add("Outdoor / Covered Patio Hood: fabricate in marine-grade AISI 316L SS, specify IP65 weather-sealed electricals, and fit perimeter wind baffles on exposed sides.")
            else -> if (input.clearanceHeightM > 1.25 && input.hoodType != HoodType.BACKSHELF) {
                notes.add("Mounting clearance (${fmt2(input.clearanceHeightM)} m) exceeds 1.25 m; lowering canopy rim reduces required airflow.")
            }
        }
        if (captureVelocityMs < 0.22) {
            notes.add("Open-perimeter capture velocity (${fmt2(captureVelocityMs)} m/s) is low; verify cross-drafts near hood.")
        } else {
            notes.add("Perimeter capture velocity of ${fmt2(captureVelocityMs)} m/s and face velocity of ${fmt2(faceVelocityMs)} m/s achieved.")
        }
        if (input.hoodType == HoodType.VENTLESS_RECIRCULATING) {
            notes.add("Recirculating Airflow: Internal plenum & multi-stage HEPA/Carbon blower handles ${fmt0(faceVelocityMs * input.hoodLengthM * input.hoodDepthM * 3600.0)} m³/h without an exterior grease riser.")
        } else {
            when (ductStatus) {
                DuctVelocityStatus.FAIL_NFPA_MIN -> if (input.hoodType == HoodType.CONDENSATE_HOOD || input.hoodType == HoodType.TYPE_II_HEAT_EXHAUST) {
                    notes.add("Duct velocity (${fmt2(ductVelocityMs)} m/s) is low; for Type II non-grease ducts target 3.5–7.5 m/s with ≥ 2% drainage slope.")
                } else {
                    notes.add("CRITICAL: Duct velocity (${fmt2(ductVelocityMs)} m/s) is below NFPA 96 §8.2.2 minimum of 2.54 m/s (500 fpm).")
                }
                DuctVelocityStatus.LOW_GREASE_TRANSPORT -> notes.add("Duct velocity (${fmt2(ductVelocityMs)} m/s) exceeds 2.54 m/s min, but 6.0–10.5 m/s is recommended for grease transport.")
                DuctVelocityStatus.OPTIMAL -> notes.add("Duct velocity (${fmt2(ductVelocityMs)} m/s) is within optimal transport range (6.0–10.5 m/s).")
                DuctVelocityStatus.HIGH_VELOCITY -> notes.add("Duct velocity (${fmt2(ductVelocityMs)} m/s) exceeds 10.5 m/s; consider larger duct cross-section to curb noise.")
            }
        }
        notes.add("Open-Sides Installation Factor: ${resolveOpenSidesProfile(input).summaryLabel} (${fmt2(resolveOpenSidesProfile(input).dw172Factor)}× position/exposure factor).")
        notes.add("${input.kitchenLayout.label}: supply ${fmt0(input.makeUpAirRatio * 100)}% mechanical make-up air (${input.kitchenLayout.targetNegativePressurePa}).")
        return notes
    }

    private fun computeSpigotSizing(
        input: HoodCalculationInput,
        primary: StandardCalculationResult,
        supply: SupplyAirResult
    ): SpigotSizingResult {
        val hoodLenMm = input.hoodLengthM * 1000.0
        val hoodDepMm = input.hoodDepthM * 1000.0

        // Cross-check max collar depth available on canopy crown / plenum
        val maxExhPlenumDepthMm = when (input.hoodType) {
            HoodType.BACKSHELF, HoodType.EYEBROW -> 300.0
            HoodType.ISLAND_SINGLE, HoodType.DOUBLE_ISLAND, HoodType.PASSOVER, HoodType.OUTDOOR_PATIO ->
                (hoodDepMm * 0.45).coerceIn(250.0, 650.0)
            HoodType.VENTILATED_CEILING -> (hoodDepMm * 0.48).coerceIn(250.0, 600.0)
            else -> (hoodDepMm * 0.45).coerceIn(250.0, 550.0)
        }

        val optVel = resolveOptimumVelocities(input)
        val optimumExhVelMs = optVel.optimumSpigotVelocityMs
        val maxMainExhVelMs = optVel.maxMainDuctVelocityMs

        var exhCount = ceil(input.hoodLengthM / 3.0).toInt().coerceIn(1, 6)
        // If single spigot required area exceeds max plenum depth fit, split into additional spigots
        while (exhCount < 4) {
            val flowPerSpigotM3s = primary.flowM3PerSec / exhCount
            val reqDiameterMm = kotlin.math.sqrt((4.0 * (flowPerSpigotM3s / optimumExhVelMs)) / PI) * 1000.0
            if (reqDiameterMm <= maxExhPlenumDepthMm * 1.05) break
            exhCount++
        }

        val exhFlowPerSpigotM3h = primary.flowM3PerHour / exhCount
        val exhFlowPerSpigotM3s = primary.flowM3PerSec / exhCount
        val (exhCircMm, exhCircVelMs) = pickCircularSpigot(
            flowM3s = exhFlowPerSpigotM3s,
            targetVelMs = optimumExhVelMs,
            maxAllowedDiameterMm = maxExhPlenumDepthMm
        )
        val maxExhSlotLenMm = ((hoodLenMm / exhCount) - 200.0).coerceAtLeast(300.0)
        val (exhRectW, exhRectH, exhRectVelMs) = pickRectangularSpigot(
            flowM3s = exhFlowPerSpigotM3s,
            targetVelMs = optimumExhVelMs,
            maxHeightMm = maxExhPlenumDepthMm,
            maxWidthMm = maxExhSlotLenMm
        )

        val exhFitOk = (exhCircMm <= maxExhPlenumDepthMm + 50.0) &&
            (exhRectH <= maxExhPlenumDepthMm + 50.0) &&
            (exhRectW * exhCount <= hoodLenMm - 100.0)
        val mainExceedsMax = primary.ductVelocityMs > maxMainExhVelMs
        val activeSpigotVel = if (input.ductShape == DuctShape.CIRCULAR) exhCircVelMs else exhRectVelMs
        val spigotWithinCode = activeSpigotVel in optVel.codeMinSpigotVelocityMs..optVel.codeMaxSpigotVelocityMs &&
            activeSpigotVel >= NFPA_MIN_DUCT_VELOCITY_MS
        val spigotComplianceNote = if (spigotWithinCode) {
            "PASS: Collar velocity ${fmt2(activeSpigotVel)} m/s sits inside code optimum envelope (${fmt1(optVel.codeMinSpigotVelocityMs)}–${fmt1(optVel.codeMaxSpigotVelocityMs)} m/s; target ${fmt1(optimumExhVelMs)} m/s per ${optVel.codeBasisLabel})."
        } else {
            "CHECK: Collar velocity ${fmt2(activeSpigotVel)} m/s is outside optimum range (${fmt1(optVel.codeMinSpigotVelocityMs)}–${fmt1(optVel.codeMaxSpigotVelocityMs)} m/s; target ${fmt1(optimumExhVelMs)} m/s) — adjust spigot count or collar size."
        }
        val exhNote = buildString {
            append("Cross-checked against ${fmt2(input.hoodLengthM)}m × ${fmt2(input.hoodDepthM)}m hood (max plenum collar depth ~${fmt0(maxExhPlenumDepthMm)} mm): ")
            append("$exhCount × exhaust spigot(s) @ ${fmt0(exhFlowPerSpigotM3h)} m³/h each. ")
            append("Code optimum spigot exhaust velocity: ${fmt1(optimumExhVelMs)} m/s (${fmt1(optVel.codeMinSpigotVelocityMs)}–${fmt1(optVel.codeMaxSpigotVelocityMs)} m/s); Max main exhaust duct: ${fmt1(maxMainExhVelMs)} m/s")
            if (mainExceedsMax) {
                append(" (ALERT: current main duct ${fmt2(primary.ductVelocityMs)} m/s exceeds max suggestion!).")
            } else {
                append(" (current main duct ${fmt2(primary.ductVelocityMs)} m/s OK).")
            }
        }

        // Supply Spigot Sizing (Hood-Integrated Supply or Room Mechanical Supply)
        val supplySourceLabel = if (supply.supplyThroughHood) {
            "Hood-Integrated Laminar Supply"
        } else {
            "Mechanical Make-Up Air Supply"
        }
        val supplyTargetM3h = if (supply.supplyThroughHood) {
            supply.hoodIntegratedSupplyM3h.coerceAtLeast(100.0)
        } else {
            supply.mechanicalSupplyM3h.coerceAtLeast(100.0)
        }
        val supplyTargetM3s = supplyTargetM3h / 3600.0
        val optimumSupVelMs = if (input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN) 4.5 else 5.0
        val maxMainSupVelMs = if (input.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN) 6.5 else 7.5
        val maxSupPlenumDepthMm = if (supply.supplyThroughHood) {
            (hoodDepMm * 0.28).coerceIn(150.0, 350.0)
        } else {
            (hoodDepMm * 0.45).coerceIn(200.0, 550.0)
        }

        var supCount = if (supply.supplyThroughHood) {
            ceil(input.hoodLengthM / 2.5).toInt().coerceIn(1, 6)
        } else {
            ceil(input.hoodLengthM / 3.5).toInt().coerceIn(1, 6)
        }
        while (supCount < 4) {
            val flowPerSpigotM3s = supplyTargetM3s / supCount
            val reqDiaMm = kotlin.math.sqrt((4.0 * (flowPerSpigotM3s / optimumSupVelMs)) / PI) * 1000.0
            if (reqDiaMm <= maxSupPlenumDepthMm * 1.08) break
            supCount++
        }

        val supFlowPerSpigotM3h = supplyTargetM3h / supCount
        val supFlowPerSpigotM3s = supplyTargetM3s / supCount
        val (supCircMm, supCircVelMs) = pickCircularSpigot(
            flowM3s = supFlowPerSpigotM3s,
            targetVelMs = optimumSupVelMs,
            maxAllowedDiameterMm = maxSupPlenumDepthMm
        )
        val maxSupSlotLenMm = ((hoodLenMm / supCount) - 180.0).coerceAtLeast(250.0)
        val (supRectW, supRectH, supRectVelMs) = pickRectangularSpigot(
            flowM3s = supFlowPerSpigotM3s,
            targetVelMs = optimumSupVelMs,
            maxHeightMm = maxSupPlenumDepthMm,
            maxWidthMm = maxSupSlotLenMm
        )
        val supFitOk = (supCircMm <= maxSupPlenumDepthMm + 50.0) && (supRectH <= maxSupPlenumDepthMm + 50.0)
        val supNote = "$supplySourceLabel (${fmt0(supplyTargetM3h)} m³/h across $supCount spigot(s) @ ${fmt0(supFlowPerSpigotM3h)} m³/h ea): optimum spigot velocity ${fmt1(optimumSupVelMs)} m/s; max main supply duct ${fmt1(maxMainSupVelMs)} m/s."

        return SpigotSizingResult(
            exhaustSpigotCount = exhCount,
            exhaustFlowPerSpigotM3h = exhFlowPerSpigotM3h,
            exhaustCircularDiameterMm = exhCircMm,
            exhaustCircularVelocityMs = exhCircVelMs,
            exhaustRectWidthMm = exhRectW,
            exhaustRectHeightMm = exhRectH,
            exhaustRectVelocityMs = exhRectVelMs,
            optimumExhaustSpigotVelocityMs = optimumExhVelMs,
            maxMainExhaustDuctVelocityMs = maxMainExhVelMs,
            mainExhaustDuctExceedsMax = mainExceedsMax,
            exhaustHoodDimensionFitOk = exhFitOk,
            exhaustCrossCheckNote = exhNote,
            supplySpigotCount = supCount,
            supplyDesignFlowForSpigotM3h = supplyTargetM3h,
            supplySpigotSourceLabel = supplySourceLabel,
            supplyCircularDiameterMm = supCircMm,
            supplyCircularVelocityMs = supCircVelMs,
            supplyRectWidthMm = supRectW,
            supplyRectHeightMm = supRectH,
            supplyRectVelocityMs = supRectVelMs,
            optimumSupplySpigotVelocityMs = optimumSupVelMs,
            maxMainSupplyDuctVelocityMs = maxMainSupVelMs,
            supplyHoodDimensionFitOk = supFitOk,
            supplyCrossCheckNote = supNote,
            codeMinSpigotVelocityMs = optVel.codeMinSpigotVelocityMs,
            codeMaxSpigotVelocityMs = optVel.codeMaxSpigotVelocityMs,
            optimumSpigotCodeBasis = optVel.codeBasisLabel,
            spigotVelocityComplianceNote = spigotComplianceNote
        )
    }

    private fun pickCircularSpigot(
        flowM3s: Double,
        targetVelMs: Double,
        maxAllowedDiameterMm: Double
    ): Pair<Int, Double> {
        val candidates = STANDARD_DUCT_DIAMETERS_MM.filter { it <= maxAllowedDiameterMm * 1.15 }
            .ifEmpty { STANDARD_DUCT_DIAMETERS_MM }
        val chosen = candidates.minByOrNull { dia ->
            val area = PI * ((dia / 1000.0) / 2.0).pow(2)
            val vel = flowM3s / area
            kotlin.math.abs(vel - targetVelMs) + if (vel > targetVelMs * 1.35) 5.0 else 0.0
        } ?: 400
        val area = PI * ((chosen / 1000.0) / 2.0).pow(2)
        return chosen to (flowM3s / area)
    }

    private fun pickRectangularSpigot(
        flowM3s: Double,
        targetVelMs: Double,
        maxHeightMm: Double,
        maxWidthMm: Double
    ): Triple<Int, Int, Double> {
        val reqAreaM2 = flowM3s / targetVelMs
        val heightSteps = (150..maxHeightMm.roundToInt().coerceAtLeast(200) step 50).toList()
            .ifEmpty { listOf(200) }
        val maxW = maxWidthMm.roundToInt().coerceAtLeast(250)

        var bestW = 400
        var bestH = 250
        var bestScore = Double.MAX_VALUE

        for (h in heightSteps) {
            val rawW = ((reqAreaM2 / (h / 1000.0)) * 1000.0)
            val roundedW = ((ceil(rawW / 50.0) * 50.0).toInt()).coerceIn(h, maxOf(h, maxW))
            val aspect = roundedW.toDouble() / h.toDouble()
            if (aspect <= 3.0) {
                val vel = flowM3s / ((roundedW / 1000.0) * (h / 1000.0))
                val score = kotlin.math.abs(vel - targetVelMs) + (aspect - 1.5).coerceAtLeast(0.0) * 0.4
                if (score < bestScore) {
                    bestScore = score
                    bestW = roundedW
                    bestH = h
                }
            }
        }
        val actualVel = flowM3s / ((bestW / 1000.0) * (bestH / 1000.0))
        return Triple(bestW, bestH, actualVel)
    }

    fun computeDedicatedPcuSizing(
        input: HoodCalculationInput,
        primary: StandardCalculationResult,
        hoodPressureDropPa: Int
    ): PcuSizingResult = computePcuSizing(input, primary, hoodPressureDropPa)

    private fun computePcuSizing(
        input: HoodCalculationInput,
        primary: StandardCalculationResult,
        hoodPressureDropPa: Int
    ): PcuSizingResult {
        val pcu = input.pcuInput
        val hoodsConnected = pcu.numberOfHoodsConnected.coerceIn(1, 12)
        val totalFlowM3h = if (pcu.autoTotalFlowFromHoods) {
            primary.flowM3PerHour * hoodsConnected
        } else {
            pcu.manualTotalFlowM3h.coerceIn(500.0, 200000.0)
        }
        val totalFlowCfm = totalFlowM3h / CFM_TO_M3H
        val totalFlowLs = totalFlowM3h * M3H_TO_LS
        val totalFlowM3s = totalFlowM3h / 3600.0

        val stages = mutableListOf<PcuStageDrop>()
        if (pcu.preFilter != PreFilterType.NONE) {
            stages.add(
                PcuStageDrop(
                    stageName = "Pre-Filter (${pcu.preFilter.shortLabel})",
                    specDetail = pcu.preFilter.label,
                    pressureDropPa = pcu.preFilter.pressureDropPa,
                    sectionLengthMm = 300
                )
            )
        }
        if (pcu.bagFilterEnabled) {
            stages.add(
                PcuStageDrop(
                    stageName = "Bag Filter (F7/F8)",
                    specDetail = "EN 779 F7/F8 multi-pocket synthetic bag filter (500 mm pocket)",
                    pressureDropPa = 180,
                    sectionLengthMm = 600
                )
            )
        }
        if (pcu.uvcFilterEnabled) {
            stages.add(
                PcuStageDrop(
                    stageName = "UV-C Filter Module",
                    specDetail = "High-output 254 nm / 185 nm UV-C grease photolysis & odour lamp bank",
                    pressureDropPa = 45,
                    sectionLengthMm = 400
                )
            )
        }
        if (pcu.espEnabled) {
            stages.add(
                PcuStageDrop(
                    stageName = "ESP (Electrostatic Precipitator)",
                    specDetail = "Dual-stage high-voltage ionizer & aluminum collector cells (≥ 95% smoke/mist)",
                    pressureDropPa = 130,
                    sectionLengthMm = 650
                )
            )
        }
        if (pcu.hepaFilterEnabled) {
            stages.add(
                PcuStageDrop(
                    stageName = "HEPA Filter (H13/H14)",
                    specDetail = "Deep-pleat H13/H14 fine particulate terminal stage (≥ 99.95% @ 0.3 µm)",
                    pressureDropPa = 260,
                    sectionLengthMm = 450
                )
            )
        }
        if (pcu.carbonFilter != CarbonFilterType.NONE) {
            stages.add(
                PcuStageDrop(
                    stageName = "Carbon Filter (${pcu.carbonFilter.shortLabel})",
                    specDetail = pcu.carbonFilter.label,
                    pressureDropPa = pcu.carbonFilter.pressureDropPa,
                    sectionLengthMm = pcu.carbonFilter.sectionLengthMm
                )
            )
        }
        stages.add(
            PcuStageDrop(
                stageName = "Casing & Inlet/Outlet Transitions",
                specDetail = "Double-skin 50 mm rockwool acoustic insulated plenum & transition collars",
                pressureDropPa = 60,
                sectionLengthMm = 300
            )
        )

        val internalDropPa = stages.sumOf { it.pressureDropPa }
        val ductLossPa = pcu.ductworkAndDischargeLossPa.roundToInt().coerceIn(50, 2000)
        val externalStaticPa = if (pcu.autoCalculateExternalStaticPressure) {
            hoodPressureDropPa + ductLossPa
        } else {
            pcu.manualExternalStaticPressurePa.roundToInt().coerceIn(100, 3000)
        }
        val totalStaticPa = externalStaticPa + internalDropPa

        // Module grid based on 610x610 mm standard module at ≤ 2.45 m/s (~3,250 m3/h max per cell)
        val cellCount = ceil(totalFlowM3h / 3200.0).toInt().coerceIn(1, 24)
        val rows = when {
            cellCount <= 2 -> 1
            cellCount <= 6 -> 2
            cellCount <= 12 -> 3
            else -> 4
        }
        val cols = ceil(cellCount.toDouble() / rows.toDouble()).toInt().coerceAtLeast(1)
        val totalModules = cols * rows
        val faceAreaM2 = (cols * 0.61) * (rows * 0.61)
        val faceVelocityMs = totalFlowM3s / faceAreaM2

        val cabinetWidthMm = cols * 610 + 160
        val cabinetHeightMm = rows * 610 + 180
        val fanSectionLenMm = if (pcu.fanEnabled) pcu.fanType.sectionLengthMm else 0
        val cabinetLengthMm = stages.sumOf { it.sectionLengthMm } + fanSectionLenMm

        val fanEff = if (pcu.fanEnabled) pcu.fanType.totalEfficiency else 0.70
        val shaftKw = (totalFlowM3s * totalStaticPa) / (1000.0 * fanEff)
        val stdMotorsKw = listOf(0.55, 0.75, 1.1, 1.5, 2.2, 3.0, 4.0, 5.5, 7.5, 11.0, 15.0, 18.5, 22.0, 30.0, 37.0, 45.0, 55.0, 75.0)
        val motorKw = stdMotorsKw.firstOrNull { it >= shaftKw * 1.15 } ?: 75.0
        val vfdKw = if (pcu.vfdEnabled && pcu.fanEnabled) motorKw else 0.0

        val (pcuSpigotDia, _) = pickCircularSpigot(
            flowM3s = totalFlowM3s,
            targetVelMs = 8.0,
            maxAllowedDiameterMm = min(cabinetWidthMm, cabinetHeightMm) * 0.85
        )

        val notes = mutableListOf<String>()
        notes.add("Hood Static Loss (${input.treatmentOption.label}): $hoodPressureDropPa Pa + External Duct/Louver Loss: $ductLossPa Pa → Fan External Static Pressure (ESP): $externalStaticPa Pa.")
        notes.add("PCU Internal Filter & Module Loss: $internalDropPa Pa → Extraction Fan Total Static Pressure (TSP): $totalStaticPa Pa.")
        if (isSolidFuelActive(input) && !pcu.espEnabled) {
            notes.add("ALERT: Solid fuel / charcoal cooking strongly recommends an ESP + Water Mist upstream arrestor for smoke/particulate abatement.")
        }
        if (pcu.carbonFilter == CarbonFilterType.CYLINDRICAL) {
            notes.add("Cylindrical Carbon Canisters selected: allows 0.15–0.20 s gas contact time & bulk carbon pellet refilling; cabinet length increases by +300 mm over V-Bank.")
        } else if (pcu.carbonFilter == CarbonFilterType.V_BANK_BOX) {
            notes.add("V-Bank Box Carbon Filters selected: lower pressure drop (190 Pa) & compact 600 mm module length; ensure ≥ 85% upstream grease removal (ESP + Bag).")
        }
        if (pcu.vfdEnabled && pcu.fanEnabled) {
            notes.add("VFD (${fmt1(vfdKw)} kW) included: enables DCV airflow modulation, soft-start, and dirty-filter static pressure compensation up to ${totalStaticPa} Pa.")
        } else if (pcu.fanEnabled && !pcu.vfdEnabled) {
            notes.add("WARNING: VFD omitted — dirty-filter balancing relies on manual damper adjustment and cannot integrate with DCV turndown.")
        }
        if (!pcu.autoCalculateExternalStaticPressure && externalStaticPa < hoodPressureDropPa) {
            notes.add("WARNING: Entered External Static Pressure ($externalStaticPa Pa) is below the selected Hood Pressure Drop ($hoodPressureDropPa Pa).")
        }

        return PcuSizingResult(
            numberOfHoodsConnected = hoodsConnected,
            perHoodFlowM3h = primary.flowM3PerHour,
            totalExtractionFlowM3h = totalFlowM3h,
            totalExtractionFlowCfm = totalFlowCfm,
            totalExtractionFlowLs = totalFlowLs,
            hoodPressureDropPa = hoodPressureDropPa,
            ductworkAndDischargeLossPa = ductLossPa,
            externalStaticPressurePa = externalStaticPa,
            pcuInternalStaticPressurePa = internalDropPa,
            totalStaticPressurePa = totalStaticPa,
            stageBreakdown = stages,
            filterCellCount = totalModules,
            gridColumns = cols,
            gridRows = rows,
            pcuFaceVelocityMs = faceVelocityMs,
            cabinetLengthMm = cabinetLengthMm,
            cabinetWidthMm = cabinetWidthMm,
            cabinetHeightMm = cabinetHeightMm,
            estimatedShaftPowerKw = shaftKw,
            recommendedMotorKw = motorKw,
            recommendedVfdKw = vfdKw,
            spigotDiameterMm = pcuSpigotDia,
            pcuComplianceNotes = notes
        )
    }

    fun isSolidFuelActive(input: HoodCalculationInput): Boolean =
        input.fuelType == FuelType.SOLID_FUEL ||
            (input.useApplianceSchedule && input.appliances.any {
                it.fuelType == FuelType.SOLID_FUEL || it.duty == CookingDuty.EXTRA_HEAVY
            })

    fun hasCookingEquipment(input: HoodCalculationInput): Boolean =
        input.useApplianceSchedule && input.appliances.any { !it.isDishwasherEquipment }

    fun allowedTreatmentOptions(input: HoodCalculationInput): List<HoodTreatmentOption> = when {
        input.hoodType == HoodType.CONDENSATE_HOOD || input.hoodType == HoodType.TYPE_II_HEAT_EXHAUST ->
            listOf(HoodTreatmentOption.NO_OPTION)
        isSolidFuelActive(input) -> listOf(HoodTreatmentOption.WATER_MIST)
        input.hoodType == HoodType.WATER_MIST_WASH_HOOD -> listOf(
            HoodTreatmentOption.WATER_WASH_MISTY,
            HoodTreatmentOption.WATER_WASH,
            HoodTreatmentOption.UVC_WATER_WASH_MISTY,
            HoodTreatmentOption.UVC_MISTY_COMBINED
        )
        input.hoodType == HoodType.ADVANCED_FILTRATION_HOOD -> listOf(
            HoodTreatmentOption.UVC,
            HoodTreatmentOption.UVC_MISTY_COMBINED,
            HoodTreatmentOption.UVC_WATER_WASH,
            HoodTreatmentOption.UVC_WATER_WASH_MISTY
        )
        input.hoodType == HoodType.VENTLESS_RECIRCULATING -> listOf(
            HoodTreatmentOption.NO_OPTION,
            HoodTreatmentOption.UVC
        )
        else -> HoodTreatmentOption.entries.filterNot { it.requiresSolidFuelOnly }
    }

    private fun buildVentlessGuidance(input: HoodCalculationInput): VentlessRecirculationGuidance? {
        if (input.hoodType != HoodType.VENTLESS_RECIRCULATING) return null
        val apps = if (input.useApplianceSchedule) input.appliances else emptyList()
        val hasSolidFuel = isSolidFuelActive(input)
        val hasGas = input.fuelType == FuelType.GAS || apps.any { it.fuelType == FuelType.GAS }
        return VentlessRecirculationGuidance(
            hasGasEquipmentWarning = hasGas,
            hasSolidFuelHazard = hasSolidFuel,
            inbuiltFireSuppressionMandatory = true,
            fireSuppressionSummary = "YES — INBUILT UL 300 / UL 300A FIRE SUPPRESSION IS MANDATORY: A ventless (recirculating) hood MUST ship with a factory-integrated, UL 300/UL 300A listed wet-chemical fire suppression system engineered inside its own hood chassis (never rely on building ceiling sprinklers). Nozzles must protect the grease baffle bank, the plenum upstream of the HEPA/activated carbon filter stack (since trapped grease + activated carbon create a high-intensity fuel bed), and every appliance footprint below, hardwired to shunt-trip electric power, shut down or bypass the recirculating blower per UL 710B listing, and provide an accessible remote manual pull station along the path of egress.",
            whyGasIsProhibitedSummary = "Gas-operated cooking equipment (Natural Gas / LPG) MUST NOT be installed beneath a closed-loop Ventless (Recirculating) Hood under UL 710B, IMC §507.2, NFPA 96 §14.4, and BS 6173.",
            whyGasIsProhibitedReasons = listOf(
                "Toxic Combustion Gas Bypass (CO, NO₂ & CO₂): Baffle grease filters, ESP cells, H13 HEPA media, and standard activated carbon pellets CANNOT capture carbon monoxide (CO), nitrogen dioxide (NO₂), carbon dioxide (CO₂), water vapour, or unburned hydrocarbon fuel — recirculating exhaust discharges lethal combustion products straight back into the occupied kitchen/mall.",
                "Activated Carbon Bed Thermal Desorption & Ignition Risk: Gas burners exhaust 200–400 °C flue gases alongside cooking plumes; this high thermal load strips adsorbed VOCs back out of the activated carbon bed and can ignite grease-loaded HEPA/carbon media inside the unit.",
                "Oxygen Depletion & Flashback Hazard: Without continuous mechanical flue discharge to outdoors, combustion air oxygen drops inside tight kiosks/mall kitchens, causing incomplete combustion and runaway CO generation.",
                "Zero UL 710B / Regulatory Listing for Gas: Virtually all UL 710B / NSF ventless recirculating hoods are exclusively listed for ELECTRIC cooking equipment (max kW & cooking surface limits strictly audited)."
            ),
            insistedGasPrecautions = listOf(
                "Primary Engineering Directive: Replace gas appliances with high-efficiency Electric / Induction equipment before issuing any ventless design — most AHJs/Civil Defence authorities flatly reject gas under closed-loop recirculation.",
                "1. Separate Outside Flue OR BS 6173 Continuous Outdoor Dilution Air (If AHJ Variance Granted): Gas combustion flue gases MUST either be vented outdoors via a direct sealed Category B/type flue OR backed by dedicated continuous mechanical outdoor air + extraction at ≥ 1.75–2.5 m³/h per kW (BS 6173 / ASHRAE 62.1) — NEVER operate gas in 100% sealed zero-outdoor-air recirculation.",
                "2. Dual Hardwired CO, NO₂ & LEL Gas Detectors + Fail-Closed Gas Solenoid: Install calibrated CO (alarm ≤ 25 ppm), NO₂, and LEL gas sensors at hood discharge & breathing zone hardwired to close the main fail-closed gas solenoid valve on any fault.",
                "3. Multi-Stage Filter-Presence & Saturation DP Interlocks: Wire microswitches + differential-pressure (DP) proving switches across baffle, HEPA, and carbon stages so burner gas valves CANNOT open if any filter is missing, unseated, or clogged.",
                "4. Plenum Thermal Cutoff Upstream of Carbon (≤ 110 °C / 230 °F) + High-Temp Metal Filtration: Provide a hardwired plenum high-temperature reset switch shutting off gas before flue heat reaches activated carbon media, paired with certified inbuilt UL 300 suppression.",
                "5. Absolute Zero-Tolerance Solid-Fuel Ban: Even with AHJ gas precautions, Charcoal, Wood, Pelleted, or Tandoor solid-fuel appliances remain 100% prohibited under ventless systems."
            ),
            pros = listOf(
                "Zero exterior grease-riser shaft or roof fan penetration — enables cooking in historic buildings, airports, mall kiosks, basements, and pop-up sites.",
                "Multi-stage filtration (UL 1046 Baffle + ESP/MERV + H13 HEPA + Activated Carbon) removes ~99%+ particulate grease aerosol and strong cooking odors before air re-enters the space.",
                "Rapid plug-and-play installation compared to 2-hour fire-rated welded risers and rooftop Ecology PCU plant rooms."
            ),
            cons = listOf(
                "Gas & Solid-Fuel Prohibition: Restricted to electric/induction cooking unless a strict AHJ variance with dedicated CO/NO₂ dilution & gas interlocks is approved.",
                "Zero Heat & Moisture Removal: Returns 100% of appliance sensible heat and steam directly into the kitchen — HVAC cooling & latent dehumidification loads increase sharply.",
                "High Consumable Filter Maintenance Cost: High internal ΔP (650–900+ Pa) plus frequent HEPA, pre-filter, and activated carbon cartridge replacements enforced by filter-lockout switches."
            ),
            dos = listOf(
                "DO verify UL 710B listing limits (maximum appliance kW, oil volume, and cooking height) match the exact electric appliance schedule.",
                "DO specify factory-inbuilt UL 300 / UL 300A automatic wet-chemical fire suppression interlocked to electric shunt-trip and blower shutoff/bypass.",
                "DO add dedicated room HVAC cooling tonnage and ASHRAE 62.1 fresh outdoor air equal to the full sensible + latent heat load of the appliances.",
                "DO maintain a stocked spare set of pre-filters, HEPA, and carbon cells on-site so differential-pressure interlocks never halt service during peak hours."
            ),
            donts = listOf(
                "DON'T install gas ranges, gas fryers, gas woks, or charcoal/wood grills under a closed-loop ventless hood (lethal CO/NO₂ + carbon fire risk).",
                "DON'T bypass filter-presence switches or run the hood with missing/saturated carbon or HEPA cartridges — uncaptured grease rapidly fouls the fan and triggers fire hazards.",
                "DON'T omit ceiling sprinkler coverage above the hood enclosure or block egress manual suppression pull stations."
            )
        )
    }

    private fun computeInstallationGeometry(
        input: HoodCalculationInput,
        spigots: SpigotSizingResult,
        supply: SupplyAirResult
    ): HoodInstallationGeometry {
        val hobHeightM = 0.90
        val isVentCeiling = input.hoodType == HoodType.VENTILATED_CEILING
        val installAfflM = if (isVentCeiling) {
            input.ventilatedCeilingHeightM
        } else {
            hobHeightM + input.clearanceHeightM
        }
        val bodyHeightM = (input.hoodBodyHeightMm / 1000.0).coerceIn(0.35, 1.00)
        val hoodTopAfflM = installAfflM + bodyHeightM
        val rcpAfflM = if (isVentCeiling) input.ventilatedCeilingHeightM else input.rcpCeilingHeightM
        val slabAfflM = max(rcpAfflM, hoodTopAfflM) + 0.55

        val deltaMm = ((rcpAfflM - hoodTopAfflM) * 1000.0).roundToInt()
        val intersectionType = when {
            isVentCeiling -> RcpIntersectionType.FLUSH_INTEGRAL_CEILING
            deltaMm in -25..25 -> RcpIntersectionType.FLUSH_AT_RCP
            deltaMm > 25 -> RcpIntersectionType.EXPOSED_SKIRT_INFILL_TO_RCP
            else -> RcpIntersectionType.RECESSED_THROUGH_RCP
        }
        val infillMm = if (!isVentCeiling && deltaMm > 0) deltaMm else 0
        val recessedMm = if (!isVentCeiling && deltaMm < 0) -deltaMm else 0

        val methodTitle = when (input.hoodType) {
            HoodType.WALL_CANOPY,
            HoodType.WATER_MIST_WASH_HOOD,
            HoodType.ADVANCED_FILTRATION_HOOD ->
                "Rear 1.5 mm SS Wall Z-Cleat + Front M10/M12 Structural Slab Drop Rods"
            HoodType.BACKSHELF ->
                "Heavy-Duty Rear SS Wall Gusset Brackets + Rear Equipment Deck Anchors"
            HoodType.EYEBROW ->
                "Rear Wall Flange Bracket + Direct Top Oven/Washer Front Structural Anchors"
            HoodType.PASSOVER ->
                "4-Corner M10/M12 Structural Slab Drop Rods + Pass-Counter Stanchion Support"
            HoodType.CONDENSATE_HOOD,
            HoodType.TYPE_II_HEAT_EXHAUST ->
                "Wall SS Z-Cleat / M10 Slab Rods + 2% Sloped Condensate Drain Line"
            HoodType.VENTLESS_RECIRCULATING ->
                "Self-Contained Rear Wall / Slab Heavy M12 Anchors (Zero Exterior Duct Riser)"
            HoodType.OUTDOOR_PATIO ->
                "Marine 316L SS M12 Structural Overhead Rods + Rigid Wind-Braced Perimeter Brackets"
            HoodType.ISLAND_SINGLE, HoodType.DOUBLE_ISLAND ->
                "4-Corner & Multi-Point M10/M12 Threaded Structural Slab Rods + Unistrut Grid"
            HoodType.VENTILATED_CEILING ->
                "Perimeter SS/Alu Wall Support Angles + Modular M10 Slab Grid Hangers"
        }

        val rcpDetail = when (intersectionType) {
            RcpIntersectionType.FLUSH_INTEGRAL_CEILING ->
                "Ventilated Ceiling cassettes form the flush RCP plane at ${fmt2(rcpAfflM)} m AFFL (${fmt0(rcpAfflM * 1000)} mm); perimeter sealed with SS wall L-angle and plenum void above (${fmt0((slabAfflM - rcpAfflM) * 1000)} mm)."
            RcpIntersectionType.FLUSH_AT_RCP ->
                "Hood top deck (${fmt2(hoodTopAfflM)} m AFFL) terminates flush with the RCP false ceiling (${fmt2(rcpAfflM)} m AFFL); seal perimeter gap with 50×50 mm brushed SS trim angle & food-grade silicone."
            RcpIntersectionType.EXPOSED_SKIRT_INFILL_TO_RCP ->
                "Hood top stops ${infillMm} mm below RCP (${fmt2(rcpAfflM)} m AFFL); fit a full-perimeter vertical SS infill closure skirt (${infillMm} mm high) up to the RCP ceiling with sealed exhaust/supply duct collars passing into the ceiling void."
            RcpIntersectionType.RECESSED_THROUGH_RCP ->
                "Upper ${recessedMm} mm of canopy recesses above the RCP ceiling (${fmt2(rcpAfflM)} m AFFL); frame RCP opening with 50×50 mm SS perimeter trim flange & fire-rated acoustic/hygiene gasket; spigots terminate cleanly inside ceiling plenum."
        }

        val steps = listOf(
            "1. Elevation Datum: Floor FFL 0.00 m → Cooking hob ${fmt2(hobHeightM)} m → Hood bottom lip at ${fmt2(installAfflM)} m AFFL (${fmt0(installAfflM * 1000)} mm; Clearance H = ${fmt2(input.clearanceHeightM)} m).",
            "2. Hood Box & Top Deck: Canopy length ${fmt2(input.hoodLengthM)} m × depth ${fmt2(input.hoodDepthM)} m × hood height ${fmt0(bodyHeightM * 1000)} mm → Top deck at ${fmt2(hoodTopAfflM)} m AFFL.",
            "3. Structural Suspension: ${methodTitle}; space drop-rods ≤ 1,500 mm centers to concrete slab (${fmt2(slabAfflM)} m AFFL) with lock-nuts & vibration isolators.",
            "4. RCP Ceiling Intersection (${intersectionType.shortLabel}): $rcpDetail",
            "5. Spigot & Plenum Connection: Connect ${spigots.exhaustSpigotCount}× exhaust spigot(s) (Ø${spigots.exhaustCircularDiameterMm} mm / ${spigots.exhaustRectWidthMm}×${spigots.exhaustRectHeightMm} mm)${if (supply.supplyThroughHood) " and ${spigots.supplySpigotCount}× hood supply spigot(s) (Ø${spigots.supplyCircularDiameterMm} mm)" else ""} inside the ceiling void above RCP before elbow transitions."
        )

        val openSidesProfile = resolveOpenSidesProfile(input)
        return HoodInstallationGeometry(
            applianceWorkingHeightM = hobHeightM,
            clearanceHeightM = input.clearanceHeightM,
            installationHeightAfflM = installAfflM,
            hoodBodyHeightM = bodyHeightM,
            hoodTopElevationAfflM = hoodTopAfflM,
            rcpCeilingHeightAfflM = rcpAfflM,
            slabHeightAfflM = slabAfflM,
            infillSkirtHeightMm = infillMm,
            recessedIntoPlenumMm = recessedMm,
            rcpIntersectionType = intersectionType,
            openSidesMethod = input.openSidesMethod,
            openSidesCount = openSidesProfile.openSidesCount,
            openSidesFactor = openSidesProfile.dw172Factor,
            openSidesSummary = openSidesProfile.summaryLabel,
            methodOfInstallationTitle = methodTitle,
            rcpIntersectionDetail = rcpDetail,
            installationSteps = steps
        )
    }

    private fun sanitizeInput(input: HoodCalculationInput): HoodCalculationInput {
        val ceilingH = input.ventilatedCeilingHeightM.coerceIn(2.10, 4.00)
        val effectiveClearance = if (input.hoodType == HoodType.VENTILATED_CEILING) {
            (ceilingH - 0.90).coerceIn(1.10, 3.10)
        } else {
            input.clearanceHeightM.coerceIn(0.4, 3.10)
        }
        val cleanBodyMm = input.hoodBodyHeightMm.coerceIn(350, 1000)
        val cleanRcpM = if (input.hoodType == HoodType.VENTILATED_CEILING) {
            ceilingH
        } else {
            input.rcpCeilingHeightM.coerceIn(2.10, 4.50)
        }

        val solidFuel = input.fuelType == FuelType.SOLID_FUEL ||
            (input.useApplianceSchedule && input.appliances.any {
                it.fuelType == FuelType.SOLID_FUEL || it.duty == CookingDuty.EXTRA_HEAVY
            })

        val enforcedTreatment = when {
            input.hoodType == HoodType.CONDENSATE_HOOD || input.hoodType == HoodType.TYPE_II_HEAT_EXHAUST ->
                HoodTreatmentOption.NO_OPTION
            solidFuel -> HoodTreatmentOption.WATER_MIST
            input.hoodType == HoodType.WATER_MIST_WASH_HOOD &&
                (input.treatmentOption == HoodTreatmentOption.NO_OPTION || input.treatmentOption == HoodTreatmentOption.UVC) ->
                HoodTreatmentOption.WATER_WASH_MISTY
            input.hoodType == HoodType.ADVANCED_FILTRATION_HOOD &&
                input.treatmentOption == HoodTreatmentOption.NO_OPTION ->
                HoodTreatmentOption.UVC
            input.hoodType == HoodType.VENTLESS_RECIRCULATING &&
                input.treatmentOption != HoodTreatmentOption.NO_OPTION &&
                input.treatmentOption != HoodTreatmentOption.UVC ->
                HoodTreatmentOption.NO_OPTION
            input.treatmentOption == HoodTreatmentOption.WATER_MIST -> HoodTreatmentOption.NO_OPTION
            else -> input.treatmentOption
        }

        val cleanAppliances = if (input.hoodType == HoodType.CONDENSATE_HOOD) {
            input.appliances.filter { it.isDishwasherEquipment }
        } else {
            input.appliances
        }

        val cleanPcu = input.pcuInput.copy(
            numberOfHoodsConnected = input.pcuInput.numberOfHoodsConnected.coerceIn(1, 12),
            manualTotalFlowM3h = input.pcuInput.manualTotalFlowM3h.coerceIn(500.0, 200000.0),
            ductworkAndDischargeLossPa = input.pcuInput.ductworkAndDischargeLossPa.coerceIn(50.0, 2000.0),
            manualExternalStaticPressurePa = input.pcuInput.manualExternalStaticPressurePa.coerceIn(100.0, 3000.0)
        )

        return input.copy(
            appliances = cleanAppliances,
            treatmentOption = enforcedTreatment,
            ventilatedCeilingHeightM = ceilingH,
            hoodLengthM = input.hoodLengthM.coerceIn(0.6, 20.0),
            hoodDepthM = input.hoodDepthM.coerceIn(0.5, 5.0),
            hoodBodyHeightMm = cleanBodyMm,
            rcpCeilingHeightM = cleanRcpM,
            clearanceHeightM = effectiveClearance,
            overhangM = input.overhangM.coerceIn(0.0, 0.6),
            simultaneityFactor = input.simultaneityFactor.coerceIn(0.3, 1.0),
            ductWidthMm = input.ductWidthMm.coerceIn(100.0, 3000.0),
            ductHeightMm = input.ductHeightMm.coerceIn(100.0, 3000.0),
            ductDiameterMm = input.ductDiameterMm.coerceIn(100.0, 2500.0),
            makeUpAirRatio = input.makeUpAirRatio.coerceIn(0.5, 1.0),
            dcvIdleTurndownRatio = input.dcvIdleTurndownRatio.coerceIn(0.40, 0.80),
            dcvPeakOperatingShare = input.dcvPeakOperatingShare.coerceIn(0.15, 0.90),
            pcuInput = cleanPcu,
            manualTotalKw = input.manualTotalKw.coerceIn(1.0, 1000.0)
        )
    }

    private fun fmt0(v: Double): String = String.format(java.util.Locale.US, "%,.0f", v)
    private fun fmt1(v: Double): String = String.format(java.util.Locale.US, "%.1f", v)
    private fun fmt2(v: Double): String = String.format(java.util.Locale.US, "%.2f", v)
    private fun fmt3(v: Double): String = String.format(java.util.Locale.US, "%.3f", v)
}
