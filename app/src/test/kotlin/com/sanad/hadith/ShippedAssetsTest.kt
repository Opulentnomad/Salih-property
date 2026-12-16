package com.sanad.hadith

import com.sanad.hadith.dataset.BundledPackages
import com.sanad.hadith.dataset.TrustedDatasetKeys
import org.junit.Assert.assertEquals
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

    /** Every package file in assets is registered, every registered name exists, and none ships without a trusted key. */
    @Test fun shippedPackagesMatchTheRegister() {
        val packages = File("src/main/assets/datasets").listFiles { f -> f.extension == "sanad" }.orEmpty().map { it.name }.sorted()
        assertEquals(BundledPackages.assetNames.sorted(), packages)
        if (packages.isNotEmpty()) assertTrue("a shipped package needs a trusted key", TrustedDatasetKeys.keys.isNotEmpty())
    }
}
