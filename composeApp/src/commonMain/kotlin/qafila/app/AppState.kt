package qafila.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import qafila.core.L
import qafila.core.Lang
import qafila.meta.Meta
import qafila.meta.Profile
import qafila.save.SaveCodec
import qafila.save.SaveHeader
import qafila.sim.Action
import qafila.sim.Engine
import qafila.state.GameState
import qafila.state.Phase

@Serializable
data class Settings(
    val lang: Lang = Lang.AR,
    val textScale: Float = 1f,
    val reducedMotion: Boolean = false,
    val arabicDigits: Boolean = false,
    val master: Float = 0.7f,
    val music: Float = 0.35f,
    val sfx: Float = 0.7f,
    val ambient: Float = 0.5f,
    val muted: Boolean = false,
    /** 0 off, 1 low (default, battery-friendly), 2 full */
    val ambientAnim: Int = 1,
    val fullscreen: Boolean = false,
    val keys: Map<String, Long> = emptyMap(),
    val lastSlot: Int = 1,
    val enabledMods: Set<String> = emptySet(),
    val showTips: Boolean = true,
)

sealed class Screen {
    data object Title : Screen()
    data class NewRun(val daily: Boolean = false) : Screen()
    data object Game : Screen()
    data object Summary : Screen()
    data object Settings : Screen()
    data object Records : Screen()
    data object Credits : Screen()
    data object Challenges : Screen()
    data object Onboarding : Screen()
    data class Slots(val pending: qafila.state.RunConfig? = null) : Screen()
}

class SaveManager(private val storage: Storage, private val now: () -> Long) {
    fun name(slot: Int) = "slot$slot.json"

    fun header(slot: Int): SaveHeader? =
        storage.read(name(slot))?.let { SaveCodec.decodeHeader(it) } ?: storage.read(name(slot) + ".bak")?.let { SaveCodec.decodeHeader(it) }

    class Loaded(val state: GameState, val fromBackup: Boolean)

    fun load(slot: Int): Loaded? {
        storage.read(name(slot))?.let { t -> runCatching { SaveCodec.decode(t) }.getOrNull()?.let { return Loaded(it, false) } }
        storage.read(name(slot) + ".bak")?.let { t -> runCatching { SaveCodec.decode(t) }.getOrNull()?.let { return Loaded(it, true) } }
        return null
    }

    fun encode(s: GameState): String = SaveCodec.encode(s, now())
    fun writeText(slot: Int, text: String) = storage.write(name(slot), text)
    fun delete(slot: Int) = storage.delete(name(slot))
}

/** Wraps the live run: every action goes through here, bumps [rev] for recomposition and autosaves. */
/** A short travel animation request: days elapsed on a leg, shown over the map. */
data class JourneyShow(val id: Int, val fromDay: Int, val toDay: Int, val biome: qafila.model.Biome, val weather: qafila.model.Weather, val dest: Int, val arrived: Boolean)

class GameSession(val state: GameState, val slot: Int, private val sound: (String) -> Unit = {}, private val autosave: (GameState) -> Unit) {
    var rev by mutableStateOf(0)
    var error by mutableStateOf<L?>(null)
    var lastAction: Action? = null
    var travelFrom: Pair<Double, Double>? = null
    var journey by mutableStateOf<JourneyShow?>(null)
    private var journeyIds = 0

    fun observe(): GameState { rev; return state }

    fun act(a: Action): Boolean {
        val before = markerPos()
        val dayBefore = state.day
        val phaseBefore = state.phase
        val routeBefore = state.journey?.route
        val gold = state.caravan.gold
        val r = Engine.apply(state, a)
        if (r.ok) {
            lastAction = a
            val after = markerPos()
            travelFrom = if (before != after) before else null
            error = null
            // travel vignette when road days passed
            val route = state.journey?.route ?: (a as? Action.Travel)?.route ?: routeBefore
            if (state.day > dayBefore && route != null && (a is Action.Travel || phaseBefore == Phase.EVENT || phaseBefore == Phase.ENCOUNTER || phaseBefore == Phase.TRAVELING)) {
                val rt = state.map.routes[route]
                val dest = state.journey?.to ?: state.caravan.node
                journey = JourneyShow(++journeyIds, dayBefore, state.day, rt.biome, state.weather[rt.biome] ?: qafila.model.Weather.CLEAR, dest, state.journey == null)
            }
            soundFor(a, phaseBefore, gold)
            rev++
            autosave(state)
        } else {
            error = r.message
            rev++
        }
        return r.ok
    }

    private fun soundFor(a: Action, phaseBefore: Phase, goldBefore: Int) {
        val s = state
        when {
            s.phase == Phase.ENDED -> sound(if (s.result?.reason?.victory == true) "victory" else "defeat")
            s.phase == Phase.ENCOUNTER && phaseBefore != Phase.ENCOUNTER -> sound("danger")
            s.phase == Phase.EVENT && phaseBefore != Phase.EVENT -> sound("event")
            a is Action.Travel -> sound("depart")
            s.phase == Phase.AT_NODE && phaseBefore != Phase.AT_NODE -> sound("arrive")
            a is Action.Buy || a is Action.Sell || a is Action.DeliverContract || a is Action.DeliverGrand -> sound("coin")
            a is Action.Combat -> sound(if (a.move in setOf(qafila.sim.CombatMove.STRIKE, qafila.sim.CombatMove.VOLLEY)) "strike" else "click")
            s.caravan.gold != goldBefore -> sound("coin")
        }
    }

