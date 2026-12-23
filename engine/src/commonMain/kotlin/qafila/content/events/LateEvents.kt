package qafila.content.events

import qafila.content.EventDef
import qafila.dsl.*
import qafila.model.*

/**
 * Late-season events (S2): the final third of the season, from day 70 onwards — the race for the charter at the
 * Great Market, the rival's last push, high-summer heat (QAYZ), worn-out camels, homesick crew, debts and favours
 * coming due, and the end of the pearl-diving season on the coast.
 *
 * 30 TRAVEL, 12 TOWN, 10 ARRIVAL, 8 CAMP, 4 SEA, 6 CHAIN.
 *
 * Storylines (flag + chain):
 *  - The Cut Girths:     late_cut_girths -> chain_late_saboteur_caught -> chain_late_sabotage_hearing
 *  - The Salt-Flat Debt: late_sabkha_bog -> chain_late_rival_repays
 *  - Lulwa's Loan:       late_moneylender_offer -> chain_late_lender_favour
 *  - Letters from Home:  late_letter_from_home -> chain_late_news_from_home
 *  - The Last Dive:      late_last_dive -> chain_late_divers_share
 *
 * Writing notes: rival names include women and houses, so Arabic refers to «قافلة {rival}», «رجال {rival}» or
 * «وكيل {rival}» and never puts a verb in agreement with {rival}; English uses "{rival}'s caravan/people/steward".
 * Anything said about {actor} uses [[masculine|feminine]] tokens or neutral phrasing. Chain events may fire on the
 * road or at a stop, so they arrive by messenger. Every event is gated by minDay(70) or later.
 */
