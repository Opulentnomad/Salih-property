package com.sanad.hadith.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sanad.hadith.core.database.content.ContentDatabase
import com.sanad.hadith.core.database.user.UserDatabase
import com.sanad.hadith.domain.model.FontScale
import com.sanad.hadith.domain.model.LineSpacing
import com.sanad.hadith.domain.model.ReadingSettings
import com.sanad.hadith.domain.model.SearchMode
import com.sanad.hadith.domain.model.ThemeMode
import com.sanad.hadith.domain.repository.BackupRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** Backup → wipe → restore must give back exactly the same user data. Neutral data only. */
@RunWith(RobolectricTestRunner::class)
class BackupRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var content: ContentDatabase
    private val opened = mutableListOf<UserDatabase>()
    private var now = 5_000L

    private class Env(val db: UserDatabase, val prefs: DataStorePreferencesRepository, val user: RoomUserDataRepository, val backup: JsonBackupRepository)

    private fun env(name: String): Env {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, UserDatabase::class.java).build().also { opened += it }
        val prefs = DataStorePreferencesRepository(PreferenceDataStoreFactory.create(scope = scope) { File(tmp.root, "$name.preferences_pb") })
        val clock = { now++ }
        return Env(db, prefs, RoomUserDataRepository(db, RoomLibraryRepository { content.contentDao() }, clock = clock), JsonBackupRepository(db, prefs, clock))
    }

    @Before fun setUp() { content = FixtureDatabase.open(ApplicationProvider.getApplicationContext()) }

    @After fun tearDown() { opened.forEach { it.close() }; content.close(); scope.cancel() }

    private suspend fun populate(e: Env) {
        val g1 = e.user.createGroup("مجموعة أولى")
        val g2 = e.user.createGroup("مجموعة \"ثانية\" — مع رموز")
        e.user.setGroups("fx-a:1", "A · 1", setOf(g1, g2))
        e.user.save("gone:3", "غير مثبت · 3")
        e.user.setGroups("fx-b:2", "B · 2", setOf(g2))
        e.user.setNote("fx-a:1", "ملاحظة\nبسطرين و\"اقتباس\"")
        e.user.setNote("gone:3", "ملاحظة على سجل غير مثبت")
        e.user.recordView("fx-a:2"); e.user.recordView("gone:3")
        e.user.addSearch("كتب", SearchMode.ALL_WORDS); e.user.addSearch("الكتاب الجديد", SearchMode.EXACT_PHRASE)
        e.prefs.setThemeMode(ThemeMode.DARK); e.prefs.setFontScale(FontScale.LARGE); e.prefs.setLineSpacing(LineSpacing.RELAXED)
        e.prefs.setSearchHistoryEnabled(false)
    }

    private fun withoutTime(json: String): JsonObject = JsonObject(Json.parseToJsonElement(json).jsonObject - "exported_at")

    @Test fun backupWipeRestoreIsIdentical() = runTest {
        val a = env("a")
        populate(a)
        val first = a.backup.export()
        assertFalse("a backup must never contain record text", first.contains("محايد"))

        // Wipe: a brand-new install (empty database, default settings), then restore.
        val b = env("b")
        assertEquals(0, b.user.saved(null).first().size)
        val summary = b.backup.restore(first)
        assertEquals(BackupRepository.RestoreSummary(bookmarks = 3, groups = 2, notes = 2, recents = 2, searches = 2), summary)
        assertEquals(withoutTime(first), withoutTime(b.backup.export()))

        // And the restored data behaves the same.
        assertEquals(a.user.saved(null).first().map { it.key to it.groupIds }, b.user.saved(null).first().map { it.key to it.groupIds })
        assertEquals(ReadingSettings(FontScale.LARGE, LineSpacing.RELAXED), b.prefs.readingSettings.first())
        assertEquals(ThemeMode.DARK, b.prefs.themeMode.first())
        assertEquals(false, b.prefs.searchHistoryEnabled.first())

        // Restoring over existing data replaces it (no merge, no duplicates).
        b.backup.restore(first)
        assertEquals(withoutTime(first), withoutTime(b.backup.export()))
    }

    @Test fun invalidBackupsChangeNothing() = runTest {
        val e = env("c")
        populate(e)
        val before = withoutTime(e.backup.export())
        val good = e.backup.export()
        val bad = listOf(
            "", "not json", "[]", "{}",
            good.replace("sanad-backup/1", "sanad-backup/9"),
            good.replace("\"key\": \"fx-a:1\"", "\"key\": \"\""),
            good.replace("\"key\": \"gone:3\"", "\"key\": \"fx-a:1\""), // duplicate bookmark
            good.replace("\"groups\": [\n        2\n      ]", "\"groups\": [\n        99\n      ]"), // unknown group
            good.replace("\"mode\": \"EXACT_PHRASE\"", "\"mode\": \"MAGIC\""),
            good.replace("\"font_scale\": \"LARGE\"", "\"font_scale\": \"HUGE\""),
            good.replace("\"created_at\": ", "\"created_at\": -"),
        )
        for (text in bad) {
            assertTrue("test input did not change: ${text.take(40)}", text != good)
            try {
                e.backup.restore(text)
                fail("accepted an invalid backup: ${text.take(80)}")
            } catch (expected: BackupRepository.InvalidBackup) {
                // nothing changed
            }
            assertEquals(before, withoutTime(e.backup.export()))
        }
    }
}
