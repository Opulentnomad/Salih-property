package com.sanad.hadith.tools.builder.fixtures

import java.io.File
import java.security.MessageDigest

/**
 * NEUTRAL TEST FIXTURE — not religious content, not Hadith, never shipped.
 *
 * Every text below is an invented, neutral sentence about books and libraries, written only
 * to exercise the importer, search and screens. The dataset id starts with "fixture-", which
 * the builder refuses without --allow-fixture and the app refuses to install.
 */
object NeutralFixture {
    const val DATASET_ID = "fixture-neutral"

    val texts = listOf(
        "هذا نصُّ اختبارٍ محايدٌ رقم ١: وَضَعَ الطالبُ الكِتَابَ الجَدِيدَ على رفِّ المكتبة.",
        "نصُّ اختبارٍ محايدٌ رقم ٢: تفتحُ المكتبةُ العامةُ أبوابَها في الصباح للقرّاء.",
        "نصُّ اختبارٍ محايدٌ رقم ٣: رتّبَ أمينُ المكتبةِ الكتبَ حسبَ الموضوعِ والمؤلِّف.",
        "نصُّ اختبارٍ محايدٌ رقم ٤: يقرأُ الأطفالُ القصصَ المصوَّرةَ في ركنٍ هادئ.",
        "نصُّ اختبارٍ محايدٌ رقم ٥: الكتابُ الجديدُ يتحدّثُ عن تاريخِ صناعةِ الورق.",
        "نصُّ اختبارٍ محايدٌ رقم ٦: استعارَ القارئُ ثلاثةَ كتبٍ وأعادَها بعد أسبوع.",
    )

    /** Writes a valid source package into [dir] and returns it. [mutate] may change the files before hashing. */
    fun writePackage(dir: File, format: String = "csv", version: String = "1.0.0", mutate: (MutableMap<String, String>) -> Unit = {}): File {
        dir.mkdirs()
        val files = linkedMapOf(
            "collections" to csv(
                listOf("id", "name_ar", "name_en", "author", "numbering_scheme", "licensing_reference", "sort_index"),
                listOf("fx-a", "مجموعة اختبار (أ) — بيانات محايدة", "Fixture A", "بيانات اختبار", "sequential", "fixture only", "1"),
                listOf("fx-b", "مجموعة اختبار (ب) — بيانات محايدة", "Fixture B", "بيانات اختبار", "sequential", "fixture only", "2"),
            ),
            "chapters" to csv(
                listOf("id", "collection_id", "parent_id", "source_number", "name_ar", "order_index"),
                listOf("1", "fx-a", "", "1", "قسم اختبار: المكتبات", "1"),
                listOf("2", "fx-a", "1", "1.1", "باب اختبار: ترتيب الكتب", "1"),
                listOf("3", "fx-a", "", "2", "قسم اختبار: القراءة", "2"),
                listOf("4", "fx-b", "", "1", "قسم اختبار: الورق", "1"),
            ),
            "hadiths" to csv(
                listOf("collection_id", "hadith_number", "sort_index", "chapter_id", "text", "canonical_reference"),
                listOf("fx-a", "1", "1", "1", texts[0], "Fixture A, test record 1"),
                listOf("fx-a", "2", "2", "1", texts[1], "Fixture A, test record 2"),
                listOf("fx-a", "3", "3", "2", texts[2], "Fixture A, test record 3"),
                listOf("fx-a", "4", "4", "3", texts[3], "Fixture A, test record 4"),
                listOf("fx-b", "1", "1", "4", texts[4], "Fixture B, test record 1"),
                listOf("fx-b", "2", "2", "4", texts[5], "Fixture B, test record 2"),
            ),
            "references" to csv(
                listOf("hadith_key", "collection_id", "volume", "page", "hadith_number", "source_identifier"),
                listOf("fx-a:1", "fx-a", "1", "10", "1", "fixture:references.csv#1"),
            ),
        )
        val ext = format
        val contents = files.mapValues { (_, rows) -> if (ext == "json") toJson(rows) else toCsv(rows) }.toMutableMap()
        mutate(contents)
        val entries = contents.entries.joinToString(",\n") { (name, body) ->
            val f = File(dir, "$name.$ext")
            f.writeText(body)
            "    \"$name\": {\"path\": \"$name.$ext\", \"sha256\": \"${sha(f.readBytes())}\"}"
        }
        File(dir, "manifest.json").writeText(
            """
            {
              "format": "sanad-source/1",
              "dataset_id": "$DATASET_ID",
              "dataset_version": "$version",
              "source_name": "SANAD neutral test fixture (not religious content)",
              "source_reference": "tools/dataset-builder/src/testFixtures",
              "retrieved_at": "2026-12-16",
              "license": "Test fixture — not for distribution",
              "license_evidence": "Written for SANAD tests only",
              "expected_record_count": 6,
              "files": {
            $entries
              }
            }
            """.trimIndent(),
        )
        return dir
    }


