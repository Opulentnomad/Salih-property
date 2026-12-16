package app.thawani

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun CatSays(mood: Mood, text: String, say: (String) -> Unit, catSize: Int = 110) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Cat(mood, Modifier.size(catSize.dp))
        Bubble(text) { say(text) }
    }
}

/** لعبة: صِل الرقم بصاحبه. */
@Composable
fun MatchGame(say: (String) -> Unit, onDone: (Int) -> Unit) {
    val nums = listOf("997", "998", "911")
    val names = listOf("الإِسعاف 🚑", "الدِّفاعُ المَدَنِيّ 🚒", "الطَّوارِئُ المُوَحَّد 🚨")
    val order = remember { listOf(2, 0, 1) } // ترتيب العرض في العمود الأيمن
    var sel by remember { mutableStateOf<Int?>(null) }
    val done = remember { mutableStateListOf<Int>() }
    var mistakes by remember { mutableIntStateOf(0) }
    var wrongR by remember { mutableStateOf(-1) }
    var msg by remember { mutableStateOf("اِضغَط على الرَّقَم، ثُمَّ على صاحِبِه.") }
    var mood by remember { mutableStateOf(Mood.Think) }
    LaunchedEffect(Unit) { say(msg) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CatSays(mood, msg, say)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                nums.forEachIndexed { i, n ->
                    val ok = i in done
                    KBtn(n, { if (!ok) { sel = i } }, Modifier.fillMaxWidth().heightIn(min = 84.dp),
                        color = if (ok) KC.good else if (sel == i) KC.sun else KC.purple, fg = if (sel == i && !ok) KC.ink else Color.White, size = 30)
                }
            }
            Column(Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                order.forEachIndexed { r, li ->
                    val ok = li in done
                    KBtn(names[li], {
                        val s = sel
                        if (s != null && !ok) {
                            if (s == li) { done.add(li); sel = null; wrongR = -1; mood = Mood.Cheer; msg = "أَحسَنتَ! ${nums[li]} هُوَ ${names[li].dropLast(2)}."; say(msg)
                                if (done.size == 3) onDone(mistakes) }
                            else { mistakes++; wrongR = r; mood = Mood.Worry; msg = "لَيسَ هَذا. حاوِل مَرَّةً أُخرى!"; say(msg) }
                        } else if (s == null) { msg = "اِختَر الرَّقَمَ أَوَّلاً."; mood = Mood.Think }
                    }, Modifier.fillMaxWidth().heightIn(min = 84.dp), color = if (ok) KC.good else if (wrongR == r) KC.bad else Color(0xFF8C7BB5), size = 19)
                }
            }
        }
    }
}

private class Item(val e: String, val name: String, val hazard: Boolean, val tip: String)

