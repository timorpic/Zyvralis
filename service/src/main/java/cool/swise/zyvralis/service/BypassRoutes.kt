package cool.swise.zyvralis.service

import java.math.BigInteger
import java.net.InetAddress

/**
 * Builds the route table used when private networks bypass the tunnel.
 *
 * VpnService has no "exclude route" primitive below API 33, so the routes are
 * the complement of the private ranges inside a default route. Splitting from
 * the default route yields the coarsest set of prefixes.
 */
internal object BypassRoutes {

    private data class Excluded(val network: BigInteger, val prefix: Int, val end: BigInteger)

    private val PRIVATE_V4 = listOf(
        8 to "10.0.0.0",
        8 to "127.0.0.0",
        16 to "169.254.0.0",
        12 to "172.16.0.0",
        16 to "192.168.0.0",
        4 to "224.0.0.0"
    )

    private val PRIVATE_V6 = listOf(
        7 to "fc00::",
        10 to "fe80::",
        8 to "ff00::"
    )

    fun ipv4(): List<String> = complement(32, PRIVATE_V4)

    fun ipv6(): List<String> = complement(128, PRIVATE_V6)

    private fun complement(bits: Int, prefixes: List<Pair<Int, String>>): List<String> {
        val excluded = prefixes.map { (prefix, address) ->
            val network = BigInteger(1, InetAddress.getByName(address).address)
            Excluded(network, prefix, network.add(BigInteger.ONE.shiftLeft(bits - prefix)))
        }
        val routes = mutableListOf<Pair<BigInteger, Int>>()
        subtract(BigInteger.ZERO, 0, bits, excluded, routes)
        return routes.map { (network, prefix) -> "${toAddress(network, bits)}/$prefix" }
    }

    private fun subtract(
        network: BigInteger,
        prefix: Int,
        bits: Int,
        excluded: List<Excluded>,
        out: MutableList<Pair<BigInteger, Int>>
    ) {
        val end = network.add(BigInteger.ONE.shiftLeft(bits - prefix))
        if (excluded.any { it.prefix <= prefix && it.network <= network && end <= it.end }) return
        if (prefix >= bits || excluded.none { it.network < end && network < it.end }) {
            out += network to prefix
            return
        }
        val half = bits - prefix - 1
        subtract(network, prefix + 1, bits, excluded, out)
        subtract(network.add(BigInteger.ONE.shiftLeft(half)), prefix + 1, bits, excluded, out)
    }

    private fun toAddress(network: BigInteger, bits: Int): String {
        val length = bits / 8
        val raw = network.toByteArray()
        val bytes = ByteArray(length)
        val offset = length - raw.size
        if (offset >= 0) {
            System.arraycopy(raw, 0, bytes, offset, raw.size)
        } else {
            System.arraycopy(raw, -offset, bytes, 0, length)
        }
        return InetAddress.getByAddress(bytes).hostAddress
    }
}
