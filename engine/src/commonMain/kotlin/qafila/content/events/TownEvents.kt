package qafila.content.events

import qafila.content.EventDef
import qafila.dsl.*
import qafila.model.*

/**
 * Town, arrival and camp life: 22 TOWN, 16 ARRIVAL, 12 CAMP and 6 CHAIN events.
 *
 * Storylines (flag + chain):
 *  - The Pearl Share:      town_pearl_share -> chain_town_pearl_word -> chain_town_pearl_haul
 *  - The Stargazer's Book: camp_stargazer -> chain_town_manuscript_offer -> chain_town_manuscript_copied
 *  - The Well Truce:       arr_well_quarrel -> chain_town_truce_feast
 *  - The Rival's Wager:    town_rival_wager -> chain_town_wager_reckoning
 *
 * Writing notes: rival names include women and houses, so Arabic text refers to «قافلة {rival}», «رجال {rival}»
 * or «وكيل {rival}» (the rival's steward), never to the rival with a gendered verb. {actor} is likewise only used
 * in gender-neutral constructions. Chain events can fire on the road or at a stop, so they arrive by messenger.
 */
val TOWN_EVENTS: List<EventDef> = listOf(
    // ======================================================================================= TOWN (22)
    event("town_coffeehouse_gossip", Trigger.TOWN) {
        title("حديث المقهى", "Coffeehouse Talk")
        text("في مقهى {node} تدور الدلال على المجالس، والحديث يدور أسرع منها. تاجر عجوز يقسم أن أسعار الطيوب ستقفز قبل آخر الشهر، وجاره يضحك: «يا شيخ، قلتها العام الماضي وخسّرتنا!». وصبي المقهى يلمّح، وهو يصب لك الفنجان، إلى أن من يدفع ثمن الجولة القادمة يسمع ما لا يُقال بصوت عالٍ.",
            "In the coffeehouse of {node} the pots go round the benches, and the gossip goes round faster. An old trader swears aromatics will jump before the month is out; his neighbour laughs: “You said that last year, old man, and it cost us a fortune!” The serving boy, topping up your cup, hints that whoever pays for the next round gets to hear what nobody says out loud.")
        once = false
        weight = 8.0
        art = "market"
        choice("ندفع ثمن الجولة ونصغي", "Buy the round and listen") {
            requires(gold(12))
            outcome("امتلأت الفناجين وانحلّت الألسن، وخرجت بخبر عن الأسعار يبدو صادقًا هذه المرة.", "Cups filled and tongues loosened, and you came away with price news that sounds genuine for once.") { gold(-12); rumor() }
        }
        choice("نبادل الأخبار بالأخبار", "Trade news for news") {
            check(Skill.TRADE, 3)
            success("أعجبتهم حكاياتك عن الدروب فردّوا الجميل بما يعرفون. صار لك في هذا المقهى أصدقاء.", "Your road stories went down well and they paid you back in kind. You've made friends in this coffeehouse.") { rumor(); repLocal(3) }
            failure("أصغوا إليك بأدب، ثم تحدثوا عن الطقس. يبدو أن أخبارك قديمة.", "They listened politely, then talked about the weather. Your news, it seems, was stale.") { morale(-2) }
        }
        choice("نكتفي بالقهوة ونرتاح", "Just enjoy the coffee") {
            outcome("شربت قهوتك على مهل، وعاد رجالك إلى القافلة وقد ذهب عنهم تعب الدرب.", "You sipped slowly, and the crew came back to the caravan with the road's weariness washed off them.") { morale(4) }
        }
    },
    event("town_haggling_contest", Trigger.TOWN) {
        title("مسابقة المساومة", "The Haggling Contest")
        text("في ساحة {node} نصب بيت الصرف منصة لمسابقة غريبة: تاجران يتساومان على سلعة واحدة أمام الناس، ومن يخرج بالسعر الأفضل يأخذ صرّة الجائزة. الرسم عشرون دينارًا. صيرفي مبتسم يناديك: «تعال يا ولد، وجهك وجه تاجر، ورّنا شطارتك!»، والحشد يصفّق قبل أن تقرر.",
            "In the square of {node}, the House of Exchange has built a stage for an odd contest: two traders haggle over a single item in front of everyone, and whoever lands the better price takes the purse. Entry is twenty dinars. A grinning money-changer waves you up: “Come on, you've got a trader's face. Show us what you've got!” The crowd is clapping before you've even decided.")
        cond(nodeKind(NodeKind.CITY, NodeKind.TOWN, NodeKind.GREAT_MARKET))
        art = "market"
        choice("نصعد المنصة بأنفسنا", "Step up yourself") {
            requires(gold(20))
            check(Skill.TRADE, 3)
            success("تراجعتَ خطوة، ثم خطوتين، ثم ضربتَ على يد خصمك بسعر جعل الساحة تضج. الصرّة لك، والصيارفة حفظوا اسمك.", "You gave a step, then two, then clinched a price that made the square roar. The purse is yours, and the money-changers have learned your name.") { gold(70); rep("money_changers", 5); renown(1) }
            failure("خصمك عجوز داهية باعك الصبر بالجملة. خسرت الرسم، وضحك الناس معك لا عليك... في الغالب.", "Your opponent was a wily old hand who outwaited you wholesale. You lost the fee, and the crowd laughed with you, not at you. Mostly.") { gold(-20); morale(-2) }
        }
        choice("نرسل مفاوضنا إلى المنصة", "Send our negotiator up") {
            requires(gold(20), role(Role.NEGOTIATOR))
            check(Skill.TRADE, 2)
            success("صعد مفاوضكم بثقة من وُلد في السوق، ونزل والصرّة في يده. وبيت الصرف يسأل إن كان للتوظيف.", "Your negotiator climbed up like someone born in a bazaar and came down holding the purse. The House of Exchange asked whether they were for hire.") { gold(60); rep("money_changers", 4); morale(4) }
            failure("تعثّر مفاوضكم في الجولة الأخيرة أمام عجوز لا يرمش. خسرتم الرسم، وتعلّمتم درسًا لا يُنسى.", "Your negotiator stumbled in the final round against an old man who never blinked. You lost the fee and learned a lesson that will stick.") { gold(-20) }
        }
        choice("نتفرج ونتعلم", "Watch and learn") {
            outcome("وقفت بين الناس تراقب الحيل: متى يُسكت، ومتى يُبتسم، ومتى يُدار الظهر. درس مجاني، وهذا أندر ما في السوق.", "You stood in the crowd studying the tricks: when to fall silent, when to smile, when to turn your back. A free lesson, the rarest thing in any market.") { morale(3) }
        }
    },
    event("town_lost_child", Trigger.TOWN) {
        title("طفل تائه", "A Lost Child")
        text("بين أكياس الهيل وأكوام الفخار، طفل في الخامسة يمسك طرف ثوبك ولا يتكلم. عيناه حمراوان من البكاء، وفي يده تمرة نصف مأكولة. السوق يضج ولا أحد يلتفت إليه. والسؤال نفسه على وجه {actor}: «أهله وين؟ أكيد يدورونه الحين، بس السوق كبير والليل قريب».",
            "Between sacks of cardamom and stacks of pottery, a child of about five grabs the hem of your robe and says nothing. His eyes are red from crying and he clutches a half-eaten date. The market roars on and nobody looks twice. {actor} glances at you, worried: “His family must be searching for him. But this souk is huge, and night is close.”")
        art = "market"
        choice("نبحث عن أهله بأنفسنا", "Search for his family ourselves") {
            check(Skill.NAVIGATION, 2)
            success("فضح الغبار على نعليه طريقه: من ناحية سوق الحدادين. هناك أمٌّ تركض وتنادي باسمه. لم تكفّ عن شكركم، وأصرّ أبوه على إهدائكم تمرًا من نخله.", "The dust on his sandals gave it away: the smiths' quarter. There, a mother was running and calling his name. She couldn't stop thanking you, and his father insisted on a gift of dates from his own palms.") { good("dates", 10); repLocal(6); morale(5) }
            failure("طفتم السوق حتى أظلم، ثم وجدتم أهله عند البوابة. انتهت القصة بخير، لكن البحث أكل يومكم كله.", "You walked the souk until dark before finding his family at the gate. All ended well, but the search ate your whole day.") { days(1); repLocal(4); morale(3) }
        }
        choice("نسلّمه لحرس السوق", "Hand him to the market guards") {
            outcome("أخذه الحارس بلطف ووعد أن يبحث عن أهله. مضيت وفي قلبك عقدة صغيرة من القلق.", "The guard took him gently and promised to find his family. You walked off with a small knot of worry.") { repLocal(2) }
        }
        choice("نطعمه وننتظر في مكاننا", "Feed him and wait right here") {
            requires(role(Role.COOK))
            outcome("قِدر صغيرة وكسرة خبز وحكاية مضحكة، فتوقف البكاء. بعد ساعة جاءت أمه تركض متتبعة الرائحة نفسها. تحدّث أهل السوق بالقصة طوال المساء.", "A small pot, a crust of bread and a silly story, and the tears stopped. An hour later his mother came running, following that very smell. The market talked about it all evening.") { food(-2); repLocal(7); morale(6) }
        }
    },
    event("town_camel_dispute", Trigger.TOWN) {
        title("خصومة على ناقة", "A Quarrel Over a Camel")
        text("جمّالان من النقابة يتصايحان عند حظيرة {node}: الأول باع ناقة، والثاني يقسم أنها كانت عرجاء قبل البيع. اجتمع الناس، ولما رأوا قافلتك صاح أحدهم: «خلّوا الغريب يحكم، ما له بينكم مصلحة!». الناقة نفسها تجتر بهدوء كأن الأمر لا يعنيها، والرجلان يلتفتان إليك معًا.",
            "Two guild cameleers are shouting at the pens of {node}: one sold a she-camel, the other swears she was lame before the sale. A crowd gathers, and when they spot your caravan someone calls out: “Let the stranger judge, he's got no stake in it!” The camel chews her cud placidly, as if none of this concerns her, and both men turn to you at once.")
        art = "market"
        choice("نفحص الناقة ونحكم بالبيّنة", "Examine the camel and rule on evidence") {
            check(Skill.ANIMALS, 3)
            success("ورم قديم في الرسغ، أقدم من البيع بشهر على الأقل. ردّ البائع نصف الثمن وهو يتمتم، وهزّ شيوخ النقابة رؤوسهم استحسانًا.", "An old swelling at the fetlock, at least a month older than the sale. The seller returned half the price, muttering, and the guild elders nodded their approval.") { rep("cameleers", 6); repLocal(3); renown(1) }
            failure("حكمتَ للمشتري، ثم أثبت البائع أن العرج من حجر داسته أمس. انفضّ الناس وفي عيونهم عتب.", "You ruled for the buyer, then the seller proved she'd stepped on a stone only yesterday. The crowd broke up, their eyes reproachful.") { rep("cameleers", -4) }
        }
        choice("نقترح أن يتقاسما الخسارة", "Propose they split the loss") {
            check(Skill.LORE, 2)
            success("ذكّرتهما بمثل قديم عن ناقة فرّقت بين أخوين، فضحكا وتصافحا وتقاسما الفرق. سيحكيان القصة واسمك فيها.", "You reminded them of an old proverb about a camel that split two brothers; they laughed, shook hands and split the difference. They'll tell the story with your name in it.") { rep("cameleers", 4); morale(3) }
            failure("لم يُرضِ الصلحُ أحدًا، وهذه عند بعضهم علامة الصلح العادل. على الأقل توقف الصياح.", "Neither man liked the compromise, which some say is the mark of a fair one. At least the shouting stopped.") { rep("cameleers", 1) }
        }
        choice("هذه ليست خصومتنا", "Not our quarrel") {
            outcome("اعتذرت بلطف ومضيت. وخلفك عاد الصياح أعلى مما كان.", "You politely excused yourself. Behind you the shouting resumed, louder than before.")
        }
    },
    event("town_poetry_majlis", Trigger.TOWN) {
        title("أمسية شعر", "An Evening of Poetry")
        text("في مجلس واسع بـ{node} اجتمع الشعراء والورّاقون لأمسية تدور فيها القصائد كما تدور الفناجين. صاحب المجلس يرحّب بك ويجلسك قرب الصدر، ثم يلتفت: «وش عندكم يا أهل القوافل؟ الدرب يعلّم الشعر أكثر من الكتب». العيون كلها عليك، والورّاقون يرفعون أقلامهم كأنهم ينتظرون ما يستحق التدوين.",
            "In a great hall in {node}, poets and scribes have gathered for an evening where verses pass round like coffee cups. The host welcomes you and seats you near the place of honour, then turns: “And what have you brought, people of the caravans? The road teaches more poetry than books do.” Every eye is on you, and the scribes raise their pens as if waiting for something worth writing down.")
        cond(nodeKind(NodeKind.CITY, NodeKind.GREAT_MARKET))
        art = "town"
        choice("يلقي راويتنا قصيدة من الدرب", "Our reciter offers a poem of the road") {
            requires(role(Role.SCHOLAR))
            check(Skill.LORE, 3)
            success("صمت المجلس ثم ضجّ استحسانًا. دوّن الورّاقون الأبيات، وصار لقافلتك ذكر في دفاترهم.", "The hall fell silent, then erupted in approval. The scribes wrote the verses down, and your caravan has a place in their notebooks now.") { rep("scribes", 6); morale(8); renown(1) }
            failure("خانت الذاكرة راويتكم في البيت الأخير، فأكمله شاعر عجوز بأجمل منه. ضحك الجميع، وضحكتم معهم.", "Memory failed your reciter at the final line, and an old poet finished it, better than the original. Everyone laughed, and so did you.") { rep("scribes", 2); morale(3) }
        }
        choice("نحكي حكاية من حكايات الطريق", "Tell a tale from the road") {
            check(Skill.LORE, 2)
            success("حكيت عن ليلة العجاج وعن الذئب الذي تبع القافلة ثلاث ليال. لم يكن شعرًا، لكنه أعجبهم.", "You told of the night of the sandstorm and the wolf that trailed the caravan for three nights. It wasn't poetry, but they loved it.") { rep("scribes", 3); morale(5) }
            failure("طالت الحكاية وقصرت خاتمتها. صفّق الحاضرون بأدب ثم طلبوا القهوة.", "The tale ran long and the ending ran short. They clapped politely, then called for coffee.") { morale(1) }
        }
        choice("نهدي صاحب المجلس قارورة ماء ورد", "Present the host with rose water") {
            requires(hasGood("rosewater", 1))
            outcome("فاح المجلس بالورد، وضمّ صاحبه القارورة إلى صدره وأوصى الورّاقين بك خيرًا.", "The hall bloomed with roses, and the host pressed the flask to his chest and told the scribes to look after you.") { good("rosewater", -1); rep("scribes", 4); repLocal(5) }
        }
        choice("نستمع فقط", "Simply listen") {
            outcome("جلست إلى آخر الليل تسمع قصائد عن الإبل والمطر والفراق، وخرجت أخفّ مما دخلت.", "You sat until late listening to verses about camels, rain and parting, and left lighter than you came.") { morale(5) }
        }
    },
    event("town_date_harvest", Trigger.TOWN) {
        title("صِرام النخل", "The Date Harvest")
        text("وصلت {node} في أيام الصِّرام: العذوق تنزل من النخيل، والصغار يركضون بين السلال. حلف الواحات نصب سوقًا للتمر الجديد، وعلى طرف الساحة سباق هجن صغير جائزته صرّة دنانير. ورجل من الحلف يطوف على القوافل وينادي: «الموسم موسم خير! السوق يبي بضاعة، والسباق يبي فرسان!».",
            "You've arrived in {node} at harvest time: date clusters are coming down from the palms and children race between the baskets. The Oasis League has set up a market for the new dates, and at the edge of the square there's a little camel race with a purse for the winner. A League man walks among the caravans calling: “It's a season of plenty! The market wants goods and the race wants riders!”")
        cond(territory("oasis_league"), season(SeasonPhase.QAYZ, SeasonPhase.WASM))
        weight = 12.0
        art = "oasis"
        choice("نشتري التمر الجديد بسعر الموسم", "Buy fresh dates at harvest prices") {
            requires(gold(40))
            outcome("ملأتم الأكياس بتمر لم يمضِ على جنيه يوم، ودعاكم البائعون للعودة كل صِرام.", "You filled sacks with dates not a day off the palm, and the sellers invited you back every harvest.") { gold(-40); good("dates", 20); rep("oasis_league", 2) }
        }
        choice("ندخل السباق بأسرع رواحلنا", "Enter our fastest camel in the race") {
            requires(camelsAtLeast(2))
            check(Skill.ANIMALS, 3)
            success("انطلقت ناقتك كالسهم ولم يلحقها أحد في الشوط الأخير. الصرّة لك، والحلف يهتف باسمك.", "Your camel shot off like an arrow and nobody caught her in the final stretch. The purse is yours and the League cheers your name.") { gold(90); rep("oasis_league", 5); renown(1) }
            failure("انشغلت ناقتك بسلّة تمر على حافة المضمار. خسرت السباق، وكسبت ضحك الحاضرين، وأتعبت الناقة.", "Your camel got distracted by a basket of dates at the trackside. You lost the race, won the crowd's laughter, and tired her out.") { camelHealth(-6); morale(3) }
        }
        choice("نساعد في الجني مقابل الضيافة", "Help with the harvest in return for hospitality") {
            outcome("صعد رجالك النخل وحملوا السلال حتى الغروب. لم يدفع لكم أحد دينارًا، لكن العشاء كان وليمة.", "Your crew climbed palms and hauled baskets until sunset. Nobody paid a dinar, but supper was a feast.") { food(8); morale(6); rep("oasis_league", 4) }
        }
    },
    event("town_notable_letter", Trigger.TOWN) {
        title("أمانة الوجيه", "The Notable's Trust")
        text("خادم بعمامة بيضاء يستوقفك عند باب السوق: سيده، أحد وجهاء {node}، يريد أن يراك. في مجلس فسيح مفروش بالسجاد يصبّ لك الوجيه القهوة بيده، ثم يُخرج رسالة مختومة: «أبيها توصل لصاحبي، وما أثق بالبريد. سمعت عنك خير، وأنا ما أنسى من يخدمني». وعلى الشمع ختم أمناء السوق واضح.",
            "A servant in a white turban stops you at the market gate: his master, one of the notables of {node}, wishes to see you. In a spacious hall carpeted wall to wall, the notable pours your coffee himself, then produces a sealed letter: “I want this in my friend's hands, and I don't trust the post. I've heard good things about you, and I never forget those who serve me.” The Market Wardens' seal is plain in the wax.")
        cond(nodeKind(NodeKind.GREAT_MARKET, NodeKind.CITY))
        art = "town"
        choice("نقبل الأمانة", "Accept the trust") {
            outcome("أخذت الرسالة ووضعتها حيث لا تصلها يد. وابتسم الوجيه ابتسامة من حسم أمرًا.", "You took the letter and tucked it where no hand could reach. The notable smiled like a man who'd settled something.") { offerContract("letter_run"); rep("great_market", 3) }
        }
        choice("نقبل ونطلب عربونًا", "Accept, and ask for an advance") {
            check(Skill.TRADE, 3)
            success("رفع الوجيه حاجبه ثم ضحك: «تاجر صحيح!». دفع لك العربون وزاد عليه.", "The notable raised an eyebrow, then laughed: “A real merchant!” He paid the advance and a little extra.") { gold(30); offerContract("letter_run"); rep("great_market", 1) }
            failure("برد وجه الوجيه. سلّمك الرسالة، لكن المجلس لم يعد دافئًا كما كان.", "The notable's face cooled. He handed over the letter, but the room was no longer quite so warm.") { offerContract("letter_run"); rep("great_market", -3) }
        }
        choice("نعتذر بأدب", "Decline politely") {
            outcome("شكرته على ثقته واعتذرت بكثرة أشغالك. أومأ الوجيه، وحفظ وجهك في ذاكرته على كل حال.", "You thanked him for his confidence and pleaded a full schedule. He nodded, and filed your face away all the same.")
        }
    },
    event("town_agarwood_auction", Trigger.TOWN) {
        title("مزاد العود", "The Agarwood Auction")
        text("في قاعة المزاد بالسوق الكبير يُعرض عود عتيق صار دخانه حديث المدينة كلها. قبل أن يبدأ الدلّال يقترب منك رجل أنيق ويهمس: «ارفع السعر كل ما سكت الناس، وأنا أعوّضك. صاحب العود يبي يبيعه غالي، ومحد بيدري». وعلى المنصة يجلس أمناء السوق يراقبون الوجوه كالصقور.",
            "In the Great Market's auction hall, a lot of ancient agarwood is on offer, its smoke already the talk of the whole city. Before the auctioneer begins, a well-dressed man sidles up and murmurs: “Raise the bid every time the room goes quiet, and I'll make it worth your while. The owner wants a high price, and nobody needs to know.” On the dais, the Market Wardens watch faces like falcons.")
        cond(nodeKind(NodeKind.GREAT_MARKET))
        weight = 12.0
        art = "market"
        choice("نرفض ونحذّر الأمناء", "Refuse, and warn the Wardens") {
            outcome("اختفى الرجل الأنيق قبل أن يصل الحرس. وشكرك كبير الأمناء بإيماءة لا ينالها كل أحد.", "The well-dressed man vanished before the guards arrived. The chief Warden thanked you with a nod not everyone receives.") { rep("great_market", 6) }
        }
        choice("نجاريه بحذر", "Play along, carefully") {
            check(Skill.TRADE, 4)
            success("رفعت السعر مرتين ثم انسحبت في اللحظة المناسبة تمامًا. دسّ الرجل صرّة في كمّك وذاب في الزحام.", "You bid twice, then bowed out at exactly the right moment. The man slipped a purse into your sleeve and melted into the crowd.") { gold(70); rep("great_market", -2) }
            failure("رسا المزاد عليك، والرجل الأنيق لا أثر له. دفعتَ غرامة الانسحاب، وسمع الأمناء القصة كاملة.", "The hammer fell on your bid and the man was nowhere to be seen. You paid the withdrawal penalty, and the Wardens heard the whole story.") { gold(-60); rep("great_market", -8) }
        }
        choice("نزايد بصدق لنشتري", "Bid honestly to buy") {
            requires(gold(180))
            check(Skill.TRADE, 3)
            success("انتظرت حتى تعب المزايدون، ثم رفعت يدك مرة واحدة. العود لك بسعر معقول.", "You waited until the bidders tired, then raised your hand once. The agarwood is yours at a sensible price.") { gold(-150); good("oud", 3) }
            failure("حميَ المزاد فدفعت أكثر مما نويت. لكن العود يبقى عودًا.", "The bidding ran hot and you paid more than you meant to. Still, agarwood is agarwood.") { gold(-180); good("oud", 2) }
        }
        choice("نتفرج من آخر القاعة", "Watch from the back") {
            outcome("بيع العود بثمن قافلتين. وخرجت تعرف عن أذواق السوق الكبير أكثر مما دخلت.", "The agarwood sold for the price of two caravans. You left knowing more about the Great Market's tastes than when you came in.") { rumor(GoodCategory.AROMATIC, true) }
        }
    },
    event("town_weavers_election", Trigger.TOWN) {
        title("انتخاب كبير النسّاجين", "The Weavers' Election")
        text("رابطة النسّاجين في {node} تختار كبيرًا جديدًا، والسوق منقسم: حائك عجوز يريد أن يبقى كل شيء كما كان، وشابة ماهرة تريد أنوالًا أوسع وأسواقًا أبعد. أنصار الشابة يطلبون من التجار شراء أثوابها علنًا دعمًا لها، وأنصار العجوز يراقبون من يفعل، ويحفظون الأسماء.",
            "The Weavers' Guild of {node} is choosing a new head and the market is split: an old weaver who wants everything to stay as it was, and a skilled young woman who wants wider looms and farther markets. Her supporters are asking merchants to buy her cloth publicly as a show of support, while the old man's people watch who does, and remember the names.")
        cond(nodeKind(NodeKind.TOWN, NodeKind.CITY))
        art = "market"
        choice("نشتري من الشابة علنًا", "Buy from the young weaver, publicly") {
            requires(gold(60))
            outcome("حمّلت أثوابها على رواحلك أمام الجميع. ابتسمت لك ابتسامة من سيتذكر، وعبس بعض الشيوخ.", "You loaded her bolts onto your camels in full view. She gave you the smile of someone who'll remember; a few old men scowled.") { gold(-60); good("cotton", 10); rep("weavers", 6) }
        }
        choice("نتكلم في مجلس الرابطة", "Speak at the guild meeting") {
            check(Skill.TRADE, 3)
            success("حدّثتهم عن أسواق الساحل والجبال التي تشتهي السدو. صوّتوا للشابة، وصار لك في الرابطة اسم.", "You told them about coastal and mountain markets hungry for sadu weaving. They voted for the young woman, and you have a name in the guild now.") { rep("weavers", 8); renown(1) }
            failure("قاطعك العجوز بحكاية أطول من حكايتك. صوّتوا له، ولن ينسى أنك وقفت ضده.", "The old man interrupted with a story longer than yours. They voted for him, and he won't forget you stood against him.") { rep("weavers", -4) }
        }
        choice("نشتري من العجوز احترامًا للتقاليد", "Buy from the old master, for tradition's sake") {
            requires(gold(50))
            outcome("صوفه ثقيل متين كأنه من زمن آخر. شكرك العجوز وأوصى بك جماعته.", "His wool is heavy and sturdy, like something from another age. The old man thanked you and commended you to his people.") { gold(-50); good("wool", 8); rep("weavers", 3) }
        }
        choice("لا نتدخل", "Stay out of it") {
            outcome("اشتريت حاجتك من بائع لا تعنيه الانتخابات في شيء. أحيانًا يكون الحياد أريح.", "You bought what you needed from a stallholder who couldn't care less about elections. Sometimes neutrality is restful.")
        }
    },
    event("town_pearl_share", Trigger.TOWN) {
        title("حصة في الغوص", "A Share in the Dive")
        text("على رصيف {node} نوخذة عريض المنكبين يتفقد سفينته ويحسب على أصابعه. يراك فيبتسم: «يا تاجر، السفينة جاهزة والغاصة جاهزين، ناقصنا زاد شهرين. شاركنا بمية دينار وخذ حصة من اللي يطلّعه البحر». وصيرفي من بيت الصرف يقف قريبًا، ويعرض أن يكتب العقد بأمانة لمن أراد.",
            "On the quay at {node}, a broad-shouldered sea captain is inspecting his boat and counting on his fingers. Spotting you, he grins: “Merchant! The boat's ready and the divers are ready; all we lack is two months of provisions. Put in a hundred dinars and take a share of whatever the sea gives up.” A money-changer standing nearby offers to write the contract honestly for anyone interested.")
        cond(nodeKind(NodeKind.PORT), noFlag("pearl_share"))
        weight = 12.0
        art = "coast"
        choice("نشارك بمئة دينار", "Buy in for a hundred dinars") {
            requires(gold(100))
            outcome("كتب الصيرفي العقد، وصافحك النوخذة بيد خشنة كالحبال: «إن كان البحر كريم، بيوصلك خبرنا». ثم رفع الشراع.", "The money-changer drew up the contract, and the captain shook your hand with a palm rough as rope: “If the sea's generous, you'll hear from us.” Then he raised the sail.") {
                gold(-100); flag("pearl_share"); rep("coast_guild", 3); rep("money_changers", 2); chain("chain_town_pearl_word", 6)
            }
        }
        choice("نساوم على حصة أكبر", "Haggle for a bigger share") {
            requires(gold(100))
            check(Skill.TRADE, 3)
            success("ضحك النوخذة وقال إنك أصعب من البحر نفسه، ثم وافق على حصة ونصف.", "The captain laughed that you were tougher than the sea itself, then agreed to a share and a half.") {
                gold(-100); flag("pearl_share"); flag("pearl_share_big"); rep("coast_guild", 2); chain("chain_town_pearl_word", 6)
            }
            failure("جرحت المساومة كبرياءه، فقبل مالك بحصة عادية ووجه أقل بشاشة.", "Your haggling pricked his pride; he took your money for a standard share and a less cheerful face.") {
                gold(-100); flag("pearl_share"); chain("chain_town_pearl_word", 6)
            }
        }
        choice("نهدي الغاصة زادًا بلا حصة", "Donate provisions to the divers, no share") {
            requires(foodAtLeast(15))
            outcome("حمل الغاصة الزاد إلى السفينة وهم يرددون أهازيج البحر واسمك فيها. الطائفة لا تنسى المعروف.", "The divers carried the food aboard singing sea shanties with your name in them. The guild doesn't forget a kindness.") { food(-10); rep("coast_guild", 6) }
        }
        choice("البحر ليس تجارتنا", "The sea isn't our trade") {
            outcome("تمنيت لهم موسمًا طيبًا وعدت إلى البر. ولوّح لك النوخذة بلا عتب.", "You wished them a good season and went back to dry land. The captain waved, no hard feelings.")
        }
    },
    event("town_harbour_tales", Trigger.TOWN) {
        title("حكايات المرفأ", "Harbour Tales")
        text("في مقهى المرفأ يجلس بحّارة عائدون من وراء البحر، وجوههم سمراء من الشمس وأحاديثهم مالحة. أحدهم يقسم أن ريح الموسم ستتأخر هذه السنة، وأن سفن البهار ستتأخر معها. وآخر يعرض سمكًا مجففًا بثمن بخس لأنه «ملّ من ريحته». القهوة هنا بالهيل، والكلام بلا حساب.",
            "In the harbour coffeehouse sit sailors back from across the sea, faces burnt dark by the sun and stories full of salt. One swears the monsoon will come late this year, and the spice ships with it. Another is selling dried fish dirt cheap because he's “sick of the smell.” The coffee here comes with cardamom, and the talk comes free.")
        cond(nodeKind(NodeKind.PORT))
        once = false
        weight = 8.0
        art = "sea"
        choice("نصغي لحديث الريح والسفن", "Listen to talk of winds and ships") {
            check(Skill.LORE, 2)
            success("فهمت من بين المبالغات حقيقة واحدة صلبة: البهار سيغلو قريبًا.", "Beneath the exaggerations you found one solid fact: spices will soon be dear.") { rumor(GoodCategory.SPICE, true); rep("coast_guild", 2) }
            failure("كل بحّار يقسم بعكس ما أقسم به جاره. خرجت بصداع ولا شيء غيره.", "Every sailor swore the opposite of the last. You came away with a headache and nothing else.")
        }
        choice("نشتري السمك المجفف", "Buy the dried fish") {
            requires(gold(30))
            outcome("أخذت الكيس كله بثلاثين دينارًا، والبحّار سعيد بالخلاص منه. أنفك أقل سعادة.", "You took the whole lot for thirty dinars, and the sailor was glad to be rid of it. Your nose is less glad.") { gold(-30); good("dried_fish", 12) }
        }
        choice("نسألهم عن دروب الساحل", "Ask them about the coastal tracks") {
            requires(rep("coast_guild", 10))
            outcome("لأنهم يعرفونك، رسموا لك بأصابعهم على الطاولة دروب الساحل ومراسيه.", "Because they know you, they traced the coastal tracks and anchorages on the tabletop for you.") { reveal(3) }
        }
        choice("نشرب القهوة ونعود", "Drink up and head back") {
            outcome("قهوة بالهيل ونسيم بحر، وعاد الرجال يغنّون.", "Cardamom coffee and a sea breeze, and the crew came back singing.") { morale(4) }
        }
    },
    event("town_incense_grading", Trigger.TOWN) {
        title("فرز اللبان", "Grading the Frankincense")
        text("في سوق {node} تُفرز دموع اللبان على حصائر طويلة: الأبيض الصافي للقصور، والأصفر للعطّارين، والكِسَر للبيوت. شيخة من بيوت اللبان، لا تخطئ عينها حبة، تشكو قلة الفرّازين هذا الموسم. «اللي يعرف يفرز يقعد معنا يوم، ويشيل نصيبه»، تقولها وهي ترمق قافلتك بنظرة من يختبر.",
            "In the {node} market, frankincense tears are sorted on long mats: the clear white for palaces, the yellow for perfumers, the broken bits for ordinary homes. A matriarch of the frankincense houses, whose eyes never miss a grain, complains that sorters are scarce this season. “Anyone who can grade may sit with us for a day and take their share,” she says, giving your caravan an appraising look.")
        cond(territory("incense_south"))
        weight = 12.0
        art = "market"
        choice("نجلس ونفرز معهم", "Sit and sort with them") {
            check(Skill.LORE, 3)
            success("فرزت حتى المغيب دون أن تخطئ حبة. ضحكت الشيخة: «عينك عين جنوبي!»، وأعطتك نصيبك من الصافي.", "You sorted until sunset without misplacing a single tear. The matriarch laughed: “You've got southern eyes!” and paid you in the clear white.") { days(1); good("frankincense", 4); rep("incense_south", 6) }
            failure("خلطت الأصفر بالأبيض مرتين، فأعادت الشيخة فرز حصيرتك كلها. أعطتك نصيبًا صغيرًا وابتسامة أصغر.", "You mixed yellow with white twice and the matriarch re-sorted your whole mat. She paid you a small share and an even smaller smile.") { days(1); good("frankincense", 1) }
        }
        choice("نشتري من الصافي بسعر البستان", "Buy the clear white at grove prices") {
            requires(gold(90))
            outcome("وزنت لك الشيخة بيدها، وزادت حبة «عشان ترجع لنا».", "The matriarch weighed it out herself and added an extra tear “so you'll come back to us.”") { gold(-90); good("frankincense", 4); rep("incense_south", 2) }
        }
        choice("نعرض عليهم أدوات حديد", "Offer them iron tools") {
            requires(hasGood("iron_tools", 4))
            outcome("مناجل الجني في هذا البيت كلّت منذ أشهر. دفعت الشيخة ثمنًا كريمًا، وأوصت بك بيوت اللبان.", "The tapping blades in this house went dull months ago. The matriarch paid generously and spoke well of you to the frankincense houses.") { good("iron_tools", -4); gold(130); rep("incense_south", 6) }
        }
        choice("نشكرها ونمضي", "Thank her and move on") {
            outcome("أعطتك حبة لبان تمضغها في الطريق، وقالت: الصبر مرّ طعمه، طيّب ريحه.", "She gave you a tear of frankincense to chew on the road and said patience tastes bitter but smells sweet.") { morale(2) }
        }
    },
    event("town_rival_wager", Trigger.TOWN) {
        title("رهان على الدفاتر", "A Wager on the Ledgers")
        text("في سوق {node} تصادف وكيل {rival}، رجلًا نحيلًا بابتسامة لا تصل إلى عينيه. يتفحّص قافلتك ثم يقول: «جماعتنا يقترحون رهان بين أهل الدرب: مية دينار، واللي يربح أكثر في الأيام الجاية ياخذ الكل. ولا تخاف، الحساب بالدفاتر قدّام الصرّافين». والتجار حولكما يتهامسون وينتظرون جوابك.",
            "In the {node} market you run into {rival}'s steward, a thin man whose smile never quite reaches his eyes. He looks your caravan over and says: “My house proposes a wager among people of the road: a hundred dinars, and whoever earns more in the coming days takes the lot. Don't worry, the ledgers will be tallied before the money-changers.” Traders around you whisper, waiting for your answer.")
        cond(rivalNear(), noFlag("rival_wager"))
        weight = 14.0
        art = "market"
        choice("نقبل الرهان", "Accept the wager") {
            requires(gold(100))
            outcome("تصافحتما أمام صيرفي شاهد. «نشوف مين يعرف الدرب»، قالها الوكيل ومضى.", "You shook hands before a money-changer as witness. “We'll see who knows the road,” said the steward, and left.") {
                gold(-100); flag("rival_wager"); rep("money_changers", 2); chain("chain_town_wager_reckoning", 7)
            }
        }
        choice("نردّ عليه التحدي أمام الناس", "Turn it back on him in front of the crowd") {
            check(Skill.TRADE, 3)
            success("قلت: «جماعتك يراهنون لأنهم خايفين من السوق». ضحك التجار، وانسحب الوكيل محمرّ الوجه، وارتفعت مكانتك في السوق.", "You said: “Your people wager because the market frightens them.” The traders laughed, the steward withdrew red-faced, and your standing here rose.") { repLocal(4); morale(4) }
            failure("ردّ الوكيل بجملة أذكى من جملتك، وضحك التجار عليك هذه المرة.", "The steward answered with a sharper line than yours, and this time the traders laughed at you.") { repLocal(-2); morale(-3) }
        }
        choice("نرفض بأدب", "Politely decline") {
            outcome("قلت إن تجارتك لا تُدار بالرهان. هزّ الوكيل كتفيه، وانتشر في السوق أنك حذر... أو خائف.", "You said your trade isn't run on wagers. The steward shrugged, and word spread that you're careful. Or scared.")
        }
    },
    event("town_rival_rumour", Trigger.TOWN) {
        title("إشاعة مدسوسة", "A Planted Rumour")
        text("تلاحظ أن تجار {node} يقلّبون بضاعتك بريبة، وأحدهم يسأل إن كانت «مبلولة من السيل» كما سمع. لا سيل ولا بلل. صبي من صبيان السوق يهمس لك مقابل قطعة نقد: رجال من قافلة {rival} كانوا هنا أمس، يتحدثون بصوت عالٍ عن بضاعتك الفاسدة، ويضحكون كثيرًا.",
            "You notice the traders of {node} turning your goods over suspiciously, and one asks whether they're “water-damaged from the flood,” as he's heard. There was no flood and nothing's wet. A market boy whispers, for a coin, that men from {rival}'s caravan were here yesterday, talking loudly about your spoiled merchandise, and laughing a great deal.")
        cond(rivalNear(), cargoAtLeast(5))
        weight = 12.0
        art = "market"
        choice("نفتح الأحمال أمام الجميع", "Open every pack in front of everyone") {
            check(Skill.TRADE, 2)
            success("فرشت بضاعتك على الحصائر وتحديت أي أحد أن يجد عيبًا. انقلبت الإشاعة على من أطلقها.", "You spread your goods on the mats and dared anyone to find a flaw. The rumour turned on whoever started it.") { repLocal(5); morale(3) }
            failure("فرشت البضاعة، فوجد تاجر صغير كيسًا ممزقًا. لم يثبت شيء، لكن الشك بقي.", "You laid it all out, and a petty trader found one torn sack. Nothing was proven, but the doubt lingered.") { repLocal(-2) }
        }
        choice("نشكو إلى شيخ السوق", "Complain to the market master") {
            requires(gold(20))
            outcome("أصغى شيخ السوق وأرسل مناديًا يكذّب الإشاعة. عادت الثقة، وأخذ الشيخ رسمًا على تعبه.", "The market master listened and sent a crier to deny the rumour. Confidence returned, and the master took a fee for his trouble.") { gold(-20); repLocal(3) }
        }
        choice("نردّ بإشاعة مضادة", "Spread a counter-rumour") {
            check(Skill.LORE, 3)
            success("مع المساء صار السوق يتحدث عن إبل {rival} الجرباء، ولا أحد يعرف من أين جاء الخبر. ضحك رجالك حتى الفجر.", "By evening the market was gossiping about {rival}'s mangy camels, and nobody knew where the story came from. Your crew laughed until dawn.") { morale(6); counter("rival_feud", 1) }
            failure("انكشف أن الخبر منك. صار للسوق الآن حكايتان عن كذب القوافل.", "It came out that the story was yours. Now the market has two tales about lying caravans.") { repLocal(-5) }
        }
        choice("نتجاهلها ونبيع في سوق آخر", "Ignore it and sell elsewhere") {
            outcome("الإشاعات لا تموت بالجدال. قررت أن تدع البضاعة تتكلم عن نفسها في سوق آخر.", "You can't argue a rumour to death. You decided to let your goods speak for themselves in another market.") { morale(-2) }
        }
    },
    event("town_rival_poach", Trigger.TOWN) {
        title("عرض مغرٍ", "A Tempting Offer")
        text("كانت عودة {actor} من السوق صامتة على غير العادة. وبعد إلحاح جاء الاعتراف: وكيل {rival} عرض أجرًا مضاعفًا مقابل الانتقال إلى قافلتهم، وزعم أن قافلتك «ما توصل السوق الكبير إلا على عكاز». انتشر الخبر بين الرجال كالنار في الهشيم، والكل الآن ينتظر ما ستفعل.",
            "{actor} comes back from the market unusually quiet. After some coaxing, it comes out: {rival}'s steward offered double wages to switch caravans, and claimed yours “will only reach the Great Market on crutches.” The news has spread through the crew like wildfire, and everyone is now waiting to see what you'll do.")
        cond(rivalNear(), crewAtLeast(2))
        weight = 12.0
        art = "town"
        choice("نزيد أجور الجميع", "Raise everyone's pay") {
            requires(gold(50))
            outcome("أعلنت زيادة صغيرة للجميع، وقلت إن من يبقى فليبقَ عن رضا. ارتفعت المعنويات قبل أن يرتفع الغبار.", "You announced a small raise for everyone and said whoever stays should stay gladly. Spirits rose before the dust did.") { gold(-50); morale(10) }
        }
        choice("نذكّرهم بما مررنا به معًا", "Remind them what we've been through together") {
            check(Skill.LORE, 3)
            success("تكلمت عن الليالي الباردة والآبار التي اقتسمتموها. وجاء ردّ {actor} ضاحكًا: «ما أبدلكم بكنوز الأرض».", "You spoke of cold nights and shared wells. {actor} laughed: “I wouldn't trade you lot for all the treasure in the land.”") { morale(8); actorMorale(10) }
            failure("كان كلامك صادقًا، لكنه لم يملأ جيبًا. بقي الجميع، على مضض.", "Your words were sincere, but they didn't fill any pockets. Everyone stayed, grudgingly.") { morale(-5); actorMorale(-8) }
        }
        choice("نكلّم الوكيل بأنفسنا", "Have words with the steward ourselves") {
            check(Skill.TRADE, 3)
            success("قلت للوكيل أمام السوق إن من يشتري الولاء بالمال يخسره بالمال. ضحك الحاضرون، وعاد رجالك فخورين بك.", "You told the steward, in front of the whole market, that loyalty bought with coin is lost the same way. The crowd laughed and your crew walked back proud.") { morale(6); repLocal(3) }
            failure("انقلب الحديث جدالًا لا يليق. عدت وفي حلقك مرارة، ورجالك محرجون.", "It turned into an unseemly squabble. You came back with a bitter taste in your mouth and an embarrassed crew.") { morale(-4); repLocal(-2) }
        }
        choice("نتركهم يقررون", "Let them decide for themselves") {
            outcome("قلت: «الباب مفتوح لمن أراد». لم يخرج أحد، لكن الصمت تلك الليلة كان ثقيلًا.", "You said: “The door's open to anyone who wants it.” Nobody left, but the silence that night was heavy.") { morale(-3) }
        }
    },
    event("town_fever_quarter", Trigger.TOWN) {
        title("حمّى في الحي", "Fever in the Quarter")
        text("حمّى خفيفة تسري في حي الفقراء بـ{node}، والمداوية الوحيدة هناك لم تذق النوم منذ ليلتين. تقف عند باب بيت طيني وتنادي على من يحمل أعشابًا أو يعرف شيئًا عن الطب. «ما أبي فلوس»، تقول بصوت مبحوح، «أبي يدين وأعشاب». والأطفال يطلّون من النوافذ وعيونهم لامعة من الحرارة.",
            "A mild fever is spreading through the poor quarter of {node}, and its only healer hasn't slept in two nights. She stands at the door of a mud-brick house calling for anyone carrying herbs or knowing anything about medicine. “I don't want money,” she says hoarsely, “I want hands and herbs.” Children peer from the windows, eyes bright with fever.")
        cond(nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.PORT))
        art = "town"
        choice("نعطيها من أعشابنا", "Give her some of our herbs") {
            requires(hasGood("herbs", 3))
            outcome("أخذت الأعشاب كأنك أعطيتها ذهبًا. بعد يومين سمعت أن الحمّى انكسرت، وأن الحي كله يذكرك بالخير.", "She took the herbs as if you'd handed her gold. Two days later you heard the fever had broken, and the whole quarter speaks well of you.") { good("herbs", -3); repLocal(8); renown(1) }
        }
        choice("يبقى مداوينا ليساعدها", "Our healer stays to help") {
            requires(role(Role.HEALER))
            outcome("بقيتم يومًا وليلة تتنقلون بين البيوت، ومداويكم يقود التمريض. عاد الجميع متعبين مبتسمين، والحي يعدّكم من أهله.", "You spent a day and a night going house to house, your healer leading the nursing. Everyone came back exhausted and smiling, and the quarter counts you as family now.") { days(1); repLocal(7); morale(5) }
        }
        choice("نتبرع بمال لشراء الدواء", "Donate coin for medicine") {
            requires(gold(30))
            outcome("أخذت المال بتردد ثم أسرعت إلى صف العطّارين. ليس ما طلبته، لكنه يساعد.", "She took the coins hesitantly, then hurried off to the apothecaries' row. Not what she asked for, but it helps.") { gold(-30); repLocal(4) }
        }
        choice("نبتعد عن الحمّى", "Keep clear of the fever") {
            outcome("سلكت طريقًا آخر إلى السوق. الحذر مفهوم، لكن رجالك لم يتكلموا كثيرًا ذلك اليوم.", "You took another route to the market. Caution is understandable, but your crew didn't say much that day.") { morale(-3) }
        }
    },
    event("town_honey_fair", Trigger.TOWN) {
        title("سوق العسل", "The Honey Fair")
        text("في {node} يقام سوق العسل السنوي، والجرار مصفوفة على الدكك كالجنود: سدر وسمر وطلح، لكل زهرة لون ولكل لون سعر. مسابقة التذوق على وشك أن تبدأ، وأهل السراة يبحثون عن حَكَم غريب لا يعرف أصحاب الجرار. رجل بعمامة خضراء يضحك: «اللي يغلط في السدر يدفع غدا الحكّام!».",
            "{node} is holding its annual honey fair, and the jars stand along the benches like soldiers: sidr, samur, talh, each blossom its own colour and each colour its own price. A tasting contest is about to begin, and the highlanders want an outside judge who doesn't know the beekeepers. A man in a green headcloth laughs: “Whoever mistakes the sidr buys the judges' lunch!”")
        cond(territory("highland_clans"))
        weight = 12.0
        art = "mountain"
        choice("نكون من حكّام المسابقة", "Serve as a judge") {
            check(Skill.PROVISION, 3)
            success("ميّزت السدر من أول لعقة، وحكمت بعدل أرضى حتى الخاسرين. أهدوك جرّتين من أجود ما في السوق.", "You picked out the sidr at the first taste and judged so fairly even the losers were satisfied. They gave you two jars of the finest in the fair.") { good("honey", 2); rep("highland_clans", 6) }
            failure("خلطت السمر بالسدر أمام الجميع. دفعت الغداء، وضحك الحكّام حتى المساء.", "You mistook samur for sidr in front of everyone. You bought lunch, and the judges laughed until evening.") { gold(-25); rep("highland_clans", 2); morale(3) }
        }
        choice("نشتري جرارًا للأسواق البعيدة", "Buy jars for distant markets") {
            requires(gold(70))
            outcome("عسل السراة يطير من الرفوف في المدن. حمّلت الجرار على أهدأ رواحلك.", "Highland honey flies off the shelves in the cities. You loaded the jars onto your calmest camels.") { gold(-70); good("honey", 3) }
        }
        choice("نعرض سمك الساحل على النحّالين", "Offer coastal fish to the beekeepers") {
            requires(hasGood("dried_fish", 8))
            outcome("النحّالون لم يروا البحر قط، فاشتروا خيراته بسعر حسن، وصار لك بينهم معارف.", "The beekeepers had never seen the sea, so they bought its bounty at a good price, and you made friends among them.") { good("dried_fish", -8); gold(80); rep("highland_clans", 4) }
        }
        choice("نتذوق ونمضي", "Have a taste and move on") {
            outcome("لعقة من هنا ولعقة من هناك، وخرج رجالك من السوق بأصابع لزجة وقلوب راضية.", "A taste here, a taste there, and your crew left the fair with sticky fingers and happy hearts.") { morale(5) }
        }
    },
    event("town_wardens_table", Trigger.TOWN) {
        title("طاولة حرس الدروب", "The Road Wardens' Table")
        text("عند بوابة {node} نصب حرس الدروب طاولة عليها خريطة مثقوبة بالدبابيس، لكل غزوة على قافلة دبوس. قائدهم فارس أشيب بندبة على خده، يطلب من التجار تمويل دورية تطهّر الطرق القريبة. «نحمي بضاعتك وأنت نايم»، يقول، ثم يضيف بصوت أخفض: «وترى عصبة الذئب ما بتحبك إذا ساعدتنا».",
            "At the gate of {node}, the Road Wardens have set up a table with a map stuck full of pins, one for every caravan raided. Their captain, a grey-haired rider with a scar across his cheek, is asking merchants to fund a patrol to clear the nearby roads. “We guard your goods while you sleep,” he says, then adds more quietly: “Mind you, the Wolf Band won't love you for helping us.”")
        cond(nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.GREAT_MARKET))
        art = "town"
        choice("نموّل الدورية", "Fund the patrol") {
            requires(gold(50))
            outcome("دوّن القائد اسمك في دفتر الداعمين. الطرق ستكون أأمن، والذئاب ستعرف من دفع.", "The captain wrote your name in the patrons' book. The roads will be safer, and the Wolves will know who paid.") { gold(-50); rep("road_wardens", 8); rep("wolves", -4) }
        }
        choice("نعير حارسنا للدورية يومًا", "Lend our guard to the patrol for a day") {
            requires(role(Role.GUARD))
            outcome("خرجت الدورية ومعها حارسكم، وعادت مع المساء بأجر وحكايات. الحرس يعدّونكم منهم الآن.", "The patrol rode out with your guard and came back at dusk with pay and stories. The Wardens count you as one of their own now.") { days(1); gold(30); rep("road_wardens", 6); rep("wolves", -3) }
        }
        choice("نخبرهم بما رأينا على الطريق", "Just share what we saw on the road") {
            check(Skill.NAVIGATION, 2)
            success("دللتهم على وادٍ رأيت فيه آثار خيل كثيرة. غرز القائد دبوسًا جديدًا وشكرك.", "You pointed out a wadi where you'd seen a lot of hoofprints. The captain pushed a new pin into the map and thanked you.") { rep("road_wardens", 4) }
            failure("وصفت مكانًا لم يعرفوه، ثم تبيّن أنه في الاتجاه المعاكس. شكروك بأدب مبالغ فيه.", "You described a spot they couldn't place, which turned out to be in the opposite direction. They thanked you with exaggerated politeness.")
        }
        choice("لا نريد عداوة مع أحد", "We want no enemies") {
            outcome("قلت إنك تاجر لا شأن له بحروب أحد. هزّ القائد رأسه: «الحياد ما يردّ السهام».", "You said you're a trader with no part in anyone's war. The captain shook his head: “Neutrality doesn't stop arrows.”") { rep("wolves", 2) }
        }
    },
    event("town_mapmaker", Trigger.TOWN) {
        title("ناسخ الخرائط", "The Mapmaker's Copyist")
        text("في دكان ضيق بـ{node} يجلس ناسخ عجوز بين رفوف الخرائط، عيناه ضيقتان من طول النسخ وأصابعه ملطخة بالحبر. يسألك عن الدروب التي سلكتها، ثم يفرد أمامك خريطة ناقصة: «الورّاقون يدفعون لمن يكمّل خرايطهم، وأنا أبيع لمن يحتاجها. وش تبي: تبيع اللي تعرفه، ولا تشتري اللي ما تعرفه؟».",
            "In a cramped shop in {node}, an old copyist sits among shelves of maps, eyes narrowed from a lifetime of fine work, fingers stained with ink. He asks which roads you've travelled, then unrolls an unfinished map before you: “The scribes pay whoever completes their maps, and I sell to whoever needs them. So which is it: selling what you know, or buying what you don't?”")
        cond(nodeKind(NodeKind.CITY, NodeKind.TOWN, NodeKind.GREAT_MARKET))
        art = "town"
        choice("نشتري نسخة من خرائطه", "Buy a copy of his maps") {
            requires(gold(45))
            outcome("نسخ لك الدروب القريبة بخط دقيق، ودلّك على أسواق لم تسمع بها من قبل.", "He copied the nearby roads for you in a fine hand and pointed out markets you'd never heard of.") { gold(-45); reveal(3); rep("scribes", 2) }
        }
        choice("نبيعه ما نعرفه من الدروب", "Sell him what we know of the roads") {
            check(Skill.NAVIGATION, 3)
            success("وصفت له الآبار والثنايا بدقة أدهشته، فدفع لك وكتب اسمك في هامش الخريطة.", "You described the wells and passes so precisely he was astonished; he paid you and wrote your name in the map's margin.") { gold(40); rep("scribes", 5) }
            failure("تبيّن أن نصف ما تعرفه مدوّن عنده، ونصفه الآخر خطأ. دفع لك قليلًا من باب الأدب.", "Half of what you knew he already had, and the other half was wrong. He paid you a little, out of courtesy.") { gold(10) }
        }
        choice("نريه خريطة نجومنا", "Show him our star chart") {
            requires(item("star_chart"))
            outcome("تأمّل خريطة نجومك طويلًا، ثم نسخ منها ما ينقصه، وأعطاك بالمقابل خرائط الدروب القريبة.", "He studied your star chart for a long while, copied what he lacked, and gave you maps of the nearby roads in return.") { reveal(4); rep("scribes", 4) }
        }
        choice("نشكره ونمضي", "Thank him and go") {
            outcome("ودّعك وهو يتمتم بأسماء آبار لم ترها قط.", "He bade you farewell, muttering the names of wells you've never seen.")
        }
    },
    event("town_crooked_scales", Trigger.TOWN) {
        title("الميزان المائل", "The Crooked Scales")
        text("عند ميزان السوق في {node} يقف وزّان سمين كثير الابتسام. تلاحظ أن كفّته تميل قليلًا حين يضع بضاعتك، وتستقيم حين يضع بضاعة غيرك. التاجر الذي خلفك يتنحنح ويهمس: «الكل يدري، بس محد يتكلم. هذا ولد أخت شيخ السوق». والوزّان ما زال يبتسم، ويده على الكفّة.",
            "At the market scales in {node} stands a plump weigher who smiles a great deal. You notice his pan tips a little when your goods go on, and sits level for everyone else's. The trader behind you clears his throat and whispers: “Everyone knows, nobody says. He's the market master's nephew.” The weigher is still smiling, one hand resting on the pan.")
        cond(cargoAtLeast(5))
        art = "market"
        choice("نطلب إعادة الوزن بميزاننا", "Demand a reweigh on our own scales") {
            check(Skill.TRADE, 3)
            success("أخرجت ميزانك ووزنت أمام الناس. احمرّ الوزّان وصحّح الحساب، وتقدّم تجار آخرون يطالبون بحقوقهم.", "You brought out your own scales and weighed in front of everyone. The weigher flushed and corrected the sum, and other traders stepped up to demand theirs.") { gold(35); repLocal(4) }
            failure("قال الوزّان إن ميزانك هو المائل، وصدّقه أهل السوق. دفعت الحساب ومضيت.", "The weigher said your scales were the crooked ones, and the market believed him. You paid up and left.") { gold(-15) }
        }
        choice("نشكوه إلى شيخ السوق", "Report him to the market master") {
            outcome("وبّخ الشيخ ابن أخته أمامك وأعاد إليك حقك، لكن نظرات العائلة لن تكون ودودة بعد اليوم.", "The master scolded his nephew in front of you and returned what you were owed, but the family's looks won't be friendly from now on.") { gold(15); repLocal(-2) }
        }
        choice("ندفع ونسكت", "Pay and keep quiet") {
            outcome("خسرت قليلًا وكسبت يومًا بلا مشاكل. أحيانًا يكون هذا الربح الوحيد المتاح.", "You lost a little and gained a day without trouble. Sometimes that's the only profit going.") { gold(-15) }
        }
    },
    event("town_spice_merchant", Trigger.TOWN) {
        title("تاجرة البهار", "The Spice Merchant")
        text("أم حمد تدير أكبر دكان بهار في {node}، ودفاترها أدق من دفاتر الصيارفة. تراقب قافلتك من خلف أكياس الفلفل ثم تشير إليك: «أبي ناقل أمين لشحنة بعيدة. الأجر زين، والشرط واحد: لا تفتح كيس، ولا تتأخر يوم». وابنها الصغير جالس على الميزان يعدّ الحبات بصوت عالٍ.",
            "Umm Hamad runs the biggest spice shop in {node}, and her ledgers are tidier than any money-changer's. She studies your caravan from behind sacks of pepper, then points: “I need an honest carrier for a long-haul shipment. The pay's good and there's one condition: don't open a sack, and don't be a day late.” Her little son sits on the scales counting peppercorns out loud.")
        cond(nodeKind(NodeKind.CITY, NodeKind.PORT, NodeKind.GREAT_MARKET))
        art = "market"
        choice("نقبل شحنتها", "Take her shipment") {
            outcome("سلّمتك الشروط مكتوبة، وراجعتها معك مرتين حرفًا حرفًا.", "She handed you the terms in writing and went over them with you twice, word by word.") { offerContract("spice_consignment"); repLocal(2) }
        }
        choice("نشتري منها بالجملة", "Buy wholesale from her") {
            requires(gold(80))
            check(Skill.TRADE, 3)
            success("ساومتك حتى ابتسمت، ثم باعتك بسعر لا تعطيه إلا لمن تحترمه.", "She haggled until she smiled, then sold to you at a price she gives only to people she respects.") { gold(-80); good("pepper", 6) }
            failure("خرجت من الدكان وقد دفعت السعر كاملًا، ولا تدري كيف حدث ذلك.", "You walked out having paid full price, with no idea how it happened.") { gold(-80); good("pepper", 4) }
        }
        choice("نسألها إلى أين تتجه الأسعار", "Ask her where spice prices are headed") {
            check(Skill.LORE, 2)
            success("قالت جملة واحدة تساوي يومًا من التجارة، ثم عادت إلى دفترها.", "She said one sentence worth a day of trading, then went back to her ledger.") { rumor(GoodCategory.SPICE, true) }
            failure("قالت: «الأسعار مثل الريح، اسأل الريح». وضحك ابنها.", "She said: “Prices are like the wind. Go ask the wind.” Her son giggled.")
        }
        choice("نحيّيها ونمضي", "Greet her and move on") {
            outcome("ردّت التحية دون أن ترفع عينها عن الدفتر.", "She returned your greeting without looking up from her ledger.")
        }
    },
    event("town_camel_bargain", Trigger.TOWN) {
        title("ناقة بسعر مغرٍ", "A Camel at a Bargain")
        text("في سوق الإبل بـ{node} يعرض دلّال ناقة حمراء بأقل من نصف ثمنها، ويقسم أنها «بنت أصايل» وأن صاحبها مسافر على عجل. الناقة واقفة بسكون أكثر مما ينبغي، والدلّال يقف بينك وبين قوائمها الخلفية كلما اقتربت. وجمّالو النقابة يراقبون من بعيد بابتسامة من يعرف.",
            "In the camel market of {node}, a dealer is offering a red she-camel at less than half her worth. He swears she's “of noble blood” and her owner is leaving in a hurry. The camel stands a little too still, and the dealer keeps stepping between you and her hind legs whenever you get close. Guild cameleers watch from a distance, smiling knowingly.")
        cond(nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.GREAT_MARKET))
        art = "market"
        choice("نفحص قوائمها بأنفسنا", "Check her legs ourselves") {
            requires(gold(80))
            check(Skill.ANIMALS, 3)
            success("أزحت الدلّال جانبًا فوجدت جرحًا مخفيًا تحت الحناء. خفّض السعر إلى الربع مرتبكًا، وضحك الجمّالون وأثنوا عليك عند النقابة.", "You eased the dealer aside and found a wound hidden under henna. Flustered, he dropped the price to a quarter, and the cameleers laughed and spoke well of you to the guild.") { gold(-40); camels(1, "humr"); rep("cameleers", 4) }
            failure("لم تجد عيبًا فاشتريتها. وفي اليوم التالي بدأت تعرج.", "You found nothing wrong, so you bought her. The next day she started limping.") { gold(-80); camels(1, "humr"); camelHealth(-8) }
        }
        choice("يفحصها جمّالنا", "Let our cameleer look her over") {
            requires(role(Role.CAMELEER), gold(40))
            outcome("نظرة واحدة من جمّالكم كشفت الجرح المدهون بالحناء. اشتريتموها بربع الثمن، ومع الراحة والعلاج ستشفى.", "One look from your cameleer exposed the henna-smeared wound. You bought her for a quarter of the price, and with rest and care she'll mend.") { gold(-40); camels(1, "humr"); rep("cameleers", 5) }
        }
        choice("نشتريها كما هي", "Buy her as she is") {
            requires(gold(80))
            outcome("دفعت الثمن وقدت الناقة. أخبرتك خطوتها الأولى بما أخفاه الدلّال، والجمّالون يضحكون.", "You paid and led her off. Her first step told you what the dealer had hidden, and the cameleers chuckled.") { gold(-80); camels(1, "humr"); camelHealth(-10); rep("cameleers", -2) }
        }
        choice("نتركها", "Walk away") {
            outcome("قلت للدلّال إن العجلة تخص صاحب الناقة لا أنت. وابتسم لك أحد الجمّالين موافقًا.", "You told the dealer the hurry belongs to the owner, not to you. One of the cameleers gave you an approving smile.") { rep("cameleers", 1) }
        }
    },
)
