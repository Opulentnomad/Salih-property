package qafila.content.data

import qafila.content.Mod
import qafila.content.TraitDef
import qafila.core.L
import qafila.model.Stat

val TRAITS_A: List<TraitDef> = listOf(
    TraitDef("night_owl", L("سهّار", "Night Owl"),
        L("يحرس آخر الليل راضيًا، ولا يُكلَّم قبل الضحى.", "Gladly takes the late watch; best not spoken to before noon."),
        listOf(Mod(Stat.DANGER_PCT, -3.0), Mod(Stat.MORALE_DAILY, -0.1))),
    TraitDef("haggler", L("مكاسِر", "Haggler"),
        L("لا يدفع السعر الأول أبدًا، ولا يدع أحدًا ينسى ذلك.", "Never pays the first price, and never lets anyone forget it."),
        listOf(Mod(Stat.PRICE_SPREAD_PCT, -5.0), Mod(Stat.REPUTATION_PCT, -3.0))),
    TraitDef("steady_hands", L("يد ثابتة", "Steady Hands"),
        L("يرصّ الزجاج كأنه بيض، ويخيط الجرح دون رجفة.", "Packs glass like eggs and stitches a wound without a tremor."),
        listOf(Mod(Stat.BREAKAGE_PCT, -15.0), Mod(Stat.MEDICINE, 0.5))),
    TraitDef("homesick", L("مشتاق", "Homesick"),
        L("يعدّ الأيام إلى أهله، ويمشي أسرع لأجلها.", "Counts the days until home, and walks faster for it."),
        listOf(Mod(Stat.MORALE_DAILY, -0.2), Mod(Stat.SPEED_PCT, 2.0))),
    TraitDef("quick_learner", L("لَقِن", "Quick Learner"),
        L("يرى الشيء مرة، ويتقنه في الثانية، ويعلّمه في الثالثة.", "Sees a thing once, masters it the second time, teaches it the third."),
        listOf(Mod(Stat.LORE, 0.5), Mod(Stat.TRADE, 0.5))),
    TraitDef("keen_nose", L("شمّام", "Keen Nose"),
        L("يشمّ المطر قبل يوم، والتمر الفاسد من آخر القافلة.", "Smells rain a day off, and a spoiled date from the far end of the caravan."),
        listOf(Mod(Stat.FORAGE, 1.0), Mod(Stat.SPOILAGE_PCT, -10.0))),
    TraitDef("gentle", L("ليّن الجانب", "Gentle"),
        L("يهدّئ الناقة المذعورة والخاطر المكسور على السواء.", "Calms a frightened camel and a frayed temper alike."),
        listOf(Mod(Stat.CAMEL_REGEN, 0.5), Mod(Stat.MORALE_DAILY, 0.2))),
    TraitDef("proud", L("أنوف", "Proud"),
        L("يعمل ضعف غيره كي لا يسبقه أحد، ويحمل الإساءة طويلًا.", "Works twice as hard never to be outdone, and nurses a slight for days."),
        listOf(Mod(Stat.REPUTATION_PCT, 5.0), Mod(Stat.MORALE_DAILY, -0.2))),
)
