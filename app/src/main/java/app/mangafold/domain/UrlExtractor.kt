package app.mangafold.domain

/** Pulls the first http(s) URL out of shared / pasted text ("Check this out: https://… "). */
object UrlExtractor {
    private val url = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)

    fun firstUrl(text: String?): String? =
        text?.let { url.find(it)?.value?.trimEnd('.', ',', ')', ']', ';') }
}
