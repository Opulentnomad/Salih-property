package com.saudinomad.towercontrol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.saudinomad.towercontrol.R
import com.saudinomad.towercontrol.engine.Campaign
import com.saudinomad.towercontrol.engine.Modes
import com.saudinomad.towercontrol.engine.Progression
import com.saudinomad.towercontrol.engine.SaveData
import com.saudinomad.towercontrol.ui.airportName
import com.saudinomad.towercontrol.ui.components.ButtonKind
import com.saudinomad.towercontrol.ui.components.CardGrid
import com.saudinomad.towercontrol.ui.components.LockIcon
import com.saudinomad.towercontrol.ui.components.Panel
import com.saudinomad.towercontrol.ui.components.ScreenFrame
import com.saudinomad.towercontrol.ui.components.TcButton
import com.saudinomad.towercontrol.ui.num
import com.saudinomad.towercontrol.ui.theme.Tc
import com.saudinomad.towercontrol.ui.windText

@Composable
fun DailyScreen(save: SaveData, today: String, onBack: () -> Unit, onPlay: () -> Unit) {
    val stage = remember(today) { Modes.dailyStage(today) }
    ScreenFrame(stringResource(R.string.daily_title), onBack) {
        Panel(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.daily_desc), color = Tc.Muted)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.daily_today, stringResource(airportName(stage.airportId))), style = MaterialTheme.typography.titleLarge, color = Tc.Gold)
            Text(today + "  ·  " + windText(stage.wind), color = Tc.Teal, fontFamily = Tc.Mono)
            Text(stringResource(R.string.stage_goal, num(stage.goal)), color = Tc.Muted)
            Spacer(Modifier.height(8.dp))
            val best = save.dailyBest[today]
            Text(
                if (best != null) stringResource(R.string.daily_best_today, num(best)) else stringResource(R.string.daily_not_played),
                color = Tc.Text,
            )
            Text(stringResource(R.string.daily_streak, num(save.dailyStreak), num(save.dailyBestStreak)), color = Tc.Muted)
        }
        TcButton(stringResource(R.string.btn_play), onPlay, Modifier.fillMaxWidth().testTag("play_daily"))
    }
}

@Composable
fun EndlessScreen(save: SaveData, onBack: () -> Unit, onPlay: (String) -> Unit) {
    ScreenFrame(stringResource(R.string.endless_title), onBack, wide = true) {
        Text(stringResource(R.string.endless_desc), color = Tc.Muted)
        CardGrid(Campaign.airports) { airport ->
            val unlocked = Progression.endlessUnlocked(save, airport.id)
            val best = save.endless.filter { it.airportId == airport.id }.maxOfOrNull { it.score }
            val shape = RoundedCornerShape(18.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (unlocked) Tc.Panel else Tc.NavyDeep, shape)
                    .border(1.dp, if (unlocked) Tc.Line else Tc.Panel, shape)
                    .clickable(enabled = unlocked, role = Role.Button) { onPlay(airport.id) }
                    .testTag("endless_${airport.id}")
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(airportName(airport.id)), style = MaterialTheme.typography.titleMedium, color = if (unlocked) Tc.Text else Tc.Muted)
                    when {
                        !unlocked -> Text(stringResource(R.string.endless_locked, stringResource(airportName(airport.id))), color = Tc.Amber, style = MaterialTheme.typography.labelMedium)
                        best != null -> Text(stringResource(R.string.endless_best, num(best)), color = Tc.Gold, style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (!unlocked) LockIcon(22.dp)
            }
        }
    }
}

@Composable
fun LeaderboardScreen(save: SaveData, onBack: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    ScreenFrame(stringResource(R.string.leaderboard_title), onBack) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TcButton(stringResource(R.string.lb_endless), { tab = 0 }, Modifier.weight(1f), kind = if (tab == 0) ButtonKind.Primary else ButtonKind.Secondary)
            TcButton(stringResource(R.string.lb_daily), { tab = 1 }, Modifier.weight(1f), kind = if (tab == 1) ButtonKind.Primary else ButtonKind.Secondary)
        }
        Panel(Modifier.fillMaxWidth()) {
            if (tab == 0) {
                if (save.endless.isEmpty()) Text(stringResource(R.string.lb_empty), color = Tc.Muted)
                save.endless.forEachIndexed { i, e ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("#" + num(i + 1), color = if (i < 3) Tc.Gold else Tc.Muted, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp))
                        Column(Modifier.weight(1f)) {
                            Text(num(e.score), color = Tc.Text, fontWeight = FontWeight.Bold, fontFamily = Tc.Mono)
                            Text(
                                stringResource(R.string.lb_entry, stringResource(airportName(e.airportId)), e.date, num(e.upgradeLevel)),
                                color = Tc.Muted, style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            } else {
                Text(stringResource(R.string.daily_streak, num(save.dailyStreak), num(save.dailyBestStreak)), color = Tc.Teal)
                Spacer(Modifier.height(6.dp))
                if (save.dailyBest.isEmpty()) Text(stringResource(R.string.lb_empty), color = Tc.Muted)
                for ((date, score) in save.dailyBest.entries.sortedByDescending { it.key }) {
                    val airport = Modes.dailyStage(date).airportId
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(date, color = Tc.Text, fontFamily = Tc.Mono)
                            Text(stringResource(airportName(airport)), color = Tc.Muted, style = MaterialTheme.typography.labelMedium)
                        }
                        Text(num(score), color = Tc.Gold, fontWeight = FontWeight.Bold, fontFamily = Tc.Mono)
                    }
                }
            }
        }
    }
}
