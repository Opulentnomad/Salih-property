package qafila.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import qafila.core.L
import qafila.core.Lang
import qafila.model.SeasonPhase
import qafila.model.Weather

/** First-launch onboarding: language, then what the game is about, then the guided first season. */
object Onboarding {
    class Page(val art: String, val title: L, val lead: L, val points: List<L>, val season: SeasonPhase = SeasonPhase.SPRING)

    val pages = listOf(
        Page("road", L("أهلًا بك على الدروب", "Welcome to the roads"),
            L("أنت صاحب قافلة في جزيرة العرب. كل موسم رحلة كاملة من ١٣٥ إلى ١٧٠ يومًا.", "You lead a caravan across the Arabian Peninsula. Each season is a complete journey of 135 to 170 days."),
            listOf(L("تبدأ بقليل من الدنانير وبضع إبل ورجال.", "You start with a little coin, a few camels and a small crew."),
                L("الخريطة تتغير كل موسم، فلا يتكرر موسمان.", "The map changes every season, so no two seasons are alike."),
                L("لا حاجة للإنترنت ولا حساب: كل شيء على جهازك.", "No internet or account needed: everything stays on your device."))),
        Page("town", L("هدفك: العقد الكبير", "Your goal: the Grand Contract"),
            L("سلّم بضائع بعينها في السوق الكبير وادفع رسم الميثاق قبل نهاية الموسم.", "Deliver specific goods to the Great Market and pay the charter fee before the season ends."),
            listOf(L("يظهر العقد الكبير في زاوية الخريطة.", "The Grand Contract is shown in the corner of the map."),
                L("يجوز التسليم على دفعات.", "You can deliver in several trips."),
                L("قافلة منافسة تتسابق معك على الميثاق نفسه.", "A rival caravan races you for the same charter."))),
        Page("market", L("التجارة", "Trade"),
            L("اشترِ حيث ترخص البضاعة وبِع حيث تغلو؛ الأرباح تموّل العقد الكبير.", "Buy where goods are cheap and sell where they're dear; the profits fund the Grand Contract."),
            listOf(L("▼ رخيصة هنا، ▲ غالية هنا.", "▼ cheap here, ▲ dear here."),
                L("كل صفقة تحرّك السعر، فقسّم الصفقات الكبيرة.", "Every trade moves the price, so split big deals."),
                L("العقود الصغيرة تجلب مالًا ومكانة عند الطوائف.", "Small contracts bring coin and standing with the factions."))),
        Page("well", L("النجاة في الطريق", "Surviving the road"),
            L("الماء أثمن ما تحمل. راقب في الأعلى عدد الأيام التي يكفيها الماء والمؤونة.", "Water is the most precious thing you carry. Watch how many days your water and food will last, at the top."),
            listOf(L("لكل درب أيام وأرض وخطر وماء لازم.", "Every road shows its days, terrain, danger and the water it needs."),
                L("الإبل تحمل حدًا معينًا؛ الحمولة الزائدة تبطئك.", "Camels carry only so much; an overload slows you down."),
                L("الحر والعواصف تغيّر الطريق.", "Heat and storms change the road.")), SeasonPhase.QAYZ),
        Page("camp", L("رجالك", "Your people"),
            L("لكل رجل دور ومهارة وقصة. مهاراتهم تفتح خيارات في الأحداث.", "Everyone has a role, a skill and a story. Their skills open choices in events."),
            listOf(L("الدليل والحارس والطبّاخ والمفاوض والمداوي والراوية والجمّال.", "Guide, guard, cook, negotiator, healer, scholar and cameleer."),
                L("خيارات الاختبار تُظهر فرصة النجاح قبل أن تختار.", "Skill checks show their chance of success before you choose."),
                L("ادفع الأجور وأرحهم، فمن تنهار معنوياته قد يرحل.", "Pay wages and let them rest; someone whose morale breaks may leave."))),
        Page("raiders", L("مخاطر الطريق", "Dangers on the road"),
            L("قد يعترضك غزاة أو وحوش أو جباة. الخصم يُظهر نيّته قبل كل جولة.", "Raiders, beasts or toll men may stop you. The enemy shows its intent before every round."),
            listOf(L("القتال ليس الطريق الوحيد: فاوض أو ارشُ أو افرّ أو تنازل عن شيء من الحمولة.", "Fighting isn't the only way: negotiate, bribe, flee or give up some cargo."),
                L("الحرّاس يحمونك من الضربات.", "Guards shield you from the blows."))),
        Page("sea", L("بعد الموسم", "After the season"),
            L("كل موسم يمنحك سمعة تفتح بها قوافل ورجالًا ومناطق جديدة، منها ساحل اللؤلؤ.", "Every season earns renown that unlocks new caravans, crew and regions — the Pearl Coast among them."),
            listOf(L("موسم اليوم: بذرة واحدة للجميع.", "The daily season: one seed for everyone."),
                L("سلّم التحديات والإرث للاعبين المتمرسين.", "The challenge ladder and legacies for seasoned players."),
                L("«دليل القافلة» يشرح كل شيء، وتجده دائمًا في القائمة.", "The Caravan Guide explains everything, and it's always in the menu."))),
    )
}

