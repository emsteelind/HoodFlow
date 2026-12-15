package com.example.data.local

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
import com.example.domain.Dw172EquipmentCategory
import com.example.domain.FacilitySector
import com.example.domain.FahuSupplyArchitecture
import com.example.domain.FuelType
import com.example.domain.GreaseFilterConfig
import com.example.domain.HangingLoadConfig
import com.example.domain.HoodCalculationInput
import com.example.domain.HoodOpenSidesMethod
import com.example.domain.HoodTreatmentOption
import com.example.domain.HoodType
import com.example.domain.KitchenAppliance
import com.example.domain.KitchenHoodSlot
import com.example.domain.KitchenLayoutType
import com.example.domain.KitchenUnitSpec
import com.example.domain.MultiKitchenProjectConfig
import com.example.domain.PcuFanType
import com.example.domain.PcuInput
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
import org.json.JSONArray
import org.json.JSONObject

data class ProjectSnapshotPayload(
    val experienceMode: AppExperienceMode = AppExperienceMode.CONSULTANT,
    val workspaceViewMode: WorkspaceViewMode = WorkspaceViewMode.SCROLL_DOWN,
    val input: HoodCalculationInput = HoodCalculationInput(),
    val multiKitchenConfig: MultiKitchenProjectConfig = MultiKitchenProjectConfig(),
    val greaseFilterConfig: GreaseFilterConfig = GreaseFilterConfig(),
    val ductSizerConfig: DuctSizerConfig = DuctSizerConfig(),
    val spigotCalcConfig: SpigotCalculatorConfig = SpigotCalculatorConfig(),
    val hangingLoadConfig: HangingLoadConfig = HangingLoadConfig(),
    val pressureDropConfig: PressureDropConfig = PressureDropConfig(),
    val reportDetailLevel: ReportDetailLevel = ReportDetailLevel.DETAILED,
    val reportSectionSelection: ReportSectionSelection = ReportSectionSelection(),
    val userInterventionNotes: List<UserInterventionNote> = emptyList()
)

object ProjectSnapshotMapper {

    fun toJson(payload: ProjectSnapshotPayload): String {
        val root = JSONObject()
        root.put("schemaVersion", 2)
        root.put("experienceMode", payload.experienceMode.name)
        root.put("workspaceViewMode", payload.workspaceViewMode.name)
        root.put("input", encodeInput(payload.input))
        root.put("multiKitchenConfig", encodeMultiKitchen(payload.multiKitchenConfig))
        root.put("greaseFilterConfig", encodeGreaseFilter(payload.greaseFilterConfig))
        root.put("ductSizerConfig", encodeDuctSizer(payload.ductSizerConfig))
        root.put("spigotCalcConfig", encodeSpigotCalc(payload.spigotCalcConfig))
        root.put("hangingLoadConfig", encodeHangingLoad(payload.hangingLoadConfig))
        root.put("pressureDropConfig", encodePressureDrop(payload.pressureDropConfig))
        root.put("reportDetailLevel", payload.reportDetailLevel.name)
        root.put("reportSectionSelection", encodeReportSelection(payload.reportSectionSelection))
        val notesArr = JSONArray()
        payload.userInterventionNotes.forEach { notesArr.put(encodeIntervention(it)) }
        root.put("userInterventionNotes", notesArr)
        return root.toString()
    }

