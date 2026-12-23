package qafila.content.events

import qafila.content.EventDef
import qafila.dsl.*
import qafila.model.*

/**
 * Faction storylines (stretch S2): twelve five-part arcs, one per faction, 60 events in all.
 * Part 1 is a TOWN/ARRIVAL hook (territory for the six territorial factions, a reputation/role/cargo hook for
 * the six guilds); parts 2–5 are CHAIN events reached through `flag(...)` + `chain(...)`.
 *
 *  - great_market   «رواق الأمناء» — the Wardens decide how the season's charter is weighed; a lending house buys voices.
 *  - coast_guild    «العنبر الرمادي» — an ambergris ring run by a captain who lost his boat.
 *  - highland_clans «ماء المدرجات» — upper and lower terraces feud over one spring.
 *  - oasis_league   «العين الأم» — the League's spring is failing: new palms upstream, silt below.
 *  - sand_tribes    «روضة الحقّين» — two camps and an old deed claim the same rain meadow.
 *  - incense_south  «عهد الملح» — salt carriers refuse the salt tax while the road wells stand dry.
 *  - cameleers      «سوق النتاج» — a disputed white she-camel at the guild's breeding fair.
 *  - road_wardens   «الغزاة الجياع» — the Wardens hunt raiders who turn out to be herders who lost their well.
 *  - scribes        «الأطلس الضائع» — the guild's great atlas, pawned by a grieving heir.
 *  - money_changers «السفاتج المزوّرة» — forged bills of exchange, and the copyist who made them.
 *  - weavers        «شحّ النيلة» — the dye shortage and the search for another blue.
 *  - wolves         «صلح الذئب» — the Wolf Band offers a truce, at a price the Wardens won't like.
 *
 * Chain events can fire on the road or at a stop, so they avoid {node} and arrive by messenger or visitor.
 * Rival names may be women or houses, so {rival} is only used as «وكيل {rival}» / "{rival}'s steward".
 */

// ============================================================================ GREAT MARKET
private val GREAT_MARKET_ARC: List<EventDef> = listOf(
    event("fac_great_market_1", Trigger.TOWN) {
        title("رواق الأمناء", "The Wardens' Gallery")
        text("في رواق الأمناء المقنطر يصيح كاتب: «من عنده كلمة في ميزان الميثاق فليتقدّم!». الأمناء منقسمون هذا الموسم: الأمينة لطيفة، حافظة الدفاتر، تريد أن يُمنح الميثاق بالأرقام وحدها، والأمين العجوز منصور يقول: «الميثاق أمانة، يُوزن معه الاسم لا الكيس». وفي آخر الرواق يهمس وكيل {rival} في كل أذن تصغي إليه.",
            "In the arcaded gallery of the Wardens a clerk calls out: “Anyone with a word on how the charter is weighed, step forward!” The Wardens are split this season. Latifa, keeper of the ledgers, wants the charter granted on numbers alone. Old Mansour objects: “A charter is a trust. Weigh the name, not just the purse.” At the back of the gallery, {rival}'s steward is whispering into any ear that will hold still.")
        cond(territory("great_market"), nodeKind(NodeKind.GREAT_MARKET, NodeKind.CITY), maxDay(115))
        weight = 12.0
        art = "town"
        choice("نتكلم في صف الدفاتر", "Speak up for the ledgers") {
            outcome("أومأت لطيفة دون أن ترفع قلمها: «الأرقام لا تجامل أحدًا. سأبعث إليك حين تنعقد الجلسة».", "Latifa nodded without lifting her pen. “Numbers flatter no one. I'll send for you when the session sits.”") {
                flag("fac_gm_ledger"); rep("great_market", 3); chain("fac_great_market_2", 5)
            }
        }
        choice("نتكلم في صف السمعة", "Speak up for a good name") {
            outcome("ابتسم منصور ابتسامة جدّ رأى حفيده يمشي أول خطوة: «يا ولد، كلامك ذهب. لا تغب عنّا».", "Mansour smiled like a grandfather watching a first step. “Lad, that was gold. Don't wander off.”") {
                flag("fac_gm_name"); rep("great_market", 3); chain("fac_great_market_2", 5)
            }
        }
        choice("نترك الأروقة لأصحاب الوسائد", "Leave the corridors to the cushioned") {
            outcome("الميثاق يُكسب على الدروب لا في الأروقة. خرجت إلى الشمس، وشعر رجالك أن الهواء صار أخف.", "Charters are won on the road, not in corridors. You stepped out into the sun, and the crew agreed the air felt lighter.") { morale(2) }
        }
    },
    event("fac_great_market_2", Trigger.CHAIN) {
        title("صرّة بعد العشاء", "A Purse After Supper")
        text("بعد العشاء يقترب من نارك رجل كثير الخواتم من بيت إقراض خاص، ويضع صرّة ثقيلة على البساط. «مية وخمسين دينار، بس قل للأمناء إن الميثاق يروح لمن يدفع أكبر ضمان للخزانة». ثم يضيف بهدوء غريب: «نص تجار المدينة مديونين لنا. إذا فاز الأقوى انسدّت الديون. وش الغلط في كذا؟»",
            "After supper a man with too many rings, from a private lending house, settles by your fire and sets down a heavy purse. “A hundred and fifty dinars. All you need do is tell the Wardens the charter should go to whoever pays the biggest guarantee into the treasury.” Then, oddly calm: “Half the merchants in the city owe us. If the strongest wins, the debts get paid. Where's the wickedness in that?”")
        art = "camp"
        choice("نرفض ونبلّغ الأمناء", "Refuse, and warn the Wardens") {
            outcome("رفع الرجل كتفيه ومضى. كتبت إلى الأمناء ما سمعت، حرفًا حرفًا.", "He shrugged and left. You wrote down for the Wardens every word you'd heard.") {
                flag("fac_gm_exposed"); rep("great_market", 2); rep("money_changers", -2); chain("fac_great_market_3", 4)
            }
        }
        choice("نأخذ الصرّة دليلًا للأمينة لطيفة", "Take the purse as evidence for Latifa") {
            requires(flag("fac_gm_ledger"))
            outcome("ابتسم الرجل ظانًّا أنه اشتراك. في الصباح عدّت لطيفة الدنانير، ونسخت ختم بيت الإقراض عن الصرّة.", "He smiled, thinking he'd bought you. In the morning Latifa counted the coins and copied the lending house's seal off the purse.") {
                flag("fac_gm_exposed"); flag("fac_gm_evidence"); chain("fac_great_market_3", 4)
            }
        }
        choice("نأخذ الصرّة ونسكت", "Pocket the purse and say nothing") {
            outcome("الصرّة ثقيلة دافئة، والضمير خفيف... حتى الآن على الأقل.", "The purse is heavy and warm, and your conscience light. For now, anyway.") {
                gold(150); flag("fac_gm_bought"); chain("fac_great_market_3", 4)
            }
        }
        choice("نصرفه ونغسل أيدينا من الأمر", "Send him off and wash our hands of it") {
            outcome("صرفته بأدب. سياسة الأروقة ليست تجارتك، والميثاق سيُكسب على الدروب أو لا يُكسب.", "You showed him out politely. Gallery politics isn't your trade; the charter will be won on the road or not at all.")
        }
    },
    event("fac_great_market_3", Trigger.CHAIN) {
        title("شهادة للأمناء", "Testimony for the Wardens")
        text("يلحق بك كاتب من كتّاب السوق ومعه دواة وقلم ورقّ مختوم: الأمناء يسمعون أصوات الدروب أينما كانت، وقد جاء ليدوّن شهادتك ويحملها إلى الجلسة. يبري قلمه بعناية، ثم يقول: «تكلم على مهلك يا طويل العمر، اللي تقوله بيُقرأ قدام الأمناء كلهم، وقدام وكيل {rival} بعد».",
            "A Market scribe catches up with you, carrying an inkwell, a pen and sealed parchment. The Wardens hear the voices of the road wherever they happen to be, and he has come to take down your testimony and carry it to the session. He trims his pen with care. “Take your time. Every word will be read out before all the Wardens, and before {rival}'s steward too.”")
        art = "road"
        choice("نشهد للدفاتر بالأرقام", "Testify for the ledgers, with figures") {
            requires(flag("fac_gm_ledger"))
            check(Skill.TRADE, 3)
            success("أمليت أرقامًا لا تُرد: من ربح بالدفاتر ربح بعرقه. هزّ الكاتب رأسه وهو يكتب.", "You dictated figures nobody could argue with: whoever profits by honest books profits by honest sweat. The scribe nodded as he wrote.") { flag("fac_gm_strong"); rep("great_market", 4); chain("fac_great_market_4", 6) }
            failure("تشابكت الأرقام في فمك. دوّنها الكاتب كما هي، بأمانة مؤلمة.", "The figures tangled on your tongue. The scribe wrote them down exactly as spoken, with painful fidelity.") { rep("great_market", 1); chain("fac_great_market_4", 6) }
        }
        choice("نشهد للسمعة بالحكايات", "Testify for good names, with stories") {
            requires(flag("fac_gm_name"))
            check(Skill.LORE, 3)
            success("حكيت عن تاجر ربح ثروة وخسر اسمه فلم يجد من يقرضه رغيفًا. توقف قلم الكاتب لحظة، ثم أسرع.", "You told of a merchant who won a fortune, lost his name, and couldn't borrow a loaf. The scribe's pen paused, then hurried on.") { flag("fac_gm_strong"); rep("great_market", 4); chain("fac_great_market_4", 6) }
            failure("طالت الحكاية حتى نعس الكاتب. دوّن الخلاصة، وأظنه نسي نصفها.", "The tale ran so long the scribe nodded off. He took down the gist, and probably lost half of it.") { rep("great_market", 1); chain("fac_great_market_4", 6) }
        }
        choice("نشهد للمزاد كما دُفع لنا", "Argue for the auction, as paid") {
            requires(flag("fac_gm_bought"))
            outcome("قلت إن الخزانة الممتلئة خير للجميع. دوّن الكاتب كلامك دون أن ينظر في عينيك.", "You said a full treasury serves everyone. The scribe wrote it down without once meeting your eye.") { rep("money_changers", 3); rep("great_market", -2); chain("fac_great_market_4", 6) }
        }
        choice("نقول الحق ببساطة: الاثنان معًا", "Say it plainly: weigh both") {
            outcome("قلت إن الكيس بلا اسم مخيف، والاسم بلا كيس جائع. ضحك الكاتب وكتبها بخط أكبر.", "You said a purse without a name is frightening and a name without a purse goes hungry. The scribe laughed and wrote it in larger letters.") { rep("great_market", 2); chain("fac_great_market_4", 6) }
        }
    },
    event("fac_great_market_4", Trigger.CHAIN) {
        title("همس السوق", "Whispers in the Souk")
        text("رسول من الأمناء يحمل خبرًا يتطاير في أزقة السوق: أمسك الحرس بدفتر بيت الإقراض، وفيه أسماء من قبضوا صررًا قبل الجلسة. صاحب الخواتم يقسم أنه كان يقرض لا يرشو، وأن موكّله الأكبر هو وكيل {rival}. الأمناء يريدون أن يعرفوا من يقف أين، ومنصور يكتب في ذيل الرسالة: «اليوم يبين الرجال».",
            "A Wardens' messenger brings news that is flying round the souk: the guards have seized the lending house's ledger, and it lists everyone who took a purse before the session. The man with the rings swears he was lending, not bribing, and that his biggest client is {rival}'s steward. The Wardens want to know who stands where, and Mansour has added a line at the bottom: “Today we find out who's who.”")
        art = "market"
        choice("نواجه وكيل {rival} أمام الأمناء", "Confront {rival}'s steward before the Wardens") {
            requires(flag("fac_gm_exposed"))
            check(Skill.TRADE, 3)
            success("سألته عن ديونه أمام الجميع، فتلعثم في الجواب الثالث. الرواق كله سمع ما لم يُقل.", "You asked about his debts in front of everyone, and he stumbled over the third answer. The whole gallery heard what went unsaid.") { flag("fac_gm_shamed"); rep("great_market", 3); chain("fac_great_market_5", 5) }
            failure("كان الوكيل أبرد منك أعصابًا، وردّ كل سؤال بابتسامة. خرجت متعادلًا، وهذا لا يكفي.", "The steward had cooler nerves and met every question with a smile. You came out even, which isn't enough.") { rep("great_market", -1); chain("fac_great_market_5", 5) }
        }
        choice("نسلّم ختم الصرّة إلى لطيفة", "Hand Latifa the seal from the purse") {
            requires(flag("fac_gm_evidence"))
            outcome("طابقت لطيفة الختم بدفتر بيت الإقراض، ثم أغلقت الدفتر بصوت سمعه السوق كله.", "Latifa matched the seal against the lending ledger, then shut the book with a thump the whole souk heard.") { flag("fac_gm_shamed"); rep("great_market", 4); chain("fac_great_market_5", 5) }
        }
        choice("نعترف ونردّ الصرّة", "Confess and return the purse") {
            requires(flag("fac_gm_bought"))
            outcome("رددت الدنانير كاملة أمام منصور. نظر إليك طويلًا ثم قال: «الرجوع عن الغلط نص الأمانة».", "You returned every coin in front of Mansour. He looked at you a long while. “Owning a mistake is half of honesty.”") { gold(-150); flag("fac_gm_confessed"); rep("great_market", -3); chain("fac_great_market_5", 5) }
        }
        choice("ندع الأمناء يحسمون الأمر", "Let the Wardens settle it") {
            outcome("بقيت مع بضاعتك وتركت الرواق يغلي بلا صوتك. السوق يحفظ الصامتين أيضًا، لكن بخط أصغر.", "You stayed with your goods and let the gallery boil without you. The souk remembers the quiet ones too, in smaller writing.") { chain("fac_great_market_5", 5) }
        }
    },
    event("fac_great_market_5", Trigger.CHAIN) {
        title("ختم الميثاق", "The Charter Seal")
        text("يصل منادي الأمناء ومعه لفافة بختم السوق الكبير: الميثاق هذا الموسم يُوزن بالدفاتر والسمعة معًا، وبيت الإقراض مُنع من الرواق إلى آخر الموسم. وفي ذيل اللفافة سطور بأسماء من أعانوا الأمناء ومن خذلوهم. المنادي يطويها ببطء ويقول: «الأمناء ما ينسون. السؤال: وش تبي تاخذ منهم؟»",
            "The Wardens' crier arrives with a scroll under the seal of the Great Market: this season the charter will be weighed by ledgers and good name together, and the lending house is barred from the gallery until the season ends. At the foot of the scroll are names: those who helped the Wardens, and those who let them down. The crier rolls it up slowly. “The Wardens don't forget. The question is what you'll take from them.”")
        art = "town"
        choice("نقبل شكر الأمناء في الرواق المفتوح", "Accept the Wardens' thanks in the open gallery") {
            requires(flag("fac_gm_shamed"))
            outcome("قام الأمناء لك وقوفًا، وكتب منصور بيده كتاب تعريف يفتح أبواب المجالس. بيوت الصرف تعبس، والسوق كله يعرف اسمك.", "The Wardens rose to their feet for you, and Mansour wrote in his own hand a letter of introduction that opens any majlis. The money-houses scowl; the whole Market knows your name.") {
                rep("great_market", 15); rep("money_changers", -8); renown(8); item("letter_of_introduction")
            }
        }
        choice("نقبل براءة لطيفة وعقدها", "Accept Latifa's writ and her contract") {
            requires(flag("fac_gm_strong"))
            outcome("ختمت لطيفة براءة النقابة باسمك، ووضعت في يدك دفاتر الأسعار لتحملها: «من شهد بأمانة يحمل بأمانة».", "Latifa sealed a guild writ in your name and put the price ledgers in your hands to carry. “Whoever testifies honestly carries honestly.”") {
                item("guild_writ"); rep("great_market", 10); rep("money_changers", -4); offerContract("market_ledgers")
            }
        }
        choice("نقبض صرّة بيت الإقراض الثانية", "Collect the lending house's second purse") {
            requires(flag("fac_gm_bought"), noFlag("fac_gm_confessed"))
            outcome("دسّ لك صاحب الخواتم صرّة أخرى «على حسن التعاون». الصرّة دافئة، لكن نظرات الأمناء صارت باردة جدًا.", "The man with the rings slipped you another purse “for your kind cooperation”. It's warm, but the Wardens' looks have turned very cold indeed.") {
                gold(120); rep("great_market", -12); rep("money_changers", 6)
            }
        }
        choice("نسمع الحكم ونعود إلى التجارة", "Hear the ruling and get back to trading") {
            outcome("الحكم عادل، والسوق هادئ، وفي يد المنادي عقد لمن يرافق سفير الأمناء. وهمس لك بخبر عن الأسعار وهو يغادر.", "The ruling is fair, the Market calm, and the crier holds a contract for whoever escorts the Wardens' envoy. On his way out he whispers some price news, too.") {
                rep("great_market", 5); rumor(); offerContract("envoy_escort")
            }
        }
    },
)

