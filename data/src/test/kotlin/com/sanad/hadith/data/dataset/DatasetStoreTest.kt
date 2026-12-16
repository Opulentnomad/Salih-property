package com.sanad.hadith.data.dataset

import androidx.test.core.app.ApplicationProvider
import com.sanad.hadith.core.arabic.ArabicNormalizer
import com.sanad.hadith.core.database.content.ContentDatabase
import com.sanad.hadith.core.datasetpackage.TrustedKey
import com.sanad.hadith.domain.dataset.DatasetCheckStep
import com.sanad.hadith.domain.dataset.DatasetRejected
import com.sanad.hadith.domain.integrity.Sha256
import com.sanad.hadith.tools.builder.Packaging
import com.sanad.hadith.tools.builder.fixtures.NeutralFixture
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.File
import java.sql.Connection
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Phase 5 acceptance: tampered, unsigned, wrong-key, truncated and wrong-schema packages are
 * rejected and the installed dataset is unchanged; a crash at any point of an install leaves a
 * working dataset (the old one, or the new one once it was switched on); rollback re-checks.
 */
@RunWith(RobolectricTestRunner::class)
class DatasetStoreTest {
    @get:Rule val tmp = TemporaryFolder()

    private class SimulatedCrash : Error("simulated crash")

    private lateinit var work: File
    private lateinit var privateKey: File
    private lateinit var key: TrustedKey
    private lateinit var root: File
    private val expected = SchemaExpectation(ContentDatabase.SCHEMA_VERSION, ContentDatabase.SCHEMA_IDENTITY_HASH, ArabicNormalizer.VERSION)

    @Before fun setUp() {
        work = tmp.newFolder("work")
        val (sk, pk) = NeutralFixture.testKeys(tmp.newFolder("keys"))
        privateKey = sk
        key = Packaging.readPublicKey(pk)
        root = tmp.newFolder("datasets")
    }

    private fun store(hooks: InstallHooks = InstallHooks.NONE, keys: List<TrustedKey> = listOf(key), allowFixtures: Boolean = true) =
        DatasetStore(root, keys, expected, allowFixtures, hooks)

    private fun pkg(version: String = "1.0.0", mutateDb: (Connection) -> Unit = {}) = NeutralFixture.signedPackage(work, privateKey, version, mutateDb)

    private fun install(s: DatasetStore, f: File) = s.activate(s.stage { f.inputStream() }.token)

    private fun rejectedAt(step: DatasetCheckStep, s: DatasetStore, bytes: ByteArray) {
        try {
            s.stage { bytes.inputStream() }; fail("expected rejection at $step")
        } catch (e: DatasetRejected) {
            assertEquals(e.detail, step, e.step)
        }
    }

    /** Rewrites a package's ZIP entries (to tamper with it AFTER signing). */
    private fun rewrite(f: File, change: (String, ByteArray) -> ByteArray?): ByteArray {
        val entries = ZipInputStream(f.inputStream()).use { z -> generateSequence { z.nextEntry }.map { it.name to z.readBytes() }.toList() }
        return ByteArrayOutputStream().also { o ->
            ZipOutputStream(o).use { z -> entries.forEach { (n, b) -> change(n, b)?.let { z.putNextEntry(ZipEntry(n)); z.write(it); z.closeEntry() } } }
        }.toByteArray()
    }

    private fun snapshot(s: DatasetStore): Pair<String, String> {
        val a = s.active()!!
        return a.manifest.datasetVersion to Sha256.of(a.database.readBytes())
    }

    private fun assertClean() {
        assertTrue("staging left behind", File(root, "staging").listFiles().isNullOrEmpty())
        assertTrue(!File(root, "state.json.tmp").exists())
    }

    @Test fun signedPackageInstallsAndRoomOpensIt() {
        val s = store()
        val installed = install(s, pkg())
        assertEquals("1.0.0", installed.manifest.datasetVersion)
        assertEquals(6, installed.manifest.recordCount)
        assertNull(s.previous())
        // The checks did not change a single byte: the file still has the signed SHA-256.
        assertEquals(installed.manifest.contentSha256, Sha256.of(s.active()!!.database.readBytes()))
        val db = ContentDatabase.create(ApplicationProvider.getApplicationContext(), s.active()!!.database.absolutePath)
        try {
            assertEquals(6, runBlocking { db.contentDao().hadithCount() })
        } finally {
            db.close()
        }
        assertClean()
    }

