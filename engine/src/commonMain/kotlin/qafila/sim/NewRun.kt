package qafila.sim

import qafila.content.Content
import qafila.content.Service
import qafila.core.L
import qafila.core.Rng
import qafila.gen.MapGen
import qafila.model.*
import qafila.state.*
import qafila.state.CoastSide
import kotlin.math.max
import kotlin.math.roundToInt

object NewRun {
    private val db get() = Content.db
    const val MIN_SEASON_DAYS = 70

    /** Build a fresh run. [unlockedGoods] null means every good is available. */
    /** [unlocks] are the profile's unlock ids; they are applied before the first offers are rolled. */
    fun create(config: RunConfig, unlockedGoods: Set<String>? = null, unlocks: Set<String> = emptySet()): GameState {
        val caravanDef = db.caravan(config.caravan)
        val mods = config.modifiers.mapNotNull { db.modifierById[it] }
        val seasonDays = (config.difficulty.seasonDays + mods.sumOf { it.seasonDays } - qafila.meta.Legacy.seasonDaysPenalty(config.legacyRank)).coerceAtLeast(MIN_SEASON_DAYS)
        val (map0, _) = MapGen.generate(config.seed, config.nodeTarget, db, Regions.coast(config.region), pearlCoast = config.region == "pearl")
        val rng = Rng.seeded(config.seed xor 0x52554E)
        val productionMul = mods.fold(1.0) { a, m -> a * m.productionMul }

        // markets
        val markets = linkedMapOf<Int, Market>()
        for (node in map0.nodes) {
            val m = Markets.create(node, rng, productionMul, unlockedGoods) ?: continue
            markets[node.id] = m
        }

        // starting node: matching kind, far from the Great Market
        val distGm = map0.distances(map0.greatMarket)
        val ordinary = map0.nodes.filter { it.id != map0.greatMarket && markets.containsKey(it.id) &&
            (if (caravanDef.startArchetypes.isNotEmpty()) it.archetype in caravanDef.startArchetypes else it.kind in caravanDef.startKinds) }
            .ifEmpty { map0.nodes.filter { it.id != map0.greatMarket && markets.containsKey(it.id) } }
        val lesson = if (!config.tutorial) emptyList() else map0.nodes.filter { nd ->
            nd.id != map0.greatMarket && markets.containsKey(nd.id) && db.archetype(nd.archetype).services.containsAll(TutorialFlow.startServices) }
        val candidates = lesson.ifEmpty { ordinary }
        val sorted = candidates.sortedByDescending { distGm[it.id] }
        val farHalf = sorted.take(max(1, (sorted.size * 0.5).roundToInt()))
        val start = rng.pick(farHalf).id
        val map = WorldMap(map0.width, map0.height, map0.coast, map0.nodes, map0.routes, map0.greatMarket, start, map0.geoSeed, map0.seaBoost)

        // fog of war
        val fog = mods.any { it.fogOfWar }
        val startHops = map.hops(start)
        for (n in map.nodes) {
            n.known = !fog || startHops[n.id] in 0..1 || n.id == map.greatMarket
        }
        for (r in map.routes) r.known = map.nodes[r.a].known && map.nodes[r.b].known && (!fog || startHops[r.a] == 0 || startHops[r.b] == 0)
        map.nodes[start].visited = true
        map.nodes[start].known = true

        // caravan
        val gold = (caravanDef.gold * config.difficulty.startGoldMul).roundToInt()
        val caravan = Caravan(node = start, gold = gold, leaderSkills = caravanDef.leaderSkills)
        for (b in caravanDef.camels) {
            caravan.camels.add(Camel(caravan.nextCamelId++, b, rng.nextInt(qafila.content.base.CAMEL_NAMES.size)))
        }
        for (id in caravanDef.crew) caravan.crew.add(CrewMember(id, morale = 72.0))
        caravan.items.addAll(caravanDef.items)
        for ((g, q) in caravanDef.cargo) caravan.cargo[g] = CargoLot(q, db.good(g).basePrice * q * 0.6)
        caravan.water = caravanDef.water.toDouble()
        caravan.food = caravanDef.food.toDouble()

        // reputation
        val reputation = linkedMapOf<String, Int>()
        for (f in db.factions) reputation[f.id] = 0
        for ((f, v) in caravanDef.rep) reputation[f] = v
        map.nodes[start].faction?.let { reputation[it] = (reputation[it] ?: 0) + 5 }

        // grand contract
        val grand0 = makeGrand(map, markets, config.difficulty, rng)
        val gm = qafila.meta.Legacy.grandMultiplier(config.legacyRank)
        val sealDiscount = if ("charter_seal" in config.legacies && config.legacyRank > 0) 0.85 else 1.0
        val grand = if (gm == 1.0 && sealDiscount == 1.0) grand0 else GrandContract(grand0.target,
            grand0.goods.mapValues { (_, q) -> kotlin.math.max(2, (q * gm).roundToInt()) }, (grand0.fee * gm * sealDiscount).roundToInt(), (grand0.reward * gm).roundToInt())

        // rival starts somewhere else, moderately far
        val rivalStartCands = map.nodes.filter { markets.containsKey(it.id) && it.id != start && it.id != map.greatMarket }
        val rivalStart = rng.weighted(rivalStartCands) { distGm[it.id] }!!.id
        val rivalBoost = mods.fold(1.0) { a, m -> a * m.rivalBoost }
        val rival = RivalState(
            nameIdx = rng.nextInt(qafila.content.base.RIVAL_NAMES.size),
            node = rivalStart,
            gold = (560 * rivalBoost * (if (config.difficulty == Difficulty.HARD) 1.2 else if (config.difficulty == Difficulty.EASY) 0.8 else 1.0)).roundToInt(),
            capacity = 300.0 * rivalBoost,
            speed = 80.0 * (0.9 + 0.1 * rivalBoost),
        )

        val state = GameState(
            config = config,
            map = map,
            caravan = caravan,
            markets = markets,
            reputation = reputation,
            grand = grand,
            rival = rival,
            seasonDays = seasonDays,
            rngWorld = rng.fork(1),
            rngEvents = rng.fork(2),
            rngCombat = rng.fork(3),
        )
        for (b in Biome.entries) state.weather[b] = Weather.CLEAR
        Weather0.initial(state)
        markets[start]?.let { state.knownPrices[start] = Markets.snapshot(state, it, KnowledgeSource.VISITED) }
        // the caravan master knows the markets around home
        for ((id, m) in markets) if (id != start && startHops[id] in 1..2) state.knownPrices[id] = Markets.snapshot(state, m, KnowledgeSource.RUMOR)
        state.stats.visited.add(start)
        for (u in unlocks) state.flags.add("unlock:$u")
        Contracts.refreshBoard(state, start)
        if (config.tutorial) TutorialFlow.prepareStart(state)
        state.log(L("يبدأ الموسم من {node}. العقد الكبير ينتظرك في {gm}.", "The season begins at {node}. The grand contract awaits at {gm}.")
            .fill("node" to Names.node(state, start), "gm" to Names.node(state, map.greatMarket)), LogKind.INFO)
        return state
    }

