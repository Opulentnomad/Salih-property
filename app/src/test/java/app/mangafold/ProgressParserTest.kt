package app.mangafold

import app.mangafold.domain.AnsiStripper
import app.mangafold.domain.EngineEvent
import app.mangafold.domain.ProgressParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressParserTest {
    @Test fun stripsAnsi() {
        assertEquals("saved file x.cbz", AnsiStripper.strip("\u001B[32msaved file\u001B[0m x.cbz\r"))
        assertEquals("a", AnsiStripper.strip("\u001B[2K\u001B[1Aa"))
    }

    @Test fun parsesChapterLifecycle() {
        assertEquals(EngineEvent.Fetching("Chapter 3"), ProgressParser.parse("fetching pages of Chapter 3..."))
        assertEquals(EngineEvent.Downloading("Chapter 3 [en]"), ProgressParser.parse("downloading Chapter 3 [en]..."))
        assertEquals(EngineEvent.Archiving("Vol. 01"), ProgressParser.parse("archiving Vol. 01..."))
    }

    @Test fun parsesSavedFileWithColours() {
        val e = ProgressParser.parse("- \u001B[32msaved file\u001B[0m \u001B[90m/cache/staging/j1/Series/Series - 001.cbz\u001B[0m")
        assertEquals(EngineEvent.FileSaved("/cache/staging/j1/Series/Series - 001.cbz"), e)
    }

    @Test fun parsesSkipAndErrors() {
        assertEquals(
            EngineEvent.Skipped("Chapter 1", "Series - 001.cbz already exists"),
            ProgressParser.parse("- skipping Chapter 1: Series - 001.cbz already exists"),
        )
        assertTrue(ProgressParser.parse("- error downloading Chapter 2: timeout") is EngineEvent.Failed)
        assertTrue(ProgressParser.parse("Error: boom") is EngineEvent.Failed)
    }

    @Test fun parsesLibraryLines() {
        assertEquals(EngineEvent.LibraryPlan(3, 120), ProgressParser.parse("3 of 120 chapters to download"))
        assertEquals(EngineEvent.LibraryDone(2, 1), ProgressParser.parse("2/1 chapters done"))
        assertEquals(EngineEvent.LibrarySummary(3, 1), ProgressParser.parse("Library: 3 series, 1 failed"))
        assertEquals(EngineEvent.LibrarySummary(2, 0), ProgressParser.parse("Library: 2 series"))
    }

    @Test fun blankIsIgnoredAndUnknownIsInfo() {
        assertNull(ProgressParser.parse("  \u001B[0m "))
        assertEquals(EngineEvent.Info("hello"), ProgressParser.parse("hello"))
    }
}
