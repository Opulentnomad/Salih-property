package com.saudinomad.towercontrol.game

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.systemGestureExclusion
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.saudinomad.towercontrol.R
import com.saudinomad.towercontrol.audio.Sfx
import com.saudinomad.towercontrol.audio.SoundSynth
import com.saudinomad.towercontrol.engine.AutoPilot
import com.saudinomad.towercontrol.engine.Balance
import com.saudinomad.towercontrol.engine.Campaign
import com.saudinomad.towercontrol.engine.GameEngine
import com.saudinomad.towercontrol.engine.GameEvent
import com.saudinomad.towercontrol.engine.GameMode
import com.saudinomad.towercontrol.engine.GoAroundReason
import com.saudinomad.towercontrol.engine.Modes
import com.saudinomad.towercontrol.engine.PathKind
import com.saudinomad.towercontrol.engine.PathReason
import com.saudinomad.towercontrol.engine.SaveData
import com.saudinomad.towercontrol.engine.SessionConfig
import com.saudinomad.towercontrol.engine.StageResult
import com.saudinomad.towercontrol.engine.StrikeCause
import com.saudinomad.towercontrol.engine.Verdict
import com.saudinomad.towercontrol.engine.Wind
import com.saudinomad.towercontrol.engine.WarningKind
import com.saudinomad.towercontrol.ui.TestHooks
import com.saudinomad.towercontrol.ui.components.ButtonKind
import com.saudinomad.towercontrol.ui.components.Panel
import com.saudinomad.towercontrol.ui.components.TcButton
import com.saudinomad.towercontrol.ui.iso
import com.saudinomad.towercontrol.ui.num
import com.saudinomad.towercontrol.ui.reasonText
import com.saudinomad.towercontrol.ui.theme.Tc
import com.saudinomad.towercontrol.ui.windText
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale
import kotlin.math.min

/** What to play. [run] changes on restart so a fresh engine is created. */
data class SessionSpec(
    val mode: GameMode,
    val airportId: String,
    val stageId: String?,
    val run: Int,
    /** Endless: per-run traffic seed. */
    val seed: Long = 0,
    /** Daily: the local date key, e.g. "2026-12-24". */
    val dateKey: String? = null,
)

enum class BannerTone { INFO, GOOD, WARN, BAD }

/** HUD values mirrored from the engine; only changed values trigger recomposition. */
@Stable
class GameUiState {
    var score by mutableIntStateOf(0)
    var combo by mutableIntStateOf(0)
    var strikes by mutableIntStateOf(0)
    var movements by mutableIntStateOf(0)
    var wind by mutableStateOf(Wind(0.0, 0.0))
    var pendingWind by mutableStateOf<Wind?>(null)
    var banner by mutableStateOf<String?>(null)
    var bannerTone by mutableStateOf(BannerTone.INFO)
    var bannerSerial by mutableIntStateOf(0)
    var verdictText by mutableStateOf<String?>(null)
    var verdictStatus by mutableStateOf(Verdict.VALID)
    /** Double speed, chosen by the player for quiet moments. */
    var fast by mutableStateOf(false)
    var tutorialStep by mutableIntStateOf(-1)
    var ending by mutableStateOf<Int?>(null)
    var alpha by mutableFloatStateOf(0f)
    /** Last verdict shown (plain field: not observed). */
    var verdictKey = -1

    fun sync(e: GameEngine) {
        if (score != e.score) score = e.score
        if (combo != e.combo) combo = e.combo
        if (strikes != e.strikes.size) strikes = e.strikes.size
        if (movements != e.movements) movements = e.movements
        if (wind != e.wind) wind = e.wind
        if (pendingWind != e.pendingWind) pendingWind = e.pendingWind
        if (tutorialStep != e.tutorialStep) tutorialStep = e.tutorialStep
    }

    fun show(text: String, tone: BannerTone) {
        banner = text
        bannerTone = tone
        bannerSerial++
    }
}