// ============================================================================ PEARL-DIVERS' GUILD
private val COAST_GUILD_ARC: List<EventDef> = listOf(
    event("fac_coast_guild_1", Trigger.TOWN) {
        title("العنبر الرمادي", "Grey Gold")
        text("على رصيف {node} يزمجر النوخذة جاسم، وكيل طوائف الغوص: عنبر رمادي يُباع في أسواق الداخل بلا ختم الطائفة. «العنبر لنا، والبحر شاهد!» يعد بمكافأة لمن يدلّه على العصابة. وخلفه، عند شباك الصيد، تقول أرملة صياد بصوت خافت: «الطائفة تشتري العنبر من الشاطئ بتراب الفلوس. اللي يدفع زين ما هو حرامي... يمكن».",
            "On the quay of {node}, Captain Jasim of the divers' guild is fuming: grey ambergris is turning up in inland markets without the guild's seal. “Ambergris is ours, and the sea is our witness!” He promises a reward for word of the ring. Behind him, by the fishing nets, a fisherman's widow murmurs: “The guild buys beach ambergris for pocket dust. Whoever pays fairly isn't a thief. Probably.”")
        cond(territory("coast_guild"), nodeKind(NodeKind.PORT, NodeKind.TOWN), maxDay(115))
        weight = 12.0
        art = "coast"
        choice("نتعهد بعون الطائفة", "Pledge to help the guild") {
            outcome("صافحك جاسم بكف خشنة من الحبال: «عيونك على الطريق، وعيوننا على البحر».", "Jasim shook your hand with a palm rough from rope. “Your eyes on the road, ours on the sea.”") {
                flag("fac_cg_guild"); rep("coast_guild", 3); chain("fac_coast_guild_2", 5)
            }
        }
        choice("نسمع ما عند الأرملة", "Hear the widow out") {
            outcome("حكت عن رجال يلقطون العنبر من الشاطئ عند الفجر، وعن نوخذة قديم يدفع لهم خمسة أضعاف. «اسأل عن حزّاع، إن كنت منصف».", "She told of folk who comb the beach at dawn for ambergris, and an old captain who pays them five times the guild's price. “Ask for Hazza, if you're the fair sort.”") {
                flag("fac_cg_widow"); chain("fac_coast_guild_2", 5)
            }
        }
        choice("للبحر أهله، ولنا البر", "The sea has its people; we have the land") {
            outcome("تركت المرفأ لنزاعاته. رائحة السمك المجفف تلاحقك نصف يوم، لكن المشاكل لم تلحقك.", "You left the port to its quarrels. The smell of dried fish followed you half a day; the trouble didn't.")
        }
    },
    event("fac_coast_guild_2", Trigger.CHAIN) {
        title("قارب بلا فانوس", "A Boat Without a Lantern")
        text("يلحق بقافلتك صبي حافي القدمين، مبلول الثوب من الطريق الساحلي. يحمل كلمتين: سفينة صغيرة بلا فانوس تفرغ جرارًا عند خور قرب السبخة كل ليلة محاق، والنوخذة حزّاع نفسه سمع أن في الدرب تاجرًا يسمع قبل أن يحكم، ويريد أن يلقاه. الصبي يلهث: «قل لي وش أرد عليهم، ترى لازم أرجع قبل المد».",
            "A barefoot boy catches up with your caravan, his robe still damp from the coast road. He carries two pieces of news: a small boat with no lantern unloads jars at a creek by the salt flats every moonless night, and Captain Hazza himself has heard there's a trader on the road who listens before judging, and wants to meet. The boy pants: “Tell me what to say. I've got to be back before the tide.”")
        art = "coast"
        choice("نرصد الخور ونعدّ الجرار", "Watch the creek and count the jars") {
            requires(flag("fac_cg_guild"))
            check(Skill.NAVIGATION, 3)
            success("كمنت بين أعواد القصب حتى الفجر، وعددت أربعين جرة وعرفت الدرب الذي سلكته. هذا دليل لا يُرد.", "You lay among the reeds till dawn, counted forty jars, and learned which track they took inland. That's proof no one can wave away.") { flag("fac_cg_proof"); chain("fac_coast_guild_3", 4) }
            failure("تعثّر جمل في الطين فانطفأت المشاعل على القارب. رأوك قبل أن تراهم.", "A camel floundered in the mud and every torch on the boat went dark. They saw you before you saw them.") { morale(-3); chain("fac_coast_guild_3", 4) }
        }
        choice("نقبل لقاء النوخذة حزّاع", "Agree to meet Captain Hazza") {
            requires(flag("fac_cg_widow"))
            outcome("ابتسم الصبي وانطلق راكضًا. «بيجيك بنفسه. تراه ما يحب الأسئلة الطويلة».", "The boy grinned and sprinted off. “He'll come himself. He doesn't like long questions, mind.”") { flag("fac_cg_hazza"); chain("fac_coast_guild_3", 4) }
        }
        choice("نبعث بما نعرف إلى الطائفة", "Send what we know to the guild") {
            outcome("كتبت لجاسم رسالة قصيرة، وأعطيت الصبي تمرًا للطريق. الطائفة ستعرف، وأنت ستعرف ما تفعله الطائفة.", "You wrote Jasim a short note and gave the boy dates for the road. The guild will know, and you'll learn what the guild does with it.") { flag("fac_cg_informed"); rep("coast_guild", 2); chain("fac_coast_guild_3", 4) }
        }
        choice("نصرف الصبي ونمضي", "Send the boy home and ride on") {
            outcome("أعطيته ماءً وقلت له إن قافلتك لا شأن لها بالعنبر. ركض نحو البحر، وانتهت القصة عندك.", "You gave him water and told him your caravan has no business with ambergris. He ran back towards the sea, and the story ended there for you.") { water(-1) }
        }
    },
    event("fac_coast_guild_3", Trigger.CHAIN) {
        title("حجة النوخذة", "The Captain's Case")
        text("في المساء يجلس عند نارك رجل أشيب بيدين مشققتين من الملح. «أنا حزّاع. كان عندي سفينة وثلاثين غوّاص، أكلها الموج قبل سنتين، والطائفة ما عوّضت مسمار». يقول إن لاقطي الشاطئ أرامل وشيّاب، وإن عطّاري الجنوب يدفعون لهم ثمنًا يُطعم بيتًا. ثم يُخرج جرة مختومة: «تحملها للداخل؟ لك ربع ثمنها».",
            "That evening a grey-haired man with salt-cracked hands sits down at your fire. “I'm Hazza. I had a boat and thirty divers until the waves took her two years back, and the guild didn't replace so much as a nail.” He says his beachcombers are widows and old men, and that the southern perfumers pay them enough to feed a household. Then he produces a sealed jar. “Carry it inland? A quarter of its price is yours.”")
        art = "camp"
        choice("نحمل جرته مقابل حصة", "Carry his jar for a cut") {
            outcome("دفع لك حزّاع مقدّمًا، وأخذ الجرة رجل آخر عند أول بئر. لم تلمس العنبر، لكنك صرت منهم.", "Hazza paid you up front, and another man collected the jar at the first well. You never touched the ambergris, but now you're one of them.") { gold(120); flag("fac_cg_carrier"); rep("coast_guild", -3); chain("fac_coast_guild_4", 5) }
        }
        choice("نريه عدد جراره: الأمر انكشف", "Show him the jar count: it's over") {
            requires(flag("fac_cg_proof"))
            outcome("قرأت عليه الأرقام والدروب. سكت طويلًا، ثم قال: «ما بقى إلا الكلام مع الطائفة، أو الهرب».", "You read him the numbers and the tracks. He was silent a long while. “Then it's talk to the guild, or run.”") { flag("fac_cg_pressed"); chain("fac_coast_guild_4", 5) }
        }
        choice("نقترح أن يعرض قضيته على الطائفة", "Suggest he take his case to the guild") {
            check(Skill.TRADE, 3)
            success("أقنعته أن سعرًا عادلًا للاقطين خير له من مطاردة لا تنتهي. «إن ضمنت لي الأمان، أجلس معهم».", "You convinced him a fair price for the beachcombers beats an endless chase. “Guarantee my safety and I'll sit with them.”") { flag("fac_cg_parley"); chain("fac_coast_guild_4", 5) }
            failure("ضحك بمرارة: «الطائفة تسمع الموج قبل ما تسمعني». لكنه لم يرفض تمامًا.", "He laughed bitterly. “The guild listens to the waves before it listens to me.” But he didn't quite say no.") { chain("fac_coast_guild_4", 5) }
        }
        choice("نسمعه ولا نعد بشيء", "Hear him out and promise nothing") {
            outcome("شرب قهوتك وشكرك على الإصغاء. «قليل اللي يسمعون للآخر»، قال، وذاب في العتمة.", "He drank your coffee and thanked you for listening. “Few hear a man out to the end,” he said, and melted into the dark.") { chain("fac_coast_guild_4", 5) }
        }
    },
    event("fac_coast_guild_4", Trigger.CHAIN) {
        title("خور المحاق", "The Creek at New Moon")
        text("رسالتان في يوم واحد: الطائفة ستداهم خور العصابة ليلة المحاق، وجاسم يجمع الرجال والعصي. ومعها خبر عن عطّارة اسمها غالية، تقدّر العنبر للطائفة وللمهرّبين معًا، تقول إن أحدًا لن يكسب شيئًا من عظم مكسور. «لو جلسوا على الرمل ساعة، وفّروا على الكل موسمًا من العداوة». الليلة قريبة، والقرار عندك.",
            "Two messages in one day. The guild will raid the ring's creek on the moonless night, and Jasim is gathering men and cudgels. With it comes word from a perfumer named Ghalia, who grades ambergris for guild and smugglers alike: nobody profits from a broken bone. “If they sat on the sand for one hour, they'd spare everyone a season of feuding.” The night is close, and the choice is yours.")
        art = "coast"
        choice("نحذّر حزّاع ليخلي الخور", "Warn Hazza to clear the creek") {
            requires(flag("fac_cg_carrier"))
            outcome("وصل تحذيرك قبل الطائفة بساعة. وجد جاسم خورًا فارغًا وآثار أقدام تضحك عليه.", "Your warning beat the guild by an hour. Jasim found an empty creek and footprints that seemed to laugh at him.") { flag("fac_cg_warned"); rep("coast_guild", -5); chain("fac_coast_guild_5", 6) }
        }
        choice("نجمع الطرفين على الرمل مع غالية", "Bring both sides to the sand, with Ghalia") {
            requires(anyOf(flag("fac_cg_parley"), flag("fac_cg_pressed")))
            check(Skill.TRADE, 3)
            success("جلس جاسم وحزّاع متقابلين، وغالية بينهما تزن كل قطعة بأمانة. عند الفجر كان هناك سعر جديد للاقطين، وما انكسر عظم.", "Jasim and Hazza sat facing each other with Ghalia between them, weighing every lump honestly. By dawn there was a new beach price, and not one broken bone.") { flag("fac_cg_deal"); rep("coast_guild", 4); chain("fac_coast_guild_5", 6) }
            failure("ارتفعت الأصوات حتى غطّت الموج، وانفض المجلس. داهمت الطائفة الخور في الليلة نفسها بدونك.", "Voices rose over the surf and the meeting broke up. The guild raided the creek that same night without you.") { chain("fac_coast_guild_5", 6) }
        }
        choice("نركب مع رجال الطائفة", "Ride with the guild's men") {
            outcome("وصلتم الخور في الظلام، لكن حرس العصابة لم يكونوا أرامل ولا شيّابًا. لا مفر من العراك.", "You reached the creek in the dark, but the ring's guards were neither widows nor old men. There's no avoiding a scuffle.") { flag("fac_cg_rode"); rep("coast_guild", 4); encounter("smugglers_gang"); chain("fac_coast_guild_5", 6) }
        }
        choice("نبقى مع إبلنا وندع المد يقرر", "Stay with the camels and let the tide decide") {
            outcome("نمت ليلتك قرب إبلك، وسمعت من بعيد صياحًا ثم سكونًا. في الصباح جاءت الأخبار متضاربة.", "You slept beside your camels and heard distant shouting, then silence. By morning the rumours contradicted each other.") { chain("fac_coast_guild_5", 6) }
        }
    },
    event("fac_coast_guild_5", Trigger.CHAIN) {
        title("دفتر الطائفة", "The Guild's Ledger")
        text("يصل رسول المرفأ بكيس مختوم بالشمع الأزرق وأخبار الساحل كلها: العصابة تفرّقت أو تصالحت، وعطّارو الجنوب يشكون غلاء العنبر، والنوخذة جاسم يكتب في دفتر الطائفة أسماء من وقف معها ومن وقف ضدها. وفي آخر الرسالة سطر بخط آخر: «غالية العطّارة تسأل عنك. تقول إن أنفها يعرف التاجر الصادق».",
            "A messenger from the port arrives with a pouch sealed in blue wax and all the coastal news: the ring has scattered or made peace, the southern perfumers grumble that ambergris has turned dear, and Captain Jasim is writing in the guild's ledger who stood with the guild and who didn't. The last line is in another hand: “Ghalia the perfumer asks after you. She says her nose knows an honest trader.”")
        art = "sea"
        choice("نشهد عقد سعر الشاطئ الجديد", "Witness the new beach-price pact") {
            requires(flag("fac_cg_deal"), lacksCrew("ghalia"))
            outcome("سُجّل العقد باسمك شاهدًا، وأقفلت غالية دكانها ولحقت بقافلتك: «أبي أشم دروبًا ما شممتها». عطّارو الجنوب لن يحبّوا الأسعار الجديدة.", "The pact was recorded with you as witness, and Ghalia shut her shop and joined your caravan: “I want to smell roads I've never smelled.” The southern perfumers won't love the new prices.") {
                rep("coast_guild", 12); rep("incense_south", -6); recruit("ghalia")
            }
        }
        choice("نقبل مكافأة الطائفة", "Accept the guild's reward") {
            requires(anyOf(flag("fac_cg_rode"), flag("fac_cg_deal")))
            outcome("قدّم لك جاسم مرايا إشارة من مرايا السفن: «إذا لمعت على الساحل، عرفت كل سفينة إنك منّا». الجنوب يعبس على عنبره الضائع.", "Jasim presented you with a set of ships' signal mirrors. “Flash these on the coast and every boat will know you're one of us.” The south sulks over its lost ambergris.") {
                rep("coast_guild", 15); rep("incense_south", -8); item("signal_mirrors")
            }
        }
        choice("نقبل شكر حزّاع", "Accept Hazza's thanks") {
            requires(flag("fac_cg_warned"))
            outcome("أرسل حزّاع صرّة وجرارًا مختومة تحفظ ما فيها من الرطوبة والعيون. الطائفة شطبت اسمك من دفترها، والجنوب يبتسم لك.", "Hazza sent a purse and a set of sealed jars that keep their contents safe from damp and prying eyes. The guild has struck your name from its ledger; the south smiles on you.") {
                gold(150); item("sealed_jars"); rep("coast_guild", -10); rep("incense_south", 6)
            }
        }
        choice("نأخذ أخبار الساحل ونمضي", "Take the coastal news and move on") {
            outcome("شكرت الرسول وأكرمته. وقبل أن يرحل همس لك بما سيحدث لأسعار خيرات البحر.", "You thanked the messenger and fed him well. Before leaving he whispered what's about to happen to the price of sea goods.") {
                rep("coast_guild", 4); rumor(GoodCategory.SEA, true)
            }
        }
    },
)

// ============================================================================ HIGHLAND CLANS
private val HIGHLAND_CLANS_ARC: List<EventDef> = listOf(
    event("fac_highland_clans_1", Trigger.ARRIVAL) {
        title("الساقية اليابسة", "The Dry Channel")
        text("عند وصولك تجد رجال المدرجات السفلى يكسرون الحجارة عند ساقية يابسة، وأم صالح، كبيرتهم، تشير إلى الأعلى: «أهل العالية سدّوا الماء علينا». فوقهم على الحافة يقف شبان العالية بعصيّهم يتفرجون. لم يُضرب أحد بعد، لكن الهواء مشدود كوتر ربابة. والطرفان يلتفتان إلى الغريب: «تعال شوف بعينك، وقل الحق».",
            "As you arrive, men from the lower terraces are breaking stones at a dry channel, and their elder, Umm Saleh, points uphill: “The upper folk have blocked our water.” Above them on the ridge, the upper terrace youths stand watching with their sticks. Nobody has been struck yet, but the air is as taut as a rababa string. Both sides turn to the stranger: “Come and see for yourself, and tell the truth.”")
        cond(territory("highland_clans"), maxDay(115))
        weight = 12.0
        art = "mountain"
        choice("نصعد إلى العالية ونسمع حجتهم", "Climb up and hear the upper folk") {
            outcome("استقبلك شبان العالية بقهوة وحذر. «اسمع منّا قبل ما تحكم، يا ضيف».", "The upper youths greeted you with coffee and caution. “Hear us out before you judge, guest.”") {
                flag("fac_hc_upper"); chain("fac_highland_clans_2", 4)
            }
        }
        choice("نجلس مع كبار المدرجات السفلى", "Sit with the lower terrace elders") {
            outcome("فرشت أم صالح حصيرة تحت شجرة عرعر، وبدأت الحكاية من أيام جدّها.", "Umm Saleh spread a mat under a juniper and began the story from her grandfather's day.") {
                flag("fac_hc_lower"); chain("fac_highland_clans_2", 4)
            }
        }
        choice("نسقي شتلات السفلى من قِربنا", "Water the lower seedlings from our skins") {
            requires(waterAtLeast(15))
            outcome("سقيت الشتلات الذابلة بيدك، وسكتت العصي فوق الحافة لحظة. حتى شبان العالية أومأوا.", "You watered the wilting seedlings by hand, and even the sticks on the ridge went still. The upper youths nodded too.") {
                water(-8); rep("highland_clans", 4); flag("fac_hc_lower"); chain("fac_highland_clans_2", 4)
            }
        }
        choice("خصومات الماء أطول عمرًا من القوافل", "Water feuds outlive caravans") {
            outcome("حيّيت الطرفين ومضيت. بعض العُقد لا يحلّها عابر سبيل في يوم واحد.", "You greeted both sides and moved on. Some knots aren't for a passing stranger to untie in a day.")
        }
    },
    event("fac_highland_clans_2", Trigger.CHAIN) {
        title("شيخان ونبع واحد", "Two Elders, One Spring")
        text("وفدان يصلان إلى مخيمك في يوم واحد. الشيخ مفرّح من العالية يقول: «السيل أكل مدرجاتنا، بنيناها أعلى، وشتلات البن تبي الماء موسمين بس». وأم صالح من السفلى تقول: «نيلتنا لصبّاغي السراة، ولو جفّت أخلفنا الوعد». كل واحد منهما ينظر إليك كأنك الميزان. وعلى الجبل تتجمع غيوم لا تمطر.",
            "Two delegations reach your camp on the same day. Sheikh Mufarrih of the upper terraces says: “The flood ate our terraces. We rebuilt them higher, and the coffee seedlings need the water for two seasons, that's all.” Umm Saleh of the lower terraces says: “Our indigo is promised to the highland dyers. If it withers, we break our word.” Each looks at you as if you were the scales. Over the mountain, clouds gather and refuse to rain.")
        art = "mountain"
        choice("نطلب من العالية جدولًا للسقي", "Ask the upper folk for a watering rota") {
            requires(flag("fac_hc_upper"))
            check(Skill.TRADE, 3)
            success("قبل مفرّح أن يطلق الماء ليلًا للسفلى. «الليل لهم والنهار لنا، وما يضيع عرق أحد».", "Mufarrih agreed to release the water downhill at night. “Nights for them, days for us, and nobody's sweat goes to waste.”") { flag("fac_hc_rota"); chain("fac_highland_clans_3", 5) }
            failure("رأى مفرّح في الجدول اعترافًا بالذنب، فرفض وانصرف غاضبًا.", "Mufarrih heard a rota as an admission of guilt, refused, and left in a huff.") { flag("fac_hc_bitter"); chain("fac_highland_clans_3", 5) }
        }
        choice("نقترح على السفلى زرعًا أقل عطشًا", "Suggest the lower folk plant something less thirsty") {
            requires(flag("fac_hc_lower"))
            check(Skill.LORE, 3)
            success("ذكّرت أم صالح أن البن يشرب أقل من النيلة، وأن أهل العالية يبيعون الشتلات. فكّرت طويلًا ثم ابتسمت.", "You reminded Umm Saleh that coffee drinks less than indigo, and the upper folk sell seedlings. She thought a long while, then smiled.") { flag("fac_hc_swap"); chain("fac_highland_clans_3", 5) }
            failure("«تبينا نترك زرع أجدادنا؟» قالتها بحدة أسكتت المجلس.", "“You want us to abandon our grandfathers' crop?” Her tone silenced the gathering.") { flag("fac_hc_bitter"); chain("fac_highland_clans_3", 5) }
        }
        choice("نقترح استدعاء حكم محايد", "Propose sending for a neutral arbiter") {
            outcome("اتفق الطرفان على حكيم عجوز من سراة بعيدة، لكن من يوصله؟ نظر الجميع إلى إبلك.", "Both sides agreed on an old sage from a distant ridge. But who will fetch him? Every eye turned to your camels.") {
                flag("fac_hc_arbiter"); offerContract("elder_escort"); chain("fac_highland_clans_3", 5)
            }
        }
        choice("ندعهم وشأنهم", "Leave them to it") {
            outcome("قلت إن الجبل أعرف بأهله، ومضيت قبل أن ينزل المطر أو العصي.", "You said the mountain knows its own people best, and left before either the rain or the sticks came down.")
        }
    },
    event("fac_highland_clans_3", Trigger.CHAIN) {
        title("حجارة في الليل", "Stones in the Night")
        text("رسول لاهث يلحق بك: انهار سدّ العالية الجديد في الليل، وتدفق الماء كله نحو السفلى. شبان العالية يقولون إن أهل السفلى هدموه، وشبان السفلى يقسمون إنهم كانوا نيامًا. العصي ارتفعت هذه المرة، والكبار يحاولون الإمساك بالأكمام. «تكفى تعال»، يقول الرسول، «أنت الوحيد اللي ما له جهة».",
            "A breathless messenger catches up with you: the upper folk's new weir collapsed in the night, and all the water rushed downhill. The upper youths say the lower folk broke it; the lower youths swear they were asleep. This time the sticks are raised, and the elders are clutching at sleeves. “Please come,” the messenger begs. “You're the only one who isn't on a side.”")
        art = "mountain"
        choice("نفحص السدّ المنهار", "Examine the broken weir") {
            check(Skill.LORE, 3)
            success("الحجارة السفلى مأكولة بالماء من تحت، والطين لم يجف حين بُني. لا يد هدمته، بل العجلة. سكت الجميع.", "The bottom stones were undercut by the water, and the mortar was never allowed to dry. No hand broke it, only haste. Everyone fell silent.") { flag("fac_hc_truth"); chain("fac_highland_clans_4", 4) }
            failure("لم تجد ما يحسم الأمر، وكل طرف فسّر صمتك لصالحه.", "You found nothing conclusive, and each side read your silence in its own favour.") { morale(-2); chain("fac_highland_clans_4", 4) }
        }
        choice("يقف حارسنا بين الشبان", "Our guard stands between the youths") {
            requires(role(Role.GUARD))
            outcome("وقف حارسكم بين الصفّين بلا سلاح، وقال كلمة واحدة: «بس». نزلت العصي واحدة بعد الأخرى.", "Your guard stepped between the lines, unarmed, and said one word: “Enough.” The sticks came down one by one.") { flag("fac_hc_calm"); chain("fac_highland_clans_4", 4) }
        }
        choice("ندعو الجميع إلى القهوة", "Call everyone to coffee") {
            check(Skill.PROVISION, 2)
            success("فاحت رائحة الهيل فوق الصياح، ومن يمسك فنجانًا لا يمسك عصا. جلس الشبان، متجهمين لكن جالسين.", "The scent of cardamom rose over the shouting, and nobody holding a cup can hold a stick. The youths sat, scowling, but sitting.") { flag("fac_hc_calm"); food(-3); chain("fac_highland_clans_4", 4) }
            failure("احترقت القهوة وضحك الشبان منك، وهذا على الأقل أفضل من العراك.", "The coffee burned and the youths laughed at you, which is still better than a brawl.") { food(-3); chain("fac_highland_clans_4", 4) }
        }
    },
    event("fac_highland_clans_4", Trigger.CHAIN) {
        title("مجلس تحت العرعر", "Council Under the Juniper")
        text("يجتمع كبار العالية والسفلى تحت عرعرة عتيقة يقال إن أجدادهم تصالحوا تحتها مرة. الماء يجري الآن بلا نظام، والكل يعرف أن الصيف قريب. يطلب الشيخ مفرّح وأم صالح معًا أن يسمعوا رأي الضيف أولًا، فالغريب، كما يقول المثل عندهم، «يشوف الجبل كله، وإحنا نشوف مدرجاتنا بس».",
            "The elders of the upper and lower terraces gather under an ancient juniper where, they say, their grandfathers once made peace. The water now runs where it pleases, and everyone knows summer is coming. Sheikh Mufarrih and Umm Saleh both ask to hear the guest's view first, because a stranger, as their saying goes, “sees the whole mountain, while we only see our own terraces.”")
        art = "mountain"
        choice("نقترح سقي الليل والنهار", "Propose the night-and-day rota") {
            requires(flag("fac_hc_rota"))
            outcome("تذكّر الطرفان ما اتفقا عليه نصف اتفاق، فأتمّاه. حُفر الجدول على صخرة عند النبع.", "Both sides remembered the rota they'd half agreed, and finished agreeing it. The schedule was carved into a rock by the spring.") { flag("fac_hc_peace"); chain("fac_highland_clans_5", 6) }
        }
        choice("نقترح شتلات بنّ للسفلى", "Propose coffee seedlings for the lower terraces") {
            requires(flag("fac_hc_swap"))
            outcome("وعد مفرّح بشتلات مجانًا، وتركت أم صالح النيلة لمن يملك ماءً أكثر. صبّاغو السراة لن يفرحوا.", "Mufarrih promised free seedlings, and Umm Saleh left indigo to those with more water. The highland dyers won't be pleased.") { flag("fac_hc_peace"); flag("fac_hc_noindigo"); chain("fac_highland_clans_5", 6) }
        }
        choice("نقترح أن يبنوا السدّ معًا", "Propose they rebuild the weir together") {
            requires(anyOf(flag("fac_hc_truth"), flag("fac_hc_calm"), flag("fac_hc_arbiter")))
            outcome("حجر من العالية وحجر من السفلى، وطين يُترك حتى يجف. ضحك الشيخان وهما يتقاسمان أول حجر.", "A stone from the upper folk, a stone from the lower, and mortar left to dry properly. The two elders laughed as they shared the first stone.") { flag("fac_hc_peace"); chain("fac_highland_clans_5", 6) }
        }
        choice("ندع الكبار يتحاورون", "Let the elders talk it out") {
            outcome("جلست صامتًا حتى الغروب. خرجوا بهدنة لا صلح، والهدنة أحيانًا بداية.", "You sat silent until sunset. They emerged with a truce rather than a peace, and a truce is sometimes a beginning.") { flag("fac_hc_uneasy"); chain("fac_highland_clans_5", 6) }
        }
    },
    event("fac_highland_clans_5", Trigger.CHAIN) {
        title("عودة الماء", "The Water Returns")
        text("صبي من السراة يصل راكضًا وفي يده غصن عرعر أخضر، علامة الأخبار الطيبة عندهم. الماء يجري في السواقي مرة أخرى، والمدرجات العليا والسفلى خضراء معًا لأول مرة منذ السيل. يقول الصبي إن الشيخين ينتظران ردّك على دعوة، وإن عليا، بنت المدرجات التي تصعد الثنايا كأنها تنزل درجًا، تسأل عنك منذ أيام.",
            "A highland boy arrives at a run with a green juniper sprig in his hand, their sign for good news. Water is flowing in the channels again, and the upper and lower terraces are green together for the first time since the flood. The boy says both elders await your answer to an invitation, and that Alya, the terrace girl who climbs passes as if strolling downstairs, has been asking after you for days.")
        art = "mountain"
        choice("نقبل دلة القهوة من الشيخين", "Accept the elders' coffee set") {
            requires(flag("fac_hc_peace"), flag("fac_hc_noindigo"))
            outcome("دلّة نحاس وفناجين من بن السفلى الجديد، هدية من الطرفين معًا. السراة كلها تذكر اسمك، وصبّاغو النيلة يذكرونه بغير ذلك.", "A brass pot and cups for the lower terraces' first coffee, a gift from both clans together. The whole highland speaks your name; the indigo dyers speak it differently.") {
                item("coffee_set"); rep("highland_clans", 15); rep("weavers", -6)
            }
        }
        choice("نقبل شكر القبيلتين وصحبة عليا", "Accept the clans' thanks, and Alya's company") {
            requires(flag("fac_hc_peace"), lacksCrew("alya"))
            outcome("ودّعك الجبل بأهازيج، ولحقت بك عليا وحبات بنّ جدّها في جيبها: «أبي أشوف وش ورا الغيم».", "The mountain sent you off with songs, and Alya caught up with you, her grandfather's coffee beans in her pocket. “I want to see what's past the clouds.”") {
                rep("highland_clans", 12); renown(6); recruit("alya")
            }
        }
        choice("نعد بالعودة حين تهدأ النفوس", "Promise to return when tempers cool") {
            requires(anyOf(flag("fac_hc_uneasy"), flag("fac_hc_peace")))
            outcome("الماء يجري، والكبار يشكرونك على صبرك. وأخبرك تاجر بنّ بما ينتظر الأسعار بعد الجني.", "The water runs, and the elders thank you for your patience. A coffee trader tells you what's coming for prices after the harvest.") {
                rep("highland_clans", 6); rumor(GoodCategory.SPICE, true)
            }
        }
        choice("نشرب فنجانًا أخيرًا ونمضي", "Drink a last cup and ride on") {
            outcome("شربت فنجان الوداع، وحمّلك الشيوخ أمانة بنّهم إلى السهول البعيدة.", "You drank the farewell cup, and the elders entrusted you with their coffee for the far plains.") {
                rep("highland_clans", 4); offerContract("clan_coffee")
            }
        }
    },
)

