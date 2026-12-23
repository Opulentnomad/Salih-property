package qafila.content.events

import qafila.dsl.*
import qafila.model.*

val CORE_EVENTS = listOf(
    event("inspection", Trigger.CHAIN) {
        title("تفتيش عند البوابة", "Inspection at the Gate")
        text("أوقف حرس {faction} القافلة عند البوابة. أحدهم يتحسس الأحمال ويرفع حاجبه: في حمولتك ما يُمنع دخوله هنا.",
            "Guards of {faction} halt the caravan at the gate. One pats down the packs and raises an eyebrow: you carry goods banned here.")
        once = false
        art = "town"
        choice("ندسّ في يده شيئًا", "Slip something into his palm") {
            outcome("ابتسم الحارس ابتسامة من يعرف الثمن، ولوّح لكم بالمرور.", "The guard smiled the smile of a man who knows the price and waved you through.") { payContraband(20) }
        }
        choice("نجادله بالحسنى", "Talk our way through") {
            check(Skill.TRADE, 3)
            success("أقنعتهم أن البضاعة عابرة لا تُباع هنا. مضيتم بسلام.", "You convinced them the goods were only passing through. You went on in peace.") { }
            failure("لم ينفع الكلام. صودرت البضاعة وغُرّمت.", "Words failed. The goods were seized and you were fined.") { confiscate(25) }
        }
        choice("نسلّم البضاعة طوعًا", "Hand the goods over") {
            outcome("سلّمت الممنوعات دون جدال. رقّ قلب الحرس فلم يغرّموك.", "You surrendered the contraband without a fuss. The guards softened and waived the fine.") { confiscate(0); repLocal(4) }
        }
    },
    event("lone_traveller", Trigger.TRAVEL) {
        title("عابر سبيل", "A Lone Traveller")
        text("على حافة الدرب رجل يلوّح بعمامته. قربته فارغة وشفتاه متشققتان.", "At the road's edge a man waves his headcloth. His waterskin is empty and his lips are cracked.")
        choice("نسقيه ونحمله معنا", "Give him water and a ride") {
            outcome("شرب حتى ارتوى، ثم أخبرك عن درب مختصر يعرفه.", "He drank his fill, then told you of a shortcut he knows.") { water(-3); morale(4); reveal(2) }
        }
        choice("نعطيه ماءً ونمضي", "Leave him some water and move on") {
            outcome("دعا لك بالسلامة وتابع طريقه.", "He wished you safe roads and went his way.") { water(-2); morale(1) }
        }
        choice("لا ماء عندنا يزيد", "We have no water to spare") {
            outcome("نظر إليك طويلًا. صمتت القافلة بقية اليوم.", "He looked at you for a long time. The caravan was quiet the rest of the day.") { morale(-4) }
        }
    },
)
