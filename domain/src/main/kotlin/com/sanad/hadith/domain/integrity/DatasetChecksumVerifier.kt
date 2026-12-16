package com.sanad.hadith.domain.integrity

import java.io.InputStream

/** Outcome of comparing a dataset file against its independently stored trusted checksum. */
sealed interface ChecksumResult {
    /** File matches the trusted value. (Integrity only — not proof of source authenticity.) */
    data object Verified : ChecksumResult

    /** No trusted value is registered: the file must be rejected, never accepted by default. */
    data object NoTrustedChecksum : ChecksumResult

    data class Mismatch(val expected: String, val actual: String) : ChecksumResult
}

class DatasetChecksumVerifier(private val trusted: TrustedChecksums) {

    fun verify(datasetId: String, datasetVersion: String, file: InputStream): ChecksumResult {
        if (trusted.expectedSha256(datasetId, datasetVersion) == null) return ChecksumResult.NoTrustedChecksum
        return verifyHash(datasetId, datasetVersion, Sha256.of(file))
    }

    /** Compares an already computed lower-case hex SHA-256 with the trusted value. */
    fun verifyHash(datasetId: String, datasetVersion: String, actualSha256: String): ChecksumResult {
        val expected = trusted.expectedSha256(datasetId, datasetVersion)?.lowercase()
            ?: return ChecksumResult.NoTrustedChecksum
        val actual = actualSha256.lowercase()
        return if (constantTimeEquals(expected, actual)) ChecksumResult.Verified
        else ChecksumResult.Mismatch(expected = expected, actual = actual)
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) diff = diff or (a[i].code xor b[i].code)
        return diff == 0
    }
}
