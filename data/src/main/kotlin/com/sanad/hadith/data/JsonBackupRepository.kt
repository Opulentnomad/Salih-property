package com.sanad.hadith.data

import com.sanad.hadith.core.database.user.BookmarkEntity
import com.sanad.hadith.core.database.user.BookmarkGroupEntity
import com.sanad.hadith.core.database.user.BookmarkGroupMemberEntity
import com.sanad.hadith.core.database.user.NoteEntity
import com.sanad.hadith.core.database.user.RecentViewEntity
import com.sanad.hadith.core.database.user.SearchHistoryEntity
import com.sanad.hadith.core.database.user.UserDatabase
import com.sanad.hadith.domain.model.FontScale
import com.sanad.hadith.domain.model.LineSpacing
import com.sanad.hadith.domain.model.SearchMode
import com.sanad.hadith.domain.model.ThemeMode
import com.sanad.hadith.domain.repository.BackupRepository
import com.sanad.hadith.domain.repository.BackupRepository.InvalidBackup
import com.sanad.hadith.domain.repository.BackupRepository.RestoreSummary
import com.sanad.hadith.domain.repository.PreferencesRepository
import com.sanad.hadith.domain.repository.UserDataRepository
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * Backup format "sanad-backup/1" (docs/BACKUP_FORMAT.md): every user-created item and the
 * preferences, referring to records by key only. No Hadith text is ever written to a backup.
 *
 * Restore validates the WHOLE file first; if anything is wrong nothing is changed. Then all user
 * data is replaced in one database transaction, and the preferences are applied.
 */
