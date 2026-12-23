package qafila.gen

import qafila.core.DetMath

import qafila.content.ArchetypeDef
import qafila.content.ContentDb
import qafila.content.FactionKind
import qafila.core.Rng
import qafila.model.Biome
import qafila.model.NodeKind
import qafila.state.CoastSide
import qafila.state.MapNode
import qafila.state.Route
import qafila.state.WorldMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Terrain field for a generated region; also used by the renderer to paint the map. */
class Geography(val width: Double, val height: Double, val coast: CoastSide, seed: Long, private val seaBoost: Double = 0.0) {
    private val r = Rng.seeded(seed)
    private val coastNoise = ValueNoise(r.fork(1), 180.0, 3)
    private val sandNoise = ValueNoise(r.fork(2), 320.0, 3)
    private val mountNoise = ValueNoise(r.fork(3), 150.0, 3)
    private val wadiNoise = ValueNoise(r.fork(4), 260.0, 2)
    private val harrahNoise = ValueNoise(r.fork(5), 120.0, 2)
    private val steppeNoise = ValueNoise(r.fork(6), 400.0, 2)
    private val ridgeOffset = r.range(0.42, 0.62)

    /** Distance inland from the map edge that faces the sea. */
    fun inland(x: Double, y: Double): Double = when (coast) {
        CoastSide.WEST -> x
        CoastSide.EAST -> width - x
        CoastSide.SOUTH -> height - y
    }

    private fun along(x: Double, y: Double): Double = when (coast) {
        CoastSide.WEST, CoastSide.EAST -> y
        CoastSide.SOUTH -> x
    }

    fun seaEdge(x: Double, y: Double): Double = 70.0 + seaBoost + coastNoise.at(along(x, y), 0.0) * 90.0

    fun isSea(x: Double, y: Double): Boolean = inland(x, y) < seaEdge(x, y)

    /** null = sea. */
    fun biomeAt(x: Double, y: Double): Biome? {
        val d = inland(x, y)
        val edge = seaEdge(x, y)
        if (d < edge) return null
        val fromCoast = d - edge
        if (fromCoast < 75) {
            return if (coast == CoastSide.EAST && sandNoise.at(x, y) > 0.55) Biome.SABKHA else Biome.COAST
        }
        val m = mountNoise.at(x, y)
        when (coast) {
            CoastSide.WEST, CoastSide.SOUTH -> {
                // escarpment parallel to the coast
                if (fromCoast < 240 + m * 90) {
                    return if (harrahNoise.at(x, y) > 0.64 && fromCoast > 150) Biome.HARRAH else Biome.MOUNTAIN
                }
            }
            CoastSide.EAST -> {
                if (fromCoast < 170 && sandNoise.at(x + 999, y) > 0.58) return Biome.SABKHA
                // an inland ridge running across the map
                val ridge = abs(inland(x, y) / (if (coast == CoastSide.EAST) width else height) - ridgeOffset)
                if (ridge < 0.035 + m * 0.03) return Biome.MOUNTAIN
            }
        }
        if (harrahNoise.at(x * 1.3, y * 1.3) > 0.72) return Biome.HARRAH
        val w = wadiNoise.at(x, y)
        if (abs(w - 0.5) < 0.035) return Biome.WADI
        val s = sandNoise.at(x, y)
        if (s > 0.56) return Biome.SAND
        // the far side from the sea is green steppe
        val far = d / (if (coast == CoastSide.SOUTH) height else width)
        if (far > 0.72 && steppeNoise.at(x, y) > 0.42) return Biome.STEPPE
        if (steppeNoise.at(x + 500, y) > 0.66) return Biome.STEPPE
        return Biome.GRAVEL
    }

    /** Is this point in the southern third (frankincense country)? */
    fun southern(x: Double, y: Double): Boolean = when (coast) {
        CoastSide.SOUTH -> inland(x, y) < height * 0.45
        else -> y > height * 0.62
    }
}

