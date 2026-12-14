package com.example.report.webapp

import com.example.domain.CountryJurisdiction
import com.example.domain.CREATOR_BETA_LABEL
import com.example.domain.CREATOR_SAFETY_DISCLAIMER
import com.example.domain.CookingDuty
import com.example.domain.EngineeringReferenceData
import com.example.domain.FacilitySector
import com.example.domain.FuelType
import com.example.domain.FullCalculationBundle
import com.example.domain.HoodTreatmentOption
import com.example.domain.HoodType
import com.example.domain.MultiKitchenProjectConfig
import com.example.domain.VentilationDesignGuideData
import com.example.domain.dw172EquipmentCatalogue
import com.example.ui.theme.AppThemeSkin

object WebAppDataSerializer {

    fun buildBootstrapJson(
        bundle: FullCalculationBundle,
        multiKitchenConfig: MultiKitchenProjectConfig,
        themeSkin: AppThemeSkin
    ): String {
        val sb = StringBuilder(32768)
        sb.append("{")
        sb.append("\"themeSkin\":").append(q(themeSkin.name)).append(",")
        sb.append("\"creatorLabel\":").append(q(CREATOR_BETA_LABEL)).append(",")
        sb.append("\"disclaimer\":").append(q(CREATOR_SAFETY_DISCLAIMER)).append(",")

        // Active Input
        val inp = bundle.input
        sb.append("\"input\":{")
        sb.append("\"facilitySector\":").append(q(inp.facilitySector.name)).append(",")
        sb.append("\"projectName\":").append(q(inp.projectName)).append(",")
        sb.append("\"clientName\":").append(q(inp.clientName)).append(",")
        sb.append("\"consultantName\":").append(q(inp.consultantName)).append(",")
        sb.append("\"equipmentContractorName\":").append(q(inp.equipmentContractorName)).append(",")
        sb.append("\"hoodPositionNumber\":").append(q(inp.hoodPositionNumber)).append(",")
        sb.append("\"hoodTag\":").append(q(inp.hoodTag)).append(",")
        sb.append("\"selectedCountry\":").append(q(inp.selectedCountry.name)).append(",")
        sb.append("\"selectedStandard\":").append(q(inp.selectedStandard.name)).append(",")
        sb.append("\"hoodType\":").append(q(inp.hoodType.name)).append(",")
        sb.append("\"duty\":").append(q(inp.duty.name)).append(",")
        sb.append("\"fuelType\":").append(q(inp.fuelType.name)).append(",")
        sb.append("\"kitchenLayout\":").append(q(inp.kitchenLayout.name)).append(",")
        sb.append("\"supplyThroughHood\":").append(inp.supplyThroughHood).append(",")
        sb.append("\"treatmentOption\":").append(q(inp.treatmentOption.name)).append(",")
        sb.append("\"autoSizeHoodFromEquipment\":").append(inp.autoSizeHoodFromEquipment).append(",")
        sb.append("\"hoodLengthM\":").append(inp.hoodLengthM).append(",")
        sb.append("\"hoodDepthM\":").append(inp.hoodDepthM).append(",")
        sb.append("\"hoodBodyHeightMm\":").append(inp.hoodBodyHeightMm).append(",")
        sb.append("\"rcpCeilingHeightM\":").append(inp.rcpCeilingHeightM).append(",")
        sb.append("\"clearanceHeightM\":").append(inp.clearanceHeightM).append(",")
        sb.append("\"overhangM\":").append(inp.overhangM).append(",")
        sb.append("\"useApplianceSchedule\":").append(inp.useApplianceSchedule).append(",")
        sb.append("\"manualTotalKw\":").append(inp.manualTotalKw).append(",")
        sb.append("\"simultaneityFactor\":").append(inp.simultaneityFactor).append(",")
        sb.append("\"ductShape\":").append(q(inp.ductShape.name)).append(",")
        sb.append("\"ductWidthMm\":").append(inp.ductWidthMm).append(",")
        sb.append("\"ductHeightMm\":").append(inp.ductHeightMm).append(",")
        sb.append("\"ductDiameterMm\":").append(inp.ductDiameterMm).append(",")
        sb.append("\"makeUpAirRatio\":").append(inp.makeUpAirRatio).append(",")
        sb.append("\"dcvEnabled\":").append(inp.dcvEnabled).append(",")
        sb.append("\"dcvIdleTurndownRatio\":").append(inp.dcvIdleTurndownRatio).append(",")
        sb.append("\"unitSystem\":").append(q(inp.unitSystem.name)).append(",")
        sb.append("\"appliances\":[")
        inp.appliances.forEachIndexed { idx, a ->
            if (idx > 0) sb.append(",")
            sb.append("{")
            sb.append("\"id\":").append(q(a.id)).append(",")
            sb.append("\"name\":").append(q(a.name)).append(",")
            sb.append("\"powerKw\":").append(a.powerKw).append(",")
            sb.append("\"lengthMm\":").append(a.lengthMm).append(",")
            sb.append("\"depthMm\":").append(a.depthMm).append(",")
            sb.append("\"quantity\":").append(a.quantity).append(",")
            sb.append("\"duty\":").append(q(a.duty.name)).append(",")
            sb.append("\"fuelType\":").append(q(a.fuelType.name)).append(",")
            sb.append("\"airflowCoefficient\":").append(a.airflowCoefficient).append(",")
            sb.append("\"isDishwasher\":").append(a.isDishwasherEquipment).append(",")
            sb.append("\"isSteamOrVapourOnly\":").append(a.isSteamOrVapourOnly).append(",")
            sb.append("\"highPressureSteam\":").append(a.highPressureSteam).append(",")
            sb.append("\"isSpecial\":").append(a.isSpecialNonDw172Equipment).append(",")
            sb.append("\"specialGroup\":").append(q(a.specialEquipmentGroup)).append(",")
            sb.append("\"dw172Badge\":").append(q(a.dw172StatusBadge)).append(",")
            sb.append("\"gasCoeff\":").append(a.gasCoeffM3sPerM2?.toString() ?: "null").append(",")
            sb.append("\"electricCoeff\":").append(a.electricCoeffM3sPerM2?.toString() ?: "null").append(",")
            sb.append("\"solidCoeff\":").append(a.solidFuelCoeffM3sPerM2?.toString() ?: "null")
            sb.append("}")
        }
        sb.append("]},")

        // Multi-Kitchen Config
        sb.append("\"multiKitchen\":{")
        sb.append("\"architecture\":").append(q(multiKitchenConfig.fahuArchitecture.label)).append(",")
        sb.append("\"kitchenCount\":").append(multiKitchenConfig.kitchens.size).append(",")
        sb.append("\"totalHoodCount\":").append(multiKitchenConfig.kitchens.sumOf { it.hoods.size }).append(",")
        sb.append("\"kitchens\":[")
        multiKitchenConfig.kitchens.forEachIndexed { idx, k ->
            if (idx > 0) sb.append(",")
            sb.append("{")
            sb.append("\"id\":").append(q(k.id)).append(",")
            sb.append("\"name\":").append(q(k.kitchenName)).append(",")
            sb.append("\"floor\":").append(q(k.floorLabel)).append(",")
            sb.append("\"hoodCount\":").append(k.hoods.size)
            sb.append("}")
        }
        sb.append("]},")

        // Snapshot MultiKitchen Bundle (PCU, FAHU, BMS/Fire I/O)
        val mk = bundle.multiKitchenResult
        sb.append("\"multiKitchenResult\":")
        if (mk == null) {
            sb.append("null,")
        } else {
            val ak = mk.activeKitchenSummary
            val sf = mk.sharedBuildingFahu
            sb.append("{")
            sb.append("\"activeKitchenName\":").append(q(ak.kitchenName)).append(",")
            sb.append("\"activeKitchenExtractM3h\":").append(ak.totalExtractFlowM3h).append(",")
            sb.append("\"dedicatedPcuTspPa\":").append(ak.dedicatedPcuResult.totalStaticPressurePa).append(",")
            sb.append("\"dedicatedFahuM3h\":").append(ak.dedicatedFahuSupplyM3h).append(",")
            sb.append("\"dedicatedFahuTr\":").append(ak.fahuCoolingTons).append(",")
            sb.append("\"sharedFahuDiversifiedM3h\":").append(sf.diversifiedDesignSupplyM3h).append(",")
            sb.append("\"sharedFahuTr\":").append(sf.masterFahuCoolingTons).append(",")
            sb.append("\"bmsIo\":[")
            sf.bmsAndFireIoSchedule.forEachIndexed { i, pt ->
                if (i > 0) sb.append(",")
                sb.append("{")
                sb.append("\"tag\":").append(q(pt.tag)).append(",")
                sb.append("\"cat\":").append(q(pt.category.code)).append(",")
                sb.append("\"hardwired\":").append(pt.isLifeSafetyHardwired).append(",")
                sb.append("\"name\":").append(q(pt.pointName)).append(",")
                sb.append("\"action\":").append(q(pt.engineeringAction)).append(",")
                sb.append("\"code\":").append(q(pt.codeReference))
                sb.append("}")
            }
            sb.append("]},")
        }

        // Hood Types (all 13) + Reference Specs
        val specMap = EngineeringReferenceData.hoodSystemSpecs.associateBy { it.hoodType }
        sb.append("\"hoodTypes\":[")
        HoodType.entries.forEachIndexed { idx, h ->
            if (idx > 0) sb.append(",")
            val sp = specMap[h]
            sb.append("{")
            sb.append("\"id\":").append(q(h.name)).append(",")
            sb.append("\"label\":").append(q(h.label)).append(",")
            sb.append("\"shortLabel\":").append(q(h.shortLabel)).append(",")
            sb.append("\"openSides\":").append(q(h.openSidesDescription)).append(",")
            sb.append("\"vdiFactor\":").append(h.vdiPositionFactor).append(",")
            sb.append("\"dw172Factor\":").append(h.dw172Factor).append(",")
            sb.append("\"ss53Factor\":").append(h.ss53Factor).append(",")
            sb.append("\"ulClass\":").append(q(sp?.ulNsfClass ?: "")).append(",")
            sb.append("\"howItWorks\":").append(q(sp?.howItWorks ?: "")).append(",")
            sb.append("\"bestFor\":").append(q(sp?.bestFor ?: "")).append(",")
            sb.append("\"facilityFit\":").append(q(sp?.facilityFit ?: "")).append(",")
            sb.append("\"faceRange\":").append(q(sp?.faceVelocityRange ?: "")).append(",")
            sb.append("\"construction\":").append(q(sp?.constructionAndFiltration ?: "")).append(",")
            sb.append("\"restrictions\":").append(q(sp?.exclusionsAndNotes ?: ""))
            sb.append("}")
        }
        sb.append("],")

        // Countries (all 37)
        sb.append("\"countries\":[")
        CountryJurisdiction.entries.forEachIndexed { idx, c ->
            if (idx > 0) sb.append(",")
            val wp = c.weatherSupplyProfile
            sb.append("{")
            sb.append("\"id\":").append(q(c.name)).append(",")
            sb.append("\"name\":").append(q(c.countryName)).append(",")
            sb.append("\"code\":").append(q(c.shortCode)).append(",")
            sb.append("\"region\":").append(q(c.regionGroup)).append(",")
            sb.append("\"codes\":").append(q(c.governingCodes)).append(",")
            sb.append("\"method\":").append(q(c.calculationMethodTitle)).append(",")
            sb.append("\"standard\":").append(q(c.mappedStandard.name)).append(",")
            sb.append("\"minVel\":").append(c.minDuctVelocityMs).append(",")
            sb.append("\"recVel\":").append(c.recommendedDuctVelocityMs).append(",")
            sb.append("\"maxVel\":").append(c.maxDuctVelocityMs).append(",")
            sb.append("\"minFace\":").append(c.minFaceVelocityMs).append(",")
            sb.append("\"muaRatio\":").append(c.recommendedMakeUpAirRatio).append(",")
            sb.append("\"climate\":").append(q(wp.climateZoneTitle)).append(",")
            sb.append("\"weather\":").append(q(wp.typicalWeatherRange)).append(",")
            sb.append("\"maxIndPct\":").append(wp.maxSafeUntreatedInductionPct)
            sb.append("}")
        }
        sb.append("],")

        // Duties, Fuels, Treatments, Skins
        sb.append("\"duties\":[")
        CookingDuty.entries.forEachIndexed { i, d ->
            if (i > 0) sb.append(",")
            sb.append("{\"id\":").append(q(d.name)).append(",\"label\":").append(q(d.label))
                .append(",\"dwFace\":").append(d.dw172MinFaceVelocityMs)
                .append(",\"ssFace\":").append(d.ss53FaceVelocityMs)
                .append(",\"vdiFace\":").append(d.vdiMinFaceVelocityMs)
                .append(",\"nfpaVel\":").append(d.nfpaCurtainVelocityMs)
                .append(",\"convShare\":").append(d.defaultConvectiveShare).append("}")
        }
        sb.append("],")

        sb.append("\"fuels\":[")
        FuelType.entries.forEachIndexed { i, f ->
            if (i > 0) sb.append(",")
            sb.append("{\"id\":").append(q(f.name)).append(",\"label\":").append(q(f.label))
                .append(",\"vdiFactor\":").append(f.vdiFuelFactor)
                .append(",\"dwBoost\":").append(f.dw172ConvectiveBoost).append("}")
        }
        sb.append("],")

        sb.append("\"treatments\":[")
        HoodTreatmentOption.entries.forEachIndexed { i, t ->
            if (i > 0) sb.append(",")
            sb.append("{\"id\":").append(q(t.name)).append(",\"label\":").append(q(t.label))
                .append(",\"dp\":").append(t.pressureDropPa)
                .append(",\"solidOnly\":").append(t.requiresSolidFuelOnly).append("}")
        }
        sb.append("],")

        sb.append("\"themes\":[")
        AppThemeSkin.entries.forEachIndexed { i, s ->
            if (i > 0) sb.append(",")
            sb.append("{\"id\":").append(q(s.name)).append(",\"label\":").append(q(s.displayName))
                .append(",\"sub\":").append(q(s.subtitle)).append("}")
        }
        sb.append("],")

        // Equipment Catalogue (DW/172 + Special)
        val cat = dw172EquipmentCatalogue()
        sb.append("\"catalogue\":[")
        cat.forEachIndexed { i, a ->
            if (i > 0) sb.append(",")
            sb.append("{\"name\":").append(q(a.name))
                .append(",\"kw\":").append(a.powerKw)
                .append(",\"len\":").append(a.lengthMm)
                .append(",\"dep\":").append(a.depthMm)
                .append(",\"duty\":").append(q(a.duty.name))
                .append(",\"fuel\":").append(q(a.fuelType.name))
                .append(",\"coeff\":").append(a.airflowCoefficient)
                .append(",\"isDw\":").append(a.isDishwasherEquipment)
                .append(",\"isSteam\":").append(a.isSteamOrVapourOnly)
                .append(",\"hpSteam\":").append(a.highPressureSteam)
                .append(",\"special\":").append(a.isSpecialNonDw172Equipment)
                .append(",\"group\":").append(q(a.specialEquipmentGroup))
                .append(",\"badge\":").append(q(a.dw172StatusBadge))
                .append(",\"gasC\":").append(a.gasCoeffM3sPerM2?.toString() ?: "null")
                .append(",\"elecC\":").append(a.electricCoeffM3sPerM2?.toString() ?: "null")
                .append(",\"solidC\":").append(a.solidFuelCoeffM3sPerM2?.toString() ?: "null")
                .append("}")
        }
        sb.append("],")

        // Facility Compliance Packs
        sb.append("\"compliancePacks\":{")
        val sectors = listOf(FacilitySector.COMMERCIAL_KITCHEN, FacilitySector.FLIGHT_CATERING, FacilitySector.MARINE_GALLEY)
        sectors.forEachIndexed { i, sec ->
            if (i > 0) sb.append(",")
            val pack = EngineeringReferenceData.compliancePackFor(sec, inp.selectedCountry)
            sb.append(q(sec.name)).append(":{")
            sb.append("\"title\":").append(q(pack.facilityTypeTitle)).append(",")
            sb.append("\"spaces\":").append(q(pack.applicableSpacesSubtitle)).append(",")
            sb.append("\"rules\":").append(qList(pack.hoodDesignRules)).append(",")
            sb.append("\"dos\":").append(qList(pack.dos)).append(",")
            sb.append("\"donts\":").append(qList(pack.donts))
            sb.append("}")
        }
        sb.append("},")

        // Ventless & Specialty Guides
        sb.append("\"ventlessGuides\":[")
        VentilationDesignGuideData.hoodAndVentlessGuides.forEachIndexed { i, g ->
            if (i > 0) sb.append(",")
            sb.append("{\"title\":").append(q(g.title))
                .append(",\"badge\":").append(q(g.categoryBadge))
                .append(",\"summary\":").append(q(g.summarySpec))
                .append(",\"pros\":").append(qList(g.pros))
                .append(",\"cons\":").append(qList(g.cons))
                .append(",\"dos\":").append(qList(g.dos))
                .append(",\"donts\":").append(qList(g.donts)).append("}")
        }
        sb.append("]")

        sb.append("}")
        return sb.toString()
    }

    private fun qList(list: List<String>): String =
        list.joinToString(",", "[", "]") { q(it) }

    fun q(raw: String): String {
        val sb = StringBuilder(raw.length + 8)
        sb.append('"')
        for (ch in raw) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '<' -> sb.append("\\u003C")
                '>' -> sb.append("\\u003E")
                '&' -> sb.append("\\u0026")
                else -> if (ch.code < 0x20) sb.append("\\u%04x".format(ch.code)) else sb.append(ch)
            }
        }
        sb.append('"')
        return sb.toString()
    }
}
