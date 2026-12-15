package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DimensionUnitSystem
import com.example.domain.DuctShape
import com.example.domain.HoodCalculationInput
import com.example.domain.HoodInstallationGeometry
import com.example.domain.HoodRecommendation
import com.example.domain.HoodType
import com.example.domain.RcpIntersectionType
import com.example.domain.SpigotSizingResult
import com.example.domain.StandardCalculationResult
import com.example.domain.SupplyAirResult
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEngineeringColors
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HoodDiagramCanvas(
    input: HoodCalculationInput,
    result: StandardCalculationResult,
    installationGeometry: HoodInstallationGeometry = HoodInstallationGeometry(),
    spigotSizing: SpigotSizingResult? = null,
    hoodRecommendation: HoodRecommendation? = null,
    supplyAirResult: SupplyAirResult? = null,
    unitSystem: DimensionUnitSystem = input.unitSystem,
    modifier: Modifier = Modifier
) {
    val engColors = LocalEngineeringColors.current
    val textMeasurer = rememberTextMeasurer()
    val infiniteTransition = rememberInfiniteTransition(label = "airflow_anim")
    val flowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flow_phase"
    )

    val royalStart = engColors.royalStart
    val royalEnd = engColors.royalEnd
    val goldAccent = engColors.royalGold
    val sapphireGlow = Color(0xFF7CA7FF)
    val supplyCyan = Color(0xFF5EEAD4)
    val rcpColor = Color(0xFFFDE68A)
    val crispLabel = Color(0xFFE5ECF9)
    val gridColor = Color(0xFF8AA8E6).copy(alpha = 0.12f)
    val hoodFill = Color(0xFF314D8F).copy(alpha = 0.45f)
    val skirtFill = Color(0xFF4769B5).copy(alpha = 0.35f)
    val isImperial = unitSystem == DimensionUnitSystem.IMPERIAL

    val shape = RoundedCornerShape(16.dp)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(276.dp)
            .clip(shape)
            .border(1.dp, goldAccent.copy(alpha = 0.45f), shape)
            .testTag("hood_elevation_rcp_canvas")
            .semantics {
                contentDescription =
                    "Architectural hood elevation and RCP intersection schematic: Length ${fmt2(input.hoodLengthM)}m, Depth ${fmt2(input.hoodDepthM)}m, Install height ${fmt2(installationGeometry.installationHeightAfflM)}m AFFL, Hood height ${input.hoodBodyHeightMm}mm, RCP ceiling ${fmt2(installationGeometry.rcpCeilingHeightAfflM)}m AFFL, ${installationGeometry.rcpIntersectionType.shortLabel}"
            }
    ) {
        val w = size.width
        val h = size.height

        // Royal Sapphire CAD Background
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(royalStart, royalEnd),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(goldAccent.copy(alpha = 0.11f), Color.Transparent),
                center = Offset(w * 0.34f, h * 0.50f),
                radius = w * 0.42f
            ),
            radius = w * 0.42f,
            center = Offset(w * 0.34f, h * 0.50f)
        )

        // Fine CAD Grid
        val step = 20.dp.toPx()
        var gx = 0f
        while (gx < w) {
            drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
            gx += step
        }
        var gy = 0f
        while (gy < h) {
            drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
            gy += step
        }

        // Split viewport: Left 63% Section Elevation + RCP, Right 35% RCP Plan Intersection Inset
        val dividerX = w * 0.635f
        drawLine(
            color = goldAccent.copy(alpha = 0.32f),
            start = Offset(dividerX, 10.dp.toPx()),
            end = Offset(dividerX, h - 24.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )

        // ============================================================
        // LEFT PANE: ARCHITECTURAL SECTION ELEVATION & RCP INTERFACE
        // ============================================================
        val elevLeft = 8.dp.toPx()
        val elevRight = dividerX - 8.dp.toPx()
        val elevW = (elevRight - elevLeft).coerceAtLeast(120.dp.toPx())
        val elevCenterX = elevLeft + elevW * 0.50f

        // Header Tag inside Left Pane
        val elevHeaderMeasure = textMeasurer.measure(
            text = "SECTION ELEVATION & RCP (${installationGeometry.openSidesCount}S OPEN • ${fmt2(installationGeometry.openSidesFactor)}×)",
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.2.sp,
                color = goldAccent
            )
        )
        drawText(elevHeaderMeasure, topLeft = Offset(elevLeft + 4.dp.toPx(), 6.dp.toPx()))

        // Vertical elevation scaling: 0.00m FFL at floorY, slabHeightAfflM at slabY
        val floorY = h - 28.dp.toPx()
        val slabY = 24.dp.toPx()
        val maxElevM = installationGeometry.slabHeightAfflM.coerceAtLeast(3.2)
        val pxPerMeter = ((floorY - slabY) / maxElevM).toFloat()

        fun elevToY(metersAffl: Double): Float =
            (floorY - (metersAffl * pxPerMeter).toFloat()).coerceIn(slabY, floorY)

        val hobY = elevToY(installationGeometry.applianceWorkingHeightM)
        val canopyBottomY = elevToY(installationGeometry.installationHeightAfflM)
        val canopyTopY = elevToY(installationGeometry.hoodTopElevationAfflM)
            .coerceAtMost(canopyBottomY - 14.dp.toPx())
        val rcpY = elevToY(installationGeometry.rcpCeilingHeightAfflM)

        val openSidesMethod = input.openSidesMethod
        val openSidesCount = installationGeometry.openSidesCount
        val isWallByType = input.hoodType in listOf(
            HoodType.WALL_CANOPY,
            HoodType.BACKSHELF,
            HoodType.EYEBROW,
            HoodType.CONDENSATE_HOOD,
            HoodType.TYPE_II_HEAT_EXHAUST,
            HoodType.WATER_MIST_WASH_HOOD,
            HoodType.ADVANCED_FILTRATION_HOOD,
            HoodType.VENTLESS_RECIRCULATING
        )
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
        val isVentCeiling = input.hoodType == HoodType.VENTILATED_CEILING
        val isVentless = input.hoodType == HoodType.VENTLESS_RECIRCULATING

        val wallX = elevLeft + 26.dp.toPx()
        val hoodWidthPx = when {
            isVentCeiling -> elevW * 0.62f
            input.hoodType == HoodType.EYEBROW -> elevW * 0.34f
            else -> elevW * 0.44f
        }
        val hoodLeft = if (isWall) wallX + 4.dp.toPx() else elevCenterX - hoodWidthPx * 0.5f
        val hoodRight = hoodLeft + hoodWidthPx

        // Structural Concrete Slab line + diagonal hatch ticks
        drawLine(
            color = crispLabel.copy(alpha = 0.72f),
            start = Offset(elevLeft + 6.dp.toPx(), slabY),
            end = Offset(elevRight - 6.dp.toPx(), slabY),
            strokeWidth = 2.dp.toPx()
        )
        var hx = elevLeft + 10.dp.toPx()
        while (hx < elevRight - 10.dp.toPx()) {
            drawLine(
                color = crispLabel.copy(alpha = 0.35f),
                start = Offset(hx, slabY),
                end = Offset(hx + 5.dp.toPx(), slabY - 5.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
            hx += 9.dp.toPx()
        }
        val slabLabelMeasure = textMeasurer.measure(
            text = "SLAB ${formatElevation(installationGeometry.slabHeightAfflM, isImperial)}",
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 8.4.sp,
                color = crispLabel.copy(alpha = 0.85f)
            )
        )
        drawText(slabLabelMeasure, topLeft = Offset(elevRight - slabLabelMeasure.size.width - 4.dp.toPx(), slabY - 12.dp.toPx()))

        // Rear Structural Wall (when wall/backshelf/condensate)
        if (isWall) {
            drawLine(
                color = goldAccent.copy(alpha = 0.75f),
                start = Offset(wallX, slabY),
                end = Offset(wallX, floorY),
                strokeWidth = 2.4.dp.toPx()
            )
            // Rear SS Z-Cleat Bracket
            drawRect(
                color = goldAccent,
                topLeft = Offset(wallX - 1.dp.toPx(), canopyTopY + 3.dp.toPx()),
                size = Size(5.dp.toPx(), 10.dp.toPx())
            )
        }

        // Floor Datum Line (0.00m FFL)
        drawLine(
            color = crispLabel.copy(alpha = 0.50f),
            start = Offset(elevLeft + 6.dp.toPx(), floorY),
            end = Offset(elevRight - 6.dp.toPx(), floorY),
            strokeWidth = 1.5.dp.toPx()
        )
        val fflMeasure = textMeasurer.measure(
            text = "0.00 FFL",
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 7.5.sp,
                color = crispLabel.copy(alpha = 0.7f)
            )
        )
        drawText(fflMeasure, topLeft = Offset(elevLeft + 6.dp.toPx(), floorY - fflMeasure.size.height - 2.dp.toPx()))

        // RCP False Ceiling Plane (Dashed Horizontal Line)
        val rcpLeftStop = if (isWall) wallX else elevLeft + 8.dp.toPx()
        drawLine(
            color = rcpColor.copy(alpha = 0.85f),
            start = Offset(rcpLeftStop, rcpY),
            end = Offset(elevRight - 6.dp.toPx(), rcpY),
            strokeWidth = 1.6.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
        )
        // Small ceiling grid T-bar ticks on RCP line
        var tx = rcpLeftStop + 12.dp.toPx()
        while (tx < elevRight - 14.dp.toPx()) {
            if (tx < hoodLeft - 4.dp.toPx() || tx > hoodRight + 4.dp.toPx()) {
                drawLine(
                    color = rcpColor.copy(alpha = 0.55f),
                    start = Offset(tx, rcpY - 3.dp.toPx()),
                    end = Offset(tx, rcpY),
                    strokeWidth = 1.dp.toPx()
                )
            }
            tx += 18.dp.toPx()
        }

        // Structural M10 Drop Rods from Concrete Slab to Hood Top
        val leftRodX = hoodLeft + 10.dp.toPx()
        val rightRodX = hoodRight - 10.dp.toPx()
        if (!isWall) {
            drawLine(
                color = crispLabel.copy(alpha = 0.58f),
                start = Offset(leftRodX, slabY),
                end = Offset(leftRodX, canopyTopY),
                strokeWidth = 1.4.dp.toPx()
            )
        }
        drawLine(
            color = crispLabel.copy(alpha = 0.58f),
            start = Offset(rightRodX, slabY),
            end = Offset(rightRodX, canopyTopY),
            strokeWidth = 1.4.dp.toPx()
        )

        // RCP Intersection Infill Skirt / Recessed Trim
        when (installationGeometry.rcpIntersectionType) {
            RcpIntersectionType.EXPOSED_SKIRT_INFILL_TO_RCP -> {
                if (canopyTopY > rcpY + 2.dp.toPx()) {
                    val skirtInset = if (isWall) 0f else 10.dp.toPx()
                    val skirtLeft = hoodLeft + skirtInset
                    val skirtRight = hoodRight - 10.dp.toPx()
                    drawRect(
                        color = skirtFill,
                        topLeft = Offset(skirtLeft, rcpY),
                        size = Size((skirtRight - skirtLeft).coerceAtLeast(16.dp.toPx()), canopyTopY - rcpY)
                    )
                    drawRect(
                        color = rcpColor.copy(alpha = 0.85f),
                        topLeft = Offset(skirtLeft, rcpY),
                        size = Size((skirtRight - skirtLeft).coerceAtLeast(16.dp.toPx()), canopyTopY - rcpY),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
            }
            RcpIntersectionType.RECESSED_THROUGH_RCP -> {
                // Highlight 50x50 SS Trim Angles at RCP intersection points
                val trimSize = 5.dp.toPx()
                drawRect(goldAccent, Offset(hoodLeft - trimSize, rcpY - trimSize / 2f), Size(trimSize * 1.4f, trimSize))
                drawRect(goldAccent, Offset(hoodRight - trimSize * 0.4f, rcpY - trimSize / 2f), Size(trimSize * 1.4f, trimSize))
            }
            RcpIntersectionType.FLUSH_AT_RCP -> {
                val trimSize = 5.dp.toPx()
                drawRect(goldAccent, Offset(hoodLeft - trimSize, rcpY - trimSize / 2f), Size(trimSize * 1.4f, trimSize))
                drawRect(goldAccent, Offset(hoodRight - trimSize * 0.4f, rcpY - trimSize / 2f), Size(trimSize * 1.4f, trimSize))
            }
            RcpIntersectionType.FLUSH_INTEGRAL_CEILING -> {
                // Perimeter SS L-angles flush at RCP
                drawRect(goldAccent, Offset(hoodLeft - 4.dp.toPx(), rcpY - 3.dp.toPx()), Size(6.dp.toPx(), 6.dp.toPx()))
                drawRect(goldAccent, Offset(hoodRight - 2.dp.toPx(), rcpY - 3.dp.toPx()), Size(6.dp.toPx(), 6.dp.toPx()))
            }
        }

        // Exhaust Spigot & Riser into Slab Void (or Internal HEPA/Carbon Recirculating Grille if Ventless)
        val ductWidthPx = if (input.ductShape == DuctShape.CIRCULAR) 24.dp.toPx() else 30.dp.toPx()
        val ductCenterX = if (isWall) hoodLeft + hoodWidthPx * 0.34f else elevCenterX
        val ductTopY = slabY + 3.dp.toPx()
        if (isVentless) {
            // Self-contained top multi-stage filtration cabinet (Baffle -> HEPA -> Carbon + Inbuilt UL 300)
            // Replaces empty ceiling void with proportional recirculating treatment unit above the canopy
            val cabW = hoodWidthPx * 0.72f
            val cabLeft = hoodLeft + (hoodWidthPx - cabW) / 2f
            val maxCabH = (canopyTopY - slabY - 12.dp.toPx()).coerceIn(22.dp.toPx(), 46.dp.toPx())
            val cabTop = canopyTopY - maxCabH

            drawRoundRect(
                color = hoodFill,
                topLeft = Offset(cabLeft, cabTop),
                size = Size(cabW, maxCabH),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
            drawRoundRect(
                color = goldAccent,
                topLeft = Offset(cabLeft, cabTop),
                size = Size(cabW, maxCabH),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = Stroke(width = 1.6.dp.toPx())
            )

            // Horizontal filtration stage bands: Baffle -> H13 HEPA -> Carbon
            val stageH = maxCabH / 3f
            drawRect(
                color = goldAccent.copy(alpha = 0.24f),
                topLeft = Offset(cabLeft + 3.dp.toPx(), cabTop + stageH * 2f + 1.dp.toPx()),
                size = Size(cabW - 6.dp.toPx(), stageH - 2.dp.toPx())
            )
            drawRect(
                color = sapphireGlow.copy(alpha = 0.28f),
                topLeft = Offset(cabLeft + 3.dp.toPx(), cabTop + stageH + 1.dp.toPx()),
                size = Size(cabW - 6.dp.toPx(), stageH - 2.dp.toPx())
            )
            drawRect(
                color = supplyCyan.copy(alpha = 0.28f),
                topLeft = Offset(cabLeft + 3.dp.toPx(), cabTop + 2.dp.toPx()),
                size = Size(cabW - 6.dp.toPx(), stageH - 3.dp.toPx())
            )

            // Inbuilt UL 300 Suppression Cylinder Emblem on Right Side
            val cylW = 9.dp.toPx()
            val cylH = maxCabH * 0.72f
            drawRoundRect(
                color = Color(0xFFDC2626).copy(alpha = 0.85f),
                topLeft = Offset(cabLeft + cabW - cylW - 4.dp.toPx(), canopyTopY - cylH - 3.dp.toPx()),
                size = Size(cylW, cylH),
                cornerRadius = CornerRadius(3.dp.toPx())
            )

            // Clean-Air Recirculation Louver Arrows exiting top-left and top-right into room
            val pulseShift = flowPhase * 7.dp.toPx()
            listOf(cabLeft + cabW * 0.26f, cabLeft + cabW * 0.56f).forEach { ax ->
                drawLine(
                    color = supplyCyan,
                    start = Offset(ax, cabTop),
                    end = Offset(ax, (cabTop - 8.dp.toPx() - pulseShift).coerceAtLeast(slabY + 2.dp.toPx())),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            val ventlessTag = textMeasurer.measure(
                text = "HEPA+CARBON+UL300",
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.8.sp,
                    color = crispLabel
                )
            )
            drawText(
                ventlessTag,
                topLeft = Offset(
                    cabLeft + ((cabW - ventlessTag.size.width) / 2f).coerceAtLeast(2.dp.toPx()),
                    cabTop + (maxCabH - ventlessTag.size.height) / 2f
                )
            )
        } else {
            drawRect(
                color = hoodFill,
                topLeft = Offset(ductCenterX - ductWidthPx / 2f, ductTopY),
                size = Size(ductWidthPx, (canopyTopY - ductTopY).coerceAtLeast(8.dp.toPx()))
            )
            drawRect(
                color = sapphireGlow,
                topLeft = Offset(ductCenterX - ductWidthPx / 2f, ductTopY),
                size = Size(ductWidthPx, (canopyTopY - ductTopY).coerceAtLeast(8.dp.toPx())),
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        // Optional Hood-Integrated Supply Spigot on front deck
        val hasHoodSupply = supplyAirResult?.supplyThroughHood == true
        if (hasHoodSupply && !isVentCeiling) {
            val supCenterX = hoodRight - hoodWidthPx * 0.22f
            val supW = 16.dp.toPx()
            drawRect(
                color = supplyCyan.copy(alpha = 0.25f),
                topLeft = Offset(supCenterX - supW / 2f, ductTopY),
                size = Size(supW, (canopyTopY - ductTopY).coerceAtLeast(8.dp.toPx()))
            )
            drawRect(
                color = supplyCyan,
                topLeft = Offset(supCenterX - supW / 2f, ductTopY),
                size = Size(supW, (canopyTopY - ductTopY).coerceAtLeast(8.dp.toPx())),
                style = Stroke(width = 1.3.dp.toPx())
            )
            // Downward supply flow indicator
            val supArrowY = ductTopY + flowPhase * ((canopyTopY - ductTopY).coerceAtLeast(10.dp.toPx()) - 6.dp.toPx())
            drawLine(
                color = supplyCyan,
                start = Offset(supCenterX, supArrowY),
                end = Offset(supCenterX, (supArrowY + 7.dp.toPx()).coerceAtMost(canopyTopY)),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Canopy / Ventilated Ceiling / Condensate Hood Profile
        if (isVentCeiling) {
            drawRect(
                color = hoodFill,
                topLeft = Offset(hoodLeft, canopyTopY),
                size = Size(hoodWidthPx, canopyBottomY - canopyTopY)
            )
            drawRect(
                color = crispLabel.copy(alpha = 0.94f),
                topLeft = Offset(hoodLeft, canopyTopY),
                size = Size(hoodWidthPx, canopyBottomY - canopyTopY),
                style = Stroke(width = 1.8.dp.toPx())
            )
            val cassettes = 5
            for (c in 1 until cassettes) {
                val cx = hoodLeft + (hoodWidthPx * c / cassettes)
                drawLine(
                    color = goldAccent.copy(alpha = 0.85f),
                    start = Offset(cx, canopyTopY),
                    end = Offset(cx, canopyBottomY),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
        } else {
            val canopyPath = Path().apply {
                if (input.hoodType == HoodType.BACKSHELF || input.hoodType == HoodType.EYEBROW) {
                    moveTo(hoodLeft, canopyTopY)
                    lineTo(hoodLeft + hoodWidthPx * 0.72f, canopyTopY)
                    lineTo(hoodLeft + hoodWidthPx * 0.88f, canopyBottomY)
                    lineTo(hoodLeft, canopyBottomY)
                    close()
                } else {
                    val topInset = if (isWall) 0f else 12.dp.toPx()
                    moveTo(hoodLeft + topInset, canopyTopY)
                    lineTo(hoodRight - 12.dp.toPx(), canopyTopY)
                    lineTo(hoodRight, canopyBottomY)
                    lineTo(hoodLeft, canopyBottomY)
                    close()
                }
            }
            drawPath(canopyPath, color = hoodFill)
            drawPath(canopyPath, color = crispLabel.copy(alpha = 0.94f), style = Stroke(width = 1.8.dp.toPx()))

            if (input.hoodType == HoodType.CONDENSATE_HOOD || input.hoodType == HoodType.TYPE_II_HEAT_EXHAUST) {
                drawLine(
                    color = sapphireGlow,
                    start = Offset(hoodLeft + 2.dp.toPx(), canopyBottomY - 3.dp.toPx()),
                    end = Offset(hoodRight - 2.dp.toPx(), canopyBottomY - 3.dp.toPx()),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            } else {
                drawLine(
                    color = goldAccent,
                    start = Offset(hoodLeft + 10.dp.toPx(), canopyBottomY - 4.dp.toPx()),
                    end = Offset(hoodLeft + hoodWidthPx * 0.42f, canopyTopY + 4.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Appliance block underneath with overhang inset
        val overhangInset = (input.overhangM / 0.6).coerceIn(0.05, 0.35).toFloat() * 24.dp.toPx()
        val appLeft = if (isWall) hoodLeft + 2.dp.toPx() else hoodLeft + overhangInset
        val appRight = hoodRight - overhangInset
        val appWidth = (appRight - appLeft).coerceAtLeast(24.dp.toPx())
        drawRoundRect(
            color = goldAccent.copy(alpha = 0.24f),
            topLeft = Offset(appLeft, hobY),
            size = Size(appWidth, floorY - hobY),
            cornerRadius = CornerRadius(3.dp.toPx())
        )
        drawRoundRect(
            color = goldAccent,
            topLeft = Offset(appLeft, hobY),
            size = Size(appWidth, floorY - hobY),
            cornerRadius = CornerRadius(3.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx())
        )
        val kwBadge = textMeasurer.measure(
            text = "${fmt1(input.effectiveConnectedKw)} kW",
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                color = crispLabel
            )
        )
        drawText(
            kwBadge,
            topLeft = Offset(appLeft + (appWidth - kwBadge.size.width) / 2f, (hobY + floorY) / 2f - kwBadge.size.height / 2f)
        )

        // Animated Thermal Plume Streamlines
        val streamCount = 4
        for (i in 0 until streamCount) {
            val frac = (i + 0.5f) / streamCount
            val startX = appLeft + appWidth * frac
            val waveOffset = sin((flowPhase * 2f * Math.PI + i * 1.3).toDouble()).toFloat() * 3.5.dp.toPx()
            val plumeBrush = Brush.verticalGradient(
                colors = listOf(sapphireGlow, goldAccent),
                startY = canopyBottomY,
                endY = hobY
            )
            val streamPath = Path().apply {
                moveTo(startX, hobY - 2.dp.toPx())
                cubicTo(
                    startX + waveOffset,
                    (hobY + canopyBottomY) * 0.56f,
                    startX - waveOffset,
                    (hobY + canopyBottomY) * 0.34f,
                    startX + (ductCenterX - startX) * 0.24f,
                    canopyBottomY + 2.dp.toPx()
                )
            }
            drawPath(
                path = streamPath,
                brush = plumeBrush,
                style = Stroke(
                    width = 1.7.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(6.dp.toPx(), 5.dp.toPx()),
                        phase = -flowPhase * 22.dp.toPx()
                    )
                )
            )
        }

        // Animated Exhaust Arrow in Riser (hidden for self-contained ventless hoods)
        if (!isVentless) {
            val arrowTravel = (canopyTopY - ductTopY).coerceAtLeast(10.dp.toPx())
            val arrowY = canopyTopY - 3.dp.toPx() - flowPhase * (arrowTravel - 6.dp.toPx()).coerceAtLeast(4.dp.toPx())
            drawLine(
                color = goldAccent,
                start = Offset(ductCenterX, (arrowY + 8.dp.toPx()).coerceAtMost(canopyTopY)),
                end = Offset(ductCenterX, arrowY),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Elevation Dimension Callouts on Right Side of Elevation Pane
        val dimX1 = hoodRight + 10.dp.toPx()
        // 1) Clearance H (Hob to Hood Lip)
        drawDimLine(
            startY = canopyBottomY,
            endY = hobY,
            x = dimX1,
            color = goldAccent
        )
        val hLabel = textMeasurer.measure(
            text = "H ${formatElevation(installationGeometry.clearanceHeightM, isImperial)}",
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.6.sp,
                color = goldAccent
            )
        )
        drawText(hLabel, topLeft = Offset(dimX1 + 4.dp.toPx(), (canopyBottomY + hobY) / 2f - hLabel.size.height / 2f))

        // 2) Hood Body Height (canopyTopY to canopyBottomY)
        drawDimLine(
            startY = canopyTopY,
            endY = canopyBottomY,
            x = dimX1,
            color = sapphireGlow
        )
        val bodyText = if (isImperial) {
            "Hood ${fmt1(input.hoodBodyHeightMm / 25.4)}\""
        } else {
            "Hood ${input.hoodBodyHeightMm}mm"
        }
        val bodyLabel = textMeasurer.measure(
            text = bodyText,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.4.sp,
                color = sapphireGlow
            )
        )
        drawText(bodyLabel, topLeft = Offset(dimX1 + 4.dp.toPx(), (canopyTopY + canopyBottomY) / 2f - bodyLabel.size.height / 2f))

        // 3) Installation Height AFFL (Floor to Hood Lip) further right
        val dimX2 = (dimX1 + 52.dp.toPx()).coerceAtMost(elevRight - 46.dp.toPx())
        if (dimX2 > dimX1 + 26.dp.toPx()) {
            drawDimLine(
                startY = canopyBottomY,
                endY = floorY,
                x = dimX2,
                color = crispLabel.copy(alpha = 0.85f)
            )
            val instText = "Inst\n${formatElevation(installationGeometry.installationHeightAfflM, isImperial)}"
            val instMeasure = textMeasurer.measure(
                text = instText,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 8.2.sp,
                    color = crispLabel
                )
            )
            drawText(instMeasure, topLeft = Offset(dimX2 + 3.dp.toPx(), (canopyBottomY + floorY) / 2f - instMeasure.size.height / 2f))
        }

        // RCP Height & Skirt/Recess Badge
        val rcpTagText = when (installationGeometry.rcpIntersectionType) {
            RcpIntersectionType.EXPOSED_SKIRT_INFILL_TO_RCP ->
                "RCP ${formatElevation(installationGeometry.rcpCeilingHeightAfflM, isImperial)} (+${installationGeometry.infillSkirtHeightMm}mm Skirt)"
            RcpIntersectionType.RECESSED_THROUGH_RCP ->
                "RCP ${formatElevation(installationGeometry.rcpCeilingHeightAfflM, isImperial)} (-${installationGeometry.recessedIntoPlenumMm}mm Recess)"
            RcpIntersectionType.FLUSH_AT_RCP ->
                "RCP ${formatElevation(installationGeometry.rcpCeilingHeightAfflM, isImperial)} (Flush)"
            RcpIntersectionType.FLUSH_INTEGRAL_CEILING ->
                "RCP ${formatElevation(installationGeometry.rcpCeilingHeightAfflM, isImperial)} (Integral)"
        }
        val rcpTagMeasure = textMeasurer.measure(
            text = rcpTagText,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.2.sp,
                color = rcpColor
            )
        )
        drawText(
            rcpTagMeasure,
            topLeft = Offset(
                (elevRight - rcpTagMeasure.size.width - 4.dp.toPx()).coerceAtLeast(elevLeft + 4.dp.toPx()),
                (rcpY - rcpTagMeasure.size.height - 2.dp.toPx()).coerceAtLeast(slabY + 2.dp.toPx())
            )
        )

        // Duct Velocity & Spigot Label near top left of duct
        val ductSpecShort = spigotSizing?.let {
            if (input.ductShape == DuctShape.CIRCULAR) {
                "${it.exhaustSpigotCount}×Ø${it.exhaustCircularDiameterMm}"
            } else {
                "${it.exhaustSpigotCount}×${it.exhaustRectWidthMm}x${it.exhaustRectHeightMm}"
            }
        } ?: ""
        val ductBadgeText = "$ductSpecShort ${fmt1(result.ductVelocityMs)}m/s".trim()
        val ductMeasure = textMeasurer.measure(
            text = ductBadgeText,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.4.sp,
                color = sapphireGlow
            )
        )
        drawText(
            ductMeasure,
            topLeft = Offset(elevLeft + 6.dp.toPx(), slabY + 3.dp.toPx())
        )

        // ============================================================
        // RIGHT PANE: RCP PLAN INTERSECTION & OVERHANG TOP VIEW
        // ============================================================
        val planLeft = dividerX + 8.dp.toPx()
        val planRight = w - 8.dp.toPx()
        val planW = (planRight - planLeft).coerceAtLeast(70.dp.toPx())

        val planHeader = textMeasurer.measure(
            text = "RCP PLAN ($openSidesCount OPEN SIDES)",
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.0.sp,
                color = goldAccent
            )
        )
        drawText(planHeader, topLeft = Offset(planLeft, 6.dp.toPx()))

        val boxTop = 26.dp.toPx()
        val boxBottom = floorY - 38.dp.toPx()
        val boxH = (boxBottom - boxTop).coerceAtLeast(70.dp.toPx())
        val boxSize = Size(planW, boxH)

        // RCP 600x600 Ceiling Tile Grid Background Box
        drawRoundRect(
            color = Color(0xFF13264D).copy(alpha = 0.7f),
            topLeft = Offset(planLeft, boxTop),
            size = boxSize,
            cornerRadius = CornerRadius(6.dp.toPx())
        )
        drawRoundRect(
            color = rcpColor.copy(alpha = 0.4f),
            topLeft = Offset(planLeft, boxTop),
            size = boxSize,
            cornerRadius = CornerRadius(6.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )
        val tileStep = 16.dp.toPx()
        var txPlan = planLeft + tileStep
        while (txPlan < planRight - 2.dp.toPx()) {
            drawLine(rcpColor.copy(alpha = 0.16f), Offset(txPlan, boxTop), Offset(txPlan, boxBottom), 1f)
            txPlan += tileStep
        }
        var tyPlan = boxTop + tileStep
        while (tyPlan < boxBottom - 2.dp.toPx()) {
            drawLine(rcpColor.copy(alpha = 0.16f), Offset(planLeft, tyPlan), Offset(planRight, tyPlan), 1f)
            tyPlan += tileStep
        }

        // Scaled Hood Plan Box inside RCP grid
        val padPlan = 12.dp.toPx()
        val availW = (planW - padPlan * 2f).coerceAtLeast(36.dp.toPx())
        val availH = (boxH - padPlan * 2f).coerceAtLeast(30.dp.toPx())
        val aspect = (input.hoodLengthM / input.hoodDepthM.coerceAtLeast(0.5)).toFloat().coerceIn(0.8f, 3.2f)
        var rectW = availW
        var rectH = rectW / aspect
        if (rectH > availH) {
            rectH = availH
            rectW = (rectH * aspect).coerceAtMost(availW)
        }
        val hoodPlanLeft = planLeft + (planW - rectW) / 2f
        val hoodPlanTop = boxTop + (boxH - rectH) / 2f

        // Structural boundary walls in Plan View driven by openSidesMethod
        if (hasRearWall) {
            drawLine(
                color = goldAccent,
                start = Offset(hoodPlanLeft - 4.dp.toPx(), hoodPlanTop - 3.dp.toPx()),
                end = Offset(hoodPlanLeft + rectW + 4.dp.toPx(), hoodPlanTop - 3.dp.toPx()),
                strokeWidth = 3.0.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        if (hasLeftEndWall) {
            drawLine(
                color = goldAccent,
                start = Offset(hoodPlanLeft - 3.dp.toPx(), hoodPlanTop - 3.dp.toPx()),
                end = Offset(hoodPlanLeft - 3.dp.toPx(), hoodPlanTop + rectH + 3.dp.toPx()),
                strokeWidth = 3.0.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        if (hasRightEndWall) {
            drawLine(
                color = goldAccent,
                start = Offset(hoodPlanLeft + rectW + 3.dp.toPx(), hoodPlanTop - 3.dp.toPx()),
                end = Offset(hoodPlanLeft + rectW + 3.dp.toPx(), hoodPlanTop + rectH + 3.dp.toPx()),
                strokeWidth = 3.0.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // 50x50 SS RCP Trim Angle / Flange Ring around Hood Plan
        drawRect(
            color = rcpColor.copy(alpha = 0.85f),
            topLeft = Offset(hoodPlanLeft - 3.dp.toPx(), hoodPlanTop - 3.dp.toPx()),
            size = Size(rectW + 6.dp.toPx(), rectH + 6.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
        )
        // Hood Plan Outer Body
        drawRect(
            color = hoodFill,
            topLeft = Offset(hoodPlanLeft, hoodPlanTop),
            size = Size(rectW, rectH)
        )
        drawRect(
            color = crispLabel,
            topLeft = Offset(hoodPlanLeft, hoodPlanTop),
            size = Size(rectW, rectH),
            style = Stroke(width = 1.8.dp.toPx())
        )

        // Dashed Equipment Footprint inside Hood Plan (showing Overhang)
        val eqLenFrac = hoodRecommendation?.let {
            (it.totalEquipmentLengthMm / (input.hoodLengthM * 1000.0)).toFloat().coerceIn(0.45f, 0.96f)
        } ?: 0.82f
        val eqDepFrac = hoodRecommendation?.let {
            (it.maxEquipmentDepthMm / (input.hoodDepthM * 1000.0)).toFloat().coerceIn(0.45f, 0.96f)
        } ?: 0.80f
        val eqPlanW = rectW * eqLenFrac
        val eqPlanH = rectH * eqDepFrac
        val eqPlanLeft = hoodPlanLeft + (rectW - eqPlanW) / 2f
        val eqPlanTop = if (isWall) hoodPlanTop + 2.dp.toPx() else hoodPlanTop + (rectH - eqPlanH) / 2f

        drawRect(
            color = goldAccent,
            topLeft = Offset(eqPlanLeft, eqPlanTop),
            size = Size(eqPlanW, eqPlanH),
            style = Stroke(
                width = 1.3.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
            )
        )

        // Exhaust Spigot Collar(s) in Plan
        val spCount = (spigotSizing?.exhaustSpigotCount ?: 1).coerceIn(1, 4)
        for (s in 0 until spCount) {
            val cx = hoodPlanLeft + rectW * ((s + 0.5f) / spCount)
            val cy = if (isWall) hoodPlanTop + rectH * 0.36f else hoodPlanTop + rectH * 0.50f
            val rPx = 5.5.dp.toPx()
            if (input.ductShape == DuctShape.CIRCULAR) {
                drawCircle(sapphireGlow.copy(alpha = 0.35f), rPx, Offset(cx, cy))
                drawCircle(sapphireGlow, rPx, Offset(cx, cy), style = Stroke(1.4.dp.toPx()))
            } else {
                drawRect(
                    color = sapphireGlow.copy(alpha = 0.35f),
                    topLeft = Offset(cx - rPx * 1.2f, cy - rPx * 0.8f),
                    size = Size(rPx * 2.4f, rPx * 1.6f)
                )
                drawRect(
                    color = sapphireGlow,
                    topLeft = Offset(cx - rPx * 1.2f, cy - rPx * 0.8f),
                    size = Size(rPx * 2.4f, rPx * 1.6f),
                    style = Stroke(1.4.dp.toPx())
                )
            }
        }

        // Supply Spigot Collar(s) on front plenum if supplyThroughHood
        if (hasHoodSupply) {
            val supCount = (spigotSizing?.supplySpigotCount ?: 1).coerceIn(1, 3)
            for (s in 0 until supCount) {
                val cx = hoodPlanLeft + rectW * ((s + 0.5f) / supCount)
                val cy = hoodPlanTop + rectH * 0.80f
                val rPx = 4.dp.toPx()
                drawCircle(supplyCyan.copy(alpha = 0.35f), rPx, Offset(cx, cy))
                drawCircle(supplyCyan, rPx, Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
            }
        }

        // Plan Dimensions & Overhang Callout underneath RCP Box
        val hoodDimsStr = if (isImperial) {
            "${fmt2(input.hoodLengthM * 3.28084)}' × ${fmt2(input.hoodDepthM * 3.28084)}'"
        } else {
            "${(input.hoodLengthM * 1000).roundToInt()}×${(input.hoodDepthM * 1000).roundToInt()}mm"
        }
        val eqDimsStr = hoodRecommendation?.let {
            if (isImperial) {
                "Eq: ${fmt2(it.totalEquipmentLengthMm / 304.8)}'×${fmt2(it.maxEquipmentDepthMm / 304.8)}'"
            } else {
                "Eq: ${it.totalEquipmentLengthMm.roundToInt()}×${it.maxEquipmentDepthMm.roundToInt()}mm"
            }
        } ?: ""
        val planSummary = textMeasurer.measure(
            text = "Hood: $hoodDimsStr\n$eqDimsStr (+${(input.overhangM * 1000).roundToInt()}mm OH)",
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 8.4.sp,
                color = crispLabel
            )
        )
        drawText(planSummary, topLeft = Offset(planLeft, boxBottom + 5.dp.toPx()))

        // Full-Width Footer Bar
        val posText = input.hoodPositionNumber.ifBlank { "POS-01" }
        val footerText =
            "$posText • ${input.hoodType.shortLabel} • ${installationGeometry.rcpIntersectionType.shortLabel} • Install ${formatElevation(installationGeometry.installationHeightAfflM, isImperial)} AFFL"
        val footerMeasure = textMeasurer.measure(
            text = footerText,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 8.8.sp,
                color = crispLabel.copy(alpha = 0.92f)
            )
        )
        drawText(
            textLayoutResult = footerMeasure,
            topLeft = Offset((w - footerMeasure.size.width) / 2f, floorY + 7.dp.toPx())
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDimLine(
    startY: Float,
    endY: Float,
    x: Float,
    color: Color
) {
    drawLine(color = color.copy(alpha = 0.85f), start = Offset(x, startY), end = Offset(x, endY), strokeWidth = 1.2.dp.toPx())
    drawLine(color = color, start = Offset(x - 3.5.dp.toPx(), startY), end = Offset(x + 3.5.dp.toPx(), startY), strokeWidth = 1.2.dp.toPx())
    drawLine(color = color, start = Offset(x - 3.5.dp.toPx(), endY), end = Offset(x + 3.5.dp.toPx(), endY), strokeWidth = 1.2.dp.toPx())
}

private fun formatElevation(meters: Double, isImperial: Boolean): String = if (isImperial) {
    val feet = (meters * 3.28084)
    "${String.format(Locale.US, "%.2f", feet)}ft"
} else {
    "${String.format(Locale.US, "%.2f", meters)}m"
}

private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
