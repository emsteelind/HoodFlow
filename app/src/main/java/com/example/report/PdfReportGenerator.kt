package com.example.report

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.domain.CREATOR_BETA_LABEL
import com.example.domain.CREATOR_SAFETY_DISCLAIMER
import com.example.domain.DuctShape
import com.example.domain.DuctVelocityStatus
import com.example.domain.EngineeringReferenceData
import com.example.domain.FullCalculationBundle
import com.example.domain.GENERAL_REPORT_NOTES
import com.example.domain.HoodType
import com.example.domain.RcpIntersectionType
import com.example.domain.ReportDetailLevel
import com.example.domain.ReportSectionSelection
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)

    fun createShareablePdfFile(
        context: Context,
        bundle: FullCalculationBundle,
        detailLevel: ReportDetailLevel = ReportDetailLevel.DETAILED,
        sectionSelection: ReportSectionSelection = ReportSectionSelection(includeCrossComparison = true)
    ): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safePos = bundle.input.hoodPositionNumber.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "POS01" }
        val levelTag = if (detailLevel == ReportDetailLevel.SUMMARY) "Summary" else "Detailed"
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(reportsDir, "HoodFlow_${safePos}_${levelTag}_$timestamp.pdf")
        FileOutputStream(file).use { out ->
            writePdfToStream(bundle, out, detailLevel, sectionSelection)
        }
        return file
    }

    fun writePdfToUri(
        context: Context,
        uri: Uri,
        bundle: FullCalculationBundle,
        detailLevel: ReportDetailLevel = ReportDetailLevel.DETAILED,
        sectionSelection: ReportSectionSelection = ReportSectionSelection(includeCrossComparison = true)
    ) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            writePdfToStream(bundle, out, detailLevel, sectionSelection)
        } ?: error("Unable to open output stream for selected PDF destination.")
    }

    fun buildShareIntent(context: Context, pdfFile: File, bundle: FullCalculationBundle): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val primary = bundle.primaryResult
        val activeCountry = bundle.activeCountryResult
        val supply = bundle.supplyAirResult
        val dcv = bundle.dcvResult
        val spigots = bundle.spigotSizing
        val pcu = bundle.pcuResult
        val pd = bundle.pressureDropResult
        val summaryText = buildString {
            appendLine("Kitchen Hood Extraction Report — ${bundle.input.projectName}")
            appendLine("$CREATOR_BETA_LABEL | Position: ${bundle.input.hoodPositionNumber} | Tag: ${bundle.input.hoodTag}")
            appendLine("Engineer: ${bundle.input.engineerName.ifBlank { "—" }} | Client: ${bundle.input.clientName.ifBlank { "—" }}")
            appendLine("Jurisdiction: ${activeCountry.jurisdiction.countryName} (${activeCountry.jurisdiction.shortCode}) — ${activeCountry.jurisdiction.governingCodes}")
            appendLine("Country Design Flow: ${fmt0(activeCountry.flowM3PerHour)} m³/h (${fmt0(activeCountry.flowCfm)} CFM / ${fmt0(activeCountry.flowLitersPerSec)} L/s)")
            appendLine("Standard: ${primary.standard.fullTitle} (${primary.standard.editionLabel})")
            appendLine("Hood Type: ${bundle.effectiveInput.hoodType.label} | Treatment: ${bundle.effectiveInput.treatmentOption.label} (${bundle.hoodPressureDropPa} Pa)")
            appendLine("Required Hood Exhaust: ${fmt0(primary.flowM3PerHour)} m³/h | ${fmt0(primary.flowLitersPerSec)} L/s | ${fmt0(primary.flowCfm)} CFM | ${fmt2(primary.ductVelocityMs)} m/s")
            appendLine("Optimum Velocities: Main Duct Opt ${fmt1(primary.optimumDuctVelocityMs)} m/s | Hood Spigot Opt ${fmt1(spigots.optimumExhaustSpigotVelocityMs)} m/s (Face ${fmt2(primary.faceVelocityMs)} m/s, Capture ${fmt2(primary.captureVelocityMs)} m/s)")
            appendLine("Exhaust Spigots: ${spigots.exhaustSpigotCount}× Ø${spigots.exhaustCircularDiameterMm} mm / ${spigots.exhaustRectWidthMm}×${spigots.exhaustRectHeightMm} mm (Opt ${fmt1(spigots.optimumExhaustSpigotVelocityMs)} m/s, Code ${fmt1(spigots.codeMinSpigotVelocityMs)}–${fmt1(spigots.codeMaxSpigotVelocityMs)} m/s)")
            appendLine("Supply Flow (${supply.kitchenLayout.shortLabel}): ${fmt0(supply.mechanicalSupplyM3h)} m³/h | ${fmt0(supply.mechanicalSupplyLs)} L/s | ${fmt0(supply.mechanicalSupplyCfm)} CFM")
            if (supply.supplyThroughHood) {
                appendLine("Supply Through Hood: ${fmt0(supply.hoodIntegratedSupplyM3h)} m³/h | ${fmt0(supply.hoodIntegratedSupplyLs)} L/s | ${fmt0(supply.hoodIntegratedSupplyCfm)} CFM (@ ${fmt2(supply.hoodIntegratedSlotVelocityMs)} m/s)")
            }
            appendLine("Pressure / Transfer Balance: ${supply.airflowBalanceHeadline} — ${supply.airflowBalanceGuidance}")
            if (dcv.enabled) {
                appendLine("DCV: ${dcv.technology.shortLabel} | Idle ${fmt0(dcv.idleFlowM3h)} m³/h (${dcv.turndownPercent}%) | ~${dcv.estimatedFanEnergySavingsPercent}% fan savings")
            }
            if (pd != null) {
                appendLine("Pressure Drop Calc: Ext Duct ${pd.totalExternalDuctAndFittingsPa} Pa | Fan ESP ${pd.calculatedFanEspPa} Pa (${fmt2(pd.calculatedFanEspInWg)} in.wg) | Fan TSP ${pd.calculatedFanTspPa} Pa")
            }
            appendLine("PCU (${pcu.numberOfHoodsConnected} Hoods): ${fmt0(pcu.totalExtractionFlowM3h)} m³/h | ESP ${pcu.externalStaticPressurePa} Pa | TSP ${pcu.totalStaticPressurePa} Pa | Size ${pcu.cabinetLengthMm}×${pcu.cabinetWidthMm}×${pcu.cabinetHeightMm} mm")
        }
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "HoodFlow Report: ${bundle.input.projectName} (${bundle.input.hoodPositionNumber})")
            putExtra(Intent.EXTRA_TEXT, "$summaryText\n${GENERAL_REPORT_NOTES.joinToString(" ")}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun printPdfReport(context: Context, pdfFile: File, bundle: FullCalculationBundle) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "HoodFlow_${bundle.input.hoodPositionNumber.ifBlank { "Report" }}"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                runCatching {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                }.onSuccess {
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure { err ->
                    callback.onWriteFailed(err.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun suggestedFileName(
        bundle: FullCalculationBundle,
        detailLevel: ReportDetailLevel = ReportDetailLevel.DETAILED
    ): String {
        val safeProject = bundle.input.projectName.replace(Regex("[^A-Za-z0-9_-]"), "_").take(20).ifBlank { "Kitchen" }
        val safePos = bundle.input.hoodPositionNumber.replace(Regex("[^A-Za-z0-9_-]"), "_").take(12).ifBlank { "POS01" }
        val levelTag = if (detailLevel == ReportDetailLevel.SUMMARY) "Summary" else "Detailed"
        return "HoodFlow_${safeProject}_${safePos}_${levelTag}.pdf"
    }

    fun writePdfToStream(
        bundle: FullCalculationBundle,
        outputStream: OutputStream,
        detailLevel: ReportDetailLevel = ReportDetailLevel.DETAILED,
        sectionSelection: ReportSectionSelection = ReportSectionSelection(includeCrossComparison = true)
    ) {
        val document = PdfDocument()
        val input = bundle.input
        val compliancePack = EngineeringReferenceData.compliancePackFor(input.facilitySector, input.selectedCountry)
        val isSummaryMode = detailLevel == ReportDetailLevel.SUMMARY
        val effective = bundle.effectiveInput
        val primary = bundle.primaryResult
        val activeCountry = bundle.activeCountryResult
        val supply = bundle.supplyAirResult
        val dcv = bundle.dcvResult
        val rec = bundle.hoodRecommendation
        val spigots = bundle.spigotSizing
        val pcu = bundle.pcuResult
        val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date())

        val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F2942") }
        val cyanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0284C7") }
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BAE6FD")
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2942")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subSectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0284C7")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bigMetricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2942")
            textSize = 15.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 8.2f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val statusColor = when (primary.ductVelocityStatus) {
            DuctVelocityStatus.OPTIMAL -> Color.parseColor("#059669")
            DuctVelocityStatus.LOW_GREASE_TRANSPORT, DuctVelocityStatus.HIGH_VELOCITY -> Color.parseColor("#D97706")
            DuctVelocityStatus.FAIL_NFPA_MIN -> Color.parseColor("#DC2626")
        }
        val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = statusColor
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = 0f

        fun drawFooter(c: Canvas, pNum: Int) {
            c.drawLine(MARGIN_X, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 36f, borderPaint)
            c.drawText(
                "HoodFlow Engineering Report (Beta) • $CREATOR_BETA_LABEL • Verify static pressure & local AHJ",
                MARGIN_X,
                PAGE_HEIGHT - 22f,
                labelPaint
            )
            c.drawText("Page $pNum", PAGE_WIDTH - MARGIN_X - 34f, PAGE_HEIGHT - 22f, labelPaint)
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - 48f) {
                drawFooter(canvas, pageNumber)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = 36f
            }
        }

        fun drawWrappedLines(text: String, paint: Paint, indentX: Float = MARGIN_X + 6f, lineHeight: Float = 12f) {
            val wrapped = wrapText(text, paint, CONTENT_WIDTH - (indentX - MARGIN_X) - 4f)
            ensureSpace(wrapped.size * lineHeight + 4f)
            wrapped.forEach { line ->
                canvas.drawText(line, indentX, y, paint)
                y += lineHeight
            }
        }

        // Top Header Band
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 94f, navyPaint)
        canvas.drawRect(0f, 94f, PAGE_WIDTH.toFloat(), 98f, cyanPaint)
        val titleMode = if (isSummaryMode) "SUMMARY REPORT" else "DETAILED REPORT"
        canvas.drawText("KITCHEN HOOD EXTRACTION, SUPPLY & DCV ($titleMode)", MARGIN_X, 24f, titlePaint)
        canvas.drawText(
            "Facility: ${compliancePack.facilityTypeTitle}  |  ${primary.standard.shortName}  |  $CREATOR_BETA_LABEL",
            MARGIN_X,
            40f,
            headerSubPaint
        )
        canvas.drawText(
            "Project: ${input.projectName.ifBlank { "Untitled" }}  |  Client: ${input.clientName.ifBlank { "—" }}  |  Pos: ${input.hoodPositionNumber.ifBlank { "POS-01" }} (${input.hoodTag.ifBlank { "KH-01" }})",
            MARGIN_X,
            55f,
            headerSubPaint
        )
        canvas.drawText(
            "Consultant: ${input.consultantName.ifBlank { "—" }}  |  Contractor: ${input.equipmentContractorName.ifBlank { "—" }}  |  Engineer: ${input.engineerName.ifBlank { "—" }}",
            MARGIN_X,
            70f,
            headerSubPaint
        )
        canvas.drawText(
            "Jurisdiction: ${activeCountry.jurisdiction.countryName} (${activeCountry.jurisdiction.shortCode})  |  Generated: $dateStr",
            MARGIN_X,
            85f,
            headerSubPaint
        )
        y = 112f

        // Primary Output Hero Metrics Box (Required Exhaust Units, Optimum Velocities, Supply Flow & Pressure Containment)
        val pdHero = bundle.pressureDropResult
        val dsHero = bundle.ductSizerResult
        val heroRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 132f)
        canvas.drawRoundRect(heroRect, 6f, 6f, cardBgPaint)
        canvas.drawRoundRect(heroRect, 6f, 6f, borderPaint)

        val colW = CONTENT_WIDTH / 3f
        val smallBodyPaint = Paint(bodyPaint).apply { textSize = 7.9f }
        val smallValPaint = Paint(valuePaint).apply { textSize = 8.1f }

        // Column 1: Required Hood Exhaust (m3/h, L/s, CFM, m/s)
        canvas.drawText("REQUIRED HOOD EXHAUST", MARGIN_X + 10f, y + 18f, labelPaint)
        canvas.drawText("${fmt0(primary.flowM3PerHour)} m³/h", MARGIN_X + 10f, y + 36f, bigMetricPaint)
        canvas.drawText("${fmt0(primary.flowLitersPerSec)} L/s  |  ${fmt0(primary.flowCfm)} CFM", MARGIN_X + 10f, y + 50f, smallValPaint)
        canvas.drawText("Actual Duct: ${fmt2(primary.ductVelocityMs)} m/s (${fmt0(primary.ductVelocityFpm)} fpm)", MARGIN_X + 10f, y + 63f, smallBodyPaint)

        // Column 2: Optimum Exhaust Velocities (Main & Hood Spigot)
        val c2X = MARGIN_X + colW + 8f
        canvas.drawText("OPTIMUM VELOCITY (CODES)", c2X, y + 18f, labelPaint)
        canvas.drawText("${fmt1(spigots.optimumExhaustSpigotVelocityMs)} m/s Spigot", c2X, y + 36f, bigMetricPaint)
        canvas.drawText("Main Duct Opt: ${fmt1(primary.optimumDuctVelocityMs)} m/s", c2X, y + 50f, smallValPaint)
        canvas.drawText("Face ${fmt2(primary.faceVelocityMs)} | Cap ${fmt2(primary.captureVelocityMs)} m/s", c2X, y + 63f, smallBodyPaint)

        // Column 3: Supply Flow Rate + Supply Through Hood + Negative Pressure / Transfer Balance
        val c3X = MARGIN_X + colW * 2f + 6f
        canvas.drawText("SUPPLY FLOW (${supply.kitchenLayout.shortLabel.uppercase(Locale.US)})", c3X, y + 18f, labelPaint)
        canvas.drawText("${fmt0(supply.mechanicalSupplyM3h)} m³/h", c3X, y + 36f, bigMetricPaint)
        canvas.drawText("${fmt0(supply.mechanicalSupplyLs)} L/s  |  ${fmt0(supply.mechanicalSupplyCfm)} CFM", c3X, y + 50f, smallValPaint)
        val col3Line3 = if (supply.supplyThroughHood) {
            "Hood Supply: ${fmt0(supply.hoodIntegratedSupplyM3h)} m³/h (${fmt0(supply.hoodIntegratedSupplyCfm)} CFM)"
        } else if (supply.kitchenLayout == com.example.domain.KitchenLayoutType.BACK_OF_HOUSE) {
            "BOH ${supply.negativePressurePct}% Neg. Press: ${fmt0(supply.transferAirM3h)} m³/h"
        } else {
            "Work ${supply.recommendedWorkAreaSupplyPct}% + Transfer ${supply.recommendedDiningTransferAirPct}%"
        }
        canvas.drawText(col3Line3, c3X, y + 63f, smallBodyPaint)

        canvas.drawLine(MARGIN_X + 10f, y + 73f, PAGE_WIDTH - MARGIN_X - 10f, y + 73f, borderPaint)
        val pressureLine = supply.airflowBalanceHeadline
        canvas.drawText(
            if (pressureLine.length > 84) pressureLine.take(82) + "…" else pressureLine,
            MARGIN_X + 10f,
            y + 87f,
            smallValPaint
        )
        canvas.drawText(
            "Governing Basis: ${primary.governingBasis.let { if (it.length > 72) it.take(70) + "…" else it }}",
            MARGIN_X + 10f,
            y + 101f,
            smallBodyPaint
        )
        val ductAndPdStrip = buildString {
            append("Status: ${primary.ductVelocityStatus.label}")
            if (dsHero != null) {
                append("  |  Sized @ ${fmt1(dsHero.targetVelocityMs)} m/s: Ø${dsHero.recommendedCircularDiameterMm}mm / ${dsHero.recommendedRectWidthMm}×${dsHero.recommendedRectHeightMm}mm")
            }
            if (pdHero != null) {
                append("  |  ESP ${pdHero.calculatedFanEspPa} Pa")
            }
        }
        canvas.drawText(
            if (ductAndPdStrip.length > 94) ductAndPdStrip.take(92) + "…" else ductAndPdStrip,
            MARGIN_X + 10f,
            y + 117f,
            statusPaint
        )
        y += 146f

        // Highlighted User Interventions / Modified General Notes Banner (both Summary & Detailed)
        if (bundle.userInterventionNotes.isNotEmpty()) {
            val warnBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF3C7") }
            val warnBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D97706")
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
            }
            val warnTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#92400E")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val warnBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#78350F")
                textSize = 8.1f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val warnBoldPaint = Paint(warnBodyPaint).apply {
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }

            ensureSpace(58f)
            val bannerTop = y
            canvas.drawRoundRect(
                RectF(MARGIN_X, bannerTop, PAGE_WIDTH - MARGIN_X, bannerTop + 20f),
                4f,
                4f,
                warnBgPaint
            )
            canvas.drawRoundRect(
                RectF(MARGIN_X, bannerTop, PAGE_WIDTH - MARGIN_X, bannerTop + 20f),
                4f,
                4f,
                warnBorderPaint
            )
            canvas.drawText(
                "⚠ HIGHLIGHTED USER INTERVENTIONS & MODIFIED GENERAL NOTES (${bundle.userInterventionNotes.size})",
                MARGIN_X + 8f,
                bannerTop + 13.5f,
                warnTitlePaint
            )
            y = bannerTop + 28f
            bundle.userInterventionNotes.forEachIndexed { idx, note ->
                val badge = if (note.isCodeClamped) " [CODE-CLAMPED]" else ""
                drawWrappedLines(
                    "${idx + 1}. [${note.section}] ${note.parameterLabel}: ${note.previousValue} → ${note.newValue}$badge",
                    warnBoldPaint,
                    MARGIN_X + 6f
                )
                drawWrappedLines("   Modified General Note: ${note.engineeringImpact}", warnBodyPaint, MARGIN_X + 10f)
                y += 2f
            }
            y += 6f
        }

        // Section 1: Input Parameters Table
        if (sectionSelection.includeProjectInfo) {
            ensureSpace(220f)
            canvas.drawText("1. HOOD GEOMETRY, POSITION, AIRFLOW BALANCE & OPTIMUM VELOCITIES", MARGIN_X, y, sectionPaint)
            y += 8f
            val ductSpec = when (input.ductShape) {
                DuctShape.RECTANGULAR -> "${fmt0(input.ductWidthMm)} × ${fmt0(input.ductHeightMm)} mm Rect (${fmt3(primary.ductAreaM2)} m²)"
                DuctShape.CIRCULAR -> "Ø ${fmt0(input.ductDiameterMm)} mm Round (${fmt3(primary.ductAreaM2)} m²)"
            }
            val geom = bundle.installationGeometry
            val totalKitchensCount = bundle.multiKitchenResult?.totalKitchenCount ?: 1
            val totalProjectHoods = bundle.multiKitchenResult?.allKitchenSummaries?.sumOf { it.hoodCount } ?: 1
            val supplyThroughHoodVal = if (supply.supplyThroughHood) {
                "${fmt0(supply.hoodIntegratedSupplyM3h)} m³/h | ${fmt0(supply.hoodIntegratedSupplyLs)} L/s | ${fmt0(supply.hoodIntegratedSupplyCfm)} CFM (@ ${fmt2(supply.hoodIntegratedSlotVelocityMs)} m/s)"
            } else {
                "Disabled — 100% mechanical supply via kitchen room diffusers"
            }
            val pressureBalanceVal = if (supply.kitchenLayout == com.example.domain.KitchenLayoutType.BACK_OF_HOUSE) {
                "BOH ${supply.negativePressurePct}% Negative Pressure (${fmt0(supply.transferAirM3h)} m³/h | ${fmt0(supply.transferAirLs)} L/s | ${fmt0(supply.transferAirCfm)} CFM transfer)"
            } else {
                "Open Kitchen: ${supply.recommendedWorkAreaSupplyPct}% (${fmt0(supply.recommendedWorkAreaSupplyM3h)} m³/h / ${fmt0(supply.recommendedWorkAreaSupplyCfm)} CFM) work area + ${supply.recommendedDiningTransferAirPct}% (${fmt0(supply.recommendedDiningTransferAirM3h)} m³/h) dining transfer"
            }
            val paramRows = buildList {
                add("Facility Type" to compliancePack.facilityTypeTitle)
                add("Project / Client" to "${input.projectName.ifBlank { "Untitled" }}  |  Client: ${input.clientName.ifBlank { "—" }}")
                add("Consultant / KEC" to "${input.consultantName.ifBlank { "—" }}  |  KEC: ${input.equipmentContractorName.ifBlank { "—" }}")
                add("Project Scope" to "$totalKitchensCount Kitchen(s) / $totalProjectHoods Total Hood(s)  |  Active Pos: ${input.hoodPositionNumber.ifBlank { "POS-01" }} (${input.hoodTag.ifBlank { "KH-01" }})")
                add("Country / Jurisdiction" to "${activeCountry.jurisdiction.countryName} (${activeCountry.jurisdiction.shortCode}) — ${input.unitSystem.label}")
                add("Required Hood Exhaust Flow" to "${fmt0(primary.flowM3PerHour)} m³/h  |  ${fmt0(primary.flowLitersPerSec)} L/s  |  ${fmt0(primary.flowCfm)} CFM  |  ${fmt2(primary.ductVelocityMs)} m/s")
                add("Optimum Exhaust Velocities" to "Main Duct Opt ${fmt1(primary.optimumDuctVelocityMs)} m/s  |  Hood Spigot Opt ${fmt1(spigots.optimumExhaustSpigotVelocityMs)} m/s (${fmt1(spigots.codeMinSpigotVelocityMs)}–${fmt1(spigots.codeMaxSpigotVelocityMs)} m/s)")
                add("Supply Flow Rate (${supply.kitchenLayout.shortLabel})" to "${fmt0(supply.mechanicalSupplyM3h)} m³/h  |  ${fmt0(supply.mechanicalSupplyLs)} L/s  |  ${fmt0(supply.mechanicalSupplyCfm)} CFM (${supply.mechanicalSupplyPct}%)")
                add("Supply Through Hood" to supplyThroughHoodVal)
                add("Kitchen Pressure & Transfer Air" to pressureBalanceVal)
                add("Selected Canopy Type" to input.hoodType.label)
                add("Treatment & Hood ΔP" to when (effective.hoodType) {
                    HoodType.CONDENSATE_HOOD -> "Type II Condensate Hood (${bundle.hoodPressureDropPa} Pa)"
                    HoodType.TYPE_II_HEAT_EXHAUST -> "Type II Heat/Steam Exhaust-Only (${bundle.hoodPressureDropPa} Pa)"
                    HoodType.VENTLESS_RECIRCULATING -> "Ventless 4-Stage Filter + UL 300 (${bundle.hoodPressureDropPa} Pa)"
                    else -> "${effective.treatmentOption.label} (${bundle.hoodPressureDropPa} Pa)"
                })
                add("Suggested Hood Type" to "${rec.suggestedHoodType.label} (${rec.recommendedOverhangMm} mm DW172 overhang)")
                add("Equipment Footprint" to "${fmt0(rec.totalEquipmentLengthMm)} mm × ${fmt0(rec.maxEquipmentDepthMm)} mm")
                add("Hood Size (L × W × H)" to "${fmt2(effective.hoodLengthM)} m × ${fmt2(effective.hoodDepthM)} m × ${effective.hoodBodyHeightMm} mm (${fmt2(primary.canopyFaceAreaM2)} m²)${if (input.autoSizeHoodFromEquipment) " [Auto]" else ""}")
                add("Install Height & Clearance" to "${fmt2(geom.installationHeightAfflM)} m AFFL  |  Clearance H = ${fmt2(geom.clearanceHeightM)} m  |  +${fmt0(effective.overhangM * 1000)} mm OH")
                add("RCP Ceiling & Interface" to "${fmt2(geom.rcpCeilingHeightAfflM)} m AFFL  |  ${geom.rcpIntersectionType.shortLabel}")
                add("Method of Installation" to geom.methodOfInstallationTitle)
                add("Open-Sides Exposure Factor" to "${geom.openSidesSummary} (${fmt2(geom.openSidesFactor)}×)")
                add("Open Perimeter / Curtain" to "${fmt2(primary.openPerimeterM)} m  |  Area: ${fmt2(primary.openCurtainAreaM2)} m²")
                add("Cooking Duty & Fuel" to "${input.duty.label} • ${input.fuelType.label}")
                add("Connected Thermal Load" to "${fmt1(input.effectiveConnectedKw)} kW (φ = ${fmt2(input.simultaneityFactor)}, Q_c = ${fmt1(primary.sensibleConvectiveKw)} kW)")
                add("Exhaust Duct Input" to ductSpec)
                if (dsHero != null) {
                    add("Duct Sizer (${fmt1(dsHero.targetVelocityMs)} m/s)" to "Circular Ø${dsHero.recommendedCircularDiameterMm} mm (${fmt2(dsHero.circularVelocityMs)} m/s) | Rect ${dsHero.recommendedRectWidthMm}×${dsHero.recommendedRectHeightMm} mm (${fmt2(dsHero.frictionLossPaPerM)} Pa/m)")
                }
                if (pdHero != null) {
                    add("System Pressure Drop Calc" to "Ext Duct ${pdHero.totalExternalDuctAndFittingsPa} Pa | Fan ESP ${pdHero.calculatedFanEspPa} Pa (${fmt2(pdHero.calculatedFanEspInWg)} in.wg) | TSP ${pdHero.calculatedFanTspPa} Pa")
                }
            }
            val tableTop = y
            val rowH = 15.0f
            val tableBottom = tableTop + paramRows.size * rowH + 6f
            ensureSpace(tableBottom - tableTop + 14f)
            val actualTableTop = y
            val actualTableBottom = actualTableTop + paramRows.size * rowH + 6f
            canvas.drawRect(MARGIN_X, actualTableTop, PAGE_WIDTH - MARGIN_X, actualTableBottom, whitePaint)
            canvas.drawRect(MARGIN_X, actualTableTop, PAGE_WIDTH - MARGIN_X, actualTableBottom, borderPaint)
            paramRows.forEachIndexed { idx, (k, v) ->
                val ry = actualTableTop + 12.0f + idx * rowH
                if (idx % 2 == 1) {
                    canvas.drawRect(MARGIN_X + 1f, ry - 10.0f, PAGE_WIDTH - MARGIN_X - 1f, ry + 4f, cardBgPaint)
                }
                canvas.drawText(k, MARGIN_X + 8f, ry, labelPaint)
                val displayVal = if (v.length > 74) v.take(72) + "…" else v
                canvas.drawText(displayVal, MARGIN_X + 150f, ry, valuePaint)
            }
            y = actualTableBottom + 14f
        }

        // Section 1B: Architectural Hood Elevation, Method of Installation & RCP Intersection Graphic
        if (!isSummaryMode && sectionSelection.includeEquipmentAndDiagram) {
            val geom = bundle.installationGeometry
            ensureSpace(240f)
            canvas.drawText("1B. HOOD ELEVATION, METHOD OF INSTALLATION & RCP INTERSECTION SCHEMATIC", MARGIN_X, y, sectionPaint)
            y += 8f
            val boxTop = y
            val boxH = 158f
            drawArchitecturalHoodSchematicPdf(
                canvas = canvas,
                bundle = bundle,
                left = MARGIN_X,
                top = boxTop,
                width = CONTENT_WIDTH,
                height = boxH
            )
            y = boxTop + boxH + 12f
            drawWrappedLines("• Method of Installation: ${geom.methodOfInstallationTitle}", valuePaint)
            drawWrappedLines("• RCP Ceiling Intersection (${geom.rcpIntersectionType.label}): ${geom.rcpIntersectionDetail}", bodyPaint)
            geom.installationSteps.forEach { step ->
                drawWrappedLines("  $step", bodyPaint)
            }
            y += 8f
        }

        if (!isSummaryMode) {

        // Section 2: Supply Air Details (BOH 15% Negative Pressure vs Open Kitchen Work-Area & Fine-Dining Transfer)
        ensureSpace(115f)
        canvas.drawText("2. KITCHEN SUPPLY AIR, NEGATIVE PRESSURE & TRANSFER AIR BALANCE", MARGIN_X, y, sectionPaint)
        y += 14f
        drawWrappedLines(
            "• Required Hood Exhaust: ${fmt0(primary.flowM3PerHour)} m³/h (${fmt0(primary.flowLitersPerSec)} L/s | ${fmt0(primary.flowCfm)} CFM @ ${fmt2(primary.ductVelocityMs)} m/s) | Opt Duct ${fmt1(primary.optimumDuctVelocityMs)} m/s | Opt Spigot ${fmt1(spigots.optimumExhaustSpigotVelocityMs)} m/s",
            valuePaint
        )
        drawWrappedLines("• Kitchen Layout & Containment: ${supply.kitchenLayout.label} | ${supply.airflowBalanceHeadline}", valuePaint)
        drawWrappedLines(
            "• Mechanical Supply Flow Rate (${supply.mechanicalSupplyPct}%): ${fmt0(supply.mechanicalSupplyM3h)} m³/h (${fmt0(supply.mechanicalSupplyLs)} L/s | ${fmt0(supply.mechanicalSupplyCfm)} CFM) | Target Pressure: ${supply.targetNegativePressurePa}",
            valuePaint
        )
        if (supply.kitchenLayout == com.example.domain.KitchenLayoutType.BACK_OF_HOUSE) {
            drawWrappedLines(
                "• Back of House 15% Negative Pressure Containment: ${supply.negativePressurePct}% (${fmt0(supply.transferAirM3h)} m³/h | ${fmt0(supply.transferAirLs)} L/s | ${fmt0(supply.transferAirCfm)} CFM) inward transfer air — ${supply.airflowBalanceGuidance}",
                bodyPaint
            )
        } else {
            drawWrappedLines(
                "• Open Kitchen Work-Area Conditioned Supply (${supply.recommendedWorkAreaSupplyPct}%): ${fmt0(supply.recommendedWorkAreaSupplyM3h)} m³/h (${fmt0(supply.recommendedWorkAreaSupplyLs)} L/s | ${fmt0(supply.recommendedWorkAreaSupplyCfm)} CFM) @ ≤ ${fmt2(supply.maxTerminalDiffuserVelocityMs)} m/s near chef line.",
                valuePaint
            )
            drawWrappedLines(
                "• Fine-Dining Inward Transfer Air (${supply.recommendedDiningTransferAirPct}%): ${fmt0(supply.recommendedDiningTransferAirM3h)} m³/h (${fmt0(supply.recommendedDiningTransferAirLs)} L/s | ${fmt0(supply.recommendedDiningTransferAirCfm)} CFM) — ${supply.airflowBalanceGuidance}",
                bodyPaint
            )
        }
        drawWrappedLines("• Delivery Method: ${supply.deliveryMethod.label} (Max Terminal Vel ≤ ${fmt2(supply.maxTerminalDiffuserVelocityMs)} m/s | Supply Temp: ${supply.designTempC} | Supply Duct Area ~${fmt3(supply.recommendedSupplyDuctAreaM2)} m²)", bodyPaint)
        if (supply.supplyThroughHood) {
            drawWrappedLines("• Supply Air Provided Through Hood: YES — Hood-Integrated Supply: ${fmt0(supply.hoodIntegratedSupplyM3h)} m³/h (${fmt0(supply.hoodIntegratedSupplyLs)} L/s | ${fmt0(supply.hoodIntegratedSupplyCfm)} CFM @ ${fmt2(supply.hoodIntegratedSlotVelocityMs)} m/s slot, ${supply.hoodIntegratedSupplySharePct}% share); Room Diffuser Balance: ${fmt0(supply.roomDiffuserRemainingSupplyM3h)} m³/h (${fmt0(supply.roomDiffuserRemainingSupplyCfm)} CFM).", valuePaint)
        } else {
            drawWrappedLines("• Supply Air Provided Through Hood: NO (100% of mechanical supply delivered via room diffusers).", bodyPaint)
        }
        drawWrappedLines("• ${supply.countryShortCode} Climate & Weather Profile: ${supply.climateZoneTitle} (${supply.typicalWeatherRange})", valuePaint)
        drawWrappedLines("• Untreated Hood Induction Verdict: ${supply.untreatedInductionVerdict.label} | Max Safe Share: ${supply.maxSafeUntreatedInductionPct}% (${fmt0(supply.recommendedSafeInductionM3h)} m³/h / ${fmt0(supply.recommendedSafeInductionCfm)} CFM) @ ${supply.recommendedInductionTempRange}", valuePaint)
        drawWrappedLines("• Recommended Chef-Zone Conditioned MUA: ${fmt0(supply.recommendedConditionedChefZoneM3h)} m³/h (${fmt0(supply.recommendedConditionedChefZoneCfm)} CFM) | Intake Filtration: ${supply.intakeFiltrationSpec}", bodyPaint)
        drawWrappedLines("• Country Supply Air Strategy: ${supply.countrySupplyAirStrategy}", bodyPaint)
        supply.chefComfortAndSafetyGuidance.forEach { guide ->
            drawWrappedLines("  ★ $guide", if (supply.exceedsSafeUntreatedInductionLimit && guide.startsWith("SAFETY")) statusPaint else bodyPaint)
        }
        supply.supplyNotes.forEach { note ->
            drawWrappedLines("  - $note", bodyPaint)
        }
        y += 8f

        // Section 2B: Spigot Sizing & Optimum Exhaust Spigot Velocity Compliance
        ensureSpace(95f)
        canvas.drawText("2B. SPIGOT SIZES (CIRCULAR / RECTANGULAR), OPTIMUM VELOCITIES & CROSS-CHECK", MARGIN_X, y, sectionPaint)
        y += 14f
        drawWrappedLines(
            "• Exhaust Spigots (${spigots.exhaustSpigotCount}× @ ${fmt0(spigots.exhaustFlowPerSpigotM3h)} m³/h ea): Circular Ø${spigots.exhaustCircularDiameterMm} mm (${fmt2(spigots.exhaustCircularVelocityMs)} m/s)  |  Rectangular ${spigots.exhaustRectWidthMm} × ${spigots.exhaustRectHeightMm} mm (${fmt2(spigots.exhaustRectVelocityMs)} m/s)",
            valuePaint
        )
        drawWrappedLines(
            "• Code Optimum Hood Spigot Velocity: ${fmt1(spigots.optimumExhaustSpigotVelocityMs)} m/s (Envelope ${fmt1(spigots.codeMinSpigotVelocityMs)}–${fmt1(spigots.codeMaxSpigotVelocityMs)} m/s | Max Main ≤ ${fmt1(spigots.maxMainExhaustDuctVelocityMs)} m/s)  |  Basis: ${spigots.optimumSpigotCodeBasis}",
            bodyPaint
        )
        if (spigots.spigotVelocityComplianceNote.isNotBlank()) {
            drawWrappedLines("  - Spigot Velocity Check: ${spigots.spigotVelocityComplianceNote}", bodyPaint)
        }
        drawWrappedLines("  - ${spigots.exhaustCrossCheckNote}", bodyPaint)
        drawWrappedLines(
            "• Supply Spigots (${spigots.supplySpigotCount}× — ${spigots.supplySpigotSourceLabel}): Circular Ø${spigots.supplyCircularDiameterMm} mm (${fmt2(spigots.supplyCircularVelocityMs)} m/s)  |  Rectangular ${spigots.supplyRectWidthMm} × ${spigots.supplyRectHeightMm} mm (${fmt2(spigots.supplyRectVelocityMs)} m/s)",
            valuePaint
        )
        drawWrappedLines(
            "• Supply Velocity Limits: Optimum Spigot = ${fmt1(spigots.optimumSupplySpigotVelocityMs)} m/s  |  Max Suggested Main Supply Duct = ≤ ${fmt1(spigots.maxMainSupplyDuctVelocityMs)} m/s  |  Hood Dimension Fit: ${if (spigots.supplyHoodDimensionFitOk) "PASS" else "CHECK PLENUM"}",
            bodyPaint
        )
        drawWrappedLines("  - ${spigots.supplyCrossCheckNote}", bodyPaint)
        y += 8f

        // Section 2C: Kitchen Extraction Pollution Control Unit (PCU) Selector & Sizer
        ensureSpace(115f)
        canvas.drawText("2C. KITCHEN EXTRACTION POLLUTION CONTROL UNIT (PCU) SELECTOR & SIZER", MARGIN_X, y, sectionPaint)
        y += 14f
        val pcuIn = input.pcuInput
        drawWrappedLines(
            "• Connected Hoods: ${pcu.numberOfHoodsConnected}  |  Total Extraction Flow: ${fmt0(pcu.totalExtractionFlowM3h)} m³/h (${fmt0(pcu.totalExtractionFlowCfm)} CFM / ${fmt0(pcu.totalExtractionFlowLs)} L/s)",
            valuePaint
        )
        drawWrappedLines(
            "• Static Pressures: Hood ΔP = ${pcu.hoodPressureDropPa} Pa + External Duct/Discharge = ${pcu.ductworkAndDischargeLossPa} Pa → Fan External Static Pressure (ESP) = ${pcu.externalStaticPressurePa} Pa | PCU Internal ΔP = ${pcu.pcuInternalStaticPressurePa} Pa → Fan Total Static Pressure (TSP) = ${pcu.totalStaticPressurePa} Pa",
            valuePaint
        )
        drawWrappedLines(
            "• Selected Modules: Pre-Filter=${pcuIn.preFilter.label} | Bag Filter=${if (pcuIn.bagFilterEnabled) "YES (180 Pa)" else "NO"} | UVC=${if (pcuIn.uvcFilterEnabled) "YES (45 Pa)" else "NO"} | ESP=${if (pcuIn.espEnabled) "YES (130 Pa)" else "NO"} | HEPA=${if (pcuIn.hepaFilterEnabled) "YES (260 Pa)" else "NO"} | Carbon=${pcuIn.carbonFilter.label}",
            bodyPaint
        )
        drawWrappedLines(
            "• Fan & Drive: ${if (pcuIn.fanEnabled) "${pcuIn.fanType.label} — Shaft ${fmt1(pcu.estimatedShaftPowerKw)} kW, Motor ${fmt1(pcu.recommendedMotorKw)} kW" else "Fan Omitted"} | VFD: ${if (pcuIn.fanEnabled && pcuIn.vfdEnabled) "YES (${fmt1(pcu.recommendedVfdKw)} kW)" else "NO"}",
            bodyPaint
        )
        drawWrappedLines(
            "• PCU Cabinet & Grid: ${pcu.cabinetLengthMm} × ${pcu.cabinetWidthMm} × ${pcu.cabinetHeightMm} mm (L×W×H) | ${pcu.gridColumns}W×${pcu.gridRows}H (${pcu.filterCellCount} × 610×610 mm cells @ ${fmt2(pcu.pcuFaceVelocityMs)} m/s) | Discharge Spigot: Ø${pcu.spigotDiameterMm} mm",
            bodyPaint
        )
        pcu.stageBreakdown.forEach { st ->
            drawWrappedLines("  - ${st.stageName} [${st.sectionLengthMm} mm]: ${st.pressureDropPa} Pa", monoPaint)
        }
        pcu.pcuComplianceNotes.forEach { note ->
            drawWrappedLines("  • $note", bodyPaint)
        }
        y += 8f

        // Section 2D: UL 1046 Grease Filter, Duct Sizer, Pressure Drop Calculator & Seismic Hanging Load
        val gf = bundle.greaseFilterResult
        val ds = bundle.ductSizerResult
        val sh = bundle.seismicHangingResult
        val pd = bundle.pressureDropResult
        if (gf != null || ds != null || sh != null || pd != null) {
            ensureSpace(105f)
            canvas.drawText("2D. UL 1046 FILTER, DUCT SIZER, PRESSURE DROP CALCULATOR & SEISMIC LOAD", MARGIN_X, y, sectionPaint)
            y += 14f
            if (gf != null) {
                drawWrappedLines(
                    "• UL 1046 Grease Filter: ${gf.filterType.label} | ${gf.activeModuleCount} × ${gf.moduleDimensionsLabel} (Free Area ${fmt2(gf.netFreeFaceAreaM2)} m², Vel ${fmt2(gf.faceVelocityMs)} m/s) | Clean ${gf.cleanPressureDropPa} Pa / Oper ${gf.operatingPressureDropPa} Pa / Dirty ${gf.dirtyDesignPressureDropPa} Pa | ${gf.complianceStatusLabel}",
                    valuePaint
                )
            }
            if (ds != null) {
                drawWrappedLines(
                    "• Duct Size Calculator (Selected ${fmt1(ds.targetVelocityMs)} m/s vs Code Opt ${fmt1(ds.optimumCodeVelocityMs)} m/s): Flow ${fmt0(ds.designFlowM3h)} m³/h (${fmt0(ds.designFlowLs)} L/s | ${fmt0(ds.designFlowCfm)} CFM)",
                    valuePaint
                )
                drawWrappedLines(
                    "  - Sized Ducts: Circular Ø${ds.recommendedCircularDiameterMm} mm (${fmt2(ds.circularVelocityMs)} m/s) | Rect ${ds.recommendedRectWidthMm}×${ds.recommendedRectHeightMm} mm (${fmt2(ds.rectVelocityMs)} m/s, De ${ds.equivalentDiameterMm} mm, AR ${fmt1(ds.aspectRatio)}:1) | Friction ${fmt2(ds.frictionLossPaPerM)} Pa/m (${ds.estimatedTotalRunLossPa} Pa) | ${ds.recommendedSheetGauge}",
                    bodyPaint
                )
                if (ds.velocityComplianceNote.isNotBlank()) {
                    drawWrappedLines("  - Velocity Check: ${ds.velocityComplianceNote}", bodyPaint)
                }
            }
            if (pd != null) {
                drawWrappedLines(
                    "• System Pressure Drop Calculator (Darcy-Weisbach): ${pd.ductSpecLabel} | Vel ${fmt2(pd.ductVelocityMs)} m/s | Straight+Fittings Ext Duct = ${pd.totalExternalDuctAndFittingsPa} Pa | Hood ΔP = ${pd.hoodAndFilterDropPa} Pa → Fan ESP = ${pd.calculatedFanEspPa} Pa (${fmt2(pd.calculatedFanEspInWg)} in.wg) | PCU ΔP = ${pd.pcuInternalDropPa} Pa → Fan TSP = ${pd.calculatedFanTspPa} Pa (${fmt2(pd.calculatedFanTspInWg)} in.wg) | Shaft ${fmt2(pd.estimatedFanShaftPowerKw)} kW",
                    valuePaint
                )
                pd.breakdownLines.forEach { line ->
                    drawWrappedLines("  - ${line.componentName} [${line.detailSpec}]: ${line.pressureDropPa} Pa (${line.sharePct}%)", monoPaint)
                }
            }
            if (sh != null) {
                drawWrappedLines(
                    "• Hanging Point Load & Seismic: Total Mass ${fmt0(sh.totalSuspendedWeightKg)} kg (${fmt2(sh.totalSuspendedForceKn)} kN) | Grid ${sh.hangerGridLabel} @ ≤ ${sh.maxPointSpacingMm} mm | Load/Point = ${fmt1(sh.staticLoadPerPointKg)} kg (${fmt2(sh.staticLoadPerPointKn)} kN static / ${fmt2(sh.seismicCombinedLoadPerPointKn)} kN seismic) | Safety Factor = ${fmt1(sh.rodSafetyFactor)}:1",
                    valuePaint
                )
                drawWrappedLines("  - Anchor Spec: ${sh.recommendedAnchorSpec}", bodyPaint)
                sh.seismicRecommendations.take(3).forEach { recLine ->
                    drawWrappedLines("  - $recLine", bodyPaint)
                }
            }
            y += 8f
        }

        // Section 2E: Multi-Kitchen Dedicated FAHU/PCU, Building-Shared FAHU & BMS/Fire Code I/O
        val mk = bundle.multiKitchenResult
        if (mk != null && sectionSelection.includeKitchenSchedule) {
            ensureSpace(105f)
            val ak = mk.activeKitchenSummary
            canvas.drawText("2E. MULTI-KITCHEN FAHU, PCU & BMS / FIRE CODE I/O SCHEDULE", MARGIN_X, y, sectionPaint)
            y += 14f
            drawWrappedLines(
                "• Architecture: ${mk.architecture.label} | Building Kitchens: ${mk.totalKitchenCount} | Active Kitchen '${ak.kitchenName}' (${ak.floorLabel}, ${ak.hoodCount} hood(s))",
                valuePaint
            )
            drawWrappedLines(
                "• Dedicated Kitchen Totals: Σ Extract ${fmt0(ak.totalExtractFlowM3h)} m³/h (${fmt0(ak.totalExtractFlowCfm)} CFM) → Dedicated Kitchen PCU TSP ${ak.dedicatedPcuResult.totalStaticPressurePa} Pa & Dedicated FAHU ${fmt0(ak.dedicatedFahuSupplyM3h)} m³/h (${fmt1(ak.fahuCoolingTons)} TR / ${fmt1(ak.fahuCoolingLoadKw)} kW cooling, ${fmt1(ak.fahuMotorKw)} kW motor)",
                bodyPaint
            )
            val sf = mk.sharedBuildingFahu
            drawWrappedLines(
                "• Building-Wide Shared FAHU Option: Diversified Supply ${fmt0(sf.diversifiedDesignSupplyM3h)} m³/h (${fmt0(sf.diversifiedDesignSupplyCfm)} CFM, Peak ${fmt0(sf.sumPeakSupplyM3h)} m³/h) | Master Cooling ${fmt1(sf.masterFahuCoolingTons)} TR | Master VFD ${fmt1(sf.masterFahuVfdKw)} kW",
                valuePaint
            )
            sf.perKitchenModulationRows.forEach { row ->
                drawWrappedLines(
                    "  - ${row.floorLabel} ${row.kitchenName}: ${row.branchDamperSizeMm} | Peak ${fmt0(row.peakSupplyM3h)} / Idle ${fmt0(row.idleDcvSupplyM3h)} m³/h | ${row.controlSequence}",
                    bodyPaint
                )
            }
            drawWrappedLines("• BMS & Fire Code Hardwired I/O Matrix (${sf.bmsAndFireIoSchedule.size} Points):", valuePaint)
            sf.bmsAndFireIoSchedule.forEach { pt ->
                drawWrappedLines(
                    "  [${pt.tag} | ${pt.category.code}${if (pt.isLifeSafetyHardwired) " HARDWIRED" else ""}] ${pt.pointName}: ${pt.engineeringAction} (${pt.codeReference})",
                    bodyPaint
                )
            }
            y += 8f
        }

        // Section 2F: Ventless (Recirculating) Hood Safety, Gas Prohibition & Inbuilt UL 300 Suppression
        bundle.ventlessGuidance?.let { vg ->
            ensureSpace(130f)
            canvas.drawText("2F. VENTLESS (RECIRCULATING) HOOD SAFETY, GAS BAN & INBUILT UL 300 SUPPRESSION", MARGIN_X, y, sectionPaint)
            y += 14f
            if (vg.hasSolidFuelHazard) {
                drawWrappedLines("• CRITICAL PROHIBITION: Solid-fuel cooking (charcoal/wood/tandoor) is STRICTLY FORBIDDEN under Ventless (Recirculating) Hoods.", statusPaint)
            } else if (vg.hasGasEquipmentWarning) {
                drawWrappedLines("• CRITICAL GAS APPLIANCE WARNING: Gas-fired equipment is assigned to a Ventless Hood — standard UL 710B / NFPA 96 prohibits gas under recirculating hoods.", statusPaint)
            }
            drawWrappedLines("• Mandatory Inbuilt Fire Suppression: ${vg.fireSuppressionSummary}", valuePaint)
            drawWrappedLines("• Why Gas Must NOT Be Used: ${vg.whyGasIsProhibitedSummary}", bodyPaint)
            vg.whyGasIsProhibitedReasons.forEach { reason ->
                drawWrappedLines("  - $reason", bodyPaint)
            }
            drawWrappedLines("• Precautions ONLY If Client Insists on Gas (Subject to Formal AHJ Variance):", valuePaint)
            vg.insistedGasPrecautions.forEach { prec ->
                drawWrappedLines("  - $prec", bodyPaint)
            }
            drawWrappedLines("• Ventless Hood Pros: ${vg.pros.joinToString(" | ")}", bodyPaint)
            drawWrappedLines("• Ventless Hood Cons: ${vg.cons.joinToString(" | ")}", bodyPaint)
            drawWrappedLines("• DO'S: ${vg.dos.joinToString(" | ")}", bodyPaint)
            drawWrappedLines("• DON'TS: ${vg.donts.joinToString(" | ")}", bodyPaint)
            y += 8f
        }

        // Section 3: DCV Demand Control Ventilation Provision
        ensureSpace(75f)
        canvas.drawText("3. DCV (DEMAND CONTROL VENTILATION) PROVISION", MARGIN_X, y, sectionPaint)
        y += 14f
        if (dcv.enabled) {
            drawWrappedLines("• Status: ENABLED | Technology: ${dcv.technology.label}", valuePaint)
            drawWrappedLines("• Design Peak Flow: ${fmt0(dcv.designFlowM3h)} m³/h (${fmt0(dcv.designFlowCfm)} CFM) | Idle Turndown (${dcv.turndownPercent}%): ${fmt0(dcv.idleFlowM3h)} m³/h (${fmt0(dcv.idleFlowCfm)} CFM)", bodyPaint)
            drawWrappedLines("• Idle Velocities: Duct ${fmt2(dcv.idleDuctVelocityMs)} m/s (${if (dcv.idleMeetsNfpaMinDuct) "NFPA 96 Compliant ≥ 2.54 m/s" else "BELOW 2.54 m/s MIN"}) | Face ${fmt2(dcv.idleFaceVelocityMs)} m/s | Est. Fan Energy Savings: ~${dcv.estimatedFanEnergySavingsPercent}%", bodyPaint)
            dcv.controlRequirements.forEach { req ->
                drawWrappedLines("  - $req", bodyPaint)
            }
        } else {
            drawWrappedLines("• Status: DISABLED (Constant Volume 100% continuous fan operation).", bodyPaint)
        }
        y += 8f
        } // end detailed-only middle sections

        if (isSummaryMode && sectionSelection.includeKitchenSchedule) {
            val mkSum = bundle.multiKitchenResult
            if (mkSum != null) {
                ensureSpace(65f)
                val ak = mkSum.activeKitchenSummary
                val sf = mkSum.sharedBuildingFahu
                canvas.drawText("2. KITCHEN SCHEDULE & PCU / FAHU SUMMARY", MARGIN_X, y, sectionPaint)
                y += 13f
                mkSum.allKitchenSummaries.forEach { ks ->
                    drawWrappedLines(
                        "• ${ks.kitchenName} (${ks.floorLabel}, ${ks.hoodCount} hood): Extract ${fmt0(ks.totalExtractFlowM3h)} m³/h | PCU TSP ${ks.dedicatedPcuResult.totalStaticPressurePa} Pa | Dedicated FAHU ${fmt0(ks.dedicatedFahuSupplyM3h)} m³/h (${fmt1(ks.fahuCoolingTons)} TR)",
                        bodyPaint
                    )
                }
                drawWrappedLines(
                    "• Building FAHU (${mkSum.architecture.shortLabel}): Diversified ${fmt0(sf.diversifiedDesignSupplyM3h)} m³/h (${fmt1(sf.masterFahuCoolingTons)} TR, ${fmt1(sf.masterFahuVfdKw)} kW VFD) | Active Kitchen '${ak.kitchenName}' MUA: ${fmt0(supply.mechanicalSupplyM3h)} m³/h (${fmt0(supply.mechanicalSupplyCfm)} CFM)",
                    valuePaint
                )
                y += 6f
            }
        }

        if (isSummaryMode) {
            ensureSpace(75f)
            val dsSum = bundle.ductSizerResult
            val pdSum = bundle.pressureDropResult
            canvas.drawText("SUMMARY: SUPPLY BALANCE, DUCT SIZING & PRESSURE DROP", MARGIN_X, y, sectionPaint)
            y += 13f
            drawWrappedLines("• ${supply.airflowBalanceHeadline}: ${supply.airflowBalanceGuidance}", valuePaint)
            if (supply.supplyThroughHood) {
                drawWrappedLines("• Supply Through Hood: ${fmt0(supply.hoodIntegratedSupplyM3h)} m³/h (${fmt0(supply.hoodIntegratedSupplyLs)} L/s | ${fmt0(supply.hoodIntegratedSupplyCfm)} CFM @ ${fmt2(supply.hoodIntegratedSlotVelocityMs)} m/s)", bodyPaint)
            }
            if (dsSum != null) {
                drawWrappedLines("• Duct Size (${fmt1(dsSum.targetVelocityMs)} m/s vs Opt ${fmt1(dsSum.optimumCodeVelocityMs)} m/s): Ø${dsSum.recommendedCircularDiameterMm} mm / ${dsSum.recommendedRectWidthMm}×${dsSum.recommendedRectHeightMm} mm (${fmt2(dsSum.frictionLossPaPerM)} Pa/m)", bodyPaint)
            }
            if (pdSum != null) {
                drawWrappedLines("• Pressure Drop: Ext Duct ${pdSum.totalExternalDuctAndFittingsPa} Pa | Fan ESP ${pdSum.calculatedFanEspPa} Pa (${fmt2(pdSum.calculatedFanEspInWg)} in.wg) | Fan TSP ${pdSum.calculatedFanTspPa} Pa (${fmt2(pdSum.calculatedFanTspInWg)} in.wg)", valuePaint)
            }
            bundle.thermalPlumeCfd?.let { cfdSum ->
                drawWrappedLines(
                    "• Thermal Plume CFD: Plume Vel ${fmt2(cfdSum.minPlumeVelocityMs)}–${fmt2(cfdSum.maxPlumeVelocityMs)} m/s | Temp ${fmt0(cfdSum.minPlumeTempC)}–${fmt0(cfdSum.maxPlumeTempC)} °C | Capture ${cfdSum.captureEfficiencyPct}% (${cfdSum.spillageRiskLabel})",
                    valuePaint
                )
            }
            y += 6f

            bundle.ventlessGuidance?.let { vg ->
                ensureSpace(65f)
                canvas.drawText("VENTLESS (RECIRCULATING) HOOD SAFETY & INBUILT UL 300 MANDATE", MARGIN_X, y, sectionPaint)
                y += 13f
                if (vg.hasGasEquipmentWarning || vg.hasSolidFuelHazard) {
                    drawWrappedLines("• ALERT: Non-electric / gas / solid-fuel appliance selected under Ventless Hood — standard UL 710B / NFPA 96 requires ELECTRIC ONLY unless AHJ grants formal variance.", statusPaint)
                }
                drawWrappedLines("• Suppression: ${vg.fireSuppressionSummary}", valuePaint)
                drawWrappedLines("• Gas Prohibition Rationale: ${vg.whyGasIsProhibitedSummary}", bodyPaint)
                y += 6f
            }
        }

        // Section 4: Transparent Entered Equipment Schedule Table & Recommended Hood Rationale
        if (sectionSelection.includeEquipmentAndDiagram) {
        ensureSpace(95f)
        canvas.drawText("4. ENTERED EQUIPMENT SCHEDULE (DIMENSIONS, POWER & COEFFICIENTS)", MARGIN_X, y, sectionPaint)
        y += 14f
        drawWrappedLines("• Recommended Canopy: ${rec.canopyClassTitle} | Filtration: ${rec.filtrationSpec} (${rec.recommendedOverhangMm} mm min overhang)", valuePaint)
        drawWrappedLines("• Governing Max Equipment Airflow Coefficient: ${fmt2(primary.maxEquipmentCoefficient)}× (${primary.governingCoefficientEquipment})", valuePaint)
        drawWrappedLines("• Selection Rationale: ${rec.rationale}", bodyPaint)
        y += 4f

        val headerTextPaint4 = Paint(labelPaint).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val eqRowH = 16.5f
        val eqItems = if (input.useApplianceSchedule && input.appliances.isNotEmpty()) input.appliances else emptyList()
        val eqRowsCount = if (eqItems.isNotEmpty()) eqItems.size else 1
        val eqTableHeight = (eqRowsCount + 2) * eqRowH + 6f
        ensureSpace(eqTableHeight)
        val eqTop = y
        val eqBottom = eqTop + eqTableHeight
        canvas.drawRect(MARGIN_X, eqTop, PAGE_WIDTH - MARGIN_X, eqBottom, whitePaint)
        canvas.drawRect(MARGIN_X, eqTop, PAGE_WIDTH - MARGIN_X, eqBottom, borderPaint)
        canvas.drawRect(MARGIN_X, eqTop, PAGE_WIDTH - MARGIN_X, eqTop + eqRowH, navyPaint)

        val eColX = listOf(
            MARGIN_X + 5f,    // #
            MARGIN_X + 22f,   // Equipment
            MARGIN_X + 195f,  // Fuel
            MARGIN_X + 240f,  // Qty
            MARGIN_X + 266f,  // Dim LxD
            MARGIN_X + 340f,  // Unit kW
            MARGIN_X + 388f,  // Total kW
            MARGIN_X + 438f,  // m3/s/m2
            MARGIN_X + 482f   // Coeff
        )
        canvas.drawText("#", eColX[0], eqTop + 11.5f, headerTextPaint4)
        canvas.drawText("Equipment (DW/172 / Special)", eColX[1], eqTop + 11.5f, headerTextPaint4)
        canvas.drawText("Fuel", eColX[2], eqTop + 11.5f, headerTextPaint4)
        canvas.drawText("Qty", eColX[3], eqTop + 11.5f, headerTextPaint4)
        canvas.drawText("Dim L×D (mm)", eColX[4], eqTop + 11.5f, headerTextPaint4)
        canvas.drawText("Unit kW", eColX[5], eqTop + 11.5f, headerTextPaint4)
        canvas.drawText("Tot kW", eColX[6], eqTop + 11.5f, headerTextPaint4)
        canvas.drawText("m³/s/m²", eColX[7], eqTop + 11.5f, headerTextPaint4)
        canvas.drawText("Coeff", eColX[8], eqTop + 11.5f, headerTextPaint4)

        val eqSmallPaint = Paint(bodyPaint).apply { textSize = 7.8f }
        val eqSmallBoldPaint = Paint(valuePaint).apply { textSize = 7.8f }
        if (eqItems.isNotEmpty()) {
            eqItems.forEachIndexed { idx, app ->
                val ry = eqTop + eqRowH + 11.5f + idx * eqRowH
                if (idx % 2 == 1) {
                    canvas.drawRect(MARGIN_X + 1f, ry - 10.5f, PAGE_WIDTH - MARGIN_X - 1f, ry + 4.5f, cardBgPaint)
                }
                val tag = if (app.isSpecialNonDw172Equipment) "[SP] " else ""
                val rawName = "$tag${app.name}"
                val nameShort = if (rawName.length > 32) rawName.take(30) + "…" else rawName
                val dimStr = "${fmt0(app.lengthMm)}×${fmt0(app.depthMm)}"
                val isGov = app.airflowCoefficient >= primary.maxEquipmentCoefficient - 0.001 && primary.maxEquipmentCoefficient > 1.0
                val areaC = app.activeDw172CoeffM3sPerM2()?.let { fmt2(it) } ?: if (app.requiresManufacturerData) "Mfr" else "—"
                canvas.drawText("${idx + 1}", eColX[0], ry, eqSmallPaint)
                canvas.drawText(nameShort, eColX[1], ry, eqSmallPaint)
                canvas.drawText(app.fuelType.shortLabel, eColX[2], ry, eqSmallPaint)
                canvas.drawText("${app.quantity}", eColX[3], ry, eqSmallPaint)
                canvas.drawText(dimStr, eColX[4], ry, eqSmallPaint)
                canvas.drawText(fmt1(app.powerKw), eColX[5], ry, eqSmallPaint)
                canvas.drawText(fmt1(app.powerKw * app.quantity), eColX[6], ry, eqSmallBoldPaint)
                canvas.drawText(areaC, eColX[7], ry, eqSmallPaint)
                canvas.drawText("${fmt2(app.airflowCoefficient)}×", eColX[8], ry, if (isGov) eqSmallBoldPaint else eqSmallPaint)
            }
        } else {
            val ry = eqTop + eqRowH + 11.5f
            canvas.drawText("1", eColX[0], ry, eqSmallPaint)
            canvas.drawText("Manual Connected Thermal Load (${input.duty.shortLabel})", eColX[1], ry, eqSmallPaint)
            canvas.drawText(input.fuelType.shortLabel, eColX[2], ry, eqSmallPaint)
            canvas.drawText("—", eColX[3], ry, eqSmallPaint)
            canvas.drawText("Manual", eColX[4], ry, eqSmallPaint)
            canvas.drawText("—", eColX[5], ry, eqSmallPaint)
            canvas.drawText(fmt1(input.effectiveConnectedKw), eColX[6], ry, eqSmallBoldPaint)
            canvas.drawText("—", eColX[7], ry, eqSmallPaint)
            canvas.drawText("1.00×", eColX[8], ry, eqSmallPaint)
        }
        val totalRy = eqTop + (eqRowsCount + 1) * eqRowH + 11.5f
        val hlTotalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E0F2FE") }
        canvas.drawRect(MARGIN_X + 1f, totalRy - 10.5f, PAGE_WIDTH - MARGIN_X - 1f, totalRy + 4.5f, hlTotalPaint)
        canvas.drawText("Σ", eColX[0], totalRy, eqSmallBoldPaint)
        canvas.drawText("TOTAL / FOOTPRINT (+${rec.recommendedOverhangMm}mm OH)", eColX[1], totalRy, eqSmallBoldPaint)
        canvas.drawText(input.fuelType.shortLabel, eColX[2], totalRy, eqSmallBoldPaint)
        canvas.drawText("${eqItems.sumOf { it.quantity }.coerceAtLeast(1)}", eColX[3], totalRy, eqSmallBoldPaint)
        canvas.drawText("${fmt0(rec.totalEquipmentLengthMm)}×${fmt0(rec.maxEquipmentDepthMm)}", eColX[4], totalRy, eqSmallBoldPaint)
        canvas.drawText("—", eColX[5], totalRy, eqSmallBoldPaint)
        canvas.drawText("${fmt1(input.effectiveConnectedKw)} kW", eColX[6], totalRy, eqSmallBoldPaint)
        canvas.drawText("—", eColX[7], totalRy, eqSmallBoldPaint)
        canvas.drawText("${fmt2(primary.maxEquipmentCoefficient)}×", eColX[8], totalRy, eqSmallBoldPaint)
        y = eqBottom + 10f
        val scg = bundle.steamCaptureGuidance
        if (scg.hasAnyWarewasherOrSteam) {
            y += 6f
            ensureSpace(75f)
            canvas.drawText("4B. HIGH-PRESSURE STEAM WAREWASHING ASSUMPTIONS & ZERO-SPILLAGE CAPTURE", MARGIN_X, y, sectionPaint)
            y += 14f
            drawWrappedLines(
                "• Targets: Overhang ≥ ${scg.recommendedOverhangMm} mm | Face ≥ ${fmt2(scg.recommendedFaceVelocityMs)} m/s | Capture ≥ ${fmt2(scg.recommendedCaptureVelocityMs)} m/s | Peak Surge Coeff ${fmt2(scg.peakSteamSurgeMultiplier)}×",
                valuePaint
            )
            scg.engineeringAssumptions.forEach { assumption ->
                drawWrappedLines("  - Assumption: $assumption", bodyPaint)
            }
            scg.zeroSpillageSuggestions.forEach { tip ->
                drawWrappedLines("  • Zero-Spillage: $tip", bodyPaint)
            }
        }
        bundle.thermalPlumeCfd?.let { cfd ->
            y += 6f
            ensureSpace(155f)
            canvas.drawText("4C. EQUIPMENT-UNDER-HOOD THERMAL PLUME MINI-CFD ANALYSIS (MAX / MIN ACROSS HOOD)", MARGIN_X, y, sectionPaint)
            y += 14f
            drawWrappedLines(
                "• Velocity Profile: Max Plume ${fmt2(cfd.maxPlumeVelocityMs)} m/s  |  Min Plume ${fmt2(cfd.minPlumeVelocityMs)} m/s  |  Hood Face Vel ${fmt2(cfd.hoodFaceVelocityMs)} m/s  |  Capture Efficiency: ${cfd.captureEfficiencyPct}%",
                valuePaint
            )
            drawWrappedLines(
                "• Temperature, Flux & Open-Sides: Peak ${fmt0(cfd.maxPlumeTempC)} °C  |  Min ${fmt0(cfd.minPlumeTempC)} °C  |  Q_c ${fmt1(cfd.totalConvectiveLoadKw)} kW  |  ${cfd.openSidesCount}S Open (${fmt2(cfd.openSidesFactor)}×)  |  ${cfd.spillageRiskLabel}",
                if (cfd.isSpillageSafe) valuePaint else statusPaint
            )
            y += 4f
            // Compact Thermal Plume Zone Strip Graphic
            val stripH = 54f
            ensureSpace(stripH + 16f)
            val stripTop = y
            val cfdBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B162C") }
            canvas.drawRoundRect(RectF(MARGIN_X, stripTop, PAGE_WIDTH - MARGIN_X, stripTop + stripH), 4f, 4f, cfdBgPaint)
            canvas.drawRoundRect(RectF(MARGIN_X, stripTop, PAGE_WIDTH - MARGIN_X, stripTop + stripH), 4f, 4f, borderPaint)
            val innerL = MARGIN_X + 8f
            val innerW = CONTENT_WIDTH - 16f
            val minVel = cfd.minPlumeVelocityMs
            val maxVel = cfd.maxPlumeVelocityMs.coerceAtLeast(minVel + 0.05)
            val zoneLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 7.6f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val zoneSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E2E8F0")
                textSize = 7.2f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            }
            cfd.zones.forEach { z ->
                val zL = innerL + (z.startXFraction.coerceIn(0f, 1f) * innerW)
                val zW = (z.widthFraction.coerceIn(0.06f, 1f) * innerW).coerceAtLeast(18f)
                val norm = ((z.centerlineVelocityMs - minVel) / (maxVel - minVel)).toFloat().coerceIn(0f, 1f)
                val zoneColor = when {
                    norm >= 0.72f -> Color.parseColor("#DC2626")
                    norm >= 0.40f -> Color.parseColor("#D97706")
                    else -> Color.parseColor("#0284C7")
                }
                val zPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = zoneColor }
                val zRect = RectF(zL + 1.5f, stripTop + 6f, (zL + zW - 1.5f).coerceAtMost(innerL + innerW), stripTop + stripH - 6f)
                canvas.drawRoundRect(zRect, 3f, 3f, zPaint)
                val shortAppliance = z.applianceName.take((zW / 4.2f).toInt().coerceAtLeast(4))
                canvas.drawText(shortAppliance, zRect.left + 4f, zRect.top + 13f, zoneLabelPaint)
                canvas.drawText("${fmt2(z.centerlineVelocityMs)}m/s", zRect.left + 4f, zRect.top + 24f, zoneSubPaint)
                canvas.drawText("${fmt0(z.peakPlumeTempC)}°C", zRect.left + 4f, zRect.top + 34f, zoneSubPaint)
            }
            y = stripTop + stripH + 8f

            if (!isSummaryMode && cfd.zones.isNotEmpty()) {
                val cfdSmall = Paint(bodyPaint).apply { textSize = 7.4f }
                val cfdBold = Paint(valuePaint).apply { textSize = 7.4f }
                cfd.zones.forEachIndexed { idx, z ->
                    drawWrappedLines(
                        "  ${idx + 1}. ${z.applianceName} (${z.fuelLabel}, ${z.duty.shortLabel}): Power ${fmt1(z.powerKw)} kW (Q_c ${fmt1(z.convectiveKw)} kW) | Plume Vel ${fmt2(z.centerlineVelocityMs)} m/s | Peak Temp ${fmt0(z.peakPlumeTempC)} °C | Heat Flux ${fmt1(z.heatFluxKwM2)} kW/m²",
                        if (z.centerlineVelocityMs >= cfd.maxPlumeVelocityMs - 0.01) cfdBold else cfdSmall,
                        MARGIN_X + 4f
                    )
                }
                cfd.cfdSummaryNotes.forEach { note ->
                    drawWrappedLines("  - $note", bodyPaint, MARGIN_X + 6f)
                }
            }
        }
        y += 8f
        } // end sectionSelection.includeEquipmentAndDiagram

        // Section 5: Active Standard Formula Trace
        if (!isSummaryMode) {
        ensureSpace(65f)
        canvas.drawText("5. CALCULATION TRACE — ${primary.standard.shortName}", MARGIN_X, y, sectionPaint)
        y += 14f
        primary.formulaBreakdown.forEach { step ->
            drawWrappedLines(step, monoPaint)
        }
        if (input.projectNotes.isNotBlank()) {
            drawWrappedLines("Project Note: ${input.projectNotes}", bodyPaint)
        }
        y += 8f

        // Section 6: All-5-Standards Matrix
        if (sectionSelection.includeCrossComparison) {
        ensureSpace(125f)
        canvas.drawText("6. ALL-STANDARDS COMPARISON MATRIX", MARGIN_X, y, sectionPaint)
        y += 10f
        val matrixTop = y
        val mRowH = 17f
        val matrixBottom = matrixTop + (bundle.allStandardResults.size + 1) * mRowH + 4f
        canvas.drawRect(MARGIN_X, matrixTop, PAGE_WIDTH - MARGIN_X, matrixBottom, whitePaint)
        canvas.drawRect(MARGIN_X, matrixTop, PAGE_WIDTH - MARGIN_X, matrixBottom, borderPaint)
        canvas.drawRect(MARGIN_X, matrixTop, PAGE_WIDTH - MARGIN_X, matrixTop + mRowH, navyPaint)

        val colX = listOf(MARGIN_X + 8f, MARGIN_X + 120f, MARGIN_X + 200f, MARGIN_X + 270f, MARGIN_X + 345f, MARGIN_X + 425f)
        val headerTextPaint = Paint(labelPaint).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Standard", colX[0], matrixTop + 12f, headerTextPaint)
        canvas.drawText("Flow (m³/h)", colX[1], matrixTop + 12f, headerTextPaint)
        canvas.drawText("Flow (CFM)", colX[2], matrixTop + 12f, headerTextPaint)
        canvas.drawText("Face (m/s)", colX[3], matrixTop + 12f, headerTextPaint)
        canvas.drawText("Duct (m/s)", colX[4], matrixTop + 12f, headerTextPaint)
        canvas.drawText("Supply (m³/h)", colX[5], matrixTop + 12f, headerTextPaint)

        bundle.allStandardResults.forEachIndexed { idx, res ->
            val ry = matrixTop + mRowH + 12.5f + idx * mRowH
            if (res.standard == primary.standard) {
                val hlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E0F2FE") }
                canvas.drawRect(MARGIN_X + 1f, ry - 11.5f, PAGE_WIDTH - MARGIN_X - 1f, ry + 4.5f, hlPaint)
            } else if (idx % 2 == 1) {
                canvas.drawRect(MARGIN_X + 1f, ry - 11.5f, PAGE_WIDTH - MARGIN_X - 1f, ry + 4.5f, cardBgPaint)
            }
            val rowPaint = if (res.standard == primary.standard) valuePaint else bodyPaint
            val tag = if (res.standard == primary.standard) "${res.standard.shortName} ★" else res.standard.shortName
            canvas.drawText(tag, colX[0], ry, rowPaint)
            canvas.drawText(fmt0(res.flowM3PerHour), colX[1], ry, rowPaint)
            canvas.drawText(fmt0(res.flowCfm), colX[2], ry, rowPaint)
            canvas.drawText(fmt2(res.faceVelocityMs), colX[3], ry, rowPaint)
            canvas.drawText(fmt2(res.ductVelocityMs), colX[4], ry, rowPaint)
            canvas.drawText(fmt0(res.makeUpAirM3PerHour), colX[5], ry, rowPaint)
        }
        y = matrixBottom + 16f

        // Section 6B: International Country Regulatory & Calculation Cross-Comparison
        val countryRowH = 16.5f
        val countryTableHeight = (bundle.allCountryResults.size + 1) * countryRowH + 22f
        ensureSpace(countryTableHeight + 30f)
        canvas.drawText("6B. ${bundle.allCountryResults.size}-COUNTRY REGULATORY & CALCULATION CROSS-COMPARISON", MARGIN_X, y, sectionPaint)
        y += 12f
        drawWrappedLines(
            "Active Jurisdiction: ${activeCountry.jurisdiction.countryName} (${activeCountry.jurisdiction.shortCode}) — ${activeCountry.jurisdiction.governingCodes}",
            valuePaint
        )
        drawWrappedLines("Method: ${activeCountry.jurisdiction.calculationMethodTitle}", bodyPaint)
        y += 4f
        ensureSpace(countryTableHeight)
        val cTableTop = y
        val cTableBottom = cTableTop + (bundle.allCountryResults.size + 1) * countryRowH + 4f
        canvas.drawRect(MARGIN_X, cTableTop, PAGE_WIDTH - MARGIN_X, cTableBottom, whitePaint)
        canvas.drawRect(MARGIN_X, cTableTop, PAGE_WIDTH - MARGIN_X, cTableBottom, borderPaint)
        canvas.drawRect(MARGIN_X, cTableTop, PAGE_WIDTH - MARGIN_X, cTableTop + countryRowH, navyPaint)

        val cColX = listOf(MARGIN_X + 6f, MARGIN_X + 125f, MARGIN_X + 315f, MARGIN_X + 375f, MARGIN_X + 430f, MARGIN_X + 480f)
        canvas.drawText("Country", cColX[0], cTableTop + 11.5f, headerTextPaint)
        canvas.drawText("Governing Codes", cColX[1], cTableTop + 11.5f, headerTextPaint)
        canvas.drawText("m³/h", cColX[2], cTableTop + 11.5f, headerTextPaint)
        canvas.drawText("CFM", cColX[3], cTableTop + 11.5f, headerTextPaint)
        canvas.drawText("Duct m/s", cColX[4], cTableTop + 11.5f, headerTextPaint)
        canvas.drawText("Check", cColX[5], cTableTop + 11.5f, headerTextPaint)

        val smallMonoPaint = Paint(bodyPaint).apply { textSize = 7.4f }
        val smallMonoBoldPaint = Paint(valuePaint).apply { textSize = 7.4f }
        bundle.allCountryResults.forEachIndexed { idx, cr ->
            val ry = cTableTop + countryRowH + 11.5f + idx * countryRowH
            val isActive = cr.jurisdiction == activeCountry.jurisdiction
            if (isActive) {
                val hlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E0F2FE") }
                canvas.drawRect(MARGIN_X + 1f, ry - 10.5f, PAGE_WIDTH - MARGIN_X - 1f, ry + 4.5f, hlPaint)
            } else if (idx % 2 == 1) {
                canvas.drawRect(MARGIN_X + 1f, ry - 10.5f, PAGE_WIDTH - MARGIN_X - 1f, ry + 4.5f, cardBgPaint)
            }
            val rPaint = if (isActive) smallMonoBoldPaint else smallMonoPaint
            val countryLabel = "${cr.jurisdiction.shortCode} ${cr.jurisdiction.countryName}".take(22)
            val codesShort = cr.jurisdiction.governingCodes.let { if (it.length > 40) it.take(38) + "…" else it }
            val statusStr = when {
                !cr.meetsCountryMinDuctVelocity -> "LOW"
                cr.exceedsCountryMaxDuctVelocity -> "HIGH"
                else -> "OK"
            }
            canvas.drawText(if (isActive) "$countryLabel ★" else countryLabel, cColX[0], ry, rPaint)
            canvas.drawText(codesShort, cColX[1], ry, rPaint)
            canvas.drawText(fmt0(cr.flowM3PerHour), cColX[2], ry, rPaint)
            canvas.drawText(fmt0(cr.flowCfm), cColX[3], ry, rPaint)
            canvas.drawText(fmt2(cr.ductVelocityMs), cColX[4], ry, rPaint)
            canvas.drawText(statusStr, cColX[5], ry, rPaint)
        }
        y = cTableBottom + 10f
        activeCountry.regulatoryNotes.forEach { note ->
            drawWrappedLines("• $note", bodyPaint, MARGIN_X + 6f)
        }
        y += 8f
        } // end sectionSelection.includeCrossComparison

        // Section 7: Detailed Scope of Works by Contractor
        ensureSpace(70f)
        canvas.drawText("7. MULTI-TRADE SCOPE OF WORKS & DCV RESPONSIBILITIES", MARGIN_X, y, sectionPaint)
        y += 14f
        bundle.contractorScopes.forEach { scope ->
            ensureSpace(44f)
            canvas.drawText("${scope.tradeTitle} [${scope.tradeCode}]", MARGIN_X + 4f, y, subSectionPaint)
            y += 12f
            drawWrappedLines(scope.summary, valuePaint, MARGIN_X + 6f)
            scope.responsibilities.forEachIndexed { i, item ->
                drawWrappedLines("${i + 1}. $item", bodyPaint, MARGIN_X + 10f)
            }
            y += 6f
        }

        // Section 8: General Regulatory Notes for All Contractors
        ensureSpace(75f)
        canvas.drawText("8. GENERAL REGULATORY NOTES (GCC, DW172, AS 1668, NZBC, SS 553/SCDF, ASHRAE, NFPA 96, EN 16282)", MARGIN_X, y, sectionPaint)
        y += 13f
        bundle.generalRegulatoryNotes.forEachIndexed { idx, note ->
            drawWrappedLines("${idx + 1}. $note", bodyPaint, MARGIN_X + 6f)
            y += 2f
        }
        y += 6f

        // Section 9: Multi-Trade Contractor Do's & Don'ts
        ensureSpace(75f)
        val doPaint = Paint(bodyPaint).apply {
            color = Color.parseColor("#047857")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val dontPaint = Paint(bodyPaint).apply {
            color = Color.parseColor("#B91C1C")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("9. CONTRACTOR DO'S & DON'TS BY TRADE (DW172 / ASHRAE / ASTM / NFPA / UL / NSF / IMC)", MARGIN_X, y, sectionPaint)
        y += 14f
        bundle.contractorDosAndDonts.forEach { guide ->
            ensureSpace(54f)
            canvas.drawText("${guide.tradeTitle} [${guide.tradeCode}] — ${guide.governingStandards}", MARGIN_X + 4f, y, subSectionPaint)
            y += 12f
            guide.dos.forEach { item ->
                drawWrappedLines("✓ $item", doPaint, MARGIN_X + 10f)
            }
            guide.donts.forEach { item ->
                drawWrappedLines("✗ $item", dontPaint, MARGIN_X + 10f)
            }
            y += 6f
        }
        } // end detailed-only trace, matrix, scopes, contractor tables

        // Facility-Specific Codes, Rules, Regulations, Do's & Don'ts
        if (sectionSelection.includeFacilityCompliance) {
        val doPaint = Paint(bodyPaint).apply {
            color = Color.parseColor("#047857")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val dontPaint = Paint(bodyPaint).apply {
            color = Color.parseColor("#B91C1C")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        ensureSpace(95f)
        canvas.drawText(
            "FACILITY CODES, RULES, DO'S & DON'TS — ${compliancePack.facilityTypeTitle.uppercase(Locale.US)}",
            MARGIN_X,
            y,
            sectionPaint
        )
        y += 13f
        drawWrappedLines("Applicable Facilities: ${compliancePack.applicableSpacesSubtitle}", valuePaint, MARGIN_X + 4f)
        y += 4f
        drawWrappedLines("Governing Codes & Standards:", subSectionPaint, MARGIN_X + 4f)
        compliancePack.governingCodesList.forEach { reg ->
            drawWrappedLines("• ${reg.codeTitle} (${reg.region} — ${reg.authority}): ${reg.scopeAndRequirements.firstOrNull() ?: ""}", bodyPaint, MARGIN_X + 8f)
        }
        y += 4f
        drawWrappedLines("Facility & Hood Design Rules:", subSectionPaint, MARGIN_X + 4f)
        compliancePack.hoodDesignRules.forEachIndexed { idx, rule ->
            drawWrappedLines("${idx + 1}. $rule", bodyPaint, MARGIN_X + 8f)
        }
        y += 4f
        drawWrappedLines("DO'S (Mandatory & Recommended Practices):", doPaint, MARGIN_X + 4f)
        compliancePack.dos.forEach { item ->
            drawWrappedLines("✓ $item", doPaint, MARGIN_X + 8f)
        }
        y += 4f
        drawWrappedLines("DON'TS (Prohibited Hazards & Violations):", dontPaint, MARGIN_X + 4f)
        compliancePack.donts.forEach { item ->
            drawWrappedLines("✗ $item", dontPaint, MARGIN_X + 8f)
        }
        y += 6f
        } // end sectionSelection.includeFacilityCompliance

        // Final Disclaimer, Creator Safety & Mandatory Report Notes
        y += 4f
        ensureSpace(95f)
        canvas.drawText("GENERAL DISCLAIMER, CREATOR SAFETY & MANDATORY NOTES", MARGIN_X, y, sectionPaint)
        y += 13f
        drawWrappedLines(CREATOR_SAFETY_DISCLAIMER, valuePaint, MARGIN_X + 4f)
        y += 4f
        if (bundle.userInterventionNotes.isNotEmpty()) {
            val hlNotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#92400E")
                textSize = 8.4f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            drawWrappedLines(
                "HIGHLIGHTED USER INTERVENTION AUDIT (${bundle.userInterventionNotes.size} MANUAL OVERRIDE(S) RECORDED):",
                hlNotePaint,
                MARGIN_X + 4f
            )
            bundle.userInterventionNotes.forEachIndexed { idx, n ->
                drawWrappedLines(
                    "  ⚠ ${idx + 1}. [${n.section}] ${n.parameterLabel}: ${n.previousValue} → ${n.newValue} — ${n.engineeringImpact}",
                    hlNotePaint,
                    MARGIN_X + 8f
                )
            }
            y += 4f
        } else {
            drawWrappedLines("• User Interventions: None — all airflow, duct, spigot, and containment values strictly reflect code defaults.", bodyPaint, MARGIN_X + 6f)
            y += 2f
        }
        GENERAL_REPORT_NOTES.forEach { note ->
            drawWrappedLines("• $note", bodyPaint, MARGIN_X + 6f)
            y += 2f
        }

        drawFooter(canvas, pageNumber)
        document.finishPage(page)

        document.writeTo(outputStream)
        document.close()
    }

    private fun drawArchitecturalHoodSchematicPdf(
        canvas: Canvas,
        bundle: FullCalculationBundle,
        left: Float,
        top: Float,
        width: Float,
        height: Float
    ) {
        val effective = bundle.effectiveInput
        val geom = bundle.installationGeometry
        val primary = bundle.primaryResult
        val spigots = bundle.spigotSizing
        val rec = bundle.hoodRecommendation

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F234B") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C7A652")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val crispStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 1.3f
        }
        val hoodFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2A4B8D") }
        val skirtFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3B5DA8") }
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E9C46A")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val rcpPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE68A")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            pathEffect = DashPathEffect(floatArrayOf(5f, 3f), 0f)
        }
        val cyanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7CA7FF")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val equipFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3B3422") }
        val titleText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E9C46A")
            textSize = 7.8f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val monoSmall = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 7.4f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val monoGold = Paint(monoSmall).apply {
            color = Color.parseColor("#FDE68A")
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        val frame = RectF(left, top, left + width, top + height)
        canvas.drawRoundRect(frame, 6f, 6f, bgPaint)
        canvas.drawRoundRect(frame, 6f, 6f, borderPaint)

        val splitX = left + width * 0.63f
        canvas.drawLine(splitX, top + 6f, splitX, top + height - 16f, borderPaint)

        // LEFT: Section Elevation & RCP Interface
        val eLeft = left + 8f
        val eRight = splitX - 8f
        val eW = eRight - eLeft
        val eCenter = eLeft + eW * 0.48f
        canvas.drawText("SECTION ELEVATION & RCP (${geom.openSidesCount}S OPEN • ${fmt2(geom.openSidesFactor)}×)", eLeft, top + 12f, titleText)

        val floorY = top + height - 20f
        val slabY = top + 20f
        val maxElev = geom.slabHeightAfflM.coerceAtLeast(3.2)
        val pxPerM = ((floorY - slabY) / maxElev).toFloat()
        fun elevY(m: Double): Float = (floorY - (m * pxPerM).toFloat()).coerceIn(slabY, floorY)

        val hobY = elevY(geom.applianceWorkingHeightM)
        val botY = elevY(geom.installationHeightAfflM)
        val topY = elevY(geom.hoodTopElevationAfflM).coerceAtMost(botY - 12f)
        val rcpY = elevY(geom.rcpCeilingHeightAfflM)

        val isWallByType = effective.hoodType == HoodType.WALL_CANOPY ||
            effective.hoodType == HoodType.BACKSHELF ||
            effective.hoodType == HoodType.EYEBROW ||
            effective.hoodType == HoodType.CONDENSATE_HOOD ||
            effective.hoodType == HoodType.TYPE_II_HEAT_EXHAUST ||
            effective.hoodType == HoodType.WATER_MIST_WASH_HOOD ||
            effective.hoodType == HoodType.ADVANCED_FILTRATION_HOOD ||
            effective.hoodType == HoodType.VENTLESS_RECIRCULATING
        val openSidesMethod = effective.openSidesMethod
        val hasRearWall = when (openSidesMethod) {
            com.example.domain.HoodOpenSidesMethod.SINGLE_SIDE_OPEN,
            com.example.domain.HoodOpenSidesMethod.TWO_SIDES_ADJACENT_CORNER,
            com.example.domain.HoodOpenSidesMethod.THREE_SIDES_OPEN -> true
            com.example.domain.HoodOpenSidesMethod.BOTH_SIDES_OPEN,
            com.example.domain.HoodOpenSidesMethod.ALL_FOUR_SIDES_OPEN -> false
            com.example.domain.HoodOpenSidesMethod.AUTO_FROM_HOOD_TYPE -> isWallByType
        }
        val hasLeftEndWall = openSidesMethod == com.example.domain.HoodOpenSidesMethod.SINGLE_SIDE_OPEN ||
            openSidesMethod == com.example.domain.HoodOpenSidesMethod.TWO_SIDES_ADJACENT_CORNER ||
            openSidesMethod == com.example.domain.HoodOpenSidesMethod.BOTH_SIDES_OPEN
        val hasRightEndWall = openSidesMethod == com.example.domain.HoodOpenSidesMethod.SINGLE_SIDE_OPEN ||
            openSidesMethod == com.example.domain.HoodOpenSidesMethod.BOTH_SIDES_OPEN
        val isWall = hasRearWall
        val isVentCeiling = effective.hoodType == HoodType.VENTILATED_CEILING
        val isVentless = effective.hoodType == HoodType.VENTLESS_RECIRCULATING
        val isEyebrow = effective.hoodType == HoodType.EYEBROW
        val wallX = eLeft + 22f
        val hoodW = when {
            isVentCeiling -> eW * 0.58f
            isEyebrow -> eW * 0.30f
            else -> eW * 0.42f
        }
        val hoodL = if (isWall) wallX + 3f else eCenter - hoodW * 0.5f
        val hoodR = hoodL + hoodW

        // Slab & FFL datum
        canvas.drawLine(eLeft, slabY, eRight, slabY, crispStroke)
        canvas.drawText("SLAB ${fmt2(geom.slabHeightAfflM)}m", eRight - 46f, slabY - 3f, monoSmall)
        canvas.drawLine(eLeft, floorY, eRight, floorY, crispStroke)
        canvas.drawText("0.00 FFL", eLeft, floorY - 3f, monoSmall)

        if (isWall) {
            canvas.drawLine(wallX, slabY, wallX, floorY, goldPaint)
        }
        // Dashed RCP line
        canvas.drawLine(if (isWall) wallX else eLeft, rcpY, eRight, rcpY, rcpPaint)
        // Drop rods
        if (!isWall) canvas.drawLine(hoodL + 8f, slabY, hoodL + 8f, topY, crispStroke)
        canvas.drawLine(hoodR - 8f, slabY, hoodR - 8f, topY, crispStroke)

        // RCP Infill skirt or trim
        if (geom.rcpIntersectionType == RcpIntersectionType.EXPOSED_SKIRT_INFILL_TO_RCP && topY > rcpY + 2f) {
            val sL = if (isWall) hoodL else hoodL + 8f
            val sR = hoodR - 8f
            canvas.drawRect(sL, rcpY, sR, topY, skirtFillPaint)
            canvas.drawRect(sL, rcpY, sR, topY, rcpPaint)
        }

        // Exhaust Spigot riser or self-contained ventless return grille
        if (isVentless) {
            val grilleW = hoodW * 0.65f
            val grilleL = hoodL + (hoodW - grilleW) * 0.5f
            val grilleT = (topY - 11f).coerceAtLeast(slabY + 4f)
            canvas.drawRect(grilleL, grilleT, grilleL + grilleW, topY, hoodFillPaint)
            canvas.drawRect(grilleL, grilleT, grilleL + grilleW, topY, goldPaint)
            canvas.drawText("RECIRC + UL300", grilleL + 2f, grilleT - 2f, monoGold)
        } else {
            val ductCenter = if (isWall) hoodL + hoodW * 0.35f else eCenter
            val ductW = 20f
            canvas.drawRect(ductCenter - ductW / 2f, slabY + 2f, ductCenter + ductW / 2f, topY, hoodFillPaint)
            canvas.drawRect(ductCenter - ductW / 2f, slabY + 2f, ductCenter + ductW / 2f, topY, cyanPaint)
        }

        // Canopy profile
        if (isVentCeiling) {
            canvas.drawRect(hoodL, topY, hoodR, botY, hoodFillPaint)
            canvas.drawRect(hoodL, topY, hoodR, botY, crispStroke)
        } else if (isEyebrow) {
            val p = Path().apply {
                moveTo(hoodL, topY)
                lineTo(hoodR - 14f, topY)
                lineTo(hoodR, botY)
                lineTo(hoodL, botY)
                close()
            }
            canvas.drawPath(p, hoodFillPaint)
            canvas.drawPath(p, crispStroke)
        } else {
            val p = Path().apply {
                val inset = if (isWall) 0f else 9f
                moveTo(hoodL + inset, topY)
                lineTo(hoodR - 9f, topY)
                lineTo(hoodR, botY)
                lineTo(hoodL, botY)
                close()
            }
            canvas.drawPath(p, hoodFillPaint)
            canvas.drawPath(p, crispStroke)
        }

        // Equipment Block
        val appL = if (isWall) hoodL + 2f else hoodL + 10f
        val appR = hoodR - 10f
        canvas.drawRect(appL, hobY, appR, floorY, equipFillPaint)
        canvas.drawRect(appL, hobY, appR, floorY, goldPaint)
        canvas.drawText("${fmt1(effective.effectiveConnectedKw)}kW", appL + 6f, (hobY + floorY) / 2f + 2f, monoSmall)

        // Elevation callout numbers on right of hood
        val dX = hoodR + 6f
        canvas.drawLine(dX, botY, dX, hobY, goldPaint)
        canvas.drawText("H ${fmt2(geom.clearanceHeightM)}m", dX + 3f, (botY + hobY) / 2f + 2f, monoGold)
        canvas.drawLine(dX, topY, dX, botY, cyanPaint)
        canvas.drawText("Hood ${effective.hoodBodyHeightMm}mm", dX + 3f, (topY + botY) / 2f + 2f, monoSmall)
        canvas.drawText("Inst ${fmt2(geom.installationHeightAfflM)}m AFFL", dX + 3f, floorY - 12f, monoSmall)
        val rcpBadge = when (geom.rcpIntersectionType) {
            RcpIntersectionType.EXPOSED_SKIRT_INFILL_TO_RCP -> "RCP ${fmt2(geom.rcpCeilingHeightAfflM)}m (+${geom.infillSkirtHeightMm}mm Skirt)"
            RcpIntersectionType.RECESSED_THROUGH_RCP -> "RCP ${fmt2(geom.rcpCeilingHeightAfflM)}m (-${geom.recessedIntoPlenumMm}mm Recess)"
            RcpIntersectionType.FLUSH_AT_RCP -> "RCP ${fmt2(geom.rcpCeilingHeightAfflM)}m (Flush)"
            RcpIntersectionType.FLUSH_INTEGRAL_CEILING -> "RCP ${fmt2(geom.rcpCeilingHeightAfflM)}m (Integral)"
        }
        canvas.drawText(rcpBadge, (eRight - 108f).coerceAtLeast(eLeft), (rcpY - 3f).coerceAtLeast(slabY + 9f), monoGold)

        // RIGHT: RCP Plan View
        val pLeft = splitX + 8f
        val pRight = left + width - 8f
        val pW = pRight - pLeft
        canvas.drawText("RCP PLAN INTERSECTION", pLeft, top + 12f, titleText)

        val planBoxTop = top + 20f
        val planBoxBot = floorY - 24f
        val planBoxH = (planBoxBot - planBoxTop).coerceAtLeast(50f)
        canvas.drawRect(pLeft, planBoxTop, pRight, planBoxBot, crispStroke)

        val aspect = (effective.hoodLengthM / effective.hoodDepthM.coerceAtLeast(0.5)).toFloat().coerceIn(0.8f, 3.0f)
        val availW = pW - 20f
        val availH = planBoxH - 20f
        var rw = availW
        var rh = rw / aspect
        if (rh > availH) {
            rh = availH
            rw = (rh * aspect).coerceAtMost(availW)
        }
        val hpL = pLeft + (pW - rw) / 2f
        val hpT = planBoxTop + (planBoxH - rh) / 2f
        val wallBarPaint = Paint(goldPaint).apply { strokeWidth = 2.6f }
        if (hasRearWall) canvas.drawLine(hpL - 3f, hpT - 2f, hpL + rw + 3f, hpT - 2f, wallBarPaint)
        if (hasLeftEndWall) canvas.drawLine(hpL - 2f, hpT - 2f, hpL - 2f, hpT + rh + 2f, wallBarPaint)
        if (hasRightEndWall) canvas.drawLine(hpL + rw + 2f, hpT - 2f, hpL + rw + 2f, hpT + rh + 2f, wallBarPaint)
        canvas.drawRect(hpL - 2f, hpT - 2f, hpL + rw + 2f, hpT + rh + 2f, rcpPaint)
        canvas.drawRect(hpL, hpT, hpL + rw, hpT + rh, hoodFillPaint)
        canvas.drawRect(hpL, hpT, hpL + rw, hpT + rh, crispStroke)
        val eqW = rw * (rec.totalEquipmentLengthMm / (effective.hoodLengthM * 1000.0)).toFloat().coerceIn(0.5f, 0.95f)
        val eqH = rh * (rec.maxEquipmentDepthMm / (effective.hoodDepthM * 1000.0)).toFloat().coerceIn(0.5f, 0.95f)
        val eqL = hpL + (rw - eqW) / 2f
        val eqT = if (isWall) hpT + 2f else hpT + (rh - eqH) / 2f
        canvas.drawRect(eqL, eqT, eqL + eqW, eqT + eqH, goldPaint)
        canvas.drawCircle(hpL + rw * 0.5f, hpT + rh * 0.45f, 4.5f, cyanPaint)

        canvas.drawText(
            "Hood: ${fmt0(effective.hoodLengthM * 1000)}×${fmt0(effective.hoodDepthM * 1000)}×${effective.hoodBodyHeightMm}mm",
            pLeft,
            planBoxBot + 10f,
            monoSmall
        )
        canvas.drawText(
            "Spigot: ${spigots.exhaustSpigotCount}×Ø${spigots.exhaustCircularDiameterMm}mm (${fmt1(primary.ductVelocityMs)}m/s)",
            pLeft,
            planBoxBot + 19f,
            monoGold
        )

        // Footer bar inside graphic
        val footerStr = "${effective.hoodPositionNumber.ifBlank { "POS-01" }} • ${effective.hoodType.shortLabel} • ${geom.rcpIntersectionType.shortLabel}"
        canvas.drawText(footerStr, left + 8f, top + height - 6f, monoGold)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val test = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(test) <= maxWidth) {
                current = StringBuilder(test)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
    private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
    private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
    private fun fmt3(v: Double): String = String.format(Locale.US, "%.3f", v)
}
