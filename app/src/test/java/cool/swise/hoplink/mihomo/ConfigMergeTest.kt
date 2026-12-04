package cool.swise.hoplink.mihomo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigMergeTest {

    @Test
    fun nestedMapsMergeAndScalarsReplace() {
        val base = mapOf(
            "mode" to "rule",
            "dns" to mapOf("enable" to true, "nameserver" to listOf("1.1.1.1")),
            "rules" to listOf("MATCH,DIRECT")
        )
        val override = mapOf(
            "mode" to "global",
            "dns" to mapOf("enhanced-mode" to "redir-host"),
            "rules" to listOf("DOMAIN,example.com,REJECT", "MATCH,DIRECT")
        )

        val merged = ConfigMerge.merge(base, override)

        assertEquals("global", merged["mode"])
        assertEquals(listOf("DOMAIN,example.com,REJECT", "MATCH,DIRECT"), merged["rules"])
        @Suppress("UNCHECKED_CAST")
        val dns = merged["dns"] as Map<String, Any?>
        assertEquals(true, dns["enable"])
        assertEquals(listOf("1.1.1.1"), dns["nameserver"])
        assertEquals("redir-host", dns["enhanced-mode"])
    }

    @Test
    fun overrideKeepsBaseKeys() {
        val merged = ConfigMerge.merge(
            mapOf("proxies" to emptyList<Any>()),
            mapOf("mode" to "direct")
        )
        assertTrue(merged.containsKey("proxies"))
        assertEquals("direct", merged["mode"])
    }
}
