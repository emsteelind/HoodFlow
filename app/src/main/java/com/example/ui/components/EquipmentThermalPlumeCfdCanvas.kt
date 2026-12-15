package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CookingDuty
import com.example.domain.ThermalPlumeCfdResult
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEngineeringColors
import java.util.Locale
import kotlin.math.sin

@Composable
fun EquipmentThermalPlumeCfdCard(
    cfd: ThermalPlumeCfdResult,
    hoodLengthM: Double,
    hoodOverhangM: Double,
    clearanceHeightM: Double,
    modifier: Modifier = Modifier
) {
    val engColors = LocalEngineeringColors.current
    val riskColor = if (cfd.isSpillageSafe) engColors.pass else engColors.alert

    EngineeringSectionCard(
        title = "Equipment-Under-Hood Thermal Plume Mini-CFD",
        icon = Icons.Outlined.Whatshot,
        modifier = modifier.testTag("thermal_plume_cfd_card"),
        trailing = {
            Surface(
                shape = RoundedCornerShape(50),
                color = riskColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, riskColor)
            ) {
                Text(
                    text = cfd.spillageRiskLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = riskColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricReadoutTile(
                label = "Max / Min Plume Vel.",
                value = "${fmt2(cfd.maxPlumeVelocityMs)} / ${fmt2(cfd.minPlumeVelocityMs)}",
                unit = "m/s",
                subLabel = "Face ${fmt2(cfd.hoodFaceVelocityMs)} m/s • Eff. ${cfd.captureEfficiencyPct}%",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .weight(1f)
                    .testTag("cfd_velocity_tile")
            )
            MetricReadoutTile(
                label = "Max / Min Plume Temp.",
                value = "${fmt0(cfd.maxPlumeTempC)} / ${fmt0(cfd.minPlumeTempC)}",
                unit = "°C",
                subLabel = "Q_c ${fmt1(cfd.totalConvectiveLoadKw)} kW • ${cfd.openSidesCount}S Open (${fmt2(cfd.openSidesFactor)}×)",
                accentColor = riskColor,
                modifier = Modifier
                    .weight(1f)
                    .testTag("cfd_temp_tile")
            )
        }

        Spacer(Modifier.height(10.dp))

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = Color(0xFF0A1426),
            border = BorderStroke(1.dp, engColors.royalGold.copy(alpha = 0.6f))
        ) {
            ThermalPlumeCfdCanvas(
                cfd = cfd,
                hoodLengthM = hoodLengthM,
                hoodOverhangM = hoodOverhangM,
                clearanceHeightM = clearanceHeightM,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .padding(6.dp)
            )
        }

        if (cfd.zones.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                cfd.zones.forEachIndexed { idx, zone ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Z${idx + 1}: ${zone.applianceName} (${zone.fuelLabel})",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${fmt1(zone.convectiveKw)} kW_c • ${fmt2(zone.centerlineVelocityMs)} m/s • ${fmt0(zone.peakPlumeTempC)} °C",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (cfd.cfdSummaryNotes.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            cfd.cfdSummaryNotes.forEach { note ->
                Text(
                    text = "• $note",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun ThermalPlumeCfdCanvas(
    cfd: ThermalPlumeCfdResult,
    hoodLengthM: Double,
    hoodOverhangM: Double,
    clearanceHeightM: Double,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val infiniteTransition = rememberInfiniteTransition(label = "cfd_plume_anim")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cfd_plume_phase"
    )

    val engColors = LocalEngineeringColors.current
    val goldAccent = engColors.royalGold
    val cyanAir = Color(0xFF4FD1E8)
    val warmAmber = Color(0xFFF59E0B)
    val hotCrimson = Color(0xFFEF4444)

    Canvas(modifier = modifier.testTag("thermal_plume_cfd_canvas")) {
        val w = size.width
        val h = size.height
        val leftPad = 14.dp.toPx()
        val rightPad = 14.dp.toPx()
        val hoodW = (w - leftPad - rightPad).coerceAtLeast(120.dp.toPx())
        val hoodTopY = 26.dp.toPx()
        val hoodBottomY = 66.dp.toPx()
        val equipTopY = h - 54.dp.toPx()
        val floorY = h - 18.dp.toPx()

        // Title
        val header = textMeasurer.measure(
            text = "MINI-CFD PLUME • L=${fmt2(hoodLengthM)}m H=${fmt2(clearanceHeightM)}m • ${cfd.openSidesCount}S OPEN (${fmt2(cfd.openSidesFactor)}×)",
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.2.sp,
                color = goldAccent
            )
        )
        drawText(header, topLeft = Offset(leftPad, 4.dp.toPx()))

        // Hood Canopy Cross Section
        val canopyPath = Path().apply {
            moveTo(leftPad + 10.dp.toPx(), hoodTopY)
            lineTo(leftPad + hoodW - 10.dp.toPx(), hoodTopY)
            lineTo(leftPad + hoodW, hoodBottomY)
            lineTo(leftPad, hoodBottomY)
            close()
        }
        drawPath(canopyPath, color = Color(0xFF1A2D4F))
        drawPath(canopyPath, color = Color.White.copy(alpha = 0.85f), style = Stroke(1.6.dp.toPx()))

        // Overhang zone shading inside hood
        val overhangFraction = ((hoodOverhangM / hoodLengthM.coerceAtLeast(0.8)).toFloat()).coerceIn(0.06f, 0.22f)
        val equipBandLeft = leftPad + hoodW * overhangFraction
        val equipBandWidth = (hoodW * (1f - 2f * overhangFraction)).coerceAtLeast(48.dp.toPx())

        // Draw dashed overhang capture guides
        drawLine(
            color = cyanAir.copy(alpha = 0.45f),
            start = Offset(equipBandLeft, hoodBottomY),
            end = Offset(equipBandLeft, equipTopY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
        )
        drawLine(
            color = cyanAir.copy(alpha = 0.45f),
            start = Offset(equipBandLeft + equipBandWidth, hoodBottomY),
            end = Offset(equipBandLeft + equipBandWidth, equipTopY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
        )

        // Floor baseline
        drawLine(
            color = Color.White.copy(alpha = 0.45f),
            start = Offset(leftPad, floorY),
            end = Offset(leftPad + hoodW, floorY),
            strokeWidth = 1.4.dp.toPx()
        )

        val zones = cfd.zones
        if (zones.isNotEmpty()) {
            val minV = cfd.minPlumeVelocityMs
            val maxV = cfd.maxPlumeVelocityMs.coerceAtLeast(minV + 0.01)

            zones.forEachIndexed { idx, zone ->
                val zx = equipBandLeft + equipBandWidth * zone.startXFraction
                val zw = (equipBandWidth * zone.widthFraction).coerceAtLeast(18.dp.toPx())
                val zCenterX = zx + zw / 2f

                val heatColor = when {
                    zone.peakPlumeTempC >= 120.0 || zone.duty == CookingDuty.EXTRA_HEAVY -> hotCrimson
                    zone.peakPlumeTempC >= 70.0 || zone.duty == CookingDuty.HEAVY -> warmAmber
                    zone.duty == CookingDuty.MEDIUM -> goldAccent
                    else -> cyanAir
                }

                // Plume Expansion Cone (bottom narrow -> top wider captured under hood)
                val coneTopHalf = (zw * 0.62f).coerceAtMost(zw * 0.5f + 16.dp.toPx())
                val conePath = Path().apply {
                    moveTo(zx + zw * 0.14f, equipTopY)
                    lineTo(zx + zw * 0.86f, equipTopY)
                    lineTo((zCenterX + coneTopHalf).coerceAtMost(leftPad + hoodW - 4.dp.toPx()), hoodBottomY + 2.dp.toPx())
                    lineTo((zCenterX - coneTopHalf).coerceAtLeast(leftPad + 4.dp.toPx()), hoodBottomY + 2.dp.toPx())
                    close()
                }
                drawPath(
                    path = conePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(heatColor.copy(alpha = 0.16f), heatColor.copy(alpha = 0.50f)),
                        startY = hoodBottomY,
                        endY = equipTopY
                    )
                )

                // Animated plume streamlines inside zone
                val rays = 2
                for (r in 0 until rays) {
                    val rx = zx + zw * (0.34f + r * 0.32f)
                    val wave = sin((phase * 2f * Math.PI + idx + r).toDouble()).toFloat() * 3.dp.toPx()
                    val rayPath = Path().apply {
                        moveTo(rx, equipTopY - 2.dp.toPx())
                        cubicTo(
                            rx + wave,
                            (equipTopY + hoodBottomY) * 0.58f,
                            rx - wave,
                            (equipTopY + hoodBottomY) * 0.38f,
                            rx + (zCenterX - rx) * 0.25f,
                            hoodBottomY + 4.dp.toPx()
                        )
                    }
                    drawPath(
                        path = rayPath,
                        color = heatColor,
                        style = Stroke(
                            width = 1.6.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(5.dp.toPx(), 4.dp.toPx()),
                                phase = -phase * 18.dp.toPx()
                            )
                        )
                    )
                }

                // Appliance Block
                drawRoundRect(
                    color = heatColor.copy(alpha = 0.28f),
                    topLeft = Offset(zx + 2.dp.toPx(), equipTopY),
                    size = Size((zw - 4.dp.toPx()).coerceAtLeast(12.dp.toPx()), floorY - equipTopY),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
                drawRoundRect(
                    color = heatColor,
                    topLeft = Offset(zx + 2.dp.toPx(), equipTopY),
                    size = Size((zw - 4.dp.toPx()).coerceAtLeast(12.dp.toPx()), floorY - equipTopY),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = Stroke(1.3.dp.toPx())
                )

                // Zone Metric Badge inside hood/plume throat with contrast backing pill
                val velText = "${fmt2(zone.centerlineVelocityMs)}m/s\n${fmt0(zone.peakPlumeTempC)}°C"
                val zoneMeasure = textMeasurer.measure(
                    text = velText,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.2.sp,
                        color = Color.White
                    )
                )
                val badgeLeft = (zCenterX - zoneMeasure.size.width / 2f).coerceIn(leftPad, w - rightPad - zoneMeasure.size.width)
                val badgeTop = hoodBottomY - zoneMeasure.size.height - 6.dp.toPx()
                drawRoundRect(
                    color = Color(0xFF0A1426).copy(alpha = 0.82f),
                    topLeft = Offset(badgeLeft - 3.dp.toPx(), badgeTop - 1.5.dp.toPx()),
                    size = Size(zoneMeasure.size.width + 6.dp.toPx(), zoneMeasure.size.height + 3.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
                drawText(
                    zoneMeasure,
                    topLeft = Offset(badgeLeft, badgeTop)
                )

                // Short Equipment Label below block
                val zLabel = textMeasurer.measure(
                    text = "Z${idx + 1} ${fmt0(zone.powerKw)}kW",
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 8.2.sp,
                        color = Color.White.copy(alpha = 0.94f)
                    )
                )
                drawText(
                    zLabel,
                    topLeft = Offset(
                        (zCenterX - zLabel.size.width / 2f).coerceIn(leftPad, w - rightPad - zLabel.size.width),
                        floorY + 2.dp.toPx()
                    )
                )
            }
        }
    }
}

private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
