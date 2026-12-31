package com.example.ui.theme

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
import com.example.domain.VipAccentTheme

@Immutable
data class AlphaExtendedColors(
    val isDark: Boolean,
    val goldAccent: Color,
    val onGoldAccent: Color,
    val goldContainer: Color,
    val onGoldContainer: Color,
    val emeraldAccent: Color,
    val onEmeraldAccent: Color,
    val emeraldContainer: Color,
    val onEmeraldContainer: Color,
    val azureAccent: Color,
    val roseAccent: Color,
    val roseContainer: Color,
    val hudBackground: Color,
    val hudSurface: Color,
    val hudBorder: Color,
    val hudText: Color,
    val hudMuted: Color
)

private val DarkExtendedColors = AlphaExtendedColors(
    isDark = true,
    goldAccent = SovereignGold,
    onGoldAccent = OnSovereignGold,
    goldContainer = SovereignGoldContainer,
    onGoldContainer = OnSovereignGoldContainer,
    emeraldAccent = VerifiedEmerald,
    onEmeraldAccent = ObsidianVoid,
    emeraldContainer = VerifiedEmeraldContainer,
    onEmeraldContainer = OnEmeraldContainer,
    azureAccent = PulseCyan,
    roseAccent = AlertRose,
    roseContainer = AlertRoseContainer,
    hudBackground = HudBackdropDark,
    hudSurface = ObsidianSurface,
    hudBorder = ObsidianCardBorder,
    hudText = IceWhite,
    hudMuted = SlateSilver
)

private val LightExtendedColors = AlphaExtendedColors(
    isDark = false,
    goldAccent = DeepGoldPrimary,
    onGoldAccent = Color.White,
    goldContainer = LightGoldContainer,
    onGoldContainer = OnSovereignGold,
    emeraldAccent = DeepEmeraldPrimary,
    onEmeraldAccent = Color.White,
    emeraldContainer = LightEmeraldContainer,
    onEmeraldContainer = OnEmerald,
    azureAccent = DeepAzurePrimary,
    roseAccent = DeepRoseError,
    roseContainer = LightRoseContainer,
    hudBackground = DeepNavyText,
    hudSurface = Color(0xFF0B1426),
    hudBorder = ObsidianCardBorder,
    hudText = IceWhite,
    hudMuted = Color(0xFFCBD5E1)
)

val LocalAlphaExtendedColors = staticCompositionLocalOf { DarkExtendedColors }

object AlphaTheme {
    val colors: AlphaExtendedColors
        @Composable get() = LocalAlphaExtendedColors.current
}

private fun buildDarkColorScheme(accent: VipAccentTheme) = when (accent) {
    VipAccentTheme.CYAN -> darkColorScheme(
        primary = PulseCyan,
        onPrimary = OnPulseCyan,
        primaryContainer = PulseCyanContainer,
        onPrimaryContainer = OnPulseCyanContainer,
        secondary = SovereignGold,
        onSecondary = OnSovereignGold,
        secondaryContainer = SovereignGoldContainer,
        onSecondaryContainer = OnSovereignGoldContainer,
        tertiary = VerifiedEmerald,
        onTertiary = ObsidianVoid,
        tertiaryContainer = VerifiedEmeraldContainer,
        onTertiaryContainer = IceWhite,
        background = ObsidianVoid,
        onBackground = IceWhite,
        surface = ObsidianSurface,
        onSurface = IceWhite,
        surfaceVariant = ObsidianSurfaceElevated,
        onSurfaceVariant = SlateSilver,
        outline = ObsidianCardBorder,
        error = AlertRose,
        onError = IceWhite,
        errorContainer = AlertRoseContainer,
        onErrorContainer = IceWhite
    )
    VipAccentTheme.EMERALD -> darkColorScheme(
        primary = VerifiedEmerald,
        onPrimary = OnEmerald,
        primaryContainer = VerifiedEmeraldContainer,
        onPrimaryContainer = OnEmeraldContainer,
        secondary = SovereignGold,
        onSecondary = OnSovereignGold,
        secondaryContainer = SovereignGoldContainer,
        onSecondaryContainer = OnSovereignGoldContainer,
        tertiary = PulseCyan,
        onTertiary = OnPulseCyan,
        tertiaryContainer = PulseCyanContainer,
        onTertiaryContainer = OnPulseCyanContainer,
        background = ObsidianVoid,
        onBackground = IceWhite,
        surface = ObsidianSurface,
        onSurface = IceWhite,
        surfaceVariant = ObsidianSurfaceElevated,
        onSurfaceVariant = SlateSilver,
        outline = ObsidianCardBorder,
        error = AlertRose,
        onError = IceWhite,
        errorContainer = AlertRoseContainer,
        onErrorContainer = IceWhite
    )
    VipAccentTheme.GOLD -> darkColorScheme(
        primary = SovereignGold,
        onPrimary = OnSovereignGold,
        primaryContainer = SovereignGoldContainer,
        onPrimaryContainer = OnSovereignGoldContainer,
        secondary = PulseCyan,
        onSecondary = OnPulseCyan,
        secondaryContainer = PulseCyanContainer,
        onSecondaryContainer = OnPulseCyanContainer,
        tertiary = VerifiedEmerald,
        onTertiary = ObsidianVoid,
        tertiaryContainer = VerifiedEmeraldContainer,
        onTertiaryContainer = IceWhite,
        background = ObsidianVoid,
        onBackground = IceWhite,
        surface = ObsidianSurface,
        onSurface = IceWhite,
        surfaceVariant = ObsidianSurfaceElevated,
        onSurfaceVariant = SlateSilver,
        outline = ObsidianCardBorder,
        error = AlertRose,
        onError = IceWhite,
        errorContainer = AlertRoseContainer,
        onErrorContainer = IceWhite
    )
}

