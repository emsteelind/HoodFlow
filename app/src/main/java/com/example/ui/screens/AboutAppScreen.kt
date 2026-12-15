package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.auth.AuthSession
import com.example.domain.AppExperienceMode
import com.example.domain.CREATOR_BETA_LABEL
import com.example.domain.CREATOR_SAFETY_DISCLAIMER
import com.example.domain.CalculationStandard
import com.example.domain.GENERAL_REPORT_NOTES
import com.example.domain.HoodTreatmentOption
import com.example.domain.WorkspaceViewMode
import com.example.ui.components.EngineeringSectionCard
import com.example.ui.theme.AppThemeSkin
import com.example.ui.theme.LocalEngineeringColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutAppScreen(
    activeThemeSkin: AppThemeSkin = AppThemeSkin.ROYAL_NAVY_GOLD,
    onSelectThemeSkin: (AppThemeSkin) -> Unit = {},
    experienceMode: AppExperienceMode = AppExperienceMode.CONSULTANT,
    onSelectExperienceMode: (AppExperienceMode) -> Unit = {},
    workspaceViewMode: WorkspaceViewMode = WorkspaceViewMode.SCROLL_DOWN,
    onSelectWorkspaceViewMode: (WorkspaceViewMode) -> Unit = {},
    authSession: AuthSession = AuthSession(),
    onOpenAuthDialog: () -> Unit = {},
    onSwitchUser: () -> Unit = {},
    onLogoutToWelcome: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val engColors = LocalEngineeringColors.current
    val royalHeroBrush = Brush.linearGradient(
        colors = listOf(engColors.royalStart, engColors.royalEnd)
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .testTag("about_app_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, engColors.royalGold.copy(alpha = 0.65f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(royalHeroBrush)
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0xFFF8F5EE))
                                .border(2.dp, engColors.royalGold, RoundedCornerShape(22.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.hoodflow_logo),
                                contentDescription = "HoodFlow Ventilation Calculator Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(18.dp))
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = "HoodFlow Ventilation Calculator (Beta)",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(8.dp))

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = engColors.royalGold,
                            modifier = Modifier.testTag("creator_beta_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Verified,
                                    contentDescription = null,
                                    tint = Color(0xFF0F1D3A),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = CREATOR_BETA_LABEL,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.3.sp
                                    ),
                                    color = Color(0xFF0F1D3A)
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = "Commercial Kitchen Exhaust, Ventilated Ceiling, Condensate Hood, Make-Up Air & Demand Control Ventilation Reference Suite",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            item {
                EngineeringSectionCard(
                    title = "Appearance — Color Themes & Skins",
                    icon = Icons.Outlined.Palette
                ) {
                    Text(
                        text = "Choose a visual theme and color palette for the entire workspace. Your selection is saved automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeSkin.entries.forEach { skin ->
                            val isSelected = skin == activeThemeSkin
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) engColors.royalGoldSoft else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.6.dp else 1.dp,
                                    color = if (isSelected) engColors.royalGold else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectThemeSkin(skin) }
                                    .testTag("theme_skin_${skin.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // 3-dot swatch preview
                                    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(skin.swatchPrimary)
                                                .border(1.2.dp, Color.White, CircleShape)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(skin.swatchAccent)
                                                .border(1.2.dp, Color.White, CircleShape)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(skin.swatchSurface)
                                                .border(1.2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = skin.displayName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (skin.isForcedDark) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = "DARK",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = skin.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = "Active Theme ${skin.displayName}",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                EngineeringSectionCard(
                    title = "Workspace Mode & Navigation Layout",
                    icon = Icons.Outlined.Tune
                ) {
                    Text(
                        text = "Owner-Assigned Workspace Edition (USER / KEC vs CONSULTANT)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    if (authSession.isSuperUser) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AppExperienceMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = experienceMode == mode,
                                    onClick = { onSelectExperienceMode(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("about_mode_${mode.name.lowercase()}")
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = engColors.royalGoldSoft,
                            border = BorderStroke(1.dp, engColors.royalGold)
                        ) {
                            Text(
                                text = "${experienceMode.label} — Assigned & Locked by App Owner",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("about_owner_locked_edition")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Calculator Page Layout (Scroll Down vs Sliding Pages)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WorkspaceViewMode.entries.forEach { viewMode ->
                            FilterChip(
                                selected = workspaceViewMode == viewMode,
                                onClick = { onSelectWorkspaceViewMode(viewMode) },
                                label = { Text(viewMode.label) },
                                modifier = Modifier.testTag("about_view_${viewMode.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            item {
                EngineeringSectionCard(
                    title = "Account & Session Control",
                    icon = Icons.Outlined.VerifiedUser
                ) {
                    Text(
                        text = "${authSession.mode.label} • ${authSession.displayName}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = authSession.statusNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onOpenAuthDialog,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("about_open_auth_button")
                    ) {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Manage Account & Approvals")
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSwitchUser,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("about_switch_user_button")
                        ) {
                            Icon(Icons.Outlined.SwitchAccount, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Switch User")
                        }
                        OutlinedButton(
                            onClick = onLogoutToWelcome,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("about_logout_button")
                        ) {
                            Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Logout")
                        }
                    }
                }
            }

            item {
                EngineeringSectionCard(
                    title = "About This Beta Application",
                    icon = Icons.Outlined.Info
                ) {
                    Text(
                        text = CREATOR_BETA_LABEL,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "HoodFlow is an engineering reference tool created to streamline commercial kitchen hood sizing, extraction flow rate comparisons across international standards, kitchen make-up air balancing (including hood-integrated laminar supply sizing), Demand Control Ventilation (DCV) evaluation, and multi-trade scope coordination.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Integrated Standards & Compliance Frameworks",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val badges = CalculationStandard.entries.map { "${it.shortName} (${it.editionLabel})" } +
                            listOf("ASHRAE Std 154", "IMC §506–509", "UL 710 / 1046 / 300", "NSF/ANSI 2")
                        badges.forEach { badge ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = engColors.royalGoldSoft,
                                border = BorderStroke(1.dp, engColors.royalGold.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                EngineeringSectionCard(
                    title = "Supported Hoods & Treatment Options",
                    icon = Icons.Outlined.Architecture
                ) {
                    Text(
                        text = "• All 13 Canopy & Ceiling Systems: Type I Wall, Single & Double Island, Back-Shelf, Eyebrow, Passover, Ventilated Ceiling, Type II Condensate, Type II Heat Removal, Water-Mist / Wash-Down, UV-C / Ozone / ESP / Carbon, Ventless (Recirculating with inbuilt UL 300), and Outdoor Patio hoods.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "• Cooking Hood & Ventilated Ceiling Filtration / Treatment Options:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    HoodTreatmentOption.entries.forEach { option ->
                        Text(
                            text = "• ${option.label}: ${option.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }

            item {
                EngineeringSectionCard(
                    title = "Creator Safety & General Disclaimer",
                    icon = Icons.Outlined.Gavel
                ) {
                    Text(
                        text = CREATOR_SAFETY_DISCLAIMER,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(8.dp))
                    GENERAL_REPORT_NOTES.forEach { note ->
                        Text(
                            text = "• $note",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
