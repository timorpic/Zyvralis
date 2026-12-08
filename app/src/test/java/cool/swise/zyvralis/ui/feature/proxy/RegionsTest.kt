package cool.swise.zyvralis.ui.feature.proxy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RegionsTest {

    @Test
    fun matchesChineseCountryNames() {
        assertEquals("香港", Regions.infer("香港 01"))
        assertEquals("日本", Regions.infer("东京 IEPL"))
        assertEquals("美国", Regions.infer("美国-洛杉矶"))
    }

    @Test
    fun matchesEnglishNamesAndCodes() {
        assertEquals("新加坡", Regions.infer("Singapore-02"))
        assertEquals("美国", Regions.infer("US 01"))
        assertEquals("韩国", Regions.infer("KR-首尔"))
    }

    @Test
    fun unknownNamesReturnNull() {
        assertNull(Regions.infer("Node-01"))
        assertNull(Regions.infer("AUS-01"))
        assertNull(Regions.infer("premium"))
    }
}
