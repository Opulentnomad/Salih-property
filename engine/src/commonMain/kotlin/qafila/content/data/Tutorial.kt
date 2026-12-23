package qafila.content.data

import qafila.content.TutorialGoal
import qafila.content.TutorialStep
import qafila.core.L

val TUTORIAL: List<TutorialStep> = listOf(
    TutorialStep("welcome", L("أهلًا بك يا صاحب القافلة.", "Welcome, caravan master."), "hud", TutorialGoal.CONTINUE),
)
