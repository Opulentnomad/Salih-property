package com.sanad.hadith.data

import com.sanad.hadith.data.dataset.ContentChanges
import com.sanad.hadith.domain.model.DatasetStatus
import com.sanad.hadith.domain.repository.DatasetRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * Reports what is installed in the content database. Only datasets recorded with a
 * PASSED validation status count as installed; otherwise the app says so honestly.
 * Follows the active database when a dataset is installed or rolled back.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RoomDatasetRepository(changes: ContentChanges = ContentChanges(), private val provider: ContentDaoProvider) : DatasetRepository {
    override val status: Flow<DatasetStatus> = changes.generation.flatMapLatest {
        flow { emitAll(provider.dao().observeInstalledDataset()) }
    }.map { meta ->
        if (meta == null) DatasetStatus.NotInstalled
        else DatasetStatus.Installed(
            datasetId = meta.datasetId,
            datasetVersion = meta.datasetVersion,
            sourceName = meta.sourceName,
            license = meta.license,
            recordCount = meta.recordCount,
        )
    }
}
