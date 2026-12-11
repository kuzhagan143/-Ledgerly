package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.data.AppThemePalette
import com.example.data.ThemePreference

@Immutable
data class FinanceSemanticColors(
    val income: Color,
    val incomeBg: Color,
    val expense: Color,
    val expenseBg: Color,
    val transfer: Color,
    val transferBg: Color,
    val warning: Color,
    val warningBg: Color,
    val cardBorder: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroOnSurface: Color,
    val heroMuted: Color,
    val isDark: Boolean,
    val surfaceLow: Color,
    val surfaceContainer: Color,
    val onSurfaceMuted: Color,
    val mintAccent: Color
)

private val LightFinanceColors = FinanceSemanticColors(
    income = IncomeGreenLight,
    incomeBg = IncomeBgLight,
    expense = ExpenseCrimsonLight,
    expenseBg = ExpenseBgLight,
    transfer = TransferCobaltLight,
    transferBg = TransferBgLight,
    warning = WarningOchreLight,
    warningBg = WarningBgLight,
    cardBorder = CrispHairlineOutline,
    heroStart = HeroInkStart,
    heroEnd = HeroInkEnd,
    heroOnSurface = HeroOnSurfaceColor,
    heroMuted = HeroMutedColor,
    isDark = false,
    surfaceLow = StoneSurfaceVariant,
    surfaceContainer = StoneSurfaceContainer,
    onSurfaceMuted = MutedStoneText,
    mintAccent = MintAccentColor
)

private val DarkFinanceColors = FinanceSemanticColors(
    income = IncomeGreenDark,
    incomeBg = IncomeBgDark,
    expense = ExpenseCrimsonDark,
    expenseBg = ExpenseBgDark,
    transfer = TransferCobaltDark,
    transferBg = TransferBgDark,
    warning = WarningOchreDark,
    warningBg = WarningBgDark,
    cardBorder = CarbonOutline,
    heroStart = HeroInkStart,
    heroEnd = HeroInkEnd,
    heroOnSurface = HeroOnSurfaceColor,
    heroMuted = HeroMutedColor,
    isDark = true,
    surfaceLow = CarbonSurfaceVariant,
    surfaceContainer = CarbonSurfaceContainer,
    onSurfaceMuted = DarkMutedStoneText,
    mintAccent = MintAccentColor
)

private val WarmLinenLightFinanceColors = FinanceSemanticColors(
    income = LinenPrimaryLight,
    incomeBg = LinenPrimaryContainerLight,
    expense = LinenErrorLight,
    expenseBg = LinenErrorContainerLight,
    transfer = LinenSecondaryLight,
    transferBg = LinenSecondaryContainerLight,
    warning = LinenTertiaryLight,
    warningBg = LinenTertiaryContainerLight,
    cardBorder = LinenOutlineLight,
    heroStart = LinenHeroStart,
    heroEnd = LinenHeroEnd,
    heroOnSurface = LinenHeroOnSurface,
    heroMuted = LinenHeroMuted,
    isDark = false,
    surfaceLow = LinenSurfaceLowLight,
    surfaceContainer = LinenSurfaceContainerLight,
    onSurfaceMuted = LinenOnSurfaceMutedLight,
    mintAccent = LinenAmberAccent
)

private val WarmLinenDarkFinanceColors = FinanceSemanticColors(
    income = LinenPrimaryDark,
    incomeBg = LinenPrimaryContainerDark,
    expense = LinenErrorDark,
    expenseBg = LinenErrorContainerDark,
    transfer = LinenSecondaryDark,
    transferBg = LinenSecondaryContainerDark,
    warning = LinenTertiaryDark,
    warningBg = LinenTertiaryContainerDark,
    cardBorder = LinenOutlineDark,
    heroStart = LinenHeroStart,
    heroEnd = LinenHeroEnd,
    heroOnSurface = LinenHeroOnSurface,
    heroMuted = LinenHeroMuted,
    isDark = true,
    surfaceLow = LinenSurfaceLowDark,
    surfaceContainer = LinenSurfaceContainerDark,
    onSurfaceMuted = LinenOnSurfaceMutedDark,
    mintAccent = LinenAmberAccent
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }

private val LightColors = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = ForestOnPrimary,
    primaryContainer = ForestPrimaryContainer,
    onPrimaryContainer = ForestOnPrimaryContainer,
    secondary = CobaltSecondary,
    onSecondary = CobaltOnSecondary,
    secondaryContainer = CobaltSecondaryContainer,
    onSecondaryContainer = CobaltOnSecondaryContainer,
    tertiary = SteelTealTertiary,
    onTertiary = SteelTealOnTertiary,
    tertiaryContainer = SteelTealTertiaryContainer,
    onTertiaryContainer = SteelTealOnTertiaryContainer,
    background = WarmPaperBackground,
    onBackground = CarbonInkOnBackground,
    surface = PureCardSurface,
    onSurface = CarbonInkOnBackground,
    surfaceVariant = StoneSurfaceVariant,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = CrispHairlineOutline,
    outlineVariant = SoftHairlineVariant,
    error = ExpenseCrimsonLight,
    onError = Color.White,
    errorContainer = ExpenseBgLight,
    onErrorContainer = Color(0xFF5F1116)
)

