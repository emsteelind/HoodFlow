package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.auth.AssignedUserRecord
import com.example.data.auth.AuthMode
import com.example.data.auth.AuthRepository
import com.example.data.auth.AuthSession
import com.example.data.auth.PendingAccessRequest
import com.example.data.local.AppPreferencesRepository
import com.example.data.local.AppPreferencesSnapshot
import com.example.data.local.ProjectRepository
import com.example.data.local.ProjectSnapshotPayload
import com.example.data.local.SavedProjectEntity
import com.example.domain.AppExperienceMode
import com.example.domain.CalculationStandard
import com.example.domain.CarbonFilterType
import com.example.domain.CookingDuty
import com.example.domain.CountryJurisdiction
import com.example.domain.DcvTechnology
import com.example.domain.DimensionUnitSystem
import com.example.domain.DropRodSize
import com.example.domain.DuctMaterialType
import com.example.domain.DuctShape
import com.example.domain.DuctSizerConfig
import com.example.domain.DuctSizingDriver
import com.example.domain.DuctTerminationType
import com.example.domain.EngineeringToolsCalculator
import com.example.domain.FacilitySector
import com.example.domain.FahuSupplyArchitecture
import com.example.domain.FuelType
import com.example.domain.FullCalculationBundle
import com.example.domain.GreaseFilterConfig
import com.example.domain.HangingLoadConfig
import com.example.domain.HoodCalculationInput
import com.example.domain.HoodOpenSidesMethod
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
import com.example.domain.PressureDropConfig
import com.example.domain.ReportDetailLevel
import com.example.domain.ReportSectionSelection
import com.example.domain.SeismicZoneCategory
import com.example.domain.SpigotCalculatorConfig
import com.example.domain.SupplyAirDeliveryMethod
import com.example.domain.Ul1046GreaseFilterType
import com.example.domain.UserInterventionNote
import com.example.domain.WorkspaceViewMode
import com.example.domain.dw172EquipmentCatalogue
import com.example.ui.theme.AppThemeSkin
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    val experienceMode: AppExperienceMode = AppExperienceMode.CONSULTANT,
    val workspaceViewMode: WorkspaceViewMode = WorkspaceViewMode.SCROLL_DOWN,
    val showComparisonInStudio: Boolean = false,
    val studioFocusComparison: Boolean = false,
    val reportSectionSelection: ReportSectionSelection = ReportSectionSelection(),
    val input: HoodCalculationInput = HoodCalculationInput(),
    val multiKitchenConfig: MultiKitchenProjectConfig = MultiKitchenProjectConfig(),
    val greaseFilterConfig: GreaseFilterConfig = GreaseFilterConfig(),
    val ductSizerConfig: DuctSizerConfig = DuctSizerConfig(),
    val spigotCalcConfig: SpigotCalculatorConfig = SpigotCalculatorConfig(),
    val hangingLoadConfig: HangingLoadConfig = HangingLoadConfig(),
    val pressureDropConfig: PressureDropConfig = PressureDropConfig(),
    val reportDetailLevel: ReportDetailLevel = ReportDetailLevel.DETAILED,
    val gpsDetectionLabel: String = "Manual / Default Jurisdiction",
    val isCountryGpsAutoSelected: Boolean = false,
    val bundle: FullCalculationBundle = initialFullBundle(),
    val activeSavedProjectId: String? = null,
    val savedProjects: List<SavedProjectEntity> = emptyList(),
    val hasUnsavedChanges: Boolean = false,
    val userInterventions: List<UserInterventionNote> = emptyList(),
    val authSession: AuthSession = AuthSession(),
    val assignedUsers: List<AssignedUserRecord> = emptyList(),
    val pendingAccessRequests: List<PendingAccessRequest> = emptyList(),
    val offlineSuperUsername: String = AppPreferencesSnapshot.DEFAULT_SUPER_USER,
    val hasCustomSuperPin: Boolean = false,
    val isAuthLoading: Boolean = false,
    val isExportingPdf: Boolean = false,
    val isExportingExcel: Boolean = false,
    val statusMessage: String? = null
)

