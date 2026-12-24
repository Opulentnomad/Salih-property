package qafila.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import qafila.content.Content
import qafila.content.Service
import qafila.core.L
import qafila.model.Skill
import qafila.sim.*
import qafila.state.*
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Best known sell price elsewhere for a good: (price, node). */
fun bestKnownSell(s: GameState, good: String): Pair<Int, Int>? =
    s.knownPrices.filter { it.key != s.caravan.node }.mapNotNull { (node, snap) -> snap.sell[good]?.let { it to node } }.maxByOrNull { it.first }

@Composable
fun MarketOverlay(app: AppState, session: GameSession, onClose: () -> Unit) {
    val s = session.observe()
    val db = Content.db
    val market = Engine.market(s) ?: run { onClose(); return }
    val first = remember { FocusRequester() }
    Overlay("${t(S.market)} — ${t(Names.node(s, s.caravan.node))}", onClose, help = "market") {
        MarketBustle(s.caravan.node.toLong() * 31 + s.map.geoSeed, session.rev)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.weight(1f)) {
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)) {
                    Txt(t(L("البضاعة", "Good")), Type.label(12f), Modifier.weight(1.4f))
                    Txt(t(S.have), Type.label(12f), Modifier.weight(0.5f), align = TextAlign.Center)
                    Txt(t(S.buyPrice), Type.label(12f), Modifier.weight(0.6f), align = TextAlign.Center)
                    Txt(t(S.sellPrice), Type.label(12f), Modifier.weight(0.6f), align = TextAlign.Center)
                    Txt(t(S.bestKnown), Type.label(12f), Modifier.weight(0.9f), align = TextAlign.Center)
                    Spacer(Modifier.weight(2.4f))
                }
                ScrollCol(Modifier.weight(1f)) {
                    val goods = market.goods.sortedBy { db.good(it.good).category.ordinal }
                    for ((i, mg) in goods.withIndex()) MarketRow(session, s, mg.good, if (i == 0) first else null)
                    val unsellable = s.caravan.cargo.keys.filter { market.find(it) == null && db.goodById[it] != null }
                    if (unsellable.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Txt(t(L("بضائع معك لا تُشترى هنا", "Goods you carry that aren't bought here")), Type.label(13f))
                        for (g in unsellable) {
                            val lot = s.caravan.cargo[g]!!
                            val best = bestKnownSell(s, g)
                            Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                GoodIcon(g, 18.dp)
                                Txt(" ${t(db.good(g).name)} ×${n(lot.qty)}", Type.body(13f), Modifier.weight(1f))
                                best?.let { Txt("${n(it.first)} @ ${t(Names.node(s, it.second))}", Type.label(12f, Pal.dear)) }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.width(250.dp)) {
                CargoSummary(s)
                Spacer(Modifier.height(8.dp))
                SupplyControls(session, s)
            }
        }
    }
    AutoFocus(first)
}

@Composable
fun CargoSummary(s: GameState) {
    val cap = Calc.capacity(s); val w = Calc.cargoWeight(s)
    val vcap = Calc.volumeCapacity(s); val v = Calc.cargoVolume(s)
    Panel(padding = 10.dp) {
        val change = recentChange(s.caravan.gold)
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
            Txt(t(S.gold), Type.label(13f), Modifier.weight(1f))
            if (change != null) Txt(signedChange(change) + "  ", Type.num(14f, if (change > 0) Pal.good else Pal.dear))
            Txt(n(rolling(s.caravan.gold)), Type.num(14f, Pal.brass))
        }
        Txt("${t(S.weight)} ${n(w.roundToInt())}/${n(cap.roundToInt())}", Type.label(12f, if (w > cap) Pal.bad else Pal.textDim))
        Bar((w / max(1.0, cap)).toFloat(), if (w > cap) Pal.bad else Pal.sand)
        Spacer(Modifier.height(4.dp))
        Txt("${t(S.volume)} ${n(v.roundToInt())}/${n(vcap.roundToInt())}", Type.label(12f, if (v > vcap) Pal.bad else Pal.textDim))
        Bar((v / max(1.0, vcap)).toFloat(), if (v > vcap) Pal.bad else Pal.cheap)
        Spacer(Modifier.height(4.dp))
        Txt(t(L("الماء والمؤونة من الوزن أيضًا.", "Water and provisions count as weight too.")), Type.label(11f, Pal.textFaint))
    }
}

