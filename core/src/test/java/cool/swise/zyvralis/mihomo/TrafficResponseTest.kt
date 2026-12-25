package cool.swise.zyvralis.mihomo

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class TrafficResponseTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesTrafficFrame() {
        val frame = json.decodeFromString(
            TrafficResponse.serializer(),
            """{"up":120,"down":340,"upTotal":1000,"downTotal":2000}"""
        )
        assertEquals(120L, frame.up)
        assertEquals(340L, frame.down)
        assertEquals(1000L, frame.upTotal)
        assertEquals(2000L, frame.downTotal)
    }

    @Test
    fun defaultsMissingFieldsToZero() {
        val frame = json.decodeFromString(TrafficResponse.serializer(), "{}")
        assertEquals(0L, frame.up)
        assertEquals(0L, frame.downTotal)
    }
}