object MapGen {
    const val WIDTH = 1600.0
    const val HEIGHT = 1000.0

    fun generate(seed: Long, nodeTarget: Int, db: ContentDb, forcedCoast: CoastSide? = null, pearlCoast: Boolean = false): Pair<WorldMap, Geography> {
        val rng = Rng.seeded(seed xor 0x6D61704C)
        val rolled = CoastSide.entries[rng.nextInt(CoastSide.entries.size)]
        val coast = forcedCoast ?: rolled
        val geoSeed = rng.nextLong()
        val seaBoost = if (pearlCoast) 130.0 else 0.0
        val geo = Geography(WIDTH, HEIGHT, coast, geoSeed, seaBoost)
        val offshoreCount = if (pearlCoast) 6 else 0
        val target = nodeTarget.coerceIn(40, 60) - offshoreCount

        // ---- 1. node placement (dart throwing with decreasing radius)
        val pts = mutableListOf<Pair<Double, Double>>()
        var radius = sqrt(WIDTH * HEIGHT * 0.8 / target) * 0.86
        var attempts = 0
        while (pts.size < target && attempts < 40000) {
            attempts++
            if (attempts % 4000 == 0) radius *= 0.93
            val x = rng.range(60.0, WIDTH - 60.0)
            val y = rng.range(60.0, HEIGHT - 60.0)
            if (geo.isSea(x, y)) continue
            if (geo.inland(x, y) < geo.seaEdge(x, y) + 14) continue
            if (pts.any { DetMath.dist(it.first - x, it.second - y) < radius }) continue
            pts.add(x to y)
        }
        val n = pts.size
        val biomes = pts.map { (x, y) -> geo.biomeAt(x, y) ?: Biome.COAST }

        // ---- 2. routes: Gabriel graph, pruned
        val edges = mutableListOf<Pair<Int, Int>>()
        for (i in 0 until n) for (j in i + 1 until n) {
            val (xi, yi) = pts[i]; val (xj, yj) = pts[j]
            val mx = (xi + xj) / 2; val my = (yi + yj) / 2
            val r2 = ((xi - xj) * (xi - xj) + (yi - yj) * (yi - yj)) / 4
            var ok = true
            for (k in 0 until n) {
                if (k == i || k == j) continue
                val (xk, yk) = pts[k]
                if ((xk - mx) * (xk - mx) + (yk - my) * (yk - my) < r2) { ok = false; break }
            }
            if (!ok) continue
            if (geo.isSea(mx, my)) continue
            edges.add(i to j)
        }
        fun len(e: Pair<Int, Int>) = DetMath.dist(pts[e.first].first - pts[e.second].first, pts[e.first].second - pts[e.second].second)
        val maxLen = radius * 2.6
        val kept = edges.filter { len(it) <= maxLen }.toMutableList()
        connect(n, kept, edges, ::len)
        // thin out some edges to create meaningful route choices (keep connectivity)
        val shuffled = rng.shuffled(kept.toList())
        for (e in shuffled) {
            if (kept.size <= n * 1.35) break
            if (!rng.chance(0.22)) continue
            val degA = kept.count { it.first == e.first || it.second == e.first }
            val degB = kept.count { it.first == e.second || it.second == e.second }
            if (degA <= 2 || degB <= 2) continue
            kept.remove(e)
            if (!connected(n, kept)) kept.add(e)
        }

        // ---- 3. node kinds and archetypes
        val hopsCache = HashMap<Int, IntArray>()
        fun hops(from: Int): IntArray = hopsCache.getOrPut(from) { bfs(n, kept, from) }

        // great market: an interior node, far from the sea, well connected
        val degree = IntArray(n)
        for ((a, b) in kept) { degree[a]++; degree[b]++ }
        val gmCandidates = (0 until n).filter { biomes[it] != Biome.COAST && biomes[it] != Biome.SABKHA && biomes[it] != Biome.MOUNTAIN && biomes[it] != Biome.HARRAH }
        val gm = rng.weighted(gmCandidates.ifEmpty { (0 until n).toList() }) { i ->
            val (x, y) = pts[i]
            val inland = geo.inland(x, y) / (if (coast == CoastSide.SOUTH) HEIGHT else WIDTH)
            val edgeAway = min(min(x, WIDTH - x), min(y, HEIGHT - y)) / 300.0
            (0.5 + inland) * (0.6 + min(edgeAway, 1.0)) * (1.0 + degree[i] * 0.4)
        }!!

        val archetypeOf = arrayOfNulls<ArchetypeDef>(n)
        archetypeOf[gm] = db.archetype("great_market")
        val byKind = db.archetypes.filter { it.kind != NodeKind.GREAT_MARKET }
        for (i in 0 until n) {
            if (i == gm) continue
            val b = biomes[i]
            val (x, y) = pts[i]
            val south = geo.southern(x, y)
            val nearSea = geo.inland(x, y) - geo.seaEdge(x, y) < 60
            val cands = byKind.filter { b in it.biomes }
            archetypeOf[i] = rng.weighted(cands) { a ->
                var w = a.weight
                when (a.id) {
                    "incense_grove" -> w *= if (south) 3.0 else 0.15
                    "port_pearl", "port_spice" -> w *= if (nearSea) 2.6 else 0.0
                    "fishing_village" -> w *= if (nearSea) 1.2 else 0.0
                    "well" -> w *= when (b) { Biome.SAND, Biome.HARRAH, Biome.SABKHA -> 1.8; Biome.GRAVEL -> 1.0; else -> 0.5 }
                    "pass" -> w *= if (b == Biome.MOUNTAIN) 1.0 else 0.6
                    "camp_bedouin" -> w *= if (b == Biome.SAND || b == Biome.STEPPE) 1.4 else 0.8
                    "trade_city", "scholar_city" -> w *= if (hops(gm)[i] in 2..99) 1.0 else 0.2
                    "khan" -> w *= if (degree[i] >= 4) 1.6 else 0.6
                }
                w
            } ?: db.archetype("khan")
        }
        // coverage: every good needs at least one producer; key producers at least two
        val essentials = listOf("port_pearl", "port_spice", "incense_grove", "incense_grove", "highland_town", "rose_terraces",
            "mining_town", "trade_city", "scholar_city", "camp_bedouin", "horse_town", "weaver_town", "oasis_dates", "salt_town", "herb_valley")
        for (need in essentials) {
            val def = db.archetype(need)
            val have = archetypeOf.count { it?.id == need }
            val wanted = essentials.count { it == need }
            if (have >= wanted) continue
            // convert a non-essential node whose biome fits
            val candidates = (0 until n).filter { i ->
                i != gm && biomes[i] in def.biomes &&
                    (archetypeOf[i]!!.id !in essentials || archetypeOf.count { it?.id == archetypeOf[i]!!.id } > essentials.count { it == archetypeOf[i]!!.id }) &&
                    (need != "port_pearl" && need != "port_spice" || geo.inland(pts[i].first, pts[i].second) - geo.seaEdge(pts[i].first, pts[i].second) < 75)
            }
            val pick = rng.weighted(candidates) { i ->
                val a = archetypeOf[i]!!
                (if (a.kind == NodeKind.WELL || a.kind == NodeKind.PASS || a.kind == NodeKind.RUINS) 0.6 else 1.0) *
                    (if (need == "incense_grove" && geo.southern(pts[i].first, pts[i].second)) 4.0 else 1.0)
            }
            if (pick != null) archetypeOf[pick] = def
        }
        // every good must have at least one producer
        for (g in db.goods) {
            if (g.unlock != null) continue
            val producedSomewhere = (0 until n).any { (archetypeOf[it]!!.produces[g.id] ?: 0.0) >= 1.5 }
            if (producedSomewhere) continue
            val producers = byKind.filter { (it.produces[g.id] ?: 0.0) >= 1.5 }.sortedByDescending { it.produces[g.id] }
            val counts = archetypeOf.groupingBy { it!!.id }.eachCount()
            var done = false
            for (def in producers) {
                val cands = (0 until n).filter { i -> i != gm && biomes[i] in def.biomes && (counts[archetypeOf[i]!!.id] ?: 0) > 1 &&
                    (def.kind != NodeKind.PORT || geo.inland(pts[i].first, pts[i].second) - geo.seaEdge(pts[i].first, pts[i].second) < 75) }
                val pick = rng.pickOrNull(cands) ?: continue
                archetypeOf[pick] = def; done = true; break
            }
            if (!done) {
                // relax the biome rule: any duplicated, non-port archetype becomes the first land producer
                val def = producers.firstOrNull { it.kind != NodeKind.PORT } ?: producers.firstOrNull() ?: continue
                val cands = (0 until n).filter { i -> i != gm && (counts[archetypeOf[i]!!.id] ?: 0) > 1 }
                rng.pickOrNull(cands)?.let { archetypeOf[it] = def }
            }
        }
        // guarantee a sprinkling of ruins and wells
        for ((kind, min) in listOf("ruins" to 2, "well" to 3)) {
            while (archetypeOf.count { it?.id == kind } < min) {
                val c = (0 until n).filter { it != gm && archetypeOf[it]!!.kind in setOf(NodeKind.TOWN, NodeKind.OASIS, NodeKind.KHAN) &&
                    archetypeOf.count { a -> a?.id == archetypeOf[it]!!.id } > 1 }
                val p = rng.pickOrNull(c) ?: break
                archetypeOf[p] = db.archetype(kind)
            }
        }

        // ---- 4. names
        val usedNames = mutableSetOf<String>()
        val names = Array(n) { "" }
        val order = (0 until n).sortedBy { if (it == gm) -1 else 0 }
        for (i in order) {
            val kind = archetypeOf[i]!!.kind
            val b = biomes[i]
            fun fits(p: qafila.content.PlaceName) = (p.biomes.isEmpty() || b in p.biomes) && !p.id.startsWith("i_")
            val free = db.places.filter { it.id !in usedNames && NodeKind.GREAT_MARKET !in it.kinds || (kind == NodeKind.GREAT_MARKET && it.id !in usedNames) }
            var pool = free.filter { kind in it.kinds && fits(it) }
            if (pool.isEmpty()) pool = free.filter { (NodeKind.TOWN in it.kinds || NodeKind.CITY in it.kinds) && fits(it) && NodeKind.GREAT_MARKET !in it.kinds }
            if (pool.isEmpty()) pool = free.filter { fits(it) && NodeKind.GREAT_MARKET !in it.kinds }
            if (pool.isEmpty()) pool = free.filter { NodeKind.GREAT_MARKET !in it.kinds }
            val place = rng.pick(pool)
            usedNames.add(place.id)
            names[i] = place.id
        }

        val nodes = (0 until n).map { i ->
            MapNode(i, pts[i].first, pts[i].second, archetypeOf[i]!!.kind, archetypeOf[i]!!.id, biomes[i], names[i])
        }.toMutableList()
        val seaEdges = mutableListOf<Pair<Int, Int>>()
        if (pearlCoast) addOffshore(geo, rng, db, nodes, kept, seaEdges, usedNames, offshoreCount)

        // ---- 5. factions: multi-source BFS from seats
        assignFactions(nodes, kept + seaEdges, db, rng, gm)
        for (node in nodes) if (node.archetype == "island_village" || node.kind == NodeKind.PEARL_BANK) node.faction = "coast_guild"

        // ---- 6. routes
        val routes = kept.sortedWith(compareBy({ it.first }, { it.second })).mapIndexed { idx, (a, b) ->
            val (xa, ya) = pts[a]; val (xb, yb) = pts[b]
            val counts = IntArray(Biome.entries.size)
            for (s in 1..7) {
                val t = s / 8.0
                val bb = geo.biomeAt(xa + (xb - xa) * t, ya + (yb - ya) * t) ?: Biome.COAST
                counts[bb.ordinal]++
            }
            val biome = Biome.entries[counts.indices.maxBy { counts[it] }]
            val l = DetMath.dist(xa - xb, ya - yb)
            val wind = when (biome) { Biome.MOUNTAIN -> 1.3; Biome.HARRAH -> 1.2; Biome.SAND -> 1.1; else -> 1.0 }
            val settled = listOf(a, b).count { nodes[it].kind in setOf(NodeKind.CITY, NodeKind.GREAT_MARKET, NodeKind.TOWN, NodeKind.PORT, NodeKind.KHAN) }
            var danger = biome.danger + (l / radius - 1.0) * 1.5 + rng.range(-0.5, 2.0) - settled * 0.7
            if (a == gm || b == gm) danger -= 1.5
            Route(idx, a, b, l * wind, biome, danger.roundToInt().coerceIn(1, 9))
        }.toMutableList()
        for ((a, b) in seaEdges) {
            val l = DetMath.dist(nodes[a].x - nodes[b].x, nodes[a].y - nodes[b].y)
            routes += Route(routes.size, a, b, l, Biome.COAST, rng.range(2, 5), sea = true)
        }

        // start is chosen per caravan later; store gm as provisional start
        val map = WorldMap(WIDTH, HEIGHT, coast, nodes, routes, gm, gm, geoSeed, seaBoost)
        return map to geo
    }

