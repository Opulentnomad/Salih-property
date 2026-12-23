package qafila.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import qafila.core.Lang
import qafila.model.Biome
import qafila.model.Weather

/** Root of the game UI, shared by Android and desktop. */
@Composable
fun QafilaApp(app: AppState) {
    val fonts = loadFonts()
    val hub = remember { InputHub() }
    val st = app.settings
    LangState.lang = st.lang
    LangState.digits = st.arabicDigits
    LaunchedEffect(app) { app.hub = hub }
    CompositionLocalProvider(
        LocalPlatform provides app.platform,
        LocalFonts provides fonts,
        LocalLang provides st.lang,
        LocalTextScale provides st.textScale,
        LocalInput provides hub,
        LocalReducedMotion provides st.reducedMotion,
        LocalArabicDigits provides st.arabicDigits,
        LocalLayoutDirection provides if (st.lang == Lang.AR) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        app.focusManager = LocalFocusManager.current
        Box(
            Modifier.fillMaxSize().background(Pal.bg).pointerInput(Unit) {
                awaitPointerEventScope { while (true) { awaitPointerEvent(PointerEventPass.Initial); hub.navMode = false } }
            }
        ) {
            when (val sc = app.screen) {
                Screen.Title -> TitleScreen(app)
                is Screen.NewRun -> NewRunScreen(app, sc.daily)
                is Screen.Slots -> SlotsScreen(app, sc.pending)
                Screen.Game -> app.session?.let { GameScreen(app, it) } ?: run { app.screen = Screen.Title }
                Screen.Summary -> app.session?.let { SummaryScreen(app, it) } ?: run { app.screen = Screen.Title }
                Screen.Settings -> SettingsScreen(app)
                Screen.Records -> RecordsScreen(app)
                Screen.Credits -> CreditsScreen(app)
            }
            app.toast?.let { msg ->
                LaunchedEffect(msg) { delay(3500); app.toast = null }
                Box(Modifier.fillMaxSize().padding(bottom = 28.dp), contentAlignment = Alignment.BottomCenter) {
                    Panel(padding = 10.dp) { Txt(t(msg), Type.body(14f), align = TextAlign.Center) }
                }
            }
        }
    }
}

/** Animated (or static under reduced motion / low power) desert backdrop. */
@Composable
fun DesertBackdrop(modifier: Modifier = Modifier, biome: Biome = Biome.SAND, seed: Long = 7, hour: Float = 17.6f, weather: Weather = Weather.CLEAR, caravan: Int = 6, palms: Boolean = true) {
    val reduced = LocalReducedMotion.current
    var phase by remember { mutableStateOf(0.35f) }
    if (!reduced) {
        // ~12 fps drift: gentle on battery, enough to feel alive
        LaunchedEffect(Unit) { while (true) { delay(83); phase = (phase + 0.0012f) % 1f } }
    }
    val pal = remember(biome, hour, weather) { Art.palette(biome, hour, weather) }
    Canvas(modifier.fillMaxSize()) { Art.scene(this, pal, biome, seed, phase, caravan, palms) }
}

@Composable
fun TitleScreen(app: AppState) {
    val first = remember { FocusRequester() }
    val hasSave = remember(app.profileRev) { (1..3).any { app.saves.header(it)?.ended == false } }
    Box(Modifier.fillMaxSize()) {
        DesertBackdrop()
        Row(Modifier.fillMaxSize().padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Txt(t(S.gameTitle), Type.title(96f, Pal.sand), align = TextAlign.Center)
                Txt(t(S.subtitle), Type.title(30f, Pal.brass), align = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                PatternBand(Modifier.width(320.dp).height(12.dp), Pal.brass)
            }
            Panel(Modifier.width(340.dp)) {
                val last = app.settings.lastSlot
                if (hasSave) QButton(t(S.cont), { if (!app.continueRun(last)) app.screen = Screen.Slots(null) }, Modifier.fillMaxWidth(), primary = true, focusRequester = first)
                Spacer(Modifier.height(8.dp))
                QButton(t(S.newRun), { app.screen = Screen.NewRun(false) }, Modifier.fillMaxWidth(), primary = !hasSave, focusRequester = if (hasSave) null else first)
                Spacer(Modifier.height(8.dp))
                QButton(t(S.daily), { app.screen = Screen.NewRun(true) }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                QButton(t(S.tutorial), { app.startTutorial() }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                QButton(t(S.records), { app.screen = Screen.Records }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row {
                    QButton(t(S.settings), { app.screen = Screen.Settings }, Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    QButton(t(S.credits), { app.screen = Screen.Credits }, Modifier.weight(1f))
                }
                if (app.platform.isDesktop) {
                    Spacer(Modifier.height(8.dp))
                    QButton(t(S.quit), { app.platform.quit() }, Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(10.dp))
                Txt("${t(S.renown)}: ${n(app.profile.renown)}", Type.label(13f), align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
    }
    AutoFocus(first)
}