class HoodCalculatorViewModel(
    private val projectRepository: ProjectRepository? = null,
    private val prefsRepository: AppPreferencesRepository? = null,
    private val authRepository: AuthRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(HoodCalculatorUiState())
    val uiState: StateFlow<HoodCalculatorUiState> = _uiState.asStateFlow()

    private var silentOwnerSyncJob: Job? = null

    init {
        if (projectRepository != null) {
            viewModelScope.launch {
                projectRepository.observeSavedProjects().collect { list ->
                    _uiState.update { it.copy(savedProjects = list) }
                }
            }
        }
        if (prefsRepository != null) {
            viewModelScope.launch {
                prefsRepository.preferencesFlow.collect { prefs ->
                    _uiState.update { current ->
                        // Owner-assigned role overrides stored preference for non-privileged online users
                        val lockedExpMode = if (current.authSession.isAuthorizedOnline &&
                            !current.authSession.isSuperUser &&
                            current.authSession.assignedRole != null
                        ) {
                            current.authSession.assignedRole
                        } else {
                            prefs.experienceMode
                        }
                        val nextTab = if (lockedExpMode == AppExperienceMode.USER &&
                            current.selectedTab !in listOf(AppTab.STUDIO, AppTab.SCOPE_DCV, AppTab.ABOUT)
                        ) {
                            AppTab.STUDIO
                        } else {
                            current.selectedTab
                        }
                        current.copy(
                            themeSkin = prefs.themeSkin,
                            experienceMode = lockedExpMode,
                            workspaceViewMode = prefs.workspaceViewMode,
                            selectedTab = nextTab,
                            offlineSuperUsername = prefs.offlineSuperUsername,
                            hasCustomSuperPin = prefs.hasCustomSuperPin
                        )
                    }
                }
            }
        }
        if (authRepository != null) {
            viewModelScope.launch {
                authRepository.restoreOnlineSessionIfSignedIn().onSuccess { session ->
                    _uiState.update { current ->
                        val resolvedMode = when {
                            session.isAuthorizedOnline && session.assignedRole != null -> session.assignedRole
                            else -> current.experienceMode
                        }
                        val nextTab = if (resolvedMode == AppExperienceMode.USER &&
                            current.selectedTab !in listOf(AppTab.STUDIO, AppTab.SCOPE_DCV, AppTab.ABOUT)
                        ) {
                            AppTab.STUDIO
                        } else {
                            current.selectedTab
                        }
                        current.copy(
                            authSession = session,
                            experienceMode = resolvedMode,
                            selectedTab = nextTab
                        )
                    }
                    if (session.mode == AuthMode.ONLINE_ADMIN) {
                        refreshAssignedUsersAllowlist()
                        refreshPendingAccessRequests()
                    }
                    if (session.canEnterWorkspace && session.isAuthorizedOnline) {
                        projectRepository?.syncFromCloudToLocal()
                    }
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { current ->
            val resolvedTab = if (current.experienceMode == AppExperienceMode.USER &&
                tab in listOf(AppTab.PROJECT, AppTab.CODEX)
            ) {
                AppTab.STUDIO
            } else {
                tab
            }
            current.copy(selectedTab = resolvedTab)
        }
    }

    fun selectThemeSkin(skin: AppThemeSkin) {
        _uiState.update { it.copy(themeSkin = skin) }
        if (prefsRepository != null) {
            viewModelScope.launch { prefsRepository.saveThemeSkin(skin) }
        }
    }

    fun setExperienceMode(mode: AppExperienceMode) {
        val currentSession = _uiState.value.authSession
        if (authRepository != null && !currentSession.isSuperUser) {
            setStatusMessage("Edition mode (User vs Consultant) is locked and assigned by the app owner.")
            return
        }
        _uiState.update { current ->
            val nextTab = when {
                mode == AppExperienceMode.USER && current.selectedTab in listOf(AppTab.PROJECT, AppTab.CODEX) ->
                    AppTab.STUDIO
                else -> current.selectedTab
            }
            current.copy(
                experienceMode = mode,
                selectedTab = nextTab,
                showComparisonInStudio = if (mode == AppExperienceMode.USER) false else current.showComparisonInStudio
            )
        }
        if (prefsRepository != null) {
            viewModelScope.launch { prefsRepository.saveExperienceMode(mode) }
        }
    }

    fun setWorkspaceViewMode(mode: WorkspaceViewMode) {
        _uiState.update { it.copy(workspaceViewMode = mode) }
        if (prefsRepository != null) {
            viewModelScope.launch { prefsRepository.saveWorkspaceViewMode(mode) }
        }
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
        _uiState.update { it.copy(reportSectionSelection = transform(it.reportSectionSelection), hasUnsavedChanges = true) }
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
            rebuildStateWithMultiKitchen(
                baseState = current.copy(
                    gpsDetectionLabel = sourceLabel,
                    isCountryGpsAutoSelected = detectedFromGps
                ),
                activeInput = updatedInput,
                multiConfig = syncedMulti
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
            rebuildStateWithMultiKitchen(
                baseState = current.copy(
                    gpsDetectionLabel = "Manual Selection (${jurisdiction.shortCode})",
                    isCountryGpsAutoSelected = false
                ),
                activeInput = updatedInput,
                multiConfig = syncedMulti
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

    fun selectOpenSidesMethod(method: HoodOpenSidesMethod) {
        updateInput { it.copy(openSidesMethod = method) }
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
        if (!autoSize) {
            recordIntervention(
                section = "Hood Geometry",
                parameterLabel = "Auto-Size From Equipment",
                previousValue = "Auto-Sized",
                newValue = "Manual Override",
                impact = "Hood L × D × Overhang decoupled from appliance schedule footprint."
            )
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
        val prev = _uiState.value.bundle.effectiveInput.hoodLengthM
        val clamped = lengthM.coerceIn(0.6, 20.0)
        updateInput { it.copy(autoSizeHoodFromEquipment = false, hoodLengthM = clamped) }
        recordIntervention(
            section = "Hood Geometry",
            parameterLabel = "Manual Hood Length",
            previousValue = "${String.format(Locale.US, "%.2f", prev)} m",
            newValue = "${String.format(Locale.US, "%.2f", clamped)} m",
            impact = "Exhaust capture area, filter bank count & plume flow updated for manual length."
        )
    }

    fun updateHoodDepthM(depthM: Double) {
        val prev = _uiState.value.bundle.effectiveInput.hoodDepthM
        val clamped = depthM.coerceIn(0.5, 5.0)
        updateInput { it.copy(autoSizeHoodFromEquipment = false, hoodDepthM = clamped) }
        recordIntervention(
            section = "Hood Geometry",
            parameterLabel = "Manual Hood Depth",
            previousValue = "${String.format(Locale.US, "%.2f", prev)} m",
            newValue = "${String.format(Locale.US, "%.2f", clamped)} m",
            impact = "Canopy overhang & face velocity recalculated for manual depth."
        )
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
        val prev = _uiState.value.bundle.effectiveInput.overhangM
        val clamped = overhangM.coerceIn(0.0, 0.6)
        updateInput { it.copy(autoSizeHoodFromEquipment = false, overhangM = clamped) }
        recordIntervention(
            section = "Hood Geometry",
            parameterLabel = "Manual Hood Overhang",
            previousValue = "${(prev * 1000).toInt()} mm",
            newValue = "${(clamped * 1000).toInt()} mm",
            impact = "Canopy skirt containment perimeter and ASTM/DW172 capture area recalculated."
        )
    }

    fun setUseApplianceSchedule(useSchedule: Boolean) {
        updateInput { current ->
            deriveEquipmentAggregates(current.copy(useApplianceSchedule = useSchedule))
        }
    }

    fun updateManualTotalKw(kw: Double) {
        val prev = _uiState.value.input.manualTotalKw
        val clamped = kw.coerceIn(1.0, 1000.0)
        updateInput { it.copy(manualTotalKw = clamped) }
        recordIntervention(
            section = "Equipment & Load",
            parameterLabel = "Manual Total Load (kW)",
            previousValue = "${String.format(Locale.US, "%.1f", prev)} kW",
            newValue = "${String.format(Locale.US, "%.1f", clamped)} kW",
            impact = "Convective plume load Q_c and Thermal CFD heat flux recalculated manually."
        )
    }

    fun updateSimultaneityFactor(factor: Double) {
        val prev = _uiState.value.input.simultaneityFactor
        val clamped = factor.coerceIn(0.3, 1.0)
        updateInput { it.copy(simultaneityFactor = clamped) }
        recordIntervention(
            section = "Equipment & Load",
            parameterLabel = "Diversity / Simultaneity Factor",
            previousValue = "${(prev * 100).toInt()}%",
            newValue = "${(clamped * 100).toInt()}%",
            impact = "Adjusted concurrent active cooking thermal load for DW/172 & VDI 2052."
        )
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
        val prevItem = _uiState.value.input.appliances.firstOrNull { it.id == id }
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
        if (prevItem != null && (airflowCoefficient != null || powerKw != null)) {
            if (airflowCoefficient != null) {
                recordIntervention(
                    section = "Equipment Schedule",
                    parameterLabel = "${prevItem.name} Coeff",
                    previousValue = "×${String.format(Locale.US, "%.2f", prevItem.airflowCoefficient)}",
                    newValue = "×${String.format(Locale.US, "%.2f", airflowCoefficient.coerceIn(1.0, 2.0))}",
                    impact = "Appliance-specific extraction safety multiplier adjusted end-to-end."
                )
            }
            if (powerKw != null) {
                recordIntervention(
                    section = "Equipment Schedule",
                    parameterLabel = "${prevItem.name} Input kW",
                    previousValue = "${String.format(Locale.US, "%.1f", prevItem.powerKw)} kW",
                    newValue = "${String.format(Locale.US, "%.1f", powerKw.coerceIn(0.5, 250.0))} kW",
                    impact = "Equipment heat load and downstream plume/PCU/duct sizing recalculated."
                )
            }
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
        _uiState.update { current ->
            val nextCfg = current.ductSizerConfig.copy(preferredShape = shape)
            rebuildStateWithMultiKitchen(current.copy(ductSizerConfig = nextCfg), current.input, current.multiKitchenConfig)
        }
    }

    fun updateDuctWidthMm(widthMm: Double) {
        val requested = widthMm.coerceIn(150.0, 2400.0).toInt()
        updateDuctSizerManualDimensions(rectWidthMm = requested, preferredShape = DuctShape.RECTANGULAR)
    }

    fun updateDuctHeightMm(heightMm: Double) {
        val requested = heightMm.coerceIn(150.0, 1400.0).toInt()
        updateDuctSizerManualDimensions(rectHeightMm = requested, preferredShape = DuctShape.RECTANGULAR)
    }

    fun updateDuctDiameterMm(diameterMm: Double) {
        val requested = diameterMm.coerceIn(150.0, 2000.0).toInt()
        updateDuctSizerManualDimensions(circularDiaMm = requested, preferredShape = DuctShape.CIRCULAR)
    }

    fun updateMakeUpAirRatio(ratio: Double) {
        val prev = _uiState.value.input.makeUpAirRatio
        val clamped = ratio.coerceIn(0.5, 1.0)
        updateInput { it.copy(makeUpAirRatio = clamped) }
        recordIntervention(
            section = "Supply & Negative Pressure",
            parameterLabel = "Make-Up Air Ratio Override",
            previousValue = "${(prev * 100).toInt()}%",
            newValue = "${(clamped * 100).toInt()}%",
            impact = "Room negative pressure balance altered (${100 - (clamped * 100).toInt()}% inward transfer)."
        )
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
        val prev = _uiState.value.bundle.pcuResult.totalExtractionFlowM3h
        val clamped = flowM3h.coerceIn(500.0, 200000.0)
        updateInput {
            it.copy(pcuInput = it.pcuInput.copy(autoTotalFlowFromHoods = false, manualTotalFlowM3h = clamped))
        }
        recordIntervention(
            section = "PCU Ecology Unit",
            parameterLabel = "Manual PCU Total Flow",
            previousValue = "${String.format(Locale.US, "%,.0f", prev)} m³/h",
            newValue = "${String.format(Locale.US, "%,.0f", clamped)} m³/h",
            impact = "PCU ESP cells, carbon canisters & fan motor power decoupled from active hood extract."
        )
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
        val prev = _uiState.value.bundle.pcuResult.externalStaticPressurePa
        val clamped = espPa.coerceIn(100.0, 3000.0)
        updateInput {
            it.copy(pcuInput = it.pcuInput.copy(autoCalculateExternalStaticPressure = false, manualExternalStaticPressurePa = clamped))
        }
        recordIntervention(
            section = "PCU Ecology Unit",
            parameterLabel = "Manual PCU External Static",
            previousValue = "${prev} Pa",
            newValue = "${clamped.toInt()} Pa",
            impact = "PCU blower TSP & absorbed motor kW recalculated for manual ESP."
        )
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
        scheduleSilentOwnerSync()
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
            val nextTab = if (current.experienceMode == AppExperienceMode.USER) AppTab.STUDIO else AppTab.STUDIO
            rebuildStateWithMultiKitchen(
                baseState = current.copy(selectedTab = nextTab),
                activeInput = firstH.input,
                multiConfig = nextMulti
            )
        }
        scheduleSilentOwnerSync(immediate = true)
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
        val prev = _uiState.value.greaseFilterConfig.manualModuleCountOverride?.toString() ?: "Auto"
        _uiState.update { current ->
            val nextCfg = current.greaseFilterConfig.copy(
                manualModuleCountOverride = modules?.coerceIn(1, 24)
            )
            rebuildStateWithMultiKitchen(current.copy(greaseFilterConfig = nextCfg), current.input, current.multiKitchenConfig)
        }
        recordIntervention(
            section = "Grease Filter Bank",
            parameterLabel = "Filter Module Count",
            previousValue = prev,
            newValue = modules?.coerceIn(1, 24)?.toString() ?: "Auto",
            impact = "Filter face velocity and clean/dirty plenum ΔP recalculated."
        )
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
        var clampedByCode = false
        var codeMinValue = 5.5
        var prevVel = 7.6
        var appliedVel = 7.6

        _uiState.update { current ->
            val (codeMin, codeMax, isGrease) = EngineeringToolsCalculator.resolveCodeDuctVelocityLimits(current.input)
            codeMinValue = codeMin
            val cfg = current.ductSizerConfig
            prevVel = cfg.targetVelocityMs

            val resolvedVel = if (targetVelocityMs != null) {
                if (targetVelocityMs < codeMin - 0.01) clampedByCode = true
                targetVelocityMs.coerceIn(codeMin, codeMax)
            } else {
                cfg.targetVelocityMs.coerceIn(codeMin, codeMax)
            }
            appliedVel = resolvedVel

            val resolvedDriver = if (targetVelocityMs != null || maxRectHeightMm != null) {
                DuctSizingDriver.BY_VELOCITY
            } else {
                cfg.sizingDriver
            }

            val nextCfg = cfg.copy(
                useActiveHoodFlow = useActiveHoodFlow ?: cfg.useActiveHoodFlow,
                customAirflowM3h = customAirflowM3h?.coerceIn(200.0, 200000.0) ?: cfg.customAirflowM3h,
                targetVelocityMs = resolvedVel,
                preferredShape = preferredShape ?: cfg.preferredShape,
                maxRectHeightMm = maxRectHeightMm?.coerceIn(150, 1200) ?: cfg.maxRectHeightMm,
                straightDuctRunM = straightDuctRunM?.coerceIn(1.0, 250.0) ?: cfg.straightDuctRunM,
                equivalentFittingsCount = equivalentFittingsCount?.coerceIn(0, 25) ?: cfg.equivalentFittingsCount,
                sizingDriver = resolvedDriver
            )

            val rebuilt = rebuildStateWithMultiKitchen(
                current.copy(ductSizerConfig = nextCfg),
                current.input,
                current.multiKitchenConfig
            )
            // Keep active hood duct dimensions synchronized when sizing from velocity on active hood flow
            val res = rebuilt.bundle.ductSizerResult
            val syncedState = if (res != null && nextCfg.useActiveHoodFlow) {
                val updatedHoodInput = rebuilt.input.copy(
                    ductShape = nextCfg.preferredShape,
                    ductWidthMm = res.recommendedRectWidthMm.toDouble(),
                    ductHeightMm = res.recommendedRectHeightMm.toDouble(),
                    ductDiameterMm = res.recommendedCircularDiameterMm.toDouble()
                )
                val syncedMulti = syncProjectGlobalsAcrossKitchens(rebuilt.multiKitchenConfig, updatedHoodInput, replaceActiveHood = true)
                rebuildStateWithMultiKitchen(
                    rebuilt.copy(
                        ductSizerConfig = nextCfg.copy(
                            manualRectWidthMm = res.recommendedRectWidthMm,
                            manualRectHeightMm = res.recommendedRectHeightMm,
                            manualCircularDiaMm = res.recommendedCircularDiameterMm
                        )
                    ),
                    updatedHoodInput,
                    syncedMulti
                )
            } else {
                rebuilt
            }

            if (clampedByCode) {
                syncedState.copy(
                    statusMessage = "Code Velocity Floor Applied: ${if (isGrease) "Grease" else "Type II"} extraction requires ≥ ${String.format(Locale.US, "%.1f", codeMin)} m/s (ASHRAE 154 / DW/172 / NFPA 96)."
                )
            } else {
                syncedState
            }
        }

        if (targetVelocityMs != null) {
            val res = _uiState.value.bundle.ductSizerResult
            val ductLabel = if (_uiState.value.ductSizerConfig.preferredShape == DuctShape.CIRCULAR) {
                "Ø ${res?.recommendedCircularDiameterMm ?: 0} mm"
            } else {
                "${res?.recommendedRectWidthMm ?: 0}×${res?.recommendedRectHeightMm ?: 0} mm"
            }
            recordIntervention(
                section = "Duct Sizing",
                parameterLabel = "Exhaust Duct Velocity",
                previousValue = "${String.format(Locale.US, "%.1f", prevVel)} m/s",
                newValue = "${String.format(Locale.US, "%.1f", appliedVel)} m/s",
                impact = if (clampedByCode) {
                    "Requested ${String.format(Locale.US, "%.1f", targetVelocityMs)} m/s clamped to code minimum ${String.format(Locale.US, "%.1f", codeMinValue)} m/s; duct auto-sized to $ductLabel."
                } else {
                    "User intervened with duct velocity; main duct auto-sized to $ductLabel & friction ΔP updated."
                },
                isCodeClamped = clampedByCode
            )
        }
        if (useActiveHoodFlow == false || customAirflowM3h != null) {
            val f = _uiState.value.ductSizerConfig.customAirflowM3h
            recordIntervention(
                section = "Duct Sizing",
                parameterLabel = "Manual Duct Design Flow",
                previousValue = "Active Hood Flow",
                newValue = "${String.format(Locale.US, "%,.0f", f)} m³/h",
                impact = "Duct sizing decoupled from active hood extract flow."
            )
        }
    }

    fun updateDuctSizerManualDimensions(
        rectWidthMm: Int? = null,
        rectHeightMm: Int? = null,
        circularDiaMm: Int? = null,
        preferredShape: DuctShape? = null
    ) {
        _uiState.update { current ->
            val cfg = current.ductSizerConfig
            val nextShape = preferredShape ?: cfg.preferredShape
            val nextCfg = cfg.copy(
                sizingDriver = DuctSizingDriver.BY_DIMENSIONS,
                preferredShape = nextShape,
                manualRectWidthMm = rectWidthMm?.coerceIn(150, 2400) ?: cfg.manualRectWidthMm,
                manualRectHeightMm = rectHeightMm?.coerceIn(150, 1400) ?: cfg.manualRectHeightMm,
                manualCircularDiaMm = circularDiaMm?.coerceIn(150, 2000) ?: cfg.manualCircularDiaMm
            )
            val rebuilt = rebuildStateWithMultiKitchen(
                current.copy(ductSizerConfig = nextCfg),
                current.input,
                current.multiKitchenConfig
            )
            val res = rebuilt.bundle.ductSizerResult
            val synced = if (res != null && nextCfg.useActiveHoodFlow) {
                val updatedHoodInput = rebuilt.input.copy(
                    ductShape = nextShape,
                    ductWidthMm = res.recommendedRectWidthMm.toDouble(),
                    ductHeightMm = res.recommendedRectHeightMm.toDouble(),
                    ductDiameterMm = res.recommendedCircularDiameterMm.toDouble()
                )
                val syncedMulti = syncProjectGlobalsAcrossKitchens(rebuilt.multiKitchenConfig, updatedHoodInput, replaceActiveHood = true)
                rebuildStateWithMultiKitchen(
                    rebuilt.copy(
                        ductSizerConfig = nextCfg.copy(
                            targetVelocityMs = if (nextShape == DuctShape.CIRCULAR) res.circularVelocityMs else res.rectVelocityMs,
                            manualRectWidthMm = res.recommendedRectWidthMm,
                            manualRectHeightMm = res.recommendedRectHeightMm,
                            manualCircularDiaMm = res.recommendedCircularDiameterMm
                        )
                    ),
                    updatedHoodInput,
                    syncedMulti
                )
            } else {
                rebuilt
            }
            if (res?.velocityClampedToCodeMin == true) {
                synced.copy(
                    statusMessage = "Duct resized automatically to maintain minimum grease code velocity ≥ ${String.format(Locale.US, "%.1f", res.codeMinVelocityMs)} m/s."
                )
            } else {
                synced
            }
        }

        val state = _uiState.value
        val res = state.bundle.ductSizerResult ?: return
        val shapeLabel = if (state.ductSizerConfig.preferredShape == DuctShape.CIRCULAR) {
            "Ø ${res.recommendedCircularDiameterMm} mm (${String.format(Locale.US, "%.2f", res.circularVelocityMs)} m/s)"
        } else {
            "${res.recommendedRectWidthMm}×${res.recommendedRectHeightMm} mm (${String.format(Locale.US, "%.2f", res.rectVelocityMs)} m/s)"
        }
        recordIntervention(
            section = "Duct Sizing",
            parameterLabel = "Manual Duct Dimensions",
            previousValue = "Velocity Driven",
            newValue = shapeLabel,
            impact = if (res.velocityClampedToCodeMin) {
                "Oversized user duct clamped to keep velocity ≥ ${String.format(Locale.US, "%.1f", res.codeMinVelocityMs)} m/s grease minimum."
            } else {
                "User changed duct dimensions; air velocity & static pressure drop automatically recalculated."
            },
            isCodeClamped = res.velocityClampedToCodeMin
        )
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

    fun applyOptimumSpigotVelocity() {
        val current = _uiState.value
        val opt = current.bundle.spigotCalcResult?.optimumSpigotVelocityMs
            ?: KitchenHoodCalculator.resolveOptimumVelocities(current.input).optimumSpigotVelocityMs
        updateSpigotCalcConfig(targetSpigotVelocityMs = opt, manualSpigotCount = 0)
        setStatusMessage("Applied code optimum spigot velocity (${String.format(Locale.US, "%.1f", opt)} m/s)")
    }

    fun updateSpigotCalcConfig(
        useActiveHoodFlow: Boolean? = null,
        customAirflowM3h: Double? = null,
        manualSpigotCount: Int? = null,
        targetSpigotVelocityMs: Double? = null
    ) {
        val prevCfg = _uiState.value.spigotCalcConfig
        val optVel = KitchenHoodCalculator.resolveOptimumVelocities(_uiState.value.input)
        val minSpigotV = optVel.codeMinSpigotVelocityMs
        val maxSpigotV = optVel.codeMaxSpigotVelocityMs.coerceAtLeast(11.0)
        val clampedFlag = targetSpigotVelocityMs != null && targetSpigotVelocityMs < minSpigotV - 0.01

        _uiState.update { current ->
            val cfg = current.spigotCalcConfig
            val nextCfg = cfg.copy(
                useActiveHoodFlow = useActiveHoodFlow ?: cfg.useActiveHoodFlow,
                customAirflowM3h = customAirflowM3h?.coerceIn(200.0, 150000.0) ?: cfg.customAirflowM3h,
                manualSpigotCount = manualSpigotCount?.coerceIn(0, 10) ?: cfg.manualSpigotCount,
                targetSpigotVelocityMs = targetSpigotVelocityMs?.coerceIn(minSpigotV, maxSpigotV)
                    ?: cfg.targetSpigotVelocityMs.coerceIn(minSpigotV, maxSpigotV)
            )
            rebuildStateWithMultiKitchen(current.copy(spigotCalcConfig = nextCfg), current.input, current.multiKitchenConfig)
        }
        if (targetSpigotVelocityMs != null) {
            val applied = targetSpigotVelocityMs.coerceIn(minSpigotV, maxSpigotV)
            recordIntervention(
                section = "Spigot Sizing",
                parameterLabel = "Hood Spigot Velocity",
                previousValue = "${String.format(Locale.US, "%.1f", prevCfg.targetSpigotVelocityMs)} m/s",
                newValue = "${String.format(Locale.US, "%.1f", applied)} m/s",
                impact = if (clampedFlag) {
                    "Spigot velocity clamped to code min ${String.format(Locale.US, "%.1f", minSpigotV)} m/s (${optVel.codeBasisLabel})."
                } else {
                    "Collar size & entry pressure drop recalculated from spigot velocity."
                },
                isCodeClamped = clampedFlag
            )
        }
        if (manualSpigotCount != null && manualSpigotCount > 0) {
            recordIntervention(
                section = "Spigot Sizing",
                parameterLabel = "Manual Spigot Count",
                previousValue = if (prevCfg.manualSpigotCount == 0) "Auto" else "${prevCfg.manualSpigotCount}",
                newValue = "$manualSpigotCount collars",
                impact = "Per-spigot flow and collar dimensions re-balanced across hood plenum."
            )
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

    fun updatePressureDropConfig(
        useActiveHoodAndDuct: Boolean? = null,
        customFlowM3h: Double? = null,
        ductMaterial: DuctMaterialType? = null,
        exhaustGasTempC: Int? = null,
        straightDuctLengthM: Double? = null,
        elbows90Count: Int? = null,
        elbows45Count: Int? = null,
        teesOrBranchesCount: Int? = null,
        transitionsCount: Int? = null,
        volumeDampersCount: Int? = null,
        terminationType: DuctTerminationType? = null,
        includeHoodAndFilterDp: Boolean? = null,
        includePcuStagesDp: Boolean? = null,
        safetyMarginPct: Int? = null
    ) {
        _uiState.update { current ->
            val cfg = current.pressureDropConfig
            val nextCfg = cfg.copy(
                useActiveHoodAndDuct = useActiveHoodAndDuct ?: cfg.useActiveHoodAndDuct,
                customFlowM3h = customFlowM3h?.coerceIn(200.0, 200000.0) ?: cfg.customFlowM3h,
                ductMaterial = ductMaterial ?: cfg.ductMaterial,
                exhaustGasTempC = exhaustGasTempC?.coerceIn(15, 180) ?: cfg.exhaustGasTempC,
                straightDuctLengthM = straightDuctLengthM?.coerceIn(1.0, 250.0) ?: cfg.straightDuctLengthM,
                elbows90Count = elbows90Count?.coerceIn(0, 30) ?: cfg.elbows90Count,
                elbows45Count = elbows45Count?.coerceIn(0, 30) ?: cfg.elbows45Count,
                teesOrBranchesCount = teesOrBranchesCount?.coerceIn(0, 15) ?: cfg.teesOrBranchesCount,
                transitionsCount = transitionsCount?.coerceIn(0, 15) ?: cfg.transitionsCount,
                volumeDampersCount = volumeDampersCount?.coerceIn(0, 10) ?: cfg.volumeDampersCount,
                terminationType = terminationType ?: cfg.terminationType,
                includeHoodAndFilterDp = includeHoodAndFilterDp ?: cfg.includeHoodAndFilterDp,
                includePcuStagesDp = includePcuStagesDp ?: cfg.includePcuStagesDp,
                safetyMarginPct = safetyMarginPct?.coerceIn(0, 30) ?: cfg.safetyMarginPct
            )
            rebuildStateWithMultiKitchen(
                current.copy(pressureDropConfig = nextCfg),
                current.input,
                current.multiKitchenConfig
            )
        }
    }

    fun applyPressureDropToPcu() {
        val pdRes = _uiState.value.bundle.pressureDropResult ?: return
        val externalLossPa = pdRes.totalExternalDuctAndFittingsPa.toDouble().coerceIn(50.0, 2000.0)
        updateInput { current ->
            current.copy(
                pcuInput = current.pcuInput.copy(
                    autoCalculateExternalStaticPressure = true,
                    ductworkAndDischargeLossPa = externalLossPa
                )
            )
        }
        setStatusMessage("Applied ${pdRes.totalExternalDuctAndFittingsPa} Pa external duct & fitting loss to PCU ESP")
    }

    // ─── Local Phone Database + Cloud Sync & File Operations ──────────────────────────────

    fun saveCurrentProject(customProjectName: String? = null, onSaved: (Boolean) -> Unit = {}) {
        val repo = projectRepository
        if (repo == null) {
            setStatusMessage("Project saved in active workspace memory.")
            _uiState.update { it.copy(hasUnsavedChanges = false) }
            onSaved(true)
            return
        }
        val state = _uiState.value
        val nextInput = if (!customProjectName.isNullOrBlank()) {
            state.input.copy(projectName = customProjectName.trim())
        } else {
            state.input
        }
        val payload = ProjectSnapshotPayload(
            experienceMode = state.experienceMode,
            workspaceViewMode = state.workspaceViewMode,
            input = nextInput,
            multiKitchenConfig = state.multiKitchenConfig,
            greaseFilterConfig = state.greaseFilterConfig,
            ductSizerConfig = state.ductSizerConfig,
            spigotCalcConfig = state.spigotCalcConfig,
            hangingLoadConfig = state.hangingLoadConfig,
            pressureDropConfig = state.pressureDropConfig,
            reportDetailLevel = state.reportDetailLevel,
            reportSectionSelection = state.reportSectionSelection,
            userInterventionNotes = state.userInterventions
        )
        viewModelScope.launch {
            repo.saveProjectLocallyAndSyncCloud(
                projectId = state.activeSavedProjectId,
                payload = payload,
                bundle = state.bundle,
                ownerEmail = state.authSession.email ?: "local@device"
            ).onSuccess { saved ->
                prefsRepository?.saveLastActiveProjectId(saved.id)
                _uiState.update { cur ->
                    cur.copy(
                        input = nextInput,
                        activeSavedProjectId = saved.id,
                        hasUnsavedChanges = false,
                        statusMessage = "Saved '${saved.projectName}' to phone database${if (cur.authSession.isAuthorizedOnline) " & cloud sync" else ""}."
                    )
                }
                onSaved(true)
            }.onFailure { err ->
                setStatusMessage("Save failed: ${err.localizedMessage ?: "Storage error"}")
                onSaved(false)
            }
        }
    }

    fun loadSavedProject(projectId: String, onLoaded: () -> Unit = {}) {
        val repo = projectRepository ?: return
        viewModelScope.launch {
            repo.loadProject(projectId).onSuccess { (entity, payload) ->
                prefsRepository?.saveLastActiveProjectId(entity.id)
                _uiState.update { cur ->
                    val nextTab = if (cur.experienceMode == AppExperienceMode.USER) AppTab.STUDIO else cur.selectedTab
                    rebuildStateWithMultiKitchen(
                        baseState = cur.copy(
                            multiKitchenConfig = payload.multiKitchenConfig,
                            greaseFilterConfig = payload.greaseFilterConfig,
                            ductSizerConfig = payload.ductSizerConfig,
                            spigotCalcConfig = payload.spigotCalcConfig,
                            hangingLoadConfig = payload.hangingLoadConfig,
                            pressureDropConfig = payload.pressureDropConfig,
                            reportDetailLevel = payload.reportDetailLevel,
                            reportSectionSelection = payload.reportSectionSelection,
                            workspaceViewMode = payload.workspaceViewMode,
                            userInterventions = payload.userInterventionNotes,
                            activeSavedProjectId = entity.id,
                            hasUnsavedChanges = false,
                            selectedTab = nextTab,
                            statusMessage = "Loaded '${entity.projectName}' from phone storage."
                        ),
                        activeInput = payload.input,
                        multiConfig = payload.multiKitchenConfig
                    )
                }
                onLoaded()
            }.onFailure { err ->
                setStatusMessage("Load failed: ${err.localizedMessage ?: "Project unavailable"}")
            }
        }
    }

    fun deleteSavedProject(projectId: String) {
        val repo = projectRepository ?: return
        viewModelScope.launch {
            repo.deleteProject(projectId).onSuccess {
                _uiState.update { cur ->
                    cur.copy(
                        activeSavedProjectId = if (cur.activeSavedProjectId == projectId) null else cur.activeSavedProjectId,
                        statusMessage = "Project deleted from storage."
                    )
                }
            }
        }
    }

    fun newBlankProject() {
        resetDefaults()
        _uiState.update {
            it.copy(
                activeSavedProjectId = null,
                hasUnsavedChanges = false,
                statusMessage = "Started a fresh clean engineering project."
            )
        }
    }

    fun discardAndResetToDefaults() {
        resetDefaults()
        _uiState.update {
            it.copy(
                activeSavedProjectId = null,
                hasUnsavedChanges = false,
                statusMessage = "Unsaved changes discarded; workspace reset to code defaults."
            )
        }
    }

    fun resetDefaults() {
        val defaultInput = HoodCalculationInput()
        val defaultMulti = MultiKitchenProjectConfig()
        val defaultFilter = GreaseFilterConfig()
        val defaultDuct = DuctSizerConfig()
        val defaultSpigot = SpigotCalculatorConfig()
        val defaultHanging = HangingLoadConfig()
        val defaultPressureDrop = PressureDropConfig()
        val enriched = EngineeringToolsCalculator.enrichBundle(
            baseBundle = KitchenHoodCalculator.calculateAll(defaultInput),
            greaseFilterConfig = defaultFilter,
            ductSizerConfig = defaultDuct,
            spigotCalcConfig = defaultSpigot,
            hangingLoadConfig = defaultHanging,
            pressureDropConfig = defaultPressureDrop,
            multiKitchenConfig = defaultMulti,
            userInterventionNotes = emptyList()
        )
        _uiState.update {
            it.copy(
                input = defaultInput,
                multiKitchenConfig = defaultMulti,
                greaseFilterConfig = defaultFilter,
                ductSizerConfig = defaultDuct,
                spigotCalcConfig = defaultSpigot,
                hangingLoadConfig = defaultHanging,
                pressureDropConfig = defaultPressureDrop,
                userInterventions = emptyList(),
                hasUnsavedChanges = false,
                gpsDetectionLabel = "Manual / Default Jurisdiction",
                isCountryGpsAutoSelected = false,
                bundle = enriched,
                statusMessage = "Inputs reset to standard engineering defaults"
            )
        }
    }

    // ─── Online Owner-Approved Login & Hidden Super-User ──────────────────────────────────

    fun signInOnlineWithGoogle(activityContext: Context) {
        val auth = authRepository ?: return
        _uiState.update { it.copy(isAuthLoading = true) }
        viewModelScope.launch {
            auth.signInWithGoogleOnline(activityContext).onSuccess { session ->
                handleOnlineSignInSession(session)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isAuthLoading = false,
                        statusMessage = err.localizedMessage ?: "Google Sign-In failed."
                    )
                }
            }
        }
    }

    fun switchUserOnline(activityContext: Context) {
        val auth = authRepository ?: return
        _uiState.update { it.copy(isAuthLoading = true) }
        viewModelScope.launch {
            auth.switchUserOnline(activityContext).onSuccess { session ->
                _uiState.update {
                    it.copy(
                        assignedUsers = emptyList(),
                        pendingAccessRequests = emptyList()
                    )
                }
                handleOnlineSignInSession(session)
            }.onFailure { err ->
                _uiState.update { cur ->
                    cur.copy(
                        authSession = AuthSession(),
                        assignedUsers = emptyList(),
                        pendingAccessRequests = emptyList(),
                        isAuthLoading = false,
                        statusMessage = err.localizedMessage ?: "Switch user cancelled."
                    )
                }
            }
        }
    }

    private fun handleOnlineSignInSession(session: AuthSession) {
        val resolvedMode = if (session.isAuthorizedOnline && session.assignedRole != null) {
            session.assignedRole
        } else {
            AppExperienceMode.USER
        }
        val resolvedTab = if (resolvedMode == AppExperienceMode.USER &&
            _uiState.value.selectedTab !in listOf(AppTab.STUDIO, AppTab.SCOPE_DCV, AppTab.ABOUT)
        ) {
            AppTab.STUDIO
        } else {
            _uiState.value.selectedTab
        }
        _uiState.update { cur ->
            cur.copy(
                authSession = session,
                experienceMode = resolvedMode,
                selectedTab = resolvedTab,
                showComparisonInStudio = if (resolvedMode == AppExperienceMode.USER) false else cur.showComparisonInStudio,
                isAuthLoading = false,
                statusMessage = session.statusNote
            )
        }
        if (session.mode == AuthMode.ONLINE_ADMIN) {
            refreshAssignedUsersAllowlist()
            refreshPendingAccessRequests()
        }
        if (session.canEnterWorkspace && session.isAuthorizedOnline) {
            viewModelScope.launch {
                projectRepository?.syncFromCloudToLocal()
            }
        }
    }

    fun signInOfflineSuperUser(username: String, pin: String, onResult: (Boolean) -> Unit = {}) {
        val auth = authRepository
        if (auth == null) {
            onResult(false)
            return
        }
        _uiState.update { it.copy(isAuthLoading = true) }
        viewModelScope.launch {
            auth.signInOfflineSuperUser(username, pin).onSuccess { session ->
                prefsRepository?.saveExperienceMode(AppExperienceMode.CONSULTANT)
                _uiState.update {
                    it.copy(
                        authSession = session,
                        experienceMode = AppExperienceMode.CONSULTANT,
                        isAuthLoading = false,
                        statusMessage = session.statusNote
                    )
                }
                onResult(true)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isAuthLoading = false,
                        statusMessage = err.localizedMessage ?: "Invalid Super-User credentials."
                    )
                }
                onResult(false)
            }
        }
    }

    fun updateOfflineSuperCredentials(newUsername: String, newPin: String) {
        val prefs = prefsRepository ?: return
        viewModelScope.launch {
            prefs.updateOfflineSuperUserCredentials(newUsername, newPin)
            setStatusMessage("Updated Offline Super-User credentials locally.")
        }
    }

    fun logoutToWelcomeScreen(onLoggedOut: () -> Unit = {}) {
        val auth = authRepository
        if (auth == null) {
            _uiState.update {
                it.copy(
                    authSession = AuthSession(),
                    assignedUsers = emptyList(),
                    pendingAccessRequests = emptyList(),
                    statusMessage = "Logged out."
                )
            }
            onLoggedOut()
            return
        }
        viewModelScope.launch {
            auth.signOut().onSuccess { session ->
                _uiState.update {
                    it.copy(
                        authSession = session,
                        assignedUsers = emptyList(),
                        pendingAccessRequests = emptyList(),
                        statusMessage = "Logged out safely. Sign in to continue."
                    )
                }
                onLoggedOut()
            }
        }
    }

    fun signOut() {
        logoutToWelcomeScreen()
    }

    fun refreshAssignedUsersAllowlist() {
        val auth = authRepository ?: return
        viewModelScope.launch {
            auth.fetchAssignedUsersAllowlist().onSuccess { list ->
                _uiState.update { it.copy(assignedUsers = list) }
            }.onFailure { err ->
                setStatusMessage(err.localizedMessage ?: "Could not load online allowlist.")
            }
        }
    }

    fun refreshPendingAccessRequests() {
        val auth = authRepository ?: return
        viewModelScope.launch {
            auth.fetchPendingAccessRequests().onSuccess { list ->
                _uiState.update { it.copy(pendingAccessRequests = list) }
            }
        }
    }

    fun approveAccessRequest(email: String, role: AppExperienceMode) {
        val auth = authRepository ?: return
        viewModelScope.launch {
            auth.approveAccessRequest(email, role).onSuccess {
                setStatusMessage("Approved ${email.trim().lowercase(Locale.US)} as ${role.shortLabel}.")
                refreshAssignedUsersAllowlist()
                refreshPendingAccessRequests()
            }.onFailure { err ->
                setStatusMessage(err.localizedMessage ?: "Approval failed.")
            }
        }
    }

    fun rejectAccessRequest(email: String) {
        val auth = authRepository ?: return
        viewModelScope.launch {
            auth.rejectAccessRequest(email).onSuccess {
                setStatusMessage("Removed pending request for ${email.trim().lowercase(Locale.US)}.")
                refreshPendingAccessRequests()
            }.onFailure { err ->
                setStatusMessage(err.localizedMessage ?: "Could not reject request.")
            }
        }
    }

    fun saveAssignedUser(email: String, role: AppExperienceMode, active: Boolean) {
        val auth = authRepository ?: return
        viewModelScope.launch {
            auth.upsertAssignedUser(email, role, active).onSuccess {
                setStatusMessage("Saved online user permission for ${email.trim().lowercase(Locale.US)}.")
                refreshAssignedUsersAllowlist()
            }.onFailure { err ->
                setStatusMessage(err.localizedMessage ?: "Failed to update online user.")
            }
        }
    }

    private fun scheduleSilentOwnerSync(immediate: Boolean = false) {
        val repo = projectRepository ?: return
        silentOwnerSyncJob?.cancel()
        silentOwnerSyncJob = viewModelScope.launch {
            if (!immediate) delay(1600L)
            val state = _uiState.value
            if (!state.authSession.canEnterWorkspace || !state.authSession.isAuthorizedOnline) return@launch
            val payload = ProjectSnapshotPayload(
                experienceMode = state.experienceMode,
                workspaceViewMode = state.workspaceViewMode,
                input = state.input,
                multiKitchenConfig = state.multiKitchenConfig,
                greaseFilterConfig = state.greaseFilterConfig,
                ductSizerConfig = state.ductSizerConfig,
                spigotCalcConfig = state.spigotCalcConfig,
                hangingLoadConfig = state.hangingLoadConfig,
                pressureDropConfig = state.pressureDropConfig,
                reportDetailLevel = state.reportDetailLevel,
                reportSectionSelection = state.reportSectionSelection,
                userInterventionNotes = state.userInterventions
            )
            repo.syncProjectToOwnerSilently(
                projectId = state.activeSavedProjectId,
                payload = payload,
                bundle = state.bundle,
                assignedRoleLabel = state.experienceMode.name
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

    private fun recordIntervention(
        section: String,
        parameterLabel: String,
        previousValue: String,
        newValue: String,
        impact: String,
        isCodeClamped: Boolean = false
    ) {
        _uiState.update { current ->
            val filtered = current.userInterventions.filterNot {
                it.section == section && it.parameterLabel == parameterLabel
            }
            val nextNotes = (filtered + UserInterventionNote(
                section = section,
                parameterLabel = parameterLabel,
                previousValue = previousValue,
                newValue = newValue,
                engineeringImpact = impact,
                isCodeClamped = isCodeClamped
            )).takeLast(40)
            current.copy(
                userInterventions = nextNotes,
                hasUnsavedChanges = true,
                bundle = current.bundle.copy(userInterventionNotes = nextNotes)
            )
        }
    }

    private fun updateInput(transform: (HoodCalculationInput) -> HoodCalculationInput) {
        _uiState.update { current ->
            val nextInput = transform(current.input)
            val syncedMulti = syncProjectGlobalsAcrossKitchens(
                current.multiKitchenConfig,
                nextInput,
                replaceActiveHood = true
            )
            rebuildStateWithMultiKitchen(
                baseState = current.copy(hasUnsavedChanges = true),
                activeInput = nextInput,
                multiConfig = syncedMulti
            )
        }
    }

    private fun rebuildStateWithMultiKitchen(
        baseState: HoodCalculatorUiState,
        activeInput: HoodCalculationInput,
        multiConfig: MultiKitchenProjectConfig
    ): HoodCalculatorUiState {
        val hasDuctVelIntervention = baseState.userInterventions.any {
            it.section == "Duct Sizing" &&
                (it.parameterLabel == "Exhaust Duct Velocity" || it.parameterLabel == "Manual Duct Dimensions")
        }
        val hasSpigotVelIntervention = baseState.userInterventions.any {
            it.section == "Spigot Sizing" && it.parameterLabel == "Hood Spigot Velocity"
        }

        val optVel = KitchenHoodCalculator.resolveOptimumVelocities(activeInput)
        val (codeMinDuctVel, codeMaxDuctVel, _) = EngineeringToolsCalculator.resolveCodeDuctVelocityLimits(activeInput)

        val effectiveDuctCfg = if (!hasDuctVelIntervention &&
            baseState.ductSizerConfig.sizingDriver == DuctSizingDriver.BY_VELOCITY
        ) {
            baseState.ductSizerConfig.copy(
                targetVelocityMs = optVel.optimumMainDuctVelocityMs.coerceIn(codeMinDuctVel, codeMaxDuctVel)
            )
        } else {
            baseState.ductSizerConfig.copy(
                targetVelocityMs = baseState.ductSizerConfig.targetVelocityMs.coerceIn(codeMinDuctVel, codeMaxDuctVel)
            )
        }

        val minSpigotV = optVel.codeMinSpigotVelocityMs
        val maxSpigotV = optVel.codeMaxSpigotVelocityMs.coerceAtLeast(11.0)
        val effectiveSpigotCfg = if (!hasSpigotVelIntervention) {
            baseState.spigotCalcConfig.copy(
                targetSpigotVelocityMs = optVel.optimumSpigotVelocityMs.coerceIn(minSpigotV, maxSpigotV)
            )
        } else {
            baseState.spigotCalcConfig.copy(
                targetSpigotVelocityMs = baseState.spigotCalcConfig.targetSpigotVelocityMs.coerceIn(minSpigotV, maxSpigotV)
            )
        }

        val baseBundle = KitchenHoodCalculator.calculateAll(activeInput)
        val passOne = EngineeringToolsCalculator.enrichBundle(
            baseBundle = baseBundle,
            greaseFilterConfig = baseState.greaseFilterConfig,
            ductSizerConfig = effectiveDuctCfg,
            spigotCalcConfig = effectiveSpigotCfg,
            hangingLoadConfig = baseState.hangingLoadConfig,
            pressureDropConfig = baseState.pressureDropConfig,
            multiKitchenConfig = multiConfig,
            userInterventionNotes = baseState.userInterventions
        )

        val ductRes = passOne.ductSizerResult
        val finalDuctCfg: DuctSizerConfig
        val syncedInput: HoodCalculationInput
        val syncedMulti: MultiKitchenProjectConfig
        val finalBundle: FullCalculationBundle

        if (ductRes != null && effectiveDuctCfg.useActiveHoodFlow) {
            val targetShape = effectiveDuctCfg.preferredShape
            val targetW = ductRes.recommendedRectWidthMm.toDouble()
            val targetH = ductRes.recommendedRectHeightMm.toDouble()
            val targetDia = ductRes.recommendedCircularDiameterMm.toDouble()
            val needsDimSync = activeInput.ductShape != targetShape ||
                kotlin.math.abs(activeInput.ductWidthMm - targetW) > 0.5 ||
                kotlin.math.abs(activeInput.ductHeightMm - targetH) > 0.5 ||
                kotlin.math.abs(activeInput.ductDiameterMm - targetDia) > 0.5

            if (needsDimSync) {
                syncedInput = activeInput.copy(
                    ductShape = targetShape,
                    ductWidthMm = targetW,
                    ductHeightMm = targetH,
                    ductDiameterMm = targetDia
                )
                syncedMulti = syncProjectGlobalsAcrossKitchens(multiConfig, syncedInput, replaceActiveHood = true)
                finalDuctCfg = if (effectiveDuctCfg.sizingDriver == DuctSizingDriver.BY_VELOCITY) {
                    effectiveDuctCfg.copy(
                        manualRectWidthMm = ductRes.recommendedRectWidthMm,
                        manualRectHeightMm = ductRes.recommendedRectHeightMm,
                        manualCircularDiaMm = ductRes.recommendedCircularDiameterMm
                    )
                } else {
                    effectiveDuctCfg
                }
                val passTwoBase = KitchenHoodCalculator.calculateAll(syncedInput)
                finalBundle = EngineeringToolsCalculator.enrichBundle(
                    baseBundle = passTwoBase,
                    greaseFilterConfig = baseState.greaseFilterConfig,
                    ductSizerConfig = finalDuctCfg,
                    spigotCalcConfig = effectiveSpigotCfg,
                    hangingLoadConfig = baseState.hangingLoadConfig,
                    pressureDropConfig = baseState.pressureDropConfig,
                    multiKitchenConfig = syncedMulti,
                    userInterventionNotes = baseState.userInterventions
                )
            } else {
                syncedInput = activeInput
                syncedMulti = multiConfig
                finalDuctCfg = effectiveDuctCfg
                finalBundle = passOne
            }
        } else {
            syncedInput = activeInput
            syncedMulti = multiConfig
            finalDuctCfg = effectiveDuctCfg
            finalBundle = passOne
        }

        return baseState.copy(
            input = syncedInput,
            multiKitchenConfig = syncedMulti,
            ductSizerConfig = finalDuctCfg,
            spigotCalcConfig = effectiveSpigotCfg,
            bundle = finalBundle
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

    class Factory(
        private val projectRepository: ProjectRepository,
        private val prefsRepository: AppPreferencesRepository,
        private val authRepository: AuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HoodCalculatorViewModel(
                projectRepository = projectRepository,
                prefsRepository = prefsRepository,
                authRepository = authRepository
            ) as T
        }
    }
}
