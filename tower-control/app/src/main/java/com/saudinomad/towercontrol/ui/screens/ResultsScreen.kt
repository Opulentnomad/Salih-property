package com.saudinomad.towercontrol.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.saudinomad.towercontrol.R
import com.saudinomad.towercontrol.engine.GameMode
import com.saudinomad.towercontrol.engine.StageDef
import com.saudinomad.towercontrol.engine.StageResult
import com.saudinomad.towercontrol.engine.StrikeCause
import com.saudinomad.towercontrol.engine.Progression
import com.saudinomad.towercontrol.ui.components.ButtonKind
import com.saudinomad.towercontrol.ui.components.Panel
import com.saudinomad.towercontrol.ui.components.ScreenFrame
import com.saudinomad.towercontrol.ui.components.StarIcon
import com.saudinomad.towercontrol.ui.components.TcButton
import com.saudinomad.towercontrol.ui.iso
import com.saudinomad.towercontrol.ui.num
import com.saudinomad.towercontrol.ui.theme.Tc
import java.util.Locale

@Composable
fun ResultsScreen(
    result: StageResult,
    newStars: Int,
    stage: StageDef?,
    rank: Int? = null,
    dailyBest: Int? = null,
    onHome: () -> Unit = {},
    onNext: (StageDef) -> Unit,
    onRetry: () -> Unit,
    onStages: () -> Unit,
) {
    val campaign = result.mode == GameMode.CAMPAIGN
    val title = when {
        result.mode == GameMode.ENDLESS -> R.string.result_endless_over
        result.mode == GameMode.DAILY -> R.string.result_daily_done
        result.gameOver -> R.string.result_game_over
        result.completed -> R.string.result_complete
        else -> R.string.result_goal_missed
    }
    ScreenFrame(stringResource(title), onBack = onStages, modifier = Modifier.testTag("results")) {
        if (!campaign) {
            Panel(Modifier.fillMaxWidth()) {
                Text(num(result.score), style = MaterialTheme.typography.displaySmall, color = Tc.Gold)
                if (rank != null) Text(stringResource(R.string.result_rank, num(rank)), color = Tc.Teal, style = MaterialTheme.typography.titleMedium)
                if (dailyBest != null) Text(stringResource(R.string.result_daily_best, num(dailyBest)), color = Tc.Teal, style = MaterialTheme.typography.titleMedium)
            }
        }
        if (campaign) Panel(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                for (i in 0 until 3) {
                    val earned = result.starBits and (1 shl i) != 0
                    val anim = remember { Animatable(if (earned) 0.3f else 1f) }
                    LaunchedEffect(Unit) { if (earned) anim.animateTo(1f, tween(400, delayMillis = 250 * i)) }
                    StarIcon(earned, Modifier.scale(anim.value), size = 54.dp)
                }
            }
            Spacer(Modifier.height(8.dp))
            StarLine(result.starBits and 1 != 0, stringResource(R.string.result_star_goal, num(result.goal)))
            StarLine(result.starBits and 2 != 0, stringResource(R.string.result_star_clean))
            StarLine(result.starBits and 4 != 0, stringResource(R.string.result_star_score, num(result.scoreTarget)))
            if (newStars > 0) {
                Text(stringResource(R.string.result_new_stars, num(newStars)), color = Tc.Gold, style = MaterialTheme.typography.titleMedium)
            }
        }
        Panel(Modifier.fillMaxWidth()) {
            Text(
                if (result.mode == GameMode.ENDLESS) stringResource(R.string.hud_goal) + ": " + num(result.movements)
                else stringResource(R.string.result_movements, num(result.movements), num(result.goal)),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            ScoreLine(stringResource(R.string.result_landings, num(result.landings)), result.landingPoints)
            if (result.departures > 0) ScoreLine(stringResource(R.string.result_departures, num(result.departures)), result.departurePoints)
            ScoreLine(stringResource(R.string.result_combo, num(result.bestCombo)), result.comboBonus)
            if (result.priorityBonus > 0) ScoreLine(stringResource(R.string.result_priority), result.priorityBonus)
            HorizontalDivider(color = Tc.Line, modifier = Modifier.padding(vertical = 6.dp))
            ScoreLine(stringResource(R.string.result_total), result.score, bold = true)
        }
        Panel(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.result_strikes_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            if (result.diverted > 0) {
                Text(stringResource(R.string.result_diverted, num(result.diverted)), color = Tc.Muted, style = MaterialTheme.typography.bodyMedium)
            }
            if (result.strikes.isEmpty()) {
                Text(stringResource(R.string.result_no_strikes), color = Tc.Green)
            } else {
                result.strikes.forEachIndexed { i, s ->
                    val t = String.format(Locale.US, "%d:%02d", s.timeSec.toInt() / 60, s.timeSec.toInt() % 60)
                    val text = when (s.cause) {
                        StrikeCause.SEPARATION -> stringResource(R.string.result_strike_separation, t, iso(s.callsign), iso(s.other ?: "?"))
                        StrikeCause.FUEL -> stringResource(R.string.result_strike_fuel, t, iso(s.callsign))
                        StrikeCause.OCCUPIED_RUNWAY -> stringResource(R.string.result_strike_runway, t, iso(s.callsign))
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Text(num(i + 1) + ".", color = Tc.Red, fontWeight = FontWeight.Bold, modifier = Modifier.size(28.dp))
                        Text(text, color = Tc.Text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        val next = stage?.let { Progression.nextStage(it) }
        if (result.completed && next != null) {
            TcButton(stringResource(R.string.btn_next_stage), { onNext(next) }, Modifier.fillMaxWidth().testTag("btn_next"))
        }
        TcButton(
            stringResource(R.string.btn_retry), onRetry, Modifier.fillMaxWidth().testTag("btn_retry"),
            kind = if (result.completed && next != null) ButtonKind.Secondary else ButtonKind.Primary,
        )
        if (campaign) {
            TcButton(stringResource(R.string.btn_stages), onStages, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet)
        } else {
            TcButton(stringResource(R.string.btn_home), onHome, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun StarLine(earned: Boolean, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StarIcon(earned, size = 18.dp)
        Text(label, color = if (earned) Tc.Text else Tc.Muted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ScoreLine(label: String, value: Int, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = if (bold) Tc.Text else Tc.Muted, fontWeight = if (bold) FontWeight.Bold else null)
        Text(num(value), color = if (bold) Tc.Gold else Tc.Text, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium)
    }
}
