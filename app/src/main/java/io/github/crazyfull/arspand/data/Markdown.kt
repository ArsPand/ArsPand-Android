package io.github.crazyfull.arspand.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

/**
 * The Markdown subset of the notices (docs/VPN_APP_API.md 6.3), nothing more:
 *   # / ## / ### headings, **bold**, *italic* or _italic_, ~~strike~~, `code`, [text](url) with http, https, tg, mailto,
 *   "- item" / "* item" bullets, "> text" quotes, blank line = new paragraph. HTML is never interpreted.
 * Links carry the string annotation tag [LINK_TAG] with the URL.
 */
object Markdown {
    const val LINK_TAG = "URL"

    private val allowedSchemes = listOf("http://", "https://", "tg:", "mailto:")

    fun render(source: String, linkColor: Color, codeBackground: Color): AnnotatedString {
        val builder = AnnotatedString.Builder()
        val lines = source.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        var first = true
        for (raw in lines) {
            if (!first)
                builder.append("\n")
            first = false

            val line = raw
            val heading = headingLevel(line)
            when {
                heading > 0 -> {
                    val size = when (heading) { 1 -> 22.sp; 2 -> 19.sp; else -> 17.sp }
                    builder.pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = size))
                    inline(builder, line.substring(heading + 1), linkColor, codeBackground)
                    builder.pop()
                }
                line.startsWith("- ") || line.startsWith("* ") -> {
                    builder.append("• ")
                    inline(builder, line.substring(2), linkColor, codeBackground)
                }
                line.startsWith("> ") -> {
                    builder.pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    builder.append("▎ ")
                    inline(builder, line.substring(2), linkColor, codeBackground)
                    builder.pop()
                }
                else -> inline(builder, line, linkColor, codeBackground)
            }
        }
        return builder.toAnnotatedString()
    }

    /** The scheme of a link is checked here: anything else (javascript:) is shown as plain text. */
    fun isAllowedLink(url: String): Boolean {
        val lower = url.trim().lowercase()
        return allowedSchemes.any { lower.startsWith(it) }
    }

    private fun headingLevel(line: String): Int {
        var n = 0
        while (n < line.length && line[n] == '#')
            n++
        return if (n in 1..3 && n < line.length && line[n] == ' ') n else 0
    }

    private fun inline(b: AnnotatedString.Builder, text: String, linkColor: Color, codeBackground: Color) {
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (text.startsWith("**", i)) {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    b.pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    inline(b, text.substring(i + 2, end), linkColor, codeBackground)
                    b.pop()
                    i = end + 2
                    continue
                }
            }
            if (text.startsWith("~~", i)) {
                val end = text.indexOf("~~", i + 2)
                if (end > i + 2) {
                    b.pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                    inline(b, text.substring(i + 2, end), linkColor, codeBackground)
                    b.pop()
                    i = end + 2
                    continue
                }
            }
            if (c == '`') {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    b.pushStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground))
                    b.append(text.substring(i + 1, end))
                    b.pop()
                    i = end + 1
                    continue
                }
            }
            if ((c == '*' || c == '_') && (c == '*' || i == 0 || !text[i - 1].isLetterOrDigit())) {
                val end = text.indexOf(c, i + 1)
                if (end > i + 1 && text[i + 1] != ' ') {
                    b.pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    inline(b, text.substring(i + 1, end), linkColor, codeBackground)
                    b.pop()
                    i = end + 1
                    continue
                }
            }
            if (c == '[') {
                val close = text.indexOf("](", i + 1)
                val end = if (close > 0) text.indexOf(')', close + 2) else -1
                if (close > i && end > close) {
                    val label = text.substring(i + 1, close)
                    val url = text.substring(close + 2, end).trim()
                    if (isAllowedLink(url)) {
                        b.pushStringAnnotation(LINK_TAG, url)
                        b.pushStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
                        b.append(label)
                        b.pop()
                        b.pop()
                    } else {
                        b.append(label)
                    }
                    i = end + 1
                    continue
                }
            }
            b.append(c)
            i++
        }
    }
}
