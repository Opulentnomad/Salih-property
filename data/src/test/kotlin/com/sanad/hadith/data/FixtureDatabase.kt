package com.sanad.hadith.data

import android.content.Context
import com.sanad.hadith.core.database.content.ContentDatabase
import com.sanad.hadith.tools.builder.DatasetBuilder
import com.sanad.hadith.tools.builder.fixtures.NeutralFixture
import java.io.File
import java.nio.file.Files

/** Builds the NEUTRAL fixture package with the real builder and opens it with Room. Tests only. */
object FixtureDatabase {
    fun open(context: Context, name: String = "content-fixture.db"): ContentDatabase {
        val target = context.getDatabasePath(name)
        target.parentFile?.mkdirs()
        val pkg = NeutralFixture.writePackage(Files.createTempDirectory("fixture-pkg").toFile())
        val result = DatasetBuilder().build(pkg, target, allowFixture = true)
        check(result.outputSha256 != null) { "fixture build failed: ${result.report.errors}" }
        return ContentDatabase.create(context, name)
    }

    fun tempFile(prefix: String): File = Files.createTempFile(prefix, ".bin").toFile()
}
