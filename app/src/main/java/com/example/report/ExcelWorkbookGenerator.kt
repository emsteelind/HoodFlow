package com.example.report

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.domain.CREATOR_BETA_LABEL
import com.example.domain.CREATOR_SAFETY_DISCLAIMER
import com.example.domain.CountryJurisdiction
import com.example.domain.DimensionUnitSystem
import com.example.domain.DuctShape
import com.example.domain.EngineeringReferenceData
import com.example.domain.FullCalculationBundle
import com.example.domain.GENERAL_REPORT_NOTES
import com.example.domain.HoodType
import com.example.domain.ReportDetailLevel
import com.example.domain.ReportSectionSelection
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ExcelWorkbookGenerator {

    private const val XLSX_MIME =
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    fun createShareableWorkbookFile(
        context: Context,
        bundle: FullCalculationBundle,
        detailLevel: ReportDetailLevel = ReportDetailLevel.DETAILED,
        sectionSelection: ReportSectionSelection = ReportSectionSelection(includeCrossComparison = true)
    ): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safePos = bundle.input.hoodPositionNumber.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "POS01" }
        val safeCountry = bundle.input.selectedCountry.shortCode.replace(Regex("[^A-Za-z0-9_-]"), "")
        val levelTag = if (detailLevel == ReportDetailLevel.SUMMARY) "Summary" else "Detailed"
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(reportsDir, "HoodFlow_${safeCountry}_${safePos}_${levelTag}_$timestamp.xlsx")
        FileOutputStream(file).use { out ->
            writeWorkbookToStream(bundle, out, detailLevel, sectionSelection)
        }
        return file
    }

    fun writeWorkbookToUri(
        context: Context,
        uri: Uri,
        bundle: FullCalculationBundle,
        detailLevel: ReportDetailLevel = ReportDetailLevel.DETAILED,
        sectionSelection: ReportSectionSelection = ReportSectionSelection(includeCrossComparison = true)
    ) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            writeWorkbookToStream(bundle, out, detailLevel, sectionSelection)
        } ?: error("Unable to open output stream for selected Excel workbook destination.")
    }

    fun suggestedFileName(
        bundle: FullCalculationBundle,
        detailLevel: ReportDetailLevel = ReportDetailLevel.DETAILED
    ): String {
        val safeProject = bundle.input.projectName.replace(Regex("[^A-Za-z0-9_-]"), "_").take(18).ifBlank { "Kitchen" }
        val safePos = bundle.input.hoodPositionNumber.replace(Regex("[^A-Za-z0-9_-]"), "_").take(10).ifBlank { "POS01" }
        val safeCountry = bundle.input.selectedCountry.shortCode.replace(Regex("[^A-Za-z0-9_-]"), "")
        val levelTag = if (detailLevel == ReportDetailLevel.SUMMARY) "Summary" else "Detailed"
        return "HoodFlow_${safeProject}_${safeCountry}_${safePos}_${levelTag}.xlsx"
    }

    fun buildShareIntent(context: Context, xlsxFile: File, bundle: FullCalculationBundle): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            xlsxFile
        )
        val countryRes = bundle.activeCountryResult
        val unitLabel = if (bundle.input.unitSystem == DimensionUnitSystem.IMPERIAL) "Imperial" else "Metric"
        val body = buildString {
            appendLine("Commercial Kitchen Ventilation Excel Workbook (.xlsx) — ${bundle.input.projectName}")
            appendLine("$CREATOR_BETA_LABEL | Jurisdiction: ${countryRes.jurisdiction.countryName} (${countryRes.jurisdiction.governingCodes})")
            appendLine("Unit Mode: $unitLabel | Flow: ${fmt0(countryRes.flowM3PerHour)} m³/h (${fmt0(countryRes.flowCfm)} CFM)")
            appendLine("Includes interactive Country Code Selector (${CountryJurisdiction.entries.size} countries/regions) and Metric/Imperial Unit Toggle inside Excel.")
        }
        return Intent(Intent.ACTION_SEND).apply {
            type = XLSX_MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                "HoodFlow Commercial Kitchen Workbook (${countryRes.jurisdiction.shortCode}) - ${bundle.input.projectName}"
            )
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun writeWorkbookToStream(
        bundle: FullCalculationBundle,
        outputStream: OutputStream,
        detailLevel: ReportDetailLevel = ReportDetailLevel.DETAILED,
        sectionSelection: ReportSectionSelection = ReportSectionSelection(includeCrossComparison = true)
    ) {
        ZipOutputStream(outputStream).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", contentTypesXml())
            writeZipEntry(zip, "_rels/.rels", rootRelsXml())
            writeZipEntry(zip, "xl/workbook.xml", workbookXml())
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            writeZipEntry(zip, "xl/styles.xml", stylesXml())
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", buildDashboardSheetXml(bundle, detailLevel))
            writeZipEntry(zip, "xl/worksheets/sheet2.xml", buildCountryCrossComparisonSheetXml(bundle))
            writeZipEntry(zip, "xl/worksheets/sheet3.xml", buildEquipmentSpigotsPcuSheetXml(bundle))
            writeZipEntry(zip, "xl/worksheets/sheet4.xml", buildRegulationsAndScopesSheetXml(bundle, detailLevel, sectionSelection))
        }
    }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildDashboardSheetXml(
        bundle: FullCalculationBundle,
        detailLevel: ReportDetailLevel = ReportDetailLevel.DETAILED
    ): String {
        val input = bundle.input
        val effective = bundle.effectiveInput
        val activeCountry = bundle.activeCountryResult
        val primary = bundle.primaryResult
        val supply = bundle.supplyAirResult
        val spigots = bundle.spigotSizing
        val pcu = bundle.pcuResult
        val isImp = input.unitSystem == DimensionUnitSystem.IMPERIAL
        val activeUnitStr = if (isImp) "Imperial" else "Metric"
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val countries = CountryJurisdiction.entries
        val lastCountryRow = 4 + countries.size
        fun StringBuilder.hiddenCountryCell(rowIdx: Int) {
            val cIdx = rowIdx - 5
            if (cIdx in countries.indices) {
                strCell("AA$rowIdx", countries[cIdx].countryName, 4)
            }
        }

        val sb = StringBuilder()
        sb.append(sheetHeader(frozenRow = 4))
        sb.append("<cols>")
        sb.append(colDef(1, 1, 30.0))
        sb.append(colDef(2, 2, 24.0))
        sb.append(colDef(3, 3, 28.0))
        sb.append(colDef(4, 4, 18.0))
        sb.append(colDef(5, 5, 18.0))
        sb.append(colDef(6, 6, 18.0))
        sb.append(colDef(7, 7, 16.0))
        sb.append(colDef(27, 27, 36.0, hidden = true)) // AA column holds all country names for Excel DataValidation
        sb.append("</cols>")
        sb.append("<sheetData>")

        // Banner
        sb.append(row(1, 28.0) {
            strCell("A1", "HOODFLOW COMMERCIAL KITCHEN DESIGN WORKBOOK", 1)
            strCell("B1", "", 1)
            strCell("C1", "COUNTRY CODES & METRIC/IMPERIAL CONVERTER", 1)
            strCell("D1", "", 1)
            strCell("E1", "", 1)
            strCell("F1", "", 1)
            strCell("G1", input.selectedCountry.shortCode, 1)
        })
        sb.append(row(2, 20.0) {
            strCell("A2", CREATOR_BETA_LABEL, 8)
            strCell("B2", "Generated", 8)
            strCell("C2", dateStr, 4)
            strCell("D2", "Project", 8)
            strCell("E2", input.projectName.ifBlank { "Main Commercial Kitchen" }, 4)
            strCell("F2", "Pos / Tag", 8)
            strCell("G2", "${input.hoodPositionNumber} / ${input.hoodTag}", 4)
        })
        val compliancePack = EngineeringReferenceData.compliancePackFor(input.facilitySector, input.selectedCountry)
        sb.append(row(3, 18.0) {
            strCell("A3", "Facility / Consultant", 8)
            strCell("B3", "${compliancePack.facilityTypeTitle} | ${input.consultantName.ifBlank { "—" }}", 4)
            strCell("C3", "Client / KEC", 8)
            strCell("D3", "${input.clientName.ifBlank { "—" }} | KEC: ${input.equipmentContractorName.ifBlank { "—" }}", 4)
            strCell("E3", "Mode / Layout", 8)
            strCell("F3", "${detailLevel.shortLabel} | ${supply.kitchenLayout.shortLabel}", 4)
            strCell("G3", effective.hoodType.shortLabel, 4)
        })

        // Interactive Selectors (Rows 5-13)
        sb.append(row(5, 22.0) {
            strCell("A5", "WORKBOOK SELECTORS (CHANGE DROPDOWNS IN C7 & C8)", 2)
            strCell("B5", "", 2)
            strCell("C5", "", 2)
            strCell("D5", "", 2)
            strCell("E5", "", 2)
            strCell("F5", "", 2)
            strCell("G5", "", 2)
            hiddenCountryCell(5)
        })
        sb.append(row(6, 20.0) {
            strCell("A6", "Control", 3)
            strCell("B6", "Parameter", 3)
            strCell("C6", "Interactive Selection (Dropdown)", 3)
            strCell("D6", "Active Code Tag", 3)
            strCell("E6", "Core Engine Method", 3)
            strCell("F6", "Treatment Option", 3)
            strCell("G6", "Hood ΔP (Pa)", 3)
            hiddenCountryCell(6)
        })
        sb.append(row(7, 24.0) {
            strCell("A7", "Country / Jurisdiction Selector", 8)
            strCell("B7", "Select Country Code:", 8)
            strCell("C7", input.selectedCountry.countryName, 5)
            formulaStrCell(
                "D7",
                "INDEX('Country Cross-Comparison'!\$B\$5:\$B\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))",
                input.selectedCountry.shortCode,
                5
            )
            strCell("E7", primary.standard.shortName, 4)
            strCell(
                "F7",
                when (effective.hoodType) {
                    HoodType.CONDENSATE_HOOD -> "Type II Condensate"
                    HoodType.TYPE_II_HEAT_EXHAUST -> "Type II Heat Exhaust"
                    HoodType.VENTLESS_RECIRCULATING -> "Ventless + Inbuilt UL 300"
                    else -> effective.treatmentOption.label
                },
                4
            )
            numCell("G7", bundle.hoodPressureDropPa.toDouble(), 6)
            hiddenCountryCell(7)
        })
        sb.append(row(8, 24.0) {
            strCell("A8", "Unit System Toggle", 8)
            strCell("B8", "Select Metric / Imperial:", 8)
            strCell("C8", activeUnitStr, 5)
            formulaStrCell("D8", "IF(\$C\$8=\"Imperial\",\"ft / in / CFM / fpm\",\"m / mm / m³/h / m/s\")", if (isImp) "ft / in / CFM / fpm" else "m / mm / m³/h / m/s", 4)
            strCell("E8", "Simultaneity φ", 8)
            numCell("F8", effective.simultaneityFactor, 7)
            numCell("G8", effective.effectiveConnectedKw, 10)
            hiddenCountryCell(8)
        })
        sb.append(row(9, 24.0) {
            strCell("A9", "Governing Codes & Regulations", 8)
            strCell("B9", "Active Country Codes:", 8)
            formulaStrCell(
                "C9",
                "INDEX('Country Cross-Comparison'!\$C\$5:\$C\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))",
                input.selectedCountry.governingCodes,
                4
            )
            hiddenCountryCell(9)
        })
        sb.append(row(10, 22.0) {
            strCell("A10", "Country Calculation Method", 8)
            strCell("B10", "Method / Formula Basis:", 8)
            formulaStrCell(
                "C10",
                "INDEX('Country Cross-Comparison'!\$D\$5:\$D\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))",
                input.selectedCountry.calculationMethodTitle,
                4
            )
            hiddenCountryCell(10)
        })
        sb.append(row(11, 22.0) {
            strCell("A11", "Governing Criterion", 8)
            strCell("B11", "Active Governing Basis:", 8)
            formulaStrCell(
                "C11",
                "INDEX('Country Cross-Comparison'!\$E\$5:\$E\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))",
                activeCountry.governingBasis,
                4
            )
            hiddenCountryCell(11)
        })
        val isSolidFuelOrCondensate = com.example.domain.KitchenHoodCalculator.isSolidFuelActive(effective) ||
            effective.hoodType == HoodType.CONDENSATE_HOOD ||
            effective.hoodType == HoodType.TYPE_II_HEAT_EXHAUST
        val activeProfile = input.selectedCountry.weatherSupplyProfile
        sb.append(row(12, 22.0) {
            strCell("A12", "Country Climate & Weather Zone", 8)
            strCell("B12", "Weather Range:", 8)
            formulaStrCell(
                "C12",
                "INDEX('Country Cross-Comparison'!\$S\$5:\$S\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))",
                activeProfile.climateZoneTitle,
                4
            )
            formulaStrCell(
                "D12",
                "INDEX('Country Cross-Comparison'!\$T\$5:\$T\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))",
                activeProfile.typicalWeatherRange,
                4
            )
            strCell("E12", "Untreated Hood Cap:", 8)
            formulaStrCell(
                "F12",
                "INDEX('Country Cross-Comparison'!\$U\$5:\$U\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))",
                supply.untreatedInductionVerdict.shortLabel,
                9
            )
            formulaNumCell(
                "G12",
                "INDEX('Country Cross-Comparison'!\$V\$5:\$V\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))",
                supply.maxSafeUntreatedInductionPct.toDouble(),
                6
            )
            hiddenCountryCell(12)
        })
        sb.append(row(13, 28.0) {
            strCell("A13", "Supply & Chef Comfort Strategy", 8)
            strCell("B13", "Temp & Filtration:", 8)
            formulaStrCell(
                "C13",
                "INDEX('Country Cross-Comparison'!\$Y\$5:\$Y\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))",
                activeProfile.countrySupplyAirStrategy,
                4
            )
            formulaStrCell(
                "D13",
                "INDEX('Country Cross-Comparison'!\$W\$5:\$W\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))",
                activeProfile.recommendedInductionTempRange,
                4
            )
            strCell("E13", "Intake Filtration:", 8)
            formulaStrCell(
                "F13",
                "INDEX('Country Cross-Comparison'!\$X\$5:\$X\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))",
                activeProfile.intakeFiltrationSpec,
                4
            )
            strCell("G13", if (isSolidFuelOrCondensate) "0% Lock" else "Safe %", 8)
            hiddenCountryCell(13)
        })
        sb.append(row(14, 18.0) {
            strCell("A14", "DYNAMIC ENGINEERING SUMMARY (AUTO-SWITCHES ON COUNTRY C7 & UNIT C8)", 2)
            strCell("B14", "", 2)
            strCell("C14", "", 2)
            strCell("D14", "", 2)
            strCell("E14", "", 2)
            strCell("F14", "", 2)
            strCell("G14", "", 2)
            hiddenCountryCell(14)
        })
        sb.append(row(15, 22.0) {
            strCell("A15", "Engineering Parameter", 3)
            strCell("B15", "Metric Value", 3)
            strCell("C15", "Metric Unit", 3)
            strCell("D15", "Imperial Value", 3)
            strCell("E15", "Imperial Unit", 3)
            strCell("F15", "Active Unit Output", 3)
            strCell("G15", "Active Unit", 3)
            hiddenCountryCell(15)
        })

        // Helper rows 16..31 with Metric, Imperial, and Live =IF($C$8="Imperial", ...) formulas!
        // Row 16: Country Extraction Flow
        sb.append(row(16, 20.0) {
            strCell("A16", "Country Design Extraction Flow", 8)
            formulaNumCell("B16", "INDEX('Country Cross-Comparison'!\$F\$5:\$F\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))", activeCountry.flowM3PerHour, 6)
            strCell("C16", "m³/h", 4)
            formulaNumCell("D16", "INDEX('Country Cross-Comparison'!\$G\$5:\$G\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))", activeCountry.flowCfm, 6)
            strCell("E16", "CFM", 4)
            formulaNumCell("F16", "IF(\$C\$8=\"Imperial\",D16,B16)", if (isImp) activeCountry.flowCfm else activeCountry.flowM3PerHour, 9)
            formulaStrCell("G16", "IF(\$C\$8=\"Imperial\",E16,C16)", if (isImp) "CFM" else "m³/h", 9)
            hiddenCountryCell(16)
        })
        // Row 17: Country Extraction Flow (L/s)
        sb.append(row(17, 20.0) {
            strCell("A17", "Country Extraction Flow (L/s vs CFM)", 8)
            formulaNumCell("B17", "INDEX('Country Cross-Comparison'!\$H\$5:\$H\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))", activeCountry.flowLitersPerSec, 6)
            strCell("C17", "L/s", 4)
            formulaNumCell("D17", "D16", activeCountry.flowCfm, 6)
            strCell("E17", "CFM", 4)
            formulaNumCell("F17", "IF(\$C\$8=\"Imperial\",D17,B17)", if (isImp) activeCountry.flowCfm else activeCountry.flowLitersPerSec, 6)
            formulaStrCell("G17", "IF(\$C\$8=\"Imperial\",E17,C17)", if (isImp) "CFM" else "L/s", 4)
            hiddenCountryCell(17)
        })
        // Row 18: Country Make-Up Air Supply
        sb.append(row(18, 20.0) {
            strCell("A18", "Country Mechanical Make-Up Air (${fmt0(input.makeUpAirRatio * 100)}%)", 8)
            formulaNumCell("B18", "INDEX('Country Cross-Comparison'!\$P\$5:\$P\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))", activeCountry.makeUpAirM3PerHour, 6)
            strCell("C18", "m³/h", 4)
            formulaNumCell("D18", "INDEX('Country Cross-Comparison'!\$Q\$5:\$Q\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))", activeCountry.makeUpAirCfm, 6)
            strCell("E18", "CFM", 4)
            formulaNumCell("F18", "IF(\$C\$8=\"Imperial\",D18,B18)", if (isImp) activeCountry.makeUpAirCfm else activeCountry.makeUpAirM3PerHour, 9)
            formulaStrCell("G18", "IF(\$C\$8=\"Imperial\",E18,C18)", if (isImp) "CFM" else "m³/h", 9)
            hiddenCountryCell(18)
        })
        // Row 19: Country Face Velocity
        sb.append(row(19, 20.0) {
            strCell("A19", "Canopy Face Velocity", 8)
            formulaNumCell("B19", "INDEX('Country Cross-Comparison'!\$K\$5:\$K\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))", activeCountry.faceVelocityMs, 7)
            strCell("C19", "m/s", 4)
            formulaNumCell("D19", "ROUND(B19*196.8504,0)", activeCountry.faceVelocityMs * 196.8504, 6)
            strCell("E19", "fpm", 4)
            formulaNumCell("F19", "IF(\$C\$8=\"Imperial\",D19,B19)", if (isImp) activeCountry.faceVelocityMs * 196.8504 else activeCountry.faceVelocityMs, 7)
            formulaStrCell("G19", "IF(\$C\$8=\"Imperial\",E19,C19)", if (isImp) "fpm" else "m/s", 4)
            hiddenCountryCell(19)
        })
        // Row 20: Country Duct Velocity
        sb.append(row(20, 20.0) {
            strCell("A20", "Main Exhaust Duct Velocity", 8)
            formulaNumCell("B20", "INDEX('Country Cross-Comparison'!\$L\$5:\$L\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))", activeCountry.ductVelocityMs, 7)
            strCell("C20", "m/s", 4)
            formulaNumCell("D20", "INDEX('Country Cross-Comparison'!\$M\$5:\$M\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))", activeCountry.ductVelocityFpm, 6)
            strCell("E20", "fpm", 4)
            formulaNumCell("F20", "IF(\$C\$8=\"Imperial\",D20,B20)", if (isImp) activeCountry.ductVelocityFpm else activeCountry.ductVelocityMs, 9)
            formulaStrCell("G20", "IF(\$C\$8=\"Imperial\",E20,C20)", if (isImp) "fpm" else "m/s", 9)
            hiddenCountryCell(20)
        })
        // Row 21: Country Min Duct Velocity
        sb.append(row(21, 20.0) {
            strCell("A21", "Country Min Exhaust Duct Velocity", 8)
            formulaNumCell("B21", "INDEX('Country Cross-Comparison'!\$N\$5:\$N\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))", activeCountry.jurisdiction.minDuctVelocityMs, 7)
            strCell("C21", "m/s", 4)
            formulaNumCell("D21", "ROUND(B21*196.8504,0)", activeCountry.jurisdiction.minDuctVelocityMs * 196.8504, 6)
            strCell("E21", "fpm", 4)
            formulaNumCell("F21", "IF(\$C\$8=\"Imperial\",D21,B21)", if (isImp) activeCountry.jurisdiction.minDuctVelocityMs * 196.8504 else activeCountry.jurisdiction.minDuctVelocityMs, 7)
            formulaStrCell("G21", "IF(\$C\$8=\"Imperial\",E21,C21)", if (isImp) "fpm" else "m/s", 4)
            hiddenCountryCell(21)
        })
        // Row 22: Country Max Duct Velocity
        sb.append(row(22, 20.0) {
            strCell("A22", "Country Max Suggested Duct Velocity", 8)
            formulaNumCell("B22", "INDEX('Country Cross-Comparison'!\$O\$5:\$O\$$lastCountryRow,MATCH(\$C\$7,'Country Cross-Comparison'!\$A\$5:\$A\$$lastCountryRow,0))", activeCountry.jurisdiction.maxDuctVelocityMs, 7)
            strCell("C22", "m/s", 4)
            formulaNumCell("D22", "ROUND(B22*196.8504,0)", activeCountry.jurisdiction.maxDuctVelocityMs * 196.8504, 6)
            strCell("E22", "fpm", 4)
            formulaNumCell("F22", "IF(\$C\$8=\"Imperial\",D22,B22)", if (isImp) activeCountry.jurisdiction.maxDuctVelocityMs * 196.8504 else activeCountry.jurisdiction.maxDuctVelocityMs, 7)
            formulaStrCell("G22", "IF(\$C\$8=\"Imperial\",E22,C22)", if (isImp) "fpm" else "m/s", 4)
            hiddenCountryCell(22)
        })
        // Row 23: Country Duct Compliance Check
        sb.append(row(23, 20.0) {
            strCell("A23", "Country Duct Velocity Status", 8)
            formulaStrCell(
                "B23",
                "IF(B20<B21,\"ALERT: BELOW MIN\",IF(B20>B22,\"HIGH VELOCITY\",\"COMPLIANT\"))",
                when {
                    !activeCountry.meetsCountryMinDuctVelocity -> "ALERT: BELOW MIN"
                    activeCountry.exceedsCountryMaxDuctVelocity -> "HIGH VELOCITY"
                    else -> "COMPLIANT"
                },
                9
            )
            strCell("C23", "—", 4)
            formulaStrCell("D23", "B23", if (!activeCountry.meetsCountryMinDuctVelocity) "ALERT: BELOW MIN" else if (activeCountry.exceedsCountryMaxDuctVelocity) "HIGH VELOCITY" else "COMPLIANT", 9)
            strCell("E23", "—", 4)
            formulaStrCell("F23", "B23", if (!activeCountry.meetsCountryMinDuctVelocity) "ALERT: BELOW MIN" else if (activeCountry.exceedsCountryMaxDuctVelocity) "HIGH VELOCITY" else "COMPLIANT", 9)
            strCell("G23", "Check", 4)
            hiddenCountryCell(23)
        })

        // Geometric & Static rows 24..31
        val metrics = listOf(
            MetricRow("Hood Length (L)", effective.hoodLengthM, "m", effective.hoodLengthM * 3.28084, "ft", 7),
            MetricRow("Hood Depth (W)", effective.hoodDepthM, "m", effective.hoodDepthM * 3.28084, "ft", 7),
            MetricRow(
                if (effective.hoodType == HoodType.VENTILATED_CEILING) "Ventilated Ceiling Height" else "Clearance Height (H)",
                if (effective.hoodType == HoodType.VENTILATED_CEILING) effective.ventilatedCeilingHeightM else effective.clearanceHeightM,
                "m",
                (if (effective.hoodType == HoodType.VENTILATED_CEILING) effective.ventilatedCeilingHeightM else effective.clearanceHeightM) * 3.28084,
                "ft",
                7
            ),
            MetricRow("DW172 Canopy Overhang", effective.overhangM * 1000.0, "mm", effective.overhangM * 39.3701, "in", 10),
            MetricRow("Hood Static Pressure Drop (ΔP)", bundle.hoodPressureDropPa.toDouble(), "Pa", bundle.hoodPressureDropPa * 0.00401865, "in.wg", 7),
            MetricRow("Exhaust Spigot Circular (×${spigots.exhaustSpigotCount})", spigots.exhaustCircularDiameterMm.toDouble(), "mm Ø", spigots.exhaustCircularDiameterMm / 25.4, "in Ø", 10),
            MetricRow("PCU Total Extraction (${pcu.numberOfHoodsConnected} Hoods)", pcu.totalExtractionFlowM3h, "m³/h", pcu.totalExtractionFlowCfm, "CFM", 6),
            MetricRow("PCU Fan Total Static Pressure (TSP)", pcu.totalStaticPressurePa.toDouble(), "Pa", pcu.totalStaticPressurePa * 0.00401865, "in.wg", 7)
        )
        metrics.forEachIndexed { i, m ->
            val r = 24 + i
            sb.append(row(r, 20.0) {
                strCell("A$r", m.label, 8)
                numCell("B$r", m.metricVal, m.styleIdx)
                strCell("C$r", m.metricUnit, 4)
                formulaNumCell("D$r", "ROUND(${m.impFactor}*B$r,2)", m.imperialVal, m.styleIdx)
                strCell("E$r", m.imperialUnit, 4)
                formulaNumCell("F$r", "IF(\$C\$8=\"Imperial\",D$r,B$r)", if (isImp) m.imperialVal else m.metricVal, m.styleIdx)
                formulaStrCell("G$r", "IF(\$C\$8=\"Imperial\",E$r,C$r)", if (isImp) m.imperialUnit else m.metricUnit, 4)
                hiddenCountryCell(r)
            })
        }

        val maxSafeIndM3h = activeCountry.flowM3PerHour * (supply.maxSafeUntreatedInductionPct / 100.0)
        val maxSafeIndCfm = activeCountry.flowCfm * (supply.maxSafeUntreatedInductionPct / 100.0)
        val recChefZoneM3h = (activeCountry.makeUpAirM3PerHour - maxSafeIndM3h).coerceAtLeast(0.0)
        val recChefZoneCfm = (activeCountry.makeUpAirCfm - maxSafeIndCfm).coerceAtLeast(0.0)

        sb.append(row(32, 20.0) {
            strCell("A32", "Max Safe Untreated Hood Induction Cap", 8)
            formulaNumCell("B32", "ROUND(B16*(G12/100),0)", maxSafeIndM3h, 6)
            strCell("C32", "m³/h", 4)
            formulaNumCell("D32", "ROUND(D16*(G12/100),0)", maxSafeIndCfm, 6)
            strCell("E32", "CFM", 4)
            formulaNumCell("F32", "IF(\$C\$8=\"Imperial\",D32,B32)", if (isImp) maxSafeIndCfm else maxSafeIndM3h, 9)
            formulaStrCell("G32", "IF(\$C\$8=\"Imperial\",E32,C32)", if (isImp) "CFM" else "m³/h", 9)
            hiddenCountryCell(32)
        })
        sb.append(row(33, 20.0) {
            strCell("A33", "Recommended Chef-Zone Conditioned MUA", 8)
            formulaNumCell("B33", "MAX(0,B18-B32)", recChefZoneM3h, 6)
            strCell("C33", "m³/h", 4)
            formulaNumCell("D33", "MAX(0,D18-D32)", recChefZoneCfm, 6)
            strCell("E33", "CFM", 4)
            formulaNumCell("F33", "IF(\$C\$8=\"Imperial\",D33,B33)", if (isImp) recChefZoneCfm else recChefZoneM3h, 9)
            formulaStrCell("G33", "IF(\$C\$8=\"Imperial\",E33,C33)", if (isImp) "CFM" else "m³/h", 9)
            hiddenCountryCell(33)
        })
        val dsSheet1 = bundle.ductSizerResult
        val pdSheet1 = bundle.pressureDropResult
        val sheet1ExtraRows = listOf(
            MetricRow(
                "Optimum Main Duct Velocity (Code)",
                primary.optimumDuctVelocityMs,
                "m/s",
                primary.optimumDuctVelocityMs * 196.8504,
                "fpm",
                7
            ),
            MetricRow(
                "Optimum Hood Spigot Exhaust Velocity",
                spigots.optimumExhaustSpigotVelocityMs,
                "m/s",
                spigots.optimumExhaustSpigotVelocityMs * 196.8504,
                "fpm",
                7
            ),
            MetricRow(
                "Supply Through Hood Flow (0 if Off)",
                supply.hoodIntegratedSupplyM3h,
                "m³/h",
                supply.hoodIntegratedSupplyCfm,
                "CFM",
                6
            ),
            MetricRow(
                if (supply.kitchenLayout == com.example.domain.KitchenLayoutType.BACK_OF_HOUSE)
                    "BOH 15% Negative Pressure Transfer"
                else
                    "Open Kitchen Work-Area Supply (${supply.recommendedWorkAreaSupplyPct}%)",
                supply.recommendedWorkAreaSupplyM3h,
                "m³/h",
                supply.recommendedWorkAreaSupplyCfm,
                "CFM",
                6
            ),
            MetricRow(
                "Inward Transfer Air (Odor Containment)",
                supply.recommendedDiningTransferAirM3h,
                "m³/h",
                supply.recommendedDiningTransferAirCfm,
                "CFM",
                6
            ),
            MetricRow(
                "Sized Main Duct @ ${fmt1(dsSheet1?.targetVelocityMs ?: primary.ductVelocityMs)} m/s",
                (dsSheet1?.recommendedCircularDiameterMm ?: spigots.exhaustCircularDiameterMm).toDouble(),
                "mm Ø",
                (dsSheet1?.recommendedCircularDiameterMm ?: spigots.exhaustCircularDiameterMm) / 25.4,
                "in Ø",
                10
            ),
            MetricRow(
                "External Duct & Fittings ΔP (Darcy)",
                (pdSheet1?.totalExternalDuctAndFittingsPa ?: pcu.ductworkAndDischargeLossPa).toDouble(),
                "Pa",
                (pdSheet1?.totalExternalDuctAndFittingsPa ?: pcu.ductworkAndDischargeLossPa) * 0.00401865,
                "in.wg",
                7
            ),
            MetricRow(
                "Calculated Fan ESP (Duct + Hood)",
                (pdSheet1?.calculatedFanEspPa ?: pcu.externalStaticPressurePa).toDouble(),
                "Pa",
                (pdSheet1?.calculatedFanEspPa ?: pcu.externalStaticPressurePa) * 0.00401865,
                "in.wg",
                7
            )
        )
        for (r in 34..lastCountryRow) {
            val extraIdx = r - 34
            val m = sheet1ExtraRows.getOrNull(extraIdx)
            sb.append(row(r, 20.0) {
                if (m != null) {
                    strCell("A$r", m.label, 8)
                    numCell("B$r", m.metricVal, m.styleIdx)
                    strCell("C$r", m.metricUnit, 4)
                    numCell("D$r", m.imperialVal, m.styleIdx)
                    strCell("E$r", m.imperialUnit, 4)
                    formulaNumCell("F$r", "IF(\$C\$8=\"Imperial\",D$r,B$r)", if (isImp) m.imperialVal else m.metricVal, m.styleIdx)
                    formulaStrCell("G$r", "IF(\$C\$8=\"Imperial\",E$r,C$r)", if (isImp) m.imperialUnit else m.metricUnit, 4)
                }
                hiddenCountryCell(r)
            })
        }
        val balanceRow = lastCountryRow + 1
        sb.append(row(balanceRow, 28.0) {
            strCell("A$balanceRow", "Pressure & Airflow Balance Rule", 8)
            strCell("B$balanceRow", supply.airflowBalanceHeadline, 9)
            strCell("C$balanceRow", supply.airflowBalanceGuidance, 4)
            strCell("D$balanceRow", "Exhaust: ${fmt0(primary.flowLitersPerSec)} L/s | ${fmt0(primary.flowCfm)} CFM", 4)
            strCell("E$balanceRow", "Opt Spigot ${fmt1(spigots.optimumExhaustSpigotVelocityMs)} m/s", 4)
            strCell("F$balanceRow", spigots.optimumSpigotCodeBasis, 4)
            strCell("G$balanceRow", supply.kitchenLayout.shortLabel, 4)
        })

        sb.append("</sheetData>")
        // Excel Data Validations: Country dropdown ($C$7) & Metric/Imperial toggle ($C$8)
        sb.append("<dataValidations count=\"2\">")
        sb.append("<dataValidation type=\"list\" allowBlank=\"0\" showInputMessage=\"1\" showErrorMessage=\"1\" sqref=\"C7\">")
        sb.append("<formula1>\$AA\$5:\$AA\$$lastCountryRow</formula1>")
        sb.append("</dataValidation>")
        sb.append("<dataValidation type=\"list\" allowBlank=\"0\" showInputMessage=\"1\" showErrorMessage=\"1\" sqref=\"C8\">")
        sb.append("<formula1>\"Metric,Imperial\"</formula1>")
        sb.append("</dataValidation>")
        sb.append("</dataValidations>")
        sb.append("</worksheet>")
        return sb.toString()
    }

    private data class MetricRow(
        val label: String,
        val metricVal: Double,
        val metricUnit: String,
        val imperialVal: Double,
        val imperialUnit: String,
        val styleIdx: Int
    ) {
        val impFactor: String
            get() = when (metricUnit) {
                "m" -> "3.28084"
                "mm", "mm Ø" -> "0.0393701"
                "Pa" -> "0.00401865"
                "m³/h" -> "0.588578"
                else -> "1.0"
            }
    }

    private fun buildCountryCrossComparisonSheetXml(bundle: FullCalculationBundle): String {
        val isImp = bundle.input.unitSystem == DimensionUnitSystem.IMPERIAL
        val sb = StringBuilder()
        sb.append(sheetHeader(frozenRow = 4))
        sb.append("<cols>")
        sb.append(colDef(1, 1, 28.0))
        sb.append(colDef(2, 2, 10.0))
        sb.append(colDef(3, 3, 44.0))
        sb.append(colDef(4, 4, 34.0))
        sb.append(colDef(5, 5, 34.0))
        sb.append(colDef(6, 10, 14.0))
        sb.append(colDef(11, 17, 13.0))
        sb.append(colDef(18, 18, 16.0))
        sb.append(colDef(19, 20, 28.0))
        sb.append(colDef(21, 21, 22.0))
        sb.append(colDef(22, 22, 14.0))
        sb.append(colDef(23, 24, 28.0))
        sb.append(colDef(25, 25, 48.0))
        sb.append("</cols>")
        sb.append("<sheetData>")

        sb.append(row(1, 26.0) {
            strCell("A1", "COUNTRY CODES & INTERNATIONAL STANDARDS CROSS-COMPARISON MATRIX", 1)
            for (c in 2..25) strCell("${colLetter(c)}1", "", 1)
        })
        sb.append(row(2, 19.0) {
            strCell("A2", "Project: ${bundle.input.projectName} | Position: ${bundle.input.hoodPositionNumber} | Hood: ${fmt2(bundle.effectiveInput.hoodLengthM)}m × ${fmt2(bundle.effectiveInput.hoodDepthM)}m", 8)
            strCell("B2", "Unit Mode", 8)
            formulaStrCell("C2", "'Dashboard & Inputs'!\$C\$8", if (isImp) "Imperial" else "Metric", 5)
            strCell("D2", "Selected Country", 8)
            formulaStrCell("E2", "'Dashboard & Inputs'!\$C\$7", bundle.input.selectedCountry.countryName, 5)
        })

        sb.append(row(4, 28.0) {
            val headers = listOf(
                "Country / Jurisdiction", "Code", "Governing Codes & Regulations",
                "Calculation Method", "Governing Criterion", "Flow (m³/h)",
                "Flow (CFM)", "Flow (L/s)", "Active Unit Flow", "Active Unit",
                "Face Vel (m/s)", "Duct Vel (m/s)", "Duct Vel (fpm)",
                "Min Duct (m/s)", "Max Duct (m/s)", "MUA (m³/h)", "MUA (CFM)", "Duct Status",
                "Climate & Weather Zone", "Typical Weather Range", "Untreated Hood Verdict",
                "Max Safe Ind. (%)", "Safe Induction Temp", "Intake Filtration",
                "Supply Air & Chef Comfort Strategy"
            )
            headers.forEachIndexed { idx, title ->
                strCell("${colLetter(idx + 1)}4", title, 3)
            }
        })

        val isSolidOrCondensate = com.example.domain.KitchenHoodCalculator.isSolidFuelActive(bundle.effectiveInput) ||
            bundle.effectiveInput.hoodType == HoodType.CONDENSATE_HOOD ||
            bundle.effectiveInput.hoodType == HoodType.TYPE_II_HEAT_EXHAUST

        bundle.allCountryResults.forEachIndexed { idx, res ->
            val r = 5 + idx
            val j = res.jurisdiction
            val wp = j.weatherSupplyProfile
            val effectiveVerdictShort = if (isSolidOrCondensate) {
                com.example.domain.UntreatedInductionVerdict.NOT_PERMITTED_APPLIANCE.shortLabel
            } else {
                wp.baseInductionVerdict.shortLabel
            }
            val effectiveMaxPct = if (isSolidOrCondensate) 0 else wp.maxSafeUntreatedInductionPct
            val isSelected = j == bundle.input.selectedCountry
            val textStyle = if (isSelected) 5 else 4
            val statusText = when {
                !res.meetsCountryMinDuctVelocity -> "BELOW MIN"
                res.exceedsCountryMaxDuctVelocity -> "ABOVE MAX"
                else -> "PASS"
            }
            sb.append(row(r, 34.0) {
                strCell("A$r", j.countryName, if (isSelected) 5 else 8)
                strCell("B$r", j.shortCode, textStyle)
                strCell("C$r", j.governingCodes, textStyle)
                strCell("D$r", j.calculationMethodTitle, textStyle)
                strCell("E$r", res.governingBasis, textStyle)
                numCell("F$r", res.flowM3PerHour, 6)
                formulaNumCell("G$r", "ROUND(F$r/1.6990108,0)", res.flowCfm, 6)
                formulaNumCell("H$r", "ROUND(F$r/3.6,0)", res.flowLitersPerSec, 6)
                formulaNumCell("I$r", "IF('Dashboard & Inputs'!\$C\$8=\"Imperial\",G$r,F$r)", if (isImp) res.flowCfm else res.flowM3PerHour, 9)
                formulaStrCell("J$r", "IF('Dashboard & Inputs'!\$C\$8=\"Imperial\",\"CFM\",\"m³/h\")", if (isImp) "CFM" else "m³/h", 9)
                numCell("K$r", res.faceVelocityMs, 7)
                numCell("L$r", res.ductVelocityMs, 7)
                formulaNumCell("M$r", "ROUND(L$r*196.8504,0)", res.ductVelocityFpm, 6)
                numCell("N$r", j.minDuctVelocityMs, 7)
                numCell("O$r", j.maxDuctVelocityMs, 7)
                numCell("P$r", res.makeUpAirM3PerHour, 6)
                formulaNumCell("Q$r", "ROUND(P$r/1.6990108,0)", res.makeUpAirCfm, 6)
                formulaStrCell("R$r", "IF(L$r<N$r,\"BELOW MIN\",IF(L$r>O$r,\"ABOVE MAX\",\"PASS\"))", statusText, 9)
                strCell("S$r", wp.climateZoneTitle, textStyle)
                strCell("T$r", wp.typicalWeatherRange, textStyle)
                strCell("U$r", effectiveVerdictShort, textStyle)
                numCell("V$r", effectiveMaxPct.toDouble(), 6)
                strCell("W$r", wp.recommendedInductionTempRange, textStyle)
                strCell("X$r", wp.intakeFiltrationSpec, textStyle)
                strCell("Y$r", wp.countrySupplyAirStrategy, textStyle)
            })
        }

        // Core 5 Engineering Methods Cross-Check below (dynamically placed after all country rows)
        val stdBannerRow = 4 + bundle.allCountryResults.size + 2
        val stdHeaderRow = stdBannerRow + 1
        sb.append(row(stdBannerRow, 22.0) {
            strCell("A$stdBannerRow", "5-STANDARD CORE ENGINEERING METHODS CROSS-CHECK", 2)
            for (c in 2..25) strCell("${colLetter(c)}$stdBannerRow", "", 2)
        })
        sb.append(row(stdHeaderRow, 24.0) {
            val headers = listOf(
                "Engineering Standard", "Edition", "Region", "Formula Basis", "Governing Criterion",
                "Flow (m³/h)", "Flow (CFM)", "Flow (L/s)", "Active Unit Flow", "Active Unit",
                "Face Vel (m/s)", "Duct Vel (m/s)", "Duct Vel (fpm)",
                "Capture (m/s)", "Convective (kW)", "MUA (m³/h)", "MUA (CFM)", "Status"
            )
            headers.forEachIndexed { idx, title ->
                strCell("${colLetter(idx + 1)}$stdHeaderRow", title, 3)
            }
        })
        bundle.allStandardResults.forEachIndexed { idx, res ->
            val r = stdHeaderRow + 1 + idx
            sb.append(row(r, 24.0) {
                strCell("A$r", res.standard.fullTitle, 8)
                strCell("B$r", res.standard.editionLabel, 4)
                strCell("C$r", res.standard.region, 4)
                strCell("D$r", res.standard.formulaSummary, 4)
                strCell("E$r", res.governingBasis, 4)
                numCell("F$r", res.flowM3PerHour, 6)
                formulaNumCell("G$r", "ROUND(F$r/1.6990108,0)", res.flowCfm, 6)
                formulaNumCell("H$r", "ROUND(F$r/3.6,0)", res.flowLitersPerSec, 6)
                formulaNumCell("I$r", "IF('Dashboard & Inputs'!\$C\$8=\"Imperial\",G$r,F$r)", if (isImp) res.flowCfm else res.flowM3PerHour, 9)
                formulaStrCell("J$r", "IF('Dashboard & Inputs'!\$C\$8=\"Imperial\",\"CFM\",\"m³/h\")", if (isImp) "CFM" else "m³/h", 9)
                numCell("K$r", res.faceVelocityMs, 7)
                numCell("L$r", res.ductVelocityMs, 7)
                formulaNumCell("M$r", "ROUND(L$r*196.8504,0)", res.ductVelocityFpm, 6)
                numCell("N$r", res.captureVelocityMs, 7)
                numCell("O$r", res.sensibleConvectiveKw, 10)
                numCell("P$r", res.makeUpAirM3PerHour, 6)
                formulaNumCell("Q$r", "ROUND(P$r/1.6990108,0)", res.makeUpAirCfm, 6)
                strCell("R$r", res.ductVelocityStatus.label, 4)
            })
        }

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun buildEquipmentSpigotsPcuSheetXml(bundle: FullCalculationBundle): String {
        val input = bundle.input
        val spigots = bundle.spigotSizing
        val pcu = bundle.pcuResult
        val supply = bundle.supplyAirResult
        val isImp = input.unitSystem == DimensionUnitSystem.IMPERIAL

        val sb = StringBuilder()
        sb.append(sheetHeader(frozenRow = 3))
        sb.append("<cols>")
        sb.append(colDef(1, 1, 34.0))
        sb.append(colDef(2, 2, 16.0))
        sb.append(colDef(3, 7, 16.0))
        sb.append("</cols>")
        sb.append("<sheetData>")

        sb.append(row(1, 26.0) {
            strCell("A1", "DW172 APPLIANCE SCHEDULE, SPIGOTS & PCU SIZER", 1)
            for (c in 2..7) strCell("${colLetter(c)}1", "", 1)
        })
        sb.append(row(2, 20.0) {
            strCell("A2", "DW172 Equipment List", 2)
            for (c in 2..7) strCell("${colLetter(c)}2", "", 2)
        })
        sb.append(row(3, 24.0) {
            val hdr = listOf("Equipment Description", "Fuel", "Qty", "Length (mm / in)", "Depth (mm / in)", "Unit kW", "Total kW")
            hdr.forEachIndexed { i, t -> strCell("${colLetter(i + 1)}3", t, 3) }
        })

        val apps = if (input.useApplianceSchedule) input.appliances else emptyList()
        var r = 4
        if (apps.isEmpty()) {
            sb.append(row(r, 20.0) {
                strCell("A$r", "Manual Thermal Load Mode", 4)
                strCell("B$r", input.fuelType.shortLabel, 4)
                numCell("C$r", 1.0, 6)
                numCell("D$r", bundle.effectiveInput.hoodLengthM * 1000.0, 6)
                numCell("E$r", bundle.effectiveInput.hoodDepthM * 1000.0, 6)
                numCell("F$r", input.manualTotalKw, 10)
                formulaNumCell("G$r", "C$r*F$r", input.manualTotalKw, 10)
            })
            r++
        } else {
            apps.forEach { app ->
                val activeLen = if (isImp) app.lengthMm / 25.4 else app.lengthMm
                val activeDep = if (isImp) app.depthMm / 25.4 else app.depthMm
                val hpFlag = if (app.highPressureSteam) " | HP Steam" else ""
                val secFlag = if (app.isSpecialNonDw172Equipment) "Special (${app.dw172StatusBadge})" else "DW/172:2018 (Status A)"
                val areaC = app.activeDw172CoeffM3sPerM2()?.let { "${fmt2(it)} m³/s/m²" } ?: if (app.requiresManufacturerData) "Mfr Data" else "Duty Factor"
                sb.append(row(r, 20.0) {
                    strCell("A$r", "${app.name} [$secFlag | $areaC | ${fmt2(app.airflowCoefficient)}×$hpFlag]", 4)
                    strCell("B$r", app.fuelType.shortLabel, 4)
                    numCell("C$r", app.quantity.toDouble(), 6)
                    formulaNumCell("D$r", "IF('Dashboard & Inputs'!\$C\$8=\"Imperial\",ROUND(${app.lengthMm}/25.4,1),${app.lengthMm})", activeLen, 10)
                    formulaNumCell("E$r", "IF('Dashboard & Inputs'!\$C\$8=\"Imperial\",ROUND(${app.depthMm}/25.4,1),${app.depthMm})", activeDep, 10)
                    numCell("F$r", app.powerKw, 10)
                    formulaNumCell("G$r", "C$r*F$r", app.powerKw * app.quantity, 10)
                })
                r++
            }
        }
        val lastEquipRow = r - 1
        sb.append(row(r, 22.0) {
            strCell("A$r", "TOTAL CONNECTED EQUIPMENT", 8)
            strCell("B$r", "—", 8)
            formulaNumCell("C$r", "SUM(C4:C$lastEquipRow)", apps.sumOf { it.quantity }.toDouble().coerceAtLeast(1.0), 6)
            strCell("D$r", "Overhang: +${bundle.hoodRecommendation.recommendedOverhangMm} mm", 8)
            strCell("E$r", bundle.hoodRecommendation.suggestedHoodType.shortLabel, 8)
            strCell("F$r", "Total kW", 8)
            formulaNumCell("G$r", "SUM(G4:G$lastEquipRow)", input.effectiveConnectedKw, 10)
        })
        r++
        sb.append(row(r, 22.0) {
            strCell("A$r", "GOVERNING MAX EQUIPMENT COEFFICIENT", 8)
            strCell("B$r", "${fmt2(bundle.primaryResult.maxEquipmentCoefficient)}×", 9)
            strCell("C$r", bundle.primaryResult.governingCoefficientEquipment, 4)
            strCell("D$r", "Applied to Standards & 37 Countries", 4)
        })
        r += 2

        // Hood Elevation, Method of Installation & RCP Intersection Block
        val effectiveIn = bundle.effectiveInput
        val geom = bundle.installationGeometry
        sb.append(row(r, 22.0) {
            strCell("A$r", "HOOD ELEVATION, METHOD OF INSTALLATION & RCP INTERSECTION DETAILS", 2)
            for (c in 2..7) strCell("${colLetter(c)}$r", "", 2)
        })
        r++
        val installRows = listOf(
            "Hood L × W × Body Height" to "${fmt2(effectiveIn.hoodLengthM)} m × ${fmt2(effectiveIn.hoodDepthM)} m × ${effectiveIn.hoodBodyHeightMm} mm (${fmt0(effectiveIn.hoodLengthM * 1000)} × ${fmt0(effectiveIn.hoodDepthM * 1000)} mm)",
            "Installation Height (AFFL) & Clearance H" to "${fmt2(geom.installationHeightAfflM)} m AFFL (Hob ${fmt2(geom.applianceWorkingHeightM)} m + Clearance H = ${fmt2(geom.clearanceHeightM)} m)",
            "Hood Top Deck & Slab Datum (AFFL)" to "Hood Top ${fmt2(geom.hoodTopElevationAfflM)} m AFFL | Structural Slab ${fmt2(geom.slabHeightAfflM)} m AFFL",
            "RCP Ceiling Height & Interface" to "${fmt2(geom.rcpCeilingHeightAfflM)} m AFFL — ${geom.rcpIntersectionType.label}",
            "Infill Skirt / Recessed Plenum" to when {
                geom.infillSkirtHeightMm > 0 -> "Exposed Vertical SS Infill Skirt = ${geom.infillSkirtHeightMm} mm"
                geom.recessedIntoPlenumMm > 0 -> "Recessed Above RCP Plenum = ${geom.recessedIntoPlenumMm} mm"
                else -> "Flush Alignment at RCP Plane (0 mm gap)"
            },
            "Method of Installation" to geom.methodOfInstallationTitle,
            "RCP Intersection Engineering Note" to geom.rcpIntersectionDetail
        )
        installRows.forEach { (k, v) ->
            sb.append(row(r, 24.0) {
                strCell("A$r", k, 8)
                strCell("B$r", v, 4)
            })
            r++
        }
        r++

        // Spigot Sizing, Optimum Velocities & Supply/Pressure Balance Block
        val primaryRes = bundle.primaryResult
        sb.append(row(r, 22.0) {
            strCell("A$r", "EXHAUST FLOWS, OPTIMUM SPIGOT VELOCITIES & PRESSURE BALANCE", 2)
            for (c in 2..7) strCell("${colLetter(c)}$r", "", 2)
        })
        r++
        val spigotRows = listOf(
            listOf(
                "Required Hood Exhaust Flow",
                "${fmt0(primaryRes.flowM3PerHour)} m³/h",
                "${fmt0(primaryRes.flowLitersPerSec)} L/s",
                "${fmt0(primaryRes.flowCfm)} CFM",
                "${fmt2(primaryRes.ductVelocityMs)} m/s (${fmt0(primaryRes.ductVelocityFpm)} fpm)"
            ),
            listOf(
                "Optimum Velocities (Code Envelope)",
                "Main Duct Opt ${fmt1(primaryRes.optimumDuctVelocityMs)} m/s",
                "Hood Spigot Opt ${fmt1(spigots.optimumExhaustSpigotVelocityMs)} m/s",
                "Range ${fmt1(spigots.codeMinSpigotVelocityMs)}–${fmt1(spigots.codeMaxSpigotVelocityMs)} m/s",
                spigots.optimumSpigotCodeBasis
            ),
            listOf(
                "Exhaust Spigots (${spigots.exhaustSpigotCount}×)",
                "Circular Ø${spigots.exhaustCircularDiameterMm} mm (${fmt2(spigots.exhaustCircularVelocityMs)} m/s)",
                "Rect ${spigots.exhaustRectWidthMm}×${spigots.exhaustRectHeightMm} mm (${fmt2(spigots.exhaustRectVelocityMs)} m/s)",
                "Opt ${fmt1(spigots.optimumExhaustSpigotVelocityMs)} m/s",
                "Max Main ≤ ${fmt1(spigots.maxMainExhaustDuctVelocityMs)} m/s"
            ),
            listOf(
                "Supply Spigots (${spigots.supplySpigotCount}×)",
                "Circular Ø${spigots.supplyCircularDiameterMm} mm (${fmt2(spigots.supplyCircularVelocityMs)} m/s)",
                "Rect ${spigots.supplyRectWidthMm}×${spigots.supplyRectHeightMm} mm (${fmt2(spigots.supplyRectVelocityMs)} m/s)",
                "Opt ${fmt1(spigots.optimumSupplySpigotVelocityMs)} m/s",
                "Max Main ≤ ${fmt1(spigots.maxMainSupplyDuctVelocityMs)} m/s"
            ),
            listOf(
                "Supply Air (${supply.kitchenLayout.shortLabel})",
                "${fmt0(supply.mechanicalSupplyM3h)} m³/h (${fmt0(supply.mechanicalSupplyLs)} L/s)",
                "${fmt0(supply.mechanicalSupplyCfm)} CFM",
                supply.deliveryMethod.shortLabel,
                if (supply.supplyThroughHood) "Hood Supply: ${fmt0(supply.hoodIntegratedSupplyM3h)} m³/h (${fmt0(supply.hoodIntegratedSupplyCfm)} CFM @ ${fmt2(supply.hoodIntegratedSlotVelocityMs)} m/s)" else "100% External Diffusers"
            ),
            listOf(
                supply.airflowBalanceHeadline,
                if (supply.kitchenLayout == com.example.domain.KitchenLayoutType.BACK_OF_HOUSE)
                    "Neg Press ${supply.negativePressurePct}% (${fmt0(supply.transferAirM3h)} m³/h)"
                else
                    "Work Area ${supply.recommendedWorkAreaSupplyPct}%: ${fmt0(supply.recommendedWorkAreaSupplyM3h)} m³/h",
                if (supply.kitchenLayout == com.example.domain.KitchenLayoutType.BACK_OF_HOUSE)
                    "${fmt0(supply.transferAirLs)} L/s | ${fmt0(supply.transferAirCfm)} CFM"
                else
                    "Transfer ${supply.recommendedDiningTransferAirPct}%: ${fmt0(supply.recommendedDiningTransferAirM3h)} m³/h",
                supply.targetNegativePressurePa,
                supply.airflowBalanceGuidance
            ),
            listOf(
                "Main Exhaust Duct Input",
                if (input.ductShape == DuctShape.RECTANGULAR) "${fmt0(input.ductWidthMm)}×${fmt0(input.ductHeightMm)} mm Rect" else "Ø${fmt0(input.ductDiameterMm)} mm Round",
                "${fmt2(primaryRes.ductVelocityMs)} m/s",
                "${fmt0(primaryRes.ductVelocityFpm)} fpm",
                primaryRes.ductVelocityStatus.label
            )
        )
        spigotRows.forEach { cols ->
            sb.append(row(r, 24.0) {
                cols.forEachIndexed { idx, text ->
                    strCell("${colLetter(idx + 1)}$r", text, if (idx == 0) 8 else 4)
                }
            })
            r++
        }
        r++

        // PCU Selector & Sizer Block
        sb.append(row(r, 22.0) {
            strCell("A$r", "POLLUTION CONTROL UNIT (PCU) SELECTOR & SIZER", 2)
            for (c in 2..7) strCell("${colLetter(c)}$r", "", 2)
        })
        r++
        val pcuIn = input.pcuInput
        val pcuMetaRows = listOf(
            "Connected Hoods / Total Flow" to "${pcu.numberOfHoodsConnected} Hood(s)  |  ${fmt0(pcu.totalExtractionFlowM3h)} m³/h (${fmt0(pcu.totalExtractionFlowCfm)} CFM / ${fmt0(pcu.totalExtractionFlowLs)} L/s)",
            "Hood Pressure Drop & Fan ESP" to "Hood ΔP ${pcu.hoodPressureDropPa} Pa + External Loss ${pcu.ductworkAndDischargeLossPa} Pa = ESP ${pcu.externalStaticPressurePa} Pa",
            "PCU Internal ΔP & Fan TSP" to "PCU Internal ${pcu.pcuInternalStaticPressurePa} Pa → Total Static Pressure (TSP) = ${pcu.totalStaticPressurePa} Pa",
            "Selected PCU Modules" to "Pre-Filter: ${pcuIn.preFilter.label} | Bag: ${if (pcuIn.bagFilterEnabled) "Yes" else "No"} | UVC: ${if (pcuIn.uvcFilterEnabled) "Yes" else "No"} | ESP: ${if (pcuIn.espEnabled) "Yes" else "No"} | HEPA: ${if (pcuIn.hepaFilterEnabled) "Yes" else "No"} | Carbon: ${pcuIn.carbonFilter.label}",
            "Fan & VFD Selection" to "${if (pcuIn.fanEnabled) "${pcuIn.fanType.label} (${fmt1(pcu.recommendedMotorKw)} kW)" else "Fan Omitted"} | VFD: ${if (pcuIn.fanEnabled && pcuIn.vfdEnabled) "Yes (${fmt1(pcu.recommendedVfdKw)} kW)" else "No"}",
            "Cabinet Dimensions & Grid" to "${pcu.cabinetLengthMm} × ${pcu.cabinetWidthMm} × ${pcu.cabinetHeightMm} mm (L×W×H) | ${pcu.gridColumns}W×${pcu.gridRows}H (${pcu.filterCellCount} cells @ ${fmt2(pcu.pcuFaceVelocityMs)} m/s) | Ø${pcu.spigotDiameterMm} mm"
        )
        pcuMetaRows.forEach { (k, v) ->
            sb.append(row(r, 22.0) {
                strCell("A$r", k, 8)
                strCell("B$r", v, 4)
            })
            r++
        }
        r++
        sb.append(row(r, 22.0) {
            strCell("A$r", "PCU Module Stage", 3)
            strCell("B$r", "Pressure Drop (Pa)", 3)
            strCell("C$r", "Module Length (mm)", 3)
            strCell("D$r", "Specification", 3)
        })
        r++
        val pcuStageStart = r
        pcu.stageBreakdown.forEach { st ->
            sb.append(row(r, 20.0) {
                strCell("A$r", st.stageName, 4)
                numCell("B$r", st.pressureDropPa.toDouble(), 6)
                numCell("C$r", st.sectionLengthMm.toDouble(), 6)
                strCell("D$r", st.specDetail, 4)
            })
            r++
        }
        val pcuStageEnd = r - 1
        sb.append(row(r, 22.0) {
            strCell("A$r", "TOTAL PCU INTERNAL ΔP", 8)
            formulaNumCell("B$r", "SUM(B$pcuStageStart:B$pcuStageEnd)", pcu.pcuInternalStaticPressurePa.toDouble(), 9)
            formulaNumCell("C$r", "SUM(C$pcuStageStart:C$pcuStageEnd)", pcu.stageBreakdown.sumOf { it.sectionLengthMm }.toDouble(), 6)
            strCell("D$r", "Add Fan ESP (${pcu.externalStaticPressurePa} Pa) for TSP = ${pcu.totalStaticPressurePa} Pa", 4)
        })
        r += 2

        val scg = bundle.steamCaptureGuidance
        if (scg.hasAnyWarewasherOrSteam) {
            sb.append(row(r, 22.0) {
                strCell("A$r", "HIGH-PRESSURE STEAM WAREWASHING ASSUMPTIONS & ZERO-SPILLAGE CAPTURE", 2)
                for (c in 2..7) strCell("${colLetter(c)}$r", "", 2)
            })
            r++
            sb.append(row(r, 22.0) {
                strCell("A$r", "Steam Containment Targets", 8)
                strCell(
                    "B$r",
                    "Overhang ≥ ${scg.recommendedOverhangMm} mm | Face ≥ ${fmt2(scg.recommendedFaceVelocityMs)} m/s | Capture ≥ ${fmt2(scg.recommendedCaptureVelocityMs)} m/s | Surge ${fmt2(scg.peakSteamSurgeMultiplier)}×",
                    4
                )
            })
            r++
            scg.engineeringAssumptions.forEachIndexed { i, item ->
                sb.append(row(r, 34.0) {
                    strCell("A$r", "Steam Assumption ${i + 1}", 8)
                    strCell("B$r", item, 4)
                })
                r++
            }
            scg.zeroSpillageSuggestions.forEachIndexed { i, tip ->
                sb.append(row(r, 34.0) {
                    strCell("A$r", "Zero-Spillage Suggestion ${i + 1}", 8)
                    strCell("B$r", tip, 4)
                })
                r++
            }
            r++
        }

        // UL 1046 Grease Filter, Duct Sizer (Velocity Selector), Pressure Drop Calculator & Seismic Hanging Load
        val gf = bundle.greaseFilterResult
        val ds = bundle.ductSizerResult
        val sh = bundle.seismicHangingResult
        val pd = bundle.pressureDropResult
        if (gf != null || ds != null || sh != null || pd != null) {
            sb.append(row(r, 22.0) {
                strCell("A$r", "UL 1046 FILTER, DUCT SIZER (VELOCITY SELECTOR), PRESSURE DROP & SEISMIC LOAD", 2)
                for (c in 2..7) strCell("${colLetter(c)}$r", "", 2)
            })
            r++
            if (gf != null) {
                sb.append(row(r, 24.0) {
                    strCell("A$r", "UL 1046 Filter Selection", 8)
                    strCell("B$r", gf.filterType.label, 4)
                    strCell("C$r", "${gf.activeModuleCount}× ${gf.moduleDimensionsLabel}", 4)
                    strCell("D$r", "Vel ${fmt2(gf.faceVelocityMs)} m/s | Clean ${gf.cleanPressureDropPa} / Oper ${gf.operatingPressureDropPa} / Dirty ${gf.dirtyDesignPressureDropPa} Pa", 4)
                    strCell("E$r", gf.complianceStatusLabel, 4)
                })
                r++
            }
            if (ds != null) {
                sb.append(row(r, 24.0) {
                    strCell("A$r", "Duct Sizer (Sel ${fmt1(ds.targetVelocityMs)} m/s / Opt ${fmt1(ds.optimumCodeVelocityMs)} m/s)", 8)
                    strCell("B$r", "Circular Ø${ds.recommendedCircularDiameterMm} mm (${fmt2(ds.circularVelocityMs)} m/s)", 4)
                    strCell("C$r", "Rect ${ds.recommendedRectWidthMm}×${ds.recommendedRectHeightMm} mm (${fmt2(ds.rectVelocityMs)} m/s)", 4)
                    strCell("D$r", "Flow ${fmt0(ds.designFlowM3h)} m³/h | ${fmt0(ds.designFlowLs)} L/s | ${fmt0(ds.designFlowCfm)} CFM | De ${ds.equivalentDiameterMm} mm", 4)
                    strCell("E$r", "Loss ${fmt2(ds.frictionLossPaPerM)} Pa/m (${ds.estimatedTotalRunLossPa} Pa) | ${ds.recommendedSheetGauge}", 4)
                })
                r++
            }
            if (pd != null) {
                sb.append(row(r, 22.0) {
                    strCell("A$r", "PRESSURE DROP CALCULATOR (DARCY-WEISBACH & SYSTEM ESP / TSP)", 2)
                    for (c in 2..7) strCell("${colLetter(c)}$r", "", 2)
                })
                r++
                sb.append(row(r, 24.0) {
                    strCell("A$r", "Duct & Flow Basis", 8)
                    strCell("B$r", pd.ductSpecLabel, 4)
                    strCell("C$r", "${fmt0(pd.airflowM3h)} m³/h | ${fmt0(pd.airflowLs)} L/s | ${fmt0(pd.airflowCfm)} CFM", 4)
                    strCell("D$r", "Vel ${fmt2(pd.ductVelocityMs)} m/s | ${fmt2(pd.frictionLossPaPerM)} Pa/m", 4)
                    strCell("E$r", "ESP ${pd.calculatedFanEspPa} Pa (${fmt2(pd.calculatedFanEspInWg)} in.wg) | TSP ${pd.calculatedFanTspPa} Pa", 9)
                })
                r++
                sb.append(row(r, 20.0) {
                    strCell("A$r", "Pressure Loss Component", 3)
                    strCell("B$r", "Engineering Detail", 3)
                    strCell("C$r", "Pressure Drop (Pa)", 3)
                    strCell("D$r", "Share (%)", 3)
                    strCell("E$r", "Summary", 3)
                })
                r++
                pd.breakdownLines.forEach { line ->
                    sb.append(row(r, 20.0) {
                        strCell("A$r", line.componentName, 4)
                        strCell("B$r", line.detailSpec, 4)
                        numCell("C$r", line.pressureDropPa.toDouble(), 6)
                        numCell("D$r", line.sharePct.toDouble(), 6)
                        strCell("E$r", "${line.pressureDropPa} Pa", 4)
                    })
                    r++
                }
                sb.append(row(r, 22.0) {
                    strCell("A$r", "TOTAL FAN STATIC PRESSURE (ESP / TSP)", 8)
                    strCell("B$r", "Ext Duct ${pd.totalExternalDuctAndFittingsPa} Pa + Hood ${pd.hoodAndFilterDropPa} Pa + PCU ${pd.pcuInternalDropPa} Pa", 4)
                    numCell("C$r", pd.calculatedFanTspPa.toDouble(), 9)
                    strCell("D$r", "ESP ${pd.calculatedFanEspPa} Pa", 8)
                    strCell("E$r", "Shaft ${fmt2(pd.estimatedFanShaftPowerKw)} kW", 4)
                })
                r++
            }
            if (sh != null) {
                sb.append(row(r, 24.0) {
                    strCell("A$r", "Seismic & Hanging Point Load", 8)
                    strCell("B$r", "Total ${fmt0(sh.totalSuspendedWeightKg)} kg (${fmt2(sh.totalSuspendedForceKn)} kN)", 4)
                    strCell("C$r", "Grid ${sh.hangerGridLabel} (≤${sh.maxPointSpacingMm}mm)", 4)
                    strCell("D$r", "${fmt1(sh.staticLoadPerPointKg)} kg/pt (Seismic ${fmt2(sh.seismicCombinedLoadPerPointKn)} kN, SF ${fmt1(sh.rodSafetyFactor)}:1)", 4)
                    strCell("E$r", sh.recommendedAnchorSpec, 4)
                })
                r++
            }
            r++
        }

        // Equipment-Under-Hood Thermal Plume Mini-CFD Analysis
        bundle.thermalPlumeCfd?.let { cfd ->
            sb.append(row(r, 22.0) {
                strCell("A$r", "EQUIPMENT-UNDER-HOOD THERMAL PLUME MINI-CFD ANALYSIS (MAX / MIN ACROSS HOOD)", 2)
                for (c in 2..7) strCell("${colLetter(c)}$r", "", 2)
            })
            r++
            val cfdMeta = listOf(
                listOf(
                    "Max / Min Plume Velocity (m/s)",
                    "Max ${fmt2(cfd.maxPlumeVelocityMs)} m/s",
                    "Min ${fmt2(cfd.minPlumeVelocityMs)} m/s",
                    "Face Vel ${fmt2(cfd.hoodFaceVelocityMs)} m/s",
                    "Capture ${cfd.captureEfficiencyPct}% (${cfd.spillageRiskLabel})"
                ),
                listOf(
                    "Peak / Min Plume Temp (°C) & Load",
                    "Peak ${fmt0(cfd.maxPlumeTempC)} °C",
                    "Min ${fmt0(cfd.minPlumeTempC)} °C",
                    "Convective Q_c ${fmt1(cfd.totalConvectiveLoadKw)} kW",
                    if (cfd.isSpillageSafe) "SPILLAGE CONTAINED" else "CHECK CAPTURE MARGIN"
                )
            )
            cfdMeta.forEach { cols ->
                sb.append(row(r, 22.0) {
                    cols.forEachIndexed { idx, txt ->
                        strCell("${colLetter(idx + 1)}$r", txt, if (idx == 0) 8 else if (idx == 4 && !cfd.isSpillageSafe) 5 else 4)
                    }
                })
                r++
            }
            if (cfd.zones.isNotEmpty()) {
                sb.append(row(r, 22.0) {
                    val hdr = listOf(
                        "Appliance Zone Under Hood",
                        "Fuel & Duty",
                        "Hood Span (%)",
                        "Unit / Conv kW",
                        "Plume Vel (m/s)",
                        "Peak Temp (°C)",
                        "Heat Flux (kW/m²)"
                    )
                    hdr.forEachIndexed { i, title -> strCell("${colLetter(i + 1)}$r", title, 3) }
                })
                r++
                cfd.zones.forEach { z ->
                    val isPeak = z.centerlineVelocityMs >= cfd.maxPlumeVelocityMs - 0.01
                    val rowStyle = if (isPeak) 5 else 4
                    val spanStart = kotlin.math.round(z.startXFraction * 100f).toInt()
                    val spanEnd = kotlin.math.round((z.startXFraction + z.widthFraction) * 100f).toInt()
                    sb.append(row(r, 22.0) {
                        strCell("A$r", z.applianceName, if (isPeak) 5 else 8)
                        strCell("B$r", "${z.fuelLabel} | ${z.duty.shortLabel}", rowStyle)
                        strCell("C$r", "$spanStart% – $spanEnd%", rowStyle)
                        strCell("D$r", "${fmt1(z.powerKw)} / ${fmt1(z.convectiveKw)} kW", rowStyle)
                        numCell("E$r", z.centerlineVelocityMs, 7)
                        numCell("F$r", z.peakPlumeTempC, 6)
                        numCell("G$r", z.heatFluxKwM2, 10)
                    })
                    r++
                }
            }
            cfd.cfdSummaryNotes.forEachIndexed { i, note ->
                sb.append(row(r, 26.0) {
                    strCell("A$r", "CFD Note ${i + 1}", 8)
                    strCell("B$r", note, 4)
                })
                r++
            }
            r++
        }

        // Multi-Kitchen FAHU/PCU, Shared Building FAHU & BMS/Fire Code I/O Block
        val mk = bundle.multiKitchenResult
        if (mk != null) {
            val ak = mk.activeKitchenSummary
            val sf = mk.sharedBuildingFahu
            sb.append(row(r, 22.0) {
                strCell("A$r", "KITCHEN FAHU / PCU & BUILDING-SHARED FAHU MODULATION (${mk.totalKitchenCount} KITCHENS)", 2)
                for (c in 2..7) strCell("${colLetter(c)}$r", "", 2)
            })
            r++
            sb.append(row(r, 22.0) {
                strCell("A$r", "Active Kitchen PCU & FAHU", 8)
                strCell("B$r", "${ak.kitchenName} (${ak.floorLabel}, ${ak.hoodCount} hood)", 4)
                strCell("C$r", "Σ Extract ${fmt0(ak.totalExtractFlowM3h)} m³/h (PCU TSP ${ak.dedicatedPcuResult.totalStaticPressurePa} Pa)", 4)
                strCell("D$r", "Dedicated FAHU ${fmt0(ak.dedicatedFahuSupplyM3h)} m³/h (${fmt1(ak.fahuCoolingTons)} TR)", 4)
                strCell("E$r", "Motor ${fmt1(ak.fahuMotorKw)} kW • ${ak.fahuFiltrationSpec}", 4)
            })
            r++
            sb.append(row(r, 22.0) {
                strCell("A$r", "Building Shared FAHU Mode", 8)
                strCell("B$r", mk.architecture.shortLabel, 4)
                strCell("C$r", "Peak ${fmt0(sf.sumPeakSupplyM3h)} m³/h • Diversified ${fmt0(sf.diversifiedDesignSupplyM3h)} m³/h", 4)
                strCell("D$r", "Master Cooling ${fmt1(sf.masterFahuCoolingTons)} TR (${fmt1(sf.masterFahuCoolingKw)} kW)", 4)
                strCell("E$r", "Master VFD ${fmt1(sf.masterFahuVfdKw)} kW • Static SP ${sf.ductStaticPressureSetpointPa} Pa", 4)
            })
            r++
            sf.bmsAndFireIoSchedule.forEach { pt ->
                sb.append(row(r, 24.0) {
                    strCell("A$r", "${pt.tag} [${pt.category.code}${if (pt.isLifeSafetyHardwired) " FIRE" else ""}]", 8)
                    strCell("B$r", pt.pointName, 4)
                    strCell("C$r", pt.engineeringAction, 4)
                    strCell("D$r", pt.codeReference, 4)
                })
                r++
            }
            r++
        }

        // Ventless (Recirculating) Hood Gas Prohibition, Insisted-Gas Precautions & Inbuilt UL 300 Suppression
        bundle.ventlessGuidance?.let { vg ->
            sb.append(row(r, 24.0) {
                strCell("A$r", "VENTLESS (RECIRCULATING) HOOD — GAS BAN, INSISTED-GAS PRECAUTIONS & INBUILT UL 300", 2)
                for (c in 2..7) strCell("${colLetter(c)}$r", "", 2)
            })
            r++
            sb.append(row(r, 28.0) {
                strCell("A$r", "Mandatory Inbuilt UL 300", 8)
                strCell("B$r", if (vg.inbuiltFireSuppressionMandatory) "REQUIRED (Factory-Inbuilt UL 300/300A)" else "See AHJ", 4)
                strCell("C$r", vg.fireSuppressionSummary, 4)
                strCell("D$r", if (vg.hasGasEquipmentWarning) "ACTIVE GAS WARNING" else if (vg.hasSolidFuelHazard) "SOLID FUEL PROHIBITED" else "ELECTRIC COMPLIANT", 4)
            })
            r++
            sb.append(row(r, 34.0) {
                strCell("A$r", "Why Gas Is Prohibited", 8)
                strCell("B$r", vg.whyGasIsProhibitedSummary, 4)
                strCell("C$r", vg.whyGasIsProhibitedReasons.joinToString(" | "), 4)
            })
            r++
            vg.insistedGasPrecautions.forEachIndexed { idx, prec ->
                sb.append(row(r, 28.0) {
                    strCell("A$r", "Insisted-Gas Precaution ${idx + 1}", 8)
                    strCell("B$r", prec, 4)
                })
                r++
            }
            sb.append(row(r, 34.0) {
                strCell("A$r", "Ventless Pros", 8)
                strCell("B$r", vg.pros.joinToString(" | "), 4)
            })
            r++
            sb.append(row(r, 34.0) {
                strCell("A$r", "Ventless Cons", 8)
                strCell("B$r", vg.cons.joinToString(" | "), 4)
            })
            r++
            sb.append(row(r, 34.0) {
                strCell("A$r", "Ventless DO'S", 8)
                strCell("B$r", vg.dos.joinToString(" | "), 4)
            })
            r++
            sb.append(row(r, 34.0) {
                strCell("A$r", "Ventless DON'TS", 8)
                strCell("B$r", vg.donts.joinToString(" | "), 4)
            })
            r++
        }

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun buildRegulationsAndScopesSheetXml(
        bundle: FullCalculationBundle,
        detailLevel: ReportDetailLevel = ReportDetailLevel.DETAILED,
        sectionSelection: ReportSectionSelection = ReportSectionSelection(includeCrossComparison = true)
    ): String {
        val input = bundle.input
        val compliancePack = EngineeringReferenceData.compliancePackFor(input.facilitySector, input.selectedCountry)
        val sb = StringBuilder()
        sb.append(sheetHeader(frozenRow = 3))
        sb.append("<cols>")
        sb.append(colDef(1, 1, 26.0))
        sb.append(colDef(2, 2, 14.0))
        sb.append(colDef(3, 3, 44.0))
        sb.append(colDef(4, 4, 72.0))
        sb.append("</cols>")
        sb.append("<sheetData>")

        sb.append(row(1, 26.0) {
            strCell("A1", "FACILITY COMPLIANCE (${detailLevel.shortLabel.uppercase(Locale.US)}), REGULATIONS & CREATOR SAFETY", 1)
            strCell("B1", "", 1)
            strCell("C1", "", 1)
            strCell("D1", "", 1)
        })
        sb.append(row(2, 22.0) {
            strCell("A2", "Category / Region", 3)
            strCell("B2", "Code", 3)
            strCell("C2", "Governing Codes & Standards", 3)
            strCell("D2", "Key Regulatory Requirements / Rules", 3)
        })

        var r = 3
        if (sectionSelection.includeFacilityCompliance) {
        sb.append(row(r, 22.0) {
            strCell("A$r", "FACILITY CODES, RULES, DO'S & DON'TS (${compliancePack.facilityTypeTitle})", 2)
            strCell("B$r", "", 2)
            strCell("C$r", "", 2)
            strCell("D$r", "", 2)
        })
        r++
        compliancePack.governingCodesList.forEach { reg ->
            sb.append(row(r, 38.0) {
                strCell("A$r", reg.codeTitle, 8)
                strCell("B$r", reg.region, 4)
                strCell("C$r", reg.authority, 4)
                strCell("D$r", reg.scopeAndRequirements.joinToString(" | "), 4)
            })
            r++
        }
        compliancePack.hoodDesignRules.forEachIndexed { idx, rule ->
            sb.append(row(r, 34.0) {
                strCell("A$r", "Design Rule ${idx + 1}", 8)
                strCell("B$r", "Rule", 4)
                strCell("C$r", compliancePack.facilityTypeTitle, 4)
                strCell("D$r", rule, 4)
            })
            r++
        }
        compliancePack.dos.forEachIndexed { idx, item ->
            sb.append(row(r, 30.0) {
                strCell("A$r", "DO #${idx + 1}", 8)
                strCell("B$r", "DO", 4)
                strCell("C$r", compliancePack.facilityTypeTitle, 4)
                strCell("D$r", "✓ $item", 4)
            })
            r++
        }
        compliancePack.donts.forEachIndexed { idx, item ->
            sb.append(row(r, 30.0) {
                strCell("A$r", "DON'T #${idx + 1}", 8)
                strCell("B$r", "DON'T", 4)
                strCell("C$r", compliancePack.facilityTypeTitle, 4)
                strCell("D$r", "✗ $item", 4)
            })
            r++
        }
        r++
        } // end sectionSelection.includeFacilityCompliance

        val countriesToPrint = if (detailLevel == ReportDetailLevel.SUMMARY || !sectionSelection.includeCrossComparison) {
            listOf(input.selectedCountry)
        } else {
            CountryJurisdiction.entries
        }
        countriesToPrint.forEach { j ->
            val wp = j.weatherSupplyProfile
            sb.append(row(r, 58.0) {
                strCell("A$r", j.countryName, 8)
                strCell("B$r", j.shortCode, 4)
                strCell("C$r", j.governingCodes, 4)
                strCell(
                    "D$r",
                    "${j.regulatoryHighlights.joinToString(" | ")} | Weather & Supply (${wp.climateZoneTitle}): ${wp.baseInductionVerdict.shortLabel} (Max ${wp.maxSafeUntreatedInductionPct}% @ ${wp.recommendedInductionTempRange}) — ${wp.countrySupplyAirStrategy}",
                    4
                )
            })
            r++
        }

        if (detailLevel == ReportDetailLevel.DETAILED) {
            r++
            sb.append(row(r, 22.0) {
                strCell("A$r", "CONTRACTOR SCOPES OF WORK (GC / MC / KEC / BMS)", 2)
                strCell("B$r", "", 2)
                strCell("C$r", "", 2)
                strCell("D$r", "", 2)
            })
            r++
            bundle.contractorScopes.forEach { sc ->
                sb.append(row(r, 42.0) {
                    strCell("A$r", sc.tradeTitle, 8)
                    strCell("B$r", sc.tradeCode, 4)
                    strCell("C$r", sc.summary, 4)
                    strCell("D$r", sc.responsibilities.joinToString(" | "), 4)
                })
                r++
            }
        }

        r++
        sb.append(row(r, 22.0) {
            strCell("A$r", "HIGHLIGHTED USER INTERVENTIONS & MODIFIED GENERAL NOTES (${bundle.userInterventionNotes.size})", 2)
            strCell("B$r", "", 2)
            strCell("C$r", "", 2)
            strCell("D$r", "", 2)
        })
        r++
        if (bundle.userInterventionNotes.isEmpty()) {
            sb.append(row(r, 26.0) {
                strCell("A$r", "Code Defaults Active", 8)
                strCell("B$r", "0 Overrides", 4)
                strCell("C$r", "Automatic Code Baseline", 4)
                strCell("D$r", "All duct velocities, spigot dimensions, pressure containment ratios, and hood geometries follow standard code defaults without manual user overrides.", 4)
            })
            r++
        } else {
            bundle.userInterventionNotes.forEach { n ->
                sb.append(row(r, 34.0) {
                    strCell("A$r", "[${n.section}] ${n.parameterLabel}", 5)
                    strCell("B$r", if (n.isCodeClamped) "CODE-CLAMPED" else "USER OVERRIDE", 5)
                    strCell("C$r", "${n.previousValue} → ${n.newValue}", 5)
                    strCell("D$r", n.engineeringImpact, 5)
                })
                r++
            }
        }

        r++
        sb.append(row(r, 22.0) {
            strCell("A$r", "GENERAL DISCLAIMER, CREATOR SAFETY & MANDATORY REPORT NOTES", 2)
            strCell("B$r", "", 2)
            strCell("C$r", "", 2)
            strCell("D$r", "", 2)
        })
        r++
        sb.append(row(r, 46.0) {
            strCell("A$r", CREATOR_BETA_LABEL, 8)
            strCell("B$r", "Safety", 4)
            strCell("C$r", "Creator Safety & Liability Notice", 4)
            strCell("D$r", CREATOR_SAFETY_DISCLAIMER, 4)
        })
        r++
        GENERAL_REPORT_NOTES.forEachIndexed { idx, note ->
            sb.append(row(r, 34.0) {
                strCell("A$r", "Mandatory Note ${idx + 1}", 8)
                strCell("B$r", "Notice", 4)
                strCell("C$r", "General Information & Print Disclaimer", 4)
                strCell("D$r", note, 4)
            })
            r++
        }

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet4.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Dashboard &amp; Inputs" sheetId="1" r:id="rId1"/>
    <sheet name="Country Cross-Comparison" sheetId="2" r:id="rId2"/>
    <sheet name="Equipment, Spigots &amp; PCU" sheetId="3" r:id="rId3"/>
    <sheet name="Regulations &amp; Scopes" sheetId="4" r:id="rId4"/>
  </sheets>
  <calcPr calcId="191029" fullCalcOnLoad="1"/>
</workbook>"""

    private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
  <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet4.xml"/>
  <Relationship Id="rId5" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="1">
    <numFmt numFmtId="164" formatCode="#,##0"/>
  </numFmts>
  <fonts count="5">
    <font><sz val="10"/><color rgb="FF0F172A"/><name val="Calibri"/></font>
    <font><b/><sz val="13"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF102347"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FF102347"/><name val="Calibri"/></font>
  </fonts>
  <fills count="7">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF102347"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE9EEF7"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF6ECD4"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF8FAFC"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFECFDF5"/></patternFill></fill>
  </fills>
  <borders count="3">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFCBD5E1"/></left>
      <right style="thin"><color rgb="FFCBD5E1"/></right>
      <top style="thin"><color rgb="FFCBD5E1"/></top>
      <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
      <diagonal/>
    </border>
    <border>
      <left style="medium"><color rgb="FFD4AF37"/></left>
      <right style="medium"><color rgb="FFD4AF37"/></right>
      <top style="medium"><color rgb="FFD4AF37"/></top>
      <bottom style="medium"><color rgb="FFD4AF37"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="11">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="0" fontId="3" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="4" fillId="4" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="2" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="0" fontId="4" fillId="5" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="164" fontId="4" fillId="6" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="2" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
  </cellXfs>
</styleSheet>"""

    private fun sheetHeader(frozenRow: Int): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetViews>
    <sheetView workbookViewId="0">
      <pane ySplit="$frozenRow" topLeftCell="A${frozenRow + 1}" activePane="bottomLeft" state="frozen"/>
    </sheetView>
  </sheetViews>"""

    private fun colDef(min: Int, max: Int, width: Double, hidden: Boolean = false): String =
        "<col min=\"$min\" max=\"$max\" width=\"$width\" customWidth=\"1\"${if (hidden) " hidden=\"1\"" else ""}/>"

    private fun row(index: Int, height: Double, block: StringBuilder.() -> Unit): String {
        val inner = StringBuilder().apply(block).toString()
        return "<row r=\"$index\" ht=\"$height\" customHeight=\"1\">$inner</row>"
    }

    private fun StringBuilder.strCell(ref: String, text: String, style: Int) {
        append("<c r=\"$ref\" s=\"$style\" t=\"inlineStr\"><is><t>${escapeXml(text)}</t></is></c>")
    }

    private fun StringBuilder.numCell(ref: String, value: Double, style: Int) {
        val safeVal = if (value.isFinite()) String.format(Locale.US, "%.4f", value) else "0"
        append("<c r=\"$ref\" s=\"$style\"><v>$safeVal</v></c>")
    }

    private fun StringBuilder.formulaNumCell(ref: String, formula: String, cachedValue: Double, style: Int) {
        val safeVal = if (cachedValue.isFinite()) String.format(Locale.US, "%.4f", cachedValue) else "0"
        append("<c r=\"$ref\" s=\"$style\"><f>${escapeXmlFormula(formula)}</f><v>$safeVal</v></c>")
    }

    private fun StringBuilder.formulaStrCell(ref: String, formula: String, cachedValue: String, style: Int) {
        append("<c r=\"$ref\" s=\"$style\" t=\"str\"><f>${escapeXmlFormula(formula)}</f><v>${escapeXml(cachedValue)}</v></c>")
    }

    private fun colLetter(colNum: Int): String {
        var n = colNum
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun escapeXmlFormula(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '\t', '\n', '\r' -> sb.append(ch)
                else -> if (ch.code >= 0x20) sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                '\t', '\n', '\r' -> sb.append(ch)
                else -> if (ch.code >= 0x20) sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
    private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
    private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
}
