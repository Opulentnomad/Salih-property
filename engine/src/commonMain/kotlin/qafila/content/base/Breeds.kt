package qafila.content.base

import qafila.content.CamelBreed
import qafila.core.L

val BREEDS: List<CamelBreed> = listOf(
    CamelBreed("majaheem", L("مجاهيم", "Majaheem"), L("سود أقوياء، يحملون الكثير ويمشون الهوينى.", "Dark and mighty: they carry much and stroll slowly."), 125.0, 34.0, 0.9, 1.1, 95),
    CamelBreed("wadh", L("وضح", "Wadh"), L("بيض كرام متوازنون في كل شيء.", "Noble white camels, balanced in all things."), 105.0, 30.0, 1.0, 1.0, 85),
    CamelBreed("shual", L("شُعل", "Shu'l"), L("شقر صبورون على العطش.", "Russet camels with legendary patience for thirst."), 105.0, 30.0, 0.97, 1.25, 90),
    CamelBreed("humr", L("حُمر", "Humr"), L("حمر خفاف، يحبهم الجمّالون.", "Light red camels, the cameleers' darlings."), 95.0, 28.0, 1.06, 1.0, 78),
    CamelBreed("omani", L("عمانيات", "Omani Racers"), L("سريعات رشيقات، قليلات الحمل.", "Swift and slender, but light of load."), 70.0, 22.0, 1.28, 0.9, 140),
    CamelBreed("baladi", L("بلديات", "Common Camels"), L("إبل عادية رخيصة تؤدي المهمة.", "Ordinary, cheap camels that get the job done."), 85.0, 26.0, 0.95, 0.95, 55),
)

/** Camel names for flavour, assigned by index. */
val CAMEL_NAMES: List<L> = listOf(
    L("صبحا", "Subha"), L("ريّا", "Rayya"), L("الأدهم", "Al-Adham"), L("ذلول", "Dhalul"), L("شامة", "Shama"),
    L("غزالة", "Ghazala"), L("مزنة", "Muzna"), L("الأشقر", "Al-Ashqar"), L("نوّار", "Nawwar"), L("هدباء", "Hadba"),
    L("صقرة", "Saqra"), L("البيضا", "Al-Bayda"), L("زعفرانة", "Za'farana"), L("ريح", "Rih"), L("قمرا", "Qamra"),
    L("سحاب", "Sahab"), L("نجمة", "Najma"), L("الحرّ", "Al-Hurr"), L("وطفا", "Watfa"), L("دانة", "Dana"),
    L("هملول", "Hamlul"), L("سلطانة", "Sultana"), L("المسك", "Al-Misk"), L("عفرا", "Afra"), L("شهلا", "Shahla"),
    L("بارق", "Bariq"), L("ظبية", "Dhabya"), L("الهيف", "Al-Hayf"), L("مها", "Maha"), L("شعلة", "Shu'la"),
)

/** Rival caravan masters. */
val RIVAL_NAMES: List<L> = listOf(
    L("ابن رميزان", "Ibn Rumayzan"), L("أم سالم التاجرة", "Umm Salim the Trader"), L("آل غيهب", "House of Ghayhab"),
    L("الشيخ مقبل", "Shaykh Muqbil"), L("ابن عويّد", "Ibn Uwayyid"), L("نورة بنت حمدان", "Noura bint Hamdan"),
)
