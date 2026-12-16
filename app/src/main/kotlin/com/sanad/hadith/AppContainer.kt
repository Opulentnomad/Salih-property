package com.sanad.hadith

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.sanad.hadith.core.database.content.ContentDatabase
import com.sanad.hadith.core.database.user.UserDatabase
import com.sanad.hadith.data.DataStorePreferencesRepository
import com.sanad.hadith.data.RoomDatasetRepository
import com.sanad.hadith.domain.integrity.DatasetChecksumVerifier
import com.sanad.hadith.domain.integrity.NoTrustedChecksums
import com.sanad.hadith.domain.repository.DatasetRepository
import com.sanad.hadith.domain.repository.PreferencesRepository

private val Context.preferencesStore by preferencesDataStore(name = "sanad_preferences")

/**
 * Manual dependency injection (ADR-5): one place that creates the app's long-lived
 * objects. Everything is created lazily, on first use.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    /** Immutable Hadith content (empty in Phase 1). Separate file from user data. */
    val contentDatabase: ContentDatabase by lazy { ContentDatabase.create(appContext) }

    /** User-created data only: bookmarks, notes, recents, search history. */
    val userDatabase: UserDatabase by lazy { UserDatabase.create(appContext) }

    val preferencesRepository: PreferencesRepository by lazy {
        DataStorePreferencesRepository(appContext.preferencesStore)
    }

    val datasetRepository: DatasetRepository by lazy {
        RoomDatasetRepository(contentDatabase.contentDao())
    }

    /** No dataset has been approved yet, so no checksum is trusted (see TrustedChecksums). */
    val checksumVerifier: DatasetChecksumVerifier by lazy { DatasetChecksumVerifier(NoTrustedChecksums) }
}
