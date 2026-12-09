package com.luxjson.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "luxjson_settings")

class SettingsRepository(private val context: Context) {
    private val secureValues = SecureTokenStore(context)
    private object Keys {
        val theme = stringPreferencesKey("theme_mode")
        val language = stringPreferencesKey("language")
        val materialYou = booleanPreferencesKey("material_you")
        val accent = stringPreferencesKey("accent")
        val navigation = stringPreferencesKey("navigation_style")
        val density = stringPreferencesKey("density")
        val animations = booleanPreferencesKey("animations")
        val github = stringPreferencesKey("github_username")
        val itch = stringPreferencesKey("itch_username")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { preferences ->
        AppSettings(
            themeMode = preferences[Keys.theme] ?: "system",
            language = preferences[Keys.language] ?: "en",
            materialYou = preferences[Keys.materialYou] ?: false,
            accent = preferences[Keys.accent] ?: "blue",
            navigationStyle = preferences[Keys.navigation] ?: "classic",
            density = preferences[Keys.density] ?: "comfortable",
            animations = preferences[Keys.animations] ?: true,
            githubUsername = preferences[Keys.github] ?: "luxjson",
            itchUsername = preferences[Keys.itch] ?: "deadsml"
        )
    }

    suspend fun setTheme(value: String) {
        if (value !in setOf("system", "light", "dark")) return
        context.settingsDataStore.edit { it[Keys.theme] = value }
    }

    suspend fun setLanguage(value: String) {
        if (value !in setOf("pt", "en", "es", "fr", "de", "it")) return
        context.settingsDataStore.edit { it[Keys.language] = value }
    }

    suspend fun setMaterialYou(value: Boolean) {
        context.settingsDataStore.edit { it[Keys.materialYou] = value }
    }

    suspend fun setAccent(value: String) {
        if (value !in setOf("blue", "violet", "cyan", "pink", "green", "orange")) return
        context.settingsDataStore.edit { it[Keys.accent] = value }
    }

    suspend fun setNavigation(value: String) {
        if (value !in setOf("classic", "floating")) return
        context.settingsDataStore.edit { it[Keys.navigation] = value }
    }

    suspend fun setDensity(value: String) {
        if (value !in setOf("compact", "comfortable")) return
        context.settingsDataStore.edit { it[Keys.density] = value }
    }

    suspend fun setAnimations(value: Boolean) {
        context.settingsDataStore.edit { it[Keys.animations] = value }
    }

    suspend fun setGithubUsername(value: String) {
        val clean = value.trim().removePrefix("@").take(39)
        context.settingsDataStore.edit { it[Keys.github] = clean.ifBlank { "luxjson" } }
    }

    suspend fun setItchUsername(value: String) {
        val clean = value.trim().removePrefix("@").take(100)
        context.settingsDataStore.edit { it[Keys.itch] = clean.ifBlank { "deadsml" } }
    }

    suspend fun saveItchApiKey(value: String) {
        secureValues.saveItchApiKey(value)
    }

    suspend fun clearItchApiKey() {
        secureValues.clearItchApiKey()
    }

    suspend fun resetAppearance() {
        context.settingsDataStore.edit {
            it[Keys.theme] = "system"
            it[Keys.materialYou] = true
            it[Keys.accent] = "blue"
            it[Keys.navigation] = "floating"
            it[Keys.density] = "comfortable"
            it[Keys.animations] = true
        }
    }
}
