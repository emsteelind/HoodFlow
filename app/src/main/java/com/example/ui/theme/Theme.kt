package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeSkin(
    val displayName: String,
    val subtitle: String,
    val swatchPrimary: Color,
    val swatchAccent: Color,
    val swatchSurface: Color,
    val isForcedDark: Boolean = false
) {
    ROYAL_NAVY_GOLD(
        displayName = "Royal Navy & Gold",
        subtitle = "Imperial Sapphire & Champagne Gold",
        swatchPrimary = Color(0xFF101D3B),
        swatchAccent = Color(0xFFD4A84E),
        swatchSurface = Color(0xFFF6F5F0)
    ),
    EMERALD_BRASS(
        displayName = "Emerald Jade & Brass",
        subtitle = "Botanical Emerald & Burnished Brass",
        swatchPrimary = Color(0xFF0A3B2E),
        swatchAccent = Color(0xFFC99D44),
        swatchSurface = Color(0xFFF3F7F4)
    ),
    OBSIDIAN_COPPER(
        displayName = "Obsidian & Copper",
        subtitle = "Luxury Dark Studio & Rose-Copper",
        swatchPrimary = Color(0xFF0B0F17),
        swatchAccent = Color(0xFFE08B55),
        swatchSurface = Color(0xFF131A26),
        isForcedDark = true
    ),
    BURGUNDY_PLATINUM(
        displayName = "Imperial Burgundy",
        subtitle = "Crimson Wine & Silver Platinum",
        swatchPrimary = Color(0xFF4A0E22),
        swatchAccent = Color(0xFFD4A373),
        swatchSurface = Color(0xFFFAF6F5)
    ),
    ARCTIC_COBALT(
        displayName = "Arctic Slate & Cobalt",
        subtitle = "Architectural Graphite & Electric Blue",
        swatchPrimary = Color(0xFF1B2638),
        swatchAccent = Color(0xFF2563EB),
        swatchSurface = Color(0xFFF5F8FC)
    ),
    SANDSTONE_BRONZE(
        displayName = "Desert Bronze & Ivory",
        subtitle = "Warm Espresso & Terracotta Amber",
        swatchPrimary = Color(0xFF3A241B),
        swatchAccent = Color(0xFFD97706),
        swatchSurface = Color(0xFFFAF6EE)
    ),
    WHITE_BLACK_GOLD(
        displayName = "White, Black & 24K Gold",
        subtitle = "Crisp Gallery White, Obsidian Ink & 24K Gold",
        swatchPrimary = Color(0xFF0A0A0A),
        swatchAccent = Color(0xFFD4AF37),
        swatchSurface = Color(0xFFFFFFFF)
    ),
    ROYAL_PEARL_WHITE_GOLD(
        displayName = "Royal Pearl White & Gold",
        subtitle = "Pure White Atelier, Imperial Sapphire & 24K Gold",
        swatchPrimary = Color(0xFF142E6E),
        swatchAccent = Color(0xFFC59B27),
        swatchSurface = Color(0xFFFFFFFF)
    )
}

@Immutable
data class EngineeringStatusColors(
    val pass: Color,
    val passContainer: Color,
    val warn: Color,
    val warnContainer: Color,
    val alert: Color,
    val alertContainer: Color,
    val royalStart: Color,
    val royalEnd: Color,
    val royalGold: Color,
    val royalGoldSoft: Color
)

val LocalEngineeringColors = staticCompositionLocalOf {
    EngineeringStatusColors(
        pass = PassEmerald,
        passContainer = PassEmeraldContainer,
        warn = WarnAmber,
        warnContainer = WarnAmberContainer,
        alert = AlertRed,
        alertContainer = AlertRedContainer,
        royalStart = RoyalGradientStart,
        royalEnd = RoyalGradientEnd,
        royalGold = ChampagneGoldAccent,
        royalGoldSoft = ChampagneGoldLightSoft
    )
}

