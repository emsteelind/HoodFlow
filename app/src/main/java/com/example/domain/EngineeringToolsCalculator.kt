package com.example.domain

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

object EngineeringToolsCalculator {

    private val standardCircularDiametersMm = listOf(
        150, 160, 180, 200, 224, 250, 280, 300, 315, 355, 400, 450,
        500, 560, 600, 630, 710, 800, 900, 1000, 1120, 1250, 1400, 1600
    )

    fun enrichBundle(
        baseBundle: FullCalculationBundle,
        greaseFilterConfig: GreaseFilterConfig = GreaseFilterConfig(),
        ductSizerConfig: DuctSizerConfig = DuctSizerConfig(),
        spigotCalcConfig: SpigotCalculatorConfig = SpigotCalculatorConfig(),
        hangingLoadConfig: HangingLoadConfig = HangingLoadConfig(),
        pressureDropConfig: PressureDropConfig = PressureDropConfig(),
        multiKitchenConfig: MultiKitchenProjectConfig = MultiKitchenProjectConfig(),
        userInterventionNotes: List<UserInterventionNote> = emptyList()
    ): FullCalculationBundle {
        val filterRes = calculateGreaseFilter(baseBundle, greaseFilterConfig)
        val bundleWithFilter = baseBundle.copy(greaseFilterResult = filterRes)
        val ductRes = calculateDuctSizer(bundleWithFilter, ductSizerConfig)
        val spigotRes = calculateSpigotSizer(bundleWithFilter, spigotCalcConfig)
        val seismicRes = calculateSeismicHangingLoad(bundleWithFilter, hangingLoadConfig)
        val bundleWithTools = bundleWithFilter.copy(
            ductSizerResult = ductRes,
            spigotCalcResult = spigotRes,
            seismicHangingResult = seismicRes
        )
        val pressureDropRes = calculatePressureDrop(bundleWithTools, pressureDropConfig)
        val multiRes = calculateMultiKitchenSuite(multiKitchenConfig)
        val thermalCfd = calculateThermalPlumeCfd(bundleWithTools)
        return bundleWithTools.copy(
            pressureDropResult = pressureDropRes,
            multiKitchenResult = multiRes,
            thermalPlumeCfd = thermalCfd,
            userInterventionNotes = userInterventionNotes
        )
    }

    fun calculateGreaseFilter(
        bundle: FullCalculationBundle,
        config: GreaseFilterConfig
    ): GreaseFilterAnalysisResult {
        val effective = bundle.effectiveInput
        val flowM3s = bundle.primaryResult.flowM3PerSec.coerceAtLeast(0.05)
        val isCondensate = effective.hoodType == HoodType.CONDENSATE_HOOD ||
            effective.hoodType == HoodType.TYPE_II_HEAT_EXHAUST

        val activeType = if (isCondensate && config.filterType.permittedForTypeIGrease) {
            Ul1046GreaseFilterType.SLOPED_CONDENSATE_GUTTER
        } else {
            config.filterType
        }

        // Net open filter media factor (~0.76 of nominal 500x500 frame after mullions & baffle blades)
        val nominalModuleAreaM2 = ((config.moduleWidthMm / 1000.0) * (config.moduleHeightMm / 1000.0)).coerceAtLeast(0.12)
        val netFreeRatio = when (activeType) {
            Ul1046GreaseFilterType.UL1046_STAINLESS_BAFFLE -> 0.76
            Ul1046GreaseFilterType.UL1046_HIGH_EFFICIENCY_CYCLONE -> 0.72
            Ul1046GreaseFilterType.STANDARD_WIRE_MESH -> 0.80
            Ul1046GreaseFilterType.SLOPED_CONDENSATE_GUTTER -> 0.88
        }

        val maxByHoodLength = max(2, ((effective.hoodLengthM * 1000.0 - 150.0) / config.moduleWidthMm).toInt())
        val requiredByFlow = ceil(flowM3s / (activeType.targetFaceVelocityMs * nominalModuleAreaM2 * netFreeRatio)).toInt()
            .coerceAtLeast(2)
        val recommendedModules = requiredByFlow.coerceIn(2, max(maxByHoodLength, requiredByFlow))
        val activeModules = (config.manualModuleCountOverride ?: recommendedModules).coerceIn(1, 24)

        val netFreeArea = (activeModules * nominalModuleAreaM2 * netFreeRatio).coerceAtLeast(0.08)
        val faceVel = flowM3s / netFreeArea

        // Velocity-squared pressure drop scaling around target velocity
        val velRatioSq = (faceVel / activeType.targetFaceVelocityMs).coerceIn(0.45, 2.4).pow(2)
        val cleanDp = (activeType.baseCleanDeltaPa * velRatioSq).roundToInt().coerceIn(20, 450)
        val loadingRatio = config.dirtyLoadingPercent.coerceIn(0, 100) / 100.0
        val operatingDp = (cleanDp + activeType.dirtyAdderPa * loadingRatio).roundToInt()
        val dirtyDesignDp = (cleanDp + activeType.dirtyAdderPa).roundToInt()

        val solidFuel = KitchenHoodCalculator.isSolidFuelActive(effective)
        val ulCompliant = when {
            isCondensate && !activeType.permittedForTypeIGrease -> true
            !isCondensate && activeType == Ul1046GreaseFilterType.STANDARD_WIRE_MESH -> false
            !isCondensate && activeType == Ul1046GreaseFilterType.SLOPED_CONDENSATE_GUTTER -> false
            else -> activeType.isUl1046Listed
        }

        val statusLabel = when {
            !isCondensate && activeType == Ul1046GreaseFilterType.STANDARD_WIRE_MESH ->
                "NON-COMPLIANT: Mesh Prohibited in Type I Grease Hood (UL 1046 / NFPA 96)"
            !isCondensate && activeType == Ul1046GreaseFilterType.SLOPED_CONDENSATE_GUTTER ->
                "NON-COMPLIANT: Baffle Filter Required for Grease Cooking"
            faceVel > 2.45 ->
                "UL 1046 OK — High Face Velocity (${String.format("%.2f", faceVel)} m/s, add module)"
            else ->
                "UL 1046 & NFPA 96 Compliant (${activeType.shortLabel})"
        }

        val details = buildList {
            add(activeType.complianceSummary)
            add("Install at 45° minimum angle from horizontal above deep grease gutter with drain cock/cup (NFPA 96 §6.2.3 & DW172).")
            add("No gaps permitted between filter banks; install blanking stainless filler plates to eliminate bypass grease streaks.")
            if (!isCondensate && activeType == Ul1046GreaseFilterType.STANDARD_WIRE_MESH) {
                add("CRITICAL CODE VIOLATION: Mesh filters collect liquid oil and allow flames to propagate into exhaust plenum/duct (NFPA 96 §6.2.1 prohibits mesh).")
            }
            if (solidFuel) {
                add("Solid Fuel Note: UL 1046 spark-arrestor baffle/cyclone bank MUST sit downstream of Water Mist spray bar and upstream of duct collar.")
            }
            if (faceVel > 2.25) {
                add("Face velocity ${String.format("%.2f", faceVel)} m/s exceeds 2.25 m/s optimal threshold — grease re-entrainment and noise increase; increase module count or dual-V bank.")
            } else if (faceVel < 0.90 && activeType.isUl1046Listed) {
                add("Face velocity ${String.format("%.2f", faceVel)} m/s is below 0.90 m/s minimum centrifugal turn-separation threshold in baffle blades — insert dummy filler plates on unused slots.")
            }
        }

        return GreaseFilterAnalysisResult(
            filterType = activeType,
            ul1046Compliant = ulCompliant,
            recommendedModuleCount = recommendedModules,
            activeModuleCount = activeModules,
            moduleDimensionsLabel = "${config.moduleWidthMm} × ${config.moduleHeightMm} mm",
            netFreeFaceAreaM2 = netFreeArea,
            faceVelocityMs = faceVel,
            cleanPressureDropPa = cleanDp,
            operatingPressureDropPa = operatingDp,
            dirtyDesignPressureDropPa = dirtyDesignDp,
            greaseEfficiencyPct = activeType.greaseCaptureEfficiencyPct,
            complianceStatusLabel = statusLabel,
            complianceDetails = details
        )
    }

    fun resolveCodeDuctVelocityLimits(input: HoodCalculationInput): Triple<Double, Double, Boolean> {
        val isGrease = input.hoodType !in listOf(HoodType.CONDENSATE_HOOD, HoodType.TYPE_II_HEAT_EXHAUST)
        val optVel = KitchenHoodCalculator.resolveOptimumVelocities(input)
        val isSolid = KitchenHoodCalculator.isSolidFuelActive(input) || input.hoodType == HoodType.WATER_MIST_WASH_HOOD
        val codeMin = when {
            !isGrease -> 4.0
            isSolid -> max(6.5, input.selectedCountry.minDuctVelocityMs)
            else -> max(5.5, input.selectedCountry.minDuctVelocityMs)
        }
        val codeMax = max(12.0, optVel.maxMainDuctVelocityMs)
        return Triple(codeMin, codeMax, isGrease)
    }

