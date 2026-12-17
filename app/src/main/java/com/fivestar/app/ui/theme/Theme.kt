package com.fivestar.app.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Paleta boja (referentna slika "Colour Palette")
val Night = Color(0xFF0B0F05)       // pozadina
val DeepOlive = Color(0xFF151C08)   // #151C08
val Olive = Color(0xFF4C621A)       // #4C621A
val Lime = Color(0xFFA4C639)        // #A4C639 – glavna (akcent) boja
val NeonLime = Color(0xFFC6F04A)    // jači akcenat za aktivne elemente
val SoftLime = Color(0xFFD8EB8A)    // #D8EB8A
val Cream = Color(0xFFF5F9DC)       // #F5F9DC – tekst
val Muted = Color(0xFF9AA08A)
val Glass = Color(0x14FFFFFF)
val GlassBorder = Color(0x33FFFFFF)
val Danger = Color(0xFFFF6B5E)
val Water = Color(0xFF5FD3A4)

private val colors = darkColorScheme(
    primary = Lime,
    onPrimary = DeepOlive,
    primaryContainer = Olive,
    onPrimaryContainer = Cream,
    secondary = SoftLime,
    onSecondary = DeepOlive,
    background = Night,
    onBackground = Cream,
    surface = DeepOlive,
    onSurface = Cream,
    surfaceVariant = Color(0xFF1E2612),
    onSurfaceVariant = Muted,
    outline = GlassBorder,
    error = Danger,
)

// Helvetica Neue (sa reference) nije besplatan font; koristimo sistemski Sans-Serif
// koji je vizuelno sličan. Može se zameniti dodavanjem .ttf fajla u res/font.
private val Sans = FontFamily.SansSerif

private val typography = Typography(
    displayLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 56.sp, letterSpacing = (-1.5).sp),
    displayMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 40.sp, letterSpacing = (-1).sp),
    headlineLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 26.sp),
    titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.8.sp),
)

@Composable
fun FiveStarTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography) {
        // Podrazumevana boja teksta i ikonica (i van Scaffold-a, npr. na uvodnim ekranima)
        CompositionLocalProvider(LocalContentColor provides Cream, content = content)
    }
}
