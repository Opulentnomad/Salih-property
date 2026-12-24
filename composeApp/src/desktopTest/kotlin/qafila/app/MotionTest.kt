package qafila.app

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.EncodedImageFormat
import qafila.model.Difficulty
import qafila.sim.Action
import qafila.sim.Engine
import java.io.File
import kotlin.test.*

/** Plays a few actions with full motion at phone size, and checks that the screen comes to rest afterwards. */
class MotionTest {
    private val out = File("build/motion").apply { mkdirs() }

    @Test
    fun actionsAnimateBrieflyAndThenNothingRedraws() {
        val app = AppState(ShotPlatform())
        app.profile.onboardingDone = true
        app.updateSettings { it.copy(showTips = false, reducedMotion = false) }
        app.startRun(app.createState(app.newConfig("FEEL", Difficulty.EASY, "peddler", emptyList())), 1)
        val g = app.session!!
        val scene = ImageComposeScene(1746, 786, Density(2f)) { QafilaApp(app) }
        try {
            val t0 = System.nanoTime()
            fun run(ms: Int) { val end = System.nanoTime() + ms * 1_000_000L; while (System.nanoTime() < end) { scene.render(System.nanoTime() - t0); Thread.sleep(16) } }
            fun shot(name: String) = File(out, "$name.png").writeBytes(scene.render(System.nanoTime() - t0).encodeToData(EncodedImageFormat.PNG)!!.bytes)
            run(300)
            app.gamePanel = GamePanel.MARKET; run(400)
            val good = Engine.market(g.state)!!.goods.sortedBy { qafila.content.Content.db.good(it.good).category.ordinal }.first { Engine.maxBuy(g.state, it.good) > 5 }.good
            g.act(Action.Buy(good, 5)); 
            // frames are slow without a GPU: wait for the first one that shows the new gold, then look at the glow
            run(60); shot("0_warm"); run(120); shot("1_buy")
            app.gamePanel = GamePanel.NONE; run(200); shot("2_hud")
            // the market strip and the change captions finish; then an idle screen asks for no frames
            run(2500)
            var busy = 0
            repeat(20) { if (scene.hasInvalidations()) busy++; scene.render(System.nanoTime() - t0); Thread.sleep(16) }
            assertTrue(busy <= 1, "idle map still redraws ($busy/20 frames)")
            // arrival banner after the vignette
            g.journey = JourneyShow(99, 0, 1, g.state.node.biome, qafila.model.Weather.CLEAR, g.state.caravan.node, true)
            run(1900); shot("3_arrival"); run(2300)
            // a blow in an encounter
            qafila.sim.Combat.start(g.state, "raiders_small"); g.rev++; run(500)
            g.state.caravan.crew.first().health -= 10; g.hurt++; g.rev++; run(120); shot("4_blow")
        } finally { scene.close() }
    }
}
