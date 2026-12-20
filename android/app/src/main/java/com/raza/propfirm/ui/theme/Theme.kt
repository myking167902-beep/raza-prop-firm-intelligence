package com.raza.propfirm.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object RazaColors {
    val Obsidian = Color(0xFF05070D)
    val ObsidianDeep = Color(0xFF02040A)
    val Graphite = Color(0xFF0D131F)
    val GraphiteLight = Color(0xFF161E2E)
    val Electric = Color(0xFF2F7BFF)
    val ElectricSoft = Color(0xFF5C9BFF)
    val Cyan = Color(0xFF4FE3FF)
    val Gold = Color(0xFFE8C37A)
    val GoldDeep = Color(0xFFB8903F)
    val Text = Color(0xFFE9EFFA)
    val TextDim = Color(0xFF9AA8BF)
    val Green = Color(0xFF34D399)
    val Yellow = Color(0xFFF5C451)
    val Red = Color(0xFFF26D6D)
    val Grey = Color(0xFF7E8CA3)
    val Line = Color(0x1FFFFFFF)
}

val RazaTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 30.sp, letterSpacing = 1.5.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp, letterSpacing = 0.4.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, letterSpacing = 0.3.sp,
    ),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 1.4.sp),
)

private val scheme = darkColorScheme(
    primary = RazaColors.Electric,
    onPrimary = Color.White,
    secondary = RazaColors.Gold,
    tertiary = RazaColors.Cyan,
    background = RazaColors.Obsidian,
    onBackground = RazaColors.Text,
    surface = RazaColors.Graphite,
    onSurface = RazaColors.Text,
    surfaceVariant = RazaColors.GraphiteLight,
    onSurfaceVariant = RazaColors.TextDim,
    error = RazaColors.Red,
)

@Composable
fun RazaTheme(content: @Composable () -> Unit) {
    @Suppress("UNUSED_EXPRESSION")
    isSystemInDarkTheme()
    MaterialTheme(colorScheme = scheme, typography = RazaTypography, content = content)
}

fun statusColor(status: String): Color = when (status.uppercase()) {
    "GREEN", "OK" -> RazaColors.Green
    "YELLOW", "PARTIAL" -> RazaColors.Yellow
    "RED", "FAILED" -> RazaColors.Red
    else -> RazaColors.Grey
}

fun accentColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(RazaColors.Electric)
