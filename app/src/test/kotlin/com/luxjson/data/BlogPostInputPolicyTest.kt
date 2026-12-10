package com.luxjson.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlogPostInputPolicyTest {
    private val validContent = "Post content"
    
    private fun validPost(
        title: String = "A valid title",
        excerpt: String = "A short excerpt",
        content: String = validContent,
        cover: String = "https://images.example.com/cover.webp"
    ) = BlogPostInputPolicy.isValid(title, excerpt, content, cover)

    @Test
    fun acceptsTheExactApiLengthLimits() {
        assertTrue(validPost(title = "t".repeat(180)))
        assertTrue(validPost(excerpt = "e".repeat(500)))
        assertTrue(validPost(content = "c".repeat(80_000)))
        val coverPrefix = "https://images.example.com/"
        assertTrue(validPost(cover = coverPrefix + "a".repeat(2_048 - coverPrefix.length)))
    }

    @Test
    fun rejectsValuesBeyondTheApiLengthLimits() {
        assertFalse(validPost(title = "t".repeat(181)))
        assertFalse(validPost(excerpt = "e".repeat(501)))
        assertFalse(validPost(content = "c".repeat(80_001)))
        val coverPrefix = "https://images.example.com/"
        assertFalse(validPost(cover = coverPrefix + "a".repeat(2_049 - coverPrefix.length)))
    }

    @Test
    fun requiresTitleAndNonBlankContent() {
        assertFalse(validPost(title = "  "))
        assertFalse(validPost(content = "  \n\t"))
    }

    @Test
    fun acceptsOnlyHttpsOrSameOriginAbsoluteCoverPaths() {
        assertTrue(validPost(cover = ""))
        assertTrue(validPost(cover = "/assets/cover.webp"))
        assertFalse(validPost(cover = "//attacker.example/cover.webp"))
        assertFalse(validPost(cover = "/\\\\attacker.example/cover.webp"))
        assertFalse(validPost(cover = "http://images.example.com/cover.webp"))
        assertFalse(validPost(cover = "javascript:alert(1)"))
        assertFalse(validPost(cover = "https://user:password@images.example.com/cover.webp"))
        assertFalse(validPost(cover = "not a URL"))
    }
}
