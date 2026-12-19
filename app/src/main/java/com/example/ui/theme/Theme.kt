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
import com.example.data.model.AppThemeStyle

@Immutable
data class AlDanafExtendedColors(
    val mushafPaper: Color,
    val mushafFrame: Color,
    val mushafHighlight: Color,
    val goldAccent: Color,
    val isDark: Boolean
)

data class ThemePaletteSpec(
    val style: AppThemeStyle,
    val colorScheme: ColorScheme,
    val extendedColors: AlDanafExtendedColors,
    val previewBg: Color,
    val previewPrimary: Color,
    val previewAccent: Color
)

val LocalAlDanafColors = staticCompositionLocalOf {
    AlDanafExtendedColors(
        mushafPaper = MushafPaperLight,
        mushafFrame = MushafFrameLight,
        mushafHighlight = MushafHighlightLight,
        goldAccent = OliveTertiary,
        isDark = false
    )
}

private val BeigeOliveColorScheme = lightColorScheme(
    primary = OlivePrimary,
    onPrimary = OliveOnPrimary,
    primaryContainer = OlivePrimaryContainer,
    onPrimaryContainer = OliveOnPrimaryContainer,
    secondary = OliveSecondary,
    onSecondary = Color.White,
    secondaryContainer = BeigeSurfaceContainerHigh,
    onSecondaryContainer = BeigeOnBackground,
    tertiary = OliveTertiary,
    onTertiary = Color.White,
    background = BeigeBackground,
    onBackground = BeigeOnBackground,
    surface = BeigeSurface,
    onSurface = BeigeOnBackground,
    surfaceVariant = BeigeSurfaceContainer,
    onSurfaceVariant = BeigeOnSurfaceVariant,
    surfaceContainerLow = BeigeSurface,
    surfaceContainer = BeigeSurfaceContainer,
    surfaceContainerHigh = BeigeSurfaceContainerHigh,
    outline = BeigeOutline,
    outlineVariant = BeigeOutline.copy(alpha = 0.5f)
)

private val AndalusTealColorScheme = lightColorScheme(
    primary = AndalusTealPrimary,
    onPrimary = AndalusTealOnPrimary,
    primaryContainer = AndalusTealPrimaryContainer,
    onPrimaryContainer = AndalusTealOnPrimaryContainer,
    secondary = AndalusTealSecondary,
    onSecondary = Color.White,
    secondaryContainer = TealLightSurfaceContainerHigh,
    onSecondaryContainer = TealLightOnBackground,
    tertiary = AndalusCopperTertiary,
    onTertiary = Color.White,
    background = TealLightBackground,
    onBackground = TealLightOnBackground,
    surface = TealLightSurface,
    onSurface = TealLightOnBackground,
    surfaceVariant = TealLightSurfaceContainer,
    onSurfaceVariant = TealLightOnSurfaceVariant,
    surfaceContainerLow = TealLightSurface,
    surfaceContainer = TealLightSurfaceContainer,
    surfaceContainerHigh = TealLightSurfaceContainerHigh,
    outline = TealLightOutline,
    outlineVariant = TealLightOutline.copy(alpha = 0.5f)
)

private val MeccaBurgundyColorScheme = lightColorScheme(
    primary = MeccaBurgundyPrimary,
    onPrimary = MeccaBurgundyOnPrimary,
    primaryContainer = MeccaBurgundyPrimaryContainer,
    onPrimaryContainer = MeccaBurgundyOnPrimaryContainer,
    secondary = MeccaBurgundySecondary,
    onSecondary = Color.White,
    secondaryContainer = BurgundyLightSurfaceContainerHigh,
    onSecondaryContainer = BurgundyLightOnBackground,
    tertiary = MeccaGoldTertiary,
    onTertiary = Color.White,
    background = BurgundyLightBackground,
    onBackground = BurgundyLightOnBackground,
    surface = BurgundyLightSurface,
    onSurface = BurgundyLightOnBackground,
    surfaceVariant = BurgundyLightSurfaceContainer,
    onSurfaceVariant = BurgundyLightOnSurfaceVariant,
    surfaceContainerLow = BurgundyLightSurface,
    surfaceContainer = BurgundyLightSurfaceContainer,
    surfaceContainerHigh = BurgundyLightSurfaceContainerHigh,
    outline = BurgundyLightOutline,
    outlineVariant = BurgundyLightOutline.copy(alpha = 0.5f)
)

