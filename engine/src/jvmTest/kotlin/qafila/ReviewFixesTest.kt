package qafila

import qafila.content.Content
import qafila.content.EnemyKind
import qafila.content.IntentType
import qafila.content.Service
import qafila.model.Difficulty
import qafila.sim.Action
import qafila.sim.CombatMove
import qafila.sim.Engine
import qafila.sim.NewRun
import qafila.state.CargoLot
import qafila.state.EndReason
import qafila.state.GameState
import qafila.state.Phase
import qafila.state.RunConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Regressions for the issues found in the full code review. */
class ReviewFixesTest {
    private fun fresh(seed: Long = 11, cfg: RunConfig = RunConfig(seed, "R$seed", Difficulty.NORMAL, "peddler")): GameState = NewRun.create(cfg)

    @Test
    fun overloadedCaravanCanAlwaysLightenAndLeave() {
        val s = fresh()
        val route = s.map.routesFrom(s.caravan.node).first()
        s.caravan.cargo["salt"] = CargoLot(4000, 0.0)
        s.caravan.water = qafila.sim.Calc.maxWater(s)
        assertFalse(Engine.canTravel(s, route.id).ok, "overload should block travel")
        assertTrue(Engine.apply(s, Action.Drop(Engine.WATER, 10)).ok)
        assertTrue(Engine.apply(s, Action.Drop(Engine.FOOD, 5)).ok)
        assertTrue(Engine.apply(s, Action.Drop("salt", 4000)).ok)
        assertTrue(Engine.canTravel(s, route.id).ok, "after leaving cargo the caravan can travel")
    }

    @Test
    fun crewCannotBeHiredTwice() {
        val s = fresh()
        val towns = s.markets.keys.filter { Service.HIRE in Content.db.archetype(s.map.nodes[it].archetype).services }
        assertTrue(towns.size >= 2)
        val (a, b) = towns.take(2)
        val id = Content.db.crew.first { it.unlock == null && s.caravan.crew.none { m -> m.id == it.id } }.id
        s.markets[a]!!.crewForHire.add(id); s.markets[b]!!.crewForHire.add(id)
        s.caravan.gold = 10_000
        s.caravan.node = a
        assertTrue(Engine.apply(s, Action.Hire(id)).ok)
        assertFalse(id in s.markets[b]!!.crewForHire, "hired crew leaves every hiring board")
        s.caravan.node = b
        s.markets[b]!!.crewForHire.add(id)
        assertFalse(Engine.apply(s, Action.Hire(id)).ok)
        assertEquals(1, s.caravan.crew.count { it.id == id })
    }

    @Test
    fun weakLeaderIsNotDefeatedByAnEnemyThatDidNotStrike() {
        val s = fresh(12)
        val enemy = Content.db.enemies.first { it.kind != EnemyKind.TOLL && !it.seaOnly }
        qafila.sim.Combat.start(s, enemy.id)
        s.caravan.leaderHealth = 20.0
        s.encounter!!.intent = IntentType.PROWL
        val gold = s.caravan.gold
        val guard = s.caravan.crew.firstOrNull()?.id
        Engine.apply(s, Action.Combat(CombatMove.STRIKE, guard))
        assertTrue(s.caravan.gold >= gold, "no defeat (and no 25% gold seizure) when the enemy only prowled")
        assertTrue(s.phase != Phase.ENDED)
    }

    @Test
    fun leaderKilledInCombatEndsAsBattleDeath() {
        val s = fresh(13)
        val enemy = Content.db.enemies.filter { it.kind != EnemyKind.TOLL && !it.seaOnly }.maxBy { it.hp }
        qafila.sim.Combat.start(s, enemy.id)
        s.caravan.crew.clear()
        s.caravan.leaderHealth = 2.0
        s.encounter!!.intent = IntentType.ATTACK
        s.encounter!!.intentPower = 3.0
        assertTrue(Engine.apply(s, Action.Combat(CombatMove.STRIKE, null)).ok)
        assertTrue(s.encounter!!.log.any { it.en.startsWith("You strike:") })
        Engine.apply(s, Action.Continue) // leave the encounter's result screen
        assertEquals(Phase.ENDED, s.phase)
        assertEquals(EndReason.FELL_IN_BATTLE, s.result!!.reason)
    }

    @Test
    fun abandoningEarlyEarnsNothing() {
        val s = fresh(14)
        Engine.apply(s, Action.AbandonRun)
        assertEquals(0, s.result!!.renown)
        val p = qafila.meta.Profile()
        qafila.meta.Meta.recordRun(p, s, 0)
        assertEquals(0, p.lifetime.runs)
        assertEquals(0, p.renown)
        assertTrue(p.achievements.isEmpty())
    }

    @Test
    fun seasonLengthHasAFloorAtAnyLegacyRank() {
        val cfg = RunConfig(15, "R15", Difficulty.HARD, "peddler", listOf("short_season"), legacyRank = 10)
        assertEquals(NewRun.MIN_SEASON_DAYS, NewRun.create(cfg).seasonDays)
    }

    @Test
    fun profileUnlocksDoNotChangeTheWorld() {
        val cfg = RunConfig(16, "DAILY-X", Difficulty.NORMAL, "peddler", daily = true)
        val allUnlocks = Content.db.let { db -> (db.crew.mapNotNull { it.unlock } + db.items.mapNotNull { it.unlock } + db.contracts.mapNotNull { it.unlock } + db.goods.mapNotNull { it.unlock }).toSet() }
        val a = NewRun.create(cfg, unlockedGoods = emptySet())
        val b = NewRun.create(cfg, unlockedGoods = emptySet(), unlocks = allUnlocks)
        assertEquals(qafila.tools.CrossCheck.hash(a), qafila.tools.CrossCheck.hash(b))
        assertEquals(a.rngWorld.nextLong(), b.rngWorld.nextLong(), "world stream stays aligned")
        // even with different goods unlocked, the world stream and map stay the same
        val c = NewRun.create(cfg, unlockedGoods = null)
        assertEquals(a.caravan.node, c.caravan.node)
        assertEquals(a.grand.target, c.grand.target)
        // unlock flags are in place before the first board is rolled
        assertTrue(allUnlocks.all { "unlock:$it" in b.flags })
    }

    @Test
    fun lockedContractTemplatesNeedTheirUnlock() {
        val locked = Content.db.contracts.filter { it.unlock != null }.map { it.id }.toSet()
        val s = fresh(17)
        val issuers = s.markets.keys.toList()
        repeat(400) { i -> qafila.sim.Contracts.generate(s, issuers[i % issuers.size], null)?.let { assertFalse(it.template in locked, "locked ${it.template} offered") } }
        for (t in Content.db.contracts) t.unlock?.let { s.flags.add("unlock:$it") }
        var seen = 0
        repeat(1500) { i -> qafila.sim.Contracts.generate(s, issuers[i % issuers.size], null)?.let { if (it.template in locked) seen++ } }
        assertTrue(seen > 0, "unlocked templates appear once bought")
    }
}