    /** Islands and pearl beds in the sea band, joined by sailing lanes to coastal stops and to each other. */
    private fun addOffshore(
        geo: Geography, rng: Rng, db: ContentDb, nodes: MutableList<MapNode>, landEdges: List<Pair<Int, Int>>,
        seaEdges: MutableList<Pair<Int, Int>>, usedNames: MutableSet<String>, count: Int,
    ) {
        val landCount = nodes.size
        val coastal = nodes.filter { it.biome == Biome.COAST || it.biome == Biome.SABKHA }
        val placed = mutableListOf<Pair<Double, Double>>()
        var tries = 0
        while (placed.size < count && tries++ < 6000) {
            val x = rng.range(40.0, WIDTH - 40.0)
            val y = rng.range(70.0, HEIGHT - 70.0)
            if (!geo.isSea(x, y)) continue
            val d = geo.inland(x, y)
            if (d < 25 || d > geo.seaEdge(x, y) - 30) continue
            if (placed.any { DetMath.dist(it.first - x, it.second - y) < 150 }) continue
            if (coastal.none { DetMath.dist(it.x - x, it.y - y) < 380 }) continue
            placed += x to y
        }
        placed.sortBy { (x, y) -> if (geo.coast == CoastSide.SOUTH) x else y }
        val villages = setOf(1, placed.size - 2).filter { it >= 0 && it < placed.size }.toMutableSet()
        if (placed.size >= 5) villages.add(placed.size / 2)
        for ((k, pt) in placed.withIndex()) {
            val id = nodes.size
            val village = k in villages
            val arch = db.archetype(if (village) "island_village" else "pearl_bank")
            val name = db.places.filter { it.id !in usedNames && (if (village) it.id.startsWith("i_") else NodeKind.PEARL_BANK in it.kinds) }
                .let { rng.pickOrNull(it) } ?: db.places.first { it.id !in usedNames && NodeKind.GREAT_MARKET !in it.kinds }
            usedNames.add(name.id)
            nodes += MapNode(id, pt.first, pt.second, arch.kind, arch.id, Biome.COAST, name.id)
            // lanes to the nearest coastal stops (prefer ports)
            coastal.sortedBy { DetMath.dist(it.x - pt.first, it.y - pt.second) * (if (it.kind == NodeKind.PORT) 0.7 else 1.0) }
                .take(if (village) 2 else 1)
                .filter { DetMath.dist(it.x - pt.first, it.y - pt.second) < 400 }
                .forEach { seaEdges += it.id to id }
        }
        // chain the offshore stops along the coast
        for (i in landCount until nodes.size - 1) {
            val a = nodes[i]; val b = nodes[i + 1]
            if (DetMath.dist(a.x - b.x, a.y - b.y) < 420) seaEdges += a.id to b.id
        }
        // coastal sailing lanes between mainland ports that no road joins directly
        val ports = nodes.filter { it.id < landCount && it.kind == NodeKind.PORT }
        for (i in ports.indices) for (j in i + 1 until ports.size) {
            val a = ports[i]; val b = ports[j]
            val dd = DetMath.dist(a.x - b.x, a.y - b.y)
            if (dd < 460 && landEdges.none { (p, q) -> (p == a.id && q == b.id) || (p == b.id && q == a.id) }) seaEdges += a.id to b.id
        }
        // every offshore stop must be reachable
        for (i in landCount until nodes.size) if (seaEdges.none { it.first == i || it.second == i }) {
            val near = coastal.minByOrNull { DetMath.dist(it.x - nodes[i].x, it.y - nodes[i].y) } ?: nodes.minBy { DetMath.dist(it.x - nodes[i].x, it.y - nodes[i].y) }
            seaEdges += near.id to i
        }
    }

