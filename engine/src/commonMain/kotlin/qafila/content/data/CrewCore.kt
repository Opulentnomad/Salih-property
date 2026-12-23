package qafila.content.data

import qafila.content.CrewDef
import qafila.core.L
import qafila.model.Role.*
import qafila.model.Skill.*

val CREW_CORE: List<CrewDef> = listOf(
    CrewDef("salem", L("سالم الدليل", "Salem the Guide"), GUIDE, mapOf(NAVIGATION to 3, ANIMALS to 1, PROVISION to 1), wage = 9, hireCost = 40,
        traits = listOf("sharp_eyed"), bio = L("يقرأ النجوم كما يقرأ الناس الكتب، ويقسم أنه لم يضل طريقًا قط.", "Reads the stars as others read books, and swears he has never lost a road."),
        story = listOf("salem_story_1", "salem_story_2")),
    CrewDef("hessa", L("حصة الطبّاخة", "Hessa the Cook"), COOK, mapOf(PROVISION to 3, MEDICINE to 1), wage = 8, hireCost = 35,
        traits = listOf("cheerful"), bio = L("قِدرها لا يبرد، ولسانها لا يسكت، وقهوتها تصالح المتخاصمين.", "Her pot never cools, her tongue never rests, and her coffee reconciles enemies."),
        story = listOf("hessa_story_1", "hessa_story_2"), female = true),
    CrewDef("rashid", L("راشد الحارس", "Rashid the Guard"), GUARD, mapOf(COMBAT to 3, NAVIGATION to 1), wage = 11, hireCost = 55,
        traits = listOf("brave"), bio = L("حارس قليل الكلام كثير السهر، لا يحب القتال لكنه يحسنه.", "A guard of few words and long vigils, who dislikes fighting but does it well."),
        story = listOf("rashid_story_1", "rashid_story_2")),
    CrewDef("fahad", L("فهد المفاوض", "Fahad the Negotiator"), NEGOTIATOR, mapOf(TRADE to 3, LORE to 1), wage = 12, hireCost = 60,
        traits = listOf("frugal"), bio = L("يبتسم للتاجر حتى ينسى التاجر سعره الأول.", "Smiles at a merchant until the merchant forgets his opening price."),
        story = listOf("fahad_story_1", "fahad_story_2")),
    CrewDef("maryam", L("مريم المداوية", "Maryam the Healer"), HEALER, mapOf(MEDICINE to 3, PROVISION to 1), wage = 11, hireCost = 55,
        traits = listOf("hardy"), bio = L("تعرف لكل وجع عشبة، ولكل عشبة موسمًا.", "Knows a herb for every ache, and a season for every herb."),
        story = listOf("maryam_story_1", "maryam_story_2"), female = true),
    CrewDef("ubaid", L("عبيد الجمّال", "Ubaid the Cameleer"), CAMELEER, mapOf(ANIMALS to 3, NAVIGATION to 1), wage = 8, hireCost = 35,
        traits = listOf("hardy"), bio = L("يكلّم الإبل بأسمائها، وتجيبه.", "Calls every camel by name, and they answer."),
        story = listOf("ubaid_story_1", "ubaid_story_2")),
    CrewDef("nasser", L("ناصر الراوي", "Nasser the Reciter"), SCHOLAR, mapOf(LORE to 3, TRADE to 1), wage = 9, hireCost = 45,
        traits = listOf("storyteller"), bio = L("يحفظ أنساب الآبار وقصائد الصحراء وأسعار السنين الخوالي.", "Knows the lineages of wells, the poems of the desert, and the prices of years gone by."),
        story = listOf("nasser_story_1", "nasser_story_2")),
    CrewDef("mutlaq", L("مطلق الرامي", "Mutlaq the Archer"), GUARD, mapOf(COMBAT to 3, ANIMALS to 1), wage = 10, hireCost = 50,
        traits = listOf("sharp_eyed"), bio = L("رامٍ لا يخطئ، يصطاد الحبارى ويُبعد الذئاب.", "An archer who never misses: he hunts bustard and keeps wolves at bay."),
        story = listOf("mutlaq_story_1", "mutlaq_story_2")),
)
