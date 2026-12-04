package cool.swise.hoplink.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun formatsBytesAcrossUnits() {
        assertEquals("0 B", formatBytes(0))
        assertEquals("1023 B", formatBytes(1023))
        assertEquals("1.0 KB", formatBytes(1024))
        assertEquals("1.5 KB", formatBytes(1536))
        assertEquals("1.0 MB", formatBytes(1024L * 1024))
        assertEquals("1.0 GB", formatBytes(1024L * 1024 * 1024))
    }

    @Test
    fun formatsDurationWithAndWithoutHours() {
        val start = 1_000_000L
        assertEquals("—", formatDuration(0, start))
        assertEquals("00:05", formatDuration(start, start + 5_000))
        assertEquals("01:05", formatDuration(start, start + 65_000))
        assertEquals("1:01:01", formatDuration(start, start + 3_661_000))
    }

    @Test
    fun clampsNegativeElapsedTime() {
        assertEquals("00:00", formatDuration(5_000, 1_000))
    }
}
