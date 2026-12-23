package qafila.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import qafila.content.*
import qafila.core.L
import qafila.model.Weather
import qafila.sim.*
import qafila.state.*
import kotlin.math.roundToInt

object Describe {
    private val db get() = Content.db
    fun cond(c: Cond): L = when (c) {
        is Cond.HasRole -> L("يتطلب {r}", "Needs a {r}").fill("r" to c.role.label)
        is Cond.HasCrew -> L("يتطلب {n}", "Needs {n}").fill("n" to Names.crew(c.crew))
        is Cond.HasItem -> L("يتطلب {i}", "Needs {i}").fill("i" to (db.itemById[c.item]?.name ?: L(c.item, c.item)))
        is Cond.LacksItem -> L("دون {i}", "Without {i}").fill("i" to (db.itemById[c.item]?.name ?: L(c.item, c.item)))
        is Cond.GoldAtLeast -> L("يتطلب {g} دينار", "Needs {g} dinars").fillRaw("g" to "${c.gold}")
        is Cond.DebtAtLeast -> L("عليك دين {g} دينار على الأقل", "You owe at least {g} dinars").fillRaw("g" to "${c.debt}")
        is Cond.HasGood -> L("يتطلب {q} {g}", "Needs {q} {g}").fill("g" to Names.good(c.good)).fillRaw("q" to "${c.qty}")
        is Cond.HasCategory -> L("يتطلب {q} من {c}", "Needs {q} {c}").fill("c" to c.category.label).fillRaw("q" to "${c.qty}")
        is Cond.CargoAtLeast -> L("يتطلب حمولة", "Needs cargo")
        is Cond.WaterAtLeast -> L("يتطلب {n} ماء", "Needs {n} water").fillRaw("n" to "${c.units}")
        is Cond.FoodAtLeast -> L("يتطلب {n} مؤونة", "Needs {n} provisions").fillRaw("n" to "${c.units}")
        is Cond.RepAtLeast -> L("مكانة عند {f} ≥ {n}", "Standing with {f} ≥ {n}").fill("f" to Names.faction(c.faction)).fillRaw("n" to "${c.value}")
        is Cond.RepBelow -> L("مكانة عند {f} < {n}", "Standing with {f} < {n}").fill("f" to Names.faction(c.faction)).fillRaw("n" to "${c.value}")
        is Cond.CamelsAtLeast -> L("يتطلب {n} إبل", "Needs {n} camels").fillRaw("n" to "${c.n}")
        is Cond.SkillAtLeast -> L("{s} ≥ {n}", "{s} ≥ {n}").fill("s" to c.skill.label).fillRaw("n" to "${c.value}")
        is Cond.CrewAtLeast -> L("يتطلب {n} من الرجال", "Needs {n} crew").fillRaw("n" to "${c.n}")
        is Cond.HasFlag -> L("يتطلب ما فعلته سابقًا", "Depends on an earlier choice")
        is Cond.MoraleAtLeast -> L("معنويات ≥ {n}", "Morale ≥ {n}").fillRaw("n" to "${c.value}")
        is Cond.AnyOf -> c.conds.map { cond(it) }.let { parts -> L(parts.joinToString(" أو ") { it.ar }, parts.joinToString(" or ") { it.en }) }
        else -> L("شرط", "Condition")
    }
}

