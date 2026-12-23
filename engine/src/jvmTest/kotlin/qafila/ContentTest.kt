package qafila

import qafila.content.Content
import qafila.content.ContentValidator
import kotlin.test.Test
import kotlin.test.assertTrue

class ContentTest {
    @Test
    fun contentIsValid() {
        val errs = ContentValidator.validate(Content.db)
        if (errs.isNotEmpty()) println(errs.joinToString("\n"))
        assertTrue(errs.isEmpty(), "${errs.size} content problems")
    }

    @Test
    fun reportCounts() {
        val db = Content.db
        println("CONTENT goods=${db.goods.size} archetypes=${db.archetypes.size} places=${db.places.size} factions=${db.factions.size} " +
            "crew=${db.crew.size} items=${db.items.size} enemies=${db.enemies.size} contracts=${db.contracts.size} " +
            "achievements=${db.achievements.size} caravans=${db.caravans.size} modifiers=${db.modifiers.size} events=${db.events.size} tutorial=${db.tutorial.size}")
        assertTrue(db.goods.size == 40)
        assertTrue(db.factions.size == 12)
        assertTrue(db.caravans.size == 8)
        assertTrue(db.modifiers.size == 10)
    }
}

class EventTextTest {
    @Test
    fun genderTokensResolve() {
        val e = qafila.sim.Events
        kotlin.test.assertEquals("عادت فاطمة", e.gendered("[[عاد|عادت]] فاطمة", true))
        kotlin.test.assertEquals("spotted him", e.gendered("spotted [[him|her]]", false))
        kotlin.test.assertEquals("no tokens", e.gendered("no tokens", true))
    }

    @Test
    fun everyTriggerHasContent() {
        val db = Content.db
        for (t in listOf(qafila.model.Trigger.TRAVEL, qafila.model.Trigger.ARRIVAL, qafila.model.Trigger.TOWN,
            qafila.model.Trigger.CAMP, qafila.model.Trigger.RUINS, qafila.model.Trigger.CREW, qafila.model.Trigger.CHAIN)) {
            val n = db.eventsByTrigger[t]?.size ?: 0
            println("TRIGGER $t = $n")
            assertTrue(n >= 10, "trigger $t has only $n events")
        }
        assertTrue(db.events.size >= 250, "need 250 events, have ${db.events.size}")
        // every crew member has a two-part personal storyline
        assertTrue(db.crew.all { it.story.size >= 2 }, "crew without stories: ${db.crew.filter { it.story.size < 2 }.map { it.id }}")
    }
}

class MetaTest {
    @Test
    fun achievementsAllHaveRules() {
        val db = Content.db
        println("ACHIEVEMENTS ${db.achievements.size}")
        assertTrue(db.achievements.size == 40)
        val missing = db.achievements.map { it.id }.filter { it !in qafila.meta.Achievements.rules }
        assertTrue(missing.isEmpty(), "no rule for $missing")
        val orphan = qafila.meta.Achievements.rules.keys.filter { db.achievementById[it] == null }
        assertTrue(orphan.isEmpty(), "rule without def: $orphan")
    }

    @Test
    fun recordingRunsGrantsRenownAndHistory() {
        val p = qafila.meta.Profile()
        val s = qafila.bot.playSeason(qafila.state.RunConfig(5, "M5", qafila.model.Difficulty.EASY, "peddler"), qafila.bot.makeBot(qafila.bot.BotKind.GREEDY, 5))
        val newly = qafila.meta.Meta.recordRun(p, s, 0)
        assertTrue(p.history.size == 1 && p.renown > 0 && p.lifetime.runs == 1)
        println("META renown=${p.renown} newly=$newly")
    }
}

class ShareCodeTest {
    @Test
    fun roundTripReproducesTheSeason() {
        // seed text with punctuation (as the daily uses) must survive the code
        val cfg = qafila.state.RunConfig(qafila.core.Rng.hashString("DAILY-2026-12-23"), "DAILY-2026-12-23", qafila.model.Difficulty.HARD, "nomad",
            listOf("storms", "raiders"), nodeTarget = 58, region = "pearl", legacyRank = 2, legacies = listOf("fortune", "herd"))
        val code = qafila.meta.ShareCode.encode(cfg)
        val p = qafila.meta.ShareCode.decode(code)!!
        println("SHARECODE $code")
        kotlin.test.assertEquals(cfg.seed, p.seed)
        kotlin.test.assertEquals("nomad", p.caravan)
        kotlin.test.assertEquals(qafila.model.Difficulty.HARD, p.difficulty)
        kotlin.test.assertEquals(setOf("storms", "raiders"), p.modifiers.toSet())
        kotlin.test.assertEquals("pearl", p.region); kotlin.test.assertEquals(58, p.nodeTarget)
        kotlin.test.assertEquals(2, p.legacyRank); kotlin.test.assertEquals(setOf("fortune", "herd"), p.legacies.toSet())
        // the decoded config generates the identical season
        val a = qafila.sim.NewRun.create(cfg); val b = qafila.sim.NewRun.create(p.toConfig())
        kotlin.test.assertEquals(qafila.tools.CrossCheck.hash(a), qafila.tools.CrossCheck.hash(b))
        kotlin.test.assertNull(qafila.meta.ShareCode.decode("hello"))
        kotlin.test.assertNotNull(qafila.meta.ShareCode.decode("QF1-DUNE42-7-2-204"))
    }
}

