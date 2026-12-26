package com.saudinomad.towercontrol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.saudinomad.towercontrol.R
import com.saudinomad.towercontrol.engine.Campaign
import com.saudinomad.towercontrol.engine.Progression
import com.saudinomad.towercontrol.engine.SaveData
import com.saudinomad.towercontrol.engine.StageDef
import com.saudinomad.towercontrol.ui.airportFeature
import com.saudinomad.towercontrol.ui.airportName
import com.saudinomad.towercontrol.ui.components.CardGrid
import com.saudinomad.towercontrol.ui.components.LockIcon
import com.saudinomad.towercontrol.ui.components.ScreenFrame
import com.saudinomad.towercontrol.ui.components.StarsRow
import com.saudinomad.towercontrol.ui.num
import com.saudinomad.towercontrol.ui.theme.Tc

@Composable
fun StagesScreen(save: SaveData, airportId: String, onBack: () -> Unit, onStage: (StageDef) -> Unit) {
    ScreenFrame(stringResource(airportName(airportId)), onBack, wide = true) {
        Text(stringResource(airportFeature(airportId)), style = MaterialTheme.typography.bodyLarge, color = Tc.Muted)
        val stages = Campaign.stages(airportId) + listOfNotNull(Campaign.hajjStage(airportId))
        CardGrid(stages) { stage -> StageCard(save, stage, onStage) }
    }
}

@Composable
private fun StageCard(save: SaveData, stage: StageDef, onStage: (StageDef) -> Unit) {
    val unlocked = Progression.stageUnlocked(save, stage)
    val rec = save.stages[stage.id]
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (unlocked) Tc.Panel else Tc.NavyDeep, shape)
            .border(1.dp, if (stage.hajj) Tc.Gold else if (unlocked) Tc.Line else Tc.Panel, shape)
            .clickable(enabled = unlocked, role = Role.Button) { onStage(stage) }
            .testTag("stage_${stage.id}")
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                if (stage.hajj) stringResource(R.string.stage_hajj) else stringResource(R.string.stage_number, num(stage.number)),
                style = MaterialTheme.typography.titleMedium,
                color = if (unlocked) Tc.Text else Tc.Muted,
            )
            Text(stringResource(R.string.stage_goal, num(stage.goal)), style = MaterialTheme.typography.bodyMedium, color = Tc.Muted)
            if (stage.tutorial) Text(stringResource(R.string.stage_tutorial), style = MaterialTheme.typography.labelMedium, color = Tc.Teal)
            if (stage.night) Text(stringResource(R.string.stage_night), style = MaterialTheme.typography.labelMedium, color = Tc.Teal)
            when {
                !unlocked -> Text(stringResource(if (stage.hajj) R.string.stage_hajj_locked else R.string.stage_locked), style = MaterialTheme.typography.labelMedium, color = Tc.Amber)
                rec != null && rec.plays > 0 -> Text(
                    stringResource(R.string.stage_best, num(rec.best)),
                    style = MaterialTheme.typography.labelMedium,
                    color = Tc.Gold,
                )
                else -> Text(stringResource(R.string.stage_not_played), style = MaterialTheme.typography.labelMedium, color = Tc.Muted)
            }
        }
        if (unlocked) StarsRow(rec?.stars ?: 0) else LockIcon(24.dp)
    }
}
