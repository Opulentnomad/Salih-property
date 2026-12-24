package qafila.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import qafila.content.Content
import qafila.content.Service
import qafila.core.L
import qafila.model.NodeKind
import qafila.sim.*
import qafila.state.*
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class GamePanel { NONE, MARKET, CARAVAN, CONTRACTS, HALL, OUTFITTER, JOURNAL, MENU }

@Composable
fun GameScreen(app: AppState, session: GameSession) {
    val s = session.observe()
    val rev = session.rev
    var selectedNode by remember { mutableStateOf<Int?>(null) }
    var selectedRoute by remember { mutableStateOf<Int?>(null) }
    val hub = LocalInput.current

    LaunchedEffect(s.phase) {
        if (s.phase == Phase.ENDED) app.screen = Screen.Summary
        if (s.phase != Phase.AT_NODE) app.gamePanel = GamePanel.NONE
    }
    LaunchedEffect(s.caravan.node, s.journey == null) { selectedRoute = null; selectedNode = null }
    val ambientKey = when {
        s.journey != null && s.weather[s.map.routes[s.journey!!.route].biome] == qafila.model.Weather.SANDSTORM -> "storm"
        s.journey != null -> "wind"
        s.node.kind == NodeKind.PORT -> "sea"
        s.node.kind in setOf(NodeKind.TOWN, NodeKind.CITY, NodeKind.GREAT_MARKET, NodeKind.KHAN) -> "town"
        s.node.kind in setOf(NodeKind.CAMP, NodeKind.WELL, NodeKind.PASS, NodeKind.RUINS) -> "night"
        s.weather[s.node.biome] == qafila.model.Weather.SANDSTORM -> "storm"
        else -> "wind"
    }
    LaunchedEffect(ambientKey) { app.audio.ambient(ambientKey) }
    // music follows the place; events keep the tune that was already playing
    val mood = when {
        s.phase == Phase.ENCOUNTER && s.encounter?.finished != true -> "danger"
        s.journey != null -> if (s.stats.legs % 2 == 0) "road" else "road2"
        s.node.kind == NodeKind.PORT || s.node.kind == NodeKind.PEARL_BANK -> "sea"
        s.node.kind in setOf(NodeKind.TOWN, NodeKind.CITY, NodeKind.GREAT_MARKET, NodeKind.KHAN) -> if (s.node.id % 2 == 0) "town" else "town2"
        else -> "camp"
    }
    LaunchedEffect(mood) { app.audio.music(mood) }
    FeelHaptics(app, session)
    var arrived by remember { mutableStateOf<JourneyShow?>(null) }
    LaunchedEffect(app.gamePanel) { if (app.gamePanel != GamePanel.NONE) app.audio.play("page") }
    DisposableEffect(Unit) {
        val h: (Pad) -> Boolean = { p -> if (p == Pad.START) { app.gamePanel = if (app.gamePanel == GamePanel.MENU) GamePanel.NONE else GamePanel.MENU; true } else false }
        hub.pushPad(h)
        onDispose { hub.popPad(h) }
    }
    if (app.gamePanel == GamePanel.NONE && s.phase == Phase.AT_NODE) BackHandlerQ { app.gamePanel = GamePanel.MENU }

    Column(Modifier.fillMaxSize().background(Pal.bg)) {
        Hud(app, session, onOpen = { app.gamePanel = it })
        Row(Modifier.weight(1f)) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                MapView(s, rev, selectedNode, selectedRoute, session.travelFrom, onSelect = { id ->
                    selectedNode = id
                    selectedRoute = id?.let { s.map.routeBetween(s.caravan.node, it)?.takeIf { r -> r.known }?.id }
                })
                GrandChip(s, Modifier.align(Alignment.TopStart).padding(8.dp))
            }
            SidePanel(app, session, selectedNode, selectedRoute, onRoute = { selectedRoute = it; selectedNode = it?.let { r -> s.map.routes[r].other(s.caravan.node) } }, onOpen = { app.gamePanel = it })
        }
        LogStrip(s)
    }

    session.error?.let { err ->
        LaunchedEffect(err, rev) { kotlinx.coroutines.delay(2600); session.error = null }
        Box(Modifier.fillMaxSize().padding(top = 70.dp), contentAlignment = Alignment.TopCenter) {
            Panel(padding = 10.dp) { Txt(t(err), Type.body(14f, color = Pal.dear)) }
        }
    }

    val lesson = s.config.tutorial && s.tutorialStep < Content.db.tutorial.size
    CompositionLocalProvider(LocalScrollTail provides if (lesson && s.phase == Phase.AT_NODE) 120.dp else 0.dp) { when (s.phase) {
        Phase.EVENT -> EventOverlay(app, session)
        Phase.ENCOUNTER -> EncounterOverlay(app, session)
        Phase.TRAVELING -> TravelOverlay(session)
        else -> when (app.gamePanel) {
            GamePanel.MARKET -> MarketOverlay(app, session) { app.gamePanel = GamePanel.NONE }
            GamePanel.CARAVAN -> CaravanOverlay(app, session) { app.gamePanel = GamePanel.NONE }
            GamePanel.CONTRACTS -> ContractsOverlay(app, session) { app.gamePanel = GamePanel.NONE }
            GamePanel.HALL -> HallOverlay(app, session) { app.gamePanel = GamePanel.NONE }
            GamePanel.OUTFITTER -> OutfitterOverlay(app, session) { app.gamePanel = GamePanel.NONE }
            GamePanel.JOURNAL -> JournalOverlay(app, session) { app.gamePanel = GamePanel.NONE }
            GamePanel.MENU -> PauseMenu(app, session) { app.gamePanel = GamePanel.NONE }
            GamePanel.NONE -> {}
        }
    } }
    TipsLayer(app, session)
    TutorialLayer(app, session, app.gamePanel, selectedRoute)
    session.journey?.let { js -> JourneyVignette(s, js) {
        session.endJourneyShow()
        if (js.arrived && s.phase == Phase.AT_NODE) arrived = js
    } }
    arrived?.let { js -> if (session.journey == null) ArrivalBanner(s, js) { arrived = null } }
}

