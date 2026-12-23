package qafila.content.events

import qafila.content.EventDef
import qafila.dsl.*
import qafila.model.*

/**
 * Lands workstream: highland (MOUNTAIN), pearling coast (COAST), green valleys (WADI) and meadows (STEPPE)
 * travel events, ruins exploration events, and their CHAIN follow-ups.
 *
 * Storylines (flag + chain):
 *  - Terrace wall: land_terrace_wall -> chain_land_terrace_harvest
 *  - The diver's lost pearl: land_lost_pearl -> chain_land_pearl_returns
 *  - The pointing inscription: ruin_pointing_inscription -> chain_land_star_wall -> chain_land_scribes_verdict
 *  - The lame mare: land_lame_mare -> chain_land_mare_owner
 *  - Noura's dig: ruin_scholar_dig -> chain_land_dig_report
 */
val LANDS_EVENTS: List<EventDef> = listOf(

    // ───────────────────────────── MOUNTAIN (terraced highlands) ─────────────────────────────

    event("land_switchbacks", Trigger.TRAVEL) {
        title("منعطفات الجبل", "The Switchbacks")
        text("يلتوي الدرب على كتف الجبل في منعطفات ضيقة كأنها خيط أسقطته جدّة مستعجلة. الهاوية على يمينك، والوادي تحتها أزرق من البُعد. الإبل المحمّلة تتردد عند كل منعطف، وواحدة منها بركت ورفضت أن تخطو. راعٍ صغير يتفرّج من فوق صخرة ويقول: «أنا أعرف الدرب، بس الدلالة لها حق!»",
            "The path coils up the mountain's shoulder in hairpin turns, like thread dropped by a grandmother in a hurry. The drop is on your right, and the valley below is blue with distance. The laden camels balk at every bend, and one has knelt and flatly refused to move. A small shepherd boy watches from a boulder: “I know the way — but knowing costs!”")
        cond(biome(Biome.MOUNTAIN))
        art = "mountain"
        choice("ننزل الأحمال وننقلها على دفعات", "Unload and carry the packs up in relays") {
            outcome("عمل بطيء ومتعب لكنه آمن. مع المغيب كانت الأحمال والإبل كلها على السفح، ولم يضطر أحد للنظر إلى الأسفل مرتين.",
                "Slow, sweaty and safe. By dusk every bale and every camel stood on the ridge, and nobody had to look down twice.") { days(1); camelHealth(4); morale(-3) }
        }
        choice("نستأجر الراعي الصغير", "Hire the shepherd boy") {
            requires(gold(15))
            outcome("سمّى كل صخرة باسمها كأنها من أقاربه، وصعد بكم في ساعة، ثم حاول رفع أجرته عند القمة. وسيسمع أهله عنكم خيرًا.",
                "He named every rock as if it were a cousin, had you on the ridge within the hour, then tried to renegotiate at the top. His clan will hear well of you.") { gold(-15); rep("highland_clans", 3) }
        }
        choice("نحثّ الإبل على المضي", "Coax the camels on") {
            check(Skill.ANIMALS, 3)
            success("كلمات ناعمة، وخطام ثابت، وحفنة تمر. نهضت الناقة البارِكة بأنين احتجاج، وقادت البقية إلى الأعلى.",
                "Soft words, a firm halter and a handful of dates. The kneeling camel rose with a groan of protest and led the rest uphill.") { morale(3) }
            failure("ترنّحت الناقة وانقطع حزام، فتدحرجت رِزمة إلى أسفل المنحدر. استعدتم أغلبها، ولم تستعيدوا شيئًا من هيبتكم.",
                "The camel lurched, a strap snapped, and a bundle went tumbling down the slope. You recovered most of it, and none of your dignity.") { loseCargoPct(8); camelHealth(-6) }
        }
        choice("دع جمّال القافلة يمسك الخطام", "Let your cameleer take the lead rope") {
            requires(role(Role.CAMELEER))
            outcome("دندن بحداء قديم ومشى إلى الخلف صاعدًا المنعطفات وعينه على الناقة الأولى. تبعته الإبل كلها كما يتبع الأطفال بائع الحلوى.",
                "He hummed an old driving song and walked backwards up the switchbacks, eyes on the lead camel. The whole string followed him like children after a sweet-seller.") { morale(4); camelHealth(3) }
        }
    },

    event("land_rockfall", Trigger.TRAVEL) {
        title("الجبل يتكلم", "The Mountain Speaks")
        text("دوّى فوقكم صوت كالرعد، ثم تدحرجت الصخور على الدرب أمامكم فطمرت نصفه بالحجارة والغبار. لم يُصب أحد، لكن الإبل ترتجف، وحصيات صغيرة ما زالت تتساقط من الجرف. من خلف الردم يصيح حطّاب: «ابعدوا عن الجرف يا جماعة، الجبل ما خلّص كلامه!»",
            "A roar like thunder rolls overhead, and rocks come bounding onto the path ahead, half-burying it in stone and dust. No one is hurt, but the camels are trembling and pebbles still trickle from the cliff. From beyond the rubble a woodcutter shouts: “Get clear of that cliff, friends — the mountain hasn't finished talking!”")
        cond(biome(Biome.MOUNTAIN))
        art = "mountain"
        choice("نزيح الحجارة بأيدينا", "Clear the rubble by hand") {
            outcome("استغرق الأمر النهار كله وكل الأيدي. شارككم الحطّاب، ومع الغروب انفتح الدرب من جديد، لكم ولمن يأتي بعدكم.",
                "It took the whole day and every pair of hands. The woodcutter pitched in, and by sunset the road was open again — for you and for whoever comes next.") { days(1); morale(-2); rep("highland_clans", 4) }
        }
        choice("نلتفّ من درب الرعاة", "Detour along the goatherds' trail") {
            check(Skill.NAVIGATION, 3)
            success("كان درب الماعز ضيقًا لكنه متين، ومن أعلاه لمحتم قريتين لم تريا اسميهما على أي خريطة.",
                "The goat trail was narrow but sound, and from its crest you spotted two hamlets that appear on nobody's map.") { reveal(2) }
            failure("تاه الدرب ثم عاد على نفسه ثم تاه من جديد. خسرتم يومًا وشيئًا من الصبر.",
                "The trail wandered, doubled back, and wandered again. You lost a day and a good deal of patience.") { days(1); water(-4) }
        }
        choice("نعبر فوق الردم الآن", "Scramble over the rubble now") {
            check(Skill.ANIMALS, 4)
            success("انتقت الإبل مواضع أخفافها كأنها ماعز متنكّرة. عبرتم قبل أن يهدأ الغبار.",
                "The camels picked their footing like goats in disguise. You were across before the dust had settled.") { morale(3) }
            failure("تحرّك حجر تحت خُفّ. تماسكت الناقة، لكن حجرًا أصاب ساق {actor} أثناء سحبها.",
                "A stone shifted under a hoof. The camel recovered, but {actor} took a rock to the shin hauling her clear.") { injure(2); camelHealth(-8) }
        }
    },

    event("land_coffee_terraces", Trigger.TRAVEL) {
        title("مدرّجات البن", "The Coffee Terraces")
        text("تتدرّج المزارع على الجبل كسلّم بناه عمالقة صبورون، وتحت ظلال الأشجار شجيرات البن مثقلة بالحبّات الحمراء. على السطوح تفرش النساء الثمار لتجف تحت الشمس، والرائحة حلوة كالزبيب. مزارع عجوز يلوّح لك بفنجان قِشر: «تعال يا طويل العمر، ذُق قبل لا تشتري، والذوق ما عليه حساب!»",
            "Terraces climb the mountain like a staircase built by patient giants, and in the shade of tall trees the coffee bushes sag with red cherries. On the rooftops women spread the fruit to dry, and the air smells sweet as raisins. An old farmer waves a cup of qishr at you: “Come, honoured guest — taste before you buy. Tasting is free!”")
        cond(biome(Biome.MOUNTAIN))
        art = "mountain"
        choice("نشتري البن من باب المزرعة", "Buy coffee at the farm gate") {
            requires(gold(50))
            outcome("بلا وسطاء ولا مكوس، مجرد مصافحة وأربعة أكياس من البن ما زالت دافئة من شمس السطح.",
                "No middlemen, no market tax — just a handshake and four sacks of beans still warm from the rooftop sun.") { gold(-50); good("coffee", 4) }
        }
        choice("نساعدهم في القطاف يومًا", "Help with the picking for a day") {
            outcome("تعلّم رجالك قطف الحبّات الحمراء وحدها… في أغلب الأحيان. شكرًا لكم ملأت الأسرة كيسين، وبعثت في الوادي خبرًا أنكم ناس طيبون.",
                "Your crew learned to pick only the reddest cherries — mostly. In thanks the family filled two sacks for you and sent word up the valley that you were good people.") { days(1); good("coffee", 2); rep("highland_clans", 5) }
        }
        choice("نساومه على آخر المحصول", "Haggle for the tail of the harvest") {
            requires(gold(80))
            check(Skill.TRADE, 3)
            success("مدحت البن والمدرّجات وجدّ المزارع، فخرجت بسبعة أكياس بثمن خمسة.",
                "You praised the beans, the terraces and the farmer's grandfather, and walked off with seven sacks for the price of five.") { gold(-80); good("coffee", 7) }
            failure("ابتسم الشيخ ولم يتزحزح شبرًا. دفعت الثمن كاملًا، فصبّ لك فنجانًا آخر شفقةً عليك.",
                "The old man smiled and didn't budge an inch. You paid full price, and he poured you another cup out of pity.") { gold(-80); good("coffee", 5) }
        }
        choice("نشرب القِشر ونمضي", "Drink the qishr and move on") {
            outcome("قهوة القِشر بالزنجبيل، لاذعة ولطيفة. مشت القافلة بقية اليوم بخطى أخف.",
                "Spiced husk coffee, ginger-sharp and gentle. The caravan walked lighter for the rest of the day.") { morale(4) }
        }
    },

    event("land_rose_harvest", Trigger.TRAVEL) {
        title("موسم الورد", "The Rose Harvest")
        text("قبيل الفجر تكتسي المدرّجات بالوردي. نساء وأطفال يقطفون الورد في سلال الخوص، يسابقون الشمس قبل أن تشرب عطره. في بيت حجري عند الطريق تغلي قدور النحاس، ويقطر ماء الورد من أنابيبها قطرة قطرة. صاحبة المعمل تمسح جبينها: «السلال كثيرة والحمير قليلة، وش رايكم تعينونا؟»",
            "Just before dawn the terraces blush pink. Women and children pick roses into palm-leaf baskets, racing the sun before it drinks the scent away. In a stone house by the road copper stills are bubbling, and rosewater drips from their pipes one patient drop at a time. The still-mistress wipes her brow: “Too many baskets, too few donkeys. Fancy lending a hand?”")
        cond(biome(Biome.MOUNTAIN), season(SeasonPhase.WINTER, SeasonPhase.SPRING))
        art = "mountain"
        choice("نحمل سلال الورد على إبلنا", "Lend your camels to carry the baskets") {
            outcome("لم تفُح إبلك بهذا الطيب قط. مع الظهر امتلأت القدور، وأعطتك صاحبة المعمل قارورتين مختومتين شكرًا.",
                "Your camels have never smelled so good. By noon the stills were full, and the still-mistress pressed two corked flasks into your hands.") { days(1); good("rosewater", 2); rep("highland_clans", 5) }
        }
        choice("نشتري ماء الورد الطازج", "Buy fresh rosewater") {
            requires(gold(70))
            outcome("ماء ورد من التقطيرة الأولى، من النوع الذي يتهامس عنه العطّارون. لفّت كل قارورة بقماش كأنها مولود.",
                "First-distillation rosewater, the kind perfumers whisper about. She swaddled each flask in cloth like a newborn.") { gold(-70); good("rosewater", 3) }
        }
        choice("يبادلها طبّاخ القافلة الوصفات", "Let your cook trade recipes with her") {
            requires(role(Role.COOK))
            check(Skill.PROVISION, 3)
            success("وصفة مقابل وصفة، ثم ضحك طويل. خرج الطبّاخ بسرّ مهلبية الورد، وخرجت هي بسرّ الكبسة، ولكلٍّ قارورة.",
                "A recipe for a recipe, then a great deal of laughing. Your cook left with the secret of rose pudding, she with the secret of the kabsa, and both with a flask.") { good("rosewater", 2); morale(5) }
            failure("تبيّن أنها تعرف كل وصفة عندكم، وأفضل منكم. أكلتم عندها على الأقل.",
                "It turned out she knew every recipe you had, and made them better. At least you ate well.") { food(3); morale(2) }
        }
        choice("نتنفّس العطر ونمضي", "Breathe it in and move on") {
            outcome("مشيتم بين المدرّجات والهواء كله ورد. حتى أعبس رجالك صار يدندن.",
                "You walked through the terraces in air made of roses. Even your grumpiest man started humming.") { morale(6) }
        }
    },

    event("land_honey_hunters", Trigger.TRAVEL) {
        title("صيّادو العسل", "The Honey Hunters")
        text("على جرف شاهق يتدلّى رجل بحبل من الليف، في يده حزمة دخان، والنحل يطنّ حوله كسحابة غاضبة. تحته رفيقه يمسك الحبل بكلتا يديه ويصيح: «شدّ يا ولد! شدّ!» الحبل ينزلق، والرجل المعلّق يلوّح لكم أن أسرعوا. وفي الشق تلمع أقراص العسل البري كالذهب المذاب.",
            "Halfway down a sheer cliff a man dangles from a palm-fibre rope, a smoking bundle in one hand, bees boiling around him like an angry cloud. Below, his partner grips the rope with both fists and yells, “Pull, lad, pull!” The rope is slipping, and the man on the cliff waves at you to hurry. In the crack, combs of wild honey gleam like molten gold.")
        cond(biome(Biome.MOUNTAIN))
        art = "mountain"
        choice("نركض ونمسك الحبل معه", "Run and grab the rope") {
            outcome("سحب ثلاثة منكم حتى احترقت أكفّهم. صعد الصياد ضاحكًا وعلى أنفه لسعة، وفي حضنه سلة أقراص، وأصرّ أن تقاسموه.",
                "Three of you hauled until your palms burned. The hunter came up grinning, stung on the nose, a basket of comb in his arms — and he insisted you share.") { good("honey", 2); health(-5); rep("highland_clans", 4) }
        }
        choice("ندخّن النحل من الأسفل", "Smoke the bees from below") {
            check(Skill.PROVISION, 3)
            success("أوراق خضراء ونار هادئة وصبر. ابتعد النحل ناعسًا وقطع الصيادون العسل بسلام، ودفعوا لكم منه.",
                "Green leaves, a slow fire and patience. The bees drifted off drowsy, the hunters cut comb in peace, and they paid you in honey.") { good("honey", 3); rep("highland_clans", 3) }
            failure("دخان كثير وصبر قليل. نزل النحل ليناقش الأمر معكم شخصيًا.",
                "Too much smoke, too little patience. The bees came down to discuss it with you personally.") { health(-8); morale(-4) }
        }
        choice("يداوي معالج القافلة لسعات الصياد", "Have your healer tend the stung hunter") {
            requires(role(Role.HEALER))
            outcome("معجون من رماد وأعشاب، وخرقة باردة، وموعظة قصيرة عن لبس الأكمام. أقسم الصياد بشاربه أنكم لن تدفعوا ثمن عسل في هذه الجبال.",
                "A paste of ash and herbs, a cool cloth, and a stern word about wearing sleeves. The hunter swore on his moustache you'd never pay for honey in these hills.") { good("honey", 2); rep("highland_clans", 7) }
        }
        choice("نشتري العسل ونبتعد عن النحل", "Buy honey and keep your distance") {
            requires(gold(50))
            outcome("انتظرتم على مسافة محترمة حتى انتهى كل شيء، ثم اشتريتم ثلاثة أقراص من أغمق عسل رأيتموه.",
                "You waited at a respectful distance until it was all over, then bought three combs of the darkest honey you've ever seen.") { gold(-50); good("honey", 3) }
        }
    },

    event("land_fog_bank", Trigger.TRAVEL) {
        title("بحر من ضباب", "A Sea of Fog")
        text("صعد الضباب من الوادي فجأة كأن أحدًا قلب قدرًا من الحليب. في دقائق صار رأس الناقة الأولى لا يُرى من ذيل الأخيرة. الأجراس تبدو أقرب مما هي، والحافة في مكان ما على اليسار. يتمتم أحد الرجال: «لو مشينا الحين، يمكن نوصل الوادي قبل الإبل… من الطريق القصير.»",
            "Fog boils up out of the valley as if someone had tipped over a pot of milk. In minutes the lead camel's head can't be seen from the last camel's tail. Bells sound closer than they are, and the drop is somewhere on the left. One of the men mutters, “If we walk now, we might reach the valley before the camels do… by the short way.”")
        cond(biome(Biome.MOUNTAIN))
        art = "mountain"
        choice("نتوقف حتى ينقشع", "Halt until it lifts") {
            outcome("جلستم في الصمت الأبيض ترشفون القهوة وتسمعون مضغ الإبل. مع الصباح عاد العالم، مبلّلًا قليلًا.",
                "You sat in the white silence sipping coffee and listening to the camels chew. By morning the world came back, slightly damp.") { days(1); water(-3); morale(2) }
        }
        choice("نتقدّم متلمّسين الدرب", "Feel our way forward") {
            check(Skill.NAVIGATION, 4)
            success("خطوة، ثم نقرة عصا، ثم خطوة. خرجتم من الغيمة إلى الشمس، وهلّل الرجال كأنكم كسبتم سباق هجن.",
                "A step, a tap of the stick, another step. You walked out of the cloud into sunshine, and the crew cheered as if you'd won a camel race.") { morale(5) }
            failure("تفرّع الدرب في الضباب فسلكتم الفرع الخطأ. تعثّرت ناقة عند الحافة قبل أن تجدوا طريق العودة.",
                "The path forked in the fog and you took the wrong fork. A camel stumbled at the edge before you found your way back.") { days(1); camelHealth(-8); morale(-3) }
        }
        choice("نربط القافلة بحبل خلف الدليل", "Rope the string together behind your guide") {
            requires(role(Role.GUIDE))
            outcome("مشى الدليل في المقدمة والحبل مربوط بالناقة الأولى، يعدّ خطواته بصوت عالٍ كأنه يغنّي. لم يشرد خُفّ واحد.",
                "Your guide walked ahead with a rope tied to the lead camel, counting steps aloud in a sing-song. Not a single hoof strayed.") { morale(3) }
        }
    },

    event("land_cold_night", Trigger.TRAVEL) {
        title("ليلة السراة الباردة", "A Highland Night")
        text("نزل البرد على المرتفعات مع الغروب كضيف لم يدعُه أحد. الريح تتسلّل بين الصخور، والأنفاس تتصاعد بخارًا، والإبل تتلاصق طلبًا للدفء. على مقربة رجل يبيع الحطب من ظهر حماره، ويفرك يديه: «الحطب الليلة غالي، بس البرد أغلى. وش تقولون؟»",
            "Cold drops onto the heights at sunset like an uninvited guest. Wind sneaks between the rocks, breath rises in clouds, and the camels huddle together for warmth. Nearby a man sells firewood off his donkey's back, rubbing his hands: “Firewood's dear tonight, but cold is dearer. What'll it be?”")
        cond(biome(Biome.MOUNTAIN), anyOf(season(SeasonPhase.WINTER), weather(Weather.COLD)))
        art = "night"
        choice("نشتري حطبًا ونوقد نارًا كبيرة", "Buy wood for a roaring fire") {
            requires(gold(20))
            outcome("نار حقيقية، وقهوة على الجمر، وأحدهم بدأ يحكي قصة الجمل والقاضي للمرة العاشرة. لم يعترض أحد.",
                "A proper fire, coffee on the coals, and someone started the story of the camel and the judge for the tenth time. Nobody objected.") { gold(-20); morale(5); health(5) }
        }
        choice("نتدثّر ونصبر", "Bundle up and endure") {
            outcome("نمتم بكل ما تملكون من ثياب، ظهرًا لظهر كالرِّزم. مع الفجر كانت الأنوف حمراء والأمزجة قصيرة.",
                "You slept in every garment you owned, back to back like bales. By dawn noses were red and tempers short.") { morale(-4); health(-6) }
        }
        choice("نضرب بيت الشَّعر", "Pitch the black tent") {
            requires(item("black_tent"))
            outcome("جدران شعر الماعز تشرب الريح. في الداخل، مع نار صغيرة وجلود غنم، كان المكان أشبه بالبيت.",
                "Goat-hair walls drink up the wind. Inside, with a small fire and sheepskins, it felt almost like home.") { morale(6); health(4) }
        }
        choice("يطبخ الطبّاخ مرق الحلبة الحار", "Have your cook make hot fenugreek broth") {
            requires(role(Role.COOK))
            outcome("حلبة وزنجبيل وقليل من السمن وكثير من الفلفل. صحن واحد وتذكّرت أصابع الأقدام أنها موجودة.",
                "Fenugreek, ginger, a little ghee and a lot of pepper. One bowl and everyone's toes remembered they existed.") { food(-3); morale(6); health(8) }
        }
    },

    event("land_village_feast", Trigger.TRAVEL) {
        title("عرس على التل", "A Wedding on the Hill")
        text("على قمة التل قرية من بيوت حجرية عالية كالأبراج، ومن ساحتها تتصاعد الطبول والزغاريد: عرس ابن الشيخ. ما إن رأى الأطفال قافلتك حتى ركضوا نحوها يصيحون، وجاء الشيخ بنفسه وأمسك بخطام ناقتك الأولى: «والله ما تمرّون! الضيف في يوم الفرح رزق، والعشا على النار.»",
            "On the hilltop sits a village of tall stone tower-houses, and drums and ululation rise from its square: the headman's son is getting married. The moment the children spot your caravan they come running down, shrieking, and the headman himself takes your lead camel's halter: “By my honour, you're not passing! A guest on a wedding day is good fortune, and dinner's already on the fire.”")
        cond(biome(Biome.MOUNTAIN))
        art = "town"
        choice("ننزل ضيوفًا ونحضر الفرح", "Stay as wedding guests") {
            outcome("أرز مكوّم عليه لحم، وعسل على خبز التنور، ورقصة بالسيوف لم يكن أحد ينوي أن يضرب بها أحدًا. رحلتم بعد يوم، شبعانين محبّين.",
                "Rice heaped with lamb, honey on oven bread, and a sword dance in which nobody ever meant to hit anybody. You left a day later, full and fond.") { days(1); food(6); morale(10); rep("highland_clans", 5) }
        }
        choice("نقدّم للعريس هدية من البهارات", "Present the groom with a gift of spices") {
            requires(hasCategory(GoodCategory.SPICE, 2))
            outcome("دارت هديتك في الساحة وسط استحسان عالٍ، وأعلنك الشيخ صديقًا للقرية أمام الشهود، وهذا هنا عهد لا يُنقض.",
                "Your gift was passed around the square to loud approval, and the headman declared you a friend of the village before witnesses — which, up here, is binding.") { goodCat(GoodCategory.SPICE, -2); days(1); morale(8); rep("highland_clans", 9) }
        }
        choice("نعزف على الربابة للراقصين", "Play the rababa for the dancers") {
            requires(item("rababa"))
            outcome("تحدّى شاعر القرية عازفك في المحاورة وخسر بأدب جمّ. سيغنّون أغنية قافلتك هنا سنين طويلة.",
                "The village poet challenged your player to a verse duel and lost, graciously. They'll be singing your caravan's song up here for years.") { days(1); morale(8); rep("highland_clans", 7); renown(1) }
        }
        choice("نعتذر بلطف ونواصل", "Politely beg off and press on") {
            outcome("بدا الشيخ مجروحًا، ثم سامحك بكيس زبيب «للطريق». ظل رجالك ينظرون خلفهم إلى الفرح طويلًا.",
                "The headman looked wounded, then forgave you with a bag of raisins “for the road”. Your crew kept looking back at the feast for a long, long time.") { food(2); morale(-4) }
        }
    },

    event("land_baboons", Trigger.TRAVEL) {
        title("لصوص بفراء", "Thieves in Fur")
        text("على منحدر صخري يجلس قطيع من القرود يراقب القافلة بعيون تجّار خبراء. كبيرهم ذو العُرف الفضي يتثاءب ليريك أنيابه، بينما يتسلّل ثلاثة صغار نحو خُرج التمر بخفّة نشّالين محترفين. أحدهم سرق شماغًا ولبسه. لحظة صمت مهيبة… ثم انفجرت الفوضى.",
            "On a rocky slope a troop of baboons sits watching the caravan with the eyes of seasoned merchants. Their silver-maned chief yawns to show you his fangs, while three youngsters sidle toward the date bags with the grace of professional pickpockets. One has already stolen a headcloth and put it on. A solemn pause… then chaos.")
        cond(biome(Biome.MOUNTAIN))
        art = "beast"
        choice("نطردهم بالعصي والصياح", "Drive them off with sticks and shouting") {
            outcome("لم يعجب الزعيمَ أسلوبُك. نزل القطيع كله إليكم.", "The chief did not care for your tone. The whole troop came down to tell you so.") { encounter("baboon_troop") }
        }
        choice("نرمي لهم تمرًا بعيدًا عن الأحمال", "Toss them dates, well away from the packs") {
            requires(hasGood("dates", 5))
            outcome("صفقة عادلة: إلهاء بخمس حفنات تمر. بينما تشاجروا على الغنيمة مررتم بالإبل. الشماغ لم يُستردّ.",
                "A fair trade: five handfuls of distraction. While they squabbled over the spoils you led the camels past. The headcloth was not recovered.") { good("dates", -5); morale(2) }
        }
        choice("نمضي بهدوء دون أن ننظر إليهم", "Walk on quietly, eyes down") {
            check(Skill.ANIMALS, 3)
            success("هدوء، وبطء، ولا نظرة في العين. قرر الزعيم أنكم مملّون وعاد يفلّي ابن عمه.",
                "Calm, slow, no eye contact. The chief decided you were boring and went back to grooming his cousin.") { morale(3) }
            failure("دام الهدوء ثلاث خطوات. فكّ صغير عقدة خُرج المؤونة، وأقام القطيع وليمة وأنتم تلوّحون بأذرعكم بلا فائدة.",
                "The calm lasted three steps. A youngster untied a food bag and the troop held a banquet while you waved your arms uselessly.") { food(-6); morale(-3) }
        }
    },

    event("land_terrace_wall", Trigger.TRAVEL) {
        title("جدار المدرّج", "The Terrace Wall")
        text("أسقطت أمطار البارحة جدار مدرّج كامل، فانهال ترابه على الدرب ومعه شتلات بن مقتلعة. أسرة بأكملها تعمل في الوحل: جدّ يرصّ الحجارة، وأم تنقل التراب في سلة، وطفلان يجمعان الشتلات كأنها كنز. يعتدل الجد ويبتسم بتعب: «هالجدار بناه أبوي، وأنا ما أبيه يطيح في زماني.»",
            "Last night's rain brought down a whole terrace wall, spilling earth across the road along with uprooted coffee seedlings. A family works in the mud: a grandfather fitting stones, a mother hauling soil in a basket, two children gathering seedlings as if they were treasure. The grandfather straightens and smiles wearily: “My father built this wall. I won't have it fall in my time.”")
        cond(biome(Biome.MOUNTAIN))
        art = "mountain"
        choice("نشمّر عن السواعد ونبني معهم", "Roll up your sleeves and rebuild with them") {
            outcome("حجرًا فوق حجر، على ضوء الفانوس. حين استقر حجر التاج الأخير أمسك الجد يدك بكلتا يديه، وأخذ عليك وعدًا أن تعود في موسم القطاف.",
                "Stone by stone, by lantern light. When the last capstone settled, the grandfather took your hand in both of his and made you promise to come back for the harvest.") {
                days(1); food(-3); rep("highland_clans", 6); flag("land_terrace_helped"); chain("chain_land_terrace_harvest", 6)
            }
        }
        choice("نعطيهم مالًا لأجرة البنّائين", "Give them coin to hire masons") {
            requires(gold(30))
            outcome("رفض الجد مرتين وقبل في الثالثة كما يقضي العُرف. قال: «الله يجعل دربك مستقيم مثل جداري الجديد.»",
                "The grandfather refused twice and accepted the third time, as custom demands. “May your road run as straight as my new wall,” he said.") { gold(-30); rep("highland_clans", 4) }
        }
        choice("نعبر بحذر ونكمل", "Pick our way past and keep going") {
            outcome("قدتم الإبل حول الوحل بأرفق ما استطعتم. لوّح الطفلان لكم، ولم يرفع الجد رأسه.",
                "You led the camels around the mud as gently as you could. The children waved; the grandfather didn't look up.") { morale(-2) }
        }
    },

    // ───────────────────────────── COAST (pearling coast) ─────────────────────────────

    event("land_dhow_sails", Trigger.TRAVEL) {
        title("شراع ممزّق", "A Torn Sail")
        text("على الشاطئ بوم كبير مسحوب إلى الرمل، وشراعه الممزق مفروش كخيمة مقلوبة. عشرة بحّارة يخيطونه بإبر من عظم على أهزوجة النهّام ليضبطوا الإيقاع. النوخذة، رجل أشيب بطرف لحية مخضّب بالحناء، يلمح قافلتك ويصيح: «يا هلا بأهل البر! عندكم قطن؟ ولا على الأقل أيادي؟»",
            "A big dhow has been hauled up the beach, its torn sail spread out like a tent turned inside out. Ten sailors stitch it with bone needles while their chanter sings the rhythm. The captain, grey-bearded with a henna-red tip to his beard, spots your caravan and hollers: “Welcome, landlubbers! Got any cotton? Or failing that — hands?”")
        cond(biome(Biome.COAST))
        art = "coast"
        choice("نبيعهم قطنًا لشراعهم", "Sell them cotton for the sail") {
            requires(hasGood("cotton", 4))
            outcome("دفع كمن تبحر سفينته غدًا، وهي تبحر غدًا فعلًا. ولن ينسى القافلة التي أنقذت موسمه.",
                "He paid like a man whose ship sails tomorrow — which it does. And he won't forget the caravan that saved his season.") { good("cotton", -4); gold(70); rep("coast_guild", 4) }
        }
        choice("نشاركهم الخياطة", "Pitch in with the stitching") {
            outcome("غُرَزكم معوجّة وغناؤكم أسوأ، لكن الشراع اكتمل مع الغروب. أطعمكم البحّارة كنعدًا مشويًا وأخبروكم أي المرافئ تدفع جيدًا هذه الأيام.",
                "Your stitches were crooked and your singing worse, but the sail was finished by sunset. The crew fed you grilled kingfish and told you which ports are paying well these days.") { days(1); food(5); rep("coast_guild", 5); rumor() }
        }
        choice("نسأل النوخذة عن أخبار البحر", "Ask the captain for news from the sea") {
            check(Skill.TRADE, 2)
            success("على ثلاثة فناجين أخبرك أي مرفأ جائع للحبوب وأيها يغرق فيها.",
                "Over three cups of coffee he told you which port is starving for grain and which is drowning in it.") { rumor(GoodCategory.STAPLE, true); morale(2) }
            failure("حدّثك عن حفيده، وعن ركبتيه، وعن سمكة بحجم ناقة. لم يكن بين ذلك خبر نافع.",
                "He told you about his grandson, his knees, and a fish the size of a camel. Useful news was not among them.") { morale(2) }
        }
    },

    event("land_divers_return", Trigger.TRAVEL) {
        title("القفّال", "The Homecoming")
        text("رجعت سفن الغوص بعد شهور في البحر، والشاطئ كله عيد. أمهات وأطفال يركضون في الماء، والغواصون نحاف سُمر يحملون صناديقهم الصغيرة كأنها قلوبهم. الطواويش، تجّار اللؤلؤ، فرشوا بُسطهم وغرابيلهم النحاسية. يهمس لك أحد الغواصين: «اشترِ مني قبل لا يوصلني الطوّاش، وأعطيك سعر ما يحلم فيه.»",
            "The pearling boats are home after months at sea, and the whole beach is a festival. Mothers and children run into the shallows; the divers, lean and sun-dark, carry their little chests as if they held their hearts. The pearl dealers have already unrolled their rugs and brass sieves. A diver whispers to you: “Buy from me before the dealers get me, and you'll pay a price they only dream of.”")
        cond(biome(Biome.COAST))
        art = "coast"
        choice("نشتري من الغواص مباشرة", "Buy straight from the diver") {
            requires(gold(90))
            outcome("لؤلؤة ممتلئة، مائلة قليلًا، بتسعين دينارًا. نال الغواص أكثر مما يدفعه الطواويش، ودفعت أقل مما ستطلبه المدينة. ابتسم الجميع إلا الطواويش.",
                "One plump pearl, slightly lopsided, for ninety dinars. The diver got more than the dealers would pay, and you paid less than the city will ask. Everyone smiled — except the dealers.") { gold(-90); good("pearls", 1); rep("coast_guild", -2) }
        }
        choice("نساوم الطواويش على صفقة", "Bargain with the pearl dealers") {
            requires(gold(180))
            check(Skill.TRADE, 4)
            success("نخلتم الغرابيل حبة حبة، وجادلتم في كل قيراط. خرجتم بلؤلؤتين صافيتين واحترام الطواويش.",
                "You went through the sieves pearl by pearl and argued over every grain of weight. You came away with two clear pearls and the dealers' grudging respect.") { gold(-180); good("pearls", 2); rep("coast_guild", 3) }
            failure("الطواويش يساومون منذ كانوا في المهد. خرجت بلؤلؤة واحدة وحفنة مرجان، وإحساس أنك دفعت أكثر مما ينبغي.",
                "These dealers were haggling in their cradles. You left with one pearl, a handful of coral and the feeling you'd overpaid.") { gold(-180); good("pearls", 1); good("coral", 2) }
        }
        choice("نشارك أهل الشاطئ فرحتهم", "Join the homecoming") {
            outcome("قاسمتموهم زادكم وقاسموكم أهازيجهم. مع الليل كان رجالك يحفظون ثلاث أغاني بحر وأسماء أبناء عمومة الجميع.",
                "You shared your food, they shared their songs. By nightfall your crew knew three sea chants and the names of everyone's cousins.") { food(-3); morale(7); rep("coast_guild", 5) }
        }
    },

    event("land_ambergris", Trigger.TRAVEL) {
        title("هدية البحر", "The Sea's Gift")
        text("على خط الماء، بين الأعشاب البحرية وأضلاع حوت جنح منذ زمن، كتلة رمادية شمعية بحجم رأس طفل. رائحتها غريبة: بحر وتراب ومسك خفيف. تقلّبها عصا {actor}، ثم صفرة طويلة: «هذا عنبر يا جماعة! بس تراه حق طوائف الغوص، واللي ينمسك فيه بمرافئهم ما يلوم إلا نفسه.»",
            "At the waterline, among the seaweed and the bleached ribs of a whale beached long ago, lies a waxy grey lump the size of a child's head. It smells strange: sea, earth and a faint musk. {actor} turns it over with a stick and whistles. “That's ambergris, friends! But mind — it belongs to the Pearl-Divers' Guild, and anyone caught with it in their ports has only himself to blame.”")
        cond(biome(Biome.COAST))
        art = "coast"
        choice("نخفيه بين الأحمال", "Hide it among the packs") {
            outcome("لففتموه بجلد خروف في قاع كيس حبوب حيث لا تصل الأيدي الفضولية. يساوي ثروة في الداخل، فقط ابتعد به عن مرافئ الطوائف.",
                "Wrapped in a sheepskin at the bottom of a grain sack, where curious hands rarely go. It's worth a fortune inland — just keep it well away from guild harbours.") { good("ambergris", 1) }
        }
        choice("نسلّمه لوكيل طوائف الغوص", "Hand it to the guild's beach agent") {
            outcome("وزنه الوكيل مرتين، وكتب اسمك في دفتره، ودفع مكافأة الواجد مع انحناءة. قال إن الأمناء قلّة على هذا الساحل، وإنه لن ينساك.",
                "The agent weighed it twice, wrote your name in his ledger and paid a finder's fee with a bow. Honest folk are rare on this coast, he said, and he'd remember you.") { gold(50); rep("coast_guild", 8) }
        }
        choice("نتركه للبحر", "Leave it to the sea") {
            outcome("بعض الهدايا تأتي بخيوط كثيرة. سيستردّه المد، أو يأخذه من هو أجرأ. نمتَ تلك الليلة قرير العين.",
                "Some gifts come with too many strings. The tide will take it back, or someone bolder will. You slept soundly that night.") { morale(2) }
        }
    },

    event("land_fishermen", Trigger.TRAVEL) {
        title("شبكة الفجر", "The Dawn Net")
        text("عند الفجر يجرّ صيّادون شبكة طويلة من البحر إلى الشاطئ، صفّين متقابلين يشدّان على إيقاع واحد: «هيلا… هيلا!» الشبكة ثقيلة على غير العادة، ويبدو أنها ستغلبهم. تنادي امرأة تقود أحد الصفّين، شعرها مربوط بخرقة وكمّاها مشمّران: «يا أهل الجمال! تعالوا شدّوا، ولكم من الرزق نصيب!»",
            "At dawn the fishermen haul a long net from sea to shore, two facing lines heaving to one beat: “Heave… and heave!” The net is unusually heavy, and it looks like it might win. A woman leading one line, hair bound in a rag and sleeves rolled to the elbow, calls out: “You with the camels! Come and pull, and you'll share the catch!”")
        cond(biome(Biome.COAST))
        art = "coast"
        choice("نشدّ مع الصيادين", "Pull with the fishermen") {
            outcome("ألف سمكة فضية تتقافز على الرمل، والجميع مبلّلون يضحكون. نصيبكم فاق ما تأكلون، فملّحت لكم الباقي للطريق.",
                "A thousand silver fish flapping on the sand, everyone soaked and laughing. Your share was more than you could eat, so she salted the rest for your packs.") { food(6); good("dried_fish", 6); morale(4) }
        }
        choice("نشتري سمكًا مجففًا من المناشر", "Buy dried fish off the racks") {
            requires(gold(25))
            outcome("كنعد وعومة مملّحة جففتها الشمس حتى صارت ترنّ كالخشب. تصمد أسابيع وتُباع جيدًا في الداخل.",
                "Kingfish and sardines, salted and sun-dried until they ring like wood. They'll keep for weeks and sell well inland.") { gold(-25); good("dried_fish", 10) }
        }
        choice("يشوي الطبّاخ صيد الصباح", "Let your cook grill the morning catch") {
            requires(role(Role.COOK))
            outcome("فحم، ورشّة لومي، وسمك ما زال يحمل رائحة البحر. أكل الصيادون معكم وأقسموا أن طبّاخك سرق وصفة جدّاتهم.",
                "Charcoal, a dusting of dried lime, and fish still smelling of the sea. The fishermen ate with you and swore your cook had stolen their grandmothers' recipe.") { food(4); morale(8); rep("coast_guild", 3) }
        }
    },

    event("land_tide_flats", Trigger.TRAVEL) {
        title("سباق المد", "Racing the Tide")
        text("انحسر البحر فكشف سهلًا طينيًا لامعًا يمتد إلى رأس بعيد، والعبور من فوقه يختصر نصف يوم. لكن الماء سيعود، والطين لا يرحم الأحمال الثقيلة. صبي يصطاد السلطعون يرفع رأسه: «المد يرجع العصر. أنا أعرف الطين القوي، بس الأجرة مقدّم!»",
            "The sea has drawn back to bare a glistening mudflat that runs out to a distant headland; cutting across would save half a day. But the water will return, and the mud has no mercy for heavy loads. A boy catching crabs looks up: “Tide's back by mid-afternoon. I know where the mud holds — but I'm paid up front!”")
        cond(biome(Biome.COAST))
        art = "coast"
        choice("نسابق المد عبر الطين", "Race the tide across the flats") {
            check(Skill.NAVIGATION, 4)
            success("صعدتم إلى الرأس والبحر يلعق أعقاب آخر ناقة، ومن علوّه رأيتم الساحل ممدودًا أمامكم كخريطة.",
                "You splashed up onto the headland with the sea licking the last camel's heels, and from its height you saw the coast laid out like a map.") { reveal(2); morale(4) }
            failure("رجع المد كأن لديه موعدًا. ابتلع الطين بعض الرِّزم، وخرجت الإبل منهكة تجرّ أرجلها.",
                "The tide came back as if it had an appointment. The mud swallowed some of your bales, and the camels dragged themselves out exhausted.") { loseCargoPct(10); camelHealth(-10) }
        }
        choice("نستأجر صبي السلطعون", "Hire the crab boy") {
            requires(gold(10))
            outcome("قفز فوق الطين دون أن يغوص أكثر من كاحليه، وتبعتم آثار قدميه بدقة. أرخص دليل على الساحل.",
                "He skipped across the mud without ever sinking past his ankles, and you followed his footprints exactly. The cheapest pilot on the coast.") { gold(-10); reveal(1) }
        }
        choice("نلتفّ من الطريق الطويل", "Take the long way round") {
            outcome("رمل صلب، ومسير بطيء، ونهار كامل تتفرجون فيه على المد يرجع من مسافة آمنة.",
                "Firm sand, slow going, and a whole day spent watching the tide come in from a safe distance.") { days(1); water(-3) }
        }
    },

    event("land_stranded_sambuk", Trigger.TRAVEL) {
        title("سنبوك على الرمل", "A Sambuk Aground")
        text("سنبوك مائل على جنبه فوق مِسطح رملي، أشرعته مطويّة وبحّارته يحفرون تحته بأيديهم. النوخذة امرأة طويلة بعمامة زرقاء، تتنقل بين الرجال كمن يعرف كل حبل باسمه. تقترب منك بلا مقدّمات: «المد العالي بعد ساعتين. لو سحبت جمالك معنا، ما تخسر. وإن ما تبي، اشترِ من حمولتي وخفّفها عني.»",
            "A sambuk lies tilted on a sandbar, sails furled, its crew digging beneath the hull with their bare hands. The captain is a tall woman in a blue turban who moves among the men like someone who knows every rope by name. She walks straight up to you: “High tide in two hours. Put your camels on the tow ropes and you won't regret it. If not, buy some of my cargo and lighten her.”")
        cond(biome(Biome.COAST))
        art = "sea"
        choice("نربط الإبل بالحبال ونسحب", "Hitch the camels to the tow ropes") {
            check(Skill.ANIMALS, 3)
            success("مع أنين الخشب وهتاف البحّارة انزلق السنبوك حرًّا. وفت النوخذة بوعدها: صرّة فضة وكلمة طيبة عند الطوائف.",
                "With a groan of timber and a cheer from the crew, the sambuk slid free. The captain kept her word: a purse of silver and a good word with the guild.") { camelHealth(-4); gold(60); rep("coast_guild", 6) }
            failure("انقطع حبل وبركت ناقة في الموج. طفت السفينة مع المد على أي حال، وشكرتكم النوخذة بحرارة أكثر مما تستحقون.",
                "A rope snapped and a camel went down on its knees in the surf. The ship floated off on the tide anyway, and the captain thanked you more warmly than you deserved.") { camelHealth(-12); rep("coast_guild", 3) }
        }
        choice("نشتري من حمولتها لتخفّ السفينة", "Buy some cargo to lighten the ship") {
            requires(gold(60))
            outcome("خفّ السنبوك بضعة أكياس فطفا وحده مع المد. أخذتم أرزًا وفلفلًا بسعر يُبكي التجّار فرحًا.",
                "Lighter by a few sacks, the sambuk floated off on the rising tide by itself. You got rice and pepper at a price that would make a merchant weep with joy.") { gold(-60); good("rice", 10); good("pepper", 2); rep("coast_guild", 3) }
        }
        choice("نتمنى لهم التوفيق ونمضي", "Wish them luck and move on") {
            outcome("أومأت دون أن تتفاجأ. خلفكم واصل البحّارة الحفر، ورفعوا أصواتهم بالغناء ليعوّضوا غياب الجمال.",
                "She nodded, unsurprised. Behind you the crew kept digging, singing louder to make up for the missing camels.") { morale(-2) }
        }
    },

    event("land_sea_fog", Trigger.TRAVEL) {
        title("فوانيس في الضباب", "Lanterns in the Fog")
        text("زحف ضباب البحر على الساحل حتى ابتلع الموج نفسه. لا تسمع إلا هدير الماء وصرير الأخفاف على الرمل الرطب. ثم ظهرت أمامكم بين الصخور فوانيس تتأرجح كأنها ترشد سفينة إلى مرسى آمن. لكن حاجبَي {actor} ينعقدان: «ما فيه مرسى هنا. هنا صخور وبس.»",
            "Sea fog creeps over the coast until it swallows the very waves. All you can hear is surf and the creak of hooves on wet sand. Then, ahead among the rocks, lanterns appear, swaying as if guiding a ship to a safe anchorage. But {actor} frowns: “There's no anchorage here. Only rocks.”")
        cond(biome(Biome.COAST))
        art = "sea"
        choice("نقترب من الفوانيس", "Approach the lanterns") {
            outcome("كانت الفوانيس بأيدي ناهبي الحطام، ينتظرون سفينة تتحطم على الصخور. لم يتوقعوا قافلة، لكنهم ليسوا من النوع الذي يدقّق.",
                "The lanterns belonged to wreckers, waiting for a ship to break on the rocks. They hadn't expected a caravan — but they're not the fussy sort.") { encounter("wreckers") }
        }
        choice("نطفئ نارنا ونتوارى حتى ينقشع", "Douse our fire and lie low until it clears") {
            outcome("ليلة باردة صامتة والأيدي على أفواه الإبل. مع الصباح اختفت الفوانيس، واختفى الضباب.",
                "A cold, silent night with hands over the camels' muzzles. By morning the lanterns were gone, and so was the fog.") { days(1); water(-3); morale(-3) }
        }
        choice("نوقد نارًا كبيرة تحذّر السفن", "Light a great fire to warn the ships") {
            check(Skill.COMBAT, 3)
            success("منارة مشتعلة على الرأس. في البحر رنّ جرس سفينة جوابًا وانعطفت بعيدًا، وتسلّل الناهبون حين رأوا مشاعلكم. ستسمع الطوائف بهذا.",
                "A blazing beacon on the headland. Out at sea a ship's bell rang in answer and she veered away, and the wreckers slunk off at the sight of your torches. The guild will hear of this.") { rep("coast_guild", 8); renown(1) }
            failure("نجت السفينة، أما قافلتك فأقل حظًا. زاركم الناهبون في الظلام ورحلوا برِزمة أو اثنتين.",
                "The ship was saved; your caravan, less so. The wreckers paid you a visit in the dark and left with a bale or two.") { loseCargoPct(8); rep("coast_guild", 5); morale(-2) }
        }
    },

    event("land_lost_pearl", Trigger.TRAVEL) {
        title("لؤلؤة جاسم", "Jassim's Pearl")
        text("على قارب مقلوب يجلس غواص شاب اسمه جاسم، يقلّب في يده كيسًا جلديًا مثقوبًا. «لؤلؤتي الأولى،» يقول بصوت مبحوح، «كبر حبة الحمّص. كنت بسدّد فيها ديني للنوخذة. طاحت من الكيس في مكان ما بين البحر وهنا.» خلفه تمتد آثار قدميه على الرمل، ثم تختفي بين الأعشاب البحرية.",
            "On an upturned boat sits a young diver named Jassim, turning over a leather pouch with a hole in it. “My first pearl,” he says hoarsely. “Big as a chickpea. It was going to pay off my debt to the captain. It fell out somewhere between the sea and here.” Behind him his footprints wander along the sand and vanish among the seaweed.")
        cond(biome(Biome.COAST))
        art = "coast"
        choice("نساعده في البحث", "Help him search") {
            check(Skill.NAVIGATION, 3)
            success("تتبّعت عينا {actor} الآثار حتى كومة أعشاب، وبعد لحظة كانت اللؤلؤة تلمع بين إصبعين. ضحك جاسم وبكى معًا، وأقسم أنكم ستسمعون منه.",
                "{actor} followed the footprints, crouched by a clump of weed, and stood up with the pearl gleaming between two fingers. Jassim laughed and wept at once, and swore you hadn't heard the last of him.") {
                morale(6); rep("coast_guild", 4); flag("land_pearl_found"); chain("chain_land_pearl_returns", 5)
            }
            failure("مشّطتم خط الماء حتى عاد البحر. لا شيء. شكركم جاسم على أي حال، ومضى بكتفين منخفضين.",
                "You combed the tideline until the sea came back. Nothing. Jassim thanked you anyway and walked off with his shoulders low.") { morale(-2) }
        }
        choice("نسدّد عنه دينه", "Pay off his debt yourself") {
            requires(gold(40))
            outcome("رفض، ثم رفض بصوت أخفض، ثم أخذ الدنانير بكلتا يديه. «بلقاك،» قال. «الغواص ما ينسى.»",
                "He refused, then refused more quietly, then took the coins in both hands. “I'll find you,” he said. “Divers don't forget.”") {
                gold(-40); flag("land_pearl_lent"); chain("chain_land_pearl_returns", 7)
            }
        }
        choice("نواسيه بكلمة ونمضي", "Offer a kind word and move on") {
            outcome("قلت له: «البحر يعطي ويأخذ.» أومأ كمن سمعها من قبل، وهو غواص، فقد سمعها فعلًا.",
                "“The sea gives and the sea takes,” you told him. He nodded like a man who'd heard it before — and, being a diver, he had.") { morale(-1) }
        }
    },

    event("land_shipwrights", Trigger.TRAVEL) {
        title("ورشة القلاليف", "The Boatyard")
        text("في خور هادئ ورشة لبناء السفن: أضلاع بوم جديد تنهض من الرمل كهيكل حوت عظيم، والقلاليف يطرقون وينشدون. كبيرهم ينفض نشارة الساج عن لحيته ويتفحص أحمالك بعين خبير: «عندك حديد؟ المسامير خلصت، والسفينة لازم تنزل البحر قبل لا تنقلب الريح.»",
            "In a quiet creek lies a boatyard: the ribs of a new dhow rise from the sand like the skeleton of some great whale, and the shipwrights hammer and chant. Their master brushes teak shavings from his beard and eyes your packs with a professional squint: “Carrying iron? We've run out of nails, and she has to be in the water before the wind turns.”")
        cond(biome(Biome.COAST))
        art = "coast"
        choice("نبيعه أدوات الحديد", "Sell him iron tools") {
            requires(hasGood("iron_tools", 3))
            outcome("دفع فوق سعر السوق، وأضاف كيس لومي من رحلته الأخيرة. «لو احتجت مكانًا على سفينة يومًا،» قال، «اسأل عني.»",
                "He paid well over market and threw in a sack of dried limes from his last voyage. “If you ever want a berth on a ship,” he said, “ask for me.”") { good("iron_tools", -3); gold(95); good("dried_lime", 4); rep("coast_guild", 4) }
        }
        choice("نعرض عليه النحاس لتصفيح البدن", "Offer copper for sheathing the hull") {
            requires(hasGood("copper", 4))
            outcome("قلّب الألواح، وعضّ طرف واحدة على سبيل المزاح، ثم دفع بسخاء. «الدود يكره النحاس، وأنا أحب من يكرهه الدود.»",
                "He turned the sheets over, bit one corner as a joke, then paid generously. “Shipworm hates copper, and I love whatever shipworm hates.”") { good("copper", -4); gold(85); rep("coast_guild", 3) }
        }
        choice("نتفرّج على الصنعة ونتعلّم", "Stop and watch the masters work") {
            outcome("بلا مخطط ولا رسم، يشكّل المعلّم البدن بعينه كما كان يفعل أبوه. خرج رجالك باحترام جديد للخشب الأعوج، وبخبر عن مرفأ يدفع جيدًا.",
                "No plans, no drawings — the master shapes the hull by eye, as his father did. Your crew came away with new respect for crooked timber, and a tip about a port that pays well.") { morale(3); rumor() }
        }
    },

    // ───────────────────────────── WADI (green valleys) ─────────────────────────────

    event("land_flash_flood", Trigger.TRAVEL) {
        title("السيل جاي", "The Flood Is Coming")
        text("السماء فوقكم صافية، لكن رعدًا بعيدًا يتدحرج من الجبال في رأس الوادي. تلتصق أذن {actor} بالأرض لحظة، ثم يأتي الصوت شاحبًا: «السيل جاي. ما ندري متى، بس جاي.» قاع الوادي الرملي يمتد أمامكم ناعمًا مغريًا، والضفة العالية بعيدة ووعرة.",
            "The sky overhead is clear, but distant thunder rolls down from the mountains at the head of the valley. {actor} stops, puts an ear to the ground, and looks up pale: “Flood's coming. Don't know when — but it's coming.” The sandy wadi bed stretches ahead, smooth and tempting; the high bank is far off and rough going.")
        cond(biome(Biome.WADI))
        art = "storm"
        choice("نصعد الضفة العالية فورًا", "Climb to the high bank at once") {
            outcome("سحبتم الإبل بين الشوك والصخر تلعنون كل خطوة. بعد ساعة هدر جدار بنّي من الماء في القاع الذي كنتم تمشون فيه. لم يتذمّر أحد بعدها.",
                "You hauled the camels up through thorn and boulder, cursing every step. An hour later a brown wall of water roared down the bed you'd been walking. Nobody complained after that.") { days(1); camelHealth(-3); morale(2) }
        }
        choice("نسرع في القاع قبل وصوله", "Hurry down the bed before it arrives") {
            check(Skill.NAVIGATION, 4)
            success("بلغتم المضيق وصعدتم منه في اللحظة التي لعق فيها أول لسان من الماء العكر الرمل خلفكم. قلوبكم ما زالت تركض.",
                "You reached the narrows and scrambled out just as the first tongue of muddy water licked the sand behind you. Your hearts are still racing.") { morale(4) }
            failure("أدرك السيل مؤخرة القافلة. خارت الإبل، وانفلتت رِزم ودارت مع الماء. أخرجتم الجميع مبلّلين مرتجفين، لكن ناقصين بعض الحمولة.",
                "The flood caught your tail. Camels bellowed, bales tore loose and spun away; you dragged everyone out soaked and shaking, minus part of the cargo.") { loseCargoPct(15); camelHealth(-12); morale(-5) }
        }
        choice("نثق بقراءة الدليل للغيم", "Trust your guide's reading of the clouds") {
            requires(role(Role.GUIDE))
            outcome("راقب الدليل الغيم وتشمّم الريح، واختار نتوءًا من الحصى في منتصف الضفة. تفرجتم منه على السيل كمتفرجين على سباق، ثم ملأتم القرب من الماء الصافي الذي تبعه.",
                "Your guide watched the clouds, sniffed the wind, and picked a gravel spur halfway up the bank. You watched the flood go by like spectators at a race, then filled every skin with the clear water that followed.") { water(8); morale(4) }
        }
    },

    event("land_palm_grove", Trigger.TRAVEL) {
        title("موسم الصِّرام", "Date Harvest")
        text("يتسع الوادي فجأة عن بستان نخيل كثيف، ظلّه بارد كقاع بئر. الصرّامون يتسلّقون الجذوع بحبال الليف ويُنزلون العذوق الذهبية في سلال، وتحتهم نساء يفرزن التمر: هذا للبيت، وهذا للسوق، وهذا للضيف. يصيح صاحب البستان من رأس نخلة: «حيّاكم! التمر هالسنة خير، والصرام يبي رجال.»",
            "The valley suddenly opens into a dense palm grove, its shade cool as the bottom of a well. Harvesters shin up the trunks on fibre ropes and lower golden clusters in baskets, while below them women sort the dates: these for the house, these for market, these for guests. The grove's owner shouts from the top of a palm: “Welcome! It's a bumper year, and the harvest needs hands.”")
        cond(biome(Biome.WADI))
        art = "oasis"
        choice("نساعدهم في الصِّرام", "Help with the harvest") {
            outcome("تعلّم رجالك أن جذوع النخل أخشن مما تبدو، وأن الرطب يستحق كل خدش. دفع لكم صاحب البستان تمرًا، وكلمة طيبة في مجلس الواحات.",
                "Your crew learned that palm trunks are rougher than they look, and that fresh dates are worth every scratch. The owner paid you in dates and a good word at the oasis council.") { days(1); good("dates", 12); rep("oasis_league", 5) }
        }
        choice("نشتري تمرًا طازجًا", "Buy fresh dates") {
            requires(gold(25))
            outcome("أكياس من الخلاص والسكري ما زالت دبقة من النخلة. ستُباع، وستحلّي مزاج الطريق.",
                "Sacks of khalas and sukkari, still sticky from the tree. They'll sell, and they'll keep tempers sweet on the road.") { gold(-25); good("dates", 10); morale(2) }
        }
        choice("نستريح في الظل ونسقي الإبل", "Rest in the shade and water the camels") {
            outcome("ماء بارد من ساقية البستان، وساعة نوم تحت سعف يهمس، وإبل باركة مغمضة العينين. نعيم.",
                "Cool water from the grove's channel, an hour's sleep under whispering fronds, camels lying down with their eyes closed. Bliss.") { water(6); camelHealth(5); morale(4) }
        }
    },

    event("land_water_share", Trigger.TRAVEL) {
        title("دور الماء", "Whose Turn for the Water")
        text("عند ساقية تتفرّع إلى بستانين يتجادل فلّاحان بصوت يعلو على خرير الماء. الأول يشير إلى عصا مغروزة في الأرض: «ظلّها وصل الحجر، يعني دوري!» والثاني يلوّح بمسحاته: «حجرك هذا أحد زحزحه البارحة!» الجيران يتفرجون، ثم يلتفت الاثنان إليك معًا: «أنت غريب وما لك غرض. احكم بيننا.»",
            "At a channel that forks between two orchards, two farmers are arguing loudly enough to drown out the water. One points at a stick planted in the ground: “Its shadow's reached the stone — my turn!” The other waves his spade: “Somebody moved your stone last night!” The neighbours watch. Then both turn to you at once: “You're a stranger with no stake. Judge between us.”")
        cond(biome(Biome.WADI))
        art = "oasis"
        choice("نحكم بالعُرف القديم", "Rule by the old water custom") {
            check(Skill.LORE, 3)
            success("طلبت حساب الكبير للنجوم والظلال، وقست العصا عليه، وقسمت الساعة المتنازع عليها نصفين. تذمّر الاثنان، وتلك علامة الحكم العادل. سيسمع مجلس الواحات بهذا.",
                "You asked for the elder's reckoning of stars and shadows, measured the stick against it, and split the disputed hour down the middle. Both grumbled — the mark of a fair judgement. The oasis council will hear of it.") { rep("oasis_league", 8); food(4) }
            failure("لم يُرضِ حكمك أحدًا، وانقسم الجيران فريقين. رحلت والفلّاحان يحدّقان فيك، ويوم كامل ضاع في الجدال.",
                "Your ruling pleased neither man, and the neighbours took sides. You left with both farmers glaring at you and a whole day lost to the argument.") { days(1); rep("oasis_league", -3) }
        }
        choice("يتولّى مفاوض القافلة الأمر", "Let your negotiator handle it") {
            requires(role(Role.NEGOTIATOR))
            outcome("سمع من الاثنين، ومدح الاثنين، واقترح أن يتقاسما ثمن مزولة حجرية حقيقية. تصافحا، ثم تجادلا في من ينحتها، لكن بمرح هذه المرة.",
                "He heard them both out, praised them both, and proposed they split the cost of a proper stone sundial. They shook hands — then argued over who'd carve it, but cheerfully this time.") { rep("oasis_league", 7); food(5); morale(3) }
        }
        choice("نعتذر ونبتعد عن الفتنة", "Excuse yourself from the quarrel") {
            outcome("قلت: «خلافات الماء تعيش أطول من أصحابها،» وانسحبت. حكمة ربما، لكن الجيران رأوا فيك شيئًا من الجبن.",
                "“Water feuds outlive the men who start them,” you said, and backed away. Wise, perhaps — but the neighbours thought you a little spineless.") { rep("oasis_league", -2) }
        }
    },

    event("land_after_rain", Trigger.TRAVEL) {
        title("بعد المطر", "After the Rain")
        text("مرّت سحابة الليل فتركت الوادي يلمع. الغدران امتلأت، والضفادع تعقد مجلسًا صاخبًا لا يعرف أحد من رئيسه، والطيور تتزاحم على حواف الماء كتجّار في سوق. حتى الإبل رفعت رؤوسها تتشمّم العشب الذي نبت بين ليلة وضحاها، ورجالك يضحكون بلا سبب.",
            "Last night's cloud passed over and left the valley gleaming. Rock pools brimming, frogs holding a raucous council in which nobody is sure who's in charge, birds jostling along the water's edge like traders at a market. Even the camels lift their heads to sniff the grass that sprang up overnight, and your crew keep laughing for no reason at all.")
        cond(biome(Biome.WADI), anyOf(weather(Weather.RAIN), season(SeasonPhase.WASM, SeasonPhase.WINTER)))
        art = "oasis"
        choice("نملأ القرب حتى آخرها", "Fill every waterskin to bursting") {
            outcome("ماء مطر عذب بارد نظيف، بلا دينار واحد ولا عبوس صاحب بئر.",
                "Sweet rainwater, cold and clean, without a single coin or a well-keeper's frown.") { water(10) }
        }
        choice("نترك الإبل ترعى العشب الطري", "Let the camels graze the new grass") {
            outcome("يوم كامل من المضغ الراضي. رجعت الإبل ممتلئة البطون وديعة كالحملان.",
                "A whole day of contented munching. The camels came back round-bellied and meek as lambs.") { days(1); camelHealth(12); morale(3) }
        }
        choice("ينشد الراوي قصيدة المطر", "Have your scholar recite a rain poem") {
            requires(role(Role.SCHOLAR))
            outcome("قصيدة قديمة عن سحاب «يمشي مشي الإبل المثقلة». وانضمت الضفادع إلى اللازمة، لفرحة الجميع.",
                "An old ode about clouds that “walk like laden camels”. To everyone's delight, the frogs joined in on the refrain.") { morale(8); water(6) }
        }
    },

    event("land_mud_trap", Trigger.TRAVEL) {
        title("الطين الأسود", "The Black Mud")
        text("بدت الأرض في بطن الوادي جافة صلبة، حتى غاصت الناقة الأولى إلى ركبتيها دفعة واحدة. تحت القشرة طين أسود لزج يمسك الأخفاف كمضيف لا يريد لضيوفه أن يرحلوا. الناقة تخور وتتخبّط، وكلما تحركت غاصت أكثر، والحمل على ظهرها بدأ يميل.",
            "The valley floor looked dry and firm — right up until the lead camel sank to her knees in one go. Beneath the crust lies black, sticky mud that grips hooves like a host who won't let his guests leave. The camel bellows and thrashes, every struggle sinking her deeper, and the load on her back begins to tilt.")
        cond(biome(Biome.WADI))
        art = "oasis"
        choice("ننزل الحمل ونسحبها بالحبال", "Unload her and haul with ropes") {
            check(Skill.ANIMALS, 3)
            success("أنزلتم الحمل، ومرّرتم الحبال تحت صدرها، وشددتم معًا. خرجت بصوت كسدادة عملاقة، وبدت مستاءة جدًا.",
                "Load off, ropes under her chest, everyone heaving together. She came free with a noise like a giant cork and looked thoroughly offended.") { morale(3) }
            failure("خرجت في النهاية، لكن بعد أن التوت ساقها، وانفجر كيس في الطين.",
                "She came out in the end, but with a strained leg, and a sack burst open in the mud.") { camelHealth(-10); loseCargoPct(5) }
        }
        choice("نفرش جريد النخل تحت أخفافها", "Lay palm fronds under her hooves") {
            outcome("عمل بطيء قذر: قطع الجريد، وفرشه حصيرًا، واستدراجها خطوة خطوة. كلّفكم أكثر النهار، ولا شيء غيره.",
                "Slow, filthy work: cutting fronds, laying them into a mat, coaxing her forward one step at a time. It cost you most of the day — and nothing else.") { days(1); morale(-2) }
        }
        choice("دع الجمّال يكلّمها", "Let your cameleer talk her out") {
            requires(role(Role.CAMELEER))
            outcome("ركع عند رأسها في الطين، وهمس باسمها وبكثير من المديح، وهزّها خطوة خطوة حتى تحررت. تبعته خارجًا كأن الفكرة كانت فكرتها.",
                "He knelt by her head in the mud, murmured her name and a great deal of flattery, and rocked her loose one step at a time. She followed him out as though it had been her idea all along.") { camelHealth(2); morale(4) }
        }
    },

    event("land_herb_gatherer", Trigger.TRAVEL) {
        title("عشّابة الوادي", "The Herb-Gatherer")
        text("بين صخور الوادي امرأة مسنّة تجمع الأعشاب في صُرّة، تقطف من هنا ورقة ومن هناك جذرًا، وتكلّم كل نبتة باسمها. تعرف الشيح من البابونج من الحرمل من عشرين خطوة. تنظر إلى قافلتك بعين خبيرة: «وجيه تعبانة وإبل مكحوحة. عندي اللي ينفعكم… الكلام ببلاش، والعشب بفلوس.»",
            "Among the wadi's boulders an old woman gathers herbs into a cloth bundle, a leaf here, a root there, greeting each plant by name. She can tell wormwood from chamomile from harmal at twenty paces. She looks your caravan over with an expert eye: “Tired faces and coughing camels. I've got what you need. The advice is free; the herbs aren't.”")
        cond(biome(Biome.WADI))
        art = "oasis"
        choice("نشتري من أعشابها", "Buy her herbs") {
            requires(gold(40))
            outcome("جهّزت لكم صُررًا للحمّى، ولكحّة الإبل، ولـ«الرجال اللي يحسبون نفسهم مو تعبانين». وما لا تحتاجونه يُباع جيدًا في المدن.",
                "She made up bundles for fever, for camel cough, and for “men who think they aren't tired”. Whatever you don't need will sell nicely in town.") { gold(-40); good("herbs", 3); health(5) }
        }
        choice("يتعلّم منها معالج القافلة", "Let your healer learn from her") {
            requires(role(Role.HEALER))
            outcome("معالجان وصخرة واحدة وثلاث ساعات من الجدال الحماسي. رجع معالجك بدفتر مليء بالوصفات وصُرّة من الجذور النادرة.",
                "Two healers, one boulder, three hours of animated argument. Your healer came back with a notebook full of remedies and a bundle of rare roots.") { health(10); good("herbs", 2) }
        }
        choice("نساعدها في الجمع مقابل نصيب", "Help her gather, for a share") {
            check(Skill.PROVISION, 3)
            success("تعلّمتم قطف الأوراق الصغيرة وترك الجذور للعام القادم. قسمت حصيلة اليوم بالعدل، وبشيء من الكرم.",
                "You learned to pick the young leaves and leave the roots for next year. She split the day's gathering fairly — a little generously, even.") { good("herbs", 4) }
            failure("جمعتم صُرّة جميلة من نبتة تبيّن أنها عشبة تعشقها الإبل. فرحت الإبل، ولم تفرح هي.",
                "You gathered a handsome bundle of something that turned out to be a weed camels adore. The camels were delighted; she was not.") { camelHealth(4); morale(-1) }
        }
    },

    event("land_lost_goats", Trigger.TRAVEL) {
        title("راعية صغيرة", "The Little Goatherd")
        text("تركض فتاة صغيرة على ضفة الوادي وعصاها في يدها، تنادي بأسماء لا يجيبها أحد: «زعفرانة! غزيّل! تعالوا!» قطيعها تفرّق بين أشجار الطلح حين أفزعته جلبة قافلتكم، ودموعها على وشك النزول. «أبوي بيقول إني ضيّعتهم،» تقول وهي تمسح أنفها بكمّها، «وهم اللي ضيّعوني!»",
            "A little girl runs along the wadi bank with her stick, calling names that nobody answers: “Saffron! Little Gazelle! Come here!” Her flock scattered among the acacias when your caravan clattered past, and her tears are very close to falling. “Father will say I lost them,” she says, wiping her nose on her sleeve, “but they're the ones who lost me!”")
        cond(biome(Biome.WADI))
        art = "oasis"
        choice("نساعدها في جمع الماعز", "Help her round up the goats") {
            check(Skill.ANIMALS, 2)
            success("انتشر رجالك يصفّرون ويطقطقون، وسرعان ما عادت كل عنزة، وزعفرانة آخرهن وأشدّهن استياءً. أرسل أبوها قدر سمن ودعوة طيبة لطريقكم.",
                "Your crew fanned out, clucking and whistling, and soon every goat was back — Saffron last and most indignant. Her father sent down a pot of ghee and a kind wish for your road.") { good("ghee", 3); morale(5); rep("oasis_league", 3) }
            failure("أمسكتم الجميع إلا اثنتين قادتاكم في مطاردة مرحة على جانب الوادي نصف يوم. أمسكتموهما في النهاية على كل حال.",
                "You caught all but two, and those two led you on a merry chase up the valley side for half a day. You got them in the end.") { days(1); good("ghee", 2); morale(3) }
        }
        choice("نعطيها تمرًا وندلّها على الطريق", "Give her dates and point the way") {
            outcome("أخذت التمر بجدّية بالغة، وشكرتكم برسمية تامة، ومضت تبحث عن قطيعها بسلطة متجددة.",
                "She accepted the dates very seriously, thanked you very formally, and marched off to find her flock with renewed authority.") { good("dates", -3); morale(2) }
        }
        choice("نرسل السلوقي يجمعها", "Send your saluki to gather them") {
            requires(item("saluki"))
            outcome("دار السلوقي حول القطيع كأنه وُلد كلب رعي، وجمعه في دقائق. أعلنت الفتاة أنه أفضل كلب في الدنيا، وعرضت مبادلته بأحسن تيس عند أبيها.",
                "Your saluki circled the scattered flock like a born sheepdog and had them bunched in minutes. The girl declared it the finest dog in the world and offered to trade her father's best billy goat for it.") { good("ghee", 3); morale(6); rep("oasis_league", 4) }
        }
    },

    event("land_sidr_bees", Trigger.TRAVEL) {
        title("عسل السدر", "Sidr Honey")
        text("على جانبي الوادي أشجار سدر عتيقة في كامل زهرها، والهواء يطنّ كوتر مشدود. بين جذوعها خلايا من جذوع نخل مجوّفة، يرعاها نحّال عجوز بعمامة بيضاء يدخّن خلاياه بهدوء من لم يخف شيئًا في حياته. «عسل السدر هالسنة،» يقول ويرفع قرصًا يقطر كالكهرمان، «ما ذقت مثله من عشرين سنة.»",
            "Ancient sidr trees line the wadi in full blossom, and the air hums like a plucked string. Between their trunks stand hives of hollowed palm logs, tended by an old beekeeper in a white turban who smokes them with the calm of a man who has never been afraid of anything. “This year's sidr honey,” he says, lifting a comb that drips like amber, “I haven't tasted its like in twenty years.”")
        cond(biome(Biome.WADI))
        art = "oasis"
        choice("نشتري من عسله", "Buy his honey") {
            requires(gold(60))
            outcome("ثلاث جرار من عسل السدر مختومة بالشمع وبصمة إبهامه. في المدينة سيسألك التجّار أين وجدته، وستبتسم بغموض.",
                "Three jars of sidr honey, sealed with wax and his thumbprint. In the city merchants will ask where you found it, and you will smile mysteriously.") { gold(-60); good("honey", 3) }
        }
        choice("نقايضه بالملح", "Barter salt for honey") {
            requires(hasGood("salt", 10))
            outcome("الوادي بعيد عن الأسواق، والملح فيه عزيز. أخذ عشرة أكياس صغيرة وأعطاكم جرّتين وابتسامة نحّال راضٍ.",
                "The valley is far from any market, and salt is precious here. He took ten small sacks and gave you two jars and a contented beekeeper's smile.") { good("salt", -10); good("honey", 2) }
        }
        choice("نتذوّق ونمضي", "Have a taste and move on") {
            outcome("ملعقة لكلٍّ منكم من القرص مباشرة. قضى الرجال العصر يلعقون أصابعهم ويتفقون أن هذا أجمل ما حدث لهم.",
                "A spoonful each, straight from the comb. The crew spent the afternoon licking their fingers and agreeing it was the best thing that had ever happened to them.") { morale(5) }
        }
    },

    // ───────────────────────────── STEPPE (meadows) ─────────────────────────────

    event("land_good_grazing", Trigger.TRAVEL) {
        title("روضة خضراء", "A Green Meadow")
        text("انفتحت أمامكم روضة خضراء كأن أحدًا بسط سجادة في وسط البر: نَصيّ وعرفج وحَمض تتمايل مع النسيم. شمّت الإبل الرائحة قبلكم، وبدأت تشدّ الخطام وترغي بإلحاح. ثم تأتي ضحكة {actor}: «شوفوهم! كأنهم ما أكلوا من سنة. وش رايكم نريّحهم يوم؟»",
            "A green meadow opens ahead as if someone had unrolled a carpet in the middle of the wilds: bunchgrass, arfaj shrubs and salty hamd swaying in the breeze. The camels smelled it before you did, and are tugging at their halters and grumbling insistently. {actor} laughs: “Look at them! You'd think they hadn't eaten in a year. Shall we give them a day?”")
        cond(biome(Biome.STEPPE))
        art = "camp"
        choice("نريّحهم يومًا في الروضة", "Give them a day in the meadow") {
            outcome("يوم من الشمس والعشب وبلا أحمال. رجعت الإبل لامعة مغرورة، وبصراحة رجع الرجال كذلك.",
                "A day of sun, grass and no loads. The camels came back sleek and smug — and so, frankly, did the crew.") { days(1); camelHealth(12); morale(5) }
        }
        choice("نرعاها ساعة ونمضي", "Graze for an hour and move on") {
            check(Skill.ANIMALS, 3)
            success("قادتها يد {actor} إلى أطيب بقعة، حمض حلو بلا شوك، فأكلت في ساعة ما تأكله في يوم.",
                "{actor} steered them to the best patch — sweet hamd, no thistles — and they ate a day's worth in an hour.") { camelHealth(8) }
            failure("وجدت الإبل رقعة من شجيرة مُرّة أولًا وأتخمت نفسها منها. مع المساء كان بعضها عابسًا ببطون موجوعة.",
                "They found a patch of bitter shrub first and gorged on it. By evening several were sulking with sore bellies.") { camelHealth(-5); morale(-2) }
        }
        choice("نواصل المسير", "Keep moving") {
            outcome("ظلّت الإبل تلتفت إلى الروضة طويلًا بعتاب عميق.",
                "The camels kept looking back over their shoulders at the meadow, with deep reproach.") { morale(-1) }
        }
    },

    event("land_horse_breeders", Trigger.TRAVEL) {
        title("مربط الخيل", "The Horse Stud")
        text("خيام مضروبة على حافة السهل، وحولها أفراس ترعى ومهارها تقفز خلفها كالأطفال. يخرج إليكم صاحب المربط، رجل نحيل بعينين لا تفوتهما حركة، ويمسح على عنق فرس شهباء: «الخيل هذي ما تنباع لأي أحد. بس أنت شكلك تعرف قيمتها… ولا أنا غلطان؟»",
            "Tents are pitched at the edge of the plain, mares grazing around them, their foals bounding behind like children. The stud's master comes out to meet you — a lean man whose eyes miss nothing — and runs a hand down the neck of a dapple-grey mare: “These horses aren't sold to just anyone. But you look like someone who knows their worth… or am I wrong?”")
        cond(biome(Biome.STEPPE))
        art = "camp"
        choice("نشتري فرسًا بسعره", "Buy a horse at his price") {
            requires(gold(210))
            outcome("فرس فتيّة سليمة بذيل مرفوع ومزاج يليق به. سيدفع فيها تجّار المدن جيدًا، إن أبقيتها شبعانة وراضية عنك حتى ذلك الحين.",
                "A sound young mare with a proud tail and a temper to match. City buyers will pay well — if you can keep her fed and fond of you until then.") { gold(-210); good("horses", 1) }
        }
        choice("نساومه على فرس", "Haggle for a horse") {
            requires(gold(170))
            check(Skill.TRADE, 4)
            success("مدحت نسبها خمسة أجيال إلى الوراء، وأصبت في ثلاثة منها. ضحك الرجل وقبل سعرك.",
                "You praised her bloodline back five generations — and got three of them right. He laughed and took your price.") { gold(-170); good("horses", 1) }
            failure("أصغى بأدب، ثم باعها لغيرك وأنت ما زلت تتكلم. نلت على الأقل فنجان حليب نوق مجانًا.",
                "He listened politely, then sold her to someone else while you were still talking. You did get a free cup of camel's milk.") { morale(-2) }
        }
        choice("يتبادل الجمّال معه أسرار الرعاية", "Let your cameleer swap husbandry lore with him") {
            requires(role(Role.CAMELEER))
            outcome("إبل أو خيل، صاحب البهائم يعرف صاحبه. تحدّثا عن الحوافر والعلف حتى منتصف الليل، وودّعكم الرجل بوصفات لإبلكم ودعاء طيب.",
                "Camels or horses, one animal man knows another. They talked hooves and fodder until midnight, and the breeder sent you off with remedies for your camels and his good wishes.") { camelHealth(10); rep("sand_tribes", 4) }
        }
        choice("نتفرّج على الخيل ونمضي", "Admire the horses and move on") {
            outcome("سابقت المهار إبلكم ميلًا بجانب القافلة ثم ملّت. لم يتكلم الرجال بقية اليوم إلا عن الخيل.",
                "The foals raced your camels alongside the caravan for a mile, then lost interest. The crew talked of nothing but horses for the rest of the day.") { morale(4) }
        }
    },

    event("land_spring_flowers", Trigger.TRAVEL) {
        title("ثوب الربيع", "The Plains in Bloom")
        text("بعد أمطار الوسم لبست السهول ثوب الربيع: خزامى بنفسجية حتى الأفق، وأقحوان أبيض، ونَفَل أصفر تتخبّط فيه النحلات. الهواء نفسه معطّر، وأحد الرجال خلع نعليه ومشى حافيًا يضحك كطفل. والإبل تنتقي الزهر بدلع، وتمشي كأنها مدعوّة إلى عرس.",
            "After the autumn rains the plains have put on their spring finery: purple lavender to the horizon, white daisies, yellow clover full of bumbling bees. The very air is perfumed, and one of the men has kicked off his sandals to walk barefoot, laughing like a child. The camels pick at the blossoms daintily and stroll as though they've been invited to a wedding.")
        cond(biome(Biome.STEPPE), season(SeasonPhase.WINTER, SeasonPhase.SPRING))
        art = "camp"
        choice("نجمع الخزامى والأعشاب", "Gather lavender and herbs") {
            outcome("يوم من القطف، وصارت القافلة كلها مع المساء تفوح كدكّان عطّار. ستجفّ الحزم على الأحمال وتُباع في أي بلدة.",
                "A day of picking, and by evening the whole caravan smelled like a perfumer's shop. The bundles will dry on the packs and sell in any town.") { days(1); good("herbs", 4); morale(3) }
        }
        choice("نخيّم يومًا ونستمتع", "Camp for a day and simply enjoy it") {
            outcome("لا بيع ولا عجلة ولا جدال. زهر وقهوة وسماء زرقاء كأنها غُسلت للتو.",
                "No trading, no hurry, no arguments. Just flowers, coffee, and a sky so blue it looked freshly washed.") { days(1); morale(10); health(5) }
        }
        choice("نتنشّق العطر ونواصل", "Breathe deep and press on") {
            outcome("لم تتوقفوا، لكن أحدًا لم يمشِ مسرعًا أيضًا.", "You didn't stop — but nobody walked fast, either.") { morale(4) }
        }
    },

    event("land_bustard_falcon", Trigger.TRAVEL) {
        title("الحبارى والصقر", "Bustard and Falcon")
        text("طارت من بين الشجيرات حبارى سمينة، ثم حطّت على مسافة رمية حجر تتظاهر بأنها لم ترَكم. في الأفق فرسان بدو يرفعون الصقور على قبضاتهم، والمنافسة بادية في عيونهم. ثم همسة {actor}: «لو صدناها قبلهم، بتصير السالفة على كل لسان من هنا للسوق.»",
            "A plump houbara bustard bursts from the scrub, then lands a stone's throw away, pretending it hasn't seen you. On the horizon Bedouin riders raise falcons on their fists, rivalry plain in their eyes. {actor} whispers: “If we take it before they do, the story'll be on every tongue from here to the market.”")
        cond(biome(Biome.STEPPE))
        art = "beast"
        choice("نطلق صقرنا", "Fly your falcon") {
            requires(item("falcon"))
            outcome("ارتفع صقرك، وتعلّق في الهواء، ثم انقضّ كرمح مقذوف. جاء الفرسان البدو يتأملونه، وبقوا للعشاء.",
                "Your falcon climbed, hung, then stooped like a thrown spear. The Bedouin riders cantered over to admire her, and stayed for supper.") { food(6); morale(8); rep("sand_tribes", 5) }
        }
        choice("نجرّب رمية بالقوس", "Try a shot with the bows") {
            requires(item("bows"))
            check(Skill.COMBAT, 3)
            success("سهم واحد، حبارى واحدة، وصمت مذهول بين الصقّارين، ثم تصفيق كريم.",
                "One arrow, one bustard, one stunned silence among the falconers — then generous applause.") { food(5); morale(5); rep("sand_tribes", 3) }
            failure("طاش السهم، وغادرت الحبارى مستاءة. كان الصقّارون أكثر أدبًا من أن يضحكوا قبل أن تبتعدوا عن مسمعهم.",
                "The arrow went wide and the bustard left, offended. The falconers were far too polite to laugh until you were out of earshot.") { morale(-2) }
        }
        choice("نترك الصيد لأهله ونتفرّج", "Leave the hunt to them and watch") {
            outcome("شهدتم مطاردة صقر يقايض الشعراء أجمل أبياتهم ليصفوها. وسُرّ الفرسان بالجمهور، فقاسموكم صيدهم.",
                "You watched a falcon chase that poets would trade their finest verses to describe. Pleased to have an audience, the riders shared their catch.") { food(3); morale(4); rep("sand_tribes", 2) }
        }
    },

    event("land_nomad_herders", Trigger.TRAVEL) {
        title("بيوت الشَّعر", "The Black Tents")
        text("بيوت شعر سوداء منثورة على السهل، وحولها قطعان غنم وإبل ترعى بلا عجلة. يخرج من أكبرها شيخ، دلّة في يد وفنجان في الأخرى، ويرفع صوته من بعيد: «تفضّلوا! القهوة على النار، والدرب ما يطير!» خلفه نساء ينسجن السدو على نول أرضي، وأطفال يركضون ليتفرّجوا على الغرباء.",
            "Black goat-hair tents are scattered across the plain, flocks of sheep and camels grazing unhurriedly around them. From the largest tent an elder emerges, coffee pot in one hand and a cup in the other, calling from afar: “Come in, come in! The coffee's on the fire, and the road won't run away!” Behind him women weave sadu cloth on a ground loom, and children run to stare at the strangers.")
        cond(biome(Biome.STEPPE))
        art = "camp"
        choice("ننزل ضيوفًا على القهوة", "Accept the coffee and the welcome") {
            outcome("ثلاثة فناجين، وتمر، وأخبار الآبار، وجدال طويل حول أيّ سلالات الإبل أفضل. رحلتم ببطون ممتلئة وأصدقاء جدد.",
                "Three cups, dates, news of the wells, and a long argument over which camel breed is best. You left with full bellies and new friends.") { food(4); morale(6); rep("sand_tribes", 5); reveal(1) }
        }
        choice("نشتري منهم سمنًا وصوفًا", "Buy ghee and wool from them") {
            requires(gold(60))
            outcome("سمن في قربة من جلد الماعز، وصوف ما زال يحمل رائحة الغنم. الأسعار عادلة، وزادكم الشيخ محاضرة في حفظ السمن.",
                "Ghee in a goatskin, wool that still smells of sheep. The prices were fair, and the elder threw in a lecture on storing ghee properly.") { gold(-60); good("ghee", 3); good("wool", 4) }
        }
        choice("نشتري نسيج السدو", "Buy a length of sadu weaving") {
            requires(gold(50))
            outcome("نقوش حمراء وسوداء كأنها خريطة لدروب لا يعرفها إلا أهلها. قالت النسّاجة إن كل خط فيها حكاية، ورفضت أن تحكي أيًّا منها.",
                "Red and black patterns like a map of roads only their makers know. The weaver said every line was a story, and refused to tell you a single one.") { gold(-50); good("carpets", 1); rep("weavers", 4) }
        }
        choice("نحيّيهم من بعيد ونمضي", "Wave a greeting and ride on") {
            outcome("أنزل الشيخ دلّته ببطء. رفض القهوة هنا ليس أمرًا صغيرًا.",
                "The elder slowly lowered his coffee pot. Out here, refusing coffee is no small thing.") { rep("sand_tribes", -3) }
        }
    },

    event("land_lame_mare", Trigger.TRAVEL) {
        title("الفرس الشاردة", "The Stray Mare")
        text("فرس كُميت تقف وحدها على السهل رافعةً قائمتها الأمامية، وسرجها المزخرف ما زال مشدودًا على ظهرها. على رقبتها وسم لا تعرفه، وفي عينيها خوف وتعب. لا أثر لفارسها في أي اتجاه. تقترب منها بحذر فلا تهرب، بل تمدّ رأسها نحو قربة الماء.",
            "A bay mare stands alone on the plain, holding up a foreleg, her ornate saddle still cinched on her back. A brand you don't recognise marks her neck, and her eyes are tired and frightened. There's no sign of her rider in any direction. You approach carefully and she doesn't bolt — she stretches her head toward your waterskin.")
        cond(biome(Biome.STEPPE))
        art = "beast"
        choice("نداوي قائمتها ونقودها معنا", "Tend her leg and lead her along") {
            check(Skill.ANIMALS, 3)
            success("شوكة عميقة في باطن الحافر، انتُزعت بصبر وبكثير من الكلام المهدّئ. عرجت خلف إبلكم، ومع المساء كادت لا تعرج أبدًا.",
                "A thorn deep in the sole of her hoof, drawn out with patience and a great deal of soothing nonsense. She limped along behind your camels, and by evening was barely limping at all.") {
                water(-3); morale(4); flag("land_mare_tended"); chain("chain_land_mare_owner", 4)
            }
            failure("كانت القائمة أسوأ مما بدت. تركتموها مرتاحة مرويّة عند راعٍ وعد أن يبحث عن صاحبها.",
                "The leg was worse than it looked. You left her rested and watered with a herder who promised to find her owner.") { water(-3); morale(1) }
        }
        choice("يجبر معالج القافلة قائمتها", "Have your healer splint her leg") {
            requires(role(Role.HEALER))
            outcome("«الوجع وجع، على رجلين ولا على أربع،» قالها معالجك وشمّر. بجبيرة ولفافة مشت الفرس بجانب القافلة كأنها منها منذ الأزل.",
                "“Pain is pain, on two legs or four,” said your healer, rolling up a sleeve. Splinted and padded, the mare walked beside the caravan as if she had always belonged to it.") {
                water(-3); morale(5); flag("land_mare_tended"); chain("chain_land_mare_owner", 4)
            }
        }
        choice("نسقيها ونتركها", "Water her and leave her be") {
            outcome("ملأتم لها إناء، وانتظرتم حتى شربت، ومضيتم. حين التفتّم كانت ما تزال واقفة تنظر إليكم.",
                "You filled a bowl, watched her drink, and rode on. When you looked back she was still standing there, watching you go.") { water(-2); morale(-3) }
        }
    },

    event("land_truffles", Trigger.TRAVEL) {
        title("موسم الفقع", "Truffle Season")
        text("تمتدّ يد {actor} إلى شقّ صغير في التربة وتتحسّسه كمن يقرأ رسالة، ثم تعلو الصيحة: «فقع! الأرض متفطّرة، والفقع تحتها!» بعد أمطار الوسم ينتفخ الكمأ تحت تراب السهل، ولا يعرف مكانه إلا من يقرأ تشقّق الأرض. وفي الأفق ناس آخرون منحنون يبحثون بالعصي، فالخبر ينتشر سريعًا.",
            "{actor} crouches and runs a finger along a small crack in the soil, like someone reading a letter. Then the cry goes up: “Truffles! The ground's split — there's faq'a underneath!” After the autumn rains desert truffles swell beneath the plain, and only those who can read cracked earth know where. On the horizon other folk are already stooped over, probing with sticks; word travels fast.")
        cond(biome(Biome.STEPPE), season(SeasonPhase.WINTER, SeasonPhase.SPRING))
        art = "camp"
        choice("ننبش السهل يومًا كاملًا", "Spend a day digging") {
            check(Skill.PROVISION, 3)
            success("كمأ بحجم القبضة، شاحب برائحة التراب، كيس كامل منه. بعضه للقدر، والباقي اشتراه منكم مارّ بسعر الفضة تقريبًا.",
                "Fist-sized truffles, pale and earthy, a whole sackful. Some for the pot, and the rest bought by a passing dealer for very nearly their weight in silver.") { days(1); food(8); gold(50) }
            failure("حجارة في الغالب، وبضع حبات بحجم الحمّص، وسحلية متفاجئة جدًا.",
                "Mostly stones, a few chickpea-sized truffles, and one very surprised lizard.") { days(1); food(3) }
        }
        choice("يطبخها الطبّاخ مع الرز", "Let your cook make truffle rice") {
            requires(role(Role.COOK))
            outcome("فقع مقلي بالسمن ومقلّب في الرز مع رشّة ملح. أكل الرجال في صمت خاشع، وهذا ما لم يحدث في هذه القافلة قط.",
                "Truffles fried in ghee and folded into rice with a pinch of salt. The crew ate in reverent silence, which for this crew was unheard of.") { food(4); morale(10) }
        }
        choice("نشتري سلّة من الباحثين", "Buy a basket from the other diggers") {
            requires(gold(20))
            outcome("سلّة متوسطة بسعر متوسط، ورجل يقسم أنها من أحسن أرض في السهل. كان العشاء جيدًا، وهذا يكفي.",
                "A middling basket at a middling price from a man who swore it came from the best ground on the plain. Supper was good, and that's enough.") { gold(-20); food(6); morale(4) }
        }
    },

    event("land_wolves_flock", Trigger.TRAVEL) {
        title("ذئاب عند الغسق", "Wolves at Dusk")
        text("عند الغسق ينبح كلب راعٍ بجنون. على التل المقابل قطيع غنم متجمّع في رعب، وحوله ظلال رمادية تتحرك بصبر الصيادين: ذئاب، خمسة أو ستة. الراعي فتى نحيل يلوّح بعصاه ويصيح، لكن صوته يرتجف. الذئاب لم تنتبه لكم بعد.",
            "At dusk a shepherd's dog is barking itself hoarse. On the facing hill a flock of sheep huddles in terror, and around it grey shadows move with a hunter's patience: wolves, five or six of them. The shepherd is a skinny lad waving his staff and shouting, but his voice is shaking. The wolves haven't noticed you yet.")
        cond(biome(Biome.STEPPE))
        art = "beast"
        choice("نهبّ لنجدته", "Charge to his rescue") {
            outcome("انتبهت الذئاب لكم الآن. ولم تهرب.", "The wolves noticed you now. They didn't run.") { rep("sand_tribes", 4); encounter("wolves") }
        }
        choice("نشعل المشاعل ونطرق القدور", "Light torches and bang the pots") {
            check(Skill.COMBAT, 2)
            success("نار، ونحاس يرنّ، ورجال يصرخون بأعلى أصواتهم. قررت الذئاب أن هذا القطيع لا يستحق الصداع وذابت في الظلام. وأرسل أبو الفتى خروفًا إلى مخيمكم.",
                "Fire, clanging copper and a lot of very loud men. The wolves decided this flock wasn't worth the headache and melted into the dark. The lad's father sent a sheep to your camp.") { good("sheep", 1); morale(5); rep("sand_tribes", 4) }
            failure("فرّقت الجلبة الذئاب… والغنم، وإبلكم أيضًا. قضيتم نصف الليل تجمعون الجميع.",
                "The racket scattered the wolves — and the sheep, and your own camels. You spent half the night rounding everyone up.") { days(1); camelHealth(-4); rep("sand_tribes", 2) }
        }
        choice("نرمي سهمًا تحذيريًا", "Loose a warning arrow") {
            requires(item("bows"))
            outcome("هسهس سهم واحد وانغرس في التراب عند قدمي كبير الذئاب. فهمت الذئاب الرسالة تمامًا ورحلت بلا نقاش.",
                "A single arrow hissed into the earth at the pack leader's feet. The wolves understood perfectly and left without further discussion.") { morale(4); rep("sand_tribes", 5) }
        }
        choice("نبتعد بهدوء قبل أن ترانا", "Slip away before they see us") {
            outcome("قدتم الإبل بهدوء في الاتجاه الآخر. خلفكم استمر النباح طويلًا. لم يتكلم أحد كثيرًا تلك الليلة.",
                "You led the camels quietly the other way. Behind you the barking went on a long time. Nobody said much that night.") { morale(-5) }
        }
    },

    event("land_wusum_cairn", Trigger.TRAVEL) {
        title("رجم الوسوم", "The Cairn of Brands")
        text("على مرتفع صغير رُجمٌ من الحجارة بطول رجل، وعلى حجارته وسوم منقوشة: خطوط ودوائر وأهلّة، كل وسم علامة قوم مرّوا من هنا وتركوا إشارتهم لمن بعدهم. بعضها حديث، وبعضها أكلته الريح. يقال إن من يقرأ الرجم يعرف أين الماء وأين الخطر، ومن لا يقرؤه يرى كومة حجارة.",
            "On a low rise stands a man-high cairn, its stones carved with clan brands: lines, circles and crescents, each the mark of folk who passed this way and left a sign for whoever came after. Some are fresh; some have been eaten by the wind. They say whoever can read the cairn knows where the water is and where the danger lies. Everyone else sees a pile of rocks.")
        cond(biome(Biome.STEPPE))
        art = "road"
        choice("نقرأ الوسوم", "Read the brands") {
            check(Skill.LORE, 3)
            success("هذا الوسم: ماء طيب على مسيرة يومين شرقًا. وذاك: بئر عليها جباة، تجنّبوها. وهذا المحفور حديثًا: «الدرب الشمالي آمن هذا الموسم».",
                "This mark: good water two days east. That one: a well with toll-takers — avoid. And this one, freshly scratched: “The northern road is safe this season.”") { reveal(3) }
            failure("قرأتموها بثقة وأخطأتم في أغلبها. كلّفكم الالتفاف الذي اخترتموه بناءً عليها يومًا كاملًا.",
                "You read them confidently and mostly wrongly. The detour you took on their advice cost you a whole day.") { days(1); reveal(1) }
        }
        choice("يقرؤها راوي القافلة بنظرة", "Let your scholar read them at a glance") {
            requires(role(Role.SCHOLAR))
            outcome("سرد راويك أسماء الأقوام كشجرة نسب: من مرّ ومتى وبأي مزاج. ثم نُقش وسم قافلتكم تحتها بحجر حاد.",
                "Your scholar reeled off the clans like a family tree — who passed, when, and in what mood — then carved your caravan's own mark beneath theirs with a sharp stone.") { reveal(3); morale(3) }
        }
        choice("نضيف حجرًا ونمضي", "Add a stone and move on") {
            outcome("العُرف أن يضيف كل عابر حجرًا. فعلتم، وأحسستم بشيء غريب، كأنكم جزء من شيء أكبر منكم.",
                "Custom says every passer-by adds a stone. You did, and felt oddly part of something larger than yourselves.") { morale(3); rep("sand_tribes", 2) }
        }
    },


)