@Composable
fun GameScreen(
    spec: SessionSpec,
    save: SaveData,
    hooks: TestHooks,
    onFinished: (StageResult) -> Unit,
    onQuit: () -> Unit,
    onRestart: () -> Unit,
    onTension: (Float) -> Unit = {},
    onPausedChange: (Boolean) -> Unit = {},
) {
    val airport = remember(spec) { Campaign.airport(spec.airportId) }
    val stage = remember(spec) {
        hooks.stageTransform(
            when (spec.mode) {
                GameMode.CAMPAIGN -> Campaign.stage(spec.stageId!!)!!.let { if (save.settings.relaxed) Modes.relaxed(it) else it }
                GameMode.ENDLESS -> Modes.endlessStage(spec.airportId, spec.seed)
                GameMode.DAILY -> Modes.dailyStage(spec.dateKey!!)
            },
        )
    }
    val engine = remember(spec) { GameEngine(SessionConfig(spec.mode, airport, stage, save.upgrades)) }
    val bot = remember(engine) { if (hooks.autopilot) AutoPilot(engine) else null }
    val ui = remember(engine) { GameUiState() }
    val transform = remember { FieldTransform() }
    val opts = remember { RenderOptions() }
    opts.reduceFlashing = save.settings.reduceFlashing
    val measurer = rememberTextMeasurer(cacheSize = 64)
    val density = LocalDensity.current
    val renderer = remember(measurer, density) { FieldRenderer(measurer, density) }
    val frame = remember { mutableLongStateOf(0L) }
    var paused by remember(engine) { mutableStateOf(false) }
    LaunchedEffect(paused) { onPausedChange(paused) }
    val res: Resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val sound = remember { SoundSynth() }
    DisposableEffect(Unit) { onDispose { sound.release() } }
    val soundOn = save.settings.sound
    val hapticsOn = save.settings.haptics
    val ghostBot = remember(engine) { AutoPilot(engine) }

    fun sfx(s: Sfx) {
        if (soundOn) sound.play(s)
    }

    fun buzz(type: HapticFeedbackType) {
        if (hapticsOn) haptics.performHapticFeedback(type)
    }

    // Pause when the app loses focus or goes to the background.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, engine) {
        val obs = LifecycleEventObserver { _, ev ->
            if (ev == Lifecycle.Event.ON_PAUSE || ev == Lifecycle.Event.ON_STOP) paused = true
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    val windowInfo = LocalWindowInfo.current
    LaunchedEffect(windowInfo, engine) {
        snapshotFlow { windowInfo.isWindowFocused }.collect { focused -> if (!focused && !hooks.autopilot) paused = true }
    }
    BackHandler(enabled = !paused) { paused = true }
    ImmersiveMode()

    // Fixed-timestep loop: 60 Hz simulation independent of the display refresh rate.
    LaunchedEffect(engine, paused) {
        if (paused) {
            engine.cancelDraw()
            return@LaunchedEffect
        }
        var last = -1L
        var acc = 0.0
        val events = ArrayList<GameEvent>()
        val maxSteps = (8 * hooks.timeScale).toInt().coerceAtLeast(16)
        var ghostTimer = 0
        while (isActive) {
            withFrameNanos { now ->
                // Screen size changed mid-game (foldable opened or closed): adapt, and pause to let the player look.
                if (transform.applyTo(engine) && engine.tick > 0 && !hooks.autopilot) paused = true
                if (last < 0) last = now
                // Clamp long frames (resume, hiccups) so traffic never jumps.
                val dt = min((now - last) / 1e9, 0.1) * hooks.timeScale * if (ui.fast) 2.0 else 1.0
                last = now
                acc += dt
                var steps = 0
                while (acc >= Balance.DT && steps < maxSteps) {
                    engine.step()
                    bot?.update()
                    acc -= Balance.DT
                    steps++
                }
                if (acc >= Balance.DT) acc = 0.0
                ui.alpha = (acc / Balance.DT).toFloat()
                engine.drainEvents(events)
                for (ev in events) {
                    handleEvent(ev, ui, res, ::sfx, ::buzz)
                    when (ev) {
                        is GameEvent.Landed -> renderer.popup(ev.points, ev.x, ev.y, engine.time.toFloat())
                        is GameEvent.Departed -> renderer.popup(ev.points, ev.x, ev.y, engine.time.toFloat())
                        // Trouble always drops back to normal speed so the player has time to react.
                        is GameEvent.Warning, is GameEvent.Strike, is GameEvent.Emergency, is GameEvent.GoAround -> ui.fast = false
                        else -> Unit
                    }
                }
                onTension(((engine.activeCount - 2) / 5f).coerceIn(0f, 1f))
                events.clear()
                ui.sync(engine)
                updateVerdictText(engine, ui, res)
                // Tutorial ghost path for the first aircraft.
                if (engine.tutorialStep == 0 && ghostTimer-- <= 0) {
                    ghostTimer = 30
                    val first = engine.aircraft.firstOrNull { it.active && it.airborne && it.pathKind == PathKind.NONE }
                    renderer.ghostVisible = first != null && first.inside && ghostBot.planLanding(first, assign = false, out = renderer.ghost)
                } else if (engine.tutorialStep != 0) {
                    renderer.ghostVisible = false
                }
                frame.longValue = now
            }
            if (engine.complete || engine.gameOver) {
                ui.ending = when {
                    spec.mode == GameMode.ENDLESS -> R.string.result_endless_over
                    engine.gameOver -> R.string.result_game_over
                    spec.mode == GameMode.DAILY -> R.string.result_daily_done
                    engine.result().completed -> R.string.result_complete
                    else -> R.string.result_goal_missed
                }
                delay(1400)
                onFinished(engine.result())
                break
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Tc.NavyDeep).testTag("game")) {
        Column(Modifier.fillMaxSize()) {
            Hud(ui, goal = if (spec.mode == GameMode.ENDLESS) null else stage.goal, onPause = { paused = true })
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        // Drags near the side edges draw paths instead of triggering the Back gesture.
                        .systemGestureExclusion()
                        .onSizeChanged { transform.update(it.width.toFloat(), it.height.toFloat()) }
                        .pointerInput(engine) {
                            val pickRadiusPx = 48.dp.toPx()
                            val offsetPx = 30.dp.toPx()
                            val rampPx = 40.dp.toPx()
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (paused || engine.complete || engine.gameOver) return@awaitEachGesture
                                val slot = engine.pick(
                                    transform.wx(down.position.x), transform.wy(down.position.y),
                                    (pickRadiusPx / transform.scale).toDouble(),
                                )
                                if (slot < 0 || !engine.beginDraw(slot)) return@awaitEachGesture
                                down.consume()
                                sfx(Sfx.SELECT)
                                buzz(HapticFeedbackType.TextHandleMove)
                                var travelled = 0f
                                var lastPos = down.position
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    travelled += (change.position - lastPos).getDistance()
                                    lastPos = change.position
                                    // Draw slightly above the fingertip so the finger never hides the path.
                                    val lift = min(travelled / rampPx, 1f) * offsetPx
                                    engine.extendDraw(transform.wx(change.position.x), transform.wy(change.position.y - lift))
                                    change.consume()
                                    if (engine.drawingSlot < 0) break
                                }
                                val a = engine.aircraft[slot]
                                val kind = engine.verdict.kind
                                val result = engine.commitDraw()
                                when (result) {
                                    Verdict.VALID, Verdict.MARGINAL -> {
                                        when (kind) {
                                            PathKind.LAND_RUNWAY -> {
                                                val rw = engine.airport.runways[a.targetRunway]
                                                ui.show(res.getString(R.string.radio_cleared_land, iso(a.callsign), rw.name(a.targetEnd)), BannerTone.GOOD)
                                                sfx(Sfx.CLEARED)
                                            }
                                            PathKind.LAND_PAD -> {
                                                ui.show(res.getString(R.string.radio_cleared_pad, iso(a.callsign)), BannerTone.GOOD)
                                                sfx(Sfx.CLEARED)
                                            }
                                            PathKind.DEPART -> {
                                                val ex = engine.airport.exits.getOrNull(a.exitIndex)?.label ?: ""
                                                ui.show(res.getString(R.string.radio_cleared_depart, iso(a.callsign), ex), BannerTone.GOOD)
                                                sfx(Sfx.CLEARED)
                                            }
                                            else -> sfx(Sfx.SELECT)
                                        }
                                    }
                                    Verdict.INVALID -> {
                                        sfx(Sfx.INVALID)
                                        buzz(HapticFeedbackType.LongPress)
                                    }
                                    null -> Unit
                                }
                                ui.verdictText = null
                            }
                        },
                ) {
                    frame.longValue // read so every frame redraws
                    renderer.draw(this, engine, transform, ui.alpha, engine.time.toFloat(), opts)
                }
                VerdictChip(ui, Modifier.align(Alignment.TopCenter).padding(top = 8.dp))
                Column(
                    Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TutorialCard(ui.tutorialStep)
                    RadioBanner(ui)
                }
            }
        }
        val ending = ui.ending
        if (ending != null) {
            Box(Modifier.fillMaxSize().background(Tc.NavyDeep.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                Text(stringResource(ending), style = MaterialTheme.typography.headlineSmall, color = Tc.Gold, textAlign = TextAlign.Center)
            }
        }
        if (paused && ending == null) {
            PauseOverlay(
                onResume = { paused = false },
                onRestart = onRestart,
                // Endless/daily: ending the shift records the score.
                onQuit = if (spec.mode == GameMode.CAMPAIGN) onQuit else ({ onFinished(engine.result()) }),
                quitLabel = if (spec.mode == GameMode.CAMPAIGN) R.string.pause_quit else R.string.pause_end,
            )
        }
    }
}

