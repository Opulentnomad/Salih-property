package com.saudinomad.towercontrol.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.saudinomad.towercontrol.R
import com.saudinomad.towercontrol.data.SaveStore
import com.saudinomad.towercontrol.engine.SaveData
import com.saudinomad.towercontrol.engine.Settings
import com.saudinomad.towercontrol.ui.components.ButtonKind
import com.saudinomad.towercontrol.ui.components.Panel
import com.saudinomad.towercontrol.ui.components.ScreenFrame
import com.saudinomad.towercontrol.ui.components.TcButton
import com.saudinomad.towercontrol.ui.defaultLanguage
import com.saudinomad.towercontrol.ui.theme.Tc
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(save: SaveData, store: SaveStore, onBack: () -> Unit, onAbout: () -> Unit) {
    val scope = rememberCoroutineScope()
    var confirmReset by remember { mutableStateOf(false) }
    var resetDone by remember { mutableStateOf(false) }
    val s = save.settings
    fun set(f: (Settings) -> Settings) {
        scope.launch { store.update { it.copy(settings = f(it.settings)) } }
    }
    val lang = s.language.ifEmpty { defaultLanguage() }

    ScreenFrame(stringResource(R.string.settings_title), onBack) {
        Panel(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TcButton(
                    stringResource(R.string.settings_lang_ar), { set { it.copy(language = "ar") } }, Modifier.weight(1f),
                    kind = if (lang == "ar") ButtonKind.Primary else ButtonKind.Secondary,
                )
                TcButton(
                    stringResource(R.string.settings_lang_en), { set { it.copy(language = "en") } }, Modifier.weight(1f),
                    kind = if (lang == "en") ButtonKind.Primary else ButtonKind.Secondary,
                )
            }
        }
        Panel(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.settings_difficulty), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_difficulty_desc), style = MaterialTheme.typography.bodyMedium, color = Tc.Muted)
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TcButton(
                    stringResource(R.string.difficulty_relaxed), { set { it.copy(relaxed = true) } }, Modifier.weight(1f),
                    kind = if (s.relaxed) ButtonKind.Primary else ButtonKind.Secondary,
                )
                TcButton(
                    stringResource(R.string.difficulty_normal), { set { it.copy(relaxed = false) } }, Modifier.weight(1f),
                    kind = if (!s.relaxed) ButtonKind.Primary else ButtonKind.Secondary,
                )
            }
        }
        Panel(Modifier.fillMaxWidth()) {
            ToggleRow(stringResource(R.string.settings_sound), null, s.sound) { v -> set { it.copy(sound = v) } }
            ToggleRow(stringResource(R.string.settings_music), null, s.music) { v -> set { it.copy(music = v) } }
            ToggleRow(stringResource(R.string.settings_haptics), null, s.haptics) { v -> set { it.copy(haptics = v) } }
            ToggleRow(
                stringResource(R.string.settings_reduce_flashing),
                stringResource(R.string.settings_reduce_flashing_desc),
                s.reduceFlashing,
            ) { v -> set { it.copy(reduceFlashing = v) } }
        }
        TcButton(stringResource(R.string.btn_about), onAbout, Modifier.fillMaxWidth(), kind = ButtonKind.Secondary)
        TcButton(stringResource(R.string.settings_reset), { confirmReset = true }, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet)
        if (resetDone) Text(stringResource(R.string.settings_reset_done), color = Tc.Green)
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
            text = { Text(stringResource(R.string.settings_reset_confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    resetDone = true
                    scope.launch { store.update { SaveData(settings = it.settings) } }
                }) { Text(stringResource(R.string.settings_reset_confirm_yes), color = Tc.Red) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.common_cancel)) }
            },
            containerColor = Tc.Panel,
        )
    }
}

@Composable
private fun ToggleRow(label: String, description: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (description != null) Text(description, style = MaterialTheme.typography.bodyMedium, color = Tc.Muted)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = Tc.Teal, checkedThumbColor = Tc.Navy),
        )
    }
}
