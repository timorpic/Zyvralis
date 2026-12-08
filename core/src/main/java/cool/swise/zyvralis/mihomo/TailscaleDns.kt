package cool.swise.zyvralis.mihomo

/**
 * Tailscale resolves its control plane, login and DERP hosts through the
 * device resolver. Under fake-ip those names receive a synthetic address, so
 * the control connection dials a host that does not exist, registration times
 * out and the node keeps generating fresh node keys without ever logging in.
 * Exempt those names whenever a Tailscale proxy is present, according to the
 * filter mode; user entries are kept and whitelist mode is left alone.
 */
internal object TailscaleDns {

    private val BLACKLIST_ENTRIES = listOf(
        "+.tailscale.com",
        "+.tailscale.io",
        "+.ts.net"
    )

    private val RULE_ENTRIES = listOf(
        "DOMAIN-SUFFIX,tailscale.com,real-ip",
        "DOMAIN-SUFFIX,tailscale.io,real-ip",
        "DOMAIN-SUFFIX,ts.net,real-ip"
    )

    fun usesTailscale(config: Map<*, *>): Boolean =
        (config["proxies"] as? List<*>)?.any { proxy ->
            val type = (proxy as? Map<*, *>)?.get("type")?.toString()
            type.equals("tailscale", ignoreCase = true)
        } == true

    /**
     * Returns the filter list with Tailscale entries added for [mode], or null
     * when the mode needs no change. whitelist sends only listed domains to
     * fake-ip, so appending there would invert the intent; rule mode needs
     * full rule entries, placed first so a later MATCH cannot shadow them.
     */
    fun realIpFilters(current: Any?, mode: Any?): List<String>? {
        if (current != null && current !is List<*>) return null
        val existing = (current as? List<*>)?.mapNotNull { it?.toString() }.orEmpty()
        return when (mode?.toString()?.trim()?.lowercase()) {
            null, "", "blacklist" -> LinkedHashSet<String>().apply {
                addAll(existing)
                addAll(BLACKLIST_ENTRIES)
            }.toList()
            "rule" -> LinkedHashSet<String>().apply {
                addAll(RULE_ENTRIES)
                addAll(existing)
            }.toList()
            else -> null
        }
    }
}
