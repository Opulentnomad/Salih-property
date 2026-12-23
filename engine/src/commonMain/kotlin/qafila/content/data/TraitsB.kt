package qafila.content.data

import qafila.content.Mod
import qafila.content.TraitDef
import qafila.core.L
import qafila.model.Stat

val TRAITS_B: List<TraitDef> = listOf(
    TraitDef("early_riser", L("بكّير", "Early Riser"),
        L("يوقظ القافلة قبل الفجر، فتقطع الدرب في برد الصباح.", "Has the caravan moving before dawn, covering ground in the morning cool."),
        listOf(Mod(Stat.SPEED_PCT, 3.0), Mod(Stat.WATER_USE_PCT, -2.0))),
    TraitDef("thrifty_cook", L("طبّاخ مدبّر", "Thrifty Cook"),
        L("يصنع من كيس رز عشاء أسبوع، ولا يرمي قشرة.", "Stretches one sack of rice into a week of suppers and wastes not a single peel."),
        listOf(Mod(Stat.FOOD_USE_PCT, -6.0), Mod(Stat.SPOILAGE_PCT, -5.0))),
    TraitDef("sea_legs", L("ابن بحر", "Sea Legs"),
        L("يرصّ الأحمال كما تُرصّ عنابر السفن، فلا يضيع شبر ولا تنكسر جرّة.", "Stows cargo the way sailors pack a hold: not an inch wasted, not a jar cracked."),
        listOf(Mod(Stat.VOLUME_CAPACITY, 3.0), Mod(Stat.BREAKAGE_PCT, -10.0))),
    TraitDef("mountain_born", L("ابن السراة", "Mountain-born"),
        L("خطوه ثابت على الصخر، ويعرف أين يكمن الخطر في المضائق.", "Sure-footed on rock, and knows where trouble waits in the narrows."),
        listOf(Mod(Stat.SPEED_PCT, 2.0), Mod(Stat.DANGER_PCT, -3.0))),
    TraitDef("sandborn", L("ابن النفود", "Sandborn"),
        L("وُلد بين الكثبان، يقرأ الرمل ويقتصد في الماء.", "Born among the dunes: reads the sand and spares the water."),
        listOf(Mod(Stat.WATER_USE_PCT, -3.0), Mod(Stat.SPEED_PCT, 2.0))),
    TraitDef("silver_tongue", L("معسول اللسان", "Silver Tongue"),
        L("كلامه يليّن الجباة ويفتح أبواب المجالس.", "Words that soften toll-men and open the doors of every council."),
        listOf(Mod(Stat.BRIBE_PCT, -10.0), Mod(Stat.REPUTATION_PCT, 5.0))),
    TraitDef("worrier", L("كثير الهمّ", "Worrier"),
        L("يتفقّد الحبال عشر مرات ويوقظ الحرس بلا سبب… وأحيانًا بسبب.", "Checks the ropes ten times and wakes the guards for nothing — and, now and then, for something."),
        listOf(Mod(Stat.DANGER_PCT, -4.0), Mod(Stat.MORALE_DAILY, -0.2))),
    TraitDef("jester", L("مهرّج", "Jester"),
        L("نكاته تخفّف التعب، وشهيّته تخفّف المؤونة.", "His jokes lighten the load; his appetite lightens the larder."),
        listOf(Mod(Stat.MORALE_DAILY, 0.5), Mod(Stat.FOOD_USE_PCT, 3.0))),
)
