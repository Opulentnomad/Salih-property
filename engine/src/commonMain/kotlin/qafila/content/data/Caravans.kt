package qafila.content.data

import qafila.content.CaravanDef
import qafila.content.Mod
import qafila.core.L
import qafila.model.NodeKind
import qafila.model.Skill.*
import qafila.model.Stat

val CARAVANS: List<CaravanDef> = listOf(
    CaravanDef(
        "peddler", L("قافلة الدلّال", "The Peddler"),
        L("ثلاث رواحل ودليل وطباخة وقلب لا يهاب السوق. بداية متوازنة لمن يتعلم الدروب.",
          "Three camels, a guide, a cook and a heart unafraid of the bazaar. A balanced start for learning the roads."),
        gold = 480, camels = listOf("baladi", "baladi", "humr"), crew = listOf("salem", "hessa"),
        water = 30, food = 30,
        leaderSkills = mapOf(TRADE to 2, NAVIGATION to 1, COMBAT to 1, PROVISION to 1, MEDICINE to 0, LORE to 1, ANIMALS to 1),
        startKinds = listOf(NodeKind.TOWN, NodeKind.OASIS),
    ),
    CaravanDef(
        "incense_runner", L("عدّاء اللبان", "The Incense Runner"),
        L("تبدأ من بساتين الجنوب وعلى ظهور إبلك لبان حوجري. الطريق إلى الشمال طويل ومجزٍ.",
          "You begin in the southern groves with hojari frankincense on your camels. The road north is long and rewarding."),
        gold = 300, camels = listOf("shual", "wadh", "wadh"), crew = listOf("salem", "rashid"), cargo = mapOf("frankincense" to 12),
        leaderSkills = mapOf(TRADE to 2, NAVIGATION to 2, COMBAT to 1, PROVISION to 1, MEDICINE to 0, LORE to 1, ANIMALS to 1),
        startKinds = listOf(NodeKind.TOWN), startArchetypes = listOf("incense_grove"), rep = mapOf("incense_south" to 15),
        unlock = "caravan_incense_runner", unlockHint = L("أكمل أي موسم بنجاح.", "Win any season."),
    ),
    CaravanDef(
        "pearl_merchant", L("تاجر اللؤلؤ", "The Pearl Merchant"),
        L("خزنتك في صرّة صغيرة: دانات قليلة ومال وفير. لكن الإبل قليلة والبحر لا يحمل عنك.",
          "Your treasury fits in a small pouch: a few pearls and plenty of coin. But camels are few, and the sea won't carry you inland."),
        gold = 620, camels = listOf("wadh", "humr"), crew = listOf("fahad"), cargo = mapOf("pearls" to 3),
        leaderSkills = mapOf(TRADE to 3, NAVIGATION to 1, COMBAT to 0, PROVISION to 1, MEDICINE to 0, LORE to 1, ANIMALS to 1),
        startKinds = listOf(NodeKind.PORT), rep = mapOf("coast_guild" to 15),
        unlock = "caravan_pearl_merchant", unlockHint = L("بِع لؤلؤًا بقيمة ١٥٠٠ دينار في موسم واحد.", "Sell 1,500 dinars of pearls in one season."),
    ),
    CaravanDef(
        "bookseller", L("الورّاق الجوّال", "The Wandering Bookseller"),
        L("صناديق كتب وراوية يحفظ ألف بيت. تفتح لك المعرفة أبوابًا لا يفتحها المال.",
          "Crates of books and a reciter who knows a thousand verses. Knowledge opens doors that coin cannot."),
        gold = 460, camels = listOf("baladi", "baladi", "humr"), crew = listOf("nasser", "hessa"), cargo = mapOf("manuscripts" to 3),
        leaderSkills = mapOf(TRADE to 1, NAVIGATION to 1, COMBAT to 0, PROVISION to 1, MEDICINE to 1, LORE to 3, ANIMALS to 1),
        startKinds = listOf(NodeKind.CITY, NodeKind.TOWN), rep = mapOf("scribes" to 20),
        mods = listOf(Mod(Stat.EVENT_RATE_PCT, 10.0)),
        unlock = "caravan_bookseller", unlockHint = L("ادخل ٥ أطلال مختلفة عبر المواسم.", "Explore 5 ruins across your seasons."),
    ),
    CaravanDef(
        "cameleer", L("شيخ الجمّالين", "The Master Cameleer"),
        L("سبع رواحل وجيب شبه فارغ. الحمولة الكبيرة تحتاج عقلًا يعرف ماذا يحمل.",
          "Seven camels and a nearly empty purse. A big load needs a mind that knows what to carry."),
        gold = 220, camels = listOf("majaheem", "majaheem", "wadh", "humr", "baladi", "baladi", "shual"), crew = listOf("ubaid", "salem"),
        leaderSkills = mapOf(TRADE to 1, NAVIGATION to 2, COMBAT to 1, PROVISION to 1, MEDICINE to 0, LORE to 0, ANIMALS to 3),
        startKinds = listOf(NodeKind.CAMP, NodeKind.OASIS), rep = mapOf("cameleers" to 20),
        unlock = "caravan_cameleer", unlockHint = L("امتلك ١٠ إبل في وقت واحد.", "Own 10 camels at once."),
    ),
    CaravanDef(
        "heir", L("وريث السوق", "The Market Heir"),
        L("مال أبيك كثير وخبرتك قليلة، وابن عمك ينافسك على الميثاق. تبدأ بعيدًا عن الحاضرة.",
          "Your father's money is plentiful, your experience thin, and your cousin races you for the charter. You start far from the capital."),
        gold = 1150, camels = listOf("omani", "omani"), crew = listOf("fahad", "maryam"),
        leaderSkills = mapOf(TRADE to 3, NAVIGATION to 0, COMBAT to 0, PROVISION to 0, MEDICINE to 0, LORE to 2, ANIMALS to 0),
        startKinds = listOf(NodeKind.TOWN, NodeKind.PORT), rep = mapOf("great_market" to 15, "money_changers" to 10),
        mods = listOf(Mod(Stat.WAGE_PCT, 15.0)),
        unlock = "caravan_heir", unlockHint = L("أنهِ موسمًا بصافي ثروة ٨٠٠٠ دينار.", "Finish a season worth 8,000 dinars."),
    ),
    CaravanDef(
        "warden", L("فارس الدرب", "The Road Warden"),
        L("حارسان مدرّبان وسيف معلّق للزينة لا للبطش. الغزاة يعرفونك، وحرس الدروب يحبونك.",
          "Two trained guards and a sword worn for show, not for cruelty. Raiders know your name; the Wardens love you."),
        gold = 430, camels = listOf("majaheem", "wadh", "baladi"), crew = listOf("rashid", "mutlaq"), items = listOf("spears"),
        leaderSkills = mapOf(TRADE to 1, NAVIGATION to 1, COMBAT to 3, PROVISION to 1, MEDICINE to 1, LORE to 0, ANIMALS to 1),
        startKinds = listOf(NodeKind.KHAN, NodeKind.TOWN), rep = mapOf("road_wardens" to 25, "wolves" to -20),
        unlock = "caravan_warden", unlockHint = L("انتصر في ١٠ مواجهات عبر المواسم.", "Win 10 encounters across your seasons."),
    ),
    CaravanDef(
        "nomad", L("الرحّال", "The Nomad"),
        L("أربع رواحل صبورة ودليل من أهل النفود. تشرب أقل وتعرف آبارًا لا يعرفها غيرك.",
          "Four patient camels and a guide of the sands. You drink less and know wells no one else does."),
        gold = 260, camels = listOf("shual", "shual", "humr", "humr"), crew = listOf("salem"),
        leaderSkills = mapOf(TRADE to 1, NAVIGATION to 3, COMBAT to 1, PROVISION to 2, MEDICINE to 0, LORE to 1, ANIMALS to 2),
        startKinds = listOf(NodeKind.CAMP, NodeKind.OASIS), rep = mapOf("sand_tribes" to 20),
        mods = listOf(Mod(Stat.WATER_USE_PCT, -15.0), Mod(Stat.FORAGE, 1.0)),
        unlock = "caravan_nomad", unlockHint = L("اقطع ٥٠ مرحلة عبر النفود.", "Cross 50 sand-sea legs across your seasons."),
    ),
)
