package com.saudinomad.towercontrol.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.saudinomad.towercontrol.R
import com.saudinomad.towercontrol.engine.Progression
import com.saudinomad.towercontrol.engine.SaveData
import com.saudinomad.towercontrol.ui.components.ButtonKind
import com.saudinomad.towercontrol.ui.components.RadarBackdrop
import com.saudinomad.towercontrol.ui.components.StarIcon
import com.saudinomad.towercontrol.ui.components.TcButton
import com.saudinomad.towercontrol.ui.num
import com.saudinomad.towercontrol.ui.theme.Tc

@Composable
fun HomeScreen(
    save: SaveData,
    onCampaign: () -> Unit,
    onHangar: () -> Unit,
    onDaily: () -> Unit,
    onEndless: () -> Unit,
    onLeaderboard: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Tc.Navy)) {
        RadarBackdrop(Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(32.dp))
            Box(Modifier.size(112.dp).clip(CircleShape)) {
                Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.title_main), style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
            Text(stringResource(R.string.title_sub), style = MaterialTheme.typography.titleLarge, color = Tc.Teal)
            Text(stringResource(R.string.title_other_language), style = MaterialTheme.typography.bodyMedium, color = Tc.Muted)
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.home_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = Tc.Text.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 360.dp),
            )
            Spacer(Modifier.height(28.dp))
            Column(
                Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TcButton(stringResource(R.string.btn_campaign), onCampaign, Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TcButton(stringResource(R.string.btn_daily), onDaily, Modifier.weight(1f), kind = ButtonKind.Secondary)
                    TcButton(stringResource(R.string.btn_endless), onEndless, Modifier.weight(1f), kind = ButtonKind.Secondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TcButton(stringResource(R.string.btn_hangar), onHangar, Modifier.weight(1f), kind = ButtonKind.Secondary)
                    TcButton(stringResource(R.string.btn_leaderboard), onLeaderboard, Modifier.weight(1f), kind = ButtonKind.Secondary)
                }
                TcButton(stringResource(R.string.btn_settings), onSettings, Modifier.fillMaxWidth(), kind = ButtonKind.Secondary)
                TcButton(stringResource(R.string.btn_about), onAbout, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet)
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StarIcon(true, size = 18.dp)
                Spacer(Modifier.size(6.dp))
                Text(
                    stringResource(R.string.home_total_stars, num(Progression.totalStars(save))),
                    color = Tc.Muted,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