@Composable
fun SupplyControls(session: GameSession, s: GameState) {
    val m = Engine.market(s)
    val svc = Engine.services(s)
    Panel(padding = 10.dp) {
        Txt("💧 ${n(s.caravan.water.roundToInt())}/${n(Calc.maxWater(s).roundToInt())}", Type.num(14f, Pal.water))
        if (Service.WATER in svc) {
            val price = Engine.waterUnitPrice(s)
            Row {
                for (q in listOf(10, 25)) QButton("+$q", { session.act(Action.BuyWater(q)) }, Modifier.weight(1f).padding(2.dp), small = true, sub = "${n(ceil(q * price).toInt())}")
                val room = (Calc.maxWater(s) - s.caravan.water).roundToInt()
                QButton(t(S.max), { session.act(Action.BuyWater(room)) }, Modifier.weight(1f).padding(2.dp), small = true, enabled = room > 0, sub = "${n(ceil(room * price).toInt())}")
            }
        }
        Spacer(Modifier.height(6.dp))
        Txt("🍞 ${n(s.caravan.food.roundToInt())}", Type.num(14f, Pal.food))
        if (Service.FOOD in svc && m != null) {
            Row {
                for (q in listOf(10, 25, 50)) QButton("+$q", { session.act(Action.BuyFood(q)) }, Modifier.weight(1f).padding(2.dp), small = true, sub = "${n(ceil(q * m.foodPrice).toInt())}")
            }
        }
        val perDay = Calc.foodPerDay(s)
        Txt(t(L("الاستهلاك: ~{w} ماء و{f} مؤونة يوميًا", "Use: ~{w} water and {f} provisions a day")).replace("{w}", n(Calc.waterPerDay(s, s.node.biome, true).roundToInt())).replace("{f}", n(perDay.roundToInt())), Type.label(11.5f))
    }
}

@Composable
fun MarketRow(session: GameSession, s: GameState, good: String, focus: FocusRequester?) {
    val db = Content.db
    val g = db.good(good)
    val market = Engine.market(s) ?: return
    val mg = market.find(good) ?: return
    val lot = s.caravan.cargo[good]?.takeIf { it.contract < 0 }
    val have = lot?.qty ?: 0
    val buy = Engine.unitBuy(s, good)
    val sell = Engine.unitSell(s, good)
    val ratio = Markets.mid(s, market, mg) / g.basePrice
    val ind = when { ratio < 0.8 -> "▼" to Pal.cheap; ratio > 1.25 -> "▲" to Pal.dear; else -> "■" to Pal.textDim }
    val best = bestKnownSell(s, good)
    val maxBuy = Engine.maxBuy(s, good)
    val contraband = Smuggling.isContrabandHere(s, good)
    // the row glows for a moment when its stock changes: green for goods gained, gold for goods sold
    val glow = remember { androidx.compose.animation.core.Animatable(0f) }
    var glowColor by remember { mutableStateOf(Pal.good) }
    var hadBefore by remember { mutableStateOf(have) }
    LaunchedEffect(have) {
        if (have == hadBefore) return@LaunchedEffect
        glowColor = if (have > hadBefore) Pal.good else Pal.brass
        hadBefore = have
        glow.snapTo(0.38f); glow.animateTo(0f, androidx.compose.animation.core.tween(650))
    }
    val avg = if (lot != null && lot.qty > 0) lot.cost / lot.qty else 0.0
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(6.dp)).background(if (have > 0) Pal.panelHi.copy(alpha = 0.6f) else Color.Transparent).drawBehind { drawRect(glowColor.copy(alpha = glow.value)) }.padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1.4f), verticalAlignment = Alignment.CenterVertically) {
            GoodIcon(good, 22.dp)
            Column(Modifier.padding(start = 6.dp)) {
                Txt(t(g.name), Type.body(14f, FontWeight.SemiBold), maxLines = 1)
                Row {
                    Txt("${ind.first} ", Type.label(11f, ind.second))
                    Txt("${t(g.category.label)} · ${g.weight}", Type.label(11f, Pal.textFaint), maxLines = 1)
                }
                if (contraband) Txt("⚠ ${t(S.contraband)}", Type.label(11f, Pal.bad))
            }
        }
        Column(Modifier.weight(0.5f), horizontalAlignment = Alignment.CenterHorizontally) {
            Txt(n(have), Type.num(14f))
            if (have > 0) Txt("~${n(avg.roundToInt())}", Type.label(10.5f, Pal.textFaint))
        }
        Txt(n(buy), Type.num(15f, if (ratio < 0.8) Pal.cheap else Pal.text), Modifier.weight(0.6f), align = TextAlign.Center)
        Txt(n(sell), Type.num(15f, if (have > 0 && sell > avg) Pal.dear else Pal.text), Modifier.weight(0.6f), align = TextAlign.Center)
        Column(Modifier.weight(0.9f), horizontalAlignment = Alignment.CenterHorizontally) {
            if (best != null) {
                Txt("${n(best.first)} ${if (best.first > buy) "▲" else "▼"}", Type.num(13f, if (best.first > buy) Pal.dear else Pal.textDim))
                Txt(t(Names.node(s, best.second)), Type.label(10.5f), maxLines = 1)
            } else Txt("—", Type.label(12f))
        }
        Row(Modifier.weight(2.4f)) {
            val b5 = min(5, maxBuy)
            QButton("+1", { session.act(Action.Buy(good, 1)) }, Modifier.weight(1f).padding(1.dp), small = true, enabled = maxBuy >= 1, focusRequester = focus)
            QButton("+5", { session.act(Action.Buy(good, b5)) }, Modifier.weight(1f).padding(1.dp), small = true, enabled = b5 >= 1)
            QButton("+${t(S.max)}", { session.act(Action.Buy(good, maxBuy)) }, Modifier.weight(1.2f).padding(1.dp), small = true, enabled = maxBuy >= 1, sub = if (maxBuy > 0) "${n(maxBuy)}" else null)
            QButton("−1", { session.act(Action.Sell(good, 1)) }, Modifier.weight(1f).padding(1.dp), small = true, enabled = have >= 1)
            QButton("−5", { session.act(Action.Sell(good, min(5, have))) }, Modifier.weight(1f).padding(1.dp), small = true, enabled = have >= 1)
            QButton("−${t(S.max)}", { session.act(Action.Sell(good, have)) }, Modifier.weight(1.2f).padding(1.dp), small = true, enabled = have >= 1,
                sub = if (have > 0) n(Engine.sellQuote(s, good, have)) else null)
        }
    }
}

