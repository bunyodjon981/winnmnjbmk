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
    primary = ForestEmerald,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EDE1),
    onPrimaryContainer = Color(0xFF0C3827),
    secondary = TerracottaRed,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6DCD7),
    onSecondaryContainer = Color(0xFF54180F),
    tertiary = BrushedBrass,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF7E9CE),
    onTertiaryContainer = Color(0xFF473007),
    background = WarmIvory,
    onBackground = TextPrimaryLight,
    surface = WarmIvory,
    onSurface = TextPrimaryLight,
    surfaceVariant = ToastedParchment,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color(0xFFFFFDFA),
    surfaceContainerLow = ToastedParchment,
    surfaceContainer = WarmLinen,
    surfaceContainerHigh = Color(0xFFDFD2C3),
    outline = SoftStone,
    outlineVariant = Color(0xFFE5DACD)
)

private val DarkColors = darkColorScheme(
    primary = SageLeaf,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF154734),
    onPrimaryContainer = Color(0xFFC5EBDA),
    secondary = Color(0xFFD45B49),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF5C2118),
    onSecondaryContainer = Color(0xFFFADAD4),
    tertiary = WarmAmber,
    onTertiary = EspressoWalnut,
    tertiaryContainer = Color(0xFF4D3710),
    onTertiaryContainer = Color(0xFFFBE5B8),
    background = SurfaceDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceContainerDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = Color(0xFF140E0B),
    surfaceContainerLow = SurfaceContainerDark,
    surfaceContainer = SurfaceElevatedDark,
    surfaceContainerHigh = Color(0xFF3E2E24),
    outline = Color(0xFF544338),
    outlineVariant = Color(0xFF3B2E26)
)

val ArenaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = ArenaShapes,
        content = content
    )
}