// ============================================================================ OASIS LEAGUE
private val OASIS_LEAGUE_ARC: List<EventDef> = listOf(
    event("fac_oasis_league_1", Trigger.ARRIVAL) {
        title("العين تتنهّد", "The Spring Sighs")
        text("عند العين الكبيرة تُدلي الأمينة نورة، حارسة ماء الحلف، حبلًا معقودًا في الماء، ثم ترفعه وتعدّ العُقد بصوت خافت: ثلاث عُقد أقل من العام الماضي. المزارعون حولها صامتون، ونوبات السقي قصرت. تلتفت إليك: «القوافل تمشي في الوادي فوق، وإحنا ما نقدر نترك النخل. أحد يعطينا خبر وش اللي يشرب عيننا؟»",
            "At the great spring, Noura, the League's water-keeper, lowers a knotted rope into the pool, raises it, and counts the knots under her breath: three fewer than last year. The farmers around her say nothing; the watering turns have already been shortened. She turns to you: “Caravans travel the upper wadi, and we can't leave the palms. Will someone bring us word of what's drinking our spring?”")
        cond(territory("oasis_league"), nodeKind(NodeKind.OASIS, NodeKind.TOWN, NodeKind.WELL), maxDay(115))
        weight = 12.0
        art = "oasis"
        choice("نعرض أن نستطلع الوادي الأعلى", "Offer to scout the upper wadi") {
            outcome("رسمت لك نورة الوادي بعود على الرمل، وأوصتك أن تنظر إلى النخل قبل الماء.", "Noura sketched the wadi in the sand with a stick and told you to look at the palms before the water.") {
                flag("fac_ol_scout"); chain("fac_oasis_league_2", 5)
            }
        }
        choice("نعير الحلف سواعد رجالنا لتنظيف السواقي", "Lend our crew's arms to clear the channels") {
            outcome("نزل رجالك في الطين يومًا كاملًا، وخرجوا بأيدٍ متشققة وملاحظة غريبة: الطمي يأتي من تحت، لا من فوق.", "Your crew spent a whole day in the mud and came out with cracked hands and an odd observation: the silt comes from below, not above.") {
                days(1); rep("oasis_league", 3); flag("fac_ol_dig"); chain("fac_oasis_league_2", 5)
            }
        }
        choice("نملأ قربنا ونترك الحلف لهمّه", "Fill our skins and leave the League to its worries") {
            outcome("ملأت قربك من ماء ما زال عذبًا، ودعوت للعين بالعافية، ومضيت.", "You filled your skins from water that's still sweet, wished the spring well, and went on your way.") { water(6) }
        }
    },
    event("fac_oasis_league_2", Trigger.CHAIN) {
        title("النخيل الجديد", "The New Palms")
        text("الخبر يكتمل قطعة قطعة. فوق في الوادي، بستان نخل جديد لتاجر من السوق الكبير اسمه شاهين، وآباره العميقة تُنزح ليلًا ونهارًا. وتحت، في القنوات القديمة التي تحمل الماء إلى العين، طمي متراكم منذ جيل لم يلتفت إليه أحد. رسول من نورة يسأل: «وين تبي تدوّر أول؟ ترى الوقت يمشي، والعين ما تنتظر».",
            "The picture comes together piece by piece. Up the wadi there's a new palm plantation belonging to a Great Market merchant named Shaheen, and his deep wells are drawn day and night. Below, in the old underground channels that carry water to the spring, silt has piled up for a generation with nobody paying attention. A messenger from Noura asks: “Where do you want to dig first? Time's passing, and the spring won't wait.”")
        art = "oasis"
        choice("نزور بستان شاهين ونتحدث", "Visit Shaheen's plantation and talk") {
            requires(flag("fac_ol_scout"))
            outcome("استقبلك شاهين بكرم وقلق: وضع في البستان ثروة أهله كلها. «آباري حلال بقانون السوق، بس ما أبي أعطّش أحد».", "Shaheen received you warmly and anxiously: he's sunk his family's whole fortune into these palms. “My wells are lawful under Market law, but I don't want anyone going thirsty.”") { flag("fac_ol_shaheen"); chain("fac_oasis_league_3", 4) }
        }
        choice("نتتبع الطمي إلى أفواه القنوات", "Follow the silt to the channel mouths") {
            requires(flag("fac_ol_dig"))
            check(Skill.NAVIGATION, 3)
            success("وجدت فتحات القنوات القديمة تحت الرمل، نصفها مسدود. نصف عطش العين من هنا.", "You found the old channel shafts under the sand, half of them choked. Half the spring's thirst starts right here.") { flag("fac_ol_channel"); chain("fac_oasis_league_3", 4) }
            failure("تهت بين الفتحات يومًا كاملًا قبل أن تجد المسدود منها.", "You wandered among the shafts for a whole day before finding the blocked ones.") { days(1); flag("fac_ol_channel"); chain("fac_oasis_league_3", 4) }
        }
        choice("نعود بما نعرف إلى نورة", "Report back to Noura") {
            outcome("سجّلت نورة كل كلمة في دفتر الحلف. «الحلف يقرر بالعدل، بس العدل يبي معلومات».", "Noura recorded every word in the League's book. “The League decides fairly, but fairness needs facts.”") { rep("oasis_league", 2); chain("fac_oasis_league_3", 4) }
        }
        choice("هذا شأن الحلف لا شأننا", "This is the League's business, not ours") {
            outcome("أرسلت إلى نورة كلمة اعتذار وتمنيات طيبة. للعين أهلها، ولك دروبك.", "You sent Noura your apologies and good wishes. The spring has its people; you have your roads.")
        }
    },
    event("fac_oasis_league_3", Trigger.CHAIN) {
        title("دفتر التاجر", "The Merchant's Ledger")
        text("يحضر شاهين مجلس الحلف بنفسه ودفتره تحت إبطه، ويعرض أن يدفع فضة عن كل دلو يشربه بستانه. نصف الكبار يرون الفضة أفضل من الخصام، والنصف الآخر يقول إن الماء لا يُباع كالتمر. نورة تبعث إليك نسخة من كلامه وسؤالًا واحدًا: «أنت شفت الوادي بعينك. وش اللي يصلح؟»",
            "Shaheen comes to the League's council in person, his ledger under his arm, and offers to pay silver for every bucket his plantation drinks. Half the elders think silver beats a quarrel; the other half say water isn't sold like dates. Noura sends you a copy of his offer and a single question: “You've seen the wadi with your own eyes. What would actually fix this?”")
        art = "oasis"
        choice("نقترح أن يغلق آباره في الليل", "Propose he rests his wells at night") {
            requires(flag("fac_ol_shaheen"))
            check(Skill.TRADE, 3)
            success("أقنعت شاهين أن النخل يكتفي بسقي النهار، وأن جاره العطشان أخطر عليه من خسارة قليلة.", "You convinced Shaheen that his palms can live on daytime watering, and a thirsty neighbour is a bigger danger to him than a small loss.") { flag("fac_ol_cap"); chain("fac_oasis_league_4", 5) }
            failure("رأى شاهين في الاقتراح إهانة لقانون السوق، وأغلق دفتره بعنف.", "Shaheen took the proposal as an insult to Market law and slammed his ledger shut.") { rep("great_market", -2); chain("fac_oasis_league_4", 5) }
        }
        choice("نريهم القنوات المطمورة: نصف الخسارة منّا", "Show them the choked channels: half the loss is ours") {
            requires(flag("fac_ol_channel"))
            outcome("ساد صمت محرج، ثم ضحك أكبر الكبار: «يعني العيب في بيتنا بعد». خفّت حدة المجلس كله.", "An embarrassed silence, then the oldest elder laughed: “So the fault's in our own house too.” The whole council softened.") { flag("fac_ol_shared"); rep("oasis_league", 3); chain("fac_oasis_league_4", 5) }
        }
        choice("ننصح الحلف بقبول فضته", "Advise the League to take his silver") {
            outcome("قبل الحلف الفضة على مضض. شاهين ممتن، ونورة تنظر إلى العين ولا تقول شيئًا.", "The League accepted the silver, grudgingly. Shaheen is grateful; Noura looks at the spring and says nothing.") { flag("fac_ol_silver"); chain("fac_oasis_league_4", 5) }
        }
    },
    event("fac_oasis_league_4", Trigger.CHAIN) {
        title("في جوف القناة", "Down the Shaft")
        text("قرر الحلف أن ينظّف القنوات القديمة، والعمل يحتاج رجالًا ينزلون في الآبار الضيقة ويحفرون في العتمة. معهم دليل غريب من الحرّة السوداء اسمه ظافر، قليل الكلام، يدق الصخر بعصاه ويقول أي حجر يخفي ماءً وأيها يخفي انهيارًا. نورة ترسل إليك: «نحتاج سواعد، أو فلوس، أو صاحب البستان. وش عندك؟»",
            "The League has decided to clear the old channels, and the work needs people who'll climb down narrow shafts and dig in the dark. With them is a stranger from the black lava fields called Dhafer, a man of few words who taps the rock with his stick and tells which stone hides water and which hides a cave-in. Noura sends word: “We need arms, or money, or the plantation owner. What have you got?”")
        art = "well"
        choice("ننزل مع ظافر في القناة", "Go down the shaft with Dhafer") {
            check(Skill.LORE, 3)
            success("قرأت مع ظافر علامات البنّائين القدماء على الجدران، فحفرتم حيث يجب تمامًا. تدفق الماء بعد الظهر.", "With Dhafer you read the old builders' marks on the walls and dug exactly where you should. Water gushed by afternoon.") { flag("fac_ol_flow"); chain("fac_oasis_league_5", 6) }
            failure("انهار جزء من السقف، وخرج رجالك مرضوضين مغبرّين. لكن الماء جرى في آخر النهار.", "Part of the roof gave way and your crew came out bruised and filthy. Still, the water ran by day's end.") { health(-8); flag("fac_ol_flow"); chain("fac_oasis_league_5", 6) }
        }
        choice("نستأجر حفّارين وأدوات", "Pay for diggers and tools") {
            requires(gold(80))
            outcome("جاء حفّارون من القرى المجاورة بمعاولهم، وأنهوا العمل في ثلاثة أيام. الحلف لن ينسى من دفع.", "Diggers came from the nearby villages with their picks and finished in three days. The League won't forget who paid.") { gold(-80); rep("oasis_league", 4); flag("fac_ol_flow"); chain("fac_oasis_league_5", 6) }
        }
        choice("نطلب من شاهين أن يعير حفّاريه", "Ask Shaheen to lend his well-diggers") {
            requires(flag("fac_ol_cap"))
            outcome("أرسل شاهين رجاله بلا تردد، وحفر رجال البستان وفلاحو العين جنبًا إلى جنب.", "Shaheen sent his men without a second thought, and plantation hands dug side by side with the spring's farmers.") { flag("fac_ol_flow"); flag("fac_ol_partners"); chain("fac_oasis_league_5", 6) }
        }
        choice("نتركهم لعملهم", "Leave them to the work") {
            outcome("تمنّيت لهم التوفيق وواصلت تجارتك. الأخبار ستلحق بك.", "You wished them luck and carried on trading. The news will catch up with you.") { chain("fac_oasis_league_5", 6) }
        }
    },
    event("fac_oasis_league_5", Trigger.CHAIN) {
        title("العين الأم", "The Mother Spring")
        text("رسول الحلف يصل ومعه قربة ماء من العين، ويسكب منها في كفّك: باردة عذبة كما يذكرها الشيوخ. نورة كتبت في رسالتها عدد العُقد الجديد، ورسمت بجانبه وجهًا مبتسمًا لا يليق بحارسة ماء جادة. وفي الرسالة دعوة، وذكر لظافر الذي يسأل إن كانت قافلتك تحتاج من يعرف أين يختبئ الماء.",
            "The League's messenger arrives with a skin of water from the spring and pours some into your palm: cold and sweet, the way the old folk remember it. Noura's letter gives the new knot count, with a smiling face drawn beside it that hardly suits a serious water-keeper. There's an invitation in the letter, and a mention of Dhafer, who wants to know whether your caravan needs someone who knows where water hides.")
        art = "oasis"
        choice("نقف مع نورة وشاهين عند العين", "Stand with Noura and Shaheen at the spring") {
            requires(flag("fac_ol_partners"))
            outcome("صافح شاهين كبار الحلف أمام الجميع، وأهدتك نورة جرار ماء فخارية لا يسخن ما فيها. القصة تُروى في كل واحة.", "Shaheen shook hands with the League's elders in front of everyone, and Noura gave you clay water jars that keep their contents cool. The story is told at every oasis.") {
                rep("oasis_league", 12); renown(8); item("clay_water_jars")
            }
        }
        choice("نقبل شكر الحلف وصحبة ظافر", "Accept the League's thanks, and Dhafer's company") {
            requires(flag("fac_ol_flow"), lacksCrew("dhafer"))
            outcome("أصدر الحلف أمرًا بتقييد آبار الوادي الأعلى، وتذمّر تجار السوق. وظافر حمل عصاه وانضم إليك بلا كلمة زائدة.", "The League issued a ruling limiting wells in the upper wadi, and the Market merchants grumbled. Dhafer picked up his stick and joined you without a word too many.") {
                rep("oasis_league", 15); rep("great_market", -6); recruit("dhafer")
            }
        }
        choice("نأخذ نصيبنا من فضة شاهين", "Take our cut of Shaheen's silver") {
            requires(flag("fac_ol_silver"))
            outcome("دفع لك شاهين عمولة الوساطة، وابتسم لك تجار السوق. أما أهل العين فيسقون نخلهم بفضة لا تروي.", "Shaheen paid your broker's fee, and the Market merchants smiled on you. The spring's farmers, meanwhile, water their palms with silver that quenches nothing.") {
                gold(100); rep("oasis_league", -8); rep("great_market", 5)
            }
        }
        choice("نملأ القرب ونودّع", "Fill our skins and say farewell") {
            outcome("ملأ الحلف قربك مجانًا، وعرضت عليك نورة عقدًا لجلب أدوات لإصلاح بقية القنوات.", "The League filled your skins for free, and Noura offered you a contract to bring tools for mending the rest of the channels.") {
                water(10); rep("oasis_league", 4); offerContract("channel_tools")
            }
        }
    },
)