    private fun makeGrand(map: WorldMap, markets: Map<Int, Market>, difficulty: Difficulty, rng: Rng): GrandContract {
        val gm = map.greatMarket
        val hops = map.hops(gm)
        // goods produced (eq well above reference) at least 2 hops away from the Great Market
        val producedFar = mutableMapOf<String, Int>()
        for ((nodeId, m) in markets) {
            if (hops[nodeId] < 2) continue
            val arch = db.archetype(map.nodes[nodeId].archetype)
            for ((g, mul) in arch.produces) if (mul >= 2.0) producedFar[g] = max(producedFar[g] ?: 0, hops[nodeId])
        }
        val valuable = producedFar.keys.map { db.good(it) }
            .filter { it.category in setOf(GoodCategory.LUXURY, GoodCategory.AROMATIC, GoodCategory.SEA, GoodCategory.SPICE, GoodCategory.KNOWLEDGE, GoodCategory.ANIMAL, GoodCategory.CRAFT, GoodCategory.TEXTILE) &&
                it.restrictedBy.isEmpty() && it.basePrice >= 18 }
        val picks = mutableListOf<qafila.content.GoodDef>()
        val cats = mutableSetOf<GoodCategory>()
        // draw each jitter once: a selector that calls the RNG would draw a sort-algorithm-dependent number of
        // times and desynchronize seeds across platforms
        val order = rng.shuffled(valuable).map { it to (producedFar[it.id] ?: 0) + rng.nextDouble() }
        for (g in order.sortedByDescending { it.second }.map { it.first }) {
            if (picks.size >= 3) break
            if (g.category in cats) continue
            picks.add(g); cats.add(g.category)
        }
        if (picks.size < 3) for (g in rng.shuffled(valuable)) { if (picks.size >= 3) break; if (g !in picks) picks.add(g) }
        val valueTarget = when (difficulty) { Difficulty.EASY -> 1300.0; Difficulty.NORMAL -> 1600.0; Difficulty.HARD -> 2200.0 }
        val goods = linkedMapOf<String, Int>()
        for (g in picks) {
            val share = valueTarget / picks.size
            goods[g.id] = max(2, (share / g.basePrice).roundToInt())
        }
        val fee = when (difficulty) { Difficulty.EASY -> 900; Difficulty.NORMAL -> 1200; Difficulty.HARD -> 1800 }
        val reward = (valueTarget * 1.2 + fee * 0.5).roundToInt()
        return GrandContract(gm, goods, fee, reward)
    }
}

