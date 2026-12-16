package id.laporin.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle

/** Render format WhatsApp (*tebal*, _miring_, ~coret~) untuk pratinjau. */
fun whatsappAnnotated(text: String): AnnotatedString = buildAnnotatedString {
    val regex = Regex("""(?<![\w*_~])([*_~])(?!\s)(.+?)(?<!\s)\1(?![\w*_~])""")
    text.lines().forEachIndexed { i, line ->
        if (i > 0) append("\n")
        var last = 0
        regex.findAll(line).forEach { m ->
            append(line.substring(last, m.range.first))
            val style = when (m.groupValues[1]) {
                "*" -> SpanStyle(fontWeight = FontWeight.Bold)
                "_" -> SpanStyle(fontStyle = FontStyle.Italic)
                else -> SpanStyle(textDecoration = TextDecoration.LineThrough)
            }
            withStyle(style) { append(m.groupValues[2]) }
            last = m.range.last + 1
        }
        append(line.substring(last))
    }
}