/** لعبة: اكتشف الأشياء الخطرة في المطبخ. */
@Composable
fun HazardGame(say: (String) -> Unit, onDone: (Int) -> Unit) {
    val items = remember {
        listOf(
            Item("🍎", "تُفّاحَة", false, ""), Item("🔌", "مَقبَسُ الكَهرَباء", true, "لا أَلمِسُ الكَهرَباء!"), Item("🏀", "كُرَة", false, ""),
            Item("🔥", "نارُ الطَّبخ", true, "النّارُ تَحرِق! أَبتَعِد."), Item("📚", "كُتُب", false, ""), Item("💊", "أَدوِيَة", true, "الدَّواءُ لَيسَ حَلوى!"),
            Item("🥛", "حَليب", false, ""), Item("🔪", "سِكّين", true, "السِّكّينُ لِلكِبارِ فَقَط."), Item("🎨", "أَلوان", false, ""),
            Item("🍲", "قِدرٌ ساخِن", true, "السّاخِنُ يَحرِق!"), Item("🍌", "مَوزَة", false, ""), Item("🔋", "بَطّارِيّاتٌ صَغيرَة", true, "لا أَضَعُها في فَمي.")
        )
    }
    val found = remember { mutableStateListOf<Int>() }
    val tried = remember { mutableStateListOf<Int>() }
    var mistakes by remember { mutableIntStateOf(0) }
    var msg by remember { mutableStateOf("اِضغَط على كُلِّ شَيءٍ خَطِر! عِندَنا 6 أَشياء.") }
    var mood by remember { mutableStateOf(Mood.Think) }
    LaunchedEffect(Unit) { say(msg) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CatSays(mood, msg, say)
        Text("وَجَدتَ ${found.size} مِن 6", color = KC.ink2, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        items.chunked(3).forEachIndexed { r, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEachIndexed { c, it ->
                    val i = r * 3 + c
                    val bg = if (i in found) KC.badSoft else if (i in tried) KC.goodSoft else KC.card
                    Column(Modifier.weight(1f).aspectRatio(.9f).clip(RoundedCornerShape(18.dp)).background(bg).clickable {
                        if (i in found || i in tried) return@clickable
                        if (it.hazard) {
                            found.add(i); mood = Mood.Wow; msg = "صَحيح! ${it.name}: ${it.tip}"; say(msg)
                            if (found.size == 6) onDone(mistakes)
                        } else { tried.add(i); mistakes++; mood = Mood.Happy; msg = "${it.name} آمِن. اِبحَث عَن الخَطِر!"; say(msg) }
                    }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(if (i in found) "⚠️" else it.e, fontSize = 40.sp)
                        Text(if (i in found || i in tried) it.name else "؟", color = KC.ink, fontSize = 13.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/** لعبة: اُخرُج من البيت المحترق عبر مسارٍ آمن. */
@Composable
fun EscapeGame(say: (String) -> Unit, onDone: (Int) -> Unit) {
    val fire = remember { setOf(3 to 1, 2 to 2, 1 to 1, 3 to 3, 1 to 3) }
    var pos by remember { mutableStateOf(4 to 0) }
    var mistakes by remember { mutableIntStateOf(0) }
    var msg by remember { mutableStateOf("اِضغَط على المُربَّعِ المُجاوِرِ لِتَتَحَرَّك. اِبتَعِد عَن النّار 🔥 وصِل إلى البابِ 🚪.") }
    var mood by remember { mutableStateOf(Mood.Wow) }
    var won by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { say(msg) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CatSays(mood, msg, say)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0..4) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0..4) {
                        val cell = r to c
                        val isCat = pos == cell
                        val isDoor = cell == (0 to 4)
                        val bg = when { isDoor -> KC.goodSoft; cell in fire -> KC.badSoft; isCat -> KC.sun.copy(alpha = .5f); else -> KC.card }
                        Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(bg).clickable {
                            if (won || cell == pos) return@clickable
                            val adj = kotlin.math.abs(cell.first - pos.first) + kotlin.math.abs(cell.second - pos.second) == 1
                            if (!adj) { msg = "تَحَرَّك خُطوَةً واحِدَةً فَقَط."; mood = Mood.Think; return@clickable }
                            if (cell in fire) { mistakes++; mood = Mood.Worry; msg = "🔥 النّارُ هُنا! جَرِّب طَريقاً آخَر."; say(msg); return@clickable }
                            pos = cell
                            if (isDoor) { won = true; mood = Mood.Cheer; msg = "خَرَجتَ سالِماً! 🎉 والآنَ نَقِفُ عِندَ نُقطَةِ التَّجَمُّع."; say(msg); onDone(mistakes) }
                            else { mood = Mood.Wow; msg = "أَحسَنتَ! تابِع، وابقَ مُنخَفِضاً." }
                        }, contentAlignment = Alignment.Center) {
                            Text(when { isCat -> "🐱"; isDoor -> "🚪"; cell in fire -> "🔥"; else -> "" }, fontSize = 30.sp)
                        }
                    }
                }
            }
        }
    }
}

private class CallStep(val line: String, val opts: List<Triple<String, Boolean, String>>)

/** تدريب على مكالمة 997 (محاكاة فقط، لا اتصال حقيقي). */
@Composable
fun CallSim(k: KidState, say: (String) -> Unit, onDone: (Int) -> Unit) {
    val nm = k.name.ifBlank { "عَبدالله" }
    val ad = k.addr.ifBlank { "في بَيتِنا، حَيُّ الوُرود، شارِعُ المَلِك، رَقَمُ 5" }
    val steps = remember(nm, ad) {
        listOf(
            CallStep("997، ما هِيَ حالَتُكَ الطّارِئَة؟", listOf(Triple("جَدّي سَقَطَ ولا يَستَيقِظ", true, "سَنُرسِلُ المُساعَدَة."), Triple("أُريدُ أَن أَلعَب", false, "هَذا لَيسَ طارِئاً. الاتِّصالُ لِلمِزاحِ يَشغَلُ المُنقِذين."), Triple("لا أَعرِف", false, "قُل ما حَدَثَ بِكَلِماتٍ بَسيطَة."))),
            CallStep("ما اسمُك؟", listOf(Triple("اسمي $nm", true, "أَهلاً $nm."), Triple("لا أُريدُ أَن أَقول", false, "نَحتاجُ اسمَكَ لِنُساعِدَك."), Triple("سَأُغلِقُ الهاتِف", false, "لا تُغلِق! نَحنُ هُنا لِنُساعِدَك."))),
            CallStep("أَينَ أَنت؟ ما عُنوانُك؟", listOf(Triple(if (k.addr.isBlank()) ad else "عُنواني: $ad", true, "وَصَلَني العُنوان."), Triple("لا أَعرِف", false, "حاوِل أَن تَتَذَكَّر، أَو اقرَأ بِطاقَتَك، أَو اسأَل كَبيراً."), Triple("في مَكانٍ ما", false, "نَحتاجُ عُنواناً واضِحاً لِنَصِلَ إلَيك."))),
            CallStep("هَل يوجَدُ كَبيرٌ مَعَك؟", listOf(Triple("نَعَم، أُمّي بِجانِبي", true, "رائِع! أَعطِها الهاتِفَ إِن أَمكَن."), Triple("لا يوجَدُ أَحَد", true, "لا بَأس، أَنا مَعَك. اِفتَح البابَ إِن كانَ آمِناً، وناد جيرانَك."))),
            CallStep("ابقَ عَلى الخَطِّ ولا تُغلِق حَتّى أَقولَ لَك.", listOf(Triple("حَسَناً، سَأَبقى عَلى الخَطّ", true, "أَحسَنتَ! المُساعَدَةُ في الطَّريق."), Triple("سَأُغلِقُ الآن", false, "لا تُغلِق! لا نَزالُ نَحتاجُ مَعلوماتٍ مِنك."))),
        )
    }
    var i by remember { mutableIntStateOf(0) }
    var mistakes by remember { mutableIntStateOf(0) }
    val log = remember { mutableStateListOf<Pair<Boolean, String>>() } // (isKid, text)
    var note by remember { mutableStateOf("") }
    LaunchedEffect(i) { if (i < steps.size) say(steps[i].line) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFE9A8)).padding(10.dp), contentAlignment = Alignment.Center) {
            Text("⚠️ تَدريبٌ فَقَط: هَذِهِ لَيسَت مُكالَمَةً حَقيقِيَّة", color = KC.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFF2B2140)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("📞 997  ·  الإِسعاف", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            log.forEach { (kid, t) ->
                Box(Modifier.fillMaxWidth(), contentAlignment = if (kid) Alignment.CenterEnd else Alignment.CenterStart) {
                    Text(t, color = if (kid) KC.ink else Color.White, fontSize = 17.sp, lineHeight = 26.sp,
                        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (kid) KC.sun else Color(0xFF4A3F66)).padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
            if (i < steps.size) Text(steps[i].line, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp,
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xFF4A3F66)).padding(horizontal = 12.dp, vertical = 10.dp))
        }
        if (note.isNotEmpty()) Text(note, color = KC.bad, fontSize = 18.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp)
        if (i < steps.size) steps[i].opts.forEach { (t, ok, reply) ->
            KBtn(t, {
                if (ok) {
                    note = ""; log.add(false to steps[i].line); log.add(true to t); say(reply)
                    if (i == steps.lastIndex) { i++; onDone(mistakes) } else i++
                } else { mistakes++; note = reply; say(reply) }
            }, Modifier.fillMaxWidth(), color = Color(0xFF8C7BB5), size = 19)
        }
    }
}

/** إن لم تُكتب البطاقة بعد: يطلب من الأهل كتابتها. */
@Composable
fun NeedCard(onParent: () -> Unit, onSkip: () -> Unit, say: (String) -> Unit) {
    val m = "بِطاقَتُكَ لَم تُكتَبْ بَعد. اطلُب مِن أُمِّكَ أَو أَبيكَ أَن يَكتُبا اسمَكَ وعُنوانَكَ ورَقَمَ جَوّالِهِم."
    LaunchedEffect(Unit) { say(m) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CatSays(Mood.Think, m, say)
        BigEmoji("📇")
        KBtn("🔒 لِلكِبار: اِكتُبوا البِطاقَة", onParent, Modifier.fillMaxWidth(), color = KC.purple)
        KBtn("أُكمِلُ الدَّرسَ الآن", onSkip, Modifier.fillMaxWidth(), color = Color(0xFFEFE8F7), fg = KC.ink)
    }
}
