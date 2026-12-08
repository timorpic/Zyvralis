package cool.swise.zyvralis.mihomo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun appendAndPrependExtendLists() {
        val base = mapOf(
            "rules" to listOf("MATCH,DIRECT"),
            "proxies" to listOf(mapOf("name" to "a", "type" to "ss")),
            "proxy-groups" to emptyList<Any>()
        )
        val override = mapOf(
            "prepend-rules" to listOf("DOMAIN,example.com,REJECT"),
            "append-rules" to listOf("GEOIP,CN,DIRECT"),
            "append-proxies" to listOf(mapOf("name" to "b", "type" to "ss")),
            "append-proxy-groups" to listOf(
                mapOf("name" to "added", "type" to "select", "proxies" to emptyList<Any>())
            )
        )

        val merged = ConfigMerge.merge(base, override)

        assertEquals(
            listOf("DOMAIN,example.com,REJECT", "MATCH,DIRECT", "GEOIP,CN,DIRECT"),
            merged["rules"]
        )
        @Suppress("UNCHECKED_CAST")
        val proxies = merged["proxies"] as List<Map<String, Any?>>
        assertEquals(listOf("a", "b"), proxies.map { it["name"] })
        @Suppress("UNCHECKED_CAST")
        val groups = merged["proxy-groups"] as List<Any?>
        assertEquals(1, groups.size)
        assertFalse(merged.containsKey("prepend-rules"))
        assertFalse(merged.containsKey("append-proxies"))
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
