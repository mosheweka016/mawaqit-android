package com.mstudio.mawaqit.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.R

data class MqColors(
    val bg: Color,
    val bg2: Color,
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val border: Color,
    val borderStrong: Color,
    val textPri: Color,
    val textSec: Color,
    val textTer: Color,
    val gold: Color,
    val goldLight: Color,
    val green: Color,
    val red: Color,
    val isDark: Boolean
)

private val darkColors = MqColors(
    bg = Color(0xFF070B11),
    bg2 = Color(0xFF0A0F17),
    surface = Color(0xFF101823),
    surface2 = Color(0xFF16202D),
    surface3 = Color(0xFF1C2836),
    border = Color(0x13FFFFFF),
    borderStrong = Color(0x24FFFFFF),
    textPri = Color(0xFFEEF3F8),
    textSec = Color(0xFF95A3B4),
    textTer = Color(0xFF61707F),
    gold = Color(0xFFD9B76C),
    goldLight = Color(0xFFF0D79C),
    green = Color(0xFF2E9E7E),
    red = Color(0xFFE4695F),
    isDark = true
)

private val lightColors = MqColors(
    bg = Color(0xFFF6F3EC),
    bg2 = Color(0xFFF1EDE4),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFFBF8F2),
    surface3 = Color(0xFFF4F0E7),
    border = Color(0x1410201B),
    borderStrong = Color(0x2910201B),
    textPri = Color(0xFF0D1B17),
    textSec = Color(0xFF5C6B65),
    textTer = Color(0xFF8C9791),
    gold = Color(0xFF8A6A22),
    goldLight = Color(0xFF6E5316),
    green = Color(0xFF0E5C4A),
    red = Color(0xFFB23B32),
    isDark = false
)

val LocalMqColors: ProvidableCompositionLocal<MqColors> = staticCompositionLocalOf { darkColors }

val PlexFamily: FontFamily = FontFamily(
    Font(R.font.plex_light, FontWeight.Light),
    Font(R.font.plex_regular, FontWeight.Normal),
    Font(R.font.plex_medium, FontWeight.Medium),
    Font(R.font.plex_semibold, FontWeight.SemiBold),
    Font(R.font.plex_bold, FontWeight.Bold)
)

/**
 * Scheherazade New (SIL, OFL): drawn for the Uthmani text, and its waqf marks render as the small
 * marks they are. Amiri draws U+06DB as a cluster that reads like a word, so the mushaf page uses
 * this font while the rest of the app keeps Amiri.
 */
val MushafFamily: FontFamily = FontFamily(
    Font(R.font.scheherazade_regular, FontWeight.Normal)
)

val AmiriFamily: FontFamily = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)

object MqType {
    val hero = TextStyle(fontFamily = PlexFamily, fontWeight = FontWeight.Bold, fontSize = 33.sp, lineHeight = 41.sp, textDirection = TextDirection.Rtl)
    val screenTitle = TextStyle(fontFamily = PlexFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 34.sp, textDirection = TextDirection.Rtl)
    val ringNumber = TextStyle(fontFamily = PlexFamily, fontWeight = FontWeight.Bold, fontSize = 27.sp, lineHeight = 32.sp, textDirection = TextDirection.Ltr)
    val verse = TextStyle(fontFamily = AmiriFamily, fontWeight = FontWeight.Normal, fontSize = 23.sp, lineHeight = 47.sp, textDirection = TextDirection.Rtl)
    val section = TextStyle(fontFamily = PlexFamily, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 27.sp, textDirection = TextDirection.Rtl)
    val cardTitle = TextStyle(fontFamily = PlexFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 23.sp, textDirection = TextDirection.Rtl)
    val body = TextStyle(fontFamily = PlexFamily, fontWeight = FontWeight.Normal, fontSize = 14.5.sp, lineHeight = 25.sp, textDirection = TextDirection.Rtl)
    val button = TextStyle(fontFamily = PlexFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.5.sp, textDirection = TextDirection.Rtl)
    val helper = TextStyle(fontFamily = PlexFamily, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 20.sp, textDirection = TextDirection.Rtl)
    val label = TextStyle(fontFamily = PlexFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, textDirection = TextDirection.Rtl)
    val tab = TextStyle(fontFamily = PlexFamily, fontWeight = FontWeight.Medium, fontSize = 10.5.sp, textDirection = TextDirection.Rtl)
}

@Composable
fun MqTheme(dark: Boolean, content: @Composable () -> Unit) {
    val base = if (dark) darkColors else lightColors
    // Ramadan: the accent turns green and the gold moves to the highlights. Only inside the
    // season, and only while the user keeps the theme on.
    val c = if (com.mstudio.mawaqit.data.Store.ramadanPalette()) {
        if (dark) base.copy(
            // Green surfaces with the gold accent kept: أخضر وذهبي.
            surface = Color(0xFF0C1B16),
            surface2 = Color(0xFF112520),
            surface3 = Color(0xFF17312A),
            bg = Color(0xFF06110D),
            bg2 = Color(0xFF08150F),
            gold = Color(0xFFE0BE72),
            goldLight = Color(0xFFF3E0B2),
            green = Color(0xFF4FB88C)
        ) else base.copy(
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFF1F7F3),
            surface3 = Color(0xFFE6F1EA),
            bg = Color(0xFFF3F7F2),
            bg2 = Color(0xFFEDF4EE),
            gold = Color(0xFF8A6A22),
            goldLight = Color(0xFF6E5316),
            green = Color(0xFF0E5C4A)
        )
    } else base
    CompositionLocalProvider(LocalMqColors provides c, content = content)
}

object MqDims {
    val margin = 20.dp
    val gap = 12.dp
    val cardPad = 16.dp
    val cardRadius = 24.dp
    val sheetRadius = 28.dp
    val btnHeight = 52.dp
    val btnRadius = 16.dp
    val rowMin = 56.dp
    val tabBarHeight = 86.dp
    val statusBar = 54.dp
}