    private fun assignFactions(nodes: List<MapNode>, edges: List<Pair<Int, Int>>, db: ContentDb, rng: Rng, gm: Int) {
        val n = nodes.size
        val adj = List(n) { mutableListOf<Int>() }
        for ((a, b) in edges) { adj[a].add(b); adj[b].add(a) }
        val owner = arrayOfNulls<String>(n)
        val dist = IntArray(n) { Int.MAX_VALUE }
        val q = ArrayDeque<Int>()
        val territorial = db.factions.filter { it.kind == FactionKind.TERRITORIAL }
        owner[gm] = "great_market"; dist[gm] = 0; q.add(gm)
        for (f in territorial) {
            val seats = nodes.filter { it.archetype in f.seats && owner[it.id] == null }
            for (s in seats) { owner[s.id] = f.id; dist[s.id] = 0; q.add(s.id) }
        }
        while (q.isNotEmpty()) {
            val c = q.removeFirst()
            for (o in rng.shuffled(adj[c])) {
                if (dist[o] > dist[c] + 1) { dist[o] = dist[c] + 1; owner[o] = owner[c]; q.add(o) }
            }
        }
        for (node in nodes) node.faction = owner[node.id] ?: "oasis_league"
    }

    private fun bfs(n: Int, edges: List<Pair<Int, Int>>, from: Int): IntArray {
        val adj = List(n) { mutableListOf<Int>() }
        for ((a, b) in edges) { adj[a].add(b); adj[b].add(a) }
        val d = IntArray(n) { -1 }
        d[from] = 0
        val q = ArrayDeque<Int>().apply { add(from) }
        while (q.isNotEmpty()) {
            val c = q.removeFirst()
            for (o in adj[c]) if (d[o] < 0) { d[o] = d[c] + 1; q.add(o) }
        }
        return d
    }

    private fun connected(n: Int, edges: List<Pair<Int, Int>>): Boolean = bfs(n, edges, 0).all { it >= 0 }

    /** Add the shortest missing edges until the graph is connected. */
    private fun connect(n: Int, kept: MutableList<Pair<Int, Int>>, all: List<Pair<Int, Int>>, len: (Pair<Int, Int>) -> Double) {
        val sorted = all.sortedBy(len)
        while (!connected(n, kept)) {
            val comp = bfs(n, kept, 0)
            val bridge = sorted.firstOrNull { (a, b) -> (comp[a] >= 0) != (comp[b] >= 0) } ?: break
            kept.add(bridge)
        }
    }

    @Suppress("unused")
    private fun clampDanger(v: Double) = max(1, min(9, v.roundToInt()))
}
