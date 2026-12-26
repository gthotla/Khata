package com.example.khata.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class KhataColors(
    val heroBg: Color,
    val onHero: Color,
    val onHeroMuted: Color,
    val heroControl: Color,
    val heroTrack: Color,
    val heroBarSecond: Color,
    val heroPrimary: Color,
    val onHeroPrimary: Color,
    val onHeroDebit: Color,
    val onHeroCredit: Color,
    val sheet: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val soft: Color,
    val fieldBorder: Color,
    val switchOff: Color,
    val primary: Color,
    val onPrimary: Color,
    val credit: Color,
    val debit: Color,
)

val LightKhataColors = KhataColors(
    heroBg = Color(0xFF000000),
    onHero = Color(0xFFFFFFFF),
    onHeroMuted = Color(0xFFB4B4B4),
    heroControl = Color(0xFF2A2A2A),
    heroTrack = Color(0xFF3D3D3D),
    heroBarSecond = Color(0xFF757575),
    heroPrimary = Color(0xFFFFFFFF),
    onHeroPrimary = Color(0xFF000000),
    onHeroDebit = Color(0xFFFF6B70),
    onHeroCredit = Color(0xFF3DD17F),
    sheet = Color(0xFFFFFFFF),
    ink = Color(0xFF000000),
    muted = Color(0xFF5E5E5E),
    line = Color(0xFFE8E8E8),
    soft = Color(0xFFF3F3F3),
    fieldBorder = Color(0xFF8A8A8A),
    switchOff = Color(0xFFA6A6A6),
    primary = Color(0xFF000000),
    onPrimary = Color(0xFFFFFFFF),
    credit = Color(0xFF0A7A3E),
    debit = Color(0xFFC8102E),
)

val DarkKhataColors = KhataColors(
    heroBg = Color(0xFF000000),
    onHero = Color(0xFFFFFFFF),
    onHeroMuted = Color(0xFFABABAB),
    heroControl = Color(0xFF262626),
    heroTrack = Color(0xFF3A3A3A),
    heroBarSecond = Color(0xFF757575),
    heroPrimary = Color(0xFFFFFFFF),
    onHeroPrimary = Color(0xFF000000),
    onHeroDebit = Color(0xFFFF6B70),
    onHeroCredit = Color(0xFF3DD17F),
    sheet = Color(0xFF171717),
    ink = Color(0xFFFFFFFF),
    muted = Color(0xFFABABAB),
    line = Color(0xFF333333),
    soft = Color(0xFF292929),
    fieldBorder = Color(0xFF7A7A7A),
    switchOff = Color(0xFF5C5C5C),
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    credit = Color(0xFF3DD17F),
    debit = Color(0xFFFF6B70),
)

/** Black at 62% opacity, used behind bottom sheets in both themes. */
val KhataScrim: Color = Color(0x9E000000)

val LocalKhataColors = staticCompositionLocalOf<KhataColors> {
    error("KhataTheme missing")
}

object Khata {
    val colors: KhataColors
        @Composable
        @ReadOnlyComposable
        get() = LocalKhataColors.current
}