@Composable
fun Tabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    ShoulderHandler { d -> onSelect(((selected + d) % labels.size + labels.size) % labels.size) }
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        for ((i, l) in labels.withIndex()) QButton(l, { onSelect(i) }, Modifier.weight(1f).padding(2.dp), small = true, selected = i == selected)
    }
}

@Composable
fun CaravanOverlay(app: AppState, session: GameSession, onClose: () -> Unit) {
    val s = session.observe()
    val db = Content.db
    var tab by remember { mutableStateOf(0) }
    Overlay(t(S.caravan), onClose, help = "crew") {
        val overloaded = Calc.loadRatio(s) > qafila.sim.Engine.MAX_LOAD
        Tabs(listOf(t(S.crew), t(S.camels), t(S.items), t(S.skills), (if (overloaded) "⚠ " else "") + t(L("الحمولة", "Load"))), tab) { tab = it }
        ScrollCol(Modifier.weight(1f)) {
            when (tab) {
                0 -> {
                    Panel(Modifier.fillMaxWidth().padding(vertical = 3.dp), padding = 10.dp) {
                        Txt(t(S.leader), Type.body(15f, FontWeight.Bold))
                        Row { Txt("${t(S.health)} ", Type.label(12f)); Bar((s.caravan.leaderHealth / 100).toFloat(), Pal.good, Modifier.weight(1f).height(8.dp).padding(top = 4.dp)) }
                        Txt(s.caravan.leaderSkills.entries.filter { it.value > 0 }.joinToString(" · ") { "${tt(it.key.label)} ${it.value}" }, Type.label(12f))
                    }
                    for (m in s.caravan.crew) {
                        val d = db.crewDef(m.id)
                        Panel(Modifier.fillMaxWidth().padding(vertical = 3.dp), padding = 10.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Txt("${t(d.name)} — ${t(d.role.label)}", Type.body(15f, FontWeight.Bold))
                                    Txt((d.skills.entries.map { (k, v) -> "${t(k.label)} ${v + (m.skillBonus[k] ?: 0)}" }).joinToString(" · "), Type.label(12f))
                                    Txt(d.traits.mapNotNull { db.traitById[it] }.joinToString(" · ") { tt(it.name) + ": " + tt(it.desc) }, Type.label(11.5f, Pal.textFaint))
                                }
                                Column(Modifier.width(220.dp)) {
                                    Txt("${t(S.morale)} ${n(m.morale.roundToInt())}", Type.label(12f, if (m.morale < 30) Pal.bad else Pal.textDim)); Bar((m.morale / 100).toFloat(), Pal.morale)
                                    Txt("${t(S.health)} ${n(m.health.roundToInt())}${if (m.wounded > 0) " · ${t(S.wounded)} ${m.wounded}" else ""}", Type.label(12f)); Bar((m.health / 100).toFloat(), Pal.good)
                                    Txt("${t(S.wage)}: ${n(d.wage)}", Type.label(12f))
                                }
                                Spacer(Modifier.width(8.dp))
                                QButton(t(S.dismiss), { session.act(Action.Dismiss(m.id)) }, small = true)
                            }
                            Txt(t(d.bio), Type.body(13f, color = Pal.textDim))
                        }
                    }
                    Txt("${t(L("الأجور الأسبوعية", "Weekly wages"))}: ${n(Calc.wagesPerWeek(s))}", Type.label(13f))
                }
                1 -> {
                    for (c in s.caravan.camels) {
                        val b = db.breed(c.breed)
                        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Txt("🐪 ${t(qafila.content.base.CAMEL_NAMES[c.nameIdx % qafila.content.base.CAMEL_NAMES.size])} — ${t(b.name)}", Type.body(14f), Modifier.weight(1f))
                            Txt("${t(S.capacity)} ${b.capacity.roundToInt()} · ${t(S.speed)} ${b.speed}", Type.label(12f), Modifier.width(200.dp))
                            Bar((c.health / 100).toFloat(), if (c.health < 35) Pal.bad else Pal.good, Modifier.width(140.dp).height(8.dp))
                        }
                    }
                }
                2 -> {
                    if (s.caravan.items.isEmpty()) Txt(t(S.nothingHere), Type.body())
                    for (i in s.caravan.items) {
                        val d = db.item(i)
                        Row(Modifier.fillMaxWidth().padding(4.dp)) {
                            Column(Modifier.weight(1f)) {
                                Txt("${t(d.name)} (${t(d.category.label)})", Type.body(14f, FontWeight.SemiBold))
                                Txt(t(d.desc), Type.label(12f))
                            }
                        }
                    }
                }
                3 -> {
                    for (sk in Skill.entries) KV(t(sk.label), n(Calc.skill(s, sk)))
                    KV(t(S.capacity), "${n(Calc.capacity(s).roundToInt())} / ${t(S.volume)} ${n(Calc.volumeCapacity(s).roundToInt())}")
                    KV(t(L("الماء الأقصى", "Max water")), n(Calc.maxWater(s).roundToInt()))
                    KV(t(L("صافي الثروة", "Net worth")), n(Calc.netWorth(s)))
                    Spacer(Modifier.height(6.dp))
                    Txt(t(L("فرصة نجاح الاختبار = ٥٠٪ + ١٣٪ لكل نقطة مهارة فوق الصعوبة.", "Check chance = 50% + 13% per skill point above the difficulty.")), Type.label(12f, Pal.textFaint))
                }
                4 -> LoadTab(session, s, overloaded)
            }
        }
    }
}