private val DarkColors = darkColorScheme(
    primary = DarkMintPrimary,
    onPrimary = DarkMintOnPrimary,
    primaryContainer = DarkMintContainer,
    onPrimaryContainer = DarkMintOnContainer,
    secondary = DarkCobaltSecondary,
    onSecondary = DarkCobaltOnSecondary,
    secondaryContainer = DarkCobaltContainer,
    onSecondaryContainer = DarkCobaltOnContainer,
    tertiary = DarkCyanTertiary,
    onTertiary = DarkCyanOnTertiary,
    tertiaryContainer = DarkCyanContainer,
    onTertiaryContainer = DarkCyanOnContainer,
    background = CarbonBackground,
    onBackground = ChalkOnBackground,
    surface = CarbonSurface,
    onSurface = ChalkOnBackground,
    surfaceVariant = CarbonSurfaceVariant,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = CarbonOutline,
    outlineVariant = CarbonOutlineVariant,
    error = ExpenseCrimsonDark,
    onError = Color(0xFF410B0F),
    errorContainer = ExpenseBgDark,
    onErrorContainer = Color(0xFFFFDAD8)
)

private val WarmLinenLightColors = lightColorScheme(
    primary = LinenPrimaryLight,
    onPrimary = LinenOnPrimaryLight,
    primaryContainer = LinenPrimaryContainerLight,
    onPrimaryContainer = LinenOnPrimaryContainerLight,
    secondary = LinenSecondaryLight,
    onSecondary = LinenOnSecondaryLight,
    secondaryContainer = LinenSecondaryContainerLight,
    onSecondaryContainer = LinenOnSecondaryContainerLight,
    tertiary = LinenTertiaryLight,
    onTertiary = LinenOnTertiaryLight,
    tertiaryContainer = LinenTertiaryContainerLight,
    onTertiaryContainer = LinenOnTertiaryContainerLight,
    background = LinenBackgroundLight,
    onBackground = LinenOnSurfaceLight,
    surface = LinenSurfaceCardLight,
    onSurface = LinenOnSurfaceLight,
    surfaceVariant = LinenSurfaceLowLight,
    onSurfaceVariant = LinenOnSurfaceVariantLight,
    outline = LinenOutlineLight,
    outlineVariant = LinenOutlineVariantLight,
    error = LinenErrorLight,
    onError = Color.White,
    errorContainer = LinenErrorContainerLight,
    onErrorContainer = LinenOnErrorContainerLight
)

private val WarmLinenDarkColors = darkColorScheme(
    primary = LinenPrimaryDark,
    onPrimary = LinenOnPrimaryDark,
    primaryContainer = LinenPrimaryContainerDark,
    onPrimaryContainer = LinenOnPrimaryContainerDark,
    secondary = LinenSecondaryDark,
    onSecondary = LinenOnSecondaryDark,
    secondaryContainer = LinenSecondaryContainerDark,
    onSecondaryContainer = LinenOnSecondaryContainerDark,
    tertiary = LinenTertiaryDark,
    onTertiary = LinenOnTertiaryDark,
    tertiaryContainer = LinenTertiaryContainerDark,
    onTertiaryContainer = LinenOnTertiaryContainerDark,
    background = LinenBackgroundDark,
    onBackground = LinenOnSurfaceDark,
    surface = LinenSurfaceCardDark,
    onSurface = LinenOnSurfaceDark,
    surfaceVariant = LinenSurfaceLowDark,
    onSurfaceVariant = LinenOnSurfaceVariantDark,
    outline = LinenOutlineDark,
    outlineVariant = LinenOutlineVariantDark,
    error = LinenErrorDark,
    onError = LinenOnErrorDark,
    errorContainer = LinenErrorContainerDark,
    onErrorContainer = LinenOnErrorContainerDark
)

val LedgerlyShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val WarmLinenShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun LedgerlyTheme(
    themePreference: ThemePreference = ThemePreference.LIGHT,
    themePalette: AppThemePalette = AppThemePalette.FOREST_PAPER,
    content: @Composable () -> Unit
) {
    val isDark = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val isLinen = themePalette == AppThemePalette.WARM_LINEN
    val colors = when {
        isLinen && isDark -> WarmLinenDarkColors
        isLinen -> WarmLinenLightColors
        isDark -> DarkColors
        else -> LightColors
    }
    val financeColors = when {
        isLinen && isDark -> WarmLinenDarkFinanceColors
        isLinen -> WarmLinenLightFinanceColors
        isDark -> DarkFinanceColors
        else -> LightFinanceColors
    }
    val typography = if (isLinen) WarmLinenTypography else LedgerlyTypography
    val shapes = if (isLinen) WarmLinenShapes else LedgerlyShapes

    CompositionLocalProvider(LocalFinanceColors provides financeColors) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
