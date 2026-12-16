package com.sanad.hadith.tools.builder

import com.sanad.hadith.core.arabic.ArabicNormalizer
import com.sanad.hadith.tools.builder.fixtures.NeutralFixture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.MessageDigest
import java.sql.DriverManager

class DatasetBuilderTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun build(pkg: File, out: File = File(tmp.root, "out/content.db"), allowFixture: Boolean = true) =
        DatasetBuilder { 1_700_000_000_000 }.build(pkg, out, allowFixture) to out

    private fun sha(s: String) = MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    private fun <T> query(db: File, sql: String, read: (java.sql.ResultSet) -> T): List<T> =
        DriverManager.getConnection("jdbc:sqlite:${db.path}").use { c ->
            c.createStatement().use { st -> st.executeQuery(sql).use { rs -> buildList { while (rs.next()) add(read(rs)) } } }
        }

    @Test fun validCsvPackageBuildsAndPreservesTextExactly() {
        val (res, out) = build(NeutralFixture.writePackage(tmp.newFolder("p")))
        assertEquals(res.report.errors.toString(), "PASSED", res.report.status)
        assertTrue(out.isFile)
        val rows = query(out, "SELECT canonical_text, canonical_text_sha256, normalized_search_text, key FROM hadith ORDER BY id") {
            listOf(it.getString(1), it.getString(2), it.getString(3), it.getString(4))
        }
        assertEquals(NeutralFixture.texts.size, rows.size) // record count equals source count
        rows.forEachIndexed { i, (text, hash, norm, _) ->
            assertEquals(NeutralFixture.texts[i], text)                 // byte-for-byte unchanged
            assertEquals(sha(NeutralFixture.texts[i]), hash)            // hash of the source field
            assertEquals(ArabicNormalizer.normalize(text), norm)
        }
        assertEquals(listOf("fx-a:1", "fx-a:2", "fx-a:3", "fx-a:4", "fx-b:1", "fx-b:2"), rows.map { it[3] })
        assertEquals(res.outputSha256, sha256File(out))
    }

    @Test fun jsonPackageBuildsTheSameRecords() {
        val (res, out) = build(NeutralFixture.writePackage(tmp.newFolder("j"), format = "json"))
        assertEquals(res.report.errors.toString(), "PASSED", res.report.status)
        assertEquals(6, query(out, "SELECT COUNT(*) FROM hadith") { it.getInt(1) }.single())
    }

    @Test fun everyRecordHasProvenanceAndSchemaMatchesRoom() {
        val (_, out) = build(NeutralFixture.writePackage(tmp.newFolder("p")))
        assertEquals(0, query(out, "SELECT COUNT(*) FROM collection WHERE dataset_id IS NULL OR dataset_id NOT IN (SELECT dataset_id FROM dataset_metadata)") { it.getInt(1) }.single())
        assertEquals(0, query(out, "SELECT COUNT(*) FROM hadith h WHERE NOT EXISTS (SELECT 1 FROM collection c WHERE c.id = h.collection_id)") { it.getInt(1) }.single())
        assertEquals(RoomSchema.identityHash, query(out, "SELECT identity_hash FROM room_master_table") { it.getString(1) }.single())
        assertEquals(RoomSchema.version, query(out, "PRAGMA user_version") { it.getInt(1) }.single())
        // FTS index is populated through Room's own sync triggers
        // (fixture records 1 and 5 contain this phrase)
        assertEquals(listOf(1L, 5L), query(out, "SELECT docid FROM hadith_fts WHERE hadith_fts MATCH '\"الكتاب الجديد\"' ORDER BY docid") { it.getLong(1) })
        assertEquals(2, query(out, "SELECT level FROM chapter WHERE id = 2") { it.getInt(1) }.single())
    }

    private fun assertRejected(name: String, expectInErrors: String, mutate: (MutableMap<String, String>) -> Unit) {
        val out = File(tmp.root, "$name/content.db")
        val (res, _) = build(NeutralFixture.writePackage(tmp.newFolder("$name-pkg"), mutate = mutate), out)
        assertEquals("FAILED", res.report.status)
        assertNull(res.outputSha256)
        assertFalse("a failed run must leave no output database", out.exists())
        assertTrue(out.parentFile?.listFiles().orEmpty().none { it.name.contains("staging") })
        assertTrue("expected '$expectInErrors' in ${res.report.errors}", res.report.errors.any { expectInErrors in it })
    }

    @Test fun rejectsDuplicates() = assertRejected("dup", "duplicate hadith_number") {
        it["hadiths"] = it["hadiths"]!!.replace("fx-a,2,2,1", "fx-a,1,2,1")
    }

    @Test fun rejectsDanglingReferences() = assertRejected("ref", "unknown chapter_id 99") {
        it["hadiths"] = it["hadiths"]!!.replace("fx-a,4,4,3", "fx-a,4,4,99")
    }

    @Test fun rejectsUnknownHadithKeyInReferences() = assertRejected("ref2", "unknown hadith_key") {
        it["references"] = it["references"]!!.replace("fx-a:1,", "fx-a:77,")
    }

    @Test fun rejectsRecordCountMismatch() = assertRejected("count", "expected_record_count") {
        it["hadiths"] = it["hadiths"]!!.lines().filterNot { l -> l.startsWith("fx-b,2,") }.joinToString("\n")
    }

    @Test fun rejectsWrongEncoding() {
        val pkg = NeutralFixture.writePackage(tmp.newFolder("enc"))
        val f = File(pkg, "hadiths.csv")
        f.writeBytes(f.readBytes() + byteArrayOf(0xC3.toByte(), 0x28)) // invalid UTF-8
        rehash(pkg, "hadiths", f)
        val out = File(tmp.root, "enc-out/content.db")
        val (res, _) = build(pkg, out)
        assertEquals("FAILED", res.report.status)
        assertFalse(out.exists())
        assertTrue(res.report.errors.toString(), res.report.errors.any { "not valid UTF-8" in it })
    }

    @Test fun rejectsChecksumMismatch() {
        val pkg = NeutralFixture.writePackage(tmp.newFolder("sum"))
        File(pkg, "hadiths.csv").appendText("\n") // file changed after the manifest was written
        val (res, out) = build(pkg, File(tmp.root, "sum-out/content.db"))
        assertFalse(out.exists())
        assertTrue(res.report.errors.toString(), res.report.errors.any { "SHA-256 mismatch" in it })
    }

    @Test fun rejectsMissingLicenseMetadata() {
        val pkg = NeutralFixture.writePackage(tmp.newFolder("lic"))
        val m = File(pkg, "manifest.json")
        m.writeText(m.readText().replace(Regex("\"license\": \"[^\"]*\""), "\"license\": \"\""))
        val (res, out) = build(pkg, File(tmp.root, "lic-out/content.db"))
        assertFalse(out.exists())
        assertTrue(res.report.errors.toString(), res.report.errors.any { "'license'" in it })
    }

    @Test fun refusesFixtureDatasetWithoutFlag() {
        val (res, out) = build(NeutralFixture.writePackage(tmp.newFolder("fx")), allowFixture = false)
        assertFalse(out.exists())
        assertTrue(res.report.errors.any { "test fixture" in it })
    }

    @Test fun failedRunKeepsPreviousOutputUntouched() {
        val out = File(tmp.root, "keep/content.db")
        val (ok, _) = build(NeutralFixture.writePackage(tmp.newFolder("k1")), out)
        assertNotNull(ok.outputSha256)
        val before = sha256File(out)
        build(NeutralFixture.writePackage(tmp.newFolder("k2")) { it["hadiths"] = it["hadiths"]!!.replace("fx-a,2,2,1", "fx-a,1,2,1") }, out)
        assertEquals(before, sha256File(out))
    }

    @Test fun reportsAreWritten() {
        val out = File(tmp.root, "rep/content.db")
        val (res, _) = build(NeutralFixture.writePackage(tmp.newFolder("r")), out)
        res.report.writeTo(out)
        assertTrue(File(out.path + ".import-report.json").readText().contains("\"status\":\"PASSED\""))
        assertTrue(File(out.path + ".import-report.md").readText().contains("Output database SHA-256"))
    }

    @Test fun csvParserHandlesQuotesAndCommas() {
        val rows = Csv.parse("a,b\n\"x, \"\"y\"\"\",\n", "t.csv")
        assertEquals(listOf(mapOf("a" to "x, \"y\"", "b" to null)), rows)
    }

    private fun rehash(pkg: File, name: String, f: File) {
        val m = File(pkg, "manifest.json")
        val sha = sha256File(f)
        m.writeText(m.readText().replace(Regex("(\"$name\": \\{\"path\": \"[^\"]+\", \"sha256\": \")[0-9a-f]{64}"), "$1$sha"))
    }

    private fun sha256File(f: File) = MessageDigest.getInstance("SHA-256").digest(f.readBytes()).joinToString("") { "%02x".format(it) }
}