    fun fromJson(json: String): ProjectSnapshotPayload {
        val root = JSONObject(json)
        val def = ProjectSnapshotPayload()
        return ProjectSnapshotPayload(
            experienceMode = enumOrDefault(root.optString("experienceMode"), def.experienceMode),
            workspaceViewMode = enumOrDefault(root.optString("workspaceViewMode"), def.workspaceViewMode),
            input = root.optJSONObject("input")?.let { decodeInput(it) } ?: def.input,
            multiKitchenConfig = root.optJSONObject("multiKitchenConfig")?.let { decodeMultiKitchen(it) }
                ?: def.multiKitchenConfig,
            greaseFilterConfig = root.optJSONObject("greaseFilterConfig")?.let { decodeGreaseFilter(it) }
                ?: def.greaseFilterConfig,
            ductSizerConfig = root.optJSONObject("ductSizerConfig")?.let { decodeDuctSizer(it) }
                ?: def.ductSizerConfig,
            spigotCalcConfig = root.optJSONObject("spigotCalcConfig")?.let { decodeSpigotCalc(it) }
                ?: def.spigotCalcConfig,
            hangingLoadConfig = root.optJSONObject("hangingLoadConfig")?.let { decodeHangingLoad(it) }
                ?: def.hangingLoadConfig,
            pressureDropConfig = root.optJSONObject("pressureDropConfig")?.let { decodePressureDrop(it) }
                ?: def.pressureDropConfig,
            reportDetailLevel = enumOrDefault(root.optString("reportDetailLevel"), def.reportDetailLevel),
            reportSectionSelection = root.optJSONObject("reportSectionSelection")?.let { decodeReportSelection(it) }
                ?: def.reportSectionSelection,
            userInterventionNotes = decodeInterventions(root.optJSONArray("userInterventionNotes"))
        )
    }

    private fun encodeInput(input: HoodCalculationInput): JSONObject = JSONObject().apply {
        put("facilitySector", input.facilitySector.name)
        put("projectName", input.projectName)
        put("hoodPositionNumber", input.hoodPositionNumber)
        put("hoodTag", input.hoodTag)
        put("engineerName", input.engineerName)
        put("clientName", input.clientName)
        put("consultantName", input.consultantName)
        put("equipmentContractorName", input.equipmentContractorName)
        put("projectNotes", input.projectNotes)
        put("selectedCountry", input.selectedCountry.name)
        put("selectedStandard", input.selectedStandard.name)
        put("hoodType", input.hoodType.name)
        put("openSidesMethod", input.openSidesMethod.name)
        put("duty", input.duty.name)
        put("fuelType", input.fuelType.name)
        put("kitchenLayout", input.kitchenLayout.name)
        put("supplyDeliveryMethod", input.supplyDeliveryMethod.name)
        put("supplyThroughHood", input.supplyThroughHood)
        put("treatmentOption", input.treatmentOption.name)
        put("autoSizeHoodFromEquipment", input.autoSizeHoodFromEquipment)
        put("hoodLengthM", input.hoodLengthM)
        put("hoodDepthM", input.hoodDepthM)
        put("hoodBodyHeightMm", input.hoodBodyHeightMm)
        put("rcpCeilingHeightM", input.rcpCeilingHeightM)
        put("ventilatedCeilingHeightM", input.ventilatedCeilingHeightM)
        put("clearanceHeightM", input.clearanceHeightM)
        put("overhangM", input.overhangM)
        put("useApplianceSchedule", input.useApplianceSchedule)
        val appArr = JSONArray()
        input.appliances.forEach { appArr.put(encodeAppliance(it)) }
        put("appliances", appArr)
        put("manualTotalKw", input.manualTotalKw)
        put("simultaneityFactor", input.simultaneityFactor)
        put("ductShape", input.ductShape.name)
        put("ductWidthMm", input.ductWidthMm)
        put("ductHeightMm", input.ductHeightMm)
        put("ductDiameterMm", input.ductDiameterMm)
        put("makeUpAirRatio", input.makeUpAirRatio)
        put("dcvEnabled", input.dcvEnabled)
        put("dcvTechnology", input.dcvTechnology.name)
        put("dcvIdleTurndownRatio", input.dcvIdleTurndownRatio)
        put("dcvPeakOperatingShare", input.dcvPeakOperatingShare)
        put("pcuInput", encodePcu(input.pcuInput))
        put("unitSystem", input.unitSystem.name)
    }

