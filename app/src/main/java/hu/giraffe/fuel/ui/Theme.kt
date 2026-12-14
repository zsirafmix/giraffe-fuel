package hu.giraffe.fuel.ui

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// GIRAFFE Fuel arculat a dizájnterv alapján: grafit, acél, energiazöld, figyelem-narancs, fény.
val Graphite = Color(0xFF101418)
val GraphiteSurface = Color(0xFF1B222B)
val GraphiteCard = Color(0xFF222B36)
val Steel = Color(0xFF8FA3B8)
val Energy = Color(0xFF2EE66B)
val EnergyDark = Color(0xFF0E7A38)
val Attention = Color(0xFFFF8A1E)
val LightText = Color(0xFFF2F5F8)

private val DarkColors = darkColorScheme(
    primary = Energy,
    onPrimary = Color(0xFF06280F),
    secondary = Attention,
    onSecondary = Color(0xFF2B1500),
    background = Graphite,
    onBackground = LightText,
    surface = GraphiteSurface,
    onSurface = LightText,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = Steel,
    outline = Color(0xFF3A4656),
    error = Color(0xFFFF5A5A)
)

private val LightColors = lightColorScheme(
    primary = EnergyDark,
    onPrimary = Color.White,
    secondary = Color(0xFFD96A00),
    onSecondary = Color.White,
    background = Color(0xFFF4F7F5),
    onBackground = Color(0xFF14201A),
    surface = Color.White,
    onSurface = Color(0xFF14201A),
    surfaceVariant = Color(0xFFE3EBE6),
    onSurfaceVariant = Color(0xFF4A5A52),
    outline = Color(0xFFB9C6BE),
    error = Color(0xFFC62828)
)

private val AppTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 52.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 26.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun GiraffeFuelTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
