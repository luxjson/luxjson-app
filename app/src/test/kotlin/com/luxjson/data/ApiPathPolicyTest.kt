package com.luxjson.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiPathPolicyTest {
    @Test fun allowsOnlyRelativeApiPaths() {
        assertTrue(ApiPathPolicy.isSafeRelativePath("/health"))
        assertTrue(ApiPathPolicy.isSafeRelativePath("/community/posts?limit=20&offset=0"))
        assertFalse(ApiPathPolicy.isSafeRelativePath("https://attacker.example/api"))
        assertFalse(ApiPathPolicy.isSafeRelativePath("//attacker.example/path"))
        assertFalse(ApiPathPolicy.isSafeRelativePath("/../auth"))
        assertFalse(ApiPathPolicy.isSafeRelativePath("/community/${0.toChar()}posts"))
        assertFalse(ApiPathPolicy.isSafeRelativePath("/\\\\attacker.example"))
    }
}