    fun calculateDuctSizer(
        bundle: FullCalculationBundle,
        config: DuctSizerConfig
    ): DuctSizerCalculationResult {
        val eff = bundle.effectiveInput
        val optVel = KitchenHoodCalculator.resolveOptimumVelocities(eff)
        val (codeMinVel, codeMaxVel, isGrease) = resolveCodeDuctVelocityLimits(eff)

        val flowM3h = if (config.useActiveHoodFlow) {
            bundle.primaryResult.flowM3PerHour
        } else {
            config.customAirflowM3h.coerceIn(200.0, 200000.0)
        }
        val flowCfm = flowM3h / 1.6990108
        val flowLs = flowM3h / 3.6
        val flowM3s = (flowM3h / 3600.0).coerceAtLeast(0.02)

        var circularDiaMm: Int
        var circularVel: Double
        var rectW: Int
        var rectH: Int
        var rectVel: Double
        val targetV: Double
        var clampedToMin = false

        if (config.sizingDriver == DuctSizingDriver.BY_DIMENSIONS) {
            val requestedCirDia = config.manualCircularDiaMm.coerceIn(150, 2000)
            val cirIdx = standardCircularDiametersMm.indexOfLast { it <= requestedCirDia }.let { if (it < 0) 0 else it }
            var activeCirIdx = cirIdx
            var cirD = standardCircularDiametersMm.getOrElse(activeCirIdx) { requestedCirDia }
            var cVel = flowM3s / (PI * (cirD / 2000.0).pow(2))
            if (cVel < codeMinVel) {
                clampedToMin = true
                while (cVel < codeMinVel && activeCirIdx > 0) {
                    activeCirIdx--
                    cirD = standardCircularDiametersMm[activeCirIdx]
                    cVel = flowM3s / (PI * (cirD / 2000.0).pow(2))
                }
                if (cVel < codeMinVel) {
                    // Smaller than 150mm not standard; clamp to 150mm min
                    cirD = 150
                    cVel = flowM3s / (PI * (cirD / 2000.0).pow(2))
                }
            }
            circularDiaMm = cirD
            circularVel = cVel

            var rW = ((config.manualRectWidthMm.coerceIn(150, 2400) / 50.0).roundToInt() * 50).coerceAtLeast(150)
            var rH = ((config.manualRectHeightMm.coerceIn(150, 1400) / 50.0).roundToInt() * 50).coerceAtLeast(150)
            if (rW < rH) {
                val t = rW; rW = rH; rH = t
            }
            var rVel = flowM3s / ((rW / 1000.0) * (rH / 1000.0))
            if (rVel < codeMinVel) {
                clampedToMin = true
                // Reduce width/height in 50mm increments so actual velocity meets grease code min
                while (rVel < codeMinVel && (rW > 200 || rH > 150)) {
                    if (rW - 50 >= rH && rW > 200) {
                        rW -= 50
                    } else if (rH > 150) {
                        rH -= 50
                    } else if (rW > 150) {
                        rW -= 50
                    } else break
                    rVel = flowM3s / ((rW / 1000.0) * (rH / 1000.0))
                }
            }
            rectW = rW
            rectH = rH
            rectVel = rVel
            targetV = (if (config.preferredShape == DuctShape.CIRCULAR) circularVel else rectVel)
                .coerceIn(codeMinVel, 20.0)
        } else {
            if (config.targetVelocityMs < codeMinVel - 0.01) {
                clampedToMin = true
            }
            targetV = config.targetVelocityMs.coerceIn(codeMinVel, codeMaxVel)
            val reqArea = flowM3s / targetV

            val rawDiaMm = sqrt((4.0 * reqArea) / PI) * 1000.0
            var cirIdx = standardCircularDiametersMm.indexOfFirst { it >= rawDiaMm }
            var cDia = if (cirIdx >= 0) {
                standardCircularDiametersMm[cirIdx]
            } else {
                (((rawDiaMm / 50.0).let { ceil(it) } * 50.0).toInt().coerceAtLeast(150))
            }
            var cVel = flowM3s / (PI * (cDia / 2000.0).pow(2))
            // Keep discrete standard circular diameter above codeMinVel if smaller standard fits under codeMaxVel
            if (cVel < codeMinVel && cirIdx > 0) {
                val smallerDia = standardCircularDiametersMm[cirIdx - 1]
                val smallerVel = flowM3s / (PI * (smallerDia / 2000.0).pow(2))
                if (smallerVel <= codeMaxVel) {
                    cDia = smallerDia
                    cVel = smallerVel
                }
            }
            circularDiaMm = cDia
            circularVel = cVel

            val maxH = config.maxRectHeightMm.coerceIn(150, 1200)
            var rH = ((maxH / 50.0).roundToInt() * 50).coerceIn(150, 1200)
            var rW = (ceil((reqArea / (rH / 1000.0)) * 1000.0 / 50.0) * 50).toInt().coerceAtLeast(200)
            while (rW.toDouble() / rH.toDouble() > 3.5 && rH < 1200) {
                rH += 50
                rW = (ceil((reqArea / (rH / 1000.0)) * 1000.0 / 50.0) * 50).toInt().coerceAtLeast(200)
            }
            if (rW < rH) {
                val swap = rW; rW = rH; rH = swap
            }
            var rVel = flowM3s / ((rW / 1000.0) * (rH / 1000.0))
            if (rVel < codeMinVel && rW > 200) {
                val stepDownVel = flowM3s / (((rW - 50) / 1000.0) * (rH / 1000.0))
                if (stepDownVel <= codeMaxVel) {
                    rW -= 50
                    rVel = stepDownVel
                }
            }
            rectW = rW
            rectH = rH
            rectVel = rVel
        }

        val aspectRatio = rectW.toDouble() / rectH.toDouble()
        // Huebscher equivalent circular diameter (mm)
        val deMm = (1.30 * ((rectW.toDouble() * rectH.toDouble()).pow(0.625)) /
            ((rectW + rectH).toDouble().pow(0.25))).roundToInt()

        val activeVel = if (config.preferredShape == DuctShape.CIRCULAR) circularVel else rectVel
        val activeDiaM = if (config.preferredShape == DuctShape.CIRCULAR) {
            circularDiaMm / 1000.0
        } else {
            deMm / 1000.0
        }

        // Standard galvanized/SS duct Darcy friction approximation (f ≈ 0.021, ρ ≈ 1.15 kg/m³ at warm exhaust)
        val density = 1.15
        val frictionFactor = 0.021
        val paPerM = frictionFactor * (1.0 / activeDiaM.coerceAtLeast(0.1)) * (0.5 * density * activeVel * activeVel)
        val fittingLossPa = config.equivalentFittingsCount.coerceIn(0, 25) * 0.35 * (0.5 * density * activeVel * activeVel)
        val totalLossPa = (paPerM * config.straightDuctRunM.coerceIn(1.0, 250.0) + fittingLossPa).roundToInt()

        val velocityStatus = when {
            activeVel < 2.54 -> DuctVelocityStatus.FAIL_NFPA_MIN
            activeVel < 6.0 -> DuctVelocityStatus.LOW_GREASE_TRANSPORT
            activeVel > 10.5 -> DuctVelocityStatus.HIGH_VELOCITY
            else -> DuctVelocityStatus.OPTIMAL
        }

        val isCondensate = !isGrease
        val gaugeSpec = when {
            eff.hoodType == HoodType.VENTLESS_RECIRCULATING ->
                "Ventless Self-Contained Unit (UL 710B): Zero exterior grease duct riser; integral multi-stage HEPA/Carbon blower exhausts treated air to kitchen/plenum."
            isCondensate ->
                "Type II Condensate / Heat Exhaust: ≥ 0.9 mm (20 ga) Stainless Steel 304/316L w/ soldered/sealed seams sloped to drain."
            else ->
                "Type I Grease Duct (NFPA 96 / DW172): ≥ 1.6 mm (16 ga) Black Carbon Steel or ≥ 1.2 mm (18 ga) SS 304/316 continuous liquid-tight welded."
        }

        val deltaFromOpt = kotlin.math.abs(activeVel - optVel.optimumMainDuctVelocityMs)
        val complianceNote = when {
            clampedToMin ->
                "CODE FLOOR ENFORCED (≥ ${String.format("%.1f", codeMinVel)} m/s): Sub-minimum grease velocity rejected per ASHRAE 154 / DW/172 / NFPA 96; duct auto-adjusted to keep ${String.format("%.2f", activeVel)} m/s."
            activeVel < 2.54 ->
                "FAIL (NFPA 96 §8.2.2): Below 2.54 m/s (500 fpm) minimum transport limit."
            activeVel < 6.0 && isGrease ->
                "LOW TRANSPORT (${String.format("%.2f", activeVel)} m/s): Above ${String.format("%.1f", codeMinVel)} m/s absolute floor, but below 6.0 m/s self-scouring grease transport; optimum is ${String.format("%.1f", optVel.optimumMainDuctVelocityMs)} m/s."
            activeVel > optVel.maxMainDuctVelocityMs ->
                "HIGH VELOCITY (${String.format("%.2f", activeVel)} m/s): Exceeds ${String.format("%.1f", optVel.maxMainDuctVelocityMs)} m/s limit; high noise & static ΔP."
            deltaFromOpt <= 0.85 ->
                "OPTIMAL (${String.format("%.2f", activeVel)} m/s): Aligned with ${String.format("%.1f", optVel.optimumMainDuctVelocityMs)} m/s target (${optVel.codeBasisLabel})."
            else ->
                "COMPLIANT (${String.format("%.2f", activeVel)} m/s): Inside allowable ${String.format("%.1f", codeMinVel)}–${String.format("%.1f", optVel.maxMainDuctVelocityMs)} m/s code envelope (optimum ${String.format("%.1f", optVel.optimumMainDuctVelocityMs)} m/s)."
        }

        val notes = buildList {
            if (clampedToMin) {
                add("CODE GUARD ACTIVE: User input fell below ${String.format("%.1f", codeMinVel)} m/s minimum grease extraction velocity and was automatically bounded to preserve grease transport per NFPA 96 / DW/172 / ASHRAE 154.")
            }
            add("Sizing Driver: ${config.sizingDriver.label} | Code Min Floor = ${String.format("%.1f", codeMinVel)} m/s (Grease Service = ${if (isGrease) "Type I Grease" else "Type II Steam/Heat"}). ")
            add("Huebscher Equivalent Diameter De = $deMm mm • Aspect Ratio = ${String.format("%.2f", aspectRatio)}:1 (${if (aspectRatio <= 4.0) "SMACNA/DW172 Compliant ≤ 4:1" else "Exceeds 4:1 limit"}).")
            add("Static Friction Loss ≈ ${String.format("%.2f", paPerM)} Pa/m → ${totalLossPa} Pa total for ${config.straightDuctRunM.toInt()} m run + ${config.equivalentFittingsCount} bends.")
            add("Install bolted liquid-tight grease cleanouts every ≤ 3.0–3.6 m and at every change of direction (NFPA 96 §7.4 / BESA TR/19).")
        }

        return DuctSizerCalculationResult(
            designFlowM3h = flowM3h,
            designFlowCfm = flowCfm,
            designFlowLs = flowLs,
            targetVelocityMs = targetV,
            optimumCodeVelocityMs = optVel.optimumMainDuctVelocityMs,
            codeVelocityRangeLabel = optVel.codeBasisLabel,
            recommendedCircularDiameterMm = circularDiaMm,
            circularVelocityMs = circularVel,
            recommendedRectWidthMm = rectW,
            recommendedRectHeightMm = rectH,
            rectVelocityMs = rectVel,
            equivalentDiameterMm = deMm,
            aspectRatio = aspectRatio,
            aspectRatioCompliant = aspectRatio <= 4.0,
            frictionLossPaPerM = paPerM,
            estimatedTotalRunLossPa = totalLossPa,
            recommendedSheetGauge = gaugeSpec,
            velocityStatus = velocityStatus,
            velocityComplianceNote = complianceNote,
            notes = notes,
            sizingDriver = config.sizingDriver,
            codeMinVelocityMs = codeMinVel,
            codeMaxVelocityMs = codeMaxVel,
            isGreaseService = isGrease,
            velocityClampedToCodeMin = clampedToMin
        )
    }

