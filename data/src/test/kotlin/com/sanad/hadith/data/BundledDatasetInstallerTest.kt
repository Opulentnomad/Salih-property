package com.sanad.hadith.data

import com.sanad.hadith.domain.integrity.DatasetChecksumVerifier
import com.sanad.hadith.domain.integrity.NoTrustedChecksums
import com.sanad.hadith.domain.integrity.Sha256
import com.sanad.hadith.domain.integrity.TrustedChecksums
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BundledDatasetInstallerTest {
    @get:Rule val tmp = TemporaryFolder()

    private val payload = "neutral test bytes".toByteArray()
    private val bundle = BundledDataset("example-dataset", "1.0.0") { payload.inputStream() }
    private fun trusted(sha: String) = DatasetChecksumVerifier(object : TrustedChecksums {
        override fun expectedSha256(datasetId: String, datasetVersion: String) =
            sha.takeIf { datasetId == "example-dataset" && datasetVersion == "1.0.0" }
    })

    @Test fun installsOnlyWhenTrustedChecksumMatches() {
        val db = tmp.root.resolve("databases/content.db")
        val installer = BundledDatasetInstaller(db, trusted(Sha256.of(payload).uppercase()))
        assertEquals(InstallResult.Installed, installer.install(bundle))
        assertArrayEquals(payload, db.readBytes())
        assertEquals(InstallResult.AlreadyInstalled, installer.install(bundle))
    }

    @Test fun noTrustedChecksumMeansNoInstall() {
        val db = tmp.root.resolve("content.db")
        assertEquals(InstallResult.NoTrustedChecksum, BundledDatasetInstaller(db, DatasetChecksumVerifier(NoTrustedChecksums)).install(bundle))
        assertFalse(db.exists())
    }

    @Test fun mismatchLeavesExistingDatabaseUnchanged() {
        val db = tmp.root.resolve("content.db").apply { writeText("previous") }
        val result = BundledDatasetInstaller(db, trusted("0".repeat(64))).install(bundle)
        assertTrue(result is InstallResult.Mismatch)
        assertEquals("previous", db.readText())
        assertTrue(tmp.root.listFiles()!!.none { it.name.contains("incoming") })
    }

    @Test fun fixtureDatasetsAreNeverInstalled() {
        val db = tmp.root.resolve("content.db")
        val fixture = BundledDataset("fixture-neutral", "1.0.0") { payload.inputStream() }
        assertEquals(InstallResult.RefusedFixture, BundledDatasetInstaller(db, trusted(Sha256.of(payload))).install(fixture))
        assertFalse(db.exists())
    }
}
