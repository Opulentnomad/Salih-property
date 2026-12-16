package com.sanad.hadith

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.sanad.hadith.core.database.content.ContentDatabase
import com.sanad.hadith.core.database.user.UserDatabase
import com.sanad.hadith.data.BundledDatasetInstaller
import com.sanad.hadith.data.ContentDaoProvider
import com.sanad.hadith.data.DataStorePreferencesRepository
import com.sanad.hadith.data.InstallResult
import com.sanad.hadith.data.RoomDatasetRepository
import com.sanad.hadith.data.RoomLibraryRepository
import com.sanad.hadith.data.RoomSearchRepository
import com.sanad.hadith.data.RoomVerificationRepository
import com.sanad.hadith.data.RoomUserDataRepository
import com.sanad.hadith.data.JsonBackupRepository
import com.sanad.hadith.domain.repository.UserDataRepository
import com.sanad.hadith.domain.repository.BackupRepository
import com.sanad.hadith.domain.verification.VerificationRepository
import com.sanad.hadith.dataset.AppTrustedChecksums
import com.sanad.hadith.dataset.BundledDatasets
import com.sanad.hadith.domain.integrity.DatasetChecksumVerifier
import com.sanad.hadith.domain.repository.DatasetRepository
import com.sanad.hadith.domain.repository.LibraryRepository
import com.sanad.hadith.domain.repository.PreferencesRepository
import com.sanad.hadith.domain.repository.SearchRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val Context.preferencesStore by preferencesDataStore(name = "sanad_preferences")

/**
 * Manual dependency injection (ADR-5): one place that creates the app's long-lived
 * objects. Everything is created lazily, on first use.
 *
 * @param contentDatabaseOverride tests only: use this content database instead of content.db.
 */
class AppContainer(
    context: Context,
    private val contentDatabaseOverride: (() -> ContentDatabase)? = null,
) {
    private val appContext = context.applicationContext

    /** No dataset is trusted until its checksum is reviewed and added to [AppTrustedChecksums]. */
    val checksumVerifier: DatasetChecksumVerifier by lazy { DatasetChecksumVerifier(AppTrustedChecksums) }

    private val contentLock = Mutex()
    private var content: ContentDatabase? = null

    /** Results of installing bundled datasets at first use (empty when none are bundled). */
    var installResults: List<InstallResult> = emptyList()
        private set

    /**
     * Immutable Hadith content, separate file from user data. On first use, any bundled dataset
     * is installed only if its SHA-256 matches the trusted value; then content.db is opened.
     */
    suspend fun contentDatabase(): ContentDatabase = contentLock.withLock {
        content ?: withContext(Dispatchers.IO) {
            contentDatabaseOverride?.invoke() ?: run {
                val installer = BundledDatasetInstaller(appContext.getDatabasePath(ContentDatabase.FILE_NAME), checksumVerifier)
                installResults = BundledDatasets.all(appContext).map(installer::install)
                ContentDatabase.create(appContext)
            }
        }.also { content = it }
    }

    private val contentDaoProvider = ContentDaoProvider { contentDatabase().contentDao() }

    /** User-created data only: bookmarks, notes, recents, search history. */
    val userDatabase: UserDatabase by lazy { UserDatabase.create(appContext) }

    val preferencesRepository: PreferencesRepository by lazy {
        DataStorePreferencesRepository(appContext.preferencesStore)
    }

    val datasetRepository: DatasetRepository by lazy { RoomDatasetRepository(contentDaoProvider) }
    val libraryRepository: LibraryRepository by lazy { RoomLibraryRepository(contentDaoProvider) }
    val searchRepository: SearchRepository by lazy { RoomSearchRepository(contentDaoProvider) }
    val verificationRepository: VerificationRepository by lazy { RoomVerificationRepository(contentDaoProvider) }
    val userDataRepository: UserDataRepository by lazy { RoomUserDataRepository(userDatabase, libraryRepository) }
    val backupRepository: BackupRepository by lazy { JsonBackupRepository(userDatabase, preferencesRepository) }
}
