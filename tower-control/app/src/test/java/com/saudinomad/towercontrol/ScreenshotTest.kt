package com.saudinomad.towercontrol

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.saudinomad.towercontrol.engine.AutoPilot
import com.saudinomad.towercontrol.engine.Campaign
import com.saudinomad.towercontrol.engine.GameEngine
import com.saudinomad.towercontrol.engine.GameMode
import com.saudinomad.towercontrol.engine.SessionConfig
import com.saudinomad.towercontrol.game.FieldRenderer
import com.saudinomad.towercontrol.game.FieldTransform
import com.saudinomad.towercontrol.game.RenderOptions
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.saudinomad.towercontrol.data.InMemorySaveStore
import com.saudinomad.towercontrol.engine.SaveData
import com.saudinomad.towercontrol.engine.Settings
import com.saudinomad.towercontrol.ui.TestHooks
import com.saudinomad.towercontrol.ui.TowerApp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders key screens to PNG (build/screenshots) so the layout can be reviewed without a
 * device. Not a pixel-diff test: it only fails if rendering crashes.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String) {
        val dir = File(System.getProperty("screenshotDir") ?: "build/screenshots").apply { mkdirs() }
        rule.runOnUiThread {
            val root = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            root.draw(android.graphics.Canvas(bmp))
            File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun start(lang: String, save: SaveData = SaveData()) {
        val store = InMemorySaveStore(save.copy(settings = Settings(language = lang)))
        rule.setContent { TowerApp(store, TestHooks(autopilot = true, timeScale = 1.0)) }
    }

    @Test
    fun menus() {
        start("en")
        rule.mainClock.advanceTimeBy(500)
        shot("home_en")
        rule.onNodeWithText("Campaign").performClick()
        rule.mainClock.advanceTimeBy(300)
        shot("airports_en")
    }

    @Test
    fun menusArabic() {
        start("ar")
        rule.mainClock.advanceTimeBy(500)
        shot("home_ar")
        rule.onNodeWithText("الحملة").performClick()
        rule.mainClock.advanceTimeBy(300)
        shot("airports_ar")
    }

    @Test
    fun fieldTutorial() = field("madinah_1", 14.0)

    @Test
    fun fieldBusy() = field("madinah_5", 70.0)

    @Test
    fun hudArabicAndEnglish() {
        val ui = com.saudinomad.towercontrol.game.GameUiState().apply {
            score = 4825; combo = 9; strikes = 2; movements = 12; fast = true
            wind = com.saudinomad.towercontrol.engine.Wind(340.0, 12.0)
            pendingWind = com.saudinomad.towercontrol.engine.Wind(150.0, 14.0)
        }
        rule.setContent {
            androidx.compose.foundation.layout.Column {
                for (l in listOf("ar", "en")) com.saudinomad.towercontrol.ui.ProvideLanguage(l) {
                    com.saudinomad.towercontrol.ui.theme.TowerTheme { com.saudinomad.towercontrol.game.Hud(ui, 14) {} }
                }
            }
        }
        shot("hud")
    }

    @Test
    fun hangarArabic() {
        val stars = (1..5).associate { "madinah_$it" to com.saudinomad.towercontrol.engine.StageRecord(stars = 7, done = true) }
        rule.setContent {
            com.saudinomad.towercontrol.ui.ProvideLanguage("ar") {
                com.saudinomad.towercontrol.ui.theme.TowerTheme {
                    com.saudinomad.towercontrol.ui.screens.HangarScreen(SaveData(stages = stars), InMemorySaveStore()) {}
                }
            }
        }
        rule.onNodeWithText("طائرة عملاقة").performScrollTo()
        shot("hangar_ar")
    }

    /** Unfolded inner screen, folded cover screen and landscape tablet. */
    @Test
    fun fieldOnFoldables() {
        field("jeddah_4", 75.0, w = 1768, h = 1930, tag = "_unfolded")
        field("taif_3", 75.0, w = 904, h = 2100, tag = "_cover")
        field("riyadh_3", 75.0, w = 2200, h = 1500, tag = "_landscape")
    }

    @Test
    @Config(qualifiers = "w673dp-h841dp-xhdpi")
    fun menusUnfolded() {
        val save = SaveData(stages = (1..5).associate { "madinah_$it" to com.saudinomad.towercontrol.engine.StageRecord(stars = 3, done = true) })
        rule.setContent {
            com.saudinomad.towercontrol.ui.ProvideLanguage("ar") {
                com.saudinomad.towercontrol.ui.theme.TowerTheme { com.saudinomad.towercontrol.ui.screens.AirportsScreen(save, {}) {} }
            }
        }
        shot("airports_unfolded")
    }

    @Test
    @Config(qualifiers = "w344dp-h882dp-xhdpi")
    fun hudOnCoverScreen() {
        val ui = com.saudinomad.towercontrol.game.GameUiState().apply { score = 14825; combo = 9; strikes = 2; movements = 12; wind = com.saudinomad.towercontrol.engine.Wind(340.0, 12.0) }
        rule.setContent {
            com.saudinomad.towercontrol.ui.ProvideLanguage("ar") {
                com.saudinomad.towercontrol.ui.theme.TowerTheme { com.saudinomad.towercontrol.game.Hud(ui, 14) {} }
            }
        }
        shot("hud_cover")
    }

    @Test
    fun settingsArabic() {
        rule.setContent {
            com.saudinomad.towercontrol.ui.ProvideLanguage("ar") {
                com.saudinomad.towercontrol.ui.theme.TowerTheme {
                    com.saudinomad.towercontrol.ui.screens.SettingsScreen(SaveData(settings = Settings("ar")), InMemorySaveStore(), {}) {}
                }
            }
        }
        shot("settings_ar")
    }

    @Test
    fun fieldOtherAirports() {
        for (id in listOf("taif_3", "abha_3", "jeddah_4", "dammam_4", "riyadh_3")) field(id, 75.0)
    }

    /** Steps the engine with the bot, then draws one frame with the real renderer. */
    private fun field(stageId: String, seconds: Double, w: Int = 1080, h: Int = 2130, tag: String = "") {
        val stage = Campaign.stage(stageId)!!
        val e = GameEngine(SessionConfig(GameMode.CAMPAIGN, Campaign.airport(stage.airportId), stage))
        val t = FieldTransform().apply { update(w.toFloat(), h.toFloat()) }
        t.applyTo(e)
        val bot = AutoPilot(e)
        repeat((seconds * 60).toInt()) {
            e.step()
            bot.update()
        }
        // Advance to a moment when an arrival is being announced, to show the entry arrow.
        var guard = 0
        while (e.incomingClass == null && guard++ < 1200) {
            e.step()
            bot.update()
        }
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val density = Density(2.625f)
        val renderer = FieldRenderer(TextMeasurer(createFontFamilyResolver(ctx), density, LayoutDirection.Ltr), density)
        // Show a path being drawn: route the first airborne aircraft toward the runway.
        val a = e.aircraft.firstOrNull { it.active && it.airborne }
        if (a != null) {
            e.beginDraw(a.slot)
            val rw = e.airport.runways[0]
            for (k in 1..30) e.extendDraw(a.x + (rw.ax - a.x) * k / 30.0, a.y + (rw.ay + 60 - a.y) * k / 30.0)
        }
        val img = ImageBitmap(w, h)
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(img), Size(w.toFloat(), h.toFloat())) {
            renderer.popup(250, 520.0, 1080.0, e.time.toFloat() - 0.5f)
            renderer.draw(this, e, t, 0f, e.time.toFloat(), RenderOptions())
        }
        val dir = File(System.getProperty("screenshotDir") ?: "build/screenshots").apply { mkdirs() }
        File(dir, "field_$stageId$tag.png").outputStream().use { img.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
