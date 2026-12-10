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
    val isDark: Boolean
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
    cardBorder = SoftHairlineVariant,
    heroStart = HeroInkStart,
    heroEnd = HeroInkEnd,
    heroOnSurface = Color(0xFFF7F9F8),
    heroMuted = Color(0xFFA7B3AD),
    isDark = false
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
    heroStart = HeroDarkModeStart,
    heroEnd = HeroDarkModeEnd,
    heroOnSurface = Color(0xFFF2F4F3),
    heroMuted = Color(0xFF9AA7A0),
    isDark = true
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }

private val LightColors = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = ForestOnPrimary,
    primaryContainer = ForestPrimaryContainer,
    onPrimaryContainer = ForestOnPrimaryContainer,
    secondary = CarbonSecondary,
    onSecondary = CarbonOnSecondary,
    secondaryContainer = CarbonSecondaryContainer,
    onSecondaryContainer = CarbonOnSecondaryContainer,
    tertiary = SteelTealTertiary,
    onTertiary = SteelTealOnTertiary,
    tertiaryContainer = SteelTealTertiaryContainer,
    onTertiaryContainer = SteelTealOnTertiaryContainer,
    background = WarmPaperBackground,
    onBackground = CarbonInkOnBackground,
    surface = PureCardSurface,
    onSurface = CarbonInkOnBackground,
    surfaceVariant = StoneSurfaceVariant,
    onSurfaceVariant = MutedStoneText,
    outline = CrispHairlineOutline,
    outlineVariant = SoftHairlineVariant,
    error = ExpenseCrimsonLight,
    onError = Color.White,
    errorContainer = ExpenseBgLight,
    onErrorContainer = ExpenseCrimsonLight
)

private val DarkColors = darkColorScheme(
    primary = DarkMintPrimary,
    onPrimary = DarkMintOnPrimary,
    primaryContainer = DarkMintContainer,
    onPrimaryContainer = DarkMintOnContainer,
    secondary = DarkAshSecondary,
    onSecondary = DarkAshOnSecondary,
    secondaryContainer = DarkAshContainer,
    onSecondaryContainer = DarkAshOnContainer,
    tertiary = DarkCyanTertiary,
    onTertiary = DarkCyanOnTertiary,
    tertiaryContainer = DarkCyanContainer,
    onTertiaryContainer = DarkCyanOnContainer,
    background = CarbonBackground,
    onBackground = ChalkOnBackground,
    surface = CarbonSurface,
    onSurface = ChalkOnBackground,
    surfaceVariant = CarbonSurfaceVariant,
    onSurfaceVariant = DarkMutedStoneText,
    outline = CarbonOutline,
    outlineVariant = CarbonOutlineVariant,
    error = ExpenseCrimsonDark,
    onError = Color.Black,
    errorContainer = ExpenseBgDark,
    onErrorContainer = ExpenseCrimsonDark
)

val LedgerlyShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun LedgerlyTheme(
    themePreference: ThemePreference = ThemePreference.LIGHT,
    content: @Composable () -> Unit
) {
    val isDark = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (isDark) DarkColors else LightColors
    val financeColors = if (isDark) DarkFinanceColors else LightFinanceColors

    CompositionLocalProvider(LocalFinanceColors provides financeColors) {
        MaterialTheme(
            colorScheme = colors,
            typography = LedgerlyTypography,
            shapes = LedgerlyShapes,
            content = content
        )
    }
}
