package qafila.content.data

import qafila.content.EnemyDef
import qafila.content.EnemyKind
import qafila.content.IntentType.*
import qafila.content.IntentWeight
import qafila.core.L
import qafila.model.Biome
import qafila.model.Skill

val ENEMIES: List<EnemyDef> = listOf(
    EnemyDef("raiders_small", L("غزو صغير", "Raiding Party"), L("خمسة فرسان على خيل هزيلة، جوعهم أكبر من شجاعتهم.", "Five riders on lean horses; their hunger is bigger than their courage."),
        EnemyKind.RAIDERS, tier = 1, hp = 30, attack = 6, resolve = 25,
        intents = listOf(IntentWeight(ATTACK, 4.0), IntentWeight(RAID_CARGO, 3.0), IntentWeight(INTIMIDATE, 2.0), IntentWeight(DEMAND, 2.0)),
        bribe = 60, negotiateDifficulty = 2, fleeDifficulty = 2, lootGold = 40, victoryRep = mapOf("road_wardens" to 4, "wolves" to -3)),
    EnemyDef("wolves", L("قطيع ذئاب", "Wolf Pack"), L("عيون تلمع خلف الكثبان، والإبل ترتجف.", "Eyes glint behind the dunes and the camels tremble."),
        EnemyKind.BEAST, tier = 1, hp = 24, attack = 5, resolve = 18, biomes = setOf(Biome.SAND, Biome.STEPPE, Biome.GRAVEL),
        intents = listOf(IntentWeight(ATTACK, 3.0), IntentWeight(MAIM_CAMELS, 4.0), IntentWeight(PROWL, 2.0)),
        bribe = 0, negotiateDifficulty = 3, negotiateSkill = Skill.ANIMALS, canNegotiate = false, fleeDifficulty = 2, art = "beast"),
    EnemyDef("toll_men", L("جباة الدرب", "Road Toll-men"), L("رجال يدّعون أن هذا الدرب ملك شيخهم.", "Men who claim this road belongs to their shaykh."),
        EnemyKind.TOLL, tier = 1, hp = 26, attack = 4, resolve = 20,
        intents = listOf(IntentWeight(DEMAND, 5.0), IntentWeight(INTIMIDATE, 3.0), IntentWeight(ATTACK, 1.5)),
        bribe = 45, negotiateDifficulty = 1, fleeDifficulty = 3, lootGold = 20, art = "toll"),
)
