package cool.swise.zyvralis.mihomo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TailscaleDnsTest {

    @Test
    fun detectsTailscaleProxyIgnoringCase() {
        val config = mapOf(
            "proxies" to listOf(
                mapOf("name" to "ss", "type" to "ss"),
                mapOf("name" to "home", "type" to "Tailscale")
            )
        )

        assertTrue(TailscaleDns.usesTailscale(config))
    }

    @Test
    fun detectsProxyAddedByOverride() {
        val merged = ConfigMerge.merge(
            mapOf("proxies" to listOf(mapOf("name" to "ss", "type" to "ss"))),
            mapOf("append-proxies" to listOf(mapOf("name" to "home", "type" to "tailscale")))
        )

        assertTrue(TailscaleDns.usesTailscale(merged))
    }

    @Test
    fun ignoresConfigsWithoutTailscale() {
        assertFalse(
            TailscaleDns.usesTailscale(
                mapOf("proxies" to listOf(mapOf("name" to "ss", "type" to "ss")))
            )
        )
        assertFalse(TailscaleDns.usesTailscale(emptyMap<String, Any?>()))
    }

    @Test
    fun appendsDomainsForDefaultAndBlacklistMode() {
        val expected = listOf("*.lan", "+.tailscale.com", "+.tailscale.io", "+.ts.net")

        assertEquals(expected, TailscaleDns.realIpFilters(listOf("*.lan"), null))
        assertEquals(expected, TailscaleDns.realIpFilters(listOf("*.lan"), "blacklist"))
    }

    @Test
    fun keepsExistingTailscaleEntryOnce() {
        assertEquals(
            listOf("*.lan", "+.tailscale.com", "+.tailscale.io", "+.ts.net"),
            TailscaleDns.realIpFilters(listOf("*.lan", "+.tailscale.com"), "blacklist")
        )
    }

    @Test
    fun appendsRealIpRulesBeforeExistingRules() {
        assertEquals(
            listOf(
                "DOMAIN-SUFFIX,tailscale.com,real-ip",
                "DOMAIN-SUFFIX,tailscale.io,real-ip",
                "DOMAIN-SUFFIX,ts.net,real-ip",
                "DOMAIN,example.com,fake-ip",
                "MATCH,fake-ip"
            ),
            TailscaleDns.realIpFilters(
                listOf("DOMAIN,example.com,fake-ip", "MATCH,fake-ip"),
                "rule"
            )
        )
    }

    @Test
    fun leavesWhitelistAndUnknownModesUntouched() {
        assertNull(TailscaleDns.realIpFilters(listOf("*.lan"), "whitelist"))
        assertNull(TailscaleDns.realIpFilters(listOf("*.lan"), "custom"))
    }

    @Test
    fun leavesInvalidFilterTypesUntouched() {
        assertNull(TailscaleDns.realIpFilters("not-a-list", null))
    }

    @Test
    fun handlesMissingFilterList() {
        assertEquals(
            listOf("+.tailscale.com", "+.tailscale.io", "+.ts.net"),
            TailscaleDns.realIpFilters(null, null)
        )
    }
}
