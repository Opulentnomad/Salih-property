package com.saudinomad.towercontrol.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.saudinomad.towercontrol.BuildConfig
import com.saudinomad.towercontrol.R
import com.saudinomad.towercontrol.ui.components.Panel
import com.saudinomad.towercontrol.ui.components.ScreenFrame
import com.saudinomad.towercontrol.ui.theme.Tc

@Composable
fun AboutScreen(onBack: () -> Unit) {
    ScreenFrame(stringResource(R.string.about_title), onBack) {
        Panel(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.title_main), style = MaterialTheme.typography.headlineSmall, color = Tc.Gold)
            Text(stringResource(R.string.title_sub), color = Tc.Teal)
            Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME), color = Tc.Muted)
            Text(stringResource(R.string.about_test_build), color = Tc.Muted, style = MaterialTheme.typography.bodyMedium)
        }
        Panel(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.about_disclaimer_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.about_disclaimer), style = MaterialTheme.typography.bodyMedium)
        }
        Panel(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.about_privacy_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.about_privacy), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
