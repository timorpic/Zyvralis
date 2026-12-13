package cool.swise.zyvralis

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import cool.swise.zyvralis.design.theme.AirTokens
import org.junit.Assert.assertEquals
import org.junit.Test

class DesignTokenTest {

    @Test
    fun airLightPaletteUsesSpecifiedValues() {
        val palette = AirTokens.Light

        assertEquals(0xFFF3F4F6.toInt(), palette.air.toArgb())
        assertEquals(0xFFE4ECF4.toInt(), palette.airIce.toArgb())
        assertEquals(0xFFF1EEEA.toInt(), palette.airSilver.toArgb())
        assertEquals(0xFFE3F0EA.toInt(), palette.airMint.toArgb())
        assertEquals(0xFFF4F4F6.toInt(), palette.tile.toArgb())
        assertEquals(0xFF111114.toInt(), palette.ink.toArgb())
        assertEquals(0xFF63636A.toInt(), palette.ink2.toArgb())
        assertEquals(0xFF9C9CA3.toInt(), palette.ink3.toArgb())
        assertEquals(0xFF1A9E6F.toInt(), palette.jade.toArgb())
        assertEquals(0xFFD9480F.toInt(), palette.ember.toArgb())
    }

    @Test
    fun airDarkPaletteUsesSpecifiedValues() {
        val palette = AirTokens.Dark

        assertEquals(0xFF0B0B0E.toInt(), palette.air.toArgb())
        assertEquals(0xFF10161C.toInt(), palette.airIce.toArgb())
        assertEquals(0xFF141210.toInt(), palette.airSilver.toArgb())
        assertEquals(0xFF0D1612.toInt(), palette.airMint.toArgb())
        assertEquals(0xFF26262B.toInt(), palette.tile.toArgb())
        assertEquals(0xFFF5F5F7.toInt(), palette.ink.toArgb())
        assertEquals(0xFF9C9CA3.toInt(), palette.ink2.toArgb())
        assertEquals(0xFF6E6E76.toInt(), palette.ink3.toArgb())
        assertEquals(0xFF45C08F.toInt(), palette.jade.toArgb())
        assertEquals(0xFFFF7A45.toInt(), palette.ember.toArgb())
    }

    @Test
    fun airRadiiFollowConcentricScale() {
        assertEquals(8.dp, AirTokens.Radius.ribbon)
        assertEquals(12.dp, AirTokens.Radius.inner)
        assertEquals(16.dp, AirTokens.Radius.tile)
        assertEquals(26.dp, AirTokens.Radius.panel)
        assertEquals(28.dp, AirTokens.Radius.hero)
    }
}
