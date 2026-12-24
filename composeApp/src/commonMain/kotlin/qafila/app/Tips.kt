package qafila.app

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import qafila.core.L
import qafila.model.NodeKind
import qafila.sim.Calc
import qafila.state.GameState
import qafila.state.Phase

/**
 * First-time tips: a short card the first time the player meets a system, with a link to its guide page.
 * Seen tips are remembered in the profile; they can be switched off in Settings. Not shown during the
 * guided lesson, which has its own layer; they start once the lesson ends or is skipped.
 */
object Tips {
    class Tip(val id: String, val topic: String, val title: L, val text: L, val shows: (GameState, GamePanel) -> Boolean)

    private fun atNode(s: GameState) = s.phase == Phase.AT_NODE

    val all = listOf(
        Tip("event", "events", L("حدث على الطريق", "Something on the road"),
            L("اختر بحكمة: خيارات الاختبار تُظهر فرصة النجاح، والمقفلة تكتب ما تحتاجه.", "Choose wisely: skill checks show their chance of success, and locked choices say what they need.")) { s, _ -> s.phase == Phase.EVENT },
        Tip("encounter", "combat", L("مواجهة!", "An encounter!"),
            L("اقرأ نيّة الخصم قبل أن تختار. التفاوض والرشوة والفرار والتنازل طرق سلمية للخروج.", "Read the enemy's intent before you choose. Negotiating, bribing, fleeing and surrendering cargo are peaceful ways out.")) { s, _ -> s.phase == Phase.ENCOUNTER },
        Tip("market", "market", L("السوق", "The market"),
            L("▼ رخيصة هنا، ▲ غالية. كل وحدة تشتريها ترفع السعر، فقسّم الصفقات الكبيرة.", "▼ cheap here, ▲ dear. Each unit you buy raises the price, so split big trades.")) { _, p -> p == GamePanel.MARKET },
        Tip("caravan", "crew", L("قافلتك", "Your caravan"),
            L("رجالك ومهاراتهم وإبلك وعُدّتك. تبويب «الحمولة» يتيح لك ترك ما يثقل الإبل.", "Your people, their skills, your camels and gear. The Load tab lets you leave behind what weighs the camels down.")) { _, p -> p == GamePanel.CARAVAN },
        Tip("contracts", "contracts", L("العقود", "Contracts"),
            L("هنا العقد الكبير وأرخص مصادر بضائعه، والعقود الصغيرة التي تموّل طريقك.", "Here is the Grand Contract with the cheapest known sources of its goods, and the small contracts that fund your way.")) { _, p -> p == GamePanel.CONTRACTS },
        Tip("journal", "factions", L("الدفتر", "The journal"),
            L("السجل والشائعات والأسعار المعروفة ومكانتك عند الطوائف وأخبار منافسك.", "The log, rumours, known prices, your standing with the factions and news of your rival.")) { _, p -> p == GamePanel.JOURNAL },
        Tip("low_water", "supplies", L("الماء ينفد", "Water is running low"),
            L("ماؤك يكفي أقل من أربعة أيام. املأ القِرب قبل أن ترحل، واختر دربًا يصل إلى ماء.", "Your water lasts under four days. Fill the skins before you leave, and pick a road that reaches water.")) { s, _ ->
            atNode(s) && s.caravan.water < Calc.waterPerDay(s, s.node.biome, false) * 4
        },
        Tip("overload", "camels", L("الإبل مثقلة", "The camels are overloaded"),
            L("فوق ١٠٠٪ تبطئ القافلة، وفوق ١٦٠٪ لا ترحل. بِع، أو اترك شيئًا من القافلة ← الحمولة.", "Above 100% you slow down; above 160% you can't leave. Sell, or leave something in Caravan → Load.")) { s, _ -> atNode(s) && Calc.loadRatio(s) > 1.0 },
        Tip("sea", "sea", L("دروب البحر", "Sea lanes"),
            L("الدروب ⛵ تُبحر بأجرة، والجزر قد يؤخرك يومًا، والريح تحدد السرعة.", "⛵ lanes are sailed for a fare; low tide can delay you a day, and the wind sets the speed.")) { s, _ ->
            atNode(s) && s.map.routesFrom(s.caravan.node).any { it.sea }
        },
        Tip("pearl", "sea", L("مغاص اللؤلؤ", "A pearl bed"),
            L("اغطس يومًا أو ثلاثة. لا بئر هنا، فاحرص على الماء والمؤونة.", "Dive for one or three days. There's no well here, so watch your water and food.")) { s, _ -> atNode(s) && s.node.kind == NodeKind.PEARL_BANK },
        Tip("great_market", "grand", L("السوق الكبير", "The Great Market"),
            L("هنا تسلّم بضائع العقد الكبير على دفعات، ثم تدفع رسم الميثاق.", "This is where you hand in the Grand Contract's goods, in several trips if you like, then pay the charter fee.")) { s, _ ->
            atNode(s) && s.caravan.node == s.map.greatMarket
        },
        Tip("debt", "money", L("عليك دين", "You're in debt"),
            L("الدين يزيد كل يوم. سدّده عند صرّاف قبل أن يغرقك.", "Debt grows every day. Repay it at a money-changer before it sinks you.")) { s, _ -> atNode(s) && s.caravan.debt > 0 },
        Tip("contraband", "smuggling", L("بضاعة ممنوعة", "Forbidden goods"),
            L("تحمل بضاعة ممنوعة في هذه الأرض؛ قد يفتّشك الحرس.", "You carry goods forbidden in these lands; guards may search you.")) { s, _ -> atNode(s) && qafila.sim.Smuggling.contraband(s).isNotEmpty() },
        Tip("morale", "crew", L("معنويات منخفضة", "Low morale"),
            L("أحد رجالك محبط. الراحة والطعام والأجور في وقتها ترفع المعنويات، ومن ينهار قد يرحل.", "Someone in your crew is downcast. Rest, food and wages on time lift morale; someone who breaks may leave.")) { s, _ ->
            atNode(s) && s.caravan.crew.any { it.morale < 30 }
        },
        Tip("rival", "grand", L("منافسك يتقدم", "Your rival is moving"),
            L("قافلة منافسة تسعى إلى الميثاق نفسه. تابع أخبارها في الدفتر.", "A rival caravan is after the same charter. Follow its news in the Journal.")) { s, _ -> atNode(s) && s.day >= 25 },
    )
}

