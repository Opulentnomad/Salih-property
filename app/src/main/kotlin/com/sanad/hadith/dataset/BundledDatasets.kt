package com.sanad.hadith.dataset

import android.content.Context
import com.sanad.hadith.data.BundledDataset
import com.sanad.hadith.domain.integrity.TrustedChecksums

/**
 * Datasets shipped inside the app's assets.
 *
 * EMPTY ON PURPOSE: no Hadith dataset has completed licensing and provenance verification
 * (docs/DATA_SOURCES_AND_LICENSES.md). To add one after approval, see docs/DATA_IMPORT_GUIDE.md:
 *   1. build it with tools/dataset-builder,
 *   2. put the file in app/src/main/assets/datasets/,
 *   3. register it here AND add its output SHA-256 to [AppTrustedChecksums] (stored separately).
 */
object BundledDatasets {
    fun all(context: Context): List<BundledDataset> = emptyList()
}

/**
 * Trusted SHA-256 values, kept in code and separate from the dataset files they describe.
 * A matching checksum proves the file is unchanged; it does not prove the data's source.
 */
object AppTrustedChecksums : TrustedChecksums {
    private val trusted: Map<Pair<String, String>, String> = emptyMap()

    override fun expectedSha256(datasetId: String, datasetVersion: String): String? = trusted[datasetId to datasetVersion]
}
