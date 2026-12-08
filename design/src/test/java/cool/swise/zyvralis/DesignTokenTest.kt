package cool.swise.zyvralis

import androidx.compose.ui.graphics.toArgb
import cool.swise.zyvralis.design.theme.NativeTokens
import org.junit.Assert.assertEquals
import org.junit.Test

class DesignTokenTest {

    @Test
    fun nativeLightPaletteUsesSpecifiedValues() {
        val palette = NativeTokens.Light

        assertEquals(0xFFF6F6F4.toInt(), palette.canvas.toArgb())
        assertEquals(0xFFECECE9.toInt(), palette.well.toArgb())
        assertEquals(0xFFDCDCD8.toInt(), palette.hairline.toArgb())
        assertEquals(0xFF111113.toInt(), palette.ink.toArgb())
        assertEquals(0xFF6E6E73.toInt(), palette.ink2.toArgb())
        assertEquals(0xFFB4B4B9.toInt(), palette.ink3.toArgb())
        assertEquals(0xFFB4791F.toInt(), palette.tint.toArgb())
        assertEquals(0xFFF2C97A.toInt(), palette.glow.toArgb())
        assertEquals(0xFFDCE5EB.toInt(), palette.mist.toArgb())
        assertEquals(0xFFC2452D.toInt(), palette.error.toArgb())
        assertEquals(0xFF3F7D58.toInt(), palette.success.toArgb())
    }

    @Test
    fun nativeDarkPaletteUsesSpecifiedValues() {
        val palette = NativeTokens.Dark

        assertEquals(0xFF0B0B0D.toInt(), palette.canvas.toArgb())
        assertEquals(0xFF2A2A2E.toInt(), palette.well.toArgb())
        assertEquals(0xFF303034.toInt(), palette.hairline.toArgb())
        assertEquals(0xFFF5F5F7.toInt(), palette.ink.toArgb())
        assertEquals(0xFF98989F.toInt(), palette.ink2.toArgb())
        assertEquals(0xFF4A4A50.toInt(), palette.ink3.toArgb())
        assertEquals(0xFFE9B45C.toInt(), palette.tint.toArgb())
        assertEquals(0xFFF3CB84.toInt(), palette.glow.toArgb())
        assertEquals(0xFF141A20.toInt(), palette.mist.toArgb())
    }
}
