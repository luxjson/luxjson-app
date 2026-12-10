package com.luxjson.viewmodel

import androidx.lifecycle.ViewModel
import com.luxjson.BuildConfig
import java.net.URI
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.luxjson.data.AppRepository
import com.luxjson.data.ApiFailure
import com.luxjson.data.AppSettings
import com.luxjson.data.AdminStats
import com.luxjson.data.ReportedPost
import com.luxjson.data.NativeDebugLog
import com.luxjson.data.AppUiState
import com.luxjson.data.AppUpdate
import com.luxjson.data.AuthSession
import com.luxjson.data.BlogPost
import com.luxjson.data.CommunityLikeResult
import com.luxjson.data.withLikeResult
import com.luxjson.data.SettingsRepository
import com.luxjson.data.ReleasePolicy
import com.luxjson.data.GithubUsernamePolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AppViewModel(
    private val repository: AppRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun clearExpiredSession(error: Exception) {
        val failure = error as? ApiFailure ?: return
        if (!failure.invalidatesSession) return
        _state.value = _state.value.copy(
            session = null,
            communityPosts = emptyList(),
            userPosts = emptyList(),
            adminStats = AdminStats(),
            adminPosts = emptyList(),
            reportedPosts = emptyList(),
            loadingUserPosts = false,
            userPostsError = null,
            loadingAdmin = false,
            loadingReports = false
        )
    }

    init {
        viewModelScope.launch {
            var settingsLoaded = false
            settingsRepository.settings.collectLatest { restored ->
                _settings.value = restored
                if (!settingsLoaded) {
                    settingsLoaded = true
                    loadHome()
                }
            }
        }
        viewModelScope.launch {
            val restoredSession = repository.restoreSession()
            _state.value = _state.value.copy(session = restoredSession)
            if (restoredSession != null) refreshCommunity()
            refreshStatus()
        }
    }

    fun loadHome(username: String = _settings.value.githubUsername) {
        val githubUsername = GithubUsernamePolicy.normalize(username)
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingHome = true, loadingProjects = true, lastError = null)
            try {
                val profile = repository.fetchProfile(githubUsername)
                val projects = repository.fetchProjects(githubUsername)
                _state.value = _state.value.copy(
                    profile = profile,
                    projects = projects,
                    loadingHome = false,
                    loadingProjects = false
                )
            } catch (error: Exception) {
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                _state.value = _state.value.copy(
                    loadingHome = false,
                    loadingProjects = false,
                    lastError = error.message
                )
            }
        }
    }

    fun saveGithubUsername(username: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            if (!GithubUsernamePolicy.isValid(username)) {
                onResult("invalidGithubUsername")
                return@launch
            }
            try {
                val savedUsername = settingsRepository.setGithubUsername(username)
                _settings.value = _settings.value.copy(githubUsername = savedUsername)
                loadHome(savedUsername)
                onResult(null)
            } catch (error: Exception) {
                NativeDebugLog.record("ERROR", "settings-github", error.message ?: error.javaClass.simpleName)
                onResult("apiUnavailable")
            }
        }
    }

    fun refreshProjects() = loadHome()

    fun refreshBlog() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingBlog = true, lastError = null)
            try {
                val posts = repository.fetchBlogPosts()
                _state.value = _state.value.copy(blogPosts = posts, loadingBlog = false)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                _state.value = _state.value.copy(loadingBlog = false, lastError = error.message)
            }
        }
    }

    fun loadBlogPost(slug: String, onResult: (BlogPost?, String?) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(repository.fetchBlogPost(slug), null)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                onResult(null, error.message)
            }
        }
    }

    fun refreshCommunity() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingCommunity = true, lastError = null)
            try {
                val posts = repository.fetchCommunityPosts()
                _state.value = _state.value.copy(communityPosts = posts, loadingCommunity = false)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                _state.value = _state.value.copy(loadingCommunity = false, lastError = error.message)
            }
        }
    }

    fun checkForUpdate() {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                checkingUpdate = true,
                update = null,
                updateCheckMessage = null,
                updateError = null
            )
            try {
                val release = repository.latestRelease()
                if (release.optBoolean("draft") || release.optBoolean("prerelease")) {
                    _state.value = _state.value.copy(updateCheckMessage = "releaseUnavailable")
                    return@launch
                }
                val tag = release.optString("tag_name").trim()
                if (!ReleasePolicy.isNewerVersion(tag, BuildConfig.VERSION_NAME)) {
                    _state.value = _state.value.copy(updateCheckMessage = "upToDate")
                    return@launch
                }
                val assets = release.optJSONArray("assets") ?: org.json.JSONArray()
                val apkAsset = (0 until assets.length())
                    .mapNotNull { assets.optJSONObject(it) }
                    .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                if (apkAsset == null) {
                    _state.value = _state.value.copy(updateCheckMessage = "updateAssetUnavailable")
                    return@launch
                }
                val assetUrl = apkAsset.optString("browser_download_url")
                val assetName = apkAsset.optString("name")
                val assetSize = apkAsset.optLong("size", 0L)
                val digest = apkAsset.optString("digest")
                if (!ReleasePolicy.isValidApkAsset(assetName, assetUrl, assetSize, digest)) {
                    _state.value = _state.value.copy(updateCheckMessage = "updateAssetUnavailable")
                    return@launch
                }
                val cleanVersion = tag.removePrefix("v").removePrefix("V")
                _state.value = _state.value.copy(
                    update = AppUpdate(
                        version = cleanVersion,
                        name = release.optString("name").ifBlank { tag },
                        assetUrl = assetUrl,
                        assetName = assetName,
                        assetSize = assetSize,
                        sha256 = digest,
                        releaseNotes = release.optString("body").take(6000)
                    ),
                    updateCheckMessage = "updateAvailable"
                )
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("WARNING", "update-check", error.message ?: error.javaClass.simpleName)
                _state.value = _state.value.copy(updateError = error.message ?: "Release check failed.")
            } finally {
                _state.value = _state.value.copy(checkingUpdate = false)
            }
        }
    }

    fun downloadUpdate() {
        val update = _state.value.update ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                downloadingUpdate = true,
                updateDownloadProgress = 0,
                downloadedUpdatePath = null,
                updateError = null
            )
            try {
                val file = repository.downloadAndVerifyUpdate(update) { progress ->
                    _state.value = _state.value.copy(updateDownloadProgress = progress)
                }
                _state.value = _state.value.copy(
                    downloadingUpdate = false,
                    updateDownloadProgress = 100,
                    downloadedUpdatePath = file.absolutePath
                )
            } catch (error: Exception) {
                NativeDebugLog.record("ERROR", "update-download", error.message ?: error.javaClass.simpleName)
                _state.value = _state.value.copy(
                    downloadingUpdate = false,
                    updateError = error.message ?: "The update download failed."
                )
            }
        }
    }

    fun clearDownloadedUpdate() {
        _state.value = _state.value.copy(downloadedUpdatePath = null)
    }

    fun dismissUpdate() {
        _state.value = _state.value.copy(update = null)
    }

    fun refreshStatus() {
        _state.value = _state.value.copy(
            serverOnline = null,
            serverLatencyMs = null,
            serverRoutes = emptyList()
        )
        viewModelScope.launch {
            try {
                val (routes, latency) = repository.checkServerRoutes()
                val online = routes.isNotEmpty() && routes.all { it.status == "live" }
                _state.value = _state.value.copy(
                    serverOnline = online,
                    serverLatencyMs = latency,
                    serverRoutes = routes
                )
            } catch (error: Exception) {
                NativeDebugLog.record("WARNING", "server-health", error.message ?: "Health check failed.")
                _state.value = _state.value.copy(
                    serverOnline = false,
                    serverLatencyMs = null,
                    serverRoutes = emptyList()
                )
            }
        }
    }


    fun login(username: String, password: String, onResult: (AuthSession?, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val session = repository.login(username, password)
                _state.value = _state.value.copy(session = session, lastError = null)
                refreshCommunity()
                onResult(session, null)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                onResult(null, error.message ?: "Login failed.")
            }
        }
    }

    fun register(name: String, username: String, password: String, confirm: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                repository.register(name, username, password, confirm)
                onResult(null)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                onResult(error.message ?: "Registration failed.")
            }
        }
    }

    fun logout(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.logout()
            _state.value = _state.value.copy(session = null, communityPosts = emptyList(), userPosts = emptyList(), loadingUserPosts = false, userPostsError = null, adminStats = AdminStats(), adminPosts = emptyList(), reportedPosts = emptyList(), loadingAdmin = false, loadingReports = false)
            onComplete()
        }
    }

    fun createPost(content: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                repository.createCommunityPost(content)
                refreshCommunity()
                onResult(null)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                onResult(error.message)
            }
        }
    }

    fun likePost(id: Long, onResult: (String?) -> Unit = {}) {
        viewModelScope.launch {
            try {
                val response = repository.likePost(id)
                val likeResult = CommunityLikeResult.fromResponse(response)
                _state.value = _state.value.copy(
                    communityPosts = _state.value.communityPosts.map { post ->
                        if (post.id == id) post.withLikeResult(likeResult) else post
                    }
                )
                onResult(null)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                onResult(error.message ?: "Could not like the post.")
            }
        }
    }

    fun reportPost(id: Long, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                repository.reportPost(id)
                _state.value = _state.value.copy(
                    communityPosts = _state.value.communityPosts.filterNot { it.id == id }
                )
                onResult(null)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                onResult(error.message ?: "Could not report the post.")
            }
        }
    }

    fun deleteCommunityPost(id: Long, onResult: (String?) -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.deleteCommunityPost(id)
                _state.value = _state.value.copy(userPosts = _state.value.userPosts.filterNot { it.id == id })
                refreshCommunity()
                onResult(null)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                onResult(error.message)
            }
        }
    }

    fun setTheme(value: String) = viewModelScope.launch { settingsRepository.setTheme(value) }
    fun setLanguage(value: String) = viewModelScope.launch { settingsRepository.setLanguage(value) }
    fun setMaterialYou(value: Boolean) = viewModelScope.launch { settingsRepository.setMaterialYou(value) }
    fun setAccent(value: String) = viewModelScope.launch { settingsRepository.setAccent(value) }
    fun setNavigation(value: String) = viewModelScope.launch { settingsRepository.setNavigation(value) }
    fun setDensity(value: String) = viewModelScope.launch { settingsRepository.setDensity(value) }
    fun setAnimations(value: Boolean) = viewModelScope.launch { settingsRepository.setAnimations(value) }
    fun setAmoledMode(value: Boolean) = viewModelScope.launch { settingsRepository.setAmoledMode(value) }

    fun resetAppearance() = viewModelScope.launch { settingsRepository.resetAppearance() }


    fun sendContactEmail(name: String, email: String, subject: String, message: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                repository.sendContactEmail(name, email, subject, message)
                onResult(null)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "contact", error.message ?: error.javaClass.simpleName)
                onResult(error.message ?: "Could not send the contact message.")
            }
        }
    }
    fun loadAdminDashboard() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingAdmin = true, lastError = null)
            try {
                val stats = repository.adminStats()
                val posts = repository.adminPosts()
                val reports = repository.reportedPosts()
                _state.value = _state.value.copy(
                    adminStats = stats,
                    adminPosts = posts,
                    reportedPosts = reports,
                    loadingAdmin = false,
                    loadingReports = false
                )
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                _state.value = _state.value.copy(loadingAdmin = false, lastError = error.message)
            }
        }
    }

    fun loadAdminPost(id: Long, onResult: (com.luxjson.data.BlogPost?, String?) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(repository.adminPost(id), null)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                onResult(null, error.message ?: "Could not load this post.")
            }
        }
    }

    fun loadAdminPosts() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingAdmin = true, lastError = null)
            try {
                val posts = repository.adminPosts()
                _state.value = _state.value.copy(adminPosts = posts, loadingAdmin = false)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                _state.value = _state.value.copy(loadingAdmin = false, lastError = error.message)
            }
        }
    }

    fun saveAdminPost(
        id: Long?,
        title: String,
        excerpt: String,
        content: String,
        cover: String,
        published: Boolean,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            try {
                repository.saveAdminPost(id, title, excerpt, content, cover, published)
                loadAdminDashboard()
                onResult(null)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                onResult(error.message ?: "Could not save this post.")
            }
        }
    }

    fun deleteAdminPost(id: Long, onResult: (String?) -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.deleteAdminPost(id)
                _state.value = _state.value.copy(adminPosts = _state.value.adminPosts.filterNot { it.id == id })
                loadAdminDashboard()
                onResult(null)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                onResult(error.message)
            }
        }
    }

    fun loadReportedPosts() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingReports = true, lastError = null)
            try {
                val reports = repository.reportedPosts()
                _state.value = _state.value.copy(reportedPosts = reports, loadingReports = false)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                _state.value = _state.value.copy(loadingReports = false, lastError = error.message)
            }
        }
    }

    fun moderatePost(id: Long, action: String, onResult: (String?) -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.moderatePost(id, action)
                _state.value = _state.value.copy(
                    reportedPosts = _state.value.reportedPosts.filterNot { it.id == id }
                )
                onResult(null)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                onResult(error.message)
            }
        }
    }

    fun loadUserPosts(userId: Long) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingUserPosts = true, userPostsError = null)
            try {
                val posts = repository.fetchUserPosts(userId)
                _state.value = _state.value.copy(
                    userPosts = posts,
                    loadingUserPosts = false,
                    userPostsError = null
                )
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                _state.value = _state.value.copy(
                    loadingUserPosts = false,
                    userPostsError = error.message ?: "Could not load your posts."
                )
            }
        }
    }

    fun updateProfile(name: String, username: String, avatarUrl: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val cleanAvatar = avatarUrl.trim()
            if (cleanAvatar.isNotEmpty()) {
                val parsed = runCatching { URI(cleanAvatar) }.getOrNull()
                if (parsed?.scheme != "https" || parsed.host.isNullOrBlank() || parsed.userInfo != null) {
                    onResult("Avatar URL must be a valid HTTPS address.")
                    return@launch
                }
            }
            try {
                val response = repository.updateProfile(name, username, cleanAvatar)
                val user = response.optJSONObject("user") ?: response.optJSONObject("data") ?: response
                val current = _state.value.session
                if (current != null) {
                    val updatedSession = current.copy(
                        name = user.optString("name", name),
                        username = user.optString("username", username),
                        avatarUrl = user.optString("avatar_url", cleanAvatar)
                    )
                    _state.value = _state.value.copy(session = updatedSession)
                    if (updatedSession.role == "user") {
                        refreshCommunity()
                        updatedSession.id?.let(::loadUserPosts)
                    }
                }
                onResult(null)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                onResult(error.message)
            }
        }
    }

    class Factory(
        private val repository: AppRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (!modelClass.isAssignableFrom(AppViewModel::class.java)) {
                throw IllegalArgumentException("Unknown ViewModel class.")
            }
            return AppViewModel(repository, settingsRepository) as T
        }
    }
}
