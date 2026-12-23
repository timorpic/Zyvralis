package cool.swise.zyvralis.data.repository

import cool.swise.zyvralis.mihomo.ConnectionMetadata
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionClassificationTest {

    private fun metadata(ip: String, port: String) = ConnectionMetadata(
        destinationIp = ip,
        destinationPort = port
    )

    @Test
    fun detectsDnsAndEncryptedDnsPorts() {
        assertTrue(isDnsQueryConnection(metadata("1.2.3.4", "53")))
        assertTrue(isDnsQueryConnection(metadata("1.1.1.1", "853")))
        assertTrue(isDnsQueryConnection(metadata("224.0.0.251", "5353")))
        assertTrue(isDnsQueryConnection(metadata("", "53")))
    }

    @Test
    fun detectsVirtualDnsAddresses() {
        assertTrue(isDnsQueryConnection(metadata("172.19.0.1", "443")))
        assertTrue(isDnsQueryConnection(metadata("172.19.0.2", "443")))
        assertTrue(isDnsQueryConnection(metadata("fdfe:dcba:9876::1", "443")))
        assertTrue(isDnsQueryConnection(metadata("fdfe:dcba:9876::2", "443")))
    }

    @Test
    fun normalConnectionsAreNotDnsQueries() {
        assertFalse(isDnsQueryConnection(metadata("198.18.0.5", "443")))
        assertFalse(isDnsQueryConnection(metadata("93.184.216.34", "443")))
        assertFalse(isDnsQueryConnection(metadata("", "443")))
    }

    @Test
    fun classifiesSystemUids() {
        assertTrue(isSystemUid(0))
        assertTrue(isSystemUid(1000))
        assertTrue(isSystemUid(1013))
        assertTrue(isSystemUid(101000))
        assertFalse(isSystemUid(10000))
        assertFalse(isSystemUid(10234))
        assertFalse(isSystemUid(99000))
    }
}