// ============================================================================ TRIBES OF THE SANDS
private val SAND_TRIBES_ARC: List<EventDef> = listOf(
    event("fac_sand_tribes_1", Trigger.ARRIVAL) {
        title("قطيعان وروضة", "Two Herds, One Meadow")
        text("بعد المطر أزهرت الروضة، وإبل مضربين ترعى فيها جنبًا إلى جنب. قرب مناخك يتجادل راعيان شابان على رجمٍ كان يفصل بين المرعيين وجرفه السيل. أحدهما من بيت الشيخ مشعان، والآخر من بيت أم نايف التي تدير إبل أهلها منذ رحل زوجها. ثم يلتفتان إليك معًا، ولكل منهما دعوة: «حيّاك عندنا على القهوة».",
            "After the rains the meadow has bloomed, and the camels of two camps graze it side by side. Near your halt, two young herders are arguing over a cairn that once marked the line between their pastures before a flash flood carried it off. One belongs to Shaykh Mish'an's camp, the other to Umm Nayef, who has run her family's herds since her husband passed. Then both turn to you, each with an invitation: “Come and have coffee with us.”")
        cond(territory("sand_tribes"), maxDay(115))
        weight = 12.0
        art = "camp"
        choice("نشرب القهوة في بيت الشيخ مشعان", "Take coffee in Shaykh Mish'an's tent") {
            outcome("دلال مشعان لا تبرد، وحكاياته أطول من ليل الشتاء. «اسمع حقنا يا ضيف».", "Mish'an's coffee pots never cool and his stories outlast a winter night. “Hear our side, guest.”") {
                flag("fac_st_mishan"); chain("fac_sand_tribes_2", 4)
            }
        }
        choice("نشرب القهوة عند أم نايف", "Take coffee with Umm Nayef") {
            outcome("استقبلتك أم نايف بحزم وكرم معًا، وعدّت لك إبلها واحدة واحدة كأنها تعدّ أولادها.", "Umm Nayef received you with equal firmness and generosity, and counted her camels for you one by one, as if counting her children.") {
                flag("fac_st_nayef"); chain("fac_sand_tribes_2", 4)
            }
        }
        choice("نبحث عن موضع الرجم بأنفسنا", "Look for where the cairn stood") {
            check(Skill.NAVIGATION, 3)
            success("وجدت حجارة الرجم مدفونة في مجرى السيل، ورسمت موضعه الأول من ظلال الجبل. الراعيان سكتا مذهولين.", "You found the cairn's stones buried in the flood channel and worked out its first position from the hill's shadows. Both herders fell silent, astonished.") { flag("fac_st_cairn"); chain("fac_sand_tribes_2", 4) }
            failure("ضاع نهارك بين الحجارة المتشابهة، ونادتك المضارب على العشاء على أي حال.", "Your day vanished among identical stones, but the camps called you to supper anyway.") { days(1); chain("fac_sand_tribes_2", 4) }
        }
        choice("نسقي إبلنا على الطرف ونرحل", "Water our camels at the edge and move on") {
            outcome("شكرت الراعيين بلطف وتركت الروضة لأهلها. الخصام في البادية له مواسمه كالمطر.", "You thanked the herders kindly and left the meadow to its people. Desert quarrels have seasons, like the rain.")
        }
    },
    event("fac_sand_tribes_2", Trigger.CHAIN) {
        title("قهوة وعتاب", "Coffee and Grievances")
        text("الخصومة كبرت: ابن أخ مشعان ساق ناقة لأم نايف على سبيل المزاح، وأبناء أم نايف يتحدثون عن ردّ المزاح بمثله. مشعان يقول إن جدّه حفر بئر الروضة، وأم نايف تقول إن إبلها رعت هنا قبل أن يحرّك السيل الرجم. ورسول من المضربين يقف عند ناقتك: «كلهم يقولون: خلّوا الضيف يتكلم، كلامه ما عليه حساب».",
            "The quarrel has grown. Mish'an's nephew drove off one of Umm Nayef's she-camels as a prank, and Umm Nayef's sons are talking about answering the joke in kind. Mish'an says his grandfather dug the meadow's well; Umm Nayef says her herds grazed here before the flood ever moved the cairn. A messenger from both camps waits by your camel: “They all say the same thing: let the guest speak, his words carry no grudge.”")
        art = "camp"
        choice("نطلب من مشعان ردّ الناقة", "Ask Mish'an to return the she-camel") {
            requires(flag("fac_st_mishan"))
            check(Skill.TRADE, 3)
            success("ضحك مشعان وصفع ابن أخيه على قفاه برفق: «رجّعها، والقهوة علينا». خفّ الجو في المضربين.", "Mish'an laughed and gave his nephew a gentle cuff. “Take her back, and the coffee's on us.” Both camps breathed easier.") { flag("fac_st_goodwill"); chain("fac_sand_tribes_3", 5) }
            failure("رأى مشعان في الطلب اتهامًا لبيته، فأجّل الجواب «لين نشوف».", "Mish'an heard the request as an accusation against his house and put off answering “until we see.”") { chain("fac_sand_tribes_3", 5) }
        }
        choice("نقترح على أم نايف سباقًا بدل الثأر", "Suggest to Umm Nayef a race instead of revenge") {
            requires(flag("fac_st_nayef"))
            outcome("لمعت عينا أم نايف: «سباق؟ إبلنا أسرع من ألسنتهم». صار الثأر رهانًا، والرهان أهون.", "Umm Nayef's eyes lit up. “A race? Our camels are faster than their tongues.” Revenge became a wager, and wagers are gentler.") { flag("fac_st_race"); chain("fac_sand_tribes_3", 5) }
        }
        choice("نري المضربين موضع الرجم القديم", "Show both camps where the old cairn stood") {
            requires(flag("fac_st_cairn"))
            outcome("مشى الشيوخ معك إلى المجرى، وتعرّف أكبرهم على حجر عليه علامة جدّه. بدأ الكلام يهدأ.", "The elders walked with you to the channel, and the eldest recognised a stone bearing his grandfather's mark. The talk began to cool.") { flag("fac_st_line"); chain("fac_sand_tribes_3", 5) }
        }
        choice("نعيد الناقة الشاردة بأنفسنا", "Bring the strayed she-camel back ourselves") {
            check(Skill.ANIMALS, 2)
            success("عرفت الناقة طريق بيتها ما إن فككت عقالها. ضحكت المضارب كلها، والضحك أول الصلح.", "The she-camel knew her way home the moment you untied her. Both camps laughed, and laughter is where peace begins.") { flag("fac_st_goodwill"); chain("fac_sand_tribes_3", 5) }
            failure("رفستك الناقة وعادت وحدها. وصلت الرسالة، ولو أن ساقك تشكو.", "The camel kicked you and went home on her own. The message got through, though your shin disagrees.") { camelHealth(-3); chain("fac_sand_tribes_3", 5) }
        }
    },
    event("fac_sand_tribes_3", Trigger.CHAIN) {
        title("صكّ في أنبوب جلد", "A Deed in a Leather Tube")
        text("تتعقّد القصة: مسّاحون من حلف الواحات يصلون بصكّ قديم في أنبوب جلد، يقولون إن الروضة كانت مزارع قرية من قرى الحلف، ويريدون تسوير طرفها لزرع الشعير. وفجأة صار مشعان وأم نايف في صف واحد، يصيحان بصوت واحد. المسّاح يمدّ الصك إليك: «اقرأ بنفسك. ترى الكلام واضح». الكلام ليس واضحًا أبدًا.",
            "The story thickens. Surveyors from the Oasis League arrive with an old deed in a leather tube, claiming the meadow was once the farmland of a League village. They want to fence off one end for barley. Suddenly Mish'an and Umm Nayef are on the same side, shouting in one voice. The surveyor hands the deed to you. “Read it yourself. It's perfectly clear.” It is not clear at all.")
        art = "camp"
        choice("نقرأ الصكّ بتمعّن", "Read the deed closely") {
            check(Skill.LORE, 3)
            success("الصك يصف روضة «عند الطلحتين التوأم»، والطلحتان على مسيرة يوم شرقًا. المسّاحون أخطأوا الوادي.", "The deed describes a meadow “by the twin acacias”, and the twin acacias stand a day's ride east. The surveyors have the wrong valley.") { flag("fac_st_deedwrong"); chain("fac_sand_tribes_4", 4) }
            failure("الخط قديم والحبر باهت، ولم تخرج إلا بصداع.", "Old script, faded ink, and all you got out of it was a headache.") { chain("fac_sand_tribes_4", 4) }
        }
        choice("نطلب من عالمنا مقارنته بأشعار المكان", "Have our scholar compare it with the local poems") {
            requires(role(Role.SCHOLAR))
            outcome("قصيدة قديمة يحفظها الرعاة تذكر الطلحتين التوأم في وادٍ آخر. ضحك مشعان حتى سعل.", "An old poem the herders know by heart puts the twin acacias in another valley entirely. Mish'an laughed until he coughed.") { flag("fac_st_deedwrong"); chain("fac_sand_tribes_4", 4) }
        }
        choice("نقنع المضربين بالكلام بصوت واحد", "Persuade the camps to speak with one voice") {
            requires(anyOf(flag("fac_st_goodwill"), flag("fac_st_line"), flag("fac_st_race")))
            outcome("ما زرعته بينهما من ودّ أثمر الآن: اتفقا على أن يتكلم عنهما متحدث واحد، وأن يقتسما ما يحصلان عليه.", "The goodwill you planted between them bore fruit: they agreed one speaker would represent both camps, and that they'd share whatever came of it.") { flag("fac_st_united"); chain("fac_sand_tribes_4", 4) }
        }
        choice("ننصح الجميع بانتظار اجتماع الكبار", "Advise everyone to wait for the elders' gathering") {
            outcome("وافق الجميع على الانتظار، وتبادلوا نظرات لا تَعِد بانتظار هادئ.", "Everyone agreed to wait, and traded looks that promised the wait would not be peaceful.") { chain("fac_sand_tribes_4", 4) }
        }
    },
    event("fac_sand_tribes_4", Trigger.CHAIN) {
        title("اجتماع البئر", "The Gathering at the Well")
        text("عند بئر الروضة يجتمع كبار المضربين ومسّاح الحلف، وحول البئر إبل كثيرة ورجال أكثر. القهوة تدور، لكن لا أحد يشرب. يرفع مشعان يده فيسكت الجميع: «الضيف شاف وسمع، وما له في الروضة ناقة ولا شجرة. خلّوه يقول، وبعدين نشوف». كل العيون عليك، حتى عيون الإبل كما يبدو.",
            "At the meadow's well the elders of both camps gather with the League's surveyor, surrounded by a great many camels and even more men. The coffee goes round, but nobody drinks. Mish'an raises a hand and everyone falls quiet. “Our guest has seen and heard, and owns neither camel nor tree in this meadow. Let him speak, and then we'll see.” Every eye is on you, the camels' included, it seems.")
        art = "well"
        choice("نبيّن أن الصكّ يشير إلى الشرق", "Show that the deed points east") {
            requires(flag("fac_st_deedwrong"))
            outcome("طوى المسّاح صكّه محرجًا، ووعد أن يبحث عن الطلحتين. هتف المضربان معًا.", "The surveyor rolled up his deed in embarrassment and promised to go looking for the acacias. Both camps cheered together.") { flag("fac_st_tribes"); chain("fac_sand_tribes_5", 6) }
        }
        choice("نقترح قسمة الروضة بالمواسم", "Propose sharing the meadow by season") {
            requires(flag("fac_st_united"))
            outcome("الربيع لإبل مشعان، والصيف لإبل أم نايف، وطرف للشعير في سنوات المحل. وافق الجميع، حتى المسّاح.", "Spring for Mish'an's herds, summer for Umm Nayef's, and a corner for League barley in lean years. Everyone agreed, even the surveyor.") { flag("fac_st_shared"); chain("fac_sand_tribes_5", 6) }
        }
        choice("نؤيد سور الحلف", "Back the League's fence") {
            outcome("قلت إن الصكّ صكّ. شكرك المسّاح بحرارة، وبرد المجلس من حولك فجأة.", "You said a deed is a deed. The surveyor thanked you warmly, and the gathering around you went suddenly cold.") { flag("fac_st_fenced"); rep("oasis_league", 3); rep("sand_tribes", -4); chain("fac_sand_tribes_5", 6) }
        }
        choice("الروضة لأهلها، ونحن عابرون", "The meadow is theirs; we're only passing") {
            outcome("اعتذرت عن الكلام في أرض ليست لك. احترم الكبار تواضعك، وتركوك تمضي بسلام.", "You declined to rule on land that isn't yours. The elders respected the modesty and let you go in peace.") { rep("sand_tribes", 2) }
        }
    },
    event("fac_sand_tribes_5", Trigger.CHAIN) {
        title("استقرار الروضة", "The Meadow Settled")
        text("فارس من المضارب يلحق بك وعلى رحله صرّة وأخبار: الروضة هدأت، والإبل ترعى، وابن أخ مشعان صار يتسابق مع أبناء أم نايف بدل أن يتشاجر معهم. وفي آخر الكلام يبتسم الفارس: «وفي المضارب كلام عن عرس بين البيتين، والعرس يبي من يرافق إبل المهر. وجمعة الحادي يسأل عنك».",
            "A rider from the camps catches up with you, a bundle on his saddle and news on his lips: the meadow is calm, the camels are grazing, and Mish'an's nephew now races Umm Nayef's sons instead of fighting them. At the end he grins: “There's talk in the camps of a wedding between the two houses, and a wedding needs someone to escort the dowry camels. And Juma the camel-singer has been asking after you.”")
        art = "camp"
        choice("نقبل بيت الشعر هدية المضربين", "Accept the black tent from both camps") {
            requires(flag("fac_st_tribes"))
            outcome("بيت شعر نسجته نساء أم نايف وأوتاده من شجر مشعان. أهل النفود يذكرونك بخير، وحلف الواحات يتذكر صكّه المطوي.", "A black tent woven by Umm Nayef's women, its pegs cut from Mish'an's trees. The Tribes speak well of you; the Oasis League remembers its rolled-up deed.") {
                item("black_tent"); rep("sand_tribes", 15); rep("oasis_league", -6)
            }
        }
        choice("نرحب بجمعة الحادي في القافلة", "Welcome Juma the camel-singer into the caravan") {
            requires(flag("fac_st_shared"), lacksCrew("juma"))
            outcome("لحق بك جمعة الحادي من المضربين معًا، يغني لإبلك كأنه يعرفها منذ سنين: «أبي أشوف الدنيا، وأرجع أحكي عنها».", "Juma the camel-singer, sent off by both camps together, joined you, singing to your herd as if he'd known them for years. “I want to see the world, then come home and tell of it.”") {
                rep("sand_tribes", 12); rep("oasis_league", 2); recruit("juma")
            }
        }
        choice("نقبل شكر الحلف وعقد البذار", "Accept the League's thanks and a seed contract") {
            requires(flag("fac_st_fenced"))
            outcome("سُوّر طرف الروضة، والحلف يعدّك صديقًا ويعرض عليك نقل البذار. أما المضارب فتشيح بوجوهها حين تمرّ.", "One end of the meadow is fenced, the League counts you a friend and offers you a seed-grain run. The camps look away when you pass.") {
                rep("oasis_league", 12); rep("sand_tribes", -10); offerContract("seed_grain")
            }
        }
        choice("نشرب قهوة الوداع ونرافق إبل المهر", "Drink the farewell coffee and escort the dowry camels") {
            outcome("أكرمت الفارس، وقبلت أن ترافق إبل المهر إلى بيت العريس. الخالات يحسبن كل هزّة من الآن.", "You hosted the rider and agreed to escort the dowry camels to the groom's family. The aunts are already counting every bump.") {
                rep("sand_tribes", 3); offerContract("dowry_escort")
            }
        }
    },
)

// ============================================================================ FRANKINCENSE HOUSES
private val INCENSE_SOUTH_ARC: List<EventDef> = listOf(
    event("fac_incense_south_1", Trigger.TOWN) {
        title("الملح عند البوابة", "Salt at the Gate")
        text("عند بوابة {node} قافلة ملح كاملة واقفة في الشمس، والإبل تتأفف. العمّة صفيّة، جابية ضريبة الملح لبيوت اللبان، تمسك خاتم بيتها ولا تتزحزح: «العهد عهد». ومقدّم الملّاحين عيسى يصيح: «العهد يقول الضريبة للآبار، والآبار ناشفة من عشر سنين!». كلاهما يلتفت إلى أول وجه غريب، وهو وجهك.",
            "At the gate of {node} an entire salt caravan stands baking in the sun while the camels grumble. Aunt Safiya, salt-tax collector for the frankincense houses, holds her house's seal-ring and will not budge: “An oath is an oath.” Eisa, headman of the salt carriers, shouts back: “The oath says the tax pays for the road wells, and the wells have been dry for ten years!” Both turn to the first stranger's face they see, which is yours.")
        cond(territory("incense_south"), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.PORT), maxDay(115))
        weight = 12.0
        art = "town"
        choice("نطلب من العمّة صفيّة أن ترينا نص العهد", "Ask Aunt Safiya to show us the oath") {
            outcome("رفعت صفيّة حاجبها: «العهد في خزانة البيت، وما يُقرأ لأي أحد». ثم وعدت أن تبعث إليك.", "Safiya raised an eyebrow. “The oath is kept in the house archive and isn't read to just anyone.” Then she promised to send for you.") {
                flag("fac_is_oath"); chain("fac_incense_south_2", 5)
            }
        }
        choice("نخرج مع عيسى لنرى الآبار الناشفة", "Ride out with Eisa to see the dry wells") {
            outcome("ضرب عيسى صدره: «تعال وشوف، وبعدها احكم». ووعد أن يدلّك على الدرب.", "Eisa thumped his chest. “Come and see, then judge.” He promised to show you the road.") {
                flag("fac_is_wells"); chain("fac_incense_south_2", 5)
            }
        }
        choice("ندفع ضريبة جمل واحد لكسر الجمود", "Pay one camel's tax to break the deadlock") {
            requires(gold(40))
            outcome("دخل جمل واحد البوابة، وضحك الطرفان رغمًا عنهما. صار للكلام بابٌ مفتوح.", "One camel walked through the gate, and both sides laughed despite themselves. Now there's a door open for talking.") {
                gold(-40); rep("incense_south", 3); rep("coast_guild", 2); flag("fac_is_goodwill"); chain("fac_incense_south_2", 5)
            }
        }
        choice("الملح ملح، نشتريه من غير هنا", "Salt is salt; we'll buy it elsewhere") {
            outcome("تركت البوابة لصاحبيها. ستعرف الأخبار في السوق القادم، كالعادة.", "You left the gate to its two guardians. You'll hear how it ends at the next market, as usual.")
        }
    },
    event("fac_incense_south_2", Trigger.CHAIN) {
        title("نص العهد", "What the Oath Says")
        text("رسول من الجنوب يحمل خبرين. خزانة البيت فتحت العهد القديم، ومكتوب فيه: «يؤدي الملح حق الطريق، ويخدم الطريق الملح». وعيسى أرسل خريطة بآبار الدرب، عليها علامات كثيرة بالحبر الأحمر. لكل طرف نصف الحقيقة، ولا أحد منهما يريد النصف الآخر. الرسول يضيف: «الجُناة في البساتين بدأوا يتذمرون، الزاد المملّح قلّ».",
            "A messenger from the south brings two pieces of news. The house archive has opened the old oath, and it reads: “The salt shall pay the road its due, and the road shall serve the salt.” Eisa has sent a map of the road wells covered in red-ink marks. Each side holds half the truth and wants nothing to do with the other half. The messenger adds: “The tappers in the groves are grumbling. Salted provisions are running short.”")
        art = "road"
        choice("ننسخ ألفاظ العهد بدقة", "Copy the oath's exact words") {
            requires(flag("fac_is_oath"))
            check(Skill.LORE, 3)
            success("في الهامش سطر نسيه الجميع: «فإن جفّ الطريق، سقط حق الملح حتى يُعمر». هذا مفتاح الخلاف كله.", "In the margin is a line everyone forgot: “Should the road run dry, the salt's due lapses until it is restored.” That's the key to the whole quarrel.") { flag("fac_is_words"); chain("fac_incense_south_3", 4) }
            failure("الخط العتيق غلبك، ونسخت كلمات ناقصة.", "The ancient hand defeated you, and your copy has gaps.") { chain("fac_incense_south_3", 4) }
        }
        choice("نعدّ الآبار الناشفة على الدرب", "Count the dry wells on the road") {
            requires(flag("fac_is_wells"))
            check(Skill.NAVIGATION, 3)
            success("سبع آبار من تسع ناشفة أو مطمورة، وسجّلت كل واحدة بموضعها. أرقام لا تُجادل.", "Seven wells out of nine dry or buried, each one noted where it lies. Numbers nobody can argue with.") { flag("fac_is_count"); chain("fac_incense_south_3", 4) }
            failure("أخذ العدّ يومًا زائدًا، لكنك أتممته.", "The count took an extra day, but you finished it.") { days(1); flag("fac_is_count"); chain("fac_incense_south_3", 4) }
        }
        choice("ندع الطرفين يبردان ونتاجر", "Let both sides cool off while we trade") {
            outcome("بعض الخصومات تحتاج وقتًا أكثر مما تحتاج حكمًا. تابعت تجارتك والأخبار تتبعك.", "Some quarrels need time more than judgement. You carried on trading, with the news trailing after you.") { chain("fac_incense_south_3", 4) }
        }
        choice("نترك الملح لخصومته", "Leave the salt to its quarrel") {
            outcome("كتبت إلى الطرفين بالاعتذار. للجنوب حكماؤه، وأنت تاجر لا قاضٍ.", "You wrote your apologies to both sides. The south has its own wise heads; you're a trader, not a judge.")
        }
    },
    event("fac_incense_south_3", Trigger.CHAIN) {
        title("جوع الجُناة", "The Tappers Go Hungry")
        text("الحصار يعضّ: جُناة اللبان في البساتين بلا ملح يحفظ زادهم، والصمغ يسيل على الأشجار ولا يجنيه أحد. رئيس الجُناة، رجل نحيل بأصابع بيضاء من الراتنج، يقول إنهم سيتركون الشجر إن لم يأت الزاد. بيوت اللبان تلوم الملّاحين، والملّاحون يلومون البيوت، والشجر لا يعرف من يلوم.",
            "The blockade is biting. The frankincense tappers in the groves have no salt to keep their food, and resin weeps down the trees with nobody to collect it. The tappers' headman, a thin man with fingers white from resin, says they'll abandon the trees if provisions don't come. The houses blame the carriers, the carriers blame the houses, and the trees have no idea whom to blame.")
        art = "camp"
        choice("نحمل الزاد إلى مخيم الجُناة", "Carry provisions to the tappers' camp") {
            requires(foodAtLeast(15))
            outcome("فرغت أكياسك في مخيمهم، ورجع الجُناة إلى الشجر يغنّون. بيوت اللبان سمعت.", "You emptied your sacks at their camp, and the tappers went back to the trees singing. The houses heard about it.") { food(-10); rep("incense_south", 5); flag("fac_is_fed"); chain("fac_incense_south_4", 5) }
        }
        choice("نبيع ملحنا للجُناة بسعر الكلفة ونصرّح به", "Sell our salt to the tappers at cost, declared") {
            requires(hasGood("salt", 5))
            outcome("صرّحت بملحك عند صفيّة ودفعت حقه، ثم بعته للجُناة بلا ربح. العمّة نفسها ابتسمت.", "You declared your salt to Safiya, paid its due, then sold it to the tappers at no profit. Even the aunt smiled.") { good("salt", -5); gold(15); rep("incense_south", 4); flag("fac_is_fed"); chain("fac_incense_south_4", 5) }
        }
        choice("نضغط على الطرفين ليلتقيا", "Press both leaders to meet") {
            outcome("كتبت إلى صفيّة وعيسى الكلام نفسه: «الشجر ما ينتظر». واتفقا على لقاء عند بئر في منتصف الدرب.", "You wrote Safiya and Eisa the same words: “The trees won't wait.” They agreed to meet at a well halfway along the road.") { chain("fac_incense_south_4", 5) }
        }
    },
    event("fac_incense_south_4", Trigger.CHAIN) {
        title("نصفا العهد", "The Two Halves of the Oath")
        text("عند بئر في منتصف الدرب، نصفها ماء ونصفها رمل، تجلس العمّة صفيّة على جهة وعيسى على الجهة الأخرى، وبينهما بساط وأنت. صفيّة تقول إن أجدادها أقسموا على الضريبة، وعيسى يقول إن أجداده أقسموا على الآبار. يصمتان معًا، ثم تقول صفيّة: «تكلّم، وكلامك يُكتب». والكاتب يغمس قلمه.",
            "At a well halfway along the road, half water and half sand, Aunt Safiya sits on one side and Eisa on the other, with a rug between them, and you on it. Safiya says her grandfathers swore to the tax; Eisa says his swore to the wells. They fall silent together, and then Safiya says: “Speak, and your words will be written down.” The scribe dips his pen.")
        art = "well"
        choice("نقرأ عليهما سطر الهامش", "Read them the line in the margin") {
            requires(anyOf(flag("fac_is_words"), flag("fac_is_goodwill")))
            outcome("قرأت السطر ببطء. أطرقت صفيّة، ثم مدّت يدها: البيوت تعمر الآبار، والملّاحون يدفعون الضريبة. العهد كامل أخيرًا.", "You read the line slowly. Safiya lowered her eyes, then held out her hand: the houses restore the wells, the carriers pay the tax. The oath is whole at last.") { flag("fac_is_fair"); chain("fac_incense_south_5", 6) }
        }
        choice("نبسط عدد الآبار الناشفة", "Lay out the count of dry wells") {
            requires(anyOf(flag("fac_is_count"), flag("fac_is_fed")))
            outcome("سبع علامات حمراء على الخريطة. لم تقل صفيّة شيئًا طويلًا، ثم وعدت بعمارة الآبار مقابل دفع الضريبة.", "Seven red marks on the map. Safiya said nothing for a long while, then pledged to restore the wells in exchange for the tax being paid.") { flag("fac_is_fair"); chain("fac_incense_south_5", 6) }
        }
        choice("ننحاز إلى البيوت: العهد عهد", "Side with the houses: an oath is an oath") {
            outcome("دفع الملّاحون الضريبة كاملة وهم يتمتمون. البيوت ممتنة، والساحل يعبس.", "The carriers paid the full tax, muttering. The houses are grateful; the coast scowls.") { flag("fac_is_houses"); rep("coast_guild", -4); chain("fac_incense_south_5", 6) }
        }
        choice("ننحاز إلى الملّاحين: لا آبار، لا ضريبة", "Side with the carriers: no wells, no tax") {
            outcome("دخلت قوافل الملح بلا ضريبة حتى تُعمر الآبار. عيسى يرقص، وصفيّة تشدّ على خاتمها.", "Salt caravans entered untaxed until the wells are restored. Eisa is dancing; Safiya is gripping her ring.") { flag("fac_is_carriers"); rep("incense_south", -5); chain("fac_incense_south_5", 6) }
        }
    },
    event("fac_incense_south_5", Trigger.CHAIN) {
        title("ختم بالملح", "Sealed in Salt")
        text("يصلك رسول الجنوب ومعه صرّة صغيرة من الملح الأبيض مربوطة بخيط أحمر، علامة عهد جديد عندهم. قوافل الملح تتحرك، والجُناة عادوا إلى الشجر، ودخان اللبان يعلو من البساتين من جديد. في الرسالة سطران: واحد من العمّة صفيّة وواحد من عيسى، وكلاهما يبدأ بالكلمة نفسها، وهذا وحده حدث نادر في الجنوب.",
            "The southern messenger brings you a small pouch of white salt tied with red thread, their token for a new oath. The salt caravans are moving, the tappers are back at their trees, and frankincense smoke rises over the groves once more. The letter holds two lines, one from Aunt Safiya and one from Eisa, and both begin with the same word, which alone is a rare event in the south.")
        art = "town"
        choice("نشهد العهد المجدد ونحمل ختم الجني", "Witness the renewed oath and carry the harvest seal") {
            requires(flag("fac_is_fair"))
            outcome("كُتب اسمك شاهدًا على العهد، واختارتك البيوت لتحمل ختم الجني، شرف لا يُعطى لكل أحد. والساحل راضٍ أيضًا.", "Your name was written as witness to the oath, and the houses chose you to carry the harvest seal, an honour not handed to just anyone. The coast is content as well.") {
                rep("incense_south", 12); rep("coast_guild", 4); renown(5); offerContract("harvest_seal")
            }
        }
        choice("نقبل مبخرة البيوت", "Accept the houses' incense burner") {
            requires(flag("fac_is_houses"))
            outcome("مبخرة من فضة الجنوب، لا يفوح منها إلا اللبان الحوجري. البيوت تعدّك منها، والساحل يعدّك عليه.", "A burner of southern silver that breathes nothing but the finest frankincense. The houses count you as one of theirs; the coast counts you against it.") {
                item("incense_burner"); rep("incense_south", 15); rep("coast_guild", -8)
            }
        }
        choice("نقبل حصة الملّاحين", "Accept the carriers' share") {
            requires(flag("fac_is_carriers"))
            outcome("جمع الملّاحون لك صرّة من أرباح الموسم الأول بلا ضريبة. الساحل يحبك، والبيوت تغلق أبوابها في وجهك.", "The carriers pooled you a purse from their first untaxed season. The coast loves you; the houses shut their doors in your face.") {
                gold(100); rep("coast_guild", 12); rep("incense_south", -10)
            }
        }
        choice("نشكر الرسول ونمضي مع القوافل", "Thank the messenger and move on with the caravans") {
            outcome("أكرمت الرسول، فأخبرك بسعر اللبان الذي ستعلنه البيوت قبل أن يعرفه أحد.", "You treated the messenger well, and he told you the frankincense price the houses are about to announce before anyone else knows.") {
                rep("incense_south", 4); rumor(GoodCategory.AROMATIC, true)
            }
        }
    },
)

