package com.luxjson.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class BlogContentNormalizerTest {
    @Test
    fun markdownWithoutHtmlTagsRemainsUnchanged() {
        val markdown = "# Heading\n\n**Bold** paragraph &amp; 1 < 2"
        assertEquals(markdown, BlogContentNormalizer.normalize(markdown))
    }

    @Test
    fun convertsHtmlBlocksAndInlineMarkersToLegacyMarkdownFormat() {
        val html = """<h2>News &amp; updates</h2><p><strong>Important</strong> text<br/>next line</p><p><b>Bold</b>, <em>italic</em>, <i>italic alt</i></p><ul><li>First</li><li>Second</li></ul><ol><li>Third</li></ol><blockquote>Quoted</blockquote><pre><code>code</code></pre>"""
        val expected = listOf(
            "## News & updates",
            "",
            "**Important** text",
            "next line",
            "",
            "**Bold**, *italic*, *italic alt*",
            "",
            "• First",
            "• Second",
            "",
            "• Third",
            "",
            "> Quoted",
            "",
            0x60.toChar() + "code" + 0x60.toChar()
        ).joinToString("\n")

        assertEquals(expected, BlogContentNormalizer.normalize(html))
    }

    @Test
    fun convertsAllFourHeadingLevels() {
        val html = "<h1>One</h1><h2>Two</h2><h3>Three</h3><h4>Four</h4>"
        val expected = "# One\n\n## Two\n\n### Three\n\n#### Four"

        assertEquals(expected, BlogContentNormalizer.normalize(html))
    }

    @Test
    fun removesScriptAndStyleElementContents() {
        val html = """<p>Visible</p><SCRIPT>alert("do not show")</SCRIPT><style>.private { color: red; }</style>"""
        val result = BlogContentNormalizer.normalize(html)

        assertEquals("Visible", result)
        assertFalse(result.contains("alert"))
        assertFalse(result.contains("private"))
    }

    @Test
    fun decodesNamedAndNumericEntitiesButPreservesUnknownOrInvalidOnes() {
        val html = "<p>&amp; &apos; &gt; &lt; &nbsp; &quot; &#39; &#169; &#x1F680; &copy; &#x110000;</p>"
        val expected = "& ' > <   \" ' © 🚀 &copy; &#x110000;"

        assertEquals(expected, BlogContentNormalizer.normalize(html))
    }

    @Test
    fun normalizesTrailingWhitespaceAndExcessiveBlankLines() {
        val html = "<p> Alpha   </p>\n\n\n<h4>Beta</h4>"

        assertEquals("Alpha\n\n#### Beta", BlogContentNormalizer.normalize(html))
    }

    @Test
    fun handlesNullEmptyAndMalformedInput() {
        assertEquals("", BlogContentNormalizer.normalize(null))
        assertEquals("", BlogContentNormalizer.normalize(""))
        assertEquals("<p", BlogContentNormalizer.normalize("<p"))
    }
}
