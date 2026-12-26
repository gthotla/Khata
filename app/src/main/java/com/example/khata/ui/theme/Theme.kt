package com.example.khata.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Light = lightColorScheme(
    primary = Kinetic.Primary,
    onPrimary = Color.White,
    primaryContainer = Kinetic.PrimaryTint,
    onPrimaryContainer = Kinetic.PrimaryDark,
    secondary = Kinetic.Credit,
    onSecondary = Color.White,
    secondaryContainer = Kinetic.CreditBg,
    onSecondaryContainer = Kinetic.Credit,
    tertiary = Kinetic.Debit,
    onTertiary = Color.White,
    tertiaryContainer = Kinetic.DebitBg,
    onTertiaryContainer = Kinetic.Debit,
    error = Kinetic.Debit,
    onError = Color.White,
    errorContainer = Kinetic.DebitBg,
    onErrorContainer = Kinetic.Debit,
    background = Kinetic.Canvas,
    onBackground = Kinetic.Ink,
    surface = Kinetic.Card,
    onSurface = Kinetic.Ink,
    surfaceVariant = Kinetic.CardSubtle,
    onSurfaceVariant = Kinetic.Muted,
    outline = Kinetic.Border,
    outlineVariant = Kinetic.Border,
)

private val Dark = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Kinetic.PrimaryTintDark,
    onPrimaryContainer = Color(0xFFC7D2FE),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF022C22),
    secondaryContainer = Kinetic.CreditBgDark,
    onSecondaryContainer = Color(0xFF6EE7B7),
    tertiary = Color(0xFFFB7185),
    onTertiary = Color(0xFF4C0519),
    tertiaryContainer = Kinetic.DebitBgDark,
    onTertiaryContainer = Color(0xFFFDA4AF),
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = Kinetic.DebitBgDark,
    onErrorContainer = Color(0xFFFDA4AF),
    background = Kinetic.DarkCanvas,
    onBackground = Kinetic.DarkText,
    surface = Kinetic.DarkCard,
    onSurface = Kinetic.DarkText,
    surfaceVariant = Kinetic.DarkCardSubtle,
    onSurfaceVariant = Kinetic.DarkMuted,
    outline = Kinetic.DarkBorder,
    outlineVariant = Kinetic.DarkBorder,
)

private val KhataTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 32.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.75).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineSmall = TextStyle(
        fontSize = 21.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum",
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum",
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp,
        fontFeatureSettings = "tnum",
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
        fontFeatureSettings = "tnum",
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.35.sp,
    ),
)

private val KhataShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KhataTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) Dark else Light,
        typography = KhataTypography,
        shapes = KhataShapes,
        content = content,
    )
}
