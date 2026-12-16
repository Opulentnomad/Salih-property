package com.sanad.hadith.domain.repository

import com.sanad.hadith.domain.model.FontScale
import com.sanad.hadith.domain.model.LineSpacing
import com.sanad.hadith.domain.model.ReadingSettings
import com.sanad.hadith.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/** Local-only user preferences. Never synchronised to any server. */
interface PreferencesRepository {
    val themeMode: Flow<ThemeMode>
    suspend fun setThemeMode(mode: ThemeMode)

    val readingSettings: Flow<ReadingSettings>
    suspend fun setFontScale(scale: FontScale)
    suspend fun setLineSpacing(spacing: LineSpacing)

    /** When false, new searches are not recorded. Existing entries stay until cleared. */
    val searchHistoryEnabled: Flow<Boolean>
    suspend fun setSearchHistoryEnabled(enabled: Boolean)
}