    fun calculateSpigotSizer(
        bundle: FullCalculationBundle,
        config: SpigotCalculatorConfig
    ): SpigotCalculatorResult {
        val optVel = KitchenHoodCalculator.resolveOptimumVelocities(bundle.effectiveInput)
        val flowM3h = if (config.useActiveHoodFlow) {
            bundle.primaryResult.flowM3PerHour
        } else {
            config.customAirflowM3h.coerceIn(200.0, 150000.0)
        }
        val flowCfm = flowM3h / 1.6990108
        val flowLs = flowM3h / 3.6
        val autoCount = ceil(bundle.effectiveInput.hoodLengthM / 2.2).toInt().coerceIn(1, 6)
        val count = if (config.manualSpigotCount > 0) {
            config.manualSpigotCount.coerceIn(1, 10)
        } else {
            autoCount
        }
        val perSpigotM3h = flowM3h / count
        val perSpigotM3s = (perSpigotM3h / 3600.0).coerceAtLeast(0.01)
        val minSpigotV = optVel.codeMinSpigotVelocityMs
        val maxSpigotV = optVel.codeMaxSpigotVelocityMs.coerceAtLeast(11.0)
        val targetV = config.targetSpigotVelocityMs.coerceIn(minSpigotV, maxSpigotV)
        val reqArea = perSpigotM3s / targetV

        val rawDiaMm = sqrt((4.0 * reqArea) / PI) * 1000.0
        val cirIdx = standardCircularDiametersMm.indexOfFirst { it >= rawDiaMm }
        var diaMm = if (cirIdx >= 0) {
            standardCircularDiametersMm[cirIdx]
        } else {
            (((rawDiaMm / 50.0).let { ceil(it) } * 50.0).toInt().coerceAtLeast(150))
        }
        var circVel = perSpigotM3s / (PI * (diaMm / 2000.0).pow(2))
        if (circVel < minSpigotV && cirIdx > 0) {
            val smallerDia = standardCircularDiametersMm[cirIdx - 1]
            val smallerVel = perSpigotM3s / (PI * (smallerDia / 2000.0).pow(2))
            if (smallerVel <= maxSpigotV) {
                diaMm = smallerDia
                circVel = smallerVel
            }
        }

        val rectH = ((bundle.effectiveInput.hoodDepthM * 1000.0 * 0.25) / 50.0).roundToInt() * 50
        val boundedH = rectH.coerceIn(200, 350)
        val rectW = (ceil((reqArea / (boundedH / 1000.0)) * 1000.0 / 50.0) * 50).toInt().coerceAtLeast(250)
        val rectVel = perSpigotM3s / ((rectW / 1000.0) * (boundedH / 1000.0))

        // Spigot collar dynamic entry loss (K_entry ≈ 0.50 * 0.5 * rho * v^2)
        val collarLossPa = (0.50 * 0.5 * 1.15 * circVel * circVel).roundToInt().coerceAtLeast(8)

        val withinCode = circVel in optVel.codeMinSpigotVelocityMs..optVel.codeMaxSpigotVelocityMs &&
            circVel >= 2.54
        val velNote = if (withinCode) {
            "OPTIMAL: Spigot velocity ${String.format("%.2f", circVel)} m/s is within code envelope (${String.format("%.1f", optVel.codeMinSpigotVelocityMs)}–${String.format("%.1f", optVel.codeMaxSpigotVelocityMs)} m/s; code optimum ${String.format("%.1f", optVel.optimumSpigotVelocityMs)} m/s)."
        } else {
            "CODE GUARD / ENVELOPE: ${String.format("%.2f", circVel)} m/s vs permissible ${String.format("%.1f", optVel.codeMinSpigotVelocityMs)}–${String.format("%.1f", optVel.codeMaxSpigotVelocityMs)} m/s (target ${String.format("%.1f", optVel.optimumSpigotVelocityMs)} m/s)."
        }

        val note = "Size ${count} × collar(s) evenly spaced along hood top plenum at ≥ 300 mm clearance from canopy ends; provide 25 mm outward flange or 150 mm welded collar per UL 710 / DW172."

        return SpigotCalculatorResult(
            designFlowM3h = flowM3h,
            designFlowCfm = flowCfm,
            designFlowLs = flowLs,
            spigotCount = count,
            flowPerSpigotM3h = perSpigotM3h,
            circularDiameterMm = diaMm,
            circularVelocityMs = circVel,
            rectWidthMm = rectW,
            rectHeightMm = boundedH,
            rectVelocityMs = rectVel,
            collarPressureDropPa = collarLossPa,
            optimumSpigotVelocityMs = optVel.optimumSpigotVelocityMs,
            codeMinSpigotVelocityMs = optVel.codeMinSpigotVelocityMs,
            codeMaxSpigotVelocityMs = optVel.codeMaxSpigotVelocityMs,
            optimumCodeBasisLabel = optVel.codeBasisLabel,
            velocityWithinCodeEnvelope = withinCode,
            velocityStatusNote = velNote,
            collarSpecNote = note
        )
    }

