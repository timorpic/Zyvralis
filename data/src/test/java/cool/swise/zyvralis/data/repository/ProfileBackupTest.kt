package cool.swise.zyvralis.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileBackupTest {

    private val entries = listOf(
        ProfileBackupEntry(
            name = "订阅 A",
            type = "Url",
            location = "https://example.com/sub",
            content = "mode: rule\nproxies: []\n",
            ageSecretKey = "AGE-SECRET-KEY-1"
        ),
        ProfileBackupEntry(
            name = "本地配置",
            type = "File",
            location = "content://local/config",
            content = "mode: direct\n"
        )
    )

    @Test
    fun roundTripsAllFields() {
        val decoded = decodeProfileBackup(encodeProfileBackup(entries))
        assertEquals(entries, decoded)
    }

    @Test
    fun ignoresUnknownVersionField() {
        val text = """
            {"version":2,"profiles":[
              {"name":"a","type":"File","location":"x","content":"mode: direct"}
            ]}
        """.trimIndent()
        assertEquals(1, decodeProfileBackup(text).size)
    }

    @Test(expected = Exception::class)
    fun rejectsMalformedDocument() {
        decodeProfileBackup("not json")
    }
}
