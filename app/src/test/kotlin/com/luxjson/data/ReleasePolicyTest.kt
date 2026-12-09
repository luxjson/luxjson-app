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
}
