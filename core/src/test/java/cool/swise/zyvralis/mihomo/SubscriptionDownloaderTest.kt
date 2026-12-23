package cool.swise.zyvralis.mihomo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionDownloaderTest {

    @Test
    fun trimsAndKeepsQuery() {
        assertEquals(
            "https://example.com/sub?token=abc",
            SubscriptionDownloader.normalize("  https://example.com/sub?token=abc  ")
        )
    }

    @Test
    fun stripsInvisibleFormatCharacters() {
        assertEquals(
            "https://example.com/sub?token=abc",
            SubscriptionDownloader.normalize("\u200bhttps://example.com/sub?token=abc\u200b")
        )
        assertEquals(
            "https://example.com/sub?token=abc",
            SubscriptionDownloader.normalize("\ufeffhttps://example.com/sub?token=abc")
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

    @Test
    fun detectsHtmlResponses() {
        assertTrue(SubscriptionDownloader.isHtmlResponse("text/html; charset=utf-8"))
        assertTrue(SubscriptionDownloader.isHtmlResponse("TEXT/HTML"))
        assertFalse(SubscriptionDownloader.isHtmlResponse("text/yaml; charset=utf-8"))
        assertFalse(SubscriptionDownloader.isHtmlResponse(null))
    }

    @Test
    fun parsesSubscriptionUserInfo() {
        val info = SubscriptionDownloader.parseUserInfo(
            "upload=1024; download=2048; total=1048576; expire=1700000000"
        )!!
        assertEquals(1024L, info.upload)
        assertEquals(2048L, info.download)
        assertEquals(1048576L, info.total)
        assertEquals(1700000000L, info.expire)
        assertEquals(3072L, info.used)
    }

    @Test
    fun missingUserInfoReturnsNull() {
        assertEquals(null, SubscriptionDownloader.parseUserInfo(null))
        assertEquals(null, SubscriptionDownloader.parseUserInfo(""))
    }
}
