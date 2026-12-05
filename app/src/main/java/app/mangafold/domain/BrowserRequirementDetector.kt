package app.mangafold.domain

/**
 * Detects engine output meaning "this site needs a desktop Chromium / a human to pass a
 * Cloudflare-style check", which cannot work on Android yet. The signatures come from
 * upstream's `browser` package errors (ErrNoBrowser, ErrNeedsPerson, ErrClosed).
 */
object BrowserRequirementDetector {
    private val signatures = listOf(
        "no chrome-like browser found",
        "needs a real browser",
        "needs a person to pass a check",
        "manga_downloader_browser",
        "error starting browser",
        "the browser was closed before the page finished loading",
        "cloudflare",
        "just a moment",
        "challenge may not have been solved",
    )

    fun isBrowserRequired(text: String): Boolean {
        val t = AnsiStripper.strip(text).lowercase()
        return signatures.any { it in t }
    }

    fun firstMatchingLine(lines: List<String>): String? = lines.firstOrNull { isBrowserRequired(it) }
}
