package com.sanad.hadith.core.database

import com.sanad.hadith.core.database.content.ContentDatabase
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** The schema values the installer checks must match the schema Room actually exported. */
class ContentSchemaConstantsTest {
    @Test fun constantsMatchExportedSchema() {
        val json = File("schemas/com.sanad.hadith.core.database.content.ContentDatabase/1.json").readText()
        assertEquals(ContentDatabase.SCHEMA_VERSION, Regex("\"version\"\\s*:\\s*(\\d+)").find(json)!!.groupValues[1].toInt())
        assertEquals(ContentDatabase.SCHEMA_IDENTITY_HASH, Regex("\"identityHash\"\\s*:\\s*\"([0-9a-f]+)\"").find(json)!!.groupValues[1])
    }
}
