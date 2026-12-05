package cool.swise.hoplink.mihomo

import org.junit.Assert.assertEquals
import org.junit.Test

class SubscriptionDownloaderTest {

    @Test
    fun trimsAndKeepsQuery() {
        assertEquals(
            "https://example.com/sub?token=abc",
            SubscriptionDownloader.normalize("  https://example.com/sub?token=abc  ")
        )
    }

    @Test(expected = IllegalStateException::class)
    fun rejectsUrlWithoutScheme() {
        SubscriptionDownloader.normalize("example.com/sub")
    }

    @Test(expected = IllegalStateException::class)
    fun rejectsBlankUrl() {
        SubscriptionDownloader.normalize("   ")
    }
}
