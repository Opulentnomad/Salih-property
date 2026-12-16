package com.sanad.hadith.data

import androidx.test.core.app.ApplicationProvider
import com.sanad.hadith.core.arabic.ArabicNormalizer
import com.sanad.hadith.core.database.content.ContentDatabase
import com.sanad.hadith.data.dataset.DatasetStore
import com.sanad.hadith.data.dataset.SchemaExpectation
import com.sanad.hadith.domain.model.SearchMode
import com.sanad.hadith.domain.model.SearchQuery
import com.sanad.hadith.domain.verification.VerificationCategory
import com.sanad.hadith.tools.builder.DatasetBuilder
import com.sanad.hadith.tools.builder.Packaging
import com.sanad.hadith.tools.builder.fixtures.NeutralFixture
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * Phase 6 performance on a LARGE NEUTRAL dataset (generated sentences about books, not religious
 * content). Measured on the build computer's JVM with Robolectric's SQLite, NOT on a phone:
 * the numbers show the order of magnitude and catch large regressions only.
 * Results: build/reports/performance.md (copied into docs/TESTING.md).
 * Record count: environment variable SANAD_PERF_RECORDS (default 40 000).
 */
@RunWith(RobolectricTestRunner::class)
class LargeDatasetPerformanceTest {
    @get:Rule val tmp = TemporaryFolder()
    private val rows = mutableListOf<String>()

    private fun <T> time(what: String, runs: Int = 1, limitMs: Long, block: () -> T): T {
        val times = mutableListOf<Long>()
        var result: T? = null
        repeat(runs) {
            val t0 = System.nanoTime()
            result = block()
            times += (System.nanoTime() - t0) / 1_000_000
        }
        val median = times.sorted()[times.size / 2]
        rows += if (runs == 1) "| $what | ${times[0]} ms | — |" else "| $what | ${times[0]} ms | $median ms |"
        assertTrue("$what took ${median} ms (limit $limitMs ms)", median <= limitMs)
        @Suppress("UNCHECKED_CAST") return result as T
    }

    @Test fun largeNeutralDataset() {
        val records = System.getenv("SANAD_PERF_RECORDS")?.toIntOrNull() ?: 40_000
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()

        val source = NeutralFixture.writeLargePackage(tmp.newFolder("source"), records)
        val db = File(tmp.root, "content.db")
        val build = time("Build content.db with the dataset builder (validate + index)", limitMs = 600_000) {
            DatasetBuilder().build(source, db, allowFixture = true)
        }
        assertTrue(build.report.errors.toString(), build.outputSha256 != null)

        val (sk, pk) = NeutralFixture.testKeys(tmp.newFolder("keys"))
        val pkg = File(tmp.root, "large.sanad")
        time("Sign the package (pack)", limitMs = 120_000) { Packaging.pack(db, sk, pkg, allowFixture = true) }

        val store = DatasetStore(
            tmp.newFolder("datasets"), listOf(Packaging.readPublicKey(pk)),
            SchemaExpectation(ContentDatabase.SCHEMA_VERSION, ContentDatabase.SCHEMA_IDENTITY_HASH, ArabicNormalizer.VERSION), allowFixtures = true,
        )
        val staged = time("Install: copy + all 7 checks (signature, SHA-256, metadata, schema, integrity, every record's text hash)", limitMs = 600_000) {
            store.stage { pkg.inputStream() }
        }
        time("Install: atomic switch", limitMs = 10_000) { store.activate(staged.token) }
        val installed = store.active()!!

        val room = ContentDatabase.create(context, installed.database.absolutePath)
        try {
            val p = ContentDaoProvider { room.contentDao() }
            val library = RoomLibraryRepository(p)
            val search = RoomSearchRepository(p)
            val verify = RoomVerificationRepository(p)
            runBlocking {
                val cols = time("Library: list collections (first query opens the database)", limitMs = 10_000) { runBlocking { library.collections() } }
                assertEquals(records, cols.sumOf { it.hadithCount })
                time("Library: first page of 50 records", runs = 5, limitMs = 2_000) { runBlocking { library.hadiths("fxl-1", null, 0, 50) } }
                time("Library: page of 50 deep in a collection", runs = 5, limitMs = 2_000) { runBlocking { library.hadiths("fxl-1", null, records / 4 - 100, 50) } }
                time("Home: record of the day", runs = 5, limitMs = 2_000) { runBlocking { library.hadithForDay(20_000) } }
                time("Open one record (details)", runs = 5, limitMs = 2_000) { runBlocking { library.hadith("fxl-2:77") } }

                val common = time("Search, all words, very common word «المكتبة» (first page of 20)", runs = 5, limitMs = 5_000) {
                    runBlocking { search.search(SearchQuery("المكتبة", SearchMode.ALL_WORDS), 0, 20) }
                }
                assertTrue(common.total > records / 4)
                time("Search, all words, two words «القاموس الكبير»", runs = 5, limitMs = 5_000) {
                    runBlocking { search.search(SearchQuery("القاموس الكبير", SearchMode.ALL_WORDS), 0, 20) }
                }
                time("Search, exact phrase «المخطوطة القديمة في المساء»", runs = 5, limitMs = 5_000) {
                    runBlocking { search.search(SearchQuery("المخطوطة القديمة في المساء", SearchMode.EXACT_PHRASE), 0, 20) }
                }
                time("Search, page 50 (offset 1000)", runs = 5, limitMs = 5_000) {
                    runBlocking { search.search(SearchQuery("المكتبة", SearchMode.ALL_WORDS), 1000, 20) }
                }
                time("Search, word with no result", runs = 5, limitMs = 5_000) {
                    runBlocking { search.search(SearchQuery("كلمةغيرموجودة", SearchMode.ALL_WORDS), 0, 20) }
                }

                val full = library.hadith("fxl-3:500")!!.summary.text
                val strong = time("Verify: a whole record's text", runs = 5, limitMs = 10_000) { runBlocking { verify.verify(full) } }
                assertEquals(VerificationCategory.STRONG_TEXTUAL_MATCH, strong.category)
                val part = full.split(" ").drop(4).take(10).joinToString(" ")
                time("Verify: a 10-word part of a record", runs = 5, limitMs = 10_000) { runBlocking { verify.verify(part) } }
                time("Verify: an unrelated sentence (no result)", runs = 5, limitMs = 10_000) {
                    runBlocking { verify.verify("قطة صغيرة تلعب في الحديقة الخضراء قرب النافذة") }
                }
            }
        } finally {
            room.close()
        }

        val report = buildString {
            appendLine("Records: $records (large neutral fixture), content.db: ${db.length() / 1024 / 1024} MB, package: ${pkg.length() / 1024 / 1024} MB")
            appendLine("Machine: build computer JVM + Robolectric SQLite (not a phone)")
            appendLine()
            appendLine("| Operation | First run | Median of 5 |")
            appendLine("|---|---|---|")
            rows.forEach { appendLine(it) }
        }
        println(report)
        File("build/reports").mkdirs()
        File("build/reports/performance.md").writeText(report)
    }
}
