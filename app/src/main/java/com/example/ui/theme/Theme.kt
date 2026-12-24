package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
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

private val DarkColors = darkColorScheme(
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
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = GiftyTypography,
        shapes = GiftyShapes,
        content = content
    )
}