private val LightColorScheme = lightColorScheme(
    primary = SteelNavy,
    onPrimary = OnSteelNavy,
    primaryContainer = SteelNavyContainer,
    onPrimaryContainer = OnSteelNavyContainer,
    secondary = AirflowCyan,
    onSecondary = OnAirflowCyan,
    secondaryContainer = AirflowCyanContainer,
    onSecondaryContainer = OnAirflowCyanContainer,
    tertiary = ThermalAmber,
    onTertiary = OnThermalAmber,
    tertiaryContainer = ThermalAmberContainer,
    onTertiaryContainer = OnThermalAmberContainer,
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = SurfaceCard,
    onSurface = InkPrimary,
    surfaceVariant = SurfacePanel,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainerHigh = SurfaceContainerHigh,
    outline = GridOutline,
    outlineVariant = GridOutlineVariant,
    error = AlertRed,
    onError = Color.White,
    errorContainer = AlertRedContainer,
    onErrorContainer = AlertRed
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLow = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkAlertRed,
    onError = Color.Black,
    errorContainer = DarkAlertRedContainer,
    onErrorContainer = DarkAlertRed
)

val HoodFlowShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HoodFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeSkin: AppThemeSkin = AppThemeSkin.ROYAL_NAVY_GOLD,
    content: @Composable () -> Unit
) {
    val useDark = darkTheme || themeSkin.isForcedDark
    val colorScheme = resolveColorScheme(themeSkin, useDark)
    val statusColors = resolveEngineeringColors(themeSkin, useDark)

    CompositionLocalProvider(LocalEngineeringColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = HoodFlowShapes,
            content = content
        )
    }
}

