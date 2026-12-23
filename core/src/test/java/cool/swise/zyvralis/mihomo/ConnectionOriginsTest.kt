package cool.swise.zyvralis.mihomo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConnectionOriginsTest {

    @Test
    fun remembersRawDestinationForFakeIpConnection() {
        ConnectionOrigins.remember("tcp", "10.0.0.2:50000", "198.18.0.5:443", "example.com")
        assertEquals(
            "198.18.0.5",
            ConnectionOrigins.rawDestination("tcp", "10.0.0.2", 50000, 443, "example.com")
        )
    }

    @Test
    fun keepsDestinationsApartByHost() {
        ConnectionOrigins.remember("udp", "10.0.0.3:50000", "198.18.0.5:443", "a.example")
        ConnectionOrigins.remember("udp", "10.0.0.3:50000", "198.18.0.6:443", "b.example")
        assertEquals(
            "198.18.0.5",
            ConnectionOrigins.rawDestination("udp", "10.0.0.3", 50000, 443, "a.example")
        )
        assertEquals(
            "198.18.0.6",
            ConnectionOrigins.rawDestination("udp", "10.0.0.3", 50000, 443, "b.example")
        )
    }

    @Test
    fun handlesIpv6Brackets() {
        ConnectionOrigins.remember("udp", "[2001:db8::1]:50000", "[2001:db8::2]:443", "")
        assertEquals(
            "2001:db8::2",
            ConnectionOrigins.rawDestination("udp", "2001:db8::1", 50000, 443, "")
        )
    }

    @Test
    fun ignoresLoopbackDestinationsAndMissingEntries() {
        ConnectionOrigins.remember("tcp", "127.0.0.1:50000", "127.0.0.1:7890", "")
        assertNull(ConnectionOrigins.rawDestination("tcp", "127.0.0.1", 50000, 7890, ""))
        assertNull(ConnectionOrigins.rawDestination("tcp", "10.0.0.2", 50001, 443, ""))
    }
}
