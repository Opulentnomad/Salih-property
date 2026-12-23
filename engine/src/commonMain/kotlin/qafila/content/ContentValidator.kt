package qafila.content

import qafila.model.Trigger

/** Schema validation for content (base game and mod packs). Returns human-readable problems. */
object ContentValidator {
    fun validate(db: ContentDb): List<String> {
        val errs = mutableListOf<String>()
        fun dup(kind: String, ids: List<String>) {
            ids.groupBy { it }.filter { it.value.size > 1 }.keys.forEach { errs += "duplicate $kind id: $it" }
        }
        dup("good", db.goods.map { it.id })
        dup("archetype", db.archetypes.map { it.id })
        dup("place", db.places.map { it.id })
        dup("faction", db.factions.map { it.id })
        dup("breed", db.breeds.map { it.id })
        dup("trait", db.traits.map { it.id })
        dup("crew", db.crew.map { it.id })
        dup("item", db.items.map { it.id })
        dup("enemy", db.enemies.map { it.id })
        dup("contract", db.contracts.map { it.id })
        dup("achievement", db.achievements.map { it.id })
        dup("caravan", db.caravans.map { it.id })
        dup("modifier", db.modifiers.map { it.id })
        dup("event", db.events.map { it.id })
        dup("tutorial", db.tutorial.map { it.id })

        fun good(ctx: String, id: String) { if (db.goodById[id] == null) errs += "$ctx: unknown good '$id'" }
        fun faction(ctx: String, id: String) { if (db.factionById[id] == null) errs += "$ctx: unknown faction '$id'" }
        fun item(ctx: String, id: String) { if (db.itemById[id] == null) errs += "$ctx: unknown item '$id'" }
        fun crew(ctx: String, id: String) { if (db.crewById[id] == null) errs += "$ctx: unknown crew '$id'" }
        fun enemy(ctx: String, id: String) { if (db.enemyById[id] == null) errs += "$ctx: unknown enemy '$id'" }
        fun event(ctx: String, id: String) { if (db.eventById[id] == null) errs += "$ctx: unknown event '$id'" }
        fun text(ctx: String, t: qafila.core.L) {
            if (t.ar.isBlank()) errs += "$ctx: missing Arabic text"
            if (t.en.isBlank()) errs += "$ctx: missing English text"
        }

        for (g in db.goods) {
            text("good ${g.id}", g.name); text("good ${g.id} desc", g.desc)
            g.restrictedBy.forEach { faction("good ${g.id}", it) }
            if (g.basePrice <= 0 || g.refStock <= 0) errs += "good ${g.id}: bad economy numbers"
        }
        for (a in db.archetypes) {
            (a.produces.keys + a.consumes.keys + a.trades).forEach { good("archetype ${a.id}", it) }
        }
        for (f in db.factions) { text("faction ${f.id}", f.name); f.seats.forEach { s -> if (db.archetypeById[s] == null) errs += "faction ${f.id}: unknown seat $s" } }
        for (t in db.traits) text("trait ${t.id}", t.name)
        for (c in db.crew) {
            text("crew ${c.id}", c.name); text("crew ${c.id} bio", c.bio)
            c.traits.forEach { if (db.traitById[it] == null) errs += "crew ${c.id}: unknown trait $it" }
            c.story.forEach { id ->
                event("crew ${c.id} story", id)
                db.eventById[id]?.let { if (it.crew != c.id) errs += "crew ${c.id}: story event $id must set crew = \"${c.id}\"" }
            }
        }
        for (i in db.items) { text("item ${i.id}", i.name); text("item ${i.id} desc", i.desc); if (i.price <= 0) errs += "item ${i.id}: price" }
        for (e in db.enemies) {
            text("enemy ${e.id}", e.name)
            e.victoryRep.keys.forEach { faction("enemy ${e.id}", it) }
            if (e.intents.isEmpty()) errs += "enemy ${e.id}: no intents"
        }
        for (t in db.contracts) {
            text("contract ${t.id}", t.title); text("contract ${t.id} desc", t.desc)
            t.factions.forEach { faction("contract ${t.id}", it) }
            t.goods.forEach { good("contract ${t.id}", it) }
            if (t.hopsMin > t.hopsMax) errs += "contract ${t.id}: hops range"
        }
        for (a in db.achievements) text("achievement ${a.id}", a.name)
        for (c in db.caravans) {
            text("caravan ${c.id}", c.name)
            c.crew.forEach { crew("caravan ${c.id}", it) }
            c.items.forEach { item("caravan ${c.id}", it) }
            c.cargo.keys.forEach { good("caravan ${c.id}", it) }
            c.camels.forEach { if (db.breedById[it] == null) errs += "caravan ${c.id}: unknown breed $it" }
            c.rep.keys.forEach { faction("caravan ${c.id}", it) }
            c.startArchetypes.forEach { if (db.archetypeById[it] == null) errs += "caravan ${c.id}: unknown archetype $it" }
        }
        for (m in db.modifiers) text("modifier ${m.id}", m.name)

        // events
        val crewStoryIds = db.crew.flatMap { it.story }.toSet()
        for (e in db.events) {
            val ctx = "event ${e.id}"
            text(ctx, e.title); text("$ctx body", e.text)
            if (e.choices.isEmpty()) errs += "$ctx: no choices"
            if (e.choices.none { it.requires.isEmpty() }) errs += "$ctx: dead end — needs at least one choice without requirements"
            e.crew?.let { crew(ctx, it); if (e.id !in crewStoryIds && e.trigger == Trigger.CREW) errs += "$ctx: crew event not listed in ${it}'s story" }
            for (c in e.conds) checkCond(db, ctx, c, errs)
            for ((i, ch) in e.choices.withIndex()) {
                val cctx = "$ctx choice $i"
                text(cctx, ch.label)
                text("$cctx success", ch.success.text)
                ch.failure?.let { text("$cctx failure", it.text) }
                if (ch.check != null && ch.failure == null) errs += "$cctx: check without failure outcome"
                if (ch.check != null && ch.check.difficulty !in 0..8) errs += "$cctx: difficulty out of range"
                for (c in ch.requires) checkCond(db, cctx, c, errs)
                for (o in listOfNotNull(ch.success, ch.failure)) for (eff in o.effects) checkEffect(db, cctx, eff, errs, ::good, ::faction, ::item, ::crew, ::enemy, ::event)
            }
        }
        // inbound chains must target CHAIN-trigger or other valid events
        return errs
    }