@Composable
fun OnboardingScreen(app: AppState) {
    // page 0 = language; 1..n = story pages; n+1 = ready
    var page by app::onboardingPage
    val last = Onboarding.pages.size + 1
    val first = remember(page) { FocusRequester() }
    fun finish(then: () -> Unit) {
        app.profile.onboardingDone = true
        app.saveProfile()
        then()
    }
    BackHandlerQ { if (page > 0) page-- }
    ShoulderHandler { d -> page = (page + d).coerceIn(0, last) }
    Box(Modifier.fillMaxSize()) {
        DesertBackdrop(hour = 17.6f, caravan = 4)
        Panel(Modifier.align(Alignment.Center).fillMaxWidth(0.94f).fillMaxHeight(0.94f), padding = 16.dp) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (page) {
                    0 -> LanguagePage(app, first)
                    last -> ReadyPage(app, first, ::finish)
                    else -> StoryPage(Onboarding.pages[page - 1])
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (page in 1 until last) QButton(t(L("تخطَّ", "Skip")), { page = last }, small = true)
                Spacer(Modifier.weight(1f))
                for (i in 0..last) Box(Modifier.padding(3.dp).size(if (i == page) 10.dp else 7.dp).clip(CircleShape).background(if (i == page) Pal.brass else Pal.line))
                Spacer(Modifier.weight(1f))
                if (page > 0) QButton(t(S.back), { page-- }, small = true)
                Spacer(Modifier.width(6.dp))
                if (page < last) QButton(t(L("التالي", "Next")), { page++ }, small = true, primary = true, focusRequester = if (page > 0) first else null)
            }
        }
    }
    AutoFocus(first, page)
}

@Composable
private fun LanguagePage(app: AppState, first: FocusRequester) {
    val st = app.settings
    ScrollCol(Modifier.fillMaxSize()) {
        Txt("قافلة · Qafila", Type.title(40f, Pal.sand))
        Txt("اختر لغتك · Choose your language", Type.body(16f))
        Spacer(Modifier.height(10.dp))
        Row {
            QButton("العربية", { app.updateSettings { it.copy(lang = Lang.AR) } }, Modifier.weight(1f).padding(4.dp), selected = st.lang == Lang.AR, focusRequester = first)
            QButton("English", { app.updateSettings { it.copy(lang = Lang.EN) } }, Modifier.weight(1f).padding(4.dp), selected = st.lang == Lang.EN)
        }
        Spacer(Modifier.height(10.dp))
        Txt(t(L("حجم الخط", "Text size")), Type.label(14f))
        Row {
            for ((v, lab) in listOf(0.9f to L("صغير", "Small"), 1f to L("عادي", "Normal"), 1.15f to L("كبير", "Large"), 1.3f to L("أكبر", "Larger")))
                QButton(t(lab), { app.updateSettings { it.copy(textScale = v) } }, Modifier.weight(1f).padding(4.dp), small = true, selected = kotlin.math.abs(st.textScale - v) < 0.01f)
        }
        Spacer(Modifier.height(6.dp))
        Txt(t(L("يمكنك تغيير هذا لاحقًا من الإعدادات.", "You can change this later in Settings.")), Type.label(12.5f, Pal.textFaint))
    }
}

@Composable
private fun StoryPage(p: Onboarding.Page) {
    Row(Modifier.fillMaxSize()) {
        Canvas(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(10.dp))) {
            Art.eventArt(this, p.art, p.art.length * 7L + 3, Weather.CLEAR, p.season)
        }
        Spacer(Modifier.width(14.dp))
        ScrollCol(Modifier.weight(1.2f).fillMaxHeight()) {
            Txt(t(p.title), Type.title(28f))
            Spacer(Modifier.height(6.dp))
            Txt(t(p.lead), Type.body(16.5f, FontWeight.SemiBold, Pal.sand))
            Spacer(Modifier.height(8.dp))
            for (pt in p.points) Row(Modifier.padding(vertical = 3.dp)) {
                Txt("•", Type.body(16f, color = Pal.brass), Modifier.width(18.dp))
                Txt(t(pt), Type.body(15f), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ReadyPage(app: AppState, first: FocusRequester, finish: (() -> Unit) -> Unit) {
    ScrollCol(Modifier.fillMaxSize()) {
        Txt(t(L("جاهز للانطلاق؟", "Ready to set out?")), Type.title(30f))
        Spacer(Modifier.height(6.dp))
        Txt(t(L("أنصحك بالموسم التعليمي: يمشي معك خطوة بخطوة في أول رحلة، ثم تكمل الموسم بنفسك.",
            "I recommend the guided season: it walks you through your first journey step by step, then you carry on yourself.")), Type.body(15f))
        Spacer(Modifier.height(10.dp))
        QButton(t(L("ابدأ الموسم التعليمي (مُوصى به)", "Start the guided season (recommended)")), { finish { app.startTutorial() } },
            Modifier.fillMaxWidth().padding(vertical = 3.dp), primary = true, focusRequester = first)
        QButton(t(L("ابدأ موسمًا عاديًا", "Start a normal season")), { finish { app.screen = Screen.NewRun(false) } }, Modifier.fillMaxWidth().padding(vertical = 3.dp))
        QButton(t(L("افتح دليل القافلة", "Open the Caravan Guide")), { finish { app.screen = Screen.Title; app.guideTopic = "basics" } }, Modifier.fillMaxWidth().padding(vertical = 3.dp))
        QButton(t(L("إلى القائمة الرئيسية", "To the main menu")), { finish { app.screen = Screen.Title } }, Modifier.fillMaxWidth().padding(vertical = 3.dp))
    }
}