    @Test fun badPackagesAreRejectedAndTheInstalledDatasetIsUnchanged() {
        val s = store()
        install(s, pkg())
        val before = snapshot(s)
        val slotsBefore = File(root, "slots").list()!!.toSet()
        val good = pkg("2.0.0")

        // tampered after signing: one byte of the database changed
        rejectedAt(DatasetCheckStep.CHECKSUM, s, rewrite(good) { n, b -> if (n == "content.db") b.copyOf().also { it[5000] = (it[5000] + 1).toByte() } else b })
        // tampered description
        rejectedAt(DatasetCheckStep.SIGNATURE, s, rewrite(good) { n, b -> if (n == "package.json") b.toString(Charsets.UTF_8).replace("2.0.0", "3.0.0").toByteArray() else b })
        // unsigned
        rejectedAt(DatasetCheckStep.SIGNATURE, s, rewrite(good) { n, b -> if (n == "package.sig") ByteArray(0) else b })
        // signed with a key the app does not trust
        val (otherSk, _) = NeutralFixture.testKeys(tmp.newFolder("other"))
        rejectedAt(DatasetCheckStep.SIGNATURE, s, NeutralFixture.signedPackage(work, otherSk, "2.0.0").readBytes())
        // truncated
        val bytes = good.readBytes()
        for (cut in listOf(100, bytes.size / 2, bytes.size - 10)) {
            try { s.stage { bytes.copyOf(cut).inputStream() }; fail("cut $cut accepted") } catch (e: DatasetRejected) {
                assertTrue(e.step == DatasetCheckStep.FILE || e.step == DatasetCheckStep.CHECKSUM)
            }
        }
        // validly signed, but the database is wrong
        rejectedAt(DatasetCheckStep.SCHEMA, s, pkg("2.0.0") { it.createStatement().execute("PRAGMA user_version = 2") }.readBytes())
        rejectedAt(DatasetCheckStep.SCHEMA, s, pkg("2.0.0") { it.createStatement().execute("UPDATE room_master_table SET identity_hash = 'other'") }.readBytes())
        rejectedAt(DatasetCheckStep.METADATA, s, pkg("2.0.0") { it.createStatement().execute("UPDATE dataset_metadata SET record_count = 5") }.readBytes())
        rejectedAt(DatasetCheckStep.METADATA, s, pkg("2.0.0") { it.createStatement().execute("UPDATE hadith SET dataset_version = '0.9' WHERE id = 2") }.readBytes())
        // (A database that did not pass validation is already refused by the builder's `pack`.)
        rejectedAt(DatasetCheckStep.INTEGRITY, s, pkg("2.0.0") { it.createStatement().execute("UPDATE hadith SET canonical_text = canonical_text || '.' WHERE id = 3") }.readBytes())
        // no trusted key at all (the app as shipped today)
        rejectedAt(DatasetCheckStep.SIGNATURE, store(keys = emptyList()), good.readBytes())
        // test fixtures are never installed outside tests
        rejectedAt(DatasetCheckStep.METADATA, store(allowFixtures = false), good.readBytes())

        assertEquals(before, snapshot(s))
        assertEquals(slotsBefore, File(root, "slots").list()!!.toSet())
        assertClean()
    }

    @Test fun crashAtAnyPointLeavesAWorkingDataset() {
        val v1 = pkg("1.0.0")
        val v2 = pkg("2.0.0")
        for (point in InstallPoint.entries) {
            root.deleteRecursively(); root.mkdirs()
            install(store(), v1)
            val before = snapshot(store())
            val crashing = store(hooks = { if (it == point) throw SimulatedCrash() })
            try {
                install(crashing, v2); fail("no crash at $point")
            } catch (e: SimulatedCrash) { }

            // The app starts again.
            val restarted = store()
            restarted.recover()
            val active = restarted.active()!!
            if (point == InstallPoint.STATE_SWITCHED) {
                assertEquals("$point", "2.0.0", active.manifest.datasetVersion)
                assertEquals("1.0.0", restarted.previous()!!.manifest.datasetVersion)
            } else {
                assertEquals("$point", before, snapshot(restarted))
                assertNull("$point", restarted.previous())
                assertEquals("$point: orphan slot not removed", 1, File(root, "slots").list()!!.size)
            }
            assertClean()
            // The active dataset still passes every check and opens.
            ContentDatabaseChecks.check(active.database, active.manifest, expected, allowFixtures = true)
        }
    }

    @Test fun rollbackChecksThePreviousDatasetAgain() {
        val s = store()
        install(s, pkg("1.0.0"))
        // the app opens v1 with Room while it is active (Android may add its locale table)
        ContentDatabase.create(ApplicationProvider.getApplicationContext(), s.active()!!.database.absolutePath).apply {
            runBlocking { contentDao().hadithCount() }; close()
        }
        install(s, pkg("2.0.0"))
        assertEquals("1.0.0", s.previous()!!.manifest.datasetVersion)

        val back = s.rollback()
        assertEquals("1.0.0", back.manifest.datasetVersion)
        assertEquals("1.0.0", s.active()!!.manifest.datasetVersion)
        assertEquals("2.0.0", s.previous()!!.manifest.datasetVersion)

        // a damaged previous dataset is refused, and nothing changes
        val prevDb = s.previous()!!.database
        java.sql.DriverManager.getConnection("jdbc:sqlite:${prevDb.absolutePath}").use {
            it.createStatement().execute("UPDATE hadith SET canonical_text = 'x' WHERE id = 1")
        }
        try { s.rollback(); fail() } catch (e: DatasetRejected) { assertEquals(DatasetCheckStep.INTEGRITY, e.step) }
        assertEquals("1.0.0", s.active()!!.manifest.datasetVersion)

        // a key that is no longer trusted: the previous dataset cannot come back
        try { store(keys = emptyList()).rollback(); fail() } catch (e: DatasetRejected) { assertEquals(DatasetCheckStep.SIGNATURE, e.step) }
    }

    @Test fun onlyTwoDatasetsAreKeptAndDiscardRemovesStaging() {
        val s = store()
        install(s, pkg("1.0.0")); install(s, pkg("2.0.0")); install(s, pkg("3.0.0"))
        assertEquals(2, File(root, "slots").list()!!.size)
        assertEquals("3.0.0", s.active()!!.manifest.datasetVersion)
        assertEquals("2.0.0", s.previous()!!.manifest.datasetVersion)
        val staged = s.stage { pkg("4.0.0").inputStream() }
        assertEquals(1, File(root, "staging").list()!!.size)
        s.discard(staged.token)
        assertClean()
        assertEquals("3.0.0", s.active()!!.manifest.datasetVersion)
        try { s.activate(staged.token); fail() } catch (e: IllegalStateException) { }
    }

    @Test fun unreadableStateKeepsEveryFile() {
        val s = store()
        install(s, pkg("1.0.0"))
        File(root, "state.json").writeText("{ damaged")
        s.recover()
        assertEquals(1, File(root, "slots").list()!!.size)
        assertNull(s.active())
    }
}