    fun calculateThermalPlumeCfd(bundle: FullCalculationBundle): ThermalPlumeCfdResult {
        val eff = bundle.effectiveInput
        val primary = bundle.primaryResult
        val clearanceH = eff.clearanceHeightM.coerceIn(0.45, 3.2)
        val ambientTempC = 24.0
        val canopyAreaM2 = primary.canopyFaceAreaM2.coerceAtLeast(0.5)
        val faceVelMs = primary.faceVelocityMs

        val sourceItems: List<KitchenAppliance> = if (eff.useApplianceSchedule && eff.appliances.isNotEmpty()) {
            eff.appliances
        } else {
            listOf(
                KitchenAppliance(
                    name = "Composite Cooking Block (${eff.duty.label})",
                    powerKw = eff.effectiveConnectedKw,
                    lengthMm = (eff.hoodLengthM * 800.0).coerceAtLeast(600.0),
                    depthMm = (eff.hoodDepthM * 750.0).coerceAtLeast(600.0),
                    quantity = 1,
                    duty = eff.duty,
                    category = Dw172EquipmentCategory.RANGES_FRYERS,
                    fuelType = eff.fuelType
                )
            )
        }

        val totalItemLengthMm = sourceItems.sumOf { (it.lengthMm * it.quantity).coerceAtLeast(300.0) }.coerceAtLeast(1.0)
        var cursorFraction = 0.0f
        val zones = sourceItems.mapIndexed { idx, app ->
            val lenMm = (app.lengthMm * app.quantity).coerceAtLeast(300.0)
            val wFraction = (lenMm / totalItemLengthMm).toFloat().coerceIn(0.08f, 1.0f)
            val startFrac = cursorFraction.coerceIn(0f, 0.96f)
            val adjWidth = if (idx == sourceItems.lastIndex) (1.0f - startFrac).coerceAtLeast(0.06f) else wFraction
            cursorFraction = (startFrac + adjWidth).coerceAtMost(1.0f)

            val itemKw = (app.powerKw * app.quantity * eff.simultaneityFactor).coerceAtLeast(0.8)
            val convectiveShare = app.duty.defaultConvectiveShare * app.fuelType.dw172ConvectiveBoost
            val qcKw = (itemKw * convectiveShare).coerceAtLeast(0.3)

            // VDI 2052 / Heskestad buoyant plume centerline velocity at canopy entry height z = clearanceH
            val zEff = (clearanceH + 0.15).coerceAtLeast(0.5)
            val rawPlumeVel = 0.195 * qcKw.pow(1.0 / 3.0) * (zEff.pow(-1.0 / 3.0)) *
                (0.92 + 0.12 * app.airflowCoefficient)
            val plumeVel = rawPlumeVel.coerceIn(0.18, 2.25)

            // Centerline plume ΔT (K) scaling: ΔT ≈ 25 * Q_c^(2/3) * z^(-5/3), capped for realistic hood capture plane
            val deltaT = (16.5 * qcKw.pow(2.0 / 3.0) * zEff.pow(-5.0 / 3.0)).coerceIn(4.0, 92.0)
            val peakTemp = ambientTempC + deltaT
            val footprintM2 = ((app.lengthMm / 1000.0) * app.quantity * (app.depthMm / 1000.0)).coerceAtLeast(0.25)
            val flux = itemKw / footprintM2

            AppliancePlumeZone(
                applianceId = app.id,
                applianceName = if (app.quantity > 1) "${app.quantity}× ${app.name}" else app.name,
                fuelLabel = app.fuelType.label,
                duty = app.duty,
                startXFraction = startFrac,
                widthFraction = adjWidth,
                powerKw = itemKw,
                convectiveKw = qcKw,
                peakPlumeTempC = peakTemp,
                centerlineVelocityMs = plumeVel,
                heatFluxKwM2 = flux
            )
        }

        val maxVel = zones.maxOfOrNull { it.centerlineVelocityMs } ?: 0.55
        val minVel = zones.minOfOrNull { it.centerlineVelocityMs } ?: 0.30
        val maxTemp = zones.maxOfOrNull { it.peakPlumeTempC } ?: 42.0
        val minTemp = zones.minOfOrNull { it.peakPlumeTempC } ?: 30.0
        val totalQc = zones.sumOf { it.convectiveKw }

        val minCodeFace = eff.selectedCountry.minFaceVelocityMs.coerceAtLeast(0.25)
        val openSidesCount = bundle.installationGeometry.openSidesCount
        val openSidesFactor = bundle.installationGeometry.openSidesFactor
        val openSidesSummary = bundle.installationGeometry.openSidesSummary
        val openSideDraftPenalty = when {
            openSidesCount >= 4 -> 2.5
            eff.openSidesMethod == HoodOpenSidesMethod.BOTH_SIDES_OPEN -> 2.0
            openSidesCount == 1 -> -1.5
            else -> 0.0
        }
        val balanceOk = if (eff.kitchenLayout == KitchenLayoutType.OPEN_KITCHEN) {
            bundle.supplyAirResult.isBohNegativePressure15Compliant
        } else true
        val faceMargin = (faceVelMs / minCodeFace).coerceIn(0.5, 1.8)
        val rawEff = (82.0 + (faceMargin - 0.8) * 20.0 - (if (!balanceOk) 6.0 else 0.0) - openSideDraftPenalty)
            .roundToInt()
            .coerceIn(76, 99)
        val safe = faceVelMs >= minCodeFace && rawEff >= 90

        val spillageLabel = when {
            faceVelMs < minCodeFace -> "SPILLAGE RISK — Face Velocity Below ${String.format("%.2f", minCodeFace)} m/s"
            !balanceOk -> "PERIMETER SMELL RISK — Rebalance Open-Kitchen Negative Pressure"
            maxVel > faceVelMs * 2.8 -> "CONTAINED (Peak Plume ${String.format("%.2f", maxVel)} m/s — Verify Overhang ≥ ${(eff.overhangM * 1000).toInt()} mm)"
            else -> "CONTAINED — Full Thermal Plume Capture"
        }

        val summaryNotes = listOf(
            "Mini-CFD Convective Plume Model: ΣQ_c = ${String.format("%.1f", totalQc)} kW across ${zones.size} zone(s) over ${String.format("%.2f", canopyAreaM2)} m² canopy face (H = ${String.format("%.2f", clearanceH)} m).",
            "Hood Exposure Configuration: $openSidesSummary (${String.format("%.2f", openSidesFactor)}× factor, $openSidesCount open side(s), P_open = ${String.format("%.2f", primary.openPerimeterM)} m).",
            "Plume Velocity Envelope across Hood: Min ${String.format("%.2f", minVel)} m/s → Max ${String.format("%.2f", maxVel)} m/s (Hood Mean Face Vel = ${String.format("%.2f", faceVelMs)} m/s).",
            "Plume Temperature Envelope at Canopy Entry: Min ${String.format("%.1f", minTemp)} °C → Peak ${String.format("%.1f", maxTemp)} °C | Est. Capture Efficiency = $rawEff% ($spillageLabel)."
        )

        return ThermalPlumeCfdResult(
            zones = zones,
            maxPlumeVelocityMs = maxVel,
            minPlumeVelocityMs = minVel,
            maxPlumeTempC = maxTemp,
            minPlumeTempC = minTemp,
            totalConvectiveLoadKw = totalQc,
            hoodFaceVelocityMs = faceVelMs,
            captureEfficiencyPct = rawEff,
            spillageRiskLabel = spillageLabel,
            isSpillageSafe = safe,
            openSidesExposureLabel = openSidesSummary,
            openSidesFactor = openSidesFactor,
            openSidesCount = openSidesCount,
            cfdSummaryNotes = summaryNotes
        )
    }

