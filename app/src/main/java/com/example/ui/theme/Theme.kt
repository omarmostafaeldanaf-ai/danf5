package com.example.ui.theme

import androidx.annotation.DrawableRes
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
import com.example.R
import com.example.data.model.AppThemeStyle

@Immutable
data class HeroBannerPalette(
    @param:DrawableRes val bannerResId: Int,
    val scrimTop: Color,
    val scrimMid: Color,
    val starColor: Color,
    val subtitleColor: Color,
    val chipContainer: Color,
    val chipBorder: Color,
    val chipIconTint: Color,
    val themeToggleTint: Color,
    val hijriPillContainer: Color,
    val hijriPillBorder: Color,
    val hijriTextColor: Color,
    val tunePillContainer: Color,
    val tunePillBorder: Color,
    val gregorianTextColor: Color
)

private val BeigeOliveHeroPalette = HeroBannerPalette(
    bannerResId = R.drawable.img_home_banner,
    scrimTop = Color(0xC2131B0B),
    scrimMid = Color(0x88243016),
    starColor = Color(0x2BF6E3A6),
    subtitleColor = Color(0xFFDCE8BC),
    chipContainer = Color(0xB8192410),
    chipBorder = Color(0x66DCE8BC),
    chipIconTint = Color(0xFFDCE8BC),
    themeToggleTint = Color(0xFFF6E3A6),
    hijriPillContainer = Color(0xD61A2611),
    hijriPillBorder = Color(0xAAE5C467),
    hijriTextColor = Color(0xFFF7E4A6),
    tunePillContainer = Color(0xB01A2611),
    tunePillBorder = Color(0x70E5C467),
    gregorianTextColor = Color(0xFFF0EBDA)
)

private val AndalusTealHeroPalette = HeroBannerPalette(
    bannerResId = R.drawable.img_home_banner_andalus,
    scrimTop = Color(0xC8052321),
    scrimMid = Color(0x8E0B3B37),
    starColor = Color(0x2E8BEBE2),
    subtitleColor = Color(0xFFC2F0EB),
    chipContainer = Color(0xB8072E2B),
    chipBorder = Color(0x669BE5DD),
    chipIconTint = Color(0xFF9DECE3),
    themeToggleTint = Color(0xFFF5D8A8),
    hijriPillContainer = Color(0xDB062F2C),
    hijriPillBorder = Color(0xAA68DDD1),
    hijriTextColor = Color(0xFFCFFAF5),
    tunePillContainer = Color(0xB3062F2C),
    tunePillBorder = Color(0x7068DDD1),
    gregorianTextColor = Color(0xFFE1F4F2)
)

private val MeccaBurgundyHeroPalette = HeroBannerPalette(
    bannerResId = R.drawable.img_home_banner_burgundy,
    scrimTop = Color(0xCC2C0B15),
    scrimMid = Color(0x904A1424),
    starColor = Color(0x30F2C89B),
    subtitleColor = Color(0xFFF6D6DC),
    chipContainer = Color(0xBC380E1A),
    chipBorder = Color(0x66F0C5CF),
    chipIconTint = Color(0xFFF5C9D3),
    themeToggleTint = Color(0xFFF6D6A8),
    hijriPillContainer = Color(0xDC3C0E1B),
    hijriPillBorder = Color(0xAAE2B37E),
    hijriTextColor = Color(0xFFFCE2C4),
    tunePillContainer = Color(0xB83C0E1B),
    tunePillBorder = Color(0x75E2B37E),
    gregorianTextColor = Color(0xFFF7EAE7)
)

private val BlackEmeraldHeroPalette = HeroBannerPalette(
    bannerResId = R.drawable.img_home_banner_night,
    scrimTop = Color(0xB8040B06),
    scrimMid = Color(0x7A09180E),
    starColor = Color(0x284ADE80),
    subtitleColor = Color(0xFFB3F2C9),
    chipContainer = Color(0xC2091B10),
    chipBorder = Color(0x664ADE80),
    chipIconTint = Color(0xFF6EE7A0),
    themeToggleTint = Color(0xFF86EFAC),
    hijriPillContainer = Color(0xDE0B2616),
    hijriPillBorder = Color(0xAA34D399),
    hijriTextColor = Color(0xFFBBF7D0),
    tunePillContainer = Color(0xBA0B2616),
    tunePillBorder = Color(0x7034D399),
    gregorianTextColor = Color(0xFFE0F2E6)
)

private val RoyalNavyGoldHeroPalette = HeroBannerPalette(
    bannerResId = R.drawable.img_home_banner_navy,
    scrimTop = Color(0xBF050A18),
    scrimMid = Color(0x820D1B3B),
    starColor = Color(0x2EE5BD52),
    subtitleColor = Color(0xFFC5DAF7),
    chipContainer = Color(0xC20F1D3D),
    chipBorder = Color(0x667DB0EC),
    chipIconTint = Color(0xFF9AC5F8),
    themeToggleTint = Color(0xFFF5D87B),
    hijriPillContainer = Color(0xE0112246),
    hijriPillBorder = Color(0xB3E5BD52),
    hijriTextColor = Color(0xFFFCE38A),
    tunePillContainer = Color(0xBA112246),
    tunePillBorder = Color(0x75E5BD52),
    gregorianTextColor = Color(0xFFE4ECF9)
)

private val HaramForestHeroPalette = HeroBannerPalette(
    bannerResId = R.drawable.img_home_banner_forest,
    scrimTop = Color(0xBC04130D),
    scrimMid = Color(0x7E09291E),
    starColor = Color(0x2CE8C468),
    subtitleColor = Color(0xFFBDF5DF),
    chipContainer = Color(0xC20A2A1F),
    chipBorder = Color(0x666FE2B7),
    chipIconTint = Color(0xFF6FE2B7),
    themeToggleTint = Color(0xFFF3D98B),
    hijriPillContainer = Color(0xE00C2E22),
    hijriPillBorder = Color(0xB3E8C468),
    hijriTextColor = Color(0xFFF5E3A8),
    tunePillContainer = Color(0xBA0C2E22),
    tunePillBorder = Color(0x75E8C468),
    gregorianTextColor = Color(0xFFE0F2EA)
)

@Immutable
data class AlDanafExtendedColors(
    val mushafPaper: Color,
    val mushafFrame: Color,
    val mushafHighlight: Color,
    val goldAccent: Color,
    val isDark: Boolean,
    val heroBanner: HeroBannerPalette = BeigeOliveHeroPalette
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
        isDark = false,
        heroBanner = BeigeOliveHeroPalette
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
            isDark = false,
            heroBanner = BeigeOliveHeroPalette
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
            isDark = false,
            heroBanner = AndalusTealHeroPalette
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
            isDark = false,
            heroBanner = MeccaBurgundyHeroPalette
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
            isDark = true,
            heroBanner = BlackEmeraldHeroPalette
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
            isDark = true,
            heroBanner = RoyalNavyGoldHeroPalette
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
            isDark = true,
            heroBanner = HaramForestHeroPalette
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
