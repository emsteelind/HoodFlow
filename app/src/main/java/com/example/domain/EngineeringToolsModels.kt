package com.example.domain

enum class Ul1046GreaseFilterType(
    val label: String,
    val shortLabel: String,
    val isUl1046Listed: Boolean,
    val permittedForTypeIGrease: Boolean,
    val baseCleanDeltaPa: Double,
    val dirtyAdderPa: Double,
    val targetFaceVelocityMs: Double,
    val greaseCaptureEfficiencyPct: Int,
    val complianceSummary: String
) {
    UL1046_STAINLESS_BAFFLE(
        label = "UL 1046 Stainless Steel Baffle Filter (SS 304/316)",
        shortLabel = "UL 1046 SS Baffle",
        isUl1046Listed = true,
        permittedForTypeIGrease = true,
        baseCleanDeltaPa = 95.0,
        dirtyAdderPa = 75.0,
        targetFaceVelocityMs = 1.65,
        greaseCaptureEfficiencyPct = 82,
        complianceSummary = "UL 1046 & EN 16282-6 compliant flame-barrier baffle arrestor; drains separated grease safely into perimeter trough."
    ),
    UL1046_HIGH_EFFICIENCY_CYCLONE(
        label = "UL 1046 High-Efficiency Multi-Cyclone / Cartridge",
        shortLabel = "UL 1046 Cyclone",
        isUl1046Listed = true,
        permittedForTypeIGrease = true,
        baseCleanDeltaPa = 165.0,
        dirtyAdderPa = 95.0,
        targetFaceVelocityMs = 1.45,
        greaseCaptureEfficiencyPct = 95,
        complianceSummary = "UL 1046 & DIN 18869-5 high-separation cartridge/cyclone filter; extends PCU/ESP cleaning intervals on heavy & solid-fuel lines."
    ),
    STANDARD_WIRE_MESH(
        label = "Wire / Knitted Mesh Filter (NOT UL 1046 Type I)",
        shortLabel = "Mesh (Type II Only)",
        isUl1046Listed = false,
        permittedForTypeIGrease = false,
        baseCleanDeltaPa = 55.0,
        dirtyAdderPa = 140.0,
        targetFaceVelocityMs = 1.35,
        greaseCaptureEfficiencyPct = 42,
        complianceSummary = "PROHIBITED for Type I grease hoods per UL 1046, NFPA 96 §6.2.1 & IMC §507.11: trapped oil ignites & burns through mesh. Use ONLY for Type II non-grease steam/lint."
    ),
    SLOPED_CONDENSATE_GUTTER(
        label = "Baffle-Free Sloped Condensate Gutter (Type II)",
        shortLabel = "Type II Condensate",
        isUl1046Listed = false,
        permittedForTypeIGrease = false,
        baseCleanDeltaPa = 35.0,
        dirtyAdderPa = 15.0,
        targetFaceVelocityMs = 1.80,
        greaseCaptureEfficiencyPct = 0,
        complianceSummary = "Compliant exclusively for Type II warewasher / steamer condensate hoods with ≥ 25 mm perimeter gutter & floor drain."
    )
}

data class GreaseFilterConfig(
    val filterType: Ul1046GreaseFilterType = Ul1046GreaseFilterType.UL1046_STAINLESS_BAFFLE,
    val moduleWidthMm: Int = 500,
    val moduleHeightMm: Int = 500,
    val dirtyLoadingPercent: Int = 35,
    val manualModuleCountOverride: Int? = null
)

data class GreaseFilterAnalysisResult(
    val filterType: Ul1046GreaseFilterType,
    val ul1046Compliant: Boolean,
    val recommendedModuleCount: Int,
    val activeModuleCount: Int,
    val moduleDimensionsLabel: String,
    val netFreeFaceAreaM2: Double,
    val faceVelocityMs: Double,
    val cleanPressureDropPa: Int,
    val operatingPressureDropPa: Int,
    val dirtyDesignPressureDropPa: Int,
    val greaseEfficiencyPct: Int,
    val complianceStatusLabel: String,
    val complianceDetails: List<String>
)

enum class DuctVelocityPreset(
    val label: String,
    val shortLabel: String,
    val velocityMs: Double,
    val codeBasis: String
) {
    QUIET_5_0("5.0 m/s — Quiet / Open Kitchen", "5.0 m/s", 5.0, "VDI 2052 Low-Noise / Open Dining Edge"),
    DW172_6_5("6.5 m/s — BESA DW/172 Optimal", "6.5 m/s", 6.5, "BESA DW/172:2018 Canopy & Branch Duct"),
    ASHRAE_7_6("7.6 m/s — ASHRAE 154 / IMC", "7.6 m/s", 7.62, "ASHRAE Std 154 / IMC 1500 fpm Grease Transport"),
    HEAVY_8_5("8.5 m/s — Heavy Grease / Main", "8.5 m/s", 8.5, "Heavy Duty Main Header / High-Grease Transport"),
    RISER_10_0("10.0 m/s — Shaft Riser / Solid Fuel", "10.0 m/s", 10.0, "High-Velocity Riser / Solid-Fuel Self-Scouring")
}