private fun resolveColorScheme(skin: AppThemeSkin, useDark: Boolean): ColorScheme = when (skin) {
    AppThemeSkin.ROYAL_NAVY_GOLD -> if (useDark) DarkColorScheme else LightColorScheme

    AppThemeSkin.EMERALD_BRASS -> if (useDark) {
        DarkColorScheme.copy(
            primary = Color(0xFF7BE2BC),
            onPrimary = Color(0xFF04261B),
            primaryContainer = Color(0xFF0E4735),
            onPrimaryContainer = Color(0xFFCFFAEA),
            secondary = Color(0xFF56C596),
            tertiary = Color(0xFFE6BE67),
            background = Color(0xFF07120E),
            surface = Color(0xFF0D1C17),
            surfaceVariant = Color(0xFF142A23),
            outline = Color(0xFF285042),
            outlineVariant = Color(0xFF1D3B31)
        )
    } else {
        LightColorScheme.copy(
            primary = Color(0xFF0A3B2E),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD6F0E6),
            onPrimaryContainer = Color(0xFF05241C),
            secondary = Color(0xFF0E7454),
            secondaryContainer = Color(0xFFD9F7EB),
            onSecondaryContainer = Color(0xFF063A29),
            tertiary = Color(0xFFB5842A),
            background = Color(0xFFF3F7F4),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFE7EFEA),
            outlineVariant = Color(0xFFD2E0D8)
        )
    }

    AppThemeSkin.OBSIDIAN_COPPER -> DarkColorScheme.copy(
        primary = Color(0xFFF0B48C),
        onPrimary = Color(0xFF2B1406),
        primaryContainer = Color(0xFF3E2212),
        onPrimaryContainer = Color(0xFFFFE5D4),
        secondary = Color(0xFF8FB8DE),
        secondaryContainer = Color(0xFF1B2B3F),
        tertiary = Color(0xFFE08B55),
        background = Color(0xFF0A0D12),
        surface = Color(0xFF121720),
        surfaceVariant = Color(0xFF1A2230),
        surfaceContainerHigh = Color(0xFF242E40),
        outline = Color(0xFF364257),
        outlineVariant = Color(0xFF252E3F)
    )

    AppThemeSkin.BURGUNDY_PLATINUM -> if (useDark) {
        DarkColorScheme.copy(
            primary = Color(0xFFF4B6C2),
            onPrimary = Color(0xFF3A0918),
            primaryContainer = Color(0xFF59142B),
            onPrimaryContainer = Color(0xFFFFDCE3),
            secondary = Color(0xFFD4A373),
            tertiary = Color(0xFFE5C185),
            background = Color(0xFF14090D),
            surface = Color(0xFF1F0F15),
            surfaceVariant = Color(0xFF2E1720),
            outline = Color(0xFF573140),
            outlineVariant = Color(0xFF3E202B)
        )
    } else {
        LightColorScheme.copy(
            primary = Color(0xFF4A0E22),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFF7DDE4),
            onPrimaryContainer = Color(0xFF300614),
            secondary = Color(0xFF8C1D40),
            secondaryContainer = Color(0xFFFBE6ED),
            onSecondaryContainer = Color(0xFF4A0E22),
            tertiary = Color(0xFFA97142),
            background = Color(0xFFFAF6F5),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFF1E8E8),
            outlineVariant = Color(0xFFE2D3D4)
        )
    }

    AppThemeSkin.ARCTIC_COBALT -> if (useDark) {
        DarkColorScheme.copy(
            primary = Color(0xFF93C5FD),
            onPrimary = Color(0xFF0A1D3D),
            primaryContainer = Color(0xFF172F5E),
            secondary = Color(0xFF38BDF8),
            tertiary = Color(0xFF60A5FA),
            background = Color(0xFF0B111A),
            surface = Color(0xFF121B28),
            surfaceVariant = Color(0xFF1A2638)
        )
    } else {
        LightColorScheme.copy(
            primary = Color(0xFF1B2638),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDEE7F7),
            onPrimaryContainer = Color(0xFF0E1624),
            secondary = Color(0xFF2563EB),
            secondaryContainer = Color(0xFFDBEAFE),
            onSecondaryContainer = Color(0xFF102A6B),
            tertiary = Color(0xFF0284C7),
            background = Color(0xFFF5F8FC),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFEAF0F8),
            outlineVariant = Color(0xFFD5DFEC)
        )
    }

    AppThemeSkin.SANDSTONE_BRONZE -> if (useDark) {
        DarkColorScheme.copy(
            primary = Color(0xFFF5C892),
            onPrimary = Color(0xFF331B06),
            primaryContainer = Color(0xFF4D2B10),
            secondary = Color(0xFFE89A3C),
            tertiary = Color(0xFFFBBF24),
            background = Color(0xFF140E0A),
            surface = Color(0xFF1E1610),
            surfaceVariant = Color(0xFF2B2017),
            outline = Color(0xFF523D2B),
            outlineVariant = Color(0xFF3A2B1E)
        )
    } else {
        LightColorScheme.copy(
            primary = Color(0xFF3A241B),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFF4E4D7),
            onPrimaryContainer = Color(0xFF24140D),
            secondary = Color(0xFFB45309),
            secondaryContainer = Color(0xFFFEF3C7),
            onSecondaryContainer = Color(0xFF451A03),
            tertiary = Color(0xFFD97706),
            background = Color(0xFFFAF6EE),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFF0E8DA),
            outlineVariant = Color(0xFFE0D5C1)
        )
    }

    AppThemeSkin.WHITE_BLACK_GOLD -> if (useDark) {
        DarkColorScheme.copy(
            primary = Color(0xFFD4AF37),
            onPrimary = Color(0xFF0A0A0A),
            primaryContainer = Color(0xFF2B230B),
            onPrimaryContainer = Color(0xFFFAEDB7),
            secondary = Color(0xFFE5C158),
            onSecondary = Color(0xFF141108),
            secondaryContainer = Color(0xFF231D0E),
            onSecondaryContainer = Color(0xFFF6E39C),
            tertiary = Color(0xFFF3D56B),
            background = Color(0xFF0A0A0C),
            surface = Color(0xFF121216),
            surfaceVariant = Color(0xFF1C1C22),
            surfaceContainerHigh = Color(0xFF25252D),
            outline = Color(0xFF4B4229),
            outlineVariant = Color(0xFF2C2A22)
        )
    } else {
        LightColorScheme.copy(
            primary = Color(0xFF0A0A0A),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFAF3DC),
            onPrimaryContainer = Color(0xFF1A1404),
            secondary = Color(0xFF1F1F24),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF4F4F5),
            onSecondaryContainer = Color(0xFF18181B),
            tertiary = Color(0xFFB8860B),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFEF7E0),
            onTertiaryContainer = Color(0xFF422C00),
            background = Color(0xFFFFFFFF),
            onBackground = Color(0xFF0A0A0A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0A0A0A),
            surfaceVariant = Color(0xFFF4F4F5),
            onSurfaceVariant = Color(0xFF3F3F46),
            surfaceContainerLow = Color(0xFFFAFAFA),
            surfaceContainerHigh = Color(0xFFF0F0F2),
            outline = Color(0xFFD4D4D8),
            outlineVariant = Color(0xFFE4E4E7)
        )
    }

    AppThemeSkin.ROYAL_PEARL_WHITE_GOLD -> if (useDark) {
        DarkColorScheme.copy(
            primary = Color(0xFF9DB8FF),
            onPrimary = Color(0xFF0B183D),
            primaryContainer = Color(0xFF1B326B),
            onPrimaryContainer = Color(0xFFE4ECFF),
            secondary = Color(0xFFD4AF37),
            tertiary = Color(0xFFEAD17A),
            background = Color(0xFF0A1020),
            surface = Color(0xFF10182E),
            surfaceVariant = Color(0xFF182442),
            outline = Color(0xFF3A4C75),
            outlineVariant = Color(0xFF263354)
        )
    } else {
        LightColorScheme.copy(
            primary = Color(0xFF142E6E),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFE6EEFF),
            onPrimaryContainer = Color(0xFF0B1A44),
            secondary = Color(0xFF1E4AD8),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFEEF3FF),
            onSecondaryContainer = Color(0xFF102A6B),
            tertiary = Color(0xFFB8860B),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFCF4D9),
            onTertiaryContainer = Color(0xFF3E2B00),
            background = Color(0xFFFFFFFF),
            onBackground = Color(0xFF0B1328),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0B1328),
            surfaceVariant = Color(0xFFF4F7FD),
            onSurfaceVariant = Color(0xFF334155),
            surfaceContainerLow = Color(0xFFFAFBFD),
            surfaceContainerHigh = Color(0xFFEDF2FA),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0)
        )
    }
}