// ============================================================================ CAMELEERS' GUILD
private val CAMELEERS_ARC: List<EventDef> = listOf(
    event("fac_cameleers_1", Trigger.TOWN) {
        title("سوق النتاج", "The Breeding Fair")
        text("نقابة الجمّالين نصبت سوق النتاج في {node}: حلقات رمل، وشيوخ يتلمّسون العراقيب، وحُداة يغنّون للنوق. {actor} [[يشدّ|تشدّ]] كمّك نحو الحلقة الكبرى، فهناك ضجة: ناقة وضحاء هي حديث السوق، تعرضها راعية شابة من النفود اسمها منيرة، والمعلّم سعد، كبير مربّي النقابة، يصيح إنها ناقته المسروقة. والحكم العجوز مبارك يحكّ لحيته ولا يقول شيئًا.",
            "The Cameleers' Guild has set up its breeding fair in {node}: sand rings, old men feeling hocks, drovers singing to the she-camels. {actor} tugs your sleeve towards the main ring, where there's a commotion. A white wadh she-camel is the talk of the fair, shown by a young herder from the sands called Munira, and Master Saad, the guild's chief breeder, is shouting that she's his stolen camel. Old Mubarak, the judge, scratches his beard and says nothing.")
        cond(role(Role.CAMELEER), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.GREAT_MARKET), maxDay(115))
        actor = Role.CAMELEER
        weight = 12.0
        art = "market"
        choice("نُدخل أفضل إبلنا الحلقة", "Enter our best camel in the ring") {
            requires(camelsAtLeast(3))
            outcome("[[قاد|قادت]] {actor} ناقتكم إلى الحلقة، فصار لكم موضع بين المربّين، وأذن تسمع ما يُقال حول الوضحاء.", "{actor} led your camel into the ring, which earns you a place among the breeders and an ear for what's said about the white camel.") {
                flag("fac_cm_entered"); rep("cameleers", 2); chain("fac_cameleers_2", 4)
            }
        }
        choice("نعرض أن نتحرّى في الخصومة", "Offer to look into the dispute") {
            outcome("أومأ مبارك ببطء: «النقابة تحكم بعد خمسة أيام. عيون زيادة ما تضر».", "Mubarak nodded slowly. “The guild rules in five days. An extra pair of eyes won't hurt.”") {
                flag("fac_cm_inquiry"); chain("fac_cameleers_2", 4)
            }
        }
        choice("جئنا نبيع ونشتري، لا نحكم", "We came to trade, not to judge") {
            outcome("اشتريت علفًا بسعر النقابة وتركت الحلقة لأهلها. {actor} [[ظل يلتفت|ظلت تلتفت]] إلى الوضحاء حتى غابت.", "You bought fodder at guild prices and left the ring to its people. {actor} kept glancing back at the white camel until she was out of sight.") { camelHealth(3) }
        }
    },
    event("fac_cameleers_2", Trigger.CHAIN) {
        title("وسم تحت الوسم", "A Brand Beneath the Brand")
        text("الحكاية تتضح من الطرفين. المعلّم سعد خسر نصف قطيعه في غارة سرّاق الشتاء الماضي، وأغلى ما خسر ناقة وضحاء بأذن مشقوقة. ومنيرة اشترت ناقتها حُوارًا من جمّال عابر بثمن جمعته سنتين، وأذن ناقتها مشقوقة أيضًا، كأذن نصف نوق النفود. كلاهما صادق في ما يعرف. يبقى أن يُعرف ما لا يعرفانه.",
            "Both sides of the story come clear. Master Saad lost half his herd to rustlers last winter, and the dearest of them was a white she-camel with a split ear. Munira bought hers as a calf from a passing drover, with money she'd saved for two years, and her camel's ear is split too, like half the camels in the sands. Each is honest about what they know. What remains is finding out what neither of them knows.")
        art = "beast"
        choice("نفحص الوسم عن قرب", "Examine the brand closely") {
            check(Skill.ANIMALS, 3)
            success("تحت وسم منيرة، وسم أقدم أُحرق فوقه بعجلة: علامة بيت سعد. الناقة سُرقت فعلًا، ومنيرة اشترتها بريئة.", "Under Munira's brand is an older one, hastily burned over: the mark of Saad's house. The camel really was stolen, and Munira really bought her innocently.") { flag("fac_cm_oldmark"); chain("fac_cameleers_3", 5) }
            failure("الوبر كثيف والوسم قديم، ولم تخرج بشيء أكيد.", "The hair is thick and the brand old, and you come away with nothing certain.") { chain("fac_cameleers_3", 5) }
        }
        choice("[[يراقب|تراقب]] {actor} عادات الناقة", "Have {actor} watch the camel's habits") {
            requires(flag("fac_cm_entered"))
            outcome("[[لاحظ|لاحظت]] {actor} أن الوضحاء تلتفت لصفير راعٍ عجوز من رجال سعد، صفير لا يعرفه غير أهل بيته.", "{actor} noticed the white camel turns her head at the whistle of an old herdsman of Saad's, a whistle known only in his household.") { flag("fac_cm_habits"); chain("fac_cameleers_3", 5) }
        }
        choice("نتتبّع الجمّال الذي باعها", "Track down the drover who sold her") {
            check(Skill.NAVIGATION, 3)
            success("وجدته في خان قريب، فاعترف خجلًا أنه اشتراها من رجال غرباء بثمن بخس ولم يسأل.", "You found him at a nearby khan, and he admitted, red-faced, that he'd bought her cheap from strangers and asked no questions.") { flag("fac_cm_drover"); chain("fac_cameleers_3", 5) }
            failure("ضاع أثره بين الخانات، وضاع معه يوم.", "His trail vanished among the khans, and a day went with it.") { days(1); chain("fac_cameleers_3", 5) }
        }
        choice("ننتظر حكم النقابة", "Wait for the guild's ruling") {
            outcome("الحكم للنقابة، والصبر من شيم الجمّالين. هكذا قلت، وهكذا انتظرت.", "The ruling belongs to the guild, and patience is a cameleer's virtue. So you said, and so you waited.") { chain("fac_cameleers_3", 5) }
        }
    },
    event("fac_cameleers_3", Trigger.CHAIN) {
        title("أهل منيرة", "Munira's Kin")
        text("رسول من السوق: وصل أخوال منيرة من النفود، عشرون فارسًا غاضبون يقولون إن النقابة ستحكم لكبيرها لا للحق. والمعلّم سعد راعي الحلقة ومموّل نصف جوائزها، وهذا لا يخفى على أحد. الحكم العجوز مبارك أرسل يقول: «أنا ما أحكم بالصوت العالي. اللي عنده بيّنة يجيبها، واللي عنده رأي يقوله قبل الغد».",
            "A messenger from the fair: Munira's uncles have arrived from the sands, twenty angry riders saying the guild will rule for its grandee, not for the truth. Master Saad sponsors the ring and funds half its prizes, and nobody pretends otherwise. Old Mubarak the judge has sent word: “I don't rule by who shouts loudest. Whoever has evidence, bring it. Whoever has an opinion, say it before tomorrow.”")
        art = "market"
        choice("نضع البيّنة أمام مبارك", "Lay the evidence before Mubarak") {
            requires(anyOf(flag("fac_cm_oldmark"), flag("fac_cm_habits"), flag("fac_cm_drover")))
            outcome("قلّب مبارك البيّنة طويلًا، ثم تنهّد: «الناقة لسعد، والذنب على السرّاق. بقى نشوف كيف ننصف البنت».", "Mubarak turned the evidence over a long while, then sighed. “The camel is Saad's, and the guilt is the rustlers'. Now we must see how to do right by the girl.”") { flag("fac_cm_truth"); chain("fac_cameleers_4", 4) }
        }
        choice("نقترح أن تختار الناقة بنفسها", "Propose the camel choose for herself") {
            outcome("ضحك الحاضرون، ثم أعجبتهم الفكرة: يقف سعد ومنيرة في طرفي الحلقة وينادي كل منهما. اتفقوا على الغد.", "The crowd laughed, then warmed to the idea: Saad and Munira will stand at opposite ends of the ring and each will call. Tomorrow, they agreed.") { flag("fac_cm_test"); chain("fac_cameleers_4", 4) }
        }
        choice("ننحاز إلى منيرة وأخوالها", "Side with Munira and her kin") {
            outcome("وقفت مع أهل النفود علنًا. هتف الفرسان، وعبس شيوخ النقابة.", "You stood openly with the people of the sands. The riders cheered; the guild elders frowned.") { flag("fac_cm_tribes"); rep("cameleers", -3); rep("sand_tribes", 3); chain("fac_cameleers_4", 4) }
        }
        choice("نبتعد قبل أن تشتعل", "Step away before it catches fire") {
            outcome("لملمت قافلتك وغادرت قبل الحكم. ستسمع النهاية في خان ما، مرويّة بعشر روايات.", "You gathered your caravan and left before the ruling. You'll hear the ending at some khan, told ten different ways.")
        }
    },
    event("fac_cameleers_4", Trigger.CHAIN) {
        title("يوم الحكم", "Judgement Day")
        text("الحلقة الكبرى ممتلئة عن آخرها: جمّالو النقابة في جهة، وفرسان النفود في جهة، والوضحاء في الوسط تجترّ بهدوء من لا يدري أنه قضية. المعلّم سعد متجهم، ومنيرة ممسكة برسن فارغ. الحكم مبارك يرفع عصاه فيسكت الجميع، ثم يلتفت إليك بشكل لم تتوقعه: «أنت تكلمت أكثر من غيرك. وش ترى؟»",
            "The main ring is packed: guild cameleers on one side, riders from the sands on the other, and the white camel in the middle, chewing her cud with the calm of someone unaware she's a court case. Master Saad is scowling; Munira clutches an empty halter. Mubarak raises his staff and everyone falls silent, then he turns to you, unexpectedly. “You've had more to say than anyone. What do you see?”")
        art = "beast"
        choice("نقترح: الناقة لسعد، والثمن والحُوار لمنيرة", "Propose: the camel to Saad, her price and first calf to Munira") {
            requires(flag("fac_cm_truth"))
            check(Skill.TRADE, 3)
            success("تردد سعد، ثم نظر إلى منيرة ورأى نفسه شابًّا. «لها ثمنها، ولها أول حُوار». صفّق الطرفان معًا.", "Saad hesitated, then looked at Munira and saw his younger self. “Her price back, and the first calf.” Both sides applauded together.") { flag("fac_cm_fair"); chain("fac_cameleers_5", 6) }
            failure("رفض سعد أن يدفع شيئًا: «الحلال ما يُشترى مرتين». أخذ ناقته، وخرجت منيرة باكية.", "Saad refused to pay a coin. “You don't buy what's yours twice.” He took his camel, and Munira left in tears.") { flag("fac_cm_saad"); chain("fac_cameleers_5", 6) }
        }
        choice("نبدأ نداء الناقة", "Start the calling test") {
            requires(flag("fac_cm_test"))
            outcome("نادى سعد، فالتفتت. نادت منيرة بالأغنية التي أطعمتها عليها سنة، فمشت إليها. هاج الحاضرون فرحًا، وسكت سعد.", "Saad called, and she turned her head. Munira sang the song she'd fed her to for a year, and the camel walked to her. The crowd erupted; Saad said nothing.") { flag("fac_cm_munira"); chain("fac_cameleers_5", 6) }
        }
        choice("نقف مع أخوال منيرة حتى النهاية", "Stand with Munira's uncles to the end") {
            requires(flag("fac_cm_tribes"))
            outcome("أمام عشرين فارسًا تراجعت النقابة، وبقيت الوضحاء لمنيرة. لكن شيوخ النقابة لن ينسوا.", "Faced with twenty riders, the guild backed down and the white camel stayed with Munira. The guild elders won't forget it.") { flag("fac_cm_munira"); rep("cameleers", -3); chain("fac_cameleers_5", 6) }
        }
        choice("نقبل حكم النقابة لسعد", "Accept the guild's ruling for Saad") {
            outcome("حكمت النقابة لسعد بالوسم القديم. انسحب أهل النفود صامتين، والصمت في البادية أثقل من الصياح.", "The guild ruled for Saad on the old brand. The people of the sands withdrew in silence, and in the desert, silence weighs more than shouting.") { flag("fac_cm_saad"); chain("fac_cameleers_5", 6) }
        }
    },
    event("fac_cameleers_5", Trigger.CHAIN) {
        title("ما بعد السوق", "After the Fair")
        text("انفضّ سوق النتاج، والجمّالون يتحدثون عن القضية في كل خان. يصلك رسول النقابة، وخلفه بمسافة رجل عجوز على ناقة هرمة: الحكم مبارك نفسه، بعصاه ولحيته البيضاء. «حكمت ثلاثين سنة في الحلقات»، يقول وهو ينزل ببطء، «وتعبت من الحكم على الإبل. أبي أمشي معها مرة. وش عندك لي؟»",
            "The breeding fair has broken up, and cameleers are discussing the case at every khan. A guild messenger reaches you, and some way behind him comes an old man on an elderly camel: Judge Mubarak himself, with his staff and white beard. “I've judged in the rings for thirty years,” he says, dismounting slowly, “and I'm tired of judging camels. I'd like to walk with them for once. What have you got for me?”")
        art = "road"
        choice("نرحب بمبارك قائدًا لإبلنا", "Welcome Mubarak to lead our camels") {
            requires(flag("fac_cm_fair"), lacksCrew("mubarak"))
            outcome("ابتسم مبارك وربت على رقبة أقرب ناقة: «هذي تحتاج راحة، وهذي ثقيل حملها». النقابة تفخر بك، والنفود راضية.", "Mubarak smiled and patted the nearest camel's neck. “This one needs rest, and that one's overloaded.” The guild is proud of you, and the sands are content.") {
                rep("cameleers", 12); rep("sand_tribes", 4); recruit("mubarak")
            }
        }
        choice("نقبل هدية أهل منيرة", "Accept the gift from Munira's kin") {
            requires(flag("fac_cm_munira"))
            outcome("أهدى إليك أخوال منيرة ناقة وضحاء فتيّة من نسل قطيعهم. أهل النفود يذكرونك في قصائدهم، والنقابة تعبس.", "Munira's uncles gave you a young white she-camel from their own line. The people of the sands put you in their poems; the guild scowls.") {
                rep("sand_tribes", 10); rep("cameleers", -8); camels(1, "wadh")
            }
        }
        choice("نقبل سروج المعلّم سعد", "Accept Master Saad's pack saddles") {
            requires(flag("fac_cm_saad"))
            outcome("أرسل سعد سروج حمل من صنع النقابة، تريح الظهر وتزيد الحمل. النقابة ممتنة، وأهل النفود يذكرونك بمرارة.", "Saad sent guild-made pack saddles that spare the camels' backs and carry more. The guild is grateful; the sands remember you bitterly.") {
                item("pack_saddles"); rep("cameleers", 12); rep("sand_tribes", -8)
            }
        }
        choice("نودّع مبارك بفنجان ونمضي", "See Mubarak off with a cup of coffee") {
            outcome("شرب مبارك قهوتك وحكى عن درب أقصر تظن النقابة أنه موجود. ثم ركب ناقته الهرمة ومضى.", "Mubarak drank your coffee and told you of a shorter road the guild suspects exists. Then he mounted his old camel and rode off.") {
                rep("cameleers", 4); offerContract("survey_shortcut")
            }
        }
    },
)