    fun calculatePressureDrop(
        bundle: FullCalculationBundle,
        config: PressureDropConfig
    ): PressureDropResult {
        val eff = bundle.effectiveInput
        val flowM3h = if (config.useActiveHoodAndDuct) {
            bundle.ductSizerResult?.designFlowM3h ?: bundle.primaryResult.flowM3PerHour
        } else {
            config.customFlowM3h.coerceIn(200.0, 200000.0)
        }
        val flowCfm = flowM3h / 1.6990108
        val flowLs = flowM3h / 3.6
        val flowM3s = flowM3h / 3600.0

        // Pull active sized duct or active hood duct dimensions
        val sizedDuct = bundle.ductSizerResult
        val isCircular = eff.ductShape == DuctShape.CIRCULAR
        val ductSpecLabel: String
        val areaM2: Double
        val dhM: Double

        if (config.useActiveHoodAndDuct && sizedDuct != null) {
            if (isCircular) {
                val diaMm = sizedDuct.recommendedCircularDiameterMm
                ductSpecLabel = "Ø $diaMm mm Circular (${config.ductMaterial.shortLabel})"
                areaM2 = PI * ((diaMm / 1000.0) / 2.0).pow(2)
                dhM = diaMm / 1000.0
            } else {
                val w = sizedDuct.recommendedRectWidthMm
                val h = sizedDuct.recommendedRectHeightMm
                ductSpecLabel = "$w × $h mm Rectangular (De ${sizedDuct.equivalentDiameterMm} mm, ${config.ductMaterial.shortLabel})"
                areaM2 = (w / 1000.0) * (h / 1000.0)
                dhM = (sizedDuct.equivalentDiameterMm / 1000.0).coerceAtLeast(0.12)
            }
        } else if (isCircular) {
            val diaMm = eff.ductDiameterMm.roundToInt()
            ductSpecLabel = "Ø $diaMm mm Circular (${config.ductMaterial.shortLabel})"
            areaM2 = PI * ((diaMm / 1000.0) / 2.0).pow(2)
            dhM = (diaMm / 1000.0).coerceAtLeast(0.12)
        } else {
            val w = eff.ductWidthMm.roundToInt()
            val h = eff.ductHeightMm.roundToInt()
            val deMm = (1.30 * ((w.toDouble() * h.toDouble()).pow(0.625)) / ((w + h).toDouble().pow(0.25))).roundToInt()
            ductSpecLabel = "$w × $h mm Rectangular (De $deMm mm, ${config.ductMaterial.shortLabel})"
            areaM2 = (w / 1000.0) * (h / 1000.0)
            dhM = (deMm / 1000.0).coerceAtLeast(0.12)
        }

        val velocityMs = (flowM3s / areaM2.coerceAtLeast(0.01))
        val tempK = (config.exhaustGasTempC.coerceIn(15, 180) + 273.15)
        val densityKgM3 = 101325.0 / (287.05 * tempK)
        val kinematicViscosity = 1.51e-5 * (tempK / 293.15).pow(1.7)
        val reynolds = ((velocityMs * dhM) / kinematicViscosity).coerceAtLeast(2500.0)
        val relRoughness = (config.ductMaterial.roughnessMm / 1000.0) / dhM

        // Haaland explicit approximation of Colebrook-White Darcy friction factor
        val term = (relRoughness / 3.7).pow(1.11) + (6.9 / reynolds)
        val invSqrtF = -1.8 * log10(term)
        val frictionFactor = (1.0 / (invSqrtF * invSqrtF)).coerceIn(0.012, 0.055)

        val pvPa = 0.5 * densityKgM3 * velocityMs * velocityMs
        val paPerM = frictionFactor * (1.0 / dhM) * pvPa
        val runM = config.straightDuctLengthM.coerceIn(1.0, 250.0)
        val straightPa = (paPerM * runM).roundToInt()

        val k90 = config.elbows90Count.coerceIn(0, 30) * 0.35
        val k45 = config.elbows45Count.coerceIn(0, 30) * 0.20
        val kTees = config.teesOrBranchesCount.coerceIn(0, 15) * 0.55
        val kTrans = config.transitionsCount.coerceIn(0, 15) * 0.25
        val kDampers = config.volumeDampersCount.coerceIn(0, 10) * 0.52
        val kSpigotEntry = 0.50
        val kTerm = config.terminationType.kFactor

        val loss90Pa = (k90 * pvPa).roundToInt()
        val loss45Pa = (k45 * pvPa).roundToInt()
        val lossTeesPa = (kTees * pvPa).roundToInt()
        val lossTransPa = (kTrans * pvPa).roundToInt()
        val lossDampersPa = (kDampers * pvPa).roundToInt()
        val lossSpigotPa = (kSpigotEntry * pvPa).roundToInt()
        val lossTermPa = (kTerm * pvPa).roundToInt()

        val fittingsSumPa = loss90Pa + loss45Pa + lossTeesPa + lossTransPa + lossDampersPa + lossSpigotPa + lossTermPa
        val rawExternalDuctPa = straightPa + fittingsSumPa
        val safetyPct = config.safetyMarginPct.coerceIn(0, 30)
        val safetyBufferPa = (rawExternalDuctPa * (safetyPct / 100.0)).roundToInt()
        val totalExternalDuctPa = rawExternalDuctPa + safetyBufferPa

        val hoodAndFilterDp = if (config.includeHoodAndFilterDp) {
            val gfOp = bundle.greaseFilterResult?.operatingPressureDropPa ?: 0
            max(bundle.hoodPressureDropPa, gfOp)
        } else 0
        val pcuInternalDp = if (config.includePcuStagesDp) {
            bundle.pcuResult.pcuInternalStaticPressurePa
        } else 0

        val totalEspPa = hoodAndFilterDp + totalExternalDuctPa
        val totalTspPa = totalEspPa + pcuInternalDp
        val espInWg = totalEspPa * 0.00401865
        val tspInWg = totalTspPa * 0.00401865
        val fanShaftKw = ((flowM3s * totalTspPa) / (1000.0 * bundle.effectiveInput.pcuInput.fanType.totalEfficiency))

        val totalDenom = totalTspPa.coerceAtLeast(1).toDouble()
        fun pct(v: Int): Int = ((v / totalDenom) * 100.0).roundToInt()

        val lines = buildList {
            if (hoodAndFilterDp > 0) {
                add(
                    PressureDropComponentLine(
                        componentName = "Hood Plenum & Grease Filter Stage",
                        detailSpec = "${eff.hoodType.shortLabel} (${eff.treatmentOption.label})",
                        pressureDropPa = hoodAndFilterDp,
                        sharePct = pct(hoodAndFilterDp)
                    )
                )
            }
            add(
                PressureDropComponentLine(
                    componentName = "Spigot Collar Entry Loss",
                    detailSpec = "Canopy top plenum collar takeoff (K = 0.50)",
                    pressureDropPa = lossSpigotPa,
                    sharePct = pct(lossSpigotPa)
                )
            )
            add(
                PressureDropComponentLine(
                    componentName = "Straight Duct Run (${String.format("%.0f", runM)} m)",
                    detailSpec = "$ductSpecLabel @ ${String.format("%.2f", paPerM)} Pa/m",
                    pressureDropPa = straightPa,
                    sharePct = pct(straightPa)
                )
            )
            if (loss90Pa + loss45Pa > 0) {
                add(
                    PressureDropComponentLine(
                        componentName = "90° & 45° Elbows",
                        detailSpec = "${config.elbows90Count}× 90° (K=0.35) + ${config.elbows45Count}× 45° (K=0.20)",
                        pressureDropPa = loss90Pa + loss45Pa,
                        sharePct = pct(loss90Pa + loss45Pa)
                    )
                )
            }
            if (lossTeesPa + lossTransPa + lossDampersPa > 0) {
                add(
                    PressureDropComponentLine(
                        componentName = "Tees, Transitions & Dampers",
                        detailSpec = "${config.teesOrBranchesCount}× Branch + ${config.transitionsCount}× Transition + ${config.volumeDampersCount}× Damper",
                        pressureDropPa = lossTeesPa + lossTransPa + lossDampersPa,
                        sharePct = pct(lossTeesPa + lossTransPa + lossDampersPa)
                    )
                )
            }
            add(
                PressureDropComponentLine(
                    componentName = "Discharge Termination",
                    detailSpec = "${config.terminationType.shortLabel} (K = ${String.format("%.2f", kTerm)})",
                    pressureDropPa = lossTermPa,
                    sharePct = pct(lossTermPa)
                )
            )
            if (safetyBufferPa > 0) {
                add(
                    PressureDropComponentLine(
                        componentName = "Engineering Safety Margin (+$safetyPct%)",
                        detailSpec = "ASHRAE/CIBSE site fitting & fouling allowance on duct run",
                        pressureDropPa = safetyBufferPa,
                        sharePct = pct(safetyBufferPa)
                    )
                )
            }
            if (pcuInternalDp > 0) {
                add(
                    PressureDropComponentLine(
                        componentName = "PCU Internal Filtration Stages",
                        detailSpec = "Pre + Bag + UV-C + ESP + HEPA + Carbon + Casing",
                        pressureDropPa = pcuInternalDp,
                        sharePct = pct(pcuInternalDp)
                    )
                )
            }
        }

        val notes = listOf(
            "Darcy-Weisbach / Haaland Friction (${config.ductMaterial.shortLabel}, ε=${config.ductMaterial.roughnessMm} mm, T=${config.exhaustGasTempC}°C, ρ=${String.format("%.2f", densityKgM3)} kg/m³): ΔP_f = ${String.format("%.2f", paPerM)} Pa/m at ${String.format("%.2f", velocityMs)} m/s.",
            "External Duct + Fittings + Hood Static Pressure (ESP) = $totalEspPa Pa (${String.format("%.2f", espInWg)} in.w.g.).",
            "Total Fan Static Pressure including PCU stages (TSP) = $totalTspPa Pa (${String.format("%.2f", tspInWg)} in.w.g.) → Est. Fan Shaft Power = ${String.format("%.2f", fanShaftKw)} kW."
        )

        return PressureDropResult(
            airflowM3h = flowM3h,
            airflowCfm = flowCfm,
            airflowLs = flowLs,
            ductSpecLabel = ductSpecLabel,
            hydraulicDiameterMm = (dhM * 1000.0).roundToInt(),
            ductVelocityMs = velocityMs,
            airDensityKgM3 = densityKgM3,
            dynamicVelocityPressurePa = pvPa,
            frictionLossPaPerM = paPerM,
            straightDuctLossPa = straightPa,
            fittingsAndSpigotLossPa = fittingsSumPa,
            externalDuctSafetyBufferPa = safetyBufferPa,
            totalExternalDuctAndFittingsPa = totalExternalDuctPa,
            hoodAndFilterDropPa = hoodAndFilterDp,
            pcuInternalDropPa = pcuInternalDp,
            calculatedFanEspPa = totalEspPa,
            calculatedFanTspPa = totalTspPa,
            calculatedFanEspInWg = espInWg,
            calculatedFanTspInWg = tspInWg,
            estimatedFanShaftPowerKw = fanShaftKw,
            breakdownLines = lines,
            complianceNotes = notes
        )
    }

