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
    fun roundTrip() {
        val code = qafila.meta.ShareCode.encode("dune42", "nomad", qafila.model.Difficulty.HARD, listOf("storms", "raiders"))
        val p = qafila.meta.ShareCode.decode(code)!!
        println("SHARECODE $code")
        kotlin.test.assertEquals("DUNE42", p.seed)
        kotlin.test.assertEquals("nomad", p.caravan)
        kotlin.test.assertEquals(qafila.model.Difficulty.HARD, p.difficulty)
        kotlin.test.assertEquals(setOf("storms", "raiders"), p.modifiers.toSet())
        kotlin.test.assertNull(qafila.meta.ShareCode.decode("hello"))
    }
}
