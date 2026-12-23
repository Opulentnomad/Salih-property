package qafila.app

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import qafila.content.Content
import qafila.core.L
import qafila.meta.Meta

/** Tutorial guidance layer (implemented fully in the meta/modes phase). */
@Composable
fun TutorialLayer(app: AppState, session: GameSession, panel: GamePanel) {}

@Composable
fun KeyBindingsSection(app: AppState) {
    SectionTitle(t(L("لوحة المفاتيح", "Keyboard")))
    Txt(t(L("الأسهم أو WASD للتنقل · Enter/Space للاختيار · Esc للرجوع · Q/E للتبويبات", "Arrows or WASD to move · Enter/Space to select · Esc to go back · Q/E to switch tabs")), Type.body(13f))
}

@Composable
fun RecordsScreen(app: AppState) {
    val p = app.profile
    val db = Content.db
    val first = remember { FocusRequester() }
    var tab by remember { mutableStateOf(0) }
    BackHandlerQ { app.screen = Screen.Title }
    Box(Modifier.fillMaxSize()) {
        DesertBackdrop(hour = 6.5f, caravan = 2)
        Panel(Modifier.align(Alignment.Center).fillMaxWidth(0.9f).fillMaxHeight(0.92f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(t(S.records), Type.title(28f), Modifier.weight(1f))
                QButton(t(S.back), { app.screen = Screen.Title }, small = true, focusRequester = first)
            }
            Tabs(listOf(t(S.history), t(S.achievements), t(S.unlocks), t(S.stats)), tab) { tab = it }
            ScrollCol(Modifier.weight(1f)) {
                when (tab) {
                    0 -> {
                        if (p.history.isEmpty()) Txt(t(S.nothingHere), Type.body())
                        for (h in p.history) Row(Modifier.fillMaxWidth().padding(3.dp)) {
                            Txt(if (h.victory) "✓" else "✗", Type.num(16f, if (h.victory) Pal.good else Pal.dear), Modifier.width(26.dp))
                            Txt("${t(db.caravanById[h.caravan]?.name ?: L(h.caravan, h.caravan))} · ${h.seed} · ${t(qafila.model.Difficulty.valueOf(h.difficulty).label)}", Type.body(14f), Modifier.weight(1f))
                            Txt("${t(S.day)} ${n(h.day)} · ${t(S.score)} ${n(h.score)} · +${n(h.renown)}", Type.label(13f))
                        }
                    }
                    1 -> for (a in db.achievements) {
                        val got = a.id in p.achievements
                        Row(Modifier.fillMaxWidth().padding(3.dp)) {
                            Txt(if (got) "🏅" else "◇", Type.num(16f), Modifier.width(30.dp))
                            Column(Modifier.weight(1f)) {
                                Txt(if (a.hidden && !got) "???" else t(a.name), Type.body(14f, FontWeight.SemiBold, if (got) Pal.brass else Pal.text))
                                Txt(if (a.hidden && !got) t(L("إنجاز خفي", "Hidden achievement")) else t(a.desc), Type.label(12f))
                            }
                            Txt("+${n(a.renown)}", Type.label(12f, Pal.brass))
                        }
                    }
                    2 -> {
                        Txt("${t(S.renown)}: ${n(p.renown)}", Type.title(18f))
                        for (c in db.caravans) KV(t(c.name), if (Meta.caravanUnlocked(p, c.id)) "✓" else t(c.unlockHint))
                        Spacer(Modifier.height(8.dp))
                        for (id in Meta.shopItems(p)) {
                            val label = unlockName(id)
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(2.dp)) {
                                Txt(label, Type.body(14f), Modifier.weight(1f))
                                QButton("${t(S.buy)} ${n(Meta.shopPrice(id))}", { if (Meta.buy(p, id)) app.saveProfile() }, small = true, enabled = p.renown >= Meta.shopPrice(id))
                            }
                        }
                    }
                    3 -> {
                        val lt = p.lifetime
                        KV(t(L("مواسم", "Seasons")), "${n(lt.runs)} (${n(lt.wins)} ✓)")
                        KV(t(L("أيام على الطريق", "Days on the road")), n(lt.days))
                        KV(t(L("مراحل", "Legs")), n(lt.legs))
                        KV(t(L("ربح التجارة", "Trade profit")), n(lt.tradeProfit.toInt()))
                        KV(t(L("مواجهات / انتصارات / خروج سلمي", "Encounters / wins / peaceful exits")), "${n(lt.encounters)} / ${n(lt.victories)} / ${n(lt.peacefulExits)}")
                        KV(t(L("عقود", "Contracts")), n(lt.contracts))
                        KV(t(L("أحداث", "Events")), "${n(lt.events)} (${n(p.eventsSeen.size)}/${n(db.events.size)})")
                        KV(t(L("أفضل نقاط", "Best score")), n(lt.bestScore))
                    }
                }
            }
        }
    }
    AutoFocus(first)
}

@Composable
fun unlockName(id: String): String {
    val db = Content.db
    db.crew.firstOrNull { it.unlock == id }?.let { return "👤 " + t(it.name) }
    db.items.firstOrNull { it.unlock == id }?.let { return "⚒ " + t(it.name) }
    db.contracts.firstOrNull { it.unlock == id }?.let { return "📜 " + t(it.title) }
    db.goods.firstOrNull { it.unlock == id }?.let { return "◈ " + t(it.name) }
    return id
}
