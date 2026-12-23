package qafila.meta

import kotlinx.serialization.Serializable
import qafila.core.L
import qafila.core.Rng
import qafila.model.Difficulty
import qafila.state.GameState

/**
 * New Game+ legacies: after a won season the caravan master founds a legacy — one perk chosen from three —
 * and may start the next seasons at a higher legacy rank (harder, with every perk earned so far).
 */
object Legacy {
    @Serializable
    data class Perk(val id: String, val name: L, val desc: L)

    val perks = listOf(
        Perk("fortune", L("ثروة العائلة", "Family Fortune"), L("+١٥٠ دينارًا عند البدء لكل رتبة إرث.", "+150 starting dinars per legacy rank.")),
        Perk("veteran", L("رفيق قديم", "Old Companion"), L("أحد رجال موسمك الفائز ينضم إليك من البداية بمهارة أعلى.", "A crew member from your winning season starts with you, more skilled.")),
        Perk("herd", L("قطيع موروث", "Inherited Herd"), L("ناقتان إضافيتان عند البدء.", "Two extra camels at the start.")),
        Perk("friends", L("أصدقاء الدروب", "Friends of the Road"), L("+١٥ مكانة عند كل الطوائف الإقليمية.", "+15 standing with every territorial faction.")),
        Perk("heirloom", L("عُدّة الأجداد", "Heirloom Gear"), L("رحال محكمة وخريطة النجوم من البداية.", "Fitted pack saddles and a star chart from the start.")),
        Perk("ledger", L("دفتر الأسعار", "The Price Ledger"), L("تعرف أسعار كل الأسواق القريبة حتى ثلاث مراحل عند البدء.", "Start knowing the prices of every market within three hops.")),
        Perk("waterwise", L("حكمة الماء", "Water Wisdom"), L("القافلة تشرب أقل بعشرة بالمئة.", "The caravan drinks 10% less water.")),
        Perk("charter_seal", L("ختم الميثاق", "Charter Seal"), L("رسم الميثاق أقل بخمسة عشر بالمئة.", "The charter fee is 15% lower.")),
    )

    val byId = perks.associateBy { it.id }
    const val MAX_RANK = 10

    /** Three distinct perks offered after a victory (deterministic from the season). */
    fun offer(s: GameState, owned: List<String>): List<Perk> {
        val r = Rng.seeded(s.config.seed xor 0x4C454741)
        val pool = perks.filter { it.id !in owned || it.id == "fortune" }
        return r.shuffled(pool).take(3)
    }

    /** Season hardening per legacy rank. */
    fun seasonDaysPenalty(rank: Int) = rank * 5
    fun grandMultiplier(rank: Int) = 1.0 + rank * 0.12
    fun dangerMultiplier(rank: Int) = 1.0 + rank * 0.1
    fun renownBonus(rank: Int) = 1.0 + rank * 0.25

    /** Applies perks to a freshly built season. */
    fun apply(s: GameState, rank: Int, legacies: List<String>, veteranCrew: String?) {
        if (rank <= 0) return
        val c = s.caravan
        for (id in legacies) when (id) {
            "fortune" -> c.gold += 150 * rank
            "herd" -> repeat(2) { c.camels.add(qafila.state.Camel(c.nextCamelId++, "wadh", s.rngWorld.nextInt(30))) }
            "friends" -> for (f in qafila.content.Content.db.factions.filter { it.kind == qafila.content.FactionKind.TERRITORIAL }) s.reputation[f.id] = ((s.reputation[f.id] ?: 0) + 15).coerceAtMost(100)
            "heirloom" -> { if ("pack_saddles" !in c.items) c.items.add("pack_saddles"); if ("star_chart" !in c.items) c.items.add("star_chart") }
            "ledger" -> {
                val hops = s.map.hops(c.node)
                for ((id2, m) in s.markets) if (hops[id2] in 1..3) s.knownPrices[id2] = qafila.sim.Markets.snapshot(s, m, qafila.state.KnowledgeSource.RUMOR)
            }
            "veteran" -> if (veteranCrew != null && c.crew.none { it.id == veteranCrew } && qafila.content.Content.db.crewById[veteranCrew] != null) {
                val def = qafila.content.Content.db.crewDef(veteranCrew)
                c.crew.add(qafila.state.CrewMember(veteranCrew, morale = 80.0, joinedDay = 0, skillBonus = mutableMapOf(def.role.skill to 1)))
            }
            "waterwise", "charter_seal" -> s.flags.add("legacy:$id")
        }
    }
}

