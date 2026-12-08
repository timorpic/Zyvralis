package cool.swise.zyvralis.service

import java.math.BigInteger
import java.net.InetAddress
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BypassRoutesTest {

    @Test
    fun ipv4RoutesExcludePrivateRanges() {
        val routes = BypassRoutes.ipv4()
        listOf("10.0.0.1", "127.0.0.1", "172.16.0.1", "172.31.255.255", "192.168.1.1", "169.254.1.1", "224.0.0.251")
            .forEach { assertFalse("$it must stay outside", covers(routes, it)) }
        listOf("8.8.8.8", "1.1.1.1", "223.5.5.5", "192.0.2.1")
            .forEach { assertTrue("$it must enter the tunnel", covers(routes, it)) }
        assertTrue(routes.size < 64)
    }

    @Test
    fun ipv6RoutesExcludePrivateRanges() {
        val routes = BypassRoutes.ipv6()
        listOf("fc00::1", "fd12:3456::1", "fe80::1", "ff02::fb")
            .forEach { assertFalse("$it must stay outside", covers(routes, it)) }
        listOf("2001:4860:4860::8888", "2606:4700:4700::1111")
            .forEach { assertTrue("$it must enter the tunnel", covers(routes, it)) }
        assertTrue(routes.size < 32)
    }

    private fun covers(routes: List<String>, address: String): Boolean {
        val target = InetAddress.getByName(address).address
        val bits = target.size * 8
        val targetBits = BigInteger(1, target)
        return routes.any { route ->
            val (network, prefix) = route.split("/")
            val net = BigInteger(1, InetAddress.getByName(network).address)
            val hostBits = BigInteger.ONE.shiftLeft(bits - prefix.toInt()).subtract(BigInteger.ONE)
            val mask = BigInteger.ONE.shiftLeft(bits).subtract(BigInteger.ONE).xor(hostBits)
            net.and(mask) == targetBits.and(mask)
        }
    }
}
