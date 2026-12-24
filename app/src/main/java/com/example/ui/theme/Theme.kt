package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.ColorPalette

private val BerryLight = lightColorScheme(
    primary = BerryPlum,
    onPrimary = Color.White,
    primaryContainer = BlushMist,
    onPrimaryContainer = OnBlushMist,
    secondary = CoralRose,
    onSecondary = Color.White,
    secondaryContainer = RosePetal,
    onSecondaryContainer = OnRosePetal,
    tertiary = BotanicalSage,
    onTertiary = Color.White,
    tertiaryContainer = SageWash,
    onTertiaryContainer = OnSageWash,
    background = WarmIvory,
    onBackground = InkPlum,
    surface = WarmIvory,
    onSurface = InkPlum,
    surfaceVariant = SoftRoseHigh,
    onSurfaceVariant = MutedPlum,
    surfaceContainerLowest = SurfaceWhite,
    surfaceContainerLow = SoftRoseCard,
    surfaceContainer = BlushMist,
    surfaceContainerHigh = SoftRoseHigh,
    surfaceContainerHighest = SoftRoseHighest,
    outline = OutlineBlush,
    outlineVariant = OutlineHairline,
    error = ErrorBerry,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410002),
)

private val BerryDark = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = OnDarkPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = OnDarkPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = Color(0xFF421C24),
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = Color(0xFFFFDADE),
    tertiary = DarkTertiary,
    onTertiary = Color(0xFF143424),
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = Color(0xFFD6EEDE),
    background = DarkCanvas,
    onBackground = DarkText,
    surface = DarkCanvas,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = Color(0xFF120C0F),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = Color(0xFF271B20),
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

private val SageLight = lightColorScheme(
    primary = Color(0xFF2E5C48),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9EDE2),
    onPrimaryContainer = Color(0xFF102A1E),
    secondary = Color(0xFFA87E45),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6E8D2),
    onSecondaryContainer = Color(0xFF39260C),
    tertiary = Color(0xFF6D4C5D),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF3E2EA),
    onTertiaryContainer = Color(0xFF2D1723),
    background = Color(0xFFF7FAF6),
    onBackground = Color(0xFF18241E),
    surface = Color(0xFFF7FAF6),
    onSurface = Color(0xFF18241E),
    surfaceVariant = Color(0xFFE6EEE8),
    onSurfaceVariant = Color(0xFF4B5D53),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F5F0),
    surfaceContainer = Color(0xFFE8F0EA),
    surfaceContainerHigh = Color(0xFFDFEAE2),
    surfaceContainerHighest = Color(0xFFD5E3D9),
    outline = Color(0xFFB7C9BD),
    outlineVariant = Color(0xFFD8E3DB),
)

private val SageDark = darkColorScheme(
    primary = Color(0xFF9ED4B6),
    onPrimary = Color(0xFF0E3826),
    primaryContainer = Color(0xFF1F4A38),
    onPrimaryContainer = Color(0xFFD4F2E1),
    secondary = Color(0xFFE3C18D),
    onSecondary = Color(0xFF3E2B10),
    secondaryContainer = Color(0xFF563F1F),
    onSecondaryContainer = Color(0xFFFFE5BE),
    tertiary = Color(0xFFDFB6C9),
    onTertiary = Color(0xFF3E2030),
    tertiaryContainer = Color(0xFF563245),
    onTertiaryContainer = Color(0xFFFBDCE9),
    background = Color(0xFF0F1613),
    onBackground = Color(0xFFEBF2ED),
    surface = Color(0xFF0F1613),
    onSurface = Color(0xFFEBF2ED),
    surfaceVariant = Color(0xFF1F2B25),
    onSurfaceVariant = Color(0xFFB4C5BB),
    surfaceContainerLowest = Color(0xFF0B110E),
    surfaceContainerLow = Color(0xFF151E1A),
    surfaceContainer = Color(0xFF1A2520),
    surfaceContainerHigh = Color(0xFF212E28),
    surfaceContainerHighest = Color(0xFF2B3A32),
    outline = Color(0xFF485A50),
    outlineVariant = Color(0xFF2F3E36),
)

