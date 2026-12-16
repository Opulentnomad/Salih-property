package com.sanad.hadith.data.dataset

import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import com.sanad.hadith.core.datasetpackage.Hex
import com.sanad.hadith.core.datasetpackage.PackageManifest
import com.sanad.hadith.domain.dataset.DatasetCheckStep
import com.sanad.hadith.domain.dataset.DatasetCheckStep.INTEGRITY
import com.sanad.hadith.domain.dataset.DatasetCheckStep.METADATA
import com.sanad.hadith.domain.dataset.DatasetCheckStep.SCHEMA
import com.sanad.hadith.domain.dataset.DatasetRejected
import java.io.File
import java.security.MessageDigest

/** What this version of the app can read. */
data class SchemaExpectation(val version: Int, val identityHash: String, val normalizerVersion: Int)

/**
 * Checks 4–6 of a dataset (after the signature and the file checksum): metadata, schema, integrity.
 * The checks only read. The file is opened read-write only because SQLite's integrity check of the
 * full-text index (FTS4) refuses to run on a read-only handle; tests confirm the bytes stay identical.
 */
object ContentDatabaseChecks {
    private const val FIXTURE_PREFIX = "fixture-"

    private fun fail(step: DatasetCheckStep, why: String): Nothing = throw DatasetRejected(step, why)

    fun check(file: File, m: PackageManifest, expected: SchemaExpectation, allowFixtures: Boolean) {
        val db = try {
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.NO_LOCALIZED_COLLATORS)
        } catch (e: SQLiteException) {
            fail(METADATA, "content.db is not a readable SQLite database")
        }
        try {
            metadata(db, m, allowFixtures)
            schema(db, m, expected)
            integrity(db)
        } catch (e: SQLiteException) {
            // A missing table or column means the layout is not the expected one.
            fail(SCHEMA, "database layout error: ${e.message?.take(120)}")
        } finally {
            db.close()
        }
    }

    private fun metadata(db: SQLiteDatabase, m: PackageManifest, allowFixtures: Boolean) {
        val rows: List<List<String>> = try {
            db.rawQuery("SELECT dataset_id, dataset_version, validation_status, record_count FROM dataset_metadata", null).use { c ->
                buildList<List<String>> { while (c.moveToNext()) add(listOf(c.getString(0), c.getString(1), c.getString(2), c.getInt(3).toString())) }
            }
        } catch (e: SQLiteException) {
            fail(METADATA, "dataset_metadata is missing")
        }
        if (rows.size != 1) fail(METADATA, "expected exactly one dataset_metadata row, found ${rows.size}")
        val (id, version, status, count) = rows[0]
        if (id != m.datasetId || version != m.datasetVersion) fail(METADATA, "the database describes $id $version, the package ${m.datasetId} ${m.datasetVersion}")
        if (id.startsWith(FIXTURE_PREFIX) && !allowFixtures) fail(METADATA, "test fixture datasets are never installed")
        if (status != "PASSED") fail(METADATA, "the dataset did not pass validation ($status)")
        if (count.toInt() != m.recordCount) fail(METADATA, "record_count $count, package says ${m.recordCount}")
        val actual = long(db, "SELECT COUNT(*) FROM hadith")
        if (actual != m.recordCount.toLong()) fail(METADATA, "$actual records in the database, ${m.recordCount} declared")
        val otherVersion = long(db, "SELECT COUNT(*) FROM hadith WHERE dataset_version IS NOT ?", m.datasetVersion)
        if (otherVersion != 0L) fail(METADATA, "$otherVersion records carry another dataset version")
    }

    private fun schema(db: SQLiteDatabase, m: PackageManifest, e: SchemaExpectation) {
        if (db.version != e.version) fail(SCHEMA, "schema version ${db.version}, app expects ${e.version}")
        if (m.schemaVersion != e.version || m.schemaIdentityHash != e.identityHash) fail(SCHEMA, "the package was built for another schema")
        val hash = try {
            db.rawQuery("SELECT identity_hash FROM room_master_table WHERE id = 42", null).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        } catch (ex: SQLiteException) {
            null
        }
        if (hash != e.identityHash) fail(SCHEMA, "schema identity ${hash ?: "missing"}, app expects ${e.identityHash}")
        if (m.normalizerVersion != e.normalizerVersion) fail(SCHEMA, "search index built with normalizer v${m.normalizerVersion}, app uses v${e.normalizerVersion}")
    }

    private fun integrity(db: SQLiteDatabase) {
        val result = db.rawQuery("PRAGMA integrity_check", null).use { c -> buildList<String> { while (c.moveToNext()) add(c.getString(0)) } }
        if (result != listOf("ok")) fail(INTEGRITY, "SQLite integrity check failed: ${result.take(3)}")
        val fkProblems = db.rawQuery("PRAGMA foreign_key_check", null).use { it.count }
        if (fkProblems != 0) fail(INTEGRITY, "$fkProblems broken links between tables")
        // Every record text must still match the SHA-256 the builder stored with it.
        val md = MessageDigest.getInstance("SHA-256")
        db.rawQuery("SELECT key, canonical_text, canonical_text_sha256 FROM hadith", null).use { c ->
            while (c.moveToNext()) {
                val sha = Hex.encode(md.digest(c.getString(1).toByteArray(Charsets.UTF_8)))
                if (sha != c.getString(2)) fail(INTEGRITY, "the text of record ${c.getString(0).take(60)} does not match its stored SHA-256")
            }
        }
    }

    private fun long(db: SQLiteDatabase, sql: String, vararg args: String): Long =
        db.rawQuery(sql, args).use { c -> c.moveToFirst(); c.getLong(0) }
}