class LegacyTest {
    @Test
    fun legacyRanksHardenAndPerksApply() {
        val base = qafila.sim.NewRun.create(qafila.state.RunConfig(77, "L77", qafila.model.Difficulty.NORMAL, "peddler"))
        val cfg = qafila.state.RunConfig(77, "L77", qafila.model.Difficulty.NORMAL, "peddler", legacyRank = 2, legacies = listOf("fortune", "herd", "charter_seal"))
        val s = qafila.sim.NewRun.create(cfg)
        qafila.meta.Legacy.apply(s, cfg.legacyRank, cfg.legacies, "salem")
        kotlin.test.assertEquals(base.seasonDays - 10, s.seasonDays)
        kotlin.test.assertTrue(s.grand.goods.values.sum() > base.grand.goods.values.sum())
        kotlin.test.assertEquals(base.caravan.gold + 300, s.caravan.gold)
        kotlin.test.assertEquals(base.caravan.camels.size + 2, s.caravan.camels.size)
        println("LEGACY rank2: season ${s.seasonDays} (base ${base.seasonDays}), grand goods ${s.grand.goods.values.sum()} vs ${base.grand.goods.values.sum()}, fee ${s.grand.fee} vs ${base.grand.fee}")
    }

    @Test
    fun challengeLadderIsValid() {
        val db = Content.db
        for (r in qafila.meta.Challenges.ladder) {
            kotlin.test.assertNotNull(db.caravanById[r.caravan], r.id)
            r.modifiers.forEach { kotlin.test.assertNotNull(db.modifierById[it], "${r.id} $it") }
            kotlin.test.assertTrue(qafila.sim.Regions.all.any { it.id == r.region }, r.id)
        }
        kotlin.test.assertEquals(10, qafila.meta.Challenges.ladder.size)
    }
}

class ModTest {
    @Test
    fun examplePackValidatesAndPlaysIntoMarkets() {
        val text = java.io.File("../docs/mods/saffron_route.json").readText()
        val r = qafila.mods.ModLoader.parse(text)
        if (!r.ok) println(r.errors.joinToString("\n"))
        assertTrue(r.ok, "example pack invalid")
        val db = qafila.mods.ModLoader.merge(listOf(r.pack!!))
        assertTrue(db.goodById.containsKey("saffron_route_halwa") && db.eventById.containsKey("saffron_route_brother"))
        // new goods actually appear in generated markets
        Content.install(db)
        try {
            val s = qafila.sim.NewRun.create(qafila.state.RunConfig(3, "MOD", qafila.model.Difficulty.NORMAL, "peddler"))
            val inMarkets = s.markets.values.count { m -> m.find("saffron_route_attar") != null || m.find("saffron_route_halwa") != null }
            println("MOD saffron_route: markets carrying pack goods = $inMarkets")
            assertTrue(inMarkets > 0)
            val season = qafila.bot.playSeason(qafila.state.RunConfig(3, "MOD", qafila.model.Difficulty.NORMAL, "peddler"), qafila.bot.makeBot(qafila.bot.BotKind.GREEDY, 3))
            assertTrue(season.phase == qafila.state.Phase.ENDED)
        } finally { Content.install(null) }
    }

    @Test
    fun badPacksAreRejectedWithReasons() {
        val r1 = qafila.mods.ModLoader.parse("{ not json")
        assertTrue(!r1.ok && r1.errors.isNotEmpty())
        val clash = """{"id":"clash_pack","goods":[{"id":"dates","name":{"ar":"x","en":"x"},"desc":{"ar":"x","en":"x"},"category":"STAPLE","basePrice":1,"weight":1,"volume":1,"refStock":10}]}"""
        val r2 = qafila.mods.ModLoader.parse(clash)
        println("MOD rejection: ${r2.errors}")
        assertTrue(!r2.ok && r2.errors.any { "collides" in it })
        val dead = """{"id":"dead_pack","events":[{"id":"dead_pack_e","trigger":"TOWN","title":{"ar":"x","en":"x"},"text":{"ar":"x","en":"x"},"choices":[{"label":{"ar":"x","en":"x"},"requires":[{"type":"gold","gold":5}],"success":{"text":{"ar":"x","en":"x"}}}]}]}"""
        assertTrue(qafila.mods.ModLoader.parse(dead).errors.any { "dead end" in it })
    }
}