private val BlackEmeraldColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = EmeraldSecondary,
    onSecondary = EmeraldOnPrimary,
    secondaryContainer = BlackSurfaceContainerHigh,
    onSecondaryContainer = BlackOnBackground,
    tertiary = EmeraldTertiary,
    onTertiary = Color.Black,
    background = BlackBackground,
    onBackground = BlackOnBackground,
    surface = BlackSurface,
    onSurface = BlackOnBackground,
    surfaceVariant = BlackSurfaceContainer,
    onSurfaceVariant = BlackOnSurfaceVariant,
    surfaceContainerLow = BlackSurface,
    surfaceContainer = BlackSurfaceContainer,
    surfaceContainerHigh = BlackSurfaceContainerHigh,
    outline = BlackOutline,
    outlineVariant = BlackOutline.copy(alpha = 0.6f)
)

private val RoyalNavyGoldColorScheme = darkColorScheme(
    primary = NavyGoldPrimary,
    onPrimary = NavyGoldOnPrimary,
    primaryContainer = NavyGoldPrimaryContainer,
    onPrimaryContainer = NavyGoldOnPrimaryContainer,
    secondary = NavyGoldSecondary,
    onSecondary = NavyDarkBackground,
    secondaryContainer = NavyDarkSurfaceContainerHigh,
    onSecondaryContainer = NavyDarkOnBackground,
    tertiary = NavyGoldTertiary,
    onTertiary = NavyDarkBackground,
    background = NavyDarkBackground,
    onBackground = NavyDarkOnBackground,
    surface = NavyDarkSurface,
    onSurface = NavyDarkOnBackground,
    surfaceVariant = NavyDarkSurfaceContainer,
    onSurfaceVariant = NavyDarkOnSurfaceVariant,
    surfaceContainerLow = NavyDarkSurface,
    surfaceContainer = NavyDarkSurfaceContainer,
    surfaceContainerHigh = NavyDarkSurfaceContainerHigh,
    outline = NavyDarkOutline,
    outlineVariant = NavyDarkOutline.copy(alpha = 0.6f)
)

private val HaramForestColorScheme = darkColorScheme(
    primary = ForestMintPrimary,
    onPrimary = ForestMintOnPrimary,
    primaryContainer = ForestMintPrimaryContainer,
    onPrimaryContainer = ForestMintOnPrimaryContainer,
    secondary = ForestMintSecondary,
    onSecondary = ForestMintOnPrimary,
    secondaryContainer = ForestDarkSurfaceContainerHigh,
    onSecondaryContainer = ForestDarkOnBackground,
    tertiary = ForestGoldTertiary,
    onTertiary = ForestDarkBackground,
    background = ForestDarkBackground,
    onBackground = ForestDarkOnBackground,
    surface = ForestDarkSurface,
    onSurface = ForestDarkOnBackground,
    surfaceVariant = ForestDarkSurfaceContainer,
    onSurfaceVariant = ForestDarkOnSurfaceVariant,
    surfaceContainerLow = ForestDarkSurface,
    surfaceContainer = ForestDarkSurfaceContainer,
    surfaceContainerHigh = ForestDarkSurfaceContainerHigh,
    outline = ForestDarkOutline,
    outlineVariant = ForestDarkOutline.copy(alpha = 0.6f)
)

