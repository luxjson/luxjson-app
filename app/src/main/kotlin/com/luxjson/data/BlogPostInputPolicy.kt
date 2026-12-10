package com.luxjson.data

import java.net.URI

/**
 * Mirrors the public Blog API validation limits so invalid drafts are rejected before a request.
 */
object BlogPostInputPolicy {
    fun isValid(
        title: String,
        excerpt: String,
        content: String,
        coverImage: String
    ): Boolean {
        val cleanTitle = title.trim()
        val cleanExcerpt = excerpt.trim()
        val cleanCover = coverImage.trim()

        return cleanTitle.length in 1..180 &&
            cleanExcerpt.length <= 500 &&
            content.isNotBlank() &&
            content.length <= 80_000 &&
            cleanCover.length <= 2_048 &&
            isValidCoverImage(cleanCover)
    }

    private fun isValidCoverImage(value: String): Boolean {
        if (value.isEmpty()) return true
        if (value.any { it.code < 0x20 || it.code == 0x7f || it.code == 92 }) return false
        if (value.startsWith("/")) return !value.startsWith("//")

        val uri = runCatching { URI(value) }.getOrNull() ?: return false
        return uri.scheme.equals("https", ignoreCase = true) &&
            !uri.host.isNullOrBlank() &&
            uri.userInfo == null
    }
}
