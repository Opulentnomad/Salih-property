package com.saudinomad.towercontrol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.saudinomad.towercontrol.R
import com.saudinomad.towercontrol.engine.Campaign
import com.saudinomad.towercontrol.engine.Progression
import com.saudinomad.towercontrol.engine.SaveData
import com.saudinomad.towercontrol.ui.airportFeature
import com.saudinomad.towercontrol.ui.airportName
import com.saudinomad.towercontrol.ui.components.CardGrid
import com.saudinomad.towercontrol.ui.components.LockIcon
import com.saudinomad.towercontrol.ui.components.ScreenFrame
import com.saudinomad.towercontrol.ui.components.StarIcon
import com.saudinomad.towercontrol.ui.num
import com.saudinomad.towercontrol.ui.theme.Tc

@Composable
fun AirportsScreen(save: SaveData, onBack: () -> Unit, onAirport: (String) -> Unit) {
    ScreenFrame(stringResource(R.string.airports_title), onBack, wide = true) {
        val order = Campaign.airports
        CardGrid(order.withIndex().toList()) { (index, airport) ->
            val unlocked = Progression.airportUnlocked(save, airport.id)
            val stars = Progression.airportStars(save, airport.id)
            val maxStars = Campaign.stages(airport.id).size * 3
            val shape = RoundedCornerShape(18.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (unlocked) Tc.Panel else Tc.NavyDeep, shape)
                    .border(1.dp, if (unlocked) Tc.Line else Tc.Panel, shape)
                    .clickable(enabled = unlocked, role = Role.Button) { onAirport(airport.id) }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    num(index + 1),
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (unlocked) Tc.Gold else Tc.Muted,
                    modifier = Modifier.padding(end = 14.dp),
                )
                Column(Modifier.weight(1f).alpha(if (unlocked) 1f else 0.7f)) {
                    Text(stringResource(airportName(airport.id)), style = MaterialTheme.typography.titleLarge, color = Tc.Text)
                    Text(stringResource(airportFeature(airport.id)), style = MaterialTheme.typography.bodyMedium, color = Tc.Muted)
                    Spacer(Modifier.size(6.dp))
                    if (unlocked) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StarIcon(true, size = 16.dp)
                            Text(
                                stringResource(R.string.airport_stars, num(stars), num(maxStars)),
                                style = MaterialTheme.typography.labelMedium,
                                color = Tc.Gold,
                            )
                        }
                    } else {
                        val prev = order.getOrNull(index - 1)
                        val need = Progression.AIRPORT_STAR_GATES[airport.id] ?: 0
                        if (prev != null) {
                            Text(
                                stringResource(R.string.airport_lock_requirement, stringResource(airportName(prev.id)), num(need)),
                                style = MaterialTheme.typography.labelMedium,
                                color = Tc.Amber,
                            )
                        }
                    }
                }
                if (!unlocked) LockIcon(24.dp)
            }
        }
    }
}