// ============================================================================ ROAD WARDENS
private val ROAD_WARDENS_ARC: List<EventDef> = listOf(
    event("fac_road_wardens_1", Trigger.ARRIVAL) {
        title("دبابيس على الخريطة", "Pins in the Map")
        text("في المحطة دورية من حرس الدروب، وقائدها مسفر يغرز دبوسًا جديدًا في خريطة مثقوبة: غارة رابعة هذا الشهر على الدرب الشرقي. «يضربون ويختفون مثل الريح»، يقول، «وما يقتلون أحد، بس ياخذون التمر والماء». وخلفه فتى متحمس اسمه فارس، يحمل رمحًا أطول منه، يسأل كل قافلة إن كانت ستركب مع الحرس.",
            "At the halt there's a Road Wardens patrol, and its captain, Musfir, is pushing a fresh pin into a well-punctured map: the fourth raid this month on the eastern road. “They strike and vanish like the wind,” he says. “They don't kill anyone. They just take dates and water.” Behind him an eager lad named Faris, carrying a spear slightly taller than himself, asks every caravan whether it'll ride with the Wardens.")
        cond(rep("road_wardens", 8), nodeKind(NodeKind.KHAN, NodeKind.TOWN, NodeKind.WELL, NodeKind.CITY), maxDay(115))
        weight = 12.0
        art = "road"
        choice("نركب مع الحرس في المطاردة", "Ride with the Wardens on the hunt") {
            outcome("صافحك مسفر بقوة، وقفز فارس فرحًا كأنه كسب حربًا قبل أن تبدأ.", "Musfir gave you a firm handshake, and Faris jumped for joy as if he'd won a war before it started.") {
                flag("fac_rw_hunt"); rep("road_wardens", 3); chain("fac_road_wardens_2", 4)
            }
        }
        choice("نعرض أن نتتبّع الأثر فقط", "Offer to track, nothing more") {
            outcome("«العيون أثمن من السيوف أحيانًا»، قال مسفر، وأعطاك نسخة من خريطته.", "“Sometimes eyes are worth more than swords,” said Musfir, and gave you a copy of his map.") {
                flag("fac_rw_scout"); chain("fac_road_wardens_2", 4)
            }
        }
        choice("نحن تجار لا مطاردون", "We're traders, not hunters") {
            outcome("هزّ مسفر كتفيه، وتبعتك نظرة فارس الخائبة حتى خرجت من المحطة.", "Musfir shrugged, and Faris's disappointed look followed you out of the halt.")
        }
    },
    event("fac_road_wardens_2", Trigger.CHAIN) {
        title("أثر الإبل الهزيلة", "Tracks of Thin Camels")
        text("الأثر يقود إلى ما لم يتوقعه أحد: إبل هزيلة، وأقدام أطفال حول بئر مطمورة، ونار باردة لم يُطبخ عليها لحم منذ زمن. الغزاة ليسوا عصابة، بل أهل مضرب صغير. فارس ينظر إلى آثار الأقدام الصغيرة ويسكت لأول مرة. ومسفر يقول بصوت خشن: «غزاة جياع يبقون غزاة». لكنه لا يبدو مقتنعًا تمامًا.",
            "The tracks lead somewhere nobody expected: thin camels, children's footprints round a buried well, and a cold fire nobody has cooked meat on in a long time. The raiders aren't a gang; they're a small herding camp. Faris looks at the little footprints and falls silent for the first time. Musfir says gruffly, “Hungry raiders are still raiders.” He doesn't sound entirely convinced.")
        art = "raiders"
        choice("نكمن لهم عند الفجر كما يريد مسفر", "Set the dawn ambush Musfir wants") {
            requires(flag("fac_rw_hunt"))
            outcome("أخذت موضعك في الكمين، وقلبك ليس معه تمامًا. فارس يمسك رمحه بيدين ترتجفان.", "You took your place in the ambush, though your heart isn't fully in it. Faris grips his spear with trembling hands.") { flag("fac_rw_ambush"); chain("fac_road_wardens_3", 4) }
        }
        choice("نقترب من مضربهم وحدنا تحت راية صلح", "Approach their camp alone under a flag of truce") {
            requires(flag("fac_rw_scout"))
            check(Skill.NAVIGATION, 3)
            success("وصلت مضربهم قبل أن يروك، ورفعت الخرقة البيضاء. خرج إليك رجل نحيل بلا سلاح: «تكلم».", "You reached their camp before they saw you and raised the white cloth. A thin man came out unarmed: “Speak.”") { flag("fac_rw_talk"); chain("fac_road_wardens_3", 4) }
            failure("رأوك من بعيد فتفرقوا كالقطا. ضاع الكلام، والحرس يستعدون للكمين.", "They spotted you from afar and scattered like sandgrouse. The chance to talk is gone, and the Wardens are readying an ambush.") { flag("fac_rw_ambush"); chain("fac_road_wardens_3", 4) }
        }
        choice("نبعث إليهم برسالة نعرض الكلام", "Send them a message offering talks") {
            outcome("تركت عند البئر المطمورة كيس تمر وعودًا مربوطًا بخرقة بيضاء. في المساء اختفى الكيس، وبقي العود منصوبًا.", "You left a sack of dates by the buried well with a stick tied with white cloth. By evening the sack was gone and the stick still stood.") { flag("fac_rw_talk"); chain("fac_road_wardens_3", 4) }
        }
        choice("نترك الحرس لعملهم", "Leave the Wardens to their work") {
            outcome("عدت إلى دربك. بعض المطاردات لا تشبه ما يُحكى عنها في المقاهي.", "You went back to your road. Some hunts are nothing like the stories told in coffeehouses.")
        }
    },
    event("fac_road_wardens_3", Trigger.CHAIN) {
        title("حجة مرضي", "Murdi's Case")
        text("كبير المضرب رجل اسمه مرضي، بعينين متعبتين وعباءة مرقّعة. «بئرنا ورثناها عن أجدادنا، وجا رجال المكوس من الحصن وطمروها لين ندفع لهم عن كل دلو. ما عندنا شي ندفعه. وش تبينا نسوي، نتفرج على عيالنا يعطشون؟» يقولها دون رفع صوت، ومسفر يسمع من بعيد، يده على سيفه ثم عنها.",
            "The camp's elder is a man called Murdi, with tired eyes and a patched cloak. “The well came to us from our grandfathers. Then the toll-men from the fort buried it until we pay them for every bucket. We've nothing to pay with. What should we do, watch our children go thirsty?” He says it without raising his voice, and Musfir, listening from a distance, puts his hand on his sword, then takes it away again.")
        art = "camp"
        choice("نعده أن نحمل شكواه إلى الحرس", "Promise to carry his grievance to the Wardens") {
            requires(flag("fac_rw_talk"))
            outcome("مدّ مرضي يده: «إن رجعت لنا البئر، رجع كل اللي أخذناه». أخذت كلمته، وأعطيته كلمتك.", "Murdi held out his hand. “Give us back our well and we'll return everything we took.” You took his word and gave him yours.") { flag("fac_rw_grievance"); chain("fac_road_wardens_4", 5) }
        }
        choice("نقنع مسفر بتأجيل الضربة", "Persuade Musfir to hold the strike") {
            requires(flag("fac_rw_ambush"))
            check(Skill.TRADE, 3)
            success("قلت لمسفر إن الحرس يحمون الدروب لا الحصون الجشعة. صمت طويلًا، ثم أنزل يده: «نسمع أول».", "You told Musfir the Wardens protect roads, not greedy forts. He was silent a long time, then lowered his hand. “We listen first.”") { flag("fac_rw_grievance"); chain("fac_road_wardens_4", 5) }
            failure("هزّ مسفر رأسه: «القانون قانون». الحرس يسرجون الخيل.", "Musfir shook his head. “The law is the law.” The Wardens are saddling up.") { flag("fac_rw_fight"); chain("fac_road_wardens_4", 5) }
        }
        choice("نعطي المضرب من زادنا", "Share our provisions with the camp") {
            requires(foodAtLeast(15))
            outcome("أكل الأطفال أولًا، ثم الكبار. أطرق مرضي وقال: «ما عمري أكلت من يد اللي جا يطاردني».", "The children ate first, then the elders. Murdi lowered his head. “I've never eaten from the hand of someone who came to hunt me.”") { food(-10); flag("fac_rw_fed"); chain("fac_road_wardens_4", 5) }
        }
        choice("ندع الأمر لمسفر", "Leave it to Musfir") {
            outcome("تنحّيت جانبًا. القرار للحرس، والحرس لا يعرفون إلا طريقة واحدة إن لم يقل لهم أحد غيرها.", "You stepped aside. It's the Wardens' call, and they only know one way unless someone shows them another.") { flag("fac_rw_fight"); chain("fac_road_wardens_4", 5) }
        }
    },
    event("fac_road_wardens_4", Trigger.CHAIN) {
        title("البئر المطمورة", "The Buried Well")
        text("يجتمع الجميع عند البئر المطمورة: الحرس على خيولهم، وأهل المضرب بإبلهم الهزيلة، ورجلان من رجال المكوس جاءا يتفقدان «أملاك الحصن». الشمس حارة والصبر قصير. فارس يقف بين الصفين لا يدري أين يضع رمحه. مسفر يلتفت إليك: «أنت اللي عرفت القصة كلها. قل كلمتك، وأنا أقرر».",
            "Everyone gathers at the buried well: the Wardens on horseback, the herders with their thin camels, and two toll-men from the fort who've come to inspect “the fort's property”. The sun is hot and tempers short. Faris stands between the two lines, unsure where to point his spear. Musfir turns to you: “You're the one who learned the whole story. Say your piece, and I'll decide.”")
        art = "well"
        choice("نقنع مسفر بردّ البئر لأهلها", "Persuade Musfir to give the well back") {
            requires(flag("fac_rw_grievance"))
            check(Skill.TRADE, 3)
            success("أمر مسفر رجال المكوس بالانصراف، فانصرفوا يتمتمون. حفر الحرس والرعاة معًا حتى ظهر الماء. لم يُجرح أحد.", "Musfir ordered the toll-men off, and they left muttering. Wardens and herders dug together until water showed. Nobody was hurt.") { flag("fac_rw_peace"); chain("fac_road_wardens_5", 6) }
            failure("تردد مسفر طويلًا، ثم قال إن الحصن ليس من شأنه. انسحب المضرب غاضبًا إلى الرمال.", "Musfir hesitated a long while, then said the fort was none of his business. The camp withdrew into the sands, angry.") { chain("fac_road_wardens_5", 6) }
        }
        choice("يردّ المضرب المسروق عربون صلح", "The camp returns what it took, as a pledge") {
            requires(flag("fac_rw_fed"))
            outcome("ساق أبناء مرضي ما غنموه من تمر وقرب أمام الحرس. خجل مسفر من سيفه، وأمر بحفر البئر.", "Murdi's sons drove back every sack of dates and waterskin they'd taken. Musfir looked ashamed of his sword and ordered the well dug out.") { flag("fac_rw_peace"); chain("fac_road_wardens_5", 6) }
        }
        choice("نهجم على المضرب مع الحرس", "Charge the camp with the Wardens") {
            requires(flag("fac_rw_fight"))
            outcome("اندفعت الخيل، ورفع الرعاة عصيّهم وسيوفهم القديمة بيأس. لا مجد في هذا، لكن لا رجوع الآن.", "The horses surged forward, and the herders raised their sticks and old swords in desperation. There's no glory in this, but there's no turning back now.") { flag("fac_rw_battle"); rep("road_wardens", 3); encounter("raiders_band"); chain("fac_road_wardens_5", 6) }
        }
        choice("نبتعد عن البئر", "Step back from the well") {
            outcome("ابتعدت بقافلتك. سمعت من بعيد أصواتًا، ثم سكونًا لا تعرف معناه.", "You withdrew your caravan. From a distance you heard voices, then a silence you couldn't read.") { chain("fac_road_wardens_5", 6) }
        }
    },
    event("fac_road_wardens_5", Trigger.CHAIN) {
        title("دبوس أقل", "One Pin Fewer")
        text("يلحق بك مسفر على حصانه، ومعه فارس على حصان مستعار. في يد القائد الخريطة المثقوبة، ويريك موضعًا نزع منه الدبوس: «الدرب الشرقي هادي». ثم يقول بصوت أخفض، كأنه يعترف: «ثلاثين سنة أطارد الغزاة، وما فكرت مرة أسأل ليش يغزون». فارس ينظر إليك وفي عينيه سؤال لم يجد له الكلمات بعد.",
            "Musfir catches up with you on horseback, with Faris beside him on a borrowed horse. The captain holds the pin-pocked map and shows you a spot where he's pulled a pin out: “The eastern road is quiet.” Then, more quietly, like a confession: “Thirty years chasing raiders, and I never once thought to ask why they raid.” Faris looks at you, a question in his eyes he hasn't found the words for yet.")
        art = "road"
        choice("نقبل شارة الحرس", "Accept the Wardens' token") {
            requires(flag("fac_rw_peace"))
            outcome("علّق مسفر في عنقك شارة الحرس: «من حمى الدرب بلا دم، أحق بها مني». الحرس يعدّونك منهم، وعصبة الذئب فقدت مضربًا كان سيلجأ إليها.", "Musfir hung a Wardens' token round your neck. “Whoever keeps a road safe without bloodshed deserves this more than I do.” The Wardens count you as one of theirs, and the Wolf Band has lost a camp that would have turned to it.") {
                item("wardens_token"); rep("road_wardens", 12); rep("wolves", -6); renown(8)
            }
        }
        choice("نأخذ فارس معنا ليتعلم الدروب", "Take Faris along to learn the roads") {
            requires(flag("fac_rw_peace"), lacksCrew("faris"))
            outcome("ضحك مسفر: «خذه، يمكن يتعلم منك اللي ما علّمته أنا». وركض فارس إلى قافلتك برمحه الطويل.", "Musfir laughed. “Take him. Maybe he'll learn from you what I never taught him.” Faris ran to your caravan with his too-long spear.") {
                recruit("faris"); rep("road_wardens", 8); rep("wolves", -4)
            }
        }
        choice("نقبل مكافأة الحرس على الغارة", "Accept the Wardens' bounty for the raid") {
            requires(flag("fac_rw_battle"))
            outcome("المكافأة سخية، والحرس يهتفون. لكن رجالك لا يتكلمون عن تلك الليلة، ولا فارس.", "The bounty is generous and the Wardens cheer. But your crew don't talk about that night, and neither does Faris.") {
                rep("road_wardens", 15); rep("wolves", -8); offerContract("bounty_wardens"); morale(-3)
            }
        }
        choice("نشكر مسفر ونمضي", "Thank Musfir and ride on") {
            outcome("صافحته ومضيت. وأخبرك قبل أن يفترقا بما تقوله الأسواق القريبة عن الأسعار.", "You shook his hand and went on. Before you parted he told you what the nearby markets are saying about prices.") {
                rep("road_wardens", 4); rumor()
            }
        }
    },
)
// ============================================================================ SCRIBES AND BOOKSELLERS
private val SCRIBES_ARC: List<EventDef> = listOf(
    event("fac_scribes_1", Trigger.TOWN) {
        title("الرفّ الفارغ", "The Empty Shelf")
        text("في خزانة الورّاقين بـ{node} رفّ فارغ يحدّق فيه الجميع كأنه قبر. كان عليه «أطلس الدروب الكبير»: مئة سنة من الخرائط، نسخها جيل بعد جيل. الخازنة بدور، امرأة صارمة بنظارتين من زجاج السوق، تقول إن الأطلس اختفى بعد وفاة كبير النسّاخ بأيام. «ما نتهم أحد»، تقول، «بس كل قافلة تمر بسوق كتب، عيونها لنا».",
            "In the scribes' library in {node} there's an empty shelf everyone stares at as if it were a grave. It used to hold the Great Atlas of the Roads: a century of maps, copied generation after generation. The keeper, Badour, a stern woman in spectacles of Market glass, says the atlas vanished a few days after the master copyist died. “We accuse no one,” she says, “but any caravan passing a book market, lend us your eyes.”")
        cond(anyOf(role(Role.SCHOLAR), rep("scribes", 10)), nodeKind(NodeKind.CITY, NodeKind.TOWN, NodeKind.GREAT_MARKET), maxDay(115))
        weight = 12.0
        art = "town"
        choice("نعد بالبحث عنه", "Promise to look for it") {
            outcome("دوّنت بدور اسمك في دفتر الخزانة بخط أنيق: «حتى لا ننسى من وعد».", "Badour wrote your name in the library ledger in a neat hand: “So we don't forget who promised.”") {
                flag("fac_sc_search"); rep("scribes", 2); chain("fac_scribes_2", 5)
            }
        }
        choice("يفحص عالمنا الرفّ ودفتر الإعارة", "Have our scholar examine the shelf and the loan book") {
            requires(role(Role.SCHOLAR))
            outcome("في دفتر الإعارة سطر بخط مرتجف: كبير النسّاخ استعار الأطلس إلى بيته قبل موته بشهر. لم يُسرق إذن... بل لم يُرجع.", "In the loan book is a line in a shaky hand: the master copyist took the atlas home a month before he died. So it wasn't stolen. It was never returned.") {
                flag("fac_sc_search"); flag("fac_sc_clue"); chain("fac_scribes_2", 5)
            }
        }
        choice("للكتب أهلها", "Books have their own people") {
            outcome("عزّيت الخازنة في أطلسها ومضيت. ما زال في السوق ما يكفي من الكتب التي لم تضع.", "You offered the keeper your sympathies and moved on. The market still has plenty of books that aren't lost.")
        }
    },
    event("fac_scribes_2", Trigger.CHAIN) {
        title("ابن النسّاخ", "The Copyist's Son")
        text("الخيوط تقود إلى يوسف، ابن كبير النسّاخ الراحل، شاب هادئ بأصابع ملطخة بالحبر كأبيه. يقال إنه غارق في ديون تركها أبوه، وإن أمه مريضة، وإنه شوهد عند دكاكين الصرّافين بصرّة كبيرة ملفوفة بقماش. ويقال أيضًا إنه يبكي إذا ذُكر أبوه. رسالة من بدور تسأل: «لقيت شي؟ الورّاقين يحكون، والحكي يجرح».",
            "The threads lead to Yousef, son of the late master copyist, a quiet young man with ink-stained fingers like his father's. They say he's drowning in debts his father left, that his mother is ill, and that he was seen at the money-changers' stalls with a large bundle wrapped in cloth. They also say he weeps when his father is mentioned. A note from Badour asks: “Found anything? The scribes are talking, and talk wounds.”")
        art = "market"
        choice("نتتبّع الرهن ونكلّم يوسف", "Trace the pawn and speak to Yousef") {
            requires(flag("fac_sc_clue"))
            outcome("بما في دفتر الإعارة عرفت أين تبحث: يوسف رهن الأطلس ظانًّا أنه من مال أبيه. وجدت الرهن ووجدت يوسف.", "Thanks to the loan book you knew where to look: Yousef pawned the atlas believing it was his father's property. You found the pawn and you found Yousef.") { flag("fac_sc_pawn"); flag("fac_sc_yousef"); chain("fac_scribes_3", 4) }
        }
        choice("نسأل الصرّافين عن رهن كبير", "Ask the money-changers about a large pawn") {
            check(Skill.TRADE, 3)
            success("صرّاف ثرثار ذكر زميلًا عنده «كتاب بحجم باب» مرهون بمئتي دينار. وصلت إلى الرهن.", "A chatty money-changer mentioned a colleague holding “a book the size of a door” in pawn for two hundred dinars. You've found the pawn.") { flag("fac_sc_pawn"); chain("fac_scribes_3", 4) }
            failure("الصرّافون لا يتحدثون عن رهون غيرهم. خرجت بنظرات باردة فقط.", "Money-changers don't discuss other people's pawns. You left with nothing but cold looks.") { rep("money_changers", -1); chain("fac_scribes_3", 4) }
        }
        choice("نبحث عن يوسف في المقاهي", "Look for Yousef in the coffeehouses") {
            outcome("وجدته في زاوية مقهى يحدّق في فنجان بارد. حين ذكرت الأطلس، شحب ولم ينكر.", "You found him in a coffeehouse corner, staring into a cold cup. When you mentioned the atlas he went pale and didn't deny it.") { flag("fac_sc_yousef"); chain("fac_scribes_3", 4) }
        }
        choice("نكتفي بما بحثنا", "We've searched enough") {
            outcome("كتبت إلى بدور أنك لم تجد شيئًا يقينًا. الحقيقة أحيانًا تنتظر من هو أصبر منك.", "You wrote Badour that you'd found nothing certain. Sometimes the truth waits for someone more patient.")
        }
    },
    event("fac_scribes_3", Trigger.CHAIN) {
        title("كتاب بحجم باب", "A Book the Size of a Door")
        text("الأطلس عند الصرّاف بو مشاري، رهنًا بمئتي دينار، والأجل بعد أيام. بعدها سيبيعه لوجيه من السوق الكبير يجمع الخرائط، ويقال إنه يقطّع الكتب ويبيع أوراقها مفردة لأنها أربح. يوسف يقف بعيدًا لا يرفع عينيه: «حسبته حق أبوي... أمي تعبانة، والدين يكبر». وبو مشاري يهز كتفيه: «الرهن رهن، يا ولد».",
            "The atlas is with Bu Mishari the money-changer, pawned for two hundred dinars, and the term runs out in days. After that he'll sell it to a Great Market notable who collects maps and, rumour has it, cuts books apart to sell the pages singly because it pays better. Yousef stands apart, eyes down. “I thought it was my father's. My mother's sick, and the debt keeps growing.” Bu Mishari shrugs. “A pawn is a pawn, lad.”")
        art = "market"
        choice("نفكّ الرهن من مالنا", "Redeem the pawn with our own money") {
            requires(gold(200))
            outcome("عدّ بو مشاري الدنانير ببطء، ثم سلّمك الأطلس. ثقيل كضمير مرتاح.", "Bu Mishari counted the coins slowly, then handed you the atlas. It's as heavy as a clear conscience.") { gold(-200); flag("fac_sc_redeemed"); chain("fac_scribes_4", 5) }
        }
        choice("نفاوض على تمديد الأجل", "Negotiate an extension") {
            requires(flag("fac_sc_pawn"))
            check(Skill.TRADE, 3)
            success("ذكّرت بو مشاري أن من يبيع أطلس الورّاقين يخسر زبائن الورّاقين. مدّ الأجل شهرًا.", "You reminded Bu Mishari that whoever sells the scribes' atlas loses the scribes' custom. He extended the term a month.") { flag("fac_sc_time"); chain("fac_scribes_4", 5) }
            failure("بو مشاري لا يتزحزح: «الأجل أجل». الوقت يضيق.", "Bu Mishari won't budge. “A term is a term.” Time is running short.") { chain("fac_scribes_4", 5) }
        }
        choice("نقنع يوسف أن يعترف للورّاقين", "Persuade Yousef to confess to the scribes") {
            requires(flag("fac_sc_yousef"))
            outcome("مشى يوسف إلى الخزانة ورأسه منكّس، وخرج منها ورأسه مرفوع قليلًا. بدور لم تصرخ، بل جمعت الورّاقين.", "Yousef walked into the library with his head bowed and came out with it raised a little. Badour didn't shout; she called the scribes together.") { flag("fac_sc_confess"); chain("fac_scribes_4", 5) }
        }
        choice("نخبر الورّاقين ونتركهم يتصرفون", "Tell the scribes and let them handle it") {
            outcome("كتبت إلى بدور بكل ما تعرف. الورّاقون يعرفون الكتب، ولعلهم يعرفون الصرّافين أيضًا.", "You wrote Badour everything you knew. The scribes know books; perhaps they know money-changers too.") { flag("fac_sc_told"); chain("fac_scribes_4", 5) }
        }
    },
    event("fac_scribes_4", Trigger.CHAIN) {
        title("الوجيه جامع الخرائط", "The Map Collector")
        text("يصل الوجيه راكان من السوق الكبير، بثوب لا يعرف الغبار وخادم يحمل صندوق فضة. يريد الأطلس كاملًا، ويعرض ثمنًا يُسكت أي صرّاف. «الكتب في الخزائن تنام»، يقول بابتسامة، «وعندي تعيش في قصور». الورّاقون يقولون إن قصوره مليئة بأوراق مقطوعة من كتب كانت كاملة. والجميع ينظر إليك بانتظار الجواب.",
            "Rakan, a notable of the Great Market, arrives in a robe that has never met dust, with a servant carrying a chest of silver. He wants the atlas whole and offers a price that would silence any money-changer. “In libraries, books sleep,” he says with a smile. “With me, they live in palaces.” The scribes say his palaces are full of pages cut from books that were once whole. Everyone looks to you for an answer.")
        art = "town"
        choice("نرفض عرضه: الأطلس للخزانة", "Refuse him: the atlas goes back to the library") {
            requires(flag("fac_sc_redeemed"))
            outcome("ابتسم راكان ابتسامة من لا يعتاد الرفض، ورحل بصندوقه. الورّاقون حملوك على الأكتاف تقريبًا.", "Rakan smiled the smile of a man unused to refusal and left with his chest. The scribes very nearly carried you on their shoulders.") { flag("fac_sc_kept"); chain("fac_scribes_5", 6) }
        }
        choice("نعرض عليه نسخة فاخرة بدل الأصل", "Offer him a fine copy instead of the original") {
            requires(anyOf(flag("fac_sc_time"), flag("fac_sc_confess"), flag("fac_sc_told")))
            check(Skill.LORE, 3)
            success("أقنعته أن نسخة بخط الورّاقين الأحياء أندر من أصل يملكه غيره. دفع ثمن النسخة، وبه فُكّ الرهن.", "You convinced him that a copy in the hand of living scribes is rarer than an original others have owned. He paid for the copy, and that paid off the pawn.") { flag("fac_sc_copy"); chain("fac_scribes_5", 6) }
            failure("هزّ رأسه: «أنا ما أشتري نسخ». وانتهى الأجل، فاشترى الأصل من بو مشاري.", "He shook his head. “I don't buy copies.” The term ran out, and he bought the original from Bu Mishari.") { chain("fac_scribes_5", 6) }
        }
        choice("نبيعه الأطلس بربح", "Sell him the atlas at a profit") {
            requires(flag("fac_sc_redeemed"))
            outcome("عدّ الخادم الفضة في يدك، وحمل راكان الأطلس كمن يحمل صيدًا. لم ينظر إليك أحد من الورّاقين.", "The servant counted silver into your hand, and Rakan carried off the atlas like a hunting trophy. Not one scribe would look at you.") { gold(320); flag("fac_sc_sold"); chain("fac_scribes_5", 6) }
        }
        choice("ندع الأمور تجري في أعنّتها", "Let events take their course") {
            outcome("لم تتدخل. الكتب لها أقدار كالبشر، وبعض الأقدار قاسية.", "You stayed out of it. Books have fates like people, and some fates are harsh.") { chain("fac_scribes_5", 6) }
        }
    },
    event("fac_scribes_5", Trigger.CHAIN) {
        title("ما يبقى من الحبر", "What the Ink Leaves")
        text("رسالة من الخزانة بخط بدور الأنيق، مختومة بشمع بنفسجي. فيها خبر الأطلس كما انتهى، وشكر أو عتاب بحسب ما فعلت، وسطر في آخرها عن عفراء، الناسخة الشابة التي ترسم الدروب بخطوط كالشعر: «تقول إن خريطة صادقة واحدة تنقذ قوافل ما وُلدت بعد، وتسأل إن كانت قافلتك منها».",
            "A letter from the library in Badour's neat hand, sealed with violet wax. It tells how the atlas affair ended, with thanks or reproach according to what you did, and a line at the end about Afra, the young copyist who draws roads in lines as fine as hair: “She says one honest map can save caravans not yet born, and asks whether yours might be one of them.”")
        art = "town"
        choice("نقبل نسخة الأطلس هدية الخزانة", "Accept a copy of the atlas from the library") {
            requires(anyOf(flag("fac_sc_kept"), flag("fac_sc_copy")))
            outcome("نسخ الورّاقون لك دروب الأطلس في مجلد صغير يدخل الخُرج. الخزانة تفخر بك، والوجيه راكان يذكرك في مجالس السوق بغير الخير.", "The scribes copied the atlas's roads for you into a small volume that fits a saddlebag. The library is proud of you; Rakan mentions you unkindly in the Market's salons.") {
                item("route_atlas"); rep("scribes", 15); rep("great_market", -5)
            }
        }
        choice("نرحب بعفراء في القافلة", "Welcome Afra into the caravan") {
            requires(anyOf(flag("fac_sc_kept"), flag("fac_sc_copy")), lacksCrew("afra"))
            outcome("وصلت عفراء بأقلامها ورقوقها، وأول ما فعلته أنها صحّحت خريطتك. الورّاقون يدعون لكما بطول الطريق.", "Afra arrived with her pens and parchments, and the first thing she did was correct your map. The scribes wish you both long roads.") {
                recruit("afra"); rep("scribes", 10)
            }
        }
        choice("نقبل دعوة راكان إلى مجلسه", "Accept Rakan's invitation to his salon") {
            requires(flag("fac_sc_sold"))
            outcome("في مجلس راكان يعاملك وجهاء السوق كواحد منهم. أما الورّاقون فأغلقوا خزانتهم في وجهك.", "In Rakan's salon the Market's notables treat you as one of their own. The scribes, meanwhile, have shut their library to you.") {
                rep("great_market", 8); rep("scribes", -12)
            }
        }
        choice("نطوي الرسالة ونمضي", "Fold the letter and ride on") {
            outcome("في ذيل الرسالة عرض من الورّاقين لحمل صناديق كتب إلى خزانة بعيدة. والحبر، كالعادة، لم يجف بعد.", "At the foot of the letter, the scribes offer you a contract to carry crates of books to a distant library. The ink, as usual, is still wet.") {
                rep("scribes", 3); offerContract("library_crates")
            }
        }
    },
)

