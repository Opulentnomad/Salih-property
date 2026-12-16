package com.sanad.hadith.domain.repository

import com.sanad.hadith.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/** Local-only user preferences. Never synchronised to any server. */
interface PreferencesRepository {
    val themeMode: Flow<ThemeMode>
    suspend fun setThemeMode(mode: ThemeMode)
}
