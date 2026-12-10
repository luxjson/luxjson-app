package com.luxjson.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleasePolicyTest {
    @Test
    fun comparesNumericReleaseVersions() {
        assertTrue(ReleasePolicy.isNewerVersion("1.0.3", "1.0.2"))
        assertTrue(ReleasePolicy.isNewerVersion("v2.0", "1.99.9"))
        assertFalse(ReleasePolicy.isNewerVersion("1.0.1", "1.0.2"))
        assertFalse(ReleasePolicy.isNewerVersion("1.0.2", "1.0.2"))
        assertFalse(ReleasePolicy.isNewerVersion("1.0.3-beta", "1.0.2"))
        assertFalse(ReleasePolicy.isNewerVersion("latest", "1.0.2"))
    }

    @Test
    fun acceptsOnlyTrustedSha256ApkAssets() {
        val digest = "sha256:" + "a".repeat(64)
        assertTrue(
            ReleasePolicy.isValidApkAsset(
                "luxjson-1-0-3.apk",
                "https://github.com/luxjson/luxjson-app/releases/download/1.0.3/luxjson-1-0-3.apk",
                1000L,
                digest
            )
        )
        assertFalse(ReleasePolicy.isValidApkAsset("payload.zip", "https://github.com/luxjson/luxjson-app/releases/download/1/payload.zip", 1000L, digest))
        assertFalse(ReleasePolicy.isValidApkAsset("app.apk", "http://github.com/luxjson/luxjson-app/releases/download/1/app.apk", 1000L, digest))
        assertFalse(ReleasePolicy.isValidApkAsset("app.apk", "https://attacker.example/app.apk", 1000L, digest))
        assertFalse(ReleasePolicy.isValidApkAsset("app.apk", "https://github.com/attacker/repo/releases/download/1/app.apk", 1000L, digest))
        assertFalse(ReleasePolicy.isValidApkAsset("app.apk", "https://github.com/luxjson/luxjson-app/releases/download/1/app.apk", 1000L, "sha256:bad"))
        assertFalse(ReleasePolicy.isValidApkAsset("app.apk", "https://github.com/luxjson/luxjson-app/releases/download/1/app.apk", 250L * 1024L * 1024L, digest))
    }

    @Test
    fun acceptsOnlyHttpsRedirectsToTrustedGitHubAssetHosts() {
        assertTrue(ReleasePolicy.isTrustedReleaseRedirect("https://release-assets.githubusercontent.com/assets/file.apk?token=abc"))
        assertTrue(ReleasePolicy.isTrustedReleaseRedirect("https://objects.githubusercontent.com/assets/file.apk"))
        assertTrue(ReleasePolicy.isTrustedReleaseRedirect("https://github-releases.githubusercontent.com/assets/file.apk"))
        assertTrue(ReleasePolicy.isTrustedReleaseRedirect("https://github.com:443/luxjson/luxjson-app/releases/download/1.0.3/app.apk"))

        assertFalse(ReleasePolicy.isTrustedReleaseRedirect("http://release-assets.githubusercontent.com/assets/file.apk"))
        assertFalse(ReleasePolicy.isTrustedReleaseRedirect("https://attacker.example/assets/file.apk"))
        assertFalse(ReleasePolicy.isTrustedReleaseRedirect("https://release-assets.githubusercontent.com:8443/assets/file.apk"))
        assertFalse(ReleasePolicy.isTrustedReleaseRedirect("https://user@release-assets.githubusercontent.com/assets/file.apk"))
        assertFalse(ReleasePolicy.isTrustedReleaseRedirect("not a URL"))
    }

    @Test
    fun rejectsOverflowingRemoteVersionSegmentsWithoutThrowing() {
        assertFalse(ReleasePolicy.isNewerVersion("999999999999999999999.0", "1.0"))
        assertFalse(ReleasePolicy.isNewerVersion("1.0", "999999999999999999999.0"))
    }
}
