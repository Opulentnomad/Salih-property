package com.sanad.hadith.domain.repository

import com.sanad.hadith.domain.model.DatasetStatus
import kotlinx.coroutines.flow.Flow

/** Read-only view of the installed Hadith dataset (the immutable content database). */
interface DatasetRepository {
    val status: Flow<DatasetStatus>
}
