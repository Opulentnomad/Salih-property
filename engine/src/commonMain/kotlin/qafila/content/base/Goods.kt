package qafila.content.base

import qafila.content.GoodDef
import qafila.core.L
import qafila.model.GoodCategory.*

private fun g(
    id: String, ar: String, en: String, dar: String, den: String,
    cat: qafila.model.GoodCategory, price: Double, w: Double, v: Double, ref: Double,
    e: Double = 0.7, perish: Double = 0.0, fragile: Double = 0.0,
    restricted: List<String> = emptyList(), unlock: String? = null, glyph: String = "",
) = GoodDef(id, L(ar, en), L(dar, den), cat, price, w, v, ref, e, perish, fragile, restricted, unlock, glyph)

/** The 40 trade goods. Prices in dinars, weight/volume per unit. */
val GOODS: List<GoodDef> = listOf(
    g("dates", "تمر", "Dates", "تمر خلاص ورزيز، زاد المسافر وحلاوة المجلس.", "Khalas and ruzaiz dates, the traveller's ration and the sweetness of every majlis.", STAPLE, 4.0, 2.0, 1.0, 160.0, 0.6, perish = 0.002, glyph = "🌴"),
    g("wheat", "قمح", "Wheat", "حَبّ ذهبي تطحنه بيوت المدن والقرى.", "Golden grain milled in every town household.", STAPLE, 5.0, 2.0, 1.0, 150.0, 0.6, perish = 0.001),
    g("barley", "شعير", "Barley", "علف الخيل وخبز الفقراء، رخيص ثقيل.", "Horse fodder and the poor man's bread: cheap and heavy.", STAPLE, 3.5, 2.0, 1.0, 150.0, 0.55, perish = 0.001),
    g("rice", "أرز", "Rice", "يصل من وراء البحر في أكياس الخيش.", "Arrives from across the sea in burlap sacks.", STAPLE, 6.0, 2.0, 1.0, 140.0, 0.6),
    g("salt", "ملح", "Salt", "ملح السباخ، تحرسه ضرائب أهل الجنوب.", "Salt of the flats, jealously taxed by the southern houses.", STAPLE, 3.0, 3.0, 1.0, 160.0, 0.5, restricted = listOf("incense_south")),
    g("ghee", "سمن بري", "Ghee", "سمن الغنم من مضارب البادية، يفسد إن طال الطريق.", "Clarified butter from desert camps; it turns on long roads.", STAPLE, 14.0, 1.5, 1.0, 70.0, 0.65, perish = 0.006),
    g("dried_fish", "سمك مجفف", "Dried Fish", "قاشع وعوال، رائحته تسبقه إلى السوق.", "Salted sardine and shark, whose smell reaches market before it does.", SEA, 6.0, 1.5, 1.2, 110.0, 0.6, perish = 0.004),
    g("dried_lime", "لومي", "Dried Lime", "ليمون أسود يُطبخ به الأرز ويُشرب.", "Black lime for rice pots and sour tea.", SPICE, 8.0, 0.6, 1.0, 90.0, 0.6),
    g("coffee", "بن", "Coffee Beans", "بن السراة، لا يكتمل مجلس بدونه.", "Highland coffee: no gathering is complete without it.", SPICE, 18.0, 1.0, 1.0, 90.0, 0.7),
    g("cardamom", "هيل", "Cardamom", "هيل البحر، يطيّب القهوة ويغلو في القيظ.", "Sea-borne cardamom that perfumes coffee and soars in summer.", SPICE, 26.0, 0.5, 0.6, 60.0, 0.7),
    g("pepper", "فلفل أسود", "Black Pepper", "حبات سود تُكال بالذهب في المدن البعيدة.", "Black corns weighed against gold in distant cities.", SPICE, 20.0, 0.5, 0.6, 70.0, 0.7),
    g("saffron", "زعفران", "Saffron", "خيوط حمر أغلى من الفضة وزنًا.", "Red threads worth more than silver, weight for weight.", SPICE, 70.0, 0.1, 0.2, 25.0, 0.8),
    g("cinnamon", "قرفة", "Cinnamon", "لحاء دافئ لحلوى الأعياد.", "Warm bark for festival sweets.", SPICE, 22.0, 0.5, 0.8, 60.0, 0.7),
    g("frankincense", "لبان", "Frankincense", "لبان حوجري أبيض، مجد الجنوب وعطر القصور.", "Pale hojari frankincense, glory of the south and scent of palaces.", AROMATIC, 30.0, 1.0, 1.0, 70.0, 0.75),
    g("myrrh", "مُرّ", "Myrrh", "صمغ مر الطعم ثمين الأثر، يطلبه المداوون.", "Bitter resin, precious in effect, sought by healers.", AROMATIC, 36.0, 1.0, 1.0, 55.0, 0.75),
    g("oud", "عود", "Agarwood", "خشب العود العتيق، دخانه حديث المجالس.", "Aged agarwood whose smoke is the talk of every salon.", AROMATIC, 95.0, 0.3, 0.4, 20.0, 0.85),
    g("rosewater", "ماء الورد", "Rose Water", "ماء ورد الطائف في قوارير تخشى الرجّ.", "Highland rose water in flasks that fear every jolt.", AROMATIC, 40.0, 1.2, 0.8, 40.0, 0.75, perish = 0.001, fragile = 0.4),
    g("ambergris", "عنبر", "Ambergris", "هدية البحر النادرة، تحتكرها طوائف الغوص.", "The sea's rare gift, monopolised by the pearl-divers' guild.", SEA, 220.0, 0.1, 0.1, 8.0, 0.9, restricted = listOf("coast_guild")),
    g("pearls", "لؤلؤ", "Pearls", "دانات الخليج، ثروة في كفّ واحدة.", "Gulf pearls: a fortune in one palm.", SEA, 130.0, 0.05, 0.05, 15.0, 0.85),
    g("coral", "مرجان", "Coral", "أغصان حمر من قاع البحر للحلي والقلائد.", "Red branches from the seabed for jewellery and necklaces.", SEA, 45.0, 0.5, 0.4, 30.0, 0.75, fragile = 0.2),
    g("cotton", "قطن", "Cotton Cloth", "أثواب قطن خفيفة كثيرة الحجم.", "Light cotton bolts that eat up space.", TEXTILE, 10.0, 1.0, 2.5, 100.0, 0.6),
    g("wool", "صوف", "Wool", "صوف الغنم والوبر لبيوت الشعر.", "Sheep wool and camel hair for black tents.", TEXTILE, 11.0, 1.0, 3.0, 100.0, 0.6),
    g("silk", "حرير", "Silk", "حرير ناعم يتهاداه الأمراء.", "Soft silk exchanged among notables.", TEXTILE, 75.0, 0.4, 1.0, 25.0, 0.8),
    g("indigo", "نيلة", "Indigo", "صبغ أزرق تحميه نقابات صبّاغي السراة.", "Blue dye protected by the highland dyers.", TEXTILE, 30.0, 0.5, 0.5, 40.0, 0.75, restricted = listOf("highland_clans")),
    g("carpets", "سجاد", "Carpets", "سجاد منسوج بنقوش السدو.", "Carpets woven in sadu patterns.", CRAFT, 60.0, 4.0, 4.0, 20.0, 0.8),
    g("copper", "نحاس", "Copper", "سبائك نحاس من مناجم الحرّة.", "Copper ingots from the lava-field mines.", METAL, 16.0, 4.0, 0.8, 70.0, 0.65),
    g("iron_tools", "أدوات حديد", "Iron Tools", "مساحٍ ومناجل وفؤوس للمزارع.", "Hoes, sickles and axes for the farms.", METAL, 24.0, 3.0, 1.0, 50.0, 0.65),
    g("silver", "حلي فضة", "Silver Jewellery", "خلاخيل وقلائد فضة منقوشة.", "Engraved silver anklets and necklaces.", LUXURY, 85.0, 0.3, 0.2, 18.0, 0.85),
    g("glassware", "زجاج", "Glassware", "أباريق وقوارير ملونة، هشة كالوعود.", "Coloured ewers and flasks, fragile as promises.", CRAFT, 28.0, 1.5, 2.0, 40.0, 0.75, fragile = 0.8),
    g("pottery", "فخار", "Pottery", "جرار وأزيار تبرد الماء.", "Jars and pitchers that keep water cool.", CRAFT, 9.0, 3.0, 3.0, 80.0, 0.6, fragile = 0.5),
    g("leather", "جلود", "Leather", "جلود مدبوغة للقرب والسروج.", "Tanned hides for waterskins and saddles.", CRAFT, 15.0, 1.5, 1.5, 70.0, 0.65, perish = 0.0005),
    g("khanjar", "خناجر مزخرفة", "Ornate Daggers", "خناجر فضية للزينة، تمنعها أسواق المدن الآمنة.", "Silver ceremonial daggers, banned in the peaceable markets.", CRAFT, 65.0, 0.8, 0.5, 15.0, 0.8, restricted = listOf("great_market", "oasis_league")),
    g("henna", "حناء", "Henna", "ورق حناء مطحون لأفراح النساء.", "Ground henna leaves for wedding nights.", AROMATIC, 10.0, 0.8, 1.0, 70.0, 0.6),
    g("honey", "عسل سدر", "Sidr Honey", "عسل السدر الجبلي، دواء وحلوى.", "Mountain sidr honey: medicine and sweet in one jar.", LUXURY, 32.0, 1.5, 1.0, 35.0, 0.75, perish = 0.0005),
    g("sesame_oil", "سليط", "Sesame Oil", "زيت السمسم للطبخ والسُرُج.", "Sesame oil for cooking and lamps.", STAPLE, 12.0, 1.5, 1.0, 70.0, 0.6, perish = 0.001),
    g("horses", "خيل", "Horses", "خيل أصايل، تمشي بنفسها وتشرب كثيرًا.", "Purebred horses: they walk themselves and drink deeply.", ANIMAL, 260.0, 0.0, 0.0, 6.0, 0.9),
    g("sheep", "أغنام", "Sheep", "نعاج نجدية تُساق مع القافلة.", "Najdi ewes herded along with the caravan.", ANIMAL, 22.0, 0.0, 0.0, 40.0, 0.7),
    g("manuscripts", "مخطوطات", "Manuscripts", "دواوين شعر وكتب فلك وطب.", "Poetry diwans and books of astronomy and medicine.", KNOWLEDGE, 80.0, 1.0, 1.0, 15.0, 0.85, fragile = 0.1),
    g("astrolabes", "أسطرلابات", "Astrolabes", "آلات نحاسية لرصد النجوم، يطلبها الربابنة والعلماء.", "Brass star-reckoners prized by sea captains and scholars.", KNOWLEDGE, 120.0, 2.0, 1.0, 8.0, 0.85, fragile = 0.3, unlock = "good_astrolabes"),
    g("herbs", "أعشاب طبية", "Medicinal Herbs", "سنا ومرة وحلبة يطلبها العطّارون.", "Senna, aloe and fenugreek sought by apothecaries.", AROMATIC, 18.0, 0.6, 1.0, 60.0, 0.65, perish = 0.002),
)

/** Goods that walk on their own and need water instead of cargo space. */
val ANIMAL_WATER: Map<String, Double> = mapOf("horses" to 0.8, "sheep" to 0.25)
