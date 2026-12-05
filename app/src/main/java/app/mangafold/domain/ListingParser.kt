package app.mangafold.domain

import kotlinx.serialization.json.Json

class ListingParseException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Parses the stdout of `manga-downloader list --json <url>`. */
object ListingParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    fun parse(stdout: String): SeriesListing {
        val text = AnsiStripper.strip(stdout)
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start < 0 || end <= start) throw ListingParseException("The engine returned no JSON listing")
        return try {
            json.decodeFromString(SeriesListing.serializer(), text.substring(start, end + 1))
        } catch (e: Exception) {
            throw ListingParseException("Could not read the engine's listing: ${e.message}", e)
        }
    }
}
