package cool.swise.hoplink

import androidx.compose.ui.graphics.toArgb
import cool.swise.hoplink.design.theme.FlexokiCyanPalette
import cool.swise.hoplink.design.theme.FlexokiPalette
import org.junit.Assert.assertEquals
import org.junit.Test

class DesignTokenTest {

    @Test
    fun flexokiCyanPaletteUsesSpecifiedShades() {
        val palette = FlexokiCyanPalette

        assertEquals(0xFFDDF1E4.toInt(), palette.Cyan50.toArgb())
        assertEquals(0xFFBFE8D9.toInt(), palette.Cyan100.toArgb())
        assertEquals(0xFF87D3C3.toInt(), palette.Cyan200.toArgb())
        assertEquals(0xFF5ABDAC.toInt(), palette.Cyan300.toArgb())
        assertEquals(0xFF3AA99F.toInt(), palette.Cyan400.toArgb())
        assertEquals(0xFF2F968D.toInt(), palette.Cyan500.toArgb())
        assertEquals(0xFF24837B.toInt(), palette.Cyan600.toArgb())
        assertEquals(0xFF1C6C66.toInt(), palette.Cyan700.toArgb())
        assertEquals(0xFF164F4A.toInt(), palette.Cyan800.toArgb())
        assertEquals(0xFF122F2C.toInt(), palette.Cyan900.toArgb())
        assertEquals(0xFF0090D4.toInt(), palette.Link.toArgb())
    }

    @Test
    fun flexokiDarkPaletteUsesSpecifiedShades() {
        val palette = FlexokiPalette

        assertEquals(0xFF100F0F.toInt(), palette.Black.toArgb())
        assertEquals(0xFF1C181A.toInt(), palette.Base950.toArgb())
        assertEquals(0xFF282726.toInt(), palette.Base900.toArgb())
        assertEquals(0xFF343331.toInt(), palette.Base850.toArgb())
        assertEquals(0xFF403E3C.toInt(), palette.Base800.toArgb())
        assertEquals(0xFF575653.toInt(), palette.Base700.toArgb())
        assertEquals(0xFF6F6E69.toInt(), palette.Base600.toArgb())
        assertEquals(0xFF878580.toInt(), palette.Base500.toArgb())
        assertEquals(0xFF9F9D96.toInt(), palette.Base400.toArgb())
        assertEquals(0xFFCECDC3.toInt(), palette.Base200.toArgb())
        assertEquals(0xFFFF5CAA.toInt(), palette.Accent.toArgb())
    }
}
