package com.saudinomad.towercontrol.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.saudinomad.towercontrol.R
import com.saudinomad.towercontrol.data.SaveStore
import com.saudinomad.towercontrol.engine.AircraftClass
import com.saudinomad.towercontrol.engine.Balance
import com.saudinomad.towercontrol.engine.Progression
import com.saudinomad.towercontrol.engine.Progression.UpgradeLine
import com.saudinomad.towercontrol.engine.SaveData
import com.saudinomad.towercontrol.game.FieldRenderer
import com.saudinomad.towercontrol.ui.components.ButtonKind
import com.saudinomad.towercontrol.ui.components.CardGrid
import com.saudinomad.towercontrol.ui.components.LockIcon
import com.saudinomad.towercontrol.ui.components.Panel
import com.saudinomad.towercontrol.ui.components.ScreenFrame
import com.saudinomad.towercontrol.ui.components.TcButton
import com.saudinomad.towercontrol.ui.num
import com.saudinomad.towercontrol.ui.theme.Tc
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun HangarScreen(save: SaveData, store: SaveStore, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    ScreenFrame(stringResource(R.string.hangar_title), onBack, wide = true) {
        Panel(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.hangar_points, num(save.points)), style = MaterialTheme.typography.titleLarge, color = Tc.Gold)
            Text(stringResource(R.string.hangar_points_hint), color = Tc.Muted, style = MaterialTheme.typography.bodyMedium)
        }
        UpgradeCard(save, UpgradeLine.RESERVE_FUEL, R.string.upg_reserve, R.string.upg_reserve_desc) { line ->
            scope.launch { store.update { Progression.buy(it, line) ?: it } }
        }
        UpgradeCard(save, UpgradeLine.RADAR, R.string.upg_radar, R.string.upg_radar_desc) { line ->
            scope.launch { store.update { Progression.buy(it, line) ?: it } }
        }
        UpgradeCard(save, UpgradeLine.LIGHTING, R.string.upg_lighting, R.string.upg_lighting_desc) { line ->
            scope.launch { store.update { Progression.buy(it, line) ?: it } }
        }
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.collection_title), style = MaterialTheme.typography.titleLarge)
        CardGrid(Progression.CLASS_STAR_GATES.toList()) { (cls, gate) ->
            val (name, desc) = when (cls) {
                AircraftClass.JET -> R.string.class_jet to R.string.class_jet_desc
                AircraftClass.LIGHT -> R.string.class_light to R.string.class_light_desc
                AircraftClass.HEAVY -> R.string.class_heavy to R.string.class_heavy_desc
                AircraftClass.HELI -> R.string.class_heli to R.string.class_heli_desc
                AircraftClass.REGIONAL -> R.string.class_regional to R.string.class_regional_desc
                AircraftClass.SUPER -> R.string.class_super to R.string.class_super_desc
            }
            ClassCard(cls, Progression.classUnlocked(save, cls), gate, name, desc, emergency = false)
        }
        ClassCard(
            AircraftClass.JET, Progression.totalStars(save) >= Progression.EMERGENCY_CARD_STARS, Progression.EMERGENCY_CARD_STARS,
            R.string.class_emergency, R.string.class_emergency_desc, emergency = true,
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun UpgradeCard(save: SaveData, line: UpgradeLine, title: Int, desc: Int, onBuy: (UpgradeLine) -> Unit) {
    val lvl = Progression.level(save.upgrades, line)
    val cost = Progression.nextCost(save.upgrades, line)
    Panel(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(desc), color = Tc.Muted, style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(R.string.upg_level, num(lvl), num(Balance.UPGRADE_MAX_LEVEL)),
                    color = Tc.Teal, style = MaterialTheme.typography.labelMedium,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 0 until Balance.UPGRADE_MAX_LEVEL) {
                    Canvas(Modifier.size(12.dp)) {
                        if (i < lvl) drawCircle(Tc.Teal) else drawCircle(Tc.Line, style = Stroke(2.dp.toPx()))
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (cost == null) {
            Text(stringResource(R.string.upg_max), color = Tc.Green)
        } else {
            TcButton(
                stringResource(R.string.upg_buy, num(cost)), { onBuy(line) }, Modifier.fillMaxWidth(),
                kind = ButtonKind.Secondary, enabled = save.points >= cost,
            )
        }
    }
}

@Composable
private fun ClassCard(cls: AircraftClass, unlocked: Boolean, gate: Int, name: Int, desc: Int, emergency: Boolean) {
    val shape = remember(cls) {
        when (cls) {
            AircraftClass.JET -> FieldRenderer.jetShape()
            AircraftClass.LIGHT -> FieldRenderer.lightShape()
            AircraftClass.HEAVY -> FieldRenderer.heavyShape()
            AircraftClass.HELI -> FieldRenderer.heliShape()
            AircraftClass.REGIONAL -> FieldRenderer.regionalShape()
            AircraftClass.SUPER -> FieldRenderer.superShape()
        }
    }
    val spec = Balance.spec(cls)
    Panel(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(64.dp).alpha(if (unlocked) 1f else 0.3f)) {
                val s = size.minDimension * 0.46f * (spec.radius / 39.0).toFloat()
                translate(size.width / 2, size.height / 2) {
                    scale(s, s, Offset.Zero) { drawPath(shape, if (emergency) Tc.Red else Tc.Aircraft) }
                }
                if (emergency) {
                    drawCircle(Tc.Red, size.minDimension * 0.46f, style = Stroke(3.dp.toPx()))
                }
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(stringResource(name), style = MaterialTheme.typography.titleMedium, color = if (unlocked) Tc.Text else Tc.Muted)
                if (!emergency && cls != AircraftClass.HELI) {
                    Text(stringResource(SIZE_NAMES[spec.size - 1]), color = Tc.Gold, style = MaterialTheme.typography.labelMedium)
                }
                if (unlocked) {
                    Text(stringResource(desc), color = Tc.Muted, style = MaterialTheme.typography.bodyMedium)
                    if (!emergency) {
                        Text(
                            stringResource(
                                R.string.class_stats, num(spec.speed.roundToInt()), num(spec.turnRadius.roundToInt()), num(spec.fuel.roundToInt()),
                            ),
                            color = Tc.Teal, style = MaterialTheme.typography.labelMedium,
                        )
                    }
                } else {
                    Text(stringResource(R.string.class_locked, num(gate)), color = Tc.Amber, style = MaterialTheme.typography.labelMedium)
                }
            }
            if (!unlocked) LockIcon(22.dp)
        }
    }
}

private val SIZE_NAMES = intArrayOf(R.string.size_1, R.string.size_2, R.string.size_3, R.string.size_4, R.string.size_5)