// ============================================================================ HOUSE OF EXCHANGE
private val MONEY_CHANGERS_ARC: List<EventDef> = listOf(
    event("fac_money_changers_1", Trigger.TOWN) {
        title("سفتجة بحبر غلط", "A Bill in the Wrong Ink")
        text("في بيت الصرف بـ{node} ترفع الصيرفية شمسة سفتجة إلى ضوء النافذة وتقطّب. الخط كامل، والختم كامل، والتوقيع أجمل من الأصل. لكن الحبر أسود لامع، وحبر بيت الصرف يميل إلى البني. «هذي سادس ورقة مزوّرة هالشهر»، تقول بصوت خافت. «إذا انتشر الخبر، ما عاد أحد يثق بورقة. تقدر تساعدنا يا طويل العمر؟»",
            "In the House of Exchange in {node}, the money-changer Shamsa holds a bill of exchange up to the window and frowns. The hand is perfect, the seal is perfect, the signature finer than the original. But the ink is glossy black, and the House's ink leans brown. “That's the sixth forgery this month,” she says quietly. “If word gets out, nobody will trust paper again. Can you help us?”")
        cond(anyOf(rep("money_changers", 5), role(Role.NEGOTIATOR)), nodeKind(NodeKind.CITY, NodeKind.TOWN, NodeKind.PORT, NodeKind.GREAT_MARKET), maxDay(115))
        weight = 12.0
        art = "market"
        choice("نعد بتتبّع المزوّر", "Promise to track the forger") {
            outcome("أعطتك شمسة الورقة المزوّرة في كيس من جلد: «لا تضيّعها، هذي أصدق شاهد عندنا».", "Shamsa gave you the forged bill in a leather pouch. “Don't lose it. It's the most honest witness we've got.”") {
                flag("fac_mc_help"); rep("money_changers", 2); chain("fac_money_changers_2", 4)
            }
        }
        choice("يفحص مفاوضنا الورقة", "Let our negotiator study the bill") {
            requires(role(Role.NEGOTIATOR))
            outcome("شمّ مفاوضكم الحبر وفركه بإصبعه: «عفص وصمغ، حبر نسّاخ لا حبر صيارفة. هذا صاحب قلم، مب صاحب دكان».", "Your negotiator sniffed the ink and rubbed it with a fingertip. “Oak gall and gum: a copyist's ink, not a money-changer's. This is a man of the pen, not of the counter.”") {
                flag("fac_mc_help"); flag("fac_mc_ink"); chain("fac_money_changers_2", 4)
            }
        }
        choice("هذه همومهم لا همومنا", "Their worries, not ours") {
            outcome("تمنيت لشمسة التوفيق، وعددت دنانيرك مرتين قبل أن تخرج. احتياط لا يضر.", "You wished Shamsa luck and counted your coins twice on the way out. Caution never hurts.")
        }
    },
    event("fac_money_changers_2", Trigger.CHAIN) {
        title("أثر الحبر", "The Ink Trail")
        text("الأوراق المزوّرة كلها من ورق بائع واحد، والخط فيها لا يقدر عليه إلا نسّاخ ماهر تعلّم في مدرسة الورّاقين. رسول من شمسة يقول إن ورقتين جديدتين ظهرتا في سوق قريب، وإن بيت الصرف يفكر في وقف السفاتج كلها حتى يُمسك المزوّر. وهذا يعني أن نصف تجارة الدروب ستقف معها.",
            "Every forged bill is written on paper from a single seller, and the hand is one only a skilled copyist trained in the scribes' school could manage. A messenger from Shamsa says two fresh forgeries have turned up in a nearby market, and the House is considering suspending all bills of exchange until the forger is caught. Which would bring half the trade on the roads to a halt with them.")
        art = "market"
        choice("نتتبّع الحبر إلى دكان النسّاخ", "Follow the ink to the copyists' shop") {
            requires(flag("fac_mc_ink"))
            outcome("بائع الحبر يذكر زبونًا شابًّا يشتري العفص كثيرًا ويدفع بالقطعة الصغيرة. اسمه سلمان، صبي في دكان نسخ.", "The ink seller remembers a young customer who buys a lot of oak gall and pays in small coins. His name is Salman, an apprentice in a copying shop.") { flag("fac_mc_copyist"); chain("fac_money_changers_3", 4) }
        }
        choice("نقارن الخط بعيّنات النسّاخ", "Compare the hand with copyists' samples") {
            check(Skill.LORE, 3)
            success("في عيّنات الورّاقين خط يطابق تمامًا: ميل الكاف وذيل الياء. خط صبي اسمه سلمان.", "Among the scribes' samples is a perfect match: the slant of the kaf, the tail of the ya. The hand of an apprentice named Salman.") { flag("fac_mc_copyist"); chain("fac_money_changers_3", 4) }
            failure("الخطوط كلها تتشابه بعد الساعة الثالثة. خرجت بعينين محمرتين.", "After the third hour every hand looks alike. You came away with red eyes.") { chain("fac_money_changers_3", 4) }
        }
        choice("ننصب فخًّا بسفتجة طُعم", "Set a trap with a bait bill") {
            outcome("اتفقت مع شمسة على ورقة طُعم تُعرض للبيع بثمن مغرٍ، ومن يشتريها ليزوّر على مثالها يُتبع.", "You agreed with Shamsa on a bait bill offered at a tempting price; whoever buys it to copy from will be followed.") { flag("fac_mc_trap"); chain("fac_money_changers_3", 4) }
        }
        choice("نعيد الورقة إلى شمسة ونعتذر", "Return the bill to Shamsa and bow out") {
            outcome("أعدت الورقة واعتذرت. شمسة تفهّمت، وإن بدا التعب في عينيها.", "You returned the bill with your apologies. Shamsa understood, though the weariness showed in her eyes.")
        }
    },
    event("fac_money_changers_3", Trigger.CHAIN) {
        title("سلمان", "Salman")
        text("المزوّر صبي نسّاخ اسمه سلمان، نحيل كالقلم، يعيش مع أمه في غرفة فوق دكان معلّمه. أبوه مات مديونًا لبيت إقراض هدّد بأخذ البيت، فزوّر سلمان ست أوراق وسدّ بها الدين، ولم ينفق على نفسه فلسًا. حين يراك يعرف لماذا جئت، فيضع قلمه ويقول: «كنت أدري إن أحد بيجي. بس ما توقعت يكون وجهه طيب».",
            "The forger is a copyist's apprentice called Salman, thin as a pen, living with his mother in a room above his master's shop. His father died owing a lending house that threatened to take their home, so Salman forged six bills, paid off the debt, and spent not a coin on himself. When he sees you he knows why you've come. He sets down his pen. “I knew someone would come. I didn't expect a kind face.”")
        art = "town"
        choice("نواجهه على انفراد", "Confront him privately") {
            requires(flag("fac_mc_copyist"))
            outcome("اعترف بكل شيء، وأخرج من تحت الحصير دفترًا بكل ورقة زوّرها ولمن ذهبت. «اكتبها كلها، أبي أنام».", "He confessed everything and pulled from under the mat a notebook listing every bill he'd forged and where it went. “Write it all down. I want to sleep again.”") { flag("fac_mc_confession"); chain("fac_money_changers_4", 5) }
        }
        choice("ننتظر الفخ حتى يُطبق", "Wait for the trap to spring") {
            requires(flag("fac_mc_trap"))
            outcome("اشترى الطُعم وسيط من بيت الإقراض نفسه، وحين أُمسك سمّى سلمان فورًا. الوسيط يريد النجاة، والصبي يدفع الثمن.", "The bait was bought by a go-between from the very lending house, and once caught he named Salman at once. The go-between wants to save himself; the boy will pay.") { flag("fac_mc_confession"); rep("money_changers", 3); chain("fac_money_changers_4", 5) }
        }
        choice("نبلغ شمسة بما نعرف", "Tell Shamsa what we know") {
            outcome("أخبرت شمسة، فأرسلت رجالها إلى الدكان. سلمان لم يهرب، كان ينتظر.", "You told Shamsa, and she sent her men to the shop. Salman hadn't run; he'd been waiting.") { flag("fac_mc_reported"); chain("fac_money_changers_4", 5) }
        }
    },
    event("fac_money_changers_4", Trigger.CHAIN) {
        title("مجلس الصيارفة", "The Money-Changers' Council")
        text("في مجلس بيت الصرف يجلس كبار الصيارفة بعمائم بيضاء، وسلمان واقف أمامهم وأمه خلف الباب. شمسة تعرض الأمر: ست أوراق، كلها سُدّت من مال الدين نفسه، والصبي اعترف. أحد الكبار يريد العقوبة القصوى «عبرة للناس»، وآخر يتمتم بأن الصبي لم يسرق لنفسه. شمسة تلتفت إليك: «أنت اللي جبته. وش تقول؟»",
            "In the council room of the House of Exchange the senior money-changers sit in white turbans, with Salman standing before them and his mother waiting outside the door. Shamsa sets out the case: six bills, all repaid from the very debt they settled, and the boy has confessed. One elder wants the harshest penalty, “as a lesson”; another mutters that the boy didn't steal for himself. Shamsa turns to you. “You brought him in. What do you say?”")
        art = "market"
        choice("نقترح أن يخدم بيت الصرف كاشفًا للتزوير", "Propose he serve the House as a forgery-spotter") {
            requires(anyOf(flag("fac_mc_confession"), flag("fac_mc_reported")))
            check(Skill.TRADE, 3)
            success("«من يزوّر بهذي الدقة يكشف التزوير بأدق منها». ضحك الكبار، وصار سلمان كاتبًا لبيت الصرف بأجر يسدّ ما بقي.", "“Anyone who forges this well can spot forgeries even better.” The elders laughed, and Salman became the House's clerk, on a wage that will pay off the rest.") { flag("fac_mc_pardon"); chain("fac_money_changers_5", 6) }
            failure("لم يقتنع المجلس. حُكم على سلمان بالحبس حتى يسدّ ما عليه.", "The council wasn't persuaded. Salman was sentenced to confinement until his debt is paid.") { flag("fac_mc_punished"); chain("fac_money_changers_5", 6) }
        }
        choice("ندفع جزءًا من دينه", "Pay part of his debt") {
            requires(gold(100))
            outcome("وضعت مئة دينار على الطاولة. سكت المجلس، ثم قال أكبرهم: «إذا الغريب دفع، نحن أولى بالرحمة».", "You put a hundred dinars on the table. The council fell silent, then the eldest said, “If a stranger pays, we can certainly show mercy.”") { gold(-100); flag("fac_mc_pardon"); chain("fac_money_changers_5", 6) }
        }
        choice("نساعده على الهرب", "Help him slip away") {
            requires(flag("fac_mc_confession"))
            outcome("في الليل خرج سلمان وأمه مع قافلة ماشية إلى مدينة بعيدة. بيت الصرف يعرف من فتح الباب.", "That night Salman and his mother left with a livestock caravan for a distant city. The House knows who opened the door.") { flag("fac_mc_fled"); rep("money_changers", -5); chain("fac_money_changers_5", 6) }
        }
        choice("نتركه لحكم المجلس", "Leave him to the council's judgement") {
            outcome("قلت إن الحكم للمجلس. حُكم عليه بالحبس حتى يسدّ، وأمه تبكي خلف الباب.", "You said judgement belongs to the council. He was sentenced to confinement until he pays, and his mother wept behind the door.") { flag("fac_mc_punished"); chain("fac_money_changers_5", 6) }
        }
    },
    event("fac_money_changers_5", Trigger.CHAIN) {
        title("ورقة لا تُزوّر", "A Bill No One Can Forge")
        text("يلحق بك رسول بيت الصرف بكيس جلد مختوم ورسالة من شمسة. السفاتج عادت تجري على الدروب، والتجار يثقون بالورق من جديد. وفي الرسالة سطر عن خلف، كبير كتّاب بيت الصرف، الذي يعدّ الدنانير بأصابع لا ترتجف: «تعب من الدكاكين، ويسأل إن كانت قافلتك تحتاج من يقرأ العقد مرتين قبل أن يُوقّع».",
            "A messenger from the House of Exchange catches up with you, carrying a sealed leather pouch and a letter from Shamsa. Bills of exchange are moving on the roads again, and traders trust paper once more. There's a line in the letter about Khalaf, the House's senior clerk, who counts coins with fingers that never tremble: “He's tired of counting-rooms, and asks whether your caravan needs someone who reads a contract twice before signing.”")
        art = "road"
        choice("نرحب بخلف في القافلة", "Welcome Khalaf into the caravan") {
            requires(flag("fac_mc_pardon"), lacksCrew("khalaf"))
            outcome("وصل خلف بحقيبة صغيرة ودفتر كبير، وأول ما فعله أنه راجع حساباتك ووجد فيها خطأين. بيت الصرف ممتن، والورّاقون أيضًا.", "Khalaf arrived with a small bag and a large ledger, and the first thing he did was go over your accounts and find two mistakes. The House is grateful, and so are the scribes.") {
                recruit("khalaf"); rep("money_changers", 10); rep("scribes", 5)
            }
        }
        choice("نقبل ميزان بيت الصرف", "Accept the House's scales") {
            requires(anyOf(flag("fac_mc_pardon"), flag("fac_mc_punished")))
            outcome("ميزان صيارفة بكفّتين من نحاس، لا يميل لأحد. بيت الصرف يعدّك من أهله. والورّاقون يتذكرون صبيهم المحبوس بمرارة إن لم يُعفَ عنه.", "A money-changer's balance with brass pans that favour no one. The House counts you as family. The scribes, if their apprentice is still confined, remember it bitterly.") {
                item("merchant_scales"); rep("money_changers", 15); rep("scribes", -6)
            }
        }
        choice("نفتح هدية سلمان", "Open Salman's gift") {
            requires(flag("fac_mc_fled"))
            outcome("ديوان شعر نسخه سلمان بيده في مدينته الجديدة، وعلى أول ورقة: «إلى الوجه الطيب». الورّاقون يحبونك، وبيت الصرف لا.", "A poetry collection Salman copied by hand in his new city, inscribed on the first page: “To the kind face.” The scribes love you; the House does not.") {
                item("poetry_diwan"); rep("scribes", 8); rep("money_changers", -8)
            }
        }
        choice("نشكر شمسة ونمضي", "Thank Shamsa and ride on") {
            outcome("في الكيس سفتجة حقيقية تحتاج من يحملها بعيدًا. «هذي بحبر بني»، كتبت شمسة، «وهذي ما أحد يقدر يزوّرها».", "In the pouch is a genuine bill that needs carrying far away. “This one's in brown ink,” Shamsa wrote, “and nobody can forge it.”") {
                rep("money_changers", 4); offerContract("exchange_bill")
            }
        }
    },
)

// ============================================================================ WEAVERS' GUILD
private val WEAVERS_ARC: List<EventDef> = listOf(
    event("fac_weavers_1", Trigger.TOWN) {
        title("أنوال بلا زُرقة", "Looms Without Blue")
        text("في دار رابطة النسّاجين بـ{node} نصف الأنوال واقف، والخيوط الحمراء والبيضاء معلّقة تنتظر لونًا لا يأتي. المعلّمة هيا، كبيرة النسّاجات، ترى بضاعتك من الأقمشة وتتنهد: «النيلة شحّت. صبّاغو السراة رفعوا السعر ومنعوا البيع، والسدو بلا أزرق مثل الليل بلا نجوم». ثم تنظر إليك بأمل: «أنت تمشي الدروب. دوّر لنا زُرقة».",
            "In the Weavers' Guild hall in {node}, half the looms stand idle, red and white threads hanging in wait for a colour that won't come. Master weaver Haya eyes your bales of cloth and sighs. “Indigo has run dry. The highland dyers have raised their price and stopped selling, and sadu without blue is like a night without stars.” Then she looks at you hopefully. “You walk the roads. Find us some blue.”")
        cond(anyOf(hasCategory(GoodCategory.TEXTILE, 8), rep("weavers", 10)), nodeKind(NodeKind.TOWN, NodeKind.CITY, NodeKind.GREAT_MARKET), maxDay(115))
        weight = 12.0
        art = "market"
        choice("نفاوض صبّاغي السراة", "Go and bargain with the highland dyers") {
            outcome("كتبت هيا رسالة تعريف بخط مرتعش من الغضب، ثم مزّقتها وكتبت غيرها بأدب.", "Haya wrote a letter of introduction in a hand shaking with anger, then tore it up and wrote a politer one.") {
                flag("fac_wv_highland"); chain("fac_weavers_2", 5)
            }
        }
        choice("نبحث عن زرقة أخرى غير النيلة", "Search for another blue") {
            outcome("ضحكت هيا: «جدّاتنا كانوا يقولون فيه زُرقة في الوادي، بس ماتت الحكاية معهم». ودلّتك على عشّابة تعرف الأعشاب.", "Haya laughed. “Our grandmothers spoke of a blue in the wadis, but the secret died with them.” She pointed you to a herbalist who knows plants.") {
                flag("fac_wv_herbs"); chain("fac_weavers_2", 5)
            }
        }
        choice("نبيع الرابطة نيلتنا بسعر عادل", "Sell the guild our indigo at a fair price") {
            requires(hasGood("indigo", 2))
            outcome("أخذت هيا النيلة كمن يأخذ دواء. دارت الأنوال يومًا كاملًا، والرابطة لن تنسى.", "Haya took the indigo like medicine. The looms ran a full day, and the guild won't forget.") {
                good("indigo", -2); gold(80); rep("weavers", 5); flag("fac_wv_highland"); chain("fac_weavers_2", 5)
            }
        }
        choice("نتمنى لهم الصبر ونمضي", "Wish them patience and move on") {
            outcome("شكرتك هيا على كل حال، وعادت تعدّ الخيوط الحمراء كأنها تعدّ الأيام.", "Haya thanked you anyway and went back to counting red threads as if counting the days.")
        }
    },
    event("fac_weavers_2", Trigger.CHAIN) {
        title("زُرقتان", "Two Blues")
        text("الطريقان يتضحان. صبّاغو السراة لهم حجتهم: حقول النيلة عطشت هذا الموسم، وهم يشكّون أن الرابطة تعيد بيع نيلتهم في الأسواق البعيدة بضعف الثمن. وفي الطريق الآخر، العشّابة هند تقول إن في وادٍ بعيد نبتة يزرقّ ورقها إذا نُقع وخُمّر، لونها أفتح من النيلة، لكنها زُرقة. ورسالة من هيا: «أي طريق تمشي، الأنوال تنتظر».",
            "Both paths come clear. The highland dyers have their reasons: the indigo fields went thirsty this season, and they suspect the guild of reselling their dye in distant markets at double the price. On the other path, Hind the herbalist says a distant wadi holds a plant whose leaves turn blue when soaked and fermented; paler than indigo, but blue all the same. A note from Haya: “Whichever road you take, the looms are waiting.”")
        art = "road"
        choice("نفاوض الصبّاغين على حصة عادلة", "Bargain with the dyers for a fair quota") {
            requires(flag("fac_wv_highland"))
            check(Skill.TRADE, 3)
            success("اتفقتم على حصة بسعر معقول، بشرط ألا تُباع النيلة إلا منسوجة. كتب الصبّاغون الشرط وختموه.", "You agreed a quota at a reasonable price, on condition the indigo is sold only as woven cloth. The dyers wrote the condition down and sealed it.") { flag("fac_wv_quota"); chain("fac_weavers_3", 4) }
            failure("الصبّاغون رفضوا بأدب جبلي صارم: «لا حصة لمن يبيع اسمنا».", "The dyers refused with stern highland courtesy. “No quota for those who sell our name.”") { chain("fac_weavers_3", 4) }
        }
        choice("نتبع هند إلى الوادي", "Follow Hind to the wadi") {
            requires(flag("fac_wv_herbs"))
            outcome("مشت هند أمامك تقطف وتشمّ وتكتب في دفترها، ثم توقفت عند شجيرات بأوراق خضراء داكنة: «هذي. جدّاتهم ما كانوا يكذبون».", "Hind walked ahead picking, sniffing and noting in her book, then stopped by shrubs with dark green leaves. “These. Their grandmothers weren't lying.”") { flag("fac_wv_plant"); chain("fac_weavers_3", 4) }
        }
        choice("نقترح على الرابطة موسمًا بألوان الصوف الطبيعية", "Suggest the guild weave a season in natural colours") {
            outcome("أعجبت الفكرة هيا أكثر مما توقعت: سدو بالأبيض والبني والأحمر الحنّائي، «مثل ما كانت أمي تنسج».", "Haya liked the idea more than you expected: sadu in white, brown and henna red, “the way my mother wove.”") { flag("fac_wv_natural"); chain("fac_weavers_3", 4) }
        }
        choice("نترك الزرقة لأهلها", "Leave the blue to those who know it") {
            outcome("أعدت الرسالة إلى هيا مع تمنياتك. للون أسرار لا تعرفها القوافل.", "You sent Haya back her letter with your good wishes. Colour has secrets caravans don't know.")
        }
    },
    event("fac_weavers_3", Trigger.CHAIN) {
        title("نيلة في الظلام", "Indigo in the Dark")
        text("في الليل يقترب من مخيمك رجلان بأكياس صغيرة ثقيلة: نيلة مهرّبة من مخازن السراة، بنصف ثمنها. «الرابطة تحتاجها، والصبّاغين ما يدرون»، يقول أحدهما. «وش الضرر؟ زُرقة بزُرقة». الأكياس تفوح برائحة النيلة الحادة، والرابطة فعلًا تحتاجها. لكن صبّاغي السراة يعرفون أكياسهم، ويعرفون من يحملها.",
            "At night two men approach your camp carrying small, heavy sacks: indigo smuggled out of the highland stores, at half price. “The guild needs it, and the dyers will never know,” says one. “What's the harm? Blue is blue.” The sacks reek sharply of indigo, and the guild really does need it. But the highland dyers know their own sacks, and they know who carries them.")
        art = "night"
        choice("نشتري النيلة المهرّبة للرابطة", "Buy the smuggled indigo for the guild") {
            outcome("دفعت واختفى الرجلان قبل أن تعدّ الأكياس. الأنوال ستدور، والجبل سيسأل.", "You paid, and the men vanished before you'd counted the sacks. The looms will turn, and the mountain will ask questions.") { gold(-40); flag("fac_wv_smuggled"); rep("highland_clans", -4); chain("fac_weavers_4", 5) }
        }
        choice("نصنع أحواض التخمير لورق هند", "Build fermenting vats for Hind's leaves") {
            requires(flag("fac_wv_plant"))
            check(Skill.LORE, 3)
            success("صرفت الرجلين، وقضيت الليل مع هند فوق الأحواض. عند الفجر طلع الخيط من الماء أخضر، ثم ازرقّ في الهواء أمام عينيك.", "You sent the men off and spent the night with Hind over the vats. At dawn the thread came out of the water green, then turned blue in the air before your eyes.") { flag("fac_wv_vat"); chain("fac_weavers_4", 5) }
            failure("فسد الخليط الأول وتعفّن، وتعلّمتما ما لا يجب فعله. ستحاولان مرة أخرى، بلا وقت كافٍ.", "The first batch spoiled and rotted, and you both learned what not to do. You'll try again, without enough time.") { days(1); chain("fac_weavers_4", 5) }
        }
        choice("نصرفهما ونبلّغ الصبّاغين", "Send them off and warn the dyers") {
            requires(anyOf(flag("fac_wv_quota"), flag("fac_wv_natural")))
            outcome("كتبت إلى صبّاغي السراة بأوصاف الرجلين. ردّوا بشكر مقتضب، وهذا كثير من أهل الجبل.", "You wrote to the highland dyers describing the two men. They replied with brief thanks, which is a lot, coming from mountain folk.") { flag("fac_wv_honest"); rep("highland_clans", 3); chain("fac_weavers_4", 5) }
        }
        choice("نصرفهما بأدب", "Send them off politely") {
            outcome("قلت إن قافلتك لا تحمل ما لا تستطيع أن تفتحه أمام الناس. هزّا كتفيهما ومضيا.", "You said your caravan carries nothing it couldn't open in public. They shrugged and left.") { chain("fac_weavers_4", 5) }
        }
    },
    event("fac_weavers_4", Trigger.CHAIN) {
        title("عرض الموسم", "The Season's Showing")
        text("الرابطة تعرض نسيج الموسم أمام تجار السوق، وكل نسّاجة تقف خلف نولها بفخر أو بقلق. هيا ترسل إليك: «اللي يُعرض اليوم يحدد عقودنا للسنة كلها». وفي الصف الأول يجلس مفتش من صبّاغي السراة، بعينين تفرّقان بين الأزرق والأزرق. الأقمشة مطوية تحت أقمشة بيضاء، تنتظر من يرفع الغطاء.",
            "The guild is showing the season's weaving to the Market traders, and every weaver stands behind her loom in pride or in dread. Haya sends word: “What's shown today decides our contracts for the whole year.” In the front row sits an inspector from the highland dyers, with eyes that can tell one blue from another. The cloth lies folded under white sheets, waiting for someone to lift the cover.")
        art = "market"
        choice("نكشف زرقة الوادي الجديدة", "Unveil the new wadi blue") {
            requires(flag("fac_wv_vat"))
            outcome("ساد صمت، ثم همس التجار: زُرقة أفتح من النيلة، كسماء الفجر. المفتش يكتب بسرعة وجبينه مقطّب.", "Silence, then the traders murmured: a blue paler than indigo, like the dawn sky. The inspector writes fast, frowning.") { flag("fac_wv_newblue"); chain("fac_weavers_5", 6) }
        }
        choice("نكشف نيلة السراة المشتراة بحق", "Unveil the honestly bought highland indigo") {
            requires(flag("fac_wv_quota"))
            outcome("أومأ المفتش برضا: نيلتهم، منسوجة كما اشترطوا. التجار يتنافسون على العقود.", "The inspector nodded, satisfied: their indigo, woven as agreed. The traders compete for contracts.") { flag("fac_wv_trueblue"); chain("fac_weavers_5", 6) }
        }
        choice("نكشف القماش المصبوغ بالنيلة المهرّبة", "Unveil the cloth dyed with smuggled indigo") {
            requires(flag("fac_wv_smuggled"))
            check(Skill.TRADE, 3)
            success("خلطت الأقمشة بذكاء بين أزرق وأزرق، والمفتش لم يجزم بشيء. التجار يدفعون جيدًا.", "You mixed the bolts cleverly, one blue among another, and the inspector couldn't be sure. The traders pay well.") { flag("fac_wv_risky"); chain("fac_weavers_5", 6) }
            failure("عرف المفتش نيلة مخازنه من أول نظرة. صادر الأقمشة، وانكسر وجه الرابطة.", "The inspector knew his stores' indigo at a glance. He confiscated the cloth, and the guild lost face.") { rep("weavers", -5); chain("fac_weavers_5", 6) }
        }
        choice("نكشف السدو بألوانه الطبيعية", "Unveil the sadu in its natural colours") {
            outcome("أبيض وبني وأحمر حنّائي. بعض التجار ابتسموا لذكرى بيوت أمهاتهم، واشتروا أكثر مما توقعت هيا.", "White, brown and henna red. Some traders smiled at memories of their mothers' tents and bought more than Haya dared hope.") { chain("fac_weavers_5", 6) }
        }
    },
    event("fac_weavers_5", Trigger.CHAIN) {
        title("خيط أزرق", "A Blue Thread")
        text("رسول الرابطة يصل بلفافة قماش مربوطة بخيط أزرق، وفيها رسالة هيا: الأنوال كلها تدور، والرابطة وقّعت عقود الموسم. وفي آخر الرسالة كتبت بخط أصغر: «هند العشّابة تقول إن دفترها امتلأ بنبات الدروب القريبة، وتسأل إن كانت قافلتك تمشي إلى وديان ما رأتها بعد».",
            "The guild's messenger arrives with a roll of cloth tied with blue thread, and inside is Haya's letter: every loom is turning, and the guild has signed the season's contracts. At the end she has added, in smaller writing: “Hind the herbalist says her notebook is full of the plants along the nearby roads, and asks whether your caravan travels to valleys she hasn't seen yet.”")
        art = "market"
        choice("نرحب بهند في القافلة", "Welcome Hind into the caravan") {
            requires(flag("fac_wv_newblue"), lacksCrew("hind"))
            outcome("جاءت هند بدفترها وكيس من ورق الزرقة. الرابطة تحتفل بلونها الجديد، وصبّاغو السراة يرون احتكارهم يذوب.", "Hind arrived with her notebook and a sack of the blue leaves. The guild is celebrating its new colour; the highland dyers watch their monopoly melt.") {
                recruit("hind"); rep("weavers", 15); rep("highland_clans", -6)
            }
        }
        choice("نقبل براقع الشمس من الرابطة", "Accept the guild's sun veils") {
            requires(anyOf(flag("fac_wv_trueblue"), flag("fac_wv_newblue")))
            outcome("براقع منسوجة بخيط أزرق تقي وجوه رجالك من الشمس والرمل. الرابطة ممتنة، والجبل راضٍ عن تجارة نظيفة.", "Veils woven with blue thread to shield your crew's faces from sun and sand. The guild is grateful, and the mountain approves of clean trade.") {
                item("sun_veils"); rep("weavers", 10); rep("highland_clans", 4)
            }
        }
        choice("نقبض ربح القماش", "Collect the profit on the cloth") {
            requires(flag("fac_wv_risky"))
            outcome("ربح ثقيل في الكيس. لكن صبّاغي السراة يسألون عن أكياسهم في كل سوق، واسمك يُذكر في أسئلتهم.", "A heavy profit in the purse. But the highland dyers are asking after their sacks in every market, and your name comes up in their questions.") {
                gold(150); rep("highland_clans", -8)
            }
        }
        choice("نشكر هيا ونمضي", "Thank Haya and move on") {
            outcome("في اللفافة أيضًا عقد لجلب خيوط للأنوال. «الأنوال جوعانة دايمًا»، كتبت هيا.", "The roll also holds a contract to bring thread for the looms. “Looms are always hungry,” Haya wrote.") {
                rep("weavers", 4); offerContract("weavers_looms")
            }
        }
    },
)

