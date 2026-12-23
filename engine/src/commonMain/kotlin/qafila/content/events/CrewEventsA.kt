package qafila.content.events

import qafila.content.EventDef
import qafila.dsl.*
import qafila.model.*

/**
 * Personal story arcs: two beats per crew member (8 core + 12 from CREW_A).
 * Beat 1 fires ~10 days after joining, beat 2 ~24 days. Flags set in beat 1 unlock hidden choices in beat 2.
 */
val CREW_EVENTS_A: List<EventDef> = listOf(
    // ------------------------------------------------------------------ salem (guide)
    event("salem_story_1", Trigger.CREW) {
        crew = "salem"
        art = "well"
        title("دليلان وبئر واحدة", "Two Guides, One Well")
        text("عند البئر يجلس دليل عجوز يُدعى مبارك أبو نجم، ما إن رأى {actor} حتى ضحك: «ما زلت تمشي ورا النجوم يا سالم؟ أنا أعرف درب أقصر من دربك بنص يوم!» احمرّ وجه سالم، والتفت إليك ينتظر كلمتك. أما الرجال فتركوا القِرَب وتحلّقوا، فلا شيء يسلّي القافلة مثل خصومة بين دليلين.",
            "At the well sits an old guide called Mubarak Abu Najm, who bursts out laughing at the sight of {actor}. “Still chasing stars, Salem? I know a road half a day shorter than yours!” Salem's ears turn red, and he looks to you for the word. The crew abandon the waterskins and gather round: nothing entertains a caravan like two guides squabbling.")
        choice("خلّ سالم يثبت دربه", "Let Salem prove his road") {
            check(Skill.NAVIGATION, 3)
            success("قاد سالم القافلة في درب لم يعرفه أبو نجم نفسه، ووصلتم قبل الموعد. ظلّ يدندن طوال الطريق.",
                "Salem led you down a track even Abu Najm didn't know, and you arrived ahead of time. He hummed the whole way.") {
                reveal(2); morale(5); actorMorale(10); flag("salem_won_wager")
            }
            failure("انتهى الدرب المختصر إلى كثيب لا يُعبر، فعدتم أدراجكم. لم ينطق سالم بكلمة حتى المساء.",
                "The shortcut ended at an impassable dune and you had to double back. Salem didn't say a word until nightfall.") {
                days(1); water(-4); actorMorale(-10); flag("salem_humbled")
            }
        }
        choice("نستأجر أبا نجم يومًا ونرى", "Hire Abu Najm for a day and see") {
            requires(gold(30))
            outcome("كان درب العجوز أقصر فعلًا. دفعت أجره، وتعلّمت القافلة دربًا جديدًا، وتعلّم سالم شيئًا عن التواضع وهو يغلي.",
                "The old man's road really was shorter. You paid his fee, the caravan learned a new track, and Salem learned something about humility while quietly fuming.") {
                gold(-30); reveal(3); actorMorale(-8); flag("salem_humbled")
            }
        }
        choice("وفّروا أنفاسكم للدرب", "Save your breath for the road") {
            outcome("ضحك الرجال، وتمتم سالم أن الأيام بينهما. على الأقل لم يخسر أحد شيئًا… إلا الفرجة.",
                "The crew laughed, and Salem muttered that time would tell. At least nobody lost anything, except the show.") {
                morale(2); actorMorale(-3)
            }
        }
    },
    event("salem_story_2", Trigger.CREW) {
        crew = "salem"
        art = "night"
        title("الليلة التي ضلّ فيها سالم", "The Night Salem Got Lost")
        text("حول النار، وبعد أن نام الجميع، اعترف {actor} بصوت خافت: «تدري؟ ضعت مرة. كنت صبيًا، ولحقت حُوارًا شاردًا حتى غابت المضارب عن عيني. لقيتني راعية عجوز اسمها أم هلال، وعلّمتني أول نجم عرفته.» سكت قليلًا ثم أضاف: «مضاربها على نص يوم من هنا. ودّي أردّ لها شيئًا من الجميل.»",
            "Around the fire, after the others have fallen asleep, {actor} admits in a low voice: “You know, I did get lost once. I was a boy, chasing a stray calf until the tents vanished. An old herdswoman called Umm Hilal found me and taught me the first star I ever knew.” He pauses. “Her camp is half a day from here. I'd like to repay her.”")
        choice("نعرّج عليها ومعنا الهدايا", "Take the detour, gifts and all") {
            outcome("استقبلته أم هلال كأنه ما زال ذلك الصبي، وأرته نجمًا آخر لم يكن يعرفه. عاد سالم أخفّ قلبًا وأحدّ بصرًا.",
                "Umm Hilal greeted him as if he were still that boy, and showed him one more star he'd never known. Salem came back lighter of heart and sharper of eye.") {
                days(1); food(-4); morale(5); actorSkill(Skill.NAVIGATION, 1); actorMorale(10)
            }
        }
        choice("نرسل لها تمرًا مع راعٍ عابر", "Send her dates with a passing herder") {
            requires(hasGood("dates", 5))
            outcome("حمّل سالم الراعي التمر ووصيّة طويلة جدًا. لم يرها، لكنه نام تلك الليلة مبتسمًا.",
                "Salem loaded the herder with dates and a very long message. He didn't see her, but he slept smiling that night.") {
                good("dates", -5); actorMorale(8); rep("sand_tribes", 3)
            }
        }
        choice("«يعني صارت مرتين؟»", "“So that makes twice, then?”") {
            requires(flag("salem_humbled")); hiddenIfLocked()
            outcome("انفجر سالم ضاحكًا على نفسه لأول مرة، فصحا نصف الركب على ضحكته. قال: «الدليل اللي ما ضاع، ما تعلّم.»",
                "Salem burst out laughing at himself for the first time, waking half the camp. “A guide who's never been lost,” he said, “has never learned anything.”") {
                morale(8); actorMorale(8)
            }
        }
        choice("لا نملك يومًا نضيّعه", "We can't spare a day") {
            outcome("هزّ سالم رأسه بهدوء وعاد إلى نجومه. لكنه ظل ينظر جهة مضاربها حتى غابت.",
                "Salem nodded quietly and went back to his stars. But he kept looking toward her camp until it was gone.") {
                actorMorale(-10)
            }
        }
    },

    // ------------------------------------------------------------------ hessa (cook)
    event("hessa_story_1", Trigger.CREW) {
        crew = "hessa"
        art = "camp"
        title("بهار الجدّة", "Grandmother's Blend")
        text("تقلّب {actor} القدر وتتذوّق، ثم تتأفف للمرة العاشرة: «فيه شي ناقص! جدتي كانت تحط بهارها في المرق فيجي الجيران من آخر الفريج.» رحلت الجدة وأخذت معها سرّ الخلطة، وحصة مقتنعة أن مكوّنًا واحدًا فقط يفصلها عنه. تنظر إلى حمولتك بعينين لامعتين، وإلى المؤونة بعينين ألمع.",
            "{actor} stirs, tastes, and sighs for the tenth time. “Something's missing! When Grandmother spiced a stew, the neighbours came running from the far end of the lane.” The old lady took her secret blend with her, and Hessa is convinced she's one ingredient away from it. She eyes your cargo hopefully, and your provisions even more hopefully.")
        choice("خذي من بهاراتنا ما تحتاجين", "Take what you need from our spices") {
            requires(hasCategory(GoodCategory.SPICE, 2))
            check(Skill.PROVISION, 3)
            success("صاحت حصة: «هذا هو!» وانتشرت الرائحة حتى جاء رعاة من بعيد يسألون. طبخة لن ينساها أحد.",
                "“That's it!” Hessa shrieked, and the smell drifted so far that herders wandered over to ask. Nobody will forget that stew.") {
                goodCat(GoodCategory.SPICE, -2); morale(8); actorMorale(10); flag("hessa_blend")
            }
            failure("لم تجده، لكن كل محاولة كانت ألذّ من التي قبلها. والرجال لا يشتكون أبدًا.",
                "She didn't find it, but each attempt was tastier than the last. The crew aren't complaining.") {
                goodCat(GoodCategory.SPICE, -2); morale(4); actorMorale(2)
            }
        }
        choice("ابحثي عن عشبة برية عند الوقفة القادمة", "Forage for wild herbs at the next halt") {
            check(Skill.PROVISION, 2)
            success("عادت بحزمة أعشاب وابتسامة عريضة: لم تجد السر، لكنها وجدت ما يُباع.",
                "She came back with an armful of herbs and a grin: not the secret, but something worth selling.") {
                good("herbs", 3); actorMorale(4)
            }
            failure("عادت بأشواك في ثوبها وخيبة في وجهها، وتأخر العشاء.",
                "She came back with thorns in her dress, disappointment on her face, and dinner running late.") {
                food(-2); actorMorale(-3)
            }
        }
        choice("طبخك يكفينا كما هو", "Your cooking suits us just fine") {
            outcome("ابتسمت مجاملةً، لكن القدر بقي بلا روح تلك الليلة.",
                "She smiled politely, but the pot had no soul that night.") {
                morale(1); actorMorale(-5)
            }
        }
    },
    event("hessa_story_2", Trigger.CREW) {
        crew = "hessa"
        art = "camp"
        title("مبارزة القدور", "A Duel of Pots")
        text("طبّاخ قافلة نازلة بجواركم، رجل ضخم اسمه حمدان، تذوّق قهوة {actor} وأعلن بصوت عالٍ أنها «تمشي». اشتعلت حصة: «تمشي؟! تعال نتبارى قدّام الركبين!» وافق حمدان، ووضع رهانه طقم قهوة نحاسيًا يلمع. جلس رجال القافلتين حكّامًا، وإن كان الجوع هو الحَكَم الحقيقي.",
            "The cook of a neighbouring caravan, a huge man named Hamdan, tastes {actor}'s coffee and declares loudly that it's “fine.” Hessa ignites. “Fine?! Let's have a cook-off, right here, in front of both caravans!” Hamdan accepts and stakes a gleaming copper coffee set. The crews of both caravans sit down as judges, though hunger is doing most of the judging.")
        choice("أخرجي خلطة الجدة", "Bring out Grandmother's blend") {
            requires(flag("hessa_blend")); hiddenIfLocked()
            outcome("من أول لقمة سكت الجميع، حتى حمدان. سلّمها طقم القهوة وطلب أن يصير تلميذها.",
                "At the first bite everyone fell silent, Hamdan included. He handed over the coffee set and asked to be her student.") {
                item("coffee_set"); actorSkill(Skill.PROVISION, 1); morale(8); actorMorale(12)
            }
        }
        choice("اغلبيه بما عندك", "Beat him with what you've got") {
            check(Skill.PROVISION, 4)
            success("فازت بفارق لقمة واحدة، وحملت طقم القهوة كأنه سيف غنيمة.",
                "She won by a single mouthful, and carried off the coffee set like a captured sword.") {
                item("coffee_set"); actorSkill(Skill.PROVISION, 1); actorMorale(10)
            }
            failure("خسرت بفارق رشّة ملح، وقضت الليل تشرح لماذا كان الحكم ظالمًا.",
                "She lost by a pinch of salt, and spent the night explaining why the judging was rigged.") {
                morale(2); actorMorale(-8)
            }
        }
        choice("اقترحي وليمة مشتركة بدل المبارزة", "Suggest a shared feast instead") {
            requires(foodAtLeast(12))
            outcome("طبخ الاثنان جنبًا إلى جنب، وأكلت القافلتان حتى غفتا. صار حمدان صديقًا، ورفاقه يمدحون اسمك في كل منزل.",
                "They cooked side by side and both caravans ate until they dozed off. Hamdan became a friend, and his crew now praise your name at every stop.") {
                food(-6); morale(10); rep("cameleers", 5)
            }
        }
        choice("لا وقت للمبارزات", "No time for cook-offs") {
            outcome("جمعت حصة قدورها بصمت جريح، وكانت قهوة الصباح مُرّة عن قصد.",
                "Hessa packed her pots in wounded silence, and the morning coffee was pointedly bitter.") {
                actorMorale(-6)
            }
        }
    },

    // ------------------------------------------------------------------ rashid (guard)
    event("rashid_story_1", Trigger.CREW) {
        crew = "rashid"
        art = "road"
        title("وجه من الماضي", "A Face from the Past")
        text("اعترضت دورية من حرس الدروب طريقكم، وما إن رأى قائدها {actor} حتى تجهّم: «راشد؟ تركت الحرس من غير إذن، وفي ذمتك سنة خدمة!» لم ينكر راشد ولم يدافع عن نفسه، بل شدّ قبضته على عصاه فقط. الحرس ينتظرون، ورجالك ينظرون إليك.",
            "A Road Warden patrol blocks your way, and the moment its captain sees {actor}, his face hardens. “Rashid? You left the Wardens without leave, and you still owe a year's service!” Rashid neither denies it nor defends himself; he only tightens his grip on his staff. The wardens wait. Your crew look at you.")
        choice("نتكلم نيابة عنه", "Speak up for him") {
            check(Skill.TRADE, 3)
            success("أقنعت القائد أن راشد يخدم الدروب معك أكثر مما خدمها في الحرس. لوّح بيده: «خلاص، روحوا.»",
                "You convinced the captain that Rashid serves the roads better with you than he ever did in uniform. He waved a hand. “Fine. Go.”") {
                rep("road_wardens", 3); actorMorale(10); flag("rashid_cleared")
            }
            failure("لم يقتنع القائد، ودوّن اسمك بجانب اسم راشد في دفتره. لن تنسى المخافر هذا.",
                "The captain wasn't convinced, and wrote your name beside Rashid's in his ledger. The outposts won't forget.") {
                rep("road_wardens", -5); actorMorale(4)
            }
        }
        choice("ندفع عنه بدل الخدمة", "Pay off his service") {
            requires(gold(60))
            outcome("عدّ القائد الدنانير ومزّق الورقة. ونظر إليك راشد نظرة رجل لا ينسى دَينًا.",
                "The captain counted the coins and tore up the paper. Rashid gave you the look of a man who never forgets a debt.") {
                gold(-60); actorMorale(8); flag("rashid_cleared")
            }
        }
        choice("دعه يحكي قصته", "Let him tell his side") {
            outcome("قال راشد بهدوء إنه رفض أمرًا بحرق مضارب رعاة لم يفعلوا شيئًا. سكت القائد طويلًا، ثم مضى دون كلمة. ورجالك صاروا ينظرون إلى راشد بعين أخرى.",
                "Rashid said quietly that he'd refused an order to burn a herders' camp that had done nothing wrong. The captain was silent a long while, then rode off without a word. Your crew look at Rashid differently now.") {
                rep("road_wardens", -3); morale(5)
            }
        }
    },
    event("rashid_story_2", Trigger.CREW) {
        crew = "rashid"
        art = "camp"
        title("الرعاة لا ينسون", "The Herders Remember")
        text("اقترب من مخيمكم كبير رعاة ومعه أبناؤه، وما إن رأى {actor} حتى عانقه طويلًا. هذه هي المضارب التي رفض راشد أن يحرقها قبل سنين. يقول العجوز: «بيتنا بيتك يا راشد. ابقَ عندنا حارسًا، ولك من الحلال ما تبي.» راشد صامت، لكن عينيه تقولان إنه تعب من الدروب.",
            "A herders' elder approaches your camp with his sons, and at the sight of {actor} he embraces him for a long moment. This is the camp Rashid refused to burn, years ago. “Our home is your home, Rashid,” the old man says. “Stay with us as our guardian, and take whatever flock you wish.” Rashid says nothing, but his eyes say he is tired of roads.")
        choice("اذهب يا راشد، تستحق بيتًا", "Go, Rashid. You've earned a home") {
            outcome("ودّعك راشد بقبضة على كتفك. وأهداك العجوز نعاجًا وعهدًا: من يمرّ بدروبهم باسمك لا يُمسّ.",
                "Rashid bid you farewell with a grip on your shoulder. The elder gave you ewes and a promise: anyone travelling their roads in your name will come to no harm.") {
                actorLeaves(); good("sheep", 3); rep("sand_tribes", 8); morale(3)
            }
        }
        choice("نزيد أجرك إن بقيت", "We'll raise your pay if you stay") {
            requires(gold(50))
            outcome("هزّ راشد رأسه: «ما هو المال… بس ما أترك شغل نصّه خلص.» ودفعتَ العلاوة على كل حال، فقد استحقها.",
                "Rashid shook his head. “It's not the money… I just don't leave a job half done.” You paid the bonus anyway; he'd earned it.") {
                gold(-50); actorMorale(12); actorSkill(Skill.COMBAT, 1)
            }
        }
        choice("«صار لك بيتان: الحرس ونحن»", "“You have two homes now: the Wardens and us”") {
            requires(flag("rashid_cleared")); hiddenIfLocked()
            outcome("ابتسم راشد لأول مرة منذ عرفته. وأخرج العجوز رمزًا قديمًا لحرس الدروب كان راشد قد تركه عندهم، وأعاده إليه.",
                "Rashid smiled for the first time since you've known him. The elder produced an old Road Warden token Rashid had left with them long ago, and gave it back.") {
                item("wardens_token"); actorMorale(12); rep("sand_tribes", 4)
            }
        }
        choice("نقبل الضيافة ونمضي", "Accept their hospitality and move on") {
            outcome("أكلتم وشربتم، وملأ الرعاة قِرَبكم. مضى راشد معكم، لكنه التفت كثيرًا.",
                "You ate, you drank, and the herders filled your waterskins. Rashid rode on with you, but he looked back often.") {
                food(6); water(5); actorMorale(-4)
            }
        }
    },

    // ------------------------------------------------------------------ fahad (negotiator)
    event("fahad_story_1", Trigger.CREW) {
        crew = "fahad"
        art = "market"
        title("معلّم فهد القديم", "Fahad's Old Master")
        text("نادى تاجر سمين بعمامة مذهّبة: «فهد! يا ولدي!» فتجمّد {actor} في مكانه. هذا أبو سلّوم، معلّمه القديم الذي علّمه المساومة، ثم صرفه دون أجر سنته الأخيرة. يبتسم أبو سلّوم كأن شيئًا لم يكن، ويعرض عليكم صفقة. يهمس فهد: «خلّني أردّ له الدرس.»",
            "A portly merchant in a gold-trimmed turban calls out, “Fahad! My boy!” and {actor} freezes. This is Abu Sallum, his old master, who taught him to haggle and then dismissed him without his final year's wages. Abu Sallum beams as if nothing ever happened and offers you a deal. Fahad whispers, “Let me return the lesson.”")
        choice("تفضّل يا فهد، الصفقة لك", "Go ahead, Fahad. The deal is yours") {
            check(Skill.TRADE, 4)
            success("ساوم فهد حتى تصبّب أبو سلّوم عرقًا، ثم ضحك العجوز وقال: «ربّيتك زين.» ودفع الفرق، ومعه أجر السنة.",
                "Fahad haggled until Abu Sallum was sweating through his turban. Then the old man laughed. “I raised you well.” He paid the difference, and the year's wages with it.") {
                gold(90); actorMorale(12); flag("fahad_paid")
            }
            failure("ما زال أبو سلّوم هو الأستاذ. خرجتم من الصفقة أفقر قليلًا، وفهد أكثر تواضعًا بكثير.",
                "Abu Sallum is still the master. You came out of the deal slightly poorer, and Fahad considerably humbler.") {
                gold(-30); actorMorale(-8)
            }
        }
        choice("نطالبه بحق فهد أمام بيت الصرف", "Press Fahad's claim before the money-changers") {
            requires(rep("money_changers", 10))
            outcome("ما إن ذُكر بيت الصرف حتى أخرج أبو سلّوم كيسه. السمعة عند الصيارفة أغلى من الذهب.",
                "The mere mention of the House of Exchange had Abu Sallum reaching for his purse. With money-changers, reputation is worth more than gold.") {
                gold(60); actorMorale(8); flag("fahad_paid")
            }
        }
        choice("اللي فات مات", "Let bygones be bygones") {
            outcome("عانق فهد معلّمه على مضض. نشر أبو سلّوم في السوق أن رجالك أهل كرم، لكن فهد بقي متجهّمًا يومين.",
                "Fahad embraced his old master through gritted teeth. Abu Sallum told the whole market how gracious your people are, but Fahad sulked for two days.") {
                rep("money_changers", 4); actorMorale(-6)
            }
        }
    },
    event("fahad_story_2", Trigger.CREW) {
        crew = "fahad"
        art = "market"
        title("دكّان باسمه", "A Shop With His Name")
        text("في الليل يمسك {actor} بذراعك ويُخرج دفترًا صغيرًا فيه كل دينار ادّخره منذ عشر سنين، مكتوبًا بخط صغير مرتّب. «فيه دكان في سوق المدينة، صاحبه شايب ودّه يرتاح. لو اشتريته بعد الموسم… بس ناقصني شوي.» لأول مرة ترى فهد لا يساوم، بل يرجو.",
            "At night {actor} takes your arm and pulls out a little ledger holding every dinar he has saved in ten years, in small, tidy handwriting. “There's a shop in the city market. The old owner wants to retire. If I could buy it after the season… but I'm a little short.” For the first time you see Fahad not haggling, but hoping.")
        choice("نقرضك الفرق", "We'll lend you the difference") {
            requires(gold(100))
            outcome("كتب فهد صكّ الدين بيد مرتجفة، وأقسم أن يعمل ضعف جهده حتى آخر الموسم. وفعلًا، صار ينتزع الأسعار من التجار كما يُعصر الماء من القماش.",
                "Fahad wrote out the note with a trembling hand and swore to work twice as hard until the season's end. And he does: now he wrings prices out of merchants like water from a cloth.") {
                gold(-100); actorSkill(Skill.TRADE, 1); actorMorale(15)
            }
        }
        choice("نساعدك تنزّل السعر", "Help him talk the price down") {
            check(Skill.TRADE, 4)
            success("أقنعتما الشايب أن يحجز الدكان لفهد حتى نهاية الموسم بعربون صغير. فهد يكاد يطير.",
                "Together you persuaded the old man to hold the shop for Fahad until season's end for a small deposit. Fahad is practically floating.") {
                gold(-20); actorMorale(12)
            }
            failure("جاء تاجر آخر ودفع نقدًا. حاول فهد أن يبتسم، ولم يفلح.",
                "Another merchant turned up and paid in cash. Fahad tried to smile, and didn't manage it.") {
                actorMorale(-6)
            }
        }
        choice("«أجر أبي سلّوم يكفي!»", "“Abu Sallum's back pay covers it!”") {
            requires(flag("fahad_paid")); hiddenIfLocked()
            outcome("ضحك فهد حتى دمعت عيناه: المال الذي انتزعه من معلّمه سيشتري دكانه. «بسمّيه: دكان الدرس الأخير.»",
                "Fahad laughed until his eyes watered: the money he wrung from his old master will buy his shop. “I'll call it The Last Lesson.”") {
                actorSkill(Skill.TRADE, 1); actorMorale(15); rep("great_market", 4)
            }
        }
        choice("ليس هذا الموسم يا فهد", "Not this season, Fahad") {
            outcome("أغلق فهد دفتره بعناية وقال: «السنة الجاية، إن شاء الله.» لكن صوته كان أخفض من عادته.",
                "Fahad closed his ledger carefully. “Next year, then.” But his voice was quieter than usual.") {
                actorMorale(-8)
            }
        }
    },

    // ------------------------------------------------------------------ maryam (healer)
    event("maryam_story_1", Trigger.CREW) {
        crew = "maryam"
        art = "camp"
        title("التلميذة العنيدة", "The Stubborn Apprentice")
        text("اكتشف الرجال فتاة تسلّلت بين الأحمال في آخر منزل نزلتموه: نوف، ابنة الحدّاد، وفي يدها صرّة أعشاب جمعتها بنفسها، تريد أن تتعلّم الطب على يد {actor}. «أهلي يدرون… تقريبًا.» عقدت مريم ذراعيها بصرامة، لكنها أخفت ابتسامة: كانت هي نفسها هكذا ذات يوم، وربما أعند.",
            "The crew discover a girl who slipped in among the packs at your last stop: Nouf, the smith's daughter, clutching a pouch of herbs she picked herself and determined to learn healing from {actor}. “My family knows… more or less.” Maryam folds her arms sternly, but hides a smile. She was exactly like this once, and possibly more stubborn.")
        choice("تبقى تلميذةً معنا لبعض الوقت", "She can stay as an apprentice for a while") {
            outcome("صارت نوف ظلّ مريم: تطحن الأعشاب، وتغلي الماء، وتسأل ألف سؤال في اليوم. والقافلة تأكل أكثر قليلًا.",
                "Nouf became Maryam's shadow: grinding herbs, boiling water, asking a thousand questions a day. The caravan eats a little more.") {
                food(-5); morale(4); actorMorale(10); flag("maryam_apprentice")
            }
        }
        choice("امتحنيها أولًا", "Test her first") {
            check(Skill.MEDICINE, 3)
            success("ضمّدت نوف جرحًا في يد جمّال أحسن من كثير من الكبار. قالت مريم باقتضاب: «تبقى.»",
                "Nouf dressed a cameleer's cut better than many grown healers. “She stays,” said Maryam, briefly.") {
                food(-3); good("herbs", 2); actorMorale(8); flag("maryam_apprentice")
            }
            failure("أُغمي على نوف عند أول جرح. أعادها رجالك إلى أهلها مع رسالة لطيفة من مريم.",
                "Nouf fainted at the first wound. Your crew took her home with a kind note from Maryam.") {
                days(1); morale(2)
            }
        }
        choice("نعيدها إلى أهلها فورًا", "Send her straight home") {
            outcome("بكت نوف قليلًا، فأعطتها مريم كيس أعشاب ووصيّة: «تعلّمي أسماءها، وأنا أرجع لك.»",
                "Nouf cried a little, and Maryam gave her a pouch of herbs and a promise: “Learn their names, and I'll come back for you.”") {
                days(1); repLocal(3); actorMorale(-3)
            }
        }
    },
    event("maryam_story_2", Trigger.CREW) {
        crew = "maryam"
        art = "mountain"
        title("حمّى المساء", "The Evening Fever")
        text("حمّى خفيفة تسري بين الرجال: رؤوس ثقيلة وعيون محمرّة. تقول {actor} إن علاجها عشبة مُرّة لا تنبت إلا في شقوق الصخر العالية، وفي هذا الوقت من السنة بالذات. «أقدر أتسلّق لها، بس الصخر هنا ما يرحم.» الرجال يتأوّهون، والإبل تنظر إليهم باستخفاف واضح.",
            "A mild fever is creeping through the crew: heavy heads, red eyes. {actor} says the cure is a bitter herb that grows only in high rock crevices, and only at this time of year. “I can climb for it, but these rocks show no mercy.” The men groan; the camels watch them with open contempt.")
        choice("نوف وجدت العشبة!", "Nouf has already found it!") {
            requires(flag("maryam_apprentice")); hiddenIfLocked()
            outcome("أخرجت نوف من حزامها حزمة العشبة التي جمعتها خِلسة وهي تتعلّم. نظرت إليها مريم بفخر، وتعلّمت منها، لأول مرة، طريقة تجفيف لم تعرفها.",
                "Nouf pulled from her sash a bundle of the herb she'd gathered on the sly while learning. Maryam looked at her with pride, and learned, for once, a drying method she'd never seen.") {
                healAll(); actorSkill(Skill.MEDICINE, 1); morale(6)
            }
        }
        choice("تسلّقي يا مريم", "Climb for it, Maryam") {
            check(Skill.MEDICINE, 3)
            success("عادت بيدين مخدوشتين وحزمة خضراء. وبحلول الصباح صار الجميع يشكون من مرارة الدواء لا من الحمّى.",
                "She came back with scratched hands and a green bundle. By morning everyone was complaining about the bitter medicine instead of the fever.") {
                healAll(); actorMorale(8)
            }
            failure("انزلقت قدمها على الصخر، فعادت تعرج وبيدها نصف ما تحتاج.",
                "Her foot slipped on the rock; she came back limping with half of what she needed.") {
                health(5); injure(3)
            }
        }
        choice("في حقيبة المداوي ما يكفي", "The healer's satchel will do") {
            requires(item("healer_satchel"))
            outcome("فتّشت مريم الحقيبة ووجدت بديلًا جافًا. أضعف أثرًا، لكنه أسلم من الصخر.",
                "Maryam rummaged through the satchel and found a dried substitute. Less potent, but safer than the cliffs.") {
                health(12); actorMorale(4)
            }
        }
        choice("نرتاح حتى تمرّ", "Rest until it passes") {
            outcome("يومان من الأنين والشاي الساخن، ثم انكسرت الحمّى من تلقاء نفسها.",
                "Two days of groaning and hot tea, and then the fever broke on its own.") {
                days(2); health(8)
            }
        }
    },

    // ------------------------------------------------------------------ ubaid (cameleer)
    event("ubaid_story_1", Trigger.CREW) {
        crew = "ubaid"
        art = "camp"
        title("مدلّلة عبيد", "Ubaid's Favourite")
        text("لاحظتَ أن {actor} نحل في الأيام الأخيرة. ثم رأيته قبل الفجر يسقي من قربته الخاصة أكبر نوق القافلة سنًّا، ناقة عنيدة يسمّيها «أم الخير». «كبرت يا طويل العمر، وما عاد يكفيها نصيبها.» والناقة تجترّ وتنظر إليك كأنها تعرف أن الحديث عنها.",
            "You've noticed {actor} getting thinner lately. Then before dawn you catch him pouring his own water ration into the oldest she-camel in the string, a stubborn old girl he calls Umm al-Khair. “She's getting on, boss. Her share isn't enough anymore.” The camel chews her cud and gazes at you as though she knows she's being discussed.")
        choice("نزيد نصيبها من الماء", "Give her a bigger water share") {
            outcome("ارتوت أم الخير، وارتوى عبيد، وتحسّنت مشية القطيع كله، كأن الإبل تتبع مزاجها.",
                "Umm al-Khair drank, Ubaid drank, and the whole string walked better, as though the herd follows her mood.") {
                water(-5); camelHealth(6); actorMorale(10); flag("ubaid_old_camel")
            }
        }
        choice("اعتنِ بنفسك قبلها يا عبيد", "Look after yourself first, Ubaid") {
            outcome("أجبرته على الشرب والراحة. تذمّر، لكنه عاد إلى عمله أقوى، وأم الخير ما زالت تتبعه.",
                "You made him drink and rest. He grumbled, but went back to work stronger, with Umm al-Khair still trailing him.") {
                water(-2); actorHealth(10); actorMorale(3)
            }
        }
        choice("نبيعها في أقرب سوق", "Sell her at the next market") {
            requires(camelsAtLeast(3))
            outcome("باعها عبيد بنفسه ولم ينظر خلفه. الثمن جيد، لكن حداءه انقطع أيامًا.",
                "Ubaid sold her himself and didn't look back. A fair price, but he stopped singing to the camels for days.") {
                camels(-1); gold(45); actorMorale(-15)
            }
        }
    },
    event("ubaid_story_2", Trigger.CREW) {
        crew = "ubaid"
        art = "camp"
        title("سباق الهجن", "The Camel Race")
        text("في مضارب قريبة يتسابق الرعاة على الهجن، والجائزة كيس دنانير وفخر سنة كاملة. يقف {actor} على أطراف أصابعه ويشدّ حزامه: «خلّني أركب يا طويل العمر! أعرف إبلنا واحدة واحدة.» الرعاة يضحكون من إبل القوافل الثقيلة، وهذا وحده يكفي ليغلي دم عبيد.",
            "At a nearby camp the herders are racing their camels; the prize is a purse of dinars and a whole year of bragging rights. {actor} is up on his toes, already cinching his belt. “Let me ride, boss! I know every one of our camels.” The herders laugh at your plodding caravan beasts, which alone is enough to make Ubaid's blood boil.")
        choice("«أم الخير تسابق!»", "“Umm al-Khair races!”") {
            requires(flag("ubaid_old_camel")); hiddenIfLocked()
            outcome("ضحك الجميع حين برزت الناقة العجوز، ثم سكتوا: لم تكن الأسرع، لكنها عرفت متى تقتصد ومتى تنطلق، فجاءت ثانية. صار عبيد يفهم الإبل أعمق من قبل.",
                "Everyone laughed when the old she-camel stepped up. Then they stopped: she wasn't the fastest, but she knew when to save herself and when to surge, and came in second. Ubaid understands camels a little more deeply now.") {
                gold(40); actorSkill(Skill.ANIMALS, 1); morale(8)
            }
        }
        choice("اركب يا عبيد", "Ride, Ubaid") {
            check(Skill.ANIMALS, 4)
            success("عبر عبيد خط النهاية بفارق نصف رقبة، فسكت الرعاة. وتعلّم عن الجري ما لم يكن يعرفه.",
                "Ubaid crossed the line by half a neck, and the herders went quiet. He learned things about racing he'd never known.") {
                gold(80); actorSkill(Skill.ANIMALS, 1); actorMorale(10)
            }
            failure("خرج جملكم عن المضمار ليأكل شجيرة. عاد عبيد مغبرًّا، والإبل منهكة.",
                "Your camel left the course to eat a shrub. Ubaid came back dusty, and the camels came back exhausted.") {
                camelHealth(-8); actorMorale(-6)
            }
        }
        choice("نراهن على المرشّح بدل ذلك", "Bet on the favourite instead") {
            requires(gold(30))
            check(Skill.TRADE, 3)
            success("قرأتَ السباق جيدًا وربحت الرهان. عبيد يصفّق، لكن بفتور.",
                "You read the race well and won your bet. Ubaid applauds, a little half-heartedly.") {
                gold(40); actorMorale(-2)
            }
            failure("تعثّر المرشّح عند المنعطف الأخير وخسرت الرهان. يهمس عبيد: «لو ركبت أنا…»",
                "The favourite stumbled at the last turn and you lost your bet. Ubaid murmurs, “If only I'd ridden…”") {
                gold(-30); actorMorale(-4)
            }
        }
        choice("نتفرّج من الظل", "Watch from the shade") {
            outcome("كان سباقًا جميلًا، وصرخ عبيد مع الجمهور حتى بُحّ صوته.",
                "It was a fine race. Ubaid cheered with the crowd until he was hoarse.") {
                morale(4); actorMorale(-3)
            }
        }
    },

    // ------------------------------------------------------------------ nasser (scholar)
    event("nasser_story_1", Trigger.CREW) {
        crew = "nasser"
        art = "night"
        title("البيت المفقود", "The Missing Verse")
        text("يحفظ {actor} قصيدة هذا الدرب كلها، إلا بيتًا واحدًا ضاع من ذاكرة الرواة منذ جيلين. الليلة سمع راعيًا عجوزًا يدندن لحنها عند الماء، بكلمات لم يسمعها من قبل. ناصر يرتجف حماسةً: «هذا هو بعينه! بس العجوز ما يعطي شي ببلاش.»",
            "{actor} knows the whole poem of this road by heart, all but one verse, lost from the reciters' memory two generations ago. Tonight he heard an old herder humming its tune by the water, with words Nasser has never heard. He is trembling with excitement. “That's the verse! That's it exactly! But the old man won't part with anything for free.”")
        choice("نضيّف الراعي ليلة مقابل البيت", "Host the herder for the night in exchange") {
            outcome("أكل العجوز وصُبّت له القهوة ثلاثًا، ثم أنشد البيت كاملًا. كتبه ناصر على كفّه، وعلى الرمل، وعلى قلبه.",
                "The old man ate, had his coffee poured three times, then recited the verse whole. Nasser wrote it on his palm, in the sand, and on his heart.") {
                food(-4); morale(4); actorMorale(12); flag("nasser_verse")
            }
        }
        choice("لماذا لا يكمل ناصر البيت بنفسه؟", "Why not compose the missing verse yourself?") {
            check(Skill.LORE, 3)
            success("أنشد ناصر بيتًا جديدًا حتى دمعت عينا الراعي وقال: «هذا أحسن من الأصلي.»",
                "Nasser composed a new verse so fine that the herder's eyes filled. “That's better than the original.”") {
                morale(8); actorMorale(8); renown(1)
            }
            failure("لم يستقم الوزن، وضحك الرجال حتى الصباح. ناصر لا يرى في الأمر ما يُضحك.",
                "The metre limped, and the crew laughed till dawn. Nasser fails to see the joke.") {
                morale(3); actorMorale(-6)
            }
        }
        choice("الأسعار يا ناصر، لا الأشعار", "Prices, Nasser, not poems") {
            outcome("تنهّد ناصر وأخبرك بما يتذكّره من أسعار السنين في هذه الناحية. معلومة مفيدة، وشاعر حزين.",
                "Nasser sighed and told you what he remembers of past prices in these parts. Useful information; one sad poet.") {
                rumor(); actorMorale(-6)
            }
        }
    },
    event("nasser_story_2", Trigger.CREW) {
        crew = "nasser"
        art = "camp"
        title("مساجلة الشعراء", "The Poets' Duel")
        text("أقام مسافرون مجتمعون عند المنزل مساجلة شعرية، والجائزة ديوان مخطوط نفيس تبرّع به ورّاق عجوز. يتقدّم شاعر متعالٍ ويهزم المتبارين واحدًا تلو الآخر، ثم ينظر حوله باحثًا عن ضحية جديدة، والحضور يصفّقون له على مضض. يعدّل {actor} عمامته ويتنحنح، لكنه ينظر إليك أولًا.",
            "Travellers gathered at the halt have struck up a poetry duel, and an old bookseller is offering a precious manuscript anthology as the prize. A haughty poet is cutting down challengers one after another, then looking around for his next victim while the audience claps, a little reluctantly. {actor} straightens his headcloth and clears his throat, but looks to you first.")
        choice("أنشد القصيدة كاملة", "Recite the restored poem") {
            requires(flag("nasser_verse")); hiddenIfLocked()
            outcome("حين بلغ ناصر البيت المفقود ساد صمت لم يقطعه إلا صوت الورّاق: «من وين لك هذا؟» فاز بالديوان، وصار الورّاقون يتناقلون اسمه.",
                "When Nasser reached the lost verse, a silence fell, broken only by the bookseller: “Where did you find that?” He won the anthology, and the scribes have been repeating his name ever since.") {
                item("poetry_diwan"); actorSkill(Skill.LORE, 1); rep("scribes", 8); renown(2)
            }
        }
        choice("نازِله يا ناصر", "Take him on, Nasser") {
            check(Skill.LORE, 4)
            success("ردّ ناصر على كل بيت ببيتين، حتى انسحب المتعالي. الديوان لكم.",
                "Nasser answered every verse with two, until the haughty poet withdrew. The anthology is yours.") {
                item("poetry_diwan"); actorSkill(Skill.LORE, 1); rep("scribes", 5)
            }
            failure("تلعثم ناصر في القافية الأخيرة، فصفّق له الحضور بلطف، وهذا أسوأ من الهزيمة.",
                "Nasser stumbled on the final rhyme. The audience applauded politely, which is worse than losing.") {
                rep("scribes", 2); actorMorale(-8)
            }
        }
        choice("بِع نسخًا من قصائده للجمهور", "Sell copies of his poems to the crowd") {
            outcome("بيعت النسخ كلها، لكن ناصر يصرّ أن الشعر لا يُباع بالكيس كالتمر.",
                "Every copy sold, but Nasser maintains that poetry shouldn't be sold by the sack like dates.") {
                gold(35); actorMorale(-5)
            }
        }
        choice("نستمع ونستمتع", "Just listen and enjoy") {
            outcome("ليلة من أجمل ليالي الدرب، حتى الجمّالون حفظوا بيتين.",
                "One of the finest nights on the road. Even the cameleers memorised a couplet.") {
                morale(6)
            }
        }
    },

    // ------------------------------------------------------------------ mutlaq (archer)
    event("mutlaq_story_1", Trigger.CREW) {
        crew = "mutlaq"
        art = "beast"
        title("السهم الذي لم ينطلق", "The Arrow He Kept")
        text("خرج {actor} للصيد وعاد خالي اليدين، وهو الذي لا يخطئ. ألحّ الرجال حتى اعترف: صادف ذئبة ومعها جراؤها، فأنزل قوسه. ثم أضاف بصوت أخفض: «أخوي الصغير مشعل راح مع عصبة الذئب… كل ما شفت ذئب تذكّرته.» يتغامز الرجال، ومطلق ينتظر ماذا ستقول.",
            "{actor} went hunting and came back empty-handed, he who never misses. The crew pester him until he confesses: he came upon a she-wolf with her cubs and lowered his bow. Then, more quietly: “My little brother Mish'al rode off with the Wolf Band… every wolf I see reminds me of him.” The men exchange smirks; Mutlaq waits to hear what you'll say.")
        choice("الرحمة ليست ضعفًا", "Mercy isn't weakness") {
            outcome("سكت الرجال. كان العشاء خبزًا بلا لحم، لكن مطلق نام لأول مرة منذ أيام.",
                "The men fell silent. Supper was bread without meat that night, but Mutlaq slept soundly for the first time in days.") {
                food(-3); actorMorale(12); flag("mutlaq_mercy")
            }
        }
        choice("اخرج مرة أخرى قبل المغيب", "Go out again before sunset") {
            check(Skill.COMBAT, 3)
            success("عاد بحُبارى سمينة وصمت ثقيل. شبع الرجال، ولم يتكلم مطلق.",
                "He came back with a plump bustard and a heavy silence. The crew ate well; Mutlaq said nothing.") {
                food(8); morale(3); actorMorale(-3)
            }
            failure("عاد مع الظلام بلا صيد، وبمزاج أسود.",
                "He returned after dark with no game and a black mood.") {
                actorMorale(-6)
            }
        }
        choice("اضحك معهم يا مطلق", "Laugh along with them, Mutlaq") {
            outcome("ضحك مطلق مجاملة، ثم انزوى وحده. الرجال مرحون، والرامي أبعد عنهم من قبل.",
                "Mutlaq forced a laugh, then drifted off alone. The crew are cheerful; their archer is more distant than before.") {
                morale(4); actorMorale(-8)
            }
        }
    },
    event("mutlaq_story_2", Trigger.CREW) {
        crew = "mutlaq"
        art = "raiders"
        title("فارس من الذئاب", "A Rider from the Wolves")
        text("عند الغروب اقترب فارس ملثّم رافعًا يده بالسلام. أنزل لثامه فإذا هو مشعل، أخو {actor} الصغير. جاء برسالة من عصبة الذئب: من يدفع «حق الطريق» يمرّ آمنًا. لكن عينيه لا تفارقان وجه أخيه، ويداه ترتجفان على العنان. أما مطلق فقد شحب وجهه، ولم يرفع قوسه.",
            "At sunset a masked rider approaches, hand raised in peace. He lowers his veil: it's Mish'al, {actor}'s little brother. He brings word from the Wolf Band: those who pay the “road fee” pass in peace. But his eyes never leave his brother's face, and his hands tremble on the reins. Mutlaq has gone pale, and does not raise his bow.")
        choice("«حتى الذئبة ترجع لجرائها»", "“Even the she-wolf goes home to her cubs”") {
            requires(flag("mutlaq_mercy")); hiddenIfLocked()
            outcome("حكى مطلق عن الذئبة التي لم يرمها. بكى مشعل، ورمى لثامه، وقرر العودة إلى أمه. ومنذ ذلك اليوم يرمي مطلق كما لم يرمِ من قبل، كأن ثقلًا انزاح عن كتفه.",
                "Mutlaq told him about the she-wolf he didn't shoot. Mish'al wept, threw down his veil, and turned for home and their mother. Since then Mutlaq shoots as never before, as if a weight has lifted from his shoulders.") {
                actorSkill(Skill.COMBAT, 1); morale(8); rep("wolves", -2); rep("road_wardens", 4)
            }
        }
        choice("دع مطلق يكلّم أخاه", "Let Mutlaq talk to his brother") {
            check(Skill.LORE, 3)
            success("تكلّما حتى طلع القمر. عاد مشعل إلى أهله، وترك لكم كلمة العصبة: لا يُمسّ من ركب معه أخوه.",
                "They talked until moonrise. Mish'al went home to his family, leaving you the Band's word: no one riding with his brother will be touched.") {
                rep("wolves", 4); actorMorale(15)
            }
            failure("علت الأصوات، ثم استدار مشعل وانطلق في الظلام. وجلس مطلق وحده حتى الفجر.",
                "Voices rose, then Mish'al wheeled his horse and vanished into the dark. Mutlaq sat alone until dawn.") {
                actorMorale(-10)
            }
        }
        choice("ندفع حق الطريق", "Pay the road fee") {
            requires(gold(60))
            outcome("أخذ مشعل الدنانير دون أن يرفع عينيه. ستترككم العصبة، ولن يسرّ ذلك حرس الدروب.",
                "Mish'al took the coins without raising his eyes. The Band will leave you alone; the Road Wardens won't be pleased.") {
                gold(-60); rep("wolves", 8); rep("road_wardens", -4); actorMorale(-4)
            }
        }
        choice("نبلّغ حرس الدروب عن مكانهم", "Report their whereabouts to the Road Wardens") {
            outcome("انصرف مشعل غاضبًا. سيشكرك الحرس، وستتذكّرك العصبة، ولن ينظر مطلق في عينيك أيامًا.",
                "Mish'al rode off furious. The Wardens will thank you, the Band will remember you, and Mutlaq won't meet your eye for days.") {
                rep("road_wardens", 6); rep("wolves", -8); actorMorale(-12)
            }
        }
    },

    // ------------------------------------------------------------------ ghanim (tracker)
    event("ghanim_story_1", Trigger.CREW) {
        crew = "ghanim"
        art = "dunes"
        title("أثر لا يكذب", "Tracks Don't Lie")
        text("في الصباح جثا {actor} عند طرف المخيم وأشار إلى الرمل: «اثنان داروا حولنا في الليل. واحد يعرج، ومعهم ناقة محمّلة فوق طاقتها. جاؤوا من الشرق وراحوا للشمال قبل الفجر بساعة.» يقولها كمن يقرأ رسالة مكتوبة. «نلحقهم؟ يا لصوص، يا تايهين يحتاجون أحد.»",
            "At dawn {actor} kneels at the edge of camp and points at the sand. “Two men circled us in the night. One limps. They had a she-camel loaded past her strength. Came from the east, went north an hour before dawn.” He says it like a man reading a letter aloud. “Shall we follow? Either they're thieves, or they're lost and need someone.”")
        choice("الحق الأثر يا غانم", "Follow the tracks, Ghanim") {
            check(Skill.NAVIGATION, 3)
            success("وجدتم تاجرًا تائهًا وابنه، وناقتهما تكاد تسقط. أرشدتموهما إلى الدرب، فأصرّ التاجر أن يكافئكم.",
                "You found a lost merchant and his son, their camel about to collapse. You set them back on the road, and the merchant insisted on rewarding you.") {
                gold(40); rep("cameleers", 4); actorMorale(8); flag("ghanim_tracked")
            }
            failure("ابتلعت الريح الأثر عند الظهيرة. عاد غانم يتمتم أن الريح غشّت.",
                "The wind swallowed the trail by noon. Ghanim came back muttering that the wind had cheated.") {
                days(1); water(-4); actorMorale(-8)
            }
        }
        choice("نسأل سالمًا عن رأيه", "Ask Salem's opinion") {
            requires(crew("salem")); hiddenIfLocked()
            outcome("قال سالم إن النجوم تقول شيئًا، وقال غانم إن الرمل يقول غيره، وتجادلا حتى الضحى. وفي أثناء الجدال تعلّمت القافلة دربين لم يذكرهما أحد من قبل.",
                "Salem said the stars said one thing; Ghanim said the sand said another; they argued until mid-morning. Somewhere in the argument the caravan learned two roads nobody had mentioned before.") {
                reveal(2); morale(5); flag("ghanim_salem_rivals")
            }
        }
        choice("نضاعف الحراسة ونمضي", "Double the watch and move on") {
            outcome("نامت القافلة نصف نوم تلك الليلة. وغانم يرى أن الأثر خسارة على من لا يقرؤه.",
                "The caravan slept half a sleep that night. Ghanim thinks tracks are wasted on people who won't read them.") {
                morale(-3); actorMorale(-4)
            }
        }
    },
    event("ghanim_story_2", Trigger.CREW) {
        crew = "ghanim"
        art = "camp"
        title("امتحان القصّاص", "The Tracker's Trial")
        text("سُرقت فرس كبير المضارب القريبة، فأعلن جائزة سخية لمن يعيدها قبل الغد. قصّاص مشهور اسمه سرحان سبق الجميع إلى الأثر، وهو يبتسم في وجه {actor} ابتسامة من يعرف النتيجة سلفًا. غانم يكاد يشتعل: «سرحان هذا ما يفرّق بين أثر ضبّ وأثر جمل!»",
            "The mare of the elder at a nearby camp has been stolen, and he's offering a generous reward to whoever brings her back by tomorrow. A famous tracker named Sarhan is already on the trail, and he gives {actor} the smile of a man who knows how this ends. Ghanim is ready to combust. “Sarhan couldn't tell a lizard's track from a camel's!”")
        choice("«مثل أثر تلك الليلة»", "“Just like those night tracks”") {
            requires(flag("ghanim_tracked")); hiddenIfLocked()
            outcome("تعلّم غانم من أثر تلك الليلة كيف يغوص الحمل الثقيل في الرمل، وهذه الفرس تحمل لصًّا ثقيلًا. أعادها قبل أن يبلغ سرحان منتصف الطريق.",
                "Ghanim learned from those night tracks how a heavy burden sinks into sand, and this mare is carrying one heavy thief. He had her back before Sarhan was halfway there.") {
                gold(70); rep("sand_tribes", 6); actorSkill(Skill.NAVIGATION, 1); actorMorale(10)
            }
        }
        choice("أرسل سالمًا وغانمًا معًا", "Send Salem and Ghanim together") {
            requires(flag("ghanim_salem_rivals"), crew("salem")); hiddenIfLocked()
            outcome("تشاجرا طوال الطريق، سالم بالنجوم وغانم بالأثر، ووجدا الفرس قبل منتصف الليل. واعترف غانم، همسًا، أن النجوم نفعت.",
                "They bickered the whole way, Salem by the stars and Ghanim by the tracks, and found the mare before midnight. Ghanim admitted, in a whisper, that the stars helped.") {
                gold(90); rep("sand_tribes", 5); morale(6); actorMorale(6)
            }
        }
        choice("انطلق يا غانم", "Go get her, Ghanim") {
            check(Skill.NAVIGATION, 4)
            success("سبق غانم سرحان بنصف يوم، وعاد بالفرس والجائزة ونظرة لن ينساها سرحان.",
                "Ghanim beat Sarhan by half a day and came back with the mare, the reward, and an expression Sarhan will never forget.") {
                gold(90); rep("sand_tribes", 6); actorSkill(Skill.NAVIGATION, 1)
            }
            failure("عاد سرحان بالفرس أولًا. ولم يمسّ غانم عشاءه.",
                "Sarhan brought the mare back first. Ghanim didn't touch his supper.") {
                days(1); actorMorale(-12)
            }
        }
        choice("ليست معركتنا", "Not our fight") {
            outcome("فاز سرحان دون منافس، وغانم يشرح لكل من يسمع كيف كان سيفعلها أسرع.",
                "Sarhan won unopposed, and Ghanim explains to anyone within earshot how he'd have done it faster.") {
                actorMorale(-6)
            }
        }
    },

    // ------------------------------------------------------------------ sabiha (baker)
    event("sabiha_story_1", Trigger.CREW) {
        crew = "sabiha"
        art = "camp"
        title("التنّور المشقوق", "The Cracked Oven")
        text("انشقّ تنّور {actor} الفخاري من هزّات الدرب، فوقفت أمامه كمن فقد صديقًا. «من غيره ما فيه خبز يا جماعة.» تقول إنها تقدر ترمّمه بالطين والرماد إن توقفتم يومًا، أو تكتفي بالخبز على الحجر الحامي، وإن كانت عيناها تلمعان كلما مررتم بدكّان نحّاس.",
            "The rough road has cracked {actor}'s clay oven, and she stands over it like someone mourning a friend. “Without it, folks, there's no bread.” She says she can patch it with clay and ash if you stop for a day, or make do with flatbread on hot stones, though her eyes do light up whenever you pass a coppersmith's stall.")
        choice("نتوقف يومًا لترميمه", "Stop a day to rebuild it") {
            outcome("رمّمته بيديها وغنّت له وهي تعمل. وفي الفجر التالي خبزت ما يكفي ثلاثة أيام.",
                "She rebuilt it with her own hands and sang to it while she worked. The next dawn she baked enough for three days.") {
                days(1); food(6); actorMorale(10); flag("sabiha_oven")
            }
        }
        choice("نشتري لها قدورًا نحاسية", "Buy her copper cookware") {
            requires(gold(45))
            outcome("احتضنت القدور كأنها أطفالها. صار الخبز أسرع، والطبخ أغنى.",
                "She hugged the pots like babies. The bread comes faster now, and the cooking is richer.") {
                gold(-45); item("copper_cookpots"); actorMorale(12)
            }
        }
        choice("الخبز على الحجر يكفي", "Flatbread on stones will do") {
            check(Skill.PROVISION, 3)
            success("اخترعت صبيحة رغيفًا مقرمشًا على الحجر صار الرجال يطلبونه بالاسم.",
                "Sabiha invented a crisp stone-baked flatbread that the crew now ask for by name.") {
                morale(5); actorMorale(4)
            }
            failure("احترق نصف العجين، وأكل الرجال النصف الآخر بصمت.",
                "Half the dough burned, and the crew ate the other half in silence.") {
                food(-4); morale(-4)
            }
        }
    },
    event("sabiha_story_2", Trigger.CREW) {
        crew = "sabiha"
        art = "well"
        title("خبز للغرباء", "Bread for Strangers")
        text("لاحظتَ أن الطحين ينقص أسرع من حسابك. وقبل الفجر رأيت {actor} تضع أرغفة ملفوفة بقماش على حافة البئر وتمضي. ارتبكت حين رأتك: «لمن يجي بعدنا… جدتي كانت تقول: الرغيف اللي تتركه، يسبقك على الدرب.» ووقفت تنتظر، وفي يدها رغيف آخر لم تجد له مكانًا بعد.",
            "You've noticed the flour running out faster than your sums say. Then before dawn you see {actor} leaving cloth-wrapped loaves on the rim of a well and slipping away. She flushes when she sees you. “For whoever comes after us… Grandmother always said a loaf you leave behind walks the road ahead of you.” She waits, one more loaf in her hand.")
        choice("«اخبزيه في تنّورك نهارًا»", "“Bake it in your oven, by daylight”") {
            requires(flag("sabiha_oven")); hiddenIfLocked()
            outcome("بالتنّور المرمّم صارت تخبز ضعف الكمية بنصف الطحين، وتعلّمت كيف تجعل العجين يكفي الجميع. الكل رابح.",
                "With the rebuilt oven she bakes twice as much from half the flour; she's learned to stretch dough like nobody else. Everyone wins.") {
                food(-2); actorSkill(Skill.PROVISION, 1); morale(4)
            }
        }
        choice("استمري، وعلى حساب القافلة", "Keep it up, on the caravan's account") {
            outcome("صار خبز صبيحة حديث الدروب. المسافرون يسألون عن القافلة التي تترك الخبز، والطحين ينقص بلا شكوى.",
                "Sabiha's bread became the talk of the roads. Travellers ask after the caravan that leaves bread behind, and the flour dwindles without complaint.") {
                food(-6); rep("cameleers", 5); renown(1); actorMorale(12)
            }
        }
        choice("نخصّص قمحًا لهذا", "Set aside wheat just for this") {
            requires(hasGood("wheat", 5))
            outcome("جعلتَها عادة القافلة. وبعد أسابيع صار أهل الواحات يرحّبون بكم قبل أن تصلوا، وصبيحة تخبز بثقة جديدة.",
                "You made it the caravan's custom. Weeks later, oasis folk are welcoming you before you arrive, and Sabiha bakes with a new confidence.") {
                good("wheat", -5); rep("oasis_league", 6); actorSkill(Skill.PROVISION, 1); actorMorale(10)
            }
        }
        choice("لا نملك طحينًا نتركه", "We can't spare the flour") {
            outcome("أعادت الرغيف إلى الكيس دون كلمة. وما عاد خبزها يغنّي كما كان.",
                "She put the loaf back in the sack without a word. Her bread doesn't sing like it used to.") {
                food(3); actorMorale(-10)
            }
        }
    },

    // ------------------------------------------------------------------ hamad (swordsman)
    event("hamad_story_1", Trigger.CREW) {
        crew = "hamad"
        art = "camp"
        title("رسالة من المدرجات", "A Letter from the Terraces")
        text("وصلت {actor} رسالة مع قافلة عابرة. قرأها مرتين، ثم طواها بعناية مبالغ فيها. السيل الأخير أكل نصف جدار المدرجات، وأبوه يبني وحده. «ما أطلب صدقة يا طويل العمر… بس لو تسلّفني من أجري.» يقولها وعيناه في الأرض، والسيف الذي لا يرتجف في المعركة يرتجف الآن في يده.",
            "A passing caravan brings {actor} a letter. He reads it twice, then folds it with exaggerated care. The last flood took half the terrace wall, and his father is rebuilding alone. “I'm not asking for charity, boss… just an advance on my wages.” He says it to the ground, and the sword that never trembles in battle trembles in his hand.")
        choice("خذ سلفة من أجرك", "Take an advance on your wages") {
            requires(gold(50))
            outcome("أرسل حمد المال مع أول قافلة صاعدة، وعاد يغنّي لوديانه بصوت أعلى من قبل.",
                "Hamad sent the money with the first caravan heading uphill, and went back to singing to his valleys, louder than before.") {
                gold(-50); actorMorale(12); flag("hamad_advance")
            }
        }
        choice("نرسل لأهله مؤونة بدل المال", "Send his family provisions instead") {
            requires(hasCategory(GoodCategory.STAPLE, 6))
            outcome("حمّلتم القافلة الصاعدة ستة أكياس. سيأكل البنّاؤون جيدًا، وسيسمع أهل السراة أن في قافلتك كرمًا.",
                "You loaded six sacks onto the uphill caravan. The builders will eat well, and the Highland Clans will hear your caravan is generous.") {
                goodCat(GoodCategory.STAPLE, -6); rep("highland_clans", 5); actorMorale(10); flag("hamad_advance")
            }
        }
        choice("نافِس في عرضة السيف عند أول سوق", "Enter the sword display at the next fair") {
            check(Skill.COMBAT, 3)
            success("رقص حمد بالسيف حتى وقف الحاضرون يصفّقون، وجمع من العطايا ما يكفي أهله، وتقاسم معكم الباقي.",
                "Hamad danced with the sword until the crowd rose to its feet, collected enough in gifts for his family, and shared the rest with you.") {
                gold(30); actorMorale(10); flag("hamad_advance")
            }
            failure("زلّت قدمه فجرح ساعده. صفّق الناس بأدب، ولم يجمع شيئًا يُذكر.",
                "His foot slipped and he cut his own forearm. The crowd applauded politely; he collected next to nothing.") {
                injure(2); actorMorale(-4)
            }
        }
        choice("تنتظر حتى نهاية الموسم يا حمد", "It'll have to wait till the season ends") {
            outcome("قال «أبشر» ومضى، لكنه لم يغنِّ تلك الليلة.",
                "He said “Of course” and went about his work, but he didn't sing that night.") {
                actorMorale(-10)
            }
        }
    },
    event("hamad_story_2", Trigger.CREW) {
        crew = "hamad"
        art = "mountain"
        title("ابن الوادي", "A Son of the Same Valley")
        text("في مضيق ضيّق اعترضكم رجال مسلّحون، لكن قائدهم أنزل رمحه حين رأى {actor}: كانا جارين في المدرجات نفسها. السيل الذي هدم جدار أهل حمد هدم جداره أيضًا؛ حمد اختار درب القوافل، وهذا اختار درب قطّاع الطرق. يطلب «حق المرور» وهو لا يجرؤ أن ينظر في عين جاره.",
            "In a narrow defile, armed men bar the way. But their leader lowers his spear when he sees {actor}: they were neighbours on the same terraces. The flood that broke Hamad's family wall broke his too. Hamad took the caravan road; this man took the highwayman's. He demands a “toll” without daring to meet his old neighbour's eye.")
        choice("اعرض عليه العمل في المدرجات", "Offer him work on the terraces") {
            requires(flag("hamad_advance")); hiddenIfLocked()
            outcome("قال حمد: «فلوسي تبني جدار أبوي الحين. تعال ابنِ معه، وأجرك عليّ.» ألقى الرجال رماحهم وصعدوا الجبل. صار في الدرب قطّاع طرق أقل، وفي الوادي بنّاؤون أكثر.",
                "“My money's rebuilding my father's wall right now,” Hamad said. “Go build it with him; your pay's on me.” The men dropped their spears and headed up the mountain. One road has fewer bandits now, and one valley more builders.") {
                rep("highland_clans", 8); rep("road_wardens", 4); renown(2); actorMorale(15)
            }
        }
        choice("يتبارزان بالعصي لا بالسيوف", "A bout with staves, not blades") {
            check(Skill.COMBAT, 4)
            success("انتهت المبارزة بضحكة وعناق، وفتح الرجال الطريق. وتعلّم حمد من جاره حركة لم يعرفها.",
                "The bout ended with a laugh and a bear hug, and the men cleared the road. Hamad picked up a move from his neighbour he'd never seen.") {
                actorSkill(Skill.COMBAT, 1); morale(5)
            }
            failure("غلبه جاره، فدفعتم الحق، وحمد يفرك كتفه بصمت.",
                "His neighbour got the better of him. You paid the toll, and Hamad rubs his shoulder in silence.") {
                gold(-40); injure(2)
            }
        }
        choice("ندفع الحق ونمضي", "Pay the toll and go") {
            outcome("أخذ الرجل الدنانير ورأسه منكّس. وقال حمد بعدها: «كان ممكن أكون مكانه.»",
                "The man took the coins with his head bowed. Afterwards Hamad said only, “That could have been me.”") {
                gold(-40); actorMorale(-4)
            }
        }
        choice("نشقّ الطريق بالقوة", "Force our way through") {
            outcome("تنهّد حمد واستلّ سيفه. لن تكون هذه معركة يحكيها بفخر.",
                "Hamad sighs and draws his sword. This won't be a fight he tells stories about.") {
                actorMorale(-10); encounter("pass_robbers")
            }
        }
    },

    // ------------------------------------------------------------------ lulwa (broker)
    event("lulwa_story_1", Trigger.CREW) {
        crew = "lulwa"
        art = "market"
        title("الدانة المغشوشة", "The Counterfeit Pearl")
        text("في زحمة السوق توقفت {actor} فجأة أمام بائع أنيق يعرض «لؤلؤًا» على فلّاح عجوز يعدّ مدّخرات عمره. همست لك: «خرز زجاج مدهون بقشر السمك. أعرفه من بعيد.» يداها على خصرها، ونظرتها نظرة من حسمت أمرًا. «نسكت؟ ولا نخرّب عليه يومه؟»",
            "In the press of the market, {actor} stops dead in front of a dapper stallholder offering “pearls” to an old farmer counting out his life's savings. She whispers to you, “Glass beads lacquered with fish scale. I can spot them from across the street.” Her hands are on her hips; she has clearly decided something. “Do we keep quiet, or ruin his day?”")
        choice("اكشفيه أمام الناس", "Expose him in front of everyone") {
            check(Skill.TRADE, 3)
            success("حكّت لولوة الخرزة بسنّها فتقشّرت أمام الجميع. هرب البائع، وأهل السوق يتهامسون باسمها.",
                "Lulwa scraped a bead with her tooth and it flaked in front of everyone. The seller bolted, and the whole market is whispering her name.") {
                repLocal(6); rep("coast_guild", 4); actorMorale(10); flag("lulwa_exposed")
            }
            failure("كان البائع أسرع لسانًا. اتّهمها بالحسد، وصدّقه الناس.",
                "The seller had the quicker tongue. He accused her of jealousy, and the crowd believed him.") {
                repLocal(-4); actorMorale(-6)
            }
        }
        choice("حذّري الفلّاح بهدوء", "Warn the farmer quietly") {
            outcome("أعاد الفلّاح دنانيره إلى صرّته وشكر لولوة عشر مرات. ولم يعرف البائع من أفسد صفقته.",
                "The farmer tucked his coins back into his purse and thanked Lulwa a dozen times. The seller never learned who spoiled his sale.") {
                morale(3); actorMorale(5); repLocal(2)
            }
        }
        choice("نشتري زجاجه رخيصًا، فهو جميل على أي حال", "Buy his glass cheap. It's pretty, anyway") {
            requires(gold(20))
            outcome("حصلت على خرز ملوّن بثمن بخس، ولم تكلّمك لولوة حتى المساء.",
                "You got a heap of coloured glass for next to nothing. Lulwa didn't speak to you until evening.") {
                gold(-20); good("glassware", 2); actorMorale(-8)
            }
        }
    },
    event("lulwa_story_2", Trigger.CREW) {
        crew = "lulwa"
        art = "market"
        title("مزاد الدانات", "The Pearl Auction")
        text("فرش تاجر كبير عند المنزل قماشًا عليه دانات نادرة للمزاد، وتجمّع حوله مشترون من كل ناحية. عينا {actor} تلمعان: «أشوف العيب اللي ما يشوفه غيري. خلّني أزايد عنّا، أو أشتغل مثمّنة للتجار بأجر.» ثم تضيف بثقة لم تسمع بالتواضع قط: «في الحالتين ما نطلع خسرانين.»",
            "A great merchant has spread a cloth of rare pearls for auction right here at the halt, and buyers have gathered from every direction. {actor}'s eyes are shining. “I can see flaws nobody else can. Let me bid for us, or hire myself out as an appraiser.” Then, with a confidence that has never met modesty: “Either way, we come out ahead.”")
        choice("طوائف الغوص تتذكّرها", "The Pearl-Divers remember her") {
            requires(flag("lulwa_exposed")); hiddenIfLocked()
            outcome("عرفها رجال طوائف الغوص من حادثة الغشّاش، فعيّنوها مثمّنة للمزاد كله. أجر سخي، ودرس في أنفس الدانات.",
                "Guild men recognised her from the counterfeit affair and appointed her appraiser for the whole auction. A generous fee, and a masterclass in the finest pearls there are.") {
                gold(60); rep("coast_guild", 6); actorSkill(Skill.TRADE, 1); actorMorale(8)
            }
        }
        choice("زايدي عنّا", "Bid for us") {
            requires(gold(150))
            check(Skill.TRADE, 4)
            success("لمحت لولوة عيبًا صغيرًا أسقط سعر الدانة الكبرى، ثم اشترت دانتين صافيتين بثمن واحدة.",
                "Lulwa spotted a tiny flaw that sank the price of the big pearl, then bought two flawless ones for the price of one.") {
                gold(-150); good("pearls", 2); actorMorale(8)
            }
            failure("اشتعلت المزايدة فوق المعقول، فخرجت بدانة واحدة جيدة وبثمن مبالغ فيه.",
                "The bidding went through the roof. She came away with one good pearl at an inflated price.") {
                gold(-150); good("pearls", 1); actorMorale(-4)
            }
        }
        choice("اشتغلي مثمّنة بأجر", "Work as an appraiser for hire") {
            check(Skill.TRADE, 3)
            success("قضت لولوة النهار تفحص الدانات للتجار، وعادت بكيس صغير ثقيل.",
                "Lulwa spent the day inspecting pearls for merchants and came back with a small, heavy purse.") {
                gold(45); actorMorale(4)
            }
            failure("لم يثق التجار بغريبة لا يعرفونها. عادت بأجر زهيد ومزاج أسوأ.",
                "The merchants wouldn't trust a stranger. She came back with a pittance and a worse mood.") {
                gold(10); actorMorale(-4)
            }
        }
        choice("نحتفظ بمالنا", "We keep our money") {
            outcome("تنهّدت لولوة تنهيدة من يرى كنزًا يمرّ أمامه.",
                "Lulwa sighed the sigh of someone watching treasure walk past.") {
                actorMorale(-4)
            }
        }
    },

    // ------------------------------------------------------------------ juma (camel-singer)
    event("juma_story_1", Trigger.CREW) {
        crew = "juma"
        art = "road"
        title("الحادي المبحوح", "The Hoarse Singer")
        text("أكل الغبار صوت {actor}، فصار حداؤه همسًا مبحوحًا، والإبل تجرّ أخفافها كأنها نسيت وجهتها، حتى ناقة المقدّمة صارت تتوقف وتلتفت كأنها تسأل عنه. «يا جماعة، الإبل تمشي على الصوت. من غيره تحسّ الدرب أطول.» يشير إلى حنجرته معتذرًا، ويجرّب نغمة فتخرج كصرير باب قديم.",
            "The dust has eaten {actor}'s voice; his camel-songs have shrunk to a raspy whisper, and the camels drag their feet as if they've forgotten where they're going. Even the lead camel keeps stopping to look back, as if asking after him. “Folks, camels walk to the song. Without it, the road feels longer to them.” He points apologetically at his throat and tries a note. It comes out like a creaking door.")
        choice("خذ عسلًا لحلقك", "Have some honey for your throat") {
            requires(hasGood("honey", 1))
            outcome("ملعقتان من عسل السدر، وفي المساء عاد صوته أصفى من قبل. رفعت الإبل رؤوسها كأنها تحيّيه.",
                "Two spoonfuls of sidr honey, and by evening his voice was clearer than ever. The camels lifted their heads as if to greet him.") {
                good("honey", -1); camelHealth(5); actorMorale(8); flag("juma_honey")
            }
        }
        choice("علّم الرجال حداءك", "Teach the crew your songs") {
            check(Skill.ANIMALS, 2)
            success("صار الركب كله يحدو، نشازًا لكن بحماس. قبلت الإبل، وضحك الرجال حتى نسوا التعب.",
                "Soon the whole caravan was singing, off-key but with gusto. The camels accepted it, and the men laughed until they forgot they were tired.") {
                morale(6); actorMorale(6); flag("juma_choir")
            }
            failure("كان غناء الرجال فظيعًا لدرجة أن ناقة رفضت النهوض. على الأقل ضحك الجميع.",
                "The crew's singing was so dreadful that one camel refused to get up. At least everyone laughed.") {
                camelHealth(-3); morale(3)
            }
        }
        choice("أرِح صوتك يا جمعة", "Rest your voice, Juma") {
            outcome("سكت جمعة يومين على مضض. مشت الإبل ببطء، وعاد صوته ببطء أيضًا.",
                "Juma kept grudgingly quiet for two days. The camels walked slowly, and his voice came back just as slowly.") {
                camelHealth(-3); actorHealth(8); actorMorale(-2)
            }
        }
    },
    event("juma_story_2", Trigger.CREW) {
        crew = "juma"
        art = "camp"
        title("قطيع من الروضة", "A Herd from Home")
        text("نزل بجواركم رعاة من روضة أهل {actor}، يحملون سلامًا وأخبارًا: أمه بخير، وأخوه الصغير صار يرعى وحده. لكن في الليل هبّت ريح، فهاجت إبلهم وأخذت تتفرّق في الظلام. صاح الرعاة، ونهض جمعة كمن سمع اسمه: «هذي إبل ديرتي! أعرف أصواتها!»",
            "Herders from {actor}'s home meadows make camp beside you, bringing greetings and news: his mother is well, and his little brother now herds on his own. But in the night a wind rises, and their camels panic and start scattering into the dark. The herders shout, and Juma leaps up as if someone called his name. “Those are camels from home! I know their voices!”")
        choice("احدُ لهم يا جمعة", "Sing them home, Juma") {
            requires(anyOf(flag("juma_choir"), flag("juma_honey"))); hiddenIfLocked()
            outcome("علا صوت جمعة في الظلام صافيًا قويًا، فعادت الإبل واحدة تلو الأخرى كأنها تعرفه منذ وُلدت. أهداه الرعاة ربابة، وحملوا منه أغنية إلى أمه.",
                "Juma's voice rang out across the dark, clear and strong, and the camels came back one by one as if they'd known him since birth. The herders gave him a rababa, and carried a song from him back to his mother.") {
                item("rababa"); actorSkill(Skill.ANIMALS, 1); rep("cameleers", 5); morale(6)
            }
        }
        choice("حاول أن تهدّئها", "Try to calm them") {
            check(Skill.ANIMALS, 3)
            success("أعاد جمعة القطيع قبل الفجر. شكره الرعاة كأنه ابنهم، واستعاد من إبل ديرته ما كان قد نسيه.",
                "Juma had the herd back before dawn. The herders thanked him like a son, and he relearned things about home camels he'd forgotten.") {
                actorSkill(Skill.ANIMALS, 1); rep("cameleers", 5); actorMorale(10)
            }
            failure("هاجت إبلكم مع إبلهم، فقضيتم الليل كله تجمعونها.",
                "Your own camels caught the panic too, and you spent the whole night rounding them up.") {
                camelHealth(-6); actorMorale(-5)
            }
        }
        choice("نساعد بالحبال والأيدي", "Lend ropes and hands") {
            outcome("تعبتم حتى الفجر، لكن القطيع رجع. وأهداكم الرعاة نعجتين شكرًا.",
                "It took until dawn, but the herd came back. The herders gave you two ewes in thanks.") {
                health(-4); good("sheep", 2); rep("cameleers", 3)
            }
        }
        choice("نُبعد إبلنا عن الفوضى", "Keep our camels well clear") {
            outcome("نجت إبلكم من الفوضى. لم يقل جمعة شيئًا، لكنه ظل يحدّق في الظلام حتى الصباح.",
                "Your camels stayed out of the chaos. Juma said nothing, but he stared into the dark until morning.") {
                actorMorale(-8)
            }
        }
    },

    // ------------------------------------------------------------------ bakhit (ship's cook)
    event("bakhit_story_1", Trigger.CREW) {
        crew = "bakhit"
        art = "storm"
        title("أنف بخيت", "Bakhit's Nose")
        text("توقف {actor} فجأة ورفع أنفه للريح كقطّ عند باب مطبخ. «عجاج جاي. أشمّه مثل ما كنت أشمّ الشمال قبل ما يقلب البحر.» السماء صافية تمامًا، والرجال يتبادلون النظرات. بخيت يقسم بحظّه الذي لم يخذله قط، وهو قسم لا يطمئن أحدًا.",
            "{actor} stops dead and lifts his nose to the wind like a cat at a kitchen door. “Sandstorm coming. I can smell it, same as I used to smell the shamal before it turned the sea over.” The sky is perfectly clear, and the crew exchange glances. Bakhit swears by his luck, which has never once failed him, an oath that reassures nobody.")
        choice("نثق بأنفه ونخيّم مبكرًا", "Trust his nose and make camp early") {
            check(Skill.LORE, 3)
            success("بعد ساعة اسودّ الأفق وهبّ العجاج، وأنتم في مأمن خلف الكثيب. صار الرجال ينادونه «أبو خشم».",
                "An hour later the horizon went black and the sandstorm struck, with you snug behind a dune. The crew now call him “The Nose.”") {
                camelHealth(5); morale(5); actorMorale(10); flag("bakhit_nose")
            }
            failure("لم يهبّ شيء. ضاع نصف يوم، ولن يدع الرجال بخيت ينسى هذا.",
                "Nothing came. Half a day wasted, and the crew will never let Bakhit forget it.") {
                days(1); actorMorale(-6)
            }
        }
        choice("نواصل المسير", "Press on") {
            check(Skill.NAVIGATION, 3)
            success("إن كان العجاج قد جاء فقد مرّ بعيدًا. وصلتم سالمين، وبخيت يصرّ أنه شمّه.",
                "If a storm came, it passed far off. You arrived safely, and Bakhit insists he smelled it.") {
                actorMorale(-3)
            }
            failure("ضربكم العجاج في العراء، ففقدتم بعض الحمولة. ولم يقل بخيت «قلت لكم» إلا ثلاث مرات.",
                "The storm caught you in the open and you lost some cargo. Bakhit said “I told you so” only three times.") {
                loseCargoPct(5); water(-4); camelHealth(-6)
            }
        }
        choice("احكِ لنا حكاية بحرية ونرى", "Tell us a sea story while we wait and see") {
            outcome("حكى عن حوت ابتلع مرساة ثم أعادها مصقولة. لم يأتِ عجاج، أو ربما نسي الجميع أن ينتبهوا.",
                "He told of a whale that swallowed an anchor and spat it back polished. No storm came, or maybe everyone forgot to watch for one.") {
                morale(5)
            }
        }
    },
    event("bakhit_story_2", Trigger.CREW) {
        crew = "bakhit"
        art = "camp"
        title("رفيق السفينة", "An Old Shipmate")
        text("صاح رجل من بين المسافرين: «بخيت؟! يا ولد!» إنه نوفل، رفيق {actor} أيام السفن، وقد صار صاحب مقهى وتجارة صغيرة. تعانقا وتذكّرا العواصف والقدور المقلوبة، ثم همس نوفل: «ما زلت أحلم بمرقك يا بخيت. بعني الطريقة، أو اطبخه لنا الليلة كلنا.»",
            "A man among the travellers shouts, “Bakhit?! You rascal!” It's Nawfal, {actor}'s shipmate from the dhow days, now the owner of a coffeehouse and a modest trade. They embrace and relive storms and upended pots. Then Nawfal lowers his voice. “I still dream about your fish stew, Bakhit. Sell me the recipe, or cook it for all of us tonight.”")
        choice("نوفل يحتاج أنفًا لصفقة بهار", "Nawfal needs a nose for a spice deal") {
            requires(flag("bakhit_nose")); hiddenIfLocked()
            outcome("شمّ بخيت أكياس نوفل، وفرز الهيل المغشوش من الطيب. كافأه نوفل، وأسرّ لكم بخبر عن أسعار البهارات.",
                "Bakhit sniffed through Nawfal's sacks and sorted the doctored cardamom from the good. Nawfal rewarded him, and let slip some news about spice prices.") {
                gold(30); rumor(GoodCategory.SPICE, true); actorMorale(8)
            }
        }
        choice("اطبخه للجميع", "Cook it for everyone") {
            requires(hasGood("dried_fish", 3))
            outcome("طبخ بخيت مرق البحّارة بالسمك المجفّف واللومي، وأكل الجميع حتى غنّوا. وتعلّم من نوفل سرًّا أو اثنين أيضًا.",
                "Bakhit made his sailors' stew with dried fish and black lime, and everyone ate until they sang. He picked up a trick or two from Nawfal as well.") {
                good("dried_fish", -3); morale(10); health(5); actorSkill(Skill.PROVISION, 1)
            }
        }
        choice("بِع الطريقة لنوفل", "Sell Nawfal the recipe") {
            outcome("دفع نوفل بسخاء. لكن بخيت ظل يحدّق في النار: «الطبخة اللي تنباع… ذكرى تنباع.»",
                "Nawfal paid handsomely. But Bakhit kept staring into the fire. “Sell a recipe, and you sell a memory.”") {
                gold(50); actorMorale(-10)
            }
        }
        choice("اكتفيا بفنجان قهوة", "Just catch up over coffee") {
            outcome("سهرا حتى منتصف الليل يتذكّران البحر. بخيت أسعد مما رأيته منذ زمن.",
                "They talked about the sea until midnight. Bakhit looks happier than you've seen him in ages.") {
                morale(2); actorMorale(8)
            }
        }
    },

    // ------------------------------------------------------------------ dhafer (lava-field guide)
    event("dhafer_story_1", Trigger.CREW) {
        crew = "dhafer"
        art = "mountain"
        title("ماء تحت الحجر", "Water Under the Stone")
        text("حين خفّت القِرَب، اقترب {actor} وقال بصوت لا يسمعه غيرك: «فيه قَلْت قريب، ماء مطر محبوس بين الصخور. ما يعرفه إلا أهلي، وحلفت ما أدلّ عليه غريب.» نظر إلى القِرَب، ثم إلى الأفق، ثم إليك. لم يطلب شيئًا، لكن الصراع واضح في عينيه.",
            "With the waterskins growing light, {actor} leans in and speaks so only you can hear. “There's a rock pool close by, rainwater trapped between the stones. Only my people know it, and I swore never to show it to an outsider.” He glances at the sagging skins, then at the horizon, then at you. He asks for nothing, but the struggle is plain in his eyes.")
        choice("اطلب منه أن يدلّنا عليه", "Ask him to show you") {
            outcome("قادكم إليه صامتًا. ملأتم القِرَب حتى فاضت، لكن ظافر لم ينطق بكلمة بقية اليوم.",
                "He led you there in silence. You filled every skin to bursting, but Dhafer didn't say another word all day.") {
                water(12); actorMorale(-8)
            }
        }
        choice("احترم يمينه، ودعه يجلب الماء وحده", "Respect his oath; let him fetch the water alone") {
            check(Skill.NAVIGATION, 3)
            success("عاد ظافر قبل المغيب بقِرَب ممتلئة على ناقتين، ونظر إليك نظرة لا تُنسى: «ما خيّبت ظنّي.»",
                "Dhafer came back before sunset with two camels' worth of full skins, and gave you a look you won't forget. “You didn't disappoint me.”") {
                water(8); actorMorale(12); flag("dhafer_trust")
            }
            failure("غاب حتى الفجر وجاء بنصف ما أراد؛ الصخور تغيّرت منذ آخر مرة. لكنه لم ينسَ أنك احترمت يمينه.",
                "He was gone until dawn and brought back half what he'd hoped; the rocks had shifted since his last visit. But he hasn't forgotten that you respected his oath.") {
                water(3); days(1); flag("dhafer_trust")
            }
        }
        choice("عندنا ما يكفي، نمضي", "We have enough. Move on") {
            outcome("أومأ ظافر بارتياح خفي. ماء أقل، لكن رجلًا أقرب إليك.",
                "Dhafer nodded with quiet relief. Less water, but a man who feels closer to you.") {
                actorMorale(5)
            }
        }
    },
    event("dhafer_story_2", Trigger.CREW) {
        crew = "dhafer"
        art = "mountain"
        title("دخان فوق الحرّة", "Smoke over the Lava Fields")
        text("تصاعد عمود دخان من بعيد، ثم انقطع وعاد ثلاث مرات. تجمّد {actor}: «هذي إشارة أهلي. أحد منهم في ورطة.» يقول إن مضاربهم على يوم من الدرب، عبر حجارة سوداء تمزّق الأخفاف. لا يطلب شيئًا، لكنه شدّ حزامه ولفّ عمامته، كأن قراره سبق كلامه.",
            "A column of smoke rises in the distance, breaks, and returns, three times. {actor} goes rigid. “That's my people's signal. One of them is in trouble.” Their camp is a day off the road, across black rock that chews camel pads to ribbons. He doesn't ask. But he has already tightened his belt and wound his headcloth, as if the decision came before the words.")
        choice("أهله يثقون بك؛ أرسل إليهم", "His people trust you. Send word") {
            requires(flag("dhafer_trust")); hiddenIfLocked()
            outcome("جاء أهل ظافر إليكم بأنفسهم يحملون راعيًا جريحًا يحتاج راحة. داويتموه، فأهدوكم قِرَبًا، وعلّموا ظافر دربًا في الحرّة لا يعرفه إلا كبارهم.",
                "Dhafer's people came to you instead, carrying an injured herder who needed rest. You tended him, and in thanks they gave you waterskins and taught Dhafer a lava-field road only their elders know.") {
                food(-3); item("hide_waterskins"); actorSkill(Skill.NAVIGATION, 1); rep("highland_clans", 6)
            }
        }
        choice("نذهب معه", "Go with him") {
            check(Skill.NAVIGATION, 4)
            success("عبرتم الحرّة في يوم وأنقذتم راعيًا محاصرًا بين الصخور. لن ينسى أهل ظافر ذلك، وصار ظافر يعرف الحرّة كما يعرف كفّه.",
                "You crossed the lava field in a day and rescued a herder trapped among the rocks. Dhafer's people won't forget it, and Dhafer now knows the field like the back of his hand.") {
                days(1); camelHealth(-4); rep("highland_clans", 8); actorSkill(Skill.NAVIGATION, 1)
            }
            failure("ضللتم بين الحجارة ووصلتم متأخرين، بعد أن تدبّر أهله أمرهم. ودفعت الإبل الثمن.",
                "You got lost among the rocks and arrived late, after his people had managed on their own. The camels paid the price.") {
                days(2); camelHealth(-8); rep("highland_clans", 3)
            }
        }
        choice("نرسل معه مؤونة، ويلحق بنا", "Send supplies with him; he'll catch up") {
            requires(foodAtLeast(10))
            outcome("انطلق ظافر وحده بحمل خفيف، ولحق بكم بعد يومين مغبرًّا راضيًا.",
                "Dhafer set off alone, travelling light, and caught up two days later, dusty and content.") {
                food(-6); rep("highland_clans", 5); actorMorale(8)
            }
        }
        choice("لا نقدر ننحرف عن الدرب", "We can't leave the road") {
            outcome("نظر إليك ظافر طويلًا، ثم أنزل حمله وقال: «اعذرني.» ومضى نحو الدخان وحده، ولم يعد.",
                "Dhafer looked at you a long time, then set down his pack. “Forgive me.” He walked toward the smoke alone, and did not come back.") {
                actorLeaves(); morale(-4)
            }
        }
    },

    // ------------------------------------------------------------------ mizna (herdswoman)
    event("mizna_story_1", Trigger.CREW) {
        crew = "mizna"
        art = "beast"
        title("الحُوار اليتيم", "The Orphaned Calf")
        text("على حافة الدرب وجدتم حُوارًا وليدًا يرتجف وحده والريح الباردة تعبث بوبره القصير، لا أثر لأمه ولا لقطيعه. ركعت {actor} بجانبه قبل أن يقول أحد شيئًا، ولفّته بعباءتها. «يحتاج حليب وماء ودفا… ويحتاجني.» تتباطأ القافلة، والرجال ينظرون إليك، ومزنة لا تنظر إلا إليه.",
            "At the roadside you find a newborn camel calf shivering alone, the wind ruffling its short fuzz, with no sign of its mother or its herd. {actor} is kneeling beside it before anyone can speak, wrapping it in her cloak. “He needs milk, water, warmth… and he needs me.” The caravan slows. The crew look at you. Mizna looks only at the calf.")
        choice("نأخذه معنا", "We'll take him with us") {
            outcome("صار الحُوار يتبع مزنة كظلّها، ويشرب ماءً أكثر مما يليق بحجمه. لم ترَ مزنة بهذه السعادة من قبل.",
                "The calf follows Mizna like her shadow and drinks more water than anything his size has a right to. You've never seen Mizna happier.") {
                water(-5); food(-2); actorMorale(14); flag("mizna_calf")
            }
        }
        choice("ابحثي له عن ناقة ترضعه", "Find a she-camel to foster him") {
            check(Skill.ANIMALS, 3)
            success("أقنعت مزنة ناقة عند رعاة قريبين بأن تتبنّاه. شكرها الرعاة، وانتشر عنها أنها تفهم الإبل كما تفهمها أمهاتها.",
                "Mizna coaxed a she-camel at a nearby herders' camp into adopting him. The herders were grateful, and word spread that she understands camels like their own mothers do.") {
                rep("cameleers", 5); actorMorale(8)
            }
            failure("رفضته النوق كلها، فتركته مزنة عند الرعاة بقلب مثقل.",
                "Every she-camel refused him. Mizna left him with the herders, heavy-hearted.") {
                actorMorale(-5)
            }
        }
        choice("نتركه لأول رعاة نصادفهم", "Leave him with the first herders we meet") {
            outcome("حملته مزنة إلى أقرب مضارب وسلّمته دون كلمة، وعملت بقية اليوم دون أن تدندن مرة.",
                "Mizna carried him to the nearest camp and handed him over without a word. She worked the rest of the day without humming once.") {
                actorMorale(-6)
            }
        }
    },
    event("mizna_story_2", Trigger.CREW) {
        crew = "mizna"
        art = "camp"
        title("عرض يصعب رفضه", "An Offer Hard to Refuse")
        text("راقب صاحب قطيع كبير {actor} يومين وهي تعالج ناقة عرجاء، ثم جاء بعرضه: «تعالي كبيرة رعاة عندي. ثلاث مية راس، وأجرك ضعف ما يعطونك.» مزنة لا تردّ. تلفّ الحبل على يدها وتفكّه، وتنظر إلى إبل القافلة واحدة واحدة كأنها تودّعها، أو تعدّها.",
            "The owner of a great herd has watched {actor} treat a lame she-camel for two days, and now he makes his offer. “Come be my head herdswoman. Three hundred head, and double whatever they pay you.” Mizna doesn't answer. She winds a rope around her hand and unwinds it, looking at your camels one by one as if saying goodbye, or counting them.")
        choice("«ومن يربّي الحُوار؟»", "“And who'll raise the calf?”") {
            requires(flag("mizna_calf")); hiddenIfLocked()
            outcome("ضحكت مزنة ورفضت العرض في الحال. كبر الحُوار حتى صار يحمل حملًا صغيرًا، وتعلّمت منه مزنة ما لم تعلّمها مئة ناقة.",
                "Mizna laughed and turned the offer down on the spot. The calf has grown enough to carry a small load of his own, and he's taught Mizna more than a hundred she-camels ever did.") {
                camels(1, "baladi"); actorSkill(Skill.ANIMALS, 1); morale(5)
            }
        }
        choice("نزيد أجرك", "We'll match it, with a bonus") {
            requires(gold(60))
            outcome("أخذت مزنة العلاوة وأعادت نصفها: «النص للإبل، علف زين.» وبقيت، بعزيمة جديدة.",
                "Mizna took the bonus and handed half of it back. “That half's for the camels. Good fodder.” She's staying, with fresh resolve.") {
                gold(-60); camelHealth(6); actorSkill(Skill.ANIMALS, 1); actorMorale(10)
            }
        }
        choice("ابقي لأجل الركب", "Stay for the crew's sake") {
            check(Skill.TRADE, 3)
            success("ذكّرتها بكل ليلة ضحكوا فيها حول النار. مسحت عينيها وقالت: «طيب… موسم واحد بعد.»",
                "You reminded her of every night of laughter around the fire. She wiped her eyes. “Fine… one more season.”") {
                actorMorale(6)
            }
            failure("لم تكفِ الكلمات. جمعت مزنة حبالها وودّعت الإبل واحدة واحدة.",
                "Words weren't enough. Mizna gathered her ropes and said goodbye to each camel in turn.") {
                actorLeaves(); morale(-3)
            }
        }
        choice("تستحقين الفرصة، اذهبي", "You've earned this. Go") {
            outcome("ودّعت مزنة الجميع واحدًا واحدًا، وأرسل صاحب القطيع ناقة هديةً للقافلة التي خرّجت كبيرة رعاته.",
                "Mizna said goodbye to everyone in turn, and the herd-owner sent a camel as a gift to the caravan that produced his new head herdswoman.") {
                actorLeaves(); camels(1); rep("cameleers", 6)
            }
        }
    },

    // ------------------------------------------------------------------ sultan (young rider)
    event("sultan_story_1", Trigger.CREW) {
        crew = "sultan"
        art = "road"
        title("فارس الطليعة", "Riding Point")
        text("يقترب {actor} على جمله متحمّسًا: «خلّني أتقدّم القافلة وأستطلع الدرب وحدي! إن كان فيه غزاة شفتهم قبل لا يشوفونا.» عمره لا يتجاوز العشرين، ويده على مقبض سيفه أكثر مما يلزم. يبتسم الرجال الكبار، أما سلطان فيرى نفسه بطل قصيدة لم تُكتب بعد.",
            "{actor} trots his camel up, all eagerness. “Let me ride ahead and scout the road alone! If there are raiders, I'll see them before they see us.” He can't be more than twenty, and his hand rests on his sword hilt rather more than necessary. The older men smile; Sultan sees himself as the hero of a poem not yet written.")
        choice("انطلق، وعُد قبل المغيب", "Go, and be back by sunset") {
            check(Skill.NAVIGATION, 3)
            success("عاد سلطان بخبر عن دروب لم تعرفوها، وبقصة يرويها لكل من يسمع. لا بأس، فقد استحقها.",
                "Sultan came back with news of roads you didn't know, and a story he tells anyone who'll listen. Fair enough: he earned it.") {
                reveal(3); actorMorale(10); flag("sultan_scout")
            }
            failure("عاد متأخرًا، مرضوضًا من سقطة، وجمله يعرج. لم يحكِ قصة هذه المرة.",
                "He came back late, bruised from a fall, his camel limping. No stories this time.") {
                injure(3); camelHealth(-4); actorMorale(-5)
            }
        }
        choice("خذ معك أحد القدامى", "Take one of the old hands with you") {
            requires(crewAtLeast(3))
            outcome("تذمّر سلطان من «المربّية»، لكنه تعلّم في نصف يوم كيف يقرأ الغبار ويختبئ في ظل الكثيب.",
                "Sultan grumbled about his “nursemaid,” but in half a day he learned to read dust plumes and hide in a dune's shadow.") {
                reveal(2); actorMorale(4); flag("sultan_mentored")
            }
        }
        choice("ابقَ مع القافلة", "Stay with the caravan") {
            outcome("أغمد سلطان حماسه مع سيفه، وظل عابسًا حتى العشاء.",
                "Sultan sheathed his enthusiasm along with his sword, and sulked until supper.") {
                actorMorale(-8)
            }
        }
    },
    event("sultan_story_2", Trigger.CREW) {
        crew = "sultan"
        art = "camp"
        title("شاعر للإيجار", "A Poet for Hire")
        text("نزل عندكم شاعر جوّال يعرض قصائد مدح لمن يدفع. ما إن سمع {actor} حتى ركض إليك: «يا طويل العمر! قصيدة باسمي! تخيّل الناس يردّدونها في المجالس! وأسدّد لك من أجري!» الشاعر يفرك يديه ويرفع السعر بحاجبيه، والرجال يكتمون الضحك بصعوبة.",
            "A wandering poet stops at your camp, offering praise poems to anyone who pays. The moment {actor} hears, he runs to you. “Boss! A poem with my name in it! Imagine people reciting it in every majlis! I'll pay you back from my wages!” The poet rubs his hands and raises his price with his eyebrows. The crew are trying very hard not to laugh.")
        choice("الشاعر سمع بمغامرته", "The poet's already heard of his ride") {
            requires(flag("sultan_scout")); hiddenIfLocked()
            outcome("قال الشاعر: «فارس الطليعة؟ سمعت به!» ونظم القصيدة بلا مقابل. وقف سلطان أطول بشبر، وصار يتدرّب ضعف ما كان.",
                "“The rider who scouted alone? I've heard of him!” said the poet, and composed the poem for free. Sultan stood a hand taller, and now trains twice as hard.") {
                actorSkill(Skill.COMBAT, 1); actorMorale(12); renown(1)
            }
        }
        choice("اقترح قصيدة عن معلّمه", "Suggest a poem about his mentor instead") {
            requires(flag("sultan_mentored")); hiddenIfLocked()
            outcome("احتجّ سلطان، ثم سمع القصيدة عن الرجل العجوز الذي علّمه قراءة الغبار، فسكت متأثرًا. شيء ما نضج فيه تلك الليلة.",
                "Sultan protested, then heard the poem about the old hand who'd taught him to read the dust, and fell quiet, moved. Something in him grew up that night.") {
                actorSkill(Skill.NAVIGATION, 1); morale(6)
            }
        }
        choice("ادفع للشاعر", "Pay the poet") {
            requires(gold(40))
            outcome("جاءت القصيدة مبالغًا فيها جدًا: صرع سلطان فيها مئة فارس. يحفظها عن ظهر قلب، ويردّدها كثيرًا… كثيرًا جدًا.",
                "The poem is wildly exaggerated: Sultan slays a hundred horsemen in it. He knows it by heart and recites it often. Very often.") {
                gold(-40); actorMorale(15); morale(-2)
            }
        }
        choice("الأفعال قبل القصائد يا سلطان", "Deeds come before poems, Sultan") {
            check(Skill.LORE, 3)
            success("فكّر سلطان طويلًا ثم قال: «صدقت. خلّ القصيدة تجي لحالها.» وصار يتمرّن مع الحرّاس كل فجر.",
                "Sultan thought it over. “You're right. Let the poem come on its own.” Now he drills with the guards every dawn.") {
                actorSkill(Skill.COMBAT, 1); actorMorale(-2)
            }
            failure("لم يسمع سلطان إلا «لا»، فعبس أسبوعًا كاملًا.",
                "All Sultan heard was “no,” and he sulked for a week.") {
                actorMorale(-10)
            }
        }
    },

    // ------------------------------------------------------------------ afra (mapmaker)
    event("afra_story_1", Trigger.CREW) {
        crew = "afra"
        art = "road"
        title("الزاوية البيضاء", "The Blank Corner")
        text("تفرد {actor} خريطتها على صخرة وتشير إلى بقعة بيضاء بجوار الدرب: «هنا، بين دربين معروفين، ما رسمه أحد. وادٍ؟ آبار؟ أطلال؟ يوم واحد بس، وأملأها.» أصابعها ملطّخة بالحبر، وعيناها تلمعان كتاجر وجد سوقًا لم يدخله أحد. «الخريطة الناقصة مثل الجملة الناقصة… تعذّبني.»",
            "{actor} spreads her map over a rock and points to a white patch beside the road. “Right here, between two known roads, nobody has ever drawn a thing. A wadi? Wells? Ruins? One day, that's all, and I'll fill it in.” Her fingers are inky, her eyes bright as a merchant's who's found an untouched market. “An unfinished map is like an unfinished sentence. It torments me.”")
        choice("نعرّج يومًا لترسمها", "Take a day's detour so she can chart it") {
            outcome("وجدت عفراء واديًا فيه بئران ودربًا مختصرًا، فرسمت كل شيء بخطوط دقيقة كالشعر، ونامت والخريطة على صدرها.",
                "Afra found a wadi with two wells and a shortcut, drew it all in hair-fine lines, and fell asleep with the map on her chest.") {
                days(1); water(-3); reveal(4); actorMorale(12); flag("afra_charted")
            }
        }
        choice("ارسميها من أعلى التلّ ليلًا", "Chart it from the ridge tonight") {
            check(Skill.NAVIGATION, 3)
            success("تحت القمر وعلى هدي النجوم رسمت عفراء نصف الزاوية. ونصف خريطة خير من لا شيء.",
                "By moonlight and starlight Afra charted half the blank corner. Half a map beats none.") {
                reveal(2); actorMorale(6)
            }
            failure("زلّت قدمها في الظلام فخدشت ركبتها، ولم ترَ شيئًا يُذكر.",
                "She slipped in the dark, scraped her knee, and saw next to nothing.") {
                actorHealth(-8); actorMorale(-3)
            }
        }
        choice("الخرائط لا تملأ البطون", "Maps don't fill bellies") {
            outcome("طوت عفراء خريطتها بعناية موجعة. ستعود إلى تلك الزاوية يومًا، معك أو من دونك.",
                "Afra folded her map with painful care. She'll come back to that corner one day, with you or without you.") {
                actorMorale(-8)
            }
        }
    },
    event("afra_story_2", Trigger.CREW) {
        crew = "afra"
        art = "camp"
        title("لمن الخريطة؟", "Whose Map Is It?")
        text("جاء رجلان يسألان عن {actor} وخريطتها التي صار الناس يتحدّثون عنها. الأول ورّاق من النسّاخ يعرض ثمنًا معقولًا ليحفظها في خزانتهم. والثاني رجل باسم بعينين لا تبتسمان، يعرض ضعف الثمن «لأصدقاء يحبّون الدروب الخفية». تضمّ عفراء الخريطة إلى صدرها وتنظر إليك.",
            "Two men come asking for {actor} and the map people have started talking about. The first, a scribe of the copyists' guild, offers a fair price to keep it in their archive. The second is a smiling man whose eyes don't smile; he offers double “on behalf of friends who love the quiet roads.” Afra clutches the map to her chest and looks at you.")
        choice("أضيفي الزاوية الجديدة وقدّميها للورّاقين", "Add the new corner and present it to the scribes") {
            requires(flag("afra_charted")); hiddenIfLocked()
            outcome("حين رأى الورّاق الزاوية المرسومة حديثًا رفع الثمن من تلقاء نفسه، وكتب اسم عفراء على الغلاف. صارت تعرف الآن أن عملها سيبقى.",
                "When the scribe saw the freshly charted corner, he raised his own offer and wrote Afra's name on the cover. Now she knows her work will last.") {
                gold(80); rep("scribes", 8); actorSkill(Skill.LORE, 1); renown(1)
            }
        }
        choice("بيعيها للورّاقين", "Sell it to the scribes") {
            outcome("نُسخت الخريطة في خزانة النسّاخ، وأعطوا عفراء نسخة تكمل عليها. ثمن معقول وضمير مرتاح.",
                "The map was copied into the guild archive, and they gave Afra a copy to keep working on. A fair price and a clear conscience.") {
                gold(55); rep("scribes", 5); actorMorale(4)
            }
        }
        choice("نحتفظ بها لنا", "Keep it for ourselves") {
            outcome("ابتسمت عفراء وأكملت الخريطة لكم وحدكم: أطلس دروب لا يملكه غيركم.",
                "Afra smiled and finished the map for your eyes only: an atlas of roads nobody else has.") {
                item("route_atlas"); actorMorale(8)
            }
        }
        choice("بيعيها للرجل الباسم", "Sell it to the smiling man") {
            outcome("عدّ الرجل الدنانير بسرعة واختفى. وفي الفجر كانت عفراء قد اختفت أيضًا، وتركت ورقة: «الخرائط للمسافرين، لا للصوص.»",
                "The man counted out the coins quickly and vanished. By dawn Afra had vanished too, leaving a note: “Maps are for travellers, not thieves.”") {
                gold(130); rep("road_wardens", -6); actorLeaves()
            }
        }
    },

    // ------------------------------------------------------------------ khalaf (money-changer)
    event("khalaf_story_1", Trigger.CREW) {
        crew = "khalaf"
        art = "market"
        title("الدنانير الخفيفة", "The Light Coins")
        text("وزن {actor} صرّة الدنانير التي دفعها لكم آخر مشترٍ، ثم وزنها ثانية، ثم قطّب: «مقصوصة يا طويل العمر. كل قطعة ناقصها عُشرها.» يقلّب الدنانير بأصابع لا ترتجف، ويذكر أن الرجل ما زال قريبًا. ثم يضيف بهدوء: «أو نصرفها في السوق الجاي، ومحد بيدري.»",
            "{actor} weighs the purse your last buyer paid you, weighs it again, and frowns. “Clipped, boss. Every coin's missing a tenth.” He turns the dinars over with fingers that never tremble and notes that the buyer is still nearby. Then, mildly: “Or we could pass them on at the next market, and nobody would ever know.”")
        choice("نواجه المشتري", "Confront the buyer") {
            check(Skill.TRADE, 3)
            success("أمام ميزان خلف لم يجد الرجل ما يقول، فدفع الفرق ومعه اعتذار.",
                "Faced with Khalaf's scales, the man had nothing to say. He paid the difference, with an apology on top.") {
                gold(30); actorMorale(6)
            }
            failure("أنكر الرجل وصاح، والتفّ حوله أصحابه. خرجتم بلا شيء، وبسمعة قوم يحبّون الخصام.",
                "The man denied everything loudly, and his friends closed ranks. You came away with nothing, and a name for picking quarrels.") {
                repLocal(-4); actorMorale(-4)
            }
        }
        choice("نبلّغ بيت الصرف", "Report it to the House of Exchange") {
            outcome("سجّل الصيارفة اسم المشتري، وأعادوا لكم جزءًا من الفرق. وحفظوا اسم خلف أيضًا، بإعجاب.",
                "The money-changers logged the buyer's name and refunded part of the difference. They noted Khalaf's name too, admiringly.") {
                gold(12); rep("money_changers", 6); actorMorale(4); flag("khalaf_guild")
            }
        }
        choice("نصرفها في السوق الجاي", "Pass them on at the next market") {
            outcome("لم تخسر شيئًا. لكن خلف عدّ الدنانير تلك الليلة ببطء غير معتاد، ولم ينظر إليك.",
                "You lost nothing. But that night Khalaf counted the coins unusually slowly, and didn't look at you.") {
                gold(20); rep("money_changers", -4); actorMorale(-10)
            }
        }
    },
    event("khalaf_story_2", Trigger.CREW) {
        crew = "khalaf"
        art = "market"
        title("فضّة نائمة", "Sleeping Silver")
        text("يفتح {actor} دفتره ويشير إلى عمود من الأرقام: «فلوسنا نايمة في الصندوق. أسعار الصرف بين الساحل والجبل فيها فرق، وأعرف صرّاف في كل سوق.» يقترح أن يشغّل جزءًا من المال، أو يشتري لكم صكّ نقابة يفتح الأبواب. يتكلّم بهدوء من يحسب كل شيء، إلا حماسه.",
            "{actor} opens his ledger and taps a column of figures. “Our money is asleep in the chest. The exchange rates between the coast and the hills don't match, and I know a changer in every market.” He proposes putting some coin to work, or buying you a guild writ that opens doors. He speaks with the calm of a man who calculates everything except his own enthusiasm.")
        choice("بيت الصرف يتذكّر خلف", "The House of Exchange remembers Khalaf") {
            requires(flag("khalaf_guild")); hiddenIfLocked()
            outcome("عرض الصيارفة على خلف مقعدًا بينهم، فاعتذر بأدب وطلب بدلًا منه أن يطّلع على دفاترهم بضع ليالٍ. عاد بربح صغير وعلم كثير.",
                "The money-changers offered Khalaf a seat among them. He politely declined and asked instead to study their ledgers for a few evenings. He came back with a small profit and a great deal of knowledge.") {
                gold(30); rep("money_changers", 6); actorSkill(Skill.TRADE, 1)
            }
        }
        choice("شغّل المال يا خلف", "Put the money to work, Khalaf") {
            requires(gold(100))
            check(Skill.TRADE, 3)
            success("صرف خلف وأعاد الصرف ثلاث مرات في يوم واحد. ربح نظيف، وابتسامة نادرة.",
                "Khalaf exchanged and re-exchanged three times in a single day. A clean profit, and a rare smile.") {
                gold(60); actorSkill(Skill.TRADE, 1); actorMorale(6)
            }
            failure("انقلب السعر في منتصف الصفقة. خسارة يكتبها خلف في دفتره بخط صغير جدًا.",
                "The rate flipped mid-trade. A loss Khalaf records in his ledger in very small handwriting.") {
                gold(-50); actorMorale(-6)
            }
        }
        choice("اشترِ لنا صكّ نقابة", "Buy us a guild writ") {
            requires(gold(80))
            outcome("عاد خلف بصكّ مختوم وخصم انتزعه من البائع: «ما يصير ندفع السعر الأول.»",
                "Khalaf came back with a sealed writ and a discount he'd wrung from the seller. “Nobody pays the first price.”") {
                gold(-70); item("guild_writ"); actorMorale(6)
            }
        }
        choice("خلّ الفلوس في الصندوق", "Leave the money in the chest") {
            outcome("أغلق خلف دفتره بتنهيدة: «الفلوس النايمة… تحلم بغيرنا.»",
                "Khalaf closed his ledger with a sigh. “Sleeping money dreams of other people.”") {
                actorMorale(-3)
            }
        }
    },

    // ------------------------------------------------------------------ ruqayya (bonesetter)
    event("ruqayya_story_1", Trigger.CREW) {
        crew = "ruqayya"
        art = "market"
        title("بائع المعجزات", "The Miracle Seller")
        text("يقف رجل على صندوق وينادي: «زيت العجائب! يجبر الكسر ويكسر الحمّى ويرجّع الشباب!» والناس يتزاحمون حوله، وبينهم شيخ يتوكّأ على ركبة متورّمة. شمّت {actor} قارورة وكادت تنفجر: «سليط وفلفل! هذا بيحرق جروحهم!» عيناها تقدحان، ويداها اللتان تجبران العظام بلطف مشدودتان الآن كقبضتي مصارع.",
            "A man on a crate is bellowing, “Wonder oil! Mends bones, breaks fevers, brings back your youth!” and people are crowding in, among them an old man leaning on a swollen knee. {actor} sniffs a flask and nearly explodes. “Sesame oil and pepper! It'll burn their wounds!” Her eyes blaze, and the hands that set bones so gently are now clenched like a wrestler's fists.")
        choice("تحدّيه أمام الناس بمريض حقيقي", "Challenge him with a real patient") {
            check(Skill.MEDICINE, 3)
            success("جاءت امرأة بابنها مخلوع الكتف. دهنه البائع بزيته فصرخ الصبي، ثم ردّت رقيّة الكتف بحركة واحدة. هرب البائع، وصفّق السوق.",
                "A woman brought her son with a dislocated shoulder. The seller rubbed on his oil and the boy howled; then Ruqayya put the shoulder back in a single move. The seller fled, and the market cheered.") {
                repLocal(6); actorMorale(10); flag("ruqayya_won")
            }
            failure("كان المريض الذي اختاره البائع من أعوانه، فـ«شُفي» أمام الجميع، وخرجت رقيّة تغلي.",
                "The patient the seller picked was his own accomplice. He was “cured” before everyone's eyes, and Ruqayya stalked off seething.") {
                repLocal(-3); actorMorale(-6)
            }
        }
        choice("نشتري بضاعته كلها ونريح الناس منها", "Buy up his whole stock to get it off the street") {
            requires(gold(30))
            outcome("باعك البائع قواريره كلها فرحًا ورحل. على الأقل صار عندكم سليط للطبخ.",
                "The seller happily sold you every flask and left town. At least you've got cooking oil now.") {
                gold(-30); good("sesame_oil", 4); actorMorale(4)
            }
        }
        choice("ليس شأننا", "It's not our business") {
            outcome("مشت رقيّة معكم، لكنها التفتت كل خطوتين: «مساكين اللي يشترون.»",
                "Ruqayya walked on with you, glancing back every other step. “Those poor people buying it.”") {
                actorMorale(-8)
            }
        }
    },
    event("ruqayya_story_2", Trigger.CREW) {
        crew = "ruqayya"
        art = "mountain"
        title("يدا الجدّة", "Grandmother's Hands")
        text("وصل شاب من قرى الجبل يحمل صرّة أدوات قديمة: جبائر ولفائف وخيوط. «جدتك تسلّم عليك يا رقيّة. يداها ما عادت تقوى، والقرى بلا مجبّر.» قلّبت {actor} الأدوات طويلًا، ثم رفعت عينيها إليك. في وجهها حنين إلى قريتها، وفي وقفتها وفاء للقافلة.",
            "A young man from the mountain villages arrives with a bundle of old tools: splints, bandages, thread. “Your grandmother sends her greetings, Ruqayya. Her hands aren't strong anymore, and the villages have no bonesetter.” {actor} turns the tools over for a long time, then looks up at you. Her face holds longing for her village; her stance, loyalty to the caravan.")
        choice("بائع المعجزات يريد أن يتعلّم", "The miracle seller wants to learn") {
            requires(flag("ruqayya_won")); hiddenIfLocked()
            outcome("يا للمفاجأة: بائع الزيت نفسه لحق بكم نادمًا يريد تعلّم الطب الحقيقي. أرسلته رقيّة إلى جدتها تلميذًا، وبقيت هي، وقد علّمها الموقف أن المداواة تعليم أيضًا.",
                "Lo and behold: the oil seller himself has followed you, contrite, wanting to learn real medicine. Ruqayya sent him to her grandmother as an apprentice and stayed on herself, having learned that healing is also teaching.") {
                actorSkill(Skill.MEDICINE, 1); rep("highland_clans", 5); morale(5)
            }
        }
        choice("نرسل إلى القرى مالًا ودواءً", "Send money and medicine to the villages") {
            requires(gold(50))
            outcome("حمل الشاب كيسًا ودواءً ورسالة من رقيّة فيها كل ما تعرف. بقيت معكم، وقلبها أخف.",
                "The young man left with a purse, medicines, and a letter from Ruqayya holding everything she knows. She stays with you, lighter of heart.") {
                gold(-50); rep("highland_clans", 5); actorMorale(10)
            }
        }
        choice("ابقي حتى نهاية الموسم", "Stay until the season ends") {
            check(Skill.LORE, 3)
            success("اتفقتما: موسم واحد، ثم تعود إلى قريتها. أومأت بارتياح، فقد صار القرار واضحًا.",
                "You agreed: one season, then she goes home. She nodded, relieved to have it settled.") {
                actorMorale(4)
            }
            failure("حاولتَ، لكن صرّة الأدوات في يدها كانت أبلغ من كلامك. ودّعتكم مع الفجر.",
                "You tried, but the bundle of tools in her hands spoke louder than you did. She left at dawn.") {
                actorLeaves(); morale(-3)
            }
        }
        choice("اذهبي، القرى تحتاجك", "Go. The villages need you") {
            outcome("قبل أن تغادر فحصت رقيّة كل من في القافلة، وجبرت وضمّدت حتى الغروب. ثم مضت مع الشاب صاعدةً درب الجبل.",
                "Before leaving, Ruqayya examined everyone in the caravan, setting and bandaging until sunset. Then she climbed the mountain road with the young man.") {
                healAll(); actorLeaves(); rep("highland_clans", 8)
            }
        }
    },
)