val LATE_EVENTS: List<EventDef> = listOf(

    // ============================================================================================ TRAVEL (30)

    event("late_mirage_market", Trigger.TRAVEL) {
        title("سوق من سراب", "A Market Made of Haze")
        text("عند الظهيرة ارتجف الأفق، ثم ارتفعت منه أسوار عالية وأبراج وأعلام ملوّنة ترفرف في ريح لا تحسّونها. صاح أحد الرجال: «السوق الكبير! وصلنا يا جماعة!» وأسرعت الإبل كأنها شمّت الماء. لكن السوق الكبير، بحسب كل خريطة تحملونها، ما زال على مسيرة أيام. والسراب في القيظ يعرف تمامًا ما يشتهيه المسافر، ويحسن عرضه.",
            "At noon the horizon shivers, and up out of it rise tall walls, towers and bright banners snapping in a wind you can't feel. Someone whoops: “The Great Market! We made it!” and the camels quicken as if they smell water. By every map you carry, though, the Great Market is still days away. In the qayz, a mirage knows exactly what a traveller longs to see — and how to put it on display.")
        cond(minDay(90), season(SeasonPhase.QAYZ), biome(Biome.SAND, Biome.SABKHA, Biome.GRAVEL))
        weight = 11.0
        art = "dunes"
        choice("نوقف القافلة ونصارحهم", "Halt the caravan and tell them the truth") {
            outcome("أوقفت الإبل وفردت الخريطة على الرمل. خاب الرجاء لحظة، ثم ضحك الجميع على أنفسهم. الطريق ما زال طويلًا، لكنه على الأقل صادق.",
                "You stopped the string and spread the map on the sand. A moment of crushed hope, then everyone laughed at themselves. The road is still long — but at least it's honest.") { morale(-2) }
        }
        choice("نتركهم يحثّون الخطى نحوه", "Let them chase it") {
            outcome("لم يمشِ أحد في حياته بهذا الحماس نحو لا شيء. قطعتم مسافة عظيمة قبل أن يذوب السوق في الهواء، والقِرب والإبل دفعت الثمن.",
                "Nobody has ever marched so cheerfully towards nothing at all. You covered a great deal of ground before the market melted into thin air — and the waterskins and camels paid for every step.") { morale(5); water(-5); camelHealth(-4) }
        }
        choice("نقرأ السراب كما يقرؤه الأدلاء", "Read the mirage the way old guides do") {
            check(Skill.LORE, 3)
            success("السراب يرفع صورة ما وراء الأفق ولا يخترعها. من اتجاه الأبراج عرفتم أين يقع درب أقصر، والرجال يتهامسون: «ترى حتى السراب يشتغل معنا!»",
                "A mirage lifts up what lies beyond the horizon; it doesn't invent it. From the angle of those towers you worked out a straighter line, and the crew muttered admiringly: “Even the mirage is working for us now!”") { reveal(1); morale(3) }
            failure("حسبتم الزاوية فأخطأتم، ومشيتم ساعة نحو تلّة لا تشبه سوقًا ولا أي شيء آخر.",
                "You worked out the angle and got it wrong, and spent an hour walking towards a hill that looked like no market — and, frankly, like nothing at all.") { water(-3) }
        }
    },

    event("late_dry_well", Trigger.TRAVEL) {
        title("بئر شربها القيظ", "A Well the Summer Drank")
        text("البئر التي وعدتكم بها الخريطة في منتصف المرحلة موجودة في مكانها، لكن الدلو صعد من قاعها بطين أخضر وكفّ من ماء عكر. القيظ شرب البئر قبلكم. حول فوهتها آثار قوافل كثيرة جاءت وخابت ومضت، وفي الأفق خط غبار يقول إن غيركم في الطريق إليها. القِرب تخفّ، والمرحلة القادمة طويلة.",
            "The well your map promised at the halfway mark is right where it should be — but the bucket comes up with green mud and a palmful of murky water. The qayz drank this well before you did. Around its mouth are the tracks of many caravans that came, hoped and left, and a line of dust on the horizon says more are on their way. The waterskins are getting light, and the next stage is long.")
        cond(minDay(85), season(SeasonPhase.QAYZ), biome(Biome.SAND, Biome.GRAVEL, Biome.STEPPE, Biome.SABKHA))
        once = false
        weight = 11.0
        art = "well"
        choice("ننزل إلى القاع ونحفر حتى يرشح الماء", "Climb down and dig until it seeps") {
            check(Skill.PROVISION, 3)
            success("حفرتم في الطين حتى الظهر، ثم رشح ماء صافٍ بطيء. ملأتم القِرب وتركتم البئر أفضل مما وجدتموها، ولمن خلفكم نصيب.",
                "You dug through the sludge until noon, and then clear water began, slowly, to seep in. You filled the skins and left the well better than you found it, with something to spare for whoever comes next.") { days(1); water(9); rep("sand_tribes", 3) }
            failure("حفرتم نهارًا كاملًا تحت الشمس، فلم يخرج إلا قليل من الماء وكثير من التعب.",
                "A full day of digging under the sun produced a little water and a great deal of exhaustion.") { days(1); water(3); health(-6) }
        }
        choice("نصفّي الطين بقطعة قماش", "Strain the mud through a cloth") {
            outcome("عصرتم الطين في القماش قطرة قطرة. ماء يكفي لأيام، وطعمه لن ينساه أحد مهما حاول.",
                "You wrung the mud through cloth, drop by drop. Enough water for a few days — and a taste nobody will forget, however hard they try.") { water(5); morale(-3) }
        }
        choice("نمضي فورًا قبل اشتداد الحر", "Press on before the heat peaks") {
            outcome("لم تضيعوا ساعة على بئر ميتة. مضيتم والقِرب على حالها، والعيون على الأفق.",
                "You didn't waste an hour on a dead well. On you went, skins as light as before, eyes on the horizon.") { water(-2) }
        }
        choice("نسأل الدليل عن ماء قريب", "Ask the guide about water nearby") {
            requires(role(Role.GUIDE))
            outcome("تذكّر الدليل نقرة تحت حافة صخرية على مسيرة ساعة، يتجمع فيها ماء الطلّ ولا يعرفها إلا القليل. شربت الإبل وارتوى الرجال.",
                "Your guide remembered a hollow under a rock ledge an hour off the road, where dew collects and few people know to look. The camels drank, and so did everyone else.") { water(6) }
        }
    },

    event("late_exhausted_camel", Trigger.TRAVEL) {
        title("ناقة لا تقوم", "The Camel Who Wouldn't Get Up")
        text("بعد أشهر من الدروب بركت أكبر نوقكم سنًّا في منتصف الطريق، وأدارت رأسها عن الحبل كأنها تقول: «يكفي». حملها ثقيل وعيناها متعبتان، وبقية الإبل تقف حولها حائرة. وجاء صوت {actor} خافتًا: «هذي شالت معنا الموسم كله... ما تستاهل نتركها.» والشمس، كعادتها، لا تنتظر أحدًا.",
            "After months on the roads, your oldest she-camel kneels in the middle of the track and turns her head away from the lead rope, as if to say: enough. Her load is heavy, her eyes are tired, and the rest of the string mills around her, unsure. {actor} says quietly, “She's carried us all season… she doesn't deserve to be left behind.” The sun, as usual, waits for no one.")
        cond(minDay(80), camelsAtLeast(3))
        once = false
        art = "beast"
        choice("نوزّع حملها على البقية", "Spread her load among the others") {
            outcome("تأوهت الإبل تحت الأحمال الزائدة، لكن العجوز قامت خفيفة ومشت في آخر الركب كأنها في نزهة.",
                "The rest of the string groaned under the extra weight, but the old girl got up unburdened and ambled along at the back like she was on holiday.") { camelHealth(-6); morale(2) }
        }
        choice("نريحها يومًا كاملًا", "Rest her for a full day") {
            outcome("نصبتم لها ظلًا وأطعمتموها مما معكم. قامت في الصباح التالي بنفسها، ورمقتكم بنظرة رضا مشوبة بشيء من التعالي.",
                "You rigged some shade and fed her from your own stores. Next morning she got up of her own accord and gave you a look of satisfaction, with a touch of condescension.") { days(1); camelHealth(10); food(-3) }
        }
        choice("نبيعها لأول راعٍ نلقاه", "Sell her to the first herder we meet") {
            outcome("دفع الراعي ثمنًا معقولًا ووعد أن ترعى عنده حتى تشبع. صفقة عادلة، لكن الطريق صار أهدأ مما ينبغي.",
                "The herder paid a fair price and promised she'd graze her fill. A decent bargain — but the road felt quieter than it should.") { camels(-1); gold(40); morale(-5) }
        }
        choice("يهمس لها الجمّال", "Let the cameleer have a word") {
            requires(role(Role.CAMELEER))
            outcome("همس الجمّال في أذنها، ودلّك ركبتيها بالسمن، وغنّى لها حداءً قديمًا. قامت كأنها تذكّرت أمرًا مهمًا، ولحقت بالركب.",
                "Your cameleer murmured in her ear, rubbed her knees with ghee and sang her an old droving song. She got up as if she'd just remembered an appointment, and caught up with the string.") { camelHealth(4); morale(3) }
        }
    },

    event("late_hurrying_caravans", Trigger.TRAVEL) {
        title("الكل إلى السوق الكبير", "All Roads Lead to Market")
        text("الدرب الذي بقي خاليًا طوال الموسم صار اليوم مزدحمًا كسوق: قوافل صغيرة وكبيرة تحثّ الخطى نحو السوق الكبير قبل أن يغلق الأمناء دفاتر الموسم. الغبار لا يهدأ، والآبار تُنزح قبل أن تمتلئ. شيخ قافلة عجوز يعرض عليكم أن تسيروا معًا: «القافلة الكبيرة ما يقربها لص... بس تمشي على مهل أبطأ بعير فيها».",
            "The road that sat empty all season is suddenly as crowded as a souk: caravans large and small, all hurrying to the Great Market before the Wardens close the season's books. The dust never settles, and every well is drained before it can refill. An old caravan master offers to travel together: “No thief comes near a big caravan… though it moves at the pace of its slowest camel.”")
        cond(minDay(95))
        weight = 12.0
        art = "road"
        choice("نسير معهم في ركب واحد", "Join them in one convoy") {
            outcome("مشيتم ببطء، لكن ليالي الركب كانت عامرة بالقهوة والأخبار، ولم يقترب منكم أحد بسوء.",
                "Progress was slow, but the convoy's nights were full of coffee and gossip, and nobody with bad intentions came within sight.") { days(1); morale(4); rep("cameleers", 4) }
        }
        choice("نسبق الزحام قبل الفجر", "Beat the crowds by leaving before dawn") {
            check(Skill.NAVIGATION, 3)
            success("انسللتم في العتمة وبلغتم البئر التالية والدلو ما زال يصعد ملآن. القوافل وصلت بعدكم تتثاءب.",
                "You slipped away in the dark and reached the next well while the bucket still came up full. The other caravans arrived after you, yawning.") { water(5) }
            failure("في الظلام أخذتم المفرق الخطأ، وحين طلعت الشمس كان الزحام كله أمامكم.",
                "In the dark you took the wrong fork, and by sunrise the entire crowd was ahead of you.") { days(1); water(-3) }
        }
        choice("نبيعهم مؤونة على الطريق", "Sell them provisions on the road") {
            requires(foodAtLeast(20))
            outcome("المستعجلون لا يساومون. بعتم أكياسًا من الزاد بأسعار القيظ، وابتسم كل من اشترى رغم ذلك.",
                "People in a hurry don't haggle. You sold sacks of provisions at high-summer prices, and everyone who bought still smiled.") { food(-8); gold(60) }
        }
        choice("نمشي على عادتنا", "Keep our own pace") {
            outcome("لم تغيّروا شيئًا. وجدتم الآبار منزوحة والغبار في كل لقمة، لكنكم بلغتم المرحلة.",
                "You changed nothing. The wells were drained and there was grit in every mouthful, but you made the stage.") { water(-4) }
        }
    },

    event("late_pass_race", Trigger.TRAVEL) {
        title("سباق إلى الثنية", "A Race for the Pass")
        text("عند مدخل الثنية الضيقة يرتفع غبار من الدرب الآخر: قافلة {rival}، على المسافة نفسها تقريبًا من الفم الصخري. الثنية لا تتسع لقافلتين، ومن يدخلها أولًا يترك الآخر ينتظر نصف يوم في الشمس. رجال {rival} بدأوا يصيحون بإبلهم، ورجالك ينظرون إليك. وجاء سؤال {actor} بلا مقدمات: «نسابقهم؟»",
            "At the mouth of the narrow pass, dust rises from the other trail: {rival}'s caravan, about as far from the rocky gap as you are. The pass won't take two caravans side by side, and whoever gets in first leaves the other baking in the sun for half a day. {rival}'s drivers are already yelling at their camels. Your crew look at you, and {actor} asks the only question that matters: “Do we race them?”")
        cond(minDay(80), rivalNear(), biome(Biome.MOUNTAIN, Biome.HARRAH))
        weight = 13.0
        art = "mountain"
        choice("نحثّ الإبل ونسابقهم", "Drive the camels hard") {
            check(Skill.ANIMALS, 3)
            success("دخلت ناقتكم الأولى الفم الصخري قبل نوقهم برقبة. صفّر رجالك وصفّقوا، وبقي رجال {rival} في الغبار يعدّون الحصى.",
                "Your lead camel entered the gap a neck ahead of theirs. Your crew whistled and cheered, and {rival}'s people were left in the dust, counting pebbles.") { morale(8); camelHealth(-5) }
            failure("تعثرت ناقة في الحصى وانفلت حملها، فدخلوا قبلكم وهم يلوّحون. انتظرتم في الشمس وأنتم تجمعون البضاعة.",
                "A camel stumbled on the scree and shed her load, and in they went, waving. You waited in the sun, picking up your goods.") { days(1); camelHealth(-8); morale(-4) }
        }
        choice("نتركهم يعبرون ونستريح في الظل", "Let them through and rest in the shade") {
            outcome("أنختم الإبل في ظل الصخور. عبروا بضجيجهم، ونامت إبلكم قيلولة لم تحلم بها منذ أسابيع.",
                "You couched the camels in the shade of the rocks. They clattered through, and your camels enjoyed a nap they hadn't dreamed of in weeks.") { days(1); camelHealth(8); morale(-2) }
        }
        choice("نعرض أن نتناوب قطارًا بقطار", "Propose taking turns, string by string") {
            check(Skill.TRADE, 2)
            success("قطار منكم ثم قطار منهم، بلا صياح ولا عثار. حتى وكيل {rival} اعترف بأن العقل أسرع من العناد.",
                "One string of yours, then one of theirs, no shouting, no stumbling. Even {rival}'s steward admitted that sense is faster than stubbornness.") { rep("cameleers", 5); morale(3) }
            failure("ضحك وكيلهم من الاقتراح ودخل أولًا. وانتظرتم أنتم، وفي الحلق كلمات كثيرة لم تُقل.",
                "Their steward laughed at the idea and went in first. You waited, with a great many unsaid words stuck in your throat.") { days(1); morale(-3) }
        }
        choice("يأخذنا الدليل من درب الوعول", "Let the guide take us over the ibex track") {
            requires(role(Role.GUIDE))
            outcome("صعد بكم الدليل كتف الجبل من درب لا تسلكه إلا الوعول، وخرجتم من الطرف الآخر قبلهم. وجه وكيلهم حين رآكم أمامه يستحق رحلة الموسم كلها.",
                "Your guide led you up over the shoulder of the mountain by a track only ibex use, and you came down the far side ahead of them. The look on their steward's face when he saw you in front was worth the whole season.") { camelHealth(-4); morale(7) }
        }
    },

    event("late_sabkha_bog", Trigger.TRAVEL) {
        title("قشرة الملح تنكسر", "The Salt Crust Gives Way")
        text("قشرة السبخة البيضاء تبدو صلبة كالبلاط، حتى انكسرت تحت أثقل نوقكم فغاصت في الطين الأسود إلى بطنها. وعلى بعد رمية حجر سمعتم صياحًا مألوفًا: قافلة {rival} وقعت في الفخ نفسه، وثلاث من إبلهم عالقة. الشمس فوق الجميع، والطين لا يفرّق بين خصم وصديق. ووكيلهم يرفع يده نحوكم مترددًا.",
            "The white crust of the salt flat looks solid as tile — until it cracks under your heaviest camel and she sinks belly-deep into black mud. A stone's throw away you hear familiar shouting: {rival}'s caravan has blundered into the same trap, with three camels stuck fast. The sun beats down on everyone alike, and the mud doesn't care who's a rival. Their steward raises a hand towards you, hesitantly.")
        cond(minDay(75), rivalNear(), biome(Biome.SABKHA))
        weight = 13.0
        art = "road"
        choice("نعمل معًا: حبالنا وحبالهم", "Work together: our ropes and theirs") {
            outcome("شدّ رجالك ورجال {rival} الحبال على إيقاع واحد حتى خرجت الإبل كلها تنفض الطين. قال الوكيل وهو يمسح وجهه: «هالمعروف ما ننساه».",
                "Your crew and {rival}'s hauled on the ropes to one rhythm until every camel was out and shaking off the mud. Wiping his face, the steward said: “We won't forget this.”") {
                days(1); camelHealth(-3); morale(5); rep("cameleers", 5); flag("late_helped_rival"); chain("chain_late_rival_repays", 5)
            }
        }
        choice("نخرج ناقتنا ونمضي", "Free our own camel and move on") {
            check(Skill.ANIMALS, 3)
            success("فرّغتم حملها وسحبتموها على ألواح الأمتعة، وخرجتم قبل العصر. تركتم صياحهم خلفكم؛ السباق سباق.",
                "You unloaded her, dragged her out over the pack boards, and were moving again by mid-afternoon. You left their shouting behind you. A race is a race.") { camelHealth(-4) }
            failure("كلما سحبتموها غاصت أكثر. لم تخرج إلا مع المغرب منهكة، والإبل كلها ضيّقة الخلق.",
                "The harder you pulled, the deeper she sank. She came out only at sunset, exhausted, and the whole string was in a foul mood.") { days(1); camelHealth(-10) }
        }
        choice("نبيعهم حبالنا بسعر القيظ", "Sell them our spare rope at high-summer prices") {
            outcome("دفع الوكيل وهو يعضّ على أسنانه. ثم أخرجتم ناقتكم على مهل، وأنتم تعدّون الدنانير وتسمعون ما يُقال عنكم.",
                "The steward paid through gritted teeth. Then you hauled your own camel out at leisure, counting coins and listening to what was being said about you.") { gold(50); days(1); rep("cameleers", -5) }
        }
    },

    event("late_shortcut_rocks", Trigger.TRAVEL) {
        title("درب مختصر بين الصخور", "A Short Cut Through the Rocks")
        text("راعٍ نحيل جالس على صخرة داكنة يشير بعصاه إلى شقّ بين الحجارة: «تبون السوق قبل غيركم؟ هذا الدرب يختصر عليكم يومين. بس الحجر حاد مثل السكاكين، وما مشاه بعير إلا عرج». الدرب الطويل معروف وآمن، لكن السباق إلى السوق الكبير لا يرحم المتأخر. أما الإبل، فلا أحد يسألها رأيها كالعادة.",
            "A wiry herder perched on a dark boulder points his stick at a cleft in the rocks. “Want to reach the market ahead of everyone? This track saves you two days. Mind, the stone's sharp as knives — no camel's walked it without limping.” The long road is known and safe, but the race to the Great Market has no mercy for latecomers. The camels, as usual, are not consulted.")
        cond(minDay(85), biome(Biome.HARRAH, Biome.MOUNTAIN))
        weight = 11.0
        art = "road"
        choice("نسلك المختصر", "Take the short cut") {
            check(Skill.ANIMALS, 3)
            success("قدتم الإبل خطوة خطوة بين الحجارة، وخرجتم من الشق وقد وفّرتم يومين من الماء والزاد. عرجت ناقتان قليلًا، وابتسم الجميع كثيرًا.",
                "You led the camels through step by careful step and came out of the cleft two days' water and food to the good. Two camels limped a little; everyone else grinned a lot.") { water(7); food(5); camelHealth(-6) }
            failure("انزلقت ناقة على حجر حاد فعرجت عرجًا لا يُرجى معه مسير، فتركتموها عند الراعي يداويها. وصلتم أسرع، وأثقل قلبًا.",
                "A camel slipped on a razor-edged rock and went too lame to walk on; you left her with the herder to nurse. You arrived faster — and heavier of heart.") { water(4); camels(-1); camelHealth(-8); morale(-6) }
        }
        choice("نلبس أخفاف الإبل جلدًا ونعبر", "Wrap the camels' pads in leather and cross") {
            requires(hasGood("leather", 3))
            outcome("لففتم أخفاف الإبل بالجلد كما يفعل أهل الحرار، فعبرت فوق الحجارة كأنها على بساط. خسرتم جلودًا وربحتم يومين.",
                "You bound the camels' pads in leather the way lava-field folk do, and they crossed the stones as if walking on a rug. Some leather lost, two days gained.") { good("leather", -3); water(7); food(5) }
        }
        choice("نلتزم الدرب الطويل", "Stick to the long road") {
            outcome("شكرتم الراعي وأخذتم الدرب المعروف. لا عرج ولا مفاجآت، فقط مسافة.",
                "You thanked the herder and took the known road. No limping, no surprises — just distance.") { water(-3) }
        }
        choice("ندفع له ليقودنا بنفسه", "Pay him to lead us through himself") {
            requires(gold(40))
            outcome("قادكم الراعي من حجر إلى حجر وهو يغني، ويعرف كل شقّ باسمه. عبرتم سالمين، ولم يطل إلا الحديث.",
                "The herder led you from stone to stone, singing, calling every crack by name. You came through unscathed; the only thing he lengthened was the conversation.") { gold(-40); water(6); food(4); camelHealth(-2) }
        }
    },

    event("late_samoom", Trigger.TRAVEL) {
        title("ريح السموم", "The Samoom")
        text("هبّت من الجنوب ريح حارة جافة كأنها خارجة من فم تنّور، تلسع الوجوه وتشقّق الشفاه وتشرب ما في القِرب من خلال الجلد. يسمّيها الكبار «السموم»، ويقولون إن من سار فيها بوجه مكشوف ندم. الإبل تدير مؤخراتها للريح وتغمض عيونها، والرجال يبحثون عن طرف عمامة أو ثوب يلفّون به وجوههم.",
            "A hot, dry wind comes up from the south as if from the mouth of a bread oven: it stings faces, cracks lips and drinks the water through the leather of the skins. The old hands call it the samoom, and say whoever walks into it bare-faced will be sorry. The camels turn their backs to it and shut their eyes, while the crew hunt for any headcloth end or scrap of robe to wrap around their faces.")
        cond(minDay(85), season(SeasonPhase.QAYZ), weather(Weather.HOT, Weather.SCORCHING, Weather.WINDY))
        weight = 11.0
        art = "storm"
        choice("نلبس اللثام ونمضي", "Veil up and keep going") {
            requires(item("sun_veils"))
            outcome("لفّ الجميع وجوههم باللثام، ومضت القافلة في الريح كأنها موكب من أشباح وقورة. لم يتشقق إلا مزاج الإبل.",
                "Everyone wrapped up in their veils and the caravan walked on through the wind like a procession of very dignified ghosts. The only thing that cracked was the camels' temper.") { water(-2) }
        }
        choice("نحتمي حتى تهدأ", "Shelter until it drops") {
            outcome("أنختم الإبل في صف واحد واحتميتم خلفها وخلف الأحمال حتى المساء. ضاع يوم، ونجا كل شيء آخر.",
                "You couched the camels in a line and sheltered behind them and the packs until evening. A day lost; everything else saved.") { days(1); water(-3) }
        }
        choice("نبلّل اللفائف ونسير", "Soak the wraps and walk on") {
            outcome("بلّلتم الأقمشة بالماء ولففتم بها الوجوه وأعناق الإبل. كلّف ذلك ماءً كثيرًا، لكن أحدًا لم يسقط.",
                "You soaked strips of cloth and wrapped them around faces and camels' necks. It cost a lot of water, but nobody went down.") { water(-6); morale(2) }
        }
        choice("نعاند الريح كما نحن", "Push straight into it as we are") {
            outcome("مشيتم والريح تصفع الوجوه حتى غابت الشمس. وفّرتم الماء، ودفعت الجلود والحلوق الثمن.",
                "You walked with the wind slapping your faces until sundown. You saved water; skin and throats paid the bill instead.") { water(-3); health(-10) }
        }
    },

    event("late_heatstroke", Trigger.TRAVEL) {
        title("ضربة شمس", "Struck by the Sun")
        text("في ساعة الهجير [[ترنّح|ترنّحت]] {actor} على ظهر الراحلة، ثم [[انزلق|انزلقت]] إلى الرمل كمن غلبه النعاس. الوجه أحمر، والجلد جاف ساخن، والكلام بلا معنى. هذه ضربة شمس، والقيظ لا يمهل من تصيبه. حولكم أرض مكشوفة، وأقرب ظل شجرة طلح وحيدة على مسيرة نصف ساعة.",
            "In the blazing midday hour {actor} sways in the saddle, then slides down into the sand as if nodding off. Face flushed, skin hot and dry, words making no sense: sunstroke, and the qayz gives its victims no time. Around you is open ground, and the nearest shade is a lone acacia half an hour away.")
        cond(minDay(85), season(SeasonPhase.QAYZ), weather(Weather.HOT, Weather.SCORCHING), crewAtLeast(1))
        art = "dunes"
        choice("يتولّى المداوي الأمر", "Let our healer take over") {
            requires(role(Role.HEALER))
            outcome("ظلّل المداوي الجسد المحموم وبلّل الأطراف بالماء والخل، وسقى المصاب جرعات صغيرة مالحة. بعد ساعتين عادت الكلمات مفهومة، وعاد معها المزاح.",
                "Your healer shaded the fevered body, sponged the limbs with water and vinegar and gave small salty sips. Within two hours {actor} was making sense again — and, shortly after, jokes.") { water(-3); actorHealth(-5) }
        }
        choice("نحمل {actor} إلى ظل الطلحة", "Carry {actor} to the acacia's shade") {
            outcome("حملتم {actor} على الأكتاف إلى الظل، وأمضيتم بقية النهار تروّحون وتسقون. [[قام|قامت]] مع المغرب [[ضعيفًا|ضعيفة]]، [[معتذرًا|معتذرة]] عن «القيلولة».",
                "You carried {actor} on your shoulders to the shade and spent the rest of the day fanning and giving water. By sunset [[he|she]] was up, weak, and apologising for the “nap”.") { days(1); water(-4); actorHealth(-10) }
        }
        choice("نصبّ الماء ونكمل المسير", "Douse with water and keep moving") {
            check(Skill.MEDICINE, 3)
            success("صببتم الماء على الرأس والعنق، ورفعتم {actor} على أهدأ ناقة تحت مظلة من عباءة. وصلتم المنزل و{actor} [[يطلب|تطلب]] الطعام، وهذه علامة خير.",
                "You poured water over head and neck and propped {actor} on the calmest camel under a cloak-awning. By the next stop [[he|she]] was asking for food, which is always a good sign.") { water(-6); actorHealth(-8) }
            failure("ساءت الحال على الطريق، فاضطررتم إلى التوقف في العراء حتى انكسرت الحرارة.",
                "Things got worse on the road, and you had to halt in the open until the fever broke.") { water(-6); days(1); actorHealth(-18); morale(-4) }
        }
    },

    event("late_abandoned_load", Trigger.TRAVEL) {
        title("أحمال على قارعة الطريق", "Loads by the Roadside")
        text("على جانب الدرب أحمال مكدّسة بلا أصحاب: سبائك نحاس وأدوات حديد مربوطة بحبال جديدة، وعليها حجر كُتب عليه بالفحم: «لمن يقدر يشيلها، بالعافية عليه». يبدو أن قافلة مستعجلة إلى السوق الكبير خففت أثقالها لتلحق بالموعد. البضاعة ثمينة وثقيلة، وإبلكم ليست في أحسن أحوالها بعد هذا الموسم الطويل.",
            "By the side of the road lies a stack of loads with no owner: copper ingots and iron tools tied with new rope, and a stone on top with a charcoal scrawl: “For whoever can carry it. Enjoy.” It seems some caravan racing to the Great Market lightened up to make the deadline. The goods are valuable and heavy, and your camels are not at their freshest after this long season.")
        cond(minDay(100), biome(Biome.GRAVEL, Biome.SAND, Biome.STEPPE, Biome.WADI))
        art = "road"
        choice("نحمل كل شيء", "Take the lot") {
            outcome("حمّلتم النحاس والحديد على ظهور تئن. ستُباع بثمن حسن، إن وصلت الظهور.",
                "You loaded the copper and iron onto groaning backs. It'll fetch a good price — if the backs make it.") { good("copper", 6); good("iron_tools", 4); camelHealth(-10) }
        }
        choice("نأخذ الأدوات فقط", "Take only the tools") {
            outcome("اخترتم ما خفّ وغلا، وتركتم السبائك لقافلة أقوى ظهرًا.",
                "You picked what was light and valuable and left the ingots for a caravan with stronger backs.") { good("iron_tools", 4); camelHealth(-3) }
        }
        choice("نخبئها ونبحث عن صاحبها في السوق", "Bury it and find the owner at the market") {
            check(Skill.TRADE, 3)
            success("دفنتم الأحمال وعلّمتم المكان. وفي السوق التالي وجدتم صاحبها يندب حظه، فدفع لكم بسرور ثمن خريطة إلى ماله.",
                "You buried the loads and marked the spot. At the next market you found the owner bemoaning his luck, and he happily paid you for a map to his own goods.") { gold(70); rep("cameleers", 3) }
            failure("لم يظهر صاحب البضاعة في أي سوق، وعلامتكم طارت مع أول ريح.",
                "The owner never turned up at any market, and your marker blew away with the first breeze.") { morale(-2) }
        }
        choice("نتركها ونرحم الإبل", "Leave it and spare the camels") {
            outcome("«الطمع يقطع الظهر»، قالها أحد الرجال، فضحك الجميع. مضيتم خفافًا.",
                "“Greed breaks backs,” said one of the crew, and everyone laughed. You went on travelling light.") { morale(2) }
        }
    },

    event("late_stranded_weavers", Trigger.TRAVEL) {
        title("نسّاجون على الطريق", "Weavers by the Road")
        text("امرأة وولداها يجلسون على لفائف سجاد منسوج بنقوش السدو، وناقتهم العرجاء ترعى قربهم بلا حمل. «نسجنا هالسجاد طول الشتا عشان السوق الكبير»، تقول النسّاجة بصوت ثابت، «ولو ما وصلناه قبل ما يقفل، راح تعب السنة». تطلب أن تحملوا السجاد وتأخذوهم معكم، وتعرض أن تدفع بما تملك: سجادة واحدة.",
            "A woman and her two sons sit on rolls of carpet woven in sadu patterns, their lame camel grazing nearby without a load. “We wove these all winter for the Great Market,” says the weaver, her voice steady, “and if we don't get there before it closes, a year's work is wasted.” She asks you to carry the carpets and take them along, and offers to pay with the only thing she has: one carpet.")
        cond(minDay(80))
        art = "road"
        choice("نحملهم ونحمل سجادهم", "Take them and their carpets aboard") {
            outcome("وزّعتم السجاد على الإبل وأركبتم الصغيرين. تأخرتم قليلًا، لكن النسّاجة أصرّت على سجادتها، وأقسمت أن رابطة النسّاجين ستسمع بكم.",
                "You spread the carpets across the camels and put the boys up top. It slowed you a little, but the weaver insisted on her carpet and swore the Weavers' Guild would hear of you.") { days(1); camelHealth(-4); good("carpets", 1); rep("weavers", 8) }
        }
        choice("نشتري السجاد منها هنا", "Buy the carpets from her here") {
            requires(gold(150))
            outcome("دفعتم ثمنًا رضيت به، فعادت إلى بيتها على ناقتها العرجاء خفيفة القلب، وحملتم أنتم سجادًا سيُباع في السوق الكبير بأحسن الأسعار.",
                "You paid a price she was happy with; she headed home on her limping camel with a light heart, and you now carry carpets that will fetch top prices at the Great Market.") { gold(-150); good("carpets", 3); rep("weavers", 4) }
        }
        choice("نعطيهم ماءً ونعدهم بخبر في السوق", "Give them water and promise to send help from the market") {
            outcome("تركتم لهم قربة ماء، ووعدتم أن تبلغوا رابطة النسّاجين بمكانهم. شكرتكم النسّاجة، وفي عينيها ما لم تقله.",
                "You left them a skin of water and promised to tell the Weavers' Guild where they were. The weaver thanked you, and her eyes said what she didn't.") { water(-4); rep("weavers", 2) }
        }
        choice("يعالج الجمّال ناقتهم", "Have the cameleer see to their camel") {
            requires(role(Role.CAMELEER))
            outcome("وجد الجمّال شوكة طلح غائرة في الخف، فنزعها وربط الجرح بالقطران. قامت الناقة تحمل كأنها لم تعرج قط، وأهدتكم النسّاجة سجادة ودعوة إلى بيتها.",
                "Your cameleer found an acacia thorn buried deep in the pad, drew it out and bound the wound with tar. The camel took her load as if she'd never limped in her life, and the weaver gave you a carpet and an invitation to her home.") { good("carpets", 1); rep("weavers", 6); morale(4) }
        }
    },

    event("late_wardens_patrol", Trigger.TRAVEL) {
        title("دورية آخر الموسم", "The Season's Last Patrol")
        text("فرسان حرس الدروب يعترضون الطريق بأدب، ورايتهم الصفراء مغبرّة من أسابيع الدوريات. قائدتهم، امرأة صارمة بندبة على حاجبها، تتفحص قافلتكم ثم تقول: «آخر الموسم يطلع فيه كل لص من جحره. نرافقكم إلى المنزل الجاي بأجر بسيط، ولا تمرون لحالكم وتعتمدون على الحظ».",
            "Road Wardens rein in across the track, politely, their yellow banner dusty from weeks of patrols. Their captain, a stern woman with a scar through one eyebrow, looks your caravan over. “The end of the season brings every thief out of his hole. We'll ride with you to the next stop for a small fee — or you can go alone and trust your luck.”")
        cond(minDay(90), danger(2))
        art = "road"
        choice("ندفع ونسير في حمايتهم", "Pay and ride under their protection") {
            requires(gold(40))
            outcome("سار الفرسان على جانبي القافلة، وبدت الدروب فجأة خالية من أي سوء. قالت القائدة عند الفراق: «اسمكم صار في دفترنا، وبالخير».",
                "The riders flanked the caravan, and the road suddenly seemed empty of all trouble. When you parted the captain said: “Your name's in our book now — on the good page.”") { gold(-40); rep("road_wardens", 6); morale(3) }
        }
        choice("نشكرها ونمضي وحدنا", "Thank her and go on alone") {
            outcome("هزّت القائدة كتفيها: «على راحتكم». مضيتم، وكل غبار في الأفق صار يبدو أشبه بفرسان.",
                "The captain shrugged. “Suit yourselves.” On you went, and every puff of dust on the horizon looked a little more like riders.") { morale(-2) }
        }
        choice("نعرض عليهم ماءً وزادًا بدل المال", "Offer them water and food instead of coin") {
            requires(waterAtLeast(20), foodAtLeast(15))
            outcome("فرسان على الدروب منذ أسابيع لا يرفضون زادًا. رافقوكم بطيب خاطر، وأكلوا من قِدركم كأنهم من أهل القافلة.",
                "Riders weeks out on patrol never turn down a meal. They escorted you gladly and ate from your pot like family.") { water(-6); food(-6); rep("road_wardens", 5) }
        }
        choice("نريها رمز الحرس", "Show her the Wardens' token") {
            requires(item("wardens_token"))
            outcome("ما إن رأت الرمز حتى ابتسمت ابتسامة نادرة: «من أهلنا إذن!». رافقوكم بلا أجر، وأخبروكم بأي الدروب صارت آمنة.",
                "One glance at the token and she gave a rare smile. “One of ours, then!” They escorted you for nothing and told you which roads were safe these days.") { rep("road_wardens", 4); reveal(1) }
        }
    },

    event("late_wolves_toll", Trigger.TRAVEL) {
        title("مكس الذئاب", "The Wolves' Toll")
        text("على حافة الدرب ينتظر فرسان عصبة الذئب، ملثّمون وغير مستعجلين. كبيرهم يتقدّم بفرسه خطوتين: «الموسم خلص يا تجار، وكل قافلة رايحة السوق الكبير تدفع مكس آخر الموسم. ندفع؟ ولا نتعب بعض في هالحر؟» لا يرفع أحد منهم سلاحًا بعد، لكن أعينهم تحصي إبلكم واحدة واحدة.",
            "At the edge of the road, Wolf Band riders wait, veiled and in no hurry. Their leader walks his horse two paces forward. “Season's over, traders. Every caravan headed for the Great Market pays the end-of-season toll. Do we settle this nicely, or do we make each other sweat in this heat?” Nobody has drawn a weapon yet, but their eyes are counting your camels one by one.")
        cond(minDay(100), danger(3))
        weight = 9.0
        art = "raiders"
        choice("ندفع المكس", "Pay the toll") {
            outcome("عدّ كبيرهم الدنانير على رقبة فرسه، ثم أفسح الطريق: «بالسلامة. عرفتوا الأصول».",
                "Their leader counted the coins on his horse's neck, then waved you through. “Safe roads. You know how things are done.”") { gold(-70); rep("wolves", 4); rep("road_wardens", -2) }
        }
        choice("نذكّرهم بمعروفنا عند العصبة", "Remind them we're friends of the Band") {
            requires(rep("wolves", 15))
            outcome("تمعّن كبيرهم في وجهك ثم ضحك: «أنتم؟ ليش ما قلتوا من البداية!». وأرسل معكم فارسًا يدلّكم على أقصر الدروب.",
                "Their leader studied your face, then laughed. “You lot? Why didn't you say so!” He sent a rider along to show you the quickest way.") { reveal(1); rep("wolves", 2) }
        }
        choice("نساوم على المبلغ", "Haggle over the amount") {
            check(Skill.TRADE, 3)
            success("قلت إن القافلة الفقيرة لا تُحلب مرتين، وإن الموسم كان قاسيًا على الجميع. ضحك الفرسان ورضوا بنصف ما طلبوا.",
                "You said a poor caravan can't be milked twice and the season had been hard on everyone. The riders laughed and settled for half.") { gold(-35); rep("wolves", 2) }
            failure("لم يعجب كبيرَهم الجدال في الحر. صفّر، فاقترب الفرسان من الإبل.",
                "Their leader didn't care to argue in the heat. He whistled, and the riders closed in on the camels.") { encounter("wolf_band_riders") }
        }
        choice("نرفض ونستعد لهم", "Refuse and stand ready") {
            outcome("أنختم الإبل في حلقة ووقف الرجال أمامها. هزّ كبيرهم رأسه بأسف حقيقي، ثم أعطى الإشارة.",
                "You couched the camels in a ring and the crew stood in front of them. Their leader shook his head with genuine regret, then gave the signal.") { rep("road_wardens", 3); encounter("wolf_band_riders") }
        }
    },

    event("late_cracked_skins", Trigger.TRAVEL) {
        title("قِرب تتشقق", "Splitting Waterskins")
        text("بعد موسم كامل من الشمس والرمل بدأت القِرب القديمة تتشقق عند الدرزات، والماء يرشح منها قطرة قطرة على جنوب الإبل. صباح اليوم وجدتم واحدة منها شبه فارغة، وأخرى تبكي كأنها حزينة على فراق ما فيها. الطريق إلى {dest} طويل، وكل قطرة على الأرض قطرة لن تُشرب.",
            "After a whole season of sun and sand, the old waterskins are splitting at the seams, dripping steadily down the camels' flanks. This morning one was found nearly empty, and another was weeping as if mourning its contents. The road to {dest} is long, and every drop on the ground is a drop nobody drinks.")
        cond(minDay(90), season(SeasonPhase.QAYZ))
        art = "road"
        choice("نستبدلها بالقِرب الجلدية", "Swap in our spare hide skins") {
            requires(item("hide_waterskins"))
            outcome("أخرجتم القِرب الجلدية المدبوغة وصببتم فيها ما بقي. لم تفلت قطرة بعدها.",
                "You brought out the tanned hide skins and poured in what was left. Not another drop escaped.") { water(-1) }
        }
        choice("نسدّ الدرزات بالسمن", "Seal the seams with ghee") {
            requires(hasGood("ghee", 2))
            outcome("دهنتم الدرزات بالسمن المذاب حتى لانت والتأمت. رائحة غريبة، وقِرب لا ترشح.",
                "You worked melted ghee into the seams until they softened and closed. A strange smell, but skins that hold.") { good("ghee", -2); water(1) }
        }
        choice("نشرب ما يرشح قبل أن يضيع", "Drink what's leaking before it's lost") {
            outcome("شرب الجميع أكثر من حاجتهم في يوم واحد، ثم عطشوا في اليوم التالي كعادتهم. الماء الضائع ضائع، ولو في البطون.",
                "Everyone drank more than they needed in a single day, then got thirsty the next day as usual. Wasted water is wasted, even if it goes down a throat.") { water(-5); morale(2) }
        }
        choice("يخيطها أمهر الرفاق يدًا", "Let the handiest of the crew stitch them") {
            check(Skill.PROVISION, 2)
            success("[[جلس|جلست]] {actor} في الظل بإبرة غليظة وخيط من وبر، [[ورقّع|ورقّعت]] القِرب واحدة واحدة.",
                "{actor} sat in the shade with a thick needle and camel-hair thread and patched the skins one by one.") { water(-2); actorMorale(4) }
            failure("انفتق الرقع الأول عند أول ملء، وضاع معه ماء أكثر مما لو تُركت القربة على حالها.",
                "The first patch burst at the first filling, taking more water with it than if the skin had been left alone.") { water(-6) }
        }
    },

    event("late_dry_lightning", Trigger.TRAVEL) {
        title("برق بلا مطر", "Lightning Without Rain")
        text("تكدّست غيوم رمادية فوق الأفق عند العصر، ولمع البرق في بطونها حتى صاح الرجال فرحًا: مطر في القيظ! لكن المطر يتبخر قبل أن يلمس الأرض، فلا يبقى منه إلا خيوط معلقة في الهواء ورائحة تراب حار. ثم يتقدّم تحت الغيم جدار من الغبار نحوكم، والإبل ترفع رؤوسها وترتجف.",
            "Grey clouds pile up over the horizon in the late afternoon, and lightning flickers in their bellies until the crew cheer: rain in the qayz! But the rain evaporates before it reaches the ground, leaving only threads hanging in the air and the smell of hot earth. Then, beneath the clouds, a wall of dust starts rolling towards you, and the camels lift their heads and tremble.")
        cond(minDay(95), season(SeasonPhase.QAYZ), biome(Biome.GRAVEL, Biome.SAND, Biome.STEPPE, Biome.SABKHA))
        art = "storm"
        choice("نعقل الإبل ونغطي الأحمال", "Hobble the camels and cover the loads") {
            check(Skill.ANIMALS, 3)
            success("عقلتم الإبل وغطيتم الأحمال قبل أن يصل الغبار بدقيقة. مرّ الجدار فوقكم، وخرجتم منه رماديين لكن كاملين.",
                "You had the camels hobbled and the loads covered a minute before the dust hit. The wall rolled over you, and you came out grey from head to toe, but whole.") { morale(2) }
            failure("فزعت ناقتان قبل أن تُعقلا وانطلقتا في الغبار. أعدتموهما بعد ساعات، وبعض الحمل لم يعد.",
                "Two camels bolted into the dust before you could hobble them. You got them back hours later; some of the cargo you didn't.") { loseCargoPct(5); camelHealth(-5) }
        }
        choice("نفرد الأقمشة لنجمع ما يقطر", "Spread cloths to catch whatever falls") {
            outcome("فرشتم كل قماش عندكم على أمل قطرة. جمعتم كفًّا من الماء الموحل وكثيرًا من الغبار، وضحكتم على أنفسكم طويلًا.",
                "You laid out every cloth you owned in hope of a drop. You collected a palmful of muddy water and a great deal of dust, and laughed at yourselves for a long time.") { water(1); morale(3); loseCargoPct(2) }
        }
        choice("نسرع إلى المنخفض قبل وصول الجدار", "Race for the hollow before the wall arrives") {
            check(Skill.NAVIGATION, 3)
            success("بلغتم منخفضًا بين رابيتين، فمرّ الغبار فوق رؤوسكم كسقف عابر.",
                "You made it to a hollow between two rises, and the dust passed overhead like a roof sliding by.") { water(-2) }
            failure("لحق بكم الجدار في العراء. ضاع يوم في انتظار أن تُرى أصابع اليد.",
                "The wall caught you in the open. A day was lost waiting until you could see your own hand again.") { days(1); water(-3) }
        }
    },

    event("late_fodder_shortage", Trigger.TRAVEL) {
        title("لا عشب ولا شجر", "Nothing Left to Graze")
        text("القيظ أحرق المراعي على طول الدرب، فلم يبقَ إلا شوك يابس ونبات مرّ لا تقربه حتى الماعز. إبلكم تنهش ما تجد ثم تنظر إليكم بعيون معاتبة. راعٍ عجوز يسوق قطيعًا هزيلًا يهزّ رأسه: «هالسنة ما فيها إلا الصبر... أو الشعير، لمن عنده». وأضلاع الإبل بدأت تبين تحت الوبر.",
            "The qayz has burned the pastures all along the road; nothing's left but dry thorns and a bitter weed even goats won't touch. Your camels pick at what they can find, then look at you reproachfully. An old herder driving a scrawny flock shakes his head: “This year there's nothing but patience… or barley, for whoever has it.” The camels' ribs are starting to show under their coats.")
        cond(minDay(90), season(SeasonPhase.QAYZ), biome(Biome.STEPPE, Biome.GRAVEL, Biome.SAND, Biome.WADI))
        art = "beast"
        choice("نطعمها من الشعير الذي نحمله", "Feed them from the barley we carry") {
            requires(hasGood("barley", 6))
            outcome("فتحتم أكياس الشعير، فأكلت الإبل بنهم وعادت الحياة إلى خطاها. البضاعة نقصت، والقافلة اكتملت.",
                "You opened the barley sacks and the camels ate greedily, the life coming back into their stride. Less to sell, but a whole caravan.") { good("barley", -6); camelHealth(12) }
        }
        choice("نقطع أغصان السمر للإبل", "Cut acacia branches for them") {
            outcome("تسلق الرجال أشجار السمر وقطعوا أغصانًا خضراء رغم الشوك. أكلت الإبل، ونزفت الأيدي قليلًا.",
                "The crew climbed the acacias and cut green branches, thorns and all. The camels ate; the hands bled a little.") { camelHealth(6); health(-4) }
        }
        choice("نشتري علفًا من الراعي", "Buy fodder from the herder") {
            requires(gold(35))
            outcome("باعكم الراعي آخر ما عنده من التبن بثمن غالٍ، وأعطاكم معه نصيحة مجانية عن مرعى صغير في وادٍ قريب.",
                "The herder sold you the last of his straw at a stiff price, and threw in free advice about a small pasture in a nearby valley.") { gold(-35); camelHealth(8); reveal(1) }
        }
        choice("نمضي ونصبر مثلها", "Keep going and be patient, like them") {
            outcome("مشيتم، والإبل تمشي معكم صابرة. لكن الصبر على البطون الخاوية له حدود.",
                "You walked on, and the camels walked with you, patient. But patience on an empty stomach has its limits.") { camelHealth(-6) }
        }
    },

    event("late_summer_herders", Trigger.TRAVEL) {
        title("رحيل إلى المقاييظ", "Moving to the Summer Wells")
        text("قافلة من بيوت الشعر المطوية تعبر الدرب أمامكم: أسرة كاملة من البادية تنتقل بأغنامها وإبلها إلى آبار القيظ كما تفعل كل سنة. النساء يقدن الإبل المحمّلة، والصغار يسوقون الغنم بالعصي والضحك. كبير الأسرة يوقفكم مرحّبًا: «تفضلوا اشربوا حليب، وعطونا علوم الدرب... وش أخبار السوق الكبير هالسنة؟»",
            "A train of folded black tents crosses the road in front of you: a whole Bedouin family moving their sheep and camels to the summer wells, as they do every year. The women lead the laden camels; the children drive the sheep with sticks and laughter. The head of the family stops you with a welcome. “Come, drink some milk, and give us news of the road… What's the word from the Great Market this year?”")
        cond(minDay(85), season(SeasonPhase.QAYZ), biome(Biome.STEPPE, Biome.GRAVEL, Biome.SAND))
        art = "camp"
        choice("نجلس ونتبادل الأخبار", "Sit and swap the news") {
            outcome("شربتم حليبًا باردًا من قِربهم وحكيتم ما تعرفون، فردّوا بخبر عن آبار عذبة لا تعرفها الخرائط.",
                "You drank cool milk from their skins and told what you knew; in return they told you of sweet wells that no map shows.") { water(4); morale(3); reveal(1); rep("sand_tribes", 3) }
        }
        choice("نقايضهم تمرًا بسمن", "Trade dates for their ghee") {
            requires(hasGood("dates", 10))
            outcome("في المقاييظ لا نخل، والتمر عندهم أغلى من الذهب. خرجتم بسمن بري أصفر ووجوه راضية من الطرفين.",
                "There are no palms at the summer wells, and dates are worth more than gold to them. You came away with golden desert ghee and satisfied faces all round.") { good("dates", -10); good("ghee", 4); rep("sand_tribes", 4) }
        }
        choice("نشتري منهم نعجتين للطريق", "Buy a couple of ewes for the road") {
            requires(gold(40))
            outcome("اخترتم نعجتين سمينتين، وسيكون عشاء الليلة حديث القافلة حتى السوق الكبير.",
                "You picked two plump ewes, and tonight's supper will be the caravan's favourite topic all the way to the Great Market.") { gold(-40); food(8); morale(4) }
        }
        choice("نسلّم ونمضي، فالوقت ضيق", "Greet them and move on — time is short") {
            outcome("سلّمتم من على ظهور الإبل ومضيتم. لوّح لكم الصغار، وسأل أحدهم بصوت عالٍ لماذا يركض التجار دائمًا.",
                "You greeted them from the saddle and moved on. The children waved, and one asked loudly why traders are always running.") { morale(-1) }
        }
    },

    event("late_racing_camel", Trigger.TRAVEL) {
        title("هجين للبيع", "A Racing Camel for Sale")
        text("فتى يقود ناقة عمانية رشيقة، طويلة القوائم، تمشي كأنها تتمايل على لحن. يقف أمامكم بثقة التاجر الكبير: «هذي أسرع من الخبر يا عمّ. اللي يبي السوق الكبير قبل الكل، يبيها». ثمنها غالٍ كأي شيء جميل في آخر الموسم، لكن ركضها على الرمل يخطف العين. وإبلكم تنظر إليها بحسد واضح.",
            "A youth leads a sleek Omani camel, long-legged, moving as if swaying to a tune. He stands before you with the confidence of a grand merchant. “She's faster than gossip, uncle. Anyone who wants the Great Market before everyone else wants her.” Her price is steep, like everything beautiful at the end of the season, but the way she runs across the sand is a sight. Your own camels watch her with naked envy.")
        cond(minDay(90))
        art = "beast"
        choice("نشتريها بثمنها", "Buy her at his price") {
            requires(gold(180))
            outcome("عدّ الفتى الدنانير مرتين، ثم سلّمك الحبل وهمس للناقة بكلمة وداع. أسرع راحلة في القافلة صارت لك.",
                "The youth counted the coins twice, handed you the rope and whispered a goodbye to the camel. The fastest animal in the caravan is now yours.") { gold(-180); camels(1, "omani") }
        }
        choice("نساومه", "Haggle") {
            requires(gold(120))
            check(Skill.TRADE, 4)
            success("ضحك الفتى حين ذكّرته بأن أسواق آخر الموسم مكتظة بالإبل، ثم رضي. تاجر صغير، لكنه يعرف متى يربح.",
                "The youth laughed when you pointed out that end-of-season markets are crowded with camels, then gave in. A small trader, but one who knows when he's won.") { gold(-120); camels(1, "omani") }
            failure("هزّ الفتى رأسه بأدب جمّ: «لا يا عمّ، هذي ما تُرخَّص». ومضى بها.",
                "The youth shook his head with great courtesy. “No, uncle, not her — she's not for bargaining.” And off he went with her.") { morale(-2) }
        }
        choice("نعرض عليه ناقة متعبة مع الفرق", "Offer a tired camel plus the difference") {
            requires(camelsAtLeast(3), gold(80))
            outcome("فحص الفتى ناقتكم المتعبة بعين خبيرة، وقبل بها مع ثمانين دينارًا. خسرتم ظهرًا متعبًا وربحتم ساقين سريعتين.",
                "The youth examined your weary camel with an expert eye and took her plus eighty dinars. You traded a tired back for a pair of fast legs.") { camels(-1); gold(-80); camels(1, "omani") }
        }
        choice("نتمنى له بيعًا موفقًا ونمضي", "Wish him luck and move on") {
            outcome("تمنيتم له بيعًا موفقًا ومضيتم. ظلّت عيون الإبل معلقة بالناقة حتى غابت.",
                "You wished him a good sale and moved on. Your camels' eyes stayed on her until she was out of sight.") { }
        }
    },

    event("late_rival_truce", Trigger.TRAVEL) {
        title("هدنة القيظ", "A Truce for the Heat")
        text("فارس من قافلة {rival} يلحق بكم ويناولكم رسالة مختومة. الخط أنيق والكلام أنيق أكثر: «بيننا وبين السوق الكبير أيام من النار. لا داعي لنهلك الإبل في السباق؛ نستريح يومين عند البئر القادمة، ونكمل معًا كأهل الدرب». الفارس ينتظر الجواب، وعيناه تتفحصان إبلكم أكثر مما يليق برسول.",
            "A rider from {rival}'s caravan catches up and hands you a sealed letter. The handwriting is elegant; the wording more elegant still: “Between us and the Great Market lie days of fire. Why kill our camels racing? Let us both rest two days at the next well, then go on together like decent people of the road.” The rider waits for an answer, eyeing your camels rather more closely than a messenger should.")
        cond(minDay(90), rivalNear())
        weight = 12.0
        art = "road"
        choice("نقبل الهدنة ونستريح", "Accept the truce and rest") {
            outcome("استرحتم عند البئر ورجال {rival} يستريحون إلى جواركم، والإبل تشكركم بصمت. هدنة صادقة... على ما يبدو.",
                "You rested at the well with {rival}'s people resting beside you, and the camels thanked you in silence. An honest truce… apparently.") { days(1); camelHealth(10); rep("cameleers", 3) }
        }
        choice("نقبل، ثم نرحل في جنح الليل", "Accept — then slip away by night") {
            check(Skill.NAVIGATION, 3)
            success("انسللتم بعد منتصف الليل بلا جرس ولا صوت. حين أصبحوا كنتم على بعد مرحلة، وفي السوق سيُقال إنكم أذكى منهم... أو أقل وفاءً.",
                "You slipped away after midnight without a bell or a sound. By the time they woke you were a full stage ahead — and the market will say you were cleverer than them. Or less trustworthy.") { morale(5); rep("cameleers", -6) }
            failure("تعثّرت ناقة بحبل خيمة في الظلام، فاستيقظ رجال {rival} على الصخب. لا هدنة بعد الليلة، ولا وجه.",
                "A camel tripped over a tent rope in the dark and {rival}'s people woke to the racket. No truce after tonight — and no face to save.") { morale(-4); rep("cameleers", -8) }
        }
        choice("نرد بأدب: الطريق للجميع", "Decline politely: the road belongs to all") {
            outcome("كتبتم: «الطريق مفتوح، وكل قافلة أدرى بإبلها». ابتسم الرسول ابتسامة صغيرة، كأن هذا ما توقعه تمامًا.",
                "You wrote back: “The road is open, and every caravan knows its own camels best.” The messenger gave a small smile, as if that was exactly what he'd expected.") { morale(2) }
        }
        choice("نسامر الرسول ونسأله عن قافلتهم", "Chat with the messenger about their caravan") {
            check(Skill.TRADE, 3)
            success("قهوة وتمر وأسئلة بريئة، فإذا بالرسول يذكر أن إبلهم منهكة وماءهم قليل، ويذكر الدرب الذي ينوون سلوكه. الهدنة إذن حاجتهم لا كرمهم.",
                "Coffee, dates and innocent questions — and the messenger let slip that their camels are spent, their water's short, and which road they mean to take. So the truce is their need, not their generosity.") { morale(4); reveal(1) }
            failure("كان الرسول أذكى من قهوتك؛ شرب وابتسم ولم يقل شيئًا، ثم سألك هو عن إبلك.",
                "The messenger was sharper than your coffee: he drank, smiled, said nothing — and then asked you about your camels.") { morale(-2) }
        }
    },

    event("late_rival_stray_camel", Trigger.TRAVEL) {
        title("ناقة بوسم المنافس", "A Camel with the Rival's Brand")
        text("عند الفجر وجدتم بين إبلكم ناقة غريبة تحمل قربتين ممتلئتين، وعلى فخذها وسم قافلة {rival}. يبدو أنها شردت في الليل وتبعت رائحة إبلكم. قافلتهم ليست بعيدة، ولا شك أنهم يبحثون عنها الآن وماؤهم ناقص بقدر ما تحمل. {actor} [[يمسك|تمسك]] برسنها [[وينظر|وتنظر]] إليك، فالقرار ليس سهلًا.",
            "At dawn you find a stranger among your camels: a she-camel carrying two full waterskins, with {rival}'s brand on her flank. She must have strayed in the night and followed the smell of your herd. Their caravan isn't far, and they'll be searching for her now, short of all the water she carries. {actor} holds her halter and looks at you. It isn't an easy call.")
        cond(minDay(80), rivalNear())
        weight = 12.0
        art = "beast"
        choice("نعيدها إليهم", "Return her to them") {
            outcome("قدتم الناقة إلى مضاربهم بأنفسكم. تلعثم وكيل {rival} بالشكر، وانتشر بين الجمّالين أنكم أهل أمانة.",
                "You led the camel to their camp yourselves. {rival}'s steward stammered his thanks, and word spread among the cameleers that you can be trusted.") { rep("cameleers", 6); morale(3) }
        }
        choice("نبقيها حتى يأتوا ويطلبوها", "Keep her until they come asking") {
            outcome("لم يأتِ أحد قبل أن ترحلوا، فرحلت معكم. بلا مائها سيتأخرون يومًا على الأقل... ولن ينسوا في قافلة من انتهت ناقتهم.",
                "Nobody came before you broke camp, so she left with you. Without her water they'll be held up a day at least — and they won't forget whose string she ended up in.") { camels(1); water(8); rep("cameleers", -6) }
        }
        choice("نبيعها لراعٍ عابر", "Sell her to a passing herder") {
            outcome("دفع الراعي بلا أسئلة. المال في الجيب، والوسم في ذمة غيركم، والضمير... يحتاج وقتًا ليهدأ.",
                "The herder paid and asked no questions. Coin in your pocket, the brand someone else's problem, and your conscience… will take a while to settle.") { gold(60); morale(-4); rep("cameleers", -4) }
        }
        choice("نعيدها مع بيتين لاذعين", "Return her with a cheeky couplet") {
            check(Skill.LORE, 2)
            success("ربطتم في الرسن بيتين من الشعر عن «تجار لا يعرفون عدّ إبلهم». ضحك السوق كله، وضحك حتى بعض رجال {rival}.",
                "You tied two lines of verse to the halter about “merchants who can't count their own camels”. The whole market laughed — even some of {rival}'s people.") { rep("cameleers", 3); morale(6) }
            failure("جاء الشعر ثقيلًا، والقافية أعرج من أي ناقة. أعادوها شاكرين، وتندّروا ببيتيك.",
                "The verse came out clunky, with rhymes lamer than any camel. They thanked you for her — and made fun of your couplet.") { rep("cameleers", 3); morale(-2) }
        }
    },

    event("late_toll_rush", Trigger.TRAVEL) {
        title("مكس الزحام", "The Rush-Hour Toll")
        text("في أضيق نقطة من الدرب نصب رجال حبلًا عبر الطريق وجلسوا في ظل خيمة. «المكس تضاعف ثلاث مرات»، يعلن كبيرهم بلا خجل، «الموسم في آخره، والقوافل كثيرة، والطريق طريقنا». خلفكم قافلتان تنتظران دورهما وتتذمران، وأمامكم ساعات قليلة قبل أن يشتد الحر.",
            "At the narrowest point of the road, men have strung a rope across the way and settled in the shade of a tent. “The toll has tripled,” their chief announces without a blush. “It's the end of the season, the caravans are many, and the road is ours.” Behind you two caravans wait their turn, grumbling, and you've only a few hours before the heat sets in.")
        cond(minDay(95), biome(Biome.WADI, Biome.MOUNTAIN, Biome.HARRAH))
        art = "toll"
        choice("ندفع ونعبر", "Pay and pass") {
            outcome("دفعتم ما طلبوا وعبرتم، والقافلتان خلفكم تتمتمان بكلام لا يُكتب.",
                "You paid what they asked and went through, while the two caravans behind muttered things that can't be written down.") { gold(-60) }
        }
        choice("نطالبهم بإذن حرس الدروب", "Demand to see their Road Wardens' permit") {
            check(Skill.TRADE, 3)
            success("تلعثم كبيرهم، ثم أنزل الحبل وقال إن مكس اليوم «تخفيض لأهل الذوق». عبرت القوافل الثلاث تضحك.",
                "Their chief stammered, then lowered the rope and declared today's toll “discounted for people of taste”. All three caravans went through laughing.") { gold(-15); rep("cameleers", 4); morale(4) }
            failure("أخرج كبيرهم ورقة بختم باهت لا يُقرأ، وأضاف عشرة دنانير «رسم جدال».",
                "Their chief produced a paper with a faded, illegible seal and added ten dinars as an “arguing fee”.") { gold(-70) }
        }
        choice("نتفق مع القافلتين ونعبر معًا", "Band together with the other caravans and push through") {
            outcome("تقدّمت القوافل الثلاث معًا، فقام رجال المكس إلى عصيهم وسيوفهم. لم يعد في الأمر كلام.",
                "The three caravans advanced together, and the toll men reached for their sticks and blades. There was no more talking to be done.") { rep("cameleers", 3); encounter("toll_men") }
        }
        choice("نريهم رمز حرس الدروب", "Show them the Road Wardens' token") {
            requires(item("wardens_token"))
            outcome("ما إن رأوا الرمز حتى تذكّروا موعدًا عاجلًا في مكان آخر. انفكّ الحبل وانفضّ الجمع.",
                "One look at the token and they remembered an urgent appointment elsewhere. The rope came down and the gathering melted away.") { rep("road_wardens", 4); rep("cameleers", 4) }
        }
    },

    event("late_veil_seller", Trigger.TRAVEL) {
        title("بيّاعة اللثام", "The Veil Seller")
        text("امرأة على حمار رمادي تعترض القافلة، وعلى سرجها رزم من أقمشة خفيفة بيضاء ونيلية. «لثام من قطن السواحل، ينسج الهوا نسج»، تقول وهي تلف واحدًا على وجهها لتريكم. «في القيظ ما يمشي إلا الملثّم أو المجنون». الرجال يضحكون، لكن أكثرهم يتحسس شفاهه المتشققة. والسعر، بالطبع، سعر آخر الموسم.",
            "A woman on a grey donkey hails the caravan, her saddle heaped with bundles of light cloth in white and indigo. “Veils of coastal cotton — they practically weave the breeze,” she says, winding one around her face to show you. “In the qayz, only the veiled and the mad go walking.” The crew laugh, but most of them are touching their cracked lips. The price, naturally, is an end-of-season price.")
        cond(minDay(85), season(SeasonPhase.QAYZ), lacksItem("sun_veils"))
        art = "road"
        choice("نشتري لثامًا للجميع", "Buy veils for everyone") {
            requires(gold(60))
            outcome("لفّ الجميع وجوههم وتباهوا بالألوان كأنهم في عرس. الشمس صارت عدوًا أقل خطرًا بقليل.",
                "Everyone wrapped up and showed off their colours as if dressed for a wedding. The sun became a slightly less dangerous enemy.") { gold(-60); item("sun_veils"); morale(3) }
        }
        choice("نقايضها بصوف", "Trade wool for them") {
            requires(hasGood("wool", 5))
            outcome("فرحت بالصوف للشتاء القادم، وأعطتكم لثامًا لكل واحد وزادت واحدًا «للناقة الحلوة».",
                "She was pleased to have wool for the coming winter, gave you a veil apiece and threw in an extra one “for the pretty camel”.") { good("wool", -5); item("sun_veils") }
        }
        choice("نساومها حتى تضحك", "Haggle until she laughs") {
            check(Skill.TRADE, 3)
            success("ساومتموها حتى ضحكت وقالت: «خذوها وفكّوني!». لثام بنصف السعر، ونكتة بلا ثمن.",
                "You haggled until she burst out laughing. “Take them and let me go!” Veils at half price, and a joke thrown in for free.") { gold(-30); item("sun_veils") }
            failure("ساومتم، فساومت أفضل منكم، وانصرفت على حمارها بالسعر الأول وابتسامة المنتصر.",
                "You haggled; she haggled better, and trotted off on her donkey with her original price intact and a winner's smile.") { morale(-1) }
        }
        choice("نلف وجوهنا بما عندنا", "Make do with our own headcloths") {
            outcome("لففتم أطراف العمائم على الوجوه. ليست لثامًا، لكنها أفضل من لا شيء... بقليل.",
                "You wound the ends of your headcloths around your faces. Not proper veils, but better than nothing. Just.") { health(-3) }
        }
    },

    event("late_wadi_last_pool", Trigger.TRAVEL) {
        title("آخر غدير في الوادي", "The Last Pool in the Wadi")
        text("في قاع الوادي بقيت بركة واحدة من سيول الوسم، تنكمش كل يوم شبرًا، وحولها حلقة من الطين المشقق. على حافتها قطيع من الوعول يشرب بحذر، وراعية صغيرة مع غنمها تنتظر أن تنتهي الوعول. إبلكم عطشى وتشمّ الماء من بعيد، ولو نزلت كلها دفعة واحدة لن يبقى في البركة إلا وحل.",
            "At the bottom of the wadi, one pool from the Wasm floods still survives, shrinking a hand's breadth every day inside a ring of cracked mud. At its edge a herd of ibex drinks warily, and a young shepherd girl with her flock waits for them to finish. Your camels are parched and can smell the water from afar — and if they all wade in at once, there'll be nothing left but mud.")
        cond(minDay(85), season(SeasonPhase.QAYZ), biome(Biome.WADI))
        art = "oasis"
        choice("ننتظر دورنا ونسقي على مهل", "Wait our turn and water slowly") {
            outcome("انتظرتم حتى شربت الوعول والغنم، ثم سقيتم ناقة ناقة. شكرتكم الراعية بخبر عن مرعى في أعلى الوادي.",
                "You waited until the ibex and the sheep had drunk, then watered your camels one at a time. The shepherd girl thanked you with news of a pasture further up the valley.") { days(1); water(10); camelHealth(6); rep("sand_tribes", 3) }
        }
        choice("نسقي الآن قليلًا قليلًا", "Water now, a few at a time") {
            check(Skill.ANIMALS, 3)
            success("أنزلتم الإبل اثنتين اثنتين بحزم ولطف، فشربت كلها وبقي الماء صافيًا لمن بعدكم.",
                "You led the camels down two at a time, firm and gentle, and they all drank while the water stayed clear for whoever came next.") { water(8); camelHealth(4) }
            failure("اندفعت الإبل كلها إلى البركة دفعة واحدة، فصار الماء طينًا. نظرت إليكم الراعية نظرة لن تنسوها.",
                "The whole string charged into the pool at once and turned it to mud. The shepherd girl gave you a look you won't forget.") { water(3); camelHealth(2); rep("sand_tribes", -3) }
        }
        choice("نملأ القِرب فقط ونمضي", "Fill the skins only and move on") {
            outcome("ملأتم القِرب بالدلو بعيدًا عن الحافة، وتركتم الإبل تصبر إلى البئر التالية. لم تشكركم على ذلك.",
                "You filled the skins with a bucket, well back from the edge, and left the camels to hold out for the next well. They did not thank you for it.") { water(6); camelHealth(-3) }
        }
    },

    event("late_salt_glare", Trigger.TRAVEL) {
        title("وهج الملح", "Salt Glare")
        text("السبخة في الظهيرة مرآة بيضاء لا نهاية لها، والشمس ترتدّ عنها إلى العيون كأنها إبر. بعد ساعتين صار الرجال يمشون بنصف إغماضة، والدموع تسيل على الخدود المالحة، و{actor} [[يشكو|تشكو]] من أن الدنيا صارت كلها بيضاء. الإبل وحدها تمشي غير مكترثة، كأنها اعتادت النظر إلى الملح منذ ولدت.",
            "At noon the salt flat is an endless white mirror, and the sun bounces off it into your eyes like needles. Two hours in, the crew are walking with their eyes half shut, tears running down salty cheeks, and {actor} complains that the whole world has turned white. Only the camels plod on unbothered, as if they've been staring at salt since birth.")
        cond(minDay(80), biome(Biome.SABKHA), weather(Weather.CLEAR, Weather.HOT, Weather.SCORCHING))
        art = "road"
        choice("نسوّد ما تحت العيون بالفحم", "Smear charcoal under our eyes like salt-flat folk") {
            check(Skill.LORE, 2)
            success("سوّدتم ما تحت العيون بفحم النار، فخفّ الوهج وضحك الجميع من منظر بعضهم. صارت القافلة كأنها فرقة من البوم الحكيم.",
                "You blackened the skin under your eyes with charcoal from the fire. The glare eased, and everyone laughed at everyone else: the caravan looked like a company of very wise owls.") { morale(3) }
            failure("سال الفحم مع العرق إلى العيون، فصار الوهج والحريق معًا.",
                "The charcoal ran into everyone's eyes with the sweat, adding stinging to the glare.") { health(-4) }
        }
        choice("نسدل اللثام حتى الحواجب", "Pull our veils down low") {
            requires(item("sun_veils"))
            outcome("أسدلتم اللثام حتى الحواجب، فصار الوهج ظلًا رماديًا محتملًا.",
                "You pulled your veils down to the eyebrows, and the glare softened into a bearable grey.") { morale(2) }
        }
        choice("نتوقف حتى العصر", "Stop until late afternoon") {
            outcome("أنختم الإبل وانتظرتم حتى مالت الشمس. خسرتم نصف نهار، وسلمت العيون.",
                "You couched the camels and waited until the sun leaned west. Half a day lost; every eye saved.") { days(1); water(-2) }
        }
        choice("نمشي مغمضين ونترك الإبل تقود", "Walk with eyes shut and let the camels lead") {
            check(Skill.ANIMALS, 3)
            success("أمسك كل واحد بذيل ناقة وأغمض عينيه. مشت الإبل على درب تعرفه، ووصلتم بعيون حمراء وقلوب ممتنة للإبل.",
                "Everyone held a camel's tail and closed their eyes. The camels walked a path they knew, and you arrived red-eyed and grateful to the beasts.") { morale(2) }
            failure("قادتكم الإبل إلى بقعة طين لامعة، فغاصت الأقدام والأخفاف، والعيون ما زالت تحترق.",
                "The camels led you straight into a glistening patch of mud. Feet and pads sank, and the eyes still burned.") { health(-5); camelHealth(-4) }
        }
    },

    event("late_steppe_fire", Trigger.TRAVEL) {
        title("نار في الروضة", "Fire on the Steppe")
        text("العشب اليابس في الروضة اشتعل من شرارة لا يعرف أحد مصدرها، والنار تزحف مع الريح نحو الدرب في خط برتقالي طويل. الدخان يسدّ الأفق، والإبل تشخر وتشدّ الأرسان. وفي الجهة الأخرى رعاة يضربون اللهب بالعباءات والأغصان ليحموا قطعانهم، ويصيحون طالبين أي يد تساعد.",
            "The dry grass of the steppe has caught from a spark nobody can account for, and the fire is creeping downwind towards the road in a long orange line. Smoke blots out the horizon; the camels snort and strain at their halters. On the far side, herders are beating at the flames with cloaks and branches to save their flocks, shouting for any help they can get.")
        cond(minDay(90), season(SeasonPhase.QAYZ), biome(Biome.STEPPE))
        art = "storm"
        choice("نساعد الرعاة في إطفائها", "Help the herders beat it out") {
            outcome("ضربتم النار بالعباءات حتى خمدت، ووجوهكم سوداء من الدخان. أكرمكم الرعاة بما عندهم من لبن وتمر، وقالت عيونهم ما لم تقله الألسن.",
                "You beat at the fire with your cloaks until it died, faces black with smoke. The herders pressed milk and dates on you, and their eyes said the rest.") { health(-6); food(4); water(3); rep("sand_tribes", 6); morale(3) }
        }
        choice("نلتف حول النار من بعيد", "Swing wide around the fire") {
            outcome("أخذتم دربًا طويلًا بعيدًا عن اللهب والدخان. وصلتم متأخرين، لكن بلا حروق.",
                "You took a long detour well clear of the flames and smoke. Late, but unsinged.") { days(1); water(-3) }
        }
        choice("نعبر من فجوة في خط النار", "Dash through a gap in the fire line") {
            check(Skill.ANIMALS, 3)
            success("حثثتم الإبل عبر رقعة احترقت وبردت قبل أن تُغلق الفجوة. خرجتم والدخان في الثياب، والوقت في الجيب.",
                "You drove the camels across a patch already burned out and cool, before the gap closed. You came out with smoke in your clothes and time in your pocket.") { camelHealth(-3) }
            failure("فزعت الإبل من اللهب وتفرقت في الدخان. جمعتموها بعد ساعات، وبعض الأحمال لسعها الشرر.",
                "The camels panicked at the flames and scattered into the smoke. You rounded them up hours later, some of the loads scorched by sparks.") { camelHealth(-8); loseCargoPct(5) }
        }
    },

    event("late_coast_humidity", Trigger.TRAVEL) {
        title("رطوبة الساحل", "The Coast's Wet Heat")
        text("الحر على الساحل غير الحر في الصحراء: هواء ثقيل مبلول يلتصق بالجلد كثوب مبتل، والعرق لا يجف أبدًا. منذ يومين صار التمر يتعرّق في الأكياس، والقماش يفوح برائحة الرطوبة، و{actor} [[يقسم|تقسم]] أن البحر نفسه يتصبب عرقًا. إن لم تُهوَّ الأحمال قريبًا، سيأكل العفن منها نصيبه.",
            "Heat on the coast is a different animal from heat in the desert: thick, damp air that clings like a wet shirt, and sweat that never dries. For two days the dates have been sweating in their sacks and the cloth has smelled of damp, and {actor} swears the sea itself is perspiring. If the loads aren't aired soon, mould will take its share.")
        cond(minDay(85), season(SeasonPhase.QAYZ), biome(Biome.COAST), cargoAtLeast(6))
        art = "coast"
        choice("نفرد الأحمال يومًا في النسيم", "Spread the loads out in the breeze for a day") {
            outcome("فرشتم البضاعة على حصائر في مهبّ النسيم، وقلّبتموها حتى المساء. يوم ضائع، وبضاعة سليمة.",
                "You spread the goods on mats in the sea breeze and turned them until evening. A day lost, the cargo saved.") { days(1) }
        }
        choice("نمضي ونقبل الخسارة", "Push on and accept the loss") {
            outcome("مضيتم، وحين فتحتم الأكياس في المنزل التالي كان العفن قد سبقكم إلى بعضها.",
                "You pressed on, and when you opened the sacks at the next stop, the mould had got to some of them first.") { loseCargoPct(6) }
        }
        choice("نغلّف البضاعة بالقش والجرار", "Pack the goods in straw and sealed jars") {
            requires(anyOf(item("straw_crates"), item("sealed_jars")))
            outcome("القش يمتص البلل والجرار تحبسه خارجها. وصلت البضاعة جافة كأنها لم ترَ البحر.",
                "The straw soaks up the damp and the jars shut it out. The cargo arrived as dry as if it had never seen the sea.") { morale(2) }
        }
        choice("نبيع التمر المتعرّق للصيادين", "Sell the sweating dates to fishermen") {
            requires(hasGood("dates", 8))
            outcome("الصيادون يحبون التمر الطري ولا يسألون لماذا هو طري. بعتموه قبل أن يفسد بثمن مقبول.",
                "Fishermen love soft dates and never ask why they're soft. You sold them before they turned, at a fair enough price.") { good("dates", -8); gold(30) }
        }
    },

    event("late_highland_respite", Trigger.TRAVEL) {
        title("ظلال المدرجات", "In the Shade of the Terraces")
        text("كلما صعدتم في السراة برد الهواء قليلًا، حتى بلغتم مدرجات خضراء يسقيها ماء الغيول. مزارع عجوز يقطف الرمان ويناديكم: «انزلوا تقيّلوا عندنا، القيظ تحت ما يرحم، وهنا النسمة ببلاش». ظل الأشجار يغري الرجال، والإبل تمدّ أعناقها نحو العشب الأخضر. لكن السوق الكبير لا يقترب ما دامت القافلة جالسة.",
            "The higher you climb into the highlands, the cooler the air, until you reach green terraces watered by mountain springs. An old farmer picking pomegranates calls out: “Come and rest the heat out with us — the qayz down there is merciless, and up here the breeze is free.” The shade tempts the crew, and the camels stretch their necks towards the green grass. But the Great Market won't get any closer while the caravan sits.")
        cond(minDay(85), season(SeasonPhase.QAYZ), biome(Biome.MOUNTAIN))
        art = "mountain"
        choice("نقيّل يومًا كاملًا", "Rest out a whole day") {
            outcome("نام الرجال تحت أشجار الرمان، ورعت الإبل حتى شبعت، وملأتم القِرب من الغيل البارد. نهضتم كأن الموسم بدأ للتو.",
                "The crew slept under the pomegranate trees, the camels grazed their fill, and you topped up the skins from the cold spring. You rose as if the season had only just begun.") { days(1); morale(7); camelHealth(10); water(8) }
        }
        choice("نشتري عسلًا ورمانًا ونكمل", "Buy honey and pomegranates and move on") {
            requires(gold(60))
            outcome("حمّلتم جرار عسل السدر للسوق الكبير وسلالًا من الرمان للطريق. حلاوة في الأحمال وحلاوة في الأفواه.",
                "You loaded jars of sidr honey for the Great Market and baskets of pomegranates for the road. Sweetness in the packs and in every mouth.") { gold(-60); good("honey", 2); food(4); morale(2) }
        }
        choice("نساعده في القطاف مقابل الزاد", "Help with the harvest in exchange for food") {
            outcome("قطفتم معه حتى العصر، فملأ أكياسكم بالرمان والقمح، وودّعكم كأنكم من أهل بيته.",
                "You picked alongside him until mid-afternoon; he filled your sacks with pomegranates and wheat and saw you off like family.") { days(1); food(8); rep("highland_clans", 5) }
        }
        choice("نشكره ونكمل الطريق", "Thank him and press on") {
            outcome("لوّحتم للمزارع ومضيتم. وظلت النسمة الباردة تلاحقكم نصف ساعة كأنها تعاتبكم.",
                "You waved to the farmer and carried on. The cool breeze followed you for half an hour, as if reproaching you.") { morale(-1) }
        }
    },

    event("late_wardens_courier", Trigger.TRAVEL) {
        title("بريد الأمناء", "The Wardens' Courier")
        text("ساعٍ على هجين أشهب يلحق بالقافلة، وعلى صدره شارة أمناء السوق الكبير. لا يتوقف إلا ليشرب: «الأمناء يقفلون دفاتر الموسم قريبًا، والميثاق ما زال بلا صاحب. يقولون إن قافلة {rival} أقرب إليه مما تظنون». ثم يرمق قِربكم وينتظر، فالسعاة أيضًا يعطشون، وبعضهم يعرف أكثر مما يقول.",
            "A courier on a grey racing camel overtakes the caravan, the badge of the Wardens of the Great Market on his chest. He stops only long enough to drink. “The Wardens close the season's books soon, and the charter still has no owner. They say {rival}'s caravan is closer to it than you'd think.” Then he eyes your waterskins and waits. Couriers get thirsty too — and some know more than they say.")
        cond(minDay(110))
        weight = 12.0
        art = "road"
        choice("نسقيه ونسأله عن أسعار السوق", "Give him water and ask about market prices") {
            outcome("شرب الساعي حتى ارتوى، ثم أخبركم بما يُطلب في السوق الكبير هذه الأيام وما يُرمى على الدكك.",
                "The courier drank his fill, then told you what's in demand at the Great Market these days — and what's being dumped on the stalls.") { water(-4); rumor(GoodCategory.LUXURY, true) }
        }
        choice("نحمّله رسالة تسجّل اسمنا عند الأمناء", "Send a letter with him registering our claim") {
            requires(gold(30))
            outcome("كتبتم إلى الأمناء أن قافلتكم قادمة ببضائع العقد الكبير. دسّ الساعي الرسالة في جرابه ودنانيركم في جيبه، ومضى كالريح.",
                "You wrote to the Wardens that your caravan is coming with the grand contract's goods. The courier tucked the letter in his satchel and your coins in his pocket, and was off like the wind.") { gold(-30); rep("great_market", 6) }
        }
        choice("نسأله عمّا يحمله المنافس", "Ask what the rival is carrying") {
            check(Skill.TRADE, 3)
            success("مقابل قطعة نقد وابتسامة، ذكر الساعي أن قافلة {rival} ما زالت تبحث عن بضاعة واحدة من بضائع العقد. السباق لم يُحسم بعد.",
                "For a coin and a smile, the courier mentioned that {rival}'s caravan is still hunting for one of the contract goods. The race isn't decided yet.") { gold(-10); morale(6) }
            failure("هزّ الساعي رأسه: «أخبار الأمناء للأمناء». وشرب من مائكم رغم ذلك.",
                "The courier shook his head. “Wardens' business is Wardens' business.” He drank your water anyway.") { water(-3) }
        }
        choice("ندلّه على البئر ونمضي", "Point him to the well and carry on") {
            outcome("دللتموه على البئر التالية ومضيتم. لكن كلامه عن الميثاق ظل يدور في رؤوس الجميع.",
                "You pointed him to the next well and carried on. But what he said about the charter kept circling in everyone's heads.") { morale(-2) }
        }
    },

    event("late_falcon_trappers", Trigger.TRAVEL) {
        title("صيّادو الصقور", "The Falcon Trappers")
        text("مع اقتراب نهاية القيظ بدأت الصقور تعبر السماء في طريق هجرتها، ونصب الصقّارون شباكهم ومكامنهم على تلّة قرب الدرب. شاب منهم يحمل على قبضته شاهينًا صغيرًا لم يُدرَّب بعد، وعيناه تلمعان: «ما بقى عندي غير هذا، وأبي أبيعه قبل ما أرجع للديرة. صقر يطرد الحبارى ويونّسكم في الطريق».",
            "With the qayz drawing to a close, falcons have begun crossing the sky on their migration, and the trappers have pitched their nets and hides on a hill near the road. One young trapper carries an untrained peregrine on his fist, eyes shining. “He's the last I've got, and I want to sell him before I head home. A falcon to flush bustard and keep you company on the road.”")
        cond(minDay(110), lacksItem("falcon"))
        art = "beast"
        choice("نشتري الشاهين", "Buy the peregrine") {
            requires(gold(110))
            outcome("علّمكم الشاب كيف يُحمل الصقر وكيف يُطعم، ثم ودّعه بنظرة طويلة. صار للقافلة عين في السماء.",
                "The young man showed you how to carry the falcon and how to feed him, then said goodbye with a long look. The caravan now has an eye in the sky.") { gold(-110); item("falcon"); morale(4) }
        }
        choice("نساعدهم في نصب الشباك يومًا", "Help them set nets for a day") {
            outcome("تعلمتم من الصقّارين صبر الصيد وحيل الطيور، وأطعموكم من صيدهم. ورحلتم بأخبار عن الدروب المقبلة.",
                "You learned the trappers' patience and the birds' tricks, and they fed you from their catch. You left with news of the roads ahead.") { days(1); food(5); reveal(1); morale(3) }
        }
        choice("نبادله بحمل من البن", "Trade him a load of coffee") {
            requires(hasGood("coffee", 5))
            outcome("قهوة لموسم كامل مقابل صقر واحد: صفقة رآها الشاب رابحة، ورأيتموها أنتم أربح.",
                "A season's worth of coffee for one falcon: the young man thought he'd done well, and you thought you'd done better.") { good("coffee", -5); item("falcon") }
        }
        choice("نتفرج على الصقور ونمضي", "Watch the falcons and move on") {
            outcome("وقفتم دقائق تتأملون الصقور تشق السماء، ثم مضيتم. منظر يذكّر المسافر بأن للسماء دروبها أيضًا.",
                "You stood for a few minutes watching the falcons cut across the sky, then moved on. A sight to remind any traveller that the sky has its roads too.") { morale(2) }
        }
    },

    event("late_merchant_letters", Trigger.TRAVEL) {
        title("سندات التاجرة", "The Merchant's Bills")
        text("قافلة صغيرة متوقفة على جانب الدرب، وناقتها الأولى تعرج. صاحبتها تاجرة أقمشة حازمة الصوت اسمها موضي، تقترب منكم بصرّة مختومة: «هذي سندات لبيت الصرف في السوق الكبير، ولازم توصل قبل ما يقفلون الدفاتر، وإلا ضاع حقي. وأنا ما أقدر ألحق». ثم تشير إلى أحمالها: «وعندي حرير زايد، لو تبون».",
            "A small caravan has stopped by the roadside, its lead camel limping. Its owner, a cloth merchant with a no-nonsense voice who introduces herself as Moudhi, approaches with a sealed bundle. “These are bills for the House of Exchange at the Great Market. They must arrive before the books close or I lose what I'm owed — and I won't make it in time.” She nods at her packs. “I've some spare silk, too, if you're interested.”")
        cond(minDay(90))
        art = "road"
        choice("نحمل سنداتها", "Carry her bills") {
            outcome("أعطتكم موضي الصرّة وشروطها مكتوبة بخط واضح، وقالت: «سمعت عنكم خير، لا تخيّبون ظني».",
                "Moudhi handed over the bundle with her terms written in a clear hand. “I've heard good things about you. Don't prove them wrong.”") { offerContract("letter_run"); rep("money_changers", 3) }
        }
        choice("نشتري الحرير بسعر الطريق", "Buy her silk at a road price") {
            requires(gold(120))
            outcome("باعتكم الحرير بأقل من سعر السوق، فالبيع هنا خير من حمله على ناقة عرجاء. ربح للطرفين.",
                "She sold you the silk below market price — better to sell it here than carry it on a lame camel. A good deal for both sides.") { gold(-120); good("silk", 2) }
        }
        choice("نفحص ناقتها", "Take a look at her camel") {
            check(Skill.ANIMALS, 3)
            success("وجدتم حصاة مغروسة في الخف فنزعتموها. قامت الناقة تمشي، وأصرّت موضي على أن تهديكم ثوبًا من حريرها.",
                "You found a stone lodged in the pad and worked it free. The camel walked again, and Moudhi insisted on giving you a length of her silk.") { good("silk", 1); rep("weavers", 4) }
            failure("لم تعرفوا علّة الناقة، وضاع نصف يوم في المحاولة. شكرتكم موضي على أي حال.",
                "You couldn't work out what ailed the camel and lost half a day trying. Moudhi thanked you all the same.") { days(1) }
        }
        choice("نعتذر، فلسنا سعاة بريد", "Apologise — we're not a postal service") {
            outcome("هزّت موضي رأسها بتفهّم وعادت إلى ناقتها العرجاء. ستجد غيركم، أو لا تجد.",
                "Moudhi nodded, understanding, and went back to her limping camel. She'll find someone else — or she won't.") { }
        }
    },

    // ============================================================================================ TOWN (12)

    event("late_charter_odds", Trigger.TOWN) {
        title("رهان المقهى", "The Coffeehouse Odds")
        text("على جدار مقهى في {node} لوح خشبي كتب عليه أحدهم أسماء القوافل المتسابقة إلى ميثاق الموسم، وأمام كل اسم خطوط بالفحم: رهانات الزبائن. اسم {rival} في الأعلى وأمامه خطوط كثيرة، واسم قافلتك في الأسفل وأمامه خط واحد مرتجف. صاحب المقهى يصبّ لك فنجانًا ويبتسم: «الناس تحب تراهن على الخسران... أحيانًا».",
            "On the wall of a {node} coffeehouse hangs a wooden board where someone has chalked the names of the caravans racing for the season's charter, each with charcoal tally marks beside it: the customers' bets. {rival}'s name sits at the top with a thicket of marks; yours is near the bottom with one shaky line. The owner pours you a cup and grins: “People love betting on the underdog… occasionally.”")
        cond(minDay(90), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.PORT, NodeKind.GREAT_MARKET))
        weight = 11.0
        art = "market"
        choice("نضع رهانًا على أنفسنا", "Put a bet on ourselves") {
            requires(gold(30))
            outcome("خططت بالفحم خطًا ثانيًا أمام اسمك، فصفّق المقهى كله. لم يتغير شيء في الدفاتر، لكن رجالك خرجوا يمشون أطول قامة.",
                "You chalked a second line beside your name, and the whole coffeehouse applauded. Nothing changed in the ledgers, but your crew walked out a little taller.") { gold(-30); morale(8); repLocal(2) }
        }
        choice("ندفع جولة ونصغي لما يقال", "Buy a round and listen") {
            requires(gold(15))
            outcome("انحلّت الألسن مع الفناجين: أي بضاعة يطلبها الأمناء، وأي سوق ما زال فيه منها شيء.",
                "Tongues loosened with the coffee: which goods the Wardens are after, and which markets still have any left.") { gold(-15); rumor(GoodCategory.AROMATIC, true) }
        }
        choice("نمسح اسم {rival} مازحين", "Jokingly rub out {rival}'s name") {
            check(Skill.LORE, 3)
            success("مسحت الاسم بكمّك وقلت: «كنت أنفض الغبار». ضحك المقهى حتى سالت الدموع، وصارت النكتة على كل لسان في {node}.",
                "You wiped the name with your sleeve and said: “Just dusting.” The coffeehouse laughed till it cried, and by evening the joke was on every tongue in {node}.") { morale(6); repLocal(4) }
            failure("لم يضحك أحد. أعاد صاحب المقهى كتابة الاسم بخط أكبر، ورمقك كأنك كسرت فنجانًا.",
                "Nobody laughed. The owner rewrote the name in bigger letters and looked at you as if you'd broken a cup.") { repLocal(-3) }
        }
        choice("نشرب قهوتنا ولا نبالي", "Drink our coffee and pay it no mind") {
            outcome("شربت فنجانك على مهل. الألواح لا تحمل البضائع، والإبل لا تقرأ.",
                "You sipped your coffee slowly. Boards don't carry cargo, and camels can't read.") { morale(1) }
        }
    },

    event("late_price_fever", Trigger.TOWN) {
        title("حمّى آخر الموسم", "End-of-Season Fever")
        text("سوق {node} يغلي كقِدر على نار عالية: تجار المدن يشترون كل ما يفوح طيبًا قبل أن تهدأ الدروب في الصيف، والأسعار تقفز من ساعة إلى ساعة. سمسار سمين يمسك بذراعك: «لبان؟ مرّ؟ عود؟ عندك شي؟ أشتري الحين وأدفع فوق السعر!». وخلفه، في الزاوية، أكياس القمح والتمر مكدسة بلا مشترين.",
            "The {node} market is bubbling like a pot on a high flame: city merchants are buying up anything fragrant before the roads go quiet for summer, and prices jump by the hour. A plump broker grabs your arm. “Frankincense? Myrrh? Oud? Got any? I'll buy now and pay over the odds!” Behind him, in a corner, sacks of wheat and dates sit piled up with nobody looking at them.")
        cond(minDay(105), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.PORT, NodeKind.GREAT_MARKET))
        art = "market"
        choice("نبيعه لبانًا في الحال", "Sell him frankincense on the spot") {
            requires(hasGood("frankincense", 3))
            outcome("عدّ السمسار الدنانير بسرعة من يخاف أن تتراجع. ربح صافٍ في دقيقة واحدة.",
                "The broker counted out the coins with the haste of a man afraid you'll change your mind. A clean profit in a single minute.") { good("frankincense", -3); gold(130) }
        }
        choice("نشعل الحمّى أكثر", "Fan the fever") {
            check(Skill.TRADE, 3)
            success("همست في المقهى أن قوافل الجنوب تأخرت. قبل المساء قفزت أسعار الطيوب مرة أخرى، وأنت تعرف لمن تبيع.",
                "You whispered in the coffeehouse that the southern caravans were running late. By evening aromatics had jumped again, and you know exactly whom to sell to.") { priceShock(GoodCategory.AROMATIC, 1.3, 5) }
            failure("سمعك تاجر عائد للتو من الجنوب، فضحك بصوت عالٍ أمام الجميع. لا تأثير، إلا على سمعتك.",
                "A trader just back from the south overheard you and laughed loudly in front of everyone. No effect — except on your reputation.") { repLocal(-4) }
        }
        choice("نشتري المؤن المنسية بثمن بخس", "Lean on the neglected staple sellers") {
            outcome("بينما يطارد الجميع الطيب، ساومتم أصحاب أكياس القمح والتمر حتى نزلوا بالأسعار. لمن يريد مؤونة، هذا يومه.",
                "While everyone chased perfume, you leaned on the wheat and date sellers until their prices sagged. For anyone needing provisions, today's the day.") { priceShock(GoodCategory.STAPLE, 0.75, 4) }
        }
        choice("نتفرج على المجانين ونضحك", "Watch the madness and laugh") {
            outcome("جلستم على دكة تتفرجون على التجار يتدافعون. أفضل عرض في {node}، والدخول مجاني.",
                "You sat on a bench watching merchants elbow each other. The best show in {node}, and admission is free.") { morale(3) }
        }
    },

    event("late_closing_sale", Trigger.TOWN) {
        title("تصفية الدكان", "Everything Must Go")
        text("في زقاق خلفي من سوق {node} يحزم تاجر عجوز دكانه، وعلى الباب لوح: «كل شي بنص السعر، ما أبي أشيل شي معي». أثواب قطن وجرار فخار وموازين نحاسية مكدسة بلا ترتيب. «الصيف طويل والجيب أطول منه»، يقول ضاحكًا، «خذوا قبل ما يجي غيركم». وأمام الدكان يتجمع ثلاثة تجار آخرون بعيون جائعة.",
            "In a back alley of the {node} market an old trader is packing up his shop, with a board on the door: “Everything half price — I'm not hauling any of it home.” Cotton bolts, clay jars and copper scales lie stacked in no particular order. “Summer's long and my purse is longer,” he laughs. “Grab it before someone else does.” Three other traders are already gathering outside with hungry eyes.")
        cond(minDay(100), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.PORT, NodeKind.GREAT_MARKET))
        art = "market"
        choice("نشتري القطن كله", "Buy all the cotton") {
            requires(gold(60))
            outcome("عشرة أثواب بسعر خمسة. ستأكل مساحة في الأحمال، لكنها تُباع في أي سوق تقريبًا.",
                "Ten bolts for the price of five. They'll eat up pack space, but they'll sell in almost any market.") { gold(-60); good("cotton", 10) }
        }
        choice("نشتري ميزانه النحاسي", "Buy his copper scales") {
            requires(gold(50), lacksItem("merchant_scales"))
            outcome("ميزان دقيق قديم، كفّتاه ملساوان من كثرة الوزن. قال التاجر: «هذا ما غشّ أحد في حياته، لا تعلّمه».",
                "An old, precise balance, its pans worn smooth by years of weighing. “This one never cheated anybody in its life,” said the trader. “Don't teach it bad habits.”") { gold(-50); item("merchant_scales") }
        }
        choice("نساومه على ما تبقى جملة", "Haggle for the leftovers in one lot") {
            requires(gold(40))
            check(Skill.TRADE, 3)
            success("أقنعته بأن من يشتري الكل يوفّر عليه الحمل والتعب. أعطاك الجرار والأثواب الباقية بأربعين دينارًا، وشكرك فوقها.",
                "You persuaded him that whoever buys everything saves him the hauling. He let you have the remaining jars and bolts for forty dinars, and thanked you into the bargain.") { gold(-40); good("pottery", 6); good("cotton", 5) }
            failure("سبقك تاجر آخر بعرض أعلى، فلم يبقَ لك إلا ابتسامة الشيخ الآسفة.",
                "Another trader beat you with a better offer, leaving you nothing but the old man's apologetic smile.") { morale(-1) }
        }
        choice("نساعده في الحزم ونمضي", "Help him pack and move on") {
            outcome("حملتم صناديقه إلى ناقته، فأهداكم قبل الوداع جرة فخار «للماء البارد في القيظ».",
                "You carried his crates to his camel, and before saying goodbye he gave you a clay jar “for cold water in the qayz”.") { good("pottery", 1); water(2); morale(2) }
        }
    },

    event("late_creditor", Trigger.TOWN) {
        title("دَين آخر الموسم", "A Debt Comes Due")
        text("رجل عابس بدفتر جلدي يعترضكم عند باب الخان في {node}، ويشير إلى {actor}: «موسم مضى استلف مني ستين دينار، والوعد آخر هالموسم. وهذا آخره». [[يقف|تقف]] {actor} [[محرجًا|محرجة]] أمام الجميع، لا [[ينكر|تنكر]] ولا [[يملك|تملك]] المبلغ. والدائن لا يبدو من النوع الذي يقبل الأعذار، ولا من النوع الذي ينصرف بسهولة.",
            "A sour-faced man with a leather ledger stops you at the caravanserai gate in {node} and points at {actor}. “Last season [[he|she]] borrowed sixty dinars from me, to be repaid at the end of this one. Well — this is the end.” {actor} stands there embarrassed in front of everyone, not denying it, and not having the money either. The creditor doesn't look like the type who accepts excuses, or the type who goes away easily.")
        cond(minDay(90), crewAtLeast(1), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.PORT, NodeKind.GREAT_MARKET))
        art = "town"
        choice("ندفع الدين عن {actor}", "Pay the debt for {actor}") {
            requires(gold(60))
            outcome("دفعت الستين دينارًا وأخذت الورقة من الدفتر. [[أطرق|أطرقت]] {actor} ثم [[قال|قالت]]: «ما أنسى لك هذي».",
                "You paid the sixty dinars and took the page from his ledger. {actor} looked down, then said: “I won't forget this.”") { gold(-60); actorMorale(15); morale(3) }
        }
        choice("نساومه على الموعد والمبلغ", "Negotiate the terms") {
            check(Skill.TRADE, 3)
            success("ذكّرته بأن الصبر على الدين يربح المال والصديق معًا. رضي بثلاثين الآن والباقي بعد السوق الكبير.",
                "You pointed out that patience with a debt wins back both the money and the friend. He settled for thirty now and the rest after the Great Market.") { gold(-30); actorMorale(8) }
            failure("لم يقتنع، ورفع صوته حتى تجمّع الناس. دفعتم الستين في النهاية، ومعها شيء من ماء الوجه.",
                "He wasn't convinced, and raised his voice until a crowd gathered. In the end you paid the sixty — and a little dignity besides.") { gold(-60); repLocal(-3); actorMorale(5) }
        }
        choice("نحتكم إلى بيت الصرف", "Take it to the House of Exchange") {
            requires(rep("money_changers", 15))
            outcome("نظر صيرفي البيت في الدفتر وابتسم: الفائدة المكتوبة ضعف المتعارف. خُفّض الدين إلى النصف، وانصرف الدائن يتمتم.",
                "The House's money-changer looked over the ledger and smiled: the interest written there was double the custom. The debt was halved, and the creditor left muttering.") { gold(-30); actorMorale(10); rep("money_changers", 2) }
        }
        choice("هذا شأن شخصي لا شأن القافلة", "That's a personal matter, not the caravan's") {
            outcome("قلت إن القافلة لا تحمل ديون أفرادها. [[دبّر|دبّرت]] {actor} الأمر بطريقة ما، لكن صمت تلك الليلة كان أعلى من أي كلام.",
                "You said the caravan doesn't carry its members' debts. {actor} sorted it out somehow, but [[his|her]] silence that night was louder than words.") { actorMorale(-12); morale(-2) }
        }
    },

    event("late_last_bales", Trigger.TOWN) {
        title("آخر البالات", "The Last Good Bales")
        text("في صدر سوق {node} يجلس تاجر وقور أمام ما يسميه «آخر الخير في الموسم»: صرر زعفران، ولفائف حرير، وقطع عود عتيق ملفوفة بقماش أحمر. يعرف أن القوافل المتسابقة إلى ميثاق الموسم تبحث عن هذه بالذات، ولذلك تبدو أسعاره كأنها كُتبت بماء الذهب. «الغالي ثمنه فيه»، يقول دون أن يرفع عينيه عن ميزانه.",
            "At the head of the {node} market sits a dignified merchant before what he calls “the last of the season's best”: pouches of saffron, rolls of silk and pieces of aged oud wrapped in red cloth. He knows the caravans racing for the season's charter are looking for exactly these, which is why his prices look written in liquid gold. “Quality pays for itself,” he says, without lifting his eyes from his scales.")
        cond(minDay(100), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.PORT, NodeKind.GREAT_MARKET))
        weight = 12.0
        art = "market"
        choice("نشتري الزعفران", "Buy the saffron") {
            requires(gold(180))
            outcome("وزن لك الزعفران خيطًا خيطًا كأنه يزن الوقت. غالٍ، لكنه هنا والآن.",
                "He weighed out the saffron thread by thread, as if weighing time itself. Expensive — but here, and now.") { gold(-180); good("saffron", 2) }
        }
        choice("نشتري الحرير", "Buy the silk") {
            requires(gold(190))
            outcome("فرد اللفائف أمامك فلمعت كالماء. دفعت أكثر مما تحب، وأقل مما ستندم لو لم تدفعه.",
                "He unrolled the bolts before you and they gleamed like water. You paid more than you'd like — and less than you'd regret not paying.") { gold(-190); good("silk", 2) }
        }
        choice("نساومه على قطعة عود", "Haggle him down on a piece of oud") {
            requires(gold(110))
            check(Skill.TRADE, 4)
            success("امتدحت ميزانه ونسبه وصبره، حتى رقّ وأعطاك قطعة عود بسعر يكاد يكون عادلًا.",
                "You praised his scales, his lineage and his patience until he softened and let you have a piece of oud at an almost reasonable price.") { gold(-110); good("oud", 1) }
            failure("ابتسم التاجر بلطف لا يتزحزح، ورفع السعر قليلًا «لتعب الكلام». خرجت بلا عود.",
                "The merchant smiled with immovable courtesy and nudged the price up a little “for the effort of conversation”. You left without any oud.") { morale(-2) }
        }
        choice("نشكره ونبحث في سوق آخر", "Thank him and try elsewhere") {
            outcome("شكرته ومضيت. قال خلفك دون أن يرفع صوته: «بترجعون. الكل يرجع».",
                "You thanked him and walked off. Behind you, without raising his voice, he said: “You'll be back. Everyone comes back.”") { }
        }
    },

    event("late_moneylender_offer", Trigger.TOWN) {
        title("قرض للمرحلة الأخيرة", "A Loan for the Final Stretch")
        text("في دكان صغير يفوح بالهيل تجلس لولوة، مموّلة قوافل معروفة في {node}، ودفترها مفتوح أمامها. «آخر الموسم يحتاج فلوس، والفلوس تحتاج ناس أمينين»، تقول وهي تتفحصك. «أقرضك مئتين الحين، وترجع لي مئتين وثلاثين بعد السوق الكبير. الشرط الوحيد: لا تخليني أندم».",
            "In a small shop smelling of cardamom sits Lulwa, a well-known caravan financier in {node}, her ledger open before her. “The end of the season needs money, and money needs trustworthy people,” she says, looking you over. “I'll lend you two hundred now, and you'll pay me back two hundred and thirty after the Great Market. Just one condition: don't make me regret it.”")
        cond(minDay(90), noFlag("late_lulwa_loan"), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.PORT))
        art = "market"
        choice("نأخذ المئتين", "Take the two hundred") {
            outcome("كتبت لولوة اسمك في دفترها بخط مرتب، وعدّت المئتين في يدك. «أشوفك بعد السوق الكبير... ولا تنساني».",
                "Lulwa wrote your name in her ledger in a tidy hand and counted the two hundred into your palm. “See you after the Great Market… and don't forget me.”") {
                gold(200); debt(230); flag("late_lulwa_loan"); chain("chain_late_lender_favour", 7)
            }
        }
        choice("نأخذ مئة فقط", "Take just a hundred") {
            outcome("ابتسمت لولوة: «الحذر زين». أقرضتك مئة على أن ترد مئة وخمسة عشر، ودوّنت ملاحظة صغيرة بجانب اسمك.",
                "Lulwa smiled. “Caution is a fine thing.” She lent you a hundred against a hundred and fifteen, and jotted a small note beside your name.") {
                gold(100); debt(115); flag("late_lulwa_loan"); chain("chain_late_lender_favour", 7)
            }
        }
        choice("نطلب شروط الأصدقاء", "Ask for terms between friends") {
            requires(rep("money_changers", 20))
            outcome("قلّبت لولوة دفترها فوجدت اسمك عند بيت الصرف في الصفحات الطيبة. «لك سعر الأصدقاء إذن»: مئتان بمئتين وعشرة.",
                "Lulwa leafed through her ledger and found your name on the House of Exchange's good pages. “Friends' terms, then”: two hundred against two hundred and ten.") {
                gold(200); debt(210); flag("late_lulwa_loan"); chain("chain_late_lender_favour", 7)
            }
        }
        choice("نشكرها ونعتذر", "Thank her and decline") {
            outcome("أغلقت لولوة دفترها بهدوء: «الباب مفتوح لين يقفل السوق». ولاحظت أنها كتبت شيئًا رغم ذلك.",
                "Lulwa closed her ledger calmly. “My door's open until the market closes.” You noticed she wrote something down all the same.") { morale(1) }
        }
    },

    event("late_rival_pool_loads", Trigger.TOWN) {
        title("عرض الشراكة", "An Offer to Pool Loads")
        text("وكيل {rival} يجلس قبالتك في مقهى بـ{node} ويضع فنجانه بهدوء مدروس. «إبلكم تعبانة، وإبلنا تعبانة. وش رايك نجمع الأحمال على أقوى الظهور عندنا وعندكم، ونمشي للسوق الكبير ركب واحد؟ نقسم العلف والماء والحراسة، وكل واحد يسلّم بضاعته باسمه». العرض معقول على الورق. والورق، كما يقول الجمّالون، لا يُحمَّل على البعير.",
            "{rival}'s steward sits across from you in a {node} coffeehouse and sets down his cup with studied calm. “Your camels are tired, and so are ours. What do you say we put our loads on the strongest backs from both caravans and travel to the Great Market as one? We share fodder, water and guards, and each of us delivers in our own name.” Sensible enough, on paper. And paper, as cameleers say, isn't what you load on a camel.")
        cond(minDay(90), rivalNear(), cargoAtLeast(6), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.PORT))
        weight = 13.0
        art = "market"
        choice("نقبل ونجمع الأحمال", "Agree and pool the loads") {
            check(Skill.TRADE, 3)
            success("كتبتم كل حمل في دفتر بشهادة صيرفي. حملت الإبل المرتاحة، واستراحت المتعبة، وحين افترقتم كان كل شيء في مكانه... حتى آخر حبة هيل.",
                "Every load was logged in a ledger before a money-changer. The fresh camels carried, the tired ones rested, and when you parted, everything was where it should be — down to the last cardamom pod.") { camelHealth(12); morale(3); rep("cameleers", 4) }
            failure("عند الافتراق اكتشفتم أن بعض الحزم «ضاعت في الطريق». أقسم الوكيل أنه لا يعرف شيئًا، وأقسمت أنت ألّا تكررها.",
                "When you split up, some of the bundles had “gone missing on the road”. The steward swore he knew nothing about it; you swore you'd never do it again.") { camelHealth(10); loseCargoPct(10) }
        }
        choice("نرفض بأدب", "Politely decline") {
            outcome("قلت إن لكل قافلة طريقتها. هزّ الوكيل كتفيه: «براحتكم». لكنك لمحت في عينيه خيبة صادقة، وتعبًا أصدق.",
                "You said every caravan has its own way. The steward shrugged. “As you like.” But you caught a flicker of real disappointment in his eyes — and even more real exhaustion.") { morale(2) }
        }
        choice("نستدرجه ليكشف أحوالهم", "Draw him out about their situation") {
            check(Skill.LORE, 3)
            success("بين فنجان وفنجان عرفت أن إبلهم في حال أسوأ مما يقول، وأن ماءهم لا يكفي للمرحلة الطويلة. العرض لم يكن كرمًا بل حاجة.",
                "Between cups you worked out that their camels are worse off than he claims and their water won't last the long stage. The offer wasn't generosity — it was need.") { morale(5); reveal(1) }
            failure("كان الوكيل هو من يستدرجك. خرج من المقهى وهو يعرف عن قافلتك أكثر مما عرفت عن قافلته.",
                "It was the steward drawing you out. He left the coffeehouse knowing more about your caravan than you'd learned about his.") { morale(-3) }
        }
        choice("نستأجر منهم ناقتين للمرحلة فقط", "Just hire two of their camels for the stage") {
            requires(gold(50))
            outcome("استأجرتم منهم ناقتين قويتين للمرحلة بخمسين دينارًا، دون أن تختلط الأحمال. صفقة نظيفة، وإن كانت غريبة بين متسابقين.",
                "You hired two strong camels from them for the stage at fifty dinars, without mixing any loads. A clean deal, if an odd one between rivals.") { gold(-50); camelHealth(8) }
        }
    },

    event("late_bidding_war", Trigger.TOWN) {
        title("مزاد على آخر صرّة", "Bidding for the Last Pouch")
        text("في ساحة {node} يرفع الدلّال صرّة زعفران فوق رأسه: «آخر صرّة في السوق! من يزيد؟». قبل أن تفتح فمك يرفع وكيل {rival} يده من الطرف الآخر، ثم ينظر إليك بابتسامة رقيقة. الجمع يتحلّق، فمزاد بين قافلتين متسابقتين أمتع من أي حكاية، والدلّال يلمع كمن رأى المطر في القيظ.",
            "In the {node} square the auctioneer holds a pouch of saffron over his head. “The last pouch in the market! Who'll bid higher?” Before you can open your mouth, {rival}'s steward raises a hand from the other side, then gives you a delicate smile. A crowd gathers — a bidding war between racing caravans beats any story — and the auctioneer is glowing like a man who's seen rain in the qayz.")
        cond(minDay(95), rivalNear(), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.PORT, NodeKind.GREAT_MARKET))
        weight = 13.0
        art = "market"
        choice("نزايد حتى نفوز", "Outbid them, whatever it takes") {
            requires(gold(170))
            outcome("ارتفع السعر حتى بُحّ صوت الدلّال، ثم أنزل الوكيل يده. الصرّة لك، بثمن ناقة. صفّق الجمع، وتألّم الكيس.",
                "The price climbed until the auctioneer was hoarse, then the steward lowered his hand. The pouch is yours, for the price of a camel. The crowd applauded; your purse winced.") { gold(-170); good("saffron", 2); morale(4) }
        }
        choice("نرفع السعر ثم ننسحب", "Drive the price up, then drop out") {
            requires(gold(150))
            check(Skill.TRADE, 3)
            success("زايدت بثقة حتى صار السعر جنونًا، ثم ابتسمت وأنزلت يدك. دفع وكيل {rival} ضعف ما تستحقه الصرّة، ووجهه بلون الزعفران.",
                "You bid with confidence until the price turned absurd, then smiled and lowered your hand. {rival}'s steward paid double what the pouch was worth, his face the colour of saffron.") { morale(8); repLocal(2) }
            failure("توقف الوكيل قبلك بلحظة، فبقيت يدك مرفوعة وحدها. الصرّة لك، بثمن لم تكن تنويه.",
                "The steward stopped a heartbeat before you did, leaving your hand alone in the air. The pouch is yours — at a price you never meant to pay.") { gold(-150); good("saffron", 2) }
        }
        choice("نتركها لهم ونسأل باعة البهار", "Let them have it and chat to the spice sellers") {
            outcome("تركت الصرّة للوكيل، وبينما انشغل الجمع بالمزاد سمعت من باعة البهار ما لا يقال في الساحات.",
                "You left the pouch to the steward, and while the crowd was busy with the auction the spice sellers told you things nobody says in the square.") { rumor(GoodCategory.SPICE, true) }
        }
        choice("نذكّر الدلّال بمكانتنا عند الأمناء", "Remind the auctioneer of our standing with the Wardens") {
            requires(rep("great_market", 20))
            outcome("همست باسم أمين من أمناء السوق، فأعلن الدلّال فجأة أن «الصرّة محجوزة لصديق الأمناء» بسعر معقول. اعترض الوكيل، ولم يسمعه أحد.",
                "You murmured the name of one of the Wardens, and the auctioneer suddenly announced that “the pouch is reserved for a friend of the Wardens” at a reasonable price. The steward protested; nobody heard.") { gold(-120); good("saffron", 2) }
        }
    },

    event("late_crew_due", Trigger.TOWN) {
        title("حق الرفاق", "The Crew's Due")
        text("اجتمع الرفاق عند نار المساء في {node}، ثم [[تقدّم|تقدّمت]] {actor} باسم الجميع: «الموسم كان طويل وقاسي، وكلنا تعبنا. اللي نبيه بسيط: إكرامية آخر الموسم، مثل كل القوافل». لا يرفع أحد صوته، لكن العيون كلها عليك، والحساب في رأسك يدور أسرع من الرحى.",
            "The crew gather around the evening fire in {node}, and {actor} steps forward to speak for everyone. “It's been a long, hard season, and we're all worn out. What we're asking is simple: an end-of-season bonus, like every caravan gives.” Nobody raises their voice, but every eye is on you, and the sums in your head are turning faster than a millstone.")
        cond(minDay(110), crewAtLeast(2), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.PORT, NodeKind.GREAT_MARKET))
        art = "camp"
        choice("ندفع إكرامية سخية", "Pay a generous bonus") {
            requires(gold(90))
            outcome("وزّعت الدنانير بيدك على كل واحد باسمه. ارتفعت الهتافات، [[وأقسم|وأقسمت]] {actor} ألّا تُترك هذه القافلة ولو عبرت الحرّة حافية.",
                "You handed out the coins yourself, each by name. Cheers went up, and {actor} swore never to leave this caravan, even if it meant crossing the lava fields barefoot.") { gold(-90); morale(12) }
        }
        choice("نعدهم بحصة من مكافأة الميثاق", "Promise them a share of the charter reward") {
            check(Skill.LORE, 3)
            success("تكلمت عن الميثاق كأنه في يدك، وعن نصيب كل واحد منه. تحمس الرفاق كأنهم يرون السوق الكبير من هنا.",
                "You spoke of the charter as if it were already in your hand, and of each person's share in it. The crew lit up as if they could see the Great Market from here.") { morale(8) }
            failure("الوعود لا تُصرف في السوق. هزّ الرفاق رؤوسهم بأدب، وانطفأت النار أبكر من عادتها.",
                "Promises don't spend in a market. The crew nodded politely, and the fire burned out earlier than usual.") { morale(-6) }
        }
        choice("نقيم لهم وليمة بدل المال", "Throw them a feast instead of coin") {
            requires(gold(40))
            outcome("لحم مشوي وأرز بالهيل وحلوى من السوق. أكل الرفاق حتى ناموا حيث جلسوا، ولم يذكر أحد المال حتى الصباح.",
                "Roast meat, cardamom rice and sweets from the market. The crew ate until they fell asleep where they sat, and nobody mentioned money until morning.") { gold(-40); morale(7); health(4) }
        }
        choice("نرفض؛ الأجر هو الأجر", "Refuse — wages are wages") {
            outcome("قلت إن الأجر متفق عليه منذ أول يوم. لم يجادل أحد، لكن الغناء تلك الليلة كان أخفض بكثير.",
                "You said wages were agreed on day one. Nobody argued, but the singing that night was a great deal quieter.") { morale(-8) }
        }
    },

    event("late_wardens_clerk", Trigger.TOWN) {
        title("دفتر المتسابقين", "The Ledger of Contenders")
        text("في رواق مظلل من أروقة {node} يجلس كاتب من كتّاب أمناء السوق الكبير أمام دفتر سميك: «دفتر المتسابقين إلى الميثاق». من يُسجَّل اسمه قبل وصوله يُستقبل عند البوابة بلا طابور، ويُسمع كلامه قبل غيره. يرفع الكاتب حاجبه: «رسم التسجيل خمسون دينار... إلا إذا كان اسمك معروفًا عند الأمناء من قبل».",
            "In a shaded arcade of {node} sits a clerk of the Wardens of the Great Market before a thick register: “The Ledger of Contenders for the Charter”. Whoever is entered before arriving is received at the gate without queuing, and heard before anyone else. The clerk raises an eyebrow. “Registration is fifty dinars… unless your name is already known to the Wardens.”")
        cond(minDay(100), nodeKind(NodeKind.CITY, NodeKind.GREAT_MARKET, NodeKind.TOWN))
        art = "town"
        choice("ندفع ونسجّل اسمنا", "Pay and enter our name") {
            requires(gold(50))
            outcome("كتب الكاتب اسمك بحبر أسود لامع ونفخ عليه حتى جفّ. «الأمناء يحبون اللي يجون مستعدين».",
                "The clerk wrote your name in glossy black ink and blew on it until it dried. “The Wardens like people who come prepared.”") { gold(-50); rep("great_market", 8) }
        }
        choice("اسمنا معروف عندهم", "Our name's already known to them") {
            requires(rep("great_market", 20))
            outcome("قلّب الكاتب صفحات قديمة فوجد اسمك بخط أمين كبير، فاعتدل في جلسته وسجّلك بلا رسم، وزاد بجانب الاسم نجمة صغيرة.",
                "The clerk leafed back through old pages, found your name in a senior Warden's own hand, sat up straight and entered you free of charge — adding a small star beside it.") { rep("great_market", 4); renown(2) }
        }
        choice("نختلس نظرة إلى سطر المنافس", "Sneak a look at the rival's entry") {
            check(Skill.LORE, 3)
            success("بينما كان الكاتب يبري قلمه قرأت سطر قافلة {rival}: تاريخ التسجيل، والبضائع المصرّح بها، وفراغ أمام واحدة منها. معلومة تستحق النظرة.",
                "While the clerk sharpened his pen, you read {rival}'s line: date of entry, goods declared — and a blank beside one of them. Information worth the peek.") { morale(5); rumor(null, true) }
            failure("رفع الكاتب عينيه في اللحظة الخطأ، وأغلق الدفتر بصوت كالصفعة. «الأمناء ما يحبون الفضوليين».",
                "The clerk looked up at exactly the wrong moment and shut the ledger with a sound like a slap. “The Wardens don't care for snoops.”") { rep("great_market", -5) }
        }
        choice("لا حاجة لنا بالدفاتر", "We don't need ledgers") {
            outcome("قلت إن البضاعة تتكلم عن نفسها. هزّ الكاتب كتفيه، وغمس قلمه لمن بعدك.",
                "You said the goods would speak for themselves. The clerk shrugged and dipped his pen for whoever was next.") { }
        }
    },

    event("late_bankrupt_auction", Trigger.TOWN) {
        title("مزاد قافلة متعثرة", "A Broken Caravan's Auction")
        text("في طرف سوق {node} ينادي الدلّال على ما تبقى من قافلة أفلست قبل أن تبلغ السوق الكبير: نوق، وسروج قوية، وقدور نحاس، ودفتر حسابات لم يعد يهم أحدًا. صاحبها شاب يقف بعيدًا، ذراعاه معقودتان، يحاول ألا ينظر. التجار يتحلقون حول الصفقات كالنسور، والأسعار تبدأ زهيدة.",
            "At the edge of the {node} market, an auctioneer is crying off what's left of a caravan that went bust before reaching the Great Market: camels, sturdy saddles, copper pots and an account book nobody cares about any more. The owner, a young man, stands off to one side with his arms folded, trying not to watch. Traders circle the bargains like vultures, and the bidding starts low.")
        cond(minDay(90), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.PORT))
        art = "market"
        choice("نشتري ناقة بثمن زهيد", "Buy a camel cheap") {
            requires(gold(60))
            outcome("ناقة قوية بسعر نصف ناقة. ربتّ عليها فالتفتت إلى صاحبها القديم مرة أخيرة، ثم تبعتك.",
                "A strong camel for the price of half of one. You patted her; she looked back at her old owner one last time, then followed you.") { gold(-60); camels(1) }
        }
        choice("نشتري سروجه القوية", "Buy his sturdy saddles") {
            requires(gold(50), lacksItem("pack_saddles"))
            outcome("سروج من خشب السدر وجلد مدبوغ، تحمل الثقل وتريح الظهر. صنعها صاحبها لموسم أطول من موسمه.",
                "Saddles of sidr wood and tanned leather that carry weight and spare backs. Their owner built them for a longer season than the one he got.") { gold(-50); item("pack_saddles") }
        }
        choice("نعطي الشاب عملًا حتى السوق الكبير", "Give the young man work as far as the Great Market") {
            requires(gold(30))
            outcome("دفعت له أجرًا مقدمًا ليرعى إبلك حتى السوق الكبير. رفع رأسه أول مرة منذ الصباح، وانتشر في السوق أنك لا تشمت بالمتعثرين.",
                "You paid him wages in advance to tend your camels as far as the Great Market. He raised his head for the first time all morning, and word spread that you don't gloat over the fallen.") { gold(-30); camelHealth(6); rep("cameleers", 5); renown(1) }
        }
        choice("نتفرج ونتعلم", "Watch and take note") {
            outcome("وقفت تتفرج حتى بيع آخر قدر. درس قاسٍ في ما يفعله الموسم بمن يستعجل، ولن تنساه.",
                "You watched until the last pot was sold. A harsh lesson in what the season does to those who rush, and one you won't forget.") { morale(-2) }
        }
    },

    event("late_porters_rush", Trigger.TOWN) {
        title("حمّالو الموسم", "Porters in Demand")
        text("في {node} لا تجد حمّالًا واحدًا بلا عمل: كل القوافل المتسابقة إلى السوق الكبير استأجرتهم، والباقون يطلبون ثلاثة أضعاف الأجر. أحمالكم مفرّغة على الأرض منذ الصباح، والشمس تعلو، والإبل تنتظر بملل واضح. شيخ الحمّالين، رجل ضخم بصوت أضخم، يضحك: «آخر الموسم يا تاجر، والظهر القوي غالي».",
            "In {node} there isn't a single idle porter to be found: every caravan racing to the Great Market has hired them, and the rest are asking triple wages. Your loads have been lying on the ground since morning, the sun is climbing, and the camels are waiting with obvious boredom. The porters' chief, a huge man with a huger voice, laughs. “It's the end of the season, trader. A strong back costs money.”")
        cond(minDay(100), cargoAtLeast(8), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.PORT, NodeKind.GREAT_MARKET))
        art = "town"
        choice("ندفع ما يطلبون", "Pay what they ask") {
            outcome("حُمّلت الإبل في ساعة واحدة بأيدٍ خبيرة. الكيس أخف، والموعد محفوظ.",
                "The camels were loaded in an hour by expert hands. Lighter purse, schedule intact.") { gold(-45) }
        }
        choice("نحمّلها بأيدينا", "Load them ourselves") {
            outcome("شمّر الجميع عن السواعد وحمّلوا حتى العصر. تعبت الظهور، وانقلب حمل واحد وتشقّقت جرّة.",
                "Everyone rolled up their sleeves and loaded until mid-afternoon. Backs ached, one load toppled and a jar cracked.") { days(1); health(-4); loseCargoPct(3) }
        }
        choice("نغريهم بطبخة من قِدرنا", "Tempt them with something from our pot") {
            requires(role(Role.COOK))
            outcome("فاحت رائحة القِدر في الزقاق، فترك نصف حمّالي السوق أعمالهم وجاؤوا. حمّلوا إبلكم مقابل صحن ونكتة، وطلبوا الوصفة.",
                "The smell of your cook's pot drifted down the alley and half the market's porters abandoned their jobs to follow it. They loaded your camels for a plate and a joke, and asked for the recipe.") { food(-5); morale(4) }
        }
        choice("نساوم شيخ الحمّالين", "Bargain with the porters' chief") {
            check(Skill.TRADE, 3)
            success("امتدحت عضلاته وصوته وكرمه، حتى ضحك وأرسل معك أربعة رجال بنصف الأجر.",
                "You praised his muscles, his voice and his generosity until he laughed and sent four men with you at half the rate.") { gold(-20) }
            failure("ضحك شيخ الحمّالين أعلى، ورفع الأجر «لأنك أضحكته». دفعتَ وضحكتَ معه، على مضض.",
                "The porters' chief laughed louder and raised the price “for making me laugh”. You paid, and laughed along. Through your teeth.") { gold(-55) }
        }
    },

    // ============================================================================================ ARRIVAL (10)

    event("late_cut_girths", Trigger.ARRIVAL) {
        title("أحزمة مقطوعة", "Cut Girths")
        text("في الصباح التالي لوصولكم إلى {node} [[انتبه|انتبهت]] {actor} إلى شيء غريب: أحزمة السروج مقطوعة إلى نصفها بسكين حاد، قطعًا لا يراه إلا من يبحث عنه. لو شُدّت الأحمال وسارت القافلة لانقطعت في منتصف المرحلة وتبعثرت البضاعة على الدرب. وعلى الرمل آثار أقدام تتجه نحو خيام قافلة {rival} المنصوبة عند الطرف الآخر.",
            "The morning after you reach {node}, {actor} notices something odd: the saddle girths have been sliced halfway through with a sharp knife — cuts you'd only spot if you were looking. Had the loads been cinched and the caravan set off, they'd have snapped mid-stage and scattered your goods along the road. In the sand, footprints lead towards the tents of {rival}'s caravan, pitched at the far end.")
        cond(minDay(80), rivalNear(), nodeKind(NodeKind.WELL, NodeKind.KHAN, NodeKind.OASIS, NodeKind.CAMP, NodeKind.PASS))
        weight = 13.0
        art = "camp"
        choice("نصلحها بصمت ونقيم حراسة", "Mend them quietly and set a watch") {
            outcome("خطتم الأحزمة دون أن تقولوا لأحد، ثم تناوبتم على السهر خلف الأحمال وفي الأيدي عصي. من يعود ليكمل عمله يعود في الظلام.",
                "You stitched the girths without a word to anyone, then took turns keeping watch behind the packs, sticks in hand. Whoever comes back to finish the job will come back in the dark.") {
                health(-3); flag("late_saboteur_watch"); chain("chain_late_saboteur_caught", 2)
            }
        }
        choice("نواجه وكيلهم الآن", "Confront their steward now") {
            check(Skill.TRADE, 3)
            success("وضعت الحزام المقطوع أمامه والناس ينظرون. شحب الوكيل وأقسم أنه لا يعلم، ثم دفع ثمن أحزمة جديدة «حفظًا للود».",
                "You laid the cut girth before him with everyone watching. The steward went pale, swore he knew nothing, then paid for new girths “to keep things friendly”.") { gold(50); repLocal(3) }
            failure("ضحك الوكيل من التهمة وسأل: «وعندك شاهد؟». انصرفت والحزام في يدك، والناس يتهامسون بأنك تتوهم.",
                "The steward laughed at the accusation. “Got a witness?” You walked off with the girth in your hand while people whispered that you were imagining things.") { morale(-4); repLocal(-2) }
        }
        choice("نتتبع الأثر بالسلوقي", "Let the saluki follow the scent") {
            requires(item("saluki"))
            outcome("شمّ السلوقي الحزام ثم انطلق، فوقف عند خيمة صغيرة خلف قافلتهم ينبح على فتى نحيل يرتعد. حفظتم الوجه، وتركتموه يظن أنكم لم تعرفوه.",
                "The saluki sniffed the girth and was off, stopping at a small tent behind their caravan to bark at a skinny youth who was shaking like a leaf. You marked his face — and let him think you hadn't.") {
                flag("late_saboteur_watch"); chain("chain_late_saboteur_caught", 2)
            }
        }
        choice("نشتري أحزمة جديدة ونرحل فورًا", "Buy new girths and leave at once") {
            outcome("اشتريتم أحزمة من قافلة عابرة بثمن مرتفع ورحلتم قبل الظهر. الأحمال سليمة، والسؤال بلا جواب.",
                "You bought new girths off a passing caravan at a steep price and left before noon. The loads are safe; the question remains unanswered.") { gold(-30) }
        }
    },

    event("late_market_gates", Trigger.ARRIVAL) {
        title("زحام البوابة", "Crush at the Gates")
        text("طابور القوافل أمام بوابة السوق الكبير يمتد حتى آخر النخيل: إبل باركة، وتجار يتجادلون، وحرّاس الأمناء يفتّشون كل حمل على مهل كأن الموسم لا ينتهي. أمامكم يوم كامل من الانتظار تحت الشمس على الأقل. وفي ظل البوابة رجل لبق يهمس لمن يمرّ: «فيه بوابة صغيرة للتجار المستعجلين... بأجرة بسيطة».",
            "The line of caravans outside the gates of the Great Market stretches back to the last palm trees: camels kneeling, traders squabbling, and the Wardens' guards searching every load at a pace that suggests the season will never end. You're looking at a full day's wait in the sun, at least. In the shade of the gate, a smooth-talking man murmurs to passers-by: “There's a little side gate for merchants in a hurry… for a small fee.”")
        cond(minDay(90), nodeKind(NodeKind.GREAT_MARKET))
        weight = 12.0
        art = "town"
        choice("ننتظر دورنا كالجميع", "Wait our turn like everyone else") {
            outcome("انتظرتم حتى الغروب، وتبادلتم الأخبار والتمر مع القوافل المجاورة. حين جاء دوركم كان نصف الطابور يعرف اسمكم.",
                "You waited until sunset, trading news and dates with the caravans on either side. By the time your turn came, half the queue knew your name.") { days(1); water(-3); rep("cameleers", 3) }
        }
        choice("ندفع للرجل اللبق", "Pay the smooth-talking man") {
            requires(gold(40))
            check(Skill.TRADE, 2)
            success("قادكم إلى بوابة جانبية يحرسها ابن عمه، فدخلتم قبل الظهر والطابور يحدّق فيكم.",
                "He led you to a side gate guarded by his cousin, and you were inside before noon while the queue stared after you.") { gold(-40) }
            failure("أخذ الرجل الدنانير ثم ذاب في الزحام كقطعة سكر في القهوة. عدتم إلى آخر الطابور، وقد طال كثيرًا.",
                "The man took your coins and dissolved into the crowd like sugar in coffee. You went back to the end of the queue, which had grown considerably.") { gold(-40); days(1); morale(-4) }
        }
        choice("نبرز خطاب التعريف", "Present our letter of introduction") {
            requires(anyOf(item("letter_of_introduction"), item("guild_writ")))
            outcome("قرأ رئيس الحرّاس الخطاب، ثم أشار بيده فانفتح لكم الطابور كما ينشق الماء. «أهلًا بضيوف الأمناء».",
                "The captain of the guard read the letter, waved a hand, and the queue parted before you like water. “Welcome, guests of the Wardens.”") { rep("great_market", 3); morale(4) }
        }
        choice("نبيع الماء للمنتظرين", "Sell water to the people waiting") {
            requires(waterAtLeast(25))
            outcome("طابور تحت الشمس سوق جاهز للماء. بعتم القِرب واحدة بعد أخرى، وانتظرتم يومكم وأنتم تعدّون الدنانير.",
                "A queue in the sun is a ready-made water market. You sold skin after skin and spent your day of waiting counting coins.") { days(1); water(-10); gold(55) }
        }
    },

    event("late_rival_note", Trigger.ARRIVAL) {
        title("رسالة على الباب", "A Note Left Behind")
        text("حين وصلتم إلى {node} كانت آثار قافلة {rival} ما زالت طرية، ورماد نارهم ما زال دافئًا. صاحب المكان يناولك ورقة مطوية بابتسامة حرجة: «تركوها لكم». في الورقة بخط مزخرف: «سبقناكم إلى الماء والعلف والكلام الطيب. نشوفكم في السوق الكبير... إن وصلتوا». وتحت السطر رسم صغير لجمل يمشي على عكاز.",
            "When you reach {node}, the tracks of {rival}'s caravan are still fresh and the ashes of their fire still warm. The keeper of the place hands you a folded note with an embarrassed smile. “They left this for you.” In ornate script: “We beat you to the water, the fodder and the friendly faces. See you at the Great Market — if you make it.” Beneath it, a little drawing of a camel on a crutch.")
        cond(minDay(85), rivalNear(), nodeKind(NodeKind.TOWN, NodeKind.OASIS, NodeKind.KHAN, NodeKind.CAMP, NodeKind.WELL))
        weight = 12.0
        art = "camp"
        choice("نكتب ردًا أذكى يُقرأ على كل قافلة", "Write a wittier reply for every caravan to read") {
            check(Skill.LORE, 2)
            success("كتبت تحت رسمهم: «الجمل على العكاز يصل، والمستعجل يُحمل». ضحك صاحب المكان حتى سعل، ووعد أن يقرأها على كل قافلة تمر.",
                "Beneath their drawing you wrote: “The camel on a crutch arrives; the one in a hurry gets carried.” The keeper laughed until he coughed and promised to read it to every caravan that passes.") { morale(7); repLocal(3) }
            failure("كتبت ردًا، ثم شطبته، ثم كتبت آخر أسوأ منه. في النهاية أحرقت الورقة، وضحك الرجال... عليك.",
                "You wrote a reply, crossed it out, then wrote a worse one. In the end you burned the note, and the crew laughed — at you.") { morale(-2) }
        }
        choice("نسأل صاحب المكان عمّا اشتروه", "Ask the keeper what they bought") {
            outcome("عدّد صاحب المكان ما اشتروه وما سألوا عنه ووجهتهم بعدها. في ظهر كل ورقة ساخرة معلومة، لمن يقرأ.",
                "The keeper listed what they bought, what they asked after and where they were headed next. Every mocking note has some information on the back, for those who read it.") { rumor(null, true); reveal(1) }
        }
        choice("نشتري ما تركوه بأي ثمن", "Buy whatever they left, at any price") {
            requires(gold(40))
            outcome("لم يبقَ إلا ماء قليل وعلف يابس، فدفعتم فيهما ضعف ثمنهما. الحاجة لا تساوم.",
                "All that was left was a little water and some dry fodder, and you paid double for both. Need doesn't haggle.") { gold(-40); water(8); camelHealth(4) }
        }
        choice("نعلّق الورقة على عمود الخيمة", "Pin the note to the tent pole") {
            outcome("علّقت الورقة على عمود الخيمة، فصار كل من يمر بها يشدّ حزامه أكثر. الغضب وقود، إن أُحسن استعماله.",
                "You pinned the note to the tent pole, and everyone who walked past it cinched their belt a notch tighter. Anger is fuel, if you use it properly.") { morale(4) }
        }
    },

    event("late_date_harvest", Trigger.ARRIVAL) {
        title("صرام النخيل", "The Date Harvest")
        text("وصلتم إلى {node} في عز الصرام: الرجال يتسلقون النخيل بالحبال ويقطعون العذوق، والنساء يفرزن التمر على الحصائر، والصغار يركضون بالسلال بين الجذوع. رائحة الرطب تملأ الهواء، وصاحبة أكبر بستان تمسح جبينها وتقول: «ناقصنا أيدي، والتمر ما ينتظر. اللي يساعد، ياكل ويشيل».",
            "You reach {node} at the height of the date harvest: men shin up the palms on ropes to cut the clusters, women sort dates on the mats, and children race baskets between the trunks. The smell of ripe dates fills the air, and the owner of the biggest grove wipes her brow. “We're short of hands, and dates don't wait. Whoever helps eats — and carries some away.”")
        cond(minDay(95), season(SeasonPhase.QAYZ), nodeKind(NodeKind.OASIS, NodeKind.TOWN))
        art = "oasis"
        choice("نساعد في الصرام يومًا", "Help with the harvest for a day") {
            outcome("قضيتم يومًا بين العذوق والسلال، وأكل الرجال من الرطب حتى عجزوا. وفي المساء حمّلتكم صاحبة البستان أكياسًا من التمر، ودعوة للموسم القادم.",
                "You spent a day among the clusters and baskets, and the crew ate fresh dates until they couldn't move. In the evening the grove's owner loaded you with sacks of dates — and an invitation for next season.") { days(1); good("dates", 12); food(5); morale(5); rep("oasis_league", 4) }
        }
        choice("نشتري التمر الجديد بسعر البستان", "Buy the new crop at grove prices") {
            requires(gold(50))
            outcome("تمر الصرام الجديد بسعر البستان، قبل أن تأخذه القوافل الأخرى إلى المدن. صفقة يعرف قيمتها كل تاجر.",
                "The new crop at the grove's price, before other caravans haul it off to the cities. A deal every trader knows the worth of.") { gold(-50); good("dates", 18) }
        }
        choice("نبيعهم أدوات حديد للصرام", "Sell them iron tools for the harvest") {
            requires(hasGood("iron_tools", 3))
            outcome("المناجل الجديدة في الصرام أغلى من الذهب. دفعت صاحبة البستان بسخاء، وزادت فوقها سلة رطب.",
                "New sickles at harvest time are worth more than gold. The grove's owner paid generously and threw in a basket of fresh dates.") { good("iron_tools", -3); gold(100); food(3) }
        }
        choice("نشتري حاجتنا ونمضي", "Pick up what we need and move on") {
            outcome("اشتريتم سلة رطب للطريق، ومضيتم وأصابعكم لزجة وقلوبكم راضية.",
                "You bought a basket of fresh dates for the road and left with sticky fingers and contented hearts.") { gold(-8); food(4); morale(2) }
        }
    },

    event("late_khan_full", Trigger.ARRIVAL) {
        title("لا مكان في الخان", "No Room at the Caravanserai")
        text("خان {node} ممتلئ حتى السطح: قوافل من كل الدروب في طريقها إلى السوق الكبير، والإبل مربوطة حتى في الممرات. صاحب الخان يمسح عرقه ويهز رأسه قبل أن تسأل: «ولا شبر! إلا إذا تبون السطح، أو الإسطبل جنب الحمير». في الخارج تنصب القوافل المتأخرة خيامها تحت الجدار، وأصوات الليل هناك لا تبعث على الطمأنينة.",
            "The {node} caravanserai is full to the rafters: caravans from every road on their way to the Great Market, camels tethered even in the corridors. The keeper mops his brow and shakes his head before you can ask. “Not an inch! Unless you fancy the roof — or the stable, next to the donkeys.” Outside, latecomers are pitching tents under the wall, and the noises out there at night don't inspire confidence.")
        cond(minDay(90), nodeKind(NodeKind.KHAN))
        art = "town"
        choice("ندفع ثمن السطح", "Pay for the roof") {
            requires(gold(25))
            outcome("نمتم على سطح الخان تحت النجوم وفي مهب النسيم، فوق ضجيج الأرض كلها. أجمل ليلة منذ أسابيع، وأغلاها.",
                "You slept on the caravanserai roof under the stars, in the breeze, above all the noise below. The best night in weeks — and the priciest.") { gold(-25); health(6); morale(5) }
        }
        choice("نبيت مع الحمير", "Bed down next to the donkeys") {
            outcome("الحمير جيران صاخبون بلا ذوق في الغناء، لكنهم لا يسرقون. صحوتم بآذان مرهقة وبضاعة كاملة.",
                "Donkeys are noisy neighbours with no taste in music, but they don't steal. You woke with tired ears and a complete cargo.") { morale(-3) }
        }
        choice("نخيّم تحت الجدار ونحرس", "Camp under the wall and keep watch") {
            check(Skill.COMBAT, 3)
            success("لمح حارسكم ظلالًا تتسلل نحو الأحمال بعد منتصف الليل، فصاح فهربت. نامت القوافل المجاورة بعدها بأمان، وشكرتكم في الصباح.",
                "Your watch spotted shadows creeping towards the packs after midnight and shouted; they fled. The neighbouring caravans slept soundly after that and thanked you in the morning.") { rep("cameleers", 4); health(-2) }
            failure("غفا الحارس قبيل الفجر، فاستيقظتم على حبال مقطوعة وأحمال ناقصة.",
                "The watch dozed off just before dawn, and you woke to cut ropes and lighter packs.") { loseCargoPct(6) }
        }
        choice("نشارك تاجرًا ثرثارًا غرفته", "Share a room with a talkative trader") {
            outcome("تكلم التاجر حتى الفجر عن كل سوق زاره وكل سعر رآه. نمتم قليلًا، وعرفتم كثيرًا.",
                "The trader talked until dawn about every market he'd visited and every price he'd seen. You slept little and learned a lot.") { gold(-10); rumor(null, true); health(-2) }
        }
    },

    event("late_port_last_dhows", Trigger.ARRIVAL) {
        title("آخر السفن", "The Last Dhows Out")
        text("مرفأ {node} يضج بالحركة: النواخذة يجهّزون آخر الرحلات قبل أن تهدأ الملاحة، والبحّارة يرفعون الأشرعة ويلفّون الحبال، والتجار يتصايحون على الأرصفة. نوخذة عجوز بلحية حمراء من الحناء يجلس على صندوق: «بعد هالسفرة أرسي للشتا. اللي بقى عندي من المرجان أبيعه الحين بسعر... بسعر الوداع».",
            "The port of {node} is in a frenzy: captains readying the last voyages before the sailing season winds down, sailors bending on sails and coiling ropes, merchants shouting along the quays. An old captain with a henna-reddened beard sits on a chest. “After this trip I'm laying up for the winter. What coral I've got left, I'll sell now — at a farewell price.”")
        cond(minDay(100), nodeKind(NodeKind.PORT))
        art = "coast"
        choice("نشتري مرجانه", "Buy his coral") {
            requires(gold(100))
            outcome("أغصان حمراء من قاع البحر، اختارها بيده على مدى الموسم. وضعها في كفّك كمن يودّع أولاده.",
                "Red branches from the seabed, chosen by his own hand over the whole season. He placed them in your palm like a man saying goodbye to his children.") { gold(-100); good("coral", 3) }
        }
        choice("نبيع التمر للسفن المغادرة", "Sell dates to the departing ships") {
            requires(hasGood("dates", 10))
            outcome("السفر الطويل يحتاج تمرًا أكثر من أي شيء. اشترى النواخذة تمركم بلا مساومة، واستعجلوا الكيل.",
                "Long voyages need dates more than anything. The captains bought yours without haggling, and hurried you through the weighing.") { good("dates", -10); gold(65) }
        }
        choice("نسأل النوخذة عن أسعار الموانئ", "Ask the captain about prices in other ports") {
            outcome("حكى النوخذة عن كل ميناء رآه هذا الموسم وما يطلبه أهله، ثم ختم: «البحر يعرف أكثر من السوق».",
                "The captain told you about every port he'd seen this season and what its people are after, ending with: “The sea knows more than the market does.”") { rumor(GoodCategory.SEA, true) }
        }
        choice("نتفرج على السفن تبحر", "Watch the ships sail") {
            outcome("وقفتم على الرصيف حتى غابت الأشرعة في الأفق. للبحر وداع لا يشبه وداع الصحراء.",
                "You stood on the quay until the sails vanished over the horizon. The sea says goodbye differently from the desert.") { morale(3) }
        }
    },

    event("late_name_precedes", Trigger.ARRIVAL) {
        title("سمعة تسبقكم", "Your Name Gets There First")
        text("قبل أن تُناخ الإبل في {node} يركض نحوكم صغار يصيحون باسم قافلتك، ووراءهم كبار يبتسمون. يبدو أن حكايات موسمكم سبقتكم: الآبار التي فتحتموها، والصفقات التي ربحتموها، والنكات التي قيلت عنكم أيضًا. شيخ المكان يتقدّم بنفسه: «حيّ الله القافلة اللي ملت الدروب سوالف! تفضلوا، القهوة جاهزة».",
            "Before your camels have even knelt in {node}, children come running and shouting your caravan's name, with smiling grown-ups behind them. It seems the stories of your season got here first: the wells you opened, the deals you won — and the jokes told at your expense, too. The headman comes forward himself. “Welcome to the caravan that's filled every road with tales! Come in, the coffee's ready.”")
        cond(minDay(110), anyOf(rep("great_market", 15), rep("cameleers", 20), gold(800)))
        art = "town"
        choice("نقبل الضيافة ونسمر", "Accept the hospitality and stay up talking") {
            outcome("امتدت السهرة حتى الفجر، وكل حكاية تكبر قليلًا عن أختها. صار لكم في {node} أهل.",
                "The evening ran on until dawn, each story a little taller than the last. You now have family in {node}.") { days(1); morale(8); food(5); repLocal(6) }
        }
        choice("نحكي حكاية الموسم كلها", "Tell the whole saga of the season") {
            check(Skill.LORE, 3)
            success("حكيت الموسم من أوله إلى آخره، فضحك الناس وتأثروا في المواضع الصحيحة. سيرددها الرواة في كل سوق.",
                "You told the season from beginning to end, and people laughed and wept in all the right places. Storytellers will repeat it in every market.") { renown(2); repLocal(5); morale(5) }
            failure("أطلت الحكاية حتى نام نصف الحضور، أما النصف الآخر فكان مهذبًا بما يكفي ليتظاهر بالسهر.",
                "You dragged the story out until half the audience was asleep, and the other half was polite enough to pretend otherwise.") { morale(1) }
        }
        choice("نشكرهم ونعود إلى أشغالنا", "Thank them and get to work") {
            outcome("شربت فنجانًا واعتذرت بلطف. السوق الكبير أقرب من أن تُضيَّع ليلة، وأبعد من أن تُضيَّع ساعة.",
                "You took one cup and excused yourself politely. The Great Market is too close to waste a night — and too far to waste an hour.") { repLocal(1) }
        }
    },

    event("late_mange_inspection", Trigger.ARRIVAL) {
        title("فحص الجرب", "Inspection at the Gate")
        text("عند مدخل {node} يقف رجلان بعصي طويلة يفحصان كل قافلة قادمة: الجرب انتشر هذا الصيف بين إبل الدروب، وأهل المكان لا يريدون عدوى في إبلهم قبل الشتاء. يرفع أحدهما يده: «نيّخوا إبلكم نشوف جلدها، والجربانة تبات برّا لين تتعالج». وإبلكم منهكة، والجلد المنهك أول ما يُصاب.",
            "At the entrance to {node}, two men with long staffs are inspecting every arriving caravan: mange has spread among the road camels this summer, and the locals don't want it in their herds before winter. One raises a hand. “Couch your camels and we'll look at their hides. Any with mange sleep outside until treated.” Your camels are worn out, and tired skin is the first to catch it.")
        cond(minDay(85), nodeKind(NodeKind.OASIS, NodeKind.TOWN, NodeKind.KHAN, NodeKind.CAMP))
        art = "beast"
        choice("نسمح بالفحص", "Allow the inspection") {
            check(Skill.ANIMALS, 3)
            success("فحص الرجلان الإبل واحدة واحدة ثم أشارا بالدخول: «إبلكم نظيفة، واللي يرعاها يعرف شغله».",
                "The two men examined the camels one by one, then waved you in. “Clean animals. Whoever tends them knows the job.”") { repLocal(3) }
            failure("وجدا بقعًا على ناقتين، فباتتا خارج الأسوار حتى عولجتا بالقطران. يوم إضافي، وإبل أفضل حالًا في النهاية.",
                "They found patches on two camels, which spent the night outside the walls until treated with tar. An extra day — and healthier camels in the end.") { days(1); camelHealth(6) }
        }
        choice("ندهن الإبل بالقطران قبل الفحص", "Tar the camels before the inspection") {
            requires(item("camel_tar"))
            outcome("دهنتم الجلود بالقطران الأسود فلمعت الإبل كأنها خرجت من البحر. ضحك المفتشان: «هذي ما يقربها جرب ولا ذباب».",
                "You rubbed the hides with black tar until the camels gleamed as if fresh from the sea. The inspectors laughed. “No mange or fly would dare.”") { camelHealth(8); repLocal(2) }
        }
        choice("نخيّم خارج الأسوار ونتجنب الفحص", "Camp outside the walls and skip the inspection") {
            outcome("نصبتم الخيام بعيدًا عن الأسوار، واشتريتم ماءكم بسعر الغرباء. لا أحد يحب القافلة التي تتهرب من الفحص.",
                "You pitched camp away from the walls and paid strangers' prices for your water. Nobody likes the caravan that dodges the inspection.") { gold(-15); repLocal(-4) }
        }
        choice("يفحصها جمّالنا أمامهما", "Have our cameleer examine them in front of the inspectors") {
            requires(role(Role.CAMELEER))
            outcome("فحص جمّالكم الإبل أمامهما بعين أدق من عيونهما، وشرح علامات الجرب كما لا يشرحها أحد. وانتهى الأمر بأن طلبا منه فحص إبلهما.",
                "Your cameleer examined the camels in front of them with a sharper eye than theirs, explaining the signs of mange like nobody else could. It ended with them asking for their own camels to be checked.") { repLocal(5); morale(3) }
        }
    },

    event("late_pass_keeper", Trigger.ARRIVAL) {
        title("حارسة الثنية", "The Keeper of the Pass")
        text("عند رأس الثنية بيت حجري صغير تسكنه امرأة مسنّة وحفيدها، يحرسان الرجوم التي تدل على الدرب ويصونان الصهريج المحفور في الصخر. «في آخر الموسم تمر كل القوافل، والسيل خرّب نص الرجوم»، تقول وهي تشير إلى أكوام حجارة مبعثرة. «اللي يقدر يساعد بيد أو بدينار، الدرب يذكره».",
            "At the top of the pass stands a small stone house where an elderly woman and her grandson live, keeping up the cairns that mark the road and tending the cistern cut into the rock. “At the end of the season every caravan comes through, and the floods knocked down half the cairns,” she says, pointing at scattered heaps of stones. “Whoever can help, with a hand or a dinar — the road remembers them.”")
        cond(minDay(85), nodeKind(NodeKind.PASS))
        art = "mountain"
        choice("نتبرع لصيانة الدرب", "Donate to the upkeep of the road") {
            requires(gold(30))
            outcome("وضعت الدنانير في يدها، فحفر حفيدها اسمك على حجر عند الصهريج بخط مائل. أهل الجبال سيعرفون من دفع.",
                "You put the coins in her hand, and her grandson scratched your name on a stone by the cistern in wobbly letters. The mountain folk will know who paid.") { gold(-30); rep("highland_clans", 5); rep("road_wardens", 3) }
        }
        choice("نعيد بناء الرجوم بأيدينا", "Rebuild the cairns ourselves") {
            outcome("رفعتم الرجوم حجرًا فوق حجر حتى المساء. وفي المقابل رسم لكم الحفيد بالفحم دروبًا لا يعرفها إلا أهل الثنية.",
                "You restacked the cairns, stone on stone, until evening. In return the grandson drew you charcoal maps of roads only pass folk know.") { days(1); health(-3); reveal(2); rep("highland_clans", 3) }
        }
        choice("نشتري من صهريجها ماءً باردًا", "Buy cold water from her cistern") {
            requires(gold(15))
            outcome("ماء الصخر بارد كأنه خرج من الشتاء. ملأتم القِرب، وشكرتكم لأنكم دفعتم دون مساومة.",
                "Rock-cistern water, cold as if it had come straight out of winter. You filled the skins, and she thanked you for paying without haggling.") { gold(-15); water(10) }
        }
        choice("نسلّم ونمضي", "Greet her and move on") {
            outcome("سلّمتم ومضيتم. وخلفكم رأيتم الحفيد يرفع حجرًا وحده، أكبر قليلًا مما يحتمل.",
                "You said your greetings and moved on. Behind you, the grandson was lifting a stone on his own, a little bigger than he could manage.") { morale(-2) }
        }
    },

    event("late_market_eve", Trigger.ARRIVAL) {
        title("ليلة على باب السوق", "The Night Before the Market")
        text("وصلتم إلى أسوار السوق الكبير بعد أن أُغلقت البوابات لليل، فنصبتم الخيام عند الجدار مع عشرات القوافل. وعلى بعد خيمتين نار قافلة {rival}: رجالهم يرتّبون الأحمال تحت ضوء القمر، ووكيلهم يمشي بينها ويعدّ. في الصباح يفتح الأمناء أبواب قاعة الميثاق، وهذه الليلة قد تكون أطول ليلة في الموسم.",
            "You reach the walls of the Great Market after the gates have shut for the night, and pitch your tents against the wall with dozens of other caravans. Two tents down burns the fire of {rival}'s caravan: their people are arranging loads by moonlight while their steward walks among them, counting. In the morning the Wardens open the doors of the charter hall, and tonight may be the longest night of the season.")
        cond(minDay(110), rivalNear(), nodeKind(NodeKind.GREAT_MARKET))
        weight = 14.0
        art = "night"
        choice("نرسل لهم قهوة وتمنيات طيبة", "Send them coffee and good wishes") {
            outcome("[[حمل|حملت]] {actor} الدلّة إلى نارهم. تردّد الوكيل لحظة ثم شرب، وقال بصوت منخفض: «موسم يشرّف الطرفين، مهما صار بكرة».",
                "{actor} carried the coffee pot over to their fire. The steward hesitated a moment, then drank, and said quietly: “A season that does both sides credit, whatever happens tomorrow.”") { morale(5); rep("cameleers", 4); rep("great_market", 2) }
        }
        choice("نسهر على الأحمال حتى الفجر", "Guard the loads until dawn") {
            outcome("تناوبتم على السهر والأيدي على الأحمال. لم يقترب أحد، لكن العيون كانت في الصباح حمراء، والقلوب مطمئنة.",
                "You took turns sitting up with your hands on the loads. Nobody came near, but in the morning eyes were red and hearts at ease.") { health(-4); morale(2) }
        }
        choice("نرسل من يستطلع أحمالهم", "Send someone to scout their loads") {
            check(Skill.LORE, 3)
            success("[[عاد|عادت]] {actor} من جولة «بريئة» حول نارهم بعدد أحمالهم وما ينقصها. صار عندك تصور واضح لما ينتظرك في القاعة.",
                "{actor} came back from an “innocent” stroll past their fire with a count of their loads and what's missing. You now have a clear idea of what awaits you in the hall.") { morale(6); rumor(null, true) }
            failure("لمح رجالهم {actor} [[يحوم|تحوم]] حول الأحمال، فكانت فضيحة صغيرة على باب السوق الكبير، أمام الأمناء أنفسهم تقريبًا.",
                "Their people caught {actor} lurking around the loads, and there was a small scandal right at the gates of the Great Market — practically in front of the Wardens themselves.") { rep("great_market", -5); morale(-3) }
        }
        choice("ننام مبكرًا", "Turn in early") {
            outcome("نمت كما ينام من أنهى عمله. ما سيحدث في القاعة سيحدث، والراحة لا تُشترى في الصباح.",
                "You slept like someone whose work is done. What happens in the hall will happen, and rest can't be bought in the morning.") { health(5); morale(1) }
        }
    },

    // ============================================================================================ CAMP (8)

    event("late_letter_from_home", Trigger.CAMP) {
        title("رسالة من الديرة", "A Letter from Home")
        text("راعٍ عابر يسأل عن {actor} بالاسم، ثم يُخرج من حزامه رسالة مطوية مرت بأيدٍ كثيرة قبل أن تصل. [[يقرؤها|تقرؤها]] {actor} عند النار مرتين، ثم [[يطويها|تطويها]] [[ويسكت|وتسكت]] طويلًا. الأم مريضة منذ أسابيع، والبيت يسأل متى العودة. حول النار يتظاهر الجميع بالانشغال، لكن كل واحد يفكر في رسالة لم تصله بعد.",
            "A passing herder asks for {actor} by name, then pulls from his belt a folded letter that has passed through many hands to get here. {actor} reads it twice by the fire, folds it and goes quiet for a long time. [[His|Her]] mother has been ill for weeks, and home is asking when [[he|she]]'ll be back. Around the fire everyone pretends to be busy, but each of them is thinking of a letter that hasn't reached them yet.")
        cond(minDay(85), crewAtLeast(1))
        art = "camp"
        choice("نرسل مالًا للأم مع الراعي", "Send money to the mother with the herder") {
            requires(gold(40))
            outcome("لففت أربعين دينارًا في قطعة قماش وكتبت عليها اسم القرية. [[أمسك|أمسكت]] {actor} بيدك ولم [[يقل|تقل]] شيئًا؛ لم يكن هناك ما يقال.",
                "You wrapped forty dinars in a cloth and wrote the village's name on it. {actor} gripped your hand and said nothing; there was nothing to say.") {
                gold(-40); actorMorale(15); morale(3); flag("late_letter_home"); chain("chain_late_news_from_home", 6)
            }
        }
        choice("نعد [[بعودته|بعودتها]] أول ما ينتهي الموسم", "Promise [[him|her]] passage home the moment the season ends") {
            outcome("وعدت أمام الجميع أن أول راحلة تخرج بعد السوق الكبير ستكون لـ{actor}. [[ابتسم|ابتسمت]] {actor} أخيرًا، وكتب الرفاق الجواب معًا.",
                "You promised in front of everyone that the first camel out after the Great Market would be {actor}'s. {actor} finally smiled, and the crew wrote the reply together.") {
                actorMorale(10); flag("late_letter_home"); chain("chain_late_news_from_home", 6)
            }
        }
        choice("نشغل الجميع بالحكايات حتى الصباح", "Keep everyone busy with stories till morning") {
            outcome("حكيتم وضحكتم حتى الفجر، فنام الجميع مبتسمين، إلا {actor} [[الذي ظل يقلّب|التي ظلت تقلّب]] الرسالة في الظلام.",
                "You told stories and laughed until dawn, and everyone fell asleep smiling — except {actor}, who lay turning the letter over in the dark.") { morale(4); actorMorale(-6) }
        }
        choice("يكتب الراوية جوابًا بالشعر", "Let our scholar write the reply in verse") {
            requires(role(Role.SCHOLAR))
            outcome("كتب الراوية جوابًا موزونًا تقرأ فيه الأم أن [[ابنها|ابنتها]] بخير ويعدّ الأيام، ثم قرأه على الجميع، فضحكوا وتأثروا معًا.",
                "Your scholar wrote a reply in verse, telling the mother her [[son|daughter]] is well and counting the days, then read it aloud, and everyone laughed and teared up together.") {
                actorMorale(12); morale(4); flag("late_letter_home"); chain("chain_late_news_from_home", 6)
            }
        }
    },

    event("late_last_night_stories", Trigger.CAMP) {
        title("ليلة الحكايات الأخيرة", "The Last Night of Stories")
        text("السوق الكبير على مسيرة أيام قليلة، والجميع يعرف أن هذه من آخر ليالي الموسم حول النار. لا أحد يريد النوم. [[بدأ|بدأت]] {actor} بحكاية من أول الموسم، حين كان الجميع غرباء، ثم تتابعت الحكايات: الآبار، والعواصف، والصفقات، والخسارات التي صارت مضحكة الآن. النار تخفت، والليل طويل، والقهوة تكاد تنفد.",
            "The Great Market is only a few days off, and everyone knows this is one of the season's last nights around the fire. Nobody wants to sleep. {actor} starts with a story from the beginning of the season, when everyone was still a stranger, and the tales follow one after another: the wells, the storms, the deals, the losses that are funny now. The fire is sinking, the night is long, and the coffee is nearly gone.")
        cond(minDay(110))
        art = "night"
        choice("نطبخ آخر البن", "Brew the last of the coffee") {
            requires(hasGood("coffee", 2))
            outcome("فاحت رائحة البن المحمّص في الليل، ودارت الفناجين حتى الفجر. قال أحدهم إنها أطيب قهوة في الموسم، ولم يعترض أحد.",
                "The smell of roasting coffee drifted through the night, and the cups went round until dawn. Someone said it was the best coffee of the season, and nobody disagreed.") { good("coffee", -2); morale(10) }
        }
        choice("نعزف على الربابة", "Play the rababa") {
            requires(item("rababa"))
            outcome("جرّ أحدهم القوس على الوتر الوحيد، فسكتت الحكايات وتكلّم اللحن عنها. غنّى الجميع، حتى من يقسم كل ليلة أنه لا يغني.",
                "Someone drew the bow across the single string, and the stories fell silent and let the tune speak for them. Everyone sang — even the one who swears every night they don't sing.") { morale(9) }
        }
        choice("نحكي حكايتنا نحن", "Tell a story of our own") {
            check(Skill.LORE, 3)
            success("حكيت عن تاجر شاب ظن أن الصحراء تُعبر بالذهب، فعلّمته أنها تُعبر بالرفاق. صفّق الجميع، وفهم كل واحد أن الحكاية عنه.",
                "You told of a young merchant who thought deserts were crossed with gold, until the desert taught him they're crossed with companions. Everyone applauded, and each of them understood the story was about them.") { morale(8); renown(1) }
            failure("نسيت نهاية الحكاية في منتصفها، فاخترع الرفاق لها خمس نهايات، كل واحدة أسخف من أختها. لم تكن ليلة سيئة أبدًا.",
                "You forgot the ending halfway through, so the crew invented five endings, each sillier than the last. It wasn't a bad night at all.") { morale(4) }
        }
        choice("ننام مبكرًا، فمرحلة الغد طويلة", "Turn in early — tomorrow's stage is long") {
            outcome("أطفأت النار وأمرت بالنوم. نام الجميع وأفاقوا نشيطين، لكن شيئًا ما بقي غير محكي.",
                "You put out the fire and ordered everyone to bed. They slept and woke rested, but something was left untold.") { health(5); morale(-3) }
        }
    },

    event("late_tired_camels", Trigger.CAMP) {
        title("إبل أنهكها الموسم", "A String Worn Out by the Season")
        text("عند المنزل تبرك الإبل قبل أن يُطلب منها، وتمدّ أعناقها على الأرض كأنها لن تقوم أبدًا. السروج حفرت في الأسنمة جروحًا صغيرة، والأخفاف مشققة من الحصى والحر، والعيون نصف مغمضة. [[يمرّ|تمرّ]] {actor} بينها ناقة ناقة ثم [[يعود|تعود]] بوجه جاد: «لو كملنا بهالحال، نوصل السوق ونص الإبل ناقص».",
            "At the stop the camels kneel before they're even asked, stretching their necks along the ground as if they'll never get up again. The saddles have rubbed small sores into the humps, the pads are cracked from gravel and heat, and the eyes are half-closed. {actor} goes among them one by one and comes back looking serious. “If we carry on like this, we'll reach the market with half the string missing.”")
        cond(minDay(95))
        art = "camp"
        choice("نريحها يومين", "Rest them for two days") {
            outcome("لم تتحرك القافلة يومين. رعت الإبل ونامت وأكلت، وعادت اللمعة إلى عيونها. الوقت هو الثمن، وهو غالٍ في آخر الموسم.",
                "The caravan didn't budge for two days. The camels grazed, slept and ate, and the shine came back into their eyes. Time is the price — and at the end of the season it's dear.") { days(2); camelHealth(18); food(-4) }
        }
        choice("ندهن الجروح بالسمن", "Treat the sores with ghee") {
            requires(hasGood("ghee", 3))
            outcome("دهنتم كل جرح وكل شق بالسمن، والإبل تئن ثم تهدأ. في الصباح قامت أخف حركة وأقل أنينًا.",
                "You worked ghee into every sore and crack while the camels groaned, then settled. By morning they got up moving easier and grumbling less.") { good("ghee", -3); camelHealth(10) }
        }
        choice("نخفف الأحمال ونبيع شيئًا هنا", "Lighten the loads by selling some goods here") {
            requires(cargoAtLeast(10))
            outcome("بعتم شيئًا من البضاعة لأهل المكان بأقل من قيمتها. خسارة في الكيس، وراحة في الظهور.",
                "You sold some of your goods to the locals for less than they're worth. A loss in the purse, relief on the backs.") { loseCargoPct(8); gold(50); camelHealth(8) }
        }
        choice("يتولاها الجمّال الليلة", "Let the cameleer tend them through the night") {
            requires(role(Role.CAMELEER))
            outcome("سهر الجمّال بين الإبل حتى الفجر، يفك السروج ويدلك الأسنمة ويغني لها بصوت منخفض. نام هو قليلًا، ونامت الإبل كثيرًا.",
                "Your cameleer sat up among the camels until dawn, loosening saddles, rubbing humps and singing to them softly. The cameleer slept little; the camels slept a lot.") { camelHealth(10) }
        }
    },

    event("late_season_reckoning", Trigger.CAMP) {
        title("حساب الموسم", "The Season's Reckoning")
        text("بعد العشاء يطلب منك الرفاق ما لم يطلبوه طوال الموسم: أن تفتح الدفتر أمامهم. «بس نبي نعرف»، [[يقول|تقول]] {actor}، «وين وصلنا؟ نلحق على الميثاق، ولا نشتغل للتجربة؟». النار تطقطق، والوجوه كلها نحوك. والدفتر في حضنك يعرف الجواب، حلوًا كان أو مُرًّا.",
            "After supper the crew ask for something they haven't asked all season: for you to open the ledger in front of them. “We just want to know,” says {actor}. “Where do we stand? Are we in with a chance at the charter, or just doing this for the practice?” The fire crackles, and every face is turned to you. The ledger in your lap knows the answer, whether sweet or bitter.")
        cond(minDay(105), crewAtLeast(2))
        art = "camp"
        choice("نفتح الدفتر بفخر", "Open the ledger with pride") {
            requires(gold(800))
            outcome("قرأت الأرقام بصوت عالٍ، فسكت الجميع لحظة ثم انفجروا بالهتاف. حتى أكثرهم تشاؤمًا قال إن السوق الكبير يقترب.",
                "You read out the figures, and there was a moment of silence before everyone burst into cheers. Even the gloomiest of them admitted the Great Market was getting closer.") { morale(12) }
        }
        choice("نصارحهم بالأرقام كما هي", "Show them the numbers as they are") {
            outcome("قرأت الأرقام دون تجميل. عبس بعضهم وهزّ بعضهم رأسه، ثم قال أكبرهم سنًّا: «الحين نعرف وش نسوي». الصدق لا يرفع المعنويات، لكنه يثبّتها.",
                "You read out the figures with no varnish. Some frowned, some nodded, then the eldest said: “Now we know what to do.” Honesty doesn't lift spirits, but it steadies them.") { morale(3); actorMorale(4) }
        }
        choice("نجمّل الصورة قليلًا", "Paint a slightly rosier picture") {
            check(Skill.LORE, 3)
            success("قرأت الأرقام وأضفت إليها من الأمل ما يكفي. تحمس الرفاق، ولم يلحظ أحد أين انتهت الأرقام وبدأ الأمل.",
                "You read the numbers and added just enough hope. The crew perked up, and nobody noticed where the figures ended and the hope began.") { morale(7) }
            failure("[[لاحظ|لاحظت]] {actor} أن الجمع لا يستقيم، [[وقالها|وقالتها]] أمام الجميع. ساد صمت لم يكن في الحسبان.",
                "{actor} noticed that the sums didn't add up, and said so in front of everyone. An unplanned silence followed.") { morale(-6); actorMorale(-5) }
        }
        choice("الدفتر شأن صاحب القافلة", "The ledger is the caravan master's business") {
            outcome("أغلقت الدفتر بلطف وقلت إن الحساب عليك والمسير عليهم. لم يعترض أحد، لكن الحديث حول النار مات بسرعة.",
                "You closed the ledger gently and said the accounts are your job and the marching is theirs. Nobody objected, but the talk around the fire died quickly.") { morale(-3) }
        }
    },

    event("late_rival_deserter", Trigger.CAMP) {
        title("طبّاخة هاربة", "A Cook on the Run")
        text("مع حلول الظلام تقترب من ناركم امرأة تحمل مغرفة في حزامها وصرّة على كتفها. «أنا حصة، كنت أطبخ لقافلة {rival}»، تقول وهي تجلس دون أن تُدعى. «يسوقون الناس مثل البعارين، ولا كلمة طيبة. قلت أشوف إذا فيه قافلة تعرف قيمة القِدر». ثم ترفع حاجبها: «وأعرف وش يحملون، إذا يهمكم».",
            "As darkness falls, a woman with a ladle tucked in her belt and a bundle over her shoulder approaches your fire. “I'm Hessa. I used to cook for {rival}'s caravan,” she says, sitting down without being asked. “They drive people like pack camels and never a kind word. Thought I'd see whether there's a caravan that knows the worth of a good pot.” Then she raises an eyebrow. “I know what they're carrying, too, if you're interested.”")
        cond(minDay(90), rivalNear(), lacksCrew("hessa"))
        weight = 12.0
        art = "camp"
        choice("نرحب بها في القافلة", "Welcome her into the caravan") {
            outcome("قبل أن تكمل جملتك كانت حصة قد أشعلت النار تحت قِدركم وانتقدت ملحكم وطريقة تقطيع البصل. صار للقافلة قلب جديد، ولسان لا يهدأ.",
                "Before you'd finished your sentence, Hessa had lit a fire under your pot and criticised your salt and the way you cut onions. The caravan has a new heart — and a tongue that never rests.") { recruit("hessa"); morale(5) }
        }
        choice("نطعمها ونسمع ما تعرف", "Feed her and hear what she knows") {
            outcome("أكلت حصة وتكلمت: ماذا يحملون، وأي بضاعة تنقصهم، وأي درب يسلكون. ثم نامت عند ناركم ومضت قبل الفجر إلى أهلها.",
                "Hessa ate and talked: what they carry, which goods they're short of, which road they're taking. Then she slept by your fire and left before dawn to go home to her family.") { food(-3); rumor(null, true); reveal(1) }
        }
        choice("نطلب منها أن تعود وتؤخرهم", "Ask her to go back and slow them down") {
            outcome("حدّقت فيك حصة طويلًا، ثم ضحكت ضحكة قصيرة: «تركتهم لأنهم يلعبون بالغش، وتبيني أرجع ألعبه لك؟». وانصرفت في الليل، وكلامها يرنّ في آذان رجالك.",
                "Hessa stared at you for a long moment, then gave a short laugh. “I left them because they play dirty, and now you want me to go back and play dirty for you?” She walked off into the night, her words ringing in your crew's ears.") { morale(-4) }
        }
        choice("نعطيها زادًا ونرسلها إلى أهلها", "Give her provisions and send her home") {
            outcome("حمّلتموها تمرًا وماءً يكفيان للطريق، ودللتموها على قافلة متجهة إلى بلدها. قالت عند الوداع: «هذي قافلة فيها أصل».",
                "You loaded her with enough dates and water for the journey and pointed her to a caravan heading her way. Parting, she said: “Now that's a caravan with some class.”") { food(-4); water(-4); rep("cameleers", 4); morale(2) }
        }
    },

    event("late_mending_gear", Trigger.CAMP) {
        title("ترقيع العُدّة", "Mending the Gear")
        text("بعد موسم كامل صارت العُدّة كلها تشكو: الحبال مهترئة، والسروج مفتوقة الخياطة، والخروج ممزقة الأطراف، وإحدى القِرب مربوطة بخيط لا يعرف أحد كيف ما زال صامدًا. على ضوء النار [[يقلّب|تقلّب]] {actor} سرجًا مفتوقًا [[ويتنهد|وتتنهد]]: «لو انقطع شي في المرحلة الأخيرة، ترى ما نلحق».",
            "After a full season, all the gear is complaining: frayed ropes, saddles with their stitching coming loose, saddlebags torn at the corners, and one waterskin held together by a thread nobody can explain. By the firelight {actor} turns over a split saddle and sighs. “If something snaps on the last stage, we'll never make it in time.”")
        cond(minDay(95))
        art = "camp"
        choice("نقضي يومًا في الترقيع", "Spend a day mending") {
            outcome("قضيتم يومًا بين الإبر والحبال والجلود، كل واحد يرقّع ما يعرف. وفي المساء بدت العُدّة كأنها اشترت لنفسها موسمًا آخر.",
                "You spent a day among needles, ropes and leather, each person patching what they knew how to. By evening the gear looked as if it had bought itself another season.") { days(1); camelHealth(6); morale(2) }
        }
        choice("نرقّع بالجلود التي نحملها", "Patch it with the leather we're carrying") {
            requires(hasGood("leather", 2))
            outcome("قطعتم من جلود الحمولة رقعًا متينة. نقصت البضاعة قليلًا، وصارت السروج أمتن مما كانت يوم اشتريتموها.",
                "You cut sturdy patches from the leather in your cargo. A little less to sell, and saddles stronger than the day you bought them.") { good("leather", -2); camelHealth(8) }
        }
        choice("نشتري سروجًا من سرّاج عابر", "Buy new saddles from a passing saddler") {
            requires(gold(60), lacksItem("pack_saddles"))
            outcome("كان السرّاج العابر يحمل سروجًا جديدة كأنه كان يعرف. دفعتم، وارتاحت الأسنمة قبل أن ترتاح الجيوب.",
                "The passing saddler happened to be carrying new saddles, as if he'd known. You paid, and the humps found relief before the purse did.") { gold(-60); item("pack_saddles") }
        }
        choice("نتركها حتى السوق الكبير", "Leave it until the Great Market") {
            outcome("قلت إن العُدّة صمدت موسمًا وستصمد أيامًا. ربما. انقطع حبلان في الطريق، وتأوّهت الإبل من السروج المفتوقة.",
                "You said the gear had lasted a season and would last a few more days. Probably. Two ropes snapped on the road, and the camels groaned under the loose saddles.") { camelHealth(-6) }
        }
    },

    event("late_guest_coffee", Trigger.CAMP) {
        title("فنجان الضيف", "A Cup for the Guest")
        text("آخر حفنة من البن في الكيس، وكنتم تنوون تحميصها الليلة لأنفسكم. لكن مع المغرب أقبل على ناركم ثلاثة فرسان غبر الوجوه، أنهكهم الطريق، وسلّموا من بعيد كما يسلّم أهل الأصول. والعرف معروف: الضيف أولًا، ولو كانت آخر حبة. الرفاق ينظرون إلى الكيس، ثم إليك، ثم إلى الكيس.",
            "There's one last handful of coffee in the sack, and you'd meant to roast it tonight for yourselves. But at sunset three dusty riders, worn out by the road, approach your fire and call a greeting from a respectful distance, the way well-bred people do. The custom is clear: the guest comes first, even if it's the last bean. Your crew look at the sack, then at you, then back at the sack.")
        cond(minDay(100))
        art = "night"
        choice("نحمّص البن للضيوف", "Roast the coffee for the guests") {
            outcome("دارت الدلّة على الضيوف ثلاث مرات. وقبل أن يناموا عرفتم أنهم من حرس الدروب، فرسموا لكم على الرمل دروبًا آمنة إلى السوق الكبير.",
                "The pot went round the guests three times. Before they slept you learned they were Road Wardens, and they drew you safe roads to the Great Market in the sand.") { morale(3); rep("road_wardens", 5); reveal(1) }
        }
        choice("نكرمهم بالتمر والماء ونبقي البن", "Treat them to dates and water and keep the coffee") {
            outcome("أكرمتموهم بالتمر والماء البارد، وأبقيتم البن لكم. شكروكم بأدب، ورأيتم في عيونهم أنهم لاحظوا.",
                "You treated them to dates and cool water and kept the coffee for yourselves. They thanked you politely, and you could see in their eyes that they'd noticed.") { food(-2); morale(2) }
        }
        choice("نحمّص من بن الحمولة بسخاء", "Roast generously from the coffee in our cargo") {
            requires(hasGood("coffee", 3))
            outcome("فتحتم كيسًا من البضاعة وحمّصتم بسخاء يكفي الضيوف وأهل الدار. سهرتم حتى الفجر، وغادر الفرسان يقسمون أن قهوتكم أطيب قهوة على الدروب.",
                "You opened a sack from your cargo and roasted generously, enough for guests and hosts alike. You sat up until dawn, and the riders left swearing yours was the best coffee on any road.") { good("coffee", -3); morale(7); rep("road_wardens", 6); reveal(1) }
        }
        choice("نتظاهر بأن البن نفد", "Pretend the coffee's run out") {
            outcome("قلت إن البن نفد منذ أيام. بات الضيوف بلا قهوة، وباتت القافلة بلا وجه. حتى البن الذي حمّصتموه في الصباح كان مُرًّا.",
                "You said the coffee ran out days ago. The guests went without coffee, and the caravan went without face. Even the beans you roasted next morning tasted bitter.") { morale(-5) }
        }
    },

    event("late_hyenas_circle", Trigger.CAMP) {
        title("ضباع حول المخيم", "Hyenas Around the Camp")
        text("بعد منتصف الليل بدأت ضحكات غريبة تدور حول المخيم: ضباع جذبتها رائحة ناقة متعبة، تقترب ثم تبتعد، وعيونها تلمع في ضوء النار. الإبل تشدّ عقلها وتئن، والرفاق يجلسون متلاصقين حول الجمر. [[يقبض|تقبض]] {actor} على عصا غليظة [[ويهمس|وتهمس]]: «ما تخاف إلا من النار... والصوت العالي».",
            "After midnight, strange cackling starts circling the camp: hyenas drawn by the smell of a tired camel, edging closer and backing off, eyes glinting in the firelight. The camels strain at their hobbles and moan, and the crew huddle together around the embers. {actor} grips a heavy stick and whispers: “The only things they fear are fire… and a lot of noise.”")
        cond(minDay(85), camelsAtLeast(2))
        art = "beast"
        choice("نزيد النار ونسهر حتى الفجر", "Build up the fire and sit up until dawn") {
            outcome("أحرقتم حطبًا كثيرًا وشيئًا من العلف، وسهرتم حتى الفجر. لم تقترب الضباع أكثر، ورافقكم النعاس طوال اليوم التالي.",
                "You burned a lot of firewood and some of the fodder, and sat up until dawn. The hyenas came no closer, and drowsiness kept you company all the next day.") { health(-4); camelHealth(-2); food(-2) }
        }
        choice("نقرع القدور ونصيح", "Bang the pots and shout") {
            check(Skill.ANIMALS, 2)
            success("أحدثتم ضجيجًا يوقظ الحجارة، وطمأنتم الإبل بين صيحة وأخرى. هربت الضباع ضاحكة كأن الموسيقى لم تعجبها، وضحكتم أنتم أيضًا.",
                "You made a racket that would wake the rocks, soothing the camels between shouts. The hyenas fled cackling, as if they didn't care for the music, and you had a good laugh too.") { morale(3) }
            failure("أفزع الضجيج إبلكم أكثر مما أفزع الضباع، فقطعت ناقتان عقالهما وركضتا في الظلام. أعدتموهما مع الفجر منهكتين.",
                "The din frightened your camels more than the hyenas; two broke their hobbles and bolted into the dark. You got them back at dawn, exhausted.") { camelHealth(-6) }
        }
        choice("نخرج إليها بالعصي والمشاعل", "Go out after them with sticks and torches") {
            outcome("خرجتم بالمشاعل والعصي إلى الظلام. لم تهرب الضباع كما توقعتم.",
                "You went out into the dark with torches and sticks. The hyenas did not run away as expected.") { encounter("hyenas") }
        }
        choice("نطلق الكلاب عليها", "Set the dogs on them") {
            requires(anyOf(item("saluki"), item("camp_dogs")))
            outcome("انطلقت الكلاب في الظلام بنباح غاضب، فتفرقت الضباع وغابت ضحكاتها خلف التلال.",
                "The dogs shot off into the dark barking furiously, the hyenas scattered, and their cackling faded away behind the hills.") { morale(3) }
        }
    },

    // ============================================================================================ SEA (4)

    event("late_qaffal", Trigger.SEA) {
        title("القفّال", "The Fleet Comes Home")
        text("يمتلئ البحر حولكم بشراع بعد شراع: إنه القفّال، عودة سفن الغوص إلى مرافئها بعد أشهر على المغاصات. على كل سطح غواصون لوّحتهم الشمس، ونهّام يرفع صوته بموّال الرجوع، وعلى الشاطئ البعيد يتصاعد دخان المواقد حيث تنتظر الأسر. ونوخذتكم يبتسم: «اللي يدخل المرفأ مع القفّال، كأنه داخل عرس».",
            "All around you the sea fills with sail after sail: it's the qaffal, the diving fleet coming home after months on the pearl banks. On every deck stand divers burned dark by the sun and a ship's singer raising the song of return, while on the distant shore cooking smoke rises where families wait. Your captain grins. “Whoever comes into port with the qaffal comes in to a wedding.”")
        cond(minDay(100))
        weight = 12.0
        art = "sea"
        choice("ننضم إلى الأسطول حتى المرفأ", "Join the fleet all the way to port") {
            outcome("سار سنبوككم بين السفن كأنه منها، وغنّى بحّارتكم مع النهّامين. دخلتم المرفأ وسط الزغاريد، ورحّب بكم أهل الغوص كأنكم من رجالهم.",
                "Your boat sailed among the fleet as if it belonged, and your sailors sang along with the singers. You entered port to ululations, and the diving families welcomed you like their own crews.") { morale(8); rep("coast_guild", 6) }
        }
        choice("نسابق السفن إلى المرفأ", "Race the ships to port") {
            check(Skill.NAVIGATION, 3)
            success("قصّ نوخذتكم الريح بمهارة فسبقتم نصف الأسطول، وصاح النواخذة إعجابًا. ستُحكى هذه السباقة في المقاهي طويلًا.",
                "Your captain cut the wind like a master and you beat half the fleet in, to shouts of admiration from the other captains. That race will be told in the coffeehouses for a long time.") { morale(6); renown(1) }
            failure("اقتربتم من سفينة أكثر مما يجب، فاشتبكت المجاديف وتعالى الصياح. وصلتم آخر الأسطول، معتذرين.",
                "You came closer to another ship than you should have; oars tangled and voices rose. You arrived last of the fleet, apologising.") { rep("coast_guild", -3); morale(-2) }
        }
        choice("نقايض الماء العذب بسمك طازج", "Trade sweet water for fresh fish") {
            requires(waterAtLeast(15))
            outcome("شرب الغواصون ماء المغاصات المالح أشهرًا، فتهافتوا على مائكم العذب، وملؤوا سلالكم بسمك صيد في الصباح.",
                "The divers had been drinking brackish water on the banks for months; they fell on your sweet water and filled your baskets with fish caught that morning.") { water(-6); food(8); rep("coast_guild", 2) }
        }
        choice("نحيّي الأسطول ونمضي", "Salute the fleet and sail on") {
            outcome("رفعتم أيديكم بالتحية، فردّت السفن بقرع الطبول. ثم مضى كلٌّ إلى حاله، والبحر يتسع للجميع.",
                "You raised your hands in salute and the ships answered with drums. Then everyone went their way; the sea has room for all.") { morale(2) }
        }
    },

    event("late_last_dive", Trigger.SEA) {
        title("الغوصة الأخيرة", "The Last Dive")
        text("قارب غوص صغير راسٍ قرب طريقكم، ونوخذته العجوز يلوّح طالبًا الحديث. «بقي في الموسم غوصة وحدة، وهالمغاص ما لمسه أحد هالسنة. بس الماء خلص والزاد خلص». يشير إلى غواصيه النحيلين: «عطونا ماء وتمر لأسبوع، ولكم حصة من اللي يطلع. وإن ما طلع شي... فهذا حظ البحر».",
            "A small diving boat lies at anchor near your course, and its elderly captain waves you over for a word. “There's one dive left in the season, and this bank hasn't been touched all year. But our water's finished and so are our provisions.” He points at his lean divers. “Give us water and dates for a week, and you'll have a share of whatever comes up. And if nothing does… well, that's the sea's luck.”")
        cond(minDay(90))
        art = "sea"
        choice("نعطيهم الماء والزاد", "Give them water and provisions") {
            requires(waterAtLeast(12), foodAtLeast(12))
            outcome("رفع النوخذة يده بالشكر، وكتب اسم قافلتكم على لوح الحصص بالفحم. «إذا طلع شي، يوصلكم حقكم ولو في آخر الدنيا».",
                "The captain raised a hand in thanks and chalked your caravan's name on his share board. “If anything comes up, your due will find you — even at the ends of the earth.”") {
                water(-8); food(-8); flag("late_staked_divers"); chain("chain_late_divers_share", 5)
            }
        }
        choice("نشتري محاراتهم المغلقة", "Buy their unopened oysters") {
            requires(gold(60))
            check(Skill.LORE, 3)
            success("اخترتم المحارات بعين خبيرة: الثقيلة، الخشنة، الصامتة. وفي الثالثة كانت دانة بيضاء صغيرة تبتسم لكم.",
                "You picked the oysters with an expert eye: heavy, rough, quiet ones. The third held a small white pearl, smiling up at you.") { gold(-60); good("pearls", 1) }
            failure("فتحتم المحارات واحدة بعد أخرى فلم تجدوا إلا لحمًا طريًا. عشاء فاخر بثمن لؤلؤة.",
                "You opened oyster after oyster and found nothing but soft flesh. A luxurious supper at the price of a pearl.") { gold(-60); food(5) }
        }
        choice("نتمنى لهم بحرًا طيبًا ونمضي", "Wish them good seas and sail on") {
            outcome("تمنيتم لهم موجًا هادئًا ومحارًا سخيًا، ومضيتم. لوّح الغواصون حتى صاروا نقاطًا على الماء.",
                "You wished them calm waves and generous oysters, and sailed on. The divers waved until they were specks on the water.") { }
        }
    },

    event("late_tawwash", Trigger.SEA) {
        title("قارب الطوّاش", "The Pearl Buyer's Boat")
        text("قارب صغير بشراع أحمر يقترب، وفي مؤخرته يجلس طوّاش وقور أمامه صندوق من خشب الساج ومناخل نحاسية وموازين دقيقة. يطوف على السفن في آخر الموسم يشتري ويبيع قبل أن يعود إلى البر للشتاء. يفرد على كفّه قماشة حمراء، ويضع فوقها دانة تلمع كالقمر: «آخر طوفة لي هالموسم، والسعر سعر آخر الموسم».",
            "A small boat with a red sail draws near, and in its stern sits a dignified pearl buyer behind a teak chest, brass sieves and delicate scales. At the end of the season he makes the rounds of the ships, buying and selling before heading ashore for the winter. He spreads a red cloth on his palm and sets on it a pearl that glows like the moon. “My last round of the season — and an end-of-season price.”")
        cond(minDay(95))
        art = "sea"
        choice("نشتري الدانة", "Buy the pearl") {
            requires(gold(110))
            outcome("وزن الطوّاش الدانة أمامك وغربلها بمناخله، ثم لفّها في القماشة الحمراء. أرخص من سعر المدن بكثير، وأجمل.",
                "The pearl buyer weighed it before your eyes, graded it through his sieves, then wrapped it in the red cloth. Much cheaper than city prices — and lovelier.") { gold(-110); good("pearls", 1) }
        }
        choice("نبيعه من لؤلئنا", "Sell him one of our pearls") {
            requires(hasGood("pearls", 1))
            outcome("فحص الطوّاش لؤلؤكم بعين لا تخطئ، ثم دفع بسعر لا يدفعه إلا من يريد أن يملأ صندوقه قبل الشتاء.",
                "The pearl buyer examined your pearls with an unerring eye, then paid a price only a man wanting to fill his chest before winter would pay.") { good("pearls", -1); gold(165) }
        }
        choice("نطلب منه أن يعلّمنا قراءة اللؤلؤ", "Ask him to teach us to read pearls") {
            outcome("ضحك الطوّاش، ثم أمضى ساعة يشرح مقابل عشرين دينارًا: اللون، والاستدارة، و«الماء» الذي يسكن داخل الدانة. [[خرج|خرجت]] {actor} من الدرس بعين جديدة.",
                "The pearl buyer laughed, then spent an hour explaining, for twenty dinars: colour, roundness, and the “water” that lives inside a pearl. {actor} came out of the lesson with new eyes.") { gold(-20); actorSkill(Skill.TRADE, 1) }
        }
        choice("نحييه ونمضي", "Greet him and sail on") {
            outcome("لوّح الطوّاش وأدار شراعه نحو سفينة أخرى. للبحر تجّاره، وللبر تجّاره.",
                "The pearl buyer waved and turned his sail towards another ship. The sea has its traders; so does the land.") { }
        }
    },

    event("late_rival_dhow", Trigger.SEA) {
        title("سنبوك المنافس", "The Rival's Dhow")
        text("على الخط نفسه من البحر يشقّ سنبوك آخر الموج بسرعة، وعلى صاريه راية قافلة {rival}. رجالهم يلوّحون ساخرين من الحافة، ونوخذتهم يصيح بشيء تحمله الريح بعيدًا قبل أن يصل. ونوخذتكم يشمّر عن ساعديه وينظر إليك نظرة من ينتظر الإذن: «الريح معنا... لو تبي».",
            "On the same line across the sea, another dhow is cutting through the waves at speed, flying the banner of {rival}'s caravan from its mast. Their people wave mockingly from the rail, and their captain shouts something the wind carries off before it arrives. Your captain rolls up his sleeves and gives you the look of a man waiting for permission. “The wind's on our side… if you want it.”")
        cond(minDay(85), rivalNear())
        weight = 12.0
        art = "sea"
        choice("نسابقهم!", "Race them!") {
            check(Skill.NAVIGATION, 3)
            success("مال سنبوككم مع الريح حتى لامست حافته الماء، ومرّ بجانبهم قريبًا بما يكفي لترى وجه وكيلهم يتغيّر. صاح بحّارتكم حتى بُحّت أصواتهم.",
                "Your dhow heeled with the wind until the rail kissed the water, and swept past them close enough to watch their steward's face change. Your sailors cheered themselves hoarse.") { morale(8); renown(1) }
            failure("انشقّ طرف الشراع في هبّة قوية، فتباطأتم وهم يبتعدون ضاحكين. أمضى البحّارة المساء في الخياطة، ودفعتم ثمن القماش.",
                "A corner of the sail split in a hard gust, and you slowed while they pulled away laughing. The sailors spent the evening sewing, and you paid for the canvas.") { morale(-4); gold(-20) }
        }
        choice("نتركهم يسبقون ونوفّر الشراع", "Let them go ahead and spare the sail") {
            outcome("أبحرتم على مهل والريح في ظهوركم، واستراح البحّارة. لن تسبقوهم في البحر، لكن البحر ليس آخر الطريق.",
                "You sailed at an easy pace with the wind behind you, and the crew got some rest. You won't beat them at sea — but the sea isn't the end of the road.") { health(4); morale(-2) }
        }
        choice("نرفع راية ودّ ونتبادل الأخبار", "Raise a friendly flag and swap news") {
            check(Skill.TRADE, 2)
            success("اقترب السنبوكان، وتبادل النواخذة الأخبار بالصياح. عرفتم منهم أسعار المرفأ القادم، وعرفوا منكم... أقل من ذلك بكثير.",
                "The two dhows drew close and the captains swapped news at a shout. You learned the next port's prices from them; they learned considerably less from you.") { rumor(GoodCategory.SEA, true) }
            failure("ردّوا على رايتكم بإشارة لا تليق، وضحك بحّارتكم بحرج. يبدو أن الودّ من طرف واحد.",
                "They answered your flag with a rude gesture, and your sailors laughed awkwardly. The goodwill, it seems, runs one way.") { morale(-2) }
        }
        choice("نسلك القناة الداخلية", "Take the inner channel") {
            requires(rep("coast_guild", 15))
            outcome("أشار نوخذتكم إلى قناة بين الشعاب لا يعرفها إلا أهل الطوائف. وحين خرجتم منها كان سنبوكهم خلفكم، وأشرعتهم متدلّية من الدهشة.",
                "Your captain pointed to a channel between the reefs that only guild folk know. When you came out, their dhow was behind you, sails sagging with astonishment.") { morale(7) }
        }
    },

    // ============================================================================================ CHAIN (6)

    event("chain_late_saboteur_caught", Trigger.CHAIN) {
        title("الساهر واللص", "Caught in the Act")
        text("في الليلة الثانية لمح الحارس ظلًا يتسلل بين الأحمال، وسكينًا تلمع فوق حبال القِرب. انقضّ عليه الرجال، فإذا هو فتى نحيل يرتجف، وفي حزامه خمسة دنانير جديدة. بعد صمت قصير انهار واعترف: وكيل قافلة {rival} دفع له ليقطع الأحزمة ثم القِرب. «أقسم ما كنت أبي أضر أحد... كنت أبي آكل».",
            "On the second night, the watch spots a shadow slipping between the packs and a knife glinting above the waterskin ropes. The crew pounce — and find a skinny, trembling youth with five new dinars in his belt. After a short silence he crumbles and confesses: {rival}'s steward paid him to cut the girths, then the skins. “I swear I didn't want to hurt anyone… I just wanted to eat.”")
        cond(minDay(70))
        art = "night"
        choice("نأخذه شاهدًا إلى الأمناء", "Keep him as a witness for the Wardens") {
            outcome("أطعمتم الفتى ووعدتموه بالأمان إن قال الحق أمام الأمناء. أومأ، وللمرة الأولى نام دون أن يرتجف.",
                "You fed the youth and promised him safety if he told the truth before the Wardens. He nodded, and for the first time slept without shaking.") {
                food(-2); flag("late_saboteur_witness"); chain("chain_late_sabotage_hearing", 4)
            }
        }
        choice("نطلقه مع زاد ونصيحة", "Let him go with provisions and some advice") {
            outcome("أعطيتموه زادًا ودينارين وقلتم: «لا تبع يدك لمن يشتري الأذى». بكى الفتى ومضى، وقبل أن يغيب أخبركم بالدرب الذي تسلكه قافلة {rival}.",
                "You gave him provisions and two dinars and said: “Never sell your hands to someone buying mischief.” The youth wept and went, but before he vanished he told you which road {rival}'s caravan is taking.") { food(-3); gold(-2); reveal(1); morale(3); rep("cameleers", 3) }
        }
        choice("نرسله إلى وكيلهم برسالة", "Send him back to their steward with a message") {
            outcome("كتبتم: «عرفنا كل شيء. الدرب طويل، والسمعة أطول منه». قيل إن الوكيل قرأها مرتين، ولم ينم تلك الليلة.",
                "You wrote: “We know everything. The road is long, and a reputation is longer.” They say the steward read it twice and didn't sleep that night.") { morale(5); counter("rival_feud", 1) }
        }
        choice("نستعمله طُعمًا لمن أرسله", "Use him as bait for whoever sent him") {
            outcome("أرسلتم الفتى يقول لهم إن المهمة تمت، وانتظرتم في الظلام. جاء ثلاثة من رجال {rival} ليتأكدوا بأنفسهم، فوجدوكم في انتظارهم.",
                "You sent the youth back to say the job was done, and waited in the dark. Three of {rival}'s heavies came to check for themselves — and found you waiting for them.") { encounter("rival_thugs") }
        }
    },

    event("chain_late_sabotage_hearing", Trigger.CHAIN) {
        title("مجلس المبعوث", "Before the Wardens' Envoy")
        text("لحق بكم مبعوث من أمناء السوق الكبير على هجين أبيض، فالأمناء لا يحبون أن يُلعب بالغش في سباق الميثاق. نصب خيمة صغيرة وجلس يسمع: الفتى يروي حكايته بصوت مرتجف والحزام المقطوع أمامه، ووكيل قافلة {rival}، وقد استُدعي، يتصبّب عرقًا ويقسم أنه لا يعرف الفتى. ثم يلتفت المبعوث إليك: «الحق معك على ما يبدو. وش تطلب؟»",
            "An envoy of the Wardens of the Great Market catches up with you on a white racing camel — the Wardens don't like cheating in the race for their charter. He pitches a small tent and sits to hear the case: the youth tells his story in a shaky voice with the cut girth before him, while {rival}'s steward, summoned for the occasion, sweats and swears he's never seen the boy. Then the envoy turns to you. “It seems right is on your side. What do you ask?”")
        cond(minDay(70))
        art = "town"
        choice("نطلب تعويضًا كاملًا", "Demand full compensation") {
            check(Skill.TRADE, 3)
            success("عددت الأحزمة والأيام والقِرب والقلق، فحكم المبعوث بتعويض سخي يدفعه الوكيل في الحال. ودفع وهو ينظر إلى الأرض.",
                "You totted up the girths, the days, the skins and the worry, and the envoy ruled generous compensation, payable on the spot. The steward paid with his eyes on the ground.") { gold(150); rep("great_market", 5) }
            failure("بالغت في الطلب حتى عبس المبعوث، فحكم بتعويض صغير ونصيحة لك بأن «الطمع يفسد الحق».",
                "You overreached until the envoy frowned; he awarded a small sum and a word of advice: “Greed spoils a just claim.”") { gold(40); rep("great_market", -2) }
        }
        choice("نطلب أن تُفتّش قافلتهم عند البوابة", "Ask that their caravan be searched at the gate") {
            outcome("كتب المبعوث أمرًا بأن تُفتّش قافلة {rival} حملًا حملًا عند بوابة السوق الكبير. تفتيش كهذا يأكل يومين على الأقل، وسمعة لا تُستعاد بسهولة.",
                "The envoy wrote an order that {rival}'s caravan be searched load by load at the gates of the Great Market. A search like that eats two days at least — and a reputation that won't easily recover.") { rep("great_market", 4); renown(2); morale(6) }
        }
        choice("نعفو ونطلب عملًا شريفًا للفتى", "Forgive, and ask only honest work for the boy") {
            outcome("قلت إنك لا تريد شيئًا إلا أن يُعطى الفتى عملًا شريفًا. ابتسم المبعوث لأول مرة، وأخذ الفتى إلى خدمة الأمناء. وسمع السوق كله بالحكاية.",
                "You said you wanted nothing except honest work for the boy. The envoy smiled for the first time and took the youth into the Wardens' service. The whole market heard the story.") { rep("great_market", 10); renown(3); morale(4) }
        }
    },

    event("chain_late_rival_repays", Trigger.CHAIN) {
        title("دين السبخة", "The Salt-Flat Debt")
        text("فارس من قافلة {rival} يلحق بكم، وعلى وجهه ابتسامة لم تتوقعوها. يترجّل ويسلّم: «الوكيل يقول: معروف السبخة ما ينسى، وما نحب نكون مدينين لأحد في آخر الموسم». ثم يفتح خُرجًا فيه صرّة ورسالة مطوية: في الرسالة علوم عن بئر عذبة لا تعرفها إلا قافلتهم، وأسعار سوق مرّوا به قبل يومين.",
            "A rider from {rival}'s caravan catches up with you, wearing a smile you didn't expect. He dismounts and greets you. “The steward says: what you did at the salt flat isn't forgotten, and we don't like owing anyone at the end of the season.” He opens a saddlebag holding a purse and a folded letter: news of a sweet well only their caravan knows, and the prices at a market they passed two days ago.")
        cond(minDay(70))
        art = "road"
        choice("نأخذ الصرّة", "Take the purse") {
            outcome("عدّ الفارس الدنانير في يدك وقال: «حسابنا صافي الحين». ثم ابتسم: «وفي السوق الكبير، كل واحد لحاله».",
                "The rider counted the coins into your hand. “Our account's settled now.” Then he grinned. “At the Great Market, it's every caravan for itself.”") { gold(90) }
        }
        choice("نأخذ الرسالة", "Take the letter") {
            outcome("في الرسالة رسم دقيق للبئر وسطر بأسعار السوق. معلومة من خصم... أثمن من أي صرّة.",
                "The letter held a careful sketch of the well and a line of market prices. Information from a rival — worth more than any purse.") { reveal(2); rumor(null, true) }
        }
        choice("نردّهما: المعروف لا يُباع", "Send both back: kindness isn't for sale") {
            outcome("أعدت الصرّة والرسالة مع الفارس: «قل للوكيل: بين أهل الدرب ما فيه حساب». عاد الفارس مبهورًا، وسيعرف كل جمّال على الدروب بما قلت.",
                "You sent purse and letter back with the rider. “Tell the steward: between people of the road there are no accounts.” The rider rode off dazzled, and every cameleer on the roads will soon know what you said.") { rep("cameleers", 8); renown(2); morale(4) }
        }
    },

    event("chain_late_lender_favour", Trigger.CHAIN) {
        title("كلمة من لولوة", "A Word from Lulwa")
        text("وصل رسول يحمل رسالة بختم لولوة، مموّلة القوافل: «جاني وكيل قافلة {rival} يبي يشتري سند دينك مني، يحسب يقدر يضغط عليك قبل السوق الكبير. رفضت؛ أنا ما أبيع ناس أثق فيهم». وتحت التوقيع سطر آخر: «بس عندي طلب صغير مقابل هالثقة، إذا ما يضرك».",
            "A messenger arrives with a letter bearing the seal of Lulwa the caravan financier. “{rival}'s steward came to me wanting to buy your debt note, thinking he could squeeze you with it before the Great Market. I refused; I don't sell people I trust.” Beneath the signature, one more line: “I do have a small request in return for that trust, if it's no trouble.”")
        cond(minDay(70))
        art = "market"
        choice("نلبّي طلبها", "Grant her request") {
            outcome("أرفقت لولوة بالرسالة شروط عقد صغير لوجيه من معارفها، مكتوبة بخطها المرتب. «الأمانة تجيب الأمانة»، كتبت في آخرها.",
                "Lulwa had enclosed the terms of a small contract for a notable she knows, in her tidy hand. “Trust brings trust,” she wrote at the end.") { offerContract("fetch_luxury"); rep("money_changers", 4) }
        }
        choice("نرسل لها هدية من الطيب", "Send her a gift of perfume") {
            requires(hasCategory(GoodCategory.AROMATIC, 2))
            outcome("أرسلتم مع الرسول شيئًا من أطيب ما تحملون. وجاء الرد بعد أيام: «اسمك عندي في الصفحة الأولى».",
                "You sent back some of the finest aromatics you carry. Her reply came days later: “Your name is on the first page of my ledger.”") { goodCat(GoodCategory.AROMATIC, -2); rep("money_changers", 8) }
        }
        choice("نكتب لها شكرًا من القلب", "Write her heartfelt thanks") {
            outcome("كتبت لها رسالة طويلة صادقة. سيعرف بيت الصرف كله أن لولوة لم تخطئ فيك.",
                "You wrote her a long, sincere letter. The whole House of Exchange will know Lulwa wasn't wrong about you.") { rep("money_changers", 3); morale(3) }
        }
        choice("نسدد جزءًا من الدين عرفانًا", "Repay part of the debt early as thanks") {
            requires(gold(100), debtAtLeast(100))
            outcome("أرسلتم مع الرسول مئة دينار من الدين قبل موعدها. كتبت لولوة: «اللي يسدّد قبل الموعد، دفتري مفتوح له دايم».",
                "You sent a hundred dinars of the debt back with the messenger, ahead of time. Lulwa wrote: “Whoever pays early will always find my ledger open.”") { gold(-100); debt(-100); rep("money_changers", 6) }
        }
    },

    event("chain_late_news_from_home", Trigger.CHAIN) {
        title("جواب من الديرة", "An Answer from Home")
        text("راكب على حمار يسأل عن {actor} عند النار، ويُخرج رسالة ثانية بخط مختلف هذه المرة، خط صغير مرتب. [[يقرؤها|تقرؤها]] {actor} [[فيضحك|فتضحك]] ثم [[يبكي|تبكي]] ثم [[يضحك|تضحك]] من جديد: الأم تعافت وقامت تخبز بنفسها، والبيت كله يسلّم على القافلة. وفي طرف الرسالة رسم صغير لنخلة، وتحتها كلمة واحدة: «ننتظرك».",
            "A rider on a donkey asks for {actor} by the fire and hands over a second letter, in a different hand this time — small and neat. {actor} reads it and laughs, then cries, then laughs again: [[his|her]] mother has recovered and is up baking bread herself, and the whole household sends greetings to the caravan. In the corner of the letter is a little drawing of a palm tree, and beneath it a single word: “Waiting.”")
        cond(minDay(70))
        art = "camp"
        choice("نحتفل الليلة", "Celebrate tonight") {
            outcome("فاحت القهوة ودارت التمور، ورقص الرفاق حول النار كأن الأم أمهم جميعًا. نامت القافلة سعيدة لأول مرة منذ أيام.",
                "The coffee flowed and the dates went round, and the crew danced around the fire as if she were everyone's mother. The caravan went to sleep happy for the first time in days.") { food(-2); morale(10); actorMorale(10) }
        }
        choice("نرد بهدية من بضاعتنا", "Send a gift back from our cargo") {
            requires(cargoAtLeast(3))
            outcome("اخترتم من الحمولة هدية تليق بأم تعافت، [[ولفّها|ولفّتها]] {actor} بيدين ترتجفان فرحًا.",
                "You picked a gift from the cargo fit for a mother on the mend, and {actor} wrapped it with hands shaking with joy.") { loseCargoPct(3); actorMorale(15); morale(4) }
        }
        choice("[[يعود|تعود]] {actor} إلى العمل بهمة مضاعفة", "{actor} gets back to work with double the energy") {
            outcome("لم [[ينتظر|تنتظر]] {actor} الصباح؛ [[قام|قامت]] [[يرتّب|ترتّب]] الأحمال [[ويشدّ|وتشدّ]] الحبال [[ويغني|وتغني]]. قال أحدهم: «لو تجي رسالة مثلها كل يوم، نوصل السوق بكرة».",
                "{actor} didn't wait for morning, but got up to straighten the loads and tighten the ropes, singing all the while. Someone said: “If a letter like that came every day, we'd reach the market tomorrow.”") { actorSkill(Skill.PROVISION, 1); camelHealth(4); morale(3) }
        }
    },

    event("chain_late_divers_share", Trigger.CHAIN) {
        title("حصة الغوصة", "The Divers' Share")
        text("يصل إليكم صبي من أبناء الغوص يلهث، وفي يده صرّة صغيرة مربوطة بخيط أحمر: «النوخذة يسلّم عليكم ويقول: البحر كان كريم في الغوصة الأخيرة، وهذي حصتكم مثل ما وعدنا». يفتح الصرّة على كفّه فتلمع فيها دانات صغيرة، ثم يضيف: «ويقول: لو تبون، يبيعكم الدانة الكبيرة اللي طلعت بسعر الأصحاب».",
            "A diver's boy reaches you, out of breath, holding a little pouch tied with red thread. “The captain sends his greetings and says: the sea was generous on the last dive, and here's your share, as promised.” He opens the pouch on his palm and small pearls gleam inside. “And he says, if you want it, he'll sell you the big pearl that came up — at a friend's price.”")
        cond(minDay(70))
        art = "coast"
        choice("نأخذ حصتنا ونشكره", "Take our share with thanks") {
            outcome("أخذتم الدانات وأعطيتم الصبي حلوى ودينارًا. البحر يردّ الجميل لمن يسقي أهله.",
                "You took the pearls and gave the boy sweets and a dinar. The sea repays those who give its people water.") { good("pearls", 1); gold(-1); rep("coast_guild", 4) }
        }
        choice("نشتري الدانة الكبيرة أيضًا", "Buy the big pearl too") {
            requires(gold(120))
            outcome("دانة بحجم حبة الحمص، بيضاء كالحليب، بسعر يعرف النوخذة أنه أقل من قيمتها. تضاعفت حصتكم، وصار لكم في الطوائف أصدقاء.",
                "A pearl the size of a chickpea, milk-white, at a price the captain knew was less than it was worth. Your share has doubled, and you've made friends in the guild.") { gold(-120); good("pearls", 2); rep("coast_guild", 6) }
        }
        choice("نهدي حصتنا لأسر الغواصين", "Give our share to the divers' families") {
            outcome("أعدت الصرّة إلى الصبي: «للبيوت اللي تنتظر رجالها». ركض الصبي بها كالريح، وستعرف المرافئ كلها بهذا قبل أن تصلوها.",
                "You handed the pouch back to the boy. “For the homes waiting on their divers.” He ran off like the wind, and every port will know of it before you get there.") { rep("coast_guild", 10); renown(2); morale(3) }
        }
    },
)