@Composable
fun Hud(app: AppState, session: GameSession, onOpen: (GamePanel) -> Unit) {
    val s = session.observe()
    val c = s.caravan
    val biome = Events.currentBiome(s)
    val weather = s.weather[biome] ?: qafila.model.Weather.CLEAR
    val waterDay = Calc.waterPerDay(s, biome, true).coerceAtLeast(0.1)
    val foodDay = Calc.foodPerDay(s).coerceAtLeast(0.1)
    val load = Calc.loadRatio(s).toFloat()
    Row(
        Modifier.fillMaxWidth().background(Pal.bg2).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(170.dp)) {
            Txt(tf(S.dayOf, "d" to n(s.day), "t" to n(s.seasonDays)), Type.body(14f, FontWeight.Bold))
            Txt("${t(s.seasonPhase().label)} · ${t(weather.label)}", Type.label(12f))
        }
        HudStat("◈", c.gold, t(S.gold), Pal.brass, if (c.debt > 0) "${t(S.debt)} ${n(c.debt)}" else null)
        HudStat("💧", c.water.roundToInt(), tf(S.daysLeft, "d" to n((c.water / waterDay).toInt())), Pal.water, warn = c.water / waterDay < 3)
        HudStat("🍞", c.food.roundToInt(), tf(S.daysLeft, "d" to n((c.food / foodDay).toInt())), Pal.food, warn = c.food / foodDay < 3)
        HudStat("☺", Calc.morale(s).roundToInt(), t(S.morale), Pal.morale, warn = Calc.morale(s) < 30)
        Column(Modifier.width(120.dp).padding(horizontal = 6.dp)) {
            Txt("${t(S.load)} ${(load * 100).roundToInt()}%", Type.label(12f, if (load > 1f) Pal.bad else Pal.textDim))
            Bar(load, if (load > 1f) Pal.bad else Pal.sand)
            Txt("🐪 ${n(c.camels.size)} · 👤 ${n(c.crew.size + 1)}", Type.label(12f))
        }
        Spacer(Modifier.weight(1f))
        QButton(t(S.caravan), { onOpen(GamePanel.CARAVAN) }, small = true, enabled = s.phase == Phase.AT_NODE)
        Spacer(Modifier.width(6.dp))
        QButton(t(S.journal), { onOpen(GamePanel.JOURNAL) }, small = true, enabled = s.phase == Phase.AT_NODE)
        Spacer(Modifier.width(6.dp))
        QButton("☰", { onOpen(GamePanel.MENU) }, small = true, enabled = s.phase == Phase.AT_NODE)
    }
}

@Composable
fun HudStat(icon: String, value: Int, label: String, color: Color, sub: String? = null, warn: Boolean = false) {
    Column(Modifier.padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val change = recentChange(value)
        Txt("$icon ${n(rolling(value))}", Type.num(16f, if (warn) Pal.bad else color))
        // for a moment the caption shows what just changed
        if (change != null) Txt(signedChange(change), Type.num(11f, if (change > 0) Pal.good else Pal.dear))
        else Txt(sub ?: label, Type.label(11f, if (warn) Pal.bad else Pal.textDim))
    }
}

