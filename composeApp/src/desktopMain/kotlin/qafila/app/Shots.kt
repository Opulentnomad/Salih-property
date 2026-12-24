package qafila.app

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import org.jetbrains.skia.EncodedImageFormat
import qafila.bot.BotKind
import qafila.bot.makeBot
import qafila.core.Lang
import qafila.model.Difficulty
import qafila.sim.Engine
import qafila.state.Phase
import java.io.File

/** Memory-backed storage for offscreen rendering. */
class MemStorage : Storage {
    private val m = HashMap<String, String>()
    override fun read(name: String) = m[name]
    override fun write(name: String, text: String) { m[name] = text }
    override fun delete(name: String) { m.remove(name) }
    override fun exists(name: String) = m.containsKey(name)
    override fun list(folder: String) = m.keys.filter { it.startsWith("$folder/") }.map { it.removePrefix("$folder/") }
    override val location = "memory"
}

class ShotPlatform : Platform {
    override val storage: Storage = MemStorage()
    override val isDesktop = true
    override val audio: AudioOut = SilentAudio
    override fun nowMillis() = 1766448000000L
    override fun exportText(suggestedName: String, text: String, onDone: (Boolean) -> Unit) = onDone(false)
    override fun importText(onResult: (String?) -> Unit) = onResult(null)
    override fun quit() {}
}

/**
 * Renders real game screens offscreen to PNG (verification + store screenshots).
 * Usage: ./gradlew :composeApp:screenshots --args="out=docs/screenshots lang=ar w=1920 h=1080"
 */
fun main(args: Array<String>) {
    val opts = args.associate { it.substringBefore("=") to it.substringAfter("=", "") }
    val out = File(opts["out"] ?: "build/shots").apply { mkdirs() }
    val w = opts["w"]?.toInt() ?: 1280
    val h = opts["h"]?.toInt() ?: 800
    val dens = opts["density"]?.toFloat() ?: 1f
    val lang = if (opts["lang"] == "en") Lang.EN else Lang.AR
    val app = AppState(ShotPlatform())
    app.updateSettings { it.copy(lang = lang, reducedMotion = true) }

    val stopAfter = opts["stop"]?.toInt() ?: Int.MAX_VALUE
    var taken = 0
    fun shot(name: String) {
        if (taken >= stopAfter) { println("stopping after $taken shots"); kotlin.system.exitProcess(0) }
        taken++
        ImageComposeScene(w, h, Density(dens)) { QafilaApp(app) }.use { scene ->
            var img = scene.render(0)
            repeat(6) { i -> Thread.sleep(120); img = scene.render((i + 1) * 100_000_000L) }
            val data = img.encodeToData(EncodedImageFormat.PNG) ?: return
            File(out, "$name.png").writeBytes(data.bytes)
            println("wrote ${File(out, "$name.png")}")
        }
    }

    // first launch: the introduction
    if (opts["onboarding"] != "no") {
        app.screen = Screen.Onboarding
        for (i in listOf(0, 1, 2, 4, 6, 8)) { app.onboardingPage = i; shot("00_onboarding_$i") }
    }
    app.profile.onboardingDone = true
    app.updateSettings { it.copy(showTips = false) }
    app.screen = Screen.Title
    shot("01_title")
    app.screen = Screen.NewRun(false); shot("02_new_season")
    val cfg = app.newConfig(opts["seed"] ?: "SHOWCASE", Difficulty.NORMAL, opts["caravan"] ?: "peddler", emptyList(), region = opts["region"] ?: "peninsula")
    app.startRun(app.createState(cfg), 1)
    val session = app.session!!
    shot("03_map")
    app.gamePanel = GamePanel.MARKET; shot("04_market")
    app.gamePanel = GamePanel.CARAVAN; shot("05_caravan")
    app.gamePanel = GamePanel.CONTRACTS; shot("06_contracts")
    app.gamePanel = GamePanel.NONE
    // play with a bot until an event and an encounter have been seen
    val bot = makeBot(BotKind.GREEDY, 4)
    var gotEvent = false; var gotEnc = false; var gotJourney = false; var steps = 0
    while (steps++ < 3000 && session.state.phase != Phase.ENDED && !(gotEvent && gotEnc && gotJourney)) {
        val s = session.state
        if (session.journey != null && !gotJourney) { shot("07a_journey"); gotJourney = true }
        session.journey = null
        if (s.phase == Phase.EVENT && !gotEvent && s.event!!.chosen < 0) { session.rev++; shot("07_event"); gotEvent = true }
        if (s.phase == Phase.ENCOUNTER && !gotEnc && !s.encounter!!.finished) { session.rev++; shot("08_encounter"); gotEnc = true }
        session.act(bot.decide(s))
    }
    app.gamePanel = GamePanel.JOURNAL; shot("09_journal")
    app.gamePanel = GamePanel.NONE
    if (session.state.phase != Phase.ENDED) { session.act(qafila.sim.Action.AbandonRun) }
    app.screen = Screen.Summary; shot("10_summary")
    app.screen = Screen.Records; shot("11_records")
    app.startTutorial(); app.gamePanel = GamePanel.NONE; shot("12_tutorial")
    app.session!!.let { ts ->
        ts.state.tutorialStep = 9; app.gamePanel = GamePanel.HALL; shot("12a_tutorial_hall"); app.gamePanel = GamePanel.NONE
        val hire = qafila.sim.Engine.market(ts.state)!!.crewForHire.first()
        ts.act(qafila.sim.Action.Hire(hire))
        fun go() = ts.act(qafila.sim.Action.Travel(ts.state.map.routesFrom(ts.state.caravan.node).minBy { it.length }.id))
        go(); ts.journey = null; shot("12b_tutorial_event")
        ts.act(qafila.sim.Action.Choose(0)); ts.act(qafila.sim.Action.Continue)
        go(); ts.journey = null; shot("12c_tutorial_encounter")
    }
    // the Caravan Guide and a first-time tip
    app.screen = Screen.Title
    for (topic in listOf("basics", "map", "combat")) { app.guideTopic = topic; shot("13_guide_$topic") }
    app.guideTopic = null
    app.updateSettings { it.copy(showTips = true) }
    app.startRun(app.createState(app.newConfig("TIPS", Difficulty.NORMAL, "peddler", emptyList())), 2)
    app.gamePanel = GamePanel.MARKET; shot("14_tip_market")
    println("day=${session.state.day} result=${session.state.result?.reason}")
    kotlin.system.exitProcess(0)
}
