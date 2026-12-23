package qafila.model

import qafila.core.L

enum class Biome(val label: L, val speed: Double, val waterUse: Double, val danger: Int) {
    SAND(L("نفود", "Sand Sea"), 0.72, 1.25, 3),
    GRAVEL(L("حماد", "Gravel Plain"), 1.0, 1.1, 2),
    MOUNTAIN(L("سراة", "Highlands"), 0.62, 0.9, 3),
    COAST(L("ساحل", "Coast"), 0.92, 1.0, 2),
    WADI(L("وادٍ", "Wadi"), 0.95, 0.8, 2),
    HARRAH(L("حرّة", "Lava Field"), 0.58, 1.2, 4),
    SABKHA(L("سبخة", "Salt Flat"), 1.05, 1.25, 2),
    STEPPE(L("روضة", "Steppe"), 1.05, 0.85, 1);
}

enum class NodeKind(val label: L, val hasMarket: Boolean) {
    CITY(L("مدينة", "City"), true),
    TOWN(L("بلدة", "Town"), true),
    PORT(L("مرفأ", "Port"), true),
    OASIS(L("واحة", "Oasis"), true),
    CAMP(L("مضارب", "Camp"), true),
    KHAN(L("خان", "Caravanserai"), true),
    WELL(L("بئر", "Well"), false),
    PASS(L("ثنية", "Pass"), false),
    RUINS(L("أطلال", "Ruins"), false),
    GREAT_MARKET(L("السوق الكبير", "Great Market"), true),
    PEARL_BANK(L("مغاص", "Pearl Bank"), false);
}

enum class SeasonPhase(val label: L, val heat: Double, val stormChance: Double, val rainChance: Double) {
    WASM(L("الوسم", "Wasm Rains"), 0.9, 0.03, 0.14),
    WINTER(L("المربعانية", "Deep Winter"), 0.75, 0.04, 0.07),
    SPRING(L("الصفري", "Mild Season"), 1.0, 0.08, 0.04),
    QAYZ(L("القيظ", "High Summer"), 1.3, 0.12, 0.01);
}

enum class Weather(val label: L, val speed: Double, val water: Double) {
    CLEAR(L("صحو", "Clear"), 1.0, 1.0),
    HOT(L("حر", "Hot"), 0.95, 1.25),
    SCORCHING(L("هجير", "Scorching"), 0.85, 1.4),
    WINDY(L("رياح", "Windy"), 0.9, 1.1),
    SANDSTORM(L("عجاج", "Sandstorm"), 0.4, 1.3),
    RAIN(L("مطر", "Rain"), 0.85, 0.6),
    COLD(L("برد", "Cold Night"), 0.95, 0.8),
    FOG(L("ضباب", "Fog"), 0.8, 0.9);
}

enum class Skill(val label: L) {
    NAVIGATION(L("الدلالة", "Navigation")),
    COMBAT(L("القتال", "Combat")),
    PROVISION(L("التموين", "Provisioning")),
    TRADE(L("المساومة", "Trade")),
    MEDICINE(L("الطب", "Medicine")),
    LORE(L("المعرفة", "Lore")),
    ANIMALS(L("رعاية الإبل", "Animal Care"));
}

enum class Role(val label: L, val skill: Skill) {
    GUIDE(L("دليل", "Guide"), Skill.NAVIGATION),
    GUARD(L("حارس", "Guard"), Skill.COMBAT),
    COOK(L("طبّاخ", "Cook"), Skill.PROVISION),
    NEGOTIATOR(L("مفاوض", "Negotiator"), Skill.TRADE),
    HEALER(L("مداوٍ", "Healer"), Skill.MEDICINE),
    SCHOLAR(L("راوية", "Scholar"), Skill.LORE),
    CAMELEER(L("جمّال", "Cameleer"), Skill.ANIMALS);
}

enum class GoodCategory(val label: L) {
    STAPLE(L("مؤن", "Staples")),
    LUXURY(L("نفائس", "Luxuries")),
    AROMATIC(L("طيوب", "Aromatics")),
    SPICE(L("بهارات", "Spices")),
    TEXTILE(L("منسوجات", "Textiles")),
    METAL(L("معادن", "Metals")),
    CRAFT(L("مصنوعات", "Crafts")),
    ANIMAL(L("مواشٍ", "Livestock")),
    KNOWLEDGE(L("علوم", "Knowledge")),
    SEA(L("خيرات البحر", "Sea Goods"));
}

enum class Difficulty(val label: L, val seasonDays: Int, val startGoldMul: Double, val dangerMul: Double, val renownMul: Double, val priceSpread: Double) {
    EASY(L("سهل", "Easy"), 170, 1.35, 0.7, 0.7, 0.10),
    NORMAL(L("عادي", "Normal"), 150, 1.0, 1.0, 1.0, 0.12),
    HARD(L("صعب", "Hard"), 135, 0.8, 1.3, 1.5, 0.14);
}

/** Aggregated caravan statistics modified by items, traits, caravans and modifiers. */
enum class Stat {
    CARGO_CAPACITY,      // flat weight capacity bonus
    CARGO_CAPACITY_PCT,  // % weight capacity
    VOLUME_CAPACITY,     // flat volume bonus
    SPEED_PCT,
    WATER_USE_PCT,
    FOOD_USE_PCT,
    SPOILAGE_PCT,
    BREAKAGE_PCT,
    DANGER_PCT,
    EVENT_RATE_PCT,
    NAVIGATION, COMBAT, PROVISION, TRADE, MEDICINE, LORE, ANIMALS,
    MORALE_DAILY,
    REST_HEAL,
    STORM_PROTECT,
    INSPECTION_EVASION,
    PRICE_SPREAD_PCT,
    WAGE_PCT,
    CAMEL_REGEN,
    FLEE,
    BRIBE_PCT,
    REPUTATION_PCT,
    FORAGE,
    WATER_CAPACITY,
    CONTRACT_REWARD_PCT,
    GUARD_DAMAGE,
    GUARD_ARMOR,
    SCOUT,               // reveals routes/encounters earlier
}

enum class Trigger { TRAVEL, ARRIVAL, TOWN, CAMP, RUINS, SEA, CHAIN, CREW }
