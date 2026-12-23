package qafila.content.data

import qafila.content.AchievementDef
import qafila.core.L

val ACHIEVEMENTS: List<AchievementDef> = listOf(
    AchievementDef("first_charter", L("الميثاق الأول", "First Charter"), L("أنجز العقد الكبير لأول مرة.", "Complete the grand contract for the first time."), 50),
    AchievementDef("first_trade", L("أول صفقة", "First Bargain"), L("بِع بضاعة بربح.", "Sell goods at a profit."), 5),
)
