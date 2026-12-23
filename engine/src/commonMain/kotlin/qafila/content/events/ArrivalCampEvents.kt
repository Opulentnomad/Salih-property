package qafila.content.events

import qafila.dsl.*
import qafila.model.*

/** What greets the caravan on arrival anywhere, and what happens by the fire when resting at a camp, well or pass. */
val ARRIVAL_CAMP_EVENTS = listOf(
    // ------------------------------------------------------------------ ARRIVAL
    event("arr_coffee_welcome", Trigger.ARRIVAL) {
        title("دلّة على الجمر", "A Coffee Pot on the Coals")
        text("قبل أن تُناخ الإبل، يقبل شيخ مسنّ يحمل دلّة وفناجين: «حيّاكم الله، القهوة قبل السوالف». الرجال ينظرون إليك؛ الجلسة ستأخذ وقتًا، والسوق لن ينتظر.",
            "Before the camels have even knelt, an old man approaches with a coffee pot and cups. “Welcome! Coffee first, talk after.” Your crew look at you: sitting will take time, and the market won't wait.")
        art = "camp"
        choice("نجلس ونشرب ونسمع", "Sit, drink and listen") {
            outcome("ثلاثة فناجين وحكاية طويلة عن أسعار الموسم، وأين يشتري الناس وأين يبيعون.", "Three cups and a long tale about this season's prices — who's buying where, and who's selling.") { morale(5); rumor(null, true); repLocal(3) }
        }
        choice("نشرب فنجانًا ونعتذر بلطف", "Take one cup and politely excuse ourselves") {
            outcome("هزّ الشيخ الفنجان بأدب وابتسم. لا ربح ولا خسارة.", "The old man shook his cup with good manners and smiled. Nothing lost, nothing gained.") { morale(1) }
        }
        choice("نقدّم له بنًّا من حمولتنا", "Offer him coffee beans from our load") {
            requires(hasGood("coffee", 3))
            outcome("فرح الشيخ كأنك أهديته ذهبًا، ونادى أهل الحي ليعرفوك.", "The old man beamed as if you'd handed him gold, and called the neighbourhood to meet you.") { good("coffee", -3); repLocal(8); morale(4) }
        }
    },
    event("arr_wedding_feast", Trigger.ARRIVAL) {
        title("وليمة عرس", "A Wedding Feast")
        cond(nodeKind(NodeKind.TOWN, NodeKind.OASIS, NodeKind.CAMP))
        text("الطبول تدق والزغاريد تملأ المكان: عرس ابن شيخ الحي، والقافلة القادمة ضيفة بحكم العادة. أهل العريس يدعونكم إلى الوليمة.",
            "Drums beat and ululations fill the air: the headman's son is getting married, and by custom any arriving caravan is a guest. The groom's family invites you to the feast.")
        art = "town"
        choice("نحضر ونقدّم هدية", "Attend and bring a gift") {
            requires(gold(30))
            outcome("هديتك وُضعت أمام الناس، وأُجلستم في صدر المجلس. أكل الرجال حتى شبعوا.", "Your gift was displayed for all to see, and you were seated at the head. The crew ate their fill.") { gold(-30); food(8); morale(10); repLocal(8) }
        }
        choice("نحضر ونشارك في الفرح", "Attend and join the celebration") {
            outcome("[[رقص|رقصت]] {actor} حتى غابت الشمس، و[[صار|صارت]] حديث العرس. لا أحد ينسى ضيفًا أفرحه.", "{actor} danced until sunset and became the talk of the wedding. Nobody forgets a guest who brought joy.") { morale(8); food(5); repLocal(4) }
        }
        choice("نعتذر ونكمل أشغالنا", "Excuse ourselves and get to work") {
            outcome("اعتذرت بأدب. بعض الوجوه عبست قليلًا.", "You declined politely. A few faces fell.") { repLocal(-2) }
        }
    },
    event("arr_news_seeker", Trigger.ARRIVAL) {
        title("طالب الأخبار", "Hungry for News")
        text("صبي يركض نحوكم قبل أن تتوقفوا: «من وين جايين؟ وش الأخبار؟ أبوي يبي يعرف سعر التمر عندكم». خلفه رجال ينتظرون جوابك باهتمام.",
            "A boy runs up before you've even stopped. “Where are you from? What's the news? My father wants to know what dates cost where you've been.” Behind him, men wait keenly for your answer.")
        art = "town"
        choice("نخبرهم بصدق", "Tell them truthfully") {
            outcome("شكروك ودلّوك على تاجر أمين يشتري بسعر عادل.", "They thanked you and pointed you to an honest buyer who pays fair prices.") { repLocal(4); rumor(null, true) }
        }
        choice("نبالغ في غلاء الأسعار لنبيع أغلى", "Exaggerate prices so we can sell dear") {
            check(Skill.TRADE, 3)
            success("صدّقوك، فارتفعت الأسعار قليلًا في السوق اليوم.", "They believed you, and prices nudged up in today's market.") { priceShock(GoodCategory.STAPLE, 1.2, 4) }
            failure("كشفك تاجر عائد من الطريق نفسه. ضحك الناس، ولم تضحك أنت.", "A trader just back from the same road exposed you. People laughed — you didn't.") { repLocal(-5) }
        }
    },
    event("arr_well_dispute", Trigger.ARRIVAL) {
        title("خلاف على البئر", "A Quarrel at the Well")
        cond(nodeKind(NodeKind.WELL, NodeKind.OASIS, NodeKind.CAMP))
        text("عند البئر أسرتان تتجادلان بصوت عالٍ: من يسقي إبله أولًا؟ الحبل في يد واحدة والدلو في يد الأخرى. إبلك عطشى أيضًا.",
            "At the well two families are shouting: whose camels drink first? One holds the rope, the other the bucket. Your camels are thirsty too.")
        art = "well"
        choice("نتوسط بينهم", "Mediate between them") {
            check(Skill.LORE, 3)
            success("ذكّرتهم بعرف الآبار: الأقرب فالأقرب، والضيف بعد الأهل. سكتوا وتصافحوا.", "You reminded them of the custom of wells — nearest first, guests after kin. They fell quiet and shook hands.") { rep("sand_tribes", 5); rep("oasis_league", 3); morale(3) }
            failure("ازداد الصراخ، وانتظرتم يومًا كاملًا حتى هدأ الجميع.", "The shouting only grew, and you waited a whole day for tempers to cool.") { days(1) }
        }
        choice("ننتظر دورنا بصبر", "Wait our turn patiently") {
            outcome("انتظرتم حتى انتهوا. الصبر هنا من الأدب.", "You waited until they were done. Here, patience is manners.") { rep("sand_tribes", 2) }
        }
        choice("نسقي من قربنا ونمضي", "Water from our own skins and move on") {
            outcome("لم تتدخل في ما لا يعنيك، لكن قربك نقصت.", "You stayed out of it — but your skins are lighter.") { water(-5) }
        }
    },
    event("arr_rival_camp", Trigger.ARRIVAL) {
        title("مضارب المنافس", "The Rival's Camp")
        cond(rivalNear())
        text("خيام {rival} منصوبة عند طرف المكان، ورجاله يفرغون الأحمال. أحدهم يلوّح لك بسخرية: «تأخرتوا! اشترينا كل شي يسوى».",
            "{rival}'s tents are pitched at the edge of the place, and their men are unloading. One waves at you mockingly: “Too late! We bought up everything worth having.”")
        art = "camp"
        choice("نرسل {actor} [[يتقصى|تتقصى]] ما اشتروا", "Send {actor} to see what they bought") {
            check(Skill.LORE, 2)
            success("[[عاد|عادت]] {actor} بقائمة: نعرف الآن ما سيبيعونه وأين. معلومة ثمينة.", "{actor} came back with a list — now you know what they'll be selling, and where. Valuable.") { rumor(null, false); reveal(1) }
            failure("[[لمحه|لمحها]] رجالهم [[فطردوه|فطردوها]] بالضحك. لا ضرر، ولا فائدة.", "Their men spotted [[him|her]] and laughed [[him|her]] off. No harm, no gain.") { actorMorale(-4) }
        }
        choice("نرد التحية بأحسن منها", "Return the greeting graciously") {
            outcome("أرسلت لهم تمرًا مع سلامك. حتى المنافسة لها أصول.", "You sent dates over with your greetings. Even rivalry has its manners.") { food(-3); repLocal(3); morale(2) }
        }
        choice("نتجاهلهم", "Ignore them") {
            outcome("تجاهلتهم ومضيت إلى السوق. الكلام لا يملأ الجيوب.", "You ignored them and headed for the market. Talk doesn't fill pockets.") { }
        }
    },
    event("arr_toll_gate", Trigger.ARRIVAL) {
        title("مكس على الباب", "A Toll at the Gate")
        cond(nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.PORT))
        text("عند الباب رجل بدفتر وقلم: «المكس عن كل راحلة دينار، أمر الأعيان». خلفه حارسان يتثاءبان.",
            "At the gate sits a man with a ledger and pen. “A dinar per camel in toll, by order of the notables.” Behind him two guards yawn.")
        art = "toll"
        choice("ندفع دون جدال", "Pay without fuss") {
            outcome("دفعت، وكتب اسمك بخط جميل في دفتره.", "You paid, and he wrote your name in a handsome hand.") { gold(-6); repLocal(2) }
        }
        choice("نطلب أن نرى أمر الأعيان", "Ask to see the notables' order") {
            check(Skill.TRADE, 3)
            success("تلعثم الرجل ثم لوّح لكم بالمرور مجانًا. لم يكن هناك أمر.", "The man stammered, then waved you through for free. There was no order.") { morale(3) }
            failure("أخرج ورقة مختومة فعلًا، وضاعف المكس لإزعاجك له.", "He produced a sealed paper after all — and doubled the toll for your trouble.") { gold(-12) }
        }
        choice("نستظهر بخطاب تعريف", "Show a letter of introduction") {
            requires(item("letter_of_introduction"))
            outcome("قرأ الخطاب وانحنى: «أهلًا بضيوف الأعيان». لا مكس.", "He read the letter and bowed. “Welcome, guests of the notables.” No toll.") { repLocal(3) }
        }
    },
    event("arr_sick_child", Trigger.ARRIVAL) {
        title("طفل محموم", "A Feverish Child")
        text("امرأة تقترب مسرعة: ابنها محموم منذ يومين، والمداوية في سفر. «سمعنا أن القوافل تحمل الدواء». الطفل ساكن في حضن أخته.",
            "A woman hurries over: her son has had a fever for two days and the healer is away. “We heard caravans carry medicine.” The child lies limp in his sister's arms.")
        art = "town"
        choice("يعالجه المداوي", "Have our healer treat him") {
            requires(role(Role.HEALER))
            outcome("[[بات|باتت]] {actor} [[ليلته|ليلتها]] عند الطفل. في الصباح انكسرت الحمى، وجاءت الأم بخبز وسمن.", "{actor} spent the night by the boy. By morning the fever broke, and the mother came with bread and ghee.") { food(6); repLocal(10); morale(6) }
        }
        choice("نعطيها أعشابًا من حمولتنا", "Give her herbs from our cargo") {
            requires(hasGood("herbs", 2))
            outcome("أخذت الأعشاب وعيناها تلمعان بالدموع والدعاء.", "She took the herbs with tears and blessings in her eyes.") { good("herbs", -2); repLocal(7); morale(4) }
        }
        choice("ندلّها على أقرب مداوٍ", "Direct her to the nearest healer") {
            outcome("وصفت لها الطريق. أومأت بحزن وانصرفت مسرعة.", "You described the way. She nodded sadly and hurried off.") { morale(-2) }
        }
    },
    event("arr_storyteller", Trigger.ARRIVAL) {
        title("حكواتي السوق", "The Market Storyteller")
        cond(nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.GREAT_MARKET, NodeKind.KHAN))
        text("في ساحة المكان حكواتي يحكي عن قافلة ضلّت في النفود ونجت بذكاء دليلها. يتوقف فجأة ويشير إليكم: «وهذه قافلة جديدة! عندكم حكاية؟»",
            "In the square a storyteller tells of a caravan lost in the dunes and saved by its guide's wits. He stops suddenly and points at you: “And here's a new caravan! Got a story for us?”")
        art = "market"
        choice("[[يحكي|تحكي]] {actor} حكايتنا", "{actor} tells our tale") {
            check(Skill.LORE, 2)
            success("صفّق الجمع، ودفع بعضهم قطعًا فضية. صار اسم قافلتك على الألسن.", "The crowd applauded and a few tossed silver. Your caravan's name is on every tongue.") { gold(25); repLocal(5); morale(5) }
            failure("[[تلعثم|تلعثمت]] {actor} [[ونسي|ونسيت]] النهاية. ضحك الناس بلطف.", "{actor} stumbled and forgot the ending. The crowd laughed kindly.") { actorMorale(-5) }
        }
        choice("نستمع ونمضي", "Listen and move on") {
            outcome("حكاية جميلة ذكّرت الرجال بأن الطريق يُعبر بالعقل قبل الأقدام.", "A fine tale that reminded the crew that roads are crossed with wits before feet.") { morale(3) }
        }
    },
    event("arr_spoiled_cargo", Trigger.ARRIVAL) {
        title("حمولة تالفة", "Spoiled Goods")
        cond(cargoAtLeast(10))
        text("عند فك الأحمال تكتشف أن أحد الأكياس تبلل بماء القربة المثقوبة. رائحة العفن خفيفة لكنها موجودة.",
            "Unloading, you find a sack soaked by a leaking waterskin. The smell of mould is faint, but it's there.")
        art = "camp"
        choice("نفرز الصالح ونرمي الباقي", "Sort the good from the bad and toss the rest") {
            outcome("خسرت قليلًا لكن سمعتك بقيت نظيفة.", "You lost a little, but your reputation stayed clean.") { loseCargoPct(4); repLocal(1) }
        }
        choice("نجففه في الشمس ونبيعه كله", "Sun-dry it and sell the lot") {
            check(Skill.PROVISION, 3)
            success("[[جففه|جففته]] {actor} بمهارة، ولم يلحظ أحد شيئًا.", "{actor} dried it so skilfully that nobody noticed a thing.") { }
            failure("اشتكى المشتري وعاد بالبضاعة، وانتشر الكلام.", "The buyer complained and brought the goods back — and word got round.") { loseCargoPct(6); repLocal(-4) }
        }
    },
    event("arr_letter_waiting", Trigger.ARRIVAL) {
        title("رسالة في انتظارك", "A Letter Waiting")
        cond(minDay(15), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.KHAN, NodeKind.PORT))
        text("صاحب الخان يسلّمك رسالة تركها تاجر عابر: «إلى صاحب القافلة: عندي عمل لمن يُؤتمن». مع الرسالة ختم من شمع أحمر.",
            "The innkeeper hands you a letter left by a passing merchant: “To the caravan master: I have work for someone trustworthy.” It bears a red wax seal.")
        art = "town"
        choice("نقبل العمل", "Take the work") {
            outcome("في الرسالة عقد واضح الشروط. عمل جديد ينتظرك.", "Inside is a contract with clear terms. New work awaits.") { offerContract("letter_run") }
        }
        choice("نحتفظ بها لوقت آخر", "Keep it for later") {
            outcome("طويت الرسالة في جيبك. الفرص لا تنتظر طويلًا.", "You folded the letter into your pocket. Opportunities don't wait long.") { }
        }
    },
    event("arr_beggar_poet", Trigger.ARRIVAL) {
        title("شاعر معدم", "A Penniless Poet")
        text("رجل بثوب رثّ وعينين لامعتين يقف أمام قافلتك وينشد بيتين في مدح «الإبل التي تحمل الدنيا على ظهورها». ثم يمد يده بخجل.",
            "A man in a threadbare robe with bright eyes stands before your caravan and recites two lines praising “camels that carry the world on their backs.” Then, shyly, he holds out his hand.")
        art = "town"
        choice("نكرمه بالمال", "Reward him with coin") {
            outcome("أخذ الدنانير وزاد ثلاثة أبيات فيك. الرجال يرددونها طوال الطريق.", "He took the dinars and added three verses about you. The crew hummed them all the way.") { gold(-10); morale(6) }
        }
        choice("نطعمه ونسمع منه", "Feed him and hear more") {
            outcome("أكل وأنشد حتى الليل، وأخبركم عن سوق تُباع فيه القصائد بالذهب.", "He ate and recited until nightfall, and told you of a market where poems sell for gold.") { food(-3); morale(4); rep("scribes", 3) }
        }
        choice("نعتذر", "Apologise and pass") {
            outcome("انحنى بكرامة وابتعد. لم يقل شيئًا، لكن البيتين ظلا في رأسك.", "He bowed with dignity and walked away. He said nothing, but his two lines stayed in your head.") { }
        }
    },
    event("arr_market_day", Trigger.ARRIVAL) {
        title("يوم السوق", "Market Day")
        cond(nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.GREAT_MARKET))
        text("وصلتم في يوم السوق الأسبوعي: القرى المجاورة جاءت بكل ما عندها، والزحام شديد. فرصة للبيع، لكن الأسعار ستتأرجح.",
            "You've arrived on the weekly market day: the nearby villages have brought everything they have, and the crowds are thick. A chance to sell — but prices will swing.")
        art = "market"
        choice("نبيع قبل أن يمتلئ السوق", "Sell early before the market fills") {
            outcome("بعت مبكرًا بأسعار طيبة قبل أن تغرق البضائع السوق.", "You sold early at good prices before the goods flooded in.") { priceShock(GoodCategory.STAPLE, 1.15, 2); priceShock(GoodCategory.SPICE, 1.15, 2) }
        }
        choice("ننتظر نهاية اليوم لنشتري رخيصًا", "Wait for the end of the day to buy cheap") {
            outcome("مع المغيب أراد القرويون العودة خفافًا، فهبطت الأسعار.", "At sunset the villagers wanted to head home light, and prices dropped.") { priceShock(GoodCategory.STAPLE, 0.8, 2); priceShock(GoodCategory.CRAFT, 0.85, 2) }
        }
    },
    event("arr_lost_camel_found", Trigger.ARRIVAL) {
        title("ناقة شاردة", "A Stray Camel")
        text("ناقة بلا راعٍ ترعى قرب المكان، على رقبتها وسم قبيلة بعيدة. أهل المكان يقولون إنها هنا منذ أيام ولا أحد يعرف صاحبها.",
            "A camel with no herder grazes near the settlement, a distant tribe's brand on her neck. Locals say she's been here for days and no one knows her owner.")
        art = "camp"
        choice("نأخذها ونسأل عن صاحبها في الطريق", "Take her and ask after the owner along the way") {
            outcome("انضمت الناقة إلى قافلتك. ستعيدها إن صادفت أهلها.", "The camel joined your caravan. You'll return her if you meet her people.") { camels(1, "baladi"); flag("stray_camel") }
        }
        choice("نتركها لأهل المكان", "Leave her to the locals") {
            outcome("قال أهل المكان إنهم سيرعونها حتى يجيء صاحبها. شكروا أمانتك.", "The locals said they'd tend her until her owner came, and thanked you for your honesty.") { repLocal(3) }
        }
    },
    event("arr_ex_crew_greets", Trigger.ARRIVAL) {
        title("وجه مألوف", "A Familiar Face")
        cond(minDay(25))
        text("جمّال عمل معك في موسم مضى يركض نحوك فاتحًا ذراعيه: «يا مرحبا! ما توقعت أشوفك هنا». يدعوك إلى بيته ويعرض المساعدة.",
            "A cameleer who worked with you in a past season runs up with open arms. “Well, look who it is! Never thought I'd see you here.” He invites you home and offers to help.")
        art = "camp"
        choice("نقبل الضيافة", "Accept his hospitality") {
            outcome("عشاء دافئ وحديث عن الأيام الخوالي، وفي الصباح فحص إبلك بنفسه.", "A warm dinner and talk of old days — and in the morning he checked your camels himself.") { camelHealth(15); morale(6); rep("cameleers", 3) }
        }
        choice("نطلب منه نصيحة عن الطريق", "Ask his advice about the road") {
            outcome("رسم لك بعود على الرمل دروبًا لا يعرفها إلا أهلها.", "With a stick in the sand he drew roads only locals know.") { reveal(3) }
        }
    },
    event("arr_scales_cheat", Trigger.ARRIVAL) {
        title("ميزان مغشوش", "Crooked Scales")
        cond(nodeKind(NodeKind.TOWN, NodeKind.PORT, NodeKind.KHAN, NodeKind.OASIS))
        text("التاجر الذي يستقبل القوافل هنا يزن بضاعتك بميزانه، ويعلن وزنًا أقل مما تعرف. {actor} [[يميل|تميل]] إليك [[هامسًا|هامسةً]]: «الميزان فيه شي».",
            "The merchant who receives caravans here weighs your goods on his scales and announces less than you know you carry. {actor} leans in and whispers, “Something's off with that scale.”")
        art = "market"
        choice("نزن بميزاننا أمام الناس", "Weigh on our own scales in public") {
            requires(item("merchant_scales"))
            outcome("ظهر الفرق أمام الجميع. اعتذر التاجر بوجه أحمر، وعرف السوق أنك لا تُخدع.", "The difference showed in front of everyone. The merchant apologised, red-faced, and the market learned you're no easy mark.") { repLocal(6); rep("great_market", 2) }
        }
        choice("نفضحه أمام السوق", "Call him out before the market") {
            check(Skill.TRADE, 3)
            success("تجمع التجار، وثبت الغش. غُرّم التاجر، وأُعطيت تعويضًا.", "Traders gathered and the cheating was proven. He was fined, and you were compensated.") { gold(30); repLocal(4) }
            failure("لم تستطع إثبات شيء، وصرت في عينه عدوًّا.", "You couldn't prove a thing, and now he sees you as an enemy.") { repLocal(-4) }
        }
        choice("نتجاهل ونبيع في مكان آخر", "Let it go and sell elsewhere") {
            outcome("قررت ألا تتعامل معه. في السوق تجار غيره.", "You decided not to deal with him. There are other traders in the market.") { }
        }
    },
    event("arr_festival_lanterns", Trigger.ARRIVAL) {
        title("ليلة الفوانيس", "Night of Lanterns")
        cond(season(SeasonPhase.WINTER, SeasonPhase.SPRING), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.OASIS))
        text("الليلة مهرجان الحصاد: فوانيس معلقة بين النخيل، وأطفال يركضون بالحلوى، وباعة ينادون. الأسواق مزدحمة والقلوب مفتوحة.",
            "Tonight is the harvest festival: lanterns strung between the palms, children racing about with sweets, hawkers calling out. Markets are packed and hearts are open.")
        art = "town"
        choice("نحتفل مع الناس", "Celebrate with the townsfolk") {
            outcome("ليلة لا تُنسى. نسي الرجال تعب الطريق.", "An unforgettable night. The crew forgot the road's weariness.") { morale(12); gold(-8) }
        }
        choice("ننصب بسطة ونبيع الحلوى والطيب", "Set up a stall selling sweets and scents") {
            requires(anyOf(hasCategory(GoodCategory.AROMATIC, 3), hasGood("honey", 3), hasGood("dates", 10)))
            outcome("بعت كل ما عرضته بسعر المهرجان.", "You sold everything you laid out at festival prices.") { gold(60); goodCat(GoodCategory.AROMATIC, -3); morale(4) }
        }
    },
    // ------------------------------------------------------------------ CAMP
    event("camp_singing_dunes", Trigger.CAMP) {
        title("سمر تحت النجوم", "Stories Under the Stars")
        text("النار تطقطق والنجوم كثيفة كالملح المنثور. [[يبدأ|تبدأ]] {actor} حكاية عن [[جده|جدها]] الذي باع ناقة لملك ثم اشتراها منه بضعف الثمن.",
            "The fire crackles and the stars are thick as scattered salt. {actor} begins a tale about a grandfather who sold a camel to a king, then bought it back from him at double the price.")
        art = "night"
        choice("نسهر حتى آخر الحكاية", "Stay up for the whole tale") {
            outcome("ضحك الرجال حتى دمعت عيونهم. في الصباح نهضوا متأخرين لكن بقلوب خفيفة.", "The crew laughed till they cried. They rose late in the morning, but with light hearts.") { morale(8) }
        }
        choice("ننام مبكرًا استعدادًا للطريق", "Sleep early for the road") {
            outcome("نمتم مبكرًا. الإبل ارتاحت أكثر من الرجال.", "You turned in early. The camels rested better than the crew.") { camelHealth(5) }
        }
    },
    event("camp_calf_born", Trigger.CAMP) {
        title("حُوار جديد", "A Calf Is Born")
        cond(camelsAtLeast(3))
        text("في منتصف الليل [[يوقظك|توقظك]] {actor}: إحدى النياق تلد! الولادة متعسرة قليلًا والجميع متحلقون بالفوانيس.",
            "At midnight {actor} wakes you: one of the she-camels is giving birth! It's a difficult labour, and everyone has gathered round with lanterns.")
        art = "camp"
        choice("يساعد الجمّال في الولادة", "Let the cameleer help the birth") {
            requires(role(Role.CAMELEER))
            outcome("بيدين خبيرتين [[ساعد|ساعدت]] {actor} الحُوار على الخروج. وقف الصغير يترنح والرجال يهللون.", "With expert hands {actor} eased the calf out. The little one stood wobbling while the crew cheered.") { morale(10); camelHealth(5); counter("calves", 1) }
        }
        choice("نساعد بما نعرف", "Help as best we can") {
            check(Skill.ANIMALS, 3)
            success("نجحت الولادة. حُوار صغير يتبع أمه كظلها.", "The birth went well. A little calf now follows its mother like a shadow.") { morale(8); counter("calves", 1) }
            failure("تعبت الناقة كثيرًا ونجا الحوار بصعوبة. الأم تحتاج راحة.", "The mother suffered badly and the calf barely survived. She needs rest.") { camelHealth(-10); morale(2) }
        }
    },
    event("camp_night_visitor", Trigger.CAMP) {
        title("زائر الليل", "A Visitor in the Night")
        text("ظلّ يقترب من النار: رجل وحيد على جمل هزيل، يطلب الإذن بالجلوس. «أنا من أهل هذي الديار، والليل بارد».",
            "A shadow approaches the fire: a lone man on a thin camel, asking permission to sit. “I'm from these parts, and the night is cold.”")
        art = "night"
        choice("نرحب به ونطعمه", "Welcome him and share food") {
            outcome("أكل وشرب، ثم أخبرك عن طريق أقصر وبئر لا يعرفها الغرباء. واختفى قبل الفجر.", "He ate and drank, then told you of a shorter road and a well strangers don't know. He was gone before dawn.") { food(-3); reveal(2); rep("sand_tribes", 3) }
        }
        choice("نرحب به ونراقبه", "Welcome him, but keep watch") {
            requires(role(Role.GUARD))
            outcome("[[سهر|سهرت]] {actor} قربه طوال الليل. كان ضيفًا مهذبًا، وشكر حذرك عند الفجر.", "{actor} sat up near him all night. He was a courteous guest, and thanked you for your caution at dawn.") { food(-2); morale(2) }
        }
        choice("نعتذر عن استقباله", "Turn him away") {
            outcome("ابتعد في الظلام دون كلمة. الرجال لم يرتاحوا لما فعلت.", "He rode off into the dark without a word. The crew didn't like what you'd done.") { morale(-5) }
        }
    },
    event("camp_star_lesson", Trigger.CAMP) {
        title("درس النجوم", "A Lesson in Stars")
        actor = Role.GUIDE
        text("[[يمد|تمد]] {actor} [[ذراعه|ذراعها]] نحو السماء: «هذا سهيل، إذا طلع برد الليل. وهذي الثريا، إذا غابت اشتد القيظ». الشباب يحدقون بشغف.",
            "{actor} stretches an arm to the sky. “That's Suhail — when it rises, the nights turn cool. And that's the Pleiades — when they set, the summer heat bites.” The young ones stare, rapt.")
        art = "night"
        choice("نتعلم معهم", "Learn alongside them") {
            outcome("سهرتم تتعلمون. صار الرجال يعرفون الاتجاه حتى في ليلة بلا دليل.", "You stayed up learning. Now the crew can find their way even on a night without a guide.") { morale(4); actorSkill(Skill.NAVIGATION, 1) }
        }
        choice("ننام، فالطريق طويل", "Sleep — the road is long") {
            outcome("نمت على [[صوته وهو يعدّ|صوتها وهي تعدّ]] النجوم.", "You fell asleep to the sound of [[him|her]] counting stars.") { camelHealth(3) }
        }
    },
    event("camp_scorpion", Trigger.CAMP) {
        title("عقرب في الحذاء", "A Scorpion in the Sandal")
        text("صرخة في الصباح: {actor} [[لُدغ|لُدغت]] من عقرب اختبأ في [[نعله|نعلها]]. الإصبع يتورم بسرعة والوجه يشحب.",
            "A cry at dawn: {actor} has been stung by a scorpion hiding in a sandal. The toe is swelling fast and the face has gone pale.")
        art = "camp"
        choice("يعالجه المداوي", "Have the healer treat it") {
            requires(role(Role.HEALER))
            outcome("رُبطت الساق وسُقي [[المصاب|المصابة]] منقوعًا مرًّا. بعد ساعات عاد اللون إلى [[وجهه|وجهها]].", "The healer bound the leg and gave a bitter brew. After a few hours the colour returned.") { actorHealth(-5) }
        }
        choice("نعالجه بما عندنا من أعشاب", "Treat it with herbs we carry") {
            requires(hasGood("herbs", 1))
            outcome("خفّت الحمى بالأعشاب. يومان [[ويعود كما كان|وتعود كما كانت]].", "The herbs eased the fever. Two days and [[he'll be himself|she'll be herself]] again.") { good("herbs", -1); actorHealth(-10) }
        }
        choice("نصبر وننتظر", "Wait it out") {
            check(Skill.MEDICINE, 2)
            success("كانت لدغة خفيفة. [[تعافى|تعافت]] بعد يوم من الراحة.", "It was a mild sting. A day's rest and [[he|she]] recovered.") { days(1) }
            failure("ارتفعت الحمى. [[سيحتاج أيامًا ليقف على قدميه|ستحتاج أيامًا لتقف على قدميها]].", "The fever climbed. It'll be days before [[he's on his|she's on her]] feet.") { injure(5) }
        }
    },
    event("camp_rain_night", Trigger.CAMP) {
        title("مطر في الليل", "Rain in the Night")
        cond(season(SeasonPhase.WASM, SeasonPhase.WINTER))
        text("في آخر الليل يهطل مطر غزير. الرجال يركضون لتغطية الأحمال، وآخرون يمدون القرب والأواني لجمع الماء.",
            "Late in the night heavy rain pours down. Some of the crew race to cover the loads; others hold out skins and pots to catch the water.")
        art = "camp"
        choice("نجمع الماء أولًا", "Collect water first") {
            outcome("امتلأت القرب ماءً عذبًا، لكن بعض البضاعة تبللت.", "The skins filled with sweet water — but some goods got soaked.") { water(15); loseCargoPct(3) }
        }
        choice("نحمي الأحمال أولًا", "Protect the loads first") {
            outcome("نجت البضاعة كلها، وجمعتم قليلًا من الماء بعد ذلك.", "All the goods were saved, and you caught a little water afterwards.") { water(5) }
        }
        choice("الخيمة تكفي الجميع", "The tent shelters everyone") {
            requires(item("black_tent"))
            outcome("بيت الشعر حمى الرجال والأحمال، وجمعتم الماء بهدوء.", "The black tent sheltered crew and cargo alike, and you collected water at leisure.") { water(15); morale(4) }
        }
    },
    event("camp_hunt_offer", Trigger.CAMP) {
        title("الصيد عند الفجر", "A Dawn Hunt")
        text("آثار حبارى طازجة قرب المخيم، والفجر لم يطلع بعد. الصيد يعني لحمًا طازجًا، لكنه يعني نصف يوم بعيدًا عن الطريق.",
            "Fresh bustard tracks near camp, and dawn hasn't broken yet. A hunt means fresh meat — but half a day away from the road.")
        art = "dunes"
        choice("نطلق الصقر", "Fly the falcon") {
            requires(item("falcon"))
            outcome("حلّق الصقر وعاد بصيد وفير قبل أن ترتفع الشمس.", "The falcon soared and returned with a fine catch before the sun was high.") { food(12); morale(6) }
        }
        choice("نطلق السلوقي", "Loose the saluki") {
            requires(item("saluki"))
            outcome("ركض السلوقي كالريح وعاد بأرنبين.", "The saluki ran like the wind and came back with two hares.") { food(8); morale(4) }
        }
        choice("نتبع الأثر مشيًا", "Follow the tracks on foot") {
            check(Skill.PROVISION, 3)
            success("صبر وحيلة، ثم صيد طيب.", "Patience, cunning, and then a good catch.") { food(8); days(1) }
            failure("ضاع الأثر بين الحصى، وضاع اليوم معه.", "The trail vanished among the pebbles, and the day with it.") { days(1) }
        }
        choice("الطريق أهم", "The road matters more") {
            outcome("تركت الحبارى لشأنها وحمّلت الإبل.", "You left the bustard in peace and loaded the camels.") { }
        }
    },
    event("camp_quarrel", Trigger.CAMP) {
        title("شجار حول النار", "A Quarrel by the Fire")
        cond(crewAtLeast(3))
        text("علت الأصوات حول النار: {actor} [[يتهم|تتهم]] أحد الرجال بأنه أكل [[حصته|حصتها]] من التمر. الأيدي تقترب من بعضها والجميع ينظر إليك.",
            "Voices rise around the fire: {actor} accuses one of the crew of eating [[his|her]] share of the dates. Hands are getting close to collars, and everyone looks at you.")
        art = "night"
        choice("نحكم بالعدل", "Judge fairly") {
            check(Skill.LORE, 2)
            success("سمعت الطرفين وحكمت بتمرتين تعويضًا. ضحك الاثنان وتصافحا.", "You heard both sides and ruled two dates in compensation. They both laughed and shook hands.") { morale(5) }
            failure("حكمك لم يرضِ أحدًا. نام الرجال غاضبين.", "Your ruling pleased no one. The crew slept angry.") { morale(-6) }
        }
        choice("نوزع حصة إضافية للجميع", "Hand out an extra ration to everyone") {
            outcome("التمر يحل ما لا تحله الكلمات. هدأت النفوس.", "Dates solve what words can't. Tempers cooled.") { food(-5); morale(4) }
        }
        choice("نتركهم يحلونها بأنفسهم", "Let them settle it themselves") {
            outcome("تصالحا في الصباح، لكن الجو بقي ثقيلًا يومين.", "They made up by morning, but the mood stayed heavy for two days.") { morale(-3) }
        }
    },
    event("camp_mirage_morning", Trigger.CAMP) {
        title("بحيرة الصباح", "The Morning Lake")
        cond(biome(Biome.SAND, Biome.GRAVEL, Biome.SABKHA))
        text("مع شروق الشمس تظهر على الأفق بحيرة زرقاء تتلألأ. الرجال الجدد يصيحون فرحًا، والقدامى يبتسمون.",
            "As the sun rises a shimmering blue lake appears on the horizon. The new hands shout for joy; the old hands just smile.")
        art = "dunes"
        choice("نشرح لهم السراب", "Explain the mirage to them") {
            outcome("[[شرح|شرحت]] {actor} كيف يكذب الحر على العيون. تعلم الشباب درسًا لن ينسوه.", "{actor} explained how heat lies to the eyes. The young ones learned a lesson they won't forget.") { morale(2) }
        }
        choice("نتركهم يكتشفون بأنفسهم", "Let them find out for themselves") {
            outcome("ركض اثنان نحو البحيرة وعادا بعد ساعة عطشانين خجولين. ضحك الجميع.", "Two ran for the lake and came back an hour later, thirsty and sheepish. Everyone laughed.") { water(-2); morale(4) }
        }
    },
    event("camp_mending_day", Trigger.CAMP) {
        title("يوم الإصلاح", "A Day for Mending")
        text("الرحال مهترئة، والقرب تحتاج خياطة، وحوافر الإبل متعبة. {actor} [[يقترح|تقترح]] أن تقضوا اليوم في الإصلاح قبل أن يكبر العطب.",
            "The saddles are fraying, the waterskins need stitching, and the camels' feet are sore. {actor} suggests spending the day on repairs before small damage becomes big trouble.")
        art = "camp"
        choice("نصلح كل شيء", "Fix everything") {
            outcome("يوم كامل من الخياطة والدهن والعناية. القافلة كأنها جديدة.", "A full day of stitching, greasing and tending. The caravan feels new.") { days(1); camelHealth(15); morale(3) }
        }
        choice("نصلح الضروري فقط", "Just the essentials") {
            outcome("نصف يوم يكفي للأهم.", "Half a day covers the worst of it.") { camelHealth(6) }
        }
    },
    event("camp_cold_night", Trigger.CAMP) {
        title("ليلة قارسة", "A Bitter Night")
        cond(season(SeasonPhase.WINTER))
        text("البرد ينخر العظام والحطب قليل. الرجال يرتجفون حول جمر يحتضر، والإبل متلاصقة طلبًا للدفء.",
            "The cold gnaws at the bones and firewood is scarce. The crew shiver around dying embers, and the camels huddle together for warmth.")
        art = "night"
        choice("نلفّ الرجال بصوف من الحمولة", "Wrap the crew in wool from the cargo") {
            requires(hasCategory(GoodCategory.TEXTILE, 2))
            outcome("لففتم الرجال بالصوف ونمتم دافئين.", "You wrapped the crew in wool and everyone slept warm.") { goodCat(GoodCategory.TEXTILE, -2); morale(5) }
        }
        choice("نتكدس حول النار ونتحمل", "Huddle by the fire and endure") {
            outcome("ليلة طويلة. في الصباح سعال وعيون حمراء.", "A long night. Morning brought coughs and red eyes.") { health(-5); morale(-4) }
        }
        choice("الخيمة تحمينا", "The tent protects us") {
            requires(item("black_tent"))
            outcome("بيت الشعر حبس الدفء. نام الجميع كأطفال.", "The black tent held the warmth in. Everyone slept like children.") { morale(4) }
        }
    },
    event("camp_trader_at_well", Trigger.CAMP) {
        title("تاجر عند البئر", "A Trader at the Well")
        cond(nodeKind(NodeKind.WELL, NodeKind.PASS, NodeKind.RUINS))
        text("تاجر متجول ينيخ جمله قرب مخيمكم. معه بضاعة قليلة ورغبة كبيرة في المقايضة: «عندي ملح، وعندكم إيش؟»",
            "A wandering trader kneels his camel near your camp. He has little to sell and a great appetite for barter. “I've got salt — what have you got?”")
        art = "well"
        choice("نقايض تمرًا بملح", "Swap dates for salt") {
            requires(hasGood("dates", 10))
            outcome("مقايضة عادلة على ضوء النار.", "A fair swap by firelight.") { good("dates", -10); good("salt", 12) }
        }
        choice("نشتري منه ما يكفي للطريق", "Buy enough for the road") {
            outcome("اشتريت منه مؤونة وماء بسعر معقول.", "You bought provisions and water at a reasonable price.") { gold(-15); food(8); water(6) }
        }
        choice("نتبادل الأخبار فقط", "Just trade news") {
            outcome("لا بيع ولا شراء، لكن خبرًا مفيدًا عن الأسعار.", "No buying or selling — but useful news about prices.") { rumor(null, true) }
        }
    },
    event("camp_dew_harvest", Trigger.CAMP) {
        title("حصاد الندى", "Harvesting the Dew")
        cond(biome(Biome.SAND, Biome.GRAVEL, Biome.HARRAH, Biome.SABKHA), season(SeasonPhase.WASM, SeasonPhase.WINTER, SeasonPhase.SPRING))
        text("قبل الفجر يغطي الندى الأحجار الملساء وجلود السروج. يعرف أهل البادية كيف يجمعونه قطرة قطرة بقطع القماش، لكنه عمل بطيء والإبل تنتظر.",
            "Before dawn, dew beads on the smooth stones and saddle leathers. Desert folk know how to gather it drop by drop with strips of cloth — but it's slow work, and the camels are waiting.")
        art = "dunes"
        choice("نفرش القماش ونجمع الندى", "Spread cloths and gather the dew") {
            check(Skill.PROVISION, 2)
            success("مع طلوع الشمس امتلأت قربة كاملة. ماء عذب من السماء مباشرة.", "By sunrise a whole skin was full — sweet water straight from the sky.") { water(8) }
            failure("جفّ الندى قبل أن تجمعوا إلا القليل. على الأقل تعلّم الرجال الطريقة.", "The dew burned off before you'd gathered much. At least the crew learned how.") { water(2) }
        }
        choice("نحمّل ونمشي في برودة الفجر", "Load up and walk in the cool of dawn") {
            outcome("مشيتم في البرودة، فشربت الإبل أقل.", "You walked in the cool, and the camels drank less.") { camelHealth(3) }
        }
    },
    event("camp_goat_kid", Trigger.CAMP) {
        title("جدي ضائع", "A Lost Kid Goat")
        text("جدي صغير يتسلل إلى المخيم ويبدأ بمضغ طرف خيمتكم بكل ثقة. من بعيد تسمعون نداء راعية تبحث عن شيء.",
            "A little kid goat wanders into camp and starts chewing the edge of your tent with total confidence. Far off, you hear a shepherdess calling for something.")
        art = "camp"
        choice("نعيده إلى صاحبته", "Return it to its owner") {
            outcome("فرحت الراعية الصغيرة وأهدتكم لبنًا طازجًا وخبزًا من تنّور أمها.", "The young shepherdess was overjoyed and gave you fresh milk and bread from her mother's oven.") { food(5); morale(4); rep("sand_tribes", 3) }
        }
        choice("نتركه يأكل ونضحك", "Let it munch and enjoy the show") {
            outcome("ضحك الرجال حتى جاءت الراعية وسحبته من أذنه. ثقب صغير في الخيمة، وضحكة كبيرة.", "The crew laughed until the shepherdess arrived and hauled it off by the ear. A small hole in the tent, a big laugh.") { morale(6) }
        }
    },
    event("camp_poetry_contest", Trigger.CAMP) {
        title("مساجلة شعرية", "A Duel of Verses")
        cond(crewAtLeast(2))
        text("بعد العشاء يتحدى أحد الرجال الجميع: «من يرد على بيتي هذا ببيت من وزنه وقافيته؟» وينشد بيتًا عن ناقة تسبق الريح. الأعين تلمع.",
            "After supper one of the crew throws down a challenge: “Who can answer my verse with one of the same metre and rhyme?” He recites a line about a camel that outruns the wind. Eyes glitter.")
        art = "night"
        choice("نشارك في المساجلة", "Join the duel") {
            check(Skill.LORE, 3)
            success("رددت ببيت أضحك الجميع وأفحم المتحدي. صار المخيم كله يردده.", "You answered with a verse that set everyone laughing and silenced the challenger. The whole camp was repeating it.") { morale(10) }
            failure("خانتك القافية، فضحكوا عليك بمحبة. سهرة جميلة رغم ذلك.", "The rhyme deserted you and they laughed at you fondly. A lovely evening all the same.") { morale(5) }
        }
        choice("نستمع ونحكم بين الشعراء", "Listen and judge between the poets") {
            outcome("سهرتم حتى منتصف الليل، وحكمت للجميع بالتعادل كي ينام كل واحد راضيًا.", "You stayed up till midnight and declared a draw so everyone would sleep happy.") { morale(6) }
        }
    },
    event("arr_shared_cistern", Trigger.ARRIVAL) {
        title("صهريج واحد لقافلتين", "One Cistern, Two Caravans")
        cond(rivalNear(), nodeKind(NodeKind.WELL, NodeKind.KHAN, NodeKind.OASIS, NodeKind.CAMP))
        text("وصلت قافلة {rival} إلى الصهريج في اللحظة نفسها. الماء لا يكفي الجميع على عجل، ووكيلهم ينظر إليك مترددًا بين الخصومة والعقل.",
            "{rival}'s caravan reaches the cistern at the very same moment. There isn't enough water for everyone in a hurry, and their steward eyes you, torn between rivalry and good sense.")
        art = "well"
        choice("نقترح أن نسقي بالتناوب", "Propose taking turns") {
            outcome("ابتسم الوكيل وقبل. سقى الجميع، وتبادلتم أخبار الطريق كالجيران.", "The steward smiled and agreed. Everyone drank, and you swapped road news like neighbours.") { rumor(null, true); morale(3) }
        }
        choice("نسبقهم إلى الحبل", "Get to the rope first") {
            check(Skill.ANIMALS, 3)
            success("سقيتم إبلكم أولًا وملأتم القرب قبل أن يفيقوا.", "You watered your camels and filled your skins before they'd gathered their wits.") { water(10); camelHealth(5) }
            failure("تدافع الجمّالون، فانقلب دلو وضاع ماء كثير. لا أحد ربح.", "Cameleers jostled, a bucket overturned, and much water was lost. Nobody won.") { water(-3); morale(-3) }
        }
        choice("ندعهم يسقون أولًا", "Let them drink first") {
            outcome("تأخرتم قليلًا، لكن رجال {rival} تحدثوا عن كرمك في كل سوق.", "You were delayed a little, but {rival}'s people spoke of your generosity in every market.") { repLocal(4); rep("cameleers", 2) }
        }
    },
)