fun resolveThemePaletteSpec(style: AppThemeStyle): ThemePaletteSpec = when (style) {
    AppThemeStyle.BEIGE_OLIVE -> ThemePaletteSpec(
        style = style,
        colorScheme = BeigeOliveColorScheme,
        extendedColors = AlDanafExtendedColors(
            mushafPaper = MushafPaperLight,
            mushafFrame = MushafFrameLight,
            mushafHighlight = MushafHighlightLight,
            goldAccent = OliveTertiary,
            isDark = false
        ),
        previewBg = BeigeBackground,
        previewPrimary = OlivePrimary,
        previewAccent = OliveTertiary
    )

    AppThemeStyle.ANDALUS_TEAL -> ThemePaletteSpec(
        style = style,
        colorScheme = AndalusTealColorScheme,
        extendedColors = AlDanafExtendedColors(
            mushafPaper = MushafPaperTealLight,
            mushafFrame = MushafFrameTealLight,
            mushafHighlight = MushafHighlightTealLight,
            goldAccent = AndalusCopperTertiary,
            isDark = false
        ),
        previewBg = TealLightBackground,
        previewPrimary = AndalusTealPrimary,
        previewAccent = AndalusCopperTertiary
    )

    AppThemeStyle.MECCA_BURGUNDY -> ThemePaletteSpec(
        style = style,
        colorScheme = MeccaBurgundyColorScheme,
        extendedColors = AlDanafExtendedColors(
            mushafPaper = MushafPaperBurgundyLight,
            mushafFrame = MushafFrameBurgundyLight,
            mushafHighlight = MushafHighlightBurgundyLight,
            goldAccent = MeccaGoldTertiary,
            isDark = false
        ),
        previewBg = BurgundyLightBackground,
        previewPrimary = MeccaBurgundyPrimary,
        previewAccent = MeccaGoldTertiary
    )

    AppThemeStyle.BLACK_EMERALD -> ThemePaletteSpec(
        style = style,
        colorScheme = BlackEmeraldColorScheme,
        extendedColors = AlDanafExtendedColors(
            mushafPaper = MushafPaperDark,
            mushafFrame = MushafFrameDark,
            mushafHighlight = MushafHighlightDark,
            goldAccent = EmeraldTertiary,
            isDark = true
        ),
        previewBg = BlackBackground,
        previewPrimary = EmeraldPrimary,
        previewAccent = EmeraldTertiary
    )

    AppThemeStyle.ROYAL_NAVY_GOLD -> ThemePaletteSpec(
        style = style,
        colorScheme = RoyalNavyGoldColorScheme,
        extendedColors = AlDanafExtendedColors(
            mushafPaper = MushafPaperNavyDark,
            mushafFrame = MushafFrameNavyDark,
            mushafHighlight = MushafHighlightNavyDark,
            goldAccent = NavyGoldPrimary,
            isDark = true
        ),
        previewBg = NavyDarkBackground,
        previewPrimary = NavyGoldPrimary,
        previewAccent = NavyGoldSecondary
    )

    AppThemeStyle.HARAM_FOREST -> ThemePaletteSpec(
        style = style,
        colorScheme = HaramForestColorScheme,
        extendedColors = AlDanafExtendedColors(
            mushafPaper = MushafPaperForestDark,
            mushafFrame = MushafFrameForestDark,
            mushafHighlight = MushafHighlightForestDark,
            goldAccent = ForestGoldTertiary,
            isDark = true
        ),
        previewBg = ForestDarkBackground,
        previewPrimary = ForestMintPrimary,
        previewAccent = ForestGoldTertiary
    )
}

val AlDanafShapes = Shapes(
    extraSmall = RoundedCornerShape(50),
    small = RoundedCornerShape(50),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AlDanafTheme(
    darkTheme: Boolean? = null,
    themeStyle: AppThemeStyle? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveStyle = themeStyle ?: when (darkTheme) {
        true -> AppThemeStyle.BLACK_EMERALD
        false -> AppThemeStyle.BEIGE_OLIVE
        null -> if (systemDark) AppThemeStyle.BLACK_EMERALD else AppThemeStyle.BEIGE_OLIVE
    }
    val spec = resolveThemePaletteSpec(effectiveStyle)

    CompositionLocalProvider(LocalAlDanafColors provides spec.extendedColors) {
        MaterialTheme(
            colorScheme = spec.colorScheme,
            typography = AlDanafTypography,
            shapes = AlDanafShapes,
            content = content
        )
    }
}
