package qafila.content.events

import qafila.content.EventDef
import qafila.dsl.*
import qafila.model.*

/**
 * Personal story arcs for the CREW_B roster: two beats per crew member
 * (story 1 ~10 days after joining, story 2 ~24 days). Flags are prefixed with the crew id.
 */
val CREW_EVENTS_B: List<EventDef> = listOf(
    // ================================================================ Turki the Negotiator
    event("turki_story_1", Trigger.CREW) {
        crew = "turki"
        art = "road"
        title("دين قديم", "An Old Debt")
        text("لحق بالقافلة فارس يلوّح بدفتر مهترئ ويسأل عن {actor} بالاسم: «عمّي شيخ المزاد يسلّم عليك، ويذكّرك بتسعين دينارًا». شحب وجه تركي لحظة، ثم استعاد ابتسامته الشهيرة: «يا طويل العمر، الحساب فيه نظر». لم يبتسم الفارس. والتفت إليك تركي بنظرة رجل يحتاج إلى نجدة، ويفضّل أن يموت عطشًا على أن يطلبها.",
            "A rider catches up with the caravan, waving a battered ledger and asking for {actor} by name. 'My uncle, the auction master, sends his greetings — and a reminder of ninety dinars.' Turki pales for a moment, then rallies his famous smile: 'My friend, those figures are open to interpretation.' The rider does not smile back. Turki glances at you like a man who badly needs rescuing and would rather die of thirst than ask.")
        choice("ندفع عنه التسعين", "Pay the ninety for him") {
            requires(gold(90))
            outcome("عدّ الفارس الدنانير ومضى راضيًا. سكت تركي على غير عادته، ثم قال: «هذا دين ما راح أساوم عليه أبد».",
                "The rider counts the coins and rides off content. Turki is quiet for once, then says: 'That's one debt I will never haggle over.'") {
                gold(-90); actorMorale(20); flag("turki_debt_paid")
            }
        }
        choice("دعه يفاوض", "Let him haggle") {
            check(Skill.TRADE, 3)
            success("تحدّث تركي عن الجراد والمواسم العجاف وكرم الأجداد حتى رضي الفارس بثلاثين دينارًا، وترك لكم في الطريق خبرًا ثمينًا عن الأسعار.",
                "Turki talks of locusts, lean harvests and the generosity of forefathers until the rider settles for thirty dinars — and lets slip a useful bit of market gossip.") {
                gold(-30); actorMorale(5); rumor()
            }
            failure("كلما تكلّم تركي زاد الفارس فائدة «على إضاعة وقته». دفعتم ستين دينارًا قبل أن يكبر الرقم أكثر.",
                "Every word out of Turki's mouth adds interest 'for wasting my time'. You pay sixty before the figure can climb any higher.") {
                gold(-60); actorMorale(-5)
            }
        }
        choice("ديونه شأنه", "His debts are his own affair") {
            outcome("أفرغ تركي صرّة مدّخراته في يد الفارس، وأفرغ معها مزاجه. لم يُسمع له نداء ولا نكتة بقية اليوم.",
                "Turki empties his savings into the rider's hand, and his good humour along with them. Not a joke or a sales pitch out of him for the rest of the day.") {
                actorMorale(-15)
            }
        }
    },
    event("turki_story_2", Trigger.CREW) {
        crew = "turki"
        art = "camp"
        title("رسالة شيخ المزاد", "A Letter from the Auction Master")
        text("وصلت رسالة مختومة باسم {actor}. قرأها تركي مرتين ثم ضحك بصوت مبحوح: شيخ المزاد العجوز سمع بصيته على الدروب، ويعرض عليه أن يعود مناديًا أول في السوق الكبير، بأجر لا تقدر عليه قافلة. طوى تركي الرسالة وفتحها وطواها، ثم قال: «وش رايك؟ طلعت ما أعرف أساوم على نفسي».",
            "A sealed letter arrives addressed to {actor}. Turki reads it twice, then laughs hoarsely: the old auction master has heard his name on the roads and wants him back as head crier of the great market, on wages no caravan could match. Turki folds the letter, unfolds it, folds it again. 'What do you think? Turns out I can't haggle over myself.'")
        choice("يردّ الجميل بطريقته", "He repays you his own way") {
            requires(flag("turki_debt_paid"))
            outcome("كتب تركي يعتذر عن المنصب، وطلب من شيخ المزاد بدلًا منه أن يزكّي القافلة التي سدّدت دينه. جاء الرد خطاب توصية يفتح أبواب كبار التجار.",
                "Turki writes back declining the post, and asks the master instead to vouch for the caravan that paid his debt. The reply is a letter of introduction that opens the doors of the great merchants.") {
                item("letter_of_introduction"); rep("great_market", 5); actorMorale(10)
            }
        }
        choice("نزيد أجره ليبقى", "Offer him a raise to stay") {
            requires(gold(40))
            outcome("قبل تركي الزيادة وأقسم أن يثبت أنه يستحق كل دينار. في المساء كان يتدرّب على المساومة مع الإبل.",
                "Turki accepts the raise and swears to prove he's worth every dinar. By evening he is practising his haggling on the camels.") {
                gold(-40); actorMorale(15); actorSkill(Skill.TRADE, 1)
            }
        }
        choice("لا نقف في طريقه", "Don't stand in his way") {
            outcome("ودّعكم تركي بعينين دامعتين ووعد صادق. بعد أيام وصلت صرّة من شيخ المزاد: «ثمن أحسن منادٍ في الجزيرة».",
                "Turki says goodbye with wet eyes and an honest promise. Days later a purse arrives from the auction master: 'For the best crier on the peninsula.'") {
                actorLeaves(); gold(80); rep("great_market", 6)
            }
        }
        choice("القرار قراره", "It's his decision") {
            outcome("بقي تركي، لكنه ظلّ أيامًا يحدّث النجوم عن السوق الكبير.",
                "Turki stays, but for days afterwards he talks to the stars about the great market.") {
                actorMorale(-6)
            }
        }
    },

    // ================================================================ Shamma the Navigator
    event("shamma_story_1", Trigger.CREW) {
        crew = "shamma"
        art = "night"
        title("صندوق الأشرعة", "The Sail Box")
        text("في سمر الليل أخرجت {actor} صندوقًا صغيرًا من خشب الساج، فيه دنانير معدودة ورسم لسفينة بصاريين. «هذا صندوق الأشرعة. أبوي نوخذة، وأنا بصير نوخذة، بس على سفينتي». ثم سكتت لحظة، وسألتك بلا مقدّمات إن كنت ترضى أن تكون شريكها الأول في سفينة لم تُبنَ بعد.",
            "At the evening fire {actor} brings out a little teak box: a handful of coins and a sketch of a two-masted dhow. 'My sail box. My father's a captain, and I'll be one too — on my own ship.' She pauses, then, without any preamble, asks whether you'd care to be the first partner in a ship that hasn't been built yet.")
        choice("نشاركها بستين دينارًا", "Invest sixty dinars") {
            requires(gold(60))
            outcome("كتبت شمّا اسمك في أعلى قائمة الشركاء بخط عريض، ورسمت بجانبه جملًا صغيرًا واقفًا على سطح سفينة.",
                "Shamma writes your name at the top of the partners' list in bold letters, and doodles a small camel standing on a ship's deck beside it.") {
                gold(-60); actorMorale(15); flag("shamma_investor")
            }
        }
        choice("نعلّمها حساب الربح", "Teach her to reckon a profit") {
            check(Skill.TRADE, 3)
            success("قضيتما الليل في الحساب: كم لؤلؤة بشراع، وكم شراعًا بسفينة. في الصباح صارت تساوم كتاجر قديم.",
                "You spend the night on sums — so many pearls to a sail, so many sails to a ship. By morning she haggles like an old hand.") {
                actorSkill(Skill.TRADE, 1); actorMorale(5)
            }
            failure("اختلطت الأرقام حتى نامت شمّا على الدفتر، وصحت وعلى خدّها أثر خانة العشرات.",
                "The figures tangle until Shamma falls asleep on the ledger and wakes with the tens column printed on her cheek.") {
                morale(3)
            }
        }
        choice("السفن للبحر، ونحن في البرّ", "Ships are for the sea; we're on land") {
            outcome("أغلقت شمّا الصندوق بهدوء. لم تقل شيئًا، لكن النجوم تلك الليلة بدت أبعد.",
                "Shamma closes the box quietly. She says nothing, but the stars seem farther away that night.") {
                actorMorale(-10)
            }
        }
    },
    event("shamma_story_2", Trigger.CREW) {
        crew = "shamma"
        art = "coast"
        title("سنبوك للبيع", "A Dhow for Sale")
        text("جاء ساعٍ من الساحل برسالة من أبي {actor}: سنبوك قديم متين معروض للبيع بثمن زهيد، وصاحبه مستعجل. قرأت شمّا الرسالة ويدها على صدرها كأنها تمسك حبل شراع في الريح. «لو فاتتني هذي، ما أدري متى تجي غيرها». ثم نظرت إلى الطريق أمامكم، وإلى الإبل، وإليك.",
            "A runner from the coast brings word from {actor}'s father: a sturdy old sambuk is up for sale, cheap, and the owner is in a hurry. Shamma reads the letter with a hand pressed to her chest, as if gripping a sheet in the wind. 'If this one slips away, who knows when another comes.' Then she looks at the road ahead, at the camels, and at you.")
        choice("حصّة الشريك", "A partner's share") {
            requires(flag("shamma_investor"))
            outcome("اشترى أبوها السنبوك باسمها واسمك، وأرسل لك أول حصة: لآلئ من رحلته الأولى. أما شمّا فقالت: «السفينة تنتظر. أكمّل الموسم معكم أول».",
                "Her father buys the sambuk in both your names and sends your first share: pearls from its maiden voyage. Shamma herself says: 'The ship can wait. I'll finish the season with you first.'") {
                good("pearls", 3); rep("coast_guild", 5); actorMorale(10)
            }
        }
        choice("نشتري لها السفينة", "Buy her the ship outright") {
            requires(gold(150))
            outcome("ضحكت شمّا وبكت معًا، ثم ودّعتكم ومضت إلى الساحل. بعد أيام سمعتم أن سنبوكًا جديدًا يحمل اسم قافلتكم على مقدّمته.",
                "Shamma laughs and cries at once, then sets off for the coast. Days later word arrives of a new sambuk with your caravan's name painted on its prow.") {
                gold(-150); actorLeaves(); rep("coast_guild", 10); renown(5)
            }
        }
        choice("تبقى معنا الآن", "Ask her to stay for now") {
            outcome("بقيت شمّا، وفي الليالي التالية رسمت لكم الدروب كما تُرسم الشعاب، بدقّة من يخاف على سفينة.",
                "Shamma stays. In the nights that follow she charts your roads the way sailors chart reefs, with the care of someone who can't afford to lose a ship.") {
                actorMorale(-8); reveal(3)
            }
        }
    },

    // ================================================================ Raja the Cook
    event("raja_story_1", Trigger.CREW) {
        crew = "raja"
        art = "camp"
        title("الخلطة الناقصة", "The Missing Blend")
        text("منذ أيام والطعام بلا طعم، والرجال يتهامسون. اعترف {actor} أخيرًا وهو يحرّك القدر بحزن: خلطة البهارات التي ورثها عن أمه نفدت، ولم يبقَ منها إلا رائحتها في العلبة. «أبي هيل ولومي وشويّة فلفل، أو خلّني أدوّر أعشاب الوادي. بدون الخلطة أنا طبّاخ مثل أي طبّاخ».",
            "For days now the food has tasted of nothing, and the crew have started to mutter. At last {actor} confesses, stirring the pot like a mourner: the spice blend he inherited from his mother has run out, and only its smell lingers in the tin. 'Give me cardamom, dried lime, a little pepper — or let me forage for wild herbs. Without that blend I'm just a cook like any other.'")
        choice("نعطيه من بهارات الحمولة", "Give him spices from the cargo") {
            requires(hasCategory(GoodCategory.SPICE, 2))
            outcome("فاحت رائحة القدر حتى آخر القافلة، وعاد الرجال يتزاحمون على الصحون. ابتسم رجا: «هذي هي، ريحة مطبخ أمي».",
                "The smell drifts to the back of the caravan and the crew elbow each other for seconds. Raja beams: 'That's the one — that's my mother's kitchen.'") {
                goodCat(GoodCategory.SPICE, -2); morale(8); actorMorale(10); flag("raja_blend")
            }
        }
        choice("يبحث عن أعشاب برّية", "Let him forage for herbs") {
            check(Skill.PROVISION, 3)
            success("عاد رجا عند الغروب بحزمة أعشاب برّية وابتسامة بعرضها. اكتملت الخلطة، وزاد عليها لمسة من عنده.",
                "Raja returns at sunset with an armful of wild herbs and a grin to match. The blend is whole again — with a little twist of his own.") {
                food(5); morale(5); actorMorale(8); flag("raja_blend")
            }
            failure("عاد رجا بأشواك في ثوبه وعشبة مُرّة أفسدت عشاء الليلة. ضحك الجميع إلا هو.",
                "Raja comes back with burrs in his robe and a bitter weed that ruins the evening meal. Everyone laughs except him.") {
                food(-3); actorMorale(-5)
            }
        }
        choice("الجوع أطيب بهار", "Hunger is the best spice") {
            outcome("هزّ رجا رأسه وعاد إلى قدره. بقي الطعام بلا طعم، وبقي الهمس.",
                "Raja shakes his head and returns to his pot. The food stays bland, and so does the mood.") {
                morale(-4); actorMorale(-6)
            }
        }
    },
    event("raja_story_2", Trigger.CREW) {
        crew = "raja"
        art = "camp"
        title("عرس بلا طبّاخ", "A Wedding Without a Cook")
        text("صادفتم مضارب أهلها في فرح، والقدور الكبيرة مصفوفة تنتظر من يوقد تحتها: عرس ابن الشيخ بعد يومين، وطبّاخهم مريض. شمّوا قدر {actor} قبل أن يروه، فجاء كبيرهم يرجوكم: «أعيرونا طبّاخكم يومًا واحدًا، ولكم الإكرام». فرك رجا يديه وقد احمرّت أذناه؛ هذا أكبر عشاء في حياته، وأخطره.",
            "You come upon a camp in a festive mood, its great cooking pots lined up with nobody to light a fire under them: the shaykh's son marries in two days and their cook has fallen ill. They caught the scent of {actor}'s pot before they ever saw him, and now their elder comes begging: 'Lend us your cook for one day, and our hospitality is yours.' Raja rubs his hands, ears turning red. The biggest dinner of his life — and the scariest.")
        choice("بخلطة أمه", "With his mother's blend") {
            requires(flag("raja_blend"))
            outcome("أكل الضيوف حتى عجزوا عن القيام، وطلب الشيخ نفسه الوصفة فرفض رجا بأدب. أهدوه قدورًا من نحاس، وعاد بثقة لم تكن فيه من قبل.",
                "The guests eat until they can barely stand, and the shaykh himself asks for the recipe — which Raja politely refuses. They gift him a set of copper pots, and he comes back with a confidence he never had before.") {
                days(1); gold(50); item("copper_cookpots"); rep("sand_tribes", 4); actorSkill(Skill.PROVISION, 1)
            }
        }
        choice("يطبخ بما تيسّر", "He cooks with what's at hand") {
            check(Skill.PROVISION, 3)
            success("خرج الرز ذهبيًا واللحم يذوب ذوبًا. دفع الشيخ أجرًا سخيًا، وأعلن أن قافلتكم صديقة للقبيلة.",
                "The rice comes out golden and the meat falls off the bone. The shaykh pays handsomely and declares your caravan a friend of the tribe.") {
                days(1); gold(60); rep("sand_tribes", 4); actorMorale(10)
            }
            failure("كان الرز نيّئًا قليلًا في وسطه، لكن المضيفين كرماء. أعطوه أجرًا رمزيًا وكلامًا طيبًا كثيرًا.",
                "The rice is a little crunchy in the middle, but the hosts are gracious. They pay him a token fee and a great many kind words.") {
                days(1); gold(20); actorMorale(-5)
            }
        }
        choice("عندنا طريق ننتظره", "We have a road to keep") {
            outcome("اعتذرتم بلطف. ظلّ رجا يلتفت إلى دخان المضارب حتى غاب عن الأنظار.",
                "You decline politely. Raja keeps looking back at the camp's cooking smoke until it's out of sight.") {
                actorMorale(-8)
            }
        }
    },

    // ================================================================ Nouf the Poet
    event("nouf_story_1", Trigger.CREW) {
        crew = "nouf"
        art = "night"
        title("بيت ناقص", "A Line Short")
        text("أنشدت {actor} في السمر قصيدة عن الإبل والقمر، فصفّق الرجال حتى تعبت أيديهم. لكنها جلست بعدها وحدها تعدّ على أصابعها. «في السوق الكبير مساجلة شعرية كل موسم، وأبي أدخلها. بس شاعر قال لي مرة إن قوافيّ تعرج مثل جمل أعرج». مزّقت ورقة، وكتبت أخرى، ثم مزّقتها.",
            "At the fire {actor} recites a poem about camels and the moon, and the crew applaud until their hands ache. Afterwards she sits alone, counting syllables on her fingers. 'At the great market there's a poetry contest every season, and I mean to enter. But a poet once told me my rhymes limp like a lame camel.' She tears up a page, writes another, and tears that up too.")
        choice("نشتري لها ديوانًا قديمًا", "Buy her a diwan of the old poets") {
            requires(gold(40))
            outcome("اشتريتم من بائع متجوّل ديوانًا قديمًا. قرأته نوف في ليلتين، وفي الثالثة صارت تُصلح أبيات غيرها.",
                "You buy a battered diwan from a passing peddler. Nouf devours it in two nights, and by the third she is correcting other people's verses.") {
                gold(-40); item("poetry_diwan"); actorMorale(10); flag("nouf_ready")
            }
        }
        choice("يقول السامعون رأيهم بصدق", "Let the crew critique her honestly") {
            check(Skill.LORE, 3)
            success("قال كل واحد رأيه بأدب، فوجدت نوف البيت الناقص في كلام أبسطهم. صارت القصيدة تمشي كناقة أصيلة.",
                "Each gives an honest, gentle opinion, and Nouf finds her missing line in the plainest remark of all. Now the poem walks like a thoroughbred camel.") {
                morale(5); actorMorale(8); flag("nouf_ready")
            }
            failure("تحمّس الرجال في النقد أكثر مما ينبغي. لم تكلّم نوف أحدًا حتى الظهر.",
                "The crew get rather too enthusiastic with their critiques. Nouf speaks to no one until noon.") {
                actorMorale(-8)
            }
        }
        choice("الشعر لا يملأ القِرَب", "Poetry won't fill the waterskins") {
            outcome("ابتسمت نوف ابتسامة صغيرة، وكتبت في دفترها بيتًا عن قائد قافلة لا أذن له للشعر.",
                "Nouf gives a small smile and writes a couplet in her notebook about a caravan leader with no ear for poetry.") {
                actorMorale(-10)
            }
        }
    },
    event("nouf_story_2", Trigger.CREW) {
        crew = "nouf"
        art = "market"
        title("المساجلة", "The Poetry Contest")
        text("جاء خبر مع العابرين: مساجلة شعرية في بلدة قريبة يتبارى فيها المسافرون، وجائزتها صرّة دنانير ومجلس عند كبار الكتبة. وقفت {actor} أمامك وقد شدّت شالها كأنها تستعد لعاصفة. «يومين بس. وإذا خسرت، أوعدك ما أقول بيت شعر لين نوصل». وفي عينيها أنها ستقول.",
            "Word comes with passing travellers: a poetry contest in a nearby town, open to wayfarers, with a purse of dinars and a seat among the great scribes for the winner. {actor} stands before you, shawl pulled tight as if bracing for a storm. 'Just two days. And if I lose, I promise not to recite a single verse until we arrive.' Her eyes say otherwise.")
        choice("تنشد قصيدتها الجديدة", "She recites her new ode") {
            requires(flag("nouf_ready"))
            outcome("انتهت القصيدة فساد صمت طويل، ثم ضجّ المجلس بالتصفيق. حتى الشاعر الذي سخر منها قام يصافحها.",
                "When the ode ends there's a long silence, then the hall erupts. Even the poet who once mocked her rises to shake her hand.") {
                days(2); gold(100); rep("scribes", 6); actorSkill(Skill.LORE, 1)
            }
        }
        choice("تدخل بما عندها", "She enters with what she has") {
            check(Skill.LORE, 4)
            success("فازت نوف بفارق بيت واحد، بيت ارتجلته على المنصّة. عادت بالجائزة وبوجه لا يتّسع للفرح.",
                "Nouf wins by a single verse — one she improvised on the spot. She returns with the purse and a smile too big for her face.") {
                days(2); gold(70); rep("scribes", 4); actorMorale(10)
            }
            failure("جاءت ثالثة بعد رجل قوافيه تقرقع كقدور النحاس. عادت صامتة، لكنها بدأت قصيدة جديدة في الطريق.",
                "She places third, behind a man whose rhymes clank like copper pots. She comes back silent, though she starts a new poem on the way.") {
                days(2); actorMorale(-6)
            }
        }
        choice("الطريق لا ينتظر", "The road won't wait") {
            outcome("أومأت نوف ولم تجادل. لكنها أنشدت قصيدتها تلك الليلة للنجوم وحدها، بصوت خافت.",
                "Nouf nods and doesn't argue. That night she recites her poem to the stars alone, very quietly.") {
                actorMorale(-12)
            }
        }
    },

    // ================================================================ Saqr the Hunter
    event("saqr_story_1", Trigger.CREW) {
        crew = "saqr"
        art = "camp"
        title("القفاز الفارغ", "The Empty Glove")
        text("يلبس {actor} على يده اليسرى قفاز صقّارة، لكن لا طير يقف عليه. حدّثكم الليلة عن «حُرّة»، شاهينه التي طارت خلف حبارى في يوم عجاج ولم تعد. ثم أشار إلى آثار على الأرض: «حبارى، قريبة. أقدر أصيدها بالقوس، أو أقعد أصنع تلواحًا ليوم ألقى فيه طيرًا يستاهله».",
            "{actor} wears a falconer's glove on his left hand, though no bird ever perches on it. Tonight he tells you about Hurra, the peregrine who chased a bustard into a sandstorm and never came back. Then he points to tracks in the dust: 'Bustard. Close by. I could take it with the bow — or sit and make a proper lure, for the day I find a bird worthy of it.'")
        choice("يخرج للصيد", "Let him hunt") {
            check(Skill.COMBAT, 3)
            success("عاد صقر بحباريين وابتسامة نادرة. أكل الجميع لحمًا طريًا لأول مرة منذ أسابيع.",
                "Saqr returns with two bustards and a rare smile. For the first time in weeks, everyone eats fresh meat.") {
                food(8); morale(5); actorMorale(5)
            }
            failure("انزلقت قدمه في جحر ضبّ، فعاد يعرج ويداه فارغتان.",
                "His foot finds a lizard burrow and he limps back empty-handed.") {
                actorHealth(-10); actorMorale(-4)
            }
        }
        choice("يصنع التلواح", "Let him make the lure") {
            outcome("قضى صقر الليل يخيط جناحي حبارى قديمين على قطعة جلد، ويحكي عن حُرّة حتى نام الجميع مبتسمين.",
                "Saqr spends the night stitching a pair of old bustard wings onto leather, talking about Hurra until everyone drifts off smiling.") {
                morale(3); actorMorale(8); flag("saqr_lure")
            }
        }
        choice("لا وقت للطيور", "No time for birds") {
            outcome("خلع صقر القفاز ودسّه في خرجه. بدا لأول مرة رجلًا ينقصه شيء.",
                "Saqr pulls off the glove and stuffs it in his saddlebag. For the first time, he looks like a man missing something.") {
                actorMorale(-6)
            }
        }
    },
    event("saqr_story_2", Trigger.CREW) {
        crew = "saqr"
        art = "camp"
        title("حُرّة", "Hurra")
        text("مرّت بكم جماعة صقّارين عائدة من المقناص، وعلى يد كبيرهم شاهين في رجلها حلقة نحاس. تجمّد {actor} في مكانه: «هذي حُرّة. وهذي حلقتي». ضحك الصقّار وقال إنه وجدها تائهة قبل موسمين، وإنها صارت له. التفت صقر إليك، وفي عينيه رجاء لا يقوله لسانه.",
            "A party of falconers passes on their way back from the hunt, and on their leader's fist sits a peregrine with a copper ring on its leg. {actor} freezes. 'That's Hurra. That's my ring.' The falconer laughs: he found her lost two seasons ago, and she's his now. Saqr turns to you, his eyes asking what his mouth won't.")
        choice("يناديها بالتلواح", "Call her with the lure") {
            requires(flag("saqr_lure"))
            outcome("لوّح صقر بالتلواح وصفّر صفرته القديمة. رفعت حُرّة رأسها، ثم طارت إليه وحطّت على قفازه. سلّمه الصقّار سيورها بنفسه: «الطير اختار».",
                "Saqr swings the lure and whistles his old whistle. Hurra lifts her head, then flies straight to his glove. The falconer hands over the jesses himself: 'The bird has chosen.'") {
                item("falcon"); actorMorale(20); rep("sand_tribes", 4)
            }
        }
        choice("نشتريها منه", "Buy her back") {
            requires(gold(100))
            outcome("ساوم الصقّار طويلًا ثم قبض الدنانير. لم يتكلم صقر، لكنه قضى الليل كله يمسح ريش حُرّة.",
                "The falconer haggles long and hard before taking the coins. Saqr says nothing, but spends the whole night smoothing Hurra's feathers.") {
                gold(-100); item("falcon"); actorMorale(15)
            }
        }
        choice("يثبت أنها له", "Let him prove she's his") {
            check(Skill.LORE, 3)
            success("وصف صقر علامة في ريش ذيلها لا يعرفها إلا مربّيها. ردّ الصقّار الطير معتذرًا، وأهداكم خبرًا عن دروب المقناص.",
                "Saqr describes a mark on her tail feathers only her trainer could know. The falconer returns the bird with an apology and a tip about the hunting grounds.") {
                item("falcon"); actorMorale(15); reveal(1)
            }
            failure("لم يقتنع الصقّار، وغضب رجاله. افترقتم على كلام خشن، وصقر يلتفت إلى السماء.",
                "The falconer is unconvinced and his men grow angry. You part on harsh words, Saqr looking back at the sky.") {
                rep("sand_tribes", -4); actorMorale(-10)
            }
        }
        choice("ندعها لصاحبها الجديد", "Let her go") {
            outcome("أومأ صقر للصقّار وقال: «أكرمها». ثم مشى أمام القافلة ولم يلتفت.",
                "Saqr nods to the falconer: 'Treat her well.' Then he walks ahead of the caravan and doesn't look back.") {
                actorMorale(-8); morale(-2)
            }
        }
    },

    // ================================================================ Hind the Herbalist
    event("hind_story_1", Trigger.CREW) {
        crew = "hind"
        art = "camp"
        title("دفتر الأعشاب", "The Herb Book")
        text("تحمل {actor} دفترًا منتفخًا بأوراق نباتات مجفّفة، تكتب تحت كل ورقة: أين نبتت، ومتى، ولأي وجع. اليوم رأت على حافة صخرة عالية زهرة صفراء لم ترها إلا في رسومات جدّتها. «إن صدق ظنّي، هذي تكسر الحمّى. أطلع لها؟ لا تخاف، ما راح أطيح». وبدأت تشمّر عن ساعديها قبل أن تسمع جوابك.",
            "{actor} carries a notebook swollen with pressed plants, and under each one she writes where it grew, when, and for which ache. Today, on the lip of a high rock, she spots a yellow flower she has only ever seen in her grandmother's drawings. 'If I'm right, that breaks fevers. Shall I climb for it? Don't worry, I won't fall.' She is rolling up her sleeves before you can answer.")
        choice("تتسلّق", "Let her climb") {
            check(Skill.NAVIGATION, 3)
            success("نزلت هند بالزهرة وبحفنة أعشاب أخرى، ورسمتها في دفترها بيد ترتجف من الفرح.",
                "Hind comes down with the flower and a handful of other herbs, and sketches them in her book with a hand shaking from joy.") {
                good("herbs", 3); actorMorale(10); flag("hind_book")
            }
            failure("انزلقت في منتصف الطريق والتوى كاحلها. أما الزهرة فبقيت فوق، كأنها تضحك.",
                "She slips halfway up and twists her ankle. The flower stays exactly where it was, looking smug.") {
                injure(3); actorMorale(-5)
            }
        }
        choice("يصعد معها أحد الرجال", "Send someone up with her") {
            requires(crewAtLeast(3))
            outcome("صعدا معًا حتى المغيب، وهي تسمّي له كل نبتة يتمسّك بها. عادا بالزهرة، وصار عند القافلة مداوٍ ثانٍ... تقريبًا.",
                "They climb together until sunset while she names every plant he grabs for a handhold. They return with the flower, and the caravan has a second healer. Almost.") {
                days(1); good("herbs", 2); morale(3); flag("hind_book")
            }
        }
        choice("لا داعي للمجازفة", "Not worth the risk") {
            outcome("تنهّدت هند وكتبت في دفترها: «زهرة صفراء. صخرة عالية. قائد قافلة حذر زيادة».",
                "Hind sighs and writes in her book: 'Yellow flower. High rock. Overcautious caravan leader.'") {
                actorMorale(-6)
            }
        }
    },
    event("hind_story_2", Trigger.CREW) {
        crew = "hind"
        art = "road"
        title("حمّى على الطريق", "Fever by the Road")
        text("على جانب الدرب خيمة رعاة صغيرة، وأمّ تهزّ طفلًا محمومًا وتنظر إلى القافلة نظرة من ضاقت به الحيلة. نزلت {actor} عن راحلتها قبل أن يأمرها أحد، ووضعت كفّها على جبين الطفل. «أقدر أساعده، بس أبي وقت وماء». ثم رفعت عينيها إليك وانتظرت.",
            "At the roadside stands a small herders' tent, and a mother rocking a feverish child looks up at the caravan with the face of someone out of options. {actor} is off her mount before anyone gives an order, a palm already on the child's forehead. 'I can help him, but I need time and water.' Then she looks up at you, and waits.")
        choice("وصفة الزهرة الصفراء", "The yellow-flower remedy") {
            requires(flag("hind_book"))
            outcome("غلت هند الزهرة كما كتبت في دفترها، فانكسرت الحمّى قبل المغرب. أصرّ الرعاة على إهدائكم شاتين، وكتبت هند تحت الزهرة: «صدق ظنّي».",
                "Hind brews the flower exactly as her notes say, and the fever breaks before sunset. The herders insist on giving you two sheep, and under the pressed flower Hind writes: 'I was right.'") {
                water(-3); good("sheep", 2); rep("sand_tribes", 5); actorSkill(Skill.MEDICINE, 1)
            }
        }
        choice("نخيّم حتى يتعافى", "Camp until he recovers") {
            check(Skill.MEDICINE, 3)
            success("سهرت هند الليل كله بالكمّادات والأعشاب، وفي الفجر طلب الطفل حليبًا. ودّعكم أهله بالدموع والشكر.",
                "Hind sits up all night with cool cloths and herbs, and at dawn the boy asks for milk. His family see you off in grateful tears.") {
                days(1); water(-5); rep("sand_tribes", 4); morale(5)
            }
            failure("تحسّن الطفل ببطء، وكلّفكم ذلك يومًا وماءً كثيرًا. لكن أمه قبّلت رأس هند حين رحلتم.",
                "The boy improves, but slowly, and it costs you a day and a good deal of water. Still, his mother kisses Hind's forehead as you leave.") {
                days(1); water(-8); morale(2)
            }
        }
        choice("نترك لهم قربة ونمضي", "Leave them a waterskin and go") {
            outcome("تركتم القربة وشيئًا من التمر. ركبت هند صامتة، وكتبت في دفترها شيئًا لم تُرِه لأحد.",
                "You leave a waterskin and some dates. Hind rides on in silence and writes something in her notebook she shows to no one.") {
                water(-4); actorMorale(-10)
            }
        }
    },

    // ================================================================ Faris the Spearman
    event("faris_story_1", Trigger.CREW) {
        crew = "faris"
        art = "road"
        title("حماس زائد", "Too Eager by Half")
        text("للمرة الثالثة هذا الأسبوع ينطلق {actor} برمحه نحو زوبعة غبار ظنّها غزاة. عاد يلهث ويضحك، والإبل مذعورة، والرجال يتبادلون النظرات. حين سألته عن سرّ هذه العجلة طأطأ رأسه: «أبوي يقول إني ما أصلح إلا للغنم. أبي أرجع له فارس، مو راعي».",
            "For the third time this week {actor} charges off, spear levelled, at a dust devil he took for raiders. He comes back panting and laughing, the camels in a panic and the crew exchanging looks. When you ask what the hurry is, he hangs his head: 'My father says I'm only fit to herd goats. I want to go home a horseman, not a shepherd.'")
        choice("ندرّبه عند الفجر", "Drill him at dawn") {
            check(Skill.COMBAT, 3)
            success("تدرّب فارس كل فجر حتى صارت ضرباته موزونة وصارت عيناه تفرّقان الغبار من الغزاة.",
                "Faris drills every dawn until his strokes are measured and his eyes can tell dust from raiders.") {
                actorSkill(Skill.COMBAT, 1); actorMorale(5)
            }
            failure("تلقّى ضربة عصا على أذنه في اليوم الأول، فتورّمت حتى صار يسمع بأذن واحدة.",
                "On the first morning he takes a staff to the ear, which swells until he's hearing out of one side only.") {
                injure(2); actorMorale(-3)
            }
        }
        choice("يتقدّم القافلة مستطلعًا", "Send him scouting ahead") {
            check(Skill.NAVIGATION, 2)
            success("عاد فارس بوصف دقيق لما وراء الأفق، فخورًا كأنه فتح بلدًا.",
                "Faris returns with a precise account of what lies over the horizon, as proud as if he'd conquered a kingdom.") {
                reveal(2); actorMorale(8)
            }
            failure("تاه فارس حتى المساء، وخرجت القافلة كلها تبحث عنه.",
                "Faris gets lost until evening, and the whole caravan has to turn out to find him.") {
                days(1); actorMorale(-5)
            }
        }
        choice("اكتب لأبيك", "Tell him to write to his father") {
            outcome("تردّد فارس طويلًا ثم اعترف: خرج من بيته بلا إذن، وأهله يظنونه عند خاله. كتب رسالة قصيرة، ونام تلك الليلة نومًا هادئًا.",
                "Faris hesitates for a long time, then confesses: he left home without permission, and his family think he's at his uncle's. He writes a short letter, and sleeps soundly for the first time in weeks.") {
                actorMorale(5); flag("faris_wrote")
            }
        }
    },
    event("faris_story_2", Trigger.CREW) {
        crew = "faris"
        art = "road"
        title("رسول الأب", "The Father's Messenger")
        text("وصل فارس غريب، أكبر سنًّا وأشدّ ملامح، يقود حصانًا أشهب. ترجّل أمام {actor} وقال: «أبوك يقول: إن كنت رجّالًا فارجع، وإن كنت خيّالًا فهذا حصانك». وقف فارس مذهولًا بين الحصان والقافلة، ينظر إلى الرسول ثم إليك، كأنه يسأل أيّ الطريقين هو الطريق.",
            "A stranger rides up, older and stern-faced, leading a grey horse. He dismounts before {actor} and says: 'Your father says: if you're a man, come home — and if you're a horseman, this is your horse.' Faris stands stunned between the horse and the caravan, looking from the messenger to you as if asking which road is the road.")
        choice("نكتب لأبيه معًا", "Write back to his father together") {
            requires(flag("faris_wrote"))
            outcome("كتبتم للأب عن شجاعة ابنه وحسن صحبته. ابتسم الرسول: «كان يتمنى يسمع هذا». بقي فارس، وبقي الحصان.",
                "Together you write to the father of his son's courage and good company. The messenger smiles: 'He was hoping to hear that.' Faris stays — and so does the horse.") {
                good("horses", 1); actorMorale(15); rep("sand_tribes", 3)
            }
        }
        choice("يعود إلى أهله", "Send him home") {
            outcome("عانق فارس كل واحد منكم، ثم ركب الحصان الأشهب وانطلق. أرسل أبوه مع الرسول صرّة شكر.",
                "Faris hugs every one of you, then mounts the grey and rides off. His father sends a purse of thanks with the messenger.") {
                actorLeaves(); gold(60); morale(3)
            }
        }
        choice("يختار بنفسه", "Let him choose") {
            outcome("اختار فارس القافلة، لكنه ردّ الحصان مع الرسول: «لمّا أستاهله، أرجع آخذه». ظلّ متجهّمًا أيامًا، وعازمًا أكثر من أي وقت مضى.",
                "Faris chooses the caravan, but sends the horse back: 'When I've earned it, I'll come and fetch it.' He's sullen for days — and more determined than ever.") {
                actorMorale(-6); actorSkill(Skill.COMBAT, 1)
            }
        }
    },

    // ================================================================ Moza the Cook
    event("moza_story_1", Trigger.CREW) {
        crew = "moza"
        art = "camp"
        title("السطر الأخير", "The Last Line in the Ledger")
        text("فتحت {actor} دفترها الصغير على الصفحة الأخيرة، وأشارت إلى سطر واحد لم يُشطب: «تاجر بهارات. طبخت عرس بنته قبل عشر سنين، وراح بدون ما يدفع». ثم أغلقت الدفتر بقوة. «سمعت إنه يتاجر على هذا الدرب نفسه. مو عشان الفلوس... بس هالسطر قاهرني».",
            "{actor} opens her little ledger to the last page and points to a single line that has never been crossed out: 'Spice merchant. I cooked his daughter's wedding ten years ago, and he left without paying.' She snaps the book shut. 'I hear he trades on this very road. It's not about the money... it's that one line. It eats at me.'")
        choice("نشتري منها الدين", "Buy the debt from her") {
            requires(gold(40))
            outcome("ضحكت موزة حتى دمعت عيناها، ثم شطبت السطر وكتبت تحته اسمك: «الدين الحين لك، وبالتوفيق معه».",
                "Moza laughs until she cries, then crosses out the line and writes your name beneath it: 'The debt's yours now. Good luck with him.'") {
                gold(-40); actorMorale(12); flag("moza_bought")
            }
        }
        choice("نسأل عنه في الطريق", "Ask after him along the way") {
            check(Skill.LORE, 3)
            success("عرفتم من العابرين أين يخيّم الرجل عادة، ومتى يمرّ. دوّنت موزة كل شيء بحروف صغيرة دقيقة.",
                "Passing travellers tell you where the man usually camps and when he comes through. Moza writes it all down in tiny, precise letters.") {
                actorMorale(8); flag("moza_trail")
            }
            failure("تناقضت الأخبار حتى قرّرت موزة أن للرجل عشرة توائم على الأقل.",
                "The reports contradict each other so badly that Moza decides the man must have at least ten twins.") {
                actorMorale(-3)
            }
        }
        choice("سامحيه يا موزة", "Let it go, Moza") {
            outcome("زمّت موزة شفتيها، ثم طبخت تلك الليلة ما سمّته «مرق المسامحة». لم يبقَ منه قطرة.",
                "Moza purses her lips, then cooks what she calls 'forgiveness stew' that night. Not a drop is left.") {
                morale(4); actorMorale(-4)
            }
        }
    },
    event("moza_story_2", Trigger.CREW) {
        crew = "moza"
        art = "camp"
        title("ضيف على النار", "A Guest at the Fire")
        text("طلب عابر الضيافة عند ناركم: رجل ممتلئ بعمامة مطرّزة وخُرج تفوح منه رائحة القرفة. جلس يمدح القهوة ويشكو قلّة الأمانة في الأسواق. لم يعرف {actor}، لكنها عرفته من أول كلمة. وضعت المغرفة ببطء شديد، وفتحت دفترها على الصفحة الأخيرة، ونظرت إليك نظرة طويلة فيها ألف معنى.",
            "A traveller asks for hospitality at your fire: a well-fed man in an embroidered turban, with saddlebags that reek of cinnamon. He settles in, praising the coffee and lamenting how little honesty is left in the markets. He doesn't recognise {actor}, but she knows him from his very first word. She sets down her ladle very slowly, opens her ledger to the last page, and gives you a long look that says a thousand things.")
        choice("نطالب بديننا", "Collect the debt — it's ours now") {
            requires(flag("moza_bought"))
            outcome("تلعثم التاجر حين رأى اسمه في الدفتر، ودفع ما عليه بهارات من خُرجه. شطبت موزة السطر أخيرًا، بحبر أحمر.",
                "The merchant stammers when he sees his name in the ledger, and pays up in spices from his saddlebags. Moza finally crosses out the line — in red ink.") {
                good("cardamom", 5); good("cinnamon", 3); actorMorale(10)
            }
        }
        choice("كنّا ننتظرك", "We were expecting you") {
            requires(flag("moza_trail"))
            outcome("عدّدت له موزة كل مكان خيّم فيه هذا الموسم، فأدرك أن لا مهرب. دفع الدين ذهبًا، وزاد عليه اعتذارًا.",
                "Moza recites every place he has camped this season, and he realises there's no escape. He pays in gold, with an apology on top.") {
                gold(60); actorMorale(12)
            }
        }
        choice("تواجهه موزة", "Let Moza confront him") {
            check(Skill.TRADE, 3)
            success("لم ترفع موزة صوتها، لكنها أخجلته حتى دفع فلفلًا وذهبًا، ووعد أن يرسل بنته لتتعلّم الطبخ على يدها.",
                "Moza never raises her voice, but she shames him so thoroughly that he pays in pepper and coin, and promises to send his daughter to learn cooking from her.") {
                good("pepper", 4); gold(20); actorMorale(10)
            }
            failure("أنكر الرجل كل شيء، ثم تسلّل قبل الفجر ومعه كيس من رزّكم.",
                "The man denies everything, then slips away before dawn — with a sack of your rice.") {
                food(-6); actorMorale(-8)
            }
        }
        choice("نكرمه ولا نقول شيئًا", "Feed him and say nothing") {
            outcome("قدّمت له موزة أطيب ما عندها. في الصباح وجدتم تحت صحنه صرّة صغيرة وورقة: «عرفتك من أول لقمة. سامحيني». وفي الورقة خبر عن أسعار البهارات.",
                "Moza serves him her very best. In the morning you find a small purse under his plate and a note: 'I knew you by the first bite. Forgive me.' The note also carries a tip about spice prices.") {
                food(-3); gold(15); rumor(GoodCategory.SPICE, true); actorMorale(5)
            }
        }
    },

    // ================================================================ Hilal the Guide
    event("hilal_story_1", Trigger.CREW) {
        crew = "hilal"
        art = "road"
        title("الطريق المختصر", "The Shortcut")
        text("منذ الصباح و{actor} يقفز حول القافلة: «أعرف مختصر! نقطع من هناك ونوفّر نص يوم، أكيد مية بالمية!» الكبار يبتسمون بصبر، فقد قال الشيء نفسه عن ثلاثة مختصرات قبل هذا. لكن عينيه تلمعان بثقة لا تنكسر، وقد رسم بعصاه على الأرض خريطة لا يفهمها أحد غيره.",
            "Since dawn {actor} has been bouncing around the caravan: 'I know a shortcut! Cut across over there and we save half a day — guaranteed!' The older hands smile patiently; he said the same of three shortcuts already. But his eyes shine with unbreakable confidence, and with a stick he has scratched a map in the dirt that only he can read.")
        choice("نثق به", "Trust him") {
            check(Skill.NAVIGATION, 3)
            success("كان محقًّا هذه المرة! بلغتم معالم لم تروها من قبل، ومشى هلال أمام القافلة كالطاووس.",
                "He's right — this time! You reach landmarks you'd never seen, and Hilal struts at the head of the caravan like a peacock.") {
                reveal(3); actorMorale(10)
            }
            failure("انتهى المختصر عند جرف لا تنزله ناقة. عدتم أدراجكم، وهلال لا ينطق بكلمة.",
                "The shortcut ends at a drop no camel will descend. You retrace your steps, Hilal not saying a word.") {
                days(1); water(-4); actorMorale(-5); flag("hilal_humbled")
            }
        }
        choice("نعلّمه القياس بالكمال", "Teach him to sight stars with the kamal") {
            requires(item("kamal"))
            outcome("أريته كيف يقيس ارتفاع النجم بالخيط واللوح. سهر حتى الفجر يقيس كل نجمة في السماء، ثم نام والخيط في قبضته.",
                "You show him how to take a star's height with the cord and board. He stays up till dawn measuring every star in the sky, and falls asleep with the cord in his fist.") {
                actorSkill(Skill.NAVIGATION, 1); actorMorale(8)
            }
        }
        choice("نلزم الدرب المعروف", "Stick to the known road") {
            outcome("تنهّد هلال تنهيدة بحجم الصحراء، ثم مشى في آخر القافلة يركل الحصى.",
                "Hilal heaves a sigh as big as the desert and trails at the back, kicking pebbles.") {
                actorMorale(-5)
            }
        }
    },
    event("hilal_story_2", Trigger.CREW) {
        crew = "hilal"
        art = "night"
        title("خريطة هلال", "Hilal's Map")
        text("في ليلة صافية فرد {actor} أمامك جلدًا مرسومًا بالفحم: كل درب مشيتموه، وكل بئر، وكل نجمة هادية. «سوّيتها لك. يمكن فيها غلط... يمكن كثير». بعض المواضع مخطوطة بخط ثقيل، وعليها علامات صغيرة لا تعرف معناها بعد. وفي الزاوية جمل صغير يقسم هلال أنه يشبهك.",
            "On a clear night {actor} unrolls a hide before you, drawn in charcoal: every road you've walked, every well, every guiding star. 'I made it for you. There might be mistakes... maybe quite a few.' Some places are traced in heavy lines and marked with little symbols whose meaning you can't yet guess. In one corner there's a small camel he swears looks just like you.")
        choice("علامات الأخطاء", "The marks of his mistakes") {
            requires(flag("hilal_humbled"))
            outcome("شرح هلال: «كل علامة مكان غلطت فيه، عشان ما أغلط مرتين». كانت أصدق خريطة رأيتها في حياتك.",
                "Hilal explains: 'Every mark is a place I got it wrong — so I never get it wrong twice.' It's the most honest map you've ever seen.") {
                reveal(4); actorSkill(Skill.NAVIGATION, 1); actorMorale(10)
            }
        }
        choice("نصحّحها معه تحت النجوم", "Correct it with him under the stars") {
            check(Skill.NAVIGATION, 3)
            success("سهرتما حتى غابت الثريّا، تصحّحان دربًا بعد درب. في الصباح كانت الخريطة نافعة، والفتى أنفع.",
                "You stay up until the Pleiades set, fixing one road after another. By morning the map is useful — and the boy more so.") {
                reveal(3); actorSkill(Skill.NAVIGATION, 1)
            }
            failure("اختلفتما على موضع بئر حتى صار الخلاف شجارًا مهذّبًا، ثم نمتما. بقيت الخريطة على حالها.",
                "You disagree over the position of a well until it becomes a polite squabble, then you both fall asleep. The map stays as it was.") {
                reveal(1); actorMorale(-3)
            }
        }
        choice("نعلّقها في الخيمة", "Hang it in the tent") {
            outcome("علّقتم الخريطة في صدر الخيمة، وصار هلال يقف أمامها كل مساء كأنها لوحة في قصر.",
                "You hang the map in pride of place in the tent, and every evening Hilal stands before it as if it were a painting in a palace.") {
                reveal(2); actorMorale(12)
            }
        }
        choice("نبيعها لتاجر خرائط", "Sell it to a map dealer") {
            outcome("دفع تاجر عابر ثمنًا معقولًا. أخذ هلال حصته وابتسم ابتسامة لم تصل إلى عينيه.",
                "A passing dealer pays a fair price. Hilal takes his share with a smile that doesn't reach his eyes.") {
                gold(45); actorMorale(-10)
            }
        }
    },

    // ================================================================ Sheikha the Scribe
    event("sheikha_story_1", Trigger.CREW) {
        crew = "sheikha"
        art = "camp"
        title("دفتر الأسعار", "The Ledger of Prices")
        text("جلست {actor} أمامك ومعها دفتر سميك وقلم من قصب ونظرة من لا تقبل الرفض بسهولة. «أكتب كتاب أسعار الدروب: وش يرخص وين، ووش يغلى متى. أبي أسجّل صفقاتكم كلها، بالدينار والحبّة. بتصير قافلتكم في كتاب يقراه التجار مية سنة». ثم أضافت: «وإذا عندكم عقد، أقرأ لكم الخط الصغير ببلاش».",
            "{actor} sits down across from you with a thick ledger, a reed pen, and the look of someone who won't take no lightly. 'I'm writing a book of road prices: what's cheap where, what's dear when. I want to record your trades — every one, to the last dinar and grain. Your caravan will be in a book merchants read for a hundred years.' Then she adds: 'And if you have a contract, I'll read the small print for free.'")
        choice("نفتح لها حساباتنا", "Open our books to her") {
            outcome("سجّلت شيخة كل صفقة بخط دقيق، تتمتم أحيانًا «غلطة» وأحيانًا «حلوة». وفي أثناء ذلك كشفت لكم نمطًا في الأسعار لم تنتبهوا له.",
                "Sheikha records every deal in a precise hand, muttering 'mistake' here and 'nice one' there. Along the way she spots a price pattern you'd missed entirely.") {
                rumor(); actorMorale(10); flag("sheikha_ledger")
            }
        }
        choice("تقرأ عقدنا الحالي", "Have her read our current contract") {
            requires(hasContract())
            check(Skill.LORE, 2)
            success("وجدت شيخة بندًا منسيًا: مكافأة لمن يُبلغ عن أحوال الدروب. طالبتم بها مع أول ساعٍ عابر.",
                "Sheikha finds a forgotten clause: a bonus for reporting on road conditions. You claim it with the next passing courier.") {
                gold(40); actorMorale(5)
            }
            failure("قرأت العقد ثلاث مرات ولم تجد فيه إلا ما فيه. «عقد نظيف، مع الأسف».",
                "She reads it three times and finds nothing but what's written. 'A clean contract, unfortunately.'") {
                actorMorale(-2)
            }
        }
        choice("أسرار التجارة لا تُكتب", "Trade secrets stay unwritten") {
            outcome("أغلقت شيخة الدفتر بأدب جافّ، وكتبت عنكم في الهامش: «قافلة كتومة».",
                "Sheikha closes her ledger with dry courtesy and notes in the margin: 'A secretive caravan.'") {
                actorMorale(-6)
            }
        }
    },
    event("sheikha_story_2", Trigger.CREW) {
        crew = "sheikha"
        art = "market"
        title("من يشتري الكتاب؟", "Who Buys the Book?")
        text("امتلأ دفتر {actor} حتى آخر صفحة، وسبقكم خبره إلى الأسواق. جاء رسول من الصرّافين يعرض مئة وخمسين دينارًا ثمنًا له «ليبقى في أيدٍ أمينة». وفي اليوم نفسه وصلت دعوة من نقابة الكتبة لتعرضه في مجلسهم. وضعت شيخة الدفتر في حجرها كما تضع الأم رضيعها، ونظرت إليك.",
            "{actor}'s ledger is full to the last page, and word of it has run ahead of you. A messenger from the money-changers offers a hundred and fifty dinars for it, 'to keep it in safe hands'. The same day, the scribes' guild invites her to present it at their council. Sheikha holds the book in her lap the way a mother holds a baby, and looks at you.")
        choice("تعرضه على الكتبة واسمنا فيه", "Present it to the scribes, caravan and all") {
            requires(flag("sheikha_ledger"))
            outcome("قرأت شيخة فصولًا منه في المجلس، واسم قافلتكم يتردّد بين الصفحات. صفّق الكتبة طويلًا، وصار اسمكم يُذكر في الأسواق.",
                "Sheikha reads chapters aloud at the council, your caravan's name recurring through the pages. The scribes applaud at length, and your name starts turning up in market talk.") {
                rep("scribes", 8); renown(3); actorSkill(Skill.LORE, 1)
            }
        }
        choice("تبيعه للصرّافين ونقتسم", "Sell it to the money-changers and split it") {
            outcome("قبضت شيخة الثمن ودفعت لكم نصيبًا، ثم قضت ليالي تعيد كتابته من ذاكرتها وهي تتنهّد.",
                "Sheikha takes the money and pays you a share, then spends night after night rewriting the book from memory, sighing.") {
                gold(75); rep("money_changers", 5); actorMorale(-8)
            }
        }
        choice("يبقى في القافلة ننتفع به", "Keep it in the caravan and use it") {
            outcome("صارت شيخة تقرأ لكم كل ليلة صفحة عن سوق قريب، حتى صارت الأسعار أوضح من النجوم.",
                "Each night Sheikha reads you a page about some nearby market, until prices are clearer than the stars.") {
                rumor(); reveal(1); actorMorale(3)
            }
        }
    },

    // ================================================================ Thamer the Drover
    event("thamer_story_1", Trigger.CREW) {
        crew = "thamer"
        art = "night"
        title("الناقة الشاردة", "The Runaway Camel")
        text("في منتصف ليلة بلا قمر فكّت إحدى النوق عقالها وانطلقت في الظلام، والإبل الباقية تتململ وترغي. قفز {actor} حافيًا قبل أن يستيقظ أحد: «أنا ألحقها! أعرف صوتها!» ووقف في ضوء النار صغيرًا عنيدًا، ينتظر إذنًا لا يحتاجه في رأيه، ويحتاجه في رأي الجميع.",
            "In the middle of a moonless night one of the she-camels slips her hobble and bolts into the dark, setting the rest of the herd grumbling. {actor} is up and barefoot before anyone else stirs: 'I'll catch her! I know her voice!' He stands in the firelight, small and stubborn, waiting for a permission he doesn't think he needs — and everyone else thinks he does.")
        choice("ينطلق وحده", "Let him go alone") {
            check(Skill.ANIMALS, 2)
            success("عاد ثامر مع الفجر يحدو، يقود الناقة الشاردة... وخلفها ناقة أخرى لا يعرف أحد من أين جاءت.",
                "Thamer returns at dawn, singing, leading the runaway — and behind her another camel no one can account for.") {
                camels(1); actorMorale(12); flag("thamer_brave")
            }
            failure("عاد ثامر بقدمين متقرّحتين ويدين فارغتين. وجدتم الناقة في الصباح، بعد أن ضاع نصف اليوم.",
                "Thamer comes back with blistered feet and empty hands. You find the camel in the morning, half a day lost.") {
                actorHealth(-8); days(1)
            }
        }
        choice("يرافقه حارس", "Send a guard with him") {
            requires(role(Role.GUARD))
            outcome("عادا بالناقة قبل الفجر. تذمّر ثامر أنهم لا يثقون به، لكنه تعلّم من الحارس في الطريق كيف يقرأ الأثر في الظلام.",
                "They're back with the camel before dawn. Thamer grumbles that nobody trusts him, but on the way he learned from the guard how to read tracks in the dark.") {
                actorSkill(Skill.ANIMALS, 1); actorMorale(-4)
            }
        }
        choice("نبحث عنها في الصباح", "Search for her in the morning") {
            outcome("نام ثامر غاضبًا. في الصباح وجدتم الناقة ترعى غير بعيد، وكأنها تسخر منكم جميعًا.",
                "Thamer sulks himself to sleep. In the morning you find the camel grazing not far off, looking as if she's laughing at all of you.") {
                actorMorale(-6)
            }
        }
    },
    event("thamer_story_2", Trigger.CREW) {
        crew = "thamer"
        art = "camp"
        title("سباق الهجن", "The Camel Race")
        text("في مضارب قريبة سباق هجن للفتيان، جائزته مئة دينار وسرج مطرّز. لم ينم {actor} تلك الليلة؛ ظلّ يمسح على أعناق الإبل ويحدو لها بصوت خافت. وفي الصباح وقف أمامك وقد شدّ عمامته كالفرسان: «أبي أسابق. وأبي أفوز. وإذا فزت، أشتري أول ناقة في قافلتي».",
            "At a nearby camp there's a camel race for youngsters, the prize a hundred dinars and an embroidered saddle. {actor} doesn't sleep that night; he strokes the camels' necks and sings to them softly. In the morning he stands before you, turban tied like a champion's: 'I want to race. And I want to win. And if I win, I'm buying the first camel of my own caravan.'")
        choice("يسابق على الناقة التي وجدها", "Race the camel he found") {
            requires(flag("thamer_brave"))
            check(Skill.ANIMALS, 2)
            success("انطلقت الناقة الغريبة كأنها تعرف المضمار، وحدا ثامر طوال السباق. فاز بفارق رقبة، وصار حديث المضارب.",
                "The mystery camel flies as if she knows the course, and Thamer sings the whole way. He wins by a neck and becomes the talk of the camp.") {
                gold(100); actorSkill(Skill.ANIMALS, 1); rep("cameleers", 5)
            }
            failure("جاء ثانيًا، وظلّ يبتسم أسبوعًا كاملًا كأنه فاز.",
                "He comes second — and grins for a whole week as if he'd won.") {
                gold(20); actorMorale(8)
            }
        }
        choice("يسابق على أسرع إبلنا", "Race on our fastest camel") {
            requires(gold(20))
            check(Skill.ANIMALS, 3)
            success("دفعتم رسم الدخول، وطار ثامر بناقتكم حتى خط النهاية. عاد بالجائزة وبصوت مبحوح من الحداء.",
                "You pay the entry fee and Thamer flies your camel to the finish line. He comes back with the prize and a voice hoarse from singing.") {
                gold(80); actorMorale(15)
            }
            failure("دفعتم رسم الدخول، لكن ثامر أجهد الناقة حتى عرجت في منتصف المضمار.",
                "You pay the entry fee, but Thamer pushes too hard and your camel pulls up lame halfway round.") {
                gold(-20); camelHealth(-8); actorMorale(-5)
            }
        }
        choice("يحدو للمتسابقين", "He sings the racing chants instead") {
            outcome("وقف ثامر عند خط البداية يحدو للإبل بصوت جعل المتسابقين يطلبونه بالاسم. جمع دنانير قليلة وإعجابًا كثيرًا.",
                "Thamer stands at the starting line chanting the camels on, and soon the racers are asking for him by name. He collects a few coins and a great deal of admiration.") {
                gold(25); morale(5); actorMorale(5)
            }
        }
        choice("لا سباق اليوم", "No racing today") {
            outcome("جلس ثامر على مرتفع يتفرّج على السباق من بعيد، ويداه تتحرّكان مع كل ناقة كأنه يقودها.",
                "Thamer sits on a rise and watches the race from afar, his hands moving with every camel as if he were riding it.") {
                actorMorale(-8)
            }
        }
    },

    // ================================================================ Wadha the Camel-Breeder
    event("wadha_story_1", Trigger.CREW) {
        crew = "wadha"
        art = "well"
        title("الحُوار اليتيم", "The Orphan Calf")
        text("عند حوض جافّ وجدتم حُوارًا صغيرًا يرغي وحده، لا أمّ له ولا راعي. جثت {actor} بجانبه وفحصت قوائمه وعينيه، ثم قالت بصوت حاسم: «وضحاء، ومن سلالة طيبة. إن تركناه مات، وإن أخذناه شرب من ماءنا وأكل من زادنا». مسحت على رأسه ولم تنظر إليك، لأنها تعرف أن نظرة واحدة منها ستقرّر عنك.",
            "By a dry trough you find a camel calf bleating alone, no mother and no herder in sight. {actor} kneels beside it, checks its legs and eyes, then pronounces: 'A wadh, and good stock. Leave it and it dies. Take it and it drinks our water and eats our fodder.' She strokes its head and doesn't look at you — she knows a single look from her would decide for you.")
        choice("نأخذه معنا", "Take it with us") {
            outcome("صنعت له وضحى قربة إرضاع من خليط عجيب، وصار الحُوار يمشي خلفها كظلّها.",
                "Wadha rigs up a feeding skin with some mysterious mixture, and the calf follows her like her own shadow.") {
                water(-4); food(-3); actorMorale(15); flag("wadha_calf")
            }
        }
        choice("نبحث عن أهله", "Look for its herd") {
            check(Skill.ANIMALS, 3)
            success("تتبّعت وضحى الأثر حتى وجدت رعاة يبحثون عنه بقلق. أكرموكم بالدنانير والثناء.",
                "Wadha follows the tracks to a group of herders frantically searching for it. They reward you with coins and fulsome praise.") {
                gold(30); rep("cameleers", 5); actorMorale(5)
            }
            failure("ضاع الأثر في الحصى، وضاع معه يوم. في النهاية جاء الحُوار معكم على كل حال.",
                "The tracks vanish on stony ground and you lose a day. In the end the calf comes with you anyway.") {
                days(1); water(-3); flag("wadha_calf")
            }
        }
        choice("لا نقدر على فم زائد", "We can't feed another mouth") {
            outcome("تركتم له ماءً في الحوض. سارت وضحى في آخر القافلة، تلتفت كل بضع خطوات.",
                "You leave water in the trough for it. Wadha rides at the very back, glancing over her shoulder every few steps.") {
                water(-2); actorMorale(-12)
            }
        }
    },
    event("wadha_story_2", Trigger.CREW) {
        crew = "wadha"
        art = "camp"
        title("مزاين الإبل", "The Camel Beauty Contest")
        text("في مضارب قريبة تُقام مزاين الإبل، يتبارى فيها الملّاك بأجمل النوق وأطولها أعناقًا. أشرق وجه {actor} كما لم يشرق من قبل. «يا طويل العمر، شفت الوضح اللي عندهم؟ ولا وحدة فيهم مثل اللي كنت أربّيها». ثم التفتت إلى إبلكم وأخذت تتأمّلها بعين حَكَم.",
            "A nearby camp is holding a camel beauty contest, owners parading their finest, longest-necked she-camels. {actor}'s face lights up as never before. 'Have you seen those white ones? Not one of them comes close to the ones I used to raise.' Then she turns to your own camels and studies them with a judge's eye.")
        choice("الحُوار يكبر في القطيع", "The calf joins the herd") {
            requires(flag("wadha_calf"))
            outcome("اشتدّ الحُوار وصار يقوى على أول حمل له. عرضته وضحى في فئة الصغار ففاز بشريط أخضر، ثم انضمّ إلى قافلتكم للأبد.",
                "The calf has grown strong enough for its first load. Wadha shows it in the young-camel class, where it wins a green ribbon — then it falls in with your caravan for good.") {
                camels(1, "wadh"); actorMorale(10); rep("cameleers", 3)
            }
        }
        choice("ندخل المزاين", "Enter the contest") {
            check(Skill.ANIMALS, 3)
            success("غسلت وضحى أجمل نوقكم وزيّنتها حتى لمعت كالفضة، ففازت بالجائزة الثانية وبإعجاب الحكّام.",
                "Wadha washes and grooms your best she-camel until she gleams like silver, winning second prize and the judges' admiration.") {
                days(1); gold(110); rep("cameleers", 6); camelHealth(5)
            }
            failure("قال الحكّام إن ناقتكم «طيبة القلب»، وهي عبارة لا تُقال إلا للنوق التي لا تفوز.",
                "The judges call your camel 'good-hearted' — the phrase they reserve for camels that don't win.") {
                days(1); actorMorale(-5)
            }
        }
        choice("تعرض خبرتها على الملّاك", "She offers her grooming to the owners") {
            outcome("قضت وضحى اليوم تقلّم الوبر وتعالج الأخفاف لملّاك أثرياء، وعادت بصرّة متواضعة وكثير من الأسرار.",
                "Wadha spends the day trimming coats and tending feet for wealthy owners, coming back with a modest purse and a head full of trade secrets.") {
                days(1); gold(30); actorSkill(Skill.ANIMALS, 1)
            }
        }
        choice("لا وقت للمزاين", "No time for contests") {
            outcome("تنهّدت وضحى: «الإبل ما تنسى، وأنا بعد». ومضت القافلة.",
                "Wadha sighs: 'Camels never forget, and neither do I.' The caravan moves on.") {
                actorMorale(-6)
            }
        }
    },

    // ================================================================ Jaber the Bonesetter
    event("jaber_story_1", Trigger.CREW) {
        crew = "jaber"
        art = "camp"
        title("صندوق الجبائر", "The Splint Box")
        text("وصلت إلى {actor} رسالة جعلته يدور حول النار كفحل هائج. أخوه الأصغر، مجبّر مثله في بلدة جبلية، أخذ صندوق الجبائر الذي تركه أبوهما، ويداوي به الناس باسم العائلة. «ثلاثين سنة ما كلّمته، والحين ياخذ صندوق أبوي!» ثم هدأ فجأة، وجلس يحدّق في الجمر: «يمكن... يمكن أكتب له».",
            "A letter arrives that sends {actor} pacing round the fire like an angry bull camel. His younger brother — a bonesetter too, up in some mountain town — has taken their late father's splint box and treats folk with it under the family name. 'Thirty years we haven't spoken, and now he takes Father's box!' Then, suddenly, he goes quiet and stares into the embers. 'Maybe... maybe I should write to him.'")
        choice("نساعده في رسالة صلح", "Help him write a peaceful letter") {
            check(Skill.LORE, 3)
            success("كتبتما حتى منتصف الليل، وشطب جابر كل كلمة حادّة. خرجت رسالة دافئة لم يتوقّعها من نفسه.",
                "You write until midnight, and Jaber crosses out every sharp word. What comes out is a warm letter that surprises even him.") {
                actorMorale(10); flag("jaber_peace")
            }
            failure("مهما حاولتما، خرجت الرسالة كأنها دعوة إلى مبارزة. أرسلها جابر على كل حال.",
                "However hard you try, the letter reads like a challenge to a duel. Jaber sends it anyway.") {
                actorMorale(-3); flag("jaber_feud")
            }
        }
        choice("يكتب ما في قلبه", "Let him write what he feels") {
            outcome("كتب جابر صفحتين من اللوم والعتاب، وأرسلهما مع أول عابر. ونام مرتاحًا كمن أنزل حملًا ثقيلًا.",
                "Jaber writes two pages of blame and reproach and sends them with the first passing traveller. He sleeps like a man who's set down a heavy load.") {
                actorMorale(8); flag("jaber_feud")
            }
        }
        choice("الصندوق خشب، والأخ أخ", "A box is wood; a brother is a brother") {
            outcome("سكت جابر طويلًا، ثم مزّق الرسالة ورماها في النار. لم يقل إن كنت أصبت أم أخطأت.",
                "Jaber is silent for a long time, then tears up the letter and feeds it to the fire. He doesn't say whether you were right.") {
                actorMorale(-6)
            }
        }
    },
    event("jaber_story_2", Trigger.CREW) {
        crew = "jaber"
        art = "road"
        title("الأخوان", "Two Brothers")
        text("على الدرب صادفتم رجلًا يشبه {actor} كأنه ظلّه، لكنه أنحف وأهدأ، ويحمل على ظهره صندوقًا خشبيًا محفورًا. توقّف الأخوان على بعد خطوات، وسكتت القافلة كلها، حتى الإبل كفّت عن الاجترار. ثلاثون سنة تقف بينهما في الغبار، وأنت أقرب الناس إليهما.",
            "On the road you meet a man who could be {actor}'s shadow — thinner, calmer, with a carved wooden box on his back. The two brothers stop a few paces apart, and the whole caravan goes quiet. Even the camels stop chewing. Thirty years stand between them in the dust, and you are the nearest person to both.")
        choice("يتعانقان", "They embrace") {
            requires(flag("jaber_peace"))
            outcome("كانت الرسالة الدافئة قد وصلت، وجاء الأخ يحملها. تعانقا طويلًا، ثم فتح الصندوق: «كان لأبونا، والحين لنا. خذ نصيبك». قضيا الليل يتبادلان أسرار المهنة.",
                "The warm letter had reached him, and he has brought it along. They embrace for a long time; then he opens the box: 'It was Father's — now it's ours. Take your share.' They spend the night trading secrets of the craft.") {
                item("healer_satchel"); actorSkill(Skill.MEDICINE, 1); morale(6)
            }
        }
        choice("مباراة على ناقة عرجاء", "A contest over a lame camel") {
            requires(flag("jaber_feud"))
            check(Skill.ANIMALS, 3)
            success("تحدّى الأخوان بعضهما: أيّهما يجبر عرج ناقتكم أسرع؟ فاز جابر بفارق نَفَس، وضحك أخوه لأول مرة منذ ثلاثين سنة.",
                "The brothers bet on who can mend your lame camel's leg the faster. Jaber wins by a whisker, and his brother laughs for the first time in thirty years.") {
                camelHealth(15); actorMorale(10); rep("cameleers", 4)
            }
            failure("اختلفا على طريقة الجبر حتى برد الشاي، وظلّت الناقة تعرج بينهما.",
                "They argue over technique until the tea goes cold, and the camel goes on limping between them.") {
                camelHealth(-5); actorMorale(-8)
            }
        }
        choice("نتوسّط بينهما", "Mediate between them") {
            check(Skill.TRADE, 3)
            success("جلستم ثلاثتكم في الغبار حتى قسمتم الصندوق والعتاب والذكريات بالعدل. افترق الأخوان على وعد باللقاء.",
                "The three of you sit in the dust until the box, the blame and the memories are fairly divided. The brothers part with a promise to meet again.") {
                item("healer_satchel"); actorMorale(8)
            }
            failure("انتهت الوساطة بصمت أثقل من الذي بدأت به. مضى الأخ في طريقه، ومضى جابر في طريقكم.",
                "The mediation ends in a silence heavier than the one it began with. The brother goes his way, and Jaber goes yours.") {
                actorMorale(-6); morale(-3)
            }
        }
        choice("ندعهما وشأنهما", "Leave them to it") {
            outcome("تكلّما ساعة بصوت خفيض لم يسمعه أحد. عاد جابر بلا صندوق، لكن بكتفين أخفّ.",
                "They talk for an hour in voices too low for anyone to hear. Jaber comes back without the box, but with lighter shoulders.") {
                actorMorale(4)
            }
        }
    },

    // ================================================================ Jawaher the Pearl Broker
    event("jawaher_story_1", Trigger.CREW) {
        crew = "jawaher"
        art = "coast"
        title("لؤلؤ من زجاج", "Pearls of Glass")
        text("وصلت إلى {actor} رسالة من الساحل وفي طيّها حبّة لؤلؤ. وزنتها جواهر بأصابعها، ثم عضّتها بحذر، ثم رمتها في التراب: «زجاج! ومختومة بختم أبوي!» أحدهم يبيع لؤلؤًا مغشوشًا باسم عائلتها، وكل يوم يمرّ يهدم اسمًا بنته في ثلاثين سنة. وقفت ويداها ترتجفان من الغضب.",
            "A letter from the coast reaches {actor}, with a single pearl tucked inside. Jawaher weighs it in her fingers, bites it gingerly, then flings it into the dirt. 'Glass! And stamped with my father's seal!' Someone is selling fakes under her family name, and every day undoes a reputation thirty years in the making. She stands there, hands trembling with fury.")
        choice("نتتبّع الغشّاش", "Track down the counterfeiter") {
            check(Skill.LORE, 3)
            success("من نوع الزجاج ولون الختم عرفت جواهر الفرن الذي صُنعت فيه اللؤلؤة، والدرب الذي يسلكه بائعها.",
                "From the type of glass and the colour of the seal, Jawaher works out which kiln made the pearl — and which road its seller travels.") {
                actorMorale(5); flag("jawaher_trail")
            }
            failure("قضت جواهر يومًا كاملًا تسأل وتتحرّى، ولم تخرج إلا بصداع.",
                "Jawaher spends a whole day asking around and comes away with nothing but a headache.") {
                days(1); actorMorale(-3)
            }
        }
        choice("نكتب إلى نقابة الساحل", "Write to the Coast Guild") {
            requires(gold(20))
            outcome("أرسلتم مع ساعٍ سريع رسالة إلى النقابة، فوعدت بأن تتحقّق. ابتسمت جواهر ابتسامة رفيعة: «الحين صار له خصوم كثير».",
                "You send a fast runner to the guild, which promises to look into it. Jawaher smiles thinly: 'Now he has a great many enemies.'") {
                gold(-20); rep("coast_guild", 3); flag("jawaher_guild")
            }
        }
        choice("الاسم الطيب لا يخدشه زجاج", "A good name can't be scratched by glass") {
            outcome("لم تقتنع جواهر، لكنها لم تجادل. وصارت منذ ذلك اليوم تتفحّص كل لؤلؤة تراها بعينين ضيّقتين.",
                "Jawaher isn't convinced, but she doesn't argue. From then on she eyes every pearl she sees through narrowed lids.") {
                actorMorale(-8)
            }
        }
    },
    event("jawaher_story_2", Trigger.CREW) {
        crew = "jawaher"
        art = "road"
        title("صانع الزجاج", "The Glassmaker")
        text("صادفتم الغشّاش أخيرًا: شاب نحيل بثياب مرقّعة، يحمل صندوقًا من اللآلئ الزجاجية اللامعة. حين رأى {actor} عرفها، فسقط الصندوق من يده. «أمي مريضة، وما عندي إلا الزجاج والنار. سامحيني». نظرت إليه جواهر طويلًا، والغضب في عينيها يتصارع مع شيء آخر.",
            "At last you run into the counterfeiter: a thin young man in patched clothes, carrying a box of glittering glass pearls. He recognises {actor} at once and drops the box. 'My mother's sick, and all I have is glass and fire. Forgive me.' Jawaher looks at him for a long time, anger in her eyes wrestling with something else.")
        choice("نواجهه بالدليل", "Confront him with the evidence") {
            requires(flag("jawaher_trail"))
            outcome("عرضت عليه جواهر كل ما تتبّعته، فسلّمها الأختام المزوّرة واللؤلؤتين الحقيقيتين اللتين قلّد عنهما. أخذت ختم أبيها، وابتسمت أخيرًا.",
                "Jawaher lays out everything she has traced, and he hands over the forged seals and the two real pearls he copied from. She pockets her father's seal and finally smiles.") {
                good("pearls", 2); actorSkill(Skill.TRADE, 1); rep("coast_guild", 4)
            }
        }
        choice("نسلّمه للنقابة", "Hand him over to the guild") {
            requires(flag("jawaher_guild"))
            outcome("تكفّلت النقابة بالأمر، وكافأتكم على الإبلاغ. وسمعتم لاحقًا أنها شغّلته في فرن شريف بدل الحبس.",
                "The guild takes charge and rewards you for reporting him. Later you hear they put him to work in an honest kiln instead of a cell.") {
                gold(60); rep("coast_guild", 8); actorMorale(5)
            }
        }
        choice("نعرض عليه عملًا شريفًا", "Offer him honest work") {
            requires(gold(30))
            outcome("اشترت جواهر منه أوانيَ زجاجية حقيقية بثمن عادل، ووعدته بزبائن على الساحل. بكى الشاب، وابتسمت هي رغمًا عنها.",
                "Jawaher buys real glassware from him at a fair price and promises him customers on the coast. The young man weeps; she smiles despite herself.") {
                gold(-30); good("glassware", 6); actorMorale(8); rep("coast_guild", 2)
            }
        }
        choice("نتركه بتحذير", "Let him off with a warning") {
            outcome("كسرت جواهر لآلئه الزجاجية واحدة واحدة، ثم ناولته رغيفًا: «لا أشوفك مرة ثانية».",
                "Jawaher smashes his glass pearls one by one, then hands him a loaf of bread: 'Don't let me see you again.'") {
                food(-2); morale(3); actorMorale(-3)
            }
        }
    },

    // ================================================================ Dhiyab the Guard
    event("dhiyab_story_1", Trigger.CREW) {
        crew = "dhiyab"
        art = "night"
        title("الناب", "The Wolf's Tooth")
        text("في الفجر وجدتم سهمًا مغروزًا قرب الخيام، معقودًا عليه شريط أسود. شحب وجه {actor}، فهذه علامة عصبة الذئاب: «يبون يكلّموني». أخرج من جيبه ناب ذئب معلّقًا بخيط، شارته القديمة التي لم يرمها قط. «أقدر أروح لهم لحالي... أو نحرق هالشي قدّامكم، ونخلص».",
            "At dawn you find an arrow stuck in the ground by the tents, a black ribbon knotted to its shaft. {actor} goes pale: it's the Wolf Band's sign. 'They want to talk to me.' From his pocket he draws a wolf's tooth on a cord — the old token he never quite threw away. 'I could go to them alone... or burn this thing in front of you all, and be done with it.'")
        choice("يذهب إليهم وحده", "Let him go alone") {
            check(Skill.TRADE, 3)
            success("عاد ذياب عند الغروب وفي عينيه هدوء غريب: «قلت لهم إني صرت حارس قافلة، وإن قافلتي صديقة. وسمعوا».",
                "Dhiyab returns at sunset with a strange calm in his eyes. 'I told them I guard a caravan now, and that my caravan is a friend. They listened.'") {
                rep("wolves", 6); actorMorale(5); flag("dhiyab_parley")
            }
            failure("عاد بكدمة على خدّه وغضب في صدره: «ما عاد بيني وبينهم كلام».",
                "He comes back with a bruise on his cheek and fury in his chest. 'There's nothing left to say between us.'") {
                actorHealth(-10); rep("wolves", -4)
            }
        }
        choice("يحرق الشارة أمام الجميع", "Burn the token before everyone") {
            outcome("رمى ذياب الناب في النار ووقف حتى صار رمادًا. هتف الرجال، وتنفّس هو كمن خلع درعًا ثقيلًا.",
                "Dhiyab drops the tooth into the fire and stands there until it's ash. The crew cheer, and he breathes like a man who's taken off heavy armour.") {
                rep("road_wardens", 5); rep("wolves", -6); actorMorale(10); flag("dhiyab_burned")
            }
        }
        choice("يخبّئ الشارة ويسكت", "Hide it and say nothing") {
            outcome("أعاد ذياب الناب إلى جيبه. وظلّ أيامًا يسهر أطول من نوبته، وعينه على الأفق.",
                "Dhiyab slips the tooth back into his pocket. For days he keeps watch long past his shift, eyes on the horizon.") {
                actorMorale(-5)
            }
        }
    },
    event("dhiyab_story_2", Trigger.CREW) {
        crew = "dhiyab"
        art = "raiders"
        title("القطيع القديم", "The Old Pack")
        text("ظهر على الأفق خمسة فرسان يتقدّمهم رجل ضخم بعمامة سوداء، ولم يسحب أحد سلاحًا بعد. نادى: «يا ذياب! يا رفيق السهر! ارجع للعصبة، أو ادفع ثمن خروجك». تقدّم {actor} خطوة، ثم التفت إليك: «هذا جسّار. كنّا إخوان. القرار لك يا طويل العمر، بس أعطني كلمة».",
            "Five riders appear on the horizon, led by a big man in a black turban. No one has drawn a weapon yet. He calls out: 'Dhiyab! Old companion of the night watch! Come back to the Band — or pay the price of leaving.' {actor} steps forward, then turns to you. 'That's Jassar. We were brothers once. The call is yours — but give me a word.'")
        choice("يكلّمه كصديق قديم", "He speaks as an old friend") {
            requires(flag("dhiyab_parley"))
            outcome("تذكّر جسّار كلام ذياب في اللقاء الأول. ضحك ونزل عن حصانه وشرب معكم القهوة، ثم مضى ورجاله دون أن يأخذوا شيئًا.",
                "Jassar remembers Dhiyab's words from their first meeting. He laughs, dismounts, drinks coffee with you, then rides off with his men, taking nothing.") {
                rep("wolves", 5); morale(5); actorMorale(10)
            }
        }
        choice("رجال الدرب يعرفون اسمه", "The wardens know his name now") {
            requires(flag("dhiyab_burned"))
            outcome("قال ذياب بصوت عالٍ إن حرّاس الدروب يعرفون أنه خلع شارته، وإن أي أذى لقافلته سيصلهم. تردّد جسّار طويلًا، ثم لوّى عنان حصانه.",
                "Dhiyab announces, loud enough for all five to hear, that the road wardens know he renounced the Band, and that any harm to his caravan will reach their ears. Jassar hesitates a long while, then wheels his horse away.") {
                rep("road_wardens", 4); rep("wolves", -3); actorMorale(8)
            }
        }
        choice("ندفع ثمن خروجه", "Pay the price of his leaving") {
            requires(gold(80))
            outcome("قبض جسّار الدنانير وقال: «الحين صار حرًّا بحق». ونظر إليك ذياب نظرة لن تنساها.",
                "Jassar weighs the purse: 'Now he's truly free.' Dhiyab gives you a look you'll never forget.") {
                gold(-80); rep("wolves", 3); actorMorale(15)
            }
        }
        choice("مصارعة بين الرفيقين", "A wrestling bout between old friends") {
            check(Skill.COMBAT, 4)
            success("تصارع الرجلان حتى غطّاهما الغبار، ثم ثبّت ذياب كتفي جسّار. ضحك جسّار ومدّ يده: «ما زلت أقوى منّي». ومضى الذئاب باحترام.",
                "The two men grapple until they're coated in dust, and then Dhiyab pins Jassar's shoulders. Jassar laughs and offers his hand: 'Still stronger than me.' The Wolves ride off with respect.") {
                rep("wolves", 4); actorSkill(Skill.COMBAT, 1); renown(2)
            }
            failure("ثبّته جسّار في النهاية. أخذ الذئاب «ثمن الخروج» من حمولتكم ومضوا، وذياب ينفض الغبار عن وجهه.",
                "Jassar pins him in the end. The Wolves take 'the price of leaving' out of your cargo and ride away, Dhiyab brushing the dust from his face.") {
                injure(3); loseCargoPct(10)
            }
        }
    },

    // ================================================================ Mubarak the Cameleer
    event("mubarak_story_1", Trigger.CREW) {
        crew = "mubarak"
        art = "storm"
        title("ركبة مبارك", "Mubarak's Knee")
        text("توقّف {actor} فجأة ووضع يده على ركبته. «عجاج. الليلة أو بكرة مع الفجر. ركبتي ما كذبت عليّ من أربعين سنة». ضحك الصغار، فالسماء صافية كالمرآة. لكن مبارك لم يضحك، وبدأ يحلّ الأحمال وحده، ببطء، دون أن يلتفت إلى أحد، ويهمس لكل ناقة باسمها.",
            "{actor} stops dead and puts a hand on his knee. 'Sandstorm. Tonight, or at first light tomorrow. This knee hasn't lied to me in forty years.' The youngsters laugh — the sky is as clear as a mirror. But Mubarak doesn't laugh. He starts unloading the packs by himself, slowly, without looking at anyone, murmuring to each camel by name.")
        choice("نخيّم مبكرًا ونستعدّ", "Make camp early and batten down") {
            outcome("ربطتم الأحمال وثبّتم الخيام. هبّ العجاج بعد منتصف الليل، ومرّ بكم كضيف ثقيل لكنه مؤدّب. لم يقل مبارك «قلت لكم»، لكنه ابتسم.",
                "You lash the packs and stake the tents deep. The storm hits after midnight and passes like a heavy but well-mannered guest. Mubarak doesn't say 'I told you so' — but he smiles.") {
                days(1); actorMorale(10); flag("mubarak_heeded")
            }
        }
        choice("نكمل المسير", "Press on") {
            check(Skill.NAVIGATION, 3)
            success("سبقتم العجاج إلى أرض محمية، ورأيتموه يعبر خلفكم كجدار بنّي. هزّ مبارك رأسه: «حظ، مو شطارة».",
                "You outrun the storm to sheltered ground and watch it roll past behind you like a brown wall. Mubarak shakes his head: 'That was luck, not skill.'") {
                actorMorale(-3)
            }
            failure("أدرككم العجاج في العراء، فتفرّقت الإبل وتمزّقت بعض الأحمال. لم يقل مبارك شيئًا، وهذا أسوأ.",
                "The storm catches you in the open; the camels scatter and some packs tear open. Mubarak says nothing at all, which is worse.") {
                loseCargoPct(5); camelHealth(-8); actorMorale(-5)
            }
        }
        choice("يعلّم الصغار علامات العاصفة", "Have him teach the youngsters storm signs") {
            outcome("جلس مبارك يشرح: لون الأفق، وقلق الإبل، ورائحة التراب. مرّ العجاج بعيدًا هذه المرة، لكن الرجال تعلّموا قراءة السماء.",
                "Mubarak sits them down: the colour of the horizon, the restlessness of the camels, the smell of the dust. The storm passes well to the north this time, but the crew learn to read the sky.") {
                morale(4); camelHealth(5); actorMorale(5)
            }
        }
    },
    event("mubarak_story_2", Trigger.CREW) {
        crew = "mubarak"
        art = "camp"
        title("القافلة الأخيرة", "The Last Caravan")
        text("جلس {actor} قرب ناقته العجوز «شاهة»، يمسح على رقبتها كما يمسح المرء على رأس صديق قديم، وقال بهدوء: «هذا آخر موسم لي. أحفادي ينتظروني في الواحة، وركبتي صارت تتنبّأ بالعجاج أكثر مما تمشي». سكت قليلًا، ثم أضاف: «بس ما أحب أخلّي شغلي نصّه. قل لي وش تبي، وأنا أسوّيه».",
            "{actor} sits beside his old she-camel, Shaha, stroking her neck the way you'd pat an old friend on the shoulder, and says quietly: 'This is my last season. My grandchildren are waiting at the oasis, and this knee forecasts more storms than it walks miles.' He pauses, then adds: 'But I don't like leaving a job half done. Tell me what you want, and I'll do it.'")
        choice("يهديك شاهة", "He gives you Shaha") {
            requires(flag("mubarak_heeded"))
            outcome("وضع مبارك رسن شاهة في يدك: «صدّقت ركبتي يوم ضحك الكل. وهذي بتصدّقك يوم يكذّبك الكل». وبقي معكم إلى آخر الموسم يعلّم شاهة صوتك.",
                "Mubarak presses Shaha's halter into your hand. 'You believed my knee when everyone laughed. She'll believe you when everyone doubts you.' He stays to the season's end, teaching Shaha your voice.") {
                camels(1, "majaheem"); camelHealth(10); actorMorale(10)
            }
        }
        choice("نعطيه مكافأة ويعود الآن", "Give him a bonus and let him go now") {
            requires(gold(40))
            outcome("ودّعه الجميع عند النار، حتى الإبل رغت. وبعد أيام أرسل لكم سلامًا من الواحة وأخبارًا عن آبار لم تعرفوها.",
                "The whole crew sees him off at the fire; even the camels grumble their goodbyes. Days later he sends greetings from the oasis — and news of wells you never knew existed.") {
                gold(-40); actorLeaves(); rep("cameleers", 8); reveal(3)
            }
        }
        choice("يبقى ويعلّمنا", "Stay and teach us what he knows") {
            outcome("بقي مبارك، يتذمّر من كل شيء ويعلّم كل شيء. صارت الإبل أصحّ، والرجال أصبر.",
                "Mubarak stays, complaining about everything and teaching everything. The camels grow healthier, and the crew more patient.") {
                camelHealth(10); morale(3); actorMorale(-5)
            }
        }
    },

    // ================================================================ Alya the Mountain Guide
    event("alya_story_1", Trigger.CREW) {
        crew = "alya"
        art = "camp"
        title("حبّات في جيب", "Beans in a Pocket")
        text("حمّصت {actor} الليلة حفنة من بنّ مزرعة جدّها، ففاحت رائحة جعلت أقسى الرجال يتنهّد. وبين فنجال وفنجال اعترفت: قناة الماء القديمة في مدرّجات جدّها انهارت، والمحصول القادم في خطر. «إذا ما انصلحت، بتيبس الشجرات اللي زرعها جدّ جدّي». ثم صبّت لك فنجالًا آخر؛ يدها ثابتة، وصوتها لا.",
            "Tonight {actor} roasts a handful of beans from her grandfather's farm, and the smell makes even the toughest of the crew sigh. Between cups she confesses: the old water channel on her grandfather's terraces has collapsed, and the next harvest is in danger. 'If it isn't mended, the trees my great-great-grandfather planted will wither.' She pours you another cup. Her hand is steady; her voice isn't.")
        choice("نشتري المحصول القادم سلفًا", "Buy the next harvest in advance") {
            requires(gold(60))
            outcome("كتبت عليا لأهلها أن تاجرًا اشترى المحصول سلفًا، وأن الدنانير تكفي لإصلاح القناة. وشربت آخر فنجال وهي تبتسم.",
                "Alya writes home that a merchant has bought the harvest in advance — and that the dinars will cover the repairs. She drinks her last cup smiling.") {
                gold(-60); actorMorale(15); flag("alya_advance")
            }
        }
        choice("نعدها بالمساعدة", "Promise to help when we can") {
            outcome("شكرتك عليا، ورسمت لك في التراب طريق المدرّجات حتى لا تضيّعه.",
                "Alya thanks you and sketches the way to the terraces in the dust, so you'll never lose it.") {
                actorMorale(6); reveal(1)
            }
        }
        choice("لكل أهل مدرّجاتهم", "Every family tends its own terraces") {
            outcome("أومأت عليا وغسلت الفناجيل بصمت. في الصباح كانت القهوة أخفّ من المعتاد.",
                "Alya nods and washes the cups in silence. In the morning the coffee is weaker than usual.") {
                actorMorale(-8)
            }
        }
    },
    event("alya_story_2", Trigger.CREW) {
        crew = "alya"
        art = "mountain"
        title("الماء يعود إلى المدرّجات", "Water on the Terraces")
        text("وصل ساعٍ من الجبال برسالة إلى {actor}. قرأتها عليا مرتين، ثم ضحكت وبكت معًا. أهلها بدؤوا إصلاح القناة، لكن المعاول تتكسّر في الصخر، والعمّال يحتاجون أدوات وأيديًا. «لو أقدر أروح لهم يومين بس...». ثم نظرت إلى الحمولة، وإلى الطريق، وإليك.",
            "A runner from the mountains brings {actor} a letter. Alya reads it twice, then laughs and cries at once. Her family have begun repairing the channel, but their picks keep breaking on the rock, and the workers need tools and hands. 'If I could only go to them for two days...' Then she looks at the cargo, at the road, and at you.")
        choice("المحصول يصل", "The harvest arrives") {
            requires(flag("alya_advance"))
            outcome("بفضل دنانيركم أُصلحت القناة في وقتها، وأرسل جدّها المحصول الموعود مع رسالة: «لكم في جبالنا بيت ودلّة».",
                "Thanks to your dinars the channel was mended in time, and her grandfather sends the promised harvest with a note: 'In our mountains you have a home and a pot of coffee.'") {
                good("coffee", 10); rep("highland_clans", 6); actorMorale(10)
            }
        }
        choice("نرسل لهم أدوات من حمولتنا", "Send tools from our cargo") {
            requires(hasGood("iron_tools", 3))
            outcome("حمل الساعي المعاول الجديدة إلى الجبل. وبعد أيام وصل شكر شيوخ المدرّجات، ومعه هدية: طقم قهوة من نحاس الجبل.",
                "The runner carries the new picks up the mountain. Days later the terrace elders send their thanks — and a gift: a coffee set of mountain copper.") {
                good("iron_tools", -3); rep("highland_clans", 10); item("coffee_set"); actorMorale(15)
            }
        }
        choice("تذهب إليهم يومين", "Let her go to them for two days") {
            outcome("انتظرتم عليا يومين، فعادت بيدين متشقّقتين ووجه مضيء: «الماء رجع يمشي». وجاءت معها بأخبار عن دروب جبلية لا يعرفها الغرباء.",
                "You wait two days for Alya. She returns with cracked hands and a shining face: 'The water's flowing again.' She also brings word of mountain paths no outsider knows.") {
                days(2); rep("highland_clans", 4); reveal(3); actorMorale(12)
            }
        }
        choice("لا نقدر نتأخّر", "We can't afford the delay") {
            outcome("طوت عليا الرسالة ودسّتها في صدرها. وظلّت أيامًا تنظر إلى الجبال كلما لاحت.",
                "Alya folds the letter and tucks it away. For days she stares at the mountains whenever they come into view.") {
                actorMorale(-10)
            }
        }
    },

    // ================================================================ Hamdan the Chef
    event("hamdan_story_1", Trigger.CREW) {
        crew = "hamdan"
        art = "camp"
        title("النكتة الثقيلة", "The Joke That Went Too Far")
        text("قلّد {actor} الليلة أحد الرجال في مشيته وكلامه، فانفجرت القافلة ضحكًا حتى بدت الإبل نفسها تضحك... إلا صاحب الشأن. قام غاضبًا وقال إن حمدان لا يحترم أحدًا، وإن المطبخ ليس مسرحًا. وقف حمدان والمغرفة في يده، والابتسامة تذوب على وجهه ببطء، والنار بينهما تطقطق.",
            "Tonight {actor} does an impression of one of the crew — the walk, the voice, the lot — and the whole caravan roars until even the camels seem to be grinning... except the man being impersonated. He stands up furious: Hamdan respects no one, and a kitchen isn't a stage. Hamdan stands there, ladle in hand, his grin slowly melting, the fire crackling between them.")
        choice("يعتذر أمام الجميع", "He apologises in front of everyone") {
            outcome("اعتذر حمدان بكلام صادق، ثم قدّم للرجل أكبر قطعة لحم. تصالحا، لكن حمدان ظلّ هادئًا على غير عادته أيامًا.",
                "Hamdan apologises sincerely, then serves the man the biggest piece of meat. They make peace, though Hamdan is unusually quiet for days.") {
                morale(5); actorMorale(-8)
            }
        }
        choice("يحوّلها إلى ليلة سمر", "Turn it into a storytelling night") {
            check(Skill.LORE, 2)
            success("قلّد حمدان نفسه هذه المرة، ثم قلّدكم جميعًا بالدور، وأنت أولهم. ضحك الغاضب حتى استلقى، وصار السمر عادة.",
                "This time Hamdan impersonates himself, then everyone in turn — starting with you. The angry man laughs until he's lying flat, and the evening show becomes a tradition.") {
                morale(10); actorMorale(5); flag("hamdan_show")
            }
            failure("لم تنجح النكتة الثانية، ولا الثالثة. نام الجميع مبكرًا، وبعضهم ما زال زعلان.",
                "The second joke falls flat, and so does the third. Everyone turns in early, some still sulking.") {
                morale(-4)
            }
        }
        choice("الضحك ما يضرّ أحد", "A laugh never hurt anyone") {
            outcome("ضحك الجميع مرة أخرى، لكن الرجل الغاضب جلس بعيدًا عن النار. وبقي بينهما شيء لم يُقل.",
                "Everyone laughs again, but the offended man sits away from the fire. Something unspoken stays between them.") {
                morale(-3); actorMorale(6)
            }
        }
    },
    event("hamdan_story_2", Trigger.CREW) {
        crew = "hamdan"
        art = "camp"
        title("مضافة الشيخ", "The Shaykh's Guesthouse")
        text("وصل خبر غريب: الشيخ الثري الذي طرد {actor} من مضافته قبل سنين يخيّم قريبًا، ويبحث عن طبّاخ لوليمة كبيرة. شحب وجه حمدان، ثم احمرّ، ثم ضحك: «يا سلام! يبي طبّاخ؟ طيب، أنا طبّاخ». لكن أصابعه كانت ترتجف وهو يربط مريلته.",
            "Strange news arrives: the wealthy shaykh who sacked {actor} from his guesthouse years ago is camped nearby and looking for a cook for a grand feast. Hamdan goes pale, then red, then bursts out laughing. 'Well, well! He needs a cook? Fine — I'm a cook.' But his fingers tremble as he ties his apron.")
        choice("يطبخ ويُضحك معًا", "He cooks and clowns at once") {
            requires(flag("hamdan_show"))
            outcome("قدّم حمدان الوليمة وهو يروي حكايات السمر، فضحك الشيخ حتى برد الطعام... ثم طلب صحنًا ثانيًا. «الحين فهمت ليش طردتك، وغلطت».",
                "Hamdan serves the feast while performing the campfire tales, and the shaykh laughs until the food goes cold... then asks for seconds. 'Now I see why I sacked you — and I was wrong.'") {
                gold(90); rep("sand_tribes", 6); actorSkill(Skill.PROVISION, 1); actorMorale(15)
            }
        }
        choice("يطبخ بلا نكت", "He cooks — no jokes") {
            check(Skill.PROVISION, 3)
            success("طبخ حمدان صامتًا جادًّا كقاضٍ، فخرج طعامه أطيب من أي وقت. دفع الشيخ بسخاء دون أن يعرفه.",
                "Hamdan cooks in solemn silence, grave as a judge, and the food is better than ever. The shaykh pays generously without ever recognising him.") {
                gold(70); rep("sand_tribes", 4)
            }
            failure("بلا ضحك فقد حمدان إيقاعه، واحترق الرز قليلًا. دفع الشيخ أجرًا زهيدًا ووجهًا عابسًا.",
                "Without laughter Hamdan loses his rhythm, and the rice catches. The shaykh pays a pittance, with a frown.") {
                gold(15); actorMorale(-10)
            }
        }
        choice("لا تدين له بشيء", "You owe him nothing") {
            outcome("تنفّس حمدان كأنه أنزل جبلًا عن ظهره، وطبخ لكم تلك الليلة عشاءً احتفاليًا.",
                "Hamdan breathes out as if he'd set down a mountain, and cooks you a celebratory supper that night.") {
                food(-3); morale(5); actorMorale(4)
            }
        }
    },

    // ================================================================ Ghalia the Perfumer
    event("ghalia_story_1", Trigger.CREW) {
        crew = "ghalia"
        art = "camp"
        title("النغمة الناقصة", "The Missing Note")
        text("فتحت {actor} صندوق قواريرها الصغيرة وأخرجت ورقة صفراء: وصفة عطر أمها الذي حمل اسمها، «الغالية». «كل شي عندي: العود، الورد، المسك... إلا العنبر. بدونه يصير العطر مثل أغنية بلا آخر». شمّت الهواء كأنها تبحث عنه في الريح، ثم نظرت إلى حمولتكم بفضول لا تخفيه.",
            "{actor} opens her case of tiny vials and draws out a yellowed sheet: her mother's recipe for the scent that bore her name — Ghalia. 'I have everything: oud, rose, musk... except ambergris. Without it the perfume is a song with no ending.' She sniffs the air as if she might catch it on the wind, then eyes your cargo with undisguised curiosity.")
        choice("نعطيها عنبرًا من الحمولة", "Give her ambergris from the cargo") {
            requires(hasGood("ambergris", 1))
            outcome("قطرة واحدة من العنبر، فامتلأت الخيمة برائحة جعلت الإبل نفسها ترفع رؤوسها. دمعت عينا غالية: «هذي ريحة أمي».",
                "One drop of ambergris and the tent fills with a scent that makes even the camels lift their heads. Ghalia's eyes fill: 'That's my mother's smell.'") {
                good("ambergris", -1); actorMorale(15); flag("ghalia_blend")
            }
        }
        choice("تجرّب بدائل", "Let her experiment with substitutes") {
            check(Skill.LORE, 3)
            success("مزجت غالية لبانًا ومُرًّا بنسبة لا يعرفها غيرها، فخرجت نسخة جديدة من عطر أمها، مختلفة وجميلة.",
                "Ghalia blends frankincense and myrrh in proportions only she knows, and out comes a new version of her mother's scent — different, and beautiful.") {
                actorMorale(8); flag("ghalia_blend")
            }
            failure("صارت الخيمة لأيام تفوح برائحة تيس في حديقة ورد.",
                "For days the tent smells like a billy goat loose in a rose garden.") {
                morale(-4); actorMorale(-3)
            }
        }
        choice("ليس الآن", "Not now") {
            outcome("أعادت غالية الوصفة إلى صندوقها بعناية من يعيد ذكرى ثمينة إلى مكانها.",
                "Ghalia returns the recipe to its case as carefully as one puts away a precious memory.") {
                actorMorale(-6)
            }
        }
    },
    event("ghalia_story_2", Trigger.CREW) {
        crew = "ghalia"
        art = "market"
        title("عطر لعروس", "A Scent for a Bride")
        text("جاءت سيدة من عائلة موسرة تسأل عن {actor} بالاسم: ابنتها ستتزوج، وتريد لها عطرًا لم يشمّه أحد من قبل، والثمن ليس مشكلة. فتحت غالية صندوقها بعينين لامعتين، ثم توقّفت: «هذا أكبر طلب جاني في حياتي. لازم يكون شي ما ينسونه».",
            "A lady of a wealthy family comes asking for {actor} by name: her daughter is to be married, and she wants a scent nobody has ever smelled before — price no object. Ghalia opens her case with shining eyes, then hesitates. 'This is the biggest commission of my life. It has to be unforgettable.'")
        choice("عطر الغالية", "The Ghalia blend") {
            requires(flag("ghalia_blend"))
            outcome("حين فُتحت القارورة ساد صمت، ثم تهامست النساء: «من صنع هذا؟». دفعت الأم ضعف الثمن، وطار اسم غالية بين القوافل.",
                "When the vial is opened there's a hush, then whispers: 'Who made this?' The mother pays double, and Ghalia's name flies from caravan to caravan.") {
                gold(130); rep("incense_south", 6); actorSkill(Skill.TRADE, 1)
            }
        }
        choice("نمزج من طيوب الحمولة", "Blend from our aromatics") {
            requires(hasCategory(GoodCategory.AROMATIC, 2))
            outcome("استعملت غالية من طيوبكم، فخرج عطر فاخر نال رضا العائلة وثمنًا يليق به.",
                "Ghalia draws on your aromatics and produces a luxurious scent that delights the family — at a price to match.") {
                goodCat(GoodCategory.AROMATIC, -2); gold(90); actorMorale(8)
            }
        }
        choice("عطر بسيط بثمن معقول", "A simple scent at a fair price") {
            check(Skill.TRADE, 3)
            success("باعت غالية عطرًا خفيفًا، وأقنعت الأم أن البساطة سرّ الأناقة. خرج الجميع راضين.",
                "Ghalia sells a light scent and convinces the mother that simplicity is the secret of elegance. Everyone leaves happy.") {
                gold(45); actorMorale(4)
            }
            failure("شمّت الأم العطر وقالت بأدب: «حلو... لعرس الجيران». ودفعت القليل.",
                "The mother sniffs and says politely, 'Lovely... for the neighbours' wedding.' She pays very little.") {
                gold(10); actorMorale(-6)
            }
        }
    },

    // ================================================================ Barakat the Mapmaker
    event("barakat_story_1", Trigger.CREW) {
        crew = "barakat"
        art = "night"
        title("خريطة من الذاكرة", "A Map from Memory")
        text("فرد {actor} رقًّا أبيض وبدأ يرسم بيد مرتعشة. «البئر التي لا تجفّ. رسمتها وأنا شاب، ثم ضاعت الخريطة في سيل. أذكر واديًا على هيئة هلال، وثلاث صخرات كالأخوات...». توقّف القلم. «والباقي ضاع». ثم رفع عينيه: «لو عندي كتاب قديم أقارن به، أو عقل صافٍ يساعدني...».",
            "{actor} unrolls a blank parchment and begins to draw with an unsteady hand. 'The well that never runs dry. I drew it as a young man, then lost the map in a flash flood. I remember a crescent-shaped wadi, three rocks like sisters...' The pen stops. 'The rest is gone.' He looks up. 'If only I had an old book to compare against — or a clear head to help me...'")
        choice("نعطيه مخطوطة من الحمولة", "Give him a manuscript from the cargo") {
            requires(hasGood("manuscripts", 1))
            outcome("وجد بركات في المخطوطة ذكرًا لـ«وادي الهلال» وبُعده عن بئرين معروفتين. صاح كالصبيان: «لقيتها!».",
                "In the manuscript Barakat finds a mention of 'the Crescent Wadi' and its distance from two known wells. He yelps like a schoolboy: 'Found it!'") {
                good("manuscripts", -1); actorMorale(15); flag("barakat_clue")
            }
        }
        choice("نتذكّر معه", "Help him remember") {
            check(Skill.LORE, 4)
            success("بالأسئلة الصبورة عاد إليه نجم كانت تشير إليه الخريطة، ثم مسافة، ثم اسم. اكتمل نصفها.",
                "Patient questions bring back a star the map pointed to, then a distance, then a name. Half the map returns.") {
                actorMorale(8); reveal(1); flag("barakat_clue")
            }
            failure("اختلطت عليه الأودية والآبار، ورسم في النهاية جملًا لا يدري من أين جاء.",
                "Wadis and wells blur together, and in the end he draws a camel he can't account for.") {
                actorMorale(-5)
            }
        }
        choice("الخرائط القديمة لأيامها", "Old maps belong to the old days") {
            outcome("طوى بركات الرقّ بهدوء: «معك حق، يمكن». لكنه نام والقلم في يده.",
                "Barakat rolls up the parchment quietly. 'You may be right.' But he falls asleep with the pen still in his hand.") {
                actorMorale(-8)
            }
        }
    },
    event("barakat_story_2", Trigger.CREW) {
        crew = "barakat"
        art = "well"
        title("البئر التي لا تجفّ", "The Well That Never Runs Dry")
        text("أيقظك {actor} قبل الفجر يهزّ كتفك: «الصخرات الثلاث! شفتها أمس على الأفق، أنا متأكد». كان يرتجف، من البرد أو من الحماس، لا تدري. «يوم واحد، لا أكثر. إذا ما لقيناها، أرمي الخريطة وأسكت للأبد». نادرًا ما رأيت رجلًا في سنّه يرجو بعينين كهاتين.",
            "{actor} wakes you before dawn with a shake of the shoulder. 'The three rocks! I saw them on the horizon yesterday — I'm certain.' He's trembling, whether from cold or excitement you can't tell. 'One day, no more. If we don't find it, I'll throw the map away and never mention it again.' You've rarely seen a man his age plead with such eyes.")
        choice("نتبع الدليل", "Follow the clue") {
            requires(flag("barakat_clue"))
            outcome("في وادٍ على هيئة هلال، بين ثلاث صخرات، وجدتم بئرًا عميقة باردة لا تذكرها أي خريطة حديثة. ملأتم القِرَب، وبكى بركات وهو يرسمها من جديد في أطلس جمع فيه كل دروبه.",
                "In a crescent-shaped wadi, between three rocks, you find a deep, cold well missing from every modern map. You fill every skin, and Barakat weeps as he draws it again — into an atlas of every road he knows.") {
                water(12); reveal(3); item("route_atlas"); actorMorale(15)
            }
        }
        choice("نبحث رغم كل شيء", "Search anyway") {
            check(Skill.NAVIGATION, 4)
            success("بعد يوم من التيه صاح بركات من فوق صخرة. كانت البئر هناك، كما وصفها تمامًا.",
                "After a day of wandering, Barakat shouts from the top of a rock. The well is there, exactly as he described it.") {
                days(1); water(10); reveal(2); actorMorale(12)
            }
            failure("طاف بكم يومًا كاملًا بين صخور متشابهة. وفي المساء رمى بركات الخريطة... ثم عاد والتقطها.",
                "He leads you in circles among identical rocks all day. In the evening Barakat throws the map away... then goes back and picks it up.") {
                days(1); water(-4); actorMorale(-6)
            }
        }
        choice("تبقى أسطورة", "Let it stay a legend") {
            outcome("ابتسم بركات بحزن، ثم أعطاك دفتره الآخر: دروب يعرفها حقًّا. «هذي أكيدة. الأساطير خلّها لي».",
                "Barakat smiles sadly, then hands you his other notebook: roads he truly knows. 'These are certain. Leave the legends to me.'") {
                reveal(2); actorMorale(-6)
            }
        }
    },
)
