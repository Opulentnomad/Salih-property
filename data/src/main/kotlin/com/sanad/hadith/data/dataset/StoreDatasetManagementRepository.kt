package com.sanad.hadith.data.dataset

import com.sanad.hadith.data.ContentDaoProvider
import com.sanad.hadith.domain.dataset.DatasetManagementRepository
import com.sanad.hadith.domain.dataset.DatasetOverview
import com.sanad.hadith.domain.dataset.DatasetReport
import com.sanad.hadith.domain.dataset.InstalledDatasetInfo
import com.sanad.hadith.domain.dataset.StagedDataset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import java.io.InputStream

/**
 * Dataset management on top of [DatasetStore]. [switchContent] runs the store change while the
 * app's content database is closed, then reopens it (see AppContainer).
 */
class StoreDatasetManagementRepository(
    private val store: DatasetStore,
    private val dao: ContentDaoProvider,
    private val changes: ContentChanges,
    private val switchContent: suspend (block: () -> Unit) -> Unit,
) : DatasetManagementRepository {
    private val lock = Mutex()
    private val refresh = MutableStateFlow(0)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override val overview: Flow<DatasetOverview> = combine(changes.generation, refresh) { a, b -> a to b }.mapLatest { load() }

    private suspend fun load(): DatasetOverview {
        val (active, previous) = withContext(Dispatchers.IO) { store.active() to store.previous() }
        val report = active?.let { report(it.manifest.datasetId) }
        return DatasetOverview(active?.info(), previous?.info(), report, store.trustedKeyIds)
    }

    private suspend fun report(datasetId: String): DatasetReport? {
        val d = dao.dao()
        val meta = d.datasetMetadata(datasetId) ?: return null
        val r = d.importReport(datasetId)
        val warnings = r?.warningsJson?.let { w ->
            runCatching { (Json.parseToJsonElement(w) as JsonArray).map { (it as JsonPrimitive).content } }.getOrDefault(emptyList())
        }.orEmpty()
        return DatasetReport(
            datasetId = meta.datasetId, datasetVersion = meta.datasetVersion, sourceName = meta.sourceName,
            sourceReference = meta.sourceReference, sourceVersion = meta.sourceVersion, retrievedAt = meta.retrievedAt,
            license = meta.license, licenseEvidence = meta.licenseEvidence, builderVersion = meta.builderVersion,
            sourcePackageSha256 = meta.checksumSha256, recordCount = meta.recordCount, expectedRecordCount = meta.expectedRecordCount,
            validationStatus = meta.validationStatus, reportCreatedAt = r?.createdAt, imported = r?.imported, rejected = r?.rejected,
            duplicates = r?.duplicates, missingReferences = r?.missingRefs, warnings = warnings, reportSha256 = r?.reportSha256,
        )
    }

    override suspend fun stage(open: () -> InputStream): StagedDataset = lock.withLock {
        val s = withContext(Dispatchers.IO) { store.stage(open) }
        StagedDataset(s.token, s.manifest.toInfo(), s.checks)
    }

    override suspend fun activate(token: String): InstalledDatasetInfo = lock.withLock {
        var result: DatasetStore.Installed? = null
        switchContent { result = store.activate(token) }
        refresh.update { it + 1 }
        result!!.info()
    }

    override suspend fun discard(token: String) = lock.withLock { withContext(Dispatchers.IO) { store.discard(token) } }

    override suspend fun rollback(): InstalledDatasetInfo = lock.withLock {
        var result: DatasetStore.Installed? = null
        switchContent { result = store.rollback() }
        refresh.update { it + 1 }
        result!!.info()
    }

    private fun DatasetStore.Installed.info() = InstalledDatasetInfo(manifest.toInfo(), installedAt)
}
