package com.sanad.hadith.data.dataset

import com.sanad.hadith.core.datasetpackage.PackageManifest
import com.sanad.hadith.core.datasetpackage.PackageReader
import com.sanad.hadith.core.datasetpackage.TrustedKey
import com.sanad.hadith.domain.dataset.DatasetCheckStep
import com.sanad.hadith.domain.dataset.DatasetRejected
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Base64
import java.util.UUID

/** Points of an install where a test can simulate a crash (the process dying). */
enum class InstallPoint { PACKAGE_COPIED, CHECKS_PASSED, SLOT_MOVED, STATE_TEMP_WRITTEN, STATE_SWITCHED }

fun interface InstallHooks {
    fun reached(point: InstallPoint)

    companion object {
        val NONE = InstallHooks { }
    }
}

/**
 * Installed datasets on disk, under [root]:
 *
 *   staging/<id>/   a package being copied and checked (never used by the app)
 *   slots/<id>/     an installed dataset: content.db + package.json + package.sig
 *   state.json      which slot is ACTIVE and which is kept as PREVIOUS (for rollback)
 *
 * Safety rules:
 *  - A dataset becomes active only by replacing state.json in ONE atomic rename, after every
 *    check passed. Until that rename, the old state (and the old database) is in use.
 *  - The active database file is never written to by the store.
 *  - At start, [recover] removes whatever an interrupted install left behind.
 */
