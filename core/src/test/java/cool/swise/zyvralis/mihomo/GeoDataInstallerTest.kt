package cool.swise.zyvralis.mihomo

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GeoDataInstallerTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun installsWhenNoDatabaseExists() {
        assertFalse(hasGeoIpDatabase(temp.root))
    }

    @Test
    fun keepsUserImportedDatabase() {
        File(temp.root, "Country.mmdb").writeText("database")
        assertTrue(hasGeoIpDatabase(temp.root))
    }

    @Test
    fun ignoresEmptyFiles() {
        File(temp.root, "geoip.metadb").createNewFile()
        assertFalse(hasGeoIpDatabase(temp.root))
    }
}