    fun calculateSeismicHangingLoad(
        bundle: FullCalculationBundle,
        config: HangingLoadConfig
    ): SeismicHangingLoadResult {
        val eff = bundle.effectiveInput
        val lenM = eff.hoodLengthM
        val depM = eff.hoodDepthM
        val bodyHM = eff.hoodBodyHeightMm / 1000.0

        // Sheet metal surface area: top deck + front/back + 2 ends + double-skin baffles/plenum allowance (* 1.38)
        val rawSurfaceM2 = (lenM * depM) + 2.0 * (lenM * bodyHM) + 2.0 * (depM * bodyHM)
        val ssDensityKgM3 = 7930.0
        val thicknessM = config.stainlessGaugeMm.coerceIn(1.0, 2.5) / 1000.0
        val shellWeightKg = rawSurfaceM2 * 1.38 * thicknessM * ssDensityKgM3

        // Internal baffles, lights, plenum, UV/water wash piping or suppression headers
        val filterModuleEst = bundle.greaseFilterResult?.activeModuleCount
            ?: ceil(bundle.primaryResult.flowM3PerSec / 0.30).toInt().coerceAtLeast(2)
        val internalsBase = lenM * 26.0 + (filterModuleEst * 4.8)
        val treatmentAddon = when (eff.treatmentOption) {
            HoodTreatmentOption.NO_OPTION -> 0.0
            HoodTreatmentOption.UVC -> lenM * 10.0
            HoodTreatmentOption.WATER_MIST, HoodTreatmentOption.WATER_WASH -> lenM * 24.0
            else -> lenM * 32.0
        }
        val internalsWeightKg = internalsBase + treatmentAddon

        // Wet grease + fire-suppression manifold + future fouling / seismic dynamic contingency (15%)
        val wetGreaseKg = (shellWeightKg + internalsWeightKg) * 0.16
        val totalWeightKg = shellWeightKg + internalsWeightKg + wetGreaseKg
        val totalForceKn = (totalWeightKg * 9.81) / 1000.0

        // Auto grid: front & back rows along hood length at max 1,400 mm span
        val columns = if (config.manualHangingPointCount >= 4) {
            ceil(config.manualHangingPointCount / 2.0).toInt().coerceIn(2, 10)
        } else {
            (ceil(lenM * 1000.0 / 1400.0).toInt() + 1).coerceIn(2, 10)
        }
        val rows = if (eff.hoodType == HoodType.DOUBLE_ISLAND || eff.hoodType == HoodType.PASSOVER || depM >= 1.8) 3 else 2
        val autoPoints = rows * columns
        val totalPoints = if (config.manualHangingPointCount >= 4) config.manualHangingPointCount else autoPoints
        val spacingMm = ((lenM * 1000.0 - 200.0) / (columns - 1).coerceAtLeast(1)).roundToInt().coerceAtLeast(450)

        val staticPerPointKg = totalWeightKg / totalPoints
        val staticPerPointKn = totalForceKn / totalPoints

        // Seismic load amplification (ASCE 7 / IBC Fp = a * Wp, plus vertical Ev = uplift * Wp)
        val horizShearTotalKn = totalForceKn * config.seismicZone.horizontalAccelFactor
        val combinedPointKn = staticPerPointKn * (1.0 + config.seismicZone.verticalUpliftFactor) +
            (horizShearTotalKn / totalPoints) * 0.65

        val rodSafetyFactor = config.dropRodSize.tensileAllowableKn / combinedPointKn.coerceAtLeast(0.05)
        val rodAdequate = rodSafetyFactor >= 5.0

        val anchorSpec = when (config.seismicZone) {
            SeismicZoneCategory.HIGH_SDC_EF ->
                "ETA Option 1 / ICC-ES Seismic Qualified M${config.dropRodSize.diameterMm} Stainless Undercut or Heavy Expansion Anchor into structural RC slab (min embed ≥ ${config.dropRodSize.diameterMm * 6} mm); NO plastic plugs."
            SeismicZoneCategory.MODERATE_SDC_CD ->
                "M${config.dropRodSize.diameterMm} SS 304/316 Mechanical Wedge/Through-Bolt Concrete Slab Anchor + locknuts & spring washers; trapeze unistrut if avoiding deck ribs."
            SeismicZoneCategory.LOW_SDC_AB ->
                "M${config.dropRodSize.diameterMm} Galvanized / SS 304 Drop-In or Wedge Anchor to structural soffit slab with double locknuts."
        }

        val recommendations = buildList {
            add(config.seismicZone.swayBracingSpec)
            add("Grid Layout: $rows rows × $columns columns = $totalPoints hanging points at ~${spacingMm} mm max longitudinal centers (set 100 mm inboard from ends).")
            if (config.dropRodLengthMm > 600) {
                add("Rod Length ${config.dropRodLengthMm} mm > 600 mm: Add rigid angle-iron / strut compression stiffeners along threaded rods to prevent seismic buckling.")
            }
            if (eff.hoodType in listOf(
                    HoodType.WALL_CANOPY,
                    HoodType.BACKSHELF,
                    HoodType.EYEBROW,
                    HoodType.WATER_MIST_WASH_HOOD,
                    HoodType.ADVANCED_FILTRATION_HOOD,
                    HoodType.VENTLESS_RECIRCULATING
                )
            ) {
                add("Wall Canopy Assistance: Provide rear continuous SS Z-cleat bolted at ≤ 400 mm centers into block/concrete wall, BUT design top drop rods for 100% dead + seismic gravity load without relying solely on gypsum/partition drywall.")
            }
            if (eff.hoodType == HoodType.VENTLESS_RECIRCULATING) {
                add("Ventless Self-Contained Mass Allowance: Verify extra +45–85 kg internal blower, HEPA/carbon bank, and inbuilt UL 300 cylinder weight per manufacturer structural cut-sheet.")
            }
            add("Attach UL-listed high-temperature flexible collar or seismic expansion joint before rigid main exhaust riser penetrations.")
        }

        return SeismicHangingLoadResult(
            canopyShellWeightKg = shellWeightKg,
            internalsAndTreatmentWeightKg = internalsWeightKg,
            wetGreaseAndAllowanceKg = wetGreaseKg,
            totalSuspendedWeightKg = totalWeightKg,
            totalSuspendedForceKn = totalForceKn,
            hangingPointCount = totalPoints,
            hangerGridLabel = "$rows × $columns ($totalPoints pts)",
            maxPointSpacingMm = spacingMm,
            staticLoadPerPointKg = staticPerPointKg,
            staticLoadPerPointKn = staticPerPointKn,
            seismicCombinedLoadPerPointKn = combinedPointKn,
            horizontalSeismicShearTotalKn = horizShearTotalKn,
            rodSafetyFactor = rodSafetyFactor,
            rodCapacityAdequate = rodAdequate,
            recommendedAnchorSpec = anchorSpec,
            seismicRecommendations = recommendations
        )
    }

    fun calculateMultiKitchenSuite(
        config: MultiKitchenProjectConfig
    ): MultiKitchenBundleResult {
        val kitchens = config.kitchens.ifEmpty {
            MultiKitchenProjectConfig().kitchens
        }
        val activeKIdx = kitchens.indexOfFirst { it.id == config.activeKitchenId }.let { if (it < 0) 0 else it }
        val activeK = kitchens[activeKIdx]
        val activeHIdx = activeK.hoods.indexOfFirst { it.id == config.activeHoodId }.let { if (it < 0) 0 else it }

        val kitchenSummaries = kitchens.map { kitchen ->
            buildDedicatedKitchenSummary(kitchen, config)
        }
        val activeKitchenSummary = kitchenSummaries[activeKIdx]
        val sharedFahu = buildSharedBuildingFahu(kitchens, kitchenSummaries, config)

        return MultiKitchenBundleResult(
            totalKitchenCount = kitchens.size,
            activeKitchenIndex = activeKIdx,
            activeHoodIndex = activeHIdx,
            architecture = config.fahuArchitecture,
            activeKitchenSummary = activeKitchenSummary,
            allKitchenSummaries = kitchenSummaries,
            sharedBuildingFahu = sharedFahu
        )
    }

