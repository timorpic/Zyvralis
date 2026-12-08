package cool.swise.zyvralis.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MetaOverrideTest {

    @Test
    fun readsEffectiveValuesAndDefaults() {
        val config = mapOf(
            "unified-delay" to true,
            "sniffer" to mapOf(
                "enable" to true,
                "sniff" to mapOf("HTTP" to mapOf("override-destination" to false))
            ),
            "dns" to mapOf(
                "enhanced-mode" to "redir-host",
                "nameserver" to listOf("1.1.1.1", "8.8.8.8"),
                "fallback-filter" to mapOf("geoip" to true)
            ),
            "hosts" to mapOf("example.com" to "1.2.3.4")
        )

        val values = MetaFields.read(config)

        assertEquals("true", values["unified-delay"])
        assertEquals("true", values["sniffer-enable"])
        assertEquals("false", values["sniff-http-override"])
        assertEquals("redir-host", values["dns-mode"])
        assertEquals("1.1.1.1\n8.8.8.8", values["nameserver"])
        assertEquals("true", values["fallback-geoip"])
        assertEquals("example.com 1.2.3.4", values["hosts"])
        assertEquals("always", values["find-process-mode"])
    }

    @Test
    fun leavesUntouchedOverrideKeysAlone() {
        val base = mapOf("tcp-concurrent" to false)
        val initial = MetaFields.read(mapOf("tcp-concurrent" to true))

        val updated = MetaFields.apply(base, initial + ("unified-delay" to "true"), initial)

        assertEquals(false, updated["tcp-concurrent"])
        assertEquals(true, updated["unified-delay"])
    }

    @Test
    fun inheritRemovesOnlyThatNestedKey() {
        val base = mapOf(
            "sniffer" to mapOf(
                "sniff" to mapOf(
                    "http" to mapOf(
                        "override-destination" to true,
                        "ports" to listOf("80")
                    )
                )
            )
        )
        val initial = MetaFields.read(base)
        assertEquals("true", initial["sniff-http-override"])
        assertEquals("80", initial["sniff-http-ports"])

        val updated = MetaFields.apply(
            base,
            initial + ("sniff-http-override" to "inherit"),
            initial
        )

        val http = (((updated["sniffer"] as Map<*, *>)["sniff"] as Map<*, *>)["HTTP"] as Map<*, *>)
        assertFalse(http.containsKey("override-destination"))
        assertEquals(listOf("80"), http["ports"])
    }

    @Test
    fun writesHostsAndNameserverPolicy() {
        val initial = MetaFields.read(null)
        val values = initial +
            ("hosts" to "a.com 1.1.1.1\nb.com 2.2.2.2,3.3.3.3") +
            ("nameserver-policy" to "geosite:cn 223.5.5.5\n+.google.com 8.8.8.8,1.1.1.1")

        val updated = MetaFields.apply(null, values, initial)

        assertEquals(
            mapOf("a.com" to "1.1.1.1", "b.com" to listOf("2.2.2.2", "3.3.3.3")),
            updated["hosts"]
        )
        val policy = (updated["dns"] as Map<*, *>)["nameserver-policy"] as Map<*, *>
        assertEquals("223.5.5.5", policy["geosite:cn"])
        assertEquals(listOf("8.8.8.8", "1.1.1.1"), policy["+.google.com"])
    }

    @Test
    fun clearingAFieldRemovesIt() {
        val base = mapOf("dns" to mapOf("nameserver" to listOf("1.1.1.1")))
        val initial = MetaFields.read(base)

        val updated = MetaFields.apply(base, initial + ("nameserver" to ""), initial)

        assertTrue(updated.isEmpty())
    }
}
