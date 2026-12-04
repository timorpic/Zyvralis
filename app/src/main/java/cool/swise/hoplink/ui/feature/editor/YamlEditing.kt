package cool.swise.hoplink.ui.feature.editor

/** Result of a text edit that must keep a selection range. */
internal data class YamlEdit(val text: String, val selectionStart: Int, val selectionEnd: Int)

/**
 * Inserts [indent] at the start of every line touched by the selection.
 */
internal fun indentLines(
    text: String,
    selectionStart: Int,
    selectionEnd: Int,
    indent: String = "  "
): YamlEdit {
    val start = selectionStart.coerceIn(0, text.length)
    val end = selectionEnd.coerceIn(0, text.length)
    val low = minOf(start, end)
    val high = maxOf(start, end)
    val first = lineStart(text, low)
    val last = lineStart(text, if (high > low) high - 1 else high)
    val starts = lineStarts(text, first, last)
    if (starts.isEmpty()) return YamlEdit(text, start, end)

    val builder = StringBuilder(text)
    starts.asReversed().forEach { builder.insert(it, indent) }
    val newStart = start + indent.length
    val newEnd = if (start == end) newStart else end + indent.length * starts.size
    return YamlEdit(builder.toString(), newStart, newEnd)
}

/**
 * Removes one indent level from every selected line. Lines indented with a
 * single space lose that space; unindented lines are left untouched.
 */
internal fun unindentLines(
    text: String,
    selectionStart: Int,
    selectionEnd: Int,
    indent: String = "  "
): YamlEdit {
    val start = selectionStart.coerceIn(0, text.length)
    val end = selectionEnd.coerceIn(0, text.length)
    val low = minOf(start, end)
    val high = maxOf(start, end)
    val first = lineStart(text, low)
    val last = lineStart(text, if (high > low) high - 1 else high)
    val starts = lineStarts(text, first, last)

    val removals = starts.mapNotNull { lineStart ->
        val remove = when {
            text.startsWith(indent, lineStart) -> indent.length
            text.startsWith(" ", lineStart) -> 1
            else -> 0
        }
        if (remove > 0) lineStart to remove else null
    }
    if (removals.isEmpty()) return YamlEdit(text, start, end)

    val builder = StringBuilder(text)
    removals.asReversed().forEach { (lineStart, remove) -> builder.delete(lineStart, lineStart + remove) }

    fun shift(position: Int): Int {
        val removedBefore = removals.sumOf { (lineStart, remove) ->
            if (lineStart < position) remove else 0
        }
        return (position - removedBefore).coerceAtLeast(first)
    }

    return YamlEdit(builder.toString(), shift(start), shift(end))
}

private fun lineStart(text: String, position: Int): Int =
    if (position <= 0) 0 else text.lastIndexOf('\n', position - 1) + 1

private fun lineStarts(text: String, first: Int, last: Int): List<Int> {
    val result = mutableListOf<Int>()
    var position = first
    while (position <= last) {
        result += position
        val newline = text.indexOf('\n', position)
        if (newline < 0) break
        position = newline + 1
    }
    return result
}