@Composable
fun GrandChip(s: GameState, modifier: Modifier = Modifier) {
    val db = Content.db
    Panel(modifier.widthIn(max = 280.dp), padding = 8.dp) {
        Txt(t(S.grand), Type.title(15f))
        for ((g, q) in s.grand.goods) {
            val d = s.grand.delivered[g] ?: 0
            val have = s.caravan.cargo[g]?.takeIf { it.contract < 0 }?.qty ?: 0
            Row(verticalAlignment = Alignment.CenterVertically) {
                GoodIcon(g, 14.dp)
                Txt(" ${t(db.good(g).name)}", Type.label(12f), Modifier.weight(1f))
                if (have > 0) Txt("(+${n(have)}) ", Type.label(11f, Pal.cheap))
                Txt("${n(d)}/${n(q)}", Type.num(12f, if (d + have >= q) Pal.good else Pal.text))
            }
        }
        Txt("${t(S.grandFee)}: ${n(s.grand.fee)} · ${Names.node(s, s.grand.target).let { t(it) }}", Type.label(11.5f))
        if (s.grand.rivalFirst) Txt(t(L("سبقك المنافس — المكافأة نصف", "Rival finished first — half reward")), Type.label(11.5f, Pal.dear))
    }
}

@Composable
fun GoodIcon(good: String, size: androidx.compose.ui.unit.Dp) {
    val g = Content.db.goodById[good]
    Canvas(Modifier.size(size)) {
        val cat = g?.category ?: qafila.model.GoodCategory.CRAFT
        Art.goodGlyph(this, cat, Offset(this.size.width / 2, this.size.height / 2), this.size.minDimension * 0.45f, categoryColor(cat))
    }
}

fun categoryColor(c: qafila.model.GoodCategory): Color = when (c) {
    qafila.model.GoodCategory.STAPLE -> Color(0xFFD8B25A)
    qafila.model.GoodCategory.LUXURY -> Color(0xFFE8D8F0)
    qafila.model.GoodCategory.AROMATIC -> Color(0xFFE8C9A0)
    qafila.model.GoodCategory.SPICE -> Color(0xFFD9772E)
    qafila.model.GoodCategory.TEXTILE -> Color(0xFF9C6BC0)
    qafila.model.GoodCategory.METAL -> Color(0xFFC07A4A)
    qafila.model.GoodCategory.CRAFT -> Color(0xFFB0A090)
    qafila.model.GoodCategory.ANIMAL -> Color(0xFFC9A37A)
    qafila.model.GoodCategory.KNOWLEDGE -> Color(0xFF8DB0D8)
    qafila.model.GoodCategory.SEA -> Color(0xFF7FD0D8)
}

