package com.example.ui.theme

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
import com.example.R

val DisplayFontFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Bold))
val BodyFontFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val MonoFontFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Medium))

object BrandColors {
    val Slate950 = Color(0xFF090D16)
    val Slate900 = Color(0xFF0F172A)
    val Slate800 = Color(0xFF1E293B)
    val Slate600 = Color(0xFF475569)
    val Slate400 = Color(0xFF94A3B8)
    val Slate100 = Color(0xFFF1F5F9)
    val BorderLight = Color(0xFFE2E8F0)

    val PurpleSafety = Color(0xFF7C3AED)
    val PurpleSafetyDark = Color(0xFF4C1D95)
    val PurpleSafetySoft = Color(0xFFF3E8FF)

    val TealSafe = Color(0xFF0D9488)
    val TealSafeDark = Color(0xFF065F46)

    val SemVerdeBg = Color(0xFFDCFCE7)
    val SemVerdeTx = Color(0xFF166534)
    val SemVerdeBd = Color(0xFF22C55E)

    val SemNaranjaBg = Color(0xFFFEF3C7)
    val SemNaranjaTx = Color(0xFF9A3412)
    val SemNaranjaBd = Color(0xFFF59E0B)

    val SemRojoBg = Color(0xFFFEE2E2)
    val SemRojoTx = Color(0xFF991B1B)
    val SemRojoBd = Color(0xFFEF4444)
}

private val LightColors = lightColorScheme(
    primary = BrandColors.PurpleSafety,
    onPrimary = Color.White,
    primaryContainer = BrandColors.PurpleSafetySoft,
    onPrimaryContainer = BrandColors.PurpleSafetyDark,
    secondary = BrandColors.TealSafe,
    onSecondary = Color.White,
    background = BrandColors.Slate100,
    onBackground = BrandColors.Slate900,
    surface = Color.White,
    onSurface = BrandColors.Slate900,
    surfaceVariant = Color(0xFFF8FAFC),
    onSurfaceVariant = BrandColors.Slate600,
    outline = BrandColors.BorderLight,
    error = BrandColors.SemRojoBd,
    onError = Color.White
)

val AppTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = MonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

@Composable
fun BideLagunTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = AppTypography,
        content = content
    )
}
