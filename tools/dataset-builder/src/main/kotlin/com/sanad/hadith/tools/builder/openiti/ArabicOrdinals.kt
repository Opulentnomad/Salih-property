package com.sanad.hadith.tools.builder.openiti

/**
 * Reads an Arabic ordinal phrase as written in a source heading ("الأول", "الثانى عشر",
 * "الحادي والعشرون" …) and returns its value, 1–99. Returns null for anything it does not
 * recognise: the converter then stops instead of guessing a number.
 *
 * Matching ignores only spelling variants that do not change the word: tashkeel and tatweel,
 * hamza forms of alif, final ى/ي, final ة/ه, and repeated spaces. The source text itself is never changed.
 */
object ArabicOrdinals {
    private val units = mapOf(
        "الاول" to 1, "الثاني" to 2, "الثالث" to 3, "الرابع" to 4, "الخامس" to 5,
        "السادس" to 6, "السابع" to 7, "الثامن" to 8, "التاسع" to 9,
    )
    /** The ones word used inside 11 and 21, 31 … ("الحادي عشر", "الحادي والعشرون"). */
    private val compoundOne = setOf("الحادي", "الواحد")
    private val tens = mapOf(
        "العشرون" to 20, "الثلاثون" to 30, "الاربعون" to 40, "الخمسون" to 50,
        "الستون" to 60, "السبعون" to 70, "الثمانون" to 80, "التسعون" to 90,
    )

    fun parse(phrase: String): Int? {
        val words = fold(phrase).split(' ').filter { it.isNotEmpty() }
        return when (words.size) {
            1 -> units[words[0]] ?: tens[words[0]] ?: if (words[0] == "العاشر") 10 else null
            // "الحادي عشر" … "التاسع عشر", or "الحادي والعشرون" (second word starts with the conjunction و)
            2 -> when {
                words[1] == "عشر" || words[1] == "عشره" -> ones(words[0])?.let { 10 + it }
                words[1].startsWith("و") -> tens[words[1].removePrefix("و")]?.let { ten -> ones(words[0])?.let { ten + it } }
                else -> null
            }
            else -> null
        }
    }

    private fun ones(word: String): Int? = if (word in compoundOne) 1 else units[word]?.takeIf { it >= 2 }

    /** Folds spelling variants for matching only. */
    fun fold(s: String): String = buildString {
        for (c in s) when (c) {
            in 'ً'..'ٟ', 'ٰ', 'ـ' -> {}
            'أ', 'إ', 'آ', 'ٱ' -> append('ا')
            'ى' -> append('ي')
            'ة' -> append('ه')
            else -> append(if (c.isWhitespace()) ' ' else c)
        }
    }.trim().replace(Regex(" +"), " ")
}
