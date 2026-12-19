package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.domain.VipAccentTheme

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
        secondaryContainer = OnSovereignGoldContainer,
        onSecondaryContainer = OnSovereignGold,
        tertiary = VerifiedEmerald,
        onTertiary = LightCloudSurface,
        background = LightCloudBg,
        onBackground = DeepNavyText,
        surface = LightCloudSurface,
        onSurface = DeepNavyText,
        surfaceVariant = LightCloudSurfaceVariant,
        onSurfaceVariant = SlateText,
        outline = MutedSteel,
        error = AlertRose,
        onError = LightCloudSurface
    )
    VipAccentTheme.EMERALD -> lightColorScheme(
        primary = DeepEmeraldPrimary,
        onPrimary = LightCloudSurface,
        primaryContainer = OnEmeraldContainer,
        onPrimaryContainer = OnEmerald,
        secondary = DeepGoldPrimary,
        onSecondary = LightCloudSurface,
        secondaryContainer = OnSovereignGoldContainer,
        onSecondaryContainer = OnSovereignGold,
        tertiary = DeepAzurePrimary,
        onTertiary = LightCloudSurface,
        background = LightCloudBg,
        onBackground = DeepNavyText,
        surface = LightCloudSurface,
        onSurface = DeepNavyText,
        surfaceVariant = LightCloudSurfaceVariant,
        onSurfaceVariant = SlateText,
        outline = MutedSteel,
        error = AlertRose,
        onError = LightCloudSurface
    )
    VipAccentTheme.GOLD -> lightColorScheme(
        primary = DeepGoldPrimary,
        onPrimary = LightCloudSurface,
        primaryContainer = OnSovereignGoldContainer,
        onPrimaryContainer = OnSovereignGold,
        secondary = DeepAzurePrimary,
        onSecondary = LightCloudSurface,
        secondaryContainer = OnPulseCyanContainer,
        onSecondaryContainer = DeepNavyText,
        tertiary = DeepEmeraldPrimary,
        onTertiary = LightCloudSurface,
        background = LightCloudBg,
        onBackground = DeepNavyText,
        surface = LightCloudSurface,
        onSurface = DeepNavyText,
        surfaceVariant = LightCloudSurfaceVariant,
        onSurfaceVariant = SlateText,
        outline = MutedSteel,
        error = AlertRose,
        onError = LightCloudSurface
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AlphaShapes,
        content = content
    )
}