class JsonBackupRepository(
    private val db: UserDatabase,
    private val preferences: PreferencesRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : BackupRepository {
    private val dao = db.userDao()
    private val json = Json { prettyPrint = true; prettyPrintIndent = "  " }

    override suspend fun export(): String {
        val (groups, bookmarks, members, rest) = db.inTransaction {
            Quad(dao.allGroups(), dao.allBookmarks(), dao.allMemberships(), Triple(dao.allNotes(), dao.allRecentViews(), dao.allSearchHistory()))
        }
        val (notes, recents, searches) = rest
        val groupsOf = members.groupBy({ it.bookmarkId }, { it.groupId })
        val doc = buildJsonObject {
            put("format", FORMAT)
            put("app", "SANAD")
            put("exported_at", clock())
            put("groups", buildJsonArray {
                groups.forEach { g -> add(buildJsonObject { put("id", g.id); put("name", g.name); put("created_at", g.createdAt); put("sort_index", g.sortIndex) }) }
            })
            put("bookmarks", buildJsonArray {
                bookmarks.forEach { b ->
                    add(buildJsonObject {
                        put("key", b.hadithKey); put("label", b.label); put("created_at", b.createdAt)
                        put("groups", JsonArray(groupsOf[b.id].orEmpty().sorted().map { JsonPrimitive(it) }))
                    })
                }
            })
            put("notes", buildJsonArray {
                notes.forEach { n -> add(buildJsonObject { put("key", n.hadithKey); put("text", n.noteText); put("created_at", n.createdAt); put("updated_at", n.updatedAt) }) }
            })
            put("recent_views", buildJsonArray {
                recents.forEach { r -> add(buildJsonObject { put("key", r.hadithKey); put("viewed_at", r.viewedAt) }) }
            })
            put("search_history", buildJsonArray {
                searches.forEach { s -> add(buildJsonObject { put("text", s.queryText); put("mode", s.mode); put("created_at", s.createdAt) }) }
            })
            put("settings", buildJsonObject {
                put("theme_mode", preferences.themeMode.first().name)
                val reading = preferences.readingSettings.first()
                put("font_scale", reading.fontScale.name)
                put("line_spacing", reading.lineSpacing.name)
                put("search_history_enabled", preferences.searchHistoryEnabled.first())
            })
        }
        return json.encodeToString(JsonObject.serializer(), doc)
    }

    override suspend fun restore(json: String): RestoreSummary {
        val b = parse(json) // throws InvalidBackup before anything is touched
        db.inTransaction {
            dao.wipeMemberships(); dao.wipeBookmarks(); dao.wipeGroups(); dao.wipeNotes()
            dao.clearRecentViews(); dao.clearSearchHistory()
            b.groups.forEach { dao.insertGroup(it) }
            b.bookmarks.forEach { (entity, groupIds) ->
                val id = dao.insertBookmark(entity)
                groupIds.forEach { dao.insertMembership(BookmarkGroupMemberEntity(id, it)) }
            }
            b.notes.forEach { dao.insertNote(it) }
            b.recents.forEach { dao.upsertRecentView(it) }
            b.searches.forEach { dao.insertSearch(it) }
        }
        b.settings?.let { s ->
            preferences.setThemeMode(s.theme)
            preferences.setFontScale(s.fontScale)
            preferences.setLineSpacing(s.lineSpacing)
            preferences.setSearchHistoryEnabled(s.historyEnabled)
        }
        return RestoreSummary(b.bookmarks.size, b.groups.size, b.notes.size, b.recents.size, b.searches.size)
    }

    // ------------------------------------------------------------------ validation

    private class Settings(val theme: ThemeMode, val fontScale: FontScale, val lineSpacing: LineSpacing, val historyEnabled: Boolean)

    private class Parsed(
        val groups: List<BookmarkGroupEntity>,
        val bookmarks: List<Pair<BookmarkEntity, List<Long>>>,
        val notes: List<NoteEntity>,
        val recents: List<RecentViewEntity>,
        val searches: List<SearchHistoryEntity>,
        val settings: Settings?,
    )

    private fun parse(text: String): Parsed {
        if (text.length > MAX_CHARS) fail("الملف أكبر من الحد المسموح")
        val root = try { Json.parseToJsonElement(text) } catch (e: Exception) { fail("الملف ليس JSON صالحاً") } as? JsonObject
            ?: fail("الملف ليس نسخة احتياطية من سند")
        if (root.str("format") != FORMAT) fail("صيغة النسخة غير مدعومة")

        val groups = root.list("groups").mapIndexed { i, e ->
            val o = e.obj("groups[$i]")
            BookmarkGroupEntity(
                id = o.long("id").also { if (it <= 0) fail("groups[$i].id") },
                name = o.str("name").trim().also { if (it.isEmpty() || it.length > UserDataRepository.MAX_GROUP_NAME_LENGTH) fail("groups[$i].name") },
                createdAt = o.time("created_at"),
                sortIndex = o.long("sort_index").toInt(),
            )
        }
        val groupIds = groups.map { it.id }.toSet()
        if (groupIds.size != groups.size) fail("مجموعات مكررة")

        val bookmarks = root.list("bookmarks").mapIndexed { i, e ->
            val o = e.obj("bookmarks[$i]")
            val ids = (o["groups"] as? JsonArray ?: fail("bookmarks[$i].groups")).map { (it as? JsonPrimitive)?.longOrNull ?: fail("bookmarks[$i].groups") }
            if (!groupIds.containsAll(ids)) fail("bookmarks[$i]: مجموعة غير موجودة")
            BookmarkEntity(hadithKey = o.key("key"), label = o.str("label").take(MAX_LABEL), createdAt = o.time("created_at")) to ids.distinct()
        }
        if (bookmarks.map { it.first.hadithKey }.toSet().size != bookmarks.size) fail("محفوظات مكررة")

        val notes = root.list("notes").mapIndexed { i, e ->
            val o = e.obj("notes[$i]")
            val t = o.str("text")
            if (t.isBlank() || t.length > UserDataRepository.MAX_NOTE_LENGTH) fail("notes[$i].text")
            NoteEntity(hadithKey = o.key("key"), noteText = t, createdAt = o.time("created_at"), updatedAt = o.time("updated_at"))
        }
        val recents = root.list("recent_views").mapIndexed { i, e ->
            val o = e.obj("recent_views[$i]")
            RecentViewEntity(o.key("key"), o.time("viewed_at"))
        }
        val searches = root.list("search_history").mapIndexed { i, e ->
            val o = e.obj("search_history[$i]")
            val mode = o.str("mode").also { m -> if (SearchMode.entries.none { it.name == m }) fail("search_history[$i].mode") }
            val t = o.str("text")
            if (t.isBlank() || t.length > RoomUserDataRepository.MAX_SEARCH_LENGTH) fail("search_history[$i].text")
            SearchHistoryEntity(queryText = t, createdAt = o.time("created_at"), mode = mode)
        }
        val settings = (root["settings"] as? JsonObject)?.let { s ->
            Settings(
                s.enum("theme_mode"), s.enum("font_scale"), s.enum("line_spacing"),
                (s["search_history_enabled"] as? JsonPrimitive)?.booleanOrNull ?: fail("settings.search_history_enabled"),
            )
        }
        return Parsed(groups, bookmarks, notes, recents, searches, settings)
    }

    private fun fail(why: String): Nothing = throw InvalidBackup(why)

    private fun JsonObject.list(name: String): List<JsonElement> {
        val a = this[name] as? JsonArray ?: fail("الحقل $name مفقود")
        if (a.size > MAX_ITEMS) fail("$name: عدد كبير جداً")
        return a
    }

    private fun JsonElement.obj(where: String) = this as? JsonObject ?: fail(where)

    private fun JsonObject.str(name: String): String {
        val p = this[name] as? JsonPrimitive ?: fail("الحقل $name مفقود")
        if (!p.isString) fail("الحقل $name")
        return p.content
    }

    private fun JsonObject.long(name: String): Long = (this[name] as? JsonPrimitive)?.takeIf { !it.isString }?.longOrNull ?: fail("الحقل $name")

    private fun JsonObject.time(name: String): Long = long(name).also { if (it < 0) fail("الحقل $name") }

    /** A record key: 1–200 characters, no control characters. */
    private fun JsonObject.key(name: String): String = str(name).also { k ->
        if (k.isBlank() || k.length > MAX_KEY || k.any { it.isISOControl() }) fail("مفتاح سجل غير صالح")
    }

    private inline fun <reified E : Enum<E>> JsonObject.enum(name: String): E {
        val v = str(name)
        return enumValues<E>().firstOrNull { it.name == v } ?: fail("الحقل $name")
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    companion object {
        const val FORMAT = "sanad-backup/1"
        const val MAX_CHARS = 20_000_000
        const val MAX_ITEMS = 100_000
        const val MAX_KEY = 200
        const val MAX_LABEL = 300
    }
}
