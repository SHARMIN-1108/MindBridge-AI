package com.example.mindbridge.ui.companion

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/**
 * Pure-Kotlin + Compose AnnotatedString formatter for AI Companion replies.
 * Renders **bold**, *italic*, # headings, - / * bullet lists, numbered lists,
 * and paragraph breaks cleanly without altering the underlying answer content.
 */
object CompanionMarkdownFormatter {

    sealed class InlineSegment {
        data class Plain(val text: String) : InlineSegment()
        data class Bold(val text: String) : InlineSegment()
        data class Italic(val text: String) : InlineSegment()
    }

    sealed class MarkdownLine {
        data class Paragraph(val segments: List<InlineSegment>) : MarkdownLine()
        data class Heading(val segments: List<InlineSegment>) : MarkdownLine()
        data class BulletItem(val segments: List<InlineSegment>) : MarkdownLine()
        data class NumberedItem(val number: String, val segments: List<InlineSegment>) : MarkdownLine()
        object Blank : MarkdownLine()
    }

    private val headingRegex = Regex("""^\s{0,3}#{1,6}\s+(.+)$""")
    private val bulletRegex = Regex("""^\s*[-*•]\s+(.+)$""")
    private val numberedRegex = Regex("""^\s*(\d+[.)])\s+(.+)$""")

    fun parseLines(rawText: String): List<MarkdownLine> {
        if (rawText.isEmpty()) return emptyList()
        val normalized = rawText.replace("\r\n", "\n").replace("\r", "\n")
        val rawLines = normalized.split("\n")
        val result = mutableListOf<MarkdownLine>()
        var previousWasBlank = false

        for (line in rawLines) {
            if (line.isBlank()) {
                if (result.isNotEmpty() && !previousWasBlank) {
                    result.add(MarkdownLine.Blank)
                    previousWasBlank = true
                }
                continue
            }
            previousWasBlank = false

            val headingMatch = headingRegex.matchEntire(line)
            if (headingMatch != null) {
                result.add(MarkdownLine.Heading(parseInline(headingMatch.groupValues[1])))
                continue
            }

            val bulletMatch = bulletRegex.matchEntire(line)
            if (bulletMatch != null) {
                result.add(MarkdownLine.BulletItem(parseInline(bulletMatch.groupValues[1])))
                continue
            }

            val numMatch = numberedRegex.matchEntire(line)
            if (numMatch != null) {
                result.add(
                    MarkdownLine.NumberedItem(
                        number = numMatch.groupValues[1],
                        segments = parseInline(numMatch.groupValues[2])
                    )
                )
                continue
            }

            result.add(MarkdownLine.Paragraph(parseInline(line)))
        }

        while (result.lastOrNull() is MarkdownLine.Blank) {
            result.removeAt(result.lastIndex)
        }
        return result
    }

    fun parseInline(line: String): List<InlineSegment> {
        if (line.isEmpty()) return emptyList()
        val segments = mutableListOf<InlineSegment>()
        val plainBuf = StringBuilder()
        var i = 0

        fun flushPlain() {
            if (plainBuf.isNotEmpty()) {
                segments.add(InlineSegment.Plain(plainBuf.toString()))
                plainBuf.clear()
            }
        }

        while (i < line.length) {
            // Bold: **text** or __text__
            if ((line.startsWith("**", i) || line.startsWith("__", i))) {
                val delim = line.substring(i, i + 2)
                val endIdx = line.indexOf(delim, i + 2)
                if (endIdx > i + 2) {
                    val inner = line.substring(i + 2, endIdx)
                    if (inner.isNotBlank()) {
                        flushPlain()
                        segments.add(InlineSegment.Bold(inner))
                        i = endIdx + 2
                        continue
                    }
                }
            }

            // Italic: *text* (avoid matching list/spaces like "2 * 3")
            if (line[i] == '*' && i + 1 < line.length && !line[i + 1].isWhitespace()) {
                val endIdx = line.indexOf('*', i + 1)
                if (endIdx > i + 1 && !line[endIdx - 1].isWhitespace()) {
                    val inner = line.substring(i + 1, endIdx)
                    flushPlain()
                    segments.add(InlineSegment.Italic(inner))
                    i = endIdx + 1
                    continue
                }
            }

            plainBuf.append(line[i])
            i++
        }
        flushPlain()
        return segments
    }

    /**
     * Converts raw text (with optional Markdown) to Compose AnnotatedString for rich rendering.
     */
    fun toAnnotatedString(rawText: String): AnnotatedString {
        val lines = parseLines(rawText)
        if (lines.isEmpty()) return AnnotatedString("")
        return buildAnnotatedString {
            lines.forEachIndexed { idx, line ->
                when (line) {
                    is MarkdownLine.Blank -> append("\n")
                    is MarkdownLine.Heading -> {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            appendSegments(line.segments)
                        }
                    }
                    is MarkdownLine.BulletItem -> {
                        append("•  ")
                        appendSegments(line.segments)
                    }
                    is MarkdownLine.NumberedItem -> {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                            append(line.number)
                            append(" ")
                        }
                        appendSegments(line.segments)
                    }
                    is MarkdownLine.Paragraph -> {
                        appendSegments(line.segments)
                    }
                }
                if (idx < lines.lastIndex && line !is MarkdownLine.Blank) {
                    append("\n")
                }
            }
        }
    }

    private fun AnnotatedString.Builder.appendSegments(segments: List<InlineSegment>) {
        for (seg in segments) {
            when (seg) {
                is InlineSegment.Plain -> append(seg.text)
                is InlineSegment.Bold -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(seg.text)
                    }
                }
                is InlineSegment.Italic -> {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(seg.text)
                    }
                }
            }
        }
    }
}
