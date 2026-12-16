package com.sanad.hadith

import android.os.Looper
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.test.core.app.ApplicationProvider
import com.sanad.hadith.core.database.content.ContentDatabase
import com.sanad.hadith.tools.builder.DatasetBuilder
import com.sanad.hadith.tools.builder.fixtures.NeutralFixture
import org.robolectric.Shadows.shadowOf
import java.nio.file.Files
import java.time.Duration

/**
 * Test helper: installs the NEUTRAL fixture database (built by the real dataset builder)
 * into the app container. The fixture is never part of the shipped app.
 */
object FixtureApp {
    fun install(): ContentDatabase {
        val app = ApplicationProvider.getApplicationContext<SanadApplication>()
        val name = "content-ui-fixture.db"
        val target = app.getDatabasePath(name).apply { parentFile?.mkdirs(); delete() }
        val pkg = NeutralFixture.writePackage(Files.createTempDirectory("ui-fixture").toFile())
        val result = DatasetBuilder().build(pkg, target, allowFixture = true)
        check(result.outputSha256 != null) { result.report.errors.toString() }
        val db = ContentDatabase.create(app, name)
        app.container = AppContainer(app) { db }
        return db
    }

    fun reset() {
        val app = ApplicationProvider.getApplicationContext<SanadApplication>()
        app.container = AppContainer(app)
    }
}

/** Waits for background work (Room, debounce timers) by advancing the main looper. */
fun ComposeContentTestRule.awaitNode(matcher: SemanticsMatcher, timeoutMs: Long = 10_000) {
    val end = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < end) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
        waitForIdle()
        if (onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) return
        Thread.sleep(20)
    }
    throw AssertionError("Timed out waiting for $matcher")
}