    private fun decodeInput(obj: JSONObject): HoodCalculationInput {
        val d = HoodCalculationInput()
        val appArray = obj.optJSONArray("appliances")
        val apps = if (appArray != null) {
            (0 until appArray.length()).map { decodeAppliance(appArray.getJSONObject(it)) }
        } else {
            d.appliances
        }
        return HoodCalculationInput(
            facilitySector = enumOrDefault(obj.optString("facilitySector"), d.facilitySector),
            projectName = obj.optString("projectName", d.projectName),
            hoodPositionNumber = obj.optString("hoodPositionNumber", d.hoodPositionNumber),
            hoodTag = obj.optString("hoodTag", d.hoodTag),
            engineerName = obj.optString("engineerName", d.engineerName),
            clientName = obj.optString("clientName", d.clientName),
            consultantName = obj.optString("consultantName", d.consultantName),
            equipmentContractorName = obj.optString("equipmentContractorName", d.equipmentContractorName),
            projectNotes = obj.optString("projectNotes", d.projectNotes),
            selectedCountry = enumOrDefault(obj.optString("selectedCountry"), d.selectedCountry),
            selectedStandard = enumOrDefault(obj.optString("selectedStandard"), d.selectedStandard),
            hoodType = enumOrDefault(obj.optString("hoodType"), d.hoodType),
            openSidesMethod = enumOrDefault(obj.optString("openSidesMethod"), d.openSidesMethod),
            duty = enumOrDefault(obj.optString("duty"), d.duty),
            fuelType = enumOrDefault(obj.optString("fuelType"), d.fuelType),
            kitchenLayout = enumOrDefault(obj.optString("kitchenLayout"), d.kitchenLayout),
            supplyDeliveryMethod = enumOrDefault(obj.optString("supplyDeliveryMethod"), d.supplyDeliveryMethod),
            supplyThroughHood = obj.optBoolean("supplyThroughHood", d.supplyThroughHood),
            treatmentOption = enumOrDefault(obj.optString("treatmentOption"), d.treatmentOption),
            autoSizeHoodFromEquipment = obj.optBoolean("autoSizeHoodFromEquipment", d.autoSizeHoodFromEquipment),
            hoodLengthM = obj.optDouble("hoodLengthM", d.hoodLengthM),
            hoodDepthM = obj.optDouble("hoodDepthM", d.hoodDepthM),
            hoodBodyHeightMm = obj.optInt("hoodBodyHeightMm", d.hoodBodyHeightMm),
            rcpCeilingHeightM = obj.optDouble("rcpCeilingHeightM", d.rcpCeilingHeightM),
            ventilatedCeilingHeightM = obj.optDouble("ventilatedCeilingHeightM", d.ventilatedCeilingHeightM),
            clearanceHeightM = obj.optDouble("clearanceHeightM", d.clearanceHeightM),
            overhangM = obj.optDouble("overhangM", d.overhangM),
            useApplianceSchedule = obj.optBoolean("useApplianceSchedule", d.useApplianceSchedule),
            appliances = apps,
            manualTotalKw = obj.optDouble("manualTotalKw", d.manualTotalKw),
            simultaneityFactor = obj.optDouble("simultaneityFactor", d.simultaneityFactor),
            ductShape = enumOrDefault(obj.optString("ductShape"), d.ductShape),
            ductWidthMm = obj.optDouble("ductWidthMm", d.ductWidthMm),
            ductHeightMm = obj.optDouble("ductHeightMm", d.ductHeightMm),
            ductDiameterMm = obj.optDouble("ductDiameterMm", d.ductDiameterMm),
            makeUpAirRatio = obj.optDouble("makeUpAirRatio", d.makeUpAirRatio),
            dcvEnabled = obj.optBoolean("dcvEnabled", d.dcvEnabled),
            dcvTechnology = enumOrDefault(obj.optString("dcvTechnology"), d.dcvTechnology),
            dcvIdleTurndownRatio = obj.optDouble("dcvIdleTurndownRatio", d.dcvIdleTurndownRatio),
            dcvPeakOperatingShare = obj.optDouble("dcvPeakOperatingShare", d.dcvPeakOperatingShare),
            pcuInput = obj.optJSONObject("pcuInput")?.let { decodePcu(it) } ?: d.pcuInput,
            unitSystem = enumOrDefault(obj.optString("unitSystem"), d.unitSystem)
        )
    }

