package com.example.khata.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private fun khataColorScheme(c: KhataColors, dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = c.primary,
        onPrimary = c.onPrimary,
        primaryContainer = c.soft,
        onPrimaryContainer = c.ink,
        secondary = c.ink,
        onSecondary = c.sheet,
        secondaryContainer = c.soft,
        onSecondaryContainer = c.ink,
        tertiary = c.ink,
        onTertiary = c.sheet,
        tertiaryContainer = c.soft,
        onTertiaryContainer = c.ink,
        background = c.sheet,
        onBackground = c.ink,
        surface = c.sheet,
        onSurface = c.ink,
        surfaceVariant = c.soft,
        onSurfaceVariant = c.muted,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = c.sheet,
        surfaceContainerLow = c.sheet,
        surfaceContainer = c.sheet,
        surfaceContainerHigh = c.sheet,
        surfaceContainerHighest = c.sheet,
        outline = c.fieldBorder,
        outlineVariant = c.line,
        error = c.debit,
        onError = Color.White,
        errorContainer = c.soft,
        onErrorContainer = c.debit,
        scrim = KhataScrim,
    )
} else {
    lightColorScheme(
        primary = c.primary,
        onPrimary = c.onPrimary,
        primaryContainer = c.soft,
        onPrimaryContainer = c.ink,
        secondary = c.ink,
        onSecondary = c.sheet,
        secondaryContainer = c.soft,
        onSecondaryContainer = c.ink,
        tertiary = c.ink,
        onTertiary = c.sheet,
        tertiaryContainer = c.soft,
        onTertiaryContainer = c.ink,
        background = c.sheet,
        onBackground = c.ink,
        surface = c.sheet,
        onSurface = c.ink,
        surfaceVariant = c.soft,
        onSurfaceVariant = c.muted,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = c.sheet,
        surfaceContainerLow = c.sheet,
        surfaceContainer = c.sheet,
        surfaceContainerHigh = c.sheet,
        surfaceContainerHighest = c.sheet,
        outline = c.fieldBorder,
        outlineVariant = c.line,
        error = c.debit,
        onError = Color.White,
        errorContainer = c.soft,
        onErrorContainer = c.debit,
        scrim = KhataScrim,
    )
}

private val KhataTypography = Typography(
    displayLarge = KhataType.hero80,
    displayMedium = KhataType.hero72,
    displaySmall = KhataType.title40,
    headlineLarge = KhataType.title36,
    headlineMedium = KhataType.total32,
    headlineSmall = KhataType.sheet24,
    titleLarge = KhataType.bar20,
    titleMedium = KhataType.section16,
    titleSmall = KhataType.label15,
    bodyLarge = KhataType.row17,
    bodyMedium = KhataType.body16,
    bodySmall = KhataType.label14,
    labelLarge = KhataType.amount17,
    labelMedium = KhataType.label15,
    labelSmall = KhataType.nav13,
)

@Composable
fun KhataTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (dark) DarkKhataColors else LightKhataColors
    val colors = khataColorScheme(palette, dark)
    CompositionLocalProvider(LocalKhataColors provides palette) {
        MaterialTheme(
            colorScheme = colors,
            typography = KhataTypography,
            content = content,
        )
    }
}