private fun handleEvent(
    ev: GameEvent,
    ui: GameUiState,
    res: Resources,
    sfx: (Sfx) -> Unit,
    buzz: (HapticFeedbackType) -> Unit,
) {
    when (ev) {
        is GameEvent.Spawned -> sfx(Sfx.RADIO)
        is GameEvent.Landed -> {
            sfx(Sfx.THUD)
            buzz(HapticFeedbackType.TextHandleMove)
            if (ev.priorityBonus > 0) {
                ui.show(res.getString(R.string.radio_priority, num(ev.priorityBonus)), BannerTone.GOOD)
            } else {
                ui.show(res.getString(R.string.radio_landed, iso(ev.callsign), num(ev.points)), BannerTone.GOOD)
            }
        }
        is GameEvent.Departed -> {
            sfx(Sfx.CHIME)
            buzz(HapticFeedbackType.TextHandleMove)
            ui.show(res.getString(R.string.radio_departed, iso(ev.callsign), num(ev.points)), BannerTone.GOOD)
        }
        is GameEvent.Strike -> {
            sfx(Sfx.STRIKE)
            buzz(HapticFeedbackType.LongPress)
            val id = when (ev.record.cause) {
                StrikeCause.SEPARATION -> R.string.radio_strike_separation
                StrikeCause.FUEL -> R.string.radio_strike_fuel
                StrikeCause.OCCUPIED_RUNWAY -> R.string.radio_strike_runway
            }
            val text = res.getString(id, iso(ev.record.callsign))
            val extra = if (ev.strikes == Balance.MAX_STRIKES_TOLERATED) "\n" + res.getString(R.string.radio_last_strike) else ""
            ui.show(text + extra, BannerTone.BAD)
        }
        is GameEvent.Warning -> {
            sfx(Sfx.WARNING)
            buzz(HapticFeedbackType.LongPress)
            val id = when (ev.kind) {
                WarningKind.SEPARATION -> R.string.radio_traffic
                WarningKind.FUEL -> R.string.radio_fuel_low
                WarningKind.RUNWAY -> R.string.radio_runway_warn
            }
            ui.show(res.getString(id, iso(ev.callsign)), BannerTone.WARN)
        }
        is GameEvent.GoAround -> {
            sfx(Sfx.WARNING)
            val id = when (ev.reason) {
                GoAroundReason.RUNWAY_OCCUPIED -> R.string.radio_go_around_occupied
                GoAroundReason.UNSTABLE -> R.string.radio_go_around_unstable
                GoAroundReason.CLOSED -> R.string.radio_go_around_closed
            }
            ui.show(res.getString(id, iso(ev.callsign)), BannerTone.WARN)
        }
        is GameEvent.Emergency -> {
            sfx(Sfx.EMERGENCY)
            ui.show(res.getString(R.string.radio_emergency, iso(ev.callsign)), BannerTone.BAD)
        }
        is GameEvent.WindShiftNotice -> {
            sfx(Sfx.RADIO)
            ui.show(res.getString(R.string.radio_wind_notice, num(ev.inSec), windText(ev.wind)), BannerTone.WARN)
        }
        is GameEvent.WindShifted -> ui.show(res.getString(R.string.radio_wind_now, windText(ev.wind)), BannerTone.INFO)
        is GameEvent.ClosureNotice -> {
            sfx(Sfx.RADIO)
            ui.show(res.getString(R.string.radio_closure_notice, ev.runway, num(ev.inSec)), BannerTone.WARN)
        }
        is GameEvent.RunwayClosed -> ui.show(res.getString(R.string.radio_closed, ev.runway), BannerTone.WARN)
        is GameEvent.RunwayReopened -> ui.show(res.getString(R.string.radio_reopened, ev.runway), BannerTone.INFO)
        is GameEvent.Cancelled -> ui.show(res.getString(R.string.radio_cancelled, iso(ev.callsign)), BannerTone.WARN)
        is GameEvent.TutorialStep, GameEvent.StageComplete, GameEvent.GameOver -> Unit
    }
}

