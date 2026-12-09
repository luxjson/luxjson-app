package com.luxjson.data

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import com.luxjson.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class ApiFailure(val status: Int, message: String, val invalidatesSession: Boolean = false) : IOException(message)

class AppRepository(context: Context) {
    private val appContext = context.applicationContext
    private val sessions = SecureTokenStore(context)
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .writeTimeout(18, TimeUnit.SECONDS)
        .callTimeout(22, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun tokenExists(): Boolean = withContext(Dispatchers.IO) { sessions.read() != null }

    suspend fun login(username: String, password: String): AuthSession = withContext(Dispatchers.IO) {
        val body = JSONObject().put("username", username.trim()).put("password", password)
        val result = apiRequest("/community/auth/login", "POST", body, auth = false)
        val token = result.optString("token")
        if (token.isBlank()) throw IOException(result.optString("message", "Login failed."))
        sessions.save(token)
        val user = result.optJSONObject("user") ?: result.optJSONObject("admin") ?: JSONObject()
        AuthSession(
            token = token,
            role = result.optString("role", "user"),
            id = user.optLong("id").takeIf { it > 0 },
            name = user.optString("name"),
            username = user.optString("username", username.trim()),
            avatarUrl = user.optString("avatar_url"),
            registrationNumber = user.optString("registration_number")
        )
    }

    suspend fun register(name: String, username: String, password: String, confirmPassword: String) {
        withContext(Dispatchers.IO) {
            val body = JSONObject()
                .put("name", name.trim())
                .put("username", username.trim())
                .put("password", password)
                .put("confirmPassword", confirmPassword)
            apiRequest("/community/auth/register", "POST", body, auth = false)
        }
    }

    suspend fun logout() = withContext(Dispatchers.IO) { sessions.clear() }

    suspend fun fetchProfile(username: String): GithubProfile = withContext(Dispatchers.IO) {
        val clean = username.trim().removePrefix("@").ifBlank { "luxjson" }
        val data = externalJson("https://api.github.com/users/${Uri.encode(clean)}")
        GithubProfile(
            name = data.optString("name").ifBlank { clean },
            username = data.optString("login", clean),
            avatarUrl = data.optString("avatar_url"),
            bio = data.optString("bio"),
            publicRepos = data.optInt("public_repos"),
            followers = data.optInt("followers"),
            following = data.optInt("following"),
            htmlUrl = data.optString("html_url", "https://github.com/$clean")
        )
    }

    suspend fun fetchProjects(username: String): List<Project> = withContext(Dispatchers.IO) {
        val clean = username.trim().removePrefix("@").ifBlank { "luxjson" }
        val array = externalArray(
            "https://api.github.com/users/${Uri.encode(clean)}/repos?per_page=100&sort=pushed"
        )
        buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                if (item.optBoolean("fork")) continue
                val owner = item.optJSONObject("owner")
                add(
                    Project(
                        id = item.optLong("id"),
                        name = item.optString("name"),
                        description = item.optString("description"),
                        language = item.optString("language"),
                        stars = item.optInt("stargazers_count"),
                        forks = item.optInt("forks_count"),
                        openIssues = item.optInt("open_issues_count"),
                        avatarUrl = owner?.optString("avatar_url").orEmpty(),
                        htmlUrl = item.optString("html_url"),
                        updatedAt = item.optString("updated_at").ifBlank { item.optString("pushed_at") },
                        homepage = item.optString("homepage"),
                        topics = item.optJSONArray("topics")?.let { topics ->
                            buildList {
                                for (topicIndex in 0 until topics.length()) {
                                    val topic = topics.optString(topicIndex)
                                    if (topic.isNotBlank()) add(topic)
                                }
                            }
                        }.orEmpty(),
                        pushedAt = item.optString("pushed_at")
                    )
                )
            }
        }.sortedByDescending { it.pushedAt }
    }

    suspend fun fetchBlogPosts(): List<BlogPost> = withContext(Dispatchers.IO) {
        val json = apiRequest("/blog/posts?limit=10&publishedOnly=true", auth = false)
        parseBlogPosts(findArray(json, "posts", "data"))
    }

    suspend fun fetchBlogPost(slug: String): BlogPost = withContext(Dispatchers.IO) {
        val safeSlug = Uri.encode(slug)
        val json = apiRequest("/blog/posts/$safeSlug", auth = false)
        val item = json.optJSONObject("post") ?: json.optJSONObject("data") ?: json
        parseBlogPost(item)
    }

    suspend fun fetchCommunityPosts(): List<CommunityPost> = withContext(Dispatchers.IO) {
        val json = apiRequest("/community/posts?limit=30&offset=0", auth = true, allowMissingSession = true)
        parseCommunityPosts(findArray(json, "posts", "data"))
    }

    suspend fun createCommunityPost(content: String) = withContext(Dispatchers.IO) {
        apiRequest("/community/posts", "POST", JSONObject().put("content", content.trim()))
    }

    suspend fun likePost(id: Long) = withContext(Dispatchers.IO) {
        apiRequest("/community/posts/$id/like", "POST", JSONObject())
    }

    suspend fun reportPost(id: Long, reason: String) = withContext(Dispatchers.IO) {
        apiRequest("/community/posts/$id/report", "POST", JSONObject().put("reason", reason))
    }

    suspend fun deleteCommunityPost(id: Long) = withContext(Dispatchers.IO) {
        apiRequest("/community/posts/$id", "DELETE")
    }

    suspend fun fetchCurrentUser(): JSONObject = withContext(Dispatchers.IO) {
        apiRequest("/community/auth/me", auth = true)
    }

    suspend fun restoreSession(): AuthSession? = withContext(Dispatchers.IO) {
        val token = sessions.read() ?: return@withContext null
        try {
            val result = apiRequest("/community/auth/me", auth = true)
            val profile = result.optJSONObject("user")
                ?: result.optJSONObject("admin")
                ?: result.optJSONObject("data")
                ?: result
            val role = result.optString("role", if (result.has("admin")) "admin" else "user")
            AuthSession(
                token = token,
                role = role,
                id = profile.optLong("id").takeIf { it > 0 },
                name = profile.optString("name"),
                username = profile.optString("username"),
                avatarUrl = profile.optString("avatar_url"),
                registrationNumber = profile.optString("registration_number")
            )
        } catch (error: ApiFailure) {
            if (error.invalidatesSession) sessions.clear()
            NativeDebugLog.record("WARNING", "session-restore", error.message ?: "Session restore failed.")
            null
        } catch (error: Exception) {
            // A timeout or server outage is not proof that the saved token is invalid.
            // Keep it so the next app launch can retry session restoration.
            NativeDebugLog.record("WARNING", "session-restore", error.message ?: error.javaClass.simpleName)
            null
        }
    }

    suspend fun updateProfile(name: String, username: String, avatarUrl: String): JSONObject = withContext(Dispatchers.IO) {
        apiRequest(
            "/community/auth/profile",
            "PUT",
            JSONObject().put("name", name.trim()).put("username", username.trim()).put("avatar_url", avatarUrl.trim())
        )
    }

    suspend fun latestRelease(): JSONObject = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("https://api.github.com/repos/luxjson/luxjson-app/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .get()
            .build()
        val updateClient = client.newBuilder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .callTimeout(7, TimeUnit.SECONDS)
            .build()
        updateClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw ApiFailure(response.code, "GitHub release check returned HTTP ${response.code}.")
            JSONObject(raw)
        }
    }
    suspend fun downloadAndVerifyUpdate(
        update: AppUpdate,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val maxApkBytes = 200L * 1024L * 1024L
        require(update.assetSize in 1L..maxApkBytes) { "The APK size is outside the permitted limit." }
        require(update.assetName.endsWith(".apk", ignoreCase = true)) { "The GitHub release asset is not an APK." }
        val expectedDigest = Regex("^sha256:([0-9a-fA-F]{64})$")
            .matchEntire(update.sha256.trim())
            ?.groupValues?.get(1)?.lowercase()
            ?: throw IOException("GitHub did not provide a valid SHA-256 digest for this APK.")

        val allowedHosts = setOf(
            "github.com",
            "release-assets.githubusercontent.com",
            "objects.githubusercontent.com",
            "github-releases.githubusercontent.com"
        )
        var url = update.assetUrl.toHttpUrlOrNull()
            ?: throw IOException("The release download URL is invalid.")
        require(url.scheme == "https" && url.host == "github.com" && url.username.isEmpty() && url.password.isEmpty()) {
            "The initial release URL is not a trusted GitHub URL."
        }
        require(url.encodedPath.startsWith("/luxjson/luxjson-app/releases/download/")) {
            "The release URL does not belong to this app's GitHub repository."
        }

        val downloadClient = client.newBuilder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(3, TimeUnit.MINUTES)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
        val updateDirectory = File(appContext.cacheDir, "updates")
        if (!updateDirectory.exists() && !updateDirectory.mkdirs()) {
            throw IOException("Could not create the update cache directory.")
        }
        val safeVersion = update.version.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val apkFile = File(updateDirectory, "luxjson-" + safeVersion + ".apk")
        if (apkFile.exists() && !apkFile.delete()) {
            throw IOException("Could not replace the previous cached update.")
        }

        var downloaded = false
        try {
            for (redirectCount in 0..3) {
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/octet-stream")
                    .get()
                    .build()
                downloadClient.newCall(request).execute().use { response ->
                    if (response.isRedirect) {
                        if (redirectCount == 3) throw IOException("The GitHub asset redirected too many times.")
                        val location = response.header("Location")
                            ?: throw IOException("GitHub returned a redirect without a destination.")
                        val nextUrl = url.resolve(location)
                            ?: throw IOException("GitHub returned an invalid redirect destination.")
                        require(
                            nextUrl.scheme == "https" &&
                            nextUrl.username.isEmpty() &&
                            nextUrl.password.isEmpty() &&
                            nextUrl.host in allowedHosts
                        ) {
                            "The APK redirect points to an untrusted host."
                        }
                        url = nextUrl
                    } else {
                        if (response.code != 200) {
                            throw IOException("The APK download failed with HTTP " + response.code + ".")
                        }
                        val body = response.body ?: throw IOException("The APK response is empty.")
                        val contentLength = body.contentLength()
                        if (contentLength > maxApkBytes ||
                            (contentLength >= 0L && contentLength != update.assetSize)
                        ) {
                            throw IOException("The APK response size does not match the GitHub release metadata.")
                        }

                        val digest = MessageDigest.getInstance("SHA-256")
                        var totalBytes = 0L
                        body.byteStream().use { input ->
                            FileOutputStream(apkFile).use { output ->
                                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    totalBytes += count
                                    if (totalBytes > maxApkBytes || totalBytes > update.assetSize) {
                                        throw IOException("The APK exceeds the expected download size.")
                                    }
                                    digest.update(buffer, 0, count)
                                    output.write(buffer, 0, count)
                                    onProgress(
                                        ((totalBytes * 100L) / update.assetSize).toInt().coerceIn(0, 99)
                                    )
                                }
                                output.flush()
                                output.fd.sync()
                            }
                        }
                        if (totalBytes != update.assetSize) {
                            throw IOException("The downloaded APK is incomplete.")
                        }
                        val actualDigest = digest.digest().joinToString("") { "%02x".format(it) }
                        if (actualDigest != expectedDigest) {
                            throw IOException("The APK SHA-256 digest does not match the GitHub release.")
                        }
                        verifyDownloadedApk(apkFile, update)
                        onProgress(100)
                        downloaded = true
                    }
                }
                if (downloaded) break
            }
            if (!downloaded) throw IOException("The APK could not be downloaded.")
            apkFile
        } catch (error: Exception) {
            apkFile.delete()
            throw error
        }
    }

    @Suppress("DEPRECATION")
    private fun verifyDownloadedApk(file: File, update: AppUpdate) {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val packageManager = appContext.packageManager
        val installed = packageManager.getPackageInfo(appContext.packageName, flags)
        val archive = packageManager.getPackageArchiveInfo(file.absolutePath, flags)
            ?: throw IOException("Android could not read the downloaded APK.")
        if (archive.packageName != appContext.packageName) {
            throw IOException("The downloaded APK belongs to a different Android package.")
        }
        val expectedVersion = update.version.removePrefix("v").removePrefix("V")
        if (archive.versionName != expectedVersion || archive.versionCode <= installed.versionCode) {
            throw IOException("The APK version does not match the newer GitHub release.")
        }

        fun signatureDigests(info: PackageInfo): Set<String> {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.signingInfo?.apkContentsSigners
                    ?: throw IOException("The APK signing information is unavailable.")
            } else {
                info.signatures ?: throw IOException("The APK signing information is unavailable.")
            }
            return signatures.map { signature ->
                MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
                    .joinToString("") { byte -> "%02x".format(byte) }
            }.toSet()
        }

        val archiveSigners = signatureDigests(archive)
        val installedSigningInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            installed.signingInfo ?: throw IOException("The installed app signing information is unavailable.")
        } else null
        val trustedInstalledSigners = if (installedSigningInfo != null) {
            val history = if (installedSigningInfo.hasMultipleSigners()) {
                installedSigningInfo.apkContentsSigners
            } else {
                installedSigningInfo.signingCertificateHistory
            }
            history.map { signature ->
                MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
                    .joinToString("") { byte -> "%02x".format(byte) }
            }.toSet()
        } else {
            signatureDigests(installed)
        }
        val signerMatch = if (installedSigningInfo?.hasMultipleSigners() == true) {
            archiveSigners == trustedInstalledSigners
        } else {
            archiveSigners.size == 1 && trustedInstalledSigners.containsAll(archiveSigners)
        }
        if (!signerMatch) {
            throw IOException("The APK signature does not match the installed luxjson app.")
        }
    }

    suspend fun checkServerRoutes(): Pair<List<ServerRouteStatus>, Long> = withContext(Dispatchers.IO) {
        val routes = listOf(
            "GET" to "/health",
            "GET" to "/blog/posts?limit=1&publishedOnly=true"
        )
        val base = BuildConfig.API_BASE_URL.trimEnd('/')
        val trusted = base.toHttpUrlOrNull() ?: throw IOException("Invalid API base URL.")
        val statusClient = client.newBuilder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .callTimeout(8, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
        val started = System.nanoTime()
        val results = coroutineScope {
            routes.map { (method, endpoint) ->
                async {
                    val routeStarted = System.nanoTime()
                    if (!ApiPathPolicy.isSafeRelativePath(endpoint)) {
                        return@async ServerRouteStatus(method, endpoint, "down", null, null, "Unsafe API path")
                    }
                    val url = "$base$endpoint".toHttpUrlOrNull()
                    if (url == null || url.scheme != "https" || url.host != trusted.host ||
                        url.port != trusted.port || !url.encodedPath.startsWith(trusted.encodedPath)
                    ) {
                        return@async ServerRouteStatus(method, endpoint, "down", null, null, "API host validation failed")
                    }
                    try {
                        val request = Request.Builder()
                            .url(url)
                            .header("Accept", "application/json")
                            .get()
                            .build()
                        statusClient.newCall(request).execute().use { response ->
                            val elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - routeStarted)
                            val body = response.body?.string().orEmpty()
                            val contentType = response.header("Content-Type").orEmpty()
                                .substringBefore(";")
                                .trim()
                            val json = if (contentType.equals("application/json", ignoreCase = true)) {
                                runCatching { JSONObject(body) }.getOrNull()
                            } else null
                            val validPayload = when (endpoint.substringBefore("?")) {
                                "/health" -> json?.optString("status") == "ok" &&
                                    json.optString("service") == "LUXJSON API"
                                "/blog/posts" -> json?.optBoolean("success") == true &&
                                    json.optJSONArray("posts") != null
                                else -> false
                            }
                            val live = response.isSuccessful && validPayload
                            val detail = when {
                                !response.isSuccessful -> "HTTP " + response.code
                                contentType != "application/json" -> "Unexpected content type"
                                !validPayload && endpoint == "/health" -> "Health response did not confirm database availability"
                                !validPayload -> "Blog response did not include a valid posts array"
                                endpoint == "/health" -> "API and database available"
                                else -> "Valid JSON · posts array received"
                            }
                            ServerRouteStatus(
                                method = method,
                                endpoint = endpoint,
                                status = if (live) "live" else "down",
                                code = response.code,
                                latencyMs = elapsed,
                                detail = detail
                            )
                        }
                    } catch (error: Exception) {
                        NativeDebugLog.record("WARNING", "server-route", endpoint + ": " + (error.message ?: error.javaClass.simpleName))
                        val elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - routeStarted)
                        ServerRouteStatus(method, endpoint, "down", null, elapsed, error.javaClass.simpleName)
                    }
                }
            }.awaitAll()
        }
        results to TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)
    }

    suspend fun health(): Long = withContext(Dispatchers.IO) {
        val started = System.nanoTime()
        apiRequest("/health", auth = false)
        TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)
    }

    suspend fun sendContactEmail(name: String, email: String, subject: String, message: String) = withContext(Dispatchers.IO) {
        val serviceId = BuildConfig.EMAILJS_SERVICE_ID.trim()
        val templateId = BuildConfig.EMAILJS_TEMPLATE_ID.trim()
        val publicKey = BuildConfig.EMAILJS_PUBLIC_KEY.trim()
        if (serviceId.isBlank() || templateId.isBlank() || publicKey.isBlank()) {
            throw IOException("EmailJS não configurado: defina EXPO_PUBLIC_EMAILJS_SERVICE_ID, EXPO_PUBLIC_EMAILJS_TEMPLATE_ID e EXPO_PUBLIC_EMAILJS_PUBLIC_KEY no ambiente de build ou em local.properties.")
        }

        val cleanName = name.trim()
        val cleanEmail = email.trim()
        val cleanSubject = subject.trim()
        val cleanMessage = message.trim()
        require(cleanName.isNotBlank() && cleanEmail.contains("@") && cleanMessage.isNotBlank()) {
            "Preencha nome, email e mensagem."
        }

        val templateParams = JSONObject()
            .put("user_name", cleanName)
            .put("user_email", cleanEmail)
            .put("from_name", cleanName)
            .put("from_email", cleanEmail)
            .put("reply_to", cleanEmail)
            .put("sender_name", cleanName)
            .put("sender_email", cleanEmail)
            .put("name", cleanName)
            .put("email", cleanEmail)
            .put("subject", cleanSubject)
            .put("message", cleanMessage)

        val payload = JSONObject()
            .put("service_id", serviceId)
            .put("template_id", templateId)
            .put("user_id", publicKey)
            .put("template_params", templateParams)

        val request = Request.Builder()
            .url("https://api.emailjs.com/api/v1.0/email/send")
            .post(payload.toString().toRequestBody(jsonType))
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val reason = response.body?.string().orEmpty().take(500)
                throw IOException(reason.ifBlank { "EmailJS request failed with HTTP ${response.code}." })
            }
        }
    }

    suspend fun fetchUserPosts(userId: Long): List<CommunityPost> = withContext(Dispatchers.IO) {
        require(userId > 0)
        val json = apiRequest("/community/users/$userId/posts", auth = true)
        parseCommunityPosts(findArray(json, "posts", "data"))
    }

    suspend fun adminStats(): AdminStats = withContext(Dispatchers.IO) {
        val json = apiRequest("/blog/stats", auth = true)
        AdminStats(
            posts = json.optInt("posts"),
            published = json.optInt("published"),
            views = json.optLong("views")
        )
    }

    suspend fun adminPosts(): List<BlogPost> = withContext(Dispatchers.IO) {
        val json = apiRequest("/blog/posts?limit=50&publishedOnly=false", auth = true)
        parseBlogPosts(findArray(json, "posts", "data"))
    }

    suspend fun adminPost(id: Long): BlogPost = withContext(Dispatchers.IO) {
        require(id > 0)
        val json = apiRequest("/blog/posts/id/$id", auth = true)
        parseBlogPost(json.optJSONObject("post") ?: json.optJSONObject("data") ?: json)
    }

    suspend fun saveAdminPost(id: Long?, title: String, excerpt: String, content: String, cover: String, published: Boolean) = withContext(Dispatchers.IO) {
        require(title.isNotBlank() && title.length <= 160)
        require(content.isNotBlank())
        val payload = JSONObject()
            .put("title", title.trim())
            .put("excerpt", excerpt.trim())
            .put("content", content)
            .put("cover_image", cover.trim())
            .put("published", published)
        if (id == null) apiRequest("/blog/posts", "POST", payload)
        else apiRequest("/blog/posts/$id", "PUT", payload)
    }

    suspend fun deleteAdminPost(id: Long) = withContext(Dispatchers.IO) {
        require(id > 0)
        apiRequest("/blog/posts/$id", "DELETE")
    }

    suspend fun reportedPosts(): List<ReportedPost> = withContext(Dispatchers.IO) {
        val json = apiRequest("/community/admin/reports", auth = true)
        val array = findArray(json, "posts", "reports", "data")
        buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                add(
                    ReportedPost(
                        id = item.optLong("id"),
                        reportId = item.optLong("report_id"),
                        content = item.optString("content"),
                        authorName = item.optString("author_name"),
                        registrationNumber = item.optString("registration_number"),
                        isAdminPost = item.optBoolean("is_admin_post"),
                        createdAt = item.optString("created_at"),
                        reportReason = item.optString("report_reason"),
                        reporterName = item.optString("reporter_name"),
                        reportedAt = item.optString("reported_at")
                    )
                )
            }
        }
    }

    suspend fun moderatePost(id: Long, action: String) = withContext(Dispatchers.IO) {
        require(id > 0 && action in setOf("approve", "remove"))
        apiRequest("/community/admin/posts/$id/moderate", "PUT", JSONObject().put("action", action))
    }

    private fun apiRequest(
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
        auth: Boolean = true,
        allowMissingSession: Boolean = false
    ): JSONObject {
        require(ApiPathPolicy.isSafeRelativePath(path)) { "Invalid API path." }
        val base = BuildConfig.API_BASE_URL.trimEnd('/')
        val url = "$base$path"
        val parsed = url.toHttpUrlOrNull()
            ?: throw IOException("Invalid API URL.")
        val trusted = base.toHttpUrlOrNull()
            ?: throw IOException("Invalid API base URL.")
        require(parsed.scheme == "https" && parsed.host == trusted.host && parsed.port == trusted.port && parsed.encodedPath.startsWith(trusted.encodedPath)) {
            "Blocked request to an untrusted API destination."
        }

        val builder = Request.Builder().url(parsed).header("Accept", "application/json")
        if (auth) {
            val token = sessions.read()
            if (token != null) builder.header("Authorization", "Bearer $token")
            else if (!allowMissingSession) throw IOException("Sign in to continue.")
        }
        when (method) {
            "GET" -> builder.get()
            "DELETE" -> builder.delete()
            "POST", "PUT", "PATCH" -> builder.method(method, (body ?: JSONObject()).toString().toRequestBody(jsonType))
            else -> throw IOException("Unsupported HTTP method.")
        }

        try {
            client.newCall(builder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                val json = try { JSONObject(raw) } catch (_: Exception) { JSONObject() }
                if (!response.isSuccessful || (json.has("success") && !json.optBoolean("success"))) {
                    val message = json.optString("message").ifBlank { "Request failed with HTTP ${response.code}." }
                    val invalidatesSession = auth && response.code == 401
                    if (invalidatesSession) sessions.clear()
                    throw ApiFailure(response.code, message, invalidatesSession)
                }
                return json
            }
        } catch (error: Exception) {
            NativeDebugLog.record("ERROR", "api", "$method $path failed: ${error.message ?: error.javaClass.simpleName}")
            throw error
        }
    }

    private fun externalJson(url: String): JSONObject {
        require(url.startsWith("https://api.github.com/"))
        val request = Request.Builder().url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .get().build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw ApiFailure(response.code, "GitHub returned HTTP ${response.code}.")
            return JSONObject(raw)
        }
    }

    private fun externalArray(url: String): JSONArray {
        require(url.startsWith("https://api.github.com/"))
        val request = Request.Builder().url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .get().build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw ApiFailure(response.code, "GitHub returned HTTP ${response.code}.")
            return JSONArray(raw)
        }
    }

    private fun findArray(json: JSONObject, vararg keys: String): JSONArray {
        for (key in keys) {
            json.optJSONArray(key)?.let { return it }
            json.optJSONObject(key)?.optJSONArray("posts")?.let { return it }
            json.optJSONObject(key)?.optJSONArray("data")?.let { return it }
        }
        return JSONArray()
    }

    private fun parseBlogPosts(array: JSONArray): List<BlogPost> =
        buildList { for (i in 0 until array.length()) array.optJSONObject(i)?.let { add(parseBlogPost(it)) } }

    private fun parseBlogPost(item: JSONObject) = BlogPost(
        id = item.optLong("id"),
        slug = item.optString("slug"),
        title = item.optString("title"),
        excerpt = item.optString("excerpt"),
        content = item.optString("content"),
        coverUrl = item.optString("cover_image"),
        publishedAt = item.optString("published_at").ifBlank { item.optString("created_at") },
        views = item.optInt("views"),
        published = item.optBoolean("published", true),
        createdAt = item.optString("created_at")
    )

    private fun parseCommunityPosts(array: JSONArray): List<CommunityPost> =
        buildList { for (i in 0 until array.length()) array.optJSONObject(i)?.let { item ->
            add(
                CommunityPost(
                    id = item.optLong("id"),
                    authorId = item.optLong("author_user_id").takeIf { value -> value > 0 },
                    authorName = item.optString("author_name", "Unknown"),
                    registrationNumber = item.optString("registration_number"),
                    isAdmin = item.optBoolean("is_admin_post"),
                    content = item.optString("content"),
                    createdAt = item.optString("created_at"),
                    likes = item.optInt("likes_count"),
                    likedByMe = item.optBoolean("liked_by_me"),
                    canDelete = item.optBoolean("can_delete")
                )
            )
        } }
}
