package qafila.content.events

import qafila.content.EventDef
import qafila.dsl.*
import qafila.model.*

/**
 * Personal story arcs for the CREW_C roster (late season and Pearl Coast specialists): two beats each.
 * Flags are prefixed with the crew id; several second beats wait for the late season (minDay).
 */
val CREW_EVENTS_C: List<EventDef> = listOf(
    // ================================================================ Ateeq the Old Captain
    event("ateeq_story_1", Trigger.CREW) {
        crew = "ateeq"
        art = "night"
        title("ملح على الريح", "Salt on the Wind")
        text("صار {actor} قليل الكلام منذ اشتدّ الحر. في مثل هذه الأيام تكون السفن على المغاصات في الغوص الكبير، وهذه أول مرة منذ أربعين سنة لا يكون معها. جلس الليلة يعقد خيطًا في لوح خشب صغير ويهمس بأسماء النجوم، ثم رفع رأسه: «تبي أعلّمك الكمال؟ نقيس به النجم مثل ما نقيس العمق. البحر ما يعطيه إلا للصبور».",
            "{actor} has grown quiet since the heat set in. This is the season the fleet is out on the banks for the great dive, and for the first time in forty years he isn't with them. Tonight he sits knotting a cord to a little wooden board, murmuring star names, then looks up. 'Want me to teach you the kamal? You measure a star with it the way you sound the depth. The sea only gives it to the patient.'")
        choice("نتعلّم الكمال منه", "Learn the kamal from him") {
            check(Skill.NAVIGATION, 3)
            success("مع الفجر صرت تقيس ارتفاع النجم بعرض أصابعك وعقد الخيط. قدّم لك عتيق اللوح: «خذه. أنا أحفظ النجوم، أنت محتاجه أكثر».",
                "By dawn you can measure a star's height in finger-widths and knots. Ateeq hands you the board: 'Keep it. I know the stars by heart — you need it more than I do.'") {
                item("kamal"); actorMorale(8); flag("ateeq_kamal")
            }
            failure("تشابكت العقد حتى صار الخيط عشّ طائر. ضحك عتيق: «أنا أخذت ثلاث مواسم. لا تستعجل».",
                "The knots tangle until the cord looks like a bird's nest. Ateeq laughs: 'Took me three seasons. Don't rush it.'") {
                actorMorale(3)
            }
        }
        choice("نطلب منه أهازيج البحر", "Ask him for the old sea songs") {
            outcome("علّم عتيق الرجال ردّة النهّام وضرب الكفوف، فصارت الإبل تمشي على الإيقاع، وصار هو يبتسم كمن رجع إلى سطح سفينته.",
                "Ateeq teaches the crew the singer's call and the clapping answer, until the camels are walking in time and he's smiling like a man back on his own deck.") {
                morale(6); actorMorale(6); flag("ateeq_songs")
            }
        }
        choice("البحر صار وراءك يا نوخذة", "The sea is behind you, captain") {
            outcome("أومأ عتيق ودسّ اللوح في حزامه. «صدقت». لكنه بقي ينظر إلى الأفق كأنه ينتظر شراعًا.",
                "Ateeq nods and tucks the board into his sash. 'True enough.' But he keeps watching the horizon as if waiting for a sail.") {
                actorMorale(-8)
            }
        }
    },
    event("ateeq_story_2", Trigger.CREW) {
        crew = "ateeq"
        art = "coast"
        title("القفّال", "The Fleet Comes Home")
        cond(minDay(60))
        text("وصل ساعٍ من الساحل يلهث: انتهى الغوص، والسفن راجعة في القفّال، وبحّارة {actor} القدامى يريدون نوخذتهم على الشاطئ ليستقبلهم كما كان يفعل. ومع الرسالة سطر من النوخذة الشاب الذي اشترى سفينته: «نحتاج معلّمًا يعرف النجوم في الموسم الجاي». قرأ عتيق الرسالة مرتين، ثم طواها ببطء شديد.",
            "A breathless runner arrives from the coast: the diving is over, the boats are coming home for the qaffal, and {actor}'s old crew want their captain on the shore to welcome them as he always did. There's a line, too, from the young captain who bought his boom: 'We need a navigator who knows the stars next season.' Ateeq reads it twice, then folds it very, very slowly.")
        choice("نغنّي لهم من هنا", "Sing them home from here") {
            requires(flag("ateeq_songs"))
            outcome("وقف الرجال على كثيب وأنشدوا ردّة النهّام بصوت واحد، وحمل الساعي الأهزوجة إلى الشاطئ. بعد أيام وصلت صرّة لؤلؤ: «من بحّارتك، يا نوخذة».",
                "The crew stand on a dune and sing the call-and-answer as one, and the runner carries the song back to the shore. Days later a pouch of pearls arrives: 'From your sailors, captain.'") {
                good("pearls", 2); rep("coast_guild", 5); morale(5)
            }
        }
        choice("نريه ما تعلّمه تلميذه", "Show him what his student learned") {
            requires(flag("ateeq_kamal"))
            outcome("قدت القافلة تلك الليلة بالكمال وحدك، وعتيق يمشي خلفك صامتًا. عند الفجر قال: «العلم ما مات معي. أكمّل الموسم معكم». وكتب للنوخذة الشاب يعتذر.",
                "That night you lead the caravan by the kamal alone while Ateeq walks silently behind. At dawn he says: 'The knowledge won't die with me. I'll finish the season with you.' He writes the young captain a polite refusal.") {
                actorSkill(Skill.NAVIGATION, 1); actorMorale(12); reveal(2)
            }
        }
        choice("نتركه يعود إلى البحر", "Let him go back to the sea") {
            outcome("عانقكم عتيق واحدًا واحدًا، وترك لك خريطة نجومه القديمة. «البرّ بحر ناشف، وأنتم بحّارة طيّبين». وصلت بعدها هدية من طوائف الغوص.",
                "Ateeq embraces each of you in turn and leaves you his old star chart. 'Land is just a dry sea, and you're good sailors.' A gift from the divers' guild follows him.") {
                actorLeaves(); item("star_chart"); gold(60); rep("coast_guild", 8)
            }
        }
        choice("ما زلنا نحتاجك على الدرب", "We still need you on the road") {
            outcome("بقي عتيق، وأرسل للشاطئ سلامًا بدل نفسه. لكنه في تلك الليلة لم يعدّ النجوم، بل عدّ الأيام.",
                "Ateeq stays and sends the shore his greetings instead of himself. That night he doesn't count the stars; he counts the days.") {
                actorMorale(-8)
            }
        }
    },

    // ================================================================ Salma the Camel-Doctor
    event("salma_story_1", Trigger.CREW) {
        crew = "salma"
        art = "road"
        title("قطيع النقابة", "The Guild's Sick Herd")
        cond(season(SeasonPhase.SPRING, SeasonPhase.QAYZ))
        text("على جانب الدرب قافلة لنقابة الجمّالين، ونصف إبلها باركة تلهث من ضربة الحر. يقف بينها طبيب النقابة، شيخ مهيب بعمامة كبيرة، لا يدري ماذا يفعل. رأى {actor} تقترب فقال بازدراء: «طبيبة بادية؟ هذي إبل النقابة يا بنت». لم تردّ سلمى. كانت قد شمّرت عن ساعديها، وفتحت صرّتها، ونظرت إليك تنتظر الإذن.",
            "By the roadside sits a Cameleers' Guild string, half its camels down and panting from heatstroke. Among them stands the guild's doctor, an imposing old man in an enormous turban, at a complete loss. He sees {actor} approaching and sniffs: 'A steppe doctor? These are guild camels, girl.' Salma doesn't answer. Her sleeves are already rolled up and her pouch is open; she glances at you, waiting for the nod.")
        choice("تداويها", "Let her treat them") {
            check(Skill.ANIMALS, 3)
            success("بلّلت سلمى رؤوس الإبل وسقتها ماءً بملح وسمن، فقامت الواحدة تلو الأخرى قبل المغيب. خلع الطبيب العجوز عمامته ومسح جبينه: «من علّمك هذا؟» قالت: «جدّتي».",
                "Salma wets the camels' heads and drenches them with salted water and ghee, and one by one they rise before sunset. The old doctor takes off his turban and mops his brow. 'Who taught you that?' 'My grandmother.'") {
                days(1); rep("cameleers", 6); actorMorale(8); flag("salma_herd")
            }
            failure("نجت أغلب الإبل، لكن اثنتين لم تقوما. شكرها الطبيب بفتور، كأن الفضل للحظ.",
                "Most of the herd pulls through, but two camels never rise. The doctor thanks her coolly, as if luck deserved the credit.") {
                days(1); rep("cameleers", 2); actorMorale(-4)
            }
        }
        choice("نبرّد الإبل بمائنا", "Cool them with our own water") {
            requires(waterAtLeast(20))
            outcome("صبّت سلمى قِرَبكم على رؤوس الإبل وأعناقها، ووقف رجال النقابة مذهولين من كرم لا يعرفونه. قالت: «الماء يرجع، الناقة ما ترجع».",
                "Salma pours your waterskins over the camels' heads and necks while the guild men stand amazed at generosity they're not used to. 'Water comes back,' she says. 'A camel doesn't.'") {
                water(-10); rep("cameleers", 5); flag("salma_herd")
            }
        }
        choice("نداوي بأجر عادل", "Treat them for a fair fee") {
            outcome("داوت سلمى الإبل، ودفع الطبيب الأجر وهو يتمتم. أخذت سلمى الدنانير بلا ابتسامة؛ كانت تريد شيئًا آخر غير المال.",
                "Salma treats the herd and the doctor pays, muttering. She takes the coins without a smile; it wasn't money she wanted from him.") {
                gold(50); rep("cameleers", 1); actorMorale(-2)
            }
        }
        choice("لا وقت لدينا", "We can't stop") {
            outcome("أغلقت سلمى صرّتها وركبت. ظلّت تلتفت إلى الإبل الباركة حتى غابت خلف الكثبان.",
                "Salma closes her pouch and mounts up. She keeps looking back at the fallen camels until the dunes hide them.") {
                actorMorale(-8); rep("cameleers", -2)
            }
        }
    },
    event("salma_story_2", Trigger.CREW) {
        crew = "salma"
        art = "market"
        title("خاتم المعلّمين", "The Master's Seal")
        cond(minDay(70))
        text("في آخر الموسم تجتمع نقابة الجمّالين لتسمّي معلّميها الجدد، ولا يُختم إلا من تتلمذ على يد معلّم منها. ومع ذلك وصلت إلى {actor} دعوة مختومة: «تحضر الامتحان أمام الشيوخ». قلّبت سلمى الرسالة بين أصابعها كأنها حافر مريض. «عشرين سنة يقولون عني طبيبة بادية. الحين يبوني؟ وش رايك؟»",
            "At the end of the season the Cameleers' Guild gathers to name its new masters, and only those apprenticed to a guild master are ever sealed. Yet a sealed summons arrives for {actor}: 'Present yourself for examination before the elders.' Salma turns the letter over in her fingers like a sore hoof. 'Twenty years they've called me a steppe doctor. Now they want me? What do you think?'")
        choice("يشهد لها الطبيب العجوز", "The old doctor speaks for her") {
            requires(flag("salma_herd"))
            outcome("قبل أن يبدأ الامتحان قام طبيب العمامة الكبيرة وحكى قصة القطيع المريض. خُتمت سلمى بلا سؤال، وأُعطيت صكّ النقابة باسم قافلتكم.",
                "Before the examination can begin, the doctor with the enormous turban rises and tells the story of the sick herd. Salma is sealed without a single question, and the guild issues its writ in your caravan's name.") {
                item("guild_writ"); rep("cameleers", 6); actorMorale(15)
            }
        }
        choice("تدخل الامتحان", "She sits the examination") {
            check(Skill.ANIMALS, 4)
            success("أجابت سلمى عن كل سؤال، ثم صحّحت للشيوخ سؤالين. خرجت بالختم وبنظرات احترام لم ترها من قبل.",
                "Salma answers every question, then corrects the elders on two of them. She walks out with the seal and a kind of respect she's never seen before.") {
                days(1); actorSkill(Skill.ANIMALS, 1); rep("cameleers", 5); actorMorale(10)
            }
            failure("سألوها عن سلالات لم ترها في حياتها. عادت بلا ختم، لكن معها قائمة طويلة بما أخطأ فيه الشيوخ.",
                "They quiz her on breeds she's never laid eyes on. She comes back without the seal, but with a long list of everything the elders got wrong.") {
                days(1); actorMorale(-6)
            }
        }
        choice("تقبل عرض النقابة", "Let her accept the guild's offer") {
            outcome("عرضت عليها النقابة الإشراف على مراعي نتاجها. ودّعتكم سلمى بالدموع، وأرسلت لكم من القطيع ناقة وضحاء «لأنكم صدّقتموني أول».",
                "The guild offers her charge of its breeding herds. Salma leaves you in tears, and sends back a white wadh camel 'because you believed in me first.'") {
                actorLeaves(); camels(1, "wadh"); rep("cameleers", 8)
            }
        }
        choice("ما تحتاج ختمًا لتعرف الإبل", "She doesn't need a seal to know camels") {
            outcome("مزّقت سلمى الدعوة وقالت إنك محق، ثم قضت المساء تفحص إبلكم واحدة واحدة كأنها تثبت شيئًا لأحد غائب.",
                "Salma tears up the summons and says you're right, then spends the evening examining your camels one by one, as if proving something to someone who isn't there.") {
                camelHealth(6); actorMorale(-6)
            }
        }
    },

    // ================================================================ Sanad the Tame Wolf
    event("sanad_story_1", Trigger.CREW) {
        crew = "sanad"
        art = "night"
        title("صفرة ذئب", "A Wolf's Whistle")
        text("في آخر الليل جاءت من خلف الإبل صفرة بنغمتين، فتجمّد {actor} في مكانه. خرج من الظلام فتى نحيل في الخامسة عشرة، على كتفه شارة عصبة الذئب: راكان، أخو سند الصغير. «العصبة بتغزو هالدرب قبل نهاية الصيف. جيت أحذّرك... وأقولك ارجع لنا». نظر سند إلى أخيه، ثم إليك، ويده تقبض على رمحه حتى ابيضّت مفاصله.",
            "Late in the night a two-note whistle comes from beyond the camels, and {actor} goes rigid. Out of the dark steps a skinny lad of fifteen wearing the Wolf Band's token: Rakan, Sanad's little brother. 'The Band means to hit this road before summer ends. I came to warn you... and to ask you to come back to us.' Sanad looks at his brother, then at you, his knuckles white on his spear.")
        choice("يقنع أخاه بترك العصبة", "Let Sanad talk him out of the Band") {
            check(Skill.TRADE, 3)
            success("تكلّم سند حتى الفجر عن الأم التي تنتظر، وعن ثمن الشارة. في الصباح خلع راكان الشارة وركب نحو مضارب أهله.",
                "Sanad talks until dawn about the mother waiting at home and what that token really costs. In the morning Rakan takes it off and rides for his family's tents.") {
                actorMorale(10); flag("sanad_brother")
            }
            failure("علت الأصوات حتى أفاقت القافلة. اختفى راكان في الظلام غاضبًا، وجلس سند حتى الصباح يحدّق حيث ذهب.",
                "Voices rise until the whole caravan is awake. Rakan storms off into the dark, and Sanad sits staring after him until morning.") {
                actorMorale(-8); rep("wolves", -2)
            }
        }
        choice("نطعم الفتى ونرسل هدية للعصبة", "Feed the boy and send the Band a gift") {
            requires(foodAtLeast(15))
            outcome("أكل راكان كأنه لم يأكل منذ أسبوع، وحمل معه كيس مؤونة «لرجال العصبة». قال سند: «الذئب ما ينسى من أطعم صغاره».",
                "Rakan eats like he hasn't in a week, and rides off with a sack of provisions 'for the Band'. Sanad says: 'A wolf never forgets who fed its cubs.'") {
                food(-8); rep("wolves", 5); actorMorale(4)
            }
        }
        choice("نبلغ حرس الدروب بالغارة", "Warn the Road Wardens of the raid") {
            outcome("كتب سند الرسالة بنفسه، وفكّه مشدود. «هذا اللي تعاهدت عليه». لم يتكلّم بقية اليوم.",
                "Sanad writes the message himself, jaw clenched. 'This is what I gave my word to.' He doesn't speak for the rest of the day.") {
                rep("road_wardens", 5); rep("wolves", -4); actorMorale(-5); flag("sanad_wardens")
            }
        }
    },
    event("sanad_story_2", Trigger.CREW) {
        crew = "sanad"
        art = "road"
        title("آخر المواسم الثلاثة", "The Third Season Ends")
        cond(minDay(70))
        text("لحق بكم قائد من حرس الدروب، يحمل دفترًا فيه اسم {actor} وثلاثة مواسم شُطب منها اثنان. «انتهت مدّته يا طويل العمر. قبل أن أكتب عفوه، أبي أسمع منك: هل وفى بعهده؟» وقف سند جانبًا، مستقيم الظهر كعادته، لكنه لم يجرؤ أن ينظر إليك.",
            "A Road Warden captain catches up with you, carrying a ledger with {actor}'s name and three seasons beside it, two already struck through. 'His term is up. Before I write his pardon, I want to hear it from you: did he keep his word?' Sanad stands to one side, straight-backed as ever, but he can't quite bring himself to look at you.")
        choice("نحكي كيف أعاد أخاه إلى أهله", "Tell how he brought his brother home") {
            requires(flag("sanad_brother"))
            outcome("دوّن القائد القصة كلها، ثم أخرج من خُرجه شارة حرس الدروب: «من يُخرج ذئبًا من العصبة يستحق هذي». ضمّها سند إلى صدره ولم يقل شيئًا.",
                "The captain writes down the whole story, then takes a Wardens' token from his saddlebag. 'A man who pulls a wolf out of the Band has earned this.' Sanad holds it to his chest and says nothing at all.") {
                item("wardens_token"); rep("road_wardens", 6); actorMorale(15)
            }
        }
        choice("نذكّره بمن حذّر من الغارة", "Remind him who warned of the raid") {
            requires(flag("sanad_wardens"))
            outcome("ابتسم القائد: «تحذيره أفشل الغارة كلها». كتب العفو، ودفع لكم نصيبًا من مكافأة الحرس.",
                "The captain smiles. 'His warning broke that raid before it started.' He writes the pardon and pays you a share of the Wardens' bounty.") {
                gold(60); rep("road_wardens", 8); actorMorale(8)
            }
        }
        choice("نشهد له بكلامنا", "Vouch for him in your own words") {
            check(Skill.TRADE, 3)
            success("تكلّمت عن ليالي الحراسة وعن رجل لم يخذل القافلة مرة. أغلق القائد دفتره: «يكفيني». صار سند حرًّا، وصار يضحك أكثر.",
                "You speak of long watches and a man who never once let the caravan down. The captain closes his ledger: 'That will do.' Sanad is free — and laughs more often after that.") {
                rep("road_wardens", 4); actorMorale(12)
            }
            failure("لم يقتنع القائد تمامًا، ومدّ المهلة موسمًا آخر. هزّ سند كتفيه: «موسم زيادة، وش يضرّ؟» لكن صوته خانه.",
                "The captain isn't quite convinced and extends the term by another season. Sanad shrugs. 'One more season, what's the harm?' His voice gives him away.") {
                actorMorale(-6)
            }
        }
        choice("ماضيه شأنه وحده", "His past is his own business") {
            outcome("رفضت أن تشهد له أو عليه. كتب القائد ما رأى ومضى، وظلّ سند أيامًا يحرس بعيدًا عن النار.",
                "You decline to speak for or against him. The captain writes what he saw and leaves, and for days Sanad keeps his watch far from the fire.") {
                actorMorale(-10); rep("road_wardens", -2)
            }
        }
    },

    // ================================================================ Muneera the Stargazer
    event("muneera_story_1", Trigger.CREW) {
        crew = "muneera"
        art = "night"
        title("انتظار سهيل", "Waiting for Suhail")
        cond(minDay(70))
        text("منذ أيام و{actor} تتسلّل قبل الفجر إلى أعلى رابية، تحدّق في الأفق الجنوبي حتى تدمع عيناها. «أمناء السوق الكبير يكتبون في دفتر الموسم اسم أول شاهد ثقة يرى سهيل. سهيل إذا طلع انكسر القيظ وتقلّبت الأسعار، والشاهد له أجر وذكر». تثاءبت منيرة تثاؤبًا طويلًا. «بس لو نمت يوم واحد، يسبقني غيري».",
            "For days {actor} has been slipping off before dawn to the highest rise around, staring at the southern horizon until her eyes water. 'The Great Market's wardens write the name of the first trustworthy witness to see Suhail rise in the season's book. When Suhail rises the heat breaks and prices turn — and the witness gets paid and remembered.' Muneera yawns enormously. 'But if I sleep in even once, someone beats me to it.'")
        choice("نصعد معها قبل الفجر", "Climb with her before dawn") {
            check(Skill.NAVIGATION, 3)
            success("في الفجر الثالث ارتجف نجم شاحب فوق الأفق، فصرخت منيرة حتى أيقظت الإبل. دوّنت الساعة والمكان، وأشهدتك عليه.",
                "On the third dawn a pale star trembles above the horizon and Muneera shrieks loud enough to wake the camels. She writes down the hour and the place, and makes you sign as witness.") {
                actorMorale(10); flag("muneera_suhail")
            }
            failure("غطّى الغبار الأفق كل صباح، ونامت القافلة كلها في الطريق من التعب.",
                "Dust veils the horizon every single morning, and the whole caravan nods off on the march from lack of sleep.") {
                actorMorale(-3); morale(-2)
            }
        }
        choice("نعيرها الإسطرلاب", "Lend her the astrolabe") {
            requires(item("astrolabe"))
            outcome("حسبت منيرة بالإسطرلاب ليلة الطلوع بالضبط، فصعدت مرة واحدة ورأته. «العلم يوفّر النوم يا جماعة».",
                "With the astrolabe Muneera calculates the exact night of the rising, climbs just once, and sees it. 'Knowledge saves sleep, everyone.'") {
                actorSkill(Skill.LORE, 1); flag("muneera_suhail")
            }
        }
        choice("نامي ليلة واحدة على الأقل", "Sleep for once, Muneera") {
            outcome("نامت منيرة حتى الظهر، واستيقظت القافلة كلها أنشط. أما هي فتذمّرت طوال اليوم من نجم «يطلع لغيرها».",
                "Muneera sleeps till noon and the whole caravan wakes up livelier. She, however, grumbles all day about a star 'rising for somebody else'.") {
                morale(3); actorMorale(-6)
            }
        }
    },
    event("muneera_story_2", Trigger.CREW) {
        crew = "muneera"
        art = "market"
        title("إذا طلع سهيل", "When Suhail Rises")
        cond(minDay(85))
        text("«إذا طلع سهيل، برد الليل ورُفع الكيل». المثل على كل لسان، والتجار يزدحمون حول {actor}: متى ينكسر الحر؟ أيّ البضائع ترتفع؟ وفي الزحام رجل بعمامة كاتب يعلن أنه أول من رأى سهيل هذا الموسم، ويطلب الأجر من أمناء السوق. احمرّ وجه منيرة حتى صار كجمرة. «هذا الرجل كان نايم! أنا أعرف شخيره!»",
            "'When Suhail rises, the nights cool and the scales come out.' The saying is on every tongue, and merchants crowd around {actor}: when will the heat break? Which goods will climb? In the crush a man in a scribe's turban announces that he saw Suhail first this season and demands the market wardens' fee. Muneera turns red as an ember. 'That man was asleep! I'd know that snore anywhere!'")
        choice("تعرض شهادتها المؤرّخة", "Present her dated sighting") {
            requires(flag("muneera_suhail"))
            outcome("قرأ الأمناء الساعة والمكان وتوقيعك، ثم نظروا إلى الكاتب الذي تذكّر فجأة موعدًا عاجلًا. كُتب اسم منيرة في دفتر الموسم بالحبر الأحمر.",
                "The wardens read the hour, the place and your signature, then look at the scribe, who suddenly remembers an urgent appointment. Muneera's name goes into the season's book in red ink.") {
                gold(80); rep("scribes", 6); rep("great_market", 4); actorMorale(12)
            }
        }
        choice("تبيع توقّعاتها للتجار", "Sell her forecast to the merchants") {
            check(Skill.LORE, 3)
            success("صدقت حساباتها يومًا بيوم، فدفع التجار وطلبوا المزيد، وأسرّ لها أحدهم بخبر ثمين عن الأسعار.",
                "Her reckoning proves right to the day; the merchants pay up and ask for more, and one of them lets slip a valuable bit of price news.") {
                gold(60); rumor(); actorMorale(5)
            }
            failure("هبّت ريح حارة كذّبت حسابها بيومين. استردّ بعض التجار دنانيرهم، وتهامس الكتّاب.",
                "A hot wind proves her two days wrong. Some merchants take their coins back, and the scribes whisper.") {
                gold(15); rep("scribes", -2)
            }
        }
        choice("نحتفظ بالتوقّع لأنفسنا", "Keep the forecast to ourselves") {
            outcome("همست لك منيرة أيّ المؤن سيرتفع سعرها حين ينكسر الحر. ربح قريب، لكنها ظلّت تنظر إلى الكاتب الكذّاب بحسرة.",
                "Muneera whispers which staples will climb once the heat breaks. Profit is close at hand — though she keeps glaring at the lying scribe with regret.") {
                rumor(GoodCategory.STAPLE, true); actorMorale(-3)
            }
        }
        choice("نترك الخلاف للعلماء", "Leave the squabble to the scholars") {
            outcome("سحبت منيرة شالها على وجهها ومشت. قالت في المساء إن سهيل نفسه سيضحك من هذا الموسم.",
                "Muneera pulls her shawl over her face and walks away. That evening she says Suhail itself must be laughing at this season.") {
                actorMorale(-8)
            }
        }
    },

    // ================================================================ Nahar the Night Watchman
    event("nahar_story_1", Trigger.CREW) {
        crew = "nahar"
        art = "night"
        title("آثار عند الإبل", "Tracks Among the Camels")
        text("أيقظك {actor} قبل الفجر بهمسة: أحدهم كان بين الإبل الليلة. حبلا رحلين مقطوعان، وقربة مشقوقة، وعلى شوكة قرب المربط خيط مصبوغ بلون قافلة {rival}. رفع نهار حبلًا معقودًا بعقدة غريبة: «نفس العقدة. نفس الرجال اللي سرقوا قافلتي القديمة وأنا في النوبة. الموسم قرّب يخلص، وهم يبون يخلّصونا قبله».",
            "{actor} wakes you before dawn with a whisper: someone was among the camels last night. Two saddle girths cut, a waterskin slashed, and on a thorn by the tethers, a thread dyed in {rival}'s colours. Nahar holds up a rope tied in an odd knot. 'Same knot. Same men who robbed my last caravan on my watch. The season's nearly over, and they want us finished before it is.'")
        choice("ننصب لهم فخًّا الليلة القادمة", "Set a trap for tomorrow night") {
            check(Skill.COMBAT, 3)
            success("كمن نهار بين الإبل بلا نار ولا قهوة، وأمسك برجلين من رجال {rival} والسكين في أيديهما. اعترفا بكل شيء قبل الفجر.",
                "Nahar lies hidden among the camels with no fire and no coffee, and catches two of {rival}'s men with knives in hand. They confess everything before dawn.") {
                actorMorale(12); flag("nahar_caught")
            }
            failure("شمّ الرجلان الفخ وهربا في الظلام، وأخذا معهما كيسًا من الحمولة. ضرب نهار الأرض بعصاه.",
                "The pair smell the trap and bolt into the dark, taking a sack of cargo with them. Nahar beats the ground with his stick.") {
                loseCargoPct(5); actorMorale(-5)
            }
        }
        choice("نضاعف الحراسة ونسكت", "Double the watch and say nothing") {
            outcome("سهر الرجال بالتناوب، وتثاءبت القافلة كلها في الصباح. أما نهار فبدأ دفترًا يرسم فيه كل عقدة وكل أثر حافر.",
                "The crew keep watch in shifts and the whole caravan yawns through the morning. Nahar, meanwhile, starts a notebook sketching every knot and every hoofprint.") {
                morale(-3); actorMorale(5); flag("nahar_watch")
            }
        }
        choice("لا دليل عندنا، ننسى الأمر", "We can't prove anything — let it go") {
            outcome("رقّع الرجال القربة بصمت. قال نهار: «قالوا لي هذا الكلام في المرة الأولى بعد». ولم يشرب قهوته تلك الليلة.",
                "The crew patch the waterskin in silence. Nahar says: 'That's what they told me the first time, too.' He leaves his coffee untouched that night.") {
                water(-4); actorMorale(-10)
            }
        }
    },
    event("nahar_story_2", Trigger.CREW) {
        crew = "nahar"
        art = "camp"
        title("صاحب العقدة", "The Man with the Knot")
        cond(minDay(70))
        text("في محطّ مزدحم تجمّد {actor} فجأة. رجل يلبس ألوان قافلة {rival} يعقل ناقته بتلك العقدة الغريبة نفسها، ويضحك مع أصحابه. «هذا هو. اللي سرق قافلتي، واللي قطع حبالنا». كانت يد نهار ثابتة على عصاه، لكن صوته يرتجف. «الحين أو أبد يا طويل العمر. بس ما أبي أسويها بدون كلمتك».",
            "At a crowded halt, {actor} suddenly goes still. A man in {rival}'s colours is hobbling his camel with that same odd knot, laughing with his friends. 'That's him. The one who robbed my caravan, and cut our girths.' Nahar's hand is steady on his stick, but his voice shakes. 'It's now or never. But I won't do it without your word.'")
        choice("نسلّم الاعترافات لحرس الدروب", "Hand the confessions to the Road Wardens") {
            requires(flag("nahar_caught"))
            outcome("قرأ حرس الدروب اعترافات الرجلين، واقتادوا صاحب العقدة وأجبروه على ردّ ما سرق. وقف نهار يراقب، ولأول مرة منذ سنين نام قبل منتصف الليل.",
                "The Wardens read the two confessions, march the man with the knot away and make him repay what he stole. Nahar watches it all, and for the first time in years falls asleep before midnight.") {
                gold(70); rep("road_wardens", 6); actorMorale(12); renown(2)
            }
        }
        choice("يعرض نهار دفتر العقد", "Let Nahar show his notebook of knots") {
            requires(flag("nahar_watch"))
            outcome("فتح نهار دفتره أمام المحطّ كله: عقدة بعقدة، وأثرًا بأثر. احمرّ أصحاب الرجل خجلًا، ودفعوا تعويضًا ليسكت الناس.",
                "Nahar opens his notebook before the whole halt: knot by knot, hoofprint by hoofprint. The man's own companions flush with shame and pay compensation just to stop the talk.") {
                gold(50); rep("great_market", 3); actorMorale(10)
            }
        }
        choice("يواجهه نهار بنفسه", "Nahar confronts him himself") {
            check(Skill.COMBAT, 4)
            success("ثبّته نهار على الأرض قبل أن يسحب سكينه، ووجد في خُرجه فضة قافلته القديمة. لم يضربه، بل قال: «قل لـ{rival} إن الليل له عيون».",
                "Nahar pins him before he can draw a knife, and finds his old caravan's silver in the man's saddlebag. He doesn't strike him; he only says: 'Tell {rival} the night has eyes.'") {
                good("silver", 2); actorMorale(10)
            }
            failure("صاح الرجل برفاقه، فانقلب المحطّ إلى عراك.",
                "The man shouts for his friends, and the halt turns into a brawl.") {
                encounter("rival_thugs")
            }
        }
        choice("نبتلعها، الموسم قارب النهاية", "Swallow it — the season's nearly done") {
            outcome("أدار نهار ظهره للرجل وعاد إلى إبله. حرس تلك الليلة كعادته، لكنه لم يدندن.",
                "Nahar turns his back on the man and returns to the camels. He keeps watch that night as always, but he doesn't hum.") {
                actorMorale(-10)
            }
        }
    },

    // ================================================================ Lateefa the Reckoner
    event("lateefa_story_1", Trigger.CREW) {
        crew = "lateefa"
        art = "road"
        title("حبر طري", "The Ink Is Still Wet")
        text("لحق بكم ساعٍ من بيت الصرف يلوّح بصكّ مختوم بختم {actor}: مئة دينار تُستحق قبل نهاية الموسم. قرأته لطيفة، ثم ضحكت ضحكة قصيرة باردة. «التاريخ يوم كنت طريحة الحمّى، والحبر طري كأنه كُتب أمس. هذا شغل شريك في البيت لقيت في دفاتره عجائب، فقرّر يلطّخ اسمي قبل ما أتكلّم». وطوت الصك بعناية من يحفظ دليلًا.",
            "A runner from the House of Exchange catches up, waving a note sealed with {actor}'s own seal: one hundred dinars, due before the season ends. Lateefa reads it, then gives a short, cold laugh. 'Dated the week I was flat on my back with fever, and the ink's so fresh it might have been written yesterday. This is a partner at the House whose ledgers I found rather too creative. He means to blacken my name before I can talk.' She folds the note with the care of someone keeping evidence.")
        choice("ندفع تحت الاعتراض ونأخذ إيصالًا", "Pay under protest and take a receipt") {
            requires(gold(60))
            outcome("ساومت لطيفة الساعي حتى رضي بستين «تسوية»، وأصرّت على إيصال بخط الشريك نفسه. ابتسمت وهي تطويه: «دفعنا ستين، واشترينا رقبته».",
                "Lateefa beats the runner down to sixty 'in settlement' and insists on a receipt in the partner's own hand. She smiles as she folds it. 'Sixty dinars — and we've bought his neck.'") {
                gold(-60); flag("lateefa_receipt")
            }
        }
        choice("تفنّد الصك بندًا بندًا", "Let her pick the note apart") {
            check(Skill.TRADE, 3)
            success("أثبتت لطيفة أمام الساعي أن الورق من مصنع لم يكن موجودًا يوم التاريخ المكتوب. دوّنت كل شيء، ومضى الساعي مرتبكًا.",
                "Lateefa shows the runner that the paper comes from a mill that didn't even exist on the date written. She notes it all down, and the runner leaves thoroughly rattled.") {
                actorMorale(8); flag("lateefa_proof")
            }
            failure("لم يفهم الساعي نصف ما قالت، ومضى يتوعّد باسم البيت. «الغبي ما يُقنَع بالحساب»، قالت لطيفة.",
                "The runner doesn't follow half of it and rides off making threats in the House's name. 'You can't win an argument with arithmetic against a fool,' Lateefa sighs.") {
                rep("money_changers", -3); actorMorale(-4)
            }
        }
        choice("تمزّق الصك أمامه", "Tear the note up in his face") {
            outcome("مزّقت لطيفة الصك قطعًا صغيرة ونثرتها في الريح. شهق الساعي، وضحك رجال القافلة. لن ينسى بيت الصرف هذا قريبًا.",
                "Lateefa tears the note into confetti and scatters it on the wind. The runner gasps; the crew roar. The House of Exchange won't forget this in a hurry.") {
                rep("money_changers", -5); actorMorale(6)
            }
        }
    },
    event("lateefa_story_2", Trigger.CREW) {
        crew = "lateefa"
        art = "market"
        title("يوم المقاصّة", "Settling Day")
        cond(minDay(70))
        text("في آخر الموسم يغلق بيت الصرف دفاتره في «يوم المقاصّة»، ويجتمع الشيوخ ليصفّوا كل حساب معلّق. ووصلت إلى {actor} دعوة رسمية للحضور. في صدر المجلس جلس الشريك صاحب الصك، يبتسم ابتسامة من يظن أن المسألة محسومة. عدّلت لطيفة شالها، وأخرجت دفترها، وهمست لك: «اليوم نشوف من حسابه أدق».",
            "At the end of the season the House of Exchange closes its books on Settling Day, when its elders sit to clear every outstanding account — and {actor} has received a formal summons. At the head of the room sits the partner behind the forged note, smiling like a man who thinks it's all decided. Lateefa straightens her shawl, opens her ledger, and murmurs to you: 'Today we find out whose sums are sharper.'")
        choice("تضع الإيصال بجانب دفتره", "Lay the receipt beside his ledger") {
            requires(flag("lateefa_receipt"))
            outcome("قارن الشيوخ الخطّين فإذا هما خط واحد. شحب الشريك، وأمر البيت بردّ المال مضاعفًا مع اعتذار مكتوب.",
                "The elders compare the two hands and find them one and the same. The partner goes grey, and the House orders the money returned twice over, with a written apology.") {
                gold(120); rep("money_changers", 6); actorMorale(12)
            }
        }
        choice("تعرض دليلها على الشيوخ", "Set out her proof before the elders") {
            requires(flag("lateefa_proof"))
            outcome("سردت لطيفة قصة الورق والمصنع حتى صمت المجلس. محا الشيوخ الصك، وخفّفوا عن قافلتكم ديونها عندهم «تعويضًا عن الإساءة».",
                "Lateefa lays out the tale of the paper and the mill until the room falls silent. The elders strike out the note and reduce your caravan's own debts with them 'in amends for the insult'.") {
                debt(-80); gold(20); rep("money_changers", 8); actorSkill(Skill.TRADE, 1)
            }
        }
        choice("تقبل مقعدها القديم بحصة شريك", "Let her take her old desk — with a partner's share") {
            outcome("عرض عليها البيت مكان الشريك المفضوح. ودّعتكم لطيفة بدفتر مغلق وعين دامعة، وخفّفت ديونكم عندهم قبل أن تجلس.",
                "The House offers her the disgraced partner's seat. Lateefa says goodbye with a closed ledger and damp eyes, and trims your debts with them before she even sits down.") {
                actorLeaves(); debt(-50); gold(40); rep("money_changers", 10)
            }
        }
        choice("لا تحضر؛ الدرب دفترها الآن", "Stay away — the road is her ledger now") {
            outcome("مزّقت لطيفة الدعوة وقالت إنها لا تحتاج شهادة من أحد. لكنها ظلّت أيامًا تجمع أعمدة أرقام لا يطلبها أحد.",
                "Lateefa tears up the summons, saying she needs nobody's blessing. Yet for days she adds up columns of figures that nobody has asked for.") {
                actorMorale(-6)
            }
        }
    },

    // ================================================================ Khamis the Divers' Healer
    event("khamis_story_1", Trigger.CREW) {
        crew = "khamis"
        art = "coast"
        title("رسالة من المرفأ", "A Letter from the Pearling Port")
        text("وصلت رسالة من شريفة، أخت {actor} في مرفأ الغوص: ابنها سيف، ابن ست عشرة سنة، كتب اسمه غيصًا في سفينة خرجت للغوص الكبير. ارتجفت يدا خميس وهو يقرأ. «أنا أعرف وش يسوي العمق في الأذن، وأعرف كم واحد طلع من البحر وما رجع يسمع. الولد عنيد مثل خاله». ثم ضحك ضحكة قصيرة لم تُقنع أحدًا.",
            "A letter arrives from Shareefa, {actor}'s sister in the pearling port: her son Saif, all of sixteen, has signed on as a diver on a boat bound for the great dive. Khamis's hands shake as he reads. 'I know what the deep does to a man's ears. I know how many came up and never heard right again. The boy's as stubborn as his uncle.' He gives a short laugh that convinces no one.")
        choice("ندفع للنوخذة ليجعله سيبًا", "Pay the captain to make him a hauler") {
            requires(gold(50))
            outcome("حمل الساعي الدنانير ورسالة إلى النوخذة: يبقى سيف سيبًا على الحبل هذا الموسم، يتعلّم البحر من فوقه. تنفّس خميس كمن خرج من غطسة طويلة.",
                "The runner carries the coins and a note to the captain: Saif will work the ropes as a hauler this season and learn the sea from the top. Khamis breathes out like a man surfacing from a long dive.") {
                gold(-50); actorMorale(10); flag("khamis_hauler")
            }
        }
        choice("يكتب للولد دليل الغوص", "Let him write the boy a diver's primer") {
            check(Skill.MEDICINE, 3)
            success("سهر خميس يكتب: كيف تعادل الأذن، ومتى تصعد، وكيف تعرف القنديل قبل أن يلسعك. صارت الرسالة كتيّبًا صغيرًا يحفظه كل غيص.",
                "Khamis sits up writing: how to clear your ears, when to come up, how to spot a jellyfish before it spots you. The letter turns into a little handbook every diver should own.") {
                actorMorale(8); flag("khamis_primer")
            }
            failure("خرجت الرسالة خوفًا أكثر منها نصيحة. مزّقها خميس، وكتب سطرًا واحدًا: «انتبه لنفسك».",
                "The letter comes out more fear than advice. Khamis tears it up and writes a single line: 'Take care of yourself.'") {
                actorMorale(-3)
            }
        }
        choice("للولد بحره ليختاره", "The boy has to choose his own sea") {
            outcome("أومأ خميس ببطء. «صدقت، أنا اخترت بحري». ثم جلس وحده عند النار يضغط على أذنه القديمة.",
                "Khamis nods slowly. 'True. I chose mine.' Then he sits alone by the fire, pressing a hand to his bad ear.") {
                actorMorale(-8)
            }
        }
    },
    event("khamis_story_2", Trigger.CREW) {
        crew = "khamis"
        art = "road"
        title("ملح في شعره", "Salt in His Hair")
        cond(minDay(60))
        text("بعد القفّال بأيام لحق بالقافلة فتى على حمار مستعار، والملح ما زال في شعره، ويده على أذنه اليسرى. قفز {actor} عن راحلته: «سيف!» ضحك الفتى وأخرج صرّة ملفوفة بخرقة. «جبت لك شي يا خال... وأذني توجعني شوي». نظر خميس إلى الصرّة، ثم إلى الأذن، ثم إليك، وفي عينيه فرح وقلق يتسابقان.",
            "A few days after the fleet comes home, a boy on a borrowed donkey catches up with the caravan, salt still in his hair and a hand cupped over his left ear. {actor} leaps down: 'Saif!' The boy grins and produces a little bundle wrapped in rag. 'Brought you something, uncle... and my ear hurts a bit.' Khamis looks at the bundle, then the ear, then at you, joy and worry racing across his face.")
        choice("نصيب السيب", "The hauler's share") {
            requires(flag("khamis_hauler"))
            outcome("كان وجع الأذن من البرد لا من العمق. فتح سيف الصرّة: نصيبه من الموسم، لآلئ صغيرة صافية. «نص لك يا خال، ونص لأمي». بكى خميس وضحك معًا.",
                "The earache is a cold, not the deep. Saif opens the bundle: his season's share, small clear pearls. 'Half for you, uncle, half for Mum.' Khamis laughs and cries at once.") {
                good("pearls", 2); rep("coast_guild", 3); actorMorale(12)
            }
        }
        choice("اتّبع كل سطر في الدليل", "He followed every line of the primer") {
            requires(flag("khamis_primer"))
            outcome("غاص سيف كما كتب له خاله، فسلمت أذنه وجاء بدانة. «أبي أتعلّم الدواء مثلك». علّمه خميس في الطريق، وتعلّم هو من تلميذه أكثر مما توقّع.",
                "Saif dived exactly as his uncle wrote, kept his ears whole, and brought back a fine pearl. 'I want to learn healing like you.' Khamis teaches him on the road — and learns more from his pupil than he expected.") {
                good("pearls", 3); actorSkill(Skill.MEDICINE, 1); actorMorale(10)
            }
        }
        choice("يداوي أذنه", "Treat the boy's ear") {
            check(Skill.MEDICINE, 3)
            success("دفّأ خميس الأذن بزيت فاتر وضمّادة ملح، وفي الصباح سمع سيف الإبل تجترّ. أرسلت أمه شكرًا مع أول سفينة.",
                "Khamis warms the ear with tepid oil and a salt compress, and by morning Saif can hear the camels chewing. His mother sends thanks on the first boat.") {
                rep("coast_guild", 4); actorMorale(10)
            }
            failure("خفّ الوجع ببطء، واحتاج الفتى يومًا كاملًا من الراحة. ظلّ خميس يسهر عنده كأنه هو المريض.",
                "The ache eases slowly and the boy needs a full day's rest. Khamis sits up with him as if he were the patient.") {
                days(1); actorMorale(-4)
            }
        }
        choice("يعيد الولد إلى أمه", "Let him take the boy home to his mother") {
            outcome("قرّر خميس أن يوصل سيف بنفسه ويبقى عند أخته موسمًا. ودّعكم بحفنة لؤلؤ وبوعد أن يداوي كل غيص يحمل اسم قافلتكم.",
                "Khamis decides to take Saif home himself and spend a season with his sister. He leaves you a handful of pearls and a promise to treat any diver who mentions your caravan's name.") {
                actorLeaves(); good("pearls", 1); gold(40); rep("coast_guild", 8)
            }
        }
    },

    // ================================================================ Badriya the Provisioner
    event("badriya_story_1", Trigger.CREW) {
        crew = "badriya"
        art = "oasis"
        title("فسيلة الجدّة", "Grandmother's Palm")
        text("تمر {actor} الذي أطعم بحّارة الغوص عشرين صيفًا كان من نخلة جدّتها، «حمراء البحر»، حتى قتلها الجفاف. واليوم سمعت أن ناطور واحة قريبة عنده آخر فسيلة من تلك السلالة، ويقبل أن يفرّط فيها. «بس الفسيلة تبي ماي كل يوم، حتى في عزّ القيظ. يعني تشرب من نصيبنا». قالتها بدرية وهي تعرف الجواب الصحيح، وتتمنى أن تسمع غيره.",
            "The dates {actor} fed to the pearling crews for twenty summers came from her grandmother's palm, the 'Sea Red', until a drought killed it. Now she hears that the keeper of a nearby oasis has the last offshoot of that strain, and might part with it. 'But an offshoot wants water every day, even at the height of summer. It drinks from our share.' Badriya says it knowing the sensible answer, and hoping to hear a different one.")
        choice("نقايض الفسيلة بتمر", "Trade dates for the offshoot") {
            requires(hasGood("dates", 10))
            outcome("قبل الناطور التمر وهو يبتسم: «تمر بتمر، والعرق دسّاس». لفّت بدرية الفسيلة بخيش مبلول كأنها تلفّ طفلًا.",
                "The keeper takes the dates with a smile: 'Dates for dates — the root remembers.' Badriya wraps the offshoot in wet sacking as if swaddling a baby.") {
                good("dates", -10); water(-4); rep("oasis_league", 2); flag("badriya_palm")
            }
        }
        choice("تساوم عليها", "Let her haggle for it") {
            check(Skill.TRADE, 3)
            success("ذكّرت بدرية الناطور بأن ابنه أكل من تمرها في البحر يومًا. خفّض السعر حياءً، وزاد عليها حفنة رطب.",
                "Badriya reminds the keeper that his own son once ate her dates at sea. Embarrassed, he lowers the price and throws in a handful of fresh dates.") {
                gold(-20); water(-4); food(3); flag("badriya_palm")
            }
            failure("الناطور أعند من نخلته. دفعتم ثمنًا غاليًا، وحملت بدرية الفسيلة وهي تتمتم بحسابات لن تنساها.",
                "The keeper is more stubborn than his palm. You pay dearly, and Badriya carries the offshoot off muttering sums she'll never forget.") {
                gold(-50); water(-4); actorMorale(-2); flag("badriya_palm")
            }
        }
        choice("لا نقدر نفرّط في الماء", "We can't spare the water") {
            outcome("هزّت بدرية رأسها: «صح، الماء للناس قبل النخل». لكن قدرها تلك الليلة خرج بلا ملح، ولم يجرؤ أحد أن يقول شيئًا.",
                "Badriya nods. 'Right — water for people before palms.' But that night's pot comes out without salt, and nobody dares say a word.") {
                actorMorale(-8)
            }
        }
    },
    event("badriya_story_2", Trigger.CREW) {
        crew = "badriya"
        art = "oasis"
        title("موسم الصرام", "Harvest Time")
        cond(minDay(70))
        text("في موسم الصرام زار القافلةَ شيخ من حلف الواحات، وما إن سمع اسم {actor} حتى أمسك يدها: «بدرية المموّنة؟ عيالي أكلوا من تمرك في البحر عشرين سنة!» مخازن الحلف مكدّسة بالرطب، ونصفها سيفسد في هذا الحر إن لم يُحسن أحد كنزه. نظر الشيخ إلى بدرية كمن وجد بئرًا في السبخة، ونظرت هي إليك.",
            "In the date harvest an elder of the Oasis League visits the caravan, and the moment he hears {actor}'s name he grabs her hand. 'Badriya the Provisioner? My boys ate your dates at sea for twenty years!' The League's storehouses are heaped with fresh dates, and half will spoil in this heat unless someone knows how to pack them. The elder looks at Badriya like a man who's found a well in a salt flat. She looks at you.")
        choice("تريه الفسيلة", "Show him the offshoot") {
            requires(flag("badriya_palm"))
            outcome("حين رأى الشيخ «حمراء البحر» خضراء بعد الصيف كله، دمعت عيناه. غرسوها في البستان العام باسم بدرية، وحمّلوكم من تمر الحلف ما يكفي أسابيع.",
                "When the elder sees the 'Sea Red' still green after a whole summer, his eyes fill. They plant it in the common grove under Badriya's name, and load you with enough League dates to last weeks.") {
                good("dates", 15); rep("oasis_league", 8); actorMorale(12)
            }
        }
        choice("تدير مخازنه يومين", "Let her run his storehouses for two days") {
            check(Skill.PROVISION, 3)
            success("كبست بدرية التمر في الجرار بالترتيب الذي يحفظه من الحر، وعلّمت رجال الحلف الحيلة. دفعوا أجرها ذهبًا وتمرًا.",
                "Badriya packs the dates into jars in the order that keeps out the heat, and teaches the League men the trick. They pay her in gold and dates.") {
                days(2); good("dates", 20); gold(30); rep("oasis_league", 5)
            }
            failure("فسدت بعض الجرار قبل أن تُختم، فخجلت بدرية خجلًا لم تعرفه في البحر. أعطوها أجرًا قليلًا بلطف.",
                "A few jars spoil before they can be sealed, and Badriya is embarrassed in a way the sea never managed. They pay her a little, kindly.") {
                days(2); good("dates", 8)
            }
        }
        choice("تبقى مموّنة للحلف", "Let her stay as the League's provisioner") {
            outcome("عرض عليها الشيخ مخازن الحلف كلها. ودّعتكم بدرية بقدر هريس أخير وتعليمات طويلة لمن سيطبخ بعدها.",
                "The elder offers her charge of all the League's stores. Badriya says goodbye with one last pot of harees and very long instructions for whoever cooks after her.") {
                actorLeaves(); gold(60); food(6); rep("oasis_league", 10)
            }
        }
        choice("لا نقدر نتأخر", "We can't linger") {
            outcome("اعتذرت بدرية للشيخ بأدب. وفي الطريق ظلّت تحسب كم جرّة ستفسد، وتنهّد مع كل رقم.",
                "Badriya excuses herself politely. On the road she keeps counting how many jars will spoil, sighing at every number.") {
                actorMorale(-5)
            }
        }
    },

    // ================================================================ Mansour the Runner-Up
    event("mansour_story_1", Trigger.CREW) {
        crew = "mansour"
        art = "market"
        title("الثاني دائمًا", "Always Second")
        text("مرّ منادي السوق الكبير يعلن ترتيب سباق الميثاق، و{rival} في المقدّمة. ضحك {actor} ضحكته المعتادة، لكنه جلس الليلة يدير خاتمه في إصبعه بلا صوت. «مرتين خسرت الميثاق بيوم واحد. يوم! هالمرة ما أبي أسابق، أبي أراهن على فائز». ثم عرض أن يكتب لأصحابه بين أمناء السوق، «بس المعروف في السوق الكبير له ثمن، والثمن يُدفع قبل».",
            "The Great Market's crier rides past announcing the charter standings, with {rival} out in front. {actor} laughs his usual laugh, but tonight he sits silently turning his ring round and round. 'Twice I lost the charter by a single day. One day! This time I'm not racing — I'm backing a winner.' He offers to write to his friends among the market wardens. 'But favours at the Great Market have a price, and it's paid up front.'")
        choice("يكتب لأصحابه بين الأمناء", "Let him write to his friends among the wardens") {
            requires(gold(40))
            outcome("كتب منصور رسائل بخط جميل وأرسلها مع هدايا صغيرة. «الحين أسماؤكم تُذكر في المجالس، وهذا نص الطريق».",
                "Mansour writes letters in a beautiful hand and sends them off with small gifts. 'Now your name gets mentioned in the right rooms — and that's half the road.'") {
                gold(-40); rep("great_market", 5); flag("mansour_favours")
            }
        }
        choice("يدرس دروب {rival}", "Let him study {rival}'s routes") {
            check(Skill.LORE, 3)
            success("رسم منصور على الرمل كل درب سلكه {rival} في المواسم الماضية. «يحب المختصرات، ويكره الانتظار عند الآبار». وعرف أين يمكن سبقه.",
                "Mansour sketches in the sand every road {rival} has taken in past seasons. 'Loves a shortcut, hates waiting at wells.' He works out exactly where you could get ahead.") {
                rumor(); reveal(2); flag("mansour_study")
            }
            failure("اختلطت الدروب في ذاكرته حتى رسم خريطة تمرّ بالبحر مرتين. ضحك هو أولًا.",
                "The roads blur in his memory until he draws a map that crosses the sea twice. He's the first to laugh.") {
                actorMorale(-3)
            }
        }
        choice("نفوز بلا معروف من أحد", "We'll win without anyone's favours") {
            outcome("صفّق منصور: «كلام فائزين! ما قد قابلت واحد منهم». ونام بعدها مبتسمًا، لكنه لم يتوقّف عن عدّ الأيام.",
                "Mansour applauds. 'Spoken like a winner! I've never actually met one.' He falls asleep smiling — but he doesn't stop counting the days.") {
                actorMorale(-4)
            }
        }
    },
    event("mansour_story_2", Trigger.CREW) {
        crew = "mansour"
        art = "market"
        title("قبل الميثاق", "Before the Charter")
        cond(minDay(85))
        text("عاد {actor} من مجالس السوق الكبير يلهث: الأمناء سيسمعون الالتماسات قبل منح الميثاق، ورجال {rival} يملؤون المجالس هدايا ومدائح. «هذي آخر فرصة أكون فيها في الجهة الفايزة. أبي أتكلّم عنكم، بس قولوا لي بأي لسان». وكان في عينيه شيء جديد: لا ضحك على الحظ، بل عناد من قرّر ألّا يأتي ثانيًا مرة ثالثة.",
            "{actor} hurries back from the Great Market's councils: the wardens will hear petitions before the charter is granted, and {rival}'s men are filling every room with gifts and flattery. 'This is my last chance to be on the winning side. I'll speak for you — just tell me in what voice.' There's something new in his eyes: not laughter at his luck, but the stubbornness of a man who refuses to come second a third time.")
        choice("يستدعي كل معروف", "Call in every favour") {
            requires(flag("mansour_favours"))
            outcome("فتحت الرسائل القديمة كل باب. عاد منصور بكتاب توصية من أمين كبير، وبعرض عقد ثمين «لقافلة تستاهل».",
                "The old letters open every door. Mansour returns with a letter of introduction from a senior warden, and the offer of a rich contract 'for a caravan that deserves it'.") {
                item("letter_of_introduction"); rep("great_market", 8); offerContract("fetch_luxury")
            }
        }
        choice("يكشف مختصرات {rival}", "Expose {rival}'s shortcuts") {
            requires(flag("mansour_study"))
            outcome("عرض منصور على الأمناء كيف تهرّب {rival} من رسوم الآبار بالمختصرات. لم يُتّهم أحد علنًا، لكن الهدايا لم تعد تشتري الابتسامات.",
                "Mansour shows the wardens how {rival} has dodged well fees with those shortcuts. Nobody is accused out loud, but the gifts stop buying smiles.") {
                rep("great_market", 5); rumor(); actorMorale(10); renown(2)
            }
        }
        choice("يلتمس لنا بنفسه", "He pleads our case himself") {
            check(Skill.TRADE, 4)
            success("تكلّم منصور بلسان من خسر مرتين ويعرف قيمة الفوز. صفّق له الأمناء، وأُرسلت لكم صرّة «تشجيعًا للقافلة».",
                "Mansour speaks like a man who has lost twice and knows what winning is worth. The wardens applaud, and a purse arrives 'to encourage the caravan'.") {
                gold(50); rep("great_market", 6); actorMorale(8)
            }
            failure("تلعثم منصور في الجملة الأخيرة، وضحك رجال {rival}. «ثاني مرة ثالثة»، قالها وهو يحاول أن يبتسم.",
                "Mansour stumbles over his final sentence, and {rival}'s men snigger. 'Second, for the third time,' he says, trying to smile.") {
                rep("great_market", -2); actorMorale(-6)
            }
        }
        choice("ندع {rival} يتكلّم وحده", "Let {rival} do the talking") {
            outcome("جلس منصور صامتًا في آخر المجلس. «الكلام فضة»، قالها بلا اقتناع، ثم عاد إلى عدّ الأيام.",
                "Mansour sits silently at the back of the room. 'Speech is silver,' he says without conviction, and goes back to counting the days.") {
                actorMorale(-6)
            }
        }
    },

    // ================================================================ Tarfa of the Salt Flats
    event("tarfa_story_1", Trigger.CREW) {
        crew = "tarfa"
        art = "well"
        title("دعوة المقطان", "Summons to the Summer Wells")
        cond(minDay(50))
        text("لحق بكم فارس من عشيرة {actor}: في المقطان، حيث تنزل العشيرة على آبارها في الصيف، ادّعت واحة من حلف الواحات حقًّا في بئر قديمة. «الشيوخ يبونك يا طرفة. ما أحد يعرف حجار الحدود في السبخة غيرك». عقدت طرفة لثامها بقوة، والتفتت إليك. «البئر لنا من أيام جدّي. بس ما أبي حرب على ماي، أبي حق».",
            "A rider from {actor}'s clan catches up with you. At the summer wells, where the clan camps through the hot months, an oasis of the League has laid claim to an old well. 'The elders want you, Tarfa. Nobody else knows the boundary stones out on the salt flat.' Tarfa knots her veil tight and turns to you. 'That well's been ours since my grandfather's day. But I don't want a war over water. I want what's fair.'")
        choice("نرافقها إلى حجار الحدود", "Ride with her to the boundary stones") {
            check(Skill.NAVIGATION, 3)
            success("قادتكم طرفة عبر قشرة الملح إلى ثلاثة حجار نصف مدفونة، عليها وسم العشيرة. نقلت الوسم على جلد، ورأيتم في الطريق دروبًا لم تعرفوها.",
                "Tarfa leads you across the salt crust to three half-buried stones bearing the clan's mark. She copies the marks onto hide, and on the way you spot roads you never knew.") {
                days(1); reveal(2); flag("tarfa_stones")
            }
            failure("غطّت ريح السبخة الحجار بالملح. ضاع يوم في الحفر، ولم تجد طرفة إلا حجرًا واحدًا مكسورًا.",
                "The flat's wind has buried the stones in salt. A day goes on digging, and Tarfa finds only one broken marker.") {
                days(1); actorMorale(-3)
            }
        }
        choice("نرسل هدايا للطرفين", "Send gifts to both sides") {
            requires(gold(40))
            outcome("حمل الفارس هدية للعشيرة وأخرى لشيوخ الواحة، ومعهما رسالة من طرفة: «نجلس ونتكلّم قبل ما يتكلّم السلاح».",
                "The rider carries one gift to the clan and another to the oasis elders, with a message from Tarfa: 'Let's sit and talk before the blades start talking.'") {
                gold(-40); rep("sand_tribes", 3); rep("oasis_league", 3); flag("tarfa_gifts")
            }
        }
        choice("خلافات العشائر ليست دربنا", "Clan quarrels aren't our road") {
            outcome("أرسلت طرفة الفارس بسلام قصير. مشت أمام القافلة صامتة، تضرب قشرة الملح بعصاها كأنها تختبر شيئًا غير الأرض.",
                "Tarfa sends the rider back with a curt greeting. She walks ahead of the caravan in silence, tapping the salt crust with her stick as if testing something other than the ground.") {
                actorMorale(-8)
            }
        }
    },
    event("tarfa_story_2", Trigger.CREW) {
        crew = "tarfa"
        art = "well"
        title("قسمة الماء", "Dividing the Water")
        cond(minDay(70))
        text("في عزّ القيظ جلس شيوخ العشيرة وشيوخ الواحة متقابلين حول البئر، والدلو بينهم كأنه قاضٍ صامت. وقفت {actor} في الوسط، والملح على طرف ثوبها. الكل ينظر إليها: لأهلها هي ابنتهم، وللواحة هي الدليلة التي أنقذت قوافلهم من السبخة مرات. قالت لك بصوت منخفض: «اليوم أعرف إن كنت أعرف الأرض... أو أعرف الناس».",
            "At the height of summer the clan elders and the oasis elders sit facing each other around the well, the bucket between them like a silent judge. {actor} stands in the middle, salt still on her hem. Everyone is watching her: to her clan she's their daughter, to the oasis she's the guide who has pulled their caravans off the salt flat more than once. 'Today,' she tells you quietly, 'I find out whether I know the land — or the people.'")
        choice("تعرض وسم الحجار", "Show the marks from the stones") {
            requires(flag("tarfa_stones"))
            outcome("فرشت طرفة الجلد بوسم الحجار الثلاثة، فسكت شيوخ الواحة. ثبت حق العشيرة، وأهدى شيخها لطرفة ناقة من المجاهيم «لمن حفظت الحدود».",
                "Tarfa spreads the hide with the marks of the three stones, and the oasis elders fall silent. The clan's right stands, and its shaykh gives Tarfa a majaheem camel 'for the one who kept the bounds'.") {
                camels(1, "majaheem"); rep("sand_tribes", 8); rep("oasis_league", -2); actorMorale(12)
            }
        }
        choice("تعقد قسمة عادلة", "Broker a fair share") {
            requires(flag("tarfa_gifts"))
            outcome("بعد الهدايا لانت القلوب. اقترحت طرفة أن تشرب العشيرة في الصيف والواحة في الشتاء، فقبل الطرفان. وملأ لكم الجميع القِرَب شكرًا.",
                "The gifts have softened hearts. Tarfa proposes the clan draws in summer and the oasis in winter, and both sides agree. Everyone fills your waterskins in thanks.") {
                water(10); rep("sand_tribes", 5); rep("oasis_league", 5); actorMorale(8)
            }
        }
        choice("تقترح قسمة بالنجوم", "Let her propose a split by the stars") {
            check(Skill.LORE, 3)
            success("قسّمت طرفة الليالي بين الطرفين على طلوع النجوم كما كان الأجداد يفعلون. ضحك الشيوخ من دهائها، ورضوا جميعًا.",
                "Tarfa divides the nights between the two sides by the rising of the stars, as the old folk did. The elders laugh at her cleverness, and everyone is satisfied.") {
                rep("sand_tribes", 4); rep("oasis_league", 4); actorSkill(Skill.LORE, 1)
            }
            failure("اختلف الشيوخ على أيّ النجوم يُحسب أولًا، وانفضّ المجلس بلا اتفاق، والكل عابس.",
                "The elders argue over which star counts first, and the gathering breaks up without agreement, every face sour.") {
                rep("sand_tribes", -2); rep("oasis_league", -2); actorMorale(-4)
            }
        }
        choice("نبقى خارج الخلاف", "Stay out of it") {
            outcome("وقفت طرفة وحدها، وتكلّمت قليلًا، ثم سكتت. عادت إلى القافلة بوجه مغبرّ وقالت: «الأرض أسهل من الناس».",
                "Tarfa stands alone, says a little, then falls silent. She comes back to the caravan with a dusty face: 'The land is easier than people.'") {
                actorMorale(-6); rep("sand_tribes", -3)
            }
        }
    },
)
