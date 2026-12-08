package cool.swise.zyvralis

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Contract checks for repository-wide architecture rules that Gradle cannot
 * express. Module boundaries themselves are enforced by the dependency graph.
 */
class ArchitectureTest {

    private val root = File(
        System.getProperty("rootDir") ?: error("rootDir system property is not set")
    )

    @Test
    fun colorsOnlyComeFromDesignTokens() {
        val offenders = moduleSources(includeDesign = false)
            .filter { it.readText().contains("Color(0x") }
            .map { it.relativeTo(root).path }
            .sorted()

        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun dateFormattingUsesSharedFormatters() {
        val canonical = File(
            root,
            "common/src/main/java/cool/swise/zyvralis/common/Formatters.kt"
        )
        val offenders = moduleSources()
            .filter { it != canonical }
            .filter {
                val text = it.readText()
                "SimpleDateFormat(" in text ||
                    "DateTimeFormatter" in text ||
                    "android.text.format.DateFormat" in text ||
                    "DateFormat.get" in text
            }
            .map { it.relativeTo(root).path }
            .sorted()

        assertEquals(emptyList<String>(), offenders)
    }

    private fun moduleSources(includeDesign: Boolean = true): List<File> =
        (listOf("app", "common", "core", "data", "service") +
            if (includeDesign) listOf("design") else emptyList())
            .map { File(root, "$it/src/main") }
            .filter { it.isDirectory }
            .flatMap { dir ->
                dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
            }
}