@Composable
fun EventOverlay(app: AppState, session: GameSession) {
    val s = session.observe()
    val inst = s.event ?: return
    val def = Content.db.eventById[inst.event] ?: return
    val first = remember(inst.event, inst.chosen) { FocusRequester() }
    val biome = Events.currentBiome(s)
    LaunchedEffect(inst.event) { app.audio.play("event") }
    Overlay(t(def.title), null) {
        Row(Modifier.weight(1f)) {
            BoxWithConstraints(Modifier.weight(1f)) { val artH = (maxHeight * 0.45f).coerceAtLeast(160.dp); Column(Modifier.fillMaxSize()) {
                Canvas(Modifier.fillMaxWidth().height(artH).clip(RoundedCornerShape(8.dp))) {
                    Art.eventArt(this, def.art, qafila.core.Rng.hashString(def.id), s.weather[biome] ?: Weather.CLEAR, s.seasonPhase())
                }
                Spacer(Modifier.height(10.dp))
                ScrollCol(Modifier.weight(1f)) {
                    Txt(t(Events.text(s, def.text, inst.actor)), Type.body(17f))
                    if (inst.chosen >= 0) {
                        Spacer(Modifier.height(10.dp))
                        PatternBand(Modifier.fillMaxWidth(0.4f).height(8.dp))
                        Spacer(Modifier.height(6.dp))
                        inst.outcomeText?.let { Txt(t(it), Type.body(17f, FontWeight.SemiBold, if (inst.success) Pal.sand else Pal.dear)) }
                    }
                }
            } }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.width(380.dp)) {
                if (inst.chosen < 0) ScrollCol(Modifier.weight(1f)) {
                    for ((i, ch) in def.choices.withIndex()) {
                        val ok = Events.choiceAvailable(s, ch)
                        if (!ok && ch.hiddenIfLocked) continue
                        val sub = buildList {
                            ch.check?.let { add("${t(it.skill.label)}: ${tf(S.chance, "p" to n((Calc.checkChance(s, it.skill, it.difficulty) * 100).roundToInt()))}") }
                            if (!ok) addAll(ch.requires.filter { !Events.eval(s, it) }.map { t(Describe.cond(it)) })
                        }.joinToString(" · ").ifBlank { null }
                        QButton(t(Events.text(s, ch.label, inst.actor)), { app.audio.play("click"); session.act(Action.Choose(i)) }, Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            enabled = ok, sub = sub, focusRequester = if (i == def.choices.indexOfFirst { Events.choiceAvailable(s, it) }) first else null)
                    }
                } else {
                    for (e in inst.effectsSummary) Chip(t(e), if (t(e).contains("−") || t(e).contains("-")) Pal.dear else Pal.good, Modifier.padding(2.dp))
                    Spacer(Modifier.weight(1f))
                    QButton(t(S.continueL), { session.act(Action.Continue) }, Modifier.fillMaxWidth(), primary = true, focusRequester = first)
                }
            }
        }
    }
    AutoFocus(first, inst.chosen)
}