@Composable
fun ContractsOverlay(app: AppState, session: GameSession, onClose: () -> Unit) {
    val s = session.observe()
    val db = Content.db
    Overlay(t(S.contracts), onClose, help = "contracts") {
        ScrollCol(Modifier.weight(1f)) {
            Panel(Modifier.fillMaxWidth(), padding = 10.dp) {
                Txt(t(S.grand), Type.title(18f))
                Txt(t(L("سلّم هذه البضائع وادفع رسم الميثاق في {gm} قبل نهاية الموسم. يجوز التسليم على دفعات — سلّم ما تملك مبكرًا ليأمن من الغزاة والتلف — ويُدفع الرسم حين تكتمل البضائع.",
                    "Deliver these goods and pay the charter fee at {gm} before the season ends. You may deliver in several trips — hand goods over early to keep them safe from raiders and spoilage — and the fee is paid once every good is in.")).replace("{gm}", t(Names.node(s, s.grand.target))), Type.body(14f))
                for ((g, q) in s.grand.goods) {
                    KV(t(db.good(g).name), "${n(s.grand.delivered[g] ?: 0)} / ${n(q)}")
                    val src = s.knownPrices.filter { it.value.buy.containsKey(g) }.minByOrNull { it.value.buy[g]!! }
                    Txt(if (src != null) "  ↘ ${t(L("أرخص مصدر معروف", "Cheapest known source"))}: ${t(Names.node(s, src.key))} — ◈${n(src.value.buy[g]!!)}"
                        else "  ↘ ${t(L("لا مصدر معروف بعد — اسأل في المقاهي أو استكشف", "No known source yet — ask in coffeehouses or explore"))}", Type.label(12f, Pal.cheap))
                }
                KV(t(S.grandFee), if (s.grand.feePaid) "✓" else n(s.grand.fee))
                KV(t(S.grandReward), n(if (s.grand.rivalFirst) s.grand.reward / 2 else s.grand.reward), Pal.brass)
            }
            SectionTitle(t(S.active))
            val active = s.contracts.filter { it.status == ContractStatus.ACTIVE }
            if (active.isEmpty()) Txt(t(S.nothingHere), Type.body(13f))
            for (c in active) ContractCard(session, s, c, offered = false)
            SectionTitle(t(S.offered))
            val offers = s.contracts.filter { it.status == ContractStatus.OFFERED && it.issuer == s.caravan.node }
            if (offers.isEmpty()) Txt(t(S.nothingHere), Type.body(13f))
            for (c in offers) ContractCard(session, s, c, offered = true)
        }
    }
}

