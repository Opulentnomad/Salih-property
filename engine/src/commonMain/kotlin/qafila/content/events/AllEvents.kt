package qafila.content.events

import qafila.content.EventDef

val ALL_EVENTS: List<EventDef> = buildList {
    addAll(CORE_EVENTS)
    addAll(CREW_EVENTS_A)
    addAll(CREW_EVENTS_B)
    addAll(DESERT_EVENTS)
    addAll(LANDS_EVENTS)
    addAll(TOWN_EVENTS)
    addAll(CHAIN_EVENTS)
    addAll(ARRIVAL_CAMP_EVENTS)
    addAll(SEA_EVENTS)
    addAll(CREW_EVENTS_C)
    addAll(FACTION_EVENTS)
    addAll(LATE_EVENTS)
}
