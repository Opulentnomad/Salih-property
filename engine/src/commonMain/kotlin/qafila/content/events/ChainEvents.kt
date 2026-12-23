package qafila.content.events

import qafila.dsl.*
import qafila.model.*

/** Follow-ups for multi-part storylines started in the travel and town event sets. */
val CHAIN_EVENTS = listOf(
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