// ============================================================================ THE WOLF BAND
private val WOLVES_ARC: List<EventDef> = listOf(
    event("fac_wolves_1", Trigger.ARRIVAL) {
        title("سهم بشريط أسود", "An Arrow with a Black Ribbon")
        text("عند وصولك تجد سهمًا مغروزًا في الرمل، وعليه شريط أسود: علامة عصبة الذئب. وقبل أن يجف عرق جبينك يظهر فارس شاب بلا سلاح ظاهر، يرفع كفّيه: «أنا شبيب، رسول أم ذيبان. العصبة تعبت من دفن عيالها، وتبي صلح. وأنت، يا تاجر، حرس الدروب يسمعون منك». الإبل تلتفت إليه بقلق، ورجالك أكثر.",
            "As you arrive you find an arrow stuck in the sand with a black ribbon on it: the sign of the Wolf Band. Before the sweat has dried on your brow, a young rider appears with no weapon in sight and raises his palms. “I'm Shabib, messenger of Umm Dhiban. The Band is tired of burying its sons and wants a truce. And you, trader, are someone the Road Wardens listen to.” The camels eye him nervously; your crew more so.")
        cond(anyOf(repBelow("wolves", 0), rep("road_wardens", 15)), nodeKind(NodeKind.KHAN, NodeKind.WELL, NodeKind.PASS, NodeKind.CAMP), maxDay(115))
        weight = 12.0
        art = "raiders"
        choice("نقبل لقاء أم ذيبان", "Agree to meet Umm Dhiban") {
            outcome("ابتسم شبيب ابتسامة من لم يتوقع النجاح: «بعد أيام. لا تجيب حرس، ولا تجيب سيوف زيادة».", "Shabib smiled like someone who hadn't expected to succeed. “In a few days. Bring no Wardens, and no extra swords.”") {
                flag("fac_wf_meet"); chain("fac_wolves_2", 5)
            }
        }
        choice("نطلب دليل حسن نية أولًا", "Ask for proof of good faith first") {
            check(Skill.TRADE, 3)
            success("فكّر شبيب ثم أومأ: «العصبة بترجع حمولة قافلة أخذناها الشهر الماضي. هذا دليلنا».", "Shabib thought, then nodded. “The Band will return a caravan's cargo we took last month. That's our proof.”") { flag("fac_wf_meet"); flag("fac_wf_proof"); chain("fac_wolves_2", 5) }
            failure("عبس شبيب: «الذيب ما يحلف مرتين». لكنه ترك موعد اللقاء قائمًا.", "Shabib scowled. “A wolf doesn't swear twice.” But he left the meeting standing.") { flag("fac_wf_meet"); chain("fac_wolves_2", 5) }
        }
        choice("نبلّغ حرس الدروب عن الرسول", "Report the messenger to the Road Wardens") {
            outcome("وصلت رسالتك إلى الحرس قبل أن يصل شبيب إلى عصبته. الحرس ممتنون، والذئاب لن تنسى.", "Your message reached the Wardens before Shabib reached his band. The Wardens are grateful; the Wolves won't forget.") { rep("road_wardens", 4); rep("wolves", -4) }
        }
        choice("نصرفه بلا وعد", "Send him off with no promises") {
            outcome("أعطيته ماءً للطريق وقلت إن تجارتك لا تحتمل الحروب ولا الصلح. أومأ وانصرف.", "You gave him water for the road and said your trade can bear neither wars nor treaties. He nodded and rode off.") { water(-2) }
        }
    },
    event("fac_wolves_2", Trigger.CHAIN) {
        title("خيمة أم ذيبان", "Umm Dhiban's Tent")
        text("شبيب يقودك إلى مضرب بين صخور الحرّة. أم ذيبان امرأة صلبة الملامح، تقود العصبة منذ سقط أخوها. شروطها واضحة: تكفّ العصبة عن الدرب الغربي، ويفتح الحرس آبار الأطراف الثلاث لعوائلها، ويُعفى عن غارات مضت. «ما نبي ذهب»، تقول. «نبي ماء وعيال يكبرون». وبجانبها رجل يعرفه رجالك: ذياب، الذي خلع شارة العصبة قبل سنين.",
            "Shabib leads you to a camp among the rocks of the lava field. Umm Dhiban is a woman with a hard-set face who has led the Band since her brother fell. Her terms are clear: the Band leaves the western road alone, the Wardens open the three march wells to the Band's families, and past raids are pardoned. “We don't want gold,” she says. “We want water, and children who grow up.” Beside her sits a man your crew recognise: Dhiyab, who took off the Band's token years ago.")
        art = "camp"
        choice("نحمل الشروط إلى الحرس", "Carry the terms to the Wardens") {
            outcome("كتبت الشروط بيدك وختمتها أم ذيبان بخاتم من عظم. قال ذياب: «أنا بجي معك. أعرف الطرفين».", "You wrote out the terms yourself and Umm Dhiban sealed them with a bone ring. Dhiyab said, “I'll come with you. I know both sides.”") {
                flag("fac_wf_envoy"); chain("fac_wolves_3", 4)
            }
        }
        choice("نستلم الحمولة المردودة دليلًا", "Take the returned cargo as proof") {
            requires(flag("fac_wf_proof"))
            outcome("ساق رجال العصبة جمالًا محمّلة بما أخذوه، لم يُفتح منه كيس. «للحرس»، قالت أم ذيبان، «حتى يعرفون إن كلمتنا كلمة».", "Band riders led in camels loaded with what they'd taken, not a sack opened. “For the Wardens,” said Umm Dhiban, “so they know our word is our word.”") {
                flag("fac_wf_envoy"); flag("fac_wf_goods"); chain("fac_wolves_3", 4)
            }
        }
        choice("ندفع لأنفسنا أمانًا ونترك السياسة", "Buy safe passage for ourselves and leave the politics") {
            requires(gold(60))
            outcome("قبلت أم ذيبان صرّتك: «قافلتك آمنة هالموسم. أما الصلح الكبير، فلغيرك». صلح صغير خير من لا شيء.", "Umm Dhiban accepted your purse. “Your caravan is safe this season. The great truce is for someone else.” A small peace beats none.") { gold(-60); rep("wolves", 8); rep("road_wardens", -3) }
        }
        choice("نعتذر ونغادر بسلام", "Apologise and leave in peace") {
            outcome("قلت إن الحمل أثقل من ظهرك. أومأت أم ذيبان: «على الأقل جيت وسمعت». ورافقك شبيب إلى طرف الحرّة.", "You said the load was heavier than your back could bear. Umm Dhiban nodded. “At least you came and listened.” Shabib escorted you to the edge of the lava field.")
        }
    },
    event("fac_wolves_3", Trigger.CHAIN) {
        title("قائد الحرس", "The Wardens' Captain")
        text("القائد بندر من حرس الدروب يقرأ الشروط مرتين، ثم يرميها على البساط. «آبار وعفو؟ أنا دفنت رجال بسبب هالعصبة». ولكن في عينيه تعب لا غضب فقط. بعض فرسانه يهمسون بأن اللقاء فرصة لكمين ينهي العصبة كلها، وذياب يسمع ويشد على قبضته. بندر يلتفت إليك: «إقنعني، أو اطلع».",
            "Captain Bandar of the Road Wardens reads the terms twice, then tosses them onto the rug. “Wells and a pardon? I've buried men because of that band.” Yet there's weariness in his eyes, not only anger. Some of his riders whisper that the meeting is a chance for an ambush to finish the Band for good, and Dhiyab hears and clenches his fist. Bandar turns to you. “Convince me, or get out.”")
        art = "camp"
        choice("نعرض الحمولة المردودة", "Show him the returned cargo") {
            requires(flag("fac_wf_goods"))
            outcome("فتح بندر أكياس القافلة المسروقة كيسًا كيسًا، كاملة. سكت طويلًا ثم قال: «هذا أول ذيب يرجّع شي».", "Bandar opened the stolen caravan's sacks one by one, all intact. He was quiet a long while. “That's the first wolf I've seen give anything back.”") { flag("fac_wf_trust"); chain("fac_wolves_4", 5) }
        }
        choice("نجادله بالحجة", "Argue the case") {
            check(Skill.TRADE, 3)
            success("سألته كم فارسًا خسر في عشر سنين، وكم بئرًا كانت ستكفي. لم يجب، لكنه أمر رجاله بلا كمين.", "You asked how many riders he'd lost in ten years, and how many wells would have been enough. He didn't answer, but he ordered his men: no ambush.") { flag("fac_wf_trust"); chain("fac_wolves_4", 5) }
            failure("هزّ رأسه: «نروح للقاء، وبعدها نشوف». والكمين ما زال في عيون فرسانه.", "He shook his head. “We go to the meeting, and then we'll see.” The ambush still shines in his riders' eyes.") { chain("fac_wolves_4", 5) }
        }
        choice("نحذّر العصبة من الكمين سرًّا", "Secretly warn the Band about the ambush") {
            outcome("أرسلت مع ذياب كلمة إلى أم ذيبان. خيانة للحرس، أو وفاء للعهد؛ يعتمد على من يحكي القصة.", "You sent word to Umm Dhiban through Dhiyab. Betrayal of the Wardens or loyalty to a promise; it depends who tells the story.") { flag("fac_wf_warned"); rep("road_wardens", -5); rep("wolves", 5); chain("fac_wolves_4", 5) }
        }
        choice("نسلّم الشروط ونتنحى", "Deliver the terms and step aside") {
            outcome("وضعت الشروط بين يديه وتنحيت. القرار للرجال الذين دفنوا رجالًا.", "You left the terms in his hands and stepped aside. The decision belongs to men who've buried men.") { chain("fac_wolves_4", 5) }
        }
    },
    event("fac_wolves_4", Trigger.CHAIN) {
        title("لقاء البئر الناشفة", "Meeting at the Dry Well")
        text("عند بئر ناشفة بين الحرّة والسهل: أم ذيبان وفرسانها في جهة، والقائد بندر ورجاله في جهة، وذياب وأنت في المنتصف. الكلام يبدأ ثقيلًا ثم يلين. وفجأة يظهر على التل عشرة فرسان من شبان العصبة يقودهم دغيّم، يصيح أن الصلح ذلّ وأن الذيب لا يشرب من يد الحارس. الخيول تنتفض، والأيدي تتجه إلى السيوف.",
            "At a dry well between the lava field and the plain: Umm Dhiban and her riders on one side, Captain Bandar and his men on the other, and Dhiyab and you in the middle. The talk starts heavy, then softens. Suddenly ten young Band riders appear on the ridge, led by Dughaym, shouting that a truce is humiliation and a wolf doesn't drink from a warden's hand. Horses start, and hands move towards swords.")
        art = "raiders"
        choice("نقف بين الطرفين بلا سلاح", "Stand between the sides, unarmed") {
            requires(flag("fac_wf_trust"))
            check(Skill.TRADE, 3)
            success("مشيت إلى منتصف الساحة رافعًا كفيك. نزلت أم ذيبان عن فرسها ووقفت معك، ثم نزل بندر. وجد دغيّم نفسه وحيدًا على التل.", "You walked to the middle with your palms raised. Umm Dhiban dismounted and stood beside you, then Bandar did the same. Dughaym found himself alone on the ridge.") { flag("fac_wf_truce"); chain("fac_wolves_5", 6) }
            failure("ارتفع صوتك ولم يسمعه أحد. تفرّق الجمع في غبار وشتائم، والصلح ضاع هذه المرة.", "You raised your voice and nobody heard it. The gathering broke up in dust and curses, and the truce was lost, this time.") { chain("fac_wolves_5", 6) }
        }
        choice("نترك العصبة تكبح شبانها", "Let the Band rein in its own") {
            requires(flag("fac_wf_warned"))
            outcome("بفضل تحذيرك جاءت أم ذيبان مستعدة: أحاط رجالها بدغيّم قبل أن ينزل التل. العصبة تدين لك بكلمة.", "Thanks to your warning, Umm Dhiban came prepared: her riders surrounded Dughaym before he was off the ridge. The Band owes you its word.") { flag("fac_wf_pact"); chain("fac_wolves_5", 6) }
        }
        choice("نقاتل شبان دغيّم مع الحرس", "Fight Dughaym's riders alongside the Wardens") {
            outcome("اندفع دغيّم ورفاقه نحوكم. لا مجد في ضرب شبان غاضبين، لكن السيوف خرجت.", "Dughaym and his companions charged. There's no glory in fighting angry young men, but the blades are out.") { flag("fac_wf_brawl"); rep("road_wardens", 4); rep("wolves", -4); encounter("wolf_band_riders"); chain("fac_wolves_5", 6) }
        }
        choice("نسحب قافلتنا من الساحة", "Pull our caravan out of the clearing") {
            outcome("انسحبت قبل أن يبدأ أي شيء. ما حدث بعدها ستسمعه من الآخرين.", "You withdrew before anything started. What happened next, you'll hear from others.") { chain("fac_wolves_5", 6) }
        }
    },
    event("fac_wolves_5", Trigger.CHAIN) {
        title("صلح الذئب", "The Wolf's Truce")
        text("يصل إليك شبيب وحده، وهذه المرة يبتسم بلا حذر. يحمل أخبار الأطراف: الدرب الغربي هادئ أو مضطرب بحسب ما جرى عند البئر، وأم ذيبان تبعث إليك سلامها. ومعه ذياب، الحارس الذي خلع الشارة، يقف صامتًا كعادته، ثم يقول: «تعبت من الوقوف بين الطرفين. يمكن أوقف مع قافلة بدالها».",
            "Shabib comes to you alone, and this time he smiles without caution. He brings news from the marches: the western road is quiet or troubled, depending on what happened at the well, and Umm Dhiban sends her greetings. Dhiyab, the guard who took off the token, is with him, silent as ever, until he says: “I'm tired of standing between two sides. Maybe I'll stand with a caravan instead.”")
        art = "road"
        choice("نشهد الصلح الكبير", "Witness the great truce") {
            requires(flag("fac_wf_truce"))
            outcome("فُتحت آبار الأطراف، وسكت الدرب الغربي. اسمك في الصلح يُتلى في المضارب والمحطات، والحرس، على مضض، يحترمونه.", "The march wells were opened and the western road fell quiet. Your name is recited with the truce in camps and halts alike, and the Wardens, grudgingly, respect it.") {
                rep("wolves", 15); rep("road_wardens", 3); renown(10)
            }
        }
        choice("نرحب بذياب في القافلة", "Welcome Dhiyab into the caravan") {
            requires(anyOf(flag("fac_wf_truce"), flag("fac_wf_pact")), lacksCrew("dhiyab"))
            outcome("حمل ذياب سيفه ولحق بإبلك. «أعرف أسماء الرجال اللي ممكن يعترضونك»، قال، «وأعرف وش يبون».", "Dhiyab shouldered his sword and fell in with your camels. “I know the names of the men who might stop you,” he said, “and I know what they want.”") {
                recruit("dhiyab"); rep("wolves", 6)
            }
        }
        choice("نقبل حمام العصبة الزاجل", "Accept the Band's homing pigeons") {
            requires(flag("fac_wf_pact"))
            outcome("قفص حمام زاجل يعرف طريقه إلى مضارب العصبة. أرسل طيرًا قبل أن تعبر الأطراف، فلا يعترضك ذيب. الحرس لن يغفروا لك بسهولة.", "A cage of homing pigeons that know the way to the Band's camps. Send a bird before you cross the marches and no wolf will stop you. The Wardens won't forgive you easily.") {
                item("homing_pigeons"); rep("wolves", 15); rep("road_wardens", -10)
            }
        }
        choice("نشكر شبيب ونمضي", "Thank Shabib and ride on") {
            outcome("صافحت شبيب وودّعت ذياب. الدروب لا تُصلح في موسم واحد، لكنك حاولت. والحرس يعرفون ذلك.", "You shook Shabib's hand and bade Dhiyab farewell. Roads aren't mended in a single season, but you tried, and the Wardens know it.") {
                rep("road_wardens", 4); rumor()
            }
        }
    },
)

val FACTION_EVENTS: List<EventDef> =
    GREAT_MARKET_ARC + COAST_GUILD_ARC + HIGHLAND_CLANS_ARC + OASIS_LEAGUE_ARC + SAND_TRIBES_ARC + INCENSE_SOUTH_ARC +
        CAMELEERS_ARC + ROAD_WARDENS_ARC + SCRIBES_ARC + MONEY_CHANGERS_ARC + WEAVERS_ARC + WOLVES_ARC
