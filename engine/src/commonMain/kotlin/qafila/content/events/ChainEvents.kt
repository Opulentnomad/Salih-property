package qafila.content.events

import qafila.dsl.*
import qafila.model.*

/** Follow-ups for multi-part storylines started in the travel and town event sets. */
val CHAIN_EVENTS = listOf(
    event("chain_land_terrace_harvest", Trigger.CHAIN) {
        title("موسم القطاف", "Harvest Time")
        text("يلحق بكم صبي من أسرة المدرّج الذي بنيتموه معهم، يلهث ويلوّح بصرّة: «جدّي يقول البن نضج على الجدار الجديد، وأول القطفة لكم». وفي الصرّة حبّات حمراء تفوح منها رائحة الجبل.",
            "A boy from the terrace family you helped catches up with you, panting and waving a bundle. “Grandpa says the coffee ripened on the new wall, and the first picking is yours.” Inside are red cherries that smell of the mountain.")
        art = "mountain"
        choice("نقبلها شاكرين", "Accept it with thanks") {
            outcome("حملتم البن ودعوات الأسرة. قال {actor}: «هذي أطيب قهوة بنشربها، لأنها من تعبنا».", "You carried off the coffee and the family's blessings. {actor} said, “This'll be the best coffee we ever drink — we sweated for it.”") { good("coffee", 8); morale(6); rep("highland_clans", 4) }
        }
        choice("نرد الهدية ونطلب دعوة للضيافة", "Return the gift and ask to be their guests instead") {
            outcome("ضحك الصبي وقادكم إلى بيت الأسرة. عشاء وحكايات، وفي الصباح وصفوا لكم دربًا مختصرًا بين المدرجات.", "The boy laughed and led you to the family home. Dinner and stories — and in the morning they described a shortcut through the terraces.") { days(1); food(6); morale(8); reveal(2); rep("highland_clans", 6) }
        }
    },
    event("chain_land_pearl_returns", Trigger.CHAIN) {
        title("وفاء غوّاص", "A Diver Keeps His Word")
        text("عند منعطف الدرب يقف جاسم الغوّاص بثوب نظيف هذه المرة. «ما نسيتك يا تاجر،» يقول ويمد يده بصرّة صغيرة. «بعت ما بعت، وسدّدت ما عليّ، وهذا نصيبك».",
            "At a bend in the road stands Jasim the diver, in a clean robe this time. “I didn't forget you, merchant,” he says, holding out a small pouch. “I sold what I sold, paid what I owed — and this is your share.”")
        art = "coast"
        choice("نأخذ نصيبنا", "Take your share") {
            requires(flag("land_pearl_lent"))
            outcome("في الصرّة دانة صغيرة وأربعون دينارًا ردًّا للدين. ابتسم جاسم: «والدانة فوق البيعة».", "The pouch holds a small pearl and forty dinars to repay the debt. Jasim grinned: “The pearl's on top of the bargain.”") { gold(40); good("pearls", 1); rep("coast_guild", 4) }
        }
        choice("نشكره ونطلب منه خبرًا بدل المال", "Thank him and ask for news instead of coin") {
            outcome("همس لك بأسعار اللؤلؤ في المرافئ القريبة، وبمن يشتري ومن يبيع. خبر الغوّاص أثمن من صرّته.", "He whispered the pearl prices in the nearby ports, and who's buying and who's selling. A diver's news is worth more than his pouch.") { rumor(GoodCategory.SEA, true); reveal(1); rep("coast_guild", 3) }
        }
        choice("نقبل ما يعطي", "Accept whatever he offers") {
            outcome("أعطاك دانة صغيرة مستديرة، وقال إن أمه تدعو لك كل ليلة.", "He gave you a small round pearl, and said his mother prays for you every night.") { good("pearls", 1); morale(4) }
        }
    },
    event("chain_land_mare_owner", Trigger.CHAIN) {
        title("صاحب الفرس الكميت", "The Bay Mare's Owner")
        text("فارس على جمل أصيل يعترض طريقكم ويحدق في الفرس التي داويتموها. ينزل ويمسح على عنقها، ثم يلتفت إليك: «هذه بنت مربطي، ضاعت في العجاج. وش تطلب فيها؟»",
            "A rider on a fine camel blocks your path and stares at the mare you nursed. He dismounts, strokes her neck, then turns to you: “She's from my own stable — lost in the sandstorm. What do you want for her?”")
        art = "road"
        choice("نردها دون مقابل", "Return her, asking nothing") {
            outcome("أطرق الفارس لحظة ثم قال: «أهل الخيل ما ينسون». ذاع خبر كرمك بين مربي الخيل وأهل البادية.", "The rider bowed his head a moment. “Horse folk don't forget.” Word of your generosity spread among the breeders and the desert clans.") { rep("sand_tribes", 8); morale(5); renown(3) }
        }
        choice("نطلب أجر العلاج والعلف", "Ask for the cost of care and fodder") {
            outcome("دفع دون جدال وزاد عليه: «من داوى فرسي ما يطلع خسران».", "He paid without argument and added more: “Whoever nursed my mare won't leave out of pocket.”") { gold(90); rep("sand_tribes", 3) }
        }
        choice("نساومه على ثمن كامل", "Haggle for a full price") {
            check(Skill.TRADE, 4)
            success("ضحك من جرأتك ودفع ثمنًا محترمًا، لكنه لم يبتسم بعدها.", "He laughed at your nerve and paid a decent price — though he didn't smile again.") { gold(180); rep("sand_tribes", -3) }
            failure("احمرّ وجهه: «تبيعني بنتي؟» أخذ الفرس ورمى لك عشرة دنانير ومضى.", "His face reddened. “You'd sell me my own?” He took the mare, tossed you ten dinars and rode off.") { gold(10); rep("sand_tribes", -6) }
        }
    },
    event("chain_town_pearl_word", Trigger.CHAIN) {
        title("خبر من المغاص", "Word from the Pearl Banks")
        text("رسول من المرفأ يلحق بقافلتك ومعه كيس مختوم بشمع أزرق: عادت سفينة النوخذة الذي شاركته. «الموسم كان طيبًا،» يقول الرسول، «وهذي حصتك حسب الاتفاق».",
            "A messenger from the port catches up with your caravan, carrying a pouch sealed with blue wax: the captain you backed has come home. “It was a good season,” the messenger says. “Here's your share, as agreed.”")
        art = "sea"
        choice("نفتح الكيس", "Open the pouch") {
            requires(flag("pearl_share_big"))
            outcome("حصتك الكبيرة تلمع في كفك: دانتان وصرّة دنانير. المساومة أثمرت.", "Your larger share gleams in your palm: two pearls and a purse of dinars. The haggling paid off.") { good("pearls", 2); gold(120); rep("coast_guild", 3) }
        }
        choice("نستلم الحصة", "Take the share") {
            requires(flag("pearl_share"))
            outcome("دانة وثمانون دينارًا. ربح طيب من بحر لم تبتلّ فيه قدماك.", "One pearl and eighty dinars — a fine return from a sea you never set foot in.") { good("pearls", 1); gold(80); rep("coast_guild", 2) }
        }
        choice("نشكر الرسول ونكرمه", "Thank the messenger and reward him") {
            outcome("أكرمته بماء وزاد. حكى لك عن مغاص جديد لم يعرفه التجار بعد.", "You gave him water and food. He told you of a new pearl bank the traders haven't heard of yet.") { water(-2); food(-2); rumor(GoodCategory.SEA, false) }
        }
    },
    event("chain_town_wager_reckoning", Trigger.CHAIN) {
        title("ساعة الحساب", "The Reckoning")
        text("في دكان صرّاف مزدحم يفتح وكيل {rival} دفاتره بتأنٍّ مسرحي. التجار متحلقون، والصرّاف يمسك القلم: «الرهان مية دينار، والحكم للأرقام. هات دفاترك يا تاجر».",
            "In a crowded money-changer's shop, {rival}'s steward opens his ledgers with theatrical slowness. Traders crowd round; the money-changer holds the pen. “The wager is a hundred dinars, and the numbers decide. Your books, merchant.”")
        art = "market"
        choice("نعرض دفاترنا بثقة", "Lay out your ledgers with confidence") {
            requires(counterAtLeast("profitable_sales", 10))
            outcome("قلب الصرّاف صفحاتك ثم رفع حاجبيه: صفقاتك الرابحة أكثر بكثير. صفق التجار، واصفرّ وجه الوكيل.", "The money-changer turned your pages and raised his brows: far more profitable deals than your rival's. The traders applauded; the steward went pale.") { gold(200); rep("money_changers", 4); rep("great_market", 3); morale(6) }
        }
        choice("نجادل في طريقة الحساب", "Argue over how the sums are counted") {
            check(Skill.TRADE, 3)
            success("أقنعت الصرّاف أن يحسب الربح الصافي بعد الأجور، فانقلبت الكفة لصالحك.", "You persuaded the money-changer to count net profit after wages — and the scales tipped your way.") { gold(200); rep("money_changers", 2) }
            failure("لم يقتنع أحد. ذهب المال لوكيل {rival}، وذهبت معه شيء من هيبتك.", "Nobody was convinced. The money went to {rival}'s steward, and a little of your standing went with it.") { rep("great_market", -2); morale(-4) }
        }
        choice("نعترف بالخسارة بشرف", "Concede gracefully") {
            outcome("صافحت الوكيل أمام الجميع. خسرت الرهان، لكن التجار قالوا: «هذا تاجر يعرف يخسر».", "You shook the steward's hand in front of everyone. You lost the wager, but the traders said, “Now there's a merchant who knows how to lose.”") { rep("money_changers", 3); rep("great_market", 2) }
        }
    },
)
