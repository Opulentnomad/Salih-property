package qafila.app

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.Bitmap
import qafila.model.Difficulty
import qafila.sim.Action
import qafila.sim.Engine
import kotlin.test.*

/** The season object is mutated in place, so every screen part must redraw after an action, not be skipped. */
class RefreshTest {
    @Test
    fun marketShowsAPurchaseStraightAway() {
        val app = AppState(ShotPlatform())
        app.profile.onboardingDone = true
        app.updateSettings { it.copy(showTips = false, reducedMotion = true) }
        app.startRun(app.createState(app.newConfig("FEEL", Difficulty.EASY, "peddler", emptyList())), 1)
        app.gamePanel = GamePanel.MARKET
        val g = app.session!!
        val scene = ImageComposeScene(1280, 800, Density(1f)) { QafilaApp(app) }
        try {
            var clock = 0L
            fun settle(): Bitmap {
                repeat(20) { clock += 100_000_000L; scene.render(clock); Thread.sleep(100) } // outlasts the change captions
                return Bitmap.makeFromImage(scene.render(clock))
            }
            fun differs(a: Bitmap, b: Bitmap, xs: IntRange, ys: IntRange) = xs.any { x -> ys.any { y -> a.getColor(x, y) != b.getColor(x, y) } }
            val before = settle()
            val good = Engine.market(g.state)!!.goods.sortedBy { qafila.content.Content.db.good(it.good).category.ordinal }.first { Engine.maxBuy(g.state, it.good) > 5 }.good
            assertTrue(g.act(Action.Buy(good, 5)))
            val after = settle()
            assertTrue(differs(before, after, 40..290, 160..220), "gold and load panel did not refresh")
            assertTrue(differs(before, after, 640..1230, 180..300), "the goods rows did not refresh")
        } finally { scene.close() }
    }
}