private fun updateVerdictText(e: GameEngine, ui: GameUiState, res: Resources) {
    if (e.drawingSlot < 0 || e.drawPath.count < 3) {
        if (ui.verdictText != null) ui.verdictText = null
        ui.verdictKey = -1
        return
    }
    val v = e.verdict
    val key = v.status.ordinal * 10000 + v.reason.ordinal * 100 + v.kind.ordinal * 10 + v.end
    if (key == ui.verdictKey && ui.verdictText != null) return
    ui.verdictKey = key
    val a = e.aircraft[e.drawingSlot]
    ui.verdictStatus = v.status
    ui.verdictText = when {
        v.status == Verdict.VALID && v.kind == PathKind.LAND_RUNWAY -> res.getString(R.string.verdict_ok_land, e.airport.runways[v.runway].name(v.end))
        v.status == Verdict.VALID && v.kind == PathKind.LAND_PAD -> res.getString(R.string.verdict_ok_pad)
        v.status == Verdict.VALID && v.kind == PathKind.DEPART -> res.getString(R.string.verdict_ok_depart, e.airport.runways.getOrNull(v.runway)?.name(v.end) ?: "")
        v.status == Verdict.VALID -> res.getString(R.string.verdict_vector)
        v.reason == PathReason.DEPART_TO_EXIT -> res.getString(R.string.reason_depart_to_exit, e.airport.exits.getOrNull(a.exitIndex)?.label ?: "")
        else -> res.getString(reasonText(v.reason))
    }
}

