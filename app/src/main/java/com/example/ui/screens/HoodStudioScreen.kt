package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AppExperienceMode
import com.example.domain.DimensionUnitSystem
import com.example.domain.WorkspaceViewMode
import com.example.ui.HoodCalculatorUiState
import com.example.ui.HoodCalculatorViewModel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEngineeringColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HoodStudioScreen(
    uiState: HoodCalculatorUiState,
    viewModel: HoodCalculatorViewModel,
    onExportPdfClick: () -> Unit,
    onSharePdfClick: () -> Unit,
    onOpenScopeTab: () -> Unit,
    onRequestGpsCountry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val engColors = LocalEngineeringColors.current
    val bundle = uiState.bundle
    val primary = bundle.primaryResult
    val activeCountry = bundle.activeCountryResult
    val isImp = uiState.input.unitSystem == DimensionUnitSystem.IMPERIAL
    val showComparison = uiState.showComparisonInStudio
    val focusComparison = showComparison && uiState.studioFocusComparison

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("hood_studio_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Unified Hood Studio Control Header (Calc + Optional Code Comparison)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 880.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, engColors.royalGold.copy(alpha = 0.5f)),
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Hood Studio",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Hood Studio",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${uiState.input.hoodPositionNumber.ifBlank { "POS-01" }} (${uiState.input.hoodTag.ifBlank { "KH-01" }}) • ${uiState.input.selectedCountry.shortCode} • ${primary.standard.shortName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (uiState.experienceMode == AppExperienceMode.CONSULTANT) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { viewModel.setShowComparisonInStudio(!showComparison) }
                                .padding(start = 8.dp)
                        ) {
                            Text(
                                text = "Compare",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (showComparison) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Switch(
                                checked = showComparison,
                                onCheckedChange = { viewModel.setShowComparisonInStudio(it) },
                                modifier = Modifier
                                    .testTag("studio_show_comparison_switch")
                                    .semantics { contentDescription = "Show or hide code comparison in Hood Studio" }
                            )
                        }
                    }
                }

                // Quick Scroll Down vs Sliding Pages Layout Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WorkspaceViewMode.entries.forEach { vmMode ->
                        val active = uiState.workspaceViewMode == vmMode
                        FilterChip(
                            selected = active,
                            onClick = { viewModel.setWorkspaceViewMode(vmMode) },
                            label = {
                                Text(
                                    text = vmMode.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            },
                            modifier = Modifier.testTag("studio_layout_${vmMode.name.lowercase()}")
                        )
                    }
                }

                AnimatedVisibility(visible = showComparison) {
                    Column(modifier = Modifier.padding(top = 6.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = !focusComparison,
                                onClick = { viewModel.setStudioFocusComparison(false) },
                                label = { Text("Calculator") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Calculate,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = engColors.royalGoldSoft,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("studio_mode_calc")
                            )
                            FilterChip(
                                selected = focusComparison,
                                onClick = { viewModel.setStudioFocusComparison(true) },
                                label = { Text("5 Codes & ${bundle.allCountryResults.size} Countries") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.CompareArrows,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = engColors.royalGoldSoft,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("studio_mode_compare")
                            )
                        }

                        if (!focusComparison) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    val cFlow = if (isImp) {
                                        "${String.format(Locale.US, "%.0f", activeCountry.flowCfm)} CFM"
                                    } else {
                                        "${String.format(Locale.US, "%.0f", activeCountry.flowM3PerHour)} m³/h"
                                    }
                                    Text(
                                        text = "${activeCountry.jurisdiction.shortCode}: $cFlow",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }

                                bundle.allStandardResults.forEach { res ->
                                    val active = res.standard == primary.standard
                                    val flowText = if (isImp) {
                                        "${String.format(Locale.US, "%.0f", res.flowCfm)} CFM"
                                    } else {
                                        "${String.format(Locale.US, "%.0f", res.flowM3PerHour)} m³/h"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (active) engColors.royalGoldSoft else MaterialTheme.colorScheme.surfaceVariant,
                                        border = if (active) BorderStroke(1.dp, engColors.royalGold) else null,
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .clickable { viewModel.selectStandard(res.standard) }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "${res.standard.shortName}: $flowText",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                    fontSize = 10.5.sp
                                                ),
                                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                TextButton(
                                    onClick = { viewModel.setStudioFocusComparison(true) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = "Full Matrix →",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Body: Calculator or Full Multi-Code Comparison View
        Box(modifier = Modifier.weight(1f)) {
            if (focusComparison) {
                StandardsComparisonScreen(
                    uiState = uiState,
                    onSelectStandard = { std ->
                        viewModel.selectStandard(std)
                        viewModel.setStudioFocusComparison(false)
                    },
                    onSelectCountry = { country ->
                        viewModel.selectCountry(country)
                        viewModel.setStudioFocusComparison(false)
                    },
                    onToggleUnitSystem = { viewModel.toggleUnitSystem() }
                )
            } else {
                CalculatorScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onExportPdfClick = onExportPdfClick,
                    onSharePdfClick = onSharePdfClick,
                    onOpenScopeTab = onOpenScopeTab,
                    onRequestGpsCountry = onRequestGpsCountry
                )
            }
        }
    }
}
