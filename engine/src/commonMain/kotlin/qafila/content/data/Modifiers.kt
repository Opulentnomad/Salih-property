package qafila.content.data

import qafila.content.Mod
import qafila.content.ModifierDef
import qafila.core.L
import qafila.model.Stat

val MODIFIERS: List<ModifierDef> = listOf(
    ModifierDef("scorching", L("حرارة قيظ", "Scorching Heat"), L("كل يوم كأنه من أيام القيظ: استهلاك الماء أعلى بـ٣٥٪.", "Every day burns like midsummer: water use +35%."), 20,
        mods = listOf(Mod(Stat.WATER_USE_PCT, 35.0))),
    ModifierDef("lean_season", L("موسم شحيح", "Lean Season"), L("قلّ المطر فقلّ الإنتاج: مخزون الأسواق أدنى بربع.", "Little rain, little harvest: market stocks are a quarter lower."), 20,
        productionMul = 0.75),
    ModifierDef("raiders", L("غزاة كثر", "Raiders Abound"), L("الأطراف مضطربة: المواجهات أكثر بـ٦٠٪.", "The marches are restless: 60% more encounters."), 20,
        encounterMul = 1.6),
    ModifierDef("volatile", L("أسواق متقلبة", "Volatile Markets"), L("الأسعار تقفز وتهوي بلا إنذار.", "Prices leap and plunge without warning."), 10,
        volatility = 2.2),
    ModifierDef("short_season", L("موسم قصير", "Short Season"), L("ينتهي الموسم قبل موعده بعشرين يومًا.", "The season closes twenty days early."), 20,
        seasonDays = -20),
    ModifierDef("high_wages", L("أجور مرتفعة", "Dear Hands"), L("الرجال يطلبون أجرًا أعلى بالنصف.", "Crew demand half again as much pay."), 15,
        wageMul = 1.5, unlock = "mod_high_wages"),
    ModifierDef("relentless_rival", L("خصم شرس", "Relentless Rival"), L("منافسك أسرع وأمهر وأوفر مالًا.", "Your rival is faster, sharper and richer."), 15,
        rivalBoost = 1.6, unlock = "mod_relentless_rival"),
    ModifierDef("false_rumors", L("ألسنة كاذبة", "Lying Tongues"), L("نصف الشائعات في المقاهي باطلة.", "Half the coffeehouse rumours are false."), 10,
        falseRumors = 0.5, unlock = "mod_false_rumors"),
    ModifierDef("uncharted", L("بلا خريطة", "Uncharted"), L("لا تعرف من الدروب إلا ما تراه بعينك.", "You know only the roads you see with your own eyes."), 15,
        fogOfWar = true, unlock = "mod_uncharted"),
    ModifierDef("storms", L("موسم العجاج", "Season of Storms"), L("العواصف الرملية ضعف المعتاد.", "Sandstorms come twice as often."), 15,
        stormMul = 2.0, unlock = "mod_storms"),
)
