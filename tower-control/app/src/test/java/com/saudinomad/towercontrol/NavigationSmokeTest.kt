package com.saudinomad.towercontrol

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.saudinomad.towercontrol.data.InMemorySaveStore
import com.saudinomad.towercontrol.engine.AircraftClass
import com.saudinomad.towercontrol.engine.Phase
import com.saudinomad.towercontrol.engine.SaveData
import com.saudinomad.towercontrol.engine.Settings
import com.saudinomad.towercontrol.engine.StageDef
import com.saudinomad.towercontrol.ui.TestHooks
import com.saudinomad.towercontrol.ui.TowerApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Home -> campaign -> Madinah -> stage 1 -> (bot plays a short stage) -> results. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class NavigationSmokeTest {
    @get:Rule
    val rule = createComposeRule()

    private fun shortStage(s: StageDef) = StageDef(
        id = s.id, airportId = s.airportId, number = s.number, seed = s.seed,
        phases = listOf(Phase(2, 3.0, 2)), classWeights = mapOf(AircraftClass.JET to 1),
        wind = s.wind, goal = 1, scoreTarget = 50, speedFactor = 1.0, fuelFactor = 1.5,
    )

    private fun launch(language: String, autopilot: Boolean = true, timeScale: Double = 8.0): InMemorySaveStore {
        val store = InMemorySaveStore(SaveData(settings = Settings(language = language)))
        rule.setContent {
            TowerApp(store, TestHooks(stageTransform = ::shortStage, autopilot = autopilot, timeScale = timeScale))
        }
        return store
    }

    @Test
    fun homeToStageToResultsInEnglish() {
        val store = launch("en")
        rule.onNodeWithText("Campaign").performClick()
        rule.onNodeWithText("Madinah").performClick()
        rule.onNodeWithTag("stage_madinah_1").performClick()
        rule.onNodeWithTag("game").assertIsDisplayed()
        rule.waitUntil(timeoutMillis = 120_000) { rule.onAllNodesWithTagExists("results") }
        rule.onNodeWithText("Shift complete").assertIsDisplayed()
        rule.onNodeWithTag("btn_next").performScrollTo().assertIsDisplayed()
        val rec = store.current.stages.getValue("madinah_1")
        assertTrue(rec.done)
        assertEquals(0b111, rec.stars)
        // Next stage is now unlocked and playable.
        rule.onNodeWithTag("btn_next").performClick()
        rule.onNodeWithTag("game").assertIsDisplayed()
    }

    @Test
    fun dailyChallengeRecordsBestAndStreak() {
        val store = launch("en")
        rule.onNodeWithText("Daily challenge").performClick()
        rule.onNodeWithTag("play_daily").performClick()
        rule.waitUntil(timeoutMillis = 120_000) { rule.onAllNodesWithTagExists("results") }
        rule.onNodeWithText("Daily challenge finished").assertIsDisplayed()
        assertEquals(1, store.current.dailyStreak)
        assertEquals(1, store.current.dailyBest.size)
    }

    @Test
    fun arabicUiShowsArabicStrings() {
        launch("ar")
        rule.onNodeWithText("الحملة").performClick()
        rule.onNodeWithText("المدينة المنورة").assertIsDisplayed()
    }
}

private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTagExists(tag: String): Boolean =
    onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