    fun markerPos(): Pair<Double, Double> {
        val s = state
        val j = s.journey
        if (j != null) {
            val r = s.map.routes[j.route]
            val a = s.map.nodes[j.from]; val b = s.map.nodes[j.to]
            val f = (j.progress / r.length).coerceIn(0.0, 1.0)
            return (a.x + (b.x - a.x) * f) to (a.y + (b.y - a.y) * f)
        }
        val n = s.map.nodes[s.caravan.node]
        return n.x to n.y
    }
}

class AppState(val platform: Platform) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    val saves = SaveManager(platform.storage, platform::nowMillis)
    var settings by mutableStateOf(loadSettings())
        private set
    var profile: Profile = loadProfile()
    var profileRev by mutableStateOf(0)
    var screen by mutableStateOf<Screen>(if (profile.onboardingDone) Screen.Title else Screen.Onboarding)
    /** open guide page (null = closed); the guide can be opened from any screen */
    var guideTopic by mutableStateOf<String?>(null)
    var onboardingPage by mutableStateOf(0)
    var session by mutableStateOf<GameSession?>(null)
    var toast by mutableStateOf<L?>(null)
    var gamePanel by mutableStateOf(GamePanel.NONE)
    /** desktop: the action whose key is being re-bound (next key press is captured) */
    var captureKeyFor by mutableStateOf<Pad?>(null)
    var lastUnlocks: List<String> = emptyList()
    var focusManager: FocusManager? = null
    var hub: InputHub? = null
    val audio = Sfx(platform.audio)
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    /** Every save is queued; the writer keeps only the newest text per slot, so no slot's last save is lost. */
    private val saveQueue = Channel<Pair<Int, String>>(Channel.UNLIMITED)

    /** installed content packs: file name -> parse/validation result */
    var mods by mutableStateOf<List<Pair<String, qafila.mods.ModLoader.Result>>>(emptyList())
        private set

    fun reloadMods() {
        mods = platform.storage.list("mods").filter { it.endsWith(".json") }.map { f ->
            f to (platform.storage.read("mods/$f")?.let { qafila.mods.ModLoader.parse(it) } ?: qafila.mods.ModLoader.Result(null, listOf("unreadable")))
        }
        installMods(settings.enabledMods)
    }

    private fun installMods(ids: Set<String>) {
        val packs = mods.mapNotNull { it.second.pack?.takeIf { p -> it.second.ok && p.id in ids } }
        qafila.content.Content.install(if (packs.isEmpty()) null else qafila.mods.ModLoader.merge(packs))
    }

    fun toggleMod(id: String) {
        updateSettings { it.copy(enabledMods = if (id in it.enabledMods) it.enabledMods - id else it.enabledMods + id) }
        installMods(settings.enabledMods)
    }

    fun importMod(text: String) {
        val r = qafila.mods.ModLoader.parse(text)
        val pack = r.pack
        // only validated packs are stored, under a name built from their checked id
        if (pack == null || !r.ok) {
            toast = L("الحزمة لم تجتز الفحص: ", "The pack failed validation: ").let { L(it.ar + r.errors.firstOrNull().orEmpty(), it.en + r.errors.firstOrNull().orEmpty()) }
            return
        }
        if (runCatching { platform.storage.write("mods/${pack.id}.json", text) }.isFailure) { toast = L("تعذّر حفظ الحزمة.", "Couldn't save the pack."); return }
        reloadMods()
        toast = L("أُضيفت الحزمة. فعّلها من القائمة.", "Pack added. Enable it in the list.")
    }

    init {
        io.launch {
            for (first in saveQueue) {
                val batch = linkedMapOf(first.first to first.second)
                while (true) { val next = saveQueue.tryReceive().getOrNull() ?: break; batch[next.first] = next.second }
                for ((slot, text) in batch) runCatching { saves.writeText(slot, text) }
            }
        }
        runCatching { reloadMods() }
        audio.apply(settings)
        Meta.applyAchievementUnlocks(profile)
    }

    private fun loadSettings(): Settings = platform.storage.read("settings.json")?.let { runCatching { json.decodeFromString(Settings.serializer(), it) }.getOrNull() } ?: Settings()
    private fun loadProfile(): Profile = platform.storage.read("profile.json")?.let { runCatching { json.decodeFromString(Profile.serializer(), it) }.getOrNull() }
        ?: platform.storage.read("profile.json.bak")?.let { runCatching { json.decodeFromString(Profile.serializer(), it) }.getOrNull() } ?: Profile()

    fun updateSettings(f: (Settings) -> Settings) {
        settings = f(settings)
        audio.apply(settings)
        platform.setFullscreen(settings.fullscreen)
        runCatching { platform.storage.write("settings.json", json.encodeToString(Settings.serializer(), settings)) }
    }

    fun saveProfile() {
        profileRev++
        runCatching { platform.storage.write("profile.json", json.encodeToString(Profile.serializer(), profile)) }
    }

    private fun autosave(slot: Int, s: GameState) {
        val text = saves.encode(s)
        saveQueue.trySend(slot to text)
        if (s.phase == Phase.ENDED) onRunEnded(s)
    }

    fun startRun(state: GameState, slot: Int) {
        session = GameSession(state, slot, { audio.play(it) }) { autosave(slot, it) }
        updateSettings { it.copy(lastSlot = slot) }
        saveQueue.trySend(slot to saves.encode(state))
        screen = Screen.Game
    }

    fun packsFor(cfgMods: List<String>): Boolean {
        val have = mods.mapNotNull { it.second.pack?.takeIf { _ -> it.second.ok } }.associateBy { it.id }
        val missing = cfgMods.filter { it !in have }
        if (missing.isNotEmpty()) { toast = L("هذا الموسم يحتاج حزمة: ", "This season needs the pack: ").fillRaw() .let { L(it.ar + missing.joinToString(), it.en + missing.joinToString()) }; return false }
        qafila.content.Content.install(if (cfgMods.isEmpty()) null else qafila.mods.ModLoader.merge(cfgMods.map { have.getValue(it) }))
        return true
    }

    fun continueRun(slot: Int): Boolean {
        val header = saves.load(slot) ?: return false
        if (!packsFor(header.state.config.mods)) return false
        val loaded = saves.load(slot) ?: return false
        if (loaded.fromBackup) toast = S.slotCorrupt
        session = GameSession(loaded.state, slot, { audio.play(it) }) { autosave(slot, it) }
        updateSettings { it.copy(lastSlot = slot) }
        screen = if (loaded.state.phase == Phase.ENDED) Screen.Summary else Screen.Game
        return true
    }

    private var recordedFor: GameState? = null

    private fun onRunEnded(s: GameState) {
        if (recordedFor === s) return
        recordedFor = s
        lastUnlocks = Meta.recordRun(profile, s, platform.nowMillis())
        saveProfile()
    }

    fun leaveToTitle() {
        session = null
        screen = Screen.Title
        installMods(settings.enabledMods)
    }

    fun newConfig(seedText: String, difficulty: qafila.model.Difficulty, caravan: String, modifiers: List<String>, daily: Boolean = false, tutorial: Boolean = false,
                  region: String = "peninsula", nodeTarget: Int = 50, legacy: Boolean = false, challenge: String? = null) =
        qafila.state.RunConfig(qafila.core.Rng.hashString(seedText), seedText, difficulty, caravan, modifiers, daily, tutorial, nodeTarget, region,
            legacyRank = if (legacy) profile.legacyRank else 0, legacies = if (legacy) profile.legacies.toList() else emptyList(), challenge = challenge,
            mods = if (challenge != null || daily || tutorial) emptyList() else activeModIds())

    fun activeModIds(): List<String> = mods.mapNotNull { it.second.pack?.takeIf { p -> it.second.ok && p.id in settings.enabledMods }?.id }

    fun createState(cfg: qafila.state.RunConfig): GameState {
        // the season is generated with exactly the content packs it records (none for daily, challenge, shared)
        packsFor(cfg.mods)
        // seeds shared between players (daily, challenge) use the base goods, whatever this profile unlocked
        val unlockedGoods = if (cfg.daily || cfg.challenge != null) emptySet()
            else qafila.content.Content.db.goods.mapNotNull { it.unlock }.filter { it in profile.unlocked }.toSet()
        val s = qafila.sim.NewRun.create(cfg, unlockedGoods = unlockedGoods, unlocks = profile.unlocked.toSet())
        qafila.meta.Legacy.apply(s, cfg.legacyRank, cfg.legacies, profile.veteranCrew)
        return s
    }

    fun startTutorial() {
        val cfg = newConfig("TUTORIAL-1", qafila.model.Difficulty.EASY, "peddler", emptyList(), tutorial = true)
        startRun(createState(cfg), 3)
    }

    /** Gamepad/keyboard dispatch shared by both platforms. */
    fun onPad(p: Pad) {
        val h = hub ?: return
        h.navMode = true
        if (h.pad(p)) return
        when (p) {
            Pad.UP -> moveFocus(FocusDirection.Up)
            Pad.DOWN -> moveFocus(FocusDirection.Down)
            Pad.LEFT -> moveFocus(FocusDirection.Left)
            Pad.RIGHT -> moveFocus(FocusDirection.Right)
            Pad.A -> { val f = h.focused; if (f != null) { audio.play("click"); f() } else moveFocus(FocusDirection.Next) }
            Pad.B -> h.back()
            Pad.LB -> h.shoulder(-1)
            Pad.RB -> h.shoulder(1)
            Pad.START -> h.pad(Pad.START)
            else -> {}
        }
    }

    // ---- input routing (keyboard & gamepad)
    fun moveFocus(dir: FocusDirection) {
        val fm = focusManager ?: return
        if (!fm.moveFocus(dir)) fm.moveFocus(FocusDirection.Next)
    }
}
