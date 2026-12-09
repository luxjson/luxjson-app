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
import com.luxjson.data.SettingsRepository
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
            loadingAdmin = false,
            loadingReports = false
        )
    }

    init {
        viewModelScope.launch {
            var settingsLoaded = false
            settingsRepository.settings.collectLatest { restored ->
                val profileChanged = !settingsLoaded || _settings.value.githubUsername != restored.githubUsername
                _settings.value = restored
                settingsLoaded = true
                if (profileChanged) loadHome()
            }
        }
        viewModelScope.launch {
            val restoredSession = repository.restoreSession()
            _state.value = _state.value.copy(session = restoredSession)
            if (restoredSession != null) refreshCommunity()
            refreshStatus()
        }
    }

    fun loadHome() {
        viewModelScope.launch {
            val username = _settings.value.githubUsername
            try {
                val profile = repository.fetchProfile(username)
                _state.value = _state.value.copy(profile = profile)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                _state.value = _state.value.copy(lastError = error.message)
            }
        }
    }

    fun refreshProjects() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loadingProjects = true, lastError = null)
            try {
                val username = _settings.value.githubUsername
                val profile = repository.fetchProfile(username)
                val projects = repository.fetchProjects(username)
                _state.value = _state.value.copy(profile = profile, projects = projects, loadingProjects = false)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                _state.value = _state.value.copy(loadingProjects = false, lastError = error.message)
            }
        }
    }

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
            try {
                val release = repository.latestRelease()
                if (release.optBoolean("draft") || release.optBoolean("prerelease")) return@launch
                val tag = release.optString("tag_name").trim()
                if (tag.isBlank() || !isNewerVersion(tag, BuildConfig.VERSION_NAME)) return@launch
                _state.value = _state.value.copy(
                    update = AppUpdate(
                        version = tag.removePrefix("v").removePrefix("V"),
                        name = release.optString("name").ifBlank { tag }
                    )
                )
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("WARNING", "update-check", error.message ?: error.javaClass.simpleName)
            }
        }
    }

    fun dismissUpdate() {
        _state.value = _state.value.copy(update = null)
    }

    private fun isNewerVersion(latest: String, current: String): Boolean {
        fun parts(value: String): List<Int>? {
            val match = Regex("^[vV]?(\\d+(?:\\.\\d+){0,2})").find(value.trim()) ?: return null
            return (match.groupValues[1].split('.').mapNotNull(String::toIntOrNull) + listOf(0, 0)).take(3)
        }
        val candidate = parts(latest) ?: return false
        val installed = parts(current) ?: return false
        for (index in 0..2) {
            if (candidate[index] > installed[index]) return true
            if (candidate[index] < installed[index]) return false
        }
        return false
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
            _state.value = _state.value.copy(session = null, communityPosts = emptyList(), userPosts = emptyList(), adminStats = AdminStats(), adminPosts = emptyList(), reportedPosts = emptyList(), loadingAdmin = false, loadingReports = false)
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

    fun likePost(id: Long) {
        viewModelScope.launch {
            try {
                repository.likePost(id)
                refreshCommunity()
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                _state.value = _state.value.copy(lastError = error.message)
            }
        }
    }

    fun reportPost(id: Long, reason: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                repository.reportPost(id, reason)
                _state.value = _state.value.copy(
                    communityPosts = _state.value.communityPosts.filterNot { it.id == id }
                )
                onResult(null)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                onResult(error.message)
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
    fun setGithubUsername(value: String) = viewModelScope.launch {
        settingsRepository.setGithubUsername(value)
        loadHome()
        if (_state.value.projects.isNotEmpty()) refreshProjects()
    }

    fun setItchConnection(
        username: String,
        apiKey: String,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            try {
                settingsRepository.setItchUsername(username)
                if (apiKey.isNotBlank()) settingsRepository.saveItchApiKey(apiKey)
                onResult(null)
            } catch (error: Exception) {
                NativeDebugLog.record("ERROR", "itch-connection", error.message ?: error.javaClass.simpleName)
                onResult(error.message ?: "Could not save itch.io connection.")
            }
        }
    }

    fun clearItchApiKey(onResult: (String?) -> Unit = {}) {
        viewModelScope.launch {
            try {
                settingsRepository.clearItchApiKey()
                onResult(null)
            } catch (error: Exception) {
                NativeDebugLog.record("ERROR", "itch-connection", error.message ?: error.javaClass.simpleName)
                onResult(error.message ?: "Could not remove the itch.io API key.")
            }
        }
    }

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
                loadAdminPosts()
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
            try {
                val posts = repository.fetchUserPosts(userId)
                _state.value = _state.value.copy(userPosts = posts)
            } catch (error: Exception) {
                clearExpiredSession(error)
                NativeDebugLog.record("ERROR", "view-model", error.message ?: error.javaClass.simpleName)
                _state.value = _state.value.copy(lastError = error.message)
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
                    _state.value = _state.value.copy(
                        session = current.copy(
                            name = user.optString("name", name),
                            username = user.optString("username", username),
                            avatarUrl = user.optString("avatar_url", cleanAvatar)
                        )
                    )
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
