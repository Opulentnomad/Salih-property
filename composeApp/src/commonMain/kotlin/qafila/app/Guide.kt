package qafila.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import qafila.content.Content
import qafila.content.IntentType
import qafila.core.L
import qafila.model.Biome
import qafila.model.Difficulty
import qafila.model.Role
import qafila.model.SeasonPhase
import qafila.model.Weather
import qafila.sim.CombatMove
import qafila.sim.Standing
import kotlin.math.roundToInt

/**
 * «دليل القافلة» — the in-game guide. Every system of the game is explained here; tables are built from the
 * game's own data (terrain, weather, camels, roles, seasons, difficulties), so they never drift from the rules.
 */
object Guide {
    sealed class Block {
        class Para(val text: L) : Block()
        class Bullets(val items: List<L>) : Block()
        class Table(val head: List<L>, val rows: List<List<L>>) : Block()
        class Heading(val text: L) : Block()
    }

    class Topic(val id: String, val icon: String, val title: L, val blocks: () -> List<Block>)

    private fun num(v: Any) = L(v.toString(), v.toString())
    private fun pct(v: Double) = num("${(v * 100).roundToInt()}%")
    private fun p(ar: String, en: String) = Block.Para(L(ar, en))
    private fun h(ar: String, en: String) = Block.Heading(L(ar, en))
    private fun b(vararg items: Pair<String, String>) = Block.Bullets(items.map { L(it.first, it.second) })

    private fun described(name: L, desc: L) = L("${name.ar} — ${desc.ar}", "${name.en} — ${desc.en}")

    private val intentDesc = mapOf(
        IntentType.ATTACK to L("يضرب حارسًا، أو سيّد القافلة إن لم يكن حرّاس.", "strikes a guard, or the caravan master if there are none."),
        IntentType.HEAVY_ATTACK to L("ضربة أشد، وقد لا يقوم من يسقط بها.", "a harder blow; whoever falls to it may not rise."),
        IntentType.RAID_CARGO to L("ينهب شيئًا من الحمولة.", "plunders part of your cargo."),
        IntentType.MAIM_CAMELS to L("يجرح جملًا، وقد يقتله.", "wounds a camel, and may kill it."),
        IntentType.INTIMIDATE to L("يُضعف معنويات رجالك.", "saps your people's morale."),
        IntentType.DEMAND to L("ينتظر جوابك على مطلبه، ويغضب إن طال الانتظار.", "waits for your answer to its demand, and grows angry if you stall."),
        IntentType.BRACE to L("يتحصّن، فتضعف ضربتك القادمة.", "takes cover, so your next blow lands softer."),
        IntentType.CALL_HELP to L("يصله مدد يعيد بعض قوته.", "reinforcements restore some of its strength."),
        IntentType.PROWL to L("يتربّص، وتكون هجمته التالية أقوى.", "circles you; its next attack is stronger."),
    )

    private val moveDesc = mapOf(
        CombatMove.STRIKE to L("ضربة تُنقص قوة الخصم وعزيمته.", "a blow that cuts the enemy's strength and resolve."),
        CombatMove.VOLLEY to L("رشقة سهام (تحتاج قوسًا) تهزّ عزيمتهم.", "a volley of arrows (needs a bow) that shakes their resolve."),
        CombatMove.SHIELD to L("حارس يرفع الترس فتخفّ ضربتهم أو نهبهم القادم.", "a guard raises a shield, softening their next blow or raid."),
        CombatMove.INTIMIDATE to L("صيحة تكسر عزيمتهم.", "a war cry that breaks their resolve."),
        CombatMove.RALLY to L("ترفع معنويات رجالك وتداوي جراحًا خفيفة.", "lifts your people's morale and treats light wounds."),
        CombatMove.FEINT to L("مناورة تُضيّع حركتهم القادمة.", "a manoeuvre that wastes their coming move."),
        CombatMove.NEGOTIATE to L("فرصته ظاهرة على الزر؛ إن فشل غضبوا أكثر.", "its chance is on the button; if it fails they grow angrier."),
        CombatMove.BRIBE to L("ادفع المبلغ الظاهر (أو مؤونة للوحوش) فتنتهي المواجهة.", "pay the shown sum (or provisions, for beasts) and it's over."),
        CombatMove.FLEE to L("محاولة للإفلات؛ القافلة المثقلة قد تسقط شيئًا من حمولتها.", "try to slip away; a heavily loaded caravan may drop some cargo."),
        CombatMove.SURRENDER to L("تنازل عن جزء من الحمولة لتنهي المواجهة بلا دم.", "give up part of the cargo to end it without bloodshed."),
    )

