package qafila.content.base

import qafila.content.PlaceName
import qafila.core.L
import qafila.model.Biome
import qafila.model.NodeKind
import qafila.model.NodeKind.*

private fun p(id: String, ar: String, en: String, vararg kinds: NodeKind, biomes: Set<Biome> = emptySet()) =
    PlaceName(id, L(ar, en), kinds.toSet(), biomes)

private val URBAN = arrayOf(TOWN, CITY)

val PLACES: List<PlaceName> = listOf(
    // Great Market (one per run)
    p("gm_mirbad", "المِربد الكبير", "The Great Mirbad", GREAT_MARKET),
    p("gm_hadira", "حاضرة الدرب", "Hadirat ad-Darb", GREAT_MARKET),
    p("gm_mawasim", "سوق المواسم", "Market of Seasons", GREAT_MARKET),
    // towns and cities
    p("t_arbaa", "سوق الأربعاء", "Wednesday Market", *URBAN),
    p("t_khamis", "خميس الوادي", "Khamis al-Wadi", *URBAN),
    p("t_qasr_reem", "قصر الريم", "Qasr al-Reem", *URBAN),
    p("t_hufayra", "الحفيرة", "Al-Hufayra", *URBAN),
    p("t_qurayyat", "القريّات السبع", "The Seven Hamlets", *URBAN),
    p("t_dar_nakhl", "دار النخل", "Palmhold", *URBAN),
    p("t_mudawwar", "المدوّر", "Al-Mudawwar", *URBAN),
    p("t_sabra", "صبرا", "Sabra", *URBAN),
    p("t_naqiyya", "نقيّة", "Naqiyya", *URBAN),
    p("t_jurf", "الجُرف", "The Bluff", *URBAN),
    p("t_shamsiyya", "الشمسية", "Shamsiyya", *URBAN),
    p("t_rawda", "روضة الخزامى", "Lavender Meadow", *URBAN),
    p("t_ain_sahab", "عين السحاب", "Cloudspring", *URBAN, biomes = setOf(Biome.MOUNTAIN)),
    p("t_bab_rih", "باب الريح", "Windgate", *URBAN),
    p("t_umm_hijl", "أم حجل", "Umm Hijl", *URBAN),
    p("t_dahiya", "الضاحية", "Ad-Dahiya", *URBAN),
    p("t_tal_qamar", "تل القمر", "Moon Hill", *URBAN),
    p("t_hisn_aswad", "الحصن الأسود", "Blackfort", *URBAN, biomes = setOf(Biome.HARRAH, Biome.MOUNTAIN)),
    p("t_muntaha", "المنتهى", "Al-Muntaha", *URBAN),
    p("t_wasit", "واسط", "Wasit", *URBAN),
    p("t_ruqaya", "الرقيّعة", "Ar-Ruqay'a", *URBAN),
    p("t_ghadir", "الغدير", "The Pool", *URBAN),
    p("t_sidr", "قرية السدر", "Sidr Village", *URBAN, biomes = setOf(Biome.WADI, Biome.MOUNTAIN)),
    p("t_shaqiq", "الشقيق", "Ash-Shaqiq", *URBAN),
    p("t_burj_hamam", "برج الحمام", "Dovecote Tower", *URBAN),
    p("t_safra", "الصفراء", "As-Safra", *URBAN),
    p("t_marqab", "المرقب", "The Lookout", *URBAN),
    p("t_dar_fidda", "دار الفضة", "Silverhouse", *URBAN),
    p("t_mijmar", "المِجمر", "The Censer", *URBAN, biomes = setOf(Biome.WADI, Biome.MOUNTAIN, Biome.GRAVEL)),
    p("t_hawjar", "حوجر", "Hawjar", *URBAN),
    p("t_samhan", "سمحان", "Samhan", *URBAN),
    p("t_mallaha", "المَلّاحة", "The Saltworks", *URBAN, biomes = setOf(Biome.SABKHA, Biome.COAST)),
    p("t_ain_ghazal", "عين غزال", "Gazelle Spring", *URBAN),
    p("t_mishraf", "المِشراف", "Al-Mishraf", *URBAN),
    // ports
    p("p_sadaf", "مرفأ الصدف", "Shellharbor", PORT, TOWN, biomes = setOf(Biome.COAST)),
    p("p_dana", "دانة البحر", "Pearl of the Sea", PORT, TOWN, biomes = setOf(Biome.COAST)),
    p("p_nawakhidha", "بندر النواخذة", "Captains' Bandar", PORT, biomes = setOf(Biome.COAST)),
    p("p_ghaws", "جزيرة الغوص", "Divers' Isle", PORT, TOWN, biomes = setOf(Biome.COAST)),
    p("p_sunbuk", "خور السنبوك", "Sambuk Creek", PORT, TOWN, biomes = setOf(Biome.COAST)),
    p("p_lulu", "رأس اللؤلؤ", "Pearl Cape", PORT, TOWN, biomes = setOf(Biome.COAST)),
    p("p_mina_rih", "مينا الريح", "Windport", PORT, biomes = setOf(Biome.COAST)),
    p("p_marjan", "شرم المرجان", "Coral Inlet", PORT, TOWN, biomes = setOf(Biome.COAST)),
    p("p_ghubba", "الغبّة", "The Bay", PORT, TOWN, biomes = setOf(Biome.COAST)),
    p("p_hail", "بندر الهيل", "Cardamom Bandar", PORT, biomes = setOf(Biome.COAST)),
    // oases
    p("o_reem", "واحة الريم", "Gazelle Oasis", OASIS),
    p("o_ain_hilwa", "العين الحلوة", "Sweetwater Spring", OASIS),
    p("o_sab_nakhlat", "نخيل السبع", "Seven Palms", OASIS),
    p("o_rabiya", "الرابية", "Ar-Rabiya", OASIS),
    p("o_fayha", "الفيحاء", "Al-Fayha", OASIS),
    p("o_sukhna", "السخنة", "Warm Springs", OASIS),
    p("o_hamra", "الحمراء", "The Red Oasis", OASIS),
    p("o_jannat", "جنة البدو", "Bedouin's Garden", OASIS),
    p("o_ghayda", "الغيضة", "The Thicket", OASIS),
    p("o_buraq", "البُرَيق", "Al-Burayq", OASIS),
    // camps
    p("c_ghazal", "مضارب بني غزال", "Camp of Banu Ghazal", CAMP),
    p("c_najm", "مضارب النجم", "Starfall Camp", CAMP),
    p("c_rumh", "مضارب الرمح", "Spear Camp", CAMP),
    p("c_hilal", "بيوت الهلال", "Crescent Tents", CAMP),
    p("c_suhail", "مضارب سهيل", "Suhail's Camp", CAMP),
    p("c_thurayya", "مضارب الثريا", "Pleiades Camp", CAMP),
    p("c_wabra", "مضارب الوبرة", "Camel-Hair Camp", CAMP),
    // caravanserais
    p("k_qawafil", "خان القوافل", "Caravans' Khan", KHAN),
    p("k_mafraq", "خان المفرق", "Crossroads Khan", KHAN),
    p("k_umm_rih", "خان أم الريح", "Khan of the Winds", KHAN),
    p("k_tammarin", "خان التمّارين", "Date-Sellers' Khan", KHAN),
    p("k_sahil", "خان الساحل", "Coast Road Khan", KHAN),
    p("k_jammalin", "خان الجمّالين", "Cameleers' Khan", KHAN),
    // wells
    p("w_hasa", "بئر الحصى", "Pebble Well", WELL),
    p("w_ghurab", "بئر الغراب", "Raven Well", WELL),
    p("w_umm_jarad", "بئر أم جراد", "Locust Well", WELL),
    p("w_mushash", "مشاش الذيب", "Wolf's Seep", WELL),
    p("w_hisi", "الحِسي", "The Hidden Seep", WELL),
    p("w_salwa", "بئر السلوى", "Solace Well", WELL),
    p("w_qalib", "القليب", "The Old Shaft", WELL),
    p("w_ain_dhib", "عين الذيب", "Wolfspring", WELL),
    p("w_malih", "البئر المالح", "Brackish Well", WELL),
    p("w_thamila", "الثميلة", "Ath-Thamila", WELL),
    // passes
    p("ps_ghurab", "ثنية الغراب", "Raven's Pass", PASS),
    p("ps_hawra", "عقبة الحوراء", "Hawra Ascent", PASS),
    p("ps_sahab", "نقب السحاب", "Cloud Notch", PASS),
    p("ps_rih", "فجّ الريح", "Windcut", PASS),
    p("ps_samra", "ثنية السمراء", "Dusky Pass", PASS),
    p("ps_nisr", "عقبة النسر", "Eagle Ascent", PASS),
    // islands and pearl beds (Pearl Coast region)
    p("i_tuyur", "جزيرة الطيور", "Isle of Birds", PORT, biomes = setOf(Biome.COAST)),
    p("i_samak", "جزيرة السماك", "Fishers' Isle", PORT, biomes = setOf(Biome.COAST)),
    p("i_nakhla", "جزيرة النخلة", "Palm Isle", PORT, biomes = setOf(Biome.COAST)),
    p("i_qamar", "جزيرة القمر", "Moon Isle", PORT, biomes = setOf(Biome.COAST)),
    p("h_dana", "هير الدانة", "Bed of the Great Pearl", PEARL_BANK),
    p("h_shatiya", "هير الشطيّة", "Shatiya Bed", PEARL_BANK),
    p("h_bulithama", "هير بو لثامة", "Veiled Bed", PEARL_BANK),
    p("h_ain", "هير العين", "Spring Bed", PEARL_BANK),
    p("h_ghubb", "هير الغُبّ", "Deep-Water Bed", PEARL_BANK),
    p("h_hayr_bahr", "هير البحر الأخضر", "Green-Sea Bed", PEARL_BANK),
    // ruins
    p("r_naima", "المدينة النائمة", "The Sleeping City", RUINS),
    p("r_qasr", "القصر المهجور", "The Forsaken Palace", RUINS),
    p("r_nuqush", "صخور النقوش", "Inscription Rocks", RUINS),
    p("r_burj", "البرج المهدوم", "The Broken Tower", RUINS),
    p("r_sadd", "سد الأولين", "Dam of the Ancients", RUINS),
    p("r_masbak", "مسبك الأقدمين", "The Ancient Foundry", RUINS),
    p("r_sada", "قرية الصدى", "Echo Village", RUINS),
    p("r_rusum", "صفاة الرسوم", "The Painted Rock", RUINS),
)
