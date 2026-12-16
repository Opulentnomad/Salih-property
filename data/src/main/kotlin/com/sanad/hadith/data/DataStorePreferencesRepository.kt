package com.sanad.hadith.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.sanad.hadith.domain.model.FontScale
import com.sanad.hadith.domain.model.LineSpacing
import com.sanad.hadith.domain.model.ReadingSettings
import com.sanad.hadith.domain.model.ThemeMode
import com.sanad.hadith.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Stores preferences in a local DataStore file on the device. Nothing leaves the phone. */
class DataStorePreferencesRepository(
    private val dataStore: DataStore<Preferences>,
) : PreferencesRepository {

    override val themeMode: Flow<ThemeMode> = dataStore.data.map { prefs ->
        enumOr(prefs[THEME_MODE], ThemeMode.SYSTEM)
    }.distinctUntilChanged()

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    override val readingSettings: Flow<ReadingSettings> = dataStore.data.map { prefs ->
        ReadingSettings(enumOr(prefs[FONT_SCALE], FontScale.NORMAL), enumOr(prefs[LINE_SPACING], LineSpacing.NORMAL))
    }.distinctUntilChanged()

    override suspend fun setFontScale(scale: FontScale) {
        dataStore.edit { it[FONT_SCALE] = scale.name }
    }

    override suspend fun setLineSpacing(spacing: LineSpacing) {
        dataStore.edit { it[LINE_SPACING] = spacing.name }
    }

    override val searchHistoryEnabled: Flow<Boolean> = dataStore.data.map { it[HISTORY_ENABLED] ?: true }.distinctUntilChanged()

    override suspend fun setSearchHistoryEnabled(enabled: Boolean) {
        dataStore.edit { it[HISTORY_ENABLED] = enabled }
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_SCALE = stringPreferencesKey("reading_font_scale")
        val LINE_SPACING = stringPreferencesKey("reading_line_spacing")
        val HISTORY_ENABLED = booleanPreferencesKey("search_history_enabled")

        inline fun <reified E : Enum<E>> enumOr(stored: String?, default: E): E =
            enumValues<E>().firstOrNull { it.name == stored } ?: default
    }
}