private val MidnightLight = lightColorScheme(
    primary = Color(0xFF22335C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE5F8),
    onPrimaryContainer = Color(0xFF0F1B38),
    secondary = Color(0xFFB5893D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF8E8C8),
    onSecondaryContainer = Color(0xFF3A2706),
    tertiary = Color(0xFF5A6B8C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE2E8F5),
    onTertiaryContainer = Color(0xFF1C273D),
    background = Color(0xFFF8F9FC),
    onBackground = Color(0xFF141B2D),
    surface = Color(0xFFF8F9FC),
    onSurface = Color(0xFF141B2D),
    surfaceVariant = Color(0xFFE7ECF5),
    onSurfaceVariant = Color(0xFF4D5870),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF1F4FA),
    surfaceContainer = Color(0xFFEAF0F8),
    surfaceContainerHigh = Color(0xFFE1E8F3),
    surfaceContainerHighest = Color(0xFFD6E0EE),
    outline = Color(0xFFB8C3D6),
    outlineVariant = Color(0xFFDCE3EE),
)

private val MidnightDark = darkColorScheme(
    primary = Color(0xFFE8C882),
    onPrimary = Color(0xFF2C2004),
    primaryContainer = Color(0xFF34456E),
    onPrimaryContainer = Color(0xFFE6ECFF),
    secondary = Color(0xFFABC0F0),
    onSecondary = Color(0xFF142347),
    secondaryContainer = Color(0xFF26385E),
    onSecondaryContainer = Color(0xFFDDE6FF),
    tertiary = Color(0xFFC5D5F2),
    onTertiary = Color(0xFF202D46),
    tertiaryContainer = Color(0xFF334361),
    onTertiaryContainer = Color(0xFFE1EBFF),
    background = Color(0xFF0D1220),
    onBackground = Color(0xFFEDF1FA),
    surface = Color(0xFF0D1220),
    onSurface = Color(0xFFEDF1FA),
    surfaceVariant = Color(0xFF1C2438),
    onSurfaceVariant = Color(0xFFB5C0D9),
    surfaceContainerLowest = Color(0xFF090D18),
    surfaceContainerLow = Color(0xFF13192B),
    surfaceContainer = Color(0xFF192136),
    surfaceContainerHigh = Color(0xFF202A42),
    surfaceContainerHighest = Color(0xFF293552),
    outline = Color(0xFF485573),
    outlineVariant = Color(0xFF2E3852),
)

private val LavenderLight = lightColorScheme(
    primary = Color(0xFF5D3A78),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEEE0FA),
    onPrimaryContainer = Color(0xFF29103E),
    secondary = Color(0xFF9F5B84),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF9E0EE),
    onSecondaryContainer = Color(0xFF3D172E),
    tertiary = Color(0xFF4A6E7A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCEEF2),
    onTertiaryContainer = Color(0xFF14313A),
    background = Color(0xFFFCF8FE),
    onBackground = Color(0xFF23182B),
    surface = Color(0xFFFCF8FE),
    onSurface = Color(0xFF23182B),
    surfaceVariant = Color(0xFFF0E7F7),
    onSurfaceVariant = Color(0xFF5D4D69),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F0FC),
    surfaceContainer = Color(0xFFF1E8F8),
    surfaceContainerHigh = Color(0xFFE9DCF3),
    surfaceContainerHighest = Color(0xFFE0CFED),
    outline = Color(0xFFCBB6DB),
    outlineVariant = Color(0xFFE6DAF0),
)

private val LavenderDark = darkColorScheme(
    primary = Color(0xFFDAB8F7),
    onPrimary = Color(0xFF391952),
    primaryContainer = Color(0xFF512D6E),
    onPrimaryContainer = Color(0xFFF3E2FF),
    secondary = Color(0xFFECB4D5),
    onSecondary = Color(0xFF471C36),
    secondaryContainer = Color(0xFF612F4D),
    onSecondaryContainer = Color(0xFFFFDEF1),
    tertiary = Color(0xFFA7D0DC),
    onTertiary = Color(0xFF16353E),
    tertiaryContainer = Color(0xFF2A4D58),
    onTertiaryContainer = Color(0xFFD9F1F8),
    background = Color(0xFF140F19),
    onBackground = Color(0xFFF3ECF8),
    surface = Color(0xFF140F19),
    onSurface = Color(0xFFF3ECF8),
    surfaceVariant = Color(0xFF251D2E),
    onSurfaceVariant = Color(0xFFC7B8D4),
    surfaceContainerLowest = Color(0xFF0F0B13),
    surfaceContainerLow = Color(0xFF1B1422),
    surfaceContainer = Color(0xFF221A2B),
    surfaceContainerHigh = Color(0xFF2B2135),
    surfaceContainerHighest = Color(0xFF352942),
    outline = Color(0xFF574766),
    outlineVariant = Color(0xFF3A2D46),
)