object Names {
    private val db get() = Content.db
    fun node(s: GameState, id: Int): L = db.place(s.map.nodes[id].nameId).name
    fun good(id: String): L = db.goodById[id]?.name ?: L(id, id)
    fun crew(id: String): L = db.crewById[id]?.name ?: L(id, id)
    fun rival(s: GameState): L = qafila.content.base.RIVAL_NAMES[s.rival.nameIdx % qafila.content.base.RIVAL_NAMES.size]
    fun faction(id: String?): L = id?.let { db.factionById[it]?.name } ?: L("", "")
}

/** Weather model: per-biome Markov chain driven by season. */
object Weather0 {
    fun initial(s: GameState) {
        for (b in Biome.entries) s.weather[b] = roll(s, b, Weather.CLEAR)
    }

    fun daily(s: GameState) {
        for (b in Biome.entries) s.weather[b] = roll(s, b, s.weather[b] ?: Weather.CLEAR)
    }

    private fun roll(s: GameState, b: Biome, prev: Weather): Weather {
        val r = s.rngWorld
        val phase = s.seasonPhase()
        val stormMul = Calc.modifiers(s).fold(1.0) { a, m -> a * m.stormMul }
        // persistence
        if (prev != Weather.CLEAR && r.chance(if (prev == Weather.SANDSTORM) 0.45 else 0.5)) return prev
        val storm = phase.stormChance * stormMul * when (b) { Biome.SAND -> 1.6; Biome.SABKHA -> 1.2; Biome.GRAVEL -> 1.0; Biome.STEPPE -> 0.7; Biome.MOUNTAIN, Biome.WADI -> 0.4; Biome.COAST -> 0.5; Biome.HARRAH -> 0.8 }
        val rain = phase.rainChance * when (b) { Biome.MOUNTAIN -> 2.0; Biome.COAST -> 1.2; Biome.WADI -> 1.3; else -> 1.0 }
        val fog = if (b == Biome.COAST) 0.08 else if (b == Biome.MOUNTAIN) 0.05 else 0.0
        val hot = when (phase) { SeasonPhase.QAYZ -> 0.45; SeasonPhase.SPRING -> 0.2; SeasonPhase.WASM -> 0.12; SeasonPhase.WINTER -> 0.03 }
        val scorch = if (phase == SeasonPhase.QAYZ) 0.18 * (if (b == Biome.SAND || b == Biome.SABKHA) 1.5 else 1.0) else 0.0
        val cold = if (phase == SeasonPhase.WINTER) 0.22 * (if (b == Biome.MOUNTAIN || b == Biome.STEPPE) 1.6 else 1.0) else 0.0
        val windy = 0.08
        val opts = listOf(Weather.SANDSTORM to storm, Weather.RAIN to rain, Weather.FOG to fog, Weather.HOT to hot,
            Weather.SCORCHING to scorch, Weather.COLD to cold, Weather.WINDY to windy)
        var x = r.nextDouble()
        for ((w, p) in opts) {
            if (x < p) return w
            x -= p
        }
        return Weather.CLEAR
    }
}

/** Selectable map regions (meta-progression unlocks). "peninsula" = any coast, rolled from the seed. */
object Regions {
    data class Region(val id: String, val name: L, val desc: L, val coast: CoastSide?, val unlock: String?, val unlockHint: L)

    val all = listOf(
        Region("peninsula", L("الجزيرة كلها", "The Whole Peninsula"), L("الساحل يختاره البذر.", "The seed chooses the coast."), null, null, L.EMPTY),
        Region("escarpment", L("سراة الغرب", "The Western Escarpment"), L("ساحل غربي تحرسه جبال شاهقة وحرّات سوداء.", "A western coast guarded by high mountains and black lava fields."), CoastSide.WEST, null, L.EMPTY),
        Region("gulf", L("ساحل الخليج", "The Gulf Coast"), L("سباخ ومغاصات لؤلؤ وجبل يشق النفود.", "Salt flats, pearl banks and a ridge splitting the sands."), CoastSide.EAST, "region_gulf", L("أنجز أي موسم بنجاح.", "Win any season.")),
        Region("incense", L("ساحل اللبان", "The Incense Coast"), L("جنوب تكسوه بساتين اللبان خلف الجبال.", "A south of frankincense groves behind the mountains."), CoastSide.SOUTH, "region_incense", L("انتصر على الصعوبة العادية.", "Win on Normal.")),
        Region("pearl", L("ساحل اللؤلؤ", "The Pearl Coast"), L("جزر ومغاصات وممرات بحرية: أبحر بالسنابيك، واقرأ المدّ، واغطس للؤلؤ.", "Islands, pearl beds and sea lanes: sail by dhow, read the tides, dive for pearls."), CoastSide.EAST, "region_pearl", L("أنجز أي موسم بنجاح.", "Win any season.")),
    )

    fun coast(id: String): CoastSide? = all.firstOrNull { it.id == id }?.coast
}
