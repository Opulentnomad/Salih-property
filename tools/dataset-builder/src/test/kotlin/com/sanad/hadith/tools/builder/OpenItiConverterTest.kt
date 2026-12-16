package com.sanad.hadith.tools.builder

import com.sanad.hadith.tools.builder.openiti.ArabicOrdinals
import com.sanad.hadith.tools.builder.openiti.OpenItiConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * NEUTRAL TEST FIXTURE — the OpenITI-format text below is invented, non-religious sentences about a library.
 * The record headings use the word «النص» (text), not a religious term.
 */
class OpenItiConverterTest {
    @get:Rule val tmp = TemporaryFolder()

    private val fixture = listOf(
        "######OpenITI#",
        "",
        "#META# 000.SortField\t:: fixture",
        "#META#Header#End#",
        "",
        "### | مقدمة الاختبار",
        "# هذه مقدمةٌ محايدةٌ لا تُستورد.",
        "### || فقرة فرعية في المقدمة",
        "# نصٌّ آخر في المقدمة. PageV01P001",
        "### | النص الأول",
        "# وَضَعَ الطالبُ الكِتَابَ على",
        "~~رفِّ المكتبة ms01 في الصباح.",
        "# PageV01P002",
        "# وأعادَه بعد أسبوع.",
        "# PageV01P003",
        "### | النص الثانى",
        "# تفتحُ المكتبةُ أبوابَها  للقرّاء. PageV01P004",
        "### | النص الثالث",
        "# PageV00P000",
        "# رتّبَ الأمينُ الكتبَ حسبَ الموضوع.",
        "# PageV01P005 ms02",
    ).joinToString("\n") + "\n"

    private fun config(sha: String, expected: Int? = 3, prefix: String = "النص") = OpenItiConverter.Config(
        datasetId = "fixture-openiti", datasetVersion = "1", versionUri = "0000Fixture.Library.Test0001-ara1",
        sourceName = "fixture", sourceReference = "fixture only", sourceVersion = "fixture", retrievedAt = "2026-12-16",
        license = "fixture only", licenseEvidence = "none", inputSha256 = sha, recordHeadingPrefix = prefix,
        recordHeadingLevel = 1, expectedRecordCount = expected,
        collection = mapOf("id" to "fx-openiti", "name_ar" to "مجموعة اختبار", "author" to "بيانات اختبار",
            "numbering_scheme" to "headings", "licensing_reference" to "fixture only", "name_en" to null,
            "description" to null, "edition" to null, "publisher" to null),
    )

    private fun bytes(s: String = fixture) = s.toByteArray(Charsets.UTF_8)
    private fun sha(s: String = fixture) = SourceFiles.sha256(bytes(s))

    private fun refused(s: String, cfg: OpenItiConverter.Config = config(sha(s)), contains: String) {
        try { OpenItiConverter.parse(bytes(s), cfg); fail("expected refusal: $contains") }
        catch (e: BuildFailure) { assertTrue("${e.message}", e.message!!.contains(contains)) }
    }

    @Test fun ordinalsOneToNinetyNineIncludingSpellingVariants() {
        assertEquals(1, ArabicOrdinals.parse("الأول"))
        assertEquals(1, ArabicOrdinals.parse("الاول"))
        assertEquals(2, ArabicOrdinals.parse("الثانى"))
        assertEquals(10, ArabicOrdinals.parse("العاشر"))
        assertEquals(11, ArabicOrdinals.parse("الحادي عشر"))
        assertEquals(12, ArabicOrdinals.parse("الثانى عشر"))
        assertEquals(19, ArabicOrdinals.parse("التاسع عشرة"))
        assertEquals(20, ArabicOrdinals.parse("العشرون"))
        assertEquals(21, ArabicOrdinals.parse("الحادي والعشرون"))
        assertEquals(22, ArabicOrdinals.parse("الثانى والعشرون"))
        assertEquals(40, ArabicOrdinals.parse("الأربعون"))
        assertEquals(42, ArabicOrdinals.parse("الثاني والأربعون"))
        assertEquals(99, ArabicOrdinals.parse("التاسع والتسعون"))
        assertEquals(5, ArabicOrdinals.parse("الخَامِس"))
        // Not ordinals, or malformed: never guessed.
        for (bad in listOf("", "الكتاب", "الأول الثاني", "الأول عشر", "الحادي", "والعشرون", "الواحد", "١", "1", "العاشر عشر")) {
            assertNull(bad, ArabicOrdinals.parse(bad))
        }
    }

    @Test fun convertsRecordsAndRemovesOnlyLayout() {
        val r = OpenItiConverter.parse(bytes(), config(sha()))
        assertEquals(listOf(1, 2, 3), r.records.map { it.number })
        assertEquals(listOf("النص الأول", "النص الثانى", "النص الثالث"), r.records.map { it.heading })
        // Wrapped line joined with one space, milestone and page markers removed, paragraphs joined by a line break.
        assertEquals("وَضَعَ الطالبُ الكِتَابَ على رفِّ المكتبة في الصباح.\nوأعادَه بعد أسبوع.", r.records[0].text)
        // Spacing inside a line is kept exactly (two spaces).
        assertEquals("تفتحُ المكتبةُ أبوابَها  للقرّاء.", r.records[1].text)
        assertEquals("رتّبَ الأمينُ الكتبَ حسبَ الموضوع.", r.records[2].text)
        assertEquals(6, r.removedPageMarkers)
        assertEquals(2, r.removedMilestones)
        // Sections that are not records are reported, not imported.
        assertEquals("مقدمة الاختبار", r.skippedSections.single().first)
        r.records.forEach { assertFalse(it.text.contains("مقدمة")) }
    }

