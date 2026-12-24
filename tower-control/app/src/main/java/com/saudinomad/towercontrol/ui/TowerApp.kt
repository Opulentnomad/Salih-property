package com.saudinomad.towercontrol.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.saudinomad.towercontrol.data.SaveStore
import com.saudinomad.towercontrol.engine.Campaign
import com.saudinomad.towercontrol.engine.GameMode
import com.saudinomad.towercontrol.engine.Progression
import com.saudinomad.towercontrol.engine.SaveData
import com.saudinomad.towercontrol.engine.StageDef
import com.saudinomad.towercontrol.engine.StageResult
import com.saudinomad.towercontrol.game.GameScreen
import com.saudinomad.towercontrol.game.SessionSpec
import com.saudinomad.towercontrol.ui.screens.AboutScreen
import com.saudinomad.towercontrol.ui.screens.HangarScreen
import com.saudinomad.towercontrol.ui.screens.AirportsScreen
import com.saudinomad.towercontrol.ui.screens.HomeScreen
import com.saudinomad.towercontrol.ui.screens.ResultsScreen
import com.saudinomad.towercontrol.ui.screens.SettingsScreen
import com.saudinomad.towercontrol.ui.screens.StagesScreen
import com.saudinomad.towercontrol.ui.theme.Tc
import com.saudinomad.towercontrol.ui.theme.TowerTheme
import kotlinx.coroutines.launch

/** Hooks used only by UI tests (shorter stages, bot play, faster clock). */
data class TestHooks(
    val stageTransform: (StageDef) -> StageDef = { it },
    val autopilot: Boolean = false,
    val timeScale: Double = 1.0,
)

sealed interface Screen {
    data object Home : Screen
    data object Airports : Screen
    data class Stages(val airportId: String) : Screen
    data class Play(val spec: SessionSpec) : Screen
    data class Results(val spec: SessionSpec, val result: StageResult, val newStars: Int) : Screen
    data object Hangar : Screen
    data object Settings : Screen
    data object About : Screen
}

@Composable
fun TowerApp(store: SaveStore, hooks: TestHooks = TestHooks()) {
    val saveOrNull by store.data.collectAsState(initial = null)
    val save = saveOrNull
    if (save == null) {
        Box(Modifier.fillMaxSize().background(Tc.Navy))
        return
    }
    val language = save.settings.language.ifEmpty { defaultLanguage() }
    ProvideLanguage(language) {
        TowerTheme {
            AppNavigation(save, store, hooks)
        }
    }
}

@Composable
private fun AppNavigation(save: SaveData, store: SaveStore, hooks: TestHooks) {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    val scope = rememberCoroutineScope()
    var runCounter by remember { mutableIntStateOf(0) }

    fun play(stage: StageDef) {
        runCounter++
        screen = Screen.Play(SessionSpec(GameMode.CAMPAIGN, stage.airportId, stage.id, runCounter))
    }

    fun back() {
        screen = when (val s = screen) {
            is Screen.Stages -> Screen.Airports
            is Screen.Play -> Screen.Stages(s.spec.airportId)
            is Screen.Results -> Screen.Stages(s.spec.airportId)
            Screen.About -> Screen.Settings
            else -> Screen.Home
        }
    }

    BackHandler(enabled = screen != Screen.Home && screen !is Screen.Play) { back() }

    Box(Modifier.fillMaxSize().background(Tc.Navy)) {
        when (val s = screen) {
            Screen.Home -> HomeScreen(
                save = save,
                onCampaign = { screen = Screen.Airports },
                onHangar = { screen = Screen.Hangar },
                onSettings = { screen = Screen.Settings },
                onAbout = { screen = Screen.About },
            )
            Screen.Airports -> AirportsScreen(save, onBack = ::back, onAirport = { screen = Screen.Stages(it) })
            is Screen.Stages -> StagesScreen(save, s.airportId, onBack = ::back, onStage = { play(it) })
            is Screen.Play -> GameScreen(
                spec = s.spec,
                save = save,
                hooks = hooks,
                onFinished = { result ->
                    var newStars = 0
                    scope.launch {
                        store.update { cur ->
                            val (next, earned) = Progression.applyResult(cur, result)
                            newStars = earned
                            next
                        }
                        screen = Screen.Results(s.spec, result, newStars)
                    }
                },
                onQuit = ::back,
                onRestart = {
                    runCounter++
                    screen = Screen.Play(s.spec.copy(run = runCounter))
                },
            )
            is Screen.Results -> ResultsScreen(
                result = s.result,
                newStars = s.newStars,
                stage = s.spec.stageId?.let { Campaign.stage(it) },
                onNext = { next -> play(next) },
                onRetry = {
                    runCounter++
                    screen = Screen.Play(s.spec.copy(run = runCounter))
                },
                onStages = ::back,
            )
            Screen.Hangar -> HangarScreen(save, store, onBack = ::back)
            Screen.Settings -> SettingsScreen(save, store, onBack = ::back, onAbout = { screen = Screen.About })
            Screen.About -> AboutScreen(onBack = ::back)
        }
    }
}