private val TerracottaLight = lightColorScheme(
    primary = Color(0xFF8C4130),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFBE1D8),
    onPrimaryContainer = Color(0xFF3A120A),
    secondary = Color(0xFFB3803D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF7EAD4),
    onSecondaryContainer = Color(0xFF3A2609),
    tertiary = Color(0xFF4F6B5B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDFEEE5),
    onTertiaryContainer = Color(0xFF183124),
    background = Color(0xFFFFF8F3),
    onBackground = Color(0xFF2A1B16),
    surface = Color(0xFFFFF8F3),
    onSurface = Color(0xFF2A1B16),
    surfaceVariant = Color(0xFFF5E6DE),
    onSurfaceVariant = Color(0xFF6B5046),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFDF1EA),
    surfaceContainer = Color(0xFFF8E8DF),
    surfaceContainerHigh = Color(0xFFF2DDD3),
    surfaceContainerHighest = Color(0xFFEAD1C5),
    outline = Color(0xFFD6B9AC),
    outlineVariant = Color(0xFFECDBD3),
)

private val TerracottaDark = darkColorScheme(
    primary = Color(0xFFF5B5A1),
    onPrimary = Color(0xFF4C1C10),
    primaryContainer = Color(0xFF6B2E20),
    onPrimaryContainer = Color(0xFFFFDDD2),
    secondary = Color(0xFFE7C186),
    onSecondary = Color(0xFF402B09),
    secondaryContainer = Color(0xFF5A3F16),
    onSecondaryContainer = Color(0xFFFFE5BC),
    tertiary = Color(0xFFA8CEB8),
    onTertiary = Color(0xFF163526),
    tertiaryContainer = Color(0xFF2C4D3B),
    onTertiaryContainer = Color(0xFFD9F2E3),
    background = Color(0xFF18110E),
    onBackground = Color(0xFFF7EDE8),
    surface = Color(0xFF18110E),
    onSurface = Color(0xFFF7EDE8),
    surfaceVariant = Color(0xFF2B201B),
    onSurfaceVariant = Color(0xFFD0B8AE),
    surfaceContainerLowest = Color(0xFF120C0A),
    surfaceContainerLow = Color(0xFF201714),
    surfaceContainer = Color(0xFF271D19),
    surfaceContainerHigh = Color(0xFF31241F),
    surfaceContainerHighest = Color(0xFF3C2C26),
    outline = Color(0xFF614C43),
    outlineVariant = Color(0xFF40312B),
)

fun palettePreviewSwatches(palette: ColorPalette): Pair<Color, Color> = when (palette) {
    ColorPalette.BERRY_BLUSH -> BerryPlum to Color(0xFFF4B6C7)
    ColorPalette.SAGE_ATELIER -> Color(0xFF2E5C48) to Color(0xFFC79A5A)
    ColorPalette.MIDNIGHT_GOLD -> Color(0xFF22335C) to Color(0xFFE8C882)
    ColorPalette.LAVENDER_SILK -> Color(0xFF5D3A78) to Color(0xFFECB4D5)
    ColorPalette.TERRACOTTA_ROSE -> Color(0xFF8C4130) to Color(0xFFE7C186)
}

private fun schemeFor(palette: ColorPalette, darkTheme: Boolean): ColorScheme = when (palette) {
    ColorPalette.BERRY_BLUSH -> if (darkTheme) BerryDark else BerryLight
    ColorPalette.SAGE_ATELIER -> if (darkTheme) SageDark else SageLight
    ColorPalette.MIDNIGHT_GOLD -> if (darkTheme) MidnightDark else MidnightLight
    ColorPalette.LAVENDER_SILK -> if (darkTheme) LavenderDark else LavenderLight
    ColorPalette.TERRACOTTA_ROSE -> if (darkTheme) TerracottaDark else TerracottaLight
}

val GiftyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun GiftyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorPalette: ColorPalette = ColorPalette.BERRY_BLUSH,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = schemeFor(colorPalette, darkTheme),
        typography = GiftyTypography,
        shapes = GiftyShapes,
        content = content
    )
}
