package com.sanad.hadith

import com.sanad.hadith.core.arabic.ArabicNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Spec §8.E: the app never shows an automatic verdict. No UI string may contain a verdict word;
 * such words can only appear inside grading text that comes, attributed, from the dataset.
 * Strings are compared after Arabic normalization, so diacritics or hamza forms cannot hide a word.
 */
class VerdictWordsTest {
    private val forbidden = listOf(
        "موضوع", "ضعيف", "صحيح قطعا", "صحيح قطعاً", "مكذوب", "حديث صحيح", "حديث ضعيف", "حديث موضوع",
        "fabricated", "definitely authentic", "definitely weak",
    ).map { ArabicNormalizer.normalize(it) }

    private val values = File("src/main/res").listFiles()!!.filter { it.name.startsWith("values") }
        .flatMap { d -> d.listFiles()!!.filter { it.extension == "xml" } }

    private fun strings(f: File) = Regex("<string name=\"([^\"]+)\"[^>]*>(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
        .findAll(f.readText()).map { it.groupValues[1] to it.groupValues[2] }.toList()

    @Test fun noUiStringContainsAVerdictWord() {
        val offenders = values.flatMap(::strings).filter { (_, v) ->
            val n = ArabicNormalizer.normalize(v)
            forbidden.any { it in n }
        }
        assertEquals("verdict words in UI strings: $offenders", emptyList<Pair<String, String>>(), offenders)
    }

    @Test fun noPercentagesInVerificationStrings() {
        val v = values.flatMap(::strings).filter { it.first.startsWith("verify_") }
        assertTrue(v.isNotEmpty())
        assertTrue("percent in: ${v.filter { '%' in it.second.replace(Regex("%\\d\\$[sd]"), "") || "٪" in it.second }}",
            v.none { '%' in it.second.replace(Regex("%\\d\\$[sd]"), "") || "٪" in it.second })
    }

    @Test fun specWordingIsDocumentedVerbatim() {
        val doc = File("../docs/VERIFICATION_RULES.md").readText()
        listOf(
            com.sanad.hadith.domain.verification.VerificationWording.STRONG,
            com.sanad.hadith.domain.verification.VerificationWording.PARTIAL,
            com.sanad.hadith.domain.verification.VerificationWording.SEMANTIC,
            com.sanad.hadith.domain.verification.VerificationWording.NO_RESULT,
            com.sanad.hadith.domain.verification.VerificationWording.NO_RESULT_LIMITATION,
        ).forEach { assertTrue("missing in VERIFICATION_RULES.md: $it", doc.contains(it)) }
    }
}
