package com.cleanesia.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cleanesia.R

// warna brand
val Brand50 = Color(0xFFE6FBF9) // khusus chip dan lingkaran
val Brand100 = Color(0xFFC7F5F1)
val Brand500 = Color(0xFF00CDBE) // warna utama
val Brand700 = Color(0xFF00897F)
val Brand900 = Color(0xFF04554F)

// warna netral
val Background = Color(0xFFFFFFFF)
val Surface = Color(0xFFFFFFFF)
val Ink900 = Color(0xFF0C2C2A) // teks utama
val Ink600 = Color(0xFF4C625F)
val Line = Color(0xFFE2ECEB)

val Success = Color(0xFF12A150)
val Danger = Color(0xFFD93A3F)

// urut dari level 1 sangat rendah sampai level 5 sangat tinggi, jadi indeksnya level - 1
val SeverityColors = listOf(
    Color(0xFF12A150),
    Color(0xFF6C8C28),
    Color(0xFFC77700),
    Color(0xFFD0581F),
    Color(0xFFD93A3F),
)

// warna kotak peta yang laporan terakhirnya sudah basi
val Unmonitored = Color(0xFF9AA8A5)

val Poppins = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
)

// gaya yang ada di desain ditulis lengkap, sisanya cukup diganti font-nya ke Poppins
private val Default = Typography()
val Typography = Typography(
    displayLarge = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 33.6.sp),
    displayMedium = Default.displayMedium.copy(fontFamily = Poppins),
    displaySmall = Default.displaySmall.copy(fontFamily = Poppins),
    headlineLarge = Default.headlineLarge.copy(fontFamily = Poppins),
    headlineMedium = Default.headlineMedium.copy(fontFamily = Poppins),
    headlineSmall = Default.headlineSmall.copy(fontFamily = Poppins),
    titleLarge = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 22.sp),
    titleSmall = Default.titleSmall.copy(fontFamily = Poppins),
    bodyLarge = Default.bodyLarge.copy(fontFamily = Poppins),
    bodyMedium = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = Default.labelLarge.copy(fontFamily = Poppins),
    labelMedium = Default.labelMedium.copy(fontFamily = Poppins),
    labelSmall = Default.labelSmall.copy(fontFamily = Poppins),
)

private val CleanesiaColorScheme = lightColorScheme(
    primary = Brand500,
    onPrimary = Color.White,
    primaryContainer = Brand100,
    onPrimaryContainer = Brand900,
    secondary = Brand700,
    onSecondary = Color.White,
    secondaryContainer = Brand100,
    onSecondaryContainer = Ink900,
    background = Background,
    onBackground = Ink900,
    surface = Surface,
    onSurface = Ink900,
    surfaceVariant = Brand50,
    onSurfaceVariant = Ink600,
    surfaceContainer = Surface,
    outline = Line,
    outlineVariant = Line,
    error = Danger,
    onError = Color.White,
)

// cuma tema terang tanpa dynamic color biar warna brand nggak berubah ikut wallpaper
@Composable
fun CleanesiaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = CleanesiaColorScheme, typography = Typography, content = content)
}
