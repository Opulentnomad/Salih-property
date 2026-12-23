package qafila.content.events

import qafila.content.EventDef
import qafila.dsl.*
import qafila.model.*

/**
 * Desert road events: sand seas (SAND), gravel plains (GRAVEL), lava fields (HARRAH) and salt flats (SABKHA),
 * weather/season events valid on any road, and chained storylines:
 *  - Badriya's lost caravan: des_lost_caravan -> chain_des_badriya_thanks -> chain_des_badriya_tip
 *  - The half map: des_petroglyphs -> chain_des_map_riddle -> chain_des_hidden_well
 *  - The well feud: des_well_feud -> chain_des_feud_council -> chain_des_feud_peace | chain_des_feud_grudge
 *  - Mish'al's runaway camel: des_stray_camel_boy -> chain_des_boy_father
 *  - Hazza of the Wolves: des_wounded_wolf -> chain_des_wolf_debt
 *
 * Writing rule used throughout: {actor} may be any crew member of any gender, so Arabic never puts a verb
 * in agreement with {actor}, and English never uses a pronoun for {actor}.
 */
val DESERT_EVENTS: List<EventDef> = listOf(

    // ===================================================================== SAND — dune seas

    event("des_singing_dune", Trigger.TRAVEL) {
        title("الكثيب الذي يغنّي", "The Dune That Sings")
        text("عند العصر انزلق الرمل عن سفح كثيب عالٍ، فانطلق منه هدير عميق كأن طبلًا كبيرًا يُقرع تحت الأرض. توقفت الإبل ورفعت رؤوسها، وتلفّت الرفاق بعضهم إلى بعض. وجاء همس {actor}: «وش ذا الصوت؟ الكثيب يكلّمنا!» الهدير يعلو كلما انهال الرمل، ثم يخفت ويعود. القافلة تنتظر منك كلمة قبل أن تتفرق بها الظنون.",
            "Late in the afternoon, sand slid down the face of a tall dune and a deep boom rolled out of it, as if someone were beating a giant drum underground. The camels froze, ears up. “Is the dune… talking to us?” whispered {actor}. The roar swelled each time the sand poured, faded, then came back. The caravan is waiting for you to say something before imaginations bolt off without them.")
        cond(biome(Biome.SAND))
        art = "dunes"
        choice("نشرح لهم سرّ الرمل", "Explain what the sand is doing") {
            check(Skill.LORE, 3)
            success("شرحت أن حبات الرمل الجافة إذا انزلقت معًا طنّت كالوتر المشدود. ضحك الرفاق من خوفهم، وصار الكثيب حديث السمر تلك الليلة.",
                "You explained that dry grains sliding together hum like a plucked string. The crew laughed at their own fright, and the dune became the evening's favourite story.") { morale(6) }
            failure("تلعثمت في الشرح فلم يقتنع أحد. ساروا صامتين يلتفتون خلفهم طوال الطريق.",
                "Your explanation came out tangled and nobody bought it. They walked on in silence, glancing over their shoulders all the way.") { morale(-4) }
        }
        choice("نتزحلق على الكثيب!", "Slide down it ourselves!") {
            outcome("تسابق الجميع على السفح فهدر الكثيب مع كل واحد منهم، وعلت الضحكات على الهدير. ظلّوا ينفضون الرمل من ثيابهم حتى المغرب.",
                "The crew raced down the slope, the dune booming under each of them, the laughter louder than the sand. Everyone was shaking grains out of their clothes until sunset.") { morale(7); water(-3) }
        }
        choice("نمضي ولا نلتفت", "Keep moving, eyes front") {
            outcome("أمرت بالمسير فمضت القافلة سريعًا. لم يرتعب أحد، لكن أحدًا لم يبتسم أيضًا.",
                "You ordered the march on and the caravan moved off briskly. Nobody panicked — but nobody smiled, either.") { morale(-2) }
        }
        choice("نترك الراوية يحكي", "Let our scholar tell its tale") {
            requires(role(Role.SCHOLAR))
            outcome("أنشد الراوية أبياتًا قديمة عن رمال تغنّي للمسافرين، ثم شرح سرّها ببساطة تفهمها الإبل. نام الرفاق تلك الليلة وهم يدندنون.",
                "Your scholar chanted old verses about sands that sing to travellers, then explained the trick so plainly even the camels followed. The crew fell asleep humming.") { morale(8) }
        }
    },

    event("des_soft_sand", Trigger.TRAVEL) {
        title("رمل رخو", "Soft Sand")
        text("دخلت القافلة بين كثبان ناعمة كالطحين، وصارت أخفاف الإبل تغوص حتى الركب. الناقة الأثقل حملًا تئنّ وتبرك كل بضع خطوات، والرمل ينهال على الأحمال كلما حاولت النهوض. الطريق إلى {dest} يمرّ من هنا، أو يلتف حول الكثبان مسيرة يوم. وجاء صوت {actor} من آخر القافلة: «على هونكم، الرمل ما يرحم المستعجل!»",
            "The caravan wades into dunes as fine as flour, and the camels sink to their knees at every step. The most heavily loaded cow groans and kneels every few paces, and sand spills over the packs each time she struggles up. The road to {dest} runs straight through here, or loops around the dunes for a full day. From the back of the line comes {actor}'s voice: “Easy now — sand never forgives a hurry.”")
        cond(biome(Biome.SAND))
        once = false
        art = "dunes"
        choice("نفرّغ الأحمال ونحملها بأيدينا", "Unload and carry the packs across") {
            outcome("حمل الجميع الأحمال كثيبًا بعد كثيب. تعبت الأكتاف وسلمت الظهور، ظهور الإبل على الأقل.",
                "Everyone hauled the loads across, dune after dune. Shoulders ached, but the backs were spared — the camels' backs, at least.") { morale(-4); water(-3) }
        }
        choice("نلتف حول الكثبان", "Go around the dunes") {
            outcome("سلكتم الطريق الطويل على أرض أصلب. وصلتم متأخرين يومًا، لكن كل ناقة وصلت كما بدأت.",
                "You took the long way over firmer ground. A day late, but every camel arrived in the shape it started in.") { days(1) }
        }
        choice("نشقّ الرمل كما نحن", "Push straight through") {
            check(Skill.ANIMALS, 3)
            success("حُدِيت الإبل بصوت رخيم فسارت على إيقاعه خطوة خطوة حتى عبرتم. عرق كثير وخسارة لا تُذكر.",
                "Someone struck up a camel-driver's chant and the string found its rhythm, step by step, until you were through. Plenty of sweat, very little loss.") { camelHealth(-3) }
            failure("تعثرت الإبل وانقلب حمل كامل في الرمل فضاع بعضه. خرجتم من الجهة الأخرى والإبل منهكة.",
                "Camels stumbled, a whole load tipped into the sand and some of it was never found. You came out the far side with an exhausted string.") { camelHealth(-12); loseCargoPct(5) }
        }
        choice("نترك الجمّال يختار المسلك", "Let the cameleer pick the line") {
            requires(role(Role.CAMELEER))
            outcome("قرأ الجمّال لون الرمل وتموّجه، فوجد حافة صلبة لا يراها غيره. عبرتم وكأن الكثبان أفسحت لكم الطريق.",
                "Your cameleer read the colour and ripple of the sand and found a firm spine nobody else could see. You crossed as if the dunes had stepped aside.") { morale(3) }
        }
    },

    event("des_lost_tracks", Trigger.TRAVEL) {
        title("درب محته الريح", "Tracks the Wind Erased")
        text("هبّت ريح الليل فطمست كل أثر. حين أصبحتم كانت الكثبان قد غيّرت أماكنها كأنها تحركت وأنتم نيام، والعلامات التي حفظتموها بالأمس اختفت تحت الرمل. الشمس تشرق من مكانها المعتاد على الأقل، لكن {dest} قد تكون خلف أي كثيب من هذه الكثبان المتشابهة. والماء لا يحتمل التجريب طويلًا.",
            "The night wind wiped out every track. By morning the dunes had rearranged themselves, as if they'd wandered off while you slept, and yesterday's landmarks lay buried. At least the sun still rises in the usual place — but {dest} could be behind any one of these identical sand hills, and your water won't survive much trial and error.")
        cond(biome(Biome.SAND))
        art = "dunes"
        choice("نتبع الدليل وقراءته للكثبان", "Follow the guide's reading of the dunes") {
            requires(role(Role.GUIDE))
            outcome("قرأ الدليل اتجاه الريح في تموّج الرمل وانحدار الكثبان، فاستقام الدرب. بل ولاحت لكم مسالك لم تعرفوها.",
                "Your guide read the wind in the ripples and the slip-faces, and the road straightened out. Better still, a few unknown paths came to light.") { reveal(2) }
        }
        choice("نهتدي بالشمس والظل", "Steer by the sun and our shadows") {
            check(Skill.NAVIGATION, 3)
            success("غرزتم عصا ورصدتم ظلها فعرفتم الوجهة. وفي الطريق لاح لكم درب لم يكن على البال.",
                "You planted a stick, watched its shadow and found your bearing. Along the way an unfamiliar trail came into view.") { reveal(1) }
            failure("دار بكم الطريق نصف يوم قبل أن تعرفوا أين أنتم. شربت القافلة كثيرًا من القلق والماء معًا.",
                "The road walked you in circles for half a day before you knew where you were. The caravan drank a lot of water — and a lot of worry.") { days(1); water(-4) }
        }
        choice("نعود إلى آخر علامة نعرفها", "Backtrack to the last landmark we trust") {
            outcome("رجعتم حتى صخرة تعرفونها ثم بدأتم من جديد. خسرتم يومًا وكسبتم يقينًا.",
                "You retraced your steps to a rock you knew and started again. A day lost, a certainty gained.") { days(1); water(-2) }
        }
    },

    event("des_gazelles", Trigger.TRAVEL) {
        title("قطيع الريم", "A Herd of Gazelles")
        text("مع أول الضوء ظهر قطيع من الريم على قمة كثيب، بيض البطون، رشيقة كأنها لا تلمس الرمل. وقفت تنظر إلى القافلة لحظة، ثم عادت ترعى بين نبات الأرطى غير مكترثة بكم. اللحم الطري حلم القافلة منذ أيام، والمؤونة لا تزيد بالتمني. لكن المنظر نفسه أجمل من أن يُفسد بسهولة.",
            "At first light a herd of white-bellied gazelles appears on a dune crest, so light-footed they barely seem to touch the sand. They study the caravan for a moment, then go back to nibbling the arta shrubs, entirely unbothered. Fresh meat has been the camp's daydream for days, and provisions don't grow by wishing. Then again, the sight itself is almost too lovely to spoil.")
        cond(biome(Biome.SAND))
        art = "beast"
        choice("نطلق السلوقي", "Loose the saluki") {
            requires(item("saluki"))
            outcome("انطلق السلوقي كالسهم وعاد بصيد يكفي القافلة أيامًا. أكل الجميع حتى شبعوا، وأكل السلوقي أكثر منهم.",
                "The saluki shot off like an arrow and came back with enough for days. Everyone ate their fill; the saluki ate rather more.") { food(9); morale(4) }
        }
        choice("نتربص لها بالقوس", "Stalk them with bows") {
            check(Skill.COMBAT, 3)
            success("زحف الرماة خلف الكثيب وأصابوا. عشاء الليلة سيُذكر طويلًا.",
                "The archers crept behind the dune and their aim was true. Tonight's supper will be remembered.") { food(6); morale(3) }
            failure("فرّ القطيع عند أول حركة، وعاد الصيادون بالعطش والرمل بين أسنانهم.",
                "The herd bolted at the first twitch, and the hunters came back with nothing but thirst and sand in their teeth.") { water(-3); morale(-2) }
        }
        choice("نتركها ونتفرج", "Just watch them") {
            outcome("جلس الجميع على الرمل يتأملون القطيع حتى غاب. قال أحدهم إن هذا أطيب ما ذاقه منذ أسابيع، ولم يكن قد أكل لقمة.",
                "Everyone sat in the sand watching until the herd drifted out of sight. Someone said it was the best thing they'd tasted in weeks — and they hadn't eaten a bite.") { morale(5) }
        }
    },

    event("des_truffle_hunters", Trigger.TRAVEL) {
        title("صيّادو الفقع", "Truffle Hunters")
        text("بعد أمطار الوسم تشققت الأرض عن الفقع. أسرة كاملة تمشي منحنية بين الكثبان، تقودها جدة حادة البصر تعرف الحبة تحت الرمل من انتفاخ صغير لا يراه غيرها. سلالهم تمتلئ بالكمأ الأبيض والأحمر. لوّحت لكم الجدة: «حيّاكم! الفقع هالسنة خير، تشترون ولا تجربون حظكم؟»",
            "The Wasm rains have cracked the ground open over the truffles. A whole family works the dunes bent double, led by a sharp-eyed grandmother who can spot a truffle from a bump in the sand nobody else would notice. Their baskets brim with white and red desert truffles. She waves you over: “Welcome! A fine truffle year. Buying, or trying your luck?”")
        cond(biome(Biome.SAND, Biome.GRAVEL), season(SeasonPhase.WINTER, SeasonPhase.SPRING))
        weight = 12.0
        art = "camp"
        choice("نشتري سلة", "Buy a basket") {
            requires(gold(25))
            outcome("اشتريت سلة عامرة، وزادت الجدة حفنة فوقها كرمًا منها. عشاء الليلة فقع مشوي على الجمر.",
                "You bought a heaping basket, and the grandmother tossed in an extra handful for good measure. Tonight: truffles roasted on the coals.") { gold(-25); food(8); morale(4) }
        }
        choice("ننضم إلى البحث", "Join the hunt") {
            check(Skill.PROVISION, 2)
            success("علّمتكم الجدة كيف تُقرأ شقوق الأرض، فامتلأت أكياسكم. ضحكت: «زين، صرتوا من أهل الفقع!»",
                "The grandmother taught you to read the cracks in the ground, and your sacks filled up. She laughed: “Look at you — proper truffle folk now!”") { food(10); morale(3) }
            failure("حفرتم نصف يوم ولم تجدوا إلا حبات قليلة وترابًا كثيرًا. ضحكت الجدة ضحكة لطيفة جدًا، ومؤلمة جدًا.",
                "Half a day of digging produced a few truffles and a great deal of dirt. The grandmother's laugh was very kind, and very painful.") { food(3); days(1) }
        }
        choice("نقايض بالتمر", "Trade dates for truffles") {
            requires(hasGood("dates", 5))
            outcome("فرحت الأسرة بالتمر، فالفقع بلا تمر نصف وجبة. خرجتم بسلتين ودعوة لزيارة مضاربهم.",
                "The family were delighted — truffles without dates are only half a meal. You left with two baskets and an invitation to their tents.") { good("dates", -5); food(10); rep("sand_tribes", 4) }
        }
        choice("نسلّم ونمضي", "Greet them and move on") {
            outcome("تبادلتم السلام والأخبار ومضيتم. لوّح لكم الصغار حتى غبتم.",
                "You swapped greetings and news and went on your way. The children waved until you were out of sight.") { morale(1) }
        }
    },

    event("des_stray_camel_boy", Trigger.TRAVEL) {
        title("الناقة الشاردة", "The Runaway Camel")
        text("ولد في العاشرة يركض حافيًا خلف ناقة شقحاء شردت منه، وعقاله يتطاير في يده. كلما اقترب منها رفعت ذيلها وابتعدت كأنها تلعب معه. توقف حين رآكم يلهث: «يا جماعة الخير، هذي ناقة أبوي... لو رجعت بدونها ما لي رجعة!» والناقة نفسها تقف غير بعيد، تمضغ وتنظر إليكم بتعالٍ عجيب.",
            "A barefoot boy of about ten is chasing a white-flecked she-camel, a hobble rope flapping in his fist. Every time he gets close she flicks her tail and trots off, as if this were a game. Spotting you, he stops, panting: “Please — she's my father's! If I go home without her, I'm not going home at all!” The camel stands a little way off, chewing, regarding you all with tremendous disdain.")
        cond(biome(Biome.SAND))
        art = "dunes"
        choice("نحاصرها بهدوء", "Corner her gently") {
            check(Skill.ANIMALS, 3)
            success("طوّقتموها على مهل حتى ملّت اللعب ومدّت رأسها للعقال. عانق الولد رقبتها، ثم أخبركم أن اسمه مشعل وأن أباه سيعرف من أعانه.",
                "You closed in slowly until she tired of the game and offered her head to the rope. The boy hugged her neck, told you his name was Mish'al, and swore his father would hear who had helped.") {
                morale(4); flag("des_helped_mishal"); chain("chain_des_boy_father", 4)
            }
            failure("ركضت الناقة بين إبلكم ففزّعتها، وتبعثرت القافلة ساعات قبل أن تمسكوا بها. شكركم الولد، لكن إبلكم لن تسامح بسهولة.",
                "She bolted straight through your string and scattered it, and it took hours to round everyone up. The boy thanked you — your own camels were less forgiving.") { camelHealth(-4); days(1) }
        }
        choice("يصفّر لها الجمّال", "Have the cameleer whistle her in") {
            requires(role(Role.CAMELEER))
            outcome("صفّر الجمّال صفرة قصيرة يعرفها كل بعير في الجزيرة، فأقبلت الناقة طائعة كأنها تعتذر. فغر الولد فاه، ثم قال إن اسمه مشعل وإن أباه سيسمع بهذا.",
                "Your cameleer gave one short whistle that every camel on the peninsula seems to understand, and she ambled over looking almost apologetic. The boy's jaw dropped. He said his name was Mish'al, and that his father would hear of this.") {
                morale(5); flag("des_helped_mishal"); chain("chain_des_boy_father", 4)
            }
        }
        choice("نعطيه ماءً وندلّه على مضاربه", "Give him water and point him home") {
            outcome("شرب الولد وابتسم، ثم عاد يركض خلف ناقته بعزيمة جديدة. لعلّه يلحقها قبل المغرب.",
                "The boy drank, grinned, and went back to the chase with fresh resolve. Perhaps he'll catch her before sunset.") { water(-2); morale(1) }
        }
    },

    event("des_night_crossing", Trigger.TRAVEL) {
        title("سُرى الليل", "Travelling by Night")
        text("الحرّ في النفود يكوي حتى المساء، والقِرب تخسر من مائها كل ساعة نهار. والاقتراح على لسان {actor} منذ الصباح: أن تسروا بالليل وتقيلوا في الظل نهارًا، كما يفعل أهل الرمل منذ القدم. لكن الكثبان في الظلام تتشابه، والنجوم وحدها تدل من يعرف لغتها. ومن ضلّ في الليل أصبح في مكان لا يعرفه.",
            "In the sand sea the heat bakes on until evening, and the waterskins lose a little more with every daylight hour. All morning {actor} has been making the same suggestion: travel by night and sleep through the day in whatever shade you can rig, the old way of the sand folk. But in the dark every dune looks alike, and only the stars point the way — to those who speak their language.")
        cond(biome(Biome.SAND))
        art = "night"
        choice("نسري بهدي النجوم والأداة", "Travel by night, instrument in hand") {
            requires(anyOf(item("kamal"), item("star_chart")))
            outcome("قستم ارتفاع النجم بالأداة كل ساعة، فاستقام السُّرى كخيط مشدود. أصبحتم وقد وفّرتم ماءً وجهدًا كثيرًا.",
                "Every hour you measured a star's height against your instrument, and the night march ran straight as a pulled thread. Dawn found you with water and strength to spare.") { water(5); morale(3) }
        }
        choice("نسري بالعين والذاكرة", "Travel by night on eye and memory") {
            check(Skill.NAVIGATION, 4)
            success("عرفتم الجدي وثبّتم عليه الوجهة، ومشت القافلة في برد الليل كأنها في نزهة.",
                "You found the Pole Star, fixed your heading, and the caravan strolled through the cool night like it was an outing.") { water(4) }
            failure("تاهت بكم النجوم بين الكثبان، فأصبحتم بعيدين عن الدرب، متعبين وضيّقي الخلق.",
                "The stars slipped away behind the dunes and dawn found you well off the road, tired and short-tempered.") { days(1); morale(-4) }
        }
        choice("نسير نهارًا كالعادة", "March by day as usual") {
            outcome("اخترتم الطريق المضمون تحت الشمس. وصلتم بخير، والقِرب أخف مما تحبون.",
                "You chose the sure road under the sun. You arrived fine, with waterskins lighter than you'd like.") { water(-4) }
        }
    },

    event("des_buried_cache", Trigger.TRAVEL) {
        title("ما كشفته الريح", "What the Wind Uncovered")
        text("في منخفض بين كثيبين كشفت الريح عن طرف خُرج جلدي قديم، ثم آخر، ثم ثالث. بقايا قافلة مرّت من هنا قبل سنين طويلة، يبدو أنها خففت أحمالها على عجل ولم تعد. على أحد الخروج وسم قبيلة محفور في الجلد، باهت لكنه واضح. الرمل حولها ناعم، والحفر سيأخذ وقتًا.",
            "In a hollow between two dunes, the wind has bared the corner of an old leather saddlebag — then another, then a third. The remains of a caravan that passed long ago, it seems, dropping its loads in a hurry and never coming back. One bag carries a tribal brand burned into the leather, faded but still legible. The sand around them is soft; digging will take time.")
        cond(biome(Biome.SAND))
        art = "ruins"
        choice("نحفر ونأخذ كل شيء", "Dig it all out and take everything") {
            outcome("قضيتم النهار في الحفر، فخرجت أوانٍ نحاسية وصُرر فيها بقايا لبان ما زال يعبق. غنيمة لا بأس بها.",
                "A full day's digging turned up copper pots and pouches of frankincense that still smell faintly sweet. Not a bad haul.") { days(1); good("copper", 4); good("frankincense", 2) }
        }
        choice("نأخذ الظاهر فقط ونمضي", "Take what's showing and move on") {
            outcome("سحبتم الخُرج الأقرب دون حفر. فيه أوانٍ فخارية سليمة ولا شيء غيرها.",
                "You tugged loose the nearest bag without digging. Inside: some intact pottery and nothing more.") { good("pottery", 4) }
        }
        choice("نحمل الخُرج الموسوم إلى أهله", "Return the branded bag to its tribe") {
            outcome("سألتم عن الوسم في أول مضارب لقيتموها، فعرفه كبيرهم ودمعت عيناه: كان لجدّه. صار لكم عند أهل الرمل جميل لا يُنسى.",
                "You carried the branded bag to the first camp you met. Their elder knew it at once, eyes wet: it had belonged to his grandfather. The sand tribes won't forget that kindness.") { rep("sand_tribes", 7); morale(3) }
        }
    },

    event("des_ghada_grove", Trigger.TRAVEL) {
        title("ظلال الغضا", "In the Shade of the Ghada")
        text("بين الكثبان أيكة من شجر الغضا، ظلها وارف وحطبها أطيب حطب في الصحراء، جمره يبقى حتى الصباح. أمام الأشجار تلمع عينا {actor}: «يا جماعة، حطب مثل هذا ما يتفوّت! خلونا نطبخ طبخة تذكرونها.» الإبل وجدت بين الجذوع مرعى، والجميع يحتاج راحة. لكن الطريق ما زال طويلًا.",
            "Among the dunes stands a grove of ghada trees: deep shade, and the finest firewood in the desert — its embers glow until dawn. {actor}'s eyes light up: “Folks, wood like this doesn't come twice! Let's cook something you'll still be talking about next season.” The camels have found grazing between the trunks, and everyone could use a rest. Still, the road ahead is long.")
        cond(biome(Biome.SAND))
        actor = Role.COOK
        art = "camp"
        choice("نخيّم يومًا كاملًا", "Make camp for a full day") {
            outcome("فاحت من قِدر {actor} روائح تُسيل اللعاب، ورعت الإبل حتى شبعت. نهضتم في الصباح كأن الرحلة بدأت لتوّها.",
                "{actor} worked wonders over the ghada coals while the camels grazed their fill. You set off next morning feeling like the journey had only just begun.") { days(1); morale(8); camelHealth(8); food(-3) }
        }
        choice("وجبة ساخنة سريعة ونكمل", "A quick hot meal, then onwards") {
            outcome("أكلة واحدة على جمر الغضا، لكنها كانت كافية لترفع الرؤوس.",
                "Just one meal over ghada embers — but enough to lift every head.") { food(-2); morale(4) }
        }
        choice("نحمل من الحطب ما نقدر ونمضي", "Load up firewood and keep going") {
            outcome("حمّلتم حزمًا من الحطب، فصارت ليالي البرد القادمة أهون والطبخ أوفر. أما {actor} فتنهّد على الطبخة التي لم تكن.",
                "You lashed bundles of wood onto the packs: the cold nights ahead will be kinder and the pot thriftier. {actor} sighed over the feast that never was.") { food(4); camelHealth(-2); actorMorale(-4) }
        }
    },

    event("des_fellow_trader", Trigger.TRAVEL) {
        title("مقايضة على الرمل", "Haggling on the Dunes")
        text("لحقت بكم قافلة صغيرة لتاجر بشوش يلفّ عمامته على عجل. «السلام عليكم! معي هيل وبن من الجنوب، وناقصني تمر وماء. وش رايكم نتبادل هنا ونوفّر على بعض مشوار السوق؟» يفرد بضاعته على بساط فوق الرمل كأنه في قلب السوق، ويقسم أن أسعاره «ما تنعاد». وعنده كذلك أخبار عن أسواق الطريق.",
            "A small caravan catches up with you, led by a cheerful trader still winding on his headcloth. “Peace be upon you! I've cardamom and coffee from the south, and I'm short of dates and water. What say we trade right here and spare each other the trip to market?” He spreads his wares on a rug over the sand as if in the heart of the souk, swearing his prices “will never come again”. He has news of the markets ahead, too.")
        cond(biome(Biome.SAND, Biome.GRAVEL))
        art = "market"
        choice("تمر مقابل هيل", "Dates for cardamom") {
            requires(hasGood("dates", 6))
            outcome("تمت الصفقة بمصافحة: ست وزنات تمر مقابل صرة هيل تفوح منها رائحة الجنوب.",
                "Done with a handshake: six measures of dates for a pouch of cardamom that smells of the south.") { good("dates", -6); good("cardamom", 3) }
        }
        choice("ماء مقابل بن، ونساوم بقوة", "Water for coffee — and haggle hard") {
            check(Skill.TRADE, 3)
            success("ساومته حتى ضحك ورفع يديه مستسلمًا: قربتان من الماء مقابل كيس بن كامل.",
                "You haggled until he laughed and threw up his hands: two skins of water for a full sack of coffee.") { water(-5); good("coffee", 3) }
            failure("كان أمهر منك. أخذ ماءك وأعطاك من البن ما يكفي لدلّة واحدة.",
                "He was the better haggler. He took your water and gave you just enough coffee for a single pot.") { water(-5); good("coffee", 1) }
        }
        choice("نشتري أخباره فقط", "Just buy his news") {
            requires(gold(15))
            outcome("دفعت له دراهم قليلة، فمال عليك وهمس بما سمعه في الأسواق.",
                "A few coins and he leaned in to whisper what he'd heard in the markets.") { gold(-15); rumor(GoodCategory.SPICE) }
        }
        choice("نعتذر بلطف", "Politely decline") {
            outcome("تمنى لكم السلامة وأسرع نحو الأفق يغني بصوت عالٍ ونشاز واضح.",
                "He wished you safe roads and hurried off toward the horizon, singing loudly and badly.") { morale(1) }
        }
    },

    event("des_dwindling_water", Trigger.TRAVEL) {
        title("القِرب تنكمش", "The Skins Run Thin")
        text("القِرب على ظهور الإبل صارت تتأرجح خفيفة، وكل واحدة تُفتح الآن بحساب. عُدّت القِرب مرتين، ثم ثالثة، كأن العدّ يزيدها. لم يزدها. الشفاه تشققت، والإبل تلتفت إلى كل غصن أخضر. الماء المتبقي لا يكفي إلى {dest} إن تأخرتم، وأقرب مورد معروف بعيد. لا بد من قرار الليلة، قبل أن يقرره العطش عنكم.",
            "The waterskins swing light on the camels' flanks now, and each one is opened only after some arithmetic. They were counted twice, then a third time, as if counting might help. It didn't. Lips are cracking and the camels crane toward every green twig. What's left won't reach {dest} if you're delayed, and the nearest known source is far. A decision is needed tonight, before thirst makes it for you.")
        cond(biome(Biome.SAND, Biome.GRAVEL), waterBelow(12))
        weight = 14.0
        art = "dunes"
        choice("تقنين صارم", "Strict rationing") {
            outcome("صار لكل واحد جرعة عند الفجر وأخرى عند المغيب، لا أكثر. صمد الماء، ولم تصمد الابتسامات.",
                "One mouthful at dawn and one at dusk, no more. The water stretched; the smiles didn't.") { water(4); morale(-6) }
        }
        choice("نحفر في منخفض رطب", "Dig in a damp hollow") {
            check(Skill.LORE, 3)
            success("دلّكم الأثل النابت حول المنخفض، وعلى عمق ذراعين رشح الماء عذبًا باردًا.",
                "Tamarisk around a dip gave it away; two arm-lengths down, sweet cold water seeped in.") { water(7); morale(3) }
            failure("حفرتم حتى غابت الشمس ولم تجدوا إلا رملًا مبلولًا بالعرق، عرقكم أنتم.",
                "You dug until sundown and found nothing but sand dampened with sweat — your own.") { health(-6); water(-1) }
        }
        choice("نقلل سقيا الإبل", "Cut the camels' share") {
            outcome("صبرت الإبل كما تصبر دائمًا، لكن خطاها ثقلت ورغاؤها صار شكوى.",
                "The camels endured, as camels do, but their steps grew heavy and their grumbling turned into complaints.") { water(5); camelHealth(-8) }
        }
    },

    event("des_bedouin_hosts", Trigger.TRAVEL) {
        title("بيت الشَّعر", "The Black Tent")
        text("لمحتم دخانًا يتصاعد من بيت شعر كبير، وقبل أن تقرروا شيئًا كان صاحبه يمشي نحوكم مادًّا يديه: «هلا والله! حيّاكم، ما تمرّون من عندنا بدون قهوة!» الدلال على النار، والعشاء يُجهَّز، والأطفال يتزاحمون حول الإبل. الكرم هنا لا يُرد، لكن القعود عند أهل البيت قد يطول، وللضيف أصول هو الآخر.",
            "Smoke rises from a large black goat-hair tent, and before you can decide anything its owner is striding over, arms wide: “Welcome, welcome! Nobody passes our tent without coffee!” The coffee pots are already on the fire, a feast is being prepared, and children swarm around your camels. Hospitality here is not refused — but a visit can stretch on, and a guest has customs to honour too.")
        cond(biome(Biome.SAND, Biome.GRAVEL))
        art = "camp"
        choice("نقبل الضيافة ليلة", "Accept and stay the night") {
            outcome("سهرتم على القهوة والقصيد حتى منتصف الليل، وملأ أهل البيت قِربكم عند الوداع ورفضوا أي مقابل.",
                "You sat up over coffee and poetry until midnight, and at parting your hosts filled your waterskins and refused any payment.") { days(1); morale(8); food(5); water(6); rep("sand_tribes", 3) }
        }
        choice("نردّ الكرم بقهوتنا", "Return the honour with our own coffee set") {
            requires(item("coffee_set"))
            outcome("أخرجتم عدّة القهوة وصببتم لمضيفكم بأنفسكم، فهزّ الفنجال إعجابًا وأعلن أن بيته بيتكم في كل حين.",
                "You brought out your own coffee set and poured for your host yourselves. He shook his cup in approval and declared his tent your home, any time.") { days(1); morale(8); water(6); rep("sand_tribes", 8) }
        }
        choice("نترك هدية من بضاعتنا ونكمل", "Leave a gift of spices and press on") {
            requires(hasCategory(GoodCategory.SPICE, 1))
            outcome("قبل المضيف الهدية بابتسامة، وأصرّ أن تأخذوا تمرًا وماءً للطريق.",
                "Your host accepted the gift with a smile and insisted you take dates and water for the road.") { goodCat(GoodCategory.SPICE, -1); food(3); water(4); rep("sand_tribes", 4) }
        }
        choice("نعتذر ونمضي", "Excuse ourselves and move on") {
            outcome("اعتذرتم بالعجلة، فعبس المضيف قليلًا: «الضيف المستعجل ما يُعرف قدره.» مضيتم وفي الحلق مرارة.",
                "You pleaded haste. Your host frowned a little: “A guest in a hurry never learns his worth.” You left with a bitter taste in your mouth.") { rep("sand_tribes", -3) }
        }
    },

    event("des_night_thieves", Trigger.TRAVEL) {
        title("لصوص الليل", "Thieves in the Night")
        text("في آخر الليل نبحت الكلاب البعيدة ثم سكتت فجأة. وفي عيني {actor} الساهرتين انعكست ظلال تزحف نحو الأحمال المربوطة: اثنان أو ثلاثة، خفاف كالثعالب. لم ينتبهوا بعد أن في القافلة من يسهر. لحظة واحدة تفصل بين صيحة تفزعهم ونوم يكلفكم حمولة. السلاح قريب، لكن الظلام يخفي أعدادهم الحقيقية.",
            "Near the end of the night, distant dogs barked, then fell suddenly silent. In the moonlight {actor} spots shadows creeping toward the tethered packs — two, maybe three, light-footed as foxes. They haven't realised anyone is awake. One breath separates a shout that sends them running from a nap that costs you a load. Weapons are close at hand, but the dark hides how many there really are.")
        cond(biome(Biome.SAND, Biome.GRAVEL))
        art = "night"
        choice("نصيح ونشعل النار", "Shout and stir up the fire") {
            check(Skill.COMBAT, 2)
            success("صحتم وأشعلتم الجمر، ففرّت الظلال في كل اتجاه وتركت خلفها حبلًا مقطوعًا ونعلًا واحدة.",
                "You yelled and stirred the embers to flame; the shadows scattered every which way, leaving behind a cut rope and a single sandal.") { morale(3) }
            failure("فرّوا عند أول صيحة، لكن ليس قبل أن يخطفوا ما وصلت إليه أيديهم.",
                "They fled at the first shout — but not before grabbing whatever their hands could reach.") { loseCargoPct(6) }
        }
        choice("نتركهم يقتربون ثم نباغتهم", "Lie still, then spring on them") {
            outcome("انتظرتم حتى صاروا بين الأحمال ثم هببتم عليهم. لكنهم لم يكونوا ثلاثة فقط...",
                "You waited until they were among the packs, then sprang. But there weren't just three of them…") { encounter("night_thieves") }
        }
        choice("نطلق السلوقي", "Loose the saluki") {
            requires(item("saluki"))
            outcome("انقضّ السلوقي نابحًا، فولّى اللصوص هاربين دون أن يلمسوا شيئًا. نال السلوقي عشاءً مضاعفًا.",
                "The saluki tore after them barking up a storm, and the thieves fled without touching a thing. The saluki got a double supper.") { morale(4) }
        }
    },

    // ===================================================================== GRAVEL — open plains

    event("des_mirage", Trigger.TRAVEL) {
        title("بحيرة لا وجود لها", "A Lake That Isn't There")
        text("في الظهيرة تلألأت أمامكم بحيرة زرقاء واسعة، تنعكس فيها صخور الأفق كأنها جزر. صاح أحد الشباب فرحًا وكاد يركض نحوها. إنه السراب: ضوء يتكسر فوق الحصى الساخن، لا أكثر. لكن الغريب أن الإبل نفسها رفعت أنوفها وصارت تشمّ الريح القادمة من الشرق، وتشدّ أرسانها في ذلك الاتجاه.",
            "At noon a wide blue lake shimmers ahead, the far rocks reflected in it like islands. One of the younger hands whoops and nearly sprints for it. It's a mirage — light bending over hot gravel, nothing more. Odd, though: the camels themselves have raised their noses to the wind blowing from the east, and they're tugging at their halters in that direction.")
        cond(biome(Biome.GRAVEL))
        art = "road"
        choice("نثق بأنوف الإبل", "Trust the camels' noses") {
            check(Skill.ANIMALS, 3)
            success("تبعتم الإبل شرقًا، وخلف تلّة صغيرة وجدتم غديرًا حقيقيًا من ماء المطر. البحيرة كذبت، والإبل صدقت.",
                "You followed the camels east, and behind a low rise lay a real rain pool. The lake lied; the camels didn't.") { water(8); camelHealth(4) }
            failure("كانت الإبل تشمّ مرعى يابسًا لا أكثر. عدتم إلى الدرب بعد ساعات من الحرّ.",
                "The camels had smelled nothing but dry scrub. You were back on the road after hours in the heat.") { water(-4); morale(-2) }
        }
        choice("نشرح للشباب ونكمل", "Explain the mirage and keep going") {
            outcome("ضحك الجميع من الشاب الذي كاد يسبح في الحصى، وصارت «بحيرته» نكتة الطريق.",
                "Everyone teased the lad who nearly went swimming in gravel; “his lake” became the joke of the road.") { morale(3) }
        }
        choice("نسأل الدليل", "Ask the guide") {
            requires(role(Role.GUIDE))
            outcome("ابتسم الدليل: «السراب يكذب، بس الإبل ما تكذب.» وأخذكم إلى غدير لا يعرفه إلا القليل.",
                "Your guide smiled: “Mirages lie. Camels don't.” And led you straight to a pool known to very few.") { water(7); reveal(1) }
        }
    },

    event("des_dust_devil", Trigger.TRAVEL) {
        title("زوبعة", "Dust Devil")
        text("ارتفع عمود من الغبار عن الحماد وأخذ يدور ويتمايل كراقص في عرس، ثم انعطف فجأة نحو القافلة. الصغار يسمونها «زوبعة»، والكبار يمسكون عمائمهم. الأحمال رُبطت على عجل منذ الصباح، وقِدر {actor} النحاسي معلق على جنب ناقة وغطاؤه غير محكم. والزوبعة تقترب بسرعة.",
            "A column of dust lifts off the plain and starts spinning and swaying like a dancer at a wedding — then veers straight for the caravan. Children call it a whirlwind; grown-ups grab their headcloths. The loads were tied in a hurry this morning, and {actor}'s copper pot dangles from a camel's flank with its lid only loosely on. The dust devil is coming fast.")
        cond(biome(Biome.GRAVEL))
        art = "storm"
        choice("نبرّك الإبل ونمسك الأحمال", "Couch the camels and hold the loads") {
            check(Skill.ANIMALS, 2)
            success("برّكت الإبل في لحظة والتصق الجميع بالأحمال. مرّت الزوبعة وخلّفت غبارًا في كل أذن، ولم يضع شيء.",
                "Down went the camels and everyone hugged the packs. The dust devil swept past, leaving sand in every ear and nothing missing.") { morale(3) }
            failure("جفلت ناقة وانحلّ حملها، فطارت أشياء خفيفة في كل اتجاه. جمعتم أكثرها.",
                "One camel shied, a load came loose and light things flew everywhere. You gathered up most of them.") { loseCargoPct(5) }
        }
        choice("نركض خلف كل ما يطير", "Chase down whatever flies") {
            outcome("تفرّق الجميع يطاردون العمائم والأكياس عبر الحماد، وآخرهم {actor} خلف غطاء القِدر. استعدتم كل شيء بعد ساعات وضحك كثير.",
                "Everyone scattered across the plain after headcloths and sacks — {actor} last of all, sprinting after the pot lid. You got everything back, hours and much laughter later.") { water(-3); morale(4) }
        }
        choice("نغيّر المسار ونبتعد عنها", "Veer out of its path") {
            outcome("انحرفتم عن طريقها في آخر لحظة، فمرّت بجانبكم تزمجر. الدرب الجديد أطول قليلًا.",
                "You swerved aside at the last moment and it roared harmlessly past. The detour is a little longer.") { water(-2) }
        }
    },

    event("des_crossroads_cairn", Trigger.TRAVEL) {
        title("رجم المفترق", "The Crossroads Cairn")
        text("عند ملتقى ثلاثة دروب يقوم رجم من الحجارة بطول رجلين، أضاف إليه كل عابر حجرًا منذ زمن لا يذكره أحد. على الصخور المسطحة حوله خربشات كثيرة: أسماء، وسهام، ورسوم إبل، وأرقام لا معنى لها إلا لمن كتبها. بعضها جديد. وفي عرف الطريق، من يقرأ يترك أثرًا هو الآخر.",
            "Where three roads meet stands a cairn as tall as two men, every passer-by adding a stone since before anyone can remember. The flat rocks around it are covered in scratchings: names, arrows, camel doodles, numbers that mean something only to whoever carved them. Some are fresh. By road custom, whoever reads leaves a mark of their own.")
        cond(biome(Biome.GRAVEL))
        art = "road"
        choice("نفكّ رموز الخربشات", "Decipher the scratchings") {
            check(Skill.LORE, 2)
            success("بين الرموز وجدتم رسالة تاجر لزميله: سعر بضاعة سيرتفع في سوق قريب، وسهم إلى بئر لا تعرفونها.",
                "Among the marks you found one trader's note to another — a price about to climb in a nearby market — and an arrow to a well you didn't know.") { rumor(); reveal(1) }
            failure("قضيتم ساعة أمام رسوم الإبل، وخرجتم بقناعة أن أحدهم كان يتعلم الرسم فقط.",
                "An hour squinting at camel doodles convinced you that someone was simply learning to draw.") { morale(-1) }
        }
        choice("نضيف حجرًا ونكتب تحذيرًا لمن بعدنا", "Add a stone and carve a warning for those behind") {
            outcome("حفرتم اسم القافلة وتحذيرًا من رمل رخو مررتم به. شعر الجميع أنهم صاروا جزءًا من الطريق.",
                "You carved the caravan's name and a warning about soft sand you'd crossed. Everyone felt they'd become part of the road.") { morale(4); rep("road_wardens", 3) }
        }
        choice("نتبع أحدث سهم", "Follow the freshest arrow") {
            outcome("قادكم السهم إلى طريق مختصر وعر عرفه غيركم قبلكم، ومنه رأيتم أماكن لم تكن على خريطتكم.",
                "The arrow led to a rough shortcut someone else had found first — with views of places missing from your map.") { reveal(2); water(-2) }
        }
    },

    event("des_fallen_camel", Trigger.TRAVEL) {
        title("سقطة الناقة", "A Camel Goes Down")
        text("انزلق خفّ ناقة محمّلة على حصى متدحرج فسقطت على جنبها والحمل يشدّها إلى الأرض. نهضت بصعوبة، لكنها ترفع رجلها الأمامية ولا تضعها. يدا {actor} تتحسسان الساق بخبرة، والوجه لا يبشّر: «مو مكسورة... بس تبي رفق.» القافلة واقفة، والحمل مبعثر على الحصى، والشمس تمشي.",
            "A loaded camel's foot skids on loose gravel and she crashes onto her side, the pack pinning her down. She struggles up, but holds one foreleg off the ground. {actor}'s hands move over the leg with practised care, and the verdict isn't cheerful: “Not broken… but she'll need gentle handling.” The caravan stands waiting, the load strewn over the stones, the sun moving on without you.")
        cond(biome(Biome.GRAVEL))
        actor = Role.CAMELEER
        art = "road"
        choice("نجبّر رجلها ونرتاح يومًا", "Splint the leg and rest a day") {
            outcome("جُبّرت الساق بعيدان وقماش نظيف، وظلّت عين {actor} عليها طوال الليل. في الصباح وضعت رجلها على الأرض.",
                "The leg was splinted with sticks and clean cloth, and {actor} kept watch over her all night. By morning she was putting weight on it.") { days(1); camelHealth(5); actorMorale(4) }
        }
        choice("نخفف حملها ونسير على مهل", "Lighten her load and walk on slowly") {
            check(Skill.ANIMALS, 3)
            success("وزّعتم حملها على البقية، فمشت تعرج قليلًا ثم استقامت خطاها.",
                "You spread her load among the others; she limped a while, then found her stride.") { camelHealth(-4) }
            failure("ساءت رجلها مع كل خطوة حتى لم تعد تقوى على المشي، فتركتموها عند أول راعٍ لقيتموه.",
                "The leg worsened with every step until she couldn't go on. You left her with the first herder you met.") { camels(-1); morale(-4) }
        }
        choice("نترك جزءًا من حملها هنا", "Leave part of her load behind") {
            outcome("تخففتم من بعض البضاعة على قارعة الطريق، فسارت الناقة خفيفة وسلمت.",
                "You abandoned some goods by the roadside; she walked light and came through fine.") { loseCargoPct(8) }
        }
    },

    event("des_falconer", Trigger.TRAVEL) {
        title("صقّار الحماد", "The Falconer of the Plains")
        text("صقر يحوم فوق الحماد، ثم ينقضّ كالحجر على حبارى خلف الأكمة. بعد قليل يظهر صاحبه: صقّار شاب على ناقة نحيلة، والصقر الآن على قفازه الجلدي يأكل صيده. يرى الشاب عيونكم المعلقة بالطير فيبتسم: «عندي فرخ ثاني دربته بيدي، لو فيكم من يقدّر الطير.» السعر ليس رخيصًا، لكن الصقر لا يُعرض كل يوم.",
            "A falcon circles over the plain, then drops like a stone onto a bustard behind a low rise. Soon its owner appears: a young falconer on a lean camel, the bird now perched on his leather glove, tucking into its catch. He notices you staring and grins: “I've a second one I trained myself, if any of you appreciate a good bird.” The price won't be cheap — but falcons aren't offered every day.")
        cond(biome(Biome.GRAVEL))
        art = "beast"
        choice("نشتري الصقر", "Buy the falcon") {
            requires(gold(120))
            outcome("سلّمك الشاب الطير ومعه درس سريع في التلويح والنداء. صار للقافلة عين في السماء.",
                "He handed over the bird with a crash course in calls and the lure. The caravan now has an eye in the sky.") { gold(-120); item("falcon") }
        }
        choice("نتبارى بصقرينا", "Fly our falcon against his") {
            requires(item("falcon"))
            outcome("انطلق الصقران معًا، وعاد صقركم بحبارى سمينة. ضحك الشاب وأهداكم نصف صيده احترامًا.",
                "Both birds flew together and yours came back with a plump bustard. The lad laughed and gave you half his bag out of respect.") { food(8); morale(5); rep("sand_tribes", 3) }
        }
        choice("نسأله عن الطريق ونشكره", "Ask him about the road and thank him") {
            outcome("الصقّار يعرف الحماد شبرًا شبرًا. رسم لكم بإصبعه على التراب دروبًا لا يعرفها إلا الصيادون.",
                "The falconer knows the plain inch by inch. With a finger in the dust he sketched trails only hunters use.") { reveal(2) }
        }
    },

    event("des_lost_caravan", Trigger.TRAVEL) {
        title("قافلة ضلّت طريقها", "A Caravan Gone Astray")
        text("على الأفق قافلة صغيرة متوقفة على غير هدى، إبلها باركة وأهلها متجمعون حول قربة واحدة. تقدمت نحوكم امرأة في منتصف العمر، عباءتها مغبرة ونظرتها ثابتة: «أنا بدرية، تاجرة تمر من الواحات. دليلنا مرض وضيّعنا الدرب من ثلاثة أيام، والماء خلص إلا قليل.» لا تطلب الكثير، لكن عيون من خلفها تقول كل شيء.",
            "A small caravan sits stalled on the horizon, its camels kneeling and its people clustered around a single waterskin. A middle-aged woman comes forward, her cloak dusty, her gaze steady. “I'm Badriya, a date merchant from the oases. Our guide fell sick and we lost the road three days ago. We're nearly out of water.” She doesn't ask for much. The faces behind her ask for everything.")
        cond(biome(Biome.GRAVEL, Biome.SAND))
        weight = 12.0
        art = "road"
        choice("نقاسمهم الماء ونرافقهم إلى الدرب", "Share our water and escort them to the road") {
            requires(waterAtLeast(10))
            outcome("سقيتم قافلتها ومشيتم معها حتى الدرب المطروق. شدّت بدرية على يدك: «هذا دين في رقبتي، وبدرية ما تنسى.»",
                "You watered her caravan and walked with them to the beaten track. Badriya gripped your hand: “This is a debt I carry. Badriya doesn't forget.”") {
                water(-8); days(1); morale(5); flag("des_badriya_saved"); chain("chain_des_badriya_thanks", 6)
            }
        }
        choice("نعطيهم قربة ونرسم لهم الطريق", "Give them a skin and draw them the way") {
            check(Skill.NAVIGATION, 3)
            success("رسمتم لهم الدرب بالحصى على الأرض وأعطيتموهم قربة. لوّحت بدرية مودعة وهي تحفظ الرسم حجرًا حجرًا.",
                "You laid out the route in pebbles and handed over a skin. Badriya waved goodbye, memorising every stone.") {
                water(-4); flag("des_badriya_saved"); chain("chain_des_badriya_thanks", 7)
            }
            failure("تلعثمتم في الوصف، وبدا الشك في عينيها. أخذت القربة وشكرتكم، لكنكم لستم واثقين أنها ستصل.",
                "Your directions came out muddled, and doubt crept into her eyes. She took the skin and thanked you — but you're not sure she'll make it.") { water(-4); morale(-3) }
        }
        choice("نعتذر، ماؤنا بالكاد يكفينا", "Apologise — we barely have enough ourselves") {
            outcome("أومأت بدرية بكرامة ولم تقل شيئًا. لكن الطريق بعدها صار ثقيلًا على القلوب.",
                "Badriya nodded with dignity and said nothing. The road felt heavier on everyone's heart afterward.") { morale(-5) }
        }
    },

    event("des_raider_dust", Trigger.TRAVEL) {
        title("غبار في الأفق", "Dust on the Horizon")
        text("من فوق أعلى ناقة جاءت الإشارة: غبار في الشمال يتحرك أسرع من أي قافلة. خيّالة، ربما عشرة، وربما أقل. لم يروكم بعد على الأرجح، فالشمس خلفكم والريح تهب نحوكم. على اليمين وادٍ ضحل يمكن الاختباء فيه، وعلى اليسار أرض مكشوفة حتى {dest}. وكل لحظة تردد تقرّبهم.",
            "A signal from the lookout on the tallest camel: dust to the north, moving faster than any caravan. Riders — ten, maybe fewer. They probably haven't seen you yet; the sun is at your back and the wind is blowing toward you. To the right lies a shallow wadi you could hide in; to the left, open ground all the way to {dest}. Every moment of hesitation brings them closer.")
        cond(biome(Biome.GRAVEL))
        art = "raiders"
        choice("نختبئ في الوادي", "Hide in the wadi") {
            check(Skill.NAVIGATION, 3)
            success("برّكتم الإبل في بطن الوادي وكتمتم الأنفاس. مرّ الغبار على بعد رمية سهم ثم ابتعد.",
                "You couched the camels in the wadi bed and held your breath. The dust passed a bowshot away and moved on.") { morale(4) }
            failure("رغت ناقة في اللحظة الخطأ تمامًا، فاستدار الغبار نحوكم.",
                "A camel bellowed at exactly the wrong moment, and the dust turned your way.") { encounter("raiders_small") }
        }
        choice("نسرع عبر الأرض المكشوفة", "Race across the open ground") {
            outcome("أجهدتم الإبل حتى زبدت أفواهها، ولم يلحق بكم أحد. لكنها ستحتاج وقتًا لتسامحكم.",
                "You drove the camels until they foamed at the mouth, and nobody caught you. They'll need a while to forgive you.") { camelHealth(-10); water(-3) }
        }
        choice("نرفع علامة الذئاب", "Raise the Wolves' sign") {
            requires(anyOf(rep("wolves", 10), flag("des_hazza_helped")))
            outcome("عرف الخيّالة العلامة، فلوّحوا من بعيد ومضوا في طريقهم. للصداقات الغريبة فوائد غريبة.",
                "The riders recognised the sign, waved from a distance and rode on. Strange friendships have strange benefits.") { rep("road_wardens", -2) }
        }
    },

    event("des_well_feud", Trigger.TRAVEL) {
        title("بئر بين عشيرتين", "A Well Between Two Clans")
        text("عند البئر الوحيدة في هذا الحماد وقفت عشيرتان وجهًا لوجه: آل غضا من جهة، وآل عرفج من الجهة الأخرى. كل منهما يقسم أن جده حفرها، والدلو معلق فوق الماء لا يجرؤ أحد على إنزاله. العصيّ مرفوعة والسيوف ما زالت في أغمادها. رآكم الطرفان في وقت واحد، وصاح كبير من كل جهة: «تعالوا احكموا بيننا!»",
            "At the only well on this plain, two clans stand face to face: the Ghada clan on one side, the Arfaj clan on the other. Each swears their grandfather dug it, and the bucket hangs over the water with nobody daring to lower it. Sticks are raised; swords stay sheathed — for now. Both sides spot you at the same moment, and an elder from each shouts: “You there! Come and judge between us!”")
        cond(biome(Biome.GRAVEL, Biome.SAND))
        weight = 12.0
        art = "well"
        choice("نجلس بينهم ونسمع", "Sit down between them and listen") {
            check(Skill.LORE, 3)
            success("سمعتم الطرفين حتى هدأت الأصوات، واتفق الجميع على مجلس للكبار بعد أيام وأنتم شهوده. وسُمح لكم بالسقيا أولًا.",
                "You heard both sides until voices dropped, and everyone agreed to an elders' council in a few days — with you as witnesses. You were allowed to water first.") {
                water(8); flag("des_feud_mediator"); chain("chain_des_feud_council", 3)
            }
            failure("ارتفعت الأصوات أكثر، واتهمكم كل طرف بالميل إلى الآخر. سقيتم على عجل ومضيتم والصراخ خلفكم.",
                "Voices only rose, and each side accused you of favouring the other. You watered in haste and left to a chorus of shouting.") { water(4); rep("sand_tribes", -3) }
        }
        choice("ننحاز لآل غضا", "Side with the Ghada clan") {
            outcome("رفع آل غضا رؤوسهم عاليًا وسقوكم قبل أنفسهم. أما آل عرفج فحدّقوا فيكم طويلًا، ثم انصرفوا صامتين.",
                "The Ghada clan stood tall and watered you before themselves. The Arfaj clan stared long and hard, then left in silence.") {
                water(8); flag("des_feud_sided"); chain("chain_des_feud_grudge", 4)
            }
        }
        choice("نهدي كل طرف ونسقي ونرحل", "Give each side a gift, water, and go") {
            requires(gold(40))
            outcome("هدايا متساوية من الدنانير اشترت سكوتًا يكفي لملء القِرب. لم تحلّوا شيئًا، لكنكم لم تفسدوا شيئًا.",
                "Equal gifts of coin bought a silence just long enough to fill your skins. You solved nothing — but you broke nothing either.") { gold(-40); water(8) }
        }
        choice("نبتعد عن المشكلة", "Stay well out of it") {
            outcome("تجاوزتم البئر والعطش يرافقكم. أحيانًا يكون الحياد غاليًا.",
                "You skirted the well, with thirst for company. Sometimes neutrality costs dearly.") { water(-3) }
        }
    },

    event("des_dry_well", Trigger.TRAVEL) {
        title("البئر الناشفة", "The Dry Well")
        text("البئر التي وعدتكم بها الخريطة موجودة فعلًا: حجارتها المرصوصة، وبكرتها الخشبية، وحوض السقيا المشقق. أرسلتم الدلو فعاد يحمل ترابًا. قاع البئر جاف منذ موسم أو أكثر. الإبل تحوم حول الحوض الفارغ وتنظر إليكم كأنكم المسؤولون عن الخيبة. وفي السماء، عند المغيب، أسراب قطا تطير كلها في اتجاه واحد.",
            "The well your map promised is real enough: neatly fitted stones, a wooden pulley, a cracked drinking trough. You let down the bucket. It came up full of dust. The well has been dry for a season or more. The camels circle the empty trough and look at you as though this were your fault. Overhead, at sunset, flocks of sandgrouse are all flying the same way.")
        cond(biome(Biome.GRAVEL))
        art = "well"
        choice("نتبع القطا", "Follow the sandgrouse") {
            check(Skill.ANIMALS, 3)
            success("القطا لا يكذب: عند الغروب يرد الماء. تبعتموه حتى غدير بين الصخور، فشربت القافلة حتى ارتوت.",
                "Sandgrouse never lie — at dusk they go to water. You followed them to a rock pool, and the whole caravan drank deep.") { water(10); days(1) }
            failure("طار القطا أسرع وأبعد مما ظننتم، وأضعتموه مع آخر الضوء.",
                "The birds flew faster and farther than you'd guessed, and you lost them with the last of the light.") { water(-4); days(1) }
        }
        choice("نحفر قاع البئر أعمق", "Dig the well bed deeper") {
            check(Skill.PROVISION, 3)
            success("نزل اثنان بالحبال وحفرا حتى رشح الماء. بطيء، لكنه ماء.",
                "Two of you went down on ropes and dug until water seeped through. Slow, but water.") { water(7); health(-3) }
            failure("حفرتم في الصخر حتى تقرحت الأيدي، ولم يأتِ إلا الغبار.",
                "You dug into rock until your hands blistered, and got nothing but dust.") { health(-6) }
        }
        choice("نكمل إلى المورد التالي", "Press on to the next source") {
            outcome("شددتم الرحال دون توقف. الطريق طويل، والصمت أطول.",
                "You moved on without stopping. The road was long; the silence longer.") { water(-3); morale(-4) }
        }
    },

    event("des_wardens_patrol", Trigger.TRAVEL) {
        title("دورية حرّاس الدروب", "A Road Wardens' Patrol")
        text("خمسة فرسان بعمائم زرقاء وشارات نحاسية على صدورهم اعترضوا الطريق بأدب حازم. «حرّاس الدروب. الطريق إلى {dest} ما هو آمن هالأيام، فيه غزو يتربص بالقوافل. نرافقكم بأجر معلوم، وإلا فاعرفوا وش قدامكم.» قائدهم يتفحص أحمالكم بعين خبيرة، ويبقي العين الأخرى على وجوهكم.",
            "Five riders in blue headcloths, copper badges on their chests, block the road with firm courtesy. “Road Wardens. The way to {dest} isn't safe these days — raiders are stalking the caravans. We'll escort you for the usual fee. Otherwise, know what you're walking into.” Their captain studies your loads with an expert eye, and keeps the other eye on your faces.")
        cond(biome(Biome.GRAVEL))
        art = "road"
        choice("ندفع الأجر ونسير معهم", "Pay the fee and ride with them") {
            requires(gold(40))
            outcome("سرتم في حماهم حتى منتصف الطريق، وتعلمتم منهم أسماء الآبار وأخبار السوق.",
                "You travelled under their protection halfway, picking up the names of wells and some market gossip along the way.") { gold(-40); rep("road_wardens", 5); reveal(1); morale(3) }
        }
        choice("نريهم شارة الحراس", "Show them the Wardens' token") {
            requires(item("wardens_token"))
            outcome("انحنى القائد احترامًا: «أهل الشارة ما يدفعون.» ورافقوكم مسافة دون مقابل.",
                "The captain bowed his head: “Token-bearers don't pay.” They rode with you a stretch, free of charge.") { rep("road_wardens", 3); morale(3) }
        }
        choice("نشكرهم ونكمل وحدنا", "Thank them and go alone") {
            outcome("هزّ القائد كتفيه: «على راحتكم.» ثم كتب اسم قافلتكم في دفتره لسبب لم يذكره.",
                "The captain shrugged — “As you like” — and wrote your caravan's name in his ledger, for reasons he didn't share.") { rep("road_wardens", -2) }
        }
    },

    // ===================================================================== HARRAH — black lava fields

    event("des_sharp_rocks", Trigger.TRAVEL) {
        title("أنياب الحرّة", "Teeth of the Harrah")
        text("دخلت القافلة الحرّة السوداء، حيث الصخر البركاني مسنون كحدّ السكين ومتناثر كأن السماء أمطرته. بعد ساعة واحدة صارت الإبل تعرج، وخيط رفيع أحمر على خفّ إحداها. كل خطوة هنا حساب، والنهار في الحرة يمشي ببطء شديد. الطريق إلى {dest} يقطع هذه الأرض، ولا بديل غيره إلا التفاف طويل على حافتها.",
            "The caravan enters the black harrah, where volcanic rock lies sharp as knife edges, strewn about as if it had rained from the sky. Within an hour the camels are limping, and a thin red line marks one of their pads. Every step here is a calculation, and daylight crawls. The road to {dest} cuts straight across — the only alternative is a long loop around the edge.")
        cond(biome(Biome.HARRAH))
        art = "road"
        choice("نصنع للإبل أخفافًا من الجلد", "Make leather boots for the camels") {
            requires(hasGood("leather", 2))
            outcome("قصصتم الجلد ولففتم به أخفاف الإبل، فعبرت الحرة كأنها تمشي على بساط.",
                "You cut the leather and bound the camels' pads; they crossed the lava as if walking on a carpet.") { good("leather", -2); camelHealth(2) }
        }
        choice("نتقدم خطوة خطوة", "Pick our way through, step by step") {
            check(Skill.ANIMALS, 3)
            success("اخترتم مواطئ الأخفاف حجرًا حجرًا، فعبرتم بخدوش خفيفة.",
                "Stone by stone you chose every footing and crossed with only scratches.") { camelHealth(-3) }
            failure("تشققت الأخفاف وتعبت الإبل، ولن تنسى هذه الحرة قريبًا.",
                "Pads split and the camels wore out; they won't forget this harrah soon.") { camelHealth(-12) }
        }
        choice("نلتف حول الحرة", "Go around the edge") {
            outcome("التففتم يومًا كاملًا على حافة الحرة. سلمت الأخفاف، وتعبت القِرب.",
                "A full day skirting the lava. The pads were spared; the waterskins weren't.") { days(1); water(-3) }
        }
        choice("نترك الجمّال يمهّد الطريق", "Let the cameleer clear the way") {
            requires(role(Role.CAMELEER))
            outcome("مشى الجمّال أمام الإبل يزيح الحجارة الحادة بعصاه، فعبرتم بأقل الخسائر.",
                "Your cameleer walked ahead, sweeping the sharpest stones aside with a stick. You crossed with barely a scratch.") { camelHealth(-1) }
        }
    },

    event("des_hidden_cistern", Trigger.TRAVEL) {
        title("الصهريج المخبوء", "The Hidden Cistern")
        text("تحت بلاطة بازلت كبيرة، دلّ عليها عشب أخضر نابت في شقوقها، وجدتم صهريجًا قديمًا محفورًا في الصخر، ممتلئًا بماء المطر. الماء ساكن عليه طبقة رقيقة من الغبار، ودرجات منحوتة تنزل إليه. من حفره كان يعرف ما يفعل، ومن ملأه آخر مرة كان المطر. لكن الماء الراكد لا يُؤمَن دائمًا.",
            "Under a big basalt slab — betrayed by green shoots poking from its cracks — you find an ancient cistern carved into the rock, brimming with rainwater. The surface is still and lightly dusted, with steps cut down to it. Whoever dug this knew their business; whoever filled it last was the rain. Still, standing water isn't always to be trusted.")
        cond(biome(Biome.HARRAH))
        art = "well"
        choice("نملأ القِرب كلها", "Fill every skin") {
            check(Skill.MEDICINE, 2)
            success("الماء بارد وعذب رغم كل شيء. امتلأت القِرب وشربت الإبل حتى رفعت رؤوسها.",
                "Cold and sweet, despite everything. Every skin was filled and the camels drank until they lifted their heads.") { water(12); camelHealth(5) }
            failure("امتلأت القِرب، لكن البطون لم تحتمل الماء الراكد يومين كاملين.",
                "The skins were full, but bellies rebelled against the stale water for two whole days.") { water(12); health(-8) }
        }
        choice("نغلي الماء قبل حمله", "Boil it before we carry it") {
            requires(anyOf(role(Role.COOK), role(Role.HEALER)))
            outcome("أشعلتم نارًا وغليتم الماء على دفعات. تأخرتم قليلًا، وسلمت البطون.",
                "You lit a fire and boiled it in batches. A little slower — and no upset stomachs.") { water(10); food(-2) }
        }
        choice("نأخذ قليلًا ونترك علامة لمن بعدنا", "Take a little and mark it for those who follow") {
            outcome("أخذتم حاجتكم ونقشتم علامة أهل البادية على البلاطة. سيعرف أهل الرمل من كان كريمًا مع مائهم.",
                "You took what you needed and scratched the desert folk's sign onto the slab. The sand tribes will know who was generous with their water.") { water(6); rep("sand_tribes", 4) }
        }
    },

    event("des_petroglyphs", Trigger.TRAVEL) {
        title("نقوش على الحجر الأسود", "Carvings on the Black Stone")
        text("على وجه صخرة بازلتية ضخمة نقوش قديمة باهتة: إبل بأسنمة عالية، ونعام، وصيادون بأقواس، وكتابة بحروف لا يقرؤها أحد اليوم. وفي أسفلها رمز غريب: دائرة تخرج منها خطوط متموجة. وبين شقوق الصخرة، محشورة بعناية، قطعة جلد مطوية عليها نصف خريطة مرسومة بالفحم. النصف الآخر مقطوع بسكين.",
            "On the face of a huge basalt boulder are old, faded carvings: high-humped camels, ostriches, hunters with bows, and lettering nobody can read today. At the bottom, an odd symbol: a circle with wavy lines flowing out of it. Wedged carefully into a crack in the rock is a folded scrap of leather bearing half a map drawn in charcoal. The other half has been cut away with a knife.")
        cond(biome(Biome.HARRAH))
        weight = 12.0
        art = "ruins"
        choice("نأخذ الخريطة ونبحث عن نصفها", "Take the map and seek its other half") {
            outcome("طويتم الجلد بعناية. الدائرة ذات الخطوط علامة الماء عند القدماء، والخريطة تشير إلى مكان ما في الشرق.",
                "You folded the leather carefully. That circle with wavy lines was the ancients' sign for water, and the map points somewhere to the east.") {
                flag("des_map_half"); chain("chain_des_map_riddle", 3)
            }
        }
        choice("نترك الراوية يدرس النقوش", "Let our scholar study the carvings") {
            requires(role(Role.SCHOLAR))
            outcome("بعد ساعة أمام الصخرة جاء حكم الراوية: الدائرة بئر، والخريطة تكمّل النقش، وعلى الصخرة أيضًا رسم لدرب قديم.",
                "After an hour at the rock, your scholar's verdict: the circle is a well, the map completes the carving, and the stone also shows an old road.") {
                flag("des_map_half"); chain("chain_des_map_riddle", 3); reveal(1); morale(3)
            }
        }
        choice("نترك كل شيء مكانه", "Leave it all as we found it") {
            outcome("أعدتم الجلد إلى شقّه. لعل صاحبه يعود يومًا، أو لعل الحجر يحفظ سرّه زمنًا آخر.",
                "You tucked the leather back into its crack. Perhaps its owner will return — or the stone will keep its secret a while longer.") { morale(1) }
        }
    },

    event("des_harrah_ambush", Trigger.TRAVEL) {
        title("مكمن بين الصخور", "A Perfect Spot for an Ambush")
        text("الدرب يضيق بين جدارين من الصخر الأسود، ممر لا يتسع إلا لناقتين. عند مدخله رماد نار حديثة وآثار خيل، ونوى تمر ما زال رطبًا تحت الشمس. من ينتظر هنا لا ينتظر ليتنزه. الالتفاف حول التلال الصخرية يأخذ يومًا، والدخول يأخذ دقائق، إن لم يكن في الداخل أحد.",
            "The track narrows between two walls of black rock — a pass barely two camels wide. At its mouth: the ashes of a recent fire, hoofprints, and date stones still sticky in the sun. Whoever waits here isn't waiting for the view. Going around the rocky hills takes a day. Going through takes minutes — if nobody's home.")
        cond(biome(Biome.HARRAH))
        art = "raiders"
        choice("نلتف حول التلال", "Go around the hills") {
            outcome("سلكتم الطريق الطويل بين الحجارة. يوم ضائع، ورؤوس سليمة.",
                "You took the long way through the boulders. A day lost; heads intact.") { days(1); water(-3) }
        }
        choice("نرسل من يستطلع أولًا", "Send a scout ahead first") {
            check(Skill.COMBAT, 3)
            success("عاد المستطلع بخبر: ثلاثة ينامون في الظل وخيولهم بعيدة. مررتم على أطراف الأصابع ولم يستيقظ أحد.",
                "The scout came back with news: three of them dozing in the shade, horses tethered far off. You tiptoed past and nobody stirred.") { morale(4) }
            failure("لمحه أحدهم وصاح، فانطلق الكمين قبل أوانه.",
                "One of them spotted the scout and yelled — the ambush sprang early.") { encounter("harrah_ambushers") }
        }
        choice("نعبر بسرعة ونأمل", "Rush through and hope") {
            check(Skill.ANIMALS, 4)
            success("اندفعت القافلة في الممر كالسيل، وحين انتبه المتربصون كنتم قد خرجتم من الجهة الأخرى.",
                "The caravan poured through like a flash flood; by the time the lurkers noticed, you were out the far side.") { camelHealth(-3) }
            failure("في منتصف الممر تدحرجت حجارة أمامكم، وخرج رجال من خلف الصخور.",
                "Halfway through, stones tumbled down in front of you and men stepped out from behind the rocks.") { encounter("harrah_ambushers") }
        }
    },

    event("des_lava_tube", Trigger.TRAVEL) {
        title("كهف في الحرّة", "A Cave in the Lava")
        text("انفتح في الأرض السوداء فم كهف واسع، نفق تركته الحمم قبل دهور. من داخله يهب نسيم بارد كأنه من عالم آخر، ويُسمع فيه رفيف أجنحة الخفافيش. الشمس فوقكم لا ترحم، والظل هنا مغرٍ جدًا. ورمح {actor} مشهور نحو العتمة: «أنا أدخل أول، وانتظروا صوتي.»",
            "The black ground opens into the mouth of a wide cave — a tunnel left by molten rock ages ago. A cool breeze flows out of it as if from another world, carrying the flutter of bat wings. Above, the sun is merciless, and the shade is very tempting. {actor}'s spear is already levelled at the dark: “I'll go in first. Wait for my call.”")
        cond(biome(Biome.HARRAH))
        actor = Role.GUARD
        art = "ruins"
        choice("نستريح في ظل المدخل حتى العصر", "Rest in the cave mouth until afternoon") {
            outcome("نام الجميع في البرودة حتى انكسر الحر. خسرتم نصف نهار، ووفّرتم ماء يوم.",
                "Everyone dozed in the cool until the heat broke. Half a day lost; a day's water saved.") { water(4); morale(4) }
        }
        choice("نستكشف عمق الكهف", "Explore deeper") {
            check(Skill.LORE, 3)
            success("في آخر النفق، على ضوء مشعل {actor}، ظهرت جرار قديمة مختومة فيها سبائك نحاس. أحدهم خبّأها هنا ولم يعد.",
                "At the tunnel's end, by the light of {actor}'s torch, sealed old jars came into view — full of copper ingots. Someone hid them here and never came back.") { good("copper", 5); actorMorale(5) }
            failure("في العتمة انزلق حجر تحت قدم {actor}. لا كسر، لكن الكدمة مؤلمة والكبرياء أكثر.",
                "In the dark a stone rolled under {actor}'s foot. Nothing broken — but the bruise smarts, and the pride smarts more.") { actorHealth(-12) }
        }
        choice("لا وقت للكهوف", "No time for caves") {
            outcome("عبرتم بجانب الكهف دون توقف، والنسيم البارد يودعكم بحسرة.",
                "You walked past without stopping, the cool breeze sighing after you.") { water(-2) }
        }
    },

    event("des_branded_stray", Trigger.TRAVEL) {
        title("بعير موسوم", "A Branded Stray")
        text("بين صخور الحرة بعير شاب علق رسنه في شق صخري، يرغو بصوت مبحوح منذ ساعات على ما يبدو. على فخذه وسم واضح لأهل الواحات. قوي البنية، صحيح الأسنان، ويساوي ثمنًا طيبًا في أي سوق. لا أحد في الأفق. الإبل في قافلتكم تنظر إليه بفضول، وبعض الرفاق ينظرون إليه بحساب.",
            "Among the lava boulders a young camel has its halter snagged in a crack, bellowing hoarsely — for hours, by the sound of it. On its flank: the clear brand of the Oasis League. Strong build, good teeth, worth a tidy sum in any market. Nobody in sight. Your camels eye it with curiosity; some of your crew eye it with arithmetic.")
        cond(biome(Biome.HARRAH))
        art = "beast"
        choice("نحرره ونعيده لأهل الواحات", "Free it and return it to the oasis folk") {
            check(Skill.ANIMALS, 2)
            success("فككتم الرسن بهدوء وسقيتموه، وسلمتموه في أول واحة. أهله لن ينسوا من ردّ عليهم مالهم.",
                "You eased the halter loose, watered it and handed it over at the next oasis. Its owners won't forget who brought back their property.") { rep("oasis_league", 7); morale(2) }
            failure("جفل البعير ورفس قبل أن يهدأ. أعدتموه في النهاية، ومعكم بعض الكدمات تذكارًا.",
                "It panicked and kicked before calming down. You returned it in the end, with a few bruises as souvenirs.") { rep("oasis_league", 5); health(-4) }
        }
        choice("نضمّه إلى القافلة", "Add it to the caravan") {
            outcome("صار للقافلة بعير جديد. لكن الوسم واضح، والواحات صغيرة، والأخبار فيها تمشي أسرع من الإبل.",
                "The caravan has a new camel. But the brand is plain, the oases are small, and news there travels faster than camels.") { camels(1); rep("oasis_league", -6) }
        }
        choice("نحرره ونتركه", "Free it and leave it be") {
            outcome("قطعتم الرسن وتركتموه. سيجد طريقه إلى الماء، أو يجده أهله.",
                "You cut the halter and let it go. It'll find water, or its owners will find it.") { morale(1) }
        }
    },

    event("des_black_rock_heat", Trigger.TRAVEL) {
        title("جمر الحجر الأسود", "Black Rock, Burning")
        text("الصخر الأسود يشرب الشمس منذ الفجر ثم يردّها نارًا من تحت الأقدام. الهواء فوق الحرة يرتجف، والقِرب تسخن حتى يصير الماء فيها كالشاي. الإبل تلهث بأفواه مفتوحة، والرفاق لفّوا وجوههم حتى العيون. السير في هذا الحر ثمنه ماء وعافية، والتوقف ثمنه وقت.",
            "The black rock has been drinking sunlight since dawn and now breathes it back up through your soles. The air above the lava shivers; the water in the skins grows as warm as tea. The camels pant open-mouthed, and the crew have wrapped their faces up to the eyes. Marching in this heat costs water and strength. Stopping costs time.")
        cond(biome(Biome.HARRAH), season(SeasonPhase.SPRING, SeasonPhase.QAYZ))
        art = "road"
        choice("نسير فجرًا وعصرًا فقط", "Travel only at dawn and dusk") {
            outcome("قسمتم المسير على طرفي النهار ونمتم تحت الأقمشة في الظهيرة. يوم زائد، وأجساد سالمة.",
                "You split the march between the day's two ends and slept under awnings at noon. An extra day; bodies intact.") { days(1); water(-2) }
        }
        choice("نشدّ الهمة ونمضي", "Grit our teeth and push on") {
            outcome("مشيتم في قلب الجمر حتى خرجتم منه، والقِرب أخف والرؤوس أثقل.",
                "You marched straight through the furnace and out the other side, waterskins lighter and heads heavier.") { water(-6); health(-5) }
        }
        choice("نتلثّم بأقمشة الشمس", "Wrap up in the sun veils") {
            requires(item("sun_veils"))
            outcome("حجبت الأقمشة وهج الحجر وحرّ الشمس، فمضيتم كأن الحرة أرحم مما تبدو.",
                "The veils shut out the glare and the worst of the heat; the harrah seemed kinder than it looked.") { water(-2) }
        }
        choice("نشرب من الجرار الفخارية", "Drink from the clay jars") {
            requires(item("clay_water_jars"))
            outcome("الفخار يرشح فيبرّد ما بداخله، فشرب الجميع قليلًا وارتووا كثيرًا.",
                "Clay sweats and cools what's inside; everyone drank a little and felt it a lot.") { water(-3); morale(2) }
        }
    },

    event("des_harrah_shepherdess", Trigger.TRAVEL) {
        title("راعية الحرّة", "The Shepherdess of the Harrah")
        text("بين الصخور السوداء قطيع ماعز يتسلق كأن الحجارة درج، وخلفه راعية شابة تحمل عصا ومقلاعًا. اسمها نوف، وتعرف الحرة كما تعرف كفّها: أين الحجارة الرخوة، وأين الماء المحبوس، وأين ينام الثعلب. نظرت إلى أخفاف إبلكم المجروحة وهزّت رأسها: «دربكم غلط. تبون أدلّكم؟ بس ما هو ببلاش.»",
            "Among the black rocks a herd of goats climbs as if the boulders were stairs, followed by a young shepherdess with a staff and a sling. Her name is Nouf, and she knows the harrah like the back of her hand: where the loose stones lie, where water is trapped, where the fox sleeps. She glances at your camels' battered pads and shakes her head. “You're on the wrong track. Want me to show you? Not for free, mind.”")
        cond(biome(Biome.HARRAH))
        art = "camp"
        choice("ندفع لها لتدلّنا", "Pay her to guide us") {
            requires(gold(25))
            outcome("قادتكم نوف في مسالك الماعز حتى طرف الحرة، وأشارت إلى دروب لا يعرفها الغرباء.",
                "Nouf led you along goat paths to the harrah's edge, pointing out tracks no stranger knows.") { gold(-25); reveal(3); camelHealth(3) }
        }
        choice("نقايضها بالمؤن", "Pay her in provisions") {
            requires(hasCategory(GoodCategory.STAPLE, 4))
            outcome("قبلت نوف المؤن بعين خبيرة تزن كل كيس، ثم مشت أمامكم حتى خرجتم من الحجارة.",
                "Nouf weighed every sack with an expert eye, accepted, and walked ahead of you until you were clear of the rocks.") { goodCat(GoodCategory.STAPLE, -4); reveal(2); camelHealth(3) }
        }
        choice("نسألها عن الماء فقط", "Just ask her where the water is") {
            check(Skill.TRADE, 2)
            success("ضحكت نوف من مساومتكم، ثم دلّتكم على حوض صخري بين حجرين. «هذي هدية، والمرة الجاية ادفعوا.»",
                "Nouf laughed at your haggling, then pointed out a rock basin between two boulders. “That one's a gift. Next time, you pay.”") { water(6) }
            failure("رفعت نوف حاجبها ومضت بماعزها. المساومة مع أهل الحرة فنّ لا تتقنونه بعد.",
                "Nouf raised an eyebrow and walked off with her goats. Haggling with harrah folk is an art you haven't mastered.") { morale(-1) }
        }
    },

    event("des_wounded_wolf", Trigger.TRAVEL) {
        title("فارس جريح", "A Wounded Rider")
        text("خلف صخرة جلس شاب بجانب حصان مربوط، كاحله منتفخ وقربته فارغة. على كتفه شارة «الذئاب»: العصابة التي يخافها التجار ويطاردها حرّاس الدروب. رفع يديه حين رآكم: «ما أبي مشاكل... الحصان رماني، وأصحابي سبقوني.» عيناه تقولان إنه أصغر من أن يكون شريرًا، وأكبر من أن يكون بريئًا تمامًا.",
            "Behind a boulder sits a young man beside a tethered horse, his ankle swollen and his waterskin empty. On his shoulder: the badge of the Wolves — the band merchants fear and Road Wardens hunt. He raises his hands when he sees you. “I don't want trouble… the horse threw me, and my friends rode on ahead.” His eyes suggest he's too young to be truly wicked, and too old to be entirely innocent.")
        cond(biome(Biome.HARRAH, Biome.GRAVEL))
        weight = 12.0
        art = "road"
        choice("نسقيه ونجبّر كاحله", "Give him water and bind his ankle") {
            outcome("سقيتموه وربطتم كاحله وأعنتموه على ركوب حصانه. نادى وهو يبتعد: «اسمي هزّاع. الذئاب ما تنسى، لا الخير ولا الشر.»",
                "You watered him, strapped the ankle and helped him into the saddle. As he rode off he called back: “The name's Hazza. Wolves never forget — good or bad.”") {
                water(-3); food(-2); rep("wolves", 4); flag("des_hazza_helped"); chain("chain_des_wolf_debt", 5)
            }
        }
        choice("نسلّمه لحرّاس الدروب", "Hand him over to the Road Wardens") {
            outcome("حملتموه معكم وسلّمتموه لأول دورية. شكركم الحراس، وفي مكان ما سيُذكر اسم قافلتكم بسوء.",
                "You took him along and turned him over to the first patrol. The Wardens thanked you; somewhere else, your caravan's name will be spoken darkly.") { rep("road_wardens", 7); rep("wolves", -8) }
        }
        choice("نترك له قربة ونمضي", "Leave him a waterskin and move on") {
            outcome("تركتم له قربة ولم تسألوا. أومأ لكم شاكرًا، ولم يعرف أحد اسم أحد.",
                "You left a skin and asked no questions. He nodded his thanks; nobody learned anybody's name.") { water(-2); rep("wolves", 2) }
        }
    },

    // ===================================================================== SABKHA — salt flats

    event("des_crust_breaks", Trigger.TRAVEL) {
        title("حين تنكسر القشرة", "When the Crust Gives Way")
        text("السبخة تبدو صلبة كالحجر، بيضاء لامعة حتى الأفق. ثم سمعتم صوت تكسّر، وغاصت ناقة حتى بطنها في وحل رمادي لزج تحت القشرة المالحة. كلما تحركت غاصت أكثر، وصوتها يملأ السبخة. الرفاق يتراكضون بالحبال، والأرض حولها قد تنكسر تحت أقدامهم هم أيضًا.",
            "The salt flat looks solid as stone, gleaming white to the horizon. Then comes a crack, and a camel sinks to her belly in grey, sticky mud beneath the salt crust. Every struggle drags her deeper, and her cries fill the flat. The crew run up with ropes — but the ground around her may give way beneath them too.")
        cond(biome(Biome.SABKHA))
        once = false
        art = "road"
        choice("نسحبها بالحبال", "Haul her out with ropes") {
            check(Skill.ANIMALS, 3)
            success("شددتم معًا على إيقاع واحد حتى خرجت الناقة بصوت مضحك كقدم تُنتزع من طين.",
                "You heaved together on one rhythm until she came free with a tremendous, undignified squelch.") { camelHealth(-3); morale(2) }
            failure("خرجت في النهاية، لكن بعد أن انقطع حملها وغاص نصفه في الوحل.",
                "She came out eventually — but only after her load snapped loose and half of it vanished into the muck.") { camelHealth(-8); loseCargoPct(6) }
        }
        choice("نفرّغ حملها أولًا ثم نسحبها", "Unload her first, then pull") {
            outcome("فككتم الحمل قطعة قطعة وأنتم تنزلقون في الوحل، ثم خرجت الناقة خفيفة. ضاع يوم وسلم كل شيء.",
                "You unpacked her piece by piece, slithering in the mud, then she came out light. A day gone; everything saved.") { days(1); morale(-2) }
        }
        choice("نترك الدليل يختبر الأرض", "Let the guide test the ground") {
            requires(role(Role.GUIDE))
            outcome("طرق الدليل القشرة بعصاه حتى وجد مسلكًا صلبًا، فسُحبت الناقة عليه دون أن يغوص أحد غيرها.",
                "Your guide tapped the crust with a staff until finding a firm line, and the camel was hauled out along it without anyone else sinking.") { camelHealth(-2) }
        }
    },

    event("des_salt_cutters", Trigger.TRAVEL) {
        title("قاطعو الملح", "The Salt Cutters")
        text("في قلب السبخة أسرة تقطع الملح ألواحًا بيضاء بفؤوس قصيرة، وتصفّها على ظهور حميرها. ترأسهم امرأة صلبة اسمها موزة، يداها متشققتان من الملح ولسانها حادّ كالفأس: «ملحنا أنقى ملح من هنا لآخر الدنيا! تبون؟ ولا جايين تتفرجون؟» الملح رخيص هنا، غالٍ في الأسواق البعيدة. أما الماء فشحيح عندهم.",
            "In the heart of the salt flat a family cuts salt into white slabs with short axes and stacks them on their donkeys. They're led by a tough woman named Moza, hands cracked by salt and tongue as sharp as her axe. “Purest salt from here to the end of the world! Buying? Or just here to gawk?” Salt is cheap out here and dear in distant markets. Water, on the other hand, is scarce for them.")
        cond(biome(Biome.SABKHA))
        art = "market"
        choice("نشتري ملحًا", "Buy salt") {
            requires(gold(30))
            outcome("حمّلتم ألواح الملح على الإبل، ووعدتكم موزة أنكم ستشكرونها في أول سوق.",
                "You loaded slabs of salt onto the camels, and Moza promised you'd thank her at the first market.") { gold(-30); good("salt", 12) }
        }
        choice("نساوم على حمولة كاملة", "Haggle for a full load") {
            requires(gold(35))
            check(Skill.TRADE, 3)
            success("ساومتم موزة حتى ضحكت رغمًا عنها: «أول مرة أحد يغلبني!» حمولة كاملة بسعر زهيد.",
                "You haggled until Moza laughed in spite of herself: “First time anyone's beaten me!” A full load for a pittance.") { gold(-20); good("salt", 15) }
            failure("موزة لا تُغلب. دفعتم أكثر مما أردتم وحملتم أقل مما تمنيتم.",
                "Moza does not lose. You paid more than you meant to and carried less than you'd hoped.") { gold(-35); good("salt", 10) }
        }
        choice("نعطيهم ماءً مقابل أخبارهم", "Trade water for their news") {
            outcome("شربت الأسرة، وابتسمت موزة لأول مرة: «الملح يروح لكل سوق، وأخبار الأسواق ترجع معه.» وأخبرتكم بما سمعت.",
                "The family drank, and Moza smiled for the first time. “Salt goes to every market, and market gossip rides back with it.” She told you what she'd heard.") { water(-4); rep("sand_tribes", 3); rumor(GoodCategory.STAPLE) }
        }
    },

    event("des_flamingos", Trigger.TRAVEL) {
        title("وردٌ على البحيرة", "Pink on the Lagoon")
        text("عند طرف السبخة بحيرة ضحلة مالحة، تقف عليها مئات من طيور الفلامنغو الوردية على ساق واحدة كأنها تنتظر شيئًا. حين اقتربتم ارتفعت معًا في غيمة وردية ثم هبطت من جديد. الرفاق يتأملون مذهولين، وصوت {actor} يعدّ الطيور ثم يضيع في العدّ. الماء مالح لا يُشرب، لكن الطيور لا تقف إلا حيث تجد ما تأكله، وربما ما تشربه.",
            "At the flat's edge lies a shallow, briny lagoon dotted with hundreds of pink flamingos, each balanced on one leg as if waiting for something. As you approach they rise together in a pink cloud, then settle again. The crew stare, spellbound, while {actor} tries counting them aloud and loses track somewhere past eighty. The water is too salty to drink — but birds only gather where there's something to eat, and maybe something to drink.")
        cond(biome(Biome.SABKHA))
        actor = Role.SCHOLAR
        art = "oasis"
        choice("نبحث عن عين عذبة", "Look for a freshwater seep") {
            check(Skill.LORE, 3)
            success("عند الطرف الشمالي، حيث تتجمع الطيور الصغيرة، نبع عذب يتسرب إلى البحيرة. أصاب ظنّ {actor}.",
                "At the north end, where the young birds crowd, a freshwater seep trickles into the lagoon. {actor} guessed right.") { water(7); actorMorale(4) }
            failure("درتم حول البحيرة نصف يوم، والطيور تراقبكم بنظرة شفقة.",
                "You circled the lagoon for half a day while the flamingos watched with pity.") { water(-3) }
        }
        choice("نستريح ونتفرج", "Rest and watch the birds") {
            outcome("جلس الجميع على الضفة حتى الغروب، والطيور تتلوّن مع الشمس. ليلة لن ينساها أحد.",
                "Everyone sat on the shore until sunset as the birds changed colour with the light. A night nobody will forget.") { days(1); morale(9) }
        }
        choice("نقرأ من الديوان على الضفة", "Read from the poetry book by the shore") {
            requires(item("poetry_diwan"))
            outcome("من الديوان قصيدة عن الطيور المهاجرة بصوت {actor}، والطيور كأنها تسمع. انتعشت القلوب دون أن يضيع النهار.",
                "In {actor}'s voice, a poem from the diwan about migrating birds — and the flamingos seemed to listen. Every heart lifted, and the day wasn't lost.") { morale(7) }
        }
        choice("نكمل دون توقف", "Keep moving") {
            outcome("ألقيتم نظرة أخيرة ومضيتم. بعض الجمال يكفيه أن يُرى من بعيد.",
                "One last look and you moved on. Some beauty is enough at a distance.") { morale(2) }
        }
    },

    event("des_salt_glare", Trigger.TRAVEL) {
        title("وهج الملح", "Salt Glare")
        text("الشمس على السبخة البيضاء تعود إلى العيون مضاعفة، كأنكم تمشون فوق مرآة لا نهاية لها. بعد ساعات صارت الدموع تسيل، والأفق يذوب في بياض واحد لا يُعرف فيه أين الأرض وأين السماء. من يرفع عينيه طويلًا يرى نقاطًا سوداء ترقص أمامه، ومن يخفضهما يضيّع الاتجاه.",
            "Sun on the white salt bounces back into your eyes twice as hard, as if you were walking across an endless mirror. After a few hours eyes are streaming, and the horizon melts into one white blur where ground and sky become the same thing. Look up too long and black spots dance before you; look down and you lose your heading.")
        cond(biome(Biome.SABKHA))
        art = "road"
        choice("نتلثّم بأقمشة الشمس", "Wrap up in the sun veils") {
            requires(item("sun_veils"))
            outcome("حجبت الأقمشة الوهج، فعاد الأفق خطًا واضحًا من جديد.",
                "The veils cut the glare, and the horizon became a clean line again.") { morale(2) }
        }
        choice("نضيّق أعيننا ونتبع حبل القائد", "Squint and follow the lead rope") {
            check(Skill.NAVIGATION, 3)
            success("ربطتم الإبل في خيط واحد وسار في المقدمة أحدّكم بصرًا بعينين نصف مغمضتين. عبرتم بعيون حمراء، لكن على الدرب.",
                "You roped the camels in a single line, the sharpest-eyed among you in front, eyes narrowed to slits. You made it across red-eyed, but on course.") { morale(1) }
            failure("انحرفتم عن الطريق ساعات دون أن تشعروا، وعيونكم تحترق.",
                "You drifted off course for hours without noticing, eyes burning.") { days(1); health(-5) }
        }
        choice("ننتظر الغروب ونعبر في الظل", "Wait for dusk and cross in the cool") {
            outcome("نصبتم الأقمشة وانتظرتم حتى مالت الشمس، ثم عبرتم في ضوء الغروب اللطيف.",
                "You rigged awnings and waited until the sun leaned low, then crossed in the gentle evening light.") { days(1); water(-2) }
        }
    },

    event("des_bogged_merchant", Trigger.TRAVEL) {
        title("تاجر في الوحل", "A Merchant in the Mud")
        text("تاجر زجاج من المدن البعيدة غاصت ناقته في وحل السبخة، وصناديقه المحشوة بالقش تميل ميلًا خطرًا. يلوّح لكم بكلتا يديه: «يا أهل الخير! ساعدوني والأجر محفوظ... أو اشتروا مني شيئًا أخفّف به الحمل، والسعر ولا في الأحلام!» الناقة تتعب، والصناديق تنزلق شبرًا كل دقيقة.",
            "A glass merchant from the distant cities has his camel stuck fast in the salt-flat mud, his straw-packed crates tilting alarmingly. He waves both arms at you. “Good people! Help me and you'll be rewarded… or buy something so I can lighten the load — prices you wouldn't dream of!” The camel is tiring, and the crates slide another inch every minute.")
        cond(biome(Biome.SABKHA))
        art = "market"
        choice("نساعده في إخراج الناقة", "Help pull his camel out") {
            check(Skill.ANIMALS, 2)
            success("خرجت الناقة وسلمت الصناديق، فأصرّ التاجر أن يكافئكم بدنانير وقطعتين من أجمل زجاجه.",
                "The camel came free and the crates survived; the merchant insisted on rewarding you with coins and two of his finest pieces.") { gold(30); good("glassware", 2) }
            failure("خرجت الناقة، لكن صندوقًا انقلب وتحطم. شكركم التاجر بعينين دامعتين ودنانير قليلة.",
                "The camel came out, but one crate tipped and shattered. The merchant thanked you, teary-eyed, with a few coins.") { gold(10); camelHealth(-3) }
        }
        choice("نشتري جزءًا من زجاجه", "Buy part of his glassware") {
            requires(gold(60))
            outcome("اشتريتم صندوقين بنصف ثمنهما، فخفّت ناقته وخرجت وحدها تقريبًا. صفقة رابحة للجميع، إن وصل الزجاج سليمًا.",
                "You bought two crates at half price; his camel, lightened, practically climbed out on her own. A good deal all round — if the glass arrives in one piece.") { gold(-60); good("glassware", 5) }
        }
        choice("لا نستطيع التوقف", "We can't stop") {
            outcome("اعتذرتم ومضيتم، وصوته يلاحقكم راجيًا، ثم متوسلًا، ثم شاتمًا، بالترتيب.",
                "You apologised and moved on, his voice following you — pleading, then coaxing, then cursing, in that order.") { morale(-3) }
        }
    },

    event("des_sabkha_shortcut", Trigger.TRAVEL) {
        title("مختصر السبخة", "The Salt-Flat Shortcut")
        text("الدرب المطروق يلتف حول السبخة الكبرى مسيرة يوم كامل، لكن خطًا مستقيمًا عبرها يوصلكم إلى {dest} قبل ذلك بكثير. أثر قافلة قديمة يقطع البياض، ثم يختفي في منتصفه. أهل المنطقة يقولون إن القشرة صلبة في الصيف وخادعة بعد المطر، ولا أحد يعرف تمامًا أي البقع صلبة وأيها لا.",
            "The beaten track loops around the great salt flat — a full day's march — but a straight line across it would bring you to {dest} far sooner. An old caravan trail cuts into the white, then vanishes halfway. Locals say the crust is firm in summer and treacherous after rain, and nobody knows for certain which patches are which.")
        cond(biome(Biome.SABKHA))
        art = "road"
        choice("نعبر السبخة مستقيمين", "Cut straight across") {
            check(Skill.NAVIGATION, 4)
            success("قرأتم لون القشرة وتجنبتم الرمادي منها، فعبرتم في نصف الوقت ووفّرتم ماءً كثيرًا.",
                "You read the crust's colour, avoided the grey patches and crossed in half the time, saving plenty of water.") { water(5); morale(3) }
            failure("غاصت الأخفاف في منتصف الطريق، وصار المختصر أطول طريق في حياتكم.",
                "Halfway over the hooves broke through, and the shortcut became the longest road of your lives.") { days(2); camelHealth(-6) }
        }
        choice("نلتف حول السبخة", "Take the long way around") {
            outcome("سرتم على الحافة الصلبة يومًا كاملًا. مملّ، وآمن.",
                "A full day along the firm edge. Dull — and safe.") { days(1) }
        }
        choice("نسأل الدليل", "Ask the guide") {
            requires(role(Role.GUIDE))
            outcome("الدليل يعرف علامة الأرض الصلبة: حيث ينبت الملح إبرًا لا صفائح. عبرتم بسلام وبسرعة.",
                "Your guide knew the sign of firm ground — where salt grows in needles, not sheets — and you crossed quickly and safely.") { water(4) }
        }
    },

    event("des_mirror_of_stars", Trigger.TRAVEL) {
        title("مرآة النجوم", "A Mirror Full of Stars")
        text("بعد مطر خفيف غطّت السبخة طبقة رقيقة من الماء، وحين حلّ الليل صارت مرآة هائلة: نجوم فوقكم ونجوم تحت أقدامكم، والقافلة تمشي كأنها في السماء. صوت {actor} يقطع الصمت: «الليلة صافية مثل ما تكون. لو ضبطنا الاتجاه الحين، نختصر أيامًا.» والرفاق نصف مذهولين ونصف نائمين.",
            "After a light rain a thin sheet of water covers the salt flat, and when night falls it becomes a vast mirror: stars above, stars underfoot, the caravan walking as if through the sky. {actor}'s voice breaks the silence: “A night as clear as they come. If we fix our heading now, we'll save days.” The crew are half spellbound and half asleep.")
        cond(biome(Biome.SABKHA))
        actor = Role.GUIDE
        art = "night"
        choice("نضبط الاتجاه بالأداة", "Fix the heading with the instrument") {
            requires(anyOf(item("kamal"), item("star_chart")))
            outcome("رُصد الجدي بالأداة، ورُسم على الملح خط الطريق القادم بإصبع {actor}. صارت الدروب أوضح، والدليل أمهر.",
                "The Pole Star was measured against the instrument, and {actor} traced the coming road into the salt. The way ahead is clearer — and your guide sharper for it.") { reveal(3); actorSkill(Skill.NAVIGATION, 1) }
        }
        choice("نتعلّم النجوم بالعين", "Learn the stars by eye") {
            check(Skill.NAVIGATION, 3)
            success("حتى منتصف الليل والنجوم تُسمّى واحدة واحدة بصوت {actor}. عرفتم طريقكم، وعرف الرفاق سماءهم.",
                "Until midnight, {actor} named the stars one by one. You found your road, and the crew got to know their sky.") { reveal(2); morale(4) }
            failure("تشابهت النجوم في الأعلى والأسفل حتى دارت الرؤوس. نمتم والاتجاه غامض.",
                "Stars above and stars below blurred together until heads spun. You slept with the heading still uncertain.") { days(1) }
        }
        choice("ننام", "Sleep") {
            outcome("نام الجميع على صوت الماء الخفيف فوق الملح، وأحلامهم مليئة بالنجوم.",
                "Everyone slept to the faint lap of water over salt, their dreams full of stars.") { morale(4) }
        }
    },

    event("des_salt_caravan", Trigger.TRAVEL) {
        title("قافلة الملح", "The Salt Caravan")
        text("قافلة ملح هائلة، مئة بعير أو أكثر، تزحف عبر السبخة في خط طويل لا ينتهي. يقودها شيخ من نقابة الجمّالين، لحيته بيضاء كحمولته، يلوّح لكم: «تعالوا امشوا معنا! الكثرة أمان، والسوالف تقصّر الطريق.» قافلتهم بطيئة كالدهر، لكن لا غازي عاقل يقترب منها.",
            "An enormous salt caravan — a hundred camels or more — crawls across the flat in a line that never seems to end. At its head rides an elder of the Cameleers' Guild, beard as white as his cargo, waving you over. “Walk with us! There's safety in numbers, and stories shorten the road.” His caravan is slow as the ages, but no raider in his right mind would come near it.")
        cond(biome(Biome.SABKHA, Biome.GRAVEL))
        art = "road"
        choice("نسير معهم", "Travel with them") {
            outcome("سرتم معهم بطيئين آمنين، وتعلمتم من جمّاليهم حيلًا في رعاية الإبل لا تُشترى بمال.",
                "You moved slow and safe in their shadow, and picked up camel-care tricks from their drivers that no money could buy.") { days(1); camelHealth(8); rep("cameleers", 5); morale(3) }
        }
        choice("نبيعهم من بهاراتنا", "Sell them some of our spices") {
            requires(hasCategory(GoodCategory.SPICE, 2))
            check(Skill.TRADE, 3)
            success("قافلة طويلة تعني طبخًا كثيرًا، وطبخًا بلا بهار. اشتروا منكم بسعر سخي.",
                "A long caravan means a lot of cooking — and a lot of bland food. They paid handsomely.") { goodCat(GoodCategory.SPICE, -2); gold(90) }
            failure("اشتراها الشيخ، لكنه ساوم كمن رأى مئة سوق.",
                "The elder bought them — haggling like a man who's seen a hundred markets.") { goodCat(GoodCategory.SPICE, -2); gold(40) }
        }
        choice("نشكرهم ونسبقهم", "Thank them and press ahead") {
            outcome("تجاوزتموهم بتحية. خلفكم بقي الغبار والغناء البطيء.",
                "You overtook them with a wave, leaving behind dust and slow singing.") { morale(1) }
        }
    },

    // ===================================================================== WEATHER & SEASON — any road

    event("des_sandstorm_wall", Trigger.TRAVEL) {
        title("جدار العجاج", "A Wall of Dust")
        text("اسودّ الأفق الجنوبي ثم ارتفع جدارًا من الغبار يبتلع الشمس، يتقدم نحوكم أسرع من أي فرس. الإبل تحسّ به قبلكم فتبرك من تلقاء نفسها وتدير ظهورها للريح. الرفاق يلفّون وجوههم، والرمل بدأ يلسع الجلد. أمامكم دقائق قليلة قبل أن يصبح النهار ليلًا أحمر.",
            "The southern horizon darkens, then rises into a wall of dust that swallows the sun and advances faster than any horse. The camels sense it before you do, kneeling on their own and turning their backs to the wind. The crew wrap their faces; sand already stings bare skin. You have minutes before day becomes a red night.")
        cond(weather(Weather.SANDSTORM))
        once = false
        weight = 14.0
        art = "storm"
        choice("نبرّك الإبل حلقة ونحتمي", "Couch the camels in a ring and shelter") {
            outcome("احتميتم خلف الإبل والأحمال حتى مرّت العاصفة. خرجتم والرمل في كل مكان، والجميع سالم.",
                "You sheltered behind the camels and packs until the storm blew through. Sand everywhere — and everyone safe.") { days(1); morale(-3) }
        }
        choice("نمضي بالحبل في قلب العاصفة", "Push on, roped together") {
            check(Skill.NAVIGATION, 4)
            success("ربطتم الإبل في حبل واحد ومشيتم عكس الريح ببطء، ولم تفقدوا شيئًا ولا أحدًا.",
                "You roped the string together and crept on into the wind, losing nothing and no one.") { water(-2) }
            failure("انقطع الحبل في قلب العاصفة، وحين صفا الجو كانت بعض الأحمال قد اختفت.",
                "The rope snapped in the heart of the storm; when the air cleared, some of the loads were gone.") { loseCargoPct(7); camelHealth(-8); days(1) }
        }
        choice("ننصب بيت الشعر", "Pitch the black tent") {
            requires(item("black_tent"))
            outcome("نصبتم بيت الشعر بسرعة المتعودين، وتبادلتم الحكايات والعاصفة تعوي خارجه.",
                "You pitched the black tent with practised speed and swapped stories while the storm howled outside.") { days(1); morale(3) }
        }
    },

    event("des_scorching_noon", Trigger.TRAVEL) {
        title("هجير الظهيرة", "The Noon Furnace")
        text("الهجير اليوم لا يشبه الحر المعتاد. الهواء نفسه يلسع، والظل الوحيد هو ما تصنعونه بأيديكم. سخنت الأحمال حتى صار لمسها مؤلمًا، والإبل تمشي برؤوس منخفضة. وسُمعت همهمة من آخر القافلة: «يا جماعة، الشمس اليوم زعلانة منّا.» وأمامكم ساعات طويلة حتى تميل.",
            "Today's heat is no ordinary heat. The air itself stings, and the only shade is what you make with your own hands. The loads are too hot to touch and the camels walk with heads hung low. A mutter drifts up from the back of the line: “Folks, the sun is cross with us today.” Long hours remain before it starts to sink.")
        cond(weather(Weather.SCORCHING))
        once = false
        weight = 12.0
        art = "dunes"
        choice("نقيل في الظل حتى العصر", "Rest under awnings until afternoon") {
            outcome("نصبتم الأقمشة ونمتم في ظلها حتى انكسر الحر. تأخرتم، لكن أحدًا لم يسقط.",
                "You rigged cloth shades and slept until the heat broke. You lost time, but nobody collapsed.") { days(1); water(-2) }
        }
        choice("نمضي رغم الهجير", "Push through the furnace") {
            outcome("مشيتم في الهجير حتى زاغت الأبصار. وصلتم، والقِرب شبه خاوية والرؤوس تطنّ.",
                "You marched through it until your vision swam. You made it — skins nearly empty and heads ringing.") { water(-7); health(-6); camelHealth(-4) }
        }
        choice("نترك الطبّاخ يصنع شرابًا يبرّد", "Let the cook mix something cooling") {
            requires(role(Role.COOK))
            outcome("أقط مذاب في الماء مع رشة ملح وحبات هيل: شراب أنعش الجميع، فواصلتم بأقل خسارة.",
                "Dried curd stirred into water with a pinch of salt and a few cardamom pods — the cook's mixture revived everyone, and you carried on at a fraction of the cost.") { water(-3); food(-2); morale(4) }
        }
    },

    event("des_cold_night", Trigger.TRAVEL) {
        title("ليلة قارسة", "A Bitter Night")
        text("الصحراء التي كانت تكوي نهارًا صارت تعضّ ليلًا. البرد ينزل من النجوم مباشرة، والرفاق يرتجفون تحت أغطيتهم الرقيقة، وأنفاس الإبل بخار أبيض. الحطب قليل والصباح بعيد. أسنان أحدهم تصطكّ بصوت مسموع حتى صار الأمر نكتة، ثم لم يعد نكتة.",
            "The desert that scorched you by day now bites by night. The cold seems to fall straight from the stars; the crew shiver under thin blankets and the camels' breath hangs in white clouds. Firewood is scarce and morning is far off. Someone's teeth are chattering loudly enough to become a joke — and then, after a while, not a joke at all.")
        cond(weather(Weather.COLD))
        once = false
        weight = 12.0
        art = "night"
        choice("نحرق ما عندنا من حطب", "Burn what wood we have") {
            outcome("اشتعلت النار وتحلّق الجميع حولها حتى الفجر. دفء الليلة على حساب طبخ الغد.",
                "The fire caught and everyone huddled around it until dawn. Tonight's warmth comes out of tomorrow's cooking.") { food(-3); morale(4) }
        }
        choice("ننام بين الإبل", "Sleep tucked among the camels") {
            outcome("التصقتم بالإبل الباركة فدفئتم بأجسادها، وبرائحتها. أما رائحة الصباح فكانت... تجربة.",
                "You curled up against the kneeling camels, warmed by their bulk — and their smell. The morning aroma was… an experience.") { health(-3); morale(-2) }
        }
        choice("ندخل بيت الشعر", "Shelter in the black tent") {
            requires(item("black_tent"))
            outcome("بيت الشعر يحبس الدفء كما يصدّ الريح. نمتم كأنكم في بيوتكم.",
                "Goat-hair holds in warmth as well as it keeps out wind. You slept as if at home.") { morale(5); health(4) }
        }
        choice("نسهر على القهوة", "Stay up over coffee") {
            requires(item("coffee_set"))
            outcome("دارت الفناجيل على الجمر حتى الفجر، ومع كل فنجال حكاية. لم ينم أحد، ولم يبرد أحد.",
                "The little cups made their rounds over the embers until dawn, a story with every pour. Nobody slept; nobody froze.") { water(-2); morale(7) }
        }
    },

    event("des_flash_flood", Trigger.TRAVEL) {
        title("سيل في الوادي", "Flash Flood")
        text("فوق الجبال البعيدة سحب سوداء، ورائحة المطر في الهواء. الأرض حولكم جافة تمامًا، لكن الوادي الذي أمامكم يحمل آثار سيول قديمة: حجارة ملساء، وجذوع أشجار عالقة على ارتفاع قامة. بدأ رعد بعيد يتدحرج. الوادي جاف الآن، وقد لا يبقى كذلك ساعة أخرى.",
            "Black clouds hang over the distant mountains and the air smells of rain. The ground around you is bone dry, but the wadi ahead bears the scars of old floods: polished stones, tree trunks wedged at head height. Far-off thunder begins to roll. The wadi is dry now. It may not stay that way for another hour.")
        cond(weather(Weather.RAIN))
        weight = 12.0
        art = "storm"
        choice("نصعد المرتفع وننتظر", "Climb to high ground and wait") {
            outcome("من فوق التل رأيتم السيل يهدر في الوادي كأنه حيّ. حين هدأ ملأتم القِرب من الغدران، وعبرتم في الغد.",
                "From the hilltop you watched the flood roar through the wadi like a living thing. When it calmed you filled every skin from the fresh pools, and crossed next day.") { days(1); water(10) }
        }
        choice("نعبر قبل وصوله", "Cross before it arrives") {
            check(Skill.ANIMALS, 3)
            success("حثثتم الإبل فعبرت في دقائق، وبعدها بقليل ملأ السيل الوادي خلفكم.",
                "You urged the camels on and crossed in minutes; shortly after, the flood filled the wadi behind you.") { morale(3) }
            failure("أدرككم أول السيل في منتصف الوادي. نجا الجميع، لكن الماء أخذ نصيبه.",
                "The leading edge caught you mid-wadi. Everyone made it out, but the water took its share.") { loseCargoPct(10); camelHealth(-8); health(-5) }
        }
        choice("نسأل الدليل عن السحب", "Ask the guide to read the clouds") {
            requires(role(Role.GUIDE))
            outcome("قرأ الدليل السحب ومجرى الريح، واختار معبرًا أعلى لا يصله السيل. ومنه لاحت دروب جديدة.",
                "Your guide studied the clouds and the wind and chose a higher crossing the flood couldn't reach — with views of new roads besides.") { water(6); reveal(1) }
        }
    },

    event("des_windy_day", Trigger.TRAVEL) {
        title("يوم الريح", "A Day of Wind")
        text("هبّت ريح شديدة منذ الصباح، تشدّ الأحمال وتصفر بين الحبال وتملأ العيون غبارًا. لا هي عاصفة ولا هي نسيم. لكنها حملت معها أيضًا رائحة دخان وقهوة من جهة الغرب، حيث لا ترون شيئًا. أحدهم يقسم أنه سمع صوت ربابة. وفي الأثناء، بدأت الأحمال المربوطة على عجل ترتخي.",
            "A hard wind has been blowing since morning, tugging at the loads, whistling through the ropes and filling eyes with grit. Not quite a storm, not remotely a breeze. It also carries the smell of smoke and coffee from the west, where you can see nothing at all. Someone swears they heard a rababa. Meanwhile, the hastily tied loads are starting to work loose.")
        cond(weather(Weather.WINDY))
        weight = 12.0
        art = "road"
        choice("نعيد شدّ الأحمال جيدًا", "Re-tie every load properly") {
            check(Skill.PROVISION, 2)
            success("أعدتم ربط كل حمل بعقد محكمة، فلم تأخذ الريح شيئًا.",
                "You re-lashed every load with proper knots, and the wind took nothing.") { morale(2) }
            failure("انفلت حمل في هبّة قوية وتدحرجت بضاعته في الأرض الفضاء.",
                "One load broke loose in a hard gust and its contents went tumbling across the open ground.") { loseCargoPct(4) }
        }
        choice("نتبع رائحة الدخان", "Follow the smell of smoke") {
            outcome("قادتكم الرائحة إلى مضارب صغيرة، فأكرم أهلها وفادتكم بالقهوة والتمر، وأخبروكم بما في الطريق.",
                "The scent led to a small camp whose people welcomed you with coffee, dates and news of the road.") { days(1); food(4); morale(5); rep("sand_tribes", 3) }
        }
        choice("نمشي والريح في ظهورنا", "March with the wind at our backs") {
            outcome("جعلتم الريح خلفكم فدفعتكم دفعًا. تقدّمتم أسرع، وغبار الدنيا في أقفيتكم.",
                "You kept the wind behind you and it fairly shoved you along. Faster progress — and the whole desert down the back of your neck.") { water(2); morale(-1) }
        }
    },

    event("des_qayz_heat", Trigger.TRAVEL) {
        title("قيظ الصيف", "The Qayz")
        text("إنه القيظ، حين تغلي القِرب على ظهور الإبل ويتبخر نصف ما فيها قبل أن يُشرب. حتى الإبل الصبورة صارت عصبية، تتشاجر على الظل القليل. الكبار يقولون إن من سار تحت شمس القيظ دفع ثمنها ماءً. والرفاق يبحثون عن أي حيلة تخفف الحمل عن الأجساد والقِرب معًا.",
            "It's the qayz, high summer, when the waterskins simmer on the camels' backs and half of what's inside evaporates before anyone drinks it. Even the patient camels have turned irritable, squabbling over scraps of shade. The old hands say whoever walks under the qayz sun pays for it in water. Everyone's looking for any trick that might spare both bodies and waterskins.")
        cond(season(SeasonPhase.QAYZ))
        weight = 12.0
        art = "dunes"
        choice("نصبّ الماء في الجرار الفخارية", "Decant water into the clay jars") {
            requires(item("clay_water_jars"))
            outcome("الفخار يرشح فيبرّد ما بداخله، فقلّ التبخر وطاب الشرب.",
                "Clay sweats and cools what's inside: less lost to the sun, and every sip tastes better.") { water(6) }
        }
        choice("نبلّل أقمشة على ظهور الإبل", "Drape wet cloths over the camels") {
            outcome("ضحّيتم بشيء من الماء لتبريد الإبل، فاستعادت هدوءها ونشاطها.",
                "You sacrificed some water to cool the camels, and they got their calm — and their stride — back.") { water(-4); camelHealth(8) }
        }
        choice("نقيل كل ظهيرة", "Halt every noon") {
            outcome("توقفتم في أشد ساعات الحر كل يوم. طال الطريق، وبردت الأعصاب.",
                "You stopped through the worst hours each day. The road grew longer and tempers grew cooler.") { days(1); water(2); morale(3) }
        }
        choice("نتحمّل ونمضي", "Grin and bear it") {
            outcome("تحمّلتم الشمس كما تتحملها الإبل. وصلتم بماء أقل وصبر أقل.",
                "You endured the sun as camels do. You arrived with less water and less patience.") { water(-6); morale(-3) }
        }
    },

    event("des_wasm_grazing", Trigger.TRAVEL) {
        title("ربيع الوسم", "Green After the Wasm")
        text("جاءت أمطار الوسم فاخضرّت الأرض كأن أحدًا فرش عليها بساطًا. العشب يغطي ما كان حصى بالأمس، والأزهار الصغيرة تتمايل في كل مكان، والإبل تمدّ أعناقها نحو الخضرة وتأبى المسير. الرعاة يقولون: «من فوّت الربيع ندم بقية السنة.» لكن الطريق لا يرعى معكم.",
            "The Wasm rains have come and the land has turned green, as if someone had rolled out a carpet. Grass covers yesterday's gravel, little flowers nod everywhere, and the camels stretch their necks toward the greenery and flatly refuse to walk on. Herders say: “Let spring slip by and you'll regret it all year.” Then again, the road doesn't stop to graze.")
        cond(season(SeasonPhase.WASM))
        weight = 12.0
        art = "oasis"
        choice("نترك الإبل ترعى يومًا", "Let the camels graze a full day") {
            outcome("رعت الإبل حتى امتلأت بطونها ولمعت أوبارها، ونام الرفاق على العشب كالأطفال.",
                "The camels grazed until their bellies were round and their coats gleamed; the crew napped on the grass like children.") { days(1); camelHealth(15); morale(5) }
        }
        choice("نحشّ العشب ونحمله", "Cut grass and carry it as fodder") {
            outcome("حمّلتم حزمًا من العشب الطري، فأكلت الإبل منه في الطريق دون توقف.",
                "You lashed on bundles of fresh grass, and the camels munched as they walked.") { camelHealth(6); morale(1) }
        }
        choice("نجمع الأعشاب البرية", "Gather wild herbs") {
            check(Skill.PROVISION, 2)
            success("عرفتم بين العشب نباتات للدواء والطبخ، وملأتم بها أكياسًا.",
                "Among the grass you recognised plants for medicine and the pot, and filled several sacks.") { good("herbs", 4); food(3) }
            failure("جمعتم كثيرًا، ثم تبيّن أن نصفه لا يصلح إلا علفًا للإبل.",
                "You gathered plenty — and half of it turned out to be fit only for camels.") { camelHealth(4) }
        }
    },

    event("des_suhail_rises", Trigger.TRAVEL) {
        title("طلوع سهيل", "Suhail Rises")
        text("قبيل الفجر، منخفضًا في الجنوب، لمع نجم ساطع لم يظهر منذ أشهر. صاح أكبر الرفاق سنًّا فرحًا: «سهيل! إذا طلع سهيل، برد الليل!» القيظ لم ينكسر بعد، لكن الجميع يعرف أن أسوأ الحر صار خلفكم. الرفاق يتهامسون بحماسة، وكأن نجمًا واحدًا أعاد إليهم شيئًا كان ضائعًا.",
            "Just before dawn, low in the south, a brilliant star glints for the first time in months. The oldest of the crew lets out a whoop: “Suhail! When Suhail rises, the nights turn cool!” The qayz hasn't broken yet, but everyone knows the worst heat is behind you. The crew whisper excitedly, as if a single star had handed back something they'd lost.")
        cond(season(SeasonPhase.QAYZ))
        weight = 10.0
        art = "night"
        choice("نحتفل بقهوة وقصيد", "Celebrate with coffee and verse") {
            outcome("دارت القهوة وتبارى الرفاق في الشعر حتى طلعت الشمس، ولم يتعب أحد.",
                "Coffee went round and the crew traded verses until sunrise. Nobody felt tired.") { morale(8); food(-2); water(-2) }
        }
        choice("نضبط الجنوب على سهيل", "Fix true south by Suhail") {
            check(Skill.NAVIGATION, 2)
            success("سهيل لا يكذب في دلالة الجنوب. صحّحتم مساركم وفككتم عُقد دروب كانت ملتبسة.",
                "Suhail never lies about south. You corrected your course and untangled a few confusing roads.") { reveal(2) }
            failure("في غمرة الحماس اخترتم نجمًا آخر. ضحك الجميع حين انكشف الخطأ بعد ساعة.",
                "In the excitement you picked the wrong star. Everyone laughed when the mistake came out an hour later.") { morale(2) }
        }
        choice("نستغل برودة الفجر ونسرع", "Use the cool of dawn to hurry on") {
            outcome("شددتم الرحال قبل الشمس وقطعتم مسافة طيبة في النسيم.",
                "You were packed before sunrise and covered good ground in the breeze.") { water(3) }
        }
    },

    // ===================================================================== CHAIN — storyline follow-ups

    event("chain_des_badriya_thanks", Trigger.CHAIN) {
        title("دَين بدرية", "Badriya's Debt")
        text("فارس شاب لحق بالقافلة يلوّح بعمامته من بعيد، وحين وصل ترجّل وسلّم: «أنا ابن أخت بدرية، تاجرة التمر اللي أنقذتوها. وصلت سالمة بفضلكم، وأرسلتني بهذا.» فتح خُرجًا فيه صرة دنانير، وأشار إلى ناقة شابة يقودها خلفه. «وتقول خالتي: اختاروا ما يناسبكم، والباقي دين باقٍ.»",
            "A young rider catches up with the caravan, waving his headcloth from afar. He dismounts and greets you. “I'm Badriya's nephew — the date merchant you rescued. She got home safe thanks to you, and she sent me with this.” He opens a saddlebag holding a purse of coins and nods at a young camel on a lead behind him. “My aunt says: choose whatever suits you. The rest remains a debt.”")
        art = "camp"
        choice("نأخذ الدنانير", "Take the coins") {
            outcome("عدّ الفتى الدنانير في يدك واحدًا واحدًا، ثم ابتسم: «خالتي قالت: ولا دينار ناقص.»",
                "The lad counted the coins into your palm one by one, then grinned. “My aunt said: not a single dinar short.”") { gold(120); chain("chain_des_badriya_tip", 5) }
        }
        choice("نأخذ الناقة", "Take the camel") {
            outcome("ناقة شابة حمراء، هادئة الطبع قوية الظهر. ربتّ على رقبتها فرغت كأنها تعرفك.",
                "A young red camel, calm-natured and strong-backed. You patted her neck and she rumbled as if she knew you.") { camels(1, "humr"); chain("chain_des_badriya_tip", 5) }
        }
        choice("لا نريد شيئًا، سلامتها تكفي", "We want nothing — her safety is enough") {
            outcome("تفاجأ الفتى ثم انحنى احترامًا: «خالتي قالت إنكم بتقولون كذا... وقالت أوصل لكم كلمة طيبة عند أهل الواحات.»",
                "The lad blinked, then bowed his head. “My aunt said you'd say that… so she told me to put in a good word for you with the oasis folk.”") {
                rep("oasis_league", 10); renown(3); chain("chain_des_badriya_tip", 5)
            }
        }
    },

    event("chain_des_badriya_tip", Trigger.CHAIN) {
        title("كلمة من بدرية", "A Word from Badriya")
        text("وصلتكم رسالة مختومة بختم بدرية، حملها راعٍ قال إن امرأة في الواحة دفعت له ليجدكم. في الرسالة كلمات قليلة بخط أنيق: «التجار في السوق يهمسون عن بضاعة ستشحّ قريبًا، وأنا أعرف من أين تأتي. وإن أردت، عندي عقد يحتاج قافلة أمينة. اختر.» وتحت التوقيع سطر واحد: «الدين ما زال باقيًا.»",
            "A sealed message bearing Badriya's mark reaches you, carried by a herder who says a woman at the oasis paid him to find you. A few words in an elegant hand: “Merchants at the market whisper of goods about to grow scarce — and I know where they come from. Or, if you prefer, I have a contract that needs an honest caravan. Choose.” Beneath the signature, one more line: “The debt still stands.”")
        art = "market"
        choice("نريد خبر السوق", "We'll take the market tip") {
            outcome("في ظهر الرسالة سطر إضافي لا يعرفه إلا القليل. خبر كهذا يساوي ذهبًا لمن يتحرك بسرعة.",
                "On the back of the letter, one more line that very few people know. News like this is worth gold to whoever moves fast.") { rumor(); reveal(1) }
        }
        choice("نقبل العقد", "We'll take the contract") {
            outcome("أرفقت بدرية شروط العقد تحت ختمها. عمل أمين لقافلة أمينة.",
                "Badriya enclosed the contract's terms under her seal. Honest work for an honest caravan.") { offerContract("staples_run"); rep("oasis_league", 3) }
        }
        choice("نشكرها ونطوي الدين", "Thank her and call the debt settled") {
            outcome("كتبتم ردًا قصيرًا: «لا دين بين أهل الطريق.» ستعرف الواحات كلها هذه الجملة قريبًا.",
                "You wrote back briefly: “There are no debts between people of the road.” Every oasis will know that line soon enough.") { rep("oasis_league", 6); morale(4) }
        }
    },

    event("chain_des_map_riddle", Trigger.CHAIN) {
        title("النصف الآخر", "The Other Half")
        text("عند نار قافلة عابرة جلس رجل عجوز نحيل، «العم دخيل» كما يناديه الجميع، يقلّب قطعة جلد بين يديه. حين رأى خريطتكم تجمّد، ثم أخرج قطعته: النصف الآخر، والقطع يتطابق تمامًا. ابتسم بفم بلا أسنان: «أبوي رسمها، وأنا أضعتها. البئر حقيقية... لكن الطريق إليها لغز.»",
            "At a passing caravan's campfire sits a thin old man — Uncle Dakhil, everyone calls him — turning a scrap of leather in his hands. When he sees your map he goes very still, then holds out his own piece: the other half, the cut matching perfectly. He grins toothlessly. “My father drew it, and I lost it. The well is real… but the way to it is a riddle.”")
        art = "camp"
        choice("نحلّ اللغز معه", "Solve the riddle with him") {
            check(Skill.LORE, 3)
            success("قرأتم معًا رموز الأب: «ثلاثة رجوم، ثم الظل عند العصر.» صفّق العم دخيل: «هذا هو! روحوا، والبئر لكم.» وأهداكم كمالًا خشبيًا قديمًا.",
                "Together you decoded the father's symbols: “Three cairns, then the shadow at mid-afternoon.” Uncle Dakhil clapped. “That's it! Go on — the well is yours.” He pressed an old wooden kamal into your hands as well.") {
                item("kamal"); flag("des_map_whole"); chain("chain_des_hidden_well", 3)
            }
            failure("تحيّرتم أمام الرموز حتى غلبكم النعاس. في الصباح ترك لكم العم دخيل رسمًا ناقصًا ومضى.",
                "The symbols defeated you both until sleep won. By morning Uncle Dakhil had left you a partial sketch and gone.") {
                flag("des_map_whole"); chain("chain_des_hidden_well", 6)
            }
        }
        choice("نشتري نصفه", "Buy his half outright") {
            requires(gold(50))
            outcome("تردّد العجوز ثم قبل: «خذوها، أنا ما عاد لي في المشاوير.» وشرح لكم الرموز وهو يعدّ الدنانير.",
                "The old man hesitated, then accepted. “Take it — my travelling days are done.” He explained the symbols while counting the coins.") {
                gold(-50); flag("des_map_whole"); chain("chain_des_hidden_well", 3)
            }
        }
        choice("نعطيه نصفنا", "Give him our half") {
            outcome("سلّمتموه الخريطة فدمعت عيناه: «جمعتم ما فرّقه الزمن.» وأصرّ أن يحكي لكم كل ما يعرفه عن دروب المنطقة.",
                "You handed over your half, and his eyes filled. “You've rejoined what time tore apart.” He insisted on telling you everything he knew about the roads around.") {
                reveal(3); morale(5); rep("sand_tribes", 3); clearFlag("des_map_half")
            }
        }
    },

    event("chain_des_hidden_well", Trigger.CHAIN) {
        title("البئر المخبوءة", "The Hidden Well")
        text("ثلاثة رجوم، ثم الظل عند العصر، كما قالت الخريطة. تحت صخرة مسطحة يكسوها الرمل وجدتم فوهة بئر مطوية بالحجارة، ماؤها قريب عذب بارد كأنه لم يُمسّ منذ جيلين. حولها بقايا مخيم قديم وصندوق خشبي نصف مدفون. سرّ كهذا يغني من يعرفه، وقد يغني من يشاركه أكثر.",
            "Three cairns, then the shadow at mid-afternoon — just as the map said. Under a sand-covered flat rock you find the mouth of a stone-lined well, its water close, sweet and cold, as if untouched for two generations. Around it lie the remains of an old camp and a half-buried wooden chest. A secret like this makes whoever knows it rich. It might make whoever shares it richer.")
        art = "well"
        choice("نملأ القِرب ونكتم السر", "Fill up and keep the secret") {
            outcome("امتلأت القِرب وشربت الإبل، وفي الصندوق دفاتر طرق قديمة. السرّ في صدوركم، والدروب الجديدة في دفاتركم.",
                "Every skin filled, the camels drank deep, and the chest held old route notebooks. The secret stays with you — and new roads go into your notes.") { water(12); camelHealth(10); reveal(4) }
        }
        choice("نخبر أهل الرمل بالبئر", "Tell the sand tribes about the well") {
            outcome("حملتم خبر البئر لأقرب مضارب، ففرح الكبار كمن وجد كنزًا، فالبئر في الصحراء حياة. صار اسمكم يتردد في كل بيت شعر.",
                "You took word of the well to the nearest camp. The elders rejoiced as if over treasure — in the desert, a well is life. Your name now echoes in every black tent.") { water(12); rep("sand_tribes", 10); renown(3) }
        }
        choice("نفتح الصندوق بعناية", "Open the chest carefully") {
            check(Skill.LORE, 2)
            success("بين أوراق متآكلة وجدتم مخطوطات سليمة بخط جميل. النسّاخ في المدن يدفعون فيها كثيرًا.",
                "Among crumbling pages you found intact manuscripts in a beautiful hand. City scribes pay well for those.") { water(12); good("manuscripts", 3) }
            failure("تفتتت الأوراق بين أصابعكم كالرماد، ولم يبق إلا الماء. وهو كثير.",
                "The pages crumbled like ash between your fingers; only the water remained. Which is plenty.") { water(12) }
        }
    },

    event("chain_des_feud_council", Trigger.CHAIN) {
        title("مجلس الكبار", "The Elders' Council")
        text("كما وُعدتم، اجتمع كبار آل غضا وآل عرفج تحت شجرة طلح وارفة، وأنتم في المنتصف شهودًا. أبو فايز يتكلم باسم آل غضا، وأم سلطان باسم آل عرفج، ولا يقل أحدهما عنادًا عن الآخر. القهوة تُصبّ ولا تُشرب، والكلام يدور حول البئر كما يدور الدلو. والعيون كلها عليكم الآن.",
            "As promised, the elders of the Ghada and Arfaj clans gather beneath a broad acacia, with you seated between them as witnesses. Abu Fayez speaks for the Ghada clan, Umm Sultan for the Arfaj, and neither yields an inch to the other in stubbornness. Coffee is poured and left untouched; the talk circles the well like a bucket on its rope. Now every eye is on you.")
        art = "camp"
        choice("نقترح تقاسم الأيام", "Propose they share the well by days") {
            check(Skill.TRADE, 4)
            success("اقترحتم أن تكون البئر لآل غضا يومًا ولآل عرفج يومًا، والضيف مرحّب به في الاثنين. سكت الجميع، ثم شربت أم سلطان قهوتها، فشرب الكل.",
                "You proposed the well belong to the Ghada one day and the Arfaj the next, with guests welcome on both. Silence — then Umm Sultan drank her coffee, and everyone drank theirs.") {
                flag("des_feud_peace"); chain("chain_des_feud_peace", 5); rep("sand_tribes", 5)
            }
            failure("رفض أبو فايز الفكرة قبل أن تكتمل، وانفضّ المجلس على غضب.",
                "Abu Fayez rejected the idea before you'd finished, and the council broke up in anger.") { rep("sand_tribes", -4); morale(-3) }
        }
        choice("نسأل عن قصة البئر الأولى", "Ask for the well's oldest story") {
            check(Skill.LORE, 3)
            success("حكى كل طرف قصة جده، فإذا الجدّان أخوان من الرضاعة حفرا البئر معًا! ضحك المجلس كله، وانتهى الخلاف بالعناق.",
                "Each side told its grandfather's tale — and it turned out the two grandfathers were foster brothers who had dug the well together! The whole council burst out laughing, and the feud ended in embraces.") {
                flag("des_feud_peace"); chain("chain_des_feud_peace", 5); rep("sand_tribes", 6); morale(5)
            }
            failure("تناقضت القصص وتشعّبت حتى غربت الشمس. اتفقوا فقط على الاجتماع مرة أخرى، من دونكم.",
                "The stories contradicted and branched until sunset. They agreed only to meet again — without you.") { days(1) }
        }
        choice("نتكفّل بحفر بئر ثانية", "Pay to dig a second well") {
            requires(gold(80))
            outcome("تعهدتم بأجرة الحفارين لبئر جديدة بين المضارب. لا أحد يتنازع على بئرين.",
                "You pledged the diggers' wages for a new well between the camps. Nobody fights over two wells.") {
                gold(-80); flag("des_feud_peace"); chain("chain_des_feud_peace", 6); rep("sand_tribes", 8)
            }
        }
        choice("ننسحب بأدب", "Withdraw politely") {
            outcome("استأذنتم وتركتم الكبار لخلافهم. لم يلُمكم أحد، ولم يشكركم أحد.",
                "You excused yourselves and left the elders to their quarrel. No one blamed you; no one thanked you.") { morale(-1) }
        }
    },

    event("chain_des_feud_peace", Trigger.CHAIN) {
        title("وليمة الصلح", "The Feast of Peace")
        text("لحق بكم فارسان، واحد من آل غضا وواحد من آل عرفج، يركبان جنبًا إلى جنب كأنهما لم يتخاصما يومًا. «الصلح تمّ، والبئر عامرة، والعشيرتان تقولان: لكم في كل مضاربنا ماء وظل ما دمتم على الدرب.» ومعهما هدية من الطرفين، مقسومة بالتساوي طبعًا، فالمساواة صارت مسألة شرف.",
            "Two riders catch up with you — one Ghada, one Arfaj — riding side by side as if they'd never quarrelled in their lives. “Peace is made, the well is flowing, and both clans say: in all our camps there's water and shade for you, as long as you travel these roads.” They bring a gift from both sides, split exactly down the middle, naturally; equality is now a point of honour.")
        art = "camp"
        choice("نقبل الهدية شاكرين", "Accept the gift with thanks") {
            outcome("تمر وسمن من الطرفين، بكميات متساوية حتى آخر حبة. ضحك الرفاق من هذه الدقة.",
                "Dates and ghee from both sides, in quantities equal to the last date. The crew laughed at the precision.") { good("dates", 8); good("ghee", 4); rep("sand_tribes", 5) }
        }
        choice("نطلب معرفة الدروب بدل الهدية", "Ask for their road-knowledge instead") {
            outcome("رسم الفارسان معًا خريطة مضاربهم وآبارهم، كلٌّ يصحح للآخر بلطف جديد غريب.",
                "Together the riders drew you a map of their camps and wells, each correcting the other with a strange new politeness.") { reveal(4); rep("sand_tribes", 5) }
        }
        choice("نرسل بهارات للوليمة", "Send spices back for the feast") {
            requires(hasCategory(GoodCategory.SPICE, 1))
            outcome("حملا معهما بهاراتكم للوليمة. سيُذكر اسمكم الليلة بين القدور والقصائد.",
                "They rode off with your spices for the feast. Tonight your name will be spoken between the cooking pots and the poems.") { goodCat(GoodCategory.SPICE, -1); rep("sand_tribes", 10); renown(2) }
        }
    },

    event("chain_des_feud_grudge", Trigger.CHAIN) {
        title("ثأر آل عرفج", "The Arfaj Grudge")
        text("أحاط بالقافلة شباب ملثّمون من آل عرفج، عصيّهم في أيديهم وعيونهم على إبلكم. تقدّم أكبرهم: «انحزتم لآل غضا عند البئر. الحين تدفعون الثمن: ناقة نأخذها ونصير متعادلين.» بعضهم يبدو مترددًا، وبعضهم يبدو متحمسًا أكثر مما ينبغي. والكلمة التالية لكم.",
            "Masked young men of the Arfaj clan close in around the caravan, sticks in hand and eyes on your camels. Their leader steps forward. “You took the Ghada side at the well. Now you pay: we take one camel, and we're even.” Some of them look uncertain. Others look rather keener than they should. The next word is yours.")
        art = "raiders"
        choice("نعطيهم ناقة ونمضي", "Give them a camel and be done") {
            outcome("سلّمتموهم أضعف نوقكم. أخذوها ومضوا، وانتهى الثأر، كما يقولون.",
                "You handed over your weakest camel. They led her off; the grudge is over, so they say.") { camels(-1); rep("sand_tribes", 2) }
        }
        choice("نكلّمهم بالعقل", "Reason with them") {
            check(Skill.TRADE, 3)
            success("ذكّرتموهم أن البئر تحتاج صلحًا لا ثأرًا، وأن كبارهم لن يرضوا بهذا. نزلت العصيّ واحدة بعد أخرى، ومضوا خجلين.",
                "You reminded them the well needs peace, not vengeance, and their elders would never approve. One by one the sticks came down, and they slunk off, embarrassed.") { rep("sand_tribes", 3); morale(3) }
            failure("لم يعجبهم الكلام. صاح أحدهم، واندفع الآخرون نحو الإبل.",
                "They didn't care for the lecture. One shouted, and the rest rushed the camels.") { encounter("camel_rustlers") }
        }
        choice("ندفع تعويضًا بدل الناقة", "Offer coin instead of a camel") {
            requires(gold(60))
            outcome("قبلوا الدنانير بعد تردد، وتفرّقوا قبل أن يغيّروا رأيهم.",
                "After some hesitation they took the coins and scattered before they could change their minds.") { gold(-60) }
        }
    },

    event("chain_des_boy_father", Trigger.CHAIN) {
        title("أبو مشعل", "Mish'al's Father")
        text("رجل طويل بوجه لوّحته الشمس يقود ناقتين محمّلتين، ويمشي بجانبه مشعل مزهوًّا كأنه هو من أنقذ الجميع. «أنتم اللي رجّعتوا ناقتي؟ هالولد ما سكت عنكم ثلاث ليالٍ!» ضحك الأب ضحكة عريضة وأشار إلى الأحمال: «تمر وسمن وأقط، من حلالنا. ولا تردّون هديتي، تراني أزعل.»",
            "A tall, sun-weathered man leads two laden camels, with Mish'al strutting beside him as if he'd saved everyone single-handed. “You're the ones who brought back my camel? This boy hasn't stopped talking about you for three nights!” The father laughs broadly and gestures at the loads. “Dates, ghee and dried curd, from our own herds. And don't you dare refuse — I'll be offended.”")
        art = "camp"
        choice("نقبل الهدية بفرح", "Accept the gift gladly") {
            outcome("قبلتم الهدية وتبادلتم الأخبار، وأوصى الأب بكم خيرًا كل من يعرفه.",
                "You accepted gladly and swapped news, and the father put in a good word for you with everyone he knows.") { food(10); good("dates", 6); rep("sand_tribes", 4) }
        }
        choice("نطلب منه أن يدلّنا", "Ask him to show us the way") {
            outcome("ضحك: «طلبتوا القليل!» ومشى معكم نصف يوم يسمّي كل تلّة وكل بئر.",
                "He laughed — “You ask so little!” — and walked half a day with you, naming every hill and every well.") { reveal(3); food(4) }
        }
        choice("نشتري منه بعيرًا بسعر الأهل", "Buy a camel at a friend's price") {
            requires(gold(60))
            outcome("باعكم بعيرًا من خيرة إبله بسعر لا يبيع به لغيركم. «لا تقولون لأحد.»",
                "He sold you one of his finest camels at a price he gives nobody else. “Don't tell a soul.”") { gold(-60); camels(1, "majaheem") }
        }
    },

    event("chain_des_wolf_debt", Trigger.CHAIN) {
        title("الذئاب لا تنسى", "The Wolves Remember")
        text("خيّالة على الأفق يقتربون بسرعة في تشكيل الغزو المعروف، وشارة الذئاب على أكتافهم. ثم توقفوا فجأة على مسافة رمية حجر، وتقدّم منهم واحد يعرج قليلًا: هزّاع، الشاب الذي سقيتموه في الحرة. التفت إلى أصحابه: «هذولا ربعي. اللي يمسّهم يمسّني.» ثم ابتسم لكم: «قلت لكم، الذئاب ما تنسى.»",
            "Riders on the horizon, closing fast in the classic raiding spread, Wolves' badges on their shoulders. Then, a stone's throw away, they rein in, and one rides forward with a slight limp: Hazza, the young man you watered among the rocks. He turns to his comrades. “These are my people. Touch them and you touch me.” Then he grins at you. “Told you. Wolves never forget.”")
        art = "raiders"
        choice("نشكره ونتبادل الأخبار", "Thank him and trade news") {
            outcome("جلستم معهم ساعة على القهوة. أخبركم هزّاع أي الدروب تحت أعينهم، وأي الأسواق يتجنبونها ولماذا.",
                "You shared an hour and some coffee. Hazza told you which roads his band watches, which markets they avoid, and why.") { reveal(2); rumor(); rep("wolves", 5) }
        }
        choice("نطلب علامة أمان", "Ask for a safe-conduct sign") {
            outcome("ربط هزّاع خرقة رمادية في سرج ناقتكم الأولى: «هذي تكفي عند أي ذيب.» علامة مفيدة، وإن كان حرّاس الدروب لن يحبوها.",
                "Hazza tied a grey rag to your lead camel's saddle. “That'll do with any Wolf.” Useful — though the Road Wardens won't love it.") { rep("wolves", 10); rep("road_wardens", -5) }
        }
        choice("ننصحه بترك العصابة", "Urge him to leave the band") {
            check(Skill.LORE, 4)
            success("سكت هزّاع طويلًا، ثم قال: «يمكن... يمكن فيه درب ثاني.» بعد أيام سمعتم أنه صار حارسًا لقافلة شريفة.",
                "Hazza fell silent a long while, then said, “Maybe… maybe there's another road.” Days later you heard he'd signed on to guard an honest caravan.") { rep("road_wardens", 6); renown(3); morale(4) }
            failure("ضحك هزّاع بلطف: «كل واحد ودربه.» ومضى مع أصحابه. على الأقل لم يغضب.",
                "Hazza laughed gently. “Each to his own road.” He rode off with his band. At least he wasn't angry.") { rep("wolves", 2) }
        }
    },
)