private fun buildLightColorScheme(accent: VipAccentTheme) = when (accent) {
    VipAccentTheme.CYAN -> lightColorScheme(
        primary = DeepAzurePrimary,
        onPrimary = LightCloudSurface,
        primaryContainer = OnPulseCyanContainer,
        onPrimaryContainer = DeepNavyText,
        secondary = DeepGoldPrimary,
        onSecondary = LightCloudSurface,
        secondaryContainer = LightGoldContainer,
        onSecondaryContainer = OnSovereignGold,
        tertiary = DeepEmeraldPrimary,
        onTertiary = LightCloudSurface,
        tertiaryContainer = LightEmeraldContainer,
        onTertiaryContainer = OnEmerald,
        background = LightCloudBg,
        onBackground = DeepNavyText,
        surface = LightCloudSurface,
        onSurface = DeepNavyText,
        surfaceVariant = LightCloudSurfaceVariant,
        onSurfaceVariant = SlateText,
        outline = LightOutline,
        error = DeepRoseError,
        onError = LightCloudSurface,
        errorContainer = LightRoseContainer,
        onErrorContainer = DeepRoseError
    )
    VipAccentTheme.EMERALD -> lightColorScheme(
        primary = DeepEmeraldPrimary,
        onPrimary = LightCloudSurface,
        primaryContainer = LightEmeraldContainer,
        onPrimaryContainer = OnEmerald,
        secondary = DeepGoldPrimary,
        onSecondary = LightCloudSurface,
        secondaryContainer = LightGoldContainer,
        onSecondaryContainer = OnSovereignGold,
        tertiary = DeepAzurePrimary,
        onTertiary = LightCloudSurface,
        tertiaryContainer = OnPulseCyanContainer,
        onTertiaryContainer = DeepNavyText,
        background = LightCloudBg,
        onBackground = DeepNavyText,
        surface = LightCloudSurface,
        onSurface = DeepNavyText,
        surfaceVariant = LightCloudSurfaceVariant,
        onSurfaceVariant = SlateText,
        outline = LightOutline,
        error = DeepRoseError,
        onError = LightCloudSurface,
        errorContainer = LightRoseContainer,
        onErrorContainer = DeepRoseError
    )
    VipAccentTheme.GOLD -> lightColorScheme(
        primary = DeepGoldPrimary,
        onPrimary = LightCloudSurface,
        primaryContainer = LightGoldContainer,
        onPrimaryContainer = OnSovereignGold,
        secondary = DeepAzurePrimary,
        onSecondary = LightCloudSurface,
        secondaryContainer = OnPulseCyanContainer,
        onSecondaryContainer = DeepNavyText,
        tertiary = DeepEmeraldPrimary,
        onTertiary = LightCloudSurface,
        tertiaryContainer = LightEmeraldContainer,
        onTertiaryContainer = OnEmerald,
        background = LightCloudBg,
        onBackground = DeepNavyText,
        surface = LightCloudSurface,
        onSurface = DeepNavyText,
        surfaceVariant = LightCloudSurfaceVariant,
        onSurfaceVariant = SlateText,
        outline = LightOutline,
        error = DeepRoseError,
        onError = LightCloudSurface,
        errorContainer = LightRoseContainer,
        onErrorContainer = DeepRoseError
    )
}

val AlphaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AlphaDataPulseTheme(
    darkTheme: Boolean = true,
    accentTheme: VipAccentTheme = VipAccentTheme.CYAN,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        buildDarkColorScheme(accentTheme)
    } else {
        buildLightColorScheme(accentTheme)
    }
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalAlphaExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AlphaShapes,
            content = content
        )
    }
}

