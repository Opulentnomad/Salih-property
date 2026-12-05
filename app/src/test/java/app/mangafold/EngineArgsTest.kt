package app.mangafold

import app.mangafold.domain.ConvertImages
import app.mangafold.domain.DownloadOptions
import app.mangafold.domain.OutputFormat
import app.mangafold.domain.ReadingDirection
import app.mangafold.domain.VolumeMode
import app.mangafold.engine.GoEngineRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EngineArgsTest {
    @Test fun buildsAllFlags() {
        val o = DownloadOptions(
            format = OutputFormat.EPUB, volumes = VolumeMode.Custom("1-7/8-16"), bundle = true,
            language = "en", scanlator = "Group A", skipExisting = true, convertImages = ConvertImages.WEBP,
            skipPages = "-1", readingDirection = ReadingDirection.LTR, concurrencyChapters = 9, concurrencyPages = 0,
        )
        val a = GoEngineRunner.buildDownloadArgs("https://x.test/m", "1,3,5-10", o, File("/c/staging/j1"))
        assertTrue("--format=epub" in a)
        assertTrue("--output-dir=/c/staging/j1" in a)
        assertTrue("--series-folder" in a)
        assertTrue("--bundle" in a)
        assertTrue("--skip-existing" in a)
        assertTrue("--volumes=1-7/8-16" in a)
        assertTrue("--language=en" in a)
        assertTrue("--scanlator=Group A" in a)
        assertTrue("--convert-images=webp" in a)
        assertTrue("--skip-pages=-1" in a)           // value glued to the flag: "-1" is not a flag
        assertTrue("--reading-direction=ltr" in a)
        assertTrue("--concurrency=5" in a)           // clamped to upstream's hard limits
        assertTrue("--concurrency-pages=1" in a)
        assertEquals(listOf("https://x.test/m", "1,3,5-10"), a.takeLast(2))
    }

    @Test fun omitsOptionalFlags() {
        val a = GoEngineRunner.buildDownloadArgs("u", "", DownloadOptions(skipExisting = false), File("/s"))
        assertFalse(a.any { it.startsWith("--volumes") || it.startsWith("--language") || it.startsWith("--skip-pages") || it == "--bundle" || it == "--skip-existing" })
        assertEquals("all", a.last())
    }
}