    val topics: List<Topic> = listOf(
        Topic("basics", "🐪", L("الأساسيات", "The Basics")) {
            listOf(
                p("أنت صاحب قافلة على دروب الجزيرة. كل موسم رحلة كاملة قائمة بذاتها: تبدأ بقليل من الدنانير والإبل والرجال، وتنتهي حين ينقضي الموسم أو تُنجز العقد الكبير.",
                    "You lead a caravan on the roads of the Peninsula. Each season is a complete journey on its own: you start with a little money, a few camels and a small crew, and it ends when the season runs out or you fulfil the Grand Contract."),
                h("الهدف", "The goal"),
                p("«العقد الكبير» يظهر في زاوية الخريطة: قائمة بضائع تسلّمها في السوق الكبير، ثم رسم ميثاق تدفعه — كل ذلك قبل نهاية الموسم. أرباح التجارة هي ما يموّله.",
                    "The Grand Contract is shown in the corner of the map: a list of goods to deliver to the Great Market, then a charter fee to pay — all before the season ends. Your trading profits pay for it."),
                h("كيف تخسر", "How a season can end badly"),
                b("خمسة أيام عطش متتالية." to "Five days of thirst in a row.",
                    "أربعة عشر يومًا من الجوع." to "Fourteen days of hunger.",
                    "الإفلاس: دين لا تقدر عليه، أو عشرة أيام بلا شيء تتاجر به." to "Bankruptcy: a debt you can't cover, or ten days with nothing left to trade.",
                    "سقوط سيّد القافلة (المرض أو القتال)." to "The caravan master falls (sickness or combat).",
                    "انقضاء الموسم قبل العقد: لا تخسر كل شيء، فالنقاط تُحسب من ثروتك وما أنجزته." to "The season ends before the contract: not a total loss — you are scored on your wealth and progress."),
                h("طول الموسم", "Season length"),
                Block.Table(listOf(L("الصعوبة", "Difficulty"), L("الأيام", "Days"), L("الدنانير", "Starting coin")),
                    Difficulty.entries.map { listOf(it.label, num(it.seasonDays), pct(it.startGoldMul)) }),
            )
        },
        Topic("map", "🗺", L("الخريطة والسفر", "Map & Travel")) {
            listOf(
                p("المحطات: مدن وبلدات وواحات وآبار ومخيّمات وخانات وأطلال وعقبات وموانئ. اختر دربًا من «الدروب من هنا»، فيظهر لكل درب عدد الأيام والأرض والخطر والماء اللازم.",
                    "Stops are cities, towns, oases, wells, camps, khans, ruins, passes and ports. Pick a road under “Roads from here”: each shows its days, terrain, danger and the water it needs."),
                b("تمضي الأيام على الطريق، وقد يقطعها حدث أو مواجهة." to "Days pass on the road, and an event or encounter may interrupt.",
                    "عند الوصول تعرف أسعار المحطة وأسعار جيرانها." to "Arriving reveals the stop's prices and some of its neighbours'.",
                    "السرعة = الأرض × الطقس × أبطأ جمل × الحمولة × صحة الإبل، ويزيدها الدليل الماهر." to "Speed = terrain × weather × slowest camel × load × camel health, improved by a skilled guide.",
                    "كبّر الخريطة بإصبعين أو بعجلة الفأرة، واسحبها للتنقل." to "Zoom with two fingers or the mouse wheel; drag to move."),
                h("الأرض", "Terrain"),
                Block.Table(listOf(L("الأرض", "Terrain"), L("السرعة", "Speed"), L("شرب الماء", "Water use"), L("الخطر", "Danger")),
                    Biome.entries.map { listOf(it.label, pct(it.speed), pct(it.waterUse), num(it.danger)) }),
            )
        },
        Topic("supplies", "💧", L("الماء والمؤونة", "Water & Food")) {
            listOf(
                p("في الشريط العلوي: الماء والمؤونة مع عدد الأيام التي تكفيها بالاستهلاك الحالي. هذا أهم رقمين في اللعبة.",
                    "The top bar shows water and food, with how many days they'll last at the current rate. These are the two most important numbers in the game."),
                b("يشرب كل رجل وكل جمل كل يوم، ويزيد الشرب في الأرض الصعبة والحر والقيظ." to "Every person and camel drinks daily; harsh terrain, heat and high summer raise it.",
                    "سعة القِرب: ٢٤ + ١٨ لكل جمل." to "Waterskin capacity: 24 + 18 per camel.",
                    "الآبار والواحات والبلدات تبيع الماء، وكثير منها رخيص أو مجاني." to "Wells, oases and towns sell water; many are cheap or free.",
                    "المؤونة تُشترى من الأسواق، والطبّاخ يطيلها." to "Provisions are bought at markets; a cook makes them last longer.",
                    "الماء والمؤونة لهما وزن، فيُحسبان من الحمولة." to "Water and food have weight and count toward your load.",
                    "العطش يُضعف الجميع بسرعة، وخمسة أيام منه تُنهي الموسم." to "Thirst weakens everyone fast; five days of it ends the season."),
                h("قاعدة ذهبية", "Golden rule"),
                p("قبل أي درب، تأكد أن الماء يكفي الأيام المكتوبة على الدرب مع هامش يومين على الأقل.",
                    "Before any road, make sure your water covers the road's days with at least two days to spare."),
            )
        },
        Topic("camels", "📦", L("الإبل والحمولة", "Camels & Load")) {
            listOf(
                p("كل جمل يحمل وزنًا وحجمًا محددين. نسبة الحمولة في الشريط العلوي.", "Each camel carries a set weight and volume. Your load percentage is in the top bar."),
                b("فوق ١٠٠٪ تبطئ القافلة." to "Above 100% the caravan slows down.",
                    "فوق ١٦٠٪ لا تستطيع الرحيل: بِع في السوق، أو اترك شيئًا من القافلة ← الحمولة." to "Above 160% you can't set out: sell at a market, or leave something behind in Caravan → Load.",
                    "صحة الإبل تنقص في الدروب القاسية وتعود بالراحة، والجمّال يحفظها." to "Camel health drops on harsh roads and recovers with rest; a cameleer looks after it.",
                    "تُشترى الإبل وتُباع في البلدات التي فيها سوق إبل." to "Camels are bought and sold in towns with a camel market."),
                h("السلالات", "Breeds"),
                Block.Table(listOf(L("السلالة", "Breed"), L("الحمل", "Load"), L("السرعة", "Speed"), L("الثمن", "Price")),
                    Content.db.breeds.map { listOf(it.name, num(it.capacity.roundToInt()), pct(it.speed), num(it.price)) }),
            )
        },
        Topic("market", "⚖", L("السوق والأسعار", "Markets & Prices")) {
            listOf(
                p("لكل بضاعة سعر تشتري به وسعر تبيع به. ▼ تعني أنها رخيصة هنا، و▲ أنها غالية. «أفضل سعر معروف» يخبرك أين تبيعها بأعلى ثمن.",
                    "Each good has a price you buy at and a price you sell at. ▼ means it's cheap here, ▲ that it's dear. “Best known price” tells you where it sells highest."),
                b("كل وحدة تشتريها ترفع السعر قليلًا، وكل وحدة تبيعها تخفضه: قسّم الصفقات الكبيرة بين بلدات." to "Every unit you buy nudges the price up and every unit sold pushes it down: split big trades across towns.",
                    "الأسعار تعود ببطء إلى طبيعتها بعد صفقاتك." to "Prices drift slowly back to normal after your trades.",
                    "تعرف أسعار ما زرته وما حوله؛ والأسعار المعروفة تتقادم." to "You know the prices of places you've visited and around them; known prices grow stale.",
                    "المقهى (٣ دنانير) يعطيك شائعات عن أسعار وأحداث، وبعضها كاذب؛ تظهر درجة الثقة بكل شائعة." to "The coffeehouse (3 dinars) gives rumours about prices and happenings — some are false; each shows how credible it is.",
                    "بعض البضائع سريعة التلف أو قابلة للكسر." to "Some goods spoil or break on the road."),
            )
        },
        Topic("contracts", "📜", L("العقود", "Contracts")) {
            listOf(
                p("تعرض البلدات عقودًا في لوحتها: نقل بضاعة، أو جلبها، أو رسالة، أو حماية، أو استكشاف، أو مطاردة، أو إغاثة. لكل عقد مهلة ومكافأة ومكانة عند طائفة.",
                    "Towns post contracts on their board: deliver goods, procure them, carry a letter, escort, survey, hunt a band, or bring relief. Each has a deadline, a reward and standing with a faction."),
                b("أمانة العقد لا تُرمى ولا تُباع." to "Contract cargo can't be dumped or sold.",
                    "التخلي عن عقد يفشله وينقص المكانة." to "Abandoning a contract fails it and costs standing.",
                    "المكانة الوديّة عند طائفة تزيد مكافآت عقودها." to "Friendly standing with a faction raises its contract rewards.",
                    "بعض أنواع العقود تُفتح بالسمعة من شاشة السجلات." to "Some contract types are unlocked with renown in the Records screen."),
            )
        },
        Topic("grand", "🏛", L("العقد الكبير والمنافس", "The Grand Contract & the Rival")) {
            listOf(
                p("العقد الكبير يطلب بضائع بعينها في السوق الكبير. يجوز التسليم على دفعات، فسلّم ما تملك مبكرًا ليأمن من الغزاة والتلف، ثم ادفع رسم الميثاق حين تكتمل البضائع.",
                    "The Grand Contract wants specific goods at the Great Market. You may deliver in several trips — hand over what you have early so raiders and spoilage can't touch it — then pay the charter fee once every good is in."),
                b("في شاشة العقود: أرخص مصدر معروف لكل بضاعة مطلوبة." to "The Contracts screen shows the cheapest known source of each required good.",
                    "قافلة منافسة تتسابق على الميثاق نفسه؛ أخبارها في الدفتر." to "A rival caravan races for the same charter; its news is in the Journal.",
                    "إن سبقك المنافس نقصت مكافأتك إلى النصف، وفاتتك نقاط السبق." to "If the rival gets there first, your reward is halved and you miss the first-place bonus.",
                    "إنجاز العقد مبكرًا يرفع النقاط: كل يوم متبقٍّ له قيمة." to "Finishing early raises your score: every day left over counts."),
            )
        },
        Topic("crew", "👥", L("الرجال", "Your Crew")) {
            listOf(
                p("لكل رجل دور يمنح القافلة مهارة، وسمات تميّزه، وقصة شخصية تظهر مع الأيام. مهارة القافلة في كل مجال هي أفضل ما عند رجالك (ومعك أنت).",
                    "Each crew member has a role that brings a skill, traits that set them apart, and a personal story that unfolds over time. The caravan's skill in each area comes from its best person (you included)."),
                Block.Table(listOf(L("الدور", "Role"), L("المهارة", "Skill")), Role.entries.map { listOf(it.label, it.skill.label) }),
                b("الأجور تُدفع كل سبعة أيام؛ إن لم تكفِ الدنانير ساءت المعنويات." to "Wages are paid every seven days; if coin runs short, morale suffers.",
                    "المعنويات ترتفع بالراحة والطعام والأحداث الطيبة، ومن تنهار معنوياته قد يرحل." to "Morale rises with rest, food and good events; someone whose morale collapses may leave.",
                    "تُوظّف الرجال في الخانات والبلدات، والحدّ ثمانية." to "Hire people at khans and towns; the limit is eight.",
                    "الحرّاس يصدّون الضربات في المواجهات." to "Guards take the blows in encounters."),
            )
        },
        Topic("events", "✦", L("الأحداث والاختبارات", "Events & Skill Checks")) {
            listOf(
                p("تقع الأحداث على الطريق وعند الوصول وفي البلدات والمخيمات والأطلال. بعض الخيارات يحتاج دورًا أو عُدّة أو بضاعة أو دنانير أو مكانة، ويُكتب سبب القفل تحتها.",
                    "Events happen on the road, on arrival, in towns, at camp and in ruins. Some choices need a role, gear, goods, coin or standing — the reason is written under a locked choice."),
                p("خيارات الاختبار تُظهر فرصة النجاح: ٥٠٪ + ١٣٪ لكل نقطة مهارة فوق صعوبة الاختبار (بين ٥٪ و٩٥٪).",
                    "Skill-check choices show their chance: 50% + 13% per skill point above the check's difficulty (between 5% and 95%)."),
                Block.Table(listOf(L("المهارة − الصعوبة", "Skill − difficulty"), L("الفرصة", "Chance")),
                    (-3..3).map { d -> listOf(num(if (d > 0) "+$d" else "$d"), pct((0.5 + 0.13 * d).coerceIn(0.05, 0.95))) }),
                p("بعض الأحداث تتذكر ما فعلته وتعود إليك لاحقًا، ولكل طائفة قصة من خمسة أجزاء.", "Some events remember what you did and come back later, and every faction has a five-part storyline."),
            )
        },
        Topic("combat", "⚔", L("المواجهات", "Encounters")) {
            listOf(
                p("في المواجهة يُظهر الخصم نيّته للجولة القادمة، فتعرف ما سيفعل قبل أن تختار.", "In an encounter the enemy shows its intent for the coming round, so you know what it will do before you choose."),
                h("نوايا الخصم", "Enemy intents"),
                Block.Bullets(IntentType.entries.map { described(it.label, intentDesc.getValue(it)) }),
                h("حركاتك", "Your moves"),
                Block.Bullets(CombatMove.entries.map { described(it.label, moveDesc.getValue(it)) }),
                p("تنتهي المواجهة بالنصر حين تنفد قوة الخصم أو عزيمته، فيفرّ ويترك غنيمة.", "You win when the enemy's strength or resolve runs out: they flee and leave spoils behind."),
                b("التفاوض والرشوة والفرار والتنازل عن حمولة طرق سلمية متاحة دائمًا تقريبًا." to "Negotiating, bribing, fleeing and surrendering cargo are peaceful ways out, almost always available.",
                    "الحرّاس يتلقّون الضربات؛ بلا حرّاس تصيب الضربات سيّد القافلة." to "Guards take the hits; with no guards, blows land on the caravan master.",
                    "إن أسقطت ضربةٌ سيّدَ القافلة تحت ٢٥ صحة انكسرت القافلة: تخسر ٤٠٪ من الحمولة وربع الدنانير." to "If a blow drops the master below 25 health the caravan breaks: you lose 40% of the cargo and a quarter of your coin.",
                    "جباة المكوس يريدون رسمهم فقط." to "Toll collectors only want their fee."),
            )
        },
        Topic("factions", "⚑", L("الطوائف والمكانة", "Factions & Standing")) {
            listOf(
                p("اثنتا عشرة طائفة: ستّ لها أراضٍ على الخريطة، وستّ طوائف مهن تجدها في كل مكان. مكانتك عند كل منها بين −١٠٠ و+١٠٠، وتظهر في الدفتر.",
                    "Twelve factions: six hold land on the map, six are guilds found everywhere. Your standing with each runs from −100 to +100 and is shown in the Journal."),
                Block.Table(listOf(L("المكانة", "Standing"), L("من", "From")),
                    listOf(Standing.HOSTILE to "−100", Standing.WARY to "−40", Standing.NEUTRAL to "−10", Standing.FRIENDLY to "+20", Standing.HONORED to "+50").map { (st, v) -> listOf(st.label, num(v)) }),
                b("العقود والأحداث ترفع المكانة أو تخفضها." to "Contracts and events raise or lower standing.",
                    "المكانة العالية تفتح خيارات في الأحداث ومكافآت أفضل." to "High standing opens event choices and better rewards.",
                    "تحت كل محطة اسم الطائفة التي تحكمها." to "Each stop shows the faction that holds it."),
            )
        },
        Topic("seasons", "☀", L("المواسم والطقس", "Seasons & Weather")) {
            listOf(
                p("يمرّ الموسم بأربعة أطوار، ولكل أرض طقسها اليومي.", "A season passes through four phases, and each terrain has its own daily weather."),
                Block.Table(listOf(L("الطور", "Phase"), L("الحر (الشرب)", "Heat (water)"), L("العواصف", "Storms"), L("المطر", "Rain")),
                    SeasonPhase.entries.map { listOf(it.label, pct(it.heat), pct(it.stormChance), pct(it.rainChance)) }),
                Block.Table(listOf(L("الطقس", "Weather"), L("السرعة", "Speed"), L("الشرب", "Water")),
                    Weather.entries.map { listOf(it.label, pct(it.speed), pct(it.water)) }),
            )
        },
        Topic("money", "◈", L("المال والديون", "Money & Debt")) {
            listOf(
                p("صافي ثروتك = الدنانير + قيمة الحمولة + قيمة الإبل.", "Your net worth = coin + cargo value + camel value."),
                b("الصرّافون يقرضون: يُضاف ١٠٪ فورًا، ثم ١٫٢٪ كل يوم (٠٫٨٪ إن كانت مكانتك عند الصرّافين ٢٠ فأكثر)." to "Money-changers lend: 10% is added at once, then 1.2% a day (0.8% with standing 20+ with the Money-Changers).",
                    "يُفلس من زاد دينه على ممتلكاته بأكثر من ٤٠٠، أو بقي مدينًا أكثر من ٤٥ يومًا." to "You go bankrupt if your debt exceeds your assets by over 400, or stays unpaid for over 45 days.",
                    "سدّد في أي محطة فيها صرّاف." to "Repay at any stop with a money-changer."),
            )
        },
        Topic("smuggling", "⚠", L("البضائع الممنوعة", "Contraband")) {
            listOf(
                p("بعض البضائع ممنوعة في أراضي طوائف معيّنة، ويظهر بجانبها «ممنوعة هنا». قد يفتّشك الحرس عند الوصول.",
                    "Some goods are forbidden in certain factions' lands, marked “forbidden here”. Guards may search you on arrival."),
                b("التفتيش قد ينتهي بمصادرة وغرامة، أو برشوة تدفعها." to "A search can end in confiscation and a fine, or a bribe you pay.",
                    "التهريب مربح لأن البضاعة الممنوعة نادرة حيث تُمنع." to "Smuggling pays because forbidden goods are scarce where they're banned."),
            )
        },
        Topic("sea", "⛵", L("البحر والغوص", "The Sea & Pearl Diving")) {
            listOf(
                p("في ساحل اللؤلؤ جزر ومغاصات لا تُبلغ إلا بحرًا. الدروب البحرية مرسومة بخطوط زرقاء متقطعة وعليها ⛵.",
                    "On the Pearl Coast, islands and pearl beds can only be reached by sea. Sea lanes are drawn as dashed blue lines marked ⛵."),
                b("تدفع أجرة السنبوك عند الرحيل: على الرجال والإبل والحمولة والمسافة." to "You pay the dhow fare when you leave: for people, camels, cargo and distance.",
                    "المدّ والجزر: إن كان الميناء في جزر انتظرت يومًا (مكتوب على الدرب)." to "Tides: if the port is at low tide you wait a day (shown on the road).",
                    "الريح تحدد السرعة؛ والإبل ترتاح على السطح." to "Wind sets the speed; camels rest on deck.",
                    "في البحر قراصنة بدل الغزاة." to "At sea there are pirates instead of raiders."),
                h("الغوص", "Diving"),
                b("في المغاص: اغطس يومًا أو ثلاثة. فرصة اللؤلؤ تزيد بعدد الرجال ومهارة التموين، وهي أفضل في القيظ والصفري." to "At a pearl bed, dive one or three days. The odds grow with crew size and provisioning skill, and are best in summer and the mild season.",
                    "المغاص يفتر مع كثرة الغوص." to "A bed thins out the more it is dived.",
                    "نادرًا يخرج العنبر، وقد يحتاج غوّاص للراحة." to "Ambergris turns up rarely; a diver may need rest.",
                    "لا بئر في المغاص: احمل ماءً ومؤونة." to "There's no well at a pearl bed: bring water and food."),
            )
        },
        Topic("meta", "★", L("بعد الموسم", "After the Season")) {
            listOf(
                b("السمعة: تكسبها بعد كل موسم (أكثر عند الفوز والصعوبة والشروط)، وتفتح بها القوافل والرجال والعُدّة والبضائع والعقود والشروط من شاشة السجلات." to "Renown: earned after every season (more for wins, difficulty and conditions), spent in Records to unlock caravans, crew, gear, goods, contracts and conditions.",
                    "أربعون إنجازًا، وسجلّ لكل مواسمك." to "Forty achievements and a history of all your seasons.",
                    "موسم اليوم: بذرة واحدة للجميع كل يوم." to "Daily season: one seed for everyone, every day.",
                    "رمز المشاركة (QF2-…): أعطه لصديق ليلعب موسمك نفسه." to "Share code (QF2-…): give it to a friend to play your exact season.",
                    "سلّم التحديات: عشرة مواسم ثابتة يفتح كلٌّ منها الذي بعده." to "Challenge ladder: ten fixed seasons, each opening the next.",
                    "الإرث: بعد كل فوز تختار ميزة، وترتفع رتبتك فتصير المواسم أصعب وأثمن." to "Legacy: after each win you choose a perk and your rank rises — seasons get harder and more rewarding.",
                    "الموسم المتروك قبل اليوم العشرين لا يعطي شيئًا." to "A season abandoned before day 20 earns nothing."),
            )
        },
        Topic("controls", "🎮", L("التحكم والحفظ", "Controls & Saving")) {
            listOf(
                b("اللمس: اضغط لتختار، واسحب الخريطة وكبّرها بإصبعين." to "Touch: tap to choose; drag and pinch the map.",
                    "الفأرة: العجلة للتكبير." to "Mouse: wheel to zoom.",
                    "لوحة المفاتيح: الأسهم وإدخال وEsc، والمفاتيح قابلة للتغيير من الإعدادات." to "Keyboard: arrows, Enter and Esc; keys can be remapped in Settings.",
                    "يد التحكم: A للتأكيد، B للرجوع، والأزرار الجانبية لتبديل التبويبات." to "Gamepad: A to confirm, B to go back, shoulder buttons switch tabs.",
                    "يُحفظ الموسم تلقائيًا بعد كل خطوة، في ثلاث خانات، ويمكن تصديره واستيراده." to "The season saves after every step, in three slots, and can be exported and imported.",
                    "الإعدادات: اللغة، وحجم الخط، والأصوات، والحركة المخففة، والأرقام العربية." to "Settings: language, text size, sound, reduced motion, Arabic digits."),
            )
        },
    )

