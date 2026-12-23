package qafila.content.data

import qafila.content.TutorialGoal.*
import qafila.content.TutorialStep
import qafila.core.L

/** The 20-step interactive first season. Steps advance when the player performs the goal (or presses Next). */
val TUTORIAL: List<TutorialStep> = listOf(
    TutorialStep("welcome", L("أهلًا يا صاحب القافلة! هدف الموسم «العقد الكبير» (في الزاوية): بضائع تُسلَّم ورسم يُدفع في السوق الكبير قبل نهاية الموسم. التجارة هي الطريق إليه.",
        "Welcome, caravan master! The season's goal is the Grand Contract (in the corner): goods to deliver and a fee to pay at the Great Market before the season ends. Trading is how you get there."), "grand", CONTINUE),
    TutorialStep("hud", L("في الأعلى: اليوم، والدنانير، والماء والمؤونة بعدد الأيام التي تكفيها، والمعنويات، والحمولة. راقب الماء دائمًا.",
        "Up top: the day, your dinars, water and provisions shown as days remaining, morale, and load. Always watch your water."), "hud", CONTINUE),
    TutorialStep("open_market", L("افتح «السوق» من اللوحة الجانبية.", "Open the Market from the side panel."), "market", OPEN_MARKET),
    TutorialStep("read_prices", L("لكل بضاعة سعر شراء وسعر بيع. ▼ تعني رخيصة هنا، و▲ غالية. «أفضل سعر معروف» يخبرك أين تبيعها بأعلى ثمن.",
        "Each good has a buy and a sell price. ▼ means cheap here, ▲ means dear. “Best known price” tells you where it sells highest."), "market", CONTINUE),
    TutorialStep("buy", L("اشترِ بضاعة رخيصة هنا تُباع أغلى في مكان آخر. انتبه: كل وحدة تشتريها ترفع السعر قليلًا.",
        "Buy something cheap here that sells higher elsewhere. Careful: every unit you buy nudges the price up."), "market", BUY_ANY),
    TutorialStep("water", L("الماء والمؤونة يُحسبان من وزن الحمولة. املأ القِرب قبل الرحيل.", "Water and provisions count toward your load. Fill the waterskins before you leave."), "water", BUY_WATER),
    TutorialStep("close_market", L("أغلق السوق.", "Close the market."), "close", CLOSE_SCREEN),
    TutorialStep("caravan", L("افتح «القافلة» لتتعرف على رجالك وإبلك. لكل واحد مهارات تفتح خيارات في الأحداث.",
        "Open the Caravan to meet your crew and camels. Each has skills that unlock choices in events."), "caravan", OPEN_CARAVAN),
    TutorialStep("close_caravan", L("أغلق شاشة القافلة.", "Close the caravan screen."), "close", CLOSE_SCREEN),
    TutorialStep("contracts", L("افتح «العقود». العقود تجلب مالًا وسمعة لدى الطوائف.", "Open Contracts. Contracts bring coin and standing with the factions."), "contracts", OPEN_CONTRACTS),
    TutorialStep("accept", L("اقبل عقدًا تستطيع إنجازه في طريقك (أو اضغط «التالي»).", "Accept a contract you can fulfil along your way (or press Next)."), "contracts", ACCEPT_CONTRACT),
    TutorialStep("close_contracts", L("أغلق العقود.", "Close the contracts."), "close", CLOSE_SCREEN),
    TutorialStep("route", L("اختر دربًا من «الدروب من هنا». يظهر لكل درب: الأيام، والأرض، والخطر، والماء اللازم.",
        "Pick a road under “Roads from here”. Each shows days, terrain, danger and the water you'll need."), "routes", SELECT_ROUTE),
    TutorialStep("travel", L("ارحل! تمضي الأيام على الطريق، وقد تقطعها أحداث ومواجهات.", "Travel! Days pass on the road, and events or encounters may interrupt."), "travel", TRAVEL),
    TutorialStep("event", L("في الأحداث، اختر بحكمة: الخيارات ذات الاختبار تُظهر فرصة النجاح، وبعضها يحتاج رجلًا أو عُدّة معينة.",
        "In events, choose wisely: checked choices show their odds, and some need a particular crew member or item."), "event", RESOLVE_EVENT),
    TutorialStep("arrive", L("واصل حتى تصل إلى محطة جديدة. عند الوصول تعرف أسعارها وأسعار جيرانها.", "Keep going until you reach a new stop. Arriving reveals its prices and its neighbours'."), "map", ARRIVE),
    TutorialStep("sell", L("بِع بضاعتك حيث هي غالية (▲). البيع الكبير يُخفض السعر، فقسّم إن احتجت.", "Sell where your goods are dear (▲). Big sales drive the price down, so split them if you need to."), "market", SELL_ANY),
    TutorialStep("rest", L("الراحة تعيد المعنويات وصحة الإبل، لكنها تأكل أيام الموسم. جرّب استراحة يوم.", "Resting restores morale and camel health, but costs days of the season. Try resting one day."), "rest", REST),
    TutorialStep("journal", L("افتح «الدفتر»: السجل، والشائعات، والأسعار المعروفة، ومكانتك عند الطوائف، وأخبار منافسك.",
        "Open the Journal: the log, rumours, known prices, your standing with factions, and news of your rival."), "journal", OPEN_JOURNAL),
    TutorialStep("done", L("أنت جاهز! في المواجهات تستطيع دائمًا التفاوض أو الرشوة أو الفرار أو التنازل عن حمولة. ربح التجارة يبني رسم الميثاق. دروب سالمة!",
        "You're ready! In encounters you can always negotiate, bribe, flee or give up cargo. Trading profit builds the charter fee. Safe roads!"), "grand", CONTINUE),
)
