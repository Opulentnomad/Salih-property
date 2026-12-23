package qafila.meta

import kotlinx.serialization.Serializable

@Serializable
class RunSummary(
    val seed: String,
    val caravan: String,
    val difficulty: String,
    val modifiers: List<String>,
    val reason: String,
    val victory: Boolean,
    val day: Int,
    val score: Int,
    val netWorth: Int,
    val renown: Int,
    val daily: String? = null,
    val achievements: List<String> = emptyList(),
    val beatRival: Boolean = false,
    val endedAt: Long = 0,
)

@Serializable
class Lifetime(
    var runs: Int = 0,
    var wins: Int = 0,
    var days: Int = 0,
    var legs: Int = 0,
    var distance: Double = 0.0,
    var goodsSold: Int = 0,
    var tradeProfit: Double = 0.0,
    var encounters: Int = 0,
    var victories: Int = 0,
    var peacefulExits: Int = 0,
    var contracts: Int = 0,
    var events: Int = 0,
    var ruins: Int = 0,
    var sandLegs: Int = 0,
    var smuggled: Int = 0,
    var bestScore: Int = 0,
    var bestNetWorth: Int = 0,
    var maxCamels: Int = 0,
    var crewHired: Int = 0,
)

/** Persistent meta-progression across seasons. */
@Serializable
class Profile(
    var version: Int = 1,
    var renown: Int = 0,
    var renownTotal: Int = 0,
    val unlocked: MutableSet<String> = linkedSetOf(),
    val achievements: MutableMap<String, Long> = linkedMapOf(),
    val history: MutableList<RunSummary> = mutableListOf(),
    val lifetime: Lifetime = Lifetime(),
    var tutorialDone: Boolean = false,
    /** first-launch introduction completed */
    var onboardingDone: Boolean = false,
    /** first-time tips already shown */
    val tipsSeen: MutableSet<String> = linkedSetOf(),
    val dailyBest: MutableMap<String, Int> = linkedMapOf(),
    val eventsSeen: MutableSet<String> = linkedSetOf(),
    /** New Game+ */
    var legacyRank: Int = 0,
    val legacies: MutableList<String> = mutableListOf(),
    var veteranCrew: String? = null,
    /** perk ids offered after the last victory, waiting for the player's pick */
    val pendingLegacy: MutableList<String> = mutableListOf(),
    /** challenge ladder */
    val challengesDone: MutableSet<String> = linkedSetOf(),
    val challengeBest: MutableMap<String, Int> = linkedMapOf(),
)