    /**
     * A LARGE NEUTRAL package for performance measurements (Phase 6): [records] invented sentences
     * about books and libraries, combined from the fixed word lists below in a fixed pseudo-random
     * order (same output every run). Not religious content; dataset id "fixture-neutral-large".
     */
    fun writeLargePackage(dir: File, records: Int, collections: Int = 4, chaptersPerCollection: Int = 60): File {
        dir.mkdirs()
        val subjects = listOf("الطالبُ", "القارئُ", "أمينُ المكتبةِ", "الباحثُ", "المعلّمُ", "الكاتبُ", "الطفلُ", "الزائرُ", "المترجمُ", "الناشرُ", "المجلِّدُ", "الخطّاطُ")
        val verbs = listOf("قرأَ", "رتّبَ", "استعارَ", "نسخَ", "فهرسَ", "أعادَ", "اشترى", "وصفَ", "صحّحَ", "جلّدَ", "لخّصَ", "حفظَ")
        val objects = listOf(
            "الكتابَ الجديدَ", "المخطوطةَ القديمةَ", "الدفترَ الأزرقَ", "المجلةَ العلميةَ", "القاموسَ الكبيرَ", "الخريطةَ الملوّنةَ",
            "الرسالةَ الطويلةَ", "القصةَ القصيرةَ", "الفهرسَ العامَّ", "الموسوعةَ المصوّرةَ", "الديوانَ الصغيرَ", "التقريرَ السنويَّ",
        )
        val places = listOf(
            "في القاعةِ الشرقيةِ", "قربَ النافذةِ", "على الرفِّ العلويِّ", "في المكتبةِ العامةِ", "بعدَ الظهرِ", "في المساءِ",
            "صباحَ الأحدِ", "أمامَ الزوّارِ", "في غرفةِ المطالعةِ", "عندَ البابِ الكبيرِ", "خلالَ الأسبوعِ", "قبلَ إغلاقِ المكتبةِ",
        )
        val links = listOf("، ثمّ ", "، و", "، وبعد ذلك ")
        val rnd = java.util.Random(20261216L)
        fun clause() = "${verbs[rnd.nextInt(verbs.size)]} ${subjects[rnd.nextInt(subjects.size)]} ${objects[rnd.nextInt(objects.size)]} ${places[rnd.nextInt(places.size)]}"

        val collectionRows = mutableListOf(listOf("id", "name_ar", "name_en", "author", "numbering_scheme", "licensing_reference", "sort_index"))
        val chapterRows = mutableListOf(listOf("id", "collection_id", "parent_id", "source_number", "name_ar", "order_index"))
        val recordRows = mutableListOf(listOf("collection_id", "hadith_number", "sort_index", "chapter_id", "text", "canonical_reference"))
        val perCollection = (records + collections - 1) / collections
        var chapterId = 0
        var made = 0
        for (c in 1..collections) {
            val cid = "fxl-$c"
            collectionRows += listOf(cid, "مجموعة اختبار كبيرة $c — بيانات محايدة", "Large fixture $c", "بيانات اختبار", "sequential", "fixture only", "$c")
            val firstChapter = chapterId + 1
            for (ch in 1..chaptersPerCollection) {
                chapterId++
                chapterRows += listOf("$chapterId", cid, "", "$ch", "قسم اختبار $ch: موضوع محايد", "$ch")
            }
            val inThis = minOf(perCollection, records - made)
            for (n in 1..inThis) {
                val clauses = 3 + rnd.nextInt(6)
                val body = (1..clauses).joinToString("") { i -> (if (i == 1) "" else links[rnd.nextInt(links.size)]) + clause() }
                val chapter = firstChapter + ((n - 1) * chaptersPerCollection / inThis)
                recordRows += listOf(cid, "$n", "$n", "$chapter", "نصُّ اختبارٍ محايدٌ $c-$n: $body.", "Large fixture $c, test record $n")
            }
            made += inThis
        }
        val contents = linkedMapOf(
            "collections" to toCsv(collectionRows), "chapters" to toCsv(chapterRows),
            "hadiths" to toCsv(recordRows), "references" to toCsv(listOf(listOf("hadith_key", "collection_id", "volume", "page", "hadith_number", "source_identifier"))),
        )
        val entries = contents.entries.joinToString(",\n") { (name, body) ->
            val f = File(dir, "$name.csv")
            f.writeText(body)
            "    \"$name\": {\"path\": \"$name.csv\", \"sha256\": \"${sha(f.readBytes())}\"}"
        }
        File(dir, "manifest.json").writeText(
            """
            {
              "format": "sanad-source/1",
              "dataset_id": "fixture-neutral-large",
              "dataset_version": "1.0.0",
              "source_name": "SANAD large neutral test fixture (not religious content)",
              "source_reference": "tools/dataset-builder/src/testFixtures",
              "retrieved_at": "2026-12-16",
              "license": "Test fixture — not for distribution",
              "license_evidence": "Generated for SANAD performance tests only",
              "expected_record_count": $made,
              "files": {
            $entries
              }
            }
            """.trimIndent(),
        )
        return dir
    }

