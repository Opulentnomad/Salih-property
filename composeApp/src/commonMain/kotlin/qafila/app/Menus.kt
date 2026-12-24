package qafila.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import qafila.content.Content
import qafila.core.L
import qafila.core.Lang
import qafila.core.Rng
import qafila.meta.Meta
import qafila.meta.chooseLegacy
import qafila.model.Difficulty
import qafila.state.EndReason
import qafila.state.GameState
import qafila.state.RunConfig
import kotlin.math.roundToInt

/** yyyy-mm-dd from epoch millis (civil calendar, UTC), for the offline daily season. */
fun dateKey(millis: Long): String {
    val z = Math.floorDiv(millis, 86_400_000L) + 719468
    val era = Math.floorDiv(z, 146097)
    val doe = z - era * 146097
    val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    var y = yoe + era * 400
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = doy - (153 * mp + 2) / 5 + 1
    val m = if (mp < 10) mp + 3 else mp - 9
    if (m <= 2) y++
    fun pad(v: Long, w: Int) = v.toString().padStart(w, '0')
    return "${pad(y, 4)}-${pad(m, 2)}-${pad(d, 2)}"
}

private object Math {
    fun floorDiv(a: Long, b: Long): Long { var q = a / b; if ((a % b != 0L) && ((a < 0) != (b < 0))) q--; return q }
}