enum class DuctSizingDriver(val label: String) {
    BY_VELOCITY("Velocity Drives Duct Size"),
    BY_DIMENSIONS("Duct Dimensions Drive Velocity")
}

data class DuctSizerConfig(
    val useActiveHoodFlow: Boolean = true,
    val customAirflowM3h: Double = 4500.0,
    val targetVelocityMs: Double = 7.6,
    val preferredShape: DuctShape = DuctShape.RECTANGULAR,
    val maxRectHeightMm: Int = 450,
    val straightDuctRunM: Double = 28.0,
    val equivalentFittingsCount: Int = 4,
    val sizingDriver: DuctSizingDriver = DuctSizingDriver.BY_VELOCITY,
    val manualRectWidthMm: Int = 600,
    val manualRectHeightMm: Int = 400,
    val manualCircularDiaMm: Int = 500
)

data class DuctSizerCalculationResult(
    val designFlowM3h: Double,
    val designFlowCfm: Double,
    val designFlowLs: Double = designFlowM3h / 3.6,
    val targetVelocityMs: Double,
    val optimumCodeVelocityMs: Double = 7.6,
    val codeVelocityRangeLabel: String = "DW/172 6.0–8.5 m/s • ASHRAE 154 7.6 m/s • NFPA 96 ≥ 2.54 m/s",
    val recommendedCircularDiameterMm: Int,
    val circularVelocityMs: Double,
    val recommendedRectWidthMm: Int,
    val recommendedRectHeightMm: Int,
    val rectVelocityMs: Double,
    val equivalentDiameterMm: Int,
    val aspectRatio: Double,
    val aspectRatioCompliant: Boolean,
    val frictionLossPaPerM: Double,
    val estimatedTotalRunLossPa: Int,
    val recommendedSheetGauge: String,
    val velocityStatus: DuctVelocityStatus,
    val velocityComplianceNote: String = "",
    val notes: List<String>,
    val sizingDriver: DuctSizingDriver = DuctSizingDriver.BY_VELOCITY,
    val codeMinVelocityMs: Double = 5.5,
    val codeMaxVelocityMs: Double = 10.5,
    val isGreaseService: Boolean = true,
    val velocityClampedToCodeMin: Boolean = false
)

data class SpigotCalculatorConfig(
    val useActiveHoodFlow: Boolean = true,
    val customAirflowM3h: Double = 4500.0,
    val manualSpigotCount: Int = 0, // 0 = Auto based on hood length
    val targetSpigotVelocityMs: Double = 7.0
)

data class SpigotCalculatorResult(
    val designFlowM3h: Double,
    val designFlowCfm: Double = 0.0,
    val designFlowLs: Double = 0.0,
    val spigotCount: Int,
    val flowPerSpigotM3h: Double,
    val circularDiameterMm: Int,
    val circularVelocityMs: Double,
    val rectWidthMm: Int,
    val rectHeightMm: Int,
    val rectVelocityMs: Double,
    val collarPressureDropPa: Int,
    val optimumSpigotVelocityMs: Double = 7.0,
    val codeMinSpigotVelocityMs: Double = 5.5,
    val codeMaxSpigotVelocityMs: Double = 9.0,
    val optimumCodeBasisLabel: String = "",
    val velocityWithinCodeEnvelope: Boolean = true,
    val velocityStatusNote: String = "",
    val collarSpecNote: String
)

enum class DuctMaterialType(
    val label: String,
    val shortLabel: String,
    val roughnessMm: Double
) {
    BLACK_CARBON_STEEL("Black Carbon Steel ≥ 1.6 mm (Welded Type I)", "Carbon Steel", 0.15),
    STAINLESS_STEEL_304("Stainless Steel 304/316 ≥ 1.2 mm (Welded)", "SS 304/316", 0.045),
    GALVANIZED_STEEL("Galvanized Sheet Steel (Type II / MUA)", "Galvanized", 0.09)
}

enum class DuctTerminationType(
    val label: String,
    val shortLabel: String,
    val kFactor: Double
) {
    UPBLAST_FAN_DISCHARGE("UL 762 Up-Blast Centrifugal Discharge Stack", "Up-Blast Fan", 0.55),
    WEATHER_LOUVER_COWL("Weatherproof Exhaust Louver / Birdscreen (50% Free)", "Weather Louver", 1.15),
    JET_CAP_CONICAL("High-Velocity Jet Discharge Cowl", "Jet Cowl", 0.45),
    ROOF_GOOSE_NECK("180° Roof Gooseneck / Mushroom Hood", "Gooseneck", 0.95)
}

