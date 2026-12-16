package com.sanad.hadith

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards against shipping test fixtures or unregistered data: the app's assets must not
 * contain any database file or fixture marker while no dataset has been approved.
 */
class ShippedAssetsTest {
    @Test fun noDatasetOrFixtureIsShipped() {
        val assets = File("src/main/assets")
        val files = assets.walkTopDown().filter { it.isFile }.toList()
        assertTrue("unexpected database in assets: $files", files.none { it.extension in setOf("db", "sqlite", "sqlite3") })
        assertTrue("fixture data in assets: $files", files.none { "fixture" in it.name || it.readBytes().toString(Charsets.ISO_8859_1).contains("fixture-neutral") })
        val main = File("src/main").walkTopDown().filter { it.isFile && it.extension in setOf("kt", "xml", "json", "csv") }
        assertTrue(main.none { it.readText().contains("fixture-neutral") || it.readText().contains("NeutralFixture") })
    }
}