@Composable
fun TipsLayer(app: AppState, session: GameSession) {
    val s = session.observe()
    if ((s.config.tutorial && s.tutorialStep < qafila.content.Content.db.tutorial.size) || !app.settings.showTips || app.guideTopic != null) return
    val panel = app.gamePanel
    val seen = app.profile.tipsSeen
    @Suppress("UNUSED_VARIABLE") val rev = app.profileRev
    val tip = Tips.all.firstOrNull { it.id !in seen && it.shows(s, panel) } ?: return
    fun done() { app.profile.tipsSeen.add(tip.id); app.saveProfile() }
    Box(Modifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.BottomStart) {
        Panel(Modifier.widthIn(max = 380.dp), padding = 12.dp) {
            Txt("💡 ${t(tip.title)}", Type.body(15f, FontWeight.Bold, Pal.brass))
            Txt(t(tip.text), Type.body(13.5f), Modifier.padding(vertical = 4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                QButton(t(L("فهمت", "Got it")), { done() }, Modifier.weight(1f).padding(2.dp), small = true, primary = true)
                QButton(t(L("المزيد", "More")), { done(); app.guideTopic = tip.topic }, Modifier.weight(1f).padding(2.dp), small = true)
            }
            QButton(t(L("إيقاف التلميحات", "Turn tips off")), { done(); app.updateSettings { it.copy(showTips = false) } }, Modifier.fillMaxWidth().padding(2.dp), small = true)
        }
    }
}