    private fun encodeAppliance(a: KitchenAppliance): JSONObject = JSONObject().apply {
        put("id", a.id)
        put("name", a.name)
        put("powerKw", a.powerKw)
        put("lengthMm", a.lengthMm)
        put("depthMm", a.depthMm)
        put("quantity", a.quantity)
        put("duty", a.duty.name)
        put("category", a.category.name)
        put("fuelType", a.fuelType.name)
        put("dw172ExtractRateM3sPerKw", a.dw172ExtractRateM3sPerKw)
        put("airflowCoefficient", a.airflowCoefficient)
        put("originRegionTag", a.originRegionTag)
        put("highPressureSteam", a.highPressureSteam)
        put("equipmentNotes", a.equipmentNotes)
        put("isSteamOrVapourOnly", a.isSteamOrVapourOnly)
        put("isDishwasher", a.isDishwasher)
        put("isSpecialNonDw172Equipment", a.isSpecialNonDw172Equipment)
        put("specialEquipmentGroup", a.specialEquipmentGroup)
        put("dw172StatusBadge", a.dw172StatusBadge)
        put("dw172BasisAnalogue", a.dw172BasisAnalogue)
        val fuels = JSONArray()
        a.supportedFuels.forEach { fuels.put(it.name) }
        put("supportedFuels", fuels)
        a.gasCoeffM3sPerM2?.let { put("gasCoeffM3sPerM2", it) }
        a.electricCoeffM3sPerM2?.let { put("electricCoeffM3sPerM2", it) }
        a.solidFuelCoeffM3sPerM2?.let { put("solidFuelCoeffM3sPerM2", it) }
        put("requiresManufacturerData", a.requiresManufacturerData)
    }

    private fun decodeAppliance(obj: JSONObject): KitchenAppliance {
        val fuelsArr = obj.optJSONArray("supportedFuels")
        val supported = if (fuelsArr != null && fuelsArr.length() > 0) {
            (0 until fuelsArr.length()).map { enumOrDefault(fuelsArr.optString(it), FuelType.GAS) }
        } else {
            listOf(FuelType.GAS, FuelType.ELECTRIC)
        }
        return KitchenAppliance(
            id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
            name = obj.optString("name", "Cooking Appliance"),
            powerKw = obj.optDouble("powerKw", 15.0),
            lengthMm = obj.optDouble("lengthMm", 900.0),
            depthMm = obj.optDouble("depthMm", 850.0),
            quantity = obj.optInt("quantity", 1),
            duty = enumOrDefault(obj.optString("duty"), CookingDuty.MEDIUM),
            category = enumOrDefault(obj.optString("category"), Dw172EquipmentCategory.RANGES_FRYERS),
            fuelType = enumOrDefault(obj.optString("fuelType"), FuelType.GAS),
            dw172ExtractRateM3sPerKw = obj.optDouble("dw172ExtractRateM3sPerKw", 0.025),
            airflowCoefficient = obj.optDouble("airflowCoefficient", 1.0),
            originRegionTag = obj.optString("originRegionTag", "Global / Standard"),
            highPressureSteam = obj.optBoolean("highPressureSteam", false),
            equipmentNotes = obj.optString("equipmentNotes", ""),
            isSteamOrVapourOnly = obj.optBoolean("isSteamOrVapourOnly", false),
            isDishwasher = obj.optBoolean("isDishwasher", false),
            isSpecialNonDw172Equipment = obj.optBoolean("isSpecialNonDw172Equipment", false),
            specialEquipmentGroup = obj.optString("specialEquipmentGroup", "DW/172:2018 Published Schedule"),
            dw172StatusBadge = obj.optString("dw172StatusBadge", "A — Published DW/172 2018"),
            dw172BasisAnalogue = obj.optString("dw172BasisAnalogue", "DW/172 Table 2"),
            supportedFuels = supported,
            gasCoeffM3sPerM2 = if (obj.has("gasCoeffM3sPerM2")) obj.optDouble("gasCoeffM3sPerM2") else null,
            electricCoeffM3sPerM2 = if (obj.has("electricCoeffM3sPerM2")) obj.optDouble("electricCoeffM3sPerM2") else null,
            solidFuelCoeffM3sPerM2 = if (obj.has("solidFuelCoeffM3sPerM2")) obj.optDouble("solidFuelCoeffM3sPerM2") else null,
            requiresManufacturerData = obj.optBoolean("requiresManufacturerData", false)
        )
    }