@Composable
fun EncounterOverlay(app: AppState, session: GameSession) {
    val s = session.observe()
    val enc = s.encounter ?: return
    val def = Content.db.enemyById[enc.enemy] ?: return
    val first = remember(enc.round, enc.finished) { FocusRequester() }
    LaunchedEffect(enc.enemy) { app.audio.play("danger") }
    Overlay("${t(def.name)} — ${t(def.kind.label)}", null) {
        Row(Modifier.weight(1f)) {
            BoxWithConstraints(Modifier.weight(1f)) { val artH = (maxHeight * 0.42f).coerceAtLeast(150.dp); Column(Modifier.fillMaxSize()) {
                Canvas(Modifier.fillMaxWidth().height(artH).clip(RoundedCornerShape(8.dp))) {
                    Art.eventArt(this, def.art, qafila.core.Rng.hashString(def.id), s.weather[Events.currentBiome(s)] ?: Weather.CLEAR, s.seasonPhase())
                }
                Txt(t(def.desc), Type.body(14f, color = Pal.textDim))
                Spacer(Modifier.height(6.dp))
                Txt("${t(S.hp)} ${n(enc.hp.coerceAtLeast(0.0).roundToInt())}/${n(enc.maxHp.roundToInt())}", Type.label(12f)); Bar((enc.hp / enc.maxHp).toFloat(), Pal.bad)
                Txt("${t(S.resolve)} ${n(enc.resolve.coerceAtLeast(0.0).roundToInt())}/${n(enc.maxResolve.roundToInt())}", Type.label(12f)); Bar((enc.resolve / enc.maxResolve).toFloat(), Pal.dear)
                Spacer(Modifier.height(6.dp))
                if (!enc.finished) Panel(padding = 8.dp) {
                    Txt("${t(S.intent)}: ${t(enc.intent.label)}", Type.body(15f, FontWeight.Bold, Pal.dear))
                    Txt(t(Combat.intentPreview(s)), Type.label(13f))
                }
                Spacer(Modifier.height(6.dp))
                ScrollCol(Modifier.weight(1f)) { for (l in enc.log.takeLast(8).reversed()) Txt("• ${t(l)}", Type.label(12.5f)) }
            } }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.width(400.dp)) {
                if (!enc.finished) {
                    Txt(t(L("حرّاسك", "Your guards")), Type.label(13f))
                    val guards = Combat.guards(s)
                    if (guards.isEmpty()) Txt(t(L("لا حرّاس قادرون — أنت في المواجهة.", "No able guards — you face them yourself.")), Type.label(12f, Pal.dear))
                    for (g in guards) Row(verticalAlignment = Alignment.CenterVertically) {
                        Txt(t(Names.crew(g.id)), Type.label(12f), Modifier.width(150.dp))
                        Bar((g.health / 100).toFloat(), Pal.good, Modifier.weight(1f).height(7.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    ScrollCol(Modifier.weight(1f)) {
                        val moves = Combat.moves(s)
                        for ((i, mv) in moves.withIndex()) {
                            val (move, who) = mv
                            val label = who?.let { "${t(Names.crew(it))}: ${t(move.label)}" } ?: t(move.label)
                            val sub = when (move) {
                                CombatMove.NEGOTIATE -> tf(S.chance, "p" to n((Combat.negotiateChance(s) * 100).roundToInt()))
                                CombatMove.FLEE -> tf(S.chance, "p" to n((Combat.fleeChance(s) * 100).roundToInt()))
                                CombatMove.BRIBE -> Combat.bribeCost(s)?.let { if (def.kind == EnemyKind.BEAST) "${n(it)} ${t(S.food)}" else "${n(it)} ${t(S.dinarsShort)}" }
                                CombatMove.SURRENDER -> if (def.kind == EnemyKind.BEAST) t(L("تترك ٤٠٪ من المؤونة", "Leave 40% of provisions")) else t(L("تخسر ٣٠٪ من الحمولة و١٠٪ من المال", "Lose 30% of cargo and 10% of coin"))
                                CombatMove.SHIELD -> t(L("يقلل الضرر القادم ٦٠٪", "Cuts incoming damage 60%"))
                                CombatMove.INTIMIDATE -> t(L("يكسر عزيمتهم", "Breaks their resolve"))
                                CombatMove.FEINT -> t(L("يلغي حركتهم القادمة", "Cancels their next move"))
                                CombatMove.RALLY -> t(L("معنويات وعلاج خفيف", "Morale and light healing"))
                                else -> null
                            }
                            val peaceful = move in setOf(CombatMove.NEGOTIATE, CombatMove.BRIBE, CombatMove.FLEE, CombatMove.SURRENDER)
                            QButton(label, { app.audio.play(if (peaceful) "click" else "strike"); session.act(Action.Combat(move, who)) }, Modifier.fillMaxWidth().padding(vertical = 2.dp), small = true,
                                sub = sub, color = if (peaceful) Pal.cheap else null, focusRequester = if (i == 0) first else null)
                        }
                    }
                } else {
                    Txt(t(Combat.outcomeLabel(enc.outcome!!)), Type.title(26f, if (enc.outcome == EncounterOutcome.DEFEATED) Pal.bad else Pal.brass))
                    for (l in enc.lootSummary) Chip(t(l), if (t(l).contains("−")) Pal.dear else Pal.good, Modifier.padding(2.dp))
                    Spacer(Modifier.weight(1f))
                    QButton(t(S.continueL), { session.act(Action.Continue) }, Modifier.fillMaxWidth(), primary = true, focusRequester = first)
                }
            }
        }
    }
    AutoFocus(first, enc.round * 10 + if (enc.finished) 1 else 0)
}
