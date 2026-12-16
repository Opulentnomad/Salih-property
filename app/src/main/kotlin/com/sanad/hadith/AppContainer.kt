package com.sanad.hadith

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.preferencesDataStore
import com.sanad.hadith.core.arabic.ArabicNormalizer
import com.sanad.hadith.core.database.content.ContentDatabase
import com.sanad.hadith.core.database.user.UserDatabase
import com.sanad.hadith.core.datasetpackage.TrustedKey
import com.sanad.hadith.data.ContentDaoProvider
import com.sanad.hadith.data.DataStorePreferencesRepository
import com.sanad.hadith.data.JsonBackupRepository
import com.sanad.hadith.data.RoomDatasetRepository
import com.sanad.hadith.data.RoomLibraryRepository
import com.sanad.hadith.data.RoomSearchRepository
import com.sanad.hadith.data.RoomUserDataRepository
import com.sanad.hadith.data.RoomVerificationRepository
import com.sanad.hadith.data.dataset.ContentChanges
import com.sanad.hadith.data.dataset.DatasetStore
import com.sanad.hadith.data.dataset.InstallHooks
import com.sanad.hadith.data.dataset.SchemaExpectation
import com.sanad.hadith.data.dataset.StoreDatasetManagementRepository
import com.sanad.hadith.dataset.BundledPackages
import com.sanad.hadith.dataset.TrustedDatasetKeys
import com.sanad.hadith.domain.dataset.DatasetManagementRepository
import com.sanad.hadith.domain.dataset.DatasetRejected
import com.sanad.hadith.domain.repository.BackupRepository
import com.sanad.hadith.domain.repository.DatasetRepository
import com.sanad.hadith.domain.repository.LibraryRepository
import com.sanad.hadith.domain.repository.PreferencesRepository
import com.sanad.hadith.domain.repository.SearchRepository
import com.sanad.hadith.domain.repository.UserDataRepository
import com.sanad.hadith.domain.verification.VerificationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private val Context.preferencesStore by preferencesDataStore(name = "sanad_preferences")

/**
 * Manual dependency injection (ADR-5): one place that creates the app's long-lived
 * objects. Everything is created lazily, on first use.
 *
 * @param contentDatabaseOverride tests only: use this content database instead of the installed one.
 * @param trustedKeys public keys accepted on dataset packages (tests may pass a test key).
 * @param allowFixtureDatasets tests only: allow the neutral "fixture-" dataset to be installed.
 */
class AppContainer(
    context: Context,
    trustedKeys: List<TrustedKey> = TrustedDatasetKeys.keys,
    allowFixtureDatasets: Boolean = false,
    installHooks: InstallHooks = InstallHooks.NONE,
    // Last, so that `AppContainer(app) { db }` in tests means this override.
    private val contentDatabaseOverride: (() -> ContentDatabase)? = null,
) {
    private val appContext = context.applicationContext

    /** Installed datasets (files/datasets). Every package is checked: signature, checksum, metadata, schema, integrity. */
    val datasetStore = DatasetStore(
        root = File(appContext.filesDir, "datasets"),
        trustedKeys = trustedKeys,
        expected = SchemaExpectation(ContentDatabase.SCHEMA_VERSION, ContentDatabase.SCHEMA_IDENTITY_HASH, ArabicNormalizer.VERSION),
        allowFixtures = allowFixtureDatasets,
        hooks = installHooks,
    )

    val contentChanges = ContentChanges()

    private val contentLock = Mutex()
    private var content: ContentDatabase? = null
    private var recovered = false

    /**
     * Immutable Hadith content, a separate file from user data: the ACTIVE installed dataset,
     * or an empty database when none is installed. Leftovers of an interrupted install are
     * removed first.
     */
    suspend fun contentDatabase(): ContentDatabase = contentLock.withLock {
        content ?: withContext(Dispatchers.IO) { contentDatabaseOverride?.invoke() ?: openActive() }.also { content = it }
    }

    private fun openActive(): ContentDatabase {
        // Once per process start: a package the user is checking right now must not be removed.
        if (!recovered) { datasetStore.recover(); recovered = true }
        if (datasetStore.active() == null) installBundled()
        val active = datasetStore.active()
        return if (active != null) ContentDatabase.create(appContext, active.database.absolutePath) else ContentDatabase.create(appContext)
    }

    private fun installBundled() {
        for (name in BundledPackages.assetNames) {
            try {
                datasetStore.activate(datasetStore.stage { appContext.assets.open("datasets/$name") }.token)
                return
            } catch (e: DatasetRejected) {
                Log.w("SANAD", "bundled package $name refused at ${e.step}: ${e.detail}")
            }
        }
    }

    /** Runs a store change with the content database closed, then lets every screen reload. */
    private suspend fun switchContent(block: () -> Unit) {
        contentLock.withLock {
            withContext(Dispatchers.IO) {
                if (contentDatabaseOverride == null) { content?.close(); content = null }
                block()
            }
        }
        contentChanges.bump()
    }

    private val contentDaoProvider = ContentDaoProvider { contentDatabase().contentDao() }

    /** User-created data only: bookmarks, notes, recents, search history. */
    val userDatabase: UserDatabase by lazy { UserDatabase.create(appContext) }

    val preferencesRepository: PreferencesRepository by lazy {
        DataStorePreferencesRepository(appContext.preferencesStore)
    }

    val datasetRepository: DatasetRepository by lazy { RoomDatasetRepository(contentChanges, contentDaoProvider) }
    val datasetManagementRepository: DatasetManagementRepository by lazy {
        StoreDatasetManagementRepository(datasetStore, contentDaoProvider, contentChanges, ::switchContent)
    }
    val libraryRepository: LibraryRepository by lazy { RoomLibraryRepository(contentDaoProvider) }
    val searchRepository: SearchRepository by lazy { RoomSearchRepository(contentDaoProvider) }
    val verificationRepository: VerificationRepository by lazy { RoomVerificationRepository(contentDaoProvider) }
    val userDataRepository: UserDataRepository by lazy {
        RoomUserDataRepository(userDatabase, libraryRepository, contentGeneration = contentChanges.generation)
    }
    val backupRepository: BackupRepository by lazy { JsonBackupRepository(userDatabase, preferencesRepository) }
}
