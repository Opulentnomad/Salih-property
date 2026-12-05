package app.mangafold

import app.mangafold.domain.BrowserRequirementDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserRequirementDetectorTest {
    @Test fun detectsUpstreamNoBrowserError() {
        assertTrue(
            BrowserRequirementDetector.isBrowserRequired(
                "no Chrome-like browser found: this site needs a real browser to be scraped.\nInstall Google Chrome",
            ),
        )
    }

    @Test fun detectsChallengeErrors() {
        assertTrue(BrowserRequirementDetector.isBrowserRequired("needs a person to pass a check in the browser, and this run is unattended"))
        assertTrue(BrowserRequirementDetector.isBrowserRequired("\u001B[31mCloudflare\u001B[0m challenge"))
        assertTrue(BrowserRequirementDetector.isBrowserRequired("MANGA_DOWNLOADER_BROWSER=\"x\" is not a file"))
        assertTrue(BrowserRequirementDetector.isBrowserRequired("example.com loaded but didn't finish in time: the challenge may not have been solved in time"))
    }

    @Test fun ignoresOrdinaryFailures() {
        assertFalse(BrowserRequirementDetector.isBrowserRequired("- error downloading page 3 of Chapter 1: connection reset"))
        assertFalse(BrowserRequirementDetector.isBrowserRequired("downloading Chapter 1..."))
    }

    @Test fun findsFirstMatchingLine() {
        val lines = listOf("downloading x...", "needs a real browser", "other")
        assertEquals("needs a real browser", BrowserRequirementDetector.firstMatchingLine(lines))
    }
}