    private fun encodePcu(p: PcuInput): JSONObject = JSONObject().apply {
        put("numberOfHoodsConnected", p.numberOfHoodsConnected)
        put("autoTotalFlowFromHoods", p.autoTotalFlowFromHoods)
        put("manualTotalFlowM3h", p.manualTotalFlowM3h)
        put("autoCalculateExternalStaticPressure", p.autoCalculateExternalStaticPressure)
        put("ductworkAndDischargeLossPa", p.ductworkAndDischargeLossPa)
        put("manualExternalStaticPressurePa", p.manualExternalStaticPressurePa)
        put("preFilter", p.preFilter.name)
        put("bagFilterEnabled", p.bagFilterEnabled)
        put("uvcFilterEnabled", p.uvcFilterEnabled)
        put("espEnabled", p.espEnabled)
        put("hepaFilterEnabled", p.hepaFilterEnabled)
        put("carbonFilter", p.carbonFilter.name)
        put("fanEnabled", p.fanEnabled)
        put("fanType", p.fanType.name)
        put("vfdEnabled", p.vfdEnabled)
    }

    private fun decodePcu(obj: JSONObject): PcuInput {
        val d = PcuInput()
        return PcuInput(
            numberOfHoodsConnected = obj.optInt("numberOfHoodsConnected", d.numberOfHoodsConnected),
            autoTotalFlowFromHoods = obj.optBoolean("autoTotalFlowFromHoods", d.autoTotalFlowFromHoods),
            manualTotalFlowM3h = obj.optDouble("manualTotalFlowM3h", d.manualTotalFlowM3h),
            autoCalculateExternalStaticPressure = obj.optBoolean(
                "autoCalculateExternalStaticPressure",
                d.autoCalculateExternalStaticPressure
            ),
            ductworkAndDischargeLossPa = obj.optDouble("ductworkAndDischargeLossPa", d.ductworkAndDischargeLossPa),
            manualExternalStaticPressurePa = obj.optDouble(
                "manualExternalStaticPressurePa",
                d.manualExternalStaticPressurePa
            ),
            preFilter = enumOrDefault(obj.optString("preFilter"), d.preFilter),
            bagFilterEnabled = obj.optBoolean("bagFilterEnabled", d.bagFilterEnabled),
            uvcFilterEnabled = obj.optBoolean("uvcFilterEnabled", d.uvcFilterEnabled),
            espEnabled = obj.optBoolean("espEnabled", d.espEnabled),
            hepaFilterEnabled = obj.optBoolean("hepaFilterEnabled", d.hepaFilterEnabled),
            carbonFilter = enumOrDefault(obj.optString("carbonFilter"), d.carbonFilter),
            fanEnabled = obj.optBoolean("fanEnabled", d.fanEnabled),
            fanType = enumOrDefault(obj.optString("fanType"), d.fanType),
            vfdEnabled = obj.optBoolean("vfdEnabled", d.vfdEnabled)
        )
    }

    private fun encodeMultiKitchen(m: MultiKitchenProjectConfig): JSONObject = JSONObject().apply {
        val kArr = JSONArray()
        m.kitchens.forEach { kitchen ->
            val hArr = JSONArray()
            kitchen.hoods.forEach { slot ->
                hArr.put(
                    JSONObject().apply {
                        put("id", slot.id)
                        put("input", encodeInput(slot.input))
                    }
                )
            }
            kArr.put(
                JSONObject().apply {
                    put("id", kitchen.id)
                    put("kitchenName", kitchen.kitchenName)
                    put("floorLabel", kitchen.floorLabel)
                    put("operatingScheduleSharePct", kitchen.operatingScheduleSharePct)
                    put("hoods", hArr)
                }
            )
        }
        put("kitchens", kArr)
        put("activeKitchenId", m.activeKitchenId)
        put("activeHoodId", m.activeHoodId)
        put("fahuArchitecture", m.fahuArchitecture.name)
        put("fahuExternalStaticPa", m.fahuExternalStaticPa)
        put("buildingDiversityFactor", m.buildingDiversityFactor)
        put("fahuHeatRecoveryEnabled", m.fahuHeatRecoveryEnabled)
    }

