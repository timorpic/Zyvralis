package cool.swise.zyvralis.mihomo

/**
 * Remembers the raw destination the core saw for a connection.
 *
 * In fake-IP mode mihomo replaces the destination IP with the domain name in
 * connection metadata, so the owner lookup fallback needs the original IP to
 * match the app's socket.
 */
object ConnectionOrigins {

    private const val MAX_ENTRIES = 1024

    private val rawDestinations = object : LinkedHashMap<String, String>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > MAX_ENTRIES
    }

    fun remember(network: String, source: String, destination: String, host: String) {
        val (sourceHost, sourcePort) = splitEndpoint(source) ?: return
        val (destHost, destPort) = splitEndpoint(destination) ?: return
        if (destPort == 0 || isLoopback(destHost)) return
        synchronized(rawDestinations) {
            rawDestinations[key(network, sourceHost, sourcePort, destPort, host)] = destHost
        }
    }

    fun rawDestination(
        network: String,
        sourceIp: String,
        sourcePort: Int,
        destinationPort: Int,
        host: String
    ): String? {
        if (sourceIp.isBlank() || sourcePort == 0 || destinationPort == 0) return null
        return synchronized(rawDestinations) {
            rawDestinations[key(network, sourceIp, sourcePort, destinationPort, host)]
        }
    }

    private fun key(
        network: String,
        sourceIp: String,
        sourcePort: Int,
        destinationPort: Int,
        host: String
    ): String = "${network.lowercase()}|$sourceIp:$sourcePort|$destinationPort|${host.lowercase()}"

    private fun splitEndpoint(value: String): Pair<String, Int>? {
        val index = value.lastIndexOf(':')
        if (index <= 0) return null
        val port = value.substring(index + 1).toIntOrNull() ?: return null
        var host = value.substring(0, index)
        if (host.startsWith('[') && host.endsWith(']')) host = host.substring(1, host.length - 1)
        return host to port
    }

    private fun isLoopback(host: String): Boolean =
        host == "::1" || host.startsWith("127.")
}