class DatasetStore(
    private val root: File,
    private val trustedKeys: List<TrustedKey>,
    private val expected: SchemaExpectation,
    private val allowFixtures: Boolean = false,
    private val hooks: InstallHooks = InstallHooks.NONE,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val staging = File(root, "staging")
    private val slots = File(root, "slots")
    private val stateFile = File(root, "state.json")
    private val stateTemp = File(root, "state.json.tmp")

    data class SlotRef(val id: String, val installedAt: Long)
    data class State(val active: SlotRef?, val previous: SlotRef?)

    /** An installed dataset. Its description was verified when it was installed. */
    class Installed(val slotId: String, val dir: File, val manifest: PackageManifest, val installedAt: Long) {
        val database: File get() = File(dir, CONTENT)
    }

    class Staged(val token: String, val manifest: PackageManifest, val checks: List<DatasetCheckStep>)

    val trustedKeyIds: List<String> get() = trustedKeys.map { it.id }

    /** Removes leftovers of an interrupted install. Never touches the active or previous slot. */
    @Synchronized
    fun recover() {
        staging.deleteRecursively()
        stateTemp.delete()
        val state = readState() ?: return // unreadable state: keep every slot, change nothing
        val keep = setOfNotNull(state.active?.id, state.previous?.id)
        slots.listFiles()?.filter { it.name !in keep }?.forEach { it.deleteRecursively() }
    }

    @Synchronized fun active(): Installed? = readState()?.active?.let(::load)

    @Synchronized fun previous(): Installed? = readState()?.previous?.let(::load)

    /**
     * Copies a package into staging and runs every check in order. Throws [DatasetRejected]
     * (or an IO error) and deletes the staging copy on any failure. Installed data is untouched.
     */
    fun stage(open: () -> InputStream): Staged {
        val token = UUID.randomUUID().toString()
        val dir = File(staging, token).apply { mkdirs() }
        try {
            val verified = open().use { PackageReader.read(it, trustedKeys, File(dir, CONTENT)) }
            hooks.reached(InstallPoint.PACKAGE_COPIED)
            File(dir, MANIFEST).writeBytes(verified.manifestBytes)
            File(dir, SIGNATURE).writeText(Base64.getEncoder().encodeToString(verified.signature))
            ContentDatabaseChecks.check(File(dir, CONTENT), verified.manifest, expected, allowFixtures)
            File(dir, VERIFIED_MARK).writeText("ok")
            hooks.reached(InstallPoint.CHECKS_PASSED)
            return Staged(token, verified.manifest, DatasetCheckStep.entries)
        } catch (e: Exception) {
            // (A crash is not an Exception: whatever it leaves behind is removed by [recover].)
            dir.deleteRecursively()
            throw e
        }
    }

    @Synchronized
    fun discard(token: String) {
        requireToken(token)
        File(staging, token).deleteRecursively()
    }

    /** Makes a staged dataset active. The current active dataset becomes PREVIOUS. */
    @Synchronized
    fun activate(token: String): Installed {
        requireToken(token)
        val dir = File(staging, token)
        check(File(dir, VERIFIED_MARK).isFile) { "this package is no longer waiting to be installed" }
        val manifest = PackageManifest.parse(File(dir, MANIFEST).readBytes())
        slots.mkdirs()
        val slotDir = File(slots, token)
        Files.move(dir.toPath(), slotDir.toPath(), StandardCopyOption.ATOMIC_MOVE)
        File(slotDir, VERIFIED_MARK).delete()
        hooks.reached(InstallPoint.SLOT_MOVED)
        val now = clock()
        val old = readState()
        writeState(State(active = SlotRef(token, now), previous = old?.active))
        hooks.reached(InstallPoint.STATE_SWITCHED)
        recover()
        return Installed(token, slotDir, manifest, now)
    }

    /**
     * Makes the PREVIOUS dataset active again, after checking it once more: the stored description
     * must still carry a valid signature from a trusted key, and the database must pass the
     * metadata, schema and integrity checks. (Its whole-file SHA-256 cannot be compared again:
     * Android adds a small locale table to a database file the first time the app opens it.)
     */
    @Synchronized
    fun rollback(): Installed {
        val state = readState() ?: throw IllegalStateException("no installed dataset")
        val prev = state.previous ?: throw IllegalStateException("no previous dataset to go back to")
        val dir = File(slots, prev.id)
        val manifestBytes = File(dir, MANIFEST).takeIf { it.isFile }?.readBytes() ?: throw DatasetRejected(DatasetCheckStep.FILE, "the previous dataset is incomplete")
        val signature = try {
            Base64.getDecoder().decode(File(dir, SIGNATURE).readText().trim())
        } catch (e: Exception) {
            throw DatasetRejected(DatasetCheckStep.SIGNATURE, "the stored signature is unreadable")
        }
        val (manifest, _) = PackageReader.verifySignedManifest(manifestBytes, signature, trustedKeys)
        if (!File(dir, CONTENT).isFile) throw DatasetRejected(DatasetCheckStep.FILE, "the previous database file is missing")
        ContentDatabaseChecks.check(File(dir, CONTENT), manifest, expected, allowFixtures)
        writeState(State(active = prev, previous = state.active))
        hooks.reached(InstallPoint.STATE_SWITCHED)
        return Installed(prev.id, dir, manifest, prev.installedAt)
    }

    // ------------------------------------------------------------------ state file

    private fun load(ref: SlotRef): Installed? {
        val dir = File(slots, ref.id)
        val m = File(dir, MANIFEST)
        if (!m.isFile || !File(dir, CONTENT).isFile) return null
        return try { Installed(ref.id, dir, PackageManifest.parse(m.readBytes()), ref.installedAt) } catch (e: DatasetRejected) { null }
    }

    private fun readState(): State? {
        if (!stateFile.isFile) return State(null, null)
        return try {
            val o = Json.parseToJsonElement(stateFile.readText()) as JsonObject
            if (o["format"]?.jsonPrimitive?.content != STATE_FORMAT) return null
            fun ref(k: String): SlotRef? = (o[k] as? JsonObject)?.let { r ->
                val id = r["slot"]!!.jsonPrimitive.content
                require(SLOT_ID.matches(id))
                SlotRef(id, r["installed_at"]!!.jsonPrimitive.longOrNull!!)
            }
            State(ref("active"), ref("previous"))
        } catch (e: Exception) {
            null
        }
    }

    /** Write to a temporary file, flush it to disk, then replace state.json in one atomic rename. */
    private fun writeState(s: State) {
        root.mkdirs()
        fun ref(r: SlotRef?) = if (r == null) JsonNull else buildJsonObject { put("slot", r.id); put("installed_at", r.installedAt) }
        val json = JsonObject(mapOf("format" to JsonPrimitive(STATE_FORMAT), "active" to ref(s.active), "previous" to ref(s.previous)))
        stateTemp.outputStream().use { it.write(json.toString().toByteArray()); it.fd.sync() }
        hooks.reached(InstallPoint.STATE_TEMP_WRITTEN)
        Files.move(stateTemp.toPath(), stateFile.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    }

    private fun requireToken(token: String) = require(SLOT_ID.matches(token)) { "invalid token" }

    companion object {
        const val CONTENT = "content.db"
        const val MANIFEST = "package.json"
        const val SIGNATURE = "package.sig"
        private const val VERIFIED_MARK = "checks-passed"
        private const val STATE_FORMAT = "sanad-dataset-state/1"
        private val SLOT_ID = Regex("[0-9a-f-]{36}")
    }
}
