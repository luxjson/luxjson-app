package com.luxjson.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GithubUsernamePolicyTest {
    @Test
    fun normalizesWhitespaceAndLeadingAtSign() {
        assertEquals("octocat", GithubUsernamePolicy.normalize("  @octocat  "))
    }

    @Test
    fun blankInputResetsToTheDefaultPortfolioAccount() {
        assertEquals("luxjson", GithubUsernamePolicy.normalize("  "))
        assertTrue(GithubUsernamePolicy.isValid(""))
    }

    @Test
    fun acceptsGitHubUsernameCharactersAndMaximumLength() {
        assertTrue(GithubUsernamePolicy.isValid("octocat"))
        assertTrue(GithubUsernamePolicy.isValid("octo-cat"))
        assertTrue(GithubUsernamePolicy.isValid("a".repeat(39)))
        assertFalse(GithubUsernamePolicy.isValid("a".repeat(40)))
    }

    @Test
    fun rejectsPathsHostsAndMalformedHyphenPlacement() {
        listOf(
            "-octocat",
            "octocat-",
            "octo--cat",
            "octocat/example",
            "octocat.example",
            "octocat?tab=repositories",
            "octocat\\\n",
            "üser"
        ).forEach { assertFalse("Accepted invalid username: $it", GithubUsernamePolicy.isValid(it)) }
    }
}
