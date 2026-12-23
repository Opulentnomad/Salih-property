package qafila.core

import kotlinx.serialization.Serializable

enum class Lang { AR, EN }

/** Bilingual text. Arabic is the primary language; English is a full localization. */
@Serializable
data class L(val ar: String, val en: String) {
    operator fun get(lang: Lang): String = if (lang == Lang.AR) ar else en
    fun fill(vararg pairs: Pair<String, L>): L {
        var a = ar
        var e = en
        for ((k, v) in pairs) {
            a = a.replace("{$k}", v.ar)
            e = e.replace("{$k}", v.en)
        }
        return L(a, e)
    }
    fun fillRaw(vararg pairs: Pair<String, String>): L {
        var a = ar
        var e = en
        for ((k, v) in pairs) {
            a = a.replace("{$k}", v)
            e = e.replace("{$k}", v)
        }
        return L(a, e)
    }

    companion object {
        val EMPTY = L("", "")
        fun same(s: String) = L(s, s)
    }
}

/** Arabic-Indic digit rendering helper (used by UI when Arabic digits are enabled). */
fun toArabicDigits(s: String): String {
    val sb = StringBuilder(s.length)
    for (c in s) sb.append(if (c in '0'..'9') ('\u0660' + (c - '0')) else c)
    return sb.toString()
}
