package com.luxjson.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.luxjson.data.AppRepository
import com.luxjson.data.AppSettings
import com.luxjson.data.AppUiState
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

    init {
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { _settings.value = it }
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(session = repository.restoreSession())
            loadHome()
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
                _state.value = _state.value.copy(loadingBlog = false, lastError = error.message)
            }
        }
    }

    fun loadBlogPost(slug: String, onResult: (BlogPost?, String?) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(repository.fetchBlogPost(slug), null)
            } catch (error: Exception) {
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
                _state.value = _state.value.copy(loadingCommunity = false, lastError = error.message)
            }
        }
    }

    fun refreshStatus() {
        viewModelScope.launch {
            try {
                val latency = repository.health()
                _state.value = _state.value.copy(serverOnline = true, serverLatencyMs = latency)
            } catch (_: Exception) {
                _state.value = _state.value.copy(serverOnline = false, serverLatencyMs = null)
            }
        }
    }

    fun login(username: String, password: String, onResult: (AuthSession?, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val session = repository.login(username, password)
                _state.value = _state.value.copy(session = session, lastError = null)
                onResult(session, null)
            } catch (error: Exception) {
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
                onResult(error.message ?: "Registration failed.")
            }
        }
    }

    fun logout(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.logout()
            _state.value = _state.value.copy(session = null, communityPosts = emptyList())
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
                _state.value = _state.value.copy(lastError = error.message)
            }
        }
    }

    fun reportPost(id: Long, reason: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                repository.reportPost(id, reason)
                onResult(null)
            } catch (error: Exception) {
                onResult(error.message)
            }
        }
    }

    fun deleteCommunityPost(id: Long, onResult: (String?) -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.deleteCommunityPost(id)
                refreshCommunity()
                onResult(null)
            } catch (error: Exception) {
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
    fun resetAppearance() = viewModelScope.launch { settingsRepository.resetAppearance() }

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
