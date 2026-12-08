package cool.swise.zyvralis.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateRepositoryTest {

    @Test
    fun detectsNewerVersions() {
        assertTrue(isNewerVersion("v2026.12.75", "2026.12.74"))
        assertTrue(isNewerVersion("2026.12.100", "2026.12.74"))
        assertTrue(isNewerVersion("2027.1.1", "2026.12.74"))
    }

    @Test
    fun equalAndOlderVersionsAreNotUpdates() {
        assertFalse(isNewerVersion("v2026.12.74", "2026.12.74"))
        assertFalse(isNewerVersion("2026.12.9", "2026.12.10"))
        assertFalse(isNewerVersion("2026.11.99", "2026.12.74"))
    }

    @Test
    fun malformedTagsDoNotCrash() {
        assertFalse(isNewerVersion("latest", "2026.12.74"))
    }
}
