package com.sanad.hadith.domain.model

/**
 * Whether a verified Hadith dataset is installed.
 *
 * Phase 1 ships with no dataset, so the app always reports [NotInstalled] and every
 * screen shows an honest empty state instead of placeholder content.
 */
sealed interface DatasetStatus {
    data object NotInstalled : DatasetStatus

    data class Installed(
        val datasetId: String,
        val datasetVersion: String,
        val sourceName: String,
        val license: String,
        val recordCount: Int,
    ) : DatasetStatus
}