    private fun decodeMultiKitchen(obj: JSONObject): MultiKitchenProjectConfig {
        val d = MultiKitchenProjectConfig()
        val kArr = obj.optJSONArray("kitchens")
        val kitchens = if (kArr != null && kArr.length() > 0) {
            (0 until kArr.length()).map { idx ->
                val ko = kArr.getJSONObject(idx)
                val hArr = ko.optJSONArray("hoods")
                val hoods = if (hArr != null && hArr.length() > 0) {
                    (0 until hArr.length()).map { hIdx ->
                        val ho = hArr.getJSONObject(hIdx)
                        KitchenHoodSlot(
                            id = ho.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                            input = ho.optJSONObject("input")?.let { decodeInput(it) } ?: HoodCalculationInput()
                        )
                    }
                } else {
                    listOf(KitchenHoodSlot(input = HoodCalculationInput()))
                }
                KitchenUnitSpec(
                    id = ko.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    kitchenName = ko.optString("kitchenName", "Kitchen ${idx + 1}"),
                    floorLabel = ko.optString("floorLabel", "GF"),
                    operatingScheduleSharePct = ko.optInt("operatingScheduleSharePct", 100),
                    hoods = hoods
                )
            }
        } else {
            d.kitchens
        }
        return MultiKitchenProjectConfig(
            kitchens = kitchens,
            activeKitchenId = obj.optString("activeKitchenId", kitchens.first().id),
            activeHoodId = obj.optString("activeHoodId", kitchens.first().hoods.first().id),
            fahuArchitecture = enumOrDefault(obj.optString("fahuArchitecture"), d.fahuArchitecture),
            fahuExternalStaticPa = obj.optInt("fahuExternalStaticPa", d.fahuExternalStaticPa),
            buildingDiversityFactor = obj.optDouble("buildingDiversityFactor", d.buildingDiversityFactor),
            fahuHeatRecoveryEnabled = obj.optBoolean("fahuHeatRecoveryEnabled", d.fahuHeatRecoveryEnabled)
        )
    }

    private fun encodeGreaseFilter(g: GreaseFilterConfig): JSONObject = JSONObject().apply {
        put("filterType", g.filterType.name)
        put("moduleWidthMm", g.moduleWidthMm)
        put("moduleHeightMm", g.moduleHeightMm)
        put("dirtyLoadingPercent", g.dirtyLoadingPercent)
        g.manualModuleCountOverride?.let { put("manualModuleCountOverride", it) }
    }

    private fun decodeGreaseFilter(obj: JSONObject): GreaseFilterConfig {
        val d = GreaseFilterConfig()
        return GreaseFilterConfig(
            filterType = enumOrDefault(obj.optString("filterType"), d.filterType),
            moduleWidthMm = obj.optInt("moduleWidthMm", d.moduleWidthMm),
            moduleHeightMm = obj.optInt("moduleHeightMm", d.moduleHeightMm),
            dirtyLoadingPercent = obj.optInt("dirtyLoadingPercent", d.dirtyLoadingPercent),
            manualModuleCountOverride = if (obj.has("manualModuleCountOverride")) {
                obj.optInt("manualModuleCountOverride")
            } else {
                null
            }
        )
    }

    private fun encodeDuctSizer(c: DuctSizerConfig): JSONObject = JSONObject().apply {
        put("useActiveHoodFlow", c.useActiveHoodFlow)
        put("customAirflowM3h", c.customAirflowM3h)
        put("targetVelocityMs", c.targetVelocityMs)
        put("preferredShape", c.preferredShape.name)
        put("maxRectHeightMm", c.maxRectHeightMm)
        put("straightDuctRunM", c.straightDuctRunM)
        put("equivalentFittingsCount", c.equivalentFittingsCount)
        put("sizingDriver", c.sizingDriver.name)
        put("manualRectWidthMm", c.manualRectWidthMm)
        put("manualRectHeightMm", c.manualRectHeightMm)
        put("manualCircularDiaMm", c.manualCircularDiaMm)
    }

