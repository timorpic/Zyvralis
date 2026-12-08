package cool.swise.zyvralis.ui.feature.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class YamlEditingTest {

    @Test
    fun indentsCurrentLineAtCaret() {
        val edit = indentLines("a: 1\nb: 2", 0, 0)
        assertEquals("  a: 1\nb: 2", edit.text)
        assertEquals(2, edit.selectionStart)
        assertEquals(2, edit.selectionEnd)
    }

    @Test
    fun indentsEverySelectedLine() {
        val text = "a: 1\nb: 2"
        val edit = indentLines(text, 0, text.length)
        assertEquals("  a: 1\n  b: 2", edit.text)
        assertEquals(2, edit.selectionStart)
        assertEquals(text.length + 4, edit.selectionEnd)
    }

    @Test
    fun indentsReverseSelection() {
        val edit = indentLines("a\nb", 3, 0)
        assertEquals("  a\n  b", edit.text)
        assertEquals(7, edit.selectionStart)
        assertEquals(2, edit.selectionEnd)
    }

    @Test
    fun unindentsEverySelectedLine() {
        val text = "  a: 1\n  b: 2"
        val edit = unindentLines(text, 0, text.length)
        assertEquals("a: 1\nb: 2", edit.text)
        assertEquals(0, edit.selectionStart)
        assertEquals(text.length - 4, edit.selectionEnd)
    }

    @Test
    fun unindentsSingleSpaceLine() {
        val edit = unindentLines(" a: 1", 3, 3)
        assertEquals("a: 1", edit.text)
        assertEquals(2, edit.selectionStart)
    }

    @Test
    fun leavesUnindentedLineUntouched() {
        val edit = unindentLines("a: 1", 2, 2)
        assertEquals("a: 1", edit.text)
        assertEquals(2, edit.selectionStart)
    }
}
