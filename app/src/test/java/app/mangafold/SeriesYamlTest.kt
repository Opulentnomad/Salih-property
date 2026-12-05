package app.mangafold

import app.mangafold.domain.DownloadOptions
import app.mangafold.domain.OutputFormat
import app.mangafold.domain.ReadingDirection
import app.mangafold.domain.SeriesEntry
import app.mangafold.domain.SeriesFile
import app.mangafold.domain.SeriesYaml
import app.mangafold.domain.VolumeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeriesYamlTest {
    @Test fun roundTrip() {
        val file = SeriesFile(
            DownloadOptions(format = OutputFormat.EPUB, language = "en", volumes = VolumeMode.Auto, readingDirection = ReadingDirection.LTR),
            listOf(
                SeriesEntry("https://mangadex.org/title/1"),
                SeriesEntry("https://x.test/a?b=\"c\"", language = "es", format = OutputFormat.PDF, chapters = "1000-"),
            ),
        )
        val text = SeriesYaml.write(file, "/data/staging")
        assertTrue(text.contains("output-dir: \"/data/staging\""))
        val back = SeriesYaml.parse(text)
        assertEquals(OutputFormat.EPUB, back.defaults.format)
        assertEquals("en", back.defaults.language)
        assertEquals(VolumeMode.Auto, back.defaults.volumes)
        assertEquals(ReadingDirection.LTR, back.defaults.readingDirection)
        assertEquals(file.series, back.series)
    }

    @Test fun emptyLibrary() {
        val text = SeriesYaml.write(SeriesFile(DownloadOptions(), emptyList()), "/o")
        assertTrue(text.contains("series: []"))
        assertTrue(SeriesYaml.parse(text).series.isEmpty())
    }

    @Test fun parsesHandWrittenBareUrls() {
        val y = """
            defaults:
              format: cbz
            series:
              - https://mangadex.org/title/a1c7c817/one-piece
              - url: https://inmanga.com/ver/manga/x
                language: es
        """.trimIndent()
        val f = SeriesYaml.parse(y)
        assertEquals(2, f.series.size)
        assertEquals("https://mangadex.org/title/a1c7c817/one-piece", f.series[0].url)
        assertEquals("es", f.series[1].language)
    }
}
