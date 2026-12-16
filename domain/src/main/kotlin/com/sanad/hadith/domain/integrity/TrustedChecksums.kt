package com.sanad.hadith.domain.integrity

/**
 * Expected SHA-256 checksums for dataset files, held SEPARATELY from the datasets.
 *
 * Why separate: a checksum shipped inside (or next to) the file it describes can be
 * replaced together with the file, so it would prove nothing. Since Phase 5 the trusted
 * value comes from the Ed25519-signed package manifest, verified with public keys that are
 * compiled into the app (docs/DATASET_PACKAGE.md).
 *
 * Important limitation: a matching checksum proves the file is byte-for-byte the one
 * that was reviewed. It does NOT prove where the data came from or that it is
 * authentic — that is established by documented provenance and licensing
 * (docs/DATA_SOURCES_AND_LICENSES.md) and, for updates, by digital signatures.
 */
fun interface TrustedChecksums {
    /** Lower-case hex SHA-256 for [datasetId] at [datasetVersion], or null if none is registered. */
    fun expectedSha256(datasetId: String, datasetVersion: String): String?
}

/** Phase 1: no dataset has been approved, so no checksum is trusted. */
object NoTrustedChecksums : TrustedChecksums {
    override fun expectedSha256(datasetId: String, datasetVersion: String): String? = null
}
