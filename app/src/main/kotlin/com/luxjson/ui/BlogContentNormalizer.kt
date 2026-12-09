package com.luxjson.ui

import java.util.Locale

/**
 * Converts HTML blog content to the Markdown-like format used by the native
 * blog renderer. This intentionally mirrors the legacy React normalizer so
 * that headings, lists, quotes and inline markers render consistently.
 */
object BlogContentNormalizer {
    private val htmlTag = Regex("""</?[a-z][^>]*>""", RegexOption.IGNORE_CASE)
    private val scriptOrStyle = Regex(
        """<(script|style)\b[^>]*>[\s\S]*?</\1\s*>""",
        RegexOption.IGNORE_CASE
    )
    private val breakTag = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE)
    private val h1Open = Regex("""<h1\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val h1Close = Regex("""</h1\s*>""", RegexOption.IGNORE_CASE)
    private val h2Open = Regex("""<h2\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val h2Close = Regex("""</h2\s*>""", RegexOption.IGNORE_CASE)
    private val h3Open = Regex("""<h3\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val h3Close = Regex("""</h3\s*>""", RegexOption.IGNORE_CASE)
    private val h4Open = Regex("""<h4\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val h4Close = Regex("""</h4\s*>""", RegexOption.IGNORE_CASE)
    private val paragraphOpen = Regex("""<p\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val paragraphClose = Regex("""</p\s*>""", RegexOption.IGNORE_CASE)
    private val listItemOpen = Regex("""<li\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val listItemClose = Regex("""</li\s*>""", RegexOption.IGNORE_CASE)
    private val listTags = Regex("""</?(?:ul|ol)\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val quoteOpen = Regex("""<blockquote\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val quoteClose = Regex("""</blockquote\s*>""", RegexOption.IGNORE_CASE)
    private val preOpen = Regex("""<pre\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val preClose = Regex("""</pre\s*>""", RegexOption.IGNORE_CASE)
    private val boldOpen = Regex("""<(?:strong|b)\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val boldClose = Regex("""</(?:strong|b)\s*>""", RegexOption.IGNORE_CASE)
    private val italicOpen = Regex("""<(?:em|i)\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val italicClose = Regex("""</(?:em|i)\s*>""", RegexOption.IGNORE_CASE)
    private val codeOpen = Regex("""<code\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val codeClose = Regex("""</code\s*>""", RegexOption.IGNORE_CASE)
    private val anyTag = Regex("""<[^>]*>""")
    private val trailingHorizontalWhitespace = Regex("""[ \t]+\n""")
    private val repeatedLineBreaks = Regex("""\n{3,}""")
    private val htmlEntity = Regex("""&(#x[\da-f]+|#\d+|[a-z]+);""", RegexOption.IGNORE_CASE)
    private val codeMarker = 0x60.toChar().toString()

    private val namedEntities = mapOf(
        "amp" to "&",
        "apos" to "'",
        "gt" to ">",
        "lt" to "<",
        "nbsp" to " ",
        "quot" to "\"",
        "#39" to "'"
    )

    fun normalize(value: String?): String {
        val source = value.orEmpty()
        if (!htmlTag.containsMatchIn(source)) return source

        val markdown = source
            .replace(scriptOrStyle, "")
            .replace(breakTag, "\n")
            .replace(h1Open, "\n\n# ")
            .replace(h1Close, "\n\n")
            .replace(h2Open, "\n\n## ")
            .replace(h2Close, "\n\n")
            .replace(h3Open, "\n\n### ")
            .replace(h3Close, "\n\n")
            .replace(h4Open, "\n\n#### ")
            .replace(h4Close, "\n\n")
            .replace(paragraphOpen, "")
            .replace(paragraphClose, "\n\n")
            .replace(listItemOpen, "\n• ")
            .replace(listItemClose, "")
            .replace(listTags, "\n")
            .replace(quoteOpen, "\n> ")
            .replace(quoteClose, "\n\n")
            .replace(preOpen, "\n\n")
            .replace(preClose, "\n\n")
            .replace(boldOpen, "**")
            .replace(boldClose, "**")
            .replace(italicOpen, "*")
            .replace(italicClose, "*")
            .replace(codeOpen, codeMarker)
            .replace(codeClose, codeMarker)
            .replace(anyTag, "")
            .replace(trailingHorizontalWhitespace, "\n")
            .replace(repeatedLineBreaks, "\n\n")
            .trim()

        return decodeHtmlEntities(markdown)
    }

    private fun decodeHtmlEntities(value: String): String =
        htmlEntity.replace(value) { match ->
            val entity = match.groupValues[1].lowercase(Locale.ROOT)
            namedEntities[entity] ?: decodeCodePoint(entity) ?: match.value
        }

    private fun decodeCodePoint(entity: String): String? {
        val codePoint = when {
            entity.startsWith("#x") -> entity.substring(2).toLongOrNull(16)
            entity.startsWith("#") -> entity.substring(1).toLongOrNull(10)
            else -> null
        } ?: return null

        if (codePoint !in 0L..0x10FFFFL) return null

        return runCatching {
            String(Character.toChars(codePoint.toInt()))
        }.getOrNull()
    }
}