/** Hides the system bars while a shift is being played, so the radar gets the whole screen. */
@Composable
private fun ImmersiveMode() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { controller.show(WindowInsetsCompat.Type.systemBars()) }
    }
}

// --- HUD --------------------------------------------------------------------------------

@Composable
internal fun Hud(ui: GameUiState, goal: Int?, onPause: () -> Unit) = BoxWithConstraints(Modifier.fillMaxWidth().background(Tc.Navy), contentAlignment = Alignment.Center) {
    // Narrow screens (foldable cover screens, small phones) get smaller figures instead of cut-off ones.
    val compact = maxWidth < 390.dp
    Row(
        Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
    ) {
        HudButton(stringResource(R.string.cd_pause), "pause", active = false, onClick = onPause) {
            Canvas(Modifier.size(18.dp)) {
                val w = size.width
                drawRect(Tc.Text, Offset(w * 0.15f, 0f), androidx.compose.ui.geometry.Size(w * 0.24f, size.height))
                drawRect(Tc.Text, Offset(w * 0.61f, 0f), androidx.compose.ui.geometry.Size(w * 0.24f, size.height))
            }
        }
        HudButton(stringResource(R.string.cd_fast), "fast", active = ui.fast, onClick = { ui.fast = !ui.fast }) {
            Text("×2", color = if (ui.fast) Tc.Navy else Tc.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        HudItem(stringResource(R.string.hud_score), num(ui.score), Modifier.weight(1.15f), compact) {
            if (ui.combo >= 2) {
                val mult = 1.0 + Balance.COMBO_STEP * min(ui.combo, Balance.COMBO_MAX_STEPS)
                Text(
                    stringResource(R.string.hud_combo, String.format(Locale.US, "%.2f", mult).trimEnd('0').trimEnd('.')),
                    color = Tc.Gold, fontSize = 11.sp, maxLines = 1,
                )
            }
        }
        HudItem(
            stringResource(R.string.hud_goal),
            if (goal != null) num(ui.movements) + "/" + num(goal) else num(ui.movements),
            Modifier.weight(1f),
            compact,
        )
        StrikePips(ui.strikes, Modifier.weight(1f), compact)
        WindIndicator(ui.wind, ui.pendingWind, Modifier, compact)
    }
}

@Composable
private fun HudButton(desc: String, tag: String, active: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) Tc.Gold else Tc.Panel)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = desc }
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun HudItem(label: String, value: String, modifier: Modifier, compact: Boolean, extra: @Composable () -> Unit = {}) {
    Column(modifier) {
        Text(label, color = Tc.Muted, fontSize = if (compact) 10.sp else 11.sp, maxLines = 1)
        Text(value, color = Tc.Text, fontSize = if (compact) 15.sp else 18.sp, fontWeight = FontWeight.Bold, fontFamily = Tc.Mono, maxLines = 1)
        extra()
    }
}

