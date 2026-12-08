package cool.swise.zyvralis.design.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Native design tokens, the single source for colour, type, radius and spacing.
 *
 * Values follow DESIGN.md (Native): warm canvas with a cool mist and one warm
 * glow, frosted glass panels with large corners, the system font, one amber
 * tint and medium-weight figures with grey units.
 */
object NativeTokens {

    data class Palette(
        val canvas: Color,
        val well: Color,
        val hairline: Color,
        val ink: Color,
        val ink2: Color,
        val ink3: Color,
        val tint: Color,
        val glow: Color,
        val mist: Color,
        val glass: Color,
        val glassClear: Color,
        val glassSolid: Color,
        val glassClearSolid: Color,
        val rim: Color,
        val shadow: Color,
        val error: Color,
        val success: Color
    )

    val Light = Palette(
        canvas = Color(0xFFF6F6F4),
        well = Color(0xFFECECE9),
        hairline = Color(0xFFDCDCD8),
        ink = Color(0xFF111113),
        ink2 = Color(0xFF6E6E73),
        ink3 = Color(0xFFB4B4B9),
        tint = Color(0xFFB4791F),
        glow = Color(0xFFF2C97A),
        mist = Color(0xFFDCE5EB),
        glass = Color.White.copy(alpha = 0.72f),
        glassClear = Color.White.copy(alpha = 0.50f),
        glassSolid = Color(0xFFFBFBFA),
        glassClearSolid = Color(0xFFF8F8F7),
        rim = Color.White,
        shadow = Color(0xFF111113).copy(alpha = 0.10f),
        error = Color(0xFFC2452D),
        success = Color(0xFF3F7D58)
    )

    val Dark = Palette(
        canvas = Color(0xFF0B0B0D),
        well = Color(0xFF2A2A2E),
        hairline = Color(0xFF303034),
        ink = Color(0xFFF5F5F7),
        ink2 = Color(0xFF98989F),
        ink3 = Color(0xFF4A4A50),
        tint = Color(0xFFE9B45C),
        glow = Color(0xFFF3CB84),
        mist = Color(0xFF141A20),
        glass = Color(0xFF2C2C30).copy(alpha = 0.60f),
        glassClear = Color(0xFF2C2C30).copy(alpha = 0.40f),
        glassSolid = Color(0xFF26262A),
        glassClearSolid = Color(0xFF202024),
        rim = Color.White.copy(alpha = 0.18f),
        shadow = Color.Transparent,
        error = Color(0xFFE0694F),
        success = Color(0xFF7FB08F)
    )

    /** Corners: ribbon 8, tile 24, panel 26, hero 28; capsules use percent 50. */
    object Radius {
        val ribbon = 8.dp
        val tile = 24.dp
        val panel = 26.dp
        val hero = 28.dp
    }

    object Space {
        val heroPage = 20.dp
        val page = 16.dp
        val panelGap = 14.dp
        val relatedGap = 12.dp
        val panelPad = 18.dp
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
            fontWeight = FontWeight.Medium,
            fontSize = 96.sp,
            lineHeight = 101.sp,
            letterSpacing = (-2.4).sp
        )
        val heroUnit = TextStyle(
            fontWeight = FontWeight.Medium,
            fontSize = 38.sp,
            lineHeight = 40.sp
        )
        val panelFigure = TextStyle(
            fontWeight = FontWeight.Medium,
            fontSize = 64.sp,
            lineHeight = 67.sp,
            letterSpacing = (-1.6).sp
        )
        val tileFigure = TextStyle(
            fontWeight = FontWeight.Medium,
            fontSize = 36.sp,
            lineHeight = 38.sp,
            letterSpacing = (-0.9).sp
        )
        val largeTitle = TextStyle(
            fontWeight = FontWeight.Bold,
            fontSize = 34.sp,
            lineHeight = 41.sp
        )
        val keyWord = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 26.sp,
            lineHeight = 31.sp,
            letterSpacing = (-0.4).sp
        )
        val statement = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 25.sp
        )
        val eyebrow = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = 22.sp
        )
        val rowTitle = TextStyle(
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            lineHeight = 22.sp
        )
        val rowTitleStrong = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = 22.sp
        )
        val rowValue = TextStyle(
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            lineHeight = 22.sp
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

        /** Toolbar and context pill label: DESIGN.md "Toolbar pill" 16pt/600. */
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
