package qafila.content.events

import qafila.dsl.*
import qafila.model.*

/** Events on sea lanes (Pearl Coast region). */
val SEA_EVENTS = listOf(
    event("sea_fog_bank", Trigger.SEA) {
        title("ضباب على الماء", "Fog on the Water")
        text("ابتلع ضباب أبيض السنبوك حتى ما عاد النوخذة يرى مقدّمته. يضرب البحّارة الطبل ببطء كي لا تصطدم السفن، والإبل على السطح تئن من الرطوبة.",
            "A white fog swallows the dhow until the captain can't see his own bow. The sailors beat a slow drum so no boat runs into another, and the camels on deck groan in the damp.")
        art = "sea"
        choice("نُلقي المرساة وننتظر", "Drop anchor and wait") {
            outcome("انقشع الضباب عصر اليوم التالي. تأخرتم، لكن السفينة سليمة.", "The fog lifted the next afternoon. You're late, but the ship is whole.") { days(1); water(-3) }
        }
        choice("يهدينا الدليل بالنجوم والريح", "Let the guide steer by wind and memory") {
            check(Skill.NAVIGATION, 3)
            success("[[قرأ|قرأت]] {actor} اتجاه الموج كما يُقرأ كتاب. خرجتم من الضباب على الطريق تمامًا.", "{actor} read the swell like a book. You came out of the fog dead on course.") { morale(4) }
            failure("ضللتم ساعات حتى سمعتم ديكة جزيرة لا تعرفونها. عدتم إلى الطريق بعد يوم.", "You drifted for hours until you heard the roosters of an unknown island. Back on course a day later.") { days(1); water(-4) }
        }
    },
    event("sea_becalmed", Trigger.SEA) {
        title("ركود الريح", "Becalmed")
        cond(season(SeasonPhase.QAYZ, SeasonPhase.SPRING))
        text("سقطت الريح فجأة، وتدلّى الشراع كثوب مبلول. الحر يلسع والماء في القِرب يسخن، والنوخذة يرمق السماء: «يا ريح، تعالي».",
            "The wind dies all at once and the sail hangs like a wet robe. The heat stings, the water in the skins grows warm, and the captain eyes the sky. “Come on, wind.”")
        art = "sea"
        choice("نجدّف بالمجاديف", "Take to the oars") {
            outcome("جدّف الجميع حتى تشققت الأكف. وصلتم أبطأ لكن دون أن تفقدوا يومًا.", "Everyone rowed until their palms blistered. Slower, but you didn't lose a day.") { morale(-4); water(-4) }
        }
        choice("نغنّي للريح مع البحّارة", "Sing up the wind with the sailors") {
            outcome("علا النهّام بموّال طويل، وردّ البحّارة. وقبل المغيب هبّت نسمة كأنها سمعت.", "The ship's singer raised a long chant and the sailors answered. Before sunset a breeze arrived, as if it had been listening.") { days(1); morale(8) }
        }
    },
    event("sea_dolphins", Trigger.SEA) {
        title("دلافين تسابق السنبوك", "Dolphins Racing the Dhow")
        text("قفزت دلافين حول المقدّمة، تسابق السفينة وتغطس وتعود. ضحك الرجال كالأطفال، حتى أكثرهم عبوسًا.",
            "Dolphins leap around the bow, racing the ship, diving and returning. The crew laugh like children — even the grumpiest of them.")
        art = "sea"
        choice("نستمتع بالمشهد", "Enjoy the sight") {
            outcome("يوم يُحكى في المجالس طويلًا.", "A day to be retold in many a majlis.") { morale(8) }
        }
        choice("نتبعها؛ يقولون إنها تدلّ على المغاص", "Follow them — they say they lead to pearl beds") {
            check(Skill.LORE, 3)
            success("قادتكم إلى ضحل صافٍ. غاص الرجال قليلًا وعادوا بدانة.", "They led you to clear shallows. The crew dived briefly and came back with a pearl.") { good("pearls", 1); days(1) }
            failure("كانت الدلافين تلعب فقط. ضاع نصف يوم وضحك النوخذة.", "The dolphins were only playing. Half a day lost, and the captain laughed.") { days(1) }
        }
    },
    event("sea_squall", Trigger.SEA) {
        title("عاصفة مفاجئة", "A Sudden Squall")
        cond(weather(Weather.WINDY, Weather.RAIN, Weather.SANDSTORM))
        text("اسودّ الأفق خلال دقائق، وضرب الموج جانب السنبوك. الإبل تتمايل على السطح، والحبال تصرخ، والنوخذة يصيح: «ثبّتوا الحمولة!»",
            "The horizon blackens in minutes and waves slam the dhow's side. Camels stagger on deck, ropes shriek, and the captain bellows: “Lash down the cargo!”")
        art = "storm"
        choice("نثبّت الحمولة والإبل", "Secure cargo and camels") {
            check(Skill.ANIMALS, 3)
            success("[[هدّأ|هدّأت]] {actor} الإبل وشدّ الرجال الحبال. مرّت العاصفة دون خسارة.", "{actor} calmed the camels while the crew hauled the ropes. The squall passed with no loss.") { morale(3) }
            failure("انزلق حمل إلى البحر قبل أن تُشدّ الحبال.", "A load slid overboard before the ropes held.") { loseCargoPct(10); camelHealth(-8) }
        }
        choice("نرمي بعض الحمل لنخفّف السفينة", "Jettison some cargo to lighten the ship") {
            outcome("خفّت السفينة فنجت سريعًا من الموج، لكن البحر أخذ نصيبه.", "Lighter, the ship rode the waves out quickly — but the sea took its share.") { loseCargoPct(6) }
        }
    },
    event("sea_pirate_sail", Trigger.SEA) {
        title("شراع أسود", "A Black Sail")
        cond(minDay(10))
        text("من خلف جزيرة صغيرة يخرج شراع داكن ويتجه نحوكم بسرعة. يشدّ النوخذة لحيته: «ما هم صيادين يا جماعة».",
            "From behind a small island a dark sail emerges and heads your way fast. The captain tugs his beard. “Those aren't fishermen, friends.”")
        art = "sea"
        choice("نسابق الريح إلى الضحل", "Race the wind into the shallows") {
            check(Skill.NAVIGATION, 3)
            success("دخلتم ضحلًا لا تعبره سفينتهم الثقيلة. وقفوا يلعنون من بعيد.", "You slipped into shallows their heavy ship couldn't cross. They cursed you from afar.") { morale(5) }
            failure("لحقوا بكم قبل الضحل.", "They caught you before the shallows.") { encounter("pirates_dhow") }
        }
        choice("نرفع راية طوائف الغوص", "Raise the Pearl-Divers' Guild pennant") {
            requires(rep("coast_guild", 20))
            outcome("رأوا الراية فانعطفوا بعيدًا. للطوائف أسنان في هذه المياه.", "They saw the pennant and veered away. The guild has teeth in these waters.") { rep("coast_guild", 2) }
        }
        choice("نستعد لاستقبالهم", "Prepare to meet them") {
            outcome("وقف الحراس على الحافة والسيوف بأيديهم.", "Your guards lined the rail, blades in hand.") { encounter("pirates_dhow") }
        }
    },
    event("sea_passing_sambuk", Trigger.SEA) {
        title("سنبوك عابر", "A Passing Sambuk")
        text("يقترب سنبوك تاجر ويرمي البحّارة حبلًا: «عندنا هيل وأرز من الهند، وناقصنا تمر وماء. نتبادل على الماء؟»",
            "A trading sambuk draws alongside and its sailors toss a line. “We've cardamom and rice from India, and we're short of dates and water. Trade on the water?”")
        art = "sea"
        choice("نقايض تمرًا بهيل", "Swap dates for cardamom") {
            requires(hasGood("dates", 15))
            outcome("مقايضة رابحة في عرض البحر.", "A profitable swap in open water.") { good("dates", -15); good("cardamom", 6) }
        }
        choice("نبيعهم ماءً بثمن طيب", "Sell them water at a good price") {
            requires(waterAtLeast(25))
            outcome("دفعوا ذهبًا مقابل الماء العذب، وشكروا كأنكم أنقذتموهم.", "They paid in gold for sweet water and thanked you as if you'd saved them.") { water(-12); gold(45) }
        }
        choice("نتبادل الأخبار ونمضي", "Swap news and sail on") {
            outcome("أخبروكم عن أسعار المرافئ البعيدة.", "They told you the prices in distant ports.") { rumor(GoodCategory.SPICE, true) }
        }
    },
    event("sea_flying_fish", Trigger.SEA) {
        title("سمك طائر", "Flying Fish")
        text("عند الفجر تقفز أسراب السمك الطائر فوق الموج، ويسقط بعضها على السطح. الطبّاخ يفرك يديه.",
            "At dawn shoals of flying fish skip over the waves, and some land on the deck. The cook rubs their hands together.")
        art = "sea"
        choice("نجمعها للغداء", "Gather them for lunch") {
            outcome("غداء مشوي على الفحم، والإبل تنظر بحسد.", "Lunch grilled over coals while the camels look on enviously.") { food(8); morale(4) }
        }
        choice("نجففها للطريق", "Dry them for the road") {
            requires(role(Role.COOK))
            outcome("[[ملّحها|ملّحتها]] {actor} [[وجففها|وجففتها]] بمهارة: مؤونة أيام.", "{actor} salted and dried them expertly: provisions for days.") { food(12) }
        }
    },
    event("sea_turtle_beach", Trigger.SEA) {
        title("شاطئ السلاحف", "Turtle Beach")
        text("يمرّ السنبوك بشاطئ رملي صغير تغطيه آثار السلاحف. صغار تشقّ الرمل نحو البحر، والنوارس تحوم فوقها.",
            "The dhow passes a small sandy beach crisscrossed with turtle tracks. Hatchlings dig toward the sea while gulls wheel overhead.")
        art = "coast"
        choice("نطرد النوارس حتى تصل الصغار", "Chase off the gulls till the hatchlings reach the water") {
            outcome("وقفتم ساعة تلوّحون بالعمائم. وصل الصغار إلى الموج، وقلوبكم معها.", "You spent an hour waving headcloths. The hatchlings reached the surf, and your hearts went with them.") { morale(7); rep("coast_guild", 2) }
        }
        choice("نكمل الإبحار", "Sail on") {
            outcome("مضيتم. الطبيعة تعرف شغلها.", "You sailed on. Nature knows its business.") { }
        }
    },
    event("sea_reef_scrape", Trigger.SEA) {
        title("حيد مرجاني", "A Coral Reef")
        text("صوت احتكاك طويل تحت القاع: حيد مرجاني لم يره أحد. تسرّب الماء من شقّ صغير، والنوخذة يصيح على البحارة.",
            "A long scraping sound under the hull: a reef no one saw. Water seeps through a small crack, and the captain shouts at the sailors.")
        art = "sea"
        choice("نسدّ الشقّ بالقار والليف", "Plug the crack with pitch and fibre") {
            check(Skill.PROVISION, 2)
            success("سُدّ الشقّ بإتقان، وواصلتم.", "The crack was sealed neatly and you sailed on.") { }
            failure("تسرب الماء إلى بعض الأحمال قبل السدّ.", "Water reached some of the cargo before the plug held.") { loseCargoPct(5) }
        }
        choice("نتجه لأقرب جزيرة للإصلاح", "Make for the nearest island to repair") {
            outcome("يوم كامل على الرمل حتى أُصلح القارب.", "A full day on the sand while the boat was mended.") { days(1) }
        }
    },
    event("sea_diver_find", Trigger.SEA) {
        title("محارة عند المرساة", "An Oyster on the Anchor")
        text("عند رفع المرساة تخرج معها كتلة محار عالقة. يمدّها البحّار إليك ضاحكًا: «نصيب التاجر!»",
            "As the anchor is hauled up, a clump of oysters comes with it. A sailor hands it to you, laughing. “The merchant's share!”")
        art = "sea"
        choice("نفتحها كلها", "Open them all") {
            check(Skill.LORE, 1)
            success("في واحدة منها دانة صغيرة صافية!", "One of them holds a small, clear pearl!") { good("pearls", 1); morale(5) }
            failure("محار فارغ ولحم طيب للعشاء.", "Empty shells — but good meat for supper.") { food(3) }
        }
        choice("نعطيها للبحّار", "Give them to the sailor") {
            outcome("فرح البحّار وأخبر النوخذة عن كرمك. أكرمك أهل السفينة بقية الرحلة.", "The sailor was delighted and told the captain of your generosity. The crew treated you royally for the rest of the voyage.") { morale(4); rep("coast_guild", 3) }
        }
    },
    event("sea_nahham_song", Trigger.SEA) {
        title("موّال النهّام", "The Ship-Singer's Chant")
        text("مع المغيب يقف نهّام السفينة ويرفع صوته بموّال عن الغوص والفراق والعودة. تصمت الأمواج كأنها تسمع، والإبل تهدأ.",
            "At sunset the ship's singer rises and lifts his voice in a chant of diving, parting and homecoming. The waves seem to hush to listen, and even the camels settle.")
        art = "sea"
        choice("نردّد معه", "Join the refrain") {
            outcome("ردّد الجميع حتى الليل. رحلة تُنسي التعب.", "Everyone sang the refrain into the night. A voyage that made you forget your weariness.") { morale(9) }
        }
        choice("نكرم النهّام", "Reward the singer") {
            outcome("أخذ النهّام الدنانير ورفع موّالًا باسم قافلتك.", "The singer took the coins and raised a chant in your caravan's name.") { gold(-10); morale(6); rep("coast_guild", 2) }
        }
    },
    event("sea_island_spring", Trigger.SEA) {
        title("عين في جزيرة", "A Spring on an Island")
        text("يشير النوخذة إلى جزيرة صخرية: «فيها عين ماء عذب، يعرفها أهل البحر فقط». القِرب ناقصة، والجزيرة خارج الطريق قليلًا.",
            "The captain points to a rocky islet. “There's a freshwater spring there — only sea folk know it.” The skins are low, and the islet is a little off course.")
        art = "coast"
        choice("نملأ القِرب من العين", "Fill the skins at the spring") {
            outcome("ماء بارد عذب بين الصخور. امتلأت القِرب.", "Cold sweet water among the rocks. The skins are full.") { water(20); days(1) }
        }
        choice("نكمل، فالماء يكفي", "Sail on — we have enough") {
            outcome("واصلتم دون توقف.", "You sailed on without stopping.") { }
        }
    },
)
