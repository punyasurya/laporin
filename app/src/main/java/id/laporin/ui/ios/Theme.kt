package id.laporin.ui.ios

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Palet warna sistem gaya Apple (Human Interface Guidelines). */
@Immutable
data class IosColors(
    val background: Color,      // systemGroupedBackground
    val cell: Color,            // secondarySystemGroupedBackground
    val fill: Color,            // tertiarySystemFill (track segmented, field)
    val label: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color,
    val separator: Color,
    val blue: Color,
    val red: Color,
    val green: Color,
    val orange: Color,
    val barBackground: Color,
)

private val Light = IosColors(
    background = Color(0xFFF2F2F7),
    cell = Color(0xFFFFFFFF),
    fill = Color(0x1F767680),
    label = Color(0xFF000000),
    secondaryLabel = Color(0x993C3C43),
    tertiaryLabel = Color(0x4D3C3C43),
    separator = Color(0x4A3C3C43),
    blue = Color(0xFF007AFF),
    red = Color(0xFFFF3B30),
    green = Color(0xFF34C759),
    orange = Color(0xFFFF9500),
    barBackground = Color(0xF2F9F9F9),
)

private val Dark = IosColors(
    background = Color(0xFF000000),
    cell = Color(0xFF1C1C1E),
    fill = Color(0x3D767680),
    label = Color(0xFFFFFFFF),
    secondaryLabel = Color(0x99EBEBF5),
    tertiaryLabel = Color(0x4DEBEBF5),
    separator = Color(0x99545458),
    blue = Color(0xFF0A84FF),
    red = Color(0xFFFF453A),
    green = Color(0xFF30D158),
    orange = Color(0xFFFF9F0A),
    barBackground = Color(0xF21D1D1D),
)

/** Skala tipografi iOS (Dynamic Type ukuran default). */
object IosType {
    val largeTitle = TextStyle(fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp)
    val title2 = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
    val title3 = TextStyle(fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold)
    val headline = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp)
    val body = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = (-0.4).sp)
    val callout = TextStyle(fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = (-0.3).sp)
    val subhead = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = (-0.2).sp)
    val footnote = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = (-0.1).sp)
    val caption = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
    val tab = TextStyle(fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Medium)
}

val LocalIos = staticCompositionLocalOf { Light }

object Ios {
    val colors: IosColors @Composable get() = LocalIos.current
}

@Composable
fun IosTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val c = if (dark) Dark else Light
    val material = if (dark) darkColorScheme(
        primary = c.blue, background = c.background, surface = c.cell, onSurface = c.label,
        surfaceContainerHigh = c.cell, error = c.red,
    ) else lightColorScheme(
        primary = c.blue, background = c.background, surface = c.cell, onSurface = c.label,
        surfaceContainerHigh = c.cell, error = c.red,
    )
    CompositionLocalProvider(LocalIos provides c) {
        MaterialTheme(colorScheme = material, content = content)
    }
}