@Composable
fun SidePanel(app: AppState, session: GameSession, selectedNode: Int?, selectedRoute: Int?, onRoute: (Int?) -> Unit, onOpen: (GamePanel) -> Unit) {
    val s = session.observe()
    val db = Content.db
    val node = s.node
    val arch = db.archetype(node.archetype)
    val svc = arch.services
    val first = remember { FocusRequester() }
    Panel(Modifier.width(360.dp).fillMaxHeight().padding(6.dp)) {
        ScrollCol(Modifier.weight(1f)) {
            if (s.journey != null) {
                Txt(t(S.onTheRoad), Type.title(22f))
                return@ScrollCol
            }
            Txt(t(Names.node(s, node.id)), Type.title(24f))
            val standing = Calc.standing(Calc.rep(s, node.faction))
            Txt("${t(node.kind.label)} · ${t(node.biome.label)}", Type.label(13f))
            node.faction?.let { Txt("${t(Names.faction(it))} — ${t(standing.label)} (${n(Calc.rep(s, it))})", Type.label(12f, Color(db.faction(it).color))) }
            Spacer(Modifier.height(6.dp))
            // services
            val buttons = mutableListOf<@Composable () -> Unit>()
            if (Service.MARKET in svc) buttons += { QButton(t(S.market), { onOpen(GamePanel.MARKET) }, Modifier.fillMaxWidth().padding(vertical = 2.dp), primary = true, focusRequester = first) }
            if (s.caravan.node == s.grand.target) buttons += {
                QButton(t(S.grandDeliver), { session.act(Action.DeliverGrand) }, Modifier.fillMaxWidth().padding(vertical = 2.dp), color = Pal.brass,
                    sub = if (s.grand.goods.all { (g, q) -> (s.grand.delivered[g] ?: 0) >= q }) "${t(S.grandFee)} ${n(s.grand.fee)}" else null)
            }
            if (Service.CONTRACTS in svc || s.contracts.any { it.status == ContractStatus.ACTIVE }) {
                val offers = s.contracts.count { it.status == ContractStatus.OFFERED && it.issuer == node.id }
                val ready = s.contracts.count { Contracts.canDeliver(s, it) }
                buttons += { QButton(t(S.contracts) + if (offers > 0) " ($offers)" else "", { onOpen(GamePanel.CONTRACTS) }, Modifier.fillMaxWidth().padding(vertical = 2.dp), color = if (ready > 0) Pal.good else null, sub = if (ready > 0) t(L("جاهز للتسليم!", "Ready to deliver!")) else null) }
            }
            if (Service.HIRE in svc || Service.CAMELS in svc || Service.HEALER in svc || Service.MONEYLENDER in svc) buttons += { QButton(t(S.hall), { onOpen(GamePanel.HALL) }, Modifier.fillMaxWidth().padding(vertical = 2.dp)) }
            if (Service.OUTFITTER in svc) buttons += { QButton(t(S.outfitter), { onOpen(GamePanel.OUTFITTER) }, Modifier.fillMaxWidth().padding(vertical = 2.dp)) }
            if (Service.WATER in svc) {
                val room = (Calc.maxWater(s) - s.caravan.water).roundToInt()
                val cost = ceil(room * Engine.waterUnitPrice(s)).toInt()
                buttons += { QButton("${t(S.buyWater)} (+${n(room)})", { session.act(Action.BuyWater(room)) }, Modifier.fillMaxWidth().padding(vertical = 2.dp), enabled = room > 0, sub = if (cost > 0) "◈ ${n(cost)}" else t(L("مجانًا", "free"))) }
            }
            if (Service.COFFEEHOUSE in svc) buttons += { QButton(t(S.coffeehouse), { session.act(Action.HearRumors) }, Modifier.fillMaxWidth().padding(vertical = 2.dp), enabled = s.counter("rumor_${node.id}") < s.day) }
            if (node.kind == NodeKind.PEARL_BANK) buttons += {
                Txt(t(L("الغوص يجلب اللؤلؤ وأحيانًا العنبر، ويُتعب الرجال، والهير يفتر مع كثرة الغوص.", "Diving brings up pearls and now and then ambergris; it tires the crew, and the bed thins with use.")), Type.label(12f))
                Row(Modifier.fillMaxWidth()) {
                    QButton(t(L("اغطس يومًا", "Dive 1 day")), { session.act(Action.Dive(1)) }, Modifier.weight(1f).padding(2.dp), small = true, primary = true, focusRequester = first)
                    QButton(t(L("اغطس 3 أيام", "Dive 3 days")), { session.act(Action.Dive(3)) }, Modifier.weight(1f).padding(2.dp), small = true)
                }
            }
            if (node.kind == NodeKind.RUINS) buttons += { QButton(t(S.explore), { session.act(Action.Explore) }, Modifier.fillMaxWidth().padding(vertical = 2.dp), enabled = !s.flag("explored_${node.id}"), focusRequester = if (Service.MARKET !in svc) first else null) }
            if (Service.REST in svc) buttons += {
                Row(Modifier.fillMaxWidth()) {
                    QButton(t(S.restOne), { session.act(Action.Rest(1)) }, Modifier.weight(1f).padding(2.dp), small = true)
                    QButton(tf(S.restDays, "d" to n(3)), { session.act(Action.Rest(3)) }, Modifier.weight(1f).padding(2.dp), small = true)
                }
            }
            for (b in buttons) b()
            Spacer(Modifier.height(8.dp))
            SectionTitle(t(S.routes))
            val routes = s.map.routesFrom(node.id).filter { it.known }
            if (routes.isEmpty()) Txt(t(S.noRoutesKnown), Type.body(13f))
            for (r in routes) {
                val dest = r.other(node.id)
                val days = Calc.travelDays(s, r)
                val waterNeed = (Calc.waterPerDay(s, r.biome, true) * days).roundToInt()
                val short = waterNeed > s.caravan.water
                QButton(
                    (if (r.sea) "⛵ " else "") + t(Names.node(s, dest)),
                    { onRoute(r.id) },
                    Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    small = true,
                    selected = selectedRoute == r.id,
                    color = if (short) Pal.bad else null,
                    sub = if (r.sea) "${n(days)} ${t(S.days)} · ${t(L("بحرًا", "by sea"))} · ◈${n(Calc.seaFare(s, r))} · ${t(if (Calc.lowTide(s, node.id)) L("جَزر: انتظار يوم", "low tide: wait a day") else L("مدّ", "high tide"))} · 💧${n(waterNeed)}"
                        else "${n(days)} ${t(S.days)} · ${t(r.biome.label)} · ${t(S.danger)} ${n(r.danger)} · 💧${n(waterNeed)}",
                    focusRequester = if (buttons.isEmpty() && r == routes.first()) first else null,
                )
            }
            if (selectedNode != null && selectedNode != node.id && selectedRoute == null) {
                Spacer(Modifier.height(8.dp))
                NodeInfo(s, selectedNode)
            }
        }
        if (s.journey == null) selectedRoute?.let { rid ->
            val r = s.map.routes[rid]
            val days = Calc.travelDays(s, r)
            val waterNeed = Calc.waterPerDay(s, r.biome, true) * days
            if (waterNeed > s.caravan.water) Txt(t(S.notEnoughWater), Type.label(13f, Pal.bad))
            if (Calc.loadRatio(s) > 1.0) Txt(t(L("الإبل مثقلة: السير أبطأ والإبل تتعب.", "Camels overloaded: slower, and they tire.")), Type.label(12f, Pal.dear))
            NodeInfo(s, r.other(node.id), compact = true)
            QButton(tf(S.travelTo, "n" to t(Names.node(s, r.other(node.id)))), { app.audio.play("depart"); session.act(Action.Travel(rid)) }, Modifier.fillMaxWidth(), primary = true)
        }
    }
    LaunchedEffect(s.caravan.node, s.phase) { if (s.phase == Phase.AT_NODE) runCatching { first.requestFocus() } }
}

