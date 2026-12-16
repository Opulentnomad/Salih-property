package com.sanad.hadith

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Offline by design (owner decision 11): besides not requesting the INTERNET permission
 * (ManifestPermissionTest), no shipped module contains code that opens network connections.
 * tools/ (the owner's command-line builder) is not shipped and is not scanned.
 */
class NoNetworkCodeTest {
    private val forbidden = listOf(
        "java.net.URL", "HttpURLConnection", "HttpsURLConnection", "java.net.Socket", "javax.net.ssl",
        "okhttp", "io.ktor", "retrofit", "android.webkit", "WebView", "DownloadManager", "ConnectivityManager",
    )

    @Test fun shippedSourcesContainNoNetworkCode() {
        val shipped = listOf("app", "data", "domain", "core/database", "core/designsystem", "core/arabic", "core/datasetpackage")
        val hits = shipped.flatMap { module ->
            File("../$module/src/main").walkTopDown().filter { it.isFile && it.extension in setOf("kt", "java", "xml") }.flatMap { f ->
                val text = f.readText()
                forbidden.filter { it in text }.map { "${f.path}: $it" }
            }.toList()
        }
        assertTrue("network code found:\n" + hits.joinToString("\n"), hits.isEmpty())
    }
}
