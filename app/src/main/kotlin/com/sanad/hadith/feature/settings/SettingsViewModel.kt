package com.sanad.hadith.feature.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sanad.hadith.domain.model.FontScale
import com.sanad.hadith.domain.model.LineSpacing
import com.sanad.hadith.domain.model.ReadingSettings
import com.sanad.hadith.domain.model.ThemeMode
import com.sanad.hadith.domain.repository.BackupRepository
import com.sanad.hadith.domain.repository.PreferencesRepository
import com.sanad.hadith.domain.repository.UserDataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A message shown under the backup buttons after an action. */
sealed interface BackupMessage {
    data object Saved : BackupMessage
    data object SaveFailed : BackupMessage
    data class Restored(val summary: BackupRepository.RestoreSummary) : BackupMessage
    data class RestoreFailed(val reason: String?) : BackupMessage
    data object HistoryCleared : BackupMessage
    data object RecentsCleared : BackupMessage
}

class SettingsViewModel(
    private val preferences: PreferencesRepository,
    private val user: UserDataRepository,
    private val backup: BackupRepository,
) : ViewModel() {
    val themeMode: StateFlow<ThemeMode> =
        preferences.themeMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)
    val reading: StateFlow<ReadingSettings> =
        preferences.readingSettings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReadingSettings())
    val historyEnabled: StateFlow<Boolean> =
        preferences.searchHistoryEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    var message by mutableStateOf<BackupMessage?>(null); private set
    var busy by mutableStateOf(false); private set

    /** A file chosen for restore, waiting for the user's confirmation. */
    var pendingRestore by mutableStateOf<Uri?>(null)

    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { preferences.setThemeMode(mode) } }
    fun setFontScale(scale: FontScale) { viewModelScope.launch { preferences.setFontScale(scale) } }
    fun setLineSpacing(spacing: LineSpacing) { viewModelScope.launch { preferences.setLineSpacing(spacing) } }
    fun setHistoryEnabled(enabled: Boolean) { viewModelScope.launch { preferences.setSearchHistoryEnabled(enabled) } }
    fun clearHistory() { viewModelScope.launch { user.clearSearchHistory(); message = BackupMessage.HistoryCleared } }
    fun clearRecents() { viewModelScope.launch { user.clearRecents(); message = BackupMessage.RecentsCleared } }

    fun exportTo(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            busy = true
            message = try {
                val json = backup.export()
                withContext(Dispatchers.IO) {
                    resolver.openOutputStream(uri, "wt")?.use { it.write(json.toByteArray(Charsets.UTF_8)) } ?: error("no stream")
                }
                BackupMessage.Saved
            } catch (e: Exception) {
                BackupMessage.SaveFailed
            }
            busy = false
        }
    }

    fun restoreFrom(resolver: ContentResolver, uri: Uri, tooLarge: String, unreadable: String) {
        pendingRestore = null
        viewModelScope.launch {
            busy = true
            message = try {
                val text = withContext(Dispatchers.IO) {
                    resolver.openInputStream(uri)?.use { input ->
                        val bytes = readAtMost(input, MAX_BACKUP_BYTES) ?: throw BackupRepository.InvalidBackup(tooLarge)
                        String(bytes, Charsets.UTF_8)
                    } ?: throw BackupRepository.InvalidBackup(unreadable)
                }
                BackupMessage.Restored(backup.restore(text))
            } catch (e: BackupRepository.InvalidBackup) {
                BackupMessage.RestoreFailed(e.message)
            } catch (e: Exception) {
                BackupMessage.RestoreFailed(unreadable)
            }
            busy = false
        }
    }

    companion object {
        const val MAX_BACKUP_BYTES = 20 * 1024 * 1024

        /** Reads the whole stream, or returns null as soon as it is longer than [limit] bytes (works on every API level). */
        fun readAtMost(input: java.io.InputStream, limit: Int): ByteArray? {
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) return out.toByteArray()
                if (out.size() + n > limit) return null
                out.write(buf, 0, n)
            }
        }
    }
}
