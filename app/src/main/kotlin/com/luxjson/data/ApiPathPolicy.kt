package com.luxjson.data

object ApiPathPolicy {
    fun isSafeRelativePath(path: String): Boolean =
        path.startsWith("/") &&
            !path.startsWith("//") &&
            !path.contains("..") &&
            !path.contains('\\') &&
            !path.any { it.code < 0x20 || it.code == 0x7f } &&
            !Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:").containsMatchIn(path)
}