@Composable
private fun StrikePips(strikes: Int, modifier: Modifier, compact: Boolean) {
    val desc = stringResource(R.string.cd_strikes, num(strikes), num(Balance.MAX_STRIKES_TOLERATED))
    Column(modifier.semantics(mergeDescendants = true) { contentDescription = desc }) {
        Text(stringResource(R.string.hud_strikes), color = Tc.Muted, fontSize = if (compact) 10.sp else 11.sp, maxLines = 1)
        Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp), modifier = Modifier.padding(top = 4.dp)) {
            for (i in 0 until Balance.MAX_STRIKES_TOLERATED) {
                val hit = i < strikes
                Canvas(Modifier.size(if (compact) 12.dp else 14.dp)) {
                    if (hit) {
                        drawCircle(Tc.Red)
                        val s = size.width * 0.22f
                        drawLine(Color.White, Offset(center.x - s, center.y - s), Offset(center.x + s, center.y + s), 2.dp.toPx())
                        drawLine(Color.White, Offset(center.x + s, center.y - s), Offset(center.x - s, center.y + s), 2.dp.toPx())
                    } else {
                        drawCircle(Tc.Line, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                    }
                }
            }
        }
    }
}

@Composable
private fun WindIndicator(wind: Wind, pending: Wind?, modifier: Modifier, compact: Boolean) {
    val desc = stringResource(R.string.cd_wind, num(wind.fromDeg.toInt()), num(wind.knots.toInt()))
    Row(modifier.semantics(mergeDescendants = true) { contentDescription = desc }, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(if (compact) 24.dp else 30.dp)) {
            drawCircle(Tc.Line, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
            // Arrow points where the wind blows TO.
            rotate((wind.fromDeg + 180).toFloat()) {
                val c = center
                val r = size.minDimension / 2 * 0.78f
                val p = Path().apply {
                    moveTo(c.x, c.y - r)
                    lineTo(c.x + r * 0.42f, c.y - r * 0.2f)
                    lineTo(c.x + r * 0.12f, c.y - r * 0.2f)
                    lineTo(c.x + r * 0.12f, c.y + r)
                    lineTo(c.x - r * 0.12f, c.y + r)
                    lineTo(c.x - r * 0.12f, c.y - r * 0.2f)
                    lineTo(c.x - r * 0.42f, c.y - r * 0.2f)
                    close()
                }
                drawPath(p, Tc.Teal)
            }
        }
        Spacer(Modifier.width(4.dp))
        Column {
            Text(num(wind.fromDeg.toInt()) + "°", color = Tc.Text, fontSize = 14.sp, fontFamily = Tc.Mono, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(num(wind.knots.toInt()) + "kt", color = Tc.Muted, fontSize = 13.sp, fontFamily = Tc.Mono, maxLines = 1)
            if (pending != null) Text("→" + num(pending.fromDeg.toInt()) + "°", color = Tc.Amber, fontSize = 12.sp, fontFamily = Tc.Mono, maxLines = 1)
        }
    }
}

@Composable
private fun VerdictChip(ui: GameUiState, modifier: Modifier) {
    val text = ui.verdictText
    AnimatedVisibility(text != null, modifier, enter = fadeIn(), exit = fadeOut()) {
        val c = when (ui.verdictStatus) {
            Verdict.VALID -> Tc.Green
            Verdict.MARGINAL -> Tc.Amber
            Verdict.INVALID -> Tc.Red
        }
        Text(
            text ?: "",
            color = Tc.Text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(max = 340.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Tc.NavyDeep.copy(alpha = 0.88f))
                .border(2.dp, c, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun RadioBanner(ui: GameUiState) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(ui.bannerSerial) {
        if (ui.bannerSerial == 0) return@LaunchedEffect
        visible = true
        delay(if (ui.bannerTone == BannerTone.BAD) 3800 else 2600)
        visible = false
    }
    AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
        val c = when (ui.bannerTone) {
            BannerTone.INFO -> Tc.Teal
            BannerTone.GOOD -> Tc.Green
            BannerTone.WARN -> Tc.Amber
            BannerTone.BAD -> Tc.Red
        }
        Row(
            Modifier
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Tc.Panel.copy(alpha = 0.94f))
                .border(1.5.dp, c, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(10.dp)) { drawCircle(c) }
            Spacer(Modifier.width(10.dp))
            Text(ui.banner ?: "", color = Tc.Text, fontSize = 14.sp)
        }
    }
}

@Composable
private fun TutorialCard(step: Int) {
    val id = when (step) {
        0 -> R.string.tut_land
        1 -> R.string.tut_wind
        2 -> R.string.tut_separation
        3 -> R.string.tut_fuel
        else -> null
    }
    AnimatedVisibility(id != null, enter = fadeIn(), exit = fadeOut()) {
        Text(
            if (id != null) stringResource(id) else "",
            color = Tc.Navy,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Tc.Gold)
                .padding(14.dp)
                .testTag("tutorial"),
        )
    }
}

@Composable
private fun PauseOverlay(onResume: () -> Unit, onRestart: () -> Unit, onQuit: () -> Unit, quitLabel: Int) {
    Box(
        Modifier.fillMaxSize().background(Tc.NavyDeep.copy(alpha = 0.78f)).clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
    ) {
        Panel(Modifier.widthIn(max = 360.dp).padding(24.dp)) {
            Text(stringResource(R.string.pause_title), style = MaterialTheme.typography.headlineSmall, color = Tc.Gold)
            Text(stringResource(R.string.pause_hint), color = Tc.Muted)
            Spacer(Modifier.size(16.dp))
            TcButton(stringResource(R.string.pause_resume), onResume, Modifier.fillMaxWidth().testTag("resume"))
            Spacer(Modifier.size(10.dp))
            TcButton(stringResource(R.string.pause_restart), onRestart, Modifier.fillMaxWidth(), kind = ButtonKind.Secondary)
            Spacer(Modifier.size(10.dp))
            TcButton(stringResource(quitLabel), onQuit, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet)
        }
    }
}
