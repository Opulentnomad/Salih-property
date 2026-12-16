package com.sanad.hadith.data

import com.sanad.hadith.domain.integrity.ChecksumResult
import com.sanad.hadith.domain.integrity.DatasetChecksumVerifier
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.DigestInputStream
import java.security.MessageDigest

/** A dataset file shipped inside the app (assets), declared in code. */
data class BundledDataset(
    val datasetId: String,
    val datasetVersion: String,
    val open: () -> InputStream,
)

sealed interface InstallResult {
    data object Installed : InstallResult
    data object AlreadyInstalled : InstallResult
    data object RefusedFixture : InstallResult
    data object NoTrustedChecksum : InstallResult
    data class Mismatch(val expected: String, val actual: String) : InstallResult
}

/**
 * Installs a bundled dataset as content.db, but ONLY if its SHA-256 equals the trusted value
 * held separately in app code ([DatasetChecksumVerifier] / TrustedChecksums).
 *
 * The file is copied to a temporary file while hashing, checked, and only then moved into
 * place in one atomic step. On any failure the existing database is left unchanged.
 * Must run before the content database is opened.
 */
class BundledDatasetInstaller(
    private val databaseFile: File,
    private val verifier: DatasetChecksumVerifier,
) {
    private val stateFile = File(databaseFile.path + ".installed")

    fun install(bundle: BundledDataset): InstallResult {
        if (bundle.datasetId.startsWith(FIXTURE_PREFIX)) return InstallResult.RefusedFixture
        val marker = "${bundle.datasetId}\n${bundle.datasetVersion}\n"
        if (databaseFile.isFile && stateFile.isFile && stateFile.readText() == marker) return InstallResult.AlreadyInstalled

        databaseFile.parentFile?.mkdirs()
        val temp = File(databaseFile.parentFile, ".${databaseFile.name}.incoming")
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            DigestInputStream(bundle.open(), digest).use { input -> temp.outputStream().use { input.copyTo(it) } }
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            when (val r = verifier.verifyHash(bundle.datasetId, bundle.datasetVersion, actual)) {
                ChecksumResult.NoTrustedChecksum -> return InstallResult.NoTrustedChecksum
                is ChecksumResult.Mismatch -> return InstallResult.Mismatch(r.expected, r.actual)
                ChecksumResult.Verified -> Unit
            }
            for (suffix in listOf("-journal", "-wal", "-shm")) File(databaseFile.path + suffix).delete()
            Files.move(temp.toPath(), databaseFile.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            val stateTemp = File(stateFile.path + ".tmp").apply { writeText(marker) }
            Files.move(stateTemp.toPath(), stateFile.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            return InstallResult.Installed
        } finally {
            temp.delete()
        }
    }

    companion object {
        /** Test fixtures (tools/dataset-builder) use this prefix; they are never installed. */
        const val FIXTURE_PREFIX = "fixture-"
    }
}
