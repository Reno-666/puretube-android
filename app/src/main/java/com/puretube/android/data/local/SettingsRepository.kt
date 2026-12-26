package com.puretube.android.data.local

import android.content.Context
import com.puretube.android.data.model.SponsorCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val preferredQualityHeight: Int = 720, // 0 = Auto, 360, 480, 720, 1080
    val backgroundPlaybackEnabled: Boolean = true,
    val autoPipEnabled: Boolean = true,
    val sponsorBlockEnabled: Boolean = true,
    val enabledSponsorCategories: Set<SponsorCategory> = setOf(
        SponsorCategory.SPONSOR,
        SponsorCategory.SELF_PROMO,
        SponsorCategory.INTRO,
        SponsorCategory.OUTRO,
        SponsorCategory.INTERACTION
    ),
    val regionCode: String = "VN",
    val recentSearches: List<String> = emptyList()
)

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("puretube_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadSettings(): AppSettings {
        val savedCategories = prefs.getStringSet(KEY_SPONSOR_CATEGORIES, null)
        val categories = if (savedCategories == null) {
            AppSettings().enabledSponsorCategories
        } else {
            savedCategories.mapNotNull { SponsorCategory.fromApiKey(it) }.toSet()
        }
        val recentRaw = prefs.getString(KEY_RECENT_SEARCHES, "") ?: ""
        val recent = recentRaw.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.take(12)

        return AppSettings(
            preferredQualityHeight = prefs.getInt(KEY_QUALITY, 720),
            backgroundPlaybackEnabled = prefs.getBoolean(KEY_BG_PLAYBACK, true),
            autoPipEnabled = prefs.getBoolean(KEY_AUTO_PIP, true),
            sponsorBlockEnabled = prefs.getBoolean(KEY_SPONSOR_ENABLED, true),
            enabledSponsorCategories = categories,
            regionCode = prefs.getString(KEY_REGION, "VN") ?: "VN",
            recentSearches = recent
        )
    }

    fun setPreferredQuality(height: Int) {
        prefs.edit().putInt(KEY_QUALITY, height).apply()
        _settings.value = _settings.value.copy(preferredQualityHeight = height)
    }

    fun setBackgroundPlayback(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BG_PLAYBACK, enabled).apply()
        _settings.value = _settings.value.copy(backgroundPlaybackEnabled = enabled)
    }

    fun setAutoPip(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_PIP, enabled).apply()
        _settings.value = _settings.value.copy(autoPipEnabled = enabled)
    }

    fun setSponsorBlockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SPONSOR_ENABLED, enabled).apply()
        _settings.value = _settings.value.copy(sponsorBlockEnabled = enabled)
    }

    fun toggleSponsorCategory(category: SponsorCategory) {
        val current = _settings.value.enabledSponsorCategories.toMutableSet()
        if (!current.add(category)) {
            current.remove(category)
        }
        prefs.edit()
            .putStringSet(KEY_SPONSOR_CATEGORIES, current.map { it.apiKey }.toSet())
            .apply()
        _settings.value = _settings.value.copy(enabledSponsorCategories = current)
    }

    fun setRegionCode(regionCode: String) {
        prefs.edit().putString(KEY_REGION, regionCode).apply()
        _settings.value = _settings.value.copy(regionCode = regionCode)
    }

    fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        val updated = (listOf(trimmed) + _settings.value.recentSearches.filterNot {
            it.equals(trimmed, ignoreCase = true)
        }).take(12)
        prefs.edit().putString(KEY_RECENT_SEARCHES, updated.joinToString("\n")).apply()
        _settings.value = _settings.value.copy(recentSearches = updated)
    }

    fun removeRecentSearch(query: String) {
        val updated = _settings.value.recentSearches.filterNot { it == query }
        prefs.edit().putString(KEY_RECENT_SEARCHES, updated.joinToString("\n")).apply()
        _settings.value = _settings.value.copy(recentSearches = updated)
    }

    companion object {
        private const val KEY_QUALITY = "preferred_quality"
        private const val KEY_BG_PLAYBACK = "background_playback"
        private const val KEY_AUTO_PIP = "auto_pip"
        private const val KEY_SPONSOR_ENABLED = "sponsor_block_enabled"
        private const val KEY_SPONSOR_CATEGORIES = "sponsor_categories"
        private const val KEY_REGION = "region_code"
        private const val KEY_RECENT_SEARCHES = "recent_searches"
    }
}