/** The challenge ladder: fixed seasons, each unlocked by winning the previous one. */
object Challenges {
    @Serializable
    data class Rung(val id: String, val name: L, val desc: L, val seed: String, val caravan: String, val difficulty: Difficulty,
                    val modifiers: List<String>, val region: String = "peninsula", val nodeTarget: Int = 50)

    val ladder = listOf(
        Rung("c01", L("درب الملح", "The Salt Road"), L("موسم سهل شحيح: تعلّم أن تشتري حيث يرخص.", "An easy, lean season: learn to buy where it's cheap."), "SALTROAD", "peddler", Difficulty.EASY, listOf("lean_season")),
        Rung("c02", L("قيظ النفود", "Summer of the Sands"), L("الحر يضاعف العطش.", "Heat doubles the thirst."), "QAYZSAND", "nomad", Difficulty.EASY, listOf("scorching")),
        Rung("c03", L("طريق اللبان", "The Incense Road"), L("من بساتين الجنوب إلى الحاضرة.", "From the southern groves to the capital."), "LUBANRD", "incense_runner", Difficulty.NORMAL, emptyList(), region = "incense"),
        Rung("c04", L("مغاصات الصيف", "Summer Pearl Beds"), L("أبحر واغطس في ساحل اللؤلؤ.", "Sail and dive on the Pearl Coast."), "GHAWS01", "pearl_merchant", Difficulty.NORMAL, listOf("volatile"), region = "pearl"),
        Rung("c05", L("غزاة الأطراف", "Raiders of the Marches"), L("الغزاة كثر والحرس قليل.", "Many raiders, few guards."), "WOLVES5", "warden", Difficulty.NORMAL, listOf("raiders")),
        Rung("c06", L("ورّاق بلا خريطة", "Bookseller Without a Map"), L("لا تعرف إلا ما تراه.", "You know only what you see."), "NOMAPS6", "bookseller", Difficulty.NORMAL, listOf("uncharted")),
        Rung("c07", L("سباق الميثاق", "The Charter Race"), L("منافس شرس وموسم قصير.", "A relentless rival and a short season."), "RACE007", "heir", Difficulty.NORMAL, listOf("relentless_rival", "short_season")),
        Rung("c08", L("موسم العجاج", "Season of Dust"), L("عواصف وأجور مرتفعة.", "Storms and dear wages."), "DUST008", "cameleer", Difficulty.HARD, listOf("storms", "high_wages"), region = "gulf"),
        Rung("c09", L("ألسنة كاذبة", "Lying Tongues"), L("أسواق متقلبة وشائعات كاذبة.", "Volatile markets and false rumours."), "LIES009", "peddler", Difficulty.HARD, listOf("volatile", "false_rumors", "lean_season")),
        Rung("c10", L("الميثاق الأخير", "The Last Charter"), L("كل الشدائد معًا. للأساطير فقط.", "Every hardship at once. Legends only."), "LAST010", "heir", Difficulty.HARD, listOf("scorching", "raiders", "relentless_rival", "short_season"), nodeTarget = 60),
    )

    val byId = ladder.associateBy { it.id }

    fun unlocked(p: Profile, rung: Rung): Boolean {
        val i = ladder.indexOf(rung)
        return i == 0 || ladder[i - 1].id in p.challengesDone
    }
}
