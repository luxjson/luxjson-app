package com.luxjson.data

/**
 * Validates GitHub account names before they are used in profile and repository URLs.
 * GitHub usernames are 1–39 ASCII letters/digits with single hyphens between segments.
 */
object GithubUsernamePolicy {
    const val DEFAULT_USERNAME = "luxjson"

    private val usernamePattern = Regex("^[A-Za-z0-9]+(?:-[A-Za-z0-9]+)*$")

    fun normalize(value: String): String =
        value.trim().removePrefix("@").ifBlank { DEFAULT_USERNAME }

    fun isValid(value: String): Boolean {
        val username = normalize(value)
        return username.length in 1..39 && usernamePattern.matches(username)
    }
}
