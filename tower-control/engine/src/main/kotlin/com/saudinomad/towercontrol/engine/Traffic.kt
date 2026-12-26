package com.saudinomad.towercontrol.engine

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** One planned spawn. Generated purely from the seed, so traffic is reproducible. */
class SpawnItem(
    val time: Double,
    val cls: AircraftClass,
    val role: Role,
    /** < 0: never an emergency; 0: emergency on arrival; > 0: declared this many seconds after spawn. */
    val emergencyDelay: Double,
    /** Spawn position parameter in [0, 1) (edge position or fog-circle angle). */
    val edgeU: Double,
    val callsign: String,
    /** Max simultaneous aircraft allowed when this spawns. */
    val maxActive: Int,
    /** For departures: random parameter used to pick the exit. */
    val exitU: Double,
)

interface TrafficSource {
    /** Next planned spawn, or null when the stage has no more traffic. */
    fun peek(): SpawnItem?
    fun pop()
    val endless: Boolean
    val remaining: Int
}

/** Fictional callsigns in a realistic style. No real airline names. */
class CallsignFactory(private val rng: Rng) {
    private val used = HashSet<String>()

    fun next(cls: AircraftClass, role: Role): String {
        val prefixes = when (cls) {
            AircraftClass.JET -> JET
            AircraftClass.LIGHT -> LIGHT
            AircraftClass.HEAVY -> HEAVY
            AircraftClass.HELI -> HELI
            AircraftClass.REGIONAL -> REGIONAL
            AircraftClass.SUPER -> SUPER
        }
        repeat(50) {
            val p = prefixes[rng.nextInt(prefixes.size)]
            val n = when (cls) {
                AircraftClass.LIGHT, AircraftClass.HELI -> 2 + rng.nextInt(88)
                else -> if (role == Role.DEPARTURE) 500 + rng.nextInt(400) else 101 + rng.nextInt(399)
            }
            val cs = "$p $n"
            if (used.add(cs)) return cs
        }
        val cs = "${prefixes[0]} ${used.size + 100}"
        used.add(cs)
        return cs
    }

    companion object {
        val JET = listOf("Falcon", "Nasr", "Barq", "Hilal", "Rimal", "Najm", "Sahab", "Ghazal", "Qamar", "Wadi")
        val LIGHT = listOf("Sparrow", "Hudhud", "Bulbul", "Qata")
        val HEAVY = listOf("Jamal", "Dhow", "Caravan")
        val REGIONAL = listOf("Yamam", "Safa", "Marwa")
        val SUPER = listOf("Tuwaiq", "Uhud")
        val HELI = listOf("Medevac", "Rotor", "Sanad")
    }
}

/** Fixed, finite plan used by campaign stages and the daily challenge. */
class PlannedTraffic(stage: StageDef, airport: AirportDef) : TrafficSource {
    val items: List<SpawnItem>
    private var index = 0

    init {
        val rng = Rng(stage.seed)
        val names = CallsignFactory(Rng(stage.seed xor 0x5DEECE66DL))
        val out = ArrayList<SpawnItem>()
        var t = 2.0
        for (phase in stage.phases) {
            if (phase.count == 0) {
                t += phase.interval
                continue
            }
            repeat(phase.count) {
                out += makeItem(t, stage, airport, rng, names, phase.maxActive)
                t += phase.interval * Balance.SPAWN_INTERVAL_SCALE * rng.range(0.8, 1.2)
            }
        }
        items = out
    }

    override fun peek(): SpawnItem? = items.getOrNull(index)
    override fun pop() {
        index++
    }

    override val endless get() = false
    override val remaining get() = items.size - index

    companion object {
        fun makeItem(
            t: Double,
            stage: StageDef,
            airport: AirportDef,
            rng: Rng,
            names: CallsignFactory,
            maxActive: Int,
            departureShare: Double = stage.departureShare,
            emergencyChance: Double = stage.emergencyChance,
        ): SpawnItem {
            var cls = pickClass(stage.classWeights, rng)
            if (cls == AircraftClass.HELI && airport.helipads.isEmpty()) cls = AircraftClass.JET
            if (Balance.spec(cls).needsLongRunway && airport.runways.none { it.long }) cls = AircraftClass.JET
            val canDepart = airport.exits.isNotEmpty() && cls != AircraftClass.HELI
            val role = if (canDepart && rng.chance(departureShare)) Role.DEPARTURE else Role.ARRIVAL
            val emergencyDelay = if (role == Role.ARRIVAL && rng.chance(emergencyChance)) {
                if (rng.chance(0.5)) 0.0 else rng.range(8.0, 22.0)
            } else {
                -1.0
            }
            val edgeU = rng.nextDouble()
            val exitU = rng.nextDouble()
            return SpawnItem(t, cls, role, emergencyDelay, edgeU, names.next(cls, role), maxActive, exitU)
        }

        fun pickClass(weights: Map<AircraftClass, Int>, rng: Rng): AircraftClass {
            val total = AircraftClass.entries.sumOf { weights[it] ?: 0 }
            if (total <= 0) return AircraftClass.JET
            var r = rng.nextInt(total)
            for (c in AircraftClass.entries) {
                val w = weights[c] ?: 0
                if (r < w) return c
                r -= w
            }
            return AircraftClass.JET
        }
    }
}

/**
 * Endless traffic: spawn interval shrinks and the simultaneous cap grows over time, with a
 * slow wave (calm / peak / relief) laid on top. Deterministic from the seed.
 */
class EndlessTraffic(private val stage: StageDef, private val airport: AirportDef) : TrafficSource {
    private val rng = Rng(stage.seed)
    private val names = CallsignFactory(Rng(stage.seed xor 0x2545F4914F6CDD1DL))
    private var next: SpawnItem? = null
    private var t = 2.0
    private var n = 0

    init {
        advance()
    }

    private fun advance() {
        val minutes = t / 60.0
        val maxActive = min(Endless.MAX_ACTIVE_CAP, Endless.START_MAX_ACTIVE + (minutes * Endless.MAX_ACTIVE_PER_MINUTE).toInt())
        val emergency = min(Endless.EMERGENCY_CAP, stage.emergencyChance + minutes * Endless.EMERGENCY_PER_MINUTE)
        next = PlannedTraffic.makeItem(t, stage, airport, rng, names, maxActive, stage.departureShare, emergency)
        val base = max(Endless.MIN_INTERVAL, Endless.START_INTERVAL * exp(-minutes / Endless.DECAY_MINUTES))
        val wave = 1.0 + Endless.WAVE_AMPLITUDE * sin(2 * Math.PI * t / Endless.WAVE_PERIOD)
        t += base * wave * rng.range(0.85, 1.15)
        n++
    }

    override fun peek(): SpawnItem? = next
    override fun pop() = advance()
    override val endless get() = true
    override val remaining get() = Int.MAX_VALUE
}

/** Endless-mode escalation numbers (part of the balance config). */
object Endless {
    const val START_INTERVAL = 11.0
    const val MIN_INTERVAL = 3.6
    const val DECAY_MINUTES = 4.5
    const val START_MAX_ACTIVE = 3
    const val MAX_ACTIVE_PER_MINUTE = 1.2
    const val MAX_ACTIVE_CAP = 12
    const val EMERGENCY_PER_MINUTE = 0.02
    const val EMERGENCY_CAP = 0.25
    const val WAVE_AMPLITUDE = 0.35
    const val WAVE_PERIOD = 75.0
}