@Composable
fun ContractCard(session: GameSession, s: GameState, c: Contract, offered: Boolean) {
    Panel(Modifier.fillMaxWidth().padding(vertical = 3.dp), padding = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt("${t(c.kind.label)} · ${t(Contracts.title(s, c))}", Type.body(15f, FontWeight.Bold))
                Txt(t(Contracts.desc(s, c)), Type.body(13f, color = Pal.textDim))
                Txt("${tf(S.deadline, "d" to n(c.deadline))} · ${tf(S.reward, "r" to n(c.reward))} · ${t(Names.node(s, c.target))}", Type.label(12f, Pal.brass))
            }
            Spacer(Modifier.width(8.dp))
            if (offered) QButton(t(S.accept), { session.act(Action.AcceptContract(c.id)) }, small = true, primary = true)
            else {
                Column {
                    QButton(t(S.deliver), { session.act(Action.DeliverContract(c.id)) }, small = true, enabled = Contracts.canDeliver(s, c), primary = Contracts.canDeliver(s, c))
                    Spacer(Modifier.height(4.dp))
                    QButton(t(S.abandon), { session.act(Action.AbandonContract(c.id)) }, small = true)
                }
            }
        }
    }
}

@Composable
fun HallOverlay(app: AppState, session: GameSession, onClose: () -> Unit) {
    val s = session.observe()
    val db = Content.db
    val m = Engine.market(s)
    val svc = Engine.services(s)
    Overlay(t(S.hall), onClose, help = "crew") {
        ScrollCol(Modifier.weight(1f)) {
            if (Service.HIRE in svc && m != null) {
                SectionTitle(t(L("رجال يطلبون العمل", "People looking for work")))
                if (m.crewForHire.isEmpty()) Txt(t(S.nothingHere), Type.body(13f))
                for (id in m.crewForHire.toList()) {
                    val d = db.crewDef(id)
                    Panel(Modifier.fillMaxWidth().padding(vertical = 3.dp), padding = 10.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Txt("${t(d.name)} — ${t(d.role.label)}", Type.body(15f, FontWeight.Bold))
                                Txt(d.skills.entries.joinToString(" · ") { "${tt(it.key.label)} ${it.value}" }, Type.label(12f))
                                Txt(t(d.bio), Type.body(13f, color = Pal.textDim))
                            }
                            QButton(t(S.hire), { session.act(Action.Hire(id)) }, small = true, sub = "${n(Engine.hireCost(s, id))} · ${t(S.wage)} ${n(d.wage)}")
                        }
                    }
                }
            }
            if (Service.CAMELS in svc && m != null) {
                SectionTitle(t(S.camelMarket))
                for (b in m.camelsForSale.toList()) {
                    val br = db.breed(b)
                    Row(Modifier.fillMaxWidth().padding(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Txt("🐪 ${t(br.name)}", Type.body(14f, FontWeight.SemiBold))
                            Txt("${t(br.desc)} · ${t(S.capacity)} ${br.capacity.roundToInt()} · ${t(S.speed)} ${br.speed}", Type.label(12f))
                        }
                        QButton(t(S.buy), { session.act(Action.BuyCamel(b)) }, small = true, sub = n(Engine.camelPrice(s, b)))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Txt(t(L("إبلك", "Your camels")), Type.label(13f))
                for (c in s.caravan.camels.toList()) {
                    Row(Modifier.fillMaxWidth().padding(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Txt("${t(qafila.content.base.CAMEL_NAMES[c.nameIdx % qafila.content.base.CAMEL_NAMES.size])} — ${t(db.breed(c.breed).name)} (${c.health.roundToInt()}%)", Type.body(13f), Modifier.weight(1f))
                        QButton(t(S.sellCamel), { session.act(Action.SellCamel(c.id)) }, small = true, sub = n(Engine.camelSellPrice(s, c)))
                    }
                }
            }
            if (Service.HEALER in svc) {
                SectionTitle(t(L("المداوي", "Healer")))
                val cost = Engine.healCost(s)
                QButton(tf(S.heal, "c" to n(cost)), { session.act(Action.Heal) }, Modifier.fillMaxWidth(), enabled = cost > 0)
            }
            if (Service.MONEYLENDER in svc) {
                SectionTitle(t(L("الصرّاف", "Money-changer")))
                val limit = Engine.loanLimit(s)
                Txt(t(L("قرض بفائدة ١٠٪ فورًا ثم نحو ١٪ يوميًا. الإفلاس إن طال الدين أو فاق ما تملك.", "Loans cost 10% up front, then about 1% a day. Linger in debt or owe more than you own and you go bankrupt.")), Type.body(13f, color = Pal.textDim))
                KV(t(S.debt), n(s.caravan.debt), if (s.caravan.debt > 0) Pal.dear else Pal.text)
                Row {
                    for (a in listOf(100, 250, 500)) QButton(tf(S.borrow, "a" to n(a)), { session.act(Action.Borrow(a)) }, Modifier.weight(1f).padding(2.dp), small = true, enabled = a <= limit)
                    QButton(tf(S.repay, "a" to n(min(s.caravan.debt, s.caravan.gold))), { session.act(Action.Repay(s.caravan.debt)) }, Modifier.weight(1f).padding(2.dp), small = true, enabled = s.caravan.debt > 0 && s.caravan.gold > 0)
                }
            }
        }
    }
}

@Composable
fun OutfitterOverlay(app: AppState, session: GameSession, onClose: () -> Unit) {
    val s = session.observe()
    val db = Content.db
    val m = Engine.market(s) ?: run { onClose(); return }
    Overlay(t(S.outfitter), onClose, help = "camels") {
        ScrollCol(Modifier.weight(1f)) {
            if (m.itemsForSale.isEmpty()) Txt(t(S.nothingHere), Type.body(13f))
            for (id in m.itemsForSale.toList()) {
                val d = db.item(id)
                Panel(Modifier.fillMaxWidth().padding(vertical = 3.dp), padding = 10.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Txt("${t(d.name)} · ${t(d.category.label)}", Type.body(15f, FontWeight.Bold))
                            Txt(t(d.desc), Type.body(13f, color = Pal.textDim))
                            if (d.weight > 0) Txt("${t(S.weight)} ${d.weight}", Type.label(11.5f))
                        }
                        QButton(t(S.buy), { session.act(Action.BuyItem(id)) }, small = true, sub = n(Engine.itemPrice(s, id)), enabled = s.caravan.gold >= Engine.itemPrice(s, id))
                    }
                }
            }
            if (s.caravan.items.isNotEmpty()) {
                SectionTitle(t(S.owned))
                for (id in s.caravan.items.toList()) {
                    val d = db.item(id)
                    Row(Modifier.fillMaxWidth().padding(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Txt(t(d.name), Type.body(14f), Modifier.weight(1f))
                        QButton(t(S.sell), { session.act(Action.SellItem(id)) }, small = true, sub = n((d.price * 0.45).roundToInt()))
                    }
                }
            }
        }
    }
}

