package app.mangafold.engine

/**
 * Hook for a future Android WebView cookie-passing bridge.
 *
 * Sites behind a Cloudflare-style challenge need a real browser, which the embedded engine cannot start on
 * Android. A WebView screen could solve the challenge, then implement this interface so [GoEngineRunner] hands
 * the resulting cookies / user agent to the engine through the `MANGAFOLD_COOKIES` environment variable
 * (a `Cookie:` header value). The pinned upstream does not read it yet, so today the default [None] is used and
 * the UI explains the limitation instead (see `BrowserRequirementDetector`).
 */
interface CookieBridge {
    /** A `Cookie:` header value valid for [url]'s host, or null when none is available. */
    suspend fun cookieHeaderFor(url: String): String?

    object None : CookieBridge {
        override suspend fun cookieHeaderFor(url: String): String? = null
    }
}
