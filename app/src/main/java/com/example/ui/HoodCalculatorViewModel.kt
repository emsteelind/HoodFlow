package com.example.ui

import androidx.lifecycle.ViewModel
import com.example.domain.CalculationStandard
import com.example.domain.CarbonFilterType
import com.example.domain.CookingDuty
import com.example.domain.CountryJurisdiction
import com.example.domain.DcvTechnology
import com.example.domain.DimensionUnitSystem
import com.example.domain.DropRodSize
import com.example.domain.DuctShape
import com.example.domain.DuctSizerConfig
import com.example.domain.EngineeringToolsCalculator
import com.example.domain.FacilitySector
import com.example.domain.FahuSupplyArchitecture
import com.example.domain.FuelType
import com.example.domain.FullCalculationBundle
import com.example.domain.GreaseFilterConfig
import com.example.domain.HangingLoadConfig
import com.example.domain.HoodCalculationInput
import com.example.domain.HoodTreatmentOption
import com.example.domain.HoodType
import com.example.domain.KitchenAppliance
import com.example.domain.KitchenHoodCalculator
import com.example.domain.KitchenHoodSlot
import com.example.domain.KitchenLayoutType
import com.example.domain.KitchenUnitSpec
import com.example.domain.MultiKitchenProjectConfig
import com.example.domain.PcuFanType
import com.example.domain.PreFilterType
import com.example.domain.ReportDetailLevel
import com.example.domain.ReportSectionSelection
import com.example.domain.SeismicZoneCategory
import com.example.domain.SpigotCalculatorConfig
import com.example.domain.SupplyAirDeliveryMethod
import com.example.domain.Ul1046GreaseFilterType
import com.example.domain.dw172EquipmentCatalogue
import com.example.ui.theme.AppThemeSkin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppTab(val label: String, val shortLabel: String) {
    PROJECT("Project Hub", "Project"),
    STUDIO("Hood Studio", "Studio"),
    CODEX("Design Codex", "Codex"),
    SCOPE_DCV("PCU & FAHU", "PCU/BMS"),
    ABOUT("About", "About")
}

private fun initialFullBundle(): FullCalculationBundle {
    val defaultInput = HoodCalculationInput()
    val defaultMulti = MultiKitchenProjectConfig()
    return EngineeringToolsCalculator.enrichBundle(
        baseBundle = KitchenHoodCalculator.calculateAll(defaultInput),
        multiKitchenConfig = defaultMulti
    )
}

data class HoodCalculatorUiState(
    val selectedTab: AppTab = AppTab.PROJECT,
    val themeSkin: AppThemeSkin = AppThemeSkin.ROYAL_NAVY_GOLD,
    val showComparisonInStudio: Boolean = false,
    val studioFocusComparison: Boolean = false,
    val reportSectionSelection: ReportSectionSelection = ReportSectionSelection(),
    val input: HoodCalculationInput = HoodCalculationInput(),
    val multiKitchenConfig: MultiKitchenProjectConfig = MultiKitchenProjectConfig(),
    val greaseFilterConfig: GreaseFilterConfig = GreaseFilterConfig(),
    val ductSizerConfig: DuctSizerConfig = DuctSizerConfig(),
    val spigotCalcConfig: SpigotCalculatorConfig = SpigotCalculatorConfig(),
    val hangingLoadConfig: HangingLoadConfig = HangingLoadConfig(),
    val reportDetailLevel: ReportDetailLevel = ReportDetailLevel.DETAILED,
    val gpsDetectionLabel: String = "Manual / Default Jurisdiction",
    val isCountryGpsAutoSelected: Boolean = false,
    val bundle: FullCalculationBundle = initialFullBundle(),
    val isExportingPdf: Boolean = false,
    val isExportingExcel: Boolean = false,
    val statusMessage: String? = null
)

class HoodCalculatorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(HoodCalculatorUiState())
    val uiState: StateFlow<HoodCalculatorUiState> = _uiState.asStateFlow()

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectThemeSkin(skin: AppThemeSkin) {
        _uiState.update { it.copy(themeSkin = skin) }
    }

    fun setShowComparisonInStudio(show: Boolean) {
        _uiState.update {
            it.copy(
                showComparisonInStudio = show,
                studioFocusComparison = if (!show) false else it.studioFocusComparison
            )
        }
    }

    fun setStudioFocusComparison(focusComparison: Boolean) {
        _uiState.update {
            it.copy(
                showComparisonInStudio = if (focusComparison) true else it.showComparisonInStudio,
                studioFocusComparison = focusComparison
            )
        }
    }

    fun updateReportSectionSelection(transform: (ReportSectionSelection) -> ReportSectionSelection) {
        _uiState.update { it.copy(reportSectionSelection = transform(it.reportSectionSelection)) }
    }

    fun applyDetectedCountryFromGps(
        jurisdiction: CountryJurisdiction,
        sourceLabel: String,
        detectedFromGps: Boolean
    ) {
        _uiState.update { current ->
            val updatedInput = current.input.copy(
                selectedCountry = jurisdiction,
                selectedStandard = jurisdiction.mappedStandard
            )
            val syncedMulti = syncProjectGlobalsAcrossKitchens(
                current.multiKitchenConfig,
                updatedInput,
                replaceActiveHood = true
            )
            val baseBundle = KitchenHoodCalculator.calculateAll(updatedInput)
            val enriched = EngineeringToolsCalculator.enrichBundle(
                baseBundle = baseBundle,
                greaseFilterConfig = current.greaseFilterConfig,
                ductSizerConfig = current.ductSizerConfig,
                spigotCalcConfig = current.spigotCalcConfig,
                hangingLoadConfig = current.hangingLoadConfig,
                multiKitchenConfig = syncedMulti
            )
            current.copy(
                input = updatedInput,
                multiKitchenConfig = syncedMulti,
                gpsDetectionLabel = sourceLabel,
                isCountryGpsAutoSelected = detectedFromGps,
                bundle = enriched
            )
        }
    }

    fun selectCountry(jurisdiction: CountryJurisdiction) {
        _uiState.update { current ->
            val updatedInput = current.input.copy(
                selectedCountry = jurisdiction,
                selectedStandard = jurisdiction.mappedStandard
            )
            val syncedMulti = syncProjectGlobalsAcrossKitchens(
                current.multiKitchenConfig,
                updatedInput,
                replaceActiveHood = true
            )
            val enriched = EngineeringToolsCalculator.enrichBundle(
                baseBundle = KitchenHoodCalculator.calculateAll(updatedInput),
                greaseFilterConfig = current.greaseFilterConfig,
                ductSizerConfig = current.ductSizerConfig,
                spigotCalcConfig = current.spigotCalcConfig,
                hangingLoadConfig = current.hangingLoadConfig,
                multiKitchenConfig = syncedMulti
            )
            current.copy(
                input = updatedInput,
                multiKitchenConfig = syncedMulti,
                gpsDetectionLabel = "Manual Selection (${jurisdiction.shortCode})",
                isCountryGpsAutoSelected = false,
                bundle = enriched
            )
        }
    }

    fun selectStandard(standard: CalculationStandard) {
        updateInput { it.copy(selectedStandard = standard) }
    }

    fun selectHoodType(hoodType: HoodType) {
        val snapshot = _uiState.value.input
        if (hoodType == HoodType.CONDENSATE_HOOD && KitchenHoodCalculator.hasCookingEquipment(snapshot)) {
            setStatusMessage("Condensate Hood cannot be selected while cooking equipment is added. Remove cooking equipment first.")
            return
        }
        updateInput { current ->
            when (hoodType) {
                HoodType.CONDENSATE_HOOD -> {
                    val dishwashersOnly = current.appliances.filter { it.isDishwasherEquipment }
                    val nextAppliances = if (current.useApplianceSchedule && dishwashersOnly.isEmpty()) {
                        listOf(dw172EquipmentCatalogue().first { it.isDishwasherEquipment })
                    } else {
                        dishwashersOnly
                    }
                    val adjustedClearance = if (current.hoodType == HoodType.VENTILATED_CEILING && current.clearanceHeightM > 1.45) {
                        1.15
                    } else {
                        current.clearanceHeightM
                    }
                    current.copy(
                        hoodType = HoodType.CONDENSATE_HOOD,
                        appliances = nextAppliances,
                        duty = CookingDuty.LIGHT,
                        fuelType = FuelType.ELECTRIC,
                        treatmentOption = HoodTreatmentOption.NO_OPTION,
                        clearanceHeightM = adjustedClearance
                    )
                }
                HoodType.TYPE_II_HEAT_EXHAUST -> {
                    val adjustedClearance = if (current.hoodType == HoodType.VENTILATED_CEILING && current.clearanceHeightM > 1.45) {
                        1.15
                    } else {
                        current.clearanceHeightM
                    }
                    current.copy(
                        hoodType = HoodType.TYPE_II_HEAT_EXHAUST,
                        treatmentOption = HoodTreatmentOption.NO_OPTION,
                        clearanceHeightM = adjustedClearance
                    )
                }
                HoodType.WATER_MIST_WASH_HOOD -> {
                    val adjustedClearance = if (current.hoodType == HoodType.VENTILATED_CEILING && current.clearanceHeightM > 1.45) {
                        1.15
                    } else {
                        current.clearanceHeightM
                    }
                    val solidFuel = KitchenHoodCalculator.isSolidFuelActive(current)
                    val nextTreatment = when {
                        solidFuel -> HoodTreatmentOption.WATER_MIST
                        current.treatmentOption == HoodTreatmentOption.NO_OPTION ||
                            current.treatmentOption == HoodTreatmentOption.UVC -> HoodTreatmentOption.WATER_WASH_MISTY
                        else -> current.treatmentOption
                    }
                    current.copy(
                        hoodType = HoodType.WATER_MIST_WASH_HOOD,
                        treatmentOption = nextTreatment,
                        clearanceHeightM = adjustedClearance
                    )
                }
                HoodType.ADVANCED_FILTRATION_HOOD -> {
                    val adjustedClearance = if (current.hoodType == HoodType.VENTILATED_CEILING && current.clearanceHeightM > 1.45) {
                        1.15
                    } else {
                        current.clearanceHeightM
                    }
                    val solidFuel = KitchenHoodCalculator.isSolidFuelActive(current)
                    val nextTreatment = when {
                        solidFuel -> HoodTreatmentOption.WATER_MIST
                        current.treatmentOption == HoodTreatmentOption.NO_OPTION -> HoodTreatmentOption.UVC
                        else -> current.treatmentOption
                    }
                    current.copy(
                        hoodType = HoodType.ADVANCED_FILTRATION_HOOD,
                        treatmentOption = nextTreatment,
                        clearanceHeightM = adjustedClearance
                    )
                }
                HoodType.VENTLESS_RECIRCULATING -> {
                    val adjustedClearance = if (current.hoodType == HoodType.VENTILATED_CEILING && current.clearanceHeightM > 1.45) {
                        1.15
                    } else {
                        current.clearanceHeightM
                    }
                    val nextTreatment = if (current.treatmentOption == HoodTreatmentOption.UVC) {
                        HoodTreatmentOption.UVC
                    } else {
                        HoodTreatmentOption.NO_OPTION
                    }
                    current.copy(
                        hoodType = HoodType.VENTLESS_RECIRCULATING,
                        treatmentOption = nextTreatment,
                        clearanceHeightM = adjustedClearance
                    )
                }
                HoodType.VENTILATED_CEILING -> {
                    val ceilingH = current.ventilatedCeilingHeightM.coerceIn(2.10, 4.00)
                    val derivedClearance = (ceilingH - 0.90).coerceIn(1.10, 3.10)
                    current.copy(
                        hoodType = HoodType.VENTILATED_CEILING,
                        ventilatedCeilingHeightM = ceilingH,
                        clearanceHeightM = derivedClearance
                    )
                }
                else -> {
                    val adjustedClearance = if (current.hoodType == HoodType.VENTILATED_CEILING && current.clearanceHeightM > 1.45) {
                        1.15
                    } else {
                        current.clearanceHeightM
                    }
                    current.copy(hoodType = hoodType, clearanceHeightM = adjustedClearance)
                }
            }
        }
        if (hoodType == HoodType.VENTLESS_RECIRCULATING) {
            val activeState = _uiState.value.input
            val hasGas = activeState.fuelType == FuelType.GAS ||
                activeState.appliances.any { it.fuelType == FuelType.GAS }
            if (hasGas) {
                setStatusMessage("GAS WARNING: Ventless (Recirculating) Hood is Electric-only (CO/NO₂ hazard); inbuilt UL 300 suppression mandatory.")
            } else {
                setStatusMessage("Ventless Hood selected: Electric appliances + Inbuilt UL 300 suppression required (Gas prohibited).")
            }
        } else if (hoodType == HoodType.TYPE_II_HEAT_EXHAUST) {
            setStatusMessage("Type II Heat Removal Hood selected: Non-grease ovens, warmers & steam zones only.")
        }
    }

    fun setAutoSizeHoodFromEquipment(autoSize: Boolean) {
        updateInput { current ->
            if (autoSize) {
                current.copy(autoSizeHoodFromEquipment = true)
            } else {
                val eff = _uiState.value.bundle.effectiveInput
                current.copy(
                    autoSizeHoodFromEquipment = false,
                    hoodLengthM = eff.hoodLengthM,
                    hoodDepthM = eff.hoodDepthM,
                    overhangM = eff.overhangM
                )
            }
        }
    }

    fun applyRecommendedHood() {
        val rec = _uiState.value.bundle.hoodRecommendation
        val snapshot = _uiState.value.input
        if (rec.suggestedHoodType == HoodType.CONDENSATE_HOOD && KitchenHoodCalculator.hasCookingEquipment(snapshot)) {
            setStatusMessage("Remove cooking equipment before switching to Condensate Hood.")
            return
        }
        updateInput { current ->
            val nextTreatment = when (rec.suggestedHoodType) {
                HoodType.CONDENSATE_HOOD, HoodType.TYPE_II_HEAT_EXHAUST -> HoodTreatmentOption.NO_OPTION
                HoodType.WATER_MIST_WASH_HOOD -> if (KitchenHoodCalculator.isSolidFuelActive(current)) HoodTreatmentOption.WATER_MIST else HoodTreatmentOption.WATER_WASH_MISTY
                HoodType.ADVANCED_FILTRATION_HOOD -> HoodTreatmentOption.UVC
                else -> current.treatmentOption
            }
            val nextClearance = if (rec.suggestedHoodType == HoodType.VENTILATED_CEILING) {
                (current.ventilatedCeilingHeightM.coerceIn(2.10, 4.00) - 0.90).coerceIn(1.10, 3.10)
            } else if (current.hoodType == HoodType.VENTILATED_CEILING && current.clearanceHeightM > 1.45) {
                1.15
            } else {
                current.clearanceHeightM
            }
            current.copy(
                hoodType = rec.suggestedHoodType,
                autoSizeHoodFromEquipment = true,
                overhangM = (rec.recommendedOverhangMm / 1000.0),
                treatmentOption = nextTreatment,
                clearanceHeightM = nextClearance
            )
        }
        setStatusMessage("Applied suggested ${rec.suggestedHoodType.label} & DW172 ${rec.recommendedOverhangMm} mm overhang")
    }

    fun selectDuty(duty: CookingDuty) {
        updateInput { current ->
            val solidFuel = current.fuelType == FuelType.SOLID_FUEL || duty == CookingDuty.EXTRA_HEAVY
            val nextTreatment = when {
                current.hoodType == HoodType.CONDENSATE_HOOD || current.hoodType == HoodType.TYPE_II_HEAT_EXHAUST ->
                    HoodTreatmentOption.NO_OPTION
                solidFuel -> HoodTreatmentOption.WATER_MIST
                current.treatmentOption == HoodTreatmentOption.WATER_MIST -> HoodTreatmentOption.NO_OPTION
                else -> current.treatmentOption
            }
            current.copy(duty = duty, treatmentOption = nextTreatment)
        }
    }

    fun selectFuelType(fuelType: FuelType) {
        updateInput { current ->
            val solidFuel = fuelType == FuelType.SOLID_FUEL ||
                (current.useApplianceSchedule && current.appliances.any { it.fuelType == FuelType.SOLID_FUEL || it.duty == CookingDuty.EXTRA_HEAVY })
            val nextTreatment = when {
                current.hoodType == HoodType.CONDENSATE_HOOD || current.hoodType == HoodType.TYPE_II_HEAT_EXHAUST ->
                    HoodTreatmentOption.NO_OPTION
                solidFuel -> HoodTreatmentOption.WATER_MIST
                current.treatmentOption == HoodTreatmentOption.WATER_MIST -> HoodTreatmentOption.NO_OPTION
                else -> current.treatmentOption
            }
            current.copy(fuelType = fuelType, treatmentOption = nextTreatment)
        }
        if (_uiState.value.input.hoodType == HoodType.VENTLESS_RECIRCULATING && fuelType != FuelType.ELECTRIC) {
            setStatusMessage("WARNING: Gas/Solid Fuel should NOT be used with Ventless (Recirculating) Hoods — review safety rules below.")
        }
    }

    fun selectTreatmentOption(option: HoodTreatmentOption) {
        val current = _uiState.value.input
        if (current.hoodType == HoodType.CONDENSATE_HOOD || current.hoodType == HoodType.TYPE_II_HEAT_EXHAUST) {
            if (option != HoodTreatmentOption.NO_OPTION) {
                setStatusMessage("Grease treatment options are only applicable to Type I Cooking Hoods and Ventilated Ceilings.")
                return
            }
        }
        val solidFuelActive = KitchenHoodCalculator.isSolidFuelActive(current)
        if (solidFuelActive && option != HoodTreatmentOption.WATER_MIST) {
            setStatusMessage("Solid Fuel (Charcoal / Wood) operation exclusively requires Water Mist.")
            return
        }
        if (!solidFuelActive && option.requiresSolidFuelOnly) {
            setStatusMessage("Water Mist is exclusively for Charcoal / Wood / Solid Fuel operation.")
            return
        }
        updateInput { it.copy(treatmentOption = option) }
    }

    fun setSupplyThroughHood(enabled: Boolean) {
        updateInput { it.copy(supplyThroughHood = enabled) }
    }

    fun selectKitchenLayout(layout: KitchenLayoutType) {
        updateInput {
            it.copy(
                kitchenLayout = layout,
                makeUpAirRatio = layout.defaultMakeUpAirRatio,
                supplyDeliveryMethod = if (layout == KitchenLayoutType.OPEN_KITCHEN) {
                    SupplyAirDeliveryMethod.CEILING_LAMINAR
                } else {
                    it.supplyDeliveryMethod
                }
            )
        }
    }

    fun selectSupplyDeliveryMethod(method: SupplyAirDeliveryMethod) {
        updateInput { it.copy(supplyDeliveryMethod = method) }
    }

    fun toggleUnitSystem() {
        updateInput { current ->
            val next = if (current.unitSystem == DimensionUnitSystem.METRIC) {
                DimensionUnitSystem.IMPERIAL
            } else {
                DimensionUnitSystem.METRIC
            }
            current.copy(unitSystem = next)
        }
    }

    fun setUnitSystem(unitSystem: DimensionUnitSystem) {
        updateInput { it.copy(unitSystem = unitSystem) }
    }

    fun updateHoodPositionNumber(positionNumber: String) {
        updateInput { it.copy(hoodPositionNumber = positionNumber) }
    }

    fun updateHoodLengthM(lengthM: Double) {
        updateInput { it.copy(autoSizeHoodFromEquipment = false, hoodLengthM = lengthM.coerceIn(0.6, 20.0)) }
    }

    fun updateHoodDepthM(depthM: Double) {
        updateInput { it.copy(autoSizeHoodFromEquipment = false, hoodDepthM = depthM.coerceIn(0.5, 5.0)) }
    }

    fun updateVentilatedCeilingHeightM(heightM: Double) {
        val clampedCeiling = heightM.coerceIn(2.10, 4.00)
        val derivedClearance = (clampedCeiling - 0.90).coerceIn(1.10, 3.10)
        updateInput {
            it.copy(
                ventilatedCeilingHeightM = clampedCeiling,
                clearanceHeightM = if (it.hoodType == HoodType.VENTILATED_CEILING) derivedClearance else it.clearanceHeightM
            )
        }
    }

    fun updateClearanceHeightM(heightM: Double) {
        updateInput { current ->
            if (current.hoodType == HoodType.VENTILATED_CEILING) {
                val derivedCeiling = (heightM + 0.90).coerceIn(2.10, 4.00)
                current.copy(
                    ventilatedCeilingHeightM = derivedCeiling,
                    clearanceHeightM = (derivedCeiling - 0.90).coerceIn(1.10, 3.10)
                )
            } else {
                current.copy(clearanceHeightM = heightM.coerceIn(0.4, 2.5))
            }
        }
    }

    fun updateHoodBodyHeightMm(heightMm: Int) {
        updateInput { it.copy(hoodBodyHeightMm = heightMm.coerceIn(350, 1000)) }
    }

    fun updateRcpCeilingHeightM(heightM: Double) {
        updateInput { current ->
            if (current.hoodType == HoodType.VENTILATED_CEILING) {
                val clamped = heightM.coerceIn(2.10, 4.00)
                current.copy(
                    rcpCeilingHeightM = clamped,
                    ventilatedCeilingHeightM = clamped,
                    clearanceHeightM = (clamped - 0.90).coerceIn(1.10, 3.10)
                )
            } else {
                current.copy(rcpCeilingHeightM = heightM.coerceIn(2.10, 4.50))
            }
        }
    }

    fun updateOverhangM(overhangM: Double) {
        updateInput { it.copy(autoSizeHoodFromEquipment = false, overhangM = overhangM.coerceIn(0.0, 0.6)) }
    }

    fun setUseApplianceSchedule(useSchedule: Boolean) {
        updateInput { current ->
            deriveEquipmentAggregates(current.copy(useApplianceSchedule = useSchedule))
        }
    }

    fun updateManualTotalKw(kw: Double) {
        updateInput { it.copy(manualTotalKw = kw.coerceIn(1.0, 1000.0)) }
    }

    fun updateSimultaneityFactor(factor: Double) {
        updateInput { it.copy(simultaneityFactor = factor.coerceIn(0.3, 1.0)) }
    }

    fun addAppliance(preset: KitchenAppliance) {
        val snapshot = _uiState.value.input
        if (snapshot.hoodType == HoodType.CONDENSATE_HOOD && !preset.isDishwasherEquipment) {
            setStatusMessage("Cooking equipment cannot be added when Condensate Hood is selected. Switch hood type first.")
            return
        }
        updateInput { current ->
            val newItem = preset.copy(id = java.util.UUID.randomUUID().toString())
            val nextList = current.appliances + newItem
            deriveEquipmentAggregates(current.copy(useApplianceSchedule = true, appliances = nextList))
        }
    }

    fun updateApplianceDetails(
        id: String,
        lengthMm: Double? = null,
        depthMm: Double? = null,
        powerKw: Double? = null,
        fuelType: FuelType? = null,
        airflowCoefficient: Double? = null,
        highPressureSteam: Boolean? = null
    ) {
        updateInput { current ->
            val updated = current.appliances.map { item ->
                if (item.id == id) {
                    val resolvedFuel = fuelType ?: item.fuelType
                    val resolvedCoeff = when {
                        airflowCoefficient != null -> airflowCoefficient.coerceIn(1.0, 2.0)
                        fuelType != null && fuelType != item.fuelType -> item.recommendedMultiplierForFuel(fuelType)
                        else -> item.airflowCoefficient
                    }
                    item.copy(
                        lengthMm = lengthMm?.coerceIn(200.0, 5000.0) ?: item.lengthMm,
                        depthMm = depthMm?.coerceIn(200.0, 3000.0) ?: item.depthMm,
                        powerKw = powerKw?.coerceIn(0.5, 250.0) ?: item.powerKw,
                        fuelType = resolvedFuel,
                        airflowCoefficient = resolvedCoeff,
                        highPressureSteam = highPressureSteam ?: item.highPressureSteam
                    )
                } else {
                    item
                }
            }
            deriveEquipmentAggregates(current.copy(appliances = updated))
        }
    }

    fun updateApplianceQuantity(id: String, delta: Int) {
        updateInput { current ->
            val updated = current.appliances.mapNotNull { item ->
                if (item.id == id) {
                    val nextQty = item.quantity + delta
                    if (nextQty <= 0) null else item.copy(quantity = nextQty.coerceAtMost(20))
                } else {
                    item
                }
            }
            deriveEquipmentAggregates(current.copy(appliances = updated))
        }
    }

    fun removeAppliance(id: String) {
        updateInput { current ->
            val updated = current.appliances.filterNot { it.id == id }
            deriveEquipmentAggregates(current.copy(appliances = updated))
        }
    }

    private fun deriveEquipmentAggregates(input: HoodCalculationInput): HoodCalculationInput {
        val solidFuelNoList = input.fuelType == FuelType.SOLID_FUEL || input.duty == CookingDuty.EXTRA_HEAVY
        if (input.appliances.isEmpty()) {
            val cleanedTreatment = when {
                input.hoodType == HoodType.CONDENSATE_HOOD -> HoodTreatmentOption.NO_OPTION
                solidFuelNoList -> HoodTreatmentOption.WATER_MIST
                input.treatmentOption == HoodTreatmentOption.WATER_MIST -> HoodTreatmentOption.NO_OPTION
                else -> input.treatmentOption
            }
            return input.copy(treatmentOption = cleanedTreatment)
        }
        val highestDuty = input.appliances.maxByOrNull { it.duty.ordinal }?.duty ?: input.duty
        val dominantFuel = when {
            input.appliances.any { it.fuelType == FuelType.SOLID_FUEL } -> FuelType.SOLID_FUEL
            input.appliances.any { it.fuelType == FuelType.GAS } -> FuelType.GAS
            else -> FuelType.ELECTRIC
        }
        val hasSolid = dominantFuel == FuelType.SOLID_FUEL || highestDuty == CookingDuty.EXTRA_HEAVY
        val nextTreatment = when {
            input.hoodType == HoodType.CONDENSATE_HOOD -> HoodTreatmentOption.NO_OPTION
            hasSolid -> HoodTreatmentOption.WATER_MIST
            input.treatmentOption == HoodTreatmentOption.WATER_MIST -> HoodTreatmentOption.NO_OPTION
            else -> input.treatmentOption
        }
        return input.copy(duty = highestDuty, fuelType = dominantFuel, treatmentOption = nextTreatment)
    }

    fun selectDuctShape(shape: DuctShape) {
        updateInput { it.copy(ductShape = shape) }
    }

    fun updateDuctWidthMm(widthMm: Double) {
        updateInput { it.copy(ductWidthMm = widthMm.coerceIn(100.0, 3000.0)) }
    }

    fun updateDuctHeightMm(heightMm: Double) {
        updateInput { it.copy(ductHeightMm = heightMm.coerceIn(100.0, 3000.0)) }
    }

    fun updateDuctDiameterMm(diameterMm: Double) {
        updateInput { it.copy(ductDiameterMm = diameterMm.coerceIn(100.0, 2500.0)) }
    }

    fun updateMakeUpAirRatio(ratio: Double) {
        updateInput { it.copy(makeUpAirRatio = ratio.coerceIn(0.5, 1.0)) }
    }

    fun setDcvEnabled(enabled: Boolean) {
        updateInput { it.copy(dcvEnabled = enabled) }
    }

    fun selectDcvTechnology(tech: DcvTechnology) {
        updateInput { it.copy(dcvTechnology = tech) }
    }

    fun updateDcvIdleTurndown(ratio: Double) {
        updateInput { it.copy(dcvIdleTurndownRatio = ratio.coerceIn(0.40, 0.80)) }
    }

    fun updateDcvPeakShare(share: Double) {
        updateInput { it.copy(dcvPeakOperatingShare = share.coerceIn(0.15, 0.90)) }
    }

    fun updatePcuConnectedHoods(count: Int) {
        updateInput {
            it.copy(pcuInput = it.pcuInput.copy(numberOfHoodsConnected = count.coerceIn(1, 12)))
        }
    }

    fun setPcuAutoTotalFlow(auto: Boolean) {
        updateInput { current ->
            val currentPerHood = _uiState.value.bundle.primaryResult.flowM3PerHour * current.pcuInput.numberOfHoodsConnected
            current.copy(
                pcuInput = current.pcuInput.copy(
                    autoTotalFlowFromHoods = auto,
                    manualTotalFlowM3h = if (!auto) currentPerHood else current.pcuInput.manualTotalFlowM3h
                )
            )
        }
    }

    fun updatePcuManualTotalFlowM3h(flowM3h: Double) {
        updateInput {
            it.copy(pcuInput = it.pcuInput.copy(manualTotalFlowM3h = flowM3h.coerceIn(500.0, 200000.0)))
        }
    }

    fun setPcuAutoExternalStatic(auto: Boolean) {
        updateInput { current ->
            val computedEsp = (_uiState.value.bundle.hoodPressureDropPa + current.pcuInput.ductworkAndDischargeLossPa)
                .coerceIn(100.0, 3000.0)
            current.copy(
                pcuInput = current.pcuInput.copy(
                    autoCalculateExternalStaticPressure = auto,
                    manualExternalStaticPressurePa = if (!auto) computedEsp else current.pcuInput.manualExternalStaticPressurePa
                )
            )
        }
    }

    fun updatePcuDuctworkLossPa(lossPa: Double) {
        updateInput {
            it.copy(pcuInput = it.pcuInput.copy(ductworkAndDischargeLossPa = lossPa.coerceIn(50.0, 2000.0)))
        }
    }

    fun updatePcuManualExternalStaticPa(espPa: Double) {
        updateInput {
            it.copy(pcuInput = it.pcuInput.copy(manualExternalStaticPressurePa = espPa.coerceIn(100.0, 3000.0)))
        }
    }

    fun selectPcuPreFilter(type: PreFilterType) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(preFilter = type)) }
    }

    fun setPcuBagFilter(enabled: Boolean) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(bagFilterEnabled = enabled)) }
    }

    fun setPcuUvcFilter(enabled: Boolean) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(uvcFilterEnabled = enabled)) }
    }

    fun setPcuEsp(enabled: Boolean) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(espEnabled = enabled)) }
    }

    fun setPcuHepaFilter(enabled: Boolean) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(hepaFilterEnabled = enabled)) }
    }

    fun selectPcuCarbonFilter(type: CarbonFilterType) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(carbonFilter = type)) }
    }

    fun setPcuFanEnabled(enabled: Boolean) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(fanEnabled = enabled)) }
    }

    fun selectPcuFanType(type: PcuFanType) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(fanType = type)) }
    }

    fun setPcuVfdEnabled(enabled: Boolean) {
        updateInput { it.copy(pcuInput = it.pcuInput.copy(vfdEnabled = enabled)) }
    }

    fun selectFacilitySector(sector: FacilitySector) {
        val cleanSector = if (sector == FacilitySector.ALL_FACILITIES) {
            FacilitySector.COMMERCIAL_KITCHEN
        } else {
            sector
        }
        updateInput { current ->
            current.copy(facilitySector = cleanSector)
        }
    }

    fun selectReportDetailLevel(level: ReportDetailLevel) {
        _uiState.update { it.copy(reportDetailLevel = level) }
    }

    fun updateProjectMetadata(
        projectName: String? = null,
        hoodPositionNumber: String? = null,
        hoodTag: String? = null,
        engineerName: String? = null,
        clientName: String? = null,
        consultantName: String? = null,
        equipmentContractorName: String? = null,
        projectNotes: String? = null
    ) {
        updateInput { current ->
            current.copy(
                projectName = projectName ?: current.projectName,
                hoodPositionNumber = hoodPositionNumber ?: current.hoodPositionNumber,
                hoodTag = hoodTag ?: current.hoodTag,
                engineerName = engineerName ?: current.engineerName,
                clientName = clientName ?: current.clientName,
                consultantName = consultantName ?: current.consultantName,
                equipmentContractorName = equipmentContractorName ?: current.equipmentContractorName,
                projectNotes = projectNotes ?: current.projectNotes
            )
        }
    }

    fun completeInitialProjectSetup(
        facilitySector: FacilitySector,
        projectName: String,
        clientName: String,
        consultantName: String,
        equipmentContractorName: String,
        kitchenCount: Int,
        hoodsPerKitchen: Int,
        initialHoodPositionNumber: String
    ) {
        val cleanSector = if (facilitySector == FacilitySector.ALL_FACILITIES) {
            FacilitySector.COMMERCIAL_KITCHEN
        } else {
            facilitySector
        }
        val safeKitchens = kitchenCount.coerceIn(1, 12)
        val safeHoodsPerK = hoodsPerKitchen.coerceIn(1, 12)
        val firstPos = initialHoodPositionNumber.trim().ifBlank { "POS-01" }

        _uiState.update { current ->
            val baseTemplate = current.input.copy(
                facilitySector = cleanSector,
                projectName = projectName.trim(),
                clientName = clientName.trim(),
                consultantName = consultantName.trim(),
                equipmentContractorName = equipmentContractorName.trim(),
                engineerName = consultantName.trim().ifBlank { current.input.engineerName }
            )

            val builtKitchens = (1..safeKitchens).map { kIdx ->
                val floorLabel = if (kIdx == 1) "GF" else "L${kIdx - 1}"
                val hoods = (1..safeHoodsPerK).map { hIdx ->
                    val prefix = if (safeKitchens > 1) "K$kIdx-" else ""
                    val pos = if (kIdx == 1 && hIdx == 1) {
                        firstPos
                    } else {
                        "${prefix}POS-${String.format(java.util.Locale.US, "%02d", hIdx)}"
                    }
                    val tag = "${prefix}KH-${String.format(java.util.Locale.US, "%02d", hIdx)}"
                    KitchenHoodSlot(
                        input = baseTemplate.copy(
                            hoodPositionNumber = pos,
                            hoodTag = tag
                        )
                    )
                }
                KitchenUnitSpec(
                    kitchenName = "Kitchen $kIdx",
                    floorLabel = floorLabel,
                    hoods = hoods
                )
            }

            val firstK = builtKitchens.first()
            val firstH = firstK.hoods.first()
            val nextMulti = current.multiKitchenConfig.copy(
                kitchens = builtKitchens,
                activeKitchenId = firstK.id,
                activeHoodId = firstH.id
            )
            rebuildStateWithMultiKitchen(
                baseState = current.copy(selectedTab = AppTab.STUDIO),
                activeInput = firstH.input,
                multiConfig = nextMulti
            )
        }
    }

    fun setKitchenCount(count: Int) {
        val target = count.coerceIn(1, 12)
        _uiState.update { current ->
            val existing = current.multiKitchenConfig.kitchens
            val refInput = current.input
            val updatedKitchens = when {
                target > existing.size -> {
                    val additions = (existing.size + 1..target).map { idx ->
                        val floorCode = "L${(idx - 1).coerceAtLeast(0)}"
                        val firstHoodInput = refInput.copy(
                            hoodPositionNumber = "K${idx}-POS-01",
                            hoodTag = "K${idx}-KH-01"
                        )
                        KitchenUnitSpec(
                            kitchenName = "Kitchen $idx",
                            floorLabel = if (idx == 1) "GF" else floorCode,
                            hoods = listOf(KitchenHoodSlot(input = firstHoodInput))
                        )
                    }
                    existing + additions
                }
                target < existing.size -> existing.take(target)
                else -> existing
            }
            val nextActiveK = updatedKitchens.firstOrNull { it.id == current.multiKitchenConfig.activeKitchenId }
                ?: updatedKitchens.first()
            val nextActiveH = nextActiveK.hoods.firstOrNull { it.id == current.multiKitchenConfig.activeHoodId }
                ?: nextActiveK.hoods.first()
            val nextMulti = current.multiKitchenConfig.copy(
                kitchens = updatedKitchens,
                activeKitchenId = nextActiveK.id,
                activeHoodId = nextActiveH.id
            )
            rebuildStateWithMultiKitchen(current, nextActiveH.input, nextMulti)
        }
    }

    fun selectKitchen(kitchenId: String) {
        _uiState.update { current ->
            val targetK = current.multiKitchenConfig.kitchens.firstOrNull { it.id == kitchenId } ?: return@update current
            val targetH = targetK.hoods.first()
            val nextMulti = current.multiKitchenConfig.copy(
                activeKitchenId = targetK.id,
                activeHoodId = targetH.id
            )
            rebuildStateWithMultiKitchen(current, targetH.input, nextMulti)
        }
    }

    fun updateActiveKitchenMetadata(
        kitchenName: String? = null,
        floorLabel: String? = null,
        operatingScheduleSharePct: Int? = null
    ) {
        _uiState.update { current ->
            val updatedKitchens = current.multiKitchenConfig.kitchens.map { k ->
                if (k.id == current.multiKitchenConfig.activeKitchenId) {
                    k.copy(
                        kitchenName = kitchenName ?: k.kitchenName,
                        floorLabel = floorLabel ?: k.floorLabel,
                        operatingScheduleSharePct = operatingScheduleSharePct?.coerceIn(20, 100)
                            ?: k.operatingScheduleSharePct
                    )
                } else {
                    k
                }
            }
            val nextMulti = current.multiKitchenConfig.copy(kitchens = updatedKitchens)
            rebuildStateWithMultiKitchen(current, current.input, nextMulti)
        }
    }

    fun setHoodCountInActiveKitchen(count: Int) {
        val target = count.coerceIn(1, 12)
        _uiState.update { current ->
            val kIdx = current.multiKitchenConfig.kitchens
                .indexOfFirst { it.id == current.multiKitchenConfig.activeKitchenId }
                .let { if (it < 0) 0 else it }
            val updatedKitchens = current.multiKitchenConfig.kitchens.mapIndexed { idx, k ->
                if (idx != kIdx) {
                    k
                } else {
                    val curHoods = k.hoods
                    val nextHoods = when {
                        target > curHoods.size -> {
                            val additions = (curHoods.size + 1..target).map { hNum ->
                                val kPrefix = if (current.multiKitchenConfig.kitchens.size > 1) "K${idx + 1}-" else ""
                                val cloneInput = current.input.copy(
                                    hoodPositionNumber = "${kPrefix}POS-${String.format("%02d", hNum)}",
                                    hoodTag = "${kPrefix}KH-${String.format("%02d", hNum)}"
                                )
                                KitchenHoodSlot(input = cloneInput)
                            }
                            curHoods + additions
                        }
                        target < curHoods.size -> curHoods.take(target)
                        else -> curHoods
                    }
                    k.copy(hoods = nextHoods)
                }
            }
            val activeK = updatedKitchens[kIdx]
            val activeH = activeK.hoods.firstOrNull { it.id == current.multiKitchenConfig.activeHoodId }
                ?: activeK.hoods.first()
            val nextMulti = current.multiKitchenConfig.copy(
                kitchens = updatedKitchens,
                activeKitchenId = activeK.id,
                activeHoodId = activeH.id
            )
            rebuildStateWithMultiKitchen(current, activeH.input, nextMulti)
        }
    }

    fun selectHoodInActiveKitchen(hoodId: String) {
        _uiState.update { current ->
            val activeK = current.multiKitchenConfig.kitchens
                .firstOrNull { it.id == current.multiKitchenConfig.activeKitchenId } ?: return@update current
            val targetH = activeK.hoods.firstOrNull { it.id == hoodId } ?: return@update current
            val nextMulti = current.multiKitchenConfig.copy(activeHoodId = targetH.id)
            rebuildStateWithMultiKitchen(current, targetH.input, nextMulti)
        }
    }

    fun setFahuArchitecture(architecture: FahuSupplyArchitecture) {
        _uiState.update { current ->
            val nextMulti = current.multiKitchenConfig.copy(fahuArchitecture = architecture)
            rebuildStateWithMultiKitchen(current, current.input, nextMulti)
        }
    }

    fun setFahuHeatRecovery(enabled: Boolean) {
        _uiState.update { current ->
            val nextMulti = current.multiKitchenConfig.copy(fahuHeatRecoveryEnabled = enabled)
            rebuildStateWithMultiKitchen(current, current.input, nextMulti)
        }
    }

    fun updateFahuExternalStaticPa(pa: Int) {
        _uiState.update { current ->
            val nextMulti = current.multiKitchenConfig.copy(fahuExternalStaticPa = pa.coerceIn(200, 1200))
            rebuildStateWithMultiKitchen(current, current.input, nextMulti)
        }
    }

    fun updateBuildingDiversityFactor(factor: Double) {
        _uiState.update { current ->
            val nextMulti = current.multiKitchenConfig.copy(buildingDiversityFactor = factor.coerceIn(0.60, 1.0))
            rebuildStateWithMultiKitchen(current, current.input, nextMulti)
        }
    }

    fun selectGreaseFilterType(type: Ul1046GreaseFilterType) {
        _uiState.update { current ->
            val nextCfg = current.greaseFilterConfig.copy(filterType = type)
            rebuildStateWithMultiKitchen(current.copy(greaseFilterConfig = nextCfg), current.input, current.multiKitchenConfig)
        }
    }

    fun updateGreaseFilterConfig(
        dirtyLoadingPercent: Int? = null,
        manualModuleCountOverride: Int? = currentOverrideKeepSentinel()
    ) {
        _uiState.update { current ->
            val nextOverride = if (manualModuleCountOverride == -1) {
                current.greaseFilterConfig.manualModuleCountOverride
            } else {
                manualModuleCountOverride?.coerceIn(1, 24)
            }
            val nextCfg = current.greaseFilterConfig.copy(
                dirtyLoadingPercent = dirtyLoadingPercent?.coerceIn(0, 100) ?: current.greaseFilterConfig.dirtyLoadingPercent,
                manualModuleCountOverride = nextOverride
            )
            rebuildStateWithMultiKitchen(current.copy(greaseFilterConfig = nextCfg), current.input, current.multiKitchenConfig)
        }
    }

    fun setGreaseFilterModuleOverride(modules: Int?) {
        _uiState.update { current ->
            val nextCfg = current.greaseFilterConfig.copy(
                manualModuleCountOverride = modules?.coerceIn(1, 24)
            )
            rebuildStateWithMultiKitchen(current.copy(greaseFilterConfig = nextCfg), current.input, current.multiKitchenConfig)
        }
    }

    fun updateDuctSizerConfig(
        useActiveHoodFlow: Boolean? = null,
        customAirflowM3h: Double? = null,
        targetVelocityMs: Double? = null,
        preferredShape: DuctShape? = null,
        maxRectHeightMm: Int? = null,
        straightDuctRunM: Double? = null,
        equivalentFittingsCount: Int? = null
    ) {
        _uiState.update { current ->
            val cfg = current.ductSizerConfig
            val nextCfg = cfg.copy(
                useActiveHoodFlow = useActiveHoodFlow ?: cfg.useActiveHoodFlow,
                customAirflowM3h = customAirflowM3h?.coerceIn(200.0, 200000.0) ?: cfg.customAirflowM3h,
                targetVelocityMs = targetVelocityMs?.coerceIn(2.54, 15.0) ?: cfg.targetVelocityMs,
                preferredShape = preferredShape ?: cfg.preferredShape,
                maxRectHeightMm = maxRectHeightMm?.coerceIn(150, 1200) ?: cfg.maxRectHeightMm,
                straightDuctRunM = straightDuctRunM?.coerceIn(1.0, 250.0) ?: cfg.straightDuctRunM,
                equivalentFittingsCount = equivalentFittingsCount?.coerceIn(0, 25) ?: cfg.equivalentFittingsCount
            )
            rebuildStateWithMultiKitchen(current.copy(ductSizerConfig = nextCfg), current.input, current.multiKitchenConfig)
        }
    }

    fun applySizedDuctToActiveHood() {
        val current = _uiState.value
        val res = current.bundle.ductSizerResult ?: return
        val pref = current.ductSizerConfig.preferredShape
        updateInput { input ->
            if (pref == DuctShape.CIRCULAR) {
                input.copy(
                    ductShape = DuctShape.CIRCULAR,
                    ductDiameterMm = res.recommendedCircularDiameterMm.toDouble()
                )
            } else {
                input.copy(
                    ductShape = DuctShape.RECTANGULAR,
                    ductWidthMm = res.recommendedRectWidthMm.toDouble(),
                    ductHeightMm = res.recommendedRectHeightMm.toDouble()
                )
            }
        }
        setStatusMessage("Applied sized ${pref.label} main duct to active hood")
    }

    fun updateSpigotCalcConfig(
        useActiveHoodFlow: Boolean? = null,
        customAirflowM3h: Double? = null,
        manualSpigotCount: Int? = null,
        targetSpigotVelocityMs: Double? = null
    ) {
        _uiState.update { current ->
            val cfg = current.spigotCalcConfig
            val nextCfg = cfg.copy(
                useActiveHoodFlow = useActiveHoodFlow ?: cfg.useActiveHoodFlow,
                customAirflowM3h = customAirflowM3h?.coerceIn(200.0, 150000.0) ?: cfg.customAirflowM3h,
                manualSpigotCount = manualSpigotCount?.coerceIn(0, 10) ?: cfg.manualSpigotCount,
                targetSpigotVelocityMs = targetSpigotVelocityMs?.coerceIn(3.5, 11.0) ?: cfg.targetSpigotVelocityMs
            )
            rebuildStateWithMultiKitchen(current.copy(spigotCalcConfig = nextCfg), current.input, current.multiKitchenConfig)
        }
    }

    fun updateHangingLoadConfig(
        seismicZone: SeismicZoneCategory? = null,
        stainlessGaugeMm: Double? = null,
        dropRodLengthMm: Int? = null,
        dropRodSize: DropRodSize? = null,
        manualHangingPointCount: Int? = null
    ) {
        _uiState.update { current ->
            val cfg = current.hangingLoadConfig
            val nextCfg = cfg.copy(
                seismicZone = seismicZone ?: cfg.seismicZone,
                stainlessGaugeMm = stainlessGaugeMm?.coerceIn(1.0, 2.5) ?: cfg.stainlessGaugeMm,
                dropRodLengthMm = dropRodLengthMm?.coerceIn(200, 3000) ?: cfg.dropRodLengthMm,
                dropRodSize = dropRodSize ?: cfg.dropRodSize,
                manualHangingPointCount = manualHangingPointCount?.coerceIn(0, 20) ?: cfg.manualHangingPointCount
            )
            rebuildStateWithMultiKitchen(current.copy(hangingLoadConfig = nextCfg), current.input, current.multiKitchenConfig)
        }
    }

    fun resetDefaults() {
        val defaultInput = HoodCalculationInput()
        val defaultMulti = MultiKitchenProjectConfig()
        val defaultFilter = GreaseFilterConfig()
        val defaultDuct = DuctSizerConfig()
        val defaultSpigot = SpigotCalculatorConfig()
        val defaultHanging = HangingLoadConfig()
        val enriched = EngineeringToolsCalculator.enrichBundle(
            baseBundle = KitchenHoodCalculator.calculateAll(defaultInput),
            greaseFilterConfig = defaultFilter,
            ductSizerConfig = defaultDuct,
            spigotCalcConfig = defaultSpigot,
            hangingLoadConfig = defaultHanging,
            multiKitchenConfig = defaultMulti
        )
        _uiState.update {
            it.copy(
                input = defaultInput,
                multiKitchenConfig = defaultMulti,
                greaseFilterConfig = defaultFilter,
                ductSizerConfig = defaultDuct,
                spigotCalcConfig = defaultSpigot,
                hangingLoadConfig = defaultHanging,
                gpsDetectionLabel = "Manual / Default Jurisdiction",
                isCountryGpsAutoSelected = false,
                bundle = enriched,
                statusMessage = "Inputs reset to standard engineering defaults"
            )
        }
    }

    fun setExportingPdf(exporting: Boolean) {
        _uiState.update { it.copy(isExportingPdf = exporting) }
    }

    fun setExportingExcel(exporting: Boolean) {
        _uiState.update { it.copy(isExportingExcel = exporting) }
    }

    fun setStatusMessage(message: String?) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    private fun updateInput(transform: (HoodCalculationInput) -> HoodCalculationInput) {
        _uiState.update { current ->
            val nextInput = transform(current.input)
            val syncedMulti = syncProjectGlobalsAcrossKitchens(
                current.multiKitchenConfig,
                nextInput,
                replaceActiveHood = true
            )
            rebuildStateWithMultiKitchen(current, nextInput, syncedMulti)
        }
    }

    private fun rebuildStateWithMultiKitchen(
        baseState: HoodCalculatorUiState,
        activeInput: HoodCalculationInput,
        multiConfig: MultiKitchenProjectConfig
    ): HoodCalculatorUiState {
        val baseBundle = KitchenHoodCalculator.calculateAll(activeInput)
        val enriched = EngineeringToolsCalculator.enrichBundle(
            baseBundle = baseBundle,
            greaseFilterConfig = baseState.greaseFilterConfig,
            ductSizerConfig = baseState.ductSizerConfig,
            spigotCalcConfig = baseState.spigotCalcConfig,
            hangingLoadConfig = baseState.hangingLoadConfig,
            multiKitchenConfig = multiConfig
        )
        return baseState.copy(
            input = activeInput,
            multiKitchenConfig = multiConfig,
            bundle = enriched
        )
    }

    private fun syncProjectGlobalsAcrossKitchens(
        multi: MultiKitchenProjectConfig,
        activeInput: HoodCalculationInput,
        replaceActiveHood: Boolean
    ): MultiKitchenProjectConfig {
        val updatedKitchens = multi.kitchens.map { kitchen ->
            val updatedHoods = kitchen.hoods.map { slot ->
                if (replaceActiveHood && kitchen.id == multi.activeKitchenId && slot.id == multi.activeHoodId) {
                    slot.copy(input = activeInput)
                } else {
                    slot.copy(
                        input = slot.input.copy(
                            facilitySector = activeInput.facilitySector,
                            projectName = activeInput.projectName,
                            engineerName = activeInput.engineerName,
                            clientName = activeInput.clientName,
                            consultantName = activeInput.consultantName,
                            equipmentContractorName = activeInput.equipmentContractorName,
                            projectNotes = activeInput.projectNotes,
                            selectedCountry = activeInput.selectedCountry,
                            unitSystem = activeInput.unitSystem
                        )
                    )
                }
            }
            kitchen.copy(hoods = updatedHoods)
        }
        return multi.copy(kitchens = updatedKitchens)
    }

    private fun currentOverrideKeepSentinel(): Int = -1
}