    private fun decodeDuctSizer(obj: JSONObject): DuctSizerConfig {
        val d = DuctSizerConfig()
        return DuctSizerConfig(
            useActiveHoodFlow = obj.optBoolean("useActiveHoodFlow", d.useActiveHoodFlow),
            customAirflowM3h = obj.optDouble("customAirflowM3h", d.customAirflowM3h),
            targetVelocityMs = obj.optDouble("targetVelocityMs", d.targetVelocityMs),
            preferredShape = enumOrDefault(obj.optString("preferredShape"), d.preferredShape),
            maxRectHeightMm = obj.optInt("maxRectHeightMm", d.maxRectHeightMm),
            straightDuctRunM = obj.optDouble("straightDuctRunM", d.straightDuctRunM),
            equivalentFittingsCount = obj.optInt("equivalentFittingsCount", d.equivalentFittingsCount),
            sizingDriver = enumOrDefault(obj.optString("sizingDriver"), d.sizingDriver),
            manualRectWidthMm = obj.optInt("manualRectWidthMm", d.manualRectWidthMm),
            manualRectHeightMm = obj.optInt("manualRectHeightMm", d.manualRectHeightMm),
            manualCircularDiaMm = obj.optInt("manualCircularDiaMm", d.manualCircularDiaMm)
        )
    }

    private fun encodeSpigotCalc(s: SpigotCalculatorConfig): JSONObject = JSONObject().apply {
        put("useActiveHoodFlow", s.useActiveHoodFlow)
        put("customAirflowM3h", s.customAirflowM3h)
        put("manualSpigotCount", s.manualSpigotCount)
        put("targetSpigotVelocityMs", s.targetSpigotVelocityMs)
    }

    private fun decodeSpigotCalc(obj: JSONObject): SpigotCalculatorConfig {
        val d = SpigotCalculatorConfig()
        return SpigotCalculatorConfig(
            useActiveHoodFlow = obj.optBoolean("useActiveHoodFlow", d.useActiveHoodFlow),
            customAirflowM3h = obj.optDouble("customAirflowM3h", d.customAirflowM3h),
            manualSpigotCount = obj.optInt("manualSpigotCount", d.manualSpigotCount),
            targetSpigotVelocityMs = obj.optDouble("targetSpigotVelocityMs", d.targetSpigotVelocityMs)
        )
    }

    private fun encodeHangingLoad(h: HangingLoadConfig): JSONObject = JSONObject().apply {
        put("seismicZone", h.seismicZone.name)
        put("stainlessGaugeMm", h.stainlessGaugeMm)
        put("dropRodLengthMm", h.dropRodLengthMm)
        put("dropRodSize", h.dropRodSize.name)
        put("manualHangingPointCount", h.manualHangingPointCount)
    }

    private fun decodeHangingLoad(obj: JSONObject): HangingLoadConfig {
        val d = HangingLoadConfig()
        return HangingLoadConfig(
            seismicZone = enumOrDefault(obj.optString("seismicZone"), d.seismicZone),
            stainlessGaugeMm = obj.optDouble("stainlessGaugeMm", d.stainlessGaugeMm),
            dropRodLengthMm = obj.optInt("dropRodLengthMm", d.dropRodLengthMm),
            dropRodSize = enumOrDefault(obj.optString("dropRodSize"), d.dropRodSize),
            manualHangingPointCount = obj.optInt("manualHangingPointCount", d.manualHangingPointCount)
        )
    }

    private fun encodePressureDrop(p: PressureDropConfig): JSONObject = JSONObject().apply {
        put("useActiveHoodAndDuct", p.useActiveHoodAndDuct)
        put("customFlowM3h", p.customFlowM3h)
        put("ductMaterial", p.ductMaterial.name)
        put("exhaustGasTempC", p.exhaustGasTempC)
        put("straightDuctLengthM", p.straightDuctLengthM)
        put("elbows90Count", p.elbows90Count)
        put("elbows45Count", p.elbows45Count)
        put("teesOrBranchesCount", p.teesOrBranchesCount)
        put("transitionsCount", p.transitionsCount)
        put("volumeDampersCount", p.volumeDampersCount)
        put("terminationType", p.terminationType.name)
        put("includeHoodAndFilterDp", p.includeHoodAndFilterDp)
        put("includePcuStagesDp", p.includePcuStagesDp)
        put("safetyMarginPct", p.safetyMarginPct)
    }

