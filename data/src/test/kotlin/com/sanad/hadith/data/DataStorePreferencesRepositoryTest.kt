package com.sanad.hadith.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.sanad.hadith.domain.model.FontScale
import com.sanad.hadith.domain.model.LineSpacing
import com.sanad.hadith.domain.model.ReadingSettings
import com.sanad.hadith.domain.model.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStorePreferencesRepositoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun repo(scope: TestScope) = DataStorePreferencesRepository(
        PreferenceDataStoreFactory.create(scope = scope.backgroundScope) { tmp.newFile("prefs.preferences_pb") },
    )

    @Test
    fun defaultsToFollowSystem() = runTest(UnconfinedTestDispatcher()) {
        assertEquals(ThemeMode.SYSTEM, repo(this).themeMode.first())
    }

    @Test
    fun readingSettingsAndHistoryToggle() = runTest(UnconfinedTestDispatcher()) {
        val repo = repo(this)
        assertEquals(ReadingSettings(), repo.readingSettings.first())
        assertEquals(true, repo.searchHistoryEnabled.first())
        repo.setFontScale(FontScale.LARGEST)
        repo.setLineSpacing(LineSpacing.RELAXED)
        repo.setSearchHistoryEnabled(false)
        assertEquals(ReadingSettings(FontScale.LARGEST, LineSpacing.RELAXED), repo.readingSettings.first())
        assertEquals(false, repo.searchHistoryEnabled.first())
    }

    @Test
    fun storesEachThemeMode() = runTest(UnconfinedTestDispatcher()) {
        val repo = repo(this)
        for (mode in ThemeMode.entries) {
            repo.setThemeMode(mode)
            assertEquals(mode, repo.themeMode.first())
        }
    }
}
