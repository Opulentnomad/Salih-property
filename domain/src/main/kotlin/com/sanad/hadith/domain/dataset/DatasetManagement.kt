package com.sanad.hadith.domain.dataset

import kotlinx.coroutines.flow.Flow

/**
 * The checks a dataset package goes through, in this exact order (spec §9, Phase 5).
 * A package is rejected at the FIRST step that fails; later steps never run.
 */
enum class DatasetCheckStep {
    /** The file is a complete package with exactly the expected parts. */
    FILE,

    /** The package description is signed by a key held in the app (Ed25519). */
    SIGNATURE,

    /** The signed description is complete and well formed. */
    MANIFEST,

    /** The database file has exactly the size and SHA-256 written in the signed description. */
    CHECKSUM,

    /** The database describes the same dataset, passed validation, and has the declared record count. */
    METADATA,

    /** The database layout is the one this version of the app was built for. */
    SCHEMA,

    /** SQLite integrity, foreign keys, and the stored SHA-256 of every record text. */
    INTEGRITY,
}

/** A package was refused at [step]. [detail] is technical (English) and meant for logs and reports. */
class DatasetRejected(val step: DatasetCheckStep, val detail: String) : Exception("$step: $detail")

/** What a signed package says about itself (after its signature was verified). */
data class PackageInfo(
    val datasetId: String,
    val datasetVersion: String,
    val sourceName: String,
    val license: String,
    val recordCount: Int,
    val contentSha256: String,
    val contentSize: Long,
    val keyId: String,
    val packageCreatedAt: String,
)

/** A dataset that is installed (active or kept for rollback). */
data class InstalledDatasetInfo(val pkg: PackageInfo, val installedAt: Long)

/** A package that passed every check and waits for the user to activate it. */
data class StagedDataset(val token: String, val pkg: PackageInfo, val checksPassed: List<DatasetCheckStep>)

/** The import report stored inside the dataset by the builder, shown as is. */
data class DatasetReport(
    val datasetId: String,
    val datasetVersion: String,
    val sourceName: String,
    val sourceReference: String,
    val sourceVersion: String?,
    val retrievedAt: Long,
    val license: String,
    val licenseEvidence: String,
    val builderVersion: String,
    val sourcePackageSha256: String,
    val recordCount: Int,
    val expectedRecordCount: Int?,
    val validationStatus: String,
    val reportCreatedAt: Long?,
    val imported: Int?,
    val rejected: Int?,
    val duplicates: Int?,
    val missingReferences: Int?,
    val warnings: List<String>,
    val reportSha256: String?,
)

data class DatasetOverview(
    val active: InstalledDatasetInfo?,
    val previous: InstalledDatasetInfo?,
    val report: DatasetReport?,
    val trustedKeyIds: List<String>,
)

/** Install, inspect and roll back datasets. Nothing here uses the network. */
interface DatasetManagementRepository {
    /** Re-emits after every install or rollback. */
    val overview: Flow<DatasetOverview>

    /** Copies and checks a package (all steps). Throws [DatasetRejected]; nothing installed changes. */
    suspend fun stage(open: () -> java.io.InputStream): StagedDataset

    /** Makes a staged package the active dataset in one atomic step; the old one is kept for rollback. */
    suspend fun activate(token: String): InstalledDatasetInfo

    /** Deletes a staged package that the user did not activate. */
    suspend fun discard(token: String)

    /** Checks the previous dataset again, then makes it active. Throws [DatasetRejected] if it fails. */
    suspend fun rollback(): InstalledDatasetInfo
}
