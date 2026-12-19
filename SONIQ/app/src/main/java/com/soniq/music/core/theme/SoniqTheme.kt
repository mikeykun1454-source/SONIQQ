package com.soniq.music.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.soniq.music.domain.model.AccentColorOption
import com.soniq.music.domain.model.AppThemeMode

// Dark Mode Tokens — AMOLED Black, Midnight Purple, Electric Lavender, Soft Blue
val AmoledBlack = Color(0xFF040308)
val MidnightPurple = Color(0xFF0D0A1A)
val ObsidianSurface = Color(0xFF141024)
val ElectricLavender = Color(0xFFB388FF)
val SoftBlueHighlight = Color(0xFF7CB8FF)
val IrisAccent = Color(0xFF8C6EFF)

// Light Mode Tokens — Premium White, Soft Silver, Lavender Tint
val PureSnow = Color(0xFFF7F7FC)
val SoftSilver = Color(0xFFECEEF6)
val CrispWhite = Color(0xFFFFFFFF)
val DeepPlumInk = Color(0xFF131122)
val MutedSlateInk = Color(0xFF5A5670)
val LavenderRoyal = Color(0xFF6B4EFF)
val SkySapphire = Color(0xFF3E7BFA)

@Immutable
data class SoniqGlassPalette(
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val ambientGlowPrimary: Color,
    val ambientGlowSecondary: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val specularHighlight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSecondary: Color,
    val divider: Color,
    val navBarSurface: Color,
    val miniPlayerSurface: Color,
    val danger: Color,
    val success: Color
)

val LocalSoniqGlass = staticCompositionLocalOf {
    SoniqGlassPalette(
        isDark = true,
        backgroundTop = AmoledBlack,
        backgroundBottom = MidnightPurple,
        ambientGlowPrimary = ElectricLavender.copy(alpha = 0.22f),
        ambientGlowSecondary = SoftBlueHighlight.copy(alpha = 0.16f),
        glassSurface = Color(0x28FFFFFF),
        glassSurfaceElevated = Color(0x36FFFFFF),
        glassBorderTop = Color(0x4DFFFFFF),
        glassBorderBottom = Color(0x14FFFFFF),
        specularHighlight = Color(0x38FFFFFF),
        textPrimary = Color(0xFFF5F3FF),
        textSecondary = Color(0xFFC4BEDA),
        textMuted = Color(0xFF8E87A8),
        accent = ElectricLavender,
        accentSecondary = SoftBlueHighlight,
        divider = Color(0x1FFFFFFF),
        navBarSurface = Color(0xCC120E22),
        miniPlayerSurface = Color(0xD917122B),
        danger = Color(0xFFFF6B81),
        success = Color(0xFF5CE1A6)
    )
}

val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalGlassIntensity = staticCompositionLocalOf { 0.85f }

@Composable
fun SoniqTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    accentOption: AccentColorOption = AccentColorOption.DYNAMIC,
    dynamicArtworkColor: Color? = null,
    reducedMotion: Boolean = false,
    glassIntensity: Float = 0.85f,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val resolvedAccent = when (accentOption) {
        AccentColorOption.DYNAMIC -> dynamicArtworkColor ?: if (isDark) ElectricLavender else LavenderRoyal
        AccentColorOption.LAVENDER -> if (isDark) ElectricLavender else LavenderRoyal
        AccentColorOption.BLUE -> if (isDark) SoftBlueHighlight else SkySapphire
        AccentColorOption.ROSE -> if (isDark) Color(0xFFFF85B3) else Color(0xFFD63E7A)
        AccentColorOption.EMERALD -> if (isDark) Color(0xFF5CE1A6) else Color(0xFF159968)
        AccentColorOption.AMBER -> if (isDark) Color(0xFFFFC46B) else Color(0xFFC97A12)
    }

    val secondaryAccent = if (isDark) SoftBlueHighlight else SkySapphire

    val glassPalette = if (isDark) {
        SoniqGlassPalette(
            isDark = true,
            backgroundTop = AmoledBlack,
            backgroundBottom = MidnightPurple,
            ambientGlowPrimary = resolvedAccent.copy(alpha = 0.24f),
            ambientGlowSecondary = secondaryAccent.copy(alpha = 0.16f),
            glassSurface = Color.White.copy(alpha = 0.08f * glassIntensity + 0.04f),
            glassSurfaceElevated = Color.White.copy(alpha = 0.13f * glassIntensity + 0.05f),
            glassBorderTop = Color.White.copy(alpha = 0.24f),
            glassBorderBottom = Color.White.copy(alpha = 0.06f),
            specularHighlight = Color.White.copy(alpha = 0.14f),
            textPrimary = Color(0xFFF6F4FF),
            textSecondary = Color(0xFFC7C1DC),
            textMuted = Color(0xFF8C85A6),
            accent = resolvedAccent,
            accentSecondary = secondaryAccent,
            divider = Color.White.copy(alpha = 0.10f),
            navBarSurface = Color(0xFF110D20).copy(alpha = 0.84f),
            miniPlayerSurface = Color(0xFF17122B).copy(alpha = 0.90f),
            danger = Color(0xFFFF6B81),
            success = Color(0xFF5CE1A6)
        )
    } else {
        SoniqGlassPalette(
            isDark = false,
            backgroundTop = PureSnow,
            backgroundBottom = SoftSilver,
            ambientGlowPrimary = resolvedAccent.copy(alpha = 0.18f),
            ambientGlowSecondary = secondaryAccent.copy(alpha = 0.12f),
            glassSurface = Color.White.copy(alpha = 0.62f + 0.16f * glassIntensity),
            glassSurfaceElevated = Color.White.copy(alpha = 0.84f),
            glassBorderTop = Color.White.copy(alpha = 0.95f),
            glassBorderBottom = Color(0xFF9C96B8).copy(alpha = 0.20f),
            specularHighlight = Color.White.copy(alpha = 0.65f),
            textPrimary = DeepPlumInk,
            textSecondary = MutedSlateInk,
            textMuted = Color(0xFF7B7691),
            accent = resolvedAccent,
            accentSecondary = secondaryAccent,
            divider = Color(0xFF1B1733).copy(alpha = 0.09f),
            navBarSurface = Color.White.copy(alpha = 0.84f),
            miniPlayerSurface = Color.White.copy(alpha = 0.90f),
            danger = Color(0xFFD63653),
            success = Color(0xFF148A5E)
        )
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = resolvedAccent,
            onPrimary = AmoledBlack,
            secondary = secondaryAccent,
            onSecondary = AmoledBlack,
            background = AmoledBlack,
            onBackground = glassPalette.textPrimary,
            surface = ObsidianSurface,
            onSurface = glassPalette.textPrimary,
            surfaceVariant = Color(0xFF1D1833),
            onSurfaceVariant = glassPalette.textSecondary,
            outline = glassPalette.divider,
            error = glassPalette.danger
        )
    } else {
        lightColorScheme(
            primary = resolvedAccent,
            onPrimary = Color.White,
            secondary = secondaryAccent,
            onSecondary = Color.White,
            background = PureSnow,
            onBackground = DeepPlumInk,
            surface = CrispWhite,
            onSurface = DeepPlumInk,
            surfaceVariant = SoftSilver,
            onSurfaceVariant = MutedSlateInk,
            outline = glassPalette.divider,
            error = glassPalette.danger
        )
    }

    CompositionLocalProvider(
        LocalSoniqGlass provides glassPalette,
        LocalReducedMotion provides reducedMotion,
        LocalGlassIntensity provides glassIntensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SoniqTypography,
            content = content
        )
    }
}