    private fun buildDedicatedKitchenSummary(
        kitchen: KitchenUnitSpec,
        projectConfig: MultiKitchenProjectConfig
    ): DedicatedKitchenPcuFahuSummary {
        val hoods = kitchen.hoods.ifEmpty { listOf(KitchenHoodSlot(input = HoodCalculationInput())) }
        val hoodBundles = hoods.map { slot ->
            slot to KitchenHoodCalculator.calculateAll(slot.input)
        }

        val hoodRows = hoodBundles.map { (slot, bundle) ->
            val eff = bundle.effectiveInput
            HoodSummaryRow(
                hoodId = slot.id,
                hoodTag = eff.hoodTag.ifBlank { "KH" },
                positionNumber = eff.hoodPositionNumber.ifBlank { "POS" },
                hoodType = eff.hoodType,
                dimensionsLabel = "${String.format("%.2f", eff.hoodLengthM)}m × ${String.format("%.2f", eff.hoodDepthM)}m",
                connectedKw = eff.effectiveConnectedKw,
                extractFlowM3h = bundle.primaryResult.flowM3PerHour,
                extractFlowCfm = bundle.primaryResult.flowCfm,
                supplyAirM3h = bundle.supplyAirResult.mechanicalSupplyM3h,
                hoodDeltaPPa = bundle.hoodPressureDropPa
            )
        }

        val totalKw = hoodRows.sumOf { it.connectedKw }
        val totalExtractM3h = hoodRows.sumOf { it.extractFlowM3h }
        val totalExtractCfm = totalExtractM3h / 1.6990108
        val totalExtractLs = totalExtractM3h / 3.6
        val totalSupplyM3h = hoodRows.sumOf { it.supplyAirM3h }.coerceAtLeast(totalExtractM3h * 0.80)
        val totalSupplyCfm = totalSupplyM3h / 1.6990108
        val totalSupplyLs = totalSupplyM3h / 3.6
        val maxHoodDeltaP = hoodRows.maxOfOrNull { it.hoodDeltaPPa } ?: 120

        // Size THIS kitchen's dedicated PCU from the exact sum of all hoods in THIS kitchen
        val refInput = hoods.first().input
        val dedicatedPcuInput = refInput.pcuInput.copy(
            numberOfHoodsConnected = hoods.size,
            autoTotalFlowFromHoods = false,
            manualTotalFlowM3h = totalExtractM3h,
            autoCalculateExternalStaticPressure = true
        )
        val avgPrimary = hoodBundles.first().second.primaryResult.copy(
            flowM3PerHour = totalExtractM3h / hoods.size.coerceAtLeast(1)
        )
        val dedicatedPcu = KitchenHoodCalculator.computeDedicatedPcuSizing(
            input = refInput.copy(pcuInput = dedicatedPcuInput),
            primary = avgPrimary,
            hoodPressureDropPa = maxHoodDeltaP
        )

        val (ambientSummerC, winterDesignC, enthalpyDeltaKjKg) = climateDesignTemperatures(refInput.selectedCountry)
        val offCoilTempC = 19.0
        val airMassFlowKgS = (totalSupplyM3h / 3600.0) * 1.18
        // Enthalpy-based cooling coil load (kW) with 35% latent dehumidification share in humid climates
        val rawCoolingKw = airMassFlowKgS * enthalpyDeltaKjKg
        val coolingLoadKw = if (projectConfig.fahuHeatRecoveryEnabled) {
            rawCoolingKw * 0.68
        } else {
            rawCoolingKw
        }.coerceAtLeast(totalSupplyM3h * 0.004)
        val coolingTons = coolingLoadKw / 3.51685

        val heatingDeltaK = (20.0 - winterDesignC).coerceAtLeast(0.0)
        val rawHeatingKw = airMassFlowKgS * 1.005 * heatingDeltaK
        val heatingLoadKw = if (projectConfig.fahuHeatRecoveryEnabled) rawHeatingKw * 0.45 else rawHeatingKw

        val fahuEspPa = projectConfig.fahuExternalStaticPa.coerceIn(200, 1200)
        val fahuTspPa = fahuEspPa + (if (projectConfig.fahuHeatRecoveryEnabled) 460 else 320) // Coils + G4/F7 + HRU
        val fahuAirPowerKw = ((totalSupplyM3h / 3600.0) * fahuTspPa) / 1000.0
        val fahuShaftKw = fahuAirPowerKw / 0.70
        val fahuMotorKw = (fahuShaftKw * 1.15).let { ceil(it * 2.0) / 2.0 }.coerceAtLeast(0.5)
        val fahuVfdKw = fahuMotorKw

        val fahuDims = "${dedicatedPcu.cabinetLengthMm + 1100} × ${dedicatedPcu.cabinetWidthMm + 200} × ${dedicatedPcu.cabinetHeightMm + 150} mm"
        val fahuNotes = listOf(
            "Dedicated to '${kitchen.kitchenName}' (${kitchen.floorLabel}, ${hoods.size} hood(s)): Total Extract ${String.format("%,.0f", totalExtractM3h)} m³/h → Dedicated FAHU Supply ${String.format("%,.0f", totalSupplyM3h)} m³/h.",
            "Climate Basis (${refInput.selectedCountry.countryName}): Summer Design ${ambientSummerC.toInt()}°C → Off-Coil ${offCoilTempC.toInt()}°C (${String.format("%.1f", coolingTons)} TR Cooling${if (projectConfig.fahuHeatRecoveryEnabled) " w/ Run-Around HRU" else ""}).",
            "G4 Pre-Filter + F7 (MERV 13) Bag Filter + Cooled/Tempered Coil + Motorised Isolation Damper + Fireman/FACP Cutout."
        )

        return DedicatedKitchenPcuFahuSummary(
            kitchenId = kitchen.id,
            kitchenName = kitchen.kitchenName,
            floorLabel = kitchen.floorLabel,
            hoodCount = hoods.size,
            hoodRows = hoodRows,
            totalConnectedKw = totalKw,
            totalExtractFlowM3h = totalExtractM3h,
            totalExtractFlowCfm = totalExtractCfm,
            totalExtractFlowLs = totalExtractLs,
            governingMaxHoodDeltaPa = maxHoodDeltaP,
            dedicatedPcuResult = dedicatedPcu,
            dedicatedFahuSupplyM3h = totalSupplyM3h,
            dedicatedFahuSupplyCfm = totalSupplyCfm,
            dedicatedFahuSupplyLs = totalSupplyLs,
            ambientDesignTempC = ambientSummerC,
            offCoilSupplyTempC = offCoilTempC,
            fahuCoolingLoadKw = coolingLoadKw,
            fahuCoolingTons = coolingTons,
            fahuHeatingLoadKw = heatingLoadKw,
            fahuMotorKw = fahuMotorKw,
            fahuVfdKw = fahuVfdKw,
            fahuFiltrationSpec = "G4 Washable Pre + F7 (MERV 13) Secondary + CHW/DX Cooling + Optional HRU",
            fahuDimensionsMm = fahuDims,
            fahuNotes = fahuNotes
        )
    }

    private fun buildSharedBuildingFahu(
        kitchens: List<KitchenUnitSpec>,
        summaries: List<DedicatedKitchenPcuFahuSummary>,
        projectConfig: MultiKitchenProjectConfig
    ): BuildingSharedFahuResult {
        val sumPeakM3h = summaries.sumOf { it.dedicatedFahuSupplyM3h }
        val sumPeakCfm = sumPeakM3h / 1.6990108
        val diversity = if (summaries.size <= 1) 1.0 else projectConfig.buildingDiversityFactor.coerceIn(0.60, 1.0)
        val divM3h = sumPeakM3h * diversity
        val divCfm = divM3h / 1.6990108

        val totalCoolingKw = summaries.sumOf { it.fahuCoolingLoadKw } * diversity
        val totalCoolingTons = totalCoolingKw / 3.51685
        val totalHeatingKw = summaries.sumOf { it.fahuHeatingLoadKw } * diversity

        val masterEsp = (projectConfig.fahuExternalStaticPa + 180).coerceIn(350, 1500)
        val masterTsp = masterEsp + (if (projectConfig.fahuHeatRecoveryEnabled) 480 else 340)
        val masterShaftKw = ((divM3h / 3600.0) * masterTsp) / (1000.0 * 0.72)
        val masterMotorKw = (masterShaftKw * 1.15).let { ceil(it * 2.0) / 2.0 }.coerceAtLeast(0.75)

        val modulationRows = summaries.zip(kitchens).map { (sum, kSpec) ->
            val flowM3s = (sum.dedicatedFahuSupplyM3h / 3600.0).coerceAtLeast(0.05)
            val area = flowM3s / 6.0
            val sideH = 400
            val sideW = (ceil((area / 0.4) * 1000.0 / 50.0) * 50).toInt().coerceAtLeast(250)
            val idleFlow = sum.dedicatedFahuSupplyM3h * 0.50

            FloorKitchenModulationRow(
                kitchenName = sum.kitchenName,
                floorLabel = sum.floorLabel,
                hoodCount = sum.hoodCount,
                peakSupplyM3h = sum.dedicatedFahuSupplyM3h,
                idleDcvSupplyM3h = idleFlow,
                branchDamperSizeMm = "${sideW} × ${sideH} mm VAV",
                dpSetpointPa = "-10 to -15 Pa vs Adj. Zone",
                controlSequence = "Floor ${sum.floorLabel} VAV Damper tracks Σ(Active Kitchen Hood Extract) × 0.85 via AFMS; closes to 0% when kitchen off."
            )
        }

        val strategySteps = listOf(
            "1. Per-Floor / Per-Kitchen Pressure-Independent VAV Dampers + AFMS: Install a motorized modulating VAV damper with Airflow Measuring Station at each kitchen branch takeoff from the shared FAHU riser.",
            "2. Real-Time Extract-to-Supply Tracking Loop: BMS sums active hood exhaust flows (m³/h) in Kitchen X and commands Kitchen X's branch VAV damper setpoint = 0.85 × Live Extract, keeping negative pressure at -10 to -15 Pa regardless of whether other floors are off.",
            "3. Trim & Respond Duct Static Pressure Reset (ASHRAE 90.1): Master FAHU VFD modulates speed (25–50/60 Hz) based on duct static pressure sensor at 2/3 riser distance so the most-open kitchen damper stays at 85–90% open.",
            "4. Schedule & Night Purge Isolation: When any kitchen is closed ('Off-Schedule'), its VAV branch damper closes to 0% tight shutoff, preventing wasted cooled FAHU air from flooding unoccupied kitchens.",
            "5. Fire Zone Isolation (NFPA 96 / IMC / SCDF): If fire suppression triggers in ONE kitchen while shared FAHU serves other intact kitchens, close the affected kitchen's motorized smoke/fire isolation damper and adjust VFD static pressure setpoint downward to protect remaining floors."
        )

        val bmsAndFirePoints = buildBmsAndFireIoSchedule(summaries.size)

        return BuildingSharedFahuResult(
            totalKitchenCount = summaries.size,
            totalHoodCount = summaries.sumOf { it.hoodCount },
            sumPeakSupplyM3h = sumPeakM3h,
            sumPeakSupplyCfm = sumPeakCfm,
            diversifiedDesignSupplyM3h = divM3h,
            diversifiedDesignSupplyCfm = divCfm,
            minimumNightTurndownM3h = divM3h * 0.25,
            masterFahuCoolingKw = totalCoolingKw,
            masterFahuCoolingTons = totalCoolingTons,
            masterFahuHeatingKw = totalHeatingKw,
            masterFahuMotorKw = masterMotorKw,
            masterFahuVfdKw = masterMotorKw,
            ductStaticPressureSetpointPa = 320,
            perKitchenModulationRows = modulationRows,
            controlStrategySteps = strategySteps,
            bmsAndFireIoSchedule = bmsAndFirePoints
        )
    }

