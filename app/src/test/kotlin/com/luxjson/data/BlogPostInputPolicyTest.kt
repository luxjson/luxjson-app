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
        assertTrue(validPost(cover = "https://images.example.com/" + "a".repeat(2_012)))
    }

    @Test
    fun rejectsValuesBeyondTheApiLengthLimits() {
        assertFalse(validPost(title = "t".repeat(181)))
        assertFalse(validPost(excerpt = "e".repeat(501)))
        assertFalse(validPost(content = "c".repeat(80_001)))
        assertFalse(validPost(cover = "https://images.example.com/" + "a".repeat(2_013)))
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
        assertFalse(validPost(cover = "http://images.example.com/cover.webp"))
        assertFalse(validPost(cover = "javascript:alert(1)"))
        assertFalse(validPost(cover = "https://user:password@images.example.com/cover.webp"))
        assertFalse(validPost(cover = "not a URL"))
    }
}
