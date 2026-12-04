package cool.swise.hoplink.mihomo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YamlValidationTest {

    @Test
    fun acceptsMappingDocument() {
        assertNull(validateYamlDocument("mode: rule\nproxies:\n  - name: a\n"))
    }

    @Test
    fun rejectsEmptyDocument() {
        assertEquals("配置为空", validateYamlDocument(""))
    }

    @Test
    fun rejectsScalarRoot() {
        assertEquals("配置根节点必须是映射", validateYamlDocument("just a string"))
    }

    @Test
    fun reportsLineAndColumnForSyntaxError() {
        val error = validateYamlDocument("mode: rule\nproxies: [1, 2\n")
        assertNotNull(error)
        assertTrue(error!!.startsWith("第 "))
        assertTrue(error.contains("行"))
        assertTrue(error.contains("列"))
    }
}
