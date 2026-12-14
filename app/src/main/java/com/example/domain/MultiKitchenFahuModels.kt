package com.example.domain

import java.util.UUID

enum class FahuSupplyArchitecture(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    DEDICATED_PER_KITCHEN(
        label = "Dedicated FAHU & Dedicated PCU per Kitchen",
        shortLabel = "Dedicated Kitchen FAHU",
        description = "Each kitchen has its own dedicated PCU and dedicated Fresh Air Handling Unit sized exclusively from the sum of all hoods in that kitchen."
    ),
    BUILDING_SHARED_FAHU(
        label = "Single Building-Wide FAHU Serving All Kitchens",
        shortLabel = "Building Shared FAHU",
        description = "One central FAHU serves multiple kitchens across building floors using VFD static-pressure reset, pressure-independent VAV branch dampers, and hood/DCV demand interlocks."
    )
}

data class KitchenHoodSlot(
    val id: String = UUID.randomUUID().toString(),
    val input: HoodCalculationInput
)

data class KitchenUnitSpec(
    val id: String = UUID.randomUUID().toString(),
    val kitchenName: String,
    val floorLabel: String = "GF",
    val operatingScheduleSharePct: Int = 100,
    val hoods: List<KitchenHoodSlot>
)

data class MultiKitchenProjectConfig(
    val kitchens: List<KitchenUnitSpec> = listOf(
        KitchenUnitSpec(
            id = "kitchen-1",
            kitchenName = "Main Hot Kitchen",
            floorLabel = "GF",
            operatingScheduleSharePct = 100,
            hoods = listOf(
                KitchenHoodSlot(
                    id = "hood-1-1",
                    input = HoodCalculationInput()
                )
            )
        )
    ),
    val activeKitchenId: String = "kitchen-1",
    val activeHoodId: String = "hood-1-1",
    val fahuArchitecture: FahuSupplyArchitecture = FahuSupplyArchitecture.DEDICATED_PER_KITCHEN,
    val fahuExternalStaticPa: Int = 450,
    val buildingDiversityFactor: Double = 0.85,
    val fahuHeatRecoveryEnabled: Boolean = true
)

data class HoodSummaryRow(
    val hoodId: String,
    val hoodTag: String,
    val positionNumber: String,
    val hoodType: HoodType,
    val dimensionsLabel: String,
    val connectedKw: Double,
    val extractFlowM3h: Double,
    val extractFlowCfm: Double,
    val supplyAirM3h: Double,
    val hoodDeltaPPa: Int
)

data class DedicatedKitchenPcuFahuSummary(
    val kitchenId: String,
    val kitchenName: String,
    val floorLabel: String,
    val hoodCount: Int,
    val hoodRows: List<HoodSummaryRow>,
    val totalConnectedKw: Double,
    val totalExtractFlowM3h: Double,
    val totalExtractFlowCfm: Double,
    val totalExtractFlowLs: Double,
    val governingMaxHoodDeltaPa: Int,
    val dedicatedPcuResult: PcuSizingResult,
    val dedicatedFahuSupplyM3h: Double,
    val dedicatedFahuSupplyCfm: Double,
    val dedicatedFahuSupplyLs: Double,
    val ambientDesignTempC: Double,
    val offCoilSupplyTempC: Double,
    val fahuCoolingLoadKw: Double,
    val fahuCoolingTons: Double,
    val fahuHeatingLoadKw: Double,
    val fahuMotorKw: Double,
    val fahuVfdKw: Double,
    val fahuFiltrationSpec: String,
    val fahuDimensionsMm: String,
    val fahuNotes: List<String>
)

data class FloorKitchenModulationRow(
    val kitchenName: String,
    val floorLabel: String,
    val hoodCount: Int,
    val peakSupplyM3h: Double,
    val idleDcvSupplyM3h: Double,
    val branchDamperSizeMm: String,
    val dpSetpointPa: String,
    val controlSequence: String
)

enum class BmsFireIoCategory(val code: String, val label: String) {
    DI("DI", "Digital Input (Status / Trip)"),
    DO("DO", "Digital Output (Command / Interlock)"),
    AI("AI", "Analog Input (Sensor / Transmitter)"),
    AO("AO", "Analog Output (0–10V / 4–20mA)")
}

data class BmsFireIoPoint(
    val tag: String,
    val pointName: String,
    val category: BmsFireIoCategory,
    val isLifeSafetyHardwired: Boolean,
    val engineeringAction: String,
    val codeReference: String
)

data class BuildingSharedFahuResult(
    val totalKitchenCount: Int,
    val totalHoodCount: Int,
    val sumPeakSupplyM3h: Double,
    val sumPeakSupplyCfm: Double,
    val diversifiedDesignSupplyM3h: Double,
    val diversifiedDesignSupplyCfm: Double,
    val minimumNightTurndownM3h: Double,
    val masterFahuCoolingKw: Double,
    val masterFahuCoolingTons: Double,
    val masterFahuHeatingKw: Double,
    val masterFahuMotorKw: Double,
    val masterFahuVfdKw: Double,
    val ductStaticPressureSetpointPa: Int,
    val perKitchenModulationRows: List<FloorKitchenModulationRow>,
    val controlStrategySteps: List<String>,
    val bmsAndFireIoSchedule: List<BmsFireIoPoint>
)

data class MultiKitchenBundleResult(
    val totalKitchenCount: Int,
    val activeKitchenIndex: Int,
    val activeHoodIndex: Int,
    val architecture: FahuSupplyArchitecture,
    val activeKitchenSummary: DedicatedKitchenPcuFahuSummary,
    val allKitchenSummaries: List<DedicatedKitchenPcuFahuSummary>,
    val sharedBuildingFahu: BuildingSharedFahuResult
)
