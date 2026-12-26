package com.saudinomad.towercontrol.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.saudinomad.towercontrol.audio.MusicPlayer
import com.saudinomad.towercontrol.audio.MusicTheme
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
import com.saudinomad.towercontrol.engine.Modes
import java.time.LocalDate
import com.saudinomad.towercontrol.engine.Progression
import com.saudinomad.towercontrol.engine.SaveData
import com.saudinomad.towercontrol.engine.StageDef
import com.saudinomad.towercontrol.engine.StageResult
import com.saudinomad.towercontrol.game.GameScreen
import com.saudinomad.towercontrol.game.SessionSpec
import com.saudinomad.towercontrol.ui.screens.AboutScreen
import com.saudinomad.towercontrol.ui.screens.DailyScreen
import com.saudinomad.towercontrol.ui.screens.EndlessScreen
import com.saudinomad.towercontrol.ui.screens.HangarScreen
import com.saudinomad.towercontrol.ui.screens.LeaderboardScreen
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
    data class Results(
        val spec: SessionSpec,
        val result: StageResult,
        val newStars: Int,
        val rank: Int? = null,
        val dailyBest: Int? = null,
    ) : Screen
    data object Daily : Screen
    data object Endless : Screen
    data object Leaderboard : Screen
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

    // Music follows the app: it plays only while the app is on screen and music is switched on.
    val context = LocalContext.current
    val music = remember { MusicPlayer(context.applicationContext ?: context) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val musicOn = save.settings.music && !hooks.autopilot
    DisposableEffect(lifecycle, musicOn) {
        val obs = LifecycleEventObserver { _, ev ->
            if (ev == Lifecycle.Event.ON_RESUME && musicOn) music.start()
            if (ev == Lifecycle.Event.ON_PAUSE) music.stop()
        }
        lifecycle.addObserver(obs)
        onDispose {
            lifecycle.removeObserver(obs)
            music.stop()
        }
    }
    // Each airport has its own tune, from its stage list through the shift to the results.
    val musicAirport = when (val s = screen) {
        is Screen.Stages -> s.airportId
        is Screen.Play -> s.spec.airportId
        is Screen.Results -> s.spec.airportId
        else -> null
    }
    LaunchedEffect(musicAirport) { music.setTheme(MusicTheme.of(musicAirport)) }
    LaunchedEffect(screen is Screen.Play) {
        if (screen !is Screen.Play) {
            music.tension = 0f
            music.ducked = false
        }
    }

    fun play(stage: StageDef) {
        runCounter++
        screen = Screen.Play(SessionSpec(GameMode.CAMPAIGN, stage.airportId, stage.id, runCounter))
    }

    fun today(): String = LocalDate.now().toString()

    fun modeHome(spec: SessionSpec): Screen = when (spec.mode) {
        GameMode.CAMPAIGN -> Screen.Stages(spec.airportId)
        GameMode.ENDLESS -> Screen.Endless
        GameMode.DAILY -> Screen.Daily
    }

    fun back() {
        screen = when (val s = screen) {
            is Screen.Stages -> Screen.Airports
            is Screen.Play -> modeHome(s.spec)
            is Screen.Results -> modeHome(s.spec)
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
                onDaily = { screen = Screen.Daily },
                onEndless = { screen = Screen.Endless },
                onLeaderboard = { screen = Screen.Leaderboard },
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
                    var rank: Int? = null
                    var dailyBest: Int? = null
                    val day = s.spec.dateKey ?: today()
                    scope.launch {
                        store.update { cur ->
                            when (s.spec.mode) {
                                GameMode.CAMPAIGN -> Progression.applyResult(cur, result).also { newStars = it.second }.first
                                GameMode.ENDLESS -> Progression.recordEndless(cur, result, today()).also { rank = it.second }.first
                                GameMode.DAILY -> Progression.recordDaily(cur, result, day, LocalDate.parse(day).minusDays(1).toString())
                                    .also { dailyBest = it.dailyBest[day] }
                            }
                        }
                        screen = Screen.Results(s.spec, result, newStars, rank, dailyBest)
                    }
                },
                onQuit = ::back,
                onTension = { music.tension = it },
                onPausedChange = { music.ducked = it },
                onRestart = {
                    runCounter++
                    screen = Screen.Play(s.spec.copy(run = runCounter))
                },
            )
            is Screen.Results -> ResultsScreen(
                result = s.result,
                newStars = s.newStars,
                rank = s.rank,
                dailyBest = s.dailyBest,
                onHome = { screen = Screen.Home },
                stage = s.spec.stageId?.let { Campaign.stage(it) },
                onNext = { next -> play(next) },
                onRetry = {
                    runCounter++
                    screen = Screen.Play(s.spec.copy(run = runCounter, seed = if (s.spec.mode == GameMode.ENDLESS) System.nanoTime() else s.spec.seed))
                },
                onStages = ::back,
            )
            Screen.Hangar -> HangarScreen(save, store, onBack = ::back)
            Screen.Daily -> DailyScreen(save, today(), onBack = ::back, onPlay = {
                runCounter++
                screen = Screen.Play(SessionSpec(GameMode.DAILY, Modes.dailyStage(today()).airportId, null, runCounter, dateKey = today()))
            })
            Screen.Endless -> EndlessScreen(save, onBack = ::back, onPlay = { airportId ->
                runCounter++
                screen = Screen.Play(SessionSpec(GameMode.ENDLESS, airportId, null, runCounter, seed = System.nanoTime()))
            })
            Screen.Leaderboard -> LeaderboardScreen(save, onBack = ::back)
            Screen.Settings -> SettingsScreen(save, store, onBack = ::back, onAbout = { screen = Screen.About })
            Screen.About -> AboutScreen(onBack = ::back)
        }
    }
}
