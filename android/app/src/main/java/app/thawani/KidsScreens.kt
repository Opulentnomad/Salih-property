package app.thawani

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun KidsApp(app: AppState, speaker: Speaker) {
    val k = app.kid
    val say = { t: String -> if (k.sound && speaker.arabicOk) speaker.speak(spoken(t), app.rate * .85f) }
    BackHandler(enabled = k.help || k.gate || k.stack.size > 1) {
        when { k.help -> k.help = false; k.gate -> k.gate = false; else -> { speaker.stop(); k.back() } }
    }
    Box(Modifier.fillMaxSize().background(KC.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            when (val d = k.current) {
                KDest.Home -> KidHome(app, say)
                is KDest.LessonD -> LessonScreen(app, d.id, say, speaker)
                KDest.Album -> AlbumScreen(app)
                KDest.Parent -> ParentScreen(app, speaker)
            }
        }
        if (k.help) KidHelp { k.help = false }
        if (k.gate) ParentGate(onPass = { k.gate = false; k.go(KDest.Parent) }, onClose = { k.gate = false })
    }
}

@Composable
private fun RoundBtn(label: String, onClick: () -> Unit, bg: Color = Color.White) {
    Box(Modifier.size(52.dp).clip(CircleShape).background(bg).border(2.dp, KC.line, CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) { Text(label, fontSize = 22.sp) }
}

@Composable
private fun TopRow(title: String, onBack: (() -> Unit)?, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onBack != null) RoundBtn("→", onBack)
        Text(title, color = KC.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun KidHome(app: AppState, say: (String) -> Unit) {
    val k = app.kid
    val nxt = k.next
    val greet = (if (k.name.isNotBlank()) "أَهلاً يا ${k.name}! " else "أَهلاً يا صَديقي! ") +
        (if (nxt != null) "دَرسُنا التّالي: ${nxt.title}" else "أَنتَ بَطَلٌ! أَنهَيتَ كُلَّ الدُّروس.")
    Column(Modifier.fillMaxSize()) {
        TopRow("ثَواني للأَطفال", null) {
            RoundBtn("🆘", { k.help = true }, KC.badSoft)
            RoundBtn("🏅", { k.go(KDest.Album) })
            RoundBtn("🔒", { k.gate = true })
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Cat(if (k.allDone) Mood.Cheer else Mood.Happy, Modifier.size(130.dp))
            Bubble(greet) { say(greet) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(16.dp).clip(RoundedCornerShape(99.dp)).background(Color(0xFFEBDDBF))) {
                    Box(Modifier.fillMaxWidth(k.doneCount / Kids.lessons.size.toFloat().coerceAtLeast(1f)).height(16.dp).clip(RoundedCornerShape(99.dp)).background(KC.good))
                }
                Text("${k.doneCount}/${Kids.lessons.size}", color = KC.ink, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            }
            val bias = listOf(0f, .55f, 0f, -.55f)
            Kids.lessons.forEachIndexed { i, l ->
                val st = k.stars[l.id] ?: 0
                val isNext = nxt?.id == l.id
                Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = BiasAlignment(bias[i % 4], 0f)) {
                    Column(Modifier.clickable { say(l.title); k.start(l.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(if (isNext) 100.dp else 88.dp).clip(CircleShape).background(if (st > 0) l.color else l.color.copy(alpha = .85f))
                            .border(if (isNext) 6.dp else 3.dp, if (isNext) KC.sun else Color.White, CircleShape), contentAlignment = Alignment.Center) {
                            Text(l.emoji, fontSize = if (isNext) 46.sp else 40.sp)
                        }
                        Text("${l.no}. ${l.title}", color = KC.ink, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, textAlign = TextAlign.Center)
                        if (st > 0) Stars(st, 18) else if (isNext) Text("ابدَأ هُنا 👆", color = KC.purple, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
            KSpacer(24)
        }
    }
}

@Composable
fun LessonScreen(app: AppState, id: String, say: (String) -> Unit, speaker: Speaker) {
    val k = app.kid
    val lesson = remember(id) { Kids.lesson(id) }
    val steps = remember(id, k.cardReady, k.pass) { lesson.steps(k) }
    val idx = (k.stepIdx[id] ?: 0).coerceAtLeast(0)
    val finished = idx >= steps.size
    fun next(m: Int = 0) { k.mist[id] = (k.mist[id] ?: 0) + m; k.stepIdx[id] = idx + 1; speaker.stop() }
    Column(Modifier.fillMaxSize()) {
        TopRow(lesson.title, { speaker.stop(); k.back() }) { if (!finished) Text("${idx + 1}/${steps.size}", color = KC.ink2, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(10.dp).clip(RoundedCornerShape(99.dp)).background(Color(0xFFEBDDBF))) {
            Box(Modifier.fillMaxWidth(((if (finished) steps.size else idx) / steps.size.toFloat()).coerceIn(0.02f, 1f)).height(10.dp).clip(RoundedCornerShape(99.dp)).background(lesson.color))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (finished) Reward(app, lesson, k.mist[id] ?: 0, say) else androidx.compose.runtime.key(id, idx) {
                when (val s = steps[idx]) {
                    is KStep.Talk -> TalkStep(s, say) { next() }
                    is KStep.Quiz -> QuizStep(s, say) { next(it) }
                    is KStep.Sort -> SortStep(s, say) { next(it) }
                    is KStep.Game -> if (s.kind == "needcard") NeedCard({ k.gate = true }, { next() }, say) else {
                        var fin by remember { mutableStateOf<Int?>(null) }
                        val done = { m: Int -> if (fin == null) fin = m }
                        when (s.kind) {
                            "match" -> MatchGame(say, done)
                            "hazard" -> HazardGame(say, done)
                            "escape" -> EscapeGame(say, done)
                            else -> CallSim(k, say, done)
                        }
                        fin?.let { m -> KBtn("أَحسَنتَ! التّالي ←", { next(m) }, Modifier.fillMaxWidth(), color = KC.good) }
                    }
                }
            }
            KSpacer(16)
        }
    }
}

@Composable
private fun TalkStep(s: KStep.Talk, say: (String) -> Unit, onNext: () -> Unit) {
    val all = s.text + " " + s.bullets.joinToString(". ")
    LaunchedEffect(s) { say(all) }
    Cat(s.mood, Modifier.size(140.dp))
    BigEmoji(s.big)
    Bubble(s.text, s.bullets) { say(all) }
    KBtn("التّالي ←", onNext, Modifier.fillMaxWidth(), color = KC.purple)
}

@Composable
private fun QuizStep(s: KStep.Quiz, say: (String) -> Unit, onDone: (Int) -> Unit) {
    var wrong by remember { mutableStateOf(setOf<Int>()) }
    var solved by remember { mutableStateOf(false) }
    LaunchedEffect(s) { say(s.q) }
    Cat(if (solved) Mood.Cheer else if (wrong.isNotEmpty()) Mood.Worry else Mood.Think, Modifier.size(120.dp))
    BigEmoji(s.big, 64)
    Bubble(s.q) { say(s.q) }
    s.opts.forEachIndexed { i, o ->
        val col = when { solved && i == s.ans -> KC.good; i in wrong -> KC.bad; else -> Color(0xFF8C7BB5) }
        KBtn(o, { if (!solved && i !in wrong) { if (i == s.ans) { solved = true; say("صَحيح! " + s.why) } else { wrong = wrong + i; say("حاوِل مَرَّةً أُخرى") } } },
            Modifier.fillMaxWidth(), color = col, size = 20)
    }
    if (wrong.isNotEmpty() && !solved) Text("حاوِل مَرَّةً أُخرى 💪", color = KC.bad, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    if (solved) {
        KCard(Modifier.fillMaxWidth(), color = KC.goodSoft, border = KC.good) { Text("✅ " + s.why, color = KC.ink, fontSize = 19.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp, modifier = Modifier.padding(14.dp)) }
        KBtn("التّالي ←", { onDone(if (wrong.isEmpty()) 0 else 1) }, Modifier.fillMaxWidth(), color = KC.good)
    }
}

@Composable
private fun SortStep(s: KStep.Sort, say: (String) -> Unit, onDone: (Int) -> Unit) {
    var i by remember { mutableIntStateOf(0) }
    var mistakes by remember { mutableIntStateOf(0) }
    var hint by remember { mutableStateOf("") }
    LaunchedEffect(s) { say(s.prompt) }
    val item = s.items.getOrNull(i)
    Cat(if (hint.isNotEmpty()) Mood.Worry else Mood.Think, Modifier.size(110.dp))
    Bubble(s.prompt) { say(s.prompt) }
    Text("${minOf(i + 1, s.items.size)} / ${s.items.size}", color = KC.ink2, fontWeight = FontWeight.Bold, fontSize = 17.sp)
    if (item != null) {
        KCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                BigEmoji(item.emoji, 64)
                Text(item.text, color = KC.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, lineHeight = 36.sp)
            }
        }
        if (hint.isNotEmpty()) Text(hint, color = KC.bad, fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        listOf(false to s.left, true to s.right).forEach { (isRight, label) ->
            KBtn(label, {
                if (item.right == isRight) { hint = ""; if (i + 1 >= s.items.size) onDone(mistakes) else i++ }
                else { mistakes++; hint = "فَكِّر مَرَّةً أُخرى 🤔"; say("فَكِّر مَرَّةً أُخرى") }
            }, Modifier.fillMaxWidth(), color = if (isRight) Color(0xFFE0523F) else KC.good, size = 20)
        }
    }
}

@Composable
private fun Reward(app: AppState, lesson: KLesson, mistakes: Int, say: (String) -> Unit) {
    val k = app.kid
    val stars = if (mistakes == 0) 3 else if (mistakes <= 2) 2 else 1
    LaunchedEffect(lesson.id) { k.finish(lesson.id, stars); say("أَحسَنتَ! حَصَلتَ عَلى مُلصَقِ ${lesson.sticker}") }
    Cat(Mood.Cheer, Modifier.size(150.dp))
    Text("🎉 أَحسَنتَ!", color = KC.ink, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
    Stars(stars, 44)
    KCard(Modifier.fillMaxWidth(), color = Color(0xFFFFF3C4), border = KC.sun) {
        Column(Modifier.padding(18.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("مُلصَقٌ جَديد!", color = KC.ink2, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Box(Modifier.size(96.dp).clip(CircleShape).background(lesson.color), contentAlignment = Alignment.Center) { Text(lesson.emoji, fontSize = 50.sp) }
            Text(lesson.sticker, color = KC.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
    val nx = Kids.lessons.firstOrNull { it.id != lesson.id && (k.stars[it.id] ?: 0) == 0 }
    if (nx != null) KBtn("الدَّرسُ التّالي: ${nx.title} ←", { k.back(); k.start(nx.id) }, Modifier.fillMaxWidth(), color = KC.purple)
    else KBtn("🏅 اِفتَح الأَلبوم وشَهادَتي", { k.back(); k.go(KDest.Album) }, Modifier.fillMaxWidth(), color = KC.good)
    KBtn("الخَريطَة", { k.back() }, Modifier.fillMaxWidth(), color = Color(0xFFEFE8F7), fg = KC.ink)
}

@Composable
fun AlbumScreen(app: AppState) {
    val k = app.kid
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        TopRow("أَلبومُ المُلصَقات", { k.back() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("جَمَعتَ ${k.doneCount} مِن ${Kids.lessons.size}", color = KC.ink2, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Kids.lessons.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { l ->
                        val st = k.stars[l.id] ?: 0
                        KCard(Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(70.dp).clip(CircleShape).background(if (st > 0) l.color else Color(0xFFE3DDEA)), contentAlignment = Alignment.Center) { Text(if (st > 0) l.emoji else "🔒", fontSize = 34.sp) }
                                Text(if (st > 0) l.sticker else "؟؟؟", color = KC.ink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, textAlign = TextAlign.Center)
                                if (st > 0) Stars(st, 14)
                            }
                        }
                    }
                }
            }
            if (k.allDone) {
                val bmp = remember(k.name) { makeCertificate(k.name.ifBlank { "بَطَلُ ثَواني" }, java.text.SimpleDateFormat("yyyy/MM/dd", java.util.Locale.US).format(java.util.Date())) }
                Image(bmp.asImageBitmap(), "شهادة", Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)))
                KBtn("🎓 مُشارَكَةُ الشَّهادَة", { ctx.shareCertificate(bmp, "شهادة ثواني: أتمّ ${k.name.ifBlank { "طفلنا" }} دروس السلامة التسعة 🏅") }, Modifier.fillMaxWidth(), color = KC.good)
            } else Text("أَنهِ الدُّروسَ التِّسعَةَ لِتَحصُلَ عَلى شَهادَتِك 🎓", color = KC.ink2, fontSize = 18.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun ParentScreen(app: AppState, speaker: Speaker) {
    val k = app.kid
    val ctx = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        TopRow("لَوحَةُ الأَهل", { k.back() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📇 بِطاقَةُ الطِّفل", color = KC.ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text("يَحفَظُها طِفلُكُم في الدَّرسِ الأَوَّل ويَتَدَرَّبُ عَلَيها في مُكالَمَةِ التَّدريب. تُحفَظُ عَلى هَذا الجِهازِ فَقَط.", color = KC.ink2, fontSize = 15.sp, lineHeight = 22.sp)
                    listOf(Triple("name", "اسمُ الطِّفل", KeyboardType.Text), Triple("addr", "العُنوان (الحَيّ والشّارِع)", KeyboardType.Text), Triple("phone", "رَقَمُ جَوّالِ الأَهل", KeyboardType.Phone), Triple("pass", "كَلِمَةُ السِّرِّ العائِلِيّة (اختِياري)", KeyboardType.Text)).forEach { (key, label, kt) ->
                        var v by remember(key) { mutableStateOf(when (key) { "name" -> k.name; "addr" -> k.addr; "phone" -> k.phone; else -> k.pass }) }
                        OutlinedTextField(v, { v = it; k.setCard(key, it) }, label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = kt))
                    }
                }
            }
            KCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📈 تَقَدُّمُ الطِّفلِ وتَمارينُ البَيت", color = KC.ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Kids.lessons.forEach { l ->
                        val st = k.stars[l.id] ?: 0
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(KC.bg).padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${l.emoji} ${l.no}. ${l.title}", color = KC.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                if (st > 0) Stars(st, 16) else Text("لَم يَبدَأ", color = KC.ink2, fontSize = 14.sp)
                            }
                            Text("تَمرينٌ في البَيت: " + l.drill, color = KC.ink2, fontSize = 14.sp, lineHeight = 21.sp)
                        }
                    }
                    KBtn("إرسالُ التَّقَدُّم (واتساب)", { ctx.shareText("تقدّم ${k.name.ifBlank { "طفلنا" }} في «ثواني للأطفال»: أنهى ${k.doneCount} من ${Kids.lessons.size} دروس.") }, Modifier.fillMaxWidth(), color = KC.good, size = 18)
                }
            }
            KCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("⚙️ الإِعدادات", color = KC.ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("قِراءَةُ الدُّروسِ بِالصَّوت", color = KC.ink, fontSize = 18.sp, modifier = Modifier.weight(1f)); Switch(k.sound, { k.updSound(it) })
                    }
                    if (!speaker.arabicOk) Text("⚠️ لَم نَجِد صَوتاً عَرَبِيّاً في جِهازِك. ثَبِّتهُ مِن إِعداداتِ «تَحويلِ النَّصِّ إِلى كَلام» ثُمَّ أَعِد فَتحَ التَّطبيق.", color = KC.bad, fontSize = 15.sp, lineHeight = 22.sp)
                    KBtn("تَصفيرُ تَقَدُّمِ الطِّفل", { confirmReset = true }, Modifier.fillMaxWidth(), color = Color(0xFFEFE8F7), fg = KC.ink, size = 18)
                    if (confirmReset) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KBtn("نَعَم، صَفِّر", { k.resetProgress(); confirmReset = false }, Modifier.weight(1f), color = KC.bad, size = 18)
                        KBtn("إِلغاء", { confirmReset = false }, Modifier.weight(1f), color = Color(0xFFEFE8F7), fg = KC.ink, size = 18)
                    }
                }
            }
            KCard(Modifier.fillMaxWidth(), color = Color(0xFFFFF4D9), border = Color(0xFFEDD08A)) {
                Text("🛡️ لا حِساباتَ ولا إِعلاناتَ ولا مُشتَرَياتٍ ولا تَتَبُّع، وكُلُّ البَياناتِ تَبقى عَلى الجِهاز. الطِّفلُ في هَذا الوَضعِ لا يُعالِج: يَتَعَرَّفُ عَلى الخَطَرِ ويَطلُبُ كَبيراً ويَتَّصِل. المُحتَوى لَم يُراجِعهُ بَعدُ مُختَصٌّ في سَلامَةِ الطِّفل؛ راجِعوهُ قَبلَ الاعتِمادِ عَلَيه.", color = KC.ink, fontSize = 15.sp, lineHeight = 23.sp, modifier = Modifier.padding(14.dp))
            }
            KBtn("الخُروجُ مِن وَضعِ الأَطفال", { app.exitKid() }, Modifier.fillMaxWidth(), color = KC.purple)
            KSpacer(16)
        }
    }
}
