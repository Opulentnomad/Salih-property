package com.sanad.hadith.core.database.content

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Read-only queries. There are intentionally no @Insert/@Update/@Delete methods. */
@Dao
interface ContentDao {
    @Query("SELECT * FROM dataset_metadata WHERE validation_status = 'PASSED' ORDER BY import_date DESC LIMIT 1")
    fun observeInstalledDataset(): Flow<DatasetMetadataEntity?>

    @Query("SELECT COUNT(*) FROM hadith")
    suspend fun hadithCount(): Int

    @Query("SELECT * FROM collection ORDER BY sort_index")
    fun observeCollections(): Flow<List<CollectionEntity>>
}
