package cool.swise.zyvralis.design.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Air design tokens, the single source for colour, type, radius and spacing.
 *
 * Values follow DESIGN.md (Air): a cool air mesh, near-opaque white content
 * cards with a lit rim, glass reserved for controls, ink and titanium type,
 * and one jade signal for positive data.
 */
object AirTokens {

    data class Palette(
        val air: Color,
        val airIce: Color,
        val airSilver: Color,
        val airMint: Color,
        val surface: Color,
        val surfaceSolid: Color,
        val tile: Color,
        val ink: Color,
        val ink2: Color,
        val ink3: Color,
        val hairline: Color,
        val outline: Color,
        val rimTop: Color,
        val rimBottom: Color,
        val jade: Color,
        val jadeWash: Color,
        val ember: Color,
        val glass: Color,
        val glassSolid: Color,
        val onInk: Color,
        val shadow: Color
    )

    val Light = Palette(
        air = Color(0xFFF3F4F6),
        airIce = Color(0xFFE4ECF4),
        airSilver = Color(0xFFF1EEEA),
        airMint = Color(0xFFE3F0EA),
        surface = Color.White.copy(alpha = 0.90f),
        surfaceSolid = Color(0xFFFBFBFC),
        tile = Color(0xFFF4F4F6),
        ink = Color(0xFF111114),
        ink2 = Color(0xFF63636A),
        ink3 = Color(0xFF9C9CA3),
        hairline = Color(0xFF111114).copy(alpha = 0.07f),
        outline = Color(0xFF111114).copy(alpha = 0.18f),
        rimTop = Color.White.copy(alpha = 0.90f),
        rimBottom = Color.White.copy(alpha = 0.20f),
        jade = Color(0xFF1A9E6F),
        jadeWash = Color(0xFF1A9E6F).copy(alpha = 0.11f),
        ember = Color(0xFFD9480F),
        glass = Color.White.copy(alpha = 0.62f),
        glassSolid = Color(0xFFFAFAFB),
        onInk = Color.White,
        shadow = Color(0xFF111114).copy(alpha = 0.05f)
    )

    val Dark = Palette(
        air = Color(0xFF0B0B0E),
        airIce = Color(0xFF10161C),
        airSilver = Color(0xFF141210),
        airMint = Color(0xFF0D1612),
        surface = Color(0xFF1C1C20).copy(alpha = 0.94f),
        surfaceSolid = Color(0xFF1A1A1E),
        tile = Color(0xFF26262B),
        ink = Color(0xFFF5F5F7),
        ink2 = Color(0xFF9C9CA3),
        ink3 = Color(0xFF6E6E76),
        hairline = Color.White.copy(alpha = 0.08f),
        outline = Color.White.copy(alpha = 0.18f),
        rimTop = Color.White.copy(alpha = 0.16f),
        rimBottom = Color.White.copy(alpha = 0.03f),
        jade = Color(0xFF45C08F),
        jadeWash = Color(0xFF45C08F).copy(alpha = 0.14f),
        ember = Color(0xFFFF7A45),
        glass = Color(0xFF2C2C30).copy(alpha = 0.60f),
        glassSolid = Color(0xFF26262A),
        onInk = Color(0xFF0B0B0E),
        shadow = Color.Transparent
    )

    /** Corners: ribbon 8, inner tile 12, tile 16, panel 26, hero 28. */
    object Radius {
        val ribbon = 8.dp
        val inner = 12.dp
        val tile = 16.dp
        val panel = 26.dp
        val hero = 28.dp
        val iconWell = 10.dp
    }

    object Space {
        val heroPage = 20.dp
        val page = 16.dp
        val panelGap = 12.dp
        val sectionGap = 28.dp
        val relatedGap = 12.dp
        val panelPad = 16.dp
        val heroPad = 20.dp
        val row = 54.dp
        val rowTwoLine = 66.dp
        val tabBar = 62.dp
        val toolbar = 44.dp
        val button = 50.dp

        /** Compact gap inside a group: icon → text, chips in a row, stacked rows. */
        val inlineGap = 8.dp

        /** Gap between a leading glyph and the label it belongs to. */
        val iconGap = 6.dp

        /** Vertical padding inside a compact, dense list row. */
        val rowPad = 10.dp

        /** Vertical gap between two blocks inside one panel, e.g. header → chart. */
        val panelInnerGap = 10.dp

        /** Bottom inset that keeps scroll content clear of the floating tab bar. */
        val floatingBarInset = 100.dp
    }

    object Type {
        val heroFigure = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 56.sp,
            lineHeight = 60.sp,
            letterSpacing = (-1.5).sp
        )
        val heroUnit = TextStyle(
            fontWeight = FontWeight.Medium,
            fontSize = 24.sp,
            lineHeight = 28.sp
        )
        val panelFigure = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 44.sp,
            lineHeight = 48.sp,
            letterSpacing = (-1.1).sp
        )
        val tileFigure = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 28.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.5).sp
        )
        val largeTitle = TextStyle(
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 38.sp
        )
        val keyWord = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 24.sp,
            lineHeight = 29.sp,
            letterSpacing = (-0.4).sp
        )
        val statement = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 25.sp
        )
        val cardTitle = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = 22.sp
        )
        val rowTitle = TextStyle(
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 22.sp
        )
        val rowTitleStrong = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp
        )
        val rowValue = TextStyle(
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 20.sp
        )
        val label = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 20.sp
        )
        val note = TextStyle(
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 20.sp
        )
        val eyebrow = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 20.sp
        )

        /** Toolbar and context pill label. */
        val toolbarPill = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 21.sp
        )
        val caption = TextStyle(
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        val stampLabel = TextStyle(
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        val stampValue = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = 22.sp
        )
        val tabLabel = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            lineHeight = 12.sp
        )
    }
}