    private fun csv(vararg rows: List<String>) = rows.toList()

    private fun toCsv(rows: List<List<String>>) = rows.joinToString("\n", postfix = "\n") { r ->
        r.joinToString(",") { v -> if (v.any { it == ',' || it == '"' || it == '\n' }) "\"" + v.replace("\"", "\"\"") + "\"" else v }
    }

    private fun toJson(rows: List<List<String>>): String {
        val header = rows.first()
        return rows.drop(1).joinToString(",\n", "[\n", "\n]\n") { r ->
            header.zip(r).filter { it.second.isNotEmpty() }
                .joinToString(", ", "  {", "}") { (k, v) -> "\"$k\": \"" + v.replace("\\", "\\\\").replace("\"", "\\\"") + "\"" }
        }
    }

    private fun sha(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    /**
     * Builds the neutral fixture and signs it into a dataset package (tests only).
     * [mutateDb] runs on the built database BEFORE signing, to create packages whose signature
     * and checksum are valid but whose database content is wrong.
     */
    fun signedPackage(
        workDir: File,
        privateKeyFile: File,
        version: String = "1.0.0",
        mutateDb: (java.sql.Connection) -> Unit = {},
    ): File {
        workDir.mkdirs()
        val src = writePackage(File(workDir, "src-$version"), version = version)
        val db = File(workDir, "content-$version.db").apply { delete() }
        val built = com.sanad.hadith.tools.builder.DatasetBuilder().build(src, db, allowFixture = true)
        check(built.outputSha256 != null) { built.report.errors.toString() }
        java.sql.DriverManager.getConnection("jdbc:sqlite:${db.absolutePath}").use(mutateDb)
        val out = File(workDir, "fixture-$version-${System.nanoTime()}.sanad")
        com.sanad.hadith.tools.builder.Packaging.pack(db, privateKeyFile, out, allowFixture = true)
        return out
    }

    /** Creates a fresh test key pair in [dir]; returns (private key file, public key file). */
    fun testKeys(dir: File, name: String = "test"): Pair<File, File> {
        dir.mkdirs()
        val sk = File(dir, "$name-${System.nanoTime()}.private-key")
        val pk = File(dir, "$name-${System.nanoTime()}.public-key")
        com.sanad.hadith.tools.builder.Packaging.keygen(sk, pk)
        return sk to pk
    }
}
