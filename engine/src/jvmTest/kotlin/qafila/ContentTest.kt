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
