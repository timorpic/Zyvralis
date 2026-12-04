package cool.swise.mihomoproxy

import androidx.compose.ui.graphics.toArgb
import cool.swise.mihomoproxy.design.theme.BabyBluePalette
import org.junit.Assert.assertEquals
import org.junit.Test

class DesignTokenTest {

    @Test
    fun babyBluePaletteUsesSpecifiedShades() {
        val palette = BabyBluePalette

        assertEquals(0xFFEEF6FF.toInt(), palette.Blue50.toArgb())
        assertEquals(0xFFDBEAFE.toInt(), palette.Blue100.toArgb())
        assertEquals(0xFFBFDBFE.toInt(), palette.Blue200.toArgb())
        assertEquals(0xFF93C5FD.toInt(), palette.Blue300.toArgb())
        assertEquals(0xFF60A5FA.toInt(), palette.Blue400.toArgb())
        assertEquals(0xFF3B82F6.toInt(), palette.Blue500.toArgb())
        assertEquals(0xFF2563EB.toInt(), palette.Blue600.toArgb())
        assertEquals(0xFF1D4ED8.toInt(), palette.Blue700.toArgb())
        assertEquals(0xFF1E40AF.toInt(), palette.Blue800.toArgb())
        assertEquals(0xFF172554.toInt(), palette.Blue900.toArgb())
    }
}