    val byId = topics.associateBy { it.id }
}

/** Full-screen guide; opens on [AppState.guideTopic] from anywhere (title, pause menu, "?" buttons, tips). */
@Composable
fun GuideOverlay(app: AppState) {
    val current = app.guideTopic ?: return
    val topic = Guide.byId[current] ?: Guide.topics.first()
    val first = remember { FocusRequester() }
    Overlay(t(L("دليل القافلة", "Caravan Guide")), { app.guideTopic = null }) {
        Row(Modifier.weight(1f)) {
            ScrollCol(Modifier.width(230.dp).fillMaxHeight()) {
                for (tp in Guide.topics) {
                    QButton("${tp.icon}  ${t(tp.title)}", { app.guideTopic = tp.id }, Modifier.fillMaxWidth().padding(vertical = 2.dp), small = true,
                        selected = tp.id == topic.id, focusRequester = if (tp.id == topic.id) first else null)
                }
            }
            Spacer(Modifier.width(12.dp))
            key(topic.id) {
                ScrollCol(Modifier.weight(1f).fillMaxHeight()) {
                    Txt("${topic.icon}  ${t(topic.title)}", Type.title(22f))
                    Spacer(Modifier.height(6.dp))
                    for (block in topic.blocks()) GuideBlock(block)
                }
            }
        }
    }
    AutoFocus(first)
}

@Composable
private fun GuideBlock(block: Guide.Block) {
    when (block) {
        is Guide.Block.Para -> Txt(t(block.text), Type.body(15f), Modifier.padding(vertical = 4.dp))
        is Guide.Block.Heading -> Txt(t(block.text), Type.body(16f, FontWeight.Bold, Pal.brass), Modifier.padding(top = 8.dp, bottom = 2.dp))
        is Guide.Block.Bullets -> Column(Modifier.padding(vertical = 2.dp)) {
            for (item in block.items) Row(Modifier.padding(vertical = 2.dp)) {
                Txt("•", Type.body(15f, color = Pal.brass), Modifier.width(16.dp))
                Txt(t(item), Type.body(14.5f), Modifier.weight(1f))
            }
        }
        is Guide.Block.Table -> Column(Modifier.padding(vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Pal.bg2).padding(6.dp)) {
            Row { for (hd in block.head) Txt(t(hd), Type.label(12.5f, Pal.brass), Modifier.weight(1f)) }
            for (row in block.rows) Row(Modifier.padding(vertical = 2.dp)) { for (cell in row) Txt(t(cell), Type.body(13.5f), Modifier.weight(1f)) }
        }
    }
}
