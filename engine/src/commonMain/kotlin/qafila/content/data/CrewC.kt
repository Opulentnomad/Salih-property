package qafila.content.data

import qafila.content.CrewDef
import qafila.core.L
import qafila.model.Biome
import qafila.model.Role.*
import qafila.model.Skill.*

private fun storyC(id: String) = listOf("${id}_story_1", "${id}_story_2")

/** Seasoned specialists for the late season and the Pearl Coast; all unlocked through meta-progression. */
val CREW_C: List<CrewDef> = listOf(
    CrewDef("ateeq", L("عتيق النوخذة", "Ateeq the Old Captain"), GUIDE, mapOf(NAVIGATION to 4, LORE to 2), wage = 15, hireCost = 75,
        traits = listOf("sea_legs", "storyteller"),
        bio = L("قضى أربعين موسمًا نوخذةً على المغاصات، ثم باع سفينته وأقسم ألّا يعود إلى البحر... تقريبًا. يقود القوافل بالنجوم نفسها التي أبحر بها، ويسمّي الكثبان موجًا، ويتفقّد الريح قبل أن يلبس نعليه.",
            "Forty seasons a captain on the pearl banks, until he sold his boom and swore off the sea for good — more or less. He steers caravans by the same stars he once sailed by, calls every dune a wave, and checks the wind before he puts his sandals on."),
        story = storyC("ateeq"), unlock = "crew_ateeq", homeBiomes = setOf(Biome.COAST, Biome.SABKHA)),
    CrewDef("salma", L("سلمى البيطارة", "Salma the Camel-Doctor"), CAMELEER, mapOf(ANIMALS to 4, MEDICINE to 2), wage = 13, hireCost = 65,
        traits = listOf("gentle", "steady_hands"),
        bio = L("تعرف علّة الناقة من طريقة اجترارها، ولم يعضّها جمل قط، لأنها — كما تقول — تستأذن أولًا. تعلّمت الصنعة من جدّتها في البادية، ولهذا لا تعترف بها نقابة الجمّالين، وإن كانت ترسل في طلبها كلما اشتدّ القيظ.",
            "She can tell what ails a camel from the way it chews, and she has never once been bitten — because, she says, she asks first. She learned the craft from her grandmother out on the steppe, which is why the Cameleers' Guild won't recognise her, though it sends for her every time the summer bites."),
        story = storyC("salma"), unlock = "crew_salma", homeBiomes = setOf(Biome.STEPPE, Biome.WADI), female = true),
    CrewDef("sanad", L("سند الذئب الأليف", "Sanad the Tame Wolf"), GUARD, mapOf(COMBAT to 4, NAVIGATION to 1), wage = 14, hireCost = 70,
        traits = listOf("hardy", "proud"),
        bio = L("كان عين عصبة الذئب وكشّافها، حتى أمسك به حرس الدروب وخيّروه: السجن، أو ثلاثة مواسم يحرس فيها القوافل التي كان يغزوها. اختار الحراسة، ويسمّيه الرجال «الذئب الأليف»... من وراء ظهره فقط.",
            "He was the Wolf Band's eyes and scout, until the Road Wardens caught him and offered a choice: a cell, or three seasons guarding the very caravans he used to raid. He chose the caravans. The crew call him 'the Tame Wolf' — though only behind his back."),
        story = storyC("sanad"), unlock = "crew_sanad", homeBiomes = setOf(Biome.HARRAH, Biome.GRAVEL)),
    CrewDef("muneera", L("منيرة راصدة النجوم", "Muneera the Stargazer"), SCHOLAR, mapOf(LORE to 4, NAVIGATION to 2), wage = 14, hireCost = 70,
        traits = listOf("quick_learner"),
        bio = L("تحفظ تقويم النجوم القديم عن ظهر قلب: أيّ نجم يأتي بالرطب، وأيّها يجلب الغبار، ومتى يطلع سهيل فينكسر قيظ الصيف. يسألها الفلاحون عن موعد البذار، والتجار عن موعد الرحيل، وتنام هي حتى الضحى ولا تعتذر لأحد.",
            "She keeps the old star calendar in her head: which star brings the ripe dates, which brings the dust, and when Suhail rises to break the summer heat. Farmers ask her when to sow, merchants ask her when to leave, and she sleeps till mid-morning and apologises to nobody."),
        story = storyC("muneera"), unlock = "crew_muneera", homeBiomes = setOf(Biome.STEPPE, Biome.GRAVEL), female = true),
    CrewDef("nahar", L("نهار السهّار", "Nahar the Night Watchman"), GUARD, mapOf(COMBAT to 3, NAVIGATION to 1, ANIMALS to 1), wage = 11, hireCost = 55,
        traits = listOf("night_owl", "sharp_eyed"),
        bio = L("اسمه «نهار»، وهذا يُضحك القافلة كلها، فهو لم يرَ الظهر مستيقظًا منذ سنين. يحرس الليل بدلّة قهوة وأذنين تفرّقان الثعلب من اللصّ على مئة خطوة، ويقسم أن قافلته الأخيرة سُرقت في نوبته بيد رجال يعرفهم.",
            "His name means 'daytime', which the whole caravan finds hilarious: Nahar hasn't seen noon awake in years. He keeps the night watch with a coffee pot and a pair of ears that can tell a fox from a thief at a hundred paces — and he swears his last caravan was robbed on his watch by men he knows."),
        story = storyC("nahar"), unlock = "crew_nahar", homeBiomes = setOf(Biome.GRAVEL, Biome.SAND)),
    CrewDef("lateefa", L("لطيفة الحاسبة", "Lateefa the Reckoner"), NEGOTIATOR, mapOf(TRADE to 4, LORE to 1), wage = 15, hireCost = 75,
        traits = listOf("haggler", "frugal"),
        bio = L("كانت أمهر حاسبة في بيت الصرف، تجمع عمودًا من الأرقام أسرع مما يتنحنح التاجر. اسمها «لطيفة»، وهي لطيفة فعلًا... حتى يُختم العقد. تركت الصيارفة فجأة، ولا تحب أن تُسأل لماذا.",
            "She was the best reckoner at the House of Exchange, adding a column of figures faster than a merchant can clear his throat. Her name means 'gentle', and she is — right up until the contract is sealed. She left the money-changers abruptly, and doesn't care to be asked why."),
        story = storyC("lateefa"), unlock = "crew_lateefa", homeBiomes = setOf(Biome.GRAVEL, Biome.COAST), female = true),
    CrewDef("khamis", L("خميس مداوي الغاصة", "Khamis the Divers' Healer"), HEALER, mapOf(MEDICINE to 4, PROVISION to 1), wage = 14, hireCost = 70,
        traits = listOf("hardy", "gentle"),
        bio = L("غاص عشرين صيفًا على المغاصات، الفطام على أنفه والحجر في رجله، حتى خانته أذناه. صار اليوم يداوي ما كان يجمعه: لسعات القناديل، وجروح المحار، وطنين الآذان. وما زال يحبس نَفَسه أطول مما يصبر أحد على جداله.",
            "Twenty summers on the pearl banks, clip on his nose and stone on his foot, until his ears gave out. Now he treats everything he used to collect: jellyfish stings, oyster cuts, ringing ears. He can still hold his breath longer than anyone can hold an argument with him."),
        story = storyC("khamis"), unlock = "crew_khamis", homeBiomes = setOf(Biome.COAST)),
    CrewDef("badriya", L("بدرية المموّنة", "Badriya the Provisioner"), COOK, mapOf(PROVISION to 4, TRADE to 2), wage = 13, hireCost = 65,
        traits = listOf("thrifty_cook", "keen_nose"),
        bio = L("عشرين صيفًا وهي تموّن سفن الغوص: أربعة أشهر في البحر، وأربعون فمًا في كل سفينة، ولم يأكل السوس كيس رز واحدًا على عهدها. تحفظ التمر في عزّ القيظ، وتُضحك الغيص العابس في أشحّ الأيام.",
            "For twenty summers she provisioned the pearling fleets — four months at sea, forty mouths a boat, and not one sack of rice lost to weevils on her watch. She can make dates keep through a heatwave, and make a sulking diver laugh on the leanest day of the season."),
        story = storyC("badriya"), unlock = "crew_badriya", homeBiomes = setOf(Biome.COAST, Biome.WADI), female = true),
    CrewDef("mansour", L("منصور الوصيف", "Mansour the Runner-Up"), NEGOTIATOR, mapOf(TRADE to 3, LORE to 2), wage = 13, hireCost = 65,
        traits = listOf("silver_tongue", "cheerful"),
        bio = L("اسمه يعني «المنتصر»، وقد جاء ثانيًا في كل سباق دخله: سباق الهجن، ومساجلة الشعر، وسباق الميثاق في السوق الكبير مرتين. يعرف كل أمين في السوق باسمه وكنيته، ويضحك على حظه قبل أن يضحك عليه غيره.",
            "His name means 'the victorious', and he has come second in every race he ever entered: camel races, poetry contests, and the charter race at the Great Market — twice. He knows every market warden by name and nickname, and laughs at his own luck before anyone else can."),
        story = storyC("mansour"), unlock = "crew_mansour", homeBiomes = setOf(Biome.GRAVEL, Biome.STEPPE)),
    CrewDef("tarfa", L("طرفة دليلة السباخ", "Tarfa of the Salt Flats"), GUIDE, mapOf(NAVIGATION to 4, ANIMALS to 1), wage = 13, hireCost = 65,
        traits = listOf("sandborn", "hardy"),
        bio = L("سمّتها أمها على شجرة الطرفاء التي تنبت حيث لا ينبت شيء، فصارت مثلها. تعرف أيّ قشرة ملح تحمل الجمل وأيّها تبتلعه، وتمشي على السبخة كأنها تمشي في سوق تعرف كل دكاكينه.",
            "Her mother named her after the tamarisk, which grows where nothing else will, and she turned out just like it. She knows which salt crust will bear a camel and which will swallow it, and crosses a salt flat as if strolling through a market where she knows every stall."),
        story = storyC("tarfa"), unlock = "crew_tarfa", homeBiomes = setOf(Biome.SABKHA, Biome.SAND), female = true),
)
