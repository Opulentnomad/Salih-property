package qafila.content.base

import qafila.content.FactionDef
import qafila.content.FactionKind.GUILD
import qafila.content.FactionKind.TERRITORIAL
import qafila.core.L

val FACTIONS: List<FactionDef> = listOf(
    FactionDef(
        "great_market", L("أمناء السوق الكبير", "Wardens of the Great Market"),
        L("كبار تجار العاصمة. يمنحون ميثاق الموسم لمن يُتم العقد الكبير، ولا يحبون السلاح في أسواقهم.",
          "The capital's grandees. They grant the season's charter to whoever completes the grand contract, and they hate blades in their bazaars."),
        TERRITORIAL, 0xFFD4A13A,
        L("خصم في أسواقهم، وعقود أثمن، ومهلة أطول للعقد الكبير.", "Discounts in their markets, richer contracts, and more patience with the grand contract."),
        seats = listOf("great_market", "trade_city"),
    ),
    FactionDef(
        "coast_guild", L("طوائف الغوص", "Pearl-Divers' Guild"),
        L("نواخذة وغواصون يحكمون المرافئ. العنبر لهم وحدهم.", "Captains and divers who rule the ports. Ambergris is theirs alone."),
        TERRITORIAL, 0xFF2E8B8B,
        L("لؤلؤ بسعر أهل البيت، ودلالة على مغاصات خفية.", "Pearls at family prices and word of hidden pearl banks."),
        seats = listOf("port_pearl", "fishing_village"),
    ),
    FactionDef(
        "highland_clans", L("أهل السراة", "Highland Clans"),
        L("قبائل الجبال والمدرجات. كرماء مع الضيف، صارمون مع مهربي النيلة.", "Clans of the terraced mountains: generous to guests, stern with indigo smugglers."),
        TERRITORIAL, 0xFF4F7A3A,
        L("بن وعسل أرخص، وأدلاء يعرفون الثنايا.", "Cheaper coffee and honey, and guides who know every pass."),
        seats = listOf("highland_town", "rose_terraces"),
    ),
    FactionDef(
        "oasis_league", L("حلف الواحات", "Oasis League"),
        L("واحات متحالفة تقتسم الماء بالعدل وتكره الفتن.", "Allied oases that share water fairly and loathe strife."),
        TERRITORIAL, 0xFF7A9A3A,
        L("ماء أرخص وراحة أطول في الواحات.", "Cheaper water and better rest at the oases."),
        seats = listOf("oasis_dates", "oasis_town", "herb_valley"),
    ),
    FactionDef(
        "sand_tribes", L("أهل النفود", "Tribes of the Sands"),
        L("بدو الرمال، يعرفون كل بئر وكل نجم. يحمون من يحترم دروبهم.", "Bedouin of the dunes who know every well and every star, and shelter those who respect their roads."),
        TERRITORIAL, 0xFFC08A3E,
        L("إبل أرخص، وخطر أقل في النفود.", "Cheaper camels and safer passage through the sands."),
        seats = listOf("camp_bedouin", "horse_town"),
    ),
    FactionDef(
        "incense_south", L("بيوت اللبان", "Frankincense Houses"),
        L("أسر الجنوب العريقة التي تجني اللبان والمر. ضريبة الملح عندهم مقدسة كالعهد.", "Old southern families who harvest frankincense and myrrh. Their salt tax is a binding oath."),
        TERRITORIAL, 0xFFB5523B,
        L("لبان ومر بأسعار المزارع، وعقود بعيدة مجزية.", "Frankincense and myrrh at grove prices, and lucrative long-haul contracts."),
        seats = listOf("incense_grove"),
    ),
    FactionDef(
        "cameleers", L("نقابة الجمّالين", "Cameleers' Guild"),
        L("أهل الإبل والسروج والدروب الطويلة.", "Masters of camels, saddles and long roads."),
        GUILD, 0xFF8B5A2B,
        L("إبل وسروج بأسعار النقابة، وجمّالون مهرة للتوظيف.", "Guild prices on camels and saddles, and skilled cameleers for hire."),
    ),
    FactionDef(
        "road_wardens", L("حرس الدروب", "Road Wardens"),
        L("فرسان يطاردون الغزاة ويؤمّنون الطرق مقابل الولاء.", "Riders who hunt raiders and keep the roads safe in return for loyalty."),
        GUILD, 0xFF5A6E8C,
        L("دروب أكثر أمنًا ومكافآت على تأمين الطرق.", "Safer roads and bounties for clearing them."),
    ),
    FactionDef(
        "scribes", L("الورّاقون", "Scribes and Booksellers"),
        L("نسّاخ وراوية يتاجرون بالكتب والخرائط والأخبار.", "Copyists and reciters who trade in books, maps and news."),
        GUILD, 0xFF6B4E8C,
        L("خرائط أدق وأخبار أصدق عن الأسعار.", "Better maps and more reliable price news."),
    ),
    FactionDef(
        "money_changers", L("بيت الصرف", "House of Exchange"),
        L("صيارفة يقرضون ويحوّلون ويعرفون ثمن كل شيء.", "Money-changers who lend, transfer and know the price of everything."),
        GUILD, 0xFFA08C3A,
        L("قروض بشروط ألين ومهلة أطول.", "Gentler loans and longer grace periods."),
    ),
    FactionDef(
        "weavers", L("رابطة النسّاجين", "Weavers' Guild"),
        L("حائكو السدو والسجاد وتجار الأقمشة.", "Weavers of sadu and carpets, and merchants of cloth."),
        GUILD, 0xFF9C3D54,
        L("منسوجات أرخص وعقود قماش مجزية.", "Cheaper textiles and rewarding cloth contracts."),
    ),
    FactionDef(
        "wolves", L("عصبة الذئب", "The Wolf Band"),
        L("غزاة الأطراف. من يعقد معهم صلحًا ينام آمنًا، ويغضب منه حرس الدروب.", "Raiders of the marches. Strike a truce with them and you sleep safe, but the Road Wardens will frown."),
        GUILD, 0xFF555555,
        L("غارات أقل على قافلتك.", "Fewer raids on your caravan."),
    ),
)
