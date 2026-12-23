package qafila.content.data

import qafila.content.Mod
import qafila.content.TraitDef
import qafila.core.L
import qafila.model.Stat

val TRAITS_CORE: List<TraitDef> = listOf(
    TraitDef("cheerful", L("بشوش", "Cheerful"), L("يرفع معنويات القافلة كل يوم قليلًا.", "Lifts the caravan's spirits a little every day."), listOf(Mod(Stat.MORALE_DAILY, 0.4))),
    TraitDef("hardy", L("جَلْد", "Hardy"), L("يشرب أقل ويصبر على الحر.", "Drinks less and endures the heat."), listOf(Mod(Stat.WATER_USE_PCT, -4.0))),
    TraitDef("sharp_eyed", L("حاد البصر", "Sharp-eyed"), L("يرى الغبار قبل أن يرى الغزاة.", "Spots the dust before the raiders."), listOf(Mod(Stat.SCOUT, 1.0), Mod(Stat.DANGER_PCT, -4.0))),
    TraitDef("frugal", L("مقتصد", "Frugal"), L("يكتفي بأجر أقل ويحسن التدبير.", "Content with less pay and careful with stores."), listOf(Mod(Stat.WAGE_PCT, -5.0), Mod(Stat.FOOD_USE_PCT, -4.0))),
    TraitDef("storyteller", L("حكواتي", "Storyteller"), L("سمره يقصّر الليالي الطويلة.", "His tales shorten the long nights."), listOf(Mod(Stat.MORALE_DAILY, 0.3), Mod(Stat.LORE, 0.5))),
    TraitDef("brave", L("شجاع", "Brave"), L("لا يتراجع حين يشتد البأس.", "Holds firm when things turn grim."), listOf(Mod(Stat.GUARD_DAMAGE, 1.0))),
)

val TRAITS: List<TraitDef> = TRAITS_CORE + TRAITS_A + TRAITS_B