@Composable
fun NewRunScreen(app: AppState, daily: Boolean) {
    val db = Content.db
    val profile = app.profile
    val today = remember { dateKey(app.platform.nowMillis()) }
    val dailyCfg = remember(today) {
        val r = Rng.seeded(Rng.hashString("daily:$today"))
        val unlocked = db.caravans.filter { Meta.caravanUnlocked(profile, it.id) }
        val caravan = r.pick(unlocked).id
        val mods = r.shuffled(db.modifiers).take(r.range(1, 2)).map { it.id }
        app.newConfig("DAILY-$today", Difficulty.NORMAL, caravan, mods, daily = true)
    }
    var caravan by remember { mutableStateOf("peddler") }
    var difficulty by remember { mutableStateOf(Difficulty.NORMAL) }
    var mods by remember { mutableStateOf(setOf<String>()) }
    var region by remember { mutableStateOf("peninsula") }
    var legacy by remember { mutableStateOf(profile.legacyRank > 0) }
    var mapSize by remember { mutableStateOf(50) }
    var seedText by remember { mutableStateOf(randomSeedText(app)) }
    val hub = LocalInput.current
    val hubTyping: (Boolean) -> Unit = { hub.typing = it }
    val first = remember { FocusRequester() }
    BackHandlerQ { app.screen = Screen.Title }

    Box(Modifier.fillMaxSize()) {
        DesertBackdrop(hour = 8.5f, caravan = 0)
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(t(if (daily) S.daily else S.newRun), Type.title(34f, Pal.sand), Modifier.weight(1f))
                QButton(t(S.back), { app.screen = Screen.Title }, small = true)
            }
            Spacer(Modifier.height(8.dp))
            if (daily) {
                Panel(Modifier.fillMaxWidth().weight(1f)) {
                    val c = db.caravan(dailyCfg.caravan)
                    Txt(today, Type.title(26f))
                    Spacer(Modifier.height(6.dp))
                    Txt(t(L("موسم واحد لكل يوم، بالبذرة نفسها لكل اللاعبين. نافس نفسك على أعلى نقاط.", "One season a day, same seed for everyone. Beat your own best score.")), Type.body())
                    Spacer(Modifier.height(10.dp))
                    KV(t(S.caravan), t(c.name))
                    KV(t(S.difficulty), t(dailyCfg.difficulty.label))
                    KV(t(S.modifiers), dailyCfg.modifiers.joinToString(" · ") { tt(db.modifier(it).name) })
                    KV(t(S.seed), dailyCfg.seedText)
                    profile.dailyBest[dailyCfg.seedText]?.let { KV(t(S.score), n(it), Pal.brass) }
                    Spacer(Modifier.weight(1f))
                    QButton(t(S.start), { app.screen = Screen.Slots(dailyCfg) }, Modifier.fillMaxWidth(), primary = true, focusRequester = first)
                }
            } else Row(Modifier.weight(1f)) {
                Panel(Modifier.weight(1.3f).fillMaxHeight()) {
                    SectionTitle(t(S.chooseCaravan))
                    ScrollCol(Modifier.weight(1f)) {
                        for (c in db.caravans) {
                            val unlocked = Meta.caravanUnlocked(profile, c.id)
                            QButton(
                                if (unlocked) t(c.name) else "${t(c.name)} — ${t(S.locked)}",
                                { if (unlocked) caravan = c.id },
                                Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                enabled = unlocked,
                                selected = caravan == c.id,
                                sub = if (unlocked) t(c.desc) else t(c.unlockHint),
                                focusRequester = if (c.id == "peddler") first else null,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Panel(Modifier.weight(1f).fillMaxHeight()) {
                  // settings scroll as one column (phones are short); the Start button below stays pinned
                  ScrollCol(Modifier.weight(1f)) {
                    SectionTitle(t(S.difficulty))
                    Row { for (d in Difficulty.entries) { QButton(t(d.label), { difficulty = d }, Modifier.weight(1f).padding(2.dp), selected = difficulty == d, small = true) } }
                    Spacer(Modifier.height(4.dp))
                    SectionTitle(t(L("المنطقة والخريطة", "Region & map")))
                    Row {
                        for (r in qafila.sim.Regions.all) {
                            val ok = Meta.isUnlocked(profile, r.unlock)
                            QButton(t(r.name), { if (ok) region = r.id }, Modifier.weight(1f).padding(2.dp), small = true, enabled = ok, selected = region == r.id,
                                sub = if (ok) null else t(r.unlockHint))
                        }
                    }
                    Row {
                        for ((sz, lab) in listOf(40 to L("صغيرة", "Small"), 50 to L("متوسطة", "Medium"), 60 to L("كبيرة", "Large"))) {
                            QButton(t(lab), { mapSize = sz }, Modifier.weight(1f).padding(2.dp), small = true, selected = mapSize == sz, sub = "${n(sz)}")
                        }
                    }
                    SectionTitle(t(S.modifiers))
                    Column {
                        for (m in db.modifiers) {
                            val on = m.id in mods
                            val ok = Meta.isUnlocked(profile, m.unlock)
                            QButton("${if (on) "◆ " else "◇ "}${t(m.name)}  (+${m.renownPct}%)", { if (ok) mods = if (on) mods - m.id else mods + m.id },
                                Modifier.fillMaxWidth().padding(vertical = 2.dp), small = true, selected = on, enabled = ok,
                                sub = if (ok) t(m.desc) else t(L("يُفتح من السجلات بالسمعة", "Unlock in Records with renown")))
                        }
                    }
                    if (profile.legacyRank > 0) {
                        Spacer(Modifier.height(4.dp))
                        QButton("${if (legacy) "◆" else "◇"} ${t(L("الإرث: الرتبة", "Legacy rank"))} ${n(profile.legacyRank)}", { legacy = !legacy },
                            Modifier.fillMaxWidth(), small = true, selected = legacy,
                            sub = profile.legacies.joinToString(" · ") { id -> qafila.meta.Legacy.byId[id]?.let { tt(it.name) } ?: id } +
                                " — " + t(L("موسم أقصر وعقد أكبر وسمعة أكثر", "shorter season, bigger contract, more renown")))
                    }
                    Spacer(Modifier.height(6.dp))
                    Txt(t(S.seed), Type.label())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicTextField(seedText, { seedText = it.take(48).uppercase() }, singleLine = true, textStyle = Type.num(15f),
                            cursorBrush = SolidColor(Pal.brass),
                            modifier = Modifier.weight(1f).onFocusChanged { hubTyping(it.isFocused) }.clip(RoundedCornerShape(6.dp)).background(Pal.bg2).border(1.dp, Pal.line, RoundedCornerShape(6.dp)).padding(8.dp))
                        Spacer(Modifier.width(6.dp))
                        QButton("⟳", { seedText = randomSeedText(app) }, small = true)
                    }
                  }
                    Spacer(Modifier.height(8.dp))
                    val code = qafila.meta.ShareCode.decode(seedText)
                    val codeRegion = code?.let { c -> qafila.sim.Regions.all.firstOrNull { it.id == c.region } }
                    val codeUsable = code != null && Meta.caravanUnlocked(profile, code.caravan) && Meta.isUnlocked(profile, codeRegion?.unlock)
                    if (code != null) Txt(
                        if (codeUsable) t(L("رمز موسم مشترك: ستُطبّق قافلته وصعوبته وشروطه ومنطقته وحجم خريطته.", "Shared season code: its caravan, difficulty, conditions, region and map size will apply."))
                        else t(L("رمز موسم مشترك، لكن قافلته أو منطقته مقفلة لديك بعد.", "A shared season code, but its caravan or region is still locked for you.")),
                        Type.label(12f, if (codeUsable) Pal.cheap else Pal.dear))
                    QButton(t(S.start), {
                        val cfg = if (code != null && codeUsable) code.toConfig()
                            else app.newConfig(seedText.ifBlank { randomSeedText(app) }, difficulty, caravan, mods.toList(), region = region, nodeTarget = mapSize, legacy = legacy)
                        app.screen = Screen.Slots(cfg)
                    }, Modifier.fillMaxWidth(), primary = true)
                }
            }
        }
    }
    AutoFocus(first)
}

fun randomSeedText(app: AppState): String {
    val r = Rng.seeded(app.platform.nowMillis())
    val letters = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    return (1..6).map { letters[r.nextInt(letters.length)] }.joinToString("")
}

@Composable
fun SlotsScreen(app: AppState, pending: RunConfig?) {
    val first = remember { FocusRequester() }
    var confirm by remember { mutableStateOf<Int?>(null) }
    var rev by remember { mutableStateOf(0) }
    // an imported season waiting for the player to pick which saved season it replaces
    var imported by remember { mutableStateOf<GameState?>(null) }
    BackHandlerQ { app.screen = if (pending != null && !pending.tutorial) Screen.NewRun(pending.daily) else Screen.Title }
    Box(Modifier.fillMaxSize()) {
        DesertBackdrop(hour = 20.5f, caravan = 3)
        Panel(Modifier.align(Alignment.Center).width(560.dp)) {
            SectionTitle(t(S.slot))
            for (i in 1..3) {
                val h = remember(rev, i) { app.saves.header(i) }
                val label = if (h == null) "${t(S.slot)} $i — ${t(S.emptySlot)}" else
                    "${t(S.slot)} $i — ${t(Content.db.caravanById[h.caravan]?.name ?: L(h.caravan, h.caravan))}"
                val sub = h?.let { "${tf(S.dayOf, "d" to it.day, "t" to it.seasonDays)} · ${n(it.netWorth)} ${t(S.dinarsShort)} · ${it.seedText}${if (it.ended) " · ✓" else ""}" }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    QButton(label, {
                        val imp = imported
                        if (imp != null) {
                            if (h != null && !h.ended) confirm = i else { imported = null; app.startRun(imp, i) }
                        } else if (pending != null) {
                            if (h != null && !h.ended) confirm = i else app.startRun(app.createState(pending), i)
                        } else if (h != null) app.continueRun(i)
                    }, Modifier.weight(1f).padding(vertical = 4.dp), sub = sub, enabled = pending != null || imported != null || h != null, focusRequester = if (i == 1) first else null)
                    if (h != null && pending == null) {
                        Spacer(Modifier.width(6.dp))
                        QButton("✕", { app.saves.delete(i); rev++ }, small = true)
                    }
                }
            }
            confirm?.let { slot ->
                Spacer(Modifier.height(8.dp))
                Txt(t(L("ستُستبدل الرحلة المحفوظة في هذه الخانة. متأكد؟", "This replaces the season saved in this slot. Are you sure?")), Type.body(14f, color = Pal.dear))
                Row {
                    QButton(t(S.confirm), {
                        val imp = imported
                        if (imp != null) { imported = null; app.startRun(imp, slot) } else app.startRun(app.createState(pending!!), slot)
                    }, Modifier.weight(1f), primary = true)
                    Spacer(Modifier.width(8.dp))
                    QButton(t(S.cancel), { confirm = null }, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row {
                QButton(t(S.import), {
                    app.platform.importText { text ->
                        if (text != null) {
                            val st = runCatching { qafila.save.SaveCodec.decode(text) }.getOrNull()
                            when {
                                st == null -> app.toast = L("ملف غير صالح.", "That file isn't a valid season.")
                                !app.packsFor(st.config.mods) -> {} // packsFor explains which pack is missing
                                else -> {
                                    val free = (1..3).firstOrNull { app.saves.header(it) == null }
                                    if (free != null) app.startRun(st, free)
                                    else { imported = st; app.toast = L("كل الخانات مشغولة: اختر الخانة التي يحلّ محلها الموسم المستورد.", "All slots are in use: choose the slot the imported season replaces.") }
                                }
                            }
                        }
                    }
                }, Modifier.weight(1f), small = true)
                Spacer(Modifier.width(8.dp))
                QButton(t(S.back), { app.screen = if (pending != null && !pending.tutorial) Screen.NewRun(pending.daily) else Screen.Title }, Modifier.weight(1f), small = true)
            }
        }
    }
    AutoFocus(first)
}

@Composable
fun SettingsScreen(app: AppState) {
    val st = app.settings
    val first = remember { FocusRequester() }
    BackHandlerQ { app.screen = Screen.Title }
    Box(Modifier.fillMaxSize()) {
        DesertBackdrop(hour = 10f, caravan = 0)
        Panel(Modifier.align(Alignment.Center).width(640.dp).fillMaxHeight(0.92f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(t(S.settings), Type.title(28f), Modifier.weight(1f))
                QButton(t(S.back), { app.screen = Screen.Title }, small = true)
            }
            ScrollCol(Modifier.weight(1f)) {
                SettingsBody(app, first)
            }
        }
    }
    AutoFocus(first)
}

@Composable
fun SettingsBody(app: AppState, first: FocusRequester? = null) {
    val st = app.settings
    SectionTitle(t(S.language))
    Row {
        QButton("العربية", { app.updateSettings { it.copy(lang = Lang.AR) } }, Modifier.weight(1f).padding(2.dp), selected = st.lang == Lang.AR, focusRequester = first)
        QButton("English", { app.updateSettings { it.copy(lang = Lang.EN) } }, Modifier.weight(1f).padding(2.dp), selected = st.lang == Lang.EN)
    }
    SectionTitle(t(S.textSize))
    Row { for (sz in listOf(0.9f, 1f, 1.15f, 1.3f, 1.5f)) QButton("${(sz * 100).roundToInt()}%", { app.updateSettings { it.copy(textScale = sz) } }, Modifier.weight(1f).padding(2.dp), small = true, selected = st.textScale == sz) }
    SectionTitle(t(L("الصوت", "Sound")))
    VolumeRow(t(L("المستوى العام", "Master")), st.master) { v -> app.updateSettings { it.copy(master = v) } }
    VolumeRow(t(L("المؤثرات", "Effects")), st.sfx) { v -> app.updateSettings { it.copy(sfx = v) } }
    VolumeRow(t(L("الأجواء", "Ambience")), st.ambient) { v -> app.updateSettings { it.copy(ambient = v) } }
    VolumeRow(t(L("الموسيقى", "Music")), st.music) { v -> app.updateSettings { it.copy(music = v) } }
    QButton(if (st.muted) t(L("الصوت مكتوم — تشغيل", "Muted — unmute")) else t(L("كتم الصوت", "Mute all")), { app.updateSettings { it.copy(muted = !it.muted) } }, Modifier.fillMaxWidth().padding(2.dp), small = true, selected = st.muted)
    SectionTitle(t(L("العرض والراحة", "Display & comfort")))
    QButton("${if (st.reducedMotion) "◆" else "◇"} ${t(S.reducedMotion)}", { app.updateSettings { it.copy(reducedMotion = !it.reducedMotion) } }, Modifier.fillMaxWidth().padding(2.dp), small = true, selected = st.reducedMotion)
    if (!app.platform.isDesktop) QButton("${if (st.haptics) "◆" else "◇"} ${t(L("الاهتزاز", "Vibration"))}", { app.updateSettings { it.copy(haptics = !it.haptics) } }, Modifier.fillMaxWidth().padding(2.dp), small = true, selected = st.haptics)
    QButton("${if (st.showTips) "◆" else "◇"} ${t(L("تلميحات المرة الأولى", "First-time tips"))}", { app.updateSettings { it.copy(showTips = !it.showTips) } }, Modifier.fillMaxWidth().padding(2.dp), small = true, selected = st.showTips)
    Row {
        QButton(t(L("أعد عرض التعريف", "Replay the introduction")), { app.session = null; app.gamePanel = GamePanel.NONE; app.screen = Screen.Onboarding }, Modifier.weight(1f).padding(2.dp), small = true)
        QButton(t(L("أعد التلميحات", "Reset tips")), { app.profile.tipsSeen.clear(); app.saveProfile(); app.updateSettings { it.copy(showTips = true) }; app.toast = L("ستظهر التلميحات من جديد.", "Tips will show again.") }, Modifier.weight(1f).padding(2.dp), small = true)
    }
    QButton("${if (st.arabicDigits) "◆" else "◇"} ${t(S.arabicDigits)}", { app.updateSettings { it.copy(arabicDigits = !it.arabicDigits) } }, Modifier.fillMaxWidth().padding(2.dp), small = true, selected = st.arabicDigits)
    Row {
        val labels = listOf(L("حركة الخلفية: إيقاف", "Ambient motion: off"), L("حركة الخلفية: خفيفة", "Ambient motion: low"), L("حركة الخلفية: كاملة", "Ambient motion: full"))
        for (i in 0..2) QButton(t(labels[i]), { app.updateSettings { it.copy(ambientAnim = i) } }, Modifier.weight(1f).padding(2.dp), small = true, selected = st.ambientAnim == i)
    }
    if (app.platform.isDesktop) {
        QButton("${if (st.fullscreen) "◆" else "◇"} ${t(L("ملء الشاشة", "Fullscreen"))}", { app.updateSettings { it.copy(fullscreen = !it.fullscreen) } }, Modifier.fillMaxWidth().padding(2.dp), small = true, selected = st.fullscreen)
        KeyBindingsSection(app)
    }
    SectionTitle(t(L("الحزم الإضافية (مودات)", "Content packs (mods)")))
    Txt(t(L("الحزم تضيف بضائع وأحداثًا ولا تغيّر الأصل. تُطبَّق على المواسم الجديدة. الدليل في docs/MODDING.md.", "Packs add goods and events without changing the base game, and apply to new seasons. Guide: docs/MODDING.md.")), Type.label(12f))
    if (app.mods.isEmpty()) Txt(t(L("لا حزم مثبتة.", "No packs installed.")), Type.body(13f))
    for ((file, r) in app.mods) {
        val pack = r.pack
        val on = pack != null && pack.id in st.enabledMods
        QButton(
            "${if (on) "◆" else "◇"} ${pack?.name ?: file}",
            { if (pack != null && r.ok) app.toggleMod(pack.id) },
            Modifier.fillMaxWidth().padding(vertical = 2.dp), small = true, selected = on, enabled = r.ok,
            sub = if (r.ok) "${pack!!.goods.size} goods · ${pack.events.size} events · ${pack.items.size} items · v${pack.version}${if (pack.author.isNotBlank()) " · " + pack.author else ""}"
                else r.errors.take(2).joinToString(" · "),
        )
    }
    QButton(t(L("استيراد حزمة…", "Import pack…")), { app.platform.importText { text -> if (text != null) app.importMod(text) } }, Modifier.fillMaxWidth().padding(vertical = 2.dp), small = true)
    Spacer(Modifier.height(8.dp))
    Txt(t(L("مكان الحفظ:", "Save location:")) + " " + app.platform.storage.location, Type.label(11f, Pal.textFaint))
}

@Composable
fun VolumeRow(label: String, value: Float, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        Txt(label, Type.label(13f), Modifier.width(120.dp))
        QButton("−", { onChange(((value - 0.1f) * 10).roundToInt() / 10f.coerceAtLeast(0f)) }, small = true)
        Bar(value, Pal.brass, Modifier.weight(1f).padding(horizontal = 8.dp).height(10.dp))
        QButton("+", { onChange((((value + 0.1f) * 10).roundToInt() / 10f).coerceAtMost(1f)) }, small = true)
        Txt("${(value * 100).roundToInt()}%", Type.num(13f), Modifier.width(48.dp), align = TextAlign.End)
    }
}

@Composable
fun CreditsScreen(app: AppState) {
    val first = remember { FocusRequester() }
    BackHandlerQ { app.screen = Screen.Title }
    Box(Modifier.fillMaxSize()) {
        DesertBackdrop(hour = 21f, caravan = 4)
        Panel(Modifier.align(Alignment.Center).width(720.dp).fillMaxHeight(0.92f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(t(S.credits), Type.title(28f), Modifier.weight(1f))
                QButton(t(S.back), { app.screen = Screen.Title }, small = true, focusRequester = first)
            }
            var license by remember { mutableStateOf<String?>(null) }
            var licenseText by remember { mutableStateOf("") }
            LaunchedEffect(license) {
                licenseText = license?.let { name -> runCatching { qafila.app.res.Res.readBytes("files/licenses/$name").decodeToString() }.getOrDefault("") } ?: ""
            }
            ScrollCol(Modifier.weight(1f)) {
                if (license != null) {
                    QButton(t(S.back), { license = null }, small = true)
                    Txt(licenseText, Type.body(12.5f).copy(textDirection = androidx.compose.ui.text.style.TextDirection.Ltr))
                    return@ScrollCol
                }
                for ((h, b) in CREDITS) {
                    Txt(t(h), Type.title(18f))
                    Txt(t(b), Type.body(14f))
                    Spacer(Modifier.height(8.dp))
                }
                SectionTitle(t(L("نصوص التراخيص", "Licence texts")))
                for ((file, label) in listOf("OFL-IBMPlexSansArabic.txt" to "IBM Plex Sans Arabic — SIL OFL 1.1", "OFL-ArefRuqaa.txt" to "Aref Ruqaa — SIL OFL 1.1",
                    "Apache-2.0.txt" to "Apache License 2.0 (Kotlin, Compose, kotlinx, AndroidX, JNA)", "Skia-BSD-3.txt" to "Skia — BSD 3-Clause")) {
                    QButton(label, { license = file }, Modifier.fillMaxWidth().padding(vertical = 2.dp), small = true)
                }
            }
        }
    }
    AutoFocus(first)
}

val CREDITS = listOf(
    L("قافلة: دروب الجزيرة", "Qafila: Roads of the Peninsula") to L("لعبة تجارة قوافل بالتناوب في عالم خيالي مستوحى من دروب الجزيرة العربية التاريخية. تعمل دون إنترنت، بلا إعلانات ولا مشتريات ولا تتبع.", "A turn-based caravan-trading roguelite in a fictional world inspired by the historic trade roads of the Arabian Peninsula. Fully offline: no ads, no purchases, no tracking."),
    L("الفن والصوت", "Art & sound") to L("كل الرسوم مرسومة بالشيفرة (متجهات إجرائية)، وكل الأصوات مولّدة بالشيفرة عند التشغيل. لا صور ولا ملفات صوت خارجية.", "All art is drawn in code (procedural vectors) and every sound is synthesised in code at runtime. No external images or audio files."),
    L("الخطوط", "Fonts") to L("IBM Plex Sans Arabic — حقوق ٢٠١٧ IBM Corp. ورخصة SIL Open Font License 1.1.\nAref Ruqaa — حقوق ٢٠١٥–٢٠٢٠ مؤلفو مشروع عارف رقعة، رخصة SIL OFL 1.1.\nالنصوص الكاملة للتراخيص مرفقة مع اللعبة في مجلد licenses.", "IBM Plex Sans Arabic — © 2017 IBM Corp., SIL Open Font License 1.1.\nAref Ruqaa — © 2015–2020 The Aref Ruqaa Project Authors, SIL OFL 1.1.\nFull licence texts ship with the game in the licenses folder."),
    L("البرمجيات مفتوحة المصدر", "Open-source software") to L("Kotlin و Compose Multiplatform و kotlinx.serialization و kotlinx.coroutines (رخصة Apache 2.0)، و JNA على سطح المكتب (Apache 2.0 / LGPL 2.1)، و AndroidX (Apache 2.0)، و Skia عبر Skiko (BSD-3).", "Kotlin, Compose Multiplatform, kotlinx.serialization and kotlinx.coroutines (Apache 2.0); JNA on desktop (Apache 2.0 / LGPL 2.1); AndroidX (Apache 2.0); Skia via Skiko (BSD-3)."),
    L("ملاحظة", "Note") to L("العالم والأماكن والشخصيات من الخيال. أي تشابه مع أشخاص أو قبائل أو مدن حقيقية غير مقصود.", "The world, places and characters are fictional. Any resemblance to real people, tribes or cities is unintended."),
    L("الخصوصية", "Privacy") to L("لا تجمع اللعبة أي بيانات ولا تتصل بالإنترنت. الحفظ محلي على جهازك فقط.", "The game collects no data and never connects to the internet. Saves stay on your device."),
)

@Composable
fun SummaryScreen(app: AppState, session: GameSession) {
    val s = session.observe()
    val r = s.result ?: return
    val first = remember { FocusRequester() }
    BackHandlerQ { app.leaveToTitle() }
    Box(Modifier.fillMaxSize()) {
        DesertBackdrop(hour = if (r.reason.victory) 7f else 19f, caravan = if (r.reason.victory) 7 else 1, weather = if (r.reason == EndReason.THIRST) qafila.model.Weather.SCORCHING else qafila.model.Weather.CLEAR)
        Panel(Modifier.align(Alignment.Center).width(620.dp)) {
            Txt(t(if (r.reason.victory) S.victory else S.defeat), Type.title(40f, if (r.reason.victory) Pal.brass else Pal.dear), align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Txt(t(r.reason.label), Type.body(18f, FontWeight.SemiBold), align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            PatternBand(Modifier.fillMaxWidth().padding(vertical = 8.dp).height(10.dp))
            KV(t(S.day), "${n(r.day)} / ${n(s.seasonDays)}")
            KV(t(S.netWorth), n(r.netWorth))
            KV(t(S.score), n(r.score), Pal.brass)
            KV(t(S.renown), "+${n(r.renown)}", Pal.brass)
            KV(t(L("مراحل السفر", "Legs travelled")), n(s.stats.legs))
            KV(t(L("ربح التجارة", "Trade profit")), n(s.stats.tradeProfit.roundToInt()))
            KV(t(L("عقود منجزة", "Contracts fulfilled")), n(s.stats.contractsDone))
            KV(t(L("مواجهات (نصر/سلم/فرار)", "Encounters (won/peaceful/fled)")), "${n(s.stats.encounters)} (${n(s.stats.victories)}/${n(s.stats.negotiated + s.stats.bribed)}/${n(s.stats.fled)})")
            KV(t(S.rival), if (r.beatRival) t(L("تفوّقت عليه", "You out-traded them")) else t(L("تفوّق عليك", "They out-traded you")))
            KV(t(L("رمز المشاركة", "Share code")), qafila.meta.ShareCode.encode(s.config), Pal.cheap)
            if (app.profile.pendingLegacy.isNotEmpty() && r.reason.victory) {
                Spacer(Modifier.height(6.dp))
                Txt(t(L("أسّس إرثًا لمواسمك القادمة — اختر واحدة:", "Found a legacy for your next seasons — choose one:")), Type.label(14f, Pal.brass))
                for (id in app.profile.pendingLegacy.toList()) {
                    val perk = qafila.meta.Legacy.byId[id] ?: continue
                    QButton(t(perk.name), { app.profile.chooseLegacy(id); app.saveProfile() }, Modifier.fillMaxWidth().padding(vertical = 2.dp), small = true, sub = t(perk.desc))
                }
            }
            if (app.lastUnlocks.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Txt(t(L("جديد:", "New:")), Type.label(14f, Pal.brass))
                for (u in app.lastUnlocks) Txt("• " + unlockLabel(u), Type.body(14f))
            }
            Spacer(Modifier.height(10.dp))
            QButton(t(S.toTitle), { app.leaveToTitle() }, Modifier.fillMaxWidth(), primary = true, focusRequester = first)
        }
    }
    AutoFocus(first)
}

@Composable
fun unlockLabel(id: String): String {
    val db = Content.db
    return when {
        id.startsWith("ach:") -> "🏅 " + (db.achievementById[id.removePrefix("ach:")]?.let { t(it.name) } ?: id)
        id.startsWith("unlock:caravan_") -> "🐪 " + (db.caravanById[id.removePrefix("unlock:caravan_")]?.let { t(it.name) } ?: id)
        id.startsWith("unlock:region_") -> "🗺 " + (qafila.sim.Regions.all.firstOrNull { it.unlock == id.removePrefix("unlock:") }?.let { t(it.name) } ?: id)
        id.startsWith("challenge:") -> "🏁 " + (qafila.meta.Challenges.byId[id.removePrefix("challenge:")]?.let { t(it.name) } ?: id)
        else -> id
    }
}

@Composable
fun ChallengesScreen(app: AppState) {
    val p = app.profile
    val first = remember { FocusRequester() }
    BackHandlerQ { app.screen = Screen.Title }
    Box(Modifier.fillMaxSize()) {
        DesertBackdrop(hour = 18.5f, caravan = 5)
        Panel(Modifier.align(Alignment.Center).fillMaxWidth(0.8f).fillMaxHeight(0.92f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(t(L("سلّم التحديات", "Challenge Ladder")), Type.title(28f), Modifier.weight(1f))
                QButton(t(S.back), { app.screen = Screen.Title }, small = true, focusRequester = first)
            }
            Txt(t(L("عشرة مواسم ثابتة، كل واحد يفتح التالي حين تنتصر فيه.", "Ten fixed seasons; winning each one opens the next.")), Type.body(14f, color = Pal.textDim))
            ScrollCol(Modifier.weight(1f)) {
                for ((i, rung) in qafila.meta.Challenges.ladder.withIndex()) {
                    val open = qafila.meta.Challenges.unlocked(p, rung)
                    val done = rung.id in p.challengesDone
                    val db = Content.db
                    QButton(
                        "${n(i + 1)}. ${t(rung.name)}${if (done) " ✓" else if (!open) " — " + t(S.locked) else ""}",
                        { app.screen = Screen.Slots(app.newConfig(rung.seed, rung.difficulty, rung.caravan, rung.modifiers, region = rung.region, nodeTarget = rung.nodeTarget, challenge = rung.id)) },
                        Modifier.fillMaxWidth().padding(vertical = 3.dp), enabled = open, selected = done,
                        sub = "${t(rung.desc)} · ${t(db.caravan(rung.caravan).name)} · ${t(rung.difficulty.label)}" +
                            (if (rung.modifiers.isNotEmpty()) " · " + rung.modifiers.joinToString("، ") { tt(db.modifier(it).name) } else "") +
                            (p.challengeBest[rung.id]?.let { " · ${t(S.score)} ${nn(it)}" } ?: ""),
                    )
                }
            }
        }
    }
    AutoFocus(first)
}