data class PressureDropConfig(
    val useActiveHoodAndDuct: Boolean = true,
    val customFlowM3h: Double = 4500.0,
    val ductMaterial: DuctMaterialType = DuctMaterialType.STAINLESS_STEEL_304,
    val exhaustGasTempC: Int = 45,
    val straightDuctLengthM: Double = 28.0,
    val elbows90Count: Int = 3,
    val elbows45Count: Int = 2,
    val teesOrBranchesCount: Int = 1,
    val transitionsCount: Int = 2,
    val volumeDampersCount: Int = 1,
    val terminationType: DuctTerminationType = DuctTerminationType.UPBLAST_FAN_DISCHARGE,
    val includeHoodAndFilterDp: Boolean = true,
    val includePcuStagesDp: Boolean = true,
    val safetyMarginPct: Int = 10
)

data class PressureDropComponentLine(
    val componentName: String,
    val detailSpec: String,
    val pressureDropPa: Int,
    val sharePct: Int
)

data class PressureDropResult(
    val airflowM3h: Double,
    val airflowCfm: Double,
    val airflowLs: Double,
    val ductSpecLabel: String,
    val hydraulicDiameterMm: Int,
    val ductVelocityMs: Double,
    val airDensityKgM3: Double,
    val dynamicVelocityPressurePa: Double,
    val frictionLossPaPerM: Double,
    val straightDuctLossPa: Int,
    val fittingsAndSpigotLossPa: Int,
    val externalDuctSafetyBufferPa: Int,
    val totalExternalDuctAndFittingsPa: Int,
    val hoodAndFilterDropPa: Int,
    val pcuInternalDropPa: Int,
    val calculatedFanEspPa: Int,
    val calculatedFanTspPa: Int,
    val calculatedFanEspInWg: Double,
    val calculatedFanTspInWg: Double,
    val estimatedFanShaftPowerKw: Double,
    val breakdownLines: List<PressureDropComponentLine>,
    val complianceNotes: List<String>
)

enum class SeismicZoneCategory(
    val label: String,
    val shortLabel: String,
    val horizontalAccelFactor: Double,
    val verticalUpliftFactor: Double,
    val swayBracingSpec: String
) {
    LOW_SDC_AB(
        label = "Low Seismic (SDC A / B — Europe / UK / GCC Low)",
        shortLabel = "SDC A–B Low",
        horizontalAccelFactor = 0.25,
        verticalUpliftFactor = 0.12,
        swayBracingSpec = "Rigid threaded drop rods ≥ M10; add 45° sway bracing only if rod drop length > 1,200 mm above hood top deck."
    ),
    MODERATE_SDC_CD(
        label = "Moderate Seismic (SDC C / D — IBC / UAE-Red Sea / India III)",
        shortLabel = "SDC C–D Mod",
        horizontalAccelFactor = 0.55,
        verticalUpliftFactor = 0.22,
        swayBracingSpec = "Mandatory 45° galvanized/SS sway braces (transverse + longitudinal) at ≤ 3.0 m centers + rod stiffener clips if drop > 450 mm."
    ),
    HIGH_SDC_EF(
        label = "High Seismic (SDC E / F — US West / Japan / NZ / Chile / Turkey)",
        shortLabel = "SDC E–F High",
        horizontalAccelFactor = 0.95,
        verticalUpliftFactor = 0.35,
        swayBracingSpec = "Full 4-way 45° seismic cable/strut sway bracing at each corner & intermediate hanger, M12+ undercut slab anchors, and UL-listed high-temp flexible duct connectors."
    )
}

enum class DropRodSize(
    val label: String,
    val diameterMm: Int,
    val tensileAllowableKn: Double
) {
    M10("M10 SS 304 Rod", 10, 11.4),
    M12("M12 SS 304 Rod", 12, 16.5),
    M16("M16 SS 304 Rod", 16, 30.8)
}

data class HangingLoadConfig(
    val seismicZone: SeismicZoneCategory = SeismicZoneCategory.MODERATE_SDC_CD,
    val stainlessGaugeMm: Double = 1.5,
    val dropRodLengthMm: Int = 900,
    val dropRodSize: DropRodSize = DropRodSize.M12,
    val manualHangingPointCount: Int = 0 // 0 = auto grid along hood length (max 1500 mm spacing)
)

data class SeismicHangingLoadResult(
    val canopyShellWeightKg: Double,
    val internalsAndTreatmentWeightKg: Double,
    val wetGreaseAndAllowanceKg: Double,
    val totalSuspendedWeightKg: Double,
    val totalSuspendedForceKn: Double,
    val hangingPointCount: Int,
    val hangerGridLabel: String,
    val maxPointSpacingMm: Int,
    val staticLoadPerPointKg: Double,
    val staticLoadPerPointKn: Double,
    val seismicCombinedLoadPerPointKn: Double,
    val horizontalSeismicShearTotalKn: Double,
    val rodSafetyFactor: Double,
    val rodCapacityAdequate: Boolean,
    val recommendedAnchorSpec: String,
    val seismicRecommendations: List<String>
)
