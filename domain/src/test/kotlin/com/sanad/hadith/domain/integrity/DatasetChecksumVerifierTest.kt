package com.sanad.hadith.domain.integrity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Uses neutral, non-religious test bytes only. */
class DatasetChecksumVerifierTest {

    private val content = "TEST FILE — not religious content".toByteArray()

    private fun trustedWith(value: String?) = object : TrustedChecksums {
        override fun expectedSha256(datasetId: String, datasetVersion: String) =
            if (datasetId == "test-dataset" && datasetVersion == "1.0.0") value else null
    }

    @Test
    fun knownSha256Vector() {
        // Standard test vector: SHA-256("abc")
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            Sha256.of("abc".toByteArray()),
        )
    }

    @Test
    fun matchingTrustedChecksumIsVerified() {
        val verifier = DatasetChecksumVerifier(trustedWith(Sha256.of(content)))
        assertEquals(ChecksumResult.Verified, verifier.verify("test-dataset", "1.0.0", content.inputStream()))
    }

    @Test
    fun uppercaseTrustedValueIsAccepted() {
        val verifier = DatasetChecksumVerifier(trustedWith(Sha256.of(content).uppercase()))
        assertEquals(ChecksumResult.Verified, verifier.verify("test-dataset", "1.0.0", content.inputStream()))
    }

    @Test
    fun modifiedFileIsRejected() {
        val verifier = DatasetChecksumVerifier(trustedWith(Sha256.of(content)))
        val tampered = content.copyOf().also { it[0] = (it[0] + 1).toByte() }
        assertTrue(verifier.verify("test-dataset", "1.0.0", tampered.inputStream()) is ChecksumResult.Mismatch)
    }

    @Test
    fun unknownDatasetIsRejectedNotAccepted() {
        val verifier = DatasetChecksumVerifier(trustedWith(Sha256.of(content)))
        assertEquals(ChecksumResult.NoTrustedChecksum, verifier.verify("other", "1.0.0", content.inputStream()))
        assertEquals(ChecksumResult.NoTrustedChecksum, verifier.verify("test-dataset", "2.0.0", content.inputStream()))
    }

    @Test
    fun phaseOneTrustsNothing() {
        val verifier = DatasetChecksumVerifier(NoTrustedChecksums)
        assertEquals(ChecksumResult.NoTrustedChecksum, verifier.verify("any", "1", content.inputStream()))
    }
}