    private fun buildBmsAndFireIoSchedule(kitchenCount: Int): List<BmsFireIoPoint> = listOf(
        BmsFireIoPoint(
            tag = "FI-01",
            pointName = "UL 300 / Wet-Chemical Hood Suppression Trip",
            category = BmsFireIoCategory.DI,
            isLifeSafetyHardwired = true,
            engineeringAction = "HARDWIRED: Immediate close of LPG/NG gas solenoid & electric shunt-trip breakers; Type I Extract Fan stays ON (100% override); Kitchen FAHU / MUA supply stops or closes branch damper.",
            codeReference = "NFPA 96 §8.2.3 & §10.4 / IMC §507 / UL 300"
        ),
        BmsFireIoPoint(
            tag = "FI-02",
            pointName = "Building FACP General Fire Alarm Signal",
            category = BmsFireIoCategory.DI,
            isLifeSafetyHardwired = true,
            engineeringAction = "HARDWIRED: Trips fuel valves; switches shared FAHU OFF unless stairwell pressurization mode; transfers Type I extract fan to F400 smoke purge per AHJ.",
            codeReference = "NFPA 96 / SCDF 2023 / GCC Civil Defence"
        ),
        BmsFireIoPoint(
            tag = "DI-03",
            pointName = "Kitchen Extract & Supply Airflow Proving DP Switches",
            category = BmsFireIoCategory.DI,
            isLifeSafetyHardwired = true,
            engineeringAction = "BS 6173 / NFPA 96 Fail-Safe Interlock: Gas solenoid valve & cooking equipment contactor CANNOT energize until both extract & supply airflow DP switches prove ≥ 75% flow for 15 s.",
            codeReference = "BS 6173 / NFPA 96 / UAE DCD"
        ),
        BmsFireIoPoint(
            tag = "DI-04",
            pointName = "Manual Fireman's Emergency Override / Reset Keyswitch",
            category = BmsFireIoCategory.DI,
            isLifeSafetyHardwired = true,
            engineeringAction = "Bypasses DCV & BMS schedules to force 100% Extract Fan speed and locks out gas reset until FACP + suppression microswitch clear.",
            codeReference = "ERP Art. GC 11 / AS 1668.1 / NFPA 96"
        ),
        BmsFireIoPoint(
            tag = "DI-05",
            pointName = "PCU ESP Fault, Door Interlock & Carbon/Filter Dirty DP Alarm",
            category = BmsFireIoCategory.DI,
            isLifeSafetyHardwired = false,
            engineeringAction = "Triggers BMS maintenance alert & optional extract VFD speed boost up to 100% to overcome dirty filter ΔP until service team cleans ESP/pre-filters.",
            codeReference = "BESA TR/19 / ASHRAE 154"
        ),
        BmsFireIoPoint(
            tag = "DO-01",
            pointName = "Kitchen Gas Solenoid Valve & Electric Shunt-Trip Interlock Relay",
            category = BmsFireIoCategory.DO,
            isLifeSafetyHardwired = true,
            engineeringAction = "Dry-contact NC/NO interlock opening fuel circuit whenever extract stops, supply loses >40%, or UL 300/FACP fires.",
            codeReference = "BS 6173 / SBC 501 / IMC"
        ),
        BmsFireIoPoint(
            tag = "DO-02",
            pointName = "PCU Extract Fan & Shared/Dedicated FAHU Start/Stop Command",
            category = BmsFireIoCategory.DO,
            isLifeSafetyHardwired = false,
            engineeringAction = "Sequential start: Extract Fan proves flow first -> FAHU starts 10 s later (prevents positive pressure fume spill into dining hall).",
            codeReference = "ASHRAE 154 / DW172"
        ),
        BmsFireIoPoint(
            tag = "DO-03",
            pointName = "Per-Kitchen FAHU Motorised Isolation / Fire-Smoke Damper Open-Close ($kitchenCount Zone(s))",
            category = BmsFireIoCategory.DO,
            isLifeSafetyHardwired = true,
            engineeringAction = "Opens only when respective kitchen schedule/hood switch is ON; fails CLOSED upon fire trip in that kitchen while shared FAHU serves remaining intact kitchens.",
            codeReference = "NFPA 96 / ASHRAE 90.1 / EN 16282-8"
        ),
        BmsFireIoPoint(
            tag = "AI-01",
            pointName = "Kitchen-to-Adjacent Dining/Corridor Differential Pressure Transmitter",
            category = BmsFireIoCategory.AI,
            isLifeSafetyHardwired = false,
            engineeringAction = "Measures -10 to -15 Pa kitchen room ΔP (4–20 mA); trims kitchen supply VAV damper ±10% so cooking odours never migrate to guest spaces.",
            codeReference = "ASHRAE 62.1 / DW172 / SS 553"
        ),
        BmsFireIoPoint(
            tag = "AI-02",
            pointName = "Shared FAHU Main Riser Duct Static Pressure & Branch AFMS Feedback",
            category = BmsFireIoCategory.AI,
            isLifeSafetyHardwired = false,
            engineeringAction = "2/3 riser static pressure sensor drives Trim & Respond reset loop (typically 250–350 Pa) for multi-floor shared FAHU energy savings.",
            codeReference = "ASHRAE 90.1 §6.5.3 / IMC"
        ),
        BmsFireIoPoint(
            tag = "AI-03",
            pointName = "Hood DCV Thermal & Optical Smoke/Steam Plume Sensor (IRIS)",
            category = BmsFireIoCategory.AI,
            isLifeSafetyHardwired = false,
            engineeringAction = "Continuous canopy plenum temp + optic plume sensor commanding 50–100% extract/supply demand per cooking load.",
            codeReference = "ASHRAE 90.1 / ASTM F2474"
        ),
        BmsFireIoPoint(
            tag = "AO-01",
            pointName = "Extract PCU VFD & FAHU Supply VFD Speed Reference (0–10V / 4–20mA)",
            category = BmsFireIoCategory.AO,
            isLifeSafetyHardwired = false,
            engineeringAction = "Modulates extract & supply fan Hz synchronously maintaining NFPA 96 ≥ 2.54 m/s minimum duct transport velocity at idle.",
            codeReference = "NFPA 96 §8.2.2 / ASHRAE 90.1"
        ),
        BmsFireIoPoint(
            tag = "AO-02",
            pointName = "Per-Kitchen FAHU Supply VAV Damper Actuator & CHW/HW Modulating Valve (0–10V)",
            category = BmsFireIoCategory.AO,
            isLifeSafetyHardwired = false,
            engineeringAction = "Modulates per-floor/per-kitchen VAV blade position to track live active hood extract flow (0.85–0.90 ratio) and holds 18–20 °C off-coil supply temp.",
            codeReference = "ASHRAE 154 / DW172"
        )
    )

    private fun climateDesignTemperatures(country: CountryJurisdiction): Triple<Double, Double, Double> {
        // Returns Triple(Summer Dry-Bulb °C, Winter Dry-Bulb °C, Peak Cooling Enthalpy Δh kJ/kg)
        return when (country) {
            CountryJurisdiction.GCC, CountryJurisdiction.PAKISTAN -> Triple(47.0, 12.0, 56.0)
            CountryJurisdiction.SINGAPORE, CountryJurisdiction.MALAYSIA, CountryJurisdiction.INDONESIA,
            CountryJurisdiction.THAILAND, CountryJurisdiction.PHILIPPINES, CountryJurisdiction.VIETNAM -> Triple(34.5, 23.0, 62.0)
            CountryJurisdiction.INDIA, CountryJurisdiction.HONG_KONG, CountryJurisdiction.TAIWAN -> Triple(39.0, 14.0, 55.0)
            CountryJurisdiction.UNITED_KINGDOM, CountryJurisdiction.NETHERLANDS -> Triple(28.0, -3.0, 24.0)
            CountryJurisdiction.NORDICS, CountryJurisdiction.RUSSIA, CountryJurisdiction.CANADA -> Triple(27.0, -18.0, 22.0)
            CountryJurisdiction.GERMANY, CountryJurisdiction.SWITZERLAND, CountryJurisdiction.EUROPEAN_UNION -> Triple(32.0, -8.0, 28.0)
            CountryJurisdiction.FRANCE, CountryJurisdiction.ITALY, CountryJurisdiction.SPAIN, CountryJurisdiction.TURKEY -> Triple(36.0, -2.0, 34.0)
            CountryJurisdiction.AUSTRALIA, CountryJurisdiction.SOUTH_AFRICA, CountryJurisdiction.BRAZIL, CountryJurisdiction.MEXICO -> Triple(35.0, 6.0, 38.0)
            CountryJurisdiction.NEW_ZEALAND -> Triple(26.0, 2.0, 20.0)
            CountryJurisdiction.CHINA, CountryJurisdiction.JAPAN, CountryJurisdiction.SOUTH_KOREA -> Triple(35.0, -5.0, 44.0)
            CountryJurisdiction.EGYPT_LEVANT, CountryJurisdiction.ISRAEL -> Triple(40.0, 8.0, 42.0)
            else -> Triple(35.0, -4.0, 38.0)
        }
    }
}
