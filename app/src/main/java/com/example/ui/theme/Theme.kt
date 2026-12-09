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
    val cardBorder: Color
)

private val LightFinanceColors = FinanceSemanticColors(
    income = IncomeGreenLight,
    incomeBg = IncomeBgLight,
    expense = ExpenseCrimsonLight,
    expenseBg = ExpenseBgLight,
    transfer = TransferIndigoLight,
    transferBg = TransferBgLight,
    warning = WarningAmberLight,
    warningBg = WarningBgLight,
    cardBorder = SubtleHairlineOutline
)

private val DarkFinanceColors = FinanceSemanticColors(
    income = IncomeGreenDark,
    incomeBg = IncomeBgDark,
    expense = ExpenseCrimsonDark,
    expenseBg = ExpenseBgDark,
    transfer = TransferIndigoDark,
    transferBg = TransferBgDark,
    warning = WarningAmberDark,
    warningBg = WarningBgDark,
    cardBorder = DarkOutline
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = SlateNavySecondary,
    onSecondary = SlateOnSecondary,
    secondaryContainer = SlateSecondaryContainer,
    onSecondaryContainer = SlateOnSecondaryContainer,
    tertiary = TealTertiary,
    onTertiary = TealOnTertiary,
    tertiaryContainer = TealTertiaryContainer,
    onTertiaryContainer = TealOnTertiaryContainer,
    background = AlabasterBackground,
    onBackground = CharcoalOnBackground,
    surface = PureWhiteSurface,
    onSurface = CharcoalOnBackground,
    surfaceVariant = SurfaceVariantAlabaster,
    onSurfaceVariant = MutedSlateText,
    outline = SubtleHairlineOutline,
    outlineVariant = SubtleOutlineVariant,
    error = ExpenseCrimsonLight,
    onError = Color.White,
    errorContainer = ExpenseBgLight,
    onErrorContainer = ExpenseCrimsonLight
)

private val DarkColors = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkEmeraldOnPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkEmeraldOnContainer,
    secondary = DarkSlateSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTealTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTealContainer,
    onTertiaryContainer = DarkOnTealContainer,
    background = ObsidianBackground,
    onBackground = OffWhiteOnBackground,
    surface = ObsidianSurface,
    onSurface = OffWhiteOnBackground,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ExpenseCrimsonDark,
    onError = Color.Black,
    errorContainer = ExpenseBgDark,
    onErrorContainer = ExpenseCrimsonDark
)

val LedgerlyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
