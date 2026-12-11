package com.luxjson.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityLikeResultTest {
    private fun post() = CommunityPost(
        id = 7L,
        authorId = 42L,
        authorName = "Tester",
        registrationNumber = "1001",
        isAdmin = false,
        content = "Hello",
        createdAt = "2026-12-10T00:00:00Z",
        likes = 4,
        likedByMe = false,
        canDelete = false
    )

    @Test
    fun parsesServerLikeStateAndCountFromDataEnvelope() {
        val result = CommunityLikeResult.fromResponse(
            JSONObject("""{"success":true,"data":{"liked":true,"likes_count":5}}""")
        )
        val updated = post().withLikeResult(result)
        assertTrue(updated.likedByMe)
        assertEquals(5, updated.likes)
    }

    @Test
    fun parsesUnlikeStateAndZeroCountFromRootResponse() {
        val result = CommunityLikeResult.fromResponse(
            JSONObject("""{"success":true,"liked":false,"likes_count":0}""")
        )
        val updated = post().withLikeResult(result)
        assertFalse(updated.likedByMe)
        assertEquals(0, updated.likes)
    }

    @Test
    fun missingOrInvalidLikeFieldsPreserveExistingPostState() {
        val result = CommunityLikeResult.fromResponse(
            JSONObject("""{"success":true,"data":{"likes_count":-1}}""")
        )
        val updated = post().withLikeResult(result)
        assertFalse(updated.likedByMe)
        assertEquals(4, updated.likes)
    }
}