private fun resolveEngineeringColors(skin: AppThemeSkin, useDark: Boolean): EngineeringStatusColors = when (skin) {
    AppThemeSkin.ROYAL_NAVY_GOLD -> EngineeringStatusColors(
        pass = if (useDark) DarkPassEmerald else PassEmerald,
        passContainer = if (useDark) DarkPassEmeraldContainer else PassEmeraldContainer,
        warn = if (useDark) DarkWarnAmber else WarnAmber,
        warnContainer = if (useDark) DarkWarnAmberContainer else WarnAmberContainer,
        alert = if (useDark) DarkAlertRed else AlertRed,
        alertContainer = if (useDark) DarkAlertRedContainer else AlertRedContainer,
        royalStart = RoyalGradientStart,
        royalEnd = RoyalGradientEnd,
        royalGold = if (useDark) DarkTertiary else ChampagneGoldAccent,
        royalGoldSoft = if (useDark) ChampagneGoldDarkSoft else ChampagneGoldLightSoft
    )

    AppThemeSkin.EMERALD_BRASS -> EngineeringStatusColors(
        pass = if (useDark) DarkPassEmerald else PassEmerald,
        passContainer = if (useDark) DarkPassEmeraldContainer else PassEmeraldContainer,
        warn = if (useDark) DarkWarnAmber else WarnAmber,
        warnContainer = if (useDark) DarkWarnAmberContainer else WarnAmberContainer,
        alert = if (useDark) DarkAlertRed else AlertRed,
        alertContainer = if (useDark) DarkAlertRedContainer else AlertRedContainer,
        royalStart = Color(0xFF062920),
        royalEnd = Color(0xFF105240),
        royalGold = Color(0xFFD6AE56),
        royalGoldSoft = if (useDark) Color(0xFF1E3228) else Color(0xFFEBF5EE)
    )

    AppThemeSkin.OBSIDIAN_COPPER -> EngineeringStatusColors(
        pass = DarkPassEmerald,
        passContainer = DarkPassEmeraldContainer,
        warn = DarkWarnAmber,
        warnContainer = DarkWarnAmberContainer,
        alert = DarkAlertRed,
        alertContainer = DarkAlertRedContainer,
        royalStart = Color(0xFF090D14),
        royalEnd = Color(0xFF1C2638),
        royalGold = Color(0xFFE08B55),
        royalGoldSoft = Color(0xFF2B1F18)
    )

    AppThemeSkin.BURGUNDY_PLATINUM -> EngineeringStatusColors(
        pass = if (useDark) DarkPassEmerald else PassEmerald,
        passContainer = if (useDark) DarkPassEmeraldContainer else PassEmeraldContainer,
        warn = if (useDark) DarkWarnAmber else WarnAmber,
        warnContainer = if (useDark) DarkWarnAmberContainer else WarnAmberContainer,
        alert = if (useDark) DarkAlertRed else AlertRed,
        alertContainer = if (useDark) DarkAlertRedContainer else AlertRedContainer,
        royalStart = Color(0xFF330816),
        royalEnd = Color(0xFF63152E),
        royalGold = Color(0xFFE0B483),
        royalGoldSoft = if (useDark) Color(0xFF3B1A26) else Color(0xFFFAEDF0)
    )

    AppThemeSkin.ARCTIC_COBALT -> EngineeringStatusColors(
        pass = if (useDark) DarkPassEmerald else PassEmerald,
        passContainer = if (useDark) DarkPassEmeraldContainer else PassEmeraldContainer,
        warn = if (useDark) DarkWarnAmber else WarnAmber,
        warnContainer = if (useDark) DarkWarnAmberContainer else WarnAmberContainer,
        alert = if (useDark) DarkAlertRed else AlertRed,
        alertContainer = if (useDark) DarkAlertRedContainer else AlertRedContainer,
        royalStart = Color(0xFF111B2B),
        royalEnd = Color(0xFF1F3864),
        royalGold = Color(0xFF60A5FA),
        royalGoldSoft = if (useDark) Color(0xFF192842) else Color(0xFFEBF2FE)
    )

    AppThemeSkin.SANDSTONE_BRONZE -> EngineeringStatusColors(
        pass = if (useDark) DarkPassEmerald else PassEmerald,
        passContainer = if (useDark) DarkPassEmeraldContainer else PassEmeraldContainer,
        warn = if (useDark) DarkWarnAmber else WarnAmber,
        warnContainer = if (useDark) DarkWarnAmberContainer else WarnAmberContainer,
        alert = if (useDark) DarkAlertRed else AlertRed,
        alertContainer = if (useDark) DarkAlertRedContainer else AlertRedContainer,
        royalStart = Color(0xFF281812),
        royalEnd = Color(0xFF563425),
        royalGold = Color(0xFFF2AA4C),
        royalGoldSoft = if (useDark) Color(0xFF332316) else Color(0xFFFCF2E2)
    )

    AppThemeSkin.WHITE_BLACK_GOLD -> EngineeringStatusColors(
        pass = if (useDark) DarkPassEmerald else PassEmerald,
        passContainer = if (useDark) DarkPassEmeraldContainer else PassEmeraldContainer,
        warn = if (useDark) DarkWarnAmber else WarnAmber,
        warnContainer = if (useDark) DarkWarnAmberContainer else WarnAmberContainer,
        alert = if (useDark) DarkAlertRed else AlertRed,
        alertContainer = if (useDark) DarkAlertRedContainer else AlertRedContainer,
        royalStart = Color(0xFF0A0A0A),
        royalEnd = Color(0xFF1F1F24),
        royalGold = Color(0xFFD4AF37),
        royalGoldSoft = if (useDark) Color(0xFF29210B) else Color(0xFFFAF3DC)
    )

    AppThemeSkin.ROYAL_PEARL_WHITE_GOLD -> EngineeringStatusColors(
        pass = if (useDark) DarkPassEmerald else PassEmerald,
        passContainer = if (useDark) DarkPassEmeraldContainer else PassEmeraldContainer,
        warn = if (useDark) DarkWarnAmber else WarnAmber,
        warnContainer = if (useDark) DarkWarnAmberContainer else WarnAmberContainer,
        alert = if (useDark) DarkAlertRed else AlertRed,
        alertContainer = if (useDark) DarkAlertRedContainer else AlertRedContainer,
        royalStart = Color(0xFF102458),
        royalEnd = Color(0xFF1D3E8A),
        royalGold = Color(0xFFC89D28),
        royalGoldSoft = if (useDark) Color(0xFF222E4D) else Color(0xFFFCF5DF)
    )
}
