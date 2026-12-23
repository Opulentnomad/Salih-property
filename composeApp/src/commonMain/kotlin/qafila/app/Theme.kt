package qafila.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import qafila.app.res.Res
import qafila.app.res.plex_bold
import qafila.app.res.plex_regular
import qafila.app.res.plex_semibold
import qafila.app.res.ruqaa_bold
import qafila.app.res.ruqaa_regular

/**
 * Palette: "coffee & brass" dark theme tuned for handheld LCDs and long sessions.
 * Price indicators never rely on colour alone (arrows + shapes; teal/amber are colour-blind safe).
 */
object Pal {
    val bg = Color(0xFF15110C)
    val bg2 = Color(0xFF1E1812)
    val panel = Color(0xFF2A2119)
    val panelHi = Color(0xFF3A2E22)
    val line = Color(0xFF5A4630)
    val brass = Color(0xFFD9A441)
    val brassDim = Color(0xFF9C7631)
    val sand = Color(0xFFE9D3A6)
    val text = Color(0xFFF3E7D1)
    val textDim = Color(0xFFBFAE8F)
    val textFaint = Color(0xFF8C7C62)
    val cheap = Color(0xFF52B7C4)     // teal: good price to buy
    val dear = Color(0xFFF2A541)      // amber: good price to sell
    val bad = Color(0xFFE0745A)
    val good = Color(0xFF8FC46A)
    val water = Color(0xFF6BB5E8)
    val food = Color(0xFFD8B25A)
    val morale = Color(0xFFE8A0C0)
    val focus = Color(0xFFFFE08A)
    val night = Color(0xFF1B2340)
    val sea = Color(0xFF2F5D7C)
    val seaDeep = Color(0xFF214559)
}

class Fonts(val ui: FontFamily, val display: FontFamily)

val LocalFonts = staticCompositionLocalOf { Fonts(FontFamily.Default, FontFamily.Default) }
val LocalTextScale = compositionLocalOf { 1f }

@Composable
fun loadFonts(): Fonts {
    val ui = FontFamily(
        Font(Res.font.plex_regular, FontWeight.Normal),
        Font(Res.font.plex_semibold, FontWeight.SemiBold),
        Font(Res.font.plex_bold, FontWeight.Bold),
    )
    val display = FontFamily(
        Font(Res.font.ruqaa_regular, FontWeight.Normal),
        Font(Res.font.ruqaa_bold, FontWeight.Bold),
    )
    return Fonts(ui, display)
}

object Type {
    @Composable fun body(size: Float = 15f, weight: FontWeight = FontWeight.Normal, color: Color = Pal.text) =
        TextStyle(fontFamily = LocalFonts.current.ui, fontSize = scaled(size), fontWeight = weight, color = color, lineHeight = scaled(size * 1.55f))
    @Composable fun label(size: Float = 13f, color: Color = Pal.textDim) =
        TextStyle(fontFamily = LocalFonts.current.ui, fontSize = scaled(size), fontWeight = FontWeight.SemiBold, color = color, lineHeight = scaled(size * 1.35f))
    @Composable fun title(size: Float = 24f, color: Color = Pal.brass) =
        TextStyle(fontFamily = LocalFonts.current.display, fontSize = scaled(size), fontWeight = FontWeight.Bold, color = color, lineHeight = scaled(size * 1.3f))
    @Composable fun num(size: Float = 15f, color: Color = Pal.text) =
        TextStyle(fontFamily = LocalFonts.current.ui, fontSize = scaled(size), fontWeight = FontWeight.Bold, color = color)
    @Composable fun scaled(size: Float): TextUnit = (size * LocalTextScale.current).sp
}
