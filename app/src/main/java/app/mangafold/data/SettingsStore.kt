package app.mangafold.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.mangafold.domain.ConvertImages
import app.mangafold.domain.DownloadOptions
import app.mangafold.domain.OutputFormat
import app.mangafold.domain.ReadingDirection
import app.mangafold.domain.VolumeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class ReaderMode { AUTO, DOUBLE, SINGLE, WEBTOON }

data class AppSettings(
    val options: DownloadOptions = DownloadOptions(),
    /** SAF tree Uri chosen with ACTION_OPEN_DOCUMENT_TREE; null → Downloads/MangaDownloader via MediaStore. */
    val exportTreeUri: String? = null,
    val keepInAppCopy: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val oledDark: Boolean = true,
    val dynamicColor: Boolean = true,
    /** "system", "ar" or "en". */
    val language: String = "system",
    val readerMode: ReaderMode = ReaderMode.AUTO,
    val readerRtl: Boolean = true,
    val coverAlone: Boolean = true,
)

class SettingsStore(private val context: Context) {
    private object K {
        val format = stringPreferencesKey("format")
        val volumes = stringPreferencesKey("volumes")
        val bundle = booleanPreferencesKey("bundle")
        val language = stringPreferencesKey("dl_language")
        val skipExisting = booleanPreferencesKey("skip_existing")
        val convert = stringPreferencesKey("convert")
        val skipPages = stringPreferencesKey("skip_pages")
        val direction = stringPreferencesKey("direction")
        val conc = intPreferencesKey("conc")
        val concPages = intPreferencesKey("conc_pages")
        val tree = stringPreferencesKey("tree")
        val keep = booleanPreferencesKey("keep")
        val theme = stringPreferencesKey("theme")
        val oled = booleanPreferencesKey("oled")
        val dynamic = booleanPreferencesKey("dynamic")
        val uiLang = stringPreferencesKey("ui_lang")
        val readerMode = stringPreferencesKey("reader_mode")
        val readerRtl = booleanPreferencesKey("reader_rtl")
        val cover = booleanPreferencesKey("cover_alone")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        val d = AppSettings()
        AppSettings(
            options = DownloadOptions(
                format = OutputFormat.fromCli(p[K.format]),
                volumes = when (val v = p[K.volumes].orEmpty()) {
                    "", "off" -> VolumeMode.Off
                    "auto" -> VolumeMode.Auto
                    "parts" -> VolumeMode.Parts
                    else -> VolumeMode.Custom(v)
                },
                bundle = p[K.bundle] ?: false,
                language = p[K.language]?.takeIf { it.isNotBlank() },
                skipExisting = p[K.skipExisting] ?: true,
                convertImages = ConvertImages.entries.firstOrNull { it.name == p[K.convert] } ?: ConvertImages.AVIF,
                skipPages = p[K.skipPages].orEmpty(),
                readingDirection = if (p[K.direction] == "LTR") ReadingDirection.LTR else ReadingDirection.RTL,
                concurrencyChapters = p[K.conc] ?: 3,
                concurrencyPages = p[K.concPages] ?: 10,
            ),
            exportTreeUri = p[K.tree],
            keepInAppCopy = p[K.keep] ?: d.keepInAppCopy,
            theme = ThemeMode.entries.firstOrNull { it.name == p[K.theme] } ?: d.theme,
            oledDark = p[K.oled] ?: d.oledDark,
            dynamicColor = p[K.dynamic] ?: d.dynamicColor,
            language = p[K.uiLang] ?: d.language,
            readerMode = ReaderMode.entries.firstOrNull { it.name == p[K.readerMode] } ?: d.readerMode,
            readerRtl = p[K.readerRtl] ?: d.readerRtl,
            coverAlone = p[K.cover] ?: d.coverAlone,
        )
    }

    suspend fun current(): AppSettings = settings.first()

    suspend fun update(block: (AppSettings) -> AppSettings) {
        val next = block(current())
        context.dataStore.edit { p ->
            val o = next.options
            p[K.format] = o.format.cliValue
            p[K.volumes] = o.volumes.toCli() ?: "off"
            p[K.bundle] = o.bundle
            p[K.language] = o.language.orEmpty()
            p[K.skipExisting] = o.skipExisting
            p[K.convert] = o.convertImages.name
            p[K.skipPages] = o.skipPages
            p[K.direction] = o.readingDirection.name
            p[K.conc] = o.concurrencyChapters
            p[K.concPages] = o.concurrencyPages
            if (next.exportTreeUri == null) p.remove(K.tree) else p[K.tree] = next.exportTreeUri
            p[K.keep] = next.keepInAppCopy
            p[K.theme] = next.theme.name
            p[K.oled] = next.oledDark
            p[K.dynamic] = next.dynamicColor
            p[K.uiLang] = next.language
            p[K.readerMode] = next.readerMode.name
            p[K.readerRtl] = next.readerRtl
            p[K.cover] = next.coverAlone
        }
        // mirrored synchronously so attachBaseContext can apply the locale before DataStore is readable
        context.getSharedPreferences("boot", Context.MODE_PRIVATE).edit().putString("lang", next.language).apply()
    }
}