    private fun decodePressureDrop(obj: JSONObject): PressureDropConfig {
        val d = PressureDropConfig()
        return PressureDropConfig(
            useActiveHoodAndDuct = obj.optBoolean("useActiveHoodAndDuct", d.useActiveHoodAndDuct),
            customFlowM3h = obj.optDouble("customFlowM3h", d.customFlowM3h),
            ductMaterial = enumOrDefault(obj.optString("ductMaterial"), d.ductMaterial),
            exhaustGasTempC = obj.optInt("exhaustGasTempC", d.exhaustGasTempC),
            straightDuctLengthM = obj.optDouble("straightDuctLengthM", d.straightDuctLengthM),
            elbows90Count = obj.optInt("elbows90Count", d.elbows90Count),
            elbows45Count = obj.optInt("elbows45Count", d.elbows45Count),
            teesOrBranchesCount = obj.optInt("teesOrBranchesCount", d.teesOrBranchesCount),
            transitionsCount = obj.optInt("transitionsCount", d.transitionsCount),
            volumeDampersCount = obj.optInt("volumeDampersCount", d.volumeDampersCount),
            terminationType = enumOrDefault(obj.optString("terminationType"), d.terminationType),
            includeHoodAndFilterDp = obj.optBoolean("includeHoodAndFilterDp", d.includeHoodAndFilterDp),
            includePcuStagesDp = obj.optBoolean("includePcuStagesDp", d.includePcuStagesDp),
            safetyMarginPct = obj.optInt("safetyMarginPct", d.safetyMarginPct)
        )
    }

    private fun encodeReportSelection(r: ReportSectionSelection): JSONObject = JSONObject().apply {
        put("includeProjectInfo", r.includeProjectInfo)
        put("includeKitchenSchedule", r.includeKitchenSchedule)
        put("includeEquipmentAndDiagram", r.includeEquipmentAndDiagram)
        put("includeFacilityCompliance", r.includeFacilityCompliance)
        put("includeCrossComparison", r.includeCrossComparison)
    }

    private fun decodeReportSelection(obj: JSONObject): ReportSectionSelection {
        val d = ReportSectionSelection()
        return ReportSectionSelection(
            includeProjectInfo = obj.optBoolean("includeProjectInfo", d.includeProjectInfo),
            includeKitchenSchedule = obj.optBoolean("includeKitchenSchedule", d.includeKitchenSchedule),
            includeEquipmentAndDiagram = obj.optBoolean("includeEquipmentAndDiagram", d.includeEquipmentAndDiagram),
            includeFacilityCompliance = obj.optBoolean("includeFacilityCompliance", d.includeFacilityCompliance),
            includeCrossComparison = obj.optBoolean("includeCrossComparison", d.includeCrossComparison)
        )
    }

    private fun encodeIntervention(n: UserInterventionNote): JSONObject = JSONObject().apply {
        put("id", n.id)
        put("section", n.section)
        put("parameterLabel", n.parameterLabel)
        put("previousValue", n.previousValue)
        put("newValue", n.newValue)
        put("engineeringImpact", n.engineeringImpact)
        put("isCodeClamped", n.isCodeClamped)
        put("timestampMillis", n.timestampMillis)
    }

    private fun decodeInterventions(arr: JSONArray?): List<UserInterventionNote> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            UserInterventionNote(
                id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                section = o.optString("section", "Design Input"),
                parameterLabel = o.optString("parameterLabel", "Parameter"),
                previousValue = o.optString("previousValue", "-"),
                newValue = o.optString("newValue", "-"),
                engineeringImpact = o.optString("engineeringImpact", ""),
                isCodeClamped = o.optBoolean("isCodeClamped", false),
                timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis())
            )
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String, fallback: T): T {
        if (raw.isBlank()) return fallback
        return enumValues<T>().firstOrNull { it.name == raw } ?: fallback
    }
}
