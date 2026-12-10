package com.luxjson.data

import java.net.URI
import java.util.Locale

object ReleasePolicy {
    private const val MAX_APK_BYTES = 200L * 1024L * 1024L
    private val trustedReleaseRedirectHosts = setOf(
        "github.com",
        "release-assets.githubusercontent.com",
        "objects.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    fun isTrustedReleaseRedirect(url: String): Boolean {
        val parsed = runCatching { URI(url) }.getOrNull() ?: return false
        val host = parsed.host?.lowercase(Locale.ROOT) ?: return false
        return parsed.scheme.equals("https", ignoreCase = true) &&
            host in trustedReleaseRedirectHosts &&
            parsed.userInfo == null &&
            (parsed.port == -1 || parsed.port == 443)
    }

    fun isNewerVersion(candidate: String, installed: String): Boolean {
        fun parts(value: String): List<Int>? {
            val match = Regex("^[vV]?(\\d+(?:\\.\\d+){0,2})$").matchEntire(value.trim()) ?: return null
            val segments = match.groupValues[1].split('.').map { it.toIntOrNull() ?: return null }
            return segments + listOf(0, 0)
        }
        val next = parts(candidate) ?: return false
        val current = parts(installed) ?: return false
        for (index in 0..2) {
            if (next[index] > current[index]) return true
            if (next[index] < current[index]) return false
        }
        return false
    }

    fun isValidApkAsset(name: String, url: String, size: Long, digest: String): Boolean {
        if (!name.endsWith(".apk", ignoreCase = true)) return false
        if (size !in 1L..MAX_APK_BYTES) return false
        if (!Regex("^sha256:[0-9a-fA-F]{64}$").matches(digest.trim())) return false
        val parsed = runCatching { URI(url) }.getOrNull() ?: return false
        return parsed.scheme.equals("https", ignoreCase = true) &&
            parsed.host.equals("github.com", ignoreCase = true) &&
            parsed.userInfo == null &&
            parsed.rawQuery == null &&
            parsed.rawFragment == null &&
            (parsed.port == -1 || parsed.port == 443) &&
            parsed.path.startsWith("/luxjson/luxjson-app/releases/download/")
    }
}
