package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.UserInterventionNote
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEngineeringColors

@Composable
fun UserInterventionsBannerCard(
    interventions: List<UserInterventionNote>,
    modifier: Modifier = Modifier
) {
    val engColors = LocalEngineeringColors.current
    val hasChanges = interventions.isNotEmpty()
    val accent = if (hasChanges) engColors.warn else engColors.pass

    EngineeringSectionCard(
        title = "Highlighted User Interventions & General Notes",
        icon = Icons.Outlined.EditNote,
        modifier = modifier.testTag("user_interventions_card"),
        trailing = {
            Surface(
                shape = RoundedCornerShape(50),
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accent)
            ) {
                Text(
                    text = if (hasChanges) "${interventions.size} Modified" else "Code Defaults",
                    style = MonoMetricStyleSafeLabel().copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    ) {
        if (!hasChanges) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "All parameters at code defaults",
                    tint = engColors.pass,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "All engineering parameters currently follow automatic code defaults (DW/172, ASHRAE 154, NFPA 96). Any user modification to duct velocity, duct size, hood geometry, equipment, or MUA ratio is highlighted here and stamped into printed/exported PDF & Excel General Notes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = engColors.warnContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, engColors.warn),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "IMPORTANT GENERAL NOTE — USER INTERVENTIONS ACTIVE: The parameters below were manually adjusted by the user. All downstream hood sizing, duct sizes, velocities, thermal plume CFD, supply balance, and PCU static pressures were automatically recalculated. These interventions are highlighted in PDF & Excel General Notes.",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                interventions.forEach { note ->
                    val itemColor = if (note.isCodeClamped) engColors.alert else engColors.warn
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = itemColor.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, itemColor.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = note.parameterLabel,
                                tint = itemColor,
                                modifier = Modifier.padding(top = 2.dp).size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "[USER OVERRIDE] ${note.section} — ${note.parameterLabel}: ${note.previousValue} → ${note.newValue}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = note.engineeringImpact,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonoMetricStyleSafeLabel() = MaterialTheme.typography.labelSmall.copy(
    fontFamily = JetBrainsMonoFontFamily
)