@Composable
fun NodeInfo(s: GameState, id: Int, compact: Boolean = false) {
    val db = Content.db
    val node = s.map.nodes[id]
    if (!compact) Txt(t(Names.node(s, id)), Type.title(18f))
    Txt("${t(node.kind.label)} · ${t(node.biome.label)}${node.faction?.let { " · " + t(Names.faction(it)) } ?: ""}", Type.label(12f))
    val snap = s.knownPrices[id]
    if (snap != null) {
        val age = s.day - snap.day
        Txt("${t(S.prices)}: ${if (age == 0) t(S.today) else tf(S.ageDays, "d" to n(age))}", Type.label(12f))
        // best sell opportunities for what we carry
        val mine = s.caravan.cargo.keys.filter { snap.sell.containsKey(it) }
        for (g in mine.take(4)) {
            val here = Engine.unitSell(s, g)
            val there = snap.sell[g] ?: 0
            Row(verticalAlignment = Alignment.CenterVertically) {
                GoodIcon(g, 12.dp)
                Txt(" ${t(db.good(g).name)}: ${n(there)}", Type.label(12f, if (there > here) Pal.dear else Pal.textDim), Modifier.weight(1f))
                Txt(if (there > here) "▲" else "▼", Type.label(12f, if (there > here) Pal.dear else Pal.cheap))
            }
        }
    } else if (s.markets.containsKey(id)) Txt(t(L("لا تعرف أسعار هذا السوق بعد.", "You don't know this market's prices yet.")), Type.label(12f))
    if (id == s.grand.target) Txt(t(S.grand), Type.label(12f, Pal.brass))
    if (s.contracts.any { it.status == ContractStatus.ACTIVE && it.target == id }) Txt(t(L("وجهة أحد عقودك", "Destination of one of your contracts")), Type.label(12f, Pal.good))
}

@Composable
fun LogStrip(s: GameState) {
    val last = s.log.takeLast(2).reversed()
    Column(Modifier.fillMaxWidth().background(Pal.bg2).padding(horizontal = 12.dp, vertical = 4.dp)) {
        for (e in last) {
            val col = when (e.kind) { LogKind.WARN -> Pal.dear; LogKind.GOOD -> Pal.good; LogKind.TRADE -> Pal.sand; LogKind.CONTRACT -> Pal.cheap; else -> Pal.textDim }
            Txt("${t(S.day)} ${n(e.day)} · ${t(e.text)}", Type.label(12.5f, col), maxLines = 1)
        }
    }
}

/** Brief journey vignette while the engine resolves days (only visible if a leg is mid-way without interruption). */
@Composable
fun TravelOverlay(session: GameSession) {
    LaunchedEffect(session.rev) { session.act(Action.Continue) }
}