    private fun checkCond(db: ContentDb, ctx: String, c: Cond, errs: MutableList<String>) {
        when (c) {
            is Cond.HasGood -> if (db.goodById[c.good] == null) errs += "$ctx: unknown good ${c.good}"
            is Cond.HasCrew -> if (db.crewById[c.crew] == null) errs += "$ctx: unknown crew ${c.crew}"
            is Cond.LacksCrew -> if (db.crewById[c.crew] == null) errs += "$ctx: unknown crew ${c.crew}"
            is Cond.HasItem -> if (db.itemById[c.item] == null) errs += "$ctx: unknown item ${c.item}"
            is Cond.LacksItem -> if (db.itemById[c.item] == null) errs += "$ctx: unknown item ${c.item}"
            is Cond.RepAtLeast -> if (db.factionById[c.faction] == null) errs += "$ctx: unknown faction ${c.faction}"
            is Cond.RepBelow -> if (db.factionById[c.faction] == null) errs += "$ctx: unknown faction ${c.faction}"
            is Cond.InTerritory -> if (db.factionById[c.faction] == null) errs += "$ctx: unknown faction ${c.faction}"
            is Cond.HasModifier -> if (db.modifierById[c.modifier] == null) errs += "$ctx: unknown modifier ${c.modifier}"
            is Cond.StartedAs -> if (db.caravanById[c.caravan] == null) errs += "$ctx: unknown caravan ${c.caravan}"
            is Cond.AnyOf -> c.conds.forEach { checkCond(db, ctx, it, errs) }
            is Cond.Not -> checkCond(db, ctx, c.cond, errs)
            else -> {}
        }
    }

    private fun checkEffect(
        db: ContentDb, ctx: String, e: Effect, errs: MutableList<String>,
        good: (String, String) -> Unit, faction: (String, String) -> Unit, item: (String, String) -> Unit,
        crew: (String, String) -> Unit, enemy: (String, String) -> Unit, event: (String, String) -> Unit,
    ) {
        when (e) {
            is Effect.Good -> good(ctx, e.good)
            is Effect.Rep -> faction(ctx, e.faction)
            is Effect.ItemGain -> item(ctx, e.item)
            is Effect.ItemLose -> item(ctx, e.item)
            is Effect.Recruit -> crew(ctx, e.crew)
            is Effect.Encounter -> enemy(ctx, e.enemy)
            is Effect.Chain -> event(ctx, e.event)
            is Effect.OfferContract -> if (db.contractById[e.template] == null) errs += "$ctx: unknown contract template ${e.template}"
            is Effect.Camels -> if (e.breed.isNotEmpty() && db.breedById[e.breed] == null) errs += "$ctx: unknown breed ${e.breed}"
            else -> {}
        }
    }
}
