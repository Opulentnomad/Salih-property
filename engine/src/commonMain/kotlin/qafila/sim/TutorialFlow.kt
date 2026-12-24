package qafila.sim

import qafila.content.Content
import qafila.content.IntentType
import qafila.content.Service
import qafila.content.TutorialGoal
import qafila.content.TutorialStep
import qafila.model.Role
import qafila.state.GameState
import qafila.state.Phase

/**
 * The guided season: its first leg always brings a teaching event and its second an easy encounter, and nothing
 * random interrupts until both are done. Scripting depends only on game state, so replays stay deterministic.
 */
object TutorialFlow {
    const val EVENT = "tutorial_broken_strap"
    const val ENEMY = "raiders_small"
    private val db get() = Content.db

    /** True while the lesson owns the road (no random events, encounters or inspections). */
    fun scripted(s: GameState): Boolean = s.config.tutorial && s.stats.legs < 2

    /** Services the starting town must have so every lesson step can be practised there. */
    val startServices = setOf(Service.MARKET, Service.HIRE, Service.CAMELS, Service.CONTRACTS)

    /** Guarantees someone to hire (an affordable guard) and a camel to buy in the starting town. */
    fun prepareStart(s: GameState) {
        val m = s.markets[s.caravan.node] ?: return
        val guard = db.crew.filter { it.role == Role.GUARD && it.unlock == null && s.caravan.crew.none { c -> c.id == it.id } }.minByOrNull { it.hireCost }
        if (guard != null) { m.crewForHire.remove(guard.id); m.crewForHire.add(0, guard.id) }
        m.camelsForSale.remove("baladi")
        m.camelsForSale.add(0, "baladi")
    }

    /** Fires the scripted event or encounter of the current leg; true if the journey was interrupted. */
    fun interrupt(s: GameState): Boolean {
        val j = s.journey ?: return false
        return when {
            s.stats.legs == 0 && s.flags.add("tutorial_event") -> { j.events++; Events.start(s, db.eventById.getValue(EVENT), null); true }
            s.stats.legs == 1 && s.flags.add("tutorial_encounter") -> {
                j.encounterRolled = true
                Combat.start(s, ENEMY, strength = 0.7)
                s.encounter!!.apply { intent = IntentType.ATTACK; intentPower = 0.8 }
                true
            }
            else -> false
        }
    }

    /** Whether the step can be performed where the caravan stands; impossible steps are passed over. */
    private fun possible(step: TutorialStep, s: GameState): Boolean {
        if (s.phase != Phase.AT_NODE) return true
        val svc = Engine.services(s)
        val m = Engine.market(s)
        return when (step.goal) {
            TutorialGoal.OPEN_MARKET, TutorialGoal.BUY_ANY -> m != null
            TutorialGoal.BUY_WATER -> Service.WATER in svc && Calc.maxWater(s) - s.caravan.water > 0.5
            TutorialGoal.SELL_ANY -> m != null && s.caravan.cargo.any { (id, lot) -> lot.contract < 0 && db.goodById[id] != null }
            TutorialGoal.REST -> Service.REST in svc
            TutorialGoal.OPEN_HALL -> Service.HIRE in svc || Service.CAMELS in svc
            TutorialGoal.HIRE_OR_SKIP -> m != null && m.crewForHire.any { Engine.hireCost(s, it) <= s.caravan.gold }
            TutorialGoal.BUY_CAMEL -> m != null && m.camelsForSale.any { Engine.camelPrice(s, it) <= s.caravan.gold }
            else -> true
        }
    }

    /** The step to show now: keeps up with a player who does things in their own order. */
    fun current(steps: List<TutorialStep>, index: Int, s: GameState): Int {
        if (index >= steps.size) return index
        fun at(id: String) = steps.indexOfFirst { it.id == id }.coerceAtLeast(0)
        var i = index
        val legs = s.stats.legs
        if (legs == 0 && s.phase == Phase.EVENT) i = maxOf(i, at("event"))
        if (legs >= 1) i = maxOf(i, at("sell"))
        if (legs == 1 && s.phase == Phase.ENCOUNTER) i = maxOf(i, at("intent"))
        if (legs >= 2) i = maxOf(i, at("done"))
        while (i < steps.size - 1 && !possible(steps[i], s)) i++
        return i
    }
}