@Composable
fun JournalOverlay(app: AppState, session: GameSession, onClose: () -> Unit) {
    val s = session.observe()
    val db = Content.db
    var tab by remember { mutableStateOf(0) }
    Overlay(t(S.journal), onClose, help = "factions") {
        Tabs(listOf(t(S.log), t(S.rumors), t(S.prices), t(S.factions), t(S.rival)), tab) { tab = it }
        ScrollCol(Modifier.weight(1f)) {
            when (tab) {
                0 -> for (e in s.log.reversed().take(120)) Txt("${t(S.day)} ${n(e.day)} · ${t(e.text)}", Type.body(13f, color = if (e.kind == LogKind.WARN) Pal.dear else Pal.text))
                1 -> {
                    if (s.rumors.isEmpty()) Txt(t(S.nothingHere), Type.body(13f))
                    for (r in s.rumors.reversed()) Row(Modifier.padding(3.dp)) {
                        Txt("★".repeat(r.credibility) + "☆".repeat(3 - r.credibility) + "  ", Type.label(13f, Pal.brass))
                        Txt(t(Rumors.text(s, r)), Type.body(13f))
                    }
                }
                2 -> {
                    for ((node, snap) in s.knownPrices.entries.sortedBy { s.map.hops(s.caravan.node)[it.key] }) {
                        val age = s.day - snap.day
                        Panel(Modifier.fillMaxWidth().padding(vertical = 3.dp), padding = 8.dp) {
                            Txt("${t(Names.node(s, node))} — ${if (age == 0) t(S.today) else tf(S.ageDays, "d" to n(age))}", Type.body(14f, FontWeight.SemiBold))
                            val entries = snap.buy.keys.mapNotNull { g -> db.goodById[g]?.let { gd -> Triple(g, snap.buy[g]!!, snap.sell[g] ?: 0) to (snap.buy[g]!! / gd.basePrice) } }
                            val cheap = entries.sortedBy { it.second }.take(4)
                            val dear = entries.sortedByDescending { it.second }.take(4)
                            Txt("▼ " + cheap.joinToString(" · ") { "${tt(db.good(it.first.first).name)} ${nn(it.first.second)}" }, Type.label(12f, Pal.cheap))
                            Txt("▲ " + dear.joinToString(" · ") { "${tt(db.good(it.first.first).name)} ${nn(it.first.third)}" }, Type.label(12f, Pal.dear))
                        }
                    }
                }
                3 -> for (f in db.factions) {
                    val rep = Calc.rep(s, f.id)
                    Row(Modifier.fillMaxWidth().padding(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Txt(t(f.name), Type.body(14f, color = Color(f.color)), Modifier.width(220.dp))
                        Bar((rep + 100) / 200f, Color(f.color), Modifier.weight(1f).height(8.dp), marker = 0.5f)
                        Txt(" ${n(rep)} ${t(Calc.standing(rep).label)}", Type.label(12f), Modifier.width(120.dp))
                    }
                    Txt(t(f.perks), Type.label(11.5f, Pal.textFaint))
                }
                4 -> {
                    Txt(t(Names.rival(s)), Type.title(20f))
                    KV(t(S.netWorth), "~${n(Rival.netWorth(s))}")
                    KV(t(L("مكانه", "Whereabouts")), t(Names.node(s, s.rival.node)))
                    KV(t(S.grand), s.grand.goods.entries.joinToString(" · ") { (g, q) -> "${tt(db.good(g).name)} ${nn(s.rival.grandDelivered[g] ?: 0)}/${nn(q)}" })
                    if (s.rival.finished) Txt(t(L("أنجز العقد الكبير يوم {d}.", "Completed the grand contract on day {d}.")).replace("{d}", n(s.rival.finishedDay)), Type.body(14f, color = Pal.dear))
                }
            }
        }
    }
}

@Composable
fun PauseMenu(app: AppState, session: GameSession, onClose: () -> Unit) {
    val first = remember { FocusRequester() }
    var confirmAbandon by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    Overlay(t(S.menu), onClose, wide = false) {
        ScrollCol(Modifier.weight(1f)) {
            if (showSettings) { SettingsBody(app, first); QButton(t(S.back), { showSettings = false }, Modifier.fillMaxWidth()); return@ScrollCol }
            QButton(t(S.continueL), onClose, Modifier.fillMaxWidth().padding(3.dp), primary = true, focusRequester = first)
            QButton(t(S.settings), { showSettings = true }, Modifier.fillMaxWidth().padding(3.dp))
            QButton(t(L("دليل القافلة", "Caravan Guide")), { app.guideTopic = "basics" }, Modifier.fillMaxWidth().padding(3.dp))
            QButton(t(S.export), {
                val text = app.saves.encode(session.state)
                app.platform.exportText("qafila-${session.state.config.seedText}-day${session.state.day}.qafila", text) { ok ->
                    app.toast = if (ok) L("صُدّر الموسم.", "Season exported.") else L("لم يُصدَّر.", "Not exported.")
                }
            }, Modifier.fillMaxWidth().padding(3.dp))
            QButton(t(S.saveQuit), { app.leaveToTitle() }, Modifier.fillMaxWidth().padding(3.dp))
            if (!confirmAbandon) QButton(t(S.abandonRun), { confirmAbandon = true }, Modifier.fillMaxWidth().padding(3.dp))
            else Row {
                QButton("${t(S.sure)} ${t(S.confirm)}", { session.act(Action.AbandonRun) }, Modifier.weight(1f).padding(3.dp), color = Pal.bad)
                QButton(t(S.cancel), { confirmAbandon = false }, Modifier.weight(1f).padding(3.dp))
            }
            Spacer(Modifier.height(8.dp))
            Txt("${t(S.seed)}: ${session.state.config.seedText} · ${t(session.state.config.difficulty.label)}", Type.label(12f))
            Txt("${t(L("رمز المشاركة", "Share code"))}: ${qafila.meta.ShareCode.encode(session.state.config)}", Type.label(12f, Pal.cheap))
            Txt(t(S.autosaved), Type.label(11f, Pal.textFaint))
        }
    }
    AutoFocus(first)
}

/** Cargo, water and food with buttons to leave some behind — the way out of an overloaded caravan anywhere. */
@Composable
private fun LoadTab(session: GameSession, s: GameState, overloaded: Boolean) {
    val db = Content.db
    val pct = (Calc.loadRatio(s) * 100).roundToInt()
    KV(t(L("الحمل", "Load")), "${n(pct)}%", if (overloaded) Pal.bad else Pal.text)
    Txt(t(if (overloaded) L("الإبل لا تقوى على المسير بأكثر من ١٦٠٪. بِع في السوق أو اترك شيئًا هنا.", "Camels can't set out above 160%. Sell at a market or leave something here.")
        else L("تركُ البضاعة لا يُرَدّ: لا تعود إليك.", "Leaving goods behind is final: they don't come back.")), Type.label(12f, if (overloaded) Pal.bad else Pal.textFaint))
    Spacer(Modifier.height(6.dp))
    for ((id, lot) in s.caravan.cargo.entries.toList()) {
        if (id.startsWith("__")) continue
        val g = db.goodById[id] ?: continue
        val contract = lot.contract >= 0
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt("${t(g.name)} × ${n(lot.qty)} · ${n((g.weight * lot.qty).roundToInt())} ${t(L("وزن", "wt"))}" +
                (if (contract) " · ${t(L("أمانة عقد", "contract cargo"))}" else ""), Type.body(14f), Modifier.weight(1f))
            QButton(t(L("اترك ١", "Leave 1")), { session.act(Action.Drop(id, 1)) }, small = true, enabled = !contract)
            Spacer(Modifier.width(4.dp))
            QButton(t(L("اترك الكل", "Leave all")), { session.act(Action.Drop(id, lot.qty)) }, small = true, enabled = !contract)
        }
    }
    if (s.caravan.cargo.keys.none { !it.startsWith("__") }) Txt(t(S.nothingHere), Type.body(13f))
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt("💧 ${n(s.caravan.water.roundToInt())}", Type.body(14f), Modifier.weight(1f))
        QButton(t(L("اسكب ١٠", "Pour out 10")), { session.act(Action.Drop(qafila.sim.Engine.WATER, 10)) }, small = true, enabled = s.caravan.water >= 1)
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt("🍞 ${n(s.caravan.food.roundToInt())}", Type.body(14f), Modifier.weight(1f))
        QButton(t(L("اترك ١٠", "Leave 10")), { session.act(Action.Drop(qafila.sim.Engine.FOOD, 10)) }, small = true, enabled = s.caravan.food >= 1)
    }
    Txt(t(L("أمانات العقود لا تُترك إلا بالتخلي عن العقد من لوحة العقود.", "Contract cargo can only be left by abandoning its contract (Contracts).")), Type.label(11.5f, Pal.textFaint))
}
