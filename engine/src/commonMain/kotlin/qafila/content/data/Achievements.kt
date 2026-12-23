package qafila.content.data

import qafila.content.AchievementDef
import qafila.core.L

private fun a(id: String, ar: String, en: String, dar: String, den: String, renown: Int, hidden: Boolean = false) =
    AchievementDef(id, L(ar, en), L(dar, den), renown, hidden)

val ACHIEVEMENTS: List<AchievementDef> = listOf(
    a("first_charter", "الميثاق الأول", "First Charter", "أنجز العقد الكبير لأول مرة.", "Complete the grand contract for the first time.", 50),
    a("first_trade", "أول صفقة", "First Bargain", "بِع بضاعة بربح.", "Sell goods at a profit.", 5),
    a("win_normal", "تاجر الدروب", "Trader of the Roads", "أنجز العقد الكبير على الصعوبة العادية.", "Complete the grand contract on Normal.", 40),
    a("win_hard", "شيخ التجار", "Shaykh of Merchants", "أنجز العقد الكبير على الصعوبة الصعبة.", "Complete the grand contract on Hard.", 80),
    a("beat_rival", "الأسبق إلى الميثاق", "First to the Charter", "انتصر قبل أن يصل منافسك إلى الميثاق، وبثروة أكبر منه.", "Win before your rival reaches the charter, and richer than them.", 30),
    a("peacemaker", "صانع السلام", "Peacemaker", "أنجز موسمًا دون نصر قتالي واحد، مع ثلاث مواجهات انتهت بسلام.", "Win a season without a single combat victory, settling three encounters peacefully.", 40),
    a("silver_tongue", "لسان من فضة", "Silver Tongue", "أنهِ ٥ مواجهات بالتفاوض في موسم واحد.", "Settle 5 encounters by negotiation in one season.", 25),
    a("road_warden", "حارس الطريق", "Keeper of the Road", "انتصر في ٥ مواجهات في موسم واحد.", "Win 5 encounters in one season.", 25),
    a("swift_season", "على جناح الريح", "On the Wings of the Wind", "أنجز العقد الكبير قبل اليوم المئة.", "Complete the grand contract before day 100.", 40),
    a("last_minute", "في الرمق الأخير", "Down to the Wire", "أنجز العقد الكبير في آخر خمسة أيام من الموسم.", "Complete the grand contract in the season's final five days.", 20, hidden = true),
    a("fortune_5000", "صاحب الخمسة آلاف", "Five Thousand Dinars", "أنهِ موسمًا بصافي ثروة ٥٠٠٠ دينار.", "Finish a season worth 5,000 dinars.", 25),
    a("fortune_10000", "قارون الدروب", "Fortune of the Roads", "أنهِ موسمًا بصافي ثروة ١٠٠٠٠ دينار.", "Finish a season worth 10,000 dinars.", 60),
    a("pearl_baron", "بارون اللؤلؤ", "Pearl Baron", "بِع لؤلؤًا بقيمة ١٥٠٠ دينار في موسم واحد.", "Sell 1,500 dinars of pearls in one season.", 30),
    a("incense_road", "طريق اللبان", "The Incense Road", "اربح ٨٠٠ دينار من تجارة اللبان في موسم واحد.", "Earn 800 dinars of profit trading frankincense in one season.", 25),
    a("coffee_lord", "سيد البن", "Lord of Coffee", "اربح ٦٠٠ دينار من تجارة البن في موسم واحد.", "Earn 600 dinars of profit trading coffee in one season.", 20),
    a("shadow_trader", "تاجر الظل", "Shadow Trader", "بِع ٢٠ وحدة من بضاعة ممنوعة في أسواق تمنعها، في موسم واحد.", "Sell 20 units of contraband where it's banned, in one season.", 20, hidden = true),
    a("honest_ledger", "الدفتر النظيف", "A Clean Ledger", "أنجز موسمًا دون تهريب ولا مصادرة.", "Win a season without smuggling anything or being caught.", 25),
    a("contractor", "رجل العقود", "Man of His Word", "أنجز ٨ عقود في موسم واحد.", "Fulfil 8 contracts in one season.", 25),
    a("well_connected", "واسع الصلات", "Well Connected", "أنجز عقودًا لأربع طوائف مختلفة في موسم واحد.", "Fulfil contracts for four different factions in one season.", 20),
    a("explorer", "الرحّالة", "The Wanderer", "زر ٣٠ محطة مختلفة في موسم واحد.", "Visit 30 different stops in one season.", 25),
    a("ruin_seeker", "باحث الأطلال", "Seeker of Ruins", "استكشف ٣ أطلال في موسم واحد.", "Explore 3 ruins in one season.", 15),
    a("camel_lord", "صاحب الإبل", "Lord of Camels", "امتلك ١٠ إبل في وقت واحد.", "Own 10 camels at once.", 20),
    a("full_house", "بيت عامر", "A Full House", "اجمع ثمانية رجال في قافلتك.", "Gather eight crew in your caravan.", 15),
    a("beloved", "محبوب الديار", "Beloved of the Land", "ابلغ مكانة «مكانة» (٥٠) عند أي طائفة.", "Reach Honored standing (50) with any faction.", 20),
    a("friend_of_all", "صديق الجميع", "Friend to All", "ابلغ الودّ (٢٠) مع ست طوائف في موسم واحد.", "Be Friendly (20) with six factions in one season.", 30),
    a("wolf_truce", "صلح الذئب", "Truce with the Wolf", "ابلغ ٢٠ عند عصبة الذئب.", "Reach 20 with the Wolf Band.", 15, hidden = true),
    a("warden_friend", "رفيق الحرس", "Friend of the Wardens", "ابلغ ٥٠ عند حرس الدروب.", "Reach 50 with the Road Wardens.", 20),
    a("story_keeper", "حافظ الحكايات", "Keeper of Stories", "عِش حكايتَي ثلاثة من رجالك كاملة في موسم واحد.", "Live through both story beats of three crew members in one season.", 25),
    a("no_thirst", "لم نعطش يومًا", "Never Thirsty", "أنجز العقد الكبير دون يوم عطش واحد.", "Complete the grand contract without a single day of thirst.", 25),
    a("storm_rider", "راكب العجاج", "Storm Rider", "سِر خمسة أيام في العواصف الرملية في موسم واحد.", "Travel five days through sandstorms in one season.", 15),
    a("event_100", "سامع الحكايات", "Listener of Tales", "شاهد ١٠٠ حدث مختلف عبر مواسمك.", "Witness 100 different events across your seasons.", 30),
    a("event_200", "راوية الدروب", "Chronicler of the Roads", "شاهد ٢٠٠ حدث مختلف عبر مواسمك.", "Witness 200 different events across your seasons.", 60),
    a("many_caravans", "أهل كل قافلة", "Many Caravans", "أنجز العقد الكبير بأربع قوافل بدء مختلفة.", "Complete the grand contract with four different starting caravans.", 50),
    a("daily_regular", "زبون اليوم", "Daily Regular", "أنهِ خمسة مواسم يومية.", "Finish five daily seasons.", 20),
    a("hard_conditions", "على الشدائد", "Against the Odds", "انتصر على الصعوبة الصعبة مع شرطين أو أكثر من شروط الموسم.", "Win on Hard with two or more season conditions.", 80, hidden = true),
    a("conditions_3", "موسم الشروط", "Season of Trials", "انتصر مع ثلاثة شروط موسم أو أكثر.", "Win with three or more season conditions.", 40),
    a("master_merchant", "التاجر الحاذق", "Master Merchant", "اربح ٣٠٠٠ دينار من التجارة في موسم واحد.", "Earn 3,000 dinars of trade profit in one season.", 40),
    a("seasons_10", "عشرة مواسم", "Ten Seasons", "أنهِ عشرة مواسم.", "Finish ten seasons.", 30),
    a("debt_free", "ذمة بريئة", "Debt Free", "سدّد قرضًا من الصرّاف كاملًا.", "Repay a money-changer's loan in full.", 10),
    a("bargain_hunter", "صيّاد الصفقات", "Bargain Hunter", "اشترِ بأقل من نصف السعر المعتاد عشر مرات في موسم واحد.", "Buy at under half the usual price ten times in one season.", 15),
)