    @Test fun pagesFollowTheEndOfPageConvention() {
        val r = OpenItiConverter.parse(bytes(), config(sha()))
        assertEquals("1", r.records[0].volume)
        assertEquals("2–3", r.records[0].page) // starts on the page closed by P002, ends on the page closed by P003
        assertEquals("4", r.records[1].page)
        assertNull(r.records[2].page) // an unnumbered page break comes first: page not given
        assertEquals(1, r.warnings.size)
    }

    @Test fun refusesAnythingUncertain() {
        refused(fixture, config("0".repeat(64)), "does not match the pinned")
        refused(fixture.replace("النص الثانى", "النص الرابع"), contains = "expected 2")
        refused(fixture.replace("النص الثالث", "النص الأخير"), contains = "cannot read the ordinal")
        refused(fixture.replace("# وأعادَه", "### || عنوان فرعي\n# وأعادَه"), contains = "sub-heading inside record")
        refused(fixture.replace("# وأعادَه", "سطر بلا علامة"), contains = "unsupported line type")
        refused(fixture.replace("~~رفِّ", "~~رفِّ %~%"), contains = "unsupported markup")
        refused(fixture.replace("#META#Header#End#", "#META#"), contains = "Header#End")
        refused(fixture.replace("######OpenITI#", "plain"), contains = "not an OpenITI")
        refused(fixture, config(sha(), expected = 4), contains = "config expects 4")
        refused(fixture, config(sha(), prefix = "الباب"), contains = "no record headings")
        refused(fixture.replace("# تفتحُ المكتبةُ أبوابَها  للقرّاء. PageV01P004", "# PageV01P004"), contains = "has no text")
    }

    @Test fun convertedPackageBuildsAndKeepsTextExactly() {
        val text = tmp.newFile("source.mARkdown").apply { writeBytes(bytes()) }
        val out = File(tmp.root, "package")
        val result = OpenItiConverter.convert(text, config(sha()), out)
        assertTrue(File(out, "conversion-report.md").readText().contains("Records: 3"))
        val db = File(tmp.root, "content.db")
        val built = DatasetBuilder().build(out, db, allowFixture = true)
        assertEquals(built.report.errors.toString(), "PASSED", built.report.status)
        org.sqlite.JDBC().connect("jdbc:sqlite:${db.path}", java.util.Properties()).use { c ->
            c.createStatement().executeQuery("SELECT hadith_number, canonical_text, canonical_reference FROM hadith ORDER BY sort_index").use { rs ->
                for (rec in result.records) {
                    assertTrue(rs.next())
                    assertEquals("${rec.number}", rs.getString(1))
                    assertEquals(rec.text, rs.getString(2))
                    assertEquals("مجموعة اختبار، ${rec.heading}", rs.getString(3))
                }
                assertFalse(rs.next())
            }
            c.createStatement().executeQuery("SELECT page, source_identifier FROM source_reference ORDER BY id").use { rs ->
                assertTrue(rs.next()); assertEquals("2–3", rs.getString(1)); assertTrue(rs.getString(2).contains("line 10"))
            }
        }
        // The output folder is never overwritten.
        try { OpenItiConverter.convert(text, config(sha()), out); fail() } catch (e: BuildFailure) { assertTrue(e.message!!.contains("already exists")) }
    }

    @Test fun readsConfigAndRejectsIncompleteOnes() {
        val f = tmp.newFile("c.json")
        f.writeText("""{"format":"sanad-openiti/1","dataset_id":"x-y","dataset_version":"1","version_uri":"u","source_name":"s","source_reference":"r","source_version":"v","retrieved_at":"2026-12-16","license":"l","license_evidence":"e","input_sha256":"${"a".repeat(64)}","record_heading_prefix":"النص","record_heading_level":"1","expected_record_count":"3","collection":{"id":"c","name_ar":"ن","author":"م","numbering_scheme":"h","licensing_reference":"l"}}""")
        val c = OpenItiConverter.readConfig(f)
        assertEquals(3, c.expectedRecordCount); assertEquals("النص", c.recordHeadingPrefix)
        f.writeText(f.readText().replace("\"license\":\"l\",", ""))
        try { OpenItiConverter.readConfig(f); fail() } catch (e: BuildFailure) { assertTrue(e.message!!.contains("'license'")) }
    }

    /** The committed conversion settings stay readable and pin an exact input file and record count. */
    @Test fun committedSourceConfigsAreValid() {
        val configs = File("sources").listFiles { f -> f.extension == "json" }.orEmpty()
        assertTrue("no configs found", configs.isNotEmpty())
        for (f in configs) {
            val c = OpenItiConverter.readConfig(f)
            assertTrue(f.name, c.expectedRecordCount != null)
            assertFalse(f.name, c.datasetId.startsWith(DatasetBuilder.FIXTURE_PREFIX))
            assertEquals(f.name, "licenses/openiti-license-evidence.md", c.licenseEvidence)
            assertTrue(f.name, File("../../" + c.licenseEvidence).isFile)
            // Attribution required by Creative Commons: licence link and a note of the changes made.
            if (c.license.startsWith("CC ")) {
                assertTrue(f.name, c.license.contains("https://creativecommons.org/licenses/"))
                assertTrue(f.name, c.collection["description"].orEmpty().contains("Changes made by SANAD"))
            }
        }
    }
}
