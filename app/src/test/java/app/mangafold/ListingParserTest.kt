package app.mangafold

import app.mangafold.domain.ListingParseException
import app.mangafold.domain.ListingParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ListingParserTest {
    private val sample = """
        {
          "title": "Fire Punch",
          "grabber": "Inmanga",
          "chapters": [
            { "id": "87A4882C", "number": 1, "title": "Capítulo 1" },
            { "number": 2.5, "title": "Extra", "language": "en", "group": "A, B", "groups": ["A","B"], "volume": 1, "locked": true },
            { "number": 0, "title": "Vol 3", "unnumbered": true, "someFutureField": 1 }
          ],
          "languages": { "values": ["en","es"], "all": true, "current": "en" },
          "scanlators": null,
          "volumes": "1-7/8-16"
        }
    """.trimIndent()

    @Test fun parsesSeriesChaptersAndFilters() {
        val l = ListingParser.parse(sample)
        assertEquals("Fire Punch", l.title)
        assertEquals("Inmanga", l.grabber)
        assertEquals(3, l.chapters.size)
        assertEquals("87A4882C", l.chapters[0].id)
        assertEquals("1", l.chapters[0].numberLabel)
        assertEquals("2.5", l.chapters[1].numberLabel)
        assertTrue(l.chapters[1].locked)
        assertEquals(listOf("A", "B"), l.chapters[1].groups)
        assertEquals(1, l.chapters[1].volume)
        assertTrue(l.chapters[2].unnumbered)
        assertEquals(listOf("en", "es"), l.languageOptions)
        assertEquals("en", l.languages?.current)
        assertNull(l.scanlators)
        assertTrue(l.scanlatorOptions.isEmpty())
        assertEquals("1-7/8-16", l.volumes)
    }

    @Test fun toleratesAnsiAndLeadingNoise() {
        val l = ListingParser.parse("\u001B[32mfetching…\u001B[0m\n$sample\n")
        assertEquals("Fire Punch", l.title)
    }

    @Test fun keysAreUniqueEvenWithoutIds() {
        val l = ListingParser.parse(sample)
        assertEquals(3, l.chapters.map { it.key }.toSet().size)
    }

    @Test fun rejectsGarbage() {
        assertFalse(runCatching { ListingParser.parse("no json here") }.isSuccess)
        val r = runCatching { ListingParser.parse("{ broken") }
        assertTrue(r.exceptionOrNull() is ListingParseException)
    }
}
